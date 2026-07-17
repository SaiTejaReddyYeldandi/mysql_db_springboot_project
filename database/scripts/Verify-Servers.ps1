param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$query = @"
SELECT COUNT(*) AS server_count FROM operations.servers;
SELECT COUNT(DISTINCT hostname) AS distinct_hostnames FROM operations.servers;
SELECT COUNT(DISTINCT ip_address) AS distinct_ip_addresses FROM operations.servers;
SELECT COUNT(*) AS invalid_private_ips FROM operations.servers WHERE INET6_NTOA(ip_address) NOT LIKE '10.%';
SELECT COUNT(*) AS orphan_employee_owners
FROM operations.servers s LEFT JOIN employees.employees e ON e.emp_no = s.owner_employee_number
WHERE e.emp_no IS NULL;
SELECT COUNT(*) AS orphan_departments
FROM operations.servers s LEFT JOIN employees.departments d ON d.dept_no = s.department_number
WHERE d.dept_no IS NULL;
SELECT COUNT(*) AS owner_department_mismatches
FROM operations.servers s
LEFT JOIN employees.dept_emp de
  ON de.emp_no = s.owner_employee_number
 AND de.dept_no = s.department_number
 AND de.to_date = '9999-01-01'
WHERE de.emp_no IS NULL;
SELECT `environment`, COUNT(*) AS servers FROM operations.servers GROUP BY `environment` ORDER BY `environment`;
SELECT lifecycle_status, COUNT(*) AS servers FROM operations.servers GROUP BY lifecycle_status ORDER BY lifecycle_status;
SELECT region, COUNT(*) AS servers FROM operations.servers GROUP BY region ORDER BY region;
"@
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot --batch --raw'
$query | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) {
    throw "Server verification failed."
}
