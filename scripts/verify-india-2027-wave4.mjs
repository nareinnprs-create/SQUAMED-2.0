#!/usr/bin/env node
// Verifies 2026-12-25 India 2027 wave 4 modules end to end:
// OT/anesthesia/CSSD, dialysis, oncology, AI clinical copilot, MRD/consent, licensing/inspection.
// Mutates demo data; reset the hosted demo DB afterwards.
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

// 1. OT / anesthesia / CSSD
const checklist = await request('POST', '/ot-ops/checklists', doctor, {
  patientId,
  checklistItems: [{ item: 'Consent signed', done: true }, { item: 'NPO confirmed', done: true }],
  notes: `QA preop ${stamp}`,
});
const checklistId = checklist.json?.data?.id;
check('create pre-op checklist', [200, 201].includes(checklist.status) && Boolean(checklistId), `${checklist.status} ${checklist.text.slice(0, 140)}`);
const completeChecklist = await request('PATCH', `/ot-ops/checklists/${checklistId}/complete`, doctor, {});
check('complete pre-op checklist', completeChecklist.status === 200 && completeChecklist.json?.data?.status === 'COMPLETED', `${completeChecklist.status} ${completeChecklist.text.slice(0, 140)}`);
const anesthesia = await request('POST', '/ot-ops/anesthesia', doctor, {
  patientId,
  anesthesiaType: 'GENERAL',
  asaGrade: 'ASA_II',
  preopHr: 78,
  preopBpSys: 120,
  preopBpDia: 80,
  inductionAgents: ['Propofol', 'Fentanyl'],
  airway: 'ETT',
  startedAt: nowIso,
});
const anesthesiaId = anesthesia.json?.data?.id;
check('create anesthesia record', [200, 201].includes(anesthesia.status) && Boolean(anesthesiaId), `${anesthesia.status} ${anesthesia.text.slice(0, 140)}`);
const anesthesiaStatus = await request('PATCH', `/ot-ops/anesthesia/${anesthesiaId}/status`, doctor, { status: 'COMPLETED' });
check('complete anesthesia record', anesthesiaStatus.status === 200 && anesthesiaStatus.json?.data?.status === 'COMPLETED', `${anesthesiaStatus.status} ${anesthesiaStatus.text.slice(0, 140)}`);
const implant = await request('POST', '/ot-ops/implants', doctor, {
  patientId,
  encounterId: patientId,
  itemCode: 'IMPL-001',
  itemName: 'Orthopaedic implant',
  batchNumber: `QA-IMP-${stamp}`,
  serialNumber: `QA-SER-${stamp}`,
  quantity: 1,
  unitPriceInr: 15000,
  gstRate: 12,
  usedAt: nowIso,
});
const implantId = implant.json?.data?.id;
check('add OT implant', [200, 201].includes(implant.status) && Boolean(implantId), `${implant.status} ${implant.text.slice(0, 140)}`);
const billImplant = await request('POST', `/ot-ops/implants/${implantId}/bill`, doctor);
check('bill OT implant', billImplant.status === 200 && billImplant.json?.data?.billed === true && Boolean(billImplant.json?.data?.chargeId), `${billImplant.status} ${billImplant.text.slice(0, 140)}`);
const recovery = await request('POST', '/ot-ops/recovery', nurse, {
  patientId,
  aldreteScore: 9,
  bpSystolic: 118,
  bpDiastolic: 76,
  heartRate: 82,
  spo2: 98,
  painScore: 2,
  admittedAt: nowIso,
});
const recoveryId = recovery.json?.data?.id;
check('create recovery record', [200, 201].includes(recovery.status) && Boolean(recoveryId), `${recovery.status} ${recovery.text.slice(0, 140)}`);
const recoveryStatus = await request('PATCH', `/ot-ops/recovery/${recoveryId}/status`, nurse, { status: 'DISCHARGED' });
check('discharge recovery', recoveryStatus.status === 200 && recoveryStatus.json?.data?.status === 'DISCHARGED', `${recoveryStatus.status} ${recoveryStatus.text.slice(0, 140)}`);
const cssd = await request('POST', '/ot-ops/cssd', nurse, {
  cycleNumber: `QA-CSSD-${stamp}`,
  loadType: 'INSTRUMENTS',
  items: [{ set: 'Laparotomy set', qty: 1 }],
  sterilizer: 'Autoclave 1',
  cycleStartedAt: nowIso,
  biologicalIndicator: 'PASS',
});
const cssdId = cssd.json?.data?.id;
check('create CSSD cycle', [200, 201].includes(cssd.status) && Boolean(cssdId), `${cssd.status} ${cssd.text.slice(0, 140)}`);
const cssdRelease = await request('PATCH', `/ot-ops/cssd/${cssdId}/status`, nurse, { status: 'RELEASED' });
check('release CSSD cycle', cssdRelease.status === 200 && cssdRelease.json?.data?.status === 'RELEASED', `${cssdRelease.status} ${cssdRelease.text.slice(0, 140)}`);
const otSummary = await request('GET', '/ot-ops/summary', doctor);
check('OT ops summary', otSummary.status === 200, `${otSummary.status}`);

