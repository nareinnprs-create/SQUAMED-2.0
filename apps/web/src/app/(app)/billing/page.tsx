'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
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
import { statusLabel } from '@/lib/labels';
import { Can } from '@/components/can';
import { DataTable } from '@/components/data-table';
import { formatInr, formatIndianDateTime, localDate } from '@/lib/format-inr';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { useApi } from '../../../lib/use-api';
import { BillingDoctorPicker } from './doctor-picker';
import { PrintViewModal } from './print-view';

const TABS = ['Charges', 'Invoices', 'Tariffs', 'Packages', 'Price lists', 'Payouts', 'Compliance', 'Collections', 'Credit'];

type Row = Record<string, unknown>;

function asRows(value: unknown): Row[] {
  return Array.isArray(value) ? (value as Row[]) : [];
}

const PAYMENT_METHODS = ['cash', 'card', 'upi', 'rupay', 'nach', 'neft', 'rtgs', 'wallet', 'cheque', 'dd', 'credit', 'insurance', 'transfer'];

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
  visitId?: string | null;
  encounterId?: string | null;
}

interface InvoiceVisitOption {
  id: string;
  visitNumber: string;
  visitType: string;
  status: string;
}

interface InvoiceEncounterOption {
  encounterId: string;
  date?: string | null;
  type?: string | null;
  reason?: string | null;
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
  description?: string | null;
  inclusions?: string | null;
  exclusions?: string | null;
  packageType?: string | null;
  isActive?: boolean;
  versions?: { id?: string; packageVersion?: number; priceInr?: number }[];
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
  const [loading, setLoading] = useState(false);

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
  const [invoiceVisitId, setInvoiceVisitId] = useState('');
  const [invoiceEncounterId, setInvoiceEncounterId] = useState('');
  const [invoiceVisits, setInvoiceVisits] = useState<InvoiceVisitOption[]>([]);
  const [invoiceEncounters, setInvoiceEncounters] = useState<InvoiceEncounterOption[]>([]);
  const [activeVisitId, setActiveVisitId] = useState<string | null>(null);
  const [activeVisitNumber, setActiveVisitNumber] = useState<string | null>(null);
  const [invoiceCharges, setInvoiceCharges] = useState<Charge[]>([]);
  const [invoiceContextLoading, setInvoiceContextLoading] = useState(false);
  const deepLinkRef = useRef(false);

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

  // M16/E4: package builder + payer price lists.
  const [packageForm, setPackageForm] = useState({
    code: '',
    name: '',
    scheme: '',
    packageType: 'GENERAL',
    description: '',
    inclusions: '',
    exclusions: '',
    priceInr: '',
    effectiveFrom: '',
  });
  const [packageEditCode, setPackageEditCode] = useState('');
  const [packageVersionForm, setPackageVersionForm] = useState({ packageCode: '', priceInr: '', effectiveFrom: '' });

  const [priceLists, setPriceLists] = useState<Row[]>([]);
  const [priceListForm, setPriceListForm] = useState({ name: '', payerClass: 'general', scheme: '', effectiveFrom: '', effectiveTo: '' });
  const [selectedPriceListId, setSelectedPriceListId] = useState('');
  const [priceItemForm, setPriceItemForm] = useState({
    code: '',
    name: '',
    category: '',
    procedureCode: '',
    priceInr: '',
    hsnSac: '',
    taxCategory: 'EXEMPT_SERVICE',
  });
  const [priceResolveForm, setPriceResolveForm] = useState({ code: '', payerClass: 'general', scheme: '' });
  const [priceResolution, setPriceResolution] = useState<Row | null>(null);

  // M18: doctor payouts + share rules.
  const [doctorRules, setDoctorRules] = useState<Row[]>([]);
  const [doctorPayouts, setDoctorPayouts] = useState<Row[]>([]);
  const [doctorRuleForm, setDoctorRuleForm] = useState({
    doctorId: '',
    doctorName: '',
    serviceCode: '',
    category: '',
    sharePct: '30',
    tdsPct: '10',
    consultantGstin: '',
    gstRatePct: '0',
    gstApplicable: false,
  });
  const [doctorPayoutForm, setDoctorPayoutForm] = useState({
    doctorId: '',
    doctorName: '',
    period: '',
    serviceCode: '',
    grossAmountInr: '',
    sharePct: '',
    tdsPct: '',
    note: '',
  });

  // H4/M18: compliance, e-way bills, refund approval matrix, IRP status.
  const [hsnCodes, setHsnCodes] = useState<Row[]>([]);
  const [hsnQuery, setHsnQuery] = useState('');
  const [hsnValidateForm, setHsnValidateForm] = useState({ code: '9993', taxCategory: 'EXEMPT_SERVICE' });
  const [hsnValidation, setHsnValidation] = useState<Row | null>(null);
  const [ewayBills, setEwayBills] = useState<Row[]>([]);
  const [ewayForm, setEwayForm] = useState({
    invoiceId: '',
    vehicleNo: '',
    transporterName: '',
    transporterGstin: '',
    distanceKm: '100',
    supplyType: 'OUTWARD',
  });
  const [refundMatrix, setRefundMatrix] = useState<Row[]>([]);
  const [refundMatrixForm, setRefundMatrixForm] = useState({
    minAmountInr: '',
    maxAmountInr: '',
    requiredPermission: 'billing:approve:creditnote',
    level: '1',
  });
  const [irpStatus, setIrpStatus] = useState<Row | null>(null);

  // M17/M19: collections — cashups, recon, handovers.
  const [cashups, setCashups] = useState<Row[]>([]);
  const [cashupOpenForm, setCashupOpenForm] = useState({ openingFloatInr: '0', counterCode: '', counterName: '' });
  const [cashupCloseForm, setCashupCloseForm] = useState({ cashupId: '', countedCashInr: '', note: '' });
  const [reconStatements, setReconStatements] = useState<Row[]>([]);
  const [reconForm, setReconForm] = useState({
    method: 'cash',
    periodStart: '',
    periodEnd: '',
    statementTotalInr: '',
  });
  const [reconResolveForm, setReconResolveForm] = useState({ statementId: '', resolutionNote: '' });
  const [handovers, setHandovers] = useState<Row[]>([]);
  const [handoverForm, setHandoverForm] = useState({ cashupId: '', toCashierId: '', cashHandedInr: '', note: '' });
  const [complianceInvoices, setComplianceInvoices] = useState<Row[]>([]);

  // M18: split billing + final bill audit on the invoice detail.
  const [splitAllocations, setSplitAllocations] = useState<Row[]>([]);
  const [splitForm, setSplitForm] = useState({
    rows: [{ payerType: 'PATIENT', payerName: 'Patient', amountInr: '' }],
  });
  const [finalAudits, setFinalAudits] = useState<Row[]>([]);
  const [finalAuditNote, setFinalAuditNote] = useState('');

  // Audit depth: payout generation/payments, counter split, credit ledger, print preview.
  const [payoutGenerateForm, setPayoutGenerateForm] = useState({ basis: 'INVOICE', period: '', from: '', to: '' });
  const [payoutGenerateResult, setPayoutGenerateResult] = useState<Row | null>(null);
  const [payoutPayForm, setPayoutPayForm] = useState({ payoutId: '', method: 'bank', reference: '', paidOn: localDate(new Date()), note: '' });
  const [counterStaff, setCounterStaff] = useState<Row[]>([]);
  const [collectionSplitForm, setCollectionSplitForm] = useState({ date: localDate(new Date()), counterCode: '' });
  const [collectionSplit, setCollectionSplit] = useState<Row | null>(null);
  const [printState, setPrintState] = useState<{ open: boolean; title: string; html: string; thermalText?: string | null; format: 'a4' | 'thermal'; path: string } | null>(null);
  const [creditPatient, setCreditPatient] = useState<PatientSummary | null>(null);
  const [creditQuery, setCreditQuery] = useState('');
  const [creditPatientResults, setCreditPatientResults] = useState<PatientSummary[]>([]);
  const [creditLedger, setCreditLedger] = useState<Row | null>(null);
  const [creditAging, setCreditAging] = useState<Row | null>(null);
  const [creditFollowUps, setCreditFollowUps] = useState<Row[]>([]);
  const [creditReminders, setCreditReminders] = useState<Row[]>([]);
  const [creditAdjustForm, setCreditAdjustForm] = useState({ entryType: 'CREDIT', amountInr: '', reason: '' });
  const [creditFollowUpForm, setCreditFollowUpForm] = useState({ invoiceId: '', nextFollowUpDate: '', promisedAmountInr: '', notes: '' });
  const [creditFollowUpActivity, setCreditFollowUpActivity] = useState({ id: '', status: 'CONTACTED', note: '', nextFollowUpDate: '' });
  const [creditReminderForm, setCreditReminderForm] = useState({ channel: 'SMS', invoiceId: '', dueDate: localDate(new Date()), message: '' });
  const [packageValidateForm, setPackageValidateForm] = useState({ packageCode: '', schemeCode: '', stateCode: '', amountInr: '' });
  const [packageValidation, setPackageValidation] = useState<Row | null>(null);
  const [priceApplyForm, setPriceApplyForm] = useState({ priceListId: '', invoiceId: '', payerClass: 'general', scheme: '' });

