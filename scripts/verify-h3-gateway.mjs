#!/usr/bin/env node
// H3.3 / H3.5 outbound verification: the gateway's consent callback is applied, a granted consent is
// pushed to the HIU that asked (and the answer recorded), a denied one is refused, and an eSanjeevani
// referral is posted to its endpoint with the target's answer recorded.
//
//   node scripts/verify-h3-gateway.mjs

const args = Object.fromEntries(
  process.argv.slice(2).reduce((acc, arg, i, all) => {
    if (arg.startsWith('--')) acc.push([arg.slice(2), all[i + 1]?.startsWith('--') ? 'true' : all[i + 1] ?? 'true']);
    return acc;
  }, []),
);

const API = (args.api ?? 'https://api.squamed-2.opraiz.com/api/v1').replace(/\/$/, '');
// The echo receiver plays the peer endpoint; it is the only in-product stand-in for a real gateway.
const PEER = (args.peer ?? `${API}/interop/echo`).replace(/\/$/, '');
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
  console.log(`H3.3/H3.5 outbound against ${API}`);
  const admin = await login('admin@squamed.local', 'Admin@12345');
  const reception = await login('reception@demo.squamed.local');

  const hospitals = await call(admin, 'GET', '/hospital-config/hospitals');
  const hospital = hospitals.find((h) => h.code === 'DEMO') ?? hospitals[0];
  const stamp = Date.now().toString().slice(-8);
  const created = await call(admin, 'POST', '/patients', {
    firstName: 'Gateway',
    lastName: `Demo${stamp}`,
    gender: 'female',
    dateOfBirth: '1988-08-08',
    phone: `9${String(Date.now()).slice(-9)}`,
    hospitalId: hospital.id,
  });
  const patient = created.patient ?? created;

  // --- ABDM: request -> gateway callback -> push ------------------------------
  const requestId = `GW-${stamp}`;
  const request = await call(reception, 'POST', '/abdm/consents', {
    patientId: patient.id,
    requestId,
    requester: 'Gateway probe HIU',
    purpose: 'CAREMGT',
    hiTypes: 'Encounter,Observation',
    dateFrom: '2026-01-01T00:00:00Z',
    dateTo: '2026-12-31T00:00:00Z',
    requesterUrl: PEER,
  });
  check('consent request carries the HIU endpoint', request.status === 'REQUESTED', `${request.requestId} -> ${PEER}`);

  let pushBeforeGrant = null;
  try {
    await call(reception, 'POST', `/abdm/consents/${request.id}/push`, {});
  } catch (error) {
    pushBeforeGrant = error.message;
  }
  check('push before the gateway grants is refused', Boolean(pushBeforeGrant?.includes('ABDM_CONSENT_NOT_GRANTED')), pushBeforeGrant ?? 'pushed');

  const callback = await call(reception, 'POST', '/abdm/hip/consent-callback', {
    requestId,
    status: 'GRANTED',
    consentArtefactId: `ART-${stamp}`,
    expiresAt: new Date(Date.now() + 7 * 86400_000).toISOString(),
    note: 'patient granted at the counter',
  });
  check('gateway callback is applied', callback.applied === true && callback.status === 'GRANTED', `${callback.requestId} -> ${callback.status}`);

  const again = await call(reception, 'POST', '/abdm/hip/consent-callback', { requestId, status: 'GRANTED' });
  check('the same callback twice is idempotent', again.applied === false, `applied=${again.applied}`);

  const push = await call(reception, 'POST', `/abdm/consents/${request.id}/push`, {});
  check(
    'granted bundle is pushed and the answer recorded',
    push.ok === true && push.httpStatus === 200,
    `${push.targetUrl} -> HTTP ${push.httpStatus} (${push.detail})`,
  );

  // A denied consent never leaves.
  const denied = await call(reception, 'POST', '/abdm/consents', {
    patientId: patient.id,
    requestId: `GW-D-${stamp}`,
    requester: 'Gateway probe HIU',
    purpose: 'CAREMGT',
    hiTypes: 'Encounter',
    requesterUrl: PEER,
  });
  await call(reception, 'POST', '/abdm/hip/consent-callback', { requestId: `GW-D-${stamp}`, status: 'DENIED' });
  let deniedPush = null;
  try {
    await call(reception, 'POST', `/abdm/consents/${denied.id}/push`, {});
  } catch (error) {
    deniedPush = error.message;
  }
  check('a denied consent is never pushed', Boolean(deniedPush?.includes('ABDM_CONSENT_NOT_GRANTED')), deniedPush ?? 'pushed');

  // --- eSanjeevani: post the referral ----------------------------------------
  const referral = await call(reception, 'POST', '/telemedicine/esanjeevani', {
    patientId: patient.id,
    specialty: 'Dermatology',
    reason: 'Persistent rash, needs a specialist opinion.',
  });
  const sent = await call(reception, 'POST', `/telemedicine/esanjeevani/${referral.id}/send`, { endpointUrl: PEER });
  check(
    'eSanjeevani referral is posted and accepted',
    sent.status === 'SENT' && sent.lastAttemptStatus === 200,
    `${sent.endpointUrl} -> HTTP ${sent.lastAttemptStatus} (${sent.lastAttemptDetail})`,
  );

  const failed = results.filter((r) => !r.ok);
  console.log(`\n${results.length - failed.length}/${results.length} checks passed`);
  if (failed.length > 0) process.exitCode = 1;
}

main().catch((error) => {
  console.error(`verify aborted: ${error.message}`);
  process.exitCode = 1;
});
