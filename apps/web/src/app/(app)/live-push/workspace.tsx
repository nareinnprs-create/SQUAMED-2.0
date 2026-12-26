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
import { useLivePush } from '@/lib/use-live-push';

const ALERT_SEVERITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];

interface PushTopic {
  id: string;
  topicCode: string;
  name: string;
  description: string | null;
  status: string;
}

interface PushSubscription {
  id: string;
  userId: string | null;
  topicCode: string;
  filterJson: string | null;
  status: string;
}

interface PushDelivery {
  id: string;
  topicCode: string;
  eventId: string | null;
  payload: string | null;
  status: string;
  deliveredAt: string | null;
  acknowledgedAt: string | null;
}

interface PushCursor {
  id: string;
  userId: string | null;
  topicCode: string;
  cursorRef: string | null;
  lastEventAt: string | null;
  status: string;
}

interface ReconnectSession {
  id: string;
  userId: string | null;
  connectionRef: string | null;
  status: string;
  connectedAt: string | null;
  disconnectedAt: string | null;
}

interface PushAlertRule {
  id: string;
  ruleCode: string;
  topicCode: string;
  conditionSummary: string | null;
  severity: string;
  status: string;
}

interface Summary {
  activeTopics: number;
  activeSubscriptions: number;
  queuedDeliveries: number;
  acknowledgedDeliveries: number;
  activeCursors: number;
  connectedSessions: number;
  activeAlertRules: number;
}

const emptyTopicForm = { topicCode: '', name: '', description: '' };
const emptySubscriptionForm = { userId: '', topicCode: '', filterJson: '' };
const emptyDeliveryForm = { topicCode: '', eventId: '', payload: '' };
const emptyCursorForm = { userId: '', topicCode: '', cursorRef: '' };
const emptyReconnectForm = { userId: '', connectionRef: '' };
const emptyAlertRuleForm = { ruleCode: '', topicCode: '', conditionSummary: '', severity: 'MEDIUM' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'DELIVERED', 'ACKNOWLEDGED', 'CONNECTED', 'RECONNECTED'].includes(upper)) return 'success';
  if (['FAILED', 'EXPIRED', 'INACTIVE', 'DISCONNECTED'].includes(upper)) return 'critical';
  if (['QUEUED', 'PAUSED'].includes(upper)) return 'warning';
  return 'neutral';
}

