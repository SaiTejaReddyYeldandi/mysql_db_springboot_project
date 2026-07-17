package com.saiteja.operations.product;

import java.util.List;

public record ProductBatchStatusResponse(
    int updatedCount,
    ProductStatus status,
    List<Long> productIds
) {
}
