CREATE DATABASE IF NOT EXISTS source_hr
  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE DATABASE IF NOT EXISTS source_product
  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE DATABASE IF NOT EXISTS operations
  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS operations.data_import_audit (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    source_name VARCHAR(100) NOT NULL,
    source_version VARCHAR(100) NOT NULL,
    source_url VARCHAR(500) NOT NULL,
    source_license VARCHAR(100) NOT NULL,
    imported_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    record_count BIGINT UNSIGNED NULL,
    checksum_sha256 CHAR(64) NULL,
    import_status VARCHAR(30) NOT NULL,
    notes VARCHAR(1000) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_import_source_version (source_name, source_version),
    INDEX idx_import_source_time (source_name, imported_at)
);
