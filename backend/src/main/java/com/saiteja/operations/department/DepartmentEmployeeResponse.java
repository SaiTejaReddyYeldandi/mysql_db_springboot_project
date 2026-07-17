package com.saiteja.operations.department;

import java.time.LocalDate;

import com.saiteja.operations.employee.EmploymentStatus;

public record DepartmentEmployeeResponse(
    Long id,
    Integer externalEmployeeNumber,
    String firstName,
    String lastName,
    String email,
    LocalDate hireDate,
    EmploymentStatus status,
    String jobTitle,
    Long version
) {
}
