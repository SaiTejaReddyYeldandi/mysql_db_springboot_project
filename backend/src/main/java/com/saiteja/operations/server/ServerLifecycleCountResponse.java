package com.saiteja.operations.server;

public record ServerLifecycleCountResponse(
    ServerLifecycleStatus lifecycleStatus,
    long serverCount
) {
}
