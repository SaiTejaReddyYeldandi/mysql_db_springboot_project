param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$schema = Get-Content -Raw (Join-Path $PSScriptRoot "..\projection\001-create-application-projections.sql")
$build = Get-Content -Raw (Join-Path $PSScriptRoot "..\projection\002-build-application-projections.sql")
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot'
($schema + "`n" + $build) | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) { throw "Application projection build failed." }
Write-Host "Built application-owned employee and product projections."

