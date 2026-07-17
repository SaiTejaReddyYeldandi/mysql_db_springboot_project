package com.saiteja.operations.server;

import java.net.URI;

import com.saiteja.operations.common.api.PageResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/v1/servers")
@Tag(name = "Servers", description = "Fictional server inventory, ownership and lifecycle operations")
public class ServerController {

    private final ServerService serverService;

    public ServerController(ServerService serverService) {
        this.serverService = serverService;
    }

    @PostMapping
    @Operation(summary = "Register a fictional or demo server")
    public ResponseEntity<ServerResponse> create(@Valid @RequestBody ServerCreateRequest request) {
        var response = serverService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/servers/" + response.id())).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a server by internal ID")
    public ServerResponse getById(@PathVariable @Positive Long id) {
        return serverService.getById(id);
    }

    @GetMapping
    @Operation(summary = "Search, filter, sort and paginate servers")
    public PageResponse<ServerResponse> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) ServerEnvironment environment,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) ServerLifecycleStatus lifecycleStatus,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) @Positive Integer ownerEmployeeNumber,
            @RequestParam(required = false) String departmentNumber,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        return serverService.search(
            search, environment, region, lifecycleStatus, active,
            ownerEmployeeNumber, departmentNumber, page, size, sort, direction);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update editable server details and assignment")
    public ServerResponse update(@PathVariable @Positive Long id,
                                 @Valid @RequestBody ServerUpdateRequest request) {
        return serverService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a versioned server only when it has no scan history")
    public ResponseEntity<Void> delete(
            @PathVariable @Positive Long id,
            @RequestParam @PositiveOrZero Long version) {
        serverService.delete(id, version);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/activation")
    @Operation(summary = "Activate or deactivate a non-retired server")
    public ServerResponse changeActivation(
            @PathVariable @Positive Long id,
            @Valid @RequestBody ServerActivationRequest request) {
        return serverService.changeActivation(id, request);
    }

    @PatchMapping("/{id}/lifecycle")
    @Operation(summary = "Apply a validated server lifecycle transition")
    public ServerResponse changeLifecycle(
            @PathVariable @Positive Long id,
            @Valid @RequestBody ServerLifecycleRequest request) {
        return serverService.changeLifecycle(id, request);
    }

    @GetMapping("/by-owner/{employeeNumber}")
    @Operation(summary = "Page through servers owned by an employee")
    public PageResponse<ServerResponse> getByOwner(
            @PathVariable @Positive Integer employeeNumber,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "hostname") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        return serverService.getByOwner(employeeNumber, page, size, sort, direction);
    }

    @PostMapping("/batch/lifecycle")
    @Operation(summary = "Apply one validated lifecycle transition to selected servers")
    public ServerBatchLifecycleResponse changeLifecycles(
            @Valid @RequestBody ServerBatchLifecycleRequest request) {
        return serverService.changeLifecycles(request);
    }

    @GetMapping("/statistics")
    @Operation(summary = "Get server totals by region, environment and lifecycle")
    public ServerStatisticsResponse getStatistics() {
        return serverService.getStatistics();
    }
}
