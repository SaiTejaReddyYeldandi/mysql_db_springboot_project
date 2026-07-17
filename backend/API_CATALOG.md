# Operations Platform API catalogue

This catalogue freezes the 50 business endpoints. Actuator, OpenAPI and Swagger
endpoints are infrastructure and are not counted. Employee endpoints 1-10,
Department endpoints 11-18, Product endpoints 19-28, Server endpoints 29-38 and
Scan Job endpoints 39-50 are implemented and verified.

All endpoints use the `/api/v1` prefix. List operations use zero-based pagination
and the shared `PageResponse` contract. Delete operations require optimistic-lock
version information and never silently remove referenced records.

## Employees: 10 (implemented)

| # | Method and path | Meaning |
|---:|---|---|
| 1 | `POST /employees` | Create an application employee |
| 2 | `GET /employees/{id}` | Get an employee by internal ID |
| 3 | `GET /employees` | Search, filter, sort and paginate employees |
| 4 | `PUT /employees/{id}` | Replace editable employee details |
| 5 | `PATCH /employees/{id}/status` | Activate or deactivate an employee |
| 6 | `PATCH /employees/{id}/department` | Transfer an employee to a department |
| 7 | `GET /employees/by-number/{employeeNumber}` | Resolve an external employee number |
| 8 | `GET /employees/{id}/servers` | Page through servers owned by an employee |
| 9 | `POST /employees/batch/status` | Apply one status change to selected employees |
| 10 | `GET /employees/statistics` | Return employee counts by status and department |

## Departments: 8 (implemented)

| # | Method and path | Meaning |
|---:|---|---|
| 1 | `POST /departments` | Create a department |
| 2 | `GET /departments/{id}` | Get a department by internal ID |
| 3 | `GET /departments` | Search, filter, sort and paginate departments |
| 4 | `PUT /departments/{id}` | Replace editable department details |
| 5 | `PATCH /departments/{id}/status` | Activate or deactivate a department |
| 6 | `GET /departments/{id}/employees` | Page through department employees |
| 7 | `GET /departments/{id}/servers` | Page through department servers |
| 8 | `GET /departments/{id}/summary` | Return employee, server and scan-job totals |

## Products: 10 (implemented)

| # | Method and path | Meaning |
|---:|---|---|
| 1 | `POST /products` | Create an application product |
| 2 | `GET /products/{id}` | Get a product by internal ID |
| 3 | `GET /products` | Search, filter, sort and paginate products |
| 4 | `PUT /products/{id}` | Replace editable product details |
| 5 | `DELETE /products/{id}` | Delete an unreferenced product |
| 6 | `PATCH /products/{id}/status` | Activate or deactivate a product |
| 7 | `PATCH /products/{id}/inventory` | Adjust inventory with version checking |
| 8 | `POST /products/batch/status` | Apply one status change to selected products |
| 9 | `GET /products/by-barcode/{barcode}` | Resolve an external barcode |
| 10 | `GET /products/low-stock` | Page through products below a stock threshold |

## Servers: 10 (implemented)

| # | Method and path | Meaning |
|---:|---|---|
| 1 | `POST /servers` | Register a fictional/demo server |
| 2 | `GET /servers/{id}` | Get a server by internal ID |
| 3 | `GET /servers` | Search, filter, sort and paginate servers |
| 4 | `PUT /servers/{id}` | Replace editable server details |
| 5 | `DELETE /servers/{id}` | Delete a server with no scan history |
| 6 | `PATCH /servers/{id}/activation` | Activate or deactivate a server |
| 7 | `PATCH /servers/{id}/lifecycle` | Change lifecycle state with validation |
| 8 | `GET /servers/by-owner/{employeeNumber}` | Page through servers for one owner |
| 9 | `POST /servers/batch/lifecycle` | Apply a lifecycle transition to selected servers |
| 10 | `GET /servers/statistics` | Return counts by region, environment and lifecycle |

## Scan jobs and progress: 12 (implemented)

| # | Method and path | Meaning |
|---:|---|---|
| 1 | `POST /scan-jobs` | Create and asynchronously start a scan job |
| 2 | `GET /scan-jobs/{id}` | Get scan-job metadata and counters |
| 3 | `GET /scan-jobs` | Filter, sort and paginate scan jobs |
| 4 | `GET /scan-jobs/{id}/progress` | Get the latest polling-friendly progress snapshot |
| 5 | `POST /scan-jobs/{id}/cancel` | Request cancellation of a running job |
| 6 | `POST /scan-jobs/{id}/retry` | Create a retry for failed or incomplete targets |
| 7 | `GET /scan-jobs/{id}/targets` | Page through target servers and target states |
| 8 | `GET /scan-jobs/{id}/results` | Page through completed scan results |
| 9 | `GET /scan-jobs/{id}/errors` | Page through failed-target errors |
| 10 | `GET /scan-jobs/{id}/progress-events` | Read the ordered progress-event history |
| 11 | `POST /scan-jobs/batch/cancel` | Request cancellation for selected running jobs |
| 12 | `GET /scan-jobs/statistics` | Return counts, durations and success/failure totals |

## Count verification

```text
Employees                10
Departments               8
Products                  10
Servers                   10
Scan jobs and progress    12
Total                     50
```

Current implementation status: Employees 10, Departments 8, Products 10, Servers 10,
Scan Jobs 12. The honest implemented business endpoint count is **50 of 50**.
