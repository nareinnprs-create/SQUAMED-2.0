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
  Textarea,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const APPOINTMENT_SOURCES = ['APP', 'WHATSAPP', 'IVR', 'CALL_CENTRE'];
const PAYMENT_METHODS = ['UPI', 'CARD', 'NETBANKING', 'CASH'];
const ACCESS_LEVELS = ['VIEW', 'PAY', 'BOOK'];
const GRIEVANCE_CATEGORIES = ['CLINICAL', 'BILLING', 'INFRA', 'STAFF', 'OTHER'];
const GRIEVANCE_PRIORITIES = ['LOW', 'MEDIUM', 'HIGH'];
const DOCUMENT_TYPES = ['DISCHARGE', 'REPORT', 'BILL', 'CONSENT', 'CERTIFICATE'];
const CHANNEL_PREFS = ['WHATSAPP', 'SMS', 'IVR', 'APP'];

interface AbhaLink {
  id: string;
  patientId: string;
  abhaNumber: string;
  abhaAddress: string | null;
  linkStatus: string;
  linkedAt: string | null;
  notes: string | null;
}

interface Appointment {
  id: string;
  patientId: string;
  department: string;
  doctorName: string | null;
  appointmentDate: string;
  slot: string | null;
  status: string;
  source: string;
  notes: string | null;
}

interface Payment {
  id: string;
  patientId: string;
  invoiceId: string | null;
  amountInr: number;
  method: string;
  upiIntentReference: string | null;
  status: string;
  paidAt: string | null;
  notes: string | null;
}

interface Caregiver {
  id: string;
  patientId: string;
  caregiverName: string;
  relation: string;
  phone: string;
  accessLevel: string;
  status: string;
  consentRecorded: boolean;
  grantedAt: string | null;
  revokedAt: string | null;
}

interface Grievance {
  id: string;
  patientId: string | null;
  category: string;
  subject: string;
  description: string;
  priority: string;
  status: string;
  assignedTo: string | null;
  resolvedAt: string | null;
  resolutionNotes: string | null;
}

interface DocumentAccess {
  id: string;
  patientId: string;
  documentType: string;
  documentReference: string;
  status: string;
  requestedAt: string | null;
  deliveredAt: string | null;
  languageCode: string;
}

interface ConsentPref {
  id: string;
  patientId: string;
  languageCode: string;
  channelPref: string;
  dataSharingConsent: boolean;
  marketingConsent: boolean;
}

interface Summary {
  linkedAbha: number;
  confirmedAppointments: number;
  pendingPayments: number;
  activeCaregivers: number;
  openGrievances: number;
  availableDocuments: number;
}

const emptyAbhaForm = { patientId: '', abhaNumber: '', abhaAddress: '', notes: '' };
const emptyApptForm = {
  patientId: '',
  department: '',
  doctorName: '',
  appointmentDate: '',
  slot: '',
  source: 'APP',
  notes: '',
};
const emptyPaymentForm = { patientId: '', invoiceId: '', amountInr: '', method: 'UPI', notes: '' };
const emptyCaregiverForm = {
  patientId: '',
  caregiverName: '',
  relation: '',
  phone: '',
  accessLevel: 'VIEW',
  consentRecorded: false,
  notes: '',
};
const emptyGrievanceForm = {
  patientId: '',
  category: 'BILLING',
  subject: '',
  description: '',
  priority: 'MEDIUM',
};
const emptyDocForm = {
  patientId: '',
  documentType: 'DISCHARGE',
  documentReference: '',
  languageCode: 'en',
  notes: '',
};
const emptyPrefForm = {
  patientId: '',
  languageCode: 'en',
  channelPref: 'WHATSAPP',
  dataSharingConsent: false,
  marketingConsent: false,
};

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['LINKED', 'CONFIRMED', 'COMPLETED', 'PAID', 'ACTIVE', 'RESOLVED', 'CLOSED', 'AVAILABLE', 'DELIVERED'].includes(upper)) {
    return 'success';
  }
  if (['FAILED', 'CANCELLED', 'REVOKED', 'UNLINKED', 'EXPIRED', 'REFUNDED'].includes(upper)) return 'critical';
  if (['PENDING', 'REQUESTED', 'OPEN'].includes(upper)) return 'warning';
  if (['IN_PROGRESS'].includes(upper)) return 'information';
  return 'neutral';
}

