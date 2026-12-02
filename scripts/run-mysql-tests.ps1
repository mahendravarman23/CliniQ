# Runs real MySQL concurrency & database-permission integration tests using local .env
$ErrorActionPreference = "Stop"

if (-not (Test-Path ".env")) {
    Write-Error "Missing .env file. Copy .env.example to .env and run scripts\setup-local-db.ps1 first."
}

Get-Content ".env" | ForEach-Object {
    $line = $_.Trim()
    if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
        $parts = $line.Split("=", 2)
        [System.Environment]::SetEnvironmentVariable($parts[0].Trim(), $parts[1].Trim(), "Process")
    }
}

$env:CLINIC_MYSQL_IT_ENABLED = "true"
& .\mvnw.cmd test -Dtest=MySqlSecurityAndConcurrencyIntegrationTest -o
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}
