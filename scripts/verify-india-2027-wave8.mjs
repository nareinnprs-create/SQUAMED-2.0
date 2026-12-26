#!/usr/bin/env node
// Verifies 2026-12-26 India 2027 wave 8 modules end to end (V356-V368).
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
const hospitalId = 'd0000000-0000-4000-8000-000000000001';

async function createCheck(name, path, body) {
  const r = await request('POST', path, admin, body);
  const id = r.json?.data?.id;
  check(name, [200, 201].includes(r.status) && Boolean(id), `${r.status} ${r.text.slice(0, 160)}`);
  return id;
}
async function patchCheck(name, path, body, expectedStatus) {
  const r = await request('PATCH', path, admin, body);
  const ok = r.status === 200 && (!expectedStatus || r.json?.data?.status === expectedStatus);
  check(name, ok, `${r.status} ${r.text.slice(0, 160)}`);
  return r;
}
async function summaryCheck(name, path) {
  const r = await request('GET', path, admin);
  check(name, r.status === 200 && r.json?.data != null, `${r.status} ${r.text.slice(0, 120)}`);
}
async function listCheck(name, path) {
  const r = await request('GET', path, admin);
  check(name, r.status === 200 && Array.isArray(r.json?.data), `${r.status} ${r.text.slice(0, 120)}`);
}

