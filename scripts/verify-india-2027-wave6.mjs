#!/usr/bin/env node
// Verifies 2026-12-26 India 2027 wave 6 modules end to end:
// patient access, national programs, AI governance, quality/audit, security/resilience, support services.
const API = (process.env.SQUAMED_API_BASE ?? 'https://api.squamed-2.opraiz.com/api/v1').replace(/\/$/, '');
const PASSWORD = process.env.SQUAMED_TEST_PASSWORD ?? 'Demo@12345';

let passed = 0;
let failed = 0;
function check(name, condition, detail = '') {
  if (condition) {
    passed += 1;
    console.log(`PASS ${name}`);
  } else {
    failed += 1;
    console.log(`FAIL ${name}${detail ? ` :: ${detail}` : ''}`);
  }
}

async function request(method, path, token, body) {
  const response = await fetch(`${API}${path}`, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
    signal: AbortSignal.timeout(120_000),
  });
  const text = await response.text().catch(() => '');
  let json = null;
  try {
    json = text ? JSON.parse(text) : null;
  } catch {
    json = null;
  }
  return { status: response.status, json, text };
}

async function login(username, password = PASSWORD) {
  const response = await request('POST', '/auth/login', null, { username, password });
  return response.json?.data?.accessToken ?? null;
}

const admin = (await login('hospital.admin@demo.squamed.local')) ?? (await login('admin@squamed.local', 'Admin@12345'));
const doctor = await login('doctor@demo.squamed.local');
const nurse = await login('nurse@demo.squamed.local');
const qms = await login('qms@demo.squamed.local');
const viewer = await login('viewer@demo.squamed.local');
check('admin login', Boolean(admin));
check('doctor login', Boolean(doctor));
check('nurse login', Boolean(nurse));
check('qms login', Boolean(qms));
check('viewer login', Boolean(viewer));
if (!admin || !doctor || !nurse || !qms || !viewer) {
  console.log(`\n${passed} passed, ${failed} failed`);
  process.exit(1);
}

const patients = await request('GET', '/patients?page=0&size=1', admin);
const patientId = patients.json?.data?.[0]?.id;
check('patient available', Boolean(patientId));
if (!patientId) {
  console.log(`\n${passed} passed, ${failed} failed`);
  process.exit(1);
}
const stamp = Date.now();
const today = new Date().toISOString().slice(0, 10);
const future = new Date(stamp + 180 * 86400000).toISOString().slice(0, 10);
const nowIso = new Date().toISOString();

