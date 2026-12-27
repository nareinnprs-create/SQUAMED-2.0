'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  PageHeader,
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

interface Machine {
  id: string;
  machineCode: string;
  name: string;
  entityType: string;
  status: string;
}

interface StateDef {
  id: string;
  machineId: string | null;
  stateCode: string;
  label: string;
  isInitial: boolean;
  isTerminal: boolean;
  status: string;
}

interface TransitionDef {
  id: string;
  machineId: string | null;
  fromState: string;
  toState: string;
  roleScope: string | null;
  guardExpression: string | null;
  status: string;
}

interface TransitionLog {
  id: string;
  machineCode: string;
  entityRef: string;
  fromState: string;
  toState: string;
  actorId: string | null;
  status: string;
  occurredAt: string | null;
}

interface SlaTimer {
  id: string;
  machineCode: string;
  entityRef: string;
  dueAt: string | null;
  status: string;
  breachedAt: string | null;
}

interface Escalation {
  id: string;
  timerId: string | null;
  escalateToRole: string | null;
  status: string;
  escalatedAt: string | null;
}

interface Summary {
  machines: number;
  activeMachines: number;
  states: number;
  transitions: number;
  transitionLogs: number;
  rejectedTransitions: number;
  runningTimers: number;
  breachedTimers: number;
  pendingEscalations: number;
}

const emptyMachineForm = { machineCode: '', name: '', entityType: '' };
const emptyStateForm = { machineId: '', stateCode: '', label: '' };
const emptyTransitionForm = { machineId: '', fromState: '', toState: '', roleScope: '', guardExpression: '' };
const emptyLogForm = { machineCode: '', entityRef: '', fromState: '', toState: '', actorId: '' };
const emptyTimerForm = { machineCode: '', entityRef: '', dueAt: '' };
const emptyEscalationForm = { timerId: '', escalateToRole: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'SUCCESS', 'ACKNOWLEDGED'].includes(upper)) return 'success';
  if (['INACTIVE', 'REJECTED', 'BREACHED'].includes(upper)) return 'critical';
  if (['RUNNING', 'PENDING'].includes(upper)) return 'warning';
  if (['SENT', 'STOPPED'].includes(upper)) return 'information';
  return 'neutral';
}

function nullable(value: string): string | null {
  return value.trim() ? value.trim() : null;
}

