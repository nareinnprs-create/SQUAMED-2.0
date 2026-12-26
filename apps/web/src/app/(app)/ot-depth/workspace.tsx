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

interface Schedule {
  id: string;
  patientId: string;
  theatre: string;
  procedureName: string;
  surgeonName: string | null;
  anaesthetistName: string | null;
  scheduledStart: string;
  scheduledEnd: string;
  status: string;
}

interface Pac {
  id: string;
  patientId: string;
  asaGrade: string | null;
  airwayAssessment: string | null;
  anaesthesiaPlan: string | null;
  risks: string | null;
  status: string;
  assessedAt: string | null;
}

interface Checklist {
  id: string;
  patientId: string;
  otScheduleId: string | null;
  signIn: boolean;
  timeOut: boolean;
  signOut: boolean;
  teamMembers: string | null;
  notes: string | null;
  status: string;
  completedAt: string | null;
}

interface Anesthesia {
  id: string;
  patientId: string;
  otScheduleId: string | null;
  anaesthesiaType: string;
  agents: string | null;
  airwayDevice: string | null;
  monitoring: string | null;
  complications: string | null;
  status: string;
  startedAt: string;
  endedAt: string | null;
}

interface Pacu {
  id: string;
  patientId: string;
  otScheduleId: string | null;
  aldreteScore: number | null;
  painScore: number | null;
  nausea: boolean;
  dischargeCriteriaMet: boolean;
  status: string;
  admittedAt: string;
  dischargedAt: string | null;
}

interface Implant {
  id: string;
  patientId: string;
  otScheduleId: string | null;
  implantCode: string;
  serialNumber: string | null;
  lotNumber: string | null;
  manufacturer: string | null;
  expiryDate: string | null;
  status: string;
}

interface CssdCycle {
  id: string;
  setCode: string;
  setName: string;
  washerCycle: string | null;
  sterilizerCode: string | null;
  biologicalIndicator: string | null;
  status: string;
  completedAt: string | null;
}

interface Summary {
  scheduledCases: number;
  pendingPac: number;
  approvedPac: number;
  signedChecklists: number;
  activeAnesthesia: number;
  inPacu: number;
  implantedDevices: number;
  cssdInProgress: number;
  cssdQuarantined: number;
}

const emptyScheduleForm = {
  patientId: '',
  theatre: '',
  procedureName: '',
  surgeonName: '',
  anaesthetistName: '',
  scheduledStart: '',
  scheduledEnd: '',
};
const emptyPacForm = { patientId: '', asaGrade: '', airwayAssessment: '', anaesthesiaPlan: '', risks: '' };
const emptyChecklistForm = { patientId: '', otScheduleId: '', teamMembers: '', notes: '' };
const emptyAnesthesiaForm = {
  patientId: '',
  otScheduleId: '',
  anaesthesiaType: '',
  agents: '',
  airwayDevice: '',
  monitoring: '',
};
const emptyPacuForm = {
  patientId: '',
  otScheduleId: '',
  aldreteScore: '',
  painScore: '',
  nausea: false,
  dischargeCriteriaMet: false,
};
const emptyImplantForm = {
  patientId: '',
  otScheduleId: '',
  implantCode: '',
  serialNumber: '',
  lotNumber: '',
  manufacturer: '',
  expiryDate: '',
};
const emptyCssdForm = { setCode: '', setName: '', washerCycle: '', sterilizerCode: '', biologicalIndicator: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['COMPLETED', 'SIGNED', 'APPROVED', 'DISCHARGED', 'TRANSFERRED', 'STERILISED', 'ISSUED', 'IMPLANTED'].includes(upper)) {
    return 'success';
  }
  if (['CANCELLED', 'QUARANTINED', 'EXPLANTED', 'RETURNED', 'ON_HOLD'].includes(upper)) return 'critical';
  if (['PENDING', 'SCHEDULED', 'IN_PACU', 'IN_CSSD'].includes(upper)) return 'warning';
  if (['IN_PROGRESS'].includes(upper)) return 'information';
  return 'neutral';
}

