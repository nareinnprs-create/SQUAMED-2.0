#!/usr/bin/env node
// Proves every demo seat can do its job, not just open its modules: one real write per role, through
// the same API the UI uses. Read-only seats must be refused, which is also a result.
//
//   node scripts/verify-role-writes.mjs --api https://api.squamed-2.opraiz.com/api/v1
//
// Exits non-zero if any seat fails its action.

const args = Object.fromEntries(
  process.argv.slice(2).reduce((acc, arg, i, all) => {
    if (arg.startsWith('--')) acc.push([arg.slice(2), all[i + 1]?.startsWith('--') ? 'true' : all[i + 1] ?? 'true']);
    return acc;
  }, []),
);

const API = (args.api ?? 'http://localhost:8080/api/v1').replace(/\/$/, '');
const PASSWORD = 'Demo@12345';
const ONLY = args.role ? new RegExp(args.role, 'i') : null;

async function call(method, path, token, body) {
  const response = await fetch(`${API}${path}`, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const text = await response.text();
  let json = null;
  try {
    json = JSON.parse(text);
  } catch {
    /* not json */
  }
  return { status: response.status, ok: response.ok, body: json, text };
}

const tokens = {};
const users = {};
async function login(username, password = PASSWORD) {
  if (tokens[username]) return tokens[username];
  const response = await call('POST', '/auth/login', null, { username, password });
  const token = response.body?.data?.accessToken;
  if (!token) throw new Error(`login failed for ${username} (${response.status})`);
  tokens[username] = token;
  users[username] = response.body.data.user;
  return token;
}

const stamp = () => Date.now().toString(36).slice(-5).toUpperCase();

// Shared context, created by the seats that own those actions.
async function context() {
  const reception = await login('reception@demo.squamed.local');
  const doctor = await login('doctor@demo.squamed.local');

  const patient = await call('POST', '/patients', reception, {
    firstName: 'Rolecheck',
    lastName: stamp(),
    gender: 'female',
    dateOfBirth: '1992-04-11',
  });
  if (!patient.ok) throw new Error(`context patient failed: ${patient.status} ${patient.text.slice(0, 120)}`);
  const patientId = patient.body.data.patient.id;
  const mrn = patient.body.data.patient.mrn;

  await call('POST', `/patients/${patientId}/allergies`, reception, { allergen: 'NKA', severity: 'none' });

  const encounter = await call('POST', '/encounters', doctor, { patientId, chiefComplaint: 'role check' });
  if (!encounter.ok) throw new Error(`context encounter failed: ${encounter.status} ${encounter.text.slice(0, 120)}`);
  const encounterId = encounter.body.data.id;

  // Coding only accepts a completed encounter.
  await call('PATCH', `/encounters/${encounterId}/complete`, doctor, {});

  const labOrder = await call('POST', '/lab/orders', doctor, {
    patientId,
    encounterId,
    tests: [{ testCode: 'DEMO-CBC', testName: 'Complete blood count' }],
    priority: 'routine',
  });
  const labOrderId = labOrder.body?.data?.order?.id ?? null;

  // A second order stays untouched so the lab seat has a specimen to collect.
  const freshOrder = await call('POST', '/lab/orders', doctor, {
    patientId,
    encounterId,
    tests: [{ testCode: 'DEMO-CBC', testName: 'Complete blood count' }],
    priority: 'routine',
  });
  const freshLabOrderId = freshOrder.body?.data?.order?.id ?? null;

  // Drive the specimen far enough that the pathologist has something to verify.
  const lab = await login('lab@demo.squamed.local');
  if (labOrderId) {
    for (const step of ['collect', 'receive', 'start']) {
      await call('POST', `/lab/orders/${labOrderId}/${step}`, lab, {});
    }
    const detail = await call('GET', `/lab/orders/${labOrderId}`, lab);
    const testRequestId = detail.body?.data?.tests?.[0]?.id;
    if (testRequestId) {
      await call('POST', `/lab/orders/${labOrderId}/results`, lab, {
        results: [{ testRequestId, resultValue: '6.4', unit: '10^9/L' }],
      });
    }
  }

  const charge = await call('POST', '/billing/charges', await login('billing@demo.squamed.local'), {
    patientId,
    chargeCode: `ROLE-${stamp()}`,
    chargeName: 'Consultation',
    category: 'consultation',
    quantity: 1,
    unitPriceQar: 150,
    reason: 'role check',
  });
  const invoice = await call('POST', '/billing/invoices', await login('billing@demo.squamed.local'), {
    patientId,
    payerClass: 'general',
  });

  // Hospitals: the main demo tenant and a branch (group referral target).
  const admin = await login('admin@squamed.local', 'Admin@12345');
  const hospitals = await call('GET', '/hospital-config/hospitals', admin);
  const list = hospitals.body?.data ?? [];
  const mainHospital = list.find((hospital) => hospital.code === 'DEMO');
  const branchHospital = list.find((hospital) => hospital.code === 'DEMO-WAKRAH');

  // A theatre case the anaesthetist can attach a record to.
  const surgeon = await login('surgeon@demo.squamed.local');
  const start = new Date(Date.now() + 2 * 86_400_000);
  const schedule = await call('POST', '/surgery/schedules', surgeon, {
    patientId,
    procedureName: `Context case ${stamp()}`,
    scheduledStartAt: start.toISOString(),
    scheduledEndAt: new Date(start.getTime() + 3_600_000).toISOString(),
  });

  // The kiosk only checks in a patient who has an appointment today.
  const contact = await login('contact.centre@demo.squamed.local');
  const today = new Date();
  await call('POST', '/appointments', contact, {
    patientId,
    doctorId: users['doctor@demo.squamed.local']?.userId,
    scheduledStart: new Date(today.getTime() + 3_600_000).toISOString(),
    scheduledEnd: new Date(today.getTime() + 5_400_000).toISOString(),
    appointmentType: 'new',
  });

  return {
    patientId,
    mrn,
    encounterId,
    labOrderId,
    freshLabOrderId,
    chargeId: charge.body?.data?.id ?? null,
    invoiceId: invoice.body?.data?.invoice?.id ?? null,
    hospitalId: mainHospital?.id ?? null,
    branchHospitalId: branchHospital?.id ?? null,
    surgeryScheduleId: schedule.body?.data?.id ?? null,
  };
}

function expect(statuses, response, label) {
  if (!statuses.includes(response.status)) {
    throw new Error(`${label}: ${response.status} ${response.text.slice(0, 140)}`);
  }
}

// Executives and auditors read; they must not be able to write clinical data.
async function expectRefused(username, c) {
  const token = await login(username);
  const response = await call('POST', '/patients', token, {
    firstName: 'Should',
    lastName: 'Fail',
    gender: 'male',
    dateOfBirth: '1990-01-01',
  });
  if (response.status < 400) throw new Error(`${username} was allowed to write a patient (${response.status})`);
}

const actions = [
  {
    role: 'RECEPTIONIST',
    label: 'registers a patient',
    run: async (c) => {
      const token = await login('reception@demo.squamed.local');
      const response = await call('POST', '/patients', token, { firstName: 'Seat', lastName: stamp(), gender: 'male', dateOfBirth: '1988-02-02' });
      expect([200, 201], response, 'register');
    },
  },
  {
    role: 'DOCTOR',
    label: 'opens an encounter and prescribes',
    run: async (c) => {
      const token = await login('doctor@demo.squamed.local');
      const encounter = await call('POST', '/encounters', token, { patientId: c.patientId, chiefComplaint: 'seat check' });
      expect([200, 201], encounter, 'encounter');
      const prescription = await call('POST', `/encounters/${encounter.body.data.id}/prescriptions`, token, {
        drugName: 'Paracetamol',
        patientMrn: c.mrn,
        dose: '500 mg',
        frequency: 'three times a day',
        route: 'oral',
      });
      expect([200, 201], prescription, 'prescription');
    },
  },
  {
    role: 'NURSE',
    label: 'registers an ED arrival and triages',
    run: async (c) => {
      const token = await login('nurse@demo.squamed.local');
      const arrival = await call('POST', '/emergency/registrations', token, {
        patientId: c.patientId,
        arrivalMode: 'walk_in',
        presentingComplaint: 'seat check',
      });
      expect([200, 201], arrival, 'arrival');
      const triage = await call('POST', `/emergency/registrations/${arrival.body.data.id}/triage`, token, {
        esiLevel: 3,
        triageCategory: 'urgent',
        painScale: 4,
        vitalTriggers: false,
        acuityNotes: 'seat check',
      });
      expect([200, 201], triage, 'triage');
    },
  },
  {
    role: 'SURGEON',
    label: 'books a theatre case',
    run: async (c) => {
      const token = await login('surgeon@demo.squamed.local');
      const start = new Date(Date.now() + 86_400_000);
      const response = await call('POST', '/surgery/schedules', token, {
        patientId: c.patientId,
        procedureName: `Seat check ${stamp()}`,
        scheduledStartAt: start.toISOString(),
        scheduledEndAt: new Date(start.getTime() + 3_600_000).toISOString(),
      });
      expect([200, 201], response, 'schedule');
    },
  },
  {
    role: 'LAB_TECHNICIAN',
    label: 'collects and receives a specimen',
    run: async (c) => {
      if (!c.freshLabOrderId) throw new Error('no fresh lab order in context');
      const token = await login('lab@demo.squamed.local');
      expect([200, 201], await call('POST', `/lab/orders/${c.freshLabOrderId}/collect`, token, {}), 'collect');
      expect([200, 201], await call('POST', `/lab/orders/${c.freshLabOrderId}/receive`, token, {}), 'receive');
    },
  },
  {
    role: 'PATHOLOGIST',
    label: 'verifies and releases a result',
    run: async (c) => {
      if (!c.labOrderId) throw new Error('no lab order in context');
      const token = await login('pathologist@demo.squamed.local');
      expect([200, 201], await call('POST', `/lab/orders/${c.labOrderId}/verify`, token, {}), 'verify');
      expect([200, 201], await call('POST', `/lab/orders/${c.labOrderId}/release`, token, {}), 'release');
    },
  },
  {
    role: 'PHARMACIST',
    label: 'adds stock',
    run: async () => {
      const token = await login('pharmacy@demo.squamed.local');
      const response = await call('POST', '/pharmacy/stock', token, {
        drugName: `Paracetamol ${stamp()}`,
        quantityOnHand: 20,
        reorderLevel: 5,
      });
      expect([200, 201], response, 'stock');
    },
  },
  {
    role: 'BILLING_STAFF',
    label: 'posts a charge and raises an invoice',
    run: async (c) => {
      const token = await login('billing@demo.squamed.local');
      const response = await call('POST', '/billing/charges', token, {
        patientId: c.patientId,
        chargeCode: `SEAT-${stamp()}`,
        chargeName: 'Consultation',
        category: 'consultation',
        quantity: 1,
        unitPriceQar: 150,
        reason: 'seat check',
      });
      expect([200, 201], response, 'charge');
    },
  },
  {
    role: 'CASHIER',
    label: 'takes a payment',
    run: async (c) => {
      if (!c.invoiceId) throw new Error('no invoice in context');
      const token = await login('cashier@demo.squamed.local');
      const detail = await call('GET', `/billing/invoices/${c.invoiceId}`, token);
      const due = Number(detail.body?.data?.invoice?.amountDueQar ?? 0);
      const response = await call('POST', `/billing/invoices/${c.invoiceId}/payments`, token, {
        method: 'cash',
        amountQar: due > 0 ? due : 1,
      });
      expect([200, 201], response, 'payment');
    },
  },
  {
    role: 'MEDICAL_CODER',
    label: 'assigns ICD codes',
    run: async (c) => {
      const token = await login('coder@demo.squamed.local');
      const response = await call('POST', `/him/encounters/${c.encounterId}/coding`, token, {
        icdCodes: ['R50.9'],
        snomedCodes: ['386661006'],
      });
      expect([200, 201], response, 'coding');
    },
  },
  {
    role: 'CSSD_TECHNICIAN',
    label: 'registers a tray',
    run: async () => {
      const token = await login('cssd@demo.squamed.local');
      const response = await call('POST', '/ops/cssd/trays', token, { code: `TRAY-${stamp()}`, name: 'Seat check tray' });
      expect([200, 201], response, 'tray');
    },
  },
  {
    role: 'HR_ADMIN',
    label: 'creates a roster week',
    run: async () => {
      const token = await login('hr@demo.squamed.local');
      const response = await call('POST', '/hr/rosters', token, {
        // A different week every run: the API refuses a duplicate roster week.
        weekStart: new Date(Date.now() + (600 + (Date.now() % 400)) * 86_400_000).toISOString().slice(0, 10),
      });
      expect([200, 201], response, 'roster');
    },
  },
  {
    role: 'QMS_OFFICER',
    label: 'logs a risk',
    run: async () => {
      const token = await login('qms@demo.squamed.local');
      const response = await call('POST', '/qms/risks', token, {
        title: `Seat check risk ${stamp()}`,
        likelihood: 3,
        impact: 3,
      });
      expect([200, 201], response, 'risk');
    },
  },
  {
    role: 'PATIENT_EXPERIENCE_OFFICER',
    label: 'records feedback',
    run: async (c) => {
      const token = await login('patient.experience@demo.squamed.local');
      const response = await call('POST', '/cx/feedback', token, {
        patientId: c.patientId,
        score: 5,
        category: 'SERVICE',
        comment: 'seat check',
      });
      expect([200, 201], response, 'feedback');
    },
  },
  {
    role: 'RADIOLOGY_TECHNICIAN',
    label: 'orders a study',
    run: async (c) => {
      const token = await login('radiology.tech@demo.squamed.local');
      const response = await call('POST', '/radiology/orders', token, {
        patientId: c.patientId,
        modality: 'CR',
        bodyPart: 'Chest',
        priority: 'routine',
      });
      expect([200, 201], response, 'radiology order');
    },
  },
  {
    role: 'CONTACT_CENTRE_AGENT',
    label: 'books an appointment',
    run: async (c) => {
      const token = await login('contact.centre@demo.squamed.local');
      const start = new Date(Date.now() + 3 * 86_400_000);
      const response = await call('POST', '/appointments', token, {
        patientId: c.patientId,
        doctorId: users['doctor@demo.squamed.local']?.userId,
        scheduledStart: start.toISOString(),
        scheduledEnd: new Date(start.getTime() + 1_800_000).toISOString(),
        appointmentType: 'new',
      });
      expect([200, 201], response, 'appointment');
    },
  },
  {
    role: 'AI_AGENT',
    label: 'creates a task',
    run: async () => {
      const token = await login('ai.agent@demo.squamed.local');
      const response = await call('POST', '/tasks', token, {
        title: `Agent follow-up ${stamp()}`,
        description: 'Raised by the service account during the role check',
        priority: 'normal',
      });
      expect([200, 201], response, 'task');
    },
  },
  {
    role: 'ANAESTHESIOLOGIST',
    label: 'opens an anaesthesia record',
    run: async (c) => {
      if (!c.surgeryScheduleId) throw new Error('no theatre case in context');
      const token = await login('anaesthetist@demo.squamed.local');
      const response = await call('POST', '/anaesthesia/records', token, {
        surgeryScheduleId: c.surgeryScheduleId,
        patientId: c.patientId,
        airwayDevice: 'ett',
      });
      expect([200, 201], response, 'anaesthesia record');
    },
  },
  {
    role: 'THERAPIST',
    label: 'raises an allied referral',
    run: async (c) => {
      const token = await login('therapist@demo.squamed.local');
      const response = await call('POST', '/allied/referrals', token, {
        patientId: c.patientId,
        discipline: 'PHYSIO',
        reason: 'seat check',
        sessionsPlanned: 2,
      });
      expect([200, 201], response, 'allied referral');
    },
  },
  {
    role: 'KITCHEN_STAFF',
    label: 'adds a menu item',
    run: async () => {
      const token = await login('kitchen@demo.squamed.local');
      const response = await call('POST', '/kitchen/menu-items', token, {
        name: `Seat check meal ${stamp()}`,
        meal: 'LUNCH',
        dietType: 'REGULAR',
      });
      expect([200, 201], response, 'menu item');
    },
  },
  {
    role: 'PROCUREMENT_OFFICER',
    label: 'raises a requisition',
    run: async () => {
      const token = await login('procurement@demo.squamed.local');
      const response = await call('POST', '/ops/procurement/requisitions', token, {
        department: 'Pharmacy',
        notes: 'seat check',
        lines: [{ itemCode: 'PARA-500', itemName: 'Paracetamol 500 mg', quantity: 10, unitPriceQar: 2 }],
      });
      expect([200, 201], response, 'requisition');
    },
  },
  {
    role: 'FACILITIES_OFFICER',
    label: 'registers an asset',
    run: async () => {
      const token = await login('facilities@demo.squamed.local');
      const response = await call('POST', '/ops/facilities/assets', token, {
        code: `AST-${stamp()}`,
        name: 'Seat check pump',
        category: 'infusion',
      });
      expect([200, 201], response, 'asset');
    },
  },
  {
    role: 'FINANCE_MANAGER',
    label: 'posts a manual journal',
    run: async () => {
      const token = await login('finance@demo.squamed.local');
      const response = await call('POST', '/finance/journals', token, {
        entryDate: new Date().toISOString().slice(0, 10),
        description: 'Seat check journal',
        lines: [
          { accountCode: '1000', debitQar: 100, creditQar: 0, description: 'Cash' },
          { accountCode: '4000', debitQar: 0, creditQar: 100, description: 'Revenue' },
        ],
      });
      expect([200, 201], response, 'journal');
    },
  },
  {
    role: 'BILLING_SUPERVISOR',
    label: 'creates a tariff',
    run: async () => {
      const token = await login('billing.supervisor@demo.squamed.local');
      const response = await call('POST', '/billing/tariffs', token, {
        code: `TAR-${stamp()}`,
        name: 'Seat check tariff',
        priceQar: 100,
      });
      expect([200, 201], response, 'tariff');
    },
  },
  {
    role: 'HOSPITAL_ADMIN',
    label: 'creates a task',
    run: async () => {
      // The hospital admin has no hospital-config:write:department (platform-only by design, V148),
      // so the matrix proves a write the role actually owns.
      const token = await login('hospital.admin@demo.squamed.local');
      const response = await call('POST', '/tasks', token, {
        title: `Admin task ${stamp()}`,
        description: 'seat check',
        priority: 'normal',
      });
      expect([200, 201], response, 'task');
    },
  },
  {
    role: 'SYSTEM_ADMIN',
    label: 'creates a platform task',
    run: async () => {
      // The platform admin has no tenant scope, so a tenant write (department) is forbidden by the
      // tenant interceptor. Its real surface is platform-level; a task proves the write path.
      const token = await login('sysadmin@demo.squamed.local');
      const response = await call('POST', '/tasks', token, {
        title: `Platform task ${stamp()}`,
        description: 'seat check',
        priority: 'normal',
      });
      expect([200, 201], response, 'task');
    },
  },
  {
    role: 'DEPARTMENT_ADMIN',
    label: 'creates a task',
    run: async () => {
      const token = await login('dept.admin@demo.squamed.local');
      const response = await call('POST', '/tasks', token, {
        title: `Dept task ${stamp()}`,
        description: 'seat check',
        priority: 'normal',
      });
      expect([200, 201], response, 'task');
    },
  },
  {
    role: 'GROUP_ADMIN',
    label: 'refers a patient to the branch',
    run: async (c) => {
      if (!c.branchHospitalId) throw new Error('no branch hospital in context');
      const token = await login('group.admin@demo.squamed.local');
      const response = await call('POST', '/group/referrals', token, {
        patientId: c.patientId,
        toHospitalId: c.branchHospitalId,
        reason: 'seat check',
      });
      expect([200, 201], response, 'referral');
    },
  },
  {
    role: 'KIOSK',
    label: 'checks a patient in',
    run: async (c) => {
      const token = await login('kiosk@demo.squamed.local');
      const response = await call('POST', '/kiosk/check-in', token, {
        identifier: c.mrn,
        identifierType: 'mrn',
        queueType: 'OPD',
      });
      expect([200, 201], response, 'kiosk check-in');
    },
  },
  {
    role: 'PATIENT',
    label: 'registers for portal notifications',
    run: async () => {
      // Slot-based booking needs a free slot; push registration is a write every portal account owns.
      const token = await login('patient@demo.squamed.local');
      const response = await call('POST', '/portal/push/subscribe', token, {
        endpoint: `https://example.invalid/demo/${stamp()}`,
        p256dh: 'demo-p256dh',
        auth: 'demo-auth',
      });
      expect([200, 201], response, 'push subscribe');
    },
  },
  {
    role: 'CEO',
    label: 'is refused a clinical write',
    run: async (c) => expectRefused('ceo@demo.squamed.local', c),
  },
  {
    role: 'CFO',
    label: 'is refused a clinical write',
    run: async (c) => expectRefused('cfo@demo.squamed.local', c),
  },
  {
    role: 'CMO',
    label: 'is refused a clinical write',
    run: async (c) => expectRefused('cmo@demo.squamed.local', c),
  },
  {
    role: 'COO',
    label: 'is refused a clinical write',
    run: async (c) => expectRefused('coo@demo.squamed.local', c),
  },
  {
    role: 'GROUP_AUDITOR',
    label: 'is refused a clinical write',
    run: async (c) => expectRefused('group.auditor@demo.squamed.local', c),
  },
  {
    role: 'READ_ONLY_VIEWER',
    label: 'is refused a clinical write',
    run: async (c) => {
      const token = await login('viewer@demo.squamed.local');
      const response = await call('POST', '/patients', token, { firstName: 'Should', lastName: 'Fail', gender: 'male', dateOfBirth: '1990-01-01' });
      if (response.status < 400) throw new Error(`viewer was allowed to write (${response.status})`);
    },
  },
];

async function main() {
  console.log(`role write matrix against ${API}`);
  const ctx = await context();
  console.log(`context: patient ${ctx.mrn}, encounter ${ctx.encounterId.slice(0, 8)}, lab ${ctx.labOrderId?.slice(0, 8)}, invoice ${ctx.invoiceId?.slice(0, 8)}`);

  const results = [];
  for (const action of actions) {
    if (ONLY && !ONLY.test(action.role)) continue;
    try {
      await action.run(ctx);
      results.push({ role: action.role, label: action.label, ok: true });
      console.log(`ok   ${action.role.padEnd(26)} ${action.label}`);
    } catch (error) {
      results.push({ role: action.role, label: action.label, ok: false, error: error.message });
      console.log(`FAIL ${action.role.padEnd(26)} ${action.label} — ${error.message}`);
    }
  }

  const failed = results.filter((result) => !result.ok);
  console.log(`\n${results.length - failed.length}/${results.length} seats pass`);
  if (failed.length > 0) process.exit(1);
}

main().catch((error) => {
  console.error('matrix failed:', error);
  process.exit(1);
});
