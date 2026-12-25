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
  t,
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
type TabKey = 'sessions' | 'prescriptions' | 'water' | 'access' | 'labs';

interface Summary {
  sessionsToday: number;
  completedToday: number;
  activePrescriptions: number;
  waterQualityFails: number;
  activeAccesses: number;
}

interface Session {
  id: string;
  patientId: string;
  admissionId: string | null;
  sessionDate: string;
  shift: string;
  preWeightKg: number | null;
  postWeightKg: number | null;
  preBpSys: number | null;
  preBpDia: number | null;
  postBpSys: number | null;
  postBpDia: number | null;
  ufGoalMl: number | null;
  ufAchievedMl: number | null;
  bloodFlowMlMin: number | null;
  dialysateFlowMlMin: number | null;
  durationMin: number | null;
  accessType: string;
  dialyzerReuseCount: number | null;
  status: string;
  notes: string | null;
}

interface Prescription {
  id: string;
  patientId: string;
  dryWeightKg: number | null;
  dialysatePotassium: number | null;
  dialysateCalcium: number | null;
  dialysateBicarbonate: number | null;
  bloodFlowMlMin: number | null;
  durationMin: number | null;
  dialyzerType: string | null;
  targetUfMl: number | null;
  active: boolean;
  notes: string | null;
}

interface WaterQuality {
  id: string;
  testDate: string;
  samplePoint: string;
  totalChlorineMgL: number | null;
  hardnessMgL: number | null;
  bacterialCfuMl: number | null;
  endotoxinEuMl: number | null;
  status: string;
  actionTaken: string | null;
  notes: string | null;
}

interface Access {
  id: string;
  patientId: string;
  accessType: string;
  site: string | null;
  createdDate: string;
  status: string;
  lastCannulationDate: string | null;
  notes: string | null;
}

interface Lab {
  id: string;
  patientId: string;
  sessionId: string | null;
  testDate: string;
  hemoglobinGDl: number | null;
  potassiumMeqL: number | null;
  creatinineMgDl: number | null;
  ureaMgDl: number | null;
  albuminGDl: number | null;
  calciumMgDl: number | null;
  phosphorusMgDl: number | null;
  pthPgMl: number | null;
  epoDose: string | null;
  ironDose: string | null;
  notes: string | null;
}

const TABS: { key: TabKey; label: string }[] = [
  { key: 'sessions', label: 'Sessions' },
  { key: 'prescriptions', label: 'Prescriptions' },
  { key: 'water', label: 'Water quality' },
  { key: 'access', label: 'Access' },
  { key: 'labs', label: 'Labs' },
];

const WRITE_PERM = 'dialysisops:write:case';
const ACCESS_TYPES = ['AV_FISTULA', 'AV_GRAFT', 'CATHETER'];

const num = (value: string) => (value.trim() ? Number(value) : undefined);

function statusTone(status: string): BadgeVariant {
  switch (status) {
    case 'COMPLETED':
    case 'PASS':
    case 'ACTIVE':
      return 'success';
    case 'IN_PROGRESS':
    case 'PENDING':
      return 'warning';
    case 'CANCELLED':
    case 'FAIL':
    case 'FAILED':
    case 'THROMBOSED':
      return 'critical';
    case 'SCHEDULED':
      return 'information';
    default:
      return 'neutral';
  }
}

const emptySession = {
  patientId: '',
  sessionDate: '',
  shift: 'MORNING',
  accessType: 'AV_FISTULA',
  preWeightKg: '',
  postWeightKg: '',
  preBpSys: '',
  preBpDia: '',
  postBpSys: '',
  postBpDia: '',
  ufGoalMl: '',
  ufAchievedMl: '',
  bloodFlowMlMin: '',
  dialysateFlowMlMin: '',
  durationMin: '',
  dialyzerReuseCount: '',
  notes: '',
};

