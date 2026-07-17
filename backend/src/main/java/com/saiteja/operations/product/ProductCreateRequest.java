package com.saiteja.operations.product;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ProductCreateRequest(
    @NotBlank @Pattern(regexp = "[0-9]{8,14}") String externalBarcode,
    @NotBlank @Size(max = 500) String productName,
    @Size(max = 500) String brand,
    @Size(max = 255) String primaryCategory,
    @Size(max = 100) String quantityDescription,
    @Pattern(regexp = "(?i)[a-e]") String nutritionGrade,
    @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal unitPrice,
    @NotNull @PositiveOrZero Integer inventoryQuantity
) {
}
