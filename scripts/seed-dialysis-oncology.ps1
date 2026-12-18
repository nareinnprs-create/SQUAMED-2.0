# Seeds realistic Indian demo records for Dialysis and Oncology / Day Care through the public API.
#
#   pwsh scripts/seed-dialysis-oncology.ps1                 # app on :8080
#   pwsh scripts/seed-dialysis-oncology.ps1 -Base http://host:8080
#
# Idempotent: patients are matched on phone, dialysis profiles on patient, sessions and oncology
# records on their seed marker; existing records are left alone and their child records are only
# filled in when missing. Everything goes through /api/v1 so product invariants (tenant pinning,
# pre/post vitals gates, pre-chemo checklist gates, BSA/dose calculation, billing event outbox)
# are exercised by the seed itself.

param(
  [string]$Base = 'http://localhost:8080',
  [string]$Password = 'Demo@12345'
)

$ErrorActionPreference = 'Stop'
$ApiBase = "$Base/api/v1"

function Api($method, $path, $body, $token) {
  $headers = @{}
  if ($token) { $headers['Authorization'] = "Bearer $token" }
  for ($attempt = 1; $attempt -le 3; $attempt++) {
    try {
      $params = @{ Method = $method; Uri = "$ApiBase$path"; Headers = $headers; TimeoutSec = 120 }
      if ($null -ne $body) {
        $params['ContentType'] = 'application/json'
        $params['Body'] = ($body | ConvertTo-Json -Depth 10 -Compress)
      }
      return Invoke-RestMethod @params
    } catch {
      $status = 0
      try { $status = [int]$_.Exception.Response.StatusCode } catch {}
      if (($status -eq 0 -or $status -eq 429 -or $status -ge 500) -and $attempt -lt 3) {
        Start-Sleep -Milliseconds 700
        continue
      }
      return $null
    }
  }
  return $null
}

