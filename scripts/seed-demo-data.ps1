# Populates the demo hospitals with people and work, so every role opens onto something real.
#
#   pwsh scripts/seed-demo-data.ps1                 # app on :8080
#   pwsh scripts/seed-demo-data.ps1 -Base http://host:8080
#
# Safe to re-run: patients are matched on a generated MRN prefix per hospital and skipped when the
# hospital already holds them. Everything goes through the public API, so every invariant (MRN
# numbering, slot capacity, invoice totals) is the product's, not this script's.

param(
  [string]$Base = 'http://localhost:8080',
  [string]$Password = 'Demo@12345',
  [int]$PatientsPerHospital = 20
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

$admin = (Api POST '/auth/login' @{ username = 'admin@squamed.local'; password = 'Admin@12345' } $null)
if (-not $admin) { throw "Cannot log in as admin@squamed.local - is the app running on $Base?" }
$adminToken = $admin.data.accessToken

$doctor = (Api POST '/auth/login' @{ username = 'doctor@demo.squamed.local'; password = $Password } $null)
if (-not $doctor) { throw 'The demo doctor does not exist - run scripts/seed-demo-users.ps1 first.' }
$doctorToken = $doctor.data.accessToken
$doctorId = (Api GET '/auth/me' $null $doctorToken).data.userId

$patientUser = (Api POST '/auth/login' @{ username = 'patient@demo.squamed.local'; password = $Password } $null)
$patientUserId = $patientUser.data.user.userId
$patientToken = $patientUser.data.accessToken

$frontDesk = (Api POST '/auth/login' @{ username = 'reception@demo.squamed.local'; password = $Password } $null)
$frontDeskToken = $frontDesk.data.accessToken

# --- hospitals and the group -------------------------------------------------
$wanted = @(
  @{ Code = 'DEMO'; Name = 'Squamed Pune Hospital' },
  @{ Code = 'DEMO-WAKRAH'; Name = 'Squamed Kochi Branch' },
  @{ Code = 'DEMO-DUKHAN'; Name = 'Squamed Delhi Clinic' }
)
$hospitals = (Api GET '/hospital-config/hospitals' $null $adminToken).data
$hospitalIds = @{}
foreach ($h in $wanted) {
  $existing = $hospitals | Where-Object { $_.code -eq $h.Code } | Select-Object -First 1
  if (-not $existing) {
    $existing = (Api POST '/hospital-config/hospitals' @{
        name = $h.Name; code = $h.Code; country = 'India'; currency = 'INR'; timezone = 'Asia/Kolkata'
      } $adminToken).data
    Write-Output "Created hospital $($h.Code)"
  }
  $hospitalIds[$h.Code] = $existing.id
}

$group = (Api GET '/group/groups' $null $adminToken).data | Where-Object { $_.code -eq 'SHG' } | Select-Object -First 1
if (-not $group) {
  $group = (Api POST '/group/groups' @{ code = 'SHG'; name = 'Squamed Health Group' } $adminToken).data
  Write-Output 'Created group SHG'
}
foreach ($code in $hospitalIds.Keys) {
  Api POST "/group/groups/$($group.id)/hospitals/$($hospitalIds[$code])" @{} $adminToken | Out-Null
}

# --- one ward with beds, so an admission has somewhere to land -----------------
$demoHospitalId = $hospitalIds['DEMO']
# V164: departments, so kiosk and department pickers have something to offer.
$existingDepts = (Api GET "/hospital-config/hospitals/$demoHospitalId/departments" $null $adminToken).data
if (-not $existingDepts -or @($existingDepts).Count -eq 0) {
  foreach ($d in @(
      @{ name = 'Internal Medicine'; code = 'IM'; type = 'outpatient' },
      @{ name = 'Surgery'; code = 'SURG'; type = 'outpatient' },
      @{ name = 'Obstetrics & Gynaecology'; code = 'OBG'; type = 'outpatient' },
      @{ name = 'Emergency'; code = 'EMER'; type = 'emergency' }
    )) {
    Api POST "/hospital-config/hospitals/$demoHospitalId/departments" $d $adminToken | Out-Null
  }
  Write-Output 'Created 4 departments for DEMO'
}
# V164: a starter formulary, so the pharmacy can dispense on a fresh container.
$pharmacyLogin = (Api POST '/auth/login' @{ username = 'pharmacy@demo.squamed.local'; password = $Password } $null)
if ($pharmacyLogin -and $pharmacyLogin.data.accessToken) {
  $pharmacyToken = $pharmacyLogin.data.accessToken
  $stockRows = (Api GET '/pharmacy/stock' $null $pharmacyToken).data
  if (-not $stockRows -or @($stockRows).Count -eq 0) {
    foreach ($s in @(
        @{ drugName = 'Paracetamol'; drugCode = 'PARA-500'; batchNumber = 'B-PARA-01'; quantityOnHand = 200; reorderLevel = 20; unitPrice = 2.5; schedule = 'OTC' },
        @{ drugName = 'Amoxicillin'; drugCode = 'AMOX-500'; batchNumber = 'B-AMOX-01'; quantityOnHand = 120; reorderLevel = 20; unitPrice = 8.0; schedule = 'H' },
        @{ drugName = 'ORS'; drugCode = 'ORS-01'; batchNumber = 'B-ORS-01'; quantityOnHand = 150; reorderLevel = 20; unitPrice = 12.0; schedule = 'OTC' },
        @{ drugName = 'Diazepam'; drugCode = 'DIAZ-5'; batchNumber = 'B-DIAZ-01'; quantityOnHand = 30; reorderLevel = 5; unitPrice = 12.0; schedule = 'H' }
      )) {
      Api POST '/pharmacy/stock' ($s + @{ hospitalId = $demoHospitalId }) $pharmacyToken | Out-Null
    }
    Write-Output 'Seeded 4 pharmacy stock lines'
  }
}
$wards = (Api GET "/hospital-config/hospitals/$demoHospitalId/wards" $null $adminToken).data
$ward = $wards | Where-Object { $_.code -eq 'W-A' } | Select-Object -First 1
if (-not $ward) {
  $ward = (Api POST "/hospital-config/hospitals/$demoHospitalId/wards" @{
      name = 'Medical Ward A'; code = 'W-A'; type = 'general'; roomCount = 10; bedCount = 20
    } $adminToken).data
  Write-Output 'Created ward W-A'
}
$beds = (Api GET "/hospital-config/hospitals/$demoHospitalId/beds" $null $adminToken).data
# India: room classes carry the per-day tariff that the interim bill posts.
$roomSpecs = @(
  @{ name = 'General Ward bed'; code = 'R-GEN'; type = 'general'; maxBeds = 6; tariffPerDay = 1500 },
  @{ name = 'Semi-private room'; code = 'R-SEMI'; type = 'semi-private'; maxBeds = 2; tariffPerDay = 3000 },
  @{ name = 'Private room'; code = 'R-PVT'; type = 'private'; maxBeds = 1; tariffPerDay = 5000 }
)
$rooms = (Api GET "/hospital-config/hospitals/$demoHospitalId/rooms" $null $adminToken).data
foreach ($spec in $roomSpecs) {
  if (-not ($rooms | Where-Object { $_.code -eq $spec.code })) {
    Api POST "/hospital-config/hospitals/$demoHospitalId/rooms" ($spec + @{ wardId = $ward.id }) $adminToken | Out-Null
  }
}
$rooms = (Api GET "/hospital-config/hospitals/$demoHospitalId/rooms" $null $adminToken).data
if (-not ($beds | Where-Object { $_.wardId -eq $ward.id })) {
  for ($b = 1; $b -le 20; $b++) {
    Api POST "/hospital-config/hospitals/$demoHospitalId/beds" @{
      wardId = $ward.id; label = ('B-{0:D2}' -f $b); type = 'standard'
      roomId = ($rooms | Where-Object { $_.code -eq $roomSpecs[($b - 1) % 3].code } | Select-Object -First 1).id
    } $adminToken | Out-Null
  }
  Write-Output 'Created 20 beds across 3 room classes in ward W-A'
}

# --- people ------------------------------------------------------------------
$firstNames = @('Aarav', 'Ananya', 'Vihaan', 'Diya', 'Ishaan', 'Meera', 'Kabir', 'Sara', 'Rohan', 'Aditya',
  'Arjun', 'Nisha', 'Riya', 'Karan', 'Priya', 'Rahul', 'Sneha', 'Vikram', 'Neha', 'Aman')
$lastNames = @('Sharma', 'Patel', 'Reddy', 'Iyer', 'Khan', 'Nair', 'Gupta', 'Menon', 'Singh', 'Rao',
  'Verma', 'Joshi', 'Das', 'Pillai', 'Bhatt', 'Kulkarni', 'Chawla', 'Bose', 'Mehta', 'Yadav')
$seedPatientIds = @{}
$created = 0
$index = 0
foreach ($code in $wanted.Code) {
  $hospitalId = $hospitalIds[$code]
  $existingPatients = (Api GET "/patients?query=&hospitalId=$hospitalId&size=200" $null $adminToken).data
  $already = @($existingPatients | Where-Object { $_.mrn -and $_.mrn -like 'MDEMO*' })
  if ($already.Count -ge $PatientsPerHospital) {
    Write-Output "Hospital $code already has $($already.Count) demo patients"
    $seedPatientIds[$code] = @($already | Select-Object -First 6 | ForEach-Object { $_.id })
    continue
  }
  $ids = @()
  for ($i = 0; $i -lt $PatientsPerHospital; $i++) {
    $index++
    $gender = if ($index % 2 -eq 0) { 'female' } else { 'male' }
    $year = 1945 + ($index % 55)
    $patient = (Api POST '/patients' @{
        firstName = $firstNames[$index % $firstNames.Count]
        lastName = $lastNames[($index * 3) % $lastNames.Count]
        gender = $gender
        dateOfBirth = "$year-$(('{0:D2}' -f (($index % 12) + 1)))-$(('{0:D2}' -f (($index % 27) + 1)))"
        phone = ('9' + (100000000 + $index).ToString())
        hospitalId = $hospitalId
      } $adminToken).data.patient
    if ($patient) { $ids += $patient.id; $created++ }
  }
  $seedPatientIds[$code] = $ids
  Write-Output "Hospital $code seeded with $($ids.Count) patients"
}
Write-Output "Patients created: $created"

# The portal account's own patient comes first, so every demo module has data for it.
$linked = Api GET '/portal/me' $null $patientToken
$portalPatientId = if ($linked) { $linked.data.patientId } else { @($seedPatientIds['DEMO'])[0] }
$demoPatients = @($portalPatientId) + @($seedPatientIds['DEMO'] | Where-Object { $_ -ne $portalPatientId })

# --- clinic slots and the coming week's appointments ---------------------------
# Slots are made for the next seven days: today's 08:00 is already past by the time a demo is set up.
$today = Get-Date
$day = $today.AddDays(1).ToString('yyyy-MM-dd')
$tomorrow = $today.AddDays(8).ToString('yyyy-MM-dd')
for ($offset = 1; $offset -le 7; $offset++) {
  $weekday = [int]$today.AddDays($offset).DayOfWeek
  if ($weekday -eq 0) { $weekday = 7 }
  Api POST '/schedules/templates' @{ doctorId = $doctorId; weekday = $weekday; startTime = '08:00'; endTime = '12:00'; slotMinutes = 30; capacity = 1 } $frontDeskToken | Out-Null
}
$slots = (Api GET "/schedules/$doctorId/slots?from=$day&to=$tomorrow" $null $frontDeskToken).data
$openSlots = @($slots | Where-Object { $_.status -eq 'open' })
$booked = 0
foreach ($patientId in @($demoPatients | Select-Object -First 8)) {
  $slot = $openSlots | Where-Object { $_.status -eq 'open' } | Select-Object -First 1
  if (-not $slot) { break }
  $result = Api POST '/appointments' @{ slotId = $slot.id; patientId = $patientId; appointmentType = 'OPD' } $frontDeskToken
  if ($result) {
    $booked++
    $slot.status = 'booked'
  }
}
Write-Output "Appointments booked: $booked"

# --- encounters, orders, prescriptions ---------------------------------------
$testCode = 'DEMO-CBC'
$tests = (Api GET '/master-data/lab-tests' $null $adminToken).data
if (-not ($tests | Where-Object { $_.code -eq $testCode })) {
  Api POST '/master-data/lab-tests' @{
    code = $testCode; name = 'Complete blood count'; unit = '10^9/L'; referenceRange = '4.0-11.0'
    criticalLow = 1.5; criticalHigh = 30.0; criticalSlaMinutes = 60
  } $adminToken | Out-Null
}

$encounters = 0
$labOrders = 0
$radOrders = 0
$prescriptions = 0
foreach ($patientId in @($demoPatients | Select-Object -First 10)) {
  $encounter = (Api POST '/encounters' @{ patientId = $patientId; chiefComplaint = 'fever and cough'; reason = 'walk-in' } $doctorToken).data
  if (-not $encounter) { continue }
  if (-not $script:firstEncounterId) { $script:firstEncounterId = $encounter.id }
  $encounters++
  $mrn = ((Api GET "/patients/$patientId" $null $doctorToken).data).mrn
  Api POST "/encounters/$($encounter.id)/prescriptions" @{
    drugName = 'Paracetamol'; patientMrn = $mrn; dose = '500 mg'; frequency = 'three times a day'; route = 'oral'
  } $doctorToken | Out-Null
  $prescriptions++
  if ($labOrders -lt 8) {
    $order = (Api POST '/lab/orders' @{
        patientId = $patientId; encounterId = $encounter.id
        tests = @(@{ testCode = $testCode; testName = 'Complete blood count' }); priority = 'routine'
      } $doctorToken).data
    if ($order) { $labOrders++ }
  }
  if ($radOrders -lt 4) {
    $rad = (Api POST '/radiology/orders' @{
        patientId = $patientId; encounterId = $encounter.id; hospitalId = $hospitalIds['DEMO']
        modality = 'DX'; bodyPart = 'CHEST'; priority = 'routine'; clinicalNote = 'rule out pneumonia'
      } $doctorToken).data
    if ($rad) { $radOrders++ }
  }
}
Write-Output "Encounters: $encounters, lab orders: $labOrders, radiology orders: $radOrders, prescriptions: $prescriptions"

# --- inpatients: two patients on the ward --------------------------------------
$reception = (Api POST '/auth/login' @{ username = 'reception@demo.squamed.local'; password = $Password } $null)
$receptionToken = $reception.data.accessToken
$wardBeds = (Api GET "/hospital-config/hospitals/$demoHospitalId/beds" $null $adminToken).data | Where-Object { $_.wardId -eq $ward.id }
$activeAdmissions = (Api GET '/admissions?status=admitted' $null $receptionToken).data
$alreadyAdmitted = @($activeAdmissions | ForEach-Object { $_.patientId })
$toAdmit = @($demoPatients | Where-Object { $_ -notin $alreadyAdmitted } | Select-Object -First ([Math]::Max(0, 2 - $alreadyAdmitted.Count)))
if ($toAdmit.Count -gt 0) {
  $admitIndex = 0
  $freeBeds = @($wardBeds | Where-Object { $_.id -notin @($activeAdmissions | ForEach-Object { $_.bedId }) })
  foreach ($patientId in $toAdmit) {
    $bed = $freeBeds[$admitIndex]
    if (-not $bed) { break }
    $admitIndex++
    Api POST '/admissions' @{
      patientId = $patientId
      bedId = $bed.id
      admissionType = 'elective'
      admissionDiagnosis = if ($admitIndex -eq 1) { 'Community-acquired pneumonia' } else { 'Diabetic foot infection' }
      source = 'opd'
    } $receptionToken | Out-Null
  }
  Write-Output "Inpatients admitted: $admitIndex"
}

# --- nursing: medication round, observations, handover, assessment, care plan ---
$nurseLogin = (Api POST '/auth/login' @{ username = 'nurse@demo.squamed.local'; password = $Password } $null)
$nurseToken = $nurseLogin.data.accessToken
$nursingPatients = @($demoPatients | Select-Object -First 2)
$existingMar = (Api GET '/nursing/mar' $null $nurseToken).data
if (-not $existingMar -or $existingMar.Count -eq 0) {
  $medIndex = 0
  foreach ($patientId in $nursingPatients) {
    $medIndex++
    Api POST '/nursing/mar' @{
      patientId = $patientId
      medicationName = if ($medIndex -eq 1) { 'Amoxicillin' } else { 'Paracetamol' }
      dose = if ($medIndex -eq 1) { '500 mg' } else { '1 g' }
      route = 'oral'
      scheduledAt = (Get-Date).AddHours(1).ToString('o')
    } $nurseToken | Out-Null
    Api POST '/nursing/vitals' @{
      patientId = $patientId
      systolic = 118 + $medIndex; diastolic = 76 + $medIndex
      heartRate = 78 + $medIndex; respiratoryRate = 16
      temperature = 37.1; oxygenSaturation = 97
    } $nurseToken | Out-Null
  }
  Api POST '/nursing/handovers' @{
    shift = 'morning'; situation = 'Two inpatients stable on the medical ward'
    background = 'Pneumonia and diabetic foot infection, both on IV antibiotics'
    assessment = 'Afebrile, observations within range'
    recommendation = 'Continue antibiotics, review wound dressing in the morning'
  } $nurseToken | Out-Null
  Api POST '/nursing/assessments' @{
    patientId = $nursingPatients[0]; assessmentType = 'nursing'; findings = 'Chest clear, no distress'; riskLevel = 'low'
  } $nurseToken | Out-Null
  Api POST '/nursing/careplans' @{
    patientId = $nursingPatients[0]; title = 'Infection control'; problem = 'Community-acquired pneumonia'
    goal = 'Afebrile within 48 hours'; interventions = 'IV antibiotics, 4-hourly observations, encourage fluids'
  } $nurseToken | Out-Null
  Write-Output 'Nursing data seeded'
}

$existingHandovers = (Api GET '/nursing/handovers' $null $nurseToken).data
if (-not $existingHandovers -or $existingHandovers.Count -eq 0) {
  Api POST '/nursing/handovers' @{
    shift = 'morning'; situation = 'Two inpatients stable on the medical ward'
    background = 'Pneumonia and diabetic foot infection, both on IV antibiotics'
    assessment = 'Afebrile, observations within range'
    recommendation = 'Continue antibiotics, review wound dressing in the morning'
  } $nurseToken | Out-Null
  Write-Output 'Handover seeded'
}

# --- theatre: a room, a booked case and the WHO checklist ----------------------
$existingTheatre = (Api GET '/surgery/schedules' $null $nurseToken).data
if (-not $existingTheatre -or $existingTheatre.Count -eq 0) {
  $otRooms = (Api GET '/surgery/ot-rooms' $null $nurseToken).data
  if (-not ($otRooms | Where-Object { $_.code -eq 'OT-1' })) {
    Api POST '/surgery/ot-rooms' @{ name = 'Theatre 1'; code = 'OT-1' } $nurseToken | Out-Null
  }
  $caseStart = (Get-Date).Date.AddDays(1).AddHours(9)
  $case = (Api POST '/surgery/schedules' @{
      patientId = $nursingPatients[0]
      procedureName = 'Laparoscopic cholecystectomy'
      specialty = 'General surgery'
      scheduledStartAt = $caseStart.ToUniversalTime().ToString('o')
      scheduledEndAt = $caseStart.AddHours(2).ToUniversalTime().ToString('o')
    } $nurseToken).data
  if ($case) {
    Api POST "/surgery/schedules/$($case.id)/checklist/who" @{} $nurseToken | Out-Null
    Write-Output 'Theatre case seeded'
  }
}

# --- ICU: charted observations for the first inpatient -------------------------
$existingIcu = (Api GET '/icu/vitals' $null $nurseToken).data
if (-not $existingIcu -or $existingIcu.Count -eq 0) {
  $icuPatient = $nursingPatients[0]
  Api POST '/icu/vitals' @{
    patientId = $icuPatient; systolic = 96; diastolic = 58; heartRate = 112
    respiratoryRate = 24; temperature = 38.2; oxygenSaturation = 88
  } $nurseToken | Out-Null
  Api POST '/icu/fluid-balance' @{ patientId = $icuPatient; inputMl = 500; outputMl = 300 } $nurseToken | Out-Null
  Api POST '/icu/ventilation' @{
    patientId = $icuPatient; mode = 'SIMV'; fio2Percent = 50; peep = 8; tidalVolumeMl = 450
  } $nurseToken | Out-Null
  Api POST '/icu/infusions' @{
    patientId = $icuPatient; drugName = 'Noradrenaline'; dose = '0.1 mcg/kg/min'; rateMlPerHour = 6; route = 'IV'
  } $nurseToken | Out-Null
  Write-Output 'ICU data seeded'
}

$existingIcuAlerts = (Api GET '/icu/alerts' $null $nurseToken).data
if (-not $existingIcuAlerts -or $existingIcuAlerts.Count -eq 0) {
  $icuVitals = (Api GET '/icu/vitals' $null $nurseToken).data
  if ($icuVitals) {
    Api POST '/icu/alerts' @{
      patientId = $icuVitals[0].patientId; alertType = 'desaturation'; severity = 'high'
      message = 'SpO2 88% on FiO2 50% - review ventilation'
    } $nurseToken | Out-Null
    Write-Output 'ICU alert seeded'
  }
}

# --- blood bank: a donor, units, crossmatch, issue and transfusion ------------
$existingUnits = (Api GET '/blood-bank/units' $null $nurseToken).data
if (-not $existingUnits -or $existingUnits.Count -eq 0) {
  $donor = (Api POST '/blood-bank/donors' @{
      fullName = 'Arjun Menon'; bloodGroup = 'O-'; gender = 'male'; phone = '9876543210'
    } $nurseToken).data
  $unitIndex = 0
  $createdUnits = @()
  foreach ($group in @('O-', 'A+', 'B+')) {
    $unitIndex++
    $unit = (Api POST '/blood-bank/units' @{
        unitNumber = "BU-$unitIndex"; bloodGroup = $group; component = 'prbc'
        collectionDate = (Get-Date).ToString('yyyy-MM-dd')
        expiryDate = (Get-Date).AddDays(35).ToString('yyyy-MM-dd'); volumeMl = 450
        donorId = if ($unitIndex -eq 1 -and $donor) { $donor.id } else { $null }
      } $nurseToken).data
    if ($unit) { $createdUnits += $unit }
  }
  $bloodPatient = $nursingPatients[0]
  $mrn = (Api GET "/patients/$bloodPatient" $null $nurseToken).data.mrn
  if ($createdUnits.Count -gt 0) {
    $crossmatch = (Api POST '/blood-bank/crossmatch' @{
        patientId = $bloodPatient; unitId = $createdUnits[0].id; technique = 'gel'
      } $nurseToken).data
    if ($crossmatch) {
      Api PATCH "/blood-bank/crossmatch/$($crossmatch.id)/result" @{ compatibility = 'compatible'; resultNote = 'Demo crossmatch' } $nurseToken | Out-Null
      foreach ($createdUnit in $createdUnits) {
        Api POST "/blood-bank/units/$($createdUnit.id)/screening" @{ ttiResult = 'CLEARED'; natResult = 'CLEARED' } $nurseToken | Out-Null
      }
      $issue = (Api POST '/blood-bank/issues' @{
          patientId = $bloodPatient; unitId = $createdUnits[0].id
          patientBarcode = $mrn; confirmPatientName = 'Fatima Al-Sulaiti'
        } $nurseToken).data
      if ($issue) {
        Api POST '/blood-bank/transfusions' @{
          patientId = $bloodPatient; unitId = $createdUnits[0].id; volumeMl = 450; startRateMlPerHour = 100
        } $nurseToken | Out-Null
      }
    }
  }
  Write-Output "Blood bank seeded: $($createdUnits.Count) units"
}

# --- support departments: CSSD, kitchen and therapy ---------------------------
$cssdLogin = (Api POST '/auth/login' @{ username = 'cssd@demo.squamed.local'; password = $Password } $null)
$cssdToken = $cssdLogin.data.accessToken
$existingTrays = (Api GET '/ops/cssd/trays' $null $cssdToken).data
if (-not $existingTrays -or $existingTrays.Count -eq 0) {
  $trayIndex = 0
  foreach ($trayName in @('Laparotomy set', 'Minor surgery set')) {
    $trayIndex++
    $tray = (Api POST '/ops/cssd/trays' @{ code = "TRAY-$trayIndex"; name = $trayName } $cssdToken).data
    if ($tray) {
      $cycle = (Api POST "/ops/cssd/trays/$($tray.id)/cycles" @{} $cssdToken).data
      if ($cycle) { Api POST "/ops/cssd/cycles/$($cycle.id)/complete" @{ result = 'pass' } $cssdToken | Out-Null }
    }
  }
  Write-Output "CSSD trays seeded: $trayIndex"
}

$kitchenLogin = (Api POST '/auth/login' @{ username = 'kitchen@demo.squamed.local'; password = $Password } $null)
$kitchenToken = $kitchenLogin.data.accessToken
$todayIso = (Get-Date).ToString('yyyy-MM-dd')
$existingMenu = (Api GET '/kitchen/menu-items?meal=lunch' $null $kitchenToken).data
if (-not $existingMenu -or $existingMenu.Count -eq 0) {
  Api POST '/kitchen/menu-items' @{ dietType = 'regular'; meal = 'lunch'; name = 'Chicken biryani'; allergens = 'none' } $kitchenToken | Out-Null
  Api POST '/kitchen/menu-items' @{ dietType = 'diabetic'; meal = 'lunch'; name = 'Grilled fish with vegetables' } $kitchenToken | Out-Null
  $plan = (Api POST '/kitchen/production/plan' @{ productionDate = $todayIso; meal = 'lunch' } $kitchenToken).data
  if ($plan) {
    Api POST "/kitchen/production/$($plan.id)/start" @{} $kitchenToken | Out-Null
    Api POST "/kitchen/production/$($plan.id)/ready" @{} $kitchenToken | Out-Null
  }
  Write-Output 'Kitchen menu and production seeded'
}

$therapyLogin = (Api POST '/auth/login' @{ username = 'therapist@demo.squamed.local'; password = $Password } $null)
$therapyToken = $therapyLogin.data.accessToken
$existingReferrals = (Api GET '/allied/referrals' $null $therapyToken).data
if (-not $existingReferrals -or $existingReferrals.Count -eq 0) {
  $referral = (Api POST '/allied/referrals' @{
      patientId = $nursingPatients[0]; discipline = 'PHYSIO'
      reason = 'Post-operative mobilisation'; sessionsPlanned = 4
    } $therapyToken).data
  if ($referral) {
    Api POST "/allied/referrals/$($referral.id)/start" @{} $therapyToken | Out-Null
    Api POST "/allied/referrals/$($referral.id)/sessions" @{
      sessionAt = (Get-Date).ToUniversalTime().ToString('o'); durationMinutes = 45; notes = 'First mobilisation session'
    } $therapyToken | Out-Null
  }
  Write-Output 'Therapy referral seeded'
}

# --- finance and insurance: a journal, a payable, a payer and a policy --------
$financeLogin = (Api POST '/auth/login' @{ username = 'finance@demo.squamed.local'; password = $Password } $null)
$financeToken = $financeLogin.data.accessToken
$accounts = (Api GET '/finance/accounts' $null $financeToken).data
if (-not $accounts -or $accounts.Count -eq 0) {
  Api POST '/finance/accounts/seed' @{} $financeToken | Out-Null
  $accounts = (Api GET '/finance/accounts' $null $financeToken).data
}
$journalPeriod = (Get-Date).ToString('yyyy-MM')
$trial = (Api GET "/finance/reports/trial-balance?period=$journalPeriod" $null $financeToken).data
if (-not $trial -or @($trial.rows).Count -eq 0) {
  Api POST '/finance/journals' @{
    entryDate = (Get-Date).ToString('yyyy-MM-dd')
    description = 'Demo opening entries'
    lines = @(
      @{ accountCode = '1000'; debitQar = 25000; creditQar = 0; description = 'Cash' },
      @{ accountCode = '4000'; debitQar = 0; creditQar = 25000; description = 'Patient revenue' }
    )
  } $financeToken | Out-Null
}
$ap = (Api GET '/finance/ap/invoices' $null $financeToken).data
if (-not $ap -or $ap.Count -eq 0) {
  Api POST '/finance/ap/invoices' @{
    vendorName = 'Gulf Medical Supplies'; number = 'AP-1001'
    invoiceDate = (Get-Date).ToString('yyyy-MM-dd'); amountQar = 12500
  } $financeToken | Out-Null
}

# The branch hospital's ledger, so group consolidation shows more than one hospital with numbers.
$wakrahId = $hospitalIds['DEMO-WAKRAH']
$wakrahEmail = 'finance.wakrah@demo.squamed.local'
$wakrahLogin = (Api POST '/auth/login' @{ username = $wakrahEmail; password = $Password } $null)
if (-not $wakrahLogin) {
  Api POST '/auth/register' @{
    email = $wakrahEmail; password = $Password; firstName = 'Branch'; lastName = 'Finance'
    roles = @('FINANCE_MANAGER'); hospitalId = $wakrahId
  } $null | Out-Null
  $wakrahLogin = (Api POST '/auth/login' @{ username = $wakrahEmail; password = $Password } $null)
}
$wakrahToken = $wakrahLogin.data.accessToken
if ($wakrahToken) {
  $wakrahAccounts = (Api GET '/finance/accounts' $null $wakrahToken).data
  if (-not $wakrahAccounts -or $wakrahAccounts.Count -eq 0) {
    Api POST '/finance/accounts/seed' @{} $wakrahToken | Out-Null
  }
  $wakrahTrial = (Api GET "/finance/reports/trial-balance?period=$journalPeriod" $null $wakrahToken).data
  if (-not $wakrahTrial -or @($wakrahTrial.rows).Count -eq 0) {
    Api POST '/finance/journals' @{
      entryDate = (Get-Date).ToString('yyyy-MM-dd')
      description = 'Branch opening entries'
      lines = @(
        @{ accountCode = '1000'; debitQar = 12000; creditQar = 0; description = 'Cash' },
        @{ accountCode = '4000'; debitQar = 0; creditQar = 12000; description = 'Patient revenue' }
      )
    } $wakrahToken | Out-Null
    Write-Output 'Branch ledger seeded'
  }
}

$insuranceLogin = (Api POST '/auth/login' @{ username = 'billing@demo.squamed.local'; password = $Password } $null)
$insuranceToken = $insuranceLogin.data.accessToken
$payers = (Api GET '/insurance/payers' $null $insuranceToken).data
if (-not $payers -or $payers.Count -eq 0) {
  $payer = (Api POST '/insurance/payers' @{ code = 'STAR'; name = 'Star Health Insurance'; payerType = 'CORPORATE' } $insuranceToken).data
  if ($payer) {
    Api POST '/insurance/policies' @{
      patientId = $nursingPatients[0]; payerId = $payer.id; policyNumber = 'POL-1001'
      validFrom = (Get-Date).ToString('yyyy-MM-dd'); coverageLimit = 50000
    } $insuranceToken | Out-Null
  }
  Write-Output 'Insurance payer and policy seeded'
}

# --- records, patient experience and telemedicine ------------------------------
$coderLogin = (Api POST '/auth/login' @{ username = 'coder@demo.squamed.local'; password = $Password } $null)
$coderToken = $coderLogin.data.accessToken
$existingQueries = (Api GET '/him/queries' $null $coderToken).data
if (-not $existingQueries -or $existingQueries.Count -eq 0) {
  if ($script:firstEncounterId) { Api PATCH "/encounters/$script:firstEncounterId/complete" @{} $doctorToken | Out-Null }
  $queue = (Api GET '/him/coding-queue' $null $coderToken).data
  if ($queue -and $queue.Count -gt 0) {
    Api POST '/him/queries' @{ encounterId = $queue[0].encounterId; question = 'Confirm the principal diagnosis for this encounter.' } $coderToken | Out-Null
    Write-Output 'Coding query seeded'
  }
}

$cxLogin = (Api POST '/auth/login' @{ username = 'patient.experience@demo.squamed.local'; password = $Password } $null)
$cxToken = $cxLogin.data.accessToken
$existingFeedback = (Api GET '/cx/feedback' $null $cxToken).data
if (-not $existingFeedback -or $existingFeedback.Count -eq 0) {
  Api POST '/cx/feedback' @{
    patientId = $nursingPatients[0]; score = 9; category = 'care'
    comment = 'Nursing staff were attentive and explained everything clearly.'
  } $cxToken | Out-Null
  Api POST '/cx/interactions' @{
    patientId = $nursingPatients[0]; channel = 'phone'; direction = 'inbound'
    subject = 'Question about discharge medication'
  } $cxToken | Out-Null
  Api POST '/cx/intl-cases' @{
    patientId = $nursingPatients[0]; country = 'India'; language = 'Hindi'; interpreterNeeded = $true
    notes = 'Patient prefers Hindi for consent discussions'
  } $cxToken | Out-Null
  Write-Output 'Patient experience data seeded'
}

$teleLogin = (Api POST '/auth/login' @{ username = 'doctor@demo.squamed.local'; password = $Password } $null)
$teleToken = $teleLogin.data.accessToken
$teleUserId = (Api GET '/auth/me' $null $teleToken).data.userId
# Telemedicine needs an RMP employee claimed by the doctor's login. Seed the employee once.
$employees = (Api GET '/master-data/employees' $null $adminToken).data
$rmp = $employees | Where-Object { $_.licenseNumber -eq 'RMP-1001' } | Select-Object -First 1
if (-not $rmp) {
  $rmp = (Api POST '/master-data/employees' @{
      code = 'DOC-1'; firstName = 'Arjun'; lastName = 'Menon'; designation = 'Consultant'
      department = 'Internal medicine'; licenseNumber = 'RMP-1001'
      licenseExpiry = (Get-Date).AddYears(2).ToString('yyyy-MM-dd')
      userId = $teleUserId; hospitalId = $demoHospitalId
    } $adminToken).data
}
$existingConsults = (Api GET '/telemedicine/consults' $null $teleToken).data
if ((-not $existingConsults -or $existingConsults.Count -eq 0) -and $rmp) {
  Api POST '/telemedicine/consults' @{
    patientId = $nursingPatients[0]; doctorUserId = $teleUserId; rmpEmployeeId = $rmp.id
    consultType = 'follow_up'; mode = 'video'
    scheduledAt = (Get-Date).AddHours(2).ToUniversalTime().ToString('o')
    meetingRef = 'demo-room-1'
  } $teleToken | Out-Null
  Write-Output 'Telemedicine consult seeded'
}

# --- emergency department: bays, a triage scale, and live arrivals -------------
$scales = (Api GET '/ops/ed/triage-scales' $null $adminToken).data
if (-not ($scales | Where-Object { $_.code -eq 'ESI' })) {
  Api POST '/ops/ed/triage-scales' @{ code = 'ESI'; name = 'Emergency Severity Index'; maxLevel = 5 } $adminToken | Out-Null
}
$bays = (Api GET '/ops/ed/bays' $null $adminToken).data
if (-not ($bays | Where-Object { $_.code -eq 'BAY-1' })) {
  foreach ($bay in @(@{ code = 'BAY-1'; name = 'Resus 1'; type = 'resus' }, @{ code = 'BAY-2'; name = 'Acute 1'; type = 'acute' }, @{ code = 'BAY-3'; name = 'Acute 2'; type = 'acute' })) {
    Api POST '/ops/ed/bays' $bay $adminToken | Out-Null
  }
}
$existingEd = (Api GET '/emergency/registrations' $null $adminToken).data
if (-not $existingEd -or $existingEd.Count -eq 0) {
  $edIndex = 0
  foreach ($patientId in @($demoPatients | Select-Object -First 3)) {
    $edIndex++
    $arrival = (Api POST '/emergency/registrations' @{
        patientId = $patientId
        hospitalId = $demoHospitalId
        arrivalMode = if ($edIndex -eq 1) { 'ambulance' } else { 'walk_in' }
        presentingComplaint = if ($edIndex -eq 1) { 'Chest pain' } elseif ($edIndex -eq 2) { 'Shortness of breath' } else { 'Abdominal pain' }
      } $adminToken).data
    if (-not $arrival) { continue }
    if ($edIndex -le 2) {
      $esi = if ($edIndex -eq 1) { 2 } else { 3 }
      Api POST "/emergency/registrations/$($arrival.id)/triage" @{
        esiLevel = $esi; triageCategory = if ($esi -eq 2) { 'emergency' } else { 'urgent' }
        painScale = if ($esi -eq 2) { 8 } else { 5 }; vitalTriggers = $esi -eq 2
        acuityNotes = 'Seeded demo triage'
      } $adminToken | Out-Null
      Api POST '/ops/ed/encounters' @{
        patientId = $patientId; triageLevel = $esi
        chiefComplaint = if ($esi -eq 2) { 'Chest pain' } else { 'Shortness of breath' }
      } $adminToken | Out-Null
    }
  }
  Write-Output "Emergency arrivals seeded: $edIndex"
}

# Triage opens the ED encounter the board and bays work on. Created as the nurse: an unpinned admin
# would fall back to the first hospital ever created, not this one.
$nurseLogin = (Api POST '/auth/login' @{ username = 'nurse@demo.squamed.local'; password = $Password } $null)
$nurseToken = $nurseLogin.data.accessToken
$triaged = (Api GET '/emergency/registrations?status=triaged' $null $adminToken).data
$edEncounters = (Api GET '/ops/ed/encounters' $null $nurseToken).data
foreach ($registration in @($triaged)) {
  if ($edEncounters | Where-Object { $_.patientId -eq $registration.patientId }) { continue }
  Api POST '/ops/ed/encounters' @{
    patientId = $registration.patientId
    triageLevel = $registration.triageEsi
    chiefComplaint = $registration.presentingComplaint
  } $nurseToken | Out-Null
}

# --- invoices -----------------------------------------------------------------
$billing = (Api POST '/auth/login' @{ username = 'billing@demo.squamed.local'; password = $Password } $null).data.accessToken
$invoices = 0
$chargeIndex = 0
foreach ($patientId in @($demoPatients | Select-Object -First 6)) {
  $chargeIndex++
  # An invoice bills charges already posted, so post one first.
  Api POST '/billing/charges' @{
    patientId = $patientId; hospitalId = $hospitalIds['DEMO']; chargeCode = "DEMO-CONSULT-$chargeIndex"
    chargeName = 'Consultation'; category = 'consultation'; quantity = 1; unitPriceQar = 150.0
    reason = 'demo consultation'
  } $billing | Out-Null
  $invoice = (Api POST '/billing/invoices' @{ patientId = $patientId; payerClass = 'general' } $billing).data
  if (-not $invoice) { continue }
  $invoices++
  if ($invoices -le 2) {
    Api POST "/billing/invoices/$($invoice.invoice.id)/payments" @{ method = 'card'; amountQar = 50.0 } $billing | Out-Null
  }
}
Write-Output "Invoices: $invoices"

# --- the patient portal account is linked to a real record --------------------
if ($linked) {
  Write-Output "Portal account already linked to patient $portalPatientId"
} else {
  $link = Api POST '/portal/accounts' @{ patientId = $portalPatientId; userId = $patientUserId } $adminToken
  if ($link) { Write-Output "Portal account linked to patient $portalPatientId" }
  else { Write-Output 'Portal link failed - check /portal/me as patient@demo.squamed.local' }
}

Write-Output ''
Write-Output "Hospitals: $($hospitalIds.Count), group: $($group.code)"
Write-Output "Patients: $(($seedPatientIds.Values | ForEach-Object { $_.Count } | Measure-Object -Sum).Sum)"
Write-Output "Appointments: $booked, encounters: $encounters, lab: $labOrders, radiology: $radOrders, invoices: $invoices"

# --- AI demo surfaces --------------------------------------------------------
# The imaging-AI screen, the eval tab and the incident register are empty on a fresh install: the
# vendor listing has to be certified, published and installed before a route can exist. These are
# demo rows, and the finding is labelled as such in the UI.
$doctorLogin = (Api POST '/auth/login' @{ username = 'doctor@demo.squamed.local'; password = $Password } $null)
$doctorToken = $doctorLogin.data.accessToken
$hospitalAdminLogin = (Api POST '/auth/login' @{ username = 'hospital.admin@demo.squamed.local'; password = $Password } $null)
$hospitalAdminToken = $hospitalAdminLogin.data.accessToken
$demoHospitalId = $hospitalIds['DEMO']

$developer = @((Api GET '/developer/accounts' $null $adminToken).data) | Where-Object { $_.email -eq 'imaging-lab@squamed.local' } | Select-Object -First 1
if (-not $developer) {
  $developer = (Api POST '/developer/accounts' @{ name = 'Squamed Imaging Lab'; email = 'imaging-lab@squamed.local'; organization = 'Squamed Labs' } $adminToken).data
}

$listing = @((Api GET '/marketplace/listings' $null $adminToken).data) | Where-Object { $_.code -eq 'CHEST-AI' } | Select-Object -First 1
if (-not $listing) {
  $listing = (Api POST '/marketplace/listings' @{
      code = 'CHEST-AI'; name = 'Chest X-ray Triage AI'; listingType = 'IMAGING_AI'; developerId = $developer.id
      description = 'Flags pneumothorax on chest radiographs'; version = '1.0.0'; listingFee = 0; countryCode = 'IN'; feeCurrency = 'INR'
    } $adminToken).data
  if ($listing) {
    Api POST "/marketplace/listings/$($listing.id)/security-gate" @{ passed = $true; notes = 'demo review' } $adminToken | Out-Null
    Api POST "/marketplace/listings/$($listing.id)/certify" @{} $adminToken | Out-Null
    Api POST "/marketplace/listings/$($listing.id)/certification" @{
      results = @{ security_review = $true; eval_passed = $true; docs_complete = $true; support_contact = $true }; notes = 'demo certification'
    } $adminToken | Out-Null
    Api POST "/marketplace/listings/$($listing.id)/publish" @{} $adminToken | Out-Null
    Write-Output "Imaging AI listing $($listing.code) certified and published"
  }
}

if ($listing) {
  $installs = @((Api GET '/marketplace/installs' $null $adminToken).data)
  if (-not ($installs | Where-Object { $_.listingId -eq $listing.id })) {
    Api POST "/marketplace/listings/$($listing.id)/install" @{ hospitalId = $demoHospitalId } $adminToken | Out-Null
  }
  $routes = @((Api GET '/imaging/ai/routes' $null $hospitalAdminToken).data)
  if (-not ($routes | Where-Object { $_.modality -eq 'DX' })) {
    Api POST '/imaging/ai/routes' @{
      listingId = $listing.id; modality = 'DX'; destinationAe = 'CHESTAI'; destinationHost = '127.0.0.1'; destinationPort = 4242
    } $hospitalAdminToken | Out-Null
  }
  $dispatches = @((Api GET '/imaging/ai/dispatches' $null $hospitalAdminToken).data)
  if (@($dispatches).Count -eq 0) {
    $aiPatient = @($seedPatientIds['DEMO'])[0]
    $aiEncounter = (Api POST '/encounters' @{ patientId = $aiPatient; chiefComplaint = 'cough'; reason = 'walk-in' } $doctorToken).data
    $aiOrder = (Api POST '/radiology/orders' @{
        patientId = $aiPatient; encounterId = $aiEncounter.id; hospitalId = $demoHospitalId
        modality = 'DX'; bodyPart = 'CHEST'; priority = 'routine'; clinicalNote = 'AI triage demo'
      } $doctorToken).data
    if ($aiOrder) {
      $dispatch = (Api POST '/imaging/ai/dispatches' @{ radOrderId = $aiOrder.id } $hospitalAdminToken).data
      if ($dispatch) {
        Api POST "/imaging/ai/dispatches/$($dispatch.id)/result" @{ status = 'SENT'; detail = 'demo delivery' } $hospitalAdminToken | Out-Null
        Api POST "/imaging/ai/dispatches/$($dispatch.id)/findings" @{
          summary = 'No pneumothorax. Mild bibasal atelectasis (simulated finding).'; confidence = 0.91; critical = $false
        } $hospitalAdminToken | Out-Null
        Write-Output "Imaging AI dispatch $($dispatch.id) with a simulated finding"
      }
    }
  }
}

$dataset = @((Api GET '/ai/evals/datasets' $null $adminToken).data) | Where-Object { $_.code -eq 'COMMAND-SMOKE' } | Select-Object -First 1
if (-not $dataset) {
  $created = Api POST '/ai/evals/datasets' @{
    code = 'COMMAND-SMOKE'; capability = 'command'; description = 'Seeded smoke set for the demo'
    cases = @(
      @{ input = 'how many patients'; expected = 'patients'; critical = $true },
      @{ input = 'open laboratory'; expected = 'laboratory'; critical = $false }
    )
  } $adminToken
  if ($created) {
    Api POST '/ai/governance/evals' @{
      capability = 'command'; subject = 'Squamed assistant'; suiteName = 'COMMAND-SMOKE'; casesPassed = 2; casesTotal = 2; notes = 'Seeded run'
    } $adminToken | Out-Null
    Write-Output 'AI eval dataset COMMAND-SMOKE seeded'
  }
}

$incidents = @((Api GET '/ai/governance/incidents' $null $adminToken).data)
if (@($incidents).Count -eq 0) {
  Api POST '/ai/governance/incidents' @{
    capability = 'chat'; severity = 'LOW'; summary = 'Redaction filter caught a phone number in a prompt'
    detail = 'The identifier was removed before the provider call.'
  } $adminToken | Out-Null
  Write-Output 'AI incident register seeded'
}