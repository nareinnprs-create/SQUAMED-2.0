#!/usr/bin/env node
// H3.3 verification: the HIP-side ABDM consent lifecycle. A request is filed, a denied artefact
// yields no data, a granted one yields a FHIR care-context bundle of exactly the consented types,
// and a revoked one is refused again.
//
//   node scripts/verify-h3-abdm.mjs
//   node scripts/verify-h3-abdm.mjs --api https://api.squamed-2.opraiz.com/api/v1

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
  console.log(`H3.3 ABDM consent against ${API}`);
  const admin = await login('admin@squamed.local', 'Admin@12345');
  const reception = await login('reception@demo.squamed.local');

  const hospitals = await call(admin, 'GET', '/hospital-config/hospitals');
  const hospital = hospitals.find((h) => h.code === 'DEMO') ?? hospitals[0];
  const stamp = Date.now().toString().slice(-8);

  const created = await call(admin, 'POST', '/patients', {
    firstName: 'Consent',
    lastName: `Demo${stamp}`,
    gender: 'male',
    dateOfBirth: '1981-01-09',
    phone: `9${String(Date.now()).slice(-9)}`,
    hospitalId: hospital.id,
  });
  const patient = created.patient ?? created;

  const request = await call(reception, 'POST', '/abdm/consents', {
    patientId: patient.id,
    requester: 'Apollo HIU (dr.rao@apollo.example)',
    purpose: 'CAREMGT',
    hiTypes: 'Encounter,Observation',
    dateFrom: '2026-01-01T00:00:00Z',
    dateTo: '2026-12-31T00:00:00Z',
  });
  check('consent request filed', request.status === 'REQUESTED', `${request.requestId} ${request.purpose} [${request.hiTypes.join(',')}]`);

  // Denied: no data leaves.
  await call(reception, 'POST', `/abdm/consents/${request.id}/deny`, { note: 'patient declined' });
  let deniedBundle = null;
  try {
    await call(reception, 'GET', `/abdm/care-context/${request.id}`);
  } catch (error) {
    deniedBundle = error.message;
  }
  check('denied consent yields no data', Boolean(deniedBundle?.includes('ABDM_CONSENT_NOT_GRANTED')), deniedBundle ?? 'data returned');

  // Granted: the bundle carries the consented types only. Use the portal patient, who has history.
  let subject = patient;
  try {
    const patientSeat = await login('patient@demo.squamed.local');
    const me = await call(patientSeat, 'GET', '/portal/me');
    if (me?.patientId) subject = { id: me.patientId };
  } catch {
    // fall back to the freshly created patient
  }
  const second = await call(reception, 'POST', '/abdm/consents', {
    patientId: subject.id,
    requester: 'Apollo HIU (dr.rao@apollo.example)',
    purpose: 'CAREMGT',
    hiTypes: 'Encounter,Observation',
    dateFrom: '2026-01-01T00:00:00Z',
    dateTo: '2026-12-31T00:00:00Z',
  });
  const granted = await call(reception, 'POST', `/abdm/consents/${second.id}/grant`, { note: 'patient agreed at the counter' });
  const bundle = await call(reception, 'GET', `/abdm/care-context/${second.id}`);
  const types = [...new Set((bundle.entry ?? []).map((e) => e.resource?.resourceType))].sort();
  check(
    'granted consent yields a care-context bundle',
    granted.status === 'GRANTED' && bundle.resourceType === 'Bundle' && (bundle.entry ?? []).length > 0,
    `${bundle.type} total=${bundle.total} types=${types.join(',')}`,
  );
  check(
    'only the consented types are included',
    types.every((t) => t === 'Patient' || t === 'Encounter' || t === 'Observation'),
    types.join(',') || 'empty',
  );

  // Revoked: refused again.
  await call(reception, 'POST', `/abdm/consents/${second.id}/revoke`, {});
  let revokedBundle = null;
  try {
    await call(reception, 'GET', `/abdm/care-context/${second.id}`);
  } catch (error) {
    revokedBundle = error.message;
  }
  check('revoked consent is refused', Boolean(revokedBundle?.includes('ABDM_CONSENT_NOT_GRANTED')), revokedBundle ?? 'data returned');

  // The lifecycle is visible to the hospital.
  const list = await call(reception, 'GET', '/abdm/consents');
  const mine = list.filter((c) => c.patientId === patient.id || c.patientId === subject.id).map((c) => c.status);
  check('consent register lists every decision', mine.includes('DENIED') && mine.includes('REVOKED'), mine.join(','));

  const failed = results.filter((r) => !r.ok);
  console.log(`\n${results.length - failed.length}/${results.length} checks passed`);
  if (failed.length > 0) process.exitCode = 1;
}

main().catch((error) => {
  console.error(`verify aborted: ${error.message}`);
  process.exitCode = 1;
});
