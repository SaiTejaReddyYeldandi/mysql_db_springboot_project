package com.saiteja.operations.server;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.saiteja.operations.common.api.PageResponse;
import com.saiteja.operations.common.error.InvalidRequestException;
import com.saiteja.operations.common.error.ResourceConflictException;
import com.saiteja.operations.common.error.ResourceNotFoundException;
import com.saiteja.operations.common.error.StaleResourceException;
import com.saiteja.operations.department.Department;
import com.saiteja.operations.department.DepartmentRepository;
import com.saiteja.operations.department.DepartmentStatus;
import com.saiteja.operations.employee.Employee;
import com.saiteja.operations.employee.EmployeeRepository;
import com.saiteja.operations.employee.EmploymentStatus;
import com.saiteja.operations.scanjob.ScanJobTargetRepository;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ServerService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<Short> ALLOWED_CPU_CORES = Set.of(
        (short) 2, (short) 4, (short) 8, (short) 16, (short) 32, (short) 64);
    private static final Set<Short> ALLOWED_MEMORY_GB = Set.of(
        (short) 4, (short) 8, (short) 16, (short) 32,
        (short) 64, (short) 128, (short) 256);
    private static final Set<String> SERVER_SORT_FIELDS = Set.of(
        "id", "hostname", "environment", "operatingSystem", "region",
        "lifecycleStatus", "active", "cpuCores", "memoryGb", "lastSeenAt",
        "createdAt", "updatedAt"
    );
    private static final Map<ServerLifecycleStatus, Set<ServerLifecycleStatus>> LIFECYCLE_TRANSITIONS = Map.of(
        ServerLifecycleStatus.PROVISIONING, Set.of(
            ServerLifecycleStatus.ONLINE, ServerLifecycleStatus.OFFLINE, ServerLifecycleStatus.RETIRED),
        ServerLifecycleStatus.ONLINE, Set.of(
            ServerLifecycleStatus.MAINTENANCE, ServerLifecycleStatus.OFFLINE, ServerLifecycleStatus.RETIRED),
        ServerLifecycleStatus.MAINTENANCE, Set.of(
            ServerLifecycleStatus.ONLINE, ServerLifecycleStatus.OFFLINE, ServerLifecycleStatus.RETIRED),
        ServerLifecycleStatus.OFFLINE, Set.of(
            ServerLifecycleStatus.ONLINE, ServerLifecycleStatus.MAINTENANCE, ServerLifecycleStatus.RETIRED),
        ServerLifecycleStatus.RETIRED, Set.of()
    );

    private final ServerRepository serverRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final ScanJobTargetRepository scanJobTargetRepository;
    private final ServerMapper serverMapper;

    public ServerService(ServerRepository serverRepository,
                         EmployeeRepository employeeRepository,
                         DepartmentRepository departmentRepository,
                         ScanJobTargetRepository scanJobTargetRepository,
                         ServerMapper serverMapper) {
        this.serverRepository = serverRepository;
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.scanJobTargetRepository = scanJobTargetRepository;
        this.serverMapper = serverMapper;
    }

    @Transactional
    public ServerResponse create(ServerCreateRequest request) {
        validateHardware(request.cpuCores(), request.memoryGb());
        var hostname = normalizeHostname(request.hostname());
        var ipAddress = parseIpAddress(request.ipAddress());
        ensureUniqueIdentity(hostname, ipAddress, null);
        var assignment = requireValidAssignment(
            request.ownerEmployeeNumber(), request.departmentNumber());

        var server = Server.create(
            hostname,
            ipAddress,
            request.environment(),
            normalizeRequired(request.operatingSystem()),
            normalizeRegion(request.region()),
            request.cpuCores(),
            request.memoryGb(),
            assignment.owner(),
            assignment.department(),
            request.lastSeenAt()
        );
        return serverMapper.toResponse(serverRepository.saveAndFlush(server));
    }

    public ServerResponse getById(Long id) {
        return serverMapper.toResponse(requireServer(id));
    }

    public PageResponse<ServerResponse> search(
            String search, ServerEnvironment environment, String region,
            ServerLifecycleStatus lifecycleStatus, Boolean active,
            Integer ownerEmployeeNumber, String departmentNumber,
            int page, int size, String sort, String direction) {
        var pageable = serverPageRequest(page, size, sort, direction);
        var specification = ServerSpecifications.withFilters(
            search, environment, region, lifecycleStatus, active,
            ownerEmployeeNumber, departmentNumber);
        return PageResponse.from(serverRepository.findAll(specification, pageable)
            .map(serverMapper::toResponse));
    }

    @Transactional
    public ServerResponse update(Long id, ServerUpdateRequest request) {
        validateHardware(request.cpuCores(), request.memoryGb());
        var server = requireServer(id);
        verifyVersion(server, request.version());
        var hostname = normalizeHostname(request.hostname());
        var ipAddress = parseIpAddress(request.ipAddress());
        ensureUniqueIdentity(hostname, ipAddress, id);
        var assignment = requireValidAssignment(
            request.ownerEmployeeNumber(), request.departmentNumber());

        server.updateDetails(
            hostname,
            ipAddress,
            request.environment(),
            normalizeRequired(request.operatingSystem()),
            normalizeRegion(request.region()),
            request.cpuCores(),
            request.memoryGb(),
            assignment.owner(),
            assignment.department(),
            request.lastSeenAt()
        );
        serverRepository.flush();
        return serverMapper.toResponse(server);
    }

    @Transactional
    public void delete(Long id, Long expectedVersion) {
        var server = requireServer(id);
        verifyVersion(server, expectedVersion);
        var scanHistoryCount = scanJobTargetRepository.countByServerId(id);
        if (scanHistoryCount > 0) {
            throw new ResourceConflictException(
                "Server " + id + " cannot be deleted because " + scanHistoryCount
                    + " scan target records reference it");
        }
        serverRepository.delete(server);
        serverRepository.flush();
    }

    @Transactional
    public ServerResponse changeActivation(Long id, ServerActivationRequest request) {
        var server = requireServer(id);
        verifyVersion(server, request.version());
        if (request.active() && server.getLifecycleStatus() == ServerLifecycleStatus.RETIRED) {
            throw new ResourceConflictException("A retired server cannot be activated");
        }
        server.changeActivation(request.active());
        serverRepository.flush();
        return serverMapper.toResponse(server);
    }

    @Transactional
    public ServerResponse changeLifecycle(Long id, ServerLifecycleRequest request) {
        var server = requireServer(id);
        verifyVersion(server, request.version());
        validateLifecycleTransition(server, request.lifecycleStatus());
        server.changeLifecycle(request.lifecycleStatus());
        serverRepository.flush();
        return serverMapper.toResponse(server);
    }

    public PageResponse<ServerResponse> getByOwner(Integer employeeNumber,
                                                    int page, int size,
                                                    String sort, String direction) {
        if (!employeeRepository.existsByExternalEmployeeNumber(employeeNumber)) {
            throw new ResourceNotFoundException(
                "Employee number " + employeeNumber + " was not found");
        }
        var pageable = serverPageRequest(page, size, sort, direction);
        return PageResponse.from(serverRepository
            .findByOwnerExternalEmployeeNumber(employeeNumber, pageable)
            .map(serverMapper::toResponse));
    }

    @Transactional
    public ServerBatchLifecycleResponse changeLifecycles(ServerBatchLifecycleRequest request) {
        var seenIds = new HashSet<Long>();
        for (var item : request.servers()) {
            if (!seenIds.add(item.id())) {
                throw new InvalidRequestException("Server batch contains duplicate ID " + item.id());
            }
        }

        var servers = request.servers().stream().map(item -> {
            var server = requireServer(item.id());
            verifyVersion(server, item.version());
            validateLifecycleTransition(server, request.lifecycleStatus());
            return server;
        }).toList();

        servers.forEach(server -> server.changeLifecycle(request.lifecycleStatus()));
        serverRepository.flush();
        return new ServerBatchLifecycleResponse(
            servers.size(), request.lifecycleStatus(), servers.stream().map(Server::getId).toList());
    }

    public ServerStatisticsResponse getStatistics() {
        var totalServers = serverRepository.count();
        var activeServers = serverRepository.countByActiveTrue();
        var environments = serverRepository.countByEnvironment().stream()
            .map(count -> new ServerEnvironmentCountResponse(
                count.getEnvironment(), count.getServerCount()))
            .toList();
        var lifecycleStatuses = serverRepository.countByLifecycleStatus().stream()
            .map(count -> new ServerLifecycleCountResponse(
                count.getLifecycleStatus(), count.getServerCount()))
            .toList();
        var regions = serverRepository.countByRegion().stream()
            .map(count -> new ServerRegionCountResponse(count.getRegion(), count.getServerCount()))
            .toList();
        return new ServerStatisticsResponse(
            totalServers, activeServers, totalServers - activeServers,
            environments, lifecycleStatuses, regions);
    }

    private Server requireServer(Long id) {
        return serverRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Server " + id + " was not found"));
    }

    private ServerAssignment requireValidAssignment(Integer employeeNumber,
                                                     String departmentNumber) {
        var normalizedDepartment = normalizeRequired(departmentNumber).toLowerCase(Locale.ROOT);
        var employee = employeeRepository.findByExternalEmployeeNumber(employeeNumber)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Employee number " + employeeNumber + " was not found"));
        if (employee.getStatus() != EmploymentStatus.ACTIVE) {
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
        if (employee.getDepartment() == null
                || !employee.getDepartment().getDepartmentNumber().equals(normalizedDepartment)) {
            throw new ResourceConflictException(
                "Employee number " + employeeNumber + " is not assigned to department "
                    + normalizedDepartment);
        }
        return new ServerAssignment(employee, department);
    }

    private void ensureUniqueIdentity(String hostname, byte[] ipAddress, Long excludedId) {
        var hostnameExists = excludedId == null
            ? serverRepository.existsByHostnameIgnoreCase(hostname)
            : serverRepository.existsByHostnameIgnoreCaseAndIdNot(hostname, excludedId);
        if (hostnameExists) {
            throw new ResourceConflictException("Server hostname " + hostname + " already exists");
        }
        var ipExists = excludedId == null
            ? serverRepository.existsByIpAddress(ipAddress)
            : serverRepository.existsByIpAddressAndIdNot(ipAddress, excludedId);
        if (ipExists) {
            throw new ResourceConflictException(
                "Server IP address " + formatIpAddress(ipAddress) + " already exists");
        }
    }

    private void validateHardware(Short cpuCores, Short memoryGb) {
        if (!ALLOWED_CPU_CORES.contains(cpuCores)) {
            throw new InvalidRequestException("CPU cores must be one of " + ALLOWED_CPU_CORES);
        }
        if (!ALLOWED_MEMORY_GB.contains(memoryGb)) {
            throw new InvalidRequestException("Memory GB must be one of " + ALLOWED_MEMORY_GB);
        }
    }

    private void validateLifecycleTransition(Server server, ServerLifecycleStatus target) {
        var current = server.getLifecycleStatus();
        if (current == target) {
            throw new InvalidRequestException(
                "Server " + server.getId() + " is already in lifecycle state " + target);
        }
        if (!LIFECYCLE_TRANSITIONS.get(current).contains(target)) {
            throw new ResourceConflictException(
                "Server lifecycle transition from " + current + " to " + target + " is not allowed");
        }
    }

    private void verifyVersion(Server server, Long expectedVersion) {
        if (!Objects.equals(server.getVersion(), expectedVersion)) {
            throw new StaleResourceException(
                "Server " + server.getId() + " has version " + server.getVersion()
                    + ", but request supplied version " + expectedVersion);
        }
    }

    private PageRequest serverPageRequest(int page, int size, String sort, String direction) {
        if (page < 0) {
            throw new InvalidRequestException("Page must be zero or greater");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidRequestException("Page size must be between 1 and " + MAX_PAGE_SIZE);
        }
        if (!SERVER_SORT_FIELDS.contains(sort)) {
            throw new InvalidRequestException(
                "Unsupported sort field " + sort + "; allowed values are " + SERVER_SORT_FIELDS);
        }
        try {
            return PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(direction), sort));
        }
        catch (IllegalArgumentException exception) {
            throw new InvalidRequestException("Sort direction must be asc or desc");
        }
    }

    private byte[] parseIpAddress(String value) {
        var normalized = normalizeRequired(value);
        if (!normalized.matches("[0-9.]+") && !normalized.matches("[0-9a-fA-F:]+")) {
            throw new InvalidRequestException("IP address must be a literal IPv4 or IPv6 address");
        }
        try {
            return InetAddress.getByName(normalized).getAddress();
        }
        catch (UnknownHostException exception) {
            throw new InvalidRequestException("IP address must be a valid IPv4 or IPv6 address");
        }
    }

    private String formatIpAddress(byte[] address) {
        try {
            return InetAddress.getByAddress(address).getHostAddress();
        }
        catch (UnknownHostException exception) {
            throw new IllegalStateException("Invalid parsed IP address", exception);
        }
    }

    private String normalizeHostname(String value) {
        return normalizeRequired(value).toLowerCase(Locale.ROOT);
    }

    private String normalizeRegion(String value) {
        return normalizeRequired(value).toLowerCase(Locale.ROOT);
    }

    private String normalizeRequired(String value) {
        return value.trim();
    }

    private record ServerAssignment(Employee owner, Department department) {
    }
}
