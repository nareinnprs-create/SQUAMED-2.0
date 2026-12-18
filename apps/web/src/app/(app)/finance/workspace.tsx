'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, ContentPanel, Input, PageHeader, Select, Stack, StatusIndicator,
  t,
} from '@squamed/ui';
import { useOptionalAuth } from '@squamed/auth';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { DataTable } from '@/components/data-table';
import { formatInr, localDate, localMonth } from '@/lib/format-inr';

type Row = Record<string, unknown>;

interface JournalLineForm {
  accountCode: string;
  debitInr: string;
  creditInr: string;
  costCentre: string;
  description: string;
}

function asRows(value: unknown): Row[] {
  return Array.isArray(value) ? (value as Row[]) : [];
}

function downloadFile(name: string, content: string, type: string) {
  if (typeof URL === 'undefined' || typeof URL.createObjectURL !== 'function') return;
  const blob = new Blob([content], { type });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = name;
  anchor.click();
  URL.revokeObjectURL(url);
}

const emptyJournalLine = (): JournalLineForm => ({
  accountCode: '',
  debitInr: '',
  creditInr: '',
  costCentre: '',
  description: '',
});

export function FinanceWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const auth = useOptionalAuth();
  const permissions = auth?.user?.permissions ?? [];
  const canReadConsolidation = permissions.length === 0 || permissions.includes('finance:read:consolidation');
  const [period, setPeriod] = useState(() => localMonth());
  const [trialBalance, setTrialBalance] = useState<Row[] | Row | null>(null);
  const [pnl, setPnl] = useState<Row[] | Row | null>(null);
  const [balanceSheet, setBalanceSheet] = useState<Row[] | Row | null>(null);
  const [arAging, setArAging] = useState<Row[] | Row | null>(null);
  const [apInvoices, setApInvoices] = useState<Row[]>([]);
  const [closes, setCloses] = useState<Row[]>([]);
  const [gst, setGst] = useState<Row[]>([]);
  const [gstSummary, setGstSummary] = useState<Row | null>(null);
  const [journals, setJournals] = useState<Row[]>([]);
  const [accounts, setAccounts] = useState<Row[]>([]);
  const [costCentres, setCostCentres] = useState<Row[]>([]);
  const [fxRates, setFxRates] = useState<Row[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [apForm, setApForm] = useState({
    vendorName: '',
    number: '',
    invoiceDate: localDate(new Date()),
    dueDate: '',
    amountInr: '',
    costCentre: '',
    vendorGstin: '',
    taxableValueInr: '',
    taxInr: '',
  });
  const [apPay, setApPay] = useState({
    apInvoiceId: '',
    amountInr: '',
    paidOn: localDate(new Date()),
    method: 'bank',
  });

  const [journalForm, setJournalForm] = useState({
    entryDate: localDate(new Date()),
    description: '',
    lines: [emptyJournalLine(), emptyJournalLine()],
  });

  const [fxForm, setFxForm] = useState({
    baseCurrency: 'USD',
    quoteCurrency: 'INR',
    rate: '',
    asOf: localDate(new Date()),
    source: 'manual',
  });
  const [revalAsOf, setRevalAsOf] = useState(localDate(new Date()));
  const [revalResult, setRevalResult] = useState<Row | null>(null);

  const load = useCallback(async () => {
    try {
      const [tb, p, bs, ar, ap, closeList, gstList, journalList, accountList, centreList, rates] = await Promise.all([
        apiFetch<Row[] | Row>(`/finance/reports/trial-balance?period=${period}`).catch(() => null),
        apiFetch<Row[] | Row>(`/finance/reports/pnl?period=${period}`).catch(() => null),
        apiFetch<Row[] | Row>(`/finance/reports/balance-sheet?period=${period}`).catch(() => null),
        apiFetch<Row[] | Row>('/finance/reports/ar-aging').catch(() => null),
        apiFetch<Row[]>('/finance/ap/invoices').catch(() => [] as Row[]),
        apiFetch<Row[]>('/finance/closes').catch(() => [] as Row[]),
        apiFetch<Row[]>('/finance/gst').catch(() => [] as Row[]),
        apiFetch<Row[]>(`/finance/journals?period=${encodeURIComponent(period)}`).catch(() => [] as Row[]),
        apiFetch<Row[]>('/finance/accounts').catch(() => [] as Row[]),
        apiFetch<Row[]>('/finance/cost-centres').catch(() => [] as Row[]),
        canReadConsolidation ? apiFetch<Row[]>('/finance/fx-rates').catch(() => [] as Row[]) : Promise.resolve([] as Row[]),
      ]);
      setTrialBalance(tb);
      setPnl(p);
      setBalanceSheet(bs);
      setArAging(ar);
      setApInvoices(asRows(ap));
      setCloses(asRows(closeList));
      setGst(asRows(gstList));
      setJournals(asRows(journalList));
      setAccounts(asRows(accountList));
      setCostCentres(asRows(centreList));
      setFxRates(asRows(rates));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load finance');
    }
  }, [apiFetch, period, canReadConsolidation]);

  useEffect(() => {
    void load();
  }, [load]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['billing', 'insurance', 'admission'], load);

  async function run(path: string, body: unknown, done: string, method = 'POST') {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<Row>(path, { method, body: JSON.stringify(body) });
      setNotice(done);
      return result;
    } catch (e) {
      setError(e instanceof Error ? e.message : done);
      return null;
    } finally {
      setBusy(false);
    }
  }

  async function closePeriod() {
    const result = await run(`/finance/close/${period}`, {}, `Period ${period} closed`);
    if (result) await load();
  }

  async function seedAccounts() {
    const result = await run('/finance/accounts/seed', {}, 'Chart of accounts seeded');
    if (result) await load();
  }

  async function createApInvoice() {
    const result = await run(
      '/finance/ap/invoices',
      {
        vendorName: apForm.vendorName.trim(),
        number: apForm.number.trim(),
        invoiceDate: apForm.invoiceDate,
        dueDate: apForm.dueDate || undefined,
        amountInr: Number(apForm.amountInr),
        costCentre: apForm.costCentre.trim() || undefined,
        vendorGstin: apForm.vendorGstin.trim() || undefined,
        taxableValueInr: apForm.taxableValueInr.trim() ? Number(apForm.taxableValueInr) : undefined,
        taxInr: apForm.taxInr.trim() ? Number(apForm.taxInr) : undefined,
      },
      'AP invoice recorded',
    );
    if (result) {
      setApForm({
        vendorName: '',
        number: '',
        invoiceDate: localDate(new Date()),
        dueDate: '',
        amountInr: '',
        costCentre: '',
        vendorGstin: '',
        taxableValueInr: '',
        taxInr: '',
      });
      await load();
    }
  }

  async function payApInvoice() {
    if (!apPay.apInvoiceId) return;
    const result = await run(
      `/finance/ap/invoices/${encodeURIComponent(apPay.apInvoiceId)}/pay`,
      { amountInr: Number(apPay.amountInr), paidOn: apPay.paidOn, method: apPay.method },
      'AP payment recorded',
    );
    if (result) {
      setApPay({ ...apPay, apInvoiceId: '', amountInr: '' });
      await load();
    }
  }

  async function postJournal() {
    const lines = journalForm.lines
      .filter((line) => line.accountCode && (Number(line.debitInr) > 0 || Number(line.creditInr) > 0))
      .map((line) => ({
        accountCode: line.accountCode,
        debitInr: Number(line.debitInr || 0),
        creditInr: Number(line.creditInr || 0),
        costCentre: line.costCentre || undefined,
        description: line.description || undefined,
      }));
    const result = await run(
      '/finance/journals',
      { entryDate: journalForm.entryDate, description: journalForm.description.trim(), lines },
      'Journal posted',
    );
    if (result) {
      setJournalForm({ entryDate: localDate(new Date()), description: '', lines: [emptyJournalLine(), emptyJournalLine()] });
      await load();
    }
  }

  async function generateGst() {
    const result = await run(`/finance/gst/${encodeURIComponent(period)}/generate`, {}, `GST return generated for ${period}`);
    if (result) {
      await load();
      await loadGstSummary();
    }
  }

  async function fileGst() {
    const result = await run(`/finance/gst/${encodeURIComponent(period)}/file`, {}, `GST return filed for ${period}`);
    if (result) await load();
  }

  async function loadGstSummary() {
    setBusy(true);
    setError(null);
    try {
      const summary = await apiFetch<Row>(`/finance/gst/${encodeURIComponent(period)}/summary`);
      setGstSummary(summary);
    } catch (e) {
      setGstSummary(null);
      setError(e instanceof Error ? e.message : 'Failed to load GST summary');
    } finally {
      setBusy(false);
    }
  }

  async function exportGst(format: 'json' | 'csv') {
    setBusy(true);
    setError(null);
    try {
      const data = await apiFetch<Row>(`/finance/gst/${encodeURIComponent(period)}/export`);
      setGstSummary(data);
      if (format === 'json') {
        downloadFile(`gst-${period}.json`, JSON.stringify(data, null, 2), 'application/json');
      } else {
        const outward = asRows(data.outward);
        const inward = asRows(data.inward);
        const csv = [
          'section,key1,key2,taxable,tax',
          ...outward.map(
            (r) => `outward,${String(r.hsnCode ?? '')},${String(r.taxCategory ?? '')},${String(r.taxableValue ?? 0)},${String(r.tax ?? 0)}`,
          ),
          ...inward.map(
            (r) => `inward,${String(r.vendorGstin ?? '')},${String(r.vendorName ?? '')},${String(r.taxableValue ?? 0)},${String(r.tax ?? 0)}`,
          ),
        ].join('\n');
        downloadFile(`gst-${period}.csv`, csv, 'text/csv');
      }
      setNotice(`GST export ready (${format.toUpperCase()})`);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to export GST');
    } finally {
      setBusy(false);
    }
  }

  async function setFxRate() {
    const result = await run(
      '/finance/fx-rates',
      {
        baseCurrency: fxForm.baseCurrency.trim().toUpperCase(),
        quoteCurrency: fxForm.quoteCurrency.trim().toUpperCase(),
        rate: Number(fxForm.rate),
        asOf: fxForm.asOf,
        source: fxForm.source.trim() || undefined,
      },
      'FX rate saved',
    );
    if (result) await load();
  }

  async function runRevaluation() {
    const result = await run('/finance/fx-revaluation', { asOf: revalAsOf }, `FX revaluation posted for ${revalAsOf}`);
    if (result) {
      setRevalResult(result);
      await load();
    }
  }

  const journalDebit = journalForm.lines.reduce((sum, line) => sum + (Number(line.debitInr) || 0), 0);
  const journalCredit = journalForm.lines.reduce((sum, line) => sum + (Number(line.creditInr) || 0), 0);
  const openApInvoices = apInvoices.filter((row) => String(row.status ?? '') !== 'PAID');
  const journalRows = journals.map((entry) => ({
    entryNo: entry.entryNo,
    entryDate: entry.entryDate,
    sourceType: entry.sourceType,
    description: entry.description,
    currency: entry.currency,
    lines: Array.isArray(entry.lines)
      ? (entry.lines as Row[]).map((line) => `${String(line.accountCode)} ${line.debitInr && Number(line.debitInr) > 0 ? `Dr ${formatInr(Number(line.debitInr))}` : `Cr ${formatInr(Number(line.creditInr))}`}`).join('; ')
      : '',
  }));
  const gstOutward = gstSummary ? asRows(gstSummary.outward) : [];
  const gstInward = gstSummary ? asRows(gstSummary.inward) : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Finance')}
        description={t('Trial balance, P&L, balance sheet, AR aging, AP, journals, GST, FX and period close.')}
        actions={
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
            <div style={{ width: 140 }}>
              <Input label={t('Period')} value={period} onChange={(e) => setPeriod(e.target.value)} placeholder="2026-12" />
            </div>
            <Button variant="outline" onClick={() => void load()}>
              {t('Refresh')}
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
          <Can anyOf="finance:write:finance">
            <div style={{ marginTop: 12 }}>
              <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Record AP invoice</h3>
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ width: 200 }}>
                  <Input label={t('Vendor')} value={apForm.vendorName} onChange={(e) => setApForm({ ...apForm, vendorName: e.target.value })} />
                </div>
                <div style={{ width: 130 }}>
                  <Input label="Invoice number" value={apForm.number} onChange={(e) => setApForm({ ...apForm, number: e.target.value })} />
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Invoice date" type="date" value={apForm.invoiceDate} onChange={(e) => setApForm({ ...apForm, invoiceDate: e.target.value })} />
                </div>
                <div style={{ width: 150 }}>
                  <Input label={t('Due date')} type="date" value={apForm.dueDate} onChange={(e) => setApForm({ ...apForm, dueDate: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Input label="Amount (₹)" type="number" min={0} value={apForm.amountInr} onChange={(e) => setApForm({ ...apForm, amountInr: e.target.value })} />
                </div>
                <div style={{ width: 180 }}>
                  <Select label="Cost centre" value={apForm.costCentre} onChange={(e) => setApForm({ ...apForm, costCentre: e.target.value })}>
                    <option value="">{t('None')}</option>
                    {costCentres.map((c) => (
                      <option key={String(c.code)} value={String(c.code)}>
                        {String(c.code)} — {String(c.name)}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 160 }}>
                  <Input label="Vendor GSTIN" value={apForm.vendorGstin} onChange={(e) => setApForm({ ...apForm, vendorGstin: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Input label="Taxable (₹)" type="number" min={0} value={apForm.taxableValueInr} onChange={(e) => setApForm({ ...apForm, taxableValueInr: e.target.value })} />
                </div>
                <div style={{ width: 130 }}>
                  <Input label="GST (₹)" type="number" min={0} value={apForm.taxInr} onChange={(e) => setApForm({ ...apForm, taxInr: e.target.value })} />
                </div>
                <Button
                  loading={busy}
                  disabled={!apForm.vendorName.trim() || !apForm.number.trim() || !(Number(apForm.amountInr) > 0)}
                  onClick={() => void createApInvoice()}
                >
                  Add AP invoice
                </Button>
              </Stack>
            </div>
            <div style={{ marginTop: 14 }}>
              <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>{t('Pay AP invoice')}</h3>
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ width: 300 }}>
                  <Select label="AP invoice" value={apPay.apInvoiceId} onChange={(e) => setApPay({ ...apPay, apInvoiceId: e.target.value })}>
                    <option value="">Select invoice</option>
                    {openApInvoices.map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {String(row.vendorName ?? '')} — {String(row.number ?? '')} ({String(row.status ?? '')})
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 140 }}>
                  <Input label="Pay amount (₹)" type="number" min={0} value={apPay.amountInr} onChange={(e) => setApPay({ ...apPay, amountInr: e.target.value })} />
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Paid on" type="date" value={apPay.paidOn} onChange={(e) => setApPay({ ...apPay, paidOn: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Select label={t('Method')} value={apPay.method} onChange={(e) => setApPay({ ...apPay, method: e.target.value })}>
                    {['bank', 'cash', 'cheque', 'dd', 'upi', 'transfer', 'credit'].map((method) => (
                      <option key={method} value={method}>
                        {method.toUpperCase()}
                      </option>
                    ))}
                  </Select>
                </div>
                <Button
                  variant="outline"
                  loading={busy}
                  disabled={!apPay.apInvoiceId || !(Number(apPay.amountInr) > 0)}
                  onClick={() => void payApInvoice()}
                >
                  {t('Pay AP invoice')}
                </Button>
              </Stack>
            </div>
          </Can>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Journals</h2>
          <DataTable rows={journalRows} empty="No journal entries for this period." />
          <Can anyOf="finance:write:finance">
            <div style={{ marginTop: 12 }}>
              <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Post manual journal / adjustment</h3>
              {accounts.length === 0 ? (
                <div style={{ marginBottom: 8 }}>
                  <Button variant="outline" loading={busy} onClick={() => void seedAccounts()}>
                    Seed chart of accounts
                  </Button>
                </div>
              ) : null}
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ width: 150 }}>
                  <Input label="Entry date" type="date" value={journalForm.entryDate} onChange={(e) => setJournalForm({ ...journalForm, entryDate: e.target.value })} />
                </div>
                <div style={{ flex: 1, minWidth: 240 }}>
                  <Input label={t('Description')} value={journalForm.description} onChange={(e) => setJournalForm({ ...journalForm, description: e.target.value })} />
                </div>
              </Stack>
              <Stack gap={8} style={{ marginTop: 10 }}>
                {journalForm.lines.map((line, index) => (
                  <Stack key={index} direction="row" gap={8} align="flex-end" wrap>
                    <div style={{ width: 220 }}>
                      <Select
                        label={`Account ${index + 1}`}
                        value={line.accountCode}
                        onChange={(e) => {
                          const lines = [...journalForm.lines];
                          lines[index] = { ...line, accountCode: e.target.value };
                          setJournalForm({ ...journalForm, lines });
                        }}
                      >
                        <option value="">Select account</option>
                        {accounts.map((a) => (
                          <option key={String(a.code)} value={String(a.code)}>
                            {String(a.code)} — {String(a.name)}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div style={{ width: 130 }}>
                      <Input
                        label={`Line ${index + 1} debit (₹)`}
                        type="number"
                        min={0}
                        value={line.debitInr}
                        onChange={(e) => {
                          const lines = [...journalForm.lines];
                          lines[index] = { ...line, debitInr: e.target.value };
                          setJournalForm({ ...journalForm, lines });
                        }}
                      />
                    </div>
                    <div style={{ width: 130 }}>
                      <Input
                        label={`Line ${index + 1} credit (₹)`}
                        type="number"
                        min={0}
                        value={line.creditInr}
                        onChange={(e) => {
                          const lines = [...journalForm.lines];
                          lines[index] = { ...line, creditInr: e.target.value };
                          setJournalForm({ ...journalForm, lines });
                        }}
                      />
                    </div>
                    <div style={{ width: 160 }}>
                      <Select
                        label={`Cost centre ${index + 1}`}
                        value={line.costCentre}
                        onChange={(e) => {
                          const lines = [...journalForm.lines];
                          lines[index] = { ...line, costCentre: e.target.value };
                          setJournalForm({ ...journalForm, lines });
                        }}
                      >
                        <option value="">{t('None')}</option>
                        {costCentres.map((c) => (
                          <option key={String(c.code)} value={String(c.code)}>
                            {String(c.code)}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div style={{ flex: 1, minWidth: 160 }}>
                      <Input
                        label={`Line note ${index + 1}`}
                        value={line.description}
                        onChange={(e) => {
                          const lines = [...journalForm.lines];
                          lines[index] = { ...line, description: e.target.value };
                          setJournalForm({ ...journalForm, lines });
                        }}
                      />
                    </div>
                    <Button
                      size="sm"
                      variant="outline"
                      disabled={journalForm.lines.length <= 2}
                      onClick={() => setJournalForm({ ...journalForm, lines: journalForm.lines.filter((_, i) => i !== index) })}
                    >
                      {t('Remove')}
                    </Button>
                  </Stack>
                ))}
              </Stack>
              <div style={{ marginTop: 10, display: 'flex', gap: 12, alignItems: 'center', flexWrap: 'wrap' }}>
                <Button variant="outline" size="sm" onClick={() => setJournalForm({ ...journalForm, lines: [...journalForm.lines, emptyJournalLine()] })}>
                  {t('Add line')}
                </Button>
                <span style={{ fontSize: 13 }}>
                  Debit {formatInr(journalDebit)} / Credit {formatInr(journalCredit)}
                </span>
                <Button
                  loading={busy}
                  disabled={
                    !journalForm.description.trim() ||
                    journalForm.lines.filter((l) => l.accountCode).length < 2 ||
                    Math.abs(journalDebit - journalCredit) > 0.001 ||
                    journalDebit <= 0
                  }
                  onClick={() => void postJournal()}
                >
                  Post journal
                </Button>
              </div>
            </div>
          </Can>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>GST returns</h2>
          <DataTable rows={gst} empty="No GST returns." />
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 12 }}>
            <Can anyOf="finance:write:finance">
              <Button variant="outline" loading={busy} onClick={() => void generateGst()}>
                Generate GST return
              </Button>
              <Button loading={busy} onClick={() => void fileGst()}>
                File GST return
              </Button>
            </Can>
            <Button variant="outline" loading={busy} onClick={() => void loadGstSummary()}>
              Load GST summary
            </Button>
            <Button variant="outline" loading={busy} onClick={() => void exportGst('json')}>
              Export JSON
            </Button>
            <Button variant="outline" loading={busy} onClick={() => void exportGst('csv')}>
              {t('Export CSV')}
            </Button>
          </Stack>
          {gstSummary ? (
            <div style={{ marginTop: 12 }}>
              <StatusIndicator tone="information" label={`GST ${period} ${String(gstSummary.gstin ?? '')}`} />
              <div style={{ marginTop: 8 }}>
                <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Outward summary</h3>
                <DataTable rows={gstOutward} empty="No outward tax lines." />
              </div>
              <div style={{ marginTop: 8 }}>
                <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Inward summary</h3>
                <DataTable rows={gstInward} empty="No inward GST invoices." />
              </div>
            </div>
          ) : null}
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>FX rates &amp; revaluation</h2>
          <DataTable rows={fxRates} empty="No FX rates recorded." />
          <Can anyOf="finance:manage:consolidation">
            <div style={{ marginTop: 12 }}>
              <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Set FX rate</h3>
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ width: 100 }}>
                  <Input label="Base" value={fxForm.baseCurrency} onChange={(e) => setFxForm({ ...fxForm, baseCurrency: e.target.value })} />
                </div>
                <div style={{ width: 100 }}>
                  <Input label="Quote" value={fxForm.quoteCurrency} onChange={(e) => setFxForm({ ...fxForm, quoteCurrency: e.target.value })} />
                </div>
                <div style={{ width: 130 }}>
                  <Input label={t('Rate')} type="number" value={fxForm.rate} onChange={(e) => setFxForm({ ...fxForm, rate: e.target.value })} />
                </div>
                <div style={{ width: 150 }}>
                  <Input label="As of" type="date" value={fxForm.asOf} onChange={(e) => setFxForm({ ...fxForm, asOf: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Input label={t('Source')} value={fxForm.source} onChange={(e) => setFxForm({ ...fxForm, source: e.target.value })} />
                </div>
                <Button
                  variant="outline"
                  loading={busy}
                  disabled={!fxForm.baseCurrency.trim() || !fxForm.quoteCurrency.trim() || !(Number(fxForm.rate) > 0)}
                  onClick={() => void setFxRate()}
                >
                  Save FX rate
                </Button>
              </Stack>
              <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 12 }}>
                <div style={{ width: 150 }}>
                  <Input label="Revaluation date" type="date" value={revalAsOf} onChange={(e) => setRevalAsOf(e.target.value)} />
                </div>
                <Button loading={busy} onClick={() => void runRevaluation()}>
                  Run FX revaluation
                </Button>
              </Stack>
              {revalResult ? (
                <div style={{ marginTop: 10 }}>
                  <StatusIndicator
                    tone="information"
                    label={`Revaluation net delta ${formatInr(String(revalResult.netDelta ?? 0))} (${String(revalResult.baseCurrency ?? '')})`}
                  />
                  <DataTable rows={asRows(revalResult.lines)} empty="No foreign-currency balances." />
                </div>
              ) : null}
            </div>
          </Can>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Period closes</h2>
          <DataTable rows={closes} empty="No closed periods." />
        </ContentPanel>
      </Stack>
    </div>
  );
}
