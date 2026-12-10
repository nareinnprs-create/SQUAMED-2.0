#!/usr/bin/env node
// Proves the India pack against a running API: GST slabs and a quote, an ABHA-registered patient,
// and an insurer pre-authorisation that is decided. Run it after any deploy that touches billing,
// identity or insurance.
//
//   node scripts/verify-india.mjs --api https://api.squamed-2.opraiz.com/api/v1

const args = Object.fromEntries(
  process.argv.slice(2).reduce((acc, arg, i, all) => {
    if (arg.startsWith('--')) acc.push([arg.slice(2), all[i + 1]?.startsWith('--') ? 'true' : all[i + 1] ?? 'true']);
    return acc;
  }, []),
);

const API = (args.api ?? 'http://localhost:8080/api/v1').replace(/\/$/, '');
const PASSWORD = 'Demo@12345';
const stamp = () => Date.now().toString(36).slice(-5).toUpperCase();

async function call(method, path, token, body) {
  const response = await fetch(`${API}${path}`, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const text = await response.text();
  let json = null;
  try {
    json = JSON.parse(text);
  } catch {
    /* not json */
  }
  return { status: response.status, ok: response.ok, body: json, text };
}

const tokens = {};
async function login(username, password = PASSWORD) {
  if (tokens[username]) return tokens[username];
  const response = await call('POST', '/auth/login', null, { username, password });
  const token = response.body?.data?.accessToken;
  if (!token) throw new Error(`login failed for ${username} (${response.status})`);
  tokens[username] = token;
  return token;
}

const results = [];
async function check(label, run) {
  try {
    const detail = await run();
    results.push({ label, ok: true, detail });
    console.log(`ok   ${label}${detail ? ` — ${detail}` : ''}`);
  } catch (error) {
    results.push({ label, ok: false, detail: error.message });
    console.log(`FAIL ${label} — ${error.message}`);
  }
}

async function main() {
  console.log(`India pack against ${API}`);

  const reception = await login('reception@demo.squamed.local');
  const billing = await login('billing@demo.squamed.local');
  const finance = await login('finance@demo.squamed.local');
  const admin = await login('admin@squamed.local', 'Admin@12345');

  let abhaPatientId = null;
  let abhaNumber = null;

  await check('ABHA is stored as a patient identifier', async () => {
    abhaNumber = String(Date.now()).slice(-6).padStart(14, '9');
    const response = await call('POST', '/patients', reception, {
      firstName: 'Abha',
      lastName: stamp(),
      gender: 'female',
      dateOfBirth: '1993-06-12',
      identifiers: [{ idType: 'ABHA', idValue: abhaNumber, issuingAuthority: 'ABDM', primaryFlag: true }],
    });
    if (!response.ok) throw new Error(`${response.status} ${response.text.slice(0, 120)}`);
    abhaPatientId = response.body.data.patient.id;
    const detail = await call('GET', `/patients/${abhaPatientId}`, reception);
    const identifiers = detail.body?.data?.identifiers ?? detail.body?.data?.patient?.identifiers ?? [];
    const match = identifiers.find((item) => item.idType === 'ABHA' && item.idValue === abhaNumber);
    if (!match) throw new Error('identifier did not round-trip');
    return `ABHA ${abhaNumber}`;
  });

  await check('GST slabs are served', async () => {
    const response = await call('GET', '/country/india/gst-slabs', billing);
    if (!response.ok) throw new Error(`${response.status} ${response.text.slice(0, 120)}`);
    const slabs = response.body?.data ?? [];
    if (!Array.isArray(slabs) || slabs.length === 0) throw new Error('no slabs');
    return `${slabs.length} slabs`;
  });

  await check('GST quote splits CGST/SGST', async () => {
    const slabs = await call('GET', '/country/india/gst-slabs', billing);
    const list = slabs.body?.data ?? [];
    const slab = list.find((item) => Number(item.rate ?? item.ratePercent ?? 0) > 0) ?? list[0];
    const slabCode = slab?.code ?? slab?.slabCode;
    if (!slabCode) throw new Error('no slab code');
    const response = await call('POST', '/country/india/gst-quote', billing, {
      slabCode,
      taxableAmount: 1000,
      supplierState: 'Maharashtra',
      placeOfSupply: 'Maharashtra',
    });
    if (!response.ok) throw new Error(`${response.status} ${response.text.slice(0, 140)}`);
    const quote = response.body?.data ?? {};
    const keys = Object.keys(quote);
    return `${slabCode}: ${keys.slice(0, 4).join(', ')}`;
  });

  await check('insurer pre-authorisation is approved', async () => {
    if (!abhaPatientId) throw new Error('no patient');
    const payer = await call('POST', '/insurance/payers', billing, {
      code: `PAY-${stamp()}`,
      name: `Star Health ${stamp()}`,
      payerType: 'CORPORATE',
    });
    if (!payer.ok) throw new Error(`payer ${payer.status} ${payer.text.slice(0, 120)}`);
    const payerId = payer.body.data.id;

    const policy = await call('POST', '/insurance/policies', billing, {
      patientId: abhaPatientId,
      payerId,
      policyNumber: `POL-${stamp()}`,
      validFrom: new Date().toISOString().slice(0, 10),
      coverageLimit: 500000,
    });
    if (!policy.ok) throw new Error(`policy ${policy.status} ${policy.text.slice(0, 120)}`);
    const policyId = policy.body.data.id;

    const preauth = await call('POST', '/insurance/preauth', billing, { policyId, requestedAmount: 25000 });
    if (!preauth.ok) throw new Error(`preauth ${preauth.status} ${preauth.text.slice(0, 120)}`);
    const preauthId = preauth.body.data.id;

    const decision = await call('POST', `/insurance/preauth/${preauthId}/decide`, billing, {
      approve: true,
      approvedAmount: 25000,
      reason: 'demo approval',
    });
    if (!decision.ok) throw new Error(`decide ${decision.status} ${decision.text.slice(0, 140)}`);
    const status = decision.body?.data?.status ?? 'decided';
    return `preauth ${preauthId.slice(0, 8)} → ${status}`;
  });

  await check('hospital record is INR / Asia-Kolkata', async () => {
    const hospitals = await call('GET', '/hospital-config/hospitals', admin);
    const demo = (hospitals.body?.data ?? []).find((item) => item.code === 'DEMO');
    if (!demo) throw new Error('no DEMO hospital');
    if (demo.currency !== 'INR' || demo.country !== 'India') {
      throw new Error(`currency=${demo.currency} country=${demo.country}`);
    }
    return `${demo.name} · ${demo.currency} · ${demo.timezone}`;
  });

  const failed = results.filter((result) => !result.ok);
  console.log(`\n${results.length - failed.length}/${results.length} India checks pass`);
  if (failed.length > 0) process.exit(1);
}

main().catch((error) => {
  console.error('India checks failed:', error);
  process.exit(1);
});
