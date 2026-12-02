# Helper script to load local .env and start the Spring Boot application
param(
    [switch]$SyncDemoPasswords
)

$ErrorActionPreference = "Stop"

if (-not (Test-Path ".env")) {
    Write-Error "Missing .env file. Run: Copy-Item .env.example .env , edit placeholders, and run .\scripts\setup-local-db.ps1 first."
}

Get-Content ".env" | ForEach-Object {
    $line = $_.Trim()
    if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
        $parts = $line.Split("=", 2)
        $key = $parts[0].Trim()
        $val = $parts[1].Trim()
        if ($val.StartsWith("<SET_")) {
            Write-Error "Placeholder still present in .env for '$key'. Please replace all <SET_...> values first."
        }
        [System.Environment]::SetEnvironmentVariable($key, $val, "Process")
    }
}

if ($SyncDemoPasswords) {
    $env:APP_DEMO_SYNC_PASSWORDS = "true"
    Write-Host "Local demo password synchronization enabled for this startup."
}

$port = if ($env:SERVER_PORT) { [int]$env:SERVER_PORT } else { 8080 }

$tcp = New-Object System.Net.Sockets.TcpClient
try {
    $iar = $tcp.BeginConnect("127.0.0.1", $port, $null, $null)
    if ($iar.AsyncWaitHandle.WaitOne(250, $false) -and $tcp.Connected) {
        $tcp.EndConnect($iar)
        Write-Error "Port $port is already in use! Stop the previous running server first (Ctrl+C in its terminal), then re-run this script."
    }
}
catch [System.Net.Sockets.SocketException] {
    # Port is free
}
finally {
    $tcp.Dispose()
}

Write-Host "Starting CliniQ on http://localhost:$port ..."
& .\mvnw.cmd spring-boot:run
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}