// 1. Patient access
const abha = await request('POST', '/patient-access/abha', doctor, { patientId, abhaNumber: `91-${stamp}`, abhaAddress: `qa${stamp}@abdm`, status: 'PENDING' });
const abhaId = abha.json?.data?.id;
check('create ABHA link', [200, 201].includes(abha.status) && Boolean(abhaId), `${abha.status} ${abha.text.slice(0, 140)}`);
const abhaStatus = await request('PATCH', `/patient-access/abha/${abhaId}/status`, doctor, { status: 'LINKED', abhaAddress: `qa${stamp}@abdm` });
check('link ABHA', abhaStatus.status === 200 && abhaStatus.json?.data?.linkStatus === 'LINKED', `${abhaStatus.status} ${abhaStatus.text.slice(0, 140)}`);
const appt = await request('POST', '/patient-access/appointments', nurse, { patientId, department: 'Internal Medicine', doctorName: 'Dr QA', appointmentDate: today, slot: '10:30', source: 'APP' });
const apptId = appt.json?.data?.id;
check('request patient appointment', [200, 201].includes(appt.status) && Boolean(apptId), `${appt.status} ${appt.text.slice(0, 140)}`);
const apptStatus = await request('PATCH', `/patient-access/appointments/${apptId}/status`, nurse, { status: 'CONFIRMED' });
check('confirm patient appointment', apptStatus.status === 200 && apptStatus.json?.data?.status === 'CONFIRMED', `${apptStatus.status}`);
const payment = await request('POST', '/patient-access/payments', nurse, { patientId, amountInr: 500, method: 'UPI', notes: 'QA payment' });
const paymentId = payment.json?.data?.id;
check('create UPI payment intent', [200, 201].includes(payment.status) && Boolean(paymentId) && Boolean(payment.json?.data?.upiIntentReference), `${payment.status} ${payment.text.slice(0, 140)}`);
const paymentStatus = await request('PATCH', `/patient-access/payments/${paymentId}/status`, nurse, { status: 'PAID', paidAt: nowIso });
check('mark UPI payment paid', paymentStatus.status === 200 && paymentStatus.json?.data?.status === 'PAID', `${paymentStatus.status}`);
const caregiver = await request('POST', '/patient-access/caregivers', nurse, { patientId, caregiverName: 'QA Caregiver', relation: 'SPOUSE', phone: '9999999999', accessLevel: 'VIEW', consentRecorded: true });
const caregiverId = caregiver.json?.data?.id;
check('grant caregiver access', [200, 201].includes(caregiver.status) && Boolean(caregiverId), `${caregiver.status} ${caregiver.text.slice(0, 140)}`);
const revoke = await request('PATCH', `/patient-access/caregivers/${caregiverId}/revoke`, nurse);
check('revoke caregiver access', revoke.status === 200 && revoke.json?.data?.status === 'REVOKED', `${revoke.status}`);
const grievance = await request('POST', '/patient-access/grievances', nurse, { patientId, category: 'BILLING', subject: 'QA billing query', description: 'Duplicate charge query', priority: 'MEDIUM' });
const grievanceId = grievance.json?.data?.id;
check('open patient grievance', [200, 201].includes(grievance.status) && Boolean(grievanceId), `${grievance.status} ${grievance.text.slice(0, 140)}`);
const grievanceStatus = await request('PATCH', `/patient-access/grievances/${grievanceId}/status`, admin, { status: 'RESOLVED', resolutionNotes: 'Refund corrected' });
check('resolve patient grievance', grievanceStatus.status === 200 && grievanceStatus.json?.data?.status === 'RESOLVED', `${grievanceStatus.status} ${grievanceStatus.text.slice(0, 140)}`);
const docAccess = await request('POST', '/patient-access/documents', nurse, { patientId, documentType: 'DISCHARGE', documentReference: `QA-DOC-${stamp}`, status: 'AVAILABLE', languageCode: 'hi' });
const docId = docAccess.json?.data?.id;
check('create patient document access', [200, 201].includes(docAccess.status) && Boolean(docId), `${docAccess.status} ${docAccess.text.slice(0, 140)}`);
const docStatus = await request('PATCH', `/patient-access/documents/${docId}/status`, nurse, { status: 'DELIVERED', deliveredAt: nowIso, languageCode: 'hi' });
check('deliver patient document', docStatus.status === 200 && docStatus.json?.data?.status === 'DELIVERED', `${docStatus.status}`);
const pref = await request('PUT', '/patient-access/preferences', nurse, { patientId, languageCode: 'hi', channelPref: 'WHATSAPP', dataSharingConsent: true, marketingConsent: false });
check('upsert patient preferences', pref.status === 200 && pref.json?.data?.languageCode === 'hi', `${pref.status} ${pref.text.slice(0, 140)}`);
const paSummary = await request('GET', '/patient-access/summary', nurse);
check('patient access summary', paSummary.status === 200, `${paSummary.status}`);

