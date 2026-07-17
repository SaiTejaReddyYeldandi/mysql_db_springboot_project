CREATE TABLE IF NOT EXISTS operations.servers (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    hostname VARCHAR(100) NOT NULL,
    ip_address VARBINARY(16) NOT NULL,
    environment VARCHAR(20) NOT NULL,
    operating_system VARCHAR(50) NOT NULL,
    region VARCHAR(30) NOT NULL,
    lifecycle_status VARCHAR(20) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    cpu_cores SMALLINT UNSIGNED NOT NULL,
    memory_gb SMALLINT UNSIGNED NOT NULL,
    owner_employee_number INT NOT NULL,
    department_number CHAR(4) NOT NULL,
    last_seen_at TIMESTAMP(6) NULL,
    source_system VARCHAR(50) NOT NULL,
    source_seed VARCHAR(100) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_server_hostname (hostname),
    UNIQUE KEY uk_server_ip_address (ip_address),
    INDEX idx_server_owner (owner_employee_number),
    INDEX idx_server_department (department_number),
    INDEX idx_server_environment_status (environment, lifecycle_status),
    INDEX idx_server_region (region),
    CONSTRAINT chk_server_environment
      CHECK (environment IN ('development', 'test', 'staging', 'production')),
    CONSTRAINT chk_server_lifecycle
      CHECK (lifecycle_status IN ('provisioning', 'online', 'maintenance', 'offline', 'retired')),
    CONSTRAINT chk_server_cpu CHECK (cpu_cores IN (2, 4, 8, 16, 32, 64)),
    CONSTRAINT chk_server_memory CHECK (memory_gb IN (4, 8, 16, 32, 64, 128, 256))
);

