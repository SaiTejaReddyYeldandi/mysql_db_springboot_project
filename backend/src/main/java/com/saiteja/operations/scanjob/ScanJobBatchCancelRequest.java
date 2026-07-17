package com.saiteja.operations.scanjob;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ScanJobBatchCancelRequest(
    @NotEmpty @Size(max = 100) List<@NotNull @Positive Long> jobIds
) {
}