// 2. Dialysis
const dialysisSession = await request('POST', '/dialysis-ops/sessions', doctor, {
  patientId,
  sessionDate: today,
  shift: 'MORNING',
  preWeightKg: 62.5,
  preBpSys: 150,
  preBpDia: 90,
  ufGoalMl: 2500,
  bloodFlowMlMin: 300,
  dialysateFlowMlMin: 500,
  durationMin: 240,
  accessType: 'AV_FISTULA',
  dialyzerReuseCount: 2,
});
const dialysisSessionId = dialysisSession.json?.data?.id;
check('create dialysis session', [200, 201].includes(dialysisSession.status) && Boolean(dialysisSessionId), `${dialysisSession.status} ${dialysisSession.text.slice(0, 140)}`);
const dialysisComplete = await request('PATCH', `/dialysis-ops/sessions/${dialysisSessionId}/status`, doctor, { status: 'COMPLETED', postWeightKg: 60.2, ufAchievedMl: 2300 });
check('complete dialysis session', dialysisComplete.status === 200 && dialysisComplete.json?.data?.status === 'COMPLETED', `${dialysisComplete.status} ${dialysisComplete.text.slice(0, 140)}`);
const dialysisPrescription = await request('POST', '/dialysis-ops/prescriptions', doctor, {
  patientId,
  dryWeightKg: 60,
  dialysatePotassium: 2,
  dialysateCalcium: 1.5,
  dialysateBicarbonate: 32,
  bloodFlowMlMin: 300,
  durationMin: 240,
  dialyzerType: 'F6',
  targetUfMl: 2500,
});
check('create dialysis prescription', [200, 201].includes(dialysisPrescription.status), `${dialysisPrescription.status} ${dialysisPrescription.text.slice(0, 140)}`);
const water = await request('POST', '/dialysis-ops/water-quality', nurse, {
  testDate: today,
  samplePoint: 'RO outlet',
  totalChlorineMgL: 0.1,
  hardnessMgL: 20,
  bacterialCfuMl: 10,
  endotoxinEuMl: 0.05,
  status: 'PASS',
});
check('record water quality test', [200, 201].includes(water.status), `${water.status} ${water.text.slice(0, 140)}`);
const access = await request('POST', '/dialysis-ops/access', doctor, {
  patientId,
  accessType: 'AV_FISTULA',
  site: 'Left forearm',
  createdDate: today,
  status: 'ACTIVE',
  lastCannulationDate: today,
});
const accessId = access.json?.data?.id;
check('create dialysis access', [200, 201].includes(access.status) && Boolean(accessId), `${access.status} ${access.text.slice(0, 140)}`);
const lab = await request('POST', '/dialysis-ops/labs', doctor, {
  patientId,
  sessionId: dialysisSessionId,
  testDate: today,
  hemoglobinGDl: 10.2,
  potassiumMeqL: 4.8,
  creatinineMgDl: 6.1,
  ureaMgDl: 90,
  albuminGDl: 3.5,
  calciumMgDl: 9.0,
  phosphorusMgDl: 5.1,
  pthPgMl: 250,
});
check('record dialysis lab', [200, 201].includes(lab.status), `${lab.status} ${lab.text.slice(0, 140)}`);
const dialSummary = await request('GET', '/dialysis-ops/summary', doctor);
check('dialysis summary', dialSummary.status === 200, `${dialSummary.status}`);

