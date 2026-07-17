package com.saiteja.operations.employee;

import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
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
import com.saiteja.operations.server.ServerRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class EmployeeService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> EMPLOYEE_SORT_FIELDS = Set.of(
        "id", "externalEmployeeNumber", "firstName", "lastName", "email",
        "hireDate", "status", "departmentNumber", "jobTitle", "createdAt", "updatedAt"
    );
    private static final Map<String, String> EMPLOYEE_SORT_PATHS = Map.of(
        "departmentNumber", "department.departmentNumber"
    );
    private static final Set<String> SERVER_SORT_FIELDS = Set.of(
        "id", "hostname", "environment", "operatingSystem", "region",
        "lifecycleStatus", "active", "lastSeenAt", "createdAt", "updatedAt"
    );

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final ServerRepository serverRepository;
    private final EmployeeMapper employeeMapper;
    private final Clock clock;

    @Autowired
    public EmployeeService(EmployeeRepository employeeRepository,
                           DepartmentRepository departmentRepository,
                           ServerRepository serverRepository,
                           EmployeeMapper employeeMapper) {
        this(employeeRepository, departmentRepository, serverRepository, employeeMapper, Clock.systemUTC());
    }

    EmployeeService(EmployeeRepository employeeRepository,
                    DepartmentRepository departmentRepository,
                    ServerRepository serverRepository,
                    EmployeeMapper employeeMapper,
                    Clock clock) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.serverRepository = serverRepository;
        this.employeeMapper = employeeMapper;
        this.clock = clock;
    }

    @Transactional
    public EmployeeResponse create(EmployeeCreateRequest request) {
        if (employeeRepository.existsByExternalEmployeeNumber(request.externalEmployeeNumber())) {
            throw new ResourceConflictException(
                "Employee number " + request.externalEmployeeNumber() + " already exists");
        }
        var email = normalizeEmail(request.email());
        if (employeeRepository.existsByEmailIgnoreCase(email)) {
            throw new ResourceConflictException("Employee email " + email + " already exists");
        }

        var department = requireActiveDepartment(request.departmentNumber());
        var employee = Employee.create(
            request.externalEmployeeNumber(),
            normalizeRequired(request.firstName()),
            normalizeRequired(request.lastName()),
            email,
            request.hireDate(),
            department,
            normalizeOptional(request.jobTitle()),
            Instant.now(clock)
        );

        return employeeMapper.toResponse(employeeRepository.saveAndFlush(employee));
    }

    public EmployeeResponse getById(Long id) {
        return employeeMapper.toResponse(requireEmployee(id));
    }

    public EmployeeResponse getByEmployeeNumber(Integer employeeNumber) {
        var employee = employeeRepository.findByExternalEmployeeNumber(employeeNumber)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Employee number " + employeeNumber + " was not found"));
        return employeeMapper.toResponse(employee);
    }

    public PageResponse<EmployeeResponse> search(String search, String departmentNumber,
                                                  EmploymentStatus status, String jobTitle,
                                                  int page, int size, String sort,
                                                  String direction) {
        var pageable = employeePageRequest(page, size, sort, direction);
        var specification = EmployeeSpecifications.withFilters(
            search, departmentNumber, status, jobTitle);
        return PageResponse.from(employeeRepository.findAll(specification, pageable)
            .map(employeeMapper::toResponse));
    }

    @Transactional
    public EmployeeResponse update(Long id, EmployeeUpdateRequest request) {
        var employee = requireEmployee(id);
        verifyVersion(employee, request.version());
        var email = normalizeEmail(request.email());
        if (employeeRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ResourceConflictException("Employee email " + email + " already exists");
        }

        employee.updateDetails(
            normalizeRequired(request.firstName()),
            normalizeRequired(request.lastName()),
            email,
            request.hireDate(),
            normalizeOptional(request.jobTitle()),
            Instant.now(clock)
        );
        employeeRepository.flush();
        return employeeMapper.toResponse(employee);
    }

    @Transactional
    public EmployeeResponse changeStatus(Long id, EmployeeStatusUpdateRequest request) {
        var employee = requireEmployee(id);
        verifyVersion(employee, request.version());
        employee.changeStatus(request.status(), Instant.now(clock));
        employeeRepository.flush();
        return employeeMapper.toResponse(employee);
    }

    @Transactional
    public EmployeeResponse transferDepartment(Long id, EmployeeDepartmentUpdateRequest request) {
        var employee = requireEmployee(id);
        verifyVersion(employee, request.version());
        var department = requireActiveDepartment(request.departmentNumber());
        employee.transferTo(department, Instant.now(clock));
        employeeRepository.flush();
        return employeeMapper.toResponse(employee);
    }

    public PageResponse<EmployeeServerResponse> getServers(Long id, int page, int size,
                                                            String sort, String direction) {
        requireEmployee(id);
        var pageable = serverPageRequest(page, size, sort, direction);
        return PageResponse.from(serverRepository.findByOwnerId(id, pageable)
            .map(employeeMapper::toServerResponse));
    }

    @Transactional
    public EmployeeBatchStatusResponse changeStatuses(EmployeeBatchStatusRequest request) {
        var seenIds = new HashSet<Long>();
        for (var item : request.employees()) {
            if (!seenIds.add(item.id())) {
                throw new InvalidRequestException("Employee batch contains duplicate ID " + item.id());
            }
        }

        var employees = request.employees().stream().map(item -> {
            var employee = requireEmployee(item.id());
            verifyVersion(employee, item.version());
            return employee;
        }).toList();

        var now = Instant.now(clock);
        employees.forEach(employee -> employee.changeStatus(request.status(), now));
        employeeRepository.flush();
        return new EmployeeBatchStatusResponse(
            employees.size(), request.status(), employees.stream().map(Employee::getId).toList());
    }

    public EmployeeStatisticsResponse getStatistics() {
        var departments = employeeRepository.countEmployeesByDepartment().stream()
            .map(count -> new DepartmentEmployeeCountResponse(
                count.getDepartmentNumber(), count.getDepartmentName(), count.getEmployeeCount()))
            .toList();
        return new EmployeeStatisticsResponse(
            employeeRepository.count(),
            employeeRepository.countByStatus(EmploymentStatus.ACTIVE),
            employeeRepository.countByStatus(EmploymentStatus.INACTIVE),
            employeeRepository.countByDepartmentIsNull(),
            departments
        );
    }

    private Employee requireEmployee(Long id) {
        return employeeRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Employee " + id + " was not found"));
    }

    private Department requireActiveDepartment(String departmentNumber) {
        var normalizedNumber = normalizeRequired(departmentNumber);
        var department = departmentRepository.findByDepartmentNumber(normalizedNumber)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Department " + normalizedNumber + " was not found"));
        if (department.getStatus() != DepartmentStatus.ACTIVE) {
            throw new ResourceConflictException(
                "Department " + normalizedNumber + " is not active");
        }
        return department;
    }

    private void verifyVersion(Employee employee, Long expectedVersion) {
        if (!Objects.equals(employee.getVersion(), expectedVersion)) {
            throw new StaleResourceException(
                "Employee " + employee.getId() + " has version " + employee.getVersion()
                    + ", but request supplied version " + expectedVersion);
        }
    }

    private PageRequest employeePageRequest(int page, int size, String sort, String direction) {
        validatePage(page, size);
        validateSort(sort, EMPLOYEE_SORT_FIELDS);
        var property = EMPLOYEE_SORT_PATHS.getOrDefault(sort, sort);
        return PageRequest.of(page, size, Sort.by(parseDirection(direction), property));
    }

    private PageRequest serverPageRequest(int page, int size, String sort, String direction) {
        validatePage(page, size);
        validateSort(sort, SERVER_SORT_FIELDS);
        return PageRequest.of(page, size, Sort.by(parseDirection(direction), sort));
    }

    private void validatePage(int page, int size) {
        if (page < 0) {
            throw new InvalidRequestException("Page must be zero or greater");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidRequestException("Page size must be between 1 and " + MAX_PAGE_SIZE);
        }
    }

    private void validateSort(String sort, Set<String> allowedFields) {
        if (!allowedFields.contains(sort)) {
            throw new InvalidRequestException(
                "Unsupported sort field " + sort + "; allowed values are " + allowedFields);
        }
    }

    private Sort.Direction parseDirection(String direction) {
        try {
            return Sort.Direction.fromString(direction);
        }
        catch (IllegalArgumentException exception) {
            throw new InvalidRequestException("Sort direction must be asc or desc");
        }
    }

    private String normalizeEmail(String value) {
        return normalizeRequired(value).toLowerCase(Locale.ROOT);
    }

    private String normalizeRequired(String value) {
        return value.trim();
    }

    private String normalizeOptional(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
