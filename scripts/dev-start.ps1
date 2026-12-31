param(
    [switch]$SkipBuild
)

# Starts the local prototype for a Windows/XAMPP workstation:
# 1. MariaDB on 127.0.0.1:3307 with a fresh local data folder (outside the repo) if needed
# 2. Apache Tomcat on 8080 with the deployed guard-roster web application
# 3. Opens the browser at http://localhost:8080/guard-roster/
$ErrorActionPreference = "Stop"
$Root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path

if (-not $SkipBuild) {
    Write-Host "[build] Compiling and deploying guard-roster..."
    & cmd /c "`"$Root\build.bat`""
    if ($LASTEXITCODE -ne 0) { throw "Build failed." }
}

function Test-Port([int]$Port) {
    return [bool](Get-NetTCPConnection -State Listen -ErrorAction SilentlyContinue | Where-Object { $_.LocalPort -eq $Port })
}

# --- Database (MariaDB/MySQL on 3307, matching jdbc:mysql://127.0.0.1:3307) ---
if (-not (Test-Port 3307)) {
    $mysqlHome = if ($env:MYSQL_HOME) { $env:MYSQL_HOME } else { "C:\xampp\mysql" }
    $mysqld = Join-Path $mysqlHome "bin\mysqld.exe"
    $install = Join-Path $mysqlHome "bin\mysql_install_db.exe"
    if ((Test-Path $mysqld) -and (Test-Path $install)) {
        $dataDir = Join-Path $env:LOCALAPPDATA "UMTGuardRoster\mariadb-data"
        if (-not (Test-Path (Join-Path $dataDir "mysql"))) {
            Write-Host "[db] Initialising local MariaDB data folder at $dataDir ..."
            New-Item -ItemType Directory -Force -Path $dataDir | Out-Null
            & $install "--datadir=$dataDir" "--password=" | Out-Host
        }
        Write-Host "[db] Starting MariaDB on 127.0.0.1:3307..."
        Start-Process -FilePath $mysqld -ArgumentList "--datadir=$dataDir", "--port=3307", "--console", "--skip-name-resolve", "--bind-address=127.0.0.1" -WindowStyle Hidden
        Start-Sleep -Seconds 5
    } else {
        Write-Warning "No local MariaDB found. Start MySQL/MariaDB on port 3307 or set GUARD_DB_URL, GUARD_DB_USER and GUARD_DB_PASSWORD before starting Tomcat."
    }
} else {
    Write-Host "[db] Port 3307 already has a database listening."
}

# --- Tomcat ---
$tomcat = if ($env:CATALINA_HOME) { $env:CATALINA_HOME } else { "C:\xampp\tomcat" }
if (-not (Test-Port 8080)) {
    if (-not (Test-Path (Join-Path $tomcat "bin\catalina.bat"))) {
        throw "Tomcat not found at $tomcat. Set CATALINA_HOME to your Tomcat 8.5/9 folder."
    }
    if (-not $env:JAVA_HOME) {
        $jdk = Get-ChildItem "C:\Program Files\Java\jdk-*" -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending | Select-Object -First 1
        if ($jdk) {
            $env:JAVA_HOME = $jdk.FullName
        } else {
            $javac = (Get-Command javac.exe -ErrorAction SilentlyContinue).Source
            if ($javac) { $env:JAVA_HOME = (Split-Path (Split-Path $javac -Parent) -Parent) }
        }
    }
    $env:CATALINA_HOME = $tomcat
    Write-Host "[web] Starting Tomcat from $tomcat ..."
    Start-Process -FilePath (Join-Path $tomcat "bin\catalina.bat") -ArgumentList "run" -WindowStyle Hidden
    Start-Sleep -Seconds 8
} else {
    Write-Host "[web] Port 8080 already has a server listening."
}

Write-Host ""
Write-Host "Prototype: http://localhost:8080/guard-roster/"
Write-Host "Demo accounts: admin / Admin@123 and G-001 / Guard@123"
Start-Process "http://localhost:8080/guard-roster/"
