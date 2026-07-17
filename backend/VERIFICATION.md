# Spring Boot foundation verification

Step 9 was implemented and verified on 17 July 2026.

## Automated build

```text
mvn clean verify
BUILD SUCCESS
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
```

The Maven build compiled the project with Java release 17 and produced
`target/operations-platform-0.0.1-SNAPSHOT.jar`. The integration test started a
disposable MySQL 8.4 container, migrated an empty database through Flyway versions
1-5 and confirmed that all nine application tables were present. A focused unit
test verified the shared pagination response contract.

## Populated-database smoke test

The packaged JAR was started against the populated local `operations` database
and then stopped automatically by `scripts/Smoke-Test-Local.ps1`.

| Check | Verified result |
|---|---|
| Actuator health | `UP` |
| OpenAPI specification | `3.1.0` |
| API title/version | `Operations Platform API` / `v1` |
| Swagger UI | HTTP `200` |
| Application startup | Completed in 6.65 seconds |

Because the populated schema existed before Flyway runtime management, Flyway
validated all five migration files and safely created one baseline history entry:

| Installed rank | Version | Description | Type | Success |
|---:|---:|---|---|---:|
| 1 | 5 | Existing verified schema | BASELINE | 1 |

The baseline prevents versions 1-5 from being replayed against existing data.
The next migration, version 6, will run normally on both populated and clean
environments.

## Data integrity after startup

| Application table | Rows after startup |
|---|---:|
| application_employees | 300,024 |
| application_products | 25,000 |
| servers | 10,000 |
| scan_jobs | 500 |

These counts match the verified pre-application snapshot. The startup log contains
no application errors or exceptions.

## Step 10 persistence layer

Step 10 added Flyway V6, nine departments, five relationship constraints, nine
JPA entities and nine Spring Data repositories. Three tests now pass. Both clean
Testcontainers migration and populated-database migration reached version 6 with
strict Hibernate validation enabled. Existing employee, product, server and
scan-job counts remained unchanged. See `STEP_10_VERIFICATION.md` for evidence.

## Scope boundary

Steps 9 and 10 supply infrastructure and persistence mappings. Step 11 adds and
verifies exactly 10 Employee business endpoints. Step 12 adds and verifies exactly
8 Department business endpoints. Step 13 adds and verifies exactly 10 Product
business endpoints. Step 14 adds exactly 10 Server endpoints. Step 15 adds the
final 12 Scan Job and Progress endpoints. All 50 planned business APIs are now
implemented and verified. See `STEP_11_VERIFICATION.md` through
`STEP_15_VERIFICATION.md`.
