CREATE DATABASE IF NOT EXISTS source_product
  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS source_product.products (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    barcode VARCHAR(14) NOT NULL,
    product_name VARCHAR(500) NOT NULL,
    brand VARCHAR(500) NULL,
    primary_category VARCHAR(255) NULL,
    countries VARCHAR(1000) NULL,
    quantity VARCHAR(100) NULL,
    nutrition_grade CHAR(1) NULL,
    source_modified_at TIMESTAMP NULL,
    source_url VARCHAR(500) NOT NULL,
    imported_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_product_barcode (barcode),
    INDEX idx_product_name (product_name(100)),
    INDEX idx_product_brand (brand(100)),
    INDEX idx_product_category (primary_category)
);

