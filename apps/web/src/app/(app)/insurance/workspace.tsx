'use client';

import { useCallback, useEffect, useMemo, useState } from 'react';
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
  t,
} from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { DataTable } from '@/components/data-table';
import { Can } from '@/components/can';
import { formatInr, localDate } from '@/lib/format-inr';
import { statusLabel } from '@/lib/labels';
import { PageSkeleton } from '@/components/ux/page-skeleton';

type Row = Record<string, unknown>;

interface PatientSummary {
  id: string;
  mrn: string | null;
  firstName: string | null;
  lastName: string | null;
}

function asRows(value: unknown): Row[] {
  return Array.isArray(value) ? (value as Row[]) : [];
}

function fullName(patient: PatientSummary | null): string {
  if (!patient) return '';
  return [patient.firstName, patient.lastName].filter(Boolean).join(' ') || patient.mrn || patient.id;
}

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

function humanizeRowValue(key: string, value: unknown): unknown {
  if (typeof value !== 'string') return value;
  if (!/(status|type|priority|urgency|severity)$/i.test(key)) return value;
  if (!/^[A-Za-z][A-Za-z0-9_-]*$/.test(value)) return value;
  return statusLabel(value);
}

function withoutIds(rows: Row[]): Row[] {
  return rows.map((row) => {
    const out: Row = {};
    for (const [key, value] of Object.entries(row)) {
      if (value === null || value === undefined) continue;
      if (typeof value === 'string' && UUID_RE.test(value)) continue;
      if (Array.isArray(value)) {
        out[key] = value.map((item) =>
          item && typeof item === 'object'
            ? Object.fromEntries(
                Object.entries(item as Row).filter(
                  ([, v]) => !(typeof v === 'string' && UUID_RE.test(v)),
                ),
              )
            : item,
        );
        continue;
      }
      out[key] = humanizeRowValue(key, value);
    }
    return out;
  });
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

export function InsuranceWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [payers, setPayers] = useState<Row[]>([]);
  const [policies, setPolicies] = useState<Row[]>([]);
  const [preauth, setPreauth] = useState<Row[]>([]);
  const [claims, setClaims] = useState<Row[]>([]);
  const [invoices, setInvoices] = useState<Row[]>([]);
  const [schemePackages, setSchemePackages] = useState<Row[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [risk, setRisk] = useState<{ score: number; band: string; reasons: string[] } | null>(null);
  const [schemeFilter, setSchemeFilter] = useState('ALL');
  const [packageCode, setPackageCode] = useState('');

  const [loading, setLoading] = useState(true);
  const [payer, setPayer] = useState({
    code: '',
    name: '',
    payerType: 'TPA',
    schemeCode: '',
    empanelmentId: '',
    stateCode: '',
  });
  const [patientQuery, setPatientQuery] = useState('');
  const [patientResults, setPatientResults] = useState<PatientSummary[]>([]);
  const [selectedPatient, setSelectedPatient] = useState<PatientSummary | null>(null);
  const [policy, setPolicy] = useState({
    payerId: '',
    policyNumber: '',
    validFrom: localDate(new Date()),
    validTo: '',
    coverageLimit: '50000',
  });
  const [preauthForm, setPreauthForm] = useState({ policyId: '', admissionId: '', requestedAmount: '5000' });
  const [decisionForm, setDecisionForm] = useState({ preauthId: '', status: 'APPROVED', approvedAmount: '', reason: '' });
  const [claimForm, setClaimForm] = useState({ policyId: '', invoiceId: '', admissionId: '', useEncounter: false });
  const [admissions, setAdmissions] = useState<Row[]>([]);
  const [deskStaff, setDeskStaff] = useState<Row[]>([]);
  const [dischargePacket, setDischargePacket] = useState<Row | null>(null);
  const [admissionPacket, setAdmissionPacket] = useState<Row | null>(null);
  const [schemeRules, setSchemeRules] = useState<Row[]>([]);
  const [schemeRuleForm, setSchemeRuleForm] = useState({
    schemeCode: 'PMJAY',
    stateCode: '',
    packageCode: '',
    rateCeilingInr: '',
    effectiveFrom: '',
    effectiveTo: '',
    notes: '',
  });
  const [packageValidateForm, setPackageValidateForm] = useState({ schemeCode: 'PMJAY', stateCode: '', packageCode: '', amountInr: '' });
  const [packageValidation, setPackageValidation] = useState<Row | null>(null);
  const [portalStatus, setPortalStatus] = useState<Row | null>(null);
  const [portalSubmissions, setPortalSubmissions] = useState<Row[]>([]);
  const [portalResult, setPortalResult] = useState<Row | null>(null);
  const [denialFollowUpForm, setDenialFollowUpForm] = useState({ nextFollowUpDate: '', promisedAmountInr: '', notes: '' });
  const [worklist, setWorklist] = useState<Row | null>(null);
  const [openEncounterId, setOpenEncounterId] = useState<string | null>(null);
  const [statusForm, setStatusForm] = useState({
    claimId: '',
    status: 'APPROVED',
    note: '',
    denialCode: '',
    denialReason: '',
    settledAmount: '',
  });
  const [appealNote, setAppealNote] = useState('');
  const [bundle, setBundle] = useState<Row | null>(null);

  // M17/G6: RCM worklists.
  const [schemes, setSchemes] = useState<Row[]>([]);
  const [scrubWorklist, setScrubWorklist] = useState<Row[]>([]);
  const [scrubClaimId, setScrubClaimId] = useState('');
  const [scrubResult, setScrubResult] = useState<Row | null>(null);
  const [denialWorklist, setDenialWorklist] = useState<Row[]>([]);
  const [denialForm, setDenialForm] = useState({
    id: '',
    assignedTo: '',
    priority: 'HIGH',
    dueDate: '',
    notes: '',
    resolutionNote: '',
  });
  const [arFollowUps, setArFollowUps] = useState<Row[]>([]);
  const [arForm, setArForm] = useState({ claimId: '', nextFollowUpDate: '', promisedAmountInr: '', notes: '' });
  const [arActivityForm, setArActivityForm] = useState({ id: '', status: 'CONTACTED', note: '', nextFollowUpDate: '' });
  const [remittances, setRemittances] = useState<Row[]>([]);
  const [remitForm, setRemitForm] = useState({
    payerId: '',
    batchNumber: '',
    remittanceDate: localDate(new Date()),
    sourceReference: '',
    notes: '',
  });
  const [remitLineForm, setRemitLineForm] = useState({
    claimNumber: '',
    billedAmountInr: '',
    allowedAmountInr: '',
    paidAmountInr: '',
    patientResponsibilityInr: '',
    denialCode: '',
    denialReason: '',
  });
  const [remitLines, setRemitLines] = useState<Row[]>([]);
  const [settlementRecons, setSettlementRecons] = useState<Row[]>([]);
  const [settleForm, setSettleForm] = useState({
    payerId: '',
    periodStart: localDate(new Date()),
    periodEnd: localDate(new Date()),
    notes: '',
  });

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [
        payerList,
        policyList,
        preauthList,
        claimList,
        schemeList,
        invoiceList,
        payerSchemes,
        scrubList,
        denialList,
        arList,
        remitList,
        settleList,
        admissionList,
        staffList,
        ruleList,
        portalStatusRow,
        portalSubmissionList,
        worklistRow,
      ] = await Promise.all([
        apiFetch<Row[]>('/insurance/payers'),
        apiFetch<Row[]>('/insurance/policies'),
        apiFetch<Row[]>('/insurance/preauth'),
        apiFetch<Row[]>('/claims'),
        apiFetch<Row[]>('/billing/packages'),
        apiFetch<Row[]>('/billing/invoices'),
        apiFetch<Row[]>('/insurance/schemes'),
        apiFetch<Row[]>('/claims/scrub/worklist'),
        apiFetch<Row[]>('/insurance/denials/worklist'),
        apiFetch<Row[]>('/insurance/ar-follow-ups'),
        apiFetch<Row[]>('/insurance/remittances'),
        apiFetch<Row[]>('/insurance/settlements/reconcile'),
        apiFetch<Row[]>('/insurance/admissions'),
        apiFetch<Row[]>('/insurance/desk-staff'),
        apiFetch<Row[]>('/insurance/scheme-rules'),
        apiFetch<Row>('/insurance/portal/status'),
        apiFetch<Row[]>('/insurance/portal/submissions'),
        apiFetch<Row>('/insurance/worklist'),
      ]);
      setPayers(asRows(payerList));
      setPolicies(asRows(policyList));
      setPreauth(asRows(preauthList));
      setClaims(asRows(claimList));
      setSchemePackages(
        asRows(schemeList).filter((row) => ['PMJAY', 'CGHS', 'STATE_SCHEME', 'ESIC'].includes(String(row.scheme ?? ''))),
      );
      setInvoices(asRows(invoiceList));
      setSchemes(asRows(payerSchemes));
      setScrubWorklist(asRows(scrubList));
      setDenialWorklist(asRows(denialList));
      setArFollowUps(asRows(arList));
      setRemittances(asRows(remitList));
      setSettlementRecons(asRows(settleList));
      setAdmissions(asRows(admissionList));
      setDeskStaff(asRows(staffList));
      setSchemeRules(asRows(ruleList));
      setPortalStatus(portalStatusRow && typeof portalStatusRow === 'object' ? (portalStatusRow as Row) : null);
      setPortalSubmissions(asRows(portalSubmissionList));
      setWorklist(worklistRow && typeof worklistRow === 'object' && Object.keys(worklistRow as Row).length > 0 ? (worklistRow as Row) : null);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load insurance');
    } finally {
      setLoading(false);
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['insurance', 'billing'], load);

  async function post(path: string, body: unknown, done: string) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<Row>(path, { method: 'POST', body: JSON.stringify(body) });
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

  async function searchPatients() {
    const term = patientQuery.trim();
    if (!term) return;
    setBusy(true);
    setError(null);
    try {
      const data = await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(term)}`);
      setPatientResults(Array.isArray(data) ? data : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to search patients');
      setPatientResults([]);
    } finally {
      setBusy(false);
    }
  }

  async function selectPolicyForClaims(policyId: string) {
    setClaimForm((current) => ({ ...current, policyId }));
    setOpenEncounterId(null);
    const found = policies.find((p) => String(p.id) === policyId);
    const patientId = found?.patientId ? String(found.patientId) : '';
    if (!patientId) return;
    try {
      const context = await apiFetch<Row>(`/encounters/patient-context/${encodeURIComponent(patientId)}`);
      if (context?.openEncounterId) setOpenEncounterId(String(context.openEncounterId));
    } catch (e) {
      setOpenEncounterId(null);
      setError(e instanceof Error ? e.message : 'Failed to load patient encounter context');
    }
  }

  // H2.2: what the payer is likely to reject, before the claim is submitted.
  async function checkRisk() {
    if (!claimForm.policyId || !claimForm.invoiceId) return;
    setBusy(true);
    setError(null);
    try {
      const data = await apiFetch<{ score: number; band: string; reasons: string[] }>(
        `/claims/denial-risk?policyId=${encodeURIComponent(claimForm.policyId)}&invoiceId=${encodeURIComponent(claimForm.invoiceId)}`,
      );
      setRisk(data);
    } catch (e) {
      setRisk(null);
      setError(e instanceof Error ? e.message : 'Could not score the claim');
    } finally {
      setBusy(false);
    }
  }

  async function loadBundle() {
    if (!statusForm.claimId) return;
    setBusy(true);
    setError(null);
    try {
      const data = await apiFetch<Row>(`/nhcx/claims/${encodeURIComponent(statusForm.claimId)}/bundle`);
      setBundle(data);
      setNotice('NHCX bundle loaded');
    } catch (e) {
      setBundle(null);
      setError(e instanceof Error ? e.message : 'Failed to load NHCX bundle');
    } finally {
      setBusy(false);
    }
  }

  async function decidePreauth() {
    if (!decisionForm.preauthId) return;
    const body: Record<string, unknown> = {
      status: decisionForm.status,
      reason: decisionForm.reason.trim() || undefined,
    };
    if (decisionForm.status === 'APPROVED' && decisionForm.approvedAmount.trim()) {
      body.approvedAmount = Number(decisionForm.approvedAmount);
    }
    const result = await post(`/insurance/preauth/${encodeURIComponent(decisionForm.preauthId)}/decide`, body, `Pre-authorisation ${decisionForm.status.toLowerCase()}`);
    if (result) setDecisionForm({ ...decisionForm, preauthId: '', approvedAmount: '', reason: '' });
  }

  async function submitClaim() {
    if (!statusForm.claimId) return;
    await post(`/claims/${encodeURIComponent(statusForm.claimId)}/submit`, {}, 'Claim submitted');
  }

  async function recordClaimStatus() {
    if (!statusForm.claimId) return;
    const body: Record<string, unknown> = {
      status: statusForm.status,
      note: statusForm.note.trim() || undefined,
    };
    if (statusForm.status === 'REJECTED' || statusForm.status === 'DENIED') {
      body.denialCode = statusForm.denialCode.trim() || undefined;
      body.denialReason = statusForm.denialReason.trim() || undefined;
    }
    if (statusForm.status === 'SETTLED' && statusForm.settledAmount.trim()) {
      body.settledAmount = Number(statusForm.settledAmount);
    }
    const result = await post(`/claims/${encodeURIComponent(statusForm.claimId)}/status`, body, `Claim marked ${statusForm.status.toLowerCase()}`);
    if (result) setStatusForm({ ...statusForm, note: '', denialCode: '', denialReason: '', settledAmount: '' });
  }

  async function appealClaim() {
    if (!statusForm.claimId || !appealNote.trim()) return;
    const result = await post(`/claims/${encodeURIComponent(statusForm.claimId)}/appeal`, { note: appealNote.trim() }, 'Claim appealed and resubmitted');
    if (result) setAppealNote('');
  }

  async function runClaimScrub() {
    if (!scrubClaimId) return;
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<Row>(`/claims/${encodeURIComponent(scrubClaimId)}/scrub`, { method: 'POST', body: JSON.stringify({}) });
      setScrubResult(result);
      setNotice(`Claim scrub ${String(result.status ?? 'done')} (score ${String(result.score ?? '')})`);
      await load();
    } catch (e) {
      setScrubResult(null);
      setError(e instanceof Error ? e.message : 'Failed to scrub claim');
    } finally {
      setBusy(false);
    }
  }

  async function assignDenial() {
    if (!denialForm.id) return;
    const result = await post(
      `/insurance/denials/${encodeURIComponent(denialForm.id)}/assign`,
      {
        assignedTo: denialForm.assignedTo.trim() || undefined,
        priority: denialForm.priority,
        dueDate: denialForm.dueDate || undefined,
        notes: denialForm.notes.trim() || undefined,
      },
      'Denial assigned',
    );
    if (result) setDenialForm({ ...denialForm, assignedTo: '', notes: '' });
  }

  async function resolveDenial() {
    if (!denialForm.id || !denialForm.resolutionNote.trim()) return;
    const result = await post(
      `/insurance/denials/${encodeURIComponent(denialForm.id)}/resolve`,
      { resolutionNote: denialForm.resolutionNote.trim() },
      'Denial resolved',
    );
    if (result) setDenialForm({ ...denialForm, resolutionNote: '' });
  }

  async function createArFollowUp() {
    if (!arForm.claimId) return;
    const result = await post(
      '/insurance/ar-follow-ups',
      {
        claimId: arForm.claimId,
        nextFollowUpDate: arForm.nextFollowUpDate || undefined,
        promisedAmountInr: arForm.promisedAmountInr.trim() ? Number(arForm.promisedAmountInr) : undefined,
        notes: arForm.notes.trim() || undefined,
      },
      'AR follow-up created',
    );
    if (result) setArForm({ ...arForm, promisedAmountInr: '', notes: '' });
  }

  async function recordArActivity() {
    if (!arActivityForm.id) return;
    const result = await post(
      `/insurance/ar-follow-ups/${encodeURIComponent(arActivityForm.id)}/activity`,
      {
        status: arActivityForm.status,
        note: arActivityForm.note.trim() || undefined,
        nextFollowUpDate: arActivityForm.nextFollowUpDate || undefined,
      },
      'AR follow-up updated',
    );
    if (result) setArActivityForm({ ...arActivityForm, note: '' });
  }

  function addRemitLine() {
    if (!remitLineForm.claimNumber.trim()) return;
    setRemitLines([
      ...remitLines,
      {
        claimNumber: remitLineForm.claimNumber.trim(),
        billedAmountInr: Number(remitLineForm.billedAmountInr || 0),
        allowedAmountInr: Number(remitLineForm.allowedAmountInr || 0),
        paidAmountInr: Number(remitLineForm.paidAmountInr || 0),
        patientResponsibilityInr: Number(remitLineForm.patientResponsibilityInr || 0),
        denialCode: remitLineForm.denialCode.trim() || undefined,
        denialReason: remitLineForm.denialReason.trim() || undefined,
      },
    ]);
    setRemitLineForm({ ...remitLineForm, claimNumber: '', denialCode: '', denialReason: '', paidAmountInr: '' });
  }

  async function createRemittance() {
    if (remitLines.length === 0) return;
    const result = await post(
      '/insurance/remittances',
      {
        payerId: remitForm.payerId || undefined,
        batchNumber: remitForm.batchNumber.trim() || undefined,
        remittanceDate: remitForm.remittanceDate || undefined,
        sourceReference: remitForm.sourceReference.trim() || undefined,
        notes: remitForm.notes.trim() || undefined,
        lines: remitLines,
      },
      'Remittance batch recorded',
    );
    if (result) {
      setRemitLines([]);
      setRemitForm({ ...remitForm, batchNumber: '', sourceReference: '', notes: '' });
    }
  }

  async function postRemittance(id: string) {
    await post(`/insurance/remittances/${encodeURIComponent(id)}/post`, {}, 'Remittance posted to invoices');
  }

  async function reconcileSettlements() {
    const result = await post(
      '/insurance/settlements/reconcile',
      {
        payerId: settleForm.payerId || undefined,
        periodStart: settleForm.periodStart,
        periodEnd: settleForm.periodEnd,
        notes: settleForm.notes.trim() || undefined,
      },
      'Settlement reconciliation recorded',
    );
    if (result) setSettleForm({ ...settleForm, notes: '' });
  }

  async function loadDischargePacket() {
    if (!claimForm.admissionId) return;
    setBusy(true);
    setError(null);
    try {
      const data = await apiFetch<Row>(`/insurance/admissions/${encodeURIComponent(claimForm.admissionId)}/discharge-packet`);
      setDischargePacket(data);
      setNotice('Discharge claim packet loaded');
    } catch (e) {
      setDischargePacket(null);
      setError(e instanceof Error ? e.message : 'Failed to load discharge packet');
    } finally {
      setBusy(false);
    }
  }

  async function assembleAdmissionClaim() {
    if (!claimForm.admissionId || !claimForm.policyId) return;
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<Row>(`/insurance/admissions/${encodeURIComponent(claimForm.admissionId)}/assemble-claim`, {
        method: 'POST',
        body: JSON.stringify({ policyId: claimForm.policyId, invoiceId: claimForm.invoiceId || undefined }),
      });
      setNotice(`Discharge claim assembled: ${String(result.claimNumber ?? '')}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to assemble discharge claim');
    } finally {
      setBusy(false);
    }
  }

  async function loadAdmissionPacket() {
    if (!claimForm.admissionId) return;
    setBusy(true);
    setError(null);
    try {
      const data = await apiFetch<Row>(`/admissions/${encodeURIComponent(claimForm.admissionId)}/claim-packet`);
      setAdmissionPacket(data ?? null);
      setNotice(data ? 'Admission claim packet loaded' : 'No claim packet assembled yet');
    } catch (e) {
      setAdmissionPacket(null);
      setError(e instanceof Error ? e.message : 'Failed to load admission claim packet');
    } finally {
      setBusy(false);
    }
  }

  async function submitAdmissionPacket() {
    if (!claimForm.admissionId) return;
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<Row>(
        `/admissions/${encodeURIComponent(claimForm.admissionId)}/claim-packet/submit`,
        { method: 'POST', body: '{}' },
      );
      setAdmissionPacket(result ?? null);
      setNotice(`Admission claim packet ${statusLabel(String(result?.status ?? 'SUBMITTED'))}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to submit admission claim packet');
    } finally {
      setBusy(false);
    }
  }

  async function saveSchemeRule() {
    const result = await post(
      '/insurance/scheme-rules',
      {
        schemeCode: schemeRuleForm.schemeCode,
        stateCode: schemeRuleForm.stateCode.trim() || undefined,
        packageCode: schemeRuleForm.packageCode.trim() || undefined,
        rateCeilingInr: schemeRuleForm.rateCeilingInr.trim() ? Number(schemeRuleForm.rateCeilingInr) : undefined,
        effectiveFrom: schemeRuleForm.effectiveFrom || undefined,
        effectiveTo: schemeRuleForm.effectiveTo || undefined,
        notes: schemeRuleForm.notes.trim() || undefined,
      },
      'Scheme rule saved',
    );
    if (result) setSchemeRuleForm({ ...schemeRuleForm, packageCode: '', rateCeilingInr: '', notes: '' });
  }

  async function validateSchemePackage() {
    if (!packageValidateForm.packageCode) return;
    setBusy(true);
    setError(null);
    try {
      const query = new URLSearchParams({ packageCode: packageValidateForm.packageCode });
      if (packageValidateForm.schemeCode) query.set('schemeCode', packageValidateForm.schemeCode);
      if (packageValidateForm.stateCode.trim()) query.set('stateCode', packageValidateForm.stateCode.trim());
      if (packageValidateForm.amountInr.trim()) query.set('amountInr', packageValidateForm.amountInr.trim());
      const data = await apiFetch<Row>(`/insurance/scheme-rules/validate?${query.toString()}`);
      setPackageValidation(data);
    } catch (e) {
      setPackageValidation(null);
      setError(e instanceof Error ? e.message : 'Failed to validate scheme package');
    } finally {
      setBusy(false);
    }
  }

  async function submitPortal(path: string, body: Row, done: string) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<Row>(path, { method: 'POST', body: JSON.stringify(body) });
      setPortalResult(result);
      setNotice(`${done}: ${String(result.status ?? '')}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : done);
    } finally {
      setBusy(false);
    }
  }

  async function createDenialFollowUp() {
    if (!denialForm.id) return;
    const result = await post(
      `/insurance/denials/${encodeURIComponent(denialForm.id)}/follow-up`,
      {
        nextFollowUpDate: denialFollowUpForm.nextFollowUpDate || undefined,
        promisedAmountInr: denialFollowUpForm.promisedAmountInr.trim() ? Number(denialFollowUpForm.promisedAmountInr) : undefined,
        notes: denialFollowUpForm.notes.trim() || undefined,
      },
      'Denial collection follow-up created',
    );
    if (result) setDenialFollowUpForm({ nextFollowUpDate: '', promisedAmountInr: '', notes: '' });
  }

  const filteredPackages = useMemo(
    () => schemePackages.filter((row) => schemeFilter === 'ALL' || row.scheme === schemeFilter),
    [schemePackages, schemeFilter],
  );
  const selectedPackage = schemePackages.find((row) => row.code === packageCode) ?? null;
  const selectedPackagePrice = (() => {
    if (!selectedPackage) return null;
    const versions = asRows(selectedPackage.versions);
    return versions.length > 0 ? versions[0].priceInr : null;
  })();

  const policyLabel = (row: Row) => {
    const payerName = payers.find((p) => String(p.id) === String(row.payerId))?.name;
    return `${String(row.policyNumber ?? row.id)}${payerName ? ` — ${String(payerName)}` : ''}`;
  };
  const invoiceLabel = (row: Row) =>
    `${String(row.invoiceNumber ?? row.id)} — ${formatInr(row.totalInr as number | undefined)} (due ${formatInr(row.amountDueInr as number | undefined)}, ${statusLabel(String(row.status ?? ''))})`;
  const claimLabel = (row: Row) => `${String(row.claimNumber ?? 'Claim')} - ${statusLabel(String(row.status ?? ''))}`;
  const preauthLabel = (row: Row) => {
    const policy = policies.find((p) => String(p.id) === String(row.policyId));
    const base = policy ? policyLabel(policy) : 'Pre-authorisation';
    return `${base} - ${statusLabel(String(row.status ?? ''))} - ${formatInr(row.requestedAmount as number | undefined)}`;
  };

  const policyInvoices = useMemo(() => {
    const found = policies.find((p) => String(p.id) === claimForm.policyId);
    const patientId = found?.patientId ? String(found.patientId) : '';
    if (!patientId) return invoices;
    return invoices.filter((invoice) => String(invoice.patientId) === patientId);
  }, [invoices, policies, claimForm.policyId]);

  if (loading && payers.length === 0 && policies.length === 0 && claims.length === 0) {
    return (
      <div style={{ padding: 24 }}>
        <PageSkeleton />
      </div>
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Insurance')}
        description={t('Payers, policies, pre-authorisation decisions, claims, scheme packages and NHCX bundles.')}
        actions={
          <Button variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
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
      {worklist?.counts ? (
        <div style={{ marginTop: 8 }}>
          <StatusIndicator
            tone="information"
            label={`TPA desk worklist — preauth pending ${String((worklist.counts as Row).pendingPreauths ?? 0)}, claims to submit ${String((worklist.counts as Row).claimsToSubmit ?? 0)}, open denials ${String((worklist.counts as Row).openDenials ?? 0)}, AR due ${String((worklist.counts as Row).arFollowUpsDue ?? 0)}`}
          />
        </div>
      ) : null}

      <Stack gap={16}>
        {/* H3.4: the published scheme rates a desk quotes against. */}
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Scheme packages (PM-JAY / CGHS)</h2>
          <Stack direction="row" gap={8} align="flex-end" wrap>
            <div style={{ width: 160 }}>
              <Select label="Scheme" value={schemeFilter} onChange={(e) => { setSchemeFilter(e.target.value); setPackageCode(''); }}>
                <option value="ALL">All schemes</option>
                <option value="PMJAY">PM-JAY</option>
                <option value="CGHS">CGHS</option>
                <option value="STATE_SCHEME">State scheme</option>
                <option value="ESIC">ESIC</option>
              </Select>
            </div>
            <div style={{ width: 360 }}>
              <Select label="Package" value={packageCode} onChange={(e) => setPackageCode(e.target.value)}>
                <option value="">Select package</option>
                {filteredPackages.map((pkg) => (
                  <option key={String(pkg.code)} value={String(pkg.code)}>
                    {String(pkg.code)} — {String(pkg.name ?? '')} ({String(pkg.scheme ?? '')})
                  </option>
                ))}
              </Select>
            </div>
          </Stack>
          {selectedPackage ? (
            <div style={{ marginTop: 8 }}>
              <StatusIndicator
                tone="information"
                label={`${String(selectedPackage.code)} — ${String(selectedPackage.name ?? '')} (${String(selectedPackage.scheme ?? '')})${selectedPackagePrice != null ? ` — ${formatInr(selectedPackagePrice as number)}` : ''}`}
              />
            </div>
          ) : null}
          <div style={{ marginTop: 10 }}>
            <DataTable rows={withoutIds(filteredPackages)} empty="No scheme packages loaded." />
          </div>
          <div style={{ marginTop: 12 }}>
            <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Supported payer schemes (CGHS / PM-JAY / state)</h3>
            <DataTable rows={schemes} empty="No scheme catalogue loaded." />
          </div>
          <div style={{ marginTop: 14 }}>
            <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Package inclusions/exclusions &amp; state-wise ceiling validation</h3>
            <Stack direction="row" gap={8} align="flex-end" wrap>
              <div style={{ width: 150 }}>
                <Select label="Validate scheme code" value={packageValidateForm.schemeCode} onChange={(e) => setPackageValidateForm({ ...packageValidateForm, schemeCode: e.target.value })}>
                  <option value="PMJAY">PM-JAY</option>
                  <option value="CGHS">CGHS</option>
                  <option value="ESIC">ESIC</option>
                  <option value="STATE_SCHEME">State scheme</option>
                </Select>
              </div>
              <div style={{ width: 130 }}>
                <Input label="Validate state" value={packageValidateForm.stateCode} placeholder="MH / DL / KA" onChange={(e) => setPackageValidateForm({ ...packageValidateForm, stateCode: e.target.value })} />
              </div>
              <div style={{ width: 260 }}>
                <Select label="Validate package" value={packageValidateForm.packageCode} onChange={(e) => setPackageValidateForm({ ...packageValidateForm, packageCode: e.target.value })}>
                  <option value="">Select package</option>
                  {schemePackages.map((pkg) => (
                    <option key={String(pkg.code)} value={String(pkg.code)}>
                      {String(pkg.code)} — {String(pkg.name ?? '')}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 150 }}>
                <Input label="Validate amount (₹)" type="number" min={0} value={packageValidateForm.amountInr} onChange={(e) => setPackageValidateForm({ ...packageValidateForm, amountInr: e.target.value })} />
              </div>
              <Button variant="outline" loading={busy} disabled={!packageValidateForm.packageCode} onClick={() => void validateSchemePackage()}>
                Validate scheme package
              </Button>
            </Stack>
            {packageValidation ? (
              <div style={{ marginTop: 8 }}>
                <StatusIndicator
                  tone={packageValidation.valid ? 'success' : 'critical'}
                  label={`${String(packageValidation.packageCode ?? '')}: ${packageValidation.valid ? 'Valid' : `Invalid (${Array.isArray(packageValidation.issues) ? (packageValidation.issues as unknown[]).join(', ') : String(packageValidation.issues ?? '')})`}${packageValidation.rateCeilingInr != null ? ` — ceiling ${formatInr(Number(packageValidation.rateCeilingInr))}` : ''}`}
                />
                <DataTable rows={packageValidation} empty="No validation result." />
              </div>
            ) : null}
          </div>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Scheme rules (rate ceilings / state-wise variations)</h2>
          <DataTable rows={withoutIds(schemeRules)} empty="No scheme rules." />
          <Can anyOf="insurance:manage:scheme">
            <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 12 }}>
              <div style={{ width: 140 }}>
                <Select label="Rule scheme" value={schemeRuleForm.schemeCode} onChange={(e) => setSchemeRuleForm({ ...schemeRuleForm, schemeCode: e.target.value })}>
                  <option value="PMJAY">PM-JAY</option>
                  <option value="CGHS">CGHS</option>
                  <option value="ESIC">ESIC</option>
                  <option value="STATE_SCHEME">State scheme</option>
                  <option value="AYUSHMAN">Ayushman</option>
                </Select>
              </div>
              <div style={{ width: 110 }}>
                <Input label="Rule state code" value={schemeRuleForm.stateCode} placeholder="ALL / MH" onChange={(e) => setSchemeRuleForm({ ...schemeRuleForm, stateCode: e.target.value })} />
              </div>
              <div style={{ width: 220 }}>
                <Select label="Rule package" value={schemeRuleForm.packageCode} onChange={(e) => setSchemeRuleForm({ ...schemeRuleForm, packageCode: e.target.value })}>
                  <option value="">All packages</option>
                  {schemePackages.map((pkg) => (
                    <option key={String(pkg.code)} value={String(pkg.code)}>
                      {String(pkg.code)}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 150 }}>
                <Input label="Rule rate ceiling (₹)" type="number" min={0} value={schemeRuleForm.rateCeilingInr} onChange={(e) => setSchemeRuleForm({ ...schemeRuleForm, rateCeilingInr: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Input label="Rule effective from" type="date" value={schemeRuleForm.effectiveFrom} onChange={(e) => setSchemeRuleForm({ ...schemeRuleForm, effectiveFrom: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Input label="Rule effective to" type="date" value={schemeRuleForm.effectiveTo} onChange={(e) => setSchemeRuleForm({ ...schemeRuleForm, effectiveTo: e.target.value })} />
              </div>
              <Button variant="outline" loading={busy} onClick={() => void saveSchemeRule()}>
                Save scheme rule
              </Button>
            </Stack>
          </Can>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Government scheme portal submission readiness</h2>
          {portalStatus ? (
            <Stack gap={8}>
              <StatusIndicator
                tone="information"
                label={`Sandbox fallback: ${String(portalStatus.sandboxFallback ?? true)} — ${String(portalStatus.note ?? '')}`}
              />
              <DataTable rows={asRows(portalStatus.schemes)} empty="No scheme portal configuration." />
            </Stack>
          ) : (
            <span style={{ fontSize: 13 }}>Portal status not loaded.</span>
          )}
          <div style={{ marginTop: 10 }}>
            <DataTable rows={withoutIds(portalSubmissions)} empty="No portal submissions." />
            {portalResult ? (
              <StatusIndicator
                tone={String(portalResult.status ?? '').includes('FAILED') ? 'critical' : 'success'}
                label={`Portal ${String(portalResult.submissionType ?? '')} ${String(portalResult.status ?? '')} — ref ${String(portalResult.portalReference ?? '—')}`}
              />
            ) : null}
          </div>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Payers</h2>
          <DataTable rows={withoutIds(payers)} empty="No payers." />
          <Can anyOf="insurance:manage:claim">
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginTop: 12, flexWrap: 'wrap' }}>
              <div style={{ width: 120 }}>
                <Input label={t('Code')} value={payer.code} onChange={(e) => setPayer({ ...payer, code: e.target.value })} />
              </div>
              <div style={{ flex: 1, minWidth: 180 }}>
                <Input label={t('Name')} value={payer.name} onChange={(e) => setPayer({ ...payer, name: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Select label={t('Type')} value={payer.payerType} onChange={(e) => setPayer({ ...payer, payerType: e.target.value })}>
                  <option value="TPA">TPA</option>
                  <option value="CORPORATE">Corporate</option>
                  <option value="GOVERNMENT">Government</option>
                  <option value="PMJAY">PMJAY</option>
                  <option value="CGHS">CGHS</option>
                  <option value="STATE_SCHEME">State scheme</option>
                  <option value="ESIC">ESIC</option>
                  <option value="RAILWAY">Railway</option>
                  <option value="DEFENCE">Defence / ECHS</option>
                  <option value="AYUSHMAN">Ayushman / empanelled</option>
                  <option value="PRIVATE">Private insurer</option>
                </Select>
              </div>
              <div style={{ width: 140 }}>
                <Input label="Payer scheme code" value={payer.schemeCode} onChange={(e) => setPayer({ ...payer, schemeCode: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input label="Payer empanelment id" value={payer.empanelmentId} onChange={(e) => setPayer({ ...payer, empanelmentId: e.target.value })} />
              </div>
              <div style={{ width: 110 }}>
                <Input label="Payer state code" value={payer.stateCode} onChange={(e) => setPayer({ ...payer, stateCode: e.target.value })} />
              </div>
              <Button
                variant="outline"
                disabled={busy || !payer.code || !payer.name}
                onClick={async () => {
                  const created = await post(
                    '/insurance/payers',
                    {
                      ...payer,
                      schemeCode: payer.schemeCode.trim() || undefined,
                      empanelmentId: payer.empanelmentId.trim() || undefined,
                      stateCode: payer.stateCode.trim() || undefined,
                    },
                    'Payer added',
                  );
                  if (created) setPayer({ code: '', name: '', payerType: payer.payerType, schemeCode: '', empanelmentId: '', stateCode: '' });
                }}
              >
                Add payer
              </Button>
            </div>
          </Can>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Policies</h2>
          <DataTable rows={withoutIds(policies)} empty="No policies." />
          <Can anyOf="insurance:manage:claim">
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginTop: 12, flexWrap: 'wrap' }}>
              <div style={{ flex: 1, minWidth: 200 }}>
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
              <Button variant="outline" loading={busy} onClick={() => void searchPatients()}>
                Search patient
              </Button>
            </div>
            {patientResults.length > 0 ? (
              <Stack gap={4} style={{ marginTop: 8 }}>
                {patientResults.map((patient) => (
                  <button
                    key={patient.id}
                    type="button"
                    onClick={() => {
                      setSelectedPatient(patient);
                      setPatientResults([]);
                      setPatientQuery('');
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
            {selectedPatient ? (
              <div style={{ marginTop: 8 }}>
                <StatusIndicator tone="success" label={`Patient: ${fullName(selectedPatient)} (MRN ${selectedPatient.mrn ?? '—'})`} />
              </div>
            ) : null}
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginTop: 12, flexWrap: 'wrap' }}>
              <div style={{ width: 240 }}>
                <Select label="Payer" value={policy.payerId} onChange={(e) => setPolicy({ ...policy, payerId: e.target.value })}>
                  <option value="">Select payer</option>
                  {payers.map((p) => (
                    <option key={String(p.id)} value={String(p.id)}>
                      {String(p.code ?? '')} — {String(p.name ?? '')}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 160 }}>
                <Input label="Policy number" value={policy.policyNumber} onChange={(e) => setPolicy({ ...policy, policyNumber: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Input label="Valid from" type="date" value={policy.validFrom} onChange={(e) => setPolicy({ ...policy, validFrom: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Input label="Valid to" type="date" value={policy.validTo} onChange={(e) => setPolicy({ ...policy, validTo: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Input label="Cover limit (₹)" type="number" value={policy.coverageLimit} onChange={(e) => setPolicy({ ...policy, coverageLimit: e.target.value })} />
              </div>
              <Button
                variant="outline"
                disabled={
                  busy ||
                  !selectedPatient ||
                  !policy.payerId ||
                  !policy.policyNumber ||
                  !policy.validFrom ||
                  !(Number(policy.coverageLimit) > 0)
                }
                onClick={async () => {
                  if (!selectedPatient) return;
                  const created = await post(
                    '/insurance/policies',
                    {
                      patientId: selectedPatient.id,
                      payerId: policy.payerId,
                      policyNumber: policy.policyNumber,
                      validFrom: policy.validFrom,
                      validTo: policy.validTo || undefined,
                      coverageLimit: Number(policy.coverageLimit),
                    },
                    'Policy added',
                  );
                  if (created) setPolicy({ ...policy, policyNumber: '' });
                }}
              >
                Add policy
              </Button>
            </div>
          </Can>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Pre-authorisation')}</h2>
          <DataTable rows={withoutIds(preauth)} empty="No pre-authorisation requests." />
          <Can anyOf="insurance:manage:claim">
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginTop: 12, flexWrap: 'wrap' }}>
              <div style={{ width: 300 }}>
                <Select label="Preauth policy" value={preauthForm.policyId} onChange={(e) => setPreauthForm({ ...preauthForm, policyId: e.target.value })}>
                  <option value="">Select policy</option>
                  {policies.map((p) => (
                    <option key={String(p.id)} value={String(p.id)}>
                      {policyLabel(p)}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 260 }}>
                <Select label="Preauth admission" value={preauthForm.admissionId} onChange={(e) => setPreauthForm({ ...preauthForm, admissionId: e.target.value })}>
                  <option value="">No admission link</option>
                  {admissions
                    .filter((row) => {
                      const policyRow = policies.find((p) => String(p.id) === preauthForm.policyId);
                      return !policyRow || !row.patientId || String(row.patientId) === String(policyRow.patientId);
                    })
                    .map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {String(row.patientName ?? '')} — {statusLabel(String(row.admissionType ?? ''))} ({statusLabel(String(row.status ?? ''))}) {String(row.mrn ?? '')}
                      </option>
                    ))}
                </Select>
              </div>
              <div style={{ width: 160 }}>
                <Input label="Amount (₹)" type="number" value={preauthForm.requestedAmount} onChange={(e) => setPreauthForm({ ...preauthForm, requestedAmount: e.target.value })} />
              </div>
              <Button
                variant="outline"
                disabled={busy || !preauthForm.policyId || !(Number(preauthForm.requestedAmount) > 0)}
                onClick={() =>
                  void post(
                    '/insurance/preauth',
                    {
                      policyId: preauthForm.policyId,
                      admissionId: preauthForm.admissionId || undefined,
                      requestedAmount: Number(preauthForm.requestedAmount),
                    },
                    'Pre-authorisation requested',
                  )
                }
              >
                Request pre-authorisation
              </Button>
            </div>
            <div style={{ marginTop: 14 }}>
              <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Pre-authorisation decision</h3>
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                <div style={{ width: 300 }}>
                  <Select label={t('Pre-authorisation')} value={decisionForm.preauthId} onChange={(e) => setDecisionForm({ ...decisionForm, preauthId: e.target.value })}>
                    <option value="">Select request</option>
                    {preauth.map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {preauthLabel(row)}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 150 }}>
                  <Select label="Decision" value={decisionForm.status} onChange={(e) => setDecisionForm({ ...decisionForm, status: e.target.value })}>
                    <option value="APPROVED">{t('Approve')}</option>
                    <option value="REJECTED">Reject / deny</option>
                    <option value="QUERIED">{t('Query')}</option>
                  </Select>
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Approved amount (₹)" type="number" value={decisionForm.approvedAmount} onChange={(e) => setDecisionForm({ ...decisionForm, approvedAmount: e.target.value })} />
                </div>
                <div style={{ flex: 1, minWidth: 200 }}>
                  <Input label="Decision reason" value={decisionForm.reason} onChange={(e) => setDecisionForm({ ...decisionForm, reason: e.target.value })} />
                </div>
                <Button
                  loading={busy}
                  disabled={
                    !decisionForm.preauthId ||
                    ((decisionForm.status === 'REJECTED' || decisionForm.status === 'QUERIED') && !decisionForm.reason.trim())
                  }
                  onClick={() => void decidePreauth()}
                >
                  Record decision
                </Button>
                <Can anyOf="insurance:manage:scheme">
                  <Button
                    variant="outline"
                    loading={busy}
                    disabled={!decisionForm.preauthId}
                    onClick={() => void submitPortal(`/insurance/preauth/${encodeURIComponent(decisionForm.preauthId)}/portal-submit`, {}, 'Preauth submitted to scheme portal')}
                  >
                    Submit preauth to portal
                  </Button>
                </Can>
              </div>
            </div>
          </Can>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Claims</h2>
          <DataTable rows={withoutIds(claims)} empty="No claims." />
          <Can anyOf="insurance:manage:claim">
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginTop: 12, flexWrap: 'wrap' }}>
              <div style={{ width: 300 }}>
                <Select label="Claim policy" value={claimForm.policyId} onChange={(e) => void selectPolicyForClaims(e.target.value)}>
                  <option value="">Select policy</option>
                  {policies.map((p) => (
                    <option key={String(p.id)} value={String(p.id)}>
                      {policyLabel(p)}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 260 }}>
                <Select
                  label="Claim admission"
                  value={claimForm.admissionId}
                  onChange={(e) => {
                    setClaimForm({ ...claimForm, admissionId: e.target.value });
                    setAdmissionPacket(null);
                  }}
                >
                  <option value="">No admission link</option>
                  {admissions
                    .filter((row) => {
                      const policyRow = policies.find((p) => String(p.id) === claimForm.policyId);
                      return !policyRow || !row.patientId || String(row.patientId) === String(policyRow.patientId);
                    })
                    .map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {String(row.patientName ?? '')} — {statusLabel(String(row.admissionType ?? ''))} ({statusLabel(String(row.status ?? ''))})
                      </option>
                    ))}
                </Select>
              </div>
              <div style={{ width: 340 }}>
                <Select label={t('Invoice')} value={claimForm.invoiceId} onChange={(e) => setClaimForm({ ...claimForm, invoiceId: e.target.value })}>
                  <option value="">Select invoice</option>
                  {policyInvoices.map((invoice) => (
                    <option key={String(invoice.id)} value={String(invoice.id)}>
                      {invoiceLabel(invoice)}
                    </option>
                  ))}
                </Select>
              </div>
              {openEncounterId ? (
                <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                  <input
                    type="checkbox"
                    checked={claimForm.useEncounter}
                    onChange={(e) => setClaimForm({ ...claimForm, useEncounter: e.target.checked })}
                  />
                  Attach open encounter ICD codes
                </label>
              ) : null}
              <Button
                variant="outline"
                disabled={busy || !claimForm.policyId || !claimForm.invoiceId}
                onClick={() =>
                  void post(
                    '/claims/assemble',
                    {
                      policyId: claimForm.policyId,
                      invoiceId: claimForm.invoiceId,
                      admissionId: claimForm.admissionId || undefined,
                      encounterId: claimForm.useEncounter && openEncounterId ? openEncounterId : undefined,
                    },
                    'Claim assembled',
                  )
                }
              >
                Assemble claim
              </Button>
              <Button variant="outline" disabled={busy || !claimForm.policyId || !claimForm.invoiceId} onClick={() => void checkRisk()}>
                Check denial risk
              </Button>
              <Button variant="outline" disabled={busy || !claimForm.admissionId} onClick={() => void loadDischargePacket()}>
                Load discharge packet
              </Button>
              <Button variant="outline" disabled={busy || !claimForm.admissionId || !claimForm.policyId} onClick={() => void assembleAdmissionClaim()}>
                Assemble discharge claim
              </Button>
              <Button variant="outline" disabled={busy || !claimForm.admissionId} onClick={() => void loadAdmissionPacket()}>
                Load admission claim packet
              </Button>
              <Button
                disabled={
                  busy ||
                  !admissionPacket ||
                  ['SUBMITTED', 'SETTLED'].includes(String(admissionPacket.status ?? '').toUpperCase())
                }
                onClick={() => void submitAdmissionPacket()}
              >
                Submit admission claim packet
              </Button>
            </div>
          </Can>
          {admissionPacket ? (
            <div style={{ marginTop: 8 }}>
              <StatusIndicator
                tone={
                  ['SUBMITTED', 'SETTLED'].includes(String(admissionPacket.status ?? '').toUpperCase())
                    ? 'success'
                    : String(admissionPacket.status ?? '').toUpperCase() === 'DRAFT'
                      ? 'warning'
                      : 'information'
                }
                label={`Admission claim packet ${String(admissionPacket.packetNumber ?? '')} - ${statusLabel(String(admissionPacket.status ?? ''))}${
                  admissionPacket.submittedAt ? ` (submitted ${String(admissionPacket.submittedAt)})` : ''
                } - insurer ${formatInr(Number(admissionPacket.insurerShare ?? 0))}, patient ${formatInr(Number(admissionPacket.patientShare ?? 0))}`}
              />
              {String(admissionPacket.status ?? '').toUpperCase() === 'DRAFT' ? (
                <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                  Assemble the claim packet in Ward discharge before submitting.
                </span>
              ) : null}
            </div>
          ) : null}
          {dischargePacket ? (
            <div style={{ marginTop: 10 }}>
              <Stack direction="row" gap={8} align="center">
                <h3 style={{ margin: 0, fontSize: 14 }}>Discharge claim packet</h3>
                <Button
                  size="sm"
                  variant="outline"
                  onClick={() => downloadFile(`discharge-packet-${claimForm.admissionId}.json`, JSON.stringify(dischargePacket, null, 2), 'application/json')}
                >
                  Download discharge packet
                </Button>
              </Stack>
              <pre style={{ fontSize: 12, overflow: 'auto', maxHeight: 220, padding: 8, border: '1px solid var(--sq-border)', borderRadius: 8 }}>
                {JSON.stringify(dischargePacket, null, 2)}
              </pre>
            </div>
          ) : null}
          {risk ? (
            <div style={{ marginTop: 8 }}>
              <StatusIndicator
                tone={risk.band === 'high' ? 'critical' : risk.band === 'medium' ? 'warning' : 'success'}
                label={`Denial risk ${risk.score}/100 (${statusLabel(risk.band)})${risk.reasons.length ? `: ${risk.reasons.join('; ')}` : ''}`}
              />
            </div>
          ) : null}

          <div style={{ marginTop: 14 }}>
            <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Claim lifecycle</h3>
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
              <div style={{ width: 300 }}>
                <Select label="Claim" value={statusForm.claimId} onChange={(e) => { setStatusForm({ ...statusForm, claimId: e.target.value }); setBundle(null); }}>
                  <option value="">Select claim</option>
                  {claims.map((row) => (
                    <option key={String(row.id)} value={String(row.id)}>
                      {claimLabel(row)}
                    </option>
                  ))}
                </Select>
              </div>
              <Button variant="outline" disabled={!statusForm.claimId} loading={busy} onClick={() => void loadBundle()}>
                Load NHCX bundle
              </Button>
              <Can anyOf="insurance:manage:claim">
                <Button variant="outline" loading={busy} disabled={!statusForm.claimId} onClick={() => void submitClaim()}>
                  Submit claim
                </Button>
              </Can>
              <Can anyOf="insurance:manage:scheme">
                <Button
                  variant="outline"
                  loading={busy}
                  disabled={!statusForm.claimId}
                  onClick={() => void submitPortal(`/claims/${encodeURIComponent(statusForm.claimId)}/portal-submit`, {}, 'Claim submitted to scheme portal')}
                >
                  Submit claim to scheme portal
                </Button>
              </Can>
            </div>

            <Can anyOf="insurance:manage:claim">
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginTop: 10 }}>
                <div style={{ width: 160 }}>
                  <Select label="New status" value={statusForm.status} onChange={(e) => setStatusForm({ ...statusForm, status: e.target.value })}>
                    <option value="QUERIED">{t('Query')}</option>
                    <option value="APPROVED">Approved</option>
                    <option value="REJECTED">Rejected</option>
                    <option value="SETTLED">Settled</option>
                  </Select>
                </div>
                <div style={{ width: 160 }}>
                  <Input label={t('Note')} value={statusForm.note} onChange={(e) => setStatusForm({ ...statusForm, note: e.target.value })} />
                </div>
                {statusForm.status === 'REJECTED' ? (
                  <>
                    <div style={{ width: 140 }}>
                      <Input label="Denial code" value={statusForm.denialCode} onChange={(e) => setStatusForm({ ...statusForm, denialCode: e.target.value })} />
                    </div>
                    <div style={{ width: 220 }}>
                      <Input label="Denial reason" value={statusForm.denialReason} onChange={(e) => setStatusForm({ ...statusForm, denialReason: e.target.value })} />
                    </div>
                  </>
                ) : null}
                {statusForm.status === 'SETTLED' ? (
                  <div style={{ width: 160 }}>
                    <Input label="Settled amount (₹)" type="number" value={statusForm.settledAmount} onChange={(e) => setStatusForm({ ...statusForm, settledAmount: e.target.value })} />
                  </div>
                ) : null}
                <Button
                  loading={busy}
                  disabled={
                    !statusForm.claimId ||
                    (statusForm.status === 'REJECTED' && (!statusForm.denialCode.trim() || !statusForm.denialReason.trim()))
                  }
                  onClick={() => void recordClaimStatus()}
                >
                  Record claim status
                </Button>
              </div>
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginTop: 10 }}>
                <div style={{ flex: 1, minWidth: 240 }}>
                  <Input label="Appeal / rework note" value={appealNote} onChange={(e) => setAppealNote(e.target.value)} />
                </div>
                <Button variant="outline" loading={busy} disabled={!statusForm.claimId || !appealNote.trim()} onClick={() => void appealClaim()}>
                  Appeal / rework claim
                </Button>
              </div>
            </Can>
          </div>

          {bundle ? (
            <div style={{ marginTop: 12 }}>
              <Stack direction="row" gap={8} align="center">
                <h3 style={{ margin: 0, fontSize: 14 }}>NHCX bundle</h3>
                <Button
                  size="sm"
                  variant="outline"
                  onClick={() => downloadFile(`nhcx-claim-${statusForm.claimId}.json`, JSON.stringify(bundle, null, 2), 'application/json')}
                >
                  Download bundle JSON
                </Button>
              </Stack>
              <pre style={{ fontSize: 12, overflow: 'auto', padding: 8, border: '1px solid var(--sq-border)', borderRadius: 8 }}>
                {JSON.stringify(bundle, null, 2)}
              </pre>
            </div>
          ) : null}
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Claim scrubbing</h2>
          <DataTable rows={withoutIds(scrubWorklist)} empty="No claims to scrub." />
          <Can anyOf={['insurance:manage:rcm', 'insurance:manage:claim']}>
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginTop: 12, flexWrap: 'wrap' }}>
              <div style={{ width: 300 }}>
                <Select label="Scrub claim" value={scrubClaimId} onChange={(e) => setScrubClaimId(e.target.value)}>
                  <option value="">Select claim</option>
                  {claims.map((row) => (
                    <option key={String(row.id)} value={String(row.id)}>
                      {claimLabel(row)}
                    </option>
                  ))}
                </Select>
              </div>
              <Button loading={busy} disabled={!scrubClaimId} onClick={() => void runClaimScrub()}>
                Run claim scrub
              </Button>
            </div>
          </Can>
          {scrubResult ? (
            <div style={{ marginTop: 10 }}>
              <StatusIndicator
                tone={String(scrubResult.status ?? '') === 'FAILED' ? 'critical' : String(scrubResult.status ?? '') === 'WARN' ? 'warning' : 'success'}
                label={`Scrub ${String(scrubResult.status ?? '')} — score ${String(scrubResult.score ?? '')}/100`}
              />
              <DataTable rows={asRows(scrubResult.issues)} empty="No scrub issues." />
            </div>
          ) : null}
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Denial management worklist</h2>
          <DataTable rows={withoutIds(denialWorklist)} empty="No denials in the worklist." />
          <Can anyOf={['insurance:manage:rcm', 'insurance:manage:claim']}>
            <div style={{ marginTop: 12 }}>
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                <div style={{ width: 300 }}>
                  <Select label="Denial worklist item" value={denialForm.id} onChange={(e) => setDenialForm({ ...denialForm, id: e.target.value })}>
                    <option value="">Select denial</option>
                    {denialWorklist.map((row) => (
                      <option key={String(row.id)} value={String(row.id)}>
                        {String(row.claimNumber ?? '')} — {String(row.code ?? '')} ({String(row.status ?? '')})
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 240 }}>
                  <Select label="Denial assignee" value={denialForm.assignedTo} onChange={(e) => setDenialForm({ ...denialForm, assignedTo: e.target.value })}>
                    <option value="">Unassigned</option>
                    {deskStaff.map((staff) => (
                      <option key={String(staff.id)} value={String(staff.id)}>
                        {String(staff.displayName ?? staff.email ?? '')}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 140 }}>
                  <Select label="Denial priority" value={denialForm.priority} onChange={(e) => setDenialForm({ ...denialForm, priority: e.target.value })}>
                    <option value="LOW">Low</option>
                    <option value="MEDIUM">Medium</option>
                    <option value="HIGH">High</option>
                    <option value="CRITICAL">Critical</option>
                  </Select>
                </div>
                <div style={{ width: 160 }}>
                  <Input label="Denial due date" type="date" value={denialForm.dueDate} onChange={(e) => setDenialForm({ ...denialForm, dueDate: e.target.value })} />
                </div>
                <div style={{ width: 200 }}>
                  <Input label="Denial notes" value={denialForm.notes} onChange={(e) => setDenialForm({ ...denialForm, notes: e.target.value })} />
                </div>
                <Button variant="outline" loading={busy} disabled={!denialForm.id} onClick={() => void assignDenial()}>
                  Assign denial
                </Button>
              </div>
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginTop: 10 }}>
                <div style={{ flex: 1, minWidth: 240 }}>
                  <Input label="Denial resolution note" value={denialForm.resolutionNote} onChange={(e) => setDenialForm({ ...denialForm, resolutionNote: e.target.value })} />
                </div>
                <Button loading={busy} disabled={!denialForm.id || !denialForm.resolutionNote.trim()} onClick={() => void resolveDenial()}>
                  Resolve denial
                </Button>
              </div>
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginTop: 10 }}>
                <div style={{ width: 170 }}>
                  <Input label="Denial follow-up next date" type="date" value={denialFollowUpForm.nextFollowUpDate} onChange={(e) => setDenialFollowUpForm({ ...denialFollowUpForm, nextFollowUpDate: e.target.value })} />
                </div>
                <div style={{ width: 170 }}>
                  <Input label="Denial follow-up promised (₹)" type="number" min={0} value={denialFollowUpForm.promisedAmountInr} onChange={(e) => setDenialFollowUpForm({ ...denialFollowUpForm, promisedAmountInr: e.target.value })} />
                </div>
                <div style={{ flex: 1, minWidth: 220 }}>
                  <Input label="Denial follow-up notes" value={denialFollowUpForm.notes} onChange={(e) => setDenialFollowUpForm({ ...denialFollowUpForm, notes: e.target.value })} />
                </div>
                <Button variant="outline" loading={busy} disabled={!denialForm.id} onClick={() => void createDenialFollowUp()}>
                  Create denial follow-up
                </Button>
              </div>
            </div>
          </Can>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>AR follow-up</h2>
          <DataTable rows={withoutIds(arFollowUps)} empty="No AR follow-ups." />
          <Can anyOf={['insurance:manage:rcm', 'insurance:manage:claim']}>
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginTop: 12 }}>
              <div style={{ width: 280 }}>
                <Select label="AR follow-up claim" value={arForm.claimId} onChange={(e) => setArForm({ ...arForm, claimId: e.target.value })}>
                  <option value="">Select claim</option>
                  {claims.map((row) => (
                    <option key={String(row.id)} value={String(row.id)}>
                      {claimLabel(row)}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 160 }}>
                <Input label="AR next follow-up date" type="date" value={arForm.nextFollowUpDate} onChange={(e) => setArForm({ ...arForm, nextFollowUpDate: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input label="AR promised amount (₹)" type="number" min={0} value={arForm.promisedAmountInr} onChange={(e) => setArForm({ ...arForm, promisedAmountInr: e.target.value })} />
              </div>
              <div style={{ flex: 1, minWidth: 200 }}>
                <Input label="AR notes" value={arForm.notes} onChange={(e) => setArForm({ ...arForm, notes: e.target.value })} />
              </div>
              <Button variant="outline" loading={busy} disabled={!arForm.claimId} onClick={() => void createArFollowUp()}>
                Create AR follow-up
              </Button>
            </div>
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginTop: 10 }}>
              <div style={{ width: 280 }}>
                <Select label="AR follow-up item" value={arActivityForm.id} onChange={(e) => setArActivityForm({ ...arActivityForm, id: e.target.value })}>
                  <option value="">Select follow-up</option>
                  {arFollowUps.map((row) => (
                    <option key={String(row.id)} value={String(row.id)}>
                      {String(row.status ?? '')} — next {String(row.nextFollowUpDate ?? '—')}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 150 }}>
                <Select label="AR activity status" value={arActivityForm.status} onChange={(e) => setArActivityForm({ ...arActivityForm, status: e.target.value })}>
                  <option value="OPEN">Open</option>
                  <option value="CONTACTED">Contacted</option>
                  <option value="PROMISED">Promised</option>
                  <option value="ESCALATED">Escalated</option>
                  <option value="CLOSED">Closed</option>
                </Select>
              </div>
              <div style={{ width: 180 }}>
                <Input label="AR activity note" value={arActivityForm.note} onChange={(e) => setArActivityForm({ ...arActivityForm, note: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input label="AR activity next date" type="date" value={arActivityForm.nextFollowUpDate} onChange={(e) => setArActivityForm({ ...arActivityForm, nextFollowUpDate: e.target.value })} />
              </div>
              <Button variant="outline" loading={busy} disabled={!arActivityForm.id} onClick={() => void recordArActivity()}>
                Record AR activity
              </Button>
            </div>
          </Can>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Remittance / EOB posting</h2>
          <DataTable rows={withoutIds(remittances)} empty="No remittance batches." />
          <div style={{ marginTop: 10 }}>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Batch</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Paid</TableHead>
                  <TableHead>Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {remittances.length === 0 ? (
                  <TableRow>
                    <TableCell>No remittance batches.</TableCell>
                  </TableRow>
                ) : (
                  remittances.map((row) => (
                    <TableRow key={String(row.id)}>
                      <TableCell>{String(row.batchNumber ?? '')}</TableCell>
                      <TableCell>{String(row.status ?? '')}</TableCell>
                      <TableCell>{formatInr(Number(row.totalPaidInr ?? 0))}</TableCell>
                      <TableCell>
                        {row.status !== 'POSTED' ? (
                          <Can anyOf={['insurance:manage:rcm', 'insurance:manage:claim']}>
                            <Button size="sm" variant="outline" loading={busy} onClick={() => void postRemittance(String(row.id))}>
                              Post remittance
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
          <Can anyOf={['insurance:manage:rcm', 'insurance:manage:claim']}>
            <div style={{ marginTop: 12 }}>
              <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Create remittance batch</h3>
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                <div style={{ width: 220 }}>
                  <Select label="Remit payer" value={remitForm.payerId} onChange={(e) => setRemitForm({ ...remitForm, payerId: e.target.value })}>
                    <option value="">Select payer</option>
                    {payers.map((p) => (
                      <option key={String(p.id)} value={String(p.id)}>
                        {String(p.code ?? '')} — {String(p.name ?? '')}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 160 }}>
                  <Input label="Remit batch number" value={remitForm.batchNumber} onChange={(e) => setRemitForm({ ...remitForm, batchNumber: e.target.value })} />
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Remit date" type="date" value={remitForm.remittanceDate} onChange={(e) => setRemitForm({ ...remitForm, remittanceDate: e.target.value })} />
                </div>
                <div style={{ width: 180 }}>
                  <Input label="Remit source reference" value={remitForm.sourceReference} onChange={(e) => setRemitForm({ ...remitForm, sourceReference: e.target.value })} />
                </div>
              </div>
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginTop: 10 }}>
                <div style={{ width: 150 }}>
                  <Input label="EOB claim number" value={remitLineForm.claimNumber} onChange={(e) => setRemitLineForm({ ...remitLineForm, claimNumber: e.target.value })} />
                </div>
                <div style={{ width: 120 }}>
                  <Input label="EOB billed (₹)" type="number" min={0} value={remitLineForm.billedAmountInr} onChange={(e) => setRemitLineForm({ ...remitLineForm, billedAmountInr: e.target.value })} />
                </div>
                <div style={{ width: 120 }}>
                  <Input label="EOB allowed (₹)" type="number" min={0} value={remitLineForm.allowedAmountInr} onChange={(e) => setRemitLineForm({ ...remitLineForm, allowedAmountInr: e.target.value })} />
                </div>
                <div style={{ width: 120 }}>
                  <Input label="EOB paid (₹)" type="number" min={0} value={remitLineForm.paidAmountInr} onChange={(e) => setRemitLineForm({ ...remitLineForm, paidAmountInr: e.target.value })} />
                </div>
                <div style={{ width: 120 }}>
                  <Input label="EOB patient share (₹)" type="number" min={0} value={remitLineForm.patientResponsibilityInr} onChange={(e) => setRemitLineForm({ ...remitLineForm, patientResponsibilityInr: e.target.value })} />
                </div>
                <div style={{ width: 120 }}>
                  <Input label="EOB denial code" value={remitLineForm.denialCode} onChange={(e) => setRemitLineForm({ ...remitLineForm, denialCode: e.target.value })} />
                </div>
                <div style={{ width: 170 }}>
                  <Input label="EOB denial reason" value={remitLineForm.denialReason} onChange={(e) => setRemitLineForm({ ...remitLineForm, denialReason: e.target.value })} />
                </div>
                <Button variant="outline" disabled={!remitLineForm.claimNumber.trim()} onClick={addRemitLine}>
                  Add EOB line
                </Button>
              </div>
              {remitLines.length > 0 ? (
                <div style={{ marginTop: 8 }}>
                  <DataTable rows={remitLines} empty="No EOB lines." />
                  <div style={{ marginTop: 8 }}>
                    <Button loading={busy} onClick={() => void createRemittance()}>
                      Create remittance batch
                    </Button>
                  </div>
                </div>
              ) : null}
            </div>
          </Can>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Settlement reconciliation</h2>
          <DataTable rows={withoutIds(settlementRecons)} empty="No settlement reconciliations." />
          <Can anyOf={['insurance:manage:rcm', 'insurance:manage:claim']}>
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginTop: 12 }}>
              <div style={{ width: 220 }}>
                <Select label="Settle payer" value={settleForm.payerId} onChange={(e) => setSettleForm({ ...settleForm, payerId: e.target.value })}>
                  <option value="">All payers</option>
                  {payers.map((p) => (
                    <option key={String(p.id)} value={String(p.id)}>
                      {String(p.code ?? '')} — {String(p.name ?? '')}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 150 }}>
                <Input label="Settle period start" type="date" value={settleForm.periodStart} onChange={(e) => setSettleForm({ ...settleForm, periodStart: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Input label="Settle period end" type="date" value={settleForm.periodEnd} onChange={(e) => setSettleForm({ ...settleForm, periodEnd: e.target.value })} />
              </div>
              <div style={{ flex: 1, minWidth: 180 }}>
                <Input label="Settle notes" value={settleForm.notes} onChange={(e) => setSettleForm({ ...settleForm, notes: e.target.value })} />
              </div>
              <Button loading={busy} onClick={() => void reconcileSettlements()}>
                Run settlement reconciliation
              </Button>
            </div>
          </Can>
        </ContentPanel>
      </Stack>
    </div>
  );
}
