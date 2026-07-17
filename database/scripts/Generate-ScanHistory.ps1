param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$schema = Get-Content -Raw (Join-Path $PSScriptRoot "..\scan\001-create-scan-schema.sql")
$seed = Get-Content -Raw (Join-Path $PSScriptRoot "..\scan\002-generate-scan-history.sql")
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot'
($schema + "`n" + $seed) | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) { throw "Scan history generation failed." }
Write-Host "Generated deterministic scan-job history."

