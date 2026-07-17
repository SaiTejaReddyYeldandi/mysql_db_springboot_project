param(
    [string]$Container = "operations-mysql",
    [string]$BackupDirectory = "/opt/reports/backup-step8"
)

$ErrorActionPreference = "Stop"
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot'
$createSql = @"
DROP DATABASE IF EXISTS restore_employees;
DROP DATABASE IF EXISTS restore_source_product;
DROP DATABASE IF EXISTS restore_operations;
CREATE DATABASE restore_employees CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE restore_source_product CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE restore_operations CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
"@
$createSql | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) { throw "Could not create isolated restore databases." }

foreach ($mapping in @(
    @{ File = 'employees.sql'; Database = 'restore_employees' },
    @{ File = 'source_product.sql'; Database = 'restore_source_product' },
    @{ File = 'operations.sql'; Database = 'restore_operations' }
)) {
    Write-Host "Restoring $($mapping.File) into $($mapping.Database) ..."
    $command = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot ' + $mapping.Database + " < '$BackupDirectory/$($mapping.File)'"
    docker exec $Container sh -c $command
    if ($LASTEXITCODE -ne 0) { throw "Restore failed for $($mapping.File)." }
}

docker exec $Container sh -c "cd '$BackupDirectory' && sha256sum -c SHA256SUMS"
if ($LASTEXITCODE -ne 0) { throw "Backup checksum verification failed after restore." }
Write-Host "All three isolated restores and checksum checks passed."

