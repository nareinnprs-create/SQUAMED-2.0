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
  Textarea,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { PageSkeleton } from '@/components/ux/page-skeleton';
import { TaskCockpit } from '@/components/ux/task-cockpit';
import { statusLabel } from '@/lib/labels';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

interface CockpitDefinition {
  id: string;
  roleCode: string;
  name: string;
  subtitle: string | null;
  primaryActionLabel: string | null;
  primaryActionRoute: string | null;
  status: string;
}

interface CockpitTask {
  id: string;
  cockpitId: string | null;
  taskCode: string;
  label: string;
  routePath: string;
  icon: string | null;
  position: number;
  status: string;
}

interface CockpitQueue {
  id: string;
  cockpitId: string | null;
  queueCode: string;
  label: string;
  sourceUrl: string;
  filterJson: string | null;
  status: string;
}

interface CockpitMetric {
  id: string;
  cockpitId: string | null;
  metricCode: string;
  label: string;
  sourceUrl: string;
  status: string;
}

interface CockpitPreference {
  id: string;
  userId: string | null;
  cockpitId: string | null;
  status: string;
}

interface RoleShortcut {
  id: string;
  roleCode: string;
  shortcutCode: string;
  label: string;
  routePath: string;
  status: string;
}

interface Summary {
  activeDefinitions: number;
  activeTasks: number;
  activeQueues: number;
  activeMetrics: number;
  activePreferences: number;
  activeShortcuts: number;
}

const emptyDefinitionForm = {
  roleCode: '',
  name: '',
  subtitle: '',
  primaryActionLabel: '',
  primaryActionRoute: '',
};
const emptyTaskForm = { cockpitId: '', taskCode: '', label: '', routePath: '', icon: '', position: '0' };
const emptyQueueForm = { cockpitId: '', queueCode: '', label: '', sourceUrl: '', filterJson: '' };
const emptyMetricForm = { cockpitId: '', metricCode: '', label: '', sourceUrl: '' };
const emptyPreferenceForm = { userId: '', cockpitId: '' };
const emptyShortcutForm = { roleCode: '', shortcutCode: '', label: '', routePath: '' };

function tracked<T>(failures: string[], promise: Promise<T>, fallback: T): Promise<T> {
  return promise.catch((e) => {
    failures.push(e instanceof Error ? e.message : 'Request failed');
    return fallback;
  });
}

function statusTone(status: string): 'success' | 'neutral' {
  return status.toUpperCase() === 'ACTIVE' ? 'success' : 'neutral';
}

