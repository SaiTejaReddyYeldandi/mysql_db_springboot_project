# Step 12 Department API verification

Step 12 was implemented and automatically verified on 17 July 2026.

## Implemented business endpoints

| # | Method and path |
|---:|---|
| 1 | `POST /api/v1/departments` |
| 2 | `GET /api/v1/departments/{id}` |
| 3 | `GET /api/v1/departments` |
| 4 | `PUT /api/v1/departments/{id}` |
| 5 | `PATCH /api/v1/departments/{id}/status` |
| 6 | `GET /api/v1/departments/{id}/employees` |
| 7 | `GET /api/v1/departments/{id}/servers` |
| 8 | `GET /api/v1/departments/{id}/summary` |

The honest implemented business endpoint count is 18 of 50: 10 Employee plus
8 Department operations. Infrastructure endpoints are excluded.

## Application behavior

- Validated create, update and status-change request contracts.
- Unique department numbers and case-insensitive department names.
- Specification-based name/number search and status filtering.
- Zero-based pagination, 100-row maximum pages and strict sort allowlists.
- Optimistic version checks for update and lifecycle changes.
- Guarded deactivation when active employees, active servers or running scan jobs
  remain in the department.
- Paginated employee and server relationship views.
- Summary counts for employees, servers and scan jobs.
- Consistent 400 validation, 404 missing-resource and 409 conflict responses.

## Automated verification

```text
mvn -o clean verify
Main source files compiled: 71
Test source files compiled: 6
Tests run: 13
Failures: 0
Errors: 0
BUILD SUCCESS
```

The five new tests include three focused service-rule tests and two live HTTP
tests against MySQL 8.4 Testcontainers. The HTTP workflow asserts exactly eight
Department mappings and exercises every endpoint, validation, duplicate numbers
and names, stale versions, permitted deactivation and blocked deactivation. The
complete 13-test regression also reverified the Employee and persistence modules.

## Populated-database read-only verification

`scripts/Verify-Department-Apis-ReadOnly.ps1` started the packaged JAR, queried
the populated local schema and stopped the process automatically.

| Check | Result |
|---|---:|
| Health | UP |
| Documented Employee APIs | 10 |
| Documented Department APIs | 8 |
| Implemented business APIs | 18 |
| Departments | 9 |
| Verified department | d005 / Development |
| Development employees / active | 76,958 / 61,386 |
| Development servers / active | 2,550 / 2,412 |
| Development scan jobs / running | 126 / 0 |
| Populated-database mutations | 0 |

Employee and server relationship totals reconciled with the summary endpoint.
Application startup and API requests contained no application errors.

## Manual verification boundary

Automatic Step 12 verification is complete. The user should run the application
in IntelliJ, inspect the eight Department operations in Swagger UI, execute the
read-only examples, and optionally use temporary departments for mutation tests
before Step 13 begins.
