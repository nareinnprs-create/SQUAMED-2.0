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
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const QUEUE_CHANNELS = ['DISPLAY', 'SMS', 'WHATSAPP', 'APP', 'IVR'];
const EDUCATION_CHANNELS = ['PORTAL', 'SMS', 'WHATSAPP', 'EMAIL', 'PRINT'];
const HOME_CARE_SERVICE_TYPES = ['HOME_COLLECTION', 'HOME_CARE', 'MEDICINE_DELIVERY', 'AMBULANCE'];

interface AttendantPass {
  id: string;
  patientId: string;
  attendantName: string;
  relation: string | null;
  phone: string | null;
  passCode: string;
  ward: string | null;
  validFrom: string | null;
  validUntil: string;
  status: string;
}

interface InternationalCase {
  id: string;
  patientName: string;
  country: string;
  passportNo: string | null;
  languageCode: string;
  serviceRequested: string | null;
  coordinatorId: string | null;
  status: string;
}

interface PriceItem {
  id: string;
  itemOrPackage: string;
  category: string | null;
  indicativePriceInr: number;
  notes: string | null;
  status: string;
}

interface QueueWait {
  id: string;
  patientId: string | null;
  tokenNo: string | null;
  department: string;
  estimatedWaitMinutes: number;
  channel: string;
  status: string;
  notifiedAt: string | null;
}

interface EducationItem {
  id: string;
  patientId: string | null;
  topic: string;
  languageCode: string;
  channel: string;
  status: string;
  sentAt: string | null;
}

interface HomeCareRequest {
  id: string;
  patientId: string;
  serviceType: string;
  address: string | null;
  requestedAt: string | null;
  status: string;
  assignedTo: string | null;
  completedAt: string | null;
}

interface Summary {
  activePasses: number;
  openInternationalCases: number;
  publishedPriceItems: number;
  queuedWaits: number;
  educationCompleted: number;
  openHomeCareRequests: number;
}

const emptyPassForm = { patientId: '', attendantName: '', relation: '', phone: '', ward: '', validUntil: '' };
const emptyInternationalForm = { patientName: '', country: '', passportNo: '', languageCode: 'en', serviceRequested: '' };
const emptyPriceForm = { itemOrPackage: '', category: '', indicativePriceInr: '', notes: '' };
const emptyQueueForm = { patientId: '', tokenNo: '', department: '', estimatedWaitMinutes: '', channel: 'DISPLAY' };
const emptyEducationForm = { patientId: '', topic: '', languageCode: 'en', channel: 'PORTAL' };
const emptyHomeCareForm = { patientId: '', serviceType: 'HOME_COLLECTION', address: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'CLOSED', 'PUBLISHED', 'COMPLETED', 'DELIVERED', 'ACKNOWLEDGED'].includes(upper)) return 'success';
  if (['REVOKED', 'EXPIRED', 'CANCELLED', 'UNPUBLISHED'].includes(upper)) return 'critical';
  if (['ISSUED', 'OPEN', 'QUEUED', 'REQUESTED', 'SENT'].includes(upper)) return 'warning';
  if (['IN_PROGRESS', 'NOTIFIED', 'CALLED', 'ASSIGNED'].includes(upper)) return 'information';
  return 'neutral';
}