// 2. National programs
const imm = await request('POST', '/program-ops/immunizations', nurse, { patientId, vaccineCode: 'OPV', vaccineName: 'Polio', doseNumber: 2, administeredDate: today, batchNumber: `QA-${stamp}`, nextDueDate: future });
const immId = imm.json?.data?.id;
check('record immunization', [200, 201].includes(imm.status) && Boolean(immId), `${imm.status} ${imm.text.slice(0, 140)}`);
const immStatus = await request('PATCH', `/program-ops/immunizations/${immId}/status`, nurse, { status: 'ADMINISTERED', administeredDate: today, nextDueDate: future });
check('mark immunization administered', immStatus.status === 200 && immStatus.json?.data?.status === 'ADMINISTERED', `${immStatus.status}`);
const followup = await request('POST', '/program-ops/followups', nurse, { patientId, programCode: 'NP_NCD', taskType: 'REVIEW', dueDate: future });
const followupId = followup.json?.data?.id;
check('create program follow-up task', [200, 201].includes(followup.status) && Boolean(followupId), `${followup.status} ${followup.text.slice(0, 140)}`);
const followupStatus = await request('PATCH', `/program-ops/followups/${followupId}/status`, nurse, { status: 'DONE', notes: 'QA done' });
check('complete program follow-up', followupStatus.status === 200 && followupStatus.json?.data?.status === 'DONE', `${followupStatus.status}`);
const ntep = await request('POST', '/program-ops/ntep', doctor, { patientId, nikshayReference: `QA-NIK-${stamp}`, regimen: 'CATEGORY_I', phase: 'INTENSIVE', startDate: today, plannedEndDate: future });
const ntepId = ntep.json?.data?.id;
check('start NTEP treatment', [200, 201].includes(ntep.status) && Boolean(ntepId), `${ntep.status} ${ntep.text.slice(0, 140)}`);
const ntepStatus = await request('PATCH', `/program-ops/ntep/${ntepId}/status`, doctor, { status: 'ON_TREATMENT', adherencePct: 95 });
check('update NTEP treatment', ntepStatus.status === 200 && ntepStatus.json?.data?.status === 'ON_TREATMENT', `${ntepStatus.status}`);
const ncd = await request('POST', '/program-ops/ncd', nurse, { patientId, condition: 'HYPERTENSION', screeningDate: today, bpSys: 160, bpDia: 100, bloodSugarMgDl: 110, riskLevel: 'HIGH', referred: true });
const ncdId = ncd.json?.data?.id;
check('record NCD screening', [200, 201].includes(ncd.status) && Boolean(ncdId), `${ncd.status} ${ncd.text.slice(0, 140)}`);
const ncdStatus = await request('PATCH', `/program-ops/ncd/${ncdId}/status`, nurse, { referred: true });
check('update NCD referral', ncdStatus.status === 200, `${ncdStatus.status}`);
const teleManas = await request('POST', '/program-ops/tele-manas', doctor, { patientId, reason: 'Low mood', riskAssessment: 'MEDIUM' });
const teleManasId = teleManas.json?.data?.id;
check('create Tele-MANAS referral', [200, 201].includes(teleManas.status) && Boolean(teleManasId), `${teleManas.status} ${teleManas.text.slice(0, 140)}`);
const teleStatus = await request('PATCH', `/program-ops/tele-manas/${teleManasId}/status`, doctor, { status: 'REFERRED' });
check('update Tele-MANAS referral', teleStatus.status === 200, `${teleStatus.status}`);
const sickle = await request('POST', '/program-ops/sickle-thal', doctor, { patientId, condition: 'SICKLE_CELL', visitDate: today, hemoglobinGDl: 8.5, transfusionRequired: true, hydroxyurea: true, painCrisis: false });
const sickleId = sickle.json?.data?.id;
check('record sickle cell follow-up', [200, 201].includes(sickle.status) && Boolean(sickleId), `${sickle.status} ${sickle.text.slice(0, 140)}`);
const sickleStatus = await request('PATCH', `/program-ops/sickle-thal/${sickleId}/status`, doctor, { status: 'FOLLOW_UP' });
check('update sickle cell follow-up', sickleStatus.status === 200, `${sickleStatus.status}`);
const progSummary = await request('GET', '/program-ops/summary', nurse);
check('national programs summary', progSummary.status === 200, `${progSummary.status}`);

