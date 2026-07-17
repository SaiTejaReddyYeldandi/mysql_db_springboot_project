param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$check = "SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='operations' AND table_name='scan_results' AND index_name='idx_scan_result_risk_cover';"
$mysqlBatch = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot --batch --skip-column-names'
$exists = $check | docker exec -i $Container sh -c $mysqlBatch
if ($exists -eq '0') {
  $sql = Get-Content -Raw (Join-Path $PSScriptRoot "..\performance\002-add-measured-indexes.sql")
  $mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot'
  $sql | docker exec -i $Container sh -c $mysqlCommand
  if ($LASTEXITCODE -ne 0) { throw "Performance index creation failed." }
  Write-Host "Created idx_scan_result_risk_cover."
} else {
  Write-Host "idx_scan_result_risk_cover already exists."
}

$verify = Get-Content -Raw (Join-Path $PSScriptRoot "..\performance\003-verify-high-risk-index.sql")
$mysqlTable = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot --table'
$verify | docker exec -i $Container sh -c $mysqlTable
if ($LASTEXITCODE -ne 0) { throw "Performance index verification failed." }
