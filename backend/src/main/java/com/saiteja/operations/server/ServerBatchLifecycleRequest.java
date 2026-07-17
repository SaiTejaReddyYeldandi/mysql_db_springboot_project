package com.saiteja.operations.server;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ServerBatchLifecycleRequest(
    @NotEmpty @Size(max = 100) List<@Valid ServerVersionRequest> servers,
    @NotNull ServerLifecycleStatus lifecycleStatus
) {
}
