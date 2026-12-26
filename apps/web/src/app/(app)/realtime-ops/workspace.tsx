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

const BOARD_TYPES = ['BED', 'ED', 'OT', 'QUEUE', 'PHARMACY', 'ICU'];
const ITEM_PRIORITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
const ALERT_SEVERITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];

interface Board {
  id: string;
  boardCode: string;
  boardName: string;
  boardType: string;
  status: string;
}

interface BoardColumn {
  id: string;
  boardId: string | null;
  columnKey: string;
  title: string;
  position: number;
  status: string;
}

interface BoardItem {
  id: string;
  boardId: string | null;
  columnKey: string;
  patientId: string | null;
  referenceRef: string | null;
  title: string;
  subtitle: string | null;
  priority: string;
  status: string;
  updatedAt: string | null;
}

interface Alert {
  id: string;
  boardCode: string | null;
  alertType: string;
  severity: string;
  message: string | null;
  status: string;
  acknowledgedBy: string | null;
  acknowledgedAt: string | null;
}

interface Escalation {
  id: string;
  alertId: string | null;
  escalateToRole: string | null;
  escalateToUser: string | null;
  level: number;
  status: string;
  escalatedAt: string | null;
}

interface Presence {
  id: string;
  userId: string | null;
  moduleCode: string | null;
  status: string;
  lastSeenAt: string | null;
}

interface Subscription {
  id: string;
  userId: string | null;
  topic: string;
  status: string;
}

interface EventLog {
  id: string;
  topic: string;
  payload: string | null;
  status: string;
  publishedAt: string | null;
}

interface Summary {
  activeBoards: number;
  activeColumns: number;
  activeItems: number;
  openAlerts: number;
  pendingEscalations: number;
  onlinePresence: number;
  activeSubscriptions: number;
  publishedEvents: number;
}

const emptyBoardForm = { boardCode: '', boardName: '', boardType: 'BED' };
const emptyColumnForm = { boardId: '', columnKey: '', title: '', position: '0' };
const emptyItemForm = { boardId: '', columnKey: '', patientId: '', referenceRef: '', title: '', subtitle: '', priority: 'MEDIUM' };
const emptyAlertForm = { boardCode: '', alertType: '', severity: 'HIGH', message: '' };
const emptyEscalationForm = { alertId: '', escalateToRole: '', level: '1' };
const emptyPresenceForm = { userId: '', moduleCode: '' };
const emptySubscriptionForm = { userId: '', topic: '' };
const emptyEventForm = { topic: '', payload: '', status: 'PUBLISHED' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'ONLINE', 'PUBLISHED', 'ACKNOWLEDGED', 'SENT'].includes(upper)) return 'success';
  if (['INACTIVE', 'ARCHIVED', 'OFFLINE', 'FAILED', 'CLOSED'].includes(upper)) return 'critical';
  if (['OPEN', 'PENDING', 'AWAY', 'PAUSED'].includes(upper)) return 'warning';
  if (['ESCALATED'].includes(upper)) return 'information';
  return 'neutral';
}

