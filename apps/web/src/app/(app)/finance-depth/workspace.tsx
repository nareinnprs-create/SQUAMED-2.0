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
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
  Textarea,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const ACCOUNT_TYPES = ['ASSET', 'LIABILITY', 'INCOME', 'EXPENSE', 'EQUITY'];

interface GlAccount {
  id: string;
  accountCode: string;
  accountName: string;
  accountType: string;
  status: string;
}

interface Journal {
  id: string;
  journalNo: string;
  journalDate: string;
  narration: string | null;
  totalDebitInr: number;
  totalCreditInr: number;
  status: string;
  postedBy: string | null;
  postedAt: string | null;
}

interface ApInvoice {
  id: string;
  vendorName: string;
  invoiceNo: string;
  invoiceDate: string;
  amountInr: number;
  gstInr: number;
  status: string;
  paidAt: string | null;
}

interface ArInvoice {
  id: string;
  customerName: string;
  invoiceNo: string;
  invoiceDate: string;
  amountInr: number;
  status: string;
  receivedAt: string | null;
}

interface BudgetLine {
  id: string;
  costCenter: string;
  period: string;
  budgetInr: number;
  actualInr: number;
  status: string;
}

interface FixedAsset {
  id: string;
  assetCode: string;
  assetName: string;
  category: string | null;
  purchaseDate: string;
  costInr: number;
  depreciationInr: number;
  status: string;
}

interface BankRecon {
  id: string;
  bankAccount: string;
  period: string;
  bankBalanceInr: number;
  bookBalanceInr: number;
  varianceInr: number;
  status: string;
  reconciledAt: string | null;
}

interface PeriodClose {
  id: string;
  period: string;
  status: string;
  closedAt: string | null;
}

interface MisReport {
  id: string;
  reportCode: string;
  period: string;
  payload: string | null;
  status: string;
  publishedAt: string | null;
}

interface Summary {
  activeGlAccounts: number;
  draftJournals: number;
  postedJournals: number;
  openApInvoices: number;
  openApInr: number;
  openArInvoices: number;
  openArInr: number;
  activeBudgets: number;
  activeAssets: number;
  openBankRecons: number;
  bankVariances: number;
  openPeriods: number;
  draftMisReports: number;
}

const emptyAccountForm = { accountCode: '', accountName: '', accountType: 'ASSET' };
const emptyJournalForm = { journalNo: '', journalDate: '', narration: '', totalDebitInr: '', totalCreditInr: '' };
const emptyApForm = { vendorName: '', invoiceNo: '', invoiceDate: '', amountInr: '', gstInr: '' };
const emptyArForm = { customerName: '', invoiceNo: '', invoiceDate: '', amountInr: '' };
const emptyBudgetForm = { costCenter: '', period: '', budgetInr: '', actualInr: '' };
const emptyAssetForm = { assetCode: '', assetName: '', category: '', purchaseDate: '', costInr: '', depreciationInr: '' };
const emptyBankForm = { bankAccount: '', period: '', bankBalanceInr: '', bookBalanceInr: '' };
const emptyPeriodForm = { period: '' };
const emptyMisForm = { reportCode: '', period: '', payload: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'POSTED', 'PAID', 'RECEIVED', 'RECONCILED', 'CLOSED', 'PUBLISHED'].includes(upper)) return 'success';
  if (['INACTIVE', 'REVERSED', 'DISPUTED', 'WRITTEN_OFF', 'DISPOSED', 'IMPAIRED', 'VARIANCE'].includes(upper)) return 'critical';
  if (['OPEN', 'DRAFT'].includes(upper)) return 'warning';
  return 'neutral';
}

