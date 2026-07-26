param(
    [int]$Port = 8080,
    [int]$StartupTimeoutSeconds = 60
)

$ErrorActionPreference = "Stop"

$backendDirectory = Split-Path -Parent $PSScriptRoot
$repositoryDirectory = Split-Path -Parent $backendDirectory
$jarPath = Join-Path $backendDirectory "target\operations-platform-0.0.1-SNAPSHOT.jar"
$standardOutputLog = Join-Path $backendDirectory "target\all-50-api-smoke.out.log"
$standardErrorLog = Join-Path $backendDirectory "target\all-50-api-smoke.err.log"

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
            throw "Spring Boot exited before becoming healthy. Review the final API smoke logs."
        }
        try {
            $health = Invoke-RestMethod -Uri "$baseUrl/actuator/health" -TimeoutSec 2
            if ($health.status -eq "UP") { break }
        }
        catch {
            Start-Sleep -Seconds 1
        }
    }
    if (-not $health -or $health.status -ne "UP") {
        throw "Spring Boot did not become healthy within $StartupTimeoutSeconds seconds."
    }

    $jobs = Invoke-RestMethod `
        -Uri "$baseUrl/api/v1/scan-jobs?page=0&size=5&sort=id&direction=asc" `
        -TimeoutSec 20
    $sample = $jobs.content | Select-Object -First 1
    if (-not $sample) { throw "No populated scan job was returned." }

    $job = Invoke-RestMethod -Uri "$baseUrl/api/v1/scan-jobs/$($sample.id)" -TimeoutSec 10
    $progress = Invoke-RestMethod `
        -Uri "$baseUrl/api/v1/scan-jobs/$($sample.id)/progress" -TimeoutSec 10
    $targets = Invoke-RestMethod `
        -Uri "$baseUrl/api/v1/scan-jobs/$($sample.id)/targets?page=0&size=3" -TimeoutSec 20
    $results = Invoke-RestMethod `
        -Uri "$baseUrl/api/v1/scan-jobs/$($sample.id)/results?page=0&size=3" -TimeoutSec 20
    $errors = Invoke-RestMethod `
        -Uri "$baseUrl/api/v1/scan-jobs/$($sample.id)/errors?page=0&size=3" -TimeoutSec 20
    $events = Invoke-RestMethod `
        -Uri "$baseUrl/api/v1/scan-jobs/$($sample.id)/progress-events?page=0&size=20" `
        -TimeoutSec 20
    $statistics = Invoke-RestMethod -Uri "$baseUrl/api/v1/scan-jobs/statistics" -TimeoutSec 20
    $openApi = Invoke-RestMethod -Uri "$baseUrl/api-docs" -TimeoutSec 20

    $httpMethods = @('get', 'post', 'put', 'patch', 'delete', 'head', 'options', 'trace')
    $operationCounts = [ordered]@{
        Employees = 0
        Departments = 0
        Products = 0
        Servers = 0
        ScanJobs = 0
    }
    foreach ($path in $openApi.paths.PSObject.Properties) {
        $operationCount = @($path.Value.PSObject.Properties |
            Where-Object { $httpMethods -contains $_.Name }).Count
        if ($path.Name -like '/api/v1/employees*') { $operationCounts.Employees += $operationCount }
        if ($path.Name -like '/api/v1/departments*') { $operationCounts.Departments += $operationCount }
        if ($path.Name -like '/api/v1/products*') { $operationCounts.Products += $operationCount }
        if ($path.Name -like '/api/v1/servers*') { $operationCounts.Servers += $operationCount }
        if ($path.Name -like '/api/v1/scan-jobs*') { $operationCounts.ScanJobs += $operationCount }
    }
    $implementedOperations = ($operationCounts.Values | Measure-Object -Sum).Sum

    if ($operationCounts.Employees -ne 10 -or $operationCounts.Departments -ne 8 `
            -or $operationCounts.Products -ne 10 -or $operationCounts.Servers -ne 10 `
            -or $operationCounts.ScanJobs -ne 12 -or $implementedOperations -ne 50) {
        throw "Expected API distribution 10/8/10/10/12 and total 50; found $($operationCounts | Out-String)"
    }
    if ($jobs.totalElements -lt 500) {
        throw "Expected at least the 500 generated scan jobs but API reported $($jobs.totalElements)."
    }
    if ($statistics.totalJobs -ne $jobs.totalElements) {
        throw "Scan-job list and statistics totals do not reconcile."
    }
    if ($statistics.totalTargets -lt 60000 -or $statistics.successfulTargets -lt 53600 `
            -or $statistics.failedTargets -lt 2800) {
        throw "Scan statistics are below the verified populated-data baseline."
    }
    if ($statistics.successfulTargets + $statistics.failedTargets -gt $statistics.totalTargets) {
        throw "Successful and failed scan-target totals exceed the total target count."
    }
    if ($job.totalTargets -ne $targets.totalElements `
            -or $job.completedTargets -ne $results.totalElements `
            -or $job.failedTargets -ne $errors.totalElements `
            -or $job.id -ne $progress.jobId) {
        throw "Sample scan job metadata and relationship totals do not reconcile."
    }

    [pscustomobject]@{
        Health                     = $health.status
        EmployeeApis               = $operationCounts.Employees
        DepartmentApis             = $operationCounts.Departments
        ProductApis                = $operationCounts.Products
        ServerApis                 = $operationCounts.Servers
        ScanJobApis                = $operationCounts.ScanJobs
        ImplementedBusinessApis    = $implementedOperations
        ScanJobs                   = $statistics.totalJobs
        ScanTargets                = $statistics.totalTargets
        SuccessfulTargets          = $statistics.successfulTargets
        FailedTargets              = $statistics.failedTargets
        SampleJob                  = "$($job.id) / $($job.jobReference) / $($job.status)"
        SampleProgressEvents       = $events.totalElements
        PopulatedDatabaseMutations = 0
    } | Format-List
}
finally {
    if ($process -and -not $process.HasExited) {
        Stop-Process -Id $process.Id
        Wait-Process -Id $process.Id -ErrorAction SilentlyContinue
    }
}
