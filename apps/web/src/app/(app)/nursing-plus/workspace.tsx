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

const SHIFTS = ['MORNING', 'EVENING', 'NIGHT'];
const TASK_TYPES = ['MEDICATION', 'VITALS', 'DRESSING', 'ASSESSMENT', 'COLLECTION', 'OTHER'];
const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
const ACUITY_LEVELS = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
const QUALITY_RESULTS = ['PASS', 'FAIL'];

interface ShiftCensus {
  id: string;
  ward: string;
  shift: string;
  censusDate: string;
  totalBeds: number;
  occupiedBeds: number;
  admissions: number;
  discharges: number;
  transfers: number;
  status: string;
  submittedBy: string | null;
  submittedAt: string | null;
}

interface NursingTask {
  id: string;
  patientId: string | null;
  ward: string | null;
  taskType: string;
  title: string;
  dueAt: string | null;
  priority: string;
  status: string;
  assignedTo: string | null;
  completedAt: string | null;
}

interface PatientAssignment {
  id: string;
  patientId: string;
  ward: string;
  bedCode: string | null;
  nurseName: string;
  shift: string;
  acuity: string;
  status: string;
  assignedAt: string | null;
}

interface AcuityScore {
  id: string;
  patientId: string;
  ward: string | null;
  score: number;
  level: string;
  status: string;
  recordedBy: string | null;
  recordedAt: string | null;
}

interface HandoverItem {
  id: string;
  patientId: string | null;
  ward: string;
  shift: string;
  summary: string | null;
  status: string;
  acceptedBy: string | null;
  acceptedAt: string | null;
}

interface BedTurnoverTask {
  id: string;
  ward: string;
  bedCode: string;
  priority: string;
  status: string;
  assignedTo: string | null;
  completedAt: string | null;
}

interface QualityCheck {
  id: string;
  ward: string;
  checkType: string;
  result: string;
  status: string;
  checkedBy: string | null;
  checkedAt: string | null;
}

interface Summary {
  submittedCensus: number;
  openTasks: number;
  escalatedTasks: number;
  activeAssignments: number;
  highAcuityPatients: number;
  pendingHandovers: number;
  pendingBedTurnover: number;
  qualityActions: number;
}

const emptyCensusForm = {
  ward: '',
  shift: 'MORNING',
  censusDate: '',
  totalBeds: '',
  occupiedBeds: '',
  admissions: '0',
  discharges: '0',
  transfers: '0',
};
const emptyTaskForm = {
  patientId: '',
  ward: '',
  taskType: 'VITALS',
  title: '',
  dueAt: '',
  priority: 'MEDIUM',
  assignedTo: '',
};
const emptyAssignmentForm = {
  patientId: '',
  ward: '',
  bedCode: '',
  nurseName: '',
  shift: 'MORNING',
  acuity: 'MEDIUM',
};
const emptyAcuityForm = { patientId: '', ward: '', score: '', level: 'MEDIUM', recordedBy: '' };
const emptyHandoverForm = { patientId: '', ward: '', shift: 'MORNING', summary: '' };
const emptyTurnoverForm = { ward: '', bedCode: '', priority: 'HIGH' };
const emptyQualityForm = { ward: '', checkType: '', result: 'PASS', checkedBy: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['APPROVED', 'SUBMITTED', 'DONE', 'ACTIVE', 'REVIEWED', 'ACCEPTED', 'COMPLETED', 'RECORDED', 'PASS'].includes(upper)) {
    return 'success';
  }
  if (['ESCALATED', 'REJECTED', 'ACTION_REQUIRED', 'FAIL', 'CRITICAL', 'RELEASED'].includes(upper)) return 'critical';
  if (['DRAFT', 'PENDING', 'OPEN'].includes(upper)) return 'warning';
  if (['IN_PROGRESS', 'HIGH'].includes(upper)) return 'information';
  return 'neutral';
}

