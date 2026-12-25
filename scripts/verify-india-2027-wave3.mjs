#!/usr/bin/env node
// Verifies 2026-12-25 India 2027 wave 3 modules end to end:
// RCM/denial/AR, maternity/L&D/NICU, transfusion/hemovigilance, critical care, group operations.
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
const superAdmin = await login('admin@squamed.local', 'Admin@12345');
const doctor = await login('doctor@demo.squamed.local');
const billing = await login('billing@demo.squamed.local');
const lab = await login('lab@demo.squamed.local');
const groupAdmin = await login('group.admin@demo.squamed.local');
const viewer = await login('viewer@demo.squamed.local');
check('admin login', Boolean(admin));
check('doctor login', Boolean(doctor));
check('billing login', Boolean(billing));
check('lab login', Boolean(lab));
check('group admin login', Boolean(groupAdmin));
check('viewer login', Boolean(viewer));
if (!admin || !doctor || !billing || !lab || !groupAdmin || !viewer) {
  console.log(`\n${passed} passed, ${failed} failed`);
  process.exit(1);
}

const patients = await request('GET', '/patients?page=0&size=1', admin);
const patientId = patients.json?.data?.[0]?.id;
const hospitals = await request('GET', '/hospital-config/hospitals', superAdmin ?? admin);
const hospitalIds = (hospitals.json?.data ?? []).map((h) => h.id).filter(Boolean);
check('patient available', Boolean(patientId));
check('hospitals available', hospitalIds.length >= 2, `count=${hospitalIds.length}`);
if (!patientId || hospitalIds.length < 2) {
  console.log(`\n${passed} passed, ${failed} failed`);
  process.exit(1);
}
const stamp = Date.now();
const today = new Date().toISOString().slice(0, 10);
const future = new Date(stamp + 365 * 86400000).toISOString().slice(0, 10);
const nowIso = new Date().toISOString();
const groupId = '11111111-1111-4111-8111-111111111111';

// 1. RCM / denial / AR
const schemes = await request('GET', '/rcm-ops/schemes', billing);
check('RCM schemes', schemes.status === 200 && (schemes.json?.data?.length ?? 0) >= 7, `HTTP ${schemes.status}`);
const preauth = await request('POST', '/rcm-ops/preauths', billing, {
  patientId,
  schemeCode: 'PM_JAY',
  packageCode: 'PMJAY-CARD-001',
  diagnosis: 'CAD',
  estimatedCostInr: 50000,
});
const preauthId = preauth.json?.data?.id;
check('create preauth', [200, 201].includes(preauth.status) && Boolean(preauthId), `${preauth.status} ${preauth.text.slice(0, 140)}`);
const preauthStatus = await request('PATCH', `/rcm-ops/preauths/${preauthId}/status`, admin, {
  status: 'APPROVED',
  referenceNumber: `QA-PA-${stamp}`,
  approvedAmountInr: 45000,
});
check('approve preauth', preauthStatus.status === 200 && preauthStatus.json?.data?.status === 'APPROVED', `${preauthStatus.status} ${preauthStatus.text.slice(0, 140)}`);
const claim = await request('POST', '/rcm-ops/claims', billing, {
  patientId,
  schemeCode: 'PM_JAY',
  claimAmountInr: 45000,
  claimNumber: `QA-CLM-${stamp}`,
});
const claimId = claim.json?.data?.id;
check('create claim', [200, 201].includes(claim.status) && Boolean(claimId), `${claim.status} ${claim.text.slice(0, 140)}`);
const claimStatus = await request('PATCH', `/rcm-ops/claims/${claimId}/status`, admin, { status: 'APPROVED', approvedAmountInr: 40000, shortfallInr: 5000 });
check('approve claim', claimStatus.status === 200 && claimStatus.json?.data?.status === 'APPROVED', `${claimStatus.status} ${claimStatus.text.slice(0, 140)}`);
const settle = await request('POST', `/rcm-ops/claims/${claimId}/settle`, admin, { settledAmount: 40000 });
check('settle claim', settle.status === 200 && settle.json?.data?.status === 'SETTLED', `${settle.status} ${settle.text.slice(0, 140)}`);
const appeal = await request('POST', '/rcm-ops/appeals', billing, { claimId, reasonCode: 'DOC_MISSING', reason: `QA appeal ${stamp}` });
const appealId = appeal.json?.data?.id;
check('create denial appeal', [200, 201].includes(appeal.status) && Boolean(appealId), `${appeal.status} ${appeal.text.slice(0, 140)}`);
const appealDecision = await request('PATCH', `/rcm-ops/appeals/${appealId}/decision`, admin, { status: 'OVERTURNED', recoveredAmountInr: 5000 });
check('decide denial appeal', appealDecision.status === 200 && appealDecision.json?.data?.status === 'OVERTURNED', `${appealDecision.status} ${appealDecision.text.slice(0, 140)}`);
const ar = await request('POST', '/rcm-ops/ar', billing, { payerName: 'PM-JAY', outstandingInr: 5000, agingBucket: '31_60', nextActionDate: today });
const arId = ar.json?.data?.id;
check('create AR follow-up', [200, 201].includes(ar.status) && Boolean(arId), `${ar.status} ${ar.text.slice(0, 140)}`);
const arStatus = await request('PATCH', `/rcm-ops/ar/${arId}/status`, billing, { status: 'PROMISED' });
check('update AR follow-up', arStatus.status === 200 && arStatus.json?.data?.status === 'PROMISED', `${arStatus.status}`);
const rcmSummary = await request('GET', '/rcm-ops/summary', billing);
check('RCM summary', rcmSummary.status === 200, `${rcmSummary.status}`);

