package com.saiteja.operations.product;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record ProductStatusUpdateRequest(
    @NotNull ProductStatus status,
    @NotNull @PositiveOrZero Long version
) {
}