// 3. AI governance
const model = await request('POST', '/ai-governance/models', admin, { modelCode: `QA-MODEL-${stamp}`, name: 'QA Triage Model', provider: 'Internal', modelType: 'CLASSIFIER', version: '1.0', status: 'SHADOW', dataRegion: 'IN', riskLevel: 'MEDIUM', approvedForClinical: false });
const modelId = model.json?.data?.id;
check('register AI model', [200, 201].includes(model.status) && Boolean(modelId), `${model.status} ${model.text.slice(0, 140)}`);
const modelStatus = await request('PATCH', `/ai-governance/models/${modelId}/status`, admin, { status: 'ACTIVE', approvedForClinical: true });
check('approve AI model', modelStatus.status === 200 && modelStatus.json?.data?.status === 'ACTIVE', `${modelStatus.status} ${modelStatus.text.slice(0, 140)}`);
const evalRow = await request('POST', '/ai-governance/evaluations', admin, { modelId, evalType: 'ACCURACY', datasetReference: 'QA-DS', score: 0.92, threshold: 0.85, status: 'PASS' });
const evalId = evalRow.json?.data?.id;
check('record AI model evaluation', [200, 201].includes(evalRow.status) && Boolean(evalId), `${evalRow.status} ${evalRow.text.slice(0, 140)}`);
const bias = await request('POST', '/ai-governance/bias-checks', admin, { modelId, attribute: 'GENDER', groupName: 'FEMALE', sampleSize: 200, metricValue: 0.91, disparityRatio: 0.98, status: 'ACCEPTABLE' });
check('record AI bias check', [200, 201].includes(bias.status), `${bias.status} ${bias.text.slice(0, 140)}`);
const incident = await request('POST', '/ai-governance/incidents', admin, { modelId, title: 'QA AI incident', incidentType: 'BIAS', severity: 'MEDIUM', description: 'QA incident' });
const incidentId = incident.json?.data?.id;
check('report AI incident', [200, 201].includes(incident.status) && Boolean(incidentId), `${incident.status} ${incident.text.slice(0, 140)}`);
const incidentStatus = await request('PATCH', `/ai-governance/incidents/${incidentId}/status`, admin, { status: 'MITIGATED', resolvedAt: nowIso, notes: 'QA mitigated' });
check('mitigate AI incident', incidentStatus.status === 200 && incidentStatus.json?.data?.status === 'MITIGATED', `${incidentStatus.status}`);
const policy = await request('POST', '/ai-governance/consent-policies', admin, { policyName: `QA Policy ${stamp}`, purpose: 'Clinical documentation', consentRequired: true, phiRedactionRequired: true, retentionDays: 365, status: 'ACTIVE' });
check('create AI consent policy', [200, 201].includes(policy.status), `${policy.status} ${policy.text.slice(0, 140)}`);
const kill = await request('POST', '/ai-governance/kill-switches', admin, { scope: 'MODEL', targetCode: `QA-MODEL-${stamp}`, active: true, reason: 'QA test' });
const killId = kill.json?.data?.id;
check('activate AI kill switch', [200, 201].includes(kill.status) && Boolean(killId), `${kill.status} ${kill.text.slice(0, 140)}`);
const killOff = await request('PATCH', `/ai-governance/kill-switches/${killId}/status`, admin, { active: false, reason: 'QA cleared' });
check('deactivate AI kill switch', killOff.status === 200 && killOff.json?.data?.active === false, `${killOff.status}`);
const cap = await request('POST', '/ai-governance/cost-caps', admin, { periodMonth: '2026-12', costCapInr: 100000, spentInr: 25000, status: 'OK' });
check('create AI cost cap', [200, 201].includes(cap.status), `${cap.status} ${cap.text.slice(0, 140)}`);
const govSummary = await request('GET', '/ai-governance/summary', admin);
check('AI governance summary', govSummary.status === 200, `${govSummary.status}`);

