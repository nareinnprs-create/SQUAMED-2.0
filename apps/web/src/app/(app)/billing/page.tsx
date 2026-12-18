'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  Modal,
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
import type { BadgeVariant, StatusTone } from '@squamed/ui';
import { Can } from '@/components/can';
import { formatInr, formatIndianDateTime } from '@/lib/format-inr';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { useApi } from '../../../lib/use-api';

const TABS = ['Charges', 'Invoices', 'Tariffs'];

type Row = Record<string, unknown>;

const PAYMENT_METHODS = ['cash', 'card', 'upi', 'wallet', 'cheque', 'dd', 'credit', 'insurance', 'transfer'];

const invoiceStatusVariants: Record<string, BadgeVariant> = {
  draft: 'neutral',
  unpaid: 'information',
  issued: 'information',
  partial: 'warning',
  partially_paid: 'warning',
  paid: 'success',
  cancelled: 'critical',
};

interface PatientSummary {
  id: string;
  mrn: string | null;
  firstName: string | null;
  lastName: string | null;
}

interface Charge {
  id: string;
  chargeCode: string | null;
  chargeName: string;
  category: string | null;
  quantity: number;
  unitPriceInr: number;
  totalInr: number;
  status: string;
  postedAt: string | null;
}

interface Tariff {
  id: string;
  code: string;
  name: string;
  category: string | null;
  priceInr: number;
  hsnCode?: string | null;
}

interface InvoiceView {
  id: string;
  invoiceNumber: string;
  subtotalInr: number;
  totalInr: number;
  amountPaidInr: number;
  amountDueInr: number;
  status: string;
  issuedAt: string | null;
  eInvoiceRequired?: boolean;
  taxInr?: number;
  currency?: string;
}

interface InvoiceLine {
  description: string;
  quantity: number;
  unitPriceInr: number;
  totalInr: number;
  hsnCode?: string | null;
}

interface TaxLine {
  hsnCode?: string | null;
  taxCategory?: string;
  taxableInr?: number;
  ratePct?: number;
  taxInr?: number;
  isExempt?: boolean;
}

interface CreditNote {
  id: string;
  noteNumber: string;
  amountInr: number;
  reason: string;
  status: string;
  issuedAt?: string | null;
}

interface Refund {
  id: string;
  paymentId: string;
  invoiceId: string;
  amountInr: number;
  reason: string;
  status: string;
  issuedAt?: string | null;
}

interface PaymentView {
  id: string;
  method: string;
  amountInr: number;
  reference: string | null;
  status?: string;
}

interface InvoiceDetail {
  invoice: InvoiceView;
  lines: InvoiceLine[];
  payments: PaymentView[];
  taxLines?: TaxLine[];
  creditNotes?: CreditNote[];
}

