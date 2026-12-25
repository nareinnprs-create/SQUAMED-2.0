#!/usr/bin/env node
// Verifies 2026-12-25 India 2027 wave 5 modules end to end:
// community/outreach, infection/AMR/BMW, diagnostics, pharmacy compliance, migration/dual-run, AI operations.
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
const pharmacist = await login('pharmacy@demo.squamed.local');
const lab = await login('lab@demo.squamed.local');
const qms = await login('qms@demo.squamed.local');
const viewer = await login('viewer@demo.squamed.local');
check('admin login', Boolean(admin));
check('doctor login', Boolean(doctor));
check('nurse login', Boolean(nurse));
check('pharmacist login', Boolean(pharmacist));
check('lab login', Boolean(lab));
check('qms login', Boolean(qms));
check('viewer login', Boolean(viewer));
if (!admin || !doctor || !nurse || !pharmacist || !lab || !qms || !viewer) {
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

// 1. Community & outreach
const camp = await request('POST', '/community-ops/camps', nurse, {
  campCode: `QA-CAMP-${stamp}`,
  title: 'QA Health Camp',
  campType: 'SCREENING',
  location: 'Village Center',
  villageOrWard: 'Ward 1',
  plannedDate: today,
  expectedBeneficiaries: 50,
});
const campId = camp.json?.data?.id;
check('create outreach camp', [200, 201].includes(camp.status) && Boolean(campId), `${camp.status} ${camp.text.slice(0, 140)}`);
const campStatus = await request('PATCH', `/community-ops/camps/${campId}/status`, nurse, { status: 'COMPLETED', actualBeneficiaries: 45 });
check('complete outreach camp', campStatus.status === 200 && campStatus.json?.data?.status === 'COMPLETED', `${campStatus.status} ${campStatus.text.slice(0, 140)}`);
const screening = await request('POST', '/community-ops/screenings', nurse, {
  campId,
  name: 'QA Person',
  age: 45,
  gender: 'FEMALE',
  phone: '9999999999',
  screeningType: 'BP',
  findings: 'BP 150/95',
  riskLevel: 'HIGH',
  referred: true,
  screenedAt: nowIso,
});
check('record community screening', [200, 201].includes(screening.status), `${screening.status} ${screening.text.slice(0, 140)}`);
const homeVisit = await request('POST', '/community-ops/home-visits', nurse, {
  patientId,
  visitDate: today,
  careType: 'NURSING',
  caregiverName: 'QA Caregiver',
  vitals: { bp: '120/80' },
  servicesProvided: 'Dressing',
});
const homeVisitId = homeVisit.json?.data?.id;
check('create home care visit', [200, 201].includes(homeVisit.status) && Boolean(homeVisitId), `${homeVisit.status} ${homeVisit.text.slice(0, 140)}`);
const homeVisitStatus = await request('PATCH', `/community-ops/home-visits/${homeVisitId}/status`, nurse, { status: 'COMPLETED' });
check('complete home care visit', homeVisitStatus.status === 200 && homeVisitStatus.json?.data?.status === 'COMPLETED', `${homeVisitStatus.status}`);
const partner = await request('POST', '/community-ops/partners', admin, {
  name: `QA PHC ${stamp}`,
  partnerType: 'PHC',
  contactPerson: 'QA Contact',
  phone: '9999999999',
  address: 'Village',
  city: 'Pune',
});
const partnerId = partner.json?.data?.id;
check('create referral partner', [200, 201].includes(partner.status) && Boolean(partnerId), `${partner.status} ${partner.text.slice(0, 140)}`);
const referral = await request('POST', '/community-ops/referrals', nurse, { patientId, partnerId, direction: 'OUTBOUND', reason: 'Specialist consult' });
const referralId = referral.json?.data?.id;
check('create referral tracking', [200, 201].includes(referral.status) && Boolean(referralId), `${referral.status} ${referral.text.slice(0, 140)}`);
const referralStatus = await request('PATCH', `/community-ops/referrals/${referralId}/status`, nurse, { status: 'ACCEPTED' });
check('accept referral', referralStatus.status === 200 && referralStatus.json?.data?.status === 'ACCEPTED', `${referralStatus.status}`);
const communitySummary = await request('GET', '/community-ops/summary', nurse);
check('community summary', communitySummary.status === 200, `${communitySummary.status}`);

// 2. Infection / AMR / BMW
const hai = await request('POST', '/infection-ops/hai', nurse, {
  patientId,
  infectionType: 'CAUTI',
  organism: 'E. coli',
  specimenDate: today,
  status: 'CONFIRMED',
  isolationRequired: true,
});
const haiId = hai.json?.data?.id;
check('record HAI surveillance', [200, 201].includes(hai.status) && Boolean(haiId), `${hai.status} ${hai.text.slice(0, 140)}`);
const isolation = await request('POST', '/infection-ops/isolation', nurse, { patientId, precautionType: 'CONTACT', reason: 'MDRO', startDate: today });
const isolationId = isolation.json?.data?.id;
check('start isolation precaution', [200, 201].includes(isolation.status) && Boolean(isolationId), `${isolation.status} ${isolation.text.slice(0, 140)}`);
const amr = await request('POST', '/infection-ops/amr', doctor, { patientId, antibioticName: 'Meropenem', indication: 'Sepsis', cultureSent: true, deEscalationPlanned: true, durationDays: 7 });
const amrId = amr.json?.data?.id;
check('create AMR stewardship review', [200, 201].includes(amr.status) && Boolean(amrId), `${amr.status} ${amr.text.slice(0, 140)}`);
const amrStatus = await request('PATCH', `/infection-ops/amr/${amrId}/status`, doctor, { status: 'APPROVED' });
check('approve AMR review', amrStatus.status === 200 && amrStatus.json?.data?.status === 'APPROVED', `${amrStatus.status}`);
const bmw = await request('POST', '/infection-ops/bmw', admin, { category: 'YELLOW', weightKg: 12.5, bagsCount: 3, collectedAt: today, vendorName: 'QA BMW Vendor', manifestNumber: `QA-MAN-${stamp}` });
check('record BMW collection', [200, 201].includes(bmw.status), `${bmw.status} ${bmw.text.slice(0, 140)}`);
const needle = await request('POST', '/infection-ops/needle-stick', nurse, { staffName: 'QA Nurse', department: 'ICU', exposureDate: today, injuryType: 'Needle stick', pepStarted: true });
check('report needle-stick exposure', [200, 201].includes(needle.status), `${needle.status} ${needle.text.slice(0, 140)}`);
const disinfection = await request('POST', '/infection-ops/disinfection-audits', qms, { area: 'ICU', auditDate: today, score: 92, checklist: { items: 5 }, status: 'PASS' });
check('record disinfection audit', [200, 201].includes(disinfection.status), `${disinfection.status} ${disinfection.text.slice(0, 140)}`);
const infectionSummary = await request('GET', '/infection-ops/summary', nurse);
check('infection summary', infectionSummary.status === 200, `${infectionSummary.status}`);

// 3. Diagnostics
const eqas = await request('POST', '/diagnostics-ops/eqas', lab, { labSection: 'Biochemistry', analyte: 'Glucose', cyclePeriod: '2026-Q4', resultValue: 100, targetValue: 98, deviationPct: 2.0, status: 'ACCEPTABLE' });
const eqasId = eqas.json?.data?.id;
check('record EQAS', [200, 201].includes(eqas.status) && Boolean(eqasId), `${eqas.status} ${eqas.text.slice(0, 140)}`);
const homeCollection = await request('POST', '/diagnostics-ops/home-collections', lab, { patientId, collectorName: 'QA Phlebotomist', address: '12 Main St', city: 'Pune', pincode: '411001', scheduledAt: nowIso });
const homeCollectionId = homeCollection.json?.data?.id;
check('schedule home collection', [200, 201].includes(homeCollection.status) && Boolean(homeCollectionId), `${homeCollection.status} ${homeCollection.text.slice(0, 140)}`);
const homeCollected = await request('PATCH', `/diagnostics-ops/home-collections/${homeCollectionId}/status`, lab, { status: 'COLLECTED', collectedAt: nowIso, specimenCount: 2 });
check('mark home collection collected', homeCollected.status === 200 && homeCollected.json?.data?.status === 'COLLECTED', `${homeCollected.status} ${homeCollected.text.slice(0, 140)}`);
const outsourced = await request('POST', '/diagnostics-ops/outsourced', lab, { patientId, partnerLabName: 'QA Reference Lab', testName: 'Special assay', sentAt: nowIso, expectedAt: nowIso });
const outsourcedId = outsourced.json?.data?.id;
check('send outsourced lab test', [200, 201].includes(outsourced.status) && Boolean(outsourcedId), `${outsourced.status} ${outsourced.text.slice(0, 140)}`);
const outsourcedReceived = await request('PATCH', `/diagnostics-ops/outsourced/${outsourcedId}/status`, lab, { status: 'RECEIVED', receivedAt: nowIso, reportReference: `QA-REP-${stamp}` });
check('receive outsourced lab report', outsourcedReceived.status === 200 && outsourcedReceived.json?.data?.status === 'RECEIVED', `${outsourcedReceived.status} ${outsourcedReceived.text.slice(0, 140)}`);
const amc = await request('POST', '/diagnostics-ops/amc', lab, { analyzerName: 'Cobas', serialNumber: `QA-SN-${stamp}`, vendorName: 'Roche', amcStart: today, amcEnd: future, status: 'ACTIVE' });
check('create analyzer AMC', [200, 201].includes(amc.status), `${amc.status} ${amc.text.slice(0, 140)}`);
const trace = await request('POST', '/diagnostics-ops/traceability', lab, { barcode: `QA-BAR-${stamp}`, specimenType: 'Blood', collectedBy: 'QA Phlebotomist', collectedAt: nowIso, status: 'COLLECTED' });
const traceId = trace.json?.data?.id;
check('create sample traceability', [200, 201].includes(trace.status) && Boolean(traceId), `${trace.status} ${trace.text.slice(0, 140)}`);
const traceStatus = await request('PATCH', `/diagnostics-ops/traceability/${traceId}/status`, lab, { status: 'RECEIVED', receivedAt: nowIso });
check('update sample traceability', traceStatus.status === 200 && traceStatus.json?.data?.status === 'RECEIVED', `${traceStatus.status}`);
const critical = await request('POST', '/diagnostics-ops/critical-closures', lab, { patientId, testName: 'Potassium', resultValue: '6.8', criticalFlag: true });
const criticalId = critical.json?.data?.id;
check('create critical result closure', [200, 201].includes(critical.status) && Boolean(criticalId), `${critical.status} ${critical.text.slice(0, 140)}`);
const criticalCalled = await request('PATCH', `/diagnostics-ops/critical-closures/${criticalId}/status`, lab, { status: 'CALLED', calledTo: 'Dr QA', calledAt: nowIso });
check('mark critical result called', criticalCalled.status === 200 && criticalCalled.json?.data?.status === 'CALLED', `${criticalCalled.status} ${criticalCalled.text.slice(0, 140)}`);
const diagSummary = await request('GET', '/diagnostics-ops/summary', lab);
check('diagnostics summary', diagSummary.status === 200, `${diagSummary.status}`);

// 4. Pharmacy compliance
const adr = await request('POST', '/pharmacy-ops/adr', pharmacist, { patientId, drugName: 'Ceftriaxone', batchNumber: `QA-${stamp}`, reactionDescription: 'Rash', severity: 'MODERATE', seriousness: 'NON_SERIOUS', reporterName: 'QA Pharmacist' });
const adrId = adr.json?.data?.id;
check('create ADR report', [200, 201].includes(adr.status) && Boolean(adrId), `${adr.status} ${adr.text.slice(0, 140)}`);
const adrSubmitted = await request('PATCH', `/pharmacy-ops/adr/${adrId}/status`, pharmacist, { status: 'SUBMITTED', pvpiReference: `QA-PVPI-${stamp}` });
check('submit ADR to PvPI', adrSubmitted.status === 200 && adrSubmitted.json?.data?.status === 'SUBMITTED', `${adrSubmitted.status} ${adrSubmitted.text.slice(0, 140)}`);
const recall = await request('POST', '/pharmacy-ops/recalls', pharmacist, { drugName: 'QA Drug', batchNumber: `QA-${stamp}`, manufacturer: 'QA Pharma', recallClass: 'CLASS_II', reason: 'Subpotent', affectedQuantity: 100 });
const recallId = recall.json?.data?.id;
check('open drug recall', [200, 201].includes(recall.status) && Boolean(recallId), `${recall.status} ${recall.text.slice(0, 140)}`);
const recallStatus = await request('PATCH', `/pharmacy-ops/recalls/${recallId}/status`, pharmacist, { status: 'QUARANTINED', recoveredQuantity: 100 });
check('quarantine recalled drug', recallStatus.status === 200 && recallStatus.json?.data?.status === 'QUARANTINED', `${recallStatus.status}`);
const quarantine = await request('POST', '/pharmacy-ops/quarantine', pharmacist, { drugName: 'QA Drug', batchNumber: `QA-${stamp}`, expiryDate: today, quantity: 10, location: 'MAIN' });
const quarantineId = quarantine.json?.data?.id;
check('quarantine expired stock', [200, 201].includes(quarantine.status) && Boolean(quarantineId), `${quarantine.status} ${quarantine.text.slice(0, 140)}`);
const quarantineStatus = await request('PATCH', `/pharmacy-ops/quarantine/${quarantineId}/status`, pharmacist, { status: 'DESTROYED', actionDate: today });
check('dispose quarantined stock', quarantineStatus.status === 200 && quarantineStatus.json?.data?.status === 'DESTROYED', `${quarantineStatus.status}`);
const controlled = await request('POST', '/pharmacy-ops/controlled-audits', pharmacist, { registerType: 'NDPS', auditDate: today, openingBalance: 100, receivedQty: 50, dispensedQty: 30, closingBalance: 120, variance: 0, auditedBy: 'QA Pharmacist' });
const controlledId = controlled.json?.data?.id;
check('create controlled substance audit', [200, 201].includes(controlled.status) && Boolean(controlledId), `${controlled.status} ${controlled.text.slice(0, 140)}`);
const controlledStatus = await request('PATCH', `/pharmacy-ops/controlled-audits/${controlledId}/status`, pharmacist, { status: 'BALANCED' });
check('balance controlled audit', controlledStatus.status === 200 && controlledStatus.json?.data?.status === 'BALANCED', `${controlledStatus.status}`);
const substitution = await request('POST', '/pharmacy-ops/substitutions', pharmacist, { patientId, prescribedDrug: 'Brand A', substitutedDrug: 'Jan Aushadhi A', janAushadhi: true, priceSavedInr: 120, doctorApproval: true });
const substitutionId = substitution.json?.data?.id;
check('create generic substitution', [200, 201].includes(substitution.status) && Boolean(substitutionId), `${substitution.status} ${substitution.text.slice(0, 140)}`);
const substitutionStatus = await request('PATCH', `/pharmacy-ops/substitutions/${substitutionId}/status`, pharmacist, { status: 'APPROVED', doctorApproval: true });
check('approve generic substitution', substitutionStatus.status === 200 && substitutionStatus.json?.data?.status === 'APPROVED', `${substitutionStatus.status}`);
const coldChain = await request('POST', '/pharmacy-ops/cold-chain', pharmacist, { location: 'MAIN', equipmentName: 'Fridge 1', temperatureC: 5, minC: 2, maxC: 8, recordedAt: nowIso, status: 'OK' });
check('record cold-chain log', [200, 201].includes(coldChain.status), `${coldChain.status} ${coldChain.text.slice(0, 140)}`);
const pharmSummary = await request('GET', '/pharmacy-ops/summary', pharmacist);
check('pharmacy compliance summary', pharmSummary.status === 200, `${pharmSummary.status}`);

// 5. Migration / dual-run
const mapping = await request('POST', '/migration-ops/mappings', admin, { sourceSystem: 'LegacyHIS', entityType: 'PATIENT', sourceField: 'PAT_ID', targetField: 'patientId', transformRule: 'trim', status: 'DRAFT' });
const mappingId = mapping.json?.data?.id;
check('create source mapping', [200, 201].includes(mapping.status) && Boolean(mappingId), `${mapping.status} ${mapping.text.slice(0, 140)}`);
const mappingStatus = await request('PATCH', `/migration-ops/mappings/${mappingId}/status`, admin, { status: 'APPROVED' });
check('approve source mapping', mappingStatus.status === 200 && mappingStatus.json?.data?.status === 'APPROVED', `${mappingStatus.status}`);
const batch = await request('POST', '/migration-ops/batches', admin, { batchNumber: `QA-BATCH-${stamp}`, sourceSystem: 'LegacyHIS', entityType: 'PATIENT', totalRows: 100 });
const batchId = batch.json?.data?.id;
check('create migration batch', [200, 201].includes(batch.status) && Boolean(batchId), `${batch.status} ${batch.text.slice(0, 140)}`);
const batchStatus = await request('PATCH', `/migration-ops/batches/${batchId}/status`, admin, { status: 'COMPLETED', processedRows: 100, succeededRows: 98, failedRows: 2, completedAt: nowIso });
check('complete migration batch', batchStatus.status === 200 && batchStatus.json?.data?.status === 'COMPLETED', `${batchStatus.status} ${batchStatus.text.slice(0, 140)}`);
const rowError = await request('POST', '/migration-ops/errors', admin, { batchId, rowNumber: 5, sourceKey: 'P5', errorMessage: 'Invalid DOB', payload: {} });
const rowErrorId = rowError.json?.data?.id;
check('create migration row error', [200, 201].includes(rowError.status) && Boolean(rowErrorId), `${rowError.status} ${rowError.text.slice(0, 140)}`);
const rowErrorStatus = await request('PATCH', `/migration-ops/errors/${rowErrorId}/status`, admin, { status: 'RESOLVED', notes: 'Fixed' });
check('resolve migration row error', rowErrorStatus.status === 200 && rowErrorStatus.json?.data?.status === 'RESOLVED', `${rowErrorStatus.status}`);
const dualRun = await request('POST', '/migration-ops/dual-run', admin, { comparisonDate: today, module: 'BILLING', sourceTotal: 100000, targetTotal: 98000, notes: 'QA dual run' });
const dualRunId = dualRun.json?.data?.id;
check('create dual-run comparison', [200, 201].includes(dualRun.status) && Boolean(dualRunId), `${dualRun.status} ${dualRun.text.slice(0, 140)}`);
const dualRunStatus = await request('PATCH', `/migration-ops/dual-run/${dualRunId}/status`, admin, { status: 'REVIEW', reviewedBy: admin ? undefined : undefined, notes: 'QA review' });
check('mark dual-run variance review', dualRunStatus.status === 200 && dualRunStatus.json?.data?.status === 'REVIEW', `${dualRunStatus.status} ${dualRunStatus.text.slice(0, 140)}`);
const cutover = await request('POST', '/migration-ops/cutover', admin, { goLiveDate: future, itemCode: 'QA-CUT-1', itemName: 'Patient migration signoff', category: 'DATA', owner: 'QA Lead', dueDate: future });
const cutoverId = cutover.json?.data?.id;
check('create cutover checklist item', [200, 201].includes(cutover.status) && Boolean(cutoverId), `${cutover.status} ${cutover.text.slice(0, 140)}`);
const cutoverStatus = await request('PATCH', `/migration-ops/cutover/${cutoverId}/status`, admin, { status: 'COMPLETED', evidenceReference: `QA-EV-${stamp}` });
check('complete cutover item', cutoverStatus.status === 200 && cutoverStatus.json?.data?.status === 'COMPLETED', `${cutoverStatus.status}`);
const rollback = await request('POST', '/migration-ops/rollback-plans', admin, { planName: `QA Rollback ${stamp}`, triggerCondition: 'Critical billing mismatch', rollbackSteps: ['Stop imports', 'Restore backup'] });
const rollbackId = rollback.json?.data?.id;
check('create rollback plan', [200, 201].includes(rollback.status) && Boolean(rollbackId), `${rollback.status} ${rollback.text.slice(0, 140)}`);
const rollbackStatus = await request('PATCH', `/migration-ops/rollback-plans/${rollbackId}/status`, admin, { status: 'TESTED', testedAt: nowIso });
check('test rollback plan', rollbackStatus.status === 200 && rollbackStatus.json?.data?.status === 'TESTED', `${rollbackStatus.status}`);
const migrationSummary = await request('GET', '/migration-ops/summary', admin);
check('migration summary', migrationSummary.status === 200, `${migrationSummary.status}`);

// 6. AI operations
const aiRun = await request('POST', '/ai-ops/agents/run', admin, { agentCode: 'DENIAL_RISK', triggerType: 'MANUAL', input: { claimAmount: 100000, denialHistory: 2, payer: 'TPA' } });
const aiRunInsights = aiRun.json?.data?.insights ?? [];
check('run denial risk agent', [200, 201].includes(aiRun.status) && aiRunInsights.length >= 1, `${aiRun.status} ${aiRun.text.slice(0, 160)}`);
const insightId = aiRunInsights[0]?.id;
const insightStatus = await request('PATCH', `/ai-ops/insights/${insightId}/status`, admin, { status: 'ACKNOWLEDGED', notes: 'QA acknowledged' });
check('acknowledge AI insight', insightStatus.status === 200 && insightStatus.json?.data?.status === 'ACKNOWLEDGED', `${insightStatus.status}`);
const noShowRun = await request('POST', '/ai-ops/agents/run', admin, { agentCode: 'NO_SHOW', triggerType: 'MANUAL', input: { daysToAppointment: 2, historicalNoShowRate: 0.3 } });
check('run no-show agent', [200, 201].includes(noShowRun.status) && (noShowRun.json?.data?.insights?.length ?? 0) >= 1, `${noShowRun.status} ${noShowRun.text.slice(0, 160)}`);
const runs = await request('GET', '/ai-ops/runs', admin);
check('list AI agent runs', runs.status === 200 && Array.isArray(runs.json?.data), `${runs.status}`);
const audit = await request('GET', '/ai-ops/audit', admin);
check('list AI operations audit', audit.status === 200 && Array.isArray(audit.json?.data), `${audit.status}`);
const aiSummary = await request('GET', '/ai-ops/summary', admin);
check('AI operations summary', aiSummary.status === 200, `${aiSummary.status}`);

// Permission scoping
const viewerCamp = await request('POST', '/community-ops/camps', viewer, { title: 'denied' });
check('viewer community write denied', [401, 403].includes(viewerCamp.status), `${viewerCamp.status}`);
const viewerAiRun = await request('POST', '/ai-ops/agents/run', viewer, { agentCode: 'DENIAL_RISK' });
check('viewer AI agent run denied', [401, 403].includes(viewerAiRun.status), `${viewerAiRun.status}`);

console.log(`\n${passed} passed, ${failed} failed`);
process.exit(failed === 0 ? 0 : 1);