export function PatientAccessWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('abha');
  const [abha, setAbha] = useState<AbhaLink[]>([]);
  const [appointments, setAppointments] = useState<Appointment[]>([]);
  const [payments, setPayments] = useState<Payment[]>([]);
  const [caregivers, setCaregivers] = useState<Caregiver[]>([]);
  const [grievances, setGrievances] = useState<Grievance[]>([]);
  const [documents, setDocuments] = useState<DocumentAccess[]>([]);
  const [preferences, setPreferences] = useState<ConsentPref[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [abhaForm, setAbhaForm] = useState(emptyAbhaForm);
  const [apptForm, setApptForm] = useState(emptyApptForm);
  const [paymentForm, setPaymentForm] = useState(emptyPaymentForm);
  const [caregiverForm, setCaregiverForm] = useState(emptyCaregiverForm);
  const [grievanceForm, setGrievanceForm] = useState(emptyGrievanceForm);
  const [docForm, setDocForm] = useState(emptyDocForm);
  const [prefForm, setPrefForm] = useState(emptyPrefForm);

  const load = useCallback(async () => {
    try {
      const [ab, ap, pay, cg, gr, doc, pref, sum] = await Promise.all([
        apiFetch<AbhaLink[]>('/patient-access/abha').catch(() => [] as AbhaLink[]),
        apiFetch<Appointment[]>('/patient-access/appointments').catch(() => [] as Appointment[]),
        apiFetch<Payment[]>('/patient-access/payments').catch(() => [] as Payment[]),
        apiFetch<Caregiver[]>('/patient-access/caregivers').catch(() => [] as Caregiver[]),
        apiFetch<Grievance[]>('/patient-access/grievances').catch(() => [] as Grievance[]),
        apiFetch<DocumentAccess[]>('/patient-access/documents').catch(() => [] as DocumentAccess[]),
        apiFetch<ConsentPref[]>('/patient-access/preferences').catch(() => [] as ConsentPref[]),
        apiFetch<Summary>('/patient-access/summary').catch(() => null),
      ]);
      setAbha(Array.isArray(ab) ? ab : []);
      setAppointments(Array.isArray(ap) ? ap : []);
      setPayments(Array.isArray(pay) ? pay : []);
      setCaregivers(Array.isArray(cg) ? cg : []);
      setGrievances(Array.isArray(gr) ? gr : []);
      setDocuments(Array.isArray(doc) ? doc : []);
      setPreferences(Array.isArray(pref) ? pref : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load patient access workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['patientaccess'], load);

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

  async function createAbha() {
    const ok = await act('/patient-access/abha', 'abha', {
      patientId: abhaForm.patientId,
      abhaNumber: abhaForm.abhaNumber,
      abhaAddress: abhaForm.abhaAddress || null,
      notes: abhaForm.notes || null,
    });
    if (ok) {
      setAbhaForm(emptyAbhaForm);
      setNotice('ABHA link saved.');
    }
  }

  async function createAppointment() {
    const ok = await act('/patient-access/appointments', 'appt', {
      patientId: apptForm.patientId,
      department: apptForm.department,
      doctorName: apptForm.doctorName || null,
      appointmentDate: apptForm.appointmentDate,
      slot: apptForm.slot || null,
      source: apptForm.source,
      notes: apptForm.notes || null,
    });
    if (ok) {
      setApptForm(emptyApptForm);
      setNotice('Appointment requested.');
    }
  }

  async function createPayment() {
    const ok = await act('/patient-access/payments', 'payment', {
      patientId: paymentForm.patientId,
      invoiceId: paymentForm.invoiceId || null,
      amountInr: Number(paymentForm.amountInr),
      method: paymentForm.method,
      notes: paymentForm.notes || null,
    });
    if (ok) {
      setPaymentForm(emptyPaymentForm);
      setNotice('Payment created.');
    }
  }

  async function createCaregiver() {
    const ok = await act('/patient-access/caregivers', 'caregiver', {
      patientId: caregiverForm.patientId,
      caregiverName: caregiverForm.caregiverName,
      relation: caregiverForm.relation,
      phone: caregiverForm.phone,
      accessLevel: caregiverForm.accessLevel,
      consentRecorded: caregiverForm.consentRecorded,
      notes: caregiverForm.notes || null,
    });
    if (ok) {
      setCaregiverForm(emptyCaregiverForm);
      setNotice('Caregiver access granted.');
    }
  }

  async function createGrievance() {
    const ok = await act('/patient-access/grievances', 'grievance', {
      patientId: grievanceForm.patientId || null,
      category: grievanceForm.category,
      subject: grievanceForm.subject,
      description: grievanceForm.description,
      priority: grievanceForm.priority,
    });
    if (ok) {
      setGrievanceForm(emptyGrievanceForm);
      setNotice('Grievance recorded.');
    }
  }

  async function createDocument() {
    const ok = await act('/patient-access/documents', 'document', {
      patientId: docForm.patientId,
      documentType: docForm.documentType,
      documentReference: docForm.documentReference,
      languageCode: docForm.languageCode,
      notes: docForm.notes || null,
    });
    if (ok) {
      setDocForm(emptyDocForm);
      setNotice('Document access saved.');
    }
  }

  async function savePreference() {
    const ok = await act(
      '/patient-access/preferences',
      'pref',
      {
        patientId: prefForm.patientId,
        languageCode: prefForm.languageCode,
        channelPref: prefForm.channelPref,
        dataSharingConsent: prefForm.dataSharingConsent,
        marketingConsent: prefForm.marketingConsent,
      },
      'PUT',
    );
    if (ok) setNotice('Preference saved.');
  }

  const cards = summary
    ? [
        { label: 'Linked ABHA', value: String(summary.linkedAbha ?? 0) },
        { label: 'Confirmed appointments', value: String(summary.confirmedAppointments ?? 0) },
        { label: 'Pending payments', value: String(summary.pendingPayments ?? 0) },
        { label: 'Active caregivers', value: String(summary.activeCaregivers ?? 0) },
        { label: 'Open grievances', value: String(summary.openGrievances ?? 0) },
        { label: 'Available documents', value: String(summary.availableDocuments ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Patient access & super-app')}
        description="India patient access: ABHA linking, appointments, UPI payments, caregiver access, grievances, documents and consent preferences."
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
            <TabsTrigger value="abha">ABHA</TabsTrigger>
            <TabsTrigger value="appointments">Appointments</TabsTrigger>
            <TabsTrigger value="payments">Payments</TabsTrigger>
            <TabsTrigger value="caregivers">Caregivers</TabsTrigger>
            <TabsTrigger value="grievances">Grievances</TabsTrigger>
            <TabsTrigger value="documents">Documents</TabsTrigger>
            <TabsTrigger value="preferences">Preferences</TabsTrigger>
          </TabsList>

          <TabsContent value="abha">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>ABHA number</TableHead>
                      <TableHead>ABHA address</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Linked at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {abha.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No ABHA links recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {abha.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.abhaNumber}</TableCell>
                        <TableCell>{row.abhaAddress ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.linkStatus)}>{row.linkStatus}</Badge>
                        </TableCell>
                        <TableCell>{row.linkedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="patientaccess:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.linkStatus !== 'LINKED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `abha-${row.id}`}
                                  onClick={() => void act(`/patient-access/abha/${row.id}/status`, `abha-${row.id}`, { status: 'LINKED' }, 'PATCH')}
                                >
                                  Mark linked
                                </Button>
                              ) : (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `abha-${row.id}`}
                                  onClick={() => void act(`/patient-access/abha/${row.id}/status`, `abha-${row.id}`, { status: 'UNLINKED' }, 'PATCH')}
                                >
                                  Unlink
                                </Button>
                              )}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="patientaccess:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Link ABHA</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="ABHA patient ID" value={abhaForm.patientId} onChange={(e) => setAbhaForm({ ...abhaForm, patientId: e.target.value })} />
                      <Input label="ABHA number" value={abhaForm.abhaNumber} onChange={(e) => setAbhaForm({ ...abhaForm, abhaNumber: e.target.value })} />
                      <Input label="ABHA address" value={abhaForm.abhaAddress} onChange={(e) => setAbhaForm({ ...abhaForm, abhaAddress: e.target.value })} />
                      <Input label="ABHA notes" value={abhaForm.notes} onChange={(e) => setAbhaForm({ ...abhaForm, notes: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'abha' || !abhaForm.patientId.trim() || !abhaForm.abhaNumber.trim()}
                        onClick={() => void createAbha()}
                      >
                        Create ABHA link
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="appointments">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Department</TableHead>
                      <TableHead>Doctor</TableHead>
                      <TableHead>Date</TableHead>
                      <TableHead>Slot</TableHead>
                      <TableHead>Source</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {appointments.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No appointments booked.</TableCell>
                      </TableRow>
                    ) : null}
                    {appointments.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.department}</TableCell>
                        <TableCell>{row.doctorName ?? '-'}</TableCell>
                        <TableCell>{row.appointmentDate}</TableCell>
                        <TableCell>{row.slot ?? '-'}</TableCell>
                        <TableCell>{row.source}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="patientaccess:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REQUESTED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `appt-${row.id}`}
                                  onClick={() => void act(`/patient-access/appointments/${row.id}/status`, `appt-${row.id}`, { status: 'CONFIRMED' }, 'PATCH')}
                                >
                                  Confirm
                                </Button>
                              ) : null}
                              {row.status === 'CONFIRMED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `appt-${row.id}`}
                                  onClick={() => void act(`/patient-access/appointments/${row.id}/status`, `appt-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete
                                </Button>
                              ) : null}
                              {['REQUESTED', 'CONFIRMED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `appt-${row.id}`}
                                  onClick={() => void act(`/patient-access/appointments/${row.id}/status`, `appt-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                >
                                  Cancel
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

              <Can anyOf="patientaccess:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New appointment</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Appointment patient ID" value={apptForm.patientId} onChange={(e) => setApptForm({ ...apptForm, patientId: e.target.value })} />
                      <Input label="Department" value={apptForm.department} onChange={(e) => setApptForm({ ...apptForm, department: e.target.value })} />
                      <Input label="Doctor name" value={apptForm.doctorName} onChange={(e) => setApptForm({ ...apptForm, doctorName: e.target.value })} />
                      <Input
                        label="Appointment date"
                        type="date"
                        value={apptForm.appointmentDate}
                        onChange={(e) => setApptForm({ ...apptForm, appointmentDate: e.target.value })}
                      />
                      <Input label="Slot" value={apptForm.slot} onChange={(e) => setApptForm({ ...apptForm, slot: e.target.value })} />
                      <Select label="Source" value={apptForm.source} onChange={(e) => setApptForm({ ...apptForm, source: e.target.value })}>
                        {APPOINTMENT_SOURCES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Input label="Appointment notes" value={apptForm.notes} onChange={(e) => setApptForm({ ...apptForm, notes: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'appt' || !apptForm.patientId.trim() || !apptForm.department.trim() || !apptForm.appointmentDate}
                        onClick={() => void createAppointment()}
                      >
                        Request appointment
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="payments">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Amount (INR)</TableHead>
                      <TableHead>Method</TableHead>
                      <TableHead>UPI intent reference</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Paid at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {payments.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No payments recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {payments.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.amountInr}</TableCell>
                        <TableCell>{row.method}</TableCell>
                        <TableCell>{row.upiIntentReference ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.paidAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="patientaccess:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `pay-${row.id}`}
                                    onClick={() => void act(`/patient-access/payments/${row.id}/status`, `pay-${row.id}`, { status: 'PAID' }, 'PATCH')}
                                  >
                                    Mark paid
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `pay-${row.id}`}
                                    onClick={() => void act(`/patient-access/payments/${row.id}/status`, `pay-${row.id}`, { status: 'FAILED' }, 'PATCH')}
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

              <Can anyOf="patientaccess:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New payment</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Payment patient ID" value={paymentForm.patientId} onChange={(e) => setPaymentForm({ ...paymentForm, patientId: e.target.value })} />
                      <Input label="Invoice ID" value={paymentForm.invoiceId} onChange={(e) => setPaymentForm({ ...paymentForm, invoiceId: e.target.value })} />
                      <Input label="Amount (INR)" value={paymentForm.amountInr} onChange={(e) => setPaymentForm({ ...paymentForm, amountInr: e.target.value })} />
                      <Select label="Payment method" value={paymentForm.method} onChange={(e) => setPaymentForm({ ...paymentForm, method: e.target.value })}>
                        {PAYMENT_METHODS.map((m) => (
                          <option key={m} value={m}>
                            {m}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Input label="Payment notes" value={paymentForm.notes} onChange={(e) => setPaymentForm({ ...paymentForm, notes: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'payment' || !paymentForm.patientId.trim() || !paymentForm.amountInr.trim()}
                        onClick={() => void createPayment()}
                      >
                        Create payment
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="caregivers">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Caregiver</TableHead>
                      <TableHead>Relation</TableHead>
                      <TableHead>Phone</TableHead>
                      <TableHead>Access</TableHead>
                      <TableHead>Consent</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {caregivers.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No caregiver access granted.</TableCell>
                      </TableRow>
                    ) : null}
                    {caregivers.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.caregiverName}</TableCell>
                        <TableCell>{row.relation}</TableCell>
                        <TableCell>{row.phone}</TableCell>
                        <TableCell>{row.accessLevel}</TableCell>
                        <TableCell>{row.consentRecorded ? 'Recorded' : 'Pending'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="patientaccess:write:case">
                            {row.status === 'ACTIVE' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `cg-${row.id}`}
                                onClick={() => void act(`/patient-access/caregivers/${row.id}/revoke`, `cg-${row.id}`, {}, 'PATCH')}
                              >
                                Revoke
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="patientaccess:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Grant caregiver access</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Caregiver patient ID" value={caregiverForm.patientId} onChange={(e) => setCaregiverForm({ ...caregiverForm, patientId: e.target.value })} />
                      <Input label="Caregiver name" value={caregiverForm.caregiverName} onChange={(e) => setCaregiverForm({ ...caregiverForm, caregiverName: e.target.value })} />
                      <Input label="Relation" value={caregiverForm.relation} onChange={(e) => setCaregiverForm({ ...caregiverForm, relation: e.target.value })} />
                      <Input label="Caregiver phone" value={caregiverForm.phone} onChange={(e) => setCaregiverForm({ ...caregiverForm, phone: e.target.value })} />
                      <Select label="Access level" value={caregiverForm.accessLevel} onChange={(e) => setCaregiverForm({ ...caregiverForm, accessLevel: e.target.value })}>
                        {ACCESS_LEVELS.map((l) => (
                          <option key={l} value={l}>
                            {l}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input
                        type="checkbox"
                        checked={caregiverForm.consentRecorded}
                        onChange={(e) => setCaregiverForm({ ...caregiverForm, consentRecorded: e.target.checked })}
                      />
                      Patient consent recorded
                    </label>
                    <div>
                      <Button
                        disabled={
                          busy === 'caregiver' ||
                          !caregiverForm.patientId.trim() ||
                          !caregiverForm.caregiverName.trim() ||
                          !caregiverForm.relation.trim() ||
                          !caregiverForm.phone.trim()
                        }
                        onClick={() => void createCaregiver()}
                      >
                        Grant access
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="grievances">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Category</TableHead>
                      <TableHead>Subject</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Resolution</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {grievances.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No grievances recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {grievances.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.category}</TableCell>
                        <TableCell>{row.subject}</TableCell>
                        <TableCell>{row.priority}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.resolutionNotes ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="patientaccess:manage:grievance">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `gr-${row.id}`}
                                  onClick={() => void act(`/patient-access/grievances/${row.id}/status`, `gr-${row.id}`, { status: 'IN_PROGRESS' }, 'PATCH')}
                                >
                                  Start
                                </Button>
                              ) : null}
                              {['OPEN', 'IN_PROGRESS'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `gr-${row.id}`}
                                    onClick={() => void act(`/patient-access/grievances/${row.id}/status`, `gr-${row.id}`, { status: 'RESOLVED' }, 'PATCH')}
                                  >
                                    Resolve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `gr-${row.id}`}
                                    onClick={() => void act(`/patient-access/grievances/${row.id}/status`, `gr-${row.id}`, { status: 'CLOSED' }, 'PATCH')}
                                  >
                                    Close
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

              <Can anyOf="patientaccess:manage:grievance">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record grievance</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Grievance patient ID" value={grievanceForm.patientId} onChange={(e) => setGrievanceForm({ ...grievanceForm, patientId: e.target.value })} />
                      <Select label="Grievance category" value={grievanceForm.category} onChange={(e) => setGrievanceForm({ ...grievanceForm, category: e.target.value })}>
                        {GRIEVANCE_CATEGORIES.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Select label="Grievance priority" value={grievanceForm.priority} onChange={(e) => setGrievanceForm({ ...grievanceForm, priority: e.target.value })}>
                        {GRIEVANCE_PRIORITIES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                      <Input label="Grievance subject" value={grievanceForm.subject} onChange={(e) => setGrievanceForm({ ...grievanceForm, subject: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Grievance description"
                      rows={2}
                      value={grievanceForm.description}
                      onChange={(e) => setGrievanceForm({ ...grievanceForm, description: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'grievance' || !grievanceForm.subject.trim() || !grievanceForm.description.trim()}
                        onClick={() => void createGrievance()}
                      >
                        Open grievance
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="documents">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Reference</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Delivered at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {documents.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No document access records.</TableCell>
                      </TableRow>
                    ) : null}
                    {documents.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.documentType}</TableCell>
                        <TableCell>{row.documentReference}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.deliveredAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="patientaccess:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {['AVAILABLE', 'REQUESTED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `doc-${row.id}`}
                                  onClick={() => void act(`/patient-access/documents/${row.id}/status`, `doc-${row.id}`, { status: 'DELIVERED' }, 'PATCH')}
                                >
                                  Mark delivered
                                </Button>
                              ) : null}
                              {row.status !== 'EXPIRED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `doc-${row.id}`}
                                  onClick={() => void act(`/patient-access/documents/${row.id}/status`, `doc-${row.id}`, { status: 'EXPIRED' }, 'PATCH')}
                                >
                                  Expire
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

              <Can anyOf="patientaccess:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add document access</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Document patient ID" value={docForm.patientId} onChange={(e) => setDocForm({ ...docForm, patientId: e.target.value })} />
                      <Select label="Document type" value={docForm.documentType} onChange={(e) => setDocForm({ ...docForm, documentType: e.target.value })}>
                        {DOCUMENT_TYPES.map((d) => (
                          <option key={d} value={d}>
                            {d}
                          </option>
                        ))}
                      </Select>
                      <Input label="Document reference" value={docForm.documentReference} onChange={(e) => setDocForm({ ...docForm, documentReference: e.target.value })} />
                      <Input label="Document language" value={docForm.languageCode} onChange={(e) => setDocForm({ ...docForm, languageCode: e.target.value })} />
                    </div>
                    <Input label="Document notes" value={docForm.notes} onChange={(e) => setDocForm({ ...docForm, notes: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'document' || !docForm.patientId.trim() || !docForm.documentReference.trim()}
                        onClick={() => void createDocument()}
                      >
                        Save document access
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="preferences">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Channel</TableHead>
                      <TableHead>Data sharing</TableHead>
                      <TableHead>Marketing</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {preferences.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No preferences recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {preferences.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>{row.channelPref}</TableCell>
                        <TableCell>{row.dataSharingConsent ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{row.marketingConsent ? 'Yes' : 'No'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="patientaccess:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Upsert preference</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Preference patient ID" value={prefForm.patientId} onChange={(e) => setPrefForm({ ...prefForm, patientId: e.target.value })} />
                    <Input label="Preferred language" value={prefForm.languageCode} onChange={(e) => setPrefForm({ ...prefForm, languageCode: e.target.value })} />
                    <Select label="Preferred channel" value={prefForm.channelPref} onChange={(e) => setPrefForm({ ...prefForm, channelPref: e.target.value })}>
                      {CHANNEL_PREFS.map((c) => (
                        <option key={c} value={c}>
                          {c}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ display: 'flex', gap: 16, flexWrap: 'wrap', margin: '10px 0' }}>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input
                        type="checkbox"
                        checked={prefForm.dataSharingConsent}
                        onChange={(e) => setPrefForm({ ...prefForm, dataSharingConsent: e.target.checked })}
                      />
                      Data sharing consent
                    </label>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input
                        type="checkbox"
                        checked={prefForm.marketingConsent}
                        onChange={(e) => setPrefForm({ ...prefForm, marketingConsent: e.target.checked })}
                      />
                      Marketing consent
                    </label>
                  </div>
                  <Button disabled={busy === 'pref' || !prefForm.patientId.trim()} onClick={() => void savePreference()}>
                    Save preference
                  </Button>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>
        </Tabs>
      </Stack>
    </div>
  );
}
