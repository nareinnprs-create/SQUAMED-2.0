'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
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
import { useOptionalAuth } from '@squamed/auth';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { DataTable } from '@/components/data-table';
import { PageSkeleton } from '@/components/ux/page-skeleton';
import { formatInr, localDate, localMonth } from '@/lib/format-inr';
import { statusLabel } from '@/lib/labels';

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

function tracked<T>(failures: string[], promise: Promise<T>, fallback: T): Promise<T> {
  return promise.catch((e) => {
    failures.push(e instanceof Error ? e.message : 'Request failed');
    return fallback;
  });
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
  const [loading, setLoading] = useState(true);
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

  // M19/H4: accounting exports, TDS, e-way bills, bank reconciliation, compliance summary.
  const [accountingExports, setAccountingExports] = useState<Row[]>([]);
  const [exportForm, setExportForm] = useState({ provider: 'TALLY', period: localMonth(), format: 'JSON' });
  const [exportDetail, setExportDetail] = useState<Row | null>(null);
  const [tdsRecords, setTdsRecords] = useState<Row[]>([]);
  const [tdsForm, setTdsForm] = useState({
    section: '194J',
    deducteeName: '',
    deducteePan: '',
    deducteeType: 'VENDOR',
    grossAmountInr: '',
    ratePct: '10',
    period: localMonth(),
    notes: '',
  });
  const [tdsDepositForm, setTdsDepositForm] = useState({ id: '', challanNo: '', depositedOn: localDate(new Date()) });
  const [ewayBills, setEwayBills] = useState<Row[]>([]);
  const [ewayForm, setEwayForm] = useState({ invoiceId: '', vehicleNo: '', transporterName: '', distanceKm: '100' });
  const [financeInvoices, setFinanceInvoices] = useState<Row[]>([]);
  const [bankAccounts, setBankAccounts] = useState<Row[]>([]);
  const [bankForm, setBankForm] = useState({ code: '', name: '', openingBalance: '0' });
  const [statementForm, setStatementForm] = useState({
    bankAccountId: '',
    statementDate: localDate(new Date()),
    amountInr: '',
    reference: '',
  });
  const [statementLines, setStatementLines] = useState<Row[]>([]);
  const [matchForm, setMatchForm] = useState({ lineId: '', entryId: '' });
  const [bankSummary, setBankSummary] = useState<Row | null>(null);
  const [complianceSummary, setComplianceSummary] = useState<Row | null>(null);

  // Audit depth: Indian FY, cost-centre/payer margin, budgets/assets, adapters, portal hooks.
  const [fy, setFy] = useState(() => {
    const month = Number(localMonth().slice(5, 7));
    const year = Number(localMonth().slice(0, 4));
    const startYear = month >= 4 ? year : year - 1;
    return `${startYear}-${String((startYear + 1) % 100).padStart(2, '0')}`;
  });
  const [fyReport, setFyReport] = useState<Row | null>(null);
  const [costCentrePnl, setCostCentrePnl] = useState<Row | null>(null);
  const [payerMargin, setPayerMargin] = useState<Row | null>(null);
  const [budgets, setBudgets] = useState<Row[]>([]);
  const [budgetForm, setBudgetForm] = useState({ accountCode: '', period: localMonth(), amountInr: '', costCentre: '' });
  const [assets, setAssets] = useState<Row[]>([]);
  const [assetForm, setAssetForm] = useState({
    code: '',
    name: '',
    category: 'equipment',
    costInr: '',
    usefulLifeMonths: '60',
    acquiredOn: localDate(new Date()),
    costCentre: '',
  });
  const [assetDisposeForm, setAssetDisposeForm] = useState({ assetId: '', disposalDate: localDate(new Date()), proceedsInr: '0', note: '' });
  const [adapters, setAdapters] = useState<Row[]>([]);
  const [adapterForm, setAdapterForm] = useState({
    provider: 'TALLY',
    mode: 'SANDBOX',
    endpointUrl: '',
    clientId: '',
    companyCode: '',
    enabled: true,
    notes: '',
  });
  const [portalStatus, setPortalStatus] = useState<Row | null>(null);
  const [statutorySubmissions, setStatutorySubmissions] = useState<Row[]>([]);
  const [statutoryResult, setStatutoryResult] = useState<Row | null>(null);
  const [irpInvoiceId, setIrpInvoiceId] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    const failures: string[] = [];
    try {
      const [
        tb,
        p,
        bs,
        ar,
        ap,
        closeList,
        gstList,
        journalList,
        accountList,
        centreList,
        rates,
        exportList,
        tdsList,
        ewayList,
        bankAccountList,
        statementLineList,
        bankSummaryRow,
        complianceRow,
        invoiceList,
      ] = await Promise.all([
        tracked(failures, apiFetch<Row[] | Row>(`/finance/reports/trial-balance?period=${period}`), null),
        tracked(failures, apiFetch<Row[] | Row>(`/finance/reports/pnl?period=${period}`), null),
        tracked(failures, apiFetch<Row[] | Row>(`/finance/reports/balance-sheet?period=${period}`), null),
        tracked(failures, apiFetch<Row[] | Row>('/finance/reports/ar-aging'), null),
        tracked(failures, apiFetch<Row[]>('/finance/ap/invoices'), [] as Row[]),
        tracked(failures, apiFetch<Row[]>('/finance/closes'), [] as Row[]),
        tracked(failures, apiFetch<Row[]>('/finance/gst'), [] as Row[]),
        tracked(failures, apiFetch<Row[]>(`/finance/journals?period=${encodeURIComponent(period)}`), [] as Row[]),
        tracked(failures, apiFetch<Row[]>('/finance/accounts'), [] as Row[]),
        tracked(failures, apiFetch<Row[]>('/finance/cost-centres'), [] as Row[]),
        canReadConsolidation ? tracked(failures, apiFetch<Row[]>('/finance/fx-rates'), [] as Row[]) : Promise.resolve([] as Row[]),
        tracked(failures, apiFetch<Row[]>('/finance/integrations/exports'), [] as Row[]),
        tracked(failures, apiFetch<Row[]>('/finance/tds'), [] as Row[]),
        tracked(failures, apiFetch<Row[]>('/billing/eway-bills'), [] as Row[]),
        tracked(failures, apiFetch<Row[]>('/finance/bank/accounts'), [] as Row[]),
        tracked(failures, apiFetch<Row[]>('/finance/bank/statement-lines'), [] as Row[]),
        tracked(failures, apiFetch<Row>('/finance/bank/reconciliation'), null),
        tracked(failures, apiFetch<Row>(`/finance/compliance/summary?period=${encodeURIComponent(period)}`), null),
        tracked(failures, apiFetch<Row[]>('/billing/invoices'), [] as Row[]),
      ]);
      const [budgetList, assetList, adapterList, portalRow, submissionList, centrePnlRow, payerMarginRow] = await Promise.all([
        tracked(failures, apiFetch<Row[]>(`/finance/budgets?period=${encodeURIComponent(period)}`), [] as Row[]),
        tracked(failures, apiFetch<Row[]>('/finance/assets'), [] as Row[]),
        tracked(failures, apiFetch<Row[]>('/finance/integrations/adapters'), [] as Row[]),
        tracked(failures, apiFetch<Row>('/finance/compliance/portal-status'), null),
        tracked(failures, apiFetch<Row[]>('/finance/compliance/submissions'), [] as Row[]),
        tracked(failures, apiFetch<Row>(`/finance/reports/cost-centre-pnl?period=${encodeURIComponent(period)}`), null),
        tracked(failures, apiFetch<Row>(`/finance/reports/payer-margin?period=${encodeURIComponent(period)}`), null),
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
      setAccountingExports(asRows(exportList));
      setTdsRecords(asRows(tdsList));
      setEwayBills(asRows(ewayList));
      setBankAccounts(asRows(bankAccountList));
      setStatementLines(asRows(statementLineList));
      setBankSummary(bankSummaryRow && typeof bankSummaryRow === 'object' ? (bankSummaryRow as Row) : null);
      setComplianceSummary(complianceRow && typeof complianceRow === 'object' ? (complianceRow as Row) : null);
      setFinanceInvoices(asRows(invoiceList));
      setBudgets(asRows(budgetList));
      setAssets(asRows(assetList));
      setAdapters(asRows(adapterList));
      setPortalStatus(portalRow && typeof portalRow === 'object' && Object.keys(portalRow as Row).length > 0 ? (portalRow as Row) : null);
      setStatutorySubmissions(asRows(submissionList));
      setCostCentrePnl(centrePnlRow && typeof centrePnlRow === 'object' && Object.keys(centrePnlRow as Row).length > 0 ? (centrePnlRow as Row) : null);
      setPayerMargin(payerMarginRow && typeof payerMarginRow === 'object' && Object.keys(payerMarginRow as Row).length > 0 ? (payerMarginRow as Row) : null);
      setError(failures[0] ?? null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load finance');
    } finally {
      setLoading(false);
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

  async function generateAccountingExport() {
    const result = await run(
      '/finance/integrations/exports',
      { provider: exportForm.provider, period: exportForm.period.trim(), format: exportForm.format },
      `Accounting export generated (${exportForm.provider})`,
    );
    if (result) {
      setExportDetail(result);
      await load();
    }
  }

  async function markExportExported(id: string) {
    const result = await run(`/finance/integrations/exports/${encodeURIComponent(id)}/mark-exported`, {}, 'Export marked as exported');
    if (result) await load();
  }

  async function createTdsRecord() {
    const result = await run(
      '/finance/tds',
      {
        section: tdsForm.section.trim(),
        deducteeName: tdsForm.deducteeName.trim(),
        deducteePan: tdsForm.deducteePan.trim() || undefined,
        deducteeType: tdsForm.deducteeType,
        grossAmountInr: Number(tdsForm.grossAmountInr),
        ratePct: Number(tdsForm.ratePct || 0),
        period: tdsForm.period.trim(),
        notes: tdsForm.notes.trim() || undefined,
      },
      'TDS record created',
    );
    if (result) {
      setTdsForm({ ...tdsForm, deducteeName: '', deducteePan: '', grossAmountInr: '', notes: '' });
      await load();
    }
  }

  async function depositTds() {
    if (!tdsDepositForm.id) return;
    const result = await run(
      `/finance/tds/${encodeURIComponent(tdsDepositForm.id)}/deposit`,
      { challanNo: tdsDepositForm.challanNo.trim(), depositedOn: tdsDepositForm.depositedOn || undefined },
      'TDS deposit recorded',
    );
    if (result) {
      setTdsDepositForm({ ...tdsDepositForm, id: '', challanNo: '' });
      await load();
    }
  }

  async function createEwayBill() {
    const result = await run(
      '/billing/eway-bills',
      {
        invoiceId: ewayForm.invoiceId,
        vehicleNo: ewayForm.vehicleNo.trim(),
        transporterName: ewayForm.transporterName.trim() || undefined,
        distanceKm: ewayForm.distanceKm.trim() ? Number(ewayForm.distanceKm) : undefined,
      },
      'E-way bill generated',
    );
    if (result) {
      setEwayForm({ ...ewayForm, vehicleNo: '', transporterName: '' });
      await load();
    }
  }

  async function createBankAccount() {
    const result = await run(
      '/finance/bank/accounts',
      { code: bankForm.code.trim(), name: bankForm.name.trim(), openingBalance: Number(bankForm.openingBalance || 0) },
      'Bank account created',
    );
    if (result) {
      setBankForm({ code: '', name: '', openingBalance: '0' });
      await load();
    }
  }

  async function importStatementLine() {
    if (!statementForm.bankAccountId) return;
    const result = await run(
      `/finance/bank/accounts/${encodeURIComponent(statementForm.bankAccountId)}/statement-lines`,
      {
        statementDate: statementForm.statementDate,
        amountInr: Number(statementForm.amountInr),
        reference: statementForm.reference.trim() || undefined,
      },
      'Statement line imported',
    );
    if (result) {
      setStatementForm({ ...statementForm, amountInr: '', reference: '' });
      await load();
    }
  }

  async function autoMatchBank() {
    const result = await run('/finance/bank/auto-match', {}, 'Bank auto-match complete');
    if (result) await load();
  }

  async function matchStatementLine() {
    if (!matchForm.lineId || !matchForm.entryId.trim()) return;
    const result = await run(
      `/finance/bank/statement-lines/${encodeURIComponent(matchForm.lineId)}/match`,
      { entryId: matchForm.entryId.trim() },
      'Statement line matched',
    );
    if (result) {
      setMatchForm({ lineId: '', entryId: '' });
      await load();
    }
  }

  async function unmatchStatementLine(id: string) {
    const result = await run(`/finance/bank/statement-lines/${encodeURIComponent(id)}/unmatch`, {}, 'Statement line unmatched');
    if (result) await load();
  }

  async function loadFiscalYear() {
    setBusy(true);
    setError(null);
    try {
      const report = await apiFetch<Row>(`/finance/reports/fiscal-year?fy=${encodeURIComponent(fy.trim())}`);
      setFyReport(report);
    } catch (e) {
      setFyReport(null);
      setError(e instanceof Error ? e.message : 'Failed to load fiscal year report');
    } finally {
      setBusy(false);
    }
  }

  async function saveBudget() {
    const result = await run(
      '/finance/budgets',
      {
        accountCode: budgetForm.accountCode,
        period: budgetForm.period.trim(),
        amountInr: Number(budgetForm.amountInr),
        costCentre: budgetForm.costCentre,
      },
      'Budget saved',
    );
    if (result) {
      setBudgetForm({ ...budgetForm, amountInr: '' });
      await load();
    }
  }

  async function createAsset() {
    const result = await run(
      '/finance/assets',
      {
        code: assetForm.code.trim(),
        name: assetForm.name.trim(),
        category: assetForm.category.trim() || 'equipment',
        costInr: Number(assetForm.costInr),
        usefulLifeMonths: Number(assetForm.usefulLifeMonths),
        acquiredOn: assetForm.acquiredOn,
        costCentre: assetForm.costCentre || undefined,
      },
      'Fixed asset added',
    );
    if (result) {
      setAssetForm({ ...assetForm, code: '', name: '', costInr: '' });
      await load();
    }
  }

  async function runAssetDepreciation() {
    const result = await run(`/finance/depreciation/${encodeURIComponent(period)}`, {}, `Depreciation posted for ${period}`);
    if (result) await load();
  }

  async function disposeAsset() {
    if (!assetDisposeForm.assetId) return;
    const result = await run(
      `/finance/assets/${encodeURIComponent(assetDisposeForm.assetId)}/dispose`,
      {
        disposalDate: assetDisposeForm.disposalDate,
        proceedsInr: Number(assetDisposeForm.proceedsInr || 0),
        note: assetDisposeForm.note.trim() || undefined,
      },
      'Asset disposed',
    );
    if (result) {
      setAssetDisposeForm({ ...assetDisposeForm, assetId: '', proceedsInr: '0', note: '' });
      await load();
    }
  }

  async function saveAdapter() {
    const result = await run(
      '/finance/integrations/adapters',
      {
        provider: adapterForm.provider,
        mode: adapterForm.mode,
        endpointUrl: adapterForm.endpointUrl.trim() || undefined,
        clientId: adapterForm.clientId.trim() || undefined,
        companyCode: adapterForm.companyCode.trim() || undefined,
        enabled: adapterForm.enabled,
        notes: adapterForm.notes.trim() || undefined,
      },
      'Accounting adapter saved',
    );
    if (result) await load();
  }

  async function pushAccountingExport(id: string, mode?: string) {
    const result = await run(
      `/finance/integrations/exports/${encodeURIComponent(id)}/push`,
      mode ? { mode } : {},
      `Accounting export pushed (${mode ?? 'adapter default'})`,
    );
    if (result) {
      setExportDetail(result as Row);
      await load();
    }
  }

  async function submitStatutory(type: string, referenceId?: string, periodValue?: string) {
    const result = await run(
      '/finance/compliance/submissions',
      {
        submissionType: type,
        referenceType: type === 'IRP' ? 'INVOICE' : type === 'EWAY' ? 'EWAY_BILL' : `${type}_RETURN`,
        referenceId: referenceId || undefined,
        period: periodValue || undefined,
      },
      `${type} portal submission recorded`,
    );
    if (result) {
      setStatutoryResult(result as Row);
      await load();
    }
  }

  async function submitGstPortal() {
    const result = await run(`/finance/gst/${encodeURIComponent(period)}/submit-portal`, {}, `GST portal submission for ${period}`);
    if (result) {
      setStatutoryResult(result as Row);
      await load();
    }
  }

  async function submitTdsPortal() {
    const result = await run(`/finance/tds/${encodeURIComponent(period)}/submit-portal`, {}, `TDS portal submission for ${period}`);
    if (result) {
      setStatutoryResult(result as Row);
      await load();
    }
  }

  async function submitEwayPortal(id: string) {
    const result = await run(`/billing/eway-bills/${encodeURIComponent(id)}/submit-portal`, {}, 'E-way portal submission recorded');
    if (result) {
      setStatutoryResult(result as Row);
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

  if (loading && !trialBalance && apInvoices.length === 0 && accounts.length === 0) {
    return (
      <div style={{ padding: 24 }}>
        <PageSkeleton />
      </div>
    );
  }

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
            <div style={{ width: 130 }}>
              <Input label="Financial year" value={fy} onChange={(e) => setFy(e.target.value)} placeholder="2026-27" />
            </div>
            <Button variant="outline" loading={busy} onClick={() => void loadFiscalYear()}>
              Load FY report
            </Button>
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

      {error ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <StatusIndicator tone="critical" label={error} />
          <Button size="sm" variant="outline" onClick={() => void load()}>
            {t('Retry')}
          </Button>
        </div>
      ) : null}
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

        {fyReport ? (
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Indian financial year (Apr–Mar) report {String(fyReport.fy ?? '')}</h2>
            <Stack gap={8}>
              <StatusIndicator
                tone="information"
                label={`${String(fyReport.startDate ?? '')} to ${String(fyReport.endDate ?? '')}: revenue ${formatInr(Number(fyReport.revenueInr ?? 0))}, expense ${formatInr(Number(fyReport.expenseInr ?? 0))}, net ${formatInr(Number(fyReport.netInr ?? 0))}`}
              />
              <DataTable rows={asRows(fyReport.monthly)} empty="No monthly FY figures." />
            </Stack>
          </ContentPanel>
        ) : null}

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(380px, 1fr))', gap: 16 }}>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Cost-centre / department P&amp;L</h2>
            {costCentrePnl ? (
              <Stack gap={8}>
                <StatusIndicator
                  tone="information"
                  label={`${String(costCentrePnl.period ?? '')}: revenue ${formatInr(Number(costCentrePnl.totalRevenueInr ?? 0))}, expense ${formatInr(Number(costCentrePnl.totalExpenseInr ?? 0))}, net ${formatInr(Number(costCentrePnl.netInr ?? 0))}`}
                />
                <DataTable rows={asRows(costCentrePnl.rows)} empty="No cost-centre postings." />
              </Stack>
            ) : (
              <span style={{ fontSize: 13 }}>No cost-centre P&amp;L for this period.</span>
            )}
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Payer-wise margin</h2>
            {payerMargin ? (
              <Stack gap={8}>
                <StatusIndicator
                  tone="information"
                  label={`${String(payerMargin.period ?? '')}: revenue ${formatInr(Number(payerMargin.totalRevenueInr ?? 0))}, margin ${formatInr(Number(payerMargin.totalMarginInr ?? 0))} (${String(payerMargin.method ?? '')})`}
                />
                <DataTable rows={asRows(payerMargin.rows)} empty="No payer margin data." />
              </Stack>
            ) : (
              <span style={{ fontSize: 13 }}>No payer margin data for this period.</span>
            )}
          </ContentPanel>
        </div>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>AP invoices</h2>
          <DataTable
            rows={apInvoices.map((row) => ({ ...row, status: statusLabel(String(row.status ?? '')) }))}
            empty="No payables."
          />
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
                        {String(row.vendorName ?? '')} — {String(row.number ?? '')} ({statusLabel(String(row.status ?? ''))})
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
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Budgets &amp; fixed assets</h2>
          <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Budgets ({period})</h3>
          <DataTable rows={budgets} empty="No budgets for this period." />
          <Can anyOf={['finance:write:finance', 'finance:manage:reporting']}>
            <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 10 }}>
              <div style={{ width: 220 }}>
                <Select label="Budget account" value={budgetForm.accountCode} onChange={(e) => setBudgetForm({ ...budgetForm, accountCode: e.target.value })}>
                  <option value="">Select account</option>
                  {accounts.map((a) => (
                    <option key={String(a.code)} value={String(a.code)}>
                      {String(a.code)} — {String(a.name)}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 150 }}>
                <Input label="Budget period" value={budgetForm.period} placeholder="2026-12" onChange={(e) => setBudgetForm({ ...budgetForm, period: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Input label="Budget amount (₹)" type="number" min={0} value={budgetForm.amountInr} onChange={(e) => setBudgetForm({ ...budgetForm, amountInr: e.target.value })} />
              </div>
              <div style={{ width: 170 }}>
                <Select label="Budget cost centre" value={budgetForm.costCentre} onChange={(e) => setBudgetForm({ ...budgetForm, costCentre: e.target.value })}>
                  <option value="">All / none</option>
                  {costCentres.map((c) => (
                    <option key={String(c.code)} value={String(c.code)}>
                      {String(c.code)} — {String(c.name)}
                    </option>
                  ))}
                </Select>
              </div>
              <Button variant="outline" disabled={!budgetForm.accountCode || !(Number(budgetForm.amountInr) >= 0) || budgetForm.amountInr === ''} onClick={() => void saveBudget()}>
                Save budget
              </Button>
            </Stack>
          </Can>
          <div style={{ marginTop: 14 }}>
            <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Fixed asset register</h3>
            <DataTable rows={assets} empty="No fixed assets." />
            <Can anyOf="finance:write:finance">
              <Stack gap={10} style={{ marginTop: 10 }}>
                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <div style={{ width: 120 }}>
                    <Input label="Asset code" value={assetForm.code} onChange={(e) => setAssetForm({ ...assetForm, code: e.target.value })} />
                  </div>
                  <div style={{ width: 180 }}>
                    <Input label="Asset name" value={assetForm.name} onChange={(e) => setAssetForm({ ...assetForm, name: e.target.value })} />
                  </div>
                  <div style={{ width: 140 }}>
                    <Input label="Asset category" value={assetForm.category} onChange={(e) => setAssetForm({ ...assetForm, category: e.target.value })} />
                  </div>
                  <div style={{ width: 140 }}>
                    <Input label="Asset cost (₹)" type="number" min={0} value={assetForm.costInr} onChange={(e) => setAssetForm({ ...assetForm, costInr: e.target.value })} />
                  </div>
                  <div style={{ width: 130 }}>
                    <Input label="Asset life (months)" type="number" min={1} value={assetForm.usefulLifeMonths} onChange={(e) => setAssetForm({ ...assetForm, usefulLifeMonths: e.target.value })} />
                  </div>
                  <div style={{ width: 150 }}>
                    <Input label="Asset acquired on" type="date" value={assetForm.acquiredOn} onChange={(e) => setAssetForm({ ...assetForm, acquiredOn: e.target.value })} />
                  </div>
                  <div style={{ width: 160 }}>
                    <Select label="Asset cost centre" value={assetForm.costCentre} onChange={(e) => setAssetForm({ ...assetForm, costCentre: e.target.value })}>
                      <option value="">None</option>
                      {costCentres.map((c) => (
                        <option key={String(c.code)} value={String(c.code)}>
                          {String(c.code)} — {String(c.name)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <Button variant="outline" disabled={!assetForm.code.trim() || !assetForm.name.trim() || !(Number(assetForm.costInr) > 0)} onClick={() => void createAsset()}>
                    Add fixed asset
                  </Button>
                  <Button variant="outline" loading={busy} onClick={() => void runAssetDepreciation()}>
                    Run depreciation
                  </Button>
                </Stack>
                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <div style={{ width: 260 }}>
                    <Select label="Asset to dispose" value={assetDisposeForm.assetId} onChange={(e) => setAssetDisposeForm({ ...assetDisposeForm, assetId: e.target.value })}>
                      <option value="">Select active asset</option>
                      {assets
                        .filter((row) => String(row.status ?? '') === 'ACTIVE')
                        .map((row) => (
                          <option key={String(row.id)} value={String(row.id)}>
                            {String(row.code ?? '')} — {String(row.name ?? '')}
                          </option>
                        ))}
                    </Select>
                  </div>
                  <div style={{ width: 150 }}>
                    <Input label="Disposal date" type="date" value={assetDisposeForm.disposalDate} onChange={(e) => setAssetDisposeForm({ ...assetDisposeForm, disposalDate: e.target.value })} />
                  </div>
                  <div style={{ width: 160 }}>
                    <Input label="Disposal proceeds (₹)" type="number" min={0} value={assetDisposeForm.proceedsInr} onChange={(e) => setAssetDisposeForm({ ...assetDisposeForm, proceedsInr: e.target.value })} />
                  </div>
                  <div style={{ flex: 1, minWidth: 180 }}>
                    <Input label="Disposal note" value={assetDisposeForm.note} onChange={(e) => setAssetDisposeForm({ ...assetDisposeForm, note: e.target.value })} />
                  </div>
                  <Button variant="outline" disabled={!assetDisposeForm.assetId} onClick={() => void disposeAsset()}>
                    Dispose asset
                  </Button>
                </Stack>
              </Stack>
            </Can>
          </div>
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
            <Can anyOf="finance:manage:compliance">
              <Button variant="outline" loading={busy} onClick={() => void submitGstPortal()}>
                Submit GST portal hook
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
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Accounting integration exports (Tally / Zoho / SAP)</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Provider</TableHead>
                <TableHead>Period</TableHead>
                <TableHead>Format</TableHead>
                <TableHead>Records</TableHead>
                <TableHead>Debit</TableHead>
                <TableHead>Credit</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {accountingExports.length === 0 ? (
                <TableRow>
                  <TableCell>No accounting exports.</TableCell>
                </TableRow>
              ) : (
                accountingExports.map((row) => (
                  <TableRow key={String(row.id)}>
                    <TableCell>{String(row.provider ?? '')}</TableCell>
                    <TableCell>{String(row.period ?? '')}</TableCell>
                    <TableCell>{String(row.format ?? '')}</TableCell>
                    <TableCell>{String(row.recordCount ?? 0)}</TableCell>
                    <TableCell>{formatInr(Number(row.totalDebitInr ?? 0))}</TableCell>
                    <TableCell>{formatInr(Number(row.totalCreditInr ?? 0))}</TableCell>
                    <TableCell>
                      <Badge variant="neutral">{statusLabel(String(row.status ?? ''))}</Badge>
                    </TableCell>
                    <TableCell>
                      <Stack direction="row" gap={6} wrap>
                        <Button
                          size="sm"
                          variant="outline"
                          onClick={async () => {
                            try {
                              const detail = await apiFetch<Row>(`/finance/integrations/exports/${String(row.id)}`);
                              setExportDetail(detail);
                            } catch (e) {
                              setError(e instanceof Error ? e.message : 'Failed to load export');
                            }
                          }}
                        >
                          View export payload
                        </Button>
                        {row.status !== 'EXPORTED' ? (
                          <Can anyOf="finance:manage:compliance">
                            <Button size="sm" onClick={() => void markExportExported(String(row.id))}>
                              Mark exported
                            </Button>
                            <Button size="sm" variant="outline" loading={busy} onClick={() => void pushAccountingExport(String(row.id), 'LIVE')}>
                              Push live
                            </Button>
                            <Button size="sm" variant="outline" loading={busy} onClick={() => void pushAccountingExport(String(row.id), 'SANDBOX')}>
                              Push sandbox
                            </Button>
                          </Can>
                        ) : null}
                      </Stack>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
          <Can anyOf="finance:manage:compliance">
            <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 12 }}>
              <div style={{ width: 150 }}>
                <Select label="Export provider" value={exportForm.provider} onChange={(e) => setExportForm({ ...exportForm, provider: e.target.value })}>
                  <option value="TALLY">Tally</option>
                  <option value="ZOHO">Zoho Books</option>
                  <option value="SAP">SAP</option>
                </Select>
              </div>
              <div style={{ width: 140 }}>
                <Input label="Export period" value={exportForm.period} placeholder="2026-12" onChange={(e) => setExportForm({ ...exportForm, period: e.target.value })} />
              </div>
              <div style={{ width: 130 }}>
                <Select label="Export format" value={exportForm.format} onChange={(e) => setExportForm({ ...exportForm, format: e.target.value })}>
                  <option value="JSON">JSON</option>
                  <option value="XML">XML</option>
                  <option value="CSV">CSV</option>
                </Select>
              </div>
              <Button loading={busy} onClick={() => void generateAccountingExport()}>
                Generate accounting export
              </Button>
            </Stack>
          </Can>
          {exportDetail ? (
            <div style={{ marginTop: 10 }}>
              <StatusIndicator
                tone="information"
                label={`Export ${String(exportDetail.provider ?? '')} ${String(exportDetail.period ?? '')} (${statusLabel(String(exportDetail.status ?? ''))}${exportDetail.externalReference ? ` ref ${String(exportDetail.externalReference)}` : ''})`}
              />
              <pre style={{ fontSize: 12, overflow: 'auto', maxHeight: 220, padding: 8, border: '1px solid var(--sq-border)', borderRadius: 8 }}>
                {JSON.stringify(exportDetail.responsePayload ?? exportDetail.payload ?? exportDetail, null, 2)}
              </pre>
            </div>
          ) : null}
          <div style={{ marginTop: 14 }}>
            <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Accounting adapter configuration (live / sandbox fallback)</h3>
            <DataTable rows={adapters} empty="No accounting adapters configured." />
            <Can anyOf="finance:manage:compliance">
              <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 10 }}>
                <div style={{ width: 130 }}>
                  <Select label="Adapter provider" value={adapterForm.provider} onChange={(e) => setAdapterForm({ ...adapterForm, provider: e.target.value })}>
                    <option value="TALLY">Tally</option>
                    <option value="ZOHO">Zoho Books</option>
                    <option value="SAP">SAP</option>
                  </Select>
                </div>
                <div style={{ width: 130 }}>
                  <Select label="Adapter mode" value={adapterForm.mode} onChange={(e) => setAdapterForm({ ...adapterForm, mode: e.target.value })}>
                    <option value="SANDBOX">Sandbox</option>
                    <option value="LIVE">Live</option>
                  </Select>
                </div>
                <div style={{ width: 260 }}>
                  <Input label="Adapter endpoint URL" value={adapterForm.endpointUrl} onChange={(e) => setAdapterForm({ ...adapterForm, endpointUrl: e.target.value })} />
                </div>
                <div style={{ width: 160 }}>
                  <Input label="Adapter client id" value={adapterForm.clientId} onChange={(e) => setAdapterForm({ ...adapterForm, clientId: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Input label="Adapter company code" value={adapterForm.companyCode} onChange={(e) => setAdapterForm({ ...adapterForm, companyCode: e.target.value })} />
                </div>
                <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                  <input type="checkbox" checked={adapterForm.enabled} onChange={(e) => setAdapterForm({ ...adapterForm, enabled: e.target.checked })} />
                  Enabled
                </label>
                <Button variant="outline" onClick={() => void saveAdapter()}>
                  Save accounting adapter
                </Button>
              </Stack>
            </Can>
          </div>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>TDS records</h2>
          <DataTable rows={tdsRecords} empty="No TDS records." />
          <Can anyOf="finance:manage:compliance">
            <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 12 }}>
              <div style={{ width: 120 }}>
                <Input label="TDS section" value={tdsForm.section} onChange={(e) => setTdsForm({ ...tdsForm, section: e.target.value })} />
              </div>
              <div style={{ width: 180 }}>
                <Input label="TDS deductee" value={tdsForm.deducteeName} onChange={(e) => setTdsForm({ ...tdsForm, deducteeName: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Input label="TDS PAN" value={tdsForm.deducteePan} onChange={(e) => setTdsForm({ ...tdsForm, deducteePan: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Select label="TDS deductee type" value={tdsForm.deducteeType} onChange={(e) => setTdsForm({ ...tdsForm, deducteeType: e.target.value })}>
                  <option value="VENDOR">Vendor</option>
                  <option value="DOCTOR">Doctor</option>
                  <option value="CONTRACTOR">Contractor</option>
                  <option value="LANDLORD">Landlord</option>
                  <option value="OTHER">Other</option>
                </Select>
              </div>
              <div style={{ width: 140 }}>
                <Input label="TDS gross (₹)" type="number" min={0} value={tdsForm.grossAmountInr} onChange={(e) => setTdsForm({ ...tdsForm, grossAmountInr: e.target.value })} />
              </div>
              <div style={{ width: 110 }}>
                <Input label="TDS rate %" type="number" min={0} value={tdsForm.ratePct} onChange={(e) => setTdsForm({ ...tdsForm, ratePct: e.target.value })} />
              </div>
              <div style={{ width: 130 }}>
                <Input label="TDS period" value={tdsForm.period} placeholder="2026-12" onChange={(e) => setTdsForm({ ...tdsForm, period: e.target.value })} />
              </div>
              <Button
                disabled={!tdsForm.section.trim() || !tdsForm.deducteeName.trim() || !(Number(tdsForm.grossAmountInr) > 0) || !tdsForm.period.trim()}
                onClick={() => void createTdsRecord()}
              >
                Add TDS record
              </Button>
            </Stack>
            <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 10 }}>
              <div style={{ width: 300 }}>
                <Select label="TDS record to deposit" value={tdsDepositForm.id} onChange={(e) => setTdsDepositForm({ ...tdsDepositForm, id: e.target.value })}>
                  <option value="">Select TDS record</option>
                  {tdsRecords
                    .filter((row) => row.status !== 'DEPOSITED')
                    .map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {String(row.section ?? '')} — {String(row.deducteeName ?? '')} ({formatInr(Number(row.tdsAmountInr ?? 0))})
                      </option>
                    ))}
                </Select>
              </div>
              <div style={{ width: 170 }}>
                <Input label="TDS challan number" value={tdsDepositForm.challanNo} onChange={(e) => setTdsDepositForm({ ...tdsDepositForm, challanNo: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Input label="TDS deposit date" type="date" value={tdsDepositForm.depositedOn} onChange={(e) => setTdsDepositForm({ ...tdsDepositForm, depositedOn: e.target.value })} />
              </div>
              <Button variant="outline" disabled={!tdsDepositForm.id || !tdsDepositForm.challanNo.trim()} onClick={() => void depositTds()}>
                Deposit TDS
              </Button>
              <Button variant="outline" loading={busy} onClick={() => void submitTdsPortal()}>
                Submit TDS portal hook
              </Button>
            </Stack>
          </Can>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>E-way bills</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>E-way no</TableHead>
                <TableHead>Document</TableHead>
                <TableHead>Vehicle</TableHead>
                <TableHead>Total</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {ewayBills.length === 0 ? (
                <TableRow>
                  <TableCell>No e-way bills.</TableCell>
                </TableRow>
              ) : (
                ewayBills.map((row) => (
                  <TableRow key={String(row.id)}>
                    <TableCell>{String(row.ewayBillNo ?? '')}</TableCell>
                    <TableCell>{String(row.documentNo ?? '')}</TableCell>
                    <TableCell>{String(row.vehicleNo ?? '')}</TableCell>
                    <TableCell>{formatInr(Number(row.totalValueInr ?? 0))}</TableCell>
                    <TableCell>{statusLabel(String(row.status ?? ''))}</TableCell>
                    <TableCell>
                      <Can anyOf="finance:manage:compliance">
                        <Button size="sm" variant="outline" loading={busy} onClick={() => void submitEwayPortal(String(row.id))}>
                          Submit e-way portal hook
                        </Button>
                      </Can>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
          <Can anyOf={['finance:manage:compliance', 'finance:write:finance']}>
            <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 12 }}>
              <div style={{ width: 300 }}>
                <Select label="E-way invoice" value={ewayForm.invoiceId} onChange={(e) => setEwayForm({ ...ewayForm, invoiceId: e.target.value })}>
                  <option value="">Select invoice</option>
                  {financeInvoices.map((row) => (
                    <option key={String(row.id)} value={String(row.id)}>
                      {String(row.invoiceNumber ?? row.id)} — {formatInr(Number(row.totalInr ?? 0))}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 150 }}>
                <Input label="E-way vehicle no" value={ewayForm.vehicleNo} onChange={(e) => setEwayForm({ ...ewayForm, vehicleNo: e.target.value })} />
              </div>
              <div style={{ width: 180 }}>
                <Input label="E-way transporter" value={ewayForm.transporterName} onChange={(e) => setEwayForm({ ...ewayForm, transporterName: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Input label="E-way distance km" type="number" min={1} value={ewayForm.distanceKm} onChange={(e) => setEwayForm({ ...ewayForm, distanceKm: e.target.value })} />
              </div>
              <Button loading={busy} disabled={!ewayForm.invoiceId || !ewayForm.vehicleNo.trim()} onClick={() => void createEwayBill()}>
                Generate e-way bill
              </Button>
            </Stack>
          </Can>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Bank reconciliation</h2>
          {bankSummary ? (
            <div style={{ marginBottom: 10 }}>
              <StatusIndicator tone="information" label={`Unmatched statement lines: ${String(bankSummary.totalUnmatched ?? 0)}`} />
              <DataTable rows={asRows(bankSummary.accounts)} empty="No bank accounts." />
            </div>
          ) : null}
          <DataTable rows={bankAccounts} empty="No bank accounts." />
          <DataTable
            rows={statementLines.map((row) => ({ ...row, status: statusLabel(String(row.status ?? '')) }))}
            empty="No unmatched statement lines."
          />
          <Can anyOf="finance:write:finance">
            <Stack gap={10} style={{ marginTop: 12 }}>
              <h3 style={{ margin: 0, fontSize: 14 }}>Add bank account</h3>
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ width: 130 }}>
                  <Input label="Bank account code" value={bankForm.code} onChange={(e) => setBankForm({ ...bankForm, code: e.target.value })} />
                </div>
                <div style={{ width: 200 }}>
                  <Input label="Bank account name" value={bankForm.name} onChange={(e) => setBankForm({ ...bankForm, name: e.target.value })} />
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Opening balance (₹)" type="number" value={bankForm.openingBalance} onChange={(e) => setBankForm({ ...bankForm, openingBalance: e.target.value })} />
                </div>
                <Button variant="outline" disabled={!bankForm.code.trim() || !bankForm.name.trim()} onClick={() => void createBankAccount()}>
                  Create bank account
                </Button>
              </Stack>
              <h3 style={{ margin: 0, fontSize: 14 }}>Import statement line</h3>
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ width: 240 }}>
                  <Select label="Statement bank account" value={statementForm.bankAccountId} onChange={(e) => setStatementForm({ ...statementForm, bankAccountId: e.target.value })}>
                    <option value="">Select bank account</option>
                    {bankAccounts.map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {String(row.code ?? '')} — {String(row.name ?? '')}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Statement date" type="date" value={statementForm.statementDate} onChange={(e) => setStatementForm({ ...statementForm, statementDate: e.target.value })} />
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Statement amount (₹)" type="number" value={statementForm.amountInr} onChange={(e) => setStatementForm({ ...statementForm, amountInr: e.target.value })} />
                </div>
                <div style={{ width: 180 }}>
                  <Input label="Statement reference" value={statementForm.reference} onChange={(e) => setStatementForm({ ...statementForm, reference: e.target.value })} />
                </div>
                <Button variant="outline" disabled={!statementForm.bankAccountId || statementForm.amountInr === ''} onClick={() => void importStatementLine()}>
                  Import statement line
                </Button>
              </Stack>
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <Button variant="outline" loading={busy} onClick={() => void autoMatchBank()}>
                  Auto-match bank
                </Button>
                <div style={{ width: 300 }}>
                  <Select label="Statement line to match" value={matchForm.lineId} onChange={(e) => setMatchForm({ ...matchForm, lineId: e.target.value })}>
                    <option value="">Select statement line</option>
                    {statementLines.map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {String(row.reference ?? row.id)} — {formatInr(Number(row.amountInr ?? 0))} ({statusLabel(String(row.status ?? ''))})
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 300 }}>
                  <Select label="Match journal entry" value={matchForm.entryId} onChange={(e) => setMatchForm({ ...matchForm, entryId: e.target.value })}>
                    <option value="">Select journal entry</option>
                    {journals.map((entry) => (
                      <option key={String(entry.id)} value={String(entry.id)}>
                        {String(entry.entryNo ?? '')} — {String(entry.entryDate ?? '')} — {String(entry.description ?? '')}
                      </option>
                    ))}
                  </Select>
                </div>
                <Button variant="outline" disabled={!matchForm.lineId || !matchForm.entryId} onClick={() => void matchStatementLine()}>
                  Match statement line
                </Button>
                {matchForm.lineId ? (
                  <Button variant="outline" onClick={() => void unmatchStatementLine(matchForm.lineId)}>
                    Unmatch statement line
                  </Button>
                ) : null}
              </Stack>
            </Stack>
          </Can>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Statutory portal hooks &amp; status (GST / TDS / E-WAY / IRP)</h2>
          {portalStatus ? (
            <Stack gap={8}>
              <StatusIndicator tone="information" label={`Sandbox fallback: ${String(portalStatus.sandboxFallback ?? true)} — ${String(portalStatus.note ?? '')}`} />
              <DataTable rows={asRows(portalStatus.portals)} empty="No statutory portal status." />
            </Stack>
          ) : (
            <span style={{ fontSize: 13 }}>Portal status not loaded.</span>
          )}
          <div style={{ marginTop: 10 }}>
            <Can anyOf="finance:manage:compliance">
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ width: 320 }}>
                  <Select label="Statutory submission invoice" value={irpInvoiceId} onChange={(e) => setIrpInvoiceId(e.target.value)}>
                    <option value="">Select invoice for IRP hook</option>
                    {financeInvoices.map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {String(row.invoiceNumber ?? row.id)} — {formatInr(Number(row.totalInr ?? 0))}
                      </option>
                    ))}
                  </Select>
                </div>
                <Button variant="outline" loading={busy} disabled={!irpInvoiceId} onClick={() => void submitStatutory('IRP', irpInvoiceId, period)}>
                  Submit IRP portal hook
                </Button>
              </Stack>
            </Can>
            {statutoryResult ? (
              <div style={{ marginTop: 8 }}>
                <StatusIndicator
                  tone={String(statutoryResult.status ?? '').includes('FAILED') ? 'critical' : 'success'}
                  label={`${statusLabel(String(statutoryResult.submissionType ?? ''))} ${statusLabel(String(statutoryResult.status ?? ''))} — ref ${String(statutoryResult.portalReference ?? '—')}`}
                />
              </div>
            ) : null}
            <div style={{ marginTop: 8 }}>
              <DataTable rows={statutorySubmissions} empty="No statutory submissions." />
            </div>
          </div>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Compliance summary</h2>
          {complianceSummary ? <DataTable rows={complianceSummary} empty="No compliance summary." /> : <span style={{ fontSize: 13 }}>No compliance summary loaded.</span>}
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Period closes</h2>
          <DataTable rows={closes} empty="No closed periods." />
        </ContentPanel>
      </Stack>
    </div>
  );
}
