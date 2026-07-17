package com.saiteja.operations.employee;

import java.time.Instant;

import com.saiteja.operations.server.ServerEnvironment;
import com.saiteja.operations.server.ServerLifecycleStatus;

public record EmployeeServerResponse(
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
    Instant lastSeenAt,
    Long version
) {
}
