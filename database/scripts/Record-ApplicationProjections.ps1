param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$sql = @"
INSERT INTO operations.data_import_audit
  (source_name, source_version, source_url, source_license, record_count, checksum_sha256, import_status, notes)
SELECT
  'Application Data Projections', 'projection-seed-v1', 'local://database/projection/002-build-application-projections.sql',
  'PROJECT-GENERATED', 325024, NULL, 'VERIFIED',
  'One-to-one projections of 300,024 source employees and 25,000 source products; source tables remained unchanged.'
WHERE NOT EXISTS (
  SELECT 1 FROM operations.data_import_audit
  WHERE source_name='Application Data Projections' AND source_version='projection-seed-v1'
);
"@
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot'
$sql | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) { throw "Could not record projection provenance." }
Write-Host "Recorded projection-seed-v1 provenance."

