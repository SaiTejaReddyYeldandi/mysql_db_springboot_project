param(
    [string]$BaseUrl = "http://localhost:8080"
)

$ErrorActionPreference = "Stop"
$results = [System.Collections.Generic.List[object]]::new()
$sequence = 0

function Invoke-Api {
    param(
        [string]$Group,
        [string]$Name,
        [string]$Method,
        [string]$Path,
        [object]$Body,
        [int[]]$ExpectedStatus = @(200)
    )

    $script:sequence++
    $arguments = @{
        Uri              = "$BaseUrl$Path"
        Method           = $Method
        UseBasicParsing  = $true
        TimeoutSec       = 30
    }
    if ($null -ne $Body) {
        $arguments.ContentType = "application/json"
        $arguments.Body = $Body | ConvertTo-Json -Depth 10 -Compress
    }

    $response = Invoke-WebRequest @arguments
    $passed = $ExpectedStatus -contains [int]$response.StatusCode
    $script:results.Add([pscustomobject]@{
        Number = $script:sequence
        Group = $Group
        Name = $Name
        Request = "$Method $Path"
        Status = [int]$response.StatusCode
        Result = if ($passed) { "PASS" } else { "FAIL" }
    })
    if (-not $passed) {
        throw "Expected HTTP $($ExpectedStatus -join '/') for $Method $Path, received $($response.StatusCode): $($response.Content)"
    }
    if ([string]::IsNullOrWhiteSpace($response.Content)) {
        return $null
    }
    return $response.Content | ConvertFrom-Json
}

function Invoke-SupportingApi {
    param(
        [string]$Method,
        [string]$Path,
        [object]$Body,
        [int[]]$ExpectedStatus = @(200)
    )
    $arguments = @{
        Uri                = "$BaseUrl$Path"
        Method             = $Method
        UseBasicParsing    = $true
        TimeoutSec         = 30
    }
    if ($null -ne $Body) {
        $arguments.ContentType = "application/json"
        $arguments.Body = $Body | ConvertTo-Json -Depth 10 -Compress
    }
    $response = Invoke-WebRequest @arguments
    if ($ExpectedStatus -notcontains [int]$response.StatusCode) {
        throw "Supporting request $Method $Path failed with HTTP $($response.StatusCode): $($response.Content)"
    }
    if ([string]::IsNullOrWhiteSpace($response.Content)) {
        return $null
    }
    return $response.Content | ConvertFrom-Json
}

function Wait-ForScanTerminal {
    param([long]$JobId)
    for ($attempt = 0; $attempt -lt 100; $attempt++) {
        $job = Invoke-SupportingApi -Method GET -Path "/api/v1/scan-jobs/$JobId"
        if ($job.status -ne "RUNNING") {
            return $job
        }
        Start-Sleep -Milliseconds 50
    }
    throw "Scan job $JobId did not reach a terminal state."
}

$health = Invoke-RestMethod -Uri "$BaseUrl/actuator/health" -TimeoutSec 5
if ($health.status -ne "UP") {
    throw "Backend health is $($health.status), not UP."
}

$stamp = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
$departmentList = Invoke-SupportingApi -Method GET -Path "/api/v1/departments?page=0&size=100&sort=id&direction=asc"
$usedNumbers = @($departmentList.content | ForEach-Object { $_.departmentNumber })
$availableNumbers = @(900..999 | ForEach-Object { "d$_" } | Where-Object { $usedNumbers -notcontains $_ })
if ($availableNumbers.Count -lt 2) {
    throw "Two unused department numbers in d900-d999 are required."
}
$departmentA = $availableNumbers[0]
$departmentB = $availableNumbers[1]
$employeeNumber = [int](700000000 + ($stamp % 200000000))
$barcode = ("99{0:D12}" -f ($stamp % 1000000000000))
$ipThirdOctet = [int](20 + ($stamp % 200))

