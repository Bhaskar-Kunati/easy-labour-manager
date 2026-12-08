<#
.SYNOPSIS
    Provisions and verifies the eight dedicated PostgreSQL databases for EasyTechnician microservices.
.DESCRIPTION
    Idempotently checks and creates eta_*_db databases on PostgreSQL (port 5433).
    Enforces ownership by el_user, verifies schema privileges, and stops safely on any violation.
    Leaves el_db and trackingdb completely untouched.
.NOTES
    Authentication: Requires preconfigured noninteractive PostgreSQL authentication (such as PGPASSWORD environment variable or .pgpass file) since -w is enforced.
    AppUser: Hardcoded/restricted to 'el_user'.
#>

[CmdletBinding()]
param (
    [string]$HostName = "127.0.0.1",
    [string]$Port = "5433",
    [string]$SuperUser = "postgres",
    [Parameter()]
    [ValidateSet("el_user")]
    [string]$AppUser = "el_user"
)

# Strict error handling and output control
$ErrorActionPreference = "Stop"

# Strict fixed allowlist of approved databases (exactly eight)
$AllowedDatabases = @(
    "eta_auth_db",
    "eta_user_db",
    "eta_booking_db",
    "eta_catalog_db",
    "eta_payment_db",
    "eta_notification_db",
    "eta_review_db",
    "eta_wallet_db"
)

Write-Host "=== EasyTechnician Database Provisioning Started ===" -ForegroundColor Cyan
Write-Host "Target Host: $HostName`:$Port" -ForegroundColor DarkCyan
Write-Host "Application User: $AppUser (Restricted)" -ForegroundColor DarkCyan
Write-Host "Authentication Mode: Non-interactive (-w enforced)" -ForegroundColor DarkCyan

$successList = @()
$failureList = @()
$remediationList = @()

foreach ($db in $AllowedDatabases) {
    Write-Host "`n----------------------------------------" -ForegroundColor DarkGray
    Write-Host "Inspecting database: $db..." -ForegroundColor Yellow

    # Defense-in-depth allowlist check
    if ($AllowedDatabases -notcontains $db) {
        Write-Warning "CRITICAL: Database '$db' is not in the approved allowlist! Skipping."
        $failureList += $db
        continue
    }

    try {
        # 1. Check existing database owner
        $ownerQuery = "SELECT rolname FROM pg_database JOIN pg_roles ON pg_database.datdba = pg_roles.oid WHERE datname = '$db';"
        
        $psqlOutput = & psql -X -w --set ON_ERROR_STOP=1 -h $HostName -p $Port -U $SuperUser -d postgres -t -A -c "$ownerQuery" 2>&1
        $exitCode = $LASTEXITCODE
        $existingOwner = if ($exitCode -eq 0) { ($psqlOutput -join "`n").Trim() } else { "" }

        if ($exitCode -ne 0) {
            throw "Failed to query PostgreSQL for database '$db'. Exit code: $exitCode. Output: $($psqlOutput -join ' ') . Check authentication and connectivity."
        }

        $isNewDatabase = $false

        if ([string]::IsNullOrEmpty($existingOwner)) {
            Write-Host "Database '$db' does not exist. Creating..." -ForegroundColor Green
            
            $createSql = 'CREATE DATABASE "{0}" OWNER "{1}";' -f $db, $AppUser
            $createOutput = & psql -X -w --set ON_ERROR_STOP=1 -h $HostName -p $Port -U $SuperUser -d postgres -c "$createSql" 2>&1
            if ($LASTEXITCODE -ne 0) {
                throw "Failed to create database '$db'. Output: $($createOutput -join ' ')"
            }
            
            Write-Host "Database '$db' created successfully with owner '$AppUser'." -ForegroundColor Green
            $isNewDatabase = $true
        } else {
            Write-Host "Database '$db' already exists (Owner: $existingOwner)." -ForegroundColor Cyan
            
            if ($existingOwner -ne $AppUser) {
                throw "FATAL: Database '$db' exists but is owned by '$existingOwner' instead of required owner '$AppUser'. Never change ownership of existing databases automatically."
            }
            
            Write-Host "Existing database '$db' owned correctly by '$AppUser'. Never drop/recreate." -ForegroundColor Cyan
        }

        # 2. Configure or Inspect Privileges
        if ($isNewDatabase) {
            Write-Host "Configuring CONNECT and public schema privileges for '$AppUser' on '$db'..." -ForegroundColor DarkCyan
            $grantSql = 'GRANT CONNECT ON DATABASE "{0}" TO "{1}"; GRANT USAGE, CREATE ON SCHEMA public TO "{1}";' -f $db, $AppUser
            $grantOutput = & psql -X -w --set ON_ERROR_STOP=1 -h $HostName -p $Port -U $SuperUser -d "$db" -c "$grantSql" 2>&1
            if ($LASTEXITCODE -ne 0) {
                throw "Failed to grant privileges on newly created database '$db'. Output: $($grantOutput -join ' ')"
            }
            Write-Host "Privileges configured successfully for '$db'." -ForegroundColor Green
        } else {
            Write-Host "Inspecting privileges for existing database '$db'..." -ForegroundColor DarkCyan
            $privQuery = "SELECT has_database_privilege('$AppUser', '$db', 'CONNECT') AS can_connect, has_schema_privilege('$AppUser', 'public', 'USAGE') AS can_usage, has_schema_privilege('$AppUser', 'public', 'CREATE') AS can_create;"
            
            $privOutput = & psql -X -w --set ON_ERROR_STOP=1 -h $HostName -p $Port -U $SuperUser -t -A -F '|' -d "$db" -c "$privQuery" 2>&1
            $privExitCode = $LASTEXITCODE
            $privResult = if ($privExitCode -eq 0) { ($privOutput -join "`n").Trim() } else { "" }

            if ($privExitCode -ne 0) {
                throw "Failed to inspect privileges for existing database '$db'. Output: $($privOutput -join ' ')"
            }

            $parts = $privResult.Split('|')
            if ($parts.Length -eq 3) {
                $canConnect = $parts[0].Trim() -eq 't'
                $canUsage = $parts[1].Trim() -eq 't'
                $canCreate = $parts[2].Trim() -eq 't'

                Write-Host "Permission status for '$db' -> CONNECT: $canConnect, USAGE: $canUsage, CREATE: $canCreate" -ForegroundColor DarkCyan

                if (-not $canConnect -or -not $canUsage -or -not $canCreate) {
                    $remediationMsg = 'Manual remediation required for "{0}": GRANT CONNECT ON DATABASE "{0}" TO "{1}"; GRANT USAGE, CREATE ON SCHEMA public TO "{1}";' -f $db, $AppUser
                    Write-Warning $remediationMsg
                    $remediationList += [PSCustomObject]@{ Database = $db; Remedy = $remediationMsg }
                    throw "Existing database '$db' is missing required privileges for '$AppUser'."
                }
            } else {
                throw "Failed to parse privilege check output for database '$db': '$privResult'"
            }
        }

        $successList += $db

    } catch {
        Write-Warning "Error processing database '$db': $_"
        if ($failureList -notcontains $db) {
            $failureList += $db
        }
    }
}

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "=== Final Verification as '$AppUser' ===" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

