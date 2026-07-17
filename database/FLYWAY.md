# Flyway migration verification

Verified on 17 July 2026 with Flyway Community 12.11.0 and MySQL 8.4.

| Version | Description | Result |
|---|---|---|
| 1 | Create core application tables | Success |
| 2 | Create server inventory | Success |
| 3 | Create scan-job tables | Success |
| 4 | Add measured performance indexes | Success |
| 5 | Add optimistic locking | Success |

Flyway created `flyway_schema_history`, migrated an empty database to version 5,
validated all five checksums and reported every migration successful. A separate
structural comparison found nine expected application tables, nine required
indexes, six foreign keys, zero column drift and zero index drift between the
fresh migration-built schema and the populated `operations` schema.

Public data imports and high-volume deterministic seed processes intentionally
remain outside Flyway. Flyway owns schema evolution; import scripts own external
and generated data lifecycle.