function Iso($dt) { return $dt.ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ') }

$admin = Api POST '/auth/login' @{ username = 'admin@squamed.local'; password = 'Admin@12345' } $null
if (-not $admin) { throw "Cannot log in as admin@squamed.local - is the app running on $Base?" }
$adminToken = $admin.data.accessToken

$doctor = Api POST '/auth/login' @{ username = 'doctor@demo.squamed.local'; password = $Password } $null
if (-not $doctor) { throw 'The demo doctor does not exist - run scripts/seed-demo-users.ps1 first.' }
$doctorToken = $doctor.data.accessToken

$reception = Api POST '/auth/login' @{ username = 'reception@demo.squamed.local'; password = $Password } $null
$patientToken = if ($reception) { $reception.data.accessToken } else { $adminToken }

$hospitals = (Api GET '/hospital-config/hospitals' $null $adminToken).data
$hospital = $hospitals | Where-Object { $_.code -eq 'DEMO' } | Select-Object -First 1
if (-not $hospital) { throw 'Demo hospital DEMO not found - run scripts/seed-demo-data.ps1 first.' }
$hospitalId = $hospital.id

$script:createdCount = 0
$script:skippedCount = 0

function EnsurePatient($spec) {
  $found = (Api GET "/patients?query=$($spec.phone)&hospitalId=$hospitalId&size=10" $null $adminToken).data |
    Where-Object { $_.phone -eq $spec.phone } | Select-Object -First 1
  if ($found) { return $found.id }
  $created = Api POST '/patients' @{
    firstName = $spec.firstName
    lastName = $spec.lastName
    gender = $spec.gender
    dateOfBirth = $spec.dateOfBirth
    phone = $spec.phone
    bloodGroup = $spec.bloodGroup
    addressLine1 = $spec.address
    city = $spec.city
    country = 'India'
    hospitalId = $hospitalId
  } $patientToken
  if ($created -and $created.data.patient) {
    $script:createdCount = [int]$script:createdCount + 1
    Write-Host "Created patient $($spec.firstName) $($spec.lastName) ($($spec.phone))"
    return $created.data.patient.id
  }
  Write-Host "  ! failed to create patient $($spec.firstName) $($spec.lastName)"
  return $null
}

$now = Get-Date
$today = $now.Date
$tomorrow = $today.AddDays(1)

# =============================================================================
# Dialysis
# =============================================================================
$dialysisPatients = @(
  @{
    key = 'ramesh'; firstName = 'Ramesh'; lastName = 'Kulkarni'; gender = 'male'; dateOfBirth = '1966-03-14'
    phone = '9820011001'; bloodGroup = 'B+'; address = '14 Shivaji Nagar, Kothrud'; city = 'Pune'
    accessType = 'avf'; dryWeightKg = 64.5; hepatitisStatus = 'negative'; startDate = '2024-02-12'
    frequency = '3x/week (Mon/Wed/Fri)'; machine = 'HD-03'; dialyzer = 'F6 HPS'; ufGoalMl = 2800
    preWeight = 67.2; postWeight = 64.8; complication = $true
  },
  @{
    key = 'sunita'; firstName = 'Sunita'; lastName = 'Deshmukh'; gender = 'female'; dateOfBirth = '1972-08-22'
    phone = '9820011002'; bloodGroup = 'O+'; address = 'Flat 402, Sahyadri Residency, Baner'; city = 'Pune'
    accessType = 'avg'; dryWeightKg = 54.0; hepatitisStatus = 'hbsag_positive'; startDate = '2023-07-03'
    frequency = '3x/week (Tue/Thu/Sat)'; machine = 'HD-05'; dialyzer = 'F7 HPS'; ufGoalMl = 2200
    preWeight = 56.4; postWeight = 54.3; complication = $false
  },
  @{
    key = 'imran'; firstName = 'Imran'; lastName = 'Shaikh'; gender = 'male'; dateOfBirth = '1980-11-09'
    phone = '9820011003'; bloodGroup = 'A+'; address = '22 Kondhwa Road, Camp'; city = 'Pune'
    accessType = 'cvc'; dryWeightKg = 71.0; hepatitisStatus = 'hcv_positive'; startDate = '2025-01-20'
    frequency = '3x/week (Mon/Wed/Fri)'; machine = 'HD-01'; dialyzer = 'F8 HPS'; ufGoalMl = 3200
    preWeight = 74.6; postWeight = 71.2; complication = $true
  },
  @{
    key = 'lakshmi'; firstName = 'Lakshmi'; lastName = 'Nair'; gender = 'female'; dateOfBirth = '1964-05-30'
    phone = '9820011004'; bloodGroup = 'AB+'; address = '7 Viman Nagar, Phoenix Road'; city = 'Pune'
    accessType = 'permcath'; dryWeightKg = 58.5; hepatitisStatus = 'negative'; startDate = '2024-09-16'
    frequency = '2x/week (Tue/Sat)'; machine = 'HD-07'; dialyzer = 'F6 HPS'; ufGoalMl = 2000
    preWeight = 60.7; postWeight = 58.7; complication = $false
  }
)

$dialysisProfileIds = @{}
foreach ($p in $dialysisPatients) {
  $patientId = EnsurePatient $p
  if (-not $patientId) { continue }
  $existingProfiles = (Api GET '/dialysis/patients' $null $doctorToken).data
  $profile = $existingProfiles | Where-Object { $_.patientId -eq $patientId } | Select-Object -First 1
  if (-not $profile) {
    $profile = (Api POST '/dialysis/patients' @{
      hospitalId = $hospitalId
      patientId = $patientId
      accessType = $p.accessType
      dryWeightKg = $p.dryWeightKg
      hepatitisStatus = $p.hepatitisStatus
      bloodGroup = $p.bloodGroup
      dialysisStartDate = $p.startDate
      frequency = $p.frequency
      targetDurationMin = 240
      nephrologistName = 'Dr. Anil Kulkarni'
      notes = 'seed-dialysis-oncology'
    } $doctorToken).data
    if ($profile) { $script:createdCount = [int]$script:createdCount + 1; Write-Output "Registered dialysis patient $($p.firstName) $($p.lastName)" }
    else { Write-Output "  ! failed to register dialysis patient $($p.firstName) $($p.lastName)"; continue }
  } else {
    $script:skippedCount = [int]$script:skippedCount + 1
  }
  $dialysisProfileIds[$p.key] = $profile.id
  $sessions = (Api GET '/dialysis/sessions' $null $doctorToken).data
  $completedMarker = "seed-dialysis-oncology:completed:$($p.key)"
  $scheduledMarker = "seed-dialysis-oncology:scheduled:$($p.key)"

  # Completed session with the full intradialytic record.
  $completed = $sessions | Where-Object { $_.patientId -eq $patientId -and $_.notes -eq $completedMarker } | Select-Object -First 1
  if (-not $completed) {
    $completed = (Api POST '/dialysis/sessions' @{
      hospitalId = $hospitalId
      patientId = $patientId
      profileId = $profile.id
      scheduledStartAt = (Iso ($today.AddHours(7)))
      shift = 'morning'
      machineNo = $p.machine
      dialyzerName = $p.dialyzer
      ufGoalMl = $p.ufGoalMl
      notes = $completedMarker
    } $doctorToken).data
    if ($completed) { $script:createdCount = [int]$script:createdCount + 1; Write-Output "Scheduled completed dialysis session for $($p.firstName)" }
  } else { $script:skippedCount = [int]$script:skippedCount + 1 }

  if ($completed -and $completed.status -ne 'completed') {
    $sid = $completed.id
    $vitals = (Api GET "/dialysis/sessions/$sid/vitals" $null $doctorToken).data
    if (-not ($vitals | Where-Object { $_.phase -eq 'pre' })) {
      Api POST "/dialysis/sessions/$sid/vitals" @{
        phase = 'pre'; systolic = 146; diastolic = 88; pulse = 82; temperatureC = 36.8; spo2 = 97
        weightKg = $p.preWeight; notes = 'Pre-dialysis assessment'
      } $doctorToken | Out-Null
    }
    if ($completed.status -eq 'scheduled') {
      Api PATCH "/dialysis/sessions/$sid/assign" @{
        shift = 'morning'; machineNo = $p.machine; dialyzerName = $p.dialyzer; ufGoalMl = $p.ufGoalMl
      } $doctorToken | Out-Null
      $rx = Api GET "/dialysis/sessions/$sid/prescription" $null $doctorToken
      if (-not $rx) {
        Api POST "/dialysis/sessions/$sid/prescription" @{
          bloodFlowMlMin = 300; dialysateFlowMlMin = 500; dialysateTempC = 36.5
          dialysateConcentration = '1.5% bicarbonate'; durationMin = 240; ufGoalMl = $p.ufGoalMl
          ufRateMlHr = [Math]::Round($p.ufGoalMl / 4.0, 1); anticoagulation = 'Heparin'
          heparinDoseUnits = 2000; dialyzerName = $p.dialyzer
          notes = 'Standard 4-hour bicarbonate haemodialysis'
        } $doctorToken | Out-Null
      }
      Api PATCH "/dialysis/sessions/$sid/status" @{ status = 'in_progress' } $doctorToken | Out-Null
    }
    $meds = (Api GET "/dialysis/sessions/$sid/medications" $null $doctorToken).data
    if (-not $meds -or @($meds).Count -eq 0) {
      Api POST "/dialysis/sessions/$sid/medications" @{ drugName = 'Erythropoietin'; dose = '4000 IU'; route = 'sc'; notes = 'Post-dialysis dose' } $doctorToken | Out-Null
      Api POST "/dialysis/sessions/$sid/medications" @{ drugName = 'Heparin'; dose = '2000 units'; route = 'iv'; notes = 'Loading dose at start' } $doctorToken | Out-Null
      Api POST "/dialysis/sessions/$sid/medications" @{ drugName = 'Iron sucrose'; dose = '100 mg'; route = 'iv'; notes = 'In 100 ml NS over 30 min' } $doctorToken | Out-Null
    }
    $complications = (Api GET "/dialysis/sessions/$sid/complications" $null $doctorToken).data
    if ((-not $complications -or @($complications).Count -eq 0) -and $p.complication) {
      Api POST "/dialysis/sessions/$sid/complications" @{
        complicationType = 'hypotension'; severity = 'mild'
        description = 'BP dropped to 92/58 mmHg at 2 hours'; actionTaken = 'Head-low position, 100 ml normal saline bolus, UF rate reduced'
      } $doctorToken | Out-Null
    }
    $consumables = (Api GET "/dialysis/sessions/$sid/consumables" $null $doctorToken).data
    if (-not $consumables -or @($consumables).Count -eq 0) {
      Api POST "/dialysis/sessions/$sid/consumables" @{ name = 'Dialyzer F6 HPS'; quantity = 1; unitPriceInr = 1450 } $doctorToken | Out-Null
      Api POST "/dialysis/sessions/$sid/consumables" @{ name = 'Blood lines'; quantity = 1; unitPriceInr = 380 } $doctorToken | Out-Null
      Api POST "/dialysis/sessions/$sid/consumables" @{ name = 'AV fistula needle 16G'; quantity = 2; unitPriceInr = 95 } $doctorToken | Out-Null
      Api POST "/dialysis/sessions/$sid/consumables" @{ name = 'Normal saline 0.9% 500 ml'; quantity = 1; unitPriceInr = 120 } $doctorToken | Out-Null
    }
    $vitals = (Api GET "/dialysis/sessions/$sid/vitals" $null $doctorToken).data
    if (-not ($vitals | Where-Object { $_.phase -eq 'post' })) {
      Api POST "/dialysis/sessions/$sid/vitals" @{
        phase = 'post'; systolic = 132; diastolic = 80; pulse = 76; temperatureC = 36.6; spo2 = 98
        weightKg = $p.postWeight; notes = 'Post-dialysis; target weight achieved'
      } $doctorToken | Out-Null
    }
    Api PATCH "/dialysis/sessions/$sid/status" @{ status = 'completed' } $doctorToken | Out-Null
    Write-Output "Completed dialysis session for $($p.firstName) $($p.lastName)"
  }

  # Upcoming scheduled session.
  $scheduled = $sessions | Where-Object { $_.patientId -eq $patientId -and $_.notes -eq $scheduledMarker } | Select-Object -First 1
  if (-not $scheduled) {
    $scheduled = (Api POST '/dialysis/sessions' @{
      hospitalId = $hospitalId
      patientId = $patientId
      profileId = $profile.id
      scheduledStartAt = (Iso ($tomorrow.AddHours(7)))
      shift = 'morning'
      machineNo = $p.machine
      dialyzerName = $p.dialyzer
      ufGoalMl = $p.ufGoalMl
      notes = $scheduledMarker
    } $doctorToken).data
    if ($scheduled) { $script:createdCount = [int]$script:createdCount + 1; Write-Output "Scheduled upcoming dialysis session for $($p.firstName)" }
  } else { $script:skippedCount = [int]$script:skippedCount + 1 }
}

# =============================================================================
# Oncology / Day Care
# =============================================================================
$oncologyPatients = @(
  @{
    key = 'priya'; firstName = 'Priya'; lastName = 'Menon'; gender = 'female'; dateOfBirth = '1980-04-18'
    phone = '9820022001'; bloodGroup = 'O-'; address = '301 Rose Villa, Koregaon Park'; city = 'Pune'
    cancerType = 'Carcinoma breast'; primarySite = 'Left breast'; histology = 'Invasive ductal carcinoma'
    icdCode = 'C50.9'; stagingSystem = 'TNM'; tnmT = 'T2'; tnmN = 'N1'; tnmM = 'M0'
    overallStage = 'Stage IIB'; grade = 'G2'; diagnosisDate = '2026-11-02'; oncologist = 'Dr. Sneha Iyer'
    regimenName = 'AC (Doxorubicin + Cyclophosphamide)'; regimenCode = 'AC-21'
    cycle = 1; totalCycles = 4; heightCm = 158; weightKg = 56; plannedOffset = 0
    drugs = @(
      @{ drugName = 'Doxorubicin'; dosePerM2 = 60; doseUnit = 'mg'; route = 'IV'; infusionDurationMin = 30; dayNumber = 1 },
      @{ drugName = 'Cyclophosphamide'; dosePerM2 = 600; doseUnit = 'mg'; route = 'IV'; infusionDurationMin = 60; dayNumber = 1 }
    )
    flow = 'in_progress'
    resourceType = 'chair'; resourceLabel = 'Chair 3'
    infusions = @(
      @{ drugName = 'Doxorubicin'; dose = '94 mg'; rate = 250; route = 'IV'; end = $true; reactionSeverity = 'mild'; reaction = 'Nausea'; action = 'Infusion paused 10 min, Ondansetron 8 mg IV given' },
      @{ drugName = 'Cyclophosphamide'; dose = '941 mg'; rate = 200; route = 'IV'; end = $false; reactionSeverity = ''; reaction = ''; action = '' }
    )
    supportive = @(
      @{ drugName = 'Ondansetron'; dose = '8 mg'; route = 'iv'; frequency = '8 hourly'; administered = $true },
      @{ drugName = 'Dexamethasone'; dose = '8 mg'; route = 'iv'; frequency = 'Once daily'; administered = $false },
      @{ drugName = 'Pantoprazole'; dose = '40 mg'; route = 'oral'; frequency = 'Once daily'; administered = $false }
    )
    followUpDays = 21; followUpPurpose = 'Post-cycle review, CBC and toxicity assessment'
  },
  @{
    key = 'vikram'; firstName = 'Vikram'; lastName = 'Singh'; gender = 'male'; dateOfBirth = '1964-09-25'
    phone = '9820022002'; bloodGroup = 'B+'; address = '18 Aurangabad Road, Hadapsar'; city = 'Pune'
    cancerType = 'Non-small cell lung carcinoma'; primarySite = 'Right upper lobe'; histology = 'Adenocarcinoma'
    icdCode = 'C34.1'; stagingSystem = 'TNM'; tnmT = 'T3'; tnmN = 'N2'; tnmM = 'M0'
    overallStage = 'Stage IIIA'; grade = 'G2'; diagnosisDate = '2026-10-14'; oncologist = 'Dr. Rajesh Rao'
    regimenName = 'Carboplatin + Paclitaxel'; regimenCode = 'CP-21'
    cycle = 2; totalCycles = 4; heightCm = 170; weightKg = 68; plannedOffset = -21
    drugs = @(
      @{ drugName = 'Paclitaxel'; dosePerM2 = 175; doseUnit = 'mg'; route = 'IV'; infusionDurationMin = 180; dayNumber = 1 },
      @{ drugName = 'Carboplatin'; doseMg = 450; doseUnit = 'mg'; route = 'IV'; infusionDurationMin = 60; dayNumber = 1 }
    )
    flow = 'completed'
    resourceType = 'bed'; resourceLabel = 'Bed 2'
    infusions = @(
      @{ drugName = 'Paclitaxel'; dose = '314 mg'; rate = 180; route = 'IV'; end = $true; reactionSeverity = 'none'; reaction = ''; action = '' },
      @{ drugName = 'Carboplatin'; dose = '450 mg'; rate = 250; route = 'IV'; end = $true; reactionSeverity = 'none'; reaction = ''; action = '' }
    )
    supportive = @(
      @{ drugName = 'Ondansetron'; dose = '8 mg'; route = 'iv'; frequency = '8 hourly'; administered = $true },
      @{ drugName = 'Folic acid'; dose = '5 mg'; route = 'oral'; frequency = 'Once daily'; administered = $false }
    )
    followUpDays = 14; followUpPurpose = 'Chemotherapy toxicity review and repeat CBC'
  },
  @{
    key = 'anjali'; firstName = 'Anjali'; lastName = 'Sharma'; gender = 'female'; dateOfBirth = '1988-01-12'
    phone = '9820022003'; bloodGroup = 'A+'; address = '9 Ganesh Peth, Near Mandai'; city = 'Pune'
    cancerType = 'Carcinoma cervix'; primarySite = 'Uterine cervix'; histology = 'Squamous cell carcinoma'
    icdCode = 'C53.9'; stagingSystem = 'FIGO'; tnmT = 'T2b'; tnmN = 'N0'; tnmM = 'M0'
    overallStage = 'Stage IIB'; grade = 'G2'; diagnosisDate = '2026-11-20'; oncologist = 'Dr. Sneha Iyer'
    regimenName = 'Weekly Cisplatin'; regimenCode = 'CIS-W'
    cycle = 1; totalCycles = 5; heightCm = 160; weightKg = 52; plannedOffset = 1
    drugs = @(
      @{ drugName = 'Cisplatin'; dosePerM2 = 40; doseUnit = 'mg'; route = 'IV'; infusionDurationMin = 120; dayNumber = 1 }
    )
    flow = 'cleared'
    resourceType = 'chair'; resourceLabel = 'Chair 5'
    infusions = @()
    supportive = @(
      @{ drugName = 'Ondansetron'; dose = '8 mg'; route = 'iv'; frequency = '8 hourly'; administered = $false },
      @{ drugName = 'Aprepitant'; dose = '125 mg'; route = 'oral'; frequency = 'Day 1 only'; administered = $false }
    )
    followUpDays = 7; followUpPurpose = 'Weekly cisplatin review and renal function'
  },
  @{
    key = 'suresh'; firstName = 'Suresh'; lastName = 'Pillai'; gender = 'male'; dateOfBirth = '1971-06-06'
    phone = '9820022004'; bloodGroup = 'O+'; address = '44 Karve Road, Erandwane'; city = 'Pune'
    cancerType = 'Carcinoma colon'; primarySite = 'Rectosigmoid junction'; histology = 'Adenocarcinoma'
    icdCode = 'C18.7'; stagingSystem = 'TNM'; tnmT = 'T3'; tnmN = 'N1'; tnmM = 'M0'
    overallStage = 'Stage IIIB'; grade = 'G2'; diagnosisDate = '2026-11-08'; oncologist = 'Dr. Rajesh Rao'
    regimenName = 'FOLFOX (Oxaliplatin + Leucovorin + 5-FU)'; regimenCode = 'FOLFOX-14'
    cycle = 1; totalCycles = 6; heightCm = 166; weightKg = 61; plannedOffset = 2
    drugs = @(
      @{ drugName = 'Oxaliplatin'; dosePerM2 = 85; doseUnit = 'mg'; route = 'IV'; infusionDurationMin = 120; dayNumber = 1 },
      @{ drugName = 'Leucovorin'; dosePerM2 = 400; doseUnit = 'mg'; route = 'IV'; infusionDurationMin = 120; dayNumber = 1 },
      @{ drugName = 'Fluorouracil'; dosePerM2 = 400; doseUnit = 'mg'; route = 'IV'; infusionDurationMin = 15; dayNumber = 1 }
    )
    flow = 'planned_partial'
    resourceType = 'chair'; resourceLabel = ''
    infusions = @()
    supportive = @(
      @{ drugName = 'Ondansetron'; dose = '8 mg'; route = 'iv'; frequency = '8 hourly'; administered = $false }
    )
    followUpDays = 14; followUpPurpose = 'Pre-cycle 2 clearance and neuropathy check'
  },
  @{
    key = 'farida'; firstName = 'Farida'; lastName = 'Khan'; gender = 'female'; dateOfBirth = '1976-12-03'
    phone = '9820022005'; bloodGroup = 'B-'; address = '12 MG Road, Camp'; city = 'Pune'
    cancerType = 'Diffuse large B-cell lymphoma'; primarySite = 'Cervical lymph nodes'; histology = 'DLBCL'
    icdCode = 'C83.3'; stagingSystem = 'Ann Arbor'; tnmT = ''; tnmN = ''; tnmM = ''
    overallStage = 'Stage II'; grade = 'High grade'; diagnosisDate = '2026-10-28'; oncologist = 'Dr. Sneha Iyer'
    regimenName = 'R-CHOP'; regimenCode = 'RCHOP-21'
    cycle = 1; totalCycles = 6; heightCm = 154; weightKg = 59; plannedOffset = -7
    drugs = @(
      @{ drugName = 'Rituximab'; dosePerM2 = 375; doseUnit = 'mg'; route = 'IV'; infusionDurationMin = 240; dayNumber = 1 },
      @{ drugName = 'Cyclophosphamide'; dosePerM2 = 750; doseUnit = 'mg'; route = 'IV'; infusionDurationMin = 60; dayNumber = 1 },
      @{ drugName = 'Doxorubicin'; dosePerM2 = 50; doseUnit = 'mg'; route = 'IV'; infusionDurationMin = 30; dayNumber = 1 },
      @{ drugName = 'Vincristine'; dosePerM2 = 1.4; doseUnit = 'mg'; route = 'IV'; infusionDurationMin = 15; dayNumber = 1 }
    )
    flow = 'completed'
    resourceType = 'chair'; resourceLabel = 'Chair 1'
    infusions = @(
      @{ drugName = 'Rituximab'; dose = '652 mg'; rate = 150; route = 'IV'; end = $true; reactionSeverity = 'mild'; reaction = 'Chills and rigors'; action = 'Infusion slowed, Paracetamol 650 mg PO given' }
    )
    supportive = @(
      @{ drugName = 'Allopurinol'; dose = '300 mg'; route = 'oral'; frequency = 'Once daily'; administered = $true },
      @{ drugName = 'Prednisolone'; dose = '100 mg'; route = 'oral'; frequency = 'Once daily x 5 days'; administered = $false }
    )
    followUpDays = 10; followUpPurpose = 'Post-RCHOP review and tumour lysis monitoring'
  }
)

$requiredChecklistResults = @{
  cbc = 'Hb 11.4 g/dL, WBC 6.2, platelets 210'
  anc = 'ANC 2.8 x 10^9/L'
  rft = 'Creatinine 0.9 mg/dL, eGFR 92'
  lft = 'Bilirubin 0.6 mg/dL, ALT 28, AST 32'
  ecg = 'Sinus rhythm, LVEF 60%'
  consent = 'Informed consent signed by patient'
  bsa_check = 'Height/weight verified, BSA computed'
  pregnancy = 'Urine pregnancy test negative'
}

$oncologyCounts = @{ diagnoses = 0; orders = 0; admissions = 0; infusions = 0; supportive = 0; followups = 0 }

foreach ($p in $oncologyPatients) {
  $patientId = EnsurePatient $p
  if (-not $patientId) { continue }

  $diagnoses = (Api GET "/oncology/diagnoses?patientId=$patientId" $null $doctorToken).data
  $diagnosis = $diagnoses | Where-Object { $_.notes -eq 'seed-dialysis-oncology' } | Select-Object -First 1
  if (-not $diagnosis) {
    $diagnosis = (Api POST '/oncology/diagnoses' @{
      hospitalId = $hospitalId
      patientId = $patientId
      cancerType = $p.cancerType
      primarySite = $p.primarySite
      histology = $p.histology
      icdCode = $p.icdCode
      stagingSystem = $p.stagingSystem
      tnmT = $p.tnmT
      tnmN = $p.tnmN
      tnmM = $p.tnmM
      overallStage = $p.overallStage
      grade = $p.grade
      diagnosisDate = $p.diagnosisDate
      oncologistName = $p.oncologist
      notes = 'seed-dialysis-oncology'
    } $doctorToken).data
    if ($diagnosis) { $oncologyCounts['diagnoses'] = [int]$oncologyCounts['diagnoses'] + 1; Write-Output "Recorded cancer diagnosis for $($p.firstName) $($p.lastName): $($p.cancerType)" }
    else { Write-Output "  ! failed to record diagnosis for $($p.firstName)"; continue }
  }

  $orders = (Api GET "/oncology/orders?patientId=$patientId" $null $doctorToken).data
  $order = $orders | Where-Object { $_.notes -eq 'seed-dialysis-oncology' } | Select-Object -First 1
  if ($order) { $script:skippedCount = [int]$script:skippedCount + 1 }
  if (-not $order) {
    $drugs = @()
    foreach ($d in $p.drugs) {
      $drug = @{ drugName = $d.drugName; doseUnit = $d.doseUnit; route = $d.route; infusionDurationMin = $d.infusionDurationMin; dayNumber = $d.dayNumber }
      if ($d.ContainsKey('dosePerM2')) { $drug['dosePerM2'] = $d.dosePerM2 }
      if ($d.ContainsKey('doseMg')) { $drug['doseMg'] = $d.doseMg }
      $drugs += $drug
    }
    $order = (Api POST '/oncology/orders' @{
      hospitalId = $hospitalId
      patientId = $patientId
      diagnosisId = $diagnosis.id
      regimenName = $p.regimenName
      regimenCode = $p.regimenCode
      cycleNumber = $p.cycle
      totalCycles = $p.totalCycles
      heightCm = $p.heightCm
      weightKg = $p.weightKg
      plannedDate = $today.AddDays($p.plannedOffset).ToString('yyyy-MM-dd')
      orderedByName = $p.oncologist
      notes = 'seed-dialysis-oncology'
      drugs = @($drugs)
    } $doctorToken).data
    if ($order) { $oncologyCounts['orders'] = [int]$oncologyCounts['orders'] + 1; Write-Output "Ordered $($p.regimenName) cycle $($p.cycle) for $($p.firstName) (BSA $([Math]::Round($order.bsaM2, 3)) m2)" }
    else { Write-Output "  ! failed to order chemotherapy for $($p.firstName)"; continue }
  }

  if ($p.flow -eq 'planned_partial') {
    # Only the CBC is back; leave the rest pending so the clearance gate can be demonstrated.
    $checklist = (Api GET "/oncology/orders/$($order.id)/checklist" $null $doctorToken).data
    $cbc = $checklist | Where-Object { $_.itemCode -eq 'cbc' } | Select-Object -First 1
    if ($cbc -and -not $cbc.checked) {
      Api PATCH "/oncology/orders/$($order.id)/checklist/$($cbc.id)/check" @{ resultValue = $requiredChecklistResults.cbc } $doctorToken | Out-Null
    }
  } else {
    $checklist = (Api GET "/oncology/orders/$($order.id)/checklist" $null $doctorToken).data
    foreach ($item in @($checklist)) {
      if (-not $item.checked -and ($item.required -or $requiredChecklistResults.ContainsKey($item.itemCode))) {
        $val = if ($requiredChecklistResults.ContainsKey($item.itemCode)) { $requiredChecklistResults[$item.itemCode] } else { 'Reviewed' }
        Api PATCH "/oncology/orders/$($order.id)/checklist/$($item.id)/check" @{ resultValue = $val } $doctorToken | Out-Null
      }
    }
    if ($order.status -eq 'planned') {
      $order = (Api PATCH "/oncology/orders/$($order.id)/status" @{ status = 'cleared' } $doctorToken).data
    }
  }

  # Day-care admission with chair / bed assignment.
  $admissions = (Api GET "/oncology/daycare/admissions?patientId=$patientId" $null $doctorToken).data
  $admission = $admissions | Where-Object { $_.chemoOrderId -eq $order.id } | Select-Object -First 1
  if (-not $admission -and $p.resourceLabel) {
    $admission = (Api POST '/oncology/daycare/admissions' @{
      hospitalId = $hospitalId
      patientId = $patientId
      chemoOrderId = $order.id
      unitName = 'Day Care'
      resourceType = $p.resourceType
      resourceLabel = $p.resourceLabel
      attendingDoctor = $p.oncologist
      notes = 'seed-dialysis-oncology'
    } $doctorToken).data
    if ($admission) { $oncologyCounts['admissions'] = [int]$oncologyCounts['admissions'] + 1; Write-Output "Admitted $($p.firstName) to day care ($($p.resourceType) $($p.resourceLabel))" }
  }

  # Infusion administration records.
  if (@($p.infusions).Count -gt 0) {
    $existingInfusions = (Api GET "/oncology/infusions?orderId=$($order.id)" $null $doctorToken).data
    if (-not $existingInfusions -or @($existingInfusions).Count -eq 0) {
      foreach ($inf in $p.infusions) {
        $started = (Api POST '/oncology/infusions' @{
          hospitalId = $hospitalId
          patientId = $patientId
          chemoOrderId = $order.id
          daycareAdmissionId = if ($admission) { $admission.id } else { $null }
          drugName = $inf.drugName
          dose = $inf.dose
          rateMlPerHr = $inf.rate
          route = $inf.route
        } $doctorToken).data
        if (-not $started) { Write-Output "  ! failed to start $($inf.drugName) infusion for $($p.firstName)"; continue }
        $oncologyCounts['infusions'] = [int]$oncologyCounts['infusions'] + 1
        if ($inf.end) {
          $patch = @{ status = 'completed' }
          if ($inf.reactionSeverity) {
            $patch['reactionSeverity'] = $inf.reactionSeverity
            $patch['adverseReaction'] = $inf.reaction
            $patch['reactionAction'] = $inf.action
          }
          Api PATCH "/oncology/infusions/$($started.id)" $patch $doctorToken | Out-Null
        }
      }
      Write-Output "Recorded infusions for $($p.firstName) $($p.lastName)"
    }
  }

  if ($p.flow -eq 'completed' -and $order.status -eq 'in_progress') {
    Api PATCH "/oncology/orders/$($order.id)/status" @{ status = 'completed' } $doctorToken | Out-Null
  }

  # Supportive medications.
  $existingSupp = (Api GET "/oncology/supportive-meds?orderId=$($order.id)" $null $doctorToken).data
  if (-not $existingSupp -or @($existingSupp).Count -eq 0) {
    foreach ($med in $p.supportive) {
      $created = (Api POST '/oncology/supportive-meds' @{
        hospitalId = $hospitalId
        patientId = $patientId
        chemoOrderId = $order.id
        drugName = $med.drugName
        dose = $med.dose
        route = $med.route
        frequency = $med.frequency
        status = if ($med.administered) { 'administered' } else { 'planned' }
      } $doctorToken).data
      if ($created) { $oncologyCounts['supportive'] = [int]$oncologyCounts['supportive'] + 1 }
    }
    Write-Output "Added supportive medications for $($p.firstName)"
  }

  # Follow-up.
  $existingFollowUps = (Api GET "/oncology/follow-ups?patientId=$patientId" $null $doctorToken).data
  $followUp = $existingFollowUps | Where-Object { $_.notes -eq 'seed-dialysis-oncology' } | Select-Object -First 1
  if (-not $followUp) {
    $created = (Api POST '/oncology/follow-ups' @{
      hospitalId = $hospitalId
      patientId = $patientId
      diagnosisId = $diagnosis.id
      chemoOrderId = $order.id
      followUpDate = $today.AddDays($p.followUpDays).ToString('yyyy-MM-dd')
      purpose = $p.followUpPurpose
      clinicianName = $p.oncologist
      notes = 'seed-dialysis-oncology'
    } $doctorToken).data
    if ($created) { $oncologyCounts['followups'] = [int]$oncologyCounts['followups'] + 1 }
  }
}

Write-Output ''
Write-Output ("Dialysis/Oncology seed complete for hospital {0} ({1})" -f $hospital.name, $hospital.code)
Write-Output ("Patients: {0} created, {1} existing records skipped" -f $script:createdCount, $script:skippedCount)
Write-Output ("Oncology: {0} diagnoses, {1} chemo orders, {2} day-care admissions, {3} infusions, {4} supportive meds, {5} follow-ups created" -f `
    $oncologyCounts.diagnoses, $oncologyCounts.orders, $oncologyCounts.admissions, $oncologyCounts.infusions, $oncologyCounts.supportive, $oncologyCounts.followups)
Write-Output 'Seeded dialysis patients: Ramesh Kulkarni (AVF), Sunita Deshmukh (AVG, HBsAg+), Imran Shaikh (CVC, HCV+), Lakshmi Nair (Permcath).'
Write-Output 'Seeded oncology patients: Priya Menon (breast, AC in progress), Vikram Singh (NSCLC, CP completed), Anjali Sharma (cervix, weekly cisplatin cleared), Suresh Pillai (colon, FOLFOX planned/partial checklist), Farida Khan (DLBCL, R-CHOP completed).'
