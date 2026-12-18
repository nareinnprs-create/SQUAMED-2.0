'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, Modal, PageHeader, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { DataTable } from '@/components/data-table';
import { Can } from '@/components/can';

type Row = Record<string, unknown>;

interface Finding {
  id: string;
  summary: string;
  confidence: number | null;
  critical: boolean;
}

export function ImagingAiWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [routes, setRoutes] = useState<Row[]>([]);
  const [dispatches, setDispatches] = useState<Row[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [routeList, dispatchList] = await Promise.all([
        apiFetch<Row[]>('/imaging/ai/routes').catch(() => [] as Row[]),
        apiFetch<Row[]>('/imaging/ai/dispatches').catch(() => [] as Row[]),
      ]);
      setRoutes(routeList ?? []);
      setDispatches(dispatchList ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load imaging AI');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['imaging', 'radiology'], load);

  const [dispatchOpen, setDispatchOpen] = useState(false);
  const [radOrderId, setRadOrderId] = useState('');
  const [modalError, setModalError] = useState<string | null>(null);

  async function createDispatch() {
    setBusy('new');
    setModalError(null);
    try {
      await apiFetch('/imaging/ai/dispatches', { method: 'POST', body: JSON.stringify({ radOrderId }) });
      setDispatchOpen(false);
      setRadOrderId('');
      setNotice('Study dispatched to AI');
      await load();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to dispatch the study');
    } finally {
      setBusy(null);
    }
  }

  const [findingsTarget, setFindingsTarget] = useState<Row | null>(null);
  const [findings, setFindings] = useState<Finding[]>([]);
  const [summary, setSummary] = useState('');
  const [critical, setCritical] = useState(false);

  async function openFindings(dispatch: Row) {
    setFindingsTarget(dispatch);
    setFindings([]);
    setModalError(null);
    try {
      setFindings((await apiFetch<Finding[]>(`/imaging/ai/dispatches/${String(dispatch.id)}/findings`)) ?? []);
    } catch (e) {
      setFindings([]);
      setModalError(e instanceof Error ? e.message : 'Failed to load findings');
    }
  }

  async function addFinding() {
    if (!findingsTarget) return;
    setBusy('finding');
    setModalError(null);
    try {
      await apiFetch(`/imaging/ai/dispatches/${String(findingsTarget.id)}/findings`, {
        method: 'POST',
        body: JSON.stringify({ summary, critical }),
      });
      setFindings((await apiFetch<Finding[]>(`/imaging/ai/dispatches/${String(findingsTarget.id)}/findings`)) ?? []);
      setSummary('');
      setCritical(false);
      setNotice('Finding recorded');
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to record the finding');
    } finally {
      setBusy(null);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title="Imaging AI"
        description="Routes, dispatches and AI findings."
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              Refresh
            </Button>
            <Can anyOf="imaging:manage:ai">
              <Button
                onClick={() => {
                  setModalError(null);
                  setDispatchOpen(true);
                }}
              >
                Dispatch a study
              </Button>
            </Can>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Routes</h2>
          <DataTable rows={routes} empty="No AI routes configured." />
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Dispatches</h2>
          <Table>
            <TableHead>
              <TableRow>
                <TableHeader>Study</TableHeader>
                <TableHeader>Status</TableHeader>
                <TableHeader>Detail</TableHeader>
                <TableHeader />
              </TableRow>
            </TableHead>
            <TableBody>
              {dispatches.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={4}>No studies dispatched.</TableCell>
                </TableRow>
              ) : null}
              {dispatches.map((dispatch) => (
                <TableRow key={String(dispatch.id)}>
                  <TableCell>{String(dispatch.radOrderId ?? dispatch.id).slice(0, 8)}</TableCell>
                  <TableCell>
                    <Badge variant={String(dispatch.status).toUpperCase() === 'SENT' ? 'success' : String(dispatch.status).toUpperCase() === 'FAILED' ? 'critical' : 'warning'}>{String(dispatch.status ?? '—')}</Badge>
                  </TableCell>
                  <TableCell>{String(dispatch.detail ?? '—')}</TableCell>
                  <TableCell>
                    <Button size="sm" variant="outline" onClick={() => void openFindings(dispatch)}>
                      Findings
                    </Button>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>
      </Stack>

      <Modal
        open={dispatchOpen}
        onClose={() => setDispatchOpen(false)}
        title="Dispatch a study to AI"
        footer={
          <>
            <Button variant="outline" onClick={() => setDispatchOpen(false)}>
              Cancel
            </Button>
            <Button loading={busy === 'new'} disabled={!radOrderId} onClick={() => void createDispatch()}>
              Dispatch
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Input label="Radiology order id" value={radOrderId} onChange={(e) => setRadOrderId(e.target.value)} />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(findingsTarget)}
        onClose={() => setFindingsTarget(null)}
        title="AI findings"
        footer={
          <Button variant="outline" onClick={() => setFindingsTarget(null)}>
            Close
          </Button>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          {findings.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No findings yet.</span> : null}
          {findings.map((finding) => (
            <div key={finding.id} style={{ fontSize: 14 }}>
              {finding.critical ? <Badge variant="critical">critical</Badge> : null} {finding.summary}
            </div>
          ))}
          <Can anyOf="imaging:manage:ai">
            <Input label="Finding" value={summary} onChange={(e) => setSummary(e.target.value)} />
            <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
              <input type="checkbox" checked={critical} onChange={(e) => setCritical(e.target.checked)} />
              Critical finding
            </label>
            <Button loading={busy === 'finding'} disabled={!summary} onClick={() => void addFinding()}>
              Add finding
            </Button>
          </Can>
        </Stack>
      </Modal>
    </div>
  );
}
