param(
  [string]$Root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path,
  [string]$ReportDir = (Join-Path $PSScriptRoot '..\reports\security'),
  [switch]$FailOnFindings
)
$ErrorActionPreference = 'Stop'
New-Item -ItemType Directory -Force -Path $ReportDir | Out-Null
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$report = Join-Path $ReportDir "sast-$stamp.json"
$findings = @()
$tools = @{}

function Add-Finding($rule, $file, $line, $severity, $message) {
  $script:findings += [pscustomobject]@{ rule = $rule; file = $file; line = $line; severity = $severity; message = $message }
}

# Optional Semgrep / gitleaks if installed.
foreach ($tool in @('semgrep', 'gitleaks')) {
  $cmd = Get-Command $tool -ErrorAction SilentlyContinue
  $tools[$tool] = [bool]$cmd
  if ($cmd) {
    $out = Join-Path $ReportDir "$tool-$stamp.json"
    try {
      if ($tool -eq 'semgrep') {
        & $cmd.Source scan --config auto --json --output $out $Root 2>$null | Out-Null
      } else {
        & $cmd.Source detect --source $Root --report-format json --report-path $out 2>$null | Out-Null
      }
      if (Test-Path $out) {
        $parsed = Get-Content $out -Raw | ConvertFrom-Json
        $count = 0
        if ($tool -eq 'semgrep' -and $parsed.results) { $count = @($parsed.results).Count }
        if ($tool -eq 'gitleaks' -and $parsed) { $count = @($parsed).Count }
        Add-Finding "TOOL:$tool" $out 0 'INFO' "External $tool completed with $count raw result(s)"
      }
    } catch {
      Add-Finding "TOOL:$tool" $out 0 'LOW' "External $tool failed: $($_.Exception.Message)"
    }
  }
}

# Built-in high-signal regex scan (works without external tools).
$patterns = @(
  @{ rule = 'HARDCODED_SECRET'; severity = 'HIGH'; regex = '(?i)(password|passwd|secret|api[_-]?key|token)\s*[:=]\s*["''][^"''\s]{8,}["'']'; exclude = '(?i)(example|placeholder|change-me|demo|test|dev-only|\$\{)' },
  @{ rule = 'PRIVATE_KEY'; severity = 'CRITICAL'; regex = '-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----'; exclude = 'docs/' },
  @{ rule = 'AWS_ACCESS_KEY'; severity = 'CRITICAL'; regex = 'AKIA[0-9A-Z]{16}'; exclude = 'node_modules' },
  @{ rule = 'SQL_CONCAT'; severity = 'MEDIUM'; regex = '(?i)(createNativeQuery|executeQuery|jdbcTemplate\.query|jdbc\.query)\s*\(\s*"[^"]*"\s*\+'; exclude = '(?i)allowed|table\.name|scopeSql' },
  @{ rule = 'DISABLED_TLS_VERIFY'; severity = 'HIGH'; regex = '(?i)(TrustAllCerts|ALLOW_ALL_HOSTNAME|InsecureTrustManager|trustAll)'; exclude = '' }
)
$extensions = @('*.kt', '*.kts', '*.ts', '*.tsx', '*.js', '*.mjs', '*.yml', '*.yaml', '*.properties', '*.env*', '*.ps1')
$excludeDirs = @('node_modules', '.git', 'build', 'dist', '.next', '.gradle', '.turbo')
$files = Get-ChildItem -Path $Root -Recurse -File -Include $extensions -ErrorAction SilentlyContinue |
  Where-Object { $full = $_.FullName; -not ($excludeDirs | Where-Object { $full -match "[\\/]$_\b" }) }
$scanned = 0
foreach ($file in $files) {
  $scanned++
  $lines = Get-Content $file.FullName -ErrorAction SilentlyContinue
  for ($i = 0; $i -lt $lines.Count; $i++) {
    $line = $lines[$i]
    foreach ($p in $patterns) {
      if ($line -match $p.regex) {
        if ($p.exclude -and ($line -match $p.exclude -or $file.FullName -match $p.exclude)) { continue }
        Add-Finding $p.rule $file.FullName ($i + 1) $p.severity ($line.Trim().Substring(0, [Math]::Min(160, $line.Trim().Length)))
      }
    }
  }
}

$summary = [pscustomobject]@{
  generatedAt = (Get-Date).ToString('o')
  root = $Root
  filesScanned = $scanned
  tools = $tools
  findingsCount = $findings.Count
  severityCounts = ($findings | Group-Object severity | ForEach-Object { @{ $_.Name = $_.Count } })
  findings = $findings
  note = 'Built-in regex SAST runs always; install semgrep/gitleaks for deeper coverage.'
}
$summary | ConvertTo-Json -Depth 6 | Set-Content -Path $report -Encoding UTF8
Write-Output "SAST report: $report"
Write-Output "Files scanned: $scanned; findings: $($findings.Count)"
$findings | Group-Object severity | ForEach-Object { Write-Output "  $($_.Name): $($_.Count)" }
if ($FailOnFindings -and ($findings | Where-Object { $_.severity -in @('CRITICAL', 'HIGH') })) { exit 1 }
exit 0
