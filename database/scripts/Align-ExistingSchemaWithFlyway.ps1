param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$mysqlBatch = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot --batch --skip-column-names'
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot'

function Apply-IfMissing($checkSql, $changeSql, $description) {
    $count = $checkSql | docker exec -i $Container sh -c $mysqlBatch
    if ($count -eq '0') {
        $changeSql | docker exec -i $Container sh -c $mysqlCommand
        if ($LASTEXITCODE -ne 0) { throw "Failed to add $description." }
        Write-Host "Added $description."
    } else {
        Write-Host "$description already exists."
    }
}

Apply-IfMissing "SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='operations' AND table_name='data_import_audit' AND index_name='uk_import_source_version';" "ALTER TABLE operations.data_import_audit ADD UNIQUE KEY uk_import_source_version (source_name, source_version);" "audit source/version unique index"

Apply-IfMissing "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='operations' AND table_name='servers' AND column_name='version';" "ALTER TABLE operations.servers ADD COLUMN version BIGINT UNSIGNED NOT NULL DEFAULT 0 AFTER source_seed;" "servers optimistic-lock version"

Apply-IfMissing "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='operations' AND table_name='scan_jobs' AND column_name='version';" "ALTER TABLE operations.scan_jobs ADD COLUMN version BIGINT UNSIGNED NOT NULL DEFAULT 0 AFTER finished_at;" "scan_jobs optimistic-lock version"

Apply-IfMissing "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='operations' AND table_name='scan_jobs' AND column_name='updated_at';" "ALTER TABLE operations.scan_jobs ADD COLUMN updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) AFTER created_at;" "scan_jobs updated timestamp"
