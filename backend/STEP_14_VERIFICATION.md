# Step 14 Server API verification

Step 14 was implemented and automatically verified on 17 July 2026.

## Implemented business endpoints

| # | Method and path |
|---:|---|
| 1 | `POST /api/v1/servers` |
| 2 | `GET /api/v1/servers/{id}` |
| 3 | `GET /api/v1/servers` |
| 4 | `PUT /api/v1/servers/{id}` |
| 5 | `DELETE /api/v1/servers/{id}?version={version}` |
| 6 | `PATCH /api/v1/servers/{id}/activation` |
| 7 | `PATCH /api/v1/servers/{id}/lifecycle` |
| 8 | `GET /api/v1/servers/by-owner/{employeeNumber}` |
| 9 | `POST /api/v1/servers/batch/lifecycle` |
| 10 | `GET /api/v1/servers/statistics` |

The honest implemented business endpoint count is 38 of 50: 10 Employee, 8
Department, 10 Product and 10 Server operations. Infrastructure endpoints are
excluded.

## Application behavior

- Validated hostnames, literal IPv4/IPv6 addresses and unique server identities.
- Database-aligned CPU and memory allowlists.
- Active owner and active department enforcement with assignment alignment.
- Search by hostname/OS/region plus environment, lifecycle, activation, owner and
  department filters.
- Zero-based pagination, 100-row maximum pages and strict sort allowlists.
- Optimistic version checks for update, delete, activation, lifecycle and batch
  lifecycle operations.
- Explicit lifecycle state machine with terminal retirement and automatic
  deactivation on retirement.
- Safe deletion only when no scan target history references the server.
- Atomic lifecycle transitions for up to 100 unique servers.
- Reconciled statistics by environment, lifecycle and region.
- Consistent 400 validation, 404 missing-resource and 409 conflict responses.

## Automated verification

```text
mvn -o clean verify
Main source files compiled: 99
Test source files compiled: 10
Tests run: 23
Failures: 0
Errors: 0
BUILD SUCCESS
```

The five new tests include three focused service-rule tests and two live HTTP
tests against MySQL 8.4 Testcontainers. The complete workflow asserts exactly ten
Server mappings and exercises every endpoint using temporary employees, servers
and scan history. It verifies validation, hostname conflicts, stale versions,
invalid transitions and blocked deletion. The full regression rechecks all prior
modules.

## Populated-database read-only verification

`scripts/Verify-Server-Apis-ReadOnly.ps1` started the packaged JAR, queried all
10,000 fictional servers and stopped it automatically.

| Check | Result |
|---|---:|
| Health | UP |
| Documented Employee APIs | 10 |
| Documented Department APIs | 8 |
| Documented Product APIs | 10 |
| Documented Server APIs | 10 |
| Implemented business APIs | 38 |
| Servers | 10,000 |
| Active / inactive servers | 9,500 / 500 |
| Environment groups | 4 |
| Lifecycle groups | 5 |
| Region groups | 5 |
| Sample server | 1 / srv-dev-00001 / 10.1.0.0 |
| Populated-database mutations | 0 |

List, activation totals, grouped statistics, ID lookup and owner lookup all
reconciled. Application startup and API requests contained no application errors.

## Manual verification boundary

Automatic Step 14 verification is complete. The user should run the application
in IntelliJ, inspect the ten Server Swagger operations, execute the read-only
examples, and run `ServerApiIntegrationTest` for the safe mutation workflow.
