package com.saiteja.operations.product;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ProductRepository
        extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    Optional<Product> findByExternalBarcode(String externalBarcode);

    boolean existsByExternalBarcode(String externalBarcode);

    Page<Product> findByInventoryQuantityLessThanEqualAndStatus(
        Integer threshold, ProductStatus status, Pageable pageable);
}
