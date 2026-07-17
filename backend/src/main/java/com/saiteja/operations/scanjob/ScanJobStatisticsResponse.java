package com.saiteja.operations.scanjob;

import java.util.List;

public record ScanJobStatisticsResponse(
    long totalJobs,
    List<ScanJobStatusCountResponse> statuses,
    long totalTargets,
    long successfulTargets,
    long failedTargets,
    double averageFinishedDurationMs
) {
}
