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
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { TheatreBoard, WhoProgress, type TheatreBoardCase } from '@/components/ux/theatre-board';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { PatientContextBanner, PatientField, StatusBadge, type StatusVariant } from '../frontdesk/journey-ui';

interface PacItem {
  id: string;
  caseId: string | null;
  patientId: string | null;
  asaGrade: string | null;
  status: string;
  assessedBy: string | null;
  assessedAt: string | null;
}

interface WhoSignoff {
  id: string;
  caseId: string | null;
  signIn: boolean;
  timeOut: boolean;
  signOut: boolean;
  status: string;
  completedAt: string | null;
}

interface RecoveryLog {
  id: string;
  caseId: string | null;
  patientId: string | null;
  aldreteScore: number | null;
  status: string;
  admittedAt: string;
  dischargedAt: string | null;
}

interface ImplantBilling {
  id: string;
  caseId: string | null;
  patientId: string | null;
  implantCode: string;
  serialNo: string | null;
  amountInr: number;
  status: string;
}

interface Utilization {
  id: string;
  theatre: string;
  period: string;
  utilizationPct: number;
  status: string;
  measuredAt: string;
}

interface Summary {
  scheduledCases: number;
  inTheatreCases: number;
  completedCases: number;
  pendingPac: number;
  whoSigned: number;
  inRecovery: number;
  recordedImplants: number;
  billedImplants: number;
  averageUtilizationPct: number;
}

const emptyBoardForm = {
  patientId: '',
  theatre: '',
  procedureName: '',
  surgeonName: '',
  anaesthetistName: '',
  scheduledStart: '',
};
const emptyPacForm = { caseId: '', patientId: '', asaGrade: '' };
const emptyWhoForm = { caseId: '', signIn: false, timeOut: false, signOut: false };
const emptyRecoveryForm = { caseId: '', patientId: '', aldreteScore: '' };
const emptyImplantForm = { caseId: '', patientId: '', implantCode: '', serialNo: '', amountInr: '' };
const emptyUtilForm = { theatre: '', period: '', utilizationPct: '' };

function statusTone(status: string): StatusVariant {
  const upper = status.toUpperCase();
  if (['COMPLETED', 'APPROVED', 'SIGNED', 'DISCHARGED', 'TRANSFERRED', 'BILLED', 'MEASURED'].includes(upper)) return 'success';
  if (['CANCELLED', 'VOID'].includes(upper)) return 'critical';
  if (['SCHEDULED', 'PENDING', 'HOLD', 'RECORDED'].includes(upper)) return 'warning';
  if (['IN_THEATRE', 'RECOVERY', 'IN_RECOVERY', 'IN_PROGRESS'].includes(upper)) return 'information';
  return 'neutral';
}

