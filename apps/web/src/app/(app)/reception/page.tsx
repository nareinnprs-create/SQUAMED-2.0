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
  Toggle,
  type BadgeVariant,
  t,
} from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { useApi } from '@/lib/use-api';
import { useShellStore } from '@/lib/shell-store';
import { Can } from '@/components/can';
import { statusLabel } from '@/lib/labels';
import { formatInr, formatIndianDateTime } from '@/lib/format-inr';
import { FrontOfficeDepth } from './front-office-depth';
import { CasePaperModal, FeeRulesPanel, OpdCounterWorkspace } from './opd-counter-workspace';
import { ExternalReferralPanel } from './external-referral-panel';
import { PrintableDocumentModal, type PrintableDocumentView } from './printable-document';

interface Visit {
  id: string | null;
  hospitalId: string | null;
  patientId: string;
  appointmentId: string | null;
  visitNumber: string;
  visitType: string;
  departmentId: string | null;
  doctorId: string | null;
  specialtyId: string | null;
  reason: string | null;
  priority: string;
  source: string;
  status: string;
  insuranceVerification: string | null;
  insuranceVerifiedAt: string | null;
  registrationStartedAt: string;
  registeredAt: string | null;
  createdAt: string | null;
  patientName?: string | null;
}

interface AdmissionRequestRow {
  id: string;
  patientId: string;
  reason: string | null;
  priority: string;
  status: string;
  createdAt: string | null;
}

interface QueueEntryView {
  id: string | null;
  queueType: string;
  tokenNumber: string;
  patientId: string;
  patientName: string | null;
  priority: string;
  status: string;
  visitId: string | null;
  appointmentId: string | null;
}

interface VisitCreateResult {
  visit: Visit;
  queueEntry: QueueEntryView | null;
}

interface VisitPass {
  id: string | null;
  visitId: string;
  passNumber: string;
  visitorName: string;
  relation: string;
  phone: string | null;
  status: string;
  issuedAt: string;
}

interface ConsultReceipt {
  id: string | null;
  visitId: string;
  receiptNumber: string;
  amountInr: number;
  mode: string;
  status: string;
  issuedAt: string;
}

interface PatientSummary {
  id: string | null;
  mrn: string | null;
  hospitalId: string | null;
  firstName: string | null;
  middleName: string | null;
  lastName: string | null;
  preferredName: string | null;
  displayName?: string | null;
  dateOfBirth: string | null;
  gender: string | null;
  phone: string | null;
  email: string | null;
  qid: string | null;
  recordsStatus: string | null;
}

