'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  Modal,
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
import { useOptionalAuth } from '@squamed/auth';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

interface PaediatricOpdVisit {
  id: string;
  patientId: string;
  visitDate: string | null;
  ageMonths: number | null;
  weightKg: number | null;
  heightCm: number | null;
  headCircumferenceCm: number | null;
  bmi: number | null;
  weightForAgePercentile: number | null;
  heightForAgePercentile: number | null;
  bmiPercentile: number | null;
  growthStatus: string | null;
  immunisationSummary: string | null;
  chiefComplaint: string | null;
  diagnosis: string | null;
  treatmentPlan: string | null;
}

interface ImmunisationRecord {
  id: string;
  patientId: string;
  vaccineCode: string;
  vaccineName: string;
  scheduleType: string;
  doseNumber: number;
  dueDate: string | null;
  administeredDate: string | null;
  batchNumber: string | null;
  site: string | null;
  route: string | null;
  status: string;
}

interface PaediatricAdmission {
  id: string;
  patientId: string;
  admissionId: string | null;
  wardId: string | null;
  bedId: string | null;
  admittedAt: string | null;
  reason: string | null;
  diagnosis: string | null;
  status: string;
  dischargedAt: string | null;
}

interface NewbornFollowup {
  id: string;
  patientId: string;
  motherPatientId: string | null;
  newbornRecordId: string | null;
  followupDate: string | null;
  ageDays: number | null;
  weightKg: number | null;
  feeding: string | null;
  jaundice: string | null;
  temperature: number | null;
  complications: string | null;
  immunisationNotes: string | null;
  nextFollowupDate: string | null;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

const num = (v: string): number | undefined => (v.trim() === '' ? undefined : Number(v));
const formatStatus = (s: string | null | undefined) => (s ? s.replace(/_/g, ' ') : '-');

function statusTone(status: string): BadgeVariant {
  if (['administered', 'discharged', 'normal', 'stable'].includes(status)) return 'success';
  if (['due', 'overweight'].includes(status)) return 'warning';
  if (['overdue', 'obese', 'underweight'].includes(status)) return 'critical';
  return 'neutral';
}

function PatientPicker({
  apiFetch,
  selected,
  onSelect,
}: {
  apiFetch: ApiFetch;
  selected: PatientSummary | null;
  onSelect: (p: PatientSummary | null) => void;
}) {
  const [query, setQuery] = useState('');
  const [results, setResults] = useState<PatientSummary[]>([]);

  async function search() {
    if (query.trim().length < 2) return setResults([]);
    try {
      setResults((await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(query.trim())}&size=8`)) ?? []);
    } catch {
      setResults([]);
    }
  }

  return (
    <Stack gap={8}>
      <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
        <div style={{ flex: 1 }}>
          <Input label={t('Patient search')} value={query} onChange={(e) => setQuery(e.target.value)} placeholder={t('Name, MRN or phone')} />
        </div>
        <Button variant="outline" onClick={() => void search()}>
          {t('Search')}
        </Button>
      </div>
      {selected ? (
        <div style={{ fontSize: 13 }}>
          Selected: <strong>{fullName(selected)}</strong> ({selected.mrn ?? selected.id.slice(0, 8)})
        </div>
      ) : null}
      {results.length > 0 ? (
        <div style={{ display: 'grid', gap: 6 }}>
          {results.map((p) => (
            <Button key={p.id} variant={selected?.id === p.id ? 'primary' : 'outline'} onClick={() => onSelect(p)}>
              {fullName(p)} - {p.mrn ?? p.id.slice(0, 8)}
            </Button>
          ))}
        </div>
      ) : null}
    </Stack>
  );
}

export function PaediatricsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const auth = useOptionalAuth();
  const permissions = auth?.user?.permissions ?? [];
  const canReadPatients = permissions.length === 0 || permissions.includes('patient:read:patient');
  const canReadIpd = permissions.length === 0 || permissions.includes('ipd:read:admission');
  const canReadWard = permissions.length === 0 || permissions.includes('hospital-config:read:ward');

  const [tab, setTab] = useState<'opd' | 'immunisation' | 'admissions' | 'followup'>('opd');
  const [visits, setVisits] = useState<PaediatricOpdVisit[]>([]);
  const [immunisation, setImmunisation] = useState<ImmunisationRecord[]>([]);
  const [admissions, setAdmissions] = useState<PaediatricAdmission[]>([]);
  const [followups, setFollowups] = useState<NewbornFollowup[]>([]);
  const [ipdAdmissions, setIpdAdmissions] = useState<Array<{ id: string; patientId: string; patientName?: string | null }>>([]);
  const [wards, setWards] = useState<Array<{ id: string; name: string }>>([]);
  const [beds, setBeds] = useState<Array<{ bedId: string; label: string; status: string; wardId?: string | null }>>([]);
  const [newbornRecords, setNewbornRecords] = useState<Array<{ id: string; babyName?: string | null; motherPatientId?: string | null }>>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [modalError, setModalError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [immunisationFilter, setImmunisationFilter] = useState('all');

  const load = useCallback(async () => {
    try {
      const [v, i, a, f, ipd, wardRows, bedRows, newbornRows] = await Promise.all([
        apiFetch<PaediatricOpdVisit[]>('/paediatrics/opd-visits').catch(() => [] as PaediatricOpdVisit[]),
        apiFetch<ImmunisationRecord[]>('/paediatrics/immunisation').catch(() => [] as ImmunisationRecord[]),
        apiFetch<PaediatricAdmission[]>('/paediatrics/admissions').catch(() => [] as PaediatricAdmission[]),
        apiFetch<NewbornFollowup[]>('/paediatrics/newborn-followups').catch(() => [] as NewbornFollowup[]),
        canReadIpd
          ? apiFetch<Array<{ id: string; patientId: string; patientName?: string | null }>>('/admissions?status=admitted').catch(() => [])
          : Promise.resolve([]),
        canReadWard ? apiFetch<Array<{ id: string; name: string }>>('/beds/wards').catch(() => []) : Promise.resolve([]),
        canReadIpd
          ? apiFetch<Array<{ bedId: string; label: string; status: string; wardId?: string | null }>>('/beds/board').catch(() => [])
          : Promise.resolve([]),
        apiFetch<Array<{ id: string; babyName?: string | null; motherPatientId?: string | null }>>('/maternity/newborns').catch(() => []),
      ]);
      setVisits(v ?? []);
      setImmunisation(i ?? []);
      setAdmissions(a ?? []);
      setFollowups(f ?? []);
      setIpdAdmissions(Array.isArray(ipd) ? ipd : []);
      setWards(Array.isArray(wardRows) ? wardRows : []);
      setBeds(Array.isArray(bedRows) ? bedRows : []);
      setNewbornRecords(Array.isArray(newbornRows) ? newbornRows : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load paediatric records');
    }
  }, [apiFetch, canReadIpd, canReadWard]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  useRealtimeRefresh(['paediatrics'], load);

  useEffect(() => {
    if (!canReadPatients) return;
    const ids = [
      ...visits.map((v) => v.patientId),
      ...immunisation.map((i) => i.patientId),
      ...admissions.map((a) => a.patientId),
      ...followups.flatMap((f) => [f.patientId, f.motherPatientId]),
    ].filter((id): id is string => Boolean(id));
    const unique = [...new Set(ids)].filter((id) => !names[id]);
    if (unique.length === 0) return;
    let cancelled = false;
    void Promise.all(
      unique.slice(0, 30).map((id) =>
        apiFetch<PatientSummary>(`/patients/${id}`)
          .then((p) => [id, fullName(p)] as const)
          .catch(() => [id, id.slice(0, 8)] as const),
      ),
    ).then((pairs) => {
      if (!cancelled) setNames((current) => ({ ...current, ...Object.fromEntries(pairs) }));
    });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, visits, immunisation, admissions, followups, names, canReadPatients]);

  const fail = (e: unknown, fallback: string) => {
    const message = e instanceof Error ? e.message : fallback;
    setError(message);
    setModalError(message);
  };

  const open = (reset: () => void) => {
    setModalError(null);
    setNotice(null);
    reset();
  };

  const patientName = (id: string | null | undefined) => (id ? names[id] ?? id.slice(0, 8) : '-');

  // --- Paediatric OPD --------------------------------------------------------
  const [opdOpen, setOpdOpen] = useState(false);
  const [opdPatient, setOpdPatient] = useState<PatientSummary | null>(null);
  const [opdForm, setOpdForm] = useState({
    visitDate: '',
    ageMonths: '',
    weightKg: '',
    heightCm: '',
    headCircumferenceCm: '',
    chiefComplaint: '',
    diagnosis: '',
    treatmentPlan: '',
    notes: '',
  });

  function openOpd() {
    open(() => {
      setOpdPatient(null);
      setOpdForm({ visitDate: '', ageMonths: '', weightKg: '', heightCm: '', headCircumferenceCm: '', chiefComplaint: '', diagnosis: '', treatmentPlan: '', notes: '' });
      setOpdOpen(true);
    });
  }

  async function createOpd() {
    if (!opdPatient) return setModalError('Select a patient.');
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch('/paediatrics/opd-visits', {
        method: 'POST',
        body: JSON.stringify({
          patientId: opdPatient.id,
          visitDate: opdForm.visitDate || undefined,
          ageMonths: num(opdForm.ageMonths),
          weightKg: num(opdForm.weightKg),
          heightCm: num(opdForm.heightCm),
          headCircumferenceCm: num(opdForm.headCircumferenceCm),
          chiefComplaint: opdForm.chiefComplaint || undefined,
          diagnosis: opdForm.diagnosis || undefined,
          treatmentPlan: opdForm.treatmentPlan || undefined,
          notes: opdForm.notes || undefined,
        }),
      });
      setOpdOpen(false);
      setNotice('Paediatric visit saved');
      await load();
    } catch (e) {
      fail(e, 'Failed to save the paediatric visit');
    } finally {
      setBusy(false);
    }
  }

  // --- Immunisation ----------------------------------------------------------
  const [scheduleOpen, setScheduleOpen] = useState(false);
  const [schedulePatient, setSchedulePatient] = useState<PatientSummary | null>(null);
  const [scheduleForm, setScheduleForm] = useState({ scheduleType: 'IAP', birthDate: '' });

  function openSchedule() {
    open(() => {
      setSchedulePatient(null);
      setScheduleForm({ scheduleType: 'IAP', birthDate: '' });
      setScheduleOpen(true);
    });
  }

  async function generateSchedule() {
    if (!schedulePatient) return setModalError('Select a patient.');
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch('/paediatrics/immunisation/schedule', {
        method: 'POST',
        body: JSON.stringify({
          patientId: schedulePatient.id,
          scheduleType: scheduleForm.scheduleType,
          birthDate: scheduleForm.birthDate || undefined,
        }),
      });
      setScheduleOpen(false);
      setNotice(`Immunisation schedule generated (${scheduleForm.scheduleType})`);
      await load();
    } catch (e) {
      fail(e, 'Failed to generate the immunisation schedule');
    } finally {
      setBusy(false);
    }
  }

  const [administerTarget, setAdministerTarget] = useState<ImmunisationRecord | null>(null);
  const [administerForm, setAdministerForm] = useState({ administeredDate: '', batchNumber: '', site: '', route: '', notes: '' });

  function openAdminister(record: ImmunisationRecord) {
    open(() => {
      setAdministerTarget(record);
      setAdministerForm({ administeredDate: '', batchNumber: '', site: '', route: '', notes: '' });
    });
  }

  async function administer() {
    if (!administerTarget) return;
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/paediatrics/immunisation/${administerTarget.id}/administer`, {
        method: 'POST',
        body: JSON.stringify({
          administeredDate: administerForm.administeredDate || undefined,
          batchNumber: administerForm.batchNumber || undefined,
          site: administerForm.site || undefined,
          route: administerForm.route || undefined,
          notes: administerForm.notes || undefined,
        }),
      });
      setAdministerTarget(null);
      setNotice(`${administerTarget.vaccineName} dose ${administerTarget.doseNumber} administered`);
      await load();
    } catch (e) {
      fail(e, 'Failed to record the vaccine administration');
    } finally {
      setBusy(false);
    }
  }

  const filteredImmunisation = immunisationFilter === 'all' ? immunisation : immunisation.filter((row) => row.status === immunisationFilter);
  const dueCount = immunisation.filter((row) => row.status === 'due' || row.status === 'overdue').length;

  // --- Paediatric admission --------------------------------------------------
  const [admissionOpen, setAdmissionOpen] = useState(false);
  const [admissionPatient, setAdmissionPatient] = useState<PatientSummary | null>(null);
  const [admissionForm, setAdmissionForm] = useState({ admissionId: '', wardId: '', bedId: '', reason: '', diagnosis: '', notes: '' });

  function openAdmission() {
    open(() => {
      setAdmissionPatient(null);
      setAdmissionForm({ admissionId: '', wardId: '', bedId: '', reason: '', diagnosis: '', notes: '' });
      setAdmissionOpen(true);
    });
  }

  async function createAdmission() {
    if (!admissionPatient) return setModalError('Select a patient.');
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch('/paediatrics/admissions', {
        method: 'POST',
        body: JSON.stringify({
          patientId: admissionPatient.id,
          admissionId: admissionForm.admissionId || undefined,
          wardId: admissionForm.wardId || undefined,
          bedId: admissionForm.bedId || undefined,
          reason: admissionForm.reason || undefined,
          diagnosis: admissionForm.diagnosis || undefined,
          notes: admissionForm.notes || undefined,
        }),
      });
      setAdmissionOpen(false);
      setNotice('Paediatric admission recorded');
      await load();
    } catch (e) {
      fail(e, 'Failed to create the paediatric admission');
    } finally {
      setBusy(false);
    }
  }

