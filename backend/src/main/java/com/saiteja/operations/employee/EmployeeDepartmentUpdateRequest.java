package com.saiteja.operations.employee;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

public record EmployeeDepartmentUpdateRequest(
    @NotBlank @Pattern(regexp = "d[0-9]{3}") String departmentNumber,
    @NotNull @PositiveOrZero Long version
) {
}
