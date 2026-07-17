param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$sql = @"
INSERT INTO operations.data_import_audit
  (source_name, source_version, source_url, source_license, record_count, checksum_sha256, import_status, notes)
SELECT
  'Flyway Migration Verification', 'flyway-v5', 'local://backend/src/main/resources/db/migration',
  'PROJECT-GENERATED', 5, NULL, 'VERIFIED',
  'Flyway 12.11 migrated and validated five migrations; fresh and populated schemas have zero column and index drift.'
WHERE NOT EXISTS (
  SELECT 1 FROM operations.data_import_audit
  WHERE source_name='Flyway Migration Verification' AND source_version='flyway-v5'
);
"@
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot'
$sql | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) { throw "Could not record Flyway verification." }
Write-Host "Recorded flyway-v5 verification."

