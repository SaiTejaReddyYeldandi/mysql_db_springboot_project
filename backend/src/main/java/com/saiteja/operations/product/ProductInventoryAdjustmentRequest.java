package com.saiteja.operations.product;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record ProductInventoryAdjustmentRequest(
    @NotNull Integer adjustment,
    @NotNull @PositiveOrZero Long version
) {
}
