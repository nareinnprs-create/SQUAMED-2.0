'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';

type Row = Record<string, unknown>;

export function NabhPanel({
  apiFetch,
  apiFetchRaw,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  apiFetchRaw?: (p: string, o?: RequestInit) => Promise<Response>;
}) {
  const [readiness, setReadiness] = useState<Row | null>(null);
  const [indicators, setIndicators] = useState<Row[]>([]);
  const [liveIndicators, setLiveIndicators] = useState<Row[]>([]);
  const [evidence, setEvidence] = useState<Row[]>([]);
  const [digitalEvidence, setDigitalEvidence] = useState<Row | null>(null);
  const [gapActions, setGapActions] = useState<Record<string, string>>({});
  const [closureNotes, setClosureNotes] = useState('');
  const [templates, setTemplates] = useState<Row[]>([]);
  const [mockAudits, setMockAudits] = useState<Row[]>([]);
  const [auditDetail, setAuditDetail] = useState<Row | null>(null);
  const [selectedAuditId, setSelectedAuditId] = useState('');
  const [sops, setSops] = useState<Row[]>([]);
  const [trainings, setTrainings] = useState<Row[]>([]);
  const [clinicalAudits, setClinicalAudits] = useState<Row[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [mockForm, setMockForm] = useState({ title: '', templateId: '', scheduledOn: '', inspector: '' });
  const [evidenceForm, setEvidenceForm] = useState({ indicatorCode: '', sourceType: 'INDICATOR', title: '', detail: '', period: '', fileRef: '' });
  const [sopForm, setSopForm] = useState({ code: '', title: '', category: '', owner: '', reviewDueOn: '', body: '', publish: 'false' });
  const [trainingForm, setTrainingForm] = useState({ staffName: '', topic: '', trainingType: 'INDUCTION', completedOn: '', validUntil: '', trainer: '' });
  const [clinicalForm, setClinicalForm] = useState({ title: '', auditType: 'CLINICAL', department: '', period: '', casesReviewed: '', casesCompliant: '', findings: '', recommendations: '' });

  const load = useCallback(async () => {
    try {
      const [rd, ind, live, ev, tpl, ma, sp, tr, ca] = await Promise.all([
        apiFetch<Row>('/qms/nabh/readiness').catch(() => null),
        apiFetch<Row[]>('/qms/nabh/indicators').catch(() => [] as Row[]),
        apiFetch<Row[]>('/qms/nabh/indicators/live').catch(() => [] as Row[]),
        apiFetch<Row[]>('/qms/nabh/evidence').catch(() => [] as Row[]),
        apiFetch<Row[]>('/qms/nabh/audit-templates').catch(() => [] as Row[]),
        apiFetch<Row[]>('/qms/nabh/mock-audits').catch(() => [] as Row[]),
        apiFetch<Row[]>('/qms/nabh/sops').catch(() => [] as Row[]),
        apiFetch<Row[]>('/qms/nabh/trainings').catch(() => [] as Row[]),
        apiFetch<Row[]>('/qms/nabh/clinical-audits').catch(() => [] as Row[]),
      ]);
      setReadiness(rd);
      setIndicators(Array.isArray(ind) ? ind : []);
      setLiveIndicators(Array.isArray(live) ? live : []);
      setEvidence(Array.isArray(ev) ? ev : []);
      setTemplates(Array.isArray(tpl) ? tpl : []);
      setMockAudits(Array.isArray(ma) ? ma : []);
      setSops(Array.isArray(sp) ? sp : []);
      setTrainings(Array.isArray(tr) ? tr : []);
      setClinicalAudits(Array.isArray(ca) ? ca : []);
      if (selectedAuditId) {
        const detail = await apiFetch<Row>(`/qms/nabh/mock-audits/${selectedAuditId}`).catch(() => null);
        setAuditDetail(detail);
      }
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load NABH readiness');
    }
  }, [apiFetch, selectedAuditId]);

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

  async function createMockAudit() {
    await act(
      () =>
        apiFetch('/qms/nabh/mock-audits', {
          method: 'POST',
          body: JSON.stringify({
            title: mockForm.title.trim(),
            templateId: mockForm.templateId || undefined,
            scheduledOn: mockForm.scheduledOn || undefined,
            inspector: mockForm.inspector.trim() || undefined,
          }),
        }),
      'Mock audit scheduled',
    );
    setMockForm({ title: '', templateId: '', scheduledOn: '', inspector: '' });
  }

  async function computeLive() {
    await act(() => apiFetch('/qms/nabh/indicators/live/compute', { method: 'POST', body: '{}' }), 'Live NABH indicators computed and stored');
  }

  async function addEvidence() {
    await act(
      () =>
        apiFetch('/qms/nabh/evidence', {
          method: 'POST',
          body: JSON.stringify({
            indicatorCode: evidenceForm.indicatorCode.trim() || undefined,
            sourceType: evidenceForm.sourceType,
            title: evidenceForm.title.trim(),
            detail: evidenceForm.detail.trim() || undefined,
            period: evidenceForm.period.trim() || undefined,
            fileRef: evidenceForm.fileRef.trim() || undefined,
          }),
        }),
      'NABH evidence recorded',
    );
    setEvidenceForm({ ...evidenceForm, indicatorCode: '', title: '', detail: '', period: '', fileRef: '' });
  }

  async function loadDigitalEvidence() {
    setBusy(true);
    setError(null);
    try {
      const data = await apiFetch<Row>('/qms/nabh/digital-evidence');
      setDigitalEvidence(data);
      setNotice('NABH Digital evidence pack assembled');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load digital evidence');
    } finally {
      setBusy(false);
    }
  }

  async function printDigitalEvidence() {
    if (!apiFetchRaw) return;
    setBusy(true);
    setError(null);
    try {
      const blob = await (await apiFetchRaw('/qms/nabh/digital-evidence/html')).blob();
      const url = URL.createObjectURL(blob);
      const win = window.open(url, '_blank');
      if (!win) {
        const link = document.createElement('a');
        link.href = url;
        link.download = 'nabh-digital-evidence.html';
        link.click();
      }
      setNotice('NABH Digital evidence pack generated for printing');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to print digital evidence');
    } finally {
      setBusy(false);
    }
  }

  async function createGapCapa(item: Row) {
    if (!selectedAuditId) return;
    await act(
      () => apiFetch(`/qms/nabh/mock-audits/${selectedAuditId}/items/${String(item.id)}/gap-capa`, { method: 'POST', body: '{}' }),
      'CAPA created for mock inspection gap',
    );
  }

  async function closeGap(item: Row) {
    if (!selectedAuditId) return;
    const action = (gapActions[String(item.id)] ?? '').trim();
    if (!action) {
      setError('Enter the corrective action before closing the gap.');
      return;
    }
    await act(
      () =>
        apiFetch(`/qms/nabh/mock-audits/${selectedAuditId}/items/${String(item.id)}/close`, {
          method: 'POST',
          body: JSON.stringify({ action }),
        }),
      'Mock inspection gap closed',
    );
  }

  async function closeInspection() {
    if (!selectedAuditId) return;
    await act(
      () =>
        apiFetch(`/qms/nabh/mock-audits/${selectedAuditId}/close`, {
          method: 'POST',
          body: JSON.stringify({ closureNotes: closureNotes.trim() || undefined }),
        }),
      'Mock inspection closed',
    );
    setClosureNotes('');
  }

  async function openAudit(row: Row) {
    setSelectedAuditId(String(row.id));
    setBusy(true);
    try {
      const detail = await apiFetch<Row>(`/qms/nabh/mock-audits/${String(row.id)}`);
      setAuditDetail(detail);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load mock audit');
    } finally {
      setBusy(false);
    }
  }

  async function setItemCompliant(item: Row, compliant: boolean) {
    if (!selectedAuditId) return;
    await act(
      () => apiFetch(`/qms/nabh/mock-audits/${selectedAuditId}/items/${String(item.id)}`, { method: 'PATCH', body: JSON.stringify({ compliant }) }),
      'Checklist item updated',
    );
  }

  async function completeAudit() {
    if (!selectedAuditId) return;
    await act(() => apiFetch(`/qms/nabh/mock-audits/${selectedAuditId}/complete`, { method: 'POST', body: '{}' }), 'Mock audit completed');
  }

  async function createSop() {
    await act(
      () =>
        apiFetch('/qms/nabh/sops', {
          method: 'POST',
          body: JSON.stringify({
            code: sopForm.code.trim(),
            title: sopForm.title.trim(),
            category: sopForm.category.trim() || undefined,
            owner: sopForm.owner.trim() || undefined,
            reviewDueOn: sopForm.reviewDueOn || undefined,
            body: sopForm.body.trim() || undefined,
            publish: sopForm.publish === 'true',
          }),
        }),
      'SOP saved',
    );
    setSopForm({ code: '', title: '', category: '', owner: '', reviewDueOn: '', body: '', publish: 'false' });
  }

  async function newSopVersion(row: Row) {
    await act(
      () => apiFetch(`/qms/nabh/sops/${String(row.id)}/new-version`, { method: 'POST', body: JSON.stringify({ title: row.title, publish: false }) }),
      'New SOP version created (draft)',
    );
  }

  async function setSopStatus(row: Row, status: string) {
    await act(() => apiFetch(`/qms/nabh/sops/${String(row.id)}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }), `SOP ${status}`);
  }

  async function createTraining() {
    await act(
      () =>
        apiFetch('/qms/nabh/trainings', {
          method: 'POST',
          body: JSON.stringify({
            staffName: trainingForm.staffName.trim(),
            topic: trainingForm.topic.trim(),
            trainingType: trainingForm.trainingType,
            completedOn: trainingForm.completedOn || undefined,
            validUntil: trainingForm.validUntil || undefined,
            trainer: trainingForm.trainer.trim() || undefined,
          }),
        }),
      'Training record saved',
    );
    setTrainingForm({ staffName: '', topic: '', trainingType: 'INDUCTION', completedOn: '', validUntil: '', trainer: '' });
  }

  async function createClinicalAudit() {
    await act(
      () =>
        apiFetch('/qms/nabh/clinical-audits', {
          method: 'POST',
          body: JSON.stringify({
            title: clinicalForm.title.trim(),
            auditType: clinicalForm.auditType,
            department: clinicalForm.department.trim() || undefined,
            period: clinicalForm.period.trim() || undefined,
            casesReviewed: Number(clinicalForm.casesReviewed || 0),
            casesCompliant: Number(clinicalForm.casesCompliant || 0),
            findings: clinicalForm.findings.trim() || undefined,
            recommendations: clinicalForm.recommendations.trim() || undefined,
          }),
        }),
      'Clinical audit recorded',
    );
    setClinicalForm({ title: '', auditType: 'CLINICAL', department: '', period: '', casesReviewed: '', casesCompliant: '', findings: '', recommendations: '' });
  }

  const summaryKeys: Array<[string, string]> = [
    ['mockAuditAveragePct', 'Mock audit avg %'],
    ['activeSops', 'Active SOPs'],
    ['sopsDueReview', 'SOPs due review'],
    ['trainingsValid', 'Valid trainings'],
    ['clinicalCompliancePct', 'Clinical audit compliance %'],
    ['openIncidents', 'Open incidents'],
    ['openCapas', 'Open CAPAs'],
    ['overdueCapas', 'Overdue CAPAs'],
  ];

  const detailItems = Array.isArray(auditDetail?.items) ? (auditDetail?.items as Row[]) : [];

  return (
    <Stack gap={16}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>NABH / NABH Digital readiness</h2>
        {readiness ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 10 }}>
            {summaryKeys.map(([key, label]) => (
              <div key={key} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{label}</div>
                <div style={{ fontSize: 20 }}>{String(readiness[key] ?? 0)}</div>
              </div>
            ))}
          </div>
        ) : (
          <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Readiness summary unavailable.</span>
        )}
        <div style={{ marginTop: 12 }}>
          <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>NABH quality indicator library</h3>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Code</TableHead>
                <TableHead>Indicator</TableHead>
                <TableHead>Category</TableHead>
                <TableHead>Target</TableHead>
                <TableHead>Frequency</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {indicators.length === 0 ? (
                <TableRow>
                  <TableCell>No indicator library entries.</TableCell>
                </TableRow>
              ) : (
                indicators.map((row) => (
                  <TableRow key={String(row.id ?? row.code)}>
                    <TableCell>{String(row.code ?? '')}</TableCell>
                    <TableCell>{String(row.name ?? '')}</TableCell>
                    <TableCell>{String(row.category ?? '')}</TableCell>
                    <TableCell>
                      {String(row.target ?? '')} {String(row.unit ?? '')}
                    </TableCell>
                    <TableCell>{String(row.frequency ?? '')}</TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </div>
      </ContentPanel>

      <ContentPanel>
        <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, flexWrap: 'wrap', alignItems: 'center', marginBottom: 10 }}>
          <h2 style={{ margin: 0, fontSize: 16 }}>Live NABH indicator computation</h2>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <Can anyOf="qms:write:qms">
              <Button size="sm" loading={busy} onClick={() => void computeLive()}>
                Compute &amp; store live indicators
              </Button>
            </Can>
            <Button size="sm" variant="outline" loading={busy} onClick={() => void loadDigitalEvidence()}>
              Assemble digital evidence
            </Button>
            {apiFetchRaw ? (
              <Button size="sm" variant="outline" loading={busy} onClick={() => void printDigitalEvidence()}>
                Print digital evidence
              </Button>
            ) : null}
          </div>
        </div>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Code</TableHead>
              <TableHead>Indicator</TableHead>
              <TableHead>Target</TableHead>
              <TableHead>Actual</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Live data basis</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {liveIndicators.length === 0 ? (
              <TableRow>
                <TableCell>No live indicators computed.</TableCell>
              </TableRow>
            ) : (
              liveIndicators.map((row) => (
                <TableRow key={String(row.code)}>
                  <TableCell>{String(row.code ?? '')}</TableCell>
                  <TableCell>{String(row.name ?? '')}</TableCell>
                  <TableCell>
                    {String(row.target ?? '')} {String(row.unit ?? '')}
                  </TableCell>
                  <TableCell>
                    {String(row.actual ?? '')} {String(row.unit ?? '')}
                  </TableCell>
                  <TableCell>{String(row.status ?? '')}</TableCell>
                  <TableCell>{String(row.basis ?? '')}</TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
        {digitalEvidence ? (
          <div style={{ marginTop: 12, fontSize: 13 }}>
            <strong>NABH Digital evidence pack:</strong> {String(digitalEvidence.standard ?? '')} · live indicators {liveIndicators.length} · evidence entries{' '}
            {Array.isArray(digitalEvidence.evidence) ? (digitalEvidence.evidence as Row[]).length : 0} · open gaps{' '}
            {Array.isArray(digitalEvidence.openGapItems) ? (digitalEvidence.openGapItems as Row[]).length : 0} · active SOPs {String(digitalEvidence.sopsActive ?? 0)} · valid trainings{' '}
            {String(digitalEvidence.trainingsValid ?? 0)}
          </div>
        ) : null}
        <h3 style={{ margin: '14px 0 6px', fontSize: 14 }}>NABH Digital evidence register</h3>
        <Can anyOf="qms:write:qms">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 150 }}>
              <Input label="Indicator code" value={evidenceForm.indicatorCode} onChange={(e) => setEvidenceForm({ ...evidenceForm, indicatorCode: e.target.value })} />
            </div>
            <div style={{ width: 160 }}>
              <Select label="Source type" value={evidenceForm.sourceType} onChange={(e) => setEvidenceForm({ ...evidenceForm, sourceType: e.target.value })}>
                {['INDICATOR', 'MOCK_AUDIT', 'CLINICAL_AUDIT', 'SOP', 'TRAINING', 'CAPA', 'CONSENT', 'STATUTORY'].map((s) => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 220 }}>
              <Input label="Evidence title" value={evidenceForm.title} onChange={(e) => setEvidenceForm({ ...evidenceForm, title: e.target.value })} />
            </div>
            <div style={{ width: 180 }}>
              <Input label="Period" value={evidenceForm.period} onChange={(e) => setEvidenceForm({ ...evidenceForm, period: e.target.value })} />
            </div>
            <div style={{ width: 200 }}>
              <Input label="File / link reference" value={evidenceForm.fileRef} onChange={(e) => setEvidenceForm({ ...evidenceForm, fileRef: e.target.value })} />
            </div>
            <div style={{ flex: 1, minWidth: 180 }}>
              <Input label="Detail" value={evidenceForm.detail} onChange={(e) => setEvidenceForm({ ...evidenceForm, detail: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!evidenceForm.title.trim()} onClick={() => void addEvidence()}>
              Add evidence
            </Button>
          </Stack>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Source</TableHead>
              <TableHead>Indicator</TableHead>
              <TableHead>Title</TableHead>
              <TableHead>Period</TableHead>
              <TableHead>File ref</TableHead>
              <TableHead>Captured</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {evidence.length === 0 ? (
              <TableRow>
                <TableCell>No NABH evidence recorded.</TableCell>
              </TableRow>
            ) : (
              evidence.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.sourceType ?? '')}</TableCell>
                  <TableCell>{String(row.indicatorCode ?? '-')}</TableCell>
                  <TableCell>{String(row.title ?? '')}</TableCell>
                  <TableCell>{String(row.period ?? '-')}</TableCell>
                  <TableCell>{String(row.fileRef ?? '-')}</TableCell>
                  <TableCell>{row.capturedAt ? new Date(String(row.capturedAt)).toLocaleString() : '-'}</TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Mock inspection checklists &amp; closure loop</h2>
        <Can anyOf="qms:write:qms">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 220 }}>
              <Input label="Inspection title" value={mockForm.title} onChange={(e) => setMockForm({ ...mockForm, title: e.target.value })} />
            </div>
            <div style={{ width: 170 }}>
              <Input label="Inspector" value={mockForm.inspector} onChange={(e) => setMockForm({ ...mockForm, inspector: e.target.value })} />
            </div>
            <div style={{ width: 260 }}>
              <Select label="Checklist template" value={mockForm.templateId} onChange={(e) => setMockForm({ ...mockForm, templateId: e.target.value })}>
                <option value="">No template</option>
                {templates.map((tpl) => (
                  <option key={String(tpl.id)} value={String(tpl.id)}>
                    {String(tpl.name ?? tpl.code)} v{String(tpl.templateVersion ?? '')}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 160 }}>
              <Input label="Scheduled on" type="date" value={mockForm.scheduledOn} onChange={(e) => setMockForm({ ...mockForm, scheduledOn: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!mockForm.title.trim()} onClick={() => void createMockAudit()}>
              Schedule mock audit
            </Button>
          </Stack>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Title</TableHead>
              <TableHead>Standard</TableHead>
              <TableHead>Scheduled</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Inspector</TableHead>
              <TableHead>Closure</TableHead>
              <TableHead>Score</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {mockAudits.length === 0 ? (
              <TableRow>
                <TableCell>No mock audits.</TableCell>
              </TableRow>
            ) : (
              mockAudits.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.title ?? '')}</TableCell>
                  <TableCell>{String(row.standard ?? '')}</TableCell>
                  <TableCell>{String(row.scheduledOn ?? '')}</TableCell>
                  <TableCell>{String(row.status ?? '')}</TableCell>
                  <TableCell>{String(row.inspector ?? '-')}</TableCell>
                  <TableCell>{String(row.closureStatus ?? '-')}</TableCell>
                  <TableCell>{row.maxScore ? `${String(row.score ?? 0)} / ${String(row.maxScore)}` : '-'}</TableCell>
                  <TableCell>
                    <Button size="sm" variant="outline" loading={busy} onClick={() => void openAudit(row)}>
                      Open checklist
                    </Button>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
        {selectedAuditId && auditDetail ? (
          <div style={{ marginTop: 12 }}>
            <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>
              Checklist for {String((auditDetail.audit as Row | undefined)?.title ?? selectedAuditId)}
            </h3>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Section</TableHead>
                  <TableHead>Item</TableHead>
                  <TableHead>Compliant</TableHead>
                  <TableHead>Finding</TableHead>
                  <TableHead>Closure</TableHead>
                  <TableHead>Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {detailItems.length === 0 ? (
                  <TableRow>
                    <TableCell>No checklist items.</TableCell>
                  </TableRow>
                ) : (
                  detailItems.map((item) => (
                    <TableRow key={String(item.id)}>
                      <TableCell>{String(item.section ?? '-')}</TableCell>
                      <TableCell>{String(item.item ?? '')}</TableCell>
                      <TableCell>{item.compliant === null || item.compliant === undefined ? 'Not assessed' : item.compliant ? 'Yes' : 'No'}</TableCell>
                      <TableCell>{item.finding ? String(item.finding) : '-'}</TableCell>
                      <TableCell>
                        {item.compliant === false
                          ? `${String(item.closureStatus ?? 'OPEN')}${item.capaId ? ` · CAPA ${String(item.capaId).slice(0, 8)}` : ''}`
                          : '-'}
                      </TableCell>
                      <TableCell>
                        <Can anyOf="qms:write:qms">
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                            <Button size="sm" variant="outline" loading={busy} onClick={() => void setItemCompliant(item, true)}>
                              Compliant
                            </Button>
                            <Button size="sm" variant="outline" loading={busy} onClick={() => void setItemCompliant(item, false)}>
                              Gap
                            </Button>
                            {item.compliant === false && item.closureStatus !== 'CLOSED' ? (
                              <>
                                {!item.capaId ? (
                                  <Button size="sm" variant="outline" loading={busy} onClick={() => void createGapCapa(item)}>
                                    Create CAPA
                                  </Button>
                                ) : null}
                                <div style={{ width: 190 }}>
                                  <Input
                                    label="Gap closure action"
                                    value={gapActions[String(item.id)] ?? ''}
                                    onChange={(e) => setGapActions({ ...gapActions, [String(item.id)]: e.target.value })}
                                  />
                                </div>
                                <Button size="sm" variant="outline" loading={busy} onClick={() => void closeGap(item)}>
                                  Close gap
                                </Button>
                              </>
                            ) : null}
                          </div>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
            <Can anyOf="qms:write:qms">
              <div style={{ marginTop: 8, display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                <Button loading={busy} onClick={() => void completeAudit()}>
                  Complete mock audit
                </Button>
                <div style={{ width: 240 }}>
                  <Input label="Inspection closure notes" value={closureNotes} onChange={(e) => setClosureNotes(e.target.value)} />
                </div>
                <Button variant="outline" loading={busy} onClick={() => void closeInspection()}>
                  Close inspection (all gaps closed)
                </Button>
              </div>
            </Can>
          </div>
        ) : null}
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>SOP / document version control</h2>
        <Can anyOf="qms:write:qms">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 130 }}>
              <Input label="SOP code" value={sopForm.code} onChange={(e) => setSopForm({ ...sopForm, code: e.target.value })} />
            </div>
            <div style={{ width: 200 }}>
              <Input label="Title" value={sopForm.title} onChange={(e) => setSopForm({ ...sopForm, title: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Input label="Category" value={sopForm.category} onChange={(e) => setSopForm({ ...sopForm, category: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Input label="Owner" value={sopForm.owner} onChange={(e) => setSopForm({ ...sopForm, owner: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Review due" type="date" value={sopForm.reviewDueOn} onChange={(e) => setSopForm({ ...sopForm, reviewDueOn: e.target.value })} />
            </div>
            <div style={{ flex: 1, minWidth: 200 }}>
              <Input label="Body" value={sopForm.body} onChange={(e) => setSopForm({ ...sopForm, body: e.target.value })} />
            </div>
            <div style={{ width: 130 }}>
              <Select label="Publish" value={sopForm.publish} onChange={(e) => setSopForm({ ...sopForm, publish: e.target.value })}>
                <option value="false">Draft</option>
                <option value="true">Active</option>
              </Select>
            </div>
            <Button loading={busy} disabled={!sopForm.code.trim() || !sopForm.title.trim()} onClick={() => void createSop()}>
              Create SOP
            </Button>
          </Stack>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Code</TableHead>
              <TableHead>Title</TableHead>
              <TableHead>Version</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Review due</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {sops.length === 0 ? (
              <TableRow>
                <TableCell>No SOPs.</TableCell>
              </TableRow>
            ) : (
              sops.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.code ?? '')}</TableCell>
                  <TableCell>{String(row.title ?? '')}</TableCell>
                  <TableCell>v{String(row.docVersion ?? '')}</TableCell>
                  <TableCell>{String(row.status ?? '')}</TableCell>
                  <TableCell>{String(row.reviewDueOn ?? '-')}</TableCell>
                  <TableCell>
                    <Can anyOf="qms:write:qms">
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        <Button size="sm" variant="outline" loading={busy} onClick={() => void newSopVersion(row)}>
                          New version
                        </Button>
                        {row.status === 'DRAFT' ? (
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void setSopStatus(row, 'ACTIVE')}>
                            Publish
                          </Button>
                        ) : null}
                        {row.status === 'ACTIVE' ? (
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void setSopStatus(row, 'RETIRED')}>
                            Retire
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
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Training records</h2>
        <Can anyOf="qms:write:qms">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 180 }}>
              <Input label="Staff name" value={trainingForm.staffName} onChange={(e) => setTrainingForm({ ...trainingForm, staffName: e.target.value })} />
            </div>
            <div style={{ width: 220 }}>
              <Input label="Topic" value={trainingForm.topic} onChange={(e) => setTrainingForm({ ...trainingForm, topic: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Select label="Type" value={trainingForm.trainingType} onChange={(e) => setTrainingForm({ ...trainingForm, trainingType: e.target.value })}>
                <option value="INDUCTION">INDUCTION</option>
                <option value="NABH">NABH</option>
                <option value="BLS">BLS</option>
                <option value="INFECTION_CONTROL">INFECTION_CONTROL</option>
                <option value="FIRE_SAFETY">FIRE_SAFETY</option>
              </Select>
            </div>
            <div style={{ width: 150 }}>
              <Input label="Completed on" type="date" value={trainingForm.completedOn} onChange={(e) => setTrainingForm({ ...trainingForm, completedOn: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Valid until" type="date" value={trainingForm.validUntil} onChange={(e) => setTrainingForm({ ...trainingForm, validUntil: e.target.value })} />
            </div>
            <div style={{ width: 160 }}>
              <Input label="Trainer" value={trainingForm.trainer} onChange={(e) => setTrainingForm({ ...trainingForm, trainer: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!trainingForm.staffName.trim() || !trainingForm.topic.trim()} onClick={() => void createTraining()}>
              Add training
            </Button>
          </Stack>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Staff</TableHead>
              <TableHead>Topic</TableHead>
              <TableHead>Type</TableHead>
              <TableHead>Completed</TableHead>
              <TableHead>Valid until</TableHead>
              <TableHead>Trainer</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {trainings.length === 0 ? (
              <TableRow>
                <TableCell>No training records.</TableCell>
              </TableRow>
            ) : (
              trainings.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.staffName ?? '')}</TableCell>
                  <TableCell>{String(row.topic ?? '')}</TableCell>
                  <TableCell>{String(row.trainingType ?? '')}</TableCell>
                  <TableCell>{String(row.completedOn ?? '')}</TableCell>
                  <TableCell>{String(row.validUntil ?? '-')}</TableCell>
                  <TableCell>{String(row.trainer ?? '-')}</TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Clinical audit / peer review summary</h2>
        <Can anyOf="qms:write:qms">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 200 }}>
              <Input label="Title" value={clinicalForm.title} onChange={(e) => setClinicalForm({ ...clinicalForm, title: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Select label="Audit type" value={clinicalForm.auditType} onChange={(e) => setClinicalForm({ ...clinicalForm, auditType: e.target.value })}>
                <option value="CLINICAL">CLINICAL</option>
                <option value="PEER_REVIEW">PEER_REVIEW</option>
                <option value="MORTALITY">MORTALITY</option>
                <option value="PRESCRIPTION">PRESCRIPTION</option>
              </Select>
            </div>
            <div style={{ width: 140 }}>
              <Input label="Department" value={clinicalForm.department} onChange={(e) => setClinicalForm({ ...clinicalForm, department: e.target.value })} />
            </div>
            <div style={{ width: 110 }}>
              <Input label="Period" value={clinicalForm.period} onChange={(e) => setClinicalForm({ ...clinicalForm, period: e.target.value })} />
            </div>
            <div style={{ width: 110 }}>
              <Input label="Cases reviewed" value={clinicalForm.casesReviewed} onChange={(e) => setClinicalForm({ ...clinicalForm, casesReviewed: e.target.value })} />
            </div>
            <div style={{ width: 110 }}>
              <Input label="Compliant" value={clinicalForm.casesCompliant} onChange={(e) => setClinicalForm({ ...clinicalForm, casesCompliant: e.target.value })} />
            </div>
            <div style={{ width: 200 }}>
              <Input label="Findings" value={clinicalForm.findings} onChange={(e) => setClinicalForm({ ...clinicalForm, findings: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!clinicalForm.title.trim()} onClick={() => void createClinicalAudit()}>
              Record audit
            </Button>
          </Stack>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Title</TableHead>
              <TableHead>Type</TableHead>
              <TableHead>Department</TableHead>
              <TableHead>Period</TableHead>
              <TableHead>Reviewed</TableHead>
              <TableHead>Compliant</TableHead>
              <TableHead>Compliance %</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {clinicalAudits.length === 0 ? (
              <TableRow>
                <TableCell>No clinical audits.</TableCell>
              </TableRow>
            ) : (
              clinicalAudits.map((row) => {
                const reviewed = Number(row.casesReviewed ?? 0);
                const compliant = Number(row.casesCompliant ?? 0);
                const pct = reviewed > 0 ? Math.round((compliant * 100) / reviewed) : 0;
                return (
                  <TableRow key={String(row.id)}>
                    <TableCell>{String(row.title ?? '')}</TableCell>
                    <TableCell>{String(row.auditType ?? '')}</TableCell>
                    <TableCell>{String(row.department ?? '-')}</TableCell>
                    <TableCell>{String(row.period ?? '-')}</TableCell>
                    <TableCell>{reviewed}</TableCell>
                    <TableCell>{compliant}</TableCell>
                    <TableCell>{pct}%</TableCell>
                    <TableCell>{String(row.status ?? '')}</TableCell>
                    <TableCell>
                      <Can anyOf="qms:write:qms">
                        {row.status !== 'CLOSED' ? (
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void act(() => apiFetch(`/qms/nabh/clinical-audits/${String(row.id)}`, { method: 'PATCH', body: JSON.stringify({ status: 'CLOSED' }) }), 'Clinical audit closed')}>
                            Close
                          </Button>
                        ) : null}
                      </Can>
                    </TableCell>
                  </TableRow>
                );
              })
            )}
          </TableBody>
        </Table>
      </ContentPanel>
    </Stack>
  );
}
