package com.saiteja.operations.scanjob;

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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/scan-jobs")
@Tag(name = "Scan Jobs", description = "Asynchronous fictional server scans, progress and results")
public class ScanJobController {

    private final ScanJobService scanJobService;

    public ScanJobController(ScanJobService scanJobService) {
        this.scanJobService = scanJobService;
    }

    @PostMapping
    @Operation(summary = "Create and asynchronously start a scan job")
    public ResponseEntity<ScanJobResponse> create(
            @Valid @RequestBody ScanJobCreateRequest request) {
        var response = scanJobService.create(request);
        return ResponseEntity.accepted()
            .location(URI.create("/api/v1/scan-jobs/" + response.id()))
            .body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get scan-job metadata and counters")
    public ScanJobResponse getById(@PathVariable @Positive Long id) {
        return scanJobService.getById(id);
    }

    @GetMapping
    @Operation(summary = "Search, filter, sort and paginate scan jobs")
    public PageResponse<ScanJobResponse> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) ScanJobStatus status,
            @RequestParam(required = false) String departmentNumber,
            @RequestParam(required = false) @Positive Integer requestedByEmployeeNumber,
            @RequestParam(required = false) Boolean retry,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "desc") String direction) {
        return scanJobService.search(
            search, status, departmentNumber, requestedByEmployeeNumber, retry,
            page, size, sort, direction);
    }

    @GetMapping("/{id}/progress")
    @Operation(summary = "Get the latest polling-friendly progress snapshot")
    public ScanProgressResponse getProgress(@PathVariable @Positive Long id) {
        return scanJobService.getProgress(id);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a running scan job")
    public ScanProgressResponse cancel(@PathVariable @Positive Long id) {
        return scanJobService.cancel(id);
    }

    @PostMapping("/{id}/retry")
    @Operation(summary = "Retry failed or incomplete targets as a new job")
    public ResponseEntity<ScanJobResponse> retry(@PathVariable @Positive Long id) {
        var response = scanJobService.retry(id);
        return ResponseEntity.accepted()
            .location(URI.create("/api/v1/scan-jobs/" + response.id()))
            .body(response);
    }

    @GetMapping("/{id}/targets")
    @Operation(summary = "Page through scan targets and target states")
    public PageResponse<ScanTargetResponse> getTargets(
            @PathVariable @Positive Long id,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "targetSequence") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        return scanJobService.getTargets(id, page, size, sort, direction);
    }

    @GetMapping("/{id}/results")
    @Operation(summary = "Page through completed scan results")
    public PageResponse<ScanResultResponse> getResults(
            @PathVariable @Positive Long id,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        return scanJobService.getResults(id, page, size, sort, direction);
    }

    @GetMapping("/{id}/errors")
    @Operation(summary = "Page through failed-target errors")
    public PageResponse<ScanErrorResponse> getErrors(
            @PathVariable @Positive Long id,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        return scanJobService.getErrors(id, page, size, sort, direction);
    }

    @GetMapping("/{id}/progress-events")
    @Operation(summary = "Read the ordered progress-event history")
    public PageResponse<ScanProgressEventResponse> getProgressEvents(
            @PathVariable @Positive Long id,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "eventSequence") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        return scanJobService.getProgressEvents(id, page, size, sort, direction);
    }

    @PostMapping("/batch/cancel")
    @Operation(summary = "Cancel selected running scan jobs atomically")
    public ScanJobBatchCancelResponse cancelBatch(
            @Valid @RequestBody ScanJobBatchCancelRequest request) {
        return scanJobService.cancelBatch(request);
    }

    @GetMapping("/statistics")
    @Operation(summary = "Get scan counts, durations and success/failure totals")
    public ScanJobStatisticsResponse getStatistics() {
        return scanJobService.getStatistics();
    }
}
