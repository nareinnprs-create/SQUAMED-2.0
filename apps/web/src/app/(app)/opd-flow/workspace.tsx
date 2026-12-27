'use client';

import { useCallback, useEffect, useState } from 'react';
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
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
  Textarea,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { ConsultWorkspace, type ConsultNote, type ConsultOrder, type ConsultPrescription, type ConsultResultLink, type ConsultVisit } from '@/components/ux/consult-workspace';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { EntityField, PatientContextBanner, PatientField, StatusBadge, type StatusVariant } from '../frontdesk/journey-ui';

const ORDER_TYPES = ['LAB', 'RADIOLOGY', 'DRUG', 'PROCEDURE', 'REFERRAL'];

interface Followup {
  id: string;
  visitId: string | null;
  patientId: string | null;
  followUpDate: string | null;
  instructions: string | null;
  status: string;
}

interface Summary {
  todayVisits: number;
  waitingVisits: number;
  inConsultVisits: number;
  completedVisits: number;
  draftNotes: number;
  signedNotes: number;
  openOrders: number;
  pendingResults: number;
  escalatedResults: number;
  issuedPrescriptions: number;
  plannedFollowups: number;
}

const emptyVisitForm = { patientId: '', doctorId: '', visitDate: '', tokenNo: '', chiefComplaint: '' };
const emptyNoteForm = { visitId: '', patientId: '', subjective: '', objective: '', assessment: '', plan: '', languageCode: 'en' };
const emptyOrderForm = { visitId: '', patientId: '', orderType: 'LAB', itemName: '', details: '' };
const emptyResultForm = { visitId: '', orderId: '', resultSummary: '' };
const emptyRxForm = { visitId: '', patientId: '', drugName: '', dose: '', frequency: '', durationDays: '', languageCode: 'en' };
const emptyFollowupForm = { visitId: '', patientId: '', followUpDate: '', instructions: '' };

function statusTone(status: string): StatusVariant {
  const upper = status.toUpperCase();
  if (['COMPLETED', 'SIGNED', 'REVIEWED', 'DISPENSED', 'DONE'].includes(upper)) return 'success';
  if (['CANCELLED', 'ESCALATED', 'MISSED'].includes(upper)) return 'critical';
  if (['WAITING', 'PENDING', 'ORDERED', 'PLANNED', 'DRAFT', 'ISSUED'].includes(upper)) return 'warning';
  if (['IN_CONSULT', 'ACKNOWLEDGED'].includes(upper)) return 'information';
  return 'neutral';
}

