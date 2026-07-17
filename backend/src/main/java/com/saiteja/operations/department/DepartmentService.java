package com.saiteja.operations.department;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import com.saiteja.operations.common.api.PageResponse;
import com.saiteja.operations.common.error.InvalidRequestException;
import com.saiteja.operations.common.error.ResourceConflictException;
import com.saiteja.operations.common.error.ResourceNotFoundException;
import com.saiteja.operations.common.error.StaleResourceException;
import com.saiteja.operations.employee.EmployeeRepository;
import com.saiteja.operations.employee.EmploymentStatus;
import com.saiteja.operations.scanjob.ScanJobRepository;
import com.saiteja.operations.scanjob.ScanJobStatus;
import com.saiteja.operations.server.ServerRepository;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DepartmentService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> DEPARTMENT_SORT_FIELDS = Set.of(
        "id", "departmentNumber", "departmentName", "status", "createdAt", "updatedAt"
    );
    private static final Set<String> EMPLOYEE_SORT_FIELDS = Set.of(
        "id", "externalEmployeeNumber", "firstName", "lastName", "email",
        "hireDate", "status", "jobTitle", "createdAt", "updatedAt"
    );
    private static final Set<String> SERVER_SORT_FIELDS = Set.of(
        "id", "hostname", "environment", "operatingSystem", "region",
        "lifecycleStatus", "active", "lastSeenAt", "createdAt", "updatedAt"
    );

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final ServerRepository serverRepository;
    private final ScanJobRepository scanJobRepository;
    private final DepartmentMapper departmentMapper;

    public DepartmentService(DepartmentRepository departmentRepository,
                             EmployeeRepository employeeRepository,
                             ServerRepository serverRepository,
                             ScanJobRepository scanJobRepository,
                             DepartmentMapper departmentMapper) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.serverRepository = serverRepository;
        this.scanJobRepository = scanJobRepository;
        this.departmentMapper = departmentMapper;
    }

    @Transactional
    public DepartmentResponse create(DepartmentCreateRequest request) {
        var number = normalizeNumber(request.departmentNumber());
        var name = normalizeRequired(request.departmentName());
        if (departmentRepository.existsByDepartmentNumber(number)) {
            throw new ResourceConflictException("Department number " + number + " already exists");
        }
        if (departmentRepository.existsByDepartmentNameIgnoreCase(name)) {
            throw new ResourceConflictException("Department name " + name + " already exists");
        }

        var department = Department.create(number, name);
        return departmentMapper.toResponse(departmentRepository.saveAndFlush(department));
    }

    public DepartmentResponse getById(Long id) {
        return departmentMapper.toResponse(requireDepartment(id));
    }

    public PageResponse<DepartmentResponse> search(String search, DepartmentStatus status,
                                                    int page, int size, String sort,
                                                    String direction) {
        var pageable = pageRequest(page, size, sort, direction, DEPARTMENT_SORT_FIELDS);
        return PageResponse.from(departmentRepository
            .findAll(DepartmentSpecifications.withFilters(search, status), pageable)
            .map(departmentMapper::toResponse));
    }

    @Transactional
    public DepartmentResponse update(Long id, DepartmentUpdateRequest request) {
        var department = requireDepartment(id);
        verifyVersion(department, request.version());
        var name = normalizeRequired(request.departmentName());
        if (departmentRepository.existsByDepartmentNameIgnoreCaseAndIdNot(name, id)) {
            throw new ResourceConflictException("Department name " + name + " already exists");
        }

        department.updateName(name);
        departmentRepository.flush();
        return departmentMapper.toResponse(department);
    }

    @Transactional
    public DepartmentResponse changeStatus(Long id, DepartmentStatusUpdateRequest request) {
        var department = requireDepartment(id);
        verifyVersion(department, request.version());
        if (request.status() == DepartmentStatus.INACTIVE
                && department.getStatus() != DepartmentStatus.INACTIVE) {
            ensureDepartmentCanBeDeactivated(department);
        }

        department.changeStatus(request.status());
        departmentRepository.flush();
        return departmentMapper.toResponse(department);
    }

    public PageResponse<DepartmentEmployeeResponse> getEmployees(Long id, int page, int size,
                                                                  String sort, String direction) {
        requireDepartment(id);
        var pageable = pageRequest(page, size, sort, direction, EMPLOYEE_SORT_FIELDS);
        return PageResponse.from(employeeRepository.findByDepartmentId(id, pageable)
            .map(departmentMapper::toEmployeeResponse));
    }

    public PageResponse<DepartmentServerResponse> getServers(Long id, int page, int size,
                                                              String sort, String direction) {
        requireDepartment(id);
        var pageable = pageRequest(page, size, sort, direction, SERVER_SORT_FIELDS);
        return PageResponse.from(serverRepository.findByDepartmentId(id, pageable)
            .map(departmentMapper::toServerResponse));
    }

    public DepartmentSummaryResponse getSummary(Long id) {
        var department = requireDepartment(id);
        var totalEmployees = employeeRepository.countByDepartmentId(id);
        var activeEmployees = employeeRepository.countByDepartmentIdAndStatus(
            id, EmploymentStatus.ACTIVE);
        var totalServers = serverRepository.countByDepartmentId(id);
        var activeServers = serverRepository.countByDepartmentIdAndActiveTrue(id);
        var totalScanJobs = scanJobRepository.countByDepartmentId(id);
        var runningScanJobs = scanJobRepository.countByDepartmentIdAndStatus(
            id, ScanJobStatus.RUNNING);

        return new DepartmentSummaryResponse(
            department.getId(),
            department.getDepartmentNumber(),
            department.getDepartmentName(),
            department.getStatus(),
            totalEmployees,
            activeEmployees,
            totalEmployees - activeEmployees,
            totalServers,
            activeServers,
            totalScanJobs,
            runningScanJobs
        );
    }

    private Department requireDepartment(Long id) {
        return departmentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Department " + id + " was not found"));
    }

    private void ensureDepartmentCanBeDeactivated(Department department) {
        var id = department.getId();
        var activeEmployees = employeeRepository.countByDepartmentIdAndStatus(
            id, EmploymentStatus.ACTIVE);
        var activeServers = serverRepository.countByDepartmentIdAndActiveTrue(id);
        var runningScanJobs = scanJobRepository.countByDepartmentIdAndStatus(
            id, ScanJobStatus.RUNNING);
        if (activeEmployees > 0 || activeServers > 0 || runningScanJobs > 0) {
            throw new ResourceConflictException(
                "Department " + department.getDepartmentNumber() + " cannot be deactivated: "
                    + activeEmployees + " active employees, " + activeServers
                    + " active servers and " + runningScanJobs + " running scan jobs remain");
        }
    }

    private void verifyVersion(Department department, Long expectedVersion) {
        if (!Objects.equals(department.getVersion(), expectedVersion)) {
            throw new StaleResourceException(
                "Department " + department.getId() + " has version " + department.getVersion()
                    + ", but request supplied version " + expectedVersion);
        }
    }

    private PageRequest pageRequest(int page, int size, String sort, String direction,
                                    Set<String> allowedSortFields) {
        if (page < 0) {
            throw new InvalidRequestException("Page must be zero or greater");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidRequestException("Page size must be between 1 and " + MAX_PAGE_SIZE);
        }
        if (!allowedSortFields.contains(sort)) {
            throw new InvalidRequestException(
                "Unsupported sort field " + sort + "; allowed values are " + allowedSortFields);
        }

        try {
            return PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(direction), sort));
        }
        catch (IllegalArgumentException exception) {
            throw new InvalidRequestException("Sort direction must be asc or desc");
        }
    }

    private String normalizeNumber(String value) {
        return normalizeRequired(value).toLowerCase(Locale.ROOT);
    }

    private String normalizeRequired(String value) {
        return value.trim();
    }
}
