param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$query = @"
SELECT 'employees' AS dataset,
  (SELECT COUNT(*) FROM employees.employees) AS source_count,
  (SELECT COUNT(*) FROM restore_employees.employees) AS restored_count;
SELECT 'departments' AS dataset,
  (SELECT COUNT(*) FROM employees.departments) AS source_count,
  (SELECT COUNT(*) FROM restore_employees.departments) AS restored_count;
SELECT 'dept_emp' AS dataset,
  (SELECT COUNT(*) FROM employees.dept_emp) AS source_count,
  (SELECT COUNT(*) FROM restore_employees.dept_emp) AS restored_count;
SELECT 'dept_manager' AS dataset,
  (SELECT COUNT(*) FROM employees.dept_manager) AS source_count,
  (SELECT COUNT(*) FROM restore_employees.dept_manager) AS restored_count;
SELECT 'titles' AS dataset,
  (SELECT COUNT(*) FROM employees.titles) AS source_count,
  (SELECT COUNT(*) FROM restore_employees.titles) AS restored_count;
SELECT 'salaries' AS dataset,
  (SELECT COUNT(*) FROM employees.salaries) AS source_count,
  (SELECT COUNT(*) FROM restore_employees.salaries) AS restored_count;
SELECT 'source_products' AS dataset,
  (SELECT COUNT(*) FROM source_product.products) AS source_count,
  (SELECT COUNT(*) FROM restore_source_product.products) AS restored_count;
SELECT 'application_employees' AS dataset,
  (SELECT COUNT(*) FROM operations.application_employees) AS source_count,
  (SELECT COUNT(*) FROM restore_operations.application_employees) AS restored_count;
SELECT 'application_products' AS dataset,
  (SELECT COUNT(*) FROM operations.application_products) AS source_count,
  (SELECT COUNT(*) FROM restore_operations.application_products) AS restored_count;
SELECT 'servers' AS dataset,
  (SELECT COUNT(*) FROM operations.servers) AS source_count,
  (SELECT COUNT(*) FROM restore_operations.servers) AS restored_count;
SELECT 'scan_jobs' AS dataset,
  (SELECT COUNT(*) FROM operations.scan_jobs) AS source_count,
  (SELECT COUNT(*) FROM restore_operations.scan_jobs) AS restored_count;
SELECT 'scan_targets' AS dataset,
  (SELECT COUNT(*) FROM operations.scan_job_targets) AS source_count,
  (SELECT COUNT(*) FROM restore_operations.scan_job_targets) AS restored_count;
SELECT 'scan_results' AS dataset,
  (SELECT COUNT(*) FROM operations.scan_results) AS source_count,
  (SELECT COUNT(*) FROM restore_operations.scan_results) AS restored_count;
SELECT 'scan_errors' AS dataset,
  (SELECT COUNT(*) FROM operations.scan_errors) AS source_count,
  (SELECT COUNT(*) FROM restore_operations.scan_errors) AS restored_count;
SELECT 'progress_events' AS dataset,
  (SELECT COUNT(*) FROM operations.scan_progress_events) AS source_count,
  (SELECT COUNT(*) FROM restore_operations.scan_progress_events) AS restored_count;
SELECT 'audit_entries' AS dataset,
  (SELECT COUNT(*) FROM operations.data_import_audit WHERE source_name <> 'Backup and Recovery Verification') AS source_count,
  (SELECT COUNT(*) FROM restore_operations.data_import_audit) AS restored_count;

SELECT COUNT(*) AS restored_employee_projection_orphans
FROM restore_operations.application_employees a
LEFT JOIN restore_employees.employees e ON e.emp_no=a.external_employee_number
WHERE e.emp_no IS NULL;
SELECT COUNT(*) AS restored_product_projection_orphans
FROM restore_operations.application_products a
LEFT JOIN restore_source_product.products p ON p.barcode=a.external_barcode
WHERE p.id IS NULL;
SELECT COUNT(*) AS restored_server_owner_orphans
FROM restore_operations.servers s
LEFT JOIN restore_employees.employees e ON e.emp_no=s.owner_employee_number
WHERE e.emp_no IS NULL;
SELECT COUNT(*) AS restored_scan_counter_mismatches
FROM restore_operations.scan_jobs j
JOIN (
  SELECT scan_job_id, COUNT(*) AS total_count,
    SUM(status IN ('SUCCEEDED','FAILED')) AS completed_count,
    SUM(status='SUCCEEDED') AS success_count,
    SUM(status='FAILED') AS failure_count
  FROM restore_operations.scan_job_targets GROUP BY scan_job_id
) actual ON actual.scan_job_id=j.id
WHERE j.total_targets<>actual.total_count
   OR j.completed_targets<>actual.completed_count
   OR j.successful_targets<>actual.success_count
   OR j.failed_targets<>actual.failure_count;
SELECT COUNT(*) AS restored_foreign_keys
FROM information_schema.referential_constraints
WHERE constraint_schema='restore_operations';
SELECT COUNT(*) AS restored_column_drift FROM (
  SELECT source_columns.table_name,source_columns.column_name
  FROM information_schema.columns source_columns
  LEFT JOIN information_schema.columns restored_columns
    ON restored_columns.table_schema='restore_operations'
   AND restored_columns.table_name=source_columns.table_name
   AND restored_columns.column_name=source_columns.column_name
  WHERE source_columns.table_schema='operations' AND restored_columns.column_name IS NULL
  UNION ALL
  SELECT restored_columns.table_name,restored_columns.column_name
  FROM information_schema.columns restored_columns
  LEFT JOIN information_schema.columns source_columns
    ON source_columns.table_schema='operations'
   AND source_columns.table_name=restored_columns.table_name
   AND source_columns.column_name=restored_columns.column_name
  WHERE restored_columns.table_schema='restore_operations' AND source_columns.column_name IS NULL
) drift;
SELECT COUNT(*) AS restored_index_drift FROM (
  SELECT source_indexes.table_name,source_indexes.index_name
  FROM (SELECT DISTINCT table_name,index_name FROM information_schema.statistics WHERE table_schema='operations') source_indexes
  LEFT JOIN (SELECT DISTINCT table_name,index_name FROM information_schema.statistics WHERE table_schema='restore_operations') restored_indexes
    ON restored_indexes.table_name=source_indexes.table_name AND restored_indexes.index_name=source_indexes.index_name
  WHERE restored_indexes.index_name IS NULL
  UNION ALL
  SELECT restored_indexes.table_name,restored_indexes.index_name
  FROM (SELECT DISTINCT table_name,index_name FROM information_schema.statistics WHERE table_schema='restore_operations') restored_indexes
  LEFT JOIN (SELECT DISTINCT table_name,index_name FROM information_schema.statistics WHERE table_schema='operations') source_indexes
    ON source_indexes.table_name=restored_indexes.table_name AND source_indexes.index_name=restored_indexes.index_name
  WHERE source_indexes.index_name IS NULL
) drift;
"@
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot --batch --raw'
$query | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) { throw "Restored database verification failed." }
