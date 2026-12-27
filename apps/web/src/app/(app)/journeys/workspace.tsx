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
import type { PickerOption } from '@/components/pickers/types';
import { EntityPicker } from '@/components/ux/entity-picker';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const JOURNEY_TYPES = ['OPD', 'ED', 'IPD', 'OT', 'DIAGNOSTICS', 'PHARMACY', 'BILLING', 'PATIENT'];

interface JourneyDefinition {
  id: string;
  journeyCode: string;
  name: string;
  journeyType: string;
  status: string;
}

interface JourneyStep {
  id: string;
  journeyId: string | null;
  stepOrder: number;
  stepCode: string;
  stepName: string;
  routePath: string | null;
  roleScope: string | null;
  slaMinutes: number | null;
  status: string;
}

interface JourneyRun {
  id: string;
  journeyId: string | null;
  patientId: string | null;
  encounterId: string | null;
  currentStepOrder: number;
  status: string;
  startedAt: string | null;
  completedAt: string | null;
}

interface JourneyRunStep {
  id: string;
  runId: string | null;
  stepId: string | null;
  status: string;
  startedAt: string | null;
  completedAt: string | null;
  completedBy: string | null;
}

interface JourneyEvent {
  id: string;
  runId: string | null;
  eventType: string;
  detail: string | null;
  occurredAt: string | null;
  status: string;
}

interface JourneyBottleneck {
  id: string;
  journeyId: string | null;
  stepCode: string;
  avgMinutes: number;
  breachCount: number;
  status: string;
  measuredAt: string | null;
}

interface Summary {
  activeDefinitions: number;
  activeSteps: number;
  runsInProgress: number;
  completedRuns: number;
  openBottlenecks: number;
  pendingRunSteps: number;
  recordedEvents: number;
}

const emptyDefinitionForm = { journeyCode: '', name: '', journeyType: 'OPD' };
const emptyStepForm = {
  journeyId: '',
  stepOrder: '1',
  stepCode: '',
  stepName: '',
  routePath: '',
  roleScope: '',
  slaMinutes: '',
};
const emptyRunForm = { journeyId: '', patientId: '', encounterId: '', currentStepOrder: '1' };
const emptyRunStepForm = { runId: '', stepId: '' };
const emptyEventForm = { runId: '', eventType: '', detail: '' };
const emptyBottleneckForm = { journeyId: '', stepCode: '', avgMinutes: '', breachCount: '' };

function PatientPickerField({
  apiFetch,
  label,
  value,
  onChange,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  label: string;
  value: string;
  onChange: (id: string) => void;
}) {
  const [selected, setSelected] = useState<PickerOption | null>(null);
  return (
    <EntityPicker
      apiFetch={apiFetch}
      kind="patients"
      label={label}
      value={selected && selected.id === value ? selected : null}
      onChange={(option) => {
        setSelected(option);
        onChange(option?.id ?? '');
      }}
    />
  );
}

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'COMPLETED', 'RESOLVED', 'RECORDED'].includes(upper)) return 'success';
  if (['RETIRED', 'ABANDONED', 'INACTIVE'].includes(upper)) return 'critical';
  if (['DRAFT', 'OPEN', 'PENDING'].includes(upper)) return 'warning';
  if (['IN_PROGRESS', 'REVIEWED'].includes(upper)) return 'information';
  return 'neutral';
}

function shortId(value: string | null) {
  return value ? value.slice(0, 8) : '-';
}

