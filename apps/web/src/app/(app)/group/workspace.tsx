'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, ContentPanel, Input, PageHeader, Select, Stack, StatusIndicator } from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { DataTable } from '@/components/data-table';

type Row = Record<string, unknown>;

// Local calendar date: toISOString() is UTC and slips a day for IST evenings/mornings.
function localDate(date: Date): string {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
}

export function GroupWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [groups, setGroups] = useState<Row[]>([]);
  const [groupId, setGroupId] = useState('');
  const [from, setFrom] = useState(() => {
    const now = new Date();
    return localDate(new Date(now.getFullYear(), now.getMonth(), 1));
  });
  const [to, setTo] = useState(() => localDate(new Date()));
  const [consolidation, setConsolidation] = useState<Row | null>(null);
  const [hospitals, setHospitals] = useState<Row[]>([]);
  const [intercompany, setIntercompany] = useState<Row[]>([]);
  const [referrals, setReferrals] = useState<Row[]>([]);
  const [directory, setDirectory] = useState<Row[]>([]);
  const [intelligence, setIntelligence] = useState<Row | null>(null);
  const [benchmarks, setBenchmarks] = useState<Row | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const loadGroups = useCallback(async () => {
    try {
      const list = (await apiFetch<Row[]>('/group/groups')) ?? [];
      setGroups(list);
      if (!groupId && list.length > 0) setGroupId(String(list[0].id ?? ''));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load groups');
    }
  }, [apiFetch, groupId]);

  useEffect(() => {
    void loadGroups();
  }, [loadGroups]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['billing', 'admission', 'patient'], loadGroups);

  const loadGroup = useCallback(async () => {
    if (!groupId) return;
    setBusy(true);
    try {
      const [cons, inter, refs, dir, intel, bench] = await Promise.all([
        apiFetch<Row>(`/group/${groupId}/consolidation?from=${from}&to=${to}&currency=INR`).catch(() => null),
        apiFetch<Row[]>(`/group/${groupId}/intercompany`).catch(() => [] as Row[]),
        apiFetch<Row[]>('/group/referrals').catch(() => [] as Row[]),
        apiFetch<Row[]>(`/group/groups/${groupId}/directory`).catch(() => [] as Row[]),
        apiFetch<Row>(`/group/groups/${groupId}/intelligence`).catch(() => null),
        apiFetch<Row>(`/group/groups/${groupId}/benchmarks?metric=OCCUPANCY`).catch(() => null),
      ]);
      setConsolidation(cons);
      setHospitals(Array.isArray(cons?.hospitals) ? (cons.hospitals as Row[]) : []);
      setIntercompany(inter ?? []);
      setReferrals(refs ?? []);
      setDirectory(dir ?? []);
      setIntelligence(intel);
      setBenchmarks(bench);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the group');
    } finally {
      setBusy(false);
    }
  }, [apiFetch, groupId, from, to]);

  useEffect(() => {
    void loadGroup();
  }, [loadGroup]);

  const money = (value: unknown) => (typeof value === 'number' ? `${value.toFixed(2)} ₹` : '—');

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title="Group"
        description="Hospitals, consolidation, intercompany and referrals."
        actions={
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
            <div style={{ width: 220 }}>
              <Select label="Group" value={groupId} onChange={(e) => setGroupId(e.target.value)}>
                {groups.map((group) => (
                  <option key={String(group.id)} value={String(group.id)}>
                    {String(group.name ?? group.code ?? group.id)}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 150 }}>
              <Input label="From" type="date" value={from} onChange={(e) => setFrom(e.target.value)} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="To" type="date" value={to} onChange={(e) => setTo(e.target.value)} />
            </div>
            <Button variant="outline" loading={busy} onClick={() => void loadGroup()}>
              Refresh
            </Button>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}

      <Stack gap={16}>
        {/* H4.1 / H4.2: what the group knows about capacity, and where a patient should go next. */}
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Capacity &amp; transfer</h2>
          <DataTable
            rows={Array.isArray(intelligence?.hospitals) ? (intelligence.hospitals as Row[]) : []}
            empty="No capacity data for this group."
          />
          <div style={{ marginTop: 12 }}>
            <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Benchmarks (opt-in, anonymised)</h3>
            <DataTable rows={Array.isArray(benchmarks?.rows) ? (benchmarks.rows as Row[]) : []} empty="No hospital has opted in yet." />
          </div>
        </ContentPanel>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
          {[
            ['Revenue', consolidation?.totalRevenue],
            ['Expenses', consolidation?.totalExpenses],
            ['Net', consolidation?.totalNet],
            ['Intercompany eliminated', consolidation?.totalIntercompanyEliminated],
          ].map(([label, value]) => (
            <ContentPanel key={String(label)}>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{String(label)}</div>
              <div style={{ fontSize: 20 }}>{money(value)}</div>
            </ContentPanel>
          ))}
        </div>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Hospitals</h2>
          <DataTable rows={hospitals} empty="No hospitals in this consolidation." />
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Intercompany</h2>
          <DataTable rows={intercompany} empty="No intercompany transactions." />
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Referrals</h2>
          <DataTable rows={referrals} empty="No referrals." />
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Directory</h2>
          <DataTable rows={directory} empty="No directory entries." />
        </ContentPanel>
      </Stack>
    </div>
  );
}
