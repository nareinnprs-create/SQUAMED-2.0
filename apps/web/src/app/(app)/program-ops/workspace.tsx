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
type TabKey = 'immunization' | 'followups' | 'ntep' | 'ncd' | 'telemanas' | 'sickle';

interface Summary {
  immunizationsDue: number;
  openFollowupTasks: number;
  ntepOnTreatment: number;
  ncdHighRisk: number;
  teleManasOpen: number;
  sickleThalUnstable: number;
}

interface Immunization {
  id: string;
  patientId: string;
  vaccineCode: string;
  vaccineName: string;
  doseNumber: number;
  administeredDate: string | null;
  batchNumber: string | null;
  administeredBy: string | null;
  nextDueDate: string | null;
  status: string;
  notes: string | null;
}

interface FollowupTask {
  id: string;
  patientId: string;
  programCode: string;
  taskType: string;
  dueDate: string | null;
  status: string;
  assignedTo: string | null;
  notes: string | null;
}

interface NtepTreatment {
  id: string;
  patientId: string;
  nikshayReference: string | null;
  regimen: string;
  phase: string;
  startDate: string;
  plannedEndDate: string | null;
  status: string;
  adherencePct: number | null;
  notes: string | null;
}

interface NcdScreening {
  id: string;
  patientId: string;
  condition: string;
  screeningDate: string;
  bpSys: number | null;
  bpDia: number | null;
  bloodSugarMgDl: number | null;
  riskLevel: string;
  referred: boolean;
  notes: string | null;
}

interface TeleManasReferral {
  id: string;
  patientId: string;
  reason: string | null;
  riskAssessment: string;
  referredAt: string;
  status: string;
  notes: string | null;
}

interface SickleThalFollowup {
  id: string;
  patientId: string;
  condition: string;
  visitDate: string;
  hemoglobinGDl: number | null;
  transfusionRequired: boolean;
  hydroxyurea: boolean;
  painCrisis: boolean;
  status: string;
  notes: string | null;
}

const TABS: { key: TabKey; label: string }[] = [
  { key: 'immunization', label: 'Immunization' },
  { key: 'followups', label: 'Follow-up tasks' },
  { key: 'ntep', label: 'NTEP' },
  { key: 'ncd', label: 'NCD screening' },
  { key: 'telemanas', label: 'Tele-MANAS' },
  { key: 'sickle', label: 'Sickle/Thalassemia' },
];

const WRITE_PERM = 'programops:write:case';

const PROGRAMS = [
  'NTEP',
  'HIV_ICTC',
  'NP_NCD',
  'NMHP_TELE_MANAS',
  'PMNDP_DIALYSIS',
  'SICKLE_CELL',
  'THALASSEMIA',
  'UIP',
];
const TASK_TYPES = ['SCREENING', 'REVIEW', 'ADHERENCE', 'COUNSELLING', 'LAB', 'VISIT'];
const NCD_CONDITIONS = ['HYPERTENSION', 'DIABETES', 'ORAL_CANCER', 'BREAST_CANCER', 'CERVICAL_CANCER', 'COPD'];
const RISK_LEVELS = ['LOW', 'MEDIUM', 'HIGH'];

const num = (value: string) => (value.trim() ? Number(value) : undefined);
const floatNum = (value: string) => (value.trim() ? Number(value) : undefined);

function statusTone(status: string): BadgeVariant {
  if (['ADMINISTERED', 'DONE', 'COMPLETED', 'STABLE', 'ACCEPTED'].includes(status)) return 'success';
  if (['OVERDUE', 'MISSED', 'LOST_TO_FOLLOWUP', 'FAILED', 'UNSTABLE', 'REFUSED', 'CANCELLED', 'CLOSED'].includes(status)) return 'critical';
  if (['DUE', 'OPEN', 'ON_TREATMENT', 'REFERRED', 'FOLLOW_UP', 'HIGH', 'MEDIUM'].includes(status)) return 'warning';
  return 'information';
}

