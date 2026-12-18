# Seeds realistic maternity (ANC -> labour -> delivery -> newborn -> NICU -> postnatal -> discharge)
# and paediatric (OPD, immunisation, admission, newborn follow-up) demo records through the public API.
#
#   pwsh scripts/seed-maternity-paediatrics.ps1
#   pwsh scripts/seed-maternity-paediatrics.ps1 -Base http://host:8080
#
# Idempotent: existing demo patients and workflow rows are found and reused; only missing steps are created.

param(
  [string]$Base = 'http://localhost:8080',
  [string]$Password = 'Demo@12345',
  [string]$HospitalCode = 'DEMO'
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
      $params['Body'] = ($body | ConvertTo-Json -Depth 10 -Compress)
    }
    return Invoke-RestMethod @params
  } catch {
    return $null
  }
}

function EnsurePatient($adminToken, $hospitalId, $firstName, $lastName, $gender, $dob, $phone) {
  $found = @((Api GET "/patients?query=$([uri]::EscapeDataString($lastName))&hospitalId=$hospitalId&size=50" $null $adminToken).data)
  $match = $found | Where-Object { $_.firstName -eq $firstName -and $_.lastName -eq $lastName } | Select-Object -First 1
  if ($match) { return $match }
  $created = Api POST '/patients' @{
    firstName = $firstName; lastName = $lastName; gender = $gender; dateOfBirth = $dob; phone = $phone; hospitalId = $hospitalId
  } $adminToken
  if (-not $created) { return $null }
  return $created.data.patient
}

$admin = Api POST '/auth/login' @{ username = 'admin@squamed.local'; password = 'Admin@12345' } $null
if (-not $admin) { throw "Cannot log in as admin@squamed.local - is the app running on $Base?" }
$adminToken = $admin.data.accessToken

$hospitals = @((Api GET '/hospital-config/hospitals' $null $adminToken).data)
$hospital = $hospitals | Where-Object { $_.code -eq $HospitalCode } | Select-Object -First 1
if (-not $hospital) { throw "Hospital $HospitalCode not found - run scripts/seed-demo-data.ps1 first." }
$demoHospitalId = $hospital.id

$today = Get-Date
$todayStr = $today.ToString('yyyy-MM-dd')

# --- patients ---------------------------------------------------------------
$allPatients = @((Api GET "/patients?query=&hospitalId=$demoHospitalId&size=200" $null $adminToken).data)
$mother = $allPatients | Where-Object { $_.gender -eq 'female' -and $_.dateOfBirth -and $_.dateOfBirth -lt $today.AddYears(-18).ToString('yyyy-MM-dd') } | Select-Object -First 1
if (-not $mother) {
  $mother = EnsurePatient $adminToken $demoHospitalId 'Meera' 'Maternity Demo' 'female' '1994-05-12' '9800001701'
}
if (-not $mother) { throw 'Could not find or create a maternity demo patient.' }
$motherId = $mother.id

$childOne = EnsurePatient $adminToken $demoHospitalId 'Aarav' 'Paed Demo One' 'male' $today.AddYears(-2).AddDays(-15).ToString('yyyy-MM-dd') '9800001702'
$childTwo = EnsurePatient $adminToken $demoHospitalId 'Diya' 'Paed Demo Two' 'female' $today.AddMonths(-9).ToString('yyyy-MM-dd') '9800001703'
if (-not $childOne) { throw 'Could not find or create the first paediatric demo patient.' }
$childOneId = $childOne.id

# --- maternity: ANC registration + visits ----------------------------------
$registrations = @((Api GET "/maternity/anc-registrations?patientId=$motherId" $null $adminToken).data)
$registration = $registrations | Select-Object -First 1
if (-not $registration) {
  $lmp = $today.AddDays(-252).ToString('yyyy-MM-dd')
  $registration = (Api POST '/maternity/anc-registrations' @{
    hospitalId = $demoHospitalId; patientId = $motherId; gravida = 2; para = 1; abortions = 0; livingChildren = 1
    lmpDate = $lmp; heightCm = 160; bookingWeightKg = 62.5; bloodGroup = 'O+'
    riskFactors = 'Previous caesarean section'; notes = 'Booking visit at 12 weeks'
  } $adminToken).data
  Write-Output 'Maternity ANC registration seeded'
}
$registrationId = $registration.id

