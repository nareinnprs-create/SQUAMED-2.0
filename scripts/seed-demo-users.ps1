# Seeds one login per department against a running app, so a demo can be shown from each role's own seat.
# Also creates the Indian hospital group identity (Squamed Pune / Kochi / Delhi) with INR and Indian
# addresses/contacts so the demo never shows legacy Qatar names or codes.
#
#   pwsh scripts/seed-demo-users.ps1                      # app on :8080
#   pwsh scripts/seed-demo-users.ps1 -Base http://host:8080
#
# Idempotent: an account that already exists is left alone (the login is verified, not recreated).
# Passwords are fixed so the demo sheet stays valid.

param(
  [string]$Base = 'http://localhost:8080',
  [string]$HospitalCode = 'DEMO',
  [string]$HospitalName = 'Squamed Pune Multispecialty Hospital',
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
      $params['Body'] = ($body | ConvertTo-Json -Depth 10 -Compress)
    }
    $r = Invoke-RestMethod @params
    if ($null -eq $r) { return $null }
    if ($r.PSObject.Properties.Name -contains 'data') { return $r.data }
    return $r
  } catch {
    return $null
  }
}

$admin = Api POST '/api/v1/auth/login' @{ username = 'admin@squamed.local'; password = 'Admin@12345' } $null
if (-not $admin) { throw "Cannot log in as admin@squamed.local - is the app running on $Base?" }
$adminToken = $admin.accessToken

# --- Indian hospital group identity ----------------------------------------
$hospitalSpecs = @(
  @{ Key = 'DEMO'; Code = 'DEMO'; Legacy = @(); Name = $HospitalName; Legal = 'Squamed Healthcare Private Limited'
     Region = 'Maharashtra'; City = 'Pune'; Address1 = 'Survey No. 12, Baner Road, Baner'; Address2 = 'Near Balewadi High Street'
     Pin = '411045'; Phone = '+91 20 6720 4500'; Email = 'care.pune@squamed.in'
     License = 'NABH-2024-0451 / MMCHS Reg 2019-1187'; Benchmarks = $true },
  @{ Key = 'KOCHI'; Code = 'DEMO-KOCHI'; Legacy = @('DEMO-WAKRAH'); Name = 'Squamed Kochi Multispecialty Centre'; Legal = 'Squamed Healthcare Private Limited'
     Region = 'Kerala'; City = 'Kochi'; Address1 = 'NH 66, Kadavanthra Junction'; Address2 = 'Kadavanthra'
     Pin = '682020'; Phone = '+91 484 280 1100'; Email = 'care.kochi@squamed.in'
     License = 'NABH-2023-0782 / KMC Reg 2015-4421'; Benchmarks = $true },
  @{ Key = 'DELHI'; Code = 'DEMO-DELHI'; Legacy = @('DEMO-DUKHAN'); Name = 'Squamed Delhi Clinic'; Legal = 'Squamed Healthcare Private Limited'
     Region = 'Delhi'; City = 'New Delhi'; Address1 = 'C-12, Ring Road, Defence Colony'; Address2 = 'Defence Colony'
     Pin = '110024'; Phone = '+91 11 4100 2200'; Email = 'care.delhi@squamed.in'
     License = 'NABH-2023-0319 / DMC Reg 2016-2207'; Benchmarks = $true }
)

$hospitals = @((Api GET '/api/v1/hospital-config/hospitals' $null $adminToken))
$hospitalIds = @{}
foreach ($h in $hospitalSpecs) {
  $existing = $hospitals | Where-Object { $_.code -eq $h.Code } | Select-Object -First 1
  if (-not $existing -and @($h.Legacy).Count -gt 0) {
    $existing = $hospitals | Where-Object { $_.code -in $h.Legacy } | Select-Object -First 1
  }
  $body = @{
    name = $h.Name; code = $h.Code; legalName = $h.Legal; country = 'India'; region = $h.Region; city = $h.City
    addressLine1 = $h.Address1; addressLine2 = $h.Address2; postalCode = $h.Pin; phone = $h.Phone; email = $h.Email
    licenseNumber = $h.License; timezone = 'Asia/Kolkata'; currency = 'INR'; status = 'active'; benchmarksOptIn = $h.Benchmarks
  }
  if (-not $existing) {
    $created = Api POST '/api/v1/hospital-config/hospitals' $body $adminToken
    if (-not $created) { throw "Could not create hospital $($h.Code)" }
    $hospitalIds[$h.Key] = $created.id
    Write-Output "Created hospital $($h.Code) - $($h.Name)"
  } else {
    $updated = Api PUT "/api/v1/hospital-config/hospitals/$($existing.id)" $body $adminToken
    $hospitalIds[$h.Key] = if ($updated) { $updated.id } else { $existing.id }
    Write-Output "Hospital $($h.Code) ready"
  }
}
$hospitalId = $hospitalIds['DEMO']