// 2. Maternity / L&D / NICU
const pregnancy = await request('POST', '/maternity-ops/pregnancies', doctor, {
  patientId,
  gravida: 2,
  para: 1,
  lmp: today,
  edd: future,
  riskFactors: ['GDM'],
  riskLevel: 'HIGH',
  notes: `QA high risk ${stamp}`,
});
const pregnancyId = pregnancy.json?.data?.id;
check('create high-risk pregnancy', [200, 201].includes(pregnancy.status) && Boolean(pregnancyId), `${pregnancy.status} ${pregnancy.text.slice(0, 140)}`);
const partogram = await request('POST', '/maternity-ops/partogram', doctor, {
  patientId,
  recordedAt: nowIso,
  cervicalDilationCm: 4,
  fetalHeartRate: 140,
  contractionsPer10Min: 3,
  membraneStatus: 'INTACT',
  bpSystolic: 120,
  bpDiastolic: 80,
});
check('add partogram record', [200, 201].includes(partogram.status), `${partogram.status} ${partogram.text.slice(0, 140)}`);
const delivery = await request('POST', '/maternity-ops/deliveries', doctor, {
  patientId,
  deliveryType: 'NORMAL',
  outcome: 'LIVE_BIRTH',
  babySex: 'FEMALE',
  birthWeightKg: 3.1,
  apgar1: 8,
  apgar5: 9,
  deliveredAt: nowIso,
  bloodLossMl: 200,
  placentaComplete: true,
});
check('record delivery', [200, 201].includes(delivery.status), `${delivery.status} ${delivery.text.slice(0, 140)}`);
const mtp = await request('POST', '/maternity-ops/mtp', doctor, {
  patientId,
  gestationWeeks: 8,
  indication: 'QA indication',
  method: 'MEDICAL',
  consentRecorded: true,
  pcPndtCompliant: true,
  performedAt: nowIso,
  performedBy: 'QA Doctor',
});
check('record MTP with PCPNDT flags', [200, 201].includes(mtp.status), `${mtp.status} ${mtp.text.slice(0, 140)}`);
const nicu = await request('POST', '/maternity-ops/nicu', doctor, {
  patientId,
  birthWeightKg: 2.1,
  gestationalAgeWeeks: 34,
  nicuLevel: 'LEVEL_II',
  admittedAt: nowIso,
  kmcStarted: true,
  immunizationDueDate: future,
});
const nicuId = nicu.json?.data?.id;
check('admit NICU', [200, 201].includes(nicu.status) && Boolean(nicuId), `${nicu.status} ${nicu.text.slice(0, 140)}`);
const nicuStatus = await request('PATCH', `/maternity-ops/nicu/${nicuId}/status`, doctor, { status: 'DISCHARGED' });
check('discharge NICU', nicuStatus.status === 200 && nicuStatus.json?.data?.status === 'DISCHARGED', `${nicuStatus.status} ${nicuStatus.text.slice(0, 140)}`);
const matSummary = await request('GET', '/maternity-ops/summary', doctor);
check('maternity summary', matSummary.status === 200, `${matSummary.status}`);