export function PatientPlusWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('passes');
  const [passes, setPasses] = useState<AttendantPass[]>([]);
  const [international, setInternational] = useState<InternationalCase[]>([]);
  const [prices, setPrices] = useState<PriceItem[]>([]);
  const [queues, setQueues] = useState<QueueWait[]>([]);
  const [education, setEducation] = useState<EducationItem[]>([]);
  const [homeCare, setHomeCare] = useState<HomeCareRequest[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [passForm, setPassForm] = useState(emptyPassForm);
  const [internationalForm, setInternationalForm] = useState(emptyInternationalForm);
  const [priceForm, setPriceForm] = useState(emptyPriceForm);
  const [queueForm, setQueueForm] = useState(emptyQueueForm);
  const [educationForm, setEducationForm] = useState(emptyEducationForm);
  const [homeCareForm, setHomeCareForm] = useState(emptyHomeCareForm);

  const load = useCallback(async () => {
    try {
      const [ps, intl, pr, qu, ed, hc, sum] = await Promise.all([
        apiFetch<AttendantPass[]>('/patient-plus/attendant-passes').catch(() => [] as AttendantPass[]),
        apiFetch<InternationalCase[]>('/patient-plus/international-desk').catch(() => [] as InternationalCase[]),
        apiFetch<PriceItem[]>('/patient-plus/price-transparency').catch(() => [] as PriceItem[]),
        apiFetch<QueueWait[]>('/patient-plus/queue-wait').catch(() => [] as QueueWait[]),
        apiFetch<EducationItem[]>('/patient-plus/education').catch(() => [] as EducationItem[]),
        apiFetch<HomeCareRequest[]>('/patient-plus/home-care').catch(() => [] as HomeCareRequest[]),
        apiFetch<Summary>('/patient-plus/summary').catch(() => null),
      ]);
      setPasses(Array.isArray(ps) ? ps : []);
      setInternational(Array.isArray(intl) ? intl : []);
      setPrices(Array.isArray(pr) ? pr : []);
      setQueues(Array.isArray(qu) ? qu : []);
      setEducation(Array.isArray(ed) ? ed : []);
      setHomeCare(Array.isArray(hc) ? hc : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load patient plus workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['patientplus'], load);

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

  async function createPass() {
    const parsed = passForm.validUntil ? new Date(passForm.validUntil) : null;
    const validUntil = parsed && !Number.isNaN(parsed.getTime()) ? parsed.toISOString() : passForm.validUntil;
    const ok = await act('/patient-plus/attendant-passes', 'pass', {
      patientId: passForm.patientId,
      attendantName: passForm.attendantName,
      relation: passForm.relation || null,
      phone: passForm.phone || null,
      ward: passForm.ward || null,
      validUntil,
    });
    if (ok) {
      setPassForm(emptyPassForm);
      setNotice('Attendant pass issued.');
    }
  }

  async function createInternational() {
    const ok = await act('/patient-plus/international-desk', 'international', {
      patientName: internationalForm.patientName,
      country: internationalForm.country,
      passportNo: internationalForm.passportNo || null,
      languageCode: internationalForm.languageCode,
      serviceRequested: internationalForm.serviceRequested || null,
    });
    if (ok) {
      setInternationalForm(emptyInternationalForm);
      setNotice('International desk case opened.');
    }
  }

  async function createPrice() {
    const ok = await act('/patient-plus/price-transparency', 'price', {
      itemOrPackage: priceForm.itemOrPackage,
      category: priceForm.category || null,
      indicativePriceInr: Number(priceForm.indicativePriceInr),
      notes: priceForm.notes || null,
    });
    if (ok) {
      setPriceForm(emptyPriceForm);
      setNotice('Price item published.');
    }
  }

  async function createQueue() {
    const ok = await act('/patient-plus/queue-wait', 'queue', {
      patientId: queueForm.patientId || null,
      tokenNo: queueForm.tokenNo || null,
      department: queueForm.department,
      estimatedWaitMinutes: Number(queueForm.estimatedWaitMinutes),
      channel: queueForm.channel,
    });
    if (ok) {
      setQueueForm(emptyQueueForm);
      setNotice('Queue wait communication queued.');
    }
  }

  async function createEducation() {
    const ok = await act('/patient-plus/education', 'education', {
      patientId: educationForm.patientId || null,
      topic: educationForm.topic,
      languageCode: educationForm.languageCode,
      channel: educationForm.channel,
    });
    if (ok) {
      setEducationForm(emptyEducationForm);
      setNotice('Education material sent.');
    }
  }

  async function createHomeCare() {
    const ok = await act('/patient-plus/home-care', 'homecare', {
      patientId: homeCareForm.patientId,
      serviceType: homeCareForm.serviceType,
      address: homeCareForm.address || null,
    });
    if (ok) {
      setHomeCareForm(emptyHomeCareForm);
      setNotice('Home care request created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active passes', value: String(summary.activePasses ?? 0) },
        { label: 'Open international cases', value: String(summary.openInternationalCases ?? 0) },
        { label: 'Published price items', value: String(summary.publishedPriceItems ?? 0) },
        { label: 'Queued waits', value: String(summary.queuedWaits ?? 0) },
        { label: 'Education completed', value: String(summary.educationCompleted ?? 0) },
        { label: 'Open home care requests', value: String(summary.openHomeCareRequests ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Patient & Attendant Experience Plus')}
        description="Attendant passes, international desk, price transparency, queue wait communication, patient education and home care requests."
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
            <TabsTrigger value="passes">Attendant passes</TabsTrigger>
            <TabsTrigger value="international">International desk</TabsTrigger>
            <TabsTrigger value="prices">Price transparency</TabsTrigger>
            <TabsTrigger value="queue">Queue wait</TabsTrigger>
            <TabsTrigger value="education">Education</TabsTrigger>
            <TabsTrigger value="homecare">Home care</TabsTrigger>
          </TabsList>

          <TabsContent value="passes">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Attendant</TableHead>
                      <TableHead>Relation</TableHead>
                      <TableHead>Phone</TableHead>
                      <TableHead>Pass code</TableHead>
                      <TableHead>Ward</TableHead>
                      <TableHead>Valid until</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {passes.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={9}>No attendant passes issued.</TableCell>
                      </TableRow>
                    ) : null}
                    {passes.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.attendantName}</TableCell>
                        <TableCell>{row.relation ?? '-'}</TableCell>
                        <TableCell>{row.phone ?? '-'}</TableCell>
                        <TableCell>{row.passCode}</TableCell>
                        <TableCell>{row.ward ?? '-'}</TableCell>
                        <TableCell>{row.validUntil}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="patientplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ISSUED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `pass-${row.id}`}
                                  onClick={() =>
                                    void act(`/patient-plus/attendant-passes/${row.id}/status`, `pass-${row.id}`, { status: 'ACTIVE' }, 'PATCH')
                                  }
                                >
                                  Activate
                                </Button>
                              ) : null}
                              {['ISSUED', 'ACTIVE'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `pass-${row.id}`}
                                  onClick={() =>
                                    void act(`/patient-plus/attendant-passes/${row.id}/status`, `pass-${row.id}`, { status: 'REVOKED' }, 'PATCH')
                                  }
                                >
                                  Revoke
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

              <Can anyOf="patientplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Issue attendant pass</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Pass patient ID" value={passForm.patientId} onChange={(e) => setPassForm({ ...passForm, patientId: e.target.value })} />
                      <Input label="Attendant name" value={passForm.attendantName} onChange={(e) => setPassForm({ ...passForm, attendantName: e.target.value })} />
                      <Input label="Relation" value={passForm.relation} onChange={(e) => setPassForm({ ...passForm, relation: e.target.value })} />
                      <Input label="Phone" value={passForm.phone} onChange={(e) => setPassForm({ ...passForm, phone: e.target.value })} />
                      <Input label="Ward" value={passForm.ward} onChange={(e) => setPassForm({ ...passForm, ward: e.target.value })} />
                      <Input
                        label="Valid until"
                        type="datetime-local"
                        value={passForm.validUntil}
                        onChange={(e) => setPassForm({ ...passForm, validUntil: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'pass' || !passForm.patientId.trim() || !passForm.attendantName.trim() || !passForm.validUntil.trim()}
                        onClick={() => void createPass()}
                      >
                        Issue pass
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="international">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Country</TableHead>
                      <TableHead>Passport</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Service</TableHead>
                      <TableHead>Coordinator</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {international.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No international desk cases.</TableCell>
                      </TableRow>
                    ) : null}
                    {international.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientName}</TableCell>
                        <TableCell>{row.country}</TableCell>
                        <TableCell>{row.passportNo ?? '-'}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>{row.serviceRequested ?? '-'}</TableCell>
                        <TableCell>{row.coordinatorId ? row.coordinatorId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="patientplus:manage:desk">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `intl-${row.id}`}
                                  onClick={() =>
                                    void act(`/patient-plus/international-desk/${row.id}/status`, `intl-${row.id}`, { status: 'IN_PROGRESS' }, 'PATCH')
                                  }
                                >
                                  Start
                                </Button>
                              ) : null}
                              {row.status !== 'CLOSED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `intl-${row.id}`}
                                  onClick={() =>
                                    void act(`/patient-plus/international-desk/${row.id}/status`, `intl-${row.id}`, { status: 'CLOSED' }, 'PATCH')
                                  }
                                >
                                  Close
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

              <Can anyOf="patientplus:manage:desk">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Open international desk case</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Patient name" value={internationalForm.patientName} onChange={(e) => setInternationalForm({ ...internationalForm, patientName: e.target.value })} />
                      <Input label="Country" value={internationalForm.country} onChange={(e) => setInternationalForm({ ...internationalForm, country: e.target.value })} />
                      <Input label="Passport number" value={internationalForm.passportNo} onChange={(e) => setInternationalForm({ ...internationalForm, passportNo: e.target.value })} />
                      <Input label="Language code" value={internationalForm.languageCode} onChange={(e) => setInternationalForm({ ...internationalForm, languageCode: e.target.value })} />
                      <Input label="Service requested" value={internationalForm.serviceRequested} onChange={(e) => setInternationalForm({ ...internationalForm, serviceRequested: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'international' || !internationalForm.patientName.trim() || !internationalForm.country.trim()}
                        onClick={() => void createInternational()}
                      >
                        Open case
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="prices">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Item or package</TableHead>
                      <TableHead>Category</TableHead>
                      <TableHead>Indicative price (INR)</TableHead>
                      <TableHead>Notes</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {prices.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No price transparency items.</TableCell>
                      </TableRow>
                    ) : null}
                    {prices.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.itemOrPackage}</TableCell>
                        <TableCell>{row.category ?? '-'}</TableCell>
                        <TableCell>{row.indicativePriceInr}</TableCell>
                        <TableCell>{row.notes ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="patientplus:write:case">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `price-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/patient-plus/price-transparency/${row.id}/status`,
                                  `price-${row.id}`,
                                  { status: row.status === 'PUBLISHED' ? 'UNPUBLISHED' : 'PUBLISHED' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'PUBLISHED' ? 'Unpublish' : 'Publish'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="patientplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add price transparency item</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Item or package" value={priceForm.itemOrPackage} onChange={(e) => setPriceForm({ ...priceForm, itemOrPackage: e.target.value })} />
                      <Input label="Category" value={priceForm.category} onChange={(e) => setPriceForm({ ...priceForm, category: e.target.value })} />
                      <Input label="Indicative price (INR)" value={priceForm.indicativePriceInr} onChange={(e) => setPriceForm({ ...priceForm, indicativePriceInr: e.target.value })} />
                      <Input label="Notes" value={priceForm.notes} onChange={(e) => setPriceForm({ ...priceForm, notes: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'price' || !priceForm.itemOrPackage.trim() || !priceForm.indicativePriceInr.trim()}
                        onClick={() => void createPrice()}
                      >
                        Publish item
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="queue">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Token</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Department</TableHead>
                      <TableHead>Estimated wait (min)</TableHead>
                      <TableHead>Channel</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Notified at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {queues.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No queue wait communications.</TableCell>
                      </TableRow>
                    ) : null}
                    {queues.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.tokenNo ?? '-'}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.department}</TableCell>
                        <TableCell>{row.estimatedWaitMinutes}</TableCell>
                        <TableCell>{row.channel}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.notifiedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="patientplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `queue-${row.id}`}
                                  onClick={() => void act(`/patient-plus/queue-wait/${row.id}/status`, `queue-${row.id}`, { status: 'NOTIFIED' }, 'PATCH')}
                                >
                                  Notify
                                </Button>
                              ) : null}
                              {row.status === 'NOTIFIED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `queue-${row.id}`}
                                  onClick={() => void act(`/patient-plus/queue-wait/${row.id}/status`, `queue-${row.id}`, { status: 'CALLED' }, 'PATCH')}
                                >
                                  Mark called
                                </Button>
                              ) : null}
                              {row.status === 'CALLED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `queue-${row.id}`}
                                  onClick={() => void act(`/patient-plus/queue-wait/${row.id}/status`, `queue-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete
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

              <Can anyOf="patientplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue wait communication</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Queue patient ID" value={queueForm.patientId} onChange={(e) => setQueueForm({ ...queueForm, patientId: e.target.value })} />
                      <Input label="Token number" value={queueForm.tokenNo} onChange={(e) => setQueueForm({ ...queueForm, tokenNo: e.target.value })} />
                      <Input label="Department" value={queueForm.department} onChange={(e) => setQueueForm({ ...queueForm, department: e.target.value })} />
                      <Input
                        label="Estimated wait minutes"
                        value={queueForm.estimatedWaitMinutes}
                        onChange={(e) => setQueueForm({ ...queueForm, estimatedWaitMinutes: e.target.value })}
                      />
                      <Select label="Channel" value={queueForm.channel} onChange={(e) => setQueueForm({ ...queueForm, channel: e.target.value })}>
                        {QUEUE_CHANNELS.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'queue' ||
                          !queueForm.department.trim() ||
                          !queueForm.estimatedWaitMinutes.trim() ||
                          Number.isNaN(Number(queueForm.estimatedWaitMinutes))
                        }
                        onClick={() => void createQueue()}
                      >
                        Queue communication
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="education">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Topic</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Channel</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Sent at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {education.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No patient education items.</TableCell>
                      </TableRow>
                    ) : null}
                    {education.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.topic}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>{row.channel}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.sentAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="patientplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'SENT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `edu-${row.id}`}
                                  onClick={() => void act(`/patient-plus/education/${row.id}/status`, `edu-${row.id}`, { status: 'DELIVERED' }, 'PATCH')}
                                >
                                  Mark delivered
                                </Button>
                              ) : null}
                              {row.status === 'DELIVERED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `edu-${row.id}`}
                                  onClick={() => void act(`/patient-plus/education/${row.id}/status`, `edu-${row.id}`, { status: 'ACKNOWLEDGED' }, 'PATCH')}
                                >
                                  Acknowledge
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

              <Can anyOf="patientplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Send patient education</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Education patient ID" value={educationForm.patientId} onChange={(e) => setEducationForm({ ...educationForm, patientId: e.target.value })} />
                      <Input label="Topic" value={educationForm.topic} onChange={(e) => setEducationForm({ ...educationForm, topic: e.target.value })} />
                      <Input label="Education language code" value={educationForm.languageCode} onChange={(e) => setEducationForm({ ...educationForm, languageCode: e.target.value })} />
                      <Select label="Education channel" value={educationForm.channel} onChange={(e) => setEducationForm({ ...educationForm, channel: e.target.value })}>
                        {EDUCATION_CHANNELS.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button disabled={busy === 'education' || !educationForm.topic.trim()} onClick={() => void createEducation()}>
                        Send education
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="homecare">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Service</TableHead>
                      <TableHead>Address</TableHead>
                      <TableHead>Requested at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Assigned to</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {homeCare.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No home care requests.</TableCell>
                      </TableRow>
                    ) : null}
                    {homeCare.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.serviceType}</TableCell>
                        <TableCell>{row.address ?? '-'}</TableCell>
                        <TableCell>{row.requestedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.assignedTo ? row.assignedTo.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="patientplus:manage:desk">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REQUESTED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `hc-${row.id}`}
                                  onClick={() => void act(`/patient-plus/home-care/${row.id}/status`, `hc-${row.id}`, { status: 'ASSIGNED' }, 'PATCH')}
                                >
                                  Assign
                                </Button>
                              ) : null}
                              {row.status === 'ASSIGNED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `hc-${row.id}`}
                                  onClick={() => void act(`/patient-plus/home-care/${row.id}/status`, `hc-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete
                                </Button>
                              ) : null}
                              {['REQUESTED', 'ASSIGNED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `hc-${row.id}`}
                                  onClick={() => void act(`/patient-plus/home-care/${row.id}/status`, `hc-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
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

              <Can anyOf="patientplus:manage:desk">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New home care request</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Home care patient ID" value={homeCareForm.patientId} onChange={(e) => setHomeCareForm({ ...homeCareForm, patientId: e.target.value })} />
                      <Select label="Service type" value={homeCareForm.serviceType} onChange={(e) => setHomeCareForm({ ...homeCareForm, serviceType: e.target.value })}>
                        {HOME_CARE_SERVICE_TYPES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                      <Input label="Address" value={homeCareForm.address} onChange={(e) => setHomeCareForm({ ...homeCareForm, address: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'homecare' || !homeCareForm.patientId.trim()} onClick={() => void createHomeCare()}>
                        Request home care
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
