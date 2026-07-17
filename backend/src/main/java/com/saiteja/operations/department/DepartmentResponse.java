package com.saiteja.operations.department;

import java.time.Instant;

public record DepartmentResponse(
    Long id,
    String departmentNumber,
    String departmentName,
    DepartmentStatus status,
    Long version,
    Instant createdAt,
    Instant updatedAt
) {
}
