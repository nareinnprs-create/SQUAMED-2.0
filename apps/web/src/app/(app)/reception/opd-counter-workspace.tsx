'use client';

import { useCallback, useEffect, useMemo, useState } from 'react';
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
  Textarea,
  Toggle,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { PatientPicker, type PatientOption } from '@/components/patient-picker';
import { formatIndianDateTime, formatInr, localDate } from '@/lib/format-inr';
import { PrintableDocumentModal, type PrintableDocumentView } from './printable-document';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface OpdOptions {
  departments: Array<{ id: string; name: string; code?: string | null; type?: string | null }>;
  doctors: Array<{
    id: string;
    name: string;
    email?: string | null;
    registrationNumber?: string | null;
    qualification?: string | null;
  }>;
  visitingConsultants: Array<{
    id: string;
    fullName: string;
    registrationNumber?: string | null;
    qualification?: string | null;
    specialty?: string | null;
    departmentId?: string | null;
    visitFeeInr?: number | string | null;
    commissionPercent?: number | string | null;
    active?: boolean;
  }>;
}

interface FeeQuote {
  caseType: string;
  consultationFeeInr: number | string;
  casePaperFeeInr: number | string;
  totalFeeInr: number | string;
  feeWaived: boolean;
  freeFollowUpDays?: number | null;
  feeRuleId?: string | null;
  priorVisitNumber?: string | null;
  priorVisitAt?: string | null;
}

interface Visit {
  id?: string | null;
  patientId: string;
  visitNumber: string;
  visitType: string;
  status: string;
  caseType?: string;
  feeWaived?: boolean;
  consultationFeeInr?: number | string;
  casePaperFeeInr?: number | string;
  totalFeeInr?: number | string;
  patientName?: string | null;
  doctorId?: string | null;
  departmentId?: string | null;
}

interface QueueEntry {
  id?: string | null;
  queueType: string;
  tokenNumber: string;
  qrPayload?: string;
  status?: string;
}

interface Receipt {
  id?: string | null;
  receiptNumber: string;
  amountInr: number | string;
  mode: string;
  status: string;
}

interface VisitCreateResult {
  visit: Visit;
  queueEntry: QueueEntry | null;
  receipt: Receipt | null;
}

interface CalendarEntry {
  date: string;
  sessionId: string;
  session: string;
  startTime: string;
  endTime: string;
  tokenCap: number;
  bookedCount: number;
  remainingTokens: number;
  full: boolean;
  roomNumber?: string | null;
  doctorId?: string | null;
  doctorName?: string | null;
  visitingConsultantId?: string | null;
  visitingConsultantName?: string | null;
  departmentId?: string | null;
  departmentName?: string | null;
  consultantType: string;
}

interface QuickRegisterResponse {
  patient: { id: string; mrn: string; firstName: string; lastName: string };
}

