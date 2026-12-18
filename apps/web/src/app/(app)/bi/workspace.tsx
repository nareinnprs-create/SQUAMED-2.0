'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, ContentPanel, Input, PageHeader, Stack, StatusIndicator } from '@squamed/ui';
import { DataTable } from '@/components/data-table';
import { Can } from '@/components/can';

type Row = Record<string, unknown>;

// Only these seats have a dashboard definition in BiService; every other reader gets the executive one.
const DASHBOARD_ROLES = ['CEO', 'COO', 'CFO', 'CMO', 'NURSING', 'FACILITIES'];

function localPeriod(date: Date): string {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;
}

export function BiWorkspace({
  apiFetch,
  apiFetchRaw,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  apiFetchRaw?: (p: string, o?: RequestInit) => Promise<Response>;
}) {
  const [period, setPeriod] = useState(() => localPeriod(new Date()));
  const [role, setRole] = useState('');
  const [kpis, setKpis] = useState<Row[] | Row | null>(null);
  const [dashboard, setDashboard] = useState<Row[] | Row | null>(null);
  const [reconcile, setReconcile] = useState<Row[] | Row | null>(null);
  const [twin, setTwin] = useState<Row | null>(null);
  const [cohort, setCohort] = useState<Row[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    void (async () => {
      try {
        const me = await apiFetch<{ roles?: string[] }>('/auth/me');
        const primary = (me?.roles?.[0] ?? 'CEO').toUpperCase();
        setRole(DASHBOARD_ROLES.includes(primary) ? primary : 'CEO');
      } catch {
        setRole('CEO');
      }
    })();
  }, [apiFetch]);

  const load = useCallback(async () => {
    setBusy(true);
    try {
      const [kpiData, dash, rec, twinData] = await Promise.all([
        apiFetch<Row[] | Row>(`/bi/kpis?period=${period}`).catch(() => null),
        role ? apiFetch<Row[] | Row>(`/bi/dashboards/${role}?period=${period}`).catch(() => null) : Promise.resolve(null),
        apiFetch<Row[] | Row>(`/bi/reconcile?period=${period}`).catch(() => null),
        apiFetch<Row>('/bi/operations-twin').catch(() => null),
      ]);
      setKpis(kpiData);
      setDashboard(dash);
      setReconcile(rec);
      setTwin(twinData);
      const research = await apiFetch<{ patients?: Row[] }>('/research/deidentified-patients?limit=25').catch(() => null);
      setCohort((research?.patients ?? []) as Row[]);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the executive view');
    } finally {
      setBusy(false);
    }
  }, [apiFetch, period, role]);

  useEffect(() => {
    if (role) void load();
  }, [load, role]);

  async function sync() {
    setBusy(true);
    setError(null);
    try {
      const result = await apiFetch<{ eventsSynced?: number }>('/bi/sync', { method: 'POST' });
      setNotice(`Synced ${String(result?.eventsSynced ?? 0)} events into the mart.`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to sync the BI mart');
    } finally {
      setBusy(false);
    }
  }

  async function exportCsv() {
    if (!apiFetchRaw) return;
    setBusy(true);
    setError(null);
    try {
      const response = await apiFetchRaw(`/bi/exports?period=${encodeURIComponent(period)}`);
      const blob = await response.blob();
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = `bi-${period}.csv`;
      link.click();
      URL.revokeObjectURL(url);
      setNotice(`Exported KPIs for ${period}.`);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to export KPIs');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title="Executive view"
        description="Hospital-scoped KPIs, your role dashboard and the reconciliation state."
        actions={
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
            <div style={{ width: 140 }}>
              <Input label="Period" value={period} onChange={(e) => setPeriod(e.target.value)} placeholder="2026-12" />
            </div>
            <Can anyOf="bi:write:bi">
              <Button variant="outline" loading={busy} onClick={() => void sync()}>
                Sync now
              </Button>
            </Can>
            <Button variant="outline" loading={busy} onClick={() => void exportCsv()}>
              Export CSV
            </Button>
            <Button variant="outline" loading={busy} onClick={() => void load()}>
              Refresh
            </Button>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        {/* H2.3: the live twin - what is true now, what is projected, and the arithmetic behind it. */}
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Operations twin</h2>
          {twin ? (
            <Stack gap={8}>
              {(['ed', 'beds', 'theatre'] as const).map((flow) => {
                const node = twin[flow] as { current?: Row; projected?: Row; basis?: string[] } | undefined;
                if (!node) return null;
                return (
                  <div key={flow} style={{ fontSize: 13 }}>
                    <strong style={{ textTransform: 'capitalize' }}>{flow}</strong>
                    {' — now: '}
                    {Object.entries(node.current ?? {})
                      .map(([k, v]) => `${k} ${v}`)
                      .join(', ')}
                    {' · projected: '}
                    {Object.entries(node.projected ?? {})
                      .map(([k, v]) => `${k} ${v}`)
                      .join(', ')}
                    {node.basis?.length ? (
                      <div style={{ color: 'var(--sq-fg-muted)', fontSize: 12 }}>{node.basis.join(' · ')}</div>
                    ) : null}
                  </div>
                );
              })}
            </Stack>
          ) : (
            <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No operations data for this hospital yet.</span>
          )}
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>KPIs</h2>
          <DataTable rows={kpis} empty="No KPIs for this period." />
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{role ? `${role} dashboard` : 'Dashboard'}</h2>
          <DataTable rows={dashboard} empty="No dashboard for this role." />
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Reconciliation</h2>
          <DataTable rows={reconcile} empty="No reconciliation data." />
        </ContentPanel>

        {/* H4.4: the research extract carries no direct identifiers. */}
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Research extract (de-identified)</h2>
          <DataTable rows={cohort} empty="No cohort rows." />
        </ContentPanel>

      </Stack>
    </div>
  );
}
