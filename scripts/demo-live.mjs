#!/usr/bin/env node
// Drives the demo hospital through the real API as the real roles, so every board, audit row and
// realtime frame is genuine. No product code is bypassed: this is a scripted shift, not a fixture.
//
//   node scripts/demo-live.mjs --api https://api.squamed-2.opraiz.com/api/v1
//   node scripts/demo-live.mjs --scenario casualty --speed 4 --minutes 10
//
// Scenarios: opd (steady outpatient flow), casualty (ED pressure), night (slow, admissions),
// mixed (default - a bit of everything).

const args = Object.fromEntries(
  process.argv.slice(2).reduce((acc, arg, i, all) => {
    if (arg.startsWith('--')) acc.push([arg.slice(2), all[i + 1]?.startsWith('--') ? 'true' : all[i + 1] ?? 'true']);
    return acc;
  }, []),
);

const API = (args.api ?? 'http://localhost:8080/api/v1').replace(/\/$/, '');
const SCENARIO = args.scenario ?? 'mixed';
const SPEED = Number(args.speed ?? 1);
const MINUTES = Number(args.minutes ?? 0);
const DRY = args['dry-run'] === 'true';

const PASSWORD = 'Demo@12345';
const log = (...parts) => console.log(new Date().toISOString().slice(11, 19), ...parts);
const wait = (ms) => new Promise((resolve) => setTimeout(resolve, Math.max(250, ms / SPEED)));

const SCENARIOS = {
  opd: { arriveMs: 25_000, edChance: 0.15, admitChance: 0.15, concurrent: 3 },
  casualty: { arriveMs: 12_000, edChance: 0.85, admitChance: 0.5, concurrent: 5 },
  night: { arriveMs: 45_000, edChance: 0.6, admitChance: 0.6, concurrent: 2 },
  mixed: { arriveMs: 20_000, edChance: 0.4, admitChance: 0.35, concurrent: 4 },
};

const FIRST = ['Aarav', 'Vihaan', 'Ananya', 'Diya', 'Ishaan', 'Kabir', 'Meera', 'Rohan', 'Sara', 'Aditya', 'Nisha', 'Arjun'];
const LAST = ['Sharma', 'Patel', 'Reddy', 'Iyer', 'Khan', 'Nair', 'Gupta', 'Menon', 'Singh', 'Rao'];
const COMPLAINTS = ['fever and cough', 'chest pain', 'abdominal pain', 'breathlessness', 'head injury', 'dizziness'];
const DRUGS = ['Paracetamol', 'Amoxicillin', 'Ondansetron', 'Ceftriaxone'];

const pick = (list) => list[Math.floor(Math.random() * list.length)];

