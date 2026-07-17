package com.saiteja.operations.product;

import java.math.BigDecimal;
import java.util.ArrayList;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class ProductSpecifications {

    private ProductSpecifications() {
    }

    public static Specification<Product> withFilters(
            String search, String brand, String category, ProductStatus status,
            BigDecimal minPrice, BigDecimal maxPrice, Boolean inStock) {
        return (root, query, criteriaBuilder) -> {
            var predicates = new ArrayList<jakarta.persistence.criteria.Predicate>();

            if (StringUtils.hasText(search)) {
                var pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(criteriaBuilder.or(
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("externalBarcode")), pattern),
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("productName")), pattern),
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("brand")), pattern)
                ));
            }
            if (StringUtils.hasText(brand)) {
                predicates.add(criteriaBuilder.equal(
                    criteriaBuilder.lower(root.get("brand")), brand.trim().toLowerCase()));
            }
            if (StringUtils.hasText(category)) {
                predicates.add(criteriaBuilder.equal(
                    criteriaBuilder.lower(root.get("primaryCategory")), category.trim().toLowerCase()));
            }
            if (status != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            }
            if (minPrice != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("unitPrice"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("unitPrice"), maxPrice));
            }
            if (Boolean.TRUE.equals(inStock)) {
                predicates.add(criteriaBuilder.greaterThan(root.get("inventoryQuantity"), 0));
            }
            else if (Boolean.FALSE.equals(inStock)) {
                predicates.add(criteriaBuilder.equal(root.get("inventoryQuantity"), 0));
            }

            return criteriaBuilder.and(
                predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
    }
}
