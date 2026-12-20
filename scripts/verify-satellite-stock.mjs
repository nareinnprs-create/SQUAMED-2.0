#!/usr/bin/env node
// Verification for satellite pharmacy stock: locations, location stock reads, viewer denial,
// and a pharmacist end-to-end create -> transfer -> dispense -> return cycle.
// Creates real stock/charge rows, so reset the hosted demo data afterwards.
//
//   node scripts/verify-satellite-stock.mjs
//   SQUAMED_API_BASE=http://localhost:8080/api/v1 node scripts/verify-satellite-stock.mjs

const API = (process.env.SQUAMED_API_BASE ?? 'https://api.squamed-2.opraiz.com/api/v1').replace(/\/$/, '');
const PASSWORD = 'Demo@12345';
const EXPECTED_LOCATIONS = [
  'MAIN',
  'EMERGENCY',
  'OT',
  'ICU',
  'DIALYSIS',
  'ONCOLOGY_DAYCARE',
  'CATH_LAB',
  'LABOUR_ROOM',
  'NICU',
  'WARD',
  'CSSD',
];
const results = [];

async function request(token, method, path, body) {
  const response = await fetch(`${API}${path}`, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
    signal: AbortSignal.timeout(120_000),
  });
  const json = await response.json().catch(() => null);
  return { status: response.status, ok: response.ok, json, data: json?.data };
}

async function call(token, method, path, body) {
  const res = await request(token, method, path, body);
  if (!res.ok) throw new Error(`${method} ${path} -> ${res.json?.error?.message ?? `HTTP ${res.status}`}`);
  return res.data;
}

async function login(username) {
  return (await call(null, 'POST', '/auth/login', { username, password: PASSWORD })).accessToken;
}

function check(name, ok, detail) {
  results.push({ name, ok, detail });
  console.log(`  ${ok ? 'ok  ' : 'FAIL'} ${name}${detail ? ` — ${detail}` : ''}`);
}

function stockQuantity(rows, drugName) {
  if (!Array.isArray(rows)) return null;
  const matching = rows.filter((r) => r.drugName === drugName);
  if (matching.length === 0) return null;
  return matching.reduce((sum, r) => sum + Number(r.quantityOnHand ?? r.quantity ?? 0), 0);
}

