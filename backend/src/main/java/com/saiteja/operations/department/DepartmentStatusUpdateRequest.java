package com.saiteja.operations.department;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record DepartmentStatusUpdateRequest(
    @NotNull DepartmentStatus status,
    @NotNull @PositiveOrZero Long version
) {
}
