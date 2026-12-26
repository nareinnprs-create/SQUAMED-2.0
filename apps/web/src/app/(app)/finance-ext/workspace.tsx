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

const FILING_TYPES = ['GST', 'TDS', 'TCS'];

interface GlLine {
  id: string;
  journalId: string | null;
  accountCode: string;
  debitInr: number;
  creditInr: number;
  narration: string | null;
  status: string;
  postedAt: string | null;
}

interface CostCenter {
  id: string;
  costCenterCode: string;
  name: string;
  department: string | null;
  status: string;
}

interface BudgetVariance {
  id: string;
  costCenterCode: string;
  period: string;
  budgetInr: number;
  actualInr: number;
  varianceInr: number;
  status: string;
  reviewedAt: string | null;
}

interface Depreciation {
  id: string;
  assetCode: string;
  period: string;
  openingInr: number;
  depreciationInr: number;
  closingInr: number;
  status: string;
  postedAt: string | null;
}

interface BankLine {
  id: string;
  bankAccount: string;
  txnDate: string;
  amountInr: number;
  referenceRef: string | null;
  matchStatus: string;
  matchedAt: string | null;
}

interface TaxFiling {
  id: string;
  filingType: string;
  period: string;
  taxInr: number;
  status: string;
  filedAt: string | null;
  referenceNo: string | null;
}

interface TdsReturn {
  id: string;
  quarter: string;
  deducteeCount: number;
  tdsInr: number;
  status: string;
  filedAt: string | null;
}

interface MisPack {
  id: string;
  period: string;
  packJson: string | null;
  status: string;
  publishedAt: string | null;
}

interface Summary {
  postedGlLines: number;
  activeCostCenters: number;
  openBudgetVariances: number;
  draftDepreciation: number;
  unmatchedBankLines: number;
  pendingTaxFilings: number;
  pendingTdsReturns: number;
  publishedMisPacks: number;
}

const emptyGlForm = { accountCode: '', debitInr: '', creditInr: '', narration: '' };
const emptyCostCenterForm = { costCenterCode: '', name: '', department: '' };
const emptyVarianceForm = { costCenterCode: '', period: '', budgetInr: '', actualInr: '' };
const emptyDepreciationForm = { assetCode: '', period: '', openingInr: '', depreciationInr: '' };
const emptyBankForm = { bankAccount: '', txnDate: '', amountInr: '', referenceRef: '' };
const emptyTaxForm = { filingType: 'GST', period: '', taxInr: '' };
const emptyTdsForm = { quarter: '', deducteeCount: '0', tdsInr: '' };
const emptyMisForm = { period: '', packJson: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['POSTED', 'ACTIVE', 'REVIEWED', 'ACCEPTED', 'MATCHED', 'FILED', 'PUBLISHED', 'REVISED'].includes(upper)) {
    return 'success';
  }
  if (['REVERSED', 'INACTIVE', 'FAILED'].includes(upper)) return 'critical';
  if (['PENDING', 'OPEN', 'DRAFT', 'UNMATCHED'].includes(upper)) return 'warning';
  return 'neutral';
}

