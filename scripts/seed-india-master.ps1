# Links the seeded Indian master-data employees (V297/V298 SQL migrations) to the demo logins
# created by scripts/seed-demo-users.ps1, then prints a verification summary of the seeded master data.
# The catalogs and hospital master data themselves are applied automatically by Flyway (V297, V298);
# this script is the idempotent post-seed pass for employee <-> user links and count verification.
#
#   pwsh scripts/seed-india-master.ps1 -Base http://localhost:8080
#
# Run after scripts/seed-demo-users.ps1 (and optionally after scripts/seed-demo-master.ps1).
# Entrypoint wiring: call this script after seed-demo-users.ps1 / seed-demo-master.ps1 in
# docker/api-entrypoint.sh or scripts/seed-demo-data.ps1 (not edited here by ownership rules).

param(
  [string]$Base = 'http://localhost:8080',
  [string]$AdminEmail = 'admin@squamed.local',
  [string]$AdminPassword = 'Admin@12345'
)

$ErrorActionPreference = 'Stop'
$ApiBase = "$Base/api/v1"
$script:Failures = New-Object System.Collections.Generic.List[string]

function Api($method, $path, $body, $token) {
  $headers = @{}
  if ($token) { $headers['Authorization'] = "Bearer $token" }
  try {
    $params = @{ Method = $method; Uri = "$ApiBase$path"; Headers = $headers; TimeoutSec = 120 }
    if ($null -ne $body) {
      $params['ContentType'] = 'application/json'
      $params['Body'] = ($body | ConvertTo-Json -Depth 10 -Compress)
    }
    $r = Invoke-RestMethod @params
    if ($null -eq $r) { return $null }
    if ($r.PSObject.Properties.Name -contains 'data') { return $r.data }
    return $r
  } catch {
    $status = ''
    try { $status = [int]$_.Exception.Response.StatusCode } catch {}
    $script:Failures.Add("$method $path -> $status $($_.Exception.Message)")
    return $null
  }
}

$login = Api POST '/auth/login' @{ username = $AdminEmail; password = $AdminPassword } $null
if (-not $login -or -not $login.accessToken) { throw "Cannot log in as $AdminEmail - is the app running on $Base?" }
$token = $login.accessToken

$hospitals = @(Api GET '/hospital-config/hospitals' $null $token)
$hospitalByCode = @{}
foreach ($h in $hospitals) { if ($h.code) { $hospitalByCode[$h.code] = $h } }

$directory = @(Api GET '/identity/directory' $null $token)
$userByEmail = @{}
foreach ($u in $directory) { if ($u.email) { $userByEmail[$u.email.ToLower()] = $u.id } }

$demoMap = @(
  'DOC-1|doctor@demo.squamed.local', 'DOC-5|surgeon@demo.squamed.local', 'DOC-9|anaesthetist@demo.squamed.local',
  'DOC-10|radiology@demo.squamed.local', 'DOC-11|pathologist@demo.squamed.local',
  'EXEC-1|ceo@demo.squamed.local', 'EXEC-2|cfo@demo.squamed.local', 'EXEC-3|cmo@demo.squamed.local',
  'EXEC-4|coo@demo.squamed.local', 'EXEC-5|hospital.admin@demo.squamed.local',
  'HR-1|hr@demo.squamed.local', 'PROC-1|procurement@demo.squamed.local', 'CSSD-1|cssd@demo.squamed.local',
  'QA-1|qms@demo.squamed.local', 'TPA-1|tpa@demo.squamed.local', 'MRD-1|mrd@demo.squamed.local',
  'RMO-1|rmo@demo.squamed.local', 'RES-1|resident@demo.squamed.local', 'CONS-1|visiting.consultant@demo.squamed.local',
  'ADM-1|billing@demo.squamed.local', 'ADM-2|admission@demo.squamed.local', 'ADM-3|reception@demo.squamed.local',
  'NUR-1|nurse@demo.squamed.local', 'PHAR-1|pharmacy@demo.squamed.local', 'PHAR-2|pharmacy.assistant@demo.squamed.local',
  'LAB-1|lab@demo.squamed.local', 'LAB-3|phlebotomist@demo.squamed.local', 'RAD-1|radiology.tech@demo.squamed.local',
  'OT-1|ot.technician@demo.squamed.local', 'BME-1|biomedical@demo.squamed.local', 'BLOOD-1|bloodbank@demo.squamed.local',
  'TRANS-1|transplant@demo.squamed.local', 'INF-1|infection.control@demo.squamed.local', 'NABH-1|nabh@demo.squamed.local',
  'DPO-1|dpo@demo.squamed.local', 'THER-1|therapist@demo.squamed.local', 'FIN-1|finance@demo.squamed.local',
  'BILL-1|billing.supervisor@demo.squamed.local', 'CASH-1|cashier@demo.squamed.local', 'COD-1|coder@demo.squamed.local',
  'CC-1|contact.centre@demo.squamed.local', 'PX-1|patient.experience@demo.squamed.local',
  'FAC-1|facilities@demo.squamed.local', 'KIT-1|kitchen@demo.squamed.local', 'IT-1|sysadmin@demo.squamed.local',
  'DEPT-1|dept.admin@demo.squamed.local', 'SEC-1|security@demo.squamed.local', 'EMT-1|ambulance@demo.squamed.local',
  'HK-1|housekeeping@demo.squamed.local'
)
$kochiMap = @(
  'DOC-1|doctor.kochi@demo.squamed.local', 'DOC-10|radiologist.kochi@demo.squamed.local',
  'DOC-11|pathologist.kochi@demo.squamed.local', 'EXEC-2|finance.kochi@demo.squamed.local',
  'ADM-1|reception.kochi@demo.squamed.local', 'NUR-1|nurse.kochi@demo.squamed.local',
  'PHAR-1|pharmacist.kochi@demo.squamed.local', 'LAB-1|lab.kochi@demo.squamed.local',
  'RAD-1|radiology.tech.kochi@demo.squamed.local', 'BILL-1|billing.kochi@demo.squamed.local'
)
$delhiMap = @(
  'DOC-1|doctor.delhi@demo.squamed.local', 'DOC-10|radiologist.delhi@demo.squamed.local',
  'DOC-11|pathologist.delhi@demo.squamed.local', 'EXEC-2|finance.delhi@demo.squamed.local',
  'ADM-1|reception.delhi@demo.squamed.local', 'NUR-1|nurse.delhi@demo.squamed.local',
  'PHAR-1|pharmacist.delhi@demo.squamed.local', 'LAB-1|lab.delhi@demo.squamed.local',
  'RAD-1|radiology.tech.delhi@demo.squamed.local', 'BILL-1|billing.delhi@demo.squamed.local'
)

