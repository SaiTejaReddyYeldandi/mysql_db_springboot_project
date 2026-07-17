package com.saiteja.operations.scanjob;

import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import com.saiteja.operations.common.api.PageResponse;
import com.saiteja.operations.common.error.InvalidRequestException;
import com.saiteja.operations.common.error.ResourceConflictException;
import com.saiteja.operations.common.error.ResourceNotFoundException;
import com.saiteja.operations.department.Department;
import com.saiteja.operations.department.DepartmentRepository;
import com.saiteja.operations.department.DepartmentStatus;
import com.saiteja.operations.employee.Employee;
import com.saiteja.operations.employee.EmployeeRepository;
import com.saiteja.operations.employee.EmploymentStatus;
import com.saiteja.operations.server.Server;
import com.saiteja.operations.server.ServerLifecycleStatus;
import com.saiteja.operations.server.ServerRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@Transactional(readOnly = true)
public class ScanJobService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> JOB_SORT_FIELDS = Set.of(
        "id", "jobReference", "status", "totalTargets", "completedTargets",
        "successfulTargets", "failedTargets", "startedAt", "finishedAt",
        "createdAt", "updatedAt"
    );
    private static final Set<String> TARGET_SORT_FIELDS = Set.of(
        "id", "targetSequence", "status", "attemptCount", "startedAt", "finishedAt"
    );
    private static final Set<String> RESULT_SORT_FIELDS = Set.of(
        "id", "outcome", "riskScore", "durationMs", "scannedAt"
    );
    private static final Set<String> ERROR_SORT_FIELDS = Set.of(
        "id", "errorCode", "retryable", "occurredAt"
    );
    private static final Set<String> EVENT_SORT_FIELDS = Set.of(
        "id", "eventSequence", "completedTargets", "status", "recordedAt"
    );

    private final ScanJobRepository scanJobRepository;
    private final ScanJobTargetRepository targetRepository;
    private final ScanResultRepository resultRepository;
    private final ScanErrorRepository errorRepository;
    private final ScanProgressEventRepository progressEventRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final ServerRepository serverRepository;
    private final ScanPersistenceService persistenceService;
    private final ScanExecutionCoordinator executionCoordinator;
    private final ScanJobMapper mapper;
    private final Clock clock;

    @Autowired
    public ScanJobService(ScanJobRepository scanJobRepository,
                          ScanJobTargetRepository targetRepository,
                          ScanResultRepository resultRepository,
                          ScanErrorRepository errorRepository,
                          ScanProgressEventRepository progressEventRepository,
                          EmployeeRepository employeeRepository,
                          DepartmentRepository departmentRepository,
                          ServerRepository serverRepository,
                          ScanPersistenceService persistenceService,
                          ScanExecutionCoordinator executionCoordinator,
                          ScanJobMapper mapper) {
        this(scanJobRepository, targetRepository, resultRepository, errorRepository,
            progressEventRepository, employeeRepository, departmentRepository,
            serverRepository, persistenceService, executionCoordinator, mapper,
            Clock.systemUTC());
    }

    ScanJobService(ScanJobRepository scanJobRepository,
                   ScanJobTargetRepository targetRepository,
                   ScanResultRepository resultRepository,
                   ScanErrorRepository errorRepository,
                   ScanProgressEventRepository progressEventRepository,
                   EmployeeRepository employeeRepository,
                   DepartmentRepository departmentRepository,
                   ServerRepository serverRepository,
                   ScanPersistenceService persistenceService,
                   ScanExecutionCoordinator executionCoordinator,
                   ScanJobMapper mapper,
                   Clock clock) {
        this.scanJobRepository = scanJobRepository;
        this.targetRepository = targetRepository;
        this.resultRepository = resultRepository;
        this.errorRepository = errorRepository;
        this.progressEventRepository = progressEventRepository;
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.serverRepository = serverRepository;
        this.persistenceService = persistenceService;
        this.executionCoordinator = executionCoordinator;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional
    public ScanJobResponse create(ScanJobCreateRequest request) {
        ensureUniqueIds(request.serverIds(), "Scan request contains duplicate server ID ");
        var assignment = requireRequesterAssignment(
            request.requestedByEmployeeNumber(), request.departmentNumber());
        var servers = requireScannableServers(request.serverIds(), assignment.department());
        var job = createJob(assignment.requester(), assignment.department(), servers, null, "SCAN");
        return mapper.toResponse(job);
    }

    public ScanJobResponse getById(Long id) {
        return mapper.toResponse(requireJob(id));
    }

    public PageResponse<ScanJobResponse> search(
            String search, ScanJobStatus status, String departmentNumber,
            Integer requestedByEmployeeNumber, Boolean retry,
            int page, int size, String sort, String direction) {
        var pageable = pageRequest(page, size, sort, direction, JOB_SORT_FIELDS);
        return PageResponse.from(scanJobRepository.findAll(
            ScanJobSpecifications.withFilters(
                search, status, departmentNumber, requestedByEmployeeNumber, retry),
            pageable).map(mapper::toResponse));
    }

    public ScanProgressResponse getProgress(Long id) {
        return mapper.toProgressResponse(requireJob(id));
    }

    @Transactional
    public ScanProgressResponse cancel(Long id) {
        return mapper.toProgressResponse(persistenceService.cancelJob(id));
    }

    @Transactional
    public ScanJobResponse retry(Long id) {
        var source = requireJob(id);
        if (source.getStatus() == ScanJobStatus.RUNNING
                || source.getStatus() == ScanJobStatus.COMPLETED) {
            throw new ResourceConflictException(
                "Scan job " + id + " with status " + source.getStatus() + " cannot be retried");
        }

        var retryableTargets = targetRepository.findByScanJobIdAndStatusIn(
            id, List.of(ScanTargetStatus.FAILED, ScanTargetStatus.CANCELLED));
        if (retryableTargets.isEmpty()) {
            throw new ResourceConflictException(
                "Scan job " + id + " has no failed or incomplete targets to retry");
        }
        var serverIds = retryableTargets.stream().map(target -> target.getServer().getId()).toList();
        var servers = requireScannableServers(serverIds, source.getDepartment());
        var retry = createJob(
            source.getRequestedBy(), source.getDepartment(), servers, source, "RETRY");
        return mapper.toResponse(retry);
    }

    public PageResponse<ScanTargetResponse> getTargets(
            Long jobId, int page, int size, String sort, String direction) {
        requireJob(jobId);
        var pageable = pageRequest(page, size, sort, direction, TARGET_SORT_FIELDS);
        return PageResponse.from(targetRepository.findByScanJobId(jobId, pageable)
            .map(mapper::toTargetResponse));
    }

    public PageResponse<ScanResultResponse> getResults(
            Long jobId, int page, int size, String sort, String direction) {
        requireJob(jobId);
        var pageable = pageRequest(page, size, sort, direction, RESULT_SORT_FIELDS);
        return PageResponse.from(resultRepository.findByScanJobId(jobId, pageable)
            .map(mapper::toResultResponse));
    }

    public PageResponse<ScanErrorResponse> getErrors(
            Long jobId, int page, int size, String sort, String direction) {
        requireJob(jobId);
        var pageable = pageRequest(page, size, sort, direction, ERROR_SORT_FIELDS);
        return PageResponse.from(errorRepository.findByScanJobId(jobId, pageable)
            .map(mapper::toErrorResponse));
    }

    public PageResponse<ScanProgressEventResponse> getProgressEvents(
            Long jobId, int page, int size, String sort, String direction) {
        requireJob(jobId);
        var pageable = pageRequest(page, size, sort, direction, EVENT_SORT_FIELDS);
        return PageResponse.from(progressEventRepository.findByScanJobId(jobId, pageable)
            .map(mapper::toProgressEventResponse));
    }

    @Transactional
    public ScanJobBatchCancelResponse cancelBatch(ScanJobBatchCancelRequest request) {
        ensureUniqueIds(request.jobIds(), "Scan cancellation batch contains duplicate job ID ");
        persistenceService.cancelJobs(request.jobIds());
        return new ScanJobBatchCancelResponse(request.jobIds().size(), List.copyOf(request.jobIds()));
    }

    public ScanJobStatisticsResponse getStatistics() {
        var statuses = java.util.Arrays.stream(ScanJobStatus.values())
            .map(status -> new ScanJobStatusCountResponse(
                status, scanJobRepository.countByStatus(status)))
            .toList();
        return new ScanJobStatisticsResponse(
            scanJobRepository.count(),
            statuses,
            scanJobRepository.sumTotalTargets(),
            scanJobRepository.sumSuccessfulTargets(),
            scanJobRepository.sumFailedTargets(),
            scanJobRepository.averageFinishedDurationMs()
        );
    }

    private ScanJob createJob(Employee requester, Department department,
                              List<Server> servers, ScanJob retryOf, String referencePrefix) {
        var now = Instant.now(clock);
        var job = scanJobRepository.saveAndFlush(ScanJob.create(
            newReference(referencePrefix), requester, department, servers.size(), retryOf, now));
        var targets = new java.util.ArrayList<ScanJobTarget>(servers.size());
        for (var index = 0; index < servers.size(); index++) {
            targets.add(ScanJobTarget.create(job, servers.get(index), (short) (index + 1)));
        }
        targetRepository.saveAll(targets);
        progressEventRepository.save(ScanProgressEvent.create(job, (short) 1, now));
        scanJobRepository.flush();
        scheduleAfterCommit(job.getId());
        return job;
    }

    private RequesterAssignment requireRequesterAssignment(
            Integer employeeNumber, String departmentNumber) {
        var normalizedDepartment = departmentNumber.trim().toLowerCase(Locale.ROOT);
        var requester = employeeRepository.findByExternalEmployeeNumber(employeeNumber)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Employee number " + employeeNumber + " was not found"));
        if (requester.getStatus() != EmploymentStatus.ACTIVE) {
            throw new ResourceConflictException(
                "Employee number " + employeeNumber + " is not active");
        }
        var department = departmentRepository.findByDepartmentNumber(normalizedDepartment)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Department " + normalizedDepartment + " was not found"));
        if (department.getStatus() != DepartmentStatus.ACTIVE) {
            throw new ResourceConflictException(
                "Department " + normalizedDepartment + " is not active");
        }
        if (requester.getDepartment() == null
                || !requester.getDepartment().getDepartmentNumber().equals(normalizedDepartment)) {
            throw new ResourceConflictException(
                "Employee number " + employeeNumber + " is not assigned to department "
                    + normalizedDepartment);
        }
        return new RequesterAssignment(requester, department);
    }

    private List<Server> requireScannableServers(List<Long> serverIds, Department department) {
        ensureUniqueIds(serverIds, "Scan request contains duplicate server ID ");
        var serversById = new LinkedHashMap<Long, Server>();
        serverRepository.findAllById(serverIds)
            .forEach(server -> serversById.put(server.getId(), server));
        if (serversById.size() != serverIds.size()) {
            var missingId = serverIds.stream().filter(id -> !serversById.containsKey(id))
                .findFirst().orElseThrow();
            throw new ResourceNotFoundException("Server " + missingId + " was not found");
        }

        return serverIds.stream().map(serversById::get).peek(server -> {
            if (!server.isActive() || server.getLifecycleStatus() == ServerLifecycleStatus.RETIRED) {
                throw new ResourceConflictException(
                    "Server " + server.getId() + " is not active and scannable");
            }
            if (!server.getDepartment().getId().equals(department.getId())) {
                throw new ResourceConflictException(
                    "Server " + server.getId() + " is not assigned to department "
                        + department.getDepartmentNumber());
            }
        }).toList();
    }

    private ScanJob requireJob(Long id) {
        return scanJobRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Scan job " + id + " was not found"));
    }

    private void ensureUniqueIds(List<Long> ids, String messagePrefix) {
        var seen = new HashSet<Long>();
        for (var id : ids) {
            if (!seen.add(id)) {
                throw new InvalidRequestException(messagePrefix + id);
            }
        }
    }

    private PageRequest pageRequest(int page, int size, String sort, String direction,
                                    Set<String> allowedFields) {
        if (page < 0) {
            throw new InvalidRequestException("Page must be zero or greater");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidRequestException("Page size must be between 1 and " + MAX_PAGE_SIZE);
        }
        if (!allowedFields.contains(sort)) {
            throw new InvalidRequestException(
                "Unsupported sort field " + sort + "; allowed values are " + allowedFields);
        }
        try {
            return PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(direction), sort));
        }
        catch (IllegalArgumentException exception) {
            throw new InvalidRequestException("Sort direction must be asc or desc");
        }
    }

    private String newReference(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 23);
    }

    private void scheduleAfterCommit(Long jobId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    executionCoordinator.execute(jobId);
                }
            });
        }
        else {
            executionCoordinator.execute(jobId);
        }
    }

    private record RequesterAssignment(Employee requester, Department department) {
    }
}
