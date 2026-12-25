#!/usr/bin/env node
// Verifies automatic cross-department handoff tasks against the hosted API:
//   1. OP lab order       -> OPD -> LABORATORY handoff (title "Lab order handoff")
//   2. OP prescription    -> OPD -> PHARMACY handoff (title "Pharmacy prescription handoff")
//   3. Admission discharge -> IPD -> MRD handoff (title "Discharge medical records handoff")
//
// Radiology follows the same shape as lab: POST /radiology/orders with a user holding
// radiology:order:study, then GET /handoffs?sourceDepartment=OPD&targetDepartment=RADIOLOGY.
//
//   node scripts/verify-handoff-automation.mjs
//   SQUAMED_API_BASE=https://api.squamed-2.opraiz.com/api/v1 node scripts/verify-handoff-automation.mjs
//
// Hosted demo DB should be reset afterwards (this creates a patient, admission and lab order).

const API = (process.env.SQUAMED_API_BASE ?? 'https://api.squamed-2.opraiz.com/api/v1').replace(/\/$/, '');
const PASSWORD = process.env.SQUAMED_TEST_PASSWORD ?? 'Demo@12345';
const ADMIN_PASSWORD = process.env.SQUAMED_ADMIN_PASSWORD ?? 'Admin@12345';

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
  return { status: response.status, ok: response.ok, json, text };
}

async function login(username, password = PASSWORD) {
  const response = await request('POST', '/auth/login', null, { username, password });
  return response.json?.data?.accessToken ?? null;
}

async function call(token, method, path, body) {
  const response = await request(method, path, token, body);
  if (!response.ok) throw new Error(`${method} ${path} -> HTTP ${response.status} ${response.text.slice(0, 200)}`);
  return response.json?.data;
}

async function findHandoff(token, patientId, query, match) {
  const response = await request('GET', `/handoffs?patientId=${patientId}&${query}`, token);
  if (!response.ok) throw new Error(`GET /handoffs -> HTTP ${response.status} ${response.text.slice(0, 200)}`);
  const rows = response.json?.data ?? [];
  return rows.find(match) ?? null;
}

const admin = (await login('admin@squamed.local', ADMIN_PASSWORD)) ?? (await login('sysadmin@demo.squamed.local'));
const doctor = await login('doctor@demo.squamed.local');
const reception = await login('reception@demo.squamed.local');
check('admin login', Boolean(admin));
check('doctor login', Boolean(doctor));
check('reception login', Boolean(reception));
if (!admin || !doctor || !reception) {
  console.log(`\n${passed} passed, ${failed} failed`);
  process.exit(1);
}

const hospitals = await call(admin, 'GET', '/hospital-config/hospitals');
const hospital = hospitals.find((h) => h.code === 'DEMO') ?? hospitals[0];
check('demo hospital available', Boolean(hospital?.id));
if (!hospital?.id) {
  console.log(`\n${passed} passed, ${failed} failed`);
  process.exit(1);
}

const stamp = Date.now().toString().slice(-8);
const created = await call(admin, 'POST', '/patients', {
  firstName: 'Handoff',
  lastName: `Auto${stamp}`,
  gender: 'male',
  dateOfBirth: '1984-07-15',
  phone: `9${String(Date.now()).slice(-9)}`,
  hospitalId: hospital.id,
});
const patient = created.patient ?? created;
check('patient created', Boolean(patient?.id), JSON.stringify(created).slice(0, 160));
if (!patient?.id) {
  console.log(`\n${passed} passed, ${failed} failed`);
  process.exit(1);
}

// 1. OP -> diagnostics: creating a lab order emits a LABORATORY handoff.
try {
  const labCreated = await call(doctor, 'POST', '/lab/orders', {
    patientId: patient.id,
    tests: [{ testCode: 'DEMO-CBC', testName: 'Complete blood count' }],
    priority: 'urgent',
  });
  const order = labCreated.order ?? labCreated;
  check('lab order created', Boolean(order?.id), JSON.stringify(labCreated).slice(0, 160));

  const labHandoff = await findHandoff(
    doctor,
    patient.id,
    'sourceDepartment=OPD&targetDepartment=LABORATORY',
    (row) => row.payload?.orderId === order.id,
  );
  check(
    'OP lab order creates OPD -> LABORATORY handoff',
    labHandoff?.title === 'Lab order handoff' &&
      labHandoff?.sourceType === 'OP' &&
      labHandoff?.targetType === 'DIAGNOSTICS' &&
      labHandoff?.payload?.orderType === 'LAB' &&
      labHandoff?.payload?.priority === 'urgent' &&
      labHandoff?.priority === 'URGENT',
    JSON.stringify(labHandoff ?? null).slice(0, 240),
  );
} catch (error) {
  check('OP lab order creates OPD -> LABORATORY handoff', false, error.message);
}

