param(
  [Parameter(Mandatory = $true)][string]$TargetUrl,
  [string]$ReportDir = (Join-Path $PSScriptRoot '..\reports\security'),
  [string]$BearerToken = '',
  [switch]$Active,
  [switch]$FailOnFindings
)
$ErrorActionPreference = 'Stop'
New-Item -ItemType Directory -Force -Path $ReportDir | Out-Null
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$report = Join-Path $ReportDir "dast-$stamp.json"
$findings = @()
$base = $TargetUrl.TrimEnd('/')

function Add-Finding($name, $severity, $detail) {
  $script:findings += [pscustomobject]@{ name = $name; severity = $severity; detail = $detail }
}

# ZAP CLI / docker if available.
$zapCli = Get-Command zap-baseline.py -ErrorAction SilentlyContinue
$zapDocker = $null
if (-not $zapCli) {
  $docker = Get-Command docker -ErrorAction SilentlyContinue
  if ($docker) {
    try { & $docker.Source info *> $null; if ($LASTEXITCODE -eq 0) { $zapDocker = $docker.Source } } catch { }
  }
}
$zapRan = $false
if ($zapCli) {
  $zapReport = Join-Path $ReportDir "zap-baseline-$stamp.html"
  & $zapCli.Source -t $base -r $zapReport 2>$null | Out-Null
  $zapRan = Test-Path $zapReport
  Add-Finding 'ZAP_BASELINE' 'INFO' "OWASP ZAP baseline executed; report: $zapReport"
} elseif ($zapDocker) {
  $zapReport = Join-Path $ReportDir "zap-baseline-$stamp.html"
  & $zapDocker run --rm -v "${ReportDir}:/zap/wrk/:rw" ghcr.io/zaproxy/zaproxy:stable zap-baseline.py -t $base -r "zap-baseline-$stamp.html" 2>$null | Out-Null
  $zapRan = Test-Path $zapReport
  Add-Finding 'ZAP_BASELINE' 'INFO' "OWASP ZAP docker baseline executed; report: $zapReport"
}

# Built-in HTTP security smoke probes (always run; useful when ZAP is unavailable).
try {
  $health = Invoke-WebRequest -Uri "$base/health" -Method Get -TimeoutSec 15 -SkipHttpErrorCheck
  if ($health.StatusCode -ne 200) { Add-Finding 'HEALTH_ENDPOINT' 'HIGH' "GET /health returned HTTP $($health.StatusCode)" }
  else { Add-Finding 'HEALTH_ENDPOINT' 'INFO' 'GET /health -> 200' }
} catch {
  Add-Finding 'TARGET_UNREACHABLE' 'HIGH' "Target unreachable: $($_.Exception.Message)"
}

try {
  $unauth = Invoke-WebRequest -Uri "$base/api/v1/auth/me" -Method Get -TimeoutSec 15 -SkipHttpErrorCheck
  if ($unauth.StatusCode -eq 200) { Add-Finding 'UNAUTHENTICATED_API' 'CRITICAL' 'GET /api/v1/auth/me returned 200 without a token' }
  else { Add-Finding 'UNAUTHENTICATED_API' 'INFO' "Unauthenticated /auth/me correctly returned $($unauth.StatusCode)" }
} catch {
  Add-Finding 'UNAUTHENTICATED_API' 'LOW' "Probe failed: $($_.Exception.Message)"
}

try {
  $headers = @{}
  if ($BearerToken) { $headers['Authorization'] = "Bearer $BearerToken" }
  $probePaths = @('/api/v1/health', '/actuator/prometheus', '/api/v1/integration-hub/health', '/api/v1/platform-ops/security/tenant-isolation-suite')
  foreach ($path in $probePaths) {
    $resp = Invoke-WebRequest -Uri "$base$path" -Method Get -Headers $headers -TimeoutSec 15 -SkipHttpErrorCheck
    if ($path -eq '/actuator/prometheus' -and $resp.StatusCode -eq 200) {
      Add-Finding 'ACTUATOR_EXPOSURE' 'LOW' 'Prometheus scrape is reachable; ensure management plane is not public if not intended'
    }
    if ($path -like '*tenant-isolation*' -and $resp.StatusCode -eq 200) {
      $parsed = $resp.Content | ConvertFrom-Json
      $verdict = $parsed.data.verdict
      if ($verdict -ne 'PASS') { Add-Finding 'TENANT_ISOLATION' 'HIGH' "Tenant isolation verdict: $verdict" }
      else { Add-Finding 'TENANT_ISOLATION' 'INFO' 'Tenant isolation suite PASS' }
    }
  }
  $secHeaders = $resp.Headers.Keys | Where-Object { $_ -match '(?i)x-content-type-options|x-frame-options|content-security-policy|strict-transport-security' }
  if (-not $secHeaders) { Add-Finding 'SECURITY_HEADERS' 'MEDIUM' 'No common security headers observed on API responses' }
} catch {
  Add-Finding 'AUTH_PROBE' 'LOW' "Authenticated probe failed: $($_.Exception.Message)"
}

if ($Active) {
  Add-Finding 'ACTIVE_SCAN' 'INFO' 'Active scan requested: run ZAP active scan (zap-full-scan.py) against staging only with written approval.'
}

$summary = [pscustomobject]@{
  generatedAt = (Get-Date).ToString('o')
  target = $base
  zapRan = $zapRan
  activeRequested = [bool]$Active
  findingsCount = $findings.Count
  findings = $findings
  note = 'When ZAP is not installed the script runs built-in HTTP security probes and records that limit.'
}
$summary | ConvertTo-Json -Depth 6 | Set-Content -Path $report -Encoding UTF8
Write-Output "DAST report: $report"
Write-Output "Findings: $($findings.Count); ZAP ran: $zapRan"
if ($FailOnFindings -and ($findings | Where-Object { $_.severity -in @('CRITICAL', 'HIGH') })) { exit 1 }
exit 0
