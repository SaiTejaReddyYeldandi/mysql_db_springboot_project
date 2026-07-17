CREATE TABLE application_departments (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    department_number CHAR(4) NOT NULL,
    department_name VARCHAR(100) NOT NULL,
    department_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    version BIGINT UNSIGNED NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
      ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_app_department_number (department_number),
    UNIQUE KEY uk_app_department_name (department_name),
    INDEX idx_app_department_status_name (department_status, department_name),
    CONSTRAINT chk_app_department_status
      CHECK (department_status IN ('ACTIVE', 'INACTIVE'))
);

INSERT INTO application_departments (department_number, department_name)
VALUES
    ('d001', 'Marketing'),
    ('d002', 'Finance'),
    ('d003', 'Human Resources'),
    ('d004', 'Production'),
    ('d005', 'Development'),
    ('d006', 'Quality Management'),
    ('d007', 'Sales'),
    ('d008', 'Research'),
    ('d009', 'Customer Service');

ALTER TABLE application_employees
    ADD CONSTRAINT fk_app_employee_department
      FOREIGN KEY (department_number)
      REFERENCES application_departments (department_number);

ALTER TABLE servers
    ADD CONSTRAINT fk_server_owner
      FOREIGN KEY (owner_employee_number)
      REFERENCES application_employees (external_employee_number),
    ADD CONSTRAINT fk_server_department
      FOREIGN KEY (department_number)
      REFERENCES application_departments (department_number);

ALTER TABLE scan_jobs
    ADD CONSTRAINT fk_scan_job_requester
      FOREIGN KEY (requested_by_employee_number)
      REFERENCES application_employees (external_employee_number),
    ADD CONSTRAINT fk_scan_job_department
      FOREIGN KEY (department_number)
      REFERENCES application_departments (department_number);
