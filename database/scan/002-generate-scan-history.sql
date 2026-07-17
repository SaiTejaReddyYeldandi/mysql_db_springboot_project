SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE operations.scan_errors;
TRUNCATE TABLE operations.scan_results;
TRUNCATE TABLE operations.scan_progress_events;
TRUNCATE TABLE operations.scan_job_targets;
TRUNCATE TABLE operations.scan_jobs;
SET FOREIGN_KEY_CHECKS = 1;

INSERT INTO operations.scan_jobs (
  job_reference, requested_by_employee_number, department_number, status,
  total_targets, completed_targets, successful_targets, failed_targets,
  retry_of_job_id, started_at, finished_at
)
SELECT
  CONCAT('SCAN-', LPAD(seed.seq_no, 6, '0')),
  seed.emp_no,
  seed.dept_no,
  CASE MOD(seed.seq_no, 10)
    WHEN 0 THEN 'CANCELLED'
    WHEN 1 THEN 'FAILED'
    WHEN 2 THEN 'PARTIAL'
    ELSE 'COMPLETED'
  END,
  120,
  CASE WHEN MOD(seed.seq_no, 10) = 0 THEN 48 ELSE 120 END,
  CASE MOD(seed.seq_no, 10)
    WHEN 0 THEN 46
    WHEN 1 THEN 90
    WHEN 2 THEN 110
    ELSE 118
  END,
  CASE MOD(seed.seq_no, 10)
    WHEN 0 THEN 2
    WHEN 1 THEN 30
    WHEN 2 THEN 10
    ELSE 2
  END,
  NULL,
  TIMESTAMPADD(HOUR, -seed.seq_no * 6, TIMESTAMP('2026-07-16 12:00:00')),
  TIMESTAMPADD(SECOND,
    CASE WHEN MOD(seed.seq_no, 10) = 0 THEN 180 ELSE 420 END,
    TIMESTAMPADD(HOUR, -seed.seq_no * 6, TIMESTAMP('2026-07-16 12:00:00')))
FROM (
  SELECT e.emp_no, de.dept_no, ROW_NUMBER() OVER (ORDER BY e.emp_no) AS seq_no
  FROM employees.employees e
  JOIN employees.dept_emp de ON de.emp_no = e.emp_no AND de.to_date = '9999-01-01'
  ORDER BY e.emp_no
  LIMIT 500
) seed;

UPDATE operations.scan_jobs retry_job
JOIN operations.scan_jobs original_job ON original_job.id = retry_job.id - 1
SET retry_job.retry_of_job_id = original_job.id
WHERE MOD(retry_job.id, 25) = 0;

INSERT INTO operations.scan_job_targets (
  scan_job_id, server_id, target_sequence, status, attempt_count, started_at, finished_at
)
SELECT
  j.id,
  s.id,
  nums.target_seq,
  CASE
    WHEN j.status = 'CANCELLED' AND nums.target_seq > 48 THEN 'CANCELLED'
    WHEN j.status = 'CANCELLED' AND MOD(nums.target_seq, 24) = 0 THEN 'FAILED'
    WHEN j.status = 'FAILED' AND MOD(nums.target_seq, 4) = 0 THEN 'FAILED'
    WHEN j.status = 'PARTIAL' AND MOD(nums.target_seq, 12) = 0 THEN 'FAILED'
    WHEN j.status = 'COMPLETED' AND MOD(nums.target_seq, 60) = 0 THEN 'FAILED'
    ELSE 'SUCCEEDED'
  END,
  CASE
    WHEN j.status = 'CANCELLED' AND nums.target_seq > 48 THEN 0
    WHEN (j.status = 'CANCELLED' AND MOD(nums.target_seq, 24) = 0)
      OR (j.status = 'FAILED' AND MOD(nums.target_seq, 4) = 0)
      OR (j.status = 'PARTIAL' AND MOD(nums.target_seq, 12) = 0)
      OR (j.status = 'COMPLETED' AND MOD(nums.target_seq, 60) = 0)
      THEN 2
    ELSE 1
  END,
  CASE WHEN j.status = 'CANCELLED' AND nums.target_seq > 48 THEN NULL
    ELSE TIMESTAMPADD(SECOND, nums.target_seq * 2, j.started_at) END,
  CASE WHEN j.status = 'CANCELLED' AND nums.target_seq > 48 THEN NULL
    ELSE TIMESTAMPADD(SECOND, nums.target_seq * 2 + 1 + MOD(nums.target_seq, 7), j.started_at) END
FROM operations.scan_jobs j
JOIN (
  SELECT ROW_NUMBER() OVER (ORDER BY emp_no) AS target_seq
  FROM employees.employees
  ORDER BY emp_no
  LIMIT 120
) nums
JOIN operations.servers s
  ON s.id = MOD((j.id - 1) * 120 + nums.target_seq - 1, 10000) + 1;

INSERT INTO operations.scan_results (
  scan_target_id, outcome, risk_score, critical_findings, high_findings,
  medium_findings, low_findings, duration_ms, scanned_at
)
SELECT
  t.id,
  CASE WHEN t.status = 'SUCCEEDED' THEN 'SUCCESS' ELSE 'FAILED' END,
  CASE WHEN t.status = 'SUCCEEDED' THEN MOD(t.server_id * 37 + t.scan_job_id * 13, 10001) / 100.0 ELSE NULL END,
  CASE WHEN t.status = 'SUCCEEDED' THEN MOD(t.server_id, 3) ELSE 0 END,
  CASE WHEN t.status = 'SUCCEEDED' THEN MOD(t.server_id, 7) ELSE 0 END,
  CASE WHEN t.status = 'SUCCEEDED' THEN MOD(t.server_id, 13) ELSE 0 END,
  CASE WHEN t.status = 'SUCCEEDED' THEN MOD(t.server_id, 20) ELSE 0 END,
  800 + MOD(t.server_id * 41, 9200),
  t.finished_at
FROM operations.scan_job_targets t
WHERE t.status IN ('SUCCEEDED', 'FAILED');

INSERT INTO operations.scan_errors (
  scan_target_id, error_code, error_message, retryable, occurred_at
)
SELECT
  t.id,
  CASE MOD(t.id, 3)
    WHEN 0 THEN 'CONNECTION_TIMEOUT'
    WHEN 1 THEN 'AUTHENTICATION_FAILED'
    ELSE 'AGENT_UNAVAILABLE'
  END,
  CASE MOD(t.id, 3)
    WHEN 0 THEN 'The server did not respond before the configured timeout.'
    WHEN 1 THEN 'The scan credential was rejected by the target server.'
    ELSE 'The server scan agent was unavailable.'
  END,
  CASE WHEN MOD(t.id, 3) = 1 THEN FALSE ELSE TRUE END,
  t.finished_at
FROM operations.scan_job_targets t
WHERE t.status = 'FAILED';

INSERT INTO operations.scan_progress_events (
  scan_job_id, event_sequence, completed_targets, total_targets, status, recorded_at
)
SELECT
  j.id,
  nums.event_seq,
  LEAST(nums.event_seq * 24, j.completed_targets),
  j.total_targets,
  CASE WHEN nums.event_seq = 5 OR nums.event_seq * 24 >= j.completed_targets
    THEN j.status ELSE 'RUNNING' END,
  TIMESTAMPADD(SECOND, nums.event_seq * 75, j.started_at)
FROM operations.scan_jobs j
JOIN (
  SELECT ROW_NUMBER() OVER (ORDER BY emp_no) - 1 AS event_seq
  FROM employees.employees
  ORDER BY emp_no
  LIMIT 6
) nums;
