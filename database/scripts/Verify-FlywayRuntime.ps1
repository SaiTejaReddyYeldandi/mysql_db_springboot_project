param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$setup = "DROP DATABASE IF EXISTS operations_flyway_runtime; CREATE DATABASE operations_flyway_runtime CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot'
$setup | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) { throw "Could not create the Flyway runtime verification database." }

docker compose --profile migrations run --rm flyway migrate
if ($LASTEXITCODE -ne 0) { throw "Flyway migrate failed." }
docker compose --profile migrations run --rm flyway validate
if ($LASTEXITCODE -ne 0) { throw "Flyway validate failed." }
docker compose --profile migrations run --rm flyway info
if ($LASTEXITCODE -ne 0) { throw "Flyway info failed." }

$verify = @"
SELECT COUNT(*) AS flyway_history_rows FROM operations_flyway_runtime.flyway_schema_history WHERE success=1;
SELECT installed_rank,version,description,type,success
FROM operations_flyway_runtime.flyway_schema_history ORDER BY installed_rank;
"@
$mysqlBatch = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot --batch --raw'
$verify | docker exec -i $Container sh -c $mysqlBatch
if ($LASTEXITCODE -ne 0) { throw "Could not verify Flyway schema history." }