export function FinanceExtWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('gl-lines');
  const [glLines, setGlLines] = useState<GlLine[]>([]);
  const [costCenters, setCostCenters] = useState<CostCenter[]>([]);
  const [variances, setVariances] = useState<BudgetVariance[]>([]);
  const [depreciation, setDepreciation] = useState<Depreciation[]>([]);
  const [bankLines, setBankLines] = useState<BankLine[]>([]);
  const [taxFilings, setTaxFilings] = useState<TaxFiling[]>([]);
  const [tdsReturns, setTdsReturns] = useState<TdsReturn[]>([]);
  const [misPacks, setMisPacks] = useState<MisPack[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [glForm, setGlForm] = useState(emptyGlForm);
  const [costCenterForm, setCostCenterForm] = useState(emptyCostCenterForm);
  const [varianceForm, setVarianceForm] = useState(emptyVarianceForm);
  const [depreciationForm, setDepreciationForm] = useState(emptyDepreciationForm);
  const [bankForm, setBankForm] = useState(emptyBankForm);
  const [taxForm, setTaxForm] = useState(emptyTaxForm);
  const [tdsForm, setTdsForm] = useState(emptyTdsForm);
  const [misForm, setMisForm] = useState(emptyMisForm);

  const load = useCallback(async () => {
    try {
      const [gl, cc, bv, dep, bank, tax, tds, mis, sum] = await Promise.all([
        apiFetch<GlLine[]>('/finance-ext/gl-lines').catch(() => [] as GlLine[]),
        apiFetch<CostCenter[]>('/finance-ext/cost-centers').catch(() => [] as CostCenter[]),
        apiFetch<BudgetVariance[]>('/finance-ext/budget-variances').catch(() => [] as BudgetVariance[]),
        apiFetch<Depreciation[]>('/finance-ext/depreciation').catch(() => [] as Depreciation[]),
        apiFetch<BankLine[]>('/finance-ext/bank-lines').catch(() => [] as BankLine[]),
        apiFetch<TaxFiling[]>('/finance-ext/tax-filings').catch(() => [] as TaxFiling[]),
        apiFetch<TdsReturn[]>('/finance-ext/tds-returns').catch(() => [] as TdsReturn[]),
        apiFetch<MisPack[]>('/finance-ext/mis-packs').catch(() => [] as MisPack[]),
        apiFetch<Summary>('/finance-ext/summary').catch(() => null),
      ]);
      setGlLines(Array.isArray(gl) ? gl : []);
      setCostCenters(Array.isArray(cc) ? cc : []);
      setVariances(Array.isArray(bv) ? bv : []);
      setDepreciation(Array.isArray(dep) ? dep : []);
      setBankLines(Array.isArray(bank) ? bank : []);
      setTaxFilings(Array.isArray(tax) ? tax : []);
      setTdsReturns(Array.isArray(tds) ? tds : []);
      setMisPacks(Array.isArray(mis) ? mis : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load finance extension workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['finext'], load);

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

  async function createGlLine() {
    const ok = await act('/finance-ext/gl-lines', 'gl', {
      accountCode: glForm.accountCode,
      debitInr: Number(glForm.debitInr || 0),
      creditInr: Number(glForm.creditInr || 0),
      narration: glForm.narration || null,
    });
    if (ok) {
      setGlForm(emptyGlForm);
      setNotice('GL line posted.');
    }
  }

  async function createCostCenter() {
    const ok = await act('/finance-ext/cost-centers', 'cc', {
      costCenterCode: costCenterForm.costCenterCode,
      name: costCenterForm.name,
      department: costCenterForm.department || null,
    });
    if (ok) {
      setCostCenterForm(emptyCostCenterForm);
      setNotice('Cost center created.');
    }
  }

  async function createVariance() {
    const ok = await act('/finance-ext/budget-variances', 'bv', {
      costCenterCode: varianceForm.costCenterCode,
      period: varianceForm.period,
      budgetInr: Number(varianceForm.budgetInr || 0),
      actualInr: Number(varianceForm.actualInr || 0),
    });
    if (ok) {
      setVarianceForm(emptyVarianceForm);
      setNotice('Budget variance created.');
    }
  }

  async function createDepreciation() {
    const ok = await act('/finance-ext/depreciation', 'dep', {
      assetCode: depreciationForm.assetCode,
      period: depreciationForm.period,
      openingInr: Number(depreciationForm.openingInr || 0),
      depreciationInr: Number(depreciationForm.depreciationInr || 0),
    });
    if (ok) {
      setDepreciationForm(emptyDepreciationForm);
      setNotice('Depreciation entry created.');
    }
  }

  async function createBankLine() {
    const ok = await act('/finance-ext/bank-lines', 'bank', {
      bankAccount: bankForm.bankAccount,
      txnDate: bankForm.txnDate,
      amountInr: Number(bankForm.amountInr || 0),
      referenceRef: bankForm.referenceRef || null,
    });
    if (ok) {
      setBankForm(emptyBankForm);
      setNotice('Bank line added.');
    }
  }

  async function createTaxFiling() {
    const ok = await act('/finance-ext/tax-filings', 'tax', {
      filingType: taxForm.filingType,
      period: taxForm.period,
      taxInr: Number(taxForm.taxInr || 0),
    });
    if (ok) {
      setTaxForm(emptyTaxForm);
      setNotice('Tax filing created.');
    }
  }

  async function createTdsReturn() {
    const ok = await act('/finance-ext/tds-returns', 'tds', {
      quarter: tdsForm.quarter,
      deducteeCount: Number(tdsForm.deducteeCount || 0),
      tdsInr: Number(tdsForm.tdsInr || 0),
    });
    if (ok) {
      setTdsForm(emptyTdsForm);
      setNotice('TDS return created.');
    }
  }

  async function createMisPack() {
    const ok = await act('/finance-ext/mis-packs', 'mis', {
      period: misForm.period,
      packJson: misForm.packJson || null,
    });
    if (ok) {
      setMisForm(emptyMisForm);
      setNotice('MIS pack created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Posted GL lines', value: String(summary.postedGlLines ?? 0) },
        { label: 'Active cost centers', value: String(summary.activeCostCenters ?? 0) },
        { label: 'Open budget variances', value: String(summary.openBudgetVariances ?? 0) },
        { label: 'Draft depreciation', value: String(summary.draftDepreciation ?? 0) },
        { label: 'Unmatched bank lines', value: String(summary.unmatchedBankLines ?? 0) },
        { label: 'Pending tax filings', value: String(summary.pendingTaxFilings ?? 0) },
        { label: 'Pending TDS returns', value: String(summary.pendingTdsReturns ?? 0) },
        { label: 'Published MIS packs', value: String(summary.publishedMisPacks ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Finance Extension & Tax')}
        description="Double-entry GL lines, cost centers, budget variance, depreciation, bank reconciliation, tax filings, TDS returns and MIS packs."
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
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 10 }}>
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
            <TabsTrigger value="gl-lines">GL lines</TabsTrigger>
            <TabsTrigger value="cost-centers">Cost centers</TabsTrigger>
            <TabsTrigger value="budget-variance">Budget variance</TabsTrigger>
            <TabsTrigger value="depreciation">Depreciation</TabsTrigger>
            <TabsTrigger value="bank-lines">Bank lines</TabsTrigger>
            <TabsTrigger value="tax-filings">Tax filings</TabsTrigger>
            <TabsTrigger value="tds-returns">TDS returns</TabsTrigger>
            <TabsTrigger value="mis-packs">MIS packs</TabsTrigger>
          </TabsList>

          <TabsContent value="gl-lines">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Account code</TableHead>
                      <TableHead>Debit (INR)</TableHead>
                      <TableHead>Credit (INR)</TableHead>
                      <TableHead>Narration</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Posted at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {glLines.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No GL lines posted.</TableCell>
                      </TableRow>
                    ) : null}
                    {glLines.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.accountCode}</TableCell>
                        <TableCell>{row.debitInr}</TableCell>
                        <TableCell>{row.creditInr}</TableCell>
                        <TableCell>{row.narration ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.postedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="finext:write:finance">
                            {row.status === 'POSTED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `gl-${row.id}`}
                                onClick={() => void act(`/finance-ext/gl-lines/${row.id}/status`, `gl-${row.id}`, { status: 'REVERSED' }, 'PATCH')}
                              >
                                Reverse
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                disabled={busy === `gl-${row.id}`}
                                onClick={() => void act(`/finance-ext/gl-lines/${row.id}/status`, `gl-${row.id}`, { status: 'POSTED' }, 'PATCH')}
                              >
                                Re-post
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="finext:write:finance">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Post GL line</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="GL account code" value={glForm.accountCode} onChange={(e) => setGlForm({ ...glForm, accountCode: e.target.value })} />
                      <Input label="GL debit (INR)" value={glForm.debitInr} onChange={(e) => setGlForm({ ...glForm, debitInr: e.target.value })} />
                      <Input label="GL credit (INR)" value={glForm.creditInr} onChange={(e) => setGlForm({ ...glForm, creditInr: e.target.value })} />
                      <Input label="GL narration" value={glForm.narration} onChange={(e) => setGlForm({ ...glForm, narration: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'gl' || !glForm.accountCode.trim() || (!glForm.debitInr.trim() && !glForm.creditInr.trim())}
                        onClick={() => void createGlLine()}
                      >
                        Post GL line
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="cost-centers">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Department</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {costCenters.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No cost centers defined.</TableCell>
                      </TableRow>
                    ) : null}
                    {costCenters.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.costCenterCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.department ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="finext:write:finance">
                            {row.status === 'ACTIVE' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `cc-${row.id}`}
                                onClick={() => void act(`/finance-ext/cost-centers/${row.id}/status`, `cc-${row.id}`, { status: 'INACTIVE' }, 'PATCH')}
                              >
                                Deactivate
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                disabled={busy === `cc-${row.id}`}
                                onClick={() => void act(`/finance-ext/cost-centers/${row.id}/status`, `cc-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                              >
                                Activate
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="finext:write:finance">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New cost center</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Cost center code" value={costCenterForm.costCenterCode} onChange={(e) => setCostCenterForm({ ...costCenterForm, costCenterCode: e.target.value })} />
                    <Input label="Cost center name" value={costCenterForm.name} onChange={(e) => setCostCenterForm({ ...costCenterForm, name: e.target.value })} />
                    <Input label="Cost center department" value={costCenterForm.department} onChange={(e) => setCostCenterForm({ ...costCenterForm, department: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'cc' || !costCenterForm.costCenterCode.trim() || !costCenterForm.name.trim()}
                      onClick={() => void createCostCenter()}
                    >
                      Create cost center
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="budget-variance">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Cost center</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Budget (INR)</TableHead>
                      <TableHead>Actual (INR)</TableHead>
                      <TableHead>Variance (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {variances.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No budget variances recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {variances.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.costCenterCode}</TableCell>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.budgetInr}</TableCell>
                        <TableCell>{row.actualInr}</TableCell>
                        <TableCell>{row.varianceInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="finext:write:finance">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `bv-${row.id}`}
                                  onClick={() => void act(`/finance-ext/budget-variances/${row.id}/status`, `bv-${row.id}`, { status: 'REVIEWED' }, 'PATCH')}
                                >
                                  Review
                                </Button>
                              ) : null}
                              {row.status !== 'ACCEPTED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `bv-${row.id}`}
                                  onClick={() => void act(`/finance-ext/budget-variances/${row.id}/status`, `bv-${row.id}`, { status: 'ACCEPTED' }, 'PATCH')}
                                >
                                  Accept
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

              <Can anyOf="finext:write:finance">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New budget variance</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Variance cost center" value={varianceForm.costCenterCode} onChange={(e) => setVarianceForm({ ...varianceForm, costCenterCode: e.target.value })} />
                    <Input label="Variance period" value={varianceForm.period} onChange={(e) => setVarianceForm({ ...varianceForm, period: e.target.value })} />
                    <Input label="Variance budget (INR)" value={varianceForm.budgetInr} onChange={(e) => setVarianceForm({ ...varianceForm, budgetInr: e.target.value })} />
                    <Input label="Variance actual (INR)" value={varianceForm.actualInr} onChange={(e) => setVarianceForm({ ...varianceForm, actualInr: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'bv' || !varianceForm.costCenterCode.trim() || !varianceForm.period.trim() || !varianceForm.budgetInr.trim()}
                      onClick={() => void createVariance()}
                    >
                      Create budget variance
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="depreciation">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Asset code</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Opening (INR)</TableHead>
                      <TableHead>Depreciation (INR)</TableHead>
                      <TableHead>Closing (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {depreciation.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No depreciation entries.</TableCell>
                      </TableRow>
                    ) : null}
                    {depreciation.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.assetCode}</TableCell>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.openingInr}</TableCell>
                        <TableCell>{row.depreciationInr}</TableCell>
                        <TableCell>{row.closingInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="finext:write:finance">
                            {row.status === 'DRAFT' ? (
                              <Button
                                size="sm"
                                disabled={busy === `dep-${row.id}`}
                                onClick={() => void act(`/finance-ext/depreciation/${row.id}/status`, `dep-${row.id}`, { status: 'POSTED' }, 'PATCH')}
                              >
                                Post
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="finext:write:finance">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New depreciation entry</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Depreciation asset code" value={depreciationForm.assetCode} onChange={(e) => setDepreciationForm({ ...depreciationForm, assetCode: e.target.value })} />
                    <Input label="Depreciation period" value={depreciationForm.period} onChange={(e) => setDepreciationForm({ ...depreciationForm, period: e.target.value })} />
                    <Input label="Depreciation opening (INR)" value={depreciationForm.openingInr} onChange={(e) => setDepreciationForm({ ...depreciationForm, openingInr: e.target.value })} />
                    <Input label="Depreciation amount (INR)" value={depreciationForm.depreciationInr} onChange={(e) => setDepreciationForm({ ...depreciationForm, depreciationInr: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'dep' || !depreciationForm.assetCode.trim() || !depreciationForm.period.trim() || !depreciationForm.openingInr.trim() || !depreciationForm.depreciationInr.trim()}
                      onClick={() => void createDepreciation()}
                    >
                      Create depreciation entry
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="bank-lines">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Bank account</TableHead>
                      <TableHead>Txn date</TableHead>
                      <TableHead>Amount (INR)</TableHead>
                      <TableHead>Reference</TableHead>
                      <TableHead>Match status</TableHead>
                      <TableHead>Matched at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {bankLines.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No bank statement lines.</TableCell>
                      </TableRow>
                    ) : null}
                    {bankLines.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.bankAccount}</TableCell>
                        <TableCell>{row.txnDate}</TableCell>
                        <TableCell>{row.amountInr}</TableCell>
                        <TableCell>{row.referenceRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.matchStatus)}>{row.matchStatus}</Badge>
                        </TableCell>
                        <TableCell>{row.matchedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="finext:write:finance">
                            {row.matchStatus === 'UNMATCHED' ? (
                              <Button
                                size="sm"
                                disabled={busy === `bank-${row.id}`}
                                onClick={() => void act(`/finance-ext/bank-lines/${row.id}/status`, `bank-${row.id}`, { status: 'MATCHED' }, 'PATCH')}
                              >
                                Match
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `bank-${row.id}`}
                                onClick={() => void act(`/finance-ext/bank-lines/${row.id}/status`, `bank-${row.id}`, { status: 'UNMATCHED' }, 'PATCH')}
                              >
                                Unmatch
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="finext:write:finance">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add bank line</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Bank account" value={bankForm.bankAccount} onChange={(e) => setBankForm({ ...bankForm, bankAccount: e.target.value })} />
                    <Input label="Bank txn date" type="date" value={bankForm.txnDate} onChange={(e) => setBankForm({ ...bankForm, txnDate: e.target.value })} />
                    <Input label="Bank amount (INR)" value={bankForm.amountInr} onChange={(e) => setBankForm({ ...bankForm, amountInr: e.target.value })} />
                    <Input label="Bank reference" value={bankForm.referenceRef} onChange={(e) => setBankForm({ ...bankForm, referenceRef: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'bank' || !bankForm.bankAccount.trim() || !bankForm.txnDate || !bankForm.amountInr.trim()}
                      onClick={() => void createBankLine()}
                    >
                      Add bank line
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="tax-filings">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Filing type</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Tax (INR)</TableHead>
                      <TableHead>Reference no</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Filed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {taxFilings.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No tax filings.</TableCell>
                      </TableRow>
                    ) : null}
                    {taxFilings.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.filingType}</TableCell>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.taxInr}</TableCell>
                        <TableCell>{row.referenceNo ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.filedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="finext:manage:tax">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'FILED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `tax-${row.id}`}
                                  onClick={() => void act(`/finance-ext/tax-filings/${row.id}/status`, `tax-${row.id}`, { status: 'FILED' }, 'PATCH')}
                                >
                                  Mark filed
                                </Button>
                              ) : null}
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `tax-${row.id}`}
                                  onClick={() => void act(`/finance-ext/tax-filings/${row.id}/status`, `tax-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                >
                                  Mark failed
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

              <Can anyOf="finext:manage:tax">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New tax filing</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Select label="Tax filing type" value={taxForm.filingType} onChange={(e) => setTaxForm({ ...taxForm, filingType: e.target.value })}>
                      {FILING_TYPES.map((ft) => (
                        <option key={ft} value={ft}>
                          {ft}
                        </option>
                      ))}
                    </Select>
                    <Input label="Tax filing period" value={taxForm.period} onChange={(e) => setTaxForm({ ...taxForm, period: e.target.value })} />
                    <Input label="Tax amount (INR)" value={taxForm.taxInr} onChange={(e) => setTaxForm({ ...taxForm, taxInr: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'tax' || !taxForm.period.trim() || !taxForm.taxInr.trim()}
                      onClick={() => void createTaxFiling()}
                    >
                      Create tax filing
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="tds-returns">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Quarter</TableHead>
                      <TableHead>Deductees</TableHead>
                      <TableHead>TDS (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Filed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {tdsReturns.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No TDS returns.</TableCell>
                      </TableRow>
                    ) : null}
                    {tdsReturns.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.quarter}</TableCell>
                        <TableCell>{row.deducteeCount}</TableCell>
                        <TableCell>{row.tdsInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.filedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="finext:manage:tax">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `tds-${row.id}`}
                                  onClick={() => void act(`/finance-ext/tds-returns/${row.id}/status`, `tds-${row.id}`, { status: 'FILED' }, 'PATCH')}
                                >
                                  File return
                                </Button>
                              ) : null}
                              {row.status === 'FILED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `tds-${row.id}`}
                                  onClick={() => void act(`/finance-ext/tds-returns/${row.id}/status`, `tds-${row.id}`, { status: 'REVISED' }, 'PATCH')}
                                >
                                  Revise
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

              <Can anyOf="finext:manage:tax">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New TDS return</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="TDS quarter" value={tdsForm.quarter} onChange={(e) => setTdsForm({ ...tdsForm, quarter: e.target.value })} />
                    <Input label="TDS deductee count" value={tdsForm.deducteeCount} onChange={(e) => setTdsForm({ ...tdsForm, deducteeCount: e.target.value })} />
                    <Input label="TDS amount (INR)" value={tdsForm.tdsInr} onChange={(e) => setTdsForm({ ...tdsForm, tdsInr: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'tds' || !tdsForm.quarter.trim() || !tdsForm.tdsInr.trim()}
                      onClick={() => void createTdsReturn()}
                    >
                      Create TDS return
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="mis-packs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Period</TableHead>
                      <TableHead>Pack JSON</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Published at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {misPacks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No MIS packs.</TableCell>
                      </TableRow>
                    ) : null}
                    {misPacks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.packJson ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.publishedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="finext:write:finance">
                            {row.status === 'DRAFT' ? (
                              <Button
                                size="sm"
                                disabled={busy === `mis-${row.id}`}
                                onClick={() => void act(`/finance-ext/mis-packs/${row.id}/status`, `mis-${row.id}`, { status: 'PUBLISHED' }, 'PATCH')}
                              >
                                Publish
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="finext:write:finance">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New MIS pack</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <Input label="MIS period" value={misForm.period} onChange={(e) => setMisForm({ ...misForm, period: e.target.value })} />
                    <Textarea
                      aria-label="MIS pack JSON"
                      rows={3}
                      value={misForm.packJson}
                      onChange={(e) => setMisForm({ ...misForm, packJson: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'mis' || !misForm.period.trim()} onClick={() => void createMisPack()}>
                        Create MIS pack
                      </Button>
                    </div>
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