// 3. Oncology
const protocols = await request('GET', '/oncology-ops/protocols', doctor);
check('oncology protocols', protocols.status === 200 && (protocols.json?.data?.length ?? 0) >= 8, `HTTP ${protocols.status}`);
const cycle = await request('POST', '/oncology-ops/cycles', doctor, {
  patientId,
  protocolCode: 'FOLFOX',
  cycleNumber: 1,
  plannedDate: today,
  bsa: 1.65,
  premedicationGiven: true,
});
const cycleId = cycle.json?.data?.id;
check('create chemo cycle', [200, 201].includes(cycle.status) && Boolean(cycleId), `${cycle.status} ${cycle.text.slice(0, 140)}`);
const cycleStatus = await request('PATCH', `/oncology-ops/cycles/${cycleId}/status`, doctor, { status: 'ADMINISTERED', administeredDate: today });
check('administer chemo cycle', cycleStatus.status === 200 && cycleStatus.json?.data?.status === 'ADMINISTERED', `${cycleStatus.status} ${cycleStatus.text.slice(0, 140)}`);
const extravasation = await request('POST', '/oncology-ops/extravasations', doctor, {
  patientId,
  chemoCycleId: cycleId,
  drugName: 'Oxaliplatin',
  site: 'Right forearm',
  severity: 'MILD',
  symptoms: 'Local pain',
  antidoteGiven: false,
  actionTaken: 'Cold compress',
});
const extravasationId = extravasation.json?.data?.id;
check('report extravasation', [200, 201].includes(extravasation.status) && Boolean(extravasationId), `${extravasation.status} ${extravasation.text.slice(0, 140)}`);
const extravasationClose = await request('PATCH', `/oncology-ops/extravasations/${extravasationId}/close`, doctor, {});
check('close extravasation', extravasationClose.status === 200 && extravasationClose.json?.data?.status === 'CLOSED', `${extravasationClose.status} ${extravasationClose.text.slice(0, 140)}`);
const tumorBoard = await request('POST', '/oncology-ops/tumor-boards', doctor, {
  patientId,
  meetingDate: today,
  diagnosis: 'Colon cancer',
  staging: 'Stage III',
  attendees: 'Medical oncologist, surgeon',
  recommendation: 'Adjuvant chemotherapy',
});
const tumorBoardId = tumorBoard.json?.data?.id;
check('create tumour board', [200, 201].includes(tumorBoard.status) && Boolean(tumorBoardId), `${tumorBoard.status} ${tumorBoard.text.slice(0, 140)}`);
const tumorBoardStatus = await request('PATCH', `/oncology-ops/tumor-boards/${tumorBoardId}/status`, doctor, { status: 'COMPLETED', decision: 'Proceed with FOLFOX' });
check('complete tumour board', tumorBoardStatus.status === 200 && tumorBoardStatus.json?.data?.status === 'COMPLETED', `${tumorBoardStatus.status} ${tumorBoardStatus.text.slice(0, 140)}`);
const registry = await request('POST', '/oncology-ops/registry', doctor, {
  patientId,
  registryType: 'HBCR',
  cancerSite: 'Colon',
  icdCode: 'C18.9',
  histology: 'Adenocarcinoma',
  stage: 'Stage III',
  diagnosisDate: today,
  treatmentStatus: 'ON_TREATMENT',
  followUpDate: future,
});
const registryId = registry.json?.data?.id;
check('create cancer registry case', [200, 201].includes(registry.status) && Boolean(registryId), `${registry.status} ${registry.text.slice(0, 140)}`);
const notifyRegistry = await request('POST', `/oncology-ops/registry/${registryId}/notify`, doctor);
check('notify cancer registry', notifyRegistry.status === 200 && notifyRegistry.json?.data?.notified === true, `${notifyRegistry.status} ${notifyRegistry.text.slice(0, 140)}`);
const palliative = await request('POST', '/oncology-ops/palliative', doctor, { patientId, visitDate: today, painScore: 4, symptoms: 'Mild pain', performanceStatus: 'ECOG_1', plan: 'Continue analgesia' });
check('record palliative visit', [200, 201].includes(palliative.status), `${palliative.status} ${palliative.text.slice(0, 140)}`);
const oncoSummary = await request('GET', '/oncology-ops/summary', doctor);
check('oncology summary', oncoSummary.status === 200, `${oncoSummary.status}`);

