#!/usr/bin/env node
// H1.15 proof demo: one patient crosses every India flow on the hosted stack, from registration to a
// signed discharge, and the journey timeline is the evidence. Prints a step table with timings and
// fails if any step fails or the end-to-end run exceeds 20 minutes.
//
//   node scripts/proof-demo.mjs
//   node scripts/proof-demo.mjs --api https://api.squamed-2.opraiz.com/api/v1

const args = Object.fromEntries(
  process.argv.slice(2).reduce((acc, arg, i, all) => {
    if (arg.startsWith('--')) acc.push([arg.slice(2), all[i + 1]?.startsWith('--') ? 'true' : all[i + 1] ?? 'true']);
    return acc;
  }, []),
);

const API = (args.api ?? 'https://api.squamed-2.opraiz.com/api/v1').replace(/\/$/, '');
const BUDGET_MS = Number(args.budgetMinutes ?? 20) * 60_000;
const started = Date.now();
const steps = [];

async function call(token, method, path, body) {
  const response = await fetch(`${API}${path}`, {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body === undefined ? undefined : JSON.stringify(body),
    signal: AbortSignal.timeout(120_000),
  });
  const json = await response.json().catch(() => null);
  if (!response.ok) {
    const message = json?.error?.message ?? `HTTP ${response.status}`;
    throw new Error(`${method} ${path} -> ${message}`);
  }
  return json?.data;
}

async function login(username, password = 'Demo@12345') {
  return (await call(null, 'POST', '/auth/login', { username, password })).accessToken;
}

async function step(name, run) {
  const at = Date.now();
  try {
    // run() returns { detail, value }: the log line is human copy, value is what later steps need.
    const { detail, value } = await run();
    steps.push({ name, ok: true, ms: Date.now() - at, detail });
    console.log(`  ok   ${name} (${Date.now() - at} ms)${detail ? ` - ${detail}` : ''}`);
    return value ?? true;
  } catch (error) {
    steps.push({ name, ok: false, ms: Date.now() - at, detail: error.message });
    console.log(`  FAIL ${name} (${Date.now() - at} ms) - ${error.message}`);
    return null;
  }
}

