# ==============================================================================
# Enterprise HCM Platform - Interactive MySQL Dev Launcher (PowerShell)
# Safely validates MySQL credentials, handles legacy pre-Flyway hcm_db schemas,
# generates a session JWT_SECRET if absent, and starts Spring Boot (dev profile).
# ==============================================================================

$ErrorActionPreference = "Stop"

# 1. Load .env at repo root if present (without printing secret values)
$envFile = Join-Path $PSScriptRoot ".env"
if (Test-Path $envFile) {
    Get-Content $envFile | ForEach-Object {
        $line = $_.Trim()
        if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
            $parts = $line.Split("=", 2)
            $key = $parts[0].Trim()
            $val = $parts[1].Trim().Trim('"').Trim("'")
            if (-not [Environment]::GetEnvironmentVariable($key, "Process")) {
                [Environment]::SetEnvironmentVariable($key, $val, "Process")
            }
        }
    }
}

# 2. Check MySQL service
$mysqlSvc = Get-Service MySQL* -ErrorAction SilentlyContinue | Select-Object -First 1
if ($mysqlSvc -and $mysqlSvc.Status -ne "Running") {
    Write-Host "Starting MySQL service ($($mysqlSvc.Name))..." -ForegroundColor Yellow
    Start-Service $mysqlSvc.Name
}

# 3. Prompt securely for DB_PASSWORD if not already set in environment
if (-not $env:DB_PASSWORD -or $env:DB_PASSWORD -like "*CHANGE_ME*" -or $env:DB_PASSWORD -like "*mysql-password*") {
    $secPass = Read-Host "Enter MySQL password for root@localhost (press Enter if empty)" -AsSecureString
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secPass)
    try {
        $env:DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }
}

# 4. Generate a cryptographically strong ephemeral JWT_SECRET if missing
if (-not $env:JWT_SECRET -or $env:JWT_SECRET -like "*CHANGE_ME*" -or $env:JWT_SECRET -like "*base64-jwt-secret*") {
    $bytes = New-Object byte[] 64
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    $env:JWT_SECRET = [Convert]::ToBase64String($bytes)
    Write-Host "Generated ephemeral 512-bit JWT_SECRET for this dev session." -ForegroundColor Cyan
}

# 5. Verify MySQL connectivity and detect legacy pre-Flyway schema
$mysqlCmd = Get-Command mysql -ErrorAction SilentlyContinue
if ($mysqlCmd) {
    $env:MYSQL_PWD = $env:DB_PASSWORD
    try {
        $checkDb = & mysql -u root -N -B -e "SHOW DATABASES LIKE 'hcm_db';" 2>&1
        if ($LASTEXITCODE -ne 0) {
            Write-Host "MySQL authentication/connection failed:" -ForegroundColor Red
            Write-Host $checkDb -ForegroundColor Red
            exit 1
        }

        if ($checkDb -eq "hcm_db") {
            $tableCount = [int](& mysql -u root -N -B -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='hcm_db';")
            $hasFlyway = [int](& mysql -u root -N -B -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='hcm_db' AND table_name='flyway_schema_history';")
            if ($tableCount -gt 0 -and $hasFlyway -eq 0) {
                Write-Host "Detected $tableCount pre-Flyway legacy tables in 'hcm_db' without flyway_schema_history." -ForegroundColor Yellow
                $answer = Read-Host "Back up 'hcm_db' to hcm_db_v1_backup.sql and recreate clean 'hcm_db' for Flyway? (Y/n)"
                if ($answer -eq "" -or $answer -match "^[Yy]") {
                    $backupPath = Join-Path $PSScriptRoot "hcm_db_v1_backup.sql"
                    & mysqldump -u root hcm_db | Out-File -Encoding utf8 $backupPath
                    & mysql -u root -e "DROP DATABASE hcm_db; CREATE DATABASE hcm_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
                    Write-Host "Backed up to $backupPath and recreated clean 'hcm_db'." -ForegroundColor Green
                }
            }
        } else {
            & mysql -u root -e "CREATE DATABASE IF NOT EXISTS hcm_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
        }
    } finally {
        Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue
    }
}

Write-Host "Starting Enterprise HCM Backend (dev profile -> MySQL 8 on :8080)..." -ForegroundColor Green
mvn -f (Join-Path $PSScriptRoot "backend\pom.xml") spring-boot:run "-Dspring-boot.run.profiles=dev"
