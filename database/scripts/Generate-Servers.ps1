param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$schema = Get-Content -Raw (Join-Path $PSScriptRoot "..\server\001-create-server-schema.sql")
$seed = Get-Content -Raw (Join-Path $PSScriptRoot "..\server\002-generate-servers.sql")
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot'
($schema + "`n" + $seed) | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) {
    throw "Server generation failed."
}
Write-Host "Generated the deterministic 10,000-server inventory."

