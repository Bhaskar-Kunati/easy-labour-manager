param (
    [Parameter(Mandatory=$true)]
    [ValidateSet("auth-service", "user-service", "catalog-service", "booking-service", "tracking-service", "payment-service", "notification-service", "review-service", "wallet-service", "admin-service", "api-gateway")]
    [string]$ServiceName
)

Write-Host "Starting $ServiceName with dev profile and 256MB memory limit..." -ForegroundColor Green

# Kill any existing instance of this specific service to prevent port conflicts
$portMap = @{
    "api-gateway" = 8080
    "auth-service" = 8081
    "user-service" = 8082
    "booking-service" = 8083
    "tracking-service" = 8084
    "payment-service" = 8085
    "notification-service" = 8086
    "review-service" = 8087
    "catalog-service" = 8088
    "wallet-service" = 8089
    "admin-service" = 8090
}

$port = $portMap[$ServiceName]
$proc = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess -First 1
if ($proc) {
    Write-Host "Stopping existing process on port $port (PID: $proc)..." -ForegroundColor Yellow
    Stop-Process -Id $proc -Force -ErrorAction SilentlyContinue
}

$backendDir = Join-Path $PSScriptRoot "backend-microservices"
$command = "Set-Location '$backendDir'; `$env:JAVA_OPTS='-Xms128m -Xmx256m'; `$env:JAVA_TOOL_OPTIONS='-Xms128m -Xmx256m'; .\gradlew.bat :$($ServiceName):bootRun --args='--spring.profiles.active=dev --server.port=$port'"

Start-Process powershell -ArgumentList "-NoExit", "-Command", "$command"

Write-Host "$ServiceName is starting in a new window on port $port (profile: dev)." -ForegroundColor Yellow
