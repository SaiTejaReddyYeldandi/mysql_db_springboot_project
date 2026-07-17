package com.saiteja.operations.product;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record ProductVersionRequest(
    @NotNull @Positive Long id,
    @NotNull @PositiveOrZero Long version
) {
}
