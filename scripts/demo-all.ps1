# Runs every chunk-exit demo against a running app and prints one summary.
#
#   pwsh scripts/demo-all.ps1                      # app already on :8080
#   pwsh scripts/demo-all.ps1 -Base http://host:8080
#
# Each demo is the real product doing the work over HTTP - not a mock. Together they walk the whole
# hospital journey: front office -> diagnostics -> billing -> inpatient/surgery -> AI -> enterprise ->
# full depth. Expect ~240 checks and zero failures on a healthy stack.

param(
  [string]$Base = 'http://localhost:8080',
  [switch]$StopOnFirstFailure
)

$ErrorActionPreference = 'Stop'
$demos = @(
  @{ Name = 'Chunk 1 - front office'; File = 'demo-01.12-chunk1-exit.ps1' },
  @{ Name = 'Chunk 2 - diagnostics + pharmacy'; File = 'demo-02.09-chunk2-exit.ps1' },
  @{ Name = 'Chunk 3 - revenue cycle'; File = 'demo-03.07-chunk3-exit.ps1' },
  @{ Name = 'Chunk 4 - inpatient + surgery'; File = 'demo-04.09-chunk4-exit.ps1' },
  @{ Name = 'Chunk 5 - AI + scribe'; File = 'demo-05.08-chunk5-exit.ps1' },
  @{ Name = 'Chunk 6 - enterprise + group'; File = 'demo-06.09-chunk6-exit.ps1' },
  @{ Name = 'Chunk 7 - full depth'; File = 'demo-07.11-chunk7-exit.ps1' }
)

Write-Output "Checking $Base ..."
try {
  $null = Invoke-WebRequest -Uri "$Base/api-docs" -UseBasicParsing -TimeoutSec 10
} catch {
  Write-Error "No app answering on $Base. Start it first (backend\squamed-core: .\gradlew.bat bootRun) or pass -Base."
}

$rows = @()
$totalPass = 0
$totalFail = 0
$started = Get-Date

foreach ($demo in $demos) {
  $script = Join-Path $PSScriptRoot $demo.File
  Write-Output ""
  Write-Output "=== $($demo.Name)  ($($demo.File))"
  $output = & pwsh -NoProfile -File $script -Base $Base 2>&1
  $pass = @($output | Where-Object { "$_" -match '^PASS ' }).Count
  $fail = @($output | Where-Object { "$_" -match '^FAIL ' })
  $totalPass += $pass
  $totalFail += $fail.Count
  $rows += [pscustomobject]@{ Demo = $demo.Name; Pass = $pass; Fail = $fail.Count }
  if ($fail.Count -gt 0) {
    $fail | ForEach-Object { Write-Output "  $_" }
    if ($StopOnFirstFailure) { break }
  }
}

$elapsed = (Get-Date) - $started
Write-Output ""
Write-Output "================================================================"
$rows | Format-Table -AutoSize | Out-String | Write-Output
Write-Output ("TOTAL: {0} checks, {1} passed, {2} failed, {3:mm\:ss}" -f ($totalPass + $totalFail), $totalPass, $totalFail, $elapsed)
if ($totalFail -gt 0) { exit 1 }
Write-Output "All demos green."
