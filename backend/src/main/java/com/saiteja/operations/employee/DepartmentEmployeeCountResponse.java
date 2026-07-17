package com.saiteja.operations.employee;

public record DepartmentEmployeeCountResponse(
    String departmentNumber,
    String departmentName,
    long employeeCount
) {
}
