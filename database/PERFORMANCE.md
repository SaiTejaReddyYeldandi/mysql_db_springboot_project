# Database performance baseline

Measured locally on 17 July 2026 using MySQL 8.4 and `EXPLAIN ANALYZE`.
Timings are environment-specific and should be treated as a development baseline,
not a production service-level guarantee.

| API query pattern | Access strategy | Observed time |
|---|---|---:|
| Employee keyset page after ID 200,000 | Primary-key range | 1.04 ms |
| Employee by department and active status | Composite index lookup | 0.33 ms |
| Employee by last name | Name index lookup | 0.41 ms |
| Product-name prefix | Name-index range | 1.52 ms |
| Product by brand and status | Composite covering lookup | 0.04 ms |
| Server by environment and lifecycle status | Composite index lookup | 2.54 ms |
| Recent completed scan jobs | Reverse composite-index lookup | 0.41 ms |
| Targets for job and status | Composite index lookup | 0.65 ms |
| Latest job progress | Reverse index lookup | 0.02 ms |
| High-risk results after optimization | Covering range plus PK join | 1.04 ms |

## Measured optimization

The original high-risk-result index contained only outcome and risk score. The
query took approximately 107 ms because MySQL performed repeated row lookups before
joining targets. `idx_scan_result_risk_cover` adds the target and selected finding
counts to the secondary index. The remeasured query took approximately 1.04 ms,
an observed reduction of about 99% in this local run.

## Quality checks

All checked invalid statuses, duplicates, invalid counters, risk-score violations,
duplicate job/server targets and audit failures returned zero.

| Schema | Data plus indexes |
|---|---:|
| employees | 51.19 MB |
| operations | 158.02 MB |
| source_product | 13.58 MB |
| **Total** | **222.79 MB** |

