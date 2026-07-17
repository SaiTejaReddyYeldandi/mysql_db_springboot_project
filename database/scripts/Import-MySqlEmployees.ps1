param(
    [string]$Container = "operations-mysql",
    [string]$SourceDirectory = "/opt/source/mysql-employees"
)

$ErrorActionPreference = "Stop"

$running = docker inspect -f "{{.State.Running}}" $Container 2>$null
if ($running -ne "true") {
    throw "Container '$Container' is not running. Start it with: docker compose up -d mysql"
}

$importCommand = 'cd "' + $SourceDirectory + '" && MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot < employees.sql'
docker exec $Container sh -c $importCommand
if ($LASTEXITCODE -ne 0) {
    throw "Employee database import failed."
}

$verifyCommand = 'cd "' + $SourceDirectory + '" && MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot -t < test_employees_sha2.sql'
docker exec $Container sh -c $verifyCommand
if ($LASTEXITCODE -ne 0) {
    throw "Employee database integrity verification failed."
}

Write-Host "MySQL Employees import and SHA-256 integrity verification passed."
