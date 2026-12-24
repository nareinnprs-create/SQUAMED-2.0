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
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { formatIndianDateTime, formatInr, localDate } from '@/lib/format-inr';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
type Row = Record<string, unknown>;

const TABS = ['Reconciliation', 'Waivers', 'Leakage alerts', 'Scheme deductions'];
const WAIVER_CATEGORIES = ['CHARITY', 'INDIGENT', 'SCHEME', 'GOODWILL', 'OTHER'];
const DEDUCTION_TYPES = ['TPA_DEDUCTION', 'SCHEME_CEILING', 'PACKAGE_EXCESS', 'DISALLOWANCE'];

const asArray = <T,>(value: unknown): T[] => (Array.isArray(value) ? (value as T[]) : []);

interface Summary {
  businessDate?: string;
  reconciliationStatus?: string;
  billedTotalInr?: number;
  collectedTotalInr?: number;
  stockConsumedValueInr?: number;
  varianceInr?: number;
  stockBillVarianceInr?: number;
  cashVarianceInr?: number;
  openWaiverCount?: number;
  openWaiverAmountInr?: number;
  openLeakageCount?: number;
  openLeakageBySeverity?: Record<string, number>;
  openLeakageAmountInr?: number;
  schemeDeductionTotalInr?: number;
}

interface Reconciliation {
  id: string | null;
  businessDate?: string;
  status: string;
  billedTotalInr?: number;
  collectedTotalInr?: number;
  stockConsumedValueInr?: number;
  varianceInr?: number;
  stockBillVarianceInr?: number;
  cashVarianceInr?: number;
  openedAt?: string | null;
  closedAt?: string | null;
  notes?: string | null;
}

interface WaiverRow {
  id: string;
  patientId: string;
  invoiceId?: string | null;
  amountInr: number;
  reasonCategory: string;
  reason: string;
  status: string;
  requestedAt?: string | null;
  approvalNotes?: string | null;
}

interface LeakageRow {
  id: string;
  alertType: string;
  severity: string;
  referenceType: string;
  referenceId?: string | null;
  patientId?: string | null;
  amountInr: number;
  status: string;
  detail?: string | null;
  detectedAt?: string | null;
  notes?: string | null;
}

interface DeductionRow {
  id: string;
  invoiceId: string;
  schemeCode: string;
  deductionType: string;
  amountInr: number;
  reason?: string | null;
  status: string;
  recordedAt?: string | null;
  notes?: string | null;
}

function statusTone(status: string): BadgeVariant {
  if (status === 'CLOSED' || status === 'APPROVED' || status === 'RESOLVED' || status === 'ADJUSTED') return 'success';
  if (status === 'CLOSED_WITH_VARIANCE' || status === 'PENDING' || status === 'ACKNOWLEDGED') return 'warning';
  if (status === 'REJECTED' || status === 'IGNORED') return 'neutral';
  if (status === 'OPEN' || status === 'RECORDED' || status === 'DRAFT') return 'information';
  return 'neutral';
}

function severityTone(severity: string): BadgeVariant {
  if (severity === 'HIGH') return 'critical';
  if (severity === 'MEDIUM') return 'warning';
  return 'neutral';
}

function SummaryCard({ label, value, hint }: { label: string; value: string; hint?: string }) {
  return (
    <div
      style={{
        border: '1px solid var(--sq-border)',
        borderRadius: 8,
        padding: '10px 14px',
        minWidth: 140,
        flex: '1 1 140px',
        background: 'var(--sq-surface)',
      }}
    >
      <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{label}</div>
      <div style={{ fontSize: 20, fontWeight: 700 }}>{value}</div>
      {hint ? <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{hint}</div> : null}
    </div>
  );
}

