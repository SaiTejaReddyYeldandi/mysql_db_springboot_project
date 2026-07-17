package com.saiteja.operations.department;

public record DepartmentSummaryResponse(
    Long departmentId,
    String departmentNumber,
    String departmentName,
    DepartmentStatus status,
    long totalEmployees,
    long activeEmployees,
    long inactiveEmployees,
    long totalServers,
    long activeServers,
    long totalScanJobs,
    long runningScanJobs
) {
}