interface SelectedPatient {
  id: string;
  label: string;
  mrn?: string | null;
  dateOfBirth?: string | null;
  gender?: string | null;
  age?: number | null;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

function patientDisplayName(p: PatientSummary): string {
  if (p.displayName) return p.displayName;
  if (p.preferredName) return p.preferredName;
  const fullName = [p.firstName, p.lastName].filter((part): part is string => Boolean(part)).join(' ');
  return fullName || p.mrn || p.qid || 'Unnamed patient';
}

function shortId(id: string): string {
  return id.length > 8 ? id.slice(0, 8) : id;
}

function formatDateTime(iso: string | null): string {
  if (!iso) return '-';
  const d = new Date(iso);
  return Number.isNaN(d.getTime()) ? '-' : formatIndianDateTime(d);
}

function statusVariant(status: string): BadgeVariant {
  switch (status) {
    case 'registered':
      return 'information';
    case 'checked-in':
      return 'success';
    case 'completed':
      return 'neutral';
    case 'cancelled':
      return 'critical';
    default:
      return 'neutral';
  }
}

interface PatientPickerProps {
  apiFetch: ApiFetch;
  value: SelectedPatient | null;
  onSelect: (patient: SelectedPatient) => void;
}

function PatientPicker({ apiFetch, value, onSelect }: PatientPickerProps) {
  const [query, setQuery] = useState('');
  const [results, setResults] = useState<PatientSummary[]>([]);
  const [searched, setSearched] = useState(false);
  const [searching, setSearching] = useState(false);
  const [searchError, setSearchError] = useState<string | null>(null);

  async function runSearch() {
    const q = query.trim();
    if (!q) return;
    setSearching(true);
    setSearchError(null);
    try {
      const data = await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(q)}`);
      setResults(data ?? []);
      setSearched(true);
    } catch (e) {
      setSearchError(e instanceof Error ? e.message : 'Patient search failed');
      setResults([]);
      setSearched(true);
    } finally {
      setSearching(false);
    }
  }

  return (
    <Stack gap={8}>
      <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
        <Input
          label={value ? 'Change patient' : 'Patient search'}
          placeholder={t('Search by name or MRN')}
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === 'Enter') void runSearch();
          }}
        />
        <Button variant="outline" size="sm" loading={searching} onClick={() => void runSearch()}>
          {t('Search')}
        </Button>
      </div>
      {value ? <StatusIndicator tone="success" label={`Selected: ${value.label}`} /> : null}
      {searchError ? <StatusIndicator tone="critical" label={searchError} /> : null}
      {searched && results.length === 0 ? (
        <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{t('No patients found.')}</span>
      ) : null}
      {results.length > 0 ? (
        <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, maxHeight: 180, overflowY: 'auto' }}>
          {results.map((p) => {
            const id = p.id;
            if (!id) return null;
            return (
              <button
                key={id}
                type="button"
                onClick={() =>
                  onSelect({
                    id,
                    label: patientDisplayName(p),
                    mrn: p.mrn,
                    dateOfBirth: p.dateOfBirth,
                    gender: p.gender,
                    age: p.dateOfBirth ? Math.max(0, new Date().getFullYear() - new Date(p.dateOfBirth).getFullYear()) : null,
                  })
                }
                style={{
                  display: 'block',
                  width: '100%',
                  padding: '8px 12px',
                  textAlign: 'left',
                  border: 'none',
                  borderBottom: '1px solid var(--sq-border)',
                  background: 'transparent',
                  color: 'var(--sq-fg)',
                  fontSize: 13,
                  cursor: 'pointer',
                  fontFamily: 'inherit',
                }}
              >
                {patientDisplayName(p)}
                {p.mrn ? <span style={{ color: 'var(--sq-fg-muted)' }}> &middot; {p.mrn}</span> : null}
              </button>
            );
          })}
        </div>
      ) : null}
    </Stack>
  );
}

interface VisitForm {
  visitType: string;
  doctorId: string;
  priority: string;
  reason: string;
  addToQueue: boolean;
  queueType: string;
}

const initialForm: VisitForm = {
  visitType: 'outpatient',
  doctorId: '',
  priority: 'routine',
  reason: '',
  addToQueue: true,
  queueType: 'registration',
};

export default function ReceptionPage() {
  const { apiFetch, isReady } = useApi();
  const setPatientContext = useShellStore((state) => state.setPatient);
  const setVisitContext = useShellStore((state) => state.setVisit);
  const [visits, setVisits] = useState<Visit[]>([]);
  const [statusFilter, setStatusFilter] = useState('all');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [modalOpen, setModalOpen] = useState(false);
  const [selectedPatient, setSelectedPatient] = useState<SelectedPatient | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [form, setForm] = useState<VisitForm>(initialForm);
  const [issuedToken, setIssuedToken] = useState<QueueEntryView | null>(null);
  const [doctors, setDoctors] = useState<Array<{ id: string; name: string }>>([]);

  // 01.03 workspace: patient calling rides the 01.02 queue endpoints.
  const [callingQueue, setCallingQueue] = useState('consult');
  const [callingNext, setCallingNext] = useState(false);
  const [callingMessage, setCallingMessage] = useState<string | null>(null);

  // 01.03 workspace: cancel with reason.
  const [cancelTarget, setCancelTarget] = useState<Visit | null>(null);
  const [cancelReason, setCancelReason] = useState('');
  const [cancelSubmitting, setCancelSubmitting] = useState(false);

  // 01.03 workspace: visitor/attendant passes per visit.
  const [passTarget, setPassTarget] = useState<Visit | null>(null);
  const [passes, setPasses] = useState<VisitPass[]>([]);
  const [passForm, setPassForm] = useState({ visitorName: '', relation: 'attendant', phone: '' });
  const [passSubmitting, setPassSubmitting] = useState(false);

  // 01.03 workspace: consult-fee receipts per visit.
  const [receiptTarget, setReceiptTarget] = useState<Visit | null>(null);
  const [receipts, setReceipts] = useState<ConsultReceipt[]>([]);
  const [receiptForm, setReceiptForm] = useState({ amount: '', mode: 'cash' });
  const [receiptSubmitting, setReceiptSubmitting] = useState(false);

  // Admission requests raised by doctors: reception allocates the bed and completes them.
  const [admissionRequests, setAdmissionRequests] = useState<AdmissionRequestRow[]>([]);
  const [admissionBusy, setAdmissionBusy] = useState<string | null>(null);
  const [admissionMessage, setAdmissionMessage] = useState<string | null>(null);

  // V266 Indian OPD counter: printable documents and case paper per visit.
  const [printDoc, setPrintDoc] = useState<PrintableDocumentView | null>(null);
  const [printBusy, setPrintBusy] = useState<string | null>(null);
  const [casePaperVisit, setCasePaperVisit] = useState<Visit | null>(null);

  async function printVisitDoc(visit: Visit, type: string) {
    if (!visit.id) return;
    setPrintBusy(`${visit.id}:${type}`);
    setError(null);
    try {
      const doc = await apiFetch<PrintableDocumentView>(`/reception/visits/${visit.id}/print/${type}`);
      setPrintDoc(doc);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load printable document');
    } finally {
      setPrintBusy(null);
    }
  }

  const loadAdmissionRequests = useCallback(async () => {
    try {
      const rows = await apiFetch<AdmissionRequestRow[]>('/admissions/requests?status=requested');
      setAdmissionRequests(rows ?? []);
    } catch {
      setAdmissionRequests([]);
    }
  }, [apiFetch]);

  async function completeAdmission(row: AdmissionRequestRow) {
    setAdmissionBusy(row.id);
    setAdmissionMessage(null);
    try {
      await apiFetch(`/admissions/requests/${row.id}/complete`, {
        method: 'POST',
        body: JSON.stringify({ admissionType: 'elective' }),
      });
      setAdmissionMessage('Admission completed - a bed was allocated.');
      await loadAdmissionRequests();
    } catch (e) {
      setAdmissionMessage(e instanceof Error ? e.message : 'Failed to complete the admission');
    } finally {
      setAdmissionBusy(null);
    }
  }

  async function cancelAdmission(row: AdmissionRequestRow) {
    setAdmissionBusy(row.id);
    setAdmissionMessage(null);
    try {
      await apiFetch(`/admissions/requests/${row.id}/cancel`, { method: 'POST', body: '{}' });
      setAdmissionMessage('Request cancelled.');
      await loadAdmissionRequests();
    } catch (e) {
      setAdmissionMessage(e instanceof Error ? e.message : 'Failed to cancel the request');
    } finally {
      setAdmissionBusy(null);
    }
  }

  const loadVisits = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const query = statusFilter === 'all' ? '' : `?status=${encodeURIComponent(statusFilter)}`;
      const data = await apiFetch<Visit[]>(`/reception/visits${query}`);
      setVisits(data ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load visits');
    } finally {
      setLoading(false);
    }
  }, [apiFetch, statusFilter]);

  useEffect(() => {
    if (isReady) void loadVisits();
  }, [isReady, loadVisits]);

  // Doctor-wise tokens: the form needs a pickable list of the hospital's doctors.
  useEffect(() => {
    if (!isReady) return;
    void apiFetch<Array<{ id: string; name: string }>>('/queue/doctors')
      .then((list) => setDoctors(Array.isArray(list) ? list : []))
      .catch((e: Error) => {
        setDoctors([]);
        setError(e.message || 'Failed to load doctors');
      });
  }, [apiFetch, isReady]);

  useEffect(() => {
    if (isReady) void loadAdmissionRequests();
  }, [isReady, loadAdmissionRequests]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['queue', 'patient', 'emergency', 'appointment'], loadAdmissionRequests);

  function openModal() {
    setForm(initialForm);
    setSelectedPatient(null);
    setIssuedToken(null);
    setError(null);
    setModalOpen(true);
  }

  function closeModal() {
    setModalOpen(false);
  }

  async function registerVisit() {
    if (!selectedPatient) {
      setError('Select a patient');
      return;
    }
    setSubmitting(true);
    setError(null);
    try {
      const result = await apiFetch<VisitCreateResult>('/reception/visits', {
        method: 'POST',
        body: JSON.stringify({
          patientId: selectedPatient.id,
          visitType: form.visitType,
          doctorId: form.doctorId || undefined,
          priority: form.priority,
          reason: form.reason,
          addToQueue: form.addToQueue,
          queueType: form.addToQueue ? form.queueType : undefined,
        }),
      });
      if (result?.queueEntry) setIssuedToken(result.queueEntry);
      // H1.2: the visit follows the patient into every downstream flow.
      if (result?.visit?.id) {
        setPatientContext({
          id: selectedPatient.id,
          name: selectedPatient.label,
          mrn: selectedPatient.mrn ?? '',
          dateOfBirth: selectedPatient.dateOfBirth ?? undefined,
          gender: selectedPatient.gender ?? undefined,
          age: selectedPatient.age ?? undefined,
        });
        setVisitContext({
          id: result.visit.id,
          visitNumber: result.visit.visitNumber,
          visitType: result.visit.visitType,
          status: result.visit.status,
          doctorId: result.visit.doctorId,
        });
      }
      await loadVisits();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to register visit');
    } finally {
      setSubmitting(false);
    }
  }

  async function patchVisit(visit: Visit, action: 'check-in' | 'complete') {
    if (!visit.id) return;
    setError(null);
    try {
      await apiFetch<Visit>(`/reception/visits/${visit.id}/${action}`, { method: 'PATCH' });
      await loadVisits();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update visit');
    }
  }

  async function cancelSelectedVisit() {
    if (!cancelTarget?.id) return;
    setCancelSubmitting(true);
    setError(null);
    try {
      await apiFetch<Visit>(`/reception/visits/${cancelTarget.id}/cancel`, {
        method: 'PATCH',
        body: JSON.stringify({ reason: cancelReason.trim() || undefined }),
      });
      setCancelTarget(null);
      setCancelReason('');
      await loadVisits();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to cancel visit');
    } finally {
      setCancelSubmitting(false);
    }
  }

  async function loadPasses(visit: Visit) {
    if (!visit.id) return;
    try {
      const data = await apiFetch<VisitPass[]>(`/reception/visits/${visit.id}/passes`);
      setPasses(data ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load passes');
    }
  }

  function openPasses(visit: Visit) {
    setError(null);
    setPassForm({ visitorName: '', relation: 'attendant', phone: '' });
    setPasses([]);
    setPassTarget(visit);
    void loadPasses(visit);
  }

  async function issuePass() {
    if (!passTarget?.id || !passForm.visitorName.trim()) {
      setError('Visitor name is required');
      return;
    }
    setPassSubmitting(true);
    setError(null);
    try {
      await apiFetch<VisitPass>(`/reception/visits/${passTarget.id}/passes`, {
        method: 'POST',
        body: JSON.stringify({
          visitorName: passForm.visitorName.trim(),
          relation: passForm.relation,
          phone: passForm.phone.trim() || undefined,
        }),
      });
      setPassForm({ visitorName: '', relation: 'attendant', phone: '' });
      if (passTarget) await loadPasses(passTarget);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to issue pass');
    } finally {
      setPassSubmitting(false);
    }
  }

  async function returnPass(pass: VisitPass) {
    if (!pass.id) return;
    setError(null);
    try {
      await apiFetch<VisitPass>(`/reception/passes/${pass.id}/return`, { method: 'PATCH' });
      if (passTarget) await loadPasses(passTarget);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to return pass');
    }
  }

  async function loadReceipts(visit: Visit) {
    if (!visit.id) return;
    try {
      const data = await apiFetch<ConsultReceipt[]>(`/reception/visits/${visit.id}/receipts`);
      setReceipts(data ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load receipts');
    }
  }

  function openReceipts(visit: Visit) {
    setError(null);
    setReceiptForm({ amount: '', mode: 'cash' });
    setReceipts([]);
    setReceiptTarget(visit);
    void loadReceipts(visit);
  }

  async function issueReceipt() {
    if (!receiptTarget?.id || !receiptForm.amount.trim()) {
      setError('Amount is required');
      return;
    }
    setReceiptSubmitting(true);
    setError(null);
    try {
      await apiFetch<ConsultReceipt>(`/reception/visits/${receiptTarget.id}/receipts`, {
        method: 'POST',
        body: JSON.stringify({ amountInr: Number(receiptForm.amount), mode: receiptForm.mode }),
      });
      setReceiptForm({ amount: '', mode: 'cash' });
      if (receiptTarget) await loadReceipts(receiptTarget);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to issue receipt');
    } finally {
      setReceiptSubmitting(false);
    }
  }

  async function voidReceipt(receipt: ConsultReceipt) {
    if (!receipt.id) return;
    setError(null);
    try {
      await apiFetch<ConsultReceipt>(`/reception/receipts/${receipt.id}/void`, { method: 'PATCH' });
      if (receiptTarget) await loadReceipts(receiptTarget);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to void receipt');
    }
  }

  async function callNextPatient() {
    setCallingNext(true);
    setCallingMessage(null);
    try {
      const entry = await apiFetch<QueueEntryView>('/queue/entries/call-next', {
        method: 'POST',
        body: JSON.stringify({ queueType: callingQueue }),
      });
      setCallingMessage(`Called ${entry.tokenNumber}${entry.patientName ? ` — ${entry.patientName}` : ''}`);
    } catch (e) {
      const text = e instanceof Error ? e.message : 'Failed to call next';
      setCallingMessage(text.includes('QUEUE_EMPTY') ? 'Queue empty' : text);
    } finally {
      setCallingNext(false);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Reception & Triage')}
        description={t('Register walk-in patients and manage today\'s visit queue.')}
        actions={
          <Can anyOf="reception:write:visit">
            <Button onClick={openModal}>{t('Register walk-in')}</Button>
          </Can>
        }
      />

      {error ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <StatusIndicator tone="critical" label={error} />
          <Button size="sm" variant="outline" onClick={() => void loadVisits()}>
            {t('Retry')}
          </Button>
        </div>
      ) : null}

      <Stack gap={16}>
        <Can anyOf="reception:read:visit">
          <OpdCounterWorkspace apiFetch={apiFetch} onCreated={() => void loadVisits()} />
        </Can>
        <Can anyOf="reception:read:fee">
          <FeeRulesPanel apiFetch={apiFetch} />
        </Can>
        <Can anyOf="reception:read:referral">
          <ExternalReferralPanel apiFetch={apiFetch} />
        </Can>
        <Can anyOf={['frontoffice:read:frontoffice', 'abdm:read:abdm', 'qms:read:qms']}>
          <FrontOfficeDepth apiFetch={apiFetch} />
        </Can>

        {admissionRequests.length > 0 ? (
          <ContentPanel>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>{t('Admission requests')}</h2>
              {admissionMessage ? <StatusIndicator tone="information" label={admissionMessage} /> : null}
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Reason')}</TableHead>
                  <TableHead>{t('Priority')}</TableHead>
                  <TableHead>{t('Requested')}</TableHead>
                  <TableHead />
                </TableRow>
              </TableHeader>
              <TableBody>
                {admissionRequests.map((row) => (
                  <TableRow key={row.id}>
                    <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                    <TableCell>{row.reason ?? '—'}</TableCell>
                    <TableCell>{statusLabel(row.priority)}</TableCell>
                    <TableCell>{row.createdAt ? formatIndianDateTime(row.createdAt) : '—'}</TableCell>
                    <TableCell>
                      <Can anyOf="ipd:write:admission">
                        <div style={{ display: 'flex', gap: 8 }}>
                          <Button size="sm" loading={admissionBusy === row.id} onClick={() => void completeAdmission(row)}>
                            {t('Admit')}
                          </Button>
                          <Button size="sm" variant="outline" disabled={admissionBusy === row.id} onClick={() => void cancelAdmission(row)}>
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

        {/* 01.03: patient calling from the workspace - rides the 01.02 queue endpoints. */}
        <ContentPanel>
          <div style={{ display: 'flex', alignItems: 'flex-end', gap: 12, marginBottom: 12 }}>
            <div style={{ width: 200 }}>
              <Select label={t('Queue')} value={callingQueue} onChange={(e) => setCallingQueue(e.target.value)}>
                <option value="registration">{t('Registration')}</option>
                <option value="pharmacy">{t('Pharmacy')}</option>
                <option value="billing">{t('Billing')}</option>
                <option value="consult">{t('Consult')}</option>
              </Select>
            </div>
            <Can anyOf="queue:manage:queue">
              <Button loading={callingNext} onClick={() => void callNextPatient()}>
                {t('Call next')}
              </Button>
            </Can>
            {callingMessage ? <StatusIndicator tone="information" label={callingMessage} /> : null}
          </div>
        </ContentPanel>

        <ContentPanel>
          <div
            style={{
              display: 'flex',
              alignItems: 'flex-end',
              justifyContent: 'space-between',
              gap: 12,
              marginBottom: 12,
            }}
          >
            <Select
              label={t('Status')}
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              style={{ width: 200 }}
            >
              <option value="all">{t('All')}</option>
              <option value="registered">Registered</option>
              <option value="checked-in">Checked in</option>
              <option value="completed">{t('Completed')}</option>
              <option value="cancelled">{t('Cancelled')}</option>
            </Select>
          </div>

          {loading && visits.length === 0 ? (
            <StatusIndicator tone="information" label="Loading visits..." />
          ) : (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Visit Number</TableHead>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>{t('Priority')}</TableHead>
                <TableHead>{t('Reason')}</TableHead>
                <TableHead>Registered at</TableHead>
                <TableHead>{t('Actions')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {visits.length === 0 ? (
                <TableRow>
                  <TableCell>{statusFilter === 'all' ? 'No visits registered yet.' : 'No visits match this filter.'}</TableCell>
                </TableRow>
              ) : (
                visits.map((visit) => (
                  <TableRow key={visit.id ?? 'row'}>
                    <TableCell>{visit.visitNumber}</TableCell>
                    <TableCell>{visit.patientName ?? shortId(visit.patientId)}</TableCell>
                    <TableCell>
                      <Badge variant={statusVariant(visit.status)}>{statusLabel(visit.status)}</Badge>
                    </TableCell>
                    <TableCell>{statusLabel(visit.priority)}</TableCell>
                    <TableCell>{visit.reason || '-'}</TableCell>
                    <TableCell>{formatDateTime(visit.registeredAt ?? visit.createdAt)}</TableCell>
                    <TableCell>
                      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                        <Can anyOf="reception:write:visit">
                          {visit.status === 'registered' ? (
                            <Button size="sm" variant="outline" onClick={() => void patchVisit(visit, 'check-in')}>
                              Check-in
                            </Button>
                          ) : null}
                          {visit.status === 'checked-in' ? (
                            <Button size="sm" variant="outline" onClick={() => void patchVisit(visit, 'complete')}>
                              {t('Complete')}
                            </Button>
                          ) : null}
                        </Can>
                        {visit.status === 'registered' || visit.status === 'checked-in' ? (
                          <>
                            <Can anyOf="reception:read:visit">
                              <Button
                                size="sm"
                                variant="outline"
                                loading={printBusy === `${visit.id}:opd-slip`}
                                onClick={() => void printVisitDoc(visit, 'opd-slip')}
                              >
                                OPD slip
                              </Button>
                              <Button size="sm" variant="outline" onClick={() => setCasePaperVisit(visit)}>
                                Case paper
                              </Button>
                              <Button
                                size="sm"
                                variant="outline"
                                loading={printBusy === `${visit.id}:consultation-receipt`}
                                onClick={() => void printVisitDoc(visit, 'consultation-receipt')}
                              >
                                Print receipt
                              </Button>
                            </Can>
                            <Button size="sm" variant="outline" onClick={() => openPasses(visit)}>
                              Passes
                            </Button>
                            <Button size="sm" variant="outline" onClick={() => openReceipts(visit)}>
                              Receipts
                            </Button>
                            <Can anyOf="reception:write:visit">
                              <Button
                                size="sm"
                                variant="ghost"
                                onClick={() => {
                                  setError(null);
                                  setCancelReason('');
                                  setCancelTarget(visit);
                                }}
                              >
                                {t('Cancel')}
                              </Button>
                            </Can>
                          </>
                        ) : null}
                      </div>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
          )}
        </ContentPanel>
      </Stack>

      <Modal
        open={modalOpen}
        onClose={closeModal}
        title={t('Register walk-in')}
        description="Register a patient and optionally add the visit to the queue."
        footer={
          issuedToken ? (
            <Button onClick={closeModal}>{t('Close')}</Button>
          ) : (
            <>
              <Button variant="outline" onClick={closeModal}>
                {t('Cancel')}
              </Button>
              <Button loading={submitting} disabled={!selectedPatient} onClick={() => void registerVisit()}>
                {t('Register walk-in')}
              </Button>
            </>
          )
        }
      >
        {modalOpen ? (
          issuedToken ? (
            <Stack gap={16}>
              <StatusIndicator tone="success" label={`Queue token ${issuedToken.tokenNumber} issued`} />
              <div style={{ fontSize: 48, fontWeight: 700, textAlign: 'center' }}>{issuedToken.tokenNumber}</div>
            </Stack>
          ) : (
            <Stack gap={12}>
              {error ? <StatusIndicator tone="critical" label={error} /> : null}
              <PatientPicker apiFetch={apiFetch} value={selectedPatient} onSelect={setSelectedPatient} />
              <Select
                label="Visit type"
                value={form.visitType}
                onChange={(e) => setForm({ ...form, visitType: e.target.value })}
              >
                <option value="outpatient">Outpatient</option>
                <option value="emergency">{t('Emergency')}</option>
                <option value="daycare">Day-care</option>
                <option value="follow-up">{t('Follow-up')}</option>
              </Select>
              <Select
                label="Doctor (for the token)"
                value={form.doctorId}
                onChange={(e) =>
                  // V164: picking a doctor puts the token in the doctor's consult queue, not the front desk's.
                  setForm({
                    ...form,
                    doctorId: e.target.value,
                    queueType: e.target.value && form.queueType === 'registration' ? 'consult' : form.queueType,
                  })
                }
              >
                <option value="">Any doctor</option>
                {doctors.map((doctor) => (
                  <option key={doctor.id} value={doctor.id}>
                    {doctor.name}
                  </option>
                ))}
              </Select>
              <Select
                label={t('Priority')}
                value={form.priority}
                onChange={(e) => setForm({ ...form, priority: e.target.value })}
              >
                <option value="routine">{t('Routine')}</option>
                <option value="urgent">{t('Urgent')}</option>
                <option value="emergency">{t('Emergency')}</option>
              </Select>
              <Input
                label={t('Reason')}
                placeholder="Reason for the visit"
                value={form.reason}
                onChange={(e) => setForm({ ...form, reason: e.target.value })}
              />
              <Toggle
                checked={form.addToQueue}
                onCheckedChange={(checked) => setForm({ ...form, addToQueue: checked })}
                label="Add to queue"
              />
              {form.addToQueue ? (
                <Select
                  label={t('Queue')}
                  value={form.queueType}
                  onChange={(e) => setForm({ ...form, queueType: e.target.value })}
                >
                  <option value="registration">{t('Registration')}</option>
                  <option value="pharmacy">{t('Pharmacy')}</option>
                  <option value="billing">{t('Billing')}</option>
                  <option value="consult">{t('Consult')}</option>
                </Select>
              ) : null}
            </Stack>
          )
        ) : null}
      </Modal>

      <Modal
        open={cancelTarget !== null}
        onClose={() => setCancelTarget(null)}
        title={t('Cancel visit')}
        description={cancelTarget ? `Cancel ${cancelTarget.visitNumber}. The reason is appended to the audit trail.` : ''}
        footer={
          <>
            <Button variant="outline" onClick={() => setCancelTarget(null)}>
              Keep visit
            </Button>
            <Button variant="danger" loading={cancelSubmitting} onClick={() => void cancelSelectedVisit()}>
              {t('Cancel visit')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input
            label={t('Reason (optional)')}
            placeholder="Why is this visit cancelled?"
            value={cancelReason}
            onChange={(e) => setCancelReason(e.target.value)}
          />
        </Stack>
      </Modal>

      <Modal
        open={passTarget !== null}
        onClose={() => setPassTarget(null)}
        title="Visitor &amp; attendant passes"
        description={passTarget ? `Passes for ${passTarget.visitNumber}.` : ''}
        footer={
          <Button variant="outline" onClick={() => setPassTarget(null)}>
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Can anyOf="reception:write:visit">
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
              <Input
                label="Visitor name"
                placeholder={t('Full name')}
                value={passForm.visitorName}
                onChange={(e) => setPassForm({ ...passForm, visitorName: e.target.value })}
                style={{ minWidth: 200 }}
              />
              <Select
                label="Relation"
                value={passForm.relation}
                onChange={(e) => setPassForm({ ...passForm, relation: e.target.value })}
                style={{ width: 140 }}
              >
                <option value="attendant">Attendant</option>
                <option value="visitor">Visitor</option>
              </Select>
              <Input
                label="Phone (optional)"
                placeholder="+974…"
                value={passForm.phone}
                onChange={(e) => setPassForm({ ...passForm, phone: e.target.value })}
                style={{ width: 160 }}
              />
              <Button loading={passSubmitting} onClick={() => void issuePass()}>
                Issue pass
              </Button>
            </div>
          </Can>
          {passes.length === 0 ? (
            <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No passes issued for this visit.</span>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Pass')}</TableHead>
                  <TableHead>Visitor</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {passes.map((pass) => (
                  <TableRow key={pass.id ?? pass.passNumber}>
                    <TableCell>{pass.passNumber}</TableCell>
                    <TableCell>
                      {pass.visitorName} ({pass.relation})
                    </TableCell>
                    <TableCell>
                      <Badge variant={pass.status === 'active' ? 'success' : 'neutral'}>{statusLabel(pass.status)}</Badge>
                    </TableCell>
                    <TableCell>
                      {pass.status === 'active' ? (
                        <Can anyOf="reception:write:visit">
                          <Button size="sm" variant="outline" onClick={() => void returnPass(pass)}>
                            {t('Return')}
                          </Button>
                        </Can>
                      ) : null}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </Stack>
      </Modal>

      <Modal
        open={receiptTarget !== null}
        onClose={() => setReceiptTarget(null)}
        title="Consult-fee receipts"
        description={receiptTarget ? `Receipts for ${receiptTarget.visitNumber}. Voiding keeps the audit trail.` : ''}
        footer={
          <Button variant="outline" onClick={() => setReceiptTarget(null)}>
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Can anyOf="reception:write:visit">
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
              <Input
                type="number"
                min="0.01"
                step="0.01"
                label="Amount (₹)"
                placeholder="500"
                value={receiptForm.amount}
                onChange={(e) => setReceiptForm({ ...receiptForm, amount: e.target.value })}
                style={{ width: 140 }}
              />
              <Select
                label={t('Mode')}
                value={receiptForm.mode}
                onChange={(e) => setReceiptForm({ ...receiptForm, mode: e.target.value })}
                style={{ width: 140 }}
              >
                <option value="cash">Cash</option>
                <option value="card">Card</option>
                <option value="upi">UPI</option>
              </Select>
              <Button loading={receiptSubmitting} onClick={() => void issueReceipt()}>
                Issue receipt
              </Button>
            </div>
          </Can>
          {receipts.length === 0 ? (
            <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No receipts issued for this visit.</span>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Receipt</TableHead>
                  <TableHead>{t('Amount')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {receipts.map((receipt) => (
                  <TableRow key={receipt.id ?? receipt.receiptNumber}>
                    <TableCell>{receipt.receiptNumber}</TableCell>
                    <TableCell>
                      {formatInr(receipt.amountInr)} ({receipt.mode})
                    </TableCell>
                    <TableCell>
                      <Badge variant={receipt.status === 'issued' ? 'success' : 'critical'}>{statusLabel(receipt.status)}</Badge>
                    </TableCell>
                    <TableCell>
                      {receipt.status === 'issued' ? (
                        <Can anyOf="reception:write:visit">
                          <Button size="sm" variant="outline" onClick={() => void voidReceipt(receipt)}>
                            Void
                          </Button>
                        </Can>
                      ) : null}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </Stack>
      </Modal>

      <CasePaperModal apiFetch={apiFetch} visit={casePaperVisit} onClose={() => setCasePaperVisit(null)} />
      <PrintableDocumentModal doc={printDoc} onClose={() => setPrintDoc(null)} />
    </div>
  );
}