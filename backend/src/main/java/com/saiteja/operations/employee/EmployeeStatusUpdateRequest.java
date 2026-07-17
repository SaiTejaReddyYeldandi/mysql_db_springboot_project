package com.saiteja.operations.employee;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record EmployeeStatusUpdateRequest(
    @NotNull EmploymentStatus status,
    @NotNull @PositiveOrZero Long version
) {
}