export function LivePushWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('topics');
  const [topics, setTopics] = useState<PushTopic[]>([]);
  const [subscriptions, setSubscriptions] = useState<PushSubscription[]>([]);
  const [deliveries, setDeliveries] = useState<PushDelivery[]>([]);
  const [cursors, setCursors] = useState<PushCursor[]>([]);
  const [sessions, setSessions] = useState<ReconnectSession[]>([]);
  const [alertRules, setAlertRules] = useState<PushAlertRule[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [topicForm, setTopicForm] = useState(emptyTopicForm);
  const [subscriptionForm, setSubscriptionForm] = useState(emptySubscriptionForm);
  const [deliveryForm, setDeliveryForm] = useState(emptyDeliveryForm);
  const [cursorForm, setCursorForm] = useState(emptyCursorForm);
  const [reconnectForm, setReconnectForm] = useState(emptyReconnectForm);
  const [alertRuleForm, setAlertRuleForm] = useState(emptyAlertRuleForm);

  const load = useCallback(async () => {
    try {
      const [tp, sub, del, cur, ses, rules, sum] = await Promise.all([
        apiFetch<PushTopic[]>('/live-push/topics').catch(() => [] as PushTopic[]),
        apiFetch<PushSubscription[]>('/live-push/subscriptions').catch(() => [] as PushSubscription[]),
        apiFetch<PushDelivery[]>('/live-push/deliveries').catch(() => [] as PushDelivery[]),
        apiFetch<PushCursor[]>('/live-push/cursors').catch(() => [] as PushCursor[]),
        apiFetch<ReconnectSession[]>('/live-push/reconnect-sessions').catch(() => [] as ReconnectSession[]),
        apiFetch<PushAlertRule[]>('/live-push/alert-rules').catch(() => [] as PushAlertRule[]),
        apiFetch<Summary>('/live-push/summary').catch(() => null),
      ]);
      setTopics(Array.isArray(tp) ? tp : []);
      setSubscriptions(Array.isArray(sub) ? sub : []);
      setDeliveries(Array.isArray(del) ? del : []);
      setCursors(Array.isArray(cur) ? cur : []);
      setSessions(Array.isArray(ses) ? ses : []);
      setAlertRules(Array.isArray(rules) ? rules : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load live push workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['livepush'], load);

  const live = useLivePush({
    apiFetch,
    topics: topics.filter((row) => row.status === 'ACTIVE').map((row) => row.topicCode),
  });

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

  async function createTopic() {
    const ok = await act('/live-push/topics', 'topic', {
      topicCode: topicForm.topicCode,
      name: topicForm.name,
      description: topicForm.description || null,
    });
    if (ok) {
      setTopicForm(emptyTopicForm);
      setNotice('Topic created.');
    }
  }

  async function createSubscription() {
    const ok = await act('/live-push/subscriptions', 'subscription', {
      userId: subscriptionForm.userId || null,
      topicCode: subscriptionForm.topicCode,
      filterJson: subscriptionForm.filterJson || null,
    });
    if (ok) {
      setSubscriptionForm(emptySubscriptionForm);
      setNotice('Subscription created.');
    }
  }

  async function createDelivery() {
    const ok = await act('/live-push/deliveries', 'delivery', {
      topicCode: deliveryForm.topicCode,
      eventId: deliveryForm.eventId || null,
      payload: deliveryForm.payload || null,
    });
    if (ok) {
      setDeliveryForm(emptyDeliveryForm);
      setNotice('Delivery queued.');
    }
  }

  async function createCursor() {
    const ok = await act('/live-push/cursors', 'cursor', {
      userId: cursorForm.userId || null,
      topicCode: cursorForm.topicCode,
      cursorRef: cursorForm.cursorRef || null,
    });
    if (ok) {
      setCursorForm(emptyCursorForm);
      setNotice('Cursor created.');
    }
  }

  async function createReconnectSession() {
    const ok = await act('/live-push/reconnect-sessions', 'reconnect', {
      userId: reconnectForm.userId || null,
      connectionRef: reconnectForm.connectionRef || null,
    });
    if (ok) {
      setReconnectForm(emptyReconnectForm);
      setNotice('Reconnect session created.');
    }
  }

  async function createAlertRule() {
    const ok = await act('/live-push/alert-rules', 'alert-rule', {
      ruleCode: alertRuleForm.ruleCode,
      topicCode: alertRuleForm.topicCode,
      conditionSummary: alertRuleForm.conditionSummary || null,
      severity: alertRuleForm.severity,
    });
    if (ok) {
      setAlertRuleForm(emptyAlertRuleForm);
      setNotice('Alert rule created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active topics', value: String(summary.activeTopics ?? 0) },
        { label: 'Active subscriptions', value: String(summary.activeSubscriptions ?? 0) },
        { label: 'Queued deliveries', value: String(summary.queuedDeliveries ?? 0) },
        { label: 'Acknowledged deliveries', value: String(summary.acknowledgedDeliveries ?? 0) },
        { label: 'Active cursors', value: String(summary.activeCursors ?? 0) },
        { label: 'Connected sessions', value: String(summary.connectedSessions ?? 0) },
        { label: 'Active alert rules', value: String(summary.activeAlertRules ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Live Push & Realtime Subscriptions')}
        description="WebSocket topics, subscriptions, delivery acknowledgement, cursor backfill, reconnect sessions and alert rules."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      <div style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 10 }}>
        <Badge variant={live.status === 'connected' ? 'success' : live.status === 'unavailable' ? 'neutral' : 'warning'}>
          {live.status}
        </Badge>
        {live.lastEventAt ? <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Last event {live.lastEventAt}</span> : null}
      </div>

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
            <TabsTrigger value="topics">Topics</TabsTrigger>
            <TabsTrigger value="subscriptions">Subscriptions</TabsTrigger>
            <TabsTrigger value="deliveries">Deliveries</TabsTrigger>
            <TabsTrigger value="cursors">Cursors</TabsTrigger>
            <TabsTrigger value="reconnect-sessions">Reconnect sessions</TabsTrigger>
            <TabsTrigger value="alert-rules">Alert rules</TabsTrigger>
          </TabsList>

          <TabsContent value="topics">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Topic code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Description</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {topics.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No push topics recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {topics.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.topicCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.description ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="livepush:manage:topic">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `topic-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/live-push/topics/${row.id}/status`,
                                  `topic-${row.id}`,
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

              <Can anyOf="livepush:manage:topic">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create topic</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Topic code" value={topicForm.topicCode} onChange={(e) => setTopicForm({ ...topicForm, topicCode: e.target.value })} />
                      <Input label="Topic name" value={topicForm.name} onChange={(e) => setTopicForm({ ...topicForm, name: e.target.value })} />
                      <Input label="Topic description" value={topicForm.description} onChange={(e) => setTopicForm({ ...topicForm, description: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'topic' || !topicForm.topicCode.trim() || !topicForm.name.trim()} onClick={() => void createTopic()}>
                        Create topic
                      </Button>
                    </div>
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
                      <TableHead>User</TableHead>
                      <TableHead>Topic</TableHead>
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
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.topicCode}</TableCell>
                        <TableCell>{row.filterJson ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="livepush:write:push">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `subscription-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/live-push/subscriptions/${row.id}/status`,
                                  `subscription-${row.id}`,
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

              <Can anyOf="livepush:write:push">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create subscription</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Subscription user ID" value={subscriptionForm.userId} onChange={(e) => setSubscriptionForm({ ...subscriptionForm, userId: e.target.value })} />
                      <Input label="Subscription topic code" value={subscriptionForm.topicCode} onChange={(e) => setSubscriptionForm({ ...subscriptionForm, topicCode: e.target.value })} />
                      <Input label="Subscription filter JSON" value={subscriptionForm.filterJson} onChange={(e) => setSubscriptionForm({ ...subscriptionForm, filterJson: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'subscription' || !subscriptionForm.topicCode.trim()} onClick={() => void createSubscription()}>
                        Create subscription
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="deliveries">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Topic</TableHead>
                      <TableHead>Event</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Delivered at</TableHead>
                      <TableHead>Acknowledged at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {deliveries.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No deliveries recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {deliveries.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.topicCode}</TableCell>
                        <TableCell>{row.eventId ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.deliveredAt ?? '-'}</TableCell>
                        <TableCell>{row.acknowledgedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="livepush:write:push">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `delivery-${row.id}`}
                                  onClick={() => void act(`/live-push/deliveries/${row.id}/status`, `delivery-${row.id}`, { status: 'DELIVERED' }, 'PATCH')}
                                >
                                  Mark delivered
                                </Button>
                              ) : null}
                              {['QUEUED', 'DELIVERED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `delivery-${row.id}`}
                                  onClick={() => void act(`/live-push/deliveries/${row.id}/status`, `delivery-${row.id}`, { status: 'ACKNOWLEDGED' }, 'PATCH')}
                                >
                                  Acknowledge
                                </Button>
                              ) : null}
                              {['QUEUED', 'DELIVERED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `delivery-${row.id}`}
                                  onClick={() => void act(`/live-push/deliveries/${row.id}/status`, `delivery-${row.id}`, { status: 'FAILED' }, 'PATCH')}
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

              <Can anyOf="livepush:write:push">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue delivery</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Delivery topic code" value={deliveryForm.topicCode} onChange={(e) => setDeliveryForm({ ...deliveryForm, topicCode: e.target.value })} />
                      <Input label="Delivery event ID" value={deliveryForm.eventId} onChange={(e) => setDeliveryForm({ ...deliveryForm, eventId: e.target.value })} />
                    </div>
                    <Textarea aria-label="Delivery payload" rows={2} value={deliveryForm.payload} onChange={(e) => setDeliveryForm({ ...deliveryForm, payload: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'delivery' || !deliveryForm.topicCode.trim()} onClick={() => void createDelivery()}>
                        Create delivery
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="cursors">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>User</TableHead>
                      <TableHead>Topic</TableHead>
                      <TableHead>Cursor ref</TableHead>
                      <TableHead>Last event at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {cursors.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No cursors recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {cursors.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.topicCode}</TableCell>
                        <TableCell>{row.cursorRef ?? '-'}</TableCell>
                        <TableCell>{row.lastEventAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="livepush:write:push">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `cursor-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/live-push/cursors/${row.id}/status`,
                                  `cursor-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'EXPIRED' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Expire' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="livepush:write:push">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create cursor</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Cursor user ID" value={cursorForm.userId} onChange={(e) => setCursorForm({ ...cursorForm, userId: e.target.value })} />
                      <Input label="Cursor topic code" value={cursorForm.topicCode} onChange={(e) => setCursorForm({ ...cursorForm, topicCode: e.target.value })} />
                      <Input label="Cursor reference" value={cursorForm.cursorRef} onChange={(e) => setCursorForm({ ...cursorForm, cursorRef: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'cursor' || !cursorForm.topicCode.trim()} onClick={() => void createCursor()}>
                        Create cursor
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="reconnect-sessions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>User</TableHead>
                      <TableHead>Connection ref</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Connected at</TableHead>
                      <TableHead>Disconnected at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {sessions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No reconnect sessions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {sessions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.connectionRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.connectedAt ?? '-'}</TableCell>
                        <TableCell>{row.disconnectedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="livepush:write:push">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'DISCONNECTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `reconnect-${row.id}`}
                                  onClick={() => void act(`/live-push/reconnect-sessions/${row.id}/status`, `reconnect-${row.id}`, { status: 'DISCONNECTED' }, 'PATCH')}
                                >
                                  Disconnect
                                </Button>
                              ) : null}
                              {row.status === 'DISCONNECTED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `reconnect-${row.id}`}
                                  onClick={() => void act(`/live-push/reconnect-sessions/${row.id}/status`, `reconnect-${row.id}`, { status: 'RECONNECTED' }, 'PATCH')}
                                >
                                  Reconnect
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

              <Can anyOf="livepush:write:push">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create reconnect session</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Reconnect user ID" value={reconnectForm.userId} onChange={(e) => setReconnectForm({ ...reconnectForm, userId: e.target.value })} />
                      <Input label="Connection reference" value={reconnectForm.connectionRef} onChange={(e) => setReconnectForm({ ...reconnectForm, connectionRef: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'reconnect'} onClick={() => void createReconnectSession()}>
                        Create reconnect session
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="alert-rules">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Rule code</TableHead>
                      <TableHead>Topic</TableHead>
                      <TableHead>Condition</TableHead>
                      <TableHead>Severity</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {alertRules.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No alert rules recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {alertRules.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.ruleCode}</TableCell>
                        <TableCell>{row.topicCode}</TableCell>
                        <TableCell>{row.conditionSummary ?? '-'}</TableCell>
                        <TableCell>{row.severity}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="livepush:write:push">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `alert-rule-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/live-push/alert-rules/${row.id}/status`,
                                  `alert-rule-${row.id}`,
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

              <Can anyOf="livepush:write:push">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create alert rule</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Alert rule code" value={alertRuleForm.ruleCode} onChange={(e) => setAlertRuleForm({ ...alertRuleForm, ruleCode: e.target.value })} />
                      <Input label="Alert rule topic code" value={alertRuleForm.topicCode} onChange={(e) => setAlertRuleForm({ ...alertRuleForm, topicCode: e.target.value })} />
                      <Select label="Alert severity" value={alertRuleForm.severity} onChange={(e) => setAlertRuleForm({ ...alertRuleForm, severity: e.target.value })}>
                        {ALERT_SEVERITIES.map((severity) => (
                          <option key={severity} value={severity}>
                            {severity}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Input label="Alert condition summary" value={alertRuleForm.conditionSummary} onChange={(e) => setAlertRuleForm({ ...alertRuleForm, conditionSummary: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'alert-rule' || !alertRuleForm.ruleCode.trim() || !alertRuleForm.topicCode.trim()}
                        onClick={() => void createAlertRule()}
                      >
                        Create alert rule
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
