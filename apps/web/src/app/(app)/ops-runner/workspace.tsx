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

const TARGET_TYPES = ['BACKUP', 'DR', 'CHAOS', 'SIEM', 'SOC', 'WAF', 'PAM', 'VAPT'];

interface RunnerTarget {
  id: string;
  targetCode: string;
  name: string;
  targetType: string;
  endpointUrl: string | null;
  authRef: string | null;
  status: string;
}

interface RunnerJob {
  id: string;
  jobCode: string;
  jobName: string;
  targetId: string | null;
  jobType: string;
  payloadJson: string | null;
  status: string;
  requestedAt: string | null;
  startedAt: string | null;
  completedAt: string | null;
}

interface RunnerStep {
  id: string;
  jobId: string | null;
  stepOrder: number;
  stepName: string;
  status: string;
  output: string | null;
  startedAt: string | null;
  completedAt: string | null;
}

interface RunnerCallback {
  id: string;
  jobId: string | null;
  callbackRef: string | null;
  payload: string | null;
  status: string;
  receivedAt: string | null;
}

interface RunnerSchedule {
  id: string;
  jobCode: string;
  cronExpr: string | null;
  status: string;
  lastRunAt: string | null;
}

interface RunnerEvidence {
  id: string;
  jobId: string | null;
  evidenceType: string;
  evidenceRef: string | null;
  status: string;
  attachedAt: string | null;
}

interface Summary {
  activeTargets: number;
  queuedJobs: number;
  runningJobs: number;
  completedJobs: number;
  failedJobs: number;
  pendingSteps: number;
  activeSchedules: number;
  attachedEvidence: number;
}

const emptyTargetForm = { targetCode: '', name: '', targetType: 'BACKUP', endpointUrl: '', authRef: '' };
const emptyJobForm = { jobCode: '', jobName: '', targetId: '', jobType: 'BACKUP', payloadJson: '' };
const emptyStepForm = { jobId: '', stepOrder: '1', stepName: '' };
const emptyCallbackForm = { jobId: '', callbackRef: '', payload: '' };
const emptyScheduleForm = { jobCode: '', cronExpr: '' };
const emptyEvidenceForm = { jobId: '', evidenceType: '', evidenceRef: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['COMPLETED', 'ACTIVE', 'PROCESSED', 'VERIFIED'].includes(upper)) return 'success';
  if (['FAILED', 'CANCELLED', 'INACTIVE'].includes(upper)) return 'critical';
  if (['PENDING', 'QUEUED', 'RECEIVED', 'ATTACHED'].includes(upper)) return 'warning';
  if (['RUNNING'].includes(upper)) return 'information';
  return 'neutral';
}

