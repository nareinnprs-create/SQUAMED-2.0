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
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';

export const PATIENT360PLUS_SECTIONS = [
  'encounters',
  'notes',
  'orders',
  'medications',
  'labs',
  'radiology',
  'procedures',
  'documents',
  'consents',
  'billing',
  'insurance',
  'discharge',
  'appointments',
  'communication',
  'audit',
  'care-gaps',
  'summary',
] as const;

const SECTION_LABELS: Record<string, string> = {
  encounters: 'Encounters',
  notes: 'Notes',
  orders: 'Orders',
  medications: 'Medications',
  labs: 'Labs',
  radiology: 'Radiology',
  procedures: 'Procedures',
  documents: 'Documents',
  consents: 'Consents',
  billing: 'Billing',
  insurance: 'Insurance',
  discharge: 'Discharge',
  appointments: 'Appointments',
  communication: 'Communication',
  audit: 'Audit',
  'care-gaps': 'Care gaps',
  summary: 'Summary',
};

const GAP_TYPES = ['SCREENING', 'FOLLOW_UP', 'MEDICATION', 'VACCINATION', 'BILLING'];

interface CareGap {
  id: string;
  patientId: string;
  gapType: string;
  description: string | null;
  dueDate: string | null;
  status: string;
  resolvedAt: string | null;
}

interface SummaryCache {
  id: string;
  patientId: string;
  summaryJson: string | null;
  generatedAt: string | null;
  status: string;
}

interface PatientTimelineEvent {
  id: string;
  patientId: string;
  eventType: string;
  title: string;
  detail: string | null;
  occurredAt: string | null;
  status: string;
}

interface PatientOverview {
  patientId: string;
  summary: SummaryCache | null;
  careGaps: CareGap[];
  timelineEvents: PatientTimelineEvent[];
}

interface Patient360PlusSummaryStats {
  sectionViews?: number;
  openCareGaps?: number;
  resolvedCareGaps?: number;
  freshSummaries?: number;
  activeTimelineEvents?: number;
}

interface ChartNote {
  id: string;
  noteType: string;
  specialty: string | null;
  content: string | null;
  status: string;
  signedAt: string | null;
}

interface ChartOrder {
  id: string;
  orderType: string;
  itemName: string;
  details: string | null;
  priority: string;
  status: string;
  orderedAt: string | null;
}

interface ChartDocument {
  id: string;
  documentType: string;
  title: string;
  status: string;
}

interface ChecklistItem {
  id: string;
  itemName: string;
  status: string;
  completed: boolean;
}

interface ChartTimelineItem {
  kind: string;
  id: string | null;
  title: string;
  detail: string | null;
  status: string | null;
  createdAt: string | null;
}

interface PatientAccessAppointment {
  id: string;
  department: string;
  doctorName: string | null;
  appointmentDate: string;
  slot: string | null;
  status: string;
  source: string;
}

interface PatientPayment {
  id: string;
  amountInr: number;
  method: string;
  status: string;
  paidAt: string | null;
}

interface PatientAccessDocument {
  id: string;
  documentType: string;
  documentReference: string;
  status: string;
  languageCode: string;
}

interface AbhaLink {
  id: string;
  abhaNumber: string;
  abhaAddress: string | null;
  linkStatus: string;
}

interface PatientAccessPreference {
  id: string;
  languageCode: string;
  channelPref: string;
  dataSharingConsent: boolean;
}

interface Patient360Encounter {
  encounterId: string;
  date: string;
  type: string;
  status: string;
  reason?: string | null;
}

interface Patient360Medication {
  id: string;
  drugName: string;
  quantity: number;
  status: string;
  dispensedAt?: string | null;
}

interface Patient360LabOrder {
  id: string;
  orderNumber: string;
  status: string;
  resultStatus?: string | null;
  orderedAt: string;
}

interface Patient360Invoice {
  id: string;
  invoiceNumber: string;
  totalInr: number;
  amountDueInr: number;
  status: string;
  issuedAt?: string | null;
}

interface Patient360Consent {
  id: string | null;
  purpose: string;
  status: string;
  scope?: string | null;
  signedAt?: string | null;
}

interface Patient360Appointment {
  id: string | null;
  scheduledStart?: string | null;
  status?: string | null;
  type?: string | null;
}

