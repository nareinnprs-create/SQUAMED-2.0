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

const NOTE_TYPES = ['PROGRESS', 'CONSULT', 'DISCHARGE', 'REFERRAL', 'DEATH'];
const ORDER_TYPES = ['DRUG', 'LAB', 'RADIOLOGY', 'PROCEDURE', 'DIET', 'REFERRAL'];
const ORDER_PRIORITIES = ['STAT', 'URGENT', 'ROUTINE'];
const ALERT_TYPES = ['ALLERGY', 'ISOLATION', 'FALL_RISK', 'DNR', 'CRITICAL'];
const ALERT_SEVERITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];

interface ChartNote {
  id: string;
  patientId: string;
  encounterId: string | null;
  noteType: string;
  specialty: string | null;
  content: string | null;
  languageCode: string;
  status: string;
  signedBy: string | null;
  signedAt: string | null;
}

interface ClinicalOrder {
  id: string;
  patientId: string;
  encounterId: string | null;
  orderType: string;
  itemName: string;
  details: string | null;
  priority: string;
  status: string;
  orderedAt: string | null;
}

interface PatientAlert {
  id: string;
  patientId: string;
  alertType: string;
  severity: string;
  description: string | null;
  status: string;
}

interface CareTeamMember {
  id: string;
  patientId: string;
  staffId: string | null;
  staffName: string;
  roleCode: string;
  specialty: string | null;
  status: string;
}

interface ChartDocument {
  id: string;
  patientId: string;
  documentType: string;
  title: string;
  referenceRef: string | null;
  languageCode: string;
  status: string;
}

interface DischargeChecklistItem {
  id: string;
  patientId: string;
  admissionId: string | null;
  itemName: string;
  completed: boolean;
  status: string;
  completedAt: string | null;
}

interface ReferralLetter {
  id: string;
  patientId: string;
  referredTo: string;
  reason: string | null;
  languageCode: string;
  status: string;
  approvedBy: string | null;
  approvedAt: string | null;
}

interface TimelineItem {
  kind: string;
  id: string | null;
  patientId: string;
  title: string;
  detail: string | null;
  status: string | null;
  createdAt: string | null;
}

interface Summary {
  draftNotes: number;
  signedNotes: number;
  openOrders: number;
  activeAlerts: number;
  activeCareTeam: number;
  availableDocuments: number;
  pendingChecklist: number;
  pendingReferrals: number;
}

const emptyNoteForm = { patientId: '', noteType: 'PROGRESS', specialty: '', content: '', languageCode: 'en' };
const emptyOrderForm = { patientId: '', orderType: 'LAB', itemName: '', details: '', priority: 'ROUTINE' };
const emptyAlertForm = { patientId: '', alertType: 'ALLERGY', severity: 'HIGH', description: '' };
const emptyCareTeamForm = { patientId: '', staffName: '', roleCode: 'DOCTOR', specialty: '' };
const emptyDocForm = { patientId: '', documentType: 'REPORT', title: '', referenceRef: '', languageCode: 'en' };
const emptyChecklistForm = { patientId: '', itemName: '' };
const emptyReferralForm = { patientId: '', referredTo: '', reason: '', languageCode: 'en' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['SIGNED', 'COMPLETED', 'ACKNOWLEDGED', 'AVAILABLE', 'DELIVERED', 'ACTIVE', 'APPROVED', 'SENT', 'AMENDED'].includes(upper)) {
    return 'success';
  }
  if (['CANCELLED', 'RESOLVED', 'INACTIVE'].includes(upper)) return 'critical';
  if (['DRAFT', 'ORDERED', 'PENDING', 'REQUESTED'].includes(upper)) return 'warning';
  return 'neutral';
}

