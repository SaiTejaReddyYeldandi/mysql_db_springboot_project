package com.saiteja.operations.scanjob;

import java.math.BigDecimal;
import java.time.Instant;

public record ScanJobResponse(
    Long id,
    String jobReference,
    Integer requestedByEmployeeNumber,
    String requestedByName,
    String departmentNumber,
    String departmentName,
    ScanJobStatus status,
    Integer totalTargets,
    Integer completedTargets,
    Integer successfulTargets,
    Integer failedTargets,
    BigDecimal progressPercentage,
    Long retryOfJobId,
    Instant startedAt,
    Instant finishedAt,
    Long version,
    Instant createdAt,
    Instant updatedAt
) {
}
