param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$query = @"
SELECT COUNT(*) AS invalid_employee_statuses FROM operations.application_employees WHERE employment_status NOT IN ('ACTIVE','INACTIVE');
SELECT COUNT(*) AS duplicate_employee_emails FROM (SELECT email FROM operations.application_employees GROUP BY email HAVING COUNT(*) > 1) duplicates;
SELECT COUNT(*) AS invalid_product_statuses FROM operations.application_products WHERE product_status NOT IN ('ACTIVE','INACTIVE');
SELECT COUNT(*) AS duplicate_product_barcodes FROM (SELECT external_barcode FROM operations.application_products GROUP BY external_barcode HAVING COUNT(*) > 1) duplicates;
SELECT COUNT(*) AS invalid_server_states FROM operations.servers WHERE lifecycle_status NOT IN ('provisioning','online','maintenance','offline','retired');
SELECT COUNT(*) AS invalid_job_counters FROM operations.scan_jobs WHERE completed_targets > total_targets OR successful_targets + failed_targets <> completed_targets;
SELECT COUNT(*) AS invalid_risk_scores FROM operations.scan_results WHERE risk_score IS NOT NULL AND (risk_score < 0 OR risk_score > 100);
SELECT COUNT(*) AS duplicate_job_server_targets FROM (SELECT scan_job_id,server_id FROM operations.scan_job_targets GROUP BY scan_job_id,server_id HAVING COUNT(*) > 1) duplicates;
SELECT COUNT(*) AS audit_failures FROM operations.data_import_audit WHERE import_status <> 'VERIFIED';
SELECT table_schema, ROUND(SUM(data_length + index_length) / 1024 / 1024, 2) AS total_mb
FROM information_schema.tables
WHERE table_schema IN ('employees','source_product','operations')
GROUP BY table_schema ORDER BY table_schema;
"@
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot --batch --raw'
$query | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) { throw "Database quality verification failed." }

