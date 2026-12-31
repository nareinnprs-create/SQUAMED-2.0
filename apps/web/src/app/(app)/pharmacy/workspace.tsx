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
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { statusLabel } from '@/lib/labels';
import { formatInr, formatIndianDate, formatIndianDateTime } from '@/lib/format-inr';
import { PharmacyDepthPanel } from './PharmacyDepthPanel';
import { PharmacyIndiaPanel } from './PharmacyIndiaPanel';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const TABS = ['Dispensing', 'Stock', 'Expiry alerts', 'Indents', 'GRN', 'Registers', 'OPD retail sale', 'Regulatory', 'Ward bins', 'Substitution approvals', 'Satellite stock', 'IPD orders', 'IV admixtures', 'NDPS register', 'Cold chain', 'Auto-reorder', 'Substitution', 'Rx audit', 'Analytics'];
const DEPTH_TABS = new Set(['IPD orders', 'IV admixtures', 'NDPS register', 'Cold chain', 'Auto-reorder', 'Substitution', 'Rx audit', 'Analytics']);
const INDIA_TABS = new Set(['OPD retail sale', 'Regulatory', 'Ward bins', 'Substitution approvals', 'Satellite stock']);

const dispenseStatusVariants: Record<string, BadgeVariant> = {
  dispensed: 'information',
  verified: 'success',
  returned: 'neutral',
  cancelled: 'critical',
};

const indentStatusVariants: Record<string, BadgeVariant> = {
  requested: 'warning',
  partially_issued: 'information',
  issued: 'success',
  partially_returned: 'information',
  returned: 'neutral',
  received: 'success',
  cancelled: 'critical',
};

interface PatientSummary {
  id: string;
  mrn: string | null;
  firstName: string | null;
  lastName: string | null;
}

interface DrugOption {
  id: string;
  code: string;
  name: string;
  isControlled: boolean | null;
  schedule: string | null;
}

interface PharmacyStockView {
  id: string;
  drugId: string | null;
  drugName: string;
  drugCode: string | null;
  batchNumber: string | null;
  expiryDate: string | null;
  daysToExpiry: number | null;
  expiryStatus: string | null;
  quantityOnHand: number;
  reorderLevel: number | null;
  unitPrice: number | null;
  location: string | null;
  schedule: string;
  isActive: boolean;
}

interface Dispensation {
  id: string;
  drugName: string;
  quantity: number;
  returnedQuantity: number;
  unitPrice: number | null;
  totalPrice: number;
  status: string;
  batchNumber: string | null;
  expiryDate: string | null;
  schedule: string | null;
  dispensedAt: string | null;
  verifiedAt: string | null;
  prescriptionId?: string | null;
  chargeId?: string | null;
  invoiceId?: string | null;
  billed?: boolean;
  billedAt?: string | null;
}

interface ExpiryAlerts {
  windowDays: number;
  expired: PharmacyStockView[];
  nearExpiry: PharmacyStockView[];
}

interface Indent {
  id: string;
  drugId: string | null;
  drugName: string;
  quantityRequested: number;
  quantityReceived: number;
  quantityIssued: number;
  quantityReturned: number;
  status: string;
  ward: string | null;
  note: string | null;
  receivedAt: string | null;
}

interface PurchaseOrderLine {
  itemCode: string;
  itemName: string;
  quantity: number;
  unitPriceInr: number;
  drugId: string | null;
}

interface PurchaseOrder {
  id: string;
  number: string;
  vendorName: string | null;
  status: string;
  totalInr: number;
  issuedAt: string | null;
  lines: PurchaseOrderLine[];
}

interface ControlledRegisterRow {
  id: string;
  dispensationId: string | null;
  drugName: string;
  schedule: string | null;
  patientId: string | null;
  batchNumber: string | null;
  quantity: number;
  dispensedBy: string | null;
  secondAuthorizerId: string;
  occurredAt: string | null;
}

interface DispensingRegisterRow {
  dispensationId: string | null;
  prescriptionId: string | null;
  patientId: string;
  drugName: string;
  schedule: string;
  batchNumber: string | null;
  quantity: number;
  returnedQuantity: number;
  status: string;
  dispensedAt: string | null;
  dispensedBy: string | null;
  verifiedAt: string | null;
}

interface Authorizer {
  id: string;
  displayName: string;
  email: string;
}

interface Notice {
  tone: StatusTone;
  label: string;
}

interface PrescriptionRow {
  id: string | null;
  drugName: string;
  dose: string | null;
  frequencyCode: string | null;
  quantity: number | null;
  status: string;
}

function fullName(patient: PatientSummary): string {
  return [patient.firstName, patient.lastName].filter(Boolean).join(' ') || 'Unnamed patient';
}

function formatDate(value: string | null | undefined): string {
  if (!value) return '-';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : formatIndianDate(date);
}

function expiryVariant(status: string | null): BadgeVariant {
  if (status === 'EXPIRED') return 'critical';
  if (status === 'NEAR_EXPIRY') return 'warning';
  return 'success';
}

function shortId(value: string | null | undefined): string {
  if (!value) return '-';
  return value.length > 8 ? `${value.slice(0, 8)}...` : value;
}

