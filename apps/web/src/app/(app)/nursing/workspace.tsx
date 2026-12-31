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
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { Can } from '@/components/can';
import { PatientPicker, type PatientOption } from '@/components/patient-picker';
import { StaffPicker, type StaffOption } from '@/components/staff-picker';
import { statusLabel } from '@/lib/labels';
import { PageSkeleton } from '@/components/ux/page-skeleton';

interface MarRow {
  id: string;
  patientId: string;
  admissionId: string | null;
  medicationName: string;
  dose: string | null;
  route: string | null;
  scheduledAt: string | null;
  administeredAt: string | null;
  status: string;
  drugCode: string | null;
  isPrn: boolean;
  highAlert: boolean;
}

interface SchedulablePrescription {
  id: string | null;
  prescriptionId?: string | null;
  encounterId?: string | null;
  drugName: string;
  dose?: string | null;
  frequency?: string | null;
  frequencyCode?: string | null;
  route?: string | null;
  quantity?: number | null;
  isPrn?: boolean;
  status: string;
}

function normalizePrescription(row: SchedulablePrescription): SchedulablePrescription {
  return { ...row, id: row.prescriptionId ?? row.id ?? null };
}

interface VitalsRow {
  id: string;
  patientId: string;
  systolic: number | null;
  diastolic: number | null;
  heartRate: number | null;
  temperature: number | null;
  oxygenSaturation: number | null;
  recordedAt: string | null;
}

interface HandoverRow {
  id: string;
  shift: string;
  situation: string | null;
  background: string | null;
  assessment: string | null;
  recommendation: string | null;
  authoredAt: string | null;
}

interface AssessmentRow {
  id: string;
  patientId: string;
  assessmentType: string;
  findings: string | null;
  riskLevel: string | null;
  assessedAt: string | null;
}

interface CarePlanRow {
  id: string;
  patientId: string;
  title: string;
  goal: string | null;
  interventions: string | null;
  problem: string | null;
  status: string;
}

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

interface PumpRecord {
  id: string;
  patientId: string;
  deviceId: string;
  drugName: string;
  rateMlPerHour: number | null;
  volumeMl: number | null;
  status: string;
  startedAt: string | null;
}

interface EarlyWarningRow {
  id: string;
  patientId: string;
  scoreType: string;
  score: number;
  riskLevel: string;
  escalation: string | null;
  bundleTriggered: boolean;
  recordedAt: string | null;
}

interface BundleRow {
  id: string;
  patientId: string;
  triggerType: string;
  status: string;
  checklist: string[];
  openedAt: string | null;
}

interface WorkloadRow {
  patientId: string;
  scheduledMeds: number;
  highAlertScheduled: number;
  activeCarePlans: number;
  latestNewsScore: number | null;
  riskLevel: string | null;
  acuityLevel: string;
  workloadScore: number;
}

