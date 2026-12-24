#!/usr/bin/env node
// Verifies the 2026-12-24 India 2027 modules end to end on a hosted/local API:
// public health, emergency protocols, HR statutory payroll, configuration studio, command centre.
// Mutates demo data; reset the hosted demo DB afterwards.
const API = (process.env.SQUAMED_API_BASE ?? 'https://api.squamed-2.opraiz.com/api/v1').replace(/\/$/, '');
const PASSWORD = process.env.SQUAMED_TEST_PASSWORD ?? 'Demo@12345';

let passed = 0;
let failed = 0;
function check(name, condition, detail = '') {
  if (condition) {
    passed += 1;
    console.log(`PASS ${name}`);
  } else {
    failed += 1;
    console.log(`FAIL ${name}${detail ? ` :: ${detail}` : ''}`);
  }
}

async function request(method, path, token, body) {
  const response = await fetch(`${API}${path}`, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
    signal: AbortSignal.timeout(120_000),
  });
  const text = await response.text().catch(() => '');
  let json = null;
  try {
    json = text ? JSON.parse(text) : null;
  } catch {
    json = null;
  }
  return { status: response.status, json, text };
}

async function login(username, password = PASSWORD) {
  const response = await request('POST', '/auth/login', null, { username, password });
  return response.json?.data?.accessToken ?? null;
}

const admin = (await login('hospital.admin@demo.squamed.local')) ?? (await login('admin@squamed.local', 'Admin@12345'));
const doctor = await login('doctor@demo.squamed.local');
const hr = await login('hr@demo.squamed.local');
const viewer = await login('viewer@demo.squamed.local');
check('admin login', Boolean(admin));
check('doctor login', Boolean(doctor));
check('hr login', Boolean(hr));
check('viewer login', Boolean(viewer));
if (!admin || !doctor || !hr || !viewer) {
  console.log(`\n${passed} passed, ${failed} failed`);
  process.exit(1);
}

const patients = await request('GET', '/patients?page=0&size=1', admin);
const patientId = patients.json?.data?.[0]?.id;
check('patient available', Boolean(patientId));
if (!patientId) {
  console.log(`\n${passed} passed, ${failed} failed`);
  process.exit(1);
}

const stamp = Date.now();

// 1. Public health and national programs
const diseases = await request('GET', '/public-health/diseases', doctor);
check('public health disease master', diseases.status === 200 && (diseases.json?.data?.length ?? 0) >= 20, `HTTP ${diseases.status}`);
const caseCreate = await request('POST', '/public-health/cases', doctor, {
  patientId,
  diseaseCode: 'DENGUE',
  severity: 'MODERATE',
  notes: `QA dengue ${stamp}`,
});
const caseId = caseCreate.json?.data?.id;
check('report notifiable case', [200, 201].includes(caseCreate.status) && Boolean(caseId) && caseCreate.json?.data?.notificationStatus === 'PENDING', `${caseCreate.status} ${caseCreate.text.slice(0, 120)}`);
const notified = await request('PATCH', `/public-health/cases/${caseId}/notify`, doctor, {
  idspReference: `QA-IDSP-${stamp}`,
  ihihpReference: `QA-IHIH-${stamp}`,
});
check('notify case to IDSP/IHIP', notified.status === 200 && notified.json?.data?.notificationStatus === 'NOTIFIED', `${notified.status}`);
const summary = await request('GET', '/public-health/cases/summary', doctor);
check('public health case summary', summary.status === 200 && (summary.json?.data?.total ?? 0) >= 1, `${summary.status}`);
const outbreak = await request('POST', '/public-health/outbreaks', doctor, {
  diseaseCode: 'DENGUE',
  title: `QA outbreak ${stamp}`,
  area: 'Ward 5',
  casesCount: 3,
});
const outbreakId = outbreak.json?.data?.id;
check('create outbreak alert', [200, 201].includes(outbreak.status) && Boolean(outbreakId), `${outbreak.status}`);
const closeOutbreak = await request('POST', `/public-health/outbreaks/${outbreakId}/close`, doctor);
check('close outbreak alert', closeOutbreak.status === 200 && closeOutbreak.json?.data?.status === 'CLOSED', `${closeOutbreak.status}`);
const programs = await request('GET', '/public-health/programs', doctor);
check('national program master', programs.status === 200 && (programs.json?.data?.length ?? 0) >= 10, `${programs.status}`);
const enrollment = await request('POST', '/public-health/enrollments', admin, {
  patientId,
  programCode: 'NTEP',
  enrollmentNumber: `QA-NTEP-${stamp}`,
  notes: 'QA enrollment',
});
const enrollmentId = enrollment.json?.data?.id;
check('enroll patient in national program', [200, 201].includes(enrollment.status) && Boolean(enrollmentId), `${enrollment.status} ${enrollment.text.slice(0, 120)}`);
const enrollStatus = await request('PATCH', `/public-health/enrollments/${enrollmentId}/status`, admin, { status: 'ON_HOLD' });
check('update program enrollment status', enrollStatus.status === 200 && enrollStatus.json?.data?.status === 'ON_HOLD', `${enrollStatus.status}`);

