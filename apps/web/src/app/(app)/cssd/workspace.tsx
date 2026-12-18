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
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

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

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title="CSSD"
        description="Sterile trays, cycles and traceability."
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              Refresh
            </Button>
            <Can anyOf="ops:write:cssd">
              <Button onClick={() => setTrayOpen(true)}>Register tray</Button>
            </Can>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Trays</h2>
          <Table>
            <TableHead>
              <TableRow>
                <TableHeader>Code</TableHeader>
                <TableHeader>Name</TableHeader>
                <TableHeader>Status</TableHeader>
                <TableHeader />
              </TableRow>
            </TableHead>
            <TableBody>
              {trays.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={4}>No trays registered.</TableCell>
                </TableRow>
              ) : null}
              {trays.map((tray) => {
                const latest = traceability.find((t) => t.tray.id === tray.id)?.cycles.slice(-1)[0];
                return (
                  <TableRow key={tray.id}>
                    <TableCell>{tray.code}</TableCell>
                    <TableCell>{tray.name}</TableCell>
                    <TableCell>
                      <Badge variant={trayTone(tray.status)}>{tray.status}</Badge>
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
                              Start cycle
                            </Button>
                          ) : null}
                          {latest && latest.status.toUpperCase() === 'RUNNING' ? (
                            <Button size="sm" variant="outline" disabled={busy === latest.id} onClick={() => setCompleteTarget(latest)}>
                              Complete cycle
                            </Button>
                          ) : null}
                          {tray.status.toUpperCase() === 'AVAILABLE' ? (
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === tray.id}
                              onClick={() => void act(`/ops/cssd/trays/${tray.id}/issue`, {}, tray.id, 'Tray issued')}
                            >
                              Issue
                            </Button>
                          ) : null}
                          {tray.status.toUpperCase() === 'ISSUED' ? (
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === tray.id}
                              onClick={() => void act(`/ops/cssd/trays/${tray.id}/return`, {}, tray.id, 'Tray returned')}
                            >
                              Return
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
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Traceability</h2>
          <Table>
            <TableHead>
              <TableRow>
                <TableHeader>Tray</TableHeader>
                <TableHeader>Cycles</TableHeader>
                <TableHeader>Last cycle</TableHeader>
                <TableHeader>Last result</TableHeader>
              </TableRow>
            </TableHead>
            <TableBody>
              {traceability.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={4}>No cycles recorded.</TableCell>
                </TableRow>
              ) : null}
              {traceability.map((entry) => {
                const last = entry.cycles.slice(-1)[0];
                return (
                  <TableRow key={entry.tray.id}>
                    <TableCell>{entry.tray.code}</TableCell>
                    <TableCell>{entry.cycles.length}</TableCell>
                    <TableCell>{last ? `#${last.cycleNumber} ${last.status}` : '—'}</TableCell>
                    <TableCell>{last?.result ?? '—'}</TableCell>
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
        title="Register tray"
        footer={
          <>
            <Button variant="outline" onClick={() => setTrayOpen(false)}>
              Cancel
            </Button>
            <Button loading={busy === 'new'} disabled={!trayForm.code || !trayForm.name} onClick={() => void createTray()}>
              Register
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label="Code" value={trayForm.code} onChange={(e) => setTrayForm({ ...trayForm, code: e.target.value })} />
          <Input label="Name" value={trayForm.name} onChange={(e) => setTrayForm({ ...trayForm, name: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(completeTarget)}
        onClose={() => setCompleteTarget(null)}
        title="Complete cycle"
        footer={
          <>
            <Button variant="outline" onClick={() => setCompleteTarget(null)}>
              Cancel
            </Button>
            <Button loading={Boolean(busy)} onClick={() => void completeCycle()}>
              Complete
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label="Result" value={result} onChange={(e) => setResult(e.target.value)}>
            <option value="pass">Pass</option>
            <option value="fail">Fail</option>
          </Select>
        </Stack>
      </Modal>
    </div>
  );
}
