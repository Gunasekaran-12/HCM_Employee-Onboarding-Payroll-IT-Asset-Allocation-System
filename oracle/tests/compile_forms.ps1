# ==============================================================================
# Compile All Oracle Forms (.fmb -> .fmx, .mmb -> .mmx) Against Live Oracle DB
# Usage: $env:ORACLE_CONN="hcm_app/<pwd>@localhost:1521/FREEPDB1"; .\compile_forms.ps1
# ==============================================================================
$ErrorActionPreference = "Stop"

$oracleHome = if ($env:ORACLE_HOME) { $env:ORACLE_HOME } else { "C:\Oracle\Middleware\Oracle_Home" }
$frmcmp = Join-Path $oracleHome "bin\frmcmp.exe"
$conn = $env:ORACLE_CONN

if (-not (Test-Path $frmcmp)) {
    throw "Oracle Forms Compiler (frmcmp.exe) not found at $frmcmp"
}
if (-not $conn) {
    Write-Host "ORACLE_CONN is not set (e.g. hcm_app/pwd@localhost:1521/FREEPDB1)." -ForegroundColor Yellow
    Write-Host "Database-bound .fmx/.mmx compilation requires a live Oracle Database with PKG_HCM_* deployed." -ForegroundColor Yellow
    exit 2
}

$env:FORMS_PATH = "D:\WEB PROJECTS\HCM\oracle\libraries;D:\WEB PROJECTS\HCM\oracle\menus"

Get-ChildItem "D:\WEB PROJECTS\HCM\oracle\menus\*.mmb" | ForEach-Object {
    Write-Host "Compiling menu $($_.Name)..."
    & $frmcmp module="$($_.FullName)" userid="$conn" module_type=MENU batch=yes window_state=minimize
    if ($LASTEXITCODE -ne 0) { throw "Failed compiling $($_.Name)" }
}

Get-ChildItem "D:\WEB PROJECTS\HCM\oracle\forms" -Filter "*.fmb" -Recurse | ForEach-Object {
    Write-Host "Compiling form $($_.Name)..."
    & $frmcmp module="$($_.FullName)" userid="$conn" module_type=FORM compile_all=yes batch=yes window_state=minimize
    if ($LASTEXITCODE -ne 0) { throw "Failed compiling $($_.Name)" }
}

Write-Host "All Oracle Forms modules compiled cleanly to .mmx and .fmx." -ForegroundColor Green
