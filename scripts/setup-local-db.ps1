# Helper script to initialize or synchronize local MySQL accounts with .env
# Reads runtime account passwords from local .env (never committed to Git).
param(
    [string]$MysqlExe = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe",
    [string]$RootUser = "root"
)

$ErrorActionPreference = "Stop"

if (-not (Test-Path $MysqlExe)) {
    Write-Error "MySQL client not found at '$MysqlExe'."
}

if (-not (Test-Path ".env")) {
    Write-Error "Missing .env file. Copy .env.example to .env and replace placeholder passwords first."
}

$envVars = @{}
Get-Content ".env" | ForEach-Object {
    $line = $_.Trim()
    if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
        $parts = $line.Split("=", 2)
        $envVars[$parts[0].Trim()] = $parts[1].Trim()
    }
}

$dbHost = if ($envVars["DB_HOST"]) { $envVars["DB_HOST"] } else { "localhost" }
$dbPort = if ($envVars["DB_PORT"]) { $envVars["DB_PORT"] } else { "3306" }
$dbName = if ($envVars["DB_NAME"]) { $envVars["DB_NAME"] } else { "clinic_queue_db" }

$requiredKeys = @(
    "DB_MIG_PASSWORD",
    "DB_AUTH_PASSWORD",
    "DB_PUBLIC_PASSWORD",
    "DB_FRONT_DESK_PASSWORD",
    "DB_DOCTOR_1_PASSWORD",
    "DB_DOCTOR_2_PASSWORD"
)

foreach ($key in $requiredKeys) {
    if (-not $envVars.ContainsKey($key) -or [string]::IsNullOrWhiteSpace($envVars[$key]) -or $envVars[$key].StartsWith("<SET_")) {
        Write-Error "Please set a real password for $key inside your local .env file."
    }
}

$secPwd = Read-Host "Enter MySQL '$RootUser' password" -AsSecureString
$bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($secPwd)
$plainRootPwd = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
[System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)

function Escape-SqlLiteral([string]$val) {
    return $val.Replace("\", "\\").Replace("'", "''")
}

$sqlPrefix = @"
SET @mig_pw    = '$(Escape-SqlLiteral $envVars["DB_MIG_PASSWORD"])';
SET @auth_pw   = '$(Escape-SqlLiteral $envVars["DB_AUTH_PASSWORD"])';
SET @public_pw = '$(Escape-SqlLiteral $envVars["DB_PUBLIC_PASSWORD"])';
SET @fd_pw     = '$(Escape-SqlLiteral $envVars["DB_FRONT_DESK_PASSWORD"])';
SET @doc1_pw   = '$(Escape-SqlLiteral $envVars["DB_DOCTOR_1_PASSWORD"])';
SET @doc2_pw   = '$(Escape-SqlLiteral $envVars["DB_DOCTOR_2_PASSWORD"])';
"@

$setupSql = Get-Content "db\setup\01_create_database_and_users.sql" -Raw
$fullSql = $sqlPrefix + "`n" + $setupSql

$env:MYSQL_PWD = $plainRootPwd
try {
    $fullSql | & $MysqlExe -u $RootUser -h $dbHost -P $dbPort
    if ($LASTEXITCODE -ne 0) {
        throw "MySQL user setup/sync failed with exit code $LASTEXITCODE."
    }
}
finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
    $plainRootPwd = $null
}

# Verify every runtime MySQL account can authenticate with its .env password
$accountsToVerify = @(
    @{ User = if ($envVars["DB_MIG_USER"]) { $envVars["DB_MIG_USER"] } else { "clinic_mig" }; PassKey = "DB_MIG_PASSWORD" },
    @{ User = if ($envVars["DB_AUTH_USER"]) { $envVars["DB_AUTH_USER"] } else { "clinic_auth" }; PassKey = "DB_AUTH_PASSWORD" },
    @{ User = if ($envVars["DB_PUBLIC_USER"]) { $envVars["DB_PUBLIC_USER"] } else { "clinic_public" }; PassKey = "DB_PUBLIC_PASSWORD" },
    @{ User = if ($envVars["DB_FRONT_DESK_USER"]) { $envVars["DB_FRONT_DESK_USER"] } else { "clinic_front_desk" }; PassKey = "DB_FRONT_DESK_PASSWORD" },
    @{ User = if ($envVars["DB_DOCTOR_1_USER"]) { $envVars["DB_DOCTOR_1_USER"] } else { "clinic_doctor_1" }; PassKey = "DB_DOCTOR_1_PASSWORD" },
    @{ User = if ($envVars["DB_DOCTOR_2_USER"]) { $envVars["DB_DOCTOR_2_USER"] } else { "clinic_doctor_2" }; PassKey = "DB_DOCTOR_2_PASSWORD" }
)

foreach ($acct in $accountsToVerify) {
    $env:MYSQL_PWD = $envVars[$acct.PassKey]
    try {
        $null = & $MysqlExe -u $acct.User -h $dbHost -P $dbPort -D $dbName -N -s -e "SELECT 1;"
        if ($LASTEXITCODE -ne 0) {
            throw "Verification failed for MySQL account '$($acct.User)' (exit code $LASTEXITCODE)."
        }
        Write-Host "Verified MySQL connection for '$($acct.User)'."
    }
    finally {
        Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
    }
}

Write-Host "All 6 MySQL accounts are synchronized with .env and verified against '$dbName'."