interface BcmaVerifyResult {
  rightPatient: boolean;
  rightDrug: boolean;
  rightDose: boolean;
  rightRoute: boolean;
  rightTime: boolean;
  allRightsVerified: boolean;
  messages: string[];
  expectedPatientBarcode: string | null;
  expectedDrugCode: string | null;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const OMISSION_CODES = ['PATIENT_REFUSED', 'NPO', 'VOMITING', 'UNAVAILABLE', 'HELD_FOR_CLINICAL_REASON', 'PATIENT_ABSENT'];

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

function marTone(status: string): BadgeVariant {
  if (status === 'administered') return 'success';
  if (status === 'omitted') return 'warning';
  if (status === 'scheduled') return 'information';
  return 'neutral';
}

/**
 * Nursing / eMAR: the medication round with the barcode safety check, observations, handover,
 * assessments and care plans.
 */
export function NursingWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [mar, setMar] = useState<MarRow[]>([]);
  const [vitals, setVitals] = useState<VitalsRow[]>([]);
  const [handovers, setHandovers] = useState<HandoverRow[]>([]);
  const [assessments, setAssessments] = useState<AssessmentRow[]>([]);
  const [carePlans, setCarePlans] = useState<CarePlanRow[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [mrns, setMrns] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [pumpRecords, setPumpRecords] = useState<PumpRecord[]>([]);
  const [earlyWarnings, setEarlyWarnings] = useState<EarlyWarningRow[]>([]);
  const [bundles, setBundles] = useState<BundleRow[]>([]);
  const [workload, setWorkload] = useState<WorkloadRow[]>([]);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [meds, obs, handoverList, assessmentList, planList, pumps, ews, bundleList, loadRows] = await Promise.all([
        apiFetch<MarRow[]>('/nursing/mar'),
        apiFetch<VitalsRow[]>('/nursing/vitals'),
        apiFetch<HandoverRow[]>('/nursing/handovers'),
        apiFetch<AssessmentRow[]>('/nursing/assessments'),
        apiFetch<CarePlanRow[]>('/nursing/careplans'),
        apiFetch<PumpRecord[]>('/nursing/infusions/pump'),
        apiFetch<EarlyWarningRow[]>('/nursing/early-warning'),
        apiFetch<BundleRow[]>('/nursing/bundles'),
        apiFetch<WorkloadRow[]>('/nursing/workload'),
      ]);
      setMar(Array.isArray(meds) ? meds : []);
      setVitals(Array.isArray(obs) ? obs : []);
      setHandovers(Array.isArray(handoverList) ? handoverList : []);
      setAssessments(Array.isArray(assessmentList) ? assessmentList : []);
      setCarePlans(Array.isArray(planList) ? planList : []);
      setPumpRecords(Array.isArray(pumps) ? pumps : []);
      setEarlyWarnings(Array.isArray(ews) ? ews : []);
      setBundles(Array.isArray(bundleList) ? bundleList : []);
      setWorkload(Array.isArray(loadRows) ? loadRows : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the nursing workspace');
    } finally {
      setLoading(false);
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  // Realtime: another seat's write repaints this board without waiting for the poll.
  useRealtimeRefresh(['nursing', 'admission', 'encounter'], load);

  useEffect(() => {
    const ids = [...new Set([...mar, ...vitals, ...assessments, ...carePlans].map((r) => r.patientId))].filter((id) => id && !names[id]);
    if (ids.length === 0) return;
    let cancelled = false;
    void Promise.all(
      ids.slice(0, 25).map((id) =>
        apiFetch<PatientSummary>(`/patients/${id}`)
          .then((p) => [id, fullName(p), p.mrn ?? ''] as const)
          .catch(() => [id, id.slice(0, 8), ''] as const),
      ),
    ).then((rows) => {
      if (cancelled) return;
      setNames((current) => ({ ...current, ...Object.fromEntries(rows.map((r) => [r[0], r[1]])) }));
      setMrns((current) => ({ ...current, ...Object.fromEntries(rows.map((r) => [r[0], r[2]])) }));
    });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, mar, vitals, assessments, carePlans, names]);

  // --- administer / omit ----------------------------------------------------
  const [medTarget, setMedTarget] = useState<MarRow | null>(null);
  const [patientBarcode, setPatientBarcode] = useState('');
  const [drugBarcode, setDrugBarcode] = useState('');
  const [prnReason, setPrnReason] = useState('');
  const [secondChecker, setSecondChecker] = useState<StaffOption | null>(null);
  const [marPatient, setMarPatient] = useState<PatientOption | null>(null);

  // --- Schedule eMAR from an active prescription ----------------------------
  const [scheduleOpen, setScheduleOpen] = useState(false);
  const [schedulePatient, setSchedulePatient] = useState<PatientOption | null>(null);
  const [schedulePrescriptions, setSchedulePrescriptions] = useState<SchedulablePrescription[]>([]);
  const [schedulePrescriptionId, setSchedulePrescriptionId] = useState('');
  const [scheduleAdmissionId, setScheduleAdmissionId] = useState('');
  const [scheduleDoses, setScheduleDoses] = useState('1');
  const [scheduleStartAt, setScheduleStartAt] = useState('');
  const [loadingScheduleRx, setLoadingScheduleRx] = useState(false);

  useEffect(() => {
    if (!scheduleOpen || !schedulePatient?.id) {
      setSchedulePrescriptions([]);
      setSchedulePrescriptionId('');
      setScheduleAdmissionId('');
      return;
    }
    let cancelled = false;
    setLoadingScheduleRx(true);
    const patientId = encodeURIComponent(schedulePatient.id);
    void Promise.all([
      apiFetch<SchedulablePrescription[]>(`/nursing/mar/schedulable?patientId=${patientId}`),
      apiFetch<{ encounters?: Array<{ prescriptions?: SchedulablePrescription[] }> }>(
        `/patient360/${patientId}`,
      ),
      apiFetch<Array<{ id: string }>>(
        `/admissions?patientId=${patientId}&status=admitted`,
      ),
    ])
      .then(([schedulable, view, activeAdmissions]) => {
        if (cancelled) return;
        const active = (rows: SchedulablePrescription[]) =>
          rows
            .map(normalizePrescription)
            .filter((rx) => rx.id && ['prescribed', 'active'].includes(String(rx.status ?? '').toLowerCase()));
        const rows = Array.isArray(schedulable)
          ? active(schedulable)
          : active((view?.encounters ?? []).flatMap((encounter) => encounter.prescriptions ?? []));
        setSchedulePrescriptions(rows);
        setScheduleAdmissionId(Array.isArray(activeAdmissions) && activeAdmissions[0]?.id ? activeAdmissions[0].id : '');
        setSchedulePrescriptionId((current) =>
          rows.some((rx) => rx.id === current) ? current : rows[0]?.id ?? '',
        );
        setError(null);
      })
      .catch((e) => {
        if (!cancelled) setError(e instanceof Error ? e.message : 'Failed to load active prescriptions');
      })
      .finally(() => {
        if (!cancelled) setLoadingScheduleRx(false);
      });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, scheduleOpen, schedulePatient]);

  async function scheduleMar() {
    if (!schedulePrescriptionId) {
      setError('Select an active prescription to schedule.');
      return;
    }
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<MarRow[] | unknown>('/nursing/mar/schedule', {
        method: 'POST',
        body: JSON.stringify({
          prescriptionId: schedulePrescriptionId,
          admissionId: scheduleAdmissionId.trim() || undefined,
          doses: Number(scheduleDoses) > 0 ? Number(scheduleDoses) : 1,
          startAt: scheduleStartAt ? new Date(scheduleStartAt).toISOString() : undefined,
        }),
      });
      const created = Array.isArray(result) ? result.length : 0;
      setScheduleOpen(false);
      setSchedulePatient(null);
      setSchedulePrescriptionId('');
      setScheduleAdmissionId('');
      setScheduleDoses('1');
      setScheduleStartAt('');
      setNotice(created > 0 ? `eMAR scheduled (${created} dose${created === 1 ? '' : 's'})` : 'eMAR schedule saved');
      await load();
    } catch (e) {
      const status = (e as { status?: number } | null)?.status;
      const message = e instanceof Error ? e.message : 'Failed to schedule eMAR';
      if (status === 404 || message.includes('404')) {
        setError('eMAR scheduling is not available on this server yet. No doses were scheduled.');
      } else {
        setError(message);
      }
    } finally {
      setBusy(false);
    }
  }

  function openAdminister(row: MarRow) {
    setMedTarget(row);
    setPatientBarcode('');
    setDrugBarcode('');
    setPrnReason('');
    setSecondChecker(null);
  }

  async function administer() {
    if (!medTarget) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/nursing/mar/${medTarget.id}/administer`, {
        method: 'POST',
        body: JSON.stringify({
          patientBarcode,
          drugBarcode,
          prnReason: prnReason.trim() || undefined,
          secondCheckerId: secondChecker?.id || undefined,
        }),
      });
      setMedTarget(null);
      setNotice(`${medTarget.medicationName} administered`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to administer');
    } finally {
      setBusy(false);
    }
  }

  const [omitTarget, setOmitTarget] = useState<MarRow | null>(null);
  const [omitCode, setOmitCode] = useState('PATIENT_REFUSED');
  const [omitReason, setOmitReason] = useState('');

  async function omit() {
    if (!omitTarget) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/nursing/mar/${omitTarget.id}/omit`, {
        method: 'POST',
        body: JSON.stringify({ code: omitCode, reason: omitReason }),
      });
      setOmitTarget(null);
      setOmitReason('');
      setNotice(`${omitTarget.medicationName} omitted`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to omit the dose');
    } finally {
      setBusy(false);
    }
  }