function toInstant(value: string): string | null {
  if (!value.trim()) return null;
  const parsed = new Date(value);
  return Number.isNaN(parsed.getTime()) ? value : parsed.toISOString();
}

export function OtDepthWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('schedules');
  const [schedules, setSchedules] = useState<Schedule[]>([]);
  const [pac, setPac] = useState<Pac[]>([]);
  const [checklists, setChecklists] = useState<Checklist[]>([]);
  const [anesthesia, setAnesthesia] = useState<Anesthesia[]>([]);
  const [pacu, setPacu] = useState<Pacu[]>([]);
  const [implants, setImplants] = useState<Implant[]>([]);
  const [cssd, setCssd] = useState<CssdCycle[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [scheduleForm, setScheduleForm] = useState(emptyScheduleForm);
  const [pacForm, setPacForm] = useState(emptyPacForm);
  const [checklistForm, setChecklistForm] = useState(emptyChecklistForm);
  const [anesthesiaForm, setAnesthesiaForm] = useState(emptyAnesthesiaForm);
  const [pacuForm, setPacuForm] = useState(emptyPacuForm);
  const [implantForm, setImplantForm] = useState(emptyImplantForm);
  const [cssdForm, setCssdForm] = useState(emptyCssdForm);

  const load = useCallback(async () => {
    try {
      const [sc, pa, cl, an, pu, im, cs, sum] = await Promise.all([
        apiFetch<Schedule[]>('/ot-depth/schedules').catch(() => [] as Schedule[]),
        apiFetch<Pac[]>('/ot-depth/pac').catch(() => [] as Pac[]),
        apiFetch<Checklist[]>('/ot-depth/checklists').catch(() => [] as Checklist[]),
        apiFetch<Anesthesia[]>('/ot-depth/anesthesia').catch(() => [] as Anesthesia[]),
        apiFetch<Pacu[]>('/ot-depth/pacu').catch(() => [] as Pacu[]),
        apiFetch<Implant[]>('/ot-depth/implants').catch(() => [] as Implant[]),
        apiFetch<CssdCycle[]>('/ot-depth/cssd-cycles').catch(() => [] as CssdCycle[]),
        apiFetch<Summary>('/ot-depth/summary').catch(() => null),
      ]);
      setSchedules(Array.isArray(sc) ? sc : []);
      setPac(Array.isArray(pa) ? pa : []);
      setChecklists(Array.isArray(cl) ? cl : []);
      setAnesthesia(Array.isArray(an) ? an : []);
      setPacu(Array.isArray(pu) ? pu : []);
      setImplants(Array.isArray(im) ? im : []);
      setCssd(Array.isArray(cs) ? cs : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load OT depth workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['otdepthops'], load);

  async function act(path: string, key: string, body: Record<string, unknown>, method = 'POST') {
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

  async function createSchedule() {
    const ok = await act('/ot-depth/schedules', 'schedule', {
      patientId: scheduleForm.patientId,
      theatre: scheduleForm.theatre,
      procedureName: scheduleForm.procedureName,
      surgeonName: scheduleForm.surgeonName || null,
      anaesthetistName: scheduleForm.anaesthetistName || null,
      scheduledStart: toInstant(scheduleForm.scheduledStart),
      scheduledEnd: toInstant(scheduleForm.scheduledEnd),
    });
    if (ok) {
      setScheduleForm(emptyScheduleForm);
      setNotice('OT schedule created.');
    }
  }

  async function createPac() {
    const ok = await act('/ot-depth/pac', 'pac', {
      patientId: pacForm.patientId,
      asaGrade: pacForm.asaGrade || null,
      airwayAssessment: pacForm.airwayAssessment || null,
      anaesthesiaPlan: pacForm.anaesthesiaPlan || null,
      risks: pacForm.risks || null,
    });
    if (ok) {
      setPacForm(emptyPacForm);
      setNotice('PAC assessment created.');
    }
  }

  async function createChecklist() {
    const ok = await act('/ot-depth/checklists', 'checklist', {
      patientId: checklistForm.patientId,
      otScheduleId: checklistForm.otScheduleId || null,
      teamMembers: checklistForm.teamMembers || null,
      notes: checklistForm.notes || null,
    });
    if (ok) {
      setChecklistForm(emptyChecklistForm);
      setNotice('WHO checklist started.');
    }
  }

  async function createAnesthesia() {
    const ok = await act('/ot-depth/anesthesia', 'anesthesia', {
      patientId: anesthesiaForm.patientId,
      otScheduleId: anesthesiaForm.otScheduleId || null,
      anaesthesiaType: anesthesiaForm.anaesthesiaType,
      agents: anesthesiaForm.agents || null,
      airwayDevice: anesthesiaForm.airwayDevice || null,
      monitoring: anesthesiaForm.monitoring || null,
    });
    if (ok) {
      setAnesthesiaForm(emptyAnesthesiaForm);
      setNotice('Anesthesia record started.');
    }
  }

  async function createPacu() {
    const ok = await act('/ot-depth/pacu', 'pacu', {
      patientId: pacuForm.patientId,
      otScheduleId: pacuForm.otScheduleId || null,
      aldreteScore: pacuForm.aldreteScore === '' ? null : Number(pacuForm.aldreteScore),
      painScore: pacuForm.painScore === '' ? null : Number(pacuForm.painScore),
      nausea: pacuForm.nausea,
      dischargeCriteriaMet: pacuForm.dischargeCriteriaMet,
    });
    if (ok) {
      setPacuForm(emptyPacuForm);
      setNotice('PACU admission recorded.');
    }
  }

  async function createImplant() {
    const ok = await act('/ot-depth/implants', 'implant', {
      patientId: implantForm.patientId,
      otScheduleId: implantForm.otScheduleId || null,
      implantCode: implantForm.implantCode,
      serialNumber: implantForm.serialNumber || null,
      lotNumber: implantForm.lotNumber || null,
      manufacturer: implantForm.manufacturer || null,
      expiryDate: implantForm.expiryDate || null,
    });
    if (ok) {
      setImplantForm(emptyImplantForm);
      setNotice('Implant trace recorded.');
    }
  }

  async function createCssd() {
    const ok = await act('/ot-depth/cssd-cycles', 'cssd', {
      setCode: cssdForm.setCode,
      setName: cssdForm.setName,
      washerCycle: cssdForm.washerCycle || null,
      sterilizerCode: cssdForm.sterilizerCode || null,
      biologicalIndicator: cssdForm.biologicalIndicator || null,
    });
    if (ok) {
      setCssdForm(emptyCssdForm);
      setNotice('CSSD cycle created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Scheduled cases', value: String(summary.scheduledCases ?? 0) },
        { label: 'Pending PAC', value: String(summary.pendingPac ?? 0) },
        { label: 'Approved PAC', value: String(summary.approvedPac ?? 0) },
        { label: 'Signed checklists', value: String(summary.signedChecklists ?? 0) },
        { label: 'Active anesthesia', value: String(summary.activeAnesthesia ?? 0) },
        { label: 'In PACU', value: String(summary.inPacu ?? 0) },
        { label: 'Implanted devices', value: String(summary.implantedDevices ?? 0) },
        { label: 'CSSD in progress', value: String(summary.cssdInProgress ?? 0) },
        { label: 'CSSD quarantined', value: String(summary.cssdQuarantined ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('OT Depth, PAC, Recovery & CSSD')}
        description="OT scheduling, pre-anaesthetic checks, WHO surgical safety checklist, anesthesia, PACU recovery, implant traceability and CSSD cycles."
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
            <TabsTrigger value="schedules">Scheduling</TabsTrigger>
            <TabsTrigger value="pac">PAC</TabsTrigger>
            <TabsTrigger value="checklists">WHO checklist</TabsTrigger>
            <TabsTrigger value="anesthesia">Anesthesia</TabsTrigger>
            <TabsTrigger value="pacu">PACU</TabsTrigger>
            <TabsTrigger value="implants">Implants</TabsTrigger>
            <TabsTrigger value="cssd">CSSD cycles</TabsTrigger>
          </TabsList>

          <TabsContent value="schedules">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Theatre</TableHead>
                      <TableHead>Procedure</TableHead>
                      <TableHead>Surgeon</TableHead>
                      <TableHead>Start</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {schedules.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No OT schedules recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {schedules.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.theatre}</TableCell>
                        <TableCell>{row.procedureName}</TableCell>
                        <TableCell>{row.surgeonName ?? '-'}</TableCell>
                        <TableCell>{row.scheduledStart}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="otdepthops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'SCHEDULED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `schedule-${row.id}`}
                                  onClick={() =>
                                    void act(`/ot-depth/schedules/${row.id}/status`, `schedule-${row.id}`, { status: 'IN_PROGRESS' }, 'PATCH')
                                  }
                                >
                                  Start case
                                </Button>
                              ) : null}
                              {row.status === 'IN_PROGRESS' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `schedule-${row.id}`}
                                  onClick={() =>
                                    void act(`/ot-depth/schedules/${row.id}/status`, `schedule-${row.id}`, { status: 'COMPLETED' }, 'PATCH')
                                  }
                                >
                                  Complete case
                                </Button>
                              ) : null}
                              {row.status !== 'CANCELLED' && row.status !== 'COMPLETED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `schedule-${row.id}`}
                                  onClick={() =>
                                    void act(`/ot-depth/schedules/${row.id}/status`, `schedule-${row.id}`, { status: 'CANCELLED' }, 'PATCH')
                                  }
                                >
                                  Cancel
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

              <Can anyOf="otdepthops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Schedule case</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Schedule patient ID" value={scheduleForm.patientId} onChange={(e) => setScheduleForm({ ...scheduleForm, patientId: e.target.value })} />
                      <Input label="Theatre" value={scheduleForm.theatre} onChange={(e) => setScheduleForm({ ...scheduleForm, theatre: e.target.value })} />
                      <Input label="Procedure" value={scheduleForm.procedureName} onChange={(e) => setScheduleForm({ ...scheduleForm, procedureName: e.target.value })} />
                      <Input label="Surgeon" value={scheduleForm.surgeonName} onChange={(e) => setScheduleForm({ ...scheduleForm, surgeonName: e.target.value })} />
                      <Input label="Anaesthetist" value={scheduleForm.anaesthetistName} onChange={(e) => setScheduleForm({ ...scheduleForm, anaesthetistName: e.target.value })} />
                      <Input label="Scheduled start" value={scheduleForm.scheduledStart} onChange={(e) => setScheduleForm({ ...scheduleForm, scheduledStart: e.target.value })} />
                      <Input label="Scheduled end" value={scheduleForm.scheduledEnd} onChange={(e) => setScheduleForm({ ...scheduleForm, scheduledEnd: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'schedule' || !scheduleForm.patientId.trim() || !scheduleForm.theatre.trim() || !scheduleForm.procedureName.trim()}
                        onClick={() => void createSchedule()}
                      >
                        Create OT schedule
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
                      <TableHead>Patient</TableHead>
                      <TableHead>ASA grade</TableHead>
                      <TableHead>Airway</TableHead>
                      <TableHead>Anaesthesia plan</TableHead>
                      <TableHead>Risks</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {pac.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No PAC assessments recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {pac.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.asaGrade ?? '-'}</TableCell>
                        <TableCell>{row.airwayAssessment ?? '-'}</TableCell>
                        <TableCell>{row.anaesthesiaPlan ?? '-'}</TableCell>
                        <TableCell>{row.risks ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="otdepthops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `pac-${row.id}`}
                                  onClick={() => void act(`/ot-depth/pac/${row.id}/status`, `pac-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                >
                                  Approve PAC
                                </Button>
                              ) : (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `pac-${row.id}`}
                                  onClick={() => void act(`/ot-depth/pac/${row.id}/status`, `pac-${row.id}`, { status: 'ON_HOLD' }, 'PATCH')}
                                >
                                  Put on hold
                                </Button>
                              )}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="otdepthops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New PAC assessment</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="PAC patient ID" value={pacForm.patientId} onChange={(e) => setPacForm({ ...pacForm, patientId: e.target.value })} />
                      <Input label="ASA grade" value={pacForm.asaGrade} onChange={(e) => setPacForm({ ...pacForm, asaGrade: e.target.value })} />
                      <Input label="Airway assessment" value={pacForm.airwayAssessment} onChange={(e) => setPacForm({ ...pacForm, airwayAssessment: e.target.value })} />
                      <Input label="Anaesthesia plan" value={pacForm.anaesthesiaPlan} onChange={(e) => setPacForm({ ...pacForm, anaesthesiaPlan: e.target.value })} />
                      <Input label="PAC risks" value={pacForm.risks} onChange={(e) => setPacForm({ ...pacForm, risks: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'pac' || !pacForm.patientId.trim()} onClick={() => void createPac()}>
                        Create PAC assessment
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="checklists">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Sign in</TableHead>
                      <TableHead>Time out</TableHead>
                      <TableHead>Sign out</TableHead>
                      <TableHead>Team</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {checklists.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No WHO checklists recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {checklists.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.signIn ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{row.timeOut ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{row.signOut ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{row.teamMembers ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="otdepthops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'SIGNED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `checklist-${row.id}`}
                                  onClick={() =>
                                    void act(
                                      `/ot-depth/checklists/${row.id}/status`,
                                      `checklist-${row.id}`,
                                      { status: 'SIGNED', signIn: true, timeOut: true, signOut: true },
                                      'PATCH',
                                    )
                                  }
                                >
                                  Sign checklist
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

              <Can anyOf="otdepthops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Start WHO checklist</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Checklist patient ID" value={checklistForm.patientId} onChange={(e) => setChecklistForm({ ...checklistForm, patientId: e.target.value })} />
                      <Input label="OT schedule ID" value={checklistForm.otScheduleId} onChange={(e) => setChecklistForm({ ...checklistForm, otScheduleId: e.target.value })} />
                      <Input label="Team members" value={checklistForm.teamMembers} onChange={(e) => setChecklistForm({ ...checklistForm, teamMembers: e.target.value })} />
                      <Input label="Checklist notes" value={checklistForm.notes} onChange={(e) => setChecklistForm({ ...checklistForm, notes: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'checklist' || !checklistForm.patientId.trim()} onClick={() => void createChecklist()}>
                        Create checklist
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="anesthesia">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Agents</TableHead>
                      <TableHead>Airway device</TableHead>
                      <TableHead>Started</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {anesthesia.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No anesthesia records.</TableCell>
                      </TableRow>
                    ) : null}
                    {anesthesia.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.anaesthesiaType}</TableCell>
                        <TableCell>{row.agents ?? '-'}</TableCell>
                        <TableCell>{row.airwayDevice ?? '-'}</TableCell>
                        <TableCell>{row.startedAt}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="otdepthops:write:case">
                            {row.status === 'IN_PROGRESS' ? (
                              <Button
                                size="sm"
                                disabled={busy === `anesthesia-${row.id}`}
                                onClick={() =>
                                  void act(`/ot-depth/anesthesia/${row.id}/status`, `anesthesia-${row.id}`, { status: 'COMPLETED' }, 'PATCH')
                                }
                              >
                                Complete anesthesia
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="otdepthops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Start anesthesia record</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Anesthesia patient ID" value={anesthesiaForm.patientId} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, patientId: e.target.value })} />
                      <Input label="Anesthesia schedule ID" value={anesthesiaForm.otScheduleId} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, otScheduleId: e.target.value })} />
                      <Input label="Anaesthesia type" value={anesthesiaForm.anaesthesiaType} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, anaesthesiaType: e.target.value })} />
                      <Input label="Agents" value={anesthesiaForm.agents} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, agents: e.target.value })} />
                      <Input label="Airway device" value={anesthesiaForm.airwayDevice} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, airwayDevice: e.target.value })} />
                      <Input label="Monitoring" value={anesthesiaForm.monitoring} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, monitoring: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'anesthesia' || !anesthesiaForm.patientId.trim() || !anesthesiaForm.anaesthesiaType.trim()}
                        onClick={() => void createAnesthesia()}
                      >
                        Create anesthesia record
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="pacu">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Aldrete</TableHead>
                      <TableHead>Pain</TableHead>
                      <TableHead>Nausea</TableHead>
                      <TableHead>Criteria met</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {pacu.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No PACU records.</TableCell>
                      </TableRow>
                    ) : null}
                    {pacu.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.aldreteScore ?? '-'}</TableCell>
                        <TableCell>{row.painScore ?? '-'}</TableCell>
                        <TableCell>{row.nausea ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{row.dischargeCriteriaMet ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="otdepthops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'IN_PACU' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `pacu-${row.id}`}
                                    onClick={() =>
                                      void act(
                                        `/ot-depth/pacu/${row.id}/status`,
                                        `pacu-${row.id}`,
                                        { status: 'DISCHARGED', dischargeCriteriaMet: true },
                                        'PATCH',
                                      )
                                    }
                                  >
                                    Discharge from PACU
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `pacu-${row.id}`}
                                    onClick={() =>
                                      void act(`/ot-depth/pacu/${row.id}/status`, `pacu-${row.id}`, { status: 'TRANSFERRED' }, 'PATCH')
                                    }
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

              <Can anyOf="otdepthops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Admit to PACU</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="PACU patient ID" value={pacuForm.patientId} onChange={(e) => setPacuForm({ ...pacuForm, patientId: e.target.value })} />
                      <Input label="PACU schedule ID" value={pacuForm.otScheduleId} onChange={(e) => setPacuForm({ ...pacuForm, otScheduleId: e.target.value })} />
                      <Input label="Aldrete score" value={pacuForm.aldreteScore} onChange={(e) => setPacuForm({ ...pacuForm, aldreteScore: e.target.value })} />
                      <Input label="Pain score" value={pacuForm.painScore} onChange={(e) => setPacuForm({ ...pacuForm, painScore: e.target.value })} />
                    </div>
                    <div style={{ display: 'flex', gap: 16 }}>
                      <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                        <input type="checkbox" checked={pacuForm.nausea} onChange={(e) => setPacuForm({ ...pacuForm, nausea: e.target.checked })} />
                        Nausea
                      </label>
                      <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                        <input
                          type="checkbox"
                          checked={pacuForm.dischargeCriteriaMet}
                          onChange={(e) => setPacuForm({ ...pacuForm, dischargeCriteriaMet: e.target.checked })}
                        />
                        Discharge criteria met
                      </label>
                    </div>
                    <div>
                      <Button disabled={busy === 'pacu' || !pacuForm.patientId.trim()} onClick={() => void createPacu()}>
                        Create PACU record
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
                      <TableHead>Patient</TableHead>
                      <TableHead>Implant code</TableHead>
                      <TableHead>Serial</TableHead>
                      <TableHead>Lot</TableHead>
                      <TableHead>Manufacturer</TableHead>
                      <TableHead>Expiry</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {implants.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No implants traced.</TableCell>
                      </TableRow>
                    ) : null}
                    {implants.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.implantCode}</TableCell>
                        <TableCell>{row.serialNumber ?? '-'}</TableCell>
                        <TableCell>{row.lotNumber ?? '-'}</TableCell>
                        <TableCell>{row.manufacturer ?? '-'}</TableCell>
                        <TableCell>{row.expiryDate ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="otdepthops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'IMPLANTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `implant-${row.id}`}
                                    onClick={() =>
                                      void act(`/ot-depth/implants/${row.id}/status`, `implant-${row.id}`, { status: 'EXPLANTED' }, 'PATCH')
                                    }
                                  >
                                    Explant
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `implant-${row.id}`}
                                    onClick={() =>
                                      void act(`/ot-depth/implants/${row.id}/status`, `implant-${row.id}`, { status: 'RETURNED' }, 'PATCH')
                                    }
                                  >
                                    Return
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

              <Can anyOf="otdepthops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Trace implant</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Implant patient ID" value={implantForm.patientId} onChange={(e) => setImplantForm({ ...implantForm, patientId: e.target.value })} />
                      <Input label="Implant schedule ID" value={implantForm.otScheduleId} onChange={(e) => setImplantForm({ ...implantForm, otScheduleId: e.target.value })} />
                      <Input label="Implant code" value={implantForm.implantCode} onChange={(e) => setImplantForm({ ...implantForm, implantCode: e.target.value })} />
                      <Input label="Serial number" value={implantForm.serialNumber} onChange={(e) => setImplantForm({ ...implantForm, serialNumber: e.target.value })} />
                      <Input label="Lot number" value={implantForm.lotNumber} onChange={(e) => setImplantForm({ ...implantForm, lotNumber: e.target.value })} />
                      <Input label="Manufacturer" value={implantForm.manufacturer} onChange={(e) => setImplantForm({ ...implantForm, manufacturer: e.target.value })} />
                      <Input label="Expiry date" value={implantForm.expiryDate} onChange={(e) => setImplantForm({ ...implantForm, expiryDate: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'implant' || !implantForm.patientId.trim() || !implantForm.implantCode.trim()}
                        onClick={() => void createImplant()}
                      >
                        Create implant trace
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="cssd">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Set code</TableHead>
                      <TableHead>Set name</TableHead>
                      <TableHead>Washer cycle</TableHead>
                      <TableHead>Sterilizer</TableHead>
                      <TableHead>Biological indicator</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {cssd.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No CSSD cycles recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {cssd.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.setCode}</TableCell>
                        <TableCell>{row.setName}</TableCell>
                        <TableCell>{row.washerCycle ?? '-'}</TableCell>
                        <TableCell>{row.sterilizerCode ?? '-'}</TableCell>
                        <TableCell>{row.biologicalIndicator ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="otdepthops:manage:cssd">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'IN_CSSD' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `cssd-${row.id}`}
                                  onClick={() =>
                                    void act(`/ot-depth/cssd-cycles/${row.id}/status`, `cssd-${row.id}`, { status: 'STERILISED' }, 'PATCH')
                                  }
                                >
                                  Mark sterilised
                                </Button>
                              ) : null}
                              {row.status === 'STERILISED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `cssd-${row.id}`}
                                  onClick={() => void act(`/ot-depth/cssd-cycles/${row.id}/status`, `cssd-${row.id}`, { status: 'ISSUED' }, 'PATCH')}
                                >
                                  Issue set
                                </Button>
                              ) : null}
                              {row.status !== 'QUARANTINED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `cssd-${row.id}`}
                                  onClick={() =>
                                    void act(`/ot-depth/cssd-cycles/${row.id}/status`, `cssd-${row.id}`, { status: 'QUARANTINED' }, 'PATCH')
                                  }
                                >
                                  Quarantine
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

              <Can anyOf="otdepthops:manage:cssd">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Start CSSD cycle</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Set code" value={cssdForm.setCode} onChange={(e) => setCssdForm({ ...cssdForm, setCode: e.target.value })} />
                      <Input label="Set name" value={cssdForm.setName} onChange={(e) => setCssdForm({ ...cssdForm, setName: e.target.value })} />
                      <Input label="Washer cycle" value={cssdForm.washerCycle} onChange={(e) => setCssdForm({ ...cssdForm, washerCycle: e.target.value })} />
                      <Input label="Sterilizer code" value={cssdForm.sterilizerCode} onChange={(e) => setCssdForm({ ...cssdForm, sterilizerCode: e.target.value })} />
                      <Input label="Biological indicator" value={cssdForm.biologicalIndicator} onChange={(e) => setCssdForm({ ...cssdForm, biologicalIndicator: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'cssd' || !cssdForm.setCode.trim() || !cssdForm.setName.trim()}
                        onClick={() => void createCssd()}
                      >
                        Create CSSD cycle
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
