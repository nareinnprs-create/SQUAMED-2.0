#!/usr/bin/env node
// Verifies 2026-12-26 India 2027 wave 9 modules end to end (V369-V382).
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
  let response;
  for (let attempt = 0; attempt < 3; attempt += 1) {
    try {
      response = await fetch(`${API}${path}`, {
        method,
        headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
        body: body === undefined ? undefined : JSON.stringify(body),
        signal: AbortSignal.timeout(120_000),
      });
      break;
    } catch (err) {
      if (attempt === 2) throw err;
      await new Promise((resolve) => setTimeout(resolve, 1500));
    }
  }
  const text = await response.text().catch(() => '');
  let json = null;
  try {
    json = text ? JSON.parse(text) : null;
  } catch {
    json = null;
  }
  return { status: response.status, json, text };
}

async function loginSession(username, password = PASSWORD) {
  const response = await request('POST', '/auth/login', null, { username, password });
  return { token: response.json?.data?.accessToken ?? null, userId: response.json?.data?.userId ?? null };
}

let adminSession = await loginSession('hospital.admin@demo.squamed.local');
if (!adminSession.token) adminSession = await loginSession('admin@squamed.local', 'Admin@12345');
const admin = adminSession.token;
const viewerSession = await loginSession('viewer@demo.squamed.local');
const viewer = viewerSession.token;
check('admin login', Boolean(admin));
check('viewer login', Boolean(viewer));
if (!admin || !viewer) {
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
const nowIso = new Date().toISOString();
const futureIso = new Date(stamp + 7 * 86400000).toISOString();
const today = nowIso.slice(0, 10);
const future = futureIso.slice(0, 10);
const actor = adminSession.userId;
const hospitalId = 'd0000000-0000-4000-8000-000000000001';

async function createCheck(name, path, body) {
  const r = await request('POST', path, admin, body);
  const id = r.json?.data?.id;
  check(name, [200, 201].includes(r.status) && Boolean(id), `${r.status} ${r.text.slice(0, 160)}`);
  return id;
}
async function patchCheck(name, path, body, expectedStatus) {
  const r = await request('PATCH', path, admin, body);
  const ok = r.status === 200 && (!expectedStatus || r.json?.data?.status === expectedStatus);
  check(name, ok, `${r.status} ${r.text.slice(0, 160)}`);
  return r;
}
async function summaryCheck(name, path) {
  const r = await request('GET', path, admin);
  check(name, r.status === 200 && r.json?.data != null, `${r.status} ${r.text.slice(0, 120)}`);
}
async function listCheck(name, path) {
  const r = await request('GET', path, admin);
  check(name, r.status === 200 && Array.isArray(r.json?.data), `${r.status} ${r.text.slice(0, 120)}`);
}

// 1. Clinical chart
const noteId = await createCheck('create chart note', '/clinical-chart/notes', { patientId, noteType: 'PROGRESS', specialty: 'Internal Medicine', content: 'QA note', languageCode: 'en' });
await patchCheck('sign chart note', `/clinical-chart/notes/${noteId}/status`, { status: 'SIGNED', signedBy: actor }, 'SIGNED');
const cOrderId = await createCheck('create chart order', '/clinical-chart/orders', { patientId, orderType: 'LAB', itemName: 'CBC', details: 'Routine', priority: 'ROUTINE', orderedBy: actor });
await patchCheck('acknowledge chart order', `/clinical-chart/orders/${cOrderId}/status`, { status: 'ACKNOWLEDGED' }, 'ACKNOWLEDGED');
const alertId = await createCheck('raise patient alert', '/clinical-chart/alerts', { patientId, alertType: 'ALLERGY', severity: 'HIGH', description: 'Penicillin allergy' });
await patchCheck('resolve patient alert', `/clinical-chart/alerts/${alertId}/status`, { status: 'RESOLVED' }, 'RESOLVED');
await createCheck('add care team member', '/clinical-chart/care-team', { patientId, staffId: actor, staffName: 'QA Doctor', roleCode: 'DOCTOR', specialty: 'Internal Medicine' });
await createCheck('add chart document', '/clinical-chart/documents', { patientId, documentType: 'DISCHARGE', title: 'Discharge summary', referenceRef: `DOC-${stamp}`, languageCode: 'hi' });
const chkId = await createCheck('add discharge checklist item', '/clinical-chart/discharge-checklist', { patientId, itemName: 'TTO explained' });
await patchCheck('complete discharge checklist item', `/clinical-chart/discharge-checklist/${chkId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
const letId = await createCheck('create referral letter', '/clinical-chart/referral-letters', { patientId, referredTo: 'Cardiology', reason: 'Chest pain', languageCode: 'en' });
await patchCheck('approve referral letter', `/clinical-chart/referral-letters/${letId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
await listCheck('patient chart timeline', `/clinical-chart/patient/${patientId}/timeline`);
await summaryCheck('clinical chart summary', '/clinical-chart/summary');

// 2. Clinical pathways
const pwId = await createCheck('create pathway', '/clinical-path/pathways', { pathwayCode: `QA-PW-${stamp}`, name: 'QA Sepsis Pathway', specialty: 'Critical Care', version: '1.0' });
await patchCheck('approve pathway', `/clinical-path/pathways/${pwId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const psId = await createCheck('add pathway step', '/clinical-path/pathway-steps', { pathwayId: pwId, stepOrder: 1, stepName: 'Lactate', description: 'Draw lactate' });
await patchCheck('inactivate pathway step', `/clinical-path/pathway-steps/${psId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const osId = await createCheck('create order set', '/clinical-path/order-sets', { code: `QA-OS-${stamp}`, name: 'QA Order Set', specialty: 'Internal Medicine' });
await patchCheck('activate order set', `/clinical-path/order-sets/${osId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
await createCheck('add order set line', '/clinical-path/order-set-lines', { orderSetTemplateId: osId, orderType: 'DRUG', itemName: 'Paracetamol', dose: '500mg', route: 'Oral', frequency: 'TDS' });
const cdsId = await createCheck('create CDS rule', '/clinical-path/cds-rules', { ruleCode: `QA-CDS-${stamp}`, name: 'Renal dose check', triggerType: 'ORDER', conditionSummary: 'eGFR < 30', actionSummary: 'Reduce dose', severity: 'HIGH' });
await patchCheck('activate CDS rule', `/clinical-path/cds-rules/${cdsId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const ovId = await createCheck('log CDS override', '/clinical-path/cds-overrides', { patientId, cdsRuleId: cdsId, overrideReason: 'Clinical judgement' });
await patchCheck('review CDS override', `/clinical-path/cds-overrides/${ovId}/status`, { status: 'REVIEWED' }, 'REVIEWED');
const scId = await createCheck('create safety case', '/clinical-path/safety-cases', { caseCode: `QA-SC-${stamp}`, title: 'QA Safety Case', hazardSummary: 'Medication error', mitigation: 'BCMA' });
await patchCheck('approve safety case', `/clinical-path/safety-cases/${scId}/status`, { status: 'APPROVED' }, 'APPROVED');
const hzId = await createCheck('log hazard', '/clinical-path/hazards', { hazardCode: `QA-HZ-${stamp}`, description: 'Wrong patient', severity: 'HIGH', likelihood: 'MEDIUM', riskScore: 12, owner: 'QA Lead' });
await patchCheck('mitigate hazard', `/clinical-path/hazards/${hzId}/status`, { status: 'MITIGATED' }, 'MITIGATED');
const pmsId = await createCheck('create PMS record', '/clinical-path/pms', { productOrModule: 'CPOE', period: '2026-12', adverseEvents: 0 });
await patchCheck('submit PMS record', `/clinical-path/pms/${pmsId}/status`, { status: 'SUBMITTED' }, 'SUBMITTED');
const ntId = await createCheck('create note template', '/clinical-path/note-templates', { templateCode: `QA-NT-${stamp}`, name: 'Progress note', specialty: 'Internal Medicine', languageCode: 'en' });
await patchCheck('activate note template', `/clinical-path/note-templates/${ntId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
await summaryCheck('clinical path summary', '/clinical-path/summary');

// 3. Specialty clinics
const svId = await createCheck('record specialty visit', '/specialty-clinics/visits', { patientId, specialtyCode: 'cardiology', visitDate: today, chiefComplaint: 'Chest pain', structuredNotes: 'ECG normal', assessment: 'Stable', plan: 'Follow-up', followUpDate: future });
await patchCheck('complete specialty visit', `/specialty-clinics/visits/${svId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
const scScoreId = await createCheck('record specialty score', '/specialty-clinics/scores', { patientId, specialtyCode: 'cardiology', scoreType: 'CHA2DS2_VASC', scoreValue: 3, riskLevel: 'HIGH', recordedBy: actor });
await patchCheck('review specialty score', `/specialty-clinics/scores/${scScoreId}/status`, { status: 'REVIEWED' }, 'REVIEWED');
const scrId = await createCheck('record specialty screening', '/specialty-clinics/screenings', { patientId, specialtyCode: 'ophthalmology', screeningType: 'VISION', result: '6/9', status: 'SCREENED' });
await patchCheck('refer specialty screening', `/specialty-clinics/screenings/${scrId}/status`, { status: 'REFERRED' }, 'REFERRED');
const procId = await createCheck('plan specialty procedure', '/specialty-clinics/procedures', { patientId, specialtyCode: 'cardiology', procedureName: 'Echocardiogram', procedureDate: today, performedBy: actor });
await patchCheck('complete specialty procedure', `/specialty-clinics/procedures/${procId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
const fuId = await createCheck('plan specialty follow-up', '/specialty-clinics/followups', { patientId, specialtyCode: 'cardiology', dueDate: future, notes: 'Review' });
await patchCheck('complete specialty follow-up', `/specialty-clinics/followups/${fuId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
const regId = await createCheck('enroll specialty registry', '/specialty-clinics/registry', { specialtyCode: 'cardiology', registryCode: 'STEMI', patientId, enrolledOn: today });
await patchCheck('follow up specialty registry', `/specialty-clinics/registry/${regId}/status`, { status: 'FOLLOW_UP' }, 'FOLLOW_UP');
await listCheck('list specialty clinic pages', '/specialty-clinics/pages');
await summaryCheck('specialty clinics summary', '/specialty-clinics/summary');

// 4. Consent center
const ctId = await createCheck('create consent template', '/consent-center/templates', { templateCode: `QA-CT-${stamp}`, title: 'QA Consent', procedureOrPurpose: 'CT scan', languageCode: 'en', body: 'I consent', version: '1.0' });
await patchCheck('activate consent template', `/consent-center/templates/${ctId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const consId = await createCheck('create consent record', '/consent-center/consents', { patientId, templateId: ctId, consentType: 'PROCEDURE', languageCode: 'hi', signedBy: 'QA Patient', relationship: 'SELF', witnessName: 'QA Witness' });
await patchCheck('sign consent record', `/consent-center/consents/${consId}/status`, { status: 'SIGNED', signedBy: 'QA Patient', relationship: 'SELF', witnessName: 'QA Witness', signedAt: nowIso }, 'SIGNED');
const evId = await createCheck('capture consent evidence', '/consent-center/evidence', { consentId: consId, evidenceType: 'OTP', evidenceRef: `EV-${stamp}`, otpCode: '123456', capturedAt: nowIso });
await patchCheck('verify consent evidence', `/consent-center/evidence/${evId}/status`, { status: 'VERIFIED' }, 'VERIFIED');
const wdId = await createCheck('request consent withdrawal', '/consent-center/withdrawals', { consentId: consId, patientId, reason: 'Changed mind' });
await patchCheck('process consent withdrawal', `/consent-center/withdrawals/${wdId}/status`, { status: 'PROCESSED', processedBy: actor, processedAt: nowIso }, 'PROCESSED');
const reqId = await createCheck('create consent requirement', '/consent-center/requirements', { procedureOrPurpose: 'CT scan', consentType: 'PROCEDURE', templateCode: 'QA-CT', mandatory: true });
await patchCheck('deactivate consent requirement', `/consent-center/requirements/${reqId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
await listCheck('consent audit', '/consent-center/audit');
await summaryCheck('consent center summary', '/consent-center/summary');

// 5. Emergency protocols
const epId = await createCheck('start emergency protocol', '/emergency-protocols/cases', { patientId, protocolCode: 'SNAKE_BITE', severity: 'HIGH', startedAt: nowIso });
await patchCheck('close emergency protocol', `/emergency-protocols/cases/${epId}/status`, { status: 'CLOSED', severity: 'HIGH' }, 'CLOSED');
const stepId = await createCheck('log protocol step', '/emergency-protocols/steps', { protocolCaseId: epId, stepCode: 'ASV', stepName: 'Give ASV', performedBy: actor, notes: 'Given' });
await patchCheck('complete protocol step', `/emergency-protocols/steps/${stepId}/status`, { status: 'COMPLETED', performedBy: actor, notes: 'Done' }, 'COMPLETED');
const avId = await createCheck('record antivenom', '/emergency-protocols/antivenom', { protocolCaseId: epId, patientId, productType: 'ASV', dose: '10 vials', batchNo: `B-${stamp}`, administeredBy: actor, administeredAt: nowIso });
await patchCheck('mark antivenom given', `/emergency-protocols/antivenom/${avId}/status`, { status: 'GIVEN' }, 'GIVEN');
const triId = await createCheck('triage ESI', '/emergency-protocols/triage', { patientId, esiLevel: 2, chiefComplaint: 'Snake bite', triagedBy: actor, triagedAt: nowIso });
await patchCheck('update ESI triage', `/emergency-protocols/triage/${triId}/status`, { status: 'IN_TREATMENT' }, 'IN_TREATMENT');
const obsId = await createCheck('record ED observation', '/emergency-protocols/observations', { patientId, protocolCaseId: epId, vitalsSummary: 'BP 110/70', gcs: 15, recordedAt: nowIso });
await patchCheck('admit ED observation', `/emergency-protocols/observations/${obsId}/status`, { status: 'ADMITTED', gcs: 15, vitalsSummary: 'Stable' }, 'ADMITTED');
const disId = await createCheck('activate disaster', '/emergency-protocols/disasters', { activationCode: `QA-DIS-${stamp}`, incidentType: 'MASS_CASUALTY', declaredBy: actor, declaredAt: nowIso });
await patchCheck('deactivate disaster', `/emergency-protocols/disasters/${disId}/status`, { status: 'DEACTIVATED' }, 'DEACTIVATED');
const mlcId = await createCheck('register MLC', '/emergency-protocols/mlc', { patientId, mlcNo: `MLC-${stamp}`, policeStation: 'QA PS', firNo: `FIR-${stamp}`, injuryType: 'BITE', reportedAt: nowIso });
await patchCheck('report MLC', `/emergency-protocols/mlc/${mlcId}/status`, { status: 'REPORTED', policeStation: 'QA PS', firNo: `FIR-${stamp}`, reportedAt: nowIso }, 'REPORTED');
await summaryCheck('emergency protocols summary', '/emergency-protocols/summary');

// 6. Nursing plus
const cenId = await createCheck('submit shift census', '/nursing-plus/census', { ward: 'QA Ward', shift: 'MORNING', censusDate: today, totalBeds: 30, occupiedBeds: 24, admissions: 3, discharges: 2, transfers: 1, submittedBy: actor });
await patchCheck('approve shift census', `/nursing-plus/census/${cenId}/status`, { status: 'APPROVED', submittedBy: actor }, 'APPROVED');
const ntId2 = await createCheck('create nursing task', '/nursing-plus/tasks', { patientId, ward: 'QA Ward', taskType: 'VITALS', title: 'Record vitals', dueAt: futureIso, priority: 'HIGH', assignedTo: actor });
await patchCheck('complete nursing task', `/nursing-plus/tasks/${ntId2}/status`, { status: 'DONE', assignedTo: actor }, 'DONE');
const asgId = await createCheck('assign patient', '/nursing-plus/assignments', { patientId, ward: 'QA Ward', bedCode: 'QA-1', nurseName: 'QA Nurse', shift: 'MORNING', acuity: 'HIGH' });
await patchCheck('release patient assignment', `/nursing-plus/assignments/${asgId}/status`, { status: 'RELEASED' }, 'RELEASED');
const acId = await createCheck('record acuity score', '/nursing-plus/acuity', { patientId, ward: 'QA Ward', score: 8, level: 'HIGH', recordedBy: actor });
await patchCheck('review acuity score', `/nursing-plus/acuity/${acId}/status`, { status: 'REVIEWED', recordedBy: actor }, 'REVIEWED');
const hoId = await createCheck('create handover item', '/nursing-plus/handovers', { patientId, ward: 'QA Ward', shift: 'NIGHT', summary: 'Stable' });
await patchCheck('accept handover item', `/nursing-plus/handovers/${hoId}/status`, { status: 'ACCEPTED', acceptedBy: actor }, 'ACCEPTED');
const btId = await createCheck('create bed turnover task', '/nursing-plus/bed-turnover', { ward: 'QA Ward', bedCode: 'QA-2', priority: 'HIGH', assignedTo: actor });
await patchCheck('complete bed turnover', `/nursing-plus/bed-turnover/${btId}/status`, { status: 'COMPLETED', assignedTo: actor }, 'COMPLETED');
const qcId = await createCheck('record nursing quality check', '/nursing-plus/quality-checks', { ward: 'QA Ward', checkType: 'HAND_HYGIENE', result: 'PASS', checkedBy: actor });
await patchCheck('review nursing quality check', `/nursing-plus/quality-checks/${qcId}/status`, { status: 'RECORDED', checkedBy: actor }, 'RECORDED');
await summaryCheck('nursing plus summary', '/nursing-plus/summary');

// 7. Dialysis plus
const pmId = await createCheck('create PMNDP claim', '/dialysis-plus/pmndp-claims', { patientId, sessionDate: today, packageCode: 'PMNDP-HD', amountInr: 1500 });
await patchCheck('submit PMNDP claim', `/dialysis-plus/pmndp-claims/${pmId}/status`, { status: 'SUBMITTED' }, 'SUBMITTED');
const drId = await createCheck('record dialyzer reuse', '/dialysis-plus/dialyzer-reuse', { patientId, dialyzerCode: `DZ-${stamp}`, reuseNo: 1 });
await patchCheck('reprocess dialyzer', `/dialysis-plus/dialyzer-reuse/${drId}/status`, { status: 'REPROCESSED' }, 'REPROCESSED');
const wqId = await createCheck('log water quality', '/dialysis-plus/water-quality', { location: 'RO-1', testType: 'BACTERIAL', result: '0 CFU', status: 'PASS', testedAt: nowIso });
await patchCheck('confirm water quality', `/dialysis-plus/water-quality/${wqId}/status`, { status: 'PASS', result: '0 CFU' }, 'PASS');
const hiId = await createCheck('assign hepatitis isolation', '/dialysis-plus/hepatitis-isolation', { patientId, machineCode: 'HD-ISO-1', isolationType: 'HBSAG' });
await patchCheck('release hepatitis isolation', `/dialysis-plus/hepatitis-isolation/${hiId}/status`, { status: 'RELEASED' }, 'RELEASED');
const vaId = await createCheck('create vascular access', '/dialysis-plus/vascular-access', { patientId, accessType: 'AV_FISTULA', site: 'Left arm' });
await patchCheck('mark access stenosis', `/dialysis-plus/vascular-access/${vaId}/status`, { status: 'STENOSIS' }, 'STENOSIS');
const anId = await createCheck('create anemia protocol', '/dialysis-plus/anemia', { patientId, hemoglobinGdl: 8.5, esaDose: '4000 IU', ironStatus: 'LOW' });
await patchCheck('review anemia protocol', `/dialysis-plus/anemia/${anId}/status`, { status: 'REVIEWED' }, 'REVIEWED');
const pdId = await createCheck('start peritoneal dialysis', '/dialysis-plus/peritoneal', { patientId, exchangeType: 'CAPD', cyclesPerDay: 4 });
await patchCheck('pause peritoneal dialysis', `/dialysis-plus/peritoneal/${pdId}/status`, { status: 'PAUSED' }, 'PAUSED');
const hvId = await createCheck('plan home dialysis visit', '/dialysis-plus/home-visits', { patientId, visitDate: future, notes: 'Home check' });
await patchCheck('complete home dialysis visit', `/dialysis-plus/home-visits/${hvId}/status`, { status: 'COMPLETED', notes: 'Done' }, 'COMPLETED');
await summaryCheck('dialysis plus summary', '/dialysis-plus/summary');

// 8. Paediatrics plus
const picuId = await createCheck('admit PICU', '/paediatrics-plus/picu', { patientId, weightKg: 12.5, picuLevel: 'PICU', admittedAt: nowIso });
await patchCheck('discharge PICU', `/paediatrics-plus/picu/${picuId}/status`, { status: 'DISCHARGED', dischargedAt: nowIso }, 'DISCHARGED');
const imId = await createCheck('record IMNCI', '/paediatrics-plus/imnci', { patientId, ageMonths: 18, dangerSigns: 'None', classification: 'No pneumonia', treatment: 'ORS', assessedAt: nowIso });
await patchCheck('refer IMNCI', `/paediatrics-plus/imnci/${imId}/status`, { status: 'REFERRED' }, 'REFERRED');
const samId = await createCheck('enroll SAM', '/paediatrics-plus/malnutrition', { patientId, weightForHeight: '-3SD', grade: 'SAM', appetiteTest: 'PASS' });
await patchCheck('follow up SAM', `/paediatrics-plus/malnutrition/${samId}/status`, { status: 'FOLLOW_UP' }, 'FOLLOW_UP');
const orsId = await createCheck('record ORS zinc', '/paediatrics-plus/ors-zinc', { patientId, dehydration: 'SOME', orsGiven: true, zincGiven: true, recordedAt: nowIso });
await patchCheck('refer ORS zinc', `/paediatrics-plus/ors-zinc/${orsId}/status`, { status: 'REFERRED' }, 'REFERRED');
const va2Id = await createCheck('record vitamin A', '/paediatrics-plus/vitamin-a', { patientId, doseType: 'VITAMIN_A', dose: '100000 IU' });
await patchCheck('administer vitamin A', `/paediatrics-plus/vitamin-a/${va2Id}/status`, { status: 'ADMINISTERED', administeredAt: nowIso }, 'ADMINISTERED');
const uipId = await createCheck('schedule UIP', '/paediatrics-plus/uip', { patientId, vaccineCode: 'OPV', dueDate: future });
await patchCheck('administer UIP', `/paediatrics-plus/uip/${uipId}/status`, { status: 'ADMINISTERED', administeredAt: nowIso }, 'ADMINISTERED');
const aefiId = await createCheck('report AEFI', '/paediatrics-plus/aefi', { patientId, vaccineCode: 'OPV', reaction: 'Fever', severity: 'MINOR' });
await patchCheck('review AEFI', `/paediatrics-plus/aefi/${aefiId}/status`, { status: 'UNDER_REVIEW', reviewedBy: actor }, 'UNDER_REVIEW');
const grId = await createCheck('record growth', '/paediatrics-plus/growth', { patientId, ageMonths: 18, weightKg: 10.5, heightCm: 80, muacCm: 14.5, recordedAt: nowIso });
await patchCheck('review growth', `/paediatrics-plus/growth/${grId}/status`, { status: 'REVIEWED' }, 'REVIEWED');
const doseId = await createCheck('check paediatric dose', '/paediatrics-plus/dose-orders', { patientId, drugName: 'Paracetamol', weightKg: 12.5, calculatedDose: '187mg', maxDose: '500mg', checkedBy: actor });
await patchCheck('override paediatric dose', `/paediatrics-plus/dose-orders/${doseId}/status`, { status: 'OVERRIDDEN', checkedBy: actor }, 'OVERRIDDEN');
const schId = await createCheck('school health screening', '/paediatrics-plus/school-screening', { patientId, schoolName: 'QA School', screeningType: 'VISION', result: 'Normal', screenedAt: nowIso });
await patchCheck('refer school screening', `/paediatrics-plus/school-screening/${schId}/status`, { status: 'REFERRED' }, 'REFERRED');
await summaryCheck('paediatrics plus summary', '/paediatrics-plus/summary');

// 9. RCM depth
const estId = await createCheck('issue patient estimate', '/rcm-depth/estimates', { patientId, packageName: 'QA Package', estimatedAmountInr: 45000, validUntil: future });
await patchCheck('accept patient estimate', `/rcm-depth/estimates/${estId}/status`, { status: 'ACCEPTED' }, 'ACCEPTED');
const csId = await createCheck('open cashier shift', '/rcm-depth/cashier-shifts', { cashierName: 'QA Cashier', shiftCode: 'MORNING', openingCashInr: 5000 });
await patchCheck('close cashier shift', `/rcm-depth/cashier-shifts/${csId}/status`, { status: 'CLOSED', closingCashInr: 8000 }, 'CLOSED');
const rfId = await createCheck('request refund', '/rcm-depth/refunds', { patientId, invoiceRef: `INV-${stamp}`, amountInr: 1000, reason: 'Duplicate' });
await patchCheck('approve refund', `/rcm-depth/refunds/${rfId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
const wvId = await createCheck('request waiver', '/rcm-depth/waivers', { patientId, invoiceRef: `INV-${stamp}`, amountInr: 2000, category: 'CHARITY', reason: 'Indigent' });
await patchCheck('approve waiver', `/rcm-depth/waivers/${wvId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
const gstId = await createCheck('create GST export', '/rcm-depth/gst-exports', { invoiceRef: `INV-${stamp}`, hsnSac: '9993', taxableInr: 10000, gstInr: 1200 });
await patchCheck('export GST invoice', `/rcm-depth/gst-exports/${gstId}/status`, { status: 'EXPORTED', irn: `IRN-${stamp}` }, 'EXPORTED');
const payId = await createCheck('create doctor payout', '/rcm-depth/doctor-payouts', { doctorName: 'Dr QA', period: '2026-12', grossInr: 100000, tdsInr: 10000, netInr: 90000 });
await patchCheck('approve doctor payout', `/rcm-depth/doctor-payouts/${payId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
const costId = await createCheck('create cost allocation', '/rcm-depth/cost-allocations', { costCenter: 'ICU', period: '2026-12', totalCostInr: 500000, allocationBasis: 'BED_DAYS' });
await patchCheck('allocate cost', `/rcm-depth/cost-allocations/${costId}/status`, { status: 'ALLOCATED' }, 'ALLOCATED');
const recId = await createCheck('create daily reconciliation', '/rcm-depth/reconciliation', { businessDate: today, cashCollectedInr: 50000, stockValueInr: 100000, billedInr: 150000, varianceInr: 0 });
await patchCheck('reconcile daily', `/rcm-depth/reconciliation/${recId}/status`, { status: 'RECONCILED', closedBy: actor }, 'RECONCILED');
await summaryCheck('rcm depth summary', '/rcm-depth/summary');

// 10. Finance depth
const glId = await createCheck('create GL account', '/finance-depth/gl-accounts', { accountCode: `QA-GL-${stamp}`, accountName: 'QA Account', accountType: 'ASSET' });
await patchCheck('deactivate GL account', `/finance-depth/gl-accounts/${glId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const jnId = await createCheck('create journal', '/finance-depth/journals', { journalNo: `JN-${stamp}`, journalDate: today, narration: 'QA entry', totalDebitInr: 1000, totalCreditInr: 1000 });
await patchCheck('post journal', `/finance-depth/journals/${jnId}/status`, { status: 'POSTED', postedBy: actor }, 'POSTED');
const apId = await createCheck('create AP invoice', '/finance-depth/ap-invoices', { vendorName: 'QA Vendor', invoiceNo: `AP-${stamp}`, invoiceDate: today, amountInr: 5000, gstInr: 900 });
await patchCheck('pay AP invoice', `/finance-depth/ap-invoices/${apId}/status`, { status: 'PAID', paidAt: nowIso }, 'PAID');
const arId = await createCheck('create AR invoice', '/finance-depth/ar-invoices', { customerName: 'QA Payer', invoiceNo: `AR-${stamp}`, invoiceDate: today, amountInr: 8000 });
await patchCheck('receive AR invoice', `/finance-depth/ar-invoices/${arId}/status`, { status: 'RECEIVED', receivedAt: nowIso }, 'RECEIVED');
const budId = await createCheck('create budget line', '/finance-depth/budgets', { costCenter: 'ICU', period: '2026-12', budgetInr: 500000, actualInr: 450000 });
await patchCheck('close budget line', `/finance-depth/budgets/${budId}/status`, { status: 'CLOSED' }, 'CLOSED');
const faId = await createCheck('create fixed asset', '/finance-depth/fixed-assets', { assetCode: `FA-${stamp}`, assetName: 'Ventilator', category: 'ICU', purchaseDate: today, costInr: 800000, depreciationInr: 10000 });
await patchCheck('dispose fixed asset', `/finance-depth/fixed-assets/${faId}/status`, { status: 'DISPOSED' }, 'DISPOSED');
const brId = await createCheck('create bank recon', '/finance-depth/bank-recon', { bankAccount: 'HDFC-001', period: '2026-12', bankBalanceInr: 100000, bookBalanceInr: 100000 });
await patchCheck('reconcile bank', `/finance-depth/bank-recon/${brId}/status`, { status: 'RECONCILED', reconciledBy: actor }, 'RECONCILED');
const pcId = await createCheck('create period close', '/finance-depth/period-close', { period: '2026-12' });
await patchCheck('close period', `/finance-depth/period-close/${pcId}/status`, { status: 'CLOSED', closedBy: actor }, 'CLOSED');
const misId = await createCheck('create MIS report', '/finance-depth/mis-reports', { reportCode: 'MONTHLY', period: '2026-12', payload: '{"revenue":100}' });
await patchCheck('publish MIS report', `/finance-depth/mis-reports/${misId}/status`, { status: 'PUBLISHED', publishedAt: nowIso }, 'PUBLISHED');
await summaryCheck('finance depth summary', '/finance-depth/summary');

// 11. HR payroll
const prId = await createCheck('create payroll run', '/hr-payroll/payroll-runs', { periodMonth: '2026-12', totalGrossInr: 500000, totalPfInr: 30000, totalEsiInr: 5000, totalPtInr: 1000, totalTdsInr: 20000, totalGratuityInr: 10000, totalBonusInr: 5000 });
await patchCheck('approve payroll run', `/hr-payroll/payroll-runs/${prId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
const ps2Id = await createCheck('create payslip', '/hr-payroll/payslips', { payrollRunId: prId, staffName: 'QA Nurse', grossInr: 50000, pfInr: 3000, esiInr: 500, ptInr: 100, tdsInr: 2000, netInr: 44400 });
await patchCheck('approve payslip', `/hr-payroll/payslips/${ps2Id}/status`, { status: 'APPROVED' }, 'APPROVED');
const bdId = await createCheck('create biometric device', '/hr-payroll/biometric-devices', { deviceCode: `BIO-${stamp}`, location: 'Main Gate', lastSyncAt: nowIso });
await patchCheck('sync biometric device', `/hr-payroll/biometric-devices/${bdId}/status`, { status: 'SYNCED', lastSyncAt: nowIso }, 'SYNCED');
const attId = await createCheck('record attendance', '/hr-payroll/attendance', { staffName: 'QA Nurse', workDate: today, punchIn: nowIso, punchOut: futureIso, hoursWorked: 8, status: 'PRESENT' });
await patchCheck('update attendance', `/hr-payroll/attendance/${attId}/status`, { status: 'PRESENT', punchOut: futureIso, hoursWorked: 8 }, 'PRESENT');
const credId = await createCheck('create credential privilege', '/hr-payroll/credentials', { staffName: 'Dr QA', councilRegNo: `REG-${stamp}`, specialty: 'Internal Medicine', privileges: 'OPD', validUntil: future });
await patchCheck('verify credential privilege', `/hr-payroll/credentials/${credId}/status`, { status: 'VERIFIED', verifiedBy: actor, validUntil: future }, 'VERIFIED');
const vcId = await createCheck('create visiting consultant', '/hr-payroll/visiting-consultants', { consultantName: 'Dr Visiting', specialty: 'Cardiology', payoutModel: 'PER_VISIT' });
await patchCheck('inactivate visiting consultant', `/hr-payroll/visiting-consultants/${vcId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const opId = await createCheck('create recruitment opening', '/hr-payroll/openings', { position: 'Staff Nurse', department: 'Nursing', vacancies: 5 });
await patchCheck('close recruitment opening', `/hr-payroll/openings/${opId}/status`, { status: 'CLOSED' }, 'CLOSED');
const appId = await createCheck('create candidate application', '/hr-payroll/applications', { openingId: opId, candidateName: 'QA Candidate', stage: 'APPLIED' });
await patchCheck('screen candidate application', `/hr-payroll/applications/${appId}/status`, { status: 'SCREENED' }, 'SCREENED');
const trnId = await createCheck('assign competency training', '/hr-payroll/training', { staffName: 'QA Nurse', courseName: 'BLS', dueDate: future });
await patchCheck('complete competency training', `/hr-payroll/training/${trnId}/status`, { status: 'COMPLETED', completedOn: today }, 'COMPLETED');
await summaryCheck('hr payroll summary', '/hr-payroll/summary');

// 12. Patient engagement plus
const abhaId = await createCheck('initiate ABHA session', '/patient-engagement-plus/abha-sessions', { patientId, abhaAddress: `qa${stamp}@abdm`, sessionType: 'LOGIN' });
await patchCheck('link ABHA session', `/patient-engagement-plus/abha-sessions/${abhaId}/status`, { status: 'LINKED', abhaAddress: `qa${stamp}@abdm` }, 'LINKED');
const waId = await createCheck('queue WhatsApp message', '/patient-engagement-plus/whatsapp', { patientId, phone: '9999999999', templateCode: 'APPT_REMINDER', languageCode: 'hi', body: 'Reminder' });
await patchCheck('send WhatsApp message', `/patient-engagement-plus/whatsapp/${waId}/status`, { status: 'SENT' }, 'SENT');
const ivrId = await createCheck('queue IVR call', '/patient-engagement-plus/ivr', { patientId, phone: '9999999999', callType: 'APPOINTMENT', languageCode: 'hi' });
await patchCheck('complete IVR call', `/patient-engagement-plus/ivr/${ivrId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
const upiId = await createCheck('create UPI link', '/patient-engagement-plus/upi-links', { patientId, invoiceRef: `INV-${stamp}`, amountInr: 500, linkRef: `UPI-${stamp}` });
await patchCheck('pay UPI link', `/patient-engagement-plus/upi-links/${upiId}/status`, { status: 'PAID', paidAt: nowIso }, 'PAID');
const gateId = await createCheck('scan gate pass', '/patient-engagement-plus/gate-scans', { passCode: `PASS-${stamp}`, gate: 'Main Gate', scanResult: 'ALLOWED' });
await patchCheck('scan gate pass status', `/patient-engagement-plus/gate-scans/${gateId}/status`, { status: 'ALLOWED', scanResult: 'ALLOWED' }, 'SCANNED');
const ecId = await createCheck('create education content', '/patient-engagement-plus/education-content', { topic: 'Diabetes diet', languageCode: 'hi', content: 'Content' });
await patchCheck('publish education content', `/patient-engagement-plus/education-content/${ecId}/status`, { status: 'PUBLISHED' }, 'PUBLISHED');
const edId = await createCheck('send education delivery', '/patient-engagement-plus/education-delivery', { contentId: ecId, patientId, channel: 'WHATSAPP' });
await patchCheck('deliver education', `/patient-engagement-plus/education-delivery/${edId}/status`, { status: 'DELIVERED' }, 'DELIVERED');
const qwId = await createCheck('create queue wait update', '/patient-engagement-plus/queue-wait', { patientId, tokenNo: `T-${stamp}`, department: 'OPD', estimatedWaitMinutes: 15, channel: 'DISPLAY' });
await patchCheck('notify queue wait', `/patient-engagement-plus/queue-wait/${qwId}/status`, { status: 'NOTIFIED' }, 'NOTIFIED');
const fbId = await createCheck('create feedback', '/patient-engagement-plus/feedback', { patientId, rating: 5, comments: 'Good care' });
await patchCheck('resolve feedback', `/patient-engagement-plus/feedback/${fbId}/status`, { status: 'RESOLVED' }, 'RESOLVED');
const hcId = await createCheck('create home care order', '/patient-engagement-plus/home-care', { patientId, serviceType: 'HOME_COLLECTION', address: 'QA Address' });
await patchCheck('assign home care order', `/patient-engagement-plus/home-care/${hcId}/status`, { status: 'ASSIGNED', assignedTo: actor }, 'ASSIGNED');
await summaryCheck('patient engagement plus summary', '/patient-engagement-plus/summary');

// 13. Staff experience
const rcId = await createCheck('create role cockpit config', '/staff-experience/role-cockpits', { roleCode: 'DOCTOR', name: 'Doctor cockpit', landingPath: '/worklists', widgets: 'worklists,tasks' });
await patchCheck('activate role cockpit config', `/staff-experience/role-cockpits/${rcId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const courseId = await createCheck('create training course', '/staff-experience/courses', { courseCode: `QA-CRS-${stamp}`, title: 'ED Training', roleCode: 'NURSE', durationMinutes: 60 });
await patchCheck('activate training course', `/staff-experience/courses/${courseId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const taId = await createCheck('assign training', '/staff-experience/assignments', { courseId, staffName: 'QA Nurse', status: 'ASSIGNED', scorePct: 90 });
await patchCheck('complete training assignment', `/staff-experience/assignments/${taId}/status`, { status: 'COMPLETED', scorePct: 90 }, 'COMPLETED');
const suId = await createCheck('create super user', '/staff-experience/super-users', { staffName: 'QA Nurse', roleCode: 'NURSE', status: 'PENDING' });
await patchCheck('certify super user', `/staff-experience/super-users/${suId}/status`, { status: 'CERTIFIED', certifiedBy: actor }, 'CERTIFIED');
const stId = await createCheck('open support ticket', '/staff-experience/support-tickets', { ticketNo: `SUP-${stamp}`, subject: 'Printer issue', priority: 'HIGH', slaHours: 24, dueAt: futureIso, status: 'OPEN' });
await patchCheck('resolve support ticket', `/staff-experience/support-tickets/${stId}/status`, { status: 'RESOLVED' }, 'RESOLVED');
const sv2Id = await createCheck('create saved view', '/staff-experience/saved-views', { userId: actor, moduleCode: 'patients', name: 'My patients', filterJson: '{}' });
await patchCheck('inactivate saved view', `/staff-experience/saved-views/${sv2Id}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const haId = await createCheck('create help article', '/staff-experience/help-articles', { slug: `qa-help-${stamp}`, title: 'How to triage', body: 'Steps', languageCode: 'en' });
await patchCheck('unpublish help article', `/staff-experience/help-articles/${haId}/status`, { status: 'DRAFT' }, 'DRAFT');
const tourId = await createCheck('create guided tour', '/staff-experience/guided-tours', { tourCode: `QA-TOUR-${stamp}`, roleCode: 'NURSE', stepsJson: '[]' });
await patchCheck('inactivate guided tour', `/staff-experience/guided-tours/${tourId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const npId = await createCheck('create notification preference', '/staff-experience/notification-prefs', { userId: actor, channel: 'IN_APP', eventType: 'TASK_ASSIGNED', enabled: true });
await patchCheck('disable notification preference', `/staff-experience/notification-prefs/${npId}/status`, { status: 'ACTIVE', enabled: false }, 'ACTIVE');
const rn2Id = await createCheck('create release note', '/staff-experience/release-notes', { version: '2027.1', title: 'QA Release', body: 'Notes' });
await patchCheck('publish release note', `/staff-experience/release-notes/${rn2Id}/status`, { status: 'PUBLISHED' }, 'PUBLISHED');
const shId = await createCheck('create shift handover note', '/staff-experience/shift-handovers', { ward: 'QA Ward', shift: 'NIGHT', staffName: 'QA Nurse', notes: 'Stable' });
await patchCheck('accept shift handover note', `/staff-experience/shift-handovers/${shId}/status`, { status: 'ACCEPTED', acceptedBy: actor }, 'ACCEPTED');
await summaryCheck('staff experience summary', '/staff-experience/summary');

// 14. Enterprise ops
const ssoId = await createCheck('create SSO provider', '/enterprise-ops/sso-providers', { providerName: 'QA IdP', protocol: 'OIDC', metadataUrl: 'https://idp.local/.well-known', clientId: `client-${stamp}`, status: 'ACTIVE' });
await patchCheck('inactivate SSO provider', `/enterprise-ops/sso-providers/${ssoId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
await createCheck('record SCIM sync', '/enterprise-ops/scim-syncs', { providerName: 'QA IdP', usersSynced: 100, groupsSynced: 10, status: 'SUCCESS', syncedAt: nowIso });
const mfaId = await createCheck('create MFA enrollment', '/enterprise-ops/mfa-enrollments', { userId: actor, method: 'TOTP', status: 'PENDING' });
await patchCheck('enroll MFA', `/enterprise-ops/mfa-enrollments/${mfaId}/status`, { status: 'ENROLLED' }, 'ENROLLED');
const pamId = await createCheck('start PAM session', '/enterprise-ops/pam-sessions', { userId: actor, resourceName: 'prod-db', reason: 'QA maintenance', approvedBy: actor, status: 'ACTIVE' });
await patchCheck('end PAM session', `/enterprise-ops/pam-sessions/${pamId}/status`, { status: 'ENDED', endedAt: nowIso }, 'ENDED');
const bgId = await createCheck('request break-glass', '/enterprise-ops/break-glass', { userId: actor, patientId, reason: 'Emergency access' });
await patchCheck('approve break-glass', `/enterprise-ops/break-glass/${bgId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
const ssId2 = await createCheck('create shared service', '/enterprise-ops/shared-services', { serviceCode: `QA-SS-${stamp}`, serviceName: 'Central Lab', ownerDepartment: 'Laboratory', status: 'ACTIVE' });
await patchCheck('inactivate shared service', `/enterprise-ops/shared-services/${ssId2}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const toId = await createCheck('create transfer order', '/enterprise-ops/transfer-orders', { fromHospital: 'QA Hospital A', toHospital: 'QA Hospital B', itemName: 'Paracetamol', quantity: 50, status: 'REQUESTED' });
await patchCheck('complete transfer order', `/enterprise-ops/transfer-orders/${toId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
const fiId = await createCheck('create franchise invoice', '/enterprise-ops/franchise-invoices', { franchiseName: 'QA Franchise', period: '2026-12', feePct: 5, amountInr: 100000, status: 'DRAFT' });
await patchCheck('approve franchise invoice', `/enterprise-ops/franchise-invoices/${fiId}/status`, { status: 'APPROVED' }, 'APPROVED');
await createCheck('record benchmark', '/enterprise-ops/benchmarks', { metricCode: 'ALOS', period: '2026-12', value: 4.2, percentile: 75 });
const rr2Id = await createCheck('create release ring', '/enterprise-ops/release-rings', { ringName: 'QA Ring', releaseVersion: '1.0.0', status: 'PLANNED' });
await patchCheck('complete release ring', `/enterprise-ops/release-rings/${rr2Id}/status`, { status: 'COMPLETED' }, 'COMPLETED');
const dr2Id = await createCheck('create config drift', '/enterprise-ops/config-drift', { configKey: `qa.key.${stamp}`, expectedValue: 'A', actualValue: 'B', status: 'OPEN' });
await patchCheck('resolve config drift', `/enterprise-ops/config-drift/${dr2Id}/status`, { status: 'RESOLVED', resolvedAt: nowIso }, 'RESOLVED');
await summaryCheck('enterprise ops summary', '/enterprise-ops/summary');

// Permission scoping
const viewerFinance = await request('POST', '/finance-depth/gl-accounts', viewer, { accountCode: `DENY-${stamp}`, accountName: 'denied', accountType: 'ASSET' });
check('viewer finance depth write denied', [401, 403].includes(viewerFinance.status), `${viewerFinance.status}`);
const viewerPayroll = await request('POST', '/hr-payroll/payroll-runs', viewer, { periodMonth: '2026-12', totalGrossInr: 1 });
check('viewer hr payroll write denied', [401, 403].includes(viewerPayroll.status), `${viewerPayroll.status}`);

console.log(`\n${passed} passed, ${failed} failed`);
process.exit(failed === 0 ? 0 : 1);