$verificationFailures = 0

foreach ($db in $AllowedDatabases) {
    if ($successList -contains $db) {
        Write-Host "`nVerifying connection, ownership, and permissions for: $db" -ForegroundColor Yellow
        
        $verifyQuery = "SELECT current_database() AS connected_db, current_user AS connected_user, (SELECT rolname FROM pg_database JOIN pg_roles ON pg_database.datdba = pg_roles.oid WHERE datname = current_database()) AS db_owner, has_database_privilege(current_user, current_database(), 'CONNECT') AS has_connect, has_schema_privilege(current_user, 'public', 'USAGE') AS has_usage, has_schema_privilege(current_user, 'public', 'CREATE') AS has_create;"
        
        $verifyOutput = & psql -X -w --set ON_ERROR_STOP=1 -h $HostName -p $Port -U "$AppUser" -d "$db" -t -A -F '|' -c "$verifyQuery" 2>&1
        $verifyExitCode = $LASTEXITCODE
        $verifyResult = if ($verifyExitCode -eq 0) { ($verifyOutput -join "`n").Trim() } else { "" }

        if ($verifyExitCode -ne 0) {
            Write-Warning "FAILED: Connection test as '$AppUser' failed for database '$db'. Output: $($verifyOutput -join ' ')"
            $verificationFailures++
            if ($failureList -notcontains $db) { $failureList += $db }
            continue
        }

        $vParts = $verifyResult.Split('|')
        if ($vParts.Length -eq 6) {
            $vDb = $vParts[0].Trim()
            $vUser = $vParts[1].Trim()
            $vOwner = $vParts[2].Trim()
            $vConnect = $vParts[3].Trim() -eq 't'
            $vUsage = $vParts[4].Trim() -eq 't'
            $vCreate = $vParts[5].Trim() -eq 't'

            Write-Host "Connected DB: $vDb | User: $vUser | Owner: $vOwner | CONNECT: $vConnect | USAGE: $vUsage | CREATE: $vCreate" -ForegroundColor DarkCyan

            if ($vDb -ne $db -or $vUser -ne $AppUser -or $vOwner -ne $AppUser -or -not $vConnect -or -not $vUsage -or -not $vCreate) {
                Write-Warning "FAILED: Verification checks did not pass for database '$db' (Expected owner: $AppUser, Got owner: $vOwner)."
                $verificationFailures++
                if ($failureList -notcontains $db) { $failureList += $db }
            } else {
                Write-Host "SUCCESS: $db verified perfectly." -ForegroundColor Green
            }
        } else {
            Write-Warning "FAILED: Could not parse verification result for database '$db': '$verifyResult'"
            $verificationFailures++
            if ($failureList -notcontains $db) { $failureList += $db }
        }
    }
}

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "Provisioning & Verification Summary:" -ForegroundColor Cyan
Write-Host "Successful / Inspected: $($successList.Count) / $($AllowedDatabases.Count)" -ForegroundColor Green

if ($remediationList.Count -gt 0) {
    Write-Host "`nManual Remediation Required:" -ForegroundColor Yellow
    foreach ($item in $remediationList) {
        Write-Host "  - [$($item.Database)]: $($item.Remedy)" -ForegroundColor Yellow
    }
}

if ($failureList.Count -gt 0 -or $verificationFailures -gt 0) {
    Write-Warning "Provisioning completed with errors/failures. Problematic DBs: $($failureList -join ', ')"
    exit 1
} else {
    Write-Host "All eight databases provisioned and verified successfully!" -ForegroundColor Green
    exit 0
}
