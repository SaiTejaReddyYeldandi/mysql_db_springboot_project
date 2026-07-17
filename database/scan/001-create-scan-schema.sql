CREATE TABLE IF NOT EXISTS operations.scan_jobs (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    job_reference VARCHAR(30) NOT NULL,
    requested_by_employee_number INT NOT NULL,
    department_number CHAR(4) NOT NULL,
    status VARCHAR(20) NOT NULL,
    total_targets INT UNSIGNED NOT NULL,
    completed_targets INT UNSIGNED NOT NULL DEFAULT 0,
    successful_targets INT UNSIGNED NOT NULL DEFAULT 0,
    failed_targets INT UNSIGNED NOT NULL DEFAULT 0,
    progress_percentage DECIMAL(5,2) GENERATED ALWAYS AS
      (CASE WHEN total_targets = 0 THEN 0 ELSE completed_targets * 100.0 / total_targets END) STORED,
    retry_of_job_id BIGINT UNSIGNED NULL,
    started_at TIMESTAMP(6) NOT NULL,
    finished_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_scan_job_reference (job_reference),
    INDEX idx_scan_job_status_created (status, created_at),
    INDEX idx_scan_job_requester (requested_by_employee_number),
    INDEX idx_scan_job_department (department_number),
    CONSTRAINT fk_scan_job_retry FOREIGN KEY (retry_of_job_id) REFERENCES operations.scan_jobs(id),
    CONSTRAINT chk_scan_job_status CHECK (status IN ('RUNNING', 'COMPLETED', 'PARTIAL', 'FAILED', 'CANCELLED')),
    CONSTRAINT chk_scan_job_counts CHECK (
      completed_targets <= total_targets
      AND successful_targets + failed_targets = completed_targets
    )
);

CREATE TABLE IF NOT EXISTS operations.scan_job_targets (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    scan_job_id BIGINT UNSIGNED NOT NULL,
    server_id BIGINT UNSIGNED NOT NULL,
    target_sequence SMALLINT UNSIGNED NOT NULL,
    status VARCHAR(20) NOT NULL,
    attempt_count SMALLINT UNSIGNED NOT NULL DEFAULT 0,
    started_at TIMESTAMP(6) NULL,
    finished_at TIMESTAMP(6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_scan_target_job_server (scan_job_id, server_id),
    INDEX idx_scan_target_job_status (scan_job_id, status),
    INDEX idx_scan_target_server (server_id),
    CONSTRAINT fk_scan_target_job FOREIGN KEY (scan_job_id) REFERENCES operations.scan_jobs(id) ON DELETE CASCADE,
    CONSTRAINT fk_scan_target_server FOREIGN KEY (server_id) REFERENCES operations.servers(id),
    CONSTRAINT chk_scan_target_status CHECK (status IN ('PENDING', 'RUNNING', 'SUCCEEDED', 'FAILED', 'CANCELLED'))
);

CREATE TABLE IF NOT EXISTS operations.scan_results (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    scan_target_id BIGINT UNSIGNED NOT NULL,
    outcome VARCHAR(20) NOT NULL,
    risk_score DECIMAL(5,2) NULL,
    critical_findings SMALLINT UNSIGNED NOT NULL DEFAULT 0,
    high_findings SMALLINT UNSIGNED NOT NULL DEFAULT 0,
    medium_findings SMALLINT UNSIGNED NOT NULL DEFAULT 0,
    low_findings SMALLINT UNSIGNED NOT NULL DEFAULT 0,
    duration_ms INT UNSIGNED NOT NULL,
    scanned_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_scan_result_target (scan_target_id),
    INDEX idx_scan_result_outcome_risk (outcome, risk_score),
    CONSTRAINT fk_scan_result_target FOREIGN KEY (scan_target_id) REFERENCES operations.scan_job_targets(id) ON DELETE CASCADE,
    CONSTRAINT chk_scan_result_outcome CHECK (outcome IN ('SUCCESS', 'FAILED')),
    CONSTRAINT chk_scan_result_risk CHECK (risk_score IS NULL OR risk_score BETWEEN 0 AND 100)
);

CREATE TABLE IF NOT EXISTS operations.scan_errors (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    scan_target_id BIGINT UNSIGNED NOT NULL,
    error_code VARCHAR(50) NOT NULL,
    error_message VARCHAR(500) NOT NULL,
    retryable BOOLEAN NOT NULL,
    occurred_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_scan_error_target (scan_target_id),
    INDEX idx_scan_error_code (error_code),
    CONSTRAINT fk_scan_error_target FOREIGN KEY (scan_target_id) REFERENCES operations.scan_job_targets(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS operations.scan_progress_events (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    scan_job_id BIGINT UNSIGNED NOT NULL,
    event_sequence SMALLINT UNSIGNED NOT NULL,
    completed_targets INT UNSIGNED NOT NULL,
    total_targets INT UNSIGNED NOT NULL,
    status VARCHAR(20) NOT NULL,
    recorded_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_scan_progress_sequence (scan_job_id, event_sequence),
    INDEX idx_scan_progress_job_time (scan_job_id, recorded_at),
    CONSTRAINT fk_scan_progress_job FOREIGN KEY (scan_job_id) REFERENCES operations.scan_jobs(id) ON DELETE CASCADE,
    CONSTRAINT chk_scan_progress_counts CHECK (completed_targets <= total_targets)
);

