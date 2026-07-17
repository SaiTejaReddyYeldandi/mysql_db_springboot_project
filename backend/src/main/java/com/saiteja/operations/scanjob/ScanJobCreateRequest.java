package com.saiteja.operations.scanjob;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ScanJobCreateRequest(
    @NotNull @Positive Integer requestedByEmployeeNumber,
    @NotNull @Pattern(regexp = "d[0-9]{3}") String departmentNumber,
    @NotEmpty @Size(max = 200) List<@NotNull @Positive Long> serverIds
) {
}