$linked = 0
$skipped = 0
foreach ($entry in @(
    @{ Code = 'DEMO'; Map = $demoMap },
    @{ Code = 'DEMO-KOCHI'; Map = $kochiMap },
    @{ Code = 'DEMO-DELHI'; Map = $delhiMap })) {
  $hospital = $hospitalByCode[$entry.Code]
  if (-not $hospital) { Write-Output "Hospital $($entry.Code) not found - skipping"; continue }
  $employees = @(Api GET "/master-data/employees?hospitalId=$($hospital.id)&size=500" $null $token)
  $empByCode = @{}
  foreach ($e in $employees) { if ($e.code) { $empByCode[$e.code] = $e } }
  foreach ($pair in $entry.Map) {
    $parts = $pair.Split('|')
    $empCode = $parts[0]; $email = $parts[1].ToLower()
    $emp = $empByCode[$empCode]
    $userId = $userByEmail[$email]
    if (-not $emp -or -not $userId) { $skipped++; continue }
    if ($emp.userId) { $skipped++; continue }
    $linkedEmp = Api POST "/master-data/employees/$($emp.id)/user" @{ userId = $userId } $token
    if ($linkedEmp) { $linked++; $empByCode[$empCode] = $linkedEmp } else { $skipped++ }
  }
}

Write-Output "Employee-user links created: $linked (already linked or missing user: $skipped)"
Write-Output ''
Write-Output 'Indian master data verification (DEMO hospital):'
$demo = $hospitalByCode['DEMO']
if ($demo) {
  $checks = [ordered]@{
    departments = "/hospital-config/hospitals/$($demo.id)/departments"
    specialties = "/hospital-config/hospitals/$($demo.id)/specialties"
    wards = "/hospital-config/hospitals/$($demo.id)/wards"
    rooms = "/hospital-config/hospitals/$($demo.id)/rooms"
    beds = "/hospital-config/hospitals/$($demo.id)/beds"
    employees = "/master-data/employees?hospitalId=$($demo.id)&size=500"
    vendors = "/master-data/vendors?hospitalId=$($demo.id)&size=200"
    equipment = "/master-data/equipment?hospitalId=$($demo.id)&size=200"
    payers = '/insurance/payers'
  }
  foreach ($key in $checks.Keys) {
    $rows = @(Api GET $checks[$key] $null $token)
    Write-Output ("  {0,-12} {1}" -f $key, $rows.Count)
  }
  foreach ($key in @('drugs', 'lab-tests', 'imaging-procedures', 'procedure-codes', 'diagnosis-codes', 'charge-items')) {
    $r = Api GET "/master-data/$key`?size=1" $null $token
    $total = if ($r -and $r.PSObject.Properties.Name -contains 'totalElements') { $r.totalElements } else { 'n/a' }
    Write-Output ("  {0,-18} {1}" -f $key, $total)
  }
  foreach ($key in @('tariffs', 'rate-cards', 'price-lists', 'packages')) {
    $rows = @(Api GET "/billing/$key" $null $token)
    Write-Output ("  {0,-12} {1}" -f $key, $rows.Count)
  }
}
if ($script:Failures.Count -gt 0) {
  Write-Output ''
  Write-Output "Warnings/failures: $($script:Failures.Count)"
  $script:Failures | Select-Object -First 15 | ForEach-Object { Write-Output "  $_" }
}
