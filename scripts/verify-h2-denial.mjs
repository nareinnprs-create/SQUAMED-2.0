#!/usr/bin/env node
// H2.2 verification: the denial score reacts to the three things payers reject on - missing coding,
// missing pre-authorisation on a large claim, and this payer's own denial record.
//
//   node scripts/verify-h2-denial.mjs
//   node scripts/verify-h2-denial.mjs --api https://api.squamed-2.opraiz.com/api/v1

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

const risk = (token, policyId, invoiceId) =>
  call(token, 'GET', `/claims/denial-risk?policyId=${policyId}&invoiceId=${invoiceId}`);

async function main() {
  console.log(`H2.2 denial risk against ${API}`);
  const admin = await login('admin@squamed.local', 'Admin@12345');
  const doctor = await login('doctor@demo.squamed.local');
  const coder = await login('coder@demo.squamed.local');
  const billing = await login('billing@demo.squamed.local');

  const hospitals = await call(admin, 'GET', '/hospital-config/hospitals');
  const hospital = hospitals.find((h) => h.code === 'DEMO') ?? hospitals[0];
  const stamp = Date.now().toString().slice(-8);

  const created = await call(admin, 'POST', '/patients', {
    firstName: 'Risk',
    lastName: `Demo${stamp}`,
    gender: 'male',
    dateOfBirth: '1972-09-30',
    phone: `9${String(Date.now()).slice(-9)}`,
    hospitalId: hospital.id,
  });
  const patient = created.patient ?? created;

  const payer = await call(billing, 'POST', '/insurance/payers', { code: `RISK${stamp}`, name: `Risk TPA ${stamp}`, payerType: 'TPA' });
  const policy = await call(billing, 'POST', '/insurance/policies', {
    patientId: patient.id,
    payerId: payer.id,
    policyNumber: `POL-${stamp}`,
    validFrom: '2026-01-01',
    validTo: '2027-12-31',
    coverageLimit: 500000,
  });

  async function newInvoice(amount) {
    await call(billing, 'POST', '/billing/charges', {
      patientId: patient.id,
      chargeName: `Risk probe ${amount}`,
      chargeCode: `RISK-${amount}`,
      category: 'procedure',
      quantity: 1,
      unitPriceQar: amount,
      reason: 'H2.2 verification',
    });
    const invoice = await call(billing, 'POST', '/billing/invoices', { patientId: patient.id, invoiceType: 'OP' });
    return invoice.invoice;
  }

  // A. fully documented, small claim: nothing to predict.
  const encounter = await call(doctor, 'POST', '/encounters', { patientId: patient.id, chiefComplaint: 'review', reason: 'walk-in' });
  await call(doctor, 'PATCH', `/encounters/${encounter.id}/complete`);
  await call(coder, 'POST', `/him/encounters/${encounter.id}/coding`, { icdCodes: ['I10'], snomedCodes: [] });
  const clean = await newInvoice(12500);
  const cleanClaim = await call(billing, 'POST', '/claims/assemble', {
    policyId: policy.id,
    invoiceId: clean.id,
    encounterId: encounter.id,
  });
  check('documented small claim scores low', cleanClaim.denialRisk < 30, `score=${cleanClaim.denialRisk}`);

  // B. no coding on the claim: the documentation gap is priced in.
  const uncoded = await newInvoice(5000);
  const uncodedClaim = await call(billing, 'POST', '/claims/assemble', { policyId: policy.id, invoiceId: uncoded.id });
  const uncodedRisk = await risk(billing, policy.id, uncoded.id);
  check(
    'uncoded claim is flagged',
    uncodedClaim.denialRisk >= 45 && uncodedRisk.reasons.some((r) => r.toLowerCase().includes('no icd codes')),
    `score=${uncodedClaim.denialRisk} reasons=${uncodedRisk.reasons.join('; ')}`,
  );

  // C. large claim with no approved pre-authorisation.
  const large = await newInvoice(40000);
  const largeRisk = await risk(billing, policy.id, large.id);
  check(
    'large claim without pre-auth is flagged',
    largeRisk.reasons.some((r) => r.toLowerCase().includes('pre-authorisation')),
    `score=${largeRisk.score} reasons=${largeRisk.reasons.join('; ')}`,
  );

  // D. the payer's own denial record raises the score.
  await call(billing, 'POST', `/claims/${cleanClaim.id}/submit`, {});
  await call(billing, 'POST', `/claims/${cleanClaim.id}/status`, {
    status: 'DENIED',
    denialCode: 'CO-16',
    denialReason: 'Missing documentation',
  });
  const afterDenial = await risk(billing, policy.id, large.id);
  check(
    'payer denial history raises the score',
    afterDenial.score > largeRisk.score && afterDenial.reasons.some((r) => r.includes('denied')),
    `${largeRisk.score} -> ${afterDenial.score} (${afterDenial.band})`,
  );

  const failed = results.filter((r) => !r.ok);
  console.log(`\n${results.length - failed.length}/${results.length} checks passed`);
  if (failed.length > 0) process.exitCode = 1;
}

main().catch((error) => {
  console.error(`verify aborted: ${error.message}`);
  process.exitCode = 1;
});
