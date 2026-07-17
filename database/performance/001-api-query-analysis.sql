ANALYZE TABLE
  operations.application_employees,
  operations.application_products,
  operations.servers,
  operations.scan_jobs,
  operations.scan_job_targets,
  operations.scan_results,
  operations.scan_progress_events;

SELECT 'employee_keyset_page' AS benchmark;
EXPLAIN ANALYZE
SELECT id, external_employee_number, first_name, last_name, employment_status
FROM operations.application_employees
WHERE id > 200000
ORDER BY id
LIMIT 50;

SELECT 'employee_department_status' AS benchmark;
EXPLAIN ANALYZE
SELECT id, first_name, last_name, job_title
FROM operations.application_employees
WHERE department_number = 'd005' AND employment_status = 'ACTIVE'
ORDER BY id
LIMIT 50;

SELECT 'employee_name_search' AS benchmark;
EXPLAIN ANALYZE
SELECT id, first_name, last_name, email
FROM operations.application_employees
WHERE last_name = 'Facello'
ORDER BY first_name
LIMIT 50;

SELECT 'product_name_prefix' AS benchmark;
EXPLAIN ANALYZE
SELECT id, external_barcode, product_name, brand, unit_price
FROM operations.application_products
WHERE product_name LIKE 'Green%'
ORDER BY product_name
LIMIT 50;

SELECT 'product_brand_status' AS benchmark;
EXPLAIN ANALYZE
SELECT id, external_barcode, product_name, unit_price
FROM operations.application_products
WHERE brand = 'Lagg''s' AND product_status = 'ACTIVE'
ORDER BY id
LIMIT 50;

SELECT 'server_filter' AS benchmark;
EXPLAIN ANALYZE
SELECT id, hostname, INET6_NTOA(ip_address), operating_system, region
FROM operations.servers
WHERE environment = 'production' AND lifecycle_status = 'online'
ORDER BY id
LIMIT 50;

SELECT 'recent_completed_scan_jobs' AS benchmark;
EXPLAIN ANALYZE
SELECT id, job_reference, completed_targets, failed_targets, finished_at
FROM operations.scan_jobs
WHERE status = 'COMPLETED'
ORDER BY created_at DESC
LIMIT 25;

SELECT 'job_targets_by_status' AS benchmark;
EXPLAIN ANALYZE
SELECT id, server_id, status, attempt_count
FROM operations.scan_job_targets
WHERE scan_job_id = 10 AND status = 'SUCCEEDED'
ORDER BY target_sequence
LIMIT 100;

SELECT 'latest_progress_event' AS benchmark;
EXPLAIN ANALYZE
SELECT completed_targets, total_targets, status, recorded_at
FROM operations.scan_progress_events
WHERE scan_job_id = 10
ORDER BY recorded_at DESC
LIMIT 1;

SELECT 'high_risk_results' AS benchmark;
EXPLAIN ANALYZE
SELECT r.id, t.server_id, r.risk_score, r.critical_findings, r.high_findings
FROM operations.scan_results r
JOIN operations.scan_job_targets t ON t.id = r.scan_target_id
WHERE r.outcome = 'SUCCESS' AND r.risk_score >= 90
ORDER BY r.risk_score DESC
LIMIT 50;

