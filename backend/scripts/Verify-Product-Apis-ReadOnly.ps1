param(
    [int]$Port = 8080,
    [int]$StartupTimeoutSeconds = 60
)

$ErrorActionPreference = "Stop"

$backendDirectory = Split-Path -Parent $PSScriptRoot
$repositoryDirectory = Split-Path -Parent $backendDirectory
$jarPath = Join-Path $backendDirectory "target\operations-platform-0.0.1-SNAPSHOT.jar"
$standardOutputLog = Join-Path $backendDirectory "target\product-api-smoke.out.log"
$standardErrorLog = Join-Path $backendDirectory "target\product-api-smoke.err.log"

if (-not (Test-Path -LiteralPath $jarPath)) {
    throw "Executable JAR not found. Run 'mvn clean verify' first."
}

if (-not $env:DB_PASSWORD) {
    $envFile = Join-Path $repositoryDirectory ".env"
    if (Test-Path -LiteralPath $envFile) {
        $entry = Get-Content -LiteralPath $envFile |
            Where-Object { $_ -match '^MYSQL_PASSWORD=' } |
            Select-Object -First 1
        if ($entry) {
            $env:DB_PASSWORD = $entry.Substring("MYSQL_PASSWORD=".Length)
        }
    }
}

if (-not $env:DB_PASSWORD) {
    throw "DB_PASSWORD is not set and MYSQL_PASSWORD was not found in .env."
}

if (Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue) {
    throw "Port $Port is already in use."
}

$env:SERVER_PORT = $Port.ToString()
$process = $null

try {
    $process = Start-Process `
        -FilePath "java" `
        -ArgumentList @("-jar", $jarPath) `
        -WorkingDirectory $backendDirectory `
        -WindowStyle Hidden `
        -RedirectStandardOutput $standardOutputLog `
        -RedirectStandardError $standardErrorLog `
        -PassThru

    $baseUrl = "http://localhost:$Port"
    $health = $null
    for ($attempt = 1; $attempt -le $StartupTimeoutSeconds; $attempt++) {
        if ($process.HasExited) {
            throw "Spring Boot exited before becoming healthy. Review the Product API smoke logs."
        }
        try {
            $health = Invoke-RestMethod -Uri "$baseUrl/actuator/health" -TimeoutSec 2
            if ($health.status -eq "UP") {
                break
            }
        }
        catch {
            Start-Sleep -Seconds 1
        }
    }

    if (-not $health -or $health.status -ne "UP") {
        throw "Spring Boot did not become healthy within $StartupTimeoutSeconds seconds."
    }

    $products = Invoke-RestMethod `
        -Uri "$baseUrl/api/v1/products?page=0&size=100&sort=id&direction=asc" `
        -TimeoutSec 20
    $sample = $products.content |
        Where-Object { $_.externalBarcode -match '^[0-9]{8,14}$' } |
        Select-Object -First 1
    if (-not $sample) {
        throw "No API-compatible imported barcode was found on the first product page."
    }

    $byId = Invoke-RestMethod -Uri "$baseUrl/api/v1/products/$($sample.id)" -TimeoutSec 10
    $byBarcode = Invoke-RestMethod `
        -Uri "$baseUrl/api/v1/products/by-barcode/$($sample.externalBarcode)" `
        -TimeoutSec 10
    $lowStock = Invoke-RestMethod `
        -Uri "$baseUrl/api/v1/products/low-stock?threshold=10&status=ACTIVE&page=0&size=3" `
        -TimeoutSec 20
    $openApi = Invoke-RestMethod -Uri "$baseUrl/api-docs" -TimeoutSec 15

    $httpMethods = @('get', 'post', 'put', 'patch', 'delete', 'head', 'options', 'trace')
    $employeeOperations = 0
    $departmentOperations = 0
    $productOperations = 0
    foreach ($path in $openApi.paths.PSObject.Properties) {
        $operationCount = @($path.Value.PSObject.Properties |
            Where-Object { $httpMethods -contains $_.Name }).Count
        if ($path.Name -like '/api/v1/employees*') {
            $employeeOperations += $operationCount
        }
        if ($path.Name -like '/api/v1/departments*') {
            $departmentOperations += $operationCount
        }
        if ($path.Name -like '/api/v1/products*') {
            $productOperations += $operationCount
        }
    }

    if ($employeeOperations -ne 10 -or $departmentOperations -ne 8 -or $productOperations -ne 10) {
        throw "Unexpected OpenAPI operation counts: Employees=$employeeOperations, Departments=$departmentOperations, Products=$productOperations."
    }
    if ($products.totalElements -lt 25000) {
        throw "Expected at least the 25000 imported products but API reported $($products.totalElements)."
    }
    if ($byId.id -ne $byBarcode.id -or $byId.id -ne $sample.id) {
        throw "Product ID and barcode lookups do not reconcile."
    }

    [pscustomobject]@{
        Health                     = $health.status
        DocumentedEmployeeApis     = $employeeOperations
        DocumentedDepartmentApis   = $departmentOperations
        DocumentedProductApis      = $productOperations
        ImplementedBusinessApis    = $employeeOperations + $departmentOperations + $productOperations
        ProductTotal               = $products.totalElements
        SampleProductId            = $sample.id
        SampleBarcode              = $sample.externalBarcode
        ActiveLowStockProducts     = $lowStock.totalElements
        PopulatedDatabaseMutations = 0
    } | Format-List
}
finally {
    if ($process -and -not $process.HasExited) {
        Stop-Process -Id $process.Id
        Wait-Process -Id $process.Id -ErrorAction SilentlyContinue
    }
}
