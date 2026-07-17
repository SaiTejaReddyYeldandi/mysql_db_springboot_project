ANALYZE TABLE operations.scan_results;

EXPLAIN ANALYZE
SELECT r.id, t.server_id, r.risk_score, r.critical_findings, r.high_findings
FROM operations.scan_results r
JOIN operations.scan_job_targets t ON t.id = r.scan_target_id
WHERE r.outcome = 'SUCCESS' AND r.risk_score >= 90
ORDER BY r.risk_score DESC
LIMIT 50;