function QuickPatientRegister({
  apiFetch,
  onRegistered,
}: {
  apiFetch: ApiFetch;
  onRegistered: (patient: PatientOption) => void;
}) {
  const [open, setOpen] = useState(false);
  const [form, setForm] = useState({ firstName: '', lastName: '', ageYears: '', gender: '', phone: '' });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function submit() {
    if (!form.firstName.trim() || !form.lastName.trim() || !form.gender || !form.ageYears.trim()) {
      setError('First name, last name, age and gender are required');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      const data = await apiFetch<QuickRegisterResponse>('/patients', {
        method: 'POST',
        body: JSON.stringify({
          firstName: form.firstName.trim(),
          lastName: form.lastName.trim(),
          ageYears: Number(form.ageYears),
          gender: form.gender,
          phone: form.phone.trim() || undefined,
        }),
      });
      if (data?.patient?.id) {
        onRegistered({
          id: data.patient.id,
          label: `${data.patient.firstName} ${data.patient.lastName}`.trim(),
          mrn: data.patient.mrn,
        });
      }
      setForm({ firstName: '', lastName: '', ageYears: '', gender: '', phone: '' });
      setOpen(false);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to register patient');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div>
      <Can anyOf="patient:write:patient">
        {!open ? (
          <Button size="sm" variant="outline" onClick={() => setOpen(true)}>
            Register new patient
          </Button>
        ) : null}
        {open ? (
          <ContentPanel>
            <Stack gap={8}>
              <strong style={{ fontSize: 13 }}>Quick patient registration</strong>
              {error ? <StatusIndicator tone="critical" label={error} /> : null}
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ width: 140 }}>
                  <Input
                    label="First name"
                    value={form.firstName}
                    onChange={(e) => setForm({ ...form, firstName: e.target.value })}
                  />
                </div>
                <div style={{ width: 140 }}>
                  <Input
                    label="Last name"
                    value={form.lastName}
                    onChange={(e) => setForm({ ...form, lastName: e.target.value })}
                  />
                </div>
                <div style={{ width: 90 }}>
                  <Input
                    label="Age"
                    type="number"
                    min="0"
                    value={form.ageYears}
                    onChange={(e) => setForm({ ...form, ageYears: e.target.value })}
                  />
                </div>
                <div style={{ width: 110 }}>
                  <Select
                    label="Gender"
                    value={form.gender}
                    onChange={(e) => setForm({ ...form, gender: e.target.value })}
                  >
                    <option value="">Select</option>
                    <option value="male">Male</option>
                    <option value="female">Female</option>
                    <option value="other">Other</option>
                  </Select>
                </div>
                <div style={{ width: 140 }}>
                  <Input
                    label="Phone"
                    value={form.phone}
                    onChange={(e) => setForm({ ...form, phone: e.target.value })}
                  />
                </div>
                <Button size="sm" loading={busy} onClick={() => void submit()}>
                  Save patient
                </Button>
                <Button size="sm" variant="ghost" onClick={() => setOpen(false)}>
                  Cancel
                </Button>
              </div>
            </Stack>
          </ContentPanel>
        ) : null}
      </Can>
    </div>
  );
}

