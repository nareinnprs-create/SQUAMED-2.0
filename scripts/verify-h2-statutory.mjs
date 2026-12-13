#!/usr/bin/env node
// H2.5 verification: the five statutory registers accept and return entries, the Schedule H register
// derives from real dispensations, the indicators compute, and an invalid BMW category is refused.
//
//   node scripts/verify-h2-statutory.mjs
//   node scripts/verify-h2-statutory.mjs --api https://api.squamed-2.opraiz.com/api/v1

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
  console.log(`H2.5 statutory registers against ${API}`);
  const admin = await login('admin@squamed.local', 'Admin@12345');
  const qms = await login('qms@demo.squamed.local');
  const doctor = await login('doctor@demo.squamed.local');
  const pharmacy = await login('pharmacy@demo.squamed.local');

  const hospitals = await call(admin, 'GET', '/hospital-config/hospitals');
  const hospital = hospitals.find((h) => h.code === 'DEMO') ?? hospitals[0];
  const stamp = Date.now().toString().slice(-8);

  const created = await call(admin, 'POST', '/patients', {
    firstName: 'Register',
    lastName: `Demo${stamp}`,
    gender: 'female',
    dateOfBirth: '1994-03-17',
    phone: `9${String(Date.now()).slice(-9)}`,
    hospitalId: hospital.id,
  });
  const patient = created.patient ?? created;

  // 1. MLC
  const mlc = await call(qms, 'POST', '/statutory/mlc', {
    patientId: patient.id,
    policeStation: 'Shivajinagar',
    broughtBy: 'Police constable 4412',
    injuryType: 'road traffic accident',
  });
  const mlcList = await call(qms, 'GET', '/statutory/mlc');
  check('MLC filed and listed', Boolean(mlc.caseNumber) && mlcList.some((r) => r.id === mlc.id), mlc.caseNumber);

  // 2. Birth
  const birth = await call(qms, 'POST', '/statutory/births', {
    motherPatientId: patient.id,
    babySex: 'female',
    birthAt: new Date().toISOString(),
    weightGrams: 2900,
    deliveryType: 'normal',
    informant: 'father',
  });
  check('birth registered', Boolean(birth.registrationNumber), `${birth.registrationNumber} ${birth.weightGrams}g`);

  // 3. Death
  const death = await call(qms, 'POST', '/statutory/deaths', {
    patientId: patient.id,
    deathAt: new Date().toISOString(),
    immediateCause: 'Acute myocardial infarction',
    antecedentCause: 'Coronary artery disease',
    manner: 'natural',
    informant: 'son',
  });
  check('death registered', Boolean(death.registrationNumber), `${death.registrationNumber} (${death.immediateCause})`);

  // 4. BMW
  const bmw = await call(qms, 'POST', '/statutory/bmw', {
    category: 'YELLOW',
    weightKg: 4.5,
    manifestNumber: `MAN-${stamp}`,
    handedTo: 'Squamed Waste Services',
    collectedAt: new Date().toISOString(),
  });
  let refused = null;
  try {
    await call(qms, 'POST', '/statutory/bmw', { category: 'PURPLE', weightKg: 1 });
  } catch (error) {
    refused = error.message;
  }
  check(
    'BMW logged and an invalid colour refused',
    Boolean(bmw.id) && Boolean(refused?.includes('BMW_CATEGORY_INVALID')),
    `${bmw.category} ${bmw.weightKg}kg; invalid -> ${refused ?? 'accepted'}`,
  );

  // 5. IDSP
  const idsp = await call(qms, 'POST', '/statutory/idsp', {
    patientId: patient.id,
    diseaseCode: 'DENGUE',
    notifiedAt: new Date().toISOString(),
    notes: 'NS1 positive',
  });
  check('IDSP notification filed', idsp.diseaseCode === 'DENGUE', `${idsp.diseaseCode} ${idsp.status}`);

  // 6. Schedule H register from a real dispensation
  const drug = `Diazepam ${stamp}`;
  await call(pharmacy, 'POST', '/pharmacy/stock', {
    hospitalId: hospital.id,
    drugName: drug,
    batchNumber: `SH-${stamp}`,
    quantityOnHand: 50,
    reorderLevel: 5,
    unitPrice: 12,
    schedule: 'H',
  });
  const dispensed = await call(pharmacy, 'POST', '/pharmacy/dispensations', {
    patientId: patient.id,
    drugName: drug,
    quantity: 2,
    unitPrice: 12,
  });
  const register = await call(qms, 'GET', '/statutory/schedule-h');
  const row = register.find((r) => r.drugName === drug);
  check(
    'Schedule H register shows the dispensation',
    Boolean(row) && row.schedule === 'H',
    row ? `${row.drugName} ${row.schedule} x${row.quantity}` : `${dispensed?.id?.slice(0, 8)} not in the register`,
  );

  // 7. Indicators
  const indicators = await call(qms, 'GET', '/statutory/indicators');
  check(
    'quality indicators compute',
    Array.isArray(indicators) && indicators.length >= 3 && indicators.every((i) => typeof i.value === 'number'),
    indicators.map((i) => `${i.code}=${i.value}${i.unit === '%' ? '%' : ''}`).join(' '),
  );

  const failed = results.filter((r) => !r.ok);
  console.log(`\n${results.length - failed.length}/${results.length} checks passed`);
  if (failed.length > 0) process.exitCode = 1;
}

main().catch((error) => {
  console.error(`verify aborted: ${error.message}`);
  process.exitCode = 1;
});