export function RevenueIntegrityWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState('Reconciliation');
  const [businessDate, setBusinessDate] = useState(() => localDate(new Date()));
  const [summary, setSummary] = useState<Summary | null>(null);
  const [reconciliation, setReconciliation] = useState<Reconciliation | null>(null);
  const [waivers, setWaivers] = useState<WaiverRow[]>([]);
  const [leakage, setLeakage] = useState<LeakageRow[]>([]);
  const [deductions, setDeductions] = useState<DeductionRow[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [closeNotes, setCloseNotes] = useState('');

  const [waiverForm, setWaiverForm] = useState({
    patientId: '',
    invoiceId: '',
    amountInr: '',
    reasonCategory: 'CHARITY',
    reason: '',
  });
  const [deductionForm, setDeductionForm] = useState({
    invoiceId: '',
    schemeCode: '',
    deductionType: 'TPA_DEDUCTION',
    amountInr: '',
    reason: '',
  });

  const load = useCallback(async () => {
    try {
      const [summaryRow, reconciliationRow, waiverRows, leakageRows, deductionRows] = await Promise.all([
        apiFetch<Summary>(`/revenue-integrity/summary?businessDate=${encodeURIComponent(businessDate)}`).catch(() => null),
        apiFetch<Reconciliation>(`/revenue-integrity/reconciliation?businessDate=${encodeURIComponent(businessDate)}`).catch(() => null),
        apiFetch<WaiverRow[]>('/revenue-integrity/waivers').catch(() => [] as WaiverRow[]),
        apiFetch<LeakageRow[]>('/revenue-integrity/leakage').catch(() => [] as LeakageRow[]),
        apiFetch<DeductionRow[]>('/revenue-integrity/deductions').catch(() => [] as DeductionRow[]),
      ]);
      setSummary(summaryRow && typeof summaryRow === 'object' ? (summaryRow as Summary) : null);
      setReconciliation(reconciliationRow && typeof reconciliationRow === 'object' ? (reconciliationRow as Reconciliation) : null);
      setWaivers(asArray<WaiverRow>(waiverRows));
      setLeakage(asArray<LeakageRow>(leakageRows));
      setDeductions(asArray<DeductionRow>(deductionRows));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load revenue integrity');
    }
  }, [apiFetch, businessDate]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['revenue', 'billing', 'pharmacy'], load);

  async function run(path: string, body: unknown, done: string, method = 'POST') {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<Row>(path, { method, body: JSON.stringify(body) });
      setNotice(done);
      await load();
      return result;
    } catch (e) {
      setError(e instanceof Error ? e.message : done);
      return null;
    } finally {
      setBusy(false);
    }
  }

  async function openDay() {
    await run('/revenue-integrity/reconciliation/open', { businessDate }, `Reconciliation opened for ${businessDate}`);
  }

  async function closeDay() {
    if (!reconciliation?.id) return;
    const result = await run(
      `/revenue-integrity/reconciliation/${encodeURIComponent(reconciliation.id)}/close`,
      { notes: closeNotes.trim() || undefined },
      'Reconciliation closed',
    );
    if (result) setCloseNotes('');
  }

  async function createWaiver() {
    if (!waiverForm.patientId.trim() || !(Number(waiverForm.amountInr) > 0) || !waiverForm.reason.trim()) return;
    const result = await run(
      '/revenue-integrity/waivers',
      {
        patientId: waiverForm.patientId.trim(),
        invoiceId: waiverForm.invoiceId.trim() || undefined,
        amountInr: Number(waiverForm.amountInr),
        reasonCategory: waiverForm.reasonCategory,
        reason: waiverForm.reason.trim(),
      },
      'Waiver request created',
    );
    if (result) {
      setWaiverForm({ patientId: '', invoiceId: '', amountInr: '', reasonCategory: 'CHARITY', reason: '' });
    }
  }

  async function decideWaiver(id: string, approve: boolean) {
    await run(
      `/revenue-integrity/waivers/${encodeURIComponent(id)}/${approve ? 'approve' : 'reject'}`,
      {},
      approve ? 'Waiver approved' : 'Waiver rejected',
    );
  }

  async function scanLeakage() {
    const result = await run('/revenue-integrity/leakage/scan', {}, 'Leakage scan complete');
    if (result && typeof result.createdCount === 'number') {
      setNotice(`Leakage scan complete: ${result.createdCount} new alert(s)`);
    }
  }

  async function updateLeakage(id: string, status: string) {
    await run(`/revenue-integrity/leakage/${encodeURIComponent(id)}/status`, { status }, `Alert marked ${status}`, 'PATCH');
  }

  async function createDeduction() {
    if (!deductionForm.invoiceId.trim() || !deductionForm.schemeCode.trim() || !(Number(deductionForm.amountInr) > 0)) return;
    const result = await run(
      '/revenue-integrity/deductions',
      {
        invoiceId: deductionForm.invoiceId.trim(),
        schemeCode: deductionForm.schemeCode.trim(),
        deductionType: deductionForm.deductionType,
        amountInr: Number(deductionForm.amountInr),
        reason: deductionForm.reason.trim() || undefined,
      },
      'Scheme deduction recorded',
    );
    if (result) {
      setDeductionForm({ invoiceId: '', schemeCode: '', deductionType: 'TPA_DEDUCTION', amountInr: '', reason: '' });
    }
  }

  async function adjustDeduction(id: string) {
    await run(`/revenue-integrity/deductions/${encodeURIComponent(id)}/adjust`, {}, 'Deduction adjusted', 'PATCH');
  }

  const severityCounts = summary?.openLeakageBySeverity ?? {};

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Revenue integrity & reconciliation')}
        description={t('Daily cash/bill/stock reconciliation, waiver approvals, leakage alerts and scheme deductions.')}
        actions={
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
            <div style={{ width: 160 }}>
              <Input
                label={t('Business date')}
                type="date"
                value={businessDate}
                onChange={(e) => setBusinessDate(e.target.value)}
              />
            </div>
            <Button variant="outline" loading={busy} onClick={() => void load()}>
              {t('Refresh')}
            </Button>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
          <SummaryCard label={t('Billed')} value={formatInr(summary?.billedTotalInr ?? 0)} />
          <SummaryCard label={t('Collected')} value={formatInr(summary?.collectedTotalInr ?? 0)} />
          <SummaryCard label={t('Stock consumed')} value={formatInr(summary?.stockConsumedValueInr ?? 0)} />
          <SummaryCard label={t('Variance')} value={formatInr(summary?.varianceInr ?? 0)} />
          <SummaryCard
            label={t('Open waivers')}
            value={String(summary?.openWaiverCount ?? 0)}
            hint={formatInr(summary?.openWaiverAmountInr ?? 0)}
          />
          <SummaryCard
            label={t('Open leakage alerts')}
            value={String(summary?.openLeakageCount ?? 0)}
            hint={`High ${severityCounts.HIGH ?? 0} / Med ${severityCounts.MEDIUM ?? 0} / Low ${severityCounts.LOW ?? 0}`}
          />
          <SummaryCard label={t('Scheme deductions')} value={formatInr(summary?.schemeDeductionTotalInr ?? 0)} />
        </div>

        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          {TABS.map((entry) => (
            <Button key={entry} size="sm" variant={tab === entry ? 'primary' : 'outline'} onClick={() => setTab(entry)}>
              {t(entry)}
            </Button>
          ))}
        </div>

        {tab === 'Reconciliation' ? (
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Daily reconciliation — {businessDate}</h2>
            {reconciliation ? (
              <Stack gap={10}>
                <div style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
                  <Badge variant={statusTone(reconciliation.status)}>{reconciliation.status}</Badge>
                  <span style={{ fontSize: 13 }}>
                    Billed {formatInr(reconciliation.billedTotalInr ?? 0)} · Collected {formatInr(reconciliation.collectedTotalInr ?? 0)} · Stock{' '}
                    {formatInr(reconciliation.stockConsumedValueInr ?? 0)}
                  </span>
                </div>
                <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', fontSize: 13 }}>
                  <span>Billed–collected variance: {formatInr(reconciliation.varianceInr ?? 0)}</span>
                  <span>Stock–bill variance: {formatInr(reconciliation.stockBillVarianceInr ?? 0)}</span>
                  <span>Cash variance: {formatInr(reconciliation.cashVarianceInr ?? 0)}</span>
                </div>
                {reconciliation.openedAt ? (
                  <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                    Opened {formatIndianDateTime(reconciliation.openedAt)}
                    {reconciliation.closedAt ? ` · Closed ${formatIndianDateTime(reconciliation.closedAt)}` : ''}
                  </span>
                ) : null}
                {reconciliation.notes ? <span style={{ fontSize: 13 }}>Notes: {reconciliation.notes}</span> : null}
                {reconciliation.status === 'DRAFT' || !reconciliation.id ? (
                  <div>
                    <Can anyOf="revenue:write:reconciliation">
                      <Button loading={busy} onClick={() => void openDay()}>
                        Open day
                      </Button>
                    </Can>
                  </div>
                ) : null}
                {reconciliation.status === 'OPEN' && reconciliation.id ? (
                  <Can anyOf="revenue:write:reconciliation">
                    <Stack direction="row" gap={8} align="flex-end" wrap>
                      <div style={{ flex: 1, minWidth: 220 }}>
                        <Input
                          label={t('Close notes')}
                          value={closeNotes}
                          onChange={(e) => setCloseNotes(e.target.value)}
                          placeholder="Variance explanation (optional)"
                        />
                      </div>
                      <Button loading={busy} onClick={() => void closeDay()}>
                        Close day
                      </Button>
                    </Stack>
                  </Can>
                ) : null}
              </Stack>
            ) : (
              <StatusIndicator tone="information" label="Loading reconciliation..." />
            )}
          </ContentPanel>
        ) : null}

        {tab === 'Waivers' ? (
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Waiver requests</h2>
            <Table>
              <TableHead>
                <TableRow>
                  <TableHeader>Patient</TableHeader>
                  <TableHeader>Invoice</TableHeader>
                  <TableHeader>Category</TableHeader>
                  <TableHeader>Amount</TableHeader>
                  <TableHeader>Reason</TableHeader>
                  <TableHeader>Status</TableHeader>
                  <TableHeader>Actions</TableHeader>
                </TableRow>
              </TableHead>
              <TableBody>
                {waivers.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={7}>No waiver requests.</TableCell>
                  </TableRow>
                ) : (
                  waivers.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId}</TableCell>
                      <TableCell>{row.invoiceId ?? '—'}</TableCell>
                      <TableCell>{row.reasonCategory}</TableCell>
                      <TableCell>{formatInr(row.amountInr)}</TableCell>
                      <TableCell>{row.reason}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        {row.status === 'PENDING' ? (
                          <Can anyOf="revenue:approve:waiver">
                            <Stack direction="row" gap={6}>
                              <Button size="sm" loading={busy} onClick={() => void decideWaiver(row.id, true)}>
                                Approve
                              </Button>
                              <Button size="sm" variant="outline" loading={busy} onClick={() => void decideWaiver(row.id, false)}>
                                Reject
                              </Button>
                            </Stack>
                          </Can>
                        ) : (
                          <span style={{ fontSize: 12 }}>{row.approvalNotes ?? '—'}</span>
                        )}
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
            <Can anyOf="revenue:write:reconciliation">
              <div style={{ marginTop: 14 }}>
                <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>New waiver request</h3>
                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <div style={{ width: 220 }}>
                    <Input
                      label={t('Patient ID')}
                      value={waiverForm.patientId}
                      onChange={(e) => setWaiverForm({ ...waiverForm, patientId: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 220 }}>
                    <Input
                      label={t('Invoice ID (optional)')}
                      value={waiverForm.invoiceId}
                      onChange={(e) => setWaiverForm({ ...waiverForm, invoiceId: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 140 }}>
                    <Input
                      label={t('Waiver amount (₹)')}
                      type="number"
                      min={0}
                      value={waiverForm.amountInr}
                      onChange={(e) => setWaiverForm({ ...waiverForm, amountInr: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 150 }}>
                    <Select
                      label={t('Reason category')}
                      value={waiverForm.reasonCategory}
                      onChange={(e) => setWaiverForm({ ...waiverForm, reasonCategory: e.target.value })}
                    >
                      {WAIVER_CATEGORIES.map((c) => (
                        <option key={c} value={c}>
                          {c}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ flex: 1, minWidth: 200 }}>
                    <Input
                      label={t('Waiver reason')}
                      value={waiverForm.reason}
                      onChange={(e) => setWaiverForm({ ...waiverForm, reason: e.target.value })}
                    />
                  </div>
                  <Button
                    loading={busy}
                    disabled={
                      !waiverForm.patientId.trim() || !(Number(waiverForm.amountInr) > 0) || !waiverForm.reason.trim()
                    }
                    onClick={() => void createWaiver()}
                  >
                    Create waiver
                  </Button>
                </Stack>
              </div>
            </Can>
          </ContentPanel>
        ) : null}

        {tab === 'Leakage alerts' ? (
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>Revenue leakage alerts</h2>
              <Can anyOf="revenue:write:reconciliation">
                <Button loading={busy} onClick={() => void scanLeakage()}>
                  Scan for leakage
                </Button>
              </Can>
            </div>
            <Table>
              <TableHead>
                <TableRow>
                  <TableHeader>Type</TableHeader>
                  <TableHeader>Severity</TableHeader>
                  <TableHeader>Reference</TableHeader>
                  <TableHeader>Amount</TableHeader>
                  <TableHeader>Detail</TableHeader>
                  <TableHeader>Status</TableHeader>
                  <TableHeader>Actions</TableHeader>
                </TableRow>
              </TableHead>
              <TableBody>
                {leakage.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={7}>No leakage alerts. Run a scan.</TableCell>
                  </TableRow>
                ) : (
                  leakage.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.alertType}</TableCell>
                      <TableCell>
                        <Badge variant={severityTone(row.severity)}>{row.severity}</Badge>
                      </TableCell>
                      <TableCell>
                        {row.referenceType} {row.referenceId ? `· ${row.referenceId}` : ''}
                      </TableCell>
                      <TableCell>{formatInr(row.amountInr)}</TableCell>
                      <TableCell>{row.detail ?? '—'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="revenue:write:reconciliation">
                          <Stack direction="row" gap={6}>
                            {row.status === 'OPEN' ? (
                              <Button size="sm" variant="outline" loading={busy} onClick={() => void updateLeakage(row.id, 'ACKNOWLEDGED')}>
                                Acknowledge
                              </Button>
                            ) : null}
                            {row.status === 'OPEN' || row.status === 'ACKNOWLEDGED' ? (
                              <>
                                <Button size="sm" loading={busy} onClick={() => void updateLeakage(row.id, 'RESOLVED')}>
                                  Resolve
                                </Button>
                                <Button size="sm" variant="outline" loading={busy} onClick={() => void updateLeakage(row.id, 'IGNORED')}>
                                  Ignore
                                </Button>
                              </>
                            ) : null}
                          </Stack>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        ) : null}

        {tab === 'Scheme deductions' ? (
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Scheme &amp; TPA deductions</h2>
            <Table>
              <TableHead>
                <TableRow>
                  <TableHeader>Invoice</TableHeader>
                  <TableHeader>Scheme</TableHeader>
                  <TableHeader>Type</TableHeader>
                  <TableHeader>Amount</TableHeader>
                  <TableHeader>Reason</TableHeader>
                  <TableHeader>Status</TableHeader>
                  <TableHeader>Actions</TableHeader>
                </TableRow>
              </TableHead>
              <TableBody>
                {deductions.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={7}>No scheme deductions recorded.</TableCell>
                  </TableRow>
                ) : (
                  deductions.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.invoiceId}</TableCell>
                      <TableCell>{row.schemeCode}</TableCell>
                      <TableCell>{row.deductionType}</TableCell>
                      <TableCell>{formatInr(row.amountInr)}</TableCell>
                      <TableCell>{row.reason ?? '—'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        {row.status === 'RECORDED' ? (
                          <Can anyOf="revenue:write:reconciliation">
                            <Button size="sm" variant="outline" loading={busy} onClick={() => void adjustDeduction(row.id)}>
                              Adjust
                            </Button>
                          </Can>
                        ) : (
                          <span style={{ fontSize: 12 }}>{row.notes ?? '—'}</span>
                        )}
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
            <Can anyOf="revenue:write:reconciliation">
              <div style={{ marginTop: 14 }}>
                <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Record scheme deduction</h3>
                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <div style={{ width: 220 }}>
                    <Input
                      label={t('Deduction invoice ID')}
                      value={deductionForm.invoiceId}
                      onChange={(e) => setDeductionForm({ ...deductionForm, invoiceId: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 160 }}>
                    <Input
                      label={t('Scheme code')}
                      value={deductionForm.schemeCode}
                      onChange={(e) => setDeductionForm({ ...deductionForm, schemeCode: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 170 }}>
                    <Select
                      label={t('Deduction type')}
                      value={deductionForm.deductionType}
                      onChange={(e) => setDeductionForm({ ...deductionForm, deductionType: e.target.value })}
                    >
                      {DEDUCTION_TYPES.map((c) => (
                        <option key={c} value={c}>
                          {c}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 150 }}>
                    <Input
                      label={t('Deduction amount (₹)')}
                      type="number"
                      min={0}
                      value={deductionForm.amountInr}
                      onChange={(e) => setDeductionForm({ ...deductionForm, amountInr: e.target.value })}
                    />
                  </div>
                  <div style={{ flex: 1, minWidth: 200 }}>
                    <Input
                      label={t('Deduction reason')}
                      value={deductionForm.reason}
                      onChange={(e) => setDeductionForm({ ...deductionForm, reason: e.target.value })}
                    />
                  </div>
                  <Button
                    loading={busy}
                    disabled={
                      !deductionForm.invoiceId.trim() ||
                      !deductionForm.schemeCode.trim() ||
                      !(Number(deductionForm.amountInr) > 0)
                    }
                    onClick={() => void createDeduction()}
                  >
                    Record deduction
                  </Button>
                </Stack>
              </div>
            </Can>
          </ContentPanel>
        ) : null}
      </Stack>
    </div>
  );
}
