package com.saiteja.operations.employee;

import java.util.List;

public record EmployeeStatisticsResponse(
    long totalEmployees,
    long activeEmployees,
    long inactiveEmployees,
    long unassignedEmployees,
    List<DepartmentEmployeeCountResponse> departments
) {
}
