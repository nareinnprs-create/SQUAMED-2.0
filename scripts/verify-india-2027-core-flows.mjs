#!/usr/bin/env node
// India 2027 core business flows against a live API with real role tokens and real assertions.
// Creates throwaway QA records (patient, visit, encounter, lab order, invoice, stock, drafts).
//
//   node scripts/verify-india-2027-core-flows.mjs
//   SQUAMED_API=http://localhost:8080/api/v1 node scripts/verify-india-2027-core-flows.mjs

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
  return { token: data.accessToken, user: data.user };
}

const errorCode = (res) => res.body?.error?.code ?? res.body?.error?.message ?? '';

async function main() {
  console.log(`core flows against ${API}`);
  const admin = await login('hospital.admin@demo.squamed.local');
  const doctor = await login('doctor@demo.squamed.local');
  const lab = await login('lab@demo.squamed.local');
  const pharmacist = await login('pharmacy@demo.squamed.local');
  check('role logins (admin, doctor, lab, pharmacist)', Boolean(admin.token && doctor.token && lab.token && pharmacist.token));

  const stamp = `${Date.now().toString(36)}${Math.floor(Math.random() * 1296).toString(36)}`.toUpperCase();
  const phone = `9${String(Date.now()).slice(-9)}`;

  // ---- A. QA patient -> visit -> doctor encounter --------------------------------
  const created = await must('POST', '/patients', doctor.token, {
    firstName: 'QA',
    lastName: `Core${stamp}`,
    gender: 'male',
    dateOfBirth: '1990-01-01',
    phone,
  });
  const patient = created.patient ?? created;
  const patientId = patient.id;
  check('QA patient created with unique name/phone', Boolean(patientId) && patient.phone === phone, `id=${patientId} phone=${patient.phone}`);

  const visitResult = await must('POST', '/reception/visits', admin.token, {
    patientId,
    visitType: 'outpatient',
    priority: 'routine',
    reason: `QA core flow ${stamp}`,
    addToQueue: true,
    queueType: 'consult',
  });
  const visitId = visitResult?.visit?.id;
  check('reception visit created for QA patient', Boolean(visitId), `visit=${visitId} number=${visitResult?.visit?.visitNumber}`);

  const encounter = await must('POST', '/encounters', doctor.token, {
    patientId,
    visitId,
    chiefComplaint: 'QA core flow fever',
    reason: 'QA core flow check',
  });
  const encounterId = encounter.id;
  check(
    'doctor starts encounter linked to visit',
    Boolean(encounterId) && encounter.patientId === patientId && (!visitId || encounter.visitId === visitId),
    `encounter=${encounterId} visit=${encounter.visitId}`,
  );

  // ---- B. Lab order lifecycle + billing charge on release -----------------------
  const labCreated = await must('POST', '/lab/orders', doctor.token, {
    patientId,
    encounterId,
    tests: [{ testCode: 'DEMO-CBC', testName: 'Complete blood count' }],
    priority: 'routine',
  });
  const orderId = labCreated?.order?.id ?? labCreated?.id;
  check('doctor places lab order (DEMO-CBC)', Boolean(orderId), `order=${orderId} number=${labCreated?.order?.orderNumber}`);

  const collected = await must('POST', `/lab/orders/${orderId}/collect`, lab.token, {});
  check('lab collects specimen', collected?.order?.status === 'collected' || collected?.status === 'collected', `status=${collected?.order?.status ?? collected?.status}`);
  const received = await must('POST', `/lab/orders/${orderId}/receive`, lab.token, {});
  check('lab receives specimen', received?.order?.status === 'received' || received?.status === 'received', `status=${received?.order?.status ?? received?.status}`);
  await must('POST', `/lab/orders/${orderId}/start`, lab.token, {});
  const detailBefore = await must('GET', `/lab/orders/${orderId}`, lab.token);
  const testRequestId = detailBefore.tests?.[0]?.id;
  const resulted = await must('POST', `/lab/orders/${orderId}/results`, lab.token, {
    results: [{ testRequestId, resultValue: '7.2', unit: '10^9/L' }],
  });
  check('lab enters result', Boolean(testRequestId) && (resulted?.order?.status === 'resulted' || resulted?.status === 'resulted'), `status=${resulted?.order?.status ?? resulted?.status}`);

  await must('POST', `/lab/orders/${orderId}/verify`, admin.token, {});
  const released = await must('POST', `/lab/orders/${orderId}/release`, admin.token, {});
  const releasedOrder = released?.order ?? released;
  const releasedTests = released?.tests ?? [];
  check(
    'lab order verified and released',
    releasedOrder?.resultStatus === 'released' && releasedTests.some((t) => t.resultValue === '7.2'),
    `resultStatus=${releasedOrder?.resultStatus} result=${releasedTests[0]?.resultValue}`,
  );

  const chargesAfterLab = await must('GET', `/billing/charges?patientId=${patientId}`, admin.token);
  const labCharge = (chargesAfterLab ?? []).find((c) => c.referenceType === 'lab-order' && c.referenceId === orderId);
  check(
    'lab release posts a non-zero billing charge for the patient',
    Boolean(labCharge) && Number(labCharge.totalInr) > 0 && labCharge.patientId === patientId,
    labCharge ? `charge=${labCharge.id} code=${labCharge.chargeCode} total=${labCharge.totalInr}` : 'charge missing',
  );
  check(
    'lab charge keeps encounter/visit link',
    Boolean(labCharge) &&
      labCharge.encounterId === encounterId &&
      (!visitId || labCharge.visitId === visitId),
    labCharge ? `encounter=${labCharge.encounterId} visit=${labCharge.visitId}` : 'no charge',
  );

  // ---- C. Invoice with chargeIds/visitId, math, full payment --------------------
  const coreDiscount = 30;
  const invoiceDetail = await must('POST', '/billing/invoices', admin.token, {
    patientId,
    visitId: labCharge?.visitId ?? visitId ?? undefined,
    encounterId,
    chargeIds: [labCharge.id],
    invoiceType: 'OP',
    payerClass: 'general',
    discountInr: coreDiscount,
    discountReason: 'QA core flow discount',
  });
  const coreInvoice = invoiceDetail.invoice;
  const coreInvoiceId = coreInvoice.id;
  const coreSubtotal = round2(coreInvoice.subtotalInr);
  const coreTax = round2(coreInvoice.taxInr);
  const coreTotal = round2(coreInvoice.totalInr);
  const coreTaxLines = invoiceDetail.taxLines ?? [];
  const coreTaxLineSum = round2(coreTaxLines.reduce((acc, line) => acc + Number(line.taxInr), 0));
  const coreLineDiscountSum = round2((invoiceDetail.lines ?? []).reduce((acc, line) => acc + Number(line.discountInr ?? 0), 0));

  check(
    'invoice issued for selected lab charge with visit link',
    Boolean(coreInvoiceId) &&
      same(coreSubtotal, labCharge.totalInr) &&
      (invoiceDetail.lines ?? []).length === 1 &&
      (!visitId || coreInvoice.visitId === visitId),
    `invoice=${coreInvoiceId} subtotal=${coreSubtotal} visit=${coreInvoice.visitId}`,
  );
  check(
    'invoice total = subtotal - discount + tax (discount allocated to line)',
    same(coreInvoice.discountInr, coreDiscount) &&
      same(coreLineDiscountSum, coreDiscount) &&
      same(coreTotal, coreSubtotal - coreDiscount + coreTax) &&
      same(coreTaxLineSum, coreTax),
    `subtotal=${coreSubtotal} discount=${coreInvoice.discountInr} tax=${coreTax} total=${coreTotal}`,
  );

  const dueBeforePay = round2(coreInvoice.amountDueInr);
  const payment = await must('POST', `/billing/invoices/${coreInvoiceId}/payments`, admin.token, {
    method: 'cash',
    amountInr: dueBeforePay,
    reference: `QA-CORE-${stamp}`,
  });
  check('payment recorded for full invoice due', Boolean(payment?.id) && same(payment.amountInr, dueBeforePay), `payment=${payment?.id} amount=${payment?.amountInr}`);

  const paidDetail = await must('GET', `/billing/invoices/${coreInvoiceId}`, admin.token);
  check(
    'invoice settled: amountDue 0 and status paid',
    same(paidDetail.invoice.amountDueInr, 0) &&
      same(paidDetail.invoice.amountPaidInr, coreTotal) &&
      paidDetail.invoice.status === 'paid' &&
      (paidDetail.payments ?? []).length === 1,
    `paid=${paidDetail.invoice.amountPaidInr} due=${paidDetail.invoice.amountDueInr} status=${paidDetail.invoice.status}`,
  );

  // ---- D. Pharmacy: seeded stock dispense + OPD sale + duplicate guard ----------
  const cutoff = addDaysIso(45);
  const stockRows = await must('GET', '/pharmacy/stock?active=true', pharmacist.token);
  const eligible = (stockRows ?? []).filter(
    (row) =>
      row.isActive &&
      row.ward == null &&
      String(row.schedule ?? '').toUpperCase() === 'OTC' &&
      row.drugId &&
      Number(row.quantityOnHand) >= 5 &&
      (!row.expiryDate || row.expiryDate > cutoff),
  );
  const fefoFor = (drugId) =>
    (stockRows ?? [])
      .filter(
        (row) =>
          row.drugId === drugId &&
          row.isActive &&
          row.ward == null &&
          Number(row.quantityOnHand) >= 5 &&
          (!row.expiryDate || row.expiryDate > addDaysIso(30)),
      )
      .sort((a, b) => {
        if (!a.expiryDate && !b.expiryDate) return 0;
        if (!a.expiryDate) return 1;
        if (!b.expiryDate) return -1;
        return a.expiryDate.localeCompare(b.expiryDate);
      })[0];
  const stock = eligible.find((row) => fefoFor(row.drugId)?.id === row.id);
  check(
    'seeded OTC stock batch available for pharmacy flow',
    Boolean(stock) && Number(stock.unitPrice) > 0,
    stock ? `stock=${stock.id} drug=${stock.drugName} qty=${stock.quantityOnHand} price=${stock.unitPrice}` : 'none eligible',
  );
  if (!stock) throw new Error('no eligible OTC stock batch in seeded data');

  const stockQty = async () => {
    const rows = await must('GET', '/pharmacy/stock?active=true', pharmacist.token);
    return Number((rows ?? []).find((row) => row.id === stock.id)?.quantityOnHand ?? NaN);
  };
  const qtyStart = await stockQty();

  const opdRx = `QA-OPD-RX-${stamp}`;
  const opdSale = await must('POST', '/pharmacy/opd-sales', pharmacist.token, {
    counterName: `QA-OPD-${stamp}`,
    patientId,
    patientName: `QA Core ${stamp}`,
    phone,
    prescriptionNumber: opdRx,
    saleType: 'OTC',
    paymentMethod: 'CASH',
    lines: [{ stockId: stock.id, barcode: stock.barcode ?? undefined, quantity: 2 }],
  });
  const qtyAfterOpd = await stockQty();
  check(
    'OPD sale decrements stock quantity',
    Boolean(opdSale?.id) && same(qtyAfterOpd, qtyStart - 2),
    `before=${qtyStart} after=${qtyAfterOpd} sale=${opdSale?.id}`,
  );
  const chargesAfterOpd = await must('GET', `/billing/charges?patientId=${patientId}`, admin.token);
  const opdCharge = (chargesAfterOpd ?? []).find((c) => c.id === opdSale.chargeId);
  check(
    'OPD sale posts a billing charge for the patient',
    Boolean(opdSale.billed) && Boolean(opdSale.chargeId) && Boolean(opdCharge) && Number(opdCharge.totalInr) > 0,
    opdCharge ? `charge=${opdCharge.id} code=${opdCharge.chargeCode} total=${opdCharge.totalInr}` : `chargeId=${opdSale.chargeId}`,
  );

  const dispRx = `QA-DISP-RX-${stamp}`;
  const dispensed = await must('POST', '/pharmacy/dispensations', pharmacist.token, {
    patientId,
    stockId: stock.id,
    drugId: stock.drugId,
    drugName: stock.drugName,
    quantity: 1,
    unitPrice: stock.unitPrice,
    prescriptionNumber: dispRx,
    notes: `QA core flow ${stamp}`,
  });
  const qtyAfterDispense = await stockQty();
  check(
    'dispensation decrements stock quantity',
    Boolean(dispensed?.id) && same(qtyAfterDispense, qtyAfterOpd - 1),
    `before=${qtyAfterOpd} after=${qtyAfterDispense} dispensation=${dispensed?.id}`,
  );
  const chargesAfterDispense = await must('GET', `/billing/charges?patientId=${patientId}`, admin.token);
  const dispenseCharge = (chargesAfterDispense ?? []).find(
    (c) => c.referenceType === 'dispensation' && c.referenceId === dispensed.id,
  );
  check(
    'dispensation posts a billing charge for the patient',
    Boolean(dispenseCharge) && Number(dispenseCharge.totalInr) > 0 && dispenseCharge.patientId === patientId,
    dispenseCharge ? `charge=${dispenseCharge.id} code=${dispenseCharge.chargeCode} total=${dispenseCharge.totalInr}` : 'charge missing',
  );

  const duplicateOpd = await request('POST', '/pharmacy/opd-sales', pharmacist.token, {
    counterName: `QA-OPD-${stamp}`,
    patientId,
    patientName: `QA Core ${stamp}`,
    phone,
    prescriptionNumber: dispRx,
    saleType: 'OTC',
    paymentMethod: 'CASH',
    lines: [{ stockId: stock.id, barcode: stock.barcode ?? undefined, quantity: 1 }],
  });
  const qtyAfterDuplicate = await stockQty();
  check(
    'duplicate OPD sale for already dispensed prescription rejected 4xx',
    duplicateOpd.status >= 400 &&
      duplicateOpd.status < 500 &&
      /PRESCRIPTION_ALREADY_DISPENSED|PRESCRIPTION_ALREADY_SOLD/.test(errorCode(duplicateOpd)) &&
      same(qtyAfterDuplicate, qtyAfterDispense),
    `status=${duplicateOpd.status} code=${errorCode(duplicateOpd)} qty=${qtyAfterDuplicate}`,
  );

  // ---- E. Discount/GST: tax computed on discounted subtotal ---------------------
  const gstCharge = await must('POST', '/billing/charges', admin.token, {
    patientId,
    chargeCode: `QA-GST-${stamp}`,
    chargeName: 'QA GST discounted item',
    category: 'PHARMACY',
    quantity: 1,
    unitPriceInr: 1000,
    reason: 'QA GST discount check',
  });
  check(
    'GST charge posted as GOODS_GST_5 for 1000',
    Boolean(gstCharge?.id) && gstCharge.taxCategory === 'GOODS_GST_5' && same(gstCharge.totalInr, 1000),
    `charge=${gstCharge?.id} taxCategory=${gstCharge?.taxCategory} total=${gstCharge?.totalInr}`,
  );

  const gstDetail = await must('POST', '/billing/invoices', admin.token, {
    patientId,
    chargeIds: [gstCharge.id],
    invoiceType: 'OP',
    payerClass: 'general',
    discountInr: 100,
    discountReason: 'QA 10 percent discount',
  });
  const gstInvoice = gstDetail.invoice;
  const gstLine = (gstDetail.taxLines ?? [])[0];
  check(
    'discount applied before GST (tax on 900, not 1000)',
    same(gstInvoice.subtotalInr, 1000) &&
      same(gstInvoice.discountInr, 100) &&
      same(gstDetail.lines?.[0]?.discountInr, 100) &&
      same(gstInvoice.taxInr, 45) &&
      same(gstInvoice.totalInr, 945) &&
      !same(gstInvoice.taxInr, 50),
    `subtotal=${gstInvoice.subtotalInr} discount=${gstInvoice.discountInr} tax=${gstInvoice.taxInr} total=${gstInvoice.totalInr}`,
  );
  check(
    'tax line reports discounted taxable value at 5%',
    Boolean(gstLine) &&
      gstLine.taxCategory === 'GOODS_GST_5' &&
      same(gstLine.taxableInr, 900) &&
      same(gstLine.ratePct, 5) &&
      same(gstLine.taxInr, 45),
    gstLine ? `taxable=${gstLine.taxableInr} rate=${gstLine.ratePct} tax=${gstLine.taxInr}` : 'no tax line',
  );

  // ---- F. Frontdesk counter session + registration draft guard ------------------
  const session = await must('POST', '/front-desk/sessions', admin.token, {
    counterCode: `QA-C-${stamp}`,
    staffId: admin.user?.userId ?? admin.user?.id,
  });
  check('frontdesk counter session created', Boolean(session?.id) && session.counterCode === `QA-C-${stamp}`, `session=${session?.id} status=${session?.status}`);

  const draft = await must('POST', '/front-desk/registration-drafts', admin.token, {
    fullName: `QA Frontdesk ${stamp}`,
    phone,
    gender: 'male',
    ageYears: 32,
  });
  check('frontdesk registration draft created', Boolean(draft?.id) && draft.status === 'DRAFT', `draft=${draft?.id} status=${draft?.status}`);

  const badRegister = await request('PATCH', `/front-desk/registration-drafts/${draft.id}/status`, admin.token, {
    status: 'REGISTERED',
  });
  check(
    'draft REGISTERED without patientId rejected 400/409 FRONTDESKFLOW_PATIENT_REQUIRED',
    (badRegister.status === 400 || badRegister.status === 409) &&
      errorCode(badRegister) === 'FRONTDESKFLOW_PATIENT_REQUIRED',
    `status=${badRegister.status} code=${errorCode(badRegister)}`,
  );

  // ---- G. Worklists -------------------------------------------------------------
  const summary = await must('GET', '/worklists/summary', doctor.token);
  const kinds = (summary?.worklists ?? []).map((item) => item.kind);
  check('doctor worklist summary includes doctor-opd', kinds.includes('doctor-opd'), `kinds=${kinds.join(',')}`);

  const doctorOpd = await request('GET', '/worklists/doctor-opd', doctor.token);
  check('GET /worklists/doctor-opd returns 200 list', doctorOpd.status === 200 && Array.isArray(doctorOpd.data), `status=${doctorOpd.status} rows=${doctorOpd.data?.length ?? 0}`);
}

try {
  await main();
} catch (error) {
  check('core flow script completed without exception', false, String(error?.message ?? error));
}

const failed = checks.filter((c) => !c.ok);
console.log(`\n${checks.length - failed.length} passed, ${failed.length} failed`);
if (failed.length) process.exitCode = 1;
