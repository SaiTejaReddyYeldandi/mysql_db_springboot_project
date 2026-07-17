TRUNCATE TABLE operations.application_employees;
TRUNCATE TABLE operations.application_products;

INSERT INTO operations.application_employees (
  external_employee_number, first_name, last_name, email, hire_date,
  employment_status, department_number, job_title, source_system,
  source_updated_at, synchronized_at, version
)
SELECT
  e.emp_no,
  e.first_name,
  e.last_name,
  CONCAT('employee.', e.emp_no, '@portfolio.example'),
  e.hire_date,
  CASE WHEN latest_department.to_date = '9999-01-01' THEN 'ACTIVE' ELSE 'INACTIVE' END,
  latest_department.dept_no,
  latest_title.title,
  'MYSQL_EMPLOYEES_SAMPLE',
  TIMESTAMP(e.hire_date),
  TIMESTAMP('2026-07-16 12:00:00'),
  0
FROM employees.employees e
LEFT JOIN (
  SELECT emp_no, dept_no, to_date
  FROM (
    SELECT emp_no, dept_no, to_date,
      ROW_NUMBER() OVER (PARTITION BY emp_no ORDER BY to_date DESC, from_date DESC, dept_no) AS position_number
    FROM employees.dept_emp
  ) ranked_departments
  WHERE position_number = 1
) latest_department ON latest_department.emp_no = e.emp_no
LEFT JOIN (
  SELECT emp_no, title
  FROM (
    SELECT emp_no, title,
      ROW_NUMBER() OVER (PARTITION BY emp_no ORDER BY to_date DESC, from_date DESC, title) AS position_number
    FROM employees.titles
  ) ranked_titles
  WHERE position_number = 1
) latest_title ON latest_title.emp_no = e.emp_no;

INSERT INTO operations.application_products (
  external_barcode, product_name, brand, primary_category, quantity_description,
  nutrition_grade, unit_price, inventory_quantity, product_status, source_system,
  source_updated_at, synchronized_at, version
)
SELECT
  p.barcode,
  p.product_name,
  p.brand,
  p.primary_category,
  p.quantity,
  p.nutrition_grade,
  CAST(1.00 + MOD(p.id * 37, 19900) / 100.0 AS DECIMAL(10,2)),
  MOD(p.id * 53, 1001),
  CASE WHEN MOD(p.id, 20) = 0 THEN 'INACTIVE' ELSE 'ACTIVE' END,
  'OPEN_FOOD_FACTS',
  p.source_modified_at,
  TIMESTAMP('2026-07-16 12:00:00'),
  0
FROM source_product.products p
ORDER BY p.id;

