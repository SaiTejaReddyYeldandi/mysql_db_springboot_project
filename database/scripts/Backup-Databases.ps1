param(
    [string]$Container = "operations-mysql",
    [string]$BackupDirectory = "/opt/reports/backup-step8"
)

$ErrorActionPreference = "Stop"
$dumpOptions = '--single-transaction --quick --routines --triggers --events --hex-blob --set-gtid-purged=OFF --no-tablespaces --default-character-set=utf8mb4'

docker exec $Container sh -c "mkdir -p '$BackupDirectory'"
if ($LASTEXITCODE -ne 0) { throw "Could not create the backup directory." }

foreach ($database in @('employees', 'source_product', 'operations')) {
    Write-Host "Backing up $database ..."
    $command = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysqldump -uroot ' + $dumpOptions + ' ' + $database + " > '$BackupDirectory/$database.sql'"
    docker exec $Container sh -c $command
    if ($LASTEXITCODE -ne 0) { throw "Backup failed for $database." }
}

$checksumCommand = "cd '$BackupDirectory' && sha256sum employees.sql source_product.sql operations.sql > SHA256SUMS"
docker exec $Container sh -c $checksumCommand
if ($LASTEXITCODE -ne 0) { throw "Could not create backup checksums." }

docker exec $Container sh -c "cd '$BackupDirectory' && ls -lh *.sql SHA256SUMS && cat SHA256SUMS"
if ($LASTEXITCODE -ne 0) { throw "Could not display backup manifest." }
Write-Host "Logical backup and SHA-256 manifest completed."

