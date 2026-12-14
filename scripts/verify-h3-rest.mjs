#!/usr/bin/env node
// H3.4-H3.7 verification: scheme packages and the NHCX bundle, the eSanjeevani referral lifecycle, the
// marketplace GA gates, and DPDP rights plus care transitions.
//
//   node scripts/verify-h3-rest.mjs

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
  console.log(`H3.4-H3.7 against ${API}`);
  const admin = await login('admin@squamed.local', 'Admin@12345');
  const reception = await login('reception@demo.squamed.local');
  const billing = await login('billing@demo.squamed.local');
  const doctor = await login('doctor@demo.squamed.local');
  const hospitalAdmin = await login('hospital.admin@demo.squamed.local');

  const hospitals = await call(admin, 'GET', '/hospital-config/hospitals');
  const hospital = hospitals.find((h) => h.code === 'DEMO') ?? hospitals[0];
  const stamp = Date.now().toString().slice(-8);

  // --- H3.4 scheme packages ---------------------------------------------------
  const pmjay = await call(billing, 'GET', '/billing/packages?scheme=PMJAY');
  const cghs = await call(billing, 'GET', '/billing/packages?scheme=CGHS');
  check(
    'PM-JAY and CGHS packages are listed',
    (pmjay ?? []).length >= 3 && (cghs ?? []).length >= 3 && pmjay.every((p) => p.scheme === 'PMJAY'),
    `PMJAY=${pmjay?.length} CGHS=${cghs?.length} e.g. ${pmjay?.[0]?.code} ${pmjay?.[0]?.versions?.[0]?.priceQar}`,
  );

  // --- H3.4 NHCX bundle -------------------------------------------------------
  const created = await call(admin, 'POST', '/patients', {
    firstName: 'Nhcx',
    lastName: `Demo${stamp}`,
    gender: 'male',
    dateOfBirth: '1975-05-15',
    phone: `9${String(Date.now()).slice(-9)}`,
    hospitalId: hospital.id,
  });
  const patient = created.patient ?? created;
  const encounter = await call(doctor, 'POST', '/encounters', { patientId: patient.id, chiefComplaint: 'fever', reason: 'walk-in' });
  await call(doctor, 'PATCH', `/encounters/${encounter.id}/complete`);
  await call(billing, 'POST', '/billing/charges', {
    patientId: patient.id,
    chargeName: 'Scheme package probe',
    chargeCode: `PKG-${stamp}`,
    category: 'procedure',
    quantity: 1,
    unitPriceQar: 4500,
    reason: 'H3.4 verification',
  });
  const invoice = await call(billing, 'POST', '/billing/invoices', { patientId: patient.id, invoiceType: 'OP' });
  const payer = await call(billing, 'POST', '/insurance/payers', { code: `NHCX${stamp}`, name: `NHCX TPA ${stamp}`, payerType: 'PMJAY' });
  const policy = await call(billing, 'POST', '/insurance/policies', {
    patientId: patient.id,
    payerId: payer.id,
    policyNumber: `POL-${stamp}`,
    validFrom: '2026-01-01',
    validTo: '2027-12-31',
    coverageLimit: 500000,
  });
  const claim = await call(billing, 'POST', '/claims/assemble', { policyId: policy.id, invoiceId: invoice.invoice.id });
  const bundle = await call(billing, 'GET', `/nhcx/claims/${claim.id}/bundle`);
  check(
    'NHCX claim bundle is complete',
    bundle?.bundleType === 'claim' && bundle?.claim?.claimNumber === claim.claimNumber && (bundle?.items ?? []).length > 0,
    `${bundle?.claim?.claimNumber} items=${bundle?.items?.length} total=${bundle?.claim?.totalAmount}`,
  );

  // --- H3.5 eSanjeevani -------------------------------------------------------
  const referral = await call(reception, 'POST', '/telemedicine/esanjeevani', {
    patientId: patient.id,
    specialty: 'Cardiology',
    reason: 'Needs an expert opinion; local cardiologist unavailable tonight.',
  });
  const sent = await call(reception, 'POST', `/telemedicine/esanjeevani/${referral.id}/status`, {
    status: 'SENT',
    externalRef: `ESJ-${stamp}`,
  });
  let closed = null;
  await call(reception, 'POST', `/telemedicine/esanjeevani/${referral.id}/status`, { status: 'COMPLETED' });
  try {
    await call(reception, 'POST', `/telemedicine/esanjeevani/${referral.id}/status`, { status: 'SENT' });
  } catch (error) {
    closed = error.message;
  }
  check(
    'eSanjeevani referral moves and closes',
    sent.status === 'SENT' && sent.externalRef === `ESJ-${stamp}` && Boolean(closed?.includes('ESANJEEVANI_REFERRAL_CLOSED')),
    `${referral.status} -> ${sent.status} (${sent.externalRef}); after completion: ${closed ?? 'reopened'}`,
  );

  // --- H3.6 marketplace GA ----------------------------------------------------
  const developer = await call(admin, 'POST', '/developer/accounts', {
    name: `GA Dev ${stamp}`,
    email: `ga${stamp}@labs.squamed.example`,
    organization: 'Squamed Labs',
  });
  const app = await call(admin, 'POST', '/developer/apps', {
    developerId: developer.id,
    hospitalId: hospital.id,
    name: `GA app ${stamp}`,
    scopes: ['patient:read:patient'],
  });
  const agentCode = `ga-agent-${stamp}`;
  await call(admin, 'POST', '/agent-sdk/agents', {
    appId: app.id,
    code: agentCode,
    name: `GA agent ${stamp}`,
    description: 'H3.6 verification agent',
    tools: ['ping'],
  });
  const listing = await call(admin, 'POST', '/marketplace/listings', {
    code: `GA-${stamp}`,
    name: `GA probe ${stamp}`,
    listingType: 'AI_AGENT',
    developerId: developer.id,
    description: 'H3.6 verification listing',
    version: '1.0.0',
    linkedAgentCode: agentCode,
  });
  let earlyInstall = null;
  try {
    await call(admin, 'POST', `/marketplace/listings/${listing.id}/install`, { hospitalId: hospital.id });
  } catch (error) {
    earlyInstall = error.message;
  }
  await call(admin, 'POST', `/marketplace/listings/${listing.id}/security-gate`, { passed: true, notes: 'automated scan clean' });
  // GA gate: an AI agent listing needs a passing eval on its own subject before certification.
  await call(doctor, 'POST', '/ai/governance/evals', {
    capability: 'agent',
    subject: `agent:${agentCode}`,
    suiteName: 'marketplace-ga',
    casesPassed: 10,
    casesTotal: 10,
    notes: 'H3.6 verification',
  });
  await call(admin, 'POST', `/marketplace/listings/${listing.id}/certification`, {
    results: { security_review: true, eval_passed: true, docs_complete: true, support_contact: true },
    notes: 'GA probe',
  });
  await call(admin, 'POST', `/marketplace/listings/${listing.id}/certify`, {});
  await call(admin, 'POST', `/marketplace/listings/${listing.id}/publish`, {});
  const installed = await call(admin, 'POST', `/marketplace/listings/${listing.id}/install`, { hospitalId: hospital.id });
  check(
    'marketplace gates hold and install works after publish',
    Boolean(earlyInstall) && Boolean(installed?.id),
    `before publish: ${earlyInstall ?? 'installed'}; after: install ${String(installed?.id).slice(0, 8)}`,
  );

  // --- H3.7 DPDP --------------------------------------------------------------
  const access = await call(reception, 'POST', '/dpdp/requests', {
    patientId: patient.id,
    requestType: 'ACCESS',
    note: 'data principal asked at the counter',
  });
  const accessResult = await call(reception, 'POST', `/dpdp/requests/${access.id}/fulfil`, {});
  check(
    'DPDP access request returns the principal data',
    accessResult.request.status === 'FULFILLED' && accessResult.data?.patient?.mrn === patient.mrn,
    `mrn=${accessResult.data?.patient?.mrn} encounters=${accessResult.data?.encounters}`,
  );

  const erasure = await call(reception, 'POST', '/dpdp/requests', { patientId: patient.id, requestType: 'ERASURE' });
  const erasureResult = await call(reception, 'POST', `/dpdp/requests/${erasure.id}/fulfil`, {});
  const after = await call(reception, 'GET', `/patients?query=${encodeURIComponent(patient.mrn)}`);
  const anonymised = (after ?? []).find((p) => p.id === patient.id);
  check(
    'DPDP erasure anonymises the person, keeps the record',
    erasureResult.request.status === 'FULFILLED' &&
      anonymised?.firstName === 'ERASED' &&
      anonymised?.phone === null &&
      anonymised?.mrn === patient.mrn,
    `name=${anonymised?.firstName} phone=${anonymised?.phone ?? 'null'} mrn kept=${anonymised?.mrn}`,
  );

  const transition = await call(reception, 'POST', '/dpdp/transitions', {
    patientId: patient.id,
    fromFlow: 'OPD',
    toFlow: 'HOMECARE',
    reason: 'stable, home care with tele follow-up',
  });
  let sameFlow = null;
  try {
    await call(reception, 'POST', '/dpdp/transitions', { patientId: patient.id, fromFlow: 'OPD', toFlow: 'OPD' });
  } catch (error) {
    sameFlow = error.message;
  }
  check(
    'care transitions are logged, a no-op is refused',
    transition.fromFlow === 'OPD' && transition.toFlow === 'HOMECARE' && Boolean(sameFlow?.includes('TRANSITION_SAME_FLOW')),
    `OPD -> ${transition.toFlow}; same-flow: ${sameFlow ?? 'accepted'}`,
  );

  const failed = results.filter((r) => !r.ok);
  console.log(`\n${results.length - failed.length}/${results.length} checks passed`);
  if (failed.length > 0) process.exitCode = 1;
}

main().catch((error) => {
  console.error(`verify aborted: ${error.message}`);
  process.exitCode = 1;
});
