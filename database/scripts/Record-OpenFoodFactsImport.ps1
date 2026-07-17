param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$snapshot = Join-Path $PSScriptRoot "..\source\openfoodfacts\products.tsv"
$hash = (Get-FileHash -Algorithm SHA256 -LiteralPath $snapshot).Hash.ToLowerInvariant()
$version = "sha256:$hash"
$sql = @"
INSERT INTO operations.data_import_audit
  (source_name, source_version, source_url, source_license, record_count, checksum_sha256, import_status, notes)
SELECT
  'Open Food Facts Product Database', '$version',
  'https://static.openfoodfacts.org/data/openfoodfacts-products.jsonl.gz',
  'ODbL 1.0', 25000, '$hash', 'VERIFIED',
  'Fixed local subset: 25,000 unique products with numeric 8-14 digit barcodes and non-empty names.'
WHERE NOT EXISTS (
  SELECT 1 FROM operations.data_import_audit
  WHERE source_name = 'Open Food Facts Product Database' AND source_version = '$version'
);
"@
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot'
$sql | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) {
    throw "Could not record Open Food Facts provenance."
}
Write-Host "Recorded product snapshot provenance: $version"

