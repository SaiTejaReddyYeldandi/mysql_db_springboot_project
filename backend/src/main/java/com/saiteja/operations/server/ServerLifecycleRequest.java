package com.saiteja.operations.server;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record ServerLifecycleRequest(
    @NotNull ServerLifecycleStatus lifecycleStatus,
    @NotNull @PositiveOrZero Long version
) {
}
