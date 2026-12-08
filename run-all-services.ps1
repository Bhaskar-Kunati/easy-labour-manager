# run-all-services.ps1
$services = @(
    @{ Name = "auth-service"; Port = 8081 },
    @{ Name = "user-service"; Port = 8082 },
    @{ Name = "catalog-service"; Port = 8088 },
    @{ Name = "booking-service"; Port = 8083 },
    @{ Name = "tracking-service"; Port = 8084 },
    @{ Name = "payment-service"; Port = 8085 },
    @{ Name = "notification-service"; Port = 8086 },
    @{ Name = "review-service"; Port = 8087 },
    @{ Name = "wallet-service"; Port = 8089 },
    @{ Name = "admin-service"; Port = 8090 },
    @{ Name = "api-gateway"; Port = 8080 }
)

$backendDir = Join-Path $PSScriptRoot "backend-microservices"

Write-Host "Starting all microservices sequentially (profile: dev, JVM: -Xms128m -Xmx256m)..." -ForegroundColor Cyan

foreach ($svc in $services) {
    $service = $svc.Name
    $port = $svc.Port

    $existing = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($existing) {
        Write-Host "$service is already listening on port $port (PID: $($existing.OwningProcess)). Skipping duplicate start." -ForegroundColor Yellow
        continue
    }

    Write-Host "Starting $service on port $port..." -ForegroundColor Green
    $command = "Set-Location '$backendDir'; `$env:JAVA_OPTS='-Xms128m -Xmx256m'; `$env:JAVA_TOOL_OPTIONS='-Xms128m -Xmx256m'; .\gradlew.bat :$($service):bootRun --args='--spring.profiles.active=dev --server.port=$port'"
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "$command"

    # Wait for service port to become ready before starting dependent services (especially api-gateway)
    $deadline = (Get-Date).AddSeconds(90)
    $ready = $false
    while ((Get-Date) -lt $deadline) {
        if (Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue) {
            $ready = $true
            break
        }
        Start-Sleep -Seconds 2
    }

    if ($ready) {
        Write-Host "$service is listening on port $port." -ForegroundColor Cyan
    } else {
        Write-Warning "$service did not open port $port within 90s; continuing."
    }
}

Write-Host "All services startup sequence completed." -ForegroundColor Yellow
Write-Host "Note: Ensure your Databases (Postgres/Mongo) and Kafka are running!" -ForegroundColor Red
