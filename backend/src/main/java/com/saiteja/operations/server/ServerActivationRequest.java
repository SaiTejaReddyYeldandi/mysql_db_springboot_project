package com.saiteja.operations.server;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record ServerActivationRequest(
    @NotNull Boolean active,
    @NotNull @PositiveOrZero Long version
) {
}