# --- one account per department -------------------------------------------
$accounts = @(
  @{ Local = 'hospital.admin'; Role = 'HOSPITAL_ADMIN'; Name = 'Anil'; Surname = 'Deshpande'; Dept = 'Hospital administration' },
  @{ Local = 'reception'; Role = 'RECEPTIONIST'; Name = 'Priya'; Surname = 'Kulkarni'; Dept = 'Reception and triage' },
  @{ Local = 'doctor'; Role = 'DOCTOR'; Name = 'Arjun'; Surname = 'Menon'; Dept = 'Internal medicine' },
  @{ Local = 'surgeon'; Role = 'SURGEON'; Name = 'Vikram'; Surname = 'Patil'; Dept = 'Surgery / OT' },
  @{ Local = 'nurse'; Role = 'NURSE'; Name = 'Lakshmi'; Surname = 'Pillai'; Dept = 'Ward nursing' },
  @{ Local = 'lab'; Role = 'LAB_TECHNICIAN'; Name = 'Sunita'; Surname = 'Rao'; Dept = 'Laboratory' },
  @{ Local = 'pathologist'; Role = 'PATHOLOGIST'; Name = 'Neha'; Surname = 'Joshi'; Dept = 'Pathology' },
  @{ Local = 'radiology'; Role = 'RADIOLOGIST'; Name = 'Priya'; Surname = 'Sharma'; Dept = 'Radiology' },
  @{ Local = 'pharmacy'; Role = 'PHARMACIST'; Name = 'Ravi'; Surname = 'Kulkarni'; Dept = 'Pharmacy' },
  @{ Local = 'billing'; Role = 'BILLING_STAFF'; Name = 'Suresh'; Surname = 'Chawla'; Dept = 'Billing' },
  @{ Local = 'finance'; Role = 'FINANCE_MANAGER'; Name = 'Nilesh'; Surname = 'Bhatt'; Dept = 'Finance' },
  @{ Local = 'hr'; Role = 'HR_ADMIN'; Name = 'Meenakshi'; Surname = 'Iyer'; Dept = 'Human resources' },
  @{ Local = 'procurement'; Role = 'PROCUREMENT_OFFICER'; Name = 'Deepak'; Surname = 'Joshi'; Dept = 'Procurement' },
  @{ Local = 'cssd'; Role = 'CSSD_TECHNICIAN'; Name = 'Sandeep'; Surname = 'Yadav'; Dept = 'CSSD / sterile services' },
  @{ Local = 'qms'; Role = 'QMS_OFFICER'; Name = 'Shalini'; Surname = 'Nair'; Dept = 'Quality and safety' },
  @{ Local = 'group.admin'; Role = 'GROUP_ADMIN'; Name = 'Ramesh'; Surname = 'Subramanian'; Dept = 'Group administration' },
  @{ Local = 'kiosk'; Role = 'KIOSK'; Name = 'Kiosk'; Surname = 'Device'; Dept = 'Self-service kiosk' },
  # Remaining system roles, so every seat in the hospital has its own login.
  @{ Local = 'sysadmin'; Role = 'SYSTEM_ADMIN'; Name = 'Rahul'; Surname = 'Verma'; Dept = 'IT / system administration' },
  @{ Local = 'ceo'; Role = 'CEO'; Name = 'Kavita'; Surname = 'Krishnan'; Dept = 'Executive - chief executive' },
  @{ Local = 'cfo'; Role = 'CFO'; Name = 'Sandeep'; Surname = 'Bhatia'; Dept = 'Executive - finance' },
  @{ Local = 'cmo'; Role = 'CMO'; Name = 'Meenakshi'; Surname = 'Rao'; Dept = 'Executive - medical' },
  @{ Local = 'coo'; Role = 'COO'; Name = 'Arvind'; Surname = 'Menon'; Dept = 'Executive - operations' },
  @{ Local = 'dept.admin'; Role = 'DEPARTMENT_ADMIN'; Name = 'Sneha'; Surname = 'Kulkarni'; Dept = 'Department administration' },
  @{ Local = 'anaesthetist'; Role = 'ANAESTHESIOLOGIST'; Name = 'Sanjay'; Surname = 'Gupta'; Dept = 'Anaesthesia' },
  @{ Local = 'therapist'; Role = 'THERAPIST'; Name = 'Pooja'; Surname = 'Nair'; Dept = 'Physiotherapy' },
  @{ Local = 'billing.supervisor'; Role = 'BILLING_SUPERVISOR'; Name = 'Manoj'; Surname = 'Tiwari'; Dept = 'Billing supervision' },
  @{ Local = 'cashier'; Role = 'CASHIER'; Name = 'Kiran'; Surname = 'Patil'; Dept = 'Cashier desk' },
  @{ Local = 'coder'; Role = 'MEDICAL_CODER'; Name = 'Divya'; Surname = 'Menon'; Dept = 'Medical coding' },
  @{ Local = 'radiology.tech'; Role = 'RADIOLOGY_TECHNICIAN'; Name = 'Amit'; Surname = 'Singh'; Dept = 'Radiography' },
  @{ Local = 'contact.centre'; Role = 'CONTACT_CENTRE_AGENT'; Name = 'Shreya'; Surname = 'Iyer'; Dept = 'Contact centre' },
  @{ Local = 'patient.experience'; Role = 'PATIENT_EXPERIENCE_OFFICER'; Name = 'Neelam'; Surname = 'Joshi'; Dept = 'Patient experience' },
  @{ Local = 'facilities'; Role = 'FACILITIES_OFFICER'; Name = 'Rajendra'; Surname = 'Pawar'; Dept = 'Facilities' },
  @{ Local = 'kitchen'; Role = 'KITCHEN_STAFF'; Name = 'Suresh'; Surname = 'Kamble'; Dept = 'Kitchen / dietary' },
  @{ Local = 'group.auditor'; Role = 'GROUP_AUDITOR'; Name = 'Vandana'; Surname = 'Rao'; Dept = 'Group audit' },
  @{ Local = 'viewer'; Role = 'READ_ONLY_VIEWER'; Name = 'Guest'; Surname = 'Viewer'; Dept = 'Read-only access' },
  @{ Local = 'ai.agent'; Role = 'AI_AGENT'; Name = 'Squamed'; Surname = 'Agent'; Dept = 'AI agent (service account)' },
  @{ Local = 'patient'; Role = 'PATIENT'; Name = 'Rohan'; Surname = 'Kulkarni'; Dept = 'Patient portal' },
  # Indian hospital organogram seats (V286-V288): TPA, MRD, RMO, resident, visiting consultant,
  # admission/discharge, pharmacy assistant, phlebotomist, OT tech, biomedical, security, EMT,
  # housekeeping supervisor, DPO, NABH coordinator, infection control nurse, transplant coordinator,
  # blood bank technician.
  @{ Local = 'tpa'; Role = 'TPA_INSURANCE_DESK'; Name = 'Ashwini'; Surname = 'Deshmukh'; Dept = 'TPA and insurance desk'; Title = 'TPA & Insurance Desk'; SeatCode = 'TPA_INSURANCE_DESK' },
  @{ Local = 'mrd'; Role = 'MRD_OFFICER'; Name = 'Rekha'; Surname = 'Menon'; Dept = 'Medical records (MRD)'; Title = 'Medical Records Officer'; SeatCode = 'MRD_OFFICER' },
  @{ Local = 'rmo'; Role = 'RMO'; Name = 'Nikhil'; Surname = 'Rao'; Dept = 'Duty doctor / RMO'; Title = 'Resident Medical Officer / Duty Doctor'; SeatCode = 'RMO' },
  @{ Local = 'resident'; Role = 'RESIDENT_DOCTOR'; Name = 'Aditi'; Surname = 'Shah'; Dept = 'Resident doctors'; Title = 'Resident / Junior Doctor'; SeatCode = 'RESIDENT_DOCTOR' },
  @{ Local = 'visiting.consultant'; Role = 'VISITING_CONSULTANT'; Name = 'Prakash'; Surname = 'Kulkarni'; Dept = 'Visiting consultants'; Title = 'Visiting Consultant'; SeatCode = 'CONSULTANT_HEAD' },
  @{ Local = 'admission'; Role = 'ADMISSION_DISCHARGE_DESK'; Name = 'Snehal'; Surname = 'Patil'; Dept = 'Admission and discharge desk'; Title = 'Admission & Discharge Desk'; SeatCode = 'ADMISSION_DISCHARGE_DESK' },
  @{ Local = 'pharmacy.assistant'; Role = 'PHARMACY_ASSISTANT'; Name = 'Manoj'; Surname = 'Kamble'; Dept = 'Pharmacy assistant'; Title = 'Pharmacy Assistant'; SeatCode = 'PHARMACY_ASSISTANT' },
  @{ Local = 'phlebotomist'; Role = 'PHLEBOTOMIST'; Name = 'Pooja'; Surname = 'Jadhav'; Dept = 'Phlebotomy'; Title = 'Phlebotomist'; SeatCode = 'PHLEBOTOMIST' },
  @{ Local = 'ot.technician'; Role = 'OT_TECHNICIAN'; Name = 'Sagar'; Surname = 'More'; Dept = 'Operation theatre'; Title = 'OT Technician'; SeatCode = 'OT_TECHNICIAN' },
  @{ Local = 'biomedical'; Role = 'BIOMEDICAL_ENGINEER'; Name = 'Kiran'; Surname = 'Shinde'; Dept = 'Biomedical engineering'; Title = 'Biomedical Engineer'; SeatCode = 'BIOMEDICAL_ENGINEER' },
  @{ Local = 'security'; Role = 'SECURITY_OFFICER'; Name = 'Vijay'; Surname = 'Chavan'; Dept = 'Security'; Title = 'Security Officer'; SeatCode = 'SECURITY_OFFICER' },
  @{ Local = 'ambulance'; Role = 'AMBULANCE_EMT'; Name = 'Ganesh'; Surname = 'Pawar'; Dept = 'Ambulance services'; Title = 'Ambulance EMT'; SeatCode = 'AMBULANCE_EMT' },
  @{ Local = 'housekeeping'; Role = 'HOUSEKEEPING_SUPERVISOR'; Name = 'Sunil'; Surname = 'Gaikwad'; Dept = 'Housekeeping'; Title = 'Housekeeping Supervisor'; SeatCode = 'HOUSEKEEPING_SUPERVISOR' },
  @{ Local = 'dpo'; Role = 'DPO'; Name = 'Anjali'; Surname = 'Kulkarni'; Dept = 'Data protection office'; Title = 'Data Protection Officer'; SeatCode = 'DPO' },
  @{ Local = 'nabh'; Role = 'NABH_COORDINATOR'; Name = 'Shweta'; Surname = 'Nair'; Dept = 'NABH coordination'; Title = 'NABH Coordinator'; SeatCode = 'NABH_COORDINATOR' },
  @{ Local = 'infection.control'; Role = 'INFECTION_CONTROL_NURSE'; Name = 'Divya'; Surname = 'Pillai'; Dept = 'Infection control'; Title = 'Infection Control Nurse'; SeatCode = 'INFECTION_CONTROL_NURSE' },
  @{ Local = 'transplant'; Role = 'TRANSPLANT_COORDINATOR'; Name = 'Sameer'; Surname = 'Joshi'; Dept = 'Transplant coordination'; Title = 'Transplant Coordinator'; SeatCode = 'TRANSPLANT_COORDINATOR' },
  @{ Local = 'bloodbank'; Role = 'BLOOD_BANK_TECHNICIAN'; Name = 'Kavita'; Surname = 'Rane'; Dept = 'Blood bank'; Title = 'Blood Bank Technician'; SeatCode = 'BLOOD_BANK_TECHNICIAN' },
  # India 2027 department seats (V443): front desk, emergency, ICU, ward, OT, paediatrics, obstetrics,
  # neonatology, oncology, nephrology, nutrition, dialysis and quality leadership.
  @{ Local = 'frontdesk'; Role = 'FRONT_DESK'; Name = 'Meera'; Surname = 'Joshi'; Dept = 'Front desk' },
  @{ Local = 'emergency'; Role = 'EMERGENCY_PHYSICIAN'; Name = 'Rohan'; Surname = 'Deshmukh'; Dept = 'Emergency' },
  @{ Local = 'emergency.nurse'; Role = 'EMERGENCY_NURSE'; Name = 'Sneha'; Surname = 'Patil'; Dept = 'Emergency nursing' },
  @{ Local = 'icu'; Role = 'ICU_PHYSICIAN'; Name = 'Aditya'; Surname = 'Kulkarni'; Dept = 'Critical care' },
  @{ Local = 'icu.nurse'; Role = 'ICU_NURSE'; Name = 'Pooja'; Surname = 'Shinde'; Dept = 'Critical care nursing' },
  @{ Local = 'ward.nurse'; Role = 'WARD_NURSE'; Name = 'Anjali'; Surname = 'More'; Dept = 'Ward nursing' },
  @{ Local = 'ot.nurse'; Role = 'OT_NURSE'; Name = 'Kavya'; Surname = 'Nair'; Dept = 'Operation theatre' },
  @{ Local = 'paediatrician'; Role = 'PAEDIATRICIAN'; Name = 'Nikhil'; Surname = 'Rao'; Dept = 'Paediatrics' },
  @{ Local = 'obstetrician'; Role = 'OBSTETRICIAN'; Name = 'Shruti'; Surname = 'Iyer'; Dept = 'Obstetrics & gynaecology' },
  @{ Local = 'neonatologist'; Role = 'NEONATOLOGIST'; Name = 'Amol'; Surname = 'Deshpande'; Dept = 'Neonatology' },
  @{ Local = 'oncologist'; Role = 'ONCOLOGIST'; Name = 'Ritu'; Surname = 'Sharma'; Dept = 'Oncology' },
  @{ Local = 'nephrologist'; Role = 'NEPHROLOGIST'; Name = 'Sameer'; Surname = 'Khan'; Dept = 'Nephrology' },
  @{ Local = 'dietitian'; Role = 'DIETITIAN'; Name = 'Neha'; Surname = 'Kamble'; Dept = 'Clinical nutrition' },
  @{ Local = 'dialysis.tech'; Role = 'DIALYSIS_TECHNICIAN'; Name = 'Vikas'; Surname = 'Pawar'; Dept = 'Dialysis' },
  @{ Local = 'quality.head'; Role = 'QUALITY_HEAD'; Name = 'Madhavi'; Surname = 'Kulkarni'; Dept = 'Quality and safety' }
)

