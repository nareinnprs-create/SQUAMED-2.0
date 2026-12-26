#!/usr/bin/env node
// Verifies 2026-12-26 India 2027 wave 7-12 modules end to end (V342-V355).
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
async function listCheck(name, path) {
  const r = await request('GET', path, admin);
  check(name, r.status === 200 && Array.isArray(r.json?.data), `${r.status} ${r.text.slice(0, 120)}`);
}
async function summaryCheck(name, path) {
  const r = await request('GET', path, admin);
  check(name, r.status === 200 && r.json?.data != null, `${r.status} ${r.text.slice(0, 120)}`);
}

// 1. HITL
const hitlId = await createCheck('create HITL request', '/hitl/requests', { domain: 'CLINICAL', entityType: 'NOTE', title: `QA approval ${stamp}`, summary: 'QA', priority: 'HIGH', assigneeRole: 'CMO', slaMinutes: 60 });
const hitlApprove = await request('POST', `/hitl/requests/${hitlId}/approve`, admin, { comment: 'QA approved' });
check('approve HITL request', hitlApprove.status === 200 && hitlApprove.json?.data?.status === 'APPROVED', `${hitlApprove.status} ${hitlApprove.text.slice(0, 140)}`);
const hitlRejectId = await createCheck('create HITL reject request', '/hitl/requests', { domain: 'REVENUE', entityType: 'REFUND', title: `QA reject ${stamp}`, priority: 'MEDIUM', assigneeRole: 'CFO' });
const rej = await request('POST', `/hitl/requests/${hitlRejectId}/reject`, admin, { comment: 'QA rejected' });
check('reject HITL request', rej.status === 200 && rej.json?.data?.status === 'REJECTED', `${rej.status} ${rej.text.slice(0, 140)}`);
await createCheck('create HITL rule', '/hitl/rules', { domain: 'CLINICAL', ruleName: `QA rule ${stamp}`, approverRole: 'CMO', escalationRole: 'CMO', slaMinutes: 120, active: true });
await listCheck('list HITL requests', '/hitl/requests');
await summaryCheck('HITL summary', '/hitl/summary');

