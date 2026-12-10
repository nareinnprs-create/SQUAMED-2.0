'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, ContentPanel, Input, PageHeader, Select, Stack, StatusIndicator } from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { DataTable } from '@/components/data-table';

type Row = Record<string, unknown>;

export function GroupWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [groups, setGroups] = useState<Row[]>([]);
  const [groupId, setGroupId] = useState('');
  const [from, setFrom] = useState(new Date(new Date().getFullYear(), new Date().getMonth(), 1).toISOString().slice(0, 10));
  const [to, setTo] = useState(new Date().toISOString().slice(0, 10));
  const [consolidation, setConsolidation] = useState<Row | null>(null);
  const [hospitals, setHospitals] = useState<Row[]>([]);
  const [intercompany, setIntercompany] = useState<Row[]>([]);
  const [referrals, setReferrals] = useState<Row[]>([]);
  const [directory, setDirectory] = useState<Row[]>([]);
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
      const [cons, inter, refs, dir] = await Promise.all([
        apiFetch<Row>(`/group/${groupId}/consolidation?from=${from}&to=${to}`).catch(() => null),
        apiFetch<Row[]>(`/group/${groupId}/intercompany`).catch(() => [] as Row[]),
        apiFetch<Row[]>('/group/referrals').catch(() => [] as Row[]),
        apiFetch<Row[]>(`/group/${groupId}/directory`).catch(() => [] as Row[]),
      ]);
      setConsolidation(cons);
      setHospitals(Array.isArray(cons?.hospitals) ? (cons.hospitals as Row[]) : []);
      setIntercompany(inter ?? []);
      setReferrals(refs ?? []);
      setDirectory(dir ?? []);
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