// 4. AI clinical copilot
const aiGenerate = await request('POST', '/ai-clinical/drafts/generate', doctor, {
  draftType: 'AMBIENT_NOTE',
  patientId,
  sourceText: `Patient Ramesh, Aadhaar 1234 5678 9012, mobile 9876543210, presents with fever and cough for 3 days. BP 120/80, HR 88.`,
});
const aiDraftId = aiGenerate.json?.data?.id;
check('generate AI clinical draft', [200, 201].includes(aiGenerate.status) && Boolean(aiDraftId), `${aiGenerate.status} ${aiGenerate.text.slice(0, 140)}`);
const aiOutputText = JSON.stringify(aiGenerate.json?.data ?? {});
check('PHI redacted in AI draft', !aiOutputText.includes('1234 5678 9012') && !aiOutputText.includes('9876543210'), 'PHI still present');
const aiEdit = await request('PATCH', `/ai-clinical/drafts/${aiDraftId}/edit`, doctor, { output: { subjective: 'Edited note', objective: 'Vitals stable', assessment: 'Viral URI', plan: 'Symptomatic care', disclaimer: 'Draft requires clinician review' }, notes: 'QA edit' });
check('edit AI draft', aiEdit.status === 200 && aiEdit.json?.data?.status === 'DRAFT', `${aiEdit.status} ${aiEdit.text.slice(0, 140)}`);
const aiApprove = await request('POST', `/ai-clinical/drafts/${aiDraftId}/approve`, doctor, { notes: 'QA approved' });
check('approve AI draft', aiApprove.status === 200 && aiApprove.json?.data?.status === 'APPROVED', `${aiApprove.status} ${aiApprove.text.slice(0, 140)}`);
const aiEval = await request('POST', '/ai-clinical/evaluations', admin, {
  modelName: 'rules-engine-v1',
  taskType: 'AMBIENT_NOTE',
  datasetReference: 'QA-DATASET-1',
  accuracy: 0.91,
  precisionScore: 0.9,
  recallScore: 0.88,
  f1Score: 0.89,
  sampleSize: 100,
  status: 'PASS',
});
check('record AI evaluation', [200, 201].includes(aiEval.status), `${aiEval.status} ${aiEval.text.slice(0, 140)}`);
const aiAudit = await request('GET', `/ai-clinical/audit?draftId=${aiDraftId}`, doctor);
check('AI audit trail', aiAudit.status === 200 && (aiAudit.json?.data?.length ?? 0) >= 3, `${aiAudit.status}`);
const aiSummary = await request('GET', '/ai-clinical/summary', doctor);
check('AI clinical summary', aiSummary.status === 200, `${aiSummary.status}`);