// 3. Transfusion / hemovigilance
const donor = await request('POST', '/transfusion/donors', lab, {
  name: `QA Donor ${stamp}`,
  phone: '9999999999',
  bloodGroup: 'O',
  rhFactor: 'POSITIVE',
  gender: 'MALE',
});
const donorId = donor.json?.data?.id;
check('register donor', [200, 201].includes(donor.status) && Boolean(donorId), `${donor.status} ${donor.text.slice(0, 140)}`);
const donation = await request('POST', '/transfusion/donations', lab, {
  donorId,
  bloodGroup: 'O',
  componentType: 'PRBC',
  collectionDate: today,
  expiryDate: future,
});
const donationId = donation.json?.data?.id;
check('record donation', [200, 201].includes(donation.status) && Boolean(donationId), `${donation.status} ${donation.text.slice(0, 140)}`);
const component = await request('POST', '/transfusion/components', lab, {
  donationId,
  unitNumber: `QA-U-${stamp}`,
  componentType: 'PRBC',
  bloodGroup: 'O',
  rhFactor: 'POSITIVE',
  expiryDate: future,
  storageLocation: 'Fridge A',
});
const componentId = component.json?.data?.id;
check('create component unit', [200, 201].includes(component.status) && Boolean(componentId), `${component.status} ${component.text.slice(0, 140)}`);
const crossmatch = await request('POST', '/transfusion/crossmatch', lab, { patientId, componentUnitId: componentId, urgency: 'URGENT' });
const crossmatchId = crossmatch.json?.data?.id;
check('create crossmatch', [200, 201].includes(crossmatch.status) && Boolean(crossmatchId), `${crossmatch.status} ${crossmatch.text.slice(0, 140)}`);
const crossResult = await request('PATCH', `/transfusion/crossmatch/${crossmatchId}/result`, lab, { crossmatchResult: 'COMPATIBLE', componentUnitId: componentId });
check('crossmatch compatible', crossResult.status === 200 && crossResult.json?.data?.crossmatchResult === 'COMPATIBLE', `${crossResult.status} ${crossResult.text.slice(0, 140)}`);
const issue = await request('POST', `/transfusion/crossmatch/${crossmatchId}/issue`, lab);
check('issue component unit', issue.status === 200 && issue.json?.data?.status === 'ISSUED', `${issue.status} ${issue.text.slice(0, 140)}`);
const reaction = await request('POST', '/transfusion/reactions', doctor, {
  patientId,
  componentUnitId: componentId,
  reactionType: 'FEBRILE',
  severity: 'MILD',
  symptoms: 'Fever',
  actionTaken: 'Stopped transfusion',
});
const reactionId = reaction.json?.data?.id;
check('report transfusion reaction', [200, 201].includes(reaction.status) && Boolean(reactionId), `${reaction.status} ${reaction.text.slice(0, 140)}`);
const reactionStatus = await request('PATCH', `/transfusion/reactions/${reactionId}/status`, doctor, { status: 'REVIEWED' });
check('review transfusion reaction', reactionStatus.status === 200 && reactionStatus.json?.data?.status === 'REVIEWED', `${reactionStatus.status}`);
const txSummary = await request('GET', '/transfusion/summary', lab);
check('transfusion summary', txSummary.status === 200, `${txSummary.status}`);

// 4. Critical care
const flow = await request('POST', '/critical-care/flowsheets', doctor, {
  patientId,
  shift: 'MORNING',
  recordedAt: nowIso,
  gcs: 14,
  mapMmhg: 70,
  heartRate: 88,
  spo2: 97,
  respiratoryRate: 18,
  temperatureC: 37.1,
  urineOutputMl: 400,
  fluidBalanceMl: -100,
});
check('create ICU flowsheet', [200, 201].includes(flow.status), `${flow.status} ${flow.text.slice(0, 140)}`);
const vent = await request('POST', '/critical-care/ventilators', doctor, {
  patientId,
  mode: 'SIMV',
  fio2Pct: 40,
  peepCmh2o: 5,
  tidalVolumeMl: 450,
  respiratoryRate: 14,
  plateauPressure: 22,
  spo2: 96,
});
check('record ventilator settings', [200, 201].includes(vent.status), `${vent.status} ${vent.text.slice(0, 140)}`);
const infusion = await request('POST', '/critical-care/infusions', doctor, {
  patientId,
  drugName: 'Noradrenaline',
  dose: '0.1',
  unit: 'mcg/kg/min',
  rateMlHr: 6,
  startTime: nowIso,
});
const infusionId = infusion.json?.data?.id;
check('start infusion', [200, 201].includes(infusion.status) && Boolean(infusionId), `${infusion.status} ${infusion.text.slice(0, 140)}`);
const stopInfusion = await request('PATCH', `/critical-care/infusions/${infusionId}/status`, doctor, { status: 'STOPPED', endTime: nowIso });
check('stop infusion', stopInfusion.status === 200 && stopInfusion.json?.data?.status === 'STOPPED', `${stopInfusion.status}`);
const news = await request('POST', '/critical-care/news', doctor, { patientId, score: 6, riskLevel: 'HIGH', triggers: ['RR>20'], recordedAt: nowIso });
const newsId = news.json?.data?.id;
check('record NEWS/MEWS', [200, 201].includes(news.status) && Boolean(newsId), `${news.status} ${news.text.slice(0, 140)}`);
const ack = await request('PATCH', `/critical-care/news/${newsId}/acknowledge`, doctor);
check('acknowledge NEWS', ack.status === 200 && ack.json?.data?.acknowledged === true, `${ack.status}`);
const codeBlue = await request('POST', '/critical-care/code-blue', doctor, { patientId, location: 'ICU', teamLead: 'QA Code Team', calledAt: nowIso });
const codeBlueId = codeBlue.json?.data?.id;
check('call code blue', [200, 201].includes(codeBlue.status) && Boolean(codeBlueId), `${codeBlue.status} ${codeBlue.text.slice(0, 140)}`);
const codeBlueUpdate = await request('PATCH', `/critical-care/code-blue/${codeBlueId}`, doctor, { outcome: 'ROSC', roscAt: nowIso });
check('close code blue', codeBlueUpdate.status === 200 && codeBlueUpdate.json?.data?.outcome === 'ROSC', `${codeBlueUpdate.status} ${codeBlueUpdate.text.slice(0, 140)}`);
const ccSummary = await request('GET', '/critical-care/summary', doctor);
check('critical care summary', ccSummary.status === 200, `${ccSummary.status}`);

