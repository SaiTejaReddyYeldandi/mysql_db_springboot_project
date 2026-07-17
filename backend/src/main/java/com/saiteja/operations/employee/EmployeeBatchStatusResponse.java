package com.saiteja.operations.employee;

import java.util.List;

public record EmployeeBatchStatusResponse(
    int updatedCount,
    EmploymentStatus status,
    List<Long> employeeIds
) {
}
