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
import type { BadgeVariant } from '@squamed/ui';
import { useOptionalAuth } from '@squamed/auth';
import { Can } from '@/components/can';
import { statusLabel } from '@/lib/labels';
import { PageSkeleton } from '@/components/ux/page-skeleton';
import { StaffPicker, type StaffOption } from '@/components/staff-picker';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { formatInr, formatIndianDateTime } from '@/lib/format-inr';
import { AdmissionRcmModal } from './AdmissionRcmModal';
import { IpdOperationsPanel } from './IpdOperationsPanel';
import { PrintDocumentModal } from './PrintDocumentModal';

interface BedRow {
  bedId: string;
  label: string;
  wardId: string | null;
  status: string;
  isolationType: string;
  admissionId: string | null;
  patientId: string | null;
  admittedAt: string | null;
  patientName?: string | null;
  roomCategory?: string | null;
  bedType?: string | null;
}

interface Admission {
  id: string;
  patientId: string;
  patientName?: string | null;
  admissionType: string;
  status: string;
  bedId: string | null;
  wardId: string | null;
  admissionDiagnosis: string | null;
  admittedAt: string | null;
  payerType?: string;
  payerName?: string | null;
  policyId?: string | null;
  policyNumber?: string | null;
  memberId?: string | null;
  preauthId?: string | null;
  preauthNumber?: string | null;
  packageId?: string | null;
  packageVersionId?: string | null;
  packageCode?: string | null;
  estimatedCost?: number | string | null;
  advanceDeposit?: number | string | null;
  creditLimit?: number | string | null;
  admittingConsultantId?: string | null;
  treatingConsultantId?: string | null;
  roomCategory?: string | null;
  admissionConsentSigned?: boolean;
}

// eslint-disable-next-line @typescript-eslint/no-explicit-any
type OptionRow = Record<string, any>;

interface AdmissionRequest {
  id: string;
  patientId: string;
  patientName?: string | null;
  reason: string | null;
  priority: string;
  status: string;
  createdAt: string | null;
}

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

function bedTone(status: string): BadgeVariant {
  if (status === 'available') return 'success';
  if (status === 'occupied') return 'warning';
  if (status === 'cleaning') return 'information';
  return 'neutral';
}

/**
 * Ward / IPD: the live bed board, the admissions list, the requests doctors raise, and the
 * transfer/discharge/checklist/diet actions reception and administration run.
 */
