# Seeds the Indian hospital group master data through the public API:
# hospital identity, group, departments/specialties, wards/rooms/beds (62 per hospital),
# OTs, ED bays, drug/lab/imaging catalogs, pharmacy stock/formulary, tariffs, staff, HR rosters,
# payers, finance ledgers, QMS, CSSD and procurement. Idempotent: every row is matched by its code.
#
#   pwsh scripts/seed-demo-master.ps1 -Base http://localhost:8080
#
# Called automatically by scripts/seed-demo-data.ps1 (which the container entrypoint runs).

param(
  [string]$Base = 'http://localhost:8080',
  [string]$Password = 'Demo@12345'
)

$ErrorActionPreference = 'Stop'
$ApiBase = "$Base/api/v1"
$script:Failures = New-Object System.Collections.Generic.List[string]
$script:Stats = [ordered]@{}

function Api($method, $path, $body, $token) {
  $headers = @{}
  if ($token) { $headers['Authorization'] = "Bearer $token" }
  try {
    $params = @{ Method = $method; Uri = "$ApiBase$path"; Headers = $headers; TimeoutSec = 120 }
    if ($null -ne $body) {
      $params['ContentType'] = 'application/json'
      $params['Body'] = ($body | ConvertTo-Json -Depth 12 -Compress)
    }
    $r = Invoke-RestMethod @params
    if ($null -eq $r) { return $null }
    if ($r.PSObject.Properties.Name -contains 'data') { return $r.data }
    return $r
  } catch {
    $status = ''
    try { $status = [int]$_.Exception.Response.StatusCode } catch {}
    $msg = $_.ErrorDetails.Message
    if (-not $msg) { $msg = $_.Exception.Message }
    $msg = ($msg -replace '\s+', ' ')
    if ($msg.Length -gt 240) { $msg = $msg.Substring(0, 240) }
    $script:Failures.Add("$method $path -> $status $msg")
    return $null
  }
}

function GetList($path, $token) {
  $r = Api GET $path $null $token
  if ($null -eq $r) { return @() }
  return @($r)
}

function Login($username, $pwd = $Password) {
  $r = Api POST '/auth/login' @{ username = $username; password = $pwd } $null
  if ($r -and $r.accessToken) { return $r.accessToken }
  return $null
}

function Bump($name, $n = 1) {
  if (-not $script:Stats.Contains($name)) { $script:Stats[$name] = 0 }
  $script:Stats[$name] += $n
}

$adminToken = Login 'admin@squamed.local' 'Admin@12345'
if (-not $adminToken) { throw "Cannot log in as admin@squamed.local - is the app running on $Base?" }

$tokenCache = @{}
function DemoToken($local) {
  if ($tokenCache.ContainsKey($local)) { return $tokenCache[$local] }
  $t = Login "$local@demo.squamed.local"
  if (-not $t) { $script:Failures.Add("LOGIN demo $local failed") }
  $tokenCache[$local] = $t
  return $t
}
function DemoMe($local) {
  $t = DemoToken $local
  if (-not $t) { return $null }
  return Api GET '/auth/me' $null $t
}

# --- hospitals and group -----------------------------------------------------
$hospitalSpecs = @(
  @{ Key = 'DEMO'; Code = 'DEMO'; Legacy = @(); Slug = 'pune'; Name = 'Squamed Pune Multispecialty Hospital'; Legal = 'Squamed Healthcare Private Limited'
     Region = 'Maharashtra'; City = 'Pune'; Address1 = 'Survey No. 12, Baner Road, Baner'; Address2 = 'Near Balewadi High Street'
     Pin = '411045'; Phone = '+91 20 6720 4500'; Email = 'care.pune@squamed.in'
     License = 'NABH-2024-0451 / MMCHS Reg 2019-1187'; Gstin = '27AABCS1429B1Z1'; StateCode = '27'; Benchmarks = $true },
  @{ Key = 'KOCHI'; Code = 'DEMO-KOCHI'; Legacy = @('DEMO-WAKRAH'); Slug = 'kochi'; Name = 'Squamed Kochi Multispecialty Centre'; Legal = 'Squamed Healthcare Private Limited'
     Region = 'Kerala'; City = 'Kochi'; Address1 = 'NH 66, Kadavanthra Junction'; Address2 = 'Kadavanthra'
     Pin = '682020'; Phone = '+91 484 280 1100'; Email = 'care.kochi@squamed.in'
     License = 'NABH-2023-0782 / KMC Reg 2015-4421'; Gstin = '32AABCS1429B1Z2'; StateCode = '32'; Benchmarks = $true },
  @{ Key = 'DELHI'; Code = 'DEMO-DELHI'; Legacy = @('DEMO-DUKHAN'); Slug = 'delhi'; Name = 'Squamed Delhi Clinic'; Legal = 'Squamed Healthcare Private Limited'
     Region = 'Delhi'; City = 'New Delhi'; Address1 = 'C-12, Ring Road, Defence Colony'; Address2 = 'Defence Colony'
     Pin = '110024'; Phone = '+91 11 4100 2200'; Email = 'care.delhi@squamed.in'
     License = 'NABH-2023-0319 / DMC Reg 2016-2207'; Gstin = '07AABCS1429B1Z3'; StateCode = '07'; Benchmarks = $true }
)

$hospitals = @(GetList '/hospital-config/hospitals' $adminToken)
$H = @{}
foreach ($spec in $hospitalSpecs) {
  $existing = $hospitals | Where-Object { $_.code -eq $spec.Code } | Select-Object -First 1
  if (-not $existing -and @($spec.Legacy).Count -gt 0) {
    $existing = $hospitals | Where-Object { $_.code -in $spec.Legacy } | Select-Object -First 1
  }
  $body = @{
    name = $spec.Name; code = $spec.Code; legalName = $spec.Legal; country = 'India'; region = $spec.Region; city = $spec.City
    addressLine1 = $spec.Address1; addressLine2 = $spec.Address2; postalCode = $spec.Pin; phone = $spec.Phone; email = $spec.Email
    licenseNumber = $spec.License; timezone = 'Asia/Kolkata'; currency = 'INR'; status = 'active'; benchmarksOptIn = $spec.Benchmarks
  }
  if (-not $existing) {
    $created = Api POST '/hospital-config/hospitals' $body $adminToken
    if (-not $created) { throw "Cannot create hospital $($spec.Code)" }
    $id = $created.id
    Bump 'hospitalsCreated'
  } else {
    $updated = Api PUT "/hospital-config/hospitals/$($existing.id)" $body $adminToken
    $id = if ($updated) { $updated.id } else { $existing.id }
  }
  $H[$spec.Key] = @{ Id = $id; Code = $spec.Code; Slug = $spec.Slug; Name = $spec.Name; Spec = $spec }
}

$group = @(GetList '/group/groups' $adminToken) | Where-Object { $_.code -eq 'SHG' } | Select-Object -First 1
if (-not $group) {
  $group = Api POST '/group/groups' @{ code = 'SHG'; name = 'Squamed Health Group' } $adminToken
  Bump 'groupsCreated'
}
foreach ($key in $H.Keys) {
  Api POST "/group/groups/$($group.id)/hospitals/$($H[$key].Id)" @{} $adminToken | Out-Null
}
# Default group policy documents so the group screen can resolve a config out of the box.
if ($group) {
  $groupConfigs = @(
    @{ type = 'working-hours'; content = @{ timezone = 'Asia/Kolkata'; days = @(
          @{ day = 'mon'; open = '09:00'; close = '17:00' },
          @{ day = 'tue'; open = '09:00'; close = '17:00' },
          @{ day = 'wed'; open = '09:00'; close = '17:00' },
          @{ day = 'thu'; open = '09:00'; close = '17:00' },
          @{ day = 'fri'; open = '09:00'; close = '17:00' },
          @{ day = 'sat'; open = '09:00'; close = '14:00' }
        ) } },
    @{ type = 'holidays'; content = @{ year = 2026; holidays = @(
          @{ date = '2026-01-26'; name = 'Republic Day' },
          @{ date = '2026-08-15'; name = 'Independence Day' },
          @{ date = '2026-10-02'; name = 'Gandhi Jayanti' }
        ) } },
    @{ type = 'shifts'; content = @{ shifts = @(
          @{ name = 'Morning'; start = '08:00'; end = '16:00' },
          @{ name = 'Evening'; start = '16:00'; end = '00:00' },
          @{ name = 'Night'; start = '00:00'; end = '08:00' }
        ) } }
  )
  foreach ($cfg in $groupConfigs) {
    Api PUT "/group/groups/$($group.id)/config" $cfg $adminToken | Out-Null
  }
}

# --- branch staff logins (role-scoped tenants so branch data is created in the branch) ----
$branchUserSpecs = @(
  @{ RoleKey = 'reception'; Role = 'RECEPTIONIST'; First = 'Meera'; Last = 'Nair'; Reg = $null },
  @{ RoleKey = 'doctor'; Role = 'DOCTOR'; First = 'Anand'; Last = 'Krishnan'; Reg = $null },
  @{ RoleKey = 'nurse'; Role = 'NURSE'; First = 'Anitha'; Last = 'Thomas'; Reg = $null },
  @{ RoleKey = 'billing'; Role = 'BILLING_STAFF'; First = 'Deepa'; Last = 'Menon'; Reg = $null },
  @{ RoleKey = 'finance'; Role = 'FINANCE_MANAGER'; First = 'Suresh'; Last = 'Nair'; Reg = $null },
  @{ RoleKey = 'pharmacist'; Role = 'PHARMACIST'; First = 'Latha'; Last = 'Pillai'; Reg = $null },
  @{ RoleKey = 'lab'; Role = 'LAB_TECHNICIAN'; First = 'Rahul'; Last = 'Das'; Reg = $null },
  @{ RoleKey = 'pathologist'; Role = 'PATHOLOGIST'; First = 'Geetha'; Last = 'Menon'; Reg = $null },
  @{ RoleKey = 'radiologist'; Role = 'RADIOLOGIST'; First = 'Ajith'; Last = 'Kumar'; Reg = $null },
  @{ RoleKey = 'radiology.tech'; Role = 'RADIOLOGY_TECHNICIAN'; First = 'Vineet'; Last = 'Rao'; Reg = $null }
)
$branchProfiles = @{
  KOCHI = @{ Reg = 'KL-23456'; Qual = 'MBBS, MD (Internal Medicine)' }
  DELHI = @{ Reg = 'DL-34567'; Qual = 'MBBS, MD (General Medicine)' }
}
$script:BranchTokens = @{}
$script:BranchUsers = @{}
foreach ($key in @('KOCHI', 'DELHI')) {
  $hosp = $H[$key]
  $script:BranchTokens[$key] = @{}
  $script:BranchUsers[$key] = @{}
  foreach ($u in $branchUserSpecs) {
    $email = "$($u.RoleKey).$($hosp.Slug)@demo.squamed.local"
    $login = Api POST '/auth/login' @{ username = $email; password = $Password } $null
    if (-not $login -or $login.status -ne 'SUCCESS') {
      $first = $u.First; $last = $u.Last
      if ($key -eq 'DELHI') {
        if ($u.RoleKey -eq 'reception') { $first = 'Pooja'; $last = 'Arora' }
        elseif ($u.RoleKey -eq 'doctor') { $first = 'Rajesh'; $last = 'Khanna' }
        elseif ($u.RoleKey -eq 'nurse') { $first = 'Sunita'; $last = 'Yadav' }
        elseif ($u.RoleKey -eq 'billing') { $first = 'Neeraj'; $last = 'Chopra' }
        elseif ($u.RoleKey -eq 'finance') { $first = 'Alok'; $last = 'Mittal' }
        elseif ($u.RoleKey -eq 'pharmacist') { $first = 'Ritu'; $last = 'Bansal' }
        elseif ($u.RoleKey -eq 'lab') { $first = 'Vikas'; $last = 'Saxena' }
        elseif ($u.RoleKey -eq 'pathologist') { $first = 'Meenakshi'; $last = 'Sethi' }
        elseif ($u.RoleKey -eq 'radiologist') { $first = 'Harish'; $last = 'Malhotra' }
        elseif ($u.RoleKey -eq 'radiology.tech') { $first = 'Gaurav'; $last = 'Tandon' }
      }
      Api POST '/auth/register' @{ email = $email; password = $Password; firstName = $first; lastName = $last; roles = @($u.Role); hospitalId = $hosp.Id } $adminToken | Out-Null
      $login = Api POST '/auth/login' @{ username = $email; password = $Password } $null
    }
    if ($login -and $login.accessToken) {
      $script:BranchTokens[$key][$u.RoleKey] = $login.accessToken
      $script:BranchUsers[$key][$u.RoleKey] = $login.user.userId
    } else {
      $script:Failures.Add("Branch login failed $email")
    }
  }
  $docToken = $script:BranchTokens[$key]['doctor']
  if ($docToken) {
    $p = $branchProfiles[$key]
    Api PATCH '/identity/profile/me' @{ registrationNumber = $p.Reg; qualification = $p.Qual } $docToken | Out-Null
  }
}

