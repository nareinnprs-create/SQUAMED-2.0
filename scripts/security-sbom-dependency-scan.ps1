param(
  [string]$Root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path,
  [string]$ReportDir = (Join-Path $PSScriptRoot '..\reports\security'),
  [switch]$FailOnCritical,
  [switch]$RunGradleCheck,
  [switch]$RunContainerScan
)
$ErrorActionPreference = 'Stop'
New-Item -ItemType Directory -Force -Path $ReportDir | Out-Null
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$sbomPath = Join-Path $ReportDir "sbom-$stamp.json"
$auditPath = Join-Path $ReportDir "npm-audit-$stamp.json"
$gradlePath = Join-Path $ReportDir "gradle-dependencies-$stamp.txt"
$containerPath = Join-Path $ReportDir "container-scan-$stamp.txt"
$tools = @{}
$notes = @()

function Has-Tool($name) { return [bool](Get-Command $name -ErrorAction SilentlyContinue) }

# CycloneDX SBOM
$cyclonedx = Has-Tool 'cyclonedx-npm'
if (-not $cyclonedx) {
  $npx = Has-Tool 'npx'
  if ($npx) {
    try {
      & npx --yes @cyclonedx/cyclonedx-npm --output-file $sbomPath --output-format JSON --package-lock-only (Join-Path $Root 'package-lock.json') 2>$null | Out-Null
      $cyclonedx = Test-Path $sbomPath
    } catch { $cyclonedx = $false }
  }
}
$tools['cyclonedx-npm'] = $cyclonedx
if (-not $cyclonedx -and (Test-Path (Join-Path $Root 'package-lock.json'))) {
  # Fallback minimal CycloneDX 1.5 component inventory from package-lock v3.
  $lock = Get-Content (Join-Path $Root 'package-lock.json') -Raw | ConvertFrom-Json
  $components = @()
  if ($lock.packages) {
    foreach ($prop in $lock.packages.PSObject.Properties) {
      if ($prop.Name -like 'node_modules/*' -and $prop.Value.version) {
        $components += [ordered]@{ type = 'library'; name = $prop.Name.Substring('node_modules/'.Length); version = $prop.Value.version; purl = "pkg:npm/$($prop.Name.Substring('node_modules/'.Length))@$($prop.Value.version)" }
      }
    }
  }
  $sbom = [ordered]@{
    bomFormat = 'CycloneDX'; specVersion = '1.5'; version = 1
    metadata = [ordered]@{ timestamp = (Get-Date).ToString('o'); tools = @(@{ name = 'squamed-fallback-sbom' }) }
    components = $components
  }
  $sbom | ConvertTo-Json -Depth 6 | Set-Content -Path $sbomPath -Encoding UTF8
  $notes += 'CycloneDX CLI unavailable; generated minimal CycloneDX 1.5 inventory from package-lock.json.'
}
$tools['fallback-sbom'] = (Test-Path $sbomPath)

# npm audit
if (Has-Tool 'npm') {
  Push-Location $Root
  try {
    & npm audit --json --omit=dev 2>$null | Set-Content -Path $auditPath -Encoding UTF8
    $tools['npm-audit'] = $true
  } catch {
    $notes += "npm audit failed: $($_.Exception.Message)"
  } finally {
    Pop-Location
  }
}
$critical = 0
$high = 0
if (Test-Path $auditPath) {
  try {
    $audit = Get-Content $auditPath -Raw | ConvertFrom-Json
    if ($audit.metadata.vulnerabilities) {
      $critical = [int]$audit.metadata.vulnerabilities.critical
      $high = [int]$audit.metadata.vulnerabilities.high
    }
  } catch { $notes += 'npm audit output was not valid JSON.' }
}

# Gradle dependency inventory (does not run a full build)
if (Test-Path (Join-Path $Root 'backend\squamed-core\gradlew.bat')) {
  $tools['gradle'] = $true
  if ($RunGradleCheck) {
    try {
      Push-Location (Join-Path $Root 'backend\squamed-core')
      & .\gradlew.bat dependencies --configuration runtimeClasspath 2>$null | Set-Content -Path $gradlePath -Encoding UTF8
      Pop-Location
      $tools['gradle-dependencies'] = $true
    } catch {
      Pop-Location -ErrorAction SilentlyContinue
      $notes += "Gradle dependency report failed: $($_.Exception.Message)"
    }
  } else {
    $notes += 'Gradle dependency tree not executed (pass -RunGradleCheck). Run OWASP dependency-check or Trivy in CI for CVE scanning.'
  }
}

# Container scan if requested and Trivy is available
$trivy = Has-Tool 'trivy'
$tools['trivy'] = $trivy
if ($RunContainerScan) {
  if ($trivy) {
    try {
      & trivy image --severity HIGH,CRITICAL --no-progress (Join-Path $Root 'Dockerfile.api') 2>$null | Set-Content -Path $containerPath -Encoding UTF8
      $notes += 'Trivy container scan executed.'
    } catch { $notes += "Trivy scan failed: $($_.Exception.Message)" }
  } else {
    $notes += 'Trivy not installed; container scan skipped (install trivy or run in CI).'
  }
}

$summary = [pscustomobject]@{
  generatedAt = (Get-Date).ToString('o')
  root = $Root
  tools = $tools
  sbomPath = $sbomPath
  npmAuditCritical = $critical
  npmAuditHigh = $high
  notes = $notes
}
$summary | ConvertTo-Json -Depth 6 | Set-Content -Path (Join-Path $ReportDir "sbom-summary-$stamp.json") -Encoding UTF8
Write-Output "SBOM: $sbomPath"
Write-Output "npm audit critical=$critical high=$high"
$notes | ForEach-Object { Write-Output "Note: $_" }
if ($FailOnCritical -and $critical -gt 0) { exit 1 }
exit 0