  async function dischargeAdmission(admission: PaediatricAdmission) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/paediatrics/admissions/${admission.id}/status`, { method: 'PATCH', body: JSON.stringify({ status: 'discharged' }) });
      setNotice('Paediatric admission discharged');
      await load();
    } catch (e) {
      fail(e, 'Failed to discharge the paediatric admission');
    } finally {
      setBusy(false);
    }
  }

  // --- Newborn follow-up -----------------------------------------------------
  const [followupOpen, setFollowupOpen] = useState(false);
  const [followupPatient, setFollowupPatient] = useState<PatientSummary | null>(null);
  const [followupForm, setFollowupForm] = useState({
    newbornRecordId: '',
    followupDate: '',
    ageDays: '',
    weightKg: '',
    feeding: '',
    jaundice: '',
    temperature: '',
    complications: '',
    immunisationNotes: '',
    nextFollowupDate: '',
    notes: '',
  });

  function openFollowup() {
    open(() => {
      setFollowupPatient(null);
      setFollowupForm({ newbornRecordId: '', followupDate: '', ageDays: '', weightKg: '', feeding: '', jaundice: '', temperature: '', complications: '', immunisationNotes: '', nextFollowupDate: '', notes: '' });
      setFollowupOpen(true);
    });
  }

  async function createFollowup() {
    if (!followupPatient) return setModalError('Select the baby or mother patient.');
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch('/paediatrics/newborn-followups', {
        method: 'POST',
        body: JSON.stringify({
          patientId: followupPatient.id,
          newbornRecordId: followupForm.newbornRecordId || undefined,
          followupDate: followupForm.followupDate || undefined,
          ageDays: num(followupForm.ageDays),
          weightKg: num(followupForm.weightKg),
          feeding: followupForm.feeding || undefined,
          jaundice: followupForm.jaundice || undefined,
          temperature: num(followupForm.temperature),
          complications: followupForm.complications || undefined,
          immunisationNotes: followupForm.immunisationNotes || undefined,
          nextFollowupDate: followupForm.nextFollowupDate || undefined,
          notes: followupForm.notes || undefined,
        }),
      });
      setFollowupOpen(false);
      setNotice('Newborn follow-up recorded');
      await load();
    } catch (e) {
      fail(e, 'Failed to record the newborn follow-up');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Paediatrics')}
        description={t('Paediatric OPD, growth percentiles, immunisation schedule, admissions and newborn follow-up.')}
        actions={
          <Button variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <div style={{ display: 'flex', gap: 8, margin: '12px 0' }}>
        {(
          [
            ['opd', 'Paediatric OPD'],
            ['immunisation', 'Immunisation'],
            ['admissions', 'Admissions'],
            ['followup', 'Newborn Follow-up'],
          ] as const
        ).map(([key, label]) => (
          <Button key={key} variant={tab === key ? 'primary' : 'outline'} onClick={() => setTab(key)}>
            {label}
          </Button>
        ))}
      </div>

      {tab === 'opd' ? (
        <ContentPanel>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
            <h2 style={{ margin: 0, fontSize: 16 }}>Paediatric OPD visits</h2>
            <Can anyOf="paediatrics:write:paediatrics">
              <Button onClick={openOpd}>{t('New paediatric visit')}</Button>
            </Can>
          </div>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Date')}</TableHead>
                <TableHead>Age (months)</TableHead>
                <TableHead>Weight / height</TableHead>
                <TableHead>BMI (percentile)</TableHead>
                <TableHead>Growth</TableHead>
                <TableHead>{t('Immunisation')}</TableHead>
                <TableHead>{t('Diagnosis')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {visits.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={8}>No paediatric OPD visits.</TableCell>
                </TableRow>
              ) : null}
              {visits.map((visit) => (
                <TableRow key={visit.id}>
                  <TableCell>{patientName(visit.patientId)}</TableCell>
                  <TableCell>{visit.visitDate ?? '-'}</TableCell>
                  <TableCell>{visit.ageMonths ?? '-'}</TableCell>
                  <TableCell>
                    {visit.weightKg ?? '-'} kg / {visit.heightCm ?? '-'} cm
                  </TableCell>
                  <TableCell>
                    {visit.bmi ?? '-'} ({visit.bmiPercentile ?? '-'}%)
                  </TableCell>
                  <TableCell>
                    <Badge variant={statusTone(visit.growthStatus ?? '')}>{formatStatus(visit.growthStatus)}</Badge>
                    <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                      {' '}
                      WFA {visit.weightForAgePercentile ?? '-'}% / HFA {visit.heightForAgePercentile ?? '-'}%
                    </span>
                  </TableCell>
                  <TableCell>{visit.immunisationSummary ?? '-'}</TableCell>
                  <TableCell>{visit.diagnosis ?? visit.chiefComplaint ?? '-'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>
      ) : null}

      {tab === 'immunisation' ? (
        <ContentPanel>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10, gap: 12 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>{t('Immunisation')}</h2>
              <Badge variant={dueCount > 0 ? 'warning' : 'success'}>{dueCount} due / overdue</Badge>
              <div style={{ width: 160 }}>
                <Select label={t('Status filter')} value={immunisationFilter} onChange={(e) => setImmunisationFilter(e.target.value)}>
                  <option value="all">{t('All')}</option>
                  <option value="overdue">Overdue</option>
                  <option value="due">{t('Due')}</option>
                  <option value="upcoming">Upcoming</option>
                  <option value="administered">{t('Administered')}</option>
                </Select>
              </div>
            </div>
            <Can anyOf="paediatrics:write:paediatrics">
              <Button onClick={openSchedule}>Generate schedule</Button>
            </Can>
          </div>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>Vaccine</TableHead>
                <TableHead>{t('Dose')}</TableHead>
                <TableHead>{t('Schedule')}</TableHead>
                <TableHead>{t('Due date')}</TableHead>
                <TableHead>{t('Administered')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {filteredImmunisation.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={8}>No immunisation records.</TableCell>
                </TableRow>
              ) : null}
              {filteredImmunisation.map((record) => (
                <TableRow key={record.id}>
                  <TableCell>{patientName(record.patientId)}</TableCell>
                  <TableCell>
                    {record.vaccineName} <span style={{ color: 'var(--sq-fg-muted)' }}>({record.vaccineCode})</span>
                  </TableCell>
                  <TableCell>{record.doseNumber}</TableCell>
                  <TableCell>{record.scheduleType}</TableCell>
                  <TableCell>{record.dueDate ?? '-'}</TableCell>
                  <TableCell>{record.administeredDate ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={statusTone(record.status)}>{formatStatus(record.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="paediatrics:write:paediatrics">
                      {record.status !== 'administered' ? (
                        <Button size="sm" onClick={() => openAdminister(record)}>
                          {t('Administer')}
                        </Button>
                      ) : null}
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>
      ) : null}

      {tab === 'admissions' ? (
        <ContentPanel>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
            <h2 style={{ margin: 0, fontSize: 16 }}>Paediatric admissions</h2>
            <Can anyOf="paediatrics:write:paediatrics">
              <Button onClick={openAdmission}>{t('Admit paediatric patient')}</Button>
            </Can>
          </div>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Admitted')}</TableHead>
                <TableHead>Reason / diagnosis</TableHead>
                <TableHead>IPD admission link</TableHead>
                <TableHead>Ward / bed</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {admissions.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={7}>No paediatric admissions.</TableCell>
                </TableRow>
              ) : null}
              {admissions.map((admission) => (
                <TableRow key={admission.id}>
                  <TableCell>{patientName(admission.patientId)}</TableCell>
                  <TableCell>{admission.admittedAt ? new Date(admission.admittedAt).toLocaleString() : '-'}</TableCell>
                  <TableCell>{admission.diagnosis ?? admission.reason ?? '-'}</TableCell>
                  <TableCell>{admission.admissionId ? admission.admissionId.slice(0, 8) : '-'}</TableCell>
                  <TableCell>
                    {admission.wardId ? admission.wardId.slice(0, 8) : '-'} / {admission.bedId ? admission.bedId.slice(0, 8) : '-'}
                  </TableCell>
                  <TableCell>
                    <Badge variant={statusTone(admission.status)}>{formatStatus(admission.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="paediatrics:write:paediatrics">
                      {admission.status === 'admitted' ? (
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => void dischargeAdmission(admission)}>
                          {t('Discharge')}
                        </Button>
                      ) : null}
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>
      ) : null}

      {tab === 'followup' ? (
        <ContentPanel>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
            <h2 style={{ margin: 0, fontSize: 16 }}>Newborn follow-up</h2>
            <Can anyOf="paediatrics:write:paediatrics">
              <Button onClick={openFollowup}>{t('Record newborn follow-up')}</Button>
            </Can>
          </div>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Date')}</TableHead>
                <TableHead>{t('Age (days)')}</TableHead>
                <TableHead>{t('Weight')}</TableHead>
                <TableHead>{t('Feeding')}</TableHead>
                <TableHead>{t('Jaundice')}</TableHead>
                <TableHead>{t('Temp')}</TableHead>
                <TableHead>Next follow-up</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {followups.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={8}>No newborn follow-ups.</TableCell>
                </TableRow>
              ) : null}
              {followups.map((followup) => (
                <TableRow key={followup.id}>
                  <TableCell>{patientName(followup.patientId)}</TableCell>
                  <TableCell>{followup.followupDate ?? '-'}</TableCell>
                  <TableCell>{followup.ageDays ?? '-'}</TableCell>
                  <TableCell>{followup.weightKg ?? '-'} kg</TableCell>
                  <TableCell>{followup.feeding ?? '-'}</TableCell>
                  <TableCell>{followup.jaundice ?? '-'}</TableCell>
                  <TableCell>{followup.temperature ?? '-'}</TableCell>
                  <TableCell>{followup.nextFollowupDate ?? '-'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>
      ) : null}

      {/* --- Paediatric OPD modal ---------------------------------------------- */}
      <Modal
        open={opdOpen}
        onClose={() => setOpdOpen(false)}
        title={t('New paediatric visit')}
        footer={
          <>
            <Button variant="outline" onClick={() => setOpdOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!opdPatient} onClick={() => void createOpd()}>
              Save visit
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <PatientPicker apiFetch={apiFetch} selected={opdPatient} onSelect={setOpdPatient} />
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
            <Input label="Visit date" type="date" value={opdForm.visitDate} onChange={(e) => setOpdForm({ ...opdForm, visitDate: e.target.value })} />
            <Input label="Age (months, optional)" type="number" value={opdForm.ageMonths} onChange={(e) => setOpdForm({ ...opdForm, ageMonths: e.target.value })} />
            <Input label={t('Weight (kg)')} type="number" value={opdForm.weightKg} onChange={(e) => setOpdForm({ ...opdForm, weightKg: e.target.value })} />
            <Input label={t('Height (cm)')} type="number" value={opdForm.heightCm} onChange={(e) => setOpdForm({ ...opdForm, heightCm: e.target.value })} />
            <Input label={t('Head circumference (cm)')} type="number" value={opdForm.headCircumferenceCm} onChange={(e) => setOpdForm({ ...opdForm, headCircumferenceCm: e.target.value })} />
          </div>
          <Input label={t('Chief complaint')} value={opdForm.chiefComplaint} onChange={(e) => setOpdForm({ ...opdForm, chiefComplaint: e.target.value })} />
          <Input label={t('Diagnosis')} value={opdForm.diagnosis} onChange={(e) => setOpdForm({ ...opdForm, diagnosis: e.target.value })} />
          <Input label="Treatment plan" value={opdForm.treatmentPlan} onChange={(e) => setOpdForm({ ...opdForm, treatmentPlan: e.target.value })} />
          <Input label={t('Notes')} value={opdForm.notes} onChange={(e) => setOpdForm({ ...opdForm, notes: e.target.value })} />
          <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
            BMI, growth percentiles and immunisation history are calculated by the server from the patient record.
          </span>
        </Stack>
      </Modal>

      {/* --- Generate schedule modal ------------------------------------------- */}
      <Modal
        open={scheduleOpen}
        onClose={() => setScheduleOpen(false)}
        title="Generate immunisation schedule"
        footer={
          <>
            <Button variant="outline" onClick={() => setScheduleOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!schedulePatient} onClick={() => void generateSchedule()}>
              Generate
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <PatientPicker apiFetch={apiFetch} selected={schedulePatient} onSelect={setSchedulePatient} />
          <Select label="Schedule type" value={scheduleForm.scheduleType} onChange={(e) => setScheduleForm({ ...scheduleForm, scheduleType: e.target.value })}>
            <option value="IAP">IAP</option>
            <option value="UIP">UIP</option>
          </Select>
          <Input label="Birth date override" type="date" value={scheduleForm.birthDate} onChange={(e) => setScheduleForm({ ...scheduleForm, birthDate: e.target.value })} />
          <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
            Safe to re-run: existing doses for the patient are kept and only missing doses are added.
          </span>
        </Stack>
      </Modal>

      {/* --- Administer vaccine modal ------------------------------------------ */}
      <Modal
        open={Boolean(administerTarget)}
        onClose={() => setAdministerTarget(null)}
        title="Administer vaccine"
        description={administerTarget ? `${administerTarget.vaccineName} dose ${administerTarget.doseNumber} (due ${administerTarget.dueDate ?? '-'})` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setAdministerTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void administer()}>
              Save administration
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
            <Input label="Administered date" type="date" value={administerForm.administeredDate} onChange={(e) => setAdministerForm({ ...administerForm, administeredDate: e.target.value })} />
            <Input label={t('Batch number')} value={administerForm.batchNumber} onChange={(e) => setAdministerForm({ ...administerForm, batchNumber: e.target.value })} />
            <Input label="Site" value={administerForm.site} onChange={(e) => setAdministerForm({ ...administerForm, site: e.target.value })} />
            <Input label={t('Route')} value={administerForm.route} onChange={(e) => setAdministerForm({ ...administerForm, route: e.target.value })} />
          </div>
          <Input label={t('Notes')} value={administerForm.notes} onChange={(e) => setAdministerForm({ ...administerForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      {/* --- Paediatric admission modal ---------------------------------------- */}
      <Modal
        open={admissionOpen}
        onClose={() => setAdmissionOpen(false)}
        title={t('Admit paediatric patient')}
        footer={
          <>
            <Button variant="outline" onClick={() => setAdmissionOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!admissionPatient} onClick={() => void createAdmission()}>
              Save admission
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <PatientPicker apiFetch={apiFetch} selected={admissionPatient} onSelect={setAdmissionPatient} />
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
            <Select
              label={t('IPD admission (link)')}
              value={admissionForm.admissionId}
              onChange={(e) => setAdmissionForm({ ...admissionForm, admissionId: e.target.value })}
            >
              <option value="">{t('Not linked')}</option>
              {ipdAdmissions.map((admission) => (
                <option key={admission.id} value={admission.id}>
                  {admission.patientName ?? patientName(admission.patientId)} · {admission.id.slice(0, 8)}
                </option>
              ))}
            </Select>
            <Select
              label={t('Ward')}
              value={admissionForm.wardId}
              onChange={(e) => setAdmissionForm({ ...admissionForm, wardId: e.target.value })}
            >
              <option value="">Select ward</option>
              {wards.map((ward) => (
                <option key={ward.id} value={ward.id}>
                  {ward.name}
                </option>
              ))}
            </Select>
            <Select
              label={t('Bed')}
              value={admissionForm.bedId}
              onChange={(e) => setAdmissionForm({ ...admissionForm, bedId: e.target.value })}
            >
              <option value="">Select bed</option>
              {beds
                .filter((bed) => !admissionForm.wardId || bed.wardId === admissionForm.wardId)
                .map((bed) => (
                  <option key={bed.bedId} value={bed.bedId}>
                    {bed.label} ({bed.status})
                  </option>
                ))}
            </Select>
          </div>
          <Input label={t('Reason')} value={admissionForm.reason} onChange={(e) => setAdmissionForm({ ...admissionForm, reason: e.target.value })} />
          <Input label={t('Diagnosis')} value={admissionForm.diagnosis} onChange={(e) => setAdmissionForm({ ...admissionForm, diagnosis: e.target.value })} />
          <Input label={t('Notes')} value={admissionForm.notes} onChange={(e) => setAdmissionForm({ ...admissionForm, notes: e.target.value })} />
          <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
            Link an existing IPD admission to use its bed and discharge workflow; ward/bed ids are kept for reference.
          </span>
        </Stack>
      </Modal>

      {/* --- Newborn follow-up modal ------------------------------------------- */}
      <Modal
        open={followupOpen}
        onClose={() => setFollowupOpen(false)}
        title={t('Record newborn follow-up')}
        footer={
          <>
            <Button variant="outline" onClick={() => setFollowupOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!followupPatient} onClick={() => void createFollowup()}>
              Save follow-up
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <PatientPicker apiFetch={apiFetch} selected={followupPatient} onSelect={setFollowupPatient} />
          <Select
            label="Newborn record (optional)"
            value={followupForm.newbornRecordId}
            onChange={(e) => setFollowupForm({ ...followupForm, newbornRecordId: e.target.value })}
          >
            <option value="">{t('Not linked')}</option>
            {newbornRecords.map((newborn) => (
              <option key={newborn.id} value={newborn.id}>
                {newborn.babyName ?? patientName(newborn.motherPatientId)} · {newborn.id.slice(0, 8)}
              </option>
            ))}
          </Select>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
            <Input label={t('Follow-up date')} type="date" value={followupForm.followupDate} onChange={(e) => setFollowupForm({ ...followupForm, followupDate: e.target.value })} />
            <Input label={t('Age (days)')} type="number" value={followupForm.ageDays} onChange={(e) => setFollowupForm({ ...followupForm, ageDays: e.target.value })} />
            <Input label={t('Weight (kg)')} type="number" value={followupForm.weightKg} onChange={(e) => setFollowupForm({ ...followupForm, weightKg: e.target.value })} />
            <Input label={t('Feeding')} value={followupForm.feeding} onChange={(e) => setFollowupForm({ ...followupForm, feeding: e.target.value })} />
            <Input label={t('Jaundice')} value={followupForm.jaundice} onChange={(e) => setFollowupForm({ ...followupForm, jaundice: e.target.value })} />
            <Input label={t('Temperature')} type="number" value={followupForm.temperature} onChange={(e) => setFollowupForm({ ...followupForm, temperature: e.target.value })} />
            <Input label="Next follow-up date" type="date" value={followupForm.nextFollowupDate} onChange={(e) => setFollowupForm({ ...followupForm, nextFollowupDate: e.target.value })} />
          </div>
          <Input label={t('Complications')} value={followupForm.complications} onChange={(e) => setFollowupForm({ ...followupForm, complications: e.target.value })} />
          <Input label="Immunisation notes" value={followupForm.immunisationNotes} onChange={(e) => setFollowupForm({ ...followupForm, immunisationNotes: e.target.value })} />
          <Input label={t('Notes')} value={followupForm.notes} onChange={(e) => setFollowupForm({ ...followupForm, notes: e.target.value })} />
        </Stack>
      </Modal>
    </div>
  );
}