export function WardWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const auth = useOptionalAuth();
  const permissions = auth?.user?.permissions ?? [];
  const canReadPatients = permissions.length === 0 || permissions.includes('patient:read:patient');
  const [beds, setBeds] = useState<BedRow[]>([]);
  const [admissions, setAdmissions] = useState<Admission[]>([]);
  const [requests, setRequests] = useState<AdmissionRequest[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [rcmTarget, setRcmTarget] = useState<Admission | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [board, active, openRequests] = await Promise.all([
        apiFetch<BedRow[]>('/beds/board'),
        apiFetch<Admission[]>('/admissions?status=admitted'),
        apiFetch<AdmissionRequest[]>('/admissions/requests?status=requested'),
      ]);
      setBeds(board ?? []);
      setAdmissions(active ?? []);
      setRequests(openRequests ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the ward');
    } finally {
      setLoading(false);
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  // Realtime: admissions, transfers and discharges move beds immediately.
  useRealtimeRefresh(['admission', 'patient', 'encounter'], load);

  const patientLabel = (patientId: string | null | undefined, patientName?: string | null) =>
    patientName || (patientId ? names[patientId] ?? patientId.slice(0, 8) : '-');

  useEffect(() => {
    if (!canReadPatients) return;
    const ids = [
      ...new Set([
        ...admissions.filter((a) => !a.patientName).map((a) => a.patientId),
        ...requests.filter((r) => !r.patientName).map((r) => r.patientId),
        ...beds.filter((b) => !b.patientName).map((b) => b.patientId ?? ''),
      ]),
    ].filter((id) => id && !names[id]);
    if (ids.length === 0) return;
    let cancelled = false;
    void Promise.all(
      ids.slice(0, 25).map((id) =>
        apiFetch<PatientSummary>(`/patients/${id}`)
          .then((p) => [id, fullName(p)] as const)
          .catch(() => [id, id.slice(0, 8)] as const),
      ),
    ).then((pairs) => {
      if (!cancelled) setNames((current) => ({ ...current, ...Object.fromEntries(pairs) }));
    });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, admissions, requests, beds, names, canReadPatients]);

  const availableBeds = beds.filter((b) => b.status === 'available');

  // --- admit a request ------------------------------------------------------
  const [requestBed, setRequestBed] = useState<Record<string, string>>({});

  async function completeRequest(request: AdmissionRequest) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/admissions/requests/${request.id}/complete`, {
        method: 'POST',
        body: JSON.stringify({ admissionType: 'elective', bedId: requestBed[request.id] || undefined }),
      });
      setNotice(`${patientLabel(request.patientId, request.patientName) === '-' ? 'Patient' : patientLabel(request.patientId, request.patientName)} admitted`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to complete the admission');
    } finally {
      setBusy(false);
    }
  }

  async function cancelRequest(request: AdmissionRequest) {
    setBusy(true);
    try {
      await apiFetch(`/admissions/requests/${request.id}/cancel`, { method: 'POST', body: '{}' });
      setNotice('Request cancelled');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to cancel the request');
    } finally {
      setBusy(false);
    }
  }

  // --- direct admission -----------------------------------------------------
  const [admitOpen, setAdmitOpen] = useState(false);
  const [query, setQuery] = useState('');
  const [results, setResults] = useState<PatientSummary[]>([]);
  const [patient, setPatient] = useState<PatientSummary | null>(null);
  const [admitBed, setAdmitBed] = useState('');
  const [admitType, setAdmitType] = useState('elective');
  const [diagnosis, setDiagnosis] = useState('');
  const [admitOptions, setAdmitOptions] = useState<OptionRow | null>(null);
  const [admitPayerType, setAdmitPayerType] = useState('cash');
  const [admitPayerName, setAdmitPayerName] = useState('');
  const [admitPolicyId, setAdmitPolicyId] = useState('');
  const [admitPolicyNumber, setAdmitPolicyNumber] = useState('');
  const [admitMemberId, setAdmitMemberId] = useState('');
  const [admitPreauthId, setAdmitPreauthId] = useState('');
  const [admitPreauthNumber, setAdmitPreauthNumber] = useState('');
  const [admitPackageId, setAdmitPackageId] = useState('');
  const [admitPackageDays, setAdmitPackageDays] = useState('');
  const [admitAllowedRooms, setAdmitAllowedRooms] = useState('');
  const [admitRoomCategory, setAdmitRoomCategory] = useState('');
  const [admitEstimatedCost, setAdmitEstimatedCost] = useState('');
  const [admitAdvanceDeposit, setAdmitAdvanceDeposit] = useState('');
  const [admitAdvanceMethod, setAdmitAdvanceMethod] = useState('cash');
  const [admitAdvanceReference, setAdmitAdvanceReference] = useState('');
  const [admitCreditLimit, setAdmitCreditLimit] = useState('');
  const [admittingConsultant, setAdmittingConsultant] = useState<StaffOption[]>([]);
  const [treatingConsultant, setTreatingConsultant] = useState<StaffOption[]>([]);
  const [consentSigned, setConsentSigned] = useState(false);
  const [consentByName, setConsentByName] = useState('');
  const [consentRelationship, setConsentRelationship] = useState('');
  const [consentWitness, setConsentWitness] = useState('');
  const [consentLanguage, setConsentLanguage] = useState('en');

  useEffect(() => {
    if (!admitOpen) return;
    let cancelled = false;
    void apiFetch<OptionRow>(`/admissions/rcm/options${patient ? `?patientId=${encodeURIComponent(patient.id)}` : ''}`)
      .then((data) => {
        if (!cancelled) setAdmitOptions(data ?? null);
      })
      .catch(() => {
        if (!cancelled) setAdmitOptions(null);
      });
    return () => {
      cancelled = true;
    };
  }, [admitOpen, apiFetch, patient]);

  async function searchPatients() {
    if (query.trim().length < 2) return setResults([]);
    try {
      setResults((await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(query.trim())}&size=8`)) ?? []);
    } catch {
      setResults([]);
    }
  }

  async function admitPatient() {
    if (!patient) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/admissions', {
        method: 'POST',
        body: JSON.stringify({
          patientId: patient.id,
          bedId: admitBed || undefined,
          admissionType: admitType,
          admissionDiagnosis: diagnosis || undefined,
          source: 'reception',
          payerType: admitPayerType,
          payerName: admitPayerName || undefined,
          policyId: admitPolicyId || undefined,
          policyNumber: admitPolicyNumber || undefined,
          memberId: admitMemberId || undefined,
          preauthId: admitPreauthId || undefined,
          preauthNumber: admitPreauthNumber || undefined,
          packageId: admitPackageId || undefined,
          packageDays: admitPackageDays ? Number(admitPackageDays) : undefined,
          allowedRoomCategories: admitAllowedRooms || undefined,
          roomCategory: admitRoomCategory || undefined,
          estimatedCost: admitEstimatedCost ? Number(admitEstimatedCost) : undefined,
          advanceDeposit: admitAdvanceDeposit ? Number(admitAdvanceDeposit) : undefined,
          advanceDepositMethod: admitAdvanceDeposit ? admitAdvanceMethod : undefined,
          advanceDepositReference: admitAdvanceReference || undefined,
          creditLimit: admitCreditLimit ? Number(admitCreditLimit) : undefined,
          admittingConsultantId: admittingConsultant[0]?.id || undefined,
          treatingConsultantId: treatingConsultant[0]?.id || undefined,
          admissionConsentSigned: consentSigned,
          admissionConsentByName: consentByName || undefined,
          admissionConsentRelationship: consentRelationship || undefined,
          admissionConsentWitness: consentWitness || undefined,
          admissionConsentLanguage: consentLanguage,
        }),
      });
      setAdmitOpen(false);
      setPatient(null);
      setQuery('');
      setResults([]);
      setDiagnosis('');
      setAdmitPayerType('cash');
      setAdmitPayerName('');
      setAdmitPolicyId('');
      setAdmitPolicyNumber('');
      setAdmitMemberId('');
      setAdmitPreauthId('');
      setAdmitPreauthNumber('');
      setAdmitPackageId('');
      setAdmitPackageDays('');
      setAdmitAllowedRooms('');
      setAdmitRoomCategory('');
      setAdmitEstimatedCost('');
      setAdmitAdvanceDeposit('');
      setAdmitAdvanceReference('');
      setAdmitCreditLimit('');
      setAdmittingConsultant([]);
      setTreatingConsultant([]);
      setConsentSigned(false);
      setConsentByName('');
      setConsentRelationship('');
      setConsentWitness('');
      setNotice(`${fullName(patient)} admitted`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to admit the patient');
    } finally {
      setBusy(false);
    }
  }

  // --- transfer / discharge / checklist / diet ------------------------------
  const [transferTarget, setTransferTarget] = useState<Admission | null>(null);
  const [transferBed, setTransferBed] = useState('');
  const [transferReason, setTransferReason] = useState('');

  async function transfer() {
    if (!transferTarget) return;
    setBusy(true);
    try {
      await apiFetch(`/admissions/${transferTarget.id}/transfer`, {
        method: 'POST',
        body: JSON.stringify({ toBedId: transferBed, reason: transferReason || undefined }),
      });
      setTransferTarget(null);
      setTransferBed('');
      setNotice('Patient transferred');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to transfer');
    } finally {
      setBusy(false);
    }
  }

  const [dischargeTarget, setDischargeTarget] = useState<Admission | null>(null);
  const [dischargeType, setDischargeType] = useState('routine');
  const [dischargeNotes, setDischargeNotes] = useState('');
  const [summaryText, setSummaryText] = useState('');
  const [pharmacyReturn, setPharmacyReturn] = useState(false);
  const [finalBill, setFinalBill] = useState(false);
  const [packet, setPacket] = useState<{
    summaryDraft: string;
    billTotal: number;
    openItems: string[];
    readyToDischarge: boolean;
    openInvoices?: Array<{ invoiceId: string | null; invoiceNumber: string; total: number; due: number }>;
  } | null>(null);
  const [packetBusy, setPacketBusy] = useState(false);
  const [icdCode, setIcdCode] = useState('');
  const [claimPacket, setClaimPacket] = useState<OptionRow | null>(null);
  const [reconciliation, setReconciliation] = useState<OptionRow | null>(null);
  const [dischargeInvoices, setDischargeInvoices] = useState<OptionRow[]>([]);
  const [preauthForm, setPreauthForm] = useState({ status: 'CLOSED', closureRef: '', approvedAmount: '', notes: '' });
  const [deductionForm, setDeductionForm] = useState({ entryType: 'DEDUCTION', code: '', reason: '', amountInr: '' });
  const [reconcileInvoiceId, setReconcileInvoiceId] = useState('');
  const [riskConsent, setRiskConsent] = useState({ signed: false, by: '', relationship: '', witness: '', notes: '' });
  const [deathForm, setDeathForm] = useState({
    summary: '',
    cause: '',
    deathDatetime: '',
    broughtDead: false,
    mlcNumber: '',
    handoverTo: '',
    handoverRelationship: '',
    handoverIdProof: '',
    handoverAt: '',
  });
  const [dischargePrint, setDischargePrint] = useState<string | null>(null);

  useEffect(() => {
    if (!dischargeTarget) return;
    const id = dischargeTarget.id;
    const patientId = dischargeTarget.patientId;
    let cancelled = false;
    void Promise.all([
      apiFetch<OptionRow>(`/admissions/${id}/claim-packet`),
      apiFetch<OptionRow>(`/admissions/${id}/final-bill/reconciliation`),
      apiFetch<OptionRow>(`/admissions/${id}/discharge-exception`),
      apiFetch<OptionRow[]>(`/billing/invoices?patientId=${encodeURIComponent(patientId)}`),
    ]).then(([packetData, reconData, exceptionData, invoiceData]) => {
      if (cancelled) return;
      setClaimPacket(packetData ?? null);
      setReconciliation(reconData ?? null);
      setDischargeInvoices(Array.isArray(invoiceData) ? invoiceData : []);
      const packetRow = (packetData ?? {}) as OptionRow;
      setPreauthForm({
        status: String(packetRow.preauthClosureStatus || 'CLOSED'),
        closureRef: String(packetRow.preauthClosureRef || ''),
        approvedAmount: packetRow.preauthClosureAmount !== null && packetRow.preauthClosureAmount !== undefined ? String(packetRow.preauthClosureAmount) : '',
        notes: '',
      });
      const exceptionRow = (exceptionData ?? {}) as OptionRow;
      setRiskConsent({
        signed: Boolean(exceptionRow.riskConsentSigned),
        by: String(exceptionRow.riskConsentBy || ''),
        relationship: String(exceptionRow.riskConsentRelationship || ''),
        witness: String(exceptionRow.riskConsentWitness || ''),
        notes: String(exceptionRow.riskConsentNotes || ''),
      });
      setDeathForm({
        summary: String(exceptionRow.deathSummary || ''),
        cause: String(exceptionRow.causeOfDeath || ''),
        deathDatetime: exceptionRow.deathDatetime ? String(exceptionRow.deathDatetime).slice(0, 16) : '',
        broughtDead: Boolean(exceptionRow.broughtDead),
        mlcNumber: String(exceptionRow.mlcNumber || ''),
        handoverTo: String(exceptionRow.bodyHandoverTo || ''),
        handoverRelationship: String(exceptionRow.bodyHandoverRelationship || ''),
        handoverIdProof: String(exceptionRow.bodyHandoverIdProof || ''),
        handoverAt: exceptionRow.bodyHandoverAt ? String(exceptionRow.bodyHandoverAt).slice(0, 16) : '',
      });
    }).catch((e: Error) => {
      if (!cancelled) setError(e.message || 'Failed to load discharge details');
    });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, dischargeTarget]);

  async function savePreauthClosure() {
    if (!dischargeTarget) return;
    setBusy(true);
    setError(null);
    try {
      const result = await apiFetch<OptionRow>(`/admissions/${dischargeTarget.id}/preauth-closure`, {
        method: 'PUT',
        body: JSON.stringify({
          status: preauthForm.status,
          closureRef: preauthForm.closureRef || undefined,
          approvedAmount: preauthForm.approvedAmount ? Number(preauthForm.approvedAmount) : undefined,
          notes: preauthForm.notes || undefined,
        }),
      });
      setClaimPacket(result ?? null);
      setNotice('Preauth closure saved');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save preauth closure');
    } finally {
      setBusy(false);
    }
  }

  async function assembleClaimPacket() {
    if (!dischargeTarget) return;
    setBusy(true);
    setError(null);
    try {
      const result = await apiFetch<OptionRow>(`/admissions/${dischargeTarget.id}/claim-packet/assemble`, {
        method: 'POST',
        body: JSON.stringify({
          policyId: dischargeTarget.policyId || undefined,
          assembleClaim: true,
        }),
      });
      setClaimPacket(result ?? null);
      setNotice('Claim packet assembled');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to assemble the claim packet');
    } finally {
      setBusy(false);
    }
  }

  async function submitClaimPacket() {
    if (!dischargeTarget) return;
    setBusy(true);
    setError(null);
    try {
      const result = await apiFetch<OptionRow>(`/admissions/${dischargeTarget.id}/claim-packet/submit`, {
        method: 'POST',
        body: '{}',
      });
      setClaimPacket(result ?? null);
      setNotice('Claim packet submitted');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to submit the claim packet');
    } finally {
      setBusy(false);
    }
  }

  async function issueInterimBill() {
    if (!dischargeTarget) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch<OptionRow>(`/admissions/${dischargeTarget.id}/interim-bill`, {
        method: 'POST',
        body: '{}',
      });
      setNotice('Interim bill issued');
      const invoiceData = await apiFetch<OptionRow[]>(
        `/billing/invoices?patientId=${encodeURIComponent(dischargeTarget.patientId)}`,
      );
      setDischargeInvoices(Array.isArray(invoiceData) ? invoiceData : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to issue the interim bill');
    } finally {
      setBusy(false);
    }
  }

  async function recordDeduction() {
    if (!dischargeTarget) return;
    setBusy(true);
    setError(null);
    try {
      const result = await apiFetch<OptionRow>(`/admissions/${dischargeTarget.id}/claim-packet/deductions`, {
        method: 'POST',
        body: JSON.stringify({
          entryType: deductionForm.entryType,
          code: deductionForm.code || undefined,
          reason: deductionForm.reason,
          amountInr: Number(deductionForm.amountInr),
        }),
      });
      setClaimPacket(result ?? null);
      setDeductionForm({ entryType: 'DEDUCTION', code: '', reason: '', amountInr: '' });
      setNotice('Deduction recorded');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record deduction');
    } finally {
      setBusy(false);
    }
  }

  async function reconcileFinalBill() {
    if (!dischargeTarget) return;
    setBusy(true);
    setError(null);
    try {
      const result = await apiFetch<OptionRow>(`/admissions/${dischargeTarget.id}/final-bill/reconcile`, {
        method: 'POST',
        body: JSON.stringify({
          invoiceId: reconcileInvoiceId || undefined,
          applyDeposits: true,
        }),
      });
      setReconciliation(result ?? null);
      setNotice('Final bill reconciled');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to reconcile the final bill');
    } finally {
      setBusy(false);
    }
  }

  async function assemblePacket() {
    if (!dischargeTarget) return;
    setPacketBusy(true);
    setError(null);
    try {
      const data = await apiFetch<{
        summaryDraft: string;
        billTotal: number;
        openItems: string[];
        readyToDischarge: boolean;
        openInvoices?: Array<{ invoiceId: string | null; invoiceNumber: string; total: number; due: number }>;
      }>(`/admissions/${dischargeTarget.id}/discharge-packet`);
      setPacket(data);
      setSummaryText(data.summaryDraft);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to assemble the discharge packet');
    } finally {
      setPacketBusy(false);
    }
  }

  // V164: settle the open invoices from the discharge desk (needs billing:collect:payment).
  async function settleBill() {
    if (!packet?.openInvoices?.length) return;
    setBusy(true);
    setError(null);
    try {
      for (const invoice of packet.openInvoices) {
        if (!invoice.invoiceId || invoice.due <= 0) continue;
        await apiFetch(`/billing/invoices/${invoice.invoiceId}/payments`, {
          method: 'POST',
          body: JSON.stringify({ method: 'upi', amountInr: invoice.due, reference: `DISCHARGE-${dischargeTarget?.id?.slice(0, 8)}` }),
        });
      }
      setNotice('Bill settled');
      await assemblePacket();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to settle the bill');
    } finally {
      setBusy(false);
    }
  }

  async function discharge() {
    if (!dischargeTarget) return;
    setBusy(true);
    setError(null);
    try {
      // V164: the discharge gate is real - summary signed (with ICD), med-rec reviewed, pharmacy
      // return cleared, bill settled, then the admission closes.
      if (summaryText) {
        await apiFetch(`/admissions/${dischargeTarget.id}/discharge-summary`, {
          method: 'PUT',
          body: JSON.stringify({ summaryText, followUpPlan: null }),
        });
      }
      await apiFetch(`/admissions/${dischargeTarget.id}/checklist/med_rec`, { method: 'POST', body: '{}' });
      const codes = icdCode
        .split(/[,\s]+/)
        .map((c) => c.trim())
        .filter(Boolean);
      if (codes.length === 0) throw new Error('Enter at least one ICD-10 code to sign the summary.');
      await apiFetch(`/admissions/${dischargeTarget.id}/discharge-summary/submit`, {
        method: 'POST',
        body: JSON.stringify({ icdCodes: codes }),
      });
      if (pharmacyReturn) {
        await apiFetch(`/admissions/${dischargeTarget.id}/checklist/pharmacy_return`, { method: 'POST', body: '{}' });
      }
      if (finalBill) {
        await apiFetch(`/admissions/${dischargeTarget.id}/checklist/final_bill`, { method: 'POST', body: '{}' });
      }
      const exceptionTypes = ['against_advice', 'dama', 'lama', 'absconded', 'deceased', 'death', 'brought_dead'];
      if (exceptionTypes.includes(dischargeType)) {
        const isDeath = ['deceased', 'death', 'brought_dead'].includes(dischargeType);
        await apiFetch(`/admissions/${dischargeTarget.id}/discharge-exception`, {
          method: 'PUT',
          body: JSON.stringify({
            dischargeType,
            riskConsentSigned: riskConsent.signed,
            riskConsentBy: riskConsent.by || undefined,
            riskConsentRelationship: riskConsent.relationship || undefined,
            riskConsentWitness: riskConsent.witness || undefined,
            riskConsentNotes: riskConsent.notes || undefined,
            deathSummary: isDeath ? deathForm.summary || undefined : undefined,
            causeOfDeath: isDeath ? deathForm.cause || undefined : undefined,
            deathDatetime: isDeath && deathForm.deathDatetime ? new Date(deathForm.deathDatetime).toISOString() : undefined,
            broughtDead: isDeath ? deathForm.broughtDead || dischargeType === 'brought_dead' : undefined,
            broughtDeadAt: isDeath && dischargeType === 'brought_dead' && deathForm.deathDatetime ? new Date(deathForm.deathDatetime).toISOString() : undefined,
            mlcNumber: isDeath ? deathForm.mlcNumber || undefined : undefined,
            bodyHandoverTo: isDeath ? deathForm.handoverTo || undefined : undefined,
            bodyHandoverRelationship: isDeath ? deathForm.handoverRelationship || undefined : undefined,
            bodyHandoverIdProof: isDeath ? deathForm.handoverIdProof || undefined : undefined,
            bodyHandoverAt: isDeath && deathForm.handoverAt ? new Date(deathForm.handoverAt).toISOString() : undefined,
          }),
        });
      }
      await apiFetch(`/admissions/${dischargeTarget.id}/discharge`, {
        method: 'POST',
        body: JSON.stringify({ dischargeType, dischargeNotes: dischargeNotes || undefined }),
      });
      setDischargeTarget(null);
      setDischargeNotes('');
      setSummaryText('');
      setIcdCode('');
      setPacket(null);
      setClaimPacket(null);
      setReconciliation(null);
      setNotice('Patient discharged');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to discharge');
    } finally {
      setBusy(false);
    }
  }

  const [dietTarget, setDietTarget] = useState<Admission | null>(null);
  const [dietType, setDietType] = useState('regular');
  const [restrictions, setRestrictions] = useState('');

  async function orderDiet() {
    if (!dietTarget) return;
    setBusy(true);
    try {
      await apiFetch(`/admissions/${dietTarget.id}/diet-orders`, {
        method: 'POST',
        body: JSON.stringify({ dietType, restrictions: restrictions || undefined }),
      });
      setDietTarget(null);
      setRestrictions('');
      setNotice('Diet order placed');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to place the diet order');
    } finally {
      setBusy(false);
    }
  }

  async function setBedStatus(bed: BedRow, status: 'cleaning' | 'available') {
    setBusy(true);
    try {
      await apiFetch(`/beds/${bed.bedId}/${status}`, { method: 'POST', body: '{}' });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to mark the bed ${status}`);
    } finally {
      setBusy(false);
    }
  }

  const admitPayerTypes: string[] =
    Array.isArray(admitOptions?.payerTypes) && (admitOptions?.payerTypes?.length ?? 0) > 0
      ? (admitOptions?.payerTypes as string[])
      : ['cash', 'tpa', 'insurance', 'corporate', 'cghs', 'esic', 'pmjay', 'state_scheme', 'credit'];
  const admitPolicies: OptionRow[] = Array.isArray(admitOptions?.policies) ? (admitOptions?.policies as OptionRow[]) : [];
  const admitPreauths: OptionRow[] = Array.isArray(admitOptions?.preauths) ? (admitOptions?.preauths as OptionRow[]) : [];
  const admitPackages: OptionRow[] = Array.isArray(admitOptions?.packages) ? (admitOptions?.packages as OptionRow[]) : [];
  const admitRoomCategories: string[] = Array.isArray(admitOptions?.roomCategories) ? (admitOptions?.roomCategories as string[]) : [];
  const riskDischargeTypes = ['against_advice', 'dama', 'lama', 'absconded'];
  const deathDischargeTypes = ['deceased', 'death', 'brought_dead'];

  if (loading && beds.length === 0 && admissions.length === 0 && requests.length === 0) {
    return (
      <div style={{ padding: 24 }}>
        <PageSkeleton />
      </div>
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Ward')}
        description={t('Bed board, admissions, transfers and discharge.')}
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
            <Can anyOf="ipd:write:admission">
              <Button onClick={() => setAdmitOpen(true)}>{t('Admit patient')}</Button>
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
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Bed board')}</h2>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(150px, 1fr))', gap: 10 }}>
            {beds.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{t('No beds configured yet.')}</span> : null}
            {beds.map((bed) => (
              <div
                key={bed.bedId}
                style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10, display: 'grid', gap: 4 }}
              >
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                  <strong>{bed.label}</strong>
                  <Badge variant={bedTone(bed.status)}>{statusLabel(bed.status)}</Badge>
                </div>
                <div style={{ fontSize: 13, minHeight: 18 }}>{bed.patientId ? patientLabel(bed.patientId, bed.patientName) : '-'}</div>
                <Can anyOf="ipd:write:admission">
                  <div style={{ display: 'flex', gap: 6 }}>
                    <Button size="sm" variant="outline" disabled={busy || bed.status === 'cleaning'} onClick={() => void setBedStatus(bed, 'cleaning')}>
                      Clean
                    </Button>
                    <Button size="sm" variant="outline" disabled={busy || bed.status === 'available'} onClick={() => void setBedStatus(bed, 'available')}>
                      {t('Ready')}
                    </Button>
                  </div>
                </Can>
              </div>
            ))}
          </div>
        </ContentPanel>

        {requests.length > 0 ? (
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Admission requests')}</h2>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Reason')}</TableHead>
                  <TableHead>{t('Priority')}</TableHead>
                  <TableHead>{t('Bed')}</TableHead>
                  <TableHead />
                </TableRow>
              </TableHeader>
              <TableBody>
                {requests.map((request) => (
                  <TableRow key={request.id}>
                    <TableCell>{patientLabel(request.patientId, request.patientName)}</TableCell>
                    <TableCell>{request.reason ?? '—'}</TableCell>
                    <TableCell>{statusLabel(request.priority)}</TableCell>
                    <TableCell>
                      <Select
                        label={t('Bed')}
                        value={requestBed[request.id] ?? ''}
                        onChange={(e) => setRequestBed((current) => ({ ...current, [request.id]: e.target.value }))}
                      >
                        <option value="">{t('Auto-allocate')}</option>
                        {availableBeds.map((bed) => (
                          <option key={bed.bedId} value={bed.bedId}>
                            {bed.label}
                          </option>
                        ))}
                      </Select>
                    </TableCell>
                    <TableCell>
                      <Can anyOf="ipd:write:admission">
                        <div style={{ display: 'flex', gap: 6 }}>
                          <Button size="sm" disabled={busy} onClick={() => void completeRequest(request)}>
                            {t('Admit')}
                          </Button>
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void cancelRequest(request)}>
                            {t('Cancel')}
                          </Button>
                        </div>
                      </Can>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        ) : null}

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Admitted patients')}</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Type')}</TableHead>
                <TableHead>{t('Bed')}</TableHead>
                <TableHead>{t('Payer')}</TableHead>
                <TableHead>{t('Package')}</TableHead>
                <TableHead>{t('Estimate / advance')}</TableHead>
                <TableHead>Since</TableHead>
                <TableHead>{t('Diagnosis')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {admissions.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={9}>{t('No patients admitted yet.')}</TableCell>
                </TableRow>
              ) : null}
              {admissions.map((admission) => (
                <TableRow key={admission.id}>
                  <TableCell>{patientLabel(admission.patientId, admission.patientName)}</TableCell>
                  <TableCell>{statusLabel(admission.admissionType)}</TableCell>
                  <TableCell>{beds.find((b) => b.bedId === admission.bedId)?.label ?? '—'}</TableCell>
                  <TableCell>
                    {statusLabel(admission.payerType ?? 'cash')}
                    {admission.payerName ? ` · ${admission.payerName}` : ''}
                  </TableCell>
                  <TableCell>{admission.packageCode ?? '—'}</TableCell>
                  <TableCell>
                    {formatInr(admission.estimatedCost)} / {formatInr(admission.advanceDeposit)}
                  </TableCell>
                  <TableCell>{admission.admittedAt ? formatIndianDateTime(admission.admittedAt) : '—'}</TableCell>
                  <TableCell>{admission.admissionDiagnosis ?? '—'}</TableCell>
                  <TableCell>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <Can anyOf="ipd:read:rcm">
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => setRcmTarget(admission)}>
                          RCM
                        </Button>
                      </Can>
                      <Can anyOf="ipd:write:admission">
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => setTransferTarget(admission)}>
                          {t('Transfer')}
                        </Button>
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => setDietTarget(admission)}>
                          {t('Diet')}
                        </Button>
                        <Button
                          size="sm"
                          disabled={busy}
                          onClick={() => {
                            setPacket(null);
                            setSummaryText('');
                            setIcdCode('');
                            setClaimPacket(null);
                            setReconciliation(null);
                            setDischargeTarget(admission);
                          }}
                        >
                          {t('Discharge')}
                        </Button>
                      </Can>
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>
      </Stack>

      <div style={{ marginTop: 16 }}>
        <Can anyOf={['ipd:read:rcm', 'ipd:write:admission']}>
          <IpdOperationsPanel apiFetch={apiFetch} />
        </Can>
      </div>

      <Modal
        open={admitOpen}
        onClose={() => setAdmitOpen(false)}
        title={t('Admit patient')}
        description="Search the patient and allocate a bed."
        footer={
          <>
            <Button variant="outline" onClick={() => setAdmitOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!patient} onClick={() => void admitPatient()}>
              {t('Admit')}
            </Button>
          </>
        }
      >
        {admitOpen ? (
          <Stack gap={12}>
            {error ? <StatusIndicator tone="critical" label={error} /> : null}
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
              <div style={{ flex: 1 }}>
                <Input label={t('Patient search')} value={query} onChange={(e) => setQuery(e.target.value)} placeholder={t('Name, MRN or phone')} />
            </div>
            <Button variant="outline" onClick={() => void searchPatients()}>
              {t('Search')}
            </Button>
          </div>
          {results.length > 0 ? (
            <div style={{ display: 'grid', gap: 6 }}>
              {results.map((p) => (
                <Button key={p.id} variant={patient?.id === p.id ? 'primary' : 'outline'} onClick={() => setPatient(p)}>
                  {fullName(p)} · {p.mrn ?? p.id.slice(0, 8)}
                </Button>
              ))}
            </div>
          ) : null}
          <Select
            label={t('Bed')}
            value={admitBed}
            onChange={(e) => {
              setAdmitBed(e.target.value);
              const bed = beds.find((b) => b.bedId === e.target.value);
              if (bed) setAdmitRoomCategory(bed.roomCategory ?? bed.bedType ?? '');
            }}
          >
            <option value="">{t('Auto-allocate')}</option>
            {availableBeds.map((bed) => (
              <option key={bed.bedId} value={bed.bedId}>
                {bed.label} {bed.roomCategory ? `· ${bed.roomCategory}` : ''}
              </option>
            ))}
          </Select>
          <Select label="Admission type" value={admitType} onChange={(e) => setAdmitType(e.target.value)}>
            <option value="elective">Elective</option>
            <option value="emergency">{t('Emergency')}</option>
            <option value="day_care">Day care</option>
            <option value="observation">{t('Observation')}</option>
          </Select>
          <Input label="Admission diagnosis" value={diagnosis} onChange={(e) => setDiagnosis(e.target.value)} />
          <Select label="Room category" value={admitRoomCategory} onChange={(e) => setAdmitRoomCategory(e.target.value)}>
            <option value="">Auto from bed</option>
            {admitRoomCategories.map((category) => (
              <option key={category} value={category}>
                {category}
              </option>
            ))}
          </Select>

          <div style={{ fontWeight: 600, fontSize: 13, marginTop: 4 }}>Payer / Indian scheme</div>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))', gap: 8 }}>
            <Select label="Payer type" value={admitPayerType} onChange={(e) => setAdmitPayerType(e.target.value)}>
              {admitPayerTypes.map((type) => (
                <option key={type} value={type}>
                  {type}
                </option>
              ))}
            </Select>
            <Input label="Payer / TPA / scheme name" value={admitPayerName} onChange={(e) => setAdmitPayerName(e.target.value)} />
            <Select
              label="Policy"
              value={admitPolicyId}
              onChange={(e) => {
                const policy = admitPolicies.find((p) => String(p.id) === e.target.value);
                setAdmitPolicyId(e.target.value);
                if (policy) {
                  setAdmitPolicyNumber(String(policy.policyNumber ?? ''));
                  if (policy.payerName) setAdmitPayerName(String(policy.payerName));
                }
              }}
            >
              <option value="">No linked policy</option>
              {admitPolicies.map((policy) => (
                <option key={String(policy.id)} value={String(policy.id)}>
                  {String(policy.policyNumber)} · {String(policy.payerName ?? policy.payerId).slice(0, 14)} · {String(policy.status)}
                </option>
              ))}
            </Select>
            <Input label="Policy number" value={admitPolicyNumber} onChange={(e) => setAdmitPolicyNumber(e.target.value)} />
            <Input label="Member / card ID" value={admitMemberId} onChange={(e) => setAdmitMemberId(e.target.value)} />
            <Select
              label="Preauth"
              value={admitPreauthId}
              onChange={(e) => {
                const preauth = admitPreauths.find((p) => String(p.id) === e.target.value);
                setAdmitPreauthId(e.target.value);
                if (preauth) setAdmitPreauthNumber(`PA-${String(preauth.id).slice(0, 8).toUpperCase()}`);
              }}
            >
              <option value="">No linked preauth</option>
              {admitPreauths.map((preauth) => (
                <option key={String(preauth.id)} value={String(preauth.id)}>
                  {String(preauth.status)} · {formatInr(preauth.approvedAmount ?? preauth.requestedAmount)}
                </option>
              ))}
            </Select>
            <Input label="Preauth number" value={admitPreauthNumber} onChange={(e) => setAdmitPreauthNumber(e.target.value)} />
            <Input label="Estimated cost (INR)" type="number" value={admitEstimatedCost} onChange={(e) => setAdmitEstimatedCost(e.target.value)} />
            <Input label="Credit limit (INR)" type="number" value={admitCreditLimit} onChange={(e) => setAdmitCreditLimit(e.target.value)} />
          </div>

          <div style={{ fontWeight: 600, fontSize: 13, marginTop: 4 }}>Package, advance & consultants</div>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))', gap: 8 }}>
            <Select label="Package" value={admitPackageId} onChange={(e) => setAdmitPackageId(e.target.value)}>
              <option value="">No package</option>
              {admitPackages.map((pkg) => (
                <option key={String(pkg.id)} value={String(pkg.id)}>
                  {String(pkg.name)} ({String(pkg.code)}){pkg.scheme ? ` · ${String(pkg.scheme)}` : ''}
                </option>
              ))}
            </Select>
            <Input label="Package days" type="number" value={admitPackageDays} onChange={(e) => setAdmitPackageDays(e.target.value)} />
            <Input
              label="Allowed room categories"
              placeholder="e.g. general,semi-private"
              value={admitAllowedRooms}
              onChange={(e) => setAdmitAllowedRooms(e.target.value)}
            />
            <Input label="Advance deposit (INR)" type="number" value={admitAdvanceDeposit} onChange={(e) => setAdmitAdvanceDeposit(e.target.value)} />
            <Select label="Advance method" value={admitAdvanceMethod} onChange={(e) => setAdmitAdvanceMethod(e.target.value)}>
              {['cash', 'card', 'upi', 'rupay', 'nach', 'neft', 'rtgs', 'wallet', 'cheque', 'dd', 'transfer'].map((method) => (
                <option key={method} value={method}>
                  {method}
                </option>
              ))}
            </Select>
            <Input label="Advance reference" value={admitAdvanceReference} onChange={(e) => setAdmitAdvanceReference(e.target.value)} />
          </div>
          <StaffPicker
            apiFetch={apiFetch}
            endpoint="/admissions/rcm/consultants"
            value={admittingConsultant}
            onChange={setAdmittingConsultant}
            label="Admitting consultant"
          />
          <StaffPicker
            apiFetch={apiFetch}
            endpoint="/admissions/rcm/consultants"
            value={treatingConsultant}
            onChange={setTreatingConsultant}
            label="Treating consultant"
          />

          <div style={{ fontWeight: 600, fontSize: 13, marginTop: 4 }}>Admission consent</div>
          <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
            <input type="checkbox" checked={consentSigned} onChange={(e) => setConsentSigned(e.target.checked)} />
            Admission consent signed
          </label>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 8 }}>
            <Input label="Consent signed by" value={consentByName} onChange={(e) => setConsentByName(e.target.value)} />
            <Input label="Consent relationship" value={consentRelationship} onChange={(e) => setConsentRelationship(e.target.value)} />
            <Input label="Consent witness" value={consentWitness} onChange={(e) => setConsentWitness(e.target.value)} />
            <Select label="Consent language" value={consentLanguage} onChange={(e) => setConsentLanguage(e.target.value)}>
              <option value="en">English</option>
              <option value="hi">Hindi</option>
              <option value="ta">Tamil</option>
            </Select>
          </div>
          </Stack>
        ) : null}
      </Modal>

      <Modal
        open={Boolean(transferTarget)}
        onClose={() => setTransferTarget(null)}
        title="Transfer patient"
        description={transferTarget ? patientLabel(transferTarget.patientId, transferTarget.patientName) : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setTransferTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!transferBed} onClick={() => void transfer()}>
              {t('Transfer')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label="To bed" value={transferBed} onChange={(e) => setTransferBed(e.target.value)}>
            <option value="">Choose a bed</option>
            {availableBeds.map((bed) => (
              <option key={bed.bedId} value={bed.bedId}>
                {bed.label}
              </option>
            ))}
          </Select>
          <Input label={t('Reason')} value={transferReason} onChange={(e) => setTransferReason(e.target.value)} />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(dischargeTarget)}
        onClose={() => setDischargeTarget(null)}
        title="Discharge patient"
        description={dischargeTarget ? patientLabel(dischargeTarget.patientId, dischargeTarget.patientName) : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setDischargeTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void discharge()}>
              {t('Discharge')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          {/* H1.14: assemble the summary draft, open checklist and bill draft in one read. */}
          <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
            <Button
              size="sm"
              variant="outline"
              loading={packetBusy}
              onClick={() => void assemblePacket()}
            >
              Assemble packet
            </Button>
            {packet ? (
              <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
                Bill due {formatInr(packet.billTotal)} · {packet.readyToDischarge ? 'ready' : `open: ${packet.openItems.join(', ')}`}
              </span>
            ) : null}
          </div>
          {packet && (packet.openInvoices?.length ?? 0) > 0 ? (
            <Stack gap={6}>
              <StatusIndicator
                tone="warning"
                label={`Bill due on ${packet.openInvoices?.length} invoice(s): ${packet.openInvoices?.map((i) => `${i.invoiceNumber} ${formatInr(i.due)}`).join(', ')}`}
              />
              <Can anyOf="billing:collect:payment">
                <Button size="sm" variant="outline" loading={busy} onClick={() => void settleBill()}>
                  Settle bill (UPI)
                </Button>
              </Can>
              <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                The final-bill gate needs the invoice settled - collect at Billing/Cashier if you cannot take payment here.
              </span>
            </Stack>
          ) : null}
          <Input label="Discharge summary" value={summaryText} onChange={(e) => setSummaryText(e.target.value)} placeholder="Course, outcome, follow-up" />
          <Input
            label="ICD-10 code(s) for the signed summary"
            value={icdCode}
            onChange={(e) => setIcdCode(e.target.value)}
            placeholder="e.g. J18.9"
          />
          <Select label={t('Discharge type')} value={dischargeType} onChange={(e) => setDischargeType(e.target.value)}>
            <option value="routine">{t('Routine')}</option>
            <option value="home">Home</option>
            <option value="against_advice">Against advice / DAMA</option>
            <option value="dama">DAMA</option>
            <option value="lama">LAMA</option>
            <option value="absconded">Absconded</option>
            <option value="transfer">{t('Transfer')}</option>
            <option value="deceased">Deceased</option>
            <option value="death">Death</option>
            <option value="brought_dead">Brought dead</option>
          </Select>
          <Input label={t('Notes')} value={dischargeNotes} onChange={(e) => setDischargeNotes(e.target.value)} />

          {dischargeTarget && dischargeTarget.payerType && !['cash', 'credit'].includes(dischargeTarget.payerType) ? (
            <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
              <div style={{ fontWeight: 600, fontSize: 13, marginBottom: 6 }}>TPA preauth closure</div>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 8, alignItems: 'end' }}>
                <Select label="Closure status" value={preauthForm.status} onChange={(e) => setPreauthForm({ ...preauthForm, status: e.target.value })}>
                  <option value="CLOSED">CLOSED</option>
                  <option value="PARTIAL">PARTIAL</option>
                  <option value="DENIED">DENIED</option>
                  <option value="QUERIED">QUERIED</option>
                </Select>
                <Input label="Closure reference" value={preauthForm.closureRef} onChange={(e) => setPreauthForm({ ...preauthForm, closureRef: e.target.value })} />
                <Input
                  label="Approved amount (INR)"
                  type="number"
                  value={preauthForm.approvedAmount}
                  onChange={(e) => setPreauthForm({ ...preauthForm, approvedAmount: e.target.value })}
                />
                <Input label="Closure notes" value={preauthForm.notes} onChange={(e) => setPreauthForm({ ...preauthForm, notes: e.target.value })} />
                <Can anyOf="ipd:write:discharge">
                  <Button size="sm" variant="outline" loading={busy} onClick={() => void savePreauthClosure()}>
                    Save preauth closure
                  </Button>
                </Can>
              </div>
            </div>
          ) : null}

          <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
            <div style={{ fontWeight: 600, fontSize: 13, marginBottom: 6 }}>Claim packet & final bill reconciliation</div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 8 }}>
              <Can anyOf="ipd:write:discharge">
                <Button size="sm" variant="outline" loading={busy} onClick={() => void assembleClaimPacket()}>
                  Assemble claim packet
                </Button>
                <Button
                  size="sm"
                  loading={busy}
                  disabled={
                    !claimPacket ||
                    ['SUBMITTED', 'SETTLED'].includes(String(claimPacket.status ?? '').toUpperCase())
                  }
                  onClick={() => void submitClaimPacket()}
                >
                  Submit claim packet
                </Button>
              </Can>
              {claimPacket ? (
                <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                  {String(claimPacket.packetNumber)} · {statusLabel(String(claimPacket.status))}
                  {claimPacket.submittedAt ? ` (submitted ${formatIndianDateTime(claimPacket.submittedAt)})` : ''} · gross{' '}
                  {formatInr(claimPacket.grossAmount)} · insurer {formatInr(claimPacket.insurerShare)} · patient{' '}
                  {formatInr(claimPacket.patientShare)}
                </span>
              ) : null}
            </div>
            {claimPacket ? (
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>
                Deductions {formatInr(claimPacket.deductionAmount)} · short payment {formatInr(claimPacket.shortPaymentAmount)} · net payable {formatInr(claimPacket.netPayable)}
              </div>
            ) : null}
            <Can anyOf="ipd:write:discharge">
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 8, alignItems: 'end', marginBottom: 8 }}>
                <Select label="Adjustment type" value={deductionForm.entryType} onChange={(e) => setDeductionForm({ ...deductionForm, entryType: e.target.value })}>
                  <option value="DEDUCTION">Deduction</option>
                  <option value="SHORT_PAYMENT">Short payment</option>
                </Select>
                <Input label="Reason code" value={deductionForm.code} onChange={(e) => setDeductionForm({ ...deductionForm, code: e.target.value })} />
                <Input label="Adjustment reason" value={deductionForm.reason} onChange={(e) => setDeductionForm({ ...deductionForm, reason: e.target.value })} />
                <Input label="Adjustment amount (INR)" type="number" value={deductionForm.amountInr} onChange={(e) => setDeductionForm({ ...deductionForm, amountInr: e.target.value })} />
                <Button
                  size="sm"
                  variant="outline"
                  loading={busy}
                  disabled={!deductionForm.reason.trim() || !deductionForm.amountInr}
                  onClick={() => void recordDeduction()}
                >
                  Record deduction / short payment
                </Button>
              </div>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 8, alignItems: 'end' }}>
                <Select label="Invoice for final bill" value={reconcileInvoiceId} onChange={(e) => setReconcileInvoiceId(e.target.value)}>
                  <option value="">Latest / open invoice</option>
                  {dischargeInvoices.map((invoice) => (
                    <option key={String(invoice.id)} value={String(invoice.id)}>
                      {String(invoice.invoiceNumber)} · due {formatInr(invoice.amountDueInr)} · {String(invoice.status)}
                    </option>
                  ))}
                </Select>
                <Button size="sm" loading={busy} onClick={() => void reconcileFinalBill()}>
                  Reconcile final bill (apply deposits)
                </Button>
                <Can anyOf="ipd:write:admission">
                  <Button size="sm" variant="outline" loading={busy} onClick={() => void issueInterimBill()}>
                    Issue interim bill
                  </Button>
                </Can>
              </div>
            </Can>
            {reconciliation ? (
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginTop: 8 }}>
                Reconciliation {String(reconciliation.status)} · patient share {formatInr(reconciliation.patientShare)} · paid {formatInr(reconciliation.amountPaid)} · deposits held{' '}
                {formatInr(reconciliation.depositHeld)} · balance due {formatInr(reconciliation.balanceDue)}
              </div>
            ) : null}
          </div>

          {riskDischargeTypes.includes(dischargeType) ? (
            <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
              <div style={{ fontWeight: 600, fontSize: 13, marginBottom: 6 }}>DAMA / LAMA risk consent</div>
              <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14, marginBottom: 6 }}>
                <input type="checkbox" checked={riskConsent.signed} onChange={(e) => setRiskConsent({ ...riskConsent, signed: e.target.checked })} />
                Risk consent signed
              </label>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 8 }}>
                <Input label="Consent by" value={riskConsent.by} onChange={(e) => setRiskConsent({ ...riskConsent, by: e.target.value })} />
                <Input label="Relationship" value={riskConsent.relationship} onChange={(e) => setRiskConsent({ ...riskConsent, relationship: e.target.value })} />
                <Input label="Witness" value={riskConsent.witness} onChange={(e) => setRiskConsent({ ...riskConsent, witness: e.target.value })} />
                <Input label="Risk consent notes" value={riskConsent.notes} onChange={(e) => setRiskConsent({ ...riskConsent, notes: e.target.value })} />
              </div>
            </div>
          ) : null}

          {deathDischargeTypes.includes(dischargeType) ? (
            <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
              <div style={{ fontWeight: 600, fontSize: 13, marginBottom: 6 }}>Death summary & body handover</div>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 8 }}>
                <Input label="Cause of death" value={deathForm.cause} onChange={(e) => setDeathForm({ ...deathForm, cause: e.target.value })} />
                <Input label="Death summary" value={deathForm.summary} onChange={(e) => setDeathForm({ ...deathForm, summary: e.target.value })} />
                <Input label="Death date/time" type="datetime-local" value={deathForm.deathDatetime} onChange={(e) => setDeathForm({ ...deathForm, deathDatetime: e.target.value })} />
                <Input label="MLC number" value={deathForm.mlcNumber} onChange={(e) => setDeathForm({ ...deathForm, mlcNumber: e.target.value })} />
                <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                  <input type="checkbox" checked={deathForm.broughtDead} onChange={(e) => setDeathForm({ ...deathForm, broughtDead: e.target.checked })} />
                  Brought dead
                </label>
                <Input label="Body handed over to" value={deathForm.handoverTo} onChange={(e) => setDeathForm({ ...deathForm, handoverTo: e.target.value })} />
                <Input label="Handover relationship" value={deathForm.handoverRelationship} onChange={(e) => setDeathForm({ ...deathForm, handoverRelationship: e.target.value })} />
                <Input label="Handover ID proof" value={deathForm.handoverIdProof} onChange={(e) => setDeathForm({ ...deathForm, handoverIdProof: e.target.value })} />
                <Input label="Handover date/time" type="datetime-local" value={deathForm.handoverAt} onChange={(e) => setDeathForm({ ...deathForm, handoverAt: e.target.value })} />
              </div>
            </div>
          ) : null}

          <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
            <input type="checkbox" checked={pharmacyReturn} onChange={(e) => setPharmacyReturn(e.target.checked)} />
            Pharmacy return complete
          </label>
          <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
            <input type="checkbox" checked={finalBill} onChange={(e) => setFinalBill(e.target.checked)} />
            Final bill settled
          </label>
          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
            <Button size="sm" variant="outline" onClick={() => setDischargePrint('admission-form')}>
              Print admission form
            </Button>
            <Button size="sm" variant="outline" onClick={() => setDischargePrint('estimated-bill')}>
              Print estimated bill
            </Button>
            <Button size="sm" variant="outline" onClick={() => setDischargePrint('discharge-summary')}>
              Print discharge summary
            </Button>
            <Button size="sm" variant="outline" onClick={() => setDischargePrint('final-bill')}>
              Print final bill
            </Button>
          </div>
        </Stack>
      </Modal>

      <Modal
        open={Boolean(dietTarget)}
        onClose={() => setDietTarget(null)}
        title={t('Diet order')}
        description={dietTarget ? patientLabel(dietTarget.patientId, dietTarget.patientName) : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setDietTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void orderDiet()}>
              {t('Place order')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label="Diet type" value={dietType} onChange={(e) => setDietType(e.target.value)}>
            <option value="regular">{t('Regular')}</option>
            <option value="diabetic">{t('Diabetic')}</option>
            <option value="renal">{t('Renal')}</option>
            <option value="soft">Soft</option>
            <option value="npo">Nil by mouth</option>
          </Select>
          <Input label="Restrictions" value={restrictions} onChange={(e) => setRestrictions(e.target.value)} placeholder="e.g. no added salt" />
        </Stack>
      </Modal>

      {rcmTarget ? (
        <AdmissionRcmModal
          open={Boolean(rcmTarget)}
          apiFetch={apiFetch}
          admission={rcmTarget}
          onClose={() => setRcmTarget(null)}
          onChanged={load}
        />
      ) : null}

      <PrintDocumentModal
        open={Boolean(dischargePrint && dischargeTarget)}
        apiFetch={apiFetch}
        admissionId={dischargeTarget?.id ?? ''}
        documentType={dischargePrint ?? ''}
        onClose={() => setDischargePrint(null)}
      />
    </div>
  );
}
