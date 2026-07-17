CREATE INDEX idx_scan_result_risk_cover
ON operations.scan_results (
  outcome,
  risk_score,
  scan_target_id,
  critical_findings,
  high_findings
);

