# Export PostgreSQL database from Docker to a SQL file
# Usage: .\scripts\export-database.ps1

$timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
$outputFile = "database-export-$timestamp.sql"

Write-Host "Exporting utility_billing database to $outputFile ..."

docker exec utility-billing-db pg_dump -U postgres -d utility_billing --clean --if-exists > $outputFile

if ($LASTEXITCODE -eq 0) {
    Write-Host "Export complete: $outputFile"
} else {
    Write-Host "Export failed. Is Docker running with container utility-billing-db?"
    exit 1
}
