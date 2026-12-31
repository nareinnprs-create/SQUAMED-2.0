'use client';

import { statusLabel } from '@/lib/labels';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  Modal,
  Select,
  Stack,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { StaffPicker, type StaffOption } from '@/components/staff-picker';
import { formatInr, formatIndianDateTime } from '@/lib/format-inr';
import { PrintDocumentModal } from './PrintDocumentModal';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
// eslint-disable-next-line @typescript-eslint/no-explicit-any
type Row = Record<string, any>;
const asArray = (v: unknown): Row[] => (Array.isArray(v) ? (v as Row[]) : []);
const str = (v: unknown) => (v === null || v === undefined ? '' : String(v));

const TABS = ['Payer', 'Package', 'Deposits & credit', 'Team & visits', 'Attendant pass', 'Ward stock', 'Estimate & print'] as const;
type Tab = (typeof TABS)[number];

const PAYER_FALLBACK = ['cash', 'tpa', 'insurance', 'corporate', 'cghs', 'esic', 'pmjay', 'state_scheme', 'credit'];
const PAYMENT_METHODS = ['cash', 'card', 'upi', 'rupay', 'nach', 'neft', 'rtgs', 'wallet', 'cheque', 'dd', 'transfer'];

export function AdmissionRcmModal({
  open,
  apiFetch,
  admission,
  onClose,
  onChanged,
}: {
  open: boolean;
  apiFetch: ApiFetch;
  admission: { id: string; patientId: string; patientName?: string | null; wardId?: string | null; payerType?: string };
  onClose: () => void;
  onChanged: () => void | Promise<void>;
}) {
  const [tab, setTab] = useState<Tab>('Payer');
  const [summary, setSummary] = useState<Row | null>(null);
  const [options, setOptions] = useState<Row | null>(null);
  const [invoices, setInvoices] = useState<Row[]>([]);
  const [stockItems, setStockItems] = useState<Row[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [printDoc, setPrintDoc] = useState<{ type: string; depositId?: string } | null>(null);

  const [payerForm, setPayerForm] = useState({
    payerType: 'cash',
    payerName: '',
    policyId: '',
    policyNumber: '',
    memberId: '',
    preauthId: '',
    preauthNumber: '',
    estimatedCost: '',
    creditLimit: '',
  });
  const [packageForm, setPackageForm] = useState({ packageId: '', packageVersionId: '', packageDays: '', allowedRoomCategories: '', notes: '' });
  const [deviationForm, setDeviationForm] = useState({ description: '', category: 'package_deviation', amountInr: '', quantity: '1', reason: '' });
  const [depositForm, setDepositForm] = useState({ amountInr: '', method: 'cash', reference: '', notes: '' });
  const [applyInvoiceId, setApplyInvoiceId] = useState('');
  const [creditForm, setCreditForm] = useState({ creditLimit: '', status: 'ACTIVE', notes: '' });
  const [ledgerForm, setLedgerForm] = useState({ entryType: 'CHARGE', amountInr: '', reference: '', note: '' });
  const [teamDoctor, setTeamDoctor] = useState<StaffOption[]>([]);
  const [teamForm, setTeamForm] = useState({ role: 'TREATING_CONSULTANT', department: '', referralFrom: '', referralReason: '' });
  const [visitDoctor, setVisitDoctor] = useState<StaffOption[]>([]);
  const [visitForm, setVisitForm] = useState({ visitDate: '', visitType: 'DAILY_ROUND', visitChargeInr: '', notes: '', postCharge: true });
  const [passForm, setPassForm] = useState({
    attendantName: '',
    relationship: '',
    phone: '',
    idProofType: '',
    idProofNumber: '',
    validUntil: '',
    notes: '',
  });
  const [stockIssueForm, setStockIssueForm] = useState({ itemId: '', quantity: '1', notes: '' });
  const [stockItemForm, setStockItemForm] = useState({ itemCode: '', itemName: '', category: '', unit: 'unit', quantityOnHand: '0', reorderLevel: '0' });
  const [estimateNotes, setEstimateNotes] = useState('');

  const load = useCallback(async () => {
    if (!open || !admission.id) return;
    setError(null);
    try {
      const [rcm, opts] = await Promise.all([
        apiFetch<Row>(`/admissions/${admission.id}/rcm`),
        apiFetch<Row>(`/admissions/rcm/options?patientId=${encodeURIComponent(admission.patientId)}`),
      ]);
      setSummary(rcm ?? null);
      setOptions(opts ?? null);
      const payer = (rcm?.payer ?? {}) as Row;
      setPayerForm({
        payerType: str(payer.payerType) || 'cash',
        payerName: str(payer.payerName),
        policyId: str(payer.policyId),
        policyNumber: str(payer.policyNumber),
        memberId: str(payer.memberId),
        preauthId: str(payer.preauthId),
        preauthNumber: str(payer.preauthNumber),
        estimatedCost: str(payer.estimatedCost),
        creditLimit: str(payer.creditLimit),
      });
      const pkg = (rcm?.packageLink ?? {}) as Row;
      setPackageForm((current) => ({
        ...current,
        packageId: str(pkg.packageId),
        packageVersionId: str(pkg.packageVersionId),
        packageDays: str(pkg.packageDays),
        allowedRoomCategories: str(pkg.allowedRoomCategories),
        notes: str(pkg.notes),
      }));
      const credit = (rcm?.credit ?? {}) as Row;
      setCreditForm({
        creditLimit: str(credit.creditLimit),
        status: str(credit.status) || 'ACTIVE',
        notes: str(credit.notes),
      });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load admission RCM details');
    }
  }, [admission.id, admission.patientId, apiFetch, open]);

  const loadInvoices = useCallback(async () => {
    if (!open) return;
    try {
      const rows = await apiFetch<Row[]>(`/billing/invoices?patientId=${encodeURIComponent(admission.patientId)}`);
      setInvoices(asArray(rows));
    } catch {
      setInvoices([]);
    }
  }, [admission.patientId, apiFetch, open]);

  const loadStock = useCallback(async () => {
    if (!open) return;
    try {
      const query = admission.wardId ? `?wardId=${encodeURIComponent(admission.wardId)}` : '';
      const rows = await apiFetch<Row[]>(`/ipd/ward-stock${query}`);
      setStockItems(asArray(rows));
    } catch {
      setStockItems([]);
    }
  }, [admission.wardId, apiFetch, open]);

  useEffect(() => {
    if (open) void load();
  }, [load, open]);

  useEffect(() => {
    if (open && tab === 'Deposits & credit') void loadInvoices();
    if (open && tab === 'Ward stock') void loadStock();
  }, [loadInvoices, loadStock, open, tab]);

  async function run(action: () => Promise<unknown>, message: string) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await action();
      setNotice(message);
      await load();
      await onChanged();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Action failed');
    } finally {
      setBusy(false);
    }
  }

  const payerTypes = asArray(options?.payerTypes).length > 0 ? asArray(options?.payerTypes).map(String) : PAYER_FALLBACK;
  const rateCards = asArray(options?.rateCards);
  const policies = asArray(options?.policies);
  const preauths = asArray(options?.preauths);
  const packages = asArray(options?.packages);
  const selectedPackage = packages.find((p) => str(p.id) === packageForm.packageId);
  const selectedPackageVersions = asArray(selectedPackage?.versions);
  const payer = (summary?.payer ?? {}) as Row;
  const packageLink = (summary?.packageLink ?? null) as Row | null;
  const deposits = asArray(summary?.deposits);
  const credit = (summary?.credit ?? null) as Row | null;
  const creditEntries = asArray(credit?.entries);
  const team = asArray(summary?.team);
  const visits = asArray(summary?.doctorVisits);
  const passes = asArray(summary?.attendantPasses);
  const stockIssues = asArray(summary?.wardStockIssues);
  const estimate = (summary?.estimate ?? null) as Row | null;
  const billingLinks = asArray(summary?.billingLinks);

  function numOrUndefined(value: string): number | undefined {
    if (value.trim() === '') return undefined;
    const parsed = Number(value);
    return Number.isFinite(parsed) ? parsed : undefined;
  }

  return (
    <>
      <Modal
        open={open}
        onClose={onClose}
        title={`Admission RCM${admission.patientName ? ` · ${admission.patientName}` : ''}`}
        description={`Admission ${admission.id.slice(0, 8)} · payer ${payer.payerType ?? admission.payerType ?? 'cash'}`}
        footer={
          <Button variant="outline" onClick={onClose}>
            Close
          </Button>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          {notice ? <StatusIndicator tone="success" label={notice} /> : null}
          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
            {TABS.map((name) => (
              <Button key={name} size="sm" variant={tab === name ? 'primary' : 'outline'} onClick={() => setTab(name)}>
                {name}
              </Button>
            ))}
          </div>

          {tab === 'Payer' ? (
            <Stack gap={12}>
              <ContentPanel>
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 8, fontSize: 13 }}>
                  <div>Payer: <strong>{payer.payerType ?? '-'}</strong></div>
                  <div>Payer name: <strong>{payer.payerName ?? '-'}</strong></div>
                  <div>Policy: <strong>{payer.policyNumber ?? '-'}</strong></div>
                  <div>Member ID: <strong>{payer.memberId ?? '-'}</strong></div>
                  <div>Preauth: <strong>{payer.preauthNumber ?? '-'}</strong></div>
                  <div>Rate-card class: <strong>{payer.rateCardClass ?? '-'}</strong></div>
                  <div>Estimated: <strong>{formatInr(payer.estimatedCost)}</strong></div>
                  <div>Advance: <strong>{formatInr(payer.advanceDeposit)}</strong></div>
                  <div>Credit limit: <strong>{formatInr(payer.creditLimit)}</strong></div>
                  <div>Credit outstanding: <strong>{formatInr(payer.creditOutstanding)}</strong></div>
                  <div>Credit available: <strong>{formatInr(payer.creditAvailable)}</strong></div>
                  <div style={{ gridColumn: '1 / -1' }}>
                    Rate cards ({str(payer.rateCardClass) || 'general'}){' '}
                    {rateCards
                      .filter((card) => !payer.rateCardClass || str(card.payerClass) === str(payer.rateCardClass))
                      .map((card) => `${str(card.code)} ${formatInr(card.priceInr)}`)
                      .join(' · ') || 'none configured'}
                  </div>
                </div>
              </ContentPanel>
              <Can anyOf="ipd:write:payer">
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))', gap: 8, alignItems: 'end' }}>
                  <Select label="Payer type" value={payerForm.payerType} onChange={(e) => setPayerForm({ ...payerForm, payerType: e.target.value })}>
                    {payerTypes.map((type) => (
                      <option key={type} value={type}>
                        {type}
                      </option>
                    ))}
                  </Select>
                  <Input label="Payer / TPA / scheme name" value={payerForm.payerName} onChange={(e) => setPayerForm({ ...payerForm, payerName: e.target.value })} />
                  <Select
                    label="Policy"
                    value={payerForm.policyId}
                    onChange={(e) => {
                      const policy = policies.find((p) => str(p.id) === e.target.value);
                      setPayerForm({
                        ...payerForm,
                        policyId: e.target.value,
                        policyNumber: policy ? str(policy.policyNumber) : payerForm.policyNumber,
                        payerName: policy?.payerName ? str(policy.payerName) : payerForm.payerName,
                      });
                    }}
                  >
                    <option value="">No linked policy</option>
                    {policies.map((p) => (
                      <option key={str(p.id)} value={str(p.id)}>
                        {str(p.policyNumber)} · {str(p.payerName ?? p.payerId).slice(0, 12)} · {str(p.status)}
                      </option>
                    ))}
                  </Select>
                  <Input label="Policy number" value={payerForm.policyNumber} onChange={(e) => setPayerForm({ ...payerForm, policyNumber: e.target.value })} />
                  <Input label="Member / card ID" value={payerForm.memberId} onChange={(e) => setPayerForm({ ...payerForm, memberId: e.target.value })} />
                  <Select
                    label="Preauth"
                    value={payerForm.preauthId}
                    onChange={(e) => {
                      const preauth = preauths.find((p) => str(p.id) === e.target.value);
                      setPayerForm({
                        ...payerForm,
                        preauthId: e.target.value,
                        preauthNumber: preauth ? `PA-${str(preauth.id).slice(0, 8).toUpperCase()}` : payerForm.preauthNumber,
                      });
                    }}
                  >
                    <option value="">No linked preauth</option>
                    {preauths.map((p) => (
                      <option key={str(p.id)} value={str(p.id)}>
                        {str(p.status)} · {formatInr(p.approvedAmount ?? p.requestedAmount)}
                      </option>
                    ))}
                  </Select>
                  <Input label="Preauth number" value={payerForm.preauthNumber} onChange={(e) => setPayerForm({ ...payerForm, preauthNumber: e.target.value })} />
                  <Input label="Estimated cost (INR)" type="number" value={payerForm.estimatedCost} onChange={(e) => setPayerForm({ ...payerForm, estimatedCost: e.target.value })} />
                  <Input label="Credit limit (INR)" type="number" value={payerForm.creditLimit} onChange={(e) => setPayerForm({ ...payerForm, creditLimit: e.target.value })} />
                  <Button
                    loading={busy}
                    onClick={() =>
                      void run(
                        () =>
                          apiFetch(`/admissions/${admission.id}/payer`, {
                            method: 'PUT',
                            body: JSON.stringify({
                              payerType: payerForm.payerType,
                              payerName: payerForm.payerName || undefined,
                              policyId: payerForm.policyId || undefined,
                              policyNumber: payerForm.policyNumber || undefined,
                              memberId: payerForm.memberId || undefined,
                              preauthId: payerForm.preauthId || undefined,
                              preauthNumber: payerForm.preauthNumber || undefined,
                              estimatedCost: numOrUndefined(payerForm.estimatedCost),
                              creditLimit: numOrUndefined(payerForm.creditLimit),
                            }),
                          }),
                        'Payer details saved',
                      )
                    }
                  >
                    Save payer details
                  </Button>
                </div>
              </Can>
            </Stack>
          ) : null}

          {tab === 'Package' ? (
            <Stack gap={12}>
              <ContentPanel>
                {packageLink ? (
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 8, fontSize: 13 }}>
                    <div>Package: <strong>{str(packageLink.packageName)}</strong> ({str(packageLink.packageCode)})</div>
                    <div>Version ID: <strong>{str(packageLink.packageVersionId).slice(0, 8) || '-'}</strong></div>
                    <div>Price: <strong>{formatInr(packageLink.packagePrice)}</strong></div>
                    <div>Days: <strong>{str(packageLink.packageDays)}</strong></div>
                    <div>Status: <Badge variant={packageLink.status === 'ACTIVE' ? 'success' : 'warning'}>{statusLabel(str(packageLink.status))}</Badge></div>
                    <div>Allowed rooms: <strong>{str(packageLink.allowedRoomCategories) || '-'}</strong></div>
                    <div>Deviation: <strong>{formatInr(packageLink.deviationAmount)}</strong></div>
                    <div style={{ gridColumn: '1 / -1' }}>Inclusions: {str(packageLink.inclusions) || '-'}</div>
                    <div style={{ gridColumn: '1 / -1' }}>Exclusions: {str(packageLink.exclusions) || '-'}</div>
                  </div>
                ) : (
                  <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No package selected for this admission.</span>
                )}
              </ContentPanel>
              <Can anyOf="ipd:write:package">
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))', gap: 8, alignItems: 'end' }}>
                  <Select
                    label="Package"
                    value={packageForm.packageId}
                    onChange={(e) => setPackageForm({ ...packageForm, packageId: e.target.value, packageVersionId: '' })}
                  >
                    <option value="">Select package</option>
                    {packages.map((p) => (
                      <option key={str(p.id)} value={str(p.id)}>
                        {str(p.name)} ({str(p.code)}){p.scheme ? ` · ${str(p.scheme)}` : ''}
                      </option>
                    ))}
                  </Select>
                  <Select
                    label="Package version"
                    value={packageForm.packageVersionId}
                    onChange={(e) => setPackageForm({ ...packageForm, packageVersionId: e.target.value })}
                  >
                    <option value="">Latest active</option>
                    {selectedPackageVersions.map((v) => (
                      <option key={str(v.id)} value={str(v.id)}>
                        v{str(v.packageVersion)} · {formatInr(v.priceInr)} · {str(v.isActive) === 'true' ? 'active' : 'inactive'}
                      </option>
                    ))}
                  </Select>
                  <Input label="Package days" type="number" value={packageForm.packageDays} onChange={(e) => setPackageForm({ ...packageForm, packageDays: e.target.value })} />
                  <Input
                    label="Allowed room categories"
                    placeholder="e.g. general,semi-private"
                    value={packageForm.allowedRoomCategories}
                    onChange={(e) => setPackageForm({ ...packageForm, allowedRoomCategories: e.target.value })}
                  />
                  <Input label="Package notes" value={packageForm.notes} onChange={(e) => setPackageForm({ ...packageForm, notes: e.target.value })} />
                  <Button
                    loading={busy}
                    disabled={!packageForm.packageId}
                    onClick={() =>
                      void run(
                        () =>
                          apiFetch(`/admissions/${admission.id}/package`, {
                            method: 'PUT',
                            body: JSON.stringify({
                              packageId: packageForm.packageId,
                              packageVersionId: packageForm.packageVersionId || undefined,
                              packageDays: numOrUndefined(packageForm.packageDays),
                              allowedRoomCategories: packageForm.allowedRoomCategories || undefined,
                              notes: packageForm.notes || undefined,
                            }),
                          }),
                        'Package applied',
                      )
                    }
                  >
                    Apply package
                  </Button>
                </div>
              </Can>
              <Can anyOf="ipd:approve:deviation">
                <ContentPanel>
                  <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Deviation billing</h3>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 8, alignItems: 'end' }}>
                    <Input label="Deviation description" value={deviationForm.description} onChange={(e) => setDeviationForm({ ...deviationForm, description: e.target.value })} />
                    <Input label="Category" value={deviationForm.category} onChange={(e) => setDeviationForm({ ...deviationForm, category: e.target.value })} />
                    <Input label="Amount (INR)" type="number" value={deviationForm.amountInr} onChange={(e) => setDeviationForm({ ...deviationForm, amountInr: e.target.value })} />
                    <Input label="Quantity" type="number" value={deviationForm.quantity} onChange={(e) => setDeviationForm({ ...deviationForm, quantity: e.target.value })} />
                    <Input label="Reason" value={deviationForm.reason} onChange={(e) => setDeviationForm({ ...deviationForm, reason: e.target.value })} />
                    <Button
                      loading={busy}
                      disabled={!packageLink || !deviationForm.description.trim() || !deviationForm.reason.trim() || !numOrUndefined(deviationForm.amountInr)}
                      onClick={() =>
                        void run(
                          () =>
                            apiFetch(`/admissions/${admission.id}/package/deviation`, {
                              method: 'POST',
                              body: JSON.stringify({
                                description: deviationForm.description,
                                category: deviationForm.category || undefined,
                                amountInr: numOrUndefined(deviationForm.amountInr),
                                quantity: numOrUndefined(deviationForm.quantity),
                                reason: deviationForm.reason,
                              }),
                            }),
                          'Deviation charge posted',
                        )
                      }
                    >
                      Post deviation
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          ) : null}

          {tab === 'Deposits & credit' ? (
            <Stack gap={12}>
              <ContentPanel>
                <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Deposits & advance</h3>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Receipt</TableHead>
                      <TableHead>Amount</TableHead>
                      <TableHead>Method</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Applied invoice</TableHead>
                      <TableHead>Actions</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {deposits.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No deposits recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {deposits.map((d) => (
                      <TableRow key={str(d.id)}>
                        <TableCell>{str(d.receiptNumber)}</TableCell>
                        <TableCell>{formatInr(d.amount)}</TableCell>
                        <TableCell>{str(d.method)}</TableCell>
                        <TableCell>
                          <Badge variant={str(d.status) === 'APPLIED' ? 'success' : 'warning'}>{statusLabel(str(d.status))}</Badge>
                        </TableCell>
                        <TableCell>{d.appliedInvoiceId ? str(d.appliedInvoiceId).slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <div style={{ display: 'flex', gap: 6 }}>
                            <Button size="sm" variant="outline" onClick={() => setPrintDoc({ type: 'deposit-receipt', depositId: str(d.id) })}>
                              Receipt
                            </Button>
                            <Can anyOf="ipd:collect:deposit">
                              {str(d.status) === 'HELD' ? (
                                <Button
                                  size="sm"
                                  disabled={busy || !applyInvoiceId}
                                  onClick={() =>
                                    void run(
                                      () =>
                                        apiFetch(`/admissions/${admission.id}/deposits/${str(d.id)}/apply`, {
                                          method: 'POST',
                                          body: JSON.stringify({ invoiceId: applyInvoiceId }),
                                        }),
                                      'Deposit applied to invoice',
                                    )
                                  }
                                >
                                  Apply
                                </Button>
                              ) : null}
                            </Can>
                          </div>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginTop: 10 }}>
                  <div style={{ width: 280 }}>
                    <Select label="Invoice to apply deposit" value={applyInvoiceId} onChange={(e) => setApplyInvoiceId(e.target.value)}>
                      <option value="">Select invoice</option>
                      {invoices.map((invoice) => (
                        <option key={str(invoice.id)} value={str(invoice.id)}>
                          {str(invoice.invoiceNumber)} · due {formatInr(invoice.amountDueInr)} · {str(invoice.status)}
                        </option>
                      ))}
                    </Select>
                  </div>
                </div>
                <Can anyOf="ipd:collect:deposit">
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 8, alignItems: 'end', marginTop: 10 }}>
                    <Input label="Deposit amount (INR)" type="number" value={depositForm.amountInr} onChange={(e) => setDepositForm({ ...depositForm, amountInr: e.target.value })} />
                    <Select label="Deposit method" value={depositForm.method} onChange={(e) => setDepositForm({ ...depositForm, method: e.target.value })}>
                      {PAYMENT_METHODS.map((method) => (
                        <option key={method} value={method}>
                          {method}
                        </option>
                      ))}
                    </Select>
                    <Input label="Reference" value={depositForm.reference} onChange={(e) => setDepositForm({ ...depositForm, reference: e.target.value })} />
                    <Input label="Notes" value={depositForm.notes} onChange={(e) => setDepositForm({ ...depositForm, notes: e.target.value })} />
                    <Button
                      loading={busy}
                      disabled={!numOrUndefined(depositForm.amountInr)}
                      onClick={() =>
                        void run(
                          () =>
                            apiFetch(`/admissions/${admission.id}/deposits`, {
                              method: 'POST',
                              body: JSON.stringify({
                                amountInr: numOrUndefined(depositForm.amountInr),
                                method: depositForm.method,
                                reference: depositForm.reference || undefined,
                                notes: depositForm.notes || undefined,
                              }),
                            }),
                          'Deposit collected',
                        )
                      }
                    >
                      Collect deposit
                    </Button>
                  </div>
                </Can>
              </ContentPanel>

              <ContentPanel>
                <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Credit patient ledger</h3>
                <div style={{ display: 'flex', gap: 16, flexWrap: 'wrap', fontSize: 13, marginBottom: 8 }}>
                  <div>Limit: <strong>{formatInr(credit?.creditLimit)}</strong></div>
                  <div>Outstanding: <strong>{formatInr(credit?.outstanding)}</strong></div>
                  <div>Available: <strong>{formatInr(credit?.available)}</strong></div>
                  <div>Status: <strong>{str(credit?.status) || 'NOT_CONFIGURED'}</strong></div>
                </div>
                <Can anyOf="ipd:manage:credit">
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 8, alignItems: 'end', marginBottom: 10 }}>
                    <Input label="Credit limit (INR)" type="number" value={creditForm.creditLimit} onChange={(e) => setCreditForm({ ...creditForm, creditLimit: e.target.value })} />
                    <Select label="Credit status" value={creditForm.status} onChange={(e) => setCreditForm({ ...creditForm, status: e.target.value })}>
                      <option value="ACTIVE">ACTIVE</option>
                      <option value="BLOCKED">BLOCKED</option>
                      <option value="SUSPENDED">SUSPENDED</option>
                      <option value="CLOSED">CLOSED</option>
                    </Select>
                    <Input label="Credit notes" value={creditForm.notes} onChange={(e) => setCreditForm({ ...creditForm, notes: e.target.value })} />
                    <Button
                      loading={busy}
                      onClick={() =>
                        void run(
                          () =>
                            apiFetch(`/admissions/${admission.id}/credit-patient`, {
                              method: 'PUT',
                              body: JSON.stringify({
                                creditLimit: numOrUndefined(creditForm.creditLimit),
                                status: creditForm.status,
                                notes: creditForm.notes || undefined,
                              }),
                            }),
                          'Credit patient updated',
                        )
                      }
                    >
                      Save credit limit
                    </Button>
                  </div>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 8, alignItems: 'end', marginBottom: 10 }}>
                    <Select label="Ledger entry type" value={ledgerForm.entryType} onChange={(e) => setLedgerForm({ ...ledgerForm, entryType: e.target.value })}>
                      <option value="CHARGE">CHARGE</option>
                      <option value="PAYMENT">PAYMENT</option>
                      <option value="ADJUSTMENT">ADJUSTMENT</option>
                      <option value="REFUND">REFUND</option>
                    </Select>
                    <Input label="Ledger amount (INR)" type="number" value={ledgerForm.amountInr} onChange={(e) => setLedgerForm({ ...ledgerForm, amountInr: e.target.value })} />
                    <Input label="Ledger reference" value={ledgerForm.reference} onChange={(e) => setLedgerForm({ ...ledgerForm, reference: e.target.value })} />
                    <Input label="Ledger note" value={ledgerForm.note} onChange={(e) => setLedgerForm({ ...ledgerForm, note: e.target.value })} />
                    <Button
                      loading={busy}
                      disabled={!numOrUndefined(ledgerForm.amountInr)}
                      onClick={() =>
                        void run(
                          () =>
                            apiFetch(`/admissions/${admission.id}/credit-ledger`, {
                              method: 'POST',
                              body: JSON.stringify({
                                entryType: ledgerForm.entryType,
                                amountInr: numOrUndefined(ledgerForm.amountInr),
                                reference: ledgerForm.reference || undefined,
                                note: ledgerForm.note || undefined,
                              }),
                            }),
                          'Credit ledger entry recorded',
                        )
                      }
                    >
                      Post ledger entry
                    </Button>
                  </div>
                </Can>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Type</TableHead>
                      <TableHead>Amount</TableHead>
                      <TableHead>Balance</TableHead>
                      <TableHead>Reference</TableHead>
                      <TableHead>Recorded</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {creditEntries.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No credit ledger entries.</TableCell>
                      </TableRow>
                    ) : null}
                    {creditEntries.map((entry) => (
                      <TableRow key={str(entry.id)}>
                        <TableCell>{str(entry.entryType)}</TableCell>
                        <TableCell>{formatInr(entry.amount)}</TableCell>
                        <TableCell>{formatInr(entry.balanceAfter)}</TableCell>
                        <TableCell>{str(entry.reference) || '-'}</TableCell>
                        <TableCell>{entry.recordedAt ? formatIndianDateTime(entry.recordedAt) : '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          ) : null}

          {tab === 'Team & visits' ? (
            <Stack gap={12}>
              <ContentPanel>
                <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Treating team</h3>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Doctor</TableHead>
                      <TableHead>Role</TableHead>
                      <TableHead>Department</TableHead>
                      <TableHead>Referral</TableHead>
                      <TableHead>Actions</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {team.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No treating team members.</TableCell>
                      </TableRow>
                    ) : null}
                    {team.map((member) => (
                      <TableRow key={str(member.id)}>
                        <TableCell>{str(member.doctorName) || str(member.doctorId).slice(0, 8)}</TableCell>
                        <TableCell>{str(member.role)}</TableCell>
                        <TableCell>{str(member.department) || '-'}</TableCell>
                        <TableCell>{[member.referralFrom, member.referralReason].filter(Boolean).join(' · ') || '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="ipd:write:team">
                            {member.active ? (
                              <Button
                                size="sm"
                                variant="ghost"
                                disabled={busy}
                                onClick={() =>
                                  void run(
                                    () => apiFetch(`/admissions/${admission.id}/team/${str(member.id)}`, { method: 'DELETE' }),
                                    'Team member removed',
                                  )
                                }
                              >
                                Remove
                              </Button>
                            ) : (
                              '-'
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
                <Can anyOf="ipd:write:team">
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))', gap: 8, alignItems: 'end', marginTop: 10 }}>
                    <StaffPicker
                      apiFetch={apiFetch}
                      endpoint="/admissions/rcm/consultants"
                      value={teamDoctor}
                      onChange={setTeamDoctor}
                      label="Consultant"
                    />
                    <Select label="Team role" value={teamForm.role} onChange={(e) => setTeamForm({ ...teamForm, role: e.target.value })}>
                      <option value="ADMITTING_CONSULTANT">Admitting consultant</option>
                      <option value="TREATING_CONSULTANT">Treating consultant</option>
                      <option value="RMO">RMO</option>
                      <option value="JUNIOR_DOCTOR">Junior doctor</option>
                      <option value="CROSS_REFERRAL">Cross-referral</option>
                    </Select>
                    <Input label="Department" value={teamForm.department} onChange={(e) => setTeamForm({ ...teamForm, department: e.target.value })} />
                    <Input label="Referral from" value={teamForm.referralFrom} onChange={(e) => setTeamForm({ ...teamForm, referralFrom: e.target.value })} />
                    <Input label="Referral reason" value={teamForm.referralReason} onChange={(e) => setTeamForm({ ...teamForm, referralReason: e.target.value })} />
                    <Button
                      loading={busy}
                      disabled={teamDoctor.length === 0}
                      onClick={() =>
                        void run(
                          () =>
                            apiFetch(`/admissions/${admission.id}/team`, {
                              method: 'POST',
                              body: JSON.stringify({
                                doctorId: teamDoctor[0]?.id,
                                doctorName: teamDoctor[0]?.displayName,
                                role: teamForm.role,
                                department: teamForm.department || undefined,
                                referralFrom: teamForm.referralFrom || undefined,
                                referralReason: teamForm.referralReason || undefined,
                              }),
                            }),
                          'Team member added',
                        )
                      }
                    >
                      Add team member
                    </Button>
                  </div>
                </Can>
              </ContentPanel>

              <ContentPanel>
                <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Daily doctor visits / rounds</h3>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Date</TableHead>
                      <TableHead>Doctor</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Charge</TableHead>
                      <TableHead>Charge ID</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {visits.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No doctor visits billed.</TableCell>
                      </TableRow>
                    ) : null}
                    {visits.map((visit) => (
                      <TableRow key={str(visit.id)}>
                        <TableCell>{str(visit.visitDate)}</TableCell>
                        <TableCell>{str(visit.doctorName) || str(visit.doctorId).slice(0, 8)}</TableCell>
                        <TableCell>{str(visit.visitType)}</TableCell>
                        <TableCell>{formatInr(visit.visitCharge)}</TableCell>
                        <TableCell>{visit.chargeId ? str(visit.chargeId).slice(0, 8) : 'not posted'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
                <Can anyOf="ipd:write:team">
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))', gap: 8, alignItems: 'end', marginTop: 10 }}>
                    <StaffPicker
                      apiFetch={apiFetch}
                      endpoint="/admissions/rcm/consultants"
                      value={visitDoctor}
                      onChange={setVisitDoctor}
                      label="Visit doctor"
                    />
                    <Input label="Visit date" type="date" value={visitForm.visitDate} onChange={(e) => setVisitForm({ ...visitForm, visitDate: e.target.value })} />
                    <Select label="Visit type" value={visitForm.visitType} onChange={(e) => setVisitForm({ ...visitForm, visitType: e.target.value })}>
                      <option value="DAILY_ROUND">Daily round</option>
                      <option value="SPECIALIST_CONSULT">Specialist consult</option>
                      <option value="FOLLOW_UP">Follow-up</option>
                      <option value="CROSS_REFERRAL">Cross-referral</option>
                      <option value="RMO_ROUND">RMO round</option>
                    </Select>
                    <Input label="Visit charge (INR)" type="number" value={visitForm.visitChargeInr} onChange={(e) => setVisitForm({ ...visitForm, visitChargeInr: e.target.value })} />
                    <Input label="Visit notes" value={visitForm.notes} onChange={(e) => setVisitForm({ ...visitForm, notes: e.target.value })} />
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                      <input type="checkbox" checked={visitForm.postCharge} onChange={(e) => setVisitForm({ ...visitForm, postCharge: e.target.checked })} />
                      Post to billing
                    </label>
                    <Button
                      loading={busy}
                      onClick={() =>
                        void run(
                          () =>
                            apiFetch(`/admissions/${admission.id}/doctor-visits`, {
                              method: 'POST',
                              body: JSON.stringify({
                                doctorId: visitDoctor[0]?.id,
                                doctorName: visitDoctor[0]?.displayName,
                                visitDate: visitForm.visitDate || undefined,
                                visitType: visitForm.visitType,
                                visitChargeInr: numOrUndefined(visitForm.visitChargeInr),
                                notes: visitForm.notes || undefined,
                                postCharge: visitForm.postCharge,
                              }),
                            }),
                          'Doctor visit recorded',
                        )
                      }
                    >
                      Add doctor visit
                    </Button>
                  </div>
                </Can>
              </ContentPanel>
            </Stack>
          ) : null}

          {tab === 'Attendant pass' ? (
            <Stack gap={12}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Pass</TableHead>
                      <TableHead>Attendant</TableHead>
                      <TableHead>Relation</TableHead>
                      <TableHead>Valid until</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Actions</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {passes.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No attendant passes issued.</TableCell>
                      </TableRow>
                    ) : null}
                    {passes.map((pass) => (
                      <TableRow key={str(pass.id)}>
                        <TableCell>{str(pass.passNumber)}</TableCell>
                        <TableCell>{str(pass.attendantName)}</TableCell>
                        <TableCell>{str(pass.relationship) || '-'}</TableCell>
                        <TableCell>{pass.validUntil ? formatIndianDateTime(pass.validUntil) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={str(pass.status) === 'ACTIVE' ? 'warning' : 'neutral'}>{statusLabel(str(pass.status))}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="ipd:write:pass">
                            {str(pass.status) === 'ACTIVE' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy}
                                onClick={() =>
                                  void run(
                                    () => apiFetch(`/admissions/${admission.id}/attendant-passes/${str(pass.id)}/return`, { method: 'POST', body: '{}' }),
                                    'Attendant pass returned',
                                  )
                                }
                              >
                                Return
                              </Button>
                            ) : (
                              '-'
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
                <Can anyOf="ipd:write:pass">
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 8, alignItems: 'end', marginTop: 10 }}>
                    <Input label="Attendant name" value={passForm.attendantName} onChange={(e) => setPassForm({ ...passForm, attendantName: e.target.value })} />
                    <Input label="Relationship" value={passForm.relationship} onChange={(e) => setPassForm({ ...passForm, relationship: e.target.value })} />
                    <Input label="Phone" value={passForm.phone} onChange={(e) => setPassForm({ ...passForm, phone: e.target.value })} />
                    <Input label="ID proof type" value={passForm.idProofType} onChange={(e) => setPassForm({ ...passForm, idProofType: e.target.value })} />
                    <Input label="ID proof number" value={passForm.idProofNumber} onChange={(e) => setPassForm({ ...passForm, idProofNumber: e.target.value })} />
                    <Input label="Valid until" type="datetime-local" value={passForm.validUntil} onChange={(e) => setPassForm({ ...passForm, validUntil: e.target.value })} />
                    <Input label="Pass notes" value={passForm.notes} onChange={(e) => setPassForm({ ...passForm, notes: e.target.value })} />
                    <Button
                      loading={busy}
                      disabled={!passForm.attendantName.trim()}
                      onClick={() =>
                        void run(
                          () =>
                            apiFetch(`/admissions/${admission.id}/attendant-passes`, {
                              method: 'POST',
                              body: JSON.stringify({
                                attendantName: passForm.attendantName,
                                relationship: passForm.relationship || undefined,
                                phone: passForm.phone || undefined,
                                idProofType: passForm.idProofType || undefined,
                                idProofNumber: passForm.idProofNumber || undefined,
                                validUntil: passForm.validUntil ? new Date(passForm.validUntil).toISOString() : undefined,
                                notes: passForm.notes || undefined,
                              }),
                            }),
                          'Attendant pass issued',
                        )
                      }
                    >
                      Issue pass
                    </Button>
                  </div>
                </Can>
              </ContentPanel>
            </Stack>
          ) : null}

          {tab === 'Ward stock' ? (
            <Stack gap={12}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Item</TableHead>
                      <TableHead>Code</TableHead>
                      <TableHead>On hand</TableHead>
                      <TableHead>Unit</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {stockItems.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No ward stock items configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {stockItems.map((item) => (
                      <TableRow key={str(item.id)}>
                        <TableCell>{str(item.itemName)}</TableCell>
                        <TableCell>{str(item.itemCode)}</TableCell>
                        <TableCell>{str(item.quantityOnHand)}</TableCell>
                        <TableCell>{str(item.unit)}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
                <Can anyOf="ipd:write:ward-stock">
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 8, alignItems: 'end', marginTop: 10 }}>
                    <Select label="Ward stock item" value={stockIssueForm.itemId} onChange={(e) => setStockIssueForm({ ...stockIssueForm, itemId: e.target.value })}>
                      <option value="">Select item</option>
                      {stockItems.map((item) => (
                        <option key={str(item.id)} value={str(item.id)}>
                          {str(item.itemName)} ({str(item.quantityOnHand)} {str(item.unit)})
                        </option>
                      ))}
                    </Select>
                    <Input label="Issue quantity" type="number" value={stockIssueForm.quantity} onChange={(e) => setStockIssueForm({ ...stockIssueForm, quantity: e.target.value })} />
                    <Input label="Issue notes" value={stockIssueForm.notes} onChange={(e) => setStockIssueForm({ ...stockIssueForm, notes: e.target.value })} />
                    <Button
                      loading={busy}
                      disabled={!stockIssueForm.itemId || !numOrUndefined(stockIssueForm.quantity)}
                      onClick={() =>
                        void run(
                          () =>
                            apiFetch(`/admissions/${admission.id}/ward-stock-issues`, {
                              method: 'POST',
                              body: JSON.stringify({
                                itemId: stockIssueForm.itemId,
                                quantity: numOrUndefined(stockIssueForm.quantity),
                                notes: stockIssueForm.notes || undefined,
                              }),
                            }),
                          'Ward stock issued',
                        )
                      }
                    >
                      Issue stock
                    </Button>
                  </div>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 8, alignItems: 'end', marginTop: 12 }}>
                    <Input label="Stock item code" value={stockItemForm.itemCode} onChange={(e) => setStockItemForm({ ...stockItemForm, itemCode: e.target.value })} />
                    <Input label="Stock item name" value={stockItemForm.itemName} onChange={(e) => setStockItemForm({ ...stockItemForm, itemName: e.target.value })} />
                    <Input label="Stock category" value={stockItemForm.category} onChange={(e) => setStockItemForm({ ...stockItemForm, category: e.target.value })} />
                    <Input label="Stock unit" value={stockItemForm.unit} onChange={(e) => setStockItemForm({ ...stockItemForm, unit: e.target.value })} />
                    <Input label="Quantity on hand" type="number" value={stockItemForm.quantityOnHand} onChange={(e) => setStockItemForm({ ...stockItemForm, quantityOnHand: e.target.value })} />
                    <Input label="Reorder level" type="number" value={stockItemForm.reorderLevel} onChange={(e) => setStockItemForm({ ...stockItemForm, reorderLevel: e.target.value })} />
                    <Button
                      loading={busy}
                      disabled={!stockItemForm.itemCode.trim() || !stockItemForm.itemName.trim()}
                      onClick={() =>
                        void run(
                          () =>
                            apiFetch('/ipd/ward-stock', {
                              method: 'POST',
                              body: JSON.stringify({
                                wardId: admission.wardId || undefined,
                                itemCode: stockItemForm.itemCode,
                                itemName: stockItemForm.itemName,
                                category: stockItemForm.category || undefined,
                                unit: stockItemForm.unit || undefined,
                                quantityOnHand: numOrUndefined(stockItemForm.quantityOnHand),
                                reorderLevel: numOrUndefined(stockItemForm.reorderLevel),
                              }),
                            }).then(() => loadStock()),
                          'Ward stock item saved',
                        )
                      }
                    >
                      Save stock item
                    </Button>
                  </div>
                </Can>
              </ContentPanel>
              <ContentPanel>
                <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Issued to this admission</h3>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Item</TableHead>
                      <TableHead>Quantity</TableHead>
                      <TableHead>Issued at</TableHead>
                      <TableHead>Notes</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {stockIssues.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No ward stock issued.</TableCell>
                      </TableRow>
                    ) : null}
                    {stockIssues.map((issue) => (
                      <TableRow key={str(issue.id)}>
                        <TableCell>{str(issue.itemName)}</TableCell>
                        <TableCell>{str(issue.quantity)}</TableCell>
                        <TableCell>{issue.issuedAt ? formatIndianDateTime(issue.issuedAt) : '-'}</TableCell>
                        <TableCell>{str(issue.notes) || '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          ) : null}

          {tab === 'Estimate & print' ? (
            <Stack gap={12}>
              <ContentPanel>
                <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Estimated bill</h3>
                {estimate ? (
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 8, fontSize: 13 }}>
                    <div>Number: <strong>{str(estimate.estimateNumber)}</strong></div>
                    <div>Package: <strong>{formatInr(estimate.packageAmount)}</strong></div>
                    <div>Room: <strong>{formatInr(estimate.roomAmount)}</strong></div>
                    <div>Doctor: <strong>{formatInr(estimate.doctorAmount)}</strong></div>
                    <div>Other: <strong>{formatInr(estimate.otherAmount)}</strong></div>
                    <div>Total: <strong>{formatInr(estimate.total)}</strong></div>
                  </div>
                ) : (
                  <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No estimate generated yet.</span>
                )}
                <Can anyOf="ipd:write:payer">
                  <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginTop: 10 }}>
                    <div style={{ flex: 1 }}>
                      <Input label="Estimate notes" value={estimateNotes} onChange={(e) => setEstimateNotes(e.target.value)} />
                    </div>
                    <Button
                      loading={busy}
                      onClick={() =>
                        void run(
                          () =>
                            apiFetch(`/admissions/${admission.id}/estimate`, {
                              method: 'POST',
                              body: JSON.stringify({ notes: estimateNotes || undefined }),
                            }),
                          'Estimate generated',
                        )
                      }
                    >
                      Generate estimate
                    </Button>
                  </div>
                </Can>
              </ContentPanel>
              <ContentPanel>
                <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Print documents</h3>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                  <Button size="sm" variant="outline" onClick={() => setPrintDoc({ type: 'admission-form' })}>
                    Admission form
                  </Button>
                  <Button size="sm" variant="outline" onClick={() => setPrintDoc({ type: 'estimated-bill' })}>
                    Estimated bill
                  </Button>
                  <Button size="sm" variant="outline" onClick={() => setPrintDoc({ type: 'discharge-summary' })}>
                    Discharge summary
                  </Button>
                  <Button size="sm" variant="outline" onClick={() => setPrintDoc({ type: 'final-bill' })}>
                    Final bill
                  </Button>
                </div>
              </ContentPanel>
              <ContentPanel>
                <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Billing links</h3>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Category</TableHead>
                      <TableHead>Description</TableHead>
                      <TableHead>Amount</TableHead>
                      <TableHead>Package</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {billingLinks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No billing links yet.</TableCell>
                      </TableRow>
                    ) : null}
                    {billingLinks.map((link) => (
                      <TableRow key={str(link.id)}>
                        <TableCell>{str(link.category) || '-'}</TableCell>
                        <TableCell>{str(link.description) || '-'}</TableCell>
                        <TableCell>{formatInr(link.amount)}</TableCell>
                        <TableCell>{link.deviation ? 'Deviation' : link.includedInPackage ? 'Included' : 'Billed'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          ) : null}
        </Stack>
      </Modal>
      <PrintDocumentModal
        open={Boolean(printDoc)}
        apiFetch={apiFetch}
        admissionId={admission.id}
        documentType={printDoc?.type ?? ''}
        depositId={printDoc?.depositId}
        onClose={() => setPrintDoc(null)}
      />
    </>
  );
}
