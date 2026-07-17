package com.saiteja.operations.scanjob;

import java.math.BigDecimal;
import java.time.Instant;

public record ScanResultResponse(
    Long id,
    Long targetId,
    Long serverId,
    String hostname,
    ScanOutcome outcome,
    BigDecimal riskScore,
    Short criticalFindings,
    Short highFindings,
    Short mediumFindings,
    Short lowFindings,
    Integer durationMs,
    Instant scannedAt
) {
}
