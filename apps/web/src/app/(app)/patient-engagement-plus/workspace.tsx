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

const BASE = '/patient-engagement-plus';

interface AbhaSession {
  id: string;
  patientId: string | null;
  abhaAddress: string | null;
  sessionType: string;
  status: string;
  initiatedAt: string | null;
  completedAt: string | null;
}

interface WhatsappMessage {
  id: string;
  patientId: string | null;
  phone: string;
  templateCode: string | null;
  languageCode: string;
  body: string | null;
  status: string;
  sentAt: string | null;
}

interface IvrCall {
  id: string;
  patientId: string | null;
  phone: string;
  callType: string;
  languageCode: string;
  status: string;
  calledAt: string | null;
}

interface UpiLink {
  id: string;
  patientId: string | null;
  invoiceRef: string | null;
  amountInr: number;
  linkRef: string | null;
  status: string;
  paidAt: string | null;
}

interface GateScan {
  id: string;
  passCode: string;
  gate: string;
  scanResult: string;
  status: string;
  scannedAt: string | null;
}

interface EducationContent {
  id: string;
  topic: string;
  languageCode: string;
  content: string | null;
  status: string;
  publishedAt: string | null;
}

interface EducationDelivery {
  id: string;
  contentId: string | null;
  patientId: string | null;
  channel: string;
  status: string;
  deliveredAt: string | null;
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

interface FeedbackEntry {
  id: string;
  patientId: string | null;
  rating: number;
  comments: string | null;
  status: string;
  resolvedAt: string | null;
}

interface HomeCareOrder {
  id: string;
  patientId: string;
  serviceType: string;
  address: string | null;
  status: string;
  assignedTo: string | null;
  completedAt: string | null;
}

interface Summary {
  linkedAbha: number;
  whatsappQueued: number;
  whatsappDelivered: number;
  ivrQueued: number;
  paidUpiLinks: number;
  openUpiLinks: number;
  deniedGateScans: number;
  publishedContent: number;
  educationDeliveries: number;
  queueWaiting: number;
  openFeedback: number;
  activeHomeCare: number;
}

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['LINKED', 'DELIVERED', 'COMPLETED', 'PAID', 'ALLOWED', 'PUBLISHED', 'RESOLVED'].includes(upper)) return 'success';
  if (['FAILED', 'DENIED', 'EXPIRED', 'CANCELLED'].includes(upper)) return 'critical';
  if (['INITIATED', 'QUEUED', 'CREATED', 'DRAFT', 'REQUESTED', 'OPEN'].includes(upper)) return 'warning';
  if (['SENT', 'CALLED', 'NOTIFIED', 'ASSIGNED'].includes(upper)) return 'information';
  return 'neutral';
}