  // --- M3 BCMA verification + smart pump -----------------------------------
  const [bcmaTarget, setBcmaTarget] = useState<MarRow | null>(null);
  const [bcmaPatientScan, setBcmaPatientScan] = useState('');
  const [bcmaDrugScan, setBcmaDrugScan] = useState('');
  const [bcmaDose, setBcmaDose] = useState('');
  const [bcmaRoute, setBcmaRoute] = useState('');
  const [bcmaRightTime, setBcmaRightTime] = useState(true);
  const [bcmaCheck, setBcmaCheck] = useState<BcmaVerifyResult | null>(null);
  const [bcmaPumpDevice, setBcmaPumpDevice] = useState('');
  const [bcmaPumpRate, setBcmaPumpRate] = useState('');
  const [bcmaSecondChecker, setBcmaSecondChecker] = useState<StaffOption | null>(null);
  const [bcmaPrnReason, setBcmaPrnReason] = useState('');

  function openBcma(row: MarRow) {
    setBcmaTarget(row);
    setBcmaPatientScan('');
    setBcmaDrugScan('');
    setBcmaDose(row.dose ?? '');
    setBcmaRoute(row.route ?? '');
    setBcmaRightTime(true);
    setBcmaCheck(null);
    setBcmaPumpDevice('');
    setBcmaPumpRate('');
    setBcmaSecondChecker(null);
    setBcmaPrnReason('');
  }

  async function verifyBcma() {
    if (!bcmaTarget) return;
    setBusy(true);
    setError(null);
    try {
      const result = await apiFetch<BcmaVerifyResult>(`/nursing/mar/${bcmaTarget.id}/bcma-verify`, {
        method: 'POST',
        body: JSON.stringify({
          patientQr: bcmaPatientScan,
          drugQr: bcmaDrugScan,
          dose: bcmaDose,
          route: bcmaRoute,
          rightTime: bcmaRightTime,
        }),
      });
      setBcmaCheck(result ?? null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'BCMA verification failed');
    } finally {
      setBusy(false);
    }
  }