export function WorkflowEngineWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('machines');
  const [machines, setMachines] = useState<Machine[]>([]);
  const [states, setStates] = useState<StateDef[]>([]);
  const [transitions, setTransitions] = useState<TransitionDef[]>([]);
  const [logs, setLogs] = useState<TransitionLog[]>([]);
  const [timers, setTimers] = useState<SlaTimer[]>([]);
  const [escalations, setEscalations] = useState<Escalation[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [machineForm, setMachineForm] = useState(emptyMachineForm);
  const [stateForm, setStateForm] = useState(emptyStateForm);
  const [transitionForm, setTransitionForm] = useState(emptyTransitionForm);
  const [logForm, setLogForm] = useState(emptyLogForm);
  const [timerForm, setTimerForm] = useState(emptyTimerForm);
  const [escalationForm, setEscalationForm] = useState(emptyEscalationForm);

  const load = useCallback(async () => {
    try {
      const [mc, st, tr, lg, tm, es, sum] = await Promise.all([
        apiFetch<Machine[]>('/workflow-engine/machines').catch(() => [] as Machine[]),
        apiFetch<StateDef[]>('/workflow-engine/states').catch(() => [] as StateDef[]),
        apiFetch<TransitionDef[]>('/workflow-engine/transitions').catch(() => [] as TransitionDef[]),
        apiFetch<TransitionLog[]>('/workflow-engine/transition-logs').catch(() => [] as TransitionLog[]),
        apiFetch<SlaTimer[]>('/workflow-engine/sla-timers').catch(() => [] as SlaTimer[]),
        apiFetch<Escalation[]>('/workflow-engine/escalations').catch(() => [] as Escalation[]),
        apiFetch<Summary>('/workflow-engine/summary').catch(() => null),
      ]);
      setMachines(Array.isArray(mc) ? mc : []);
      setStates(Array.isArray(st) ? st : []);
      setTransitions(Array.isArray(tr) ? tr : []);
      setLogs(Array.isArray(lg) ? lg : []);
      setTimers(Array.isArray(tm) ? tm : []);
      setEscalations(Array.isArray(es) ? es : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load workflow engine workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['workflowengine'], load);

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

  async function createMachine() {
    const ok = await act('/workflow-engine/machines', 'machine', {
      machineCode: machineForm.machineCode,
      name: machineForm.name,
      entityType: machineForm.entityType,
    });
    if (ok) {
      setMachineForm(emptyMachineForm);
      setNotice('State machine created.');
    }
  }

  async function createState() {
    const ok = await act('/workflow-engine/states', 'state', {
      machineId: nullable(stateForm.machineId),
      stateCode: stateForm.stateCode,
      label: stateForm.label,
    });
    if (ok) {
      setStateForm(emptyStateForm);
      setNotice('State definition created.');
    }
  }

  async function createTransition() {
    const ok = await act('/workflow-engine/transitions', 'transition', {
      machineId: nullable(transitionForm.machineId),
      fromState: transitionForm.fromState,
      toState: transitionForm.toState,
      roleScope: nullable(transitionForm.roleScope),
      guardExpression: nullable(transitionForm.guardExpression),
    });
    if (ok) {
      setTransitionForm(emptyTransitionForm);
      setNotice('Transition definition created.');
    }
  }

  async function createLog() {
    const ok = await act('/workflow-engine/transition-logs', 'log', {
      machineCode: logForm.machineCode,
      entityRef: logForm.entityRef,
      fromState: logForm.fromState,
      toState: logForm.toState,
      actorId: nullable(logForm.actorId),
    });
    if (ok) {
      setLogForm(emptyLogForm);
      setNotice('Transition log recorded.');
    }
  }

  async function createTimer() {
    const ok = await act('/workflow-engine/sla-timers', 'timer', {
      machineCode: timerForm.machineCode,
      entityRef: timerForm.entityRef,
      dueAt: timerForm.dueAt ? new Date(timerForm.dueAt).toISOString() : null,
    });
    if (ok) {
      setTimerForm(emptyTimerForm);
      setNotice('SLA timer created.');
    }
  }

  async function createEscalation() {
    const ok = await act('/workflow-engine/escalations', 'escalation', {
      timerId: nullable(escalationForm.timerId),
      escalateToRole: nullable(escalationForm.escalateToRole),
    });
    if (ok) {
      setEscalationForm(emptyEscalationForm);
      setNotice('Escalation created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Machines', value: String(summary.machines ?? 0) },
        { label: 'Active machines', value: String(summary.activeMachines ?? 0) },
        { label: 'States', value: String(summary.states ?? 0) },
        { label: 'Transitions', value: String(summary.transitions ?? 0) },
        { label: 'Transition logs', value: String(summary.transitionLogs ?? 0) },
        { label: 'Rejected transitions', value: String(summary.rejectedTransitions ?? 0) },
        { label: 'Running timers', value: String(summary.runningTimers ?? 0) },
        { label: 'Breached timers', value: String(summary.breachedTimers ?? 0) },
        { label: 'Pending escalations', value: String(summary.pendingEscalations ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Workflow State Machine & SLA')}
        description="Configurable state machines, transition guards, transition logs, SLA timers and escalations."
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
            <TabsTrigger value="machines">Machines</TabsTrigger>
            <TabsTrigger value="states">States</TabsTrigger>
            <TabsTrigger value="transitions">Transitions</TabsTrigger>
            <TabsTrigger value="logs">Transition logs</TabsTrigger>
            <TabsTrigger value="timers">SLA timers</TabsTrigger>
            <TabsTrigger value="escalations">Escalations</TabsTrigger>
          </TabsList>

          <TabsContent value="machines">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Entity type</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {machines.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No state machines defined.</TableCell>
                      </TableRow>
                    ) : null}
                    {machines.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.machineCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.entityType}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="workflowengine:manage:machine">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `machine-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/workflow-engine/machines/${row.id}/status`,
                                  `machine-${row.id}`,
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

              <Can anyOf="workflowengine:manage:machine">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create state machine</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Machine code" value={machineForm.machineCode} onChange={(e) => setMachineForm({ ...machineForm, machineCode: e.target.value })} />
                    <Input label="Machine name" value={machineForm.name} onChange={(e) => setMachineForm({ ...machineForm, name: e.target.value })} />
                    <Input label="Entity type" value={machineForm.entityType} onChange={(e) => setMachineForm({ ...machineForm, entityType: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'machine' || !machineForm.machineCode.trim() || !machineForm.name.trim() || !machineForm.entityType.trim()}
                      onClick={() => void createMachine()}
                    >
                      Create machine
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="states">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>State code</TableHead>
                      <TableHead>Label</TableHead>
                      <TableHead>Machine</TableHead>
                      <TableHead>Initial</TableHead>
                      <TableHead>Terminal</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {states.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No states defined.</TableCell>
                      </TableRow>
                    ) : null}
                    {states.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.stateCode}</TableCell>
                        <TableCell>{row.label}</TableCell>
                        <TableCell>{row.machineId ? row.machineId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.isInitial ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{row.isTerminal ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="workflowengine:manage:machine">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `state-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/workflow-engine/states/${row.id}/status`,
                                  `state-${row.id}`,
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

              <Can anyOf="workflowengine:manage:machine">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create state</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="State machine ID (optional)" value={stateForm.machineId} onChange={(e) => setStateForm({ ...stateForm, machineId: e.target.value })} />
                    <Input label="State code" value={stateForm.stateCode} onChange={(e) => setStateForm({ ...stateForm, stateCode: e.target.value })} />
                    <Input label="State label" value={stateForm.label} onChange={(e) => setStateForm({ ...stateForm, label: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'state' || !stateForm.stateCode.trim() || !stateForm.label.trim()}
                      onClick={() => void createState()}
                    >
                      Create state
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="transitions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>From</TableHead>
                      <TableHead>To</TableHead>
                      <TableHead>Machine</TableHead>
                      <TableHead>Role scope</TableHead>
                      <TableHead>Guard</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {transitions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No transitions defined.</TableCell>
                      </TableRow>
                    ) : null}
                    {transitions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.fromState}</TableCell>
                        <TableCell>{row.toState}</TableCell>
                        <TableCell>{row.machineId ? row.machineId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.roleScope ?? '-'}</TableCell>
                        <TableCell>{row.guardExpression ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="workflowengine:manage:machine">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `transition-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/workflow-engine/transitions/${row.id}/status`,
                                  `transition-${row.id}`,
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

              <Can anyOf="workflowengine:manage:machine">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create transition</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Transition machine ID (optional)" value={transitionForm.machineId} onChange={(e) => setTransitionForm({ ...transitionForm, machineId: e.target.value })} />
                    <Input label="From state" value={transitionForm.fromState} onChange={(e) => setTransitionForm({ ...transitionForm, fromState: e.target.value })} />
                    <Input label="To state" value={transitionForm.toState} onChange={(e) => setTransitionForm({ ...transitionForm, toState: e.target.value })} />
                    <Input label="Role scope" value={transitionForm.roleScope} onChange={(e) => setTransitionForm({ ...transitionForm, roleScope: e.target.value })} />
                    <Input label="Guard expression" value={transitionForm.guardExpression} onChange={(e) => setTransitionForm({ ...transitionForm, guardExpression: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'transition' || !transitionForm.fromState.trim() || !transitionForm.toState.trim()}
                      onClick={() => void createTransition()}
                    >
                      Create transition
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="logs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Machine</TableHead>
                      <TableHead>Entity</TableHead>
                      <TableHead>From</TableHead>
                      <TableHead>To</TableHead>
                      <TableHead>Actor</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Occurred at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {logs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No transition logs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {logs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.machineCode}</TableCell>
                        <TableCell>{row.entityRef}</TableCell>
                        <TableCell>{row.fromState}</TableCell>
                        <TableCell>{row.toState}</TableCell>
                        <TableCell>{row.actorId ? row.actorId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.occurredAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="workflowengine:write:workflow">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record transition log</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Log machine code" value={logForm.machineCode} onChange={(e) => setLogForm({ ...logForm, machineCode: e.target.value })} />
                    <Input label="Log entity ref" value={logForm.entityRef} onChange={(e) => setLogForm({ ...logForm, entityRef: e.target.value })} />
                    <Input label="Log from state" value={logForm.fromState} onChange={(e) => setLogForm({ ...logForm, fromState: e.target.value })} />
                    <Input label="Log to state" value={logForm.toState} onChange={(e) => setLogForm({ ...logForm, toState: e.target.value })} />
                    <Input label="Log actor ID (optional)" value={logForm.actorId} onChange={(e) => setLogForm({ ...logForm, actorId: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={
                        busy === 'log' ||
                        !logForm.machineCode.trim() ||
                        !logForm.entityRef.trim() ||
                        !logForm.fromState.trim() ||
                        !logForm.toState.trim()
                      }
                      onClick={() => void createLog()}
                    >
                      Create transition log
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="timers">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Machine</TableHead>
                      <TableHead>Entity</TableHead>
                      <TableHead>Due at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Breached at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {timers.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No SLA timers recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {timers.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.machineCode}</TableCell>
                        <TableCell>{row.entityRef}</TableCell>
                        <TableCell>{row.dueAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.breachedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="workflowengine:write:workflow">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'RUNNING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `timer-${row.id}`}
                                    onClick={() =>
                                      void act(
                                        `/workflow-engine/sla-timers/${row.id}/status`,
                                        `timer-${row.id}`,
                                        { status: 'BREACHED' },
                                        'PATCH',
                                      )
                                    }
                                  >
                                    Mark breached
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `timer-${row.id}`}
                                    onClick={() =>
                                      void act(
                                        `/workflow-engine/sla-timers/${row.id}/status`,
                                        `timer-${row.id}`,
                                        { status: 'STOPPED' },
                                        'PATCH',
                                      )
                                    }
                                  >
                                    Stop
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

              <Can anyOf="workflowengine:write:workflow">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create SLA timer</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Timer machine code" value={timerForm.machineCode} onChange={(e) => setTimerForm({ ...timerForm, machineCode: e.target.value })} />
                    <Input label="Timer entity ref" value={timerForm.entityRef} onChange={(e) => setTimerForm({ ...timerForm, entityRef: e.target.value })} />
                    <Input label="Timer due at" type="datetime-local" value={timerForm.dueAt} onChange={(e) => setTimerForm({ ...timerForm, dueAt: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'timer' || !timerForm.machineCode.trim() || !timerForm.entityRef.trim() || !timerForm.dueAt}
                      onClick={() => void createTimer()}
                    >
                      Create SLA timer
                    </Button>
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
                      <TableHead>Timer</TableHead>
                      <TableHead>Escalate to role</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Escalated at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {escalations.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No escalations recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {escalations.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.timerId ? row.timerId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.escalateToRole ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.escalatedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="workflowengine:write:workflow">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `escalation-${row.id}`}
                                  onClick={() =>
                                    void act(
                                      `/workflow-engine/escalations/${row.id}/status`,
                                      `escalation-${row.id}`,
                                      { status: 'SENT' },
                                      'PATCH',
                                    )
                                  }
                                >
                                  Mark sent
                                </Button>
                              ) : null}
                              {row.status === 'SENT' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `escalation-${row.id}`}
                                  onClick={() =>
                                    void act(
                                      `/workflow-engine/escalations/${row.id}/status`,
                                      `escalation-${row.id}`,
                                      { status: 'ACKNOWLEDGED' },
                                      'PATCH',
                                    )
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

              <Can anyOf="workflowengine:write:workflow">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create escalation</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Escalation timer ID (optional)" value={escalationForm.timerId} onChange={(e) => setEscalationForm({ ...escalationForm, timerId: e.target.value })} />
                    <Input label="Escalate to role" value={escalationForm.escalateToRole} onChange={(e) => setEscalationForm({ ...escalationForm, escalateToRole: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'escalation' || !escalationForm.escalateToRole.trim()}
                      onClick={() => void createEscalation()}
                    >
                      Create escalation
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