try {
    # Departments (8)
    $deptA = Invoke-Api "Departments" "Create department" POST "/api/v1/departments" @{
        departmentNumber = $departmentA; departmentName = "API Verification A $stamp"
    } @(201)
    $deptB = Invoke-SupportingApi POST "/api/v1/departments" @{
        departmentNumber = $departmentB; departmentName = "API Verification B $stamp"
    } @(201)
    $null = Invoke-Api "Departments" "Get department by ID" GET "/api/v1/departments/$($deptA.id)"
    $null = Invoke-Api "Departments" "Search departments" GET "/api/v1/departments?search=API%20Verification&page=0&size=10&sort=id&direction=asc"
    $deptA = Invoke-Api "Departments" "Update department" PUT "/api/v1/departments/$($deptA.id)" @{
        departmentName = "API Verification A Updated $stamp"; version = $deptA.version
    }
    $deptA = Invoke-Api "Departments" "Change department status" PATCH "/api/v1/departments/$($deptA.id)/status" @{
        status = "INACTIVE"; version = $deptA.version
    }
    $deptA = Invoke-SupportingApi PATCH "/api/v1/departments/$($deptA.id)/status" @{
        status = "ACTIVE"; version = $deptA.version
    }

    # Employees (10)
    $employee = Invoke-Api "Employees" "Create employee" POST "/api/v1/employees" @{
        externalEmployeeNumber = $employeeNumber
        firstName = "API"
        lastName = "Verifier"
        email = "api.verifier.$stamp@example.test"
        hireDate = "2024-01-15"
        departmentNumber = $departmentA
        jobTitle = "Test Engineer"
    } @(201)
    $null = Invoke-Api "Employees" "Get employee by ID" GET "/api/v1/employees/$($employee.id)"
    $null = Invoke-Api "Employees" "Search employees" GET "/api/v1/employees?search=Verifier&page=0&size=10&sort=id&direction=asc"
    $employee = Invoke-Api "Employees" "Update employee" PUT "/api/v1/employees/$($employee.id)" @{
        firstName = "API"
        lastName = "Verifier Updated"
        email = "api.verifier.updated.$stamp@example.test"
        hireDate = "2024-01-15"
        jobTitle = "Senior Test Engineer"
        version = $employee.version
    }
    $employee = Invoke-Api "Employees" "Change employee status" PATCH "/api/v1/employees/$($employee.id)/status" @{
        status = "INACTIVE"; version = $employee.version
    }
    $employee = Invoke-SupportingApi PATCH "/api/v1/employees/$($employee.id)/status" @{
        status = "ACTIVE"; version = $employee.version
    }
    $employee = Invoke-Api "Employees" "Transfer employee department" PATCH "/api/v1/employees/$($employee.id)/department" @{
        departmentNumber = $departmentB; version = $employee.version
    }
    $null = Invoke-Api "Employees" "Get employee by external number" GET "/api/v1/employees/by-number/$employeeNumber"
    $null = Invoke-Api "Employees" "Get employee servers" GET "/api/v1/employees/$($employee.id)/servers?page=0&size=10&sort=id&direction=asc"
    $null = Invoke-Api "Employees" "Batch employee status" POST "/api/v1/employees/batch/status" @{
        employees = @(@{ id = $employee.id; version = $employee.version })
        status = "ACTIVE"
    }
    $null = Invoke-Api "Employees" "Get employee statistics" GET "/api/v1/employees/statistics"

    # Remaining department relationship endpoints
    $null = Invoke-Api "Departments" "Get department employees" GET "/api/v1/departments/$($deptB.id)/employees?page=0&size=10&sort=id&direction=asc"

    # Products (10)
    $product = Invoke-Api "Products" "Create product" POST "/api/v1/products" @{
        externalBarcode = $barcode
        productName = "API Verification Product $stamp"
        brand = "Codex"
        primaryCategory = "Testing"
        quantityDescription = "1 unit"
        nutritionGrade = "a"
        unitPrice = 12.50
        inventoryQuantity = 3
    } @(201)
    $null = Invoke-Api "Products" "Get product by ID" GET "/api/v1/products/$($product.id)"
    $null = Invoke-Api "Products" "Search products" GET "/api/v1/products?search=API%20Verification&page=0&size=10&sort=id&direction=asc"
    $product = Invoke-Api "Products" "Update product" PUT "/api/v1/products/$($product.id)" @{
        productName = "API Verification Product Updated $stamp"
        brand = "Codex"
        primaryCategory = "Testing"
        quantityDescription = "2 units"
        nutritionGrade = "b"
        unitPrice = 13.75
        version = $product.version
    }
    $product = Invoke-Api "Products" "Change product status" PATCH "/api/v1/products/$($product.id)/status" @{
        status = "INACTIVE"; version = $product.version
    }
    $product = Invoke-Api "Products" "Adjust product inventory" PATCH "/api/v1/products/$($product.id)/inventory" @{
        adjustment = 2; version = $product.version
    }
    $null = Invoke-Api "Products" "Batch product status" POST "/api/v1/products/batch/status" @{
        products = @(@{ id = $product.id; version = $product.version })
        status = "ACTIVE"
    }
    $null = Invoke-Api "Products" "Get product by barcode" GET "/api/v1/products/by-barcode/$barcode"
    $null = Invoke-Api "Products" "Get low-stock products" GET "/api/v1/products/low-stock?threshold=10&page=0&size=10&sort=id&direction=asc"

    # Servers (10), creating enough records to guarantee one deterministic failed scan.
    $servers = [System.Collections.Generic.List[object]]::new()
    for ($index = 0; $index -lt 12; $index++) {
        $created = Invoke-SupportingApi POST "/api/v1/servers" @{
            hostname = "api-verify-$stamp-$index.example.test"
            ipAddress = "10.250.$ipThirdOctet.$((($index % 250) + 1))"
            environment = "TEST"
            operatingSystem = "Linux"
            region = "eu-west"
            cpuCores = 2
            memoryGb = 4
            ownerEmployeeNumber = $employeeNumber
            departmentNumber = $departmentB
            lastSeenAt = (Get-Date).ToUniversalTime().AddMinutes(-1).ToString("o")
        } @(201)
        $servers.Add($created)
        if (($created.id % 10 -eq 0) -and $servers.Count -ge 3) { break }
    }
    $server = $servers[0]
    # Count the first server creation as the POST operation already exercised above.
    $results.Add([pscustomobject]@{
        Number = ++$sequence; Group = "Servers"; Name = "Create server"
        Request = "POST /api/v1/servers"; Status = 201; Result = "PASS"
    })
    $null = Invoke-Api "Servers" "Get server by ID" GET "/api/v1/servers/$($server.id)"
    $null = Invoke-Api "Servers" "Search servers" GET "/api/v1/servers?search=api-verify&page=0&size=20&sort=id&direction=asc"
    $server = Invoke-Api "Servers" "Update server" PUT "/api/v1/servers/$($server.id)" @{
        hostname = $server.hostname
        ipAddress = $server.ipAddress
        environment = "STAGING"
        operatingSystem = "Linux Updated"
        region = "eu-west"
        cpuCores = 4
        memoryGb = 8
        ownerEmployeeNumber = $employeeNumber
        departmentNumber = $departmentB
        lastSeenAt = (Get-Date).ToUniversalTime().AddMinutes(-1).ToString("o")
        version = $server.version
    }
    $server = Invoke-Api "Servers" "Change server activation" PATCH "/api/v1/servers/$($server.id)/activation" @{
        active = $false; version = $server.version
    }
    $server = Invoke-SupportingApi PATCH "/api/v1/servers/$($server.id)/activation" @{
        active = $true; version = $server.version
    }
    $server = Invoke-Api "Servers" "Change server lifecycle" PATCH "/api/v1/servers/$($server.id)/lifecycle" @{
        lifecycleStatus = "ONLINE"; version = $server.version
    }
    $null = Invoke-Api "Servers" "Get servers by owner" GET "/api/v1/servers/by-owner/${employeeNumber}?page=0&size=20&sort=id&direction=asc"
    $batchServer = $servers | Where-Object { $_.id -ne $server.id } | Select-Object -First 1
    $null = Invoke-Api "Servers" "Batch server lifecycle" POST "/api/v1/servers/batch/lifecycle" @{
        servers = @(@{ id = $batchServer.id; version = $batchServer.version })
        lifecycleStatus = "ONLINE"
    }
    $null = Invoke-Api "Servers" "Get server statistics" GET "/api/v1/servers/statistics"

    $null = Invoke-Api "Departments" "Get department servers" GET "/api/v1/departments/$($deptB.id)/servers?page=0&size=20&sort=id&direction=asc"
    $null = Invoke-Api "Departments" "Get department summary" GET "/api/v1/departments/$($deptB.id)/summary"

    # Scan jobs (12)
    $failureServer = $servers | Where-Object { $_.id % 10 -eq 0 } | Select-Object -First 1
    if (-not $failureServer) {
        throw "Could not create a server ID divisible by 10 for the deterministic retry scenario."
    }
    $failedJob = Invoke-Api "Scan Jobs" "Create scan job" POST "/api/v1/scan-jobs" @{
        requestedByEmployeeNumber = $employeeNumber
        departmentNumber = $departmentB
        serverIds = @($failureServer.id)
    } @(202)
    $failedJob = Wait-ForScanTerminal $failedJob.id
    if ($failedJob.status -ne "FAILED") {
        throw "Expected deterministic scan job $($failedJob.id) to fail, but status was $($failedJob.status)."
    }
    $null = Invoke-Api "Scan Jobs" "Get scan job by ID" GET "/api/v1/scan-jobs/$($failedJob.id)"
    $null = Invoke-Api "Scan Jobs" "Search scan jobs" GET "/api/v1/scan-jobs?departmentNumber=$departmentB&page=0&size=20&sort=id&direction=desc"
    $null = Invoke-Api "Scan Jobs" "Get scan progress" GET "/api/v1/scan-jobs/$($failedJob.id)/progress"
    $null = Invoke-Api "Scan Jobs" "Get scan targets" GET "/api/v1/scan-jobs/$($failedJob.id)/targets?page=0&size=20&sort=targetSequence&direction=asc"
    $null = Invoke-Api "Scan Jobs" "Get scan results" GET "/api/v1/scan-jobs/$($failedJob.id)/results?page=0&size=20&sort=id&direction=asc"
    $null = Invoke-Api "Scan Jobs" "Get scan errors" GET "/api/v1/scan-jobs/$($failedJob.id)/errors?page=0&size=20&sort=id&direction=asc"
    $null = Invoke-Api "Scan Jobs" "Get progress events" GET "/api/v1/scan-jobs/$($failedJob.id)/progress-events?page=0&size=20&sort=eventSequence&direction=asc"
    $retryJob = Invoke-Api "Scan Jobs" "Retry scan job" POST "/api/v1/scan-jobs/$($failedJob.id)/retry" $null @(202)

    $scanServerIds = @($servers | Where-Object { $_.id % 10 -ne 0 } | ForEach-Object { $_.id })
    $cancelJob = Invoke-SupportingApi POST "/api/v1/scan-jobs" @{
        requestedByEmployeeNumber = $employeeNumber; departmentNumber = $departmentB; serverIds = $scanServerIds
    } @(202)
    $null = Invoke-Api "Scan Jobs" "Cancel scan job" POST "/api/v1/scan-jobs/$($cancelJob.id)/cancel"

    $batchCancelJob = Invoke-SupportingApi POST "/api/v1/scan-jobs" @{
        requestedByEmployeeNumber = $employeeNumber; departmentNumber = $departmentB; serverIds = $scanServerIds
    } @(202)
    $null = Invoke-Api "Scan Jobs" "Batch cancel scan jobs" POST "/api/v1/scan-jobs/batch/cancel" @{
        jobIds = @($batchCancelJob.id)
    }
    $null = Invoke-Api "Scan Jobs" "Get scan statistics" GET "/api/v1/scan-jobs/statistics"

    # Product delete and server delete are deliberately last.
    $productLatest = Invoke-SupportingApi GET "/api/v1/products/$($product.id)"
    $null = Invoke-Api "Products" "Delete product" DELETE "/api/v1/products/$($product.id)?version=$($productLatest.version)" $null @(204)

    $deleteServer = $servers | Where-Object {
        $_.id -ne $failureServer.id -and $_.id -notin $scanServerIds
    } | Select-Object -First 1
    if (-not $deleteServer) {
        $deleteServer = Invoke-SupportingApi POST "/api/v1/servers" @{
            hostname = "api-delete-$stamp.example.test"; ipAddress = "10.251.$ipThirdOctet.1"
            environment = "TEST"; operatingSystem = "Linux"; region = "eu-west"
            cpuCores = 2; memoryGb = 4; ownerEmployeeNumber = $employeeNumber
            departmentNumber = $departmentB
            lastSeenAt = (Get-Date).ToUniversalTime().AddMinutes(-1).ToString("o")
        } @(201)
    }
    $null = Invoke-Api "Servers" "Delete server" DELETE "/api/v1/servers/$($deleteServer.id)?version=$($deleteServer.version)" $null @(204)
}
finally {
    $results = @($results | Sort-Object Number)
    $results | Format-Table Number, Group, Name, Status, Result -AutoSize
    $passed = @($results | Where-Object Result -eq "PASS").Count
    $failed = @($results | Where-Object Result -eq "FAIL").Count
    Write-Host ""
    Write-Host "Verified: $($results.Count) | Passed: $passed | Failed: $failed"
    $reportPath = Join-Path (Split-Path -Parent $PSScriptRoot) "target\api-50-verification.json"
    $results | ConvertTo-Json -Depth 5 | Set-Content -LiteralPath $reportPath
    Write-Host "JSON report: $reportPath"
}
