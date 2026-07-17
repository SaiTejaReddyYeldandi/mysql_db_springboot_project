package com.saiteja.operations.employee;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record EmployeeVersionRequest(
    @NotNull @Positive Long id,
    @NotNull @PositiveOrZero Long version
) {
}
