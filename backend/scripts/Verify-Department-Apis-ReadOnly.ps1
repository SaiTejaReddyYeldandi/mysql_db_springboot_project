param(
    [int]$Port = 8080,
    [int]$StartupTimeoutSeconds = 60
)

$ErrorActionPreference = "Stop"

$backendDirectory = Split-Path -Parent $PSScriptRoot
$repositoryDirectory = Split-Path -Parent $backendDirectory
$jarPath = Join-Path $backendDirectory "target\operations-platform-0.0.1-SNAPSHOT.jar"
$standardOutputLog = Join-Path $backendDirectory "target\department-api-smoke.out.log"
$standardErrorLog = Join-Path $backendDirectory "target\department-api-smoke.err.log"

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
            throw "Spring Boot exited before becoming healthy. Review the Department API smoke logs."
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

    $departments = Invoke-RestMethod `
        -Uri "$baseUrl/api/v1/departments?page=0&size=20&sort=departmentNumber&direction=asc" `
        -TimeoutSec 15
    $development = $departments.content |
        Where-Object { $_.departmentNumber -eq "d005" } |
        Select-Object -First 1
    if (-not $development) {
        throw "Seeded Development department d005 was not returned."
    }

    $department = Invoke-RestMethod `
        -Uri "$baseUrl/api/v1/departments/$($development.id)" `
        -TimeoutSec 10
    $employees = Invoke-RestMethod `
        -Uri "$baseUrl/api/v1/departments/$($development.id)/employees?page=0&size=3&sort=id" `
        -TimeoutSec 15
    $servers = Invoke-RestMethod `
        -Uri "$baseUrl/api/v1/departments/$($development.id)/servers?page=0&size=3&sort=id" `
        -TimeoutSec 15
    $summary = Invoke-RestMethod `
        -Uri "$baseUrl/api/v1/departments/$($development.id)/summary" `
        -TimeoutSec 15
    $openApi = Invoke-RestMethod -Uri "$baseUrl/api-docs" -TimeoutSec 15

    $httpMethods = @('get', 'post', 'put', 'patch', 'delete', 'head', 'options', 'trace')
    $employeeOperations = 0
    $departmentOperations = 0
    foreach ($path in $openApi.paths.PSObject.Properties) {
        $operationCount = @($path.Value.PSObject.Properties |
            Where-Object { $httpMethods -contains $_.Name }).Count
        if ($path.Name -like '/api/v1/employees*') {
            $employeeOperations += $operationCount
        }
        if ($path.Name -like '/api/v1/departments*') {
            $departmentOperations += $operationCount
        }
    }

    if ($departmentOperations -ne 8) {
        throw "Expected 8 documented Department operations but found $departmentOperations."
    }
    if ($employeeOperations -ne 10) {
        throw "Expected 10 documented Employee operations but found $employeeOperations."
    }
    if ($departments.totalElements -lt 9) {
        throw "Expected at least the 9 seeded departments but API reported $($departments.totalElements)."
    }
    if ($summary.totalEmployees -ne $employees.totalElements) {
        throw "Department employee relationship and summary totals do not reconcile."
    }
    if ($summary.totalServers -ne $servers.totalElements) {
        throw "Department server relationship and summary totals do not reconcile."
    }

    [pscustomobject]@{
        Health                     = $health.status
        DocumentedEmployeeApis     = $employeeOperations
        DocumentedDepartmentApis   = $departmentOperations
        ImplementedBusinessApis    = $employeeOperations + $departmentOperations
        DepartmentTotal            = $departments.totalElements
        VerifiedDepartment         = "$($department.departmentNumber) / $($department.departmentName)"
        DevelopmentEmployees       = $summary.totalEmployees
        DevelopmentActiveEmployees = $summary.activeEmployees
        DevelopmentServers         = $summary.totalServers
        DevelopmentActiveServers   = $summary.activeServers
        DevelopmentScanJobs        = $summary.totalScanJobs
        DevelopmentRunningScanJobs = $summary.runningScanJobs
        PopulatedDatabaseMutations = 0
    } | Format-List
}
finally {
    if ($process -and -not $process.HasExited) {
        Stop-Process -Id $process.Id
        Wait-Process -Id $process.Id -ErrorAction SilentlyContinue
    }
}