export function RoleCockpitsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('definitions');
  const [definitions, setDefinitions] = useState<CockpitDefinition[]>([]);
  const [tasks, setTasks] = useState<CockpitTask[]>([]);
  const [queues, setQueues] = useState<CockpitQueue[]>([]);
  const [metrics, setMetrics] = useState<CockpitMetric[]>([]);
  const [preferences, setPreferences] = useState<CockpitPreference[]>([]);
  const [shortcuts, setShortcuts] = useState<RoleShortcut[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState<string | null>(null);

  const [definitionForm, setDefinitionForm] = useState(emptyDefinitionForm);
  const [taskForm, setTaskForm] = useState(emptyTaskForm);
  const [queueForm, setQueueForm] = useState(emptyQueueForm);
  const [metricForm, setMetricForm] = useState(emptyMetricForm);
  const [preferenceForm, setPreferenceForm] = useState(emptyPreferenceForm);
  const [shortcutForm, setShortcutForm] = useState(emptyShortcutForm);

  const load = useCallback(async () => {
    setLoading(true);
    const failures: string[] = [];
    try {
      const [def, tsk, que, met, pref, sc, sum] = await Promise.all([
        tracked(failures, apiFetch<CockpitDefinition[]>('/role-cockpits/definitions'), [] as CockpitDefinition[]),
        tracked(failures, apiFetch<CockpitTask[]>('/role-cockpits/tasks'), [] as CockpitTask[]),
        tracked(failures, apiFetch<CockpitQueue[]>('/role-cockpits/queues'), [] as CockpitQueue[]),
        tracked(failures, apiFetch<CockpitMetric[]>('/role-cockpits/metrics'), [] as CockpitMetric[]),
        tracked(failures, apiFetch<CockpitPreference[]>('/role-cockpits/preferences'), [] as CockpitPreference[]),
        tracked(failures, apiFetch<RoleShortcut[]>('/role-cockpits/shortcuts'), [] as RoleShortcut[]),
        tracked(failures, apiFetch<Summary>('/role-cockpits/summary'), null),
      ]);
      setDefinitions(Array.isArray(def) ? def : []);
      setTasks(Array.isArray(tsk) ? tsk : []);
      setQueues(Array.isArray(que) ? que : []);
      setMetrics(Array.isArray(met) ? met : []);
      setPreferences(Array.isArray(pref) ? pref : []);
      setShortcuts(Array.isArray(sc) ? sc : []);
      setSummary(sum);
      setError(failures[0] ?? null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load role cockpits');
    } finally {
      setLoading(false);
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['rolecockpit'], load);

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
    const ok = await act('/role-cockpits/definitions', 'definition', {
      roleCode: definitionForm.roleCode,
      name: definitionForm.name,
      subtitle: definitionForm.subtitle || null,
      primaryActionLabel: definitionForm.primaryActionLabel || null,
      primaryActionRoute: definitionForm.primaryActionRoute || null,
    });
    if (ok) {
      setDefinitionForm(emptyDefinitionForm);
      setNotice('Cockpit definition saved.');
    }
  }

  async function createTask() {
    const ok = await act('/role-cockpits/tasks', 'task', {
      cockpitId: taskForm.cockpitId || null,
      taskCode: taskForm.taskCode,
      label: taskForm.label,
      routePath: taskForm.routePath,
      icon: taskForm.icon || null,
      position: Number(taskForm.position) || 0,
    });
    if (ok) {
      setTaskForm(emptyTaskForm);
      setNotice('Task saved.');
    }
  }

  async function createQueue() {
    const ok = await act('/role-cockpits/queues', 'queue', {
      cockpitId: queueForm.cockpitId || null,
      queueCode: queueForm.queueCode,
      label: queueForm.label,
      sourceUrl: queueForm.sourceUrl,
      filterJson: queueForm.filterJson || null,
    });
    if (ok) {
      setQueueForm(emptyQueueForm);
      setNotice('Queue saved.');
    }
  }

  async function createMetric() {
    const ok = await act('/role-cockpits/metrics', 'metric', {
      cockpitId: metricForm.cockpitId || null,
      metricCode: metricForm.metricCode,
      label: metricForm.label,
      sourceUrl: metricForm.sourceUrl,
    });
    if (ok) {
      setMetricForm(emptyMetricForm);
      setNotice('Metric saved.');
    }
  }

  async function createPreference() {
    const ok = await act('/role-cockpits/preferences', 'preference', {
      userId: preferenceForm.userId || null,
      cockpitId: preferenceForm.cockpitId || null,
    });
    if (ok) {
      setPreferenceForm(emptyPreferenceForm);
      setNotice('Preference saved.');
    }
  }

  async function createShortcut() {
    const ok = await act('/role-cockpits/shortcuts', 'shortcut', {
      roleCode: shortcutForm.roleCode,
      shortcutCode: shortcutForm.shortcutCode,
      label: shortcutForm.label,
      routePath: shortcutForm.routePath,
    });
    if (ok) {
      setShortcutForm(emptyShortcutForm);
      setNotice('Shortcut created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active definitions', value: String(summary.activeDefinitions ?? 0) },
        { label: 'Active tasks', value: String(summary.activeTasks ?? 0) },
        { label: 'Active queues', value: String(summary.activeQueues ?? 0) },
        { label: 'Active metrics', value: String(summary.activeMetrics ?? 0) },
        { label: 'Active preferences', value: String(summary.activePreferences ?? 0) },
        { label: 'Active shortcuts', value: String(summary.activeShortcuts ?? 0) },
      ]
    : [];

  const activeDefinition = definitions.find((d) => d.status === 'ACTIVE') ?? definitions[0];
  const cockpitIdFor = (id: string | null) => !id || id === activeDefinition?.id;

  if (
    loading &&
    definitions.length === 0 &&
    tasks.length === 0 &&
    queues.length === 0 &&
    metrics.length === 0 &&
    preferences.length === 0 &&
    shortcuts.length === 0 &&
    !summary
  ) {
    return (
      <div style={{ padding: 24 }}>
        <PageSkeleton />
      </div>
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Role Cockpit Engine')}
        description="Task-first homes for Indian hospital roles: definitions, tasks, queues, metrics, preferences and shortcuts."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <StatusIndicator tone="critical" label={error} />
          <Button size="sm" variant="outline" onClick={() => void load()}>
            {t('Retry')}
          </Button>
        </div>
      ) : null}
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

        {activeDefinition ? (
          <TaskCockpit
            roleCode={activeDefinition.roleCode}
            title={activeDefinition.name}
            subtitle={activeDefinition.subtitle}
            primaryActionLabel={activeDefinition.primaryActionLabel}
            primaryActionRoute={activeDefinition.primaryActionRoute}
            tasks={tasks.filter((row) => row.status === 'ACTIVE' && cockpitIdFor(row.cockpitId))}
            queues={queues.filter((row) => row.status === 'ACTIVE' && cockpitIdFor(row.cockpitId))}
            metrics={metrics
              .filter((row) => row.status === 'ACTIVE' && cockpitIdFor(row.cockpitId))
              .map((row) => ({ ...row, value: '—' }))}
          />
        ) : null}

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="definitions">Definitions</TabsTrigger>
            <TabsTrigger value="tasks">Tasks</TabsTrigger>
            <TabsTrigger value="queues">Queues</TabsTrigger>
            <TabsTrigger value="metrics">Metrics</TabsTrigger>
            <TabsTrigger value="preferences">Preferences</TabsTrigger>
            <TabsTrigger value="shortcuts">Shortcuts</TabsTrigger>
          </TabsList>

          <TabsContent value="definitions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Role</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Subtitle</TableHead>
                      <TableHead>Primary action</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {definitions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No cockpit definitions.</TableCell>
                      </TableRow>
                    ) : null}
                    {definitions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.roleCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.subtitle ?? '-'}</TableCell>
                        <TableCell>{row.primaryActionLabel ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="rolecockpit:manage:definition">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `def-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/role-cockpits/definitions/${row.id}/status`,
                                  `def-${row.id}`,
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

              <Can anyOf="rolecockpit:manage:definition">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New cockpit definition</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Role code" value={definitionForm.roleCode} onChange={(e) => setDefinitionForm({ ...definitionForm, roleCode: e.target.value })} />
                      <Input label="Cockpit name" value={definitionForm.name} onChange={(e) => setDefinitionForm({ ...definitionForm, name: e.target.value })} />
                      <Input label="Subtitle" value={definitionForm.subtitle} onChange={(e) => setDefinitionForm({ ...definitionForm, subtitle: e.target.value })} />
                      <Input label="Primary action label" value={definitionForm.primaryActionLabel} onChange={(e) => setDefinitionForm({ ...definitionForm, primaryActionLabel: e.target.value })} />
                      <Input label="Primary action route" value={definitionForm.primaryActionRoute} onChange={(e) => setDefinitionForm({ ...definitionForm, primaryActionRoute: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'definition' || !definitionForm.roleCode.trim() || !definitionForm.name.trim()}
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

          <TabsContent value="tasks">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Label</TableHead>
                      <TableHead>Route</TableHead>
                      <TableHead>Position</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {tasks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No tasks configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {tasks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.taskCode}</TableCell>
                        <TableCell>{row.label}</TableCell>
                        <TableCell>{row.routePath}</TableCell>
                        <TableCell>{row.position}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="rolecockpit:write:cockpit">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `task-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/role-cockpits/tasks/${row.id}/status`,
                                  `task-${row.id}`,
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

              <Can anyOf="rolecockpit:write:cockpit">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New task</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Task cockpit ID" value={taskForm.cockpitId} onChange={(e) => setTaskForm({ ...taskForm, cockpitId: e.target.value })} />
                      <Input label="Task code" value={taskForm.taskCode} onChange={(e) => setTaskForm({ ...taskForm, taskCode: e.target.value })} />
                      <Input label="Task label" value={taskForm.label} onChange={(e) => setTaskForm({ ...taskForm, label: e.target.value })} />
                      <Input label="Task route" value={taskForm.routePath} onChange={(e) => setTaskForm({ ...taskForm, routePath: e.target.value })} />
                      <Input label="Task icon" value={taskForm.icon} onChange={(e) => setTaskForm({ ...taskForm, icon: e.target.value })} />
                      <Input label="Task position" value={taskForm.position} onChange={(e) => setTaskForm({ ...taskForm, position: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'task' || !taskForm.taskCode.trim() || !taskForm.label.trim() || !taskForm.routePath.trim()}
                        onClick={() => void createTask()}
                      >
                        Create task
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="queues">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Label</TableHead>
                      <TableHead>Source URL</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {queues.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No queues configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {queues.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.queueCode}</TableCell>
                        <TableCell>{row.label}</TableCell>
                        <TableCell>{row.sourceUrl}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="rolecockpit:write:cockpit">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `queue-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/role-cockpits/queues/${row.id}/status`,
                                  `queue-${row.id}`,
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

              <Can anyOf="rolecockpit:write:cockpit">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New queue</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Queue cockpit ID" value={queueForm.cockpitId} onChange={(e) => setQueueForm({ ...queueForm, cockpitId: e.target.value })} />
                      <Input label="Queue code" value={queueForm.queueCode} onChange={(e) => setQueueForm({ ...queueForm, queueCode: e.target.value })} />
                      <Input label="Queue label" value={queueForm.label} onChange={(e) => setQueueForm({ ...queueForm, label: e.target.value })} />
                      <Input label="Queue source URL" value={queueForm.sourceUrl} onChange={(e) => setQueueForm({ ...queueForm, sourceUrl: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Queue filter JSON"
                      rows={2}
                      value={queueForm.filterJson}
                      onChange={(e) => setQueueForm({ ...queueForm, filterJson: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'queue' || !queueForm.queueCode.trim() || !queueForm.label.trim() || !queueForm.sourceUrl.trim()}
                        onClick={() => void createQueue()}
                      >
                        Create queue
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="metrics">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Label</TableHead>
                      <TableHead>Source URL</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {metrics.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No metrics configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {metrics.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.metricCode}</TableCell>
                        <TableCell>{row.label}</TableCell>
                        <TableCell>{row.sourceUrl}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="rolecockpit:write:cockpit">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `metric-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/role-cockpits/metrics/${row.id}/status`,
                                  `metric-${row.id}`,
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

              <Can anyOf="rolecockpit:write:cockpit">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New metric</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Metric cockpit ID" value={metricForm.cockpitId} onChange={(e) => setMetricForm({ ...metricForm, cockpitId: e.target.value })} />
                      <Input label="Metric code" value={metricForm.metricCode} onChange={(e) => setMetricForm({ ...metricForm, metricCode: e.target.value })} />
                      <Input label="Metric label" value={metricForm.label} onChange={(e) => setMetricForm({ ...metricForm, label: e.target.value })} />
                      <Input label="Metric source URL" value={metricForm.sourceUrl} onChange={(e) => setMetricForm({ ...metricForm, sourceUrl: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'metric' || !metricForm.metricCode.trim() || !metricForm.label.trim() || !metricForm.sourceUrl.trim()}
                        onClick={() => void createMetric()}
                      >
                        Create metric
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="preferences">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>User</TableHead>
                      <TableHead>Cockpit</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {preferences.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No preferences recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {preferences.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          {row.cockpitId
                            ? (definitions.find((d) => d.id === row.cockpitId)?.name ?? row.cockpitId.slice(0, 8))
                            : '-'}
                        </TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="rolecockpit:write:cockpit">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `pref-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/role-cockpits/preferences/${row.id}/status`,
                                  `pref-${row.id}`,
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

              <Can anyOf="rolecockpit:write:cockpit">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New preference</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Preference user ID" value={preferenceForm.userId} onChange={(e) => setPreferenceForm({ ...preferenceForm, userId: e.target.value })} />
                    <Input label="Preference cockpit ID" value={preferenceForm.cockpitId} onChange={(e) => setPreferenceForm({ ...preferenceForm, cockpitId: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'preference'} onClick={() => void createPreference()}>
                      Create preference
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="shortcuts">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Role</TableHead>
                      <TableHead>Code</TableHead>
                      <TableHead>Label</TableHead>
                      <TableHead>Route</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {shortcuts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No shortcuts configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {shortcuts.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.roleCode}</TableCell>
                        <TableCell>{row.shortcutCode}</TableCell>
                        <TableCell>{row.label}</TableCell>
                        <TableCell>{row.routePath}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="rolecockpit:write:cockpit">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `sc-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/role-cockpits/shortcuts/${row.id}/status`,
                                  `sc-${row.id}`,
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

              <Can anyOf="rolecockpit:write:cockpit">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New shortcut</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Shortcut role code" value={shortcutForm.roleCode} onChange={(e) => setShortcutForm({ ...shortcutForm, roleCode: e.target.value })} />
                      <Input label="Shortcut code" value={shortcutForm.shortcutCode} onChange={(e) => setShortcutForm({ ...shortcutForm, shortcutCode: e.target.value })} />
                      <Input label="Shortcut label" value={shortcutForm.label} onChange={(e) => setShortcutForm({ ...shortcutForm, label: e.target.value })} />
                      <Input label="Shortcut route" value={shortcutForm.routePath} onChange={(e) => setShortcutForm({ ...shortcutForm, routePath: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'shortcut' || !shortcutForm.roleCode.trim() || !shortcutForm.shortcutCode.trim() || !shortcutForm.label.trim() || !shortcutForm.routePath.trim()}
                        onClick={() => void createShortcut()}
                      >
                        Create shortcut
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
