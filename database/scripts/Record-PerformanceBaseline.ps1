param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$sql = @"
INSERT INTO operations.data_import_audit
  (source_name, source_version, source_url, source_license, record_count, checksum_sha256, import_status, notes)
SELECT
  'Database Performance Baseline', 'performance-v1', 'local://database/PERFORMANCE.md',
  'PROJECT-GENERATED', 10, NULL, 'VERIFIED',
  'Ten representative API query plans measured; high-risk result query reduced from approximately 107 ms to 1.04 ms with a covering index.'
WHERE NOT EXISTS (
  SELECT 1 FROM operations.data_import_audit
  WHERE source_name='Database Performance Baseline' AND source_version='performance-v1'
);
"@
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot'
$sql | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) { throw "Could not record performance baseline." }
Write-Host "Recorded performance-v1 baseline."

