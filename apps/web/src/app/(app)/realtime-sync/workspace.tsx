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

const PRESENCE_STATUSES = ['ONLINE', 'AWAY', 'OFFLINE'];
const EVENT_STATUSES = ['DELIVERED', 'FAILED'];

interface WsToken {
  id: string;
  userId: string | null;
  tokenRef: string;
  expiresAt: string;
  status: string;
}

interface WsSubscription {
  id: string;
  userId: string | null;
  topic: string;
  filterJson: string | null;
  status: string;
}

interface WsSession {
  id: string;
  userId: string | null;
  connectionRef: string;
  status: string;
  connectedAt: string | null;
  disconnectedAt: string | null;
}

interface WsPresence {
  id: string;
  userId: string | null;
  status: string;
  lastSeenAt: string | null;
}

interface Replay {
  id: string;
  userId: string | null;
  topic: string;
  fromCursor: string | null;
  status: string;
  requestedAt: string | null;
  completedAt: string | null;
}

interface ReplayEvent {
  id: string;
  replayId: string | null;
  eventType: string;
  payload: string | null;
  status: string;
  deliveredAt: string | null;
}

interface DlqEntry {
  id: string;
  topic: string;
  payload: string | null;
  error: string | null;
  status: string;
  retriedAt: string | null;
}

interface Summary {
  activeTokens: number;
  activeSubscriptions: number;
  connectedSessions: number;
  onlinePresence: number;
  queuedReplays: number;
  deliveredEvents: number;
  openDlq: number;
}

const emptyTokenForm = { tokenRef: '', userId: '', expiresAt: '' };
const emptySubscriptionForm = { topic: '', userId: '', filterJson: '' };
const emptySessionForm = { connectionRef: '', userId: '' };
const emptyPresenceForm = { userId: '', status: 'ONLINE' };
const emptyReplayForm = { topic: '', fromCursor: '', userId: '' };
const emptyReplayEventForm = { replayId: '', eventType: '', payload: '', status: 'DELIVERED' };
const emptyDlqForm = { topic: '', payload: '', error: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'CONNECTED', 'ONLINE', 'COMPLETED', 'DELIVERED', 'RESOLVED'].includes(upper)) return 'success';
  if (['REVOKED', 'EXPIRED', 'FAILED'].includes(upper)) return 'critical';
  if (['OPEN', 'QUEUED', 'AWAY', 'PAUSED'].includes(upper)) return 'warning';
  if (['RUNNING', 'RETRIED'].includes(upper)) return 'information';
  return 'neutral';
}

