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
  Textarea,
  t,
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { useOptionalAuth } from '@squamed/auth';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { formatInr } from '@/lib/format-inr';
import { DialysisDepthPanel } from './dialysis-depth-panel';

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

interface DialysisProfile {
  id: string;
  patientId: string;
  accessType: string;
  dryWeightKg: number | null;
  hepatitisStatus: string;
  bloodGroup: string | null;
  dialysisStartDate: string | null;
  frequency: string | null;
  targetDurationMin: number | null;
  nephrologistName: string | null;
  status: string;
  notes: string | null;
}

interface DialysisSession {
  id: string;
  patientId: string;
  profileId: string | null;
  scheduledStartAt: string;
  shift: string | null;
  machineNo: string | null;
  dialyzerName: string | null;
  ufGoalMl: number | null;
  status: string;
  startedAt: string | null;
  completedAt: string | null;
  preWeightKg: number | null;
  postWeightKg: number | null;
  notes: string | null;
}

interface DialysisVitals {
  id: string;
  phase: string;
  systolic: number | null;
  diastolic: number | null;
  pulse: number | null;
  temperatureC: number | null;
  spo2: number | null;
  weightKg: number | null;
  notes: string | null;
  recordedAt: string;
}

interface DialysisPrescription {
  bloodFlowMlMin: number | null;
  dialysateFlowMlMin: number | null;
  dialysateTempC: number | null;
  dialysateConcentration: string | null;
  durationMin: number | null;
  ufGoalMl: number | null;
  ufRateMlHr: number | null;
  anticoagulation: string | null;
  heparinDoseUnits: number | null;
  dialyzerName: string | null;
  notes: string | null;
}

interface DialysisMedication {
  id: string;
  drugName: string;
  dose: string | null;
  route: string | null;
  givenAt: string;
  notes: string | null;
}

interface DialysisComplication {
  id: string;
  complicationType: string;
  severity: string;
  description: string | null;
  actionTaken: string | null;
  occurredAt: string;
}

interface DialysisConsumable {
  id: string;
  name: string;
  quantity: number;
  unitPriceInr: number | null;
  chargeEventId: string | null;
  recordedAt: string;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

const formatStatus = (value: string | null | undefined) =>
  value
    ? value
        .replace(/_/g, ' ')
        .replace(/\b\w/g, (c) => c.toUpperCase())
    : '—';

const numOrUndefined = (value: string) => {
  if (!value.trim()) return undefined;
  const n = Number(value);
  return Number.isFinite(n) ? n : undefined;
};

function statusTone(status: string): BadgeVariant {
  if (status === 'completed' || status === 'active') return 'success';
  if (status === 'in_progress') return 'warning';
  if (status === 'cancelled' || status === 'inactive') return 'critical';
  if (status === 'scheduled' || status === 'transferred') return 'information';
  return 'neutral';
}

const ACCESS_TYPES = [
  { value: 'avf', label: 'AV fistula (AVF)' },
  { value: 'avg', label: 'AV graft (AVG)' },
  { value: 'cvc', label: 'Central venous catheter (CVC)' },
  { value: 'permcath', label: 'Permcath' },
  { value: 'pd_catheter', label: 'PD catheter' },
  { value: 'other', label: 'Other' },
] as const;

const HEPATITIS_STATUSES = [
  { value: 'negative', label: 'HBsAg / anti-HCV negative' },
  { value: 'hbsag_positive', label: 'HBsAg positive' },
  { value: 'hcv_positive', label: 'Anti-HCV positive' },
  { value: 'both_positive', label: 'HBsAg and anti-HCV positive' },
  { value: 'unknown', label: 'Unknown' },
] as const;

const COMPLICATION_TYPES = [
  { value: 'hypotension', label: 'Intradialytic hypotension' },
  { value: 'muscle_cramp', label: 'Muscle cramp' },
  { value: 'access_bleeding', label: 'Access bleeding' },
  { value: 'arrhythmia', label: 'Arrhythmia' },
  { value: 'fever', label: 'Fever / chills' },
  { value: 'other', label: 'Other' },
] as const;

const EMPTY_RX = {
  bloodFlowMlMin: '',
  dialysateFlowMlMin: '',
  dialysateTempC: '',
  dialysateConcentration: '',
  durationMin: '',
  ufGoalMl: '',
  ufRateMlHr: '',
  anticoagulation: '',
  heparinDoseUnits: '',
  dialyzerName: '',
  notes: '',
};

const rxFrom = (rx: DialysisPrescription | null) =>
  rx
    ? {
        bloodFlowMlMin: rx.bloodFlowMlMin != null ? String(rx.bloodFlowMlMin) : '',
        dialysateFlowMlMin: rx.dialysateFlowMlMin != null ? String(rx.dialysateFlowMlMin) : '',
        dialysateTempC: rx.dialysateTempC != null ? String(rx.dialysateTempC) : '',
        dialysateConcentration: rx.dialysateConcentration ?? '',
        durationMin: rx.durationMin != null ? String(rx.durationMin) : '',
        ufGoalMl: rx.ufGoalMl != null ? String(rx.ufGoalMl) : '',
        ufRateMlHr: rx.ufRateMlHr != null ? String(rx.ufRateMlHr) : '',
        anticoagulation: rx.anticoagulation ?? '',
        heparinDoseUnits: rx.heparinDoseUnits != null ? String(rx.heparinDoseUnits) : '',
        dialyzerName: rx.dialyzerName ?? '',
        notes: rx.notes ?? '',
      }
    : EMPTY_RX;

/**
 * Dialysis: patient assessment, session scheduling, machine/dialyzer and UF goal assignment,
 * pre/post vitals and weight, intradialytic prescription and medications, complications and
 * consumables linked to billing.
 */
export function DialysisWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const auth = useOptionalAuth();
  const permissions = auth?.user?.permissions ?? [];
  const canReadPatients = permissions.length === 0 || permissions.includes('patient:read:patient');
  const canWrite = permissions.length === 0 || permissions.includes('dialysis:write:dialysis');

