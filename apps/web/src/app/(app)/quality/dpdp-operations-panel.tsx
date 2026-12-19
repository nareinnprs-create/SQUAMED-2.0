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
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [ackPatient, setAckPatient] = useState<PatientOption | null>(null);

  const [noticeForm, setNoticeForm] = useState({ code: '', title: '', purpose: '', language: 'en', content: '', status: 'DRAFT' });
  const [ackNoticeId, setAckNoticeId] = useState('');
  const [breachForm, setBreachForm] = useState({ title: '', description: '', affectedCount: '', severity: 'MEDIUM', remediation: '' });
  const [ruleForm, setRuleForm] = useState({ recordType: '', retentionMonths: '36', legalBasis: '', disposition: 'ANONYMIZE', notes: '' });
  const [dpiaForm, setDpiaForm] = useState({ title: '', processingPurpose: '', dataCategories: '', riskLevel: 'MEDIUM', mitigations: '', owner: '' });

  const load = useCallback(async () => {
    try {
      const [sum, ns, ac, br, ru, dp] = await Promise.all([
        apiFetch<Row>('/dpdp/consent-manager/summary').catch(() => null),
        apiFetch<Row[]>('/dpdp/notices').catch(() => [] as Row[]),
        apiFetch<Row[]>('/dpdp/notices/acknowledgements').catch(() => [] as Row[]),
        apiFetch<Row[]>('/dpdp/breaches').catch(() => [] as Row[]),
        apiFetch<Row[]>('/dpdp/retention-rules').catch(() => [] as Row[]),
        apiFetch<Row[]>('/dpdp/dpias').catch(() => [] as Row[]),
      ]);
      setSummary(sum);
      setNotices(Array.isArray(ns) ? ns : []);
      setAcks(Array.isArray(ac) ? ac : []);
      setBreaches(Array.isArray(br) ? br : []);
      setRules(Array.isArray(ru) ? ru : []);
      setDpias(Array.isArray(dp) ? dp : []);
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

  async function updateBreach(row: Row, status: string) {
    await act(
      () => apiFetch(`/dpdp/breaches/${String(row.id)}`, { method: 'PATCH', body: JSON.stringify({ status }) }),
      `Breach marked ${status}`,
    );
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
                <option value="en">en</option>
                <option value="hi">hi</option>
                <option value="ta">ta</option>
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
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Breach notification register</h2>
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
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Reference</TableHead>
              <TableHead>Title</TableHead>
              <TableHead>Affected</TableHead>
              <TableHead>Severity</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Actions</TableHead>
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
                  <TableCell>
                    <Can anyOf="dpdp:manage:dpdp">
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        {row.status === 'IDENTIFIED' ? (
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void updateBreach(row, 'NOTIFIED_TO_DPB')}>
                            Notify DPB
                          </Button>
                        ) : null}
                        {row.status !== 'CLOSED' ? (
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void updateBreach(row, 'CLOSED')}>
                            Close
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
