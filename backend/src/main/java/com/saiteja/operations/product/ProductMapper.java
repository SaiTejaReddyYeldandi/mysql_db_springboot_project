package com.saiteja.operations.product;

import org.springframework.stereotype.Component;

@Component
public class ProductMapper {

    public ProductResponse toResponse(Product product) {
        return new ProductResponse(
            product.getId(),
            product.getExternalBarcode(),
            product.getProductName(),
            product.getBrand(),
            product.getPrimaryCategory(),
            product.getQuantityDescription(),
            product.getNutritionGrade(),
            product.getUnitPrice(),
            product.getInventoryQuantity(),
            product.getStatus(),
            product.getSourceSystem(),
            product.getVersion(),
            product.getCreatedAt(),
            product.getUpdatedAt()
        );
    }
}
