package com.saiteja.operations.server;

import java.time.Instant;

public record ServerResponse(
    Long id,
    String hostname,
    String ipAddress,
    ServerEnvironment environment,
    String operatingSystem,
    String region,
    ServerLifecycleStatus lifecycleStatus,
    boolean active,
    Short cpuCores,
    Short memoryGb,
    Integer ownerEmployeeNumber,
    String ownerName,
    String departmentNumber,
    String departmentName,
    Instant lastSeenAt,
    String sourceSystem,
    Long version,
    Instant createdAt,
    Instant updatedAt
) {
}
