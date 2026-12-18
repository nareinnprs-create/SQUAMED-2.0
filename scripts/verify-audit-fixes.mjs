#!/usr/bin/env node
// Verification for the whole-app audit fixes (V164 batch): cross-flow links, permission grants,
// endpoint corrections and the seeded master data. Read-mostly; it creates one throwaway patient.
//
//   node scripts/verify-audit-fixes.mjs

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

async function status(token, path) {
  const response = await fetch(`${API}${path}`, {
    headers: { ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    signal: AbortSignal.timeout(60_000),
  });
  return response.status;
}

async function login(username, password = 'Demo@12345') {
  return (await call(null, 'POST', '/auth/login', { username, password })).accessToken;
}

function check(name, ok, detail) {
  results.push({ name, ok, detail });
  console.log(`  ${ok ? 'ok  ' : 'FAIL'} ${name}${detail ? ` — ${detail}` : ''}`);
}

async function main() {
  console.log(`audit fixes against ${API}`);
  const admin = await login('admin@squamed.local', 'Admin@12345');
  const reception = await login('reception@demo.squamed.local');
  const doctor = await login('doctor@demo.squamed.local');
  const nurse = await login('nurse@demo.squamed.local');
  const pharmacy = await login('pharmacy@demo.squamed.local');
  const lab = await login('lab@demo.squamed.local');
  const radiology = await login('radiology@demo.squamed.local');
  const billing = await login('billing@demo.squamed.local');
  const ceo = await login('ceo@demo.squamed.local');
  const kitchen = await login('kitchen@demo.squamed.local');
  const sysadmin = await login('sysadmin@demo.squamed.local');
  const coo = await login('coo@demo.squamed.local');
  const cssd = await login('cssd@demo.squamed.local');
  const hospitalAdmin = await login('hospital.admin@demo.squamed.local');
  const surgeon = await login('surgeon@demo.squamed.local');

  const hospitals = await call(admin, 'GET', '/hospital-config/hospitals');
  const demo = hospitals.find((h) => h.code === 'DEMO') ?? hospitals[0];
  const stamp = Date.now().toString().slice(-8);

  const created = await call(admin, 'POST', '/patients', {
    firstName: 'Audit',
    lastName: `Fix${stamp}`,
    gender: 'male',
    dateOfBirth: '1983-07-07',
    phone: `9${String(Date.now()).slice(-9)}`,
    hospitalId: demo.id,
  });
  const patient = created.patient ?? created;

  // --- #5 visit -> encounter -> token -----------------------------------------
  const visit = await call(reception, 'POST', '/reception/visits', {
    patientId: patient.id,
    visitType: 'outpatient',
    priority: 'routine',
    reason: 'audit fix probe',
    addToQueue: true,
    queueType: 'consult',
  });
  check('visit + token created', Boolean(visit?.visit?.id), `${visit?.visit?.visitNumber} token ${visit?.queueEntry?.tokenNumber ?? '-'}`);

  const ctx = await call(doctor, 'GET', `/encounters/patient-context/${patient.id}`);
  check(
    'patient-context exposes visit and token',
    ctx?.activeVisitId === visit.visit.id && ctx?.activeToken === visit.queueEntry?.tokenNumber,
    `visit=${ctx?.activeVisitId?.slice(0, 8)} token=${ctx?.activeToken}`,
  );

  const encounter = await call(doctor, 'POST', '/encounters', { patientId: patient.id });
  const again = await call(doctor, 'POST', '/encounters', { patientId: patient.id });
  check('open encounter resumes instead of duplicating', encounter.id === again.id, `encounter ${encounter.id?.slice(0, 8)}`);

  const detail = await call(doctor, 'GET', `/encounters/${encounter.id}`);
  check('encounter is linked to the active visit', detail?.encounter?.visitId === visit.visit.id, `visitId=${detail?.encounter?.visitId?.slice(0, 8)}`);

  // --- #2 orders reach the lab and radiology worklists -------------------------
  const labOrder = await call(doctor, 'POST', `/encounters/${encounter.id}/orders`, {
    orderType: 'lab',
    orderCode: 'DEMO-CBC',
    orderName: 'Complete blood count',
    patientMrn: patient.mrn,
  });
  const labWorklist = await call(lab, 'GET', '/lab/orders');
  const inLab = (labWorklist ?? []).some((o) => o.id === labOrder?.linkedOrderId || o.patientId === patient.id);
  check('lab order from consultation reaches the lab worklist', Boolean(labOrder?.linkedOrderId) && inLab, `linked=${String(labOrder?.linkedOrderId).slice(0, 8)}`);

  const radOrder = await call(doctor, 'POST', `/encounters/${encounter.id}/orders`, {
    orderType: 'imaging',
    orderCode: 'DX',
    orderName: 'CHEST',
    patientMrn: patient.mrn,
  });
  const radWorklist = await call(radiology, 'GET', '/radiology/worklist');
  const inRad = (radWorklist ?? []).some((o) => o.id === radOrder?.linkedOrderId || o.patientId === patient.id);
  check('imaging order from consultation reaches radiology', Boolean(radOrder?.linkedOrderId) && inRad, `linked=${String(radOrder?.linkedOrderId).slice(0, 8)}`);

  // --- #4 triage in the chart --------------------------------------------------
  const reg = await call(doctor, 'POST', '/emergency/registrations', {
    patientId: patient.id,
    hospitalId: demo.id,
    arrivalMode: 'walk_in',
    presentingComplaint: 'audit probe chest pain',
  });
  await call(nurse, 'POST', `/emergency/registrations/${reg.id}/triage`, {
    esiLevel: 2,
    triageCategory: 'emergent',
    painScale: 6,
  });
  const p360 = await call(doctor, 'GET', `/patient360/${patient.id}`);
  check('patient 360 carries the ED triage', p360?.triage?.esiLevel === 2, `esi=${p360?.triage?.esiLevel} ${p360?.triage?.triageCategory ?? ''}`.trim());
  const ctx2 = await call(doctor, 'GET', `/encounters/patient-context/${patient.id}`);
  check('consultation context carries the ED triage', ctx2?.triage?.esiLevel === 2, `esi=${ctx2?.triage?.esiLevel}`);

  // --- #3 prescription -> dispense link ----------------------------------------
  await call(reception, 'POST', `/patients/${patient.id}/allergies`, { allergen: 'NKA', severity: 'none' });
  const rx = await call(doctor, 'POST', `/encounters/${encounter.id}/prescriptions`, {
    drugName: 'Paracetamol',
    dose: '500 mg',
    frequency: 'twice daily',
    frequencyCode: '1-0-1',
    route: 'oral',
    quantity: 6,
    patientMrn: patient.mrn,
  });
  const stock = await call(pharmacy, 'GET', '/pharmacy/stock');
  const paracetamol = (stock ?? []).find((s) => s.drugName === 'Paracetamol');
  check('starter formulary is seeded', Boolean(paracetamol), paracetamol ? `${paracetamol.drugName} qty=${paracetamol.quantityOnHand}` : 'no stock');

  if (paracetamol) {
    await call(pharmacy, 'POST', '/pharmacy/dispensations', {
      patientId: patient.id,
      stockId: paracetamol.id,
      prescriptionId: rx.id,
      drugName: 'Paracetamol',
      quantity: 6,
      unitPrice: 2.5,
    });
    const rxAfter = await call(doctor, 'GET', `/encounters/${encounter.id}`);
    const rxRow = (rxAfter?.prescriptions ?? []).find((p) => p.id === rx.id);
    check('dispense against a prescription marks it dispensed', rxRow?.status === 'dispensed', `status=${rxRow?.status}`);
  }

  // --- #5 complete encounter advances visit + token -----------------------------
  await call(doctor, 'PATCH', `/encounters/${encounter.id}/complete`);
  const visitsAfter = await call(reception, 'GET', `/reception/visits?patientId=${patient.id}`);
  const visitRow = (visitsAfter ?? []).find((v) => v.id === visit.visit.id);
  const tokenRow = await call(reception, 'GET', `/queue/entries/consult/${visit.queueEntry?.tokenNumber}`);
  check(
    'completing the encounter closes the visit and its token',
    visitRow?.status === 'completed' && tokenRow?.status === 'completed',
    `visit=${visitRow?.status} token=${tokenRow?.status}`,
  );

  // --- #1 discharge packet exposes the invoice to settle ------------------------
  await call(billing, 'POST', '/billing/charges', {
    patientId: patient.id,
    chargeName: 'Audit probe bed',
    chargeCode: `AUD-${stamp}`,
    category: 'room',
    quantity: 1,
    unitPriceInr: 1500,
    reason: 'audit fix probe',
  });
  const invoice = await call(billing, 'POST', '/billing/invoices', { patientId: patient.id, invoiceType: 'OP' });
  const admission = await call(reception, 'POST', '/admissions', {
    hospitalId: demo.id,
    patientId: patient.id,
    admissionType: 'elective',
    admissionDiagnosis: 'audit probe',
    source: 'opd',
  });
  const packet = await call(reception, 'GET', `/admissions/${admission.id}/discharge-packet`);
  const openInvoice = (packet?.openInvoices ?? []).find((i) => i.invoiceNumber === invoice.invoice.invoiceNumber);
  check(
    'discharge packet carries the invoice id to settle',
    Boolean(openInvoice?.invoiceId),
    openInvoice ? `${openInvoice.invoiceNumber} due=${openInvoice.due}` : `open=${(packet?.openInvoices ?? []).length}`,
  );

  // --- #7 BI falls back to live SQL --------------------------------------------
  const kpis = await call(ceo, 'GET', '/bi/kpis?period=2026-12');
  const dashboard = await call(ceo, 'GET', '/bi/dashboards/CEO?period=2026-12');
  check(
    'executive view answers without ClickHouse',
    (kpis?.kpis ?? []).length > 0 && (dashboard?.metrics ?? []).length > 0,
    kpis?.kpis?.map((k) => `${k.code}=${k.value}`).join(' '),
  );

  // --- permissions / endpoints --------------------------------------------------
  check('AI persona list is readable with chat', (await status(reception, '/ai/agents')) === 200, 'reception /ai/agents');
  check('DPDP list is readable with qms:read', (await status(coo, '/dpdp/requests')) === 200, 'COO /dpdp/requests');
  check('kitchen seat reads its diet manifest', (await status(kitchen, '/beds/dietary/manifest')) === 200, 'kitchen /beds/dietary/manifest');
  check('reception and hospital admin read the ED board', (await status(reception, '/ops/ed/dashboard')) === 200 && (await status(hospitalAdmin, '/ops/ed/dashboard')) === 200, '/ops/ed/dashboard');
  check('wallboard reads work for reception, surgeon and CSSD', (await status(reception, '/surgery/schedules')) === 200 && (await status(surgeon, '/ops/ed/dashboard')) === 200 && (await status(cssd, '/beds/board')) === 200, 'surgery/ops/beds');
  check('surgeon reads note templates', (await status(surgeon, '/encounters/note-templates')) === 200, '/encounters/note-templates');

  const ownHospitals = await call(sysadmin, 'GET', '/hospital-config/hospitals');
  check('tenant sysadmin sees only its own hospital', (ownHospitals ?? []).length === 1 && ownHospitals[0].code === 'DEMO', `${ownHospitals?.length} hospital(s)`);
  check('claims list is reachable on the right path', (await status(billing, '/claims')) === 200, '/claims');
  check('developer agents list is reachable on the right path', (await status(sysadmin, '/agent-sdk/agents')) === 200, '/agent-sdk/agents');

  const departments = await call(admin, 'GET', `/hospital-config/hospitals/${demo.id}/departments`);
  check('demo departments are seeded', (departments ?? []).length >= 4, `${departments?.length} departments`);

  const failed = results.filter((r) => !r.ok);
  console.log(`\n${results.length - failed.length}/${results.length} checks passed`);
  if (failed.length > 0) process.exitCode = 1;
}

main().catch((error) => {
  console.error(`verify aborted: ${error.message}`);
  process.exitCode = 1;
});
