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
import { SetupWizardPanel, type SetupWizardNextStep } from '@/components/ux/setup-wizard-panel';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const CHECKLIST_CATEGORIES = ['MASTER', 'ROLE', 'PRINT', 'INTEGRATION', 'TRAINING'];

interface SetupProject {
  id: string;
  projectCode: string;
  name: string;
  status: string;
  currentStep: number;
  startedBy: string | null;
  startedAt: string | null;
  completedAt: string | null;
}

interface SetupStep {
  id: string;
  projectId: string | null;
  stepOrder: number;
  stepCode: string;
  title: string;
  routePath: string | null;
  mandatory: boolean;
  status: string;
  completedAt: string | null;
}

interface ChecklistItem {
  id: string;
  projectId: string | null;
  category: string;
  itemName: string;
  status: string;
  evidenceRef: string | null;
}

interface RoleTask {
  id: string;
  projectId: string | null;
  roleCode: string;
  taskName: string;
  status: string;
  assignedTo: string | null;
}

interface PrintTask {
  id: string;
  projectId: string | null;
  templateCode: string;
  status: string;
  configuredBy: string | null;
  configuredAt: string | null;
}

interface Readiness {
  id: string;
  projectId: string | null;
  readinessPct: number;
  blockersJson: string | null;
  status: string;
  assessedAt: string | null;
}

interface Summary {
  projects: number;
  activeProjects: number;
  completedProjects: number;
  steps: number;
  completedSteps: number;
  blockedSteps: number;
  checklistTotal: number;
  checklistCompleted: number;
  roleTasksTotal: number;
  roleTasksCompleted: number;
  printTasksTotal: number;
  printTasksCompleted: number;
  readinessStatus: string;
  readinessPct: number;
  nextStep: SetupWizardNextStep | null;
}

const emptyProjectForm = { projectCode: '', name: '' };
const emptyStepForm = { projectId: '', stepOrder: '1', stepCode: '', title: '', routePath: '', mandatory: true };
const emptyChecklistForm = { projectId: '', category: 'MASTER', itemName: '', evidenceRef: '' };
const emptyRoleTaskForm = { projectId: '', roleCode: '', taskName: '', assignedTo: '' };
const emptyPrintTaskForm = { projectId: '', templateCode: '' };
const emptyReadinessForm = { projectId: '', readinessPct: '0', blockersJson: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['COMPLETED', 'READY'].includes(upper)) return 'success';
  if (['BLOCKED'].includes(upper)) return 'critical';
  if (['PENDING', 'NOT_READY', 'DRAFT'].includes(upper)) return 'warning';
  if (['IN_PROGRESS'].includes(upper)) return 'information';
  return 'neutral';
}