// 2. ADT
const admId = await createCheck('create ADT admission', '/adt-ops/admissions', { patientId, admissionType: 'ELECTIVE', ward: 'QA Ward', bedCode: `QA-B1-${stamp}`, admittingDoctor: 'Dr QA', reason: 'QA admission' });
await patchCheck('discharge ADT admission', `/adt-ops/admissions/${admId}/status`, { status: 'DISCHARGED' }, 'DISCHARGED');
const resId = await createCheck('create bed reservation', '/adt-ops/reservations', { bedCode: `QA-B2-${stamp}`, ward: 'QA Ward', patientId, reservedFor: 'QA', startsAt: nowIso, endsAt: futureIso });
await patchCheck('release bed reservation', `/adt-ops/reservations/${resId}/status`, { status: 'RELEASED' }, 'RELEASED');
const trId = await createCheck('create transfer', '/adt-ops/transfers', { patientId, fromWard: 'QA Ward', fromBed: 'QA-B1', toWard: 'QA ICU', toBed: 'QA-B2', reason: 'QA transfer' });
await patchCheck('complete transfer', `/adt-ops/transfers/${trId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
const planId = await createCheck('create discharge plan', '/adt-ops/discharge-plans', { patientId, plannedDate: today, dischargeType: 'ROUTINE', summary: 'QA plan', medications: 'Paracetamol', followUpDate: future });
await patchCheck('approve discharge plan', `/adt-ops/discharge-plans/${planId}/status`, { status: 'APPROVED' }, 'APPROVED');
await createCheck('add TTO item', '/adt-ops/tto-items', { dischargePlanId: planId, drugName: 'Paracetamol', dose: '500mg', frequency: 'TDS', durationDays: 3, instructions: 'After food' });
const sumId = await createCheck('create discharge summary', '/adt-ops/discharge-summaries', { patientId, diagnosis: 'Viral fever', course: 'Improved', dischargeCondition: 'Stable', languageCode: 'hi' });
await patchCheck('finalize discharge summary', `/adt-ops/discharge-summaries/${sumId}/finalize`, { status: 'FINALIZED' }, 'FINALIZED');
const bdId = await createCheck('create birth record', '/adt-ops/birth-death', { patientId, recordType: 'BIRTH', eventAt: nowIso, informant: 'QA Parent', municipalReported: false });
await patchCheck('report birth record', `/adt-ops/birth-death/${bdId}/status`, { status: 'REPORTED', certificateNo: `QA-BR-${stamp}`, municipalReported: true }, 'REPORTED');
await listCheck('ADT bed board', '/adt-ops/bed-board');
await summaryCheck('ADT summary', '/adt-ops/summary');

// 3. CPOE / eMAR / BCMA / critical results
const osId = await createCheck('create order set', '/cpoe-ops/order-sets', { code: `QA-OS-${stamp}`, name: 'QA Order Set', specialty: 'Internal Medicine', description: 'QA', active: true });
await createCheck('add order set item', `/cpoe-ops/order-sets/${osId}/items`, { orderType: 'DRUG', itemName: 'Paracetamol', dose: '500mg', route: 'Oral', frequency: 'TDS', durationDays: 3 });
const orderId = await createCheck('create CPOE order', '/cpoe-ops/orders', { patientId, orderSetId: osId, orderType: 'DRUG', itemName: 'Paracetamol', dose: '500mg', route: 'Oral', frequency: 'TDS', priority: 'ROUTINE', allergyChecked: true, renalChecked: true, paediatricChecked: false });
await patchCheck('acknowledge CPOE order', `/cpoe-ops/orders/${orderId}/status`, { status: 'ACKNOWLEDGED' }, 'ACKNOWLEDGED');
const emarId = await createCheck('create eMAR entry', '/cpoe-ops/emar', { cpoeOrderId: orderId, patientId, dose: '500mg', route: 'Oral' });
const scan = await request('POST', '/cpoe-ops/bcma/scan', admin, { patientId, emarAdministrationId: emarId, wristbandCode: patientId, drugBarcode: `QA-BC-${stamp}`, scannedBy: actor });
check('BCMA scan match', [200, 201].includes(scan.status) && scan.json?.data?.result === 'MATCH', `${scan.status} ${scan.text.slice(0, 140)}`);
await patchCheck('administer eMAR', `/cpoe-ops/emar/${emarId}/status`, { status: 'ADMINISTERED', administeredBy: actor, administeredAt: nowIso }, 'ADMINISTERED');
const crId = await createCheck('create critical result', '/cpoe-ops/critical-results', { patientId, orderType: 'LAB', resultSummary: 'Critical potassium', criticalValue: '7.2' });
const ack = await request('POST', `/cpoe-ops/critical-results/${crId}/acknowledge`, admin, { acknowledgedBy: actor, readBackBy: actor });
check('acknowledge critical result', ack.status === 200 && ack.json?.data?.status === 'ACKNOWLEDGED', `${ack.status} ${ack.text.slice(0, 140)}`);
const cr2Id = await createCheck('create critical result 2', '/cpoe-ops/critical-results', { patientId, orderType: 'LAB', resultSummary: 'Critical sodium', criticalValue: '118' });
const esc = await request('POST', `/cpoe-ops/critical-results/${cr2Id}/escalate`, admin, { escalatedTo: actor });
check('escalate critical result', esc.status === 200 && esc.json?.data?.status === 'ESCALATED', `${esc.status} ${esc.text.slice(0, 140)}`);
await summaryCheck('CPOE summary', '/cpoe-ops/summary');

// 4. Emergency depth
const emsId = await createCheck('create EMS dispatch', '/emergency-ops/ems-dispatches', { patientName: 'QA EMS', callerPhone: '9999999999', location: 'MG Road', complaint: 'Chest pain', priority: 'HIGH', ambulanceCode: `AMB-${stamp}` });
await patchCheck('advance EMS dispatch', `/emergency-ops/ems-dispatches/${emsId}/status`, { status: 'EN_ROUTE' }, 'EN_ROUTE');
const mcId = await createCheck('declare mass casualty', '/emergency-ops/mass-casualty', { activationCode: `QA-MC-${stamp}`, incidentType: 'ROAD_TRAFFIC_ACCIDENT', location: 'NH-1', totalCasualties: 5, redCount: 2, yellowCount: 2, greenCount: 1 });
await patchCheck('deactivate mass casualty', `/emergency-ops/mass-casualty/${mcId}/status`, { status: 'DEACTIVATED' }, 'DEACTIVATED');
const obsId = await createCheck('start ED observation', '/emergency-ops/observations', { patientId, triageLevel: 'RED', bedCode: `ED-OBS-${stamp}`, observations: 'Stable', startedAt: nowIso });
await patchCheck('dispose ED observation', `/emergency-ops/observations/${obsId}/status`, { status: 'DISPOSED', disposition: 'DISCHARGE' }, 'DISPOSED');
await createCheck('record crash cart check', '/emergency-ops/crash-cart-checks', { cartCode: `QA-CART-${stamp}`, location: 'ED', checkedBy: actor, checkedAt: nowIso, sealIntact: true, defibrillatorOk: true, airwayOk: true, drugsOk: true, status: 'PASS' });
const triId = await createCheck('triage ED patient', '/emergency-ops/triage', { patientId, chiefComplaint: 'Fever', triageLevel: 'YELLOW', vitalsSummary: 'BP 120/80', unknownPatient: false, triagedBy: actor, triagedAt: nowIso });
await patchCheck('update triage status', `/emergency-ops/triage/${triId}/status`, { status: 'IN_TREATMENT' }, 'IN_TREATMENT');
const dispId = await createCheck('plan ED disposition', '/emergency-ops/dispositions', { patientId, dispositionType: 'DISCHARGE', destination: 'Home', notes: 'Stable', decidedBy: actor, decidedAt: nowIso });
await patchCheck('complete ED disposition', `/emergency-ops/dispositions/${dispId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
await summaryCheck('Emergency ops summary', '/emergency-ops/summary');

// 5. ICU / HDU / Tele-ICU
const fsId = await createCheck('record HDU flowsheet', '/icu-ops/flowsheets', { patientId, shift: 'MORNING', gcs: 15, mapMmhg: 80, urineMl: 500, fluidBalanceMl: -100, recordedBy: actor });
await patchCheck('update HDU flowsheet', `/icu-ops/flowsheets/${fsId}/status`, { status: 'RECORDED' }, 'RECORDED');
const ventId = await createCheck('record vent weaning', '/icu-ops/vent-weaning', { patientId, mode: 'SIMV', fio2Pct: 40, peepCmh2o: 5, tidalVolumeMl: 450, rsbi: 32.5, weaningReadiness: 'READY', assessedBy: actor });
await patchCheck('extubate vent weaning', `/icu-ops/vent-weaning/${ventId}/status`, { status: 'EXTUBATED' }, 'EXTUBATED');
const infId = await createCheck('start infusion', '/icu-ops/infusions', { patientId, drugName: 'Noradrenaline', rateMlHr: 5.5, dose: '0.05 mcg/kg/min', pumpCode: `PUMP-${stamp}` });
await patchCheck('stop infusion', `/icu-ops/infusions/${infId}/status`, { status: 'STOPPED', stoppedAt: nowIso }, 'STOPPED');
const newsId = await createCheck('record NEWS score', '/icu-ops/news-scores', { patientId, score: 6, riskLevel: 'HIGH', respiration: 24, spo2: 92, bpSys: 95, pulse: 110, temperature: 38.5, consciousness: 'Alert', recordedAt: nowIso });
const newsEsc = await request('PATCH', `/icu-ops/news-scores/${newsId}/escalate`, admin, { escalated: true, riskLevel: 'HIGH' });
check('escalate NEWS score', newsEsc.status === 200, `${newsEsc.status} ${newsEsc.text.slice(0, 140)}`);
const cbId = await createCheck('call code blue', '/icu-ops/code-blue', { patientId, location: 'ICU-1', calledAt: nowIso, teamLead: actor, notes: 'QA code blue' });
await patchCheck('end code blue', `/icu-ops/code-blue/${cbId}/status`, { status: 'ENDED', outcome: 'ROSC', endedAt: nowIso }, 'ENDED');
const teleId = await createCheck('request tele-ICU', '/icu-ops/tele-icu', { patientId, requestingHospital: 'QA Hospital', specialistName: 'Dr QA', reason: 'Review' });
await patchCheck('accept tele-ICU', `/icu-ops/tele-icu/${teleId}/status`, { status: 'ACCEPTED', specialistName: 'Dr QA' }, 'ACCEPTED');
const devId = await createCheck('record device telemetry', '/icu-ops/devices', { patientId, deviceCode: `DEV-${stamp}`, deviceType: 'VENTILATOR', metricName: 'PEEP', metricValue: 5, unit: 'cmH2O', recordedAt: nowIso });
await patchCheck('update device status', `/icu-ops/devices/${devId}/status`, { status: 'ONLINE' }, 'ONLINE');
await summaryCheck('ICU ops summary', '/icu-ops/summary');

// 6. OT depth
const schedId = await createCheck('schedule OT', '/ot-depth/schedules', { patientId, theatre: 'OT-1', procedureName: 'Appendectomy', surgeonName: 'Dr QA', anaesthetistName: 'Dr QA', scheduledStart: nowIso, scheduledEnd: futureIso });
await patchCheck('start OT schedule', `/ot-depth/schedules/${schedId}/status`, { status: 'IN_PROGRESS' }, 'IN_PROGRESS');
const pacId = await createCheck('create PAC assessment', '/ot-depth/pac', { patientId, asaGrade: 'ASA II', airwayAssessment: 'Mallampati 2', anaesthesiaPlan: 'GA', risks: 'None' });
await patchCheck('approve PAC', `/ot-depth/pac/${pacId}/status`, { status: 'APPROVED', assessedBy: actor }, 'APPROVED');
const chkId = await createCheck('create WHO checklist', '/ot-depth/checklists', { patientId, otScheduleId: schedId, signIn: true, timeOut: true, signOut: true, teamMembers: 'QA team' });
await patchCheck('sign WHO checklist', `/ot-depth/checklists/${chkId}/status`, { status: 'SIGNED', signIn: true, timeOut: true, signOut: true }, 'SIGNED');
const anId = await createCheck('create anesthesia record', '/ot-depth/anesthesia', { patientId, otScheduleId: schedId, anaesthesiaType: 'GENERAL', agents: 'Propofol', airwayDevice: 'ETT', monitoring: 'ECG, SpO2', startedAt: nowIso });
await patchCheck('complete anesthesia record', `/ot-depth/anesthesia/${anId}/status`, { status: 'COMPLETED', endedAt: nowIso }, 'COMPLETED');
const pacuId = await createCheck('admit PACU', '/ot-depth/pacu', { patientId, otScheduleId: schedId, aldreteScore: 9, painScore: 2, nausea: false, dischargeCriteriaMet: true, admittedAt: nowIso });
await patchCheck('discharge PACU', `/ot-depth/pacu/${pacuId}/status`, { status: 'DISCHARGED', dischargedAt: nowIso }, 'DISCHARGED');
const impId = await createCheck('trace implant', '/ot-depth/implants', { patientId, otScheduleId: schedId, implantCode: `IMP-${stamp}`, serialNumber: `SN-${stamp}`, lotNumber: `LOT-${stamp}`, manufacturer: 'QA Med', expiryDate: future });
await patchCheck('update implant status', `/ot-depth/implants/${impId}/status`, { status: 'IMPLANTED' }, 'IMPLANTED');
const cssdId = await createCheck('create CSSD cycle', '/ot-depth/cssd-cycles', { setCode: `SET-${stamp}`, setName: 'Laparotomy set', washerCycle: 'W1', sterilizerCode: 'S1', biologicalIndicator: 'PASS' });
await patchCheck('complete CSSD cycle', `/ot-depth/cssd-cycles/${cssdId}/status`, { status: 'STERILISED', completedAt: nowIso }, 'STERILISED');
await summaryCheck('OT depth summary', '/ot-depth/summary');

// 7. Specialty clinics
const refId = await createCheck('create specialty referral', '/specialty-ops/referrals', { patientId, fromDepartment: 'Emergency', toSpecialty: 'cardiology', reason: 'Chest pain', priority: 'URGENT' });
await patchCheck('accept specialty referral', `/specialty-ops/referrals/${refId}/status`, { status: 'ACCEPTED' }, 'ACCEPTED');
const protoId = await createCheck('create specialty protocol', '/specialty-ops/protocols', { specialtyCode: 'cardiology', protocolCode: `QA-PROT-${stamp}`, title: 'QA STEMI protocol', version: '1.0', summary: 'QA' });
await patchCheck('activate specialty protocol', `/specialty-ops/protocols/${protoId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const visitId = await createCheck('record specialty visit', '/specialty-ops/visits', { patientId, specialtyCode: 'cardiology', visitDate: today, chiefComplaint: 'Chest pain', assessment: 'Stable', plan: 'Follow-up', followUpDate: future });
check('specialty visit created', Boolean(visitId));
const cpId = await createCheck('create chronic care plan', '/specialty-ops/care-plans', { patientId, conditionName: 'Hypertension', goals: 'BP < 140/90', medications: 'Amlodipine', monitoringPlan: 'Weekly BP', nextReviewDate: future });
await patchCheck('close chronic care plan', `/specialty-ops/care-plans/${cpId}/status`, { status: 'CLOSED' }, 'CLOSED');
const regId = await createCheck('enroll registry', '/specialty-ops/registry', { patientId, registryCode: 'STEMI', specialtyCode: 'cardiology', enrollmentDate: today, dataSummary: 'QA' });
await patchCheck('update registry status', `/specialty-ops/registry/${regId}/status`, { status: 'FOLLOW_UP' }, 'FOLLOW_UP');
await listCheck('list specialty clinics', '/specialty-ops/clinics');
await summaryCheck('Specialty ops summary', '/specialty-ops/summary');

// 8. Diagnostics plus
const hpId = await createCheck('create histopath case', '/diagnostics-plus/histopath', { patientId, specimenType: 'BIOPSY', accessionNo: `QA-HP-${stamp}`, grossFinding: 'Normal', microscopy: 'Benign', diagnosis: 'Benign lesion' });
await patchCheck('report histopath', `/diagnostics-plus/histopath/${hpId}/status`, { status: 'REPORTED', reportedBy: actor }, 'REPORTED');
const micId = await createCheck('create microbiology culture', '/diagnostics-plus/micro', { patientId, specimenType: 'BLOOD', organism: 'E. coli', sensitivity: 'Sensitive to Meropenem' });
await patchCheck('report micro positive', `/diagnostics-plus/micro/${micId}/status`, { status: 'POSITIVE' }, 'POSITIVE');
const molId = await createCheck('create molecular test', '/diagnostics-plus/molecular', { patientId, testCode: 'TB-PCR', testName: 'TB PCR', method: 'CBNAAT', result: 'Negative' });
await patchCheck('result molecular test', `/diagnostics-plus/molecular/${molId}/status`, { status: 'RESULTED' }, 'RESULTED');
const phlebId = await createCheck('schedule phlebotomy', '/diagnostics-plus/phlebotomy', { ward: 'QA Ward', patientId, collectorId: actor, scheduledAt: nowIso, samplesCount: 2 });
await patchCheck('collect phlebotomy', `/diagnostics-plus/phlebotomy/${phlebId}/status`, { status: 'COLLECTED', collectedAt: nowIso, samplesCount: 2 }, 'COLLECTED');
const teleRadId = await createCheck('send teleradiology', '/diagnostics-plus/teleradiology', { patientId, studyType: 'CT Chest', remoteRadiologist: 'Dr QA', priority: 'URGENT' });
await patchCheck('report teleradiology', `/diagnostics-plus/teleradiology/${teleRadId}/status`, { status: 'REPORTED', reportSummary: 'Normal' }, 'REPORTED');
await createCheck('record radiation dose', '/diagnostics-plus/radiation-dose', { patientId, modality: 'CT', studyType: 'CT Chest', doseMsv: 3.5, bodyPart: 'Chest', aerbReference: `AERB-${stamp}` });
const ccId = await createCheck('create contrast consent', '/diagnostics-plus/contrast-consents', { patientId, studyType: 'CT Abdomen', contrastAgent: 'Iohexol', egfr: 85.5, allergyScreened: true });
await patchCheck('consent contrast', `/diagnostics-plus/contrast-consents/${ccId}/status`, { status: 'CONSENTED', consentedBy: actor }, 'CONSENTED');
await createCheck('link DICOM study', '/diagnostics-plus/dicom-links', { patientId, accessionNo: `QA-DCM-${stamp}`, studyUid: `1.2.3.${stamp}`, pacsUrl: 'https://pacs.local/study/1', modality: 'CT' });
await summaryCheck('Diagnostics plus summary', '/diagnostics-plus/summary');

// 9. Pharmacy plus
const compId = await createCheck('create compounding order', '/pharmacy-plus/compounding', { patientId, orderType: 'IV', formula: 'NS 500ml + KCl 10ml', dose: '500ml', expiryAt: futureIso });
await patchCheck('check compounding', `/pharmacy-plus/compounding/${compId}/status`, { status: 'CHECKED', preparedBy: actor, checkedBy: actor }, 'CHECKED');
const udId = await createCheck('create unit-dose cart', '/pharmacy-plus/unit-dose', { ward: 'QA Ward', patientId, drugName: 'Paracetamol', dose: '500mg', frequency: 'TDS' });
await patchCheck('verify unit-dose', `/pharmacy-plus/unit-dose/${udId}/status`, { status: 'VERIFIED', filledBy: actor, verifiedBy: actor }, 'VERIFIED');
const ndpsId = await createCheck('record NDPS entry', '/pharmacy-plus/ndps-register', { drugName: 'Morphine', batchNo: `NDPS-${stamp}`, quantity: 10, transactionType: 'RECEIPT', witnessId: actor, recordedBy: actor });
await patchCheck('verify NDPS entry', `/pharmacy-plus/ndps-register/${ndpsId}/status`, { status: 'VERIFIED', witnessId: actor }, 'VERIFIED');
const schId = await createCheck('record Schedule H dispense', '/pharmacy-plus/schedule-h', { drugName: 'Amoxicillin', scheduleClass: 'H', patientId, prescriberName: 'Dr QA', quantity: 21, dispensedBy: actor });
await patchCheck('cancel Schedule H dispense', `/pharmacy-plus/schedule-h/${schId}/status`, { status: 'CANCELLED' }, 'CANCELLED');
const mrId = await createCheck('create medication reconciliation', '/pharmacy-plus/med-rec', { patientId, medicationList: 'Paracetamol, Amlodipine', discrepancies: 'None', recommendations: 'Continue' });
await patchCheck('review medication reconciliation', `/pharmacy-plus/med-rec/${mrId}/status`, { status: 'REVIEWED', reviewedBy: actor }, 'REVIEWED');
const intId = await createCheck('flag drug interaction', '/pharmacy-plus/interactions', { patientId, drugA: 'Warfarin', drugB: 'Aspirin', severity: 'MAJOR', recommendation: 'Avoid combination' });
await patchCheck('override drug interaction', `/pharmacy-plus/interactions/${intId}/status`, { status: 'OVERRIDDEN', overrideReason: 'Clinical benefit' }, 'OVERRIDDEN');
const retId = await createCheck('request pharmacy return', '/pharmacy-plus/returns', { patientId, drugName: 'Paracetamol', quantity: 5, reason: 'Unused' });
await patchCheck('approve pharmacy return', `/pharmacy-plus/returns/${retId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
await summaryCheck('Pharmacy plus summary', '/pharmacy-plus/summary');

// 10. Payer ops
const schemeId = await createCheck('create payer scheme', '/payer-ops/schemes', { payerCode: `QA-SCH-${stamp}`, payerName: 'QA State Scheme', payerType: 'STATE', empanelmentNo: `EMP-${stamp}` });
const pkgId = await createCheck('create scheme package', '/payer-ops/packages', { payerSchemeId: schemeId, packageCode: `QA-PKG-${stamp}`, packageName: 'QA Package', ceilingAmountInr: 50000, packageRateInr: 45000, preauthRequired: true });
const preId = await createCheck('create preauth', '/payer-ops/preauths', { patientId, payerSchemeId: schemeId, packageId: pkgId, diagnosis: 'Appendicitis', estimatedCostInr: 45000 });
await patchCheck('approve preauth', `/payer-ops/preauths/${preId}/status`, { status: 'APPROVED', approvedAmountInr: 45000, referenceNo: `PA-${stamp}` }, 'APPROVED');
const claimId = await createCheck('create claim', '/payer-ops/claims', { patientId, payerSchemeId: schemeId, preauthId: preId, claimNo: `CLM-${stamp}`, claimedAmountInr: 45000 });
await patchCheck('settle claim', `/payer-ops/claims/${claimId}/status`, { status: 'SETTLED', settledAmountInr: 42000 }, 'SETTLED');
const denId = await createCheck('record denial', '/payer-ops/denials', { claimId, denialCode: 'D01', denialReason: 'Documentation', deniedAmountInr: 3000 });
await patchCheck('resolve denial', `/payer-ops/denials/${denId}/status`, { status: 'RESOLVED', appealNotes: 'Documents submitted' }, 'RESOLVED');
const setlId = await createCheck('record settlement', '/payer-ops/settlements', { claimId, settlementRef: `SET-${stamp}`, settledAmountInr: 42000, tdsInr: 420 });
await patchCheck('complete settlement', `/payer-ops/settlements/${setlId}/status`, { status: 'SETTLED' }, 'SETTLED');
const estId = await createCheck('issue price estimate', '/payer-ops/price-estimates', { patientId, packageId: pkgId, estimateAmountInr: 45000, validUntil: future, notes: 'QA estimate' });
await patchCheck('accept price estimate', `/payer-ops/price-estimates/${estId}/status`, { status: 'ACCEPTED' }, 'ACCEPTED');
await summaryCheck('Payer ops summary', '/payer-ops/summary');

// 11. Supply plus
const venId = await createCheck('create vendor', '/supply-plus/vendors', { vendorName: `QA Vendor ${stamp}`, gstin: '29ABCDE1234F1Z5', drugLicenceNo: `DL-${stamp}`, licenceValidUntil: future });
await patchCheck('verify vendor', `/supply-plus/vendors/${venId}/status`, { status: 'VERIFIED', gstin: '29ABCDE1234F1Z5', drugLicenceNo: `DL-${stamp}` }, 'VERIFIED');
const tendId = await createCheck('create tender', '/supply-plus/tenders', { tenderNo: `TND-${stamp}`, title: 'QA Tender', category: 'DRUGS', estimatedValueInr: 100000, closingDate: future });
await patchCheck('publish tender', `/supply-plus/tenders/${tendId}/status`, { status: 'PUBLISHED' }, 'PUBLISHED');
const rcId = await createCheck('create rate contract', '/supply-plus/rate-contracts', { vendorName: 'QA Vendor', itemName: 'Paracetamol', rateInr: 2.5, validFrom: today, validUntil: future });
await patchCheck('terminate rate contract', `/supply-plus/rate-contracts/${rcId}/status`, { status: 'TERMINATED' }, 'TERMINATED');
const grnId = await createCheck('create GRN', '/supply-plus/grns', { grnNo: `GRN-${stamp}`, poNo: `PO-${stamp}`, vendorName: 'QA Vendor', receivedDate: today, totalValueInr: 10000, gstInr: 1200 });
await patchCheck('verify GRN', `/supply-plus/grns/${grnId}/status`, { status: 'VERIFIED' }, 'VERIFIED');
const sretId = await createCheck('create purchase return', '/supply-plus/returns', { grnId, itemName: 'Paracetamol', quantity: 10, reason: 'Damaged', creditNoteInr: 500 });
await patchCheck('approve purchase return', `/supply-plus/returns/${sretId}/status`, { status: 'APPROVED' }, 'APPROVED');
const coldId = await createCheck('log cold chain', '/supply-plus/cold-chain', { location: 'Vaccine Fridge', minTempC: 2, maxTempC: 8, recordedAt: nowIso, excursion: false });
await patchCheck('update cold chain', `/supply-plus/cold-chain/${coldId}/status`, { status: 'OK' }, 'OK');
const consId = await createCheck('create consignment', '/supply-plus/consignments', { vendorName: 'QA Vendor', itemName: 'Stent', batchNo: `B-${stamp}`, quantity: 5 });
await patchCheck('update consignment', `/supply-plus/consignments/${consId}/status`, { status: 'PARTIAL', consumedQty: 2 }, 'PARTIAL');
const itcId = await createCheck('create ITC reconciliation', '/supply-plus/itc-reconciliation', { period: '2026-12', booksTaxInr: 12000, portalTaxInr: 12000 });
await patchCheck('reconcile ITC', `/supply-plus/itc-reconciliation/${itcId}/status`, { status: 'RECONCILED' }, 'RECONCILED');
await summaryCheck('Supply plus summary', '/supply-plus/summary');

// 12. Facilities ops
const lauId = await createCheck('create laundry batch', '/facilities-ops/laundry', { batchNo: `L-${stamp}`, linenType: 'BEDSHEET', soiledCount: 50, cleanCount: 0, receivedAt: nowIso });
await patchCheck('dispatch laundry batch', `/facilities-ops/laundry/${lauId}/status`, { status: 'DISPATCHED', cleanCount: 50, completedAt: nowIso }, 'DISPATCHED');
const engId = await createCheck('create engineering work order', '/facilities-ops/engineering', { assetOrArea: 'ICU', category: 'HVAC', issue: 'AC not cooling', priority: 'HIGH' });
await patchCheck('resolve engineering work order', `/facilities-ops/engineering/${engId}/status`, { status: 'RESOLVED', resolvedAt: nowIso, downtimeMinutes: 30 }, 'RESOLVED');
const gasId = await createCheck('record medical gas check', '/facilities-ops/medical-gas', { location: 'ICU', gasType: 'OXYGEN', pressureBar: 4.5, checkedBy: actor, checkedAt: nowIso, status: 'OK' });
await patchCheck('update medical gas check', `/facilities-ops/medical-gas/${gasId}/status`, { status: 'OK', pressureBar: 4.5 }, 'OK');
const fireId = await createCheck('record fire drill', '/facilities-ops/fire-drills', { drillDate: today, conductedBy: 'QA Safety', evacuationTimeSec: 120, participants: 50, status: 'COMPLETED', findings: 'Good' });
await patchCheck('follow up fire drill', `/facilities-ops/fire-drills/${fireId}/status`, { status: 'FOLLOW_UP', findings: 'Training needed' }, 'FOLLOW_UP');
const gpId = await createCheck('issue gate pass', '/facilities-ops/gate-passes', { passType: 'VISITOR', passNo: `GP-${stamp}`, personName: 'QA Visitor', purpose: 'Visit', validFrom: nowIso, validUntil: futureIso });
await patchCheck('enter gate pass', `/facilities-ops/gate-passes/${gpId}/status`, { status: 'ENTERED' }, 'ENTERED');
const hdId = await createCheck('create helpdesk ticket', '/facilities-ops/helpdesk', { category: 'IT', title: 'Printer issue', description: 'Not printing', priority: 'MEDIUM', raisedBy: actor });
await patchCheck('resolve helpdesk ticket', `/facilities-ops/helpdesk/${hdId}/status`, { status: 'RESOLVED', resolvedAt: nowIso }, 'RESOLVED');
const callId = await createCheck('log call centre call', '/facilities-ops/call-centre', { callerPhone: '9999999999', callerName: 'QA Caller', callType: 'APPOINTMENT', languageCode: 'hi', agentId: actor, loggedAt: nowIso });
await patchCheck('close call centre call', `/facilities-ops/call-centre/${callId}/status`, { status: 'CLOSED' }, 'CLOSED');
await summaryCheck('Facilities ops summary', '/facilities-ops/summary');

// 13. HR plus
const rosId = await createCheck('create duty roster', '/hr-plus/roster', { staffName: 'QA Nurse', department: 'Nursing', roleCode: 'NURSE', shiftDate: today, shiftCode: 'MORNING' });
await patchCheck('publish duty roster', `/hr-plus/roster/${rosId}/status`, { status: 'PUBLISHED' }, 'PUBLISHED');
const dhId = await createCheck('record duty hours', '/hr-plus/duty-hours', { staffName: 'QA Nurse', workDate: today, hoursWorked: 8, overtimeHours: 0, nightShift: false });
await patchCheck('approve duty hours', `/hr-plus/duty-hours/${dhId}/status`, { status: 'APPROVED' }, 'APPROVED');
const credId = await createCheck('create credentialing record', '/hr-plus/credentialing', { staffName: 'Dr QA', councilRegNo: `REG-${stamp}`, qualification: 'MBBS', specialty: 'Internal Medicine', privileges: 'OPD', validUntil: future });
await patchCheck('verify credentialing', `/hr-plus/credentialing/${credId}/status`, { status: 'VERIFIED', verifiedBy: actor }, 'VERIFIED');
const trnId = await createCheck('create training record', '/hr-plus/training', { staffName: 'QA Nurse', courseName: 'BLS', category: 'CLINICAL', completedOn: today, scorePct: 90 });
await patchCheck('complete training', `/hr-plus/training/${trnId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
const ehId = await createCheck('create employee health record', '/hr-plus/employee-health', { staffName: 'QA Nurse', recordType: 'IMMUNISATION', details: 'Hep B', dueDate: future });
await patchCheck('clear employee health', `/hr-plus/employee-health/${ehId}/status`, { status: 'CLEARED', clearedBy: actor }, 'CLEARED');
const bioId = await createCheck('record biometric attendance', '/hr-plus/biometric', { staffName: 'QA Nurse', punchIn: nowIso, punchOut: futureIso, deviceCode: `BIO-${stamp}` });
await patchCheck('update biometric attendance', `/hr-plus/biometric/${bioId}/status`, { status: 'PRESENT' }, 'PRESENT');
const payId = await createCheck('create payroll run', '/hr-plus/payroll-runs', { periodMonth: '2026-12', totalGrossInr: 500000, totalPfInr: 30000, totalEsiInr: 5000, totalPtInr: 1000, totalTdsInr: 20000 });
await patchCheck('approve payroll run', `/hr-plus/payroll-runs/${payId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
await summaryCheck('HR plus summary', '/hr-plus/summary');

// 14. Patient plus
const passId = await createCheck('issue attendant pass', '/patient-plus/attendant-passes', { patientId, attendantName: 'QA Attendant', relation: 'SPOUSE', phone: '9999999999', passCode: `PASS-${stamp}`, ward: 'QA Ward', validFrom: nowIso, validUntil: futureIso });
await patchCheck('activate attendant pass', `/patient-plus/attendant-passes/${passId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const intlId = await createCheck('open international desk case', '/patient-plus/international-desk', { patientName: 'QA International', country: 'Kenya', passportNo: `P${stamp}`, languageCode: 'en', serviceRequested: 'Cardiology', coordinatorId: actor });
await patchCheck('progress international case', `/patient-plus/international-desk/${intlId}/status`, { status: 'IN_PROGRESS', coordinatorId: actor }, 'IN_PROGRESS');
const priceId = await createCheck('publish price item', '/patient-plus/price-transparency', { itemOrPackage: 'QA Package', category: 'SURGERY', indicativePriceInr: 45000, notes: 'Indicative' });
await patchCheck('unpublish price item', `/patient-plus/price-transparency/${priceId}/status`, { status: 'UNPUBLISHED' }, 'UNPUBLISHED');
const qwId = await createCheck('create queue wait comms', '/patient-plus/queue-wait', { patientId, tokenNo: `T-${stamp}`, department: 'OPD', estimatedWaitMinutes: 20, channel: 'DISPLAY' });
await patchCheck('notify queue wait', `/patient-plus/queue-wait/${qwId}/status`, { status: 'NOTIFIED', notifiedAt: nowIso }, 'NOTIFIED');
const eduId = await createCheck('send patient education', '/patient-plus/education', { patientId, topic: 'Diabetes diet', languageCode: 'hi', channel: 'PORTAL' });
await patchCheck('acknowledge patient education', `/patient-plus/education/${eduId}/status`, { status: 'ACKNOWLEDGED' }, 'ACKNOWLEDGED');
const hcId = await createCheck('request home care', '/patient-plus/home-care', { patientId, serviceType: 'HOME_COLLECTION', address: 'QA Address' });
await patchCheck('assign home care', `/patient-plus/home-care/${hcId}/status`, { status: 'ASSIGNED', assignedTo: actor }, 'ASSIGNED');
await summaryCheck('Patient plus summary', '/patient-plus/summary');

// Permission scoping
const viewerHitl = await request('POST', '/hitl/requests', viewer, { domain: 'CLINICAL', entityType: 'NOTE', title: 'denied' });
check('viewer HITL write denied', [401, 403].includes(viewerHitl.status), `${viewerHitl.status}`);
const viewerPayer = await request('POST', '/payer-ops/schemes', viewer, { payerCode: `DENY-${stamp}`, payerName: 'denied', payerType: 'TPA' });
check('viewer payer write denied', [401, 403].includes(viewerPayer.status), `${viewerPayer.status}`);

console.log(`\n${passed} passed, ${failed} failed`);
process.exit(failed === 0 ? 0 : 1);