function riskTone(level: string): BadgeVariant {
  if (level === 'HIGH') return 'critical';
  if (level === 'MEDIUM') return 'warning';
  return 'information';
}

const emptyImmunization = {
  patientId: '',
  vaccineCode: '',
  vaccineName: '',
  doseNumber: '1',
  nextDueDate: '',
  batchNumber: '',
  notes: '',
};

const emptyFollowup = {
  patientId: '',
  programCode: 'NTEP',
  taskType: 'REVIEW',
  dueDate: '',
  notes: '',
};

const emptyNtep = {
  patientId: '',
  nikshayReference: '',
  regimen: 'CATEGORY_I',
  phase: 'INTENSIVE',
  startDate: '',
  plannedEndDate: '',
  adherencePct: '',
  notes: '',
};

const emptyNcd = {
  patientId: '',
  condition: 'HYPERTENSION',
  screeningDate: '',
  bpSys: '',
  bpDia: '',
  bloodSugarMgDl: '',
  riskLevel: 'LOW',
  referred: false,
  notes: '',
};

const emptyTele = {
  patientId: '',
  reason: '',
  riskAssessment: 'LOW',
  notes: '',
};

const emptySickle = {
  patientId: '',
  condition: 'SICKLE_CELL',
  visitDate: '',
  hemoglobinGDl: '',
  transfusionRequired: false,
  hydroxyurea: false,
  painCrisis: false,
  status: 'STABLE',
  notes: '',
};

/**
 * India National Program Follow-up & Immunization (IND-01/02/03/05/CLN-10/CLN-12):
 * immunization records, program follow-up tasks, NTEP, NCD screening, Tele-MANAS and sickle/thalassemia follow-up.
 */
