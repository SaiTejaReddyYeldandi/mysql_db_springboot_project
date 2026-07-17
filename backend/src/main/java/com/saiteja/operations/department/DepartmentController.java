package com.saiteja.operations.department;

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
@RequestMapping("/api/v1/departments")
@Tag(name = "Departments", description = "Department lifecycle, relationships and operational summaries")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @PostMapping
    @Operation(summary = "Create a department")
    public ResponseEntity<DepartmentResponse> create(
            @Valid @RequestBody DepartmentCreateRequest request) {
        var response = departmentService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/departments/" + response.id())).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a department by ID")
    public DepartmentResponse getById(@PathVariable @Positive Long id) {
        return departmentService.getById(id);
    }

    @GetMapping
    @Operation(summary = "Search, filter, sort and paginate departments")
    public PageResponse<DepartmentResponse> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) DepartmentStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "departmentNumber") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        return departmentService.search(search, status, page, size, sort, direction);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a department name")
    public DepartmentResponse update(@PathVariable @Positive Long id,
                                     @Valid @RequestBody DepartmentUpdateRequest request) {
        return departmentService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or safely deactivate a department")
    public DepartmentResponse changeStatus(
            @PathVariable @Positive Long id,
            @Valid @RequestBody DepartmentStatusUpdateRequest request) {
        return departmentService.changeStatus(id, request);
    }

    @GetMapping("/{id}/employees")
    @Operation(summary = "Page through employees in a department")
    public PageResponse<DepartmentEmployeeResponse> getEmployees(
            @PathVariable @Positive Long id,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "lastName") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        return departmentService.getEmployees(id, page, size, sort, direction);
    }

    @GetMapping("/{id}/servers")
    @Operation(summary = "Page through servers assigned to a department")
    public PageResponse<DepartmentServerResponse> getServers(
            @PathVariable @Positive Long id,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "hostname") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        return departmentService.getServers(id, page, size, sort, direction);
    }

    @GetMapping("/{id}/summary")
    @Operation(summary = "Get a department operational summary")
    public DepartmentSummaryResponse getSummary(@PathVariable @Positive Long id) {
        return departmentService.getSummary(id);
    }
}
