param(
    [string]$Destination = (Join-Path $PSScriptRoot "..\source\mysql-employees")
)

$ErrorActionPreference = "Stop"
$repository = "https://github.com/datacharmer/test_db.git"

if (Test-Path -LiteralPath $Destination) {
    Write-Host "Dataset already exists: $Destination"
} else {
    $parent = Split-Path -Parent $Destination
    New-Item -ItemType Directory -Force -Path $parent | Out-Null
    git clone --depth 1 $repository $Destination
    if ($LASTEXITCODE -ne 0) {
        throw "Dataset download failed."
    }
}

$safeDestination = (Resolve-Path -LiteralPath $Destination).Path.Replace('\', '/')
$commit = git -c "safe.directory=$safeDestination" -C $Destination rev-parse HEAD
if ($LASTEXITCODE -ne 0) {
    throw "Could not determine the dataset commit."
}
$readme = Join-Path $Destination "README.md"
$licenseHash = (Get-FileHash -Algorithm SHA256 -LiteralPath $readme).Hash

Write-Host "Downloaded MySQL Employees dataset"
Write-Host "Source: $repository"
Write-Host "Commit: $commit"
Write-Host "README/license-notice SHA-256: $licenseHash"