$visits = @((Api GET "/maternity/anc-registrations/$registrationId/visits" $null $adminToken).data)
if ($visits.Count -eq 0) {
  Api POST "/maternity/anc-registrations/$registrationId/visits" @{
    visitDate = $today.AddDays(-168).ToString('yyyy-MM-dd'); weightKg = 62.5; bpSystolic = 118; bpDiastolic = 76
    urineAlbumin = 'nil'; urineSugar = 'nil'; hemoglobin = 11.4; fundalHeightCm = 20; fetalHeartRate = 142
    notes = 'Routine ANC visit'
  } $adminToken | Out-Null
  Api POST "/maternity/anc-registrations/$registrationId/visits" @{
    visitDate = $today.AddDays(-7).ToString('yyyy-MM-dd'); weightKg = 68.2; bpSystolic = 122; bpDiastolic = 80
    urineAlbumin = 'trace'; urineSugar = 'nil'; hemoglobin = 10.9; fundalHeightCm = 32; fetalHeartRate = 140
    riskFactors = 'Mild hypertension'; notes = 'Plan delivery at term'
  } $adminToken | Out-Null
  Write-Output 'Maternity ANC visits seeded'
}

# --- maternity: labour admission + partogram + delivery + newborn ----------
$labours = @((Api GET "/maternity/labour-admissions?patientId=$motherId" $null $adminToken).data)
$labour = $labours | Select-Object -First 1
if (-not $labour) {
  $labour = (Api POST '/maternity/labour-admissions' @{
    hospitalId = $demoHospitalId; registrationId = $registrationId; gestationWeeks = 36
    cervicalDilationCm = 4; effacementPercent = 70; station = '-2'; membraneStatus = 'intact'
    contractionsPer10Min = 3; fetalHeartRate = 140; bpSystolic = 120; bpDiastolic = 78
    notes = 'Admitted in active labour'
  } $adminToken).data
  Write-Output 'Labour admission seeded'
}
$labourId = $labour.id

$partogram = @((Api GET "/maternity/labour-admissions/$labourId/partogram" $null $adminToken).data)
if ($partogram.Count -eq 0) {
  $now = Get-Date
  Api POST "/maternity/labour-admissions/$labourId/partogram" @{
    recordedAt = $now.AddHours(-4).ToUniversalTime().ToString('o'); cervicalDilationCm = 4; descentStation = '-2'
    effacementPercent = 70; contractionsPer10Min = 3; contractionDurationSec = 30; fetalHeartRate = 140
    bpSystolic = 120; bpDiastolic = 78; pulse = 84; temperature = 36.8; urineOutputMl = 200; amnioticFluid = 'intact'
  } $adminToken | Out-Null
  Api POST "/maternity/labour-admissions/$labourId/partogram" @{
    recordedAt = $now.AddHours(-2).ToUniversalTime().ToString('o'); cervicalDilationCm = 6; descentStation = '-1'
    effacementPercent = 85; contractionsPer10Min = 4; contractionDurationSec = 40; fetalHeartRate = 138
    bpSystolic = 122; bpDiastolic = 80; pulse = 88; temperature = 36.9; urineOutputMl = 150; amnioticFluid = 'clear'
    oxytocinUnits = 2.5
  } $adminToken | Out-Null
  Write-Output 'Partogram entries seeded'
}

$delivery = Api GET "/maternity/labour-admissions/$labourId/delivery" $null $adminToken
if (-not $delivery -or -not $delivery.data) {
  $delivery = (Api POST "/maternity/labour-admissions/$labourId/delivery" @{
    deliveryMode = 'normal'; presentation = 'cephalic'; outcome = 'live_birth'; bloodLossMl = 250
    episiotomy = $true; perinealTear = 'none'; complications = 'None'; apgar1 = 8; apgar5 = 9
    notes = 'Spontaneous vaginal delivery'
  } $adminToken).data
  Write-Output 'Delivery record seeded'
} else {
  $delivery = $delivery.data
}
$deliveryId = $delivery.id

