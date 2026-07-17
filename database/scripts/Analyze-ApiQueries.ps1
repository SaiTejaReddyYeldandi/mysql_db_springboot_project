param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$sql = Get-Content -Raw (Join-Path $PSScriptRoot "..\performance\001-api-query-analysis.sql")
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot --table'
$sql | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) { throw "API query analysis failed." }