# --- tax profiles ------------------------------------------------------------
foreach ($key in $H.Keys) {
  $hosp = $H[$key]
  $null = Api POST '/billing/tax-profile' @{
    hospitalId = $hosp.Id; gstin = $hosp.Spec.Gstin; stateCode = $hosp.Spec.StateCode; isGstRegistered = $true; eInvoiceThresholdInr = 5000
  } $adminToken
}

# --- departments and specialties --------------------------------------------
$deptSpecs = @(
  @{ Code = 'IM'; Name = 'General Medicine'; Type = 'outpatient'; Desc = 'Internal medicine outpatient and inpatient services' },
  @{ Code = 'SURG'; Name = 'General Surgery'; Type = 'surgical'; Desc = 'General and laparoscopic surgery' },
  @{ Code = 'OBG'; Name = 'Obstetrics & Gynaecology'; Type = 'obstetrics'; Desc = 'Antenatal, delivery and gynaecology care' },
  @{ Code = 'EMER'; Name = 'Emergency'; Type = 'emergency'; Desc = '24x7 emergency and trauma care' },
  @{ Code = 'CARD'; Name = 'Cardiology'; Type = 'cardiology'; Desc = 'Interventional and non-invasive cardiology' },
  @{ Code = 'NEURO'; Name = 'Neurology'; Type = 'neurology'; Desc = 'Stroke, epilepsy and neurology clinic' },
  @{ Code = 'ORTHO'; Name = 'Orthopaedics'; Type = 'orthopaedics'; Desc = 'Trauma, joint replacement and sports injury' },
  @{ Code = 'ONCO'; Name = 'Oncology'; Type = 'oncology'; Desc = 'Medical oncology and day-care chemotherapy' },
  @{ Code = 'NEPH'; Name = 'Nephrology & Dialysis'; Type = 'nephrology'; Desc = 'Nephrology clinic and haemodialysis unit' },
  @{ Code = 'PAED'; Name = 'Paediatrics & NICU'; Type = 'paediatrics'; Desc = 'Paediatric ward, OPD and NICU' },
  @{ Code = 'ICU'; Name = 'Critical Care & ICU'; Type = 'critical-care'; Desc = 'Intensive care, ventilated and step-down beds' },
  @{ Code = 'ANES'; Name = 'Anaesthesiology'; Type = 'anaesthesiology'; Desc = 'Operation theatre anaesthesia and pain service' },
  @{ Code = 'RAD'; Name = 'Radiology'; Type = 'radiology'; Desc = 'X-ray, ultrasound, CT and MRI' },
  @{ Code = 'PATH'; Name = 'Pathology'; Type = 'pathology'; Desc = 'Laboratory medicine and histopathology' },
  @{ Code = 'ENT'; Name = 'ENT'; Type = 'ent'; Desc = 'Ear, nose and throat clinic' },
  @{ Code = 'OPHTH'; Name = 'Ophthalmology'; Type = 'ophthalmology'; Desc = 'Eye clinic and cataract surgery' },
  @{ Code = 'DERM'; Name = 'Dermatology'; Type = 'dermatology'; Desc = 'Skin, hair and nail clinic' },
  @{ Code = 'PSYCH'; Name = 'Psychiatry'; Type = 'psychiatry'; Desc = 'Mental health outpatient services' },
  @{ Code = 'PHYSIO'; Name = 'Physiotherapy'; Type = 'physiotherapy'; Desc = 'Rehabilitation and physiotherapy' },
  @{ Code = 'DENTAL'; Name = 'Dental'; Type = 'dental'; Desc = 'Dental surgery and conservative dentistry' }
)

$script:Depts = @{}
foreach ($key in $H.Keys) {
  $hid = $H[$key].Id
  $existing = @(GetList "/hospital-config/hospitals/$hid/departments" $adminToken)
  $map = @{}
  foreach ($d in $existing) { if ($d.code) { $map[$d.code] = $d } }
  foreach ($spec in $deptSpecs) {
    if (-not $map.ContainsKey($spec.Code)) {
      $created = Api POST "/hospital-config/hospitals/$hid/departments" @{
        name = $spec.Name; code = $spec.Code; type = $spec.Type; description = $spec.Desc; status = 'active'
      } $adminToken
      if ($created) { $map[$spec.Code] = $created; Bump 'departmentsCreated' }
    }
  }
  $script:Depts[$key] = $map
  $existingSpec = @(GetList "/hospital-config/hospitals/$hid/specialties" $adminToken)
  $specCodes = @{}
  foreach ($s in $existingSpec) { if ($s.code) { $specCodes[$s.code] = $true } }
  foreach ($spec in $deptSpecs) {
    $sc = "SP-$($spec.Code)"
    if (-not $specCodes.ContainsKey($sc) -and $map.ContainsKey($spec.Code)) {
      $r = Api POST "/hospital-config/hospitals/$hid/specialties" @{
        name = $spec.Name; code = $sc; departmentId = $map[$spec.Code].id; description = $spec.Desc
      } $adminToken
      if ($r) { Bump 'specialtiesCreated' }
    }
  }
}

# --- wards, rooms and beds (62 beds per hospital) ---------------------------
$wardSpecs = @(
  @{ Code = 'W-GEN'; Name = 'General Medicine Ward'; Type = 'general'; Dept = 'IM'; Rooms = @(
      @{ Code = 'R-GEN-A'; Name = 'General Ward A'; Type = 'general'; MaxBeds = 6; Tariff = 1500; Floor = 1 },
      @{ Code = 'R-GEN-B'; Name = 'General Ward B'; Type = 'general'; MaxBeds = 6; Tariff = 1500; Floor = 1 },
      @{ Code = 'R-SEMI-A'; Name = 'Semi-Private Room 101'; Type = 'semi-private'; MaxBeds = 2; Tariff = 3000; Floor = 1 },
      @{ Code = 'R-SEMI-B'; Name = 'Semi-Private Room 102'; Type = 'semi-private'; MaxBeds = 2; Tariff = 3000; Floor = 1 },
      @{ Code = 'R-PVT-A'; Name = 'Private Room 201'; Type = 'private'; MaxBeds = 1; Tariff = 5000; Floor = 2 },
      @{ Code = 'R-PVT-B'; Name = 'Private Suite 202'; Type = 'private'; MaxBeds = 1; Tariff = 8000; Floor = 2 }
    ) },
  @{ Code = 'W-SURG'; Name = 'Surgical Ward'; Type = 'surgical'; Dept = 'SURG'; Rooms = @(
      @{ Code = 'R-SURG-GEN'; Name = 'Surgical General Ward'; Type = 'general'; MaxBeds = 6; Tariff = 1800; Floor = 2 },
      @{ Code = 'R-SURG-SEMI'; Name = 'Surgical Semi-Private'; Type = 'semi-private'; MaxBeds = 4; Tariff = 3500; Floor = 2 },
      @{ Code = 'R-SURG-PVT'; Name = 'Surgical Private Room'; Type = 'private'; MaxBeds = 2; Tariff = 5500; Floor = 2 }
    ) },
  @{ Code = 'W-ICU'; Name = 'Intensive Care Unit'; Type = 'icu'; Dept = 'ICU'; Rooms = @(
      @{ Code = 'R-ICU'; Name = 'ICU Bay'; Type = 'icu'; MaxBeds = 8; Tariff = 7500; Floor = 3 }
    ) },
  @{ Code = 'W-NICU'; Name = 'Neonatal ICU'; Type = 'nicu'; Dept = 'PAED'; Rooms = @(
      @{ Code = 'R-NICU'; Name = 'NICU Bay'; Type = 'nicu'; MaxBeds = 4; Tariff = 6000; Floor = 3 }
    ) },
  @{ Code = 'W-MAT'; Name = 'Maternity Ward'; Type = 'maternity'; Dept = 'OBG'; Rooms = @(
      @{ Code = 'R-MAT-GEN'; Name = 'Maternity General Ward'; Type = 'general'; MaxBeds = 4; Tariff = 2000; Floor = 4 },
      @{ Code = 'R-MAT-PVT'; Name = 'Maternity Private Suite'; Type = 'private'; MaxBeds = 2; Tariff = 5000; Floor = 4 }
    ) },
  @{ Code = 'W-DIAL'; Name = 'Dialysis Unit'; Type = 'dialysis'; Dept = 'NEPH'; Rooms = @(
      @{ Code = 'R-DIAL'; Name = 'Dialysis Bay'; Type = 'dialysis'; MaxBeds = 4; Tariff = 2500; Floor = 3 }
    ) },
  @{ Code = 'W-ONCO'; Name = 'Oncology Day Care'; Type = 'oncology'; Dept = 'ONCO'; Rooms = @(
      @{ Code = 'R-ONCO'; Name = 'Oncology Day-Care Bay'; Type = 'oncology'; MaxBeds = 4; Tariff = 3500; Floor = 4 }
    ) },
  @{ Code = 'W-PED'; Name = 'Paediatric Ward'; Type = 'pediatric'; Dept = 'PAED'; Rooms = @(
      @{ Code = 'R-PED'; Name = 'Paediatric Ward'; Type = 'pediatric'; MaxBeds = 6; Tariff = 1800; Floor = 4 }
    ) }
)

$script:WardIndex = @{}
$script:RoomIndex = @{}
foreach ($key in $H.Keys) {
  $hid = $H[$key].Id
  $wardList = @(GetList "/hospital-config/hospitals/$hid/wards" $adminToken)
  $roomList = @(GetList "/hospital-config/hospitals/$hid/rooms" $adminToken)
  $beds = @(GetList "/hospital-config/hospitals/$hid/beds" $adminToken)
  $wardMap = @{}; foreach ($w in $wardList) { if ($w.code) { $wardMap[$w.code] = $w } }
  $roomMap = @{}; foreach ($r in $roomList) { if ($r.code) { $roomMap[$r.code] = $r } }
  $bedLabelsByRoom = @{}
  foreach ($b in $beds) {
    $rid = "$($b.roomId)"
    if (-not $bedLabelsByRoom.ContainsKey($rid)) { $bedLabelsByRoom[$rid] = @{} }
    if ($b.label) { $bedLabelsByRoom[$rid][$b.label] = $true }
  }
  foreach ($ws in $wardSpecs) {
    $ward = $wardMap[$ws.Code]
    if (-not $ward) {
      $roomCount = @($ws.Rooms).Count
      $bedCount = ($ws.Rooms | ForEach-Object { $_.MaxBeds } | Measure-Object -Sum).Sum
      $deptId = if ($script:Depts[$key].ContainsKey($ws.Dept)) { $script:Depts[$key][$ws.Dept].id } else { $null }
      $ward = Api POST "/hospital-config/hospitals/$hid/wards" @{
        name = $ws.Name; code = $ws.Code; type = $ws.Type; roomCount = $roomCount; bedCount = $bedCount; departmentId = $deptId
      } $adminToken
      if ($ward) { $wardMap[$ws.Code] = $ward; Bump 'wardsCreated' }
    }
    if (-not $ward) { continue }
    foreach ($rs in $ws.Rooms) {
      $room = $roomMap[$rs.Code]
      if (-not $room) {
        $room = Api POST "/hospital-config/hospitals/$hid/rooms" @{
          wardId = $ward.id; name = $rs.Name; code = $rs.Code; type = $rs.Type; maxBeds = $rs.MaxBeds
          tariffPerDay = $rs.Tariff; floor = $rs.Floor
        } $adminToken
        if ($room) { $roomMap[$rs.Code] = $room; Bump 'roomsCreated' }
      }
      if (-not $room) { continue }
      $rid = "$($room.id)"
      if (-not $bedLabelsByRoom.ContainsKey($rid)) { $bedLabelsByRoom[$rid] = @{} }
      for ($i = 1; $i -le $rs.MaxBeds; $i++) {
        $label = ('{0}-B{1:D2}' -f $rs.Code, $i)
        if (-not $bedLabelsByRoom[$rid].ContainsKey($label)) {
          $b = Api POST "/hospital-config/hospitals/$hid/beds" @{
            wardId = $ward.id; roomId = $room.id; label = $label; type = 'standard'
          } $adminToken
          if ($b) { $bedLabelsByRoom[$rid][$label] = $true; Bump 'bedsCreated' }
        }
      }
    }
  }
  $script:WardIndex[$key] = $wardMap
  $script:RoomIndex[$key] = $roomMap
}

