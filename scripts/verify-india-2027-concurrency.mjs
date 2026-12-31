#!/usr/bin/env node
// India 2027 concurrency guards against a live API: parallel overpayment on one invoice and
// parallel OPD sales racing the last unit of one stock batch. Creates throwaway QA records.
//
//   node scripts/verify-india-2027-concurrency.mjs
//   SQUAMED_API=http://localhost:8080/api/v1 node scripts/verify-india-2027-concurrency.mjs

const API = (process.env.SQUAMED_API ?? process.env.SQUAMED_API_BASE ?? 'https://api.squamed-2.opraiz.com/api/v1').replace(/\/$/, '');
const PASSWORD = 'Demo@12345';
const checks = [];

const round2 = (value) => Math.round(Number(value) * 100) / 100;
const same = (a, b) => Math.abs(Number(a) - Number(b)) < 0.005;
const addDaysIso = (days) => new Date(Date.now() + days * 86_400_000).toISOString().slice(0, 10);

function check(name, ok, detail = '') {
  checks.push({ name, ok: Boolean(ok), detail });
  console.log(`${ok ? 'PASS' : 'FAIL'} ${name}${detail ? ` :: ${detail}` : ''}`);
}

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

async function request(method, path, token, body) {
  let lastError;
  for (let attempt = 1; attempt <= 3; attempt++) {
    try {
      const response = await fetch(`${API}${path}`, {
        method,
        headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
        body: body === undefined ? undefined : JSON.stringify(body),
        signal: AbortSignal.timeout(90_000),
      });
      const json = await response.json().catch(() => null);
      if (response.status >= 500 && attempt < 3) {
        await sleep(400 * attempt);
        continue;
      }
      return { status: response.status, body: json, data: json?.data };
    } catch (error) {
      lastError = error;
      if (attempt < 3) await sleep(400 * attempt);
    }
  }
  throw new Error(`${method} ${path} network failure: ${lastError?.message ?? lastError}`);
}

async function must(method, path, token, body, label = `${method} ${path}`) {
  const res = await request(method, path, token, body);
  if (res.status < 200 || res.status >= 300) {
    throw new Error(`${label} -> HTTP ${res.status} ${res.body?.error?.code ?? res.body?.error?.message ?? ''}`);
  }
  return res.data;
}

async function login(username) {
  const data = await must('POST', '/auth/login', null, { username, password: PASSWORD }, `login ${username}`);
  if (!data?.accessToken) throw new Error(`login ${username} returned no token`);
  return data.accessToken;
}

const errorCode = (res) => res.body?.error?.code ?? res.body?.error?.message ?? '';