// 2. India emergency protocols
const protocols = await request('GET', '/emergency/india/protocols', doctor);
check('emergency protocol templates', protocols.status === 200 && (protocols.json?.data?.length ?? 0) >= 13, `HTTP ${protocols.status}`);
const snake = await request('GET', '/emergency/india/protocols/SNAKE_BITE', doctor);
check('snake bite protocol detail', snake.status === 200 && (snake.json?.data?.steps?.length ?? 0) >= 5, `${snake.status}`);
const apply = await request('POST', '/emergency/india/protocols/SNAKE_BITE/apply', doctor, { patientId, notes: `QA protocol ${stamp}` });
const applicationId = apply.json?.data?.id;
check('apply emergency protocol', [200, 201].includes(apply.status) && Boolean(applicationId), `${apply.status} ${apply.text.slice(0, 120)}`);
const step = await request('PATCH', `/emergency/india/applications/${applicationId}/step`, doctor, { step: 1, completed: true });
check('complete protocol step', step.status === 200 && (step.json?.data?.stepsCompleted ?? []).includes(1), `${step.status} ${step.text.slice(0, 120)}`);
const complete = await request('POST', `/emergency/india/applications/${applicationId}/complete`, doctor);
check('complete protocol application', complete.status === 200 && complete.json?.data?.status === 'COMPLETED', `${complete.status}`);

// 3. HR statutory payroll
const payroll = await request('POST', '/hr/statutory/payroll/calculate', hr, {
  periodMonth: 12,
  periodYear: 2026,
  employeeName: `QA Employee ${stamp}`,
  basicInr: 30000,
  daInr: 5000,
  hraInr: 10000,
  allowancesInr: 5000,
  overtimeInr: 0,
  bonusInr: 0,
  pfApplicable: true,
  esiApplicable: false,
  ptState: 'MAHARASHTRA',
});
const payrollId = payroll.json?.data?.id;
check('calculate statutory payroll', [200, 201].includes(payroll.status) && Boolean(payrollId), `${payroll.status} ${payroll.text.slice(0, 120)}`);
check('PF employee computed', Number(payroll.json?.data?.pfEmployeeInr ?? 0) === 4200, `pf=${payroll.json?.data?.pfEmployeeInr}`);
check('net pay computed', Number(payroll.json?.data?.netPayInr ?? 0) > 0 && Number(payroll.json?.data?.netPayInr ?? 0) < Number(payroll.json?.data?.grossInr ?? 0), `net=${payroll.json?.data?.netPayInr}`);
const finalize = await request('POST', `/hr/statutory/payroll/${payrollId}/finalize`, hr);
check('finalize payroll run', finalize.status === 200 && finalize.json?.data?.status === 'FINALIZED', `${finalize.status}`);
const pfReturn = await request('POST', '/hr/statutory/returns/generate', hr, { returnType: 'PF', periodMonth: 12, periodYear: 2026 });
const returnId = pfReturn.json?.data?.id;
check('generate PF statutory return', [200, 201].includes(pfReturn.status) && Boolean(returnId), `${pfReturn.status} ${pfReturn.text.slice(0, 120)}`);
const filed = await request('PATCH', `/hr/statutory/returns/${returnId}/file`, hr, { fileReference: `QA-PF-${stamp}` });
check('file statutory return', filed.status === 200 && filed.json?.data?.status === 'FILED', `${filed.status}`);

// 4. Configuration studio
const templateKey = `QA_FORM_${stamp}`;
const created = await request('POST', '/config-studio/templates', admin, {
  templateKey,
  name: 'QA Form Template',
  category: 'FORM',
  definition: { fields: [{ key: 'patientName', label: 'Patient name', type: 'text' }] },
  description: 'QA template',
});
const templateId = created.json?.data?.id;
check('create config template draft', [200, 201].includes(created.status) && Boolean(templateId) && created.json?.data?.version === 1, `${created.status} ${created.text.slice(0, 120)}`);
const updated = await request('PUT', `/config-studio/templates/${templateId}`, admin, {
  name: 'QA Form Template v1',
  definition: { fields: [{ key: 'patientName', label: 'Patient name', type: 'text' }, { key: 'abha', label: 'ABHA', type: 'text' }] },
});
check('update draft config template', updated.status === 200 && updated.json?.data?.status === 'DRAFT', `${updated.status}`);
const published = await request('POST', `/config-studio/templates/${templateId}/publish`, admin);
check('publish config template', published.status === 200 && published.json?.data?.status === 'PUBLISHED', `${published.status}`);
const cloned = await request('POST', `/config-studio/templates/${templateId}/clone`, admin);
check('clone config template version', [200, 201].includes(cloned.status) && cloned.json?.data?.version === 2 && cloned.json?.data?.status === 'DRAFT', `${cloned.status} ${cloned.text.slice(0, 120)}`);
const history = await request('GET', `/config-studio/templates/${templateKey}/history`, admin);
check('config template history', history.status === 200 && (history.json?.data?.length ?? 0) >= 2, `${history.status}`);
const viewerTemplate = await request('POST', '/config-studio/templates', viewer, { templateKey: `QA_DENY_${stamp}`, name: 'deny', category: 'FORM', definition: {} });
check('viewer config studio write denied', [401, 403].includes(viewerTemplate.status), `${viewerTemplate.status}`);

// 5. Command centre
const overview = await request('GET', '/command-centre/overview', admin);
check('command centre overview', overview.status === 200 && Boolean(overview.json?.data?.generatedAt) && Array.isArray(overview.json?.data?.alerts), `${overview.status} ${overview.text.slice(0, 120)}`);
const alerts = await request('GET', '/command-centre/alerts', admin);
check('command centre alerts', alerts.status === 200 && Array.isArray(alerts.json?.data), `${alerts.status}`);

console.log(`\n${passed} passed, ${failed} failed`);
process.exit(failed === 0 ? 0 : 1);
