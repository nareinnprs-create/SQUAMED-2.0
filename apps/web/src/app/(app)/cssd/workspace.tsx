'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  Modal,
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
  t,
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { humanizeLabel } from '@/lib/labels';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { BiomedicalPanel } from './BiomedicalPanel';
import { ConsumablesPanel } from './ConsumablesPanel';

interface Tray {
  id: string;
  code: string;
  name: string;
  status: string;
}

interface Cycle {
  id: string;
  trayId: string;
  cycleNumber: number;
  status: string;
  result: string | null;
  completedAt: string | null;
}

interface Traceability {
  tray: Tray;
  cycles: Cycle[];
}

interface ScheduleOption {
  id: string;
  patientId?: string;
  patientName?: string | null;
  procedureName: string;
  status: string;
  scheduledStartAt: string | null;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

function trayTone(status: string): BadgeVariant {
  const s = status.toLowerCase();
  if (s === 'sterile' || s === 'available') return 'success';
  if (s === 'in_use' || s === 'issued' || s === 'in_cycle') return 'warning';
  if (s === 'contaminated') return 'critical';
  return 'neutral';
}

/** CSSD: sterile trays, cycles and traceability. */
export function CssdWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [trays, setTrays] = useState<Tray[]>([]);
  const [traceability, setTraceability] = useState<Traceability[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const trayList = await apiFetch<Tray[]>('/ops/cssd/trays').catch(() => [] as Tray[]);
      const trace = await Promise.all(
        (trayList ?? []).map((tray) =>
          apiFetch<Traceability>(`/ops/cssd/traceability?trayId=${encodeURIComponent(tray.id)}`).catch(() => null),
        ),
      );
      setTrays(trayList ?? []);
      setTraceability(trace.filter((entry): entry is Traceability => Boolean(entry?.tray)));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load CSSD');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 20000);
    return () => clearInterval(timer);
  }, [load]);

  // Realtime: another seat's write repaints this board without waiting for the poll.
  useRealtimeRefresh(['ops'], load);

  async function act(path: string, body: unknown, key: string, done: string): Promise<boolean> {
    setBusy(key);
    setError(null);
    try {
      await apiFetch(path, { method: 'POST', body: JSON.stringify(body) });
      setNotice(done);
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : done);
      return false;
    } finally {
      setBusy(null);
    }
  }

  const [trayOpen, setTrayOpen] = useState(false);
  const [trayForm, setTrayForm] = useState({ code: '', name: '' });

  async function createTray() {
    setBusy('new');
    setError(null);
    try {
      await apiFetch('/ops/cssd/trays', { method: 'POST', body: JSON.stringify(trayForm) });
      setTrayOpen(false);
      setTrayForm({ code: '', name: '' });
      setNotice('Tray registered');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to register the tray');
    } finally {
      setBusy(null);
    }
  }

  const [completeTarget, setCompleteTarget] = useState<Cycle | null>(null);
  const [result, setResult] = useState('pass');

  async function completeCycle() {
    if (!completeTarget) return;
    const ok = await act(`/ops/cssd/cycles/${completeTarget.id}/complete`, { result }, completeTarget.id, 'Cycle completed');
    if (ok) setCompleteTarget(null);
  }

  const [issueTarget, setIssueTarget] = useState<Tray | null>(null);
  const [issueScheduleId, setIssueScheduleId] = useState('');
  const [schedules, setSchedules] = useState<ScheduleOption[]>([]);

  async function openIssue(tray: Tray) {
    setError(null);
    setIssueTarget(tray);
    setIssueScheduleId('');
    setSchedules([]);
    try {
      setSchedules((await apiFetch<ScheduleOption[]>('/surgery/schedules').catch(() => [] as ScheduleOption[])) ?? []);
    } catch {
      setSchedules([]);
    }
  }

  async function submitIssue() {
    if (!issueTarget) return;
    const ok = await act(
      `/ops/cssd/trays/${issueTarget.id}/issue`,
      { surgeryScheduleId: issueScheduleId || undefined },
      issueTarget.id,
      'Tray issued',
    );
    if (ok) setIssueTarget(null);
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('CSSD')}
        description={t('Sterile trays, cycles and traceability.')}
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
            <Can anyOf="ops:write:cssd">
              <Button
                onClick={() => {
                  setError(null);
                  setTrayOpen(true);
                }}
              >
                {t('Register tray')}
              </Button>
            </Can>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Trays')}</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Code')}</TableHead>
                <TableHead>{t('Name')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {trays.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={4}>{t('No trays registered.')}</TableCell>
                </TableRow>
              ) : null}
              {trays.map((tray) => {
                const latest = traceability.find((t) => t.tray.id === tray.id)?.cycles.slice(-1)[0];
                return (
                  <TableRow key={tray.id}>
                    <TableCell>{tray.code}</TableCell>
                    <TableCell>{tray.name}</TableCell>
                    <TableCell>
                      <Badge variant={trayTone(tray.status)}>{humanizeLabel(tray.status)}</Badge>
                    </TableCell>
                    <TableCell>
                      <Can anyOf="ops:write:cssd">
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          {tray.status.toUpperCase() === 'AVAILABLE' ? (
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === tray.id}
                              onClick={() => void act(`/ops/cssd/trays/${tray.id}/cycles`, {}, tray.id, 'Cycle started')}
                            >
                              {t('Start cycle')}
                            </Button>
                          ) : null}
                          {latest && latest.status.toUpperCase() === 'RUNNING' ? (
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === latest.id}
                              onClick={() => {
                                setError(null);
                                setCompleteTarget(latest);
                              }}
                            >
                              {t('Complete cycle')}
                            </Button>
                          ) : null}
                          {tray.status.toUpperCase() === 'AVAILABLE' ? (
                            <Button size="sm" variant="outline" disabled={busy === tray.id} onClick={() => void openIssue(tray)}>
                              {t('Issue')}
                            </Button>
                          ) : null}
                          {tray.status.toUpperCase() === 'ISSUED' ? (
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === tray.id}
                              onClick={() => void act(`/ops/cssd/trays/${tray.id}/return`, {}, tray.id, 'Tray returned')}
                            >
                              {t('Return')}
                            </Button>
                          ) : null}
                        </div>
                      </Can>
                    </TableCell>
                  </TableRow>
                );
              })}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Traceability')}</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Tray</TableHead>
                <TableHead>Cycles</TableHead>
                <TableHead>Last cycle</TableHead>
                <TableHead>Last result</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {traceability.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={4}>{t('No cycles recorded.')}</TableCell>
                </TableRow>
              ) : null}
              {traceability.map((entry) => {
                const last = entry.cycles.slice(-1)[0];
                return (
                  <TableRow key={entry.tray.id}>
                    <TableCell>{entry.tray.code}</TableCell>
                    <TableCell>{entry.cycles.length}</TableCell>
                    <TableCell>{last ? `#${last.cycleNumber} ${humanizeLabel(last.status)}` : '—'}</TableCell>
                    <TableCell>{last?.result ? humanizeLabel(last.result) : '—'}</TableCell>
                  </TableRow>
                );
              })}
            </TableBody>
          </Table>
        </ContentPanel>
      </Stack>

      <Modal
        open={trayOpen}
        onClose={() => setTrayOpen(false)}
        title={t('Register tray')}
        footer={
          <>
            <Button variant="outline" onClick={() => setTrayOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy === 'new'} disabled={!trayForm.code || !trayForm.name} onClick={() => void createTray()}>
              {t('Register')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label={t('Code')} value={trayForm.code} onChange={(e) => setTrayForm({ ...trayForm, code: e.target.value })} />
          <Input label={t('Name')} value={trayForm.name} onChange={(e) => setTrayForm({ ...trayForm, name: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(completeTarget)}
        onClose={() => setCompleteTarget(null)}
        title={t('Complete cycle')}
        footer={
          <>
            <Button variant="outline" onClick={() => setCompleteTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={Boolean(busy)} onClick={() => void completeCycle()}>
              {t('Complete')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label={t('Result')} value={result} onChange={(e) => setResult(e.target.value)}>
            <option value="pass">{t('Pass')}</option>
            <option value="fail">{t('Fail')}</option>
          </Select>
        </Stack>
      </Modal>

      <Modal
        open={Boolean(issueTarget)}
        onClose={() => setIssueTarget(null)}
        title={t('Issue tray')}
        description={issueTarget ? `${issueTarget.code} · ${issueTarget.name}` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setIssueTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy === issueTarget?.id} onClick={() => void submitIssue()}>
              {t('Issue tray')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label={t('Surgery case')} value={issueScheduleId} onChange={(e) => setIssueScheduleId(e.target.value)}>
            <option value="">{t('Not linked to a case')}</option>
            {schedules.map((schedule) => (
              <option key={schedule.id} value={schedule.id}>
                {schedule.patientName ? `${schedule.patientName} · ` : ''}
                {schedule.procedureName} · {humanizeLabel(schedule.status)}
                {schedule.scheduledStartAt ? ` · ${new Date(schedule.scheduledStartAt).toLocaleString()}` : ''}
              </option>
            ))}
          </Select>
        </Stack>
      </Modal>

      <div style={{ marginTop: 16 }}>
        <BiomedicalPanel apiFetch={apiFetch} />
      </div>
      <div style={{ marginTop: 16 }}>
        <ConsumablesPanel apiFetch={apiFetch} />
      </div>
    </div>
  );
}