async function main() {
  console.log(`satellite stock against ${API}`);

  const viewer = await login('viewer@demo.squamed.local');
  const pharmacist = await login('pharmacy@demo.squamed.local');

  // --- locations + stock reads ------------------------------------------------
  const locations = await call(pharmacist, 'GET', '/pharmacy/satellite/locations');
  const codes = new Set(
    (Array.isArray(locations) ? locations : []).map((l) => (typeof l === 'string' ? l : String(l.code ?? l.location ?? ''))),
  );
  const missing = EXPECTED_LOCATIONS.filter((code) => !codes.has(code));
  check(
    'satellite locations include the full location set',
    Array.isArray(locations) && missing.length === 0,
    missing.length === 0 ? `${codes.size} location(s)` : `missing ${missing.join(', ')}`,
  );

  const emergencyBefore = await request(pharmacist, 'GET', '/pharmacy/satellite/stock?location=EMERGENCY');
  check(
    'GET EMERGENCY satellite stock returns 200 array',
    emergencyBefore.status === 200 && Array.isArray(emergencyBefore.data),
    `HTTP ${emergencyBefore.status}${Array.isArray(emergencyBefore.data) ? `, ${emergencyBefore.data.length} row(s)` : ''}`,
  );

  // --- viewer denial ----------------------------------------------------------
  const viewerTransfer = await request(viewer, 'POST', '/pharmacy/satellite/transfer', {
    drugName: 'QA Satellite Denied',
    fromLocation: 'MAIN',
    toLocation: 'EMERGENCY',
    quantity: 1,
  });
  check(
    'viewer satellite transfer is denied',
    viewerTransfer.status === 401 || viewerTransfer.status === 403,
    `HTTP ${viewerTransfer.status}`,
  );

  const viewerDispense = await request(viewer, 'POST', '/pharmacy/satellite/dispense', {
    patientId: '00000000-0000-0000-0000-000000000000',
    encounterId: '00000000-0000-0000-0000-000000000000',
    location: 'EMERGENCY',
    drugName: 'QA Satellite Denied',
    quantity: 1,
  });
  check(
    'viewer satellite dispense is denied',
    viewerDispense.status === 401 || viewerDispense.status === 403,
    `HTTP ${viewerDispense.status}`,
  );

  // --- pharmacist E2E ---------------------------------------------------------
  const stamp = Date.now();
  const drugName = `QA Satellite Test ${stamp}`;
  const expiry = new Date(stamp + 365 * 24 * 60 * 60 * 1000).toISOString().slice(0, 10);

  const created = await call(pharmacist, 'POST', '/pharmacy/stock', {
    drugName,
    location: 'MAIN',
    quantityOnHand: 5,
    batchNumber: 'TEST',
    expiryDate: expiry,
    unitPrice: 10,
  });
  check(
    'stock created in MAIN with qty 5',
    created?.drugName === drugName && created?.location === 'MAIN' && Number(created?.quantityOnHand) === 5,
    `${created?.drugName} @ ${created?.location} qty=${created?.quantityOnHand} batch=${created?.batchNumber}`,
  );

  const transfer = await call(pharmacist, 'POST', '/pharmacy/satellite/transfer', {
    drugName,
    fromLocation: 'MAIN',
    toLocation: 'EMERGENCY',
    quantity: 2,
    batchNumber: 'TEST',
    note: 'QA satellite verification',
  });
  check(
    'transfer 2 MAIN -> EMERGENCY',
    Number(transfer?.quantity ?? 2) === 2,
    `from=${transfer?.fromBalance ?? '?'} to=${transfer?.toBalance ?? '?'}`,
  );

  const emergencyAfterTransfer = await call(pharmacist, 'GET', '/pharmacy/satellite/stock?location=EMERGENCY');
  const qtyAfterTransfer = stockQuantity(emergencyAfterTransfer, drugName);
  check('EMERGENCY stock shows qty 2', qtyAfterTransfer === 2, `qty=${qtyAfterTransfer}`);

  const patientsRaw = await call(pharmacist, 'GET', '/patients?page=0&size=1');
  const patients = Array.isArray(patientsRaw)
    ? patientsRaw
    : Array.isArray(patientsRaw?.content)
      ? patientsRaw.content
      : Array.isArray(patientsRaw?.items)
        ? patientsRaw.items
        : Array.isArray(patientsRaw?.patients)
          ? patientsRaw.patients
          : [];
  const patientId = patients[0]?.id ?? patients[0]?.patientId;
  check('first patient available for dispense', Boolean(patientId), patientId ? `patient ${String(patientId).slice(0, 8)}` : 'no patient');

  if (!patientId) {
    throw new Error('cannot dispense without a patient');
  }

  const dispense = await call(pharmacist, 'POST', '/pharmacy/satellite/dispense', {
    patientId,
    encounterId: patientId,
    location: 'EMERGENCY',
    drugName,
    quantity: 1,
  });
  check(
    'dispense 1 from EMERGENCY is billed with a charge id',
    dispense?.billed === true && dispense?.chargeId != null,
    `billed=${dispense?.billed} charge=${dispense?.chargeId} total=${dispense?.totalPrice ?? '?'}`,
  );

  const emergencyAfterDispense = await call(pharmacist, 'GET', '/pharmacy/satellite/stock?location=EMERGENCY');
  const qtyAfterDispense = stockQuantity(emergencyAfterDispense, drugName);
  check('EMERGENCY stock now shows qty 1', qtyAfterDispense === 1, `qty=${qtyAfterDispense}`);

  const dispensationId = dispense?.dispensationId ?? dispense?.id;
  check('dispense returns a dispensation id for return', Boolean(dispensationId), String(dispensationId ?? '-'));

  if (dispensationId) {
    const returned = await call(
      pharmacist,
      'POST',
      `/pharmacy/satellite/dispense/${encodeURIComponent(String(dispensationId))}/return`,
      { quantity: 1, reason: 'QA satellite verification return' },
    );
    check(
      'return 1 against the dispensation',
      Number(returned?.returnedQuantity ?? returned?.quantity ?? NaN) === 1,
      `returned=${returned?.returnedQuantity ?? '?'} balance=${returned?.stockBalance ?? '?'}`,
    );

    const emergencyAfterReturn = await call(pharmacist, 'GET', '/pharmacy/satellite/stock?location=EMERGENCY');
    const qtyAfterReturn = stockQuantity(emergencyAfterReturn, drugName);
    check('EMERGENCY stock restored to qty 2', qtyAfterReturn === 2, `qty=${qtyAfterReturn}`);
  } else {
    check('EMERGENCY stock restored to qty 2', false, 'skipped: no dispensationId');
  }

  const failed = results.filter((r) => !r.ok);
  console.log(`\n${results.length - failed.length}/${results.length} checks passed`);
  console.log('note: hosted demo data was mutated (stock, transfer, dispense, charge); reset it after this run.');
  if (failed.length > 0) process.exitCode = 1;
}

main().catch((error) => {
  console.error(`verify aborted: ${error.message}`);
  process.exitCode = 1;
});