// 5. MRD / consent / medico-legal
const chart = await request('POST', '/mrd-ops/charts', qms ?? admin, { patientId, mrNumber: `QA-MR-${stamp}`, location: 'MRD Rack A', receivedAt: nowIso, notes: 'QA chart' });
const chartId = chart.json?.data?.id;
check('create medical record chart', [200, 201].includes(chart.status) && Boolean(chartId), `${chart.status} ${chart.text.slice(0, 140)}`);
const chartStatus = await request('PATCH', `/mrd-ops/charts/${chartId}/status`, qms ?? admin, { status: 'ARCHIVED' });
check('archive chart', chartStatus.status === 200 && chartStatus.json?.data?.status === 'ARCHIVED', `${chartStatus.status} ${chartStatus.text.slice(0, 140)}`);
const release = await request('POST', '/mrd-ops/releases', qms ?? admin, { patientId, chartId, requesterName: 'QA Relative', requesterRelation: 'SPOUSE', purpose: 'Treatment continuation', copies: 1, feeInr: 100 });
const releaseId = release.json?.data?.id;
check('create record release request', [200, 201].includes(release.status) && Boolean(releaseId), `${release.status} ${release.text.slice(0, 140)}`);
const releaseApprove = await request('PATCH', `/mrd-ops/releases/${releaseId}/status`, admin, { status: 'APPROVED' });
check('approve record release', releaseApprove.status === 200 && releaseApprove.json?.data?.status === 'APPROVED', `${releaseApprove.status} ${releaseApprove.text.slice(0, 140)}`);
const releaseDone = await request('PATCH', `/mrd-ops/releases/${releaseId}/status`, admin, { status: 'RELEASED' });
check('release record', releaseDone.status === 200 && releaseDone.json?.data?.status === 'RELEASED', `${releaseDone.status} ${releaseDone.text.slice(0, 140)}`);
const cert = await request('POST', '/mrd-ops/certificates', doctor, { patientId, certificateType: 'FITNESS', certificateNumber: `QA-CERT-${stamp}`, issuedAt: nowIso, validFrom: today, validTo: future, content: 'Fit to resume duty' });
const certId = cert.json?.data?.id;
check('issue medical certificate', [200, 201].includes(cert.status) && Boolean(certId), `${cert.status} ${cert.text.slice(0, 140)}`);
const summons = await request('POST', '/mrd-ops/court-summons', qms ?? admin, { patientId, chartId, caseNumber: `QA-CASE-${stamp}`, courtName: 'District Court', receivedDate: today, dueDate: future });
const summonsId = summons.json?.data?.id;
check('record court summons', [200, 201].includes(summons.status) && Boolean(summonsId), `${summons.status} ${summons.text.slice(0, 140)}`);
const summonsStatus = await request('PATCH', `/mrd-ops/court-summons/${summonsId}/status`, qms ?? admin, { status: 'SUBMITTED' });
check('submit court summons', summonsStatus.status === 200 && summonsStatus.json?.data?.status === 'SUBMITTED', `${summonsStatus.status} ${summonsStatus.text.slice(0, 140)}`);
const consent = await request('POST', '/mrd-ops/consents', doctor, { patientId, consentType: 'PROCEDURE', languageCode: 'hi', consentedBy: 'QA Patient', witnessName: 'QA Witness', evidenceType: 'OTP', evidenceReference: `QA-OTP-${stamp}` });
const consentId = consent.json?.data?.id;
check('create consent record', [200, 201].includes(consent.status) && Boolean(consentId), `${consent.status} ${consent.text.slice(0, 140)}`);
const consentSign = await request('PATCH', `/mrd-ops/consents/${consentId}/sign`, doctor, { consentedBy: 'QA Patient', witnessName: 'QA Witness', evidenceType: 'OTP', evidenceReference: `QA-OTP-${stamp}` });
check('sign consent', consentSign.status === 200 && consentSign.json?.data?.status === 'SIGNED', `${consentSign.status} ${consentSign.text.slice(0, 140)}`);
const consentWithdraw = await request('PATCH', `/mrd-ops/consents/${consentId}/withdraw`, doctor, {});
check('withdraw consent', consentWithdraw.status === 200 && consentWithdraw.json?.data?.status === 'WITHDRAWN', `${consentWithdraw.status} ${consentWithdraw.text.slice(0, 140)}`);
const mrdSummary = await request('GET', '/mrd-ops/summary', qms ?? admin);
check('MRD summary', mrdSummary.status === 200, `${mrdSummary.status}`);