// 5. Group operations
const transfer = await request('POST', '/group-ops/transfers', groupAdmin, {
  sourceHospitalId: hospitalIds[0],
  targetHospitalId: hospitalIds[1],
  patientId,
  reason: `QA transfer ${stamp}`,
});
const transferId = transfer.json?.data?.id;
check('create inter-branch transfer', [200, 201].includes(transfer.status) && Boolean(transferId), `${transfer.status} ${transfer.text.slice(0, 140)}`);
const transferStatus = await request('PATCH', `/group-ops/transfers/${transferId}/status`, groupAdmin, { status: 'APPROVED' });
check('approve transfer', transferStatus.status === 200 && transferStatus.json?.data?.status === 'APPROVED', `${transferStatus.status} ${transferStatus.text.slice(0, 140)}`);
const contract = await request('POST', '/group-ops/contracts', groupAdmin, {
  groupId,
  contractNumber: `QA-C-${stamp}`,
  title: 'QA Central Contract',
  vendorName: 'QA Vendor',
  category: 'Pharmacy',
  valueInr: 1000000,
  status: 'DRAFT',
});
const contractId = contract.json?.data?.id;
check('create central contract', [200, 201].includes(contract.status) && Boolean(contractId), `${contract.status} ${contract.text.slice(0, 140)}`);
const contractStatus = await request('PATCH', `/group-ops/contracts/${contractId}/status`, groupAdmin, { status: 'ACTIVE' });
check('activate central contract', contractStatus.status === 200 && contractStatus.json?.data?.status === 'ACTIVE', `${contractStatus.status} ${contractStatus.text.slice(0, 140)}`);
const shared = await request('POST', '/group-ops/shared-services', groupAdmin, {
  groupId,
  hospitalId: hospitalIds[0],
  serviceType: 'FINANCE',
  title: `QA shared service ${stamp}`,
});
const sharedId = shared.json?.data?.id;
check('create shared-service request', [200, 201].includes(shared.status) && Boolean(sharedId), `${shared.status} ${shared.text.slice(0, 140)}`);
const sharedStatus = await request('PATCH', `/group-ops/shared-services/${sharedId}/status`, groupAdmin, { status: 'COMPLETED' });
check('complete shared-service request', sharedStatus.status === 200 && sharedStatus.json?.data?.status === 'COMPLETED', `${sharedStatus.status} ${sharedStatus.text.slice(0, 140)}`);
const benchmark = await request('POST', '/group-ops/benchmarks', groupAdmin, {
  groupId,
  hospitalId: hospitalIds[0],
  metricCode: 'ALOS',
  metricName: 'Average Length of Stay',
  period: '2026-12',
  value: 4.2,
  unit: 'days',
});
check('upsert group benchmark', [200, 201].includes(benchmark.status), `${benchmark.status} ${benchmark.text.slice(0, 140)}`);
const groupSummary = await request('GET', '/group-ops/summary', groupAdmin);
check('group operations summary', groupSummary.status === 200, `${groupSummary.status}`);

// Permission scoping
const viewerRcm = await request('POST', '/rcm-ops/preauths', viewer, { patientId, schemeCode: 'PM_JAY' });
check('viewer RCM write denied', [401, 403].includes(viewerRcm.status), `${viewerRcm.status}`);
const viewerTransfusion = await request('POST', '/transfusion/donors', viewer, { name: 'denied', bloodGroup: 'O' });
check('viewer transfusion write denied', [401, 403].includes(viewerTransfusion.status), `${viewerTransfusion.status}`);

console.log(`\n${passed} passed, ${failed} failed`);
process.exit(failed === 0 ? 0 : 1);