$rows = @()
foreach ($a in $accounts) {
  $email = "$($a.Local)@demo.squamed.local"
  $existing = Api POST '/api/v1/auth/login' @{ username = $email; password = $Password } $null
  if ($existing -and $existing.status -eq 'SUCCESS') {
    $rows += [pscustomobject]@{ Email = $email; Password = $Password; Role = $a.Role; Department = $a.Dept; State = 'existing' }
    continue
  }
  $created = Api POST '/api/v1/auth/register' @{
    email = $email; password = $Password
    firstName = $a.Name; lastName = $a.Surname
    roles = @($a.Role); hospitalId = $hospitalId
  } $adminToken
  $login = Api POST '/api/v1/auth/login' @{ username = $email; password = $Password } $null
  $ok = $login -and $login.status -eq 'SUCCESS'
  $rows += [pscustomobject]@{ Email = $email; Password = $Password; Role = $a.Role; Department = $a.Dept; State = if ($ok) { 'created' } else { 'FAILED' } }
}

Write-Output ""
$rows | Format-Table -AutoSize | Out-String | Write-Output

# The verifier and the demo sheet read the same roster, so they cannot drift apart.
$roster = $rows | ForEach-Object { [ordered]@{ email = $_.Email; role = $_.Role; department = $_.Department } }
$roster | ConvertTo-Json -Depth 4 | Out-File (Join-Path $PSScriptRoot '..\docs\demo-accounts.json') -Encoding utf8