// 2. OP -> pharmacy: prescribing in an outpatient encounter emits a PHARMACY handoff.
try {
  const encounter = await call(doctor, 'POST', '/encounters', {
    patientId: patient.id,
    chiefComplaint: 'fever',
    reason: 'walk-in',
  });
  await call(reception, 'POST', `/patients/${patient.id}/allergies`, { allergen: 'NKA', severity: 'none' });
  const prescription = await call(doctor, 'POST', `/encounters/${encounter.id}/prescriptions`, {
    patientMrn: patient.mrn,
    drugName: 'Paracetamol',
    dose: '500 mg',
    frequency: 'twice daily',
    frequencyCode: '1-0-1',
    route: 'oral',
    duration: '3 days',
    quantity: 6,
  });
  check('prescription created', Boolean(prescription?.id), JSON.stringify(prescription).slice(0, 160));

  const rxHandoff = await findHandoff(
    doctor,
    patient.id,
    'sourceDepartment=OPD&targetDepartment=PHARMACY',
    (row) => row.payload?.prescriptionId === prescription.id,
  );
  check(
    'OP prescription creates OPD -> PHARMACY handoff',
    rxHandoff?.title === 'Pharmacy prescription handoff' &&
      rxHandoff?.sourceType === 'OP' &&
      rxHandoff?.targetType === 'PHARMACY' &&
      rxHandoff?.status === 'PENDING',
    JSON.stringify(rxHandoff ?? null).slice(0, 240),
  );
} catch (error) {
  check('OP prescription creates OPD -> PHARMACY handoff', false, error.message);
}

// 3. Discharge -> MRD: complete the discharge gate and expect a ROUTINE MRD handoff.
try {
  const beds = await call(admin, 'GET', `/hospital-config/hospitals/${hospital.id}/beds?status=available`);
  let bed = beds.find((row) => row.isolationType === 'NONE' && row.genderPolicy === 'ANY');
  if (!bed) {
    bed = await call(admin, 'POST', `/hospital-config/hospitals/${hospital.id}/beds`, {
      label: `HA-${stamp}`,
      type: 'standard',
      status: 'available',
      isolationType: 'NONE',
      genderPolicy: 'ANY',
    });
  }
  const admission = await call(reception, 'POST', '/admissions', {
    hospitalId: hospital.id,
    patientId: patient.id,
    admissionType: 'elective',
    bedId: bed.id,
    admissionDiagnosis: 'Observation',
    source: 'opd',
    isolationType: 'NONE',
    payerType: 'cash',
  });
  check('admission created', Boolean(admission?.id), JSON.stringify(admission).slice(0, 160));

  await call(reception, 'PUT', `/admissions/${admission.id}/discharge-summary`, {
    summaryText: 'Discharged after observation. Stable at discharge.',
    followUpPlan: 'Review in OPD after 7 days',
  });
  await call(reception, 'POST', `/admissions/${admission.id}/checklist/med_rec`, {});
  await call(reception, 'POST', `/admissions/${admission.id}/discharge-summary/sign`, { icdCodes: ['R50.9'] });
  await call(reception, 'POST', `/admissions/${admission.id}/checklist/pharmacy_return`, {});
  await call(reception, 'POST', `/admissions/${admission.id}/checklist/final_bill`, {});
  const discharged = await call(reception, 'POST', `/admissions/${admission.id}/discharge`, {
    dischargeType: 'routine',
    dischargeNotes: 'Handoff automation verification',
  });
  check('admission discharged', discharged?.status === 'discharged', JSON.stringify(discharged ?? null).slice(0, 160));

  const mrdHandoff = await findHandoff(
    reception,
    patient.id,
    'sourceDepartment=IPD&targetDepartment=MRD',
    (row) => row.payload?.admissionId === admission.id,
  );
  check(
    'discharge creates IPD -> MRD handoff',
    mrdHandoff?.title === 'Discharge medical records handoff' &&
      mrdHandoff?.sourceType === 'IPD' &&
      mrdHandoff?.targetType === 'MRD' &&
      mrdHandoff?.priority === 'ROUTINE' &&
      mrdHandoff?.status === 'PENDING' &&
      mrdHandoff?.payload?.admissionId === admission.id &&
      mrdHandoff?.payload?.patientId === patient.id,
    JSON.stringify(mrdHandoff ?? null).slice(0, 240),
  );
} catch (error) {
  check('discharge creates IPD -> MRD handoff', false, error.message);
}

console.log(`\n${passed} passed, ${failed} failed`);
process.exit(failed === 0 ? 0 : 1);
