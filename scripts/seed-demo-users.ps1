# Seeds one login per department against a running app, so a demo can be shown from each role's own seat.
#
#   pwsh scripts/seed-demo-users.ps1                      # app on :8080
#   pwsh scripts/seed-demo-users.ps1 -Base http://host:8080
#
# Idempotent: an account that already exists is left alone (the login is verified, not recreated).
# The demo hospital is created if absent. Passwords are fixed so the demo sheet stays valid.

param(
  [string]$Base = 'http://localhost:8080',
  [string]$HospitalCode = 'DEMO',
  [string]$HospitalName = 'Squamed Demo Hospital',
  [string]$Password = 'Demo@12345'
)

$ErrorActionPreference = 'Stop'

function Api($method, $path, $body, $token) {
  $headers = @{}
  if ($token) { $headers['Authorization'] = "Bearer $token" }
  try {
    $params = @{ Method = $method; Uri = "$Base$path"; Headers = $headers; TimeoutSec = 120 }
    if ($null -ne $body) {
      $params['ContentType'] = 'application/json'
      $params['Body'] = ($body | ConvertTo-Json -Depth 8 -Compress)
    }
    return Invoke-RestMethod @params
  } catch {
    return $null
  }
}

$admin = (Api POST '/api/v1/auth/login' @{ username = 'admin@squamed.local'; password = 'Admin@12345' } $null)
if (-not $admin) { throw "Cannot log in as admin@squamed.local - is the app running on $Base?" }
$adminToken = $admin.data.accessToken

# --- demo hospital ---------------------------------------------------------
$hospitals = (Api GET '/api/v1/hospital-config/hospitals' $null $adminToken).data
$hospital = $hospitals | Where-Object { $_.code -eq $HospitalCode } | Select-Object -First 1
if (-not $hospital) {
  $hospital = (Api POST '/api/v1/hospital-config/hospitals' @{
      name = $HospitalName; code = $HospitalCode; country = 'Qatar'; currency = 'QAR'; timezone = 'Asia/Qatar'
    } $adminToken).data
  Write-Output "Created hospital $HospitalCode"
} else {
  Write-Output "Hospital $HospitalCode already exists"
}
$hospitalId = $hospital.id

# --- one account per department -------------------------------------------
$accounts = @(
  @{ Local = 'hospital.admin'; Role = 'HOSPITAL_ADMIN'; Name = 'Hana'; Surname = 'Al-Kuwari'; Dept = 'Hospital administration' },
  @{ Local = 'reception'; Role = 'RECEPTIONIST'; Name = 'Rania'; Surname = 'Saleh'; Dept = 'Reception and triage' },
  @{ Local = 'doctor'; Role = 'DOCTOR'; Name = 'Yousef'; Surname = 'Haddad'; Dept = 'Internal medicine' },
  @{ Local = 'surgeon'; Role = 'SURGEON'; Name = 'Omar'; Surname = 'Rashid'; Dept = 'Surgery / OT' },
  @{ Local = 'nurse'; Role = 'NURSE'; Name = 'Layla'; Surname = 'Mansour'; Dept = 'Ward nursing' },
  @{ Local = 'lab'; Role = 'LAB_TECHNICIAN'; Name = 'Tariq'; Surname = 'Aziz'; Dept = 'Laboratory' },
  @{ Local = 'pathologist'; Role = 'PATHOLOGIST'; Name = 'Sana'; Surname = 'Iqbal'; Dept = 'Pathology' },
  @{ Local = 'radiology'; Role = 'RADIOLOGIST'; Name = 'Karim'; Surname = 'Nasser'; Dept = 'Radiology' },
  @{ Local = 'pharmacy'; Role = 'PHARMACIST'; Name = 'Mona'; Surname = 'Fahmy'; Dept = 'Pharmacy' },
  @{ Local = 'billing'; Role = 'BILLING_STAFF'; Name = 'Hind'; Surname = 'Yousef'; Dept = 'Billing' },
  @{ Local = 'finance'; Role = 'FINANCE_MANAGER'; Name = 'Adel'; Surname = 'Khalil'; Dept = 'Finance' },
  @{ Local = 'hr'; Role = 'HR_ADMIN'; Name = 'Noor'; Surname = 'Hassan'; Dept = 'Human resources' },
  @{ Local = 'procurement'; Role = 'PROCUREMENT_OFFICER'; Name = 'Faisal'; Surname = 'Rahman'; Dept = 'Procurement' },
  @{ Local = 'cssd'; Role = 'CSSD_TECHNICIAN'; Name = 'Bilal'; Surname = 'Siddiq'; Dept = 'CSSD / sterile services' },
  @{ Local = 'qms'; Role = 'QMS_OFFICER'; Name = 'Aisha'; Surname = 'Karim'; Dept = 'Quality and safety' },
  @{ Local = 'group.admin'; Role = 'GROUP_ADMIN'; Name = 'Salem'; Surname = 'Al-Marri'; Dept = 'Group administration' },
  @{ Local = 'kiosk'; Role = 'KIOSK'; Name = 'Kiosk'; Surname = 'Device'; Dept = 'Self-service kiosk' }
)

$rows = @()
foreach ($a in $accounts) {
  $email = "$($a.Local)@demo.squamed.local"
  $existing = (Api POST '/api/v1/auth/login' @{ username = $email; password = $Password } $null)
  if ($existing -and $existing.data.status -eq 'SUCCESS') {
    $rows += [pscustomobject]@{ Email = $email; Password = $Password; Role = $a.Role; Department = $a.Dept; State = 'existing' }
    continue
  }
  $created = Api POST '/api/v1/auth/register' @{
    email = $email; password = $Password
    firstName = $a.Name; lastName = $a.Surname
    roles = @($a.Role); hospitalId = $hospitalId
  } $null
  $login = (Api POST '/api/v1/auth/login' @{ username = $email; password = $Password } $null)
  $ok = $login -and $login.data.status -eq 'SUCCESS'
  $rows += [pscustomobject]@{ Email = $email; Password = $Password; Role = $a.Role; Department = $a.Dept; State = if ($ok) { 'created' } else { 'FAILED' } }
}

Write-Output ""
$rows | Format-Table -AutoSize | Out-String | Write-Output
$failed = @($rows | Where-Object { $_.State -eq 'FAILED' })
Write-Output ("Hospital: {0} ({1})" -f $HospitalName, $hospitalId)
Write-Output ("Accounts: {0} ready, {1} failed" -f (@($rows | Where-Object { $_.State -ne 'FAILED' }).Count), $failed.Count)
if ($failed.Count -gt 0) { exit 1 }
