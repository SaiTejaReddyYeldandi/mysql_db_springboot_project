package com.saiteja.operations.server;

public record ServerRegionCountResponse(
    String region,
    long serverCount
) {
}
