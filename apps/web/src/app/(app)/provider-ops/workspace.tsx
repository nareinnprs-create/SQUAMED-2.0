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

const PROVIDER_TYPES = ['WHATSAPP', 'DLT', 'UPI', 'ABHA', 'IVR', 'SMS', 'PAYMENT'];
const CHANNELS = ['WHATSAPP', 'SMS', 'IVR', 'DLT'];

interface ProviderAccount {
  id: string;
  providerType: string;
  providerName: string;
  endpointUrl: string | null;
  credentialRef: string | null;
  status: string;
}

interface ProviderMessage {
  id: string;
  providerAccountId: string | null;
  patientId: string | null;
  channel: string;
  templateCode: string | null;
  languageCode: string;
  recipient: string | null;
  body: string | null;
  status: string;
  sentAt: string | null;
}

interface SendAttempt {
  id: string;
  messageId: string | null;
  attemptNo: number;
  responseJson: string | null;
  status: string;
  attemptedAt: string | null;
}

interface ProviderCallback {
  id: string;
  providerType: string;
  callbackRef: string | null;
  payload: string | null;
  status: string;
  receivedAt: string | null;
}

interface UpiQr {
  id: string;
  patientId: string | null;
  invoiceRef: string | null;
  amountInr: number;
  upiUri: string | null;
  status: string;
  paidAt: string | null;
}

interface AbhaSession {
  id: string;
  patientId: string | null;
  abhaAddress: string | null;
  stateToken: string | null;
  status: string;
  completedAt: string | null;
}

interface IvrCall {
  id: string;
  patientId: string | null;
  phone: string;
  languageCode: string;
  purpose: string | null;
  status: string;
  calledAt: string | null;
}

interface Summary {
  activeAccounts: number;
  queuedMessages: number;
  sentMessages: number;
  pendingCallbacks: number;
  paidUpi: number;
  linkedAbha: number;
  queuedIvr: number;
}

const emptyAccountForm = { providerType: 'WHATSAPP', providerName: '', endpointUrl: '', credentialRef: '' };
const emptyMessageForm = { channel: 'WHATSAPP', templateCode: '', languageCode: 'en', recipient: '', body: '' };
const emptyAttemptForm = { messageId: '', attemptNo: '', responseJson: '' };
const emptyCallbackForm = { providerType: 'WHATSAPP', callbackRef: '', payload: '' };
const emptyUpiForm = { patientId: '', invoiceRef: '', amountInr: '' };
const emptyAbhaForm = { patientId: '', abhaAddress: '' };
const emptyIvrForm = { patientId: '', phone: '', languageCode: 'en', purpose: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'SENT', 'DELIVERED', 'SUCCESS', 'PROCESSED', 'PAID', 'LINKED', 'CALLED', 'COMPLETED'].includes(upper)) {
    return 'success';
  }
  if (['INACTIVE', 'FAILED', 'EXPIRED'].includes(upper)) return 'critical';
  if (['QUEUED', 'PENDING', 'GENERATED', 'INITIATED', 'RECEIVED'].includes(upper)) return 'warning';
  return 'neutral';
}