// 4. Quality / audit
const indicator = await request('POST', '/quality-ops/indicators', qms, { indicatorCode: `QA-IND-${stamp}`, indicatorName: 'Door to doctor time', category: 'CLINICAL', targetValue: 30, unit: 'min', frequency: 'MONTHLY', isActive: true });
const indicatorId = indicator.json?.data?.id;
check('create quality indicator', [200, 201].includes(indicator.status) && Boolean(indicatorId), `${indicator.status} ${indicator.text.slice(0, 140)}`);
const indValue = await request('POST', '/quality-ops/values', qms, { indicatorId, period: '2026-12', numerator: 28, denominator: 100, value: 28, status: 'ON_TARGET' });
check('record indicator value', [200, 201].includes(indValue.status), `${indValue.status} ${indValue.text.slice(0, 140)}`);
const audit = await request('POST', '/quality-ops/audits', qms, { auditType: 'CASE_RECORD', auditDate: today, department: 'Internal Medicine', totalCases: 20, compliantCases: 18, compliancePct: 90, findings: 'Minor gaps', recommendations: 'Training', status: 'COMPLETED' });
const auditId = audit.json?.data?.id;
check('create clinical audit', [200, 201].includes(audit.status) && Boolean(auditId), `${audit.status} ${audit.text.slice(0, 140)}`);
const auditStatus = await request('PATCH', `/quality-ops/audits/${auditId}/status`, qms, { status: 'CLOSED' });
check('close clinical audit', auditStatus.status === 200 && auditStatus.json?.data?.status === 'CLOSED', `${auditStatus.status}`);
const capa = await request('POST', '/quality-ops/capa', qms, { sourceType: 'AUDIT', sourceReference: `QA-AUD-${stamp}`, rootCause: 'Documentation gap', correctiveAction: 'Re-train', preventiveAction: 'Checklist', owner: 'QA Lead', dueDate: future });
const capaId = capa.json?.data?.id;
check('create CAPA action', [200, 201].includes(capa.status) && Boolean(capaId), `${capa.status} ${capa.text.slice(0, 140)}`);
const capaStatus = await request('PATCH', `/quality-ops/capa/${capaId}/status`, qms, { status: 'VERIFIED', evidenceReference: `QA-EV-${stamp}` });
check('verify CAPA action', capaStatus.status === 200 && capaStatus.json?.data?.status === 'VERIFIED', `${capaStatus.status}`);
const survey = await request('POST', '/quality-ops/mock-surveys', qms, { standard: 'NABH', surveyDate: today, score: 88, maxScore: 100, status: 'COMPLETED', assessor: 'QA Assessor', findings: 'Minor' });
check('create mock survey', [200, 201].includes(survey.status), `${survey.status} ${survey.text.slice(0, 140)}`);
const safety = await request('POST', '/quality-ops/safety-events', nurse, { patientId, eventType: 'FALL', severity: 'MINOR', description: 'QA fall event', status: 'REPORTED' });
const safetyId = safety.json?.data?.id;
check('report patient safety event', [200, 201].includes(safety.status) && Boolean(safetyId), `${safety.status} ${safety.text.slice(0, 140)}`);
const safetyStatus = await request('PATCH', `/quality-ops/safety-events/${safetyId}/status`, qms, { status: 'UNDER_REVIEW' });
check('review patient safety event', safetyStatus.status === 200, `${safetyStatus.status}`);
const qualSummary = await request('GET', '/quality-ops/summary', qms);
check('quality ops summary', qualSummary.status === 200, `${qualSummary.status}`);

