# Populates the Indian demo group (Pune main hospital + Kochi and Delhi branches) with realistic
# master data, 25 curated Indian patients and complete clinical journeys, through the public API.
#
#   pwsh scripts/seed-demo-data.ps1                 # app on :8080
#   pwsh scripts/seed-demo-data.ps1 -Base http://host:8080
#
# Safe to re-run: master data is matched by code, patients by MRN, and journeys by their timeline /
# list markers. Every invariant (MRN numbering, bed allocation, invoice totals, stock deduction) is
# the product's own because everything goes through the API.

param(
  [string]$Base = 'http://localhost:8080',
  [string]$Password = 'Demo@12345',
  [int]$PatientsPerHospital = 0,
  [switch]$SkipMaster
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

$script:AdminToken = Login 'admin@squamed.local' 'Admin@12345'
if (-not $script:AdminToken) { throw "Cannot log in as admin@squamed.local - is the app running on $Base?" }

if (-not $SkipMaster) {
  $masterScript = Join-Path $PSScriptRoot 'seed-demo-master.ps1'
  & $masterScript -Base $Base -Password $Password
}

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

# --- hospitals, departments, rooms and branch sessions ------------------------
$hospitalSpecs = @(
  @{ Key = 'DEMO'; Code = 'DEMO'; Slug = 'pune'; Name = 'Squamed Pune Multispecialty Hospital' },
  @{ Key = 'KOCHI'; Code = 'DEMO-KOCHI'; Slug = 'kochi'; Name = 'Squamed Kochi Multispecialty Centre' },
  @{ Key = 'DELHI'; Code = 'DEMO-DELHI'; Slug = 'delhi'; Name = 'Squamed Delhi Clinic' }
)
$allHospitals = @(GetList '/hospital-config/hospitals' $script:AdminToken)
$script:H = @{}
foreach ($hs in $hospitalSpecs) {
  $found = $allHospitals | Where-Object { $_.code -eq $hs.Code } | Select-Object -First 1
  if (-not $found) { throw "Hospital $($hs.Code) missing - run scripts/seed-demo-master.ps1 first" }
  $script:H[$hs.Key] = @{ Id = $found.id; Code = $found.code; Slug = $hs.Slug; Name = $found.name }
}

# Explicit branch context builder (role keys with dots are awkward as properties).
function Branch-Ctx($key) {
  $h = $script:H[$key]
  $tokens = @{}
  $doctorUserId = $null
  foreach ($rk in @('reception', 'doctor', 'nurse', 'billing', 'finance', 'pharmacist', 'lab', 'pathologist', 'radiologist', 'radiology.tech')) {
    $email = "$rk.$($h.Slug)@demo.squamed.local"
    $login = Api POST '/auth/login' @{ username = $email; password = $Password } $null
    $tokens[$rk] = if ($login -and $login.accessToken) { $login.accessToken } else { $null }
    if ($rk -eq 'doctor' -and $login -and $login.user) { $doctorUserId = $login.user.userId }
  }
  return @{
    Key = $key; HospitalId = $h.Id; Slug = $h.Slug; AdminToken = $script:AdminToken
    ReceptionToken = $tokens['reception']; DoctorToken = $tokens['doctor']; NurseToken = $tokens['nurse']
    BillingToken = $tokens['billing']; FinanceToken = $tokens['finance']; PharmacistToken = $tokens['pharmacist']
    LabToken = $tokens['lab']; PathologistToken = $tokens['pathologist']; RadiologistToken = $tokens['radiologist']
    RadiologyTechToken = $tokens['radiology.tech']; DoctorUserId = $doctorUserId
  }
}
$CtxMap = @{
  DEMO = @{
    Key = 'DEMO'; HospitalId = $script:H['DEMO'].Id; Slug = 'pune'; AdminToken = $script:AdminToken
    ReceptionToken = DemoToken 'reception'; DoctorToken = DemoToken 'doctor'; NurseToken = DemoToken 'nurse'
    BillingToken = DemoToken 'billing'; FinanceToken = DemoToken 'finance'; PharmacistToken = DemoToken 'pharmacy'
    LabToken = DemoToken 'lab'; PathologistToken = DemoToken 'pathologist'; RadiologistToken = DemoToken 'radiology'
    RadiologyTechToken = DemoToken 'radiology.tech'; SurgeonToken = DemoToken 'surgeon'; AnaesthetistToken = DemoToken 'anaesthetist'
    DoctorUserId = (DemoMe 'doctor').userId; SurgeonUserId = (DemoMe 'surgeon').userId; AnaesthetistUserId = (DemoMe 'anaesthetist').userId
  }
  KOCHI = Branch-Ctx 'KOCHI'
  DELHI = Branch-Ctx 'DELHI'
}

$script:Depts = @{}
foreach ($key in @('DEMO', 'KOCHI', 'DELHI')) {
  $map = @{}
  foreach ($d in @(GetList "/hospital-config/hospitals/$($script:H[$key].Id)/departments" $script:AdminToken)) {
    if ($d.code) { $map[$d.code] = $d }
  }
  $script:Depts[$key] = $map
}

# --- patient registration helpers --------------------------------------------
function Ensure-Patient($spec) {
  $hid = $script:H[$spec.Hospital].Id
  $found = @(GetList "/patients?query=$($spec.Mrn)&hospitalId=$hid&size=20" $script:AdminToken) | Where-Object { $_.mrn -eq $spec.Mrn } | Select-Object -First 1
  if (-not $found) {
    $title = if ($spec.Gender -eq 'female') { 'Mrs.' } else { 'Mr.' }
    if ($spec.Dob -gt '2010-01-01') { $title = if ($spec.Gender -eq 'female') { 'Miss' } else { 'Master' } }
    $body = @{
      hospitalId = $hid; mrn = $spec.Mrn; title = $title; firstName = $spec.First; lastName = $spec.Last
      gender = $spec.Gender; dateOfBirth = $spec.Dob; bloodGroup = $spec.Blood; phone = $spec.Phone
      email = "$($spec.First.ToLower()).$($spec.Last.ToLower())@example.in"
      addressLine1 = $spec.Address; city = $spec.City; country = 'India'; postalCode = $spec.Pin
      emergencyContactName = $spec.EmergencyName; emergencyContactPhone = $spec.EmergencyPhone; emergencyContactRelation = $spec.EmergencyRel
      languagePreference = $spec.Lang; maritalStatus = $spec.Marital; occupation = $spec.Occupation
    }
    if ($spec.Abha) { $body['identifiers'] = @(@{ idType = 'ABHA'; idValue = $spec.Abha; issuingAuthority = 'ABDM'; primaryFlag = $true }) }
    $res = Api POST '/patients' $body $script:AdminToken
    $p = if ($res -and $res.patient) { $res.patient } else { $res }
    if ($p) { $found = $p; Bump 'patientsCreated' }
  }
  if (-not $found) { return $null }
  $id = $found.id
  $allergies = @(GetList "/patients/$id/allergies" $script:AdminToken)
  $active = @($allergies | Where-Object { $_.isActive -ne $false -and $_.allergen })
  if ($active.Count -eq 0) {
    $all = if ($spec.Allergy) { $spec.Allergy } else { @{ Allergen = 'NKA'; Severity = 'none'; Reaction = 'No known allergies' } }
    $r = Api POST "/patients/$id/allergies" @{ allergen = $all.Allergen; severity = $all.Severity; reaction = $all.Reaction; notes = 'Documented during registration' } $script:AdminToken
    if ($r) { Bump 'allergiesCreated' }
  }
  $history = @(GetList "/patients/$id/history" $script:AdminToken)
  $conds = @($history | Where-Object { $_.conditionName } | ForEach-Object { $_.conditionName })
  if ($spec.Conditions) {
    foreach ($c in $spec.Conditions) {
      if ($conds -notcontains $c.Name) {
        $r = Api POST "/patients/$id/history" @{ conditionName = $c.Name; diagnosisCode = $c.Code; diagnosisSystem = 'ICD-10'; notes = 'Known comorbidity' } $script:AdminToken
        if ($r) { Bump 'historyCreated' }
      }
    }
  }
  return @{ Id = $id; Mrn = $found.mrn; Name = "$($spec.First) $($spec.Last)"; Spec = $spec; Key = $spec.Key; Hospital = $spec.Hospital }
}

# --- clinical journey helpers ------------------------------------------------
function Get-Timeline($patient, $ctx) {
  return @(GetList "/patients/$($patient.Id)/timeline" $ctx.ReceptionToken)
}

function Ensure-Opd($patient, $ctx, $deptCode, $complaint, $visitReason, $icd, $noteText, $vitals, $rxList, $complete) {
  $tl = Get-Timeline $patient $ctx
  $existing = $tl | Where-Object { $_.type -eq 'encounter.started' -and $_.detail -eq $complaint } | Select-Object -First 1
  if ($existing) { return @{ Id = $existing.refId; Existing = $true } }
  $visits = @(GetList "/reception/visits?patientId=$($patient.Id)&from=2000-01-01T00:00:00Z" $ctx.ReceptionToken)
  $visit = $visits | Where-Object { $_.reason -eq $visitReason } | Select-Object -First 1
  if (-not $visit) {
    $body = @{
      hospitalId = $ctx.HospitalId; patientId = $patient.Id; visitType = 'opd'; doctorId = $ctx.DoctorUserId
      priority = 'routine'; reason = $visitReason; addToQueue = $true; queueType = 'consult'; source = 'walk-in'
    }
    if ($script:Depts[$ctx.Key].ContainsKey($deptCode)) { $body['departmentId'] = $script:Depts[$ctx.Key][$deptCode].id }
    $res = Api POST '/reception/visits' $body $ctx.ReceptionToken
    if ($res -and $res.visit) { $visit = $res.visit; Bump 'visitsCreated' }
  }
  $encBody = @{ patientId = $patient.Id; hospitalId = $ctx.HospitalId; chiefComplaint = $complaint; reason = 'walk-in' }
  if ($visit) { $encBody['visitId'] = $visit.id }
  if ($script:Depts[$ctx.Key].ContainsKey($deptCode)) { $encBody['departmentId'] = $script:Depts[$ctx.Key][$deptCode].id }
  $enc = Api POST '/encounters' $encBody $ctx.DoctorToken
  if (-not $enc) { return $null }
  Bump 'encountersCreated'
  $encId = $enc.id
  if ($vitals) {
    $v = @{
      patientMrn = $patient.Mrn; bloodPressureSystolic = $vitals.Sys; bloodPressureDiastolic = $vitals.Dia
      heartRate = $vitals.Hr; respiratoryRate = $vitals.Rr; temperatureC = $vitals.Temp; spo2Percent = $vitals.Spo2
      heightCm = $vitals.Ht; weightKg = $vitals.Wt; painScore = $vitals.Pain; notes = 'OPD vitals'
    }
    Api POST "/encounters/$encId/vitals" $v $ctx.DoctorToken | Out-Null
  }
  $note = Api POST "/encounters/$encId/notes" @{
    noteType = 'progress'; title = 'OPD consultation note'; subjective = $noteText
    objective = 'Vitals stable; systemic examination unremarkable'; assessment = $noteText
    plan = 'Investigations and treatment as ordered'; patientMrn = $patient.Mrn
  } $ctx.DoctorToken
  if ($note) { Api POST "/encounters/notes/$($note.id)/sign" @{ method = 'PIN'; pin = '1234'; patientMrn = $patient.Mrn } $ctx.DoctorToken | Out-Null }
  if ($icd) {
    Api POST "/encounters/$encId/diagnoses" @{ code = $icd.Code; system = 'ICD-10'; name = $icd.Name; type = 'primary'; patientMrn = $patient.Mrn } $ctx.DoctorToken | Out-Null
  }
  if ($rxList) {
    foreach ($rx in $rxList) {
      Api POST "/encounters/$encId/prescriptions" @{
        drugName = $rx.Drug; dose = $rx.Dose; frequency = $rx.Freq; frequencyCode = $rx.Code; route = $rx.Route
        duration = $rx.Duration; quantity = $rx.Qty; instructions = $rx.Instructions; patientMrn = $patient.Mrn
      } $ctx.DoctorToken | Out-Null
    }
  }
  if ($complete) { Api PATCH "/encounters/$encId/complete" @{} $ctx.DoctorToken | Out-Null }
  return @{ Id = $encId; Existing = $false }
}

function Ensure-Dispense($patient, $ctx, $encId, $drugName, $qty) {
  if (-not $encId) { return }
  $existing = @(GetList "/pharmacy/dispensations?patientId=$($patient.Id)" $ctx.PharmacistToken)
  if ($existing | Where-Object { $_.drugName -eq $drugName }) { return }
  $detail = Api GET "/encounters/$encId" $null $ctx.DoctorToken
  $rx = if ($detail -and $detail.prescriptions) { @($detail.prescriptions) | Where-Object { $_.drugName -eq $drugName } | Select-Object -First 1 } else { $null }
  $stock = @(GetList '/pharmacy/stock' $ctx.PharmacistToken)
  $line = $stock | Where-Object { $_.drugName -eq $drugName } | Sort-Object quantityOnHand -Descending | Select-Object -First 1
  $price = if ($line) { $line.unitPrice } else { 10 }
  $body = @{ patientId = $patient.Id; encounterId = $encId; drugName = $drugName; quantity = $qty; unitPrice = $price }
  if ($rx) { $body['prescriptionId'] = $rx.id }
  $disp = Api POST '/pharmacy/dispensations' $body $ctx.PharmacistToken
  if ($disp) {
    Bump 'dispensationsCreated'
    Api POST "/pharmacy/dispensations/$($disp.id)/verify" @{} $ctx.PharmacistToken | Out-Null
  }
}

function Ensure-Lab($patient, $ctx, $encId, $tests, $priority, $complete) {
  $orders = @(GetList "/lab/orders?patientId=$($patient.Id)" $ctx.LabToken)
  if ($orders.Count -gt 0) { return @($orders)[0].id }
  $inputs = @($tests | ForEach-Object { @{ testCode = $_.Code; testName = $_.Name } })
  $body = @{ patientId = $patient.Id; hospitalId = $ctx.HospitalId; tests = $inputs; priority = $priority; clinicalNote = 'Diagnostic workup' }
  if ($encId) { $body['encounterId'] = $encId }
  $res = Api POST '/lab/orders' $body $ctx.DoctorToken
  $order = if ($res -and $res.order) { $res.order } else { $res }
  if (-not $order) { return $null }
  $orderId = $order.id
  Bump 'labOrdersCreated'
  if ($complete) {
    foreach ($step in @('collect', 'receive', 'start')) { Api POST "/lab/orders/$orderId/$step" @{} $ctx.LabToken | Out-Null }
    $detail = Api GET "/lab/orders/$orderId" $null $ctx.LabToken
    $requests = if ($detail -and $detail.tests) { @($detail.tests) } else { @() }
    $results = @()
    foreach ($t in $tests) {
      $req = $requests | Where-Object { $_.testCode -eq $t.Code } | Select-Object -First 1
      if ($req) {
        $results += @{ testRequestId = $req.id; resultValue = $t.Value; unit = $t.Unit; referenceRange = $t.Range; isAbnormal = [bool]$t.Abnormal }
      }
    }
    if ($results.Count -gt 0) { Api POST "/lab/orders/$orderId/results" @{ results = $results; enteredVia = 'MANUAL' } $ctx.LabToken | Out-Null }
    Api POST "/lab/orders/$orderId/verify" @{} $ctx.PathologistToken | Out-Null
    $crits = @(GetList '/lab/critical-results' $ctx.PathologistToken)
    foreach ($cr in $crits) {
      if ($cr.labOrderId -eq $orderId -and $cr.status -eq 'OPEN') {
        Api POST "/lab/critical-results/$($cr.id)/ack" @{ note = 'Seed acknowledgment' } $ctx.PathologistToken | Out-Null
      }
    }
    Api POST "/lab/orders/$orderId/release" @{} $ctx.PathologistToken | Out-Null
    Bump 'labOrdersCompleted'
  }
  return $orderId
}

function Ensure-Rad($patient, $ctx, $encId, $modality, $bodyPart, $priority, $findings, $impression, $complete) {
  $work = @(GetList '/radiology/worklist' $ctx.RadiologistToken)
  $existing = $work | Where-Object { $_.patientId -eq $patient.Id -and $_.modality -eq $modality } | Select-Object -First 1
  if ($existing) { return $existing.id }
  $body = @{ patientId = $patient.Id; hospitalId = $ctx.HospitalId; modality = $modality; bodyPart = $bodyPart; priority = $priority; clinicalNote = 'Imaging request' }
  if ($encId) { $body['encounterId'] = $encId }
  $order = Api POST '/radiology/orders' $body $ctx.DoctorToken
  if (-not $order) { return $null }
  Bump 'radiologyOrdersCreated'
  if ($complete) {
    $uid = "1.2.826.0.1.3680043.8.498.$((Get-Random -Minimum 100000 -Maximum 999999))$((Get-Date).ToString('HHmmss'))"
    Api POST "/radiology/orders/$($order.id)/study:complete" @{ studyInstanceUid = $uid; orthancStudyId = "ORTH-$("$($order.id)".Substring(0,8))"; seriesCount = 2 } $ctx.RadiologyTechToken | Out-Null
    $report = Api POST "/radiology/orders/$($order.id)/reports" @{ templateCode = 'GENERAL'; findings = $findings; impression = $impression; icdCodes = @(); snomedCodes = @() } $ctx.RadiologistToken
    if ($report) {
      Api POST "/radiology/reports/$($report.id)/sign" @{} $ctx.RadiologistToken | Out-Null
      Bump 'radiologyReportsSigned'
    }
  }
  return $order.id
}

function Get-FreeBed($ctx, $roomCode) {
  $hid = $ctx.HospitalId
  $rooms = @(GetList "/hospital-config/hospitals/$hid/rooms" $script:AdminToken)
  $beds = @(GetList "/hospital-config/hospitals/$hid/beds" $script:AdminToken)
  if ($roomCode) {
    $room = $rooms | Where-Object { $_.code -eq $roomCode } | Select-Object -First 1
    if ($room) {
      $bed = $beds | Where-Object { $_.roomId -eq $room.id -and $_.status -eq 'available' } | Select-Object -First 1
      if ($bed) { return $bed }
    }
  }
  return ($beds | Where-Object { $_.status -eq 'available' } | Select-Object -First 1)
}

function Ensure-Admission($patient, $ctx, $spec) {
  $existing = @(GetList "/admissions?patientId=$($patient.Id)" $script:AdminToken)
  if ($existing.Count -gt 0) {
    $row = @($existing)[0]
    return @{ Id = $row.id; Existing = $true; Status = $row.status }
  }
  $bed = Get-FreeBed $ctx $spec.RoomCode
  if (-not $bed) { return $null }
  $body = @{
    hospitalId = $ctx.HospitalId; patientId = $patient.Id; bedId = $bed.id; wardId = $bed.wardId; roomId = $bed.roomId
    admissionType = $spec.Type; admissionDiagnosis = $spec.Diagnosis; source = $spec.Source
  }
  if ($ctx.DoctorUserId) { $body['attendingDoctorId'] = $ctx.DoctorUserId }
  $adm = Api POST '/admissions' $body $ctx.ReceptionToken
  if (-not $adm) { return $null }
  Bump 'admissionsCreated'
  if ($spec.Diet) {
    $diet = Api POST "/admissions/$($adm.id)/diet-orders" @{ dietType = $spec.Diet; restrictions = $spec.DietRestrictions; notes = 'Diet order on admission' } $ctx.ReceptionToken
    if ($diet) { $script:DietOrders[$patient.Key] = $diet.id; Bump 'dietOrdersCreated' }
  }
  if ($spec.Attendant) { Api POST "/admissions/$($adm.id)/attendants" $spec.Attendant $ctx.ReceptionToken | Out-Null }
  if ($spec.PlanDischarge) { Api POST "/admissions/$($adm.id)/plan-discharge" @{ expectedDischargeAt = (Get-Date).AddDays(3).ToUniversalTime().ToString('o') } $ctx.ReceptionToken | Out-Null }
  return @{ Id = $adm.id; Existing = $false; Status = $adm.status }
}

function Ensure-Nursing($patient, $ctx, $admId, $vitals, $meds, $assessment) {
  if (-not $admId) { return }
  $existing = @(GetList "/nursing/vitals?patientId=$($patient.Id)" $ctx.NurseToken)
  if ($existing.Count -gt 0) { return }
  Api POST '/nursing/vitals' @{
    hospitalId = $ctx.HospitalId; patientId = $patient.Id; admissionId = $admId; systolic = $vitals.Sys; diastolic = $vitals.Dia
    heartRate = $vitals.Hr; respiratoryRate = $vitals.Rr; temperature = $vitals.Temp; oxygenSaturation = $vitals.Spo2; gcs = 15
    recordedAt = (Get-Date).ToUniversalTime().ToString('o')
  } $ctx.NurseToken | Out-Null
  Bump 'nursingVitalsCreated'
  $marIds = @()
  foreach ($m in $meds) {
    $mr = Api POST '/nursing/mar' @{
      hospitalId = $ctx.HospitalId; patientId = $patient.Id; admissionId = $admId; medicationName = $m.Name; dose = $m.Dose
      route = $m.Route; scheduledAt = (Get-Date).AddHours(1).ToUniversalTime().ToString('o')
    } $ctx.NurseToken
    if ($mr) { $marIds += $mr.id; Bump 'marCreated' }
  }
  if ($marIds.Count -gt 0) {
    $adm = Api POST "/nursing/mar/$($marIds[0])/administer" @{ patientBarcode = $patient.Mrn; drugBarcode = 'ANY' } $ctx.NurseToken
    if ($adm) { Bump 'marAdministered' }
  }
  if ($assessment) {
    Api POST '/nursing/assessments' @{ hospitalId = $ctx.HospitalId; patientId = $patient.Id; admissionId = $admId; assessmentType = 'nursing'; findings = $assessment.Findings; riskLevel = $assessment.Risk } $ctx.NurseToken | Out-Null
    Api POST '/nursing/careplans' @{ hospitalId = $ctx.HospitalId; patientId = $patient.Id; admissionId = $admId; title = $assessment.PlanTitle; problem = $assessment.Problem; goal = $assessment.Goal; interventions = $assessment.Interventions } $ctx.NurseToken | Out-Null
    Api POST '/nursing/risk-assessments' @{ hospitalId = $ctx.HospitalId; patientId = $patient.Id; admissionId = $admId; riskType = 'falls'; score = 3; level = 'low' } $ctx.NurseToken | Out-Null
    Api POST '/nursing/notes' @{ hospitalId = $ctx.HospitalId; patientId = $patient.Id; admissionId = $admId; noteType = 'shift'; content = $assessment.Note } $ctx.NurseToken | Out-Null
    Bump 'nursingAssessmentsCreated'
  }
}

function Ensure-Icu($patient, $ctx, $admId, $spec) {
  if (-not $admId) { return }
  $existing = @(GetList "/icu/vitals?patientId=$($patient.Id)" $ctx.NurseToken)
  if ($existing.Count -gt 0) { return }
  Api POST '/icu/vitals' @{
    hospitalId = $ctx.HospitalId; patientId = $patient.Id; admissionId = $admId; systolic = $spec.Sys; diastolic = $spec.Dia
    heartRate = $spec.Hr; respiratoryRate = $spec.Rr; temperature = $spec.Temp; oxygenSaturation = $spec.Spo2; map = $spec.Map; gcs = 14
  } $ctx.NurseToken | Out-Null
  Api POST '/icu/fluid-balance' @{ hospitalId = $ctx.HospitalId; patientId = $patient.Id; admissionId = $admId; inputMl = $spec.Input; outputMl = $spec.Output; inputType = 'IV fluids'; outputType = 'Urine' } $ctx.NurseToken | Out-Null
  if ($spec.Vent) {
    Api POST '/icu/ventilation' @{ hospitalId = $ctx.HospitalId; patientId = $patient.Id; admissionId = $admId; mode = $spec.Vent.Mode; fio2Percent = $spec.Vent.Fio2; peep = $spec.Vent.Peep; tidalVolumeMl = $spec.Vent.Tv; respiratoryRateSet = 14; oxygenSaturation = $spec.Spo2 } $ctx.NurseToken | Out-Null
  }
  Api POST '/icu/infusions' @{ hospitalId = $ctx.HospitalId; patientId = $patient.Id; admissionId = $admId; drugName = $spec.Infusion; dose = '0.1 mcg/kg/min'; rateMlPerHour = 6; route = 'IV' } $ctx.NurseToken | Out-Null
  $alert = Api POST '/icu/alerts' @{ hospitalId = $ctx.HospitalId; patientId = $patient.Id; admissionId = $admId; alertType = $spec.AlertType; severity = $spec.Severity; message = $spec.Alert } $ctx.NurseToken
  if ($alert) { Bump 'icuAlertsCreated' }
  Api POST '/icu/severity-scores' @{ patientId = $patient.Id; hospitalId = $ctx.HospitalId; admissionId = $admId; pao2 = $spec.Pao2; fio2 = 0.5; ventilated = [bool]$spec.Vent; platelets = 180; bilirubin = 0.8; map = $spec.Map; gcs = 14; creatinine = 1.1 } $ctx.NurseToken | Out-Null
  Bump 'icuChartsCreated'
}

function Ensure-Emergency($patient, $ctx, $spec) {
  $existing = @(GetList "/emergency/registrations?patientId=$($patient.Id)" $ctx.NurseToken)
  if ($existing.Count -gt 0) { $row = @($existing)[0]; return @{ Id = $row.id; Existing = $true } }
  $reg = Api POST '/emergency/registrations' @{ hospitalId = $ctx.HospitalId; patientId = $patient.Id; arrivalMode = $spec.ArrivalMode; presentingComplaint = $spec.Complaint } $ctx.NurseToken
  if (-not $reg) { return $null }
  Bump 'edRegistrationsCreated'
  if ($spec.Triage) {
    $tr = Api POST "/emergency/registrations/$($reg.id)/triage" @{ esiLevel = $spec.Esi; triageCategory = $spec.Category; painScale = $spec.Pain; vitalTriggers = $spec.VitalTriggers; acuityNotes = $spec.Notes } $ctx.NurseToken
    if ($tr) { Bump 'edTriagesCreated' }
  }
  if ($spec.Trauma) {
    $tw = Api POST "/emergency/registrations/$($reg.id)/trauma/activate" @{} $ctx.NurseToken
    if ($tw) {
      Api PUT "/emergency/registrations/$($reg.id)/trauma" @{ surveyPhase = 'completed'; airway = 'Patent'; breathing = 'Equal air entry'; circulation = 'Pulse present'; disability = 'GCS 15'; exposure = 'No other injury'; surveyNotes = 'Primary and secondary survey completed' } $ctx.NurseToken | Out-Null
      Bump 'edTraumaCreated'
    }
  }
  if ($spec.Ed) {
    $ed = Api POST '/ops/ed/encounters' @{ patientId = $patient.Id; triageLevel = $spec.Esi; chiefComplaint = $spec.Complaint; resusActivated = ($spec.Esi -le 2) } $ctx.NurseToken
    if ($ed) {
      Bump 'edEncountersCreated'
      if ($spec.Bay) {
        $bays = @(GetList '/ops/ed/bays' $ctx.NurseToken)
        $bay = $bays | Where-Object { $_.code -eq $spec.Bay } | Select-Object -First 1
        if ($bay) { Api POST "/ops/ed/encounters/$($ed.id)/bay" @{ bayId = $bay.id } $ctx.NurseToken | Out-Null }
      }
      if ($spec.Status) { Api PATCH "/ops/ed/encounters/$($ed.id)/status" @{ status = $spec.Status } $ctx.NurseToken | Out-Null }
    }
  }
  if ($spec.AdmissionId) {
    $upd = Api PATCH "/emergency/registrations/$($reg.id)/status" @{ status = 'admitted'; admittedAdmissionId = $spec.AdmissionId } $ctx.NurseToken
    if ($upd) { Bump 'edAdmissionsLinked' }
  }
  return @{ Id = $reg.id }
}

function Ensure-OpInvoice($patient, $ctx, $encId, $charges, $payAmount, $method, $payerClass, $invoiceType = 'OP') {
  $invoices = @(GetList "/billing/invoices?patientId=$($patient.Id)" $ctx.BillingToken)
  $existing = $invoices | Where-Object { $_.invoiceType -eq $invoiceType -and $_.status -ne 'cancelled' } | Select-Object -First 1
  if ($existing) { return $existing }
  foreach ($c in $charges) {
    $body = @{
      patientId = $patient.Id; hospitalId = $ctx.HospitalId; chargeCode = $c.Code; chargeName = $c.Name; category = $c.Category
      quantity = $c.Qty; unitPriceInr = $c.Price; reason = 'Demo service charge'
    }
    if ($encId) { $body['encounterId'] = $encId }
    $ch = Api POST '/billing/charges' $body $ctx.BillingToken
    if ($ch) { Bump 'chargesPosted' }
  }
  $invRes = Api POST '/billing/invoices' @{ patientId = $patient.Id; invoiceType = $invoiceType; payerClass = $payerClass } $ctx.BillingToken
  if (-not $invRes) { return $null }
  $inv = if ($invRes.invoice) { $invRes.invoice } else { $invRes }
  Bump 'invoicesCreated'
  if ($inv -and $payAmount -gt 0) {
    $due = [double]$inv.amountDueInr
    $amt = [Math]::Min([double]$payAmount, $due)
    if ($amt -gt 0) {
      $pay = Api POST "/billing/invoices/$($inv.id)/payments" @{ method = $method; amountInr = $amt; reference = "SEED-$($patient.Key)" } $ctx.BillingToken
      if ($pay) { Bump 'paymentsRecorded' }
    }
  }
  return $inv
}

function Ensure-InterimBill($patient, $ctx, $admId, $payAmount, $method) {
  if (-not $admId) { return $null }
  $invoices = @(GetList "/billing/invoices?patientId=$($patient.Id)" $ctx.BillingToken)
  $existing = $invoices | Where-Object { $_.invoiceType -eq 'IP' -and $_.status -ne 'cancelled' } | Select-Object -First 1
  if ($existing) { return $existing }
  $res = Api POST "/admissions/$admId/interim-bill" @{} $ctx.ReceptionToken
  if (-not $res) { return $null }
  $inv = if ($res.invoice) { $res.invoice } else { $res }
  Bump 'interimBillsCreated'
  if ($inv -and $payAmount -gt 0) {
    $due = [double]$inv.amountDueInr
    $amt = [Math]::Min([double]$payAmount, $due)
    if ($amt -gt 0) {
      $pay = Api POST "/billing/invoices/$($inv.id)/payments" @{ method = $method; amountInr = $amt; reference = "IP-SEED-$($patient.Key)" } $ctx.BillingToken
      if ($pay) { Bump 'paymentsRecorded' }
    }
  }
  return $inv
}

function Ensure-Policy($patient, $ctx, $payerCode, $policyNumber, $limit) {
  $payers = @(GetList '/insurance/payers' $ctx.BillingToken)
  $payer = $payers | Where-Object { $_.code -eq $payerCode } | Select-Object -First 1
  if (-not $payer) { return $null }
  $policies = @(GetList "/insurance/policies?patientId=$($patient.Id)" $ctx.BillingToken)
  $existing = $policies | Where-Object { $_.policyNumber -eq $policyNumber } | Select-Object -First 1
  if ($existing) { return $existing }
  $p = Api POST '/insurance/policies' @{
    patientId = $patient.Id; payerId = $payer.id; policyNumber = $policyNumber
    validFrom = (Get-Date).ToString('yyyy-MM-dd'); validTo = (Get-Date).AddYears(1).ToString('yyyy-MM-dd'); coverageLimit = $limit
  } $ctx.BillingToken
  if ($p) { Bump 'policiesCreated' }
  return $p
}

function Ensure-Preauth($patient, $ctx, $policy, $encId, $amount) {
  if (-not $policy) { return $null }
  $list = @(GetList '/insurance/preauth' $ctx.BillingToken)
  $existing = $list | Where-Object { $_.policyId -eq $policy.id } | Select-Object -First 1
  if ($existing) { return $existing }
  $body = @{ policyId = $policy.id; requestedAmount = $amount }
  if ($encId) { $body['encounterId'] = $encId }
  $pre = Api POST '/insurance/preauth' $body $ctx.BillingToken
  if (-not $pre) { return $null }
  Bump 'preauthsRequested'
  $dec = Api POST "/insurance/preauth/$($pre.id)/decide" @{ approve = $true; approvedAmount = $amount; reason = 'Pre-authorisation approved by payer' } $ctx.BillingToken
  if ($dec) { Bump 'preauthsApproved' }
  return $dec
}

function Ensure-Claim($patient, $ctx, $policy, $invoice, $finalStatus) {
  if (-not $policy -or -not $invoice) { return $null }
  $claims = @(GetList '/claims' $ctx.BillingToken)
  $existing = $claims | Where-Object { $_.invoiceId -eq $invoice.id } | Select-Object -First 1
  if ($existing) { return $existing }
  $claim = Api POST '/claims/assemble' @{ policyId = $policy.id; invoiceId = $invoice.id } $ctx.BillingToken
  if (-not $claim) { return $null }
  Bump 'claimsAssembled'
  $sub = Api POST "/claims/$($claim.id)/submit" @{} $ctx.BillingToken
  if ($sub) { Bump 'claimsSubmitted' }
  if ($finalStatus) {
    $body = @{ status = $finalStatus; note = 'Claim reviewed by TPA desk' }
    if ($finalStatus -eq 'DENIED') { $body['denialCode'] = 'DOC-MISSING'; $body['denialReason'] = 'Discharge summary and investigation reports requested' }
    if ($finalStatus -eq 'APPROVED') { $body['settledAmount'] = [double]$claim.totalAmount }
    $upd = Api POST "/claims/$($claim.id)/status" $body $ctx.BillingToken
    if ($upd) { Bump 'claimsStatusUpdated' }
  }
  return $claim
}

function Ensure-Anaesthesia($patient, $ctx, $scheduleId, $spec, $complete) {
  $evals = @(GetList "/anaesthesia/evaluations?patientId=$($patient.Id)" $ctx.AnaesthetistToken)
  if ($evals.Count -eq 0) {
    $ev = Api POST '/anaesthesia/evaluations' @{
      hospitalId = $ctx.HospitalId; surgeryScheduleId = $scheduleId; patientId = $patient.Id; asaStatus = $spec.Asa
      airwayAssessment = 'Mallampati II, mouth opening adequate'; allergies = $spec.Allergies; medicalConditions = $spec.Conditions
      medications = $spec.Medications; fastingHours = 8; labNotes = 'Pre-op investigations within acceptable limits'; riskLevel = 'low'
    } $ctx.AnaesthetistToken
    if ($ev) {
      Api PATCH "/anaesthesia/evaluations/$($ev.id)/confirm" @{} $ctx.AnaesthetistToken | Out-Null
      Bump 'anaesthesiaEvaluationsCreated'
    }
  }
  $record = Api POST '/anaesthesia/records' @{
    hospitalId = $ctx.HospitalId; surgeryScheduleId = $scheduleId; patientId = $patient.Id
    anaesthetistId = $ctx.AnaesthetistUserId; airwayDevice = $spec.Airway; intubationGrade = 'I'
  } $ctx.AnaesthetistToken
  if (-not $record) { return }
  Bump 'anaesthesiaRecordsCreated'
  if ($complete) {
    foreach ($st in @('induced', 'maintenance')) { Api PATCH "/anaesthesia/records/$($record.id)/status" @{ status = $st } $ctx.AnaesthetistToken | Out-Null }
    Api POST "/anaesthesia/records/$($record.id)/monitoring" @{ systolic = 118; diastolic = 76; heartRate = 72; oxygenSaturation = 99; etco2 = 34; temperature = 36.4; hourlyUrineMl = 60; anaesthesiaDepth = 'adequate'; notes = 'Stable intra-op' } $ctx.AnaesthetistToken | Out-Null
    Api POST "/anaesthesia/records/$($record.id)/medications" @{ medicationName = 'Propofol'; dose = '120 mg'; route = 'IV'; notes = 'Induction' } $ctx.AnaesthetistToken | Out-Null
    Api POST "/anaesthesia/records/$($record.id)/medications" @{ medicationName = 'Fentanyl'; dose = '100 mcg'; route = 'IV'; notes = 'Analgesia' } $ctx.AnaesthetistToken | Out-Null
    foreach ($st in @('emergence', 'completed')) { Api PATCH "/anaesthesia/records/$($record.id)/status" @{ status = $st } $ctx.AnaesthetistToken | Out-Null }
    Api POST "/anaesthesia/records/$($record.id)/recovery" @{ aldreteScore = 9; dischargeCriteriaMet = $true; observations = 'Awake, haemodynamically stable' } $ctx.AnaesthetistToken | Out-Null
    Api POST "/anaesthesia/records/$($record.id)/pacu" @{ nurseAssignment = 'Sister Fatima Khan'; painScore = 2; nauseaScore = 0; bleedingNotes = 'Minimal'; oxygenSaturation = 98; heartRate = 76; systolic = 124; diastolic = 78; notes = 'PACU observation stable' } $ctx.AnaesthetistToken | Out-Null
    Bump 'anaesthesiaRecordsCompleted'
  }
}

function Ensure-Surgery($patient, $ctx, $admId, $spec) {
  $existing = @(GetList "/surgery/schedules?patientId=$($patient.Id)" $ctx.SurgeonToken)
  $row = $existing | Where-Object { $_.procedureName -eq $spec.Procedure } | Select-Object -First 1
  if ($row) { return @{ Id = $row.id; Existing = $true } }
  $consent = Api POST '/consents' @{ hospitalId = $ctx.HospitalId; patientId = $patient.Id; purpose = 'treatment'; scope = 'surgical_procedure'; signatureData = 'signed-in-clinic'; signedByName = $patient.Name } $script:AdminToken
  $startAt = (Get-Date).Date.AddDays($spec.DayOffset).AddHours($spec.Hour)
  $body = @{
    hospitalId = $ctx.HospitalId; patientId = $patient.Id; procedureName = $spec.Procedure; procedureCode = $spec.Code; specialty = $spec.Specialty
    surgeonId = $ctx.SurgeonUserId; scheduledStartAt = $startAt.ToUniversalTime().ToString('o'); scheduledEndAt = $startAt.AddHours(2).ToUniversalTime().ToString('o'); notes = $spec.Notes
  }
  if ($admId) { $body['admissionId'] = $admId }
  if ($consent) { $body['consentId'] = $consent.id }
  $sched = Api POST '/surgery/schedules' $body $ctx.SurgeonToken
  if (-not $sched) { return $null }
  Bump 'surgerySchedulesCreated'
  $sid = $sched.id
  if ($consent) { Api POST "/surgery/schedules/$sid/consent" @{ consentId = $consent.id } $ctx.SurgeonToken | Out-Null }
  $rooms = @(GetList "/surgery/ot-rooms?hospitalId=$($ctx.HospitalId)" $ctx.SurgeonToken)
  $ot = $rooms | Where-Object { $_.code -eq $spec.Ot } | Select-Object -First 1
  if (-not $ot) { $ot = $rooms | Select-Object -First 1 }
  if ($ot) { Api POST "/surgery/schedules/$sid/ot-allocation" @{ otRoomId = $ot.id; startTime = $startAt.ToUniversalTime().ToString('o'); endTime = $startAt.AddHours(2).ToUniversalTime().ToString('o') } $ctx.SurgeonToken | Out-Null }
  foreach ($m in @(
    @{ staffName = 'Dr Vikram Patil'; role = 'surgeon' }, @{ staffName = 'Dr Sanjay Gupta'; role = 'anaesthetist' },
    @{ staffName = 'Sister Lakshmi Pillai'; role = 'nurse' }, @{ staffName = 'Ravi Kulkarni'; role = 'technician' }
  )) { Api POST "/surgery/schedules/$sid/team" $m $ctx.SurgeonToken | Out-Null }
  $who = Api POST "/surgery/schedules/$sid/checklist/who" @{} $ctx.SurgeonToken
  if ($who) {
    foreach ($grp in @('signIn', 'timeOut', 'signOut')) {
      if ($who.$grp) {
        foreach ($item in @($who.$grp)) { Api PATCH "/surgery/schedules/$sid/checklist/$($item.id)/check" @{} $ctx.SurgeonToken | Out-Null }
      }
    }
    Bump 'whoChecklistsSeeded'
  }
  Api POST "/surgery/schedules/$sid/consumables" @{ name = $spec.Consumable; quantity = 1; unitPriceInr = $spec.ConsumablePrice } $ctx.SurgeonToken | Out-Null
  Ensure-Anaesthesia $patient $ctx $sid $spec.Anaesthesia $spec.Complete
  if ($spec.Complete) {
    Api PATCH "/surgery/schedules/$sid/status" @{ status = 'started' } $ctx.SurgeonToken | Out-Null
    Api POST "/surgery/schedules/$sid/intra-op" @{ eventName = 'Procedure completed'; notes = 'Uncomplicated intra-operative course' } $ctx.SurgeonToken | Out-Null
    Api POST "/surgery/schedules/$sid/post-op" @{ patientCondition = 'Stable'; destination = 'ward'; painScore = 3; drainOutputMl = 20; complications = 'None' } $ctx.SurgeonToken | Out-Null
    $done = Api PATCH "/surgery/schedules/$sid/status" @{ status = 'completed' } $ctx.SurgeonToken
    if ($done) { Bump 'surgerySchedulesCompleted' }
  }
  return @{ Id = $sid; Existing = $false }
}

# --- curated Indian patients (15 Pune + 5 Kochi + 5 Delhi = 25) ---------------
$patientSpecs = @(
  @{ Key = 'P01'; Hospital = 'DEMO'; Mrn = 'SPUN-1001'; First = 'Rohan'; Last = 'Kulkarni'; Gender = 'male'; Dob = '1978-03-14'; Blood = 'O+'; Phone = '9822011001'; Address = 'Flat 402, Sahyadri Residency, Kothrud'; City = 'Pune'; Pin = '411038'; Abha = '91000000000001'; Lang = 'Marathi'; Marital = 'married'; Occupation = 'Software Architect'; EmergencyName = 'Meera Kulkarni'; EmergencyPhone = '9822011101'; EmergencyRel = 'Spouse'; Allergy = @{ Allergen = 'Penicillin'; Severity = 'mild'; Reaction = 'Skin rash' }; Conditions = @(@{ Name = 'Essential hypertension'; Code = 'I10' }) },
  @{ Key = 'P02'; Hospital = 'DEMO'; Mrn = 'SPUN-1002'; First = 'Sunita'; Last = 'Deshmukh'; Gender = 'female'; Dob = '1965-07-22'; Blood = 'A+'; Phone = '9822011002'; Address = '12 Shree Apartments, Deccan Gymkhana'; City = 'Pune'; Pin = '411004'; Abha = '91000000000002'; Lang = 'Marathi'; Marital = 'married'; Occupation = 'School Teacher'; EmergencyName = 'Ajay Deshmukh'; EmergencyPhone = '9822011102'; EmergencyRel = 'Spouse'; Allergy = $null; Conditions = @(@{ Name = 'Type 2 diabetes mellitus'; Code = 'E11.9' }, @{ Name = 'Essential hypertension'; Code = 'I10' }) },
  @{ Key = 'P03'; Hospital = 'DEMO'; Mrn = 'SPUN-1003'; First = 'Imran'; Last = 'Shaikh'; Gender = 'male'; Dob = '1990-11-02'; Blood = 'B+'; Phone = '9822011003'; Address = 'B-7, Pearl Plaza, Hadapsar'; City = 'Pune'; Pin = '411028'; Abha = '91000000000003'; Lang = 'Hindi'; Marital = 'married'; Occupation = 'Shop Owner'; EmergencyName = 'Rukhsana Shaikh'; EmergencyPhone = '9822011103'; EmergencyRel = 'Spouse'; Allergy = $null; Conditions = @() },
  @{ Key = 'P04'; Hospital = 'DEMO'; Mrn = 'SPUN-1004'; First = 'Kavya'; Last = 'Nair'; Gender = 'female'; Dob = '1994-05-19'; Blood = 'O+'; Phone = '9822011004'; Address = '303, Green Meadows, Baner'; City = 'Pune'; Pin = '411045'; Abha = '91000000000004'; Lang = 'Malayalam'; Marital = 'married'; Occupation = 'Bank Manager'; EmergencyName = 'Arun Nair'; EmergencyPhone = '9822011104'; EmergencyRel = 'Spouse'; Allergy = $null; Conditions = @(@{ Name = 'Pregnancy 36 weeks'; Code = 'Z33.1' }) },
  @{ Key = 'P05'; Hospital = 'DEMO'; Mrn = 'SPUN-1005'; First = 'Aarav'; Last = 'Sharma'; Gender = 'male'; Dob = '2019-09-10'; Blood = 'B+'; Phone = '9822011005'; Address = 'A-12, Sunshine Society, Aundh'; City = 'Pune'; Pin = '411007'; Abha = '91000000000005'; Lang = 'Hindi'; Marital = 'single'; Occupation = 'Student'; EmergencyName = 'Neha Sharma'; EmergencyPhone = '9822011105'; EmergencyRel = 'Mother'; Allergy = $null; Conditions = @() },
  @{ Key = 'P06'; Hospital = 'DEMO'; Mrn = 'SPUN-1006'; First = 'Meera'; Last = 'Joshi'; Gender = 'female'; Dob = '1982-01-30'; Blood = 'O-'; Phone = '9822011006'; Address = '7, Anand Park, Kalyani Nagar'; City = 'Pune'; Pin = '411006'; Abha = '91000000000006'; Lang = 'Marathi'; Marital = 'married'; Occupation = 'Chartered Accountant'; EmergencyName = 'Sachin Joshi'; EmergencyPhone = '9822011106'; EmergencyRel = 'Spouse'; Allergy = $null; Conditions = @(@{ Name = 'Chronic kidney disease stage 5'; Code = 'N18.5' }) },
  @{ Key = 'P07'; Hospital = 'DEMO'; Mrn = 'SPUN-1007'; First = 'Vikram'; Last = 'Singh'; Gender = 'male'; Dob = '1958-12-05'; Blood = 'AB+'; Phone = '9822011007'; Address = 'Plot 21, Shivaji Nagar, Model Colony'; City = 'Pune'; Pin = '411016'; Abha = '91000000000007'; Lang = 'Hindi'; Marital = 'married'; Occupation = 'Retired Bank Officer'; EmergencyName = 'Harpreet Singh'; EmergencyPhone = '9822011107'; EmergencyRel = 'Spouse'; Allergy = $null; Conditions = @(@{ Name = 'Coronary artery disease'; Code = 'I25.9' }) },
  @{ Key = 'P08'; Hospital = 'DEMO'; Mrn = 'SPUN-1008'; First = 'Ananya'; Last = 'Iyer'; Gender = 'female'; Dob = '1975-04-16'; Blood = 'A-'; Phone = '9822011008'; Address = 'B-402, Blossom Heights, Wakad'; City = 'Pune'; Pin = '411057'; Abha = '91000000000008'; Lang = 'Tamil'; Marital = 'married'; Occupation = 'Professor'; EmergencyName = 'Karthik Iyer'; EmergencyPhone = '9822011108'; EmergencyRel = 'Spouse'; Allergy = $null; Conditions = @(@{ Name = 'Carcinoma breast'; Code = 'C50.9' }) },
  @{ Key = 'P09'; Hospital = 'DEMO'; Mrn = 'SPUN-1009'; First = 'Suresh'; Last = 'Patil'; Gender = 'male'; Dob = '1968-08-08'; Blood = 'O+'; Phone = '9822011009'; Address = '16, Krishna Colony, Pimpri'; City = 'Pune'; Pin = '411018'; Abha = '91000000000009'; Lang = 'Marathi'; Marital = 'married'; Occupation = 'Retired Teacher'; EmergencyName = 'Asha Patil'; EmergencyPhone = '9822011109'; EmergencyRel = 'Spouse'; Allergy = $null; Conditions = @(@{ Name = 'Benign prostatic hyperplasia'; Code = 'N40' }) },
  @{ Key = 'P10'; Hospital = 'DEMO'; Mrn = 'SPUN-1010'; First = 'Priya'; Last = 'Menon'; Gender = 'female'; Dob = '1998-02-14'; Blood = 'AB-'; Phone = '9822011010'; Address = '22, Lake View, Kondhwa'; City = 'Pune'; Pin = '411048'; Abha = '91000000000010'; Lang = 'Malayalam'; Marital = 'single'; Occupation = 'Graphic Designer'; EmergencyName = 'Suresh Menon'; EmergencyPhone = '9822011110'; EmergencyRel = 'Father'; Allergy = $null; Conditions = @() },
  @{ Key = 'P11'; Hospital = 'DEMO'; Mrn = 'SPUN-1011'; First = 'Rajesh'; Last = 'Gupta'; Gender = 'male'; Dob = '1955-06-21'; Blood = 'B+'; Phone = '9822011011'; Address = '9, Ganesh Nagar, Dhanori'; City = 'Pune'; Pin = '411015'; Abha = '91000000000011'; Lang = 'Hindi'; Marital = 'married'; Occupation = 'Retired Engineer'; EmergencyName = 'Rekha Gupta'; EmergencyPhone = '9822011111'; EmergencyRel = 'Spouse'; Allergy = $null; Conditions = @(@{ Name = 'Chronic obstructive pulmonary disease'; Code = 'J44.9' }) },
  @{ Key = 'P12'; Hospital = 'DEMO'; Mrn = 'SPUN-1012'; First = 'Lakshmi'; Last = 'Pillai'; Gender = 'female'; Dob = '1960-10-11'; Blood = 'O+'; Phone = '9822011012'; Address = '5, Shanti Niketan, Kharadi'; City = 'Pune'; Pin = '411014'; Abha = '91000000000012'; Lang = 'Malayalam'; Marital = 'widowed'; Occupation = 'Homemaker'; EmergencyName = 'Deepa Pillai'; EmergencyPhone = '9822011112'; EmergencyRel = 'Daughter'; Allergy = $null; Conditions = @(@{ Name = 'Hypothyroidism'; Code = 'E03.9' }) },
  @{ Key = 'P13'; Hospital = 'DEMO'; Mrn = 'SPUN-1013'; First = 'Karan'; Last = 'Mehta'; Gender = 'male'; Dob = '1988-07-03'; Blood = 'A+'; Phone = '9822011013'; Address = 'D-11, Rosewood, Magarpatta'; City = 'Pune'; Pin = '411013'; Abha = '91000000000013'; Lang = 'Gujarati'; Marital = 'married'; Occupation = 'Product Manager'; EmergencyName = 'Riya Mehta'; EmergencyPhone = '9822011113'; EmergencyRel = 'Spouse'; Allergy = $null; Conditions = @(@{ Name = 'Bronchial asthma'; Code = 'J45.909' }) },
  @{ Key = 'P14'; Hospital = 'DEMO'; Mrn = 'SPUN-1014'; First = 'Sneha'; Last = 'Rao'; Gender = 'female'; Dob = '1993-12-25'; Blood = 'B-'; Phone = '9822011014'; Address = '8, Silver Oak, Viman Nagar'; City = 'Pune'; Pin = '411014'; Abha = '91000000000014'; Lang = 'Kannada'; Marital = 'single'; Occupation = 'HR Executive'; EmergencyName = 'Mohan Rao'; EmergencyPhone = '9822011114'; EmergencyRel = 'Father'; Allergy = $null; Conditions = @(@{ Name = 'Migraine'; Code = 'G43.909' }) },
  @{ Key = 'P15'; Hospital = 'DEMO'; Mrn = 'SPUN-1015'; First = 'Aditya'; Last = 'Verma'; Gender = 'male'; Dob = '2001-09-17'; Blood = 'O+'; Phone = '9822011015'; Address = '101, Kartik Residency, Kothrud'; City = 'Pune'; Pin = '411029'; Abha = '91000000000015'; Lang = 'Hindi'; Marital = 'single'; Occupation = 'Engineering Student'; EmergencyName = 'Sunil Verma'; EmergencyPhone = '9822011115'; EmergencyRel = 'Father'; Allergy = $null; Conditions = @() },
  @{ Key = 'K01'; Hospital = 'KOCHI'; Mrn = 'SKOC-2001'; First = 'Anitha'; Last = 'Menon'; Gender = 'female'; Dob = '1972-03-09'; Blood = 'A+'; Phone = '9847012001'; Address = 'Villa 4, Marine Drive Apartments, Marine Drive'; City = 'Kochi'; Pin = '682031'; Abha = '91000000000016'; Lang = 'Malayalam'; Marital = 'married'; Occupation = 'Bank Officer'; EmergencyName = 'Rajan Menon'; EmergencyPhone = '9847012101'; EmergencyRel = 'Spouse'; Allergy = $null; Conditions = @(@{ Name = 'Type 2 diabetes mellitus'; Code = 'E11.9' }) },
  @{ Key = 'K02'; Hospital = 'KOCHI'; Mrn = 'SKOC-2002'; First = 'Joseph'; Last = 'Thomas'; Gender = 'male'; Dob = '1960-01-15'; Blood = 'B+'; Phone = '9847012002'; Address = '18, Panampilly Nagar'; City = 'Kochi'; Pin = '682036'; Abha = '91000000000017'; Lang = 'Malayalam'; Marital = 'married'; Occupation = 'Retired Port Officer'; EmergencyName = 'Mary Thomas'; EmergencyPhone = '9847012102'; EmergencyRel = 'Spouse'; Allergy = $null; Conditions = @(@{ Name = 'Coronary artery disease'; Code = 'I25.9' }) },
  @{ Key = 'K03'; Hospital = 'KOCHI'; Mrn = 'SKOC-2003'; First = 'Reshma'; Last = 'Pillai'; Gender = 'female'; Dob = '1996-06-30'; Blood = 'O+'; Phone = '9847012003'; Address = '23, Vyttila Housing Colony'; City = 'Kochi'; Pin = '682019'; Abha = '91000000000018'; Lang = 'Malayalam'; Marital = 'married'; Occupation = 'Nurse'; EmergencyName = 'Anil Pillai'; EmergencyPhone = '9847012103'; EmergencyRel = 'Spouse'; Allergy = $null; Conditions = @(@{ Name = 'Pregnancy 39 weeks'; Code = 'Z33.1' }) },
  @{ Key = 'K04'; Hospital = 'KOCHI'; Mrn = 'SKOC-2004'; First = 'Devan'; Last = 'Nair'; Gender = 'male'; Dob = '2018-04-12'; Blood = 'A+'; Phone = '9847012004'; Address = '6, Kadavanthra Road'; City = 'Kochi'; Pin = '682020'; Abha = '91000000000019'; Lang = 'Malayalam'; Marital = 'single'; Occupation = 'Student'; EmergencyName = 'Lekha Nair'; EmergencyPhone = '9847012104'; EmergencyRel = 'Mother'; Allergy = $null; Conditions = @() },
  @{ Key = 'K05'; Hospital = 'KOCHI'; Mrn = 'SKOC-2005'; First = 'Sreekumar'; Last = 'Das'; Gender = 'male'; Dob = '1950-11-20'; Blood = 'AB+'; Phone = '9847012005'; Address = '31, Gandhi Nagar, Kalamassery'; City = 'Kochi'; Pin = '683104'; Abha = '91000000000020'; Lang = 'Malayalam'; Marital = 'married'; Occupation = 'Retired Civil Servant'; EmergencyName = 'Geetha Das'; EmergencyPhone = '9847012105'; EmergencyRel = 'Spouse'; Allergy = $null; Conditions = @(@{ Name = 'Chronic kidney disease stage 5'; Code = 'N18.5' }) },
  @{ Key = 'D01'; Hospital = 'DELHI'; Mrn = 'SDEL-3001'; First = 'Harpreet'; Last = 'Kaur'; Gender = 'female'; Dob = '1980-02-18'; Blood = 'B+'; Phone = '9811013001'; Address = 'House 42, Lajpat Nagar II'; City = 'New Delhi'; Pin = '110024'; Abha = '91000000000021'; Lang = 'Punjabi'; Marital = 'married'; Occupation = 'School Principal'; EmergencyName = 'Gurpreet Singh'; EmergencyPhone = '9811013101'; EmergencyRel = 'Spouse'; Allergy = $null; Conditions = @(@{ Name = 'Type 2 diabetes mellitus'; Code = 'E11.9' }) },
  @{ Key = 'D02'; Hospital = 'DELHI'; Mrn = 'SDEL-3002'; First = 'Rakesh'; Last = 'Sharma'; Gender = 'male'; Dob = '1965-05-05'; Blood = 'O+'; Phone = '9811013002'; Address = 'B-18, Greater Kailash I'; City = 'New Delhi'; Pin = '110048'; Abha = '91000000000022'; Lang = 'Hindi'; Marital = 'married'; Occupation = 'Businessman'; EmergencyName = 'Sunita Sharma'; EmergencyPhone = '9811013102'; EmergencyRel = 'Spouse'; Allergy = $null; Conditions = @(@{ Name = 'Essential hypertension'; Code = 'I10' }) },
  @{ Key = 'D03'; Hospital = 'DELHI'; Mrn = 'SDEL-3003'; First = 'Nisha'; Last = 'Arora'; Gender = 'female'; Dob = '1990-08-22'; Blood = 'A+'; Phone = '9811013003'; Address = 'C-9, Rajouri Garden'; City = 'New Delhi'; Pin = '110027'; Abha = '91000000000023'; Lang = 'Hindi'; Marital = 'married'; Occupation = 'Architect'; EmergencyName = 'Vikram Arora'; EmergencyPhone = '9811013103'; EmergencyRel = 'Spouse'; Allergy = $null; Conditions = @(@{ Name = 'Pregnancy 38 weeks'; Code = 'Z33.1' }) },
  @{ Key = 'D04'; Hospital = 'DELHI'; Mrn = 'SDEL-3004'; First = 'Kabir'; Last = 'Chawla'; Gender = 'male'; Dob = '2015-10-10'; Blood = 'B+'; Phone = '9811013004'; Address = '14, Model Town Phase 2'; City = 'New Delhi'; Pin = '110009'; Abha = '91000000000024'; Lang = 'Hindi'; Marital = 'single'; Occupation = 'Student'; EmergencyName = 'Ritu Chawla'; EmergencyPhone = '9811013104'; EmergencyRel = 'Mother'; Allergy = $null; Conditions = @() },
  @{ Key = 'D05'; Hospital = 'DELHI'; Mrn = 'SDEL-3005'; First = 'Mohan'; Last = 'Yadav'; Gender = 'male'; Dob = '1957-07-07'; Blood = 'AB+'; Phone = '9811013005'; Address = '45, Dwarka Sector 12'; City = 'New Delhi'; Pin = '110078'; Abha = '91000000000025'; Lang = 'Hindi'; Marital = 'married'; Occupation = 'Retired Government Servant'; EmergencyName = 'Shanti Yadav'; EmergencyPhone = '9811013105'; EmergencyRel = 'Spouse'; Allergy = $null; Conditions = @(@{ Name = 'Chronic obstructive pulmonary disease'; Code = 'J44.9' }) }
)

$script:DietOrders = @{}
$PatientMap = @{}
foreach ($spec in $patientSpecs) {
  $p = Ensure-Patient $spec
  if ($p) { $PatientMap[$spec.Key] = $p } else { $script:Failures.Add("Patient $($spec.Mrn) not created") }
}

# --- portal account linked to the first Pune patient -------------------------
$patientToken = DemoToken 'patient'
if ($patientToken -and $PatientMap.ContainsKey('P01')) {
  $linked = $false
  try {
    $probe = Invoke-WebRequest -Method GET -Uri "$ApiBase/portal/me" -Headers @{ Authorization = "Bearer $patientToken" } -TimeoutSec 30
    $linked = $probe.StatusCode -eq 200
  } catch {
    $linked = $false
  }
  if (-not $linked) {
    $patientUserId = (DemoMe 'patient').userId
    $link = Api POST '/portal/accounts' @{ patientId = $PatientMap['P01'].Id; userId = $patientUserId; abhaNumber = $PatientMap['P01'].Spec.Abha; abhaAddress = 'rohan.kulkarni@abdm' } $script:AdminToken
    if ($link) { Bump 'portalAccountsLinked' }
  }
}

# --- QMS incidents/meetings and statutory registers (need patients) -----------
$qmsSeedToken = DemoToken 'qms'
if ($qmsSeedToken) {
  $incidents = @(GetList '/qms/incidents' $qmsSeedToken)
  if ($incidents.Count -eq 0) {
    Api POST '/qms/incidents' @{
      title = 'Fall in medical ward'; description = 'Patient slipped near bathroom; no injury sustained'
      incidentType = 'fall'; severity = 'MEDIUM'; location = 'Medical Ward A'; patientId = $PatientMap['P09'].Id
    } $qmsSeedToken | Out-Null
    Bump 'qmsIncidentsCreated'
  }
  $meetings = @(GetList '/qms/meetings' $qmsSeedToken)
  if ($meetings.Count -eq 0) {
    Api POST '/qms/meetings' @{
      title = 'Monthly Quality & Safety Committee'; committee = 'Quality & Safety'
      scheduledOn = (Get-Date).AddDays(-5).ToString('yyyy-MM-dd'); agenda = 'NABH indicators, incidents and CAPA review'
    } $qmsSeedToken | Out-Null
    Bump 'qmsMeetingsCreated'
  }
  $mlcs = @(GetList '/statutory/mlc' $qmsSeedToken)
  if ($mlcs.Count -eq 0 -and $PatientMap.ContainsKey('P03')) {
    Api POST '/statutory/mlc' @{
      patientId = $PatientMap['P03'].Id; caseNumber = 'MLC-2026-01'; policeStation = 'Baner Police Station'
      firNumber = 'FIR-2026-014'; broughtBy = 'Police constable'; injuryType = 'Road traffic accident - blunt trauma'
      informedPoliceAt = (Get-Date).AddDays(-1).ToUniversalTime().ToString('o'); notes = 'Patient brought by ambulance after RTA'
    } $qmsSeedToken | Out-Null
    Bump 'statutoryMlcCreated'
  }
  $births = @(GetList '/statutory/births' $qmsSeedToken)
  if ($births.Count -eq 0 -and $PatientMap.ContainsKey('P04')) {
    Api POST '/statutory/births' @{
      motherPatientId = $PatientMap['P04'].Id; registrationNumber = 'BR-2026-001'; babySex = 'FEMALE'
      birthAt = (Get-Date).AddDays(-2).ToUniversalTime().ToString('o'); weightGrams = 2800
      deliveryType = 'Normal vaginal delivery'; informant = 'Mother'
    } $qmsSeedToken | Out-Null
    Bump 'statutoryBirthsCreated'
  }
  $deaths = @(GetList '/statutory/deaths' $qmsSeedToken)
  if ($deaths.Count -eq 0 -and $PatientMap.ContainsKey('P07')) {
    Api POST '/statutory/deaths' @{
      patientId = $PatientMap['P07'].Id; registrationNumber = 'DR-2026-001'
      deathAt = (Get-Date).AddDays(-4).ToUniversalTime().ToString('o'); immediateCause = 'Acute respiratory failure'
      antecedentCause = 'COPD exacerbation'; manner = 'Natural'; informant = 'Spouse'
    } $qmsSeedToken | Out-Null
    Bump 'statutoryDeathsCreated'
  }
}

# --- Pune OPD journeys --------------------------------------------------------
if ($PatientMap.ContainsKey('P01')) {
  $p = $PatientMap['P01']; $c = $CtxMap['DEMO']
  $enc = Ensure-Opd $p $c 'CARD' 'Chest discomfort on exertion' 'Cardiology OPD consultation' @{ Code = 'I10'; Name = 'Essential hypertension' } 'Known hypertensive with exertional chest discomfort; ECG and lipid profile advised.' @{ Sys = 138; Dia = 86; Hr = 82; Rr = 18; Temp = 36.8; Spo2 = 97; Ht = 174; Wt = 78; Pain = 2 } @(
    @{ Drug = 'Amlodipine'; Dose = '5 mg'; Freq = 'once daily'; Code = '1-0-0'; Route = 'oral'; Duration = '30 days'; Qty = 30; Instructions = 'Take in the morning' },
    @{ Drug = 'Atorvastatin'; Dose = '10 mg'; Freq = 'once daily at night'; Code = '0-0-1'; Route = 'oral'; Duration = '30 days'; Qty = 30; Instructions = 'Take at bedtime' }
  ) $true
  if ($enc) {
    $null = Ensure-Lab $p $c $enc.Id @(
      @{ Code = 'LIPID'; Name = 'Lipid profile'; Value = '182'; Unit = 'mg/dL'; Range = 'Total chol <200'; Abnormal = $false },
      @{ Code = 'DEMO-CBC'; Name = 'Complete blood count'; Value = '8.2'; Unit = '10^9/L'; Range = '4.0-11.0'; Abnormal = $false }
    ) 'routine' $true
    $null = Ensure-Rad $p $c $enc.Id 'DX' 'CHEST' 'routine' 'Lung fields clear. Cardiac silhouette normal. No pleural effusion.' 'No active cardiopulmonary disease.' $true
    Ensure-Dispense $p $c $enc.Id 'Atorvastatin' 30
    $inv = Ensure-OpInvoice $p $c $enc.Id @(
      @{ Code = 'CONS-OPD'; Name = 'Cardiology Consultation'; Category = 'consultation'; Qty = 1; Price = 1200 },
      @{ Code = 'LAB-LIPID'; Name = 'Lipid Profile'; Category = 'laboratory'; Qty = 1; Price = 700 },
      @{ Code = 'RAD-XR-CHEST'; Name = 'X-ray Chest PA'; Category = 'radiology'; Qty = 1; Price = 500 }
    ) 2400 'upi' 'general'
  }
}

if ($PatientMap.ContainsKey('P02')) {
  $p = $PatientMap['P02']; $c = $CtxMap['DEMO']
  $enc = Ensure-Opd $p $c 'IM' 'Uncontrolled blood sugar' 'General Medicine OPD consultation' @{ Code = 'E11.9'; Name = 'Type 2 diabetes mellitus without complications' } 'Known type 2 diabetes with rising fasting sugars; HbA1c and renal function checked.' @{ Sys = 132; Dia = 80; Hr = 76; Rr = 16; Temp = 36.7; Spo2 = 98; Ht = 158; Wt = 68; Pain = 0 } @(
    @{ Drug = 'Metformin'; Dose = '500 mg'; Freq = 'twice daily'; Code = '1-0-1'; Route = 'oral'; Duration = '30 days'; Qty = 60; Instructions = 'After meals' },
    @{ Drug = 'Amlodipine'; Dose = '5 mg'; Freq = 'once daily'; Code = '1-0-0'; Route = 'oral'; Duration = '30 days'; Qty = 30; Instructions = 'Morning' }
  ) $true
  if ($enc) {
    $null = Ensure-Lab $p $c $enc.Id @(
      @{ Code = 'HBA1C'; Name = 'Glycated haemoglobin (HbA1c)'; Value = '8.4'; Unit = '%'; Range = '4.0-5.6'; Abnormal = $true },
      @{ Code = 'KFT'; Name = 'Kidney function test'; Value = '0.9'; Unit = 'mg/dL'; Range = 'Creat 0.6-1.2'; Abnormal = $false }
    ) 'routine' $true
    Ensure-Dispense $p $c $enc.Id 'Metformin' 60
    $null = Ensure-OpInvoice $p $c $enc.Id @(
      @{ Code = 'CONS-OPD'; Name = 'General Medicine Consultation'; Category = 'consultation'; Qty = 1; Price = 800 },
      @{ Code = 'LAB-HBA1C'; Name = 'HbA1c'; Category = 'laboratory'; Qty = 1; Price = 450 },
      @{ Code = 'LAB-KFT'; Name = 'Kidney Function Test'; Category = 'laboratory'; Qty = 1; Price = 650 }
    ) 1000 'cash' 'general'
  }
}

if ($PatientMap.ContainsKey('P03')) {
  $p = $PatientMap['P03']; $c = $CtxMap['DEMO']
  $enc = Ensure-Opd $p $c 'SURG' 'Recurrent right upper quadrant pain' 'General Surgery OPD consultation' @{ Code = 'K80.2'; Name = 'Calculus of gallbladder without cholecystitis' } 'Recurrent biliary colic; ultrasound confirms cholelithiasis. Planned laparoscopic cholecystectomy.' @{ Sys = 126; Dia = 78; Hr = 80; Rr = 16; Temp = 36.9; Spo2 = 99; Ht = 170; Wt = 82; Pain = 4 } @(
    @{ Drug = 'Pantoprazole'; Dose = '40 mg'; Freq = 'once daily before breakfast'; Code = '1-0-0'; Route = 'oral'; Duration = '14 days'; Qty = 14; Instructions = 'Empty stomach' }
  ) $true
  if ($enc) {
    $null = Ensure-Lab $p $c $enc.Id @(
      @{ Code = 'LFT'; Name = 'Liver function test'; Value = '32'; Unit = 'U/L'; Range = 'ALT 10-40'; Abnormal = $false },
      @{ Code = 'DEMO-CBC'; Name = 'Complete blood count'; Value = '7.6'; Unit = '10^9/L'; Range = '4.0-11.0'; Abnormal = $false }
    ) 'routine' $true
    $null = Ensure-Rad $p $c $enc.Id 'US' 'ABDOMEN' 'routine' 'Single 14 mm calculus in gallbladder, wall thickness normal, no pericholecystic fluid.' 'Cholelithiasis without cholecystitis.' $true
    Ensure-Dispense $p $c $enc.Id 'Pantoprazole' 14
    $inv = Ensure-OpInvoice $p $c $enc.Id @(
      @{ Code = 'CONS-OPD'; Name = 'General Surgery Consultation'; Category = 'consultation'; Qty = 1; Price = 1000 },
      @{ Code = 'RAD-USG-ABD'; Name = 'Ultrasound Abdomen'; Category = 'radiology'; Qty = 1; Price = 1400 },
      @{ Code = 'LAB-LFT'; Name = 'Liver Function Test'; Category = 'laboratory'; Qty = 1; Price = 650 }
    ) 3050 'card' 'tpa'
  }
  $adm = Ensure-Admission $p $c @{ RoomCode = 'R-SURG-SEMI-A'; Type = 'elective'; Diagnosis = 'Cholelithiasis - laparoscopic cholecystectomy planned'; Source = 'opd'; Diet = 'regular'; DietRestrictions = 'Low fat'; PlanDischarge = $true; Attendant = @{ name = 'Rukhsana Shaikh'; relationship = 'Spouse'; phone = '9822011103' } }
  if ($adm) {
    Ensure-Nursing $p $c $adm.Id @{ Sys = 124; Dia = 76; Hr = 78; Rr = 16; Temp = 36.8; Spo2 = 99 } @(@{ Name = 'Pantoprazole'; Dose = '40 mg'; Route = 'oral' }) @{ Findings = 'Chest clear, abdomen soft'; Risk = 'low'; PlanTitle = 'Post-operative recovery'; Problem = 'Cholelithiasis awaiting surgery'; Goal = 'Pain controlled and ambulation within 24 hours'; Interventions = 'Analgesia, early mobilisation, wound check'; Note = 'Pre-operative checklist explained to patient' }
    $null = Ensure-Surgery $p $c $adm.Id @{ Procedure = 'Laparoscopic cholecystectomy'; Code = 'PROC-LAP-CHOLE'; Specialty = 'General Surgery'; Ot = 'OT-1'; DayOffset = 1; Hour = 9; Notes = 'Elective laparoscopic cholecystectomy'; Consumable = 'Laparoscopic trocar set'; ConsumablePrice = 4500; Complete = $false; Anaesthesia = @{ Asa = 'II'; Airway = 'ett'; Allergies = 'Penicillin - mild'; Conditions = 'None'; Medications = 'Pantoprazole' } }
    $null = Ensure-InterimBill $p $c $adm.Id 5000 'upi'
  }
  $policy = Ensure-Policy $p $c 'STAR' 'STAR-PUN-1003' 500000
  $null = Ensure-Preauth $p $c $policy $(if ($enc) { $enc.Id } else { $null }) 60000
}

if ($PatientMap.ContainsKey('P04')) {
  $p = $PatientMap['P04']; $c = $CtxMap['DEMO']
  $enc = Ensure-Opd $p $c 'OBG' 'Antenatal check-up at 36 weeks' 'Obstetrics & Gynaecology OPD consultation' @{ Code = 'Z00.0'; Name = 'Encounter for general adult medical examination' } 'Uncomplicated pregnancy at 36 weeks; fetal movements good, haemoglobin checked.' @{ Sys = 118; Dia = 74; Hr = 84; Rr = 18; Temp = 36.7; Spo2 = 98; Ht = 160; Wt = 72; Pain = 0 } @(
    @{ Drug = 'Iron Folic Acid'; Dose = '1 tablet'; Freq = 'once daily'; Code = '1-0-0'; Route = 'oral'; Duration = '30 days'; Qty = 30; Instructions = 'After lunch' },
    @{ Drug = 'Calcium Carbonate'; Dose = '500 mg'; Freq = 'once daily at night'; Code = '0-0-1'; Route = 'oral'; Duration = '30 days'; Qty = 30; Instructions = 'At bedtime' }
  ) $true
  if ($enc) {
    $null = Ensure-Lab $p $c $enc.Id @(@{ Code = 'DEMO-CBC'; Name = 'Complete blood count'; Value = '10.8'; Unit = 'g/dL'; Range = '12-15'; Abnormal = $true }) 'routine' $true
    Ensure-Dispense $p $c $enc.Id 'Iron Folic Acid' 30
    $null = Ensure-OpInvoice $p $c $enc.Id @(
      @{ Code = 'CONS-OPD'; Name = 'Obstetrics Consultation'; Category = 'consultation'; Qty = 1; Price = 1000 },
      @{ Code = 'LAB-CBC'; Name = 'Complete Blood Count'; Category = 'laboratory'; Qty = 1; Price = 300 }
    ) 1300 'upi' 'cghs'
  }
  $adm = Ensure-Admission $p $c @{ RoomCode = 'R-MAT-PVT'; Type = 'elective'; Diagnosis = 'Term pregnancy - planned delivery'; Source = 'opd'; Diet = 'regular'; DietRestrictions = 'No restriction'; PlanDischarge = $true; Attendant = @{ name = 'Arun Nair'; relationship = 'Spouse'; phone = '9822011104' } }
  if ($adm) {
    Ensure-Nursing $p $c $adm.Id @{ Sys = 116; Dia = 72; Hr = 86; Rr = 18; Temp = 36.6; Spo2 = 99 } @(@{ Name = 'Iron Folic Acid'; Dose = '1 tablet'; Route = 'oral' }) @{ Findings = 'Fundal height corresponds to gestation, fetal heart sounds normal'; Risk = 'low'; PlanTitle = 'Antenatal monitoring'; Problem = 'Term pregnancy'; Goal = 'Safe delivery and stable vitals'; Interventions = 'Daily CTG, fetal movement count, hydration'; Note = 'Admitted for planned delivery' }
    $null = Ensure-InterimBill $p $c $adm.Id 5000 'upi'
  }
  $policy = Ensure-Policy $p $c 'CGHS' 'CGHS-PUN-1004' 300000
  $null = Ensure-Preauth $p $c $policy $(if ($enc) { $enc.Id } else { $null }) 30000
}

if ($PatientMap.ContainsKey('P05')) {
  $p = $PatientMap['P05']; $c = $CtxMap['DEMO']
  $enc = Ensure-Opd $p $c 'PAED' 'Fever with rash for 3 days' 'Paediatrics OPD consultation' @{ Code = 'R50.9'; Name = 'Fever, unspecified' } 'Seven-year-old with high-grade fever and maculopapular rash; dengue screening advised.' @{ Sys = 100; Dia = 64; Hr = 108; Rr = 22; Temp = 38.9; Spo2 = 98; Ht = 122; Wt = 24; Pain = 2 } @(
    @{ Drug = 'Paracetamol'; Dose = '250 mg'; Freq = 'three times a day'; Code = '1-1-1'; Route = 'oral'; Duration = '3 days'; Qty = 9; Instructions = 'After food, for fever' }
  ) $true
  if ($enc) {
    $null = Ensure-Lab $p $c $enc.Id @(
      @{ Code = 'DEMO-CBC'; Name = 'Complete blood count'; Value = '5.8'; Unit = '10^9/L'; Range = '4.0-11.0'; Abnormal = $false },
      @{ Code = 'DENGUE-NS1'; Name = 'Dengue NS1 antigen'; Value = '0.2'; Unit = 'index'; Range = '<0.9 negative'; Abnormal = $false }
    ) 'urgent' $true
    Ensure-Dispense $p $c $enc.Id 'Paracetamol' 9
    $null = Ensure-OpInvoice $p $c $enc.Id @(
      @{ Code = 'CONS-OPD'; Name = 'Paediatric Consultation'; Category = 'consultation'; Qty = 1; Price = 700 },
      @{ Code = 'LAB-CBC'; Name = 'Complete Blood Count'; Category = 'laboratory'; Qty = 1; Price = 300 }
    ) 1000 'cash' 'pmjay'
  }
  $adm = Ensure-Admission $p $c @{ RoomCode = 'R-PED'; Type = 'emergency'; Diagnosis = 'Suspected dengue fever with dehydration'; Source = 'opd'; Diet = 'soft'; DietRestrictions = 'Low spice, plenty of fluids'; PlanDischarge = $true; Attendant = @{ name = 'Neha Sharma'; relationship = 'Mother'; phone = '9822011105' } }
  if ($adm) {
    Ensure-Nursing $p $c $adm.Id @{ Sys = 102; Dia = 64; Hr = 100; Rr = 22; Temp = 38.2; Spo2 = 98 } @(@{ Name = 'Paracetamol'; Dose = '250 mg'; Route = 'oral' }) @{ Findings = 'Mild dehydration, rash over trunk'; Risk = 'medium'; PlanTitle = 'Dengue supportive care'; Problem = 'Febrile illness with dehydration'; Goal = 'Afebrile, adequate urine output'; Interventions = 'ORS, paracetamol, platelet monitoring'; Note = 'Oral fluids encouraged' }
    $null = Ensure-InterimBill $p $c $adm.Id 3000 'cash'
  }
  $policy = Ensure-Policy $p $c 'PMJAY' 'PMJAY-PUN-1005' 250000
  $null = Ensure-Preauth $p $c $policy $(if ($enc) { $enc.Id } else { $null }) 25000
}

if ($PatientMap.ContainsKey('P06')) {
  $p = $PatientMap['P06']; $c = $CtxMap['DEMO']
  $enc = Ensure-Opd $p $c 'NEPH' 'Breathlessness and reduced urine output' 'Nephrology OPD consultation' @{ Code = 'N18.5'; Name = 'Chronic kidney disease, stage 5' } 'Known CKD stage 5 with fluid overload; maintenance haemodialysis planned.' @{ Sys = 146; Dia = 88; Hr = 88; Rr = 22; Temp = 36.8; Spo2 = 96; Ht = 162; Wt = 64; Pain = 1 } @(
    @{ Drug = 'Furosemide'; Dose = '40 mg'; Freq = 'once daily'; Code = '1-0-0'; Route = 'oral'; Duration = '30 days'; Qty = 30; Instructions = 'Morning' },
    @{ Drug = 'Calcium Carbonate'; Dose = '500 mg'; Freq = 'three times a day'; Code = '1-1-1'; Route = 'oral'; Duration = '30 days'; Qty = 90; Instructions = 'With meals' }
  ) $true
  if ($enc) {
    $null = Ensure-Lab $p $c $enc.Id @(
      @{ Code = 'KFT'; Name = 'Kidney function test'; Value = '5.4'; Unit = 'mg/dL'; Range = 'Creat 0.6-1.2'; Abnormal = $true },
      @{ Code = 'ELECTROLYTES'; Name = 'Serum electrolytes'; Value = '4.8'; Unit = 'mmol/L'; Range = 'K 3.5-5.1'; Abnormal = $false }
    ) 'urgent' $true
    Ensure-Dispense $p $c $enc.Id 'Furosemide' 30
    $null = Ensure-OpInvoice $p $c $enc.Id @(
      @{ Code = 'CONS-OPD'; Name = 'Nephrology Consultation'; Category = 'consultation'; Qty = 1; Price = 1000 },
      @{ Code = 'LAB-KFT'; Name = 'Kidney Function Test'; Category = 'laboratory'; Qty = 1; Price = 650 }
    ) 1650 'upi' 'general'
  }
  $adm = Ensure-Admission $p $c @{ RoomCode = 'R-DIAL'; Type = 'day_care'; Diagnosis = 'CKD stage 5 - maintenance haemodialysis'; Source = 'opd'; Diet = 'renal'; DietRestrictions = 'Low potassium, fluid restriction 1 L/day'; Attendant = @{ name = 'Sachin Joshi'; relationship = 'Spouse'; phone = '9822011106' } }
  if ($adm) {
    Ensure-Nursing $p $c $adm.Id @{ Sys = 144; Dia = 86; Hr = 86; Rr = 20; Temp = 36.7; Spo2 = 97 } @(@{ Name = 'Furosemide'; Dose = '40 mg'; Route = 'oral' }) @{ Findings = 'Bilateral pedal oedema, basal crepitations'; Risk = 'medium'; PlanTitle = 'Dialysis day-care care plan'; Problem = 'Fluid overload secondary to CKD'; Goal = 'Dry weight achieved without hypotension'; Interventions = 'Pre/post dialysis vitals, strict fluid charting'; Note = 'Dialysis session tolerated well' }
    $null = Ensure-InterimBill $p $c $adm.Id 2000 'upi'
  }
}

if ($PatientMap.ContainsKey('P07')) {
  $p = $PatientMap['P07']; $c = $CtxMap['DEMO']; $inv = $null
  $adm = Ensure-Admission $p $c @{ RoomCode = 'R-ICU'; Type = 'emergency'; Diagnosis = 'Acute coronary syndrome - unstable angina'; Source = 'er'; Diet = 'cardiac'; DietRestrictions = 'Low salt, low fat'; PlanDischarge = $true; Attendant = @{ name = 'Harpreet Singh'; relationship = 'Spouse'; phone = '9822011107' } }
  $admId = if ($adm) { $adm.Id } else { $null }
  $null = Ensure-Emergency $p $c @{ ArrivalMode = 'ambulance'; Complaint = 'Chest pain radiating to left arm'; Triage = $true; Esi = 2; Category = 'emergency'; Pain = 8; VitalTriggers = $true; Notes = 'Diaphoretic, ECG changes in anterior leads'; Ed = $true; Bay = 'BAY-1'; Status = 'IN_TREATMENT'; AdmissionId = $admId }
  $enc = Ensure-Opd $p $c 'CARD' 'Chest pain radiating to left arm' 'Emergency cardiology review' @{ Code = 'I21.9'; Name = 'Acute myocardial infarction, unspecified' } 'Acute coronary syndrome; admitted to ICU for monitoring and dual antiplatelet therapy.' @{ Sys = 148; Dia = 92; Hr = 104; Rr = 24; Temp = 37.0; Spo2 = 94; Ht = 172; Wt = 80; Pain = 8 } @(
    @{ Drug = 'Aspirin'; Dose = '75 mg'; Freq = 'once daily'; Code = '1-0-0'; Route = 'oral'; Duration = '30 days'; Qty = 30; Instructions = 'After food' },
    @{ Drug = 'Atorvastatin'; Dose = '10 mg'; Freq = 'once daily at night'; Code = '0-0-1'; Route = 'oral'; Duration = '30 days'; Qty = 30; Instructions = 'At bedtime' }
  ) $false
  if ($enc) {
    $null = Ensure-Lab $p $c $enc.Id @(
      @{ Code = 'TROP-I'; Name = 'Troponin I (high sensitivity)'; Value = '0.18'; Unit = 'ng/mL'; Range = '0-0.04'; Abnormal = $true },
      @{ Code = 'DEMO-CBC'; Name = 'Complete blood count'; Value = '9.1'; Unit = '10^9/L'; Range = '4.0-11.0'; Abnormal = $false }
    ) 'urgent' $true
    $null = Ensure-Rad $p $c $enc.Id 'DX' 'CHEST' 'urgent' 'Mild cardiomegaly. No pulmonary oedema. Lungs clear.' 'Cardiomegaly without acute pulmonary pathology.' $true
  }
  if ($admId) {
    Ensure-Icu $p $c $admId @{ Sys = 96; Dia = 58; Hr = 112; Rr = 24; Temp = 38.1; Spo2 = 88; Map = 70; Input = 900; Output = 420; Vent = @{ Mode = 'SIMV'; Fio2 = 50; Peep = 8; Tv = 450 }; Infusion = 'Noradrenaline'; AlertType = 'desaturation'; Severity = 'high'; Alert = 'SpO2 88% on FiO2 50% - review ventilation'; Pao2 = 68 }
    Ensure-Nursing $p $c $admId @{ Sys = 98; Dia = 60; Hr = 110; Rr = 24; Temp = 38.1; Spo2 = 90 } @(@{ Name = 'Aspirin'; Dose = '75 mg'; Route = 'oral' }) @{ Findings = 'Critically ill, on vasopressor support'; Risk = 'high'; PlanTitle = 'ACS intensive care'; Problem = 'Acute coronary syndrome'; Goal = 'Haemodynamic stability and pain relief'; Interventions = 'Continuous monitoring, ECG, dual antiplatelet'; Note = 'ICU shift handover completed' }
    $inv = Ensure-InterimBill $p $c $admId 25000 'card'
  }
  $policy = Ensure-Policy $p $c 'HDFC' 'HDFC-PUN-1007' 500000
  $null = Ensure-Preauth $p $c $policy $(if ($enc) { $enc.Id } else { $null }) 150000
  if ($inv -and $policy) { $null = Ensure-Claim $p $c $policy $inv 'APPROVED' }
}

if ($PatientMap.ContainsKey('P08')) {
  $p = $PatientMap['P08']; $c = $CtxMap['DEMO']; $inv = $null
  $enc = Ensure-Opd $p $c 'ONCO' 'Follow-up after chemotherapy' 'Oncology OPD consultation' @{ Code = 'C50.9'; Name = 'Malignant neoplasm of breast, unspecified' } 'Carcinoma breast on adjuvant chemotherapy; cycle 3 due, counts reviewed.' @{ Sys = 120; Dia = 76; Hr = 84; Rr = 18; Temp = 36.7; Spo2 = 98; Ht = 160; Wt = 58; Pain = 2 } @(
    @{ Drug = 'Ondansetron'; Dose = '4 mg'; Freq = 'twice daily'; Code = '1-0-1'; Route = 'oral'; Duration = '5 days'; Qty = 10; Instructions = 'Before chemotherapy' },
    @{ Drug = 'Dexamethasone'; Dose = '4 mg'; Freq = 'twice daily'; Code = '1-0-1'; Route = 'oral'; Duration = '3 days'; Qty = 6; Instructions = 'After breakfast and dinner' }
  ) $true
  if ($enc) {
    $null = Ensure-Lab $p $c $enc.Id @(
      @{ Code = 'DEMO-CBC'; Name = 'Complete blood count'; Value = '6.8'; Unit = '10^9/L'; Range = '4.0-11.0'; Abnormal = $false },
      @{ Code = 'LFT'; Name = 'Liver function test'; Value = '28'; Unit = 'U/L'; Range = 'ALT 10-40'; Abnormal = $false }
    ) 'routine' $true
    Ensure-Dispense $p $c $enc.Id 'Ondansetron' 10
    $null = Ensure-OpInvoice $p $c $enc.Id @(
      @{ Code = 'CONS-OPD'; Name = 'Oncology Consultation'; Category = 'consultation'; Qty = 1; Price = 1200 },
      @{ Code = 'LAB-CBC'; Name = 'Complete Blood Count'; Category = 'laboratory'; Qty = 1; Price = 300 }
    ) 1500 'upi' 'tpa'
  }
  $adm = Ensure-Admission $p $c @{ RoomCode = 'R-ONCO'; Type = 'day_care'; Diagnosis = 'Breast cancer - chemotherapy cycle 3'; Source = 'opd'; Diet = 'regular'; DietRestrictions = 'Small frequent meals'; Attendant = @{ name = 'Karthik Iyer'; relationship = 'Spouse'; phone = '9822011108' } }
  if ($adm) {
    Ensure-Nursing $p $c $adm.Id @{ Sys = 118; Dia = 74; Hr = 82; Rr = 18; Temp = 36.6; Spo2 = 99 } @(@{ Name = 'Ondansetron'; Dose = '4 mg'; Route = 'oral' }) @{ Findings = 'Afebrile, no vomiting, good oral intake'; Risk = 'low'; PlanTitle = 'Chemotherapy day-care'; Problem = 'Breast cancer on adjuvant chemotherapy'; Goal = 'Tolerate cycle without emesis'; Interventions = 'Anti-emetics, hydration, counts monitoring'; Note = 'Chemotherapy infusion started via PICC line' }
    $inv = Ensure-InterimBill $p $c $adm.Id 12000 'upi'
  }
  $policy = Ensure-Policy $p $c 'NEWIND' 'NEWIND-PUN-1008' 800000
  $null = Ensure-Preauth $p $c $policy $(if ($enc) { $enc.Id } else { $null }) 100000
  if ($inv -and $policy) { $null = Ensure-Claim $p $c $policy $inv 'DENIED' }
}

if ($PatientMap.ContainsKey('P09')) {
  $p = $PatientMap['P09']; $c = $CtxMap['DEMO']; $inv = $null; $sched = $null
  $enc = Ensure-Opd $p $c 'SURG' 'Difficulty passing urine' 'General Surgery OPD consultation' @{ Code = 'N40'; Name = 'Benign prostatic hyperplasia' } 'Benign prostatic hyperplasia with lower urinary tract symptoms; TURP planned.' @{ Sys = 130; Dia = 82; Hr = 78; Rr = 16; Temp = 36.8; Spo2 = 98; Ht = 168; Wt = 74; Pain = 2 } @(
    @{ Drug = 'Tamsulosin'; Dose = '0.4 mg'; Freq = 'once daily after dinner'; Code = '0-0-1'; Route = 'oral'; Duration = '30 days'; Qty = 30; Instructions = 'After dinner' }
  ) $true
  if ($enc) {
    $null = Ensure-Lab $p $c $enc.Id @(
      @{ Code = 'KFT'; Name = 'Kidney function test'; Value = '1.0'; Unit = 'mg/dL'; Range = 'Creat 0.6-1.2'; Abnormal = $false },
      @{ Code = 'DEMO-CBC'; Name = 'Complete blood count'; Value = '7.2'; Unit = '10^9/L'; Range = '4.0-11.0'; Abnormal = $false }
    ) 'routine' $true
    $null = Ensure-Rad $p $c $enc.Id 'US' 'ABDOMEN' 'routine' 'Prostate enlarged 48 cc, post-void residual 90 mL, kidneys normal.' 'Benign prostatic hyperplasia.' $true
    Ensure-Dispense $p $c $enc.Id 'Tamsulosin' 30
    $null = Ensure-OpInvoice $p $c $enc.Id @(
      @{ Code = 'CONS-OPD'; Name = 'General Surgery Consultation'; Category = 'consultation'; Qty = 1; Price = 1000 },
      @{ Code = 'RAD-USG-ABD'; Name = 'Ultrasound Abdomen'; Category = 'radiology'; Qty = 1; Price = 1400 }
    ) 2400 'card' 'general'
  }
  $adm = Ensure-Admission $p $c @{ RoomCode = 'R-SURG-GEN'; Type = 'elective'; Diagnosis = 'Benign prostatic hyperplasia - TURP'; Source = 'opd'; Diet = 'regular'; DietRestrictions = 'High fibre'; PlanDischarge = $true; Attendant = @{ name = 'Asha Patil'; relationship = 'Spouse'; phone = '9822011109' } }
  if ($adm) {
    Ensure-Nursing $p $c $adm.Id @{ Sys = 128; Dia = 80; Hr = 76; Rr = 16; Temp = 36.7; Spo2 = 99 } @(@{ Name = 'Tamsulosin'; Dose = '0.4 mg'; Route = 'oral' }) @{ Findings = 'Abdomen soft, catheter care explained'; Risk = 'low'; PlanTitle = 'Post-TURP care'; Problem = 'Benign prostatic hyperplasia'; Goal = 'Adequate urine output without clot retention'; Interventions = 'Continuous bladder irrigation, catheter care, antibiotics'; Note = 'Post-operative vitals stable' }
    $sched = Ensure-Surgery $p $c $adm.Id @{ Procedure = 'Transurethral resection of prostate'; Code = 'PROC-TURP'; Specialty = 'Urology'; Ot = 'OT-2'; DayOffset = 0; Hour = 8; Notes = 'Elective TURP under spinal anaesthesia'; Consumable = 'Resection loop set'; ConsumablePrice = 6500; Complete = $true; Anaesthesia = @{ Asa = 'II'; Airway = 'lma'; Allergies = 'NKA'; Conditions = 'BPH'; Medications = 'Tamsulosin' } }
    $inv = Ensure-InterimBill $p $c $adm.Id 20000 'card'
    if ($sched -and -not $sched.Existing) {
      $cssd = DemoToken 'cssd'
      if ($cssd) {
        $trays = @(GetList '/ops/cssd/trays' $cssd)
        $tray = $trays | Where-Object { $_.code -eq 'CSSD-LAP-01' } | Select-Object -First 1
        if ($tray) {
          $tr = Api GET "/ops/cssd/traceability?trayId=$($tray.id)" $null $cssd
          $hasIssue = $tr -and $tr.issues -and @($tr.issues | Where-Object { $_.surgeryScheduleId -eq $sched.Id }).Count -gt 0
          if (-not $hasIssue) {
            $iss = Api POST "/ops/cssd/trays/$($tray.id)/issue" @{ surgeryScheduleId = $sched.Id } $cssd
            if ($iss) { Api POST "/ops/cssd/trays/$($tray.id)/return" @{} $cssd | Out-Null; Bump 'cssdTraysIssued' }
          }
        }
      }
    }
  }
  $policy = Ensure-Policy $p $c 'NATINS' 'NATINS-PUN-1009' 400000
  $null = Ensure-Preauth $p $c $policy $(if ($enc) { $enc.Id } else { $null }) 80000
  if ($inv -and $policy) { $null = Ensure-Claim $p $c $policy $inv 'APPROVED' }
}

if ($PatientMap.ContainsKey('P10')) {
  $p = $PatientMap['P10']; $c = $CtxMap['DEMO']; $inv = $null
  $adm = Ensure-Admission $p $c @{ RoomCode = 'R-SURG-SEMI-B'; Type = 'emergency'; Diagnosis = 'Fracture right tibia - road traffic accident'; Source = 'er'; Diet = 'regular'; DietRestrictions = 'High protein'; PlanDischarge = $true; Attendant = @{ name = 'Suresh Menon'; relationship = 'Father'; phone = '9822011110' } }
  $admId = if ($adm) { $adm.Id } else { $null }
  $null = Ensure-Emergency $p $c @{ ArrivalMode = 'ambulance'; Complaint = 'Road traffic accident - right leg pain and swelling'; Triage = $true; Esi = 3; Category = 'urgent'; Pain = 7; VitalTriggers = $false; Notes = 'Closed tibial fracture, neurovascular intact'; Trauma = $true; Ed = $true; Bay = 'BAY-3'; Status = 'IN_TREATMENT'; AdmissionId = $admId }
  $enc = Ensure-Opd $p $c 'ORTHO' 'Road traffic accident - right leg pain and swelling' 'Emergency orthopaedic review' @{ Code = 'S72.0'; Name = 'Fracture of neck of femur' } 'Closed fracture right tibia following road traffic accident; admitted for definitive fixation.' @{ Sys = 112; Dia = 70; Hr = 96; Rr = 20; Temp = 36.9; Spo2 = 98; Ht = 165; Wt = 62; Pain = 7 } @(
    @{ Drug = 'Paracetamol'; Dose = '500 mg'; Freq = 'three times a day'; Code = '1-1-1'; Route = 'oral'; Duration = '5 days'; Qty = 15; Instructions = 'For pain' },
    @{ Drug = 'Pantoprazole'; Dose = '40 mg'; Freq = 'once daily'; Code = '1-0-0'; Route = 'oral'; Duration = '7 days'; Qty = 7; Instructions = 'Empty stomach' }
  ) $false
  if ($enc) {
    $null = Ensure-Rad $p $c $enc.Id 'DR' 'RIGHT KNEE' 'urgent' 'Undisplaced fracture of right tibial plateau. Joint space preserved.' 'Right tibial plateau fracture.' $true
    $null = Ensure-Lab $p $c $enc.Id @(@{ Code = 'DEMO-CBC'; Name = 'Complete blood count'; Value = '11.4'; Unit = '10^9/L'; Range = '4.0-11.0'; Abnormal = $true }) 'urgent' $true
  }
  if ($admId) {
    Ensure-Nursing $p $c $admId @{ Sys = 114; Dia = 72; Hr = 94; Rr = 20; Temp = 36.9; Spo2 = 98 } @(@{ Name = 'Paracetamol'; Dose = '500 mg'; Route = 'oral' }) @{ Findings = 'Right leg immobilised in splint, pulses intact'; Risk = 'medium'; PlanTitle = 'Fracture care'; Problem = 'Tibial plateau fracture'; Goal = 'Pain control and neurovascular monitoring'; Interventions = 'Limb elevation, ice, neurovascular checks'; Note = 'Patient counselled for surgery' }
    $null = Ensure-Surgery $p $c $admId @{ Procedure = 'ORIF right tibia'; Code = 'PROC-ORIF-TIBIA'; Specialty = 'Orthopaedics'; Ot = 'OT-2'; DayOffset = 1; Hour = 11; Notes = 'ORIF right tibia with locking plate'; Consumable = 'Locking plate set'; ConsumablePrice = 18000; Complete = $false; Anaesthesia = @{ Asa = 'I'; Airway = 'ett'; Allergies = 'NKA'; Conditions = 'None'; Medications = 'Paracetamol' } }
    $inv = Ensure-InterimBill $p $c $admId 10000 'upi'
  }
  $policy = Ensure-Policy $p $c 'MEDIASSIST' 'MEDI-PUN-1010' 300000
  $null = Ensure-Preauth $p $c $policy $(if ($enc) { $enc.Id } else { $null }) 80000
}

if ($PatientMap.ContainsKey('P11')) {
  $p = $PatientMap['P11']; $c = $CtxMap['DEMO']
  $enc = Ensure-Opd $p $c 'IM' 'Breathlessness and cough with expectoration' 'General Medicine OPD consultation' @{ Code = 'J44.9'; Name = 'Chronic obstructive pulmonary disease, unspecified' } 'Acute exacerbation of COPD with purulent sputum; admitted for nebulisation and antibiotics.' @{ Sys = 134; Dia = 82; Hr = 96; Rr = 24; Temp = 37.6; Spo2 = 92; Ht = 166; Wt = 66; Pain = 2 } @(
    @{ Drug = 'Azithromycin'; Dose = '500 mg'; Freq = 'once daily'; Code = '1-0-0'; Route = 'oral'; Duration = '5 days'; Qty = 5; Instructions = 'Before food' },
    @{ Drug = 'Budesonide'; Dose = '200 mcg'; Freq = 'twice daily'; Code = '1-0-1'; Route = 'inhalation'; Duration = '30 days'; Qty = 1; Instructions = 'Rinse mouth after use' },
    @{ Drug = 'Salbutamol'; Dose = '100 mcg'; Freq = 'as needed'; Code = 'PRN'; Route = 'inhalation'; Duration = '30 days'; Qty = 1; Instructions = 'For breathlessness' }
  ) $true
  if ($enc) {
    $null = Ensure-Lab $p $c $enc.Id @(
      @{ Code = 'DEMO-CBC'; Name = 'Complete blood count'; Value = '12.2'; Unit = '10^9/L'; Range = '4.0-11.0'; Abnormal = $true },
      @{ Code = 'CRP'; Name = 'C-reactive protein'; Value = '28'; Unit = 'mg/L'; Range = '0-5'; Abnormal = $true }
    ) 'routine' $true
    $null = Ensure-Rad $p $c $enc.Id 'DX' 'CHEST' 'routine' 'Hyperinflated lungs with flattened diaphragms, no consolidation.' 'Emphysematous changes consistent with COPD.' $true
    Ensure-Dispense $p $c $enc.Id 'Azithromycin' 5
    $null = Ensure-OpInvoice $p $c $enc.Id @(
      @{ Code = 'CONS-OPD'; Name = 'General Medicine Consultation'; Category = 'consultation'; Qty = 1; Price = 800 },
      @{ Code = 'RAD-XR-CHEST'; Name = 'X-ray Chest PA'; Category = 'radiology'; Qty = 1; Price = 500 }
    ) 1300 'cash' 'general'
  }
  $adm = Ensure-Admission $p $c @{ RoomCode = 'R-GEN-A'; Type = 'elective'; Diagnosis = 'Acute exacerbation of COPD'; Source = 'opd'; Diet = 'diabetic'; DietRestrictions = 'Low salt, no added sugar'; PlanDischarge = $true; Attendant = @{ name = 'Rekha Gupta'; relationship = 'Spouse'; phone = '9822011111' } }
  if ($adm) {
    Ensure-Nursing $p $c $adm.Id @{ Sys = 132; Dia = 80; Hr = 94; Rr = 24; Temp = 37.4; Spo2 = 93 } @(@{ Name = 'Azithromycin'; Dose = '500 mg'; Route = 'oral' }, @{ Name = 'Pantoprazole'; Dose = '40 mg'; Route = 'oral' }) @{ Findings = 'Wheeze bilaterally, using accessory muscles'; Risk = 'medium'; PlanTitle = 'COPD exacerbation care'; Problem = 'Acute exacerbation of COPD'; Goal = 'SpO2 above 94% and reduced work of breathing'; Interventions = 'Nebulisation, antibiotics, chest physiotherapy'; Note = 'Pulmonary rehabilitation referral placed' }
    $inv = Ensure-InterimBill $p $c $adm.Id 7000 'cash'
  }
  $policy = Ensure-Policy $p $c 'BAJAJ' 'BAJAJ-PUN-1011' 300000
  $null = Ensure-Preauth $p $c $policy $(if ($enc) { $enc.Id } else { $null }) 50000
}

if ($PatientMap.ContainsKey('P12')) {
  $p = $PatientMap['P12']; $c = $CtxMap['DEMO']
  $enc = Ensure-Opd $p $c 'IM' 'Fatigue and weight gain' 'General Medicine OPD consultation' @{ Code = 'E03.9'; Name = 'Hypothyroidism, unspecified' } 'Known hypothyroidism with fatigue; TSH repeated and levothyroxine continued.' @{ Sys = 124; Dia = 78; Hr = 68; Rr = 16; Temp = 36.4; Spo2 = 98; Ht = 154; Wt = 64; Pain = 1 } @(
    @{ Drug = 'Levothyroxine'; Dose = '50 mcg'; Freq = 'once daily before breakfast'; Code = '1-0-0'; Route = 'oral'; Duration = '30 days'; Qty = 30; Instructions = 'Empty stomach, 30 minutes before food' }
  ) $true
  if ($enc) {
    $null = Ensure-Lab $p $c $enc.Id @(@{ Code = 'TSH'; Name = 'Thyroid stimulating hormone'; Value = '5.8'; Unit = 'mIU/L'; Range = '0.4-4.0'; Abnormal = $true }) 'routine' $true
    Ensure-Dispense $p $c $enc.Id 'Levothyroxine' 30
    $null = Ensure-OpInvoice $p $c $enc.Id @(
      @{ Code = 'CONS-OPD'; Name = 'General Medicine Consultation'; Category = 'consultation'; Qty = 1; Price = 800 },
      @{ Code = 'LAB-TSH'; Name = 'Thyroid Function Test (TSH)'; Category = 'laboratory'; Qty = 1; Price = 350 }
    ) 1150 'cash' 'general'
  }
}

if ($PatientMap.ContainsKey('P13')) {
  $p = $PatientMap['P13']; $c = $CtxMap['DEMO']
  $enc = Ensure-Opd $p $c 'IM' 'Wheeze and dry cough at night' 'General Medicine OPD consultation' @{ Code = 'J45.909'; Name = 'Unspecified asthma, uncomplicated' } 'Mild persistent asthma with nocturnal symptoms; inhaler technique reviewed.' @{ Sys = 122; Dia = 78; Hr = 78; Rr = 18; Temp = 36.8; Spo2 = 98; Ht = 176; Wt = 74; Pain = 0 } @(
    @{ Drug = 'Montelukast'; Dose = '10 mg'; Freq = 'once daily at night'; Code = '0-0-1'; Route = 'oral'; Duration = '30 days'; Qty = 30; Instructions = 'At bedtime' },
    @{ Drug = 'Salbutamol'; Dose = '100 mcg'; Freq = 'as needed'; Code = 'PRN'; Route = 'inhalation'; Duration = '30 days'; Qty = 1; Instructions = 'For wheeze' }
  ) $true
  if ($enc) {
    Ensure-Dispense $p $c $enc.Id 'Montelukast' 30
    $null = Ensure-OpInvoice $p $c $enc.Id @(@{ Code = 'CONS-OPD'; Name = 'General Medicine Consultation'; Category = 'consultation'; Qty = 1; Price = 900 }) 900 'upi' 'general'
  }
}

if ($PatientMap.ContainsKey('P14')) {
  $p = $PatientMap['P14']; $c = $CtxMap['DEMO']
  $enc = Ensure-Opd $p $c 'NEURO' 'Recurrent throbbing headache' 'Neurology OPD consultation' @{ Code = 'G43.909'; Name = 'Migraine, unspecified, without status migrainosus' } 'Recurrent migraine without aura; trigger diary and prophylaxis started.' @{ Sys = 118; Dia = 74; Hr = 74; Rr = 16; Temp = 36.7; Spo2 = 99; Ht = 162; Wt = 56; Pain = 5 } @(
    @{ Drug = 'Amitriptyline'; Dose = '10 mg'; Freq = 'once daily at night'; Code = '0-0-1'; Route = 'oral'; Duration = '30 days'; Qty = 30; Instructions = 'At bedtime' }
  ) $true
  if ($enc) {
    Ensure-Dispense $p $c $enc.Id 'Amitriptyline' 30
    $null = Ensure-OpInvoice $p $c $enc.Id @(@{ Code = 'CONS-OPD'; Name = 'Neurology Consultation'; Category = 'consultation'; Qty = 1; Price = 1200 }) 1200 'card' 'tpa'
  }
  $policy = Ensure-Policy $p $c 'MEDIASSIST' 'MEDI-PUN-1014' 300000
}

if ($PatientMap.ContainsKey('P15')) {
  $p = $PatientMap['P15']; $c = $CtxMap['DEMO']
  $enc = Ensure-Opd $p $c 'ENT' 'Ear pain and discharge' 'ENT OPD consultation' @{ Code = 'H66.90'; Name = 'Otitis media, unspecified' } 'Acute otitis media with mild discharge; oral antibiotic and analgesic advised.' @{ Sys = 120; Dia = 76; Hr = 82; Rr = 18; Temp = 37.4; Spo2 = 99; Ht = 172; Wt = 66; Pain = 4 } @(
    @{ Drug = 'Amoxicillin'; Dose = '500 mg'; Freq = 'three times a day'; Code = '1-1-1'; Route = 'oral'; Duration = '5 days'; Qty = 15; Instructions = 'After food' },
    @{ Drug = 'Paracetamol'; Dose = '500 mg'; Freq = 'three times a day'; Code = '1-1-1'; Route = 'oral'; Duration = '3 days'; Qty = 9; Instructions = 'For pain' }
  ) $true
  if ($enc) {
    Ensure-Dispense $p $c $enc.Id 'Amoxicillin' 15
    $null = Ensure-OpInvoice $p $c $enc.Id @(
      @{ Code = 'CONS-OPD'; Name = 'ENT Consultation'; Category = 'consultation'; Qty = 1; Price = 700 },
      @{ Code = 'PHARM-DISP'; Name = 'Pharmacy Charges'; Category = 'pharmacy'; Qty = 1; Price = 150 }
    ) 850 'upi' 'general'
  }
}

# --- Kochi branch journeys ----------------------------------------------------
if ($PatientMap.ContainsKey('K01')) {
  $p = $PatientMap['K01']; $c = $CtxMap['KOCHI']
  $enc = Ensure-Opd $p $c 'IM' 'Routine diabetes review' 'General Medicine OPD consultation' @{ Code = 'E11.9'; Name = 'Type 2 diabetes mellitus without complications' } 'Type 2 diabetes with stable sugars; HbA1c repeated.' @{ Sys = 128; Dia = 78; Hr = 76; Rr = 16; Temp = 36.7; Spo2 = 98; Ht = 158; Wt = 66; Pain = 0 } @(@{ Drug = 'Metformin'; Dose = '500 mg'; Freq = 'twice daily'; Code = '1-0-1'; Route = 'oral'; Duration = '30 days'; Qty = 60; Instructions = 'After meals' }) $true
  if ($enc) {
    $null = Ensure-Lab $p $c $enc.Id @(@{ Code = 'HBA1C'; Name = 'Glycated haemoglobin (HbA1c)'; Value = '7.2'; Unit = '%'; Range = '4.0-5.6'; Abnormal = $true }) 'routine' $true
    Ensure-Dispense $p $c $enc.Id 'Metformin' 60
    $null = Ensure-OpInvoice $p $c $enc.Id @(@{ Code = 'CONS-OPD'; Name = 'General Medicine Consultation'; Category = 'consultation'; Qty = 1; Price = 600 }, @{ Code = 'LAB-HBA1C'; Name = 'HbA1c'; Category = 'laboratory'; Qty = 1; Price = 450 }) 1050 'upi' 'general'
  }
}

if ($PatientMap.ContainsKey('K02')) {
  $p = $PatientMap['K02']; $c = $CtxMap['KOCHI']; $inv = $null
  $adm = Ensure-Admission $p $c @{ RoomCode = 'R-ICU'; Type = 'emergency'; Diagnosis = 'Unstable angina'; Source = 'er'; Diet = 'cardiac'; DietRestrictions = 'Low salt'; PlanDischarge = $true; Attendant = @{ name = 'Mary Thomas'; relationship = 'Spouse'; phone = '9847012102' } }
  $admId = if ($adm) { $adm.Id } else { $null }
  $null = Ensure-Emergency $p $c @{ ArrivalMode = 'ambulance'; Complaint = 'Chest tightness on exertion'; Triage = $true; Esi = 2; Category = 'emergency'; Pain = 6; VitalTriggers = $true; Notes = 'ECG ST depression in lateral leads'; Ed = $true; Bay = 'BAY-1'; Status = 'IN_TREATMENT'; AdmissionId = $admId }
  $enc = Ensure-Opd $p $c 'CARD' 'Chest tightness on exertion' 'Emergency cardiology review' @{ Code = 'I21.9'; Name = 'Acute myocardial infarction, unspecified' } 'Unstable angina; admitted to ICU for monitoring and anticoagulation.' @{ Sys = 150; Dia = 90; Hr = 98; Rr = 22; Temp = 36.8; Spo2 = 95; Ht = 170; Wt = 76; Pain = 6 } @(@{ Drug = 'Aspirin'; Dose = '75 mg'; Freq = 'once daily'; Code = '1-0-0'; Route = 'oral'; Duration = '30 days'; Qty = 30; Instructions = 'After food' }) $false
  if ($enc) {
    $null = Ensure-Lab $p $c $enc.Id @(@{ Code = 'TROP-I'; Name = 'Troponin I (high sensitivity)'; Value = '0.12'; Unit = 'ng/mL'; Range = '0-0.04'; Abnormal = $true }) 'urgent' $true
  }
  if ($admId) {
    Ensure-Icu $p $c $admId @{ Sys = 104; Dia = 62; Hr = 98; Rr = 22; Temp = 36.8; Spo2 = 94; Map = 76; Input = 800; Output = 500; Vent = $null; Infusion = 'Noradrenaline'; AlertType = 'arrhythmia'; Severity = 'medium'; Alert = 'Intermittent premature ventricular contractions - review'; Pao2 = 88 }
    Ensure-Nursing $p $c $admId @{ Sys = 108; Dia = 64; Hr = 96; Rr = 22; Temp = 36.8; Spo2 = 95 } @(@{ Name = 'Aspirin'; Dose = '75 mg'; Route = 'oral' }) @{ Findings = 'Chest discomfort settling, vitals stable'; Risk = 'high'; PlanTitle = 'Unstable angina care'; Problem = 'Unstable angina'; Goal = 'Pain free and haemodynamically stable'; Interventions = 'ECG monitoring, dual antiplatelet, bed rest'; Note = 'Cardiology review done' }
    $inv = Ensure-InterimBill $p $c $admId 15000 'card'
  }
  $policy = Ensure-Policy $p $c 'STAR' 'STAR-KOC-2002' 500000
  $null = Ensure-Preauth $p $c $policy $(if ($enc) { $enc.Id } else { $null }) 120000
  if ($inv -and $policy) { $null = Ensure-Claim $p $c $policy $inv 'APPROVED' }
}

if ($PatientMap.ContainsKey('K03')) {
  $p = $PatientMap['K03']; $c = $CtxMap['KOCHI']
  $enc = Ensure-Opd $p $c 'OBG' 'Antenatal visit at 39 weeks' 'Obstetrics & Gynaecology OPD consultation' @{ Code = 'Z00.0'; Name = 'Encounter for general adult medical examination' } 'Term pregnancy with good fetal movements; admitted for delivery.' @{ Sys = 116; Dia = 72; Hr = 84; Rr = 18; Temp = 36.6; Spo2 = 99; Ht = 160; Wt = 70; Pain = 0 } @(@{ Drug = 'Iron Folic Acid'; Dose = '1 tablet'; Freq = 'once daily'; Code = '1-0-0'; Route = 'oral'; Duration = '30 days'; Qty = 30; Instructions = 'After lunch' }) $true
  if ($enc) {
    $null = Ensure-OpInvoice $p $c $enc.Id @(@{ Code = 'CONS-OPD'; Name = 'Obstetrics Consultation'; Category = 'consultation'; Qty = 1; Price = 800 }) 800 'upi' 'general'
  }
  $adm = Ensure-Admission $p $c @{ RoomCode = 'R-MAT-PVT'; Type = 'elective'; Diagnosis = 'Term pregnancy - labour'; Source = 'opd'; Diet = 'regular'; DietRestrictions = 'No restriction'; PlanDischarge = $true; Attendant = @{ name = 'Anil Pillai'; relationship = 'Spouse'; phone = '9847012103' } }
  if ($adm) {
    Ensure-Nursing $p $c $adm.Id @{ Sys = 114; Dia = 70; Hr = 86; Rr = 18; Temp = 36.7; Spo2 = 99 } @(@{ Name = 'Iron Folic Acid'; Dose = '1 tablet'; Route = 'oral' }) @{ Findings = 'Contractions present, fetal heart normal'; Risk = 'low'; PlanTitle = 'Labour monitoring'; Problem = 'Term pregnancy in labour'; Goal = 'Safe delivery'; Interventions = 'CTG monitoring, partogram, pain relief'; Note = 'Admitted to maternity suite' }
    $null = Ensure-InterimBill $p $c $adm.Id 4000 'upi'
  }
}

if ($PatientMap.ContainsKey('K04')) {
  $p = $PatientMap['K04']; $c = $CtxMap['KOCHI']
  $enc = Ensure-Opd $p $c 'PAED' 'Fever and cough' 'Paediatrics OPD consultation' @{ Code = 'J06.9'; Name = 'Acute upper respiratory infection, unspecified' } 'Acute viral upper respiratory tract infection; symptomatic treatment.' @{ Sys = 98; Dia = 62; Hr = 100; Rr = 22; Temp = 38.0; Spo2 = 98; Ht = 124; Wt = 25; Pain = 1 } @(@{ Drug = 'Paracetamol'; Dose = '250 mg'; Freq = 'three times a day'; Code = '1-1-1'; Route = 'oral'; Duration = '3 days'; Qty = 9; Instructions = 'For fever' }) $true
  if ($enc) {
    $null = Ensure-Lab $p $c $enc.Id @(@{ Code = 'DEMO-CBC'; Name = 'Complete blood count'; Value = '6.4'; Unit = '10^9/L'; Range = '4.0-11.0'; Abnormal = $false }) 'routine' $true
    $null = Ensure-OpInvoice $p $c $enc.Id @(@{ Code = 'CONS-OPD'; Name = 'Paediatric Consultation'; Category = 'consultation'; Qty = 1; Price = 500 }, @{ Code = 'LAB-CBC'; Name = 'Complete Blood Count'; Category = 'laboratory'; Qty = 1; Price = 300 }) 800 'cash' 'general'
  }
}

if ($PatientMap.ContainsKey('K05')) {
  $p = $PatientMap['K05']; $c = $CtxMap['KOCHI']
  $adm = Ensure-Admission $p $c @{ RoomCode = 'R-GEN-A'; Type = 'elective'; Diagnosis = 'CKD stage 5 with fluid overload'; Source = 'opd'; Diet = 'renal'; DietRestrictions = 'Low potassium, fluid restriction'; PlanDischarge = $true; Attendant = @{ name = 'Geetha Das'; relationship = 'Spouse'; phone = '9847012105' } }
  if ($adm) {
    Ensure-Nursing $p $c $adm.Id @{ Sys = 142; Dia = 84; Hr = 84; Rr = 20; Temp = 36.7; Spo2 = 97 } @(@{ Name = 'Furosemide'; Dose = '40 mg'; Route = 'oral' }) @{ Findings = 'Pedal oedema present, chest clear'; Risk = 'medium'; PlanTitle = 'CKD conservative care'; Problem = 'Fluid overload'; Goal = 'Euvolemia and electrolyte balance'; Interventions = 'Daily weight, fluid chart, diuretics'; Note = 'Dialysis schedule explained' }
    $enc = Ensure-Opd $p $c 'NEPH' 'Breathlessness and swelling of legs' 'Nephrology OPD consultation' @{ Code = 'N18.5'; Name = 'Chronic kidney disease, stage 5' } 'CKD stage 5 with fluid overload; admitted for optimisation.' @{ Sys = 142; Dia = 84; Hr = 84; Rr = 20; Temp = 36.7; Spo2 = 97; Ht = 168; Wt = 62; Pain = 1 } @(@{ Drug = 'Furosemide'; Dose = '40 mg'; Freq = 'once daily'; Code = '1-0-0'; Route = 'oral'; Duration = '30 days'; Qty = 30; Instructions = 'Morning' }) $true
    if ($enc) { $null = Ensure-Lab $p $c $enc.Id @(@{ Code = 'KFT'; Name = 'Kidney function test'; Value = '5.8'; Unit = 'mg/dL'; Range = 'Creat 0.6-1.2'; Abnormal = $true }) 'urgent' $true }
    $null = Ensure-InterimBill $p $c $adm.Id 3000 'cash'
  }
}

# --- Delhi branch journeys ----------------------------------------------------
if ($PatientMap.ContainsKey('D01')) {
  $p = $PatientMap['D01']; $c = $CtxMap['DELHI']
  $enc = Ensure-Opd $p $c 'IM' 'Diabetes follow-up' 'General Medicine OPD consultation' @{ Code = 'E11.9'; Name = 'Type 2 diabetes mellitus without complications' } 'Type 2 diabetes with satisfactory control; HbA1c checked.' @{ Sys = 126; Dia = 78; Hr = 76; Rr = 16; Temp = 36.7; Spo2 = 98; Ht = 160; Wt = 64; Pain = 0 } @(@{ Drug = 'Metformin'; Dose = '500 mg'; Freq = 'twice daily'; Code = '1-0-1'; Route = 'oral'; Duration = '30 days'; Qty = 60; Instructions = 'After meals' }) $true
  if ($enc) {
    $null = Ensure-Lab $p $c $enc.Id @(@{ Code = 'HBA1C'; Name = 'Glycated haemoglobin (HbA1c)'; Value = '7.0'; Unit = '%'; Range = '4.0-5.6'; Abnormal = $true }) 'routine' $true
    Ensure-Dispense $p $c $enc.Id 'Metformin' 60
    $null = Ensure-OpInvoice $p $c $enc.Id @(@{ Code = 'CONS-OPD'; Name = 'General Medicine Consultation'; Category = 'consultation'; Qty = 1; Price = 650 }, @{ Code = 'LAB-HBA1C'; Name = 'HbA1c'; Category = 'laboratory'; Qty = 1; Price = 450 }) 1100 'card' 'general'
  }
}

if ($PatientMap.ContainsKey('D02')) {
  $p = $PatientMap['D02']; $c = $CtxMap['DELHI']; $inv = $null
  $adm = Ensure-Admission $p $c @{ RoomCode = 'R-ICU'; Type = 'emergency'; Diagnosis = 'Acute ischaemic stroke'; Source = 'er'; Diet = 'soft'; DietRestrictions = 'Thickened liquids, dysphagia precautions'; PlanDischarge = $true; Attendant = @{ name = 'Sunita Sharma'; relationship = 'Spouse'; phone = '9811013102' } }
  $admId = if ($adm) { $adm.Id } else { $null }
  $null = Ensure-Emergency $p $c @{ ArrivalMode = 'ambulance'; Complaint = 'Sudden weakness of left side and slurred speech'; Triage = $true; Esi = 2; Category = 'emergency'; Pain = 0; VitalTriggers = $true; Notes = 'Onset 90 minutes ago, FAST positive'; Ed = $true; Bay = 'BAY-2'; Status = 'IN_TREATMENT'; AdmissionId = $admId }
  $enc = Ensure-Opd $p $c 'NEURO' 'Sudden weakness of left side and slurred speech' 'Emergency neurology review' @{ Code = 'I63.9'; Name = 'Cerebral infarction, unspecified' } 'Acute ischaemic stroke within thrombolysis window; admitted to ICU for monitoring.' @{ Sys = 162; Dia = 94; Hr = 88; Rr = 20; Temp = 36.8; Spo2 = 96; Ht = 172; Wt = 78; Pain = 0 } @(@{ Drug = 'Aspirin'; Dose = '75 mg'; Freq = 'once daily'; Code = '1-0-0'; Route = 'oral'; Duration = '30 days'; Qty = 30; Instructions = 'After food' }) $false
  if ($enc) {
    $null = Ensure-Lab $p $c $enc.Id @(
      @{ Code = 'LFT'; Name = 'Liver function test'; Value = '30'; Unit = 'U/L'; Range = 'ALT 10-40'; Abnormal = $false },
      @{ Code = 'KFT'; Name = 'Kidney function test'; Value = '1.0'; Unit = 'mg/dL'; Range = 'Creat 0.6-1.2'; Abnormal = $false }
    ) 'urgent' $true
  }
  if ($admId) {
    Ensure-Icu $p $c $admId @{ Sys = 158; Dia = 92; Hr = 88; Rr = 20; Temp = 36.8; Spo2 = 96; Map = 114; Input = 1000; Output = 550; Vent = $null; Infusion = 'Noradrenaline'; AlertType = 'blood_pressure'; Severity = 'medium'; Alert = 'Systolic BP above target - review antihypertensives'; Pao2 = 92 }
    Ensure-Nursing $p $c $admId @{ Sys = 156; Dia = 90; Hr = 86; Rr = 20; Temp = 36.8; Spo2 = 96 } @(@{ Name = 'Aspirin'; Dose = '75 mg'; Route = 'oral' }) @{ Findings = 'Left hemiparesis power 4/5, speech improving'; Risk = 'high'; PlanTitle = 'Stroke care'; Problem = 'Acute ischaemic stroke'; Goal = 'Neurological stability and early mobilisation'; Interventions = 'Neuro checks, swallow assessment, physiotherapy'; Note = 'Stroke team review completed' }
    $inv = Ensure-InterimBill $p $c $admId 20000 'upi'
  }
  $policy = Ensure-Policy $p $c 'CGHS' 'CGHS-DEL-3002' 600000
  $null = Ensure-Preauth $p $c $policy $(if ($enc) { $enc.Id } else { $null }) 100000
  if ($inv -and $policy) { $null = Ensure-Claim $p $c $policy $inv 'APPROVED' }
}

if ($PatientMap.ContainsKey('D03')) {
  $p = $PatientMap['D03']; $c = $CtxMap['DELHI']
  $enc = Ensure-Opd $p $c 'OBG' 'Antenatal check at 38 weeks' 'Obstetrics & Gynaecology OPD consultation' @{ Code = 'Z00.0'; Name = 'Encounter for general adult medical examination' } 'Term pregnancy with cephalic presentation; admitted in early labour.' @{ Sys = 118; Dia = 74; Hr = 84; Rr = 18; Temp = 36.6; Spo2 = 99; Ht = 162; Wt = 68; Pain = 1 } @(@{ Drug = 'Iron Folic Acid'; Dose = '1 tablet'; Freq = 'once daily'; Code = '1-0-0'; Route = 'oral'; Duration = '30 days'; Qty = 30; Instructions = 'After lunch' }) $true
  if ($enc) { $null = Ensure-OpInvoice $p $c $enc.Id @(@{ Code = 'CONS-OPD'; Name = 'Obstetrics Consultation'; Category = 'consultation'; Qty = 1; Price = 800 }) 800 'cash' 'general' }
  $adm = Ensure-Admission $p $c @{ RoomCode = 'R-MAT-GEN'; Type = 'elective'; Diagnosis = 'Term pregnancy in early labour'; Source = 'opd'; Diet = 'regular'; DietRestrictions = 'No restriction'; PlanDischarge = $true; Attendant = @{ name = 'Vikram Arora'; relationship = 'Spouse'; phone = '9811013103' } }
  if ($adm) {
    Ensure-Nursing $p $c $adm.Id @{ Sys = 116; Dia = 72; Hr = 86; Rr = 18; Temp = 36.7; Spo2 = 99 } @(@{ Name = 'Iron Folic Acid'; Dose = '1 tablet'; Route = 'oral' }) @{ Findings = 'Mild contractions, fetal heart 140 bpm'; Risk = 'low'; PlanTitle = 'Labour care'; Problem = 'Term pregnancy in labour'; Goal = 'Normal vaginal delivery'; Interventions = 'Partogram, fetal monitoring, hydration'; Note = 'Admitted to maternity ward' }
    $null = Ensure-InterimBill $p $c $adm.Id 3500 'cash'
  }
}

if ($PatientMap.ContainsKey('D04')) {
  $p = $PatientMap['D04']; $c = $CtxMap['DELHI']
  $enc = Ensure-Opd $p $c 'PAED' 'Sore throat and fever' 'Paediatrics OPD consultation' @{ Code = 'J02.9'; Name = 'Acute pharyngitis, unspecified' } 'Acute pharyngitis with fever; oral antibiotic and antipyretic advised.' @{ Sys = 100; Dia = 64; Hr = 98; Rr = 20; Temp = 38.1; Spo2 = 98; Ht = 138; Wt = 32; Pain = 2 } @(@{ Drug = 'Amoxicillin'; Dose = '500 mg'; Freq = 'three times a day'; Code = '1-1-1'; Route = 'oral'; Duration = '5 days'; Qty = 15; Instructions = 'After food' }) $true
  if ($enc) {
    $null = Ensure-Lab $p $c $enc.Id @(@{ Code = 'DEMO-CBC'; Name = 'Complete blood count'; Value = '9.2'; Unit = '10^9/L'; Range = '4.0-11.0'; Abnormal = $false }) 'routine' $true
    $null = Ensure-OpInvoice $p $c $enc.Id @(@{ Code = 'CONS-OPD'; Name = 'Paediatric Consultation'; Category = 'consultation'; Qty = 1; Price = 550 }, @{ Code = 'LAB-CBC'; Name = 'Complete Blood Count'; Category = 'laboratory'; Qty = 1; Price = 300 }) 850 'upi' 'general'
  }
}

if ($PatientMap.ContainsKey('D05')) {
  $p = $PatientMap['D05']; $c = $CtxMap['DELHI']
  $adm = Ensure-Admission $p $c @{ RoomCode = 'R-GEN-B'; Type = 'elective'; Diagnosis = 'Acute exacerbation of COPD'; Source = 'opd'; Diet = 'regular'; DietRestrictions = 'Low salt'; PlanDischarge = $true; Attendant = @{ name = 'Shanti Yadav'; relationship = 'Spouse'; phone = '9811013105' } }
  if ($adm) {
    Ensure-Nursing $p $c $adm.Id @{ Sys = 134; Dia = 82; Hr = 92; Rr = 24; Temp = 37.3; Spo2 = 93 } @(@{ Name = 'Azithromycin'; Dose = '500 mg'; Route = 'oral' }) @{ Findings = 'Bilateral wheeze, able to speak in sentences'; Risk = 'medium'; PlanTitle = 'COPD exacerbation care'; Problem = 'Acute exacerbation of COPD'; Goal = 'Improved oxygen saturation and reduced breathlessness'; Interventions = 'Nebulisation, antibiotics, smoking cessation advice'; Note = 'Admitted for observation' }
    $enc = Ensure-Opd $p $c 'IM' 'Cough and breathlessness for 3 days' 'General Medicine OPD consultation' @{ Code = 'J44.9'; Name = 'Chronic obstructive pulmonary disease, unspecified' } 'Acute exacerbation of COPD; admitted for nebulisation and antibiotics.' @{ Sys = 134; Dia = 82; Hr = 92; Rr = 24; Temp = 37.3; Spo2 = 93; Ht = 164; Wt = 58; Pain = 1 } @(@{ Drug = 'Azithromycin'; Dose = '500 mg'; Freq = 'once daily'; Code = '1-0-0'; Route = 'oral'; Duration = '5 days'; Qty = 5; Instructions = 'Before food' }) $true
    if ($enc) { $null = Ensure-Lab $p $c $enc.Id @(@{ Code = 'DEMO-CBC'; Name = 'Complete blood count'; Value = '11.8'; Unit = '10^9/L'; Range = '4.0-11.0'; Abnormal = $true }) 'routine' $true }
    $null = Ensure-InterimBill $p $c $adm.Id 2500 'cash'
  }
}

# --- appointments and schedule templates (DEMO) ------------------------------
$frontDesk = DemoToken 'reception'
if ($frontDesk -and $CtxMap['DEMO'].DoctorUserId) {
  $docId = $CtxMap['DEMO'].DoctorUserId
  $templates = @(GetList "/schedules/templates?doctorId=$docId" $frontDesk)
  $existingWeekdays = @{}
  foreach ($t in $templates) { if ($t.weekday) { $existingWeekdays[[int]$t.weekday] = $true } }
  for ($offset = 1; $offset -le 7; $offset++) {
    $weekday = [int](Get-Date).AddDays($offset).DayOfWeek
    if ($weekday -eq 0) { $weekday = 7 }
    if (-not $existingWeekdays.ContainsKey($weekday)) {
      $r = Api POST '/schedules/templates' @{ hospitalId = $CtxMap['DEMO'].HospitalId; doctorId = $docId; weekday = $weekday; startTime = '08:00'; endTime = '12:00'; slotMinutes = 30; capacity = 1 } $frontDesk
      if ($r) { Bump 'scheduleTemplatesCreated' }
    }
  }
  $from = (Get-Date).AddDays(1).ToString('yyyy-MM-dd')
  $to = (Get-Date).AddDays(8).ToString('yyyy-MM-dd')
  $slots = @(GetList "/schedules/$docId/slots?from=$from&to=$to" $frontDesk)
  $openSlots = @($slots | Where-Object { $_.status -eq 'open' })
  $appointments = @(GetList '/appointments' $frontDesk)
  $bookedPatients = @($appointments | Where-Object { $_.patientId } | ForEach-Object { $_.patientId })
  $bookPatients = @('P01', 'P02', 'P03', 'P04', 'P05', 'P12', 'P13', 'P14') | Where-Object { $PatientMap.ContainsKey($_) } | ForEach-Object { $PatientMap[$_].Id }
  $slotIdx = 0
  foreach ($bookPatientId in $bookPatients) {
    if ($bookedPatients -contains $bookPatientId) { continue }
    while ($slotIdx -lt $openSlots.Count) {
      $slot = $openSlots[$slotIdx]; $slotIdx++
      if ($slot.status -ne 'open') { continue }
      $res = Api POST '/appointments' @{ slotId = $slot.id; patientId = $bookPatientId; appointmentType = 'OPD' } $frontDesk
      if ($res) { Bump 'appointmentsBooked'; $slot.status = 'booked'; break }
    }
  }
}

# --- blood bank (DEMO) -------------------------------------------------------
$nurseDemo = $CtxMap['DEMO'].NurseToken
if ($nurseDemo) {
  $donors = @(GetList '/blood-bank/donors' $nurseDemo)
  $donorByName = @{}; foreach ($d in $donors) { if ($d.fullName) { $donorByName[$d.fullName] = $d } }
  $donorSpecs = @(
    @{ Name = 'Sachin Jadhav'; Group = 'O-'; Gender = 'male'; Phone = '9823015001' },
    @{ Name = 'Pooja Kulkarni'; Group = 'O+'; Gender = 'female'; Phone = '9823015002' },
    @{ Name = 'Nitin Pawar'; Group = 'A+'; Gender = 'male'; Phone = '9823015003' },
    @{ Name = 'Shweta Desai'; Group = 'B+'; Gender = 'female'; Phone = '9823015004' },
    @{ Name = 'Rahul More'; Group = 'AB+'; Gender = 'male'; Phone = '9823015005' },
    @{ Name = 'Kavita Shinde'; Group = 'B-'; Gender = 'female'; Phone = '9823015006' },
    @{ Name = 'Deepak Joshi'; Group = 'O-'; Gender = 'male'; Phone = '9823015007' },
    @{ Name = 'Neha Kale'; Group = 'A+'; Gender = 'female'; Phone = '9823015008' }
  )
  $di = 0
  foreach ($ds in $donorSpecs) {
    $di++
    if (-not $donorByName.ContainsKey($ds.Name)) {
      $d = Api POST '/blood-bank/donors' @{ hospitalId = $CtxMap['DEMO'].HospitalId; donorNumber = ('PUN-DNR-{0:D3}' -f $di); fullName = $ds.Name; bloodGroup = $ds.Group; gender = $ds.Gender; phone = $ds.Phone; dateOfBirth = '1990-06-15' } $nurseDemo
      if ($d) { $donorByName[$ds.Name] = $d; Bump 'bloodDonorsCreated' }
    }
  }
  $units = @(GetList '/blood-bank/units' $nurseDemo)
  $unitByNumber = @{}; foreach ($u in $units) { if ($u.unitNumber) { $unitByNumber[$u.unitNumber] = $u } }
  $unitSpecs = @(
    @{ Number = 'PUN-BU-001'; Group = 'AB+'; Component = 'prbc'; Donor = 'Rahul More' },
    @{ Number = 'PUN-BU-002'; Group = 'O-'; Component = 'prbc'; Donor = 'Sachin Jadhav' },
    @{ Number = 'PUN-BU-003'; Group = 'O+'; Component = 'prbc'; Donor = 'Pooja Kulkarni' },
    @{ Number = 'PUN-BU-004'; Group = 'A+'; Component = 'prbc'; Donor = 'Nitin Pawar' },
    @{ Number = 'PUN-BU-005'; Group = 'B+'; Component = 'prbc'; Donor = 'Shweta Desai' },
    @{ Number = 'PUN-BU-006'; Group = 'O-'; Component = 'ffp'; Donor = 'Deepak Joshi' },
    @{ Number = 'PUN-BU-007'; Group = 'A+'; Component = 'platelets'; Donor = 'Neha Kale' },
    @{ Number = 'PUN-BU-008'; Group = 'B-'; Component = 'prbc'; Donor = 'Kavita Shinde' }
  )
  $ui = 0
  foreach ($us in $unitSpecs) {
    $ui++
    if (-not $unitByNumber.ContainsKey($us.Number)) {
      $donorId = if ($donorByName.ContainsKey($us.Donor)) { $donorByName[$us.Donor].id } else { $null }
      $body = @{
        hospitalId = $CtxMap['DEMO'].HospitalId; unitNumber = $us.Number; bloodGroup = $us.Group; component = $us.Component
        collectionDate = (Get-Date).AddDays(-5).ToString('yyyy-MM-dd'); expiryDate = (Get-Date).AddDays(30).ToString('yyyy-MM-dd')
        volumeMl = 450; storageLocation = 'Blood Bank Fridge 1'
      }
      if ($donorId) { $body['donorId'] = $donorId }
      $u = Api POST '/blood-bank/units' $body $nurseDemo
      if ($u) {
        $unitByNumber[$us.Number] = $u
        $scr = Api POST "/blood-bank/units/$($u.id)/screening" @{ ttiResult = 'CLEARED'; natResult = 'CLEARED' } $nurseDemo
        if ($scr) { $u.screeningStatus = 'CLEARED' }
        Bump 'bloodUnitsCreated'
      }
    }
  }
  foreach ($un in @($unitByNumber.Keys)) {
    $u = $unitByNumber[$un]
    if ($u.screeningStatus -and $u.screeningStatus -ne 'CLEARED' -and $u.status -notin @('issued','ISSUED','discarded','DISCARDED')) {
      $scr = Api POST "/blood-bank/units/$($u.id)/screening" @{ ttiResult = 'CLEARED'; natResult = 'CLEARED' } $nurseDemo
      if ($scr) { $u.screeningStatus = 'CLEARED' }
    }
  }
  if ($PatientMap.ContainsKey('P07')) {
    $p = $PatientMap['P07']
    $existingIssues = @(GetList "/blood-bank/issues?patientId=$($p.Id)" $nurseDemo)
    if ($existingIssues.Count -eq 0) {
      $unit = $unitByNumber['PUN-BU-001']
      if (-not $unit) { $unit = $unitByNumber['PUN-BU-002'] }
      if ($unit) {
        $cmList = @(GetList "/blood-bank/crossmatch?patientId=$($p.Id)" $nurseDemo)
        $cm = $cmList | Select-Object -First 1
        if (-not $cm) {
          $cm = Api POST '/blood-bank/crossmatch' @{ hospitalId = $CtxMap['DEMO'].HospitalId; patientId = $p.Id; unitId = $unit.id; technique = 'gel' } $nurseDemo
          if ($cm) { Api PATCH "/blood-bank/crossmatch/$($cm.id)/result" @{ compatibility = 'compatible'; resultNote = 'Compatible by gel card' } $nurseDemo | Out-Null; Bump 'crossmatchesCreated' }
        }
        if ($cm) {
          $issue = Api POST '/blood-bank/issues' @{ hospitalId = $CtxMap['DEMO'].HospitalId; patientId = $p.Id; unitId = $unit.id; patientBarcode = $p.Mrn; confirmPatientName = $p.Name } $nurseDemo
          if ($issue) {
            Bump 'bloodIssuesCreated'
            $tr = Api POST '/blood-bank/transfusions' @{ hospitalId = $CtxMap['DEMO'].HospitalId; patientId = $p.Id; unitId = $unit.id; volumeMl = 450; startRateMlPerHour = 100; observations = 'Vitals monitored every 15 minutes' } $nurseDemo
            if ($tr) { Bump 'transfusionsCreated' }
          }
        }
      }
    }
  }
}

# --- kitchen: menu, production plan and trays --------------------------------
$kitchenToken = DemoToken 'kitchen'
if ($kitchenToken) {
  $menus = @(GetList '/kitchen/menu-items' $kitchenToken)
  $menuKeys = @{}; foreach ($m in $menus) { if ($m.name) { $menuKeys["$($m.dietType)|$($m.meal)|$($m.name)"] = $true } }
  $menuSpecs = @(
    @{ Diet = 'regular'; Meal = 'breakfast'; Name = 'Poha with peanuts and chai'; Allergens = 'peanuts' },
    @{ Diet = 'regular'; Meal = 'breakfast'; Name = 'Idli with sambar'; Allergens = 'none' },
    @{ Diet = 'diabetic'; Meal = 'breakfast'; Name = 'Vegetable upma with sugar-free chai'; Allergens = 'none' },
    @{ Diet = 'renal'; Meal = 'breakfast'; Name = 'Low-potassium semolina porridge'; Allergens = 'gluten' },
    @{ Diet = 'soft'; Meal = 'breakfast'; Name = 'Ragi porridge'; Allergens = 'none' },
    @{ Diet = 'regular'; Meal = 'lunch'; Name = 'Dal tadka, jeera rice, roti and salad'; Allergens = 'gluten' },
    @{ Diet = 'regular'; Meal = 'lunch'; Name = 'Paneer butter masala with roti'; Allergens = 'dairy, gluten' },
    @{ Diet = 'diabetic'; Meal = 'lunch'; Name = 'Grilled paneer, dal and whole wheat roti'; Allergens = 'dairy, gluten' },
    @{ Diet = 'cardiac'; Meal = 'lunch'; Name = 'Low-salt dal, steamed rice and vegetables'; Allergens = 'none' },
    @{ Diet = 'renal'; Meal = 'lunch'; Name = 'Low-potassium rice, ghee and bottle gourd sabzi'; Allergens = 'dairy' },
    @{ Diet = 'soft'; Meal = 'lunch'; Name = 'Moong dal khichdi with curd'; Allergens = 'dairy' },
    @{ Diet = 'regular'; Meal = 'dinner'; Name = 'Roti, mixed vegetable sabzi and dal'; Allergens = 'gluten' },
    @{ Diet = 'diabetic'; Meal = 'dinner'; Name = 'Multigrain roti with palak paneer'; Allergens = 'dairy, gluten' },
    @{ Diet = 'cardiac'; Meal = 'dinner'; Name = 'Steamed vegetables and low-salt khichdi'; Allergens = 'none' },
    @{ Diet = 'renal'; Meal = 'dinner'; Name = 'Low-protein vegetable khichdi'; Allergens = 'none' },
    @{ Diet = 'soft'; Meal = 'dinner'; Name = 'Vegetable soup with soft roti'; Allergens = 'gluten' }
  )
  foreach ($m in $menuSpecs) {
    $k = "$($m.Diet)|$($m.Meal.ToUpper())|$($m.Name)"
    if (-not $menuKeys.ContainsKey($k)) {
      $r = Api POST '/kitchen/menu-items' @{ dietType = $m.Diet; meal = $m.Meal; name = $m.Name; allergens = $m.Allergens } $kitchenToken
      if ($r) { Bump 'menuItemsCreated' }
    }
  }
  # IST date: the kitchen UI defaults to the browser's local (Asia/Kolkata) date.
  $todayIso = [DateTime]::UtcNow.AddHours(5).AddMinutes(30).ToString('yyyy-MM-dd')
  foreach ($meal in @('LUNCH', 'DINNER')) {
    $prod = @(GetList "/kitchen/production?productionDate=$todayIso&meal=$meal" $kitchenToken)
    if ($prod.Count -eq 0) {
      $plan = Api POST '/kitchen/production/plan' @{ productionDate = $todayIso; meal = $meal } $kitchenToken
      if ($plan) { Bump 'productionPlansCreated'; $prod = @($plan) }
    }
    foreach ($row in $prod) {
      if ($row.status -eq 'PLANNED') { $st = Api POST "/kitchen/production/$($row.id)/start" @{} $kitchenToken; if ($st) { $row.status = 'IN_PREP' } }
      if ($row.status -eq 'IN_PREP') { Api POST "/kitchen/production/$($row.id)/ready" @{} $kitchenToken | Out-Null }
    }
  }
  if ($script:DietOrders.ContainsKey('P11')) {
    $trays = @(GetList "/kitchen/trays?productionDate=$todayIso&meal=LUNCH" $kitchenToken)
    $tray = $trays | Where-Object { $_.dietOrderId -eq $script:DietOrders['P11'] } | Select-Object -First 1
    if (-not $tray) {
      $tray = Api POST '/kitchen/trays' @{ dietOrderId = $script:DietOrders['P11']; productionDate = $todayIso; meal = 'LUNCH' } $kitchenToken
      if ($tray) { Bump 'traysPrepared' }
    }
    if ($tray -and $tray.status -ne 'DELIVERED') {
      $del = Api POST "/kitchen/trays/$($tray.id)/deliver" @{} $kitchenToken
      if ($del) { Bump 'traysDelivered' }
    }
  }
}

# --- nursing handover (DEMO) -------------------------------------------------
if ($nurseDemo) {
  $handovers = @(GetList '/nursing/handovers' $nurseDemo)
  if ($handovers.Count -eq 0) {
    $r = Api POST '/nursing/handovers' @{ hospitalId = $CtxMap['DEMO'].HospitalId; shift = 'morning'; situation = '12 inpatients across medical, surgical, maternity, paediatric, oncology and ICU'; background = 'Post-operative TURP, ACS in ICU, COPD exacerbation, maternity and paediatric dengue under observation'; assessment = 'All patients haemodynamically stable; ICU patient on vasopressor support'; recommendation = 'Continue antibiotics, review morning labs, physiotherapy referral for COPD patient' } $nurseDemo
    if ($r) { Bump 'handoversCreated' }
  }
}

# --- allied therapy (DEMO) ---------------------------------------------------
$therapyToken = DemoToken 'therapist'
if ($therapyToken -and $PatientMap.ContainsKey('P11')) {
  $p = $PatientMap['P11']
  $referrals = @(GetList '/allied/referrals' $therapyToken)
  $ref = $referrals | Where-Object { $_.patientId -eq $p.Id -and $_.discipline -eq 'PHYSIO' } | Select-Object -First 1
  if (-not $ref) {
    $ref = Api POST '/allied/referrals' @{ patientId = $p.Id; discipline = 'PHYSIO'; reason = 'Pulmonary rehabilitation after COPD exacerbation'; sessionsPlanned = 4 } $therapyToken
    if ($ref) { Bump 'therapyReferralsCreated' }
  }
  if ($ref) {
    $therapistUserId = (DemoMe 'therapist').userId
    $detail = Api GET "/allied/referrals/$($ref.id)" $null $therapyToken
    $status = if ($detail -and $detail.referral) { $detail.referral.status } else { $null }
    if ($status -eq 'REFERRED') {
      $sch = Api POST "/allied/referrals/$($ref.id)/schedule" @{ scheduledAt = (Get-Date).AddHours(3).ToUniversalTime().ToString('o'); therapistId = $therapistUserId } $therapyToken
      if ($sch) { $status = 'SCHEDULED' }
    }
    if ($status -eq 'SCHEDULED') {
      $st = Api POST "/allied/referrals/$($ref.id)/start" @{} $therapyToken
      if ($st) { $status = 'IN_PROGRESS' }
    }
    if ($status -eq 'IN_PROGRESS') {
      $sess = Api POST "/allied/referrals/$($ref.id)/sessions" @{ sessionAt = (Get-Date).ToUniversalTime().ToString('o'); durationMinutes = 45; notes = 'Breathing exercises and pursed-lip breathing'; outcome = 'Improved exercise tolerance' } $therapyToken
      if ($sess) {
        Api POST "/allied/referrals/$($ref.id)/sessions/$($sess.id)/sign" @{} $therapyToken | Out-Null
        Bump 'therapySessionsCreated'
      }
    }
  }
}

# --- HIM coding (DEMO) -------------------------------------------------------
$coderToken = DemoToken 'coder'
if ($coderToken) {
  $queue = @(GetList '/him/coding-queue' $coderToken)
  $assigned = @(GetList '/him/coding-assignments' $coderToken)
  $assignedIds = @($assigned | ForEach-Object { $_.encounterId })
  $coded = 0
  foreach ($row in $queue) {
    if ($coded -ge 3) { break }
    if ($assignedIds -contains $row.encounterId) { continue }
    $r = Api POST "/him/encounters/$($row.encounterId)/coding" @{ icdCodes = @('I10'); snomedCodes = @('38341003') } $coderToken
    if ($r) { $coded++; Bump 'codingAssignmentsCreated' }
  }
  $queries = @(GetList '/him/queries' $coderToken)
  if ($queries.Count -eq 0 -and $queue.Count -gt 0) {
    $r = Api POST '/him/queries' @{ encounterId = $queue[0].encounterId; question = 'Confirm the principal diagnosis and whether the chest X-ray finding supports an additional code.' } $coderToken
    if ($r) { Bump 'codingQueriesCreated' }
  }
}

# --- patient experience (DEMO) ----------------------------------------------
$cxToken = DemoToken 'patient.experience'
if ($cxToken) {
  $feedback = @(GetList '/cx/feedback' $cxToken)
  if ($feedback.Count -eq 0) {
    if ($PatientMap.ContainsKey('P12')) { Api POST '/cx/feedback' @{ patientId = $PatientMap['P12'].Id; score = 9; category = 'care'; comment = 'Nursing staff were attentive and explained the thyroid medicines clearly.' } $cxToken | Out-Null }
    if ($PatientMap.ContainsKey('P15')) { Api POST '/cx/feedback' @{ patientId = $PatientMap['P15'].Id; score = 8; category = 'SERVICE'; comment = 'Pharmacy dispensing was quick and the dosage instructions were written in Hindi.' } $cxToken | Out-Null }
    Bump 'feedbackCreated'
  }
  $interactions = @(GetList '/cx/interactions' $cxToken)
  if ($interactions.Count -eq 0) {
    if ($PatientMap.ContainsKey('P11')) { Api POST '/cx/interactions' @{ patientId = $PatientMap['P11'].Id; channel = 'phone'; direction = 'inbound'; subject = 'Question about discharge inhaler technique' } $cxToken | Out-Null }
    if ($PatientMap.ContainsKey('P04')) { Api POST '/cx/interactions' @{ patientId = $PatientMap['P04'].Id; channel = 'chat'; direction = 'outbound'; subject = 'Antenatal appointment reminder' } $cxToken | Out-Null }
    Bump 'cxInteractionsCreated'
  }
  $intl = @(GetList '/cx/intl-cases' $cxToken)
  if ($intl.Count -eq 0 -and $PatientMap.ContainsKey('P07')) {
    $r = Api POST '/cx/intl-cases' @{ patientId = $PatientMap['P07'].Id; country = 'India'; language = 'Hindi'; interpreterNeeded = $true; notes = 'Patient prefers Hindi for consent and discharge discussions' } $cxToken
    if ($r) { Bump 'intlCasesCreated' }
  }
}

# --- telemedicine (DEMO) -----------------------------------------------------
$doctorDemo = $CtxMap['DEMO'].DoctorToken
if ($doctorDemo -and $PatientMap.ContainsKey('P13')) {
  $employees = @(GetList "/master-data/employees?hospitalId=$($CtxMap['DEMO'].HospitalId)&size=200" $script:AdminToken)
  $rmp = $employees | Where-Object { $_.licenseNumber -eq 'RMP-1001' } | Select-Object -First 1
  if ($rmp) {
    $consults = @(GetList '/telemedicine/consults' $doctorDemo)
    if ($consults.Count -eq 0) {
      $c1 = Api POST '/telemedicine/consults' @{ patientId = $PatientMap['P13'].Id; doctorUserId = $CtxMap['DEMO'].DoctorUserId; rmpEmployeeId = $rmp.id; consultType = 'follow_up'; mode = 'video'; scheduledAt = (Get-Date).AddHours(2).ToUniversalTime().ToString('o'); meetingRef = 'sqm-tele-001' } $doctorDemo
      if ($c1) { Bump 'telemedicineConsultsCreated' }
      if ($PatientMap.ContainsKey('P02')) {
        $c2 = Api POST '/telemedicine/consults' @{ patientId = $PatientMap['P02'].Id; doctorUserId = $CtxMap['DEMO'].DoctorUserId; rmpEmployeeId = $rmp.id; consultType = 'follow_up'; mode = 'audio'; scheduledAt = (Get-Date).AddHours(5).ToUniversalTime().ToString('o'); meetingRef = 'sqm-tele-002' } $doctorDemo
        if ($c2) { Bump 'telemedicineConsultsCreated' }
      }
    }
  }
}

# --- tasks (DEMO) ------------------------------------------------------------
$hospitalAdminToken = DemoToken 'hospital.admin'
if ($hospitalAdminToken) {
  $tasks = @(GetList '/tasks' $hospitalAdminToken)
  if ($tasks.Count -eq 0) {
    Api POST '/tasks' @{ title = 'Review NABH quality indicators for the month'; description = 'Verify hand hygiene and ED door-to-doctor indicators'; priority = 'normal' } $hospitalAdminToken | Out-Null
    Api POST '/tasks' @{ title = 'Approve pharmacy reorder for low-stock antibiotics'; description = 'Amoxicillin and Azithromycin below reorder level'; priority = 'high' } $hospitalAdminToken | Out-Null
    Bump 'tasksCreated'
  }
}

# --- AI demo surfaces (preserved from the original seed) ---------------------
$demoHospitalId = $CtxMap['DEMO'].HospitalId
$developer = @(GetList '/developer/accounts' $script:AdminToken) | Where-Object { $_.email -eq 'imaging-lab@squamed.local' } | Select-Object -First 1
if (-not $developer) {
  $developer = Api POST '/developer/accounts' @{ name = 'Squamed Imaging Lab'; email = 'imaging-lab@squamed.local'; organization = 'Squamed Labs' } $script:AdminToken
}
$listing = @(GetList '/marketplace/listings' $script:AdminToken) | Where-Object { $_.code -eq 'CHEST-AI' } | Select-Object -First 1
if (-not $listing) {
  $listing = Api POST '/marketplace/listings' @{
    code = 'CHEST-AI'; name = 'Chest X-ray Triage AI'; listingType = 'IMAGING_AI'; developerId = $developer.id
    description = 'Flags pneumothorax on chest radiographs'; version = '1.0.0'; listingFee = 0; countryCode = 'IN'; feeCurrency = 'INR'
  } $script:AdminToken
  if ($listing) {
    Api POST "/marketplace/listings/$($listing.id)/security-gate" @{ passed = $true; notes = 'demo review' } $script:AdminToken | Out-Null
    Api POST "/marketplace/listings/$($listing.id)/certify" @{} $script:AdminToken | Out-Null
    Api POST "/marketplace/listings/$($listing.id)/certification" @{ results = @{ security_review = $true; eval_passed = $true; docs_complete = $true; support_contact = $true }; notes = 'demo certification' } $script:AdminToken | Out-Null
    Api POST "/marketplace/listings/$($listing.id)/publish" @{} $script:AdminToken | Out-Null
    Bump 'marketplaceListingsPublished'
  }
}
if ($listing) {
  $installs = @(GetList '/marketplace/installs' $script:AdminToken)
  if (-not ($installs | Where-Object { $_.listingId -eq $listing.id })) {
    Api POST "/marketplace/listings/$($listing.id)/install" @{ hospitalId = $demoHospitalId } $script:AdminToken | Out-Null
  }
  $routes = @(GetList '/imaging/ai/routes' $hospitalAdminToken)
  if (-not ($routes | Where-Object { $_.modality -eq 'DX' })) {
    Api POST '/imaging/ai/routes' @{ listingId = $listing.id; modality = 'DX'; destinationAe = 'CHESTAI'; destinationHost = '127.0.0.1'; destinationPort = 4242 } $hospitalAdminToken | Out-Null
  }
  $dispatches = @(GetList '/imaging/ai/dispatches' $hospitalAdminToken)
  if ($dispatches.Count -eq 0 -and $PatientMap.ContainsKey('P01')) {
    $aiEnc = Ensure-Opd $PatientMap['P01'] $CtxMap['DEMO'] 'IM' 'Cough for AI triage demo' 'AI triage demo visit' $null 'Cough for AI imaging triage demo.' @{ Sys = 122; Dia = 78; Hr = 78; Rr = 16; Temp = 36.8; Spo2 = 98; Ht = 174; Wt = 78; Pain = 0 } $null $true
    $aiEncId = if ($aiEnc) { $aiEnc.Id } else { $null }
    $aiOrder = Api POST '/radiology/orders' @{ patientId = $PatientMap['P01'].Id; hospitalId = $demoHospitalId; modality = 'DX'; bodyPart = 'CHEST'; priority = 'routine'; clinicalNote = 'AI triage demo' } $doctorDemo
    if ($aiOrder) {
      $dispatch = Api POST '/imaging/ai/dispatches' @{ radOrderId = $aiOrder.id } $hospitalAdminToken
      if ($dispatch) {
        Api POST "/imaging/ai/dispatches/$($dispatch.id)/result" @{ status = 'SENT'; detail = 'demo delivery' } $hospitalAdminToken | Out-Null
        Api POST "/imaging/ai/dispatches/$($dispatch.id)/findings" @{ summary = 'No pneumothorax. Mild bibasal atelectasis (simulated finding).'; confidence = 0.91; critical = $false } $hospitalAdminToken | Out-Null
        Bump 'imagingAiDispatchesCreated'
      }
    }
  }
}
# --- Developer app + agent with eval (tenant-bound to DEMO) -------------------
if ($developer) {
  $devApps = @(GetList "/developer/apps?developerId=$($developer.id)" $script:AdminToken)
  $devApp = $devApps | Where-Object { $_.name -eq 'Squamed Imaging Lab App' } | Select-Object -First 1
  if (-not $devApp) {
    $devApp = Api POST '/developer/apps' @{
      developerId = $developer.id; hospitalId = $demoHospitalId; name = 'Squamed Imaging Lab App'
      description = 'Reference app for chest X-ray AI triage'; scopes = @('patient:read:patient', 'imaging:read:ai', 'imaging:manage:ai')
    } $script:AdminToken
    if ($devApp) { Bump 'developerAppsCreated' }
  }
  if ($devApp) {
    $agents = @(GetList "/agent-sdk/agents?appId=$($devApp.id)" $script:AdminToken)
    $agent = $agents | Where-Object { $_.code -eq 'CHEST-TRIAGE-AGENT' } | Select-Object -First 1
    if (-not $agent) {
      $agent = Api POST '/agent-sdk/agents' @{
        appId = $devApp.id; code = 'CHEST-TRIAGE-AGENT'; name = 'Chest X-ray Triage Agent'
        description = 'Reviews chest X-ray dispatches and drafts findings'; tools = @('ping', 'create_task')
      } $script:AdminToken
    }
    if ($agent) {
      $evals = @(GetList "/agent-sdk/agents/$($agent.id)/evals" $script:AdminToken)
      if ($evals.Count -eq 0) {
        Api POST "/agent-sdk/agents/$($agent.id)/evals" @{ casesPassed = 20; casesTotal = 20; suiteName = 'seed-chest-ai'; notes = 'Seed evaluation' } $script:AdminToken | Out-Null
      }
      if ($agent.status -ne 'ACTIVE') { Api POST "/agent-sdk/agents/$($agent.id)/activate" @{} $script:AdminToken | Out-Null }
      Bump 'developerAgentsSeeded'
    }
  }
}

$dataset = @(GetList '/ai/evals/datasets' $script:AdminToken) | Where-Object { $_.code -eq 'COMMAND-SMOKE' } | Select-Object -First 1
if (-not $dataset) {
  $created = Api POST '/ai/evals/datasets' @{
    code = 'COMMAND-SMOKE'; capability = 'command'; description = 'Seeded smoke set for the demo'
    cases = @(
      @{ input = 'how many patients'; expected = 'patients'; critical = $true },
      @{ input = 'open laboratory'; expected = 'laboratory'; critical = $false }
    )
  } $script:AdminToken
  if ($created) {
    Api POST '/ai/governance/evals' @{ capability = 'command'; subject = 'Squamed assistant'; suiteName = 'COMMAND-SMOKE'; casesPassed = 2; casesTotal = 2; notes = 'Seeded run' } $script:AdminToken | Out-Null
    Bump 'aiEvalDatasetsCreated'
  }
}
$incidents = @(GetList '/ai/governance/incidents' $script:AdminToken)
if ($incidents.Count -eq 0) {
  Api POST '/ai/governance/incidents' @{ capability = 'chat'; severity = 'LOW'; summary = 'Redaction filter caught a phone number in a prompt'; detail = 'The identifier was removed before the provider call.' } $script:AdminToken | Out-Null
  Bump 'aiIncidentsCreated'
}

# Specialty and depth seed scripts live beside this one and reuse the same running API.
foreach ($extra in @('seed-maternity-paediatrics.ps1', 'seed-dialysis-oncology.ps1', 'seed-procurement-pharmacy.ps1', 'seed-hr.ps1')) {
  $extraPath = Join-Path $PSScriptRoot $extra
  if (Test-Path $extraPath) {
    try {
      & $extraPath -Base $Base
    } catch {
      $script:Failures.Add("$extra -> $($_.Exception.Message)")
    }
  }
}

Write-Output ''
Write-Output 'Demo data seeded:'
foreach ($k in $script:Stats.Keys) { Write-Output ("  {0}: {1}" -f $k, $script:Stats[$k]) }
Write-Output ("  patients: {0}" -f $PatientMap.Count)
if ($script:Failures.Count -gt 0) {
  Write-Output ("  warnings/failures: {0}" -f $script:Failures.Count)
  $script:Failures | Select-Object -First 30 | ForEach-Object { Write-Output "    $_" }
}