export function NursingPlusWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('census');
  const [census, setCensus] = useState<ShiftCensus[]>([]);
  const [tasks, setTasks] = useState<NursingTask[]>([]);
  const [assignments, setAssignments] = useState<PatientAssignment[]>([]);
  const [acuity, setAcuity] = useState<AcuityScore[]>([]);
  const [handovers, setHandovers] = useState<HandoverItem[]>([]);
  const [turnover, setTurnover] = useState<BedTurnoverTask[]>([]);
  const [quality, setQuality] = useState<QualityCheck[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [censusForm, setCensusForm] = useState(emptyCensusForm);
  const [taskForm, setTaskForm] = useState(emptyTaskForm);
  const [assignmentForm, setAssignmentForm] = useState(emptyAssignmentForm);
  const [acuityForm, setAcuityForm] = useState(emptyAcuityForm);
  const [handoverForm, setHandoverForm] = useState(emptyHandoverForm);
  const [turnoverForm, setTurnoverForm] = useState(emptyTurnoverForm);
  const [qualityForm, setQualityForm] = useState(emptyQualityForm);

  const load = useCallback(async () => {
    try {
      const [ce, ta, asg, ac, ho, bt, qc, sum] = await Promise.all([
        apiFetch<ShiftCensus[]>('/nursing-plus/census').catch(() => [] as ShiftCensus[]),
        apiFetch<NursingTask[]>('/nursing-plus/tasks').catch(() => [] as NursingTask[]),
        apiFetch<PatientAssignment[]>('/nursing-plus/assignments').catch(() => [] as PatientAssignment[]),
        apiFetch<AcuityScore[]>('/nursing-plus/acuity').catch(() => [] as AcuityScore[]),
        apiFetch<HandoverItem[]>('/nursing-plus/handovers').catch(() => [] as HandoverItem[]),
        apiFetch<BedTurnoverTask[]>('/nursing-plus/bed-turnover').catch(() => [] as BedTurnoverTask[]),
        apiFetch<QualityCheck[]>('/nursing-plus/quality-checks').catch(() => [] as QualityCheck[]),
        apiFetch<Summary>('/nursing-plus/summary').catch(() => null),
      ]);
      setCensus(Array.isArray(ce) ? ce : []);
      setTasks(Array.isArray(ta) ? ta : []);
      setAssignments(Array.isArray(asg) ? asg : []);
      setAcuity(Array.isArray(ac) ? ac : []);
      setHandovers(Array.isArray(ho) ? ho : []);
      setTurnover(Array.isArray(bt) ? bt : []);
      setQuality(Array.isArray(qc) ? qc : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load nursing plus workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['nurseplus'], load);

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

  async function createCensus() {
    const ok = await act('/nursing-plus/census', 'census', {
      ward: censusForm.ward,
      shift: censusForm.shift,
      censusDate: censusForm.censusDate,
      totalBeds: Number(censusForm.totalBeds),
      occupiedBeds: Number(censusForm.occupiedBeds),
      admissions: Number(censusForm.admissions || 0),
      discharges: Number(censusForm.discharges || 0),
      transfers: Number(censusForm.transfers || 0),
    });
    if (ok) {
      setCensusForm(emptyCensusForm);
      setNotice('Shift census saved.');
    }
  }

  async function createTask() {
    const ok = await act('/nursing-plus/tasks', 'task', {
      patientId: taskForm.patientId || null,
      ward: taskForm.ward || null,
      taskType: taskForm.taskType,
      title: taskForm.title,
      dueAt: taskForm.dueAt ? new Date(taskForm.dueAt).toISOString() : null,
      priority: taskForm.priority,
      assignedTo: taskForm.assignedTo || null,
    });
    if (ok) {
      setTaskForm(emptyTaskForm);
      setNotice('Nursing task created.');
    }
  }

  async function createAssignment() {
    const ok = await act('/nursing-plus/assignments', 'assignment', {
      patientId: assignmentForm.patientId,
      ward: assignmentForm.ward,
      bedCode: assignmentForm.bedCode || null,
      nurseName: assignmentForm.nurseName,
      shift: assignmentForm.shift,
      acuity: assignmentForm.acuity,
    });
    if (ok) {
      setAssignmentForm(emptyAssignmentForm);
      setNotice('Patient assignment created.');
    }
  }

  async function createAcuity() {
    const ok = await act('/nursing-plus/acuity', 'acuity', {
      patientId: acuityForm.patientId,
      ward: acuityForm.ward || null,
      score: Number(acuityForm.score),
      level: acuityForm.level,
      recordedBy: acuityForm.recordedBy || null,
    });
    if (ok) {
      setAcuityForm(emptyAcuityForm);
      setNotice('Acuity score recorded.');
    }
  }

  async function createHandover() {
    const ok = await act('/nursing-plus/handovers', 'handover', {
      patientId: handoverForm.patientId || null,
      ward: handoverForm.ward,
      shift: handoverForm.shift,
      summary: handoverForm.summary || null,
    });
    if (ok) {
      setHandoverForm(emptyHandoverForm);
      setNotice('Handover item created.');
    }
  }

  async function createTurnover() {
    const ok = await act('/nursing-plus/bed-turnover', 'turnover', {
      ward: turnoverForm.ward,
      bedCode: turnoverForm.bedCode,
      priority: turnoverForm.priority,
    });
    if (ok) {
      setTurnoverForm(emptyTurnoverForm);
      setNotice('Bed turnover task created.');
    }
  }

  async function createQuality() {
    const ok = await act('/nursing-plus/quality-checks', 'quality', {
      ward: qualityForm.ward,
      checkType: qualityForm.checkType,
      result: qualityForm.result,
      checkedBy: qualityForm.checkedBy || null,
    });
    if (ok) {
      setQualityForm(emptyQualityForm);
      setNotice('Quality check recorded.');
    }
  }

  const cards = summary
    ? [
        { label: 'Submitted census', value: String(summary.submittedCensus ?? 0) },
        { label: 'Open tasks', value: String(summary.openTasks ?? 0) },
        { label: 'Escalated tasks', value: String(summary.escalatedTasks ?? 0) },
        { label: 'Active assignments', value: String(summary.activeAssignments ?? 0) },
        { label: 'High acuity patients', value: String(summary.highAcuityPatients ?? 0) },
        { label: 'Pending handovers', value: String(summary.pendingHandovers ?? 0) },
        { label: 'Pending bed turnover', value: String(summary.pendingBedTurnover ?? 0) },
        { label: 'Quality actions', value: String(summary.qualityActions ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Nursing Plus')}
        description="Ward shift census, nursing tasks, patient assignments, acuity, handovers, bed turnover and quality checks."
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
            <TabsTrigger value="census">Shift census</TabsTrigger>
            <TabsTrigger value="tasks">Tasks</TabsTrigger>
            <TabsTrigger value="assignments">Assignments</TabsTrigger>
            <TabsTrigger value="acuity">Acuity</TabsTrigger>
            <TabsTrigger value="handovers">Handovers</TabsTrigger>
            <TabsTrigger value="turnover">Bed turnover</TabsTrigger>
            <TabsTrigger value="quality">Quality checks</TabsTrigger>
          </TabsList>

          <TabsContent value="census">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Ward</TableHead>
                      <TableHead>Shift</TableHead>
                      <TableHead>Date</TableHead>
                      <TableHead>Beds</TableHead>
                      <TableHead>Occupied</TableHead>
                      <TableHead>Adm / Dis / Trf</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {census.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No shift census recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {census.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.ward}</TableCell>
                        <TableCell>{row.shift}</TableCell>
                        <TableCell>{row.censusDate}</TableCell>
                        <TableCell>{row.totalBeds}</TableCell>
                        <TableCell>{row.occupiedBeds}</TableCell>
                        <TableCell>
                          {row.admissions} / {row.discharges} / {row.transfers}
                        </TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="nurseplus:manage:census">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `census-${row.id}`}
                                  onClick={() => void act(`/nursing-plus/census/${row.id}/status`, `census-${row.id}`, { status: 'SUBMITTED' }, 'PATCH')}
                                >
                                  Submit
                                </Button>
                              ) : null}
                              {row.status === 'SUBMITTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `census-${row.id}`}
                                  onClick={() => void act(`/nursing-plus/census/${row.id}/status`, `census-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                >
                                  Approve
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

              <Can anyOf="nurseplus:manage:census">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New shift census</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Census ward" value={censusForm.ward} onChange={(e) => setCensusForm({ ...censusForm, ward: e.target.value })} />
                      <Select label="Census shift" value={censusForm.shift} onChange={(e) => setCensusForm({ ...censusForm, shift: e.target.value })}>
                        {SHIFTS.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                      <Input
                        label="Census date"
                        type="date"
                        value={censusForm.censusDate}
                        onChange={(e) => setCensusForm({ ...censusForm, censusDate: e.target.value })}
                      />
                      <Input label="Total beds" value={censusForm.totalBeds} onChange={(e) => setCensusForm({ ...censusForm, totalBeds: e.target.value })} />
                      <Input label="Occupied beds" value={censusForm.occupiedBeds} onChange={(e) => setCensusForm({ ...censusForm, occupiedBeds: e.target.value })} />
                      <Input label="Admissions" value={censusForm.admissions} onChange={(e) => setCensusForm({ ...censusForm, admissions: e.target.value })} />
                      <Input label="Discharges" value={censusForm.discharges} onChange={(e) => setCensusForm({ ...censusForm, discharges: e.target.value })} />
                      <Input label="Transfers" value={censusForm.transfers} onChange={(e) => setCensusForm({ ...censusForm, transfers: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'census' ||
                          !censusForm.ward.trim() ||
                          !censusForm.censusDate ||
                          !censusForm.totalBeds.trim() ||
                          !censusForm.occupiedBeds.trim()
                        }
                        onClick={() => void createCensus()}
                      >
                        Create census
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
                      <TableHead>Title</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Ward</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Due</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {tasks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No nursing tasks.</TableCell>
                      </TableRow>
                    ) : null}
                    {tasks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.taskType}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.ward ?? '-'}</TableCell>
                        <TableCell>{row.priority}</TableCell>
                        <TableCell>{row.dueAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="nurseplus:write:ward">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `task-${row.id}`}
                                  onClick={() => void act(`/nursing-plus/tasks/${row.id}/status`, `task-${row.id}`, { status: 'IN_PROGRESS' }, 'PATCH')}
                                >
                                  Start
                                </Button>
                              ) : null}
                              {['OPEN', 'IN_PROGRESS'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `task-${row.id}`}
                                    onClick={() => void act(`/nursing-plus/tasks/${row.id}/status`, `task-${row.id}`, { status: 'DONE' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `task-${row.id}`}
                                    onClick={() => void act(`/nursing-plus/tasks/${row.id}/status`, `task-${row.id}`, { status: 'ESCALATED' }, 'PATCH')}
                                  >
                                    Escalate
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

              <Can anyOf="nurseplus:write:ward">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New nursing task</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Task patient ID" value={taskForm.patientId} onChange={(e) => setTaskForm({ ...taskForm, patientId: e.target.value })} />
                      <Input label="Task ward" value={taskForm.ward} onChange={(e) => setTaskForm({ ...taskForm, ward: e.target.value })} />
                      <Select label="Task type" value={taskForm.taskType} onChange={(e) => setTaskForm({ ...taskForm, taskType: e.target.value })}>
                        {TASK_TYPES.map((ty) => (
                          <option key={ty} value={ty}>
                            {ty}
                          </option>
                        ))}
                      </Select>
                      <Input label="Task title" value={taskForm.title} onChange={(e) => setTaskForm({ ...taskForm, title: e.target.value })} />
                      <Input label="Task due at" type="datetime-local" value={taskForm.dueAt} onChange={(e) => setTaskForm({ ...taskForm, dueAt: e.target.value })} />
                      <Select label="Task priority" value={taskForm.priority} onChange={(e) => setTaskForm({ ...taskForm, priority: e.target.value })}>
                        {PRIORITIES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button disabled={busy === 'task' || !taskForm.title.trim()} onClick={() => void createTask()}>
                        Create task
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="assignments">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Ward</TableHead>
                      <TableHead>Bed</TableHead>
                      <TableHead>Nurse</TableHead>
                      <TableHead>Shift</TableHead>
                      <TableHead>Acuity</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {assignments.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No patient assignments.</TableCell>
                      </TableRow>
                    ) : null}
                    {assignments.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.ward}</TableCell>
                        <TableCell>{row.bedCode ?? '-'}</TableCell>
                        <TableCell>{row.nurseName}</TableCell>
                        <TableCell>{row.shift}</TableCell>
                        <TableCell>{row.acuity}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="nurseplus:write:ward">
                            {row.status === 'ACTIVE' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `assignment-${row.id}`}
                                onClick={() =>
                                  void act(`/nursing-plus/assignments/${row.id}/status`, `assignment-${row.id}`, { status: 'RELEASED' }, 'PATCH')
                                }
                              >
                                Release
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="nurseplus:write:ward">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New patient assignment</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Assignment patient ID" value={assignmentForm.patientId} onChange={(e) => setAssignmentForm({ ...assignmentForm, patientId: e.target.value })} />
                      <Input label="Assignment ward" value={assignmentForm.ward} onChange={(e) => setAssignmentForm({ ...assignmentForm, ward: e.target.value })} />
                      <Input label="Bed code" value={assignmentForm.bedCode} onChange={(e) => setAssignmentForm({ ...assignmentForm, bedCode: e.target.value })} />
                      <Input label="Nurse name" value={assignmentForm.nurseName} onChange={(e) => setAssignmentForm({ ...assignmentForm, nurseName: e.target.value })} />
                      <Select label="Assignment shift" value={assignmentForm.shift} onChange={(e) => setAssignmentForm({ ...assignmentForm, shift: e.target.value })}>
                        {SHIFTS.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                      <Select label="Assignment acuity" value={assignmentForm.acuity} onChange={(e) => setAssignmentForm({ ...assignmentForm, acuity: e.target.value })}>
                        {ACUITY_LEVELS.map((l) => (
                          <option key={l} value={l}>
                            {l}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'assignment' ||
                          !assignmentForm.patientId.trim() ||
                          !assignmentForm.ward.trim() ||
                          !assignmentForm.nurseName.trim()
                        }
                        onClick={() => void createAssignment()}
                      >
                        Create assignment
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="acuity">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Ward</TableHead>
                      <TableHead>Score</TableHead>
                      <TableHead>Level</TableHead>
                      <TableHead>Recorded at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {acuity.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No acuity scores recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {acuity.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.ward ?? '-'}</TableCell>
                        <TableCell>{row.score}</TableCell>
                        <TableCell>{row.level}</TableCell>
                        <TableCell>{row.recordedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="nurseplus:write:ward">
                            {row.status === 'RECORDED' ? (
                              <Button
                                size="sm"
                                disabled={busy === `acuity-${row.id}`}
                                onClick={() => void act(`/nursing-plus/acuity/${row.id}/status`, `acuity-${row.id}`, { status: 'REVIEWED' }, 'PATCH')}
                              >
                                Review
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="nurseplus:write:ward">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record acuity score</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Acuity patient ID" value={acuityForm.patientId} onChange={(e) => setAcuityForm({ ...acuityForm, patientId: e.target.value })} />
                      <Input label="Acuity ward" value={acuityForm.ward} onChange={(e) => setAcuityForm({ ...acuityForm, ward: e.target.value })} />
                      <Input label="Acuity score" value={acuityForm.score} onChange={(e) => setAcuityForm({ ...acuityForm, score: e.target.value })} />
                      <Select label="Acuity level" value={acuityForm.level} onChange={(e) => setAcuityForm({ ...acuityForm, level: e.target.value })}>
                        {ACUITY_LEVELS.map((l) => (
                          <option key={l} value={l}>
                            {l}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'acuity' || !acuityForm.patientId.trim() || !acuityForm.score.trim()}
                        onClick={() => void createAcuity()}
                      >
                        Record acuity
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="handovers">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Ward</TableHead>
                      <TableHead>Shift</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Summary</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Accepted at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {handovers.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No handover items.</TableCell>
                      </TableRow>
                    ) : null}
                    {handovers.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.ward}</TableCell>
                        <TableCell>{row.shift}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.summary ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.acceptedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="nurseplus:write:ward">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `handover-${row.id}`}
                                    onClick={() => void act(`/nursing-plus/handovers/${row.id}/status`, `handover-${row.id}`, { status: 'ACCEPTED' }, 'PATCH')}
                                  >
                                    Accept
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `handover-${row.id}`}
                                    onClick={() => void act(`/nursing-plus/handovers/${row.id}/status`, `handover-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                  >
                                    Reject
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

              <Can anyOf="nurseplus:write:ward">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New handover item</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Handover patient ID" value={handoverForm.patientId} onChange={(e) => setHandoverForm({ ...handoverForm, patientId: e.target.value })} />
                      <Input label="Handover ward" value={handoverForm.ward} onChange={(e) => setHandoverForm({ ...handoverForm, ward: e.target.value })} />
                      <Select label="Handover shift" value={handoverForm.shift} onChange={(e) => setHandoverForm({ ...handoverForm, shift: e.target.value })}>
                        {SHIFTS.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Textarea
                      aria-label="Handover summary"
                      rows={2}
                      value={handoverForm.summary}
                      onChange={(e) => setHandoverForm({ ...handoverForm, summary: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'handover' || !handoverForm.ward.trim()} onClick={() => void createHandover()}>
                        Create handover
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="turnover">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Ward</TableHead>
                      <TableHead>Bed</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Assigned to</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {turnover.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No bed turnover tasks.</TableCell>
                      </TableRow>
                    ) : null}
                    {turnover.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.ward}</TableCell>
                        <TableCell>{row.bedCode}</TableCell>
                        <TableCell>{row.priority}</TableCell>
                        <TableCell>{row.assignedTo ? row.assignedTo.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="nurseplus:write:ward">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `turnover-${row.id}`}
                                  onClick={() =>
                                    void act(`/nursing-plus/bed-turnover/${row.id}/status`, `turnover-${row.id}`, { status: 'IN_PROGRESS' }, 'PATCH')
                                  }
                                >
                                  Start
                                </Button>
                              ) : null}
                              {['PENDING', 'IN_PROGRESS'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `turnover-${row.id}`}
                                  onClick={() =>
                                    void act(`/nursing-plus/bed-turnover/${row.id}/status`, `turnover-${row.id}`, { status: 'COMPLETED' }, 'PATCH')
                                  }
                                >
                                  Complete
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

              <Can anyOf="nurseplus:write:ward">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New bed turnover task</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Turnover ward" value={turnoverForm.ward} onChange={(e) => setTurnoverForm({ ...turnoverForm, ward: e.target.value })} />
                      <Input label="Turnover bed code" value={turnoverForm.bedCode} onChange={(e) => setTurnoverForm({ ...turnoverForm, bedCode: e.target.value })} />
                      <Select label="Turnover priority" value={turnoverForm.priority} onChange={(e) => setTurnoverForm({ ...turnoverForm, priority: e.target.value })}>
                        {PRIORITIES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'turnover' || !turnoverForm.ward.trim() || !turnoverForm.bedCode.trim()}
                        onClick={() => void createTurnover()}
                      >
                        Create turnover task
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="quality">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Ward</TableHead>
                      <TableHead>Check type</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Checked at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {quality.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No quality checks recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {quality.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.ward}</TableCell>
                        <TableCell>{row.checkType}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.result)}>{row.result}</Badge>
                        </TableCell>
                        <TableCell>{row.checkedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="nurseplus:write:ward">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'RECORDED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `quality-${row.id}`}
                                  onClick={() =>
                                    void act(`/nursing-plus/quality-checks/${row.id}/status`, `quality-${row.id}`, { status: 'ACTION_REQUIRED' }, 'PATCH')
                                  }
                                >
                                  Action required
                                </Button>
                              ) : null}
                              {row.status === 'ACTION_REQUIRED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `quality-${row.id}`}
                                  onClick={() =>
                                    void act(`/nursing-plus/quality-checks/${row.id}/status`, `quality-${row.id}`, { status: 'RECORDED' }, 'PATCH')
                                  }
                                >
                                  Mark recorded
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

              <Can anyOf="nurseplus:write:ward">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record quality check</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Quality ward" value={qualityForm.ward} onChange={(e) => setQualityForm({ ...qualityForm, ward: e.target.value })} />
                      <Input label="Check type" value={qualityForm.checkType} onChange={(e) => setQualityForm({ ...qualityForm, checkType: e.target.value })} />
                      <Select label="Check result" value={qualityForm.result} onChange={(e) => setQualityForm({ ...qualityForm, result: e.target.value })}>
                        {QUALITY_RESULTS.map((r) => (
                          <option key={r} value={r}>
                            {r}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'quality' || !qualityForm.ward.trim() || !qualityForm.checkType.trim()}
                        onClick={() => void createQuality()}
                      >
                        Record quality check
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
