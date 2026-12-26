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
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const WAIVER_CATEGORIES = ['CHARITY', 'WAIVER', 'DISCOUNT'];

interface Estimate {
  id: string;
  patientId: string;
  packageName: string | null;
  estimatedAmountInr: number;
  status: string;
  validUntil: string | null;
}

interface CashierShift {
  id: string;
  cashierName: string;
  shiftCode: string;
  openingCashInr: number;
  closingCashInr: number | null;
  status: string;
  openedAt: string | null;
  closedAt: string | null;
}

interface Refund {
  id: string;
  patientId: string | null;
  invoiceRef: string | null;
  amountInr: number;
  reason: string | null;
  status: string;
  approvedBy: string | null;
}

interface Waiver {
  id: string;
  patientId: string | null;
  invoiceRef: string | null;
  amountInr: number;
  category: string;
  reason: string | null;
  status: string;
  approvedBy: string | null;
}

interface GstExport {
  id: string;
  invoiceRef: string;
  hsnSac: string | null;
  taxableInr: number;
  gstInr: number;
  irn: string | null;
  status: string;
  exportedAt: string | null;
}

interface DoctorPayout {
  id: string;
  doctorName: string;
  period: string;
  grossInr: number;
  tdsInr: number;
  netInr: number;
  status: string;
  approvedBy: string | null;
}

interface CostAllocation {
  id: string;
  costCenter: string;
  period: string;
  totalCostInr: number;
  allocationBasis: string | null;
  status: string;
}

interface Reconciliation {
  id: string;
  businessDate: string;
  cashCollectedInr: number;
  stockValueInr: number;
  billedInr: number;
  varianceInr: number;
  status: string;
  closedBy: string | null;
}

interface Summary {
  issuedEstimates: number;
  openShifts: number;
  pendingRefunds: number;
  pendingWaivers: number;
  pendingGstExports: number;
  draftPayouts: number;
  draftCostAllocations: number;
  openReconciliations: number;
}

const emptyEstimateForm = { patientId: '', packageName: '', estimatedAmountInr: '', validUntil: '' };
const emptyShiftForm = { cashierName: '', shiftCode: '', openingCashInr: '' };
const emptyRefundForm = { patientId: '', invoiceRef: '', amountInr: '', reason: '' };
const emptyWaiverForm = { patientId: '', invoiceRef: '', amountInr: '', category: 'CHARITY', reason: '' };
const emptyGstForm = { invoiceRef: '', hsnSac: '', taxableInr: '', gstInr: '' };
const emptyPayoutForm = { doctorName: '', period: '', grossInr: '', tdsInr: '' };
const emptyCostForm = { costCenter: '', period: '', totalCostInr: '', allocationBasis: '' };
const emptyReconForm = { businessDate: '', cashCollectedInr: '', stockValueInr: '', billedInr: '', varianceInr: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACCEPTED', 'RECONCILED', 'APPROVED', 'PAID', 'EXPORTED', 'ALLOCATED', 'CLOSED'].includes(upper)) return 'success';
  if (['EXPIRED', 'REJECTED', 'FAILED', 'VARIANCE'].includes(upper)) return 'critical';
  if (['ISSUED', 'OPEN', 'REQUESTED', 'PENDING', 'DRAFT'].includes(upper)) return 'warning';
  return 'neutral';
}

