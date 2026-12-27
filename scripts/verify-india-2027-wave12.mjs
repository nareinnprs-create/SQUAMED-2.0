#!/usr/bin/env node
// Verifies 2026-12-27 India 2027 wave 16-20 modules (V411-V440).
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
  let response;
  for (let attempt = 0; attempt < 3; attempt += 1) {
    try {
      response = await fetch(`${API}${path}`, {
        method,
        headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
        body: body === undefined ? undefined : JSON.stringify(body),
        signal: AbortSignal.timeout(120_000),
      });
      break;
    } catch (err) {
      if (attempt === 2) throw err;
      await new Promise((resolve) => setTimeout(resolve, 1500));
    }
  }
  const text = await response.text().catch(() => '');
  let json = null;
  try {
    json = text ? JSON.parse(text) : null;
  } catch {
    json = null;
  }
  return { status: response.status, json, text };
}

async function loginSession(username, password = PASSWORD) {
  const response = await request('POST', '/auth/login', null, { username, password });
  return { token: response.json?.data?.accessToken ?? null, userId: response.json?.data?.userId ?? null };
}

let adminSession = await loginSession('hospital.admin@demo.squamed.local');
if (!adminSession.token) adminSession = await loginSession('admin@squamed.local', 'Admin@12345');
const admin = adminSession.token;
const viewerSession = await loginSession('viewer@demo.squamed.local');
const viewer = viewerSession.token;
check('admin login', Boolean(admin));
check('viewer login', Boolean(viewer));
if (!admin || !viewer) {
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
const nowIso = new Date().toISOString();
const futureIso = new Date(stamp + 7 * 86400000).toISOString();
const today = nowIso.slice(0, 10);
const future = futureIso.slice(0, 10);
const actor = adminSession.userId;

async function moduleCheck(module, base, createPath, createBody, patchPath, patchBody, expectedStatus) {
  const c = await request('POST', `${base}${createPath}`, admin, createBody);
  const id = c.json?.data?.id;
  check(`${module} create`, [200, 201].includes(c.status) && Boolean(id), `${c.status} ${c.text.slice(0, 140)}`);
  if (id) {
    const p = await request('PATCH', `${base}${patchPath.replace('{id}', id)}`, admin, patchBody);
    check(`${module} status`, p.status === 200 && (!expectedStatus || p.json?.data?.status === expectedStatus), `${p.status} ${p.text.slice(0, 140)}`);
  } else {
    check(`${module} status`, false, 'create failed');
  }
  const s = await request('GET', `${base}/summary`, admin);
  check(`${module} summary`, s.status === 200 && s.json?.data != null, `${s.status} ${s.text.slice(0, 100)}`);
}

// 1. UX ops
await moduleCheck('ux-ops', '/ux-ops', '/nav-groups', { groupCode: `QA-G-${stamp}`, label: 'QA Group', position: 9 }, '/nav-groups/{id}/status', { status: 'INACTIVE' }, 'INACTIVE');
// 2. Table ops
await moduleCheck('table-ops', '/table-ops', '/views', { userId: actor, tableCode: 'patients', name: 'QA View', filtersJson: '{}', sortJson: '{}', columnsJson: '[]' }, '/views/{id}/status', { status: 'INACTIVE' }, 'INACTIVE');
// 3. Form kit
await moduleCheck('form-kit', '/form-kit', '/drafts', { userId: actor, formCode: `QA-F-${stamp}`, entityRef: `P-${stamp}`, payloadJson: '{}' }, '/drafts/{id}/status', { status: 'SUBMITTED' }, 'SUBMITTED');
// 4. A11y ops
await moduleCheck('a11y-ops', '/a11y-ops', '/preferences', { userId: actor, fontScale: 1.0, highContrast: false, reduceMotion: false, keyboardOnly: false }, '/preferences/{id}/status', { status: 'INACTIVE' }, 'INACTIVE');
// 5. Journeys
await moduleCheck('journeys', '/journeys', '/definitions', { journeyCode: `QA-J-${stamp}`, name: 'QA OPD Journey', journeyType: 'OPD' }, '/definitions/{id}/status', { status: 'ACTIVE' }, 'ACTIVE');
// 6. Front desk
await moduleCheck('frontdesk', '/front-desk', '/sessions', { counterCode: `C-${stamp}`, staffId: actor, openedAt: nowIso }, '/sessions/{id}/status', { status: 'CLOSED' }, 'CLOSED');
// 7. OPD flow
await moduleCheck('opd-flow', '/opd-flow', '/visits', { patientId, doctorId: actor, visitDate: today, tokenNo: `T-${stamp}`, chiefComplaint: 'Fever' }, '/visits/{id}/status', { status: 'COMPLETED' }, 'COMPLETED');
// 8. ED flow
await moduleCheck('ed-flow', '/ed-flow', '/board', { patientId, triageColor: 'YELLOW', cubicleOrBed: `ED-${stamp}`, doctorId: actor, nurseId: actor, arrivedAt: nowIso }, '/board/{id}/status', { status: 'TRIAGED' }, 'TRIAGED');
// 9. IPD flow
await moduleCheck('ipd-flow', '/ipd-flow', '/cases', { patientId, ward: 'QA Ward', bedCode: `B-${stamp}`, doctorId: actor, nurseId: actor, admittedAt: nowIso }, '/cases/{id}/status', { status: 'DISCHARGED' }, 'DISCHARGED');
// 10. OT flow
await moduleCheck('ot-flow', '/ot-flow', '/board', { patientId, theatre: 'OT-1', procedureName: 'Appendectomy', scheduledStart: nowIso }, '/board/{id}/status', { status: 'COMPLETED' }, 'COMPLETED');
// 11. Pharmacy counter
await moduleCheck('pharmacy-counter', '/pharmacy-counter', '/queue', { patientId, prescriptionRef: `RX-${stamp}`, priority: 'NORMAL' }, '/queue/{id}/status', { status: 'CALLED' }, 'CALLED');
// 12. Lab worklist
await moduleCheck('lab-worklist', '/lab-flow', '/rounds', { ward: 'QA Ward', collectorId: actor, roundDate: today }, '/rounds/{id}/status', { status: 'IN_PROGRESS' }, 'IN_PROGRESS');
// 13. Radiology worklist
await moduleCheck('radiology-worklist', '/radiology-flow', '/worklist', { patientId, modality: 'CT', studyType: 'CT Chest', priority: 'ROUTINE', accessionNo: `ACC-${stamp}` }, '/worklist/{id}/status', { status: 'ACQUIRED' }, 'ACQUIRED');
// 14. Billing counter
await moduleCheck('billing-counter', '/billing-counter', '/bills', { patientId, visitRef: `V-${stamp}`, grossInr: 1000, discountInr: 0, netInr: 1000 }, '/bills/{id}/status', { status: 'PAID' }, 'PAID');
// 15. Insurance counter
await moduleCheck('insurance-counter', '/insurance-counter', '/cases', { patientId, payerCode: 'PMJAY', schemePackage: 'QA', estimatedAmountInr: 5000, openedBy: actor, openedAt: nowIso }, '/cases/{id}/status', { status: 'SUBMITTED' }, 'SUBMITTED');
// 16. Setup wizard
await moduleCheck('setup-wizard', '/setup-wizard', '/projects', { projectCode: `QA-P-${stamp}`, name: 'QA Setup', currentStep: 1, startedBy: actor, startedAt: nowIso }, '/projects/{id}/status', { status: 'COMPLETED' }, 'COMPLETED');
// 17. Workflow engine
await moduleCheck('workflow-engine', '/workflow-engine', '/machines', { machineCode: `QA-WF-${stamp}`, name: 'QA Workflow', entityType: 'ORDER' }, '/machines/{id}/status', { status: 'INACTIVE' }, 'INACTIVE');
// 18. Rules engine
await moduleCheck('rules-engine', '/rules-engine', '/sets', { setCode: `QA-RS-${stamp}`, name: 'QA Rules', domain: 'TARIFF' }, '/sets/{id}/status', { status: 'ACTIVE' }, 'ACTIVE');
// 19. Charge engine
await moduleCheck('charge-engine', '/charge-engine', '/event-types', { eventCode: `QA-EV-${stamp}`, name: 'QA Charge', defaultPriceInr: 100, taxPct: 0 }, '/event-types/{id}/status', { status: 'INACTIVE' }, 'INACTIVE');
// 20. RCM engine
await moduleCheck('rcm-engine', '/rcm-engine', '/payer-rule-sets', { payerCode: `QA-PAY-${stamp}`, name: 'QA Payer Rules' }, '/payer-rule-sets/{id}/status', { status: 'ACTIVE' }, 'ACTIVE');
// 21. Inventory engine
await moduleCheck('inventory-engine', '/inventory-engine', '/stock-items', { itemCode: `QA-IT-${stamp}`, itemName: 'Paracetamol', location: 'MAIN', batchNo: `B-${stamp}`, expiryDate: future, quantity: 100, reorderLevel: 10 }, '/stock-items/{id}/status', { status: 'QUARANTINED' }, 'QUARANTINED');
// 22. HITL engine
await moduleCheck('hitl-engine', '/hitl-engine', '/rules', { ruleCode: `QA-HR-${stamp}`, domain: 'CLINICAL', triggerAction: 'NOTE', approverRole: 'CMO', escalationRole: 'CMO', slaMinutes: 60 }, '/rules/{id}/status', { status: 'INACTIVE' }, 'INACTIVE');
// 23. Consent engine
await moduleCheck('consent-engine', '/consent-engine', '/purpose-policies', { purposeCode: `QA-PUR-${stamp}`, name: 'QA Purpose', consentRequired: true, allowedRoles: 'DOCTOR', retentionDays: 365 }, '/purpose-policies/{id}/status', { status: 'INACTIVE' }, 'INACTIVE');
// 24. ABAC engine
await moduleCheck('abac-engine', '/abac-engine', '/policies', { policyCode: `QA-ABAC-${stamp}`, roleCode: 'DOCTOR', resourceType: 'PATIENT', departmentScope: null, locationScope: null, encounterScope: null, action: 'ALLOW' }, '/policies/{id}/status', { status: 'INACTIVE' }, 'INACTIVE');
// 25. Realtime sync
await moduleCheck('realtime-sync', '/realtime-sync', '/ws-tokens', { userId: actor, tokenRef: `TOK-${stamp}`, expiresAt: futureIso }, '/ws-tokens/{id}/status', { status: 'REVOKED' }, 'REVOKED');
// 26. Offline engine
await moduleCheck('offline-engine', '/offline-engine', '/packs', { packCode: `QA-OP-${stamp}`, name: 'QA Ward Pack', department: 'Nursing', scope: 'WARD', version: '1.0' }, '/packs/{id}/status', { status: 'INACTIVE' }, 'INACTIVE');
// 27. Print engine
await moduleCheck('print-engine', '/print-engine', '/templates', { templateCode: `QA-PT-${stamp}`, name: 'QA Invoice', printType: 'INVOICE', paperSize: 'A4', bodyHtml: '<h1>Invoice</h1>' }, '/templates/{id}/status', { status: 'ACTIVE' }, 'ACTIVE');
// 28. Search engine
await moduleCheck('search-engine', '/search-engine', '/index', { entityType: 'PATIENT', entityRef: `P-${stamp}`, title: 'QA Patient', subtitle: 'QA', searchText: 'QA Patient fever', routePath: '/patients', indexedAt: nowIso }, '/index/{id}/status', { status: 'INACTIVE' }, 'INACTIVE');
// 29. Role cockpit
await moduleCheck('role-cockpits', '/role-cockpits', '/definitions', { roleCode: `QA_ROLE_${stamp}`, name: 'QA Doctor Cockpit', subtitle: 'QA', primaryActionLabel: 'New consult', primaryActionRoute: '/opd-flow' }, '/definitions/{id}/status', { status: 'INACTIVE' }, 'INACTIVE');
// 30. Reliability ops
await moduleCheck('reliability-ops', '/reliability-ops', '/slos', { sloCode: `QA-SLO-${stamp}`, name: 'QA API SLO', serviceName: 'api', targetPct: 99.9 }, '/slos/{id}/status', { status: 'INACTIVE' }, 'INACTIVE');
// 31. Content i18n
await moduleCheck('content-i18n', '/content-i18n', '/phrases', { phraseKey: `qa.phrase.${stamp}`, category: 'CONSENT', sourceText: 'QA consent phrase' }, '/phrases/{id}/status', { status: 'INACTIVE' }, 'INACTIVE');
const bundle = await request('GET', '/content-i18n/bundle/hi', admin);
check('content-i18n bundle', bundle.status === 200 && bundle.json?.data != null, `${bundle.status} ${bundle.text.slice(0, 120)}`);

// Engine evaluations
const consentEval = await request('POST', '/consent-engine/evaluate', admin, { patientId, actorId: actor, purposeCode: 'TREATMENT', resourceType: 'PATIENT', hasConsent: true, roleCode: 'DOCTOR' });
check('consent engine evaluate', consentEval.status === 200 && consentEval.json?.data != null, `${consentEval.status} ${consentEval.text.slice(0, 140)}`);
const abacEval = await request('POST', '/abac-engine/evaluate', admin, { userId: actor, roleCode: 'HOSPITAL_ADMIN', resourceType: 'PATIENT', resourceId: patientId, department: 'QA', location: 'MAIN', encounterId: null });
check('abac engine evaluate', abacEval.status === 200 && abacEval.json?.data != null, `${abacEval.status} ${abacEval.text.slice(0, 140)}`);
const wfEval = await request('POST', '/workflow-engine/evaluate', admin, { machineCode: 'QA-WF', entityRef: `E-${stamp}`, fromState: 'A', toState: 'B', actorId: actor, roleScope: 'DOCTOR' });
check('workflow engine evaluate responds', [200, 400, 404].includes(wfEval.status), `${wfEval.status} ${wfEval.text.slice(0, 120)}`);

// Permission scoping
const viewerUx = await request('POST', '/ux-ops/nav-groups', viewer, { groupCode: `DENY-${stamp}`, label: 'denied' });
check('viewer ux-ops write denied', [401, 403].includes(viewerUx.status), `${viewerUx.status}`);
const viewerEngine = await request('POST', '/rules-engine/sets', viewer, { setCode: `DENY-${stamp}`, name: 'denied', domain: 'TARIFF' });
check('viewer rules engine write denied', [401, 403].includes(viewerEngine.status), `${viewerEngine.status}`);

console.log(`\n${passed} passed, ${failed} failed`);
process.exit(failed === 0 ? 0 : 1);
