'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, ContentPanel, Input, PageHeader, Stack, StatusIndicator,
  t,
} from '@squamed/ui';
import { DataTable } from '@/components/data-table';
import { Can } from '@/components/can';
import { localMonth } from '@/lib/format-inr';
import { BiExpansionPanel } from './expansion-panel';

type Row = Record<string, unknown>;

// Only these seats have a dashboard definition in BiService; every other reader gets the executive one.
const DASHBOARD_ROLES = ['CEO', 'COO', 'CFO', 'CMO', 'NURSING', 'FACILITIES'];
const BENCHMARK_METRICS = ['OCCUPANCY', 'ED_WAIT', 'FREE_BEDS'];

function rowsFrom(data: Row | Row[] | null, key: 'kpis' | 'metrics'): Row[] | Row | null {
  if (!data) return null;
  if (Array.isArray(data)) return data;
  const nested = data[key];
  if (Array.isArray(nested)) return nested as Row[];
  return data;
}

export function BiWorkspace({
  apiFetch,
  apiFetchRaw,
  canManageExport = false,
  canWriteForecast = false,
  canReadTwin = false,
  canReadReport = false,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  apiFetchRaw?: (p: string, o?: RequestInit) => Promise<Response>;
  canManageExport?: boolean;
  canWriteForecast?: boolean;
  canReadTwin?: boolean;
  canReadReport?: boolean;
}) {
  const [view, setView] = useState<'overview' | 'expansion'>('overview');
  const [period, setPeriod] = useState(() => localMonth());
  const [role, setRole] = useState('');
  const [kpis, setKpis] = useState<Row[] | Row | null>(null);
  const [dashboard, setDashboard] = useState<Row[] | Row | null>(null);
  const [reconcile, setReconcile] = useState<Row[] | Row | null>(null);
  const [twin, setTwin] = useState<Row | null>(null);
  const [cohort, setCohort] = useState<Row[]>([]);
  const [group, setGroup] = useState<Row | null>(null);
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
      const [kpiData, dash, rec, twinData, groupData] = await Promise.all([
        apiFetch<Row[] | Row>(`/bi/kpis?period=${period}`).catch(() => null),
        role ? apiFetch<Row[] | Row>(`/bi/dashboards/${role}?period=${period}`).catch(() => null) : Promise.resolve(null),
        apiFetch<Row[] | Row>(`/bi/reconcile?period=${period}`).catch(() => null),
        apiFetch<Row>('/bi/operations-twin').catch(() => null),
        apiFetch<Row>('/bi/group-intelligence').catch(() => null),
      ]);
      setKpis(rowsFrom(kpiData, 'kpis'));
      setDashboard(rowsFrom(dash, 'metrics'));
      setReconcile(rec);
      setTwin(twinData);
      setGroup(groupData);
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
      const result = await apiFetch<{ eventsSynced?: number; period?: string; status?: string; kpis?: Row }>('/bi/sync', { method: 'POST' });
      setNotice(
        `Synced ${String(result?.eventsSynced ?? 0)} events and stored SQL snapshot for ${String(result?.period ?? period)} (${String(result?.status ?? 'OK')}).`,
      );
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

  async function exportBoardPack() {
    if (!apiFetchRaw) return;
    setBusy(true);
    setError(null);
    try {
      const response = await apiFetchRaw(`/bi/board-pack?period=${encodeURIComponent(period)}`);
      const blob = await response.blob();
      const url = URL.createObjectURL(blob);
      const win = window.open(url, '_blank');
      if (!win) {
        const link = document.createElement('a');
        link.href = url;
        link.download = `board-pack-${period}.html`;
        link.click();
      }
      setNotice(`Board pack generated for ${period}.`);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to generate the board pack');
    } finally {
      setBusy(false);
    }
  }

  const groupAvailable = group?.available === true;
  const groupHospitals = Array.isArray(group?.hospitals) ? (group.hospitals as Row[]) : [];
  const groupBenchmarks = (group?.benchmarks ?? null) as Row | null;
  const groupTotals = (group?.totals ?? null) as Row | null;

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Executive view')}
        description={t('Hospital-scoped KPIs, role dashboards, reconciliation and group benchmarks.')}
        actions={
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
            <div style={{ width: 140 }}>
              <Input label={t('Period')} value={period} onChange={(e) => setPeriod(e.target.value)} placeholder="2026-12" />
            </div>
            <Can anyOf="bi:write:bi">
              <Button variant="outline" loading={busy} onClick={() => void sync()}>
                Sync now
              </Button>
            </Can>
            <Button variant="outline" loading={busy} onClick={() => void exportCsv()}>
              {t('Export CSV')}
            </Button>
            <Button variant="outline" loading={busy} onClick={() => void exportBoardPack()}>
              Board pack
            </Button>
            <Button variant="outline" loading={busy} onClick={() => void load()}>
              {t('Refresh')}
            </Button>
            <Button variant="outline" onClick={() => window.print()}>
              Print
            </Button>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <div style={{ display: 'flex', gap: 8, margin: '12px 0 16px', flexWrap: 'wrap' }}>
        <Button variant={view === 'overview' ? 'primary' : 'outline'} size="sm" onClick={() => setView('overview')}>
          Executive overview
        </Button>
        <Button variant={view === 'expansion' ? 'primary' : 'outline'} size="sm" onClick={() => setView('expansion')}>
          Quality, benchmarks &amp; exports
        </Button>
      </div>

      {view === 'expansion' ? (
        <BiExpansionPanel
          apiFetch={apiFetch}
          apiFetchRaw={apiFetchRaw}
          period={period}
          canManageExport={canManageExport}
          canWriteForecast={canWriteForecast}
          canReadTwin={canReadTwin}
          canReadReport={canReadReport}
        />
      ) : null}

      {view === 'overview' ? (
      <Stack gap={16}>
        {/* H2.3: the live twin - what is true now, what is projected, and the arithmetic behind it. */}
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Operations twin</h2>
          {twin ? (
            <Stack gap={8}>
              {(['ed', 'beds', 'theatre'] as const).map((flow) => {
                const node = twin[flow] as {
                  current?: Row;
                  projected?: Row;
                  basis?: string[];
                  confidence?: string | number;
                  explanation?: string[];
                } | undefined;
                if (!node) return null;
                return (
                  <div key={flow} style={{ fontSize: 13 }}>
                    <strong style={{ textTransform: 'capitalize' }}>{flow}</strong>
                    {node.confidence != null ? ` | confidence ${String(node.confidence)}%` : ''}
                    {' | now: '}
                    {Object.entries(node.current ?? {})
                      .map(([k, v]) => `${k} ${v}`)
                      .join(', ')}
                    {' | projected: '}
                    {Object.entries(node.projected ?? {})
                      .map(([k, v]) => `${k} ${v}`)
                      .join(', ')}
                    {node.explanation?.length ? (
                      <div style={{ color: 'var(--sq-fg)', fontSize: 12, marginTop: 2 }}>{node.explanation.join(' ')}</div>
                    ) : null}
                    {node.basis?.length ? (
                      <div style={{ color: 'var(--sq-fg-muted)', fontSize: 12 }}>{node.basis.join(' | ')}</div>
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

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Group intelligence &amp; benchmarks</h2>
          {groupAvailable ? (
            <Stack gap={12}>
              <DataTable rows={groupTotals} empty="No group totals." />
              <DataTable rows={groupHospitals} empty="No hospital capacity data for this group." />
              {BENCHMARK_METRICS.map((metric) => {
                const board = groupBenchmarks?.[metric] as Row | undefined;
                const rows = Array.isArray(board?.rows) ? (board.rows as Row[]) : [];
                return (
                  <div key={metric}>
                    <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Benchmark: {metric}</h3>
                    <DataTable rows={rows} empty="No hospital has opted in for this benchmark yet." />
                  </div>
                );
              })}
            </Stack>
          ) : (
            <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
              {group?.reason ? String(group.reason) : 'This hospital is not part of a group.'}
            </span>
          )}
        </ContentPanel>

        {/* H4.4: the research extract carries no direct identifiers. */}
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Research extract (de-identified)</h2>
          <DataTable rows={cohort} empty="No cohort rows." />
        </ContentPanel>
      </Stack>
      ) : null}
    </div>
  );
}