// 5. Security / resilience
const vuln = await request('POST', '/security-ops/vulnerabilities', admin, { scanType: 'VAPT', title: 'QA finding', severity: 'HIGH', asset: 'api', status: 'OPEN', foundAt: nowIso, dueDate: future });
const vulnId = vuln.json?.data?.id;
check('record vulnerability finding', [200, 201].includes(vuln.status) && Boolean(vulnId), `${vuln.status} ${vuln.text.slice(0, 140)}`);
const vulnStatus = await request('PATCH', `/security-ops/vulnerabilities/${vulnId}/status`, admin, { status: 'FIXED', remediation: 'Patched', evidenceReference: `QA-SEC-${stamp}` });
check('fix vulnerability', vulnStatus.status === 200 && vulnStatus.json?.data?.status === 'FIXED', `${vulnStatus.status}`);
const secIncident = await request('POST', '/security-ops/incidents', admin, { title: 'QA security incident', incidentType: 'PHISHING', severity: 'MEDIUM', status: 'OPEN', detectedAt: nowIso });
const secIncidentId = secIncident.json?.data?.id;
check('open security incident', [200, 201].includes(secIncident.status) && Boolean(secIncidentId), `${secIncident.status} ${secIncident.text.slice(0, 140)}`);
const secIncidentStatus = await request('PATCH', `/security-ops/incidents/${secIncidentId}/status`, admin, { status: 'CONTAINED', containedAt: nowIso, notes: 'QA contained' });
check('contain security incident', secIncidentStatus.status === 200 && secIncidentStatus.json?.data?.status === 'CONTAINED', `${secIncidentStatus.status}`);
const accessReview = await request('POST', '/security-ops/access-reviews', admin, { reviewPeriod: '2026-12', scope: 'All privileged roles', reviewer: 'QA Security', status: 'PENDING' });
const accessReviewId = accessReview.json?.data?.id;
check('create access review', [200, 201].includes(accessReview.status) && Boolean(accessReviewId), `${accessReview.status}`);
const accessReviewStatus = await request('PATCH', `/security-ops/access-reviews/${accessReviewId}/status`, admin, { status: 'COMPLETED', findings: 'No excess access', completedAt: nowIso });
check('complete access review', accessReviewStatus.status === 200 && accessReviewStatus.json?.data?.status === 'COMPLETED', `${accessReviewStatus.status}`);
const keyRot = await request('POST', '/security-ops/key-rotations', admin, { keyName: `QA-JWT-${stamp}`, keyType: 'JWT', lastRotatedAt: nowIso, nextRotationDue: future, status: 'CURRENT' });
check('record key rotation', [200, 201].includes(keyRot.status), `${keyRot.status} ${keyRot.text.slice(0, 140)}`);
const drill = await request('POST', '/security-ops/dr-drills', admin, { drillType: 'BACKUP_RESTORE', scheduledDate: today, executedDate: today, rpoMinutes: 5, rtoMinutes: 60, status: 'COMPLETED', findings: 'Restore verified', evidenceReference: `QA-DR-${stamp}` });
const drillId = drill.json?.data?.id;
check('record DR drill', [200, 201].includes(drill.status) && Boolean(drillId), `${drill.status} ${drill.text.slice(0, 140)}`);
const residency = await request('POST', '/security-ops/residency', admin, { region: 'IN-MUMBAI', cloudProvider: 'India Cloud', dataCategories: 'PHI, billing', status: 'COMPLIANT', attestedBy: 'QA DPO', attestedAt: nowIso, validUntil: future, evidenceReference: `QA-RES-${stamp}` });
check('record data residency attestation', [200, 201].includes(residency.status), `${residency.status} ${residency.text.slice(0, 140)}`);
const secSummary = await request('GET', '/security-ops/summary', admin);
check('security ops summary', secSummary.status === 200, `${secSummary.status}`);

