# Seeds the HR / workforce workspace for the demo hospital through the public API.
#
#   pwsh scripts/seed-hr.ps1                 # app on :8080
#   pwsh scripts/seed-hr.ps1 -Base http://host:8080
#
# Safe to re-run: duplicate roster weeks and shifts are skipped by the API and ignored here.
# Requires employees to exist (run scripts/seed-demo-users.ps1 first).

param(
  [string]$Base = 'http://localhost:8080'
)

$ErrorActionPreference = 'Stop'
$ApiBase = "$Base/api/v1"

function Api($method, $path, $body, $token) {
  $headers = @{}
  if ($token) { $headers['Authorization'] = "Bearer $token" }
  try {
    $params = @{ Method = $method; Uri = "$ApiBase$path"; Headers = $headers; TimeoutSec = 120 }
    if ($null -ne $body) {
      $params['ContentType'] = 'application/json'
      $params['Body'] = ($body | ConvertTo-Json -Depth 8 -Compress)
    }
    return Invoke-RestMethod @params
  } catch {
    return $null
  }
}

$hr = Api POST '/auth/login' @{ username = 'hr@demo.squamed.local'; password = 'Demo@12345' } $null
if (-not $hr -or -not $hr.data.accessToken) {
  $hr = Api POST '/auth/login' @{ username = 'admin@squamed.local'; password = 'Admin@12345' } $null
}
if (-not $hr -or -not $hr.data.accessToken) { throw "Cannot log in as hr@demo.squamed.local or admin - is the app running on $Base?" }
$token = $hr.data.accessToken

$employees = (Api GET '/hr/employees' $null $token).data
if (-not $employees -or $employees.Count -eq 0) {
  throw 'No employees found - run scripts/seed-demo-users.ps1 first.'
}

$today = Get-Date
$offset = if ($today.DayOfWeek.value__ -eq 0) { -6 } else { 1 - $today.DayOfWeek.value__ }
$weekStart = $today.AddDays($offset).ToString('yyyy-MM-dd')

$rosters = (Api GET '/hr/rosters' $null $token).data
$roster = $rosters | Where-Object { $_.weekStart -eq $weekStart -and $null -eq $_.wardId } | Select-Object -First 1
if (-not $roster) {
  $created = Api POST '/hr/rosters' @{ weekStart = $weekStart } $token
  $roster = $created.data
}
if (-not $roster) { throw 'Could not create or find the current week roster.' }

$shiftCodes = @('EARLY', 'LATE', 'NIGHT')
$assigned = 0
$index = 0
foreach ($employee in ($employees | Select-Object -First 8)) {
  $shiftDate = ([datetime]$weekStart).AddDays($index % 5).ToString('yyyy-MM-dd')
  $shift = @{
    employeeId = $employee.id
    shiftDate  = $shiftDate
    shiftCode  = $shiftCodes[$index % 3]
    role       = if ($employee.designation) { $employee.designation } else { 'STAFF' }
  }
  $saved = Api POST "/hr/rosters/$($roster.id)/shifts" $shift $token
  if ($saved) { $assigned++ }
  $index++
}

$first = $employees[0]
$leave = Api POST '/hr/leave' @{
  employeeId = $first.id
  leaveType  = 'CASUAL'
  fromDate   = $today.AddDays(14).ToString('yyyy-MM-dd')
  toDate     = $today.AddDays(15).ToString('yyyy-MM-dd')
  reason     = 'Seeded demo leave request'
} $token

$credential = Api POST '/hr/credentials' @{
  employeeId     = $first.id
  credentialType = 'MEDICAL_REGISTRATION'
  identifier     = if ($first.licenseNumber) { $first.licenseNumber } else { 'REG-DEMO-001' }
  expiresOn      = $today.AddDays(20).ToString('yyyy-MM-dd')
} $token

Api POST '/hr/credentials/scan' @{} $token | Out-Null

Write-Output "Seeded roster $weekStart ($($roster.id)) with $assigned shifts; leave request: $([bool]$leave); credential: $([bool]$credential)."