async function api(method, path, token, body) {
  const response = await fetch(`${API}${path}`, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  let json = null;
  try {
    json = await response.json();
  } catch {
    /* empty body */
  }
  if (!response.ok) {
    const error = json?.error?.code ?? response.status;
    throw new Error(`${method} ${path} -> ${error}`);
  }
  return json?.data ?? json;
}

async function login(username) {
  const body = await api('POST', '/auth/login', null, { username, password: PASSWORD });
  if (body?.status !== 'SUCCESS') throw new Error(`login failed for ${username}`);
  return body.accessToken;
}

// A short, human-looking visit that touches every department on the way.
async function runVisit(roles, seed) {
  const tag = seed.toString(36).slice(-4).toUpperCase();
  const patient = await api('POST', '/patients', roles.reception, {
    firstName: pick(FIRST),
    lastName: `${pick(LAST)} ${tag}`,
    gender: Math.random() < 0.5 ? 'female' : 'male',
    dateOfBirth: `${1950 + Math.floor(Math.random() * 50)}-0${1 + Math.floor(Math.random() * 9)}-1${Math.floor(Math.random() * 9)}`,
  });
  const patientId = patient.patient.id;
  const mrn = patient.patient.mrn;
  log('reception', 'registered', mrn);

  // NKA attestation keeps the prescribing gate honest.
  await api('POST', `/patients/${patientId}/allergies`, roles.reception, { allergen: 'NKA', severity: 'none' });

  const isEd = Math.random() < SCENARIO.edChance;
  if (isEd) {
    const arrival = await api('POST', '/emergency/registrations', roles.nurse, {
      patientId,
      arrivalMode: pick(['walk_in', 'ambulance']),
      presentingComplaint: pick(COMPLAINTS),
    });
    log('nurse', 'arrival', arrival.id?.slice(0, 8));
    await wait(4_000);
    await api('POST', `/emergency/registrations/${arrival.id}/triage`, roles.nurse, {
      esiLevel: 1 + Math.floor(Math.random() * 5),
      triageCategory: 'urgent',
      painScale: 2 + Math.floor(Math.random() * 7),
      vitalTriggers: Math.random() < 0.3,
      acuityNotes: 'demo shift',
    });
    log('nurse', 'triaged', arrival.id?.slice(0, 8));
  }

  const encounter = await api('POST', '/encounters', roles.doctor, {
    patientId,
    chiefComplaint: pick(COMPLAINTS),
  });
  log('doctor', 'consultation', encounter.id?.slice(0, 8));

  await api('POST', `/encounters/${encounter.id}/notes`, roles.doctor, {
    subjective: 'demo shift note',
    objective: 'vitals stable',
    assessment: 'under observation',
    plan: 'investigate and treat',
    patientMrn: mrn,
  });

  await api('POST', `/encounters/${encounter.id}/prescriptions`, roles.doctor, {
    drugName: pick(DRUGS),
    patientMrn: mrn,
    dose: '500 mg',
    frequency: 'three times a day',
    route: 'oral',
  });

  const labOrder = await api('POST', '/lab/orders', roles.doctor, {
    patientId,
    encounterId: encounter.id,
    tests: [{ testCode: 'DEMO-CBC', testName: 'Complete blood count' }],
    priority: Math.random() < 0.2 ? 'urgent' : 'routine',
  });
  const labOrderId = labOrder.order.id;
  log('doctor', 'lab ordered', labOrderId.slice(0, 8));

  await wait(3_000);
  for (const step of ['collect', 'receive', 'start']) {
    await api('POST', `/lab/orders/${labOrderId}/${step}`, roles.lab, {});
    await wait(1_500);
  }
  const detail = await api('GET', `/lab/orders/${labOrderId}`, roles.lab);
  const testRequestId = detail.tests[0].id;
  await api('POST', `/lab/orders/${labOrderId}/results`, roles.lab, {
    results: [{ testRequestId, resultValue: (4 + Math.random() * 8).toFixed(1), unit: '10^9/L' }],
  });
  await wait(1_500);
  await api('POST', `/lab/orders/${labOrderId}/verify`, roles.pathologist, {});
  await api('POST', `/lab/orders/${labOrderId}/release`, roles.pathologist, {});
  log('lab', 'released', labOrderId.slice(0, 8));

  const encounterDetail = await api('GET', `/encounters/${encounter.id}`, roles.doctor);
  const prescriptionId = encounterDetail.prescriptions?.[0]?.id;
  if (prescriptionId) {
    await api('POST', '/pharmacy/dispensations', roles.pharmacist, {
      prescriptionId,
      patientId,
      drugName: encounterDetail.prescriptions[0].drugName ?? 'Paracetamol',
      quantity: 1,
    });
    log('pharmacy', 'dispensed', prescriptionId.slice(0, 8));
  }

  await api('POST', '/billing/charges', roles.billing, {
    patientId,
    chargeCode: `SHIFT-${tag}-${Date.now() % 100000}`,
    chargeName: 'Consultation',
    category: 'consultation',
    quantity: 1,
    unitPriceQar: 150,
    reason: 'OPD consultation',
  });
  const invoice = await api('POST', '/billing/invoices', roles.billing, { patientId, payerClass: 'general' });
  const invoiceDetail = await api('GET', `/billing/invoices/${invoice.invoice.id}`, roles.billing);
  const due = Number(invoiceDetail.invoice.amountDueQar ?? 0);
  if (due > 0) {
    await api('POST', `/billing/invoices/${invoice.invoice.id}/payments`, roles.billing, { method: 'cash', amountQar: due });
  }
  log('billing', 'settled', invoice.invoice.id.slice(0, 8));

  if (Math.random() >= SCENARIO.admitChance) return;

  const request = await api('POST', '/admissions/requests', roles.doctor, {
    patientId,
    reason: 'IV antibiotics and observation',
  });
  await wait(3_000);
  const admission = await api('POST', `/admissions/requests/${request.id}/complete`, roles.reception, {
    admissionType: 'elective',
  });
  log('reception', 'admitted', admission.id.slice(0, 8));

  await wait(4_000);
  const mar = await api('POST', '/nursing/mar', roles.nurse, {
    patientId,
    medicationName: 'Amoxicillin',
    dose: '500 mg',
    route: 'oral',
    scheduledAt: new Date(Date.now() + 3_600_000).toISOString(),
  });
  await api('POST', `/nursing/mar/${mar.id}/administer`, roles.nurse, { patientBarcode: mrn, drugBarcode: 'ANY' });
  log('nurse', 'dose charted', mrn);

  await wait(5_000);
  await api('PUT', `/admissions/${admission.id}/discharge-summary`, roles.reception, {
    summaryText: 'Recovered during the demo shift',
    followUpPlan: 'Review in one week',
    medicationsAtDischarge: 'Paracetamol 500 mg as needed',
    instructions: 'Return if symptoms persist',
  });
  await api('POST', `/admissions/${admission.id}/checklist/med_rec`, roles.reception, {});
  await api('POST', `/admissions/${admission.id}/discharge-summary/sign`, roles.reception, { icdCodes: ['R50.9'] });
  await api('POST', `/admissions/${admission.id}/checklist/pharmacy_return`, roles.reception, {});
  await api('POST', `/admissions/${admission.id}/checklist/final_bill`, roles.reception, {});
  await api('POST', `/admissions/${admission.id}/discharge`, roles.reception, {
    dischargeType: 'routine',
    dischargeNotes: 'Stable on discharge',
  });
  log('reception', 'discharged', admission.id.slice(0, 8));
}

async function main() {
  const plan = SCENARIOS[SCENARIO] ?? SCENARIOS.mixed;
  log(`demo shift: scenario=${SCENARIO} speed=${SPEED} api=${API}`);
  log(`cadence: one arrival every ${plan.arriveMs / SPEED} ms, up to ${plan.concurrent} in flight`);

  if (DRY) {
    log('dry run: nothing was sent');
    return;
  }

  const roles = {
    reception: await login('reception@demo.squamed.local'),
    nurse: await login('nurse@demo.squamed.local'),
    doctor: await login('doctor@demo.squamed.local'),
    lab: await login('lab@demo.squamed.local'),
    pathologist: await login('pathologist@demo.squamed.local'),
    pharmacist: await login('pharmacy@demo.squamed.local'),
    billing: await login('billing@demo.squamed.local'),
  };
  log('signed in as 7 seats');

  const deadline = MINUTES > 0 ? Date.now() + MINUTES * 60_000 : Number.POSITIVE_INFINITY;
  let seed = Date.now() % 1_000_000;
  let inFlight = 0;
  let completed = 0;
  let failed = 0;

  while (Date.now() < deadline) {
    if (inFlight >= plan.concurrent) {
      await wait(1_000);
      continue;
    }
    inFlight += 1;
    const visitSeed = seed++;
    void runVisit(roles, visitSeed)
      .then(() => {
        completed += 1;
      })
      .catch((error) => {
        failed += 1;
        log('skip', visitSeed.toString(36).slice(-4).toUpperCase(), String(error.message).slice(0, 120));
      })
      .finally(() => {
        inFlight -= 1;
      });
    await wait(plan.arriveMs);
  }

  log(`done: ${completed} visits completed, ${failed} skipped`);
}

main().catch((error) => {
  console.error('demo shift failed:', error);
  process.exit(1);
});