$newborns = @((Api GET "/maternity/deliveries/$deliveryId/newborn" $null $adminToken).data)
$newborn = $newborns | Select-Object -First 1
if (-not $newborn) {
  $newborn = (Api POST "/maternity/deliveries/$deliveryId/newborn" @{
    sex = 'female'; weightKg = 2.8; lengthCm = 48; headCircumferenceCm = 34
    apgar1 = 8; apgar5 = 9; apgar10 = 9; resuscitation = 'Routine suction and warmth'
    feedingType = 'breastfeeding'; status = 'stable'; nicuAdmitted = $true; notes = 'Low birth weight observation'
  } $adminToken).data
  Write-Output 'Newborn record seeded (with NICU admission)'
}
$newbornId = $newborn.id

# --- maternity: NICU chart --------------------------------------------------
$nicuRows = @((Api GET '/maternity/nicu-admissions' $null $adminToken).data)
$nicu = $nicuRows | Where-Object { $_.newbornRecordId -eq $newbornId } | Select-Object -First 1
if (-not $nicu) {
  $nicu = (Api POST '/maternity/nicu-admissions' @{
    newbornRecordId = $newbornId; indication = 'Low birth weight observation'; bedLabel = 'NICU-1'
  } $adminToken).data
  Write-Output 'NICU admission seeded'
}
$nicuId = $nicu.id

$nicuVitals = @((Api GET "/maternity/nicu-admissions/$nicuId/vitals" $null $adminToken).data)
if ($nicuVitals.Count -eq 0) {
  Api POST "/maternity/nicu-admissions/$nicuId/vitals" @{
    temperature = 36.6; heartRate = 142; respiratoryRate = 48; spo2 = 96; bpSystolic = 58; bpDiastolic = 34; weightKg = 2.8
  } $adminToken | Out-Null
}
$nicuFeeds = @((Api GET "/maternity/nicu-admissions/$nicuId/feeds" $null $adminToken).data)
if ($nicuFeeds.Count -eq 0) {
  Api POST "/maternity/nicu-admissions/$nicuId/feeds" @{
    feedType = 'breast_milk'; route = 'og'; volumeMl = 15; tolerance = 'Tolerated well'
  } $adminToken | Out-Null
}
$nicuVents = @((Api GET "/maternity/nicu-admissions/$nicuId/ventilation" $null $adminToken).data)
if ($nicuVents.Count -eq 0) {
  Api POST "/maternity/nicu-admissions/$nicuId/ventilation" @{
    mode = 'cpap'; fio2Percent = 30; peep = 5; rate = 40; status = 'active'
  } $adminToken | Out-Null
  Write-Output 'NICU chart seeded'
}

# --- maternity: postnatal care + discharge ---------------------------------
$postnatal = @((Api GET "/maternity/postnatal-care?patientId=$motherId" $null $adminToken).data)
if ($postnatal.Count -eq 0) {
  Api POST '/maternity/postnatal-care' @{
    deliveryRecordId = $deliveryId; careDate = $todayStr; bpSystolic = 120; bpDiastolic = 78; pulse = 82
    temperature = 36.9; uterusInvolution = 'contracted'; lochia = 'rubra'; perineum = 'intact'
    breastfeeding = 'established'; painScore = 2; notes = 'Day 1 postnatal review'
  } $adminToken | Out-Null
  Write-Output 'Postnatal care seeded'
}

$discharges = @((Api GET "/maternity/discharges?patientId=$motherId" $null $adminToken).data)
if ($discharges.Count -eq 0) {
  Api POST '/maternity/discharges' @{
    deliveryRecordId = $deliveryId; dischargeType = 'routine'; motherCondition = 'Stable, afebrile'
    babyCondition = 'Stable, feeding well'; followUpDate = $today.AddDays(42).ToString('yyyy-MM-dd')
    followUpPlan = 'Postnatal check at 6 weeks; newborn follow-up at 1 week'
    medications = 'Iron and folic acid; Calcium; Paracetamol PRN'; notes = 'Discharged with advice'
  } $adminToken | Out-Null
  Write-Output 'Maternity discharge seeded'
}

