param([string]$Container = "operations-mysql")

$ErrorActionPreference = "Stop"
$query = @"
SELECT COUNT(*) AS scan_jobs FROM operations.scan_jobs;
SELECT COUNT(*) AS scan_targets FROM operations.scan_job_targets;
SELECT COUNT(*) AS scan_results FROM operations.scan_results;
SELECT COUNT(*) AS scan_errors FROM operations.scan_errors;
SELECT COUNT(*) AS progress_events FROM operations.scan_progress_events;
SELECT status, COUNT(*) AS jobs FROM operations.scan_jobs GROUP BY status ORDER BY status;
SELECT status, COUNT(*) AS targets FROM operations.scan_job_targets GROUP BY status ORDER BY status;
SELECT COUNT(*) AS job_counter_mismatches
FROM operations.scan_jobs j
JOIN (
  SELECT scan_job_id,
    SUM(status IN ('SUCCEEDED','FAILED')) AS completed_count,
    SUM(status = 'SUCCEEDED') AS success_count,
    SUM(status = 'FAILED') AS failure_count,
    COUNT(*) AS total_count
  FROM operations.scan_job_targets GROUP BY scan_job_id
) actual ON actual.scan_job_id = j.id
WHERE j.total_targets <> actual.total_count
   OR j.completed_targets <> actual.completed_count
   OR j.successful_targets <> actual.success_count
   OR j.failed_targets <> actual.failure_count;
SELECT COUNT(*) AS targets_without_jobs
FROM operations.scan_job_targets t LEFT JOIN operations.scan_jobs j ON j.id=t.scan_job_id WHERE j.id IS NULL;
SELECT COUNT(*) AS targets_without_servers
FROM operations.scan_job_targets t LEFT JOIN operations.servers s ON s.id=t.server_id WHERE s.id IS NULL;
SELECT COUNT(*) AS processed_targets_without_results
FROM operations.scan_job_targets t LEFT JOIN operations.scan_results r ON r.scan_target_id=t.id
WHERE t.status IN ('SUCCEEDED','FAILED') AND r.id IS NULL;
SELECT COUNT(*) AS results_for_unprocessed_targets
FROM operations.scan_results r JOIN operations.scan_job_targets t ON t.id=r.scan_target_id
WHERE t.status NOT IN ('SUCCEEDED','FAILED');
SELECT COUNT(*) AS failed_targets_without_errors
FROM operations.scan_job_targets t LEFT JOIN operations.scan_errors e ON e.scan_target_id=t.id
WHERE t.status='FAILED' AND e.id IS NULL;
SELECT COUNT(*) AS requester_department_mismatches
FROM operations.scan_jobs j
LEFT JOIN employees.dept_emp de ON de.emp_no=j.requested_by_employee_number
 AND de.dept_no=j.department_number AND de.to_date='9999-01-01'
WHERE de.emp_no IS NULL;
SELECT COUNT(*) AS jobs_without_six_progress_events
FROM (
  SELECT j.id FROM operations.scan_jobs j
  LEFT JOIN operations.scan_progress_events p ON p.scan_job_id=j.id
  GROUP BY j.id HAVING COUNT(p.id) <> 6
) invalid_progress_counts;
SELECT COUNT(*) AS invalid_retry_relationships
FROM operations.scan_jobs retry_job
LEFT JOIN operations.scan_jobs original_job ON original_job.id=retry_job.retry_of_job_id
WHERE retry_job.retry_of_job_id IS NOT NULL AND original_job.id IS NULL;
"@
$mysqlCommand = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot --batch --raw'
$query | docker exec -i $Container sh -c $mysqlCommand
if ($LASTEXITCODE -ne 0) { throw "Scan history verification failed." }
