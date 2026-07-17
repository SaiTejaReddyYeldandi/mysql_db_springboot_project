# Step 11 Employee API verification

Step 11 was implemented and automatically verified on 17 July 2026.

## Implemented business endpoints

| # | Method and path |
|---:|---|
| 1 | `POST /api/v1/employees` |
| 2 | `GET /api/v1/employees/{id}` |
| 3 | `GET /api/v1/employees` |
| 4 | `PUT /api/v1/employees/{id}` |
| 5 | `PATCH /api/v1/employees/{id}/status` |
| 6 | `PATCH /api/v1/employees/{id}/department` |
| 7 | `GET /api/v1/employees/by-number/{employeeNumber}` |
| 8 | `GET /api/v1/employees/{id}/servers` |
| 9 | `POST /api/v1/employees/batch/status` |
| 10 | `GET /api/v1/employees/statistics` |

The implemented business endpoint count is 10 of 50. Infrastructure endpoints
are excluded.

## Application behavior

- Bean Validation request contracts and normalized names/emails.
- External employee-number and case-insensitive email uniqueness.
- Active-department enforcement for creation and transfer.
- Specification-based search, department/status/title filtering and pagination.
- Allowlisted sorting and page sizes from 1 through 100.
- Optimistic version checks on update, status, transfer and batch operations.
- Atomic batch status changes for up to 100 unique employees.
- Lazy employee-server paging with binary IP conversion.
- Status totals, unassigned totals and nine department statistics.
- Consistent 400 validation, 404 missing-resource and 409 conflict responses.
- Highest-precedence application error advice over Boot problem-details defaults.

## Automated verification

```text
mvn -o clean verify
Main source files compiled: 60
Test source files compiled: 4
Tests run: 8
Failures: 0
Errors: 0
BUILD SUCCESS
```

Coverage includes three service-rule tests, two complete live-HTTP Employee API
tests, two persistence integration tests and one pagination unit test. The HTTP
test asserts exactly ten Employee request mappings and executes every endpoint
against a clean MySQL 8.4 Testcontainer. It also verifies validation, duplicate
employee numbers and stale versions.

## Populated-database read-only verification

`scripts/Verify-Employee-Apis-ReadOnly.ps1` started the packaged JAR, queried the
real populated local schema and stopped the process automatically.

| Check | Result |
|---|---:|
| Health | UP |
| Documented Employee APIs | 10 |
| Employee list total | 300,024 |
| Statistics total | 300,024 |
| Active employees | 240,124 |
| Inactive employees | 59,900 |
| Department statistic groups | 9 |
| Known employee lookup | 10001 / d005 |
| Populated-database mutations | 0 |

The list and statistics reconciled, and startup logs contained no application
error or exception.

## Manual verification boundary

Automatic Step 11 verification is complete. The user should now run the build in
IntelliJ, start the application, inspect the Employee section in Swagger and use
the documented sample requests before Step 12 begins.
