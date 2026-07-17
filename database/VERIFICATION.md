# Database verification report

## MySQL Employees source

Verified on 16 July 2026 against MySQL 8.4.

| Table | Verified rows |
|---|---:|
| employees | 300,024 |
| departments | 9 |
| dept_emp | 331,603 |
| dept_manager | 24 |
| titles | 443,308 |
| salaries | 2,844,047 |
| **Total** | **3,919,015** |

The upstream `test_employees_sha2.sql` suite reported matching expected and actual
counts and hashes for every table. Independent joins found zero orphan department
assignments and zero orphan salary records.

Source: <https://github.com/datacharmer/test_db>

Commit: `e324b56193ca506ab7cc1ab143a9153d8c4535d7`

License: CC BY-SA 3.0. The imported data is fabricated and does not represent real
employees.

## Open Food Facts product source

Verified on 16 July 2026 against a streamed subset of the official daily JSONL
export.

| Check | Result |
|---|---:|
| Imported products | 25,000 |
| Distinct barcodes | 25,000 |
| Invalid barcodes | 0 |
| Missing product names | 0 |
| Duplicate barcodes | 0 |
| Products with brands | 24,656 |
| Products with categories | 23,347 |

Snapshot SHA-256:
`2b52a72714212aa41147cc4e11c9f4b2defe84ddf951f435d3abc350e9b6697d`

Source: <https://static.openfoodfacts.org/data/openfoodfacts-products.jsonl.gz>

License: Open Database License (ODbL) 1.0. Open Food Facts attribution must be
retained when the product data is reused.

## Fictional server inventory

Verified on 16 July 2026 using deterministic seed `server-seed-v1`.

| Check | Result |
|---|---:|
| Servers | 10,000 |
| Distinct hostnames | 10,000 |
| Distinct private IP addresses | 10,000 |
| Invalid private IP addresses | 0 |
| Missing employee owners | 0 |
| Missing departments | 0 |
| Owner/department mismatches | 0 |

The inventory contains 2,500 servers in each environment and 2,000 in each
region. Lifecycle distribution is 8,000 online and 500 each provisioning,
maintenance, offline and retired. All records are fictional project-generated
data; they do not describe real infrastructure.

## Fictional scan-job history

Verified on 16 July 2026 using deterministic seed `scan-seed-v1`.

| Record type | Count |
|---|---:|
| Scan jobs | 500 |
| Server targets | 60,000 |
| Results | 56,400 |
| Errors | 2,800 |
| Progress events | 3,000 |
| **Total new records** | **122,700** |

Job distribution is 350 completed and 50 each failed, partial and cancelled.
Target distribution is 53,600 succeeded, 2,800 failed and 3,600 cancelled.
Verification found zero job-counter mismatches, missing jobs, missing servers,
missing results, invalid results, missing error records or requester/department
mismatches. This is deterministic fictional project data.

## Application-owned projections

Verified on 16 July 2026 using projection version `projection-seed-v1`.

| Projection | Source rows | Projected rows | Missing mappings |
|---|---:|---:|---:|
| Employees | 300,024 | 300,024 | 0 |
| Products | 25,000 | 25,000 | 0 |

Employee status is 240,124 active and 59,900 inactive. Product status is 23,750
active and 1,250 inactive. External employee numbers, generated portfolio email
addresses and product barcodes are unique. All optimistic-lock versions begin at
zero, product prices are non-negative, employee department mappings are valid and
the public source tables remain unchanged.

## Performance and quality baseline

Verified on 17 July 2026. Ten representative API query patterns were measured with
`EXPLAIN ANALYZE`; every query used an appropriate index. A covering scan-result
index reduced the measured high-risk query from approximately 107 ms to 1.04 ms.
All duplicate, status, counter, risk-boundary and audit-quality checks returned
zero. Detailed plans and qualifications are recorded in `PERFORMANCE.md`.

## Flyway migrations

Verified on 17 July 2026 with Flyway Community 12.11.0 and MySQL 8.4. Flyway
migrated an empty schema through versions 1–5, validated all migration checksums
and recorded five successful history rows. The clean schema and populated schema
have zero column drift and zero index drift. See `FLYWAY.md` for the migration
catalogue and architectural boundary between migrations and data imports.

## Backup and recovery

Verified on 17 July 2026. Logical backups of all three populated schemas were
checksummed, restored into isolated databases and compared with their sources.
Every verified table count matched; all backup SHA-256 checks passed; restored
source mappings and scan counters had zero mismatches; all six foreign keys were
present. See `BACKUP_AND_RECOVERY.md` for sizes, checksums and recovery scope.
