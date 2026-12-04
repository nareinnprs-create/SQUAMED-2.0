'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, ContentPanel, Input, PageHeader, Stack, StatusIndicator } from '@squamed/ui';
import { DataTable } from '@/components/data-table';

type Row = Record<string, unknown>;

export function BiWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [period, setPeriod] = useState(new Date().toISOString().slice(0, 7));
  const [role, setRole] = useState('');
  const [kpis, setKpis] = useState<Row[] | Row | null>(null);
  const [dashboard, setDashboard] = useState<Row[] | Row | null>(null);
  const [reconcile, setReconcile] = useState<Row[] | Row | null>(null);
  const [exports, setExports] = useState<Row[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    void (async () => {
      try {
        const me = await apiFetch<{ roles?: string[] }>('/auth/me');
        setRole(me?.roles?.[0] ?? 'CEO');
      } catch {
        setRole('CEO');
      }
    })();
  }, [apiFetch]);

  const load = useCallback(async () => {
    setBusy(true);
    try {
      const [kpiData, dash, rec, exp] = await Promise.all([
        apiFetch<Row[] | Row>(`/bi/kpis?period=${period}`).catch(() => null),
        role ? apiFetch<Row[] | Row>(`/bi/dashboards/${role}?period=${period}`).catch(() => null) : Promise.resolve(null),
        apiFetch<Row[] | Row>(`/bi/reconcile?period=${period}`).catch(() => null),
        apiFetch<Row[]>(`/bi/exports?period=${period}`).catch(() => [] as Row[]),
      ]);
      setKpis(kpiData);
      setDashboard(dash);
      setReconcile(rec);
      setExports(exp ?? []);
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
            <Button variant="outline" loading={busy} onClick={() => void load()}>
              Refresh
            </Button>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}

      <Stack gap={16}>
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
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Exports</h2>
          <DataTable rows={exports} empty="No exports." />
        </ContentPanel>
      </Stack>
    </div>
  );
}
