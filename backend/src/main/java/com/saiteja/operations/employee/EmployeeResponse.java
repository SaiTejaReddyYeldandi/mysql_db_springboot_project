package com.saiteja.operations.employee;

import java.time.Instant;
import java.time.LocalDate;

public record EmployeeResponse(
    Long id,
    Integer externalEmployeeNumber,
    String firstName,
    String lastName,
    String email,
    LocalDate hireDate,
    EmploymentStatus status,
    String departmentNumber,
    String departmentName,
    String jobTitle,
    String sourceSystem,
    Instant synchronizedAt,
    Long version,
    Instant createdAt,
    Instant updatedAt
) {
}