export function ProgramOpsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<TabKey>('immunization');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [immunizations, setImmunizations] = useState<Immunization[]>([]);
  const [followups, setFollowups] = useState<FollowupTask[]>([]);
  const [ntep, setNtep] = useState<NtepTreatment[]>([]);
  const [ncd, setNcd] = useState<NcdScreening[]>([]);
  const [tele, setTele] = useState<TeleManasReferral[]>([]);
  const [sickle, setSickle] = useState<SickleThalFollowup[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [immForm, setImmForm] = useState(emptyImmunization);
  const [followupForm, setFollowupForm] = useState(emptyFollowup);
  const [ntepForm, setNtepForm] = useState(emptyNtep);
  const [ncdForm, setNcdForm] = useState(emptyNcd);
  const [teleForm, setTeleForm] = useState(emptyTele);
  const [sickleForm, setSickleForm] = useState(emptySickle);

  const load = useCallback(async () => {
    try {
      const [summaryView, immList, followupList, ntepList, ncdList, teleList, sickleList] = await Promise.all([
        apiFetch<Summary>('/program-ops/summary').catch(() => null),
        apiFetch<Immunization[]>('/program-ops/immunizations').catch(() => [] as Immunization[]),
        apiFetch<FollowupTask[]>('/program-ops/followups').catch(() => [] as FollowupTask[]),
        apiFetch<NtepTreatment[]>('/program-ops/ntep').catch(() => [] as NtepTreatment[]),
        apiFetch<NcdScreening[]>('/program-ops/ncd').catch(() => [] as NcdScreening[]),
        apiFetch<TeleManasReferral[]>('/program-ops/tele-manas').catch(() => [] as TeleManasReferral[]),
        apiFetch<SickleThalFollowup[]>('/program-ops/sickle-thal').catch(() => [] as SickleThalFollowup[]),
      ]);
      setSummary(summaryView ?? null);
      setImmunizations(immList ?? []);
      setFollowups(followupList ?? []);
      setNtep(ntepList ?? []);
      setNcd(ncdList ?? []);
      setTele(teleList ?? []);
      setSickle(sickleList ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load national program follow-up data');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  useRealtimeRefresh(['programops'], load);

  async function run(action: () => Promise<unknown>, message: string) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await action();
      setNotice(message);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Action failed');
    } finally {
      setBusy(false);
    }
  }

  async function saveImmunization() {
    if (!immForm.patientId.trim() || !immForm.vaccineCode.trim() || !immForm.vaccineName.trim()) {
      setError('Patient ID, vaccine code and vaccine name are required.');
      return;
    }
    await run(async () => {
      await apiFetch('/program-ops/immunizations', {
        method: 'POST',
        body: JSON.stringify({
          patientId: immForm.patientId.trim(),
          vaccineCode: immForm.vaccineCode.trim(),
          vaccineName: immForm.vaccineName.trim(),
          doseNumber: num(immForm.doseNumber),
          nextDueDate: immForm.nextDueDate || undefined,
          batchNumber: immForm.batchNumber.trim() || undefined,
          notes: immForm.notes.trim() || undefined,
        }),
      });
      setImmForm(emptyImmunization);
    }, 'Immunization record saved.');
  }

  async function updateImmunizationStatus(row: Immunization, status: string) {
    await run(
      () =>
        apiFetch(`/program-ops/immunizations/${encodeURIComponent(row.id)}/status`, {
          method: 'PATCH',
          body: JSON.stringify({ status }),
        }),
      `Immunization marked ${status}.`,
    );
  }

  async function saveFollowup() {
    if (!followupForm.patientId.trim()) {
      setError('Patient ID is required.');
      return;
    }
    await run(async () => {
      await apiFetch('/program-ops/followups', {
        method: 'POST',
        body: JSON.stringify({
          patientId: followupForm.patientId.trim(),
          programCode: followupForm.programCode,
          taskType: followupForm.taskType,
          dueDate: followupForm.dueDate || undefined,
          notes: followupForm.notes.trim() || undefined,
        }),
      });
      setFollowupForm(emptyFollowup);
    }, 'Follow-up task created.');
  }

  async function updateFollowupStatus(row: FollowupTask, status: string) {
    await run(
      () =>
        apiFetch(`/program-ops/followups/${encodeURIComponent(row.id)}/status`, {
          method: 'PATCH',
          body: JSON.stringify({ status }),
        }),
      `Follow-up task marked ${status}.`,
    );
  }

  async function saveNtep() {
    if (!ntepForm.patientId.trim()) {
      setError('Patient ID is required.');
      return;
    }
    await run(async () => {
      await apiFetch('/program-ops/ntep', {
        method: 'POST',
        body: JSON.stringify({
          patientId: ntepForm.patientId.trim(),
          nikshayReference: ntepForm.nikshayReference.trim() || undefined,
          regimen: ntepForm.regimen,
          phase: ntepForm.phase,
          startDate: ntepForm.startDate || undefined,
          plannedEndDate: ntepForm.plannedEndDate || undefined,
          adherencePct: num(ntepForm.adherencePct),
          notes: ntepForm.notes.trim() || undefined,
        }),
      });
      setNtepForm(emptyNtep);
    }, 'NTEP treatment started.');
  }

  async function updateNtepStatus(row: NtepTreatment, status: string) {
    await run(
      () =>
        apiFetch(`/program-ops/ntep/${encodeURIComponent(row.id)}/status`, {
          method: 'PATCH',
          body: JSON.stringify({ status }),
        }),
      `NTEP treatment marked ${status}.`,
    );
  }

  async function saveNcd() {
    if (!ncdForm.patientId.trim()) {
      setError('Patient ID is required.');
      return;
    }
    await run(async () => {
      await apiFetch('/program-ops/ncd', {
        method: 'POST',
        body: JSON.stringify({
          patientId: ncdForm.patientId.trim(),
          condition: ncdForm.condition,
          screeningDate: ncdForm.screeningDate || undefined,
          bpSys: num(ncdForm.bpSys),
          bpDia: num(ncdForm.bpDia),
          bloodSugarMgDl: num(ncdForm.bloodSugarMgDl),
          riskLevel: ncdForm.riskLevel,
          referred: ncdForm.referred,
          notes: ncdForm.notes.trim() || undefined,
        }),
      });
      setNcdForm(emptyNcd);
    }, 'NCD screening saved.');
  }

  async function updateNcdReferred(row: NcdScreening, referred: boolean) {
    await run(
      () =>
        apiFetch(`/program-ops/ncd/${encodeURIComponent(row.id)}/status`, {
          method: 'PATCH',
          body: JSON.stringify({ referred }),
        }),
      referred ? 'Screening marked referred.' : 'Screening marked not referred.',
    );
  }

  async function saveTele() {
    if (!teleForm.patientId.trim()) {
      setError('Patient ID is required.');
      return;
    }
    await run(async () => {
      await apiFetch('/program-ops/tele-manas', {
        method: 'POST',
        body: JSON.stringify({
          patientId: teleForm.patientId.trim(),
          reason: teleForm.reason.trim() || undefined,
          riskAssessment: teleForm.riskAssessment,
          notes: teleForm.notes.trim() || undefined,
        }),
      });
      setTeleForm(emptyTele);
    }, 'Tele-MANAS referral created.');
  }

  async function updateTeleStatus(row: TeleManasReferral, status: string) {
    await run(
      () =>
        apiFetch(`/program-ops/tele-manas/${encodeURIComponent(row.id)}/status`, {
          method: 'PATCH',
          body: JSON.stringify({ status }),
        }),
      `Tele-MANAS referral marked ${status}.`,
    );
  }

  async function saveSickle() {
    if (!sickleForm.patientId.trim()) {
      setError('Patient ID is required.');
      return;
    }
    await run(async () => {
      await apiFetch('/program-ops/sickle-thal', {
        method: 'POST',
        body: JSON.stringify({
          patientId: sickleForm.patientId.trim(),
          condition: sickleForm.condition,
          visitDate: sickleForm.visitDate || undefined,
          hemoglobinGDl: floatNum(sickleForm.hemoglobinGDl),
          transfusionRequired: sickleForm.transfusionRequired,
          hydroxyurea: sickleForm.hydroxyurea,
          painCrisis: sickleForm.painCrisis,
          status: sickleForm.status,
          notes: sickleForm.notes.trim() || undefined,
        }),
      });
      setSickleForm(emptySickle);
    }, 'Sickle/thalassemia follow-up saved.');
  }

  async function updateSickleStatus(row: SickleThalFollowup, status: string) {
    await run(
      () =>
        apiFetch(`/program-ops/sickle-thal/${encodeURIComponent(row.id)}/status`, {
          method: 'PATCH',
          body: JSON.stringify({ status }),
        }),
      `Follow-up marked ${status}.`,
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('National Program Follow-up & Immunization')}
        description={t('Immunization, national program follow-up tasks, NTEP, NCD screening, Tele-MANAS and sickle/thalassemia follow-up.')}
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
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Immunizations due')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.immunizationsDue ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Open follow-up tasks')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.openFollowupTasks ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('NTEP on treatment')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.ntepOnTreatment ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('NCD high-risk')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.ncdHighRisk ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Tele-MANAS referrals open')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.teleManasOpen ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Sickle/Thal unstable')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.sickleThalUnstable ?? 0}</div>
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

        {tab === 'immunization' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record immunization')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={immForm.patientId} onChange={(e) => setImmForm({ ...immForm, patientId: e.target.value })} />
                  <Input label={t('Vaccine code')} value={immForm.vaccineCode} onChange={(e) => setImmForm({ ...immForm, vaccineCode: e.target.value })} />
                  <Input label={t('Vaccine name')} value={immForm.vaccineName} onChange={(e) => setImmForm({ ...immForm, vaccineName: e.target.value })} />
                  <Input label={t('Dose number')} type="number" value={immForm.doseNumber} onChange={(e) => setImmForm({ ...immForm, doseNumber: e.target.value })} />
                  <Input label={t('Next due date')} type="date" value={immForm.nextDueDate} onChange={(e) => setImmForm({ ...immForm, nextDueDate: e.target.value })} />
                  <Input label={t('Batch number')} value={immForm.batchNumber} onChange={(e) => setImmForm({ ...immForm, batchNumber: e.target.value })} />
                  <Input label={t('Notes')} value={immForm.notes} onChange={(e) => setImmForm({ ...immForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveImmunization()}>
                    {t('Record immunization')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Immunization records')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Vaccine')}</TableHead>
                    <TableHead>{t('Dose')}</TableHead>
                    <TableHead>{t('Administered')}</TableHead>
                    <TableHead>{t('Next due')}</TableHead>
                    <TableHead>{t('Batch')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {immunizations.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={8}>{t('No immunization records.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {immunizations.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>
                        <div style={{ fontWeight: 600 }}>{row.vaccineName}</div>
                        <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{row.vaccineCode}</div>
                      </TableCell>
                      <TableCell>{row.doseNumber}</TableCell>
                      <TableCell>{row.administeredDate ?? '-'}</TableCell>
                      <TableCell>{row.nextDueDate ?? '-'}</TableCell>
                      <TableCell>{row.batchNumber ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        {row.status !== 'ADMINISTERED' ? (
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              <Button size="sm" disabled={busy} onClick={() => void updateImmunizationStatus(row, 'ADMINISTERED')}>
                                {t('Mark administered')}
                              </Button>
                              {row.status === 'DUE' ? (
                                <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateImmunizationStatus(row, 'OVERDUE')}>
                                  {t('Mark overdue')}
                                </Button>
                              ) : null}
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateImmunizationStatus(row, 'REFUSED')}>
                                {t('Refuse')}
                              </Button>
                            </div>
                          </Can>
                        ) : null}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'followups' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Create follow-up task')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={followupForm.patientId} onChange={(e) => setFollowupForm({ ...followupForm, patientId: e.target.value })} />
                  <Select label={t('Program')} value={followupForm.programCode} onChange={(e) => setFollowupForm({ ...followupForm, programCode: e.target.value })}>
                    {PROGRAMS.map((p) => (
                      <option key={p} value={p}>
                        {p}
                      </option>
                    ))}
                  </Select>
                  <Select label={t('Task type')} value={followupForm.taskType} onChange={(e) => setFollowupForm({ ...followupForm, taskType: e.target.value })}>
                    {TASK_TYPES.map((tt) => (
                      <option key={tt} value={tt}>
                        {tt}
                      </option>
                    ))}
                  </Select>
                  <Input label={t('Due date')} type="date" value={followupForm.dueDate} onChange={(e) => setFollowupForm({ ...followupForm, dueDate: e.target.value })} />
                  <Input label={t('Notes')} value={followupForm.notes} onChange={(e) => setFollowupForm({ ...followupForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveFollowup()}>
                    {t('Create follow-up task')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Follow-up tasks')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Program')}</TableHead>
                    <TableHead>{t('Task type')}</TableHead>
                    <TableHead>{t('Due date')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead>{t('Notes')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {followups.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No follow-up tasks.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {followups.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.programCode}</TableCell>
                      <TableCell>{row.taskType}</TableCell>
                      <TableCell>{row.dueDate ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>{row.notes ?? '-'}</TableCell>
                      <TableCell>
                        {row.status === 'OPEN' ? (
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              <Button size="sm" disabled={busy} onClick={() => void updateFollowupStatus(row, 'DONE')}>
                                {t('Mark done')}
                              </Button>
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateFollowupStatus(row, 'MISSED')}>
                                {t('Mark missed')}
                              </Button>
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateFollowupStatus(row, 'CANCELLED')}>
                                {t('Cancel')}
                              </Button>
                            </div>
                          </Can>
                        ) : null}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'ntep' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Start NTEP treatment')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={ntepForm.patientId} onChange={(e) => setNtepForm({ ...ntepForm, patientId: e.target.value })} />
                  <Input label={t('Nikshay reference')} value={ntepForm.nikshayReference} onChange={(e) => setNtepForm({ ...ntepForm, nikshayReference: e.target.value })} />
                  <Select label={t('Regimen')} value={ntepForm.regimen} onChange={(e) => setNtepForm({ ...ntepForm, regimen: e.target.value })}>
                    <option value="CATEGORY_I">CATEGORY_I</option>
                    <option value="CATEGORY_II">CATEGORY_II</option>
                    <option value="MDR">MDR</option>
                  </Select>
                  <Select label={t('Phase')} value={ntepForm.phase} onChange={(e) => setNtepForm({ ...ntepForm, phase: e.target.value })}>
                    <option value="INTENSIVE">INTENSIVE</option>
                    <option value="CONTINUATION">CONTINUATION</option>
                  </Select>
                  <Input label={t('Start date')} type="date" value={ntepForm.startDate} onChange={(e) => setNtepForm({ ...ntepForm, startDate: e.target.value })} />
                  <Input label={t('Planned end date')} type="date" value={ntepForm.plannedEndDate} onChange={(e) => setNtepForm({ ...ntepForm, plannedEndDate: e.target.value })} />
                  <Input label={t('Adherence %')} type="number" value={ntepForm.adherencePct} onChange={(e) => setNtepForm({ ...ntepForm, adherencePct: e.target.value })} />
                  <Input label={t('Notes')} value={ntepForm.notes} onChange={(e) => setNtepForm({ ...ntepForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveNtep()}>
                    {t('Start NTEP treatment')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('NTEP treatments')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Nikshay')}</TableHead>
                    <TableHead>{t('Regimen')}</TableHead>
                    <TableHead>{t('Phase')}</TableHead>
                    <TableHead>{t('Start date')}</TableHead>
                    <TableHead>{t('Adherence %')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {ntep.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={8}>{t('No NTEP treatments.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {ntep.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.nikshayReference ?? '-'}</TableCell>
                      <TableCell>{row.regimen}</TableCell>
                      <TableCell>{row.phase}</TableCell>
                      <TableCell>{row.startDate}</TableCell>
                      <TableCell>{row.adherencePct ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        {row.status === 'ON_TREATMENT' ? (
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              <Button size="sm" disabled={busy} onClick={() => void updateNtepStatus(row, 'COMPLETED')}>
                                {t('Complete')}
                              </Button>
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateNtepStatus(row, 'LOST_TO_FOLLOWUP')}>
                                {t('Lost to follow-up')}
                              </Button>
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateNtepStatus(row, 'FAILED')}>
                                {t('Mark failed')}
                              </Button>
                            </div>
                          </Can>
                        ) : null}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'ncd' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record NCD screening')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={ncdForm.patientId} onChange={(e) => setNcdForm({ ...ncdForm, patientId: e.target.value })} />
                  <Select label={t('Condition')} value={ncdForm.condition} onChange={(e) => setNcdForm({ ...ncdForm, condition: e.target.value })}>
                    {NCD_CONDITIONS.map((c) => (
                      <option key={c} value={c}>
                        {c}
                      </option>
                    ))}
                  </Select>
                  <Input label={t('Screening date')} type="date" value={ncdForm.screeningDate} onChange={(e) => setNcdForm({ ...ncdForm, screeningDate: e.target.value })} />
                  <Input label={t('BP systolic')} type="number" value={ncdForm.bpSys} onChange={(e) => setNcdForm({ ...ncdForm, bpSys: e.target.value })} />
                  <Input label={t('BP diastolic')} type="number" value={ncdForm.bpDia} onChange={(e) => setNcdForm({ ...ncdForm, bpDia: e.target.value })} />
                  <Input label={t('Blood sugar mg/dL')} type="number" value={ncdForm.bloodSugarMgDl} onChange={(e) => setNcdForm({ ...ncdForm, bloodSugarMgDl: e.target.value })} />
                  <Select label={t('Risk level')} value={ncdForm.riskLevel} onChange={(e) => setNcdForm({ ...ncdForm, riskLevel: e.target.value })}>
                    {RISK_LEVELS.map((r) => (
                      <option key={r} value={r}>
                        {r}
                      </option>
                    ))}
                  </Select>
                  <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                    <input type="checkbox" checked={ncdForm.referred} onChange={(e) => setNcdForm({ ...ncdForm, referred: e.target.checked })} />
                    {t('Referred')}
                  </label>
                  <Input label={t('Notes')} value={ncdForm.notes} onChange={(e) => setNcdForm({ ...ncdForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveNcd()}>
                    {t('Save NCD screening')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('NCD screening records')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Condition')}</TableHead>
                    <TableHead>{t('Screening date')}</TableHead>
                    <TableHead>{t('BP')}</TableHead>
                    <TableHead>{t('Blood sugar')}</TableHead>
                    <TableHead>{t('Risk')}</TableHead>
                    <TableHead>{t('Referred')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {ncd.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={8}>{t('No NCD screening records.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {ncd.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.condition}</TableCell>
                      <TableCell>{row.screeningDate}</TableCell>
                      <TableCell>{row.bpSys != null || row.bpDia != null ? `${row.bpSys ?? '-'}/${row.bpDia ?? '-'}` : '-'}</TableCell>
                      <TableCell>{row.bloodSugarMgDl ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={riskTone(row.riskLevel)}>{row.riskLevel}</Badge>
                      </TableCell>
                      <TableCell>
                        <Badge variant={row.referred ? 'warning' : 'neutral'}>{row.referred ? t('Yes') : t('No')}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf={WRITE_PERM}>
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateNcdReferred(row, !row.referred)}>
                            {row.referred ? t('Mark not referred') : t('Mark referred')}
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

        {tab === 'telemanas' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Refer to Tele-MANAS')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={teleForm.patientId} onChange={(e) => setTeleForm({ ...teleForm, patientId: e.target.value })} />
                  <Input label={t('Reason')} value={teleForm.reason} onChange={(e) => setTeleForm({ ...teleForm, reason: e.target.value })} />
                  <Select label={t('Risk assessment')} value={teleForm.riskAssessment} onChange={(e) => setTeleForm({ ...teleForm, riskAssessment: e.target.value })}>
                    {RISK_LEVELS.map((r) => (
                      <option key={r} value={r}>
                        {r}
                      </option>
                    ))}
                  </Select>
                  <Input label={t('Notes')} value={teleForm.notes} onChange={(e) => setTeleForm({ ...teleForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveTele()}>
                    {t('Refer to Tele-MANAS')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Tele-MANAS referrals')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Reason')}</TableHead>
                    <TableHead>{t('Risk assessment')}</TableHead>
                    <TableHead>{t('Referred at')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead>{t('Notes')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {tele.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No Tele-MANAS referrals.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {tele.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.reason ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={riskTone(row.riskAssessment)}>{row.riskAssessment}</Badge>
                      </TableCell>
                      <TableCell>{new Date(row.referredAt).toLocaleDateString()}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>{row.notes ?? '-'}</TableCell>
                      <TableCell>
                        {row.status !== 'COMPLETED' && row.status !== 'CLOSED' ? (
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              {row.status === 'REFERRED' ? (
                                <Button size="sm" disabled={busy} onClick={() => void updateTeleStatus(row, 'ACCEPTED')}>
                                  {t('Accept')}
                                </Button>
                              ) : null}
                              <Button size="sm" disabled={busy} onClick={() => void updateTeleStatus(row, 'COMPLETED')}>
                                {t('Complete')}
                              </Button>
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateTeleStatus(row, 'CLOSED')}>
                                {t('Close')}
                              </Button>
                            </div>
                          </Can>
                        ) : null}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'sickle' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record sickle/thalassemia follow-up')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={sickleForm.patientId} onChange={(e) => setSickleForm({ ...sickleForm, patientId: e.target.value })} />
                  <Select label={t('Condition')} value={sickleForm.condition} onChange={(e) => setSickleForm({ ...sickleForm, condition: e.target.value })}>
                    <option value="SICKLE_CELL">SICKLE_CELL</option>
                    <option value="THALASSEMIA">THALASSEMIA</option>
                  </Select>
                  <Input label={t('Visit date')} type="date" value={sickleForm.visitDate} onChange={(e) => setSickleForm({ ...sickleForm, visitDate: e.target.value })} />
                  <Input label={t('Hemoglobin g/dL')} type="number" value={sickleForm.hemoglobinGDl} onChange={(e) => setSickleForm({ ...sickleForm, hemoglobinGDl: e.target.value })} />
                  <Select label={t('Status')} value={sickleForm.status} onChange={(e) => setSickleForm({ ...sickleForm, status: e.target.value })}>
                    <option value="STABLE">STABLE</option>
                    <option value="UNSTABLE">UNSTABLE</option>
                    <option value="FOLLOW_UP">FOLLOW_UP</option>
                  </Select>
                  <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                    <input type="checkbox" checked={sickleForm.transfusionRequired} onChange={(e) => setSickleForm({ ...sickleForm, transfusionRequired: e.target.checked })} />
                    {t('Transfusion required')}
                  </label>
                  <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                    <input type="checkbox" checked={sickleForm.hydroxyurea} onChange={(e) => setSickleForm({ ...sickleForm, hydroxyurea: e.target.checked })} />
                    {t('Hydroxyurea')}
                  </label>
                  <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                    <input type="checkbox" checked={sickleForm.painCrisis} onChange={(e) => setSickleForm({ ...sickleForm, painCrisis: e.target.checked })} />
                    {t('Pain crisis')}
                  </label>
                  <Input label={t('Notes')} value={sickleForm.notes} onChange={(e) => setSickleForm({ ...sickleForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveSickle()}>
                    {t('Save follow-up')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Sickle/thalassemia follow-ups')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Condition')}</TableHead>
                    <TableHead>{t('Visit date')}</TableHead>
                    <TableHead>{t('Hemoglobin')}</TableHead>
                    <TableHead>{t('Flags')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {sickle.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No sickle/thalassemia follow-ups.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {sickle.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.condition}</TableCell>
                      <TableCell>{row.visitDate}</TableCell>
                      <TableCell>{row.hemoglobinGDl ?? '-'}</TableCell>
                      <TableCell>
                        {[
                          row.transfusionRequired ? t('Transfusion') : null,
                          row.hydroxyurea ? t('Hydroxyurea') : null,
                          row.painCrisis ? t('Pain crisis') : null,
                        ]
                          .filter(Boolean)
                          .join(' · ') || '-'}
                      </TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf={WRITE_PERM}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status !== 'STABLE' ? (
                              <Button size="sm" disabled={busy} onClick={() => void updateSickleStatus(row, 'STABLE')}>
                                {t('Mark stable')}
                              </Button>
                            ) : null}
                            {row.status !== 'UNSTABLE' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateSickleStatus(row, 'UNSTABLE')}>
                                {t('Mark unstable')}
                              </Button>
                            ) : null}
                            {row.status !== 'FOLLOW_UP' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateSickleStatus(row, 'FOLLOW_UP')}>
                                {t('Follow up')}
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
      </Stack>
    </div>
  );
}
