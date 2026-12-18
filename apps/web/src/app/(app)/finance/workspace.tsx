'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, ContentPanel, Input, PageHeader, Stack, StatusIndicator } from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { DataTable } from '@/components/data-table';

type Row = Record<string, unknown>;

export function FinanceWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [period, setPeriod] = useState(() => {
    const now = new Date();
    return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
  });
  const [trialBalance, setTrialBalance] = useState<Row[] | Row | null>(null);
  const [pnl, setPnl] = useState<Row[] | Row | null>(null);
  const [balanceSheet, setBalanceSheet] = useState<Row[] | Row | null>(null);
  const [arAging, setArAging] = useState<Row[] | Row | null>(null);
  const [apInvoices, setApInvoices] = useState<Row[]>([]);
  const [closes, setCloses] = useState<Row[]>([]);
  const [gst, setGst] = useState<Row[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [tb, p, bs, ar, ap, closeList, gstList] = await Promise.all([
        apiFetch<Row[] | Row>(`/finance/reports/trial-balance?period=${period}`).catch(() => null),
        apiFetch<Row[] | Row>(`/finance/reports/pnl?period=${period}`).catch(() => null),
        apiFetch<Row[] | Row>(`/finance/reports/balance-sheet?period=${period}`).catch(() => null),
        apiFetch<Row[] | Row>('/finance/reports/ar-aging').catch(() => null),
        apiFetch<Row[]>('/finance/ap/invoices').catch(() => [] as Row[]),
        apiFetch<Row[]>('/finance/closes').catch(() => [] as Row[]),
        apiFetch<Row[]>('/finance/gst').catch(() => [] as Row[]),
      ]);
      setTrialBalance(tb);
      setPnl(p);
      setBalanceSheet(bs);
      setArAging(ar);
      setApInvoices(ap ?? []);
      setCloses(closeList ?? []);
      setGst(gstList ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load finance');
    }
  }, [apiFetch, period]);

  useEffect(() => {
    void load();
  }, [load]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['billing', 'insurance', 'admission'], load);

  async function closePeriod() {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`/finance/close/${period}`, { method: 'POST', body: '{}' });
      setNotice(`Period ${period} closed`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to close the period');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title="Finance"
        description="Trial balance, P&L, balance sheet, AR aging, AP, GST and period close."
        actions={
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
            <div style={{ width: 140 }}>
              <Input label="Period" value={period} onChange={(e) => setPeriod(e.target.value)} placeholder="2026-12" />
            </div>
            <Button variant="outline" onClick={() => void load()}>
              Refresh
            </Button>
            <Can anyOf="finance:close:finance">
              <Button loading={busy} onClick={() => void closePeriod()}>
                Close period
              </Button>
            </Can>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(380px, 1fr))', gap: 16 }}>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Trial balance</h2>
            <DataTable rows={trialBalance} empty="No ledger entries for this period." />
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Profit &amp; loss</h2>
            <DataTable rows={pnl} empty="No P&L for this period." />
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Balance sheet</h2>
            <DataTable rows={balanceSheet} empty="No balance sheet for this period." />
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>AR aging</h2>
            <DataTable rows={arAging} empty="No receivables." />
          </ContentPanel>
        </div>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>AP invoices</h2>
          <DataTable rows={apInvoices} empty="No payables." />
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>GST returns</h2>
          <DataTable rows={gst} empty="No GST returns." />
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Period closes</h2>
          <DataTable rows={closes} empty="No closed periods." />
        </ContentPanel>
      </Stack>
    </div>
  );
}