export function OtFlowWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('board');
  const [board, setBoard] = useState<TheatreBoardCase[]>([]);
  const [pac, setPac] = useState<PacItem[]>([]);
  const [who, setWho] = useState<WhoSignoff[]>([]);
  const [recovery, setRecovery] = useState<RecoveryLog[]>([]);
  const [implants, setImplants] = useState<ImplantBilling[]>([]);
  const [utilization, setUtilization] = useState<Utilization[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [boardForm, setBoardForm] = useState(emptyBoardForm);
  const [pacForm, setPacForm] = useState(emptyPacForm);
  const [whoForm, setWhoForm] = useState(emptyWhoForm);
  const [recoveryForm, setRecoveryForm] = useState(emptyRecoveryForm);
  const [implantForm, setImplantForm] = useState(emptyImplantForm);
  const [utilForm, setUtilForm] = useState(emptyUtilForm);

  const load = useCallback(async () => {
    try {
      const [bd, pc, wh, rc, im, ut, sum] = await Promise.all([
        apiFetch<TheatreBoardCase[]>('/ot-flow/board').catch(() => [] as TheatreBoardCase[]),
        apiFetch<PacItem[]>('/ot-flow/pac').catch(() => [] as PacItem[]),
        apiFetch<WhoSignoff[]>('/ot-flow/who').catch(() => [] as WhoSignoff[]),
        apiFetch<RecoveryLog[]>('/ot-flow/recovery').catch(() => [] as RecoveryLog[]),
        apiFetch<ImplantBilling[]>('/ot-flow/implant-billing').catch(() => [] as ImplantBilling[]),
        apiFetch<Utilization[]>('/ot-flow/utilization').catch(() => [] as Utilization[]),
        apiFetch<Summary>('/ot-flow/summary').catch(() => null),
      ]);
      setBoard(Array.isArray(bd) ? bd : []);
      setPac(Array.isArray(pc) ? pc : []);
      setWho(Array.isArray(wh) ? wh : []);
      setRecovery(Array.isArray(rc) ? rc : []);
      setImplants(Array.isArray(im) ? im : []);
      setUtilization(Array.isArray(ut) ? ut : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load OT flow workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['otflow'], load);

  async function act(path: string, key: string, body: Record<string, unknown> = {}, method = 'POST', successNotice?: string) {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      await load();
      if (successNotice) setNotice(successNotice);
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
      return false;
    } finally {
      setBusy(null);
    }
  }

  async function createBoardCase() {
    const ok = await act(
      '/ot-flow/board',
      'board',
      {
        patientId: boardForm.patientId,
        theatre: boardForm.theatre,
        procedureName: boardForm.procedureName,
        surgeonName: boardForm.surgeonName || null,
        anaesthetistName: boardForm.anaesthetistName || null,
        scheduledStart: boardForm.scheduledStart ? new Date(boardForm.scheduledStart).toISOString() : null,
      },
      'POST',
      'Theatre case scheduled.',
    );
    if (ok) setBoardForm(emptyBoardForm);
  }

  async function createPacItem() {
    const ok = await act(
      '/ot-flow/pac',
      'pac',
      {
        caseId: pacForm.caseId || null,
        patientId: pacForm.patientId || null,
        asaGrade: pacForm.asaGrade || null,
      },
      'POST',
      'PAC item added.',
    );
    if (ok) setPacForm(emptyPacForm);
  }

  async function createWhoSignoff() {
    const ok = await act(
      '/ot-flow/who',
      'who',
      {
        caseId: whoForm.caseId || null,
        signIn: whoForm.signIn,
        timeOut: whoForm.timeOut,
        signOut: whoForm.signOut,
      },
      'POST',
      'WHO checklist started.',
    );
    if (ok) setWhoForm(emptyWhoForm);
  }

  async function createRecoveryLog() {
    const ok = await act(
      '/ot-flow/recovery',
      'recovery',
      {
        caseId: recoveryForm.caseId || null,
        patientId: recoveryForm.patientId || null,
        aldreteScore: recoveryForm.aldreteScore.trim() ? Number(recoveryForm.aldreteScore) : null,
      },
      'POST',
      'Recovery admission recorded.',
    );
    if (ok) setRecoveryForm(emptyRecoveryForm);
  }

  async function createImplant() {
    const ok = await act(
      '/ot-flow/implant-billing',
      'implant',
      {
        caseId: implantForm.caseId || null,
        patientId: implantForm.patientId || null,
        implantCode: implantForm.implantCode,
        serialNo: implantForm.serialNo || null,
        amountInr: Number(implantForm.amountInr),
      },
      'POST',
      'Implant recorded.',
    );
    if (ok) setImplantForm(emptyImplantForm);
  }

  async function createUtilization() {
    const ok = await act(
      '/ot-flow/utilization',
      'utilization',
      {
        theatre: utilForm.theatre,
        period: utilForm.period,
        utilizationPct: Number(utilForm.utilizationPct),
      },
      'POST',
      'Utilization measured.',
    );
    if (ok) setUtilForm(emptyUtilForm);
  }

  const cards = summary
    ? [
        { label: 'Scheduled cases', value: String(summary.scheduledCases ?? 0) },
        { label: 'In theatre', value: String(summary.inTheatreCases ?? 0) },
        { label: 'Completed cases', value: String(summary.completedCases ?? 0) },
        { label: 'Pending PAC', value: String(summary.pendingPac ?? 0) },
        { label: 'WHO signed', value: String(summary.whoSigned ?? 0) },
        { label: 'In recovery', value: String(summary.inRecovery ?? 0) },
        { label: 'Recorded implants', value: String(summary.recordedImplants ?? 0) },
        { label: 'Billed implants', value: String(summary.billedImplants ?? 0) },
        { label: 'Avg utilization %', value: String(summary.averageUtilizationPct ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('OT Flow & Theatre Board')}
        description="Theatre scheduling board, PAC clearance, WHO surgical safety checklist, recovery tracking, implant billing and theatre utilization."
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

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="board">Theatre board</TabsTrigger>
            <TabsTrigger value="pac">PAC</TabsTrigger>
            <TabsTrigger value="who">WHO checklist</TabsTrigger>
            <TabsTrigger value="recovery">Recovery</TabsTrigger>
            <TabsTrigger value="implants">Implants &amp; billing</TabsTrigger>
            <TabsTrigger value="utilization">Utilization</TabsTrigger>
          </TabsList>

          <TabsContent value="board">
            <Stack gap={16}>
              <ContentPanel>
                <TheatreBoard
                  cases={board}
                  canWrite
                  busyId={busy}
                  onStatusChange={(id, status) =>
                    void act(`/ot-flow/board/${id}/status`, `board-${id}`, { status }, 'PATCH', `Case moved to ${status}.`)
                  }
                />
              </ContentPanel>

              <Can anyOf="otflow:write:ot">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Schedule theatre case</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientField
                        apiFetch={apiFetch}
                        label="Case patient"
                        value={boardForm.patientId}
                        onChange={(patientId) => setBoardForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Theatre" value={boardForm.theatre} onChange={(e) => setBoardForm({ ...boardForm, theatre: e.target.value })} />
                      <Input label="Procedure name" value={boardForm.procedureName} onChange={(e) => setBoardForm({ ...boardForm, procedureName: e.target.value })} />
                      <Input label="Surgeon name" value={boardForm.surgeonName} onChange={(e) => setBoardForm({ ...boardForm, surgeonName: e.target.value })} />
                      <Input label="Anaesthetist name" value={boardForm.anaesthetistName} onChange={(e) => setBoardForm({ ...boardForm, anaesthetistName: e.target.value })} />
                      <Input
                        label="Scheduled start"
                        type="datetime-local"
                        value={boardForm.scheduledStart}
                        onChange={(e) => setBoardForm({ ...boardForm, scheduledStart: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'board' ||
                          !boardForm.patientId.trim() ||
                          !boardForm.theatre.trim() ||
                          !boardForm.procedureName.trim() ||
                          !boardForm.scheduledStart
                        }
                        onClick={() => void createBoardCase()}
                      >
                        Schedule case
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="pac">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Case</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>ASA grade</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Assessed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {pac.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No PAC queue items yet — add the first PAC item below.</TableCell>
                      </TableRow>
                    ) : null}
                    {pac.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.caseId ? row.caseId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.asaGrade ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.assessedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="otflow:write:ot">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `pac-${row.id}`}
                                  onClick={() => void act(`/ot-flow/pac/${row.id}/status`, `pac-${row.id}`, { status: 'APPROVED' }, 'PATCH', 'PAC approved.')}
                                >
                                  Approve
                                </Button>
                              ) : null}
                              {row.status !== 'HOLD' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `pac-${row.id}`}
                                  onClick={() => void act(`/ot-flow/pac/${row.id}/status`, `pac-${row.id}`, { status: 'HOLD' }, 'PATCH', 'PAC placed on hold.')}
                                >
                                  Hold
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

              <Can anyOf="otflow:write:ot">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add PAC queue item</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="PAC case ID" value={pacForm.caseId} onChange={(e) => setPacForm({ ...pacForm, caseId: e.target.value })} />
                      <PatientField
                        apiFetch={apiFetch}
                        label="PAC patient"
                        value={pacForm.patientId}
                        onChange={(patientId) => setPacForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="ASA grade" value={pacForm.asaGrade} onChange={(e) => setPacForm({ ...pacForm, asaGrade: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'pac' || (!pacForm.caseId.trim() && !pacForm.patientId.trim())}
                        onClick={() => void createPacItem()}
                      >
                        Add PAC item
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="who">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Case</TableHead>
                      <TableHead>Progress</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {who.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No WHO checklists yet — start the first checklist below.</TableCell>
                      </TableRow>
                    ) : null}
                    {who.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.caseId ? row.caseId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <WhoProgress signIn={row.signIn} timeOut={row.timeOut} signOut={row.signOut} />
                        </TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="otflow:write:ot">
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              {row.status !== 'SIGNED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `who-${row.id}`}
                                    onClick={() => void act(`/ot-flow/who/${row.id}/status`, `who-${row.id}`, { status: 'IN_PROGRESS', signIn: !row.signIn }, 'PATCH')}
                                  >
                                    {row.signIn ? 'Undo sign in' : 'Sign in'}
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `who-${row.id}`}
                                    onClick={() => void act(`/ot-flow/who/${row.id}/status`, `who-${row.id}`, { status: 'IN_PROGRESS', timeOut: !row.timeOut }, 'PATCH')}
                                  >
                                    {row.timeOut ? 'Undo time out' : 'Time out'}
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `who-${row.id}`}
                                    onClick={() => void act(`/ot-flow/who/${row.id}/status`, `who-${row.id}`, { status: 'IN_PROGRESS', signOut: !row.signOut }, 'PATCH')}
                                  >
                                    {row.signOut ? 'Undo sign out' : 'Sign out'}
                                  </Button>
                                  <Button
                                    size="sm"
                                    disabled={busy === `who-${row.id}` || !row.signIn || !row.timeOut || !row.signOut}
                                    onClick={() =>
                                      void act(
                                        `/ot-flow/who/${row.id}/status`,
                                        `who-${row.id}`,
                                        { status: 'SIGNED', signIn: row.signIn, timeOut: row.timeOut, signOut: row.signOut },
                                        'PATCH',
                                        'WHO checklist signed.',
                                      )
                                    }
                                  >
                                    Sign off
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

              <Can anyOf="otflow:write:ot">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Start WHO checklist</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="WHO case ID" value={whoForm.caseId} onChange={(e) => setWhoForm({ ...whoForm, caseId: e.target.value })} />
                    </div>
                    <div style={{ display: 'flex', gap: 16, flexWrap: 'wrap' }}>
                      <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                        <input type="checkbox" checked={whoForm.signIn} onChange={(e) => setWhoForm({ ...whoForm, signIn: e.target.checked })} />
                        Sign in
                      </label>
                      <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                        <input type="checkbox" checked={whoForm.timeOut} onChange={(e) => setWhoForm({ ...whoForm, timeOut: e.target.checked })} />
                        Time out
                      </label>
                      <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                        <input type="checkbox" checked={whoForm.signOut} onChange={(e) => setWhoForm({ ...whoForm, signOut: e.target.checked })} />
                        Sign out
                      </label>
                    </div>
                    <div>
                      <Button disabled={busy === 'who' || !whoForm.caseId.trim()} onClick={() => void createWhoSignoff()}>
                        Start checklist
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="recovery">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Case</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Aldrete score</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Admitted at</TableHead>
                      <TableHead>Discharged at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {recovery.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No recovery admissions yet — admit the first patient below.</TableCell>
                      </TableRow>
                    ) : null}
                    {recovery.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.caseId ? row.caseId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.aldreteScore ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.admittedAt}</TableCell>
                        <TableCell>{row.dischargedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="otflow:write:ot">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'IN_RECOVERY' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `rec-${row.id}`}
                                    onClick={() => void act(`/ot-flow/recovery/${row.id}/status`, `rec-${row.id}`, { status: 'DISCHARGED' }, 'PATCH', 'Patient discharged from recovery.')}
                                  >
                                    Discharge
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `rec-${row.id}`}
                                    onClick={() => void act(`/ot-flow/recovery/${row.id}/status`, `rec-${row.id}`, { status: 'TRANSFERRED' }, 'PATCH', 'Patient transferred.')}
                                  >
                                    Transfer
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

              <Can anyOf="otflow:write:ot">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Admit to recovery</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Recovery case ID" value={recoveryForm.caseId} onChange={(e) => setRecoveryForm({ ...recoveryForm, caseId: e.target.value })} />
                      <PatientField
                        apiFetch={apiFetch}
                        label="Recovery patient"
                        value={recoveryForm.patientId}
                        onChange={(patientId) => setRecoveryForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Aldrete score" value={recoveryForm.aldreteScore} onChange={(e) => setRecoveryForm({ ...recoveryForm, aldreteScore: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'recovery' || (!recoveryForm.caseId.trim() && !recoveryForm.patientId.trim())}
                        onClick={() => void createRecoveryLog()}
                      >
                        Admit to recovery
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="implants">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Case</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Implant code</TableHead>
                      <TableHead>Serial no</TableHead>
                      <TableHead>Amount (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {implants.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No implants recorded yet — record the first implant below.</TableCell>
                      </TableRow>
                    ) : null}
                    {implants.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.caseId ? row.caseId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.implantCode}</TableCell>
                        <TableCell>{row.serialNo ?? '-'}</TableCell>
                        <TableCell>{row.amountInr}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="otflow:write:ot">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'RECORDED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `imp-${row.id}`}
                                  onClick={() => void act(`/ot-flow/implant-billing/${row.id}/status`, `imp-${row.id}`, { status: 'BILLED' }, 'PATCH', 'Implant billed.')}
                                >
                                  Mark billed
                                </Button>
                              ) : null}
                              {row.status !== 'VOID' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `imp-${row.id}`}
                                  onClick={() => void act(`/ot-flow/implant-billing/${row.id}/status`, `imp-${row.id}`, { status: 'VOID' }, 'PATCH', 'Implant voided.')}
                                >
                                  Void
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

              <Can anyOf="otflow:write:ot">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record implant</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Implant case ID" value={implantForm.caseId} onChange={(e) => setImplantForm({ ...implantForm, caseId: e.target.value })} />
                      <PatientField
                        apiFetch={apiFetch}
                        label="Implant patient"
                        value={implantForm.patientId}
                        onChange={(patientId) => setImplantForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Implant code" value={implantForm.implantCode} onChange={(e) => setImplantForm({ ...implantForm, implantCode: e.target.value })} />
                      <Input label="Serial number" value={implantForm.serialNo} onChange={(e) => setImplantForm({ ...implantForm, serialNo: e.target.value })} />
                      <Input label="Implant amount (INR)" value={implantForm.amountInr} onChange={(e) => setImplantForm({ ...implantForm, amountInr: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'implant' || !implantForm.implantCode.trim() || !implantForm.amountInr.trim()}
                        onClick={() => void createImplant()}
                      >
                        Record implant
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="utilization">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Theatre</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Utilization %</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Measured at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {utilization.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No utilization records yet — record the first measurement below.</TableCell>
                      </TableRow>
                    ) : null}
                    {utilization.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.theatre}</TableCell>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.utilizationPct}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.measuredAt}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="otflow:manage:theatre">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record theatre utilization</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Utilization theatre" value={utilForm.theatre} onChange={(e) => setUtilForm({ ...utilForm, theatre: e.target.value })} />
                      <Input label="Utilization period" value={utilForm.period} onChange={(e) => setUtilForm({ ...utilForm, period: e.target.value })} />
                      <Input label="Utilization %" value={utilForm.utilizationPct} onChange={(e) => setUtilForm({ ...utilForm, utilizationPct: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'utilization' ||
                          !utilForm.theatre.trim() ||
                          !utilForm.period.trim() ||
                          !utilForm.utilizationPct.trim()
                        }
                        onClick={() => void createUtilization()}
                      >
                        Save utilization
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