export function OpdFlowWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('visits');
  const [visits, setVisits] = useState<ConsultVisit[]>([]);
  const [notes, setNotes] = useState<ConsultNote[]>([]);
  const [orders, setOrders] = useState<ConsultOrder[]>([]);
  const [results, setResults] = useState<ConsultResultLink[]>([]);
  const [prescriptions, setPrescriptions] = useState<ConsultPrescription[]>([]);
  const [followups, setFollowups] = useState<Followup[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [consultVisitId, setConsultVisitId] = useState<string | null>(null);
  const [signerId, setSignerId] = useState('');

  const [visitForm, setVisitForm] = useState(emptyVisitForm);
  const [noteForm, setNoteForm] = useState(emptyNoteForm);
  const [orderForm, setOrderForm] = useState(emptyOrderForm);
  const [resultForm, setResultForm] = useState(emptyResultForm);
  const [rxForm, setRxForm] = useState(emptyRxForm);
  const [followupForm, setFollowupForm] = useState(emptyFollowupForm);

  const load = useCallback(async () => {
    try {
      const [v, n, o, r, p, f, s] = await Promise.all([
        apiFetch<ConsultVisit[]>('/opd-flow/visits').catch(() => [] as ConsultVisit[]),
        apiFetch<ConsultNote[]>('/opd-flow/notes').catch(() => [] as ConsultNote[]),
        apiFetch<ConsultOrder[]>('/opd-flow/orders').catch(() => [] as ConsultOrder[]),
        apiFetch<ConsultResultLink[]>('/opd-flow/results').catch(() => [] as ConsultResultLink[]),
        apiFetch<ConsultPrescription[]>('/opd-flow/prescriptions').catch(() => [] as ConsultPrescription[]),
        apiFetch<Followup[]>('/opd-flow/followups').catch(() => [] as Followup[]),
        apiFetch<Summary>('/opd-flow/summary').catch(() => null),
      ]);
      setVisits(Array.isArray(v) ? v : []);
      setNotes(Array.isArray(n) ? n : []);
      setOrders(Array.isArray(o) ? o : []);
      setResults(Array.isArray(r) ? r : []);
      setPrescriptions(Array.isArray(p) ? p : []);
      setFollowups(Array.isArray(f) ? f : []);
      setSummary(s);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load OPD flow workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['opdflow'], load);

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

  async function createVisit() {
    const ok = await act('/opd-flow/visits', 'visit', {
      patientId: visitForm.patientId,
      doctorId: visitForm.doctorId || null,
      visitDate: visitForm.visitDate || null,
      tokenNo: visitForm.tokenNo || null,
      chiefComplaint: visitForm.chiefComplaint || null,
    });
    if (ok) {
      setVisitForm(emptyVisitForm);
      setNotice('Visit added to today list.');
    }
  }

  async function createNote() {
    const ok = await act('/opd-flow/notes', 'note', {
      visitId: noteForm.visitId || null,
      patientId: noteForm.patientId || null,
      subjective: noteForm.subjective || null,
      objective: noteForm.objective || null,
      assessment: noteForm.assessment || null,
      plan: noteForm.plan || null,
      languageCode: noteForm.languageCode,
    });
    if (ok) {
      setNoteForm(emptyNoteForm);
      setNotice('Note saved as draft.');
    }
  }

  async function createOrder() {
    const ok = await act('/opd-flow/orders', 'order', {
      visitId: orderForm.visitId || null,
      patientId: orderForm.patientId || null,
      orderType: orderForm.orderType,
      itemName: orderForm.itemName,
      details: orderForm.details || null,
    });
    if (ok) {
      setOrderForm(emptyOrderForm);
      setNotice('Order created.');
    }
  }

  async function createResult() {
    const ok = await act('/opd-flow/results', 'result', {
      visitId: resultForm.visitId || null,
      orderId: resultForm.orderId || null,
      resultSummary: resultForm.resultSummary || null,
    });
    if (ok) {
      setResultForm(emptyResultForm);
      setNotice('Result link created.');
    }
  }

  async function createPrescription() {
    const ok = await act('/opd-flow/prescriptions', 'rx', {
      visitId: rxForm.visitId || null,
      patientId: rxForm.patientId || null,
      drugName: rxForm.drugName,
      dose: rxForm.dose || null,
      frequency: rxForm.frequency || null,
      durationDays: rxForm.durationDays ? Number(rxForm.durationDays) : null,
      languageCode: rxForm.languageCode,
    });
    if (ok) {
      setRxForm(emptyRxForm);
      setNotice('Prescription issued.');
    }
  }

  async function createFollowup() {
    const ok = await act('/opd-flow/followups', 'followup', {
      visitId: followupForm.visitId || null,
      patientId: followupForm.patientId || null,
      followUpDate: followupForm.followUpDate || null,
      instructions: followupForm.instructions || null,
    });
    if (ok) {
      setFollowupForm(emptyFollowupForm);
      setNotice('Follow-up planned.');
    }
  }

  const consultVisit = visits.find((v) => v.id === consultVisitId) ?? null;

  const cards = summary
    ? [
        { label: 'Today visits', value: String(summary.todayVisits ?? 0) },
        { label: 'Waiting', value: String(summary.waitingVisits ?? 0) },
        { label: 'In consult', value: String(summary.inConsultVisits ?? 0) },
        { label: 'Draft notes', value: String(summary.draftNotes ?? 0) },
        { label: 'Signed notes', value: String(summary.signedNotes ?? 0) },
        { label: 'Pending results', value: String(summary.pendingResults ?? 0) },
        { label: 'Issued Rx', value: String(summary.issuedPrescriptions ?? 0) },
        { label: 'Planned follow-ups', value: String(summary.plannedFollowups ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('OPD Consultation Flow')}
        description="Today list, SOAP consultation, orders, results, prescriptions and follow-ups."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <PatientContextBanner />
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
            <TabsTrigger value="visits">Today visits</TabsTrigger>
            <TabsTrigger value="notes">Notes</TabsTrigger>
            <TabsTrigger value="orders">Orders</TabsTrigger>
            <TabsTrigger value="results">Results</TabsTrigger>
            <TabsTrigger value="prescriptions">Prescriptions</TabsTrigger>
            <TabsTrigger value="followups">Follow-ups</TabsTrigger>
          </TabsList>

          <TabsContent value="visits">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Doctor</TableHead>
                      <TableHead>Date</TableHead>
                      <TableHead>Token</TableHead>
                      <TableHead>Chief complaint</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {visits.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No visits yet — add the first walk-in visit below.</TableCell>
                      </TableRow>
                    ) : null}
                    {visits.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.doctorId ? row.doctorId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.visitDate}</TableCell>
                        <TableCell>{row.tokenNo ?? '-'}</TableCell>
                        <TableCell>{row.chiefComplaint ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="opdflow:write:opd">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'WAITING' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `visit-${row.id}`}
                                  onClick={async () => {
                                    const ok = await act(`/opd-flow/visits/${row.id}/status`, `visit-${row.id}`, { status: 'IN_CONSULT' }, 'PATCH');
                                    if (ok) setConsultVisitId(row.id);
                                  }}
                                >
                                  Start consult
                                </Button>
                              ) : null}
                              {row.status === 'IN_CONSULT' ? (
                                <>
                                  <Button size="sm" variant="outline" onClick={() => setConsultVisitId(row.id)}>
                                    Open consult
                                  </Button>
                                  <Button
                                    size="sm"
                                    disabled={busy === `visit-${row.id}`}
                                    onClick={() => void act(`/opd-flow/visits/${row.id}/status`, `visit-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                </>
                              ) : null}
                              {['WAITING', 'IN_CONSULT'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `visit-${row.id}`}
                                  onClick={() => void act(`/opd-flow/visits/${row.id}/status`, `visit-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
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

              {consultVisit ? (
                <ConsultWorkspace
                  apiFetch={apiFetch}
                  visit={consultVisit}
                  notes={notes}
                  orders={orders}
                  results={results}
                  prescriptions={prescriptions}
                  signedBy={signerId || consultVisit.doctorId || '00000000-0000-0000-0000-000000000000'}
                  onRefresh={load}
                  onNextPatient={() => setConsultVisitId(null)}
                />
              ) : null}

              <Can anyOf="opdflow:write:opd">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add walk-in visit</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientField
                        apiFetch={apiFetch}
                        label="Visit patient"
                        value={visitForm.patientId}
                        onChange={(patientId) => setVisitForm((f) => ({ ...f, patientId }))}
                      />
                      <EntityField
                        apiFetch={apiFetch}
                        kind="doctors"
                        label="Visit doctor"
                        value={visitForm.doctorId}
                        onChange={(doctorId) => setVisitForm((f) => ({ ...f, doctorId }))}
                      />
                      <Input label="Visit date" type="date" value={visitForm.visitDate} onChange={(e) => setVisitForm({ ...visitForm, visitDate: e.target.value })} />
                      <Input label="Token number" value={visitForm.tokenNo} onChange={(e) => setVisitForm({ ...visitForm, tokenNo: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Chief complaint"
                      rows={2}
                      value={visitForm.chiefComplaint}
                      onChange={(e) => setVisitForm({ ...visitForm, chiefComplaint: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'visit' || !visitForm.patientId.trim()} onClick={() => void createVisit()}>
                        Create visit
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="notes">
            <Stack gap={16}>
              <ContentPanel>
                <EntityField
                  apiFetch={apiFetch}
                  kind="doctors"
                  label="Signing doctor"
                  value={signerId}
                  onChange={setSignerId}
                />
              </ContentPanel>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Visit</TableHead>
                      <TableHead>Assessment</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {notes.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No notes recorded yet — create the first SOAP note below.</TableCell>
                      </TableRow>
                    ) : null}
                    {notes.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.visitId ? row.visitId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.assessment ?? '-'}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="opdflow:sign:note">
                            {row.status === 'DRAFT' ? (
                              <Button
                                size="sm"
                                disabled={busy === `note-${row.id}`}
                                onClick={() =>
                                  void act(`/opd-flow/notes/${row.id}/status`, `note-${row.id}`, { status: 'SIGNED', signedBy: signerId }, 'PATCH')
                                }
                              >
                                Sign note
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="opdflow:write:opd">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New SOAP note</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Note visit ID" value={noteForm.visitId} onChange={(e) => setNoteForm({ ...noteForm, visitId: e.target.value })} />
                      <PatientField
                        apiFetch={apiFetch}
                        label="Note patient"
                        value={noteForm.patientId}
                        onChange={(patientId) => setNoteForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Note language" value={noteForm.languageCode} onChange={(e) => setNoteForm({ ...noteForm, languageCode: e.target.value })} />
                    </div>
                    <Textarea aria-label="SOAP subjective" rows={2} placeholder="Subjective" value={noteForm.subjective} onChange={(e) => setNoteForm({ ...noteForm, subjective: e.target.value })} />
                    <Textarea aria-label="SOAP objective" rows={2} placeholder="Objective" value={noteForm.objective} onChange={(e) => setNoteForm({ ...noteForm, objective: e.target.value })} />
                    <Textarea aria-label="SOAP assessment" rows={2} placeholder="Assessment" value={noteForm.assessment} onChange={(e) => setNoteForm({ ...noteForm, assessment: e.target.value })} />
                    <Textarea aria-label="SOAP plan" rows={2} placeholder="Plan" value={noteForm.plan} onChange={(e) => setNoteForm({ ...noteForm, plan: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'note' || !noteForm.patientId.trim()} onClick={() => void createNote()}>
                        Save note
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="orders">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Visit</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Item</TableHead>
                      <TableHead>Details</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {orders.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No orders raised yet — create the first order below.</TableCell>
                      </TableRow>
                    ) : null}
                    {orders.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.visitId ? row.visitId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.orderType}</TableCell>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>{row.details ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="opdflow:write:opd">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ORDERED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `order-${row.id}`}
                                  onClick={() => void act(`/opd-flow/orders/${row.id}/status`, `order-${row.id}`, { status: 'ACKNOWLEDGED' }, 'PATCH')}
                                >
                                  Acknowledge
                                </Button>
                              ) : null}
                              {['ORDERED', 'ACKNOWLEDGED'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `order-${row.id}`}
                                    onClick={() => void act(`/opd-flow/orders/${row.id}/status`, `order-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `order-${row.id}`}
                                    onClick={() => void act(`/opd-flow/orders/${row.id}/status`, `order-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                  >
                                    Cancel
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

              <Can anyOf="opdflow:write:opd">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New order</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Order visit ID" value={orderForm.visitId} onChange={(e) => setOrderForm({ ...orderForm, visitId: e.target.value })} />
                      <PatientField
                        apiFetch={apiFetch}
                        label="Order patient"
                        value={orderForm.patientId}
                        onChange={(patientId) => setOrderForm((f) => ({ ...f, patientId }))}
                      />
                      <Select label="Order type" value={orderForm.orderType} onChange={(e) => setOrderForm({ ...orderForm, orderType: e.target.value })}>
                        {ORDER_TYPES.map((type) => (
                          <option key={type} value={type}>
                            {type}
                          </option>
                        ))}
                      </Select>
                      <Input label="Order item" value={orderForm.itemName} onChange={(e) => setOrderForm({ ...orderForm, itemName: e.target.value })} />
                    </div>
                    <Input label="Order details" value={orderForm.details} onChange={(e) => setOrderForm({ ...orderForm, details: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'order' || !orderForm.itemName.trim()} onClick={() => void createOrder()}>
                        Create order
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="results">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Visit</TableHead>
                      <TableHead>Order</TableHead>
                      <TableHead>Summary</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Reviewed by</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {results.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No results linked yet — link the first result below.</TableCell>
                      </TableRow>
                    ) : null}
                    {results.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.visitId ? row.visitId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.orderId ? row.orderId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.resultSummary ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.reviewedBy ? row.reviewedBy.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="opdflow:write:opd">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `result-${row.id}`}
                                    onClick={() => void act(`/opd-flow/results/${row.id}/status`, `result-${row.id}`, { status: 'REVIEWED', reviewedBy: signerId || null }, 'PATCH')}
                                  >
                                    Review
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `result-${row.id}`}
                                    onClick={() => void act(`/opd-flow/results/${row.id}/status`, `result-${row.id}`, { status: 'ESCALATED', reviewedBy: signerId || null }, 'PATCH')}
                                  >
                                    Escalate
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

              <Can anyOf="opdflow:write:opd">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Link result</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Result visit ID" value={resultForm.visitId} onChange={(e) => setResultForm({ ...resultForm, visitId: e.target.value })} />
                      <Input label="Result order ID" value={resultForm.orderId} onChange={(e) => setResultForm({ ...resultForm, orderId: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Result summary"
                      rows={2}
                      value={resultForm.resultSummary}
                      onChange={(e) => setResultForm({ ...resultForm, resultSummary: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'result' || (!resultForm.visitId.trim() && !resultForm.orderId.trim())} onClick={() => void createResult()}>
                        Create result link
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="prescriptions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Drug</TableHead>
                      <TableHead>Dose</TableHead>
                      <TableHead>Frequency</TableHead>
                      <TableHead>Days</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {prescriptions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No prescriptions issued yet — issue the first prescription below.</TableCell>
                      </TableRow>
                    ) : null}
                    {prescriptions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.drugName}</TableCell>
                        <TableCell>{row.dose ?? '-'}</TableCell>
                        <TableCell>{row.frequency ?? '-'}</TableCell>
                        <TableCell>{row.durationDays ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="opdflow:write:opd">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ISSUED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `rx-${row.id}`}
                                    onClick={() => void act(`/opd-flow/prescriptions/${row.id}/status`, `rx-${row.id}`, { status: 'DISPENSED' }, 'PATCH')}
                                  >
                                    Dispense
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `rx-${row.id}`}
                                    onClick={() => void act(`/opd-flow/prescriptions/${row.id}/status`, `rx-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                  >
                                    Cancel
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

              <Can anyOf="opdflow:write:opd">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New prescription</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Rx visit ID" value={rxForm.visitId} onChange={(e) => setRxForm({ ...rxForm, visitId: e.target.value })} />
                      <PatientField
                        apiFetch={apiFetch}
                        label="Rx patient"
                        value={rxForm.patientId}
                        onChange={(patientId) => setRxForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Rx drug" value={rxForm.drugName} onChange={(e) => setRxForm({ ...rxForm, drugName: e.target.value })} />
                      <Input label="Rx dose" value={rxForm.dose} onChange={(e) => setRxForm({ ...rxForm, dose: e.target.value })} />
                      <Input label="Rx frequency" value={rxForm.frequency} onChange={(e) => setRxForm({ ...rxForm, frequency: e.target.value })} />
                      <Input label="Rx duration days" value={rxForm.durationDays} onChange={(e) => setRxForm({ ...rxForm, durationDays: e.target.value })} />
                      <Input label="Rx language" value={rxForm.languageCode} onChange={(e) => setRxForm({ ...rxForm, languageCode: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'rx' || !rxForm.drugName.trim() || !rxForm.patientId.trim()} onClick={() => void createPrescription()}>
                        Issue prescription
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="followups">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Visit</TableHead>
                      <TableHead>Follow-up date</TableHead>
                      <TableHead>Instructions</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {followups.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No follow-ups planned yet — plan the first follow-up below.</TableCell>
                      </TableRow>
                    ) : null}
                    {followups.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.visitId ? row.visitId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.followUpDate ?? '-'}</TableCell>
                        <TableCell>{row.instructions ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="opdflow:write:opd">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PLANNED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `followup-${row.id}`}
                                    onClick={() => void act(`/opd-flow/followups/${row.id}/status`, `followup-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `followup-${row.id}`}
                                    onClick={() => void act(`/opd-flow/followups/${row.id}/status`, `followup-${row.id}`, { status: 'MISSED' }, 'PATCH')}
                                  >
                                    Mark missed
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

              <Can anyOf="opdflow:write:opd">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Plan follow-up</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Follow-up visit ID" value={followupForm.visitId} onChange={(e) => setFollowupForm({ ...followupForm, visitId: e.target.value })} />
                      <PatientField
                        apiFetch={apiFetch}
                        label="Follow-up patient"
                        value={followupForm.patientId}
                        onChange={(patientId) => setFollowupForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Follow-up date" type="date" value={followupForm.followUpDate} onChange={(e) => setFollowupForm({ ...followupForm, followUpDate: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Follow-up instructions"
                      rows={2}
                      value={followupForm.instructions}
                      onChange={(e) => setFollowupForm({ ...followupForm, instructions: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'followup' || !followupForm.followUpDate.trim()} onClick={() => void createFollowup()}>
                        Plan follow-up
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