export function ClinicalChartWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('notes');
  const [patientFilter, setPatientFilter] = useState('');
  const [signerId, setSignerId] = useState('');
  const [notes, setNotes] = useState<ChartNote[]>([]);
  const [orders, setOrders] = useState<ClinicalOrder[]>([]);
  const [alerts, setAlerts] = useState<PatientAlert[]>([]);
  const [careTeam, setCareTeam] = useState<CareTeamMember[]>([]);
  const [documents, setDocuments] = useState<ChartDocument[]>([]);
  const [checklist, setChecklist] = useState<DischargeChecklistItem[]>([]);
  const [referrals, setReferrals] = useState<ReferralLetter[]>([]);
  const [timeline, setTimeline] = useState<TimelineItem[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [noteForm, setNoteForm] = useState(emptyNoteForm);
  const [orderForm, setOrderForm] = useState(emptyOrderForm);
  const [alertForm, setAlertForm] = useState(emptyAlertForm);
  const [careTeamForm, setCareTeamForm] = useState(emptyCareTeamForm);
  const [docForm, setDocForm] = useState(emptyDocForm);
  const [checklistForm, setChecklistForm] = useState(emptyChecklistForm);
  const [referralForm, setReferralForm] = useState(emptyReferralForm);

  const load = useCallback(async () => {
    try {
      const patientId = patientFilter.trim();
      const query = patientId ? `?patientId=${encodeURIComponent(patientId)}` : '';
      const [nt, or, al, ct, doc, cl, rf, tl, sum] = await Promise.all([
        apiFetch<ChartNote[]>(`/clinical-chart/notes${query}`).catch(() => [] as ChartNote[]),
        apiFetch<ClinicalOrder[]>(`/clinical-chart/orders${query}`).catch(() => [] as ClinicalOrder[]),
        apiFetch<PatientAlert[]>(`/clinical-chart/alerts${query}`).catch(() => [] as PatientAlert[]),
        apiFetch<CareTeamMember[]>(`/clinical-chart/care-team${query}`).catch(() => [] as CareTeamMember[]),
        apiFetch<ChartDocument[]>(`/clinical-chart/documents${query}`).catch(() => [] as ChartDocument[]),
        apiFetch<DischargeChecklistItem[]>(`/clinical-chart/discharge-checklist${query}`).catch(() => [] as DischargeChecklistItem[]),
        apiFetch<ReferralLetter[]>(`/clinical-chart/referral-letters${query}`).catch(() => [] as ReferralLetter[]),
        patientId
          ? apiFetch<TimelineItem[]>(`/clinical-chart/patient/${encodeURIComponent(patientId)}/timeline`).catch(() => [] as TimelineItem[])
          : Promise.resolve([] as TimelineItem[]),
        apiFetch<Summary>('/clinical-chart/summary').catch(() => null),
      ]);
      setNotes(Array.isArray(nt) ? nt : []);
      setOrders(Array.isArray(or) ? or : []);
      setAlerts(Array.isArray(al) ? al : []);
      setCareTeam(Array.isArray(ct) ? ct : []);
      setDocuments(Array.isArray(doc) ? doc : []);
      setChecklist(Array.isArray(cl) ? cl : []);
      setReferrals(Array.isArray(rf) ? rf : []);
      setTimeline(Array.isArray(tl) ? tl : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load clinical chart workspace');
    }
  }, [apiFetch, patientFilter]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['clinicalchart'], load);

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

  async function createNote() {
    const ok = await act('/clinical-chart/notes', 'note', {
      patientId: noteForm.patientId,
      noteType: noteForm.noteType,
      specialty: noteForm.specialty || null,
      content: noteForm.content || null,
      languageCode: noteForm.languageCode,
    });
    if (ok) {
      setNoteForm(emptyNoteForm);
      setNotice('Chart note drafted.');
    }
  }

  async function signNote(id: string) {
    const ok = await act(
      `/clinical-chart/notes/${id}/status`,
      `note-${id}`,
      { status: 'SIGNED', signedBy: signerId.trim() || undefined },
      'PATCH',
    );
    if (ok) setNotice('Chart note signed.');
  }

  async function createOrder() {
    const ok = await act('/clinical-chart/orders', 'order', {
      patientId: orderForm.patientId,
      orderType: orderForm.orderType,
      itemName: orderForm.itemName,
      details: orderForm.details || null,
      priority: orderForm.priority,
    });
    if (ok) {
      setOrderForm(emptyOrderForm);
      setNotice('Clinical order created.');
    }
  }

  async function createAlert() {
    const ok = await act('/clinical-chart/alerts', 'alert', {
      patientId: alertForm.patientId,
      alertType: alertForm.alertType,
      severity: alertForm.severity,
      description: alertForm.description || null,
    });
    if (ok) {
      setAlertForm(emptyAlertForm);
      setNotice('Patient alert raised.');
    }
  }

  async function createCareTeamMember() {
    const ok = await act('/clinical-chart/care-team', 'careteam', {
      patientId: careTeamForm.patientId,
      staffName: careTeamForm.staffName,
      roleCode: careTeamForm.roleCode,
      specialty: careTeamForm.specialty || null,
    });
    if (ok) {
      setCareTeamForm(emptyCareTeamForm);
      setNotice('Care team member added.');
    }
  }

  async function createDocument() {
    const ok = await act('/clinical-chart/documents', 'document', {
      patientId: docForm.patientId,
      documentType: docForm.documentType,
      title: docForm.title,
      referenceRef: docForm.referenceRef || null,
      languageCode: docForm.languageCode,
    });
    if (ok) {
      setDocForm(emptyDocForm);
      setNotice('Chart document saved.');
    }
  }

  async function createChecklistItem() {
    const ok = await act('/clinical-chart/discharge-checklist', 'checklist', {
      patientId: checklistForm.patientId,
      itemName: checklistForm.itemName,
    });
    if (ok) {
      setChecklistForm(emptyChecklistForm);
      setNotice('Discharge checklist item added.');
    }
  }

  async function createReferral() {
    const ok = await act('/clinical-chart/referral-letters', 'referral', {
      patientId: referralForm.patientId,
      referredTo: referralForm.referredTo,
      reason: referralForm.reason || null,
      languageCode: referralForm.languageCode,
    });
    if (ok) {
      setReferralForm(emptyReferralForm);
      setNotice('Referral letter drafted.');
    }
  }

  const cards = summary
    ? [
        { label: 'Draft notes', value: String(summary.draftNotes ?? 0) },
        { label: 'Signed notes', value: String(summary.signedNotes ?? 0) },
        { label: 'Open orders', value: String(summary.openOrders ?? 0) },
        { label: 'Active alerts', value: String(summary.activeAlerts ?? 0) },
        { label: 'Active care team', value: String(summary.activeCareTeam ?? 0) },
        { label: 'Available documents', value: String(summary.availableDocuments ?? 0) },
        { label: 'Pending checklist', value: String(summary.pendingChecklist ?? 0) },
        { label: 'Pending referrals', value: String(summary.pendingReferrals ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Clinical Chart & Patient 360')}
        description="Clinical notes, orders, alerts, care team, documents, discharge checklist, referral letters and patient timeline."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
            <Input
              label="Patient selector"
              value={patientFilter}
              onChange={(e) => setPatientFilter(e.target.value)}
            />
            <Input
              label="Signer user ID"
              value={signerId}
              onChange={(e) => setSignerId(e.target.value)}
            />
          </div>
        </ContentPanel>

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
            <TabsTrigger value="notes">Notes</TabsTrigger>
            <TabsTrigger value="orders">Orders</TabsTrigger>
            <TabsTrigger value="alerts">Alerts</TabsTrigger>
            <TabsTrigger value="care-team">Care team</TabsTrigger>
            <TabsTrigger value="documents">Documents</TabsTrigger>
            <TabsTrigger value="discharge-checklist">Discharge checklist</TabsTrigger>
            <TabsTrigger value="referral-letters">Referral letters</TabsTrigger>
            <TabsTrigger value="timeline">Timeline</TabsTrigger>
          </TabsList>

          <TabsContent value="notes">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Specialty</TableHead>
                      <TableHead>Content</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Signed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {notes.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No chart notes recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {notes.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.noteType}</TableCell>
                        <TableCell>{row.specialty ?? '-'}</TableCell>
                        <TableCell>{row.content ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.signedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="clinicalchart:sign:note">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `note-${row.id}`}
                                  onClick={() => void signNote(row.id)}
                                >
                                  Sign
                                </Button>
                              ) : null}
                              {row.status === 'SIGNED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `note-${row.id}`}
                                  onClick={() =>
                                    void act(`/clinical-chart/notes/${row.id}/status`, `note-${row.id}`, { status: 'AMENDED' }, 'PATCH')
                                  }
                                >
                                  Amend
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

              <Can anyOf="clinicalchart:write:chart">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New chart note</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Note patient ID" value={noteForm.patientId} onChange={(e) => setNoteForm({ ...noteForm, patientId: e.target.value })} />
                      <Select label="Note type" value={noteForm.noteType} onChange={(e) => setNoteForm({ ...noteForm, noteType: e.target.value })}>
                        {NOTE_TYPES.map((n) => (
                          <option key={n} value={n}>
                            {n}
                          </option>
                        ))}
                      </Select>
                      <Input label="Note specialty" value={noteForm.specialty} onChange={(e) => setNoteForm({ ...noteForm, specialty: e.target.value })} />
                      <Input label="Note language" value={noteForm.languageCode} onChange={(e) => setNoteForm({ ...noteForm, languageCode: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Note content"
                      rows={3}
                      value={noteForm.content}
                      onChange={(e) => setNoteForm({ ...noteForm, content: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'note' || !noteForm.patientId.trim()}
                        onClick={() => void createNote()}
                      >
                        Create note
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
                      <TableHead>Patient</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Item</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {orders.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No clinical orders.</TableCell>
                      </TableRow>
                    ) : null}
                    {orders.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.orderType}</TableCell>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>{row.priority}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="clinicalchart:write:chart">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ORDERED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `order-${row.id}`}
                                  onClick={() => void act(`/clinical-chart/orders/${row.id}/status`, `order-${row.id}`, { status: 'ACKNOWLEDGED' }, 'PATCH')}
                                >
                                  Acknowledge
                                </Button>
                              ) : null}
                              {['ORDERED', 'ACKNOWLEDGED'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `order-${row.id}`}
                                    onClick={() => void act(`/clinical-chart/orders/${row.id}/status`, `order-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `order-${row.id}`}
                                    onClick={() => void act(`/clinical-chart/orders/${row.id}/status`, `order-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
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

              <Can anyOf="clinicalchart:write:chart">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New clinical order</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Order patient ID" value={orderForm.patientId} onChange={(e) => setOrderForm({ ...orderForm, patientId: e.target.value })} />
                      <Select label="Order type" value={orderForm.orderType} onChange={(e) => setOrderForm({ ...orderForm, orderType: e.target.value })}>
                        {ORDER_TYPES.map((o) => (
                          <option key={o} value={o}>
                            {o}
                          </option>
                        ))}
                      </Select>
                      <Input label="Order item" value={orderForm.itemName} onChange={(e) => setOrderForm({ ...orderForm, itemName: e.target.value })} />
                      <Select label="Order priority" value={orderForm.priority} onChange={(e) => setOrderForm({ ...orderForm, priority: e.target.value })}>
                        {ORDER_PRIORITIES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Textarea
                      aria-label="Order details"
                      rows={2}
                      value={orderForm.details}
                      onChange={(e) => setOrderForm({ ...orderForm, details: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'order' || !orderForm.patientId.trim() || !orderForm.itemName.trim()}
                        onClick={() => void createOrder()}
                      >
                        Create order
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="alerts">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Alert</TableHead>
                      <TableHead>Severity</TableHead>
                      <TableHead>Description</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {alerts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No patient alerts.</TableCell>
                      </TableRow>
                    ) : null}
                    {alerts.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.alertType}</TableCell>
                        <TableCell>{row.severity}</TableCell>
                        <TableCell>{row.description ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="clinicalchart:write:chart">
                            {row.status === 'ACTIVE' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `alert-${row.id}`}
                                onClick={() => void act(`/clinical-chart/alerts/${row.id}/status`, `alert-${row.id}`, { status: 'RESOLVED' }, 'PATCH')}
                              >
                                Resolve
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="clinicalchart:write:chart">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Raise patient alert</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Alert patient ID" value={alertForm.patientId} onChange={(e) => setAlertForm({ ...alertForm, patientId: e.target.value })} />
                      <Select label="Alert type" value={alertForm.alertType} onChange={(e) => setAlertForm({ ...alertForm, alertType: e.target.value })}>
                        {ALERT_TYPES.map((a) => (
                          <option key={a} value={a}>
                            {a}
                          </option>
                        ))}
                      </Select>
                      <Select label="Alert severity" value={alertForm.severity} onChange={(e) => setAlertForm({ ...alertForm, severity: e.target.value })}>
                        {ALERT_SEVERITIES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Textarea
                      aria-label="Alert description"
                      rows={2}
                      value={alertForm.description}
                      onChange={(e) => setAlertForm({ ...alertForm, description: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'alert' || !alertForm.patientId.trim()}
                        onClick={() => void createAlert()}
                      >
                        Raise alert
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="care-team">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Staff</TableHead>
                      <TableHead>Role</TableHead>
                      <TableHead>Specialty</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {careTeam.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No care team members.</TableCell>
                      </TableRow>
                    ) : null}
                    {careTeam.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.staffName}</TableCell>
                        <TableCell>{row.roleCode}</TableCell>
                        <TableCell>{row.specialty ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="clinicalchart:write:chart">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `ct-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/clinical-chart/care-team/${row.id}/status`,
                                  `ct-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="clinicalchart:write:chart">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add care team member</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Care team patient ID" value={careTeamForm.patientId} onChange={(e) => setCareTeamForm({ ...careTeamForm, patientId: e.target.value })} />
                      <Input label="Staff name" value={careTeamForm.staffName} onChange={(e) => setCareTeamForm({ ...careTeamForm, staffName: e.target.value })} />
                      <Input label="Role code" value={careTeamForm.roleCode} onChange={(e) => setCareTeamForm({ ...careTeamForm, roleCode: e.target.value })} />
                      <Input label="Staff specialty" value={careTeamForm.specialty} onChange={(e) => setCareTeamForm({ ...careTeamForm, specialty: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'careteam' || !careTeamForm.patientId.trim() || !careTeamForm.staffName.trim() || !careTeamForm.roleCode.trim()}
                        onClick={() => void createCareTeamMember()}
                      >
                        Add member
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
                      <TableHead>Title</TableHead>
                      <TableHead>Reference</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {documents.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No chart documents.</TableCell>
                      </TableRow>
                    ) : null}
                    {documents.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.documentType}</TableCell>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.referenceRef ?? '-'}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="clinicalchart:write:chart">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'AVAILABLE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `doc-${row.id}`}
                                  onClick={() => void act(`/clinical-chart/documents/${row.id}/status`, `doc-${row.id}`, { status: 'REQUESTED' }, 'PATCH')}
                                >
                                  Request
                                </Button>
                              ) : null}
                              {row.status !== 'DELIVERED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `doc-${row.id}`}
                                  onClick={() => void act(`/clinical-chart/documents/${row.id}/status`, `doc-${row.id}`, { status: 'DELIVERED' }, 'PATCH')}
                                >
                                  Deliver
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

              <Can anyOf="clinicalchart:write:chart">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add chart document</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Document patient ID" value={docForm.patientId} onChange={(e) => setDocForm({ ...docForm, patientId: e.target.value })} />
                      <Input label="Document type" value={docForm.documentType} onChange={(e) => setDocForm({ ...docForm, documentType: e.target.value })} />
                      <Input label="Document title" value={docForm.title} onChange={(e) => setDocForm({ ...docForm, title: e.target.value })} />
                      <Input label="Document reference" value={docForm.referenceRef} onChange={(e) => setDocForm({ ...docForm, referenceRef: e.target.value })} />
                      <Input label="Document language" value={docForm.languageCode} onChange={(e) => setDocForm({ ...docForm, languageCode: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'document' || !docForm.patientId.trim() || !docForm.title.trim()}
                        onClick={() => void createDocument()}
                      >
                        Save document
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="discharge-checklist">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Item</TableHead>
                      <TableHead>Completed</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {checklist.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No discharge checklist items.</TableCell>
                      </TableRow>
                    ) : null}
                    {checklist.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>{row.completed ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="clinicalchart:write:chart">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `cl-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/clinical-chart/discharge-checklist/${row.id}/status`,
                                  `cl-${row.id}`,
                                  { status: row.status === 'COMPLETED' ? 'PENDING' : 'COMPLETED' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'COMPLETED' ? 'Reopen' : 'Complete'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="clinicalchart:write:chart">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add checklist item</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Checklist patient ID" value={checklistForm.patientId} onChange={(e) => setChecklistForm({ ...checklistForm, patientId: e.target.value })} />
                    <Input label="Checklist item" value={checklistForm.itemName} onChange={(e) => setChecklistForm({ ...checklistForm, itemName: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'checklist' || !checklistForm.patientId.trim() || !checklistForm.itemName.trim()}
                      onClick={() => void createChecklistItem()}
                    >
                      Add item
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="referral-letters">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Referred to</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {referrals.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No referral letters.</TableCell>
                      </TableRow>
                    ) : null}
                    {referrals.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.referredTo}</TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="clinicalchart:write:chart">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `rf-${row.id}`}
                                  onClick={() => void act(`/clinical-chart/referral-letters/${row.id}/status`, `rf-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                >
                                  Approve
                                </Button>
                              ) : null}
                              {['DRAFT', 'APPROVED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `rf-${row.id}`}
                                  onClick={() => void act(`/clinical-chart/referral-letters/${row.id}/status`, `rf-${row.id}`, { status: 'SENT' }, 'PATCH')}
                                >
                                  Send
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

              <Can anyOf="clinicalchart:write:chart">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New referral letter</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Referral patient ID" value={referralForm.patientId} onChange={(e) => setReferralForm({ ...referralForm, patientId: e.target.value })} />
                      <Input label="Referred to" value={referralForm.referredTo} onChange={(e) => setReferralForm({ ...referralForm, referredTo: e.target.value })} />
                      <Input label="Referral language" value={referralForm.languageCode} onChange={(e) => setReferralForm({ ...referralForm, languageCode: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Referral reason"
                      rows={2}
                      value={referralForm.reason}
                      onChange={(e) => setReferralForm({ ...referralForm, reason: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'referral' || !referralForm.patientId.trim() || !referralForm.referredTo.trim()}
                        onClick={() => void createReferral()}
                      >
                        Create referral
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="timeline">
            <ContentPanel>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Kind</TableHead>
                    <TableHead>Title</TableHead>
                    <TableHead>Detail</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead>Created at</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {timeline.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={5}>Enter a patient selector to load the patient timeline.</TableCell>
                    </TableRow>
                  ) : null}
                  {timeline.map((row) => (
                    <TableRow key={`${row.kind}-${row.id}`}>
                      <TableCell>{row.kind}</TableCell>
                      <TableCell>{row.title}</TableCell>
                      <TableCell>{row.detail ?? '-'}</TableCell>
                      <TableCell>{row.status ? <Badge variant={statusTone(row.status)}>{row.status}</Badge> : '-'}</TableCell>
                      <TableCell>{row.createdAt ?? '-'}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </TabsContent>
        </Tabs>
      </Stack>
    </div>
  );
}
