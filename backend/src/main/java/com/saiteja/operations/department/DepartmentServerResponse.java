package com.saiteja.operations.department;

import java.time.Instant;

import com.saiteja.operations.server.ServerEnvironment;
import com.saiteja.operations.server.ServerLifecycleStatus;

public record DepartmentServerResponse(
    Long id,
    String hostname,
    String ipAddress,
    ServerEnvironment environment,
    String operatingSystem,
    String region,
    ServerLifecycleStatus lifecycleStatus,
    boolean active,
    Integer ownerEmployeeNumber,
    Instant lastSeenAt,
    Long version
) {
}
