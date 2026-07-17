package com.saiteja.operations.scanjob;

import java.math.BigDecimal;
import java.time.Instant;

public record ScanProgressResponse(
    Long jobId,
    String jobReference,
    ScanJobStatus status,
    Integer totalTargets,
    Integer completedTargets,
    Integer successfulTargets,
    Integer failedTargets,
    BigDecimal progressPercentage,
    boolean terminal,
    Instant startedAt,
    Instant finishedAt,
    Long version
) {
}