export function JourneyOpsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('definitions');
  const [definitions, setDefinitions] = useState<JourneyDefinition[]>([]);
  const [steps, setSteps] = useState<JourneyStep[]>([]);
  const [runs, setRuns] = useState<JourneyRun[]>([]);
  const [runSteps, setRunSteps] = useState<JourneyRunStep[]>([]);
  const [events, setEvents] = useState<JourneyEvent[]>([]);
  const [bottlenecks, setBottlenecks] = useState<JourneyBottleneck[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [definitionForm, setDefinitionForm] = useState(emptyDefinitionForm);
  const [stepForm, setStepForm] = useState(emptyStepForm);
  const [runForm, setRunForm] = useState(emptyRunForm);
  const [runStepForm, setRunStepForm] = useState(emptyRunStepForm);
  const [eventForm, setEventForm] = useState(emptyEventForm);
  const [bottleneckForm, setBottleneckForm] = useState(emptyBottleneckForm);

  const load = useCallback(async () => {
    try {
      const [defs, stp, rns, rnStp, evts, btl, sum] = await Promise.all([
        apiFetch<JourneyDefinition[]>('/journeys/definitions').catch(() => [] as JourneyDefinition[]),
        apiFetch<JourneyStep[]>('/journeys/steps').catch(() => [] as JourneyStep[]),
        apiFetch<JourneyRun[]>('/journeys/runs').catch(() => [] as JourneyRun[]),
        apiFetch<JourneyRunStep[]>('/journeys/run-steps').catch(() => [] as JourneyRunStep[]),
        apiFetch<JourneyEvent[]>('/journeys/events').catch(() => [] as JourneyEvent[]),
        apiFetch<JourneyBottleneck[]>('/journeys/bottlenecks').catch(() => [] as JourneyBottleneck[]),
        apiFetch<Summary>('/journeys/summary').catch(() => null),
      ]);
      setDefinitions(Array.isArray(defs) ? defs : []);
      setSteps(Array.isArray(stp) ? stp : []);
      setRuns(Array.isArray(rns) ? rns : []);
      setRunSteps(Array.isArray(rnStp) ? rnStp : []);
      setEvents(Array.isArray(evts) ? evts : []);
      setBottlenecks(Array.isArray(btl) ? btl : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load journeys workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['journeyops'], load);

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

  async function createDefinition() {
    const ok = await act('/journeys/definitions', 'definition', {
      journeyCode: definitionForm.journeyCode,
      name: definitionForm.name,
      journeyType: definitionForm.journeyType,
    });
    if (ok) {
      setDefinitionForm(emptyDefinitionForm);
      setNotice('Journey definition created.');
    }
  }

  async function createStep() {
    const ok = await act('/journeys/steps', 'step', {
      journeyId: stepForm.journeyId.trim() || null,
      stepOrder: Number(stepForm.stepOrder),
      stepCode: stepForm.stepCode,
      stepName: stepForm.stepName,
      routePath: stepForm.routePath || null,
      roleScope: stepForm.roleScope || null,
      slaMinutes: stepForm.slaMinutes.trim() ? Number(stepForm.slaMinutes) : null,
    });
    if (ok) {
      setStepForm(emptyStepForm);
      setNotice('Journey step created.');
    }
  }

  async function createRun() {
    const ok = await act('/journeys/runs', 'run', {
      journeyId: runForm.journeyId.trim() || null,
      patientId: runForm.patientId.trim() || null,
      encounterId: runForm.encounterId.trim() || null,
      currentStepOrder: Number(runForm.currentStepOrder),
    });
    if (ok) {
      setRunForm(emptyRunForm);
      setNotice('Journey run started.');
    }
  }

  async function createRunStep() {
    const ok = await act('/journeys/run-steps', 'run-step', {
      runId: runStepForm.runId.trim() || null,
      stepId: runStepForm.stepId.trim() || null,
    });
    if (ok) {
      setRunStepForm(emptyRunStepForm);
      setNotice('Run step added.');
    }
  }

  async function createEvent() {
    const ok = await act('/journeys/events', 'event', {
      runId: eventForm.runId.trim() || null,
      eventType: eventForm.eventType,
      detail: eventForm.detail || null,
    });
    if (ok) {
      setEventForm(emptyEventForm);
      setNotice('Journey event recorded.');
    }
  }

  async function createBottleneck() {
    const ok = await act('/journeys/bottlenecks', 'bottleneck', {
      journeyId: bottleneckForm.journeyId.trim() || null,
      stepCode: bottleneckForm.stepCode,
      avgMinutes: Number(bottleneckForm.avgMinutes || 0),
      breachCount: Number(bottleneckForm.breachCount || 0),
    });
    if (ok) {
      setBottleneckForm(emptyBottleneckForm);
      setNotice('Bottleneck recorded.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active definitions', value: String(summary.activeDefinitions ?? 0) },
        { label: 'Active steps', value: String(summary.activeSteps ?? 0) },
        { label: 'Runs in progress', value: String(summary.runsInProgress ?? 0) },
        { label: 'Completed runs', value: String(summary.completedRuns ?? 0) },
        { label: 'Pending run steps', value: String(summary.pendingRunSteps ?? 0) },
        { label: 'Open bottlenecks', value: String(summary.openBottlenecks ?? 0) },
        { label: 'Recorded events', value: String(summary.recordedEvents ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Hospital Journeys & Orchestration')}
        description="Define, track and analyze hospital journeys across OPD, ED, IPD, OT, diagnostics, pharmacy, billing and patient touchpoints."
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
            <TabsTrigger value="definitions">Definitions</TabsTrigger>
            <TabsTrigger value="steps">Steps</TabsTrigger>
            <TabsTrigger value="runs">Runs</TabsTrigger>
            <TabsTrigger value="run-steps">Run steps</TabsTrigger>
            <TabsTrigger value="events">Events</TabsTrigger>
            <TabsTrigger value="bottlenecks">Bottlenecks</TabsTrigger>
          </TabsList>

          <TabsContent value="definitions">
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
                    {definitions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No journey definitions configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {definitions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.journeyCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.journeyType}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="journeyops:manage:definition">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `def-${row.id}`}
                                  onClick={() => void act(`/journeys/definitions/${row.id}/status`, `def-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                                >
                                  Activate
                                </Button>
                              ) : null}
                              {row.status === 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `def-${row.id}`}
                                  onClick={() => void act(`/journeys/definitions/${row.id}/status`, `def-${row.id}`, { status: 'RETIRED' }, 'PATCH')}
                                >
                                  Retire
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

              <Can anyOf="journeyops:manage:definition">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New journey definition</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Journey code" value={definitionForm.journeyCode} onChange={(e) => setDefinitionForm({ ...definitionForm, journeyCode: e.target.value })} />
                      <Input label="Journey name" value={definitionForm.name} onChange={(e) => setDefinitionForm({ ...definitionForm, name: e.target.value })} />
                      <Select label="Journey type" value={definitionForm.journeyType} onChange={(e) => setDefinitionForm({ ...definitionForm, journeyType: e.target.value })}>
                        {JOURNEY_TYPES.map((jt) => (
                          <option key={jt} value={jt}>
                            {jt}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'definition' || !definitionForm.journeyCode.trim() || !definitionForm.name.trim()}
                        onClick={() => void createDefinition()}
                      >
                        Create definition
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="steps">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Order</TableHead>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Journey</TableHead>
                      <TableHead>Route</TableHead>
                      <TableHead>Role</TableHead>
                      <TableHead>SLA (min)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {steps.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={9}>No journey steps configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {steps.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.stepOrder}</TableCell>
                        <TableCell>{row.stepCode}</TableCell>
                        <TableCell>{row.stepName}</TableCell>
                        <TableCell>{shortId(row.journeyId)}</TableCell>
                        <TableCell>{row.routePath ?? '-'}</TableCell>
                        <TableCell>{row.roleScope ?? '-'}</TableCell>
                        <TableCell>{row.slaMinutes ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="journeyops:manage:definition">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `step-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/journeys/steps/${row.id}/status`,
                                  `step-${row.id}`,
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

              <Can anyOf="journeyops:manage:definition">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New journey step</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Step journey ID" value={stepForm.journeyId} onChange={(e) => setStepForm({ ...stepForm, journeyId: e.target.value })} />
                      <Input label="Step order" value={stepForm.stepOrder} onChange={(e) => setStepForm({ ...stepForm, stepOrder: e.target.value })} />
                      <Input label="Step code" value={stepForm.stepCode} onChange={(e) => setStepForm({ ...stepForm, stepCode: e.target.value })} />
                      <Input label="Step name" value={stepForm.stepName} onChange={(e) => setStepForm({ ...stepForm, stepName: e.target.value })} />
                      <Input label="Route path" value={stepForm.routePath} onChange={(e) => setStepForm({ ...stepForm, routePath: e.target.value })} />
                      <Input label="Role scope" value={stepForm.roleScope} onChange={(e) => setStepForm({ ...stepForm, roleScope: e.target.value })} />
                      <Input label="SLA minutes" value={stepForm.slaMinutes} onChange={(e) => setStepForm({ ...stepForm, slaMinutes: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'step' || !stepForm.stepCode.trim() || !stepForm.stepName.trim() || !stepForm.stepOrder.trim()}
                        onClick={() => void createStep()}
                      >
                        Create step
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="runs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Journey</TableHead>
                      <TableHead>Encounter</TableHead>
                      <TableHead>Current step</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Started at</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {runs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No journey runs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {runs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{shortId(row.journeyId)}</TableCell>
                        <TableCell>{shortId(row.encounterId)}</TableCell>
                        <TableCell>{row.currentStepOrder}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.startedAt ?? '-'}</TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="journeyops:write:journey">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'IN_PROGRESS' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `run-${row.id}`}
                                    onClick={() => void act(`/journeys/runs/${row.id}/status`, `run-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `run-${row.id}`}
                                    onClick={() => void act(`/journeys/runs/${row.id}/status`, `run-${row.id}`, { status: 'ABANDONED' }, 'PATCH')}
                                  >
                                    Abandon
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

              <Can anyOf="journeyops:write:journey">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Start journey run</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Run journey ID" value={runForm.journeyId} onChange={(e) => setRunForm({ ...runForm, journeyId: e.target.value })} />
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Run patient"
                        value={runForm.patientId}
                        onChange={(patientId) => setRunForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Encounter ID" value={runForm.encounterId} onChange={(e) => setRunForm({ ...runForm, encounterId: e.target.value })} />
                      <Input label="Current step order" value={runForm.currentStepOrder} onChange={(e) => setRunForm({ ...runForm, currentStepOrder: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'run' || !runForm.currentStepOrder.trim()} onClick={() => void createRun()}>
                        Start run
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="run-steps">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Run</TableHead>
                      <TableHead>Step</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Started at</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {runSteps.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No run steps recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {runSteps.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.runId)}</TableCell>
                        <TableCell>{shortId(row.stepId)}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.startedAt ?? '-'}</TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="journeyops:write:journey">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `rs-${row.id}`}
                                  onClick={() => void act(`/journeys/run-steps/${row.id}/status`, `rs-${row.id}`, { status: 'IN_PROGRESS' }, 'PATCH')}
                                >
                                  Start
                                </Button>
                              ) : null}
                              {['PENDING', 'IN_PROGRESS'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `rs-${row.id}`}
                                    onClick={() => void act(`/journeys/run-steps/${row.id}/status`, `rs-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `rs-${row.id}`}
                                    onClick={() => void act(`/journeys/run-steps/${row.id}/status`, `rs-${row.id}`, { status: 'SKIPPED' }, 'PATCH')}
                                  >
                                    Skip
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

              <Can anyOf="journeyops:write:journey">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add run step</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Run step run ID" value={runStepForm.runId} onChange={(e) => setRunStepForm({ ...runStepForm, runId: e.target.value })} />
                    <Input label="Run step step ID" value={runStepForm.stepId} onChange={(e) => setRunStepForm({ ...runStepForm, stepId: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'run-step'} onClick={() => void createRunStep()}>
                      Add run step
                    </Button>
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
                      <TableHead>Run</TableHead>
                      <TableHead>Event type</TableHead>
                      <TableHead>Detail</TableHead>
                      <TableHead>Occurred at</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {events.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No journey events recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {events.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.runId)}</TableCell>
                        <TableCell>{row.eventType}</TableCell>
                        <TableCell>{row.detail ?? '-'}</TableCell>
                        <TableCell>{row.occurredAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="journeyops:write:journey">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record journey event</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Event run ID" value={eventForm.runId} onChange={(e) => setEventForm({ ...eventForm, runId: e.target.value })} />
                      <Input label="Event type" value={eventForm.eventType} onChange={(e) => setEventForm({ ...eventForm, eventType: e.target.value })} />
                      <Input label="Event detail" value={eventForm.detail} onChange={(e) => setEventForm({ ...eventForm, detail: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'event' || !eventForm.eventType.trim()} onClick={() => void createEvent()}>
                        Record event
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="bottlenecks">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Journey</TableHead>
                      <TableHead>Step code</TableHead>
                      <TableHead>Avg minutes</TableHead>
                      <TableHead>Breach count</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Measured at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {bottlenecks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No bottlenecks measured.</TableCell>
                      </TableRow>
                    ) : null}
                    {bottlenecks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.journeyId)}</TableCell>
                        <TableCell>{row.stepCode}</TableCell>
                        <TableCell>{row.avgMinutes}</TableCell>
                        <TableCell>{row.breachCount}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.measuredAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="journeyops:write:journey">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `btl-${row.id}`}
                                  onClick={() => void act(`/journeys/bottlenecks/${row.id}/status`, `btl-${row.id}`, { status: 'REVIEWED' }, 'PATCH')}
                                >
                                  Review
                                </Button>
                              ) : null}
                              {['OPEN', 'REVIEWED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `btl-${row.id}`}
                                  onClick={() => void act(`/journeys/bottlenecks/${row.id}/status`, `btl-${row.id}`, { status: 'RESOLVED' }, 'PATCH')}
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

              <Can anyOf="journeyops:write:journey">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record bottleneck</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Bottleneck journey ID" value={bottleneckForm.journeyId} onChange={(e) => setBottleneckForm({ ...bottleneckForm, journeyId: e.target.value })} />
                      <Input label="Bottleneck step code" value={bottleneckForm.stepCode} onChange={(e) => setBottleneckForm({ ...bottleneckForm, stepCode: e.target.value })} />
                      <Input label="Average minutes" value={bottleneckForm.avgMinutes} onChange={(e) => setBottleneckForm({ ...bottleneckForm, avgMinutes: e.target.value })} />
                      <Input label="Breach count" value={bottleneckForm.breachCount} onChange={(e) => setBottleneckForm({ ...bottleneckForm, breachCount: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'bottleneck' || !bottleneckForm.stepCode.trim()} onClick={() => void createBottleneck()}>
                        Record bottleneck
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
