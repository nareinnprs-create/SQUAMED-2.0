'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';
import { PatientPicker, type PatientOption } from '@/components/patient-picker';

type Row = Record<string, unknown>;

export function DpdpOperationsPanel({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [summary, setSummary] = useState<Row | null>(null);
  const [notices, setNotices] = useState<Row[]>([]);
  const [acks, setAcks] = useState<Row[]>([]);
  const [breaches, setBreaches] = useState<Row[]>([]);
  const [rules, setRules] = useState<Row[]>([]);
  const [dpias, setDpias] = useState<Row[]>([]);
  const [cmStatus, setCmStatus] = useState<Row | null>(null);
  const [cmSyncs, setCmSyncs] = useState<Row[]>([]);
  const [runs, setRuns] = useState<Row[]>([]);
  const [breachAlerts, setBreachAlerts] = useState<Row[]>([]);
  const [breachEvents, setBreachEvents] = useState<Row[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [ackPatient, setAckPatient] = useState<PatientOption | null>(null);
  const [cmPatient, setCmPatient] = useState<PatientOption | null>(null);
  const [cmConsents, setCmConsents] = useState<Row[]>([]);
  const [cmConsentId, setCmConsentId] = useState('');
  const [cmAction, setCmAction] = useState('REGISTER');
  const [breachWorkflow, setBreachWorkflow] = useState({
    breachId: '',
    action: 'escalate',
    dpoName: '',
    dpoEmail: '',
    dpoContact: '',
    referenceNo: '',
    notifiedCount: '',
    rootCause: '',
    remediation: '',
    note: '',
  });

  const [noticeForm, setNoticeForm] = useState({ code: '', title: '', purpose: '', language: 'en', content: '', status: 'DRAFT' });
  const [ackNoticeId, setAckNoticeId] = useState('');
  const [breachForm, setBreachForm] = useState({ title: '', description: '', affectedCount: '', severity: 'MEDIUM', remediation: '' });
  const [ruleForm, setRuleForm] = useState({ recordType: '', retentionMonths: '36', legalBasis: '', disposition: 'ANONYMIZE', notes: '' });
  const [dpiaForm, setDpiaForm] = useState({ title: '', processingPurpose: '', dataCategories: '', riskLevel: 'MEDIUM', mitigations: '', owner: '' });

  const load = useCallback(async () => {
    try {
      const [sum, ns, ac, br, ru, dp, cms, cmsy, rn, ba] = await Promise.all([
        apiFetch<Row>('/dpdp/consent-manager/summary').catch(() => null),
        apiFetch<Row[]>('/dpdp/notices').catch(() => [] as Row[]),
        apiFetch<Row[]>('/dpdp/notices/acknowledgements').catch(() => [] as Row[]),
        apiFetch<Row[]>('/dpdp/breaches').catch(() => [] as Row[]),
        apiFetch<Row[]>('/dpdp/retention-rules').catch(() => [] as Row[]),
        apiFetch<Row[]>('/dpdp/dpias').catch(() => [] as Row[]),
        apiFetch<Row>('/dpdp/consent-manager/status').catch(() => null),
        apiFetch<Row[]>('/dpdp/consent-manager/syncs').catch(() => [] as Row[]),
        apiFetch<Row[]>('/dpdp/retention-runs').catch(() => [] as Row[]),
        apiFetch<Row[]>('/dpdp/breaches/alerts').catch(() => [] as Row[]),
      ]);
      setSummary(sum);
      setNotices(Array.isArray(ns) ? ns : []);
      setAcks(Array.isArray(ac) ? ac : []);
      setBreaches(Array.isArray(br) ? br : []);
      setRules(Array.isArray(ru) ? ru : []);
      setDpias(Array.isArray(dp) ? dp : []);
      setCmStatus(cms);
      setCmSyncs(Array.isArray(cmsy) ? cmsy : []);
      setRuns(Array.isArray(rn) ? rn : []);
      setBreachAlerts(Array.isArray(ba) ? ba : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load DPDP operations');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function act(action: () => Promise<unknown>, message: string) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await action();
      setNotice(message);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Action failed');
    } finally {
      setBusy(false);
    }
  }

  async function createNotice() {
    await act(
      () =>
        apiFetch('/dpdp/notices', {
          method: 'POST',
          body: JSON.stringify({ ...noticeForm, code: noticeForm.code.trim(), title: noticeForm.title.trim(), purpose: noticeForm.purpose.trim(), content: noticeForm.content.trim() }),
        }),
      'Privacy notice saved',
    );
    setNoticeForm({ code: '', title: '', purpose: '', language: 'en', content: '', status: 'DRAFT' });
  }

  async function acknowledgeNotice() {
    if (!ackPatient || !ackNoticeId) return;
    await act(
      () => apiFetch(`/dpdp/notices/${ackNoticeId}/acknowledge`, { method: 'POST', body: JSON.stringify({ patientId: ackPatient.id, channel: 'in_person' }) }),
      'Notice acknowledgement recorded',
    );
  }

  async function createBreach() {
    await act(
      () =>
        apiFetch('/dpdp/breaches', {
          method: 'POST',
          body: JSON.stringify({
            title: breachForm.title.trim(),
            description: breachForm.description.trim() || undefined,
            affectedCount: breachForm.affectedCount ? Number(breachForm.affectedCount) : 0,
            severity: breachForm.severity,
            remediation: breachForm.remediation.trim() || undefined,
          }),
        }),
      'Breach notification recorded',
    );
    setBreachForm({ title: '', description: '', affectedCount: '', severity: 'MEDIUM', remediation: '' });
  }

  async function createRule() {
    await act(
      () =>
        apiFetch('/dpdp/retention-rules', {
          method: 'POST',
          body: JSON.stringify({
            recordType: ruleForm.recordType.trim(),
            retentionMonths: Number(ruleForm.retentionMonths),
            legalBasis: ruleForm.legalBasis.trim() || undefined,
            disposition: ruleForm.disposition,
            notes: ruleForm.notes.trim() || undefined,
          }),
        }),
      'Retention rule saved',
    );
    setRuleForm({ recordType: '', retentionMonths: '36', legalBasis: '', disposition: 'ANONYMIZE', notes: '' });
  }

  async function toggleRule(row: Row) {
    await act(
      () => apiFetch(`/dpdp/retention-rules/${String(row.id)}`, { method: 'PATCH', body: JSON.stringify({ active: !row.active }) }),
      'Retention rule updated',
    );
  }

  async function createDpia() {
    await act(
      () =>
        apiFetch('/dpdp/dpias', {
          method: 'POST',
          body: JSON.stringify({
            title: dpiaForm.title.trim(),
            processingPurpose: dpiaForm.processingPurpose.trim(),
            dataCategories: dpiaForm.dataCategories.trim() || undefined,
            riskLevel: dpiaForm.riskLevel,
            mitigations: dpiaForm.mitigations.trim() || undefined,
            owner: dpiaForm.owner.trim() || undefined,
          }),
        }),
      'DPIA saved',
    );
    setDpiaForm({ title: '', processingPurpose: '', dataCategories: '', riskLevel: 'MEDIUM', mitigations: '', owner: '' });
  }

  async function updateDpia(row: Row, status: string) {
    await act(() => apiFetch(`/dpdp/dpias/${String(row.id)}`, { method: 'PATCH', body: JSON.stringify({ status }) }), `DPIA marked ${status}`);
  }

  async function loadConsentsForPatient(patient: PatientOption | null) {
    setCmPatient(patient);
    setCmConsentId('');
    if (!patient) {
      setCmConsents([]);
      return;
    }
    try {
      const rows = await apiFetch<Row[]>(`/consents?patientId=${encodeURIComponent(patient.id)}`).catch(() => [] as Row[]);
      setCmConsents(Array.isArray(rows) ? rows : []);
    } catch {
      setCmConsents([]);
    }
  }

  async function syncConsent() {
    if (!cmConsentId) return;
    await act(
      () =>
        apiFetch('/dpdp/consent-manager/sync', {
          method: 'POST',
          body: JSON.stringify({ consentId: cmConsentId, action: cmAction }),
        }),
      `Consent-manager ${cmAction} sync recorded`,
    );
  }

  async function runRetention() {
    await act(() => apiFetch('/dpdp/retention-rules/run', { method: 'POST', body: '{}' }), 'Retention job executed');
  }

  async function loadBreachEvents(breachId: string) {
    setBreachWorkflow({ ...breachWorkflow, breachId });
    if (!breachId) {
      setBreachEvents([]);
      return;
    }
    try {
      const rows = await apiFetch<Row[]>(`/dpdp/breaches/${breachId}/events`).catch(() => [] as Row[]);
      setBreachEvents(Array.isArray(rows) ? rows : []);
    } catch {
      setBreachEvents([]);
    }
  }

  async function submitBreachWorkflow() {
    if (!breachWorkflow.breachId) return;
    const id = breachWorkflow.breachId;
    const action = breachWorkflow.action;
    await act(
      () =>
        apiFetch(`/dpdp/breaches/${id}/${action}`, {
          method: 'POST',
          body: JSON.stringify({
            dpoName: breachWorkflow.dpoName.trim() || undefined,
            dpoEmail: breachWorkflow.dpoEmail.trim() || undefined,
            dpoContact: breachWorkflow.dpoContact.trim() || undefined,
            referenceNo: breachWorkflow.referenceNo.trim() || undefined,
            notifiedCount: breachWorkflow.notifiedCount ? Number(breachWorkflow.notifiedCount) : undefined,
            rootCause: breachWorkflow.rootCause.trim() || undefined,
            remediation: breachWorkflow.remediation.trim() || undefined,
            note: breachWorkflow.note.trim() || undefined,
          }),
        }),
      `Breach workflow step ${action} recorded`,
    );
    await loadBreachEvents(id);
  }

  return (
    <Stack gap={16}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>DPDP consent manager summary</h2>
        {summary ? (
          <div style={{ display: 'flex', gap: 16, flexWrap: 'wrap', fontSize: 13 }}>
            <span>Total consents: <strong>{String(summary.totalConsents ?? 0)}</strong></span>
            <span>Active notices: <strong>{String(summary.activeNotices ?? 0)}</strong></span>
            <span>Notice acknowledgements: <strong>{String(summary.noticeAcknowledgements ?? 0)}</strong></span>
            <span>Open rights requests: <strong>{String(summary.openRightsRequests ?? 0)}</strong></span>
          </div>
        ) : (
          <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Summary unavailable.</span>
        )}
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Privacy notices</h2>
        <Can anyOf="dpdp:manage:dpdp">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 130 }}>
              <Input label="Code" value={noticeForm.code} onChange={(e) => setNoticeForm({ ...noticeForm, code: e.target.value })} />
            </div>
            <div style={{ width: 200 }}>
              <Input label="Title" value={noticeForm.title} onChange={(e) => setNoticeForm({ ...noticeForm, title: e.target.value })} />
            </div>
            <div style={{ width: 180 }}>
              <Input label="Purpose" value={noticeForm.purpose} onChange={(e) => setNoticeForm({ ...noticeForm, purpose: e.target.value })} />
            </div>
            <div style={{ width: 90 }}>
              <Select label="Language" value={noticeForm.language} onChange={(e) => setNoticeForm({ ...noticeForm, language: e.target.value })}>
                {['en', 'hi', 'ta', 'te', 'kn', 'ml', 'mr', 'bn', 'gu', 'pa', 'or', 'as', 'ur'].map((lang) => (
                  <option key={lang} value={lang}>
                    {lang}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ flex: 1, minWidth: 220 }}>
              <Input label="Content" value={noticeForm.content} onChange={(e) => setNoticeForm({ ...noticeForm, content: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!noticeForm.code.trim() || !noticeForm.title.trim() || !noticeForm.purpose.trim() || !noticeForm.content.trim()} onClick={() => void createNotice()}>
              Save notice
            </Button>
          </Stack>
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 300 }}>
              <PatientPicker apiFetch={apiFetch} label="Acknowledge for patient" value={ackPatient} onSelect={setAckPatient} onClear={() => setAckPatient(null)} />
            </div>
            <div style={{ width: 280 }}>
              <Select label="Active notice" value={ackNoticeId} onChange={(e) => setAckNoticeId(e.target.value)}>
                <option value="">Select notice</option>
                {notices.filter((n) => n.status === 'ACTIVE').map((n) => (
                  <option key={String(n.id)} value={String(n.id)}>
                    {String(n.code)} v{String(n.noticeVersion)} ({String(n.language)})
                  </option>
                ))}
              </Select>
            </div>
            <Button variant="outline" loading={busy} disabled={!ackPatient || !ackNoticeId} onClick={() => void acknowledgeNotice()}>
              Record acknowledgement
            </Button>
          </Stack>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Code</TableHead>
              <TableHead>Title</TableHead>
              <TableHead>Purpose</TableHead>
              <TableHead>Version</TableHead>
              <TableHead>Language</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {notices.length === 0 ? (
              <TableRow>
                <TableCell>No notices.</TableCell>
              </TableRow>
            ) : (
              notices.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.code ?? '')}</TableCell>
                  <TableCell>{String(row.title ?? '')}</TableCell>
                  <TableCell>{String(row.purpose ?? '')}</TableCell>
                  <TableCell>{String(row.noticeVersion ?? '')}</TableCell>
                  <TableCell>{String(row.language ?? '')}</TableCell>
                  <TableCell>{String(row.status ?? '')}</TableCell>
                  <TableCell>
                    <Can anyOf="dpdp:manage:dpdp">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {row.status !== 'ACTIVE' ? (
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void act(() => apiFetch(`/dpdp/notices/${String(row.id)}`, { method: 'PATCH', body: JSON.stringify({ status: 'ACTIVE' }) }), 'Notice published')}>
                            Publish
                          </Button>
                        ) : (
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void act(() => apiFetch(`/dpdp/notices/${String(row.id)}`, { method: 'PATCH', body: JSON.stringify({ status: 'RETIRED' }) }), 'Notice retired')}>
                            Retire
                          </Button>
                        )}
                      </div>
                    </Can>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
        {acks.length > 0 ? (
          <div style={{ marginTop: 10, fontSize: 12, color: 'var(--sq-fg-muted)' }}>
            Latest acknowledgement: patient {String(acks[0].patientId).slice(0, 8)} on {acks[0].acknowledgedAt ? new Date(String(acks[0].acknowledgedAt)).toLocaleString() : '-'}
          </div>
        ) : null}
      </ContentPanel>

      <ContentPanel>
        <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, flexWrap: 'wrap', alignItems: 'center', marginBottom: 10 }}>
          <h2 style={{ margin: 0, fontSize: 16 }}>Consent-manager integration hook</h2>
          {cmStatus ? (
            <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
              Mode {String(cmStatus.mode ?? 'SANDBOX')} · URL configured: {cmStatus.urlConfigured ? 'yes' : 'no'} · API key configured: {cmStatus.apiKeyConfigured ? 'yes' : 'no'}
            </span>
          ) : null}
        </div>
        <Can anyOf="dpdp:manage:dpdp">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 280 }}>
              <PatientPicker apiFetch={apiFetch} label="Patient" value={cmPatient} onSelect={(p) => void loadConsentsForPatient(p)} onClear={() => void loadConsentsForPatient(null)} />
            </div>
            <div style={{ width: 260 }}>
              <Select label="Consent" value={cmConsentId} onChange={(e) => setCmConsentId(e.target.value)}>
                <option value="">Select consent</option>
                {cmConsents.map((c) => (
                  <option key={String(c.id)} value={String(c.id)}>
                    {String(c.consentType ?? 'general')} · {String(c.purpose ?? '')} · {String(c.status ?? '')} ({String(c.id).slice(0, 8)})
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 140 }}>
              <Select label="Action" value={cmAction} onChange={(e) => setCmAction(e.target.value)}>
                {['REGISTER', 'UPDATE', 'WITHDRAW', 'REVOKE'].map((a) => (
                  <option key={a} value={a}>
                    {a}
                  </option>
                ))}
              </Select>
            </div>
            <Button loading={busy} disabled={!cmConsentId} onClick={() => void syncConsent()}>
              Sync consent
            </Button>
          </Stack>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Consent</TableHead>
              <TableHead>Action</TableHead>
              <TableHead>Mode</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>External ref</TableHead>
              <TableHead>Synced</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {cmSyncs.length === 0 ? (
              <TableRow>
                <TableCell>No consent-manager syncs yet.</TableCell>
              </TableRow>
            ) : (
              cmSyncs.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.consentId ?? '').slice(0, 8)}</TableCell>
                  <TableCell>{String(row.action ?? '')}</TableCell>
                  <TableCell>{String(row.mode ?? '')}</TableCell>
                  <TableCell>{String(row.status ?? '')}</TableCell>
                  <TableCell>{String(row.externalRef ?? '-')}</TableCell>
                  <TableCell>{row.syncedAt ? new Date(String(row.syncedAt)).toLocaleString() : '-'}</TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Breach notification register &amp; DPO escalation</h2>
        {breachAlerts.length > 0 ? (
          <Stack gap={4} style={{ marginBottom: 10 }}>
            {breachAlerts.map((alert, index) => (
              <StatusIndicator key={`${String(alert.breachId)}-${index}`} tone="warning" label={`${String(alert.alertType)}: ${String(alert.message)}`} />
            ))}
          </Stack>
        ) : null}
        <Can anyOf="dpdp:manage:dpdp">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 200 }}>
              <Input label="Title" value={breachForm.title} onChange={(e) => setBreachForm({ ...breachForm, title: e.target.value })} />
            </div>
            <div style={{ width: 220 }}>
              <Input label="Description" value={breachForm.description} onChange={(e) => setBreachForm({ ...breachForm, description: e.target.value })} />
            </div>
            <div style={{ width: 120 }}>
              <Input label="Affected count" value={breachForm.affectedCount} onChange={(e) => setBreachForm({ ...breachForm, affectedCount: e.target.value })} />
            </div>
            <div style={{ width: 120 }}>
              <Select label="Severity" value={breachForm.severity} onChange={(e) => setBreachForm({ ...breachForm, severity: e.target.value })}>
                <option value="LOW">LOW</option>
                <option value="MEDIUM">MEDIUM</option>
                <option value="HIGH">HIGH</option>
                <option value="CRITICAL">CRITICAL</option>
              </Select>
            </div>
            <div style={{ flex: 1, minWidth: 200 }}>
              <Input label="Remediation" value={breachForm.remediation} onChange={(e) => setBreachForm({ ...breachForm, remediation: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!breachForm.title.trim()} onClick={() => void createBreach()}>
              Record breach
            </Button>
          </Stack>
          <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10, marginBottom: 12 }}>
            <div style={{ fontSize: 13, fontWeight: 600, marginBottom: 8 }}>Breach workflow</div>
            <Stack direction="row" gap={8} align="flex-end" wrap>
              <div style={{ width: 240 }}>
                <Select label="Breach" value={breachWorkflow.breachId} onChange={(e) => void loadBreachEvents(e.target.value)}>
                  <option value="">Select breach</option>
                  {breaches.map((b) => (
                    <option key={String(b.id)} value={String(b.id)}>
                      {String(b.referenceNo)} · {String(b.status)}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 180 }}>
                <Select label="Workflow action" value={breachWorkflow.action} onChange={(e) => setBreachWorkflow({ ...breachWorkflow, action: e.target.value })}>
                  <option value="escalate">Escalate to DPO</option>
                  <option value="notify-dpb">Notify DPB</option>
                  <option value="notify-principals">Notify data principals</option>
                  <option value="close">Close breach</option>
                </Select>
              </div>
              <div style={{ width: 160 }}>
                <Input label="DPO name" value={breachWorkflow.dpoName} onChange={(e) => setBreachWorkflow({ ...breachWorkflow, dpoName: e.target.value })} />
              </div>
              <div style={{ width: 180 }}>
                <Input label="DPO email" value={breachWorkflow.dpoEmail} onChange={(e) => setBreachWorkflow({ ...breachWorkflow, dpoEmail: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Input label="DPO contact" value={breachWorkflow.dpoContact} onChange={(e) => setBreachWorkflow({ ...breachWorkflow, dpoContact: e.target.value })} />
              </div>
              <div style={{ width: 170 }}>
                <Input label="DPB reference no." value={breachWorkflow.referenceNo} onChange={(e) => setBreachWorkflow({ ...breachWorkflow, referenceNo: e.target.value })} />
              </div>
              <div style={{ width: 130 }}>
                <Input label="Principals notified" value={breachWorkflow.notifiedCount} onChange={(e) => setBreachWorkflow({ ...breachWorkflow, notifiedCount: e.target.value })} />
              </div>
              <div style={{ width: 190 }}>
                <Input label="Root cause" value={breachWorkflow.rootCause} onChange={(e) => setBreachWorkflow({ ...breachWorkflow, rootCause: e.target.value })} />
              </div>
              <div style={{ width: 190 }}>
                <Input label="Remediation" value={breachWorkflow.remediation} onChange={(e) => setBreachWorkflow({ ...breachWorkflow, remediation: e.target.value })} />
              </div>
              <div style={{ width: 190 }}>
                <Input label="Note" value={breachWorkflow.note} onChange={(e) => setBreachWorkflow({ ...breachWorkflow, note: e.target.value })} />
              </div>
              <Button loading={busy} disabled={!breachWorkflow.breachId} onClick={() => void submitBreachWorkflow()}>
                Apply workflow step
              </Button>
            </Stack>
            {breachEvents.length > 0 ? (
              <div style={{ marginTop: 8 }}>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Event</TableHead>
                      <TableHead>Detail</TableHead>
                      <TableHead>When</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {breachEvents.map((ev) => (
                      <TableRow key={String(ev.id)}>
                        <TableCell>{String(ev.eventType ?? '')}</TableCell>
                        <TableCell>{String(ev.detail ?? '-')}</TableCell>
                        <TableCell>{ev.occurredAt ? new Date(String(ev.occurredAt)).toLocaleString() : '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </div>
            ) : null}
          </div>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Reference</TableHead>
              <TableHead>Title</TableHead>
              <TableHead>Affected</TableHead>
              <TableHead>Severity</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Escalation</TableHead>
              <TableHead>DPB notified</TableHead>
              <TableHead>Principals notified</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {breaches.length === 0 ? (
              <TableRow>
                <TableCell>No breach records.</TableCell>
              </TableRow>
            ) : (
              breaches.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.referenceNo ?? '')}</TableCell>
                  <TableCell>{String(row.title ?? '')}</TableCell>
                  <TableCell>{String(row.affectedCount ?? 0)}</TableCell>
                  <TableCell>{String(row.severity ?? '')}</TableCell>
                  <TableCell>{String(row.status ?? '')}</TableCell>
                  <TableCell>{row.escalatedToDpoAt ? new Date(String(row.escalatedToDpoAt)).toLocaleString() : 'Not escalated'}</TableCell>
                  <TableCell>{row.notifiedAuthorityAt ? new Date(String(row.notifiedAuthorityAt)).toLocaleString() : '-'}</TableCell>
                  <TableCell>{row.notifiedPrincipalsAt ? `${String(row.notifiedPrincipalsCount ?? 0)} at ${new Date(String(row.notifiedPrincipalsAt)).toLocaleString()}` : '-'}</TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Retention rules</h2>
        <Can anyOf="dpdp:manage:dpdp">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 180 }}>
              <Input label="Record type" value={ruleForm.recordType} onChange={(e) => setRuleForm({ ...ruleForm, recordType: e.target.value })} />
            </div>
            <div style={{ width: 120 }}>
              <Input label="Months" value={ruleForm.retentionMonths} onChange={(e) => setRuleForm({ ...ruleForm, retentionMonths: e.target.value })} />
            </div>
            <div style={{ width: 220 }}>
              <Input label="Legal basis" value={ruleForm.legalBasis} onChange={(e) => setRuleForm({ ...ruleForm, legalBasis: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Select label="Disposition" value={ruleForm.disposition} onChange={(e) => setRuleForm({ ...ruleForm, disposition: e.target.value })}>
                <option value="ANONYMIZE">ANONYMIZE</option>
                <option value="DELETE">DELETE</option>
                <option value="ARCHIVE">ARCHIVE</option>
              </Select>
            </div>
            <Button loading={busy} disabled={!ruleForm.recordType.trim() || !ruleForm.retentionMonths} onClick={() => void createRule()}>
              Add rule
            </Button>
          </Stack>
        </Can>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap', marginBottom: 10 }}>
          <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Supported record types: CONSENT, NOTICE_ACKNOWLEDGEMENT, DPDP_REQUEST, ABDM_CONSENT_ARTEFACT, ABDM_PUSH_LOG.</div>
          <Can anyOf="dpdp:manage:retention">
            <Button size="sm" loading={busy} onClick={() => void runRetention()}>
              Run retention job now
            </Button>
          </Can>
        </div>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Record type</TableHead>
              <TableHead>Months</TableHead>
              <TableHead>Legal basis</TableHead>
              <TableHead>Disposition</TableHead>
              <TableHead>Active</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {rules.length === 0 ? (
              <TableRow>
                <TableCell>No retention rules.</TableCell>
              </TableRow>
            ) : (
              rules.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.recordType ?? '')}</TableCell>
                  <TableCell>{String(row.retentionMonths ?? '')}</TableCell>
                  <TableCell>{String(row.legalBasis ?? '-')}</TableCell>
                  <TableCell>{String(row.disposition ?? '')}</TableCell>
                  <TableCell>{row.active ? 'Yes' : 'No'}</TableCell>
                  <TableCell>
                    <Can anyOf="dpdp:manage:dpdp">
                      <Button size="sm" variant="outline" loading={busy} onClick={() => void toggleRule(row)}>
                        {row.active ? 'Deactivate' : 'Activate'}
                      </Button>
                    </Can>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
        <h3 style={{ margin: '14px 0 6px', fontSize: 14 }}>Retention job runs</h3>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Run at</TableHead>
              <TableHead>Record type</TableHead>
              <TableHead>Disposition</TableHead>
              <TableHead>Candidates</TableHead>
              <TableHead>Processed</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Trigger</TableHead>
              <TableHead>Detail</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {runs.length === 0 ? (
              <TableRow>
                <TableCell>No retention runs yet.</TableCell>
              </TableRow>
            ) : (
              runs.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{row.runAt ? new Date(String(row.runAt)).toLocaleString() : '-'}</TableCell>
                  <TableCell>{String(row.recordType ?? '')}</TableCell>
                  <TableCell>{String(row.disposition ?? '')}</TableCell>
                  <TableCell>{String(row.candidates ?? 0)}</TableCell>
                  <TableCell>{String(row.processed ?? 0)}</TableCell>
                  <TableCell>{String(row.status ?? '')}</TableCell>
                  <TableCell>{String(row.triggeredBy ?? '')}</TableCell>
                  <TableCell>{String(row.detail ?? '-')}</TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>DPIA register</h2>
        <Can anyOf="dpdp:manage:dpdp">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 200 }}>
              <Input label="Title" value={dpiaForm.title} onChange={(e) => setDpiaForm({ ...dpiaForm, title: e.target.value })} />
            </div>
            <div style={{ width: 220 }}>
              <Input label="Processing purpose" value={dpiaForm.processingPurpose} onChange={(e) => setDpiaForm({ ...dpiaForm, processingPurpose: e.target.value })} />
            </div>
            <div style={{ width: 180 }}>
              <Input label="Data categories" value={dpiaForm.dataCategories} onChange={(e) => setDpiaForm({ ...dpiaForm, dataCategories: e.target.value })} />
            </div>
            <div style={{ width: 120 }}>
              <Select label="Risk" value={dpiaForm.riskLevel} onChange={(e) => setDpiaForm({ ...dpiaForm, riskLevel: e.target.value })}>
                <option value="LOW">LOW</option>
                <option value="MEDIUM">MEDIUM</option>
                <option value="HIGH">HIGH</option>
                <option value="CRITICAL">CRITICAL</option>
              </Select>
            </div>
            <div style={{ width: 200 }}>
              <Input label="Mitigations" value={dpiaForm.mitigations} onChange={(e) => setDpiaForm({ ...dpiaForm, mitigations: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!dpiaForm.title.trim() || !dpiaForm.processingPurpose.trim()} onClick={() => void createDpia()}>
              Save DPIA
            </Button>
          </Stack>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Title</TableHead>
              <TableHead>Purpose</TableHead>
              <TableHead>Risk</TableHead>
              <TableHead>Owner</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {dpias.length === 0 ? (
              <TableRow>
                <TableCell>No DPIAs.</TableCell>
              </TableRow>
            ) : (
              dpias.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.title ?? '')}</TableCell>
                  <TableCell>{String(row.processingPurpose ?? '')}</TableCell>
                  <TableCell>{String(row.riskLevel ?? '')}</TableCell>
                  <TableCell>{String(row.owner ?? '-')}</TableCell>
                  <TableCell>{String(row.status ?? '')}</TableCell>
                  <TableCell>
                    <Can anyOf="dpdp:manage:dpdp">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {row.status === 'DRAFT' ? (
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void updateDpia(row, 'IN_REVIEW')}>
                            Submit
                          </Button>
                        ) : null}
                        {row.status !== 'APPROVED' ? (
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void updateDpia(row, 'APPROVED')}>
                            Approve
                          </Button>
                        ) : null}
                      </div>
                    </Can>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>
    </Stack>
  );
}