export function PatientEngagementPlusWorkspace({
  apiFetch,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
}) {
  const [tab, setTab] = useState('abha');
  const [abha, setAbha] = useState<AbhaSession[]>([]);
  const [whatsapp, setWhatsapp] = useState<WhatsappMessage[]>([]);
  const [ivr, setIvr] = useState<IvrCall[]>([]);
  const [upi, setUpi] = useState<UpiLink[]>([]);
  const [gate, setGate] = useState<GateScan[]>([]);
  const [content, setContent] = useState<EducationContent[]>([]);
  const [delivery, setDelivery] = useState<EducationDelivery[]>([]);
  const [queue, setQueue] = useState<QueueWait[]>([]);
  const [feedback, setFeedback] = useState<FeedbackEntry[]>([]);
  const [homeCare, setHomeCare] = useState<HomeCareOrder[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [abhaForm, setAbhaForm] = useState({ patientId: '', abhaAddress: '', sessionType: 'LINK' });
  const [waForm, setWaForm] = useState({ patientId: '', phone: '', templateCode: '', languageCode: 'en', body: '' });
  const [ivrForm, setIvrForm] = useState({ patientId: '', phone: '', callType: 'APPOINTMENT', languageCode: 'en' });
  const [upiForm, setUpiForm] = useState({ patientId: '', invoiceRef: '', amountInr: '', linkRef: '' });
  const [gateForm, setGateForm] = useState({ passCode: '', gate: '', scanResult: 'ALLOWED' });
  const [contentForm, setContentForm] = useState({ topic: '', languageCode: 'en', content: '' });
  const [deliveryForm, setDeliveryForm] = useState({ contentId: '', patientId: '', channel: 'WHATSAPP' });
  const [queueForm, setQueueForm] = useState({ patientId: '', tokenNo: '', department: '', estimatedWaitMinutes: '', channel: 'DISPLAY' });
  const [feedbackForm, setFeedbackForm] = useState({ patientId: '', rating: '5', comments: '' });
  const [homeCareForm, setHomeCareForm] = useState({ patientId: '', serviceType: '', address: '' });

  const load = useCallback(async () => {
    try {
      const [ab, wa, iv, up, gt, ct, dl, qu, fb, hc, sum] = await Promise.all([
        apiFetch<AbhaSession[]>(`${BASE}/abha-sessions`).catch(() => [] as AbhaSession[]),
        apiFetch<WhatsappMessage[]>(`${BASE}/whatsapp`).catch(() => [] as WhatsappMessage[]),
        apiFetch<IvrCall[]>(`${BASE}/ivr`).catch(() => [] as IvrCall[]),
        apiFetch<UpiLink[]>(`${BASE}/upi-links`).catch(() => [] as UpiLink[]),
        apiFetch<GateScan[]>(`${BASE}/gate-scans`).catch(() => [] as GateScan[]),
        apiFetch<EducationContent[]>(`${BASE}/education-content`).catch(() => [] as EducationContent[]),
        apiFetch<EducationDelivery[]>(`${BASE}/education-delivery`).catch(() => [] as EducationDelivery[]),
        apiFetch<QueueWait[]>(`${BASE}/queue-wait`).catch(() => [] as QueueWait[]),
        apiFetch<FeedbackEntry[]>(`${BASE}/feedback`).catch(() => [] as FeedbackEntry[]),
        apiFetch<HomeCareOrder[]>(`${BASE}/home-care`).catch(() => [] as HomeCareOrder[]),
        apiFetch<Summary>(`${BASE}/summary`).catch(() => null),
      ]);
      setAbha(Array.isArray(ab) ? ab : []);
      setWhatsapp(Array.isArray(wa) ? wa : []);
      setIvr(Array.isArray(iv) ? iv : []);
      setUpi(Array.isArray(up) ? up : []);
      setGate(Array.isArray(gt) ? gt : []);
      setContent(Array.isArray(ct) ? ct : []);
      setDelivery(Array.isArray(dl) ? dl : []);
      setQueue(Array.isArray(qu) ? qu : []);
      setFeedback(Array.isArray(fb) ? fb : []);
      setHomeCare(Array.isArray(hc) ? hc : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load patient engagement workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['patengplus'], load);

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

  function patch(path: string, key: string, body: Record<string, unknown>) {
    return act(path, key, body, 'PATCH');
  }

  const cards = summary
    ? [
        { label: 'Linked ABHA', value: String(summary.linkedAbha ?? 0) },
        { label: 'WhatsApp queued', value: String(summary.whatsappQueued ?? 0) },
        { label: 'IVR queued', value: String(summary.ivrQueued ?? 0) },
        { label: 'Paid UPI links', value: String(summary.paidUpiLinks ?? 0) },
        { label: 'Denied gate scans', value: String(summary.deniedGateScans ?? 0) },
        { label: 'Published content', value: String(summary.publishedContent ?? 0) },
        { label: 'Queue waiting', value: String(summary.queueWaiting ?? 0) },
        { label: 'Open feedback', value: String(summary.openFeedback ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Patient Engagement Plus')}
        description="ABHA sessions, WhatsApp/IVR outreach, UPI payment links, pass gate scans, patient education, queue wait updates, feedback and home care."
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
            <TabsTrigger value="whatsapp">WhatsApp</TabsTrigger>
            <TabsTrigger value="ivr">IVR</TabsTrigger>
            <TabsTrigger value="upi">UPI</TabsTrigger>
            <TabsTrigger value="gate">Gate scan</TabsTrigger>
            <TabsTrigger value="content">Education content</TabsTrigger>
            <TabsTrigger value="delivery">Education delivery</TabsTrigger>
            <TabsTrigger value="queue">Queue wait</TabsTrigger>
            <TabsTrigger value="feedback">Feedback</TabsTrigger>
            <TabsTrigger value="homecare">Home care</TabsTrigger>
          </TabsList>

          <TabsContent value="abha">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>ABHA address</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Initiated at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {abha.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No ABHA sessions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {abha.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.sessionType}</TableCell>
                        <TableCell>{row.abhaAddress ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.initiatedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="patengplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'LINKED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `abha-${row.id}`}
                                  onClick={() => void patch(`${BASE}/abha-sessions/${row.id}/status`, `abha-${row.id}`, { status: 'LINKED' })}
                                >
                                  Mark linked
                                </Button>
                              ) : null}
                              {row.status !== 'FAILED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `abha-${row.id}`}
                                  onClick={() => void patch(`${BASE}/abha-sessions/${row.id}/status`, `abha-${row.id}`, { status: 'FAILED' })}
                                >
                                  Mark failed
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

              <Can anyOf="patengplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Start ABHA session</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="ABHA patient ID" value={abhaForm.patientId} onChange={(e) => setAbhaForm({ ...abhaForm, patientId: e.target.value })} />
                    <Input label="ABHA address" value={abhaForm.abhaAddress} onChange={(e) => setAbhaForm({ ...abhaForm, abhaAddress: e.target.value })} />
                    <Select label="Session type" value={abhaForm.sessionType} onChange={(e) => setAbhaForm({ ...abhaForm, sessionType: e.target.value })}>
                      {['LOGIN', 'LINK', 'CONSENT'].map((s) => (
                        <option key={s} value={s}>{s}</option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'abha'}
                      onClick={() =>
                        void act(`${BASE}/abha-sessions`, 'abha', {
                          patientId: abhaForm.patientId || null,
                          abhaAddress: abhaForm.abhaAddress || null,
                          sessionType: abhaForm.sessionType,
                        }).then((ok) => {
                          if (ok) {
                            setAbhaForm({ patientId: '', abhaAddress: '', sessionType: 'LINK' });
                            setNotice('ABHA session started.');
                          }
                        })
                      }
                    >
                      Create ABHA session
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="whatsapp">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Phone</TableHead>
                      <TableHead>Template</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Sent at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {whatsapp.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No WhatsApp messages queued.</TableCell>
                      </TableRow>
                    ) : null}
                    {whatsapp.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.phone}</TableCell>
                        <TableCell>{row.templateCode ?? '-'}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.sentAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="patengplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <Button size="sm" disabled={busy === `wa-${row.id}`} onClick={() => void patch(`${BASE}/whatsapp/${row.id}/status`, `wa-${row.id}`, { status: 'SENT' })}>
                                  Mark sent
                                </Button>
                              ) : null}
                              {row.status === 'SENT' ? (
                                <Button size="sm" disabled={busy === `wa-${row.id}`} onClick={() => void patch(`${BASE}/whatsapp/${row.id}/status`, `wa-${row.id}`, { status: 'DELIVERED' })}>
                                  Mark delivered
                                </Button>
                              ) : null}
                              {['QUEUED', 'SENT'].includes(row.status) ? (
                                <Button size="sm" variant="outline" disabled={busy === `wa-${row.id}`} onClick={() => void patch(`${BASE}/whatsapp/${row.id}/status`, `wa-${row.id}`, { status: 'FAILED' })}>
                                  Mark failed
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

              <Can anyOf="patengplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue WhatsApp message</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="WhatsApp patient ID" value={waForm.patientId} onChange={(e) => setWaForm({ ...waForm, patientId: e.target.value })} />
                    <Input label="WhatsApp phone" value={waForm.phone} onChange={(e) => setWaForm({ ...waForm, phone: e.target.value })} />
                    <Input label="Template code" value={waForm.templateCode} onChange={(e) => setWaForm({ ...waForm, templateCode: e.target.value })} />
                    <Input label="WhatsApp language" value={waForm.languageCode} onChange={(e) => setWaForm({ ...waForm, languageCode: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Textarea aria-label="WhatsApp body" rows={2} value={waForm.body} onChange={(e) => setWaForm({ ...waForm, body: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'wa' || !waForm.phone.trim()}
                      onClick={() =>
                        void act(`${BASE}/whatsapp`, 'wa', {
                          patientId: waForm.patientId || null,
                          phone: waForm.phone,
                          templateCode: waForm.templateCode || null,
                          languageCode: waForm.languageCode,
                          body: waForm.body || null,
                        }).then((ok) => {
                          if (ok) {
                            setWaForm({ patientId: '', phone: '', templateCode: '', languageCode: 'en', body: '' });
                            setNotice('WhatsApp message queued.');
                          }
                        })
                      }
                    >
                      Queue WhatsApp
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="ivr">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Phone</TableHead>
                      <TableHead>Call type</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Called at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {ivr.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No IVR calls queued.</TableCell>
                      </TableRow>
                    ) : null}
                    {ivr.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.phone}</TableCell>
                        <TableCell>{row.callType}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.calledAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="patengplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <Button size="sm" disabled={busy === `ivr-${row.id}`} onClick={() => void patch(`${BASE}/ivr/${row.id}/status`, `ivr-${row.id}`, { status: 'CALLED' })}>
                                  Mark called
                                </Button>
                              ) : null}
                              {row.status !== 'COMPLETED' ? (
                                <Button size="sm" variant="outline" disabled={busy === `ivr-${row.id}`} onClick={() => void patch(`${BASE}/ivr/${row.id}/status`, `ivr-${row.id}`, { status: 'COMPLETED' })}>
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

              <Can anyOf="patengplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue IVR call</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="IVR patient ID" value={ivrForm.patientId} onChange={(e) => setIvrForm({ ...ivrForm, patientId: e.target.value })} />
                    <Input label="IVR phone" value={ivrForm.phone} onChange={(e) => setIvrForm({ ...ivrForm, phone: e.target.value })} />
                    <Select label="Call type" value={ivrForm.callType} onChange={(e) => setIvrForm({ ...ivrForm, callType: e.target.value })}>
                      {['APPOINTMENT', 'REMINDER', 'RESULT'].map((c) => (
                        <option key={c} value={c}>{c}</option>
                      ))}
                    </Select>
                    <Input label="IVR language" value={ivrForm.languageCode} onChange={(e) => setIvrForm({ ...ivrForm, languageCode: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'ivr' || !ivrForm.phone.trim()}
                      onClick={() =>
                        void act(`${BASE}/ivr`, 'ivr', {
                          patientId: ivrForm.patientId || null,
                          phone: ivrForm.phone,
                          callType: ivrForm.callType,
                          languageCode: ivrForm.languageCode,
                        }).then((ok) => {
                          if (ok) {
                            setIvrForm({ patientId: '', phone: '', callType: 'APPOINTMENT', languageCode: 'en' });
                            setNotice('IVR call queued.');
                          }
                        })
                      }
                    >
                      Queue IVR call
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="upi">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Invoice ref</TableHead>
                      <TableHead>Amount (INR)</TableHead>
                      <TableHead>Link ref</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Paid at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {upi.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No UPI payment links created.</TableCell>
                      </TableRow>
                    ) : null}
                    {upi.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.invoiceRef ?? '-'}</TableCell>
                        <TableCell>{row.amountInr}</TableCell>
                        <TableCell>{row.linkRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.paidAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="patengplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'CREATED' ? (
                                <>
                                  <Button size="sm" disabled={busy === `upi-${row.id}`} onClick={() => void patch(`${BASE}/upi-links/${row.id}/status`, `upi-${row.id}`, { status: 'PAID' })}>
                                    Mark paid
                                  </Button>
                                  <Button size="sm" variant="outline" disabled={busy === `upi-${row.id}`} onClick={() => void patch(`${BASE}/upi-links/${row.id}/status`, `upi-${row.id}`, { status: 'EXPIRED' })}>
                                    Expire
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

              <Can anyOf="patengplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create UPI payment link</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="UPI patient ID" value={upiForm.patientId} onChange={(e) => setUpiForm({ ...upiForm, patientId: e.target.value })} />
                    <Input label="Invoice reference" value={upiForm.invoiceRef} onChange={(e) => setUpiForm({ ...upiForm, invoiceRef: e.target.value })} />
                    <Input label="UPI amount (INR)" value={upiForm.amountInr} onChange={(e) => setUpiForm({ ...upiForm, amountInr: e.target.value })} />
                    <Input label="UPI link reference" value={upiForm.linkRef} onChange={(e) => setUpiForm({ ...upiForm, linkRef: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'upi' || !upiForm.amountInr.trim()}
                      onClick={() =>
                        void act(`${BASE}/upi-links`, 'upi', {
                          patientId: upiForm.patientId || null,
                          invoiceRef: upiForm.invoiceRef || null,
                          amountInr: Number(upiForm.amountInr),
                          linkRef: upiForm.linkRef || null,
                        }).then((ok) => {
                          if (ok) {
                            setUpiForm({ patientId: '', invoiceRef: '', amountInr: '', linkRef: '' });
                            setNotice('UPI payment link created.');
                          }
                        })
                      }
                    >
                      Create UPI link
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="gate">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Pass code</TableHead>
                      <TableHead>Gate</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Scanned at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {gate.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No gate scans recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {gate.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.passCode}</TableCell>
                        <TableCell>{row.gate}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.scanResult)}>{row.scanResult}</Badge>
                        </TableCell>
                        <TableCell>{row.scannedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="patengplus:manage:gate">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.scanResult !== 'ALLOWED' ? (
                                <Button size="sm" disabled={busy === `gate-${row.id}`} onClick={() => void patch(`${BASE}/gate-scans/${row.id}/status`, `gate-${row.id}`, { status: 'ALLOWED' })}>
                                  Allow
                                </Button>
                              ) : null}
                              {row.scanResult !== 'DENIED' ? (
                                <Button size="sm" variant="outline" disabled={busy === `gate-${row.id}`} onClick={() => void patch(`${BASE}/gate-scans/${row.id}/status`, `gate-${row.id}`, { status: 'DENIED' })}>
                                  Deny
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

              <Can anyOf="patengplus:manage:gate">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record gate scan</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Pass code" value={gateForm.passCode} onChange={(e) => setGateForm({ ...gateForm, passCode: e.target.value })} />
                    <Input label="Gate" value={gateForm.gate} onChange={(e) => setGateForm({ ...gateForm, gate: e.target.value })} />
                    <Select label="Scan result" value={gateForm.scanResult} onChange={(e) => setGateForm({ ...gateForm, scanResult: e.target.value })}>
                      {['ALLOWED', 'DENIED'].map((r) => (
                        <option key={r} value={r}>{r}</option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'gate' || !gateForm.passCode.trim() || !gateForm.gate.trim()}
                      onClick={() =>
                        void act(`${BASE}/gate-scans`, 'gate', {
                          passCode: gateForm.passCode,
                          gate: gateForm.gate,
                          scanResult: gateForm.scanResult,
                        }).then((ok) => {
                          if (ok) {
                            setGateForm({ passCode: '', gate: '', scanResult: 'ALLOWED' });
                            setNotice('Gate scan recorded.');
                          }
                        })
                      }
                    >
                      Record gate scan
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="content">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Topic</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Published at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {content.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No education content created.</TableCell>
                      </TableRow>
                    ) : null}
                    {content.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.topic}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.publishedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="patengplus:write:case">
                            {row.status === 'DRAFT' ? (
                              <Button size="sm" disabled={busy === `ct-${row.id}`} onClick={() => void patch(`${BASE}/education-content/${row.id}/status`, `ct-${row.id}`, { status: 'PUBLISHED' })}>
                                Publish
                              </Button>
                            ) : (
                              <Button size="sm" variant="outline" disabled={busy === `ct-${row.id}`} onClick={() => void patch(`${BASE}/education-content/${row.id}/status`, `ct-${row.id}`, { status: 'DRAFT' })}>
                                Unpublish
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="patengplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add education content</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Content topic" value={contentForm.topic} onChange={(e) => setContentForm({ ...contentForm, topic: e.target.value })} />
                    <Input label="Content language" value={contentForm.languageCode} onChange={(e) => setContentForm({ ...contentForm, languageCode: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Textarea aria-label="Education content body" rows={2} value={contentForm.content} onChange={(e) => setContentForm({ ...contentForm, content: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'content' || !contentForm.topic.trim()}
                      onClick={() =>
                        void act(`${BASE}/education-content`, 'content', {
                          topic: contentForm.topic,
                          languageCode: contentForm.languageCode,
                          content: contentForm.content || null,
                        }).then((ok) => {
                          if (ok) {
                            setContentForm({ topic: '', languageCode: 'en', content: '' });
                            setNotice('Education content saved.');
                          }
                        })
                      }
                    >
                      Create education content
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="delivery">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Content</TableHead>
                      <TableHead>Channel</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Delivered at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {delivery.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No education deliveries recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {delivery.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.contentId ? row.contentId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.channel}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.deliveredAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="patengplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'SENT' ? (
                                <>
                                  <Button size="sm" disabled={busy === `dl-${row.id}`} onClick={() => void patch(`${BASE}/education-delivery/${row.id}/status`, `dl-${row.id}`, { status: 'DELIVERED' })}>
                                    Mark delivered
                                  </Button>
                                  <Button size="sm" variant="outline" disabled={busy === `dl-${row.id}`} onClick={() => void patch(`${BASE}/education-delivery/${row.id}/status`, `dl-${row.id}`, { status: 'FAILED' })}>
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

              <Can anyOf="patengplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Send education content</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Delivery content ID" value={deliveryForm.contentId} onChange={(e) => setDeliveryForm({ ...deliveryForm, contentId: e.target.value })} />
                    <Input label="Delivery patient ID" value={deliveryForm.patientId} onChange={(e) => setDeliveryForm({ ...deliveryForm, patientId: e.target.value })} />
                    <Input label="Delivery channel" value={deliveryForm.channel} onChange={(e) => setDeliveryForm({ ...deliveryForm, channel: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'delivery' || !deliveryForm.channel.trim()}
                      onClick={() =>
                        void act(`${BASE}/education-delivery`, 'delivery', {
                          contentId: deliveryForm.contentId || null,
                          patientId: deliveryForm.patientId || null,
                          channel: deliveryForm.channel,
                        }).then((ok) => {
                          if (ok) {
                            setDeliveryForm({ contentId: '', patientId: '', channel: 'WHATSAPP' });
                            setNotice('Education delivery recorded.');
                          }
                        })
                      }
                    >
                      Create education delivery
                    </Button>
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
                      <TableHead>Department</TableHead>
                      <TableHead>Est. wait (min)</TableHead>
                      <TableHead>Channel</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {queue.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No queue wait updates.</TableCell>
                      </TableRow>
                    ) : null}
                    {queue.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.tokenNo ?? '-'}</TableCell>
                        <TableCell>{row.department}</TableCell>
                        <TableCell>{row.estimatedWaitMinutes}</TableCell>
                        <TableCell>{row.channel}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="patengplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <Button size="sm" disabled={busy === `qu-${row.id}`} onClick={() => void patch(`${BASE}/queue-wait/${row.id}/status`, `qu-${row.id}`, { status: 'NOTIFIED' })}>
                                  Notify
                                </Button>
                              ) : null}
                              {row.status === 'NOTIFIED' ? (
                                <Button size="sm" disabled={busy === `qu-${row.id}`} onClick={() => void patch(`${BASE}/queue-wait/${row.id}/status`, `qu-${row.id}`, { status: 'CALLED' })}>
                                  Call
                                </Button>
                              ) : null}
                              {['NOTIFIED', 'CALLED'].includes(row.status) ? (
                                <Button size="sm" variant="outline" disabled={busy === `qu-${row.id}`} onClick={() => void patch(`${BASE}/queue-wait/${row.id}/status`, `qu-${row.id}`, { status: 'COMPLETED' })}>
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

              <Can anyOf="patengplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Post queue wait update</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Queue patient ID" value={queueForm.patientId} onChange={(e) => setQueueForm({ ...queueForm, patientId: e.target.value })} />
                    <Input label="Token number" value={queueForm.tokenNo} onChange={(e) => setQueueForm({ ...queueForm, tokenNo: e.target.value })} />
                    <Input label="Queue department" value={queueForm.department} onChange={(e) => setQueueForm({ ...queueForm, department: e.target.value })} />
                    <Input label="Estimated wait minutes" value={queueForm.estimatedWaitMinutes} onChange={(e) => setQueueForm({ ...queueForm, estimatedWaitMinutes: e.target.value })} />
                    <Input label="Queue channel" value={queueForm.channel} onChange={(e) => setQueueForm({ ...queueForm, channel: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'queue' || !queueForm.department.trim() || !queueForm.estimatedWaitMinutes.trim()}
                      onClick={() =>
                        void act(`${BASE}/queue-wait`, 'queue', {
                          patientId: queueForm.patientId || null,
                          tokenNo: queueForm.tokenNo || null,
                          department: queueForm.department,
                          estimatedWaitMinutes: Number(queueForm.estimatedWaitMinutes),
                          channel: queueForm.channel,
                        }).then((ok) => {
                          if (ok) {
                            setQueueForm({ patientId: '', tokenNo: '', department: '', estimatedWaitMinutes: '', channel: 'DISPLAY' });
                            setNotice('Queue wait update posted.');
                          }
                        })
                      }
                    >
                      Post queue wait
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="feedback">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Rating</TableHead>
                      <TableHead>Comments</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {feedback.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No feedback recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {feedback.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.rating}/5</TableCell>
                        <TableCell>{row.comments ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="patengplus:write:case">
                            {row.status === 'OPEN' ? (
                              <Button size="sm" disabled={busy === `fb-${row.id}`} onClick={() => void patch(`${BASE}/feedback/${row.id}/status`, `fb-${row.id}`, { status: 'RESOLVED' })}>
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

              <Can anyOf="patengplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record feedback</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Feedback patient ID" value={feedbackForm.patientId} onChange={(e) => setFeedbackForm({ ...feedbackForm, patientId: e.target.value })} />
                    <Input label="Feedback rating" value={feedbackForm.rating} onChange={(e) => setFeedbackForm({ ...feedbackForm, rating: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Textarea aria-label="Feedback comments" rows={2} value={feedbackForm.comments} onChange={(e) => setFeedbackForm({ ...feedbackForm, comments: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'feedback' || !feedbackForm.rating.trim()}
                      onClick={() =>
                        void act(`${BASE}/feedback`, 'feedback', {
                          patientId: feedbackForm.patientId || null,
                          rating: Number(feedbackForm.rating),
                          comments: feedbackForm.comments || null,
                        }).then((ok) => {
                          if (ok) {
                            setFeedbackForm({ patientId: '', rating: '5', comments: '' });
                            setNotice('Feedback recorded.');
                          }
                        })
                      }
                    >
                      Create feedback
                    </Button>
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
                      <TableHead>Assigned to</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {homeCare.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No home care orders.</TableCell>
                      </TableRow>
                    ) : null}
                    {homeCare.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.serviceType}</TableCell>
                        <TableCell>{row.address ?? '-'}</TableCell>
                        <TableCell>{row.assignedTo ? row.assignedTo.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="patengplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REQUESTED' ? (
                                <Button size="sm" disabled={busy === `hc-${row.id}`} onClick={() => void patch(`${BASE}/home-care/${row.id}/status`, `hc-${row.id}`, { status: 'ASSIGNED' })}>
                                  Assign
                                </Button>
                              ) : null}
                              {['REQUESTED', 'ASSIGNED'].includes(row.status) ? (
                                <>
                                  <Button size="sm" disabled={busy === `hc-${row.id}`} onClick={() => void patch(`${BASE}/home-care/${row.id}/status`, `hc-${row.id}`, { status: 'COMPLETED' })}>
                                    Complete
                                  </Button>
                                  <Button size="sm" variant="outline" disabled={busy === `hc-${row.id}`} onClick={() => void patch(`${BASE}/home-care/${row.id}/status`, `hc-${row.id}`, { status: 'CANCELLED' })}>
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

              <Can anyOf="patengplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Request home care</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Home care patient ID" value={homeCareForm.patientId} onChange={(e) => setHomeCareForm({ ...homeCareForm, patientId: e.target.value })} />
                    <Input label="Home care service" value={homeCareForm.serviceType} onChange={(e) => setHomeCareForm({ ...homeCareForm, serviceType: e.target.value })} />
                    <Input label="Home care address" value={homeCareForm.address} onChange={(e) => setHomeCareForm({ ...homeCareForm, address: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'homecare' || !homeCareForm.patientId.trim() || !homeCareForm.serviceType.trim()}
                      onClick={() =>
                        void act(`${BASE}/home-care`, 'homecare', {
                          patientId: homeCareForm.patientId,
                          serviceType: homeCareForm.serviceType,
                          address: homeCareForm.address || null,
                        }).then((ok) => {
                          if (ok) {
                            setHomeCareForm({ patientId: '', serviceType: '', address: '' });
                            setNotice('Home care order requested.');
                          }
                        })
                      }
                    >
                      Create home care order
                    </Button>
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