export function OpdCounterWorkspace({
  apiFetch,
  onCreated,
}: {
  apiFetch: ApiFetch;
  onCreated?: () => void;
}) {
  const [options, setOptions] = useState<OpdOptions>({ departments: [], doctors: [], visitingConsultants: [] });
  const [patient, setPatient] = useState<PatientOption | null>(null);
  const [form, setForm] = useState({
    visitType: 'outpatient',
    departmentId: '',
    doctorId: '',
    caseType: 'auto',
    priority: 'routine',
    reason: '',
    addToQueue: true,
    queueType: 'consult',
    collectFee: true,
    paymentMode: 'cash',
    opdSessionId: '',
  });
  const [quote, setQuote] = useState<FeeQuote | null>(null);
  const [quoteError, setQuoteError] = useState<string | null>(null);
  const [sessions, setSessions] = useState<CalendarEntry[]>([]);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [result, setResult] = useState<VisitCreateResult | null>(null);
  const [printDoc, setPrintDoc] = useState<PrintableDocumentView | null>(null);
  const [printBusy, setPrintBusy] = useState<string | null>(null);
  const [casePaperVisit, setCasePaperVisit] = useState<Visit | null>(null);

  useEffect(() => {
    let cancelled = false;
    apiFetch<OpdOptions>('/reception/opd-options')
      .then((data) => {
        if (!cancelled) {
          const departments = data?.departments;
          const doctors = data?.doctors;
          const visitingConsultants = data?.visitingConsultants;
          setOptions({
            departments: Array.isArray(departments) ? departments : [],
            doctors: Array.isArray(doctors) ? doctors : [],
            visitingConsultants: Array.isArray(visitingConsultants) ? visitingConsultants : [],
          });
        }
      })
      .catch(() => {
        if (!cancelled) setOptions({ departments: [], doctors: [], visitingConsultants: [] });
      });
    return () => {
      cancelled = true;
    };
  }, [apiFetch]);

  useEffect(() => {
    let cancelled = false;
    const today = localDate();
    apiFetch<CalendarEntry[]>(`/schedules/opd/calendar?from=${today}&to=${today}`)
      .then((rows) => {
        if (!cancelled) setSessions(Array.isArray(rows) ? rows : []);
      })
      .catch(() => {
        if (!cancelled) setSessions([]);
      });
    return () => {
      cancelled = true;
    };
  }, [apiFetch]);

  const filteredSessions = useMemo(
    () =>
      sessions.filter(
        (s) =>
          (!form.doctorId || s.doctorId === form.doctorId) &&
          (!form.departmentId || !s.departmentId || s.departmentId === form.departmentId),
      ),
    [sessions, form.doctorId, form.departmentId],
  );

  const loadQuote = useCallback(async () => {
    if (!patient?.id) {
      setQuote(null);
      setQuoteError(null);
      return;
    }
    const params = new URLSearchParams();
    params.set('patientId', patient.id);
    if (form.departmentId) params.set('departmentId', form.departmentId);
    if (form.doctorId) params.set('doctorId', form.doctorId);
    params.set('visitType', form.visitType);
    if (form.caseType !== 'auto') params.set('caseType', form.caseType);
    try {
      const data = await apiFetch<FeeQuote>(`/reception/fee-quote?${params.toString()}`);
      setQuote(data);
      setQuoteError(null);
    } catch (e) {
      setQuote(null);
      setQuoteError(e instanceof Error ? e.message : 'Fee quote failed');
    }
  }, [apiFetch, patient?.id, form.departmentId, form.doctorId, form.visitType, form.caseType]);

  useEffect(() => {
    void loadQuote();
  }, [loadQuote]);

  async function createVisit() {
    if (!patient?.id) {
      setError('Select or register a patient first');
      return;
    }
    setSubmitting(true);
    setError(null);
    try {
      const created = await apiFetch<VisitCreateResult>('/reception/visits', {
        method: 'POST',
        body: JSON.stringify({
          patientId: patient.id,
          visitType: form.visitType,
          departmentId: form.departmentId || undefined,
          doctorId: form.doctorId || undefined,
          priority: form.priority,
          reason: form.reason,
          addToQueue: form.addToQueue,
          queueType: form.addToQueue ? form.queueType : undefined,
          caseType: form.caseType === 'auto' ? undefined : form.caseType,
          opdSessionId: form.opdSessionId || undefined,
          collectFee: form.collectFee,
          paymentMode: form.paymentMode,
        }),
      });
      setResult(created);
      setPatient(null);
      setQuote(null);
      onCreated?.();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to create OPD visit');
    } finally {
      setSubmitting(false);
    }
  }

  async function printVisit(visitId: string, type: string, receiptId?: string) {
    setPrintBusy(type);
    setError(null);
    try {
      const doc = await apiFetch<PrintableDocumentView>(
        `/reception/visits/${visitId}/print/${type}${receiptId ? `?receiptId=${receiptId}` : ''}`,
      );
      setPrintDoc(doc);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load printable document');
    } finally {
      setPrintBusy(null);
    }
  }

  return (
    <ContentPanel>
      <Stack gap={12}>
        <div>
          <h2 style={{ margin: 0, fontSize: 16 }}>OPD counter — fast registration, fee and token</h2>
          <p style={{ margin: '4px 0 0', fontSize: 13, color: 'var(--sq-fg-muted)' }}>
            Select or register patient → create visit → collect consultation fee/receipt → queue token → print OPD slip / case paper.
          </p>
        </div>
        {error ? <StatusIndicator tone="critical" label={error} /> : null}
        <Can anyOf="reception:write:visit">
          <Stack gap={10}>
            <PatientPicker
              apiFetch={apiFetch}
              value={patient}
              onSelect={setPatient}
              onClear={() => setPatient(null)}
              label="Patient"
            />
            <QuickPatientRegister apiFetch={apiFetch} onRegistered={setPatient} />
            <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 170 }}>
                <Select
                  label="Visit type"
                  value={form.visitType}
                  onChange={(e) => setForm({ ...form, visitType: e.target.value })}
                >
                  <option value="outpatient">Outpatient</option>
                  <option value="follow-up">Follow-up</option>
                  <option value="daycare">Day-care</option>
                  <option value="emergency">Emergency</option>
                </Select>
              </div>
              <div style={{ width: 190 }}>
                <Select
                  label="Department"
                  value={form.departmentId}
                  onChange={(e) => setForm({ ...form, departmentId: e.target.value })}
                >
                  <option value="">Any department</option>
                  {options.departments.map((dept) => (
                    <option key={dept.id} value={dept.id}>
                      {dept.name}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 220 }}>
                <Select
                  label="Doctor"
                  value={form.doctorId}
                  onChange={(e) => setForm({ ...form, doctorId: e.target.value })}
                >
                  <option value="">Any doctor</option>
                  {options.doctors.map((doctor) => (
                    <option key={doctor.id} value={doctor.id}>
                      {doctor.name}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 150 }}>
                <Select
                  label="Case"
                  value={form.caseType}
                  onChange={(e) => setForm({ ...form, caseType: e.target.value })}
                >
                  <option value="auto">Auto</option>
                  <option value="new_case">New case</option>
                  <option value="old_case">Old case</option>
                  <option value="follow_up">Follow-up</option>
                </Select>
              </div>
              <div style={{ width: 130 }}>
                <Select
                  label="Priority"
                  value={form.priority}
                  onChange={(e) => setForm({ ...form, priority: e.target.value })}
                >
                  <option value="routine">Routine</option>
                  <option value="urgent">Urgent</option>
                  <option value="emergency">Emergency</option>
                </Select>
              </div>
              <div style={{ width: 260 }}>
                <Input
                  label="Reason"
                  value={form.reason}
                  onChange={(e) => setForm({ ...form, reason: e.target.value })}
                />
              </div>
            </div>
            <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 220 }}>
                <Select
                  label="Today's OPD session (token cap)"
                  value={form.opdSessionId}
                  onChange={(e) => setForm({ ...form, opdSessionId: e.target.value })}
                >
                  <option value="">No session link</option>
                  {filteredSessions.map((s) => (
                    <option key={s.sessionId} value={s.sessionId} disabled={s.full}>
                      {s.session} {s.startTime?.slice(0, 5)}–{s.endTime?.slice(0, 5)} ·{' '}
                      {s.doctorName ?? s.visitingConsultantName ?? s.departmentName ?? 'OPD'} · {s.bookedCount}/{s.tokenCap}
                    </option>
                  ))}
                </Select>
              </div>
              <Toggle
                checked={form.addToQueue}
                onCheckedChange={(checked) => setForm({ ...form, addToQueue: checked })}
                label="Add to queue"
              />
              {form.addToQueue ? (
                <div style={{ width: 150 }}>
                  <Select
                    label="Queue"
                    value={form.queueType}
                    onChange={(e) => setForm({ ...form, queueType: e.target.value })}
                  >
                    <option value="consult">Consult</option>
                    <option value="registration">Registration</option>
                    <option value="billing">Billing</option>
                    <option value="pharmacy">Pharmacy</option>
                  </Select>
                </div>
              ) : null}
              <Toggle
                checked={form.collectFee}
                onCheckedChange={(checked) => setForm({ ...form, collectFee: checked })}
                label="Collect fee now"
              />
              {form.collectFee ? (
                <div style={{ width: 140 }}>
                  <Select
                    label="Payment mode"
                    value={form.paymentMode}
                    onChange={(e) => setForm({ ...form, paymentMode: e.target.value })}
                  >
                    <option value="cash">Cash</option>
                    <option value="card">Card</option>
                    <option value="upi">UPI</option>
                  </Select>
                </div>
              ) : null}
            </div>
            {quoteError ? <StatusIndicator tone="warning" label={`Fee quote: ${quoteError}`} /> : null}
            {quote ? (
              <div
                style={{
                  display: 'flex',
                  gap: 16,
                  flexWrap: 'wrap',
                  alignItems: 'center',
                  padding: 10,
                  border: '1px solid var(--sq-border)',
                  borderRadius: 8,
                }}
              >
                <Badge variant="information">{quote.caseType.replace('_', ' ')}</Badge>
                <span style={{ fontSize: 13 }}>
                  Consultation: <strong>{formatInr(quote.consultationFeeInr)}</strong> · Case paper:{' '}
                  <strong>{formatInr(quote.casePaperFeeInr)}</strong> · Total:{' '}
                  <strong>{formatInr(quote.totalFeeInr)}</strong>
                </span>
                {quote.feeWaived ? (
                  <Badge variant="success">Follow-up fee waived</Badge>
                ) : null}
                {quote.priorVisitNumber ? (
                  <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                    Prior visit {quote.priorVisitNumber}
                    {quote.priorVisitAt ? ` · ${formatIndianDateTime(quote.priorVisitAt)}` : ''}
                  </span>
                ) : null}
              </div>
            ) : null}
            <div style={{ display: 'flex', gap: 8 }}>
              <Button loading={submitting} onClick={() => void createVisit()}>
                Create OPD visit
              </Button>
              <Button variant="outline" onClick={() => void loadQuote()}>
                Recalculate fee
              </Button>
            </div>
          </Stack>
        </Can>

        {result ? (
          <ContentPanel>
            <Stack gap={10}>
              <StatusIndicator
                tone="success"
                label={`Visit ${result.visit.visitNumber} created${result.queueEntry ? ` · token ${result.queueEntry.tokenNumber}` : ''}${
                  result.receipt ? ` · receipt ${result.receipt.receiptNumber} (${formatInr(result.receipt.amountInr)})` : ''
                }`}
              />
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
                {result.queueEntry ? (
                  <div style={{ fontSize: 28, fontWeight: 800, marginRight: 12 }}>{result.queueEntry.tokenNumber}</div>
                ) : null}
                <Can anyOf="reception:read:visit">
                  {result.visit.id ? (
                    <>
                      <Button
                        size="sm"
                        variant="outline"
                        loading={printBusy === 'opd-slip'}
                        onClick={() => void printVisit(result.visit.id as string, 'opd-slip')}
                      >
                        Print OPD slip
                      </Button>
                      <Button
                        size="sm"
                        variant="outline"
                        loading={printBusy === 'case-paper'}
                        onClick={() => void printVisit(result.visit.id as string, 'case-paper')}
                      >
                        Print case paper
                      </Button>
                      <Button
                        size="sm"
                        variant="outline"
                        loading={printBusy === 'registration-slip'}
                        onClick={() => void printVisit(result.visit.id as string, 'registration-slip')}
                      >
                        Registration slip
                      </Button>
                      {result.receipt ? (
                        <Button
                          size="sm"
                          variant="outline"
                          loading={printBusy === 'consultation-receipt'}
                          onClick={() =>
                            void printVisit(result.visit.id as string, 'consultation-receipt', result.receipt?.id ?? undefined)
                          }
                        >
                          Print receipt
                        </Button>
                      ) : null}
                      <Button
                        size="sm"
                        variant="outline"
                        loading={printBusy === 'prescription-slip'}
                        onClick={() => void printVisit(result.visit.id as string, 'prescription-slip')}
                      >
                        Prescription slip
                      </Button>
                      <Button
                        size="sm"
                        variant="outline"
                        loading={printBusy === 'investigation-slip'}
                        onClick={() => void printVisit(result.visit.id as string, 'investigation-slip')}
                      >
                        Investigation slip
                      </Button>
                      <Button size="sm" variant="ghost" onClick={() => setCasePaperVisit(result.visit)}>
                        Edit case paper
                      </Button>
                    </>
                  ) : null}
                </Can>
                <Button size="sm" variant="ghost" onClick={() => setResult(null)}>
                  Clear
                </Button>
              </div>
            </Stack>
          </ContentPanel>
        ) : null}
      </Stack>
      <CasePaperModal
        apiFetch={apiFetch}
        visit={casePaperVisit}
        onClose={() => setCasePaperVisit(null)}
      />
      <PrintableDocumentModal doc={printDoc} onClose={() => setPrintDoc(null)} />
    </ContentPanel>
  );
}

