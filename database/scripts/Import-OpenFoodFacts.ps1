param(
    [string]$Container = "operations-mysql",
    [string]$Snapshot = "/opt/source/openfoodfacts/products.tsv"
)

$ErrorActionPreference = "Stop"
$schema = Get-Content -Raw (Join-Path $PSScriptRoot "..\product\001-create-product-source.sql")
$load = @"
TRUNCATE TABLE source_product.products;
LOAD DATA LOCAL INFILE '$Snapshot'
INTO TABLE source_product.products
CHARACTER SET utf8mb4
FIELDS TERMINATED BY '\t' ESCAPED BY '\\'
LINES TERMINATED BY '\n'
(barcode, product_name, brand, primary_category, countries, quantity, nutrition_grade, @modified, source_url)
SET source_modified_at = NULLIF(@modified, '\\N');
"@
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql --local-infile=1 -uroot'
($schema + "`n" + $load) | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) {
    throw "Open Food Facts import failed."
}
Write-Host "Open Food Facts snapshot imported."

