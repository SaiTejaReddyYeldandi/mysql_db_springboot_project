param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$query = @"
SELECT COUNT(*) AS source_employees FROM employees.employees;
SELECT COUNT(*) AS projected_employees FROM operations.application_employees;
SELECT COUNT(DISTINCT external_employee_number) AS distinct_employee_sources FROM operations.application_employees;
SELECT employment_status, COUNT(*) AS employees FROM operations.application_employees GROUP BY employment_status ORDER BY employment_status;
SELECT COUNT(*) AS employees_without_source
FROM operations.application_employees a LEFT JOIN employees.employees e ON e.emp_no=a.external_employee_number
WHERE e.emp_no IS NULL;
SELECT COUNT(*) AS source_employees_without_projection
FROM employees.employees e LEFT JOIN operations.application_employees a ON a.external_employee_number=e.emp_no
WHERE a.id IS NULL;
SELECT COUNT(*) AS employee_department_mismatches
FROM operations.application_employees a
LEFT JOIN employees.dept_emp de ON de.emp_no=a.external_employee_number AND de.dept_no=a.department_number
WHERE a.department_number IS NOT NULL AND de.emp_no IS NULL;
SELECT COUNT(*) AS source_products FROM source_product.products;
SELECT COUNT(*) AS projected_products FROM operations.application_products;
SELECT COUNT(DISTINCT external_barcode) AS distinct_product_sources FROM operations.application_products;
SELECT product_status, COUNT(*) AS products FROM operations.application_products GROUP BY product_status ORDER BY product_status;
SELECT COUNT(*) AS products_without_source
FROM operations.application_products a LEFT JOIN source_product.products p ON p.barcode=a.external_barcode
WHERE p.id IS NULL;
SELECT COUNT(*) AS source_products_without_projection
FROM source_product.products p LEFT JOIN operations.application_products a ON a.external_barcode=p.barcode
WHERE a.id IS NULL;
SELECT COUNT(*) AS invalid_product_prices FROM operations.application_products WHERE unit_price < 0;
SELECT COUNT(*) AS nonzero_initial_versions FROM operations.application_employees WHERE version <> 0;
SELECT COUNT(*) AS nonzero_product_versions FROM operations.application_products WHERE version <> 0;
"@
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot --batch --raw'
$query | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) { throw "Application projection verification failed." }