export function OpsRunnerWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('targets');
  const [targets, setTargets] = useState<RunnerTarget[]>([]);
  const [jobs, setJobs] = useState<RunnerJob[]>([]);
  const [steps, setSteps] = useState<RunnerStep[]>([]);
  const [callbacks, setCallbacks] = useState<RunnerCallback[]>([]);
  const [schedules, setSchedules] = useState<RunnerSchedule[]>([]);
  const [evidence, setEvidence] = useState<RunnerEvidence[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [targetForm, setTargetForm] = useState(emptyTargetForm);
  const [jobForm, setJobForm] = useState(emptyJobForm);
  const [stepForm, setStepForm] = useState(emptyStepForm);
  const [callbackForm, setCallbackForm] = useState(emptyCallbackForm);
  const [scheduleForm, setScheduleForm] = useState(emptyScheduleForm);
  const [evidenceForm, setEvidenceForm] = useState(emptyEvidenceForm);

  const load = useCallback(async () => {
    try {
      const [tg, jb, st, cb, sc, ev, sum] = await Promise.all([
        apiFetch<RunnerTarget[]>('/ops-runner/targets').catch(() => [] as RunnerTarget[]),
        apiFetch<RunnerJob[]>('/ops-runner/jobs').catch(() => [] as RunnerJob[]),
        apiFetch<RunnerStep[]>('/ops-runner/steps').catch(() => [] as RunnerStep[]),
        apiFetch<RunnerCallback[]>('/ops-runner/callbacks').catch(() => [] as RunnerCallback[]),
        apiFetch<RunnerSchedule[]>('/ops-runner/schedules').catch(() => [] as RunnerSchedule[]),
        apiFetch<RunnerEvidence[]>('/ops-runner/evidence').catch(() => [] as RunnerEvidence[]),
        apiFetch<Summary>('/ops-runner/summary').catch(() => null),
      ]);
      setTargets(Array.isArray(tg) ? tg : []);
      setJobs(Array.isArray(jb) ? jb : []);
      setSteps(Array.isArray(st) ? st : []);
      setCallbacks(Array.isArray(cb) ? cb : []);
      setSchedules(Array.isArray(sc) ? sc : []);
      setEvidence(Array.isArray(ev) ? ev : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load operations runner workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['opsrunner'], load);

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

  async function createTarget() {
    const ok = await act('/ops-runner/targets', 'target', {
      targetCode: targetForm.targetCode,
      name: targetForm.name,
      targetType: targetForm.targetType,
      endpointUrl: targetForm.endpointUrl || null,
      authRef: targetForm.authRef || null,
    });
    if (ok) {
      setTargetForm(emptyTargetForm);
      setNotice('Target registered.');
    }
  }

  async function createJob() {
    const ok = await act('/ops-runner/jobs', 'job', {
      jobCode: jobForm.jobCode,
      jobName: jobForm.jobName,
      targetId: jobForm.targetId || null,
      jobType: jobForm.jobType,
      payloadJson: jobForm.payloadJson || null,
    });
    if (ok) {
      setJobForm(emptyJobForm);
      setNotice('Job queued.');
    }
  }

  async function createStep() {
    const ok = await act('/ops-runner/steps', 'step', {
      jobId: stepForm.jobId || null,
      stepOrder: Number(stepForm.stepOrder),
      stepName: stepForm.stepName,
    });
    if (ok) {
      setStepForm(emptyStepForm);
      setNotice('Step added.');
    }
  }

  async function createCallback() {
    const ok = await act('/ops-runner/callbacks', 'callback', {
      jobId: callbackForm.jobId || null,
      callbackRef: callbackForm.callbackRef || null,
      payload: callbackForm.payload || null,
    });
    if (ok) {
      setCallbackForm(emptyCallbackForm);
      setNotice('Callback recorded.');
    }
  }

  async function createSchedule() {
    const ok = await act('/ops-runner/schedules', 'schedule', {
      jobCode: scheduleForm.jobCode,
      cronExpr: scheduleForm.cronExpr || null,
    });
    if (ok) {
      setScheduleForm(emptyScheduleForm);
      setNotice('Schedule saved.');
    }
  }

  async function createEvidence() {
    const ok = await act('/ops-runner/evidence', 'evidence', {
      jobId: evidenceForm.jobId || null,
      evidenceType: evidenceForm.evidenceType,
      evidenceRef: evidenceForm.evidenceRef || null,
    });
    if (ok) {
      setEvidenceForm(emptyEvidenceForm);
      setNotice('Evidence attached.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active targets', value: String(summary.activeTargets ?? 0) },
        { label: 'Queued jobs', value: String(summary.queuedJobs ?? 0) },
        { label: 'Running jobs', value: String(summary.runningJobs ?? 0) },
        { label: 'Completed jobs', value: String(summary.completedJobs ?? 0) },
        { label: 'Failed jobs', value: String(summary.failedJobs ?? 0) },
        { label: 'Pending steps', value: String(summary.pendingSteps ?? 0) },
        { label: 'Active schedules', value: String(summary.activeSchedules ?? 0) },
        { label: 'Attached evidence', value: String(summary.attachedEvidence ?? 0) },
      ]
    : [];

  const jobIdInput = (
    label: string,
    value: string,
    onChange: (value: string) => void,
  ) => (
    <Select label={label} value={value} onChange={(e) => onChange(e.target.value)}>
      <option value="">None</option>
      {jobs.map((j) => (
        <option key={j.id} value={j.id}>
          {j.jobCode} - {j.jobName}
        </option>
      ))}
    </Select>
  );

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Operations Runner')}
        description="Backup, DR, chaos and security tool execution: targets, jobs, steps, callbacks, schedules and evidence."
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
            <TabsTrigger value="targets">Targets</TabsTrigger>
            <TabsTrigger value="jobs">Jobs</TabsTrigger>
            <TabsTrigger value="steps">Steps</TabsTrigger>
            <TabsTrigger value="callbacks">Callbacks</TabsTrigger>
            <TabsTrigger value="schedules">Schedules</TabsTrigger>
            <TabsTrigger value="evidence">Evidence</TabsTrigger>
          </TabsList>

          <TabsContent value="targets">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Endpoint</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {targets.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No runner targets registered.</TableCell>
                      </TableRow>
                    ) : null}
                    {targets.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.targetCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.targetType}</TableCell>
                        <TableCell>{row.endpointUrl ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="opsrunner:write:runner">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `target-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/ops-runner/targets/${row.id}/status`,
                                  `target-${row.id}`,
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

              <Can anyOf="opsrunner:write:runner">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Register target</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Target code" value={targetForm.targetCode} onChange={(e) => setTargetForm({ ...targetForm, targetCode: e.target.value })} />
                      <Input label="Target name" value={targetForm.name} onChange={(e) => setTargetForm({ ...targetForm, name: e.target.value })} />
                      <Select label="Target type" value={targetForm.targetType} onChange={(e) => setTargetForm({ ...targetForm, targetType: e.target.value })}>
                        {TARGET_TYPES.map((type) => (
                          <option key={type} value={type}>
                            {type}
                          </option>
                        ))}
                      </Select>
                      <Input label="Endpoint URL" value={targetForm.endpointUrl} onChange={(e) => setTargetForm({ ...targetForm, endpointUrl: e.target.value })} />
                      <Input label="Auth reference" value={targetForm.authRef} onChange={(e) => setTargetForm({ ...targetForm, authRef: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'target' || !targetForm.targetCode.trim() || !targetForm.name.trim()}
                        onClick={() => void createTarget()}
                      >
                        Create target
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="jobs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Requested</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {jobs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No runner jobs queued.</TableCell>
                      </TableRow>
                    ) : null}
                    {jobs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.jobCode}</TableCell>
                        <TableCell>{row.jobName}</TableCell>
                        <TableCell>{row.jobType}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.requestedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="opsrunner:execute:job">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {['QUEUED', 'RUNNING'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `job-${row.id}`}
                                    onClick={() => void act(`/ops-runner/jobs/${row.id}/status`, `job-${row.id}`, { status: 'RUNNING' }, 'PATCH')}
                                  >
                                    Start
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `job-${row.id}`}
                                    onClick={() => void act(`/ops-runner/jobs/${row.id}/status`, `job-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `job-${row.id}`}
                                    onClick={() => void act(`/ops-runner/jobs/${row.id}/status`, `job-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                  >
                                    Fail
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `job-${row.id}`}
                                    onClick={() => void act(`/ops-runner/jobs/${row.id}/status`, `job-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                  >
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

              <Can anyOf="opsrunner:execute:job">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue job</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Job code" value={jobForm.jobCode} onChange={(e) => setJobForm({ ...jobForm, jobCode: e.target.value })} />
                      <Input label="Job name" value={jobForm.jobName} onChange={(e) => setJobForm({ ...jobForm, jobName: e.target.value })} />
                      <Input label="Job type" value={jobForm.jobType} onChange={(e) => setJobForm({ ...jobForm, jobType: e.target.value })} />
                      <Select label="Job target" value={jobForm.targetId} onChange={(e) => setJobForm({ ...jobForm, targetId: e.target.value })}>
                        <option value="">None</option>
                        {targets.map((target) => (
                          <option key={target.id} value={target.id}>
                            {target.targetCode} - {target.name}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Textarea
                      aria-label="Job payload"
                      rows={2}
                      value={jobForm.payloadJson}
                      onChange={(e) => setJobForm({ ...jobForm, payloadJson: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'job' || !jobForm.jobCode.trim() || !jobForm.jobName.trim() || !jobForm.jobType.trim()}
                        onClick={() => void createJob()}
                      >
                        Create job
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
                      <TableHead>Step</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Output</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {steps.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No runner steps recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {steps.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.stepOrder}</TableCell>
                        <TableCell>{row.stepName}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.output ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="opsrunner:write:runner">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'COMPLETED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `step-${row.id}`}
                                  onClick={() => void act(`/ops-runner/steps/${row.id}/status`, `step-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete
                                </Button>
                              ) : null}
                              {row.status !== 'FAILED' && row.status !== 'SKIPPED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `step-${row.id}`}
                                    onClick={() => void act(`/ops-runner/steps/${row.id}/status`, `step-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                  >
                                    Fail
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `step-${row.id}`}
                                    onClick={() => void act(`/ops-runner/steps/${row.id}/status`, `step-${row.id}`, { status: 'SKIPPED' }, 'PATCH')}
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

              <Can anyOf="opsrunner:write:runner">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add step</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    {jobIdInput('Step job', stepForm.jobId, (value) => setStepForm({ ...stepForm, jobId: value }))}
                    <Input label="Step order" value={stepForm.stepOrder} onChange={(e) => setStepForm({ ...stepForm, stepOrder: e.target.value })} />
                    <Input label="Step name" value={stepForm.stepName} onChange={(e) => setStepForm({ ...stepForm, stepName: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'step' || !stepForm.stepName.trim() || !stepForm.stepOrder.trim()}
                      onClick={() => void createStep()}
                    >
                      Create step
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
                      <TableHead>Callback ref</TableHead>
                      <TableHead>Job</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Received at</TableHead>
                      <TableHead>Payload</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {callbacks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No callbacks received.</TableCell>
                      </TableRow>
                    ) : null}
                    {callbacks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.callbackRef ?? '-'}</TableCell>
                        <TableCell>{row.jobId ? row.jobId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.receivedAt ?? '-'}</TableCell>
                        <TableCell>{row.payload ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="opsrunner:write:runner">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record callback</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      {jobIdInput('Callback job', callbackForm.jobId, (value) => setCallbackForm({ ...callbackForm, jobId: value }))}
                      <Input label="Callback ref" value={callbackForm.callbackRef} onChange={(e) => setCallbackForm({ ...callbackForm, callbackRef: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Callback payload"
                      rows={2}
                      value={callbackForm.payload}
                      onChange={(e) => setCallbackForm({ ...callbackForm, payload: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'callback'} onClick={() => void createCallback()}>
                        Create callback
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="schedules">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Job code</TableHead>
                      <TableHead>Cron</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Last run</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {schedules.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No schedules configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {schedules.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.jobCode}</TableCell>
                        <TableCell>{row.cronExpr ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.lastRunAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="opsrunner:write:runner">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `schedule-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/ops-runner/schedules/${row.id}/status`,
                                  `schedule-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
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

              <Can anyOf="opsrunner:write:runner">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New schedule</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Schedule job code" value={scheduleForm.jobCode} onChange={(e) => setScheduleForm({ ...scheduleForm, jobCode: e.target.value })} />
                    <Input label="Cron expression" value={scheduleForm.cronExpr} onChange={(e) => setScheduleForm({ ...scheduleForm, cronExpr: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'schedule' || !scheduleForm.jobCode.trim()} onClick={() => void createSchedule()}>
                      Create schedule
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="evidence">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Type</TableHead>
                      <TableHead>Reference</TableHead>
                      <TableHead>Job</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Attached at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {evidence.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No evidence attached.</TableCell>
                      </TableRow>
                    ) : null}
                    {evidence.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.evidenceType}</TableCell>
                        <TableCell>{row.evidenceRef ?? '-'}</TableCell>
                        <TableCell>{row.jobId ? row.jobId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.attachedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="opsrunner:write:runner">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Attach evidence</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    {jobIdInput('Evidence job', evidenceForm.jobId, (value) => setEvidenceForm({ ...evidenceForm, jobId: value }))}
                    <Input label="Evidence type" value={evidenceForm.evidenceType} onChange={(e) => setEvidenceForm({ ...evidenceForm, evidenceType: e.target.value })} />
                    <Input label="Evidence reference" value={evidenceForm.evidenceRef} onChange={(e) => setEvidenceForm({ ...evidenceForm, evidenceRef: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'evidence' || !evidenceForm.evidenceType.trim()} onClick={() => void createEvidence()}>
                      Create evidence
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
