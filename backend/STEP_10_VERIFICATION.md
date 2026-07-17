# Step 10 persistence-layer verification

Step 10 was implemented and automatically verified on 17 July 2026.

## Implemented scope

- Froze exactly 50 planned business contracts in `API_CATALOG.md`.
- Added Flyway V6 for `application_departments`.
- Seeded the nine departments from the fabricated public Employees test dataset.
- Added employee-department, server-owner, server-department,
  scan-requester and scan-department foreign keys.
- Mapped nine domain entities: Department, Employee, Product, Server, ScanJob,
  ScanJobTarget, ScanResult, ScanError and ScanProgressEvent.
- Added status enums and converters for lowercase server database values.
- Added nine Spring Data repository interfaces.
- Kept relationships lazy and unidirectional to avoid large object graphs.
- Preserved optimistic locking on mutable aggregate roots.

No controller, service or business REST endpoint was added. The honest business
endpoint count remains 0 of 50.

## Clean-database verification

`mvn clean verify` produced:

```text
Compiled main source files: 42
Discovered repositories: 9
Flyway migrations applied: 6
Application tables: 10
Tests: 3 passed, 0 failures, 0 errors
BUILD SUCCESS
```

The Testcontainers integration test starts MySQL 8.4, migrates an empty database,
allows Hibernate to validate every mapped column, inserts a small linked employee,
product, three-server and scan-job graph, and queries every repository. Test data
is transactionally rolled back and never touches the populated database.

## Populated-database preflight

Before migration, read-only checks returned zero for:

- employee department gaps;
- server department gaps;
- scan-job department gaps;
- missing server owners; and
- missing scan-job requesters.

## Populated-database migration

The packaged application applied V6 and reached health `UP`. OpenAPI remained
3.1.0 and Swagger returned HTTP 200.

```text
Flyway history:
5  Existing verified schema                         BASELINE  success
6  create application departments and relationships SQL       success
```

| Entity | Rows after migration |
|---|---:|
| Departments | 9 |
| Employees | 300,024 |
| Products | 25,000 |
| Servers | 10,000 |
| Scan jobs | 500 |

All five new foreign keys exist. Employee-department, server-owner,
server-department, scan-requester and scan-department gap checks are zero. Runtime
startup contained no application error or exception.

## Manual verification boundary

The automatic checks are complete. The user should now open the project in
IntelliJ, reload Maven, run `mvn clean verify`, inspect V6 and the feature packages,
then connect to `operations` and run the documented read-only queries before Step
11 begins.