  const loadCharges = useCallback(async () => {
    if (!isReady || !chargePatient) return;
    setLoading(true);
    try {
      const data = await apiFetch<Charge[]>(`/billing/charges?patientId=${encodeURIComponent(chargePatient.id)}`);
      setCharges(data ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load charges');
    } finally {
      setLoading(false);
    }
  }, [apiFetch, isReady, chargePatient]);

  const loadInvoices = useCallback(async () => {
    if (!isReady || !invoicePatient) return;
    setLoading(true);
    try {
      const data = await apiFetch<InvoiceView[]>(`/billing/invoices?patientId=${encodeURIComponent(invoicePatient.id)}`);
      setInvoices(data ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load invoices');
    } finally {
      setLoading(false);
    }
  }, [apiFetch, isReady, invoicePatient]);

  const loadTariffs = useCallback(async () => {
    if (!isReady) return;
    setLoading(true);
    try {
      const query = tariffSearch.trim() ? `?search=${encodeURIComponent(tariffSearch)}` : '';
      const data = await apiFetch<Tariff[]>(`/billing/tariffs${query}`);
      setTariffs(data ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load tariffs');
    } finally {
      setLoading(false);
    }
  }, [apiFetch, isReady, tariffSearch]);

  const loadPackages = useCallback(async () => {
    if (!isReady) return;
    try {
      const data = await apiFetch<PackageOption[]>('/billing/packages');
      setPackages(Array.isArray(data) ? data : []);
    } catch (e) {
      setPackages([]);
      setError(e instanceof Error ? e.message : 'Failed to load packages');
    }
  }, [apiFetch, isReady]);

  const loadPriceLists = useCallback(async () => {
    if (!isReady) return;
    try {
      setPriceLists(asRows(await apiFetch('/billing/price-lists')));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load price lists');
    }
  }, [apiFetch, isReady]);

  const loadPayouts = useCallback(async () => {
    if (!isReady) return;
    try {
      const [rules, payouts] = await Promise.all([
        apiFetch<Row[]>('/billing/doctor-share-rules'),
        apiFetch<Row[]>('/billing/doctor-payouts'),
      ]);
      setDoctorRules(asRows(rules));
      setDoctorPayouts(asRows(payouts));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load payouts');
    }
  }, [apiFetch, isReady]);

  const loadCompliance = useCallback(async () => {
    if (!isReady) return;
    try {
      const [hsn, eway, matrix, irp, invoices] = await Promise.all([
        apiFetch<Row[]>(`/billing/compliance/hsn-sac${hsnQuery.trim() ? `?query=${encodeURIComponent(hsnQuery.trim())}` : ''}`),
        apiFetch<Row[]>('/billing/eway-bills'),
        apiFetch<Row[]>('/billing/refund-approval-matrix'),
        apiFetch<Row>('/billing/compliance/irp-status'),
        apiFetch<Row[]>('/billing/invoices'),
      ]);
      setHsnCodes(asRows(hsn));
      setEwayBills(asRows(eway));
      setRefundMatrix(asRows(matrix));
      setIrpStatus(irp && typeof irp === 'object' ? (irp as Row) : null);
      setComplianceInvoices(asRows(invoices));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load compliance');
    }
  }, [apiFetch, isReady, hsnQuery]);

  const loadCollections = useCallback(async () => {
    if (!isReady) return;
    try {
      const [cashupRows, reconRows, handoverRows, staffRows] = await Promise.all([
        apiFetch<Row[]>('/billing/cashups'),
        apiFetch<Row[]>('/billing/recon/statements'),
        apiFetch<Row[]>('/billing/cashier-handovers'),
        apiFetch<Row[]>('/billing/counter-staff'),
      ]);
      setCashups(asRows(cashupRows));
      setReconStatements(asRows(reconRows));
      setHandovers(asRows(handoverRows));
      setCounterStaff(asRows(staffRows));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load collections');
    }
  }, [apiFetch, isReady]);

  const loadCredit = useCallback(async () => {
    if (!isReady) return;
    try {
      const [agingRow, followRows, reminderRows] = await Promise.all([
        apiFetch<Row>('/billing/credit/aging'),
        apiFetch<Row[]>('/billing/credit/follow-ups'),
        apiFetch<Row[]>('/billing/credit/reminders'),
      ]);
      setCreditAging(agingRow && typeof agingRow === 'object' ? (agingRow as Row) : null);
      setCreditFollowUps(asRows(followRows));
      setCreditReminders(asRows(reminderRows));
      if (creditPatient) {
        const ledger = await apiFetch<Row>(`/billing/credit/ledger?patientId=${encodeURIComponent(creditPatient.id)}`);
        setCreditLedger(ledger && typeof ledger === 'object' ? (ledger as Row) : null);
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load credit ledger');
    }
  }, [apiFetch, isReady, creditPatient]);

  useEffect(() => {
    if (tab === 'Charges') void loadCharges();
  }, [tab, loadCharges]);

  useEffect(() => {
    if (!isReady) return;
    void loadPackages();
  }, [isReady, loadPackages]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['billing', 'insurance'], loadCharges);

  useEffect(() => {
    if (tab === 'Invoices') void loadInvoices();
  }, [tab, loadInvoices]);

  // Deep links from pharmacy / lab / radiology: /billing?patientId=...&invoiceId=...
  useEffect(() => {
    if (!isReady || deepLinkRef.current) return;
    deepLinkRef.current = true;
    const params = new URLSearchParams(window.location.search);
    const linkedPatientId = params.get('patientId');
    const linkedInvoiceId = params.get('invoiceId');
    if (!linkedPatientId && !linkedInvoiceId) return;
    void (async () => {
      if (linkedPatientId) {
        try {
          const linkedPatient = await apiFetch<PatientSummary>(`/patients/${encodeURIComponent(linkedPatientId)}`);
          if (linkedPatient?.id) {
            setChargePatient(linkedPatient);
            setInvoicePatient(linkedPatient);
          }
        } catch (e) {
          setError(e instanceof Error ? e.message : 'Failed to load the linked patient');
        }
      }
      if (linkedInvoiceId) {
        setTab('Invoices');
        try {
          const data = await apiFetch<InvoiceDetail>(`/billing/invoices/${encodeURIComponent(linkedInvoiceId)}`);
          setDetail(data);
          setPaymentAmount(data.invoice.amountDueInr ? String(data.invoice.amountDueInr) : '0');
          setDetailOpen(true);
        } catch (e) {
          setError(e instanceof Error ? e.message : 'Failed to load the linked invoice');
        }
      }
    })();
  }, [apiFetch, isReady]);

  // Invoice modal context: visit/encounter options and the posted charges that will be invoiced.
  useEffect(() => {
    if (!invoiceOpen || !invoicePatient) {
      setInvoiceVisits([]);
      setInvoiceEncounters([]);
      setActiveVisitId(null);
      setActiveVisitNumber(null);
      setInvoiceCharges([]);
      return;
    }
    let cancelled = false;
    const patientId = encodeURIComponent(invoicePatient.id);
    setInvoiceVisitId('');
    setInvoiceEncounterId('');
    setInvoiceContextLoading(true);
    void Promise.all([
      apiFetch<{
        visits?: InvoiceVisitOption[];
        encounters?: InvoiceEncounterOption[];
      }>(`/patient360/${patientId}`),
      apiFetch<{ activeVisitId?: string | null; visitNumber?: string | null }>(
        `/encounters/patient-context/${patientId}`,
      ),
      apiFetch<Charge[]>(`/billing/charges?patientId=${patientId}`),
    ])
      .then(([view, context, charges]) => {
        if (cancelled) return;
        setInvoiceVisits(Array.isArray(view?.visits) ? view.visits : []);
        setInvoiceEncounters(Array.isArray(view?.encounters) ? view.encounters : []);
        setActiveVisitId(context?.activeVisitId ?? null);
        setActiveVisitNumber(context?.visitNumber ?? null);
        setInvoiceCharges(Array.isArray(charges) ? charges : []);
        setError(null);
      })
      .catch((e) => {
        if (!cancelled) setError(e instanceof Error ? e.message : 'Failed to load patient billing context');
      })
      .finally(() => {
        if (!cancelled) setInvoiceContextLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, invoiceOpen, invoicePatient]);

  useEffect(() => {
    if (tab === 'Tariffs') void loadTariffs();
  }, [tab, loadTariffs]);

  useEffect(() => {
    if (tab === 'Packages') void loadPackages();
  }, [tab, loadPackages]);

  useEffect(() => {
    if (tab === 'Price lists') void loadPriceLists();
  }, [tab, loadPriceLists]);

  useEffect(() => {
    if (tab === 'Payouts') void loadPayouts();
  }, [tab, loadPayouts]);

  useEffect(() => {
    if (tab === 'Compliance') void loadCompliance();
  }, [tab, loadCompliance]);

  useEffect(() => {
    if (tab === 'Collections') void loadCollections();
  }, [tab, loadCollections]);

  useEffect(() => {
    if (tab === 'Credit') void loadCredit();
  }, [tab, loadCredit]);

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

  async function searchCreditPatients() {
    const term = creditQuery.trim();
    if (!term || !isReady) return;
    setError(null);
    try {
      const data = await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(term)}`);
      setCreditPatientResults(data ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to search patients');
      setCreditPatientResults([]);
    }
  }

  async function openPrint(path: string, title: string, format: 'a4' | 'thermal' = 'a4') {
    setError(null);
    try {
      const data = await apiFetch<Row>(`${path}${path.includes('?') ? '&' : '?'}format=${format}`);
      setPrintState({
        open: true,
        title,
        html: String(data.html ?? ''),
        thermalText: data.thermalText != null ? String(data.thermalText) : null,
        format,
        path,
      });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load print view');
    }
  }

  async function changePrintFormat(format: 'a4' | 'thermal') {
    if (!printState) return;
    await openPrint(printState.path, printState.title, format);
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
      const visibleCharges = invoiceCharges.filter(
        (charge) =>
          charge.status === 'posted' &&
          (!invoiceVisitId || charge.visitId === invoiceVisitId) &&
          (!invoiceEncounterId || charge.encounterId === invoiceEncounterId),
      );
      const data = await apiFetch<InvoiceDetail>('/billing/invoices', {
        method: 'POST',
        body: JSON.stringify({
          patientId: invoicePatient.id,
          visitId: invoiceVisitId || undefined,
          encounterId: invoiceEncounterId || undefined,
          chargeIds: visibleCharges.length > 0 ? visibleCharges.map((charge) => charge.id) : undefined,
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
      setSplitAllocations([]);
      setFinalAudits([]);
      setSplitForm({ rows: [{ payerType: 'PATIENT', payerName: 'Patient', amountInr: '' }] });
      setFinalAuditNote('');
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
    const refundList = await apiFetch<Refund[]>('/billing/refunds');
    setRefunds(Array.isArray(refundList) ? refundList.filter((row) => row.invoiceId === invoiceId) : []);
    const [splitRows, auditRows] = await Promise.all([
      apiFetch<Row[]>(`/billing/invoices/${invoiceId}/split-billing`),
      apiFetch<Row[]>(`/billing/invoices/${invoiceId}/final-audit`),
    ]);
    setSplitAllocations(asRows(splitRows));
    setFinalAudits(asRows(auditRows));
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
    setSplitAllocations([]);
    setFinalAudits([]);
    setSplitForm({ rows: [{ payerType: 'PATIENT', payerName: 'Patient', amountInr: '' }] });
    setFinalAuditNote('');
    try {
      const data = await refreshDetail(invoice.id);
      setPaymentMethod('card');
      const submissions = await apiFetch<Row[]>(`/billing/invoices/${invoice.id}/e-invoice/submissions`);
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

  async function sendEInvoice(mode = 'sandbox') {
    if (!detail) return;
    setEInvoiceBusy(true);
    setError(null);
    try {
      const result = await apiFetch<Row>(`/billing/invoices/${detail.invoice.id}/e-invoice/send`, {
        method: 'POST',
        body: JSON.stringify({ mode }),
      });
      setNotice({ tone: String(result.status ?? '') === 'FAILED' ? 'critical' : 'success', label: `E-invoice ${mode} submission: ${String(result.status ?? 'sent')}` });
      const submissions = await apiFetch<Row[]>(`/billing/invoices/${detail.invoice.id}/e-invoice/submissions`);
      setEInvoiceSubmissions(Array.isArray(submissions) ? submissions : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to send e-invoice');
    } finally {
      setEInvoiceBusy(false);
    }
  }

  async function postAction(path: string, body: unknown, done: string, method = 'POST') {
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<Row>(path, { method, body: JSON.stringify(body) });
      setNotice({ tone: 'success', label: done });
      return result;
    } catch (e) {
      setError(e instanceof Error ? e.message : done);
      return null;
    }
  }

  async function createPackageBuilder() {
    const created = await postAction(
      '/billing/packages',
      {
        code: packageForm.code.trim(),
        name: packageForm.name.trim(),
        scheme: packageForm.scheme.trim() || undefined,
        packageType: packageForm.packageType,
        description: packageForm.description.trim() || undefined,
        inclusions: packageForm.inclusions.trim() || undefined,
        exclusions: packageForm.exclusions.trim() || undefined,
      },
      'Package created',
    );
    if (created && created.id && Number(packageForm.priceInr) >= 0 && packageForm.priceInr !== '') {
      await postAction(
        `/billing/packages/${String(created.id)}/versions`,
        { priceInr: Number(packageForm.priceInr), effectiveFrom: packageForm.effectiveFrom || undefined },
        'Package version added',
      );
    }
    if (created) {
      setPackageForm({ code: '', name: '', scheme: '', packageType: 'GENERAL', description: '', inclusions: '', exclusions: '', priceInr: '', effectiveFrom: '' });
      await loadPackages();
    }
  }

  async function updatePackageBuilder() {
    const pkg = packages.find((entry) => entry.code === packageEditCode);
    if (!pkg || !pkg.id) return;
    const result = await postAction(
      `/billing/packages/${pkg.id}`,
      {
        code: pkg.code,
        name: pkg.name,
        scheme: packageForm.scheme.trim() || undefined,
        packageType: packageForm.packageType,
        description: packageForm.description.trim() || undefined,
        inclusions: packageForm.inclusions.trim() || undefined,
        exclusions: packageForm.exclusions.trim() || undefined,
        isActive: true,
      },
      'Package updated',
      'PUT',
    );
    if (result) await loadPackages();
  }

  async function addPackageVersion() {
    const pkg = packages.find((entry) => entry.code === packageVersionForm.packageCode);
    if (!pkg || !pkg.id || packageVersionForm.priceInr === '') return;
    const result = await postAction(
      `/billing/packages/${pkg.id}/versions`,
      { priceInr: Number(packageVersionForm.priceInr), effectiveFrom: packageVersionForm.effectiveFrom || undefined },
      'Package version added',
    );
    if (result) {
      setPackageVersionForm({ packageCode: packageVersionForm.packageCode, priceInr: '', effectiveFrom: '' });
      await loadPackages();
    }
  }

  async function createPriceList() {
    const result = await postAction(
      '/billing/price-lists',
      {
        name: priceListForm.name.trim(),
        payerClass: priceListForm.payerClass || undefined,
        scheme: priceListForm.scheme.trim() || undefined,
        effectiveFrom: priceListForm.effectiveFrom || undefined,
        effectiveTo: priceListForm.effectiveTo || undefined,
      },
      'Price list created',
    );
    if (result) {
      if (result.id) setSelectedPriceListId(String(result.id));
      setPriceListForm({ ...priceListForm, name: '' });
      await loadPriceLists();
    }
  }

  async function addPriceListItem() {
    if (!selectedPriceListId) return;
    const result = await postAction(
      `/billing/price-lists/${selectedPriceListId}/items`,
      {
        code: priceItemForm.code.trim(),
        name: priceItemForm.name.trim(),
        category: priceItemForm.category.trim() || undefined,
        procedureCode: priceItemForm.procedureCode.trim() || undefined,
        priceInr: Number(priceItemForm.priceInr),
        hsnSac: priceItemForm.hsnSac.trim() || undefined,
        taxCategory: priceItemForm.taxCategory,
      },
      'Price list item saved',
    );
    if (result) {
      setPriceItemForm({ ...priceItemForm, code: '', name: '', procedureCode: '', priceInr: '' });
      await loadPriceLists();
    }
  }

  async function updatePriceList() {
    if (!selectedPriceListId) return;
    const result = await postAction(
      `/billing/price-lists/${encodeURIComponent(selectedPriceListId)}`,
      {
        name: priceListForm.name.trim(),
        payerClass: priceListForm.payerClass,
        scheme: priceListForm.scheme.trim() || undefined,
        effectiveFrom: priceListForm.effectiveFrom || undefined,
        effectiveTo: priceListForm.effectiveTo || undefined,
        isActive: true,
      },
      'Price list updated',
      'PUT',
    );
    if (result) await loadPriceLists();
  }

  async function deletePriceItem(itemId: string) {
    if (!selectedPriceListId) return;
    setError(null);
    try {
      await apiFetch(`/billing/price-lists/${encodeURIComponent(selectedPriceListId)}/items/${encodeURIComponent(itemId)}`, { method: 'DELETE' });
      setNotice({ tone: 'success', label: 'Price list item removed' });
      await loadPriceLists();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to remove price list item');
    }
  }

  async function resolvePrice() {
    setError(null);
    try {
      const query = new URLSearchParams({ code: priceResolveForm.code.trim() });
      if (priceResolveForm.payerClass) query.set('payerClass', priceResolveForm.payerClass);
      if (priceResolveForm.scheme.trim()) query.set('scheme', priceResolveForm.scheme.trim());
      const result = await apiFetch<Row | null>(`/billing/price-lists/resolve?${query.toString()}`);
      setPriceResolution(result && typeof result === 'object' ? (result as Row) : null);
      if (!result) setNotice({ tone: 'information', label: 'No matching price list item' });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to resolve price');
    }
  }

  async function createDoctorRule() {
    const result = await postAction(
      '/billing/doctor-share-rules',
      {
        doctorId: doctorRuleForm.doctorId.trim(),
        doctorName: doctorRuleForm.doctorName.trim() || undefined,
        serviceCode: doctorRuleForm.serviceCode.trim() || undefined,
        category: doctorRuleForm.category.trim() || undefined,
        sharePct: Number(doctorRuleForm.sharePct),
        tdsPct: Number(doctorRuleForm.tdsPct),
        consultantGstin: doctorRuleForm.consultantGstin.trim() || undefined,
        gstRatePct: Number(doctorRuleForm.gstRatePct || 0),
        gstApplicable: doctorRuleForm.gstApplicable,
      },
      'Doctor share rule saved',
    );
    if (result) await loadPayouts();
  }

  async function generateDoctorPayouts() {
    const result = await postAction(
      '/billing/doctor-payouts/generate',
      {
        basis: payoutGenerateForm.basis,
        period: payoutGenerateForm.period.trim() || undefined,
        from: payoutGenerateForm.from || undefined,
        to: payoutGenerateForm.to || undefined,
      },
      'Doctor payouts generated',
    );
    if (result) {
      setPayoutGenerateResult(result as Row);
      await loadPayouts();
    }
  }

  async function payDoctorPayout() {
    if (!payoutPayForm.payoutId) return;
    const result = await postAction(
      `/billing/doctor-payouts/${encodeURIComponent(payoutPayForm.payoutId)}/pay`,
      {
        method: payoutPayForm.method,
        reference: payoutPayForm.reference.trim() || undefined,
        paidOn: payoutPayForm.paidOn || undefined,
        note: payoutPayForm.note.trim() || undefined,
      },
      'Payout payment recorded',
    );
    if (result) {
      setPayoutPayForm({ ...payoutPayForm, payoutId: '', reference: '', note: '' });
      await loadPayouts();
    }
  }

  async function validatePackageScheme() {
    if (!packageValidateForm.packageCode.trim()) return;
    setError(null);
    try {
      const query = new URLSearchParams({ packageCode: packageValidateForm.packageCode.trim() });
      if (packageValidateForm.schemeCode.trim()) query.set('schemeCode', packageValidateForm.schemeCode.trim());
      if (packageValidateForm.stateCode.trim()) query.set('stateCode', packageValidateForm.stateCode.trim());
      if (packageValidateForm.amountInr.trim()) query.set('amountInr', packageValidateForm.amountInr.trim());
      const result = await apiFetch<Row>(`/billing/packages/validate?${query.toString()}`);
      setPackageValidation(result);
    } catch (e) {
      setPackageValidation(null);
      setError(e instanceof Error ? e.message : 'Failed to validate package');
    }
  }

  async function applyPriceListToInvoice() {
    if (!priceApplyForm.invoiceId) return;
    const result = await postAction(
      `/billing/invoices/${encodeURIComponent(priceApplyForm.invoiceId)}/apply-price-list`,
      {
        priceListId: priceApplyForm.priceListId || undefined,
        payerClass: priceApplyForm.payerClass || undefined,
        scheme: priceApplyForm.scheme.trim() || undefined,
      },
      'Price list applied to invoice',
    );
    if (result) await loadInvoices();
  }

  async function loadCollectionSplit() {
    setError(null);
    try {
      const query = new URLSearchParams({ date: collectionSplitForm.date });
      if (collectionSplitForm.counterCode.trim()) query.set('counterCode', collectionSplitForm.counterCode.trim());
      const result = await apiFetch<Row>(`/billing/collections/daily-split?${query.toString()}`);
      setCollectionSplit(result);
    } catch (e) {
      setCollectionSplit(null);
      setError(e instanceof Error ? e.message : 'Failed to load daily collection split');
    }
  }

  async function createCreditAdjustment() {
    if (!creditPatient) return;
    const result = await postAction(
      '/billing/credit/adjustments',
      {
        patientId: creditPatient.id,
        entryType: creditAdjustForm.entryType,
        amountInr: Number(creditAdjustForm.amountInr),
        reason: creditAdjustForm.reason.trim(),
      },
      'Credit adjustment recorded',
    );
    if (result) {
      setCreditAdjustForm({ entryType: 'CREDIT', amountInr: '', reason: '' });
      await loadCredit();
    }
  }

  async function createCreditFollowUp() {
    if (!creditPatient) return;
    const result = await postAction(
      '/billing/credit/follow-ups',
      {
        patientId: creditPatient.id,
        invoiceId: creditFollowUpForm.invoiceId || undefined,
        nextFollowUpDate: creditFollowUpForm.nextFollowUpDate || undefined,
        promisedAmountInr: creditFollowUpForm.promisedAmountInr.trim() ? Number(creditFollowUpForm.promisedAmountInr) : undefined,
        notes: creditFollowUpForm.notes.trim() || undefined,
      },
      'Collection follow-up created',
    );
    if (result) {
      setCreditFollowUpForm({ invoiceId: '', nextFollowUpDate: '', promisedAmountInr: '', notes: '' });
      await loadCredit();
    }
  }

  async function recordCreditFollowUp() {
    if (!creditFollowUpActivity.id) return;
    const result = await postAction(
      `/billing/credit/follow-ups/${encodeURIComponent(creditFollowUpActivity.id)}/activity`,
      {
        status: creditFollowUpActivity.status,
        note: creditFollowUpActivity.note.trim() || undefined,
        nextFollowUpDate: creditFollowUpActivity.nextFollowUpDate || undefined,
      },
      'Collection follow-up updated',
    );
    if (result) {
      setCreditFollowUpActivity({ ...creditFollowUpActivity, note: '' });
      await loadCredit();
    }
  }

  async function createCreditReminder() {
    if (!creditPatient) return;
    const result = await postAction(
      '/billing/credit/reminders',
      {
        patientId: creditPatient.id,
        invoiceId: creditReminderForm.invoiceId || undefined,
        channel: creditReminderForm.channel,
        dueDate: creditReminderForm.dueDate || undefined,
        message: creditReminderForm.message.trim() || undefined,
      },
      'Reminder queued',
    );
    if (result) {
      setCreditReminderForm({ ...creditReminderForm, message: '' });
      await loadCredit();
    }
  }

  async function generateCreditReminders() {
    const result = await postAction(
      '/billing/credit/reminders/generate',
      { channel: creditReminderForm.channel, minDaysOverdue: 1 },
      'Overdue reminders generated',
    );
    if (result) await loadCredit();
  }

  async function markReminderSent(id: string) {
    const result = await postAction(`/billing/credit/reminders/${encodeURIComponent(id)}/mark-sent`, {}, 'Reminder marked sent');
    if (result) await loadCredit();
  }

  async function createDoctorPayout() {
    const result = await postAction(
      '/billing/doctor-payouts',
      {
        doctorId: doctorPayoutForm.doctorId.trim(),
        doctorName: doctorPayoutForm.doctorName.trim() || undefined,
        period: doctorPayoutForm.period.trim() || undefined,
        serviceCode: doctorPayoutForm.serviceCode.trim() || undefined,
        grossAmountInr: Number(doctorPayoutForm.grossAmountInr),
        sharePct: doctorPayoutForm.sharePct.trim() ? Number(doctorPayoutForm.sharePct) : undefined,
        tdsPct: doctorPayoutForm.tdsPct.trim() ? Number(doctorPayoutForm.tdsPct) : undefined,
        note: doctorPayoutForm.note.trim() || undefined,
      },
      'Doctor payout created',
    );
    if (result) {
      setDoctorPayoutForm({ ...doctorPayoutForm, grossAmountInr: '', note: '' });
      await loadPayouts();
    }
  }

  async function validateHsn() {
    setError(null);
    try {
      const query = new URLSearchParams({ code: hsnValidateForm.code.trim() });
      if (hsnValidateForm.taxCategory) query.set('taxCategory', hsnValidateForm.taxCategory);
      const result = await apiFetch<Row>(`/billing/compliance/hsn-sac/validate?${query.toString()}`);
      setHsnValidation(result);
    } catch (e) {
      setHsnValidation(null);
      setError(e instanceof Error ? e.message : 'Failed to validate HSN/SAC');
    }
  }

  async function createEwayBill() {
    if (!ewayForm.invoiceId) return;
    const result = await postAction(
      '/billing/eway-bills',
      {
        invoiceId: ewayForm.invoiceId,
        vehicleNo: ewayForm.vehicleNo.trim(),
        transporterName: ewayForm.transporterName.trim() || undefined,
        transporterGstin: ewayForm.transporterGstin.trim() || undefined,
        distanceKm: ewayForm.distanceKm.trim() ? Number(ewayForm.distanceKm) : undefined,
        supplyType: ewayForm.supplyType,
      },
      'E-way bill generated',
    );
    if (result) {
      setEwayForm({ ...ewayForm, vehicleNo: '', transporterName: '' });
      await loadCompliance();
    }
  }

  async function saveRefundMatrixRule() {
    const result = await postAction(
      '/billing/refund-approval-matrix',
      {
        minAmountInr: Number(refundMatrixForm.minAmountInr),
        maxAmountInr: refundMatrixForm.maxAmountInr.trim() ? Number(refundMatrixForm.maxAmountInr) : undefined,
        requiredPermission: refundMatrixForm.requiredPermission.trim(),
        level: Number(refundMatrixForm.level),
      },
      'Refund approval rule saved',
    );
    if (result) {
      setRefundMatrixForm({ ...refundMatrixForm, minAmountInr: '', maxAmountInr: '' });
      await loadCompliance();
    }
  }

  async function openCashup() {
    const result = await postAction(
      '/billing/cashups',
      {
        openingFloatInr: Number(cashupOpenForm.openingFloatInr || 0),
        counterCode: cashupOpenForm.counterCode.trim() || undefined,
        counterName: cashupOpenForm.counterName.trim() || undefined,
      },
      'Cashier shift opened',
    );
    if (result) await loadCollections();
  }

  async function closeCashup() {
    if (!cashupCloseForm.cashupId) return;
    const result = await postAction(
      `/billing/cashups/${encodeURIComponent(cashupCloseForm.cashupId)}/close`,
      { countedCashInr: Number(cashupCloseForm.countedCashInr), note: cashupCloseForm.note.trim() || undefined },
      'Cashier shift closed',
    );
    if (result) {
      setCashupCloseForm({ cashupId: '', countedCashInr: '', note: '' });
      await loadCollections();
    }
  }

  async function createReconStatement() {
    const result = await postAction(
      '/billing/recon/statements',
      {
        method: reconForm.method,
        periodStart: new Date(reconForm.periodStart).toISOString(),
        periodEnd: new Date(reconForm.periodEnd).toISOString(),
        statementTotalInr: Number(reconForm.statementTotalInr),
      },
      'Payment reconciliation recorded',
    );
    if (result) await loadCollections();
  }

  async function resolveReconStatement() {
    if (!reconResolveForm.statementId) return;
    const result = await postAction(
      `/billing/recon/statements/${encodeURIComponent(reconResolveForm.statementId)}/resolve`,
      { resolutionNote: reconResolveForm.resolutionNote.trim() },
      'Reconciliation resolved',
    );
    if (result) {
      setReconResolveForm({ statementId: '', resolutionNote: '' });
      await loadCollections();
    }
  }

  async function createHandover() {
    const result = await postAction(
      '/billing/cashier-handovers',
      {
        cashupId: handoverForm.cashupId || undefined,
        toCashierId: handoverForm.toCashierId.trim(),
        cashHandedInr: Number(handoverForm.cashHandedInr),
        note: handoverForm.note.trim() || undefined,
      },
      'Cashier handover recorded',
    );
    if (result) {
      setHandoverForm({ cashupId: '', toCashierId: '', cashHandedInr: '', note: '' });
      await loadCollections();
    }
  }

  async function acknowledgeHandover(id: string) {
    const result = await postAction(`/billing/cashier-handovers/${encodeURIComponent(id)}/acknowledge`, { status: 'ACKNOWLEDGED' }, 'Handover acknowledged');
    if (result) await loadCollections();
  }

  async function saveSplitBilling() {
    if (!detail) return;
    const allocations = splitForm.rows
      .filter((row) => Number(row.amountInr) > 0)
      .map((row) => ({
        payerType: String(row.payerType ?? 'PATIENT'),
        payerName: String(row.payerName ?? ''),
        amountInr: Number(row.amountInr),
      }));
    const result = await postAction(
      `/billing/invoices/${detail.invoice.id}/split-billing`,
      { allocations, replace: true },
      'Split billing saved',
    );
    if (result) await refreshDetail(detail.invoice.id);
  }

  async function runFinalAudit() {
    if (!detail) return;
    const result = await postAction(`/billing/invoices/${detail.invoice.id}/final-audit`, {}, 'Final bill audit completed');
    if (result) await refreshDetail(detail.invoice.id);
  }

  async function approveFinalAudit() {
    if (!detail) return;
    const result = await postAction(
      `/billing/invoices/${detail.invoice.id}/final-audit/approve`,
      { note: finalAuditNote.trim() || undefined },
      'Final bill audit approved',
    );
    if (result) {
      setFinalAuditNote('');
      await refreshDetail(detail.invoice.id);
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
      {error ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <StatusIndicator tone="critical" label={error} />
          <Button
            size="sm"
            variant="outline"
            onClick={() => {
              if (tab === 'Charges') void loadCharges();
              else if (tab === 'Invoices') void loadInvoices();
              else if (tab === 'Tariffs') void loadTariffs();
              else void loadPackages();
            }}
          >
            {t('Retry')}
          </Button>
        </div>
      ) : null}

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
            <Stack direction="row" gap={8} align="center" wrap>
              <StatusIndicator tone="success" label={`Patient: ${fullName(chargePatient)}`} />
              <Can anyOf="billing:write:invoice">
                <Button
                  size="sm"
                  variant="outline"
                  disabled={charges.length === 0}
                  onClick={() => {
                    setInvoicePatient(chargePatient);
                    setInvoiceOpen(true);
                  }}
                >
                  Create invoice from charges
                </Button>
              </Can>
              <Button size="sm" variant="ghost" onClick={() => setTab('Invoices')}>
                View invoices
              </Button>
            </Stack>
          ) : null}

          <ContentPanel>
            {loading && charges.length === 0 ? (
              <StatusIndicator tone="information" label="Loading charges..." />
            ) : (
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
                    <TableCell>
                      {chargePatient ? 'No charges for this patient yet.' : 'Search for a patient to view charges.'}
                    </TableCell>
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
                        <Badge variant="neutral">{statusLabel(c.status)}</Badge>
                      </TableCell>
                      <TableCell>{c.postedAt ? formatIndianDateTime(c.postedAt) : '—'}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
            )}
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
            {loading && invoices.length === 0 ? (
              <StatusIndicator tone="information" label="Loading invoices..." />
            ) : (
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
                    <TableCell>
                      {invoicePatient ? 'No invoices for this patient yet.' : 'Search for a patient to view invoices.'}
                    </TableCell>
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
                        <Badge variant={invoiceStatusVariants[inv.status] ?? 'neutral'}>{statusLabel(inv.status)}</Badge>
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
            )}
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

      {tab === 'Packages' ? (
        <Stack gap={12}>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Package builder</h2>
            <DataTable rows={packages as unknown as Row[]} empty="No packages." />
            <Can anyOf="billing:write:invoice">
              <Stack gap={10} style={{ marginTop: 12 }}>
                <h3 style={{ margin: 0, fontSize: 14 }}>New package</h3>
                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <div style={{ width: 150 }}>
                    <Input label="Package code" value={packageForm.code} onChange={(e) => setPackageForm({ ...packageForm, code: e.target.value })} />
                  </div>
                  <div style={{ flex: 1, minWidth: 180 }}>
                    <Input label="Package name" value={packageForm.name} onChange={(e) => setPackageForm({ ...packageForm, name: e.target.value })} />
                  </div>
                  <div style={{ width: 140 }}>
                    <Select label="Package scheme" value={packageForm.scheme} onChange={(e) => setPackageForm({ ...packageForm, scheme: e.target.value })}>
                      <option value="">Hospital package</option>
                      <option value="PMJAY">PM-JAY</option>
                      <option value="CGHS">CGHS</option>
                      <option value="STATE_SCHEME">State scheme</option>
                      <option value="ESIC">ESIC</option>
                    </Select>
                  </div>
                  <div style={{ width: 140 }}>
                    <Input label="Package type" value={packageForm.packageType} onChange={(e) => setPackageForm({ ...packageForm, packageType: e.target.value })} />
                  </div>
                  <div style={{ width: 130 }}>
                    <Input label="Package price (₹)" type="number" min={0} value={packageForm.priceInr} onChange={(e) => setPackageForm({ ...packageForm, priceInr: e.target.value })} />
                  </div>
                  <div style={{ width: 150 }}>
                    <Input label="Effective from" type="date" value={packageForm.effectiveFrom} onChange={(e) => setPackageForm({ ...packageForm, effectiveFrom: e.target.value })} />
                  </div>
                </Stack>
                <Input label="Package description" value={packageForm.description} onChange={(e) => setPackageForm({ ...packageForm, description: e.target.value })} />
                <Stack direction="row" gap={8} wrap>
                  <div style={{ flex: 1, minWidth: 240 }}>
                    <Input label="Package inclusions" value={packageForm.inclusions} onChange={(e) => setPackageForm({ ...packageForm, inclusions: e.target.value })} />
                  </div>
                  <div style={{ flex: 1, minWidth: 240 }}>
                    <Input label="Package exclusions" value={packageForm.exclusions} onChange={(e) => setPackageForm({ ...packageForm, exclusions: e.target.value })} />
                  </div>
                </Stack>
                <div>
                  <Button
                    loading={submittingTariff}
                    disabled={!packageForm.code.trim() || !packageForm.name.trim()}
                    onClick={() => void createPackageBuilder()}
                  >
                    Create package
                  </Button>
                </div>
              </Stack>
              <Stack gap={10} style={{ marginTop: 14 }}>
                <h3 style={{ margin: 0, fontSize: 14 }}>Edit package content / add version</h3>
                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <div style={{ width: 300 }}>
                    <Select
                      label="Edit package"
                      value={packageEditCode}
                      onChange={(e) => {
                        const code = e.target.value;
                        setPackageEditCode(code);
                        const pkg = packages.find((entry) => entry.code === code);
                        if (pkg) {
                          setPackageForm({
                            ...packageForm,
                            scheme: pkg.scheme ?? '',
                            packageType: pkg.packageType ?? 'GENERAL',
                            description: pkg.description ?? '',
                            inclusions: pkg.inclusions ?? '',
                            exclusions: pkg.exclusions ?? '',
                          });
                        }
                      }}
                    >
                      <option value="">Select package</option>
                      {packages.map((pkg) => (
                        <option key={pkg.code} value={pkg.code}>
                          {pkg.code} — {pkg.name}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <Button variant="outline" disabled={!packageEditCode} onClick={() => void updatePackageBuilder()}>
                    Update package
                  </Button>
                  <div style={{ width: 260 }}>
                    <Select label="Version package" value={packageVersionForm.packageCode} onChange={(e) => setPackageVersionForm({ ...packageVersionForm, packageCode: e.target.value })}>
                      <option value="">Select package</option>
                      {packages.map((pkg) => (
                        <option key={pkg.code} value={pkg.code}>
                          {pkg.code}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 140 }}>
                    <Input label="Version price (₹)" type="number" min={0} value={packageVersionForm.priceInr} onChange={(e) => setPackageVersionForm({ ...packageVersionForm, priceInr: e.target.value })} />
                  </div>
                  <div style={{ width: 150 }}>
                    <Input label="Version effective" type="date" value={packageVersionForm.effectiveFrom} onChange={(e) => setPackageVersionForm({ ...packageVersionForm, effectiveFrom: e.target.value })} />
                  </div>
                  <Button variant="outline" disabled={!packageVersionForm.packageCode || packageVersionForm.priceInr === ''} onClick={() => void addPackageVersion()}>
                    Add package version
                  </Button>
                </Stack>
              </Stack>
            </Can>
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Scheme package inclusion/exclusion &amp; ceiling validation</h2>
            <Stack direction="row" gap={8} align="flex-end" wrap>
              <div style={{ width: 260 }}>
                <Select label="Validate package code" value={packageValidateForm.packageCode} onChange={(e) => setPackageValidateForm({ ...packageValidateForm, packageCode: e.target.value })}>
                  <option value="">Select package</option>
                  {packages.map((pkg) => (
                    <option key={pkg.code} value={pkg.code}>
                      {pkg.code} — {pkg.name}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 150 }}>
                <Select label="Validate scheme" value={packageValidateForm.schemeCode} onChange={(e) => setPackageValidateForm({ ...packageValidateForm, schemeCode: e.target.value })}>
                  <option value="">No scheme</option>
                  <option value="PMJAY">PM-JAY</option>
                  <option value="CGHS">CGHS</option>
                  <option value="ESIC">ESIC</option>
                  <option value="STATE_SCHEME">State scheme</option>
                </Select>
              </div>
              <div style={{ width: 120 }}>
                <Input label="Validate state code" value={packageValidateForm.stateCode} onChange={(e) => setPackageValidateForm({ ...packageValidateForm, stateCode: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Input label="Validate amount (₹)" type="number" min={0} value={packageValidateForm.amountInr} onChange={(e) => setPackageValidateForm({ ...packageValidateForm, amountInr: e.target.value })} />
              </div>
              <Button variant="outline" disabled={!packageValidateForm.packageCode} onClick={() => void validatePackageScheme()}>
                Validate package
              </Button>
            </Stack>
            {packageValidation ? (
              <div style={{ marginTop: 10 }}>
                <StatusIndicator
                  tone={packageValidation.valid ? 'success' : 'critical'}
                  label={`${String(packageValidation.packageCode ?? '')}: ${packageValidation.valid ? 'Valid' : `Invalid (${Array.isArray(packageValidation.issues) ? (packageValidation.issues as unknown[]).join(', ') : String(packageValidation.issues ?? '')})`}${packageValidation.rateCeilingInr != null ? ` — ceiling ${formatInr(Number(packageValidation.rateCeilingInr))}` : ''}`}
                />
                <DataTable rows={packageValidation} empty="No validation result." />
              </div>
            ) : null}
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Price lists' ? (
        <Stack gap={12}>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Payer-specific price lists</h2>
            <DataTable
              rows={priceLists.map((row) => ({
                name: (row.list as Row | undefined)?.name ?? row.name,
                payerClass: (row.list as Row | undefined)?.payerClass ?? row.payerClass,
                scheme: (row.list as Row | undefined)?.scheme ?? row.scheme,
                items: Array.isArray(row.items) ? (row.items as Row[]).length : 0,
                isActive: (row.list as Row | undefined)?.isActive ?? row.isActive,
              }))}
              empty="No price lists."
            />
            <Can anyOf="billing:write:invoice">
              <Stack gap={10} style={{ marginTop: 12 }}>
                <h3 style={{ margin: 0, fontSize: 14 }}>Create price list</h3>
                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <div style={{ flex: 1, minWidth: 200 }}>
                    <Input label="Price list name" value={priceListForm.name} onChange={(e) => setPriceListForm({ ...priceListForm, name: e.target.value })} />
                  </div>
                  <div style={{ width: 150 }}>
                    <Select label="Price list payer class" value={priceListForm.payerClass} onChange={(e) => setPriceListForm({ ...priceListForm, payerClass: e.target.value })}>
                      <option value="general">General</option>
                      <option value="cghs">CGHS</option>
                      <option value="pmjay">PM-JAY</option>
                      <option value="state_scheme">State scheme</option>
                      <option value="esic">ESIC</option>
                      <option value="tpa">TPA</option>
                      <option value="corporate">Corporate</option>
                    </Select>
                  </div>
                  <div style={{ width: 160 }}>
                    <Input label="Price list scheme" value={priceListForm.scheme} onChange={(e) => setPriceListForm({ ...priceListForm, scheme: e.target.value })} />
                  </div>
                  <div style={{ width: 150 }}>
                    <Input label="List valid from" type="date" value={priceListForm.effectiveFrom} onChange={(e) => setPriceListForm({ ...priceListForm, effectiveFrom: e.target.value })} />
                  </div>
                  <div style={{ width: 150 }}>
                    <Input label="List valid to" type="date" value={priceListForm.effectiveTo} onChange={(e) => setPriceListForm({ ...priceListForm, effectiveTo: e.target.value })} />
                  </div>
                  <Button disabled={!priceListForm.name.trim()} onClick={() => void createPriceList()}>
                    Create price list
                  </Button>
                  <Button variant="outline" disabled={!selectedPriceListId || !priceListForm.name.trim()} onClick={() => void updatePriceList()}>
                    Update price list
                  </Button>
                </Stack>
                <h3 style={{ margin: '8px 0 0', fontSize: 14 }}>Add procedure price</h3>
                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <div style={{ width: 280 }}>
                    <Select label="Price list" value={selectedPriceListId} onChange={(e) => setSelectedPriceListId(e.target.value)}>
                      <option value="">Select price list</option>
                      {priceLists.map((row) => {
                        const list = (row.list as Row | undefined) ?? row;
                        return (
                          <option key={String(list.id ?? list.name)} value={String(list.id ?? '')}>
                            {String(list.name ?? '')}
                          </option>
                        );
                      })}
                    </Select>
                  </div>
                  <div style={{ width: 130 }}>
                    <Input label="Procedure code" value={priceItemForm.code} onChange={(e) => setPriceItemForm({ ...priceItemForm, code: e.target.value })} />
                  </div>
                  <div style={{ width: 200 }}>
                    <Input label="Procedure name" value={priceItemForm.name} onChange={(e) => setPriceItemForm({ ...priceItemForm, name: e.target.value })} />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input label="Procedure price (₹)" type="number" min={0} value={priceItemForm.priceInr} onChange={(e) => setPriceItemForm({ ...priceItemForm, priceInr: e.target.value })} />
                  </div>
                  <div style={{ width: 130 }}>
                    <Input label="Procedure HSN/SAC" value={priceItemForm.hsnSac} onChange={(e) => setPriceItemForm({ ...priceItemForm, hsnSac: e.target.value })} />
                  </div>
                  <div style={{ width: 170 }}>
                    <Select label="Procedure tax category" value={priceItemForm.taxCategory} onChange={(e) => setPriceItemForm({ ...priceItemForm, taxCategory: e.target.value })}>
                      <option value="EXEMPT_SERVICE">Exempt service</option>
                      <option value="GOODS_GST_5">Goods GST 5%</option>
                      <option value="GOODS_GST_12">Goods GST 12%</option>
                    </Select>
                  </div>
                  <Button variant="outline" disabled={!selectedPriceListId || !priceItemForm.code.trim() || !priceItemForm.name.trim() || priceItemForm.priceInr === ''} onClick={() => void addPriceListItem()}>
                    Add price item
                  </Button>
                </Stack>
                {selectedPriceListId ? (
                  <div style={{ marginTop: 10 }}>
                    <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Items in selected price list</h3>
                    <Table>
                      <TableHeader>
                        <TableRow>
                          <TableHead>Code</TableHead>
                          <TableHead>Name</TableHead>
                          <TableHead>Price</TableHead>
                          <TableHead>Actions</TableHead>
                        </TableRow>
                      </TableHeader>
                      <TableBody>
                        {((priceLists.find((row) => String(((row.list as Row | undefined) ?? row).id) === selectedPriceListId)?.items as Row[] | undefined) ?? []).length === 0 ? (
                          <TableRow>
                            <TableCell>No items.</TableCell>
                          </TableRow>
                        ) : (
                          (((priceLists.find((row) => String(((row.list as Row | undefined) ?? row).id) === selectedPriceListId)?.items as Row[] | undefined) ?? []) as Row[]).map((item) => (
                            <TableRow key={String(item.id)}>
                              <TableCell>{String(item.code ?? '')}</TableCell>
                              <TableCell>{String(item.name ?? '')}</TableCell>
                              <TableCell>{formatInr(Number(item.priceInr ?? 0))}</TableCell>
                              <TableCell>
                                <Button size="sm" variant="outline" onClick={() => void deletePriceItem(String(item.id))}>
                                  Delete item
                                </Button>
                              </TableCell>
                            </TableRow>
                          ))
                        )}
                      </TableBody>
                    </Table>
                  </div>
                ) : null}
              </Stack>
            </Can>
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Resolve package/procedure price</h2>
            <Stack direction="row" gap={8} align="flex-end" wrap>
              <div style={{ width: 150 }}>
                <Input label="Resolve code" value={priceResolveForm.code} onChange={(e) => setPriceResolveForm({ ...priceResolveForm, code: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Select label="Resolve payer class" value={priceResolveForm.payerClass} onChange={(e) => setPriceResolveForm({ ...priceResolveForm, payerClass: e.target.value })}>
                  <option value="general">General</option>
                  <option value="cghs">CGHS</option>
                  <option value="pmjay">PM-JAY</option>
                  <option value="state_scheme">State scheme</option>
                  <option value="esic">ESIC</option>
                  <option value="tpa">TPA</option>
                  <option value="corporate">Corporate</option>
                </Select>
              </div>
              <div style={{ width: 160 }}>
                <Input label="Resolve scheme" value={priceResolveForm.scheme} onChange={(e) => setPriceResolveForm({ ...priceResolveForm, scheme: e.target.value })} />
              </div>
              <Button variant="outline" disabled={!priceResolveForm.code.trim()} onClick={() => void resolvePrice()}>
                Resolve price
              </Button>
            </Stack>
            {priceResolution ? (
              <div style={{ marginTop: 10 }}>
                <StatusIndicator
                  tone="information"
                  label={`${String(priceResolution.name ?? '')} (${String(priceResolution.code ?? '')}): ${formatInr(Number(priceResolution.priceInr ?? 0))} from ${String(priceResolution.priceListName ?? '')}`}
                />
              </div>
            ) : null}
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Apply price list to an invoice</h2>
            <Can anyOf="billing:write:invoice">
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ width: 260 }}>
                  <Select label="Apply price list" value={priceApplyForm.priceListId} onChange={(e) => setPriceApplyForm({ ...priceApplyForm, priceListId: e.target.value })}>
                    <option value="">Auto-resolve by payer/scheme</option>
                    {priceLists.map((row) => {
                      const list = (row.list as Row | undefined) ?? row;
                      return (
                        <option key={String(list.id ?? list.name)} value={String(list.id ?? '')}>
                          {String(list.name ?? '')}
                        </option>
                      );
                    })}
                  </Select>
                </div>
                <div style={{ width: 180 }}>
                  <Select label="Apply payer class" value={priceApplyForm.payerClass} onChange={(e) => setPriceApplyForm({ ...priceApplyForm, payerClass: e.target.value })}>
                    <option value="general">General</option>
                    <option value="cghs">CGHS</option>
                    <option value="pmjay">PM-JAY</option>
                    <option value="state_scheme">State scheme</option>
                    <option value="esic">ESIC</option>
                    <option value="tpa">TPA</option>
                    <option value="corporate">Corporate</option>
                  </Select>
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Apply scheme" value={priceApplyForm.scheme} onChange={(e) => setPriceApplyForm({ ...priceApplyForm, scheme: e.target.value })} />
                </div>
                <div style={{ width: 260 }}>
                  <Select label="Apply invoice" value={priceApplyForm.invoiceId} onChange={(e) => setPriceApplyForm({ ...priceApplyForm, invoiceId: e.target.value })}>
                    <option value="">Select invoice</option>
                    {invoices.map((invoice) => (
                      <option key={invoice.id} value={invoice.id}>
                        {invoice.invoiceNumber} — {formatInr(invoice.totalInr)} ({statusLabel(invoice.status)})
                      </option>
                    ))}
                  </Select>
                </div>
                <Button variant="outline" disabled={!priceApplyForm.invoiceId} onClick={() => void applyPriceListToInvoice()}>
                  Apply price list
                </Button>
              </Stack>
            </Can>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Payouts' ? (
        <Stack gap={12}>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Doctor share rules</h2>
            <DataTable rows={doctorRules} empty="No doctor share rules." />
            <Can anyOf={['billing:manage:payout', 'billing:approve:creditnote']}>
              <Stack gap={10} style={{ marginTop: 12 }}>
                <div style={{ maxWidth: 520 }}>
                  <BillingDoctorPicker
                    apiFetch={apiFetch}
                    value={doctorRuleForm.doctorId}
                    onChange={(doctorId) => setDoctorRuleForm({ ...doctorRuleForm, doctorId })}
                    label="Rule doctor"
                  />
                </div>
                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <div style={{ width: 170 }}>
                    <Input label="Rule doctor name" value={doctorRuleForm.doctorName} onChange={(e) => setDoctorRuleForm({ ...doctorRuleForm, doctorName: e.target.value })} />
                  </div>
                  <div style={{ width: 140 }}>
                    <Input label="Rule service code" value={doctorRuleForm.serviceCode} onChange={(e) => setDoctorRuleForm({ ...doctorRuleForm, serviceCode: e.target.value })} />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input label="Rule share %" type="number" value={doctorRuleForm.sharePct} onChange={(e) => setDoctorRuleForm({ ...doctorRuleForm, sharePct: e.target.value })} />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input label="Rule TDS %" type="number" value={doctorRuleForm.tdsPct} onChange={(e) => setDoctorRuleForm({ ...doctorRuleForm, tdsPct: e.target.value })} />
                  </div>
                  <div style={{ width: 180 }}>
                    <Input label="Consultant GSTIN" value={doctorRuleForm.consultantGstin} onChange={(e) => setDoctorRuleForm({ ...doctorRuleForm, consultantGstin: e.target.value })} />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input label="Consultant GST %" type="number" value={doctorRuleForm.gstRatePct} onChange={(e) => setDoctorRuleForm({ ...doctorRuleForm, gstRatePct: e.target.value })} />
                  </div>
                  <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                    <input
                      type="checkbox"
                      checked={doctorRuleForm.gstApplicable}
                      onChange={(e) => setDoctorRuleForm({ ...doctorRuleForm, gstApplicable: e.target.checked })}
                    />
                    GST applicable
                  </label>
                  <Button variant="outline" disabled={!doctorRuleForm.doctorId.trim()} onClick={() => void createDoctorRule()}>
                    Save share rule
                  </Button>
                </Stack>
              </Stack>
            </Can>
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Consultant payouts</h2>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Doctor</TableHead>
                  <TableHead>Period</TableHead>
                  <TableHead>Gross</TableHead>
                  <TableHead>Share</TableHead>
                  <TableHead>TDS 194J</TableHead>
                  <TableHead>GST</TableHead>
                  <TableHead>Net payout</TableHead>
                  <TableHead>Source</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {doctorPayouts.length === 0 ? (
                  <TableRow>
                    <TableCell>No payouts.</TableCell>
                  </TableRow>
                ) : (
                  doctorPayouts.map((row) => (
                    <TableRow key={String(row.id)}>
                      <TableCell>{String(row.doctorName ?? '')}</TableCell>
                      <TableCell>{String(row.period ?? '—')}</TableCell>
                      <TableCell>{formatInr(Number(row.grossAmountInr ?? 0))}</TableCell>
                      <TableCell>{String(row.sharePct ?? '')}%</TableCell>
                      <TableCell>{formatInr(Number(row.tdsAmountInr ?? 0))}</TableCell>
                      <TableCell>{formatInr(Number(row.gstAmountInr ?? 0))}</TableCell>
                      <TableCell>{formatInr(Number(row.netPayoutInr ?? 0))}</TableCell>
                      <TableCell>{statusLabel(String(row.sourceType ?? 'MANUAL'))}</TableCell>
                      <TableCell>
                        <Badge variant="neutral">{statusLabel(String(row.status ?? ''))}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf={['billing:manage:payout', 'billing:approve:creditnote']}>
                          {row.status === 'DRAFT' ? (
                            <Button
                              size="sm"
                              variant="outline"
                              onClick={async () => {
                                const res = await postAction(`/billing/doctor-payouts/${String(row.id)}/approve`, {}, 'Payout approved');
                                if (res) await loadPayouts();
                              }}
                            >
                              Approve payout
                            </Button>
                          ) : null}
                          {row.status === 'APPROVED' ? (
                            <Button
                              size="sm"
                              onClick={async () => {
                                const res = await postAction(`/billing/doctor-payouts/${String(row.id)}/pay`, {}, 'Payout marked paid');
                                if (res) await loadPayouts();
                              }}
                            >
                              Mark payout paid
                            </Button>
                          ) : null}
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
            <Can anyOf={['billing:manage:payout', 'billing:approve:creditnote']}>
              <Stack gap={12} style={{ marginTop: 12 }}>
                <h3 style={{ margin: 0, fontSize: 14 }}>Automatic payout generation</h3>
                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <div style={{ width: 170 }}>
                    <Select label="Payout basis" value={payoutGenerateForm.basis} onChange={(e) => setPayoutGenerateForm({ ...payoutGenerateForm, basis: e.target.value })}>
                      <option value="INVOICE">Invoiced lines</option>
                      <option value="PAYMENT">Paid amounts</option>
                      <option value="CONSULTATION">Consultation charges</option>
                    </Select>
                  </div>
                  <div style={{ width: 140 }}>
                    <Input label="Payout generate period" value={payoutGenerateForm.period} placeholder="2026-12" onChange={(e) => setPayoutGenerateForm({ ...payoutGenerateForm, period: e.target.value })} />
                  </div>
                  <div style={{ width: 150 }}>
                    <Input label="Payout from date" type="date" value={payoutGenerateForm.from} onChange={(e) => setPayoutGenerateForm({ ...payoutGenerateForm, from: e.target.value })} />
                  </div>
                  <div style={{ width: 150 }}>
                    <Input label="Payout to date" type="date" value={payoutGenerateForm.to} onChange={(e) => setPayoutGenerateForm({ ...payoutGenerateForm, to: e.target.value })} />
                  </div>
                  <Button variant="outline" onClick={() => void generateDoctorPayouts()}>
                    Generate doctor payouts
                  </Button>
                </Stack>
                {payoutGenerateResult ? (
                  <StatusIndicator
                    tone="information"
                    label={`Generated ${String(payoutGenerateResult.generatedCount ?? 0)} payout(s), net ${formatInr(Number(payoutGenerateResult.totalNetPayoutInr ?? 0))}; duplicates ${String(payoutGenerateResult.duplicateCount ?? 0)}, skipped ${String(payoutGenerateResult.skippedCount ?? 0)}`}
                  />
                ) : null}
                <h3 style={{ margin: 0, fontSize: 14 }}>Record payout payment</h3>
                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <div style={{ width: 280 }}>
                    <Select label="Payout to pay" value={payoutPayForm.payoutId} onChange={(e) => setPayoutPayForm({ ...payoutPayForm, payoutId: e.target.value })}>
                      <option value="">Select approved payout</option>
                      {doctorPayouts
                        .filter((row) => row.status === 'APPROVED')
                        .map((row) => (
                          <option key={String(row.id)} value={String(row.id)}>
                            {String(row.doctorName ?? '')} — {formatInr(Number(row.netPayoutInr ?? 0))}
                          </option>
                        ))}
                    </Select>
                  </div>
                  <div style={{ width: 140 }}>
                    <Select label="Payout payment method" value={payoutPayForm.method} onChange={(e) => setPayoutPayForm({ ...payoutPayForm, method: e.target.value })}>
                      {['bank', 'neft', 'rtgs', 'upi', 'cheque', 'dd', 'cash'].map((method) => (
                        <option key={method} value={method}>
                          {method.toUpperCase()}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 160 }}>
                    <Input label="Payout payment ref" value={payoutPayForm.reference} onChange={(e) => setPayoutPayForm({ ...payoutPayForm, reference: e.target.value })} />
                  </div>
                  <div style={{ width: 150 }}>
                    <Input label="Payout paid on" type="date" value={payoutPayForm.paidOn} onChange={(e) => setPayoutPayForm({ ...payoutPayForm, paidOn: e.target.value })} />
                  </div>
                  <Button variant="outline" disabled={!payoutPayForm.payoutId} onClick={() => void payDoctorPayout()}>
                    Record payout payment
                  </Button>
                </Stack>
                <h3 style={{ margin: 0, fontSize: 14 }}>Manual doctor payout</h3>
                <div style={{ maxWidth: 520 }}>
                  <BillingDoctorPicker
                    apiFetch={apiFetch}
                    value={doctorPayoutForm.doctorId}
                    onChange={(doctorId) => setDoctorPayoutForm({ ...doctorPayoutForm, doctorId })}
                    label="Payout doctor"
                  />
                </div>
                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <div style={{ width: 170 }}>
                    <Input label="Payout doctor name" value={doctorPayoutForm.doctorName} onChange={(e) => setDoctorPayoutForm({ ...doctorPayoutForm, doctorName: e.target.value })} />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input label="Payout period" value={doctorPayoutForm.period} placeholder="2026-12" onChange={(e) => setDoctorPayoutForm({ ...doctorPayoutForm, period: e.target.value })} />
                  </div>
                  <div style={{ width: 150 }}>
                    <Input label="Payout gross (₹)" type="number" min={0} value={doctorPayoutForm.grossAmountInr} onChange={(e) => setDoctorPayoutForm({ ...doctorPayoutForm, grossAmountInr: e.target.value })} />
                  </div>
                  <div style={{ width: 130 }}>
                    <Input label="Payout share %" type="number" value={doctorPayoutForm.sharePct} onChange={(e) => setDoctorPayoutForm({ ...doctorPayoutForm, sharePct: e.target.value })} />
                  </div>
                  <div style={{ width: 130 }}>
                    <Input label="Payout TDS %" type="number" value={doctorPayoutForm.tdsPct} onChange={(e) => setDoctorPayoutForm({ ...doctorPayoutForm, tdsPct: e.target.value })} />
                  </div>
                  <Button
                    disabled={!doctorPayoutForm.doctorId.trim() || !(Number(doctorPayoutForm.grossAmountInr) >= 0) || doctorPayoutForm.grossAmountInr === ''}
                    onClick={() => void createDoctorPayout()}
                  >
                    Create doctor payout
                  </Button>
                </Stack>
              </Stack>
            </Can>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Compliance' ? (
        <Stack gap={12}>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>GST / HSN / SAC compliance</h2>
            <Stack direction="row" gap={8} align="flex-end" wrap>
              <div style={{ width: 260 }}>
                <Input label="Search HSN/SAC" value={hsnQuery} onChange={(e) => setHsnQuery(e.target.value)} />
              </div>
              <Button variant="outline" onClick={() => void loadCompliance()}>
                Search HSN/SAC
              </Button>
              <div style={{ width: 150 }}>
                <Input label="Validate HSN/SAC code" value={hsnValidateForm.code} onChange={(e) => setHsnValidateForm({ ...hsnValidateForm, code: e.target.value })} />
              </div>
              <div style={{ width: 190 }}>
                <Select label="Validate tax category" value={hsnValidateForm.taxCategory} onChange={(e) => setHsnValidateForm({ ...hsnValidateForm, taxCategory: e.target.value })}>
                  <option value="EXEMPT_SERVICE">Exempt service</option>
                  <option value="GOODS_GST_5">Goods GST 5%</option>
                  <option value="GOODS_GST_12">Goods GST 12%</option>
                </Select>
              </div>
              <Button variant="outline" onClick={() => void validateHsn()}>
                Validate HSN/SAC
              </Button>
            </Stack>
            {hsnValidation ? (
              <div style={{ marginTop: 8 }}>
                <StatusIndicator
                  tone={hsnValidation.valid ? 'success' : 'critical'}
                  label={`${String(hsnValidation.code ?? '')}: ${hsnValidation.valid ? 'Valid' : `Invalid (${String(hsnValidation.reason ?? '')})`} — ${String(hsnValidation.description ?? '')}`}
                />
              </div>
            ) : null}
            <div style={{ marginTop: 10 }}>
              <DataTable rows={hsnCodes} empty="No HSN/SAC codes." />
            </div>
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>E-way bills</h2>
            <DataTable rows={ewayBills} empty="No e-way bills." />
            <Can anyOf={['billing:manage:compliance', 'billing:write:invoice']}>
              <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 12 }}>
                <div style={{ width: 300 }}>
                  <Select label="E-way invoice" value={ewayForm.invoiceId} onChange={(e) => setEwayForm({ ...ewayForm, invoiceId: e.target.value })}>
                    <option value="">Select invoice</option>
                    {complianceInvoices.map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {String(row.invoiceNumber ?? row.id)} — {formatInr(Number(row.totalInr ?? 0))}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 140 }}>
                  <Input label="E-way vehicle no" value={ewayForm.vehicleNo} onChange={(e) => setEwayForm({ ...ewayForm, vehicleNo: e.target.value })} />
                </div>
                <div style={{ width: 170 }}>
                  <Input label="E-way transporter" value={ewayForm.transporterName} onChange={(e) => setEwayForm({ ...ewayForm, transporterName: e.target.value })} />
                </div>
                <div style={{ width: 130 }}>
                  <Input label="E-way distance km" type="number" min={1} value={ewayForm.distanceKm} onChange={(e) => setEwayForm({ ...ewayForm, distanceKm: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Select label="E-way supply type" value={ewayForm.supplyType} onChange={(e) => setEwayForm({ ...ewayForm, supplyType: e.target.value })}>
                    <option value="OUTWARD">Outward</option>
                    <option value="INWARD">Inward</option>
                  </Select>
                </div>
                <Button disabled={!ewayForm.invoiceId || !ewayForm.vehicleNo.trim()} onClick={() => void createEwayBill()}>
                  Generate e-way bill
                </Button>
              </Stack>
            </Can>
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Refund approval matrix &amp; IRP status</h2>
            <DataTable rows={refundMatrix} empty="No refund approval rules." />
            <Can anyOf={['billing:approve:discount', 'billing:approve:creditnote']}>
              <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 12 }}>
                <div style={{ width: 150 }}>
                  <Input label="Rule min amount (₹)" type="number" min={0} value={refundMatrixForm.minAmountInr} onChange={(e) => setRefundMatrixForm({ ...refundMatrixForm, minAmountInr: e.target.value })} />
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Rule max amount (₹)" type="number" min={0} value={refundMatrixForm.maxAmountInr} onChange={(e) => setRefundMatrixForm({ ...refundMatrixForm, maxAmountInr: e.target.value })} />
                </div>
                <div style={{ width: 260 }}>
                  <Input label="Rule permission" value={refundMatrixForm.requiredPermission} onChange={(e) => setRefundMatrixForm({ ...refundMatrixForm, requiredPermission: e.target.value })} />
                </div>
                <div style={{ width: 110 }}>
                  <Input label="Rule level" type="number" min={1} value={refundMatrixForm.level} onChange={(e) => setRefundMatrixForm({ ...refundMatrixForm, level: e.target.value })} />
                </div>
                <Button variant="outline" disabled={refundMatrixForm.minAmountInr === '' || !refundMatrixForm.requiredPermission.trim()} onClick={() => void saveRefundMatrixRule()}>
                  Save refund rule
                </Button>
              </Stack>
            </Can>
            {irpStatus ? (
              <div style={{ marginTop: 10 }}>
                <StatusIndicator
                  tone={irpStatus.configured ? 'success' : 'information'}
                  label={`IRP ${irpStatus.configured ? 'configured' : 'not configured'} — ${String(irpStatus.note ?? '')}`}
                />
              </div>
            ) : null}
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Collections' ? (
        <Stack gap={12}>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Cashier shift close</h2>
            <DataTable rows={cashups} empty="No cashier shifts." />
            <Can anyOf="billing:collect:payment">
              <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 12 }}>
                <div style={{ width: 150 }}>
                  <Input label="Opening float (₹)" type="number" min={0} value={cashupOpenForm.openingFloatInr} onChange={(e) => setCashupOpenForm({ ...cashupOpenForm, openingFloatInr: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Input label="Counter code" value={cashupOpenForm.counterCode} onChange={(e) => setCashupOpenForm({ ...cashupOpenForm, counterCode: e.target.value })} />
                </div>
                <div style={{ width: 180 }}>
                  <Input label="Counter name" value={cashupOpenForm.counterName} onChange={(e) => setCashupOpenForm({ ...cashupOpenForm, counterName: e.target.value })} />
                </div>
                <Button variant="outline" onClick={() => void openCashup()}>
                  Open cashier shift
                </Button>
                <div style={{ width: 260 }}>
                  <Select label="Close shift" value={cashupCloseForm.cashupId} onChange={(e) => setCashupCloseForm({ ...cashupCloseForm, cashupId: e.target.value })}>
                    <option value="">Select open shift</option>
                    {cashups
                      .filter((row) => row.status === 'OPEN')
                      .map((row) => (
                        <option key={String(row.id)} value={String(row.id)}>
                          {String(row.id)} — float {formatInr(Number(row.openingFloatInr ?? 0))}
                        </option>
                      ))}
                  </Select>
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Counted cash (₹)" type="number" min={0} value={cashupCloseForm.countedCashInr} onChange={(e) => setCashupCloseForm({ ...cashupCloseForm, countedCashInr: e.target.value })} />
                </div>
                <div style={{ width: 200 }}>
                  <Input label="Shift close note" value={cashupCloseForm.note} onChange={(e) => setCashupCloseForm({ ...cashupCloseForm, note: e.target.value })} />
                </div>
                <Button disabled={!cashupCloseForm.cashupId || cashupCloseForm.countedCashInr === ''} onClick={() => void closeCashup()}>
                  Close cashier shift
                </Button>
              </Stack>
            </Can>
            <div style={{ marginTop: 14 }}>
              <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Counter-wise daily collection split (cash / UPI / card)</h3>
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ width: 160 }}>
                  <Input label="Collection date" type="date" value={collectionSplitForm.date} onChange={(e) => setCollectionSplitForm({ ...collectionSplitForm, date: e.target.value })} />
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Collection counter code" value={collectionSplitForm.counterCode} onChange={(e) => setCollectionSplitForm({ ...collectionSplitForm, counterCode: e.target.value })} />
                </div>
                <Button variant="outline" onClick={() => void loadCollectionSplit()}>
                  Load daily split
                </Button>
              </Stack>
              {collectionSplit ? (
                <div style={{ marginTop: 10 }}>
                  <StatusIndicator
                    tone="information"
                    label={`${String(collectionSplit.date ?? '')}: ${String(collectionSplit.paymentCount ?? 0)} payment(s), total ${formatInr(Number(collectionSplit.grandTotalInr ?? 0))}`}
                  />
                  <DataTable rows={asRows(collectionSplit.counters)} empty="No collections for this day." />
                  <DataTable rows={asRows(collectionSplit.shifts)} empty="No shifts for this day." />
                </div>
              ) : null}
            </div>
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Payment reconciliation</h2>
            <DataTable rows={reconStatements} empty="No reconciliation statements." />
            <Can anyOf="billing:write:invoice">
              <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 12 }}>
                <div style={{ width: 140 }}>
                  <Select label="Recon payment method" value={reconForm.method} onChange={(e) => setReconForm({ ...reconForm, method: e.target.value })}>
                    {PAYMENT_METHODS.map((method) => (
                      <option key={method} value={method}>
                        {method.toUpperCase()}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 210 }}>
                  <Input label="Recon period start" type="datetime-local" value={reconForm.periodStart} onChange={(e) => setReconForm({ ...reconForm, periodStart: e.target.value })} />
                </div>
                <div style={{ width: 210 }}>
                  <Input label="Recon period end" type="datetime-local" value={reconForm.periodEnd} onChange={(e) => setReconForm({ ...reconForm, periodEnd: e.target.value })} />
                </div>
                <div style={{ width: 160 }}>
                  <Input label="Statement total (₹)" type="number" min={0} value={reconForm.statementTotalInr} onChange={(e) => setReconForm({ ...reconForm, statementTotalInr: e.target.value })} />
                </div>
                <Button
                  variant="outline"
                  disabled={!reconForm.periodStart || !reconForm.periodEnd || reconForm.statementTotalInr === ''}
                  onClick={() => void createReconStatement()}
                >
                  Record reconciliation
                </Button>
              </Stack>
            </Can>
            <Can anyOf={['billing:approve:creditnote', 'billing:approve:discount']}>
              <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 10 }}>
                <div style={{ width: 280 }}>
                  <Select label="Resolve reconciliation" value={reconResolveForm.statementId} onChange={(e) => setReconResolveForm({ ...reconResolveForm, statementId: e.target.value })}>
                    <option value="">Select statement</option>
                    {reconStatements.map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {statusLabel(String(row.method ?? ''))} — {statusLabel(String(row.status ?? ''))} ({formatInr(Number(row.varianceInr ?? 0))})
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ flex: 1, minWidth: 220 }}>
                  <Input label="Reconciliation resolution note" value={reconResolveForm.resolutionNote} onChange={(e) => setReconResolveForm({ ...reconResolveForm, resolutionNote: e.target.value })} />
                </div>
                <Button variant="outline" disabled={!reconResolveForm.statementId || !reconResolveForm.resolutionNote.trim()} onClick={() => void resolveReconStatement()}>
                  Resolve reconciliation
                </Button>
              </Stack>
            </Can>
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Cashier handover</h2>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Cash handed</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Note</TableHead>
                  <TableHead>Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {handovers.length === 0 ? (
                  <TableRow>
                    <TableCell>No handovers.</TableCell>
                  </TableRow>
                ) : (
                  handovers.map((row) => (
                    <TableRow key={String(row.id)}>
                      <TableCell>{formatInr(Number(row.cashHandedInr ?? 0))}</TableCell>
                      <TableCell>
                        <Badge variant="neutral">{statusLabel(String(row.status ?? ''))}</Badge>
                      </TableCell>
                      <TableCell>{String(row.note ?? '-')}</TableCell>
                      <TableCell>
                        {row.status === 'PENDING' ? (
                          <Can anyOf="billing:collect:payment">
                            <Button size="sm" variant="outline" onClick={() => void acknowledgeHandover(String(row.id))}>
                              Acknowledge handover
                            </Button>
                          </Can>
                        ) : null}
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
            <Can anyOf="billing:collect:payment">
              <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 12 }}>
                <div style={{ width: 260 }}>
                  <Select label="Handover shift" value={handoverForm.cashupId} onChange={(e) => setHandoverForm({ ...handoverForm, cashupId: e.target.value })}>
                    <option value="">No shift link</option>
                    {cashups.map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {String(row.id)} — {statusLabel(String(row.status ?? ''))}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 280 }}>
                  <Select label="To cashier" value={handoverForm.toCashierId} onChange={(e) => setHandoverForm({ ...handoverForm, toCashierId: e.target.value })}>
                    <option value="">Select cashier</option>
                    {counterStaff.map((staff) => (
                      <option key={String(staff.id)} value={String(staff.id)}>
                        {String(staff.displayName ?? staff.email ?? '')} {Array.isArray(staff.roles) ? `(${(staff.roles as unknown[]).join(', ')})` : ''}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Cash handed (₹)" type="number" min={0} value={handoverForm.cashHandedInr} onChange={(e) => setHandoverForm({ ...handoverForm, cashHandedInr: e.target.value })} />
                </div>
                <div style={{ width: 200 }}>
                  <Input label="Handover note" value={handoverForm.note} onChange={(e) => setHandoverForm({ ...handoverForm, note: e.target.value })} />
                </div>
                <Button disabled={!handoverForm.toCashierId.trim() || handoverForm.cashHandedInr === ''} onClick={() => void createHandover()}>
                  Record handover
                </Button>
              </Stack>
            </Can>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Credit' ? (
        <Stack gap={12}>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Patient credit ledger &amp; outstanding aging</h2>
            <Stack direction="row" gap={8} align="flex-end" wrap>
              <div style={{ flex: 1, minWidth: 220 }}>
                <Input
                  label={t('Find patient')}
                  placeholder={t('Name, MRN, phone...')}
                  value={creditQuery}
                  onChange={(e) => setCreditQuery(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter') void searchCreditPatients();
                  }}
                />
              </div>
              <Button variant="outline" onClick={() => void searchCreditPatients()}>
                Search credit patient
              </Button>
            </Stack>
            {creditPatientResults.length > 0 ? (
              <Stack gap={4} style={{ marginTop: 8 }}>
                {creditPatientResults.map((patient) => (
                  <button
                    key={patient.id}
                    type="button"
                    onClick={() => {
                      setCreditPatient(patient);
                      setCreditPatientResults([]);
                      setCreditQuery('');
                    }}
                    style={{
                      display: 'flex',
                      justifyContent: 'space-between',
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
            {creditPatient ? (
              <Stack direction="row" gap={8} align="center" style={{ marginTop: 8 }}>
                <StatusIndicator tone="success" label={`Credit patient: ${fullName(creditPatient)} (MRN ${creditPatient.mrn ?? '—'})`} />
                <Button variant="outline" size="sm" onClick={() => void loadCredit()}>
                  Load ledger
                </Button>
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => void openPrint(`/billing/patients/${encodeURIComponent(creditPatient.id)}/statement`, 'Patient credit statement', 'a4')}
                >
                  Print statement
                </Button>
              </Stack>
            ) : null}
            {creditLedger ? (
              <div style={{ marginTop: 10 }}>
                <StatusIndicator
                  tone="information"
                  label={`Outstanding ${formatInr(Number(creditLedger.outstandingInr ?? 0))}; advance ${formatInr(Number(creditLedger.advanceInr ?? 0))}; debited ${formatInr(Number(creditLedger.totalDebitedInr ?? 0))}; credited ${formatInr(Number(creditLedger.totalCreditedInr ?? 0))}`}
                />
                <DataTable rows={asRows(creditLedger.entries)} empty="No credit ledger entries." />
              </div>
            ) : null}
            {creditAging ? (
              <div style={{ marginTop: 12 }}>
                <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>{`Outstanding aging (${String(creditAging.asOf ?? '')})`}</h3>
                <StatusIndicator tone="information" label={`Total outstanding ${formatInr(Number(creditAging.totalOutstandingInr ?? 0))} across ${String(creditAging.openInvoices ?? 0)} invoice(s)`} />
                <DataTable rows={asRows(creditAging.rows)} empty="No outstanding invoices." />
                <DataTable rows={asRows(creditAging.byPatient)} empty="No patient balances." />
              </div>
            ) : null}
          </ContentPanel>

          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Collection follow-up &amp; reminders</h2>
            <Can anyOf="billing:manage:credit">
              <Stack gap={10}>
                <h3 style={{ margin: 0, fontSize: 14 }}>Credit / debit adjustment</h3>
                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <div style={{ width: 150 }}>
                    <Select label="Adjustment type" value={creditAdjustForm.entryType} onChange={(e) => setCreditAdjustForm({ ...creditAdjustForm, entryType: e.target.value })}>
                      <option value="CREDIT">Credit (reduce balance)</option>
                      <option value="DEBIT">Debit (increase balance)</option>
                    </Select>
                  </div>
                  <div style={{ width: 150 }}>
                    <Input label="Adjustment amount (₹)" type="number" min={0} value={creditAdjustForm.amountInr} onChange={(e) => setCreditAdjustForm({ ...creditAdjustForm, amountInr: e.target.value })} />
                  </div>
                  <div style={{ flex: 1, minWidth: 220 }}>
                    <Input label="Adjustment reason" value={creditAdjustForm.reason} onChange={(e) => setCreditAdjustForm({ ...creditAdjustForm, reason: e.target.value })} />
                  </div>
                  <Button
                    variant="outline"
                    disabled={!creditPatient || !(Number(creditAdjustForm.amountInr) > 0) || !creditAdjustForm.reason.trim()}
                    onClick={() => void createCreditAdjustment()}
                  >
                    Record adjustment
                  </Button>
                </Stack>
                <h3 style={{ margin: 0, fontSize: 14 }}>Create collection follow-up</h3>
                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <div style={{ width: 240 }}>
                    <Select label="Follow-up invoice" value={creditFollowUpForm.invoiceId} onChange={(e) => setCreditFollowUpForm({ ...creditFollowUpForm, invoiceId: e.target.value })}>
                      <option value="">Patient-level follow-up</option>
                      {asRows(creditAging?.rows)
                        .filter((row) => !creditPatient || String(row.patientId) === creditPatient.id)
                        .map((row) => (
                          <option key={String(row.invoiceId)} value={String(row.invoiceId)}>
                            {String(row.invoiceNumber ?? '')} — due {formatInr(Number(row.amountDueInr ?? 0))}
                          </option>
                        ))}
                    </Select>
                  </div>
                  <div style={{ width: 150 }}>
                    <Input label="Follow-up next date" type="date" value={creditFollowUpForm.nextFollowUpDate} onChange={(e) => setCreditFollowUpForm({ ...creditFollowUpForm, nextFollowUpDate: e.target.value })} />
                  </div>
                  <div style={{ width: 160 }}>
                    <Input label="Follow-up promised (₹)" type="number" min={0} value={creditFollowUpForm.promisedAmountInr} onChange={(e) => setCreditFollowUpForm({ ...creditFollowUpForm, promisedAmountInr: e.target.value })} />
                  </div>
                  <div style={{ flex: 1, minWidth: 220 }}>
                    <Input label="Follow-up notes" value={creditFollowUpForm.notes} onChange={(e) => setCreditFollowUpForm({ ...creditFollowUpForm, notes: e.target.value })} />
                  </div>
                  <Button variant="outline" disabled={!creditPatient} onClick={() => void createCreditFollowUp()}>
                    Create follow-up
                  </Button>
                </Stack>
                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <div style={{ width: 280 }}>
                    <Select label="Follow-up item" value={creditFollowUpActivity.id} onChange={(e) => setCreditFollowUpActivity({ ...creditFollowUpActivity, id: e.target.value })}>
                      <option value="">Select follow-up</option>
                      {creditFollowUps.map((row) => (
                        <option key={String(row.id)} value={String(row.id)}>
                          {statusLabel(String(row.status ?? ''))} — {String(row.nextFollowUpDate ?? '—')} ({formatInr(Number(row.promisedAmountInr ?? 0))})
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 150 }}>
                    <Select label="Follow-up status" value={creditFollowUpActivity.status} onChange={(e) => setCreditFollowUpActivity({ ...creditFollowUpActivity, status: e.target.value })}>
                      <option value="OPEN">Open</option>
                      <option value="CONTACTED">Contacted</option>
                      <option value="PROMISED">Promised</option>
                      <option value="ESCALATED">Escalated</option>
                      <option value="RESOLVED">Resolved</option>
                    </Select>
                  </div>
                  <div style={{ flex: 1, minWidth: 200 }}>
                    <Input label="Follow-up activity note" value={creditFollowUpActivity.note} onChange={(e) => setCreditFollowUpActivity({ ...creditFollowUpActivity, note: e.target.value })} />
                  </div>
                  <div style={{ width: 160 }}>
                    <Input label="Follow-up activity next date" type="date" value={creditFollowUpActivity.nextFollowUpDate} onChange={(e) => setCreditFollowUpActivity({ ...creditFollowUpActivity, nextFollowUpDate: e.target.value })} />
                  </div>
                  <Button variant="outline" disabled={!creditFollowUpActivity.id} onClick={() => void recordCreditFollowUp()}>
                    Record follow-up activity
                  </Button>
                </Stack>
                <h3 style={{ margin: 0, fontSize: 14 }}>Reminders</h3>
                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <div style={{ width: 240 }}>
                    <Select label="Reminder invoice" value={creditReminderForm.invoiceId} onChange={(e) => setCreditReminderForm({ ...creditReminderForm, invoiceId: e.target.value })}>
                      <option value="">Patient-level reminder</option>
                      {asRows(creditAging?.rows)
                        .filter((row) => !creditPatient || String(row.patientId) === creditPatient.id)
                        .map((row) => (
                          <option key={String(row.invoiceId)} value={String(row.invoiceId)}>
                            {String(row.invoiceNumber ?? '')} — due {formatInr(Number(row.amountDueInr ?? 0))}
                          </option>
                        ))}
                    </Select>
                  </div>
                  <div style={{ width: 150 }}>
                    <Select label="Reminder channel" value={creditReminderForm.channel} onChange={(e) => setCreditReminderForm({ ...creditReminderForm, channel: e.target.value })}>
                      <option value="SMS">SMS</option>
                      <option value="WHATSAPP">WhatsApp</option>
                      <option value="CALL">Call</option>
                      <option value="EMAIL">Email</option>
                      <option value="LETTER">Letter</option>
                    </Select>
                  </div>
                  <div style={{ width: 160 }}>
                    <Input label="Reminder due date" type="date" value={creditReminderForm.dueDate} onChange={(e) => setCreditReminderForm({ ...creditReminderForm, dueDate: e.target.value })} />
                  </div>
                  <div style={{ flex: 1, minWidth: 220 }}>
                    <Input label="Reminder message" value={creditReminderForm.message} onChange={(e) => setCreditReminderForm({ ...creditReminderForm, message: e.target.value })} />
                  </div>
                  <Button variant="outline" disabled={!creditPatient} onClick={() => void createCreditReminder()}>
                    Queue reminder
                  </Button>
                  <Button variant="outline" onClick={() => void generateCreditReminders()}>
                    Generate overdue reminders
                  </Button>
                </Stack>
              </Stack>
            </Can>
            <div style={{ marginTop: 10 }}>
              <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Follow-ups</h3>
              <DataTable rows={creditFollowUps} empty="No collection follow-ups." />
              <h3 style={{ margin: '10px 0 6px', fontSize: 14 }}>Reminder queue</h3>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Channel</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead>Due</TableHead>
                    <TableHead>Message</TableHead>
                    <TableHead>Actions</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {creditReminders.length === 0 ? (
                    <TableRow>
                      <TableCell>No reminders.</TableCell>
                    </TableRow>
                  ) : (
                    creditReminders.map((row) => (
                      <TableRow key={String(row.id)}>
                        <TableCell>{String(row.channel ?? '')}</TableCell>
                        <TableCell>{statusLabel(String(row.status ?? ''))}</TableCell>
                        <TableCell>{String(row.dueDate ?? '—')}</TableCell>
                        <TableCell>{String(row.message ?? '')}</TableCell>
                        <TableCell>
                          {row.status === 'PENDING' ? (
                            <Can anyOf="billing:manage:credit">
                              <Button size="sm" variant="outline" onClick={() => void markReminderSent(String(row.id))}>
                                Mark reminder sent
                              </Button>
                            </Can>
                          ) : null}
                        </TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </div>
          </ContentPanel>
        </Stack>
      ) : null}

      {printState ? (
        <PrintViewModal
          open={printState.open}
          title={printState.title}
          html={printState.html}
          thermalText={printState.thermalText}
          format={printState.format}
          onFormatChange={(format) => void changePrintFormat(format)}
          onClose={() => setPrintState(null)}
        />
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
          {invoiceContextLoading ? (
            <StatusIndicator tone="information" label="Loading patient visits and posted charges..." />
          ) : null}
          <Select
            label="Visit / encounter context"
            value={invoiceVisitId ? `visit:${invoiceVisitId}` : invoiceEncounterId ? `encounter:${invoiceEncounterId}` : ''}
            onChange={(e) => {
              const value = e.target.value;
              if (value.startsWith('visit:')) {
                setInvoiceVisitId(value.slice(6));
                setInvoiceEncounterId('');
              } else if (value.startsWith('encounter:')) {
                setInvoiceVisitId('');
                setInvoiceEncounterId(value.slice(10));
              } else {
                setInvoiceVisitId('');
                setInvoiceEncounterId('');
              }
            }}
          >
            <option value="">All posted charges for this patient</option>
            {activeVisitId && !invoiceVisits.some((visit) => visit.id === activeVisitId) ? (
              <option value={`visit:${activeVisitId}`}>
                Active visit{activeVisitNumber ? ` ${activeVisitNumber}` : ''}
              </option>
            ) : null}
            {invoiceVisits.map((visit) => (
              <option key={visit.id} value={`visit:${visit.id}`}>
                Visit {visit.visitNumber} - {statusLabel(visit.visitType)} ({statusLabel(visit.status)})
              </option>
            ))}
            {invoiceEncounters.map((encounter) => (
              <option key={encounter.encounterId} value={`encounter:${encounter.encounterId}`}>
                Encounter {encounter.date ? formatIndianDateTime(encounter.date) : encounter.encounterId.slice(0, 8)}
                {encounter.type ? ` - ${encounter.type}` : ''}
                {encounter.reason ? ` - ${encounter.reason}` : ''}
              </option>
            ))}
          </Select>
          {(() => {
            const visibleCharges = invoiceCharges.filter(
              (charge) =>
                charge.status === 'posted' &&
                (!invoiceVisitId || charge.visitId === invoiceVisitId) &&
                (!invoiceEncounterId || charge.encounterId === invoiceEncounterId),
            );
            const total = visibleCharges.reduce((sum, charge) => sum + (charge.totalInr ?? 0), 0);
            return visibleCharges.length > 0 ? (
              <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                {visibleCharges.length} posted charge(s) totalling {formatInr(total)} will be invoiced:{' '}
                {visibleCharges
                  .slice(0, 6)
                  .map((charge) => charge.chargeName)
                  .join(', ')}
                {visibleCharges.length > 6 ? '...' : ''}
              </span>
            ) : (
              <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                No posted charges match this context. Post charges first or choose a different visit/encounter.
              </span>
            );
          })()}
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
        description={detail ? statusLabel(detail.invoice.status) : undefined}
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
              <Badge variant={invoiceStatusVariants[detail.invoice.status] ?? 'neutral'}>{statusLabel(detail.invoice.status)}</Badge>
              {detail.invoice.eInvoiceRequired ? <Badge variant="warning">E-invoice required</Badge> : null}
              <Button
                size="sm"
                variant="outline"
                onClick={() => void openPrint(`/billing/invoices/${encodeURIComponent(detail.invoice.id)}/print`, `Invoice ${detail.invoice.invoiceNumber}`, 'a4')}
              >
                Print final bill
              </Button>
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
                    <TableHead>Actions</TableHead>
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
                        <TableCell>
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={() => void openPrint(`/billing/payments/${encodeURIComponent(p.id)}/receipt`, `Receipt ${p.id.slice(0, 8)}`, 'thermal')}
                          >
                            Print receipt
                          </Button>
                        </TableCell>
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
                        <TableCell>{statusLabel(refund.status)}</TableCell>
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
                              {statusLabel(payment.method)} — {formatInr(payment.amountInr)} ({statusLabel(payment.status ?? 'completed')})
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
              <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>SPLIT BILLING</div>
              <DataTable rows={splitAllocations} empty="No split allocations." />
              <Can anyOf="billing:write:invoice">
                <Stack gap={8} style={{ marginTop: 8 }}>
                  {splitForm.rows.map((row, index) => (
                    <Stack key={index} direction="row" gap={8} align="flex-end" wrap>
                      <div style={{ width: 150 }}>
                        <Select
                          label={`Split payer type ${index + 1}`}
                          value={String(row.payerType ?? 'PATIENT')}
                          onChange={(e) => {
                            const rows = [...splitForm.rows];
                            rows[index] = { ...row, payerType: e.target.value };
                            setSplitForm({ rows });
                          }}
                        >
                          <option value="PATIENT">Patient</option>
                          <option value="INSURANCE">Insurance</option>
                          <option value="SCHEME">Scheme</option>
                          <option value="CORPORATE">Corporate</option>
                          <option value="GOVERNMENT">Government</option>
                        </Select>
                      </div>
                      <div style={{ width: 180 }}>
                        <Input
                          label={`Split payer name ${index + 1}`}
                          value={String(row.payerName ?? '')}
                          onChange={(e) => {
                            const rows = [...splitForm.rows];
                            rows[index] = { ...row, payerName: e.target.value };
                            setSplitForm({ rows });
                          }}
                        />
                      </div>
                      <div style={{ width: 150 }}>
                        <Input
                          label={`Split amount ${index + 1} (₹)`}
                          type="number"
                          min={0}
                          value={String(row.amountInr ?? '')}
                          onChange={(e) => {
                            const rows = [...splitForm.rows];
                            rows[index] = { ...row, amountInr: e.target.value };
                            setSplitForm({ rows });
                          }}
                        />
                      </div>
                      <Button
                        size="sm"
                        variant="outline"
                        disabled={splitForm.rows.length <= 1}
                        onClick={() => setSplitForm({ rows: splitForm.rows.filter((_, i) => i !== index) })}
                      >
                        Remove split line
                      </Button>
                    </Stack>
                  ))}
                  <Stack direction="row" gap={8}>
                    <Button
                      size="sm"
                      variant="outline"
                      onClick={() => setSplitForm({ rows: [...splitForm.rows, { payerType: 'INSURANCE', payerName: '', amountInr: '' }] })}
                    >
                      Add split line
                    </Button>
                    <Button size="sm" onClick={() => void saveSplitBilling()}>
                      Save split billing
                    </Button>
                  </Stack>
                </Stack>
              </Can>
            </div>

            <div>
              <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>FINAL BILL AUDIT</div>
              <DataTable rows={finalAudits} empty="No final bill audits." />
              <Can anyOf={['billing:write:invoice', 'billing:approve:creditnote']}>
                <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 8 }}>
                  <Button variant="outline" onClick={() => void runFinalAudit()}>
                    Run final bill audit
                  </Button>
                  <div style={{ width: 220 }}>
                    <Input label="Final audit note" value={finalAuditNote} onChange={(e) => setFinalAuditNote(e.target.value)} />
                  </div>
                  <Button variant="outline" onClick={() => void approveFinalAudit()}>
                    Approve final bill audit
                  </Button>
                </Stack>
              </Can>
            </div>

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
                  <Button variant="outline" loading={eInvoiceBusy} onClick={() => void sendEInvoice('irp')}>
                    Send to IRP (live hook)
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
                        <TableCell>{statusLabel(String(submission.status ?? ''))}</TableCell>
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
