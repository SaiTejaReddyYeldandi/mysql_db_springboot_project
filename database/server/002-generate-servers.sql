TRUNCATE TABLE operations.servers;

INSERT INTO operations.servers (
    hostname,
    ip_address,
    environment,
    operating_system,
    region,
    lifecycle_status,
    active,
    cpu_cores,
    memory_gb,
    owner_employee_number,
    department_number,
    last_seen_at,
    source_system,
    source_seed
)
SELECT
    CONCAT(
      'srv-',
      CASE MOD(seed.seq_no, 4)
        WHEN 0 THEN 'prod'
        WHEN 1 THEN 'dev'
        WHEN 2 THEN 'test'
        ELSE 'stage'
      END,
      '-', LPAD(seed.seq_no, 5, '0')
    ),
    INET6_ATON(CONCAT(
      '10.',
      CAST(FLOOR((seed.seq_no - 1) / 65536) + 1 AS UNSIGNED), '.',
      CAST(FLOOR(MOD(seed.seq_no - 1, 65536) / 256) AS UNSIGNED), '.',
      CAST(MOD(seed.seq_no - 1, 256) AS UNSIGNED)
    )),
    CASE MOD(seed.seq_no, 4)
      WHEN 0 THEN 'production'
      WHEN 1 THEN 'development'
      WHEN 2 THEN 'test'
      ELSE 'staging'
    END,
    CASE MOD(seed.seq_no, 6)
      WHEN 0 THEN 'Ubuntu 24.04 LTS'
      WHEN 1 THEN 'Red Hat Enterprise Linux 9'
      WHEN 2 THEN 'Windows Server 2022'
      WHEN 3 THEN 'Amazon Linux 2023'
      WHEN 4 THEN 'Debian 12'
      ELSE 'Rocky Linux 9'
    END,
    CASE MOD(seed.seq_no, 5)
      WHEN 0 THEN 'eu-west-2'
      WHEN 1 THEN 'us-east-1'
      WHEN 2 THEN 'us-west-2'
      WHEN 3 THEN 'ap-south-1'
      ELSE 'eu-central-1'
    END,
    CASE MOD(seed.seq_no, 20)
      WHEN 0 THEN 'maintenance'
      WHEN 1 THEN 'offline'
      WHEN 2 THEN 'provisioning'
      WHEN 3 THEN 'retired'
      ELSE 'online'
    END,
    CASE WHEN MOD(seed.seq_no, 20) = 3 THEN FALSE ELSE TRUE END,
    CASE MOD(seed.seq_no, 6)
      WHEN 0 THEN 2 WHEN 1 THEN 4 WHEN 2 THEN 8
      WHEN 3 THEN 16 WHEN 4 THEN 32 ELSE 64
    END,
    CASE MOD(seed.seq_no, 7)
      WHEN 0 THEN 4 WHEN 1 THEN 8 WHEN 2 THEN 16 WHEN 3 THEN 32
      WHEN 4 THEN 64 WHEN 5 THEN 128 ELSE 256
    END,
    seed.emp_no,
    seed.dept_no,
    TIMESTAMPADD(MINUTE, -MOD(seed.seq_no * 17, 10080), TIMESTAMP('2026-07-16 12:00:00')),
    'DETERMINISTIC_DEMO_GENERATOR',
    'server-seed-v1'
FROM (
    SELECT
      e.emp_no,
      de.dept_no,
      ROW_NUMBER() OVER (ORDER BY e.emp_no) AS seq_no
    FROM employees.employees e
    JOIN employees.dept_emp de
      ON de.emp_no = e.emp_no
     AND de.to_date = '9999-01-01'
    ORDER BY e.emp_no
    LIMIT 10000
) seed;
