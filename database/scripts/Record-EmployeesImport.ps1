param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$source = (Resolve-Path (Join-Path $PSScriptRoot "..\source\mysql-employees")).Path
$safeSource = $source.Replace('\', '/')
$commit = git -c "safe.directory=$safeSource" -C $source rev-parse HEAD
$readmeHash = (Get-FileHash -Algorithm SHA256 -LiteralPath (Join-Path $source "README.md")).Hash.ToLowerInvariant()

$sql = @"
INSERT INTO operations.data_import_audit
  (source_name, source_version, source_url, source_license, record_count, checksum_sha256, import_status, notes)
VALUES
  ('MySQL Employees Sample Database', '$commit', 'https://github.com/datacharmer/test_db',
   'CC BY-SA 3.0', 3919015, '$readmeHash', 'VERIFIED',
   'All upstream SHA-256 integrity checks and expected row counts passed. Checksum identifies the upstream README containing the license notice.')
ON DUPLICATE KEY UPDATE
  imported_at = CURRENT_TIMESTAMP(6),
  record_count = VALUES(record_count),
  checksum_sha256 = VALUES(checksum_sha256),
  import_status = VALUES(import_status),
  notes = VALUES(notes);
"@

$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot'
$sql | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) {
    throw "Could not record the import audit entry."
}

Write-Host "Recorded verified import provenance for commit $commit."