  const [profiles, setProfiles] = useState<DialysisProfile[]>([]);
  const [sessions, setSessions] = useState<DialysisSession[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [modalError, setModalError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [profileList, sessionList] = await Promise.all([
        apiFetch<DialysisProfile[]>('/dialysis/patients').catch(() => [] as DialysisProfile[]),
        apiFetch<DialysisSession[]>('/dialysis/sessions').catch(() => [] as DialysisSession[]),
      ]);
      setProfiles(profileList ?? []);
      setSessions(sessionList ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load dialysis data');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  useRealtimeRefresh(['dialysis', 'encounter'], load);

  useEffect(() => {
    if (!canReadPatients) return;
    const ids = [...new Set([...profiles.map((p) => p.patientId), ...sessions.map((s) => s.patientId)])].filter(
      (id) => id && !names[id],
    );
    if (ids.length === 0) return;
    let cancelled = false;
    void Promise.all(
      ids.slice(0, 30).map((id) =>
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
  }, [apiFetch, profiles, sessions, names, canReadPatients]);

  // --- patient registration / assessment -----------------------------------

  const [profileOpen, setProfileOpen] = useState(false);
  const [editingProfile, setEditingProfile] = useState<DialysisProfile | null>(null);
  const [patientQuery, setPatientQuery] = useState('');
  const [patientResults, setPatientResults] = useState<PatientSummary[]>([]);
  const [selectedPatient, setSelectedPatient] = useState<PatientSummary | null>(null);
  const [profileForm, setProfileForm] = useState({
    accessType: 'avf',
    dryWeightKg: '',
    hepatitisStatus: 'negative',
    bloodGroup: '',
    frequency: '3x/week',
    targetDurationMin: '240',
    nephrologistName: '',
    notes: '',
  });

  function openNewProfile() {
    setEditingProfile(null);
    setSelectedPatient(null);
    setPatientQuery('');
    setPatientResults([]);
    setProfileForm({
      accessType: 'avf',
      dryWeightKg: '',
      hepatitisStatus: 'negative',
      bloodGroup: '',
      frequency: '3x/week',
      targetDurationMin: '240',
      nephrologistName: '',
      notes: '',
    });
    setModalError(null);
    setProfileOpen(true);
  }

  function openEditProfile(profile: DialysisProfile) {
    setEditingProfile(profile);
    setSelectedPatient(null);
    setPatientQuery('');
    setPatientResults([]);
    setProfileForm({
      accessType: profile.accessType,
      dryWeightKg: profile.dryWeightKg != null ? String(profile.dryWeightKg) : '',
      hepatitisStatus: profile.hepatitisStatus,
      bloodGroup: profile.bloodGroup ?? '',
      frequency: profile.frequency ?? '',
      targetDurationMin: profile.targetDurationMin != null ? String(profile.targetDurationMin) : '',
      nephrologistName: profile.nephrologistName ?? '',
      notes: profile.notes ?? '',
    });
    setModalError(null);
    setProfileOpen(true);
  }

  async function searchPatients() {
    if (patientQuery.trim().length < 2) {
      setPatientResults([]);
      return;
    }
    try {
      setPatientResults(
        (await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(patientQuery.trim())}&size=8`)) ?? [],
      );
    } catch {
      setPatientResults([]);
    }
  }

  async function saveProfile() {
    if (!editingProfile && !selectedPatient) {
      setModalError('Select a patient before registering a dialysis record.');
      return;
    }
    if (!profileForm.accessType || !profileForm.hepatitisStatus) {
      setModalError('Access type and hepatitis status are required.');
      return;
    }
    setBusy(true);
    setModalError(null);
    try {
      const body = {
        accessType: profileForm.accessType,
        dryWeightKg: numOrUndefined(profileForm.dryWeightKg),
        hepatitisStatus: profileForm.hepatitisStatus,
        bloodGroup: profileForm.bloodGroup.trim() || undefined,
        frequency: profileForm.frequency.trim() || undefined,
        targetDurationMin: numOrUndefined(profileForm.targetDurationMin),
        nephrologistName: profileForm.nephrologistName.trim() || undefined,
        notes: profileForm.notes.trim() || undefined,
      };
      if (editingProfile) {
        await apiFetch(`/dialysis/patients/${editingProfile.id}`, { method: 'PATCH', body: JSON.stringify(body) });
        setNotice('Dialysis assessment updated');
      } else {
        await apiFetch('/dialysis/patients', {
          method: 'POST',
          body: JSON.stringify({ ...body, patientId: selectedPatient?.id }),
        });
        setNotice('Dialysis patient registered');
      }
      setProfileOpen(false);
      await load();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to save the dialysis assessment');
    } finally {
      setBusy(false);
    }
  }

  // --- session scheduling ---------------------------------------------------

  const [scheduleTarget, setScheduleTarget] = useState<DialysisProfile | null>(null);
  const [scheduleForm, setScheduleForm] = useState({
    scheduledStartAt: '',
    shift: 'morning',
    machineNo: '',
    dialyzerName: '',
    ufGoalMl: '',
    notes: '',
  });

  function openSchedule(profile: DialysisProfile) {
    setScheduleTarget(profile);
    setScheduleForm({ scheduledStartAt: '', shift: 'morning', machineNo: '', dialyzerName: '', ufGoalMl: '', notes: '' });
    setModalError(null);
  }

  async function createSession() {
    if (!scheduleTarget) return;
    if (!scheduleForm.scheduledStartAt) {
      setModalError('Scheduled date and time are required.');
      return;
    }
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch('/dialysis/sessions', {
        method: 'POST',
        body: JSON.stringify({
          patientId: scheduleTarget.patientId,
          profileId: scheduleTarget.id,
          scheduledStartAt: new Date(scheduleForm.scheduledStartAt).toISOString(),
          shift: scheduleForm.shift || undefined,
          machineNo: scheduleForm.machineNo.trim() || undefined,
          dialyzerName: scheduleForm.dialyzerName.trim() || undefined,
          ufGoalMl: numOrUndefined(scheduleForm.ufGoalMl),
          notes: scheduleForm.notes.trim() || undefined,
        }),
      });
      setScheduleTarget(null);
      setNotice('Dialysis session scheduled');
      await load();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to schedule the session');
    } finally {
      setBusy(false);
    }
  }

  // --- machine / dialyzer / UF goal assignment -----------------------------

  const [assignTarget, setAssignTarget] = useState<DialysisSession | null>(null);
  const [assignForm, setAssignForm] = useState({ shift: '', machineNo: '', dialyzerName: '', ufGoalMl: '' });

  function openAssign(session: DialysisSession) {
    setAssignTarget(session);
    setAssignForm({
      shift: session.shift ?? '',
      machineNo: session.machineNo ?? '',
      dialyzerName: session.dialyzerName ?? '',
      ufGoalMl: session.ufGoalMl != null ? String(session.ufGoalMl) : '',
    });
    setModalError(null);
  }

  async function saveAssign() {
    if (!assignTarget) return;
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/dialysis/sessions/${assignTarget.id}/assign`, {
        method: 'PATCH',
        body: JSON.stringify({
          shift: assignForm.shift || undefined,
          machineNo: assignForm.machineNo.trim(),
          dialyzerName: assignForm.dialyzerName.trim(),
          ufGoalMl: numOrUndefined(assignForm.ufGoalMl),
        }),
      });
      setAssignTarget(null);
      setNotice('Machine, dialyzer and ultrafiltration goal updated');
      await load();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to assign the session');
    } finally {
      setBusy(false);
    }
  }

  // --- session status -------------------------------------------------------

  async function changeStatus(session: DialysisSession, status: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/dialysis/sessions/${session.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setNotice(`Session ${formatStatus(status).toLowerCase()}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to set ${status}`);
    } finally {
      setBusy(false);
    }
  }

  // --- vitals ---------------------------------------------------------------

  const [vitalsTarget, setVitalsTarget] = useState<DialysisSession | null>(null);
  const [vitalsList, setVitalsList] = useState<DialysisVitals[]>([]);
  const [vitalsForm, setVitalsForm] = useState({
    phase: 'pre',
    systolic: '',
    diastolic: '',
    pulse: '',
    temperatureC: '',
    spo2: '',
    weightKg: '',
    notes: '',
  });

  async function loadVitals(sessionId: string) {
    try {
      setVitalsList((await apiFetch<DialysisVitals[]>(`/dialysis/sessions/${sessionId}/vitals`)) ?? []);
    } catch {
      setVitalsList([]);
    }
  }

  async function openVitals(session: DialysisSession) {
    setVitalsTarget(session);
    setVitalsList([]);
    setVitalsForm({ phase: 'pre', systolic: '', diastolic: '', pulse: '', temperatureC: '', spo2: '', weightKg: '', notes: '' });
    setModalError(null);
    await loadVitals(session.id);
  }

  async function addVitals() {
    if (!vitalsTarget) return;
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/dialysis/sessions/${vitalsTarget.id}/vitals`, {
        method: 'POST',
        body: JSON.stringify({
          phase: vitalsForm.phase,
          systolic: numOrUndefined(vitalsForm.systolic),
          diastolic: numOrUndefined(vitalsForm.diastolic),
          pulse: numOrUndefined(vitalsForm.pulse),
          temperatureC: numOrUndefined(vitalsForm.temperatureC),
          spo2: numOrUndefined(vitalsForm.spo2),
          weightKg: numOrUndefined(vitalsForm.weightKg),
          notes: vitalsForm.notes.trim() || undefined,
        }),
      });
      setVitalsForm({ phase: vitalsForm.phase, systolic: '', diastolic: '', pulse: '', temperatureC: '', spo2: '', weightKg: '', notes: '' });
      await loadVitals(vitalsTarget.id);
      await load();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to record vitals');
    } finally {
      setBusy(false);
    }
  }

  // --- dialysis prescription ------------------------------------------------

  const [rxTarget, setRxTarget] = useState<DialysisSession | null>(null);
  const [rxForm, setRxForm] = useState(EMPTY_RX);
  const [rxExists, setRxExists] = useState(false);

  async function openPrescription(session: DialysisSession) {
    setRxTarget(session);
    setRxForm(EMPTY_RX);
    setRxExists(false);
    setModalError(null);
    try {
      const rx = await apiFetch<DialysisPrescription>(`/dialysis/sessions/${session.id}/prescription`);
      setRxForm(rxFrom(rx));
      setRxExists(true);
    } catch {
      // No prescription recorded yet.
    }
  }

  async function savePrescription() {
    if (!rxTarget) return;
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/dialysis/sessions/${rxTarget.id}/prescription`, {
        method: 'POST',
        body: JSON.stringify({
          bloodFlowMlMin: numOrUndefined(rxForm.bloodFlowMlMin),
          dialysateFlowMlMin: numOrUndefined(rxForm.dialysateFlowMlMin),
          dialysateTempC: numOrUndefined(rxForm.dialysateTempC),
          dialysateConcentration: rxForm.dialysateConcentration.trim() || undefined,
          durationMin: numOrUndefined(rxForm.durationMin),
          ufGoalMl: numOrUndefined(rxForm.ufGoalMl),
          ufRateMlHr: numOrUndefined(rxForm.ufRateMlHr),
          anticoagulation: rxForm.anticoagulation.trim() || undefined,
          heparinDoseUnits: numOrUndefined(rxForm.heparinDoseUnits),
          dialyzerName: rxForm.dialyzerName.trim() || undefined,
          notes: rxForm.notes.trim() || undefined,
        }),
      });
      setRxTarget(null);
      setNotice('Dialysis prescription saved');
      await load();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to save the prescription');
    } finally {
      setBusy(false);
    }
  }

  // --- medications during session -------------------------------------------

  const [medsTarget, setMedsTarget] = useState<DialysisSession | null>(null);
  const [medsList, setMedsList] = useState<DialysisMedication[]>([]);
  const [medForm, setMedForm] = useState({ drugName: '', dose: '', route: 'iv', notes: '' });

  async function loadMeds(sessionId: string) {
    try {
      setMedsList((await apiFetch<DialysisMedication[]>(`/dialysis/sessions/${sessionId}/medications`)) ?? []);
    } catch {
      setMedsList([]);
    }
  }

  async function openMeds(session: DialysisSession) {
    setMedsTarget(session);
    setMedsList([]);
    setMedForm({ drugName: '', dose: '', route: 'iv', notes: '' });
    setModalError(null);
    await loadMeds(session.id);
  }

  async function addMed() {
    if (!medsTarget) return;
    if (!medForm.drugName.trim()) {
      setModalError('Drug name is required.');
      return;
    }
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/dialysis/sessions/${medsTarget.id}/medications`, {
        method: 'POST',
        body: JSON.stringify({
          drugName: medForm.drugName.trim(),
          dose: medForm.dose.trim() || undefined,
          route: medForm.route || undefined,
          notes: medForm.notes.trim() || undefined,
        }),
      });
      setMedForm({ drugName: '', dose: '', route: 'iv', notes: '' });
      await loadMeds(medsTarget.id);
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to record the medication');
    } finally {
      setBusy(false);
    }
  }

  // --- complications --------------------------------------------------------

  const [compTarget, setCompTarget] = useState<DialysisSession | null>(null);
  const [compList, setCompList] = useState<DialysisComplication[]>([]);
  const [compForm, setCompForm] = useState({
    complicationType: 'hypotension',
    severity: 'mild',
    description: '',
    actionTaken: '',
  });

  async function loadComplications(sessionId: string) {
    try {
      setCompList((await apiFetch<DialysisComplication[]>(`/dialysis/sessions/${sessionId}/complications`)) ?? []);
    } catch {
      setCompList([]);
    }
  }

  async function openComplications(session: DialysisSession) {
    setCompTarget(session);
    setCompList([]);
    setCompForm({ complicationType: 'hypotension', severity: 'mild', description: '', actionTaken: '' });
    setModalError(null);
    await loadComplications(session.id);
  }

  async function addComplication() {
    if (!compTarget) return;
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/dialysis/sessions/${compTarget.id}/complications`, {
        method: 'POST',
        body: JSON.stringify({
          complicationType: compForm.complicationType,
          severity: compForm.severity,
          description: compForm.description.trim() || undefined,
          actionTaken: compForm.actionTaken.trim() || undefined,
        }),
      });
      setCompForm({ complicationType: compForm.complicationType, severity: compForm.severity, description: '', actionTaken: '' });
      await loadComplications(compTarget.id);
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to record the complication');
    } finally {
      setBusy(false);
    }
  }

  // --- consumables / billing ------------------------------------------------

  const [consTarget, setConsTarget] = useState<DialysisSession | null>(null);
  const [consList, setConsList] = useState<DialysisConsumable[]>([]);
  const [consForm, setConsForm] = useState({ name: '', quantity: '1', unitPriceInr: '' });

  async function loadConsumables(sessionId: string) {
    try {
      setConsList((await apiFetch<DialysisConsumable[]>(`/dialysis/sessions/${sessionId}/consumables`)) ?? []);
    } catch {
      setConsList([]);
    }
  }

  async function openConsumables(session: DialysisSession) {
    setConsTarget(session);
    setConsList([]);
    setConsForm({ name: '', quantity: '1', unitPriceInr: '' });
    setModalError(null);
    await loadConsumables(session.id);
  }

  async function addConsumable() {
    if (!consTarget) return;
    if (!consForm.name.trim()) {
      setModalError('Consumable name is required.');
      return;
    }
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/dialysis/sessions/${consTarget.id}/consumables`, {
        method: 'POST',
        body: JSON.stringify({
          name: consForm.name.trim(),
          quantity: numOrUndefined(consForm.quantity) ?? 1,
          unitPriceInr: numOrUndefined(consForm.unitPriceInr),
        }),
      });
      setConsForm({ name: '', quantity: '1', unitPriceInr: '' });
      await loadConsumables(consTarget.id);
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to record the consumable');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Dialysis')}
        description="Patient assessment, session scheduling, vitals, prescriptions, complications and consumables."
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
            <Can anyOf="dialysis:write:dialysis">
              <Button onClick={openNewProfile}>Register dialysis patient</Button>
            </Can>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Dialysis patients</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>Access</TableHead>
                <TableHead>Dry weight</TableHead>
                <TableHead>{t('Hepatitis status')}</TableHead>
                <TableHead>{t('Schedule')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {profiles.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={7}>No dialysis patients registered.</TableCell>
                </TableRow>
              ) : null}
              {profiles.map((profile) => (
                <TableRow key={profile.id}>
                  <TableCell>{names[profile.patientId] ?? profile.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{formatStatus(profile.accessType)}</TableCell>
                  <TableCell>{profile.dryWeightKg != null ? `${profile.dryWeightKg} kg` : '—'}</TableCell>
                  <TableCell>{formatStatus(profile.hepatitisStatus)}</TableCell>
                  <TableCell>{profile.frequency ?? '—'}</TableCell>
                  <TableCell>
                    <Badge variant={statusTone(profile.status)}>{formatStatus(profile.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <Can anyOf="dialysis:write:dialysis">
                        <>
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => openEditProfile(profile)}>
                            Edit assessment
                          </Button>
                          <Button size="sm" disabled={busy} onClick={() => openSchedule(profile)}>
                            Schedule session
                          </Button>
                        </>
                      </Can>
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Dialysis sessions</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Scheduled')}</TableHead>
                <TableHead>{t('Shift')}</TableHead>
                <TableHead>Machine / dialyzer</TableHead>
                <TableHead>UF goal</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {sessions.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={7}>No dialysis sessions scheduled.</TableCell>
                </TableRow>
              ) : null}
              {sessions.map((session) => (
                <TableRow key={session.id}>
                  <TableCell>{names[session.patientId] ?? session.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{new Date(session.scheduledStartAt).toLocaleString()}</TableCell>
                  <TableCell>{formatStatus(session.shift)}</TableCell>
                  <TableCell>
                    {session.machineNo ?? '—'}
                    {session.dialyzerName ? ` · ${session.dialyzerName}` : ''}
                  </TableCell>
                  <TableCell>{session.ufGoalMl != null ? `${session.ufGoalMl} ml` : '—'}</TableCell>
                  <TableCell>
                    <Badge variant={statusTone(session.status)}>{formatStatus(session.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <Can anyOf="dialysis:write:dialysis">
                        {session.status !== 'completed' && session.status !== 'cancelled' ? (
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => openAssign(session)}>
                            {t('Assign')}
                          </Button>
                        ) : null}
                      </Can>
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void openVitals(session)}>
                        {t('Vitals')}
                      </Button>
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void openPrescription(session)}>
                        Prescription
                      </Button>
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void openMeds(session)}>
                        Meds
                      </Button>
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void openComplications(session)}>
                        {t('Complications')}
                      </Button>
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void openConsumables(session)}>
                        {t('Consumables')}
                      </Button>
                      {session.status === 'scheduled' ? (
                        <Can anyOf="dialysis:write:dialysis">
                          <Button size="sm" disabled={busy} onClick={() => void changeStatus(session, 'in_progress')}>
                            {t('Start')}
                          </Button>
                        </Can>
                      ) : null}
                      {session.status === 'in_progress' ? (
                        <Can anyOf="dialysis:write:dialysis">
                          <Button size="sm" disabled={busy} onClick={() => void changeStatus(session, 'completed')}>
                            {t('Complete')}
                          </Button>
                        </Can>
                      ) : null}
                      {session.status === 'scheduled' || session.status === 'in_progress' ? (
                        <Can anyOf="dialysis:write:dialysis">
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void changeStatus(session, 'cancelled')}>
                            {t('Cancel')}
                          </Button>
                        </Can>
                      ) : null}
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <DialysisDepthPanel apiFetch={apiFetch} />
      </Stack>

      <Modal
        open={profileOpen}
        onClose={() => setProfileOpen(false)}
        title={editingProfile ? 'Edit dialysis assessment' : 'Register dialysis patient'}
        description={editingProfile ? names[editingProfile.patientId] ?? editingProfile.patientId.slice(0, 8) : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setProfileOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void saveProfile()}>
              {editingProfile ? 'Save assessment' : 'Register patient'}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          {!editingProfile ? (
            <>
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
                <div style={{ flex: 1 }}>
                  <Input
                    label={t('Patient search')}
                    value={patientQuery}
                    onChange={(e) => setPatientQuery(e.target.value)}
                    placeholder={t('Name, MRN or phone')}
                  />
                </div>
                <Button variant="outline" onClick={() => void searchPatients()}>
                  {t('Search')}
                </Button>
              </div>
              {patientResults.length > 0 ? (
                <div style={{ display: 'grid', gap: 6 }}>
                  {patientResults.map((p) => (
                    <Button key={p.id} variant={selectedPatient?.id === p.id ? 'primary' : 'outline'} onClick={() => setSelectedPatient(p)}>
                      {fullName(p)} · {p.mrn ?? p.id.slice(0, 8)}
                    </Button>
                  ))}
                </div>
              ) : null}
              {selectedPatient ? <Badge variant="information">Selected: {fullName(selectedPatient)}</Badge> : null}
            </>
          ) : null}
          <Select label="Vascular access" value={profileForm.accessType} onChange={(e) => setProfileForm({ ...profileForm, accessType: e.target.value })}>
            {ACCESS_TYPES.map((a) => (
              <option key={a.value} value={a.value}>
                {a.label}
              </option>
            ))}
          </Select>
          <div style={{ display: 'flex', gap: 12 }}>
            <Input
              label="Dry weight (kg)"
              type="number"
              step="0.1"
              value={profileForm.dryWeightKg}
              onChange={(e) => setProfileForm({ ...profileForm, dryWeightKg: e.target.value })}
            />
            <Input
              label="Target duration (min)"
              type="number"
              value={profileForm.targetDurationMin}
              onChange={(e) => setProfileForm({ ...profileForm, targetDurationMin: e.target.value })}
            />
          </div>
          <Select
            label={t('Hepatitis status')}
            value={profileForm.hepatitisStatus}
            onChange={(e) => setProfileForm({ ...profileForm, hepatitisStatus: e.target.value })}
          >
            {HEPATITIS_STATUSES.map((h) => (
              <option key={h.value} value={h.value}>
                {h.label}
              </option>
            ))}
          </Select>
          <div style={{ display: 'flex', gap: 12 }}>
            <Input label={t('Blood group')} value={profileForm.bloodGroup} onChange={(e) => setProfileForm({ ...profileForm, bloodGroup: e.target.value })} />
            <Input label={t('Frequency')} value={profileForm.frequency} onChange={(e) => setProfileForm({ ...profileForm, frequency: e.target.value })} placeholder="e.g. 3x/week" />
          </div>
          <Input
            label="Nephrologist"
            value={profileForm.nephrologistName}
            onChange={(e) => setProfileForm({ ...profileForm, nephrologistName: e.target.value })}
          />
          <Textarea label="Assessment notes" value={profileForm.notes} onChange={(e) => setProfileForm({ ...profileForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(scheduleTarget)}
        onClose={() => setScheduleTarget(null)}
        title="Schedule dialysis session"
        description={scheduleTarget ? names[scheduleTarget.patientId] ?? scheduleTarget.patientId.slice(0, 8) : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setScheduleTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void createSession()}>
              {t('Schedule')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Input label="Scheduled date and time" type="datetime-local" value={scheduleForm.scheduledStartAt} onChange={(e) => setScheduleForm({ ...scheduleForm, scheduledStartAt: e.target.value })} />
          <Select label={t('Shift')} value={scheduleForm.shift} onChange={(e) => setScheduleForm({ ...scheduleForm, shift: e.target.value })}>
            <option value="morning">{t('Morning')}</option>
            <option value="evening">{t('Evening')}</option>
            <option value="night">{t('Night')}</option>
          </Select>
          <div style={{ display: 'flex', gap: 12 }}>
            <Input label={t('Machine no')} value={scheduleForm.machineNo} onChange={(e) => setScheduleForm({ ...scheduleForm, machineNo: e.target.value })} placeholder="e.g. HD-03" />
            <Input label={t('Dialyzer')} value={scheduleForm.dialyzerName} onChange={(e) => setScheduleForm({ ...scheduleForm, dialyzerName: e.target.value })} placeholder="e.g. F6 HPS" />
          </div>
          <Input label={t('UF goal (ml)')} type="number" value={scheduleForm.ufGoalMl} onChange={(e) => setScheduleForm({ ...scheduleForm, ufGoalMl: e.target.value })} />
          <Textarea label={t('Notes')} value={scheduleForm.notes} onChange={(e) => setScheduleForm({ ...scheduleForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(assignTarget)}
        onClose={() => setAssignTarget(null)}
        title="Assign machine / dialyzer"
        description={assignTarget ? new Date(assignTarget.scheduledStartAt).toLocaleString() : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setAssignTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void saveAssign()}>
              {t('Save assignment')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Select label={t('Shift')} value={assignForm.shift} onChange={(e) => setAssignForm({ ...assignForm, shift: e.target.value })}>
            <option value="">Unassigned</option>
            <option value="morning">{t('Morning')}</option>
            <option value="evening">{t('Evening')}</option>
            <option value="night">{t('Night')}</option>
          </Select>
          <div style={{ display: 'flex', gap: 12 }}>
            <Input label={t('Machine no')} value={assignForm.machineNo} onChange={(e) => setAssignForm({ ...assignForm, machineNo: e.target.value })} />
            <Input label={t('Dialyzer')} value={assignForm.dialyzerName} onChange={(e) => setAssignForm({ ...assignForm, dialyzerName: e.target.value })} />
          </div>
          <Input label={t('UF goal (ml)')} type="number" value={assignForm.ufGoalMl} onChange={(e) => setAssignForm({ ...assignForm, ufGoalMl: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(vitalsTarget)}
        onClose={() => setVitalsTarget(null)}
        title="Pre / post vitals & weight"
        description={vitalsTarget ? new Date(vitalsTarget.scheduledStartAt).toLocaleString() : undefined}
        footer={
          <Button variant="outline" onClick={() => setVitalsTarget(null)}>
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          {vitalsList.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{t('No vitals recorded.')}</span> : null}
          {vitalsList.map((v) => (
            <div key={v.id} style={{ fontSize: 13, borderBottom: '1px solid var(--sq-border)', paddingBottom: 6 }}>
              <strong>{formatStatus(v.phase)}</strong> · BP {v.systolic ?? '—'}/{v.diastolic ?? '—'} · Pulse {v.pulse ?? '—'} · Temp {v.temperatureC ?? '—'}°C · SpO2 {v.spo2 ?? '—'}% · Weight {v.weightKg ?? '—'} kg · {new Date(v.recordedAt).toLocaleTimeString()}
            </div>
          ))}
          {canWrite ? (
            <>
              <Select label="Phase" value={vitalsForm.phase} onChange={(e) => setVitalsForm({ ...vitalsForm, phase: e.target.value })}>
                <option value="pre">Pre-dialysis</option>
                <option value="intra">Intra-dialysis</option>
                <option value="post">Post-dialysis</option>
              </Select>
              <div style={{ display: 'flex', gap: 12 }}>
                <Input label={t('Systolic')} type="number" value={vitalsForm.systolic} onChange={(e) => setVitalsForm({ ...vitalsForm, systolic: e.target.value })} />
                <Input label={t('Diastolic')} type="number" value={vitalsForm.diastolic} onChange={(e) => setVitalsForm({ ...vitalsForm, diastolic: e.target.value })} />
                <Input label={t('Pulse')} type="number" value={vitalsForm.pulse} onChange={(e) => setVitalsForm({ ...vitalsForm, pulse: e.target.value })} />
              </div>
              <div style={{ display: 'flex', gap: 12 }}>
                <Input label="Temperature (°C)" type="number" step="0.1" value={vitalsForm.temperatureC} onChange={(e) => setVitalsForm({ ...vitalsForm, temperatureC: e.target.value })} />
                <Input label={t('SpO2 (%)')} type="number" value={vitalsForm.spo2} onChange={(e) => setVitalsForm({ ...vitalsForm, spo2: e.target.value })} />
                <Input label={t('Weight (kg)')} type="number" step="0.1" value={vitalsForm.weightKg} onChange={(e) => setVitalsForm({ ...vitalsForm, weightKg: e.target.value })} />
              </div>
              <Input label="Vitals notes" value={vitalsForm.notes} onChange={(e) => setVitalsForm({ ...vitalsForm, notes: e.target.value })} />
              <Button loading={busy} onClick={() => void addVitals()}>
                {t('Record vitals')}
              </Button>
            </>
          ) : null}
        </Stack>
      </Modal>

      <Modal
        open={Boolean(rxTarget)}
        onClose={() => setRxTarget(null)}
        title="Dialysis prescription"
        description={rxTarget ? new Date(rxTarget.scheduledStartAt).toLocaleString() : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setRxTarget(null)}>
              {canWrite ? 'Cancel' : 'Close'}
            </Button>
            {canWrite ? (
              <Button loading={busy} onClick={() => void savePrescription()}>
                Save prescription
              </Button>
            ) : null}
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          {canWrite ? (
            <>
              <div style={{ display: 'flex', gap: 12 }}>
                <Input label="Blood flow (ml/min)" type="number" value={rxForm.bloodFlowMlMin} onChange={(e) => setRxForm({ ...rxForm, bloodFlowMlMin: e.target.value })} />
                <Input label="Dialysate flow (ml/min)" type="number" value={rxForm.dialysateFlowMlMin} onChange={(e) => setRxForm({ ...rxForm, dialysateFlowMlMin: e.target.value })} />
              </div>
              <div style={{ display: 'flex', gap: 12 }}>
                <Input label="Dialysate temp (°C)" type="number" step="0.1" value={rxForm.dialysateTempC} onChange={(e) => setRxForm({ ...rxForm, dialysateTempC: e.target.value })} />
                <Input label="Dialysate concentration" value={rxForm.dialysateConcentration} onChange={(e) => setRxForm({ ...rxForm, dialysateConcentration: e.target.value })} placeholder="e.g. 1.5% / 2.5%" />
              </div>
              <div style={{ display: 'flex', gap: 12 }}>
                <Input label="Duration (min)" type="number" value={rxForm.durationMin} onChange={(e) => setRxForm({ ...rxForm, durationMin: e.target.value })} />
                <Input label={t('UF goal (ml)')} type="number" value={rxForm.ufGoalMl} onChange={(e) => setRxForm({ ...rxForm, ufGoalMl: e.target.value })} />
                <Input label="UF rate (ml/hr)" type="number" step="0.1" value={rxForm.ufRateMlHr} onChange={(e) => setRxForm({ ...rxForm, ufRateMlHr: e.target.value })} />
              </div>
              <div style={{ display: 'flex', gap: 12 }}>
                <Input label="Anticoagulation" value={rxForm.anticoagulation} onChange={(e) => setRxForm({ ...rxForm, anticoagulation: e.target.value })} placeholder="e.g. Heparin" />
                <Input label="Heparin dose (units)" type="number" value={rxForm.heparinDoseUnits} onChange={(e) => setRxForm({ ...rxForm, heparinDoseUnits: e.target.value })} />
              </div>
              <Input label={t('Dialyzer')} value={rxForm.dialyzerName} onChange={(e) => setRxForm({ ...rxForm, dialyzerName: e.target.value })} />
              <Textarea label="Prescription notes" value={rxForm.notes} onChange={(e) => setRxForm({ ...rxForm, notes: e.target.value })} />
            </>
          ) : rxExists ? (
            <div style={{ fontSize: 13, display: 'grid', gap: 4 }}>
              <div>Blood flow: {rxForm.bloodFlowMlMin || '—'} ml/min · Dialysate flow: {rxForm.dialysateFlowMlMin || '—'} ml/min</div>
              <div>Dialysate: {rxForm.dialysateConcentration || '—'} at {rxForm.dialysateTempC || '—'}°C</div>
              <div>Duration: {rxForm.durationMin || '—'} min · UF goal: {rxForm.ufGoalMl || '—'} ml · UF rate: {rxForm.ufRateMlHr || '—'} ml/hr</div>
              <div>Anticoagulation: {rxForm.anticoagulation || '—'} {rxForm.heparinDoseUnits ? `(${rxForm.heparinDoseUnits} units)` : ''} · Dialyzer: {rxForm.dialyzerName || '—'}</div>
              {rxForm.notes ? <div>Notes: {rxForm.notes}</div> : null}
            </div>
          ) : (
            <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No prescription recorded.</div>
          )}
        </Stack>
      </Modal>

      <Modal
        open={Boolean(medsTarget)}
        onClose={() => setMedsTarget(null)}
        title="Medications during session"
        description={medsTarget ? new Date(medsTarget.scheduledStartAt).toLocaleString() : undefined}
        footer={
          <Button variant="outline" onClick={() => setMedsTarget(null)}>
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          {medsList.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No medications recorded.</span> : null}
          {medsList.map((m) => (
            <div key={m.id} style={{ fontSize: 13, borderBottom: '1px solid var(--sq-border)', paddingBottom: 6 }}>
              {m.drugName} {m.dose ? `· ${m.dose}` : ''} {m.route ? `· ${m.route}` : ''} · {new Date(m.givenAt).toLocaleTimeString()}
            </div>
          ))}
          {canWrite ? (
            <>
              <div style={{ display: 'flex', gap: 12 }}>
                <Input label={t('Drug name')} value={medForm.drugName} onChange={(e) => setMedForm({ ...medForm, drugName: e.target.value })} placeholder="e.g. Erythropoietin" />
                <Input label={t('Dose')} value={medForm.dose} onChange={(e) => setMedForm({ ...medForm, dose: e.target.value })} placeholder="e.g. 4000 IU" />
              </div>
              <div style={{ display: 'flex', gap: 12 }}>
                <Select label={t('Route')} value={medForm.route} onChange={(e) => setMedForm({ ...medForm, route: e.target.value })}>
                  <option value="iv">{t('IV')}</option>
                  <option value="sc">Subcutaneous</option>
                  <option value="oral">{t('Oral')}</option>
                </Select>
                <Input label="Medication notes" value={medForm.notes} onChange={(e) => setMedForm({ ...medForm, notes: e.target.value })} />
              </div>
              <Button loading={busy} onClick={() => void addMed()}>
                Add medication
              </Button>
            </>
          ) : null}
        </Stack>
      </Modal>

      <Modal
        open={Boolean(compTarget)}
        onClose={() => setCompTarget(null)}
        title="Intradialytic complications"
        description={compTarget ? new Date(compTarget.scheduledStartAt).toLocaleString() : undefined}
        footer={
          <Button variant="outline" onClick={() => setCompTarget(null)}>
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          {compList.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No complications recorded.</span> : null}
          {compList.map((c) => (
            <div key={c.id} style={{ fontSize: 13, borderBottom: '1px solid var(--sq-border)', paddingBottom: 6 }}>
              <strong>{formatStatus(c.complicationType)}</strong> · {formatStatus(c.severity)} · {c.description ?? '—'} · Action: {c.actionTaken ?? '—'} · {new Date(c.occurredAt).toLocaleTimeString()}
            </div>
          ))}
          {canWrite ? (
            <>
              <div style={{ display: 'flex', gap: 12 }}>
                <Select label="Complication" value={compForm.complicationType} onChange={(e) => setCompForm({ ...compForm, complicationType: e.target.value })}>
                  {COMPLICATION_TYPES.map((c) => (
                    <option key={c.value} value={c.value}>
                      {c.label}
                    </option>
                  ))}
                </Select>
                <Select label={t('Severity')} value={compForm.severity} onChange={(e) => setCompForm({ ...compForm, severity: e.target.value })}>
                  <option value="mild">{t('Mild')}</option>
                  <option value="moderate">{t('Moderate')}</option>
                  <option value="severe">{t('Severe')}</option>
                </Select>
              </div>
              <Input label={t('Description')} value={compForm.description} onChange={(e) => setCompForm({ ...compForm, description: e.target.value })} />
              <Input label="Action taken" value={compForm.actionTaken} onChange={(e) => setCompForm({ ...compForm, actionTaken: e.target.value })} />
              <Button loading={busy} onClick={() => void addComplication()}>
                Record complication
              </Button>
            </>
          ) : null}
        </Stack>
      </Modal>

      <Modal
        open={Boolean(consTarget)}
        onClose={() => setConsTarget(null)}
        title="Consumables & billing"
        description={consTarget ? new Date(consTarget.scheduledStartAt).toLocaleString() : undefined}
        footer={
          <Button variant="outline" onClick={() => setConsTarget(null)}>
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          {consList.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No consumables recorded.</span> : null}
          {consList.map((c) => (
            <div key={c.id} style={{ fontSize: 13, borderBottom: '1px solid var(--sq-border)', paddingBottom: 6 }}>
              {c.name} × {c.quantity}
              {c.unitPriceInr != null ? ` · ${formatInr(c.unitPriceInr)}` : ''}
              {c.chargeEventId ? ' · Billed' : ''}
            </div>
          ))}
          {canWrite ? (
            <>
              <div style={{ display: 'flex', gap: 12 }}>
                <Input label="Consumable" value={consForm.name} onChange={(e) => setConsForm({ ...consForm, name: e.target.value })} placeholder="e.g. Dialyzer F6 HPS" />
                <Input label={t('Quantity')} type="number" value={consForm.quantity} onChange={(e) => setConsForm({ ...consForm, quantity: e.target.value })} />
                <Input label="Unit price (₹)" type="number" step="0.01" value={consForm.unitPriceInr} onChange={(e) => setConsForm({ ...consForm, unitPriceInr: e.target.value })} />
              </div>
              <Button loading={busy} onClick={() => void addConsumable()}>
                Add consumable
              </Button>
            </>
          ) : null}
        </Stack>
      </Modal>
    </div>
  );
}