async function main() {
  console.log(`proof demo against ${API}`);

  const admin = await login('admin@squamed.local', 'Admin@12345');
  const reception = await login('reception@demo.squamed.local');
  const doctor = await login('doctor@demo.squamed.local');
  const lab = await login('lab@demo.squamed.local');
  const pathologist = await login('pathologist@demo.squamed.local');
  const cashier = await login('billing@demo.squamed.local');
  const pharmacy = await login('pharmacy@demo.squamed.local');

  const hospitals = await call(admin, 'GET', '/hospital-config/hospitals');
  const hospital = hospitals.find((h) => h.code === 'DEMO') ?? hospitals[0];
  if (!hospital) throw new Error('no hospital to run the demo against');

  const stamp = new Date().toISOString().slice(11, 19);
  const patient = await step('01 registration', async () => {
    const created = await call(admin, 'POST', '/patients', {
      firstName: 'Proof',
      lastName: `Demo${stamp.replaceAll(':', '')}`,
      gender: 'male',
      dateOfBirth: '1985-04-12',
      phone: `9${String(Date.now()).slice(-9)}`,
      hospitalId: hospital.id,
    });
    const row = created.patient ?? created;
    return { detail: `${row.mrn} (${row.id.slice(0, 8)})`, value: row };
  });
  if (!patient) throw new Error('registration failed; nothing to prove');

  const visit = await step('02 OPD visit + token', async () => {
    const result = await call(reception, 'POST', '/reception/visits', {
      patientId: patient.id,
      visitType: 'opd',
      priority: 'routine',
      reason: 'proof demo: fever and cough',
      addToQueue: true,
      queueType: 'consult',
    });
    return { detail: `${result.visit.visitNumber} token ${result.queueEntry?.tokenNumber ?? '-'}`, value: result.visit };
  });

  const encounter = await step('03 consultation', async () => {
    const created = await call(doctor, 'POST', '/encounters', {
      patientId: patient.id,
      chiefComplaint: 'fever and cough',
      reason: 'walk-in',
    });
    return { detail: `encounter ${created.id.slice(0, 8)}`, value: created };
  });

  await step('03b allergy check', async () => {
    // The prescribing rail refuses a patient with no documented allergy status.
    await call(reception, 'POST', `/patients/${patient.id}/allergies`, { allergen: 'NKA', severity: 'none' });
    return { detail: 'NKA documented' };
  });

  const prescription = await step('04 prescription (1-0-1)', async () => {
    const rx = await call(doctor, 'POST', `/encounters/${encounter.id}/prescriptions`, {
      patientMrn: patient.mrn,
      drugName: 'Paracetamol',
      dose: '500 mg',
      frequency: 'twice daily',
      frequencyCode: '1-0-1',
      route: 'oral',
      duration: '3 days',
      quantity: 6,
    });
    return { detail: `${rx.drugName} ${rx.frequencyCode} reg ${rx.prescriberRegistration ?? '-'}`, value: rx };
  });

  const labOrder = await step('05 lab order', async () => {
    const created = await call(doctor, 'POST', '/lab/orders', {
      patientId: patient.id,
      encounterId: encounter.id,
      tests: [{ testCode: 'DEMO-CBC', testName: 'Complete blood count' }],
      priority: 'urgent',
    });
    const order = created.order ?? created;
    return { detail: order.orderNumber, value: order };
  });

  await step('06 lab result released', async () => {
    const detail = await call(lab, 'GET', `/lab/orders/${labOrder.id}`);
    const testId = detail.tests[0].id;
    await call(lab, 'POST', `/lab/orders/${labOrder.id}/collect`, {});
    await call(lab, 'POST', `/lab/orders/${labOrder.id}/receive`, {});
    await call(lab, 'POST', `/lab/orders/${labOrder.id}/start`, {});
    await call(lab, 'POST', `/lab/orders/${labOrder.id}/results`, {
      results: [{ testRequestId: testId, resultValue: '11.2', unit: 'g/dL', referenceRange: '13-17', isAbnormal: true }],
    });
    await call(pathologist, 'POST', `/lab/orders/${labOrder.id}/verify`, {});
    await call(pathologist, 'POST', `/lab/orders/${labOrder.id}/release`, {});
    return { detail: 'collected -> verified -> released' };
  });

  await step('07 pharmacy dispense', async () => {
    const stock = await call(pharmacy, 'GET', '/pharmacy/stock');
    let line = stock.find((row) => row.drugName === 'Paracetamol');
    if (!line) {
      line = await call(pharmacy, 'POST', '/pharmacy/stock', {
        hospitalId: hospital.id,
        drugName: 'Paracetamol',
        batchNumber: `PD-${stamp}`,
        quantityOnHand: 100,
        reorderLevel: 10,
        unitPrice: 2.5,
      });
    }
    const dispensed = await call(pharmacy, 'POST', '/pharmacy/dispensations', {
      prescriptionId: prescription.id,
      patientId: patient.id,
      encounterId: encounter.id,
      drugName: 'Paracetamol',
      quantity: 6,
      unitPrice: 2.5,
    });
    return { detail: `${dispensed.dispensationNumber ?? dispensed.id?.slice(0, 8)} x6` };
  });

  const admission = await step('08 admission', async () => {
    const created = await call(reception, 'POST', '/admissions', {
      hospitalId: hospital.id,
      patientId: patient.id,
      admissionType: 'elective',
      admissionDiagnosis: 'Community-acquired pneumonia',
      source: 'opd',
    });
    return { detail: `bed ${created.bedId?.slice(0, 8)}`, value: created };
  });

  const interimBill = await step('09 interim bill with room rent', async () => {
    const bill = await call(reception, 'POST', `/admissions/${admission.id}/interim-bill`);
    const roomLine = bill.lines.find((line) => line.description.startsWith('Room rent'));
    if (!roomLine) throw new Error('no room rent line on the interim bill');
    return {
      detail: `${bill.invoice.invoiceNumber} ${bill.invoice.currency} ${bill.invoice.totalQar} (${roomLine.description})`,
      value: bill.invoice,
    };
  });

  const packet = await step('10 discharge packet', async () => {
    const data = await call(reception, 'GET', `/admissions/${admission.id}/discharge-packet`);
    return { detail: `${data.openItems.length} open, bill draft ${data.billTotal}`, value: data };
  });

  await step('11 discharge', async () => {
    // The gate is real: summary written from the packet draft and signed, med-rec reviewed,
    // bill settled, pharmacy return cleared - then the admission can close.
    await call(reception, 'PUT', `/admissions/${admission.id}/discharge-summary`, {
      summaryText: packet.summaryDraft,
      followUpPlan: 'Review in OPD after 7 days',
    });
    await call(reception, 'POST', `/admissions/${admission.id}/checklist/med_rec`, {});
    await call(reception, 'POST', `/admissions/${admission.id}/discharge-summary/sign`, { icdCodes: ['J18.9'] });
    if (interimBill) {
      await call(cashier, 'POST', `/billing/invoices/${interimBill.id}/payments`, {
        method: 'upi',
        amountQar: interimBill.amountDueQar ?? interimBill.totalQar,
        reference: `PROOF-${stamp}`,
      });
    }
    await call(reception, 'POST', `/admissions/${admission.id}/checklist/pharmacy_return`, {});
    await call(reception, 'POST', `/admissions/${admission.id}/checklist/final_bill`, {});
    await call(reception, 'POST', `/admissions/${admission.id}/discharge`, {
      dischargeType: 'routine',
      dischargeNotes: 'Proof demo: discharged after observation.',
    });
    const after = await call(reception, 'GET', `/admissions/${admission.id}/discharge-packet`);
    return { detail: after.readyToDischarge ? 'checklist clear, admission closed' : `still open: ${after.openItems.join(', ')}` };
  });

  const timeline = await step('12 journey timeline', async () => {
    const entries = await call(reception, 'GET', `/patients/${patient.id}/timeline`);
    return { detail: `${entries.length} events across ${[...new Set(entries.map((e) => e.flow))].join('/')}`, value: entries };
  });

  if (timeline) {
    const entries = await call(reception, 'GET', `/patients/${patient.id}/timeline`);
    console.log('\njourney timeline (newest first)');
    for (const entry of entries.slice(0, 20)) {
      const at = new Date(entry.at).toISOString().slice(11, 19);
      console.log(`  ${at}  ${entry.flow.padEnd(8)} ${entry.title}${entry.detail ? ` — ${entry.detail}` : ''}`);
    }
  }

  const elapsed = Date.now() - started;
  const failed = steps.filter((s) => !s.ok);
  console.log(
    `\n${steps.length - failed.length}/${steps.length} steps passed in ${(elapsed / 60_000).toFixed(1)} min ` +
      `(budget ${BUDGET_MS / 60_000} min)`,
  );
  if (failed.length > 0) {
    console.log(`failed: ${failed.map((s) => s.name).join(', ')}`);
    process.exitCode = 1;
  } else if (elapsed > BUDGET_MS) {
    console.log('FAILED: the run exceeded the discharge budget');
    process.exitCode = 1;
  } else {
    console.log(`PASS: registration to discharge in ${(elapsed / 60_000).toFixed(1)} min`);
  }
}

main().catch((error) => {
  console.error(`proof demo aborted: ${error.message}`);
  process.exitCode = 1;
});
