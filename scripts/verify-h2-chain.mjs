#!/usr/bin/env node
// H2.1 verification: scribe -> signed note -> coding -> claim with ICD codes, each behind its own
// human gate and its own permission. Also proves the negative: a claim on an uncoded encounter is
// refused.
//
//   node scripts/verify-h2-chain.mjs
//   node scripts/verify-h2-chain.mjs --api https://api.squamed-2.opraiz.com/api/v1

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
  console.log(`H2.1 chain against ${API}`);
  const admin = await login('admin@squamed.local', 'Admin@12345');
  const doctor = await login('doctor@demo.squamed.local');
  const coder = await login('coder@demo.squamed.local');
  const billing = await login('billing@demo.squamed.local');

  const hospitals = await call(admin, 'GET', '/hospital-config/hospitals');
  const hospital = hospitals.find((h) => h.code === 'DEMO') ?? hospitals[0];
  const stamp = Date.now().toString().slice(-8);

  const created = await call(admin, 'POST', '/patients', {
    firstName: 'Chain',
    lastName: `Demo${stamp}`,
    gender: 'male',
    dateOfBirth: '1979-06-02',
    phone: `9${String(Date.now()).slice(-9)}`,
    hospitalId: hospital.id,
  });
  const patient = created.patient ?? created;

  const encounter = await call(doctor, 'POST', '/encounters', {
    patientId: patient.id,
    chiefComplaint: 'productive cough and fever',
    reason: 'walk-in',
  });

  // 1. scribe session -> transcript -> AI draft -> sign
  const consent = await call(doctor, 'POST', '/consents', {
    hospitalId: hospital.id,
    patientId: patient.id,
    purpose: 'treatment',
    scope: 'AI scribe documentation of this consultation',
    signedByName: `${patient.firstName ?? 'Chain'} ${patient.lastName ?? ''}`.trim(),
  });
  const session = await call(doctor, 'POST', '/scribe/sessions', {
    patientId: patient.id,
    encounterId: encounter.id,
    patientName: `${patient.firstName ?? 'Chain'} ${patient.lastName ?? ''}`.trim(),
    chiefComplaint: 'productive cough and fever',
    consentId: consent.id,
  });
  await call(doctor, 'POST', `/scribe/sessions/${session.id}/transcript`, {
    text: 'Doctor: How long have you had the cough? Patient: Four days, with fever at night. Doctor: Any breathlessness? Patient: Only on stairs. Doctor: I will start you on an antibiotic and review in three days.',
  });
  const drafted = await call(doctor, 'POST', `/scribe/sessions/${session.id}/generate`, {});
  check('scribe draft generated', Boolean(drafted?.draft), `${(drafted?.draft ?? '').slice(0, 60)}...`);
  await call(doctor, 'POST', `/scribe/sessions/${session.id}/sign`, {});

  // 2. the signed draft is a signed clinical note on the encounter
  const notes = await call(doctor, 'GET', `/encounters/${encounter.id}/notes`);
  const scribeNote = (notes ?? []).find((n) => n.noteType === 'scribe');
  check(
    'signed draft stored as a signed clinical note',
    Boolean(scribeNote?.isSigned) && Boolean(scribeNote?.body),
    scribeNote ? `note ${String(scribeNote.id).slice(0, 8)} signed=${scribeNote.isSigned}` : 'no scribe note',
  );

  await call(doctor, 'PATCH', `/encounters/${encounter.id}/complete`);

  // 3. coder gate: codes the completed encounter
  const coding = await call(coder, 'POST', `/him/encounters/${encounter.id}/coding`, { icdCodes: ['J18.9'], snomedCodes: [] });
  check('coder assigned ICD codes', (coding?.icdCodes ?? []).includes('J18.9'), `icdCodes=${(coding?.icdCodes ?? []).join(',')}`);

  // 4. money: a charge and the invoice the payer will see
  await call(billing, 'POST', '/billing/charges', {
    patientId: patient.id,
    chargeName: 'Pneumonia care package',
    chargeCode: 'PKG-PNEU',
    category: 'procedure',
    quantity: 1,
    unitPriceInr: 12500,
    reason: 'H2.1 chain verification',
  });
  const invoice = await call(billing, 'POST', '/billing/invoices', { patientId: patient.id, invoiceType: 'OP' });
  check('invoice issued', Boolean(invoice?.invoice?.id), `${invoice?.invoice?.invoiceNumber} ${invoice?.invoice?.currency} ${invoice?.invoice?.totalInr}`);

  // 5. payer + policy
  const payer = await call(billing, 'POST', '/insurance/payers', { code: `TPA${stamp}`, name: `Chain TPA ${stamp}`, payerType: 'TPA' });
  const policy = await call(billing, 'POST', '/insurance/policies', {
    patientId: patient.id,
    payerId: payer.id,
    policyNumber: `POL-${stamp}`,
    validFrom: '2026-01-01',
    validTo: '2027-12-31',
    coverageLimit: 500000,
  });

  // 6. claim carries the coder's diagnosis
  const claim = await call(billing, 'POST', '/claims/assemble', {
    policyId: policy.id,
    invoiceId: invoice.invoice.id,
    encounterId: encounter.id,
  });
  check('claim carries the ICD codes', claim?.icdCodes === 'J18.9', `${claim?.claimNumber} icd=${claim?.icdCodes} total=${claim?.totalAmount}`);

  const submitted = await call(billing, 'POST', `/claims/${claim.id}/submit`, {});
  check('claim submitted', submitted?.status === 'SUBMITTED', `status=${submitted?.status}`);

  // 7. negative: an uncoded encounter cannot back a claim
  const bare = await call(doctor, 'POST', '/encounters', { patientId: patient.id, chiefComplaint: 'follow-up', reason: 'walk-in' });
  await call(doctor, 'PATCH', `/encounters/${bare.id}/complete`);
  await call(billing, 'POST', '/billing/charges', {
    patientId: patient.id,
    chargeName: 'Follow-up review',
    chargeCode: 'CONSULT-FU',
    category: 'consultation',
    quantity: 1,
    unitPriceInr: 500,
    reason: 'H2.1 negative check',
  });
  const secondInvoice = await call(billing, 'POST', '/billing/invoices', { patientId: patient.id, invoiceType: 'OP' });
  let refused = null;
  try {
    await call(billing, 'POST', '/claims/assemble', {
      policyId: policy.id,
      invoiceId: secondInvoice.invoice.id,
      encounterId: bare.id,
    });
  } catch (error) {
    refused = error.message;
  }
  check('uncoded encounter refused', Boolean(refused?.includes('CLAIM_CODING_REQUIRED')), refused ?? 'no refusal');

  const failed = results.filter((r) => !r.ok);
  console.log(`\n${results.length - failed.length}/${results.length} checks passed`);
  if (failed.length > 0) process.exitCode = 1;
}

main().catch((error) => {
  console.error(`verify aborted: ${error.message}`);
  process.exitCode = 1;
});
