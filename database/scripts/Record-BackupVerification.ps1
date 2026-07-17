param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$sql = @"
INSERT INTO operations.data_import_audit
  (source_name, source_version, source_url, source_license, record_count, checksum_sha256, import_status, notes)
SELECT
  'Backup and Recovery Verification', 'backup-step8-v1', 'local://database/reports/backup-step8',
  'PROJECT-GENERATED', 3, NULL, 'VERIFIED',
  'Three checksummed logical backups restored successfully; counts, mappings, scan counters, six foreign keys, columns and indexes verified.'
WHERE NOT EXISTS (
  SELECT 1 FROM operations.data_import_audit
  WHERE source_name='Backup and Recovery Verification' AND source_version='backup-step8-v1'
);
"@
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot'
$sql | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) { throw "Could not record backup verification." }
Write-Host "Recorded backup-step8-v1 verification."

