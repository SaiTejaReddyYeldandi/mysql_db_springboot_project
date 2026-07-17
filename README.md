# Operations Platform

Operations Platform is a backend-only portfolio application built with Java, Spring Boot and MySQL. It models a fictional company that manages employees, departments, products, servers and asynchronous server-scan jobs. The project contains exactly 50 meaningful business APIs, a reproducible large-data foundation, database migrations, automated tests, Swagger documentation and scripts for repeatable verification.

The purpose is not simply to display 50 controller methods. The application demonstrates how a realistic backend separates HTTP contracts, business rules, persistence and background processing. It supports CRUD operations, search, filtering, sorting, pagination, status changes, relationships, batch commands, optimistic locking, asynchronous execution, progress polling, cancellation and retry.

This README is the primary orientation document for people and AI assistants. Detailed evidence and step-specific notes remain in the linked documents.

## Current verified status

The requested backend scope is complete and was freshly audited on 18 July 2026.

| Area | Verified result |
|---|---:|
| Business APIs | 50 |
| Production Java source files compiled | 117 |
| Test source files compiled | 12 |
| Automated tests | 28 passed, 0 failed |
| JPA entities and repositories | 9 each |
| Flyway migrations | 6 |
| Populated scan jobs | 500 |
| Populated scan targets | 60,000 |
| Live application health | `UP` |
| Populated-data mutations during final audit | 0 |

The final audit ran `mvn -o clean verify`, started isolated MySQL 8.4 containers through Testcontainers, applied all migrations, exercised service and HTTP workflows, built the executable JAR and queried the populated local database read-only. The live OpenAPI document independently confirmed the required 10 + 8 + 10 + 10 + 12 endpoint distribution.

## Technology stack

- Java source and bytecode target: Java 17
- Application framework: Spring Boot 4.1.0 and Spring MVC
- Persistence: Spring Data JPA, Hibernate and MySQL Connector/J
- Database: MySQL 8.4 with HikariCP connection pooling
- Schema management: Flyway Community migrations
- API contracts: Jakarta Validation, OpenAPI 3.1 and Swagger UI
- Background work: Spring `@Async`, `CompletableFuture` and a bounded thread-pool executor
- Testing: JUnit, Spring Boot Test and Testcontainers
- Local infrastructure: Docker Compose
- Build and packaging: Maven and an executable Spring Boot JAR

## Architecture

The backend uses feature-oriented packages under `com.saiteja.operations`. Each feature owns its controller, service, DTOs, entity, repository, mapping and filtering logic. This keeps employee, department, product, server and scan-job concerns loosely coupled while allowing relationships to be enforced through service rules and foreign keys.

Requests follow a straightforward path:

```text
HTTP request
  -> controller and request validation
  -> transactional service and business rules
  -> Spring Data repository / JPA entity
  -> MySQL
  -> response DTO or structured API error
```

Shared pagination contracts, exceptions, centralized error handling and correlation IDs live in `common`. Runtime configuration for OpenAPI and asynchronous execution lives in `config`. Hibernate uses `ddl-auto: validate`; it validates mappings but does not silently redesign the database. Flyway owns application schema evolution.

Mutating operations validate business invariants and use optimistic versions where concurrent edits matter. Invalid input returns consistent `400` responses, missing resources return `404`, and duplicate, stale or relationship-conflicting requests return `409`. List operations use zero-based pagination, a maximum page size of 100 and explicit sort-field allowlists.

## The 50 business APIs

All business paths use the `/api/v1` prefix. Actuator, OpenAPI and Swagger routes are infrastructure endpoints and are not counted.

| Module | APIs | Capabilities |
|---|---:|---|
| Employees | 10 | Create, lookup, search, update, status, transfer, owned servers, batch status and statistics |
| Departments | 8 | Create, lookup, search, update, safe status changes, employee/server relationships and summary |
| Products | 10 | Create, lookup, search, update, delete, status, inventory, batch status and low stock |
| Servers | 10 | Register, search, update, delete, activation, lifecycle, owner lookup, batch lifecycle and statistics |
| Scan jobs | 12 | Create, search, progress, cancel, retry, targets, results, errors, events, batch cancel and statistics |
| **Total** | **50** | |

The exact method, path and meaning of every operation is frozen in [`backend/API_CATALOG.md`](backend/API_CATALOG.md). Swagger provides interactive request and response documentation after the application starts.

## Asynchronous scan processing

A scan request selects up to 200 unique, active fictional servers assigned to the requester's active department. The service creates the job, targets and initial progress event in one transaction. Execution begins only after that transaction commits.

`ScanExecutionCoordinator` starts work through the named bounded executor. Target work is fanned out with `CompletableFuture`; each target is claimed and completed in a short independent transaction. Shared job counters are updated while holding a pessimistic database lock, preventing concurrent workers from corrupting totals. Progress events are persisted every ten completed targets so a client can poll without waiting for the whole job.

The simulated findings are deterministic and contact no real infrastructure. They intentionally produce successful and retryable failure outcomes for demonstration. Running jobs can be cancelled individually or atomically in batches. Failed or cancelled targets can be retried through a new job that records its parent-job lineage.

## Data foundation

The project was developed against data substantially larger than a toy seed file. Raw downloads, generated reports and database dumps are excluded from Git because they are large and reproducible.

| Dataset | Verified records | Origin |
|---|---:|---|
| MySQL Employees tables | 3,919,015 | Public fabricated test dataset, CC BY-SA 3.0 |
| Application employee projection | 300,024 | Derived locally from the employee source |
| Application products | 25,000 | Streamed Open Food Facts snapshot, ODbL 1.0 |
| Servers | 10,000 | Deterministic fictional project data |
| Scan jobs and related records | 122,700 | Deterministic fictional project data |