// 6. Support services
const asset = await request('POST', '/support-ops/assets', admin, { assetCode: `QA-AST-${stamp}`, name: 'Ventilator', category: 'ICU', manufacturer: 'QA Med', model: 'V1', serialNumber: `QA-SN-${stamp}`, location: 'ICU', status: 'ACTIVE', nextPmDate: future });
const assetId = asset.json?.data?.id;
check('create biomedical asset', [200, 201].includes(asset.status) && Boolean(assetId), `${asset.status} ${asset.text.slice(0, 140)}`);
const workOrder = await request('POST', '/support-ops/work-orders', admin, { assetId, assetName: 'Ventilator', issueType: 'BREAKDOWN', priority: 'HIGH', notes: 'QA breakdown' });
const workOrderId = workOrder.json?.data?.id;
check('create biomedical work order', [200, 201].includes(workOrder.status) && Boolean(workOrderId), `${workOrder.status} ${workOrder.text.slice(0, 140)}`);
const workOrderStatus = await request('PATCH', `/support-ops/work-orders/${workOrderId}/status`, admin, { status: 'RESOLVED', downtimeMinutes: 45, resolutionNotes: 'Replaced sensor' });
check('resolve biomedical work order', workOrderStatus.status === 200 && workOrderStatus.json?.data?.status === 'RESOLVED', `${workOrderStatus.status} ${workOrderStatus.text.slice(0, 140)}`);
const hk = await request('POST', '/support-ops/housekeeping', nurse, { area: 'ICU', taskType: 'DISINFECTION', priority: 'HIGH', status: 'OPEN', scheduledAt: nowIso });
check('create housekeeping task', [200, 201].includes(hk.status), `${hk.status} ${hk.text.slice(0, 140)}`);
const transport = await request('POST', '/support-ops/transport', nurse, { patientId, requestType: 'PATIENT', fromLocation: 'ED', toLocation: 'ICU', priority: 'URGENT' });
const transportId = transport.json?.data?.id;
check('create transport request', [200, 201].includes(transport.status) && Boolean(transportId), `${transport.status} ${transport.text.slice(0, 140)}`);
const transportStatus = await request('PATCH', `/support-ops/transport/${transportId}/status`, nurse, { status: 'COMPLETED', completedAt: nowIso });
check('complete transport request', transportStatus.status === 200 && transportStatus.json?.data?.status === 'COMPLETED', `${transportStatus.status}`);
const mortuary = await request('POST', '/support-ops/mortuary', admin, { bodyTag: `QA-BODY-${stamp}`, receivedAt: nowIso, causeOfDeath: 'Cardiac arrest', policeCase: false, status: 'IN_MORTUARY' });
const mortuaryId = mortuary.json?.data?.id;
check('record mortuary intake', [200, 201].includes(mortuary.status) && Boolean(mortuaryId), `${mortuary.status} ${mortuary.text.slice(0, 140)}`);
const mortuaryStatus = await request('PATCH', `/support-ops/mortuary/${mortuaryId}/status`, admin, { status: 'RELEASED', releasedAt: nowIso });
check('release mortuary body', mortuaryStatus.status === 200 && mortuaryStatus.json?.data?.status === 'RELEASED', `${mortuaryStatus.status}`);
const diet = await request('POST', '/support-ops/diet-orders', nurse, { patientId, dietType: 'DIABETIC', allergies: 'Nuts', status: 'ORDERED' });
check('create kitchen diet order', [200, 201].includes(diet.status), `${diet.status} ${diet.text.slice(0, 140)}`);
const supportSummary = await request('GET', '/support-ops/summary', admin);
check('support ops summary', supportSummary.status === 200, `${supportSummary.status}`);

// Permission scoping
const viewerAccess = await request('POST', '/patient-access/grievances', viewer, { category: 'OTHER', subject: 'denied', description: 'denied' });
check('viewer patient grievance write denied', [401, 403].includes(viewerAccess.status), `${viewerAccess.status}`);
const viewerSec = await request('POST', '/security-ops/vulnerabilities', viewer, { scanType: 'VAPT', title: 'denied', severity: 'LOW' });
check('viewer security write denied', [401, 403].includes(viewerSec.status), `${viewerSec.status}`);

console.log(`\n${passed} passed, ${failed} failed`);
process.exit(failed === 0 ? 0 : 1);
