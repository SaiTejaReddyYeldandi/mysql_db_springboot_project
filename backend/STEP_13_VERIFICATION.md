# Step 13 Product API verification

Step 13 was implemented and automatically verified on 17 July 2026.

## Implemented business endpoints

| # | Method and path |
|---:|---|
| 1 | `POST /api/v1/products` |
| 2 | `GET /api/v1/products/{id}` |
| 3 | `GET /api/v1/products` |
| 4 | `PUT /api/v1/products/{id}` |
| 5 | `DELETE /api/v1/products/{id}?version={version}` |
| 6 | `PATCH /api/v1/products/{id}/status` |
| 7 | `PATCH /api/v1/products/{id}/inventory` |
| 8 | `POST /api/v1/products/batch/status` |
| 9 | `GET /api/v1/products/by-barcode/{barcode}` |
| 10 | `GET /api/v1/products/low-stock` |

The honest implemented business endpoint count is 28 of 50: 10 Employee, 8
Department and 10 Product operations. Infrastructure endpoints are excluded.

## Application behavior

- Validated 8-to-14 digit barcodes, names, prices, inventory and nutrition grades.
- Unique barcode enforcement and normalized optional catalogue fields.
- Search across barcode/name/brand plus brand, category, status, price and stock
  filters.
- Zero-based pagination, 100-row maximum pages and strict sort allowlists.
- Optimistic version checks for update, delete, status, inventory and batch writes.
- Signed inventory adjustments with zero, negative-result and overflow protection.
- Atomic batch status changes for up to 100 unique products.
- Active low-stock paging using a caller-supplied inventory threshold.
- Consistent 400 validation, 404 missing-resource and 409 conflict responses.

## Automated verification

```text
mvn -o clean verify
Main source files compiled: 83
Test source files compiled: 8
Tests run: 18
Failures: 0
Errors: 0
BUILD SUCCESS
```

The five new tests include three focused service-rule tests and two live HTTP
tests against MySQL 8.4 Testcontainers. The complete workflow asserts exactly ten
Product mappings and exercises every endpoint with a temporary product. It also
verifies malformed requests, duplicate barcodes, inventory underflow and stale
versions. Temporary test data is isolated from the imported local dataset.

## Populated-database read-only verification

`scripts/Verify-Product-Apis-ReadOnly.ps1` started the packaged JAR, queried all
25,000 imported products through read-only requests and stopped it automatically.

| Check | Result |
|---|---:|
| Health | UP |
| Documented Employee APIs | 10 |
| Documented Department APIs | 8 |
| Documented Product APIs | 10 |
| Implemented business APIs | 28 |
| Products | 25,000 |
| Sample ID/barcode lookup | 1 / 0000101209159 |
| Active products at or below 10 stock | 258 |
| Populated-database mutations | 0 |

ID and barcode lookup returned the same imported product. Application startup and
API requests contained no application errors.

## Manual verification boundary

Automatic Step 13 verification is complete. The user should run the application
in IntelliJ, inspect the Department and Product Swagger sections, execute the
read-only examples, and use one temporary barcode for the Product mutation flow.