export function PharmacyWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState('Dispensing');
  const [stock, setStock] = useState<PharmacyStockView[]>([]);
  const [drugs, setDrugs] = useState<DrugOption[]>([]);
  const [authorizers, setAuthorizers] = useState<Authorizer[]>([]);
  const [search, setSearch] = useState('');
  const [expiry, setExpiry] = useState<ExpiryAlerts | null>(null);
  const [expiryDays, setExpiryDays] = useState('30');
  const [indents, setIndents] = useState<Indent[]>([]);
  const [purchaseOrders, setPurchaseOrders] = useState<PurchaseOrder[]>([]);
  const [controlledRegister, setControlledRegister] = useState<ControlledRegisterRow[]>([]);
  const [dispensingRegister, setDispensingRegister] = useState<DispensingRegisterRow[]>([]);
  const [registerSchedule, setRegisterSchedule] = useState('ALL');

  const [dispensations, setDispensations] = useState<Dispensation[]>([]);
  const [patientQuery, setPatientQuery] = useState('');
  const [patientResults, setPatientResults] = useState<PatientSummary[]>([]);
  const [searchingPatient, setSearchingPatient] = useState(false);
  const [selectedPatient, setSelectedPatient] = useState<PatientSummary | null>(null);
  const [patientPrescriptions, setPatientPrescriptions] = useState<PrescriptionRow[]>([]);
  const [selectedRxId, setSelectedRxId] = useState('');
  const [drugQuery, setDrugQuery] = useState('');
  const [drugResults, setDrugResults] = useState<PharmacyStockView[]>([]);
  const [searchingDrug, setSearchingDrug] = useState(false);
  const [selectedStock, setSelectedStock] = useState<PharmacyStockView | null>(null);
  const [dispenseQty, setDispenseQty] = useState('');
  const [dispenseUnitPrice, setDispenseUnitPrice] = useState('');
  const [secondAuthorizerId, setSecondAuthorizerId] = useState('');
  const [notes, setNotes] = useState('');
  const [dispenseBarcode, setDispenseBarcode] = useState('');
  const [prescriptionNumber, setPrescriptionNumber] = useState('');
  const [prescriberName, setPrescriberName] = useState('');
  const [prescriberRegNo, setPrescriberRegNo] = useState('');
  const [patientName, setPatientName] = useState('');
  const [fefoOverrideReason, setFefoOverrideReason] = useState('');
  const [doctorApprovalId, setDoctorApprovalId] = useState('');
  const [patientApprovals, setPatientApprovals] = useState<Array<{ id: string; fromDrugName: string; toDrugName: string; status: string }>>([]);
  const [dispensingResult, setDispensingResult] = useState<{
    total: number;
    patientId: string;
    chargeId?: string | null;
    invoiceId?: string | null;
    billed?: boolean;
  } | null>(null);
  const [dispensing, setDispensing] = useState(false);

  const [error, setError] = useState<string | null>(null);
  const [modalError, setModalError] = useState<string | null>(null);
  const [notice, setNotice] = useState<Notice | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [working, setWorking] = useState<string | null>(null);

  const [addOpen, setAddOpen] = useState(false);
  const [newStock, setNewStock] = useState({
    drugId: '',
    drugName: '',
    drugCode: '',
    batchNumber: '',
    expiryDate: '',
    quantityOnHand: '',
    reorderLevel: '',
    unitPrice: '',
    location: '',
    schedule: 'OTC',
    barcode: '',
    ward: '',
    binCode: '',
    gstRate: '5',
  });

  const [adjustTarget, setAdjustTarget] = useState<PharmacyStockView | null>(null);
  const [adjustDelta, setAdjustDelta] = useState('');
  const [adjustReason, setAdjustReason] = useState('');
  const [wastageTarget, setWastageTarget] = useState<PharmacyStockView | null>(null);
  const [wastageQty, setWastageQty] = useState('');
  const [wastageReason, setWastageReason] = useState('');

  const [returnTarget, setReturnTarget] = useState<Dispensation | null>(null);
  const [returnQty, setReturnQty] = useState('');
  const [returnReason, setReturnReason] = useState('');

  const [indentOpen, setIndentOpen] = useState(false);
  const [newIndent, setNewIndent] = useState({ ward: '', drugId: '', quantityRequested: '', note: '' });
  const [indentAction, setIndentAction] = useState<{ kind: 'issue' | 'return' | 'receive'; indent: Indent } | null>(null);
  const [indentActionQty, setIndentActionQty] = useState('');
  const [indentActionNote, setIndentActionNote] = useState('');

  const [grnOrder, setGrnOrder] = useState<PurchaseOrder | null>(null);
  const [grnLines, setGrnLines] = useState<
    Array<{ itemCode: string; itemName: string; quantity: string; batchNumber: string; expiryDate: string; unitPrice: string; schedule: string }>
  >([]);
  const [grnNotes, setGrnNotes] = useState('');

  const [loading, setLoading] = useState(true);

  const loadStock = useCallback(async () => {
    setLoading(true);
    try {
      const query = search.trim() ? `?search=${encodeURIComponent(search)}` : '';
      const data = await apiFetch<PharmacyStockView[]>(`/pharmacy/stock${query}`);
      setStock(data ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load stock');
    } finally {
      setLoading(false);
    }
  }, [apiFetch, search]);

  const loadExpiry = useCallback(async () => {
    try {
      const days = Number(expiryDays) || 30;
      const data = await apiFetch<ExpiryAlerts>(`/pharmacy/stock/expiry-alerts?days=${days}`);
      setExpiry(data ?? null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load expiry alerts');
    }
  }, [apiFetch, expiryDays]);

  const loadIndents = useCallback(async () => {
    try {
      setIndents((await apiFetch<Indent[]>('/pharmacy/indents')) ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load indents');
    }
  }, [apiFetch]);

  const loadPurchaseOrders = useCallback(async () => {
    try {
      setPurchaseOrders((await apiFetch<PurchaseOrder[]>('/pharmacy/purchase-orders')) ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load purchase orders');
    }
  }, [apiFetch]);

  const loadRegisters = useCallback(async () => {
    try {
      const [controlled, register] = await Promise.all([
        apiFetch<ControlledRegisterRow[]>('/pharmacy/controlled-register'),
        apiFetch<DispensingRegisterRow[]>(`/pharmacy/dispensing-register?schedule=${encodeURIComponent(registerSchedule)}`),
      ]);
      setControlledRegister(controlled ?? []);
      setDispensingRegister(register ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load registers');
    }
  }, [apiFetch, registerSchedule]);

  const loadDispensations = useCallback(async () => {
    if (!selectedPatient) return;
    try {
      const data = await apiFetch<Dispensation[]>(
        `/pharmacy/dispensations?patientId=${encodeURIComponent(selectedPatient.id)}`,
      );
      setDispensations(data ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load dispensations');
    }
  }, [apiFetch, selectedPatient]);

  useEffect(() => {
    void loadStock();
  }, [loadStock]);

  useEffect(() => {
    void apiFetch<DrugOption[]>('/master-data/drugs?size=200&active=true')
      .then((rows) => setDrugs(rows ?? []))
      .catch((e: Error) => {
        setDrugs([]);
        setError(e.message || 'Failed to load drugs');
      });
    void apiFetch<Authorizer[]>('/pharmacy/authorizers')
      .then((rows) => setAuthorizers(rows ?? []))
      .catch((e: Error) => {
        setAuthorizers([]);
        setError(e.message || 'Failed to load authorizers');
      });
  }, [apiFetch]);

  useEffect(() => {
    if (tab === 'Expiry alerts') void loadExpiry();
    if (tab === 'Indents') void loadIndents();
    if (tab === 'GRN') void loadPurchaseOrders();
    if (tab === 'Registers') void loadRegisters();
    if (tab === 'Dispensing') void loadDispensations();
  }, [tab, loadExpiry, loadIndents, loadPurchaseOrders, loadRegisters, loadDispensations]);

  useRealtimeRefresh(['prescription', 'encounter', 'patient', 'pharmacy'], loadStock);

  useEffect(() => {
    if (!selectedPatient?.id) {
      setPatientApprovals([]);
      return;
    }
    void apiFetch<Array<{ id: string; fromDrugName: string; toDrugName: string; status: string }>>(
      `/pharmacy/substitution-approvals?patientId=${encodeURIComponent(selectedPatient.id)}&status=APPROVED`,
    )
      .then((rows) => setPatientApprovals(Array.isArray(rows) ? rows : []))
      .catch((e: Error) => {
        setPatientApprovals([]);
        setError(e.message || 'Failed to load substitution approvals');
      });
  }, [apiFetch, selectedPatient]);

  useEffect(() => {
    if (!selectedPatient?.id) {
      setPatientPrescriptions([]);
      return;
    }
    let cancelled = false;
    void apiFetch<{ encounters?: Array<{ prescriptions?: PrescriptionRow[] }> }>(`/patient360/${selectedPatient.id}`)
      .then((view) => {
        if (cancelled) return;
        const rows = (view?.encounters ?? []).flatMap((e) => e.prescriptions ?? []);
        setPatientPrescriptions(rows.filter((rx) => rx.status !== 'cancelled'));
      })
      .catch((e: Error) => {
        if (!cancelled) {
          setPatientPrescriptions([]);
          setError(e.message || 'Failed to load patient prescriptions');
        }
      });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, selectedPatient]);

  async function searchPatients() {
    const term = patientQuery.trim();
    if (!term) return;
    setSearchingPatient(true);
    setError(null);
    try {
      setPatientResults((await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(term)}`)) ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to search patients');
      setPatientResults([]);
    } finally {
      setSearchingPatient(false);
    }
  }

  async function searchDrugs() {
    const term = drugQuery.trim();
    if (!term) return;
    setSearchingDrug(true);
    setError(null);
    try {
      setDrugResults((await apiFetch<PharmacyStockView[]>(`/pharmacy/stock?search=${encodeURIComponent(term)}`)) ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to search drugs');
      setDrugResults([]);
    } finally {
      setSearchingDrug(false);
    }
  }

  function pickDrug(drug: PharmacyStockView) {
    setSelectedStock(drug);
    setDrugResults([]);
    setDrugQuery('');
    setDispenseUnitPrice(drug.unitPrice != null ? String(drug.unitPrice) : '');
  }

  async function createStock() {
    setModalError(null);
    if (!newStock.drugName.trim()) {
      setModalError('Drug name is required.');
      return;
    }
    setSubmitting(true);
    try {
      await apiFetch('/pharmacy/stock', {
        method: 'POST',
        body: JSON.stringify({
          drugId: newStock.drugId || undefined,
          drugName: newStock.drugName.trim(),
          drugCode: newStock.drugCode.trim() || undefined,
          batchNumber: newStock.batchNumber.trim() || undefined,
          expiryDate: newStock.expiryDate || undefined,
          quantityOnHand: Number(newStock.quantityOnHand || '0'),
          reorderLevel: newStock.reorderLevel.trim() !== '' ? Number(newStock.reorderLevel) : undefined,
          unitPrice: newStock.unitPrice.trim() !== '' ? Number(newStock.unitPrice) : undefined,
          location: newStock.location.trim() || undefined,
          schedule: newStock.schedule,
          barcode: newStock.barcode.trim() || undefined,
          ward: newStock.ward.trim() || undefined,
          binCode: newStock.binCode.trim() || undefined,
          gstRate: newStock.gstRate.trim() === '' ? undefined : Number(newStock.gstRate),
        }),
      });
      setNotice({ tone: 'success', label: 'Stock batch added' });
      setAddOpen(false);
      setNewStock({
        drugId: '',
        drugName: '',
        drugCode: '',
        batchNumber: '',
        expiryDate: '',
        quantityOnHand: '',
        reorderLevel: '',
        unitPrice: '',
        location: '',
        schedule: 'OTC',
        barcode: '',
        ward: '',
        binCode: '',
        gstRate: '5',
      });
      await loadStock();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to add stock');
    } finally {
      setSubmitting(false);
    }
  }

  async function submitAdjust() {
    if (!adjustTarget) return;
    setModalError(null);
    const delta = Number(adjustDelta);
    if (!delta) {
      setModalError('Enter a non-zero quantity change.');
      return;
    }
    if (!adjustReason.trim()) {
      setModalError('Reason is required.');
      return;
    }
    setWorking('adjust');
    try {
      await apiFetch(`/pharmacy/stock/${adjustTarget.id}/adjust`, {
        method: 'POST',
        body: JSON.stringify({ quantityDelta: delta, reason: adjustReason.trim() }),
      });
      setAdjustTarget(null);
      setAdjustDelta('');
      setAdjustReason('');
      setNotice({ tone: 'success', label: 'Stock adjusted' });
      await loadStock();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to adjust stock');
    } finally {
      setWorking(null);
    }
  }

  async function submitWastage() {
    if (!wastageTarget) return;
    setModalError(null);
    const qty = Number(wastageQty);
    if (!qty || qty <= 0) {
      setModalError('Enter a valid write-off quantity.');
      return;
    }
    setWorking('wastage');
    try {
      await apiFetch(`/pharmacy/stock/${wastageTarget.id}/wastage`, {
        method: 'POST',
        body: JSON.stringify({ quantity: qty, reason: wastageReason.trim() || undefined }),
      });
      setWastageTarget(null);
      setWastageQty('');
      setWastageReason('');
      setNotice({ tone: 'success', label: 'Stock written off' });
      await loadStock();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to write off stock');
    } finally {
      setWorking(null);
    }
  }

  async function dispense() {
    if (!selectedPatient || !selectedStock) {
      setError('Select a patient and drug first.');
      return;
    }
    const qty = Number(dispenseQty);
    if (!qty || qty <= 0) {
      setError('Enter a valid quantity.');
      return;
    }
    setDispensing(true);
    setError(null);
    setNotice(null);
    setDispensingResult(null);
    try {
      const data = await apiFetch<{
        totalPrice: number;
        chargeId?: string | null;
        invoiceId?: string | null;
        billed?: boolean;
      }>('/pharmacy/dispensations', {
        method: 'POST',
        body: JSON.stringify({
          patientId: selectedPatient.id,
          stockId: selectedStock.id,
          drugId: selectedStock.drugId || undefined,
          prescriptionId: selectedRxId || undefined,
          drugName: selectedStock.drugName,
          quantity: qty,
          unitPrice: dispenseUnitPrice.trim() !== '' ? Number(dispenseUnitPrice) : undefined,
          secondAuthorizerId: secondAuthorizerId || undefined,
          notes: notes.trim() || undefined,
          barcode: dispenseBarcode.trim() || undefined,
          prescriptionNumber: prescriptionNumber.trim() || undefined,
          prescriberName: prescriberName.trim() || undefined,
          prescriberRegNo: prescriberRegNo.trim() || undefined,
          patientName: patientName.trim() || undefined,
          fefoOverrideReason: fefoOverrideReason.trim() || undefined,
          doctorApprovalId: doctorApprovalId || undefined,
        }),
      });
      setDispensingResult({
        total: data.totalPrice,
        patientId: selectedPatient.id,
        chargeId: data.chargeId ?? null,
        invoiceId: data.invoiceId ?? null,
        billed: data.billed,
      });
      setDispenseQty('');
      setNotes('');
      setSelectedStock(null);
      setSecondAuthorizerId('');
      setDrugQuery('');
      setDrugResults([]);
      setDispenseBarcode('');
      setPrescriptionNumber('');
      setPrescriberName('');
      setPrescriberRegNo('');
      setPatientName('');
      setFefoOverrideReason('');
      setDoctorApprovalId('');
      await loadDispensations();
      await loadStock();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to dispense');
    } finally {
      setDispensing(false);
    }
  }

  async function verifyDispensation(id: string) {
    setWorking(`verify:${id}`);
    setError(null);
    try {
      await apiFetch(`/pharmacy/dispensations/${id}/verify`, { method: 'POST', body: '{}' });
      await loadDispensations();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to verify dispensation');
    } finally {
      setWorking(null);
    }
  }

  async function submitReturn() {
    if (!returnTarget) return;
    setModalError(null);
    const qty = returnQty.trim() === '' ? undefined : Number(returnQty);
    if (qty !== undefined && (!qty || qty <= 0)) {
      setModalError('Enter a valid return quantity.');
      return;
    }
    setWorking('return');
    try {
      await apiFetch(`/pharmacy/dispensations/${returnTarget.id}/return`, {
        method: 'POST',
        body: JSON.stringify({ reason: returnReason.trim() || undefined, quantity: qty }),
      });
      setReturnTarget(null);
      setReturnQty('');
      setReturnReason('');
      setNotice({ tone: 'success', label: 'Dispensation returned' });
      await loadDispensations();
      await loadStock();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to return dispensation');
    } finally {
      setWorking(null);
    }
  }

  async function createIndent() {
    setModalError(null);
    if (!newIndent.drugId) {
      setModalError('Select a drug.');
      return;
    }
    const qty = Number(newIndent.quantityRequested);
    if (!qty || qty <= 0) {
      setModalError('Enter a valid quantity.');
      return;
    }
    setSubmitting(true);
    try {
      await apiFetch('/pharmacy/indents', {
        method: 'POST',
        body: JSON.stringify({
          drugId: newIndent.drugId,
          quantityRequested: qty,
          ward: newIndent.ward.trim() || undefined,
          note: newIndent.note.trim() || undefined,
        }),
      });
      setIndentOpen(false);
      setNewIndent({ ward: '', drugId: '', quantityRequested: '', note: '' });
      setNotice({ tone: 'success', label: 'Indent created' });
      await loadIndents();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to create indent');
    } finally {
      setSubmitting(false);
    }
  }

  async function submitIndentAction() {
    if (!indentAction) return;
    setModalError(null);
    const qty = Number(indentActionQty);
    if (!qty || qty <= 0) {
      setModalError('Enter a valid quantity.');
      return;
    }
    setWorking('indent-action');
    try {
      if (indentAction.kind === 'receive') {
        await apiFetch(`/pharmacy/indents/${indentAction.indent.id}/receive`, {
          method: 'POST',
          body: JSON.stringify({ quantityReceived: qty }),
        });
      } else if (indentAction.kind === 'issue') {
        await apiFetch(`/pharmacy/indents/${indentAction.indent.id}/issue`, {
          method: 'POST',
          body: JSON.stringify({ quantity: qty, note: indentActionNote.trim() || undefined }),
        });
      } else {
        await apiFetch(`/pharmacy/indents/${indentAction.indent.id}/return`, {
          method: 'POST',
          body: JSON.stringify({ quantity: qty, reason: indentActionNote.trim() || undefined }),
        });
      }
      setIndentAction(null);
      setIndentActionQty('');
      setIndentActionNote('');
      setNotice({ tone: 'success', label: `Indent ${indentAction.kind === 'receive' ? 'received' : indentAction.kind === 'issue' ? 'issued' : 'returned'}` });
      await loadIndents();
      await loadStock();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to update indent');
    } finally {
      setWorking(null);
    }
  }

  function openGrn(order: PurchaseOrder) {
    setGrnOrder(order);
    setGrnNotes('');
    setModalError(null);
    setGrnLines(
      order.lines.map((line) => ({
        itemCode: line.itemCode,
        itemName: line.itemName,
        quantity: String(line.quantity),
        batchNumber: '',
        expiryDate: '',
        unitPrice: String(line.unitPriceInr ?? 0),
        schedule: 'OTC',
      })),
    );
  }

  async function submitGrn() {
    if (!grnOrder) return;
    setModalError(null);
    const lines = grnLines
      .filter((line) => Number(line.quantity) > 0)
      .map((line) => {
        const orderLine = grnOrder.lines.find((entry) => entry.itemCode === line.itemCode);
        return {
          itemCode: line.itemCode,
          quantity: Number(line.quantity),
          drugId: orderLine?.drugId || undefined,
          batchNumber: line.batchNumber.trim() || undefined,
          expiryDate: line.expiryDate || undefined,
          unitPrice: line.unitPrice.trim() === '' ? undefined : Number(line.unitPrice),
          schedule: line.schedule,
        };
      });
    if (lines.length === 0) {
      setModalError('Enter a received quantity for at least one line.');
      return;
    }
    setWorking('grn');
    try {
      await apiFetch(`/pharmacy/purchase-orders/${grnOrder.id}/receive`, {
        method: 'POST',
        body: JSON.stringify({ lines, notes: grnNotes.trim() || undefined }),
      });
      setGrnOrder(null);
      setNotice({ tone: 'success', label: 'Goods receipt posted to stock' });
      await loadPurchaseOrders();
      await loadStock();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to receive purchase order');
    } finally {
      setWorking(null);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Pharmacy')}
        description="Batch and expiry stock control, ward indents, GRN receiving, dispensing and statutory registers."
        actions={
          <>
            <Button size="sm" onClick={() => setTab('Dispensing')}>
              Dispense prescription
            </Button>
            <Can anyOf="pharmacy:write:stock">
              <Button
                size="sm"
                variant="outline"
                onClick={() => {
                  setModalError(null);
                  setAddOpen(true);
                }}
              >
                {t('Add stock batch')}
              </Button>
            </Can>
          </>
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
              if (tab === 'Expiry alerts') void loadExpiry();
              else if (tab === 'Indents') void loadIndents();
              else if (tab === 'GRN') void loadPurchaseOrders();
              else if (tab === 'Registers') void loadRegisters();
              else if (tab === 'Dispensing') void loadDispensations();
              else void loadStock();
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

      {DEPTH_TABS.has(tab) ? <PharmacyDepthPanel apiFetch={apiFetch} tab={tab} /> : null}
      {INDIA_TABS.has(tab) ? <PharmacyIndiaPanel apiFetch={apiFetch} tab={tab} /> : null}

      {tab === 'Stock' ? (
        <Stack gap={12}>
          <Stack direction="row" gap={8} align="flex-end" wrap>
            <div style={{ width: 320 }}>
              <Input
                label="Search stock"
                placeholder="Drug name, code or batch..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') void loadStock();
                }}
              />
            </div>
            <Button variant="outline" onClick={() => void loadStock()}>
              {t('Search')}
            </Button>
            <a href="/pharmacy/print/stock-statement" target="_blank" rel="noreferrer" style={{ fontSize: 13 }}>
              Print stock statement
            </a>
          </Stack>
          <ContentPanel>
            {loading && stock.length === 0 ? (
              <StatusIndicator tone="information" label="Loading stock..." />
            ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Drug')}</TableHead>
                  <TableHead>{t('Code')}</TableHead>
                  <TableHead>{t('Batch')}</TableHead>
                  <TableHead>{t('Expiry')}</TableHead>
                  <TableHead>Qty on hand</TableHead>
                  <TableHead>{t('Reorder level')}</TableHead>
                  <TableHead>{t('Unit price (INR)')}</TableHead>
                  <TableHead>{t('Schedule')}</TableHead>
                  <TableHead>{t('Location')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {stock.length === 0 ? (
                  <TableRow>
                    <TableCell>{search.trim() ? t('No stock items match this search.') : t('No stock items yet.')}</TableCell>
                  </TableRow>
                ) : (
                  stock.map((item) => (
                    <TableRow key={item.id}>
                      <TableCell>
                        <strong>{item.drugName}</strong>
                      </TableCell>
                      <TableCell>{item.drugCode ?? '-'}</TableCell>
                      <TableCell>{item.batchNumber ?? '-'}</TableCell>
                      <TableCell>
                        {item.expiryDate ? (
                          <Stack direction="row" gap={6} align="center">
                            <span>{formatDate(item.expiryDate)}</span>
                            {item.expiryStatus ? (
                              <Badge size="sm" variant={expiryVariant(item.expiryStatus)}>
                                {statusLabel(item.expiryStatus)}
                              </Badge>
                            ) : null}
                          </Stack>
                        ) : (
                          '-'
                        )}
                      </TableCell>
                      <TableCell>
                        <strong>{item.quantityOnHand}</strong>{' '}
                        {item.reorderLevel !== null && item.quantityOnHand <= item.reorderLevel ? (
                          <Badge variant="critical" size="sm">
                            {t('Low')}
                          </Badge>
                        ) : null}
                      </TableCell>
                      <TableCell>{item.reorderLevel ?? '-'}</TableCell>
                      <TableCell>{item.unitPrice != null ? formatInr(item.unitPrice) : '-'}</TableCell>
                      <TableCell>{item.schedule}</TableCell>
                      <TableCell>{item.location ?? '-'}</TableCell>
                      <TableCell>
                        <Can anyOf="pharmacy:write:stock">
                          <Stack direction="row" gap={6} wrap>
                            <Button
                              size="sm"
                              variant="outline"
                              onClick={() => {
                                setModalError(null);
                                setAdjustTarget(item);
                                setAdjustDelta('');
                                setAdjustReason('');
                              }}
                            >
                              Adjust
                            </Button>
                            <Button
                              size="sm"
                              variant="outline"
                              onClick={() => {
                                setModalError(null);
                                setWastageTarget(item);
                                setWastageQty('');
                                setWastageReason('');
                              }}
                            >
                              Write-off
                            </Button>
                          </Stack>
                        </Can>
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

      {tab === 'Expiry alerts' ? (
        <Stack gap={12}>
          <Stack direction="row" gap={8} align="flex-end">
            <div style={{ width: 140 }}>
              <Input label="Window (days)" type="number" value={expiryDays} onChange={(e) => setExpiryDays(e.target.value)} />
            </div>
            <Button variant="outline" onClick={() => void loadExpiry()}>
              {t('Refresh')}
            </Button>
          </Stack>
          <ContentPanel>
            <h3 style={{ marginTop: 0 }}>Expired batches</h3>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Drug')}</TableHead>
                  <TableHead>{t('Batch')}</TableHead>
                  <TableHead>{t('Expiry')}</TableHead>
                  <TableHead>{t('Qty')}</TableHead>
                  <TableHead>{t('Location')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {(expiry?.expired ?? []).length === 0 ? (
                  <TableRow>
                    <TableCell>No expired batches.</TableCell>
                  </TableRow>
                ) : (
                  (expiry?.expired ?? []).map((item) => (
                    <TableRow key={item.id}>
                      <TableCell>{item.drugName}</TableCell>
                      <TableCell>{item.batchNumber ?? '-'}</TableCell>
                      <TableCell>{formatDate(item.expiryDate)}</TableCell>
                      <TableCell>{item.quantityOnHand}</TableCell>
                      <TableCell>{item.location ?? '-'}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
          <ContentPanel>
            <h3 style={{ marginTop: 0 }}>Near expiry (within {expiry?.windowDays ?? 30} days)</h3>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Drug')}</TableHead>
                  <TableHead>{t('Batch')}</TableHead>
                  <TableHead>{t('Expiry')}</TableHead>
                  <TableHead>Days left</TableHead>
                  <TableHead>{t('Qty')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {(expiry?.nearExpiry ?? []).length === 0 ? (
                  <TableRow>
                    <TableCell>No near-expiry batches.</TableCell>
                  </TableRow>
                ) : (
                  (expiry?.nearExpiry ?? []).map((item) => (
                    <TableRow key={item.id}>
                      <TableCell>{item.drugName}</TableCell>
                      <TableCell>{item.batchNumber ?? '-'}</TableCell>
                      <TableCell>{formatDate(item.expiryDate)}</TableCell>
                      <TableCell>{item.daysToExpiry ?? '-'}</TableCell>
                      <TableCell>{item.quantityOnHand}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Dispensing' ? (
        <Stack gap={12}>
          <ContentPanel>
            <Stack gap={12}>
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ flex: 1, minWidth: 220 }}>
                  <Input
                    label={t('Find patient')}
                    placeholder={t('Name, MRN, phone...')}
                    value={patientQuery}
                    onChange={(e) => setPatientQuery(e.target.value)}
                    onKeyDown={(e) => {
                      if (e.key === 'Enter') void searchPatients();
                    }}
                  />
                </div>
                <Button variant="outline" loading={searchingPatient} onClick={() => void searchPatients()}>
                  {t('Search')}
                </Button>
              </Stack>

              {patientResults.length > 0 ? (
                <Stack gap={4}>
                  {patientResults.map((patient) => (
                    <button
                      key={patient.id}
                      type="button"
                      onClick={() => {
                        setSelectedPatient(patient);
                        setSelectedRxId('');
                        setPatientResults([]);
                        setPatientQuery('');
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
                      <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>MRN {patient.mrn ?? '-'}</span>
                    </button>
                  ))}
                </Stack>
              ) : null}

              {selectedPatient ? <StatusIndicator tone="success" label={`Patient: ${fullName(selectedPatient)}`} /> : null}

              {selectedPatient && patientPrescriptions.length > 0 ? (
                <div style={{ maxWidth: 520 }}>
                  <Select
                    label="Prescription (optional)"
                    value={selectedRxId}
                    onChange={(e) => {
                      setSelectedRxId(e.target.value);
                      const rx = patientPrescriptions.find((p) => p.id === e.target.value);
                      if (rx) {
                        if (rx.quantity) setDispenseQty(String(rx.quantity));
                        setDrugQuery(rx.drugName);
                      }
                    }}
                  >
                    <option value="">Walk-in / no prescription</option>
                    {patientPrescriptions.map((rx) => (
                      <option key={rx.id ?? rx.drugName} value={rx.id ?? ''}>
                        {rx.drugName} {rx.dose ?? ''} {rx.frequencyCode ?? ''} (qty {rx.quantity ?? '-'}) - {statusLabel(rx.status)}
                      </option>
                    ))}
                  </Select>
                </div>
              ) : null}

              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ flex: 1, minWidth: 220 }}>
                  <Input
                    label="Drug lookup"
                    placeholder="Search stock by name or code..."
                    value={drugQuery}
                    onChange={(e) => setDrugQuery(e.target.value)}
                    onKeyDown={(e) => {
                      if (e.key === 'Enter') void searchDrugs();
                    }}
                  />
                </div>
                <Button variant="outline" loading={searchingDrug} onClick={() => void searchDrugs()}>
                  {t('Search')}
                </Button>
              </Stack>

              {drugResults.length > 0 ? (
                <Stack gap={4}>
                  {drugResults.map((drug) => (
                    <button
                      key={drug.id}
                      type="button"
                      onClick={() => pickDrug(drug)}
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
                      <span>
                        <strong>{drug.drugName}</strong>
                        <span style={{ marginLeft: 8, fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                          Qty {drug.quantityOnHand}
                        </span>
                      </span>
                      <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                        {drug.unitPrice != null ? formatInr(drug.unitPrice) : ''} - {drug.batchNumber ?? 'no batch'} - {drug.schedule}
                      </span>
                    </button>
                  ))}
                </Stack>
              ) : null}

              {selectedStock ? (
                <StatusIndicator
                  tone="success"
                  label={`Drug: ${selectedStock.drugName} (batch ${selectedStock.batchNumber ?? '-'}, on hand ${selectedStock.quantityOnHand}, schedule ${selectedStock.schedule})`}
                />
              ) : null}

              <Stack direction="row" gap={8} wrap align="flex-end">
                <div style={{ width: 130 }}>
                  <Input label={t('Quantity')} type="number" value={dispenseQty} onChange={(e) => setDispenseQty(e.target.value)} />
                </div>
                <div style={{ width: 150 }}>
                  <Input
                    label={t('Unit price (INR)')}
                    type="number"
                    value={dispenseUnitPrice}
                    onChange={(e) => setDispenseUnitPrice(e.target.value)}
                  />
                </div>
                <div style={{ width: 220 }}>
                  <Select
                    label="Second authorizer"
                    value={secondAuthorizerId}
                    onChange={(e) => setSecondAuthorizerId(e.target.value)}
                  >
                    <option value="">Select for Schedule X / controlled</option>
                    {authorizers.map((authorizer) => (
                      <option key={authorizer.id} value={authorizer.id}>
                        {authorizer.displayName}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ flex: 1, minWidth: 180 }}>
                  <Input label={t('Notes')} value={notes} onChange={(e) => setNotes(e.target.value)} />
                </div>
              </Stack>

              <Stack direction="row" gap={8} wrap align="flex-end">
                <div style={{ width: 170 }}>
                  <Input label="Batch barcode (if batch has one)" value={dispenseBarcode} onChange={(e) => setDispenseBarcode(e.target.value)} />
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Patient name" value={patientName} onChange={(e) => setPatientName(e.target.value)} />
                </div>
                <div style={{ width: 160 }}>
                  <Input label="Prescription no. (H/H1/X)" value={prescriptionNumber} onChange={(e) => setPrescriptionNumber(e.target.value)} />
                </div>
                <div style={{ width: 160 }}>
                  <Input label="Prescriber (H/H1/X)" value={prescriberName} onChange={(e) => setPrescriberName(e.target.value)} />
                </div>
                <div style={{ width: 160 }}>
                  <Input label="Prescriber reg no." value={prescriberRegNo} onChange={(e) => setPrescriberRegNo(e.target.value)} />
                </div>
                <div style={{ width: 190 }}>
                  <Input label="FEFO override reason (if choosing a later batch)" value={fefoOverrideReason} onChange={(e) => setFefoOverrideReason(e.target.value)} />
                </div>
                <div style={{ width: 240 }}>
                  <Select label="Doctor approval (generic/Jan Aushadhi substitution)" value={doctorApprovalId} onChange={(e) => setDoctorApprovalId(e.target.value)}>
                    <option value="">None</option>
                    {patientApprovals.map((a) => (
                      <option key={a.id} value={a.id}>
                        {a.fromDrugName} to {a.toDrugName} ({statusLabel(a.status)})
                      </option>
                    ))}
                  </Select>
                </div>
              </Stack>

              <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                <Can anyOf="pharmacy:dispense:prescription">
                  <Button loading={dispensing} onClick={() => void dispense()}>
                    Dispense
                  </Button>
                </Can>
              </div>

              {dispensingResult ? (
                <Stack gap={4}>
                  <StatusIndicator tone="success" label={`Dispensed - total ${formatInr(dispensingResult.total)}`} />
                  <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                    {dispensingResult.invoiceId
                      ? `Charge posted to invoice ${shortId(dispensingResult.invoiceId)}. `
                      : dispensingResult.chargeId
                        ? `Charge ${shortId(dispensingResult.chargeId)} posted to billing; invoice not issued yet. `
                        : dispensingResult.billed === true
                          ? 'Charge posted to billing. '
                          : 'No billing charge was returned for this dispense; post or invoice it from Billing. '}
                    <a
                      href={`/billing?patientId=${encodeURIComponent(dispensingResult.patientId)}${
                        dispensingResult.invoiceId ? `&invoiceId=${encodeURIComponent(dispensingResult.invoiceId)}` : ''
                      }`}
                      style={{ textDecoration: 'underline' }}
                    >
                      Open Billing {dispensingResult.invoiceId ? 'invoice' : 'charges'}
                    </a>
                  </span>
                </Stack>
              ) : null}
              {selectedPatient ? (
                <a
                  href={`/billing?patientId=${encodeURIComponent(selectedPatient.id)}`}
                  style={{ fontSize: 12, textDecoration: 'underline' }}
                >
                  Open this patient&apos;s billing charges / invoices
                </a>
              ) : null}
            </Stack>
          </ContentPanel>

          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Drug')}</TableHead>
                  <TableHead>{t('Batch')}</TableHead>
                  <TableHead>{t('Qty')}</TableHead>
                  <TableHead>{t('Returned')}</TableHead>
                  <TableHead>{t('Unit price')}</TableHead>
                  <TableHead>{t('Total')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Dispensed')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {dispensations.length === 0 ? (
                  <TableRow>
                    <TableCell>No dispensations for this patient.</TableCell>
                  </TableRow>
                ) : (
                  dispensations.map((d) => (
                    <TableRow key={d.id}>
                      <TableCell>
                        <strong>{d.drugName}</strong>
                      </TableCell>
                      <TableCell>{d.batchNumber ?? '-'}</TableCell>
                      <TableCell>{d.quantity}</TableCell>
                      <TableCell>{d.returnedQuantity}</TableCell>
                      <TableCell>{d.unitPrice != null ? formatInr(d.unitPrice) : '-'}</TableCell>
                      <TableCell>{formatInr(d.totalPrice)}</TableCell>
                      <TableCell>
                        <Badge variant={dispenseStatusVariants[d.status] ?? 'neutral'}>{statusLabel(d.status)}</Badge>
                      </TableCell>
                      <TableCell>{d.dispensedAt ? formatIndianDateTime(d.dispensedAt) : '-'}</TableCell>
                      <TableCell>
                        <Can anyOf="pharmacy:dispense:prescription">
                          <Stack direction="row" gap={6} wrap>
                            {d.status === 'dispensed' ? (
                              <Button size="sm" loading={working === `verify:${d.id}`} onClick={() => void verifyDispensation(d.id)}>
                                {t('Verify')}
                              </Button>
                            ) : null}
                            {d.status === 'dispensed' || d.status === 'verified' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                onClick={() => {
                                  setModalError(null);
                                  setReturnTarget(d);
                                  setReturnQty(String(d.quantity - d.returnedQuantity));
                                  setReturnReason('');
                                }}
                              >
                                {t('Return')}
                              </Button>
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
        </Stack>
      ) : null}

      {tab === 'Indents' ? (
        <Stack gap={12}>
          <Can anyOf="pharmacy:write:stock">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button
                size="sm"
                onClick={() => {
                  setModalError(null);
                  setIndentOpen(true);
                }}
              >
                {t('New indent')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Ward')}</TableHead>
                  <TableHead>{t('Drug')}</TableHead>
                  <TableHead>{t('Requested')}</TableHead>
                  <TableHead>{t('Received')}</TableHead>
                  <TableHead>{t('Issued')}</TableHead>
                  <TableHead>{t('Returned')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {indents.length === 0 ? (
                  <TableRow>
                    <TableCell>No indents.</TableCell>
                  </TableRow>
                ) : (
                  indents.map((indent) => (
                    <TableRow key={indent.id}>
                      <TableCell>{indent.ward ?? 'Central store'}</TableCell>
                      <TableCell>
                        <strong>{indent.drugName}</strong>
                      </TableCell>
                      <TableCell>{indent.quantityRequested}</TableCell>
                      <TableCell>{indent.quantityReceived}</TableCell>
                      <TableCell>{indent.quantityIssued}</TableCell>
                      <TableCell>{indent.quantityReturned}</TableCell>
                      <TableCell>
                        <Badge variant={indentStatusVariants[indent.status] ?? 'neutral'}>{statusLabel(indent.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="pharmacy:write:stock">
                          <Stack direction="row" gap={6} wrap>
                            {indent.status === 'requested' && !indent.ward ? (
                              <Button
                                size="sm"
                                variant="outline"
                                onClick={() => {
                                  setModalError(null);
                                  setIndentAction({ kind: 'receive', indent });
                                  setIndentActionQty(String(indent.quantityRequested));
                                  setIndentActionNote('');
                                }}
                              >
                                Receive
                              </Button>
                            ) : null}
                            {indent.status === 'requested' || indent.status === 'partially_issued' ? (
                              <Button
                                size="sm"
                                onClick={() => {
                                  setModalError(null);
                                  setIndentAction({ kind: 'issue', indent });
                                  setIndentActionQty(String(indent.quantityRequested - indent.quantityIssued));
                                  setIndentActionNote('');
                                }}
                              >
                                {t('Issue')}
                              </Button>
                            ) : null}
                            {indent.status === 'issued' || indent.status === 'partially_issued' || indent.status === 'partially_returned' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                onClick={() => {
                                  setModalError(null);
                                  setIndentAction({ kind: 'return', indent });
                                  setIndentActionQty(String(indent.quantityIssued - indent.quantityReturned));
                                  setIndentActionNote('');
                                }}
                              >
                                {t('Return')}
                              </Button>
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
        </Stack>
      ) : null}

      {tab === 'GRN' ? (
        <ContentPanel>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('PO number')}</TableHead>
                <TableHead>{t('Vendor')}</TableHead>
                <TableHead>{t('Lines')}</TableHead>
                <TableHead>{t('Total (INR)')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>{t('Actions')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {purchaseOrders.length === 0 ? (
                <TableRow>
                  <TableCell>{t('No purchase orders.')}</TableCell>
                </TableRow>
              ) : (
                purchaseOrders.map((order) => (
                  <TableRow key={order.id}>
                    <TableCell>
                      <strong>{order.number}</strong>
                    </TableCell>
                    <TableCell>{order.vendorName ?? '-'}</TableCell>
                    <TableCell>{order.lines.map((line) => `${line.itemName} x${line.quantity}`).join(', ') || '-'}</TableCell>
                    <TableCell>{formatInr(order.totalInr)}</TableCell>
                    <TableCell>
                      <Badge variant={order.status === 'RECEIVED' ? 'success' : order.status === 'ISSUED' ? 'warning' : 'neutral'}>
                        {statusLabel(order.status)}
                      </Badge>
                    </TableCell>
                    <TableCell>
                      {order.status === 'ISSUED' ? (
                        <Can anyOf="pharmacy:write:stock">
                          <Button size="sm" onClick={() => openGrn(order)}>
                            {t('Receive GRN')}
                          </Button>
                        </Can>
                      ) : (
                        '-'
                      )}
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </ContentPanel>
      ) : null}

      {tab === 'Registers' ? (
        <Stack gap={12}>
          <ContentPanel>
            <h3 style={{ marginTop: 0 }}>Controlled / Schedule X register</h3>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Drug')}</TableHead>
                  <TableHead>{t('Schedule')}</TableHead>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Batch')}</TableHead>
                  <TableHead>{t('Qty')}</TableHead>
                  <TableHead>Dispensed by</TableHead>
                  <TableHead>Second authorizer</TableHead>
                  <TableHead>{t('Occurred')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {controlledRegister.length === 0 ? (
                  <TableRow>
                    <TableCell>No controlled register entries.</TableCell>
                  </TableRow>
                ) : (
                  controlledRegister.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>
                        <strong>{row.drugName}</strong>
                      </TableCell>
                      <TableCell>
                        <Badge variant="critical" size="sm">
                          {row.schedule ?? 'X'}
                        </Badge>
                      </TableCell>
                      <TableCell>{shortId(row.patientId)}</TableCell>
                      <TableCell>{row.batchNumber ?? '-'}</TableCell>
                      <TableCell>{row.quantity}</TableCell>
                      <TableCell>{shortId(row.dispensedBy)}</TableCell>
                      <TableCell>{shortId(row.secondAuthorizerId)}</TableCell>
                      <TableCell>{row.occurredAt ? formatIndianDateTime(row.occurredAt) : '-'}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
          <ContentPanel>
            <Stack direction="row" gap={8} align="flex-end" wrap>
              <h3 style={{ margin: 0, flex: 1 }}>Statutory dispensing register (Schedule H / H1 / X)</h3>
              <div style={{ width: 140 }}>
                <Select label={t('Schedule')} value={registerSchedule} onChange={(e) => setRegisterSchedule(e.target.value)}>
                  {['ALL', 'H', 'H1', 'X'].map((value) => (
                    <option key={value} value={value}>
                      {value === 'ALL' ? 'Scheduled (H/H1/X)' : value}
                    </option>
                  ))}
                </Select>
              </div>
              <Button variant="outline" onClick={() => void loadRegisters()}>
                {t('Refresh')}
              </Button>
            </Stack>
            <div style={{ height: 12 }} />
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Drug')}</TableHead>
                  <TableHead>{t('Schedule')}</TableHead>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Batch')}</TableHead>
                  <TableHead>{t('Qty')}</TableHead>
                  <TableHead>{t('Returned')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Dispensed')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {dispensingRegister.length === 0 ? (
                  <TableRow>
                    <TableCell>No scheduled dispensations.</TableCell>
                  </TableRow>
                ) : (
                  dispensingRegister.map((row) => (
                    <TableRow key={row.dispensationId ?? `${row.drugName}-${row.dispensedAt}`}>
                      <TableCell>
                        <strong>{row.drugName}</strong>
                      </TableCell>
                      <TableCell>{row.schedule}</TableCell>
                      <TableCell>{shortId(row.patientId)}</TableCell>
                      <TableCell>{row.batchNumber ?? '-'}</TableCell>
                      <TableCell>{row.quantity}</TableCell>
                      <TableCell>{row.returnedQuantity}</TableCell>
                      <TableCell>{statusLabel(row.status)}</TableCell>
                      <TableCell>{row.dispensedAt ? formatIndianDateTime(row.dispensedAt) : '-'}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      <Modal
        open={addOpen}
        onClose={() => setAddOpen(false)}
        title={t('Add stock batch')}
        description="Register a drug batch with expiry and schedule."
        footer={
          <>
            <Button variant="outline" onClick={() => setAddOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={submitting} onClick={() => void createStock()}>
              Add batch
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Select
            label="Drug master (optional)"
            value={newStock.drugId}
            onChange={(e) => {
              const drug = drugs.find((d) => d.id === e.target.value);
              setNewStock({
                ...newStock,
                drugId: e.target.value,
                drugName: drug?.name ?? newStock.drugName,
                drugCode: drug?.code ?? newStock.drugCode,
                schedule: drug?.isControlled ? 'X' : (drug?.schedule?.toUpperCase() ?? newStock.schedule),
              });
            }}
          >
            <option value="">Enter drug manually</option>
            {drugs.map((drug) => (
              <option key={drug.id} value={drug.id}>
                {drug.name} ({drug.code})
              </option>
            ))}
          </Select>
          <Input label={t('Drug name')} value={newStock.drugName} onChange={(e) => setNewStock({ ...newStock, drugName: e.target.value })} />
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input label="Drug code" value={newStock.drugCode} onChange={(e) => setNewStock({ ...newStock, drugCode: e.target.value })} />
            </div>
            <div style={{ flex: 1 }}>
              <Input
                label={t('Batch number')}
                value={newStock.batchNumber}
                onChange={(e) => setNewStock({ ...newStock, batchNumber: e.target.value })}
              />
            </div>
          </Stack>
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input
                label={t('Expiry date')}
                type="date"
                value={newStock.expiryDate}
                onChange={(e) => setNewStock({ ...newStock, expiryDate: e.target.value })}
              />
            </div>
            <div style={{ flex: 1 }}>
              <Input
                label="Quantity on hand"
                type="number"
                value={newStock.quantityOnHand}
                onChange={(e) => setNewStock({ ...newStock, quantityOnHand: e.target.value })}
              />
            </div>
          </Stack>
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input
                label={t('Reorder level')}
                type="number"
                value={newStock.reorderLevel}
                onChange={(e) => setNewStock({ ...newStock, reorderLevel: e.target.value })}
              />
            </div>
            <div style={{ flex: 1 }}>
              <Input
                label={t('Unit price (INR)')}
                type="number"
                value={newStock.unitPrice}
                onChange={(e) => setNewStock({ ...newStock, unitPrice: e.target.value })}
              />
            </div>
            <div style={{ width: 110 }}>
              <Select label={t('Schedule')} value={newStock.schedule} onChange={(e) => setNewStock({ ...newStock, schedule: e.target.value })}>
                {['OTC', 'H', 'H1', 'X'].map((value) => (
                  <option key={value} value={value}>
                    {value}
                  </option>
                ))}
              </Select>
            </div>
          </Stack>
          <Input label={t('Location')} value={newStock.location} onChange={(e) => setNewStock({ ...newStock, location: e.target.value })} />
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input label="Barcode" value={newStock.barcode} onChange={(e) => setNewStock({ ...newStock, barcode: e.target.value })} />
            </div>
            <div style={{ flex: 1 }}>
              <Input label="Ward sub-store (optional)" value={newStock.ward} onChange={(e) => setNewStock({ ...newStock, ward: e.target.value })} />
            </div>
            <div style={{ width: 130 }}>
              <Input label="Bin code" value={newStock.binCode} onChange={(e) => setNewStock({ ...newStock, binCode: e.target.value })} />
            </div>
            <div style={{ width: 110 }}>
              <Input label="GST %" type="number" value={newStock.gstRate} onChange={(e) => setNewStock({ ...newStock, gstRate: e.target.value })} />
            </div>
          </Stack>
        </Stack>
      </Modal>

      <Modal
        open={adjustTarget !== null}
        onClose={() => setAdjustTarget(null)}
        title={adjustTarget ? `Adjust stock - ${adjustTarget.drugName}` : 'Adjust stock'}
        description={`Current on hand: ${adjustTarget?.quantityOnHand ?? 0}. Use a negative value for a decrease.`}
        footer={
          <>
            <Button variant="outline" onClick={() => setAdjustTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={working === 'adjust'} onClick={() => void submitAdjust()}>
              Save adjustment
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Input label="Quantity change" type="number" value={adjustDelta} onChange={(e) => setAdjustDelta(e.target.value)} />
          <Input label={t('Reason')} value={adjustReason} onChange={(e) => setAdjustReason(e.target.value)} />
        </Stack>
      </Modal>

      <Modal
        open={wastageTarget !== null}
        onClose={() => setWastageTarget(null)}
        title={wastageTarget ? `Write off stock - ${wastageTarget.drugName}` : 'Write off stock'}
        footer={
          <>
            <Button variant="outline" onClick={() => setWastageTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={working === 'wastage'} onClick={() => void submitWastage()}>
              Confirm write-off
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Input label={t('Quantity')} type="number" value={wastageQty} onChange={(e) => setWastageQty(e.target.value)} />
          <Input label={t('Reason')} value={wastageReason} onChange={(e) => setWastageReason(e.target.value)} />
        </Stack>
      </Modal>

      <Modal
        open={returnTarget !== null}
        onClose={() => setReturnTarget(null)}
        title={returnTarget ? `Return - ${returnTarget.drugName}` : 'Return dispensation'}
        description={returnTarget ? `Dispensed ${returnTarget.quantity}, already returned ${returnTarget.returnedQuantity}.` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setReturnTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={working === 'return'} onClick={() => void submitReturn()}>
              Confirm return
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Input label="Return quantity" type="number" value={returnQty} onChange={(e) => setReturnQty(e.target.value)} />
          <Input label={t('Reason')} value={returnReason} onChange={(e) => setReturnReason(e.target.value)} />
        </Stack>
      </Modal>

      <Modal
        open={indentOpen}
        onClose={() => setIndentOpen(false)}
        title={t('New indent')}
        footer={
          <>
            <Button variant="outline" onClick={() => setIndentOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={submitting} onClick={() => void createIndent()}>
              Create indent
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Input
            label="Ward (optional)"
            value={newIndent.ward}
            onChange={(e) => setNewIndent({ ...newIndent, ward: e.target.value })}
          />
          <Select label={t('Drug')} value={newIndent.drugId} onChange={(e) => setNewIndent({ ...newIndent, drugId: e.target.value })}>
            <option value="">Select drug</option>
            {drugs.map((drug) => (
              <option key={drug.id} value={drug.id}>
                {drug.name} ({drug.code})
              </option>
            ))}
          </Select>
          <Input
            label="Quantity requested"
            type="number"
            value={newIndent.quantityRequested}
            onChange={(e) => setNewIndent({ ...newIndent, quantityRequested: e.target.value })}
          />
          <Input label={t('Note')} value={newIndent.note} onChange={(e) => setNewIndent({ ...newIndent, note: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={indentAction !== null}
        onClose={() => setIndentAction(null)}
        title={
          indentAction
            ? `${indentAction.kind === 'receive' ? 'Receive' : indentAction.kind === 'issue' ? 'Issue' : 'Return'} - ${indentAction.indent.drugName}`
            : 'Indent'
        }
        footer={
          <>
            <Button variant="outline" onClick={() => setIndentAction(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={working === 'indent-action'} onClick={() => void submitIndentAction()}>
              {t('Confirm')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Input label={t('Quantity')} type="number" value={indentActionQty} onChange={(e) => setIndentActionQty(e.target.value)} />
          {indentAction?.kind !== 'receive' ? (
            <Input
              label={indentAction?.kind === 'issue' ? 'Note' : 'Return reason'}
              value={indentActionNote}
              onChange={(e) => setIndentActionNote(e.target.value)}
            />
          ) : null}
        </Stack>
      </Modal>

      <Modal
        open={grnOrder !== null}
        onClose={() => setGrnOrder(null)}
        title={grnOrder ? `Receive GRN - ${grnOrder.number}` : 'Receive GRN'}
        description="Batch details are posted to pharmacy stock for lines linked to a pharmacy drug."
        size="lg"
        footer={
          <>
            <Button variant="outline" onClick={() => setGrnOrder(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={working === 'grn'} onClick={() => void submitGrn()}>
              Post receipt
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Input label={t('Notes')} value={grnNotes} onChange={(e) => setGrnNotes(e.target.value)} />
          {grnLines.map((line, index) => {
            const orderLine = grnOrder?.lines.find((entry) => entry.itemCode === line.itemCode);
            return (
              <Stack key={`${line.itemCode}-${index}`} gap={6} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
                <div style={{ fontWeight: 600 }}>{line.itemName || line.itemCode}</div>
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                  {orderLine?.drugId ? 'Linked to pharmacy drug - stock batch will be created/updated' : 'Non-pharmacy item - procurement stock only'}
                </div>
                <Stack direction="row" gap={8} wrap>
                  <div style={{ width: 110 }}>
                    <Input
                      label={t('Received qty')}
                      type="number"
                      value={line.quantity}
                      onChange={(e) => {
                        const next = [...grnLines];
                        next[index] = { ...next[index], quantity: e.target.value };
                        setGrnLines(next);
                      }}
                    />
                  </div>
                  <div style={{ width: 130 }}>
                    <Input
                      label={t('Batch number')}
                      value={line.batchNumber}
                      onChange={(e) => {
                        const next = [...grnLines];
                        next[index] = { ...next[index], batchNumber: e.target.value };
                        setGrnLines(next);
                      }}
                    />
                  </div>
                  <div style={{ width: 150 }}>
                    <Input
                      label={t('Expiry date')}
                      type="date"
                      value={line.expiryDate}
                      onChange={(e) => {
                        const next = [...grnLines];
                        next[index] = { ...next[index], expiryDate: e.target.value };
                        setGrnLines(next);
                      }}
                    />
                  </div>
                  <div style={{ width: 130 }}>
                    <Input
                      label={t('Unit price (INR)')}
                      type="number"
                      value={line.unitPrice}
                      onChange={(e) => {
                        const next = [...grnLines];
                        next[index] = { ...next[index], unitPrice: e.target.value };
                        setGrnLines(next);
                      }}
                    />
                  </div>
                  <div style={{ width: 100 }}>
                    <Select
                      label={t('Schedule')}
                      value={line.schedule}
                      onChange={(e) => {
                        const next = [...grnLines];
                        next[index] = { ...next[index], schedule: e.target.value };
                        setGrnLines(next);
                      }}
                    >
                      {['OTC', 'H', 'H1', 'X'].map((value) => (
                        <option key={value} value={value}>
                          {value}
                        </option>
                      ))}
                    </Select>
                  </div>
                </Stack>
              </Stack>
            );
          })}
        </Stack>
      </Modal>
    </div>
  );
}
