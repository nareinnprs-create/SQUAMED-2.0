'use client';

import { useCallback, useEffect, useState } from 'react';
import {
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
import { IpdPatientCard } from '@/components/ux/ipd-patient-card';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { PatientContextBanner, PatientField, StatusBadge, type StatusVariant } from '../frontdesk/journey-ui';

interface AdmissionCase {
  id: string;
  patientId: string;
  admissionId: string | null;
  ward: string | null;
  bedCode: string | null;
  doctorId: string | null;
  nurseId: string | null;
  status: string;
  admittedAt: string | null;
  expectedDischargeAt: string | null;
}

interface NursingTask {
  id: string;
  caseId: string | null;
  taskType: string;
  title: string;
  dueAt: string | null;
  status: string;
  assignedTo: string | null;
  completedAt: string | null;
}

interface EmarDose {
  id: string;
  caseId: string | null;
  patientId: string | null;
  drugName: string;
  dose: string;
  dueAt: string | null;
  barcodeVerified: boolean;
  status: string;
  administeredBy: string | null;
  administeredAt: string | null;
}

interface DischargeWorkflow {
  id: string;
  caseId: string | null;
  patientId: string | null;
  checklistJson: string | null;
  ttoJson: string | null;
  finalBillInr: number | null;
  status: string;
  approvedBy: string | null;
  approvedAt: string | null;
}

interface TransferEvent {
  id: string;
  caseId: string | null;
  fromBed: string | null;
  toBed: string | null;
  status: string;
  completedAt: string | null;
}

interface RoundNote {
  id: string;
  caseId: string | null;
  note: string | null;
  status: string;
  recordedBy: string | null;
  recordedAt: string | null;
}

interface Summary {
  admittedCases: number;
  dischargePending: number;
  openNursingTasks: number;
  dueEmarDoses: number;
  pendingDischarges: number;
  pendingTransfers: number;
}

const emptyCaseForm = { patientId: '', admissionId: '', ward: '', bedCode: '', expectedDischargeAt: '' };
const emptyTaskForm = { caseId: '', taskType: 'VITALS', title: '', dueAt: '' };
const emptyEmarForm = { caseId: '', patientId: '', drugName: '', dose: '', dueAt: '' };
const emptyDischargeForm = { caseId: '', patientId: '', checklistJson: '', ttoJson: '', finalBillInr: '' };
const emptyTransferForm = { caseId: '', fromBed: '', toBed: '' };
const emptyNoteForm = { caseId: '', note: '' };

function statusTone(status: string): StatusVariant {
  const upper = status.toUpperCase();
  if (['DISCHARGED', 'COMPLETED', 'DONE', 'ADMINISTERED', 'APPROVED', 'RECORDED'].includes(upper)) return 'success';
  if (['REFUSED', 'CANCELLED'].includes(upper)) return 'critical';
  if (['OPEN', 'DUE', 'PENDING', 'REQUESTED', 'DISCHARGE_PENDING'].includes(upper)) return 'warning';
  if (['IN_PROGRESS', 'TRANSFERRED', 'CHECKLIST_DONE', 'ADMITTED'].includes(upper)) return 'information';
  return 'neutral';
}

function toIso(value: string): string | null {
  const trimmed = value.trim();
  if (!trimmed) return null;
  const parsed = new Date(trimmed);
  return Number.isNaN(parsed.getTime()) ? null : parsed.toISOString();
}

function checklistProgress(json: string | null): { done: number; total: number } {
  if (!json) return { done: 0, total: 0 };
  try {
    const parsed: unknown = JSON.parse(json);
    if (Array.isArray(parsed)) {
      return { done: parsed.filter((item) => Boolean(item && (item.done === true || item.completed === true))).length, total: parsed.length };
    }
    if (parsed && typeof parsed === 'object') {
      const record = parsed as { done?: unknown; total?: unknown };
      if (typeof record.total === 'number') {
        return { done: typeof record.done === 'number' ? record.done : 0, total: record.total };
      }
    }
  } catch {
    // free-form checklist text counts as not started
  }
  return { done: 0, total: 0 };
}

function losDays(admittedAt: string | null): number {
  if (!admittedAt) return 0;
  const ms = Date.now() - new Date(admittedAt).getTime();
  if (Number.isNaN(ms) || ms < 0) return 0;
  return Math.floor(ms / 86_400_000);
}

export function IpdFlowWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('admissions');
  const [cases, setCases] = useState<AdmissionCase[]>([]);
  const [tasks, setTasks] = useState<NursingTask[]>([]);
  const [doses, setDoses] = useState<EmarDose[]>([]);
  const [discharges, setDischarges] = useState<DischargeWorkflow[]>([]);
  const [transfers, setTransfers] = useState<TransferEvent[]>([]);
  const [notes, setNotes] = useState<RoundNote[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [caseForm, setCaseForm] = useState(emptyCaseForm);
  const [taskForm, setTaskForm] = useState(emptyTaskForm);
  const [emarForm, setEmarForm] = useState(emptyEmarForm);
  const [dischargeForm, setDischargeForm] = useState(emptyDischargeForm);
  const [transferForm, setTransferForm] = useState(emptyTransferForm);
  const [noteForm, setNoteForm] = useState(emptyNoteForm);

  const load = useCallback(async () => {
    try {
      const [cs, tk, em, dc, tr, rn, sum] = await Promise.all([
        apiFetch<AdmissionCase[]>('/ipd-flow/cases').catch(() => [] as AdmissionCase[]),
        apiFetch<NursingTask[]>('/ipd-flow/nursing-tasks').catch(() => [] as NursingTask[]),
        apiFetch<EmarDose[]>('/ipd-flow/emar').catch(() => [] as EmarDose[]),
        apiFetch<DischargeWorkflow[]>('/ipd-flow/discharge').catch(() => [] as DischargeWorkflow[]),
        apiFetch<TransferEvent[]>('/ipd-flow/transfers').catch(() => [] as TransferEvent[]),
        apiFetch<RoundNote[]>('/ipd-flow/round-notes').catch(() => [] as RoundNote[]),
        apiFetch<Summary>('/ipd-flow/summary').catch(() => null),
      ]);
      setCases(Array.isArray(cs) ? cs : []);
      setTasks(Array.isArray(tk) ? tk : []);
      setDoses(Array.isArray(em) ? em : []);
      setDischarges(Array.isArray(dc) ? dc : []);
      setTransfers(Array.isArray(tr) ? tr : []);
      setNotes(Array.isArray(rn) ? rn : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load IPD flow workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['ipdflow'], load);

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

  async function createCase() {
    const ok = await act('/ipd-flow/cases', 'case', {
      patientId: caseForm.patientId,
      admissionId: caseForm.admissionId || null,
      ward: caseForm.ward || null,
      bedCode: caseForm.bedCode || null,
      expectedDischargeAt: toIso(caseForm.expectedDischargeAt),
    });
    if (ok) {
      setCaseForm(emptyCaseForm);
      setNotice('Patient admitted.');
    }
  }

  async function createTask() {
    const ok = await act('/ipd-flow/nursing-tasks', 'task', {
      caseId: taskForm.caseId || null,
      taskType: taskForm.taskType,
      title: taskForm.title,
      dueAt: toIso(taskForm.dueAt),
    });
    if (ok) {
      setTaskForm(emptyTaskForm);
      setNotice('Nursing task created.');
    }
  }

  async function createEmar() {
    const ok = await act('/ipd-flow/emar', 'emar', {
      caseId: emarForm.caseId || null,
      patientId: emarForm.patientId || null,
      drugName: emarForm.drugName,
      dose: emarForm.dose,
      dueAt: toIso(emarForm.dueAt),
    });
    if (ok) {
      setEmarForm(emptyEmarForm);
      setNotice('eMAR dose scheduled.');
    }
  }

  async function createDischarge() {
    const ok = await act('/ipd-flow/discharge', 'discharge', {
      caseId: dischargeForm.caseId || null,
      patientId: dischargeForm.patientId || null,
      checklistJson: dischargeForm.checklistJson || null,
      ttoJson: dischargeForm.ttoJson || null,
      finalBillInr: dischargeForm.finalBillInr ? Number(dischargeForm.finalBillInr) : null,
    });
    if (ok) {
      setDischargeForm(emptyDischargeForm);
      setNotice('Discharge workflow started.');
    }
  }

  async function createTransfer() {
    const ok = await act('/ipd-flow/transfers', 'transfer', {
      caseId: transferForm.caseId || null,
      fromBed: transferForm.fromBed || null,
      toBed: transferForm.toBed,
    });
    if (ok) {
      setTransferForm(emptyTransferForm);
      setNotice('Bed transfer requested.');
    }
  }

  async function createNote() {
    const ok = await act('/ipd-flow/round-notes', 'note', {
      caseId: noteForm.caseId || null,
      note: noteForm.note || null,
    });
    if (ok) {
      setNoteForm(emptyNoteForm);
      setNotice('Ward round note recorded.');
    }
  }

  const cards = summary
    ? [
        { label: 'Admitted cases', value: String(summary.admittedCases ?? 0) },
        { label: 'Discharge pending', value: String(summary.dischargePending ?? 0) },
        { label: 'Open nursing tasks', value: String(summary.openNursingTasks ?? 0) },
        { label: 'Due eMAR doses', value: String(summary.dueEmarDoses ?? 0) },
        { label: 'Pending discharges', value: String(summary.pendingDischarges ?? 0) },
        { label: 'Pending transfers', value: String(summary.pendingTransfers ?? 0) },
      ]
    : [];

  const focusCase = cases.find((c) => c.status === 'ADMITTED') ?? cases[0] ?? null;
  const focusChecklist = focusCase
    ? checklistProgress(discharges.find((d) => d.caseId === focusCase.id)?.checklistJson ?? null)
    : { done: 0, total: 0 };
  const focusPendingTasks = focusCase
    ? tasks.filter((task) => task.caseId === focusCase.id && task.status !== 'DONE').length
    : 0;

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('IPD Flow & Discharge')}
        description="Inpatient admissions, nursing tasks, eMAR administration, discharge workflow, final bill, bed transfers and ward round notes."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <PatientContextBanner />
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

        {focusCase ? (
          <IpdPatientCard
            patientId={focusCase.patientId}
            bed={focusCase.bedCode}
            ward={focusCase.ward}
            losDays={losDays(focusCase.admittedAt)}
            pendingTasks={focusPendingTasks}
            checklistDone={focusChecklist.done}
            checklistTotal={focusChecklist.total}
          />
        ) : null}

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="admissions">Admissions</TabsTrigger>
            <TabsTrigger value="nursing-tasks">Nursing tasks</TabsTrigger>
            <TabsTrigger value="emar">eMAR</TabsTrigger>
            <TabsTrigger value="discharge">Discharge</TabsTrigger>
            <TabsTrigger value="transfers">Transfers</TabsTrigger>
            <TabsTrigger value="round-notes">Round notes</TabsTrigger>
          </TabsList>

          <TabsContent value="admissions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Ward</TableHead>
                      <TableHead>Bed</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Admitted at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {cases.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No admissions yet — admit the first patient below.</TableCell>
                      </TableRow>
                    ) : null}
                    {cases.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.ward ?? '-'}</TableCell>
                        <TableCell>{row.bedCode ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.admittedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="ipdflow:write:ipd">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'DISCHARGE_PENDING' && row.status !== 'DISCHARGED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `case-${row.id}`}
                                  onClick={() => void act(`/ipd-flow/cases/${row.id}/status`, `case-${row.id}`, { status: 'DISCHARGE_PENDING' }, 'PATCH')}
                                >
                                  Mark discharge pending
                                </Button>
                              ) : null}
                              {row.status !== 'DISCHARGED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `case-${row.id}`}
                                  onClick={() => void act(`/ipd-flow/cases/${row.id}/status`, `case-${row.id}`, { status: 'DISCHARGED' }, 'PATCH')}
                                >
                                  Mark discharged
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

              <Can anyOf="ipdflow:write:ipd">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Admit patient</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientField
                        apiFetch={apiFetch}
                        label="Admission patient"
                        value={caseForm.patientId}
                        onChange={(patientId) => setCaseForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Admission ID" value={caseForm.admissionId} onChange={(e) => setCaseForm({ ...caseForm, admissionId: e.target.value })} />
                      <Input label="Ward" value={caseForm.ward} onChange={(e) => setCaseForm({ ...caseForm, ward: e.target.value })} />
                      <Input label="Bed code" value={caseForm.bedCode} onChange={(e) => setCaseForm({ ...caseForm, bedCode: e.target.value })} />
                      <Input label="Expected discharge at" type="datetime-local" value={caseForm.expectedDischargeAt} onChange={(e) => setCaseForm({ ...caseForm, expectedDischargeAt: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'case' || !caseForm.patientId.trim()}
                        onClick={() => void createCase()}
                      >
                        Admit patient
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="nursing-tasks">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Title</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Case</TableHead>
                      <TableHead>Due at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {tasks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No nursing tasks yet — create the first task below.</TableCell>
                      </TableRow>
                    ) : null}
                    {tasks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.taskType}</TableCell>
                        <TableCell>{row.caseId ? row.caseId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.dueAt ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="ipdflow:write:ipd">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `task-${row.id}`}
                                  onClick={() => void act(`/ipd-flow/nursing-tasks/${row.id}/status`, `task-${row.id}`, { status: 'IN_PROGRESS' }, 'PATCH')}
                                >
                                  Start task
                                </Button>
                              ) : null}
                              {row.status !== 'DONE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `task-${row.id}`}
                                  onClick={() => void act(`/ipd-flow/nursing-tasks/${row.id}/status`, `task-${row.id}`, { status: 'DONE' }, 'PATCH')}
                                >
                                  Complete task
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

              <Can anyOf="ipdflow:write:ipd">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create nursing task</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Task case ID" value={taskForm.caseId} onChange={(e) => setTaskForm({ ...taskForm, caseId: e.target.value })} />
                      <Input label="Task type" value={taskForm.taskType} onChange={(e) => setTaskForm({ ...taskForm, taskType: e.target.value })} />
                      <Input label="Task title" value={taskForm.title} onChange={(e) => setTaskForm({ ...taskForm, title: e.target.value })} />
                      <Input label="Task due at" type="datetime-local" value={taskForm.dueAt} onChange={(e) => setTaskForm({ ...taskForm, dueAt: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'task' || !taskForm.taskType.trim() || !taskForm.title.trim()}
                        onClick={() => void createTask()}
                      >
                        Create nursing task
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="emar">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Drug</TableHead>
                      <TableHead>Dose</TableHead>
                      <TableHead>Due at</TableHead>
                      <TableHead>Barcode verified</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {doses.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No eMAR doses scheduled yet — add the first dose below.</TableCell>
                      </TableRow>
                    ) : null}
                    {doses.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.drugName}</TableCell>
                        <TableCell>{row.dose}</TableCell>
                        <TableCell>{row.dueAt ?? '-'}</TableCell>
                        <TableCell>{row.barcodeVerified ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="ipdflow:write:ipd">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DUE' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `emar-${row.id}`}
                                    onClick={() => void act(`/ipd-flow/emar/${row.id}/status`, `emar-${row.id}`, { status: 'ADMINISTERED', barcodeVerified: true }, 'PATCH')}
                                  >
                                    Administer
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `emar-${row.id}`}
                                    onClick={() => void act(`/ipd-flow/emar/${row.id}/status`, `emar-${row.id}`, { status: 'REFUSED' }, 'PATCH')}
                                  >
                                    Refuse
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

              <Can anyOf="ipdflow:write:ipd">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Schedule eMAR dose</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="eMAR case ID" value={emarForm.caseId} onChange={(e) => setEmarForm({ ...emarForm, caseId: e.target.value })} />
                      <PatientField
                        apiFetch={apiFetch}
                        label="eMAR patient"
                        value={emarForm.patientId}
                        onChange={(patientId) => setEmarForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Drug name" value={emarForm.drugName} onChange={(e) => setEmarForm({ ...emarForm, drugName: e.target.value })} />
                      <Input label="Dose" value={emarForm.dose} onChange={(e) => setEmarForm({ ...emarForm, dose: e.target.value })} />
                      <Input label="Dose due at" type="datetime-local" value={emarForm.dueAt} onChange={(e) => setEmarForm({ ...emarForm, dueAt: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'emar' || !emarForm.drugName.trim() || !emarForm.dose.trim() || !emarForm.dueAt}
                        onClick={() => void createEmar()}
                      >
                        Add eMAR dose
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="discharge">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Case</TableHead>
                      <TableHead>Final bill (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Approved at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {discharges.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No discharge workflows yet — start the first discharge below.</TableCell>
                      </TableRow>
                    ) : null}
                    {discharges.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.caseId ? row.caseId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.finalBillInr ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.approvedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="ipdflow:discharge:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `discharge-${row.id}`}
                                  onClick={() => void act(`/ipd-flow/discharge/${row.id}/status`, `discharge-${row.id}`, { status: 'CHECKLIST_DONE' }, 'PATCH')}
                                >
                                  Checklist done
                                </Button>
                              ) : null}
                              {row.status === 'CHECKLIST_DONE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `discharge-${row.id}`}
                                  onClick={() => void act(`/ipd-flow/discharge/${row.id}/status`, `discharge-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                >
                                  Approve discharge
                                </Button>
                              ) : null}
                              {row.status === 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `discharge-${row.id}`}
                                  onClick={() => void act(`/ipd-flow/discharge/${row.id}/status`, `discharge-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete discharge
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

              <Can anyOf="ipdflow:write:ipd">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Start discharge workflow</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Discharge case ID" value={dischargeForm.caseId} onChange={(e) => setDischargeForm({ ...dischargeForm, caseId: e.target.value })} />
                      <PatientField
                        apiFetch={apiFetch}
                        label="Discharge patient"
                        value={dischargeForm.patientId}
                        onChange={(patientId) => setDischargeForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Final bill (INR)" value={dischargeForm.finalBillInr} onChange={(e) => setDischargeForm({ ...dischargeForm, finalBillInr: e.target.value })} />
                    </div>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 10 }}>
                      <Textarea label="Checklist JSON" value={dischargeForm.checklistJson} onChange={(e) => setDischargeForm({ ...dischargeForm, checklistJson: e.target.value })} />
                      <Textarea label="TTO JSON" value={dischargeForm.ttoJson} onChange={(e) => setDischargeForm({ ...dischargeForm, ttoJson: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'discharge' || !dischargeForm.patientId.trim()}
                        onClick={() => void createDischarge()}
                      >
                        Create discharge workflow
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="transfers">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Case</TableHead>
                      <TableHead>From bed</TableHead>
                      <TableHead>To bed</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {transfers.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No bed transfers yet — request the first transfer below.</TableCell>
                      </TableRow>
                    ) : null}
                    {transfers.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.caseId ? row.caseId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.fromBed ?? '-'}</TableCell>
                        <TableCell>{row.toBed ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="ipdflow:write:ipd">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REQUESTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `transfer-${row.id}`}
                                    onClick={() => void act(`/ipd-flow/transfers/${row.id}/status`, `transfer-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete transfer
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `transfer-${row.id}`}
                                    onClick={() => void act(`/ipd-flow/transfers/${row.id}/status`, `transfer-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                  >
                                    Cancel transfer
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

              <Can anyOf="ipdflow:write:ipd">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Request bed transfer</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Transfer case ID" value={transferForm.caseId} onChange={(e) => setTransferForm({ ...transferForm, caseId: e.target.value })} />
                      <Input label="From bed" value={transferForm.fromBed} onChange={(e) => setTransferForm({ ...transferForm, fromBed: e.target.value })} />
                      <Input label="To bed" value={transferForm.toBed} onChange={(e) => setTransferForm({ ...transferForm, toBed: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'transfer' || !transferForm.toBed.trim()}
                        onClick={() => void createTransfer()}
                      >
                        Request transfer
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="round-notes">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Case</TableHead>
                      <TableHead>Note</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Recorded at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {notes.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No ward round notes yet — record the first note below.</TableCell>
                      </TableRow>
                    ) : null}
                    {notes.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.caseId ? row.caseId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.note ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.recordedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="ipdflow:write:ipd">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record ward round note</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Round note case ID" value={noteForm.caseId} onChange={(e) => setNoteForm({ ...noteForm, caseId: e.target.value })} />
                    </div>
                    <Textarea label="Round note" value={noteForm.note} onChange={(e) => setNoteForm({ ...noteForm, note: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'note' || !noteForm.note.trim()}
                        onClick={() => void createNote()}
                      >
                        Record round note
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
