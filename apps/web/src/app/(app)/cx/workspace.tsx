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
import { PatientPicker, type PatientOption } from '@/components/patient-picker';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { DataTable } from '@/components/data-table';
import { PatientDocsPanel } from './patient-docs-panel';
import { IntlWorkflowPanel } from './intl-workflow-panel';

type Row = Record<string, unknown>;

interface Feedback {
  id: string;
  patientId: string;
  score: number;
  category: string;
  comment: string | null;
  status: string;
}

function text(value: unknown): string {
  if (value == null) return '-';
  return String(value);
}

export function CxWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('feedback');
  const [feedback, setFeedback] = useState<Feedback[]>([]);
  const [summary, setSummary] = useState<Row[] | Row | null>(null);
  const [interactions, setInteractions] = useState<Row[]>([]);
  const [intlCases, setIntlCases] = useState<Row[]>([]);
  const [ivrFlows, setIvrFlows] = useState<Row[]>([]);
  const [messages, setMessages] = useState<Row[]>([]);
  const [calls, setCalls] = useState<Row[]>([]);
  const [campaigns, setCampaigns] = useState<Row[]>([]);
  const [crm, setCrm] = useState<Row | null>(null);
  const [crmPatient, setCrmPatient] = useState<PatientOption | null>(null);
  const [messageFilter, setMessageFilter] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [ivrForm, setIvrForm] = useState({ name: '', greeting: '', afterHoursMessage: '', menu: '[{"digit":"1","label":"Appointments"}]' });
  const [msgForm, setMsgForm] = useState({ patientId: '', channel: 'WHATSAPP', fromAddress: '', subject: '', body: '' });
  const [msgPatient, setMsgPatient] = useState<PatientOption | null>(null);
  const [replyDraft, setReplyDraft] = useState<Record<string, string>>({});
  const [callForm, setCallForm] = useState({
    direction: 'INBOUND',
    callerNumber: '',
    queueName: 'Front desk',
    subject: '',
    waitSeconds: '',
    talkSeconds: '',
    disposition: 'Resolved',
  });
  const [callPatient, setCallPatient] = useState<PatientOption | null>(null);
  const [campaignForm, setCampaignForm] = useState({
    name: '',
    goal: 'NO_SHOW_REDUCTION',
    channel: 'sms',
    templateCode: 'appointment_reminder',
    daysAhead: '3',
  });

  const load = useCallback(async () => {
    try {
      const query = messageFilter ? `?channel=${encodeURIComponent(messageFilter)}` : '';
      const [fb, sum, inter, intl, ivr, msgs, callRows, camp] = await Promise.all([
        apiFetch<Feedback[]>('/cx/feedback').catch(() => [] as Feedback[]),
        apiFetch<Row[] | Row>('/cx/feedback/summary').catch(() => null),
        apiFetch<Row[]>('/cx/interactions').catch(() => [] as Row[]),
        apiFetch<Row[]>('/cx/intl-cases').catch(() => [] as Row[]),
        apiFetch<Row[]>('/cx/ivr-flows').catch(() => [] as Row[]),
        apiFetch<Row[]>(`/cx/messages${query}`).catch(() => [] as Row[]),
        apiFetch<Row[]>('/cx/calls').catch(() => [] as Row[]),
        apiFetch<Row[]>('/cx/campaigns').catch(() => [] as Row[]),
      ]);
      setFeedback(Array.isArray(fb) ? fb : []);
      setSummary(sum);
      setInteractions(Array.isArray(inter) ? inter : []);
      setIntlCases(Array.isArray(intl) ? intl : []);
      setIvrFlows(Array.isArray(ivr) ? ivr : []);
      setMessages(Array.isArray(msgs) ? msgs : []);
      setCalls(Array.isArray(callRows) ? callRows : []);
      setCampaigns(Array.isArray(camp) ? camp : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load patient experience');
    }
  }, [apiFetch, messageFilter]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['patient', 'encounter', 'notification'], load);

  async function act(path: string, key: string, body: Record<string, unknown> = {}, method = 'POST') {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
    } finally {
      setBusy(null);
    }
  }

  async function createIvr() {
    let menu: unknown;
    try {
      menu = JSON.parse(ivrForm.menu);
    } catch {
      setError('IVR menu must be valid JSON array.');
      return;
    }
    setBusy('ivr');
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/cx/ivr-flows', {
        method: 'POST',
        body: JSON.stringify({
          name: ivrForm.name,
          greeting: ivrForm.greeting,
          afterHoursMessage: ivrForm.afterHoursMessage || null,
          menu,
          enabled: true,
        }),
      });
      setIvrForm({ name: '', greeting: '', afterHoursMessage: '', menu: '[{"digit":"1","label":"Appointments"}]' });
      setNotice('IVR flow created.');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not create IVR flow');
    } finally {
      setBusy(null);
    }
  }

  async function recordMessage() {
    setBusy('msg');
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/cx/messages', {
        method: 'POST',
        body: JSON.stringify({
          patientId: msgForm.patientId || null,
          channel: msgForm.channel,
          direction: 'INBOUND',
          fromAddress: msgForm.fromAddress || null,
          subject: msgForm.subject || null,
          body: msgForm.body,
        }),
      });
      setMsgForm({ ...msgForm, fromAddress: '', subject: '', body: '' });
      setNotice('Message recorded.');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not record message');
    } finally {
      setBusy(null);
    }
  }

  async function replyMessage(id: string) {
    const body = (replyDraft[id] ?? '').trim();
    if (!body) return;
    setBusy(`reply-${id}`);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<Row>(`/cx/messages/${id}/reply`, { method: 'POST', body: JSON.stringify({ body }) });
      setReplyDraft((current) => ({ ...current, [id]: '' }));
      setNotice(`Reply ${text(result?.status)}.`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not send reply');
    } finally {
      setBusy(null);
    }
  }

  async function logCall() {
    setBusy('call');
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/cx/calls', {
        method: 'POST',
        body: JSON.stringify({
          patientId: callPatient?.id ?? null,
          direction: callForm.direction,
          callerNumber: callForm.callerNumber || null,
          queueName: callForm.queueName || null,
          subject: callForm.subject || null,
          waitSeconds: callForm.waitSeconds ? Number(callForm.waitSeconds) : null,
          talkSeconds: callForm.talkSeconds ? Number(callForm.talkSeconds) : null,
          disposition: callForm.disposition || null,
        }),
      });
      setCallForm({ ...callForm, callerNumber: '', subject: '', waitSeconds: '', talkSeconds: '' });
      setNotice('Call logged.');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not log call');
    } finally {
      setBusy(null);
    }
  }

  async function createCampaign() {
    setBusy('campaign');
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/cx/campaigns', {
        method: 'POST',
        body: JSON.stringify({
          name: campaignForm.name,
          goal: campaignForm.goal,
          channel: campaignForm.channel,
          templateCode: campaignForm.templateCode,
          daysAhead: Number(campaignForm.daysAhead),
        }),
      });
      setCampaignForm({ ...campaignForm, name: '' });
      setNotice('Campaign created as draft.');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not create campaign');
    } finally {
      setBusy(null);
    }
  }

  async function launchCampaign(id: string) {
    setBusy(`campaign-${id}`);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<{ attempted?: number; sent?: number; failed?: number }>(`/cx/campaigns/${id}/launch`, {
        method: 'POST',
        body: '{}',
      });
      setNotice(`Campaign run: ${result?.sent ?? 0} sent, ${result?.failed ?? 0} skipped/failed of ${result?.attempted ?? 0} due.`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Campaign launch failed');
    } finally {
      setBusy(null);
    }
  }

  async function loadCrm() {
    if (!crmPatient) return;
    setBusy('crm');
    setError(null);
    try {
      setCrm(await apiFetch<Row>(`/cx/crm/${crmPatient.id}`));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not load CRM profile');
    } finally {
      setBusy(null);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Patient experience')}
        description={t('Feedback, contact centre, omnichannel inbox, IVR, campaigns and international patients.')}
        actions={
          <Button variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Tabs value={tab} onValueChange={setTab}>
        <TabsList style={{ marginBottom: 16, flexWrap: 'wrap' }}>
          <TabsTrigger value="feedback">Feedback</TabsTrigger>
          <TabsTrigger value="interactions">Interactions</TabsTrigger>
          <TabsTrigger value="ivr">IVR flows</TabsTrigger>
          <TabsTrigger value="inbox">Omnichannel inbox</TabsTrigger>
          <TabsTrigger value="calls">Call log</TabsTrigger>
          <TabsTrigger value="campaigns">Campaigns</TabsTrigger>
          <TabsTrigger value="crm">CRM lookup</TabsTrigger>
          <TabsTrigger value="intl">International desk</TabsTrigger>
          <TabsTrigger value="patientdocs">Patient docs & gate</TabsTrigger>
        </TabsList>

        <TabsContent value="feedback">
          <Stack gap={16}>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Feedback</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>Score</TableHead>
                    <TableHead>{t('Category')}</TableHead>
                    <TableHead>Comment</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {feedback.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={6}>No feedback.</TableCell>
                    </TableRow>
                  ) : null}
                  {feedback.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.score}</TableCell>
                      <TableCell>{row.category}</TableCell>
                      <TableCell>{row.comment ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={String(row.status).toUpperCase() === 'RESOLVED' ? 'success' : String(row.status).toUpperCase() === 'ACKNOWLEDGED' ? 'information' : 'warning'}>
                          {row.status}
                        </Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="cx:write:cx">
                          <div style={{ display: 'flex', gap: 6 }}>
                            {['NEW', 'OPEN'].includes(String(row.status).toUpperCase()) ? (
                              <Button size="sm" variant="outline" disabled={busy === row.id} onClick={() => void act(`/cx/feedback/${row.id}/acknowledge`, row.id)}>
                                {t('Acknowledge')}
                              </Button>
                            ) : null}
                            {String(row.status).toUpperCase() !== 'RESOLVED' ? (
                              <Button
                                size="sm"
                                disabled={busy === row.id}
                                onClick={() =>
                                  void act(`/cx/feedback/${row.id}/resolve`, row.id, {
                                    resolution: 'Resolved by the patient experience team',
                                  })
                                }
                              >
                                Resolve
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
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Feedback summary</h2>
              <DataTable rows={summary} empty="No summary." />
            </ContentPanel>
          </Stack>
        </TabsContent>

        <TabsContent value="interactions">
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Contact interactions</h2>
            <DataTable rows={interactions} empty="No interactions." />
          </ContentPanel>
        </TabsContent>

        <TabsContent value="ivr">
          <Stack gap={16}>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>IVR flows</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Name</TableHead>
                    <TableHead>Greeting</TableHead>
                    <TableHead>Menu</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {ivrFlows.length === 0 && (
                    <TableRow>
                      <TableCell colSpan={5}>No IVR flows configured.</TableCell>
                    </TableRow>
                  )}
                  {ivrFlows.map((row) => (
                    <TableRow key={String(row.id)}>
                      <TableCell>{text(row.name)}</TableCell>
                      <TableCell>{text(row.greeting)}</TableCell>
                      <TableCell>
                        <code style={{ fontSize: 11 }}>{JSON.stringify(row.menu)}</code>
                      </TableCell>
                      <TableCell>
                        <Badge variant={Boolean(row.enabled) ? 'success' : 'neutral'}>{Boolean(row.enabled) ? 'ENABLED' : 'DISABLED'}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="cx:write:cx">
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={busy === `ivr-${row.id}`}
                            onClick={() => void act(`/cx/ivr-flows/${row.id}`, `ivr-${row.id}`, { enabled: !Boolean(row.enabled) }, 'PUT')}
                          >
                            {Boolean(row.enabled) ? 'Disable' : 'Enable'}
                          </Button>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
            <Can anyOf="cx:write:cx">
              <ContentPanel>
                <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New IVR flow</h2>
                <div style={{ display: 'grid', gap: 10 }}>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: 10 }}>
                    <Input label="Name" value={ivrForm.name} onChange={(e) => setIvrForm({ ...ivrForm, name: e.target.value })} />
                    <Input label="Greeting" value={ivrForm.greeting} onChange={(e) => setIvrForm({ ...ivrForm, greeting: e.target.value })} />
                    <Input
                      label="After-hours message"
                      value={ivrForm.afterHoursMessage}
                      onChange={(e) => setIvrForm({ ...ivrForm, afterHoursMessage: e.target.value })}
                    />
                  </div>
                  <Textarea
                    aria-label="IVR menu JSON"
                    rows={3}
                    value={ivrForm.menu}
                    onChange={(e) => setIvrForm({ ...ivrForm, menu: e.target.value })}
                  />
                  <div>
                    <Button disabled={busy === 'ivr' || !ivrForm.name.trim() || !ivrForm.greeting.trim()} onClick={() => void createIvr()}>
                      Create IVR flow
                    </Button>
                  </div>
                </div>
              </ContentPanel>
            </Can>
          </Stack>
        </TabsContent>

        <TabsContent value="inbox">
          <Stack gap={16}>
            <ContentPanel>
              <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, flexWrap: 'wrap', marginBottom: 10 }}>
                <h2 style={{ margin: 0, fontSize: 16 }}>Omnichannel inbox</h2>
                <Select aria-label="Channel filter" value={messageFilter} onChange={(e) => setMessageFilter(e.target.value)}>
                  <option value="">All channels</option>
                  <option value="WHATSAPP">WhatsApp</option>
                  <option value="CHAT">Chat</option>
                  <option value="EMAIL">Email</option>
                  <option value="SMS">SMS</option>
                </Select>
              </div>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Channel</TableHead>
                    <TableHead>Direction</TableHead>
                    <TableHead>From / To</TableHead>
                    <TableHead>Body</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead>Reply</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {messages.length === 0 && (
                    <TableRow>
                      <TableCell colSpan={6}>No messages yet.</TableCell>
                    </TableRow>
                  )}
                  {messages.map((row) => {
                    const id = String(row.id);
                    return (
                      <TableRow key={id}>
                        <TableCell>
                          <Badge variant="information">{text(row.channel)}</Badge>
                        </TableCell>
                        <TableCell>{text(row.direction)}</TableCell>
                        <TableCell>{text(row.fromAddress ?? row.toAddress)}</TableCell>
                        <TableCell>{text(row.body)}</TableCell>
                        <TableCell>
                          <Badge variant={String(row.status) === 'SENT' || String(row.status) === 'RECEIVED' ? 'success' : 'critical'}>{text(row.status)}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="cx:write:cx">
                            <div style={{ display: 'flex', gap: 6, minWidth: 220 }}>
                              <Input
                                aria-label="Reply body"
                                value={replyDraft[id] ?? ''}
                                placeholder="Reply..."
                                onChange={(e) => setReplyDraft((current) => ({ ...current, [id]: e.target.value }))}
                              />
                              <Button size="sm" disabled={busy === `reply-${id}`} onClick={() => void replyMessage(id)}>
                                Send
                              </Button>
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    );
                  })}
                </TableBody>
              </Table>
            </ContentPanel>
            <Can anyOf="cx:write:cx">
              <ContentPanel>
                <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record inbound message</h2>
                <div style={{ display: 'grid', gap: 10 }}>
                  <PatientPicker apiFetch={apiFetch} value={msgPatient} onSelect={(p) => { setMsgPatient(p); setMsgForm({ ...msgForm, patientId: p.id }); }} onClear={() => { setMsgPatient(null); setMsgForm({ ...msgForm, patientId: '' }); }} label="Patient (optional)" />
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
                      Channel
                      <Select aria-label="Channel" value={msgForm.channel} onChange={(e) => setMsgForm({ ...msgForm, channel: e.target.value })}>
                        <option value="WHATSAPP">WhatsApp</option>
                        <option value="CHAT">Chat</option>
                        <option value="EMAIL">Email</option>
                        <option value="SMS">SMS</option>
                      </Select>
                    </label>
                    <Input label="From address" value={msgForm.fromAddress} onChange={(e) => setMsgForm({ ...msgForm, fromAddress: e.target.value })} />
                    <Input label="Subject" value={msgForm.subject} onChange={(e) => setMsgForm({ ...msgForm, subject: e.target.value })} />
                  </div>
                  <Textarea rows={2} aria-label="Message body" placeholder="Message body" value={msgForm.body} onChange={(e) => setMsgForm({ ...msgForm, body: e.target.value })} />
                  <div>
                    <Button disabled={busy === 'msg' || !msgForm.body.trim()} onClick={() => void recordMessage()}>
                      Record message
                    </Button>
                  </div>
                </div>
              </ContentPanel>
            </Can>
          </Stack>
        </TabsContent>

        <TabsContent value="calls">
          <Stack gap={16}>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Call log</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Direction</TableHead>
                    <TableHead>Caller</TableHead>
                    <TableHead>Queue</TableHead>
                    <TableHead>Subject</TableHead>
                    <TableHead>Wait / Talk</TableHead>
                    <TableHead>Disposition</TableHead>
                    <TableHead>Status</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {calls.length === 0 && (
                    <TableRow>
                      <TableCell colSpan={7}>No calls logged.</TableCell>
                    </TableRow>
                  )}
                  {calls.map((row) => (
                    <TableRow key={String(row.id)}>
                      <TableCell>{text(row.direction)}</TableCell>
                      <TableCell>{text(row.callerNumber)}</TableCell>
                      <TableCell>{text(row.queueName)}</TableCell>
                      <TableCell>{text(row.subject)}</TableCell>
                      <TableCell>
                        {text(row.waitSeconds)}s / {text(row.talkSeconds)}s
                      </TableCell>
                      <TableCell>{text(row.disposition)}</TableCell>
                      <TableCell>
                        <Badge variant={String(row.status) === 'CLOSED' ? 'success' : 'warning'}>{text(row.status)}</Badge>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
            <Can anyOf="cx:write:cx">
              <ContentPanel>
                <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Log a call</h2>
                <div style={{ display: 'grid', gap: 10 }}>
                  <PatientPicker apiFetch={apiFetch} value={callPatient} onSelect={setCallPatient} onClear={() => setCallPatient(null)} label="Patient (optional)" />
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 10 }}>
                    <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
                      Direction
                      <Select aria-label="Direction" value={callForm.direction} onChange={(e) => setCallForm({ ...callForm, direction: e.target.value })}>
                        <option value="INBOUND">Inbound</option>
                        <option value="OUTBOUND">Outbound</option>
                      </Select>
                    </label>
                    <Input label="Caller number" value={callForm.callerNumber} onChange={(e) => setCallForm({ ...callForm, callerNumber: e.target.value })} />
                    <Input label="Queue" value={callForm.queueName} onChange={(e) => setCallForm({ ...callForm, queueName: e.target.value })} />
                    <Input label="Subject" value={callForm.subject} onChange={(e) => setCallForm({ ...callForm, subject: e.target.value })} />
                    <Input label="Wait (seconds)" type="number" value={callForm.waitSeconds} onChange={(e) => setCallForm({ ...callForm, waitSeconds: e.target.value })} />
                    <Input label="Talk (seconds)" type="number" value={callForm.talkSeconds} onChange={(e) => setCallForm({ ...callForm, talkSeconds: e.target.value })} />
                    <Input label="Disposition" value={callForm.disposition} onChange={(e) => setCallForm({ ...callForm, disposition: e.target.value })} />
                  </div>
                  <div>
                    <Button disabled={busy === 'call'} onClick={() => void logCall()}>
                      Log call
                    </Button>
                  </div>
                </div>
              </ContentPanel>
            </Can>
          </Stack>
        </TabsContent>

        <TabsContent value="campaigns">
          <Stack gap={16}>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Reminder & no-show reduction campaigns</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Name</TableHead>
                    <TableHead>Goal</TableHead>
                    <TableHead>Channel</TableHead>
                    <TableHead>Template</TableHead>
                    <TableHead>Window</TableHead>
                    <TableHead>Sent / Failed</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {campaigns.length === 0 && (
                    <TableRow>
                      <TableCell colSpan={8}>No campaigns yet.</TableCell>
                    </TableRow>
                  )}
                  {campaigns.map((row) => (
                    <TableRow key={String(row.id)}>
                      <TableCell>{text(row.name)}</TableCell>
                      <TableCell>{text(row.goal)}</TableCell>
                      <TableCell>{text(row.channel)}</TableCell>
                      <TableCell>{text(row.templateCode)}</TableCell>
                      <TableCell>{text(row.daysAhead)} days</TableCell>
                      <TableCell>
                        {text(row.sentCount)} / {text(row.failedCount)}
                      </TableCell>
                      <TableCell>
                        <Badge variant={String(row.status) === 'ACTIVE' ? 'success' : 'neutral'}>{text(row.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="cx:write:cx">
                          <Button size="sm" disabled={busy === `campaign-${row.id}`} onClick={() => void launchCampaign(String(row.id))}>
                            {busy === `campaign-${row.id}` ? 'Running...' : 'Launch'}
                          </Button>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
            <Can anyOf="cx:write:cx">
              <ContentPanel>
                <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New campaign</h2>
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                  <Input label="Name" value={campaignForm.name} onChange={(e) => setCampaignForm({ ...campaignForm, name: e.target.value })} />
                  <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
                    Goal
                    <Select aria-label="Goal" value={campaignForm.goal} onChange={(e) => setCampaignForm({ ...campaignForm, goal: e.target.value })}>
                      <option value="NO_SHOW_REDUCTION">No-show reduction</option>
                      <option value="REMINDER">Reminder</option>
                      <option value="FOLLOW_UP">Follow-up</option>
                      <option value="FEEDBACK">Feedback</option>
                    </Select>
                  </label>
                  <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
                    Channel
                    <Select aria-label="Channel" value={campaignForm.channel} onChange={(e) => setCampaignForm({ ...campaignForm, channel: e.target.value })}>
                      <option value="sms">SMS</option>
                      <option value="whatsapp">WhatsApp</option>
                      <option value="email">Email</option>
                    </Select>
                  </label>
                  <Input label="Template code" value={campaignForm.templateCode} onChange={(e) => setCampaignForm({ ...campaignForm, templateCode: e.target.value })} />
                  <Input label="Days ahead" type="number" value={campaignForm.daysAhead} onChange={(e) => setCampaignForm({ ...campaignForm, daysAhead: e.target.value })} />
                </div>
                <div style={{ marginTop: 12 }}>
                  <Button disabled={busy === 'campaign' || !campaignForm.name.trim()} onClick={() => void createCampaign()}>
                    Create campaign
                  </Button>
                </div>
              </ContentPanel>
            </Can>
          </Stack>
        </TabsContent>

        <TabsContent value="crm">
          <Stack gap={16}>
            <ContentPanel>
              <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ flex: 1, minWidth: 240 }}>
                  <PatientPicker apiFetch={apiFetch} value={crmPatient} onSelect={setCrmPatient} onClear={() => { setCrmPatient(null); setCrm(null); }} label="Find patient" />
                </div>
                <Button disabled={!crmPatient || busy === 'crm'} onClick={() => void loadCrm()}>
                  Load CRM profile
                </Button>
              </div>
            </ContentPanel>
            {crm && (
              <Stack gap={16}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 8px', fontSize: 16 }}>Patient snapshot</h2>
                  <pre style={{ margin: 0, fontSize: 12, overflow: 'auto' }}>{JSON.stringify(crm.patient, null, 2)}</pre>
                  <div style={{ marginTop: 8, fontSize: 13 }}>Loyalty: {JSON.stringify(crm.loyalty)}</div>
                </ContentPanel>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 8px', fontSize: 16 }}>Recent interactions</h2>
                  <DataTable rows={(crm.interactions as Row[]) ?? []} empty="No interactions." />
                </ContentPanel>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 8px', fontSize: 16 }}>Feedback</h2>
                  <DataTable rows={(crm.feedback as Row[]) ?? []} empty="No feedback." />
                </ContentPanel>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 8px', fontSize: 16 }}>Appointments</h2>
                  <DataTable rows={(crm.appointments as Row[]) ?? []} empty="No appointments." />
                </ContentPanel>
              </Stack>
            )}
          </Stack>
        </TabsContent>

        <TabsContent value="intl">
          <Stack gap={16}>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>International cases</h2>
              <DataTable rows={intlCases} empty="No international cases." />
            </ContentPanel>
            <IntlWorkflowPanel apiFetch={apiFetch} />
          </Stack>
        </TabsContent>

        <TabsContent value="patientdocs">
          <PatientDocsPanel apiFetch={apiFetch} />
        </TabsContent>
      </Tabs>
    </div>
  );
}
