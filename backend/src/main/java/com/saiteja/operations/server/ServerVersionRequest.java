package com.saiteja.operations.server;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record ServerVersionRequest(
    @NotNull @Positive Long id,
    @NotNull @PositiveOrZero Long version
) {
}
