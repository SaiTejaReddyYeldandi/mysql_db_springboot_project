package com.saiteja.operations.scanjob;

import java.time.Instant;

public record ScanErrorResponse(
    Long id,
    Long targetId,
    Long serverId,
    String hostname,
    String errorCode,
    String errorMessage,
    boolean retryable,
    Instant occurredAt
) {
}
