'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  PageHeader,
  Select,
  Stack,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  Textarea,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { PageSkeleton } from '@/components/ux/page-skeleton';
import { statusLabel } from '@/lib/labels';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { useApi } from '@/lib/use-api';

interface HandoffView {
  id: string;
  patientId: string;
  encounterId: string | null;
  sourceDepartment: string;
  targetDepartment: string;
  sourceType: string;
  targetType: string;
  title: string;
  summary: string | null;
  priority: string;
  status: string;
  rejectionReason: string | null;
  requestedAt: string;
  acceptedAt: string | null;
  completedAt: string | null;
  slaDueAt: string | null;
  overdue: boolean;
}

const DEPARTMENTS = [
  'EMERGENCY',
  'OPD',
  'IPD',
  'OT',
  'ICU',
  'LABORATORY',
  'RADIOLOGY',
  'PHARMACY',
  'BILLING',
  'INSURANCE',
  'DISCHARGE',
  'MRD',
];

const STATUSES = ['ALL', 'PENDING', 'ACCEPTED', 'COMPLETED', 'REJECTED', 'CANCELLED'];

function tone(status: string): 'success' | 'critical' | 'warning' | 'information' {
  if (status === 'COMPLETED') return 'success';
  if (status === 'REJECTED') return 'critical';
  if (status === 'ACCEPTED') return 'warning';
  return 'information';
}

function errorText(error: unknown, fallback: string): string {
  return error instanceof Error ? error.message : fallback;
}