function money(value: number | null | undefined): string {
  return `₹${Number(value ?? 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
}

export function RcmDepthWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('estimates');
  const [estimates, setEstimates] = useState<Estimate[]>([]);
  const [shifts, setShifts] = useState<CashierShift[]>([]);
  const [refunds, setRefunds] = useState<Refund[]>([]);
  const [waivers, setWaivers] = useState<Waiver[]>([]);
  const [gstExports, setGstExports] = useState<GstExport[]>([]);
  const [payouts, setPayouts] = useState<DoctorPayout[]>([]);
  const [costs, setCosts] = useState<CostAllocation[]>([]);
  const [reconciliations, setReconciliations] = useState<Reconciliation[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [estimateForm, setEstimateForm] = useState(emptyEstimateForm);
  const [shiftForm, setShiftForm] = useState(emptyShiftForm);
  const [refundForm, setRefundForm] = useState(emptyRefundForm);
  const [waiverForm, setWaiverForm] = useState(emptyWaiverForm);
  const [gstForm, setGstForm] = useState(emptyGstForm);
  const [payoutForm, setPayoutForm] = useState(emptyPayoutForm);
  const [costForm, setCostForm] = useState(emptyCostForm);
  const [reconForm, setReconForm] = useState(emptyReconForm);

  const [closingCash, setClosingCash] = useState('');
  const [approverBy, setApproverBy] = useState('');
  const [gstIrn, setGstIrn] = useState('');
  const [closedBy, setClosedBy] = useState('');

  const load = useCallback(async () => {
    try {
      const [est, sh, ref, wav, gst, pay, cost, rec, sum] = await Promise.all([
        apiFetch<Estimate[]>('/rcm-depth/estimates').catch(() => [] as Estimate[]),
        apiFetch<CashierShift[]>('/rcm-depth/cashier-shifts').catch(() => [] as CashierShift[]),
        apiFetch<Refund[]>('/rcm-depth/refunds').catch(() => [] as Refund[]),
        apiFetch<Waiver[]>('/rcm-depth/waivers').catch(() => [] as Waiver[]),
        apiFetch<GstExport[]>('/rcm-depth/gst-exports').catch(() => [] as GstExport[]),
        apiFetch<DoctorPayout[]>('/rcm-depth/doctor-payouts').catch(() => [] as DoctorPayout[]),
        apiFetch<CostAllocation[]>('/rcm-depth/cost-allocations').catch(() => [] as CostAllocation[]),
        apiFetch<Reconciliation[]>('/rcm-depth/reconciliation').catch(() => [] as Reconciliation[]),
        apiFetch<Summary>('/rcm-depth/summary').catch(() => null),
      ]);
      setEstimates(Array.isArray(est) ? est : []);
      setShifts(Array.isArray(sh) ? sh : []);
      setRefunds(Array.isArray(ref) ? ref : []);
      setWaivers(Array.isArray(wav) ? wav : []);
      setGstExports(Array.isArray(gst) ? gst : []);
      setPayouts(Array.isArray(pay) ? pay : []);
      setCosts(Array.isArray(cost) ? cost : []);
      setReconciliations(Array.isArray(rec) ? rec : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load RCM depth workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['rcmdepth'], load);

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

  async function createEstimate() {
    const ok = await act('/rcm-depth/estimates', 'estimate', {
      patientId: estimateForm.patientId,
      packageName: estimateForm.packageName || null,
      estimatedAmountInr: Number(estimateForm.estimatedAmountInr),
      validUntil: estimateForm.validUntil || null,
    });
    if (ok) {
      setEstimateForm(emptyEstimateForm);
      setNotice('Estimate issued.');
    }
  }

  async function createShift() {
    const ok = await act('/rcm-depth/cashier-shifts', 'shift', {
      cashierName: shiftForm.cashierName,
      shiftCode: shiftForm.shiftCode,
      openingCashInr: Number(shiftForm.openingCashInr),
    });
    if (ok) {
      setShiftForm(emptyShiftForm);
      setNotice('Cashier shift opened.');
    }
  }

  async function createRefund() {
    const ok = await act('/rcm-depth/refunds', 'refund', {
      patientId: refundForm.patientId || null,
      invoiceRef: refundForm.invoiceRef || null,
      amountInr: Number(refundForm.amountInr),
      reason: refundForm.reason || null,
    });
    if (ok) {
      setRefundForm(emptyRefundForm);
      setNotice('Refund requested.');
    }
  }

  async function createWaiver() {
    const ok = await act('/rcm-depth/waivers', 'waiver', {
      patientId: waiverForm.patientId || null,
      invoiceRef: waiverForm.invoiceRef || null,
      amountInr: Number(waiverForm.amountInr),
      category: waiverForm.category,
      reason: waiverForm.reason || null,
    });
    if (ok) {
      setWaiverForm(emptyWaiverForm);
      setNotice('Waiver requested.');
    }
  }

  async function createGstExport() {
    const ok = await act('/rcm-depth/gst-exports', 'gst', {
      invoiceRef: gstForm.invoiceRef,
      hsnSac: gstForm.hsnSac || null,
      taxableInr: Number(gstForm.taxableInr),
      gstInr: Number(gstForm.gstInr),
    });
    if (ok) {
      setGstForm(emptyGstForm);
      setNotice('GST invoice queued for export.');
    }
  }

  async function createPayout() {
    const ok = await act('/rcm-depth/doctor-payouts', 'payout', {
      doctorName: payoutForm.doctorName,
      period: payoutForm.period,
      grossInr: Number(payoutForm.grossInr),
      tdsInr: payoutForm.tdsInr ? Number(payoutForm.tdsInr) : 0,
    });
    if (ok) {
      setPayoutForm(emptyPayoutForm);
      setNotice('Doctor payout drafted.');
    }
  }

  async function createCostAllocation() {
    const ok = await act('/rcm-depth/cost-allocations', 'cost', {
      costCenter: costForm.costCenter,
      period: costForm.period,
      totalCostInr: Number(costForm.totalCostInr),
      allocationBasis: costForm.allocationBasis || null,
    });
    if (ok) {
      setCostForm(emptyCostForm);
      setNotice('Cost allocation drafted.');
    }
  }

  async function createReconciliation() {
    const ok = await act('/rcm-depth/reconciliation', 'recon', {
      businessDate: reconForm.businessDate,
      cashCollectedInr: Number(reconForm.cashCollectedInr),
      stockValueInr: Number(reconForm.stockValueInr),
      billedInr: Number(reconForm.billedInr),
      varianceInr: reconForm.varianceInr ? Number(reconForm.varianceInr) : undefined,
    });
    if (ok) {
      setReconForm(emptyReconForm);
      setNotice('Daily reconciliation recorded.');
    }
  }

  const cards = summary
    ? [
        { label: 'Issued estimates', value: String(summary.issuedEstimates ?? 0) },
        { label: 'Open shifts', value: String(summary.openShifts ?? 0) },
        { label: 'Pending refunds', value: String(summary.pendingRefunds ?? 0) },
        { label: 'Pending waivers', value: String(summary.pendingWaivers ?? 0) },
        { label: 'Pending GST exports', value: String(summary.pendingGstExports ?? 0) },
        { label: 'Draft payouts', value: String(summary.draftPayouts ?? 0) },
        { label: 'Draft cost allocations', value: String(summary.draftCostAllocations ?? 0) },
        { label: 'Open reconciliations', value: String(summary.openReconciliations ?? 0) },
      ]
    : [];

  const approverInput = (label: string) => (
    <Input label={label} value={approverBy} onChange={(e) => setApproverBy(e.target.value)} />
  );

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('RCM Depth & Revenue Operations')}
        description="Estimates, cashier shifts, refunds, waivers, GST/e-Invoice exports, doctor payouts, cost allocations and daily reconciliation."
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
            <TabsTrigger value="estimates">Estimates</TabsTrigger>
            <TabsTrigger value="shifts">Cashier shifts</TabsTrigger>
            <TabsTrigger value="refunds">Refunds</TabsTrigger>
            <TabsTrigger value="waivers">Waivers</TabsTrigger>
            <TabsTrigger value="gst">GST exports</TabsTrigger>
            <TabsTrigger value="payouts">Doctor payouts</TabsTrigger>
            <TabsTrigger value="costs">Cost allocations</TabsTrigger>
            <TabsTrigger value="reconciliation">Daily reconciliation</TabsTrigger>
          </TabsList>

          <TabsContent value="estimates">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Package</TableHead>
                      <TableHead>Estimated amount</TableHead>
                      <TableHead>Valid until</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {estimates.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No estimates issued.</TableCell>
                      </TableRow>
                    ) : (
                      estimates.map((row) => (
                        <TableRow key={row.id}>
                          <TableCell>{row.patientId}</TableCell>
                          <TableCell>{row.packageName ?? '—'}</TableCell>
                          <TableCell>{money(row.estimatedAmountInr)}</TableCell>
                          <TableCell>{row.validUntil ?? '—'}</TableCell>
                          <TableCell>
                            <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                          </TableCell>
                          <TableCell>
                            <Can anyOf="rcmdepth:write:revenue">
                              <div style={{ display: 'flex', gap: 6 }}>
                                {row.status === 'ISSUED' ? (
                                  <>
                                    <Button
                                      size="sm"
                                      disabled={busy === `est-${row.id}`}
                                      onClick={() =>
                                        void act(`/rcm-depth/estimates/${row.id}/status`, `est-${row.id}`, { status: 'ACCEPTED' }, 'PATCH')
                                      }
                                    >
                                      Accept
                                    </Button>
                                    <Button
                                      size="sm"
                                      variant="outline"
                                      disabled={busy === `est-${row.id}`}
                                      onClick={() =>
                                        void act(`/rcm-depth/estimates/${row.id}/status`, `est-${row.id}`, { status: 'EXPIRED' }, 'PATCH')
                                      }
                                    >
                                      Expire
                                    </Button>
                                  </>
                                ) : (
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `est-${row.id}`}
                                    onClick={() =>
                                      void act(`/rcm-depth/estimates/${row.id}/status`, `est-${row.id}`, { status: 'ISSUED' }, 'PATCH')
                                    }
                                  >
                                    Reissue
                                  </Button>
                                )}
                              </div>
                            </Can>
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="rcmdepth:write:revenue">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Issue estimate</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Estimate patient ID"
                        value={estimateForm.patientId}
                        onChange={(e) => setEstimateForm({ ...estimateForm, patientId: e.target.value })}
                      />
                      <Input
                        label="Package name"
                        value={estimateForm.packageName}
                        onChange={(e) => setEstimateForm({ ...estimateForm, packageName: e.target.value })}
                      />
                      <Input
                        label="Estimated amount (INR)"
                        value={estimateForm.estimatedAmountInr}
                        onChange={(e) => setEstimateForm({ ...estimateForm, estimatedAmountInr: e.target.value })}
                      />
                      <Input
                        label="Valid until"
                        type="date"
                        value={estimateForm.validUntil}
                        onChange={(e) => setEstimateForm({ ...estimateForm, validUntil: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'estimate' || !estimateForm.patientId.trim() || !estimateForm.estimatedAmountInr.trim()}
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

          <TabsContent value="shifts">
            <Stack gap={16}>
              <ContentPanel>
                <div style={{ marginBottom: 10, maxWidth: 260 }}>
                  <Input label="Closing cash (INR)" value={closingCash} onChange={(e) => setClosingCash(e.target.value)} />
                </div>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Cashier</TableHead>
                      <TableHead>Shift</TableHead>
                      <TableHead>Opening</TableHead>
                      <TableHead>Closing</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {shifts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No cashier shifts recorded.</TableCell>
                      </TableRow>
                    ) : (
                      shifts.map((row) => (
                        <TableRow key={row.id}>
                          <TableCell>{row.cashierName}</TableCell>
                          <TableCell>{row.shiftCode}</TableCell>
                          <TableCell>{money(row.openingCashInr)}</TableCell>
                          <TableCell>{row.closingCashInr == null ? '—' : money(row.closingCashInr)}</TableCell>
                          <TableCell>
                            <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                          </TableCell>
                          <TableCell>
                            <Can anyOf="rcmdepth:write:revenue">
                              <div style={{ display: 'flex', gap: 6 }}>
                                {row.status === 'OPEN' ? (
                                  <Button
                                    size="sm"
                                    disabled={busy === `shift-${row.id}`}
                                    onClick={() =>
                                      void act(
                                        `/rcm-depth/cashier-shifts/${row.id}/status`,
                                        `shift-${row.id}`,
                                        { status: 'CLOSED', closingCashInr: closingCash ? Number(closingCash) : undefined },
                                        'PATCH',
                                      )
                                    }
                                  >
                                    Close shift
                                  </Button>
                                ) : null}
                                {row.status !== 'RECONCILED' ? (
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `shift-${row.id}`}
                                    onClick={() =>
                                      void act(`/rcm-depth/cashier-shifts/${row.id}/status`, `shift-${row.id}`, { status: 'RECONCILED' }, 'PATCH')
                                    }
                                  >
                                    Reconcile
                                  </Button>
                                ) : null}
                              </div>
                            </Can>
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="rcmdepth:write:revenue">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Open cashier shift</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Cashier name"
                        value={shiftForm.cashierName}
                        onChange={(e) => setShiftForm({ ...shiftForm, cashierName: e.target.value })}
                      />
                      <Input
                        label="Shift code"
                        value={shiftForm.shiftCode}
                        onChange={(e) => setShiftForm({ ...shiftForm, shiftCode: e.target.value })}
                      />
                      <Input
                        label="Opening cash (INR)"
                        value={shiftForm.openingCashInr}
                        onChange={(e) => setShiftForm({ ...shiftForm, openingCashInr: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'shift' || !shiftForm.cashierName.trim() || !shiftForm.shiftCode.trim() || !shiftForm.openingCashInr.trim()}
                        onClick={() => void createShift()}
                      >
                        Create shift
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="refunds">
            <Stack gap={16}>
              <ContentPanel>
                <div style={{ marginBottom: 10, maxWidth: 320 }}>{approverInput('Refund approver ID')}</div>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Invoice</TableHead>
                      <TableHead>Amount</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Approved by</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {refunds.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No refund requests.</TableCell>
                      </TableRow>
                    ) : (
                      refunds.map((row) => (
                        <TableRow key={row.id}>
                          <TableCell>{row.invoiceRef ?? '—'}</TableCell>
                          <TableCell>{money(row.amountInr)}</TableCell>
                          <TableCell>{row.reason ?? '—'}</TableCell>
                          <TableCell>
                            <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                          </TableCell>
                          <TableCell>{row.approvedBy ?? '—'}</TableCell>
                          <TableCell>
                            <Can anyOf="rcmdepth:approve:refund">
                              <div style={{ display: 'flex', gap: 6 }}>
                                {row.status === 'REQUESTED' ? (
                                  <>
                                    <Button
                                      size="sm"
                                      disabled={busy === `ref-${row.id}`}
                                      onClick={() =>
                                        void act(
                                          `/rcm-depth/refunds/${row.id}/status`,
                                          `ref-${row.id}`,
                                          { status: 'APPROVED', approvedBy: approverBy || null },
                                          'PATCH',
                                        )
                                      }
                                    >
                                      Approve refund
                                    </Button>
                                    <Button
                                      size="sm"
                                      variant="outline"
                                      disabled={busy === `ref-${row.id}`}
                                      onClick={() =>
                                        void act(
                                          `/rcm-depth/refunds/${row.id}/status`,
                                          `ref-${row.id}`,
                                          { status: 'REJECTED', approvedBy: approverBy || null },
                                          'PATCH',
                                        )
                                      }
                                    >
                                      Reject
                                    </Button>
                                  </>
                                ) : null}
                                {row.status === 'APPROVED' ? (
                                  <Button
                                    size="sm"
                                    disabled={busy === `ref-${row.id}`}
                                    onClick={() =>
                                      void act(`/rcm-depth/refunds/${row.id}/status`, `ref-${row.id}`, { status: 'PAID' }, 'PATCH')
                                    }
                                  >
                                    Mark paid
                                  </Button>
                                ) : null}
                              </div>
                            </Can>
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="rcmdepth:write:revenue">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Request refund</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Refund patient ID"
                        value={refundForm.patientId}
                        onChange={(e) => setRefundForm({ ...refundForm, patientId: e.target.value })}
                      />
                      <Input
                        label="Invoice reference"
                        value={refundForm.invoiceRef}
                        onChange={(e) => setRefundForm({ ...refundForm, invoiceRef: e.target.value })}
                      />
                      <Input
                        label="Refund amount (INR)"
                        value={refundForm.amountInr}
                        onChange={(e) => setRefundForm({ ...refundForm, amountInr: e.target.value })}
                      />
                      <Input
                        label="Refund reason"
                        value={refundForm.reason}
                        onChange={(e) => setRefundForm({ ...refundForm, reason: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'refund' || !refundForm.amountInr.trim()}
                        onClick={() => void createRefund()}
                      >
                        Create refund request
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="waivers">
            <Stack gap={16}>
              <ContentPanel>
                <div style={{ marginBottom: 10, maxWidth: 320 }}>{approverInput('Waiver approver ID')}</div>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Invoice</TableHead>
                      <TableHead>Amount</TableHead>
                      <TableHead>Category</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {waivers.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No waiver requests.</TableCell>
                      </TableRow>
                    ) : (
                      waivers.map((row) => (
                        <TableRow key={row.id}>
                          <TableCell>{row.invoiceRef ?? '—'}</TableCell>
                          <TableCell>{money(row.amountInr)}</TableCell>
                          <TableCell>{row.category}</TableCell>
                          <TableCell>{row.reason ?? '—'}</TableCell>
                          <TableCell>
                            <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                          </TableCell>
                          <TableCell>
                            <Can anyOf="rcmdepth:approve:refund">
                              <div style={{ display: 'flex', gap: 6 }}>
                                {row.status === 'REQUESTED' ? (
                                  <>
                                    <Button
                                      size="sm"
                                      disabled={busy === `wav-${row.id}`}
                                      onClick={() =>
                                        void act(
                                          `/rcm-depth/waivers/${row.id}/status`,
                                          `wav-${row.id}`,
                                          { status: 'APPROVED', approvedBy: approverBy || null },
                                          'PATCH',
                                        )
                                      }
                                    >
                                      Approve waiver
                                    </Button>
                                    <Button
                                      size="sm"
                                      variant="outline"
                                      disabled={busy === `wav-${row.id}`}
                                      onClick={() =>
                                        void act(
                                          `/rcm-depth/waivers/${row.id}/status`,
                                          `wav-${row.id}`,
                                          { status: 'REJECTED', approvedBy: approverBy || null },
                                          'PATCH',
                                        )
                                      }
                                    >
                                      Reject
                                    </Button>
                                  </>
                                ) : null}
                              </div>
                            </Can>
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="rcmdepth:write:revenue">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Request waiver</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Waiver patient ID"
                        value={waiverForm.patientId}
                        onChange={(e) => setWaiverForm({ ...waiverForm, patientId: e.target.value })}
                      />
                      <Input
                        label="Waiver invoice reference"
                        value={waiverForm.invoiceRef}
                        onChange={(e) => setWaiverForm({ ...waiverForm, invoiceRef: e.target.value })}
                      />
                      <Input
                        label="Waiver amount (INR)"
                        value={waiverForm.amountInr}
                        onChange={(e) => setWaiverForm({ ...waiverForm, amountInr: e.target.value })}
                      />
                      <Select
                        label="Waiver category"
                        value={waiverForm.category}
                        onChange={(e) => setWaiverForm({ ...waiverForm, category: e.target.value })}
                      >
                        {WAIVER_CATEGORIES.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'waiver' || !waiverForm.amountInr.trim()}
                        onClick={() => void createWaiver()}
                      >
                        Create waiver request
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="gst">
            <Stack gap={16}>
              <ContentPanel>
                <div style={{ marginBottom: 10, maxWidth: 320 }}>
                  <Input label="IRN" value={gstIrn} onChange={(e) => setGstIrn(e.target.value)} />
                </div>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Invoice</TableHead>
                      <TableHead>HSN/SAC</TableHead>
                      <TableHead>Taxable</TableHead>
                      <TableHead>GST</TableHead>
                      <TableHead>IRN</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {gstExports.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No GST exports.</TableCell>
                      </TableRow>
                    ) : (
                      gstExports.map((row) => (
                        <TableRow key={row.id}>
                          <TableCell>{row.invoiceRef}</TableCell>
                          <TableCell>{row.hsnSac ?? '—'}</TableCell>
                          <TableCell>{money(row.taxableInr)}</TableCell>
                          <TableCell>{money(row.gstInr)}</TableCell>
                          <TableCell>{row.irn ?? '—'}</TableCell>
                          <TableCell>
                            <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                          </TableCell>
                          <TableCell>
                            <Can anyOf="rcmdepth:write:revenue">
                              <div style={{ display: 'flex', gap: 6 }}>
                                {row.status !== 'EXPORTED' ? (
                                  <Button
                                    size="sm"
                                    disabled={busy === `gst-${row.id}`}
                                    onClick={() =>
                                      void act(
                                        `/rcm-depth/gst-exports/${row.id}/status`,
                                        `gst-${row.id}`,
                                        { status: 'EXPORTED', irn: gstIrn || null },
                                        'PATCH',
                                      )
                                    }
                                  >
                                    Mark exported
                                  </Button>
                                ) : null}
                                {row.status !== 'FAILED' ? (
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `gst-${row.id}`}
                                    onClick={() =>
                                      void act(`/rcm-depth/gst-exports/${row.id}/status`, `gst-${row.id}`, { status: 'FAILED' }, 'PATCH')
                                    }
                                  >
                                    Mark failed
                                  </Button>
                                ) : null}
                              </div>
                            </Can>
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="rcmdepth:write:revenue">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue GST invoice</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="GST invoice reference"
                        value={gstForm.invoiceRef}
                        onChange={(e) => setGstForm({ ...gstForm, invoiceRef: e.target.value })}
                      />
                      <Input
                        label="HSN/SAC"
                        value={gstForm.hsnSac}
                        onChange={(e) => setGstForm({ ...gstForm, hsnSac: e.target.value })}
                      />
                      <Input
                        label="Taxable amount (INR)"
                        value={gstForm.taxableInr}
                        onChange={(e) => setGstForm({ ...gstForm, taxableInr: e.target.value })}
                      />
                      <Input
                        label="GST amount (INR)"
                        value={gstForm.gstInr}
                        onChange={(e) => setGstForm({ ...gstForm, gstInr: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'gst' || !gstForm.invoiceRef.trim() || !gstForm.taxableInr.trim() || !gstForm.gstInr.trim()}
                        onClick={() => void createGstExport()}
                      >
                        Create GST export
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="payouts">
            <Stack gap={16}>
              <ContentPanel>
                <div style={{ marginBottom: 10, maxWidth: 320 }}>{approverInput('Payout approver ID')}</div>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Doctor</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Gross</TableHead>
                      <TableHead>TDS</TableHead>
                      <TableHead>Net</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {payouts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No doctor payouts.</TableCell>
                      </TableRow>
                    ) : (
                      payouts.map((row) => (
                        <TableRow key={row.id}>
                          <TableCell>{row.doctorName}</TableCell>
                          <TableCell>{row.period}</TableCell>
                          <TableCell>{money(row.grossInr)}</TableCell>
                          <TableCell>{money(row.tdsInr)}</TableCell>
                          <TableCell>{money(row.netInr)}</TableCell>
                          <TableCell>
                            <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                          </TableCell>
                          <TableCell>
                            <Can anyOf="rcmdepth:write:revenue">
                              <div style={{ display: 'flex', gap: 6 }}>
                                {row.status === 'DRAFT' ? (
                                  <Button
                                    size="sm"
                                    disabled={busy === `pay-${row.id}`}
                                    onClick={() =>
                                      void act(
                                        `/rcm-depth/doctor-payouts/${row.id}/status`,
                                        `pay-${row.id}`,
                                        { status: 'APPROVED', approvedBy: approverBy || null },
                                        'PATCH',
                                      )
                                    }
                                  >
                                    Approve payout
                                  </Button>
                                ) : null}
                                {row.status === 'APPROVED' ? (
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `pay-${row.id}`}
                                    onClick={() =>
                                      void act(`/rcm-depth/doctor-payouts/${row.id}/status`, `pay-${row.id}`, { status: 'PAID' }, 'PATCH')
                                    }
                                  >
                                    Mark paid
                                  </Button>
                                ) : null}
                              </div>
                            </Can>
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="rcmdepth:write:revenue">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Draft doctor payout</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Doctor name"
                        value={payoutForm.doctorName}
                        onChange={(e) => setPayoutForm({ ...payoutForm, doctorName: e.target.value })}
                      />
                      <Input
                        label="Payout period"
                        value={payoutForm.period}
                        onChange={(e) => setPayoutForm({ ...payoutForm, period: e.target.value })}
                      />
                      <Input
                        label="Gross amount (INR)"
                        value={payoutForm.grossInr}
                        onChange={(e) => setPayoutForm({ ...payoutForm, grossInr: e.target.value })}
                      />
                      <Input
                        label="TDS amount (INR)"
                        value={payoutForm.tdsInr}
                        onChange={(e) => setPayoutForm({ ...payoutForm, tdsInr: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'payout' || !payoutForm.doctorName.trim() || !payoutForm.period.trim() || !payoutForm.grossInr.trim()}
                        onClick={() => void createPayout()}
                      >
                        Create payout
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="costs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Cost center</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Total cost</TableHead>
                      <TableHead>Allocation basis</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {costs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No cost allocations.</TableCell>
                      </TableRow>
                    ) : (
                      costs.map((row) => (
                        <TableRow key={row.id}>
                          <TableCell>{row.costCenter}</TableCell>
                          <TableCell>{row.period}</TableCell>
                          <TableCell>{money(row.totalCostInr)}</TableCell>
                          <TableCell>{row.allocationBasis ?? '—'}</TableCell>
                          <TableCell>
                            <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                          </TableCell>
                          <TableCell>
                            <Can anyOf="rcmdepth:write:revenue">
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `cost-${row.id}`}
                                  onClick={() =>
                                    void act(`/rcm-depth/cost-allocations/${row.id}/status`, `cost-${row.id}`, { status: 'ALLOCATED' }, 'PATCH')
                                  }
                                >
                                  Allocate
                                </Button>
                              ) : null}
                            </Can>
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="rcmdepth:write:revenue">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Draft cost allocation</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Cost center"
                        value={costForm.costCenter}
                        onChange={(e) => setCostForm({ ...costForm, costCenter: e.target.value })}
                      />
                      <Input
                        label="Cost period"
                        value={costForm.period}
                        onChange={(e) => setCostForm({ ...costForm, period: e.target.value })}
                      />
                      <Input
                        label="Total cost (INR)"
                        value={costForm.totalCostInr}
                        onChange={(e) => setCostForm({ ...costForm, totalCostInr: e.target.value })}
                      />
                      <Input
                        label="Allocation basis"
                        value={costForm.allocationBasis}
                        onChange={(e) => setCostForm({ ...costForm, allocationBasis: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'cost' || !costForm.costCenter.trim() || !costForm.period.trim() || !costForm.totalCostInr.trim()}
                        onClick={() => void createCostAllocation()}
                      >
                        Create cost allocation
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="reconciliation">
            <Stack gap={16}>
              <ContentPanel>
                <div style={{ marginBottom: 10, maxWidth: 320 }}>
                  <Input label="Closed by user ID" value={closedBy} onChange={(e) => setClosedBy(e.target.value)} />
                </div>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Business date</TableHead>
                      <TableHead>Cash collected</TableHead>
                      <TableHead>Stock value</TableHead>
                      <TableHead>Billed</TableHead>
                      <TableHead>Variance</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {reconciliations.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No daily reconciliations.</TableCell>
                      </TableRow>
                    ) : (
                      reconciliations.map((row) => (
                        <TableRow key={row.id}>
                          <TableCell>{row.businessDate}</TableCell>
                          <TableCell>{money(row.cashCollectedInr)}</TableCell>
                          <TableCell>{money(row.stockValueInr)}</TableCell>
                          <TableCell>{money(row.billedInr)}</TableCell>
                          <TableCell>{money(row.varianceInr)}</TableCell>
                          <TableCell>
                            <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                          </TableCell>
                          <TableCell>
                            <Can anyOf="rcmdepth:write:revenue">
                              <div style={{ display: 'flex', gap: 6 }}>
                                {row.status !== 'RECONCILED' ? (
                                  <Button
                                    size="sm"
                                    disabled={busy === `rec-${row.id}`}
                                    onClick={() =>
                                      void act(
                                        `/rcm-depth/reconciliation/${row.id}/status`,
                                        `rec-${row.id}`,
                                        { status: 'RECONCILED', closedBy: closedBy || null },
                                        'PATCH',
                                      )
                                    }
                                  >
                                    Reconcile
                                  </Button>
                                ) : null}
                                {row.status !== 'VARIANCE' ? (
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `rec-${row.id}`}
                                    onClick={() =>
                                      void act(
                                        `/rcm-depth/reconciliation/${row.id}/status`,
                                        `rec-${row.id}`,
                                        { status: 'VARIANCE', closedBy: closedBy || null },
                                        'PATCH',
                                      )
                                    }
                                  >
                                    Flag variance
                                  </Button>
                                ) : null}
                              </div>
                            </Can>
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="rcmdepth:write:revenue">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record daily reconciliation</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Business date"
                        type="date"
                        value={reconForm.businessDate}
                        onChange={(e) => setReconForm({ ...reconForm, businessDate: e.target.value })}
                      />
                      <Input
                        label="Cash collected (INR)"
                        value={reconForm.cashCollectedInr}
                        onChange={(e) => setReconForm({ ...reconForm, cashCollectedInr: e.target.value })}
                      />
                      <Input
                        label="Stock value (INR)"
                        value={reconForm.stockValueInr}
                        onChange={(e) => setReconForm({ ...reconForm, stockValueInr: e.target.value })}
                      />
                      <Input
                        label="Billed amount (INR)"
                        value={reconForm.billedInr}
                        onChange={(e) => setReconForm({ ...reconForm, billedInr: e.target.value })}
                      />
                      <Input
                        label="Variance (INR)"
                        value={reconForm.varianceInr}
                        onChange={(e) => setReconForm({ ...reconForm, varianceInr: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'recon' ||
                          !reconForm.businessDate.trim() ||
                          !reconForm.cashCollectedInr.trim() ||
                          !reconForm.stockValueInr.trim() ||
                          !reconForm.billedInr.trim()
                        }
                        onClick={() => void createReconciliation()}
                      >
                        Create reconciliation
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

