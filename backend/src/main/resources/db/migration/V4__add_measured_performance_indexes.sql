CREATE INDEX idx_scan_result_risk_cover
ON scan_results (
    outcome,
    risk_score,
    scan_target_id,
    critical_findings,
    high_findings
);