# --- paediatrics: OPD visit + growth ---------------------------------------
$paedVisits = @((Api GET "/paediatrics/opd-visits?patientId=$childOneId" $null $adminToken).data)
if ($paedVisits.Count -eq 0) {
  Api POST '/paediatrics/opd-visits' @{
    hospitalId = $demoHospitalId; patientId = $childOneId; weightKg = 11.5; heightCm = 86; headCircumferenceCm = 48
    chiefComplaint = 'Fever and cough for 2 days'; diagnosis = 'Acute upper respiratory tract infection'
    treatmentPlan = 'Paracetamol PRN, hydration, review if fever persists > 3 days'; notes = 'Playful, no danger signs'
  } $adminToken | Out-Null
  Write-Output 'Paediatric OPD visit seeded'
}

# --- paediatrics: immunisation schedule + administration -------------------
Api POST '/paediatrics/immunisation/schedule' @{
  hospitalId = $demoHospitalId; patientId = $childOneId; scheduleType = 'IAP'
} $adminToken | Out-Null
if ($childTwo) {
  Api POST '/paediatrics/immunisation/schedule' @{
    hospitalId = $demoHospitalId; patientId = $childTwo.id; scheduleType = 'UIP'
  } $adminToken | Out-Null
}
$paedImmunisation = @((Api GET "/paediatrics/immunisation?patientId=$childOneId" $null $adminToken).data)
$toAdminister = @($paedImmunisation | Where-Object { -not $_.administeredDate -and $_.dueDate -and $_.dueDate -le $todayStr } | Select-Object -First 2)
foreach ($dose in $toAdminister) {
  Api POST "/paediatrics/immunisation/$($dose.id)/administer" @{
    administeredDate = $todayStr; batchNumber = 'DEMO-B1'; site = 'left thigh'; route = 'IM'; notes = 'Demo administration'
  } $adminToken | Out-Null
}
if ($toAdminister.Count -gt 0) { Write-Output "Immunisation doses administered: $($toAdminister.Count)" }

# --- paediatrics: newborn follow-up ----------------------------------------
$followups = @((Api GET "/paediatrics/newborn-followups?patientId=$motherId" $null $adminToken).data)
if ($followups.Count -eq 0) {
  Api POST '/paediatrics/newborn-followups' @{
    newbornRecordId = $newbornId; followupDate = $todayStr; ageDays = 3; weightKg = 2.85
    feeding = 'Breastfeeding'; jaundice = 'Mild physiological'; temperature = 36.8
    immunisationNotes = 'BCG, OPV-0 and HepB-1 due'; nextFollowupDate = $today.AddDays(14).ToString('yyyy-MM-dd')
    notes = 'Advise exclusive breastfeeding and warmth'
  } $adminToken | Out-Null
  Write-Output 'Newborn follow-up seeded'
}

# --- paediatrics: admission with IPD bed linkage ---------------------------
$paedAdmissions = @((Api GET "/paediatrics/admissions?patientId=$childOneId" $null $adminToken).data)
if ($paedAdmissions.Count -eq 0) {
  $ipdAdmissionId = $null
  $wardId = $null
  $bedId = $null
  $activeAdmissions = @((Api GET '/admissions?status=admitted' $null $adminToken).data)
  $occupiedBeds = @($activeAdmissions | ForEach-Object { $_.bedId })
  $beds = @((Api GET "/hospital-config/hospitals/$demoHospitalId/beds" $null $adminToken).data)
  $freeBed = $beds | Where-Object { $_.id -notin $occupiedBeds } | Select-Object -First 1
  if ($freeBed) {
    $ipd = (Api POST '/admissions' @{
      patientId = $childOneId; bedId = $freeBed.id; admissionType = 'elective'
      admissionDiagnosis = 'Paediatric pneumonia'; source = 'opd'
    } $adminToken).data
    if ($ipd) {
      $ipdAdmissionId = $ipd.id
      $wardId = $freeBed.wardId
      $bedId = $freeBed.id
    }
  }
  Api POST '/paediatrics/admissions' @{
    hospitalId = $demoHospitalId; patientId = $childOneId; admissionId = $ipdAdmissionId
    wardId = $wardId; bedId = $bedId; reason = 'Fever and breathing difficulty'
    diagnosis = 'Community-acquired pneumonia'; notes = 'Paediatric ward bed linked'
  } $adminToken | Out-Null
  Write-Output "Paediatric admission seeded (IPD linked: $([bool]$ipdAdmissionId))"
}

Write-Output 'Maternity and paediatrics demo data seeded.'
