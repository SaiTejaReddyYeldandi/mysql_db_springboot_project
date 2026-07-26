param(
    [int]$Port = 8080,
    [int]$StartupTimeoutSeconds = 60
)

$ErrorActionPreference = "Stop"

$backendDirectory = Split-Path -Parent $PSScriptRoot
$repositoryDirectory = Split-Path -Parent $backendDirectory
$jarPath = Join-Path $backendDirectory "target\operations-platform-0.0.1-SNAPSHOT.jar"
$standardOutputLog = Join-Path $backendDirectory "target\employee-api-smoke.out.log"
$standardErrorLog = Join-Path $backendDirectory "target\employee-api-smoke.err.log"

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
            throw "Spring Boot exited before becoming healthy. Review the employee API smoke logs."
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

    $employees = Invoke-RestMethod `
        -Uri "$baseUrl/api/v1/employees?page=0&size=3&sort=id&direction=asc" `
        -TimeoutSec 15
    $statistics = Invoke-RestMethod -Uri "$baseUrl/api/v1/employees/statistics" -TimeoutSec 15
    $knownEmployee = Invoke-RestMethod `
        -Uri "$baseUrl/api/v1/employees/by-number/10001" `
        -TimeoutSec 10
    $openApi = Invoke-RestMethod -Uri "$baseUrl/api-docs" -TimeoutSec 15

    $httpMethods = @('get', 'post', 'put', 'patch', 'delete', 'head', 'options', 'trace')
    $employeeOperations = 0
    foreach ($path in $openApi.paths.PSObject.Properties) {
        if ($path.Name -like '/api/v1/employees*') {
            $employeeOperations += @($path.Value.PSObject.Properties |
                Where-Object { $httpMethods -contains $_.Name }).Count
        }
    }

    if ($employeeOperations -ne 10) {
        throw "Expected 10 documented Employee operations but found $employeeOperations."
    }
    if ($employees.totalElements -lt 300024) {
        throw "Expected at least the 300024 imported employees but API reported $($employees.totalElements)."
    }
    if ($statistics.totalEmployees -ne $employees.totalElements) {
        throw "Employee statistics do not reconcile with the employee list."
    }

    [pscustomobject]@{
        Health                     = $health.status
        DocumentedEmployeeApis     = $employeeOperations
        EmployeeListTotal          = $employees.totalElements
        EmployeePageSize           = $employees.content.Count
        StatisticsTotal            = $statistics.totalEmployees
        ActiveEmployees            = $statistics.activeEmployees
        InactiveEmployees          = $statistics.inactiveEmployees
        DepartmentStatistics       = $statistics.departments.Count
        KnownEmployeeNumber        = $knownEmployee.externalEmployeeNumber
        KnownEmployeeDepartment    = $knownEmployee.departmentNumber
        PopulatedDatabaseMutations = 0
    } | Format-List
}
finally {
    if ($process -and -not $process.HasExited) {
        Stop-Process -Id $process.Id
        Wait-Process -Id $process.Id -ErrorAction SilentlyContinue
    }
}
