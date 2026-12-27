'use client';

import { useCallback, useEffect, useState } from 'react';
import {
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
import { SplitPaymentPanel } from '@/components/ux/split-payment-panel';
import { formatInr } from '@/lib/format-inr';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { EntityField, PatientContextBanner, PatientField, StatusBadge, type StatusVariant } from '../frontdesk/journey-ui';

const REFUND_TYPES = ['REFUND', 'WAIVER', 'DISCOUNT'];
const PRINT_TYPES = ['INVOICE', 'RECEIPT', 'ESTIMATE'];

interface Bill {
  id: string;
  patientId: string | null;
  visitRef: string | null;
  grossInr: number;
  discountInr: number;
  netInr: number;
  status: string;
}

interface SplitPayment {
  id: string;
  billId: string | null;
  cashInr: number;
  upiInr: number;
  cardInr: number;
  totalPaidInr: number;
  receiptRef: string | null;
  status: string;
  paidAt: string | null;
}

interface Estimate {
  id: string;
  patientId: string | null;
  packageName: string | null;
  estimatedInr: number;
  status: string;
  validUntil: string | null;
}

interface RefundWaiver {
  id: string;
  billId: string | null;
  patientId: string | null;
  requestType: string;
  amountInr: number;
  reason: string | null;
  status: string;
  approvedBy: string | null;
  approvedAt: string | null;
}

interface CashHandover {
  id: string;
  cashierName: string;
  shiftCode: string;
  expectedCashInr: number;
  countedCashInr: number | null;
  varianceInr: number | null;
  status: string;
  closedAt: string | null;
}

interface CounterPrint {
  id: string;
  billId: string | null;
  printType: string;
  status: string;
  printedAt: string | null;
}

interface Summary {
  openBills: number;
  paidBills: number;
  completedSplitPayments: number;
  collectedInr: number;
  issuedEstimates: number;
  pendingRefundWaivers: number;
  openCashHandovers: number;
  cashVarianceHandovers: number;
  queuedPrints: number;
}

const emptyBillForm = { patientId: '', visitRef: '', grossInr: '', discountInr: '' };
const emptyEstimateForm = { patientId: '', packageName: '', estimatedInr: '', validUntil: '' };
const emptyRefundForm = { billId: '', patientId: '', requestType: 'REFUND', amountInr: '', reason: '' };
const emptyHandoverForm = { cashierName: '', shiftCode: '', expectedCashInr: '', countedCashInr: '' };
const emptyPrintForm = { billId: '', printType: 'INVOICE' };

function statusTone(status: string): StatusVariant {
  const upper = status.toUpperCase();
  if (['PAID', 'COMPLETED', 'ACCEPTED', 'APPROVED', 'CLOSED', 'PRINTED'].includes(upper)) return 'success';
  if (['CANCELLED', 'FAILED', 'EXPIRED', 'REJECTED', 'VARIANCE'].includes(upper)) return 'critical';
  if (['OPEN', 'REQUESTED', 'ISSUED', 'QUEUED'].includes(upper)) return 'warning';
  return 'neutral';
}

function shortId(value: string | null | undefined): string {
  return value ? value.slice(0, 8) : '-';
}

export function BillingCounterWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('bills');
  const [bills, setBills] = useState<Bill[]>([]);
  const [splitPayments, setSplitPayments] = useState<SplitPayment[]>([]);
  const [estimates, setEstimates] = useState<Estimate[]>([]);
  const [refunds, setRefunds] = useState<RefundWaiver[]>([]);
  const [handovers, setHandovers] = useState<CashHandover[]>([]);
  const [prints, setPrints] = useState<CounterPrint[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [splitError, setSplitError] = useState<string | null>(null);
  const [splitNotice, setSplitNotice] = useState<string | null>(null);

  const [billForm, setBillForm] = useState(emptyBillForm);
  const [estimateForm, setEstimateForm] = useState(emptyEstimateForm);
  const [refundForm, setRefundForm] = useState(emptyRefundForm);
  const [handoverForm, setHandoverForm] = useState(emptyHandoverForm);
  const [printForm, setPrintForm] = useState(emptyPrintForm);
  const [selectedBillId, setSelectedBillId] = useState('');
  const [approverId, setApproverId] = useState('');
  const [countedDraft, setCountedDraft] = useState<Record<string, string>>({});

  const load = useCallback(async () => {
    try {
      const [bl, sp, es, rf, ho, pr, sum] = await Promise.all([
        apiFetch<Bill[]>('/billing-counter/bills').catch(() => [] as Bill[]),
        apiFetch<SplitPayment[]>('/billing-counter/split-payments').catch(() => [] as SplitPayment[]),
        apiFetch<Estimate[]>('/billing-counter/estimates').catch(() => [] as Estimate[]),
        apiFetch<RefundWaiver[]>('/billing-counter/refund-waivers').catch(() => [] as RefundWaiver[]),
        apiFetch<CashHandover[]>('/billing-counter/cash-handovers').catch(() => [] as CashHandover[]),
        apiFetch<CounterPrint[]>('/billing-counter/prints').catch(() => [] as CounterPrint[]),
        apiFetch<Summary>('/billing-counter/summary').catch(() => null),
      ]);
      setBills(Array.isArray(bl) ? bl : []);
      setSplitPayments(Array.isArray(sp) ? sp : []);
      setEstimates(Array.isArray(es) ? es : []);
      setRefunds(Array.isArray(rf) ? rf : []);
      setHandovers(Array.isArray(ho) ? ho : []);
      setPrints(Array.isArray(pr) ? pr : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load billing counter workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['billingcounter'], load);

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

  async function createBill() {
    const ok = await act('/billing-counter/bills', 'bill', {
      patientId: billForm.patientId.trim() || null,
      visitRef: billForm.visitRef || null,
      grossInr: Number(billForm.grossInr),
      discountInr: Number(billForm.discountInr || 0),
    });
    if (ok) {
      setBillForm(emptyBillForm);
      setNotice('Counter bill created.');
    }
  }

  async function createEstimate() {
    const ok = await act('/billing-counter/estimates', 'estimate', {
      patientId: estimateForm.patientId.trim() || null,
      packageName: estimateForm.packageName || null,
      estimatedInr: Number(estimateForm.estimatedInr),
      validUntil: estimateForm.validUntil || null,
    });
    if (ok) {
      setEstimateForm(emptyEstimateForm);
      setNotice('Estimate issued.');
    }
  }

  async function createRefundWaiver() {
    const ok = await act('/billing-counter/refund-waivers', 'refund', {
      billId: refundForm.billId.trim() || null,
      patientId: refundForm.patientId.trim() || null,
      requestType: refundForm.requestType,
      amountInr: Number(refundForm.amountInr),
      reason: refundForm.reason || null,
    });
    if (ok) {
      setRefundForm(emptyRefundForm);
      setNotice('Refund/waiver request submitted.');
    }
  }

  async function createHandover() {
    const ok = await act('/billing-counter/cash-handovers', 'handover', {
      cashierName: handoverForm.cashierName,
      shiftCode: handoverForm.shiftCode,
      expectedCashInr: Number(handoverForm.expectedCashInr),
      countedCashInr: handoverForm.countedCashInr.trim() ? Number(handoverForm.countedCashInr) : null,
    });
    if (ok) {
      setHandoverForm(emptyHandoverForm);
      setNotice('Cash handover opened.');
    }
  }

  async function createPrint() {
    const ok = await act('/billing-counter/prints', 'print', {
      billId: printForm.billId.trim() || null,
      printType: printForm.printType,
    });
    if (ok) {
      setPrintForm(emptyPrintForm);
      setNotice('Print job queued.');
    }
  }

  async function submitSplitPayment(draft: {
    billId: string | null;
    cashInr: number;
    upiInr: number;
    cardInr: number;
  }) {
    setBusy('split');
    setSplitError(null);
    setSplitNotice(null);
    try {
      const result = await apiFetch<SplitPayment>('/billing-counter/split-payments', {
        method: 'POST',
        body: JSON.stringify({
          billId: draft.billId,
          cashInr: draft.cashInr,
          upiInr: draft.upiInr,
          cardInr: draft.cardInr,
        }),
      });
      await load();
      setSplitNotice(`Split payment recorded${result?.receiptRef ? ` (${result.receiptRef})` : ''}.`);
    } catch (e) {
      setSplitError(e instanceof Error ? e.message : 'Failed to record split payment');
    } finally {
      setBusy(null);
    }
  }

  const selectedBill = bills.find((b) => b.id === selectedBillId) ?? bills[0] ?? null;
  const selectedBillPaid = selectedBill
    ? splitPayments
        .filter((p) => p.billId === selectedBill.id && p.status === 'COMPLETED')
        .reduce((sum, p) => sum + (Number(p.totalPaidInr) || 0), 0)
    : 0;

  const cards = summary
    ? [
        { label: 'Open bills', value: String(summary.openBills ?? 0) },
        { label: 'Paid bills', value: String(summary.paidBills ?? 0) },
        { label: 'Split payments', value: String(summary.completedSplitPayments ?? 0) },
        { label: 'Collected', value: formatInr(summary.collectedInr ?? 0) },
        { label: 'Issued estimates', value: String(summary.issuedEstimates ?? 0) },
        { label: 'Pending refunds', value: String(summary.pendingRefundWaivers ?? 0) },
        { label: 'Open handovers', value: String(summary.openCashHandovers ?? 0) },
        { label: 'Cash variances', value: String(summary.cashVarianceHandovers ?? 0) },
        { label: 'Queued prints', value: String(summary.queuedPrints ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Billing Counter Flow')}
        description="Counter billing: estimates, split payments, refunds & waivers, cash handover and receipt prints."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <PatientContextBanner />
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
            <TabsTrigger value="bills">Bills</TabsTrigger>
            <TabsTrigger value="split-payments">Split payments</TabsTrigger>
            <TabsTrigger value="estimates">Estimates</TabsTrigger>
            <TabsTrigger value="refund-waiver">Refund &amp; waiver</TabsTrigger>
            <TabsTrigger value="cash-handover">Cash handover</TabsTrigger>
            <TabsTrigger value="prints">Prints</TabsTrigger>
          </TabsList>

          <TabsContent value="bills">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Visit ref</TableHead>
                      <TableHead>Gross (INR)</TableHead>
                      <TableHead>Discount (INR)</TableHead>
                      <TableHead>Net (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {bills.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No counter bills yet — create the first bill below.</TableCell>
                      </TableRow>
                    ) : null}
                    {bills.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.visitRef ?? '-'}</TableCell>
                        <TableCell>{formatInr(row.grossInr)}</TableCell>
                        <TableCell>{formatInr(row.discountInr)}</TableCell>
                        <TableCell>{formatInr(row.netInr)}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="billingcounter:write:counter">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `bill-${row.id}`}
                                    onClick={() => void act(`/billing-counter/bills/${row.id}/status`, `bill-${row.id}`, { status: 'PAID' }, 'PATCH')}
                                  >
                                    Mark paid
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `bill-${row.id}`}
                                    onClick={() => void act(`/billing-counter/bills/${row.id}/status`, `bill-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                  >
                                    Cancel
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

              <Can anyOf="billingcounter:write:counter">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New counter bill</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientField
                        apiFetch={apiFetch}
                        label="Bill patient"
                        value={billForm.patientId}
                        onChange={(patientId) => setBillForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Visit reference" value={billForm.visitRef} onChange={(e) => setBillForm({ ...billForm, visitRef: e.target.value })} />
                      <Input label="Gross amount (INR)" value={billForm.grossInr} inputMode="decimal" onChange={(e) => setBillForm({ ...billForm, grossInr: e.target.value })} />
                      <Input label="Discount (INR)" value={billForm.discountInr} inputMode="decimal" onChange={(e) => setBillForm({ ...billForm, discountInr: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'bill' || !billForm.grossInr.trim() || !billForm.patientId.trim()}
                        onClick={() => void createBill()}
                      >
                        Create bill
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="split-payments">
            <Stack gap={16}>
              <Can anyOf="billingcounter:write:counter">
                <ContentPanel>
                  <Select
                    label="Split payment bill"
                    value={selectedBill?.id ?? ''}
                    onChange={(e) => setSelectedBillId(e.target.value)}
                  >
                    {bills.length === 0 ? <option value="">No bills available</option> : null}
                    {bills.map((bill) => (
                      <option key={bill.id} value={bill.id}>
                        {bill.visitRef || bill.id.slice(0, 8)} | {formatInr(bill.netInr)} | {bill.status}
                      </option>
                    ))}
                  </Select>
                  <SplitPaymentPanel
                    bill={selectedBill}
                    alreadyPaidInr={selectedBillPaid}
                    busy={busy === 'split'}
                    error={splitError}
                    notice={splitNotice}
                    onSubmit={submitSplitPayment}
                  />
                </ContentPanel>
              </Can>

              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Bill</TableHead>
                      <TableHead>Cash (INR)</TableHead>
                      <TableHead>UPI (INR)</TableHead>
                      <TableHead>Card (INR)</TableHead>
                      <TableHead>Total (INR)</TableHead>
                      <TableHead>Receipt ref</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Paid at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {splitPayments.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No split payments yet — record the first payment above.</TableCell>
                      </TableRow>
                    ) : null}
                    {splitPayments.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.billId)}</TableCell>
                        <TableCell>{formatInr(row.cashInr)}</TableCell>
                        <TableCell>{formatInr(row.upiInr)}</TableCell>
                        <TableCell>{formatInr(row.cardInr)}</TableCell>
                        <TableCell>{formatInr(row.totalPaidInr)}</TableCell>
                        <TableCell>{row.receiptRef ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.paidAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          </TabsContent>

          <TabsContent value="estimates">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Package</TableHead>
                      <TableHead>Estimated (INR)</TableHead>
                      <TableHead>Valid until</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {estimates.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No estimates issued yet — issue the first estimate below.</TableCell>
                      </TableRow>
                    ) : null}
                    {estimates.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.packageName ?? '-'}</TableCell>
                        <TableCell>{formatInr(row.estimatedInr)}</TableCell>
                        <TableCell>{row.validUntil ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="billingcounter:write:counter">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ISSUED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `est-${row.id}`}
                                    onClick={() => void act(`/billing-counter/estimates/${row.id}/status`, `est-${row.id}`, { status: 'ACCEPTED' }, 'PATCH')}
                                  >
                                    Accept
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `est-${row.id}`}
                                    onClick={() => void act(`/billing-counter/estimates/${row.id}/status`, `est-${row.id}`, { status: 'EXPIRED' }, 'PATCH')}
                                  >
                                    Expire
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

              <Can anyOf="billingcounter:write:counter">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Issue estimate</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientField
                        apiFetch={apiFetch}
                        label="Estimate patient"
                        value={estimateForm.patientId}
                        onChange={(patientId) => setEstimateForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Package name" value={estimateForm.packageName} onChange={(e) => setEstimateForm({ ...estimateForm, packageName: e.target.value })} />
                      <Input label="Estimated amount (INR)" value={estimateForm.estimatedInr} inputMode="decimal" onChange={(e) => setEstimateForm({ ...estimateForm, estimatedInr: e.target.value })} />
                      <Input label="Valid until" type="date" value={estimateForm.validUntil} onChange={(e) => setEstimateForm({ ...estimateForm, validUntil: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'estimate' || !estimateForm.estimatedInr.trim() || !estimateForm.patientId.trim()}
                        onClick={() => void createEstimate()}
                      >
                        Create estimate
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="refund-waiver">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Bill</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Amount (INR)</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Approved by</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {refunds.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No refund or waiver requests yet — submit the first request below.</TableCell>
                      </TableRow>
                    ) : null}
                    {refunds.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.billId)}</TableCell>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.requestType}</TableCell>
                        <TableCell>{formatInr(row.amountInr)}</TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{shortId(row.approvedBy)}</TableCell>
                        <TableCell>
                          <Can anyOf="billingcounter:approve:refund">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REQUESTED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ref-${row.id}` || !approverId.trim()}
                                  onClick={() =>
                                    void act(
                                      `/billing-counter/refund-waivers/${row.id}/status`,
                                      `ref-${row.id}`,
                                      { status: 'APPROVED', approvedBy: approverId.trim() },
                                      'PATCH',
                                    )
                                  }
                                >
                                  Approve
                                </Button>
                              ) : null}
                              {['REQUESTED', 'APPROVED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `ref-${row.id}`}
                                  onClick={() => void act(`/billing-counter/refund-waivers/${row.id}/status`, `ref-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                >
                                  Reject
                                </Button>
                              ) : null}
                              {row.status === 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ref-${row.id}`}
                                  onClick={() => void act(`/billing-counter/refund-waivers/${row.id}/status`, `ref-${row.id}`, { status: 'PAID' }, 'PATCH')}
                                >
                                  Mark paid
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

              <ContentPanel>
                <EntityField
                  apiFetch={apiFetch}
                  kind="staff"
                  label="Approver"
                  value={approverId}
                  onChange={setApproverId}
                />
              </ContentPanel>

              <Can anyOf="billingcounter:write:counter">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Request refund / waiver</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Refund bill ID" value={refundForm.billId} onChange={(e) => setRefundForm({ ...refundForm, billId: e.target.value })} />
                      <PatientField
                        apiFetch={apiFetch}
                        label="Refund patient"
                        value={refundForm.patientId}
                        onChange={(patientId) => setRefundForm((f) => ({ ...f, patientId }))}
                      />
                      <Select label="Request type" value={refundForm.requestType} onChange={(e) => setRefundForm({ ...refundForm, requestType: e.target.value })}>
                        {REFUND_TYPES.map((type) => (
                          <option key={type} value={type}>
                            {type}
                          </option>
                        ))}
                      </Select>
                      <Input label="Amount (INR)" value={refundForm.amountInr} inputMode="decimal" onChange={(e) => setRefundForm({ ...refundForm, amountInr: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Refund reason"
                      rows={2}
                      value={refundForm.reason}
                      onChange={(e) => setRefundForm({ ...refundForm, reason: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'refund' || !refundForm.amountInr.trim()} onClick={() => void createRefundWaiver()}>
                        Submit request
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="cash-handover">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Cashier</TableHead>
                      <TableHead>Shift</TableHead>
                      <TableHead>Expected (INR)</TableHead>
                      <TableHead>Counted (INR)</TableHead>
                      <TableHead>Variance (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Closed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {handovers.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No cash handovers yet — open the first handover below.</TableCell>
                      </TableRow>
                    ) : null}
                    {handovers.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.cashierName}</TableCell>
                        <TableCell>{row.shiftCode}</TableCell>
                        <TableCell>{formatInr(row.expectedCashInr)}</TableCell>
                        <TableCell>{row.countedCashInr == null ? '-' : formatInr(row.countedCashInr)}</TableCell>
                        <TableCell>{row.varianceInr == null ? '-' : formatInr(row.varianceInr)}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.closedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="billingcounter:write:counter">
                            {row.status === 'OPEN' ? (
                              <div style={{ display: 'flex', gap: 6, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                                <Input
                                  label={`Counted cash ${shortId(row.id)}`}
                                  value={countedDraft[row.id] ?? ''}
                                  inputMode="decimal"
                                  onChange={(e) => setCountedDraft({ ...countedDraft, [row.id]: e.target.value })}
                                />
                                <Button
                                  size="sm"
                                  disabled={busy === `ho-${row.id}`}
                                  onClick={() =>
                                    void act(
                                      `/billing-counter/cash-handovers/${row.id}/status`,
                                      `ho-${row.id}`,
                                      {
                                        status: 'CLOSED',
                                        ...(countedDraft[row.id]?.trim() ? { countedCashInr: Number(countedDraft[row.id]) } : {}),
                                      },
                                      'PATCH',
                                    )
                                  }
                                >
                                  Close shift
                                </Button>
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `ho-${row.id}` || !countedDraft[row.id]?.trim()}
                                  onClick={() =>
                                    void act(
                                      `/billing-counter/cash-handovers/${row.id}/status`,
                                      `ho-${row.id}`,
                                      { status: 'VARIANCE', countedCashInr: Number(countedDraft[row.id]) },
                                      'PATCH',
                                    )
                                  }
                                >
                                  Flag variance
                                </Button>
                              </div>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="billingcounter:write:counter">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Open cash handover</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Cashier name" value={handoverForm.cashierName} onChange={(e) => setHandoverForm({ ...handoverForm, cashierName: e.target.value })} />
                      <Input label="Shift code" value={handoverForm.shiftCode} onChange={(e) => setHandoverForm({ ...handoverForm, shiftCode: e.target.value })} />
                      <Input label="Expected cash (INR)" value={handoverForm.expectedCashInr} inputMode="decimal" onChange={(e) => setHandoverForm({ ...handoverForm, expectedCashInr: e.target.value })} />
                      <Input label="Counted cash (INR)" value={handoverForm.countedCashInr} inputMode="decimal" onChange={(e) => setHandoverForm({ ...handoverForm, countedCashInr: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'handover' ||
                          !handoverForm.cashierName.trim() ||
                          !handoverForm.shiftCode.trim() ||
                          !handoverForm.expectedCashInr.trim()
                        }
                        onClick={() => void createHandover()}
                      >
                        Open handover
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="prints">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Bill</TableHead>
                      <TableHead>Print type</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Printed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {prints.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No counter print jobs yet — queue the first print below.</TableCell>
                      </TableRow>
                    ) : null}
                    {prints.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.billId)}</TableCell>
                        <TableCell>{row.printType}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.printedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="billingcounter:write:counter">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `pr-${row.id}`}
                                    onClick={() => void act(`/billing-counter/prints/${row.id}/status`, `pr-${row.id}`, { status: 'PRINTED' }, 'PATCH')}
                                  >
                                    Mark printed
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `pr-${row.id}`}
                                    onClick={() => void act(`/billing-counter/prints/${row.id}/status`, `pr-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                  >
                                    Mark failed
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

              <Can anyOf="billingcounter:write:counter">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue print</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Print bill ID" value={printForm.billId} onChange={(e) => setPrintForm({ ...printForm, billId: e.target.value })} />
                      <Select label="Print type" value={printForm.printType} onChange={(e) => setPrintForm({ ...printForm, printType: e.target.value })}>
                        {PRINT_TYPES.map((type) => (
                          <option key={type} value={type}>
                            {type}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button disabled={busy === 'print'} onClick={() => void createPrint()}>
                        Queue print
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