export function FinanceDepthWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('gl');
  const [accounts, setAccounts] = useState<GlAccount[]>([]);
  const [journals, setJournals] = useState<Journal[]>([]);
  const [apInvoices, setApInvoices] = useState<ApInvoice[]>([]);
  const [arInvoices, setArInvoices] = useState<ArInvoice[]>([]);
  const [budgets, setBudgets] = useState<BudgetLine[]>([]);
  const [assets, setAssets] = useState<FixedAsset[]>([]);
  const [bankRecons, setBankRecons] = useState<BankRecon[]>([]);
  const [periods, setPeriods] = useState<PeriodClose[]>([]);
  const [misReports, setMisReports] = useState<MisReport[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [accountForm, setAccountForm] = useState(emptyAccountForm);
  const [journalForm, setJournalForm] = useState(emptyJournalForm);
  const [postedBy, setPostedBy] = useState('');
  const [apForm, setApForm] = useState(emptyApForm);
  const [arForm, setArForm] = useState(emptyArForm);
  const [budgetForm, setBudgetForm] = useState(emptyBudgetForm);
  const [assetForm, setAssetForm] = useState(emptyAssetForm);
  const [bankForm, setBankForm] = useState(emptyBankForm);
  const [periodForm, setPeriodForm] = useState(emptyPeriodForm);
  const [misForm, setMisForm] = useState(emptyMisForm);

  const load = useCallback(async () => {
    try {
      const [gl, jr, ap, ar, bd, fa, br, pc, mr, sum] = await Promise.all([
        apiFetch<GlAccount[]>('/finance-depth/gl-accounts').catch(() => [] as GlAccount[]),
        apiFetch<Journal[]>('/finance-depth/journals').catch(() => [] as Journal[]),
        apiFetch<ApInvoice[]>('/finance-depth/ap-invoices').catch(() => [] as ApInvoice[]),
        apiFetch<ArInvoice[]>('/finance-depth/ar-invoices').catch(() => [] as ArInvoice[]),
        apiFetch<BudgetLine[]>('/finance-depth/budgets').catch(() => [] as BudgetLine[]),
        apiFetch<FixedAsset[]>('/finance-depth/fixed-assets').catch(() => [] as FixedAsset[]),
        apiFetch<BankRecon[]>('/finance-depth/bank-recon').catch(() => [] as BankRecon[]),
        apiFetch<PeriodClose[]>('/finance-depth/period-close').catch(() => [] as PeriodClose[]),
        apiFetch<MisReport[]>('/finance-depth/mis-reports').catch(() => [] as MisReport[]),
        apiFetch<Summary>('/finance-depth/summary').catch(() => null),
      ]);
      setAccounts(Array.isArray(gl) ? gl : []);
      setJournals(Array.isArray(jr) ? jr : []);
      setApInvoices(Array.isArray(ap) ? ap : []);
      setArInvoices(Array.isArray(ar) ? ar : []);
      setBudgets(Array.isArray(bd) ? bd : []);
      setAssets(Array.isArray(fa) ? fa : []);
      setBankRecons(Array.isArray(br) ? br : []);
      setPeriods(Array.isArray(pc) ? pc : []);
      setMisReports(Array.isArray(mr) ? mr : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load finance depth workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['findepth'], load);

  async function act(path: string, key: string, body: Record<string, unknown> = {}, method = 'POST') {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
      return false;
    } finally {
      setBusy(null);
    }
  }

  async function setStatus(base: string, id: string, key: string, body: Record<string, unknown>) {
    const ok = await act(`${base}/${id}/status`, key, body, 'PATCH');
    if (ok) setNotice('Status updated.');
  }

  async function createAccount() {
    const ok = await act('/finance-depth/gl-accounts', 'account', accountForm);
    if (ok) {
      setAccountForm(emptyAccountForm);
      setNotice('GL account created.');
    }
  }

  async function createJournal() {
    const ok = await act('/finance-depth/journals', 'journal', {
      journalNo: journalForm.journalNo,
      journalDate: journalForm.journalDate,
      narration: journalForm.narration || null,
      totalDebitInr: Number(journalForm.totalDebitInr),
      totalCreditInr: Number(journalForm.totalCreditInr),
    });
    if (ok) {
      setJournalForm(emptyJournalForm);
      setNotice('Journal created.');
    }
  }

  async function createApInvoice() {
    const ok = await act('/finance-depth/ap-invoices', 'ap', {
      vendorName: apForm.vendorName,
      invoiceNo: apForm.invoiceNo,
      invoiceDate: apForm.invoiceDate,
      amountInr: Number(apForm.amountInr),
      gstInr: Number(apForm.gstInr || 0),
    });
    if (ok) {
      setApForm(emptyApForm);
      setNotice('AP invoice created.');
    }
  }

  async function createArInvoice() {
    const ok = await act('/finance-depth/ar-invoices', 'ar', {
      customerName: arForm.customerName,
      invoiceNo: arForm.invoiceNo,
      invoiceDate: arForm.invoiceDate,
      amountInr: Number(arForm.amountInr),
    });
    if (ok) {
      setArForm(emptyArForm);
      setNotice('AR invoice created.');
    }
  }

  async function createBudget() {
    const ok = await act('/finance-depth/budgets', 'budget', {
      costCenter: budgetForm.costCenter,
      period: budgetForm.period,
      budgetInr: Number(budgetForm.budgetInr),
      actualInr: Number(budgetForm.actualInr || 0),
    });
    if (ok) {
      setBudgetForm(emptyBudgetForm);
      setNotice('Budget line created.');
    }
  }

  async function createAsset() {
    const ok = await act('/finance-depth/fixed-assets', 'asset', {
      assetCode: assetForm.assetCode,
      assetName: assetForm.assetName,
      category: assetForm.category || null,
      purchaseDate: assetForm.purchaseDate,
      costInr: Number(assetForm.costInr),
      depreciationInr: Number(assetForm.depreciationInr || 0),
    });
    if (ok) {
      setAssetForm(emptyAssetForm);
      setNotice('Fixed asset created.');
    }
  }

  async function createBankRecon() {
    const ok = await act('/finance-depth/bank-recon', 'bank', {
      bankAccount: bankForm.bankAccount,
      period: bankForm.period,
      bankBalanceInr: Number(bankForm.bankBalanceInr),
      bookBalanceInr: Number(bankForm.bookBalanceInr),
    });
    if (ok) {
      setBankForm(emptyBankForm);
      setNotice('Bank reconciliation created.');
    }
  }

  async function createPeriod() {
    const ok = await act('/finance-depth/period-close', 'period', { period: periodForm.period });
    if (ok) {
      setPeriodForm(emptyPeriodForm);
      setNotice('Period opened.');
    }
  }

  async function createMisReport() {
    const ok = await act('/finance-depth/mis-reports', 'mis', {
      reportCode: misForm.reportCode,
      period: misForm.period,
      payload: misForm.payload || null,
    });
    if (ok) {
      setMisForm(emptyMisForm);
      setNotice('MIS report created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active GL accounts', value: String(summary.activeGlAccounts ?? 0) },
        { label: 'Draft journals', value: String(summary.draftJournals ?? 0) },
        { label: 'Open AP invoices', value: String(summary.openApInvoices ?? 0) },
        { label: 'Open AR invoices', value: String(summary.openArInvoices ?? 0) },
        { label: 'Active budgets', value: String(summary.activeBudgets ?? 0) },
        { label: 'Active fixed assets', value: String(summary.activeAssets ?? 0) },
        { label: 'Open bank recons', value: String(summary.openBankRecons ?? 0) },
        { label: 'Open periods', value: String(summary.openPeriods ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Finance Depth & Accounting')}
        description="General ledger, journals, AP/AR, budgets, fixed assets, bank reconciliation, period close and MIS reports."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        {summary ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))', gap: 10 }}>
            {cards.map((card) => (
              <ContentPanel key={card.label}>
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{card.label}</div>
                <div style={{ fontSize: 20, fontWeight: 600 }}>{card.value}</div>
              </ContentPanel>
            ))}
          </div>
        ) : null}

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="gl">GL accounts</TabsTrigger>
            <TabsTrigger value="journals">Journals</TabsTrigger>
            <TabsTrigger value="ap">AP</TabsTrigger>
            <TabsTrigger value="ar">AR</TabsTrigger>
            <TabsTrigger value="budgets">Budgets</TabsTrigger>
            <TabsTrigger value="assets">Fixed assets</TabsTrigger>
            <TabsTrigger value="bank">Bank recon</TabsTrigger>
            <TabsTrigger value="periods">Period close</TabsTrigger>
            <TabsTrigger value="mis">MIS reports</TabsTrigger>
          </TabsList>

          <TabsContent value="gl">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {accounts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No GL accounts recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {accounts.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.accountCode}</TableCell>
                        <TableCell>{row.accountName}</TableCell>
                        <TableCell>{row.accountType}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="findepth:write:finance">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `gl-${row.id}`}
                              onClick={() =>
                                void setStatus('/finance-depth/gl-accounts', row.id, `gl-${row.id}`, {
                                  status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE',
                                })
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="findepth:write:finance">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New GL account</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Account code" value={accountForm.accountCode} onChange={(e) => setAccountForm({ ...accountForm, accountCode: e.target.value })} />
                    <Input label="Account name" value={accountForm.accountName} onChange={(e) => setAccountForm({ ...accountForm, accountName: e.target.value })} />
                    <Select label="Account type" value={accountForm.accountType} onChange={(e) => setAccountForm({ ...accountForm, accountType: e.target.value })}>
                      {ACCOUNT_TYPES.map((a) => (
                        <option key={a} value={a}>
                          {a}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'account' || !accountForm.accountCode.trim() || !accountForm.accountName.trim()}
                      onClick={() => void createAccount()}
                    >
                      Create GL account
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="journals">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Journal no</TableHead>
                      <TableHead>Date</TableHead>
                      <TableHead>Narration</TableHead>
                      <TableHead>Debit (INR)</TableHead>
                      <TableHead>Credit (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {journals.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No journals recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {journals.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.journalNo}</TableCell>
                        <TableCell>{row.journalDate}</TableCell>
                        <TableCell>{row.narration ?? '-'}</TableCell>
                        <TableCell>{row.totalDebitInr}</TableCell>
                        <TableCell>{row.totalCreditInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="findepth:write:finance">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `jr-${row.id}` || !postedBy.trim()}
                                  onClick={() => void setStatus('/finance-depth/journals', row.id, `jr-${row.id}`, { status: 'POSTED', postedBy: postedBy.trim() })}
                                >
                                  Post
                                </Button>
                              ) : null}
                              {row.status === 'POSTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `jr-${row.id}`}
                                  onClick={() => void setStatus('/finance-depth/journals', row.id, `jr-${row.id}`, { status: 'REVERSED' })}
                                >
                                  Reverse
                                </Button>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="findepth:write:finance">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New journal</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Journal no" value={journalForm.journalNo} onChange={(e) => setJournalForm({ ...journalForm, journalNo: e.target.value })} />
                    <Input label="Journal date" type="date" value={journalForm.journalDate} onChange={(e) => setJournalForm({ ...journalForm, journalDate: e.target.value })} />
                    <Input label="Total debit (INR)" value={journalForm.totalDebitInr} onChange={(e) => setJournalForm({ ...journalForm, totalDebitInr: e.target.value })} />
                    <Input label="Total credit (INR)" value={journalForm.totalCreditInr} onChange={(e) => setJournalForm({ ...journalForm, totalCreditInr: e.target.value })} />
                    <Input label="Posted by user ID" value={postedBy} onChange={(e) => setPostedBy(e.target.value)} />
                  </div>
                  <Input label="Narration" value={journalForm.narration} onChange={(e) => setJournalForm({ ...journalForm, narration: e.target.value })} />
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'journal' || !journalForm.journalNo.trim() || !journalForm.journalDate || !journalForm.totalDebitInr.trim() || !journalForm.totalCreditInr.trim()}
                      onClick={() => void createJournal()}
                    >
                      Create journal
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="ap">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Vendor</TableHead>
                      <TableHead>Invoice no</TableHead>
                      <TableHead>Date</TableHead>
                      <TableHead>Amount (INR)</TableHead>
                      <TableHead>GST (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {apInvoices.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No AP invoices recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {apInvoices.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.vendorName}</TableCell>
                        <TableCell>{row.invoiceNo}</TableCell>
                        <TableCell>{row.invoiceDate}</TableCell>
                        <TableCell>{row.amountInr}</TableCell>
                        <TableCell>{row.gstInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="findepth:write:finance">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <>
                                  <Button size="sm" disabled={busy === `ap-${row.id}`} onClick={() => void setStatus('/finance-depth/ap-invoices', row.id, `ap-${row.id}`, { status: 'PAID' })}>
                                    Mark paid
                                  </Button>
                                  <Button size="sm" variant="outline" disabled={busy === `ap-${row.id}`} onClick={() => void setStatus('/finance-depth/ap-invoices', row.id, `ap-${row.id}`, { status: 'DISPUTED' })}>
                                    Dispute
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="findepth:write:finance">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New AP invoice</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Vendor name" value={apForm.vendorName} onChange={(e) => setApForm({ ...apForm, vendorName: e.target.value })} />
                    <Input label="AP invoice no" value={apForm.invoiceNo} onChange={(e) => setApForm({ ...apForm, invoiceNo: e.target.value })} />
                    <Input label="AP invoice date" type="date" value={apForm.invoiceDate} onChange={(e) => setApForm({ ...apForm, invoiceDate: e.target.value })} />
                    <Input label="AP amount (INR)" value={apForm.amountInr} onChange={(e) => setApForm({ ...apForm, amountInr: e.target.value })} />
                    <Input label="AP GST (INR)" value={apForm.gstInr} onChange={(e) => setApForm({ ...apForm, gstInr: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'ap' || !apForm.vendorName.trim() || !apForm.invoiceNo.trim() || !apForm.invoiceDate || !apForm.amountInr.trim()}
                      onClick={() => void createApInvoice()}
                    >
                      Create AP invoice
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="ar">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Customer</TableHead>
                      <TableHead>Invoice no</TableHead>
                      <TableHead>Date</TableHead>
                      <TableHead>Amount (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {arInvoices.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No AR invoices recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {arInvoices.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.customerName}</TableCell>
                        <TableCell>{row.invoiceNo}</TableCell>
                        <TableCell>{row.invoiceDate}</TableCell>
                        <TableCell>{row.amountInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="findepth:write:finance">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <>
                                  <Button size="sm" disabled={busy === `ar-${row.id}`} onClick={() => void setStatus('/finance-depth/ar-invoices', row.id, `ar-${row.id}`, { status: 'RECEIVED' })}>
                                    Mark received
                                  </Button>
                                  <Button size="sm" variant="outline" disabled={busy === `ar-${row.id}`} onClick={() => void setStatus('/finance-depth/ar-invoices', row.id, `ar-${row.id}`, { status: 'WRITTEN_OFF' })}>
                                    Write off
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="findepth:write:finance">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New AR invoice</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Customer name" value={arForm.customerName} onChange={(e) => setArForm({ ...arForm, customerName: e.target.value })} />
                    <Input label="AR invoice no" value={arForm.invoiceNo} onChange={(e) => setArForm({ ...arForm, invoiceNo: e.target.value })} />
                    <Input label="AR invoice date" type="date" value={arForm.invoiceDate} onChange={(e) => setArForm({ ...arForm, invoiceDate: e.target.value })} />
                    <Input label="AR amount (INR)" value={arForm.amountInr} onChange={(e) => setArForm({ ...arForm, amountInr: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'ar' || !arForm.customerName.trim() || !arForm.invoiceNo.trim() || !arForm.invoiceDate || !arForm.amountInr.trim()}
                      onClick={() => void createArInvoice()}
                    >
                      Create AR invoice
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="budgets">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Cost center</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Budget (INR)</TableHead>
                      <TableHead>Actual (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {budgets.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No budget lines recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {budgets.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.costCenter}</TableCell>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.budgetInr}</TableCell>
                        <TableCell>{row.actualInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="findepth:write:finance">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `bd-${row.id}`}
                              onClick={() => void setStatus('/finance-depth/budgets', row.id, `bd-${row.id}`, { status: row.status === 'ACTIVE' ? 'CLOSED' : 'ACTIVE' })}
                            >
                              {row.status === 'ACTIVE' ? 'Close budget' : 'Reopen budget'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="findepth:write:finance">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New budget line</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Cost center" value={budgetForm.costCenter} onChange={(e) => setBudgetForm({ ...budgetForm, costCenter: e.target.value })} />
                    <Input label="Budget period" value={budgetForm.period} onChange={(e) => setBudgetForm({ ...budgetForm, period: e.target.value })} />
                    <Input label="Budget amount (INR)" value={budgetForm.budgetInr} onChange={(e) => setBudgetForm({ ...budgetForm, budgetInr: e.target.value })} />
                    <Input label="Budget actual (INR)" value={budgetForm.actualInr} onChange={(e) => setBudgetForm({ ...budgetForm, actualInr: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'budget' || !budgetForm.costCenter.trim() || !budgetForm.period.trim() || !budgetForm.budgetInr.trim()}
                      onClick={() => void createBudget()}
                    >
                      Create budget line
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="assets">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Asset code</TableHead>
                      <TableHead>Asset name</TableHead>
                      <TableHead>Category</TableHead>
                      <TableHead>Purchase date</TableHead>
                      <TableHead>Cost (INR)</TableHead>
                      <TableHead>Depreciation (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {assets.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No fixed assets recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {assets.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.assetCode}</TableCell>
                        <TableCell>{row.assetName}</TableCell>
                        <TableCell>{row.category ?? '-'}</TableCell>
                        <TableCell>{row.purchaseDate}</TableCell>
                        <TableCell>{row.costInr}</TableCell>
                        <TableCell>{row.depreciationInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="findepth:write:finance">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ACTIVE' ? (
                                <>
                                  <Button size="sm" variant="outline" disabled={busy === `fa-${row.id}`} onClick={() => void setStatus('/finance-depth/fixed-assets', row.id, `fa-${row.id}`, { status: 'IMPAIRED' })}>
                                    Impair
                                  </Button>
                                  <Button size="sm" variant="outline" disabled={busy === `fa-${row.id}`} onClick={() => void setStatus('/finance-depth/fixed-assets', row.id, `fa-${row.id}`, { status: 'DISPOSED' })}>
                                    Dispose
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="findepth:write:finance">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New fixed asset</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Asset code" value={assetForm.assetCode} onChange={(e) => setAssetForm({ ...assetForm, assetCode: e.target.value })} />
                    <Input label="Asset name" value={assetForm.assetName} onChange={(e) => setAssetForm({ ...assetForm, assetName: e.target.value })} />
                    <Input label="Asset category" value={assetForm.category} onChange={(e) => setAssetForm({ ...assetForm, category: e.target.value })} />
                    <Input label="Purchase date" type="date" value={assetForm.purchaseDate} onChange={(e) => setAssetForm({ ...assetForm, purchaseDate: e.target.value })} />
                    <Input label="Asset cost (INR)" value={assetForm.costInr} onChange={(e) => setAssetForm({ ...assetForm, costInr: e.target.value })} />
                    <Input label="Depreciation (INR)" value={assetForm.depreciationInr} onChange={(e) => setAssetForm({ ...assetForm, depreciationInr: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'asset' || !assetForm.assetCode.trim() || !assetForm.assetName.trim() || !assetForm.purchaseDate || !assetForm.costInr.trim()}
                      onClick={() => void createAsset()}
                    >
                      Create fixed asset
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="bank">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Bank account</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Bank balance (INR)</TableHead>
                      <TableHead>Book balance (INR)</TableHead>
                      <TableHead>Variance (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {bankRecons.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No bank reconciliations recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {bankRecons.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.bankAccount}</TableCell>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.bankBalanceInr}</TableCell>
                        <TableCell>{row.bookBalanceInr}</TableCell>
                        <TableCell>{row.varianceInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="findepth:write:finance">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <>
                                  <Button size="sm" disabled={busy === `br-${row.id}`} onClick={() => void setStatus('/finance-depth/bank-recon', row.id, `br-${row.id}`, { status: 'RECONCILED' })}>
                                    Reconcile
                                  </Button>
                                  <Button size="sm" variant="outline" disabled={busy === `br-${row.id}`} onClick={() => void setStatus('/finance-depth/bank-recon', row.id, `br-${row.id}`, { status: 'VARIANCE' })}>
                                    Flag variance
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="findepth:write:finance">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New bank reconciliation</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Bank account" value={bankForm.bankAccount} onChange={(e) => setBankForm({ ...bankForm, bankAccount: e.target.value })} />
                    <Input label="Bank period" value={bankForm.period} onChange={(e) => setBankForm({ ...bankForm, period: e.target.value })} />
                    <Input label="Bank balance (INR)" value={bankForm.bankBalanceInr} onChange={(e) => setBankForm({ ...bankForm, bankBalanceInr: e.target.value })} />
                    <Input label="Book balance (INR)" value={bankForm.bookBalanceInr} onChange={(e) => setBankForm({ ...bankForm, bookBalanceInr: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'bank' || !bankForm.bankAccount.trim() || !bankForm.period.trim() || !bankForm.bankBalanceInr.trim() || !bankForm.bookBalanceInr.trim()}
                      onClick={() => void createBankRecon()}
                    >
                      Create bank reconciliation
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="periods">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Period</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Closed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {periods.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No periods recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {periods.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.closedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="findepth:close:period">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `pc-${row.id}`}
                              onClick={() =>
                                void setStatus('/finance-depth/period-close', row.id, `pc-${row.id}`, {
                                  status: row.status === 'OPEN' ? 'CLOSED' : 'OPEN',
                                })
                              }
                            >
                              {row.status === 'OPEN' ? 'Close period' : 'Reopen period'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="findepth:write:finance">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Open period</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Accounting period" value={periodForm.period} onChange={(e) => setPeriodForm({ period: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'period' || !periodForm.period.trim()} onClick={() => void createPeriod()}>
                      Open accounting period
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="mis">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Report code</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Payload</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Published at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {misReports.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No MIS reports recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {misReports.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.reportCode}</TableCell>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.payload ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.publishedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="findepth:write:finance">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `mis-${row.id}`}
                              onClick={() =>
                                void setStatus('/finance-depth/mis-reports', row.id, `mis-${row.id}`, {
                                  status: row.status === 'DRAFT' ? 'PUBLISHED' : 'DRAFT',
                                })
                              }
                            >
                              {row.status === 'DRAFT' ? 'Publish' : 'Revert to draft'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="findepth:write:finance">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New MIS report</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Report code" value={misForm.reportCode} onChange={(e) => setMisForm({ ...misForm, reportCode: e.target.value })} />
                    <Input label="MIS period" value={misForm.period} onChange={(e) => setMisForm({ ...misForm, period: e.target.value })} />
                  </div>
                  <Textarea aria-label="MIS payload" rows={2} value={misForm.payload} onChange={(e) => setMisForm({ ...misForm, payload: e.target.value })} />
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'mis' || !misForm.reportCode.trim() || !misForm.period.trim()} onClick={() => void createMisReport()}>
                      Create MIS report
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>
        </Tabs>
      </Stack>
    </div>
  );
}
