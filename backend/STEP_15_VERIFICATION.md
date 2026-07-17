# Step 15 Scan Job API and final backend verification

Step 15 and the complete 50-API backend were implemented and automatically
verified on 17 July 2026.

## Implemented business endpoints

| # | Method and path |
|---:|---|
| 1 | `POST /api/v1/scan-jobs` |
| 2 | `GET /api/v1/scan-jobs/{id}` |
| 3 | `GET /api/v1/scan-jobs` |
| 4 | `GET /api/v1/scan-jobs/{id}/progress` |
| 5 | `POST /api/v1/scan-jobs/{id}/cancel` |
| 6 | `POST /api/v1/scan-jobs/{id}/retry` |
| 7 | `GET /api/v1/scan-jobs/{id}/targets` |
| 8 | `GET /api/v1/scan-jobs/{id}/results` |
| 9 | `GET /api/v1/scan-jobs/{id}/errors` |
| 10 | `GET /api/v1/scan-jobs/{id}/progress-events` |
| 11 | `POST /api/v1/scan-jobs/batch/cancel` |
| 12 | `GET /api/v1/scan-jobs/statistics` |

The honest implemented business endpoint count is **50 of 50**: 10 Employee,
8 Department, 10 Product, 10 Server and 12 Scan Job operations. Actuator,
OpenAPI and Swagger endpoints remain excluded.

## Asynchronous processing behavior

- Validates an active requester, active department and up to 200 unique active
  departmental servers.
- Creates the job, pending targets and initial progress event transactionally.
- Starts execution only after the creation transaction commits.
- Uses Spring `@Async`, a bounded `ThreadPoolTaskExecutor` and
  `CompletableFuture` fan-out.
- Claims and completes each target in short independent transactions.
- Serializes shared job-counter changes with a pessimistic database lock.
- Produces deterministic portfolio success/failure results without contacting
  real infrastructure.
- Persists result findings, retryable errors and progress events every 10 targets.
- Calculates COMPLETED, PARTIAL and FAILED outcomes from target counters.
- Supports polling while work continues in background threads.
- Cancels pending/running targets safely, including atomic batch cancellation.
- Retries failed or cancelled targets as a new job with `retryOfJobId` lineage.
- Provides strict page/sort rules and consistent 400/404/409 responses.

## Complete automated verification

```text
mvn -o clean verify
Main source files compiled: 117
Test source files compiled: 12
Tests run: 28
Failures: 0
Errors: 0
BUILD SUCCESS
```

The five new tests include service-rule tests and two live asynchronous HTTP
workflows against MySQL 8.4 Testcontainers. They assert exactly 12 Scan Job
mappings and verify parallel execution, polling, results, errors, progress events,
retry lineage, single cancellation, batch cancellation, statistics, validation,
relationship conflicts and missing resources. All previous module tests also pass.

## Final populated-database read-only audit

`scripts/Verify-All-50-Apis-ReadOnly.ps1` started the final JAR, queried the
populated schema, reconciled every Scan Job relationship, counted OpenAPI
operations and stopped the application automatically.

| Check | Result |
|---|---:|
| Health | UP |
| Employee APIs | 10 |
| Department APIs | 8 |
| Product APIs | 10 |
| Server APIs | 10 |
| Scan Job APIs | 12 |
| **Implemented business APIs** | **50** |
| Scan jobs | 500 |
| Scan targets | 60,000 |
| Successful targets | 53,600 |
| Failed targets | 2,800 |
| Sample job | 1 / SCAN-000001 / FAILED |
| Sample progress events | 6 |
| Populated-database mutations | 0 |

Job metadata, progress, target, result, error and progress-event totals
reconciled. Startup and read-only requests contained no application errors.

## Scope boundary

The backend implementation target is complete. Remaining work is manual IntelliJ
verification, optional performance/load measurement of the new APIs, final code
review, Git commit/push/PR, and interview practice. This remains a personal
portfolio project and must not be represented as Optum source code.