# --- OTs and ED configuration ------------------------------------------------
$otSpecs = @(
  @{ Code = 'OT-1'; Name = 'Modular OT 1 - General Surgery' },
  @{ Code = 'OT-2'; Name = 'OT 2 - Orthopaedics' },
  @{ Code = 'OT-3'; Name = 'OT 3 - Obstetrics & Gynaecology' },
  @{ Code = 'OT-4'; Name = 'OT 4 - Cardiac & Emergency' }
)
$baySpecs = @(
  @{ Code = 'BAY-1'; Name = 'Resus 1'; Type = 'resus' },
  @{ Code = 'BAY-2'; Name = 'Resus 2'; Type = 'resus' },
  @{ Code = 'BAY-3'; Name = 'Acute 1'; Type = 'acute' },
  @{ Code = 'BAY-4'; Name = 'Acute 2'; Type = 'acute' },
  @{ Code = 'BAY-5'; Name = 'Acute 3'; Type = 'acute' },
  @{ Code = 'BAY-6'; Name = 'Minor Injuries'; Type = 'minor' }
)
foreach ($key in $H.Keys) {
  $hid = $H[$key].Id
  $ots = @(GetList "/surgery/ot-rooms?hospitalId=$hid" $adminToken)
  $otCodes = @{}; foreach ($o in $ots) { if ($o.code) { $otCodes[$o.code] = $true } }
  foreach ($o in $otSpecs) {
    if (-not $otCodes.ContainsKey($o.Code)) {
      $r = Api POST '/surgery/ot-rooms' @{ hospitalId = $hid; name = $o.Name; code = $o.Code } $adminToken
      if ($r) { Bump 'otRoomsCreated' }
    }
  }
  $nurseToken = if ($key -eq 'DEMO') { DemoToken 'nurse' } else { $script:BranchTokens[$key]['nurse'] }
  if (-not $nurseToken) { continue }
  $scales = @(GetList '/ops/ed/triage-scales' $nurseToken)
  if (-not ($scales | Where-Object { $_.code -eq 'ESI' })) {
    $r = Api POST '/ops/ed/triage-scales' @{ code = 'ESI'; name = 'Emergency Severity Index'; maxLevel = 5 } $nurseToken
    if ($r) { Bump 'edScalesCreated' }
  }
  $bays = @(GetList '/ops/ed/bays' $nurseToken)
  $bayCodes = @{}; foreach ($b in $bays) { if ($b.code) { $bayCodes[$b.code] = $true } }
  foreach ($b in $baySpecs) {
    if (-not $bayCodes.ContainsKey($b.Code)) {
      $r = Api POST '/ops/ed/bays' @{ code = $b.Code; name = $b.Name; type = $b.Type } $nurseToken
      if ($r) { Bump 'edBaysCreated' }
    }
  }
}