const emptyPrescription = {
  patientId: '',
  dryWeightKg: '',
  dialysatePotassium: '',
  dialysateCalcium: '',
  dialysateBicarbonate: '',
  bloodFlowMlMin: '',
  durationMin: '',
  dialyzerType: '',
  targetUfMl: '',
  notes: '',
};

const emptyWater = {
  testDate: '',
  samplePoint: '',
  status: 'PENDING',
  totalChlorineMgL: '',
  hardnessMgL: '',
  bacterialCfuMl: '',
  endotoxinEuMl: '',
  actionTaken: '',
  notes: '',
};

const emptyAccess = {
  patientId: '',
  accessType: 'AV_FISTULA',
  site: '',
  createdDate: '',
  status: 'ACTIVE',
  lastCannulationDate: '',
  notes: '',
};

const emptyLab = {
  patientId: '',
  testDate: '',
  hemoglobinGDl: '',
  potassiumMeqL: '',
  creatinineMgDl: '',
  ureaMgDl: '',
  albuminGDl: '',
  calciumMgDl: '',
  phosphorusMgDl: '',
  pthPgMl: '',
  epoDose: '',
  ironDose: '',
  notes: '',
};

/**
 * Dialysis operations (CLN-14 / IND-08 / PMNDP): sessions, prescriptions, water quality,
 * vascular access and dialysis labs.
 */
