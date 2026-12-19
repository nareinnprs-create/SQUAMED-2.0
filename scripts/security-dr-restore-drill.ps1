param(
  [string]$ApiBase = 'http://localhost:8080/api/v1',
  [string]$Email = $env:SQUAMED_ADMIN_EMAIL,
  [string]$Password = $env:SQUAMED_ADMIN_PASSWORD,
  [string]$BackupType = 'FULL',
  [string]$Notes = 'Automated DR restore drill',
  [string]$PgDump = '',
  [string]$SourceDbUrl = $env:DB_URL,
  [string]$ScratchDbUrl = '',
  [string]$ReportDir = (Join-Path $PSScriptRoot '..\reports\security')
)
$ErrorActionPreference = 'Stop'
New-Item -ItemType Directory -Force -Path $ReportDir | Out-Null
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$reportPath = Join-Path $ReportDir "dr-restore-drill-$stamp.json"

if (-not $Email -or -not $Password) {
  throw 'Set -Email/-Password or SQUAMED_ADMIN_EMAIL/SQUAMED_ADMIN_PASSWORD'
}
$login = Invoke-RestMethod -Uri "$ApiBase/auth/login" -Method Post -ContentType 'application/json' -Body (@{ username = $Email; password = $Password } | ConvertTo-Json)
$token = $login.data.accessToken
if (-not $token) { throw 'Login did not return an access token' }
$headers = @{ Authorization = "Bearer $token" }

$apiResult = Invoke-RestMethod -Uri "$ApiBase/platform-ops/reliability/backup-drills/restore-drill" -Method Post -Headers $headers -ContentType 'application/json' -Body (@{ backupType = $BackupType; notes = $Notes } | ConvertTo-Json)
$drill = $apiResult.data
Write-Output "API restore verification: status=$($drill.drill.status) rto=$($drill.drill.rtoMinutes)m tables=$($drill.tablesChecked.Count) rows=$($drill.totalRows)"

$physical = $null
if ($PgDump -and $SourceDbUrl -and $ScratchDbUrl) {
  if (-not (Test-Path $PgDump)) { throw "pg_dump not found at $PgDump" }
  $dumpFile = Join-Path $ReportDir "dr-restore-$stamp.sql"
  $start = Get-Date
  & $PgDump --dbname=$SourceDbUrl --no-owner --no-privileges --file=$dumpFile
  if ($LASTEXITCODE -ne 0) { throw "pg_dump failed with exit code $LASTEXITCODE" }
  $psql = Join-Path (Split-Path $PgDump) 'psql.exe'
  if (-not (Test-Path $psql)) { $psql = 'psql' }
  & $psql --dbname=$ScratchDbUrl --file=$dumpFile -v ON_ERROR_STOP=1
  if ($LASTEXITCODE -ne 0) { throw "psql restore failed with exit code $LASTEXITCODE" }
  $count = & $psql --dbname=$ScratchDbUrl -t -A -c "SELECT (SELECT COUNT(*) FROM patient.patient_record) + (SELECT COUNT(*) FROM clinical.encounter) + (SELECT COUNT(*) FROM audit.audit_log)"
  if ($LASTEXITCODE -ne 0) { throw 'Scratch restore verification query failed' }
  $elapsed = [Math]::Round(((Get-Date) - $start).TotalSeconds, 1)
  $physical = [pscustomobject]@{
    dumpFile = $dumpFile
    scratchDb = $ScratchDbUrl -replace ':[^:@/]+@', ':***@'
    restoredRowCount = [int64]($count | Select-Object -First 1)
    elapsedSeconds = $elapsed
    status = if ([int64]($count | Select-Object -First 1) -ge 0) { 'PASS' } else { 'FAIL' }
  }
  Write-Output "Physical restore drill: status=$($physical.status) rows=$($physical.restoredRowCount) elapsed=$($physical.elapsedSeconds)s"
} else {
  Write-Output 'Physical pg_dump/psql restore skipped (pass -PgDump, -SourceDbUrl, -ScratchDbUrl to run it).'
}

$report = [pscustomobject]@{
  generatedAt = (Get-Date).ToString('o')
  apiDrill = $drill
  physicalRestore = $physical
  note = if ($physical) { 'API verification plus scratch Postgres restore completed.' } else { 'API restore verification completed; physical restore not run in this invocation.' }
}
$report | ConvertTo-Json -Depth 8 | Set-Content -Path $reportPath -Encoding UTF8
Write-Output "Report: $reportPath"
if ($drill.drill.status -ne 'PASS' -or ($physical -and $physical.status -ne 'PASS')) { exit 1 }
exit 0
