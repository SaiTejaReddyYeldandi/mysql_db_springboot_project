package com.saiteja.operations.scanjob;

import java.math.BigDecimal;
import java.time.Instant;

public record ScanProgressEventResponse(
    Long id,
    Short eventSequence,
    Integer completedTargets,
    Integer totalTargets,
    BigDecimal progressPercentage,
    ScanJobStatus status,
    Instant recordedAt
) {
}