export default function HandoffsPage() {
  const { apiFetch, isReady } = useApi();
  const [rows, setRows] = useState<HandoffView[]>([]);
  const [status, setStatus] = useState('ALL');
  const [targetDepartment, setTargetDepartment] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState<string | null>(null);
  const [form, setForm] = useState({
    patientId: '',
    encounterId: '',
    sourceDepartment: 'EMERGENCY',
    targetDepartment: 'IPD',
    sourceType: 'ED',
    targetType: 'IPD',
    title: '',
    summary: '',
    priority: 'ROUTINE',
    slaDueAt: '',
  });

  const load = useCallback(async () => {
    if (!isReady) return;
    setLoading(true);
    try {
      const params = new URLSearchParams();
      if (status !== 'ALL') params.set('status', status);
      if (targetDepartment.trim()) params.set('targetDepartment', targetDepartment.trim());
      const query = params.toString();
      const data = await apiFetch<HandoffView[]>(`/handoffs${query ? `?${query}` : ''}`);
      setRows(Array.isArray(data) ? data : []);
      setError(null);
    } catch (e) {
      setError(errorText(e, 'Failed to load handoffs'));
    } finally {
      setLoading(false);
    }
  }, [apiFetch, isReady, status, targetDepartment]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['handoff'], load);

  async function act(id: string, action: 'accept' | 'complete' | 'cancel' | 'reject') {
    setBusy(id);
    try {
      let body: string | undefined;
      if (action === 'reject') {
        const reason = typeof window !== 'undefined' ? window.prompt('Rejection reason') : null;
        if (!reason?.trim()) return;
        body = JSON.stringify({ reason: reason.trim() });
      }
      await apiFetch(`/handoffs/${id}/${action}`, { method: 'POST', body });
      setNotice(`Handoff ${action}ed`);
      await load();
    } catch (e) {
      setError(errorText(e, `Failed to ${action} handoff`));
    } finally {
      setBusy(null);
    }
  }

  async function create() {
    setBusy('create');
    try {
      await apiFetch('/handoffs', {
        method: 'POST',
        body: JSON.stringify({
          patientId: form.patientId.trim(),
          encounterId: form.encounterId.trim() || undefined,
          sourceDepartment: form.sourceDepartment,
          targetDepartment: form.targetDepartment,
          sourceType: form.sourceType,
          targetType: form.targetType,
          title: form.title.trim(),
          summary: form.summary.trim() || undefined,
          priority: form.priority,
          slaDueAt: form.slaDueAt ? new Date(form.slaDueAt).toISOString() : undefined,
        }),
      });
      setNotice('Handoff created');
      setForm((current) => ({ ...current, patientId: '', encounterId: '', title: '', summary: '', slaDueAt: '' }));
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to create handoff'));
    } finally {
      setBusy(null);
    }
  }

  if (loading && rows.length === 0) {
    return (
      <div style={{ padding: 24 }}>
        <PageSkeleton />
      </div>
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Cross-department handoffs')}
        description="Encounter-centric handoff tasks with ownership, acceptance and SLA tracking across ED, IPD, OT, diagnostics, pharmacy and billing."
      />
      <Stack gap="lg">
        {error ? (
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
            <StatusIndicator tone="critical" label={error} />
            <Button size="sm" variant="outline" onClick={() => void load()}>
              {t('Retry')}
            </Button>
          </div>
        ) : null}
        {notice ? <StatusIndicator tone="success" label={notice} /> : null}

        <Can anyOf="workflow:write:handoff">
          <ContentPanel>
            <h3 style={{ marginTop: 0 }}>Raise handoff</h3>
            <Stack gap="sm">
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 8 }}>
                <Input
                  placeholder="Patient ID"
                  value={form.patientId}
                  onChange={(e) => setForm({ ...form, patientId: e.target.value })}
                />
                <Input
                  placeholder="Encounter ID (optional)"
                  value={form.encounterId}
                  onChange={(e) => setForm({ ...form, encounterId: e.target.value })}
                />
                <Select
                  value={form.sourceDepartment}
                  onChange={(e) => setForm({ ...form, sourceDepartment: e.target.value })}
                  aria-label="Source department"
                >
                  {DEPARTMENTS.map((department) => (
                    <option key={department} value={department}>
                      {department}
                    </option>
                  ))}
                </Select>
                <Select
                  value={form.targetDepartment}
                  onChange={(e) => setForm({ ...form, targetDepartment: e.target.value })}
                  aria-label="Target department"
                >
                  {DEPARTMENTS.map((department) => (
                    <option key={department} value={department}>
                      {department}
                    </option>
                  ))}
                </Select>
                <Select
                  value={form.priority}
                  onChange={(e) => setForm({ ...form, priority: e.target.value })}
                  aria-label="Priority"
                >
                  <option value="ROUTINE">{statusLabel('ROUTINE')}</option>
                  <option value="URGENT">{statusLabel('URGENT')}</option>
                  <option value="STAT">{statusLabel('STAT')}</option>
                </Select>
                <Input
                  type="datetime-local"
                  aria-label="SLA due at"
                  value={form.slaDueAt}
                  onChange={(e) => setForm({ ...form, slaDueAt: e.target.value })}
                />
              </div>
              <Input
                placeholder="Handoff title"
                value={form.title}
                onChange={(e) => setForm({ ...form, title: e.target.value })}
              />
              <Textarea
                placeholder="Clinical/operational summary"
                value={form.summary}
                onChange={(e) => setForm({ ...form, summary: e.target.value })}
                rows={2}
              />
              <div>
                <Button
                  size="sm"
                  loading={busy === 'create'}
                  disabled={!form.patientId.trim() || !form.title.trim()}
                  onClick={() => void create()}
                >
                  Create handoff
                </Button>
              </div>
            </Stack>
          </ContentPanel>
        </Can>

        <ContentPanel>
          <h3 style={{ marginTop: 0 }}>Handoff inbox</h3>
          <Stack gap="sm">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              <Select value={status} onChange={(e) => setStatus(e.target.value)} aria-label="Status filter">
                {STATUSES.map((value) => (
                  <option key={value} value={value}>
                    {value === 'ALL' ? 'All statuses' : statusLabel(value)}
                  </option>
                ))}
              </Select>
              <Select
                value={targetDepartment}
                onChange={(e) => setTargetDepartment(e.target.value)}
                aria-label="Target department filter"
              >
                <option value="">All departments</option>
                {DEPARTMENTS.map((department) => (
                  <option key={department} value={department}>
                    {department}
                  </option>
                ))}
              </Select>
              <Button size="sm" variant="outline" onClick={() => void load()}>
                Refresh
              </Button>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Handoff</TableHead>
                  <TableHead>Route</TableHead>
                  <TableHead>Priority</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>SLA</TableHead>
                  <TableHead>Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {rows.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={6}>No handoffs found.</TableCell>
                  </TableRow>
                ) : (
                  rows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>
                        <strong>{row.title}</strong>
                        <div style={{ fontSize: 12, opacity: 0.7 }}>
                          Patient {row.patientId.slice(0, 8)} {row.summary ? `- ${row.summary}` : ''}
                        </div>
                      </TableCell>
                      <TableCell>
                        {row.sourceDepartment} → {row.targetDepartment}
                      </TableCell>
                      <TableCell>
                        <Badge variant={row.priority === 'STAT' ? 'critical' : row.priority === 'URGENT' ? 'warning' : 'neutral'}>
                          {statusLabel(row.priority)}
                        </Badge>
                      </TableCell>
                      <TableCell>
                        <Badge variant={tone(row.status)}>{statusLabel(row.status)}</Badge>
                        {row.rejectionReason ? <div style={{ fontSize: 12 }}>{row.rejectionReason}</div> : null}
                      </TableCell>
                      <TableCell>{row.overdue ? statusLabel('OVERDUE') : row.slaDueAt ?? '-'}</TableCell>
                      <TableCell>
                        <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
                          {row.status === 'PENDING' ? (
                            <>
                              <Can anyOf="workflow:accept:handoff">
                                <Button size="sm" loading={busy === row.id} onClick={() => void act(row.id, 'accept')}>
                                  Accept
                                </Button>
                                <Button
                                  size="sm"
                                  variant="outline"
                                  loading={busy === row.id}
                                  onClick={() => void act(row.id, 'reject')}
                                >
                                  Reject
                                </Button>
                              </Can>
                            </>
                          ) : null}
                          {row.status === 'ACCEPTED' ? (
                            <Can anyOf="workflow:accept:handoff">
                              <Button size="sm" loading={busy === row.id} onClick={() => void act(row.id, 'complete')}>
                                Complete
                              </Button>
                            </Can>
                          ) : null}
                          {row.status === 'PENDING' || row.status === 'ACCEPTED' ? (
                            <Can anyOf="workflow:write:handoff">
                              <Button
                                size="sm"
                                variant="outline"
                                loading={busy === row.id}
                                onClick={() => void act(row.id, 'cancel')}
                              >
                                Cancel
                              </Button>
                            </Can>
                          ) : null}
                        </div>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </Stack>
        </ContentPanel>
      </Stack>
    </div>
  );
}
