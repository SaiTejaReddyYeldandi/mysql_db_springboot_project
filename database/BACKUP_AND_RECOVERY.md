# Backup and recovery verification

Verified on 17 July 2026 with MySQL 8.4 logical dumps.

| Backup | Approximate size | SHA-256 |
|---|---:|---|
| employees.sql | 161 MB | `3361be830194049957387bf79fb662e0e42cc91f77e43b45f6a89735bd26f9e6` |
| source_product.sql | 5.4 MB | `cd00165d987794ef0ccab015e891f3563fedf10f35587f15cb24c64de21fac6c` |
| operations.sql | 92 MB | `cc9190fa591c8df40c84eda80d71091d906d764097fafdafdcda3f57d10991ed` |

The dumps were restored into `restore_employees`, `restore_source_product`, and
`restore_operations`. All source/restored counts matched for 16 verified table
groups. SHA-256 verification passed for every dump. Restored employee, product and
server source mappings had zero orphans; scan counters had zero mismatches; all six
foreign keys were restored.

Backups are stored locally under `database/reports/backup-step8` and excluded from
Git because they are generated artifacts containing hundreds of megabytes.

