package com.saiteja.operations.product;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
    Long id,
    String externalBarcode,
    String productName,
    String brand,
    String primaryCategory,
    String quantityDescription,
    String nutritionGrade,
    BigDecimal unitPrice,
    Integer inventoryQuantity,
    ProductStatus status,
    String sourceSystem,
    Long version,
    Instant createdAt,
    Instant updatedAt
) {
}
