#!/usr/bin/env node
// H2.4 verification: a critical result nobody acknowledges escalates on a timer - level 1 to the
// department head at the SLA, level 2 to the CMO at twice the SLA - as a task plus an event.
// Uses a 1-minute SLA test so the run takes about two and a half minutes.
//
//   node scripts/verify-h2-escalation.mjs
//   node scripts/verify-h2-escalation.mjs --api https://api.squamed-2.opraiz.com/api/v1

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

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

async function waitForLevel(lab, resultId, level, attempts = 14) {
  for (let i = 0; i < attempts; i += 1) {
    const rows = await call(lab, 'GET', '/lab/critical-results');
    const row = (rows ?? []).find((r) => r.id === resultId);
    if (row && row.escalationLevel >= level) return row;
    await sleep(15_000);
  }
  return null;
}

async function main() {
  console.log(`H2.4 escalation against ${API}`);
  const admin = await login('admin@squamed.local', 'Admin@12345');
  const doctor = await login('doctor@demo.squamed.local');
  const lab = await login('lab@demo.squamed.local');

  const hospitals = await call(admin, 'GET', '/hospital-config/hospitals');
  const hospital = hospitals.find((h) => h.code === 'DEMO') ?? hospitals[0];
  const stamp = Date.now().toString().slice(-8);
  const testCode = `CRIT${stamp}`;

  await call(admin, 'POST', '/master-data/lab-tests', {
    code: testCode,
    name: `Escalation probe ${stamp}`,
    unit: 'mmol/L',
    referenceRange: '3.5-5.0',
    criticalLow: 1.5,
    criticalHigh: 3.0,
    criticalSlaMinutes: 1,
  });
  check('1-minute SLA test created', true, testCode);

  const created = await call(admin, 'POST', '/patients', {
    firstName: 'Escalation',
    lastName: `Demo${stamp}`,
    gender: 'female',
    dateOfBirth: '1968-02-19',
    phone: `9${String(Date.now()).slice(-9)}`,
    hospitalId: hospital.id,
  });
  const patient = created.patient ?? created;
  const encounter = await call(doctor, 'POST', '/encounters', { patientId: patient.id, chiefComplaint: 'collapse', reason: 'walk-in' });
  const order = await call(doctor, 'POST', '/lab/orders', {
    patientId: patient.id,
    encounterId: encounter.id,
    tests: [{ testCode, testName: `Escalation probe ${stamp}` }],
    priority: 'urgent',
  });
  const orderRow = order.order ?? order;
  const detail = await call(lab, 'GET', `/lab/orders/${orderRow.id}`);
  const testId = detail.tests[0].id;
  await call(lab, 'POST', `/lab/orders/${orderRow.id}/collect`, {});
  await call(lab, 'POST', `/lab/orders/${orderRow.id}/receive`, {});
  await call(lab, 'POST', `/lab/orders/${orderRow.id}/start`, {});
  await call(lab, 'POST', `/lab/orders/${orderRow.id}/results`, {
    results: [{ testRequestId: testId, resultValue: '9.9', unit: 'mmol/L', referenceRange: '3.5-5.0', isAbnormal: true }],
  });
  const critical = (await call(lab, 'GET', '/lab/critical-results')).find((r) => r.labOrderId === orderRow.id);
  check('critical result opened', Boolean(critical), critical ? `${critical.testName} ${critical.resultValue} sla=${critical.slaMinutes}min` : 'none');

  const level1 = await waitForLevel(lab, critical.id, 1);
  check('level 1 escalation at the SLA', Boolean(level1), level1 ? `level=${level1.escalationLevel} role=${level1.escalationRole}` : 'not reached in time');

  const level2 = await waitForLevel(lab, critical.id, 2);
  check('level 2 escalation at twice the SLA', Boolean(level2), level2 ? `level=${level2.escalationLevel} role=${level2.escalationRole}` : 'not reached in time');

  // The job ticks once a minute, so a level the read-time view already shows can lag by one tick.
  let mine = [];
  for (let i = 0; i < 10; i += 1) {
    const tasks = await call(admin, 'GET', '/tasks');
    mine = (tasks ?? []).filter(
      (t) => String(t.title ?? '').includes('Critical result escalation') && String(t.title ?? '').includes(critical.testName),
    );
    if (mine.length >= 2) break;
    await sleep(15_000);
  }
  check(
    'escalation tasks created (one per level)',
    mine.length >= 2,
    mine.map((t) => t.title.replace('Critical result escalation ', '')).join(' | '),
  );

  const failed = results.filter((r) => !r.ok);
  console.log(`\n${results.length - failed.length}/${results.length} checks passed`);
  if (failed.length > 0) process.exitCode = 1;
}

main().catch((error) => {
  console.error(`verify aborted: ${error.message}`);
  process.exitCode = 1;
});
