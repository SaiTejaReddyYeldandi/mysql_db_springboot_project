package com.saiteja.operations.server;

import java.util.List;

public record ServerBatchLifecycleResponse(
    int updatedCount,
    ServerLifecycleStatus lifecycleStatus,
    List<Long> serverIds
) {
}
