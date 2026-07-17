# Operations Platform backend

Java 17 / Spring Boot backend for the verified MySQL data platform. Steps 9 and
10 establish the production-shaped application and persistence foundations.
Steps 11 through 15 implement all 50 business APIs through the Employee,
Department, Product, Server and Scan Job modules.

## Foundation

- Spring Boot 4.1.0 with Java 17 bytecode compatibility
- Spring MVC, Jakarta Validation, Spring Data JPA and MySQL
- Flyway migrations with safe baselining of the populated local schema
- OpenAPI 3.1 and Swagger UI
- Actuator health, info and metrics endpoints
- Correlation IDs and one consistent validation/error response shape
- Bounded asynchronous executor for future scan-job processing
- Graceful shutdown, HikariCP pooling and optimistic-lock-ready tables

The code is separated into `employee`, `department`, `product`, `server` and
`scanjob` feature packages. Shared HTTP contracts and error handling live in
`common`; runtime wiring lives in `config`. Actuator and documentation endpoints
are infrastructure endpoints and do not count toward the planned 50 business APIs.

## Persistence layer

- 9 domain entities and 9 Spring Data repositories
- Strict Hibernate schema validation; Hibernate does not create the schema
- Java enums for lifecycle and status values
- Explicit converters for lowercase server environment/lifecycle database values
- Lazy, unidirectional employee, department, server and scan-job relationships
- Optimistic-lock version mappings for mutable aggregate roots
- Flyway V6 with 9 departments and 5 validated foreign keys

The exact endpoint count is frozen in `API_CATALOG.md`. All 10 Employee, 8
Department, 10 Product, 10 Server and 12 Scan Job endpoints have controllers,
services, persistence behavior and tests.

## Employee APIs

The Employee module supports create, ID lookup, external-number lookup,
search/filter/pagination, editable-detail updates, activation, department transfer,
owned-server paging, batch status updates and statistics. It includes DTO
validation, duplicate detection, strict sort allowlists, 100-row page/batch limits,
optimistic version checks and consistent 400/404/409 errors.

Read-only verification against the populated database:

```powershell
& .\scripts\Verify-Employee-Apis-ReadOnly.ps1
```

## Department APIs

The Department module supports create, ID lookup, search/filter/pagination,
name updates, safe status changes, employee and server paging, and an operational
summary. It enforces unique numbers and names, strict sort/page limits, optimistic
versions, and blocks deactivation while active employees, active servers, or
running scan jobs remain.

Read-only verification against the populated database:

```powershell
& .\scripts\Verify-Department-Apis-ReadOnly.ps1
```

## Product APIs

The Product module supports create, ID and barcode lookup, multi-filter paging,
editable-detail updates, versioned deletion, activation, signed inventory
adjustments, atomic batch status changes and low-stock paging. It validates
barcodes and prices, prevents negative inventory, enforces strict paging/sorting,
and uses optimistic versions for every mutation of an existing product.

Read-only verification against all 25,000 imported products:

```powershell
& .\scripts\Verify-Product-Apis-ReadOnly.ps1
```

## Server APIs

The Server module supports registration, ID lookup, multi-filter paging, editable
inventory and ownership updates, safe deletion, activation, validated lifecycle
transitions, owner paging, atomic batch transitions and grouped statistics. It
validates literal IP addresses and hardware allowlists, aligns active owners with
active departments, enforces optimistic versions, and protects scan history.

Read-only verification against all 10,000 fictional servers:

```powershell
& .\scripts\Verify-Server-Apis-ReadOnly.ps1
```

## Scan Job and Progress APIs

The final module creates asynchronous scans for up to 200 fictional servers,
uses a bounded executor plus `CompletableFuture` fan-out, persists batched progress,
and exposes polling, targets, results, errors and history. It supports race-safe
single/batch cancellation, retry lineage, deterministic portfolio outcomes,
transactional counters and aggregate statistics.

Run the final read-only populated-data and exact 50-operation audit:

```powershell
& .\scripts\Verify-All-50-Apis-ReadOnly.ps1
```

## Build

```powershell
mvn clean verify
```

The integration test starts MySQL 8.4 through Testcontainers and applies all
Flyway migrations to an empty database.

## Run locally

Supply the database password through the environment; it is not committed:

```powershell
$env:DB_PASSWORD = "your-local-password"
mvn spring-boot:run
```

Useful endpoints after startup:

- Health: `http://localhost:8080/actuator/health`
- OpenAPI: `http://localhost:8080/api-docs`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

## Repeatable local smoke test

After building the JAR, this script starts it against the populated `operations`
database, checks health, OpenAPI and Swagger, and always stops the process:

```powershell
& .\scripts\Smoke-Test-Local.ps1
```

The script uses `DB_PASSWORD` when supplied. Otherwise, it reads
`MYSQL_PASSWORD` from the ignored repository `.env` file without printing it.
See `VERIFICATION.md`, `STEP_10_VERIFICATION.md`, `STEP_11_VERIFICATION.md` and
`STEP_12_VERIFICATION.md`, `STEP_13_VERIFICATION.md`,
`STEP_14_VERIFICATION.md` and `STEP_15_VERIFICATION.md`.