export function RealtimeSyncWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('tokens');
  const [tokens, setTokens] = useState<WsToken[]>([]);
  const [subscriptions, setSubscriptions] = useState<WsSubscription[]>([]);
  const [sessions, setSessions] = useState<WsSession[]>([]);
  const [presence, setPresence] = useState<WsPresence[]>([]);
  const [replays, setReplays] = useState<Replay[]>([]);
  const [replayEvents, setReplayEvents] = useState<ReplayEvent[]>([]);
  const [dlq, setDlq] = useState<DlqEntry[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [tokenForm, setTokenForm] = useState(emptyTokenForm);
  const [subscriptionForm, setSubscriptionForm] = useState(emptySubscriptionForm);
  const [sessionForm, setSessionForm] = useState(emptySessionForm);
  const [presenceForm, setPresenceForm] = useState(emptyPresenceForm);
  const [replayForm, setReplayForm] = useState(emptyReplayForm);
  const [replayEventForm, setReplayEventForm] = useState(emptyReplayEventForm);
  const [dlqForm, setDlqForm] = useState(emptyDlqForm);

  const load = useCallback(async () => {
    try {
      const [tk, sb, ss, pr, rp, re, dq, sum] = await Promise.all([
        apiFetch<WsToken[]>('/realtime-sync/ws-tokens').catch(() => [] as WsToken[]),
        apiFetch<WsSubscription[]>('/realtime-sync/subscriptions').catch(() => [] as WsSubscription[]),
        apiFetch<WsSession[]>('/realtime-sync/sessions').catch(() => [] as WsSession[]),
        apiFetch<WsPresence[]>('/realtime-sync/presence').catch(() => [] as WsPresence[]),
        apiFetch<Replay[]>('/realtime-sync/replays').catch(() => [] as Replay[]),
        apiFetch<ReplayEvent[]>('/realtime-sync/replay-events').catch(() => [] as ReplayEvent[]),
        apiFetch<DlqEntry[]>('/realtime-sync/dlq').catch(() => [] as DlqEntry[]),
        apiFetch<Summary>('/realtime-sync/summary').catch(() => null),
      ]);
      setTokens(Array.isArray(tk) ? tk : []);
      setSubscriptions(Array.isArray(sb) ? sb : []);
      setSessions(Array.isArray(ss) ? ss : []);
      setPresence(Array.isArray(pr) ? pr : []);
      setReplays(Array.isArray(rp) ? rp : []);
      setReplayEvents(Array.isArray(re) ? re : []);
      setDlq(Array.isArray(dq) ? dq : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load realtime sync workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['realtimesync'], load);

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

  async function createToken() {
    const ok = await act('/realtime-sync/ws-tokens', 'token', {
      tokenRef: tokenForm.tokenRef,
      userId: tokenForm.userId || null,
      expiresAt: tokenForm.expiresAt ? new Date(tokenForm.expiresAt).toISOString() : null,
    });
    if (ok) {
      setTokenForm(emptyTokenForm);
      setNotice('WS token issued.');
    }
  }

  async function createSubscription() {
    const ok = await act('/realtime-sync/subscriptions', 'subscription', {
      topic: subscriptionForm.topic,
      userId: subscriptionForm.userId || null,
      filterJson: subscriptionForm.filterJson || null,
    });
    if (ok) {
      setSubscriptionForm(emptySubscriptionForm);
      setNotice('Subscription created.');
    }
  }

  async function createSession() {
    const ok = await act('/realtime-sync/sessions', 'session', {
      connectionRef: sessionForm.connectionRef,
      userId: sessionForm.userId || null,
    });
    if (ok) {
      setSessionForm(emptySessionForm);
      setNotice('Session registered.');
    }
  }

  async function createPresence() {
    const ok = await act('/realtime-sync/presence', 'presence', {
      userId: presenceForm.userId || null,
      status: presenceForm.status,
    });
    if (ok) {
      setPresenceForm(emptyPresenceForm);
      setNotice('Presence recorded.');
    }
  }

  async function createReplay() {
    const ok = await act('/realtime-sync/replays', 'replay', {
      topic: replayForm.topic,
      fromCursor: replayForm.fromCursor || null,
      userId: replayForm.userId || null,
    });
    if (ok) {
      setReplayForm(emptyReplayForm);
      setNotice('Replay requested.');
    }
  }

  async function createReplayEvent() {
    const ok = await act('/realtime-sync/replay-events', 'replayEvent', {
      replayId: replayEventForm.replayId || null,
      eventType: replayEventForm.eventType,
      payload: replayEventForm.payload || null,
      status: replayEventForm.status,
    });
    if (ok) {
      setReplayEventForm(emptyReplayEventForm);
      setNotice('Replay event recorded.');
    }
  }

  async function createDlq() {
    const ok = await act('/realtime-sync/dlq', 'dlq', {
      topic: dlqForm.topic,
      payload: dlqForm.payload || null,
      error: dlqForm.error || null,
    });
    if (ok) {
      setDlqForm(emptyDlqForm);
      setNotice('DLQ entry recorded.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active tokens', value: String(summary.activeTokens ?? 0) },
        { label: 'Active subscriptions', value: String(summary.activeSubscriptions ?? 0) },
        { label: 'Connected sessions', value: String(summary.connectedSessions ?? 0) },
        { label: 'Online presence', value: String(summary.onlinePresence ?? 0) },
        { label: 'Queued replays', value: String(summary.queuedReplays ?? 0) },
        { label: 'Delivered events', value: String(summary.deliveredEvents ?? 0) },
        { label: 'Open DLQ', value: String(summary.openDlq ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Realtime Sync - Auth, Replay & Presence')}
        description="Authenticated WebSocket tokens, topic subscriptions, sessions, presence, replay requests/events and dead-letter queue."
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
            <TabsTrigger value="tokens">WS tokens</TabsTrigger>
            <TabsTrigger value="subscriptions">Subscriptions</TabsTrigger>
            <TabsTrigger value="sessions">Sessions</TabsTrigger>
            <TabsTrigger value="presence">Presence</TabsTrigger>
            <TabsTrigger value="replays">Replays</TabsTrigger>
            <TabsTrigger value="replay-events">Replay events</TabsTrigger>
            <TabsTrigger value="dlq">DLQ</TabsTrigger>
          </TabsList>

          <TabsContent value="tokens">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Token reference</TableHead>
                      <TableHead>User</TableHead>
                      <TableHead>Expires at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {tokens.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No WS tokens issued.</TableCell>
                      </TableRow>
                    ) : null}
                    {tokens.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.tokenRef}</TableCell>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.expiresAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="realtimesync:write:sync">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'REVOKED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `token-${row.id}`}
                                  onClick={() => void act(`/realtime-sync/ws-tokens/${row.id}/status`, `token-${row.id}`, { status: 'REVOKED' }, 'PATCH')}
                                >
                                  Revoke
                                </Button>
                              ) : null}
                              {row.status === 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `token-${row.id}`}
                                  onClick={() => void act(`/realtime-sync/ws-tokens/${row.id}/status`, `token-${row.id}`, { status: 'EXPIRED' }, 'PATCH')}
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

              <Can anyOf="realtimesync:write:sync">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Issue WS token</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Token reference" value={tokenForm.tokenRef} onChange={(e) => setTokenForm({ ...tokenForm, tokenRef: e.target.value })} />
                    <Input label="Token user ID" value={tokenForm.userId} onChange={(e) => setTokenForm({ ...tokenForm, userId: e.target.value })} />
                    <Input
                      label="Token expires at"
                      type="datetime-local"
                      value={tokenForm.expiresAt}
                      onChange={(e) => setTokenForm({ ...tokenForm, expiresAt: e.target.value })}
                    />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'token' || !tokenForm.tokenRef.trim()} onClick={() => void createToken()}>
                      Issue token
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="subscriptions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Topic</TableHead>
                      <TableHead>User</TableHead>
                      <TableHead>Filter</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {subscriptions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No subscriptions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {subscriptions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.topic}</TableCell>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.filterJson ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="realtimesync:write:sync">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `sub-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/realtime-sync/subscriptions/${row.id}/status`,
                                  `sub-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'PAUSED' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Pause' : 'Resume'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="realtimesync:write:sync">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New subscription</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Subscription topic" value={subscriptionForm.topic} onChange={(e) => setSubscriptionForm({ ...subscriptionForm, topic: e.target.value })} />
                    <Input label="Subscription user ID" value={subscriptionForm.userId} onChange={(e) => setSubscriptionForm({ ...subscriptionForm, userId: e.target.value })} />
                    <Input label="Subscription filter JSON" value={subscriptionForm.filterJson} onChange={(e) => setSubscriptionForm({ ...subscriptionForm, filterJson: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'subscription' || !subscriptionForm.topic.trim()} onClick={() => void createSubscription()}>
                      Create subscription
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="sessions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Connection</TableHead>
                      <TableHead>User</TableHead>
                      <TableHead>Connected at</TableHead>
                      <TableHead>Disconnected at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {sessions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No sessions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {sessions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.connectionRef}</TableCell>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.connectedAt ?? '-'}</TableCell>
                        <TableCell>{row.disconnectedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="realtimesync:write:sync">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `session-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/realtime-sync/sessions/${row.id}/status`,
                                  `session-${row.id}`,
                                  { status: row.status === 'CONNECTED' ? 'DISCONNECTED' : 'CONNECTED' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'CONNECTED' ? 'Disconnect' : 'Reconnect'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="realtimesync:write:sync">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Register session</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Connection reference" value={sessionForm.connectionRef} onChange={(e) => setSessionForm({ ...sessionForm, connectionRef: e.target.value })} />
                    <Input label="Session user ID" value={sessionForm.userId} onChange={(e) => setSessionForm({ ...sessionForm, userId: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'session' || !sessionForm.connectionRef.trim()} onClick={() => void createSession()}>
                      Register session
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="presence">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>User</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Last seen</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {presence.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No presence records.</TableCell>
                      </TableRow>
                    ) : null}
                    {presence.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.lastSeenAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="realtimesync:write:sync">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'AWAY' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `presence-${row.id}`}
                                  onClick={() => void act(`/realtime-sync/presence/${row.id}/status`, `presence-${row.id}`, { status: 'AWAY' }, 'PATCH')}
                                >
                                  Set away
                                </Button>
                              ) : null}
                              {row.status !== 'OFFLINE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `presence-${row.id}`}
                                  onClick={() => void act(`/realtime-sync/presence/${row.id}/status`, `presence-${row.id}`, { status: 'OFFLINE' }, 'PATCH')}
                                >
                                  Set offline
                                </Button>
                              ) : null}
                              {row.status !== 'ONLINE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `presence-${row.id}`}
                                  onClick={() => void act(`/realtime-sync/presence/${row.id}/status`, `presence-${row.id}`, { status: 'ONLINE' }, 'PATCH')}
                                >
                                  Set online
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

              <Can anyOf="realtimesync:write:sync">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record presence</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Presence user ID" value={presenceForm.userId} onChange={(e) => setPresenceForm({ ...presenceForm, userId: e.target.value })} />
                    <Select label="Presence status" value={presenceForm.status} onChange={(e) => setPresenceForm({ ...presenceForm, status: e.target.value })}>
                      {PRESENCE_STATUSES.map((s) => (
                        <option key={s} value={s}>
                          {s}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'presence'} onClick={() => void createPresence()}>
                      Save presence
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="replays">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Topic</TableHead>
                      <TableHead>From cursor</TableHead>
                      <TableHead>Requested at</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {replays.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No replay requests.</TableCell>
                      </TableRow>
                    ) : null}
                    {replays.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.topic}</TableCell>
                        <TableCell>{row.fromCursor ?? '-'}</TableCell>
                        <TableCell>{row.requestedAt ?? '-'}</TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="realtimesync:manage:replay">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `replay-${row.id}`}
                                  onClick={() => void act(`/realtime-sync/replays/${row.id}/status`, `replay-${row.id}`, { status: 'RUNNING' }, 'PATCH')}
                                >
                                  Start
                                </Button>
                              ) : null}
                              {['QUEUED', 'RUNNING'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `replay-${row.id}`}
                                    onClick={() => void act(`/realtime-sync/replays/${row.id}/status`, `replay-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `replay-${row.id}`}
                                    onClick={() => void act(`/realtime-sync/replays/${row.id}/status`, `replay-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                  >
                                    Fail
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

              <Can anyOf="realtimesync:manage:replay">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Request replay</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Replay topic" value={replayForm.topic} onChange={(e) => setReplayForm({ ...replayForm, topic: e.target.value })} />
                    <Input label="Replay from cursor" value={replayForm.fromCursor} onChange={(e) => setReplayForm({ ...replayForm, fromCursor: e.target.value })} />
                    <Input label="Replay user ID" value={replayForm.userId} onChange={(e) => setReplayForm({ ...replayForm, userId: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'replay' || !replayForm.topic.trim()} onClick={() => void createReplay()}>
                      Request replay
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="replay-events">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Event type</TableHead>
                      <TableHead>Replay</TableHead>
                      <TableHead>Payload</TableHead>
                      <TableHead>Delivered at</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {replayEvents.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No replay events.</TableCell>
                      </TableRow>
                    ) : null}
                    {replayEvents.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.eventType}</TableCell>
                        <TableCell>{row.replayId ? row.replayId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.payload ?? '-'}</TableCell>
                        <TableCell>{row.deliveredAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="realtimesync:manage:replay">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record replay event</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Replay event replay ID" value={replayEventForm.replayId} onChange={(e) => setReplayEventForm({ ...replayEventForm, replayId: e.target.value })} />
                    <Input label="Replay event type" value={replayEventForm.eventType} onChange={(e) => setReplayEventForm({ ...replayEventForm, eventType: e.target.value })} />
                    <Select
                      label="Replay event status"
                      value={replayEventForm.status}
                      onChange={(e) => setReplayEventForm({ ...replayEventForm, status: e.target.value })}
                    >
                      {EVENT_STATUSES.map((s) => (
                        <option key={s} value={s}>
                          {s}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Textarea
                      aria-label="Replay event payload"
                      rows={2}
                      value={replayEventForm.payload}
                      onChange={(e) => setReplayEventForm({ ...replayEventForm, payload: e.target.value })}
                    />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'replayEvent' || !replayEventForm.eventType.trim()} onClick={() => void createReplayEvent()}>
                      Record replay event
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="dlq">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Topic</TableHead>
                      <TableHead>Error</TableHead>
                      <TableHead>Retried at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {dlq.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No DLQ entries.</TableCell>
                      </TableRow>
                    ) : null}
                    {dlq.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.topic}</TableCell>
                        <TableCell>{row.error ?? '-'}</TableCell>
                        <TableCell>{row.retriedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="realtimesync:write:sync">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `dlq-${row.id}`}
                                  onClick={() => void act(`/realtime-sync/dlq/${row.id}/status`, `dlq-${row.id}`, { status: 'RETRIED' }, 'PATCH')}
                                >
                                  Retry
                                </Button>
                              ) : null}
                              {row.status !== 'RESOLVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `dlq-${row.id}`}
                                  onClick={() => void act(`/realtime-sync/dlq/${row.id}/status`, `dlq-${row.id}`, { status: 'RESOLVED' }, 'PATCH')}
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

              <Can anyOf="realtimesync:write:sync">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add DLQ entry</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="DLQ topic" value={dlqForm.topic} onChange={(e) => setDlqForm({ ...dlqForm, topic: e.target.value })} />
                    <Input label="DLQ error" value={dlqForm.error} onChange={(e) => setDlqForm({ ...dlqForm, error: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Textarea aria-label="DLQ payload" rows={2} value={dlqForm.payload} onChange={(e) => setDlqForm({ ...dlqForm, payload: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'dlq' || !dlqForm.topic.trim()} onClick={() => void createDlq()}>
                      Add DLQ entry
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
