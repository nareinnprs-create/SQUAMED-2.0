import { test, expect, type APIRequestContext } from '@playwright/test';

// One patient through the departments, each step performed by the role that owns it, against the
// running stack. This is the demo's spine: if a step breaks, the hospital cannot run the day.
const API = process.env.JOURNEY_API ?? 'http://localhost:8080/api/v1';
const PASSWORD = 'Demo@12345';

async function login(request: APIRequestContext, username: string): Promise<Record<string, string>> {
  const response = await request.post(`${API}/auth/login`, { data: { username, password: PASSWORD } });
  expect(response.status(), `login ${username}: ${await response.text()}`).toBe(200);
  const body = await response.json();
  return { Authorization: `Bearer ${body.data.accessToken}` };
}

const ok = (status: number) => status === 200 || status === 201 || status === 204;

test.describe('one patient through every department', () => {
  // The journey is an API flow; running it once per browser project would race three patients
  // through one hospital (shared beds, unique charge codes). One project is the proof.
  test.skip(({ browserName }) => browserName !== 'chromium', 'API journey runs once, not per browser engine');

  test('registration to discharge, by the right role at each step', async ({ request }) => {
    // Unique per run and per browser project: the three projects run in parallel against one API.
    // Unique per run and per browser project: the three projects run in parallel against one API.
    const s = Date.now().toString().slice(-6) + Math.floor(Math.random() * 10000).toString();

    const reception = await login(request, 'reception@demo.squamed.local');
    const nurse = await login(request, 'nurse@demo.squamed.local');
    const doctor = await login(request, 'doctor@demo.squamed.local');
    const lab = await login(request, 'lab@demo.squamed.local');
    const pathologist = await login(request, 'pathologist@demo.squamed.local');
    const pharmacist = await login(request, 'pharmacy@demo.squamed.local');
    const billing = await login(request, 'billing@demo.squamed.local');

    // 1. Reception registers the patient.
    const registered = await request.post(`${API}/patients`, {
      headers: reception,
      data: { firstName: 'Journey', lastName: `Test${s}`, gender: 'female', dateOfBirth: '1990-01-01' },
    });
    expect(ok(registered.status()), await registered.text()).toBe(true);
    const patient = (await registered.json()).data.patient;
    const patientId = patient.id as string;
    const mrn = patient.mrn as string;
    expect(mrn).toBeTruthy();

    // Allergy status is a hard gate before any prescription: record the NKA attestation.
    const nka = await request.post(`${API}/patients/${patientId}/allergies`, {
      headers: reception,
      data: { allergen: 'NKA', severity: 'none' },
    });
    expect(ok(nka.status()), await nka.text()).toBe(true);

    // 2. Nurse registers the arrival and triages it (ESI 3).
    const arrival = await request.post(`${API}/emergency/registrations`, {
      headers: nurse,
      data: { patientId, arrivalMode: 'walk_in', presentingComplaint: 'fever and cough' },
    });
    expect(ok(arrival.status()), await arrival.text()).toBe(true);
    const registrationId = (await arrival.json()).data.id as string;

    const triage = await request.post(`${API}/emergency/registrations/${registrationId}/triage`, {
      headers: nurse,
      data: { esiLevel: 3, triageCategory: 'urgent', painScale: 5, vitalTriggers: false, acuityNotes: 'stable' },
    });
    expect(ok(triage.status()), await triage.text()).toBe(true);

    const doctorBoard = await request.get(`${API}/emergency/registrations`, { headers: doctor });
    expect(ok(doctorBoard.status())).toBe(true);
    expect((await doctorBoard.json()).data.some((r: { id: string }) => r.id === registrationId)).toBe(true);

    // 3. Doctor consults, documents, prescribes and orders the blood count.
    const encounterResponse = await request.post(`${API}/encounters`, {
      headers: doctor,
      data: { patientId, chiefComplaint: 'fever and cough' },
    });
    expect(ok(encounterResponse.status()), await encounterResponse.text()).toBe(true);
    const encounterId = (await encounterResponse.json()).data.id as string;

    const note = await request.post(`${API}/encounters/${encounterId}/notes`, {
      headers: doctor,
      data: { subjective: 'three days of fever', objective: 'temperature 38.5', assessment: 'viral illness', plan: 'fluids and paracetamol', patientMrn: mrn },
    });
    expect(ok(note.status()), await note.text()).toBe(true);

    const prescription = await request.post(`${API}/encounters/${encounterId}/prescriptions`, {
      headers: doctor,
      data: { drugName: 'Paracetamol', patientMrn: mrn, dose: '500 mg', frequency: 'three times a day', route: 'oral' },
    });
    expect(ok(prescription.status()), await prescription.text()).toBe(true);

    const labOrder = await request.post(`${API}/lab/orders`, {
      headers: doctor,
      data: { patientId, encounterId, tests: [{ testCode: 'DEMO-CBC', testName: 'Complete blood count' }], priority: 'routine' },
    });
    expect(ok(labOrder.status()), await labOrder.text()).toBe(true);
    const labOrderId = (await labOrder.json()).data.order.id as string;

    // 4. Laboratory collects and enters the result; the pathologist releases it.
    const collect = await request.post(`${API}/lab/orders/${labOrderId}/collect`, { headers: lab, data: {} });
    expect(ok(collect.status()), await collect.text()).toBe(true);
    const receive = await request.post(`${API}/lab/orders/${labOrderId}/receive`, { headers: lab, data: {} });
    expect(ok(receive.status()), await receive.text()).toBe(true);
    const start = await request.post(`${API}/lab/orders/${labOrderId}/start`, { headers: lab, data: {} });
    expect(ok(start.status()), await start.text()).toBe(true);

    const labDetail = (await (await request.get(`${API}/lab/orders/${labOrderId}`, { headers: lab })).json()).data;
    const testRequestId = labDetail.tests[0].id as string;
    const result = await request.post(`${API}/lab/orders/${labOrderId}/results`, {
      headers: lab,
      data: { results: [{ testRequestId, resultValue: '7.2', unit: '10^9/L' }] },
    });
    expect(ok(result.status()), await result.text()).toBe(true);
    const verify = await request.post(`${API}/lab/orders/${labOrderId}/verify`, { headers: pathologist, data: {} });
    expect(ok(verify.status()), await verify.text()).toBe(true);
    const release = await request.post(`${API}/lab/orders/${labOrderId}/release`, { headers: pathologist, data: {} });
    expect(ok(release.status()), await release.text()).toBe(true);

    // 5. Pharmacist dispenses the prescription.
    const detail = (await (await request.get(`${API}/encounters/${encounterId}`, { headers: doctor })).json()).data;
    const prescriptionId = detail.prescriptions[0].id as string;
    const dispense = await request.post(`${API}/pharmacy/dispensations`, {
      headers: pharmacist,
      data: { prescriptionId, patientId, drugName: 'Paracetamol', quantity: 1 },
    });
    expect(ok(dispense.status()), await dispense.text()).toBe(true);

    // 6. Billing posts the charge, raises the invoice and takes the payment.
    const charge = await request.post(`${API}/billing/charges`, {
      headers: billing,
      data: {
        patientId,
        chargeCode: `JOURNEY-${s}`,
        chargeName: 'Consultation',
        category: 'consultation',
        quantity: 1,
        unitPriceQar: 150,
        reason: 'OPD consultation',
      },
    });
    expect(ok(charge.status()), await charge.text()).toBe(true);
    const invoice = await request.post(`${API}/billing/invoices`, {
      headers: billing,
      data: { patientId, payerClass: 'general' },
    });
    expect(ok(invoice.status()), await invoice.text()).toBe(true);
    const invoiceId = (await invoice.json()).data.invoice.id as string;
    const invoiceDetail = (await (await request.get(`${API}/billing/invoices/${invoiceId}`, { headers: billing })).json()).data.invoice;
    const due = Number(invoiceDetail.amountDueQar ?? 0);
    if (due > 0) {
      const payment = await request.post(`${API}/billing/invoices/${invoiceId}/payments`, {
        headers: billing,
        data: { method: 'cash', amountQar: due },
      });
      expect(ok(payment.status()), await payment.text()).toBe(true);
    }

    // 7. Doctor requests the admission; reception completes it with a bed.
    const admissionRequest = await request.post(`${API}/admissions/requests`, {
      headers: doctor,
      data: { patientId, reason: 'IV antibiotics and observation' },
    });
    expect(ok(admissionRequest.status()), await admissionRequest.text()).toBe(true);
    const admissionRequestId = (await admissionRequest.json()).data.id as string;
    const admission = await request.post(`${API}/admissions/requests/${admissionRequestId}/complete`, {
      headers: reception,
      data: { admissionType: 'elective' },
    });
    expect(ok(admission.status()), await admission.text()).toBe(true);
    const admissionId = (await admission.json()).data.id as string;

    // 8. Nurse charts the dose with the barcode safety check.
    const mar = await request.post(`${API}/nursing/mar`, {
      headers: nurse,
      data: {
        patientId,
        medicationName: 'Amoxicillin',
        dose: '500 mg',
        route: 'oral',
        scheduledAt: new Date(Date.now() + 3_600_000).toISOString(),
      },
    });
    expect(ok(mar.status()), await mar.text()).toBe(true);
    const marId = (await mar.json()).data.id as string;
    const administered = await request.post(`${API}/nursing/mar/${marId}/administer`, {
      headers: nurse,
      data: { patientBarcode: mrn, drugBarcode: 'ANY' },
    });
    expect(ok(administered.status()), await administered.text()).toBe(true);

    // 9. Reception writes the summary and discharges.
    const summary = await request.put(`${API}/admissions/${admissionId}/discharge-summary`, {
      headers: reception,
      data: {
        summaryText: 'Recovered after IV antibiotics',
        followUpPlan: 'Review in one week',
        medicationsAtDischarge: 'Paracetamol 500 mg as needed',
        instructions: 'Return if fever persists',
      },
    });
    expect(ok(summary.status()), await summary.text()).toBe(true);
    const medRec = await request.post(`${API}/admissions/${admissionId}/checklist/med_rec`, {
      headers: reception,
      data: {},
    });
    expect(ok(medRec.status()), await medRec.text()).toBe(true);
    const signed = await request.post(`${API}/admissions/${admissionId}/discharge-summary/sign`, {
      headers: reception,
      data: { icdCodes: ['R50.9'] },
    });
    expect(ok(signed.status()), await signed.text()).toBe(true);
    const checklist = await request.post(`${API}/admissions/${admissionId}/checklist/pharmacy_return`, {
      headers: reception,
      data: {},
    });
    expect(ok(checklist.status()), await checklist.text()).toBe(true);
    const finalBill = await request.post(`${API}/admissions/${admissionId}/checklist/final_bill`, {
      headers: reception,
      data: {},
    });
    expect(ok(finalBill.status()), await finalBill.text()).toBe(true);
    const discharged = await request.post(`${API}/admissions/${admissionId}/discharge`, {
      headers: reception,
      data: { dischargeType: 'routine', dischargeNotes: 'Stable on discharge' },
    });
    expect(ok(discharged.status()), await discharged.text()).toBe(true);

    // The doctor sees the completed journey on the patient.
    const finalDetail = await request.get(`${API}/encounters/${encounterId}`, { headers: doctor });
    expect(ok(finalDetail.status())).toBe(true);
    const finalBody = (await finalDetail.json()).data;
    expect(finalBody.prescriptions.length).toBeGreaterThan(0);
    expect(finalBody.notes.length).toBeGreaterThan(0);
  });
});