export function ProviderOpsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('accounts');
  const [accounts, setAccounts] = useState<ProviderAccount[]>([]);
  const [messages, setMessages] = useState<ProviderMessage[]>([]);
  const [attempts, setAttempts] = useState<SendAttempt[]>([]);
  const [callbacks, setCallbacks] = useState<ProviderCallback[]>([]);
  const [upiQrs, setUpiQrs] = useState<UpiQr[]>([]);
  const [abhaSessions, setAbhaSessions] = useState<AbhaSession[]>([]);
  const [ivrCalls, setIvrCalls] = useState<IvrCall[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [accountForm, setAccountForm] = useState(emptyAccountForm);
  const [messageForm, setMessageForm] = useState(emptyMessageForm);
  const [attemptForm, setAttemptForm] = useState(emptyAttemptForm);
  const [callbackForm, setCallbackForm] = useState(emptyCallbackForm);
  const [upiForm, setUpiForm] = useState(emptyUpiForm);
  const [abhaForm, setAbhaForm] = useState(emptyAbhaForm);
  const [ivrForm, setIvrForm] = useState(emptyIvrForm);

  const load = useCallback(async () => {
    try {
      const [acc, msg, att, cb, upi, abha, ivr, sum] = await Promise.all([
        apiFetch<ProviderAccount[]>('/provider-ops/accounts').catch(() => [] as ProviderAccount[]),
        apiFetch<ProviderMessage[]>('/provider-ops/messages').catch(() => [] as ProviderMessage[]),
        apiFetch<SendAttempt[]>('/provider-ops/attempts').catch(() => [] as SendAttempt[]),
        apiFetch<ProviderCallback[]>('/provider-ops/callbacks').catch(() => [] as ProviderCallback[]),
        apiFetch<UpiQr[]>('/provider-ops/upi-qr').catch(() => [] as UpiQr[]),
        apiFetch<AbhaSession[]>('/provider-ops/abha-sessions').catch(() => [] as AbhaSession[]),
        apiFetch<IvrCall[]>('/provider-ops/ivr-calls').catch(() => [] as IvrCall[]),
        apiFetch<Summary>('/provider-ops/summary').catch(() => null),
      ]);
      setAccounts(Array.isArray(acc) ? acc : []);
      setMessages(Array.isArray(msg) ? msg : []);
      setAttempts(Array.isArray(att) ? att : []);
      setCallbacks(Array.isArray(cb) ? cb : []);
      setUpiQrs(Array.isArray(upi) ? upi : []);
      setAbhaSessions(Array.isArray(abha) ? abha : []);
      setIvrCalls(Array.isArray(ivr) ? ivr : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load provider ops workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['providerops'], load);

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

  async function createAccount() {
    const ok = await act('/provider-ops/accounts', 'account', {
      providerType: accountForm.providerType,
      providerName: accountForm.providerName,
      endpointUrl: accountForm.endpointUrl || null,
      credentialRef: accountForm.credentialRef || null,
    });
    if (ok) {
      setAccountForm(emptyAccountForm);
      setNotice('Provider account saved.');
    }
  }

  async function createMessage() {
    const ok = await act('/provider-ops/messages', 'message', {
      channel: messageForm.channel,
      templateCode: messageForm.templateCode || null,
      languageCode: messageForm.languageCode,
      recipient: messageForm.recipient || null,
      body: messageForm.body || null,
    });
    if (ok) {
      setMessageForm(emptyMessageForm);
      setNotice('Message queued.');
    }
  }

  async function createAttempt() {
    const ok = await act('/provider-ops/attempts', 'attempt', {
      messageId: attemptForm.messageId || null,
      attemptNo: attemptForm.attemptNo ? Number(attemptForm.attemptNo) : null,
      responseJson: attemptForm.responseJson || null,
    });
    if (ok) {
      setAttemptForm(emptyAttemptForm);
      setNotice('Attempt recorded.');
    }
  }

  async function createCallback() {
    const ok = await act('/provider-ops/callbacks', 'callback', {
      providerType: callbackForm.providerType,
      callbackRef: callbackForm.callbackRef || null,
      payload: callbackForm.payload || null,
    });
    if (ok) {
      setCallbackForm(emptyCallbackForm);
      setNotice('Callback recorded.');
    }
  }

  async function createUpiQr() {
    const ok = await act('/provider-ops/upi-qr', 'upi', {
      patientId: upiForm.patientId || null,
      invoiceRef: upiForm.invoiceRef || null,
      amountInr: Number(upiForm.amountInr),
    });
    if (ok) {
      setUpiForm(emptyUpiForm);
      setNotice('UPI QR generated.');
    }
  }

  async function createAbhaSession() {
    const ok = await act('/provider-ops/abha-sessions', 'abha', {
      patientId: abhaForm.patientId || null,
      abhaAddress: abhaForm.abhaAddress || null,
    });
    if (ok) {
      setAbhaForm(emptyAbhaForm);
      setNotice('ABHA session initiated.');
    }
  }

  async function createIvrCall() {
    const ok = await act('/provider-ops/ivr-calls', 'ivr', {
      patientId: ivrForm.patientId || null,
      phone: ivrForm.phone,
      languageCode: ivrForm.languageCode,
      purpose: ivrForm.purpose || null,
    });
    if (ok) {
      setIvrForm(emptyIvrForm);
      setNotice('IVR call queued.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active accounts', value: String(summary.activeAccounts ?? 0) },
        { label: 'Queued messages', value: String(summary.queuedMessages ?? 0) },
        { label: 'Sent messages', value: String(summary.sentMessages ?? 0) },
        { label: 'Pending callbacks', value: String(summary.pendingCallbacks ?? 0) },
        { label: 'Paid UPI', value: String(summary.paidUpi ?? 0) },
        { label: 'Linked ABHA', value: String(summary.linkedAbha ?? 0) },
        { label: 'Queued IVR', value: String(summary.queuedIvr ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Provider Ops - WhatsApp, UPI, ABHA, IVR')}
        description="Provider accounts, WhatsApp/DLT messaging, UPI QR payments, ABHA OAuth sessions, callbacks and IVR call requests."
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
            <TabsTrigger value="accounts">Accounts</TabsTrigger>
            <TabsTrigger value="messages">Messages</TabsTrigger>
            <TabsTrigger value="attempts">Attempts</TabsTrigger>
            <TabsTrigger value="callbacks">Callbacks</TabsTrigger>
            <TabsTrigger value="upi">UPI QR</TabsTrigger>
            <TabsTrigger value="abha">ABHA sessions</TabsTrigger>
            <TabsTrigger value="ivr">IVR calls</TabsTrigger>
          </TabsList>

          <TabsContent value="accounts">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Type</TableHead>
                      <TableHead>Provider</TableHead>
                      <TableHead>Endpoint</TableHead>
                      <TableHead>Credential ref</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {accounts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No provider accounts configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {accounts.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.providerType}</TableCell>
                        <TableCell>{row.providerName}</TableCell>
                        <TableCell>{row.endpointUrl ?? '-'}</TableCell>
                        <TableCell>{row.credentialRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="providerops:write:provider">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `acc-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/provider-ops/accounts/${row.id}/status`,
                                  `acc-${row.id}`,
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

              <Can anyOf="providerops:write:provider">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New provider account</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Select
                        label="Account provider type"
                        value={accountForm.providerType}
                        onChange={(e) => setAccountForm({ ...accountForm, providerType: e.target.value })}
                      >
                        {PROVIDER_TYPES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                      <Input
                        label="Account provider name"
                        value={accountForm.providerName}
                        onChange={(e) => setAccountForm({ ...accountForm, providerName: e.target.value })}
                      />
                      <Input
                        label="Account endpoint URL"
                        value={accountForm.endpointUrl}
                        onChange={(e) => setAccountForm({ ...accountForm, endpointUrl: e.target.value })}
                      />
                      <Input
                        label="Account credential ref"
                        value={accountForm.credentialRef}
                        onChange={(e) => setAccountForm({ ...accountForm, credentialRef: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'account' || !accountForm.providerName.trim()}
                        onClick={() => void createAccount()}
                      >
                        Create account
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="messages">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Channel</TableHead>
                      <TableHead>Template</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Recipient</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Sent at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {messages.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No messages queued.</TableCell>
                      </TableRow>
                    ) : null}
                    {messages.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.channel}</TableCell>
                        <TableCell>{row.templateCode ?? '-'}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>{row.recipient ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.sentAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="providerops:send:message">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `msg-${row.id}`}
                                  onClick={() =>
                                    void act(`/provider-ops/messages/${row.id}/status`, `msg-${row.id}`, { status: 'SENT' }, 'PATCH')
                                  }
                                >
                                  Mark sent
                                </Button>
                              ) : null}
                              {row.status === 'SENT' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `msg-${row.id}`}
                                  onClick={() =>
                                    void act(`/provider-ops/messages/${row.id}/status`, `msg-${row.id}`, { status: 'DELIVERED' }, 'PATCH')
                                  }
                                >
                                  Mark delivered
                                </Button>
                              ) : null}
                              {row.status !== 'FAILED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `msg-${row.id}`}
                                  onClick={() =>
                                    void act(`/provider-ops/messages/${row.id}/status`, `msg-${row.id}`, { status: 'FAILED' }, 'PATCH')
                                  }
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

              <Can anyOf="providerops:send:message">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue message</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Select
                        label="Message channel"
                        value={messageForm.channel}
                        onChange={(e) => setMessageForm({ ...messageForm, channel: e.target.value })}
                      >
                        {CHANNELS.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Input
                        label="Message template code"
                        value={messageForm.templateCode}
                        onChange={(e) => setMessageForm({ ...messageForm, templateCode: e.target.value })}
                      />
                      <Input
                        label="Message language"
                        value={messageForm.languageCode}
                        onChange={(e) => setMessageForm({ ...messageForm, languageCode: e.target.value })}
                      />
                      <Input
                        label="Message recipient"
                        value={messageForm.recipient}
                        onChange={(e) => setMessageForm({ ...messageForm, recipient: e.target.value })}
                      />
                    </div>
                    <Textarea
                      aria-label="Message body"
                      rows={2}
                      value={messageForm.body}
                      onChange={(e) => setMessageForm({ ...messageForm, body: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'message'} onClick={() => void createMessage()}>
                        Queue message
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="attempts">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Message</TableHead>
                      <TableHead>Attempt</TableHead>
                      <TableHead>Response</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Attempted at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {attempts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No send attempts recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {attempts.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.messageId ? row.messageId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.attemptNo}</TableCell>
                        <TableCell>{row.responseJson ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.attemptedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="providerops:write:provider">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'SUCCESS' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `att-${row.id}`}
                                  onClick={() =>
                                    void act(`/provider-ops/attempts/${row.id}/status`, `att-${row.id}`, { status: 'SUCCESS' }, 'PATCH')
                                  }
                                >
                                  Mark success
                                </Button>
                              ) : null}
                              {row.status !== 'FAILED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `att-${row.id}`}
                                  onClick={() =>
                                    void act(`/provider-ops/attempts/${row.id}/status`, `att-${row.id}`, { status: 'FAILED' }, 'PATCH')
                                  }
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

              <Can anyOf="providerops:write:provider">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record send attempt</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input
                      label="Attempt message ID"
                      value={attemptForm.messageId}
                      onChange={(e) => setAttemptForm({ ...attemptForm, messageId: e.target.value })}
                    />
                    <Input
                      label="Attempt number"
                      value={attemptForm.attemptNo}
                      onChange={(e) => setAttemptForm({ ...attemptForm, attemptNo: e.target.value })}
                    />
                    <Input
                      label="Attempt response"
                      value={attemptForm.responseJson}
                      onChange={(e) => setAttemptForm({ ...attemptForm, responseJson: e.target.value })}
                    />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'attempt'} onClick={() => void createAttempt()}>
                      Record attempt
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="callbacks">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Provider</TableHead>
                      <TableHead>Reference</TableHead>
                      <TableHead>Payload</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Received at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {callbacks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No callbacks received.</TableCell>
                      </TableRow>
                    ) : null}
                    {callbacks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.providerType}</TableCell>
                        <TableCell>{row.callbackRef ?? '-'}</TableCell>
                        <TableCell>{row.payload ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.receivedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="providerops:write:provider">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'RECEIVED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `cb-${row.id}`}
                                    onClick={() =>
                                      void act(`/provider-ops/callbacks/${row.id}/status`, `cb-${row.id}`, { status: 'PROCESSED' }, 'PATCH')
                                    }
                                  >
                                    Process
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `cb-${row.id}`}
                                    onClick={() =>
                                      void act(`/provider-ops/callbacks/${row.id}/status`, `cb-${row.id}`, { status: 'FAILED' }, 'PATCH')
                                    }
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

              <Can anyOf="providerops:write:provider">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record callback</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Select
                        label="Callback provider type"
                        value={callbackForm.providerType}
                        onChange={(e) => setCallbackForm({ ...callbackForm, providerType: e.target.value })}
                      >
                        {PROVIDER_TYPES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                      <Input
                        label="Callback reference"
                        value={callbackForm.callbackRef}
                        onChange={(e) => setCallbackForm({ ...callbackForm, callbackRef: e.target.value })}
                      />
                    </div>
                    <Textarea
                      aria-label="Callback payload"
                      rows={2}
                      value={callbackForm.payload}
                      onChange={(e) => setCallbackForm({ ...callbackForm, payload: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'callback'} onClick={() => void createCallback()}>
                        Record callback
                      </Button>
                    </div>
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
                      <TableHead>Invoice</TableHead>
                      <TableHead>Amount (INR)</TableHead>
                      <TableHead>UPI URI</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Paid at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {upiQrs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No UPI QR codes generated.</TableCell>
                      </TableRow>
                    ) : null}
                    {upiQrs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.invoiceRef ?? '-'}</TableCell>
                        <TableCell>{row.amountInr}</TableCell>
                        <TableCell>{row.upiUri ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.paidAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="providerops:write:provider">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'GENERATED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `upi-${row.id}`}
                                    onClick={() =>
                                      void act(`/provider-ops/upi-qr/${row.id}/status`, `upi-${row.id}`, { status: 'PAID' }, 'PATCH')
                                    }
                                  >
                                    Mark paid
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `upi-${row.id}`}
                                    onClick={() =>
                                      void act(`/provider-ops/upi-qr/${row.id}/status`, `upi-${row.id}`, { status: 'EXPIRED' }, 'PATCH')
                                    }
                                  >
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

              <Can anyOf="providerops:write:provider">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Generate UPI QR</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input
                      label="UPI patient ID"
                      value={upiForm.patientId}
                      onChange={(e) => setUpiForm({ ...upiForm, patientId: e.target.value })}
                    />
                    <Input
                      label="UPI invoice ref"
                      value={upiForm.invoiceRef}
                      onChange={(e) => setUpiForm({ ...upiForm, invoiceRef: e.target.value })}
                    />
                    <Input
                      label="UPI amount (INR)"
                      value={upiForm.amountInr}
                      onChange={(e) => setUpiForm({ ...upiForm, amountInr: e.target.value })}
                    />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'upi' || !upiForm.amountInr.trim()} onClick={() => void createUpiQr()}>
                      Generate UPI QR
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="abha">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>ABHA address</TableHead>
                      <TableHead>State token</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {abhaSessions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No ABHA OAuth sessions.</TableCell>
                      </TableRow>
                    ) : null}
                    {abhaSessions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.abhaAddress ?? '-'}</TableCell>
                        <TableCell>{row.stateToken ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="providerops:write:provider">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'LINKED' && row.abhaAddress ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `abha-${row.id}`}
                                  onClick={() =>
                                    void act(`/provider-ops/abha-sessions/${row.id}/status`, `abha-${row.id}`, { status: 'LINKED' }, 'PATCH')
                                  }
                                >
                                  Mark linked
                                </Button>
                              ) : null}
                              {row.status !== 'FAILED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `abha-${row.id}`}
                                  onClick={() =>
                                    void act(`/provider-ops/abha-sessions/${row.id}/status`, `abha-${row.id}`, { status: 'FAILED' }, 'PATCH')
                                  }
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

              <Can anyOf="providerops:write:provider">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Start ABHA OAuth session</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input
                      label="ABHA session patient ID"
                      value={abhaForm.patientId}
                      onChange={(e) => setAbhaForm({ ...abhaForm, patientId: e.target.value })}
                    />
                    <Input
                      label="ABHA session address"
                      value={abhaForm.abhaAddress}
                      onChange={(e) => setAbhaForm({ ...abhaForm, abhaAddress: e.target.value })}
                    />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'abha'} onClick={() => void createAbhaSession()}>
                      Start ABHA session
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
                      <TableHead>Patient</TableHead>
                      <TableHead>Phone</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Purpose</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Called at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {ivrCalls.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No IVR call requests.</TableCell>
                      </TableRow>
                    ) : null}
                    {ivrCalls.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.phone}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>{row.purpose ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.calledAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="providerops:write:provider">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ivr-${row.id}`}
                                  onClick={() =>
                                    void act(`/provider-ops/ivr-calls/${row.id}/status`, `ivr-${row.id}`, { status: 'CALLED' }, 'PATCH')
                                  }
                                >
                                  Mark called
                                </Button>
                              ) : null}
                              {row.status === 'CALLED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ivr-${row.id}`}
                                  onClick={() =>
                                    void act(`/provider-ops/ivr-calls/${row.id}/status`, `ivr-${row.id}`, { status: 'COMPLETED' }, 'PATCH')
                                  }
                                >
                                  Complete
                                </Button>
                              ) : null}
                              {['QUEUED', 'CALLED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `ivr-${row.id}`}
                                  onClick={() =>
                                    void act(`/provider-ops/ivr-calls/${row.id}/status`, `ivr-${row.id}`, { status: 'FAILED' }, 'PATCH')
                                  }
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

              <Can anyOf="providerops:write:provider">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue IVR call</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input
                      label="IVR patient ID"
                      value={ivrForm.patientId}
                      onChange={(e) => setIvrForm({ ...ivrForm, patientId: e.target.value })}
                    />
                    <Input label="IVR phone" value={ivrForm.phone} onChange={(e) => setIvrForm({ ...ivrForm, phone: e.target.value })} />
                    <Input
                      label="IVR language"
                      value={ivrForm.languageCode}
                      onChange={(e) => setIvrForm({ ...ivrForm, languageCode: e.target.value })}
                    />
                    <Input
                      label="IVR purpose"
                      value={ivrForm.purpose}
                      onChange={(e) => setIvrForm({ ...ivrForm, purpose: e.target.value })}
                    />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'ivr' || !ivrForm.phone.trim()} onClick={() => void createIvrCall()}>
                      Queue IVR call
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