export function DialysisOpsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<TabKey>('sessions');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [sessions, setSessions] = useState<Session[]>([]);
  const [prescriptions, setPrescriptions] = useState<Prescription[]>([]);
  const [waterRows, setWaterRows] = useState<WaterQuality[]>([]);
  const [accessRows, setAccessRows] = useState<Access[]>([]);
  const [labs, setLabs] = useState<Lab[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [sessionForm, setSessionForm] = useState(emptySession);
  const [prescriptionForm, setPrescriptionForm] = useState(emptyPrescription);
  const [waterForm, setWaterForm] = useState(emptyWater);
  const [accessForm, setAccessForm] = useState(emptyAccess);
  const [labForm, setLabForm] = useState(emptyLab);

  const load = useCallback(async () => {
    try {
      const [summaryView, sessionList, prescriptionList, waterList, accessList, labList] = await Promise.all([
        apiFetch<Summary>('/dialysis-ops/summary').catch(() => null),
        apiFetch<Session[]>('/dialysis-ops/sessions').catch(() => [] as Session[]),
        apiFetch<Prescription[]>('/dialysis-ops/prescriptions').catch(() => [] as Prescription[]),
        apiFetch<WaterQuality[]>('/dialysis-ops/water-quality').catch(() => [] as WaterQuality[]),
        apiFetch<Access[]>('/dialysis-ops/access').catch(() => [] as Access[]),
        apiFetch<Lab[]>('/dialysis-ops/labs').catch(() => [] as Lab[]),
      ]);
      setSummary(summaryView ?? null);
      setSessions(sessionList ?? []);
      setPrescriptions(prescriptionList ?? []);
      setWaterRows(waterList ?? []);
      setAccessRows(accessList ?? []);
      setLabs(labList ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load dialysis operations data');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  useRealtimeRefresh(['dialysisops'], load);

  async function mutate(path: string, method: string, body: unknown, message: string, onSuccess?: () => void) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      setNotice(message);
      onSuccess?.();
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : message);
    } finally {
      setBusy(false);
    }
  }

  function saveSession() {
    if (!sessionForm.patientId.trim()) return setError('Patient ID is required.');
    void mutate(
      '/dialysis-ops/sessions',
      'POST',
      {
        patientId: sessionForm.patientId.trim(),
        sessionDate: sessionForm.sessionDate || undefined,
        shift: sessionForm.shift,
        accessType: sessionForm.accessType,
        preWeightKg: num(sessionForm.preWeightKg),
        postWeightKg: num(sessionForm.postWeightKg),
        preBpSys: num(sessionForm.preBpSys),
        preBpDia: num(sessionForm.preBpDia),
        postBpSys: num(sessionForm.postBpSys),
        postBpDia: num(sessionForm.postBpDia),
        ufGoalMl: num(sessionForm.ufGoalMl),
        ufAchievedMl: num(sessionForm.ufAchievedMl),
        bloodFlowMlMin: num(sessionForm.bloodFlowMlMin),
        dialysateFlowMlMin: num(sessionForm.dialysateFlowMlMin),
        durationMin: num(sessionForm.durationMin),
        dialyzerReuseCount: num(sessionForm.dialyzerReuseCount),
        notes: sessionForm.notes.trim() || undefined,
      },
      'Dialysis session saved',
      () => setSessionForm(emptySession),
    );
  }

  function savePrescription() {
    if (!prescriptionForm.patientId.trim()) return setError('Patient ID is required.');
    void mutate(
      '/dialysis-ops/prescriptions',
      'POST',
      {
        patientId: prescriptionForm.patientId.trim(),
        dryWeightKg: num(prescriptionForm.dryWeightKg),
        dialysatePotassium: num(prescriptionForm.dialysatePotassium),
        dialysateCalcium: num(prescriptionForm.dialysateCalcium),
        dialysateBicarbonate: num(prescriptionForm.dialysateBicarbonate),
        bloodFlowMlMin: num(prescriptionForm.bloodFlowMlMin),
        durationMin: num(prescriptionForm.durationMin),
        dialyzerType: prescriptionForm.dialyzerType.trim() || undefined,
        targetUfMl: num(prescriptionForm.targetUfMl),
        notes: prescriptionForm.notes.trim() || undefined,
      },
      'Dialysis prescription saved',
      () => setPrescriptionForm(emptyPrescription),
    );
  }

  function saveWater() {
    if (!waterForm.samplePoint.trim()) return setError('Sample point is required.');
    void mutate(
      '/dialysis-ops/water-quality',
      'POST',
      {
        testDate: waterForm.testDate || undefined,
        samplePoint: waterForm.samplePoint.trim(),
        status: waterForm.status,
        totalChlorineMgL: num(waterForm.totalChlorineMgL),
        hardnessMgL: num(waterForm.hardnessMgL),
        bacterialCfuMl: num(waterForm.bacterialCfuMl),
        endotoxinEuMl: num(waterForm.endotoxinEuMl),
        actionTaken: waterForm.actionTaken.trim() || undefined,
        notes: waterForm.notes.trim() || undefined,
      },
      'Water quality test saved',
      () => setWaterForm(emptyWater),
    );
  }

  function saveAccess() {
    if (!accessForm.patientId.trim()) return setError('Patient ID is required.');
    void mutate(
      '/dialysis-ops/access',
      'POST',
      {
        patientId: accessForm.patientId.trim(),
        accessType: accessForm.accessType,
        site: accessForm.site.trim() || undefined,
        createdDate: accessForm.createdDate || undefined,
        status: accessForm.status,
        lastCannulationDate: accessForm.lastCannulationDate || undefined,
        notes: accessForm.notes.trim() || undefined,
      },
      'Vascular access saved',
      () => setAccessForm(emptyAccess),
    );
  }

  function saveLab() {
    if (!labForm.patientId.trim()) return setError('Patient ID is required.');
    void mutate(
      '/dialysis-ops/labs',
      'POST',
      {
        patientId: labForm.patientId.trim(),
        testDate: labForm.testDate || undefined,
        hemoglobinGDl: num(labForm.hemoglobinGDl),
        potassiumMeqL: num(labForm.potassiumMeqL),
        creatinineMgDl: num(labForm.creatinineMgDl),
        ureaMgDl: num(labForm.ureaMgDl),
        albuminGDl: num(labForm.albuminGDl),
        calciumMgDl: num(labForm.calciumMgDl),
        phosphorusMgDl: num(labForm.phosphorusMgDl),
        pthPgMl: num(labForm.pthPgMl),
        epoDose: labForm.epoDose.trim() || undefined,
        ironDose: labForm.ironDose.trim() || undefined,
        notes: labForm.notes.trim() || undefined,
      },
      'Dialysis lab saved',
      () => setLabForm(emptyLab),
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Dialysis Operations')}
        description={t('Dialysis sessions, prescriptions, water quality, vascular access and labs.')}
        actions={
          <Button variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 12 }}>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Sessions today')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.sessionsToday ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Completed today')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.completedToday ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Active prescriptions')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.activePrescriptions ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Water quality fails')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.waterQualityFails ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Active accesses')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.activeAccesses ?? 0}</div>
          </ContentPanel>
        </div>

        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
          {TABS.map((entry) => (
            <Button
              key={entry.key}
              size="sm"
              variant={tab === entry.key ? 'primary' : 'outline'}
              onClick={() => setTab(entry.key)}
            >
              {t(entry.label)}
            </Button>
          ))}
        </div>

        {tab === 'sessions' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record dialysis session')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={sessionForm.patientId} onChange={(e) => setSessionForm({ ...sessionForm, patientId: e.target.value })} />
                  <Input label={t('Session date')} type="date" value={sessionForm.sessionDate} onChange={(e) => setSessionForm({ ...sessionForm, sessionDate: e.target.value })} />
                  <Select label={t('Shift')} value={sessionForm.shift} onChange={(e) => setSessionForm({ ...sessionForm, shift: e.target.value })}>
                    <option value="MORNING">{t('Morning')}</option>
                    <option value="EVENING">{t('Evening')}</option>
                    <option value="NIGHT">{t('Night')}</option>
                  </Select>
                  <Select label={t('Access type')} value={sessionForm.accessType} onChange={(e) => setSessionForm({ ...sessionForm, accessType: e.target.value })}>
                    {ACCESS_TYPES.map((a) => <option key={a} value={a}>{a}</option>)}
                  </Select>
                  <Input label={t('Pre weight kg')} type="number" step="0.1" value={sessionForm.preWeightKg} onChange={(e) => setSessionForm({ ...sessionForm, preWeightKg: e.target.value })} />
                  <Input label={t('Post weight kg')} type="number" step="0.1" value={sessionForm.postWeightKg} onChange={(e) => setSessionForm({ ...sessionForm, postWeightKg: e.target.value })} />
                  <Input label={t('Pre BP sys')} type="number" value={sessionForm.preBpSys} onChange={(e) => setSessionForm({ ...sessionForm, preBpSys: e.target.value })} />
                  <Input label={t('Pre BP dia')} type="number" value={sessionForm.preBpDia} onChange={(e) => setSessionForm({ ...sessionForm, preBpDia: e.target.value })} />
                  <Input label={t('Post BP sys')} type="number" value={sessionForm.postBpSys} onChange={(e) => setSessionForm({ ...sessionForm, postBpSys: e.target.value })} />
                  <Input label={t('Post BP dia')} type="number" value={sessionForm.postBpDia} onChange={(e) => setSessionForm({ ...sessionForm, postBpDia: e.target.value })} />
                  <Input label={t('UF goal ml')} type="number" value={sessionForm.ufGoalMl} onChange={(e) => setSessionForm({ ...sessionForm, ufGoalMl: e.target.value })} />
                  <Input label={t('UF achieved ml')} type="number" value={sessionForm.ufAchievedMl} onChange={(e) => setSessionForm({ ...sessionForm, ufAchievedMl: e.target.value })} />
                  <Input label={t('Blood flow ml/min')} type="number" value={sessionForm.bloodFlowMlMin} onChange={(e) => setSessionForm({ ...sessionForm, bloodFlowMlMin: e.target.value })} />
                  <Input label={t('Dialysate flow ml/min')} type="number" value={sessionForm.dialysateFlowMlMin} onChange={(e) => setSessionForm({ ...sessionForm, dialysateFlowMlMin: e.target.value })} />
                  <Input label={t('Duration min')} type="number" value={sessionForm.durationMin} onChange={(e) => setSessionForm({ ...sessionForm, durationMin: e.target.value })} />
                  <Input label={t('Dialyzer reuse count')} type="number" value={sessionForm.dialyzerReuseCount} onChange={(e) => setSessionForm({ ...sessionForm, dialyzerReuseCount: e.target.value })} />
                  <Input label={t('Notes')} value={sessionForm.notes} onChange={(e) => setSessionForm({ ...sessionForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveSession}>
                    {t('Save session')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Sessions')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Date')}</TableHead>
                    <TableHead>{t('Shift')}</TableHead>
                    <TableHead>{t('Access')}</TableHead>
                    <TableHead>{t('Pre / post weight')}</TableHead>
                    <TableHead>{t('Pre / post BP')}</TableHead>
                    <TableHead>{t('UF goal / achieved')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {sessions.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={9}>{t('No dialysis sessions.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {sessions.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.sessionDate}</TableCell>
                      <TableCell>{row.shift}</TableCell>
                      <TableCell>{row.accessType}</TableCell>
                      <TableCell>{row.preWeightKg ?? '-'} / {row.postWeightKg ?? '-'}</TableCell>
                      <TableCell>{row.preBpSys ?? '-'}/{row.preBpDia ?? '-'} → {row.postBpSys ?? '-'}/{row.postBpDia ?? '-'}</TableCell>
                      <TableCell>{row.ufGoalMl ?? '-'} / {row.ufAchievedMl ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf={WRITE_PERM}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status === 'SCHEDULED' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/dialysis-ops/sessions/${row.id}/status`, 'PATCH', { status: 'IN_PROGRESS' }, 'Session started')}>
                                {t('Start')}
                              </Button>
                            ) : null}
                            {row.status === 'IN_PROGRESS' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/dialysis-ops/sessions/${row.id}/status`, 'PATCH', { status: 'COMPLETED' }, 'Session completed')}>
                                {t('Complete')}
                              </Button>
                            ) : null}
                            {row.status === 'SCHEDULED' || row.status === 'IN_PROGRESS' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/dialysis-ops/sessions/${row.id}/status`, 'PATCH', { status: 'CANCELLED' }, 'Session cancelled')}>
                                {t('Cancel')}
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
          </>
        ) : null}

        {tab === 'prescriptions' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('New dialysis prescription')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={prescriptionForm.patientId} onChange={(e) => setPrescriptionForm({ ...prescriptionForm, patientId: e.target.value })} />
                  <Input label={t('Dry weight kg')} type="number" step="0.1" value={prescriptionForm.dryWeightKg} onChange={(e) => setPrescriptionForm({ ...prescriptionForm, dryWeightKg: e.target.value })} />
                  <Input label={t('Dialysate potassium')} type="number" step="0.1" value={prescriptionForm.dialysatePotassium} onChange={(e) => setPrescriptionForm({ ...prescriptionForm, dialysatePotassium: e.target.value })} />
                  <Input label={t('Dialysate calcium')} type="number" step="0.1" value={prescriptionForm.dialysateCalcium} onChange={(e) => setPrescriptionForm({ ...prescriptionForm, dialysateCalcium: e.target.value })} />
                  <Input label={t('Dialysate bicarbonate')} type="number" value={prescriptionForm.dialysateBicarbonate} onChange={(e) => setPrescriptionForm({ ...prescriptionForm, dialysateBicarbonate: e.target.value })} />
                  <Input label={t('Blood flow ml/min')} type="number" value={prescriptionForm.bloodFlowMlMin} onChange={(e) => setPrescriptionForm({ ...prescriptionForm, bloodFlowMlMin: e.target.value })} />
                  <Input label={t('Duration min')} type="number" value={prescriptionForm.durationMin} onChange={(e) => setPrescriptionForm({ ...prescriptionForm, durationMin: e.target.value })} />
                  <Input label={t('Dialyzer type')} value={prescriptionForm.dialyzerType} onChange={(e) => setPrescriptionForm({ ...prescriptionForm, dialyzerType: e.target.value })} />
                  <Input label={t('Target UF ml')} type="number" value={prescriptionForm.targetUfMl} onChange={(e) => setPrescriptionForm({ ...prescriptionForm, targetUfMl: e.target.value })} />
                  <Input label={t('Notes')} value={prescriptionForm.notes} onChange={(e) => setPrescriptionForm({ ...prescriptionForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={savePrescription}>
                    {t('Save prescription')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Prescriptions')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Dry weight')}</TableHead>
                    <TableHead>{t('Dialysate K / Ca / HCO3')}</TableHead>
                    <TableHead>{t('Blood flow / duration')}</TableHead>
                    <TableHead>{t('Dialyzer')}</TableHead>
                    <TableHead>{t('Target UF')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {prescriptions.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={8}>{t('No dialysis prescriptions.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {prescriptions.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.dryWeightKg ?? '-'}</TableCell>
                      <TableCell>{row.dialysatePotassium ?? '-'} / {row.dialysateCalcium ?? '-'} / {row.dialysateBicarbonate ?? '-'}</TableCell>
                      <TableCell>{row.bloodFlowMlMin ?? '-'} / {row.durationMin ?? '-'}</TableCell>
                      <TableCell>{row.dialyzerType ?? '-'}</TableCell>
                      <TableCell>{row.targetUfMl ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={row.active ? 'success' : 'neutral'}>{row.active ? t('Active') : t('Inactive')}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf={WRITE_PERM}>
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/dialysis-ops/prescriptions/${row.id}/status`, 'PATCH', { active: !row.active }, row.active ? 'Prescription deactivated' : 'Prescription activated')}>
                            {row.active ? t('Deactivate') : t('Activate')}
                          </Button>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'water' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record water quality test')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Test date')} type="date" value={waterForm.testDate} onChange={(e) => setWaterForm({ ...waterForm, testDate: e.target.value })} />
                  <Input label={t('Sample point')} value={waterForm.samplePoint} onChange={(e) => setWaterForm({ ...waterForm, samplePoint: e.target.value })} />
                  <Select label={t('Status')} value={waterForm.status} onChange={(e) => setWaterForm({ ...waterForm, status: e.target.value })}>
                    <option value="PENDING">PENDING</option>
                    <option value="PASS">PASS</option>
                    <option value="FAIL">FAIL</option>
                  </Select>
                  <Input label={t('Total chlorine mg/L')} type="number" step="0.01" value={waterForm.totalChlorineMgL} onChange={(e) => setWaterForm({ ...waterForm, totalChlorineMgL: e.target.value })} />
                  <Input label={t('Hardness mg/L')} type="number" step="0.1" value={waterForm.hardnessMgL} onChange={(e) => setWaterForm({ ...waterForm, hardnessMgL: e.target.value })} />
                  <Input label={t('Bacterial CFU/ml')} type="number" step="0.1" value={waterForm.bacterialCfuMl} onChange={(e) => setWaterForm({ ...waterForm, bacterialCfuMl: e.target.value })} />
                  <Input label={t('Endotoxin EU/ml')} type="number" step="0.01" value={waterForm.endotoxinEuMl} onChange={(e) => setWaterForm({ ...waterForm, endotoxinEuMl: e.target.value })} />
                  <Input label={t('Action taken')} value={waterForm.actionTaken} onChange={(e) => setWaterForm({ ...waterForm, actionTaken: e.target.value })} />
                  <Input label={t('Notes')} value={waterForm.notes} onChange={(e) => setWaterForm({ ...waterForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveWater}>
                    {t('Save water quality')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Water quality')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Date')}</TableHead>
                    <TableHead>{t('Sample point')}</TableHead>
                    <TableHead>{t('Chlorine')}</TableHead>
                    <TableHead>{t('Hardness')}</TableHead>
                    <TableHead>{t('Bacterial CFU')}</TableHead>
                    <TableHead>{t('Endotoxin')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead>{t('Action taken')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {waterRows.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={9}>{t('No water quality tests.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {waterRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.testDate}</TableCell>
                      <TableCell>{row.samplePoint}</TableCell>
                      <TableCell>{row.totalChlorineMgL ?? '-'}</TableCell>
                      <TableCell>{row.hardnessMgL ?? '-'}</TableCell>
                      <TableCell>{row.bacterialCfuMl ?? '-'}</TableCell>
                      <TableCell>{row.endotoxinEuMl ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>{row.actionTaken ?? '-'}</TableCell>
                      <TableCell>
                        <Can anyOf={WRITE_PERM}>
                          <div style={{ display: 'flex', gap: 6 }}>
                            {row.status !== 'PASS' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/dialysis-ops/water-quality/${row.id}/status`, 'PATCH', { status: 'PASS' }, 'Water quality marked pass')}>
                                {t('Mark pass')}
                              </Button>
                            ) : null}
                            {row.status !== 'FAIL' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/dialysis-ops/water-quality/${row.id}/status`, 'PATCH', { status: 'FAIL' }, 'Water quality marked fail')}>
                                {t('Mark fail')}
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
          </>
        ) : null}

        {tab === 'access' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record vascular access')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={accessForm.patientId} onChange={(e) => setAccessForm({ ...accessForm, patientId: e.target.value })} />
                  <Select label={t('Access type')} value={accessForm.accessType} onChange={(e) => setAccessForm({ ...accessForm, accessType: e.target.value })}>
                    {ACCESS_TYPES.map((a) => <option key={a} value={a}>{a}</option>)}
                  </Select>
                  <Input label={t('Site')} value={accessForm.site} onChange={(e) => setAccessForm({ ...accessForm, site: e.target.value })} />
                  <Input label={t('Created date')} type="date" value={accessForm.createdDate} onChange={(e) => setAccessForm({ ...accessForm, createdDate: e.target.value })} />
                  <Select label={t('Status')} value={accessForm.status} onChange={(e) => setAccessForm({ ...accessForm, status: e.target.value })}>
                    <option value="ACTIVE">ACTIVE</option>
                    <option value="FAILED">FAILED</option>
                    <option value="THROMBOSED">THROMBOSED</option>
                    <option value="REVISED">REVISED</option>
                  </Select>
                  <Input label={t('Last cannulation date')} type="date" value={accessForm.lastCannulationDate} onChange={(e) => setAccessForm({ ...accessForm, lastCannulationDate: e.target.value })} />
                  <Input label={t('Notes')} value={accessForm.notes} onChange={(e) => setAccessForm({ ...accessForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveAccess}>
                    {t('Save access')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Vascular access')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Type')}</TableHead>
                    <TableHead>{t('Site')}</TableHead>
                    <TableHead>{t('Created')}</TableHead>
                    <TableHead>{t('Last cannulation')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {accessRows.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No vascular access records.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {accessRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.accessType}</TableCell>
                      <TableCell>{row.site ?? '-'}</TableCell>
                      <TableCell>{row.createdDate}</TableCell>
                      <TableCell>{row.lastCannulationDate ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf={WRITE_PERM}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status !== 'ACTIVE' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/dialysis-ops/access/${row.id}/status`, 'PATCH', { status: 'ACTIVE' }, 'Access reactivated')}>
                                {t('Reactivate')}
                              </Button>
                            ) : null}
                            {row.status !== 'FAILED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/dialysis-ops/access/${row.id}/status`, 'PATCH', { status: 'FAILED' }, 'Access marked failed')}>
                                {t('Mark failed')}
                              </Button>
                            ) : null}
                            {row.status !== 'THROMBOSED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/dialysis-ops/access/${row.id}/status`, 'PATCH', { status: 'THROMBOSED' }, 'Access marked thrombosed')}>
                                {t('Mark thrombosed')}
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
          </>
        ) : null}

        {tab === 'labs' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record dialysis lab')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={labForm.patientId} onChange={(e) => setLabForm({ ...labForm, patientId: e.target.value })} />
                  <Input label={t('Test date')} type="date" value={labForm.testDate} onChange={(e) => setLabForm({ ...labForm, testDate: e.target.value })} />
                  <Input label={t('Hemoglobin g/dL')} type="number" step="0.1" value={labForm.hemoglobinGDl} onChange={(e) => setLabForm({ ...labForm, hemoglobinGDl: e.target.value })} />
                  <Input label={t('Potassium mEq/L')} type="number" step="0.1" value={labForm.potassiumMeqL} onChange={(e) => setLabForm({ ...labForm, potassiumMeqL: e.target.value })} />
                  <Input label={t('Creatinine mg/dL')} type="number" step="0.1" value={labForm.creatinineMgDl} onChange={(e) => setLabForm({ ...labForm, creatinineMgDl: e.target.value })} />
                  <Input label={t('Urea mg/dL')} type="number" step="0.1" value={labForm.ureaMgDl} onChange={(e) => setLabForm({ ...labForm, ureaMgDl: e.target.value })} />
                  <Input label={t('Albumin g/dL')} type="number" step="0.1" value={labForm.albuminGDl} onChange={(e) => setLabForm({ ...labForm, albuminGDl: e.target.value })} />
                  <Input label={t('Calcium mg/dL')} type="number" step="0.1" value={labForm.calciumMgDl} onChange={(e) => setLabForm({ ...labForm, calciumMgDl: e.target.value })} />
                  <Input label={t('Phosphorus mg/dL')} type="number" step="0.1" value={labForm.phosphorusMgDl} onChange={(e) => setLabForm({ ...labForm, phosphorusMgDl: e.target.value })} />
                  <Input label={t('PTH pg/mL')} type="number" step="0.1" value={labForm.pthPgMl} onChange={(e) => setLabForm({ ...labForm, pthPgMl: e.target.value })} />
                  <Input label={t('EPO dose')} value={labForm.epoDose} onChange={(e) => setLabForm({ ...labForm, epoDose: e.target.value })} />
                  <Input label={t('Iron dose')} value={labForm.ironDose} onChange={(e) => setLabForm({ ...labForm, ironDose: e.target.value })} />
                  <Input label={t('Notes')} value={labForm.notes} onChange={(e) => setLabForm({ ...labForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveLab}>
                    {t('Save lab')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Dialysis labs')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Date')}</TableHead>
                    <TableHead>{t('Hb')}</TableHead>
                    <TableHead>{t('K / Creat / Urea')}</TableHead>
                    <TableHead>{t('Alb / Ca / P')}</TableHead>
                    <TableHead>{t('PTH')}</TableHead>
                    <TableHead>{t('EPO / iron')}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {labs.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No dialysis labs.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {labs.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.testDate}</TableCell>
                      <TableCell>{row.hemoglobinGDl ?? '-'}</TableCell>
                      <TableCell>{row.potassiumMeqL ?? '-'} / {row.creatinineMgDl ?? '-'} / {row.ureaMgDl ?? '-'}</TableCell>
                      <TableCell>{row.albuminGDl ?? '-'} / {row.calciumMgDl ?? '-'} / {row.phosphorusMgDl ?? '-'}</TableCell>
                      <TableCell>{row.pthPgMl ?? '-'}</TableCell>
                      <TableCell>{[row.epoDose, row.ironDose].filter(Boolean).join(' / ') || '-'}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}
      </Stack>
    </div>
  );
}