// 6. Licensing / inspection
const licence = await request('POST', '/licence-ops/licences', qms ?? admin, { licenceType: 'CLINICAL_ESTABLISHMENT', licenceNumber: `QA-LIC-${stamp}`, issuingAuthority: 'State Health Authority', validFrom: today, validUntil: future });
const licenceId = licence.json?.data?.id;
check('create hospital licence', [200, 201].includes(licence.status) && Boolean(licenceId), `${licence.status} ${licence.text.slice(0, 140)}`);
const verifyLicence = await request('PATCH', `/licence-ops/licences/${licenceId}/verify`, qms ?? admin);
check('verify hospital licence', verifyLicence.status === 200 && verifyLicence.json?.data?.status === 'VALID', `${verifyLicence.status} ${verifyLicence.text.slice(0, 140)}`);
const inspection = await request('POST', '/licence-ops/inspections', qms ?? admin, { inspectionType: 'NABH', scheduledDate: today, conductedDate: today, inspectorName: 'QA Inspector', status: 'COMPLETED', score: 92, findings: 'Minor documentation gaps' });
const inspectionId = inspection.json?.data?.id;
check('create inspection record', [200, 201].includes(inspection.status) && Boolean(inspectionId), `${inspection.status} ${inspection.text.slice(0, 140)}`);
const action = await request('POST', '/licence-ops/actions', qms ?? admin, { inspectionId, finding: 'Consent form missing witness', severity: 'MEDIUM', correctiveAction: 'Update consent workflow', dueDate: future });
const actionId = action.json?.data?.id;
check('create corrective action', [200, 201].includes(action.status) && Boolean(actionId), `${action.status} ${action.text.slice(0, 140)}`);
const actionStatus = await request('PATCH', `/licence-ops/actions/${actionId}/status`, qms ?? admin, { status: 'CLOSED', evidenceReference: `QA-EVID-${stamp}` });
check('close corrective action', actionStatus.status === 200 && actionStatus.json?.data?.status === 'CLOSED', `${actionStatus.status} ${actionStatus.text.slice(0, 140)}`);
const evidence = await request('POST', '/licence-ops/evidence', qms ?? admin, { licenceId, evidenceType: 'LICENCE_COPY', title: 'Clinical Establishment Licence', fileReference: `QA-FILE-${stamp}`, validUntil: future });
check('upload compliance evidence', [200, 201].includes(evidence.status), `${evidence.status} ${evidence.text.slice(0, 140)}`);
const licenceSummary = await request('GET', '/licence-ops/summary', qms ?? admin);
check('licensing summary', licenceSummary.status === 200, `${licenceSummary.status}`);

// Permission scoping
const viewerAi = await request('POST', '/ai-clinical/drafts/generate', viewer, { draftType: 'AMBIENT_NOTE', patientId, sourceText: 'denied' });
check('viewer AI generate denied', [401, 403].includes(viewerAi.status), `${viewerAi.status}`);
const viewerLicence = await request('POST', '/licence-ops/licences', viewer, { licenceType: 'FIRE', licenceNumber: 'X' });
check('viewer licence write denied', [401, 403].includes(viewerLicence.status), `${viewerLicence.status}`);

console.log(`\n${passed} passed, ${failed} failed`);
process.exit(failed === 0 ? 0 : 1);
