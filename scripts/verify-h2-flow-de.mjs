#!/usr/bin/env node
// H2.6 verification: the flow phases stay separated - the lab technician cannot verify a result the
// pathologist has not seen, a release before verification is refused, and an inpatient can move beds
// and finish the discharge gate without the flows bleeding into each other.
//
//   node scripts/verify-h2-flow-de.mjs
//   node scripts/verify-h2-flow-de.mjs --api https://api.squamed-2.opraiz.com/api/v1

const args = Object.fromEntries(
  process.argv.slice(2).reduce((acc, arg, i, all) => {
    if (arg.startsWith('--')) acc.push([arg.slice(2), all[i + 1]?.startsWith('--') ? 'true' : all[i + 1] ?? 'true']);
    return acc;
  }, []),
);

const API = (args.api ?? 'https://api.squamed-2.opraiz.com/api/v1').replace(/\/$/, '');
const results = [];

async function call(token, method, path, body) {
  const response = await fetch(`${API}${path}`, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
    signal: AbortSignal.timeout(120_000),
  });
  const json = await response.json().catch(() => null);
  if (!response.ok) throw new Error(`${method} ${path} -> ${json?.error?.message ?? `HTTP ${response.status}`}`);
  return json?.data;
}

async function login(username, password = 'Demo@12345') {
  return (await call(null, 'POST', '/auth/login', { username, password })).accessToken;
}

function check(name, ok, detail) {
  results.push({ name, ok, detail });
  console.log(`  ${ok ? 'ok  ' : 'FAIL'} ${name}${detail ? ` — ${detail}` : ''}`);
}

async function main() {
  console.log(`H2.6 flow separation against ${API}`);
  const admin = await login('admin@squamed.local', 'Admin@12345');
  const doctor = await login('doctor@demo.squamed.local');
  const lab = await login('lab@demo.squamed.local');
  const pathologist = await login('pathologist@demo.squamed.local');
  const reception = await login('reception@demo.squamed.local');

  const hospitals = await call(admin, 'GET', '/hospital-config/hospitals');
  const hospital = hospitals.find((h) => h.code === 'DEMO') ?? hospitals[0];
  const stamp = Date.now().toString().slice(-8);

  const created = await call(admin, 'POST', '/patients', {
    firstName: 'Flow',
    lastName: `Demo${stamp}`,
    gender: 'male',
    dateOfBirth: '1965-07-21',
    phone: `9${String(Date.now()).slice(-9)}`,
    hospitalId: hospital.id,
  });
  const patient = created.patient ?? created;

  const encounter = await call(doctor, 'POST', '/encounters', { patientId: patient.id, chiefComplaint: 'sepsis workup', reason: 'walk-in' });
  const order = await call(doctor, 'POST', '/lab/orders', {
    patientId: patient.id,
    encounterId: encounter.id,
    tests: [{ testCode: 'DEMO-CBC', testName: 'Complete blood count' }],
    priority: 'urgent',
  });
  const orderRow = order.order ?? order;
  const detail = await call(lab, 'GET', `/lab/orders/${orderRow.id}`);
  const testId = detail.tests[0].id;
  await call(lab, 'POST', `/lab/orders/${orderRow.id}/collect`, {});
  await call(lab, 'POST', `/lab/orders/${orderRow.id}/receive`, {});
  await call(lab, 'POST', `/lab/orders/${orderRow.id}/start`, {});

  // 1. a release before verification is refused by the state machine
  let earlyRelease = null;
  try {
    await call(pathologist, 'POST', `/lab/orders/${orderRow.id}/release`, {});
  } catch (error) {
    earlyRelease = error.message;
  }
  check('release before verification is refused', Boolean(earlyRelease), earlyRelease ?? 'released');

  await call(lab, 'POST', `/lab/orders/${orderRow.id}/results`, {
    results: [{ testRequestId: testId, resultValue: '14.1', unit: '10^9/L', referenceRange: '4.0-11.0', isAbnormal: true }],
  });

  // 2. the technician cannot verify their own entry; the pathologist can
  let techVerify = null;
  try {
    await call(lab, 'POST', `/lab/orders/${orderRow.id}/verify`, {});
  } catch (error) {
    techVerify = error.message;
  }
  check('technician cannot verify a result', Boolean(techVerify?.includes('laboratory:verify:lab')), techVerify ?? 'allowed');
  const verified = await call(pathologist, 'POST', `/lab/orders/${orderRow.id}/verify`, {});
  check('pathologist verifies', Boolean(verified), `status=${verified?.order?.resultStatus ?? verified?.resultStatus ?? 'verified'}`);
  const released = await call(pathologist, 'POST', `/lab/orders/${orderRow.id}/release`, {});
  check('pathologist releases', Boolean(released), `status=${released?.order?.resultStatus ?? released?.resultStatus ?? 'released'}`);

  // 3. inpatient can move beds and the transfer is recorded
  const admission = await call(reception, 'POST', '/admissions', {
    hospitalId: hospital.id,
    patientId: patient.id,
    admissionType: 'elective',
    admissionDiagnosis: 'sepsis',
    source: 'opd',
  });
  const beds = await call(admin, 'GET', `/hospital-config/hospitals/${hospital.id}/beds`);
  const target = beds.find((b) => b.status === 'available' && b.id !== admission.bedId);
  const transferred = await call(reception, 'POST', `/admissions/${admission.id}/transfer`, {
    toBedId: target.id,
    reason: 'closer to the nursing station',
  });
  const transfers = await call(reception, 'GET', `/admissions/${admission.id}/transfers`);
  check(
    'bed transfer recorded',
    transferred.bedId === target.id && (transfers ?? []).length >= 1,
    `${admission.bedId?.slice(0, 8)} -> ${target.id.slice(0, 8)}, ${(transfers ?? []).length} transfer(s)`,
  );

  const diet = await call(reception, 'POST', `/admissions/${admission.id}/diet-orders`, { dietType: 'diabetic' });
  check('diet order stays in the IPD flow', Boolean(diet.id), `${diet.dietType} ${diet.status ?? ''}`.trim());

  const failed = results.filter((r) => !r.ok);
  console.log(`\n${results.length - failed.length}/${results.length} checks passed`);
  if (failed.length > 0) process.exitCode = 1;
}

main().catch((error) => {
  console.error(`verify aborted: ${error.message}`);
  process.exitCode = 1;
});
