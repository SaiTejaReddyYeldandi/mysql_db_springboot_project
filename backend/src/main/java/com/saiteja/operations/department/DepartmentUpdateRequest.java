package com.saiteja.operations.department;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record DepartmentUpdateRequest(
    @NotBlank @Size(max = 100) String departmentName,
    @NotNull @PositiveOrZero Long version
) {
}