interface PackageOption {
  id?: string;
  code: string;
  name: string;
  scheme?: string | null;
  versions?: { packageVersion?: number; priceInr?: number }[];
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

interface Notice {
  tone: StatusTone;
  label: string;
}

function fullName(patient: PatientSummary): string {
  return [patient.firstName, patient.lastName].filter(Boolean).join(' ') || 'Unnamed patient';
}

export default function BillingPage() {
  const { apiFetch, isReady } = useApi();
  const [tab, setTab] = useState('Charges');

  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<Notice | null>(null);

  const [chargePatient, setChargePatient] = useState<PatientSummary | null>(null);
  const [charges, setCharges] = useState<Charge[]>([]);
  const [chargeQuery, setChargeQuery] = useState('');
  const [chargePatientResults, setChargePatientResults] = useState<PatientSummary[]>([]);
  const [searchingChargePatient, setSearchingChargePatient] = useState(false);
  const [chargeOpen, setChargeOpen] = useState(false);
  const [submittingCharge, setSubmittingCharge] = useState(false);
  const [chargeForm, setChargeForm] = useState({
    chargeCode: '',
    chargeName: '',
    quantity: '',
    unitPriceInr: '',
    reason: '',
    taxCategory: 'EXEMPT_SERVICE',
    hsnCode: '',
    packageCode: '',
  });
  const [packages, setPackages] = useState<PackageOption[]>([]);

  const [invoicePatient, setInvoicePatient] = useState<PatientSummary | null>(null);
  const [invoices, setInvoices] = useState<InvoiceView[]>([]);
  const [invoiceQuery, setInvoiceQuery] = useState('');
  const [invoicePatientResults, setInvoicePatientResults] = useState<PatientSummary[]>([]);
  const [searchingInvoicePatient, setSearchingInvoicePatient] = useState(false);
  const [invoiceOpen, setInvoiceOpen] = useState(false);
  const [invoiceType, setInvoiceType] = useState('OP');
  const [submittingInvoice, setSubmittingInvoice] = useState(false);
  const [discountInr, setDiscountInr] = useState('');
  const [discountReason, setDiscountReason] = useState('');

  const [detailOpen, setDetailOpen] = useState(false);
  const [detail, setDetail] = useState<InvoiceDetail | null>(null);
  const [paymentMethod, setPaymentMethod] = useState('card');
  const [paymentAmount, setPaymentAmount] = useState('');
  const [paymentReference, setPaymentReference] = useState('');
  const [recordingPayment, setRecordingPayment] = useState(false);
  const [cancelling, setCancelling] = useState(false);
  const [cancelReason, setCancelReason] = useState('');

  const [refunds, setRefunds] = useState<Refund[]>([]);
  const [refundForm, setRefundForm] = useState({ paymentId: '', amountInr: '', reason: '' });
  const [creditForm, setCreditForm] = useState({ amountInr: '', reason: '' });
  const [eInvoiceJson, setEInvoiceJson] = useState<Record<string, unknown> | null>(null);
  const [eInvoiceSubmissions, setEInvoiceSubmissions] = useState<Row[]>([]);
  const [eInvoiceBusy, setEInvoiceBusy] = useState(false);

  const [tariffs, setTariffs] = useState<Tariff[]>([]);
  const [tariffSearch, setTariffSearch] = useState('');
  const [tariffOpen, setTariffOpen] = useState(false);
  const [submittingTariff, setSubmittingTariff] = useState(false);
  const [tariffForm, setTariffForm] = useState({ code: '', name: '', category: '', priceInr: '', hsnCode: '' });

  const loadCharges = useCallback(async () => {
    if (!isReady || !chargePatient) return;
    try {
      const data = await apiFetch<Charge[]>(`/billing/charges?patientId=${encodeURIComponent(chargePatient.id)}`);
      setCharges(data ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load charges');
    }
  }, [apiFetch, isReady, chargePatient]);

  const loadInvoices = useCallback(async () => {
    if (!isReady || !invoicePatient) return;
    try {
      const data = await apiFetch<InvoiceView[]>(`/billing/invoices?patientId=${encodeURIComponent(invoicePatient.id)}`);
      setInvoices(data ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load invoices');
    }
  }, [apiFetch, isReady, invoicePatient]);

  const loadTariffs = useCallback(async () => {
    if (!isReady) return;
    try {
      const query = tariffSearch.trim() ? `?search=${encodeURIComponent(tariffSearch)}` : '';
      const data = await apiFetch<Tariff[]>(`/billing/tariffs${query}`);
      setTariffs(data ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load tariffs');
    }
  }, [apiFetch, isReady, tariffSearch]);

  useEffect(() => {
    if (tab === 'Charges') void loadCharges();
  }, [tab, loadCharges]);

  useEffect(() => {
    if (!isReady) return;
    apiFetch<PackageOption[]>('/billing/packages')
      .then((data) => setPackages(Array.isArray(data) ? data : []))
      .catch(() => setPackages([]));
  }, [apiFetch, isReady]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['billing', 'insurance'], loadCharges);

  useEffect(() => {
    if (tab === 'Invoices') void loadInvoices();
  }, [tab, loadInvoices]);

  useEffect(() => {
    if (tab === 'Tariffs') void loadTariffs();
  }, [tab, loadTariffs]);

  async function searchChargePatients() {
    const term = chargeQuery.trim();
    if (!term || !isReady) return;
    setSearchingChargePatient(true);
    setError(null);
    try {
      const data = await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(term)}`);
      setChargePatientResults(data ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to search patients');
      setChargePatientResults([]);
    } finally {
      setSearchingChargePatient(false);
    }
  }

  async function searchInvoicePatients() {
    const term = invoiceQuery.trim();
    if (!term || !isReady) return;
    setSearchingInvoicePatient(true);
    setError(null);
    try {
      const data = await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(term)}`);
      setInvoicePatientResults(data ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to search patients');
      setInvoicePatientResults([]);
    } finally {
      setSearchingInvoicePatient(false);
    }
  }

  async function createCharge() {
    if (!chargePatient) {
      setError('Select a patient first.');
      return;
    }
    setSubmittingCharge(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/billing/charges', {
        method: 'POST',
        body: JSON.stringify({
          patientId: chargePatient.id,
          chargeCode: chargeForm.chargeCode.trim() || undefined,
          chargeName: chargeForm.chargeName,
          quantity: Number(chargeForm.quantity),
          unitPriceInr: Number(chargeForm.unitPriceInr),
          reason: chargeForm.reason.trim(),
          taxCategory: chargeForm.taxCategory,
          hsnCode: chargeForm.hsnCode.trim() || undefined,
          packageCode: chargeForm.packageCode || undefined,
        }),
      });
      setNotice({ tone: 'success', label: 'Charge posted' });
      setChargeOpen(false);
      setChargeForm({
        chargeCode: '',
        chargeName: '',
        quantity: '',
        unitPriceInr: '',
        reason: '',
        taxCategory: 'EXEMPT_SERVICE',
        hsnCode: '',
        packageCode: '',
      });
      await loadCharges();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to post charge');
    } finally {
      setSubmittingCharge(false);
    }
  }

  async function createInvoice() {
    if (!invoicePatient) {
      setError('Select a patient first.');
      return;
    }
    setSubmittingInvoice(true);
    setError(null);
    setNotice(null);
    try {
      const data = await apiFetch<InvoiceDetail>('/billing/invoices', {
        method: 'POST',
        body: JSON.stringify({
          patientId: invoicePatient.id,
          invoiceType,
          discountInr: discountInr.trim() !== '' ? Number(discountInr) : undefined,
          discountReason: discountReason.trim() || undefined,
        }),
      });
      setNotice({ tone: 'success', label: 'Invoice created' });
      setInvoiceOpen(false);
      setDiscountInr('');
      setDiscountReason('');
      setDetail(data);
      setPaymentAmount(data.invoice.amountDueInr ? String(data.invoice.amountDueInr) : '0');
      setPaymentMethod('card');
      setCancelReason('');
      setPaymentReference('');
      setRefunds([]);
      setRefundForm({ paymentId: '', amountInr: '', reason: '' });
      setCreditForm({ amountInr: '', reason: '' });
      setEInvoiceJson(null);
      setEInvoiceSubmissions([]);
      setDetailOpen(true);
      await loadInvoices();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to create invoice');
    } finally {
      setSubmittingInvoice(false);
    }
  }

  async function addTariff() {
    setSubmittingTariff(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/billing/tariffs', {
        method: 'POST',
        body: JSON.stringify({
          code: tariffForm.code,
          name: tariffForm.name,
          category: tariffForm.category.trim() || undefined,
          priceInr: Number(tariffForm.priceInr),
          hsnCode: tariffForm.hsnCode.trim() || undefined,
        }),
      });
      setNotice({ tone: 'success', label: 'Tariff added' });
      setTariffOpen(false);
      setTariffForm({ code: '', name: '', category: '', priceInr: '', hsnCode: '' });
      await loadTariffs();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to add tariff');
    } finally {
      setSubmittingTariff(false);
    }
  }

  async function refreshDetail(invoiceId: string) {
    const updated = await apiFetch<InvoiceDetail>(`/billing/invoices/${invoiceId}`);
    setDetail(updated);
    setPaymentAmount(updated.invoice.amountDueInr ? String(updated.invoice.amountDueInr) : '0');
    const refundList = await apiFetch<Refund[]>('/billing/refunds').catch(() => [] as Refund[]);
    setRefunds(Array.isArray(refundList) ? refundList.filter((row) => row.invoiceId === invoiceId) : []);
    return updated;
  }

  async function openInvoice(invoice: InvoiceView) {
    setDetailOpen(true);
    setDetail(null);
    setCancelReason('');
    setError(null);
    setEInvoiceJson(null);
    setEInvoiceSubmissions([]);
    setRefundForm({ paymentId: '', amountInr: '', reason: '' });
    setCreditForm({ amountInr: '', reason: '' });
    setPaymentReference('');
    try {
      const data = await refreshDetail(invoice.id);
      setPaymentMethod('card');
      const submissions = await apiFetch<Row[]>(`/billing/invoices/${invoice.id}/e-invoice/submissions`).catch(() => [] as Row[]);
      setEInvoiceSubmissions(Array.isArray(submissions) ? submissions : []);
      void data;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load invoice');
    }
  }

  async function recordPayment() {
    if (!detail) return;
    setRecordingPayment(true);
    setError(null);
    try {
      const data = await apiFetch<PaymentView>(`/billing/invoices/${detail.invoice.id}/payments`, {
        method: 'POST',
        body: JSON.stringify({
          method: paymentMethod,
          amountInr: Number(paymentAmount),
          reference: paymentReference.trim() || undefined,
        }),
      });
      setNotice({ tone: 'success', label: `Payment recorded (${formatInr(data.amountInr)})` });
      setPaymentReference('');
      await refreshDetail(detail.invoice.id);
      await loadInvoices();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record payment');
    } finally {
      setRecordingPayment(false);
    }
  }

  async function cancelInvoice() {
    if (!detail) return;
    setCancelling(true);
    setError(null);
    try {
      await apiFetch(`/billing/invoices/${detail.invoice.id}/cancel`, {
        method: 'POST',
        body: JSON.stringify({ reason: cancelReason }),
      });
      setNotice({ tone: 'success', label: 'Invoice cancelled' });
      await refreshDetail(detail.invoice.id);
      await loadInvoices();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to cancel invoice');
    } finally {
      setCancelling(false);
    }
  }

  async function issueCreditNote() {
    if (!detail) return;
    setError(null);
    try {
      await apiFetch(`/billing/invoices/${detail.invoice.id}/credit-notes`, {
        method: 'POST',
        body: JSON.stringify({ amountInr: Number(creditForm.amountInr), reason: creditForm.reason.trim() }),
      });
      setNotice({ tone: 'success', label: 'Credit note / adjustment issued' });
      setCreditForm({ amountInr: '', reason: '' });
      await refreshDetail(detail.invoice.id);
      await loadInvoices();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to issue credit note');
    }
  }

  async function refundPayment() {
    if (!detail || !refundForm.paymentId) return;
    setError(null);
    try {
      await apiFetch(`/billing/payments/${encodeURIComponent(refundForm.paymentId)}/refund`, {
        method: 'POST',
        body: JSON.stringify({ amountInr: Number(refundForm.amountInr), reason: refundForm.reason.trim() }),
      });
      setNotice({ tone: 'success', label: 'Refund issued' });
      setRefundForm({ paymentId: '', amountInr: '', reason: '' });
      await refreshDetail(detail.invoice.id);
      await loadInvoices();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to issue refund');
    }
  }

  async function generateEInvoice() {
    if (!detail) return;
    setEInvoiceBusy(true);
    setError(null);
    try {
      const data = await apiFetch<Record<string, unknown>>(`/billing/invoices/${detail.invoice.id}/e-invoice`);
      setEInvoiceJson(data);
      setNotice({ tone: 'success', label: 'E-invoice JSON generated' });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to generate e-invoice');
    } finally {
      setEInvoiceBusy(false);
    }
  }

  async function sendEInvoice() {
    if (!detail) return;
    setEInvoiceBusy(true);
    setError(null);
    try {
      const result = await apiFetch<Row>(`/billing/invoices/${detail.invoice.id}/e-invoice/send`, {
        method: 'POST',
        body: JSON.stringify({ mode: 'sandbox' }),
      });
      setNotice({ tone: 'success', label: `E-invoice sandbox submission: ${String(result.status ?? 'sent')}` });
      const submissions = await apiFetch<Row[]>(`/billing/invoices/${detail.invoice.id}/e-invoice/submissions`).catch(() => [] as Row[]);
      setEInvoiceSubmissions(Array.isArray(submissions) ? submissions : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to send e-invoice');
    } finally {
      setEInvoiceBusy(false);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Billing')}
        description={t('Manage charges, invoices and tariff master data.')}
        actions={
          <Can anyOf="billing:write:invoice">
            <Button size="sm" variant="outline" onClick={() => { setError(null); setChargeOpen(true); }}>
              {t('New charge')}
            </Button>
            <Button size="sm" onClick={() => { setError(null); setInvoiceOpen(true); }}>
              {t('New invoice')}
            </Button>
          </Can>
        }
      />

      {notice ? <StatusIndicator tone={notice.tone} label={notice.label} /> : null}
      {error ? <StatusIndicator tone="critical" label={error} /> : null}

      <div style={{ height: 16 }} />

      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
        {TABS.map((name) => (
          <button
            key={name}
            type="button"
            onClick={() => setTab(name)}
            style={{
              padding: '7px 14px',
              border: '1px solid var(--sq-border)',
              borderRadius: 8,
              background: tab === name ? 'var(--sq-primary-soft)' : 'var(--sq-surface)',
              // Contrast: --sq-primary on --sq-primary-soft is 3.88:1 at 13px; the tint alone marks the active tab.
            color: 'var(--sq-fg)',
              fontWeight: 600,
              fontSize: 13,
              fontFamily: 'inherit',
              cursor: 'pointer',
            }}
          >
            {name}
          </button>
        ))}
      </div>

      <div style={{ height: 16 }} />

      {tab === 'Charges' ? (
        <Stack gap={12}>
          <Stack direction="row" gap={8} align="flex-end" wrap>
            <div style={{ flex: 1, minWidth: 240 }}>
              <Input
                label={t('Find patient')}
                placeholder={t('Name, MRN, phone...')}
                value={chargeQuery}
                onChange={(e) => setChargeQuery(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') void searchChargePatients();
                }}
              />
            </div>
            <Button variant="outline" loading={searchingChargePatient} onClick={() => void searchChargePatients()}>
              {t('Search')}
            </Button>
          </Stack>

          {chargePatientResults.length > 0 ? (
            <Stack gap={4}>
              {chargePatientResults.map((patient) => (
                <button
                  key={patient.id}
                  type="button"
                  onClick={() => {
                    setChargePatient(patient);
                    setChargePatientResults([]);
                    setChargeQuery('');
                  }}
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    gap: 12,
                    width: '100%',
                    padding: '8px 10px',
                    border: '1px solid var(--sq-border)',
                    borderRadius: 8,
                    background: 'var(--sq-surface)',
                    color: 'var(--sq-fg)',
                    textAlign: 'left',
                    fontFamily: 'inherit',
                    fontSize: 14,
                    cursor: 'pointer',
                  }}
                >
                  <strong>{fullName(patient)}</strong>
                  <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>MRN {patient.mrn ?? '—'}</span>
                </button>
              ))}
            </Stack>
          ) : null}

          {chargePatient ? (
            <StatusIndicator tone="success" label={`Patient: ${fullName(chargePatient)}`} />
          ) : null}

          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Code')}</TableHead>
                  <TableHead>{t('Name')}</TableHead>
                  <TableHead>{t('Category')}</TableHead>
                  <TableHead>{t('Qty')}</TableHead>
                  <TableHead>{t('Unit price')}</TableHead>
                  <TableHead>{t('Total')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>Posted</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {charges.length === 0 ? (
                  <TableRow>
                    <TableCell>No charges for this patient.</TableCell>
                  </TableRow>
                ) : (
                  charges.map((c) => (
                    <TableRow key={c.id}>
                      <TableCell>{c.chargeCode ?? '—'}</TableCell>
                      <TableCell>
                        <strong>{c.chargeName}</strong>
                      </TableCell>
                      <TableCell>{c.category ?? '—'}</TableCell>
                      <TableCell>{c.quantity}</TableCell>
                      <TableCell>{formatInr(c.unitPriceInr)}</TableCell>
                      <TableCell>{formatInr(c.totalInr)}</TableCell>
                      <TableCell>
                        <Badge variant="neutral">{c.status}</Badge>
                      </TableCell>
                      <TableCell>{c.postedAt ? formatIndianDateTime(c.postedAt) : '—'}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Invoices' ? (
        <Stack gap={12}>
          <Stack direction="row" gap={8} align="flex-end" wrap>
            <div style={{ flex: 1, minWidth: 240 }}>
              <Input
                label={t('Find patient')}
                placeholder={t('Name, MRN, phone...')}
                value={invoiceQuery}
                onChange={(e) => setInvoiceQuery(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') void searchInvoicePatients();
                }}
              />
            </div>
            <Button variant="outline" loading={searchingInvoicePatient} onClick={() => void searchInvoicePatients()}>
              {t('Search')}
            </Button>
          </Stack>

          {invoicePatientResults.length > 0 ? (
            <Stack gap={4}>
              {invoicePatientResults.map((patient) => (
                <button
                  key={patient.id}
                  type="button"
                  onClick={() => {
                    setInvoicePatient(patient);
                    setInvoicePatientResults([]);
                    setInvoiceQuery('');
                  }}
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    gap: 12,
                    width: '100%',
                    padding: '8px 10px',
                    border: '1px solid var(--sq-border)',
                    borderRadius: 8,
                    background: 'var(--sq-surface)',
                    color: 'var(--sq-fg)',
                    textAlign: 'left',
                    fontFamily: 'inherit',
                    fontSize: 14,
                    cursor: 'pointer',
                  }}
                >
                  <strong>{fullName(patient)}</strong>
                  <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>MRN {patient.mrn ?? '—'}</span>
                </button>
              ))}
            </Stack>
          ) : null}

          {invoicePatient ? (
            <StatusIndicator tone="success" label={`Patient: ${fullName(invoicePatient)}`} />
          ) : null}

          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Invoice #</TableHead>
                  <TableHead>{t('Total')}</TableHead>
                  <TableHead>{t('Paid')}</TableHead>
                  <TableHead>{t('Due')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Issued')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {invoices.length === 0 ? (
                  <TableRow>
                    <TableCell>No invoices for this patient.</TableCell>
                  </TableRow>
                ) : (
                  invoices.map((inv) => (
                    <TableRow key={inv.id}>
                      <TableCell>
                        <strong>{inv.invoiceNumber}</strong>
                      </TableCell>
                      <TableCell>{formatInr(inv.totalInr)}</TableCell>
                      <TableCell>{formatInr(inv.amountPaidInr)}</TableCell>
                      <TableCell>{formatInr(inv.amountDueInr)}</TableCell>
                      <TableCell>
                        <Badge variant={invoiceStatusVariants[inv.status] ?? 'neutral'}>{inv.status}</Badge>
                      </TableCell>
                      <TableCell>{inv.issuedAt ? formatIndianDateTime(inv.issuedAt) : '—'}</TableCell>
                      <TableCell>
                        <Button size="sm" variant="outline" onClick={() => void openInvoice(inv)}>
                          View
                        </Button>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Tariffs' ? (
        <Stack gap={12}>
          <Stack direction="row" gap={8} align="flex-end" wrap>
            <div style={{ width: 320 }}>
              <Input
                label="Search tariffs"
                placeholder="Code, name or category..."
                value={tariffSearch}
                onChange={(e) => setTariffSearch(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') void loadTariffs();
                }}
              />
            </div>
            <Button variant="outline" onClick={() => void loadTariffs()}>{t('Search')}</Button>
            <div style={{ flex: 1 }} />
            <Can anyOf="billing:write:invoice">
              <Button onClick={() => { setError(null); setTariffOpen(true); }}>{t('Add tariff')}</Button>
            </Can>
          </Stack>

          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Code')}</TableHead>
                  <TableHead>{t('Name')}</TableHead>
                  <TableHead>{t('Category')}</TableHead>
                  <TableHead>{t('HSN/SAC')}</TableHead>
                  <TableHead>Price (₹)</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {tariffs.length === 0 ? (
                  <TableRow>
                    <TableCell>No tariffs.</TableCell>
                  </TableRow>
                ) : (
                  tariffs.map((t) => (
                    <TableRow key={t.id}>
                      <TableCell>{t.code}</TableCell>
                      <TableCell>
                        <strong>{t.name}</strong>
                      </TableCell>
                      <TableCell>{t.category ?? '—'}</TableCell>
                      <TableCell>{t.hsnCode ?? '—'}</TableCell>
                      <TableCell>{formatInr(t.priceInr)}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      <Modal
        open={chargeOpen}
        onClose={() => setChargeOpen(false)}
        title={t('New charge')}
        description={chargePatient ? `For ${fullName(chargePatient)}` : 'Select a patient first'}
        footer={
          <>
            <Button variant="outline" onClick={() => setChargeOpen(false)}>{t('Cancel')}</Button>
            <Button
              loading={submittingCharge}
              onClick={() => void createCharge()}
              disabled={
                !chargePatient ||
                !chargeForm.chargeName.trim() ||
                !chargeForm.reason.trim() ||
                !(Number(chargeForm.quantity) > 0) ||
                (!chargeForm.packageCode && (chargeForm.unitPriceInr === '' || Number(chargeForm.unitPriceInr) < 0))
              }
            >
              Post charge
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input
            label="Charge code"
            value={chargeForm.chargeCode}
            onChange={(e) => setChargeForm({ ...chargeForm, chargeCode: e.target.value })}
          />
          <Input
            label="Charge name"
            value={chargeForm.chargeName}
            onChange={(e) => setChargeForm({ ...chargeForm, chargeName: e.target.value })}
          />
          <Select
            label="Package (optional)"
            value={chargeForm.packageCode}
            onChange={(e) => {
              const code = e.target.value;
              const pkg = packages.find((entry) => entry.code === code);
              const price = pkg?.versions?.[0]?.priceInr;
              setChargeForm({
                ...chargeForm,
                packageCode: code,
                chargeCode: code || chargeForm.chargeCode,
                chargeName: pkg?.name ?? chargeForm.chargeName,
                unitPriceInr: price != null ? String(price) : chargeForm.unitPriceInr,
              });
            }}
          >
            <option value="">No package</option>
            {packages.map((pkg) => (
              <option key={pkg.code} value={pkg.code}>
                {pkg.code} — {pkg.name} {pkg.scheme ? `(${pkg.scheme})` : ''}
              </option>
            ))}
          </Select>
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Select
                label="Tax category"
                value={chargeForm.taxCategory}
                onChange={(e) => setChargeForm({ ...chargeForm, taxCategory: e.target.value })}
              >
                <option value="EXEMPT_SERVICE">Exempt healthcare service</option>
                <option value="GOODS_GST_5">Goods GST 5%</option>
                <option value="GOODS_GST_12">Goods GST 12%</option>
              </Select>
            </div>
            <div style={{ flex: 1 }}>
              <Input
                label={t('HSN/SAC')}
                value={chargeForm.hsnCode}
                onChange={(e) => setChargeForm({ ...chargeForm, hsnCode: e.target.value })}
              />
            </div>
          </Stack>
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input
                label={t('Quantity')}
                type="number"
                min={1}
                value={chargeForm.quantity}
                onChange={(e) => setChargeForm({ ...chargeForm, quantity: e.target.value })}
              />
            </div>
            <div style={{ flex: 1 }}>
              <Input
                label="Unit price (₹)"
                type="number"
                min={0}
                value={chargeForm.unitPriceInr}
                onChange={(e) => setChargeForm({ ...chargeForm, unitPriceInr: e.target.value })}
              />
            </div>
          </Stack>
          <Input
            label={t('Reason')}
            value={chargeForm.reason}
            onChange={(e) => setChargeForm({ ...chargeForm, reason: e.target.value })}
          />
        </Stack>
      </Modal>

      <Modal
        open={invoiceOpen}
        onClose={() => setInvoiceOpen(false)}
        title={t('New invoice')}
        description={invoicePatient ? `For ${fullName(invoicePatient)}` : 'Select a patient first'}
        footer={
          <>
            <Button variant="outline" onClick={() => setInvoiceOpen(false)}>{t('Cancel')}</Button>
            <Button
              loading={submittingInvoice}
              onClick={() => void createInvoice()}
              disabled={!invoicePatient || Number(discountInr) > 0 && !discountReason.trim()}
            >
              Create invoice
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <StatusIndicator tone="success" label={invoicePatient ? fullName(invoicePatient) : 'No patient selected'} />
          <Select label="Invoice type" value={invoiceType} onChange={(e) => setInvoiceType(e.target.value)}>
            <option value="OP">Outpatient (OP)</option>
            <option value="IP">Inpatient (IP)</option>
          </Select>
          <Input
            label="Discount (₹)"
            type="number"
            min={0}
            value={discountInr}
            onChange={(e) => setDiscountInr(e.target.value)}
          />
          {Number(discountInr) > 0 ? (
            <Input
              label="Discount reason"
              value={discountReason}
              onChange={(e) => setDiscountReason(e.target.value)}
            />
          ) : null}
        </Stack>
      </Modal>

      <Modal
        open={detailOpen}
        onClose={() => setDetailOpen(false)}
        title={detail ? `Invoice ${detail.invoice.invoiceNumber}` : 'Invoice'}
        description={detail ? `${detail.invoice.status}` : undefined}
        size="lg"
        footer={null}
      >
        {error ? <StatusIndicator tone="critical" label={error} /> : null}
        {detail ? (
          <Stack gap={14}>
            <Stack direction="row" gap={16} wrap>
              <span>{t('Total')} <strong>{formatInr(detail.invoice.totalInr)}</strong></span>
              <span>{t('Paid')} <strong>{formatInr(detail.invoice.amountPaidInr)}</strong></span>
              <span>{t('Due')} <strong>{formatInr(detail.invoice.amountDueInr)}</strong></span>
              <Badge variant={invoiceStatusVariants[detail.invoice.status] ?? 'neutral'}>{detail.invoice.status}</Badge>
              {detail.invoice.eInvoiceRequired ? <Badge variant="warning">E-invoice required</Badge> : null}
            </Stack>

            <div>
              <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>LINES</div>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Item')}</TableHead>
                    <TableHead>{t('HSN/SAC')}</TableHead>
                    <TableHead>{t('Qty')}</TableHead>
                    <TableHead>{t('Unit price')}</TableHead>
                    <TableHead>{t('Total')}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {detail.lines.length === 0 ? (
                    <TableRow>
                      <TableCell>No lines.</TableCell>
                    </TableRow>
                  ) : (
                    detail.lines.map((line, index) => (
                      <TableRow key={`${line.description}-${index}`}>
                        <TableCell>{line.description}</TableCell>
                        <TableCell>{line.hsnCode ?? '—'}</TableCell>
                        <TableCell>{line.quantity}</TableCell>
                        <TableCell>{formatInr(line.unitPriceInr)}</TableCell>
                        <TableCell>{formatInr(line.totalInr)}</TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </div>

            <div>
              <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>TAX LINES (GST)</div>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('HSN/SAC')}</TableHead>
                    <TableHead>{t('Category')}</TableHead>
                    <TableHead>Taxable (₹)</TableHead>
                    <TableHead>Rate %</TableHead>
                    <TableHead>Tax (₹)</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {(detail.taxLines ?? []).length === 0 ? (
                    <TableRow>
                      <TableCell>No tax lines.</TableCell>
                    </TableRow>
                  ) : (
                    (detail.taxLines ?? []).map((line, index) => (
                      <TableRow key={`${line.hsnCode ?? 'tax'}-${index}`}>
                        <TableCell>{line.hsnCode ?? '—'}</TableCell>
                        <TableCell>{line.taxCategory ?? '—'}</TableCell>
                        <TableCell>{formatInr(line.taxableInr ?? 0)}</TableCell>
                        <TableCell>{line.ratePct ?? 0}%</TableCell>
                        <TableCell>{formatInr(line.taxInr ?? 0)}</TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </div>

            <div>
              <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>PAYMENTS</div>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Method')}</TableHead>
                    <TableHead>{t('Amount')}</TableHead>
                    <TableHead>{t('Reference')}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {detail.payments.length === 0 ? (
                    <TableRow>
                      <TableCell>No payments yet.</TableCell>
                    </TableRow>
                  ) : (
                    detail.payments.map((p) => (
                      <TableRow key={p.id}>
                        <TableCell>{p.method}</TableCell>
                        <TableCell>{formatInr(p.amountInr)}</TableCell>
                        <TableCell>{p.reference ?? '—'}</TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </div>

            {detail.invoice.status !== 'cancelled' && detail.invoice.amountDueInr > 0 ? (
              <Stack gap={10}>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)' }}>RECORD PAYMENT</div>
                <Stack direction="row" gap={8} wrap>
                  <div style={{ width: 180 }}>
                    <Select label={t('Method')} value={paymentMethod} onChange={(e) => setPaymentMethod(e.target.value)}>
                      {PAYMENT_METHODS.map((m) => (
                        <option key={m} value={m}>
                          {m.toUpperCase()}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 160 }}>
                    <Input
                      label="Amount (₹)"
                      type="number"
                      min={0}
                      value={paymentAmount}
                      onChange={(e) => setPaymentAmount(e.target.value)}
                    />
                  </div>
                  <div style={{ width: 180 }}>
                    <Input
                      label="Payment reference"
                      placeholder="UPI/cheque/DD ref"
                      value={paymentReference}
                      onChange={(e) => setPaymentReference(e.target.value)}
                    />
                  </div>
                  <div style={{ alignSelf: 'flex-end' }}>
                    <Can anyOf="billing:collect:payment">
                      <Button
                        loading={recordingPayment}
                        disabled={!(Number(paymentAmount) > 0) || Number(paymentAmount) > detail.invoice.amountDueInr}
                        onClick={() => void recordPayment()}
                      >
                        {t('Record payment')}
                      </Button>
                    </Can>
                  </div>
                </Stack>
              </Stack>
            ) : null}

            {refunds.length > 0 ? (
              <div>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>REFUNDS</div>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>{t('Amount')}</TableHead>
                      <TableHead>{t('Reason')}</TableHead>
                      <TableHead>{t('Status')}</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {refunds.map((refund) => (
                      <TableRow key={refund.id}>
                        <TableCell>{formatInr(refund.amountInr)}</TableCell>
                        <TableCell>{refund.reason}</TableCell>
                        <TableCell>{refund.status}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </div>
            ) : null}

            {(detail.creditNotes ?? []).length > 0 ? (
              <div>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>CREDIT NOTES / ADJUSTMENTS</div>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Note #</TableHead>
                      <TableHead>{t('Amount')}</TableHead>
                      <TableHead>{t('Reason')}</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {(detail.creditNotes ?? []).map((note) => (
                      <TableRow key={note.id}>
                        <TableCell>{note.noteNumber}</TableCell>
                        <TableCell>{formatInr(note.amountInr)}</TableCell>
                        <TableCell>{note.reason}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </div>
            ) : null}

            <Can anyOf="billing:approve:creditnote">
              {detail.invoice.status !== 'cancelled' ? (
                <Stack gap={10}>
                  <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)' }}>REFUND / ADJUSTMENT</div>
                  {detail.payments.length > 0 ? (
                    <Stack direction="row" gap={8} wrap align="flex-end">
                      <div style={{ width: 200 }}>
                        <Select
                          label="Refund payment"
                          value={refundForm.paymentId}
                          onChange={(e) => setRefundForm({ ...refundForm, paymentId: e.target.value })}
                        >
                          <option value="">Select payment</option>
                          {detail.payments.map((payment) => (
                            <option key={payment.id} value={payment.id}>
                              {payment.method} — {formatInr(payment.amountInr)} ({payment.status ?? 'completed'})
                            </option>
                          ))}
                        </Select>
                      </div>
                      <div style={{ width: 140 }}>
                        <Input
                          label="Refund amount (₹)"
                          type="number"
                          min={0}
                          value={refundForm.amountInr}
                          onChange={(e) => setRefundForm({ ...refundForm, amountInr: e.target.value })}
                        />
                      </div>
                      <div style={{ width: 200 }}>
                        <Input
                          label="Refund reason"
                          value={refundForm.reason}
                          onChange={(e) => setRefundForm({ ...refundForm, reason: e.target.value })}
                        />
                      </div>
                      <Button
                        variant="outline"
                        disabled={!refundForm.paymentId || !(Number(refundForm.amountInr) > 0) || !refundForm.reason.trim()}
                        onClick={() => void refundPayment()}
                      >
                        Issue refund
                      </Button>
                    </Stack>
                  ) : null}
                  <Stack direction="row" gap={8} wrap align="flex-end">
                    <div style={{ width: 160 }}>
                      <Input
                        label="Credit note amount (₹)"
                        type="number"
                        min={0}
                        value={creditForm.amountInr}
                        onChange={(e) => setCreditForm({ ...creditForm, amountInr: e.target.value })}
                      />
                    </div>
                    <div style={{ flex: 1, minWidth: 180 }}>
                      <Input
                        label="Credit note reason"
                        value={creditForm.reason}
                        onChange={(e) => setCreditForm({ ...creditForm, reason: e.target.value })}
                      />
                    </div>
                    <Button
                      variant="outline"
                      disabled={!(Number(creditForm.amountInr) > 0) || !creditForm.reason.trim()}
                      onClick={() => void issueCreditNote()}
                    >
                      Issue credit note
                    </Button>
                  </Stack>
                </Stack>
              ) : null}
            </Can>

            <div>
              <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>E-INVOICE (IRP SANDBOX)</div>
              <Stack direction="row" gap={8} wrap align="flex-end">
                <Button variant="outline" loading={eInvoiceBusy} onClick={() => void generateEInvoice()}>
                  Generate e-invoice JSON
                </Button>
                {eInvoiceJson ? (
                  <Button
                    variant="outline"
                    onClick={() =>
                      downloadFile(`e-invoice-${detail.invoice.invoiceNumber}.json`, JSON.stringify(eInvoiceJson, null, 2), 'application/json')
                    }
                  >
                    Download e-invoice JSON
                  </Button>
                ) : null}
                <Can anyOf="billing:write:invoice">
                  <Button loading={eInvoiceBusy} onClick={() => void sendEInvoice()}>
                    Send to IRP (sandbox)
                  </Button>
                </Can>
              </Stack>
              {eInvoiceJson ? (
                <pre style={{ fontSize: 12, overflow: 'auto', maxHeight: 220, padding: 8, border: '1px solid var(--sq-border)', borderRadius: 8 }}>
                  {JSON.stringify(eInvoiceJson, null, 2)}
                </pre>
              ) : null}
              {eInvoiceSubmissions.length > 0 ? (
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>{t('Mode')}</TableHead>
                      <TableHead>{t('Status')}</TableHead>
                      <TableHead>IRN</TableHead>
                      <TableHead>Ack no</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {eInvoiceSubmissions.map((submission, index) => (
                      <TableRow key={String(submission.id ?? index)}>
                        <TableCell>{String(submission.mode ?? '')}</TableCell>
                        <TableCell>{String(submission.status ?? '')}</TableCell>
                        <TableCell>{String(submission.irn ?? '—')}</TableCell>
                        <TableCell>{String(submission.ackNo ?? '—')}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              ) : null}
            </div>

            {detail.invoice.status !== 'cancelled' && detail.invoice.amountPaidInr === 0 ? (
              <Can anyOf="billing:write:invoice">
                <div>
                  <Input
                    label="Cancellation reason"
                    value={cancelReason}
                    onChange={(e) => setCancelReason(e.target.value)}
                  />
                  <div style={{ marginTop: 8 }}>
                    <Button variant="danger" loading={cancelling} onClick={() => void cancelInvoice()}>
                      Cancel invoice
                    </Button>
                  </div>
                </div>
              </Can>
            ) : null}
          </Stack>
        ) : error ? null : (
          <StatusIndicator tone="information" label="Loading invoice..." />
        )}
      </Modal>

      <Modal
        open={tariffOpen}
        onClose={() => setTariffOpen(false)}
        title={t('Add tariff')}
        description="Register a tariff item."
        footer={
          <>
            <Button variant="outline" onClick={() => setTariffOpen(false)}>{t('Cancel')}</Button>
            <Button
              loading={submittingTariff}
              disabled={!tariffForm.code.trim() || !tariffForm.name.trim() || tariffForm.priceInr === '' || Number(tariffForm.priceInr) < 0}
              onClick={() => void addTariff()}
            >
              {t('Add')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input
            label={t('Code')}
            value={tariffForm.code}
            onChange={(e) => setTariffForm({ ...tariffForm, code: e.target.value })}
          />
          <Input
            label={t('Name')}
            value={tariffForm.name}
            onChange={(e) => setTariffForm({ ...tariffForm, name: e.target.value })}
          />
          <Input
            label={t('Category')}
            value={tariffForm.category}
            onChange={(e) => setTariffForm({ ...tariffForm, category: e.target.value })}
          />
          <Input
            label="Tariff HSN/SAC"
            value={tariffForm.hsnCode}
            onChange={(e) => setTariffForm({ ...tariffForm, hsnCode: e.target.value })}
          />
          <Input
            label="Price (₹)"
            type="number"
            min={0}
            value={tariffForm.priceInr}
            onChange={(e) => setTariffForm({ ...tariffForm, priceInr: e.target.value })}
          />
        </Stack>
      </Modal>
    </div>
  );
}