# --- master catalogs (drugs, lab, imaging, procedures, diagnosis, charge items) ------
$drugSpecs = @(
  @{ Code = 'PARA-500'; Name = 'Paracetamol'; Generic = 'Paracetamol'; Category = 'Analgesic'; Form = 'Tablet'; Strength = '500 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'OTC'; Batch = 'B-PARA-01'; Expiry = '2028-06-30'; Qty = 600; Reorder = 50; Price = 2.5; Location = 'Pharmacy Main' },
  @{ Code = 'AMOX-500'; Name = 'Amoxicillin'; Generic = 'Amoxicillin'; Category = 'Antibiotic'; Form = 'Capsule'; Strength = '500 mg'; Unit = 'capsule'; Route = 'oral'; Schedule = 'H'; Antibiotic = $true; Batch = 'B-AMOX-01'; Expiry = '2028-03-31'; Qty = 300; Reorder = 40; Price = 8.0; Location = 'Pharmacy Main' },
  @{ Code = 'AZITH-500'; Name = 'Azithromycin'; Generic = 'Azithromycin'; Category = 'Antibiotic'; Form = 'Tablet'; Strength = '500 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Antibiotic = $true; Batch = 'B-AZITH-01'; Expiry = '2028-05-31'; Qty = 220; Reorder = 30; Price = 28.0; Location = 'Pharmacy Main' },
  @{ Code = 'CEFT-1G'; Name = 'Ceftriaxone'; Generic = 'Ceftriaxone'; Category = 'Antibiotic'; Form = 'Injection'; Strength = '1 g'; Unit = 'vial'; Route = 'IV'; Schedule = 'H'; Antibiotic = $true; Batch = 'B-CEFT-01'; Expiry = '2027-11-30'; Qty = 180; Reorder = 25; Price = 65.0; Location = 'Pharmacy Cold Room' },
  @{ Code = 'AMOXCLAV-625'; Name = 'Amoxicillin Clavulanate'; Generic = 'Amoxicillin + Clavulanic Acid'; Category = 'Antibiotic'; Form = 'Tablet'; Strength = '625 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Antibiotic = $true; Batch = 'B-AMOXCLAV-01'; Expiry = '2028-02-28'; Qty = 160; Reorder = 25; Price = 22.0; Location = 'Pharmacy Main' },
  @{ Code = 'LEVO-500'; Name = 'Levofloxacin'; Generic = 'Levofloxacin'; Category = 'Antibiotic'; Form = 'Tablet'; Strength = '500 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Antibiotic = $true; Batch = 'B-LEVO-01'; Expiry = '2028-01-31'; Qty = 140; Reorder = 20; Price = 18.0; Location = 'Pharmacy Main' },
  @{ Code = 'METRO-400'; Name = 'Metronidazole'; Generic = 'Metronidazole'; Category = 'Antibiotic'; Form = 'Tablet'; Strength = '400 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Antibiotic = $true; Batch = 'B-METRO-01'; Expiry = '2028-04-30'; Qty = 200; Reorder = 30; Price = 4.5; Location = 'Pharmacy Main' },
  @{ Code = 'DOXY-100'; Name = 'Doxycycline'; Generic = 'Doxycycline'; Category = 'Antibiotic'; Form = 'Capsule'; Strength = '100 mg'; Unit = 'capsule'; Route = 'oral'; Schedule = 'H'; Antibiotic = $true; Batch = 'B-DOXY-01'; Expiry = '2028-07-31'; Qty = 150; Reorder = 20; Price = 6.0; Location = 'Pharmacy Main' },
  @{ Code = 'CIPRO-500'; Name = 'Ciprofloxacin'; Generic = 'Ciprofloxacin'; Category = 'Antibiotic'; Form = 'Tablet'; Strength = '500 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Antibiotic = $true; Batch = 'B-CIPRO-01'; Expiry = '2028-08-31'; Qty = 120; Reorder = 20; Price = 9.0; Location = 'Pharmacy Main' },
  @{ Code = 'IBU-400'; Name = 'Ibuprofen'; Generic = 'Ibuprofen'; Category = 'Analgesic'; Form = 'Tablet'; Strength = '400 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-IBU-01'; Expiry = '2028-09-30'; Qty = 240; Reorder = 30; Price = 3.5; Location = 'Pharmacy Main' },
  @{ Code = 'DICLO-50'; Name = 'Diclofenac'; Generic = 'Diclofenac'; Category = 'Analgesic'; Form = 'Tablet'; Strength = '50 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-DICLO-01'; Expiry = '2028-05-31'; Qty = 200; Reorder = 30; Price = 3.0; Location = 'Pharmacy Main' },
  @{ Code = 'TRAM-50'; Name = 'Tramadol'; Generic = 'Tramadol'; Category = 'Analgesic'; Form = 'Capsule'; Strength = '50 mg'; Unit = 'capsule'; Route = 'oral'; Schedule = 'H'; Batch = 'B-TRAM-01'; Expiry = '2028-06-30'; Qty = 80; Reorder = 15; Price = 12.0; Location = 'Pharmacy Main' },
  @{ Code = 'ONDA-4'; Name = 'Ondansetron'; Generic = 'Ondansetron'; Category = 'Antiemetic'; Form = 'Tablet'; Strength = '4 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-ONDA-01'; Expiry = '2028-10-31'; Qty = 260; Reorder = 40; Price = 5.5; Location = 'Pharmacy Main' },
  @{ Code = 'PANT-40'; Name = 'Pantoprazole'; Generic = 'Pantoprazole'; Category = 'Gastro'; Form = 'Tablet'; Strength = '40 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-PANT-01'; Expiry = '2028-07-31'; Qty = 320; Reorder = 40; Price = 6.0; Location = 'Pharmacy Main' },
  @{ Code = 'DOM-10'; Name = 'Domperidone'; Generic = 'Domperidone'; Category = 'Antiemetic'; Form = 'Tablet'; Strength = '10 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-DOM-01'; Expiry = '2028-03-31'; Qty = 160; Reorder = 20; Price = 4.0; Location = 'Pharmacy Main' },
  @{ Code = 'MET-500'; Name = 'Metformin'; Generic = 'Metformin'; Category = 'Antidiabetic'; Form = 'Tablet'; Strength = '500 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-MET-01'; Expiry = '2028-08-31'; Qty = 500; Reorder = 60; Price = 2.8; Location = 'Pharmacy Main' },
  @{ Code = 'GLIM-2'; Name = 'Glimepiride'; Generic = 'Glimepiride'; Category = 'Antidiabetic'; Form = 'Tablet'; Strength = '2 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-GLIM-01'; Expiry = '2028-04-30'; Qty = 180; Reorder = 25; Price = 4.5; Location = 'Pharmacy Main' },
  @{ Code = 'INSULIN-R'; Name = 'Insulin Human'; Generic = 'Human Regular Insulin'; Category = 'Antidiabetic'; Form = 'Injection'; Strength = '100 IU/mL'; Unit = 'vial'; Route = 'SC'; Schedule = 'H'; Batch = 'B-INSULIN-01'; Expiry = '2027-10-31'; Qty = 60; Reorder = 10; Price = 185.0; Location = 'Pharmacy Cold Room' },
  @{ Code = 'AMLO-5'; Name = 'Amlodipine'; Generic = 'Amlodipine'; Category = 'Antihypertensive'; Form = 'Tablet'; Strength = '5 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-AMLO-01'; Expiry = '2028-09-30'; Qty = 420; Reorder = 50; Price = 2.2; Location = 'Pharmacy Main' },
  @{ Code = 'TELMI-40'; Name = 'Telmisartan'; Generic = 'Telmisartan'; Category = 'Antihypertensive'; Form = 'Tablet'; Strength = '40 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-TELMI-01'; Expiry = '2028-06-30'; Qty = 240; Reorder = 30; Price = 5.0; Location = 'Pharmacy Main' },
  @{ Code = 'LOSAR-50'; Name = 'Losartan'; Generic = 'Losartan'; Category = 'Antihypertensive'; Form = 'Tablet'; Strength = '50 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-LOSAR-01'; Expiry = '2028-05-31'; Qty = 180; Reorder = 25; Price = 4.2; Location = 'Pharmacy Main' },
  @{ Code = 'ATORVA-10'; Name = 'Atorvastatin'; Generic = 'Atorvastatin'; Category = 'Statin'; Form = 'Tablet'; Strength = '10 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-ATORVA-01'; Expiry = '2028-11-30'; Qty = 300; Reorder = 40; Price = 4.8; Location = 'Pharmacy Main' },
  @{ Code = 'ROSUVA-10'; Name = 'Rosuvastatin'; Generic = 'Rosuvastatin'; Category = 'Statin'; Form = 'Tablet'; Strength = '10 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-ROSUVA-01'; Expiry = '2028-07-31'; Qty = 160; Reorder = 20; Price = 8.5; Location = 'Pharmacy Main' },
  @{ Code = 'ASA-75'; Name = 'Aspirin'; Generic = 'Aspirin'; Category = 'Antiplatelet'; Form = 'Tablet'; Strength = '75 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-ASA-01'; Expiry = '2028-12-31'; Qty = 300; Reorder = 40; Price = 1.8; Location = 'Pharmacy Main' },
  @{ Code = 'CLOPI-75'; Name = 'Clopidogrel'; Generic = 'Clopidogrel'; Category = 'Antiplatelet'; Form = 'Tablet'; Strength = '75 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-CLOPI-01'; Expiry = '2028-08-31'; Qty = 180; Reorder = 25; Price = 6.5; Location = 'Pharmacy Main' },
  @{ Code = 'FURO-40'; Name = 'Furosemide'; Generic = 'Furosemide'; Category = 'Diuretic'; Form = 'Tablet'; Strength = '40 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-FURO-01'; Expiry = '2028-02-28'; Qty = 220; Reorder = 30; Price = 2.0; Location = 'Pharmacy Main' },
  @{ Code = 'SPIRO-25'; Name = 'Spironolactone'; Generic = 'Spironolactone'; Category = 'Diuretic'; Form = 'Tablet'; Strength = '25 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-SPIRO-01'; Expiry = '2028-03-31'; Qty = 140; Reorder = 20; Price = 3.5; Location = 'Pharmacy Main' },
  @{ Code = 'THYRO-50'; Name = 'Levothyroxine'; Generic = 'Levothyroxine'; Category = 'Hormone'; Form = 'Tablet'; Strength = '50 mcg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-THYRO-01'; Expiry = '2028-10-31'; Qty = 260; Reorder = 30; Price = 2.6; Location = 'Pharmacy Main' },
  @{ Code = 'PRED-10'; Name = 'Prednisolone'; Generic = 'Prednisolone'; Category = 'Steroid'; Form = 'Tablet'; Strength = '10 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-PRED-01'; Expiry = '2028-06-30'; Qty = 160; Reorder = 20; Price = 3.0; Location = 'Pharmacy Main' },
  @{ Code = 'DEXA-4'; Name = 'Dexamethasone'; Generic = 'Dexamethasone'; Category = 'Steroid'; Form = 'Injection'; Strength = '4 mg/mL'; Unit = 'ampoule'; Route = 'IV'; Schedule = 'H'; Batch = 'B-DEXA-01'; Expiry = '2028-04-30'; Qty = 120; Reorder = 20; Price = 12.0; Location = 'Pharmacy Main' },
  @{ Code = 'SALB-2'; Name = 'Salbutamol'; Generic = 'Salbutamol'; Category = 'Respiratory'; Form = 'Inhaler'; Strength = '100 mcg'; Unit = 'inhaler'; Route = 'inhalation'; Schedule = 'H'; Batch = 'B-SALB-01'; Expiry = '2028-05-31'; Qty = 90; Reorder = 15; Price = 135.0; Location = 'Pharmacy Main' },
  @{ Code = 'BUDES-200'; Name = 'Budesonide'; Generic = 'Budesonide'; Category = 'Respiratory'; Form = 'Inhaler'; Strength = '200 mcg'; Unit = 'inhaler'; Route = 'inhalation'; Schedule = 'H'; Batch = 'B-BUDES-01'; Expiry = '2028-09-30'; Qty = 80; Reorder = 12; Price = 210.0; Location = 'Pharmacy Main' },
  @{ Code = 'MONT-10'; Name = 'Montelukast'; Generic = 'Montelukast'; Category = 'Respiratory'; Form = 'Tablet'; Strength = '10 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-MONT-01'; Expiry = '2028-07-31'; Qty = 150; Reorder = 20; Price = 9.5; Location = 'Pharmacy Main' },
  @{ Code = 'CETI-10'; Name = 'Cetirizine'; Generic = 'Cetirizine'; Category = 'Antihistamine'; Form = 'Tablet'; Strength = '10 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'OTC'; Batch = 'B-CETI-01'; Expiry = '2028-08-31'; Qty = 200; Reorder = 25; Price = 1.5; Location = 'Pharmacy Main' },
  @{ Code = 'DIAZ-5'; Name = 'Diazepam'; Generic = 'Diazepam'; Category = 'Sedative'; Form = 'Tablet'; Strength = '5 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-DIAZ-01'; Expiry = '2028-01-31'; Qty = 40; Reorder = 8; Price = 12.0; Location = 'Pharmacy Controlled' },
  @{ Code = 'AMIT-10'; Name = 'Amitriptyline'; Generic = 'Amitriptyline'; Category = 'Neuro'; Form = 'Tablet'; Strength = '10 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-AMIT-01'; Expiry = '2028-04-30'; Qty = 120; Reorder = 20; Price = 3.2; Location = 'Pharmacy Main' },
  @{ Code = 'TAMSU-0.4'; Name = 'Tamsulosin'; Generic = 'Tamsulosin'; Category = 'Urology'; Form = 'Capsule'; Strength = '0.4 mg'; Unit = 'capsule'; Route = 'oral'; Schedule = 'H'; Batch = 'B-TAMSU-01'; Expiry = '2028-06-30'; Qty = 100; Reorder = 15; Price = 7.5; Location = 'Pharmacy Main' },
  @{ Code = 'WARF-5'; Name = 'Warfarin'; Generic = 'Warfarin'; Category = 'Anticoagulant'; Form = 'Tablet'; Strength = '5 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-WARF-01'; Expiry = '2028-03-31'; Qty = 90; Reorder = 15; Price = 5.0; Location = 'Pharmacy Main' },
  @{ Code = 'ENOX-40'; Name = 'Enoxaparin'; Generic = 'Enoxaparin'; Category = 'Anticoagulant'; Form = 'Injection'; Strength = '40 mg/0.4 mL'; Unit = 'syringe'; Route = 'SC'; Schedule = 'H'; Batch = 'B-ENOX-01'; Expiry = '2027-12-31'; Qty = 70; Reorder = 12; Price = 320.0; Location = 'Pharmacy Cold Room' },
  @{ Code = 'NORAD-4'; Name = 'Noradrenaline'; Generic = 'Noradrenaline'; Category = 'ICU'; Form = 'Injection'; Strength = '4 mg/4 mL'; Unit = 'ampoule'; Route = 'IV'; Schedule = 'H'; Batch = 'B-NORAD-01'; Expiry = '2027-11-30'; Qty = 60; Reorder = 10; Price = 48.0; Location = 'ICU Stock' },
  @{ Code = 'ORS-01'; Name = 'ORS'; Generic = 'Oral Rehydration Salts'; Category = 'Electrolyte'; Form = 'Sachet'; Strength = '20.5 g'; Unit = 'sachet'; Route = 'oral'; Schedule = 'OTC'; Batch = 'B-ORS-01'; Expiry = '2028-12-31'; Qty = 400; Reorder = 50; Price = 12.0; Location = 'Pharmacy Main' },
  @{ Code = 'IRON-FA'; Name = 'Iron Folic Acid'; Generic = 'Ferrous Fumarate + Folic Acid'; Category = 'Supplement'; Form = 'Tablet'; Strength = '100 mg + 500 mcg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'OTC'; Batch = 'B-IRONFA-01'; Expiry = '2028-11-30'; Qty = 300; Reorder = 40; Price = 2.4; Location = 'Pharmacy Main' },
  @{ Code = 'CALCIUM-500'; Name = 'Calcium Carbonate'; Generic = 'Calcium Carbonate + Vitamin D3'; Category = 'Supplement'; Form = 'Tablet'; Strength = '500 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'OTC'; Batch = 'B-CALCIUM-01'; Expiry = '2028-10-31'; Qty = 260; Reorder = 35; Price = 3.0; Location = 'Pharmacy Main' },
  @{ Code = 'VITD-60K'; Name = 'Vitamin D3'; Generic = 'Cholecalciferol'; Category = 'Supplement'; Form = 'Sachet'; Strength = '60000 IU'; Unit = 'sachet'; Route = 'oral'; Schedule = 'OTC'; Batch = 'B-VITD-01'; Expiry = '2028-09-30'; Qty = 120; Reorder = 20; Price = 35.0; Location = 'Pharmacy Main' },
  @{ Code = 'ZINC-20'; Name = 'Zinc Sulphate'; Generic = 'Zinc Sulphate'; Category = 'Supplement'; Form = 'Dispersible Tablet'; Strength = '20 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'OTC'; Batch = 'B-ZINC-01'; Expiry = '2028-07-31'; Qty = 200; Reorder = 25; Price = 1.2; Location = 'Pharmacy Main' },
  @{ Code = 'ALBEN-400'; Name = 'Albendazole'; Generic = 'Albendazole'; Category = 'Antiparasitic'; Form = 'Tablet'; Strength = '400 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'OTC'; Batch = 'B-ALBEN-01'; Expiry = '2028-05-31'; Qty = 150; Reorder = 20; Price = 4.0; Location = 'Pharmacy Main' },
  @{ Code = 'FLUCO-150'; Name = 'Fluconazole'; Generic = 'Fluconazole'; Category = 'Antifungal'; Form = 'Tablet'; Strength = '150 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-FLUCO-01'; Expiry = '2028-08-31'; Qty = 100; Reorder = 15; Price = 14.0; Location = 'Pharmacy Main' },
  @{ Code = 'ACYCLO-400'; Name = 'Acyclovir'; Generic = 'Acyclovir'; Category = 'Antiviral'; Form = 'Tablet'; Strength = '400 mg'; Unit = 'tablet'; Route = 'oral'; Schedule = 'H'; Batch = 'B-ACYCLO-01'; Expiry = '2028-06-30'; Qty = 90; Reorder = 15; Price = 11.0; Location = 'Pharmacy Main' }
)

$existingDrugs = @()
for ($pg = 0; $pg -lt 10; $pg++) {
  $batch = @(GetList "/master-data/drugs?size=200&page=$pg" $adminToken)
  if ($batch.Count -eq 0) { break }
  $existingDrugs += $batch
  if ($batch.Count -lt 200) { break }
}
$drugMap = @{}; foreach ($d in $existingDrugs) { if ($d.code) { $drugMap[$d.code] = $d } }
foreach ($d in $drugSpecs) {
  if (-not $drugMap.ContainsKey($d.Code)) {
    $body = @{
      code = $d.Code; name = $d.Name; genericName = $d.Generic; category = $d.Category; form = $d.Form; strength = $d.Strength
      unit = $d.Unit; route = $d.Route; schedule = $d.Schedule; isControlled = $false
      isAntibiotic = [bool]($d.ContainsKey('Antibiotic') -and $d.Antibiotic); requiresPrescription = ($d.Schedule -ne 'OTC'); isActive = $true
    }
    $created = Api POST '/master-data/drugs' $body $adminToken
    if ($created) { $drugMap[$d.Code] = $created; Bump 'drugsCreated' }
  }
}

$labSpecs = @(
  @{ Code = 'DEMO-CBC'; Name = 'Complete blood count'; Cat = 'Haematology'; Spec = 'EDTA blood'; Unit = '10^9/L'; Range = '4.0-11.0'; Urgent = $true; Low = 1.5; High = 30.0 },
  @{ Code = 'ESR'; Name = 'Erythrocyte sedimentation rate'; Cat = 'Haematology'; Spec = 'EDTA blood'; Unit = 'mm/hr'; Range = '0-20'; Urgent = $false },
  @{ Code = 'LFT'; Name = 'Liver function test'; Cat = 'Biochemistry'; Spec = 'Serum'; Unit = 'U/L'; Range = 'AST 10-40, ALT 10-40'; Urgent = $false },
  @{ Code = 'KFT'; Name = 'Kidney function test'; Cat = 'Biochemistry'; Spec = 'Serum'; Unit = 'mg/dL'; Range = 'Urea 15-40, Creat 0.6-1.2'; Urgent = $true; Low = 0.2; High = 8.0 },
  @{ Code = 'HBA1C'; Name = 'Glycated haemoglobin (HbA1c)'; Cat = 'Biochemistry'; Spec = 'EDTA blood'; Unit = '%'; Range = '4.0-5.6'; Urgent = $false },
  @{ Code = 'LIPID'; Name = 'Lipid profile'; Cat = 'Biochemistry'; Spec = 'Serum'; Unit = 'mg/dL'; Range = 'Total chol <200, LDL <100'; Urgent = $false },
  @{ Code = 'TSH'; Name = 'Thyroid stimulating hormone'; Cat = 'Hormone'; Spec = 'Serum'; Unit = 'mIU/L'; Range = '0.4-4.0'; Urgent = $false },
  @{ Code = 'T3'; Name = 'Triiodothyronine (T3)'; Cat = 'Hormone'; Spec = 'Serum'; Unit = 'ng/dL'; Range = '80-200'; Urgent = $false },
  @{ Code = 'T4'; Name = 'Thyroxine (T4)'; Cat = 'Hormone'; Spec = 'Serum'; Unit = 'mcg/dL'; Range = '5.0-12.0'; Urgent = $false },
  @{ Code = 'URINE-RE'; Name = 'Urine routine examination'; Cat = 'Urine'; Spec = 'Midstream urine'; Unit = 'pH'; Range = '4.5-8.0'; Urgent = $false },
  @{ Code = 'URINE-CS'; Name = 'Urine culture and sensitivity'; Cat = 'Microbiology'; Spec = 'Midstream urine'; Unit = 'CFU/mL'; Range = '<10^5'; Urgent = $false },
  @{ Code = 'BLOOD-CS'; Name = 'Blood culture and sensitivity'; Cat = 'Microbiology'; Spec = 'Blood'; Unit = 'CFU/mL'; Range = 'No growth'; Urgent = $true },
  @{ Code = 'CRP'; Name = 'C-reactive protein'; Cat = 'Biochemistry'; Spec = 'Serum'; Unit = 'mg/L'; Range = '0-5'; Urgent = $true },
  @{ Code = 'PT-INR'; Name = 'Prothrombin time with INR'; Cat = 'Haematology'; Spec = 'Citrate blood'; Unit = 'INR'; Range = '0.8-1.2'; Urgent = $true },
  @{ Code = 'APTT'; Name = 'Activated partial thromboplastin time'; Cat = 'Haematology'; Spec = 'Citrate blood'; Unit = 'sec'; Range = '25-35'; Urgent = $true },
  @{ Code = 'TROP-I'; Name = 'Troponin I (high sensitivity)'; Cat = 'Cardiac'; Spec = 'Serum'; Unit = 'ng/mL'; Range = '0-0.04'; Urgent = $true; Low = 0; High = 1.0 },
  @{ Code = 'D-DIMER'; Name = 'D-dimer'; Cat = 'Haematology'; Spec = 'Citrate blood'; Unit = 'ng/mL'; Range = '0-500'; Urgent = $true },
  @{ Code = 'ABG'; Name = 'Arterial blood gas'; Cat = 'Critical care'; Spec = 'Arterial blood'; Unit = 'mmHg'; Range = 'pH 7.35-7.45, PaO2 80-100'; Urgent = $true },
  @{ Code = 'ELECTROLYTES'; Name = 'Serum electrolytes'; Cat = 'Biochemistry'; Spec = 'Serum'; Unit = 'mmol/L'; Range = 'Na 135-145, K 3.5-5.1'; Urgent = $true; Low = 2.5; High = 6.5 },
  @{ Code = 'RBS'; Name = 'Random blood sugar'; Cat = 'Biochemistry'; Spec = 'Plasma'; Unit = 'mg/dL'; Range = '70-140'; Urgent = $true },
  @{ Code = 'FBS'; Name = 'Fasting blood sugar'; Cat = 'Biochemistry'; Spec = 'Plasma'; Unit = 'mg/dL'; Range = '70-100'; Urgent = $false },
  @{ Code = 'PPBS'; Name = 'Post-prandial blood sugar'; Cat = 'Biochemistry'; Spec = 'Plasma'; Unit = 'mg/dL'; Range = '70-140'; Urgent = $false },
  @{ Code = 'VIT-D'; Name = 'Vitamin D (25-OH)'; Cat = 'Hormone'; Spec = 'Serum'; Unit = 'ng/mL'; Range = '30-100'; Urgent = $false },
  @{ Code = 'VIT-B12'; Name = 'Vitamin B12'; Cat = 'Hormone'; Spec = 'Serum'; Unit = 'pg/mL'; Range = '200-900'; Urgent = $false },
  @{ Code = 'FERRITIN'; Name = 'Serum ferritin'; Cat = 'Biochemistry'; Spec = 'Serum'; Unit = 'ng/mL'; Range = '15-200'; Urgent = $false },
  @{ Code = 'DENGUE-NS1'; Name = 'Dengue NS1 antigen'; Cat = 'Serology'; Spec = 'Serum'; Unit = 'index'; Range = '<0.9 negative'; Urgent = $true },
  @{ Code = 'WIDAL'; Name = 'Widal test'; Cat = 'Serology'; Spec = 'Serum'; Unit = 'titre'; Range = '<1:80'; Urgent = $false },
  @{ Code = 'HIV'; Name = 'HIV 1 and 2 antibodies'; Cat = 'Serology'; Spec = 'Serum'; Unit = 'index'; Range = 'Non-reactive'; Urgent = $false },
  @{ Code = 'HBSAG'; Name = 'Hepatitis B surface antigen'; Cat = 'Serology'; Spec = 'Serum'; Unit = 'index'; Range = 'Non-reactive'; Urgent = $false },
  @{ Code = 'BETA-HCG'; Name = 'Beta human chorionic gonadotropin'; Cat = 'Hormone'; Spec = 'Serum'; Unit = 'mIU/mL'; Range = '<5 non-pregnant'; Urgent = $true },
  @{ Code = 'PSA'; Name = 'Prostate specific antigen'; Cat = 'Tumour marker'; Spec = 'Serum'; Unit = 'ng/mL'; Range = '0-4'; Urgent = $false },
  @{ Code = 'STOOL-RE'; Name = 'Stool routine examination'; Cat = 'Microbiology'; Spec = 'Stool'; Unit = 'hpf'; Range = 'No ova or cysts'; Urgent = $false }
)
$existingLabs = @()
for ($pg = 0; $pg -lt 10; $pg++) {
  $batch = @(GetList "/master-data/lab-tests?size=200&page=$pg" $adminToken)
  if ($batch.Count -eq 0) { break }
  $existingLabs += $batch
  if ($batch.Count -lt 200) { break }
}
$labCodes = @{}; foreach ($l in $existingLabs) { if ($l.code) { $labCodes[$l.code] = $l } }
foreach ($t in $labSpecs) {
  if (-not $labCodes.ContainsKey($t.Code)) {
    $body = @{
      code = $t.Code; name = $t.Name; category = $t.Cat; specimenType = $t.Spec; unit = $t.Unit; referenceRange = $t.Range
      isUrgent = [bool]$t.Urgent; isActive = $true; criticalSlaMinutes = 60
    }
    if ($t.ContainsKey('Low')) { $body['criticalLow'] = $t.Low }
    if ($t.ContainsKey('High')) { $body['criticalHigh'] = $t.High }
    $created = Api POST '/master-data/lab-tests' $body $adminToken
    if ($created) { $labCodes[$t.Code] = $created; Bump 'labTestsCreated' }
  }
}

$imagingSpecs = @(
  @{ Code = 'IMG-XR-CHEST'; Name = 'X-ray Chest PA'; Modality = 'DX'; Part = 'CHEST'; Prep = 'Remove metal objects'; Price = 500 },
  @{ Code = 'IMG-XR-KNEE'; Name = 'X-ray Right Knee AP/Lateral'; Modality = 'DR'; Part = 'RIGHT KNEE'; Prep = 'None'; Price = 600 },
  @{ Code = 'IMG-USG-ABD'; Name = 'Ultrasound Abdomen and Pelvis'; Modality = 'US'; Part = 'ABDOMEN'; Prep = 'Fasting 6 hours'; Price = 1400 },
  @{ Code = 'IMG-USG-OBS'; Name = 'Obstetric Ultrasound'; Modality = 'US'; Part = 'OBSTETRIC'; Prep = 'Full bladder if early pregnancy'; Price = 1600 },
  @{ Code = 'IMG-CT-HEAD'; Name = 'CT Scan Brain Plain'; Modality = 'CT'; Part = 'HEAD'; Prep = 'No oral contrast'; Price = 4500 },
  @{ Code = 'IMG-CT-ABD'; Name = 'CT Scan Abdomen Contrast'; Modality = 'CT'; Part = 'ABDOMEN'; Prep = 'Fasting 4 hours, creatinine check'; Price = 7500 },
  @{ Code = 'IMG-MRI-BRAIN'; Name = 'MRI Brain Plain'; Modality = 'MR'; Part = 'BRAIN'; Prep = 'MRI safety screening'; Price = 9500 },
  @{ Code = 'IMG-MRI-SPINE'; Name = 'MRI Lumbar Spine'; Modality = 'MR'; Part = 'LUMBAR SPINE'; Prep = 'MRI safety screening'; Price = 10500 },
  @{ Code = 'IMG-MAMMO'; Name = 'Mammography Bilateral'; Modality = 'MG'; Part = 'BREAST'; Prep = 'Avoid deodorant'; Price = 2800 },
  @{ Code = 'IMG-DEXA'; Name = 'DEXA Bone Density Scan'; Modality = 'DX'; Part = 'SPINE HIP'; Prep = 'None'; Price = 3200 }
)
$existingImg = @(GetList '/master-data/imaging-procedures?size=500' $adminToken)
$imgCodes = @{}; foreach ($i in $existingImg) { if ($i.code) { $imgCodes[$i.code] = $i } }
foreach ($im in $imagingSpecs) {
  if (-not $imgCodes.ContainsKey($im.Code)) {
    $r = Api POST '/master-data/imaging-procedures' @{
      code = $im.Code; name = $im.Name; modality = $im.Modality; bodyPart = $im.Part; preparation = $im.Prep; priceInr = $im.Price; isActive = $true
    } $adminToken
    if ($r) { Bump 'imagingCreated' }
  }
}

$procedureSpecs = @(
  @{ Code = 'PROC-LAP-CHOLE'; Name = 'Laparoscopic cholecystectomy'; Cat = 'Surgical' },
  @{ Code = 'PROC-TURP'; Name = 'Transurethral resection of prostate'; Cat = 'Surgical' },
  @{ Code = 'PROC-ORIF-TIBIA'; Name = 'ORIF right tibia'; Cat = 'Orthopaedic' },
  @{ Code = 'PROC-LSCS'; Name = 'Lower segment caesarean section'; Cat = 'Obstetric' },
  @{ Code = 'PROC-APPEND'; Name = 'Laparoscopic appendectomy'; Cat = 'Surgical' },
  @{ Code = 'PROC-ANGIO'; Name = 'Coronary angioplasty'; Cat = 'Cardiac' },
  @{ Code = 'PROC-DIALYSIS'; Name = 'Haemodialysis session'; Cat = 'Nephrology' },
  @{ Code = 'PROC-PHYSIO'; Name = 'Physiotherapy session'; Cat = 'Rehabilitation' }
)
$existingProc = @(GetList '/master-data/procedure-codes?size=500' $adminToken)
$procCodes = @{}; foreach ($p in $existingProc) { if ($p.code) { $procCodes[$p.code] = $true } }
foreach ($p in $procedureSpecs) {
  if (-not $procCodes.ContainsKey($p.Code)) {
    $r = Api POST '/master-data/procedure-codes' @{ code = $p.Code; name = $p.Name; system = 'CPT'; category = $p.Cat; isActive = $true } $adminToken
    if ($r) { Bump 'proceduresCreated' }
  }
}

$diagSpecs = @(
  @{ Code = 'J18.9'; Name = 'Pneumonia, unspecified organism'; Chapter = 'Respiratory' },
  @{ Code = 'K35.8'; Name = 'Acute appendicitis'; Chapter = 'Digestive' },
  @{ Code = 'N18.5'; Name = 'Chronic kidney disease, stage 5'; Chapter = 'Genitourinary' },
  @{ Code = 'N40'; Name = 'Benign prostatic hyperplasia'; Chapter = 'Genitourinary' },
  @{ Code = 'I21.9'; Name = 'Acute myocardial infarction, unspecified'; Chapter = 'Circulatory' },
  @{ Code = 'I63.9'; Name = 'Cerebral infarction, unspecified'; Chapter = 'Circulatory' },
  @{ Code = 'A90'; Name = 'Dengue fever'; Chapter = 'Infectious' },
  @{ Code = 'O80'; Name = 'Encounter for full-term uncomplicated delivery'; Chapter = 'Pregnancy' },
  @{ Code = 'S72.0'; Name = 'Fracture of neck of femur'; Chapter = 'Injury' },
  @{ Code = 'E11.65'; Name = 'Type 2 diabetes mellitus with hyperglycaemia'; Chapter = 'Endocrine' },
  @{ Code = 'C50.9'; Name = 'Malignant neoplasm of breast, unspecified'; Chapter = 'Neoplasms' },
  @{ Code = 'K80.2'; Name = 'Calculus of gallbladder without cholecystitis'; Chapter = 'Digestive' },
  @{ Code = 'I10'; Name = 'Essential (primary) hypertension'; Chapter = 'Circulatory' },
  @{ Code = 'I25.9'; Name = 'Chronic ischaemic heart disease, unspecified'; Chapter = 'Circulatory' },
  @{ Code = 'E11.9'; Name = 'Type 2 diabetes mellitus without complications'; Chapter = 'Endocrine' },
  @{ Code = 'E03.9'; Name = 'Hypothyroidism, unspecified'; Chapter = 'Endocrine' },
  @{ Code = 'G43.909'; Name = 'Migraine, unspecified, without status migrainosus'; Chapter = 'Nervous' },
  @{ Code = 'H66.90'; Name = 'Otitis media, unspecified'; Chapter = 'Ear' },
  @{ Code = 'J02.9'; Name = 'Acute pharyngitis, unspecified'; Chapter = 'Respiratory' },
  @{ Code = 'J06.9'; Name = 'Acute upper respiratory infection, unspecified'; Chapter = 'Respiratory' },
  @{ Code = 'J44.9'; Name = 'Chronic obstructive pulmonary disease, unspecified'; Chapter = 'Respiratory' },
  @{ Code = 'J45.909'; Name = 'Unspecified asthma, uncomplicated'; Chapter = 'Respiratory' },
  @{ Code = 'R50.9'; Name = 'Fever, unspecified'; Chapter = 'Symptoms' },
  @{ Code = 'Z00.0'; Name = 'Encounter for general adult medical examination'; Chapter = 'Factors' },
  @{ Code = 'Z33.1'; Name = 'Pregnant state, incidental'; Chapter = 'Factors' }
)
$existingDiag = @(GetList '/master-data/diagnosis-codes?size=500' $adminToken)
$diagCodes = @{}; foreach ($d in $existingDiag) { if ($d.code) { $diagCodes[$d.code] = $true } }
foreach ($d in $diagSpecs) {
  if (-not $diagCodes.ContainsKey($d.Code)) {
    $r = Api POST '/master-data/diagnosis-codes' @{ code = $d.Code; name = $d.Name; system = 'ICD-10'; chapter = $d.Chapter; isActive = $true } $adminToken
    if ($r) { Bump 'diagnosisCodesCreated' }
  }
}

$chargeSpecs = @(
  @{ Code = 'CHG-CONS-OPD'; Name = 'OPD Consultation'; Cat = 'consultation'; Price = 800 },
  @{ Code = 'CHG-CONS-FU'; Name = 'Follow-up Consultation'; Cat = 'consultation'; Price = 500 },
  @{ Code = 'CHG-CONS-ER'; Name = 'Emergency Consultation'; Cat = 'consultation'; Price = 1200 },
  @{ Code = 'CHG-BED-GEN'; Name = 'General Ward Bed Charge'; Cat = 'room'; Price = 1500 },
  @{ Code = 'CHG-BED-SEMI'; Name = 'Semi-Private Room Charge'; Cat = 'room'; Price = 3000 },
  @{ Code = 'CHG-BED-PVT'; Name = 'Private Room Charge'; Cat = 'room'; Price = 5000 },
  @{ Code = 'CHG-BED-ICU'; Name = 'ICU Bed Charge'; Cat = 'room'; Price = 7500 },
  @{ Code = 'CHG-LAB-CBC'; Name = 'Complete Blood Count'; Cat = 'laboratory'; Price = 300 },
  @{ Code = 'CHG-LAB-LFT'; Name = 'Liver Function Test'; Cat = 'laboratory'; Price = 650 },
  @{ Code = 'CHG-LAB-KFT'; Name = 'Kidney Function Test'; Cat = 'laboratory'; Price = 650 },
  @{ Code = 'CHG-RAD-XR'; Name = 'X-ray Chest'; Cat = 'radiology'; Price = 500 },
  @{ Code = 'CHG-RAD-USG'; Name = 'Ultrasound Abdomen'; Cat = 'radiology'; Price = 1400 },
  @{ Code = 'CHG-PROC-OT'; Name = 'Operation Theatre Charges'; Cat = 'procedure'; Price = 8500 },
  @{ Code = 'CHG-PHARM'; Name = 'Pharmacy Charges'; Cat = 'pharmacy'; Price = 250 }
)
$existingCharges = @()
for ($pg = 0; $pg -lt 10; $pg++) {
  $batch = @(GetList "/master-data/charge-items?size=200&page=$pg" $adminToken)
  if ($batch.Count -eq 0) { break }
  $existingCharges += $batch
  if ($batch.Count -lt 200) { break }
}
$chargeCodes = @{}; foreach ($c in $existingCharges) { if ($c.code) { $chargeCodes[$c.code] = $true } }
foreach ($c in $chargeSpecs) {
  if (-not $chargeCodes.ContainsKey($c.Code)) {
    $r = Api POST '/master-data/charge-items' @{ code = $c.Code; name = $c.Name; category = $c.Cat; priceInr = $c.Price; taxRate = 0; isActive = $true } $adminToken
    if ($r) { Bump 'chargeItemsCreated' }
  }
}

# --- pharmacy stock and formulary per hospital ------------------------------
foreach ($key in $H.Keys) {
  $hosp = $H[$key]
  $pharmToken = if ($key -eq 'DEMO') { DemoToken 'pharmacy' } else { $script:BranchTokens[$key]['pharmacist'] }
  if (-not $pharmToken) { continue }
  $stockRows = @(GetList '/pharmacy/stock' $pharmToken)
  $stockKeys = @{}; foreach ($s in $stockRows) { if ($s.drugCode) { $stockKeys["$($s.drugCode)|$($s.batchNumber)"] = $s } }
  $formulary = @(GetList '/pharmacy/formulary' $pharmToken)
  $formIds = @{}; foreach ($f in $formulary) { if ($f.drugId) { $formIds["$($f.drugId)"] = $true } }
  $limit = if ($key -eq 'DEMO') { $drugSpecs.Count } else { 24 }
  for ($i = 0; $i -lt $limit -and $i -lt $drugSpecs.Count; $i++) {
    $d = $drugSpecs[$i]
    $drugId = if ($drugMap.ContainsKey($d.Code)) { $drugMap[$d.Code].id } else { $null }
    $k = "$($d.Code)|$($d.Batch)"
    if (-not $stockKeys.ContainsKey($k)) {
      $body = @{
        hospitalId = $hosp.Id; drugCode = $d.Code; drugName = $d.Name; batchNumber = $d.Batch; expiryDate = $d.Expiry
        quantityOnHand = $d.Qty; reorderLevel = $d.Reorder; unitPrice = $d.Price; location = $d.Location; schedule = $d.Schedule
      }
      if ($drugId) { $body['drugId'] = $drugId }
      $r = Api POST '/pharmacy/stock' $body $pharmToken
      if ($r) { Bump 'stockLinesCreated' }
    }
    if ($drugId -and -not $formIds.ContainsKey("$drugId")) {
      $r = Api POST '/pharmacy/formulary' @{ drugId = $drugId; notes = 'Core hospital formulary' } $pharmToken
      if ($r) { $formIds["$drugId"] = $true; Bump 'formularyEntriesCreated' }
    }
  }
}

# --- tariffs, rate cards and packages ---------------------------------------
$tariffSpecs = @(
  @{ Code = 'CONS-OPD'; Name = 'OPD Consultation'; Cat = 'consultation'; Price = 800 },
  @{ Code = 'CONS-FU'; Name = 'Follow-up Consultation'; Cat = 'consultation'; Price = 500 },
  @{ Code = 'CONS-ER'; Name = 'Emergency Consultation'; Cat = 'consultation'; Price = 1200 },
  @{ Code = 'BED-GEN'; Name = 'General Ward Bed per day'; Cat = 'room'; Price = 1500 },
  @{ Code = 'BED-SEMI'; Name = 'Semi-Private Room per day'; Cat = 'room'; Price = 3000 },
  @{ Code = 'BED-PVT'; Name = 'Private Room per day'; Cat = 'room'; Price = 5000 },
  @{ Code = 'BED-ICU'; Name = 'ICU Bed per day'; Cat = 'room'; Price = 7500 },
  @{ Code = 'BED-NICU'; Name = 'NICU Bed per day'; Cat = 'room'; Price = 6000 },
  @{ Code = 'LAB-CBC'; Name = 'Complete Blood Count'; Cat = 'lab'; Price = 300 },
  @{ Code = 'LAB-LFT'; Name = 'Liver Function Test'; Cat = 'lab'; Price = 650 },
  @{ Code = 'LAB-KFT'; Name = 'Kidney Function Test'; Cat = 'lab'; Price = 650 },
  @{ Code = 'LAB-HBA1C'; Name = 'HbA1c'; Cat = 'lab'; Price = 450 },
  @{ Code = 'LAB-LIPID'; Name = 'Lipid Profile'; Cat = 'lab'; Price = 700 },
  @{ Code = 'LAB-TSH'; Name = 'Thyroid Function Test (TSH)'; Cat = 'lab'; Price = 350 },
  @{ Code = 'LAB-TROPI'; Name = 'Troponin I'; Cat = 'lab'; Price = 900 },
  @{ Code = 'RAD-XR-CHEST'; Name = 'X-ray Chest PA'; Cat = 'radiology'; Price = 500 },
  @{ Code = 'RAD-USG-ABD'; Name = 'Ultrasound Abdomen'; Cat = 'radiology'; Price = 1400 },
  @{ Code = 'RAD-CT-HEAD'; Name = 'CT Head Plain'; Cat = 'radiology'; Price = 4500 },
  @{ Code = 'RAD-MRI-BRAIN'; Name = 'MRI Brain Plain'; Cat = 'radiology'; Price = 9500 },
  @{ Code = 'PROC-OT-MAJOR'; Name = 'Major OT Charges'; Cat = 'procedure'; Price = 8500 },
  @{ Code = 'DIALYSIS-SESSION'; Name = 'Haemodialysis Session'; Cat = 'procedure'; Price = 2500 },
  @{ Code = 'PHYSIO-SESSION'; Name = 'Physiotherapy Session'; Cat = 'procedure'; Price = 600 },
  @{ Code = 'PHARM-DISP'; Name = 'Pharmacy Dispensing Charge'; Cat = 'pharmacy'; Price = 100 },
  @{ Code = 'AMBULANCE'; Name = 'Ambulance Charges'; Cat = 'service'; Price = 1500 }
)
$rateCardSpecs = @(
  @{ Payer = 'tpa'; Code = 'CONS-OPD'; Price = 720 },
  @{ Payer = 'tpa'; Code = 'LAB-CBC'; Price = 270 },
  @{ Payer = 'tpa'; Code = 'LAB-LFT'; Price = 585 },
  @{ Payer = 'cghs'; Code = 'CONS-OPD'; Price = 600 },
  @{ Payer = 'cghs'; Code = 'BED-GEN'; Price = 1200 },
  @{ Payer = 'cghs'; Code = 'LAB-CBC'; Price = 240 },
  @{ Payer = 'pmjay'; Code = 'CONS-OPD'; Price = 0 },
  @{ Payer = 'pmjay'; Code = 'BED-GEN'; Price = 0 },
  @{ Payer = 'pmjay'; Code = 'PROC-OT-MAJOR'; Price = 0 },
  @{ Payer = 'corporate'; Code = 'CONS-OPD'; Price = 760 },
  @{ Payer = 'corporate'; Code = 'RAD-XR-CHEST'; Price = 450 }
)
foreach ($key in $H.Keys) {
  $hosp = $H[$key]
  $billToken = if ($key -eq 'DEMO') { DemoToken 'billing' } else { $script:BranchTokens[$key]['billing'] }
  if (-not $billToken) { continue }
  $tariffs = @(GetList '/billing/tariffs' $billToken)
  $tariffCodes = @{}; foreach ($t in $tariffs) { if ($t.code) { $tariffCodes[$t.code] = $t } }
  foreach ($t in $tariffSpecs) {
    if (-not $tariffCodes.ContainsKey($t.Code)) {
      $r = Api POST '/billing/tariffs' @{ hospitalId = $hosp.Id; code = $t.Code; name = $t.Name; category = $t.Cat; priceInr = $t.Price; insuranceApplicable = $true; hsnCode = $(if ($t.Cat -eq 'room') { '9963' } elseif ($t.Cat -eq 'lab') { '9993' } else { '9993' }) } $billToken
      if ($r) { Bump 'tariffsCreated' }
    }
  }
  $cards = @(GetList '/billing/rate-cards' $billToken)
  $cardKeys = @{}; foreach ($c in $cards) { if ($c.payerClass -and $c.code) { $cardKeys["$($c.payerClass)|$($c.code)"] = $true } }
  foreach ($c in $rateCardSpecs) {
    if (-not $cardKeys.ContainsKey("$($c.Payer)|$($c.Code)")) {
      $r = Api POST '/billing/rate-cards' @{ hospitalId = $hosp.Id; payerClass = $c.Payer; code = $c.Code; priceInr = $c.Price } $billToken
      if ($r) { Bump 'rateCardsCreated' }
    }
  }
}
$demoBillToken = DemoToken 'billing'
if ($demoBillToken) {
  $packages = @(GetList '/billing/packages' $demoBillToken)
  $pkgCodes = @{}; foreach ($p in $packages) { if ($p.code) { $pkgCodes[$p.code] = $p } }
  $pkgSpecs = @(
    @{ Code = 'SEED-PMJAY-CATARACT'; Name = 'PM-JAY Cataract Package'; Scheme = 'PMJAY'; Price = 15000 },
    @{ Code = 'SEED-PMJAY-DELIVERY'; Name = 'PM-JAY Normal Delivery Package'; Scheme = 'PMJAY'; Price = 18000 },
    @{ Code = 'SEED-CGHS-CHOLE'; Name = 'CGHS Laparoscopic Cholecystectomy Package'; Scheme = 'CGHS'; Price = 42000 },
    @{ Code = 'SEED-CGHS-APPENDIX'; Name = 'CGHS Appendectomy Package'; Scheme = 'CGHS'; Price = 28000 }
  )
  foreach ($p in $pkgSpecs) {
    if (-not $pkgCodes.ContainsKey($p.Code)) {
      $created = Api POST '/billing/packages' @{ code = $p.Code; name = $p.Name; scheme = $p.Scheme; isActive = $true } $demoBillToken
      if ($created) {
        $null = Api POST "/billing/packages/$($created.id)/versions" @{ packageVersion = 1; priceInr = $p.Price; effectiveFrom = (Get-Date).ToString('yyyy-MM-dd') } $demoBillToken
        Bump 'packagesCreated'
      }
    }
  }
}

# --- staff directory ---------------------------------------------------------
$doctorUserId = (DemoMe 'doctor').userId
$employeeSpecs = @(
  @{ Code = 'DOC-1'; First = 'Arjun'; Last = 'Menon'; Gender = 'male'; Desig = 'Consultant Physician'; Dept = 'General Medicine'; Qual = 'MBBS, MD (Internal Medicine)'; License = 'RMP-1001'; User = $doctorUserId },
  @{ Code = 'DOC-2'; First = 'Kavita'; Last = 'Deshmukh'; Gender = 'female'; Desig = 'Consultant Cardiologist'; Dept = 'Cardiology'; Qual = 'MBBS, MD, DM (Cardiology)'; License = 'RMP-1002' },
  @{ Code = 'DOC-3'; First = 'Rohan'; Last = 'Kulkarni'; Gender = 'male'; Desig = 'Consultant Neurologist'; Dept = 'Neurology'; Qual = 'MBBS, MD, DM (Neurology)'; License = 'RMP-1003' },
  @{ Code = 'DOC-4'; First = 'Sneha'; Last = 'Iyer'; Gender = 'female'; Desig = 'Consultant Obstetrician & Gynaecologist'; Dept = 'Obstetrics & Gynaecology'; Qual = 'MBBS, MS (OBG)'; License = 'RMP-1004' },
  @{ Code = 'DOC-5'; First = 'Vikram'; Last = 'Patil'; Gender = 'male'; Desig = 'Consultant Orthopaedic Surgeon'; Dept = 'Orthopaedics'; Qual = 'MBBS, MS (Orthopaedics)'; License = 'RMP-1005' },
  @{ Code = 'DOC-6'; First = 'Ananya'; Last = 'Reddy'; Gender = 'female'; Desig = 'Consultant Paediatrician'; Dept = 'Paediatrics & NICU'; Qual = 'MBBS, MD (Paediatrics)'; License = 'RMP-1006' },
  @{ Code = 'DOC-7'; First = 'Imran'; Last = 'Shaikh'; Gender = 'male'; Desig = 'Consultant Nephrologist'; Dept = 'Nephrology & Dialysis'; Qual = 'MBBS, MD, DM (Nephrology)'; License = 'RMP-1007' },
  @{ Code = 'DOC-8'; First = 'Meera'; Last = 'Nair'; Gender = 'female'; Desig = 'Consultant Oncologist'; Dept = 'Oncology'; Qual = 'MBBS, MD, DM (Medical Oncology)'; License = 'RMP-1008' },
  @{ Code = 'DOC-9'; First = 'Sanjay'; Last = 'Gupta'; Gender = 'male'; Desig = 'Consultant Anaesthesiologist'; Dept = 'Anaesthesiology'; Qual = 'MBBS, MD (Anaesthesiology)'; License = 'RMP-1009' },
  @{ Code = 'DOC-10'; First = 'Priya'; Last = 'Sharma'; Gender = 'female'; Desig = 'Consultant Radiologist'; Dept = 'Radiology'; Qual = 'MBBS, MD (Radiology)'; License = 'RMP-1010' },
  @{ Code = 'DOC-11'; First = 'Neha'; Last = 'Joshi'; Gender = 'female'; Desig = 'Consultant Pathologist'; Dept = 'Pathology'; Qual = 'MBBS, MD (Pathology)'; License = 'RMP-1011' },
  @{ Code = 'NUR-1'; First = 'Lakshmi'; Last = 'Pillai'; Gender = 'female'; Desig = 'Nursing Superintendent'; Dept = 'Ward nursing'; Qual = 'GNM, BSc Nursing' },
  @{ Code = 'NUR-2'; First = 'Fatima'; Last = 'Khan'; Gender = 'female'; Desig = 'Staff Nurse - ICU'; Dept = 'Critical Care & ICU'; Qual = 'GNM' },
  @{ Code = 'NUR-3'; First = 'Deepa'; Last = 'Das'; Gender = 'female'; Desig = 'Staff Nurse - Maternity'; Dept = 'Obstetrics & Gynaecology'; Qual = 'GNM' },
  @{ Code = 'NUR-4'; First = 'Pooja'; Last = 'Verma'; Gender = 'female'; Desig = 'Staff Nurse - Paediatrics'; Dept = 'Paediatrics & NICU'; Qual = 'GNM' },
  @{ Code = 'PHAR-1'; First = 'Ravi'; Last = 'Kulkarni'; Gender = 'male'; Desig = 'Chief Pharmacist'; Dept = 'Pharmacy'; Qual = 'BPharm' },
  @{ Code = 'LAB-1'; First = 'Sunita'; Last = 'Rao'; Gender = 'female'; Desig = 'Senior Lab Technician'; Dept = 'Pathology'; Qual = 'DMLT' },
  @{ Code = 'RAD-1'; First = 'Amit'; Last = 'Singh'; Gender = 'male'; Desig = 'Radiographer'; Dept = 'Radiology'; Qual = 'BSc Radiography' },
  @{ Code = 'ADM-1'; First = 'Suresh'; Last = 'Chawla'; Gender = 'male'; Desig = 'Front Office Executive'; Dept = 'Reception and triage'; Qual = 'BCom' },
  @{ Code = 'FIN-1'; First = 'Nilesh'; Last = 'Bhatt'; Gender = 'male'; Desig = 'Finance Manager'; Dept = 'Finance'; Qual = 'MBA Finance, CA' }
)
$script:Employees = @{}
foreach ($key in $H.Keys) {
  $hosp = $H[$key]
  $existing = @(GetList "/master-data/employees?hospitalId=$($hosp.Id)&size=200" $adminToken)
  $empMap = @{}; foreach ($e in $existing) { if ($e.code) { $empMap[$e.code] = $e } }
  $specs = if ($key -eq 'DEMO') { $employeeSpecs } else {
    @(
      @{ Code = 'DOC-1'; First = 'Anand'; Last = 'Krishnan'; Gender = 'male'; Desig = 'Consultant Physician'; Dept = 'General Medicine'; Qual = 'MBBS, MD (Internal Medicine)'; License = $(if ($key -eq 'KOCHI') { 'KL-23456' } else { 'DL-34567' }); User = $script:BranchUsers[$key]['doctor'] },
      @{ Code = 'NUR-1'; First = 'Anitha'; Last = 'Thomas'; Gender = 'female'; Desig = 'Staff Nurse'; Dept = 'Ward nursing'; Qual = 'GNM' },
      @{ Code = 'PHAR-1'; First = 'Latha'; Last = 'Pillai'; Gender = 'female'; Desig = 'Pharmacist'; Dept = 'Pharmacy'; Qual = 'BPharm' },
      @{ Code = 'ADM-1'; First = 'Meera'; Last = 'Nair'; Gender = 'female'; Desig = 'Front Office Executive'; Dept = 'Reception and triage'; Qual = 'BCom' }
    )
  }
  foreach ($e in $specs) {
    if (-not $empMap.ContainsKey($e.Code)) {
      $body = @{
        hospitalId = $hosp.Id; code = $e.Code; firstName = $e.First; lastName = $e.Last; gender = $e.Gender
        designation = $e.Desig; department = $e.Dept; qualification = $e.Qual; phone = '+91 98765 43210'
        licenseExpiry = (Get-Date).AddYears(2).ToString('yyyy-MM-dd')
      }
      if ($e.License) { $body['licenseNumber'] = $e.License }
      if ($e.User) { $body['userId'] = $e.User }
      $created = Api POST '/master-data/employees' $body $adminToken
      if ($created) { $empMap[$e.Code] = $created; Bump 'employeesCreated' }
    }
  }
  if ($empMap.ContainsKey('DOC-1') -and $empMap['DOC-1'].id) {
    $linkedUserId = if ($key -eq 'DEMO') { $doctorUserId } else { $script:BranchUsers[$key]['doctor'] }
    if ($linkedUserId -and -not $empMap['DOC-1'].userId) {
      $linked = Api POST "/master-data/employees/$($empMap['DOC-1'].id)/user" @{ userId = $linkedUserId } $adminToken
      if ($linked) { $empMap['DOC-1'] = $linked; Bump 'employeeUserLinksCreated' }
    }
  }
  $script:Employees[$key] = $empMap
}

# --- HR: roster, shifts, credentials, leave, attendance (DEMO) ---------------
$hrToken = DemoToken 'hr'
if ($hrToken) {
  $weekStart = (Get-Date).Date.AddDays(-(([int](Get-Date).DayOfWeek + 6) % 7)).ToString('yyyy-MM-dd')
  $rosters = @(GetList '/hr/rosters' $hrToken)
  $roster = $rosters | Where-Object { $_.weekStart -eq $weekStart } | Select-Object -First 1
  $rosterNew = $false
  if (-not $roster) {
    $wardId = if ($script:WardIndex['DEMO'].ContainsKey('W-GEN')) { $script:WardIndex['DEMO']['W-GEN'].id } else { $null }
    $roster = Api POST '/hr/rosters' @{ weekStart = $weekStart; wardId = $wardId } $hrToken
    if ($roster) { Bump 'rostersCreated'; $rosterNew = $true }
  }
  if ($roster -and $rosterNew) {
    $staffCodes = @('NUR-1', 'NUR-2', 'NUR-3', 'NUR-4', 'DOC-1', 'DOC-2')
    $shiftCodes = @('EARLY', 'LATE', 'NIGHT')
    $idx = 0
    foreach ($code in $staffCodes) {
      if (-not $script:Employees['DEMO'].ContainsKey($code)) { continue }
      $empId = $script:Employees['DEMO'][$code].id
      for ($d = 0; $d -lt 7; $d++) {
        $shiftDate = (Get-Date).Date.AddDays(-(([int](Get-Date).DayOfWeek + 6) % 7) + $d).ToString('yyyy-MM-dd')
        $sc = $shiftCodes[($idx + $d) % 3]
        $role = if ($code -like 'DOC*') { 'doctor' } else { 'nurse' }
        Api POST "/hr/rosters/$($roster.id)/shifts" @{ employeeId = $empId; shiftDate = $shiftDate; shiftCode = $sc; role = $role; wardId = $roster.wardId } $hrToken | Out-Null
      }
      $idx++
    }
    if ($roster.status -eq 'DRAFT') {
      $pub = Api POST "/hr/rosters/$($roster.id)/publish" @{} $hrToken
      if ($pub) { Bump 'rostersPublished' }
    }
  }
  $creds = @(GetList '/hr/credentials' $hrToken)
  $credKeys = @{}; foreach ($c in $creds) { $credKeys["$($c.employeeId)|$($c.credentialType)"] = $true }
  foreach ($code in @('DOC-1', 'DOC-2', 'DOC-3', 'NUR-1', 'NUR-2')) {
    if (-not $script:Employees['DEMO'].ContainsKey($code)) { continue }
    $emp = $script:Employees['DEMO'][$code]
    $ctype = if ($code -like 'DOC*') { 'medical_license' } else { 'nursing_registration' }
    $k = "$($emp.id)|$ctype"
    if (-not $credKeys.ContainsKey($k)) {
      $r = Api POST '/hr/credentials' @{ employeeId = $emp.id; credentialType = $ctype; identifier = $(if ($emp.licenseNumber) { $emp.licenseNumber } else { "REG-$code" }); expiresOn = (Get-Date).AddYears(2).ToString('yyyy-MM-dd') } $hrToken
      if ($r) { Bump 'credentialsCreated' }
    }
  }
  $leaves = @(GetList '/hr/leave' $hrToken)
  if ($leaves.Count -eq 0 -and $script:Employees['DEMO'].ContainsKey('NUR-4')) {
    $r = Api POST '/hr/leave' @{ employeeId = $script:Employees['DEMO']['NUR-4'].id; leaveType = 'casual'; fromDate = (Get-Date).AddDays(5).ToString('yyyy-MM-dd'); toDate = (Get-Date).AddDays(6).ToString('yyyy-MM-dd'); reason = 'Family function' } $hrToken
    if ($r) { Bump 'leaveRequestsCreated' }
  }
  $today = (Get-Date).ToString('yyyy-MM-dd')
  $attendance = @(GetList "/hr/attendance?date=$today" $hrToken)
  if ($attendance.Count -eq 0) {
    foreach ($code in @('NUR-1', 'NUR-2', 'DOC-1', 'PHAR-1')) {
      if (-not $script:Employees['DEMO'].ContainsKey($code)) { continue }
      $r = Api POST '/hr/attendance' @{
        employeeId = $script:Employees['DEMO'][$code].id; workDate = $today
        checkInAt = (Get-Date).Date.AddHours(8).ToUniversalTime().ToString('o')
        checkOutAt = (Get-Date).Date.AddHours(16).ToUniversalTime().ToString('o'); status = 'present'
      } $hrToken
      if ($r) { Bump 'attendanceCreated' }
    }
  }
}

# --- vendors, equipment, facilities, procurement (DEMO) ----------------------
$demoId = $H['DEMO'].Id
$vendors = @(GetList "/master-data/vendors?hospitalId=$demoId&size=100" $adminToken)
$vendorCodes = @{}; foreach ($v in $vendors) { if ($v.code) { $vendorCodes[$v.code] = $v } }
$vendorSpecs = @(
  @{ Code = 'VND-SAHYADRI'; Name = 'Sahyadri Medical Supplies Pvt Ltd'; Contact = 'Prakash Jadhav'; Phone = '+91 20 2567 8800'; Tax = '27AAACS1234A1Z5'; Address = 'Hadapsar Industrial Estate, Pune' },
  @{ Code = 'VND-DECCAN'; Name = 'Deccan Pharma Distributors'; Contact = 'Shrikant Kulkarni'; Phone = '+91 20 2444 1122'; Tax = '27AABCD5678B1Z2'; Address = 'Shivajinagar, Pune' },
  @{ Code = 'VND-MEDTECH'; Name = 'MedTech India Devices'; Contact = 'Neeraj Malhotra'; Phone = '+91 11 4055 7788'; Tax = '07AABCM9012C1Z9'; Address = 'Okhla Phase II, New Delhi' }
)
foreach ($v in $vendorSpecs) {
  if (-not $vendorCodes.ContainsKey($v.Code)) {
    $r = Api POST '/master-data/vendors' @{ hospitalId = $demoId; code = $v.Code; name = $v.Name; contactPerson = $v.Contact; phone = $v.Phone; email = "sales@$($v.Code.ToLower()).in"; address = $v.Address; taxId = $v.Tax; isActive = $true } $adminToken
    if ($r) { Bump 'vendorsCreated' }
  }
}
$equipment = @(GetList "/master-data/equipment?hospitalId=$demoId&size=100" $adminToken)
$equipCodes = @{}; foreach ($e in $equipment) { if ($e.code) { $equipCodes[$e.code] = $true } }
$equipSpecs = @(
  @{ Code = 'EQ-ICU-VENT-01'; Name = 'ICU Ventilator'; Cat = 'Critical care'; Loc = 'ICU' },
  @{ Code = 'EQ-OT-ANAES-01'; Name = 'Anaesthesia Workstation'; Cat = 'OT'; Loc = 'OT-1' },
  @{ Code = 'EQ-CT-01'; Name = '128-slice CT Scanner'; Cat = 'Imaging'; Loc = 'Radiology' },
  @{ Code = 'EQ-DIAL-01'; Name = 'Haemodialysis Machine'; Cat = 'Dialysis'; Loc = 'Dialysis Unit' }
)
foreach ($e in $equipSpecs) {
  if (-not $equipCodes.ContainsKey($e.Code)) {
    $r = Api POST '/master-data/equipment' @{ hospitalId = $demoId; code = $e.Code; name = $e.Name; category = $e.Cat; location = $e.Loc; isActive = $true } $adminToken
    if ($r) { Bump 'equipmentCreated' }
  }
}
$facToken = DemoToken 'facilities'
if ($facToken) {
  $assets = @(GetList '/ops/facilities/assets' $facToken)
  $assetCodes = @{}; foreach ($a in $assets) { if ($a.code) { $assetCodes[$a.code] = $a } }
  $assetSpecs = @(
    @{ Code = 'AST-OT-01'; Name = 'OT Table 1'; Cat = 'surgical'; Loc = 'OT-1' },
    @{ Code = 'AST-ICU-01'; Name = 'ICU Ventilator 1'; Cat = 'critical-care'; Loc = 'ICU' },
    @{ Code = 'AST-RAD-01'; Name = 'CT Scanner'; Cat = 'imaging'; Loc = 'Radiology' },
    @{ Code = 'AST-PHARM-01'; Name = 'Vaccine Refrigerator'; Cat = 'cold-chain'; Loc = 'Pharmacy' },
    @{ Code = 'AST-GEN-01'; Name = 'Diesel Generator 500 kVA'; Cat = 'power'; Loc = 'Basement' }
  )
  foreach ($a in $assetSpecs) {
    if (-not $assetCodes.ContainsKey($a.Code)) {
      $r = Api POST '/ops/facilities/assets' @{ code = $a.Code; name = $a.Name; category = $a.Cat; location = $a.Loc; nextPmOn = (Get-Date).AddDays(20).ToString('yyyy-MM-dd') } $facToken
      if ($r) { $assetCodes[$a.Code] = $r; Bump 'assetsCreated' }
    }
  }
  $workOrders = @(GetList '/ops/facilities/work-orders' $facToken)
  if ($workOrders.Count -eq 0 -and $assetCodes.ContainsKey('AST-ICU-01')) {
    $wo = Api POST '/ops/facilities/work-orders' @{ assetId = $assetCodes['AST-ICU-01'].id; type = 'preventive'; description = 'Quarterly ventilator calibration and filter change'; downtimeMinutes = 45 } $facToken
    if ($wo) {
      $null = Api POST "/ops/facilities/work-orders/$($wo.id)/complete" @{ downtimeMinutes = 40 } $facToken
      Bump 'workOrdersCreated'
    }
  }
}
$procToken = DemoToken 'procurement'
if ($procToken) {
  $reqs = @(GetList '/ops/procurement/requisitions' $procToken)
  if ($reqs.Count -eq 0) {
    $r = Api POST '/ops/procurement/requisitions' @{
      department = 'Pharmacy'; notes = 'Monthly replenishment - Indian formulary'
      lines = @(
        @{ itemCode = 'PARA-500'; itemName = 'Paracetamol 500 mg'; quantity = 500; unitPriceInr = 2.2 },
        @{ itemCode = 'AMOX-500'; itemName = 'Amoxicillin 500 mg'; quantity = 200; unitPriceInr = 7.2 },
        @{ itemCode = 'MET-500'; itemName = 'Metformin 500 mg'; quantity = 300; unitPriceInr = 2.5 }
      )
    } $procToken
    if ($r) { Bump 'requisitionsCreated' }
  }
}

# --- insurance payers per hospital ------------------------------------------
$payerSpecs = @(
  @{ Code = 'STAR'; Name = 'Star Health and Allied Insurance'; Type = 'CORPORATE' },
  @{ Code = 'HDFC'; Name = 'HDFC ERGO General Insurance'; Type = 'CORPORATE' },
  @{ Code = 'NEWIND'; Name = 'New India Assurance'; Type = 'GOVERNMENT' },
  @{ Code = 'NATINS'; Name = 'National Insurance Company'; Type = 'GOVERNMENT' },
  @{ Code = 'MEDIASSIST'; Name = 'Medi Assist Healthcare TPA'; Type = 'TPA' },
  @{ Code = 'CGHS'; Name = 'Central Government Health Scheme (CGHS)'; Type = 'CGHS' },
  @{ Code = 'PMJAY'; Name = 'Ayushman Bharat PM-JAY'; Type = 'PMJAY' },
  @{ Code = 'ESIC'; Name = 'Employees State Insurance Corporation'; Type = 'GOVERNMENT' },
  @{ Code = 'BAJAJ'; Name = 'Bajaj Allianz General Insurance'; Type = 'CORPORATE' },
  @{ Code = 'ICICI'; Name = 'ICICI Lombard General Insurance'; Type = 'CORPORATE' }
)
foreach ($key in $H.Keys) {
  $billToken = if ($key -eq 'DEMO') { DemoToken 'billing' } else { $script:BranchTokens[$key]['billing'] }
  if (-not $billToken) { continue }
  $existing = @(GetList '/insurance/payers' $billToken)
  $codes = @{}; foreach ($p in $existing) { if ($p.code) { $codes[$p.code] = $true } }
  foreach ($p in $payerSpecs) {
    if (-not $codes.ContainsKey($p.Code)) {
      $r = Api POST '/insurance/payers' @{ code = $p.Code; name = $p.Name; payerType = $p.Type } $billToken
      if ($r) { Bump 'payersCreated' }
    }
  }
}

# --- finance ledgers per hospital -------------------------------------------
$period = (Get-Date).ToString('yyyy-MM')
foreach ($key in $H.Keys) {
  $hosp = $H[$key]
  $finToken = if ($key -eq 'DEMO') { DemoToken 'finance' } else { $script:BranchTokens[$key]['finance'] }
  if (-not $finToken) { continue }
  $accounts = @(GetList '/finance/accounts' $finToken)
  if ($accounts.Count -eq 0) {
    $null = Api POST '/finance/accounts/seed' @{} $finToken
    Bump 'financeChartsSeeded'
  }
  $tb = Api GET "/finance/reports/trial-balance?period=$period" $null $finToken
  $rows = if ($tb -and $tb.rows) { @($tb.rows) } else { @() }
  if ($rows.Count -eq 0) {
    $amt = switch ($key) { 'DEMO' { 285000 } 'KOCHI' { 165000 } default { 140000 } }
    $r = Api POST '/finance/journals' @{
      entryDate = (Get-Date).ToString('yyyy-MM-dd'); description = "Opening balances - $($hosp.Name)"
      lines = @(
        @{ accountCode = '1000'; debitInr = $amt; creditInr = 0; description = 'Cash and bank' },
        @{ accountCode = '4000'; debitInr = 0; creditInr = $amt; description = 'Patient revenue' }
      )
    } $finToken
    if ($r) { Bump 'financeJournalsCreated' }
  }
  $ap = @(GetList '/finance/ap/invoices' $finToken)
  if ($ap.Count -eq 0) {
    $apNo = switch ($key) { 'DEMO' { 'AP-PUN-1001' } 'KOCHI' { 'AP-KOC-1001' } default { 'AP-DEL-1001' } }
    $apAmt = switch ($key) { 'DEMO' { 42500 } 'KOCHI' { 26000 } default { 21000 } }
    $r = Api POST '/finance/ap/invoices' @{
      vendorName = 'Sahyadri Medical Supplies Pvt Ltd'; number = $apNo; invoiceDate = (Get-Date).ToString('yyyy-MM-dd')
      dueDate = (Get-Date).AddDays(30).ToString('yyyy-MM-dd'); amountInr = $apAmt; costCentre = 'Pharmacy'
    } $finToken
    if ($r) { Bump 'apInvoicesCreated' }
  }
  $cc = @(GetList '/finance/cost-centres' $finToken)
  if ($cc.Count -eq 0) {
    foreach ($c in @(@{ code = 'PHARM'; name = 'Pharmacy' }, @{ code = 'OT'; name = 'Operation Theatre' }, @{ code = 'ICU'; name = 'Critical Care' })) {
      Api POST '/finance/cost-centres' $c $finToken | Out-Null
    }
  }
}

# --- QMS (DEMO) --------------------------------------------------------------
$qmsToken = DemoToken 'qms'
if ($qmsToken) {
  $indicators = @(GetList '/qms/indicators' $qmsToken)
  if ($indicators.Count -eq 0) {
    foreach ($ind in @(
      @{ code = 'HH-COMP'; name = 'Hand hygiene compliance %'; target = 90; actual = 93; period = $period },
      @{ code = 'ED-D2D'; name = 'ED door-to-doctor minutes'; target = 15; actual = 11; period = $period },
      @{ code = 'RX-ERR'; name = 'Medication error rate per 1000'; target = 2; actual = 1; period = $period }
    )) {
      Api POST '/qms/indicators' @{ code = $ind.code; name = $ind.name; target = $ind.target; actual = $ind.actual; period = $ind.period } $qmsToken | Out-Null
    }
    Bump 'qmsIndicatorsCreated'
  }
  $risks = @(GetList '/qms/risks' $qmsToken)
  if ($risks.Count -eq 0) {
    foreach ($rk in @(
      @{ title = 'Delayed critical lab result escalation'; likelihood = 3; impact = 4; owner = 'Pathology HOD' },
      @{ title = 'OT fire safety drill overdue'; likelihood = 2; impact = 5; owner = 'Facilities Officer' }
    )) { Api POST '/qms/risks' $rk $qmsToken | Out-Null }
    Bump 'qmsRisksCreated'
  }
  $capas = @(GetList '/qms/capa' $qmsToken)
  if ($capas.Count -eq 0) {
    Api POST '/qms/capa' @{ code = 'CAPA-2026-01'; title = 'Improve consent documentation for surgery'; rootCause = 'Consent form scanned late'; action = 'Mandatory pre-op checklist verification'; dueOn = (Get-Date).AddDays(14).ToString('yyyy-MM-dd'); severity = 'MEDIUM' } $qmsToken | Out-Null
    Bump 'qmsCapasCreated'
  }
  $audits = @(GetList '/qms/audits' $qmsToken)
  if ($audits.Count -eq 0) {
    $a = Api POST '/qms/audits' @{ title = 'NABH monthly clinical audit'; scheduledOn = (Get-Date).AddDays(-3).ToString('yyyy-MM-dd') } $qmsToken
    if ($a) { $null = Api POST "/qms/audits/$($a.id)/complete" @{ findings = 'Consent and WHO checklist compliance 96%' } $qmsToken; Bump 'qmsAuditsCreated' }
  }
  $hh = @(GetList '/qms/ipc/hand-hygiene' $qmsToken)
  if ($hh.Count -eq 0) {
    Api POST '/qms/ipc/hand-hygiene' @{ period = $period; opportunities = 120; compliant = 112 } $qmsToken | Out-Null
  }
}

# --- CSSD trays (DEMO) -------------------------------------------------------
$cssdToken = DemoToken 'cssd'
if ($cssdToken) {
  $trays = @(GetList '/ops/cssd/trays' $cssdToken)
  $trayCodes = @{}; foreach ($t in $trays) { if ($t.code) { $trayCodes[$t.code] = $t } }
  $traySpecs = @(
    @{ Code = 'CSSD-LAP-01'; Name = 'Laparotomy set' },
    @{ Code = 'CSSD-MINOR-01'; Name = 'Minor surgery set' },
    @{ Code = 'CSSD-APPEND-01'; Name = 'Appendectomy set' },
    @{ Code = 'CSSD-LSCS-01'; Name = 'Caesarean section set' },
    @{ Code = 'CSSD-ORTHO-01'; Name = 'Orthopaedic major set' },
    @{ Code = 'CSSD-ENDO-01'; Name = 'Endoscopy set' }
  )
  foreach ($t in $traySpecs) {
    if (-not $trayCodes.ContainsKey($t.Code)) {
      $tray = Api POST '/ops/cssd/trays' @{ code = $t.Code; name = $t.Name } $cssdToken
      if ($tray) {
        $trayCodes[$t.Code] = $tray
        $cycle = Api POST "/ops/cssd/trays/$($tray.id)/cycles" @{} $cssdToken
        if ($cycle) { $null = Api POST "/ops/cssd/cycles/$($cycle.id)/complete" @{ result = 'pass' } $cssdToken }
        Bump 'cssdTraysCreated'
      }
    }
  }
}

Write-Output ''
Write-Output 'Master data seeded:'
foreach ($k in $script:Stats.Keys) { Write-Output ("  {0}: {1}" -f $k, $script:Stats[$k]) }
if ($script:Failures.Count -gt 0) {
  Write-Output ("  warnings/failures: {0}" -f $script:Failures.Count)
  $script:Failures | Select-Object -First 25 | ForEach-Object { Write-Output "    $_" }
}
