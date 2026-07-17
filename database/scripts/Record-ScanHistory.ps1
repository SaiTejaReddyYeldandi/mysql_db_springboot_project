param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$sql = @"
INSERT INTO operations.data_import_audit
  (source_name, source_version, source_url, source_license, record_count, checksum_sha256, import_status, notes)
SELECT
  'Fictional Scan Job History', 'scan-seed-v1', 'local://database/scan/002-generate-scan-history.sql',
  'PROJECT-GENERATED', 122700, NULL, 'VERIFIED',
  '500 jobs, 60,000 targets, 56,400 results, 2,800 errors and 3,000 progress events; all counters and relationships reconciled.'
WHERE NOT EXISTS (
  SELECT 1 FROM operations.data_import_audit
  WHERE source_name='Fictional Scan Job History' AND source_version='scan-seed-v1'
);
"@
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot'
$sql | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) { throw "Could not record scan history provenance." }
Write-Host "Recorded scan-seed-v1 provenance."