$failed = @($rows | Where-Object { $_.State -eq 'FAILED' })
Write-Output ("Hospital: {0} ({1})" -f $HospitalName, $hospitalId)
Write-Output ("Accounts: {0} ready, {1} failed" -f (@($rows | Where-Object { $_.State -ne 'FAILED' }).Count), $failed.Count)
if ($failed.Count -gt 0) { exit 1 }

# --- organogram seats: link each new seat to an employee + seat assignment (best effort) ----
$seatRows = @((Api GET '/hr/organogram' $null $adminToken))
foreach ($a in @($accounts | Where-Object { $_.SeatCode })) {
  $email = "$($a.Local)@demo.squamed.local"
  $login = Api POST '/api/v1/auth/login' @{ username = $email; password = $Password } $null
  $userId = if ($login -and $login.user) { $login.user.userId } else { $null }
  if (-not $userId) { continue }
  $empCode = 'SEAT-' + ($a.Role -replace '_', '-')
  $existingEmp = @((Api GET "/master-data/employees?hospitalId=$hospitalId&search=$empCode&size=50" $null $adminToken)) |
    Where-Object { $_.code -eq $empCode } | Select-Object -First 1
  if (-not $existingEmp) {
    $createdEmp = Api POST '/master-data/employees' @{
      hospitalId = $hospitalId; code = $empCode; firstName = $a.Name; lastName = $a.Surname
      designation = $a.Title; department = $a.Dept; email = $email; phone = '+91 98765 43210'
      isActive = $true
    } $adminToken
    if ($createdEmp) { $existingEmp = $createdEmp }
  }
  if ($existingEmp -and -not $existingEmp.userId) {
    $linked = Api POST "/master-data/employees/$($existingEmp.id)/user" @{ userId = $userId } $adminToken
    if ($linked) { $existingEmp = $linked }
  }
  if (-not $existingEmp) { continue }
  $seat = $seatRows | Where-Object { $_.code -eq $a.SeatCode -and -not $_.assignedEmployeeId } | Select-Object -First 1
  if ($seat) {
    $assigned = Api POST "/hr/organogram/seats/$($seat.id)/assign" @{
      employeeId = $existingEmp.id; primaryAssignment = $true; notes = "Demo seat for $email"
    } $adminToken
    if ($assigned) { $seatRows = @((Api GET '/hr/organogram' $null $adminToken)) }
  }
  # Clinical seats get a registration credential and active privileges so credentialing hooks allow them.
  if ($a.Role -in @('VISITING_CONSULTANT', 'RMO', 'RESIDENT_DOCTOR')) {
    $license = "MH-$($a.Role.Substring(0, [Math]::Min(3, $a.Role.Length)))-$($a.Local.Length)01"
    Api POST '/hr/credentials' @{
      employeeId = $existingEmp.id; credentialType = 'MEDICAL_REGISTRATION'; identifier = $license
      expiresOn = (Get-Date).AddYears(2).ToString('yyyy-MM-dd')
    } $adminToken | Out-Null
    $privCodes = if ($a.Role -eq 'VISITING_CONSULTANT') { @('SCHEDULE_OPD', 'PRESCRIBE') } else { @('PRESCRIBE', 'SCHEDULE_OPD') }
    foreach ($code in $privCodes) {
      $priv = Api POST '/hr/privileges' @{
        employeeId = $existingEmp.id; privilegeCode = $code
        privilegeName = if ($code -eq 'PRESCRIBE') { 'Prescribe medicines' } else { 'Schedule OPD sessions' }
        department = 'Medical Services'; expiresOn = (Get-Date).AddYears(2).ToString('yyyy-MM-dd')
        evidenceRef = $license
      } $adminToken
      if ($priv -and $priv.id) { Api POST "/hr/privileges/$($priv.id)/approve" @{} $adminToken | Out-Null }
    }
  }
  if ($a.Role -eq 'VISITING_CONSULTANT') {
    Api POST '/hr/consultants' @{
      employeeId = $existingEmp.id; doctorName = "$($a.Name) $($a.Surname)"; registrationNumber = $license
      qualification = 'MBBS, MD'; specialty = 'General Medicine'; department = 'Visiting consultants'
      consultantType = 'VISITING'; opdDays = 'Mon, Wed, Fri'; sessionsPerWeek = 3
      sessionFee = 1500; consultationSharePct = 20; tdsPct = 10; billingServiceCode = 'OPD-CONSULT'
      contractRef = 'VC-DEMO-001'; contractStart = (Get-Date).ToString('yyyy-MM-dd')
      contractEnd = (Get-Date).AddYears(1).ToString('yyyy-MM-dd')
      pan = 'ABCDE1234F'; bankAccountNumber = '123456789012'; bankIfsc = 'HDFC0001234'; bankName = 'HDFC Bank'
    } $adminToken | Out-Null
  }
}

# Schedule H: the prescriber's council registration and qualification print on every prescription.
$doctorLogin = Api POST '/api/v1/auth/login' @{ username = 'doctor@demo.squamed.local'; password = $Password } $null
if ($doctorLogin -and $doctorLogin.accessToken) {
  Api PATCH '/api/v1/identity/profile/me' @{ registrationNumber = 'MH-12345'; qualification = 'MBBS, MD (Internal Medicine)' } $doctorLogin.accessToken | Out-Null
  Write-Output 'Doctor credentials seeded (MH-12345)'
}
