param(
    [string]$Container = "operations-mysql",
    [string]$VerificationDatabase = "operations_flyway_verify"
)

$ErrorActionPreference = "Stop"
$migrationDirectory = Join-Path $PSScriptRoot "..\..\backend\src\main\resources\db\migration"
$migrations = Get-ChildItem -LiteralPath $migrationDirectory -Filter "V*.sql" | Sort-Object Name
if ($migrations.Count -ne 5) { throw "Expected exactly five Flyway migrations, found $($migrations.Count)." }

$bootstrap = "DROP DATABASE IF EXISTS $VerificationDatabase; CREATE DATABASE $VerificationDatabase CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci; USE $VerificationDatabase;"
$sql = $bootstrap + "`n" + (($migrations | ForEach-Object { Get-Content -Raw $_.FullName }) -join "`n")
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot'
$sql | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) { throw "Fresh-database migration verification failed." }

$verification = @"
SELECT COUNT(*) AS application_table_count
FROM information_schema.tables WHERE table_schema='$VerificationDatabase';
SELECT table_name FROM information_schema.tables
WHERE table_schema='$VerificationDatabase' ORDER BY table_name;
SELECT COUNT(DISTINCT index_name) AS expected_index_count
FROM information_schema.statistics
WHERE table_schema='$VerificationDatabase'
  AND index_name IN (
    'uk_app_employee_external','uk_app_employee_email','uk_app_product_barcode',
    'uk_server_hostname','uk_server_ip_address','idx_scan_job_status_created',
    'idx_scan_target_job_status','idx_scan_progress_job_time','idx_scan_result_risk_cover'
  );
SELECT COUNT(*) AS foreign_key_count
FROM information_schema.referential_constraints
WHERE constraint_schema='$VerificationDatabase';
SELECT COUNT(*) AS column_drift_count FROM (
  SELECT v.table_name,v.column_name FROM information_schema.columns v
  LEFT JOIN information_schema.columns o
    ON o.table_schema='operations' AND o.table_name=v.table_name AND o.column_name=v.column_name
  WHERE v.table_schema='$VerificationDatabase' AND o.column_name IS NULL
  UNION ALL
  SELECT o.table_name,o.column_name FROM information_schema.columns o
  LEFT JOIN information_schema.columns v
    ON v.table_schema='$VerificationDatabase' AND v.table_name=o.table_name AND v.column_name=o.column_name
  WHERE o.table_schema='operations' AND v.column_name IS NULL
) drift;
SELECT COUNT(*) AS index_drift_count FROM (
  SELECT v.table_name,v.index_name FROM
    (SELECT DISTINCT table_name,index_name FROM information_schema.statistics WHERE table_schema='$VerificationDatabase') v
  LEFT JOIN
    (SELECT DISTINCT table_name,index_name FROM information_schema.statistics WHERE table_schema='operations') o
    ON o.table_name=v.table_name AND o.index_name=v.index_name
  WHERE o.index_name IS NULL
  UNION ALL
  SELECT o.table_name,o.index_name FROM
    (SELECT DISTINCT table_name,index_name FROM information_schema.statistics WHERE table_schema='operations') o
  LEFT JOIN
    (SELECT DISTINCT table_name,index_name FROM information_schema.statistics WHERE table_schema='$VerificationDatabase') v
    ON v.table_name=o.table_name AND v.index_name=o.index_name
  WHERE v.index_name IS NULL
) drift;
"@
$mysqlBatch = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot --batch --raw'
$verification | docker exec -i $Container sh -c $mysqlBatch
if ($LASTEXITCODE -ne 0) { throw "Migration structure verification failed." }
Write-Host "Applied all five migrations successfully to $VerificationDatabase."
