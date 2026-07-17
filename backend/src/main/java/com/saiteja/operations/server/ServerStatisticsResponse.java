package com.saiteja.operations.server;

import java.util.List;

public record ServerStatisticsResponse(
    long totalServers,
    long activeServers,
    long inactiveServers,
    List<ServerEnvironmentCountResponse> environments,
    List<ServerLifecycleCountResponse> lifecycleStatuses,
    List<ServerRegionCountResponse> regions
) {
}
