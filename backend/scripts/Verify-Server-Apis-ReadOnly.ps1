param(
    [int]$Port = 8080,
    [int]$StartupTimeoutSeconds = 60
)

$ErrorActionPreference = "Stop"

$backendDirectory = Split-Path -Parent $PSScriptRoot
$repositoryDirectory = Split-Path -Parent $backendDirectory
$jarPath = Join-Path $backendDirectory "target\operations-platform-0.0.1-SNAPSHOT.jar"
$standardOutputLog = Join-Path $backendDirectory "target\server-api-smoke.out.log"
$standardErrorLog = Join-Path $backendDirectory "target\server-api-smoke.err.log"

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
            throw "Spring Boot exited before becoming healthy. Review the Server API smoke logs."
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

    $servers = Invoke-RestMethod `
        -Uri "$baseUrl/api/v1/servers?page=0&size=10&sort=id&direction=asc" `
        -TimeoutSec 20
    $sample = $servers.content | Select-Object -First 1
    if (-not $sample) {
        throw "No populated server was returned."
    }

    $byId = Invoke-RestMethod -Uri "$baseUrl/api/v1/servers/$($sample.id)" -TimeoutSec 10
    $byOwner = Invoke-RestMethod `
        -Uri "$baseUrl/api/v1/servers/by-owner/$($sample.ownerEmployeeNumber)?page=0&size=3" `
        -TimeoutSec 20
    $statistics = Invoke-RestMethod -Uri "$baseUrl/api/v1/servers/statistics" -TimeoutSec 20
    $openApi = Invoke-RestMethod -Uri "$baseUrl/api-docs" -TimeoutSec 15

    $httpMethods = @('get', 'post', 'put', 'patch', 'delete', 'head', 'options', 'trace')
    $operationCounts = @{
        Employees = 0
        Departments = 0
        Products = 0
        Servers = 0
    }
    foreach ($path in $openApi.paths.PSObject.Properties) {
        $operationCount = @($path.Value.PSObject.Properties |
            Where-Object { $httpMethods -contains $_.Name }).Count
        if ($path.Name -like '/api/v1/employees*') { $operationCounts.Employees += $operationCount }
        if ($path.Name -like '/api/v1/departments*') { $operationCounts.Departments += $operationCount }
        if ($path.Name -like '/api/v1/products*') { $operationCounts.Products += $operationCount }
        if ($path.Name -like '/api/v1/servers*') { $operationCounts.Servers += $operationCount }
    }

    if ($operationCounts.Employees -ne 10 -or $operationCounts.Departments -ne 8 `
            -or $operationCounts.Products -ne 10 -or $operationCounts.Servers -ne 10) {
        throw "Unexpected OpenAPI operation counts: $($operationCounts | Out-String)"
    }
    if ($servers.totalElements -lt 10000) {
        throw "Expected at least the 10000 generated servers but API reported $($servers.totalElements)."
    }
    if ($statistics.totalServers -ne $servers.totalElements) {
        throw "Server list and statistics totals do not reconcile."
    }
    if ($statistics.activeServers + $statistics.inactiveServers -ne $statistics.totalServers) {
        throw "Active and inactive server totals do not reconcile."
    }
    if (($statistics.environments | Measure-Object serverCount -Sum).Sum -ne $statistics.totalServers `
            -or ($statistics.lifecycleStatuses | Measure-Object serverCount -Sum).Sum -ne $statistics.totalServers `
            -or ($statistics.regions | Measure-Object serverCount -Sum).Sum -ne $statistics.totalServers) {
        throw "Grouped server statistics do not reconcile with the total."
    }
    if ($byId.id -ne $sample.id -or $byOwner.totalElements -lt 1) {
        throw "Server ID or owner relationship lookup did not reconcile."
    }

    [pscustomobject]@{
        Health                     = $health.status
        DocumentedEmployeeApis     = $operationCounts.Employees
        DocumentedDepartmentApis   = $operationCounts.Departments
        DocumentedProductApis      = $operationCounts.Products
        DocumentedServerApis       = $operationCounts.Servers
        ImplementedBusinessApis    = $operationCounts.Employees + $operationCounts.Departments + $operationCounts.Products + $operationCounts.Servers
        ServerTotal                = $statistics.totalServers
        ActiveServers              = $statistics.activeServers
        InactiveServers            = $statistics.inactiveServers
        EnvironmentGroups          = $statistics.environments.Count
        LifecycleGroups            = $statistics.lifecycleStatuses.Count
        RegionGroups               = $statistics.regions.Count
        SampleServer               = "$($sample.id) / $($sample.hostname) / $($sample.ipAddress)"
        SampleOwnerServers         = $byOwner.totalElements
        PopulatedDatabaseMutations = 0
    } | Format-List
}
finally {
    if ($process -and -not $process.HasExited) {
        Stop-Process -Id $process.Id
        Wait-Process -Id $process.Id -ErrorAction SilentlyContinue
    }
}