// 1. Terminology & FHIR
const csId = await createCheck('create code system', '/terminology/code-systems', { code: `QA-CS-${stamp}`, name: 'QA Code System', version: '1.0' });
await patchCheck('deprecate code system', `/terminology/code-systems/${csId}/status`, { status: 'DEPRECATED' }, 'DEPRECATED');
const cmId = await createCheck('create concept map', '/terminology/concept-maps', { sourceSystem: 'ICD-10', sourceCode: 'A90', targetSystem: 'ICD-11', targetCode: '1D20', equivalence: 'EQUIVALENT' });
await patchCheck('inactivate concept map', `/terminology/concept-maps/${cmId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const fhirId = await createCheck('create FHIR resource', '/terminology/fhir-resources', { patientId, resourceType: 'Patient', resourceId: `qa-patient-${stamp}`, fhirVersion: 'R4', payload: '{"resourceType":"Patient"}' });
await patchCheck('archive FHIR resource', `/terminology/fhir-resources/${fhirId}/status`, { status: 'ARCHIVED' }, 'ARCHIVED');
const hl7Id = await createCheck('log HL7 message', '/terminology/hl7-messages', { messageType: 'ADT^A01', direction: 'INBOUND', messageControlId: `QA-HL7-${stamp}`, payload: 'MSH|^~\\&|QA' });
await patchCheck('process HL7 message', `/terminology/hl7-messages/${hl7Id}/status`, { status: 'PROCESSED' }, 'PROCESSED');
const dicomId = await createCheck('register DICOM study', '/terminology/dicom-studies', { patientId, studyUid: `1.2.3.${stamp}`, modality: 'CT', accessionNo: `ACC-${stamp}`, pacsUrl: 'https://pacs.local/1' });
await patchCheck('archive DICOM study', `/terminology/dicom-studies/${dicomId}/status`, { status: 'AVAILABLE' }, 'AVAILABLE');
await createCheck('submit IHE document', '/terminology/ihe-documents', { patientId, documentType: 'DISCHARGE_SUMMARY', documentUid: `DOC-${stamp}`, repositoryUrl: 'https://repo.local/1' });
await createCheck('create NAMASTE mapping', '/terminology/namaste-mappings', { diagnosisCode: 'A90', namasteCode: 'NAM-001', description: 'Dengue' });
await listCheck('list code systems', '/terminology/code-systems');
await summaryCheck('terminology summary', '/terminology/summary');

// 2. Adapter hub
const adId = await createCheck('create adapter', '/adapter-hub/adapters', { adapterCode: `ADAPTER_QA_${stamp}`, adapterName: 'QA Adapter', category: 'ABDM', mode: 'SANDBOX', endpointUrl: 'https://sandbox.local', credentialStatus: 'PENDING' });
await patchCheck('activate adapter', `/adapter-hub/adapters/${adId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
await createCheck('record adapter run', '/adapter-hub/runs', { adapterId: adId, direction: 'OUTBOUND', requestRef: `QA-REQ-${stamp}`, status: 'SUCCESS', attempt: 1, latencyMs: 120, ranAt: nowIso });
const dlqId = await createCheck('open DLQ message', '/adapter-hub/dlq', { adapterCode: 'ABDM', payload: '{"qa":true}', errorReason: 'timeout' });
await patchCheck('resolve DLQ message', `/adapter-hub/dlq/${dlqId}/status`, { status: 'RESOLVED' }, 'RESOLVED');
const repId = await createCheck('queue replay job', '/adapter-hub/replays', { dlqMessageId: dlqId, notes: 'QA replay' });
await patchCheck('complete replay job', `/adapter-hub/replays/${repId}/status`, { status: 'COMPLETED', notes: 'QA done' }, 'COMPLETED');
const whId = await createCheck('create webhook', '/adapter-hub/webhooks', { eventType: 'adt.admission_created', callbackUrl: 'https://callback.local/hook', status: 'ACTIVE' });
await patchCheck('pause webhook', `/adapter-hub/webhooks/${whId}/status`, { status: 'PAUSED' }, 'PAUSED');
await createCheck('record webhook delivery', '/adapter-hub/webhook-deliveries', { subscriptionId: whId, eventId: `EV-${stamp}`, status: 'DELIVERED', attempts: 1, deliveredAt: nowIso });
await createCheck('create API client', '/adapter-hub/api-clients', { clientName: 'QA Client', clientId: `QA-CLIENT-${stamp}`, scopes: 'patient:read' });
const certId = await createCheck('create adapter certification', '/adapter-hub/certifications', { adapterCode: 'ABDM', certificationType: 'SANDBOX', certificateRef: `CERT-${stamp}`, validUntil: future });
await patchCheck('certify adapter', `/adapter-hub/certifications/${certId}/status`, { status: 'CERTIFIED', certificateRef: `CERT-${stamp}`, validUntil: future }, 'CERTIFIED');
await summaryCheck('adapter hub summary', '/adapter-hub/summary');

// 3. Data platform plus
await createCheck('create data lineage', '/data-plus/lineage', { sourceEntity: 'clinical.encounter', targetEntity: 'dataplus.population_metric', transformRule: 'aggregate', status: 'ACTIVE' });
const dqRuleId = await createCheck('create DQ rule', '/data-plus/dq-rules', { ruleCode: `QA-DQ-${stamp}`, dataset: 'patients', ruleSql: 'not null check', severity: 'HIGH' });
const dqPatch = await request('PATCH', `/data-plus/dq-rules/${dqRuleId}/status`, admin, { status: 'INACTIVE', active: false });
check('inactivate DQ rule', dqPatch.status === 200 && dqPatch.json?.data?.active === false, `${dqPatch.status} ${dqPatch.text.slice(0, 140)}`);
await createCheck('record DQ run', '/data-plus/dq-runs', { ruleId: dqRuleId, dataset: 'patients', passedRows: 100, failedRows: 2, status: 'WARN', ranAt: nowIso });
const metricId = await createCheck('create population metric', '/data-plus/population-metrics', { metricCode: `QA-POP-${stamp}`, district: 'Pune', period: '2026-12', value: 120, unit: 'cases' });
await patchCheck('publish population metric', `/data-plus/population-metrics/${metricId}/status`, { status: 'PUBLISHED' }, 'PUBLISHED');
const resId = await createCheck('create research extract', '/data-plus/research-extracts', { studyCode: `QA-STUDY-${stamp}`, title: 'QA Study', consentRequired: true, deidentified: true });
await patchCheck('approve research extract', `/data-plus/research-extracts/${resId}/status`, { status: 'APPROVED' }, 'APPROVED');
const rexId = await createCheck('create registry export', '/data-plus/registry-exports', { registryCode: 'HBCR', period: '2026-12', rowCount: 12 });
await patchCheck('submit registry export', `/data-plus/registry-exports/${rexId}/status`, { status: 'SUBMITTED' }, 'SUBMITTED');
const empiId = await createCheck('create EMPI candidate', '/data-plus/empi-candidates', { leftPatientId: patientId, rightPatientId: patientId, matchScore: 0.98 });
await patchCheck('match EMPI candidate', `/data-plus/empi-candidates/${empiId}/status`, { status: 'MATCHED' }, 'MATCHED');
await createCheck('run tenant isolation check', '/data-plus/tenant-checks', { checkName: `QA-TENANT-${stamp}`, result: 'PASS', details: 'No leakage' });
await summaryCheck('data plus summary', '/data-plus/summary');

// 4. Enterprise plus
const ssId = await createCheck('create shared service', '/enterprise-plus/shared-services', { hospitalId, serviceCode: `QA-SS-${stamp}`, serviceName: 'Central Lab', ownerDepartment: 'Laboratory' });
await patchCheck('inactivate shared service', `/enterprise-plus/shared-services/${ssId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const trId = await createCheck('create inter-branch transfer', '/enterprise-plus/inter-branch-transfers', { fromHospitalId: hospitalId, toHospitalId: 'd0000000-0000-4000-8000-000000000002', itemName: 'Paracetamol', quantity: 100, valueInr: 5000 });
await patchCheck('complete inter-branch transfer', `/enterprise-plus/inter-branch-transfers/${trId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
const tpId = await createCheck('create transfer pricing', '/enterprise-plus/transfer-pricing', { serviceCode: 'LAB', pricingMethod: 'COST_PLUS', ratePct: 10 });
await patchCheck('retire transfer pricing', `/enterprise-plus/transfer-pricing/${tpId}/status`, { status: 'RETIRED' }, 'RETIRED');
const ssoId = await createCheck('create SSO config', '/enterprise-plus/sso-configs', { providerName: 'QA IdP', protocol: 'OIDC', entityId: `qa-${stamp}`, metadataUrl: 'https://idp.local/.well-known' });
await patchCheck('activate SSO config', `/enterprise-plus/sso-configs/${ssoId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
await createCheck('record SCIM sync', '/enterprise-plus/scim-syncs', { providerName: 'QA IdP', usersSynced: 50, groupsSynced: 5, status: 'SUCCESS' });
const mfaId = await createCheck('create MFA policy', '/enterprise-plus/mfa-policies', { roleCode: 'DOCTOR', mfaRequired: true, methods: 'TOTP' });
await patchCheck('activate MFA policy', `/enterprise-plus/mfa-policies/${mfaId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const pamId = await createCheck('start PAM session', '/enterprise-plus/pam-sessions', { userId: actor, resourceName: 'prod-db', reason: 'QA break-glass', approvedBy: actor });
await patchCheck('end PAM session', `/enterprise-plus/pam-sessions/${pamId}/status`, { status: 'ENDED' }, 'ENDED');
const rrId = await createCheck('create release ring', '/enterprise-plus/release-rings', { ringName: 'QA Ring', version: '1.0.0' });
await patchCheck('complete release ring', `/enterprise-plus/release-rings/${rrId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
const driftId = await createCheck('detect config drift', '/enterprise-plus/config-drift', { configKey: `qa.key.${stamp}`, expectedValue: 'A', actualValue: 'B' });
await patchCheck('resolve config drift', `/enterprise-plus/config-drift/${driftId}/status`, { status: 'RESOLVED' }, 'RESOLVED');
await createCheck('record benchmark', '/enterprise-plus/benchmarks', { metricCode: 'ALOS', hospitalId, period: '2026-12', value: 4.2, percentile: 75 });
const frId = await createCheck('create franchise billing', '/enterprise-plus/franchise-billing', { franchiseName: 'QA Franchise', hospitalId, feePct: 5, period: '2026-12', amountInr: 100000 });
await patchCheck('approve franchise billing', `/enterprise-plus/franchise-billing/${frId}/status`, { status: 'APPROVED' }, 'APPROVED');
await summaryCheck('enterprise plus summary', '/enterprise-plus/summary');

// 5. Security plus
const ztId = await createCheck('create zero trust policy', '/security-plus/zero-trust', { policyName: `QA ZT ${stamp}`, scope: 'ALL' });
await patchCheck('activate zero trust policy', `/security-plus/zero-trust/${ztId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const siemId = await createCheck('record SIEM event', '/security-plus/siem-events', { source: 'auth', severity: 'HIGH', eventType: 'FAILED_LOGIN', occurredAt: nowIso });
await patchCheck('triage SIEM event', `/security-plus/siem-events/${siemId}/status`, { status: 'TRIAGED' }, 'TRIAGED');
const socId = await createCheck('open SOC incident', '/security-plus/soc-incidents', { title: 'QA SOC incident', severity: 'HIGH', assignedTo: actor, openedAt: nowIso });
await patchCheck('contain SOC incident', `/security-plus/soc-incidents/${socId}/status`, { status: 'CONTAINED', assignedTo: actor }, 'CONTAINED');
const wafId = await createCheck('create WAF rule', '/security-plus/waf-rules', { ruleName: `QA-WAF-${stamp}`, pattern: 'sqli', action: 'BLOCK' });
await patchCheck('pause WAF rule', `/security-plus/waf-rules/${wafId}/status`, { status: 'PAUSED' }, 'PAUSED');
const pamcId = await createCheck('create PAM credential', '/security-plus/pam-credentials', { credentialName: `QA-DB-${stamp}`, vaultRef: 'vault://qa', rotationDue: future });
await patchCheck('mark PAM rotation due', `/security-plus/pam-credentials/${pamcId}/status`, { status: 'ROTATION_DUE', rotationDue: future }, 'ROTATION_DUE');
const bkId = await createCheck('record immutable backup', '/security-plus/backups', { backupRef: `QA-BK-${stamp}`, backupType: 'FULL', immutabilityUntil: futureIso, status: 'COMPLETED', completedAt: nowIso });
await patchCheck('mark backup failed', `/security-plus/backups/${bkId}/status`, { status: 'FAILED' }, 'FAILED');
const rdId = await createCheck('create restore drill', '/security-plus/restore-drills', { backupId: bkId, rpoMinutes: 5, rtoMinutes: 60, executedAt: nowIso, evidenceRef: `EV-${stamp}` });
await patchCheck('complete restore drill', `/security-plus/restore-drills/${rdId}/status`, { status: 'COMPLETED', rpoMinutes: 5, rtoMinutes: 60, executedAt: nowIso, evidenceRef: `EV-${stamp}` }, 'COMPLETED');
const ltId = await createCheck('create load test', '/security-plus/load-tests', { scenario: 'OPD peak', virtualUsers: 1000, executedAt: nowIso });
await patchCheck('pass load test', `/security-plus/load-tests/${ltId}/status`, { status: 'PASSED', p95Ms: 450, errorPct: 0.1, executedAt: nowIso }, 'PASSED');
const chId = await createCheck('create chaos experiment', '/security-plus/chaos', { experimentName: 'DB failover', targetComponent: 'postgres' });
await patchCheck('complete chaos experiment', `/security-plus/chaos/${chId}/status`, { status: 'COMPLETED', result: 'PASS', executedAt: nowIso }, 'COMPLETED');
const irId = await createCheck('open incident response', '/security-plus/incident-response', { incidentType: 'DATA_BREACH', severity: 'HIGH', notifiedAt: nowIso });
await patchCheck('contain incident response', `/security-plus/incident-response/${irId}/status`, { status: 'CONTAINED', notifiedAt: nowIso }, 'CONTAINED');
const bnId = await createCheck('create breach notification', '/security-plus/breach-notifications', { caseId: irId, authority: 'DPB', notifiedAt: nowIso });
await patchCheck('notify breach', `/security-plus/breach-notifications/${bnId}/status`, { status: 'NOTIFIED', authority: 'DPB', notifiedAt: nowIso }, 'NOTIFIED');
const vaptId = await createCheck('create VAPT engagement', '/security-plus/vapt', { vendorName: 'QA Security', scope: 'Web+API', completedAt: nowIso, reportRef: `VAPT-${stamp}` });
await patchCheck('complete VAPT engagement', `/security-plus/vapt/${vaptId}/status`, { status: 'COMPLETED', reportRef: `VAPT-${stamp}`, completedAt: nowIso }, 'COMPLETED');
await createCheck('record SBOM component', '/security-plus/sbom', { componentName: 'spring-boot', version: '3.4.0', license: 'Apache-2.0' });
const kcId = await createCheck('create key custody record', '/security-plus/key-custody', { keyAlias: `qa-key-${stamp}`, custodian: 'QA DPO', rotationDue: future });
await patchCheck('rotate key custody', `/security-plus/key-custody/${kcId}/status`, { status: 'ROTATED', rotationDue: future }, 'ROTATED');
await summaryCheck('security plus summary', '/security-plus/summary');

// 6. AI 2027
const ambId = await createCheck('start ambient session', '/ai-2027/ambient-sessions', { patientId, languageCode: 'hi', transcript: 'Patient has fever' });
await patchCheck('attest ambient session', `/ai-2027/ambient-sessions/${ambId}/status`, { status: 'ATTESTED', clinicianAttested: true, attestedBy: actor }, 'ATTESTED');
await createCheck('ask copilot query', '/ai-2027/copilot-queries', { patientId, question: 'Latest Hb?' });
const hoId = await createCheck('create handover summary', '/ai-2027/handover-summaries', { patientId, ward: 'ICU', shift: 'NIGHT', summary: 'Stable' });
await patchCheck('approve handover summary', `/ai-2027/handover-summaries/${hoId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
const triId = await createCheck('create triage prediction', '/ai-2027/triage-predictions', { patientId, inputSummary: 'Chest pain, BP 90/60' });
await patchCheck('accept triage prediction', `/ai-2027/triage-predictions/${triId}/status`, { status: 'ACCEPTED', reviewedBy: actor }, 'ACCEPTED');
const sepId = await createCheck('compute sepsis score', '/ai-2027/sepsis-scores', { patientId, score: 8.5 });
await patchCheck('escalate sepsis score', `/ai-2027/sepsis-scores/${sepId}/status`, { status: 'ESCALATED', reviewedBy: actor }, 'ESCALATED');
const letId = await createCheck('create discharge letter draft', '/ai-2027/letter-drafts', { patientId, letterType: 'DISCHARGE', languageCode: 'hi', content: 'Draft discharge' });
await patchCheck('approve discharge letter', `/ai-2027/letter-drafts/${letId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
const engId = await createCheck('queue engagement run', '/ai-2027/engagement-runs', { patientId, campaignType: 'APPOINTMENT_REMINDER', channel: 'WHATSAPP', languageCode: 'hi' });
await patchCheck('send engagement run', `/ai-2027/engagement-runs/${engId}/status`, { status: 'SENT' }, 'SENT');
const tmId = await createCheck('suggest trial match', '/ai-2027/trial-matches', { patientId, trialCode: 'QA-TRIAL-1', criteriaSummary: 'Eligible', matchScore: 0.9 });
await patchCheck('enroll trial match', `/ai-2027/trial-matches/${tmId}/status`, { status: 'ENROLLED', reviewedBy: actor }, 'ENROLLED');
const imgId = await createCheck('queue imaging AI route', '/ai-2027/imaging-routes', { patientId, studyUid: `1.2.3.${stamp}`, priority: 'STAT', modelCode: 'STROKE' });
await patchCheck('route imaging AI', `/ai-2027/imaging-routes/${imgId}/status`, { status: 'ROUTED' }, 'ROUTED');
await summaryCheck('AI 2027 summary', '/ai-2027/summary');

// 7. AI flows
const dpId = await createCheck('create deployment profile', '/ai-flow/deployment-profiles', { profileName: `QA OnPrem ${stamp}`, deploymentMode: 'ON_PREM', region: 'IN', modelEndpoint: 'https://llm.local' });
await patchCheck('activate deployment profile', `/ai-flow/deployment-profiles/${dpId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const redId = await createCheck('create redaction rule', '/ai-flow/redaction-rules', { entityType: 'AADHAAR', action: 'MASK', active: true });
const redPatch = await request('PATCH', `/ai-flow/redaction-rules/${redId}/status`, admin, { status: 'INACTIVE' });
check('inactivate redaction rule', redPatch.status === 200 && redPatch.json?.data?.active === false, `${redPatch.status} ${redPatch.text.slice(0, 140)}`);
const crId = await createCheck('create consent routing rule', '/ai-flow/consent-routing', { purpose: 'TREATMENT', consentRequired: true, routingScope: 'INDIA' });
await patchCheck('inactivate consent routing rule', `/ai-flow/consent-routing/${crId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
await createCheck('record validation run', '/ai-flow/validation-runs', { modelCode: 'QA-MODEL', datasetRef: 'QA-DS', metric: 'ACCURACY', score: 0.92, threshold: 0.85, ranAt: nowIso });
const wfId = await createCheck('create agentic workflow', '/ai-flow/workflows', { workflowCode: `QA-WF-${stamp}`, name: 'QA Workflow', triggerType: 'EVENT' });
await patchCheck('activate agentic workflow', `/ai-flow/workflows/${wfId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const runId = await createCheck('start workflow run', '/ai-flow/workflow-runs', { workflowId: wfId });
const stepId = await createCheck('create workflow step', '/ai-flow/workflow-steps', { workflowRunId: runId, stepOrder: 1, stepName: 'Draft', requiresApproval: true });
await patchCheck('approve workflow step', `/ai-flow/workflow-steps/${stepId}/status`, { status: 'APPROVED', output: 'ok' }, 'APPROVED');
await patchCheck('complete workflow run', `/ai-flow/workflow-runs/${runId}/status`, { status: 'COMPLETED', outcome: 'done' }, 'COMPLETED');
const cpId = await createCheck('create rollback checkpoint', '/ai-flow/rollback-checkpoints', { workflowRunId: runId, checkpointRef: `CP-${stamp}` });
await patchCheck('rollback checkpoint', `/ai-flow/rollback-checkpoints/${cpId}/status`, { status: 'ROLLED_BACK' }, 'ROLLED_BACK');
const gateId = await createCheck('create approval gate', '/ai-flow/approval-gates', { workflowId: wfId, gateName: 'CMO review', approverRole: 'CMO' });
await patchCheck('activate approval gate', `/ai-flow/approval-gates/${gateId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
await summaryCheck('AI flow summary', '/ai-flow/summary');

// 8. Config plus
const formId = await createCheck('create form definition', '/config-plus/forms', { formCode: `QA-FORM-${stamp}`, name: 'QA Form', schemaJson: '{}' });
await patchCheck('activate form definition', `/config-plus/forms/${formId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const ruleId = await createCheck('create rule definition', '/config-plus/rules', { ruleCode: `QA-RULE-${stamp}`, name: 'QA Rule', expression: 'x > 1' });
await patchCheck('activate rule definition', `/config-plus/rules/${ruleId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const ptId = await createCheck('create print template', '/config-plus/print-templates', { templateCode: `QA-PT-${stamp}`, name: 'QA Print', format: 'HTML' });
await patchCheck('activate print template', `/config-plus/print-templates/${ptId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const wfdId = await createCheck('create config workflow', '/config-plus/workflows', { workflowCode: `QA-CWF-${stamp}`, name: 'QA Config WF', states: 'DRAFT,ACTIVE' });
await patchCheck('activate config workflow', `/config-plus/workflows/${wfdId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const cvId = await createCheck('create config version', '/config-plus/config-versions', { configType: 'FORM', configCode: 'QA-FORM', version: 1 });
await patchCheck('publish config version', `/config-plus/config-versions/${cvId}/status`, { status: 'PUBLISHED' }, 'PUBLISHED');
const sopId = await createCheck('create SOP mapping', '/config-plus/sop-mappings', { sopCode: `QA-SOP-${stamp}`, processName: 'ED Triage', moduleCode: 'emergency-ops', owner: 'QA Lead' });
await patchCheck('approve SOP mapping', `/config-plus/sop-mappings/${sopId}/status`, { status: 'APPROVED' }, 'APPROVED');
const courseId = await createCheck('create training course', '/config-plus/training-courses', { courseCode: `QA-TRN-${stamp}`, title: 'ED Training', roleCode: 'NURSE' });
await patchCheck('activate training course', `/config-plus/training-courses/${courseId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const taId = await createCheck('assign training', '/config-plus/training-assignments', { courseId, staffName: 'QA Nurse', scorePct: 90 });
await patchCheck('complete training assignment', `/config-plus/training-assignments/${taId}/status`, { status: 'COMPLETED', scorePct: 90 }, 'COMPLETED');
const suId = await createCheck('create super user', '/config-plus/super-users', { staffName: 'QA Nurse', roleCode: 'NURSE' });
await patchCheck('certify super user', `/config-plus/super-users/${suId}/status`, { status: 'CERTIFIED' }, 'CERTIFIED');
const cutId = await createCheck('create cutover plan', '/config-plus/cutover-plans', { planName: `QA Cutover ${stamp}`, goLiveDate: future });
await patchCheck('approve cutover plan', `/config-plus/cutover-plans/${cutId}/status`, { status: 'APPROVED' }, 'APPROVED');
const ctId = await createCheck('create cutover task', '/config-plus/cutover-tasks', { cutoverPlanId: cutId, taskName: 'Master data load', owner: 'QA Lead', dueDate: future });
await patchCheck('complete cutover task', `/config-plus/cutover-tasks/${ctId}/status`, { status: 'DONE' }, 'DONE');
const hcId = await createCheck('open hypercare ticket', '/config-plus/hypercare', { title: 'QA hypercare issue', severity: 'HIGH' });
await patchCheck('resolve hypercare ticket', `/config-plus/hypercare/${hcId}/status`, { status: 'RESOLVED' }, 'RESOLVED');
const rnId = await createCheck('create release note', '/config-plus/release-notes', { version: '2027.1', title: 'QA Release', body: 'Notes' });
await patchCheck('publish release note', `/config-plus/release-notes/${rnId}/status`, { status: 'PUBLISHED' }, 'PUBLISHED');
const haId = await createCheck('create help article', '/config-plus/help-articles', { slug: `qa-help-${stamp}`, title: 'How to triage', body: 'Steps', languageCode: 'en' });
await patchCheck('unpublish help article', `/config-plus/help-articles/${haId}/status`, { status: 'DRAFT' }, 'DRAFT');
const slaId = await createCheck('open SLA ticket', '/config-plus/sla-tickets', { ticketNo: `QA-SLA-${stamp}`, subject: 'Slow report', priority: 'HIGH', slaHours: 24, dueAt: futureIso });
await patchCheck('resolve SLA ticket', `/config-plus/sla-tickets/${slaId}/status`, { status: 'RESOLVED' }, 'RESOLVED');
const extId = await createCheck('create marketplace extension', '/config-plus/extensions', { extensionCode: `QA-EXT-${stamp}`, name: 'QA Extension', category: 'ANALYTICS' });
await patchCheck('publish extension', `/config-plus/extensions/${extId}/status`, { status: 'PUBLISHED' }, 'PUBLISHED');
await createCheck('record ROI metric', '/config-plus/roi-metrics', { metricCode: 'ALOS_REDUCTION', baselineValue: 5, currentValue: 4.2, period: '2026-12' });
const pcId = await createCheck('create pilot criterion', '/config-plus/pilot-criteria', { criterion: 'Triage time < 10 min', targetValue: '10', actualValue: '8' });
await patchCheck('meet pilot criterion', `/config-plus/pilot-criteria/${pcId}/status`, { status: 'MET', actualValue: '8' }, 'MET');
await summaryCheck('config plus summary', '/config-plus/summary');

// 9. Compliance plus
const nabId = await createCheck('create NABH evidence pack', '/compliance-plus/nabh-evidence', { standardCode: 'NABH-5', chapter: 'COP', period: '2026-12', evidenceRef: `EV-${stamp}` });
await patchCheck('submit NABH evidence pack', `/compliance-plus/nabh-evidence/${nabId}/status`, { status: 'SUBMITTED', evidenceRef: `EV-${stamp}` }, 'SUBMITTED');
const calId = await createCheck('create compliance calendar item', '/compliance-plus/calendar', { complianceCode: `QA-COMP-${stamp}`, title: 'Fire NOC renewal', dueDate: future, owner: 'QA Lead' });
await patchCheck('complete compliance calendar item', `/compliance-plus/calendar/${calId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
const mmId = await createCheck('create M&M case', '/compliance-plus/mm-cases', { patientId, caseDate: today, diagnosis: 'Sepsis', discussionSummary: 'Reviewed', actionItems: 'Protocol update' });
await patchCheck('close M&M case', `/compliance-plus/mm-cases/${mmId}/status`, { status: 'CLOSED', discussionSummary: 'Reviewed', actionItems: 'Protocol update' }, 'CLOSED');
await createCheck('record outcome registry entry', '/compliance-plus/outcome-registry', { registryCode: 'STEMI', patientId, procedureOrCondition: 'Primary PCI', outcome: 'Survived', recordedAt: nowIso });
const pvId = await createCheck('report PV adverse event', '/compliance-plus/pv-events', { patientId, drugOrDevice: 'Paracetamol', eventType: 'ADR', severity: 'SERIOUS', description: 'Rash' });
await patchCheck('submit PV event', `/compliance-plus/pv-events/${pvId}/status`, { status: 'SUBMITTED', reportedToAuthority: true }, 'SUBMITTED');
const rvId = await createCheck('create regulatory rule version', '/compliance-plus/rule-versions', { ruleCode: `QA-REG-${stamp}`, title: 'QA Rule', effectiveFrom: today, effectiveTo: future });
await patchCheck('supersede regulatory rule', `/compliance-plus/rule-versions/${rvId}/status`, { status: 'SUPERSEDED', effectiveTo: future }, 'SUPERSEDED');
const alId = await createCheck('create regulatory alert', '/compliance-plus/alerts', { ruleCode: 'QA-REG', title: 'New rule alert', impactAssessment: 'Low' });
await patchCheck('acknowledge regulatory alert', `/compliance-plus/alerts/${alId}/status`, { status: 'ACKNOWLEDGED', impactAssessment: 'Low' }, 'ACKNOWLEDGED');
const subId = await createCheck('create statutory submission', '/compliance-plus/statutory-submissions', { submissionType: 'BMW', period: '2026-12', referenceNo: `SUB-${stamp}` });
await patchCheck('submit statutory submission', `/compliance-plus/statutory-submissions/${subId}/status`, { status: 'SUBMITTED', referenceNo: `SUB-${stamp}` }, 'SUBMITTED');
const pfId = await createCheck('create PCPNDT form', '/compliance-plus/pcpndt-forms', { patientId, formType: 'F', registrationNo: `PCP-${stamp}` });
await patchCheck('submit PCPNDT form', `/compliance-plus/pcpndt-forms/${pfId}/status`, { status: 'SUBMITTED', registrationNo: `PCP-${stamp}` }, 'SUBMITTED');
const mtpId = await createCheck('create MTP record', '/compliance-plus/mtp-records', { patientId, gestationWeeks: 8, approvalRef: `MTP-${stamp}` });
await patchCheck('approve MTP record', `/compliance-plus/mtp-records/${mtpId}/status`, { status: 'APPROVED', approvalRef: `MTP-${stamp}` }, 'APPROVED');
const bdId = await createCheck('create birth-death report', '/compliance-plus/birth-death-reports', { patientId, reportType: 'BIRTH', municipalRef: `MUN-${stamp}` });
await patchCheck('report birth-death', `/compliance-plus/birth-death-reports/${bdId}/status`, { status: 'REPORTED', municipalRef: `MUN-${stamp}` }, 'REPORTED');
const ieId = await createCheck('create inspection evidence', '/compliance-plus/inspection-evidence', { licenceType: 'CLINICAL_ESTABLISHMENT', evidenceRef: `LIC-${stamp}`, validUntil: future });
await patchCheck('expire inspection evidence', `/compliance-plus/inspection-evidence/${ieId}/status`, { status: 'EXPIRED', evidenceRef: `LIC-${stamp}`, validUntil: future }, 'EXPIRED');
await summaryCheck('compliance plus summary', '/compliance-plus/summary');

// 10. Blood bank plus
const campId = await createCheck('create donor camp', '/blood-bank-plus/camps', { campName: `QA Camp ${stamp}`, location: 'Pune', campDate: today, organizer: 'QA NGO', targetUnits: 50 });
await patchCheck('activate donor camp', `/blood-bank-plus/camps/${campId}/status`, { status: 'ACTIVE', collectedUnits: 0 }, 'ACTIVE');
const apptId = await createCheck('book donor appointment', '/blood-bank-plus/donor-appointments', { campId, donorName: 'QA Donor', bloodGroup: 'O+', phone: '9999999999', appointmentAt: nowIso });
await patchCheck('mark donor donated', `/blood-bank-plus/donor-appointments/${apptId}/status`, { status: 'DONATED' }, 'DONATED');
const compId = await createCheck('register blood component', '/blood-bank-plus/components', { componentCode: `QA-COMP-${stamp}`, bloodGroup: 'O+', componentType: 'PRBC', expiryDate: future, storageLocation: 'Fridge-1' });
const natId = await createCheck('create NAT test', '/blood-bank-plus/nat-tests', { componentId: compId, testType: 'HIV', result: 'NON_REACTIVE', status: 'PENDING' });
await patchCheck('complete NAT test', `/blood-bank-plus/nat-tests/${natId}/status`, { status: 'NON_REACTIVE', result: 'NON_REACTIVE', testedAt: nowIso }, 'NON_REACTIVE');
const xmId = await createCheck('create crossmatch', '/blood-bank-plus/crossmatches', { patientId, componentId: compId, compatibility: 'COMPATIBLE', status: 'PENDING', performedBy: actor, performedAt: nowIso });
await patchCheck('complete crossmatch', `/blood-bank-plus/crossmatches/${xmId}/status`, { status: 'COMPATIBLE', compatibility: 'COMPATIBLE', performedBy: actor, performedAt: nowIso }, 'COMPATIBLE');
const issueId = await createCheck('issue blood component', '/blood-bank-plus/issues', { patientId, componentId: compId, crossmatchId: xmId, issuedBy: actor, issuedAt: nowIso });
await patchCheck('transfuse blood', `/blood-bank-plus/issues/${issueId}/status`, { status: 'TRANSFUSED' }, 'TRANSFUSED');
const retId = await createCheck('request blood return', '/blood-bank-plus/returns', { issueId, reason: 'Unused', receivedAt: nowIso });
await patchCheck('accept blood return', `/blood-bank-plus/returns/${retId}/status`, { status: 'ACCEPTED', receivedAt: nowIso }, 'ACCEPTED');
const reactId = await createCheck('report transfusion reaction', '/blood-bank-plus/reactions', { patientId, issueId, reactionType: 'FEBRILE', severity: 'MINOR', description: 'Fever' });
await patchCheck('close transfusion reaction', `/blood-bank-plus/reactions/${reactId}/status`, { status: 'CLOSED', reviewedBy: actor, description: 'Resolved' }, 'CLOSED');
const hvId = await createCheck('create hemovigilance report', '/blood-bank-plus/hemovigilance', { reactionId: reactId, authorityRef: `HV-${stamp}` });
await patchCheck('submit hemovigilance report', `/blood-bank-plus/hemovigilance/${hvId}/status`, { status: 'SUBMITTED', authorityRef: `HV-${stamp}`, submittedAt: nowIso }, 'SUBMITTED');
const erId = await createCheck('create e-RaktKosh submission', '/blood-bank-plus/eraktkosh', { submissionType: 'MONTHLY', period: '2026-12', unitsCount: 50 });
await patchCheck('submit e-RaktKosh', `/blood-bank-plus/eraktkosh/${erId}/status`, { status: 'SUBMITTED', submittedAt: nowIso }, 'SUBMITTED');
const licId = await createCheck('create blood bank licence', '/blood-bank-plus/licence-register', { licenceNo: `BB-LIC-${stamp}`, validUntil: future });
await patchCheck('expire blood bank licence', `/blood-bank-plus/licence-register/${licId}/status`, { status: 'EXPIRED', validUntil: future }, 'EXPIRED');
await summaryCheck('blood bank plus summary', '/blood-bank-plus/summary');

// 11. Maternal child
const hrId = await createCheck('create high-risk pregnancy', '/maternal-child/high-risk', { patientId, gravida: 2, para: 1, riskFactors: 'Hypertension', riskLevel: 'HIGH', edd: future });
await patchCheck('deliver high-risk pregnancy', `/maternal-child/high-risk/${hrId}/status`, { status: 'DELIVERED' }, 'DELIVERED');
const pgId = await createCheck('record partogram', '/maternal-child/partograms', { patientId, cervicalDilationCm: 6.5, fetalHeartRate: 140, contractions: '3/10', recordedAt: nowIso });
await patchCheck('review partogram', `/maternal-child/partograms/${pgId}/status`, { status: 'REVIEWED' }, 'REVIEWED');
const ctgId = await createCheck('record CTG', '/maternal-child/ctg', { patientId, traceSummary: 'Reassuring', category: 'CATEGORY_I', recordedAt: nowIso });
await patchCheck('review CTG', `/maternal-child/ctg/${ctgId}/status`, { status: 'REVIEWED' }, 'REVIEWED');
const delId = await createCheck('record delivery', '/maternal-child/deliveries', { patientId, deliveryType: 'NORMAL', outcome: 'Live birth', babySex: 'F', birthWeightG: 3000, deliveredAt: nowIso });
await patchCheck('refer delivery', `/maternal-child/deliveries/${delId}/status`, { status: 'REFERRED' }, 'REFERRED');
const mtpId2 = await createCheck('create maternal MTP case', '/maternal-child/mtp', { patientId, gestationWeeks: 7, approvalRef: `MTP-${stamp}` });
await patchCheck('approve maternal MTP', `/maternal-child/mtp/${mtpId2}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
const pcpId = await createCheck('create maternal PCPNDT form', '/maternal-child/pcpndt-forms', { patientId, formType: 'F', registrationNo: `MPCP-${stamp}` });
await patchCheck('submit maternal PCPNDT form', `/maternal-child/pcpndt-forms/${pcpId}/status`, { status: 'SUBMITTED' }, 'SUBMITTED');
const nicuId = await createCheck('admit NICU baby', '/maternal-child/nicu', { patientId, babyName: 'Baby QA', birthWeightG: 1800, gestationWeeks: 34, nicuLevel: 'SNCU', admittedAt: nowIso });
await patchCheck('discharge NICU baby', `/maternal-child/nicu/${nicuId}/status`, { status: 'DISCHARGED', dischargedAt: nowIso }, 'DISCHARGED');
const kmcId = await createCheck('record KMC', '/maternal-child/kmc', { patientId, motherName: 'QA Mother', hoursPerDay: 8.5, recordedAt: nowIso });
await patchCheck('complete KMC', `/maternal-child/kmc/${kmcId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
const mcpId = await createCheck('create MCP card entry', '/maternal-child/mcp-cards', { patientId, milestone: 'ANC-1', dueDate: future, completed: false });
await patchCheck('complete MCP card entry', `/maternal-child/mcp-cards/${mcpId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
const rtId = await createCheck('request referral transport', '/maternal-child/referral-transport', { patientId, fromFacility: 'QA PHC', toFacility: 'QA Hospital', reason: 'Obstetric emergency' });
await patchCheck('dispatch referral transport', `/maternal-child/referral-transport/${rtId}/status`, { status: 'DISPATCHED', dispatchedAt: nowIso }, 'DISPATCHED');
const imId = await createCheck('record IMNCI assessment', '/maternal-child/imnci', { patientId, ageMonths: 18, dangerSigns: 'None', classification: 'No pneumonia', assessedAt: nowIso });
await patchCheck('refer IMNCI', `/maternal-child/imnci/${imId}/status`, { status: 'REFERRED' }, 'REFERRED');
const malId = await createCheck('enroll malnutrition', '/maternal-child/malnutrition', { patientId, weightForHeight: '-3SD', grade: 'SAM' });
await patchCheck('follow up malnutrition', `/maternal-child/malnutrition/${malId}/status`, { status: 'FOLLOW_UP' }, 'FOLLOW_UP');
const uipId = await createCheck('record UIP immunization', '/maternal-child/uip', { patientId, vaccineCode: 'OPV', doseNumber: 1, aefi: false, administeredAt: nowIso });
await patchCheck('administer UIP dose', `/maternal-child/uip/${uipId}/status`, { status: 'ADMINISTERED', administeredAt: nowIso }, 'ADMINISTERED');
const grId = await createCheck('record growth chart', '/maternal-child/growth', { patientId, ageMonths: 12, weightKg: 9.5, heightCm: 75, recordedAt: nowIso });
await patchCheck('review growth chart', `/maternal-child/growth/${grId}/status`, { status: 'RECORDED' }, 'RECORDED');
const pdId = await createCheck('check paediatric dose', '/maternal-child/paediatric-dose', { patientId, drugName: 'Paracetamol', weightKg: 10, calculatedDose: '150mg', checkedAt: nowIso });
await patchCheck('override paediatric dose', `/maternal-child/paediatric-dose/${pdId}/status`, { status: 'OVERRIDDEN' }, 'OVERRIDDEN');
await summaryCheck('maternal child summary', '/maternal-child/summary');

// 12. National programs plus
const hivId = await createCheck('record HIV ICTC test', '/programs-plus/hiv-ictc', { patientId, testType: 'HIV', result: 'NON_REACTIVE', testedAt: nowIso });
await patchCheck('close HIV ICTC test', `/programs-plus/hiv-ictc/${hivId}/status`, { status: 'NON_REACTIVE' }, 'NON_REACTIVE');
const vecId = await createCheck('record vector-borne case', '/programs-plus/vector-borne', { patientId, disease: 'DENGUE', confirmation: 'NS1 POSITIVE', reportedToIdsp: true });
await patchCheck('confirm vector case', `/programs-plus/vector-borne/${vecId}/status`, { status: 'CONFIRMED', confirmation: 'NS1 POSITIVE', reportedToIdsp: true }, 'CONFIRMED');
const rabId = await createCheck('record rabies exposure', '/programs-plus/rabies', { patientId, exposureCategory: 'CATEGORY_III', asvGiven: true, arvGiven: true });
await patchCheck('complete rabies treatment', `/programs-plus/rabies/${rabId}/status`, { status: 'COMPLETED', asvGiven: true, arvGiven: true }, 'COMPLETED');
const hepId = await createCheck('record hepatitis case', '/programs-plus/hepatitis', { patientId, hepatitisType: 'HEPATITIS_B' });
await patchCheck('treat hepatitis case', `/programs-plus/hepatitis/${hepId}/status`, { status: 'TREATED' }, 'TREATED');
const stiId = await createCheck('record STI case', '/programs-plus/sti', { patientId, syndrome: 'URETHRAL_DISCHARGE' });
await patchCheck('follow up STI case', `/programs-plus/sti/${stiId}/status`, { status: 'FOLLOW_UP' }, 'FOLLOW_UP');
const aefiId = await createCheck('report AEFI', '/programs-plus/aefi', { patientId, vaccineCode: 'OPV', reaction: 'Fever', severity: 'MINOR' });
await patchCheck('review AEFI', `/programs-plus/aefi/${aefiId}/status`, { status: 'UNDER_REVIEW', reviewedBy: actor }, 'UNDER_REVIEW');
const nppId = await createCheck('record NPPCD screening', '/programs-plus/nppcd', { patientId, hearingScreening: 'PASS' });
await patchCheck('refer NPPCD', `/programs-plus/nppcd/${nppId}/status`, { status: 'REFERRED' }, 'REFERRED');
const rareId = await createCheck('enroll rare disease', '/programs-plus/rare-disease', { patientId, diseaseName: 'Gaucher' });
await patchCheck('follow up rare disease', `/programs-plus/rare-disease/${rareId}/status`, { status: 'FOLLOW_UP' }, 'FOLLOW_UP');
const hwcId = await createCheck('record HWC visit', '/programs-plus/hwc-visits', { patientId, hwcCode: 'HWC-1', services: 'NCD screening', visitDate: today });
await patchCheck('refer HWC visit', `/programs-plus/hwc-visits/${hwcId}/status`, { status: 'REFERRED' }, 'REFERRED');
const nikId = await createCheck('create Nikshay submission', '/programs-plus/nikshay', { patientId, nikshayRef: `NIK-${stamp}`, period: '2026-12', submittedAt: nowIso });
await patchCheck('submit Nikshay', `/programs-plus/nikshay/${nikId}/status`, { status: 'SUBMITTED', nikshayRef: `NIK-${stamp}`, submittedAt: nowIso }, 'SUBMITTED');
const tmId2 = await createCheck('plan Tele-MANAS follow-up', '/programs-plus/telemanas-followup', { patientId, contactDate: future, outcome: 'Pending' });
await patchCheck('complete Tele-MANAS follow-up', `/programs-plus/telemanas-followup/${tmId2}/status`, { status: 'COMPLETED', outcome: 'Stable' }, 'COMPLETED');
const obId = await createCheck('open outbreak alert', '/programs-plus/outbreak-alerts', { disease: 'DENGUE', location: 'Ward 5', casesCount: 12, reportedAt: nowIso });
await patchCheck('contain outbreak alert', `/programs-plus/outbreak-alerts/${obId}/status`, { status: 'CONTAINED' }, 'CONTAINED');
await summaryCheck('programs plus summary', '/programs-plus/summary');

// 13. Onco/transplant/cath lab plus
const rtId2 = await createCheck('plan radiotherapy', '/onco-plus/radiotherapy', { patientId, site: 'Breast', doseGy: 50, fractions: 25 });
await patchCheck('approve radiotherapy', `/onco-plus/radiotherapy/${rtId2}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
const nmId = await createCheck('order nuclear scan', '/onco-plus/nuclear-medicine', { patientId, isotope: 'Tc-99m', scanType: 'Bone scan' });
await patchCheck('report nuclear scan', `/onco-plus/nuclear-medicine/${nmId}/status`, { status: 'REPORTED' }, 'REPORTED');
const tbId = await createCheck('schedule tumour board', '/onco-plus/tumour-board', { patientId, diagnosis: 'Breast cancer', recommendation: 'Chemo' });
await patchCheck('hold tumour board', `/onco-plus/tumour-board/${tbId}/status`, { status: 'HELD', recommendation: 'Chemo' }, 'HELD');
const crId2 = await createCheck('create cancer registry', '/onco-plus/cancer-registry', { patientId, registryType: 'HBCR', period: '2026-12' });
await patchCheck('submit cancer registry', `/onco-plus/cancer-registry/${crId2}/status`, { status: 'SUBMITTED' }, 'SUBMITTED');
const svId = await createCheck('plan survivorship', '/onco-plus/survivorship', { patientId, visitDate: future, notes: 'Follow-up' });
await patchCheck('complete survivorship', `/onco-plus/survivorship/${svId}/status`, { status: 'COMPLETED', notes: 'Stable' }, 'COMPLETED');
const trId2 = await createCheck('screen clinical trial', '/onco-plus/clinical-trials', { patientId, trialCode: 'QA-ONCO-TRIAL', phase: 'III' });
await patchCheck('enroll clinical trial', `/onco-plus/clinical-trials/${trId2}/status`, { status: 'ENROLLED' }, 'ENROLLED');
const nutId = await createCheck('create onco nutrition plan', '/onco-plus/nutrition', { patientId, planSummary: 'High protein' });
await patchCheck('complete nutrition plan', `/onco-plus/nutrition/${nutId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
const chId2 = await createCheck('plan chemo cycle', '/onco-plus/chemo-cycles', { patientId, regimen: 'AC', cycleNo: 1 });
await patchCheck('start chemo cycle', `/onco-plus/chemo-cycles/${chId2}/status`, { status: 'STARTED' }, 'STARTED');
const twId = await createCheck('create transplant workup', '/onco-plus/transplant-workup', { patientId, organ: 'KIDNEY', donorName: 'QA Donor' });
await patchCheck('clear transplant workup', `/onco-plus/transplant-workup/${twId}/status`, { status: 'CLEARED' }, 'CLEARED');
const nottoId = await createCheck('create NOTTO approval', '/onco-plus/notto', { patientId, donorRef: `NOTTO-${stamp}` });
await patchCheck('approve NOTTO', `/onco-plus/notto/${nottoId}/status`, { status: 'APPROVED' }, 'APPROVED');
const bdId2 = await createCheck('create brain death case', '/onco-plus/brain-death', { patientId, panelMembers: 'Dr A, Dr B, Dr C, Dr D' });
await patchCheck('certify brain death', `/onco-plus/brain-death/${bdId2}/status`, { status: 'CERTIFIED', panelMembers: 'Dr A, Dr B, Dr C, Dr D' }, 'CERTIFIED');
const imsId = await createCheck('schedule immunosuppression', '/onco-plus/immunosuppression', { patientId, drugLevel: 'Trough', visitDate: future });
await patchCheck('complete immunosuppression', `/onco-plus/immunosuppression/${imsId}/status`, { status: 'COMPLETED', drugLevel: 'Therapeutic' }, 'COMPLETED');
const stemiId = await createCheck('activate STEMI', '/onco-plus/stemi', { patientId, doorToBalloonMin: 45 });
await patchCheck('complete STEMI', `/onco-plus/stemi/${stemiId}/status`, { status: 'COMPLETED', doorToBalloonMin: 45 }, 'COMPLETED');
const recId = await createCheck('create cath recovery', '/onco-plus/cath-recovery', { patientId, sheathRemoved: true });
await patchCheck('discharge cath recovery', `/onco-plus/cath-recovery/${recId}/status`, { status: 'DISCHARGED', sheathRemoved: true }, 'DISCHARGED');
await summaryCheck('onco plus summary', '/onco-plus/summary');

// Permission scoping
const viewerSec = await request('POST', '/security-plus/vapt', viewer, { vendorName: 'denied', scope: 'none' });
check('viewer security plus write denied', [401, 403].includes(viewerSec.status), `${viewerSec.status}`);
const viewerCfg = await request('POST', '/config-plus/forms', viewer, { formCode: `DENY-${stamp}`, name: 'denied' });
check('viewer config plus write denied', [401, 403].includes(viewerCfg.status), `${viewerCfg.status}`);

console.log(`\n${passed} passed, ${failed} failed`);
process.exit(failed === 0 ? 0 : 1);
