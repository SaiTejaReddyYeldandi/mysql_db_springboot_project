package com.saiteja.operations.server;

public record ServerEnvironmentCountResponse(
    ServerEnvironment environment,
    long serverCount
) {
}