interface CasePaperForm {
  chiefComplaint: string;
  history: string;
  examination: string;
  diagnosis: string;
  advice: string;
  investigations: string;
  followUpDate: string;
  followUpInstructions: string;
  notes: string;
}

const emptyCasePaper: CasePaperForm = {
  chiefComplaint: '',
  history: '',
  examination: '',
  diagnosis: '',
  advice: '',
  investigations: '',
  followUpDate: '',
  followUpInstructions: '',
  notes: '',
};

export function CasePaperModal({
  apiFetch,
  visit,
  onClose,
}: {
  apiFetch: ApiFetch;
  visit: Visit | null;
  onClose: () => void;
}) {
  const [form, setForm] = useState<CasePaperForm>(emptyCasePaper);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [printDoc, setPrintDoc] = useState<PrintableDocumentView | null>(null);
  const [printBusy, setPrintBusy] = useState<string | null>(null);

  useEffect(() => {
    if (!visit?.id) return;
    let cancelled = false;
    setLoading(true);
    setError(null);
    apiFetch<Record<string, unknown>>(`/reception/visits/${visit.id}/case-paper`)
      .then((data) => {
        if (cancelled) return;
        setForm({
          chiefComplaint: String(data?.chiefComplaint ?? ''),
          history: String(data?.history ?? ''),
          examination: String(data?.examination ?? ''),
          diagnosis: String(data?.diagnosis ?? ''),
          advice: String(data?.advice ?? ''),
          investigations: String(data?.investigations ?? ''),
          followUpDate: String(data?.followUpDate ?? ''),
          followUpInstructions: String(data?.followUpInstructions ?? ''),
          notes: String(data?.notes ?? ''),
        });
      })
      .catch((e) => {
        if (!cancelled) setError(e instanceof Error ? e.message : 'Failed to load case paper');
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, visit?.id]);

  async function save() {
    if (!visit?.id) return;
    setSaving(true);
    setError(null);
    try {
      await apiFetch(`/reception/visits/${visit.id}/case-paper`, {
        method: 'PUT',
        body: JSON.stringify({
          chiefComplaint: form.chiefComplaint,
          history: form.history,
          examination: form.examination,
          diagnosis: form.diagnosis,
          advice: form.advice,
          investigations: form.investigations,
          followUpDate: form.followUpDate || undefined,
          followUpInstructions: form.followUpInstructions,
          notes: form.notes,
        }),
      });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save case paper');
    } finally {
      setSaving(false);
    }
  }

  async function print(type: string) {
    if (!visit?.id) return;
    setPrintBusy(type);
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

  return (
    <>
      <Modal
        open={visit !== null}
        onClose={onClose}
        title={visit ? `Case paper · ${visit.visitNumber}` : 'Case paper'}
        description="Capture diagnosis, advice, investigations and follow-up for printable Indian OPD documents."
        footer={
          <>
            <Button variant="outline" onClick={onClose}>
              Close
            </Button>
            <Can anyOf="reception:write:visit">
              <Button loading={saving} onClick={() => void save()}>
                Save case paper
              </Button>
            </Can>
          </>
        }
      >
        <Stack gap={10}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          {loading ? <StatusIndicator tone="neutral" label="Loading case paper..." /> : null}
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <Can anyOf="reception:read:visit">
              <Button size="sm" variant="outline" loading={printBusy === 'opd-slip'} onClick={() => void print('opd-slip')}>
                OPD slip
              </Button>
              <Button size="sm" variant="outline" loading={printBusy === 'registration-slip'} onClick={() => void print('registration-slip')}>
                Registration slip
              </Button>
              <Button size="sm" variant="outline" loading={printBusy === 'case-paper'} onClick={() => void print('case-paper')}>
                Case paper
              </Button>
              <Button size="sm" variant="outline" loading={printBusy === 'case-sheet'} onClick={() => void print('case-sheet')}>
                Case sheet
              </Button>
              <Button size="sm" variant="outline" loading={printBusy === 'prescription-slip'} onClick={() => void print('prescription-slip')}>
                Prescription slip
              </Button>
              <Button size="sm" variant="outline" loading={printBusy === 'investigation-slip'} onClick={() => void print('investigation-slip')}>
                Investigation slip
              </Button>
              <Button size="sm" variant="outline" loading={printBusy === 'consultation-receipt'} onClick={() => void print('consultation-receipt')}>
                Receipt
              </Button>
            </Can>
          </div>
          <Input
            label="Chief complaint"
            value={form.chiefComplaint}
            onChange={(e) => setForm({ ...form, chiefComplaint: e.target.value })}
          />
          <Textarea
            label="History"
            rows={2}
            value={form.history}
            onChange={(e) => setForm({ ...form, history: e.target.value })}
          />
          <Textarea
            label="Examination"
            rows={2}
            value={form.examination}
            onChange={(e) => setForm({ ...form, examination: e.target.value })}
          />
          <Textarea
            label="Diagnosis"
            rows={2}
            value={form.diagnosis}
            onChange={(e) => setForm({ ...form, diagnosis: e.target.value })}
          />
          <Textarea
            label="Investigations advised"
            rows={2}
            value={form.investigations}
            onChange={(e) => setForm({ ...form, investigations: e.target.value })}
          />
          <Textarea
            label="Advice"
            rows={2}
            value={form.advice}
            onChange={(e) => setForm({ ...form, advice: e.target.value })}
          />
          <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
            <div style={{ width: 180 }}>
              <Input
                label="Follow-up date"
                type="date"
                value={form.followUpDate}
                onChange={(e) => setForm({ ...form, followUpDate: e.target.value })}
              />
            </div>
            <div style={{ flex: 1, minWidth: 220 }}>
              <Input
                label="Follow-up instructions"
                value={form.followUpInstructions}
                onChange={(e) => setForm({ ...form, followUpInstructions: e.target.value })}
              />
            </div>
          </div>
          <Textarea
            label="Notes"
            rows={2}
            value={form.notes}
            onChange={(e) => setForm({ ...form, notes: e.target.value })}
          />
        </Stack>
      </Modal>
      <PrintableDocumentModal doc={printDoc} onClose={() => setPrintDoc(null)} />
    </>
  );
}

interface FeeRule {
  id: string;
  departmentId?: string | null;
  doctorId?: string | null;
  caseType: string;
  consultationFeeInr: number | string;
  casePaperFeeInr: number | string;
  freeFollowUpDays?: number | null;
  active: boolean;
}

export function FeeRulesPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [rules, setRules] = useState<FeeRule[]>([]);
  const [options, setOptions] = useState<OpdOptions>({ departments: [], doctors: [], visitingConsultants: [] });
  const [form, setForm] = useState({
    departmentId: '',
    doctorId: '',
    caseType: 'new_case',
    consultationFeeInr: '',
    casePaperFeeInr: '',
    freeFollowUpDays: '7',
  });
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setError(null);
    try {
      const rows = await apiFetch<FeeRule[]>('/reception/fee-rules');
      setRules(Array.isArray(rows) ? rows : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load fee rules');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    apiFetch<OpdOptions>('/schedules/opd/options')
      .then((data) => {
        const departments = data?.departments;
        const doctors = data?.doctors;
        setOptions({
          departments: Array.isArray(departments) ? departments : [],
          doctors: Array.isArray(doctors) ? doctors : [],
          visitingConsultants: [],
        });
      })
      .catch(() => setOptions({ departments: [], doctors: [], visitingConsultants: [] }));
  }, [apiFetch, load]);

  async function createRule() {
    const consultation = Number(form.consultationFeeInr || 0);
    const casePaper = Number(form.casePaperFeeInr || 0);
    const freeDays = Number(form.freeFollowUpDays);
    if (!Number.isFinite(consultation) || !Number.isFinite(casePaper) || consultation < 0 || casePaper < 0) {
      setError('Fees must be non-negative numbers');
      return;
    }
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/reception/fee-rules', {
        method: 'POST',
        body: JSON.stringify({
          departmentId: form.departmentId || undefined,
          doctorId: form.doctorId || undefined,
          caseType: form.caseType,
          consultationFeeInr: consultation,
          casePaperFeeInr: casePaper,
          freeFollowUpDays: Number.isFinite(freeDays) ? freeDays : undefined,
        }),
      });
      setNotice('Fee rule saved');
      setForm({ ...form, consultationFeeInr: '', casePaperFeeInr: '' });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save fee rule');
    } finally {
      setBusy(false);
    }
  }

  async function deactivate(rule: FeeRule) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/reception/fee-rules/${rule.id}`, { method: 'DELETE' });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to deactivate fee rule');
    } finally {
      setBusy(false);
    }
  }

  const deptName = (id?: string | null) => options.departments.find((d) => d.id === id)?.name ?? 'All departments';
  const docName = (id?: string | null) => options.doctors.find((d) => d.id === id)?.name ?? 'All doctors';

  return (
    <ContentPanel>
      <Stack gap={10}>
        <div>
          <h2 style={{ margin: 0, fontSize: 16 }}>OPD consultation fee rules</h2>
          <p style={{ margin: '4px 0 0', fontSize: 13, color: 'var(--sq-fg-muted)' }}>
            New-case vs old-case/case-paper fees by department/doctor and follow-up waiver window.
          </p>
        </div>
        {error ? <StatusIndicator tone="critical" label={error} /> : null}
        {notice ? <StatusIndicator tone="success" label={notice} /> : null}
        <Can anyOf="reception:manage:fee">
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
            <div style={{ width: 170 }}>
              <Select
                label="Department"
                value={form.departmentId}
                onChange={(e) => setForm({ ...form, departmentId: e.target.value })}
              >
                <option value="">All departments</option>
                {options.departments.map((dept) => (
                  <option key={dept.id} value={dept.id}>
                    {dept.name}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 190 }}>
              <Select
                label="Doctor"
                value={form.doctorId}
                onChange={(e) => setForm({ ...form, doctorId: e.target.value })}
              >
                <option value="">All doctors</option>
                {options.doctors.map((doctor) => (
                  <option key={doctor.id} value={doctor.id}>
                    {doctor.name}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 130 }}>
              <Select
                label="Case"
                value={form.caseType}
                onChange={(e) => setForm({ ...form, caseType: e.target.value })}
              >
                <option value="new_case">New case</option>
                <option value="old_case">Old case</option>
                <option value="follow_up">Follow-up</option>
              </Select>
            </div>
            <div style={{ width: 120 }}>
              <Input
                label="Consultation ₹"
                type="number"
                min="0"
                value={form.consultationFeeInr}
                onChange={(e) => setForm({ ...form, consultationFeeInr: e.target.value })}
              />
            </div>
            <div style={{ width: 120 }}>
              <Input
                label="Case paper ₹"
                type="number"
                min="0"
                value={form.casePaperFeeInr}
                onChange={(e) => setForm({ ...form, casePaperFeeInr: e.target.value })}
              />
            </div>
            <div style={{ width: 110 }}>
              <Input
                label="Free follow-up days"
                type="number"
                min="0"
                value={form.freeFollowUpDays}
                onChange={(e) => setForm({ ...form, freeFollowUpDays: e.target.value })}
              />
            </div>
            <Button loading={busy} onClick={() => void createRule()}>
              Add rule
            </Button>
          </div>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Department</TableHead>
              <TableHead>Doctor</TableHead>
              <TableHead>Case</TableHead>
              <TableHead>Consultation</TableHead>
              <TableHead>Case paper</TableHead>
              <TableHead>Free follow-up days</TableHead>
              <TableHead>Status</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {rules.length === 0 ? (
              <TableRow>
                <TableCell>No fee rules configured yet.</TableCell>
              </TableRow>
            ) : (
              rules.map((rule) => (
                <TableRow key={rule.id}>
                  <TableCell>{deptName(rule.departmentId)}</TableCell>
                  <TableCell>{docName(rule.doctorId)}</TableCell>
                  <TableCell>{rule.caseType.replace('_', ' ')}</TableCell>
                  <TableCell>{formatInr(rule.consultationFeeInr)}</TableCell>
                  <TableCell>{formatInr(rule.casePaperFeeInr)}</TableCell>
                  <TableCell>{rule.freeFollowUpDays ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={rule.active ? 'success' : 'neutral'}>{rule.active ? 'active' : 'inactive'}</Badge>
                  </TableCell>
                  <TableCell>
                    {rule.active ? (
                      <Can anyOf="reception:manage:fee">
                        <Button size="sm" variant="ghost" disabled={busy} onClick={() => void deactivate(rule)}>
                          Deactivate
                        </Button>
                      </Can>
                    ) : null}
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </Stack>
    </ContentPanel>
  );
}
