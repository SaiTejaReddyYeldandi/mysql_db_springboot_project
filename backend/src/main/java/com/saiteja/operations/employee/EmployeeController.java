package com.saiteja.operations.employee;

import java.net.URI;

import com.saiteja.operations.common.api.PageResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/employees")
@Tag(name = "Employees", description = "Employee lifecycle, search, relationships and statistics")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @PostMapping
    @Operation(summary = "Create an employee")
    public ResponseEntity<EmployeeResponse> create(@Valid @RequestBody EmployeeCreateRequest request) {
        var response = employeeService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/employees/" + response.id())).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an employee by internal ID")
    public EmployeeResponse getById(@PathVariable @Positive Long id) {
        return employeeService.getById(id);
    }

    @GetMapping
    @Operation(summary = "Search, filter, sort and paginate employees")
    public PageResponse<EmployeeResponse> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String departmentNumber,
            @RequestParam(required = false) EmploymentStatus status,
            @RequestParam(required = false) String jobTitle,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        return employeeService.search(
            search, departmentNumber, status, jobTitle, page, size, sort, direction);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update editable employee details")
    public EmployeeResponse update(@PathVariable @Positive Long id,
                                   @Valid @RequestBody EmployeeUpdateRequest request) {
        return employeeService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or deactivate an employee")
    public EmployeeResponse changeStatus(@PathVariable @Positive Long id,
                                         @Valid @RequestBody EmployeeStatusUpdateRequest request) {
        return employeeService.changeStatus(id, request);
    }

    @PatchMapping("/{id}/department")
    @Operation(summary = "Transfer an employee to an active department")
    public EmployeeResponse transferDepartment(
            @PathVariable @Positive Long id,
            @Valid @RequestBody EmployeeDepartmentUpdateRequest request) {
        return employeeService.transferDepartment(id, request);
    }

    @GetMapping("/by-number/{employeeNumber}")
    @Operation(summary = "Get an employee by external employee number")
    public EmployeeResponse getByEmployeeNumber(@PathVariable @Positive Integer employeeNumber) {
        return employeeService.getByEmployeeNumber(employeeNumber);
    }

    @GetMapping("/{id}/servers")
    @Operation(summary = "Page through servers owned by an employee")
    public PageResponse<EmployeeServerResponse> getServers(
            @PathVariable @Positive Long id,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "hostname") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        return employeeService.getServers(id, page, size, sort, direction);
    }

    @PostMapping("/batch/status")
    @Operation(summary = "Apply a status change to selected employees")
    public EmployeeBatchStatusResponse changeStatuses(
            @Valid @RequestBody EmployeeBatchStatusRequest request) {
        return employeeService.changeStatuses(request);
    }

    @GetMapping("/statistics")
    @Operation(summary = "Get employee counts by status and department")
    public EmployeeStatisticsResponse getStatistics() {
        return employeeService.getStatistics();
    }
}
