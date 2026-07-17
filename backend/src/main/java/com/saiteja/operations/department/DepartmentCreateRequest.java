package com.saiteja.operations.department;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DepartmentCreateRequest(
    @NotBlank @Pattern(regexp = "d[0-9]{3}") String departmentNumber,
    @NotBlank @Size(max = 100) String departmentName
) {
}
