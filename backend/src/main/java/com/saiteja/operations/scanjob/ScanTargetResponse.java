package com.saiteja.operations.scanjob;

import java.time.Instant;

public record ScanTargetResponse(
    Long id,
    Long serverId,
    String hostname,
    String ipAddress,
    Short targetSequence,
    ScanTargetStatus status,
    Short attemptCount,
    Instant startedAt,
    Instant finishedAt
) {
}
