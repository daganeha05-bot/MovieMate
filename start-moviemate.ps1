# ============================================================
# MovieMate Local Launcher (Windows PowerShell)
# - Uses your existing local MySQL 8.0 root account via env vars
# - NEVER modifies or resets your MySQL password
# - NEVER stores or prints credentials
# - Creates only the `moviemate` database (leaves ExpenseIQ untouched)
# ============================================================

$ErrorActionPreference = "Stop"

# 1. Use direct JDK path (avoids Oracle javapath shim issues)
$jdkHome = "C:\Program Files\Java\jdk-26.0.2.1"
if (Test-Path $jdkHome) {
    $env:JAVA_HOME = $jdkHome
    $env:PATH = "$jdkHome\bin;$env:PATH"
}

# 2. Configure MySQL connection via environment variables
if (-not $env:DB_HOST) { $env:DB_HOST = "localhost" }
if (-not $env:DB_PORT) { $env:DB_PORT = "3306" }
if (-not $env:DB_NAME) { $env:DB_NAME = "moviemate" }
$env:DB_USERNAME = "root"

# Guardrail: never allow targeting ExpenseIQ accidentally
if ($env:DB_NAME -ieq "expenseiq") {
    throw "Refusing to run against ExpenseIQ database. DB_NAME must be 'moviemate'."
}

$prompted = $false
if (-not $env:DB_PASSWORD) {
    $secure = Read-Host -Prompt "Enter your existing MySQL root password (input hidden)" -AsSecureString
    $bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try {
        $env:DB_PASSWORD = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
        $prompted = $true
    } finally {
        [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }
}

# 3. Ensure `moviemate` database exists (does not modify any other database)
$mysqlExe = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
$repoRoot = Split-Path -Parent $MyInvocation.MyCommand.Path

try {
    if (Test-Path $mysqlExe) {
        Write-Host "Checking/creating MySQL database '$($env:DB_NAME)'..." -ForegroundColor Cyan
        $env:MYSQL_PWD = $env:DB_PASSWORD
        try {
            & $mysqlExe -h $env:DB_HOST -P $env:DB_PORT -u $env:DB_USERNAME -e "CREATE DATABASE IF NOT EXISTS ``$($env:DB_NAME)`` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
            if ($LASTEXITCODE -ne 0) {
                throw "MySQL connection failed. Check your root password and verify the MySQL80 service is running."
            }
            Write-Host "Database '$($env:DB_NAME)' is ready (all other databases untouched)." -ForegroundColor Green
        } finally {
            Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
        }
    }

    # 4. Start MovieMate Spring Boot backend (also serves frontend on http://localhost:8080)
    Write-Host "`nStarting MovieMate on http://localhost:8080 ..." -ForegroundColor Cyan
    Write-Host "Press Ctrl+C to stop.`n" -ForegroundColor DarkGray
    mvn -f (Join-Path $repoRoot "backend\pom.xml") spring-boot:run
} finally {
    if ($prompted) {
        Remove-Item Env:DB_PASSWORD -ErrorAction SilentlyContinue
    }
}
