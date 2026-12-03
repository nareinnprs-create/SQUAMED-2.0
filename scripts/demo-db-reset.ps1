# Recreates the demo database from the migrations, so a demo never shows test junk
# (the integration suite leaves thousands of hospitals and patients behind in the dev database).
#
#   pwsh scripts/demo-db-reset.ps1            # stop the API first
#
# Then: start the API (Flyway migrates and the dev bootstrap creates admin@squamed.local), and run
#   pwsh scripts/seed-demo-users.ps1
#   pwsh scripts/seed-demo-data.ps1

param(
  [string]$Container = 'squamed-postgres',
  [string]$Database = 'squamed',
  [string]$DbUser = 'squamed',
  [switch]$Force
)

$ErrorActionPreference = 'Stop'

$listening = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue
if ($listening -and -not $Force) {
  throw 'The API is still listening on :8080. Stop it first (a live connection blocks the drop), or pass -Force.'
}

Write-Output "Dropping and recreating database '$Database' in container '$Container'…"
docker exec $Container psql -U $DbUser -d postgres -v ON_ERROR_STOP=1 -c "select pg_terminate_backend(pid) from pg_stat_activity where datname = '$Database' and pid <> pg_backend_pid();" | Out-Null
docker exec $Container psql -U $DbUser -d postgres -v ON_ERROR_STOP=1 -c "drop database if exists `"$Database`";" | Out-Null
docker exec $Container psql -U $DbUser -d postgres -v ON_ERROR_STOP=1 -c "create database `"$Database`" owner $DbUser;" | Out-Null

$tables = docker exec $Container psql -U $DbUser -d $Database -t -c "select count(*) from information_schema.tables where table_schema not in ('pg_catalog','information_schema');"
Write-Output "Database '$Database' is empty ($($tables.Trim()) application tables)."
Write-Output 'Next: start the API, then run scripts/seed-demo-users.ps1 and scripts/seed-demo-data.ps1.'
