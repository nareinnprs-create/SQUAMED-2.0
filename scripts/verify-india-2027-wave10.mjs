#!/usr/bin/env node
// Verifies 2026-12-26 India 2027 wave 10 modules end to end (V383-V396).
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

// 1. Imaging ops
const pacsId = await createCheck('create PACS connection', '/imaging-ops/pacs-connections', { pacsName: 'QA PACS', aeTitle: 'QA_PACS', host: 'pacs.local', port: 104, status: 'ACTIVE' });
await patchCheck('inactivate PACS connection', `/imaging-ops/pacs-connections/${pacsId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const risId = await createCheck('create RIS worklist item', '/imaging-ops/ris-worklist', { patientId, modality: 'CT', studyType: 'CT Chest', priority: 'URGENT', accessionNo: `ACC-${stamp}`, scheduledAt: nowIso });
await patchCheck('acquire RIS worklist item', `/imaging-ops/ris-worklist/${risId}/status`, { status: 'ACQUIRED' }, 'ACQUIRED');
const vsId = await createCheck('open DICOM viewer session', '/imaging-ops/viewer-sessions', { patientId, studyUid: `1.2.3.${stamp}`, viewerUrl: 'https://viewer.local/1', layout: 'GRID', openedBy: actor });
await patchCheck('close DICOM viewer session', `/imaging-ops/viewer-sessions/${vsId}/status`, { status: 'CLOSED' }, 'CLOSED');
const repId = await createCheck('create radiology report', '/imaging-ops/reports', { patientId, studyUid: `1.2.3.${stamp}`, accessionNo: `ACC-${stamp}`, findings: 'Normal', impression: 'No acute finding', radiologistName: 'Dr QA' });
await patchCheck('sign radiology report', `/imaging-ops/reports/${repId}/status`, { status: 'SIGNED', signedBy: actor }, 'SIGNED');
const telId = await createCheck('send teleradiology consult', '/imaging-ops/teleradiology', { patientId, studyUid: `1.2.3.${stamp}`, remoteRadiologist: 'Dr Remote', priority: 'ROUTINE' });
await patchCheck('report teleradiology consult', `/imaging-ops/teleradiology/${telId}/status`, { status: 'REPORTED', reportSummary: 'Normal' }, 'REPORTED');
await createCheck('record imaging dose', '/imaging-ops/dose-records', { patientId, modality: 'CT', studyType: 'CT Chest', doseMsv: 3.2, aerbReference: `AERB-${stamp}` });
const ccId = await createCheck('create imaging contrast consent', '/imaging-ops/contrast-consents', { patientId, studyType: 'CT Abdomen', contrastAgent: 'Iohexol', egfr: 85.5, allergyScreened: true });
await patchCheck('consent imaging contrast', `/imaging-ops/contrast-consents/${ccId}/status`, { status: 'CONSENTED', consentedBy: actor, allergyScreened: true }, 'CONSENTED');
const aiId = await createCheck('queue imaging AI route', '/imaging-ops/ai-routes', { patientId, studyUid: `1.2.3.${stamp}`, modelCode: 'STROKE', priority: 'STAT' });
await patchCheck('route imaging AI', `/imaging-ops/ai-routes/${aiId}/status`, { status: 'ROUTED' }, 'ROUTED');
await summaryCheck('imaging ops summary', '/imaging-ops/summary');

// 2. Realtime ops
const boardId = await createCheck('create live board', '/realtime-ops/boards', { boardCode: `QA-BED-${stamp}`, boardName: 'QA Bed Board', boardType: 'BED', status: 'ACTIVE' });
await patchCheck('inactivate live board', `/realtime-ops/boards/${boardId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const colId = await createCheck('create board column', '/realtime-ops/columns', { boardId, columnKey: 'available', title: 'Available', position: 1, status: 'ACTIVE' });
await patchCheck('inactivate board column', `/realtime-ops/columns/${colId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const itemId = await createCheck('create board item', '/realtime-ops/items', { boardId, columnKey: 'occupied', patientId, referenceRef: `BED-${stamp}`, title: 'QA Bed', subtitle: 'Ward', priority: 'HIGH', status: 'ACTIVE' });
await patchCheck('archive board item', `/realtime-ops/items/${itemId}/status`, { status: 'ARCHIVED' }, 'ARCHIVED');
const alertId = await createCheck('open realtime alert', '/realtime-ops/alerts', { boardCode: 'QA-BED', alertType: 'SLA_BREACH', severity: 'HIGH', message: 'QA alert' });
await patchCheck('acknowledge realtime alert', `/realtime-ops/alerts/${alertId}/status`, { status: 'ACKNOWLEDGED', acknowledgedBy: actor }, 'ACKNOWLEDGED');
const escId = await createCheck('create alert escalation', '/realtime-ops/escalations', { alertId, escalateToRole: 'CMO', escalateToUser: actor, level: 1, status: 'PENDING' });
await patchCheck('send alert escalation', `/realtime-ops/escalations/${escId}/status`, { status: 'SENT' }, 'SENT');
const presId = await createCheck('set presence online', '/realtime-ops/presence', { userId: actor, moduleCode: 'realtime-ops', status: 'ONLINE' });
await patchCheck('set presence offline', `/realtime-ops/presence/${presId}/status`, { status: 'OFFLINE' }, 'OFFLINE');
const subId = await createCheck('create subscription', '/realtime-ops/subscriptions', { userId: actor, topic: 'realtimeops.board', status: 'ACTIVE' });
await patchCheck('pause subscription', `/realtime-ops/subscriptions/${subId}/status`, { status: 'PAUSED' }, 'PAUSED');
await createCheck('publish realtime event', '/realtime-ops/events', { topic: 'realtimeops.board', payload: '{"qa":true}', status: 'PUBLISHED' });
await summaryCheck('realtime ops summary', '/realtime-ops/summary');

// 3. Device ops
const devId = await createCheck('register device', '/device-ops/devices', { deviceCode: `DEV-${stamp}`, deviceName: 'QA Ventilator', deviceType: 'VENTILATOR', location: 'ICU', status: 'ONLINE' });
await patchCheck('set device offline', `/device-ops/devices/${devId}/status`, { status: 'OFFLINE' }, 'OFFLINE');
await createCheck('record device telemetry', '/device-ops/telemetry', { deviceId: devId, patientId, metricName: 'PEEP', metricValue: 5, unit: 'cmH2O', status: 'RECORDED', recordedAt: nowIso });
const alarmId = await createCheck('raise device alarm', '/device-ops/alarms', { deviceId: devId, patientId, alarmCode: 'HIGH_PEEP', severity: 'CRITICAL', message: 'PEEP high' });
await patchCheck('acknowledge device alarm', `/device-ops/alarms/${alarmId}/status`, { status: 'ACKNOWLEDGED' }, 'ACKNOWLEDGED');
const cmdId = await createCheck('queue device command', '/device-ops/commands', { deviceId: devId, commandType: 'SET_PEEP', payload: '{"peep":5}', status: 'QUEUED' });
await patchCheck('send device command', `/device-ops/commands/${cmdId}/status`, { status: 'SENT' }, 'SENT');
const mapId = await createCheck('create device mapping', '/device-ops/mappings', { deviceId: devId, vendorCode: 'V-PEEP', internalCode: 'PEEP', status: 'ACTIVE' });
await patchCheck('inactivate device mapping', `/device-ops/mappings/${mapId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const bedId = await createCheck('record bedside observation', '/device-ops/bedside', { patientId, deviceId: devId, observationType: 'VENTILATOR', payload: '{"fio2":40}', recordedAt: nowIso });
await patchCheck('review bedside observation', `/device-ops/bedside/${bedId}/status`, { status: 'REVIEWED' }, 'REVIEWED');
const maintId = await createCheck('create device maintenance', '/device-ops/maintenance', { deviceId: devId, maintenanceType: 'CALIBRATION', dueDate: future });
await patchCheck('complete device maintenance', `/device-ops/maintenance/${maintId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
await summaryCheck('device ops summary', '/device-ops/summary');

// 4. Interop cert
const ifaceId = await createCheck('create interface inventory', '/interop-cert/interfaces', { interfaceCode: `IF-${stamp}`, interfaceName: 'QA Interface', protocol: 'FHIR', direction: 'BIDIRECTIONAL', owner: 'QA Integration', status: 'PLANNED' });
await patchCheck('activate interface', `/interop-cert/interfaces/${ifaceId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const credId = await createCheck('create credential reference', '/interop-cert/credentials', { interfaceId: ifaceId, credentialType: 'API_KEY', vaultRef: 'vault://qa', expiresAt: futureIso, status: 'ACTIVE' });
await patchCheck('revoke credential reference', `/interop-cert/credentials/${credId}/status`, { status: 'REVOKED', expiresAt: futureIso }, 'REVOKED');
const chkId = await createCheck('create certification checklist', '/interop-cert/checklists', { interfaceId: ifaceId, checklistItem: 'Sandbox auth verified', status: 'PENDING' });
await patchCheck('verify certification checklist', `/interop-cert/checklists/${chkId}/status`, { status: 'VERIFIED', verifiedBy: actor }, 'VERIFIED');
const testId = await createCheck('record certification test', '/interop-cert/tests', { interfaceId: ifaceId, testName: 'ADT feed', environment: 'SANDBOX', result: 'PASS', evidenceRef: `EV-${stamp}`, executedAt: nowIso });
await patchCheck('record certification test status', `/interop-cert/tests/${testId}/status`, { status: 'COMPLETED', result: 'PASS', evidenceRef: `EV-${stamp}` }, 'COMPLETED');
const certId = await createCheck('create adapter certification', '/interop-cert/certifications', { interfaceCode: 'ABDM', certificationType: 'SANDBOX', certificateRef: `CERT-${stamp}`, validUntil: future, status: 'PENDING' });
await patchCheck('certify adapter', `/interop-cert/certifications/${certId}/status`, { status: 'CERTIFIED', certificateRef: `CERT-${stamp}`, validUntil: future }, 'CERTIFIED');
const rep2Id = await createCheck('queue message replay', '/interop-cert/replays', { interfaceCode: 'ABDM', messageRef: `MSG-${stamp}`, notes: 'QA replay' });
await patchCheck('complete message replay', `/interop-cert/replays/${rep2Id}/status`, { status: 'COMPLETED', notes: 'Done' }, 'COMPLETED');
const recId = await createCheck('create reconciliation record', '/interop-cert/reconciliations', { interfaceCode: 'ABDM', period: '2026-12', sentCount: 10, receivedCount: 10, mismatchCount: 0, status: 'PENDING' });
await patchCheck('match reconciliation record', `/interop-cert/reconciliations/${recId}/status`, { status: 'MATCHED', sentCount: 10, receivedCount: 10, mismatchCount: 0 }, 'MATCHED');
const rlId = await createCheck('create rate limit policy', '/interop-cert/rate-limits', { interfaceCode: 'ABDM', limitPerMinute: 600, status: 'ACTIVE' });
await patchCheck('inactivate rate limit policy', `/interop-cert/rate-limits/${rlId}/status`, { status: 'INACTIVE', limitPerMinute: 600 }, 'INACTIVE');
await summaryCheck('interop cert summary', '/interop-cert/summary');

// 5. Resilience ops
const bkId = await createCheck('record backup run', '/resilience-ops/backups', { backupRef: `BK-${stamp}`, backupType: 'FULL', sizeMb: 1024, immutabilityUntil: futureIso, status: 'COMPLETED', completedAt: nowIso });
await patchCheck('mark backup failed', `/resilience-ops/backups/${bkId}/status`, { status: 'FAILED', completedAt: nowIso }, 'FAILED');
const rtId = await createCheck('create restore test', '/resilience-ops/restore-tests', { backupId: bkId, rpoMinutes: 5, rtoMinutes: 60, executedAt: nowIso, evidenceRef: `EV-${stamp}` });
await patchCheck('complete restore test', `/resilience-ops/restore-tests/${rtId}/status`, { status: 'COMPLETED', executedAt: nowIso, evidenceRef: `EV-${stamp}`, rpoMinutes: 5, rtoMinutes: 60 }, 'COMPLETED');
const drId = await createCheck('create DR plan', '/resilience-ops/dr-plans', { planName: 'QA DR Plan', region: 'IN-MUMBAI', rpoMinutes: 5, rtoMinutes: 60 });
await patchCheck('approve DR plan', `/resilience-ops/dr-plans/${drId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
const drillId = await createCheck('create DR drill', '/resilience-ops/dr-drills', { drPlanId: drId, drillDate: today, status: 'PLANNED' });
await patchCheck('complete DR drill', `/resilience-ops/dr-drills/${drillId}/status`, { status: 'COMPLETED', result: 'PASS', evidenceRef: `DR-${stamp}` }, 'COMPLETED');
const chaosId = await createCheck('create chaos experiment', '/resilience-ops/chaos', { experimentName: 'DB failover', targetComponent: 'postgres' });
await patchCheck('complete chaos experiment', `/resilience-ops/chaos/${chaosId}/status`, { status: 'COMPLETED', result: 'PASS', executedAt: nowIso }, 'COMPLETED');
const loadId = await createCheck('create load test', '/resilience-ops/load-tests', { scenario: 'OPD peak', virtualUsers: 1000, executedAt: nowIso });
await patchCheck('pass load test', `/resilience-ops/load-tests/${loadId}/status`, { status: 'PASSED', p95Ms: 450, errorPct: 0.1, executedAt: nowIso }, 'PASSED');
await createCheck('run tenant isolation test', '/resilience-ops/tenant-tests', { testName: `QA-TEN-${stamp}`, result: 'PASS', details: 'No leakage', executedAt: nowIso });
const sloId = await createCheck('create SLO', '/resilience-ops/slos', { sloCode: `QA-SLO-${stamp}`, name: 'API availability', targetPct: 99.9, windowDays: 30, status: 'ACTIVE' });
await patchCheck('inactivate SLO', `/resilience-ops/slos/${sloId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
await createCheck('record SLO measurement', '/resilience-ops/slo-measurements', { sloId, period: '2026-12', actualPct: 99.95, errorBudgetRemainingPct: 50, measuredAt: nowIso });
const rbId = await createCheck('create incident runbook', '/resilience-ops/runbooks', { runbookCode: `QA-RB-${stamp}`, title: 'DB outage', steps: 'Failover' });
await patchCheck('approve incident runbook', `/resilience-ops/runbooks/${rbId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
const scId = await createCheck('create status component', '/resilience-ops/status-components', { componentName: 'API', status: 'OPERATIONAL' });
await patchCheck('mark status component degraded', `/resilience-ops/status-components/${scId}/status`, { status: 'DEGRADED' }, 'DEGRADED');
const bdId = await createCheck('create breach drill', '/resilience-ops/breach-drills', { drillDate: today, authority: 'DPB', status: 'PLANNED' });
await patchCheck('complete breach drill', `/resilience-ops/breach-drills/${bdId}/status`, { status: 'COMPLETED', evidenceRef: `BR-${stamp}`, executedAt: nowIso }, 'COMPLETED');
await summaryCheck('resilience ops summary', '/resilience-ops/summary');

// 6. Security console
const siemId = await createCheck('create SIEM alert', '/security-console/siem-alerts', { source: 'auth', severity: 'CRITICAL', alertType: 'BRUTE_FORCE', occurredAt: nowIso });
await patchCheck('triage SIEM alert', `/security-console/siem-alerts/${siemId}/status`, { status: 'TRIAGED' }, 'TRIAGED');
const socId = await createCheck('open SOC ticket', '/security-console/soc-tickets', { title: 'QA SOC ticket', severity: 'HIGH', assignedTo: actor, openedAt: nowIso });
await patchCheck('contain SOC ticket', `/security-console/soc-tickets/${socId}/status`, { status: 'CONTAINED', assignedTo: actor }, 'CONTAINED');
const wafId = await createCheck('create WAF policy', '/security-console/waf-policies', { policyName: `QA-WAF-${stamp}`, ruleExpression: 'sqli', action: 'BLOCK' });
await patchCheck('pause WAF policy', `/security-console/waf-policies/${wafId}/status`, { status: 'PAUSED' }, 'PAUSED');
const ddosId = await createCheck('record DDoS event', '/security-console/ddos-events', { sourceIp: '203.0.113.10', peakRps: 50000, mitigation: 'Cloudflare', occurredAt: nowIso });
await patchCheck('mark DDoS ongoing', `/security-console/ddos-events/${ddosId}/status`, { status: 'ONGOING' }, 'ONGOING');
const pamId = await createCheck('create PAM approval', '/security-console/pam-approvals', { userId: actor, resourceName: 'prod-db', reason: 'QA maintenance' });
await patchCheck('approve PAM approval', `/security-console/pam-approvals/${pamId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
const bgId = await createCheck('create break-glass review', '/security-console/break-glass-reviews', { breakGlassRef: `BG-${stamp}`, reviewer: 'QA DPO', findings: 'Appropriate' });
await patchCheck('review break-glass', `/security-console/break-glass-reviews/${bgId}/status`, { status: 'REVIEWED', reviewer: 'QA DPO', findings: 'OK' }, 'REVIEWED');
await createCheck('record SBOM scan', '/security-console/sbom-scans', { componentCount: 120, vulnerabilityCount: 0, status: 'CLEAN', scannedAt: nowIso });
await createCheck('record vulnerability scan', '/security-console/vulnerability-scans', { scanType: 'VAPT', criticalCount: 0, highCount: 1, status: 'COMPLETED', scannedAt: nowIso, reportRef: `VAPT-${stamp}` });
const rtId2 = await createCheck('create red team finding', '/security-console/red-team', { title: 'QA red team', severity: 'MEDIUM', remediation: 'Patch' });
await patchCheck('close red team finding', `/security-console/red-team/${rtId2}/status`, { status: 'CLOSED', remediation: 'Patched' }, 'CLOSED');
const fcId = await createCheck('open forensics case', '/security-console/forensics', { caseName: `QA Case ${stamp}`, evidenceRef: `EV-${stamp}`, openedAt: nowIso });
await patchCheck('close forensics case', `/security-console/forensics/${fcId}/status`, { status: 'CLOSED' }, 'CLOSED');
const krId = await createCheck('create key rotation', '/security-console/key-rotations', { keyAlias: `qa-key-${stamp}`, rotationDue: future });
await patchCheck('rotate key', `/security-console/key-rotations/${krId}/status`, { status: 'ROTATED' }, 'ROTATED');
await createCheck('run tenant check', '/security-console/tenant-checks', { checkName: `QA-TEN-${stamp}`, result: 'PASS', details: 'Isolated', checkedAt: nowIso });
await summaryCheck('security console summary', '/security-console/summary');

// 7. AI production
const asrId = await createCheck('queue ASR session', '/ai-production/asr-sessions', { patientId, languageCode: 'hi', audioRef: `AUD-${stamp}` });
await patchCheck('transcribe ASR session', `/ai-production/asr-sessions/${asrId}/status`, { status: 'TRANSCRIBED', transcript: 'Patient has fever' }, 'TRANSCRIBED');
const segId = await createCheck('create transcript segment', '/ai-production/transcript-segments', { asrSessionId: asrId, speaker: 'DOCTOR', segmentText: 'Patient has fever', startMs: 0, endMs: 1500 });
await patchCheck('edit transcript segment', `/ai-production/transcript-segments/${segId}/status`, { status: 'EDITED', segmentText: 'Patient has fever' }, 'EDITED');
const ragId = await createCheck('ask RAG query', '/ai-production/rag-queries', { patientId, query: 'Latest Hb?', answer: 'Hb 12', askedBy: actor });
await patchCheck('escalate RAG query', `/ai-production/rag-queries/${ragId}/status`, { status: 'ESCALATED' }, 'ESCALATED');
const citId = await createCheck('add RAG citation', '/ai-production/rag-citations', { ragQueryId: ragId, sourceTitle: 'ICMR guideline', sourceRef: 'ICMR-2026', confidence: 0.92 });
await patchCheck('reject RAG citation', `/ai-production/rag-citations/${citId}/status`, { status: 'REJECTED' }, 'REJECTED');
const dsId = await createCheck('create eval dataset', '/ai-production/eval-datasets', { datasetCode: `QA-DS-${stamp}`, title: 'QA Eval', caseCount: 1 });
await patchCheck('activate eval dataset', `/ai-production/eval-datasets/${dsId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const caseId = await createCheck('create eval case', '/ai-production/eval-cases', { datasetId: dsId, inputText: 'Fever', expectedOutput: 'Viral fever' });
await patchCheck('deactivate eval case', `/ai-production/eval-cases/${caseId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
await createCheck('record eval result', '/ai-production/eval-results', { datasetId: dsId, modelCode: 'QA-MODEL', metric: 'ACCURACY', score: 0.92, status: 'PASS', ranAt: nowIso });
const driftId = await createCheck('record drift metric', '/ai-production/drift-metrics', { modelCode: 'QA-MODEL', metricName: 'PSI', baselineValue: 0.1, currentValue: 0.12, measuredAt: nowIso });
await patchCheck('mark drift critical', `/ai-production/drift-metrics/${driftId}/status`, { status: 'CRITICAL' }, 'CRITICAL');
const shadowId = await createCheck('start shadow run', '/ai-production/shadow-runs', { modelCode: 'QA-MODEL', patientId });
await patchCheck('complete shadow run', `/ai-production/shadow-runs/${shadowId}/status`, { status: 'COMPLETED', shadowOutput: 'shadow' }, 'COMPLETED');
await createCheck('record AI feedback', '/ai-production/feedback', { modelCode: 'QA-MODEL', userId: actor, rating: 5, comments: 'Helpful' });
const promptId = await createCheck('create prompt template', '/ai-production/prompts', { promptCode: `QA-PROMPT-${stamp}`, name: 'QA Prompt', version: '1.0', templateText: 'Summarize' });
await patchCheck('activate prompt template', `/ai-production/prompts/${promptId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const depId = await createCheck('create deployment target', '/ai-production/deployment-targets', { targetName: 'QA OnPrem', deploymentMode: 'ON_PREM', endpointUrl: 'https://llm.local' });
await patchCheck('activate deployment target', `/ai-production/deployment-targets/${depId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const agId = await createCheck('queue agent sandbox run', '/ai-production/agent-runs', { agentCode: 'QA_AGENT', task: 'Summarize patient' });
await patchCheck('complete agent sandbox run', `/ai-production/agent-runs/${agId}/status`, { status: 'COMPLETED', output: 'Done' }, 'COMPLETED');
const rollId = await createCheck('create rollback event', '/ai-production/rollbacks', { modelCode: 'QA-MODEL', reason: 'Drift' });
await patchCheck('revert rollback event', `/ai-production/rollbacks/${rollId}/status`, { status: 'REVERTED' }, 'REVERTED');
await summaryCheck('AI production summary', '/ai-production/summary');

// 8. Mobile UX
const pwaId = await createCheck('create PWA config', '/mobile-ux/pwa-configs', { appName: 'Squamed', themeColor: '#0f766e', manifestUrl: '/manifest.webmanifest', status: 'ACTIVE' });
await patchCheck('inactivate PWA config', `/mobile-ux/pwa-configs/${pwaId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const pushId = await createCheck('create push token', '/mobile-ux/push-tokens', { userId: actor, platform: 'WEB', tokenRef: `TOK-${stamp}` });
await patchCheck('revoke push token', `/mobile-ux/push-tokens/${pushId}/status`, { status: 'REVOKED' }, 'REVOKED');
const msId = await createCheck('start mobile session', '/mobile-ux/mobile-sessions', { userId: actor, deviceInfo: 'QA Browser' });
await patchCheck('end mobile session', `/mobile-ux/mobile-sessions/${msId}/status`, { status: 'ENDED' }, 'ENDED');
const sbId = await createCheck('queue sync batch', '/mobile-ux/sync-batches', { userId: actor, deviceId: `DEV-${stamp}`, recordCount: 5 });
await patchCheck('complete sync batch', `/mobile-ux/sync-batches/${sbId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
const confId = await createCheck('create offline conflict', '/mobile-ux/conflicts', { batchId: sbId, entityRef: `patient:${patientId}` });
await patchCheck('resolve offline conflict', `/mobile-ux/conflicts/${confId}/status`, { status: 'RESOLVED', resolution: 'KEEP_LATEST', resolvedBy: actor }, 'RESOLVED');
const locId = await createCheck('create locale pack', '/mobile-ux/locale-packs', { localeCode: 'pa', languageName: 'Punjabi', coveragePct: 95 });
await patchCheck('activate locale pack', `/mobile-ux/locale-packs/${locId}/status`, { status: 'ACTIVE', coveragePct: 100 }, 'ACTIVE');
const trId = await createCheck('create translation entry', '/mobile-ux/translations', { localeCode: 'pa', phraseKey: 'shell.notifications.title', translatedText: 'Notifications' });
await patchCheck('deactivate translation entry', `/mobile-ux/translations/${trId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const aaId = await createCheck('create accessibility audit', '/mobile-ux/accessibility-audits', { standard: 'WCAG_2_2', pageRef: '/dashboard', violations: 0 });
await patchCheck('pass accessibility audit', `/mobile-ux/accessibility-audits/${aaId}/status`, { status: 'PASS', violations: 0, auditedAt: nowIso }, 'PASS');
const llId = await createCheck('create low-literacy content', '/mobile-ux/low-literacy', { topic: 'Diabetes diet', languageCode: 'hi', iconMode: true });
await patchCheck('publish low-literacy content', `/mobile-ux/low-literacy/${llId}/status`, { status: 'PUBLISHED' }, 'PUBLISHED');
const dlId = await createCheck('create deep link', '/mobile-ux/deep-links', { linkCode: `QA-DL-${stamp}`, targetPath: '/portal/appointments' });
await patchCheck('inactivate deep link', `/mobile-ux/deep-links/${dlId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
await summaryCheck('mobile UX summary', '/mobile-ux/summary');

// 9. Designer
const formId = await createCheck('create designer form', '/designer/forms', { formCode: `QA-FORM-${stamp}`, name: 'QA Form', layoutJson: '{}' });
await patchCheck('activate designer form', `/designer/forms/${formId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const fldId = await createCheck('add form field', '/designer/fields', { formId, fieldKey: 'bp_sys', label: 'Systolic BP', fieldType: 'NUMBER', required: true, position: 1 });
await patchCheck('deactivate form field', `/designer/fields/${fldId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const ruleId = await createCheck('create designer rule', '/designer/rules', { ruleCode: `QA-RULE-${stamp}`, name: 'QA Rule', expression: 'bp_sys > 140' });
await patchCheck('activate designer rule', `/designer/rules/${ruleId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const prId = await createCheck('create print layout', '/designer/prints', { layoutCode: `QA-PR-${stamp}`, name: 'Discharge print', htmlTemplate: '<h1>Discharge</h1>', paperSize: 'A4' });
await patchCheck('activate print layout', `/designer/prints/${prId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const wfId = await createCheck('create workflow graph', '/designer/workflows', { graphCode: `QA-WF-${stamp}`, name: 'QA Workflow', nodesJson: '[]', edgesJson: '[]' });
await patchCheck('activate workflow graph', `/designer/workflows/${wfId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const verId = await createCheck('create designer version', '/designer/versions', { artifactType: 'FORM', artifactCode: 'QA-FORM', version: 1 });
await patchCheck('publish designer version', `/designer/versions/${verId}/status`, { status: 'PUBLISHED', publishedBy: actor, publishedAt: nowIso }, 'PUBLISHED');
await createCheck('run designer preview', '/designer/previews', { artifactType: 'FORM', artifactCode: 'QA-FORM', inputJson: '{}', outputJson: '{}', status: 'COMPLETED' });
await createCheck('record publish history', '/designer/publish-history', { artifactType: 'FORM', artifactCode: 'QA-FORM', version: 1, publishedBy: actor, publishedAt: nowIso });
const rb2Id = await createCheck('record rollback history', '/designer/rollbacks', { artifactType: 'FORM', artifactCode: 'QA-FORM', fromVersion: 2, toVersion: 1, rolledBackBy: actor, rolledBackAt: nowIso });
check('designer rollback created', Boolean(rb2Id));
await summaryCheck('designer summary', '/designer/summary');

// 10. Clinical content
const glId = await createCheck('create clinical guideline', '/clinical-content/guidelines', { guidelineCode: `QA-GL-${stamp}`, title: 'QA Sepsis Guideline', sourceAuthority: 'ICMR', specialty: 'Critical Care', languageCode: 'en', summary: 'Sepsis bundle' });
await patchCheck('activate clinical guideline', `/clinical-content/guidelines/${glId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const opId = await createCheck('create order pack', '/clinical-content/order-packs', { packCode: `QA-PACK-${stamp}`, name: 'QA Sepsis Pack', specialty: 'Critical Care' });
await patchCheck('activate order pack', `/clinical-content/order-packs/${opId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const oiId = await createCheck('add order pack item', '/clinical-content/order-pack-items', { packId: opId, orderType: 'LAB', itemName: 'Lactate', dose: null, route: null, frequency: null });
await patchCheck('deactivate order pack item', `/clinical-content/order-pack-items/${oiId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const ntId = await createCheck('create clinical note template', '/clinical-content/note-templates', { templateCode: `QA-NT-${stamp}`, name: 'Progress note', specialty: 'Internal Medicine', languageCode: 'en', body: 'SOAP' });
await patchCheck('activate clinical note template', `/clinical-content/note-templates/${ntId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const dtId = await createCheck('create discharge template', '/clinical-content/discharge-templates', { templateCode: `QA-DT-${stamp}`, title: 'Discharge summary', languageCode: 'hi', body: 'Summary' });
await patchCheck('activate discharge template', `/clinical-content/discharge-templates/${dtId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const eaId = await createCheck('create education asset', '/clinical-content/education-assets', { assetCode: `QA-ED-${stamp}`, title: 'Diabetes diet', languageCode: 'hi', content: 'Content' });
await patchCheck('publish education asset', `/clinical-content/education-assets/${eaId}/status`, { status: 'PUBLISHED' }, 'PUBLISHED');
const ctId = await createCheck('create content translation', '/clinical-content/translations', { contentType: 'GUIDELINE', contentCode: 'QA-GL', localeCode: 'hi', translatedText: 'Hindi' });
await patchCheck('activate content translation', `/clinical-content/translations/${ctId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const apId = await createCheck('create content approval', '/clinical-content/approvals', { contentType: 'GUIDELINE', contentCode: `QA-GL-${stamp}`, version: '1.0' });
await patchCheck('approve content', `/clinical-content/approvals/${apId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
await summaryCheck('clinical content summary', '/clinical-content/summary');

// 11. Patient mobile
const pmsId = await createCheck('start patient mobile session', '/patient-mobile/sessions', { patientId, deviceId: `PD-${stamp}`, platform: 'ANDROID', status: 'ACTIVE' });
await patchCheck('end patient mobile session', `/patient-mobile/sessions/${pmsId}/status`, { status: 'ENDED' }, 'ENDED');
const pptId = await createCheck('create patient push token', '/patient-mobile/push-tokens', { patientId, platform: 'ANDROID', tokenRef: `PT-${stamp}`, status: 'ACTIVE' });
await patchCheck('revoke patient push token', `/patient-mobile/push-tokens/${pptId}/status`, { status: 'REVOKED' }, 'REVOKED');
const bioId = await createCheck('enroll biometric login', '/patient-mobile/biometric', { patientId, method: 'FINGERPRINT', deviceId: `PD-${stamp}`, status: 'ENROLLED' });
await patchCheck('revoke biometric login', `/patient-mobile/biometric/${bioId}/status`, { status: 'REVOKED' }, 'REVOKED');
const pdlId = await createCheck('create patient deep link', '/patient-mobile/deep-links', { linkCode: `PL-${stamp}`, targetPath: '/portal/reports', status: 'ACTIVE' });
await patchCheck('inactivate patient deep link', `/patient-mobile/deep-links/${pdlId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const mccId = await createCheck('capture mobile consent', '/patient-mobile/consent-capture', { patientId, consentType: 'TELEMEDICINE', languageCode: 'hi', status: 'CAPTURED' });
await patchCheck('verify mobile consent', `/patient-mobile/consent-capture/${mccId}/status`, { status: 'VERIFIED' }, 'VERIFIED');
const morId = await createCheck('queue mobile offline record', '/patient-mobile/offline-records', { patientId, recordType: 'VITALS', payload: '{}', status: 'QUEUED' });
await patchCheck('sync mobile offline record', `/patient-mobile/offline-records/${morId}/status`, { status: 'SYNCED' }, 'SYNCED');
const mnId = await createCheck('queue mobile notification', '/patient-mobile/notifications', { patientId, title: 'Appointment', body: 'Tomorrow 10am', status: 'QUEUED' });
await patchCheck('send mobile notification', `/patient-mobile/notifications/${mnId}/status`, { status: 'SENT' }, 'SENT');
const mlpId = await createCheck('set mobile language pref', '/patient-mobile/language-prefs', { patientId, localeCode: 'hi', status: 'ACTIVE' });
await patchCheck('deactivate mobile language pref', `/patient-mobile/language-prefs/${mlpId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
await summaryCheck('patient mobile summary', '/patient-mobile/summary');

// 12. Workforce plus
const swId = await createCheck('request shift swap', '/workforce-plus/shift-swaps', { requesterName: 'QA Nurse A', shiftDate: today, shiftCode: 'MORNING', targetStaffName: 'QA Nurse B' });
await patchCheck('approve shift swap', `/workforce-plus/shift-swaps/${swId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
const lvId = await createCheck('request leave', '/workforce-plus/leave', { staffName: 'QA Nurse', leaveType: 'CASUAL', fromDate: today, toDate: future });
await patchCheck('approve leave', `/workforce-plus/leave/${lvId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
const otId = await createCheck('record overtime', '/workforce-plus/overtime', { staffName: 'QA Nurse', workDate: today, overtimeHours: 2, reason: 'Coverage' });
await patchCheck('approve overtime', `/workforce-plus/overtime/${otId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
const fatId = await createCheck('record fatigue score', '/workforce-plus/fatigue', { staffName: 'QA Nurse', period: '2026-12', consecutiveNights: 5, hoursLast7d: 60, score: 85, status: 'HIGH' });
await patchCheck('mark fatigue warn', `/workforce-plus/fatigue/${fatId}/status`, { status: 'WARN' }, 'WARN');
const caId = await createCheck('create credential alert', '/workforce-plus/credential-alerts', { staffName: 'Dr QA', credentialType: 'COUNCIL_REG', expiryDate: future });
await patchCheck('acknowledge credential alert', `/workforce-plus/credential-alerts/${caId}/status`, { status: 'ACKNOWLEDGED', acknowledgedBy: actor }, 'ACKNOWLEDGED');
const tmId = await createCheck('create training matrix', '/workforce-plus/training-matrix', { roleCode: 'NURSE', courseCode: 'BLS', mandatory: true });
await patchCheck('deactivate training matrix', `/workforce-plus/training-matrix/${tmId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const tcId = await createCheck('create training compliance', '/workforce-plus/training-compliance', { staffName: 'QA Nurse', courseCode: 'BLS', dueDate: future });
await patchCheck('complete training compliance', `/workforce-plus/training-compliance/${tcId}/status`, { status: 'COMPLETED', completedOn: today }, 'COMPLETED');
const rfId = await createCheck('create roster forecast', '/workforce-plus/roster-forecast', { ward: 'ICU', shiftDate: today, shiftCode: 'NIGHT', requiredStaff: 5, availableStaff: 5 });
await patchCheck('update roster forecast', `/workforce-plus/roster-forecast/${rfId}/status`, { status: 'BALANCED', requiredStaff: 5, availableStaff: 5 }, 'BALANCED');
await summaryCheck('workforce plus summary', '/workforce-plus/summary');

// 13. Vendor depth
const venId = await createCheck('create vendor account', '/vendor-depth/vendors', { vendorName: `QA Vendor ${stamp}`, gstin: '29ABCDE1234F1Z5', drugLicenceNo: `DL-${stamp}`, email: 'qa@vendor.local' });
await patchCheck('approve vendor account', `/vendor-depth/vendors/${venId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
const gemId = await createCheck('create GeM tender', '/vendor-depth/gem-tenders', { gemRef: `GEM-${stamp}`, title: 'QA GeM Tender', category: 'DRUGS', estimatedValueInr: 100000, closingDate: future });
await patchCheck('publish GeM tender', `/vendor-depth/gem-tenders/${gemId}/status`, { status: 'PUBLISHED', awardedVendor: null }, 'PUBLISHED');
const poId = await createCheck('create purchase order', '/vendor-depth/purchase-orders', { poNo: `PO-${stamp}`, vendorName: 'QA Vendor', itemName: 'Paracetamol', quantity: 100, rateInr: 2.5, totalInr: 250 });
await patchCheck('approve purchase order', `/vendor-depth/purchase-orders/${poId}/status`, { status: 'APPROVED', approvedBy: actor }, 'APPROVED');
const grnId = await createCheck('create GRN', '/vendor-depth/grns', { grnNo: `GRN-${stamp}`, poId, receivedDate: today, acceptedQty: 100, rejectedQty: 0 });
await patchCheck('verify GRN', `/vendor-depth/grns/${grnId}/status`, { status: 'VERIFIED', verifiedBy: actor }, 'VERIFIED');
const vrId = await createCheck('create vendor return', '/vendor-depth/returns', { grnId, itemName: 'Paracetamol', quantity: 5, creditNoteInr: 12.5 });
await patchCheck('approve vendor return', `/vendor-depth/returns/${vrId}/status`, { status: 'APPROVED', creditNoteInr: 12.5 }, 'APPROVED');
const itcId = await createCheck('create ITC claim', '/vendor-depth/itc-claims', { period: '2026-12', booksTaxInr: 1200, portalTaxInr: 1200 });
await patchCheck('reconcile ITC claim', `/vendor-depth/itc-claims/${itcId}/status`, { status: 'RECONCILED', reconciledAt: nowIso }, 'RECONCILED');
const exId = await createCheck('create expiry alert', '/vendor-depth/expiry-alerts', { itemName: 'Paracetamol', batchNo: `B-${stamp}`, expiryDate: future, quantity: 10 });
await patchCheck('action expiry alert', `/vendor-depth/expiry-alerts/${exId}/status`, { status: 'ACTIONED', actionedBy: actor }, 'ACTIONED');
const fcId2 = await createCheck('create stock forecast', '/vendor-depth/forecasts', { itemName: 'Paracetamol', period: '2026-12', forecastQty: 500, actualQty: 480 });
await patchCheck('review stock forecast', `/vendor-depth/forecasts/${fcId2}/status`, { status: 'REVIEWED', actualQty: 480 }, 'REVIEWED');
const cc2Id = await createCheck('create cold chain excursion', '/vendor-depth/cold-chain', { location: 'Vaccine Fridge', minTempC: 2, maxTempC: 10, actionTaken: 'Moved stock' });
await patchCheck('resolve cold chain excursion', `/vendor-depth/cold-chain/${cc2Id}/status`, { status: 'RESOLVED', actionTaken: 'Moved stock', resolvedBy: actor }, 'RESOLVED');
await summaryCheck('vendor depth summary', '/vendor-depth/summary');

// 14. Finance ext
const glLineId = await createCheck('create GL line', '/finance-ext/gl-lines', { accountCode: '4000', debitInr: 1000, creditInr: 0, narration: 'QA revenue' });
await patchCheck('reverse GL line', `/finance-ext/gl-lines/${glLineId}/status`, { status: 'REVERSED' }, 'REVERSED');
const ccId2 = await createCheck('create cost center', '/finance-ext/cost-centers', { costCenterCode: `CC-${stamp}`, name: 'ICU', department: 'Critical Care' });
await patchCheck('inactivate cost center', `/finance-ext/cost-centers/${ccId2}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const bvId = await createCheck('create budget variance', '/finance-ext/budget-variances', { costCenterCode: 'ICU', period: '2026-12', budgetInr: 500000, actualInr: 450000 });
await patchCheck('review budget variance', `/finance-ext/budget-variances/${bvId}/status`, { status: 'REVIEWED' }, 'REVIEWED');
const deprId = await createCheck('create depreciation entry', '/finance-ext/depreciation', { assetCode: 'FA-1', period: '2026-12', openingInr: 800000, depreciationInr: 10000, closingInr: 790000 });
await patchCheck('post depreciation entry', `/finance-ext/depreciation/${deprId}/status`, { status: 'POSTED' }, 'POSTED');
const blId = await createCheck('create bank statement line', '/finance-ext/bank-lines', { bankAccount: 'HDFC-001', txnDate: today, amountInr: 50000, referenceRef: `REF-${stamp}` });
const bankMatch = await request('PATCH', `/finance-ext/bank-lines/${blId}/status`, admin, { status: 'MATCHED', matchedBy: actor, matchedAt: nowIso });
check('match bank line', bankMatch.status === 200 && bankMatch.json?.data?.matchStatus === 'MATCHED', `${bankMatch.status} ${bankMatch.text.slice(0, 140)}`);
const tfId = await createCheck('create tax filing', '/finance-ext/tax-filings', { filingType: 'GST', period: '2026-12', taxInr: 120000 });
await patchCheck('file tax filing', `/finance-ext/tax-filings/${tfId}/status`, { status: 'FILED', referenceNo: `GST-${stamp}` }, 'FILED');
const tdsId = await createCheck('create TDS return', '/finance-ext/tds-returns', { quarter: 'Q3', deducteeCount: 20, tdsInr: 50000 });
await patchCheck('file TDS return', `/finance-ext/tds-returns/${tdsId}/status`, { status: 'FILED' }, 'FILED');
const misId = await createCheck('create MIS pack', '/finance-ext/mis-packs', { period: '2026-12', packJson: '{"revenue":100}' });
await patchCheck('publish MIS pack', `/finance-ext/mis-packs/${misId}/status`, { status: 'PUBLISHED', packJson: '{"revenue":100}' }, 'PUBLISHED');
await summaryCheck('finance ext summary', '/finance-ext/summary');

// Permission scoping
const viewerSec = await request('POST', '/security-console/siem-alerts', viewer, { source: 'auth', severity: 'LOW', alertType: 'DENY' });
check('viewer security console write denied', [401, 403].includes(viewerSec.status), `${viewerSec.status}`);
const viewerFin = await request('POST', '/finance-ext/gl-lines', viewer, { accountCode: 'DENY', debitInr: 1, creditInr: 0 });
check('viewer finance ext write denied', [401, 403].includes(viewerFin.status), `${viewerFin.status}`);

console.log(`\n${passed} passed, ${failed} failed`);
process.exit(failed === 0 ? 0 : 1);