interface Patient360View {
  encounters?: Patient360Encounter[];
  medications?: Patient360Medication[];
  labOrders?: Patient360LabOrder[];
  invoices?: Patient360Invoice[];
  consents?: Patient360Consent[];
  appointments?: Patient360Appointment[];
}

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['FRESH', 'RESOLVED', 'SIGNED', 'COMPLETED', 'PAID', 'ACTIVE', 'VIEWED', 'DELIVERED', 'AVAILABLE'].includes(upper)) {
    return 'success';
  }
  if (['STALE', 'OPEN', 'PENDING', 'DRAFT', 'ORDERED', 'REQUESTED'].includes(upper)) return 'warning';
  if (['CANCELLED', 'ARCHIVED', 'EXPIRED', 'WAIVED'].includes(upper)) return 'critical';
  return 'neutral';
}

function EmptyState({ message }: { message: string }) {
  return <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)', padding: '12px 0' }}>{message}</div>;
}

export function Patient360PlusWorkspace({
  apiFetch,
  patientId,
  section,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  patientId: string;
  section: string;
}) {
  const activeSection = (PATIENT360PLUS_SECTIONS as readonly string[]).includes(section) ? section : '';
  const [overview, setOverview] = useState<PatientOverview | null>(null);
  const [stats, setStats] = useState<Patient360PlusSummaryStats | null>(null);
  const [patient360, setPatient360] = useState<Patient360View | null>(null);
  const [timeline, setTimeline] = useState<ChartTimelineItem[]>([]);
  const [notes, setNotes] = useState<ChartNote[]>([]);
  const [orders, setOrders] = useState<ChartOrder[]>([]);
  const [chartDocuments, setChartDocuments] = useState<ChartDocument[]>([]);
  const [checklist, setChecklist] = useState<ChecklistItem[]>([]);
  const [appointments, setAppointments] = useState<PatientAccessAppointment[]>([]);
  const [payments, setPayments] = useState<PatientPayment[]>([]);
  const [accessDocuments, setAccessDocuments] = useState<PatientAccessDocument[]>([]);
  const [abhaLinks, setAbhaLinks] = useState<AbhaLink[]>([]);
  const [preferences, setPreferences] = useState<PatientAccessPreference[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [gapForm, setGapForm] = useState({ gapType: 'SCREENING', description: '', dueDate: '' });

  const load = useCallback(async () => {
    try {
      const pid = encodeURIComponent(patientId);
      const query = `?patientId=${pid}`;
      const [ov, st, p360, tl, nt, or, doc, cl, ap, pay, adoc, abha, pref] = await Promise.all([
        apiFetch<PatientOverview>(`/patient-360/patient/${pid}/overview`).catch(() => null),
        apiFetch<Patient360PlusSummaryStats>('/patient-360/summary').catch(() => null),
        apiFetch<Patient360View>(`/patient360/${pid}`).catch(() => null),
        apiFetch<ChartTimelineItem[]>(`/clinical-chart/patient/${pid}/timeline`).catch(() => [] as ChartTimelineItem[]),
        apiFetch<ChartNote[]>(`/clinical-chart/notes${query}`).catch(() => [] as ChartNote[]),
        apiFetch<ChartOrder[]>(`/clinical-chart/orders${query}`).catch(() => [] as ChartOrder[]),
        apiFetch<ChartDocument[]>(`/clinical-chart/documents${query}`).catch(() => [] as ChartDocument[]),
        apiFetch<ChecklistItem[]>(`/clinical-chart/discharge-checklist${query}`).catch(() => [] as ChecklistItem[]),
        apiFetch<PatientAccessAppointment[]>(`/patient-access/appointments${query}`).catch(() => [] as PatientAccessAppointment[]),
        apiFetch<PatientPayment[]>(`/patient-access/payments${query}`).catch(() => [] as PatientPayment[]),
        apiFetch<PatientAccessDocument[]>(`/patient-access/documents${query}`).catch(() => [] as PatientAccessDocument[]),
        apiFetch<AbhaLink[]>(`/patient-access/abha${query}`).catch(() => [] as AbhaLink[]),
        apiFetch<PatientAccessPreference[]>(`/patient-access/preferences${query}`).catch(() => [] as PatientAccessPreference[]),
      ]);
      setOverview(ov);
      setStats(st);
      setPatient360(p360);
      setTimeline(Array.isArray(tl) ? tl : []);
      setNotes(Array.isArray(nt) ? nt : []);
      setOrders(Array.isArray(or) ? or : []);
      setChartDocuments(Array.isArray(doc) ? doc : []);
      setChecklist(Array.isArray(cl) ? cl : []);
      setAppointments(Array.isArray(ap) ? ap : []);
      setPayments(Array.isArray(pay) ? pay : []);
      setAccessDocuments(Array.isArray(adoc) ? adoc : []);
      setAbhaLinks(Array.isArray(abha) ? abha : []);
      setPreferences(Array.isArray(pref) ? pref : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load patient 360 section');
    }
  }, [apiFetch, patientId]);

  useEffect(() => {
    void load();
  }, [load]);

  useEffect(() => {
    if (!activeSection) return;
    apiFetch('/patient-360/section-views', {
      method: 'POST',
      body: JSON.stringify({ patientId, sectionCode: activeSection }),
    }).catch(() => undefined);
  }, [apiFetch, activeSection, patientId]);

  async function act(path: string, key: string, body: Record<string, unknown>, method = 'POST') {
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

  async function createGap() {
    const ok = await act('/patient-360/care-gaps', 'gap-create', {
      patientId,
      gapType: gapForm.gapType,
      description: gapForm.description || null,
      dueDate: gapForm.dueDate || null,
    });
    if (ok) {
      setGapForm({ gapType: 'SCREENING', description: '', dueDate: '' });
      setNotice('Care gap recorded.');
    }
  }

  const timelineEvents = overview?.timelineEvents ?? [];
  const careGaps = overview?.careGaps ?? [];
  const summary = overview?.summary ?? null;
  const filteredTimeline = (keyword: string) =>
    timelineEvents.filter((ev) => ev.eventType.toUpperCase().includes(keyword));
  const label = SECTION_LABELS[activeSection] ?? section;

  function renderSection() {
    if (!activeSection) {
      return (
        <ContentPanel>
          <EmptyState message={`Unknown patient 360 section "${section}".`} />
        </ContentPanel>
      );
    }

    switch (activeSection) {
      case 'care-gaps':
        return (
          <Stack gap={16}>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Care gaps</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Type</TableHead>
                    <TableHead>Description</TableHead>
                    <TableHead>Due date</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {careGaps.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={5}>No care gaps recorded.</TableCell>
                    </TableRow>
                  ) : null}
                  {careGaps.map((gap) => (
                    <TableRow key={gap.id}>
                      <TableCell>{gap.gapType}</TableCell>
                      <TableCell>{gap.description ?? '-'}</TableCell>
                      <TableCell>{gap.dueDate ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(gap.status)}>{gap.status}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="patient360plus:manage:gap">
                          {gap.status === 'OPEN' ? (
                            <div style={{ display: 'flex', gap: 6 }}>
                              <Button
                                size="sm"
                                disabled={busy === `gap-${gap.id}`}
                                onClick={() => void act(`/patient-360/care-gaps/${gap.id}/status`, `gap-${gap.id}`, { status: 'RESOLVED' }, 'PATCH')}
                              >
                                Resolve
                              </Button>
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `gap-${gap.id}`}
                                onClick={() => void act(`/patient-360/care-gaps/${gap.id}/status`, `gap-${gap.id}`, { status: 'WAIVED' }, 'PATCH')}
                              >
                                Waive
                              </Button>
                            </div>
                          ) : null}
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
            <Can anyOf="patient360plus:manage:gap">
              <ContentPanel>
                <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add care gap</h2>
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                  <Select label="Gap type" value={gapForm.gapType} onChange={(e) => setGapForm({ ...gapForm, gapType: e.target.value })}>
                    {GAP_TYPES.map((g) => (
                      <option key={g} value={g}>
                        {g}
                      </option>
                    ))}
                  </Select>
                  <Input label="Gap description" value={gapForm.description} onChange={(e) => setGapForm({ ...gapForm, description: e.target.value })} />
                  <Input label="Gap due date" type="date" value={gapForm.dueDate} onChange={(e) => setGapForm({ ...gapForm, dueDate: e.target.value })} />
                </div>
                <div style={{ marginTop: 10 }}>
                  <Button disabled={busy === 'gap-create'} onClick={() => void createGap()}>
                    Add care gap
                  </Button>
                </div>
              </ContentPanel>
            </Can>
          </Stack>
        );

      case 'summary':
        return (
          <Stack gap={16}>
            <ContentPanel>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
                <h2 style={{ margin: 0, fontSize: 16 }}>Summary cache</h2>
                <Can anyOf="patient360plus:write:chart">
                  <div style={{ display: 'flex', gap: 6 }}>
                    <Button
                      size="sm"
                      disabled={busy === 'summary-gen'}
                      onClick={() => void act('/patient-360/summaries', 'summary-gen', { patientId })}
                    >
                      Generate summary
                    </Button>
                    {summary ? (
                      <Button
                        size="sm"
                        variant="outline"
                        disabled={busy === 'summary-status'}
                        onClick={() =>
                          void act(
                            `/patient-360/summaries/${summary.id}/status`,
                            'summary-status',
                            { status: summary.status === 'FRESH' ? 'STALE' : 'FRESH' },
                            'PATCH',
                          )
                        }
                      >
                        {summary.status === 'FRESH' ? 'Mark stale' : 'Mark fresh'}
                      </Button>
                    ) : null}
                  </div>
                </Can>
              </div>
              {summary ? (
                <div style={{ display: 'grid', gap: 6 }}>
                  <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                    <Badge variant={statusTone(summary.status)}>{summary.status}</Badge>
                    <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Generated {summary.generatedAt ?? '-'}</span>
                  </div>
                  <pre style={{ margin: 0, fontSize: 12, whiteSpace: 'pre-wrap' }}>{summary.summaryJson ?? 'No summary payload.'}</pre>
                </div>
              ) : (
                <EmptyState message="No summary generated for this patient." />
              )}
            </ContentPanel>
            {stats ? (
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))', gap: 10 }}>
                {[
                  ['Section views', stats.sectionViews],
                  ['Open care gaps', stats.openCareGaps],
                  ['Resolved care gaps', stats.resolvedCareGaps],
                  ['Fresh summaries', stats.freshSummaries],
                  ['Active timeline events', stats.activeTimelineEvents],
                ].map(([name, value]) => (
                  <ContentPanel key={String(name)}>
                    <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{name}</div>
                    <div style={{ fontSize: 20, fontWeight: 600 }}>{value ?? 0}</div>
                  </ContentPanel>
                ))}
              </div>
            ) : null}
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Timeline events</h2>
              {timelineEvents.length === 0 ? (
                <EmptyState message="No timeline events recorded." />
              ) : (
                <Stack gap={8}>
                  {timelineEvents.map((ev) => (
                    <div key={ev.id} style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                      <Badge variant="neutral">{ev.eventType}</Badge>
                      <span style={{ fontSize: 13, fontWeight: 600 }}>{ev.title}</span>
                      <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{ev.occurredAt ?? ''}</span>
                    </div>
                  ))}
                </Stack>
              )}
            </ContentPanel>
          </Stack>
        );

      case 'notes':
        return (
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Type</TableHead>
                  <TableHead>Specialty</TableHead>
                  <TableHead>Content</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Signed at</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {notes.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={5}>No notes recorded.</TableCell>
                  </TableRow>
                ) : null}
                {notes.map((note) => (
                  <TableRow key={note.id}>
                    <TableCell>{note.noteType}</TableCell>
                    <TableCell>{note.specialty ?? '-'}</TableCell>
                    <TableCell>{note.content ?? '-'}</TableCell>
                    <TableCell>
                      <Badge variant={statusTone(note.status)}>{note.status}</Badge>
                    </TableCell>
                    <TableCell>{note.signedAt ?? '-'}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        );

      case 'orders':
      case 'labs':
      case 'radiology':
      case 'procedures': {
        const orderTypeMap: Record<string, string> = { labs: 'LAB', radiology: 'RADIOLOGY', procedures: 'PROCEDURE' };
        const wanted = orderTypeMap[activeSection];
        const rows = wanted ? orders.filter((o) => o.orderType === wanted) : orders;
        const labOrders = activeSection === 'labs' ? (patient360?.labOrders ?? []) : [];
        return (
          <Stack gap={16}>
            <ContentPanel>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Order type</TableHead>
                    <TableHead>Item</TableHead>
                    <TableHead>Priority</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead>Ordered at</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {rows.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={5}>No orders recorded.</TableCell>
                    </TableRow>
                  ) : null}
                  {rows.map((order) => (
                    <TableRow key={order.id}>
                      <TableCell>{order.orderType}</TableCell>
                      <TableCell>{order.itemName}</TableCell>
                      <TableCell>{order.priority}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(order.status)}>{order.status}</Badge>
                      </TableCell>
                      <TableCell>{order.orderedAt ?? '-'}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
            {activeSection === 'labs' ? (
              <ContentPanel>
                <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Lab orders</h2>
                {labOrders.length === 0 ? (
                  <EmptyState message="No lab orders recorded." />
                ) : (
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead>Order #</TableHead>
                        <TableHead>Status</TableHead>
                        <TableHead>Result</TableHead>
                        <TableHead>Ordered at</TableHead>
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {labOrders.map((lo) => (
                        <TableRow key={lo.id}>
                          <TableCell>{lo.orderNumber}</TableCell>
                          <TableCell>
                            <Badge variant={statusTone(lo.status)}>{lo.status}</Badge>
                          </TableCell>
                          <TableCell>{lo.resultStatus ?? '-'}</TableCell>
                          <TableCell>{lo.orderedAt}</TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                )}
              </ContentPanel>
            ) : null}
          </Stack>
        );
      }

      case 'medications': {
        const meds = patient360?.medications ?? [];
        const drugOrders = orders.filter((o) => o.orderType === 'DRUG');
        return (
          <Stack gap={16}>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Medications</h2>
              {meds.length === 0 ? (
                <EmptyState message="No medications recorded." />
              ) : (
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Drug</TableHead>
                      <TableHead>Quantity</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Dispensed at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {meds.map((m) => (
                      <TableRow key={m.id}>
                        <TableCell>{m.drugName}</TableCell>
                        <TableCell>{m.quantity}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(m.status)}>{m.status}</Badge>
                        </TableCell>
                        <TableCell>{m.dispensedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              )}
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Medication orders</h2>
              {drugOrders.length === 0 ? (
                <EmptyState message="No medication orders recorded." />
              ) : (
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Item</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Ordered at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {drugOrders.map((o) => (
                      <TableRow key={o.id}>
                        <TableCell>{o.itemName}</TableCell>
                        <TableCell>{o.priority}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(o.status)}>{o.status}</Badge>
                        </TableCell>
                        <TableCell>{o.orderedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              )}
            </ContentPanel>
          </Stack>
        );
      }

      case 'encounters': {
        const encounters = patient360?.encounters ?? [];
        return (
          <Stack gap={16}>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Encounters</h2>
              {encounters.length === 0 ? (
                <EmptyState message="No encounters recorded." />
              ) : (
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Date</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Reason</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {encounters.map((enc) => (
                      <TableRow key={enc.encounterId}>
                        <TableCell>{enc.date}</TableCell>
                        <TableCell>{enc.type}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(enc.status)}>{enc.status}</Badge>
                        </TableCell>
                        <TableCell>{enc.reason ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              )}
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Chart timeline</h2>
              {timeline.length === 0 ? (
                <EmptyState message="No timeline activity recorded." />
              ) : (
                <Stack gap={8}>
                  {timeline.map((item) => (
                    <div key={`${item.kind}-${item.id ?? item.title}-${item.createdAt ?? ''}`} style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                      <Badge variant="neutral">{item.kind}</Badge>
                      <span style={{ fontSize: 13, fontWeight: 600 }}>{item.title}</span>
                      <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{item.createdAt ?? ''}</span>
                    </div>
                  ))}
                </Stack>
              )}
            </ContentPanel>
          </Stack>
        );
      }

      case 'documents':
        return (
          <Stack gap={16}>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Chart documents</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Type</TableHead>
                    <TableHead>Title</TableHead>
                    <TableHead>Status</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {chartDocuments.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={3}>No chart documents recorded.</TableCell>
                    </TableRow>
                  ) : null}
                  {chartDocuments.map((doc) => (
                    <TableRow key={doc.id}>
                      <TableCell>{doc.documentType}</TableCell>
                      <TableCell>{doc.title}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(doc.status)}>{doc.status}</Badge>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Patient document access</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Type</TableHead>
                    <TableHead>Reference</TableHead>
                    <TableHead>Language</TableHead>
                    <TableHead>Status</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {accessDocuments.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={4}>No patient document access records.</TableCell>
                    </TableRow>
                  ) : null}
                  {accessDocuments.map((doc) => (
                    <TableRow key={doc.id}>
                      <TableCell>{doc.documentType}</TableCell>
                      <TableCell>{doc.documentReference}</TableCell>
                      <TableCell>{doc.languageCode}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(doc.status)}>{doc.status}</Badge>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </Stack>
        );

      case 'consents': {
        const consents = patient360?.consents ?? [];
        return (
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Consents</h2>
            {consents.length === 0 ? (
              <EmptyState message="No consents recorded." />
            ) : (
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Purpose</TableHead>
                    <TableHead>Scope</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead>Signed at</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {consents.map((consent) => (
                    <TableRow key={consent.id ?? consent.purpose}>
                      <TableCell>{consent.purpose}</TableCell>
                      <TableCell>{consent.scope ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(consent.status)}>{consent.status}</Badge>
                      </TableCell>
                      <TableCell>{consent.signedAt ?? '-'}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            )}
          </ContentPanel>
        );
      }

      case 'billing': {
        const invoices = patient360?.invoices ?? [];
        return (
          <Stack gap={16}>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Payments</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Amount (INR)</TableHead>
                    <TableHead>Method</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead>Paid at</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {payments.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={4}>No payments recorded.</TableCell>
                    </TableRow>
                  ) : null}
                  {payments.map((p) => (
                    <TableRow key={p.id}>
                      <TableCell>{p.amountInr}</TableCell>
                      <TableCell>{p.method}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(p.status)}>{p.status}</Badge>
                      </TableCell>
                      <TableCell>{p.paidAt ?? '-'}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Invoices</h2>
              {invoices.length === 0 ? (
                <EmptyState message="No invoices recorded." />
              ) : (
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Invoice #</TableHead>
                      <TableHead>Total (INR)</TableHead>
                      <TableHead>Due (INR)</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {invoices.map((inv) => (
                      <TableRow key={inv.id}>
                        <TableCell>{inv.invoiceNumber}</TableCell>
                        <TableCell>{inv.totalInr}</TableCell>
                        <TableCell>{inv.amountDueInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(inv.status)}>{inv.status}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              )}
            </ContentPanel>
          </Stack>
        );
      }

      case 'appointments': {
        const p360Appointments = patient360?.appointments ?? [];
        return (
          <Stack gap={16}>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Patient access appointments</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Date</TableHead>
                    <TableHead>Department</TableHead>
                    <TableHead>Doctor</TableHead>
                    <TableHead>Slot</TableHead>
                    <TableHead>Status</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {appointments.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={5}>No appointments recorded.</TableCell>
                    </TableRow>
                  ) : null}
                  {appointments.map((a) => (
                    <TableRow key={a.id}>
                      <TableCell>{a.appointmentDate}</TableCell>
                      <TableCell>{a.department}</TableCell>
                      <TableCell>{a.doctorName ?? '-'}</TableCell>
                      <TableCell>{a.slot ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(a.status)}>{a.status}</Badge>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
            {p360Appointments.length > 0 ? (
              <ContentPanel>
                <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Scheduled appointments</h2>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Date</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {p360Appointments.map((a) => (
                      <TableRow key={a.id ?? a.scheduledStart ?? 'appt'}>
                        <TableCell>{a.scheduledStart ?? '-'}</TableCell>
                        <TableCell>{a.type ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(a.status ?? '')}>{a.status ?? '-'}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
            ) : null}
          </Stack>
        );
      }

      case 'discharge':
        return (
          <Stack gap={16}>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Discharge checklist</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Item</TableHead>
                    <TableHead>Status</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {checklist.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={2}>No discharge checklist items.</TableCell>
                    </TableRow>
                  ) : null}
                  {checklist.map((item) => (
                    <TableRow key={item.id}>
                      <TableCell>{item.itemName}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(item.status)}>{item.status}</Badge>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Discharge events</h2>
              {filteredTimeline('DISCHARGE').length === 0 ? (
                <EmptyState message="No discharge events recorded." />
              ) : (
                <Stack gap={8}>
                  {filteredTimeline('DISCHARGE').map((ev) => (
                    <div key={ev.id} style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                      <span style={{ fontSize: 13, fontWeight: 600 }}>{ev.title}</span>
                      <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{ev.occurredAt ?? ''}</span>
                    </div>
                  ))}
                </Stack>
              )}
            </ContentPanel>
          </Stack>
        );

      case 'insurance':
        return (
          <Stack gap={16}>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>ABHA links</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>ABHA number</TableHead>
                    <TableHead>ABHA address</TableHead>
                    <TableHead>Status</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {abhaLinks.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={3}>No ABHA links recorded.</TableCell>
                    </TableRow>
                  ) : null}
                  {abhaLinks.map((link) => (
                    <TableRow key={link.id}>
                      <TableCell>{link.abhaNumber}</TableCell>
                      <TableCell>{link.abhaAddress ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(link.linkStatus)}>{link.linkStatus}</Badge>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Insurance events</h2>
              {filteredTimeline('INSURANCE').length === 0 ? (
                <EmptyState message="No insurance records recorded." />
              ) : (
                <Stack gap={8}>
                  {filteredTimeline('INSURANCE').map((ev) => (
                    <div key={ev.id} style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                      <span style={{ fontSize: 13, fontWeight: 600 }}>{ev.title}</span>
                      <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{ev.occurredAt ?? ''}</span>
                    </div>
                  ))}
                </Stack>
              )}
            </ContentPanel>
          </Stack>
        );

      case 'communication':
        return (
          <Stack gap={16}>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Communication preferences</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Language</TableHead>
                    <TableHead>Channel</TableHead>
                    <TableHead>Data sharing</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {preferences.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={3}>No communication preferences recorded.</TableCell>
                    </TableRow>
                  ) : null}
                  {preferences.map((pref) => (
                    <TableRow key={pref.id}>
                      <TableCell>{pref.languageCode}</TableCell>
                      <TableCell>{pref.channelPref}</TableCell>
                      <TableCell>{pref.dataSharingConsent ? 'Yes' : 'No'}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Communication events</h2>
              {timelineEvents.length === 0 ? (
                <EmptyState message="No communication events recorded." />
              ) : (
                <Stack gap={8}>
                  {timelineEvents.map((ev) => (
                    <div key={ev.id} style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                      <Badge variant="neutral">{ev.eventType}</Badge>
                      <span style={{ fontSize: 13, fontWeight: 600 }}>{ev.title}</span>
                      <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{ev.occurredAt ?? ''}</span>
                    </div>
                  ))}
                </Stack>
              )}
            </ContentPanel>
          </Stack>
        );

      case 'audit':
        return (
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Audit timeline</h2>
            {timelineEvents.length === 0 ? (
              <EmptyState message="No audit events recorded." />
            ) : (
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Event</TableHead>
                    <TableHead>Title</TableHead>
                    <TableHead>Detail</TableHead>
                    <TableHead>Occurred at</TableHead>
                    <TableHead>Status</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {timelineEvents.map((ev) => (
                    <TableRow key={ev.id}>
                      <TableCell>{ev.eventType}</TableCell>
                      <TableCell>{ev.title}</TableCell>
                      <TableCell>{ev.detail ?? '-'}</TableCell>
                      <TableCell>{ev.occurredAt ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(ev.status)}>{ev.status}</Badge>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            )}
          </ContentPanel>
        );

      default:
        return (
          <ContentPanel>
            <EmptyState message="No data available for this section." />
          </ContentPanel>
        );
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t(label)}
        description={`Patient 360 · ${patientId.slice(0, 8)}`}
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" size="sm" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
            <a href={`/patients/${patientId}/overview`} style={{ fontSize: 12 }}>
              Overview
            </a>
            <a href={`/patients/${patientId}/journey`} style={{ fontSize: 12 }}>
              Journey
            </a>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <nav aria-label="Patient 360 sections" style={{ display: 'flex', flexWrap: 'wrap', gap: 8, margin: '12px 0 16px' }}>
        {PATIENT360PLUS_SECTIONS.map((code) => (
          <a
            key={code}
            href={`/patients/${patientId}/${code}`}
            aria-current={code === activeSection ? 'page' : undefined}
            style={{
              padding: '4px 10px',
              borderRadius: 999,
              fontSize: 12,
              fontWeight: code === activeSection ? 700 : 500,
              border: '1px solid var(--sq-border)',
              background: code === activeSection ? 'var(--sq-bg-subtle, transparent)' : 'transparent',
            }}
          >
            {SECTION_LABELS[code]}
          </a>
        ))}
      </nav>

      {renderSection()}
    </div>
  );
}