export function SetupWizardWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('projects');
  const [projects, setProjects] = useState<SetupProject[]>([]);
  const [steps, setSteps] = useState<SetupStep[]>([]);
  const [checklist, setChecklist] = useState<ChecklistItem[]>([]);
  const [roleTasks, setRoleTasks] = useState<RoleTask[]>([]);
  const [printTasks, setPrintTasks] = useState<PrintTask[]>([]);
  const [readiness, setReadiness] = useState<Readiness[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [projectForm, setProjectForm] = useState(emptyProjectForm);
  const [stepForm, setStepForm] = useState(emptyStepForm);
  const [checklistForm, setChecklistForm] = useState(emptyChecklistForm);
  const [roleTaskForm, setRoleTaskForm] = useState(emptyRoleTaskForm);
  const [printTaskForm, setPrintTaskForm] = useState(emptyPrintTaskForm);
  const [readinessForm, setReadinessForm] = useState(emptyReadinessForm);

  const load = useCallback(async () => {
    try {
      const [prj, stp, chk, rtk, ptk, rdn, sum] = await Promise.all([
        apiFetch<SetupProject[]>('/setup-wizard/projects').catch(() => [] as SetupProject[]),
        apiFetch<SetupStep[]>('/setup-wizard/steps').catch(() => [] as SetupStep[]),
        apiFetch<ChecklistItem[]>('/setup-wizard/checklist').catch(() => [] as ChecklistItem[]),
        apiFetch<RoleTask[]>('/setup-wizard/role-tasks').catch(() => [] as RoleTask[]),
        apiFetch<PrintTask[]>('/setup-wizard/print-tasks').catch(() => [] as PrintTask[]),
        apiFetch<Readiness[]>('/setup-wizard/readiness').catch(() => [] as Readiness[]),
        apiFetch<Summary>('/setup-wizard/summary').catch(() => null),
      ]);
      setProjects(Array.isArray(prj) ? prj : []);
      setSteps(Array.isArray(stp) ? stp : []);
      setChecklist(Array.isArray(chk) ? chk : []);
      setRoleTasks(Array.isArray(rtk) ? rtk : []);
      setPrintTasks(Array.isArray(ptk) ? ptk : []);
      setReadiness(Array.isArray(rdn) ? rdn : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load setup wizard workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['setupwizard'], load);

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

  async function createProject() {
    const ok = await act('/setup-wizard/projects', 'project', {
      projectCode: projectForm.projectCode,
      name: projectForm.name,
    });
    if (ok) {
      setProjectForm(emptyProjectForm);
      setNotice('Setup project created.');
    }
  }

  async function createStep() {
    const ok = await act('/setup-wizard/steps', 'step', {
      projectId: stepForm.projectId || null,
      stepOrder: Number(stepForm.stepOrder),
      stepCode: stepForm.stepCode,
      title: stepForm.title,
      routePath: stepForm.routePath || null,
      mandatory: stepForm.mandatory,
    });
    if (ok) {
      setStepForm(emptyStepForm);
      setNotice('Setup step added.');
    }
  }

  async function createChecklistItem() {
    const ok = await act('/setup-wizard/checklist', 'checklist', {
      projectId: checklistForm.projectId || null,
      category: checklistForm.category,
      itemName: checklistForm.itemName,
      evidenceRef: checklistForm.evidenceRef || null,
    });
    if (ok) {
      setChecklistForm(emptyChecklistForm);
      setNotice('Checklist item added.');
    }
  }

  async function createRoleTask() {
    const ok = await act('/setup-wizard/role-tasks', 'role-task', {
      projectId: roleTaskForm.projectId || null,
      roleCode: roleTaskForm.roleCode,
      taskName: roleTaskForm.taskName,
      assignedTo: roleTaskForm.assignedTo || null,
    });
    if (ok) {
      setRoleTaskForm(emptyRoleTaskForm);
      setNotice('Role setup task added.');
    }
  }

  async function createPrintTask() {
    const ok = await act('/setup-wizard/print-tasks', 'print-task', {
      projectId: printTaskForm.projectId || null,
      templateCode: printTaskForm.templateCode,
    });
    if (ok) {
      setPrintTaskForm(emptyPrintTaskForm);
      setNotice('Print setup task added.');
    }
  }

  async function createReadiness() {
    const ok = await act('/setup-wizard/readiness', 'readiness', {
      projectId: readinessForm.projectId || null,
      readinessPct: Number(readinessForm.readinessPct || 0),
      blockersJson: readinessForm.blockersJson || null,
    });
    if (ok) {
      setReadinessForm(emptyReadinessForm);
      setNotice('Go-live readiness recorded.');
    }
  }

  const cards = summary
    ? [
        { label: 'Setup projects', value: String(summary.projects ?? 0) },
        { label: 'Active projects', value: String(summary.activeProjects ?? 0) },
        { label: 'Completed projects', value: String(summary.completedProjects ?? 0) },
        { label: 'Steps completed', value: `${summary.completedSteps ?? 0}/${summary.steps ?? 0}` },
        { label: 'Checklist completed', value: `${summary.checklistCompleted ?? 0}/${summary.checklistTotal ?? 0}` },
        { label: 'Role tasks completed', value: `${summary.roleTasksCompleted ?? 0}/${summary.roleTasksTotal ?? 0}` },
        { label: 'Print tasks completed', value: `${summary.printTasksCompleted ?? 0}/${summary.printTasksTotal ?? 0}` },
        { label: 'Go-live readiness', value: `${summary.readinessPct ?? 0}% ${summary.readinessStatus ?? 'NOT_READY'}` },
      ]
    : [];

  const checklistTotal = summary?.checklistTotal ?? checklist.length;
  const checklistCompleted = summary?.checklistCompleted ?? checklist.filter((item) => item.status === 'COMPLETED').length;

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Hospital Setup Wizard')}
        description="Configure masters, roles, print templates and go-live readiness through a guided setup checklist."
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

        <SetupWizardPanel
          steps={steps}
          checklistTotal={checklistTotal}
          checklistCompleted={checklistCompleted}
          readinessPct={Number(summary?.readinessPct ?? 0)}
          readinessStatus={summary?.readinessStatus ?? 'NOT_READY'}
          nextStep={summary?.nextStep ?? null}
          onNextStep={() => setTab('steps')}
        />

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="projects">Projects</TabsTrigger>
            <TabsTrigger value="steps">Steps</TabsTrigger>
            <TabsTrigger value="checklist">Checklist</TabsTrigger>
            <TabsTrigger value="role-tasks">Role tasks</TabsTrigger>
            <TabsTrigger value="print-tasks">Print tasks</TabsTrigger>
            <TabsTrigger value="readiness">Go-live readiness</TabsTrigger>
          </TabsList>

          <TabsContent value="projects">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Current step</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Started at</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {projects.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No setup projects yet.</TableCell>
                      </TableRow>
                    ) : null}
                    {projects.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.projectCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.currentStep}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.startedAt ?? '-'}</TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="setupwizard:write:setup">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `project-${row.id}`}
                                  onClick={() => void act(`/setup-wizard/projects/${row.id}/status`, `project-${row.id}`, { status: 'IN_PROGRESS' }, 'PATCH')}
                                >
                                  Start project
                                </Button>
                              ) : null}
                              {row.status !== 'COMPLETED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `project-${row.id}`}
                                  onClick={() => void act(`/setup-wizard/projects/${row.id}/status`, `project-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete project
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

              <Can anyOf="setupwizard:write:setup">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New setup project</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Project code" value={projectForm.projectCode} onChange={(e) => setProjectForm({ ...projectForm, projectCode: e.target.value })} />
                      <Input label="Project name" value={projectForm.name} onChange={(e) => setProjectForm({ ...projectForm, name: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'project' || !projectForm.projectCode.trim() || !projectForm.name.trim()}
                        onClick={() => void createProject()}
                      >
                        Create project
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
                      <TableHead>Step code</TableHead>
                      <TableHead>Title</TableHead>
                      <TableHead>Route</TableHead>
                      <TableHead>Mandatory</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {steps.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No setup steps yet.</TableCell>
                      </TableRow>
                    ) : null}
                    {steps.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.stepOrder}</TableCell>
                        <TableCell>{row.stepCode}</TableCell>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.routePath ?? '-'}</TableCell>
                        <TableCell>{row.mandatory ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="setupwizard:write:setup">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `step-${row.id}`}
                                  onClick={() => void act(`/setup-wizard/steps/${row.id}/status`, `step-${row.id}`, { status: 'IN_PROGRESS' }, 'PATCH')}
                                >
                                  Start step
                                </Button>
                              ) : null}
                              {row.status === 'IN_PROGRESS' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `step-${row.id}`}
                                  onClick={() => void act(`/setup-wizard/steps/${row.id}/status`, `step-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete step
                                </Button>
                              ) : null}
                              {row.status === 'COMPLETED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `step-${row.id}`}
                                  onClick={() => void act(`/setup-wizard/steps/${row.id}/status`, `step-${row.id}`, { status: 'PENDING' }, 'PATCH')}
                                >
                                  Reopen step
                                </Button>
                              ) : null}
                              {['PENDING', 'IN_PROGRESS'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `step-${row.id}`}
                                  onClick={() => void act(`/setup-wizard/steps/${row.id}/status`, `step-${row.id}`, { status: 'BLOCKED' }, 'PATCH')}
                                >
                                  Block step
                                </Button>
                              ) : null}
                              {row.status === 'BLOCKED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `step-${row.id}`}
                                  onClick={() => void act(`/setup-wizard/steps/${row.id}/status`, `step-${row.id}`, { status: 'IN_PROGRESS' }, 'PATCH')}
                                >
                                  Resume step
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

              <Can anyOf="setupwizard:write:setup">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add setup step</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Step project ID" value={stepForm.projectId} onChange={(e) => setStepForm({ ...stepForm, projectId: e.target.value })} />
                      <Input label="Step order" type="number" value={stepForm.stepOrder} onChange={(e) => setStepForm({ ...stepForm, stepOrder: e.target.value })} />
                      <Input label="Step code" value={stepForm.stepCode} onChange={(e) => setStepForm({ ...stepForm, stepCode: e.target.value })} />
                      <Input label="Step title" value={stepForm.title} onChange={(e) => setStepForm({ ...stepForm, title: e.target.value })} />
                      <Input label="Route path" value={stepForm.routePath} onChange={(e) => setStepForm({ ...stepForm, routePath: e.target.value })} />
                    </div>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input
                        type="checkbox"
                        checked={stepForm.mandatory}
                        onChange={(e) => setStepForm({ ...stepForm, mandatory: e.target.checked })}
                      />
                      Mandatory step
                    </label>
                    <div>
                      <Button
                        disabled={busy === 'step' || !stepForm.stepCode.trim() || !stepForm.title.trim() || !stepForm.stepOrder}
                        onClick={() => void createStep()}
                      >
                        Add step
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="checklist">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Category</TableHead>
                      <TableHead>Item</TableHead>
                      <TableHead>Evidence</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {checklist.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No checklist items yet.</TableCell>
                      </TableRow>
                    ) : null}
                    {checklist.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.category}</TableCell>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>{row.evidenceRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="setupwizard:write:setup">
                            {row.status === 'PENDING' ? (
                              <Button
                                size="sm"
                                disabled={busy === `checklist-${row.id}`}
                                onClick={() => void act(`/setup-wizard/checklist/${row.id}/status`, `checklist-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                              >
                                Complete item
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `checklist-${row.id}`}
                                onClick={() => void act(`/setup-wizard/checklist/${row.id}/status`, `checklist-${row.id}`, { status: 'PENDING' }, 'PATCH')}
                              >
                                Reopen item
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="setupwizard:write:setup">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add checklist item</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Checklist project ID" value={checklistForm.projectId} onChange={(e) => setChecklistForm({ ...checklistForm, projectId: e.target.value })} />
                      <Select label="Checklist category" value={checklistForm.category} onChange={(e) => setChecklistForm({ ...checklistForm, category: e.target.value })}>
                        {CHECKLIST_CATEGORIES.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Input label="Checklist item name" value={checklistForm.itemName} onChange={(e) => setChecklistForm({ ...checklistForm, itemName: e.target.value })} />
                      <Input label="Evidence reference" value={checklistForm.evidenceRef} onChange={(e) => setChecklistForm({ ...checklistForm, evidenceRef: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'checklist' || !checklistForm.itemName.trim()}
                        onClick={() => void createChecklistItem()}
                      >
                        Add checklist item
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="role-tasks">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Role code</TableHead>
                      <TableHead>Task</TableHead>
                      <TableHead>Assigned to</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {roleTasks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No role setup tasks yet.</TableCell>
                      </TableRow>
                    ) : null}
                    {roleTasks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.roleCode}</TableCell>
                        <TableCell>{row.taskName}</TableCell>
                        <TableCell>{row.assignedTo ? row.assignedTo.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="setupwizard:write:setup">
                            {row.status === 'PENDING' ? (
                              <Button
                                size="sm"
                                disabled={busy === `role-task-${row.id}`}
                                onClick={() => void act(`/setup-wizard/role-tasks/${row.id}/status`, `role-task-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                              >
                                Complete role task
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `role-task-${row.id}`}
                                onClick={() => void act(`/setup-wizard/role-tasks/${row.id}/status`, `role-task-${row.id}`, { status: 'PENDING' }, 'PATCH')}
                              >
                                Reopen role task
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="setupwizard:write:setup">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add role setup task</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Role task project ID" value={roleTaskForm.projectId} onChange={(e) => setRoleTaskForm({ ...roleTaskForm, projectId: e.target.value })} />
                      <Input label="Role code" value={roleTaskForm.roleCode} onChange={(e) => setRoleTaskForm({ ...roleTaskForm, roleCode: e.target.value })} />
                      <Input label="Role task name" value={roleTaskForm.taskName} onChange={(e) => setRoleTaskForm({ ...roleTaskForm, taskName: e.target.value })} />
                      <Input label="Assigned to user ID" value={roleTaskForm.assignedTo} onChange={(e) => setRoleTaskForm({ ...roleTaskForm, assignedTo: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'role-task' || !roleTaskForm.roleCode.trim() || !roleTaskForm.taskName.trim()}
                        onClick={() => void createRoleTask()}
                      >
                        Add role task
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="print-tasks">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Template code</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Configured by</TableHead>
                      <TableHead>Configured at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {printTasks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No print setup tasks yet.</TableCell>
                      </TableRow>
                    ) : null}
                    {printTasks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.templateCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.configuredBy ? row.configuredBy.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.configuredAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="setupwizard:write:setup">
                            {row.status === 'PENDING' ? (
                              <Button
                                size="sm"
                                disabled={busy === `print-task-${row.id}`}
                                onClick={() => void act(`/setup-wizard/print-tasks/${row.id}/status`, `print-task-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                              >
                                Mark print ready
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `print-task-${row.id}`}
                                onClick={() => void act(`/setup-wizard/print-tasks/${row.id}/status`, `print-task-${row.id}`, { status: 'PENDING' }, 'PATCH')}
                              >
                                Reopen print task
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="setupwizard:write:setup">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add print setup task</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Print task project ID" value={printTaskForm.projectId} onChange={(e) => setPrintTaskForm({ ...printTaskForm, projectId: e.target.value })} />
                      <Input label="Print template code" value={printTaskForm.templateCode} onChange={(e) => setPrintTaskForm({ ...printTaskForm, templateCode: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'print-task' || !printTaskForm.templateCode.trim()}
                        onClick={() => void createPrintTask()}
                      >
                        Add print task
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="readiness">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Readiness %</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Blockers</TableHead>
                      <TableHead>Assessed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {readiness.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No go-live readiness assessments yet.</TableCell>
                      </TableRow>
                    ) : null}
                    {readiness.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.readinessPct}%</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.blockersJson ?? '-'}</TableCell>
                        <TableCell>{row.assessedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="setupwizard:manage:golive">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'READY' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `readiness-${row.id}`}
                                  onClick={() => void act(`/setup-wizard/readiness/${row.id}/status`, `readiness-${row.id}`, { status: 'READY' }, 'PATCH')}
                                >
                                  Mark ready
                                </Button>
                              ) : null}
                              {row.status !== 'BLOCKED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `readiness-${row.id}`}
                                  onClick={() => void act(`/setup-wizard/readiness/${row.id}/status`, `readiness-${row.id}`, { status: 'BLOCKED' }, 'PATCH')}
                                >
                                  Mark blocked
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

              <Can anyOf="setupwizard:manage:golive">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record go-live readiness</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Readiness project ID" value={readinessForm.projectId} onChange={(e) => setReadinessForm({ ...readinessForm, projectId: e.target.value })} />
                      <Input label="Readiness %" type="number" value={readinessForm.readinessPct} onChange={(e) => setReadinessForm({ ...readinessForm, readinessPct: e.target.value })} />
                      <Input label="Readiness blockers" value={readinessForm.blockersJson} onChange={(e) => setReadinessForm({ ...readinessForm, blockersJson: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'readiness'} onClick={() => void createReadiness()}>
                        Record readiness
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
