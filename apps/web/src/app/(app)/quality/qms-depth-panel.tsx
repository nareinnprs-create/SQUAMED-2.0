'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';

type Row = Record<string, unknown>;

export function QmsDepthPanel({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [trends, setTrends] = useState<Row | null>(null);
  const [capas, setCapas] = useState<Row[]>([]);
  const [selectedCapaId, setSelectedCapaId] = useState('');
  const [actions, setActions] = useState<Row[]>([]);
  const [packs, setPacks] = useState<Row[]>([]);
  const [audits, setAudits] = useState<Row[]>([]);
  const [templates, setTemplates] = useState<Row[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [months, setMonths] = useState('6');
  const [actionForm, setActionForm] = useState({ description: '', owner: '', dueOn: '' });
  const [verifyForm, setVerifyForm] = useState({ effectivenessCheck: '', effectivenessResult: 'EFFECTIVE' });
  const [packForm, setPackForm] = useState({ packType: 'NABH', title: '', periodFrom: '', periodTo: '' });
  const [applyForm, setApplyForm] = useState({ auditId: '', templateId: '' });

  const load = useCallback(async () => {
    try {
      const [tr, cp, pk, au, tp] = await Promise.all([
        apiFetch<Row>(`/qms/incidents/trends?months=${encodeURIComponent(months)}`).catch(() => null),
        apiFetch<Row[]>('/qms/capa').catch(() => [] as Row[]),
        apiFetch<Row[]>('/qms/regulatory-packs').catch(() => [] as Row[]),
        apiFetch<Row[]>('/qms/audits').catch(() => [] as Row[]),
        apiFetch<Row[]>('/qms/nabh/audit-templates').catch(() => [] as Row[]),
      ]);
      setTrends(tr);
      setCapas(Array.isArray(cp) ? cp : []);
      setPacks(Array.isArray(pk) ? pk : []);
      setAudits(Array.isArray(au) ? au : []);
      setTemplates(Array.isArray(tp) ? tp : []);
      if (selectedCapaId) {
        const list = await apiFetch<Row[]>(`/qms/capa/${selectedCapaId}/actions`).catch(() => [] as Row[]);
        setActions(Array.isArray(list) ? list : []);
      }
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load QMS depth data');
    }
  }, [apiFetch, months, selectedCapaId]);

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

  async function selectCapa(id: string) {
    setSelectedCapaId(id);
    if (!id) {
      setActions([]);
      return;
    }
    try {
      const list = await apiFetch<Row[]>(`/qms/capa/${id}/actions`);
      setActions(Array.isArray(list) ? list : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load CAPA actions');
    }
  }

  async function addAction() {
    if (!selectedCapaId) return;
    await act(
      () =>
        apiFetch(`/qms/capa/${selectedCapaId}/actions`, {
          method: 'POST',
          body: JSON.stringify({
            description: actionForm.description.trim(),
            owner: actionForm.owner.trim() || undefined,
            dueOn: actionForm.dueOn || undefined,
          }),
        }),
      'CAPA action added',
    );
    setActionForm({ description: '', owner: '', dueOn: '' });
  }

  async function completeAction(row: Row) {
    await act(() => apiFetch(`/qms/capa-actions/${String(row.id)}`, { method: 'PATCH', body: JSON.stringify({ status: 'COMPLETED' }) }), 'CAPA action completed');
  }

  async function verifyCapa() {
    if (!selectedCapaId) return;
    await act(
      () => apiFetch(`/qms/capa/${selectedCapaId}/verify`, { method: 'POST', body: JSON.stringify(verifyForm) }),
      `CAPA verified: ${verifyForm.effectivenessResult}`,
    );
    setVerifyForm({ effectivenessCheck: '', effectivenessResult: 'EFFECTIVE' });
  }

  async function generatePack() {
    await act(
      () =>
        apiFetch('/qms/regulatory-packs/generate', {
          method: 'POST',
          body: JSON.stringify({
            packType: packForm.packType,
            title: packForm.title.trim() || undefined,
            periodFrom: packForm.periodFrom || undefined,
            periodTo: packForm.periodTo || undefined,
          }),
        }),
      'Regulatory submission pack generated',
    );
    setPackForm({ packType: 'NABH', title: '', periodFrom: '', periodTo: '' });
  }

  async function updatePack(row: Row, status: string) {
    await act(() => apiFetch(`/qms/regulatory-packs/${String(row.id)}`, { method: 'PATCH', body: JSON.stringify({ status }) }), `Pack marked ${status}`);
  }

  async function applyTemplate() {
    if (!applyForm.auditId || !applyForm.templateId) return;
    await act(
      () => apiFetch(`/qms/audits/${applyForm.auditId}/apply-template/${applyForm.templateId}`, { method: 'POST', body: '{}' }),
      'Checklist template applied to audit',
    );
  }

  const monthly = trends && typeof trends.monthly === 'object' && trends.monthly !== null ? (trends.monthly as Record<string, number>) : {};
  const bySeverity = trends && typeof trends.bySeverity === 'object' && trends.bySeverity !== null ? (trends.bySeverity as Record<string, number>) : {};

  return (
    <Stack gap={16}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <ContentPanel>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-end', gap: 8, flexWrap: 'wrap', marginBottom: 10 }}>
          <h2 style={{ margin: 0, fontSize: 16 }}>Incident trends</h2>
          <div style={{ width: 120 }}>
            <Select label="Months" value={months} onChange={(e) => setMonths(e.target.value)}>
              {['3', '6', '12', '24'].map((m) => (
                <option key={m} value={m}>
                  {m}
                </option>
              ))}
            </Select>
          </div>
        </div>
        {trends ? (
          <>
            <div style={{ display: 'flex', gap: 16, flexWrap: 'wrap', fontSize: 13, marginBottom: 10 }}>
              <span>Total incidents: <strong>{String(trends.totalIncidents ?? 0)}</strong></span>
              <span>Open: <strong>{String(trends.openIncidents ?? 0)}</strong></span>
              <span>CAPA closure: <strong>{String(trends.capaClosurePct ?? 0)}%</strong></span>
              <span>Verified effective: <strong>{String(trends.capaVerifiedEffective ?? 0)}</strong></span>
              <span>Not effective: <strong>{String(trends.capaNotEffective ?? 0)}</strong></span>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Month</TableHead>
                  <TableHead>Incidents</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {Object.entries(monthly).length === 0 ? (
                  <TableRow>
                    <TableCell>No trend data.</TableCell>
                  </TableRow>
                ) : (
                  Object.entries(monthly).map(([month, count]) => (
                    <TableRow key={month}>
                      <TableCell>{month}</TableCell>
                      <TableCell>{count}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
            <div style={{ marginTop: 8, fontSize: 13 }}>
              By severity: {Object.entries(bySeverity).map(([k, v]) => `${k} ${v}`).join(' · ') || '-'}
            </div>
          </>
        ) : (
          <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Trend data unavailable.</span>
        )}
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>CAPA workflow: actions &amp; effectiveness verification</h2>
        <div style={{ width: 360, marginBottom: 10 }}>
          <Select label="CAPA" value={selectedCapaId} onChange={(e) => void selectCapa(e.target.value)}>
            <option value="">Select CAPA</option>
            {capas.map((row) => (
              <option key={String(row.id)} value={String(row.id)}>
                {String(row.code ?? '')} — {String(row.title ?? '')} ({String(row.status ?? '')})
              </option>
            ))}
          </Select>
        </div>
        {selectedCapaId ? (
          <>
            <Can anyOf="qms:write:qms">
              <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
                <div style={{ width: 260 }}>
                  <Input label="Action description" value={actionForm.description} onChange={(e) => setActionForm({ ...actionForm, description: e.target.value })} />
                </div>
                <div style={{ width: 160 }}>
                  <Input label="Owner" value={actionForm.owner} onChange={(e) => setActionForm({ ...actionForm, owner: e.target.value })} />
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Due on" type="date" value={actionForm.dueOn} onChange={(e) => setActionForm({ ...actionForm, dueOn: e.target.value })} />
                </div>
                <Button loading={busy} disabled={!actionForm.description.trim()} onClick={() => void addAction()}>
                  Add action
                </Button>
              </Stack>
            </Can>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Action</TableHead>
                  <TableHead>Owner</TableHead>
                  <TableHead>Due</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {actions.length === 0 ? (
                  <TableRow>
                    <TableCell>No CAPA actions.</TableCell>
                  </TableRow>
                ) : (
                  actions.map((row) => (
                    <TableRow key={String(row.id)}>
                      <TableCell>{String(row.description ?? '')}</TableCell>
                      <TableCell>{String(row.owner ?? '-')}</TableCell>
                      <TableCell>{String(row.dueOn ?? '-')}</TableCell>
                      <TableCell>{String(row.status ?? '')}</TableCell>
                      <TableCell>
                        <Can anyOf="qms:write:qms">
                          {row.status !== 'COMPLETED' ? (
                            <Button size="sm" variant="outline" loading={busy} onClick={() => void completeAction(row)}>
                              Complete
                            </Button>
                          ) : null}
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
            <Can anyOf="qms:write:qms">
              <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 12 }}>
                <div style={{ width: 280 }}>
                  <Input label="Effectiveness check" value={verifyForm.effectivenessCheck} onChange={(e) => setVerifyForm({ ...verifyForm, effectivenessCheck: e.target.value })} />
                </div>
                <div style={{ width: 160 }}>
                  <Select label="Result" value={verifyForm.effectivenessResult} onChange={(e) => setVerifyForm({ ...verifyForm, effectivenessResult: e.target.value })}>
                    <option value="EFFECTIVE">EFFECTIVE</option>
                    <option value="NOT_EFFECTIVE">NOT_EFFECTIVE</option>
                    <option value="PENDING">PENDING</option>
                  </Select>
                </div>
                <Button loading={busy} disabled={!verifyForm.effectivenessCheck.trim()} onClick={() => void verifyCapa()}>
                  Verify effectiveness
                </Button>
              </Stack>
            </Can>
          </>
        ) : (
          <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Select a CAPA to manage actions and effectiveness verification.</span>
        )}
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Audit checklists: apply template</h2>
        <Can anyOf="qms:write:qms">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 280 }}>
              <Select label="Audit" value={applyForm.auditId} onChange={(e) => setApplyForm({ ...applyForm, auditId: e.target.value })}>
                <option value="">Select audit</option>
                {audits.map((row) => (
                  <option key={String(row.id)} value={String(row.id)}>
                    {String(row.title ?? '')} ({String(row.status ?? '')})
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 280 }}>
              <Select label="Checklist template" value={applyForm.templateId} onChange={(e) => setApplyForm({ ...applyForm, templateId: e.target.value })}>
                <option value="">Select template</option>
                {templates.map((row) => (
                  <option key={String(row.id)} value={String(row.id)}>
                    {String(row.name ?? row.code)} v{String(row.templateVersion ?? '')}
                  </option>
                ))}
              </Select>
            </div>
            <Button loading={busy} disabled={!applyForm.auditId || !applyForm.templateId} onClick={() => void applyTemplate()}>
              Apply checklist template
            </Button>
          </Stack>
        </Can>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Regulatory submission packs</h2>
        <Can anyOf="qms:write:qms">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 180 }}>
              <Select label="Pack type" value={packForm.packType} onChange={(e) => setPackForm({ ...packForm, packType: e.target.value })}>
                {['NABH', 'DPDP', 'BMW', 'CLINICAL_ESTABLISHMENT', 'PCPNDT', 'AERB', 'NDPS', 'FIRE_SAFETY', 'QMS_ANNUAL'].map((t) => (
                  <option key={t} value={t}>
                    {t}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 220 }}>
              <Input label="Title" value={packForm.title} onChange={(e) => setPackForm({ ...packForm, title: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Period from" type="date" value={packForm.periodFrom} onChange={(e) => setPackForm({ ...packForm, periodFrom: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Period to" type="date" value={packForm.periodTo} onChange={(e) => setPackForm({ ...packForm, periodTo: e.target.value })} />
            </div>
            <Button loading={busy} onClick={() => void generatePack()}>
              Generate pack
            </Button>
          </Stack>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Type</TableHead>
              <TableHead>Title</TableHead>
              <TableHead>Period</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Reference</TableHead>
              <TableHead>Generated</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {packs.length === 0 ? (
              <TableRow>
                <TableCell>No submission packs yet.</TableCell>
              </TableRow>
            ) : (
              packs.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.packType ?? '')}</TableCell>
                  <TableCell>{String(row.title ?? '')}</TableCell>
                  <TableCell>
                    {String(row.periodFrom ?? '-')} to {String(row.periodTo ?? '-')}
                  </TableCell>
                  <TableCell>{String(row.status ?? '')}</TableCell>
                  <TableCell>{String(row.referenceNo ?? '-')}</TableCell>
                  <TableCell>{row.generatedAt ? new Date(String(row.generatedAt)).toLocaleString() : '-'}</TableCell>
                  <TableCell>
                    <Can anyOf="qms:write:qms">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {row.status === 'DRAFT' ? (
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void updatePack(row, 'READY')}>
                            Mark ready
                          </Button>
                        ) : null}
                        {row.status !== 'SUBMITTED' && row.status !== 'ARCHIVED' ? (
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void updatePack(row, 'SUBMITTED')}>
                            Mark submitted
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