async function main() {
  console.log(`concurrency checks against ${API}`);
  const admin = await login('hospital.admin@demo.squamed.local');
  const pharmacist = await login('pharmacy@demo.squamed.local');
  check('role logins (admin, pharmacist)', Boolean(admin && pharmacist));

  const stamp = `${Date.now().toString(36)}${Math.floor(Math.random() * 1296).toString(36)}`.toUpperCase();
  const phone = `9${String(Date.now()).slice(-9)}`;

  // ---- 1. Concurrent full payments on one invoice: only one may succeed --------
  const created = await must('POST', '/patients', admin, {
    firstName: 'QA',
    lastName: `Conc${stamp}`,
    gender: 'female',
    dateOfBirth: '1988-04-04',
    phone,
  });
  const patientId = (created.patient ?? created).id;

  const charge = await must('POST', '/billing/charges', admin, {
    patientId,
    chargeCode: `QA-CONC-${stamp}`,
    chargeName: 'QA concurrency consultation',
    category: 'consultation',
    quantity: 1,
    unitPriceInr: 500,
    reason: 'QA concurrency overpayment check',
  });
  const invoiceDetail = await must('POST', '/billing/invoices', admin, {
    patientId,
    chargeIds: [charge.id],
    invoiceType: 'OP',
    payerClass: 'general',
  });
  const invoice = invoiceDetail.invoice;
  const total = round2(invoice.totalInr);
  check('invoice created with full amount due', Boolean(invoice.id) && same(total, 500) && same(invoice.amountDueInr, total), `invoice=${invoice.id} total=${total} due=${invoice.amountDueInr}`);

  const payBody = (tag) => ({ method: 'cash', amountInr: total, reference: `QA-CONC-${tag}-${stamp}` });
  const [payA, payB] = await Promise.all([
    request('POST', `/billing/invoices/${invoice.id}/payments`, admin, payBody('A')),
    request('POST', `/billing/invoices/${invoice.id}/payments`, admin, payBody('B')),
  ]);
  const successes = [payA, payB].filter((r) => r.status >= 200 && r.status < 300);
  const rejections = [payA, payB].filter((r) => r.status >= 400 && r.status < 500);
  check(
    'parallel full payments: exactly one succeeds, one rejected 4xx',
    successes.length === 1 && rejections.length === 1 && /PAYMENT_EXCEEDS_DUE|PAYMENT_AMOUNT|INVOICE/.test(errorCode(rejections[0])),
    `A=${payA.status}:${errorCode(payA) || 'ok'} B=${payB.status}:${errorCode(payB) || 'ok'}`,
  );

  const settled = await must('GET', `/billing/invoices/${invoice.id}`, admin);
  check(
    'invoice after race: amountPaid <= total, due >= 0, status paid, one payment',
    same(settled.invoice.amountPaidInr, total) &&
      Number(settled.invoice.amountPaidInr) <= Number(settled.invoice.totalInr) &&
      Number(settled.invoice.amountDueInr) >= 0 &&
      same(settled.invoice.amountDueInr, 0) &&
      settled.invoice.status === 'paid' &&
      (settled.payments ?? []).length === 1,
    `paid=${settled.invoice.amountPaidInr} total=${settled.invoice.totalInr} due=${settled.invoice.amountDueInr} status=${settled.invoice.status} payments=${settled.payments?.length}`,
  );

  // ---- 2. Concurrent OPD sales racing the last unit of one batch ----------------
  const stockPatient = await must('POST', '/patients', admin, {
    firstName: 'QA',
    lastName: `Stock${stamp}`,
    gender: 'male',
    dateOfBirth: '1991-06-06',
    phone: `9${String(Date.now() + 7).slice(-9)}`,
  });
  const stockPatientId = (stockPatient.patient ?? stockPatient).id;
  const batch = await must('POST', '/pharmacy/stock', pharmacist, {
    drugName: `QA Conc Drug ${stamp}`,
    batchNumber: `QA-CONC-${stamp}`,
    expiryDate: addDaysIso(365),
    quantityOnHand: 1,
    reorderLevel: 0,
    unitPrice: 10,
    schedule: 'OTC',
    gstRate: 5,
  });
  check('single-unit OTC stock batch created', Boolean(batch?.id) && Number(batch.quantityOnHand) === 1, `stock=${batch?.id} qty=${batch?.quantityOnHand}`);

  const rxA = `QA-CONC-RX-A-${stamp}`;
  const rxB = `QA-CONC-RX-B-${stamp}`;
  const saleBody = (rx) => ({
    counterName: `QA-CONC-${stamp}`,
    patientId: stockPatientId,
    patientName: `QA Stock ${stamp}`,
    saleType: 'OTC',
    paymentMethod: 'CASH',
    prescriptionNumber: rx,
    lines: [{ stockId: batch.id, quantity: 1 }],
  });
  const [saleA, saleB] = await Promise.all([
    request('POST', '/pharmacy/opd-sales', pharmacist, saleBody(rxA)),
    request('POST', '/pharmacy/opd-sales', pharmacist, saleBody(rxB)),
  ]);
  const saleSuccesses = [saleA, saleB].filter((r) => r.status >= 200 && r.status < 300);
  const saleRejections = [saleA, saleB].filter((r) => r.status >= 400 && r.status < 500);
  check(
    'parallel OPD sales for last unit: one succeeds, one rejected 4xx',
    saleSuccesses.length === 1 && saleRejections.length === 1 && /INSUFFICIENT_STOCK/.test(errorCode(saleRejections[0])),
    `A=${saleA.status}:${errorCode(saleA) || 'ok'} B=${saleB.status}:${errorCode(saleB) || 'ok'}`,
  );

  const stockRows = await must('GET', '/pharmacy/stock?active=true', pharmacist);
  const stockAfter = (stockRows ?? []).find((row) => row.id === batch.id);
  const sales = await must('GET', '/pharmacy/opd-sales', pharmacist);
  const matchingSales = (sales ?? []).filter((row) => row.prescriptionNumber === rxA || row.prescriptionNumber === rxB);
  check(
    'stock after race: quantity 0 and exactly one sale persisted',
    Boolean(stockAfter) && Number(stockAfter.quantityOnHand) === 0 && matchingSales.length === 1,
    `qty=${stockAfter?.quantityOnHand} sales=${matchingSales.length}`,
  );
}

try {
  await main();
} catch (error) {
  check('concurrency script completed without exception', false, String(error?.message ?? error));
}

const failed = checks.filter((c) => !c.ok);
console.log(`\n${checks.length - failed.length} passed, ${failed.length} failed`);
if (failed.length) process.exitCode = 1;
