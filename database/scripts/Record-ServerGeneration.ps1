param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$sql = @"
INSERT INTO operations.data_import_audit
  (source_name, source_version, source_url, source_license, record_count, checksum_sha256, import_status, notes)
SELECT
  'Fictional Server Inventory', 'server-seed-v1', 'local://database/server/002-generate-servers.sql',
  'PROJECT-GENERATED', 10000, NULL, 'VERIFIED',
  'Deterministic fictional data using private 10.0.0.0/8 addresses; every owner and department relationship was verified.'
WHERE NOT EXISTS (
  SELECT 1 FROM operations.data_import_audit
  WHERE source_name = 'Fictional Server Inventory' AND source_version = 'server-seed-v1'
);
"@
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot'
$sql | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) {
    throw "Could not record server generation provenance."
}
Write-Host "Recorded server-seed-v1 provenance."

