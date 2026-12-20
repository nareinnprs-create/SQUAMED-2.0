#!/usr/bin/env node
// Verifies cross-department handoff tasks end to end: create -> list -> accept -> complete,
// plus rejection/cancellation and viewer write denial. Hosted demo DB should be reset afterwards.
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
    signal: AbortSignal.timeout(30_000),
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

async function login(username) {
  const response = await request('POST', '/auth/login', null, { username, password: PASSWORD });
  return response.json?.data?.accessToken ?? null;
}

const admin = await login('admin@squamed.local') ?? await login('sysadmin@demo.squamed.local');
const doctor = await login('doctor@demo.squamed.local');
const viewer = await login('viewer@demo.squamed.local');
check('admin login', Boolean(admin));
check('doctor login', Boolean(doctor));
check('viewer login', Boolean(viewer));
if (!admin || !doctor || !viewer) {
  console.log(`\n${passed} passed, ${failed} failed`);
  process.exit(1);
}

const patients = await request('GET', '/patients?page=0&size=1', admin);
const patientId = patients.json?.data?.[0]?.id;
check('patient available', Boolean(patientId), JSON.stringify(patients.json).slice(0, 160));
if (!patientId) {
  console.log(`\n${passed} passed, ${failed} failed`);
  process.exit(1);
}

const stamp = Date.now();
const create = await request('POST', '/handoffs', doctor, {
  patientId,
  encounterId: patientId,
  sourceDepartment: 'EMERGENCY',
  targetDepartment: 'IPD',
  sourceType: 'ED',
  targetType: 'IPD',
  title: `QA handoff ${stamp}`,
  summary: 'ED admission handoff verification',
  priority: 'URGENT',
});
const handoffId = create.json?.data?.id;
check('create handoff 200/201', create.status === 200 || create.status === 201, `${create.status} ${create.text.slice(0, 160)}`);
check('created handoff pending', create.json?.data?.status === 'PENDING', JSON.stringify(create.json?.data ?? null));

const list = await request('GET', '/handoffs?targetDepartment=IPD&status=PENDING', doctor);
const listRows = list.json?.data ?? [];
check('list handoffs 200', list.status === 200, `${list.status}`);
check('created handoff listed', Array.isArray(listRows) && listRows.some((row) => row.id === handoffId));

const accept = await request('POST', `/handoffs/${handoffId}/accept`, doctor);
check('accept handoff', accept.status === 200 && accept.json?.data?.status === 'ACCEPTED', `${accept.status} ${accept.text.slice(0, 160)}`);
const complete = await request('POST', `/handoffs/${handoffId}/complete`, doctor);
check('complete handoff', complete.status === 200 && complete.json?.data?.status === 'COMPLETED', `${complete.status} ${complete.text.slice(0, 160)}`);

const second = await request('POST', '/handoffs', doctor, {
  patientId,
  sourceDepartment: 'OPD',
  targetDepartment: 'PHARMACY',
  sourceType: 'OP',
  targetType: 'PHARMACY',
  title: `QA cancel handoff ${stamp}`,
  priority: 'ROUTINE',
});
const secondId = second.json?.data?.id;
const cancel = await request('POST', `/handoffs/${secondId}/cancel`, doctor);
check('cancel pending handoff', cancel.status === 200 && cancel.json?.data?.status === 'CANCELLED', `${cancel.status}`);

const rejectCreate = await request('POST', '/handoffs', doctor, {
  patientId,
  sourceDepartment: 'WARD',
  targetDepartment: 'RADIOLOGY',
  sourceType: 'IPD',
  targetType: 'RADIOLOGY',
  title: `QA reject handoff ${stamp}`,
  priority: 'STAT',
});
const rejectId = rejectCreate.json?.data?.id;
const reject = await request('POST', `/handoffs/${rejectId}/reject`, doctor, { reason: 'Patient already scanned' });
check('reject handoff', reject.status === 200 && reject.json?.data?.status === 'REJECTED', `${reject.status} ${reject.text.slice(0, 160)}`);

const viewerCreate = await request('POST', '/handoffs', viewer, {
  patientId,
  sourceDepartment: 'EMERGENCY',
  targetDepartment: 'IPD',
  title: 'viewer must not create',
});
check('viewer create denied', [401, 403].includes(viewerCreate.status), `${viewerCreate.status}`);

const summary = await request('GET', '/handoffs/summary', doctor);
check('handoff summary 200', summary.status === 200 && Array.isArray(summary.json?.data));

console.log(`\n${passed} passed, ${failed} failed`);
process.exit(failed === 0 ? 0 : 1);
