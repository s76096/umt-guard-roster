param(
    [switch]$StopDatabase
)

# Stops the local Tomcat process listening on 8080. Use -StopDatabase to also stop
# the MariaDB instance listening on 3307 that dev-start.ps1 started.
$ErrorActionPreference = "SilentlyContinue"
$ports = @(8080)
if ($StopDatabase) { $ports += 3307 }
foreach ($port in $ports) {
    $listeners = Get-NetTCPConnection -State Listen -ErrorAction SilentlyContinue | Where-Object { $_.LocalPort -eq $port }
    foreach ($l in $listeners) {
        $proc = Get-Process -Id $l.OwningProcess -ErrorAction SilentlyContinue
        if ($proc) {
            Write-Host "Stopping $($proc.ProcessName) (PID $($proc.Id)) on port $port..."
            Stop-Process -Id $proc.Id -Force
        }
    }
}