  async function administerBcma() {
    if (!bcmaTarget) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/nursing/mar/${bcmaTarget.id}/administer-bcma`, {
        method: 'POST',
        body: JSON.stringify({
          patientQr: bcmaPatientScan,
          drugQr: bcmaDrugScan,
          dose: bcmaDose,
          route: bcmaRoute,
          rightTime: bcmaRightTime,
          prnReason: bcmaPrnReason.trim() || undefined,
          secondCheckerId: bcmaSecondChecker?.id || undefined,
          pumpDeviceId: bcmaPumpDevice.trim() || undefined,
          pumpRateMlPerHour: bcmaPumpRate ? Number(bcmaPumpRate) : undefined,
        }),
      });
      setNotice(`${bcmaTarget.medicationName} administered (BCMA verified)`);
      setBcmaTarget(null);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to administer via BCMA');
    } finally {
      setBusy(false);
    }
  }

  async function stopPump(row: PumpRecord) {
    setBusy(true);
    try {
      await apiFetch(`/nursing/infusions/pump/${row.id}/stop`, { method: 'PATCH', body: '{}' });
      setNotice(`${row.drugName} infusion stopped`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to stop the infusion');
    } finally {
      setBusy(false);
    }
  }

  // --- M4 early warning, deterioration bundle, workload --------------------
  const [ewsPatient, setEwsPatient] = useState<PatientOption | null>(null);
  const [ewsForm, setEwsForm] = useState({
    scoreType: 'NEWS2',
    respiratoryRate: '',
    oxygenSaturation: '',
    systolic: '',
    heartRate: '',
    temperature: '',
    supplementalOxygen: false,
  });
  const [bundlePatient, setBundlePatient] = useState<PatientOption | null>(null);
  const [bundleForm, setBundleForm] = useState({ triggerType: 'sepsis', notes: '' });

  async function recordEws() {
    if (!ewsPatient) return;
    setBusy(true);
    setError(null);
    try {
      const row = await apiFetch<EarlyWarningRow>('/nursing/early-warning', {
        method: 'POST',
        body: JSON.stringify({
          patientId: ewsPatient.id,
          scoreType: ewsForm.scoreType,
          respiratoryRate: ewsForm.respiratoryRate ? Number(ewsForm.respiratoryRate) : undefined,
          oxygenSaturation: ewsForm.oxygenSaturation ? Number(ewsForm.oxygenSaturation) : undefined,
          systolic: ewsForm.systolic ? Number(ewsForm.systolic) : undefined,
          heartRate: ewsForm.heartRate ? Number(ewsForm.heartRate) : undefined,
          temperature: ewsForm.temperature ? Number(ewsForm.temperature) : undefined,
          supplementalOxygen: ewsForm.supplementalOxygen,
        }),
      });
      setNotice(`Early warning score ${row?.score ?? ''} (${row?.riskLevel ?? ''})`);
      setEwsPatient(null);
      setEwsForm({ scoreType: 'NEWS2', respiratoryRate: '', oxygenSaturation: '', systolic: '', heartRate: '', temperature: '', supplementalOxygen: false });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to calculate the early warning score');
    } finally {
      setBusy(false);
    }
  }

  async function createBundle() {
    if (!bundlePatient) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/nursing/bundles', {
        method: 'POST',
        body: JSON.stringify({ patientId: bundlePatient.id, triggerType: bundleForm.triggerType, notes: bundleForm.notes || undefined }),
      });
      setNotice('Deterioration bundle opened');
      setBundlePatient(null);
      setBundleForm({ triggerType: 'sepsis', notes: '' });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to open the bundle');
    } finally {
      setBusy(false);
    }
  }

  async function completeBundle(row: BundleRow) {
    setBusy(true);
    try {
      await apiFetch(`/nursing/bundles/${row.id}/status`, { method: 'PATCH', body: JSON.stringify({ status: 'completed' }) });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update the bundle');
    } finally {
      setBusy(false);
    }
  }

  // --- vitals ---------------------------------------------------------------
  const [vitalsOpen, setVitalsOpen] = useState(false);
  const [vitalsForm, setVitalsForm] = useState({ systolic: '', diastolic: '', heartRate: '', temperature: '', oxygenSaturation: '' });
  const [vitalsPatient, setVitalsPatient] = useState('');
  const [vitalsPatientOption, setVitalsPatientOption] = useState<PatientOption | null>(null);

  async function recordVitals() {
    if (!vitalsPatient) return;
    setBusy(true);
    try {
      await apiFetch('/nursing/vitals', {
        method: 'POST',
        body: JSON.stringify({
          patientId: vitalsPatient,
          systolic: vitalsForm.systolic ? Number(vitalsForm.systolic) : undefined,
          diastolic: vitalsForm.diastolic ? Number(vitalsForm.diastolic) : undefined,
          heartRate: vitalsForm.heartRate ? Number(vitalsForm.heartRate) : undefined,
          temperature: vitalsForm.temperature ? Number(vitalsForm.temperature) : undefined,
          oxygenSaturation: vitalsForm.oxygenSaturation ? Number(vitalsForm.oxygenSaturation) : undefined,
        }),
      });
      setVitalsOpen(false);
      setVitalsForm({ systolic: '', diastolic: '', heartRate: '', temperature: '', oxygenSaturation: '' });
      setVitalsPatientOption(null);
      setVitalsPatient('');
      setNotice('Observations recorded');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record observations');
    } finally {
      setBusy(false);
    }
  }

  // --- handover -------------------------------------------------------------
  const [handoverOpen, setHandoverOpen] = useState(false);
  const [handoverForm, setHandoverForm] = useState({ shift: 'morning', situation: '', background: '', assessment: '', recommendation: '' });

  async function saveHandover() {
    setBusy(true);
    try {
      await apiFetch('/nursing/handovers', {
        method: 'POST',
        body: JSON.stringify(handoverForm),
      });
      setHandoverOpen(false);
      setHandoverForm({ shift: 'morning', situation: '', background: '', assessment: '', recommendation: '' });
      setNotice('Handover saved');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save the handover');
    } finally {
      setBusy(false);
    }
  }

  // --- assessment -----------------------------------------------------------
  const [assessmentOpen, setAssessmentOpen] = useState(false);
  const [assessmentForm, setAssessmentForm] = useState({ patientId: '', assessmentType: 'nursing', findings: '', riskLevel: 'low' });
  const [assessmentPatient, setAssessmentPatient] = useState<PatientOption | null>(null);

  async function saveAssessment() {
    if (!assessmentForm.patientId) return;
    setBusy(true);
    try {
      await apiFetch('/nursing/assessments', {
        method: 'POST',
        body: JSON.stringify(assessmentForm),
      });
      setAssessmentOpen(false);
      setAssessmentForm({ patientId: '', assessmentType: 'nursing', findings: '', riskLevel: 'low' });
      setAssessmentPatient(null);
      setNotice('Assessment saved');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save the assessment');
    } finally {
      setBusy(false);
    }
  }

  // --- care plan ------------------------------------------------------------
  const [planOpen, setPlanOpen] = useState(false);
  const [planForm, setPlanForm] = useState({ patientId: '', title: '', problem: '', goal: '', interventions: '' });
  const [planPatient, setPlanPatient] = useState<PatientOption | null>(null);

  async function savePlan() {
    if (!planForm.patientId) return;
    setBusy(true);
    try {
      await apiFetch('/nursing/careplans', { method: 'POST', body: JSON.stringify(planForm) });
      setPlanOpen(false);
      setPlanForm({ patientId: '', title: '', problem: '', goal: '', interventions: '' });
      setPlanPatient(null);
      setNotice('Care plan saved');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save the care plan');
    } finally {
      setBusy(false);
    }
  }

  const visibleMar = marPatient ? mar.filter((row) => row.patientId === marPatient.id) : mar;
  const patientLabel = (patientId: string) => names[patientId] ?? patientId.slice(0, 8);

  if (loading && mar.length === 0 && vitals.length === 0 && handovers.length === 0) {
    return (
      <div style={{ padding: 24 }}>
        <PageSkeleton />
      </div>
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Nursing')}
        description={t('Medication round, observations, handover, assessments and care plans.')}
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
            <Can anyOf="nursing:write:nursing">
              <Button variant="outline" onClick={() => setVitalsOpen(true)}>
                {t('Record observations')}
              </Button>
              <Button onClick={() => setHandoverOpen(true)}>{t('New handover')}</Button>
            </Can>
          </div>
        }
      />

      {error ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <StatusIndicator tone="critical" label={error} />
          <Button size="sm" variant="outline" onClick={() => void load()}>
            {t('Retry')}
          </Button>
        </div>
      ) : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 12, flexWrap: 'wrap', marginBottom: 10 }}>
            <h2 style={{ margin: 0, fontSize: 16 }}>{t('Medication round (eMAR)')}</h2>
            <Can anyOf="nursing:write:nursing">
              <Button
                size="sm"
                variant="outline"
                onClick={() => {
                  setError(null);
                  setNotice(null);
                  setSchedulePatient(null);
                  setSchedulePrescriptionId('');
                  setScheduleAdmissionId('');
                  setScheduleDoses('1');
                  setScheduleStartAt('');
                  setScheduleOpen(true);
                }}
              >
                Schedule eMAR from prescription
              </Button>
            </Can>
          </div>
          <div style={{ maxWidth: 420, marginBottom: 12 }}>
            <PatientPicker
              apiFetch={apiFetch}
              label="Filter medication round by patient"
              value={marPatient}
              onSelect={setMarPatient}
              onClear={() => setMarPatient(null)}
            />
          </div>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Medicine')}</TableHead>
                <TableHead>{t('Dose')}</TableHead>
                <TableHead>{t('Route')}</TableHead>
                <TableHead>{t('Scheduled')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {visibleMar.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={7}>
                    {marPatient ? 'No medication scheduled for this patient yet.' : 'No medication scheduled yet.'}
                  </TableCell>
                </TableRow>
              ) : null}
              {visibleMar.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{names[row.patientId] ?? row.patientId.slice(0, 8)}</TableCell>
                  <TableCell>
                    {row.medicationName} {row.highAlert ? <Badge variant="critical">high alert</Badge> : null}
                  </TableCell>
                  <TableCell>{row.dose ?? '—'}</TableCell>
                  <TableCell>{row.route ?? '—'}</TableCell>
                  <TableCell>{row.scheduledAt ? new Date(row.scheduledAt).toLocaleString() : '—'}</TableCell>
                  <TableCell>
                    <Badge variant={marTone(row.status)}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    {row.status === 'scheduled' ? (
                      <Can anyOf="nursing:write:nursing">
                        <div style={{ display: 'flex', gap: 6 }}>
                          <Button size="sm" disabled={busy} onClick={() => openAdminister(row)}>
                            {t('Administer')}
                          </Button>
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => openBcma(row)}>
                            BCMA
                          </Button>
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => setOmitTarget(row)}>
                            {t('Omit')}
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

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Observations')}</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('BP')}</TableHead>
                <TableHead>{t('HR')}</TableHead>
                <TableHead>{t('Temp')}</TableHead>
                <TableHead>{t('SpO2')}</TableHead>
                <TableHead>{t('Recorded')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {vitals.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>{t('No observations recorded.')}</TableCell>
                </TableRow>
              ) : null}
              {vitals.map((v) => (
                <TableRow key={v.id}>
                  <TableCell>{names[v.patientId] ?? v.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{v.systolic && v.diastolic ? `${v.systolic}/${v.diastolic}` : '—'}</TableCell>
                  <TableCell>{v.heartRate ?? '—'}</TableCell>
                  <TableCell>{v.temperature ?? '—'}</TableCell>
                  <TableCell>{v.oxygenSaturation ?? '—'}</TableCell>
                  <TableCell>{v.recordedAt ? new Date(v.recordedAt).toLocaleString() : '—'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))', gap: 16 }}>
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>{t('Handover')}</h2>
              <Can anyOf="nursing:write:nursing">
                <Button size="sm" variant="outline" onClick={() => setHandoverOpen(true)}>
                  {t('New')}
                </Button>
              </Can>
            </div>
            {handovers.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{t('No handovers.')}</span> : null}
            <div style={{ display: 'grid', gap: 10 }}>
              {handovers.slice(0, 5).map((h) => (
                <div key={h.id} style={{ borderTop: '1px solid var(--sq-border)', paddingTop: 8 }}>
                  <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
                    {h.shift} shift · {h.authoredAt ? new Date(h.authoredAt).toLocaleString() : ''}
                  </div>
                  <div style={{ fontSize: 14 }}>{h.situation ?? '—'}</div>
                </div>
              ))}
            </div>
          </ContentPanel>

          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>{t('Assessments')}</h2>
              <Can anyOf="nursing:write:nursing">
                <Button size="sm" variant="outline" onClick={() => setAssessmentOpen(true)}>
                  {t('New')}
                </Button>
              </Can>
            </div>
            {assessments.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{t('No assessments.')}</span> : null}
            <div style={{ display: 'grid', gap: 8 }}>
              {assessments.slice(0, 5).map((a) => (
                <div key={a.id} style={{ borderTop: '1px solid var(--sq-border)', paddingTop: 8 }}>
                  <div style={{ fontSize: 14 }}>
                    {names[a.patientId] ?? a.patientId.slice(0, 8)} · {a.assessmentType} · {a.riskLevel ?? '—'}
                  </div>
                  <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{a.findings ?? '—'}</div>
                </div>
              ))}
            </div>
          </ContentPanel>

          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>{t('Care plans')}</h2>
              <Can anyOf="nursing:write:nursing">
                <Button size="sm" variant="outline" onClick={() => setPlanOpen(true)}>
                  {t('New')}
                </Button>
              </Can>
            </div>
            {carePlans.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{t('No care plans.')}</span> : null}
            <div style={{ display: 'grid', gap: 8 }}>
              {carePlans.slice(0, 5).map((c) => (
                <div key={c.id} style={{ borderTop: '1px solid var(--sq-border)', paddingTop: 8 }}>
                  <div style={{ fontSize: 14 }}>
                    {c.title} <span style={{ color: 'var(--sq-fg-muted)' }}>({statusLabel(c.status)})</span>
                  </div>
                  <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{c.goal ?? c.problem ?? '—'}</div>
                </div>
              ))}
            </div>
          </ContentPanel>
        </div>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Infusion pump records</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>Device</TableHead>
                <TableHead>Drug</TableHead>
                <TableHead>Rate ml/h</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {pumpRecords.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No infusion pump records.</TableCell>
                </TableRow>
              ) : null}
              {pumpRecords.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{patientLabel(row.patientId)}</TableCell>
                  <TableCell>{row.deviceId}</TableCell>
                  <TableCell>{row.drugName}</TableCell>
                  <TableCell>{row.rateMlPerHour ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'running' ? 'information' : 'neutral'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    {row.status === 'running' ? (
                      <Can anyOf="nursing:write:nursing">
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => void stopPump(row)}>
                          Stop pump
                        </Button>
                      </Can>
                    ) : null}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))', gap: 16 }}>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>NEWS / MEWS early warning</h2>
            <Can anyOf="nursing:write:nursing">
              <Stack gap={8}>
                <PatientPicker apiFetch={apiFetch} label="EWS patient" value={ewsPatient} onSelect={setEwsPatient} onClear={() => setEwsPatient(null)} />
                <Select label="EWS score type" value={ewsForm.scoreType} onChange={(e) => setEwsForm({ ...ewsForm, scoreType: e.target.value })}>
                  <option value="NEWS2">NEWS2</option>
                  <option value="MEWS">MEWS</option>
                </Select>
                <div style={{ display: 'flex', gap: 8 }}>
                  <Input label="EWS RR" type="number" value={ewsForm.respiratoryRate} onChange={(e) => setEwsForm({ ...ewsForm, respiratoryRate: e.target.value })} />
                  <Input label="EWS SpO2" type="number" value={ewsForm.oxygenSaturation} onChange={(e) => setEwsForm({ ...ewsForm, oxygenSaturation: e.target.value })} />
                </div>
                <div style={{ display: 'flex', gap: 8 }}>
                  <Input label="EWS systolic" type="number" value={ewsForm.systolic} onChange={(e) => setEwsForm({ ...ewsForm, systolic: e.target.value })} />
                  <Input label="EWS heart rate" type="number" value={ewsForm.heartRate} onChange={(e) => setEwsForm({ ...ewsForm, heartRate: e.target.value })} />
                  <Input label="EWS temperature" type="number" step="0.1" value={ewsForm.temperature} onChange={(e) => setEwsForm({ ...ewsForm, temperature: e.target.value })} />
                </div>
                <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                  <input type="checkbox" checked={ewsForm.supplementalOxygen} onChange={(e) => setEwsForm({ ...ewsForm, supplementalOxygen: e.target.checked })} />
                  Supplemental oxygen
                </label>
                <Button loading={busy} disabled={!ewsPatient} onClick={() => void recordEws()}>
                  Calculate EWS
                </Button>
              </Stack>
            </Can>
            <div style={{ display: 'grid', gap: 6, marginTop: 10 }}>
              {earlyWarnings.slice(0, 5).map((row) => (
                <div key={row.id} style={{ borderTop: '1px solid var(--sq-border)', paddingTop: 6, fontSize: 13 }}>
                  {patientLabel(row.patientId)} - {row.scoreType} {row.score}{' '}
                  <Badge variant={row.riskLevel === 'high' ? 'critical' : row.riskLevel === 'medium' ? 'warning' : 'success'} size="sm">
                    {statusLabel(row.riskLevel)}
                  </Badge>
                </div>
              ))}
            </div>
          </ContentPanel>

          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Sepsis / deterioration bundle</h2>
            <Can anyOf="nursing:write:nursing">
              <Stack gap={8}>
                <PatientPicker apiFetch={apiFetch} label="Bundle patient" value={bundlePatient} onSelect={setBundlePatient} onClear={() => setBundlePatient(null)} />
                <Select label="Bundle trigger" value={bundleForm.triggerType} onChange={(e) => setBundleForm({ ...bundleForm, triggerType: e.target.value })}>
                  <option value="sepsis">Sepsis</option>
                  <option value="deterioration">Deterioration</option>
                  <option value="rapid_response">Rapid response</option>
                </Select>
                <Input label="Bundle notes" value={bundleForm.notes} onChange={(e) => setBundleForm({ ...bundleForm, notes: e.target.value })} />
                <Button loading={busy} disabled={!bundlePatient} onClick={() => void createBundle()}>
                  Open bundle
                </Button>
              </Stack>
            </Can>
            <div style={{ display: 'grid', gap: 8, marginTop: 10 }}>
              {bundles.slice(0, 5).map((row) => (
                <div key={row.id} style={{ borderTop: '1px solid var(--sq-border)', paddingTop: 6 }}>
                  <div style={{ fontSize: 13 }}>
                    {patientLabel(row.patientId)} - {row.triggerType}{' '}
                    <Badge variant={row.status === 'completed' ? 'success' : 'warning'} size="sm">
                      {statusLabel(row.status)}
                    </Badge>
                  </div>
                  <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{row.checklist.join(' | ')}</div>
                  {row.status !== 'completed' ? (
                    <Can anyOf="nursing:write:nursing">
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void completeBundle(row)}>
                        Complete bundle
                      </Button>
                    </Can>
                  ) : null}
                </div>
              ))}
            </div>
          </ContentPanel>

          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Nursing workload</h2>
            {workload.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No admitted patients.</span> : null}
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>Meds</TableHead>
                  <TableHead>Care plans</TableHead>
                  <TableHead>EWS</TableHead>
                  <TableHead>Acuity</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {workload.slice(0, 8).map((row) => (
                  <TableRow key={row.patientId}>
                    <TableCell>{patientLabel(row.patientId)}</TableCell>
                    <TableCell>
                      {row.scheduledMeds} ({row.highAlertScheduled} high alert)
                    </TableCell>
                    <TableCell>{row.activeCarePlans}</TableCell>
                    <TableCell>{row.latestNewsScore ?? '-'}</TableCell>
                    <TableCell>
                      <Badge variant={row.acuityLevel === 'high' ? 'critical' : row.acuityLevel === 'medium' ? 'warning' : 'success'}>{statusLabel(row.acuityLevel)}</Badge>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        </div>
      </Stack>

      <Modal
        open={Boolean(bcmaTarget)}
        onClose={() => setBcmaTarget(null)}
        title="BCMA administration"
        description={bcmaTarget ? `${bcmaTarget.medicationName} ${bcmaTarget.dose ?? ''}` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setBcmaTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button variant="outline" loading={busy} onClick={() => void verifyBcma()}>
              Verify five rights
            </Button>
            <Button
              loading={busy}
              disabled={
                !bcmaPatientScan ||
                !bcmaDrugScan ||
                Boolean(bcmaTarget?.isPrn && !bcmaPrnReason.trim()) ||
                Boolean(bcmaTarget?.highAlert && !bcmaSecondChecker)
              }
              onClick={() => void administerBcma()}
            >
              Confirm BCMA administration
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label="BCMA patient wristband / QR" value={bcmaPatientScan} onChange={(e) => setBcmaPatientScan(e.target.value)} />
          <Input label="BCMA medicine barcode / QR" value={bcmaDrugScan} onChange={(e) => setBcmaDrugScan(e.target.value)} />
          <div style={{ display: 'flex', gap: 12 }}>
            <Input label="BCMA dose" value={bcmaDose} onChange={(e) => setBcmaDose(e.target.value)} />
            <Input label="BCMA route" value={bcmaRoute} onChange={(e) => setBcmaRoute(e.target.value)} />
          </div>
          <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
            <input type="checkbox" checked={bcmaRightTime} onChange={(e) => setBcmaRightTime(e.target.checked)} />
            Right time verified
          </label>
          <Input label="Smart pump device ID (optional)" value={bcmaPumpDevice} onChange={(e) => setBcmaPumpDevice(e.target.value)} />
          <Input label="Pump rate ml/h (optional)" type="number" value={bcmaPumpRate} onChange={(e) => setBcmaPumpRate(e.target.value)} />
          {bcmaTarget?.isPrn ? (
            <Input label="BCMA PRN reason (required)" value={bcmaPrnReason} onChange={(e) => setBcmaPrnReason(e.target.value)} />
          ) : null}
          {bcmaTarget?.highAlert ? (
            <StaffPicker
              apiFetch={apiFetch}
              label="BCMA second checker (required)"
              value={bcmaSecondChecker ? [bcmaSecondChecker] : []}
              onChange={(picked) => setBcmaSecondChecker(picked[0] ?? null)}
            />
          ) : null}
          {bcmaCheck ? (
            <div style={{ fontSize: 13 }}>
              <Badge variant={bcmaCheck.allRightsVerified ? 'success' : 'critical'}>
                {bcmaCheck.allRightsVerified ? 'All five rights verified' : bcmaCheck.messages.join(', ')}
              </Badge>
              <div style={{ color: 'var(--sq-fg-muted)', marginTop: 4 }}>
                Patient {bcmaCheck.rightPatient ? 'OK' : 'FAIL'} | Drug {bcmaCheck.rightDrug ? 'OK' : 'FAIL'} | Dose{' '}
                {bcmaCheck.rightDose ? 'OK' : 'FAIL'} | Route {bcmaCheck.rightRoute ? 'OK' : 'FAIL'} | Time {bcmaCheck.rightTime ? 'OK' : 'FAIL'}
              </div>
            </div>
          ) : null}
        </Stack>
      </Modal>

      <Modal
        open={Boolean(medTarget)}
        onClose={() => setMedTarget(null)}
        title={t('Administer medicine')}
        description={medTarget ? `${medTarget.medicationName} ${medTarget.dose ?? ''}` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setMedTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button
              loading={busy}
              disabled={
                !patientBarcode ||
                !drugBarcode ||
                Boolean(medTarget?.isPrn && !prnReason.trim()) ||
                Boolean(medTarget?.highAlert && !secondChecker)
              }
              onClick={() => void administer()}
            >
              {t('Confirm administration')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label="Scan patient wristband (MRN)" value={patientBarcode} onChange={(e) => setPatientBarcode(e.target.value)} />
          <Input label="Scan medicine barcode" value={drugBarcode} onChange={(e) => setDrugBarcode(e.target.value)} />
          {medTarget?.isPrn ? (
            <Input label="PRN reason (required)" value={prnReason} onChange={(e) => setPrnReason(e.target.value)} />
          ) : null}
          {medTarget?.highAlert ? (
            <StaffPicker
              apiFetch={apiFetch}
              label="Second checker (required)"
              value={secondChecker ? [secondChecker] : []}
              onChange={(picked) => setSecondChecker(picked[0] ?? null)}
            />
          ) : null}
          <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
            {medTarget ? patientLabel(medTarget.patientId) : ''} · patient MRN: {medTarget ? mrns[medTarget.patientId] || 'loading…' : ''} · medicine barcode:{' '}
            {medTarget?.drugCode ?? 'none on this order'}
          </span>
        </Stack>
      </Modal>

      <Modal
        open={Boolean(omitTarget)}
        onClose={() => setOmitTarget(null)}
        title={t('Omit dose')}
        description={omitTarget ? `${omitTarget.medicationName} · ${patientLabel(omitTarget.patientId)}` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setOmitTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!omitReason} onClick={() => void omit()}>
              {t('Omit')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label={t('Reason code')} value={omitCode} onChange={(e) => setOmitCode(e.target.value)}>
            {OMISSION_CODES.map((code) => (
              <option key={code} value={code}>
                {code.replace(/_/g, ' ').toLowerCase()}
              </option>
            ))}
          </Select>
          <Input label={t('Reason')} value={omitReason} onChange={(e) => setOmitReason(e.target.value)} />
        </Stack>
      </Modal>

      <Modal
        open={scheduleOpen}
        onClose={() => setScheduleOpen(false)}
        title="Schedule eMAR from prescription"
        footer={
          <>
            <Button variant="outline" onClick={() => setScheduleOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button
              loading={busy}
              disabled={!schedulePatient || !schedulePrescriptionId}
              onClick={() => void scheduleMar()}
            >
              Schedule eMAR
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <PatientPicker
            apiFetch={apiFetch}
            label="Patient for eMAR schedule"
            value={schedulePatient}
            onSelect={setSchedulePatient}
            onClear={() => setSchedulePatient(null)}
          />
          {loadingScheduleRx ? (
            <StatusIndicator tone="information" label="Loading active prescriptions..." />
          ) : null}
          {schedulePatient && !loadingScheduleRx && schedulePrescriptions.length === 0 ? (
            <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
              No active prescriptions found for this patient.
            </span>
          ) : null}
          {schedulePrescriptions.length > 0 ? (
            <Select
              label="Active prescription"
              value={schedulePrescriptionId}
              onChange={(e) => setSchedulePrescriptionId(e.target.value)}
            >
              <option value="">Select prescription</option>
              {schedulePrescriptions.map((rx) => (
                <option key={rx.id ?? rx.drugName} value={rx.id ?? ''}>
                  {rx.drugName} {rx.dose ?? ''} {rx.frequencyCode ?? rx.frequency ?? ''} ({statusLabel(rx.status)})
                </option>
              ))}
            </Select>
          ) : null}
          <Input
            label="Admission ID (optional)"
            value={scheduleAdmissionId}
            onChange={(e) => setScheduleAdmissionId(e.target.value)}
            placeholder="Auto-filled from an active admission"
          />
          <Stack direction="row" gap={12}>
            <Input
              label="Doses"
              type="number"
              min={1}
              value={scheduleDoses}
              onChange={(e) => setScheduleDoses(e.target.value)}
            />
            <Input
              label="First dose start (optional)"
              type="datetime-local"
              value={scheduleStartAt}
              onChange={(e) => setScheduleStartAt(e.target.value)}
            />
          </Stack>
        </Stack>
      </Modal>

      <Modal
        open={vitalsOpen}
        onClose={() => setVitalsOpen(false)}
        title={t('Record observations')}
        footer={
          <>
            <Button variant="outline" onClick={() => setVitalsOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!vitalsPatient} onClick={() => void recordVitals()}>
              {t('Save')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <PatientPicker
            apiFetch={apiFetch}
            label={t('Patient')}
            value={vitalsPatientOption}
            onSelect={(patient) => {
              setVitalsPatientOption(patient);
              setVitalsPatient(patient.id);
            }}
            onClear={() => {
              setVitalsPatientOption(null);
              setVitalsPatient('');
            }}
          />
          <div style={{ display: 'flex', gap: 12 }}>
            <Input label={t('Systolic')} type="number" value={vitalsForm.systolic} onChange={(e) => setVitalsForm({ ...vitalsForm, systolic: e.target.value })} />
            <Input label={t('Diastolic')} type="number" value={vitalsForm.diastolic} onChange={(e) => setVitalsForm({ ...vitalsForm, diastolic: e.target.value })} />
          </div>
          <div style={{ display: 'flex', gap: 12 }}>
            <Input label={t('Heart rate')} type="number" value={vitalsForm.heartRate} onChange={(e) => setVitalsForm({ ...vitalsForm, heartRate: e.target.value })} />
            <Input label={t('Temperature')} type="number" value={vitalsForm.temperature} onChange={(e) => setVitalsForm({ ...vitalsForm, temperature: e.target.value })} />
            <Input label={t('SpO2')} type="number" value={vitalsForm.oxygenSaturation} onChange={(e) => setVitalsForm({ ...vitalsForm, oxygenSaturation: e.target.value })} />
          </div>
        </Stack>
      </Modal>

      <Modal
        open={handoverOpen}
        onClose={() => setHandoverOpen(false)}
        title={t('New handover')}
        footer={
          <>
            <Button variant="outline" onClick={() => setHandoverOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void saveHandover()}>
              {t('Save')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label={t('Shift')} value={handoverForm.shift} onChange={(e) => setHandoverForm({ ...handoverForm, shift: e.target.value })}>
            <option value="morning">{t('Morning')}</option>
            <option value="evening">{t('Evening')}</option>
            <option value="night">{t('Night')}</option>
          </Select>
          <Input label={t('Situation')} value={handoverForm.situation} onChange={(e) => setHandoverForm({ ...handoverForm, situation: e.target.value })} />
          <Input label={t('Background')} value={handoverForm.background} onChange={(e) => setHandoverForm({ ...handoverForm, background: e.target.value })} />
          <Input label={t('Assessment')} value={handoverForm.assessment} onChange={(e) => setHandoverForm({ ...handoverForm, assessment: e.target.value })} />
          <Input label={t('Recommendation')} value={handoverForm.recommendation} onChange={(e) => setHandoverForm({ ...handoverForm, recommendation: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={assessmentOpen}
        onClose={() => setAssessmentOpen(false)}
        title={t('New assessment')}
        footer={
          <>
            <Button variant="outline" onClick={() => setAssessmentOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!assessmentForm.patientId} onClick={() => void saveAssessment()}>
              {t('Save')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <PatientPicker
            apiFetch={apiFetch}
            label={t('Patient')}
            value={assessmentPatient}
            onSelect={(patient) => {
              setAssessmentPatient(patient);
              setAssessmentForm({ ...assessmentForm, patientId: patient.id });
            }}
            onClear={() => {
              setAssessmentPatient(null);
              setAssessmentForm({ ...assessmentForm, patientId: '' });
            }}
          />
          <Input label={t('Type')} value={assessmentForm.assessmentType} onChange={(e) => setAssessmentForm({ ...assessmentForm, assessmentType: e.target.value })} />
          <Select label={t('Risk')} value={assessmentForm.riskLevel} onChange={(e) => setAssessmentForm({ ...assessmentForm, riskLevel: e.target.value })}>
            <option value="low">{t('Low')}</option>
            <option value="medium">{t('Medium')}</option>
            <option value="high">{t('High')}</option>
          </Select>
          <Input label={t('Findings')} value={assessmentForm.findings} onChange={(e) => setAssessmentForm({ ...assessmentForm, findings: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={planOpen}
        onClose={() => setPlanOpen(false)}
        title={t('New care plan')}
        footer={
          <>
            <Button variant="outline" onClick={() => setPlanOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!planForm.patientId || !planForm.title} onClick={() => void savePlan()}>
              {t('Save')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <PatientPicker
            apiFetch={apiFetch}
            label={t('Patient')}
            value={planPatient}
            onSelect={(patient) => {
              setPlanPatient(patient);
              setPlanForm({ ...planForm, patientId: patient.id });
            }}
            onClear={() => {
              setPlanPatient(null);
              setPlanForm({ ...planForm, patientId: '' });
            }}
          />
          <Input label={t('Title')} value={planForm.title} onChange={(e) => setPlanForm({ ...planForm, title: e.target.value })} />
          <Input label={t('Problem')} value={planForm.problem} onChange={(e) => setPlanForm({ ...planForm, problem: e.target.value })} />
          <Input label={t('Goal')} value={planForm.goal} onChange={(e) => setPlanForm({ ...planForm, goal: e.target.value })} />
          <Input label={t('Interventions')} value={planForm.interventions} onChange={(e) => setPlanForm({ ...planForm, interventions: e.target.value })} />
        </Stack>
      </Modal>
    </div>
  );
}
