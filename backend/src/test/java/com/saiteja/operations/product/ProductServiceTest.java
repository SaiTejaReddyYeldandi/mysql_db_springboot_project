package com.saiteja.operations.product;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import com.saiteja.operations.common.error.InvalidRequestException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProductServiceTest {

    private ProductService productService;

    @BeforeEach
    void setUp() {
        productService = new ProductService(
            mock(ProductRepository.class),
            new ProductMapper(),
            Clock.fixed(Instant.parse("2026-07-17T16:00:00Z"), ZoneOffset.UTC)
        );
    }

    @Test
    void rejectsUnsupportedProductSortFields() {
        assertThatThrownBy(() -> productService.search(
            null, null, null, null, null, null, null,
            0, 20, "supplierPassword", "asc"))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessageContaining("Unsupported sort field");
    }

    @Test
    void rejectsAnInvertedPriceRange() {
        assertThatThrownBy(() -> productService.search(
            null, null, null, null, new BigDecimal("20.00"), new BigDecimal("10.00"), null,
            0, 20, "id", "asc"))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage("Minimum price must not exceed maximum price");
    }

    @Test
    void rejectsDuplicateIdsBeforeExecutingABatchUpdate() {
        var request = new ProductBatchStatusRequest(
            List.of(new ProductVersionRequest(1L, 0L), new ProductVersionRequest(1L, 0L)),
            ProductStatus.INACTIVE
        );

        assertThatThrownBy(() -> productService.changeStatuses(request))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage("Product batch contains duplicate ID 1");
    }
}
