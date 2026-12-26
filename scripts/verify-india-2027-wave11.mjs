#!/usr/bin/env node
// Verifies 2026-12-27 India 2027 wave 15 depth modules (V397-V410).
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

// 1. DICOM viewer
const serId = await createCheck('create DICOM series', '/dicom-viewer/series', { patientId, studyUid: `1.2.3.${stamp}`, seriesUid: `1.2.3.${stamp}.1`, modality: 'CT', bodyPart: 'CHEST', imageCount: 10 });
await patchCheck('fail DICOM series', `/dicom-viewer/series/${serId}/status`, { status: 'FAILED' }, 'FAILED');
const instId = await createCheck('create DICOM instance', '/dicom-viewer/instances', { seriesId: serId, sopInstanceUid: `1.2.3.${stamp}.1.1`, instanceNumber: 1, imageUrl: 'https://pacs.local/img/1.png', thumbnailUrl: 'https://pacs.local/thumb/1.png' });
await patchCheck('mark DICOM instance missing', `/dicom-viewer/instances/${instId}/status`, { status: 'MISSING' }, 'MISSING');
const presetId = await createCheck('create window preset', '/dicom-viewer/presets', { presetCode: `QA-WL-${stamp}`, name: 'Lung', windowWidth: 1500, windowLevel: -600 });
await patchCheck('activate window preset', `/dicom-viewer/presets/${presetId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const annId = await createCheck('create viewer annotation', '/dicom-viewer/annotations', { seriesId: serId, patientId, annotationType: 'ARROW', coordinates: '10,20,30,40', note: 'QA lesion' });
await patchCheck('archive viewer annotation', `/dicom-viewer/annotations/${annId}/status`, { status: 'ARCHIVED' }, 'ARCHIVED');
const layId = await createCheck('create viewer layout', '/dicom-viewer/layouts', { layoutCode: `QA-LAY-${stamp}`, name: '2x2', rows: 2, cols: 2 });
await patchCheck('inactivate viewer layout', `/dicom-viewer/layouts/${layId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
await createCheck('record viewer session event', '/dicom-viewer/session-events', { sessionId: serId, eventType: 'ZOOM', detail: '1.5x', occurredAt: nowIso });
await summaryCheck('dicom viewer summary', '/dicom-viewer/summary');

// 2. Live push
const topicId = await createCheck('create push topic', '/live-push/topics', { topicCode: `qa-topic-${stamp}`, name: 'QA Topic', description: 'QA', status: 'ACTIVE' });
await patchCheck('inactivate push topic', `/live-push/topics/${topicId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const pushTopic = `qa-topic-${stamp}`;
const subId = await createCheck('create push subscription', '/live-push/subscriptions', { userId: actor, topicCode: pushTopic, filterJson: '{}' });
await patchCheck('pause push subscription', `/live-push/subscriptions/${subId}/status`, { status: 'PAUSED' }, 'PAUSED');
const delId = await createCheck('create push delivery', '/live-push/deliveries', { topicCode: pushTopic, eventId: `EV-${stamp}`, payload: '{"qa":true}' });
await patchCheck('acknowledge push delivery', `/live-push/deliveries/${delId}/status`, { status: 'ACKNOWLEDGED', deliveredAt: nowIso, acknowledgedAt: nowIso }, 'ACKNOWLEDGED');
const curId = await createCheck('create push cursor', '/live-push/cursors', { userId: actor, topicCode: pushTopic, cursorRef: `CUR-${stamp}`, lastEventAt: nowIso });
await patchCheck('expire push cursor', `/live-push/cursors/${curId}/status`, { status: 'EXPIRED', cursorRef: `CUR-${stamp}`, lastEventAt: nowIso }, 'EXPIRED');
const recId = await createCheck('start reconnect session', '/live-push/reconnect-sessions', { userId: actor, connectionRef: `CONN-${stamp}`, connectedAt: nowIso });
await patchCheck('reconnect session', `/live-push/reconnect-sessions/${recId}/status`, { status: 'RECONNECTED' }, 'RECONNECTED');
const ruleId = await createCheck('create push alert rule', '/live-push/alert-rules', { ruleCode: `QA-PUSH-${stamp}`, topicCode: pushTopic, conditionSummary: 'SLA breach', severity: 'HIGH' });
await patchCheck('inactivate push alert rule', `/live-push/alert-rules/${ruleId}/status`, { status: 'INACTIVE', severity: 'HIGH', conditionSummary: 'SLA breach' }, 'INACTIVE');
await summaryCheck('live push summary', '/live-push/summary');

// 3. Designer canvas
const projId = await createCheck('create canvas project', '/designer-canvas/projects', { projectCode: `QA-CANVAS-${stamp}`, name: 'QA Form', artifactType: 'FORM' });
await patchCheck('activate canvas project', `/designer-canvas/projects/${projId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const nodeId = await createCheck('create canvas node', '/designer-canvas/nodes', { projectId: projId, nodeKey: 'q1', nodeType: 'QUESTION', label: 'BP?', configJson: '{}', x: 10, y: 20 });
await patchCheck('inactivate canvas node', `/designer-canvas/nodes/${nodeId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const edgeId = await createCheck('create canvas edge', '/designer-canvas/edges', { projectId: projId, sourceKey: 'q1', targetKey: 'q2', conditionJson: '{}' });
await patchCheck('inactivate canvas edge', `/designer-canvas/edges/${edgeId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
await createCheck('validate canvas project', '/designer-canvas/validations', { projectId: projId, result: 'PASS', errorsJson: '[]' });
const snapId = await createCheck('create canvas snapshot', '/designer-canvas/snapshots', { projectId: projId, snapshotJson: '{}', version: 1, status: 'RESTORED' });
check('canvas snapshot created', Boolean(snapId));
const pubId = await createCheck('publish canvas project', '/designer-canvas/publishes', { projectId: projId, version: 1, status: 'ROLLED_BACK', publishedBy: actor, publishedAt: nowIso });
check('canvas publish created', Boolean(pubId));
await summaryCheck('designer canvas summary', '/designer-canvas/summary');

// 4. AI execution
const provId = await createCheck('create AI provider', '/ai-execution/providers', { providerCode: `QA-LOCAL-${stamp}`, providerType: 'LOCAL', modelName: 'rule-based', status: 'ACTIVE' });
await patchCheck('inactivate AI provider', `/ai-execution/providers/${provId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const runId = await createCheck('create AI prompt run', '/ai-execution/runs', { providerId: provId, runType: 'PROMPT', inputRef: `IN-${stamp}`, inputText: 'Summarize patient fever' });
await patchCheck('complete AI prompt run', `/ai-execution/runs/${runId}/status`, { status: 'COMPLETED', outputText: 'Deterministic summary' }, 'COMPLETED');
const docId = await createCheck('create RAG document', '/ai-execution/rag-documents', { docCode: `QA-DOC-${stamp}`, title: 'Sepsis guideline', sourceRef: 'ICMR', content: 'Sepsis bundle lactate antibiotics', status: 'INDEXED' });
await patchCheck('archive RAG document', `/ai-execution/rag-documents/${docId}/status`, { status: 'ARCHIVED' }, 'ARCHIVED');
const chunkId = await createCheck('create RAG chunk', '/ai-execution/rag-chunks', { documentId: docId, chunkNo: 1, chunkText: 'Sepsis bundle lactate antibiotics', tokenCount: 5 });
await createCheck('record RAG retrieval', '/ai-execution/retrievals', { runId, chunkId, queryText: 'sepsis lactate', score: 0.92, status: 'RETRIEVED' });
const asrId = await createCheck('create ASR job', '/ai-execution/asr-jobs', { runId, patientId, languageCode: 'hi', audioRef: `AUD-${stamp}`, inputText: 'Patient has fever' });
await patchCheck('transcribe ASR job', `/ai-execution/asr-jobs/${asrId}/status`, { status: 'TRANSCRIBED', transcript: 'Patient has fever' }, 'TRANSCRIBED');
await listCheck('AI execution audit', '/ai-execution/audit');
await summaryCheck('AI execution summary', '/ai-execution/summary');

// 5. Ops runner
const tgtId = await createCheck('create ops target', '/ops-runner/targets', { targetCode: `QA-TGT-${stamp}`, name: 'QA Backup', targetType: 'BACKUP', endpointUrl: 'https://backup.local' });
await patchCheck('inactivate ops target', `/ops-runner/targets/${tgtId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const jobId = await createCheck('create ops job', '/ops-runner/jobs', { jobCode: `QA-JOB-${stamp}`, jobName: 'Nightly backup', targetId: tgtId, jobType: 'BACKUP', payloadJson: '{}', requestedBy: actor });
await patchCheck('complete ops job', `/ops-runner/jobs/${jobId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
const stepId = await createCheck('create ops step', '/ops-runner/steps', { jobId, stepOrder: 1, stepName: 'Precheck', output: 'ok' });
await patchCheck('complete ops step', `/ops-runner/steps/${stepId}/status`, { status: 'COMPLETED', output: 'ok' }, 'COMPLETED');
await createCheck('record ops callback', '/ops-runner/callbacks', { jobId, callbackRef: `CB-${stamp}`, payload: '{}' });
const schId = await createCheck('create ops schedule', '/ops-runner/schedules', { jobCode: 'QA-JOB', cronExpr: '0 2 * * *' });
await patchCheck('inactivate ops schedule', `/ops-runner/schedules/${schId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
await createCheck('attach ops evidence', '/ops-runner/evidence', { jobId, evidenceType: 'LOG', evidenceRef: `EV-${stamp}` });
await summaryCheck('ops runner summary', '/ops-runner/summary');

// 6. ERP adapter
const connId = await createCheck('create ERP connection', '/erp-adapter/connections', { erpName: 'TALLY', endpointUrl: 'https://erp.local', credentialRef: 'vault://erp', status: 'ACTIVE' });
await patchCheck('inactivate ERP connection', `/erp-adapter/connections/${connId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const batchId = await createCheck('create export batch', '/erp-adapter/export-batches', { connectionId: connId, batchCode: `EXP-${stamp}`, exportType: 'GL', payloadJson: '{}' });
await patchCheck('export batch', `/erp-adapter/export-batches/${batchId}/status`, { status: 'EXPORTED', payloadJson: '{"ok":true}' }, 'EXPORTED');
const gstId = await createCheck('create GST submission', '/erp-adapter/gst-submissions', { invoiceRef: `INV-${stamp}`, hsnSac: '9993', taxableInr: 10000, gstInr: 1200 });
await patchCheck('submit GST submission', `/erp-adapter/gst-submissions/${gstId}/status`, { status: 'SUBMITTED', irn: `IRN-${stamp}` }, 'ACCEPTED');
const irpId = await createCheck('create IRP attempt', '/erp-adapter/irp-attempts', { gstSubmissionId: gstId, attemptNo: 1, responseJson: '{}', status: 'PENDING', attemptedAt: nowIso });
await patchCheck('succeed IRP attempt', `/erp-adapter/irp-attempts/${irpId}/status`, { status: 'SUCCESS', responseJson: '{"ack":true}' }, 'SUCCESS');
const tdsId = await createCheck('create TDS submission', '/erp-adapter/tds-submissions', { quarter: 'Q3', deducteeCount: 20, tdsInr: 50000, challanRef: `CH-${stamp}` });
await patchCheck('file TDS submission', `/erp-adapter/tds-submissions/${tdsId}/status`, { status: 'FILED', challanRef: `CH-${stamp}` }, 'FILED');
const filId = await createCheck('create filing attempt', '/erp-adapter/filing-attempts', { filingType: 'GST', referenceRef: `REF-${stamp}`, responseJson: '{}', status: 'PENDING', attemptedAt: nowIso });
await patchCheck('succeed filing attempt', `/erp-adapter/filing-attempts/${filId}/status`, { status: 'SUCCESS', responseJson: '{"ok":true}' }, 'SUCCESS');
const erpRecId = await createCheck('create ERP reconciliation', '/erp-adapter/reconciliations', { connectionId: connId, period: '2026-12', sentCount: 10, receivedCount: 10, mismatchCount: 0 });
await patchCheck('reconcile ERP', `/erp-adapter/reconciliations/${erpRecId}/status`, { status: 'RECONCILED', mismatchCount: 0 }, 'RECONCILED');
await summaryCheck('ERP adapter summary', '/erp-adapter/summary');

// 7. Provider ops
const pAccId = await createCheck('create provider account', '/provider-ops/accounts', { providerType: 'WHATSAPP', providerName: 'QA WA', endpointUrl: 'https://wa.local', credentialRef: 'vault://wa', status: 'ACTIVE' });
await patchCheck('inactivate provider account', `/provider-ops/accounts/${pAccId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const msgId = await createCheck('create provider message', '/provider-ops/messages', { providerAccountId: pAccId, patientId, channel: 'WHATSAPP', templateCode: 'APPT_REMINDER', languageCode: 'hi', recipient: '9999999999', body: 'Reminder' });
await patchCheck('send provider message', `/provider-ops/messages/${msgId}/status`, { status: 'SENT' }, 'SENT');
const attId = await createCheck('create send attempt', '/provider-ops/attempts', { messageId: msgId, attemptNo: 1, responseJson: '{}', status: 'SUCCESS', attemptedAt: nowIso });
await patchCheck('fail send attempt', `/provider-ops/attempts/${attId}/status`, { status: 'FAILED', responseJson: '{"err":true}' }, 'FAILED');
const pcbId = await createCheck('create provider callback', '/provider-ops/callbacks', { providerType: 'WHATSAPP', callbackRef: `CB-${stamp}`, payload: '{}' });
await patchCheck('process provider callback', `/provider-ops/callbacks/${pcbId}/status`, { status: 'PROCESSED' }, 'PROCESSED');
const upiId = await createCheck('create UPI QR', '/provider-ops/upi-qr', { patientId, invoiceRef: `INV-${stamp}`, amountInr: 500 });
await patchCheck('pay UPI QR', `/provider-ops/upi-qr/${upiId}/status`, { status: 'PAID', paidAt: nowIso }, 'PAID');
const abhaId = await createCheck('create ABHA OAuth session', '/provider-ops/abha-sessions', { patientId, abhaAddress: `qa${stamp}@abdm`, stateToken: `ST-${stamp}` });
await patchCheck('link ABHA OAuth session', `/provider-ops/abha-sessions/${abhaId}/status`, { status: 'LINKED', abhaAddress: `qa${stamp}@abdm` }, 'LINKED');
const ivrId = await createCheck('create IVR call', '/provider-ops/ivr-calls', { patientId, phone: '9999999999', languageCode: 'hi', purpose: 'APPOINTMENT' });
await patchCheck('complete IVR call', `/provider-ops/ivr-calls/${ivrId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
await summaryCheck('provider ops summary', '/provider-ops/summary');

// 8. Scan ops
const scanDevId = await createCheck('create scanner device', '/scan-ops/scanners', { deviceCode: `SCN-${stamp}`, location: 'ICU', scannerType: 'BCMA' });
await patchCheck('inactivate scanner device', `/scan-ops/scanners/${scanDevId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const scanId = await createCheck('record barcode scan', '/scan-ops/scans', { scannerId: scanDevId, patientId, scanType: 'WRISTBAND', scannedCode: `WB-${stamp}`, result: 'MATCH', scannedBy: actor });
await patchCheck('verify barcode scan', `/scan-ops/scans/${scanId}/status`, { status: 'VERIFIED' }, 'VERIFIED');
const ltId = await createCheck('create label template', '/scan-ops/label-templates', { templateCode: `QA-LBL-${stamp}`, name: 'Wristband', labelType: 'WRISTBAND', format: 'ZPL' });
await patchCheck('inactivate label template', `/scan-ops/label-templates/${ltId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const pjId = await createCheck('create label print job', '/scan-ops/print-jobs', { templateId: ltId, patientId, referenceRef: `REF-${stamp}`, copies: 1 });
await patchCheck('print label job', `/scan-ops/print-jobs/${pjId}/status`, { status: 'PRINTED', printedBy: actor }, 'PRINTED');
const wbId = await createCheck('print wristband', '/scan-ops/wristbands', { patientId, bandCode: `WB-${stamp}` });
await patchCheck('void wristband', `/scan-ops/wristbands/${wbId}/status`, { status: 'VOID' }, 'VOID');
const spId = await createCheck('print specimen label', '/scan-ops/specimen-labels', { patientId, specimenRef: `SP-${stamp}`, barcode: `BC-${stamp}` });
await patchCheck('void specimen label', `/scan-ops/specimen-labels/${spId}/status`, { status: 'VOID' }, 'VOID');
const statId = await createCheck('queue statutory print', '/scan-ops/statutory-prints', { printType: 'MLC', referenceRef: `MLC-${stamp}` });
await patchCheck('print statutory form', `/scan-ops/statutory-prints/${statId}/status`, { status: 'PRINTED' }, 'PRINTED');
await summaryCheck('scan ops summary', '/scan-ops/summary');

// 9. Mobile shell
const shellId = await createCheck('create mobile shell config', '/mobile-shell/configs', { appName: 'Squamed Mobile', audience: 'STAFF', themeColor: '#0f766e', offlineEnabled: true });
await patchCheck('inactivate mobile shell config', `/mobile-shell/configs/${shellId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const navId = await createCheck('create mobile nav item', '/mobile-shell/nav-items', { shellId, label: 'Home', routePath: '/dashboard', icon: 'home', position: 1, roleScope: 'ALL' });
await patchCheck('inactivate mobile nav item', `/mobile-shell/nav-items/${navId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const cmId = await createCheck('create cache manifest', '/mobile-shell/cache-manifests', { shellId, resourcePath: '/dashboard', cacheStrategy: 'NETWORK_FIRST' });
await patchCheck('inactivate cache manifest', `/mobile-shell/cache-manifests/${cmId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const ipId = await createCheck('create install prompt', '/mobile-shell/install-prompts', { platform: 'ANDROID', promptText: 'Install Squamed' });
await patchCheck('inactivate install prompt', `/mobile-shell/install-prompts/${ipId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const prId = await createCheck('register mobile push', '/mobile-shell/push-registrations', { userId: actor, platform: 'WEB', endpointRef: `EP-${stamp}` });
await patchCheck('revoke mobile push', `/mobile-shell/push-registrations/${prId}/status`, { status: 'REVOKED' }, 'REVOKED');
const thId = await createCheck('create mobile theme', '/mobile-shell/themes', { themeCode: `QA-TH-${stamp}`, primaryColor: '#0f766e' });
await patchCheck('inactivate mobile theme', `/mobile-shell/themes/${thId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
await summaryCheck('mobile shell summary', '/mobile-shell/summary');

// 10. Locales plus
const locId = await createCheck('create locale', '/locales-plus/locales', { localeCode: 'xx-qa', languageName: 'QA Language', nativeName: 'QA', rtl: false, coveragePct: 50 });
await patchCheck('activate locale', `/locales-plus/locales/${locId}/status`, { status: 'ACTIVE' }, 'ACTIVE');
const bunId = await createCheck('create translation bundle', '/locales-plus/bundles', { localeCode: 'pa', namespace: 'shell', bundleJson: '{}' });
await patchCheck('publish translation bundle', `/locales-plus/bundles/${bunId}/status`, { status: 'PUBLISHED' }, 'PUBLISHED');
const arId = await createCheck('create a11y rule', '/locales-plus/a11y-rules', { ruleCode: `QA-A11Y-${stamp}`, standard: 'WCAG_2_2', description: 'Contrast' });
await patchCheck('inactivate a11y rule', `/locales-plus/a11y-rules/${arId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const afId = await createCheck('create a11y fix', '/locales-plus/a11y-fixes', { pageRef: '/dashboard', issue: 'Contrast', fixSummary: 'Adjusted colors' });
await patchCheck('fix a11y issue', `/locales-plus/a11y-fixes/${afId}/status`, { status: 'FIXED', fixSummary: 'Adjusted', fixedBy: actor }, 'FIXED');
const llId = await createCheck('create low-literacy asset', '/locales-plus/low-literacy', { topic: 'Diabetes diet', localeCode: 'hi', iconMode: true, audioRef: `AUD-${stamp}` });
await patchCheck('publish low-literacy asset', `/locales-plus/low-literacy/${llId}/status`, { status: 'PUBLISHED' }, 'PUBLISHED');
const lpId = await createCheck('set language preference', '/locales-plus/language-prefs', { userId: actor, localeCode: 'hi' });
await patchCheck('deactivate language preference', `/locales-plus/language-prefs/${lpId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
await summaryCheck('locales plus summary', '/locales-plus/summary');

// 11. Patient 360 plus
await createCheck('record section view', '/patient-360/section-views', { patientId, sectionCode: 'summary', viewedBy: actor });
const gapId = await createCheck('create care gap', '/patient-360/care-gaps', { patientId, gapType: 'SCREENING', description: 'BP screening', dueDate: future });
await patchCheck('resolve care gap', `/patient-360/care-gaps/${gapId}/status`, { status: 'RESOLVED' }, 'RESOLVED');
const sumId = await createCheck('generate patient summary', '/patient-360/summaries', { patientId, summaryJson: '{"qa":true}', status: 'FRESH' });
await patchCheck('mark summary stale', `/patient-360/summaries/${sumId}/status`, { status: 'STALE' }, 'STALE');
await createCheck('record timeline event', '/patient-360/timeline-events', { patientId, eventType: 'ADMISSION', title: 'Admitted', detail: 'QA', occurredAt: nowIso });
const ov = await request('GET', `/patient-360/patient/${patientId}/overview`, admin);
check('patient 360 overview', ov.status === 200 && ov.json?.data != null, `${ov.status} ${ov.text.slice(0, 120)}`);
await summaryCheck('patient 360 plus summary', '/patient-360/summary');

// 12. Deep links
const dlId = await createCheck('create deep link route', '/deep-links/routes', { routePath: `/qa-route-${stamp}`, targetPath: '/dashboard', routeGroup: 'DEPARTMENT' });
await patchCheck('inactivate deep link route', `/deep-links/routes/${dlId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
await createCheck('record specialty page view', '/deep-links/specialty-views', { specialtyCode: 'cardiology', patientId, viewedBy: actor });
const shcId = await createCheck('create department shortcut', '/deep-links/shortcuts', { shortcutCode: `QA-SH-${stamp}`, label: 'QA Shortcut', targetPath: '/dashboard', roleScope: 'ALL' });
await patchCheck('inactivate department shortcut', `/deep-links/shortcuts/${shcId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
await summaryCheck('deep links summary', '/deep-links/summary');

// 13. Sandbox runner
const epId = await createCheck('create sandbox endpoint', '/sandbox-runner/endpoints', { endpointCode: `QA-EP-${stamp}`, name: 'QA API', baseUrl: 'https://sandbox.local', authRef: 'vault://sandbox' });
await patchCheck('inactivate sandbox endpoint', `/sandbox-runner/endpoints/${epId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const caseId = await createCheck('create sandbox test case', '/sandbox-runner/cases', { caseCode: `QA-TC-${stamp}`, name: 'Health check', endpointId: epId, method: 'GET', path: '/health', expectedStatus: 200, assertionsJson: '{}' });
await patchCheck('inactivate sandbox test case', `/sandbox-runner/cases/${caseId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const sRunId = await createCheck('queue sandbox test run', '/sandbox-runner/runs', { caseId });
await patchCheck('pass sandbox test run', `/sandbox-runner/runs/${sRunId}/status`, { status: 'PASSED' }, 'PASSED');
await createCheck('attach sandbox evidence', '/sandbox-runner/evidence', { runId: sRunId, evidenceRef: `EV-${stamp}` });
const sSchId = await createCheck('create sandbox schedule', '/sandbox-runner/schedules', { suiteCode: 'QA-SUITE', cronExpr: '0 3 * * *' });
await patchCheck('inactivate sandbox schedule', `/sandbox-runner/schedules/${sSchId}/status`, { status: 'INACTIVE' }, 'INACTIVE');
const certId = await createCheck('create sandbox certificate', '/sandbox-runner/certificates', { suiteCode: 'QA-SUITE', certificateRef: `CERT-${stamp}`, validUntil: future, issuedBy: actor });
await patchCheck('certify sandbox', `/sandbox-runner/certificates/${certId}/status`, { status: 'CERTIFIED' }, 'CERTIFIED');
await summaryCheck('sandbox runner summary', '/sandbox-runner/summary');

// 14. Telehealth
const vsId = await createCheck('schedule video session', '/telehealth/video-sessions', { patientId, doctorId: actor, sessionType: 'TELECONSULT', roomRef: `ROOM-${stamp}`, scheduledAt: nowIso });
await patchCheck('start video session', `/telehealth/video-sessions/${vsId}/status`, { status: 'IN_PROGRESS' }, 'IN_PROGRESS');
const callId = await createCheck('queue telephony call', '/telehealth/calls', { patientId, phone: '9999999999', callType: 'REMINDER', languageCode: 'hi', providerRef: `CALL-${stamp}` });
await patchCheck('complete telephony call', `/telehealth/calls/${callId}/status`, { status: 'COMPLETED' }, 'COMPLETED');
const enrId = await createCheck('enroll remote monitoring', '/telehealth/enrollments', { patientId, conditionName: 'Hypertension', deviceType: 'BP_MONITOR' });
await patchCheck('pause remote monitoring', `/telehealth/enrollments/${enrId}/status`, { status: 'PAUSED' }, 'PAUSED');
const rdId = await createCheck('record remote reading', '/telehealth/readings', { enrollmentId: enrId, patientId, metricName: 'BP_SYS', metricValue: 150, unit: 'mmHg', recordedAt: nowIso });
await patchCheck('flag remote reading', `/telehealth/readings/${rdId}/status`, { status: 'FLAGGED' }, 'FLAGGED');
const vrecId = await createCheck('create video recording', '/telehealth/recordings', { sessionId: vsId, recordingRef: `REC-${stamp}`, consentRef: `CON-${stamp}` });
await patchCheck('delete video recording', `/telehealth/recordings/${vrecId}/status`, { status: 'DELETED' }, 'DELETED');
const cbId = await createCheck('create call callback', '/telehealth/callbacks', { callId, callbackRef: `CB-${stamp}` });
await patchCheck('receive call callback', `/telehealth/callbacks/${cbId}/status`, { status: 'RECEIVED' }, 'RECEIVED');
const tcId = await createCheck('capture telehealth consent', '/telehealth/consents', { patientId, sessionId: vsId, languageCode: 'hi' });
await patchCheck('verify telehealth consent', `/telehealth/consents/${tcId}/status`, { status: 'VERIFIED' }, 'VERIFIED');
await summaryCheck('telehealth summary', '/telehealth/summary');

// Permission scoping
const viewerOps = await request('POST', '/ops-runner/targets', viewer, { targetCode: 'DENY', name: 'denied', targetType: 'BACKUP' });
check('viewer ops runner write denied', [401, 403].includes(viewerOps.status), `${viewerOps.status}`);
const viewerAi = await request('POST', '/ai-execution/providers', viewer, { providerCode: 'DENY', providerType: 'LOCAL' });
check('viewer ai execution write denied', [401, 403].includes(viewerAi.status), `${viewerAi.status}`);

console.log(`\n${passed} passed, ${failed} failed`);
process.exit(failed === 0 ? 0 : 1);
