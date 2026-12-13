#!/usr/bin/env node
// H2.3 verification: the operations twin reflects the state the hospital is actually in - an ED
// arrival raises the waiting count, an admission raises the occupied beds, and every projection
// carries the arithmetic that produced it.
//
//   node scripts/verify-h2-twin.mjs
//   node scripts/verify-h2-twin.mjs --api https://api.squamed-2.opraiz.com/api/v1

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
  console.log(`H2.3 operations twin against ${API}`);
  const admin = await login('admin@squamed.local', 'Admin@12345');
  const doctor = await login('doctor@demo.squamed.local');
  const reception = await login('reception@demo.squamed.local');
  const ceo = await login('ceo@demo.squamed.local');

  const hospitals = await call(admin, 'GET', '/hospital-config/hospitals');
  const hospital = hospitals.find((h) => h.code === 'DEMO') ?? hospitals[0];
  const stamp = Date.now().toString().slice(-8);

  const before = await call(ceo, 'GET', '/bi/operations-twin');
  check('twin answers for the tenant', Boolean(before?.ed && before?.beds && before?.theatre), `ed waiting=${before?.ed?.current?.waiting}`);

  const created = await call(admin, 'POST', '/patients', {
    firstName: 'Twin',
    lastName: `Demo${stamp}`,
    gender: 'male',
    dateOfBirth: '1990-11-05',
    phone: `9${String(Date.now()).slice(-9)}`,
    hospitalId: hospital.id,
  });
  const patient = created.patient ?? created;

  await call(doctor, 'POST', '/emergency/registrations', {
    patientId: patient.id,
    hospitalId: hospital.id,
    arrivalMode: 'walk_in',
    presentingComplaint: 'twin probe',
  });
  const afterEd = await call(ceo, 'GET', '/bi/operations-twin');
  check(
    'an ED arrival raises the waiting count',
    afterEd.ed.current.waiting > before.ed.current.waiting,
    `waiting ${before.ed.current.waiting} -> ${afterEd.ed.current.waiting}`,
  );

  await call(reception, 'POST', '/admissions', {
    hospitalId: hospital.id,
    patientId: patient.id,
    admissionType: 'elective',
    admissionDiagnosis: 'twin probe',
    source: 'opd',
  });
  const afterAdmit = await call(ceo, 'GET', '/bi/operations-twin');
  check(
    'an admission raises the occupied beds',
    afterAdmit.beds.current.occupied > afterEd.beds.current.occupied,
    `occupied ${afterEd.beds.current.occupied} -> ${afterAdmit.beds.current.occupied} of ${afterAdmit.beds.current.total}`,
  );

  check(
    'every projection carries its arithmetic',
    [afterAdmit.ed, afterAdmit.beds, afterAdmit.theatre].every((flow) => (flow.basis ?? []).length > 0),
    afterAdmit.theatre.basis.join(' · '),
  );

  check(
    'theatre load is bounded 0-200',
    afterAdmit.theatre.projected.loadPercent >= 0 && afterAdmit.theatre.projected.loadPercent <= 200,
    `load=${afterAdmit.theatre.projected.loadPercent}%`,
  );

  const failed = results.filter((r) => !r.ok);
  console.log(`\n${results.length - failed.length}/${results.length} checks passed`);
  if (failed.length > 0) process.exitCode = 1;
}

main().catch((error) => {
  console.error(`verify aborted: ${error.message}`);
  process.exitCode = 1;
});
