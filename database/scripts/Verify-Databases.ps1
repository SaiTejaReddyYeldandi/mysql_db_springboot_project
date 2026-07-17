param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"

$query = @"
SELECT 'employees' AS table_name, COUNT(*) AS row_count FROM employees.employees
UNION ALL SELECT 'departments', COUNT(*) FROM employees.departments
UNION ALL SELECT 'dept_emp', COUNT(*) FROM employees.dept_emp
UNION ALL SELECT 'dept_manager', COUNT(*) FROM employees.dept_manager
UNION ALL SELECT 'titles', COUNT(*) FROM employees.titles
UNION ALL SELECT 'salaries', COUNT(*) FROM employees.salaries;
SELECT 'total_source_rows' AS metric,
       (SELECT COUNT(*) FROM employees.employees)
     + (SELECT COUNT(*) FROM employees.departments)
     + (SELECT COUNT(*) FROM employees.dept_emp)
     + (SELECT COUNT(*) FROM employees.dept_manager)
     + (SELECT COUNT(*) FROM employees.titles)
     + (SELECT COUNT(*) FROM employees.salaries) AS value;
SELECT 'orphan_department_assignments' AS metric, COUNT(*) AS value
FROM employees.dept_emp de
LEFT JOIN employees.employees e ON e.emp_no = de.emp_no
LEFT JOIN employees.departments d ON d.dept_no = de.dept_no
WHERE e.emp_no IS NULL OR d.dept_no IS NULL;
SELECT 'orphan_salary_records' AS metric, COUNT(*) AS value
FROM employees.salaries s
LEFT JOIN employees.employees e ON e.emp_no = s.emp_no
WHERE e.emp_no IS NULL;
"@

$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot --batch --raw'
$query | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) {
    throw "Database verification query failed."
}