export function RealtimeOpsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('boards');
  const [boards, setBoards] = useState<Board[]>([]);
  const [columns, setColumns] = useState<BoardColumn[]>([]);
  const [items, setItems] = useState<BoardItem[]>([]);
  const [alerts, setAlerts] = useState<Alert[]>([]);
  const [escalations, setEscalations] = useState<Escalation[]>([]);
  const [presence, setPresence] = useState<Presence[]>([]);
  const [subscriptions, setSubscriptions] = useState<Subscription[]>([]);
  const [events, setEvents] = useState<EventLog[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [boardForm, setBoardForm] = useState(emptyBoardForm);
  const [columnForm, setColumnForm] = useState(emptyColumnForm);
  const [itemForm, setItemForm] = useState(emptyItemForm);
  const [alertForm, setAlertForm] = useState(emptyAlertForm);
  const [escalationForm, setEscalationForm] = useState(emptyEscalationForm);
  const [presenceForm, setPresenceForm] = useState(emptyPresenceForm);
  const [subscriptionForm, setSubscriptionForm] = useState(emptySubscriptionForm);
  const [eventForm, setEventForm] = useState(emptyEventForm);

  const load = useCallback(async () => {
    try {
      const [bd, col, it, al, es, pr, sub, ev, sum] = await Promise.all([
        apiFetch<Board[]>('/realtime-ops/boards').catch(() => [] as Board[]),
        apiFetch<BoardColumn[]>('/realtime-ops/columns').catch(() => [] as BoardColumn[]),
        apiFetch<BoardItem[]>('/realtime-ops/items').catch(() => [] as BoardItem[]),
        apiFetch<Alert[]>('/realtime-ops/alerts').catch(() => [] as Alert[]),
        apiFetch<Escalation[]>('/realtime-ops/escalations').catch(() => [] as Escalation[]),
        apiFetch<Presence[]>('/realtime-ops/presence').catch(() => [] as Presence[]),
        apiFetch<Subscription[]>('/realtime-ops/subscriptions').catch(() => [] as Subscription[]),
        apiFetch<EventLog[]>('/realtime-ops/events').catch(() => [] as EventLog[]),
        apiFetch<Summary>('/realtime-ops/summary').catch(() => null),
      ]);
      setBoards(Array.isArray(bd) ? bd : []);
      setColumns(Array.isArray(col) ? col : []);
      setItems(Array.isArray(it) ? it : []);
      setAlerts(Array.isArray(al) ? al : []);
      setEscalations(Array.isArray(es) ? es : []);
      setPresence(Array.isArray(pr) ? pr : []);
      setSubscriptions(Array.isArray(sub) ? sub : []);
      setEvents(Array.isArray(ev) ? ev : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load realtime ops workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['realtimeops'], load);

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

  async function createBoard() {
    const ok = await act('/realtime-ops/boards', 'board', {
      boardCode: boardForm.boardCode,
      boardName: boardForm.boardName,
      boardType: boardForm.boardType,
    });
    if (ok) {
      setBoardForm(emptyBoardForm);
      setNotice('Board created.');
    }
  }

  async function createColumn() {
    const ok = await act('/realtime-ops/columns', 'column', {
      boardId: columnForm.boardId || null,
      columnKey: columnForm.columnKey,
      title: columnForm.title,
      position: Number(columnForm.position || 0),
    });
    if (ok) {
      setColumnForm(emptyColumnForm);
      setNotice('Column created.');
    }
  }

  async function createItem() {
    const ok = await act('/realtime-ops/items', 'item', {
      boardId: itemForm.boardId || null,
      columnKey: itemForm.columnKey,
      patientId: itemForm.patientId || null,
      referenceRef: itemForm.referenceRef || null,
      title: itemForm.title,
      subtitle: itemForm.subtitle || null,
      priority: itemForm.priority,
    });
    if (ok) {
      setItemForm(emptyItemForm);
      setNotice('Board item added.');
    }
  }

  async function createAlert() {
    const ok = await act('/realtime-ops/alerts', 'alert', {
      boardCode: alertForm.boardCode || null,
      alertType: alertForm.alertType,
      severity: alertForm.severity,
      message: alertForm.message || null,
    });
    if (ok) {
      setAlertForm(emptyAlertForm);
      setNotice('Alert opened.');
    }
  }

  async function createEscalation() {
    const ok = await act('/realtime-ops/escalations', 'escalation', {
      alertId: escalationForm.alertId || null,
      escalateToRole: escalationForm.escalateToRole || null,
      level: Number(escalationForm.level || 1),
    });
    if (ok) {
      setEscalationForm(emptyEscalationForm);
      setNotice('Escalation created.');
    }
  }

  async function createPresence() {
    const ok = await act('/realtime-ops/presence', 'presence', {
      userId: presenceForm.userId || null,
      moduleCode: presenceForm.moduleCode || null,
    });
    if (ok) {
      setPresenceForm(emptyPresenceForm);
      setNotice('Presence session started.');
    }
  }

  async function createSubscription() {
    const ok = await act('/realtime-ops/subscriptions', 'subscription', {
      userId: subscriptionForm.userId || null,
      topic: subscriptionForm.topic,
    });
    if (ok) {
      setSubscriptionForm(emptySubscriptionForm);
      setNotice('Subscription created.');
    }
  }

  async function createEvent() {
    const ok = await act('/realtime-ops/events', 'event', {
      topic: eventForm.topic,
      payload: eventForm.payload || null,
      status: eventForm.status,
    });
    if (ok) {
      setEventForm(emptyEventForm);
      setNotice('Event logged.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active boards', value: String(summary.activeBoards ?? 0) },
        { label: 'Active columns', value: String(summary.activeColumns ?? 0) },
        { label: 'Active items', value: String(summary.activeItems ?? 0) },
        { label: 'Open alerts', value: String(summary.openAlerts ?? 0) },
        { label: 'Pending escalations', value: String(summary.pendingEscalations ?? 0) },
        { label: 'Online presence', value: String(summary.onlinePresence ?? 0) },
        { label: 'Active subscriptions', value: String(summary.activeSubscriptions ?? 0) },
        { label: 'Published events', value: String(summary.publishedEvents ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Realtime Live Boards & Alerts')}
        description="Live operational boards, realtime alerts, escalations, presence, subscriptions and event log."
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
            <TabsTrigger value="boards">Boards</TabsTrigger>
            <TabsTrigger value="columns">Columns</TabsTrigger>
            <TabsTrigger value="items">Items</TabsTrigger>
            <TabsTrigger value="alerts">Alerts</TabsTrigger>
            <TabsTrigger value="escalations">Escalations</TabsTrigger>
            <TabsTrigger value="presence">Presence</TabsTrigger>
            <TabsTrigger value="subscriptions">Subscriptions</TabsTrigger>
            <TabsTrigger value="events">Events</TabsTrigger>
          </TabsList>

          <TabsContent value="boards">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {boards.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No live boards configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {boards.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.boardCode}</TableCell>
                        <TableCell>{row.boardName}</TableCell>
                        <TableCell>{row.boardType}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="realtimeops:write:board">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `board-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/realtime-ops/boards/${row.id}/status`,
                                  `board-${row.id}`,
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

              <Can anyOf="realtimeops:write:board">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New live board</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Board code" value={boardForm.boardCode} onChange={(e) => setBoardForm({ ...boardForm, boardCode: e.target.value })} />
                      <Input label="Board name" value={boardForm.boardName} onChange={(e) => setBoardForm({ ...boardForm, boardName: e.target.value })} />
                      <Select label="Board type" value={boardForm.boardType} onChange={(e) => setBoardForm({ ...boardForm, boardType: e.target.value })}>
                        {BOARD_TYPES.map((bt) => (
                          <option key={bt} value={bt}>
                            {bt}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'board' || !boardForm.boardCode.trim() || !boardForm.boardName.trim()}
                        onClick={() => void createBoard()}
                      >
                        Create board
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="columns">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Board</TableHead>
                      <TableHead>Key</TableHead>
                      <TableHead>Title</TableHead>
                      <TableHead>Position</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {columns.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No board columns configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {columns.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.boardId ? row.boardId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.columnKey}</TableCell>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.position}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="realtimeops:write:board">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `column-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/realtime-ops/columns/${row.id}/status`,
                                  `column-${row.id}`,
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

              <Can anyOf="realtimeops:write:board">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New board column</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Column board ID" value={columnForm.boardId} onChange={(e) => setColumnForm({ ...columnForm, boardId: e.target.value })} />
                      <Input label="Column key" value={columnForm.columnKey} onChange={(e) => setColumnForm({ ...columnForm, columnKey: e.target.value })} />
                      <Input label="Column title" value={columnForm.title} onChange={(e) => setColumnForm({ ...columnForm, title: e.target.value })} />
                      <Input label="Column position" value={columnForm.position} onChange={(e) => setColumnForm({ ...columnForm, position: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'column' || !columnForm.columnKey.trim() || !columnForm.title.trim()}
                        onClick={() => void createColumn()}
                      >
                        Create column
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="items">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Column</TableHead>
                      <TableHead>Title</TableHead>
                      <TableHead>Subtitle</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {items.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No board items.</TableCell>
                      </TableRow>
                    ) : null}
                    {items.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.columnKey}</TableCell>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.subtitle ?? '-'}</TableCell>
                        <TableCell>{row.priority}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="realtimeops:write:board">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `item-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/realtime-ops/items/${row.id}/status`,
                                  `item-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'ARCHIVED' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Archive' : 'Restore'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="realtimeops:write:board">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New board item</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Item board ID" value={itemForm.boardId} onChange={(e) => setItemForm({ ...itemForm, boardId: e.target.value })} />
                      <Input label="Item column key" value={itemForm.columnKey} onChange={(e) => setItemForm({ ...itemForm, columnKey: e.target.value })} />
                      <Input label="Item patient ID" value={itemForm.patientId} onChange={(e) => setItemForm({ ...itemForm, patientId: e.target.value })} />
                      <Input label="Item reference" value={itemForm.referenceRef} onChange={(e) => setItemForm({ ...itemForm, referenceRef: e.target.value })} />
                      <Input label="Item title" value={itemForm.title} onChange={(e) => setItemForm({ ...itemForm, title: e.target.value })} />
                      <Input label="Item subtitle" value={itemForm.subtitle} onChange={(e) => setItemForm({ ...itemForm, subtitle: e.target.value })} />
                      <Select label="Item priority" value={itemForm.priority} onChange={(e) => setItemForm({ ...itemForm, priority: e.target.value })}>
                        {ITEM_PRIORITIES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'item' || !itemForm.columnKey.trim() || !itemForm.title.trim()}
                        onClick={() => void createItem()}
                      >
                        Add item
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
                      <TableHead>Board</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Severity</TableHead>
                      <TableHead>Message</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {alerts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No alerts.</TableCell>
                      </TableRow>
                    ) : null}
                    {alerts.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.boardCode ?? '-'}</TableCell>
                        <TableCell>{row.alertType}</TableCell>
                        <TableCell>{row.severity}</TableCell>
                        <TableCell>{row.message ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="realtimeops:manage:alert">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `alert-${row.id}`}
                                    onClick={() =>
                                      void act(`/realtime-ops/alerts/${row.id}/status`, `alert-${row.id}`, { status: 'ACKNOWLEDGED' }, 'PATCH')
                                    }
                                  >
                                    Acknowledge
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `alert-${row.id}`}
                                    onClick={() =>
                                      void act(`/realtime-ops/alerts/${row.id}/status`, `alert-${row.id}`, { status: 'ESCALATED' }, 'PATCH')
                                    }
                                  >
                                    Escalate
                                  </Button>
                                </>
                              ) : null}
                              {row.status !== 'CLOSED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `alert-${row.id}`}
                                  onClick={() =>
                                    void act(`/realtime-ops/alerts/${row.id}/status`, `alert-${row.id}`, { status: 'CLOSED' }, 'PATCH')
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

              <Can anyOf="realtimeops:manage:alert">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Open alert</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Alert board code" value={alertForm.boardCode} onChange={(e) => setAlertForm({ ...alertForm, boardCode: e.target.value })} />
                      <Input label="Alert type" value={alertForm.alertType} onChange={(e) => setAlertForm({ ...alertForm, alertType: e.target.value })} />
                      <Select label="Alert severity" value={alertForm.severity} onChange={(e) => setAlertForm({ ...alertForm, severity: e.target.value })}>
                        {ALERT_SEVERITIES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Textarea
                      aria-label="Alert message"
                      rows={2}
                      value={alertForm.message}
                      onChange={(e) => setAlertForm({ ...alertForm, message: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'alert' || !alertForm.alertType.trim()} onClick={() => void createAlert()}>
                        Open alert
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="escalations">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Alert</TableHead>
                      <TableHead>Role</TableHead>
                      <TableHead>Level</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Escalated at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {escalations.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No escalations.</TableCell>
                      </TableRow>
                    ) : null}
                    {escalations.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.alertId ? row.alertId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.escalateToRole ?? '-'}</TableCell>
                        <TableCell>{row.level}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.escalatedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="realtimeops:manage:alert">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `esc-${row.id}`}
                                  onClick={() =>
                                    void act(`/realtime-ops/escalations/${row.id}/status`, `esc-${row.id}`, { status: 'SENT' }, 'PATCH')
                                  }
                                >
                                  Send
                                </Button>
                              ) : null}
                              {row.status === 'SENT' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `esc-${row.id}`}
                                  onClick={() =>
                                    void act(`/realtime-ops/escalations/${row.id}/status`, `esc-${row.id}`, { status: 'ACKNOWLEDGED' }, 'PATCH')
                                  }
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

              <Can anyOf="realtimeops:manage:alert">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New escalation</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Escalation alert ID" value={escalationForm.alertId} onChange={(e) => setEscalationForm({ ...escalationForm, alertId: e.target.value })} />
                      <Input label="Escalate to role" value={escalationForm.escalateToRole} onChange={(e) => setEscalationForm({ ...escalationForm, escalateToRole: e.target.value })} />
                      <Input label="Escalation level" value={escalationForm.level} onChange={(e) => setEscalationForm({ ...escalationForm, level: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'escalation'} onClick={() => void createEscalation()}>
                        Create escalation
                      </Button>
                    </div>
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
                      <TableHead>Module</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Last seen</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {presence.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No presence sessions.</TableCell>
                      </TableRow>
                    ) : null}
                    {presence.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.moduleCode ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.lastSeenAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="realtimeops:write:board">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'ONLINE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `presence-${row.id}`}
                                  onClick={() =>
                                    void act(`/realtime-ops/presence/${row.id}/status`, `presence-${row.id}`, { status: 'ONLINE' }, 'PATCH')
                                  }
                                >
                                  Online
                                </Button>
                              ) : null}
                              {row.status !== 'AWAY' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `presence-${row.id}`}
                                  onClick={() =>
                                    void act(`/realtime-ops/presence/${row.id}/status`, `presence-${row.id}`, { status: 'AWAY' }, 'PATCH')
                                  }
                                >
                                  Away
                                </Button>
                              ) : null}
                              {row.status !== 'OFFLINE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `presence-${row.id}`}
                                  onClick={() =>
                                    void act(`/realtime-ops/presence/${row.id}/status`, `presence-${row.id}`, { status: 'OFFLINE' }, 'PATCH')
                                  }
                                >
                                  Offline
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

              <Can anyOf="realtimeops:write:board">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Start presence session</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Presence user ID" value={presenceForm.userId} onChange={(e) => setPresenceForm({ ...presenceForm, userId: e.target.value })} />
                      <Input label="Presence module" value={presenceForm.moduleCode} onChange={(e) => setPresenceForm({ ...presenceForm, moduleCode: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'presence'} onClick={() => void createPresence()}>
                        Start session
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
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {subscriptions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No subscriptions.</TableCell>
                      </TableRow>
                    ) : null}
                    {subscriptions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.topic}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="realtimeops:write:board">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `sub-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/realtime-ops/subscriptions/${row.id}/status`,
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

              <Can anyOf="realtimeops:write:board">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New subscription</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Subscription user ID" value={subscriptionForm.userId} onChange={(e) => setSubscriptionForm({ ...subscriptionForm, userId: e.target.value })} />
                      <Input label="Subscription topic" value={subscriptionForm.topic} onChange={(e) => setSubscriptionForm({ ...subscriptionForm, topic: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'subscription' || !subscriptionForm.topic.trim()} onClick={() => void createSubscription()}>
                        Subscribe
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="events">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Topic</TableHead>
                      <TableHead>Payload</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Published at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {events.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No events logged.</TableCell>
                      </TableRow>
                    ) : null}
                    {events.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.topic}</TableCell>
                        <TableCell>{row.payload ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.publishedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="realtimeops:write:board">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Log realtime event</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Event topic" value={eventForm.topic} onChange={(e) => setEventForm({ ...eventForm, topic: e.target.value })} />
                      <Select label="Event status" value={eventForm.status} onChange={(e) => setEventForm({ ...eventForm, status: e.target.value })}>
                        <option value="PUBLISHED">PUBLISHED</option>
                        <option value="FAILED">FAILED</option>
                      </Select>
                    </div>
                    <Textarea
                      aria-label="Event payload"
                      rows={2}
                      value={eventForm.payload}
                      onChange={(e) => setEventForm({ ...eventForm, payload: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'event' || !eventForm.topic.trim()} onClick={() => void createEvent()}>
                        Log event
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
