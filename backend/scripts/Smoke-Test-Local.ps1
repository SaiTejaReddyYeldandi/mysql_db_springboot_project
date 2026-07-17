param(
    [int]$Port = 8080,
    [int]$StartupTimeoutSeconds = 45
)

$ErrorActionPreference = "Stop"

$backendDirectory = Split-Path -Parent $PSScriptRoot
$repositoryDirectory = Split-Path -Parent $backendDirectory
$jarPath = Join-Path $backendDirectory "target\operations-platform-0.0.1-SNAPSHOT.jar"
$standardOutputLog = Join-Path $backendDirectory "target\runtime-smoke.out.log"
$standardErrorLog = Join-Path $backendDirectory "target\runtime-smoke.err.log"

if (-not (Test-Path -LiteralPath $jarPath)) {
    throw "Executable JAR not found at $jarPath. Run 'mvn clean verify' first."
}

if (-not $env:DB_PASSWORD) {
    $envFile = Join-Path $repositoryDirectory ".env"
    if (Test-Path -LiteralPath $envFile) {
        $passwordEntry = Get-Content -LiteralPath $envFile |
            Where-Object { $_ -match '^MYSQL_PASSWORD=' } |
            Select-Object -First 1

        if ($passwordEntry) {
            $env:DB_PASSWORD = $passwordEntry.Substring("MYSQL_PASSWORD=".Length)
        }
    }
}

if (-not $env:DB_PASSWORD) {
    throw "DB_PASSWORD is not set and MYSQL_PASSWORD could not be read from the repository .env file."
}

$existingListener = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
if ($existingListener) {
    throw "Port $Port is already in use. Stop the existing process or run this script with another -Port value."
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
            throw "Spring Boot exited before becoming healthy. Review $standardOutputLog and $standardErrorLog."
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
        throw "Spring Boot did not report UP within $StartupTimeoutSeconds seconds. Review the runtime smoke logs."
    }

    $openApi = Invoke-RestMethod -Uri "$baseUrl/api-docs" -TimeoutSec 5
    $swagger = Invoke-WebRequest -Uri "$baseUrl/swagger-ui/index.html" -UseBasicParsing -TimeoutSec 5

    [pscustomobject]@{
        ProcessId        = $process.Id
        Health           = $health.status
        OpenApiDocument  = $openApi.openapi
        ApplicationTitle = $openApi.info.title
        ApiVersion       = $openApi.info.version
        SwaggerHttpCode  = $swagger.StatusCode
        Database         = if ($env:DB_URL) { $env:DB_URL } else { "jdbc:mysql://localhost:3306/operations" }
    } | Format-List
}
finally {
    if ($process -and -not $process.HasExited) {
        Stop-Process -Id $process.Id
        Wait-Process -Id $process.Id -ErrorAction SilentlyContinue
    }
}
