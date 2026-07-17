package com.saiteja.operations.scanjob;

public record ScanJobStatusCountResponse(
    ScanJobStatus status,
    long jobCount
) {
}
