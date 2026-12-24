#!/usr/bin/env node
// Verifies the 2026-12-25 India 2027 wave 2 modules end to end:
// cath lab, transplant, revenue integrity, patient engagement, supply chain compliance.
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
const billing = await login('billing@demo.squamed.local');
const pharmacist = await login('pharmacy@demo.squamed.local');
const viewer = await login('viewer@demo.squamed.local');
check('admin login', Boolean(admin));
check('doctor login', Boolean(doctor));
check('billing login', Boolean(billing));
check('pharmacist login', Boolean(pharmacist));
check('viewer login', Boolean(viewer));
if (!admin || !doctor || !billing || !pharmacist || !viewer) {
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

// 1. Cath lab
const cathProtocols = await request('GET', '/cath-lab/protocols', doctor);
check('cath lab protocols', cathProtocols.status === 200 && (cathProtocols.json?.data?.length ?? 0) >= 7, `HTTP ${cathProtocols.status}`);
const cathCreate = await request('POST', '/cath-lab/cases', doctor, {
  patientId,
  procedureCode: 'CAG',
  procedureName: 'Coronary Angiography',
  priority: 'URGENT',
  diagnosis: 'CAD',
  operatorName: `QA Operator ${stamp}`,
});
const cathId = cathCreate.json?.data?.id;
check('create cath case', [200, 201].includes(cathCreate.status) && Boolean(cathId) && Boolean(cathCreate.json?.data?.caseNumber), `${cathCreate.status} ${cathCreate.text.slice(0, 140)}`);
const cathStart = await request('PATCH', `/cath-lab/cases/${cathId}/status`, doctor, { status: 'IN_PROGRESS' });
check('start cath case', cathStart.status === 200 && cathStart.json?.data?.status === 'IN_PROGRESS', `${cathStart.status}`);
const cathComplete = await request('PATCH', `/cath-lab/cases/${cathId}/status`, doctor, { status: 'COMPLETED' });
check('complete cath case', cathComplete.status === 200 && cathComplete.json?.data?.status === 'COMPLETED', `${cathComplete.status}`);
const cathReport = await request('PATCH', `/cath-lab/cases/${cathId}/report`, doctor, { findings: 'Single vessel disease', complication: 'None' });
check('cath report', cathReport.status === 200 && cathReport.json?.data?.findings === 'Single vessel disease', `${cathReport.status}`);
const consentCreate = await request('POST', '/cath-lab/consents', doctor, {
  cathCaseId: cathId,
  patientId,
  consentedBy: 'QA Patient',
  witnessName: 'QA Witness',
  egfr: 65,
  contrastType: 'Iohexol',
});
const consentId = consentCreate.json?.data?.id;
check('create contrast consent', [200, 201].includes(consentCreate.status) && Boolean(consentId), `${consentCreate.status}`);
const consentSign = await request('PATCH', `/cath-lab/consents/${consentId}/sign`, doctor, { consentedBy: 'QA Patient', witnessName: 'QA Witness' });
check('sign contrast consent', consentSign.status === 200 && consentSign.json?.data?.consentStatus === 'SIGNED', `${consentSign.status}`);
const consumableCreate = await request('POST', '/cath-lab/consumables', doctor, {
  cathCaseId: cathId,
  itemCode: 'STENT',
  itemName: 'Drug eluting stent',
  batchNumber: `QA-${stamp}`,
  quantity: 1,
  unitPriceInr: 25000,
  gstRate: 12,
});
const consumableId = consumableCreate.json?.data?.id;
check('add cath consumable', [200, 201].includes(consumableCreate.status) && Boolean(consumableId), `${consumableCreate.status} ${consumableCreate.text.slice(0, 140)}`);
const consumableBill = await request('POST', `/cath-lab/consumables/${consumableId}/bill`, doctor);
check('bill cath consumable', consumableBill.status === 200 && consumableBill.json?.data?.billed === true && Boolean(consumableBill.json?.data?.chargeId), `${consumableBill.status} ${consumableBill.text.slice(0, 140)}`);
const cathSummary = await request('GET', '/cath-lab/summary', doctor);
check('cath lab summary', cathSummary.status === 200, `${cathSummary.status}`);

// 2. Transplant
const txCreate = await request('POST', '/transplant/cases', doctor, {
  patientId,
  organType: 'KIDNEY',
  caseType: 'LIVING_DONOR',
  surgeonName: `QA Surgeon ${stamp}`,
  coordinatorName: 'QA Coordinator',
});
const txId = txCreate.json?.data?.id;
check('create transplant case', [200, 201].includes(txCreate.status) && Boolean(txId) && Boolean(txCreate.json?.data?.caseNumber), `${txCreate.status} ${txCreate.text.slice(0, 140)}`);
const workup = await request('GET', `/transplant/workup?caseId=${txId}`, doctor);
const workupRow = workup.json?.data?.[0];
check('transplant workup seeded', workup.status === 200 && Array.isArray(workup.json?.data) && workup.json.data.length >= 1, `HTTP ${workup.status}`);
if (workupRow?.id) {
  const workupUpdate = await request('PATCH', `/transplant/workup/${workupRow.id}`, doctor, { status: 'COMPLETED', notes: 'QA completed' });
  check('complete transplant workup step', workupUpdate.status === 200 && workupUpdate.json?.data?.status === 'COMPLETED', `${workupUpdate.status}`);
}
const notto = await request('PATCH', `/transplant/cases/${txId}/notto`, admin, { nottoReference: `QA-NOTTO-${stamp}`, brainDeathCertified: false });
check('update transplant NOTTO', notto.status === 200 && notto.json?.data?.nottoReference === `QA-NOTTO-${stamp}`, `${notto.status}`);
const plan = await request('POST', '/transplant/plans', doctor, {
  caseId: txId,
  drugName: 'Tacrolimus',
  dose: '2mg',
  frequency: 'BD',
  startDate: today,
});
const planId = plan.json?.data?.id;
check('create immunosuppression plan', [200, 201].includes(plan.status) && Boolean(planId), `${plan.status} ${plan.text.slice(0, 140)}`);
const followup = await request('POST', '/transplant/followups', doctor, {
  caseId: txId,
  patientId,
  visitDate: today,
  creatinine: 1.1,
  egfr: 70,
  bpSystolic: 120,
  bpDiastolic: 80,
  rejectionEpisode: false,
  infection: false,
});
check('create transplant follow-up', [200, 201].includes(followup.status), `${followup.status} ${followup.text.slice(0, 140)}`);
const txStatus = await request('PATCH', `/transplant/cases/${txId}/status`, doctor, { status: 'TRANSPLANTED', transplantDate: today });
check('transplant case status', txStatus.status === 200 && txStatus.json?.data?.status === 'TRANSPLANTED', `${txStatus.status}`);
const txSummary = await request('GET', '/transplant/summary', doctor);
check('transplant summary', txSummary.status === 200, `${txSummary.status}`);

// 3. Revenue integrity
const revSummary = await request('GET', `/revenue-integrity/summary?businessDate=${today}`, billing);
check('revenue integrity summary', revSummary.status === 200, `${revSummary.status}`);
const openRec = await request('POST', '/revenue-integrity/reconciliation/open', billing, { businessDate: today });
const recId = openRec.json?.data?.id;
check('open daily reconciliation', [200, 201].includes(openRec.status) && Boolean(recId), `${openRec.status} ${openRec.text.slice(0, 140)}`);
const closeRec = await request('POST', `/revenue-integrity/reconciliation/${recId}/close`, billing, { notes: 'QA close' });
check('close daily reconciliation', closeRec.status === 200 && ['CLOSED', 'CLOSED_WITH_VARIANCE'].includes(closeRec.json?.data?.status), `${closeRec.status} ${closeRec.text.slice(0, 140)}`);
const waiver = await request('POST', '/revenue-integrity/waivers', billing, {
  patientId,
  amountInr: 500,
  reasonCategory: 'CHARITY',
  reason: `QA waiver ${stamp}`,
});
const waiverId = waiver.json?.data?.id;
check('create waiver request', [200, 201].includes(waiver.status) && Boolean(waiverId), `${waiver.status} ${waiver.text.slice(0, 140)}`);
const approveWaiver = await request('POST', `/revenue-integrity/waivers/${waiverId}/approve`, admin, { approvalNotes: 'QA approved' });
check('approve waiver request', approveWaiver.status === 200 && approveWaiver.json?.data?.status === 'APPROVED', `${approveWaiver.status} ${approveWaiver.text.slice(0, 140)}`);
const scan = await request('POST', '/revenue-integrity/leakage/scan', billing);
check('scan revenue leakage', [200, 201].includes(scan.status), `${scan.status} ${scan.text.slice(0, 140)}`);
const leakage = await request('GET', '/revenue-integrity/leakage', billing);
check('list leakage alerts', leakage.status === 200 && Array.isArray(leakage.json?.data), `${leakage.status}`);
const deductions = await request('GET', '/revenue-integrity/deductions', billing);
check('list scheme deductions', deductions.status === 200 && Array.isArray(deductions.json?.data), `${deductions.status}`);

// 4. Patient engagement
const templates = await request('GET', '/patient-engage/templates', admin);
check('patient engage templates', templates.status === 200, `${templates.status}`);
const templateKey = `QA_REMINDER_${stamp}`;
const templateCreate = await request('POST', '/patient-engage/templates', admin, {
  templateKey,
  name: 'QA Appointment Reminder',
  channel: 'WHATSAPP',
  category: 'REMINDER',
  languageCode: 'en',
  dltTemplateId: `QA-DLT-${stamp}`,
  body: 'Hello {{patientName}}, your appointment is tomorrow.',
  variables: ['patientName'],
});
const templateId = templateCreate.json?.data?.id;
check('create engagement template', [200, 201].includes(templateCreate.status) && Boolean(templateId), `${templateCreate.status} ${templateCreate.text.slice(0, 140)}`);
const active = await request('PATCH', `/patient-engage/templates/${templateId}/active`, admin, { isActive: true });
check('activate engagement template', active.status === 200 && active.json?.data?.isActive === true, `${active.status}`);
const pref = await request('PUT', '/patient-engage/preferences', admin, {
  patientId,
  preferredLanguage: 'hi',
  preferredChannel: 'WHATSAPP',
  whatsappOptIn: true,
  smsOptIn: true,
  ivrOptIn: false,
  dnd: false,
});
check('upsert patient preference', pref.status === 200 && pref.json?.data?.preferredLanguage === 'hi', `${pref.status}`);
const send = await request('POST', '/patient-engage/messages/send', admin, {
  patientId,
  channel: 'WHATSAPP',
  templateKey,
  languageCode: 'en',
  variables: { patientName: 'QA Patient' },
});
const messageId = send.json?.data?.id;
check('send engagement message', [200, 201].includes(send.status) && Boolean(messageId), `${send.status} ${send.text.slice(0, 140)}`);
const delivery = await request('POST', `/patient-engage/messages/${messageId}/delivery`, admin, { status: 'DELIVERED', providerReference: `QA-DELIVERY-${stamp}` });
check('update message delivery', delivery.status === 200 && delivery.json?.data?.status === 'DELIVERED', `${delivery.status}`);
const feedback = await request('POST', '/patient-engage/feedback', admin, {
  patientId,
  npsScore: 9,
  rating: 5,
  comments: 'QA feedback',
  category: 'OPD',
});
const feedbackId = feedback.json?.data?.id;
check('create feedback', [200, 201].includes(feedback.status) && Boolean(feedbackId), `${feedback.status}`);
const feedbackStatus = await request('PATCH', `/patient-engage/feedback/${feedbackId}/status`, admin, { status: 'ACKNOWLEDGED' });
check('acknowledge feedback', feedbackStatus.status === 200 && feedbackStatus.json?.data?.status === 'ACKNOWLEDGED', `${feedbackStatus.status}`);
const peSummary = await request('GET', '/patient-engage/summary', admin);
check('patient engage summary', peSummary.status === 200, `${peSummary.status}`);

// 5. Supply chain compliance
const supplySummary = await request('GET', '/supply-compliance/summary', pharmacist);
check('supply compliance summary', supplySummary.status === 200, `${supplySummary.status}`);
const licence = await request('POST', '/supply-compliance/licences', pharmacist, {
  vendorName: `QA Vendor ${stamp}`,
  licenceType: 'DRUG_LICENCE',
  licenceNumber: `QA-DL-${stamp}`,
  issuingAuthority: 'FDA Maharashtra',
  validFrom: today,
  validUntil: '2027-12-31',
});
const licenceId = licence.json?.data?.id;
check('create vendor licence', [200, 201].includes(licence.status) && Boolean(licenceId), `${licence.status} ${licence.text.slice(0, 140)}`);
const verify = await request('PATCH', `/supply-compliance/licences/${licenceId}/verify`, pharmacist);
check('verify vendor licence', verify.status === 200 && verify.json?.data?.status === 'VALID', `${verify.status} ${verify.text.slice(0, 140)}`);
const tender = await request('POST', '/supply-compliance/tenders', pharmacist, {
  tenderNumber: `QA-GEM-${stamp}`,
  title: 'QA GeM Tender',
  department: 'Pharmacy',
  itemCategory: 'Drugs',
  estimatedValueInr: 100000,
});
const tenderId = tender.json?.data?.id;
check('create GeM tender', [200, 201].includes(tender.status) && Boolean(tenderId), `${tender.status} ${tender.text.slice(0, 140)}`);
const bid = await request('POST', `/supply-compliance/tenders/${tenderId}/bids`, pharmacist, {
  vendorName: `QA Vendor ${stamp}`,
  bidAmountInr: 90000,
  gstin: '27AAAAA0000A1Z5',
  drugLicenceNumber: `QA-DL-${stamp}`,
  technicalScore: 85,
  status: 'TECHNICALLY_QUALIFIED',
});
const bidId = bid.json?.data?.id;
check('add tender bid', [200, 201].includes(bid.status) && Boolean(bidId), `${bid.status} ${bid.text.slice(0, 140)}`);
const award = await request('POST', `/supply-compliance/tenders/${tenderId}/award`, admin, { bidId });
check('award GeM tender', award.status === 200 && award.json?.data?.status === 'AWARDED', `${award.status} ${award.text.slice(0, 140)}`);
const cold = await request('POST', '/supply-compliance/cold-chain', pharmacist, {
  locationCode: 'MAIN',
  equipmentName: 'Vaccine Fridge 1',
  itemName: 'Vaccine',
  batchNumber: `QA-COLD-${stamp}`,
  minTempC: 2,
  maxTempC: 8,
  observedTempC: 9.5,
  durationMinutes: 30,
});
const coldId = cold.json?.data?.id;
check('record cold chain excursion', [200, 201].includes(cold.status) && Boolean(coldId), `${cold.status} ${cold.text.slice(0, 140)}`);
const coldClose = await request('PATCH', `/supply-compliance/cold-chain/${coldId}/close`, pharmacist, { actionTaken: 'Quarantined' });
check('close cold chain excursion', coldClose.status === 200 && coldClose.json?.data?.status === 'CLOSED', `${coldClose.status}`);
const implant = await request('POST', '/supply-compliance/implants', pharmacist, {
  vendorName: `QA Vendor ${stamp}`,
  itemCode: 'STENT',
  itemName: 'QA Stent',
  batchNumber: `QA-IMP-${stamp}`,
  serialNumber: `QA-SN-${stamp}`,
  unitPriceInr: 25000,
  gstRate: 12,
});
const implantId = implant.json?.data?.id;
check('create consignment implant', [200, 201].includes(implant.status) && Boolean(implantId), `${implant.status} ${implant.text.slice(0, 140)}`);
const issue = await request('POST', `/supply-compliance/implants/${implantId}/issue`, pharmacist, { patientId, encounterId: patientId });
check('issue implant', issue.status === 200 && issue.json?.data?.status === 'ISSUED', `${issue.status}`);
const billImplant = await request('POST', `/supply-compliance/implants/${implantId}/bill`, pharmacist);
check('bill implant', billImplant.status === 200 && billImplant.json?.data?.billed === true && Boolean(billImplant.json?.data?.chargeId), `${billImplant.status} ${billImplant.text.slice(0, 140)}`);

// Permission scoping
const viewerCath = await request('POST', '/cath-lab/cases', viewer, { patientId, procedureName: 'denied' });
check('viewer cath write denied', [401, 403].includes(viewerCath.status), `${viewerCath.status}`);
const viewerSupply = await request('POST', '/supply-compliance/licences', viewer, { vendorName: 'denied', licenceType: 'DRUG_LICENCE', licenceNumber: 'X' });
check('viewer supply write denied', [401, 403].includes(viewerSupply.status), `${viewerSupply.status}`);

console.log(`\n${passed} passed, ${failed} failed`);
process.exit(failed === 0 ? 0 : 1);
