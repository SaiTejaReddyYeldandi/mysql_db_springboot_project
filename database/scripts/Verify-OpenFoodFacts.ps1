param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$query = @"
SELECT COUNT(*) AS product_count FROM source_product.products;
SELECT COUNT(DISTINCT barcode) AS distinct_barcodes FROM source_product.products;
SELECT COUNT(*) AS invalid_barcodes FROM source_product.products WHERE barcode NOT REGEXP '^[0-9]{8,14}$';
SELECT COUNT(*) AS missing_names FROM source_product.products WHERE product_name IS NULL OR TRIM(product_name) = '';
SELECT COUNT(*) AS duplicate_barcodes FROM (SELECT barcode FROM source_product.products GROUP BY barcode HAVING COUNT(*) > 1) duplicates;
SELECT COUNT(*) AS products_with_brand FROM source_product.products WHERE brand IS NOT NULL;
SELECT COUNT(*) AS products_with_category FROM source_product.products WHERE primary_category IS NOT NULL;
SELECT nutrition_grade, COUNT(*) AS products FROM source_product.products GROUP BY nutrition_grade ORDER BY nutrition_grade;
"@
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot --batch --raw'
$query | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) {
    throw "Open Food Facts verification failed."
}