The public Employees dataset contains fabricated test identities, not real staff. Open Food Facts attribution and licensing must be retained. Every server, private IP address, scan result and scan error is fictional. Nothing in this repository describes an employer's real systems or confidential data.

The import process preserves external source schemas and builds application-owned projections in `operations`. Integrity checks found no duplicate source keys, invalid relationships or counter mismatches. Representative queries were measured with `EXPLAIN ANALYZE`; a covering scan-result index reduced one local high-risk query from approximately 107 ms to 1.04 ms. These are machine-specific development observations, not production service-level guarantees.

See [`database/README.md`](database/README.md), [`database/VERIFICATION.md`](database/VERIFICATION.md) and [`database/PERFORMANCE.md`](database/PERFORMANCE.md) for sources, commands, licenses and measured evidence.

## Repository layout

```text
backend/
  src/main/java/com/saiteja/operations/   feature and shared Java code
  src/main/resources/                     application configuration and Flyway SQL
  src/test/                               unit and MySQL integration tests
  scripts/                                smoke and read-only API verification
database/
  bootstrap/                              initial MySQL schemas
  product/, projection/, server/, scan/   import and deterministic seed SQL
  performance/                            measured query analysis
  scripts/                                PowerShell/Python data workflows
compose.yaml                              local MySQL and optional Flyway services
.env.example                              safe environment-variable template
PROJECT_CHECKPOINT.md                     detailed implementation checkpoint
```

## Prerequisites

For the normal Windows development path, install Java 17 or newer, Maven 3.6.3 or newer, Docker Desktop and PowerShell. IntelliJ IDEA and MySQL Workbench are optional but useful. Docker must be running for MySQL and Testcontainers-based integration tests.

## Local setup and startup

From the repository root, create a private environment file and choose local-only passwords:

```powershell
Copy-Item .env.example .env
docker compose up -d mysql
docker compose ps
```

Do not commit `.env`; it is ignored. The MySQL container creates the `operations`, `source_hr` and `source_product` schemas and stores data in the named `mysql-data` volume.

Set Spring Boot's password to the same value used for `MYSQL_PASSWORD`, then start the application:

```powershell
$env:DB_PASSWORD = "the-same-local-password-from-.env"
Set-Location backend
mvn spring-boot:run
```

For IntelliJ, open the project, select `OperationsPlatformApplication`, and add `DB_USERNAME`, `DB_PASSWORD` and `DB_URL` to the local run configuration. IDE metadata and its environment values are excluded from Git.

After startup, open:

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/api-docs>
- Health: <http://localhost:8080/actuator/health>
- Metrics catalogue: <http://localhost:8080/actuator/metrics>

An empty local database can be migrated and used immediately, but it will not contain the large demonstration snapshot. To reproduce the complete dataset, follow the ordered stages in [`database/README.md`](database/README.md): download and verify Employees, stream and import Open Food Facts, generate servers and scan history, build application projections, analyze indexes, align Flyway, and verify backup restoration.

## Build and verification

Run the full clean suite from `backend`:

```powershell
mvn clean verify
```

This compiles against Java 17, starts disposable MySQL 8.4 Testcontainers, runs six migrations against clean schemas, checks controller counts and exercises service and HTTP workflows. It does not depend on or mutate the populated development schema.

After the JAR exists, the local scripts provide additional evidence:

```powershell
& .\scripts\Smoke-Test-Local.ps1
& .\scripts\Verify-All-50-Apis-ReadOnly.ps1
```

The smoke test checks application health, OpenAPI and Swagger. The complete read-only audit checks all five API groups, reconciles representative scan relationships and records database counts before and after. Its expected final value is `PopulatedDatabaseMutations: 0`. Module-specific employee, department, product and server scripts are available in the same directory.

## Security and scope boundary

Secrets are supplied through environment variables; real local values, source downloads, dumps, logs, build output and IntelliJ metadata are ignored. The API validates request bodies, restricts pagination and sorting, hides unexpected exception details and uses correlation IDs for diagnostics.

This is still a local portfolio backend, not an internet-ready production service. It does not currently implement authentication, authorization, production TLS, rate limiting, or production restrictions for Swagger and Actuator. MySQL and the application should not be exposed publicly using the development configuration. Those controls are explicit future work, not implied features.

This repository is a new personal project. It demonstrates current hands-on implementation, integration, debugging and testing. It must not be represented as source code created for Optum or any other employer, or as proof of independently leading a production architecture. Accurate descriptions use words such as implemented, integrated, tested and documented.

## Documentation and AI handoff

Start with this README, then use [`backend/API_CATALOG.md`](backend/API_CATALOG.md) for the endpoint contract, [`backend/README.md`](backend/README.md) for backend details, [`backend/VERIFICATION.md`](backend/VERIFICATION.md) for foundation evidence, and [`PROJECT_CHECKPOINT.md`](PROJECT_CHECKPOINT.md) for the chronological implementation state. Step 10 through Step 15 verification files record module-level results.

For an AI assistant: treat the catalog and tests as the behavioral source of truth. Preserve the exact total of 50 business operations unless the project owner explicitly changes the scope. Do not count Actuator, OpenAPI or Swagger endpoints. Do not replace public imports with invented claims, expose ignored data, weaken validation, bypass optimistic versions, or describe fictional scans as real infrastructure work. Before changing code, run the relevant tests; after cross-cutting changes, run `mvn clean verify` and the read-only live audit.

## Next steps

The backend feature target is complete. Remaining optional work includes measured load testing, production security, CI/CD, containerizing the application itself, frontend integration and interview practice. Git publication should use one intentional first commit after reviewing the candidate files, followed by a feature branch or draft pull request appropriate to the chosen repository.
