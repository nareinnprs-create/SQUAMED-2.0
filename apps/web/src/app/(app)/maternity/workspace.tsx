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
import { MaternityDepthPanel } from './maternity-depth-panel';

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

interface AncRegistration {
  id: string;
  patientId: string;
  gravida: number;
  para: number;
  lmpDate: string | null;
  eddDate: string | null;
  riskFactors: string | null;
  highRisk: boolean;
  status: string;
}

interface AncVisit {
  id: string;
  visitDate: string | null;
  gestationalAgeWeeks: number | null;
  weightKg: number | null;
  bpSystolic: number | null;
  bpDiastolic: number | null;
  urineAlbumin: string | null;
  urineSugar: string | null;
  hemoglobin: number | null;
  fundalHeightCm: number | null;
  fetalHeartRate: number | null;
  riskFactors: string | null;
}

interface LabourAdmission {
  id: string;
  patientId: string;
  registrationId: string | null;
  admittedAt: string | null;
  gestationWeeks: number | null;
  cervicalDilationCm: number | null;
  station: string | null;
  status: string;
}

interface PartogramEntry {
  id: string;
  recordedAt: string | null;
  cervicalDilationCm: number | null;
  descentStation: string | null;
  effacementPercent: number | null;
  contractionsPer10Min: number | null;
  contractionDurationSec: number | null;
  fetalHeartRate: number | null;
  bpSystolic: number | null;
  bpDiastolic: number | null;
  pulse: number | null;
  temperature: number | null;
  urineOutputMl: number | null;
  amnioticFluid: string | null;
  oxytocinUnits: number | null;
}

interface DeliveryRecord {
  id: string;
  patientId: string;
  labourAdmissionId: string | null;
  deliveredAt: string | null;
  deliveryMode: string;
  outcome: string;
  bloodLossMl: number | null;
  apgar1: number | null;
  apgar5: number | null;
  complications: string | null;
}

interface NewbornRecord {
  id: string;
  deliveryRecordId: string;
  motherPatientId: string;
  sex: string | null;
  weightKg: number | null;
  apgar1: number | null;
  apgar5: number | null;
  feedingType: string | null;
  status: string;
  nicuAdmitted: boolean;
}

interface PostnatalRecord {
  id: string;
  patientId: string;
  careDate: string | null;
  bpSystolic: number | null;
  bpDiastolic: number | null;
  pulse: number | null;
  temperature: number | null;
  uterusInvolution: string | null;
  lochia: string | null;
  breastfeeding: string | null;
  complications: string | null;
}

interface MaternityDischarge {
  id: string;
  patientId: string;
  dischargedAt: string | null;
  dischargeType: string;
  followUpDate: string | null;
  admissionId: string | null;
}

interface NicuAdmission {
  id: string;
  newbornRecordId: string | null;
  patientId: string | null;
  motherPatientId: string | null;
  babyName: string | null;
  admittedAt: string | null;
  indication: string | null;
  birthWeightKg: number | null;
  currentWeightKg: number | null;
  bedLabel: string | null;
  status: string;
}

interface NicuVitals {
  id: string;
  recordedAt: string | null;
  temperature: number | null;
  heartRate: number | null;
  respiratoryRate: number | null;
  spo2: number | null;
  bpSystolic: number | null;
  bpDiastolic: number | null;
  weightKg: number | null;
}

interface NicuFeed {
  id: string;
  fedAt: string | null;
  feedType: string | null;
  route: string | null;
  volumeMl: number | null;
  tolerance: string | null;
}

interface NicuVentilation {
  id: string;
  recordedAt: string | null;
  mode: string;
  fio2Percent: number | null;
  peep: number | null;
  rate: number | null;
  status: string;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

const num = (v: string): number | undefined => (v.trim() === '' ? undefined : Number(v));
const formatStatus = (s: string | null | undefined) => (s ? s.replace(/_/g, ' ') : '-');

function statusTone(status: string): BadgeVariant {
  if (['active', 'stable', 'discharged', 'delivered'].includes(status)) return 'success';
  if (['in_labour', 'admitted', 'nicu'].includes(status)) return 'warning';
  if (status === 'stillbirth') return 'critical';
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

export function MaternityWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const auth = useOptionalAuth();
  const permissions = auth?.user?.permissions ?? [];
  const canReadPatients = permissions.length === 0 || permissions.includes('patient:read:patient');
  const canReadIpd = permissions.length === 0 || permissions.includes('ipd:read:admission');

  const [tab, setTab] = useState<'anc' | 'labour' | 'postnatal' | 'nicu' | 'depth'>('anc');
  const [registrations, setRegistrations] = useState<AncRegistration[]>([]);
  const [labours, setLabours] = useState<LabourAdmission[]>([]);
  const [deliveries, setDeliveries] = useState<DeliveryRecord[]>([]);
  const [newborns, setNewborns] = useState<NewbornRecord[]>([]);
  const [postnatal, setPostnatal] = useState<PostnatalRecord[]>([]);
  const [discharges, setDischarges] = useState<MaternityDischarge[]>([]);
  const [nicuAdmissions, setNicuAdmissions] = useState<NicuAdmission[]>([]);
  const [ipdAdmissions, setIpdAdmissions] = useState<Array<{ id: string; patientId: string; patientName?: string | null }>>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [modalError, setModalError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [regs, labs, dels, news, pnc, dcs, nicu, ipd] = await Promise.all([
        apiFetch<AncRegistration[]>('/maternity/anc-registrations').catch(() => [] as AncRegistration[]),
        apiFetch<LabourAdmission[]>('/maternity/labour-admissions').catch(() => [] as LabourAdmission[]),
        apiFetch<DeliveryRecord[]>('/maternity/deliveries').catch(() => [] as DeliveryRecord[]),
        apiFetch<NewbornRecord[]>('/maternity/newborns').catch(() => [] as NewbornRecord[]),
        apiFetch<PostnatalRecord[]>('/maternity/postnatal-care').catch(() => [] as PostnatalRecord[]),
        apiFetch<MaternityDischarge[]>('/maternity/discharges').catch(() => [] as MaternityDischarge[]),
        apiFetch<NicuAdmission[]>('/maternity/nicu-admissions').catch(() => [] as NicuAdmission[]),
        canReadIpd
          ? apiFetch<Array<{ id: string; patientId: string; patientName?: string | null }>>('/admissions?status=admitted').catch(() => [])
          : Promise.resolve([]),
      ]);
      setRegistrations(regs ?? []);
      setLabours(labs ?? []);
      setDeliveries(dels ?? []);
      setNewborns(news ?? []);
      setPostnatal(pnc ?? []);
      setDischarges(dcs ?? []);
      setNicuAdmissions(nicu ?? []);
      setIpdAdmissions(Array.isArray(ipd) ? ipd : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load maternity records');
    }
  }, [apiFetch, canReadIpd]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  useRealtimeRefresh(['maternity'], load);

  useEffect(() => {
    if (!canReadPatients) return;
    const ids = [
      ...registrations.map((r) => r.patientId),
      ...labours.map((l) => l.patientId),
      ...deliveries.map((d) => d.patientId),
      ...postnatal.map((p) => p.patientId),
      ...discharges.map((d) => d.patientId),
      ...nicuAdmissions.flatMap((n) => [n.patientId, n.motherPatientId]),
      ...newborns.map((n) => n.motherPatientId),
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
  }, [apiFetch, registrations, labours, deliveries, postnatal, discharges, nicuAdmissions, newborns, names, canReadPatients]);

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

  // --- ANC registration ------------------------------------------------------
  const [ancOpen, setAncOpen] = useState(false);
  const [ancPatient, setAncPatient] = useState<PatientSummary | null>(null);
  const [ancForm, setAncForm] = useState({
    gravida: '1',
    para: '0',
    abortions: '0',
    livingChildren: '0',
    lmpDate: '',
    eddDate: '',
    heightCm: '',
    bookingWeightKg: '',
    bloodGroup: '',
    riskFactors: '',
    notes: '',
  });

  function openAnc() {
    open(() => {
      setAncPatient(null);
      setAncForm({ gravida: '1', para: '0', abortions: '0', livingChildren: '0', lmpDate: '', eddDate: '', heightCm: '', bookingWeightKg: '', bloodGroup: '', riskFactors: '', notes: '' });
      setAncOpen(true);
    });
  }

  async function createAnc() {
    if (!ancPatient || !ancForm.gravida) return setModalError('Patient and gravida are required.');
    setBusy(true);
    setError(null);
    setModalError(null);
    try {
      await apiFetch('/maternity/anc-registrations', {
        method: 'POST',
        body: JSON.stringify({
          patientId: ancPatient.id,
          gravida: Number(ancForm.gravida),
          para: Number(ancForm.para) || 0,
          abortions: Number(ancForm.abortions) || 0,
          livingChildren: Number(ancForm.livingChildren) || 0,
          lmpDate: ancForm.lmpDate || undefined,
          eddDate: ancForm.eddDate || undefined,
          heightCm: num(ancForm.heightCm),
          bookingWeightKg: num(ancForm.bookingWeightKg),
          bloodGroup: ancForm.bloodGroup || undefined,
          riskFactors: ancForm.riskFactors || undefined,
          notes: ancForm.notes || undefined,
        }),
      });
      setAncOpen(false);
      setNotice('ANC registration saved');
      await load();
    } catch (e) {
      fail(e, 'Failed to save the ANC registration');
    } finally {
      setBusy(false);
    }
  }

  // --- ANC visits ------------------------------------------------------------
  const [visitsTarget, setVisitsTarget] = useState<AncRegistration | null>(null);
  const [visits, setVisits] = useState<AncVisit[]>([]);
  const [visitForm, setVisitForm] = useState({
    visitDate: '',
    gestationalAgeWeeks: '',
    weightKg: '',
    bpSystolic: '',
    bpDiastolic: '',
    urineAlbumin: '',
    urineSugar: '',
    hemoglobin: '',
    fundalHeightCm: '',
    fetalHeartRate: '',
    riskFactors: '',
    notes: '',
  });

  async function openVisits(reg: AncRegistration) {
    open(() => {
      setVisitsTarget(reg);
      setVisits([]);
      setVisitForm({ visitDate: '', gestationalAgeWeeks: '', weightKg: '', bpSystolic: '', bpDiastolic: '', urineAlbumin: '', urineSugar: '', hemoglobin: '', fundalHeightCm: '', fetalHeartRate: '', riskFactors: '', notes: '' });
    });
    try {
      setVisits((await apiFetch<AncVisit[]>(`/maternity/anc-registrations/${reg.id}/visits`)) ?? []);
    } catch {
      setVisits([]);
    }
  }

  async function addVisit() {
    if (!visitsTarget) return;
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/maternity/anc-registrations/${visitsTarget.id}/visits`, {
        method: 'POST',
        body: JSON.stringify({
          visitDate: visitForm.visitDate || undefined,
          gestationalAgeWeeks: num(visitForm.gestationalAgeWeeks),
          weightKg: num(visitForm.weightKg),
          bpSystolic: num(visitForm.bpSystolic),
          bpDiastolic: num(visitForm.bpDiastolic),
          urineAlbumin: visitForm.urineAlbumin || undefined,
          urineSugar: visitForm.urineSugar || undefined,
          hemoglobin: num(visitForm.hemoglobin),
          fundalHeightCm: num(visitForm.fundalHeightCm),
          fetalHeartRate: num(visitForm.fetalHeartRate),
          riskFactors: visitForm.riskFactors || undefined,
          notes: visitForm.notes || undefined,
        }),
      });
      setVisits((await apiFetch<AncVisit[]>(`/maternity/anc-registrations/${visitsTarget.id}/visits`)) ?? []);
      setVisitForm({ visitDate: '', gestationalAgeWeeks: '', weightKg: '', bpSystolic: '', bpDiastolic: '', urineAlbumin: '', urineSugar: '', hemoglobin: '', fundalHeightCm: '', fetalHeartRate: '', riskFactors: '', notes: '' });
      setNotice('ANC visit recorded');
      await load();
    } catch (e) {
      fail(e, 'Failed to record the ANC visit');
    } finally {
      setBusy(false);
    }
  }

  // --- Labour admission ------------------------------------------------------
  const [labourOpen, setLabourOpen] = useState(false);
  const [labourPatient, setLabourPatient] = useState<PatientSummary | null>(null);
  const [labourForm, setLabourForm] = useState({
    registrationId: '',
    gestationWeeks: '',
    cervicalDilationCm: '',
    effacementPercent: '',
    station: '',
    membraneStatus: '',
    contractionsPer10Min: '',
    fetalHeartRate: '',
    bpSystolic: '',
    bpDiastolic: '',
    riskFactors: '',
    notes: '',
  });

  function openLabour() {
    open(() => {
      setLabourPatient(null);
      setLabourForm({ registrationId: '', gestationWeeks: '', cervicalDilationCm: '', effacementPercent: '', station: '', membraneStatus: '', contractionsPer10Min: '', fetalHeartRate: '', bpSystolic: '', bpDiastolic: '', riskFactors: '', notes: '' });
      setLabourOpen(true);
    });
  }

  async function createLabour() {
    if (!labourForm.registrationId && !labourPatient) return setModalError('Choose an ANC registration or a patient.');
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch('/maternity/labour-admissions', {
        method: 'POST',
        body: JSON.stringify({
          registrationId: labourForm.registrationId || undefined,
          patientId: labourForm.registrationId ? undefined : labourPatient?.id,
          gestationWeeks: num(labourForm.gestationWeeks),
          cervicalDilationCm: num(labourForm.cervicalDilationCm),
          effacementPercent: num(labourForm.effacementPercent),
          station: labourForm.station || undefined,
          membraneStatus: labourForm.membraneStatus || undefined,
          contractionsPer10Min: num(labourForm.contractionsPer10Min),
          fetalHeartRate: num(labourForm.fetalHeartRate),
          bpSystolic: num(labourForm.bpSystolic),
          bpDiastolic: num(labourForm.bpDiastolic),
          riskFactors: labourForm.riskFactors || undefined,
          notes: labourForm.notes || undefined,
        }),
      });
      setLabourOpen(false);
      setNotice('Admitted to labour room');
      await load();
    } catch (e) {
      fail(e, 'Failed to admit to the labour room');
    } finally {
      setBusy(false);
    }
  }

  async function updateLabourStatus(labour: LabourAdmission, status: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/maternity/labour-admissions/${labour.id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) });
      setNotice(`Labour status set to ${formatStatus(status)}`);
      await load();
    } catch (e) {
      fail(e, 'Failed to update the labour status');
    } finally {
      setBusy(false);
    }
  }

  // --- Partogram -------------------------------------------------------------
  const [partoTarget, setPartoTarget] = useState<LabourAdmission | null>(null);
  const [partoEntries, setPartoEntries] = useState<PartogramEntry[]>([]);
  const [partoForm, setPartoForm] = useState({
    cervicalDilationCm: '',
    descentStation: '',
    effacementPercent: '',
    contractionsPer10Min: '',
    contractionDurationSec: '',
    fetalHeartRate: '',
    bpSystolic: '',
    bpDiastolic: '',
    pulse: '',
    temperature: '',
    urineOutputMl: '',
    amnioticFluid: '',
    oxytocinUnits: '',
  });

  async function openPartogram(labour: LabourAdmission) {
    open(() => {
      setPartoTarget(labour);
      setPartoEntries([]);
      setPartoForm({ cervicalDilationCm: '', descentStation: '', effacementPercent: '', contractionsPer10Min: '', contractionDurationSec: '', fetalHeartRate: '', bpSystolic: '', bpDiastolic: '', pulse: '', temperature: '', urineOutputMl: '', amnioticFluid: '', oxytocinUnits: '' });
    });
    try {
      setPartoEntries((await apiFetch<PartogramEntry[]>(`/maternity/labour-admissions/${labour.id}/partogram`)) ?? []);
    } catch {
      setPartoEntries([]);
    }
  }

  async function addPartogram() {
    if (!partoTarget) return;
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/maternity/labour-admissions/${partoTarget.id}/partogram`, {
        method: 'POST',
        body: JSON.stringify({
          cervicalDilationCm: num(partoForm.cervicalDilationCm),
          descentStation: partoForm.descentStation || undefined,
          effacementPercent: num(partoForm.effacementPercent),
          contractionsPer10Min: num(partoForm.contractionsPer10Min),
          contractionDurationSec: num(partoForm.contractionDurationSec),
          fetalHeartRate: num(partoForm.fetalHeartRate),
          bpSystolic: num(partoForm.bpSystolic),
          bpDiastolic: num(partoForm.bpDiastolic),
          pulse: num(partoForm.pulse),
          temperature: num(partoForm.temperature),
          urineOutputMl: num(partoForm.urineOutputMl),
          amnioticFluid: partoForm.amnioticFluid || undefined,
          oxytocinUnits: num(partoForm.oxytocinUnits),
        }),
      });
      setPartoEntries((await apiFetch<PartogramEntry[]>(`/maternity/labour-admissions/${partoTarget.id}/partogram`)) ?? []);
      setPartoForm({ cervicalDilationCm: '', descentStation: '', effacementPercent: '', contractionsPer10Min: '', contractionDurationSec: '', fetalHeartRate: '', bpSystolic: '', bpDiastolic: '', pulse: '', temperature: '', urineOutputMl: '', amnioticFluid: '', oxytocinUnits: '' });
      setNotice('Partogram entry recorded');
      await load();
    } catch (e) {
      fail(e, 'Failed to record the partogram entry');
    } finally {
      setBusy(false);
    }
  }

  // --- Delivery --------------------------------------------------------------
  const [deliveryTarget, setDeliveryTarget] = useState<LabourAdmission | null>(null);
  const [deliveryForm, setDeliveryForm] = useState({
    deliveryMode: 'normal',
    presentation: '',
    outcome: 'live_birth',
    bloodLossMl: '',
    episiotomy: false,
    perinealTear: '',
    complications: '',
    apgar1: '',
    apgar5: '',
    notes: '',
  });

  function openDelivery(labour: LabourAdmission) {
    open(() => {
      setDeliveryTarget(labour);
      setDeliveryForm({ deliveryMode: 'normal', presentation: '', outcome: 'live_birth', bloodLossMl: '', episiotomy: false, perinealTear: '', complications: '', apgar1: '', apgar5: '', notes: '' });
    });
  }

  async function createDelivery() {
    if (!deliveryTarget) return;
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/maternity/labour-admissions/${deliveryTarget.id}/delivery`, {
        method: 'POST',
        body: JSON.stringify({
          deliveryMode: deliveryForm.deliveryMode,
          presentation: deliveryForm.presentation || undefined,
          outcome: deliveryForm.outcome,
          bloodLossMl: num(deliveryForm.bloodLossMl),
          episiotomy: deliveryForm.episiotomy,
          perinealTear: deliveryForm.perinealTear || undefined,
          complications: deliveryForm.complications || undefined,
          apgar1: num(deliveryForm.apgar1),
          apgar5: num(deliveryForm.apgar5),
          notes: deliveryForm.notes || undefined,
        }),
      });
      setDeliveryTarget(null);
      setNotice('Delivery record saved');
      await load();
    } catch (e) {
      fail(e, 'Failed to save the delivery record');
    } finally {
      setBusy(false);
    }
  }

  // --- Newborn ---------------------------------------------------------------
  const [newbornTarget, setNewbornTarget] = useState<DeliveryRecord | null>(null);
  const [deliveryNewborns, setDeliveryNewborns] = useState<NewbornRecord[]>([]);
  const [newbornForm, setNewbornForm] = useState({
    sex: '',
    weightKg: '',
    lengthCm: '',
    headCircumferenceCm: '',
    apgar1: '',
    apgar5: '',
    apgar10: '',
    resuscitation: '',
    feedingType: 'breastfeeding',
    status: 'stable',
    nicuAdmitted: false,
    notes: '',
  });

  async function openNewborn(delivery: DeliveryRecord) {
    open(() => {
      setNewbornTarget(delivery);
      setDeliveryNewborns([]);
      setNewbornForm({ sex: '', weightKg: '', lengthCm: '', headCircumferenceCm: '', apgar1: '', apgar5: '', apgar10: '', resuscitation: '', feedingType: 'breastfeeding', status: 'stable', nicuAdmitted: false, notes: '' });
    });
    try {
      setDeliveryNewborns((await apiFetch<NewbornRecord[]>(`/maternity/deliveries/${delivery.id}/newborn`)) ?? []);
    } catch {
      setDeliveryNewborns([]);
    }
  }

  async function createNewborn() {
    if (!newbornTarget) return;
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/maternity/deliveries/${newbornTarget.id}/newborn`, {
        method: 'POST',
        body: JSON.stringify({
          sex: newbornForm.sex || undefined,
          weightKg: num(newbornForm.weightKg),
          lengthCm: num(newbornForm.lengthCm),
          headCircumferenceCm: num(newbornForm.headCircumferenceCm),
          apgar1: num(newbornForm.apgar1),
          apgar5: num(newbornForm.apgar5),
          apgar10: num(newbornForm.apgar10),
          resuscitation: newbornForm.resuscitation || undefined,
          feedingType: newbornForm.feedingType || undefined,
          status: newbornForm.status,
          nicuAdmitted: newbornForm.nicuAdmitted,
          notes: newbornForm.notes || undefined,
        }),
      });
      setDeliveryNewborns((await apiFetch<NewbornRecord[]>(`/maternity/deliveries/${newbornTarget.id}/newborn`)) ?? []);
      setNewbornForm({ sex: '', weightKg: '', lengthCm: '', headCircumferenceCm: '', apgar1: '', apgar5: '', apgar10: '', resuscitation: '', feedingType: 'breastfeeding', status: 'stable', nicuAdmitted: false, notes: '' });
      setNotice('Newborn record saved');
      await load();
    } catch (e) {
      fail(e, 'Failed to save the newborn record');
    } finally {
      setBusy(false);
    }
  }

  // --- Postnatal / discharge -------------------------------------------------
  const [postnatalOpen, setPostnatalOpen] = useState(false);
  const [postnatalPatient, setPostnatalPatient] = useState<PatientSummary | null>(null);
  const [postnatalDeliveryId, setPostnatalDeliveryId] = useState('');
  const [postnatalForm, setPostnatalForm] = useState({
    careDate: '',
    bpSystolic: '',
    bpDiastolic: '',
    pulse: '',
    temperature: '',
    uterusInvolution: '',
    lochia: '',
    perineum: '',
    breastfeeding: '',
    painScore: '',
    complications: '',
    notes: '',
  });

  function openPostnatal() {
    open(() => {
      setPostnatalPatient(null);
      setPostnatalDeliveryId('');
      setPostnatalForm({ careDate: '', bpSystolic: '', bpDiastolic: '', pulse: '', temperature: '', uterusInvolution: '', lochia: '', perineum: '', breastfeeding: '', painScore: '', complications: '', notes: '' });
      setPostnatalOpen(true);
    });
  }

  async function createPostnatal() {
    if (!postnatalDeliveryId && !postnatalPatient) return setModalError('Choose a delivery or a patient.');
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch('/maternity/postnatal-care', {
        method: 'POST',
        body: JSON.stringify({
          deliveryRecordId: postnatalDeliveryId || undefined,
          patientId: postnatalDeliveryId ? undefined : postnatalPatient?.id,
          careDate: postnatalForm.careDate || undefined,
          bpSystolic: num(postnatalForm.bpSystolic),
          bpDiastolic: num(postnatalForm.bpDiastolic),
          pulse: num(postnatalForm.pulse),
          temperature: num(postnatalForm.temperature),
          uterusInvolution: postnatalForm.uterusInvolution || undefined,
          lochia: postnatalForm.lochia || undefined,
          perineum: postnatalForm.perineum || undefined,
          breastfeeding: postnatalForm.breastfeeding || undefined,
          painScore: num(postnatalForm.painScore),
          complications: postnatalForm.complications || undefined,
          notes: postnatalForm.notes || undefined,
        }),
      });
      setPostnatalOpen(false);
      setNotice('Postnatal care recorded');
      await load();
    } catch (e) {
      fail(e, 'Failed to record postnatal care');
    } finally {
      setBusy(false);
    }
  }

  const [dischargeOpen, setDischargeOpen] = useState(false);
  const [dischargePatient, setDischargePatient] = useState<PatientSummary | null>(null);
  const [dischargeDeliveryId, setDischargeDeliveryId] = useState('');
  const [dischargeForm, setDischargeForm] = useState({
    admissionId: '',
    dischargeType: 'routine',
    motherCondition: '',
    babyCondition: '',
    followUpDate: '',
    followUpPlan: '',
    medications: '',
    notes: '',
  });

  function openDischarge() {
    open(() => {
      setDischargePatient(null);
      setDischargeDeliveryId('');
      setDischargeForm({ admissionId: '', dischargeType: 'routine', motherCondition: '', babyCondition: '', followUpDate: '', followUpPlan: '', medications: '', notes: '' });
      setDischargeOpen(true);
    });
  }

  async function createDischarge() {
    if (!dischargeDeliveryId && !dischargePatient) return setModalError('Choose a delivery or a patient.');
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch('/maternity/discharges', {
        method: 'POST',
        body: JSON.stringify({
          deliveryRecordId: dischargeDeliveryId || undefined,
          patientId: dischargeDeliveryId ? undefined : dischargePatient?.id,
          admissionId: dischargeForm.admissionId || undefined,
          dischargeType: dischargeForm.dischargeType,
          motherCondition: dischargeForm.motherCondition || undefined,
          babyCondition: dischargeForm.babyCondition || undefined,
          followUpDate: dischargeForm.followUpDate || undefined,
          followUpPlan: dischargeForm.followUpPlan || undefined,
          medications: dischargeForm.medications || undefined,
          notes: dischargeForm.notes || undefined,
        }),
      });
      setDischargeOpen(false);
      setNotice('Maternity discharge recorded');
      await load();
    } catch (e) {
      fail(e, 'Failed to record the discharge');
    } finally {
      setBusy(false);
    }
  }

  // --- NICU ------------------------------------------------------------------
  const [nicuOpen, setNicuOpen] = useState(false);
  const [nicuNewbornId, setNicuNewbornId] = useState('');
  const [nicuForm, setNicuForm] = useState({
    motherPatientId: '',
    babyName: '',
    indication: '',
    birthWeightKg: '',
    bedLabel: '',
    notes: '',
  });
  const [nicuMother, setNicuMother] = useState<PatientSummary | null>(null);

  function openNicu() {
    open(() => {
      setNicuNewbornId('');
      setNicuMother(null);
      setNicuForm({ motherPatientId: '', babyName: '', indication: '', birthWeightKg: '', bedLabel: '', notes: '' });
      setNicuOpen(true);
    });
  }

  async function createNicu() {
    if (!nicuNewbornId && !nicuMother && !nicuForm.babyName) return setModalError('Select a newborn or enter a mother/baby name.');
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch('/maternity/nicu-admissions', {
        method: 'POST',
        body: JSON.stringify({
          newbornRecordId: nicuNewbornId || undefined,
          motherPatientId: nicuNewbornId ? undefined : nicuMother?.id,
          babyName: nicuForm.babyName || undefined,
          indication: nicuForm.indication || undefined,
          birthWeightKg: num(nicuForm.birthWeightKg),
          bedLabel: nicuForm.bedLabel || undefined,
          notes: nicuForm.notes || undefined,
        }),
      });
      setNicuOpen(false);
      setNotice('NICU admission recorded');
      await load();
    } catch (e) {
      fail(e, 'Failed to admit to NICU');
    } finally {
      setBusy(false);
    }
  }

  const [nicuTarget, setNicuTarget] = useState<NicuAdmission | null>(null);
  const [nicuVitals, setNicuVitals] = useState<NicuVitals[]>([]);
  const [nicuFeeds, setNicuFeeds] = useState<NicuFeed[]>([]);
  const [nicuVents, setNicuVents] = useState<NicuVentilation[]>([]);
  const [nicuChartForm, setNicuChartForm] = useState({
    temperature: '',
    heartRate: '',
    respiratoryRate: '',
    spo2: '',
    bpSystolic: '',
    bpDiastolic: '',
    weightKg: '',
    feedType: 'breast_milk',
    route: 'oral',
    volumeMl: '',
    tolerance: '',
    mode: 'room_air',
    fio2Percent: '',
    peep: '',
    rate: '',
  });

  async function loadNicuChart(nicuId: string) {
    const [v, f, r] = await Promise.all([
      apiFetch<NicuVitals[]>(`/maternity/nicu-admissions/${nicuId}/vitals`).catch(() => [] as NicuVitals[]),
      apiFetch<NicuFeed[]>(`/maternity/nicu-admissions/${nicuId}/feeds`).catch(() => [] as NicuFeed[]),
      apiFetch<NicuVentilation[]>(`/maternity/nicu-admissions/${nicuId}/ventilation`).catch(() => [] as NicuVentilation[]),
    ]);
    setNicuVitals(v ?? []);
    setNicuFeeds(f ?? []);
    setNicuVents(r ?? []);
  }

  async function openNicuChart(admission: NicuAdmission) {
    open(() => {
      setNicuTarget(admission);
      setNicuVitals([]);
      setNicuFeeds([]);
      setNicuVents([]);
      setNicuChartForm({ temperature: '', heartRate: '', respiratoryRate: '', spo2: '', bpSystolic: '', bpDiastolic: '', weightKg: '', feedType: 'breast_milk', route: 'oral', volumeMl: '', tolerance: '', mode: 'room_air', fio2Percent: '', peep: '', rate: '' });
    });
    await loadNicuChart(admission.id);
  }

  async function addNicuVitals() {
    if (!nicuTarget) return;
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/maternity/nicu-admissions/${nicuTarget.id}/vitals`, {
        method: 'POST',
        body: JSON.stringify({
          temperature: num(nicuChartForm.temperature),
          heartRate: num(nicuChartForm.heartRate),
          respiratoryRate: num(nicuChartForm.respiratoryRate),
          spo2: num(nicuChartForm.spo2),
          bpSystolic: num(nicuChartForm.bpSystolic),
          bpDiastolic: num(nicuChartForm.bpDiastolic),
          weightKg: num(nicuChartForm.weightKg),
        }),
      });
      setNotice('NICU vitals recorded');
      await loadNicuChart(nicuTarget.id);
      await load();
    } catch (e) {
      fail(e, 'Failed to record NICU vitals');
    } finally {
      setBusy(false);
    }
  }

  async function addNicuFeed() {
    if (!nicuTarget) return;
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/maternity/nicu-admissions/${nicuTarget.id}/feeds`, {
        method: 'POST',
        body: JSON.stringify({
          feedType: nicuChartForm.feedType,
          route: nicuChartForm.route,
          volumeMl: num(nicuChartForm.volumeMl),
          tolerance: nicuChartForm.tolerance || undefined,
        }),
      });
      setNotice('NICU feed recorded');
      await loadNicuChart(nicuTarget.id);
    } catch (e) {
      fail(e, 'Failed to record NICU feed');
    } finally {
      setBusy(false);
    }
  }

  async function addNicuVentilation() {
    if (!nicuTarget) return;
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/maternity/nicu-admissions/${nicuTarget.id}/ventilation`, {
        method: 'POST',
        body: JSON.stringify({
          mode: nicuChartForm.mode,
          fio2Percent: num(nicuChartForm.fio2Percent),
          peep: num(nicuChartForm.peep),
          rate: num(nicuChartForm.rate),
        }),
      });
      setNotice('NICU ventilation recorded');
      await loadNicuChart(nicuTarget.id);
    } catch (e) {
      fail(e, 'Failed to record NICU ventilation');
    } finally {
      setBusy(false);
    }
  }

  async function dischargeNicu(admission: NicuAdmission) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/maternity/nicu-admissions/${admission.id}/status`, { method: 'PATCH', body: JSON.stringify({ status: 'discharged' }) });
      setNotice('Baby discharged from NICU');
      await load();
    } catch (e) {
      fail(e, 'Failed to discharge from NICU');
    } finally {
      setBusy(false);
    }
  }

  const patientName = (id: string | null | undefined) => (id ? names[id] ?? id.slice(0, 8) : '-');

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Maternity')}
        description={t('ANC, labour room, partogram, delivery, newborn, postnatal care, discharge and NICU.')}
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
            ['anc', 'ANC'],
            ['labour', 'Labour & Delivery'],
            ['postnatal', 'Postnatal & Discharge'],
            ['nicu', 'NICU'],
            ['depth', 'CTG, Stages & Flowsheets'],
          ] as const
        ).map(([key, label]) => (
          <Button key={key} variant={tab === key ? 'primary' : 'outline'} onClick={() => setTab(key)}>
            {label}
          </Button>
        ))}
      </div>

      {tab === 'anc' ? (
        <Stack gap={16}>
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>Antenatal registrations</h2>
              <Can anyOf="maternity:write:maternity">
                <Button onClick={openAnc}>{t('Register ANC')}</Button>
              </Can>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>Gravida / Para</TableHead>
                  <TableHead>LMP / EDD</TableHead>
                  <TableHead>{t('Risk')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead />
                </TableRow>
              </TableHeader>
              <TableBody>
                {registrations.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={6}>No ANC registrations.</TableCell>
                  </TableRow>
                ) : null}
                {registrations.map((reg) => (
                  <TableRow key={reg.id}>
                    <TableCell>{patientName(reg.patientId)}</TableCell>
                    <TableCell>
                      G{reg.gravida} P{reg.para}
                    </TableCell>
                    <TableCell>
                      {reg.lmpDate ?? '-'} / {reg.eddDate ?? '-'}
                    </TableCell>
                    <TableCell>
                      {reg.highRisk ? <Badge variant="warning">high risk</Badge> : 'low'} {reg.riskFactors ? `- ${reg.riskFactors}` : ''}
                    </TableCell>
                    <TableCell>
                      <Badge variant={statusTone(reg.status)}>{formatStatus(reg.status)}</Badge>
                    </TableCell>
                    <TableCell>
                      <Button size="sm" variant="outline" onClick={() => void openVisits(reg)}>
                        Visits
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'labour' ? (
        <Stack gap={16}>
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>Labour room</h2>
              <Can anyOf="maternity:write:maternity">
                <Button onClick={openLabour}>{t('Admit to labour room')}</Button>
              </Can>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Admitted')}</TableHead>
                  <TableHead>GA (weeks)</TableHead>
                  <TableHead>Dilatation / station</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead />
                </TableRow>
              </TableHeader>
              <TableBody>
                {labours.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={6}>No labour admissions.</TableCell>
                  </TableRow>
                ) : null}
                {labours.map((labour) => (
                  <TableRow key={labour.id}>
                    <TableCell>{patientName(labour.patientId)}</TableCell>
                    <TableCell>{labour.admittedAt ? new Date(labour.admittedAt).toLocaleString() : '-'}</TableCell>
                    <TableCell>{labour.gestationWeeks ?? '-'}</TableCell>
                    <TableCell>
                      {labour.cervicalDilationCm ?? '-'} cm / {labour.station ?? '-'}
                    </TableCell>
                    <TableCell>
                      <Badge variant={statusTone(labour.status)}>{formatStatus(labour.status)}</Badge>
                    </TableCell>
                    <TableCell>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        <Button size="sm" variant="outline" onClick={() => void openPartogram(labour)}>
                          {t('Partogram')}
                        </Button>
                        <Can anyOf="maternity:write:maternity">
                          {labour.status !== 'delivered' && labour.status !== 'discharged' ? (
                            <Button size="sm" onClick={() => openDelivery(labour)}>
                              {t('Delivery')}
                            </Button>
                          ) : null}
                          {labour.status === 'admitted' ? (
                            <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateLabourStatus(labour, 'in_labour')}>
                              In labour
                            </Button>
                          ) : null}
                          {labour.status !== 'discharged' ? (
                            <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateLabourStatus(labour, 'discharged')}>
                              {t('Discharge')}
                            </Button>
                          ) : null}
                        </Can>
                      </div>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>

          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Deliveries & newborns</h2>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Delivered')}</TableHead>
                  <TableHead>{t('Mode')}</TableHead>
                  <TableHead>{t('Outcome')}</TableHead>
                  <TableHead>Blood loss</TableHead>
                  <TableHead>APGAR</TableHead>
                  <TableHead />
                </TableRow>
              </TableHeader>
              <TableBody>
                {deliveries.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={7}>No deliveries recorded.</TableCell>
                  </TableRow>
                ) : null}
                {deliveries.map((delivery) => (
                  <TableRow key={delivery.id}>
                    <TableCell>{patientName(delivery.patientId)}</TableCell>
                    <TableCell>{delivery.deliveredAt ? new Date(delivery.deliveredAt).toLocaleString() : '-'}</TableCell>
                    <TableCell>{formatStatus(delivery.deliveryMode)}</TableCell>
                    <TableCell>
                      <Badge variant={delivery.outcome === 'live_birth' ? 'success' : 'critical'}>{formatStatus(delivery.outcome)}</Badge>
                    </TableCell>
                    <TableCell>{delivery.bloodLossMl != null ? `${delivery.bloodLossMl} ml` : '-'}</TableCell>
                    <TableCell>
                      {delivery.apgar1 ?? '-'} / {delivery.apgar5 ?? '-'}
                    </TableCell>
                    <TableCell>
                      <Button size="sm" variant="outline" onClick={() => void openNewborn(delivery)}>
                        Newborn
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'postnatal' ? (
        <Stack gap={16}>
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>Postnatal care</h2>
              <Can anyOf="maternity:write:maternity">
                <Button onClick={openPostnatal}>{t('Record postnatal care')}</Button>
              </Can>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Date')}</TableHead>
                  <TableHead>{t('BP')}</TableHead>
                  <TableHead>Pulse / Temp</TableHead>
                  <TableHead>Uterus / lochia</TableHead>
                  <TableHead>{t('Breastfeeding')}</TableHead>
                  <TableHead>{t('Complications')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {postnatal.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={7}>No postnatal care entries.</TableCell>
                  </TableRow>
                ) : null}
                {postnatal.map((care) => (
                  <TableRow key={care.id}>
                    <TableCell>{patientName(care.patientId)}</TableCell>
                    <TableCell>{care.careDate ?? '-'}</TableCell>
                    <TableCell>
                      {care.bpSystolic ?? '-'}/{care.bpDiastolic ?? '-'}
                    </TableCell>
                    <TableCell>
                      {care.pulse ?? '-'} / {care.temperature ?? '-'}
                    </TableCell>
                    <TableCell>
                      {care.uterusInvolution ?? '-'} / {care.lochia ?? '-'}
                    </TableCell>
                    <TableCell>{care.breastfeeding ?? '-'}</TableCell>
                    <TableCell>{care.complications ?? '-'}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>

          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>Discharges</h2>
              <Can anyOf="maternity:write:maternity">
                <Button onClick={openDischarge}>Record discharge</Button>
              </Can>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>Discharged</TableHead>
                  <TableHead>{t('Type')}</TableHead>
                  <TableHead>{t('Follow-up')}</TableHead>
                  <TableHead>Admission link</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {discharges.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={5}>No maternity discharges.</TableCell>
                  </TableRow>
                ) : null}
                {discharges.map((dc) => (
                  <TableRow key={dc.id}>
                    <TableCell>{patientName(dc.patientId)}</TableCell>
                    <TableCell>{dc.dischargedAt ? new Date(dc.dischargedAt).toLocaleString() : '-'}</TableCell>
                    <TableCell>{formatStatus(dc.dischargeType)}</TableCell>
                    <TableCell>{dc.followUpDate ?? '-'}</TableCell>
                    <TableCell>{dc.admissionId ? dc.admissionId.slice(0, 8) : '-'}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'nicu' ? (
        <Stack gap={16}>
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>NICU admissions</h2>
              <Can anyOf="maternity:write:maternity">
                <Button onClick={openNicu}>{t('Admit to NICU')}</Button>
              </Can>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Baby / mother</TableHead>
                  <TableHead>{t('Admitted')}</TableHead>
                  <TableHead>{t('Indication')}</TableHead>
                  <TableHead>Weight (birth / current)</TableHead>
                  <TableHead>{t('Bed')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead />
                </TableRow>
              </TableHeader>
              <TableBody>
                {nicuAdmissions.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={7}>No NICU admissions.</TableCell>
                  </TableRow>
                ) : null}
                {nicuAdmissions.map((admission) => (
                  <TableRow key={admission.id}>
                    <TableCell>
                      {admission.babyName ?? patientName(admission.patientId)} {admission.motherPatientId ? `(mother ${patientName(admission.motherPatientId)})` : ''}
                    </TableCell>
                    <TableCell>{admission.admittedAt ? new Date(admission.admittedAt).toLocaleString() : '-'}</TableCell>
                    <TableCell>{admission.indication ?? '-'}</TableCell>
                    <TableCell>
                      {admission.birthWeightKg ?? '-'} / {admission.currentWeightKg ?? '-'} kg
                    </TableCell>
                    <TableCell>{admission.bedLabel ?? '-'}</TableCell>
                    <TableCell>
                      <Badge variant={statusTone(admission.status)}>{formatStatus(admission.status)}</Badge>
                    </TableCell>
                    <TableCell>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        <Button size="sm" variant="outline" onClick={() => void openNicuChart(admission)}>
                          {t('Chart')}
                        </Button>
                        <Can anyOf="maternity:write:maternity">
                          {admission.status === 'admitted' ? (
                            <Button size="sm" variant="outline" disabled={busy} onClick={() => void dischargeNicu(admission)}>
                              {t('Discharge')}
                            </Button>
                          ) : null}
                        </Can>
                      </div>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'depth' ? <MaternityDepthPanel apiFetch={apiFetch} /> : null}

      {/* --- ANC registration modal ------------------------------------------- */}
      <Modal
        open={ancOpen}
        onClose={() => setAncOpen(false)}
        title={t('Register ANC')}
        footer={
          <>
            <Button variant="outline" onClick={() => setAncOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!ancPatient || !ancForm.gravida} onClick={() => void createAnc()}>
              Save registration
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <PatientPicker apiFetch={apiFetch} selected={ancPatient} onSelect={setAncPatient} />
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
            <Input label="Gravida" type="number" value={ancForm.gravida} onChange={(e) => setAncForm({ ...ancForm, gravida: e.target.value })} />
            <Input label="Para" type="number" value={ancForm.para} onChange={(e) => setAncForm({ ...ancForm, para: e.target.value })} />
            <Input label="Abortions" type="number" value={ancForm.abortions} onChange={(e) => setAncForm({ ...ancForm, abortions: e.target.value })} />
            <Input label="Living children" type="number" value={ancForm.livingChildren} onChange={(e) => setAncForm({ ...ancForm, livingChildren: e.target.value })} />
            <Input label="LMP date" type="date" value={ancForm.lmpDate} onChange={(e) => setAncForm({ ...ancForm, lmpDate: e.target.value })} />
            <Input label="EDD date" type="date" value={ancForm.eddDate} onChange={(e) => setAncForm({ ...ancForm, eddDate: e.target.value })} />
            <Input label={t('Height (cm)')} type="number" value={ancForm.heightCm} onChange={(e) => setAncForm({ ...ancForm, heightCm: e.target.value })} />
            <Input label="Booking weight (kg)" type="number" value={ancForm.bookingWeightKg} onChange={(e) => setAncForm({ ...ancForm, bookingWeightKg: e.target.value })} />
            <Input label={t('Blood group')} value={ancForm.bloodGroup} onChange={(e) => setAncForm({ ...ancForm, bloodGroup: e.target.value })} />
            <Input label={t('Risk factors')} value={ancForm.riskFactors} onChange={(e) => setAncForm({ ...ancForm, riskFactors: e.target.value })} />
          </div>
          <Input label={t('Notes')} value={ancForm.notes} onChange={(e) => setAncForm({ ...ancForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      {/* --- ANC visits modal -------------------------------------------------- */}
      <Modal
        open={Boolean(visitsTarget)}
        onClose={() => setVisitsTarget(null)}
        title="ANC visits"
        description={visitsTarget ? `${patientName(visitsTarget.patientId)} - G${visitsTarget.gravida} P${visitsTarget.para}` : undefined}
        footer={
          <Button variant="outline" onClick={() => setVisitsTarget(null)}>
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={14}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Date')}</TableHead>
                <TableHead>GA</TableHead>
                <TableHead>{t('BP')}</TableHead>
                <TableHead>{t('Weight')}</TableHead>
                <TableHead>Urine</TableHead>
                <TableHead>Hb / FHR</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {visits.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No visits recorded.</TableCell>
                </TableRow>
              ) : null}
              {visits.map((visit) => (
                <TableRow key={visit.id}>
                  <TableCell>{visit.visitDate ?? '-'}</TableCell>
                  <TableCell>{visit.gestationalAgeWeeks ?? '-'} w</TableCell>
                  <TableCell>
                    {visit.bpSystolic ?? '-'}/{visit.bpDiastolic ?? '-'}
                  </TableCell>
                  <TableCell>{visit.weightKg ?? '-'} kg</TableCell>
                  <TableCell>
                    {visit.urineAlbumin ?? '-'} / {visit.urineSugar ?? '-'}
                  </TableCell>
                  <TableCell>
                    {visit.hemoglobin ?? '-'} / {visit.fetalHeartRate ?? '-'}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="maternity:write:maternity">
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
              <Input label="Visit date" type="date" value={visitForm.visitDate} onChange={(e) => setVisitForm({ ...visitForm, visitDate: e.target.value })} />
              <Input label="Gestational age (weeks)" type="number" value={visitForm.gestationalAgeWeeks} onChange={(e) => setVisitForm({ ...visitForm, gestationalAgeWeeks: e.target.value })} />
              <Input label={t('Weight (kg)')} type="number" value={visitForm.weightKg} onChange={(e) => setVisitForm({ ...visitForm, weightKg: e.target.value })} />
              <Input label={t('BP systolic')} type="number" value={visitForm.bpSystolic} onChange={(e) => setVisitForm({ ...visitForm, bpSystolic: e.target.value })} />
              <Input label={t('BP diastolic')} type="number" value={visitForm.bpDiastolic} onChange={(e) => setVisitForm({ ...visitForm, bpDiastolic: e.target.value })} />
              <Input label="Urine albumin" value={visitForm.urineAlbumin} onChange={(e) => setVisitForm({ ...visitForm, urineAlbumin: e.target.value })} />
              <Input label="Urine sugar" value={visitForm.urineSugar} onChange={(e) => setVisitForm({ ...visitForm, urineSugar: e.target.value })} />
              <Input label="Hemoglobin (g/dL)" type="number" value={visitForm.hemoglobin} onChange={(e) => setVisitForm({ ...visitForm, hemoglobin: e.target.value })} />
              <Input label="Fundal height (cm)" type="number" value={visitForm.fundalHeightCm} onChange={(e) => setVisitForm({ ...visitForm, fundalHeightCm: e.target.value })} />
              <Input label={t('Fetal heart rate')} type="number" value={visitForm.fetalHeartRate} onChange={(e) => setVisitForm({ ...visitForm, fetalHeartRate: e.target.value })} />
              <Input label={t('Risk factors')} value={visitForm.riskFactors} onChange={(e) => setVisitForm({ ...visitForm, riskFactors: e.target.value })} />
              <Input label={t('Notes')} value={visitForm.notes} onChange={(e) => setVisitForm({ ...visitForm, notes: e.target.value })} />
            </div>
            <Button loading={busy} onClick={() => void addVisit()}>
              Record visit
            </Button>
          </Can>
        </Stack>
      </Modal>

      {/* --- Labour admission modal ------------------------------------------- */}
      <Modal
        open={labourOpen}
        onClose={() => setLabourOpen(false)}
        title={t('Admit to labour room')}
        footer={
          <>
            <Button variant="outline" onClick={() => setLabourOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void createLabour()}>
              {t('Admit')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Select label="ANC registration" value={labourForm.registrationId} onChange={(e) => setLabourForm({ ...labourForm, registrationId: e.target.value })}>
            <option value="">Walk-in / select patient below</option>
            {registrations.map((reg) => (
              <option key={reg.id} value={reg.id}>
                {patientName(reg.patientId)} - G{reg.gravida} P{reg.para}
              </option>
            ))}
          </Select>
          {!labourForm.registrationId ? <PatientPicker apiFetch={apiFetch} selected={labourPatient} onSelect={setLabourPatient} /> : null}
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
            <Input label="Gestation (weeks)" type="number" value={labourForm.gestationWeeks} onChange={(e) => setLabourForm({ ...labourForm, gestationWeeks: e.target.value })} />
            <Input label="Cervical dilatation (cm)" type="number" value={labourForm.cervicalDilationCm} onChange={(e) => setLabourForm({ ...labourForm, cervicalDilationCm: e.target.value })} />
            <Input label={t('Effacement (%)')} type="number" value={labourForm.effacementPercent} onChange={(e) => setLabourForm({ ...labourForm, effacementPercent: e.target.value })} />
            <Input label="Station" value={labourForm.station} onChange={(e) => setLabourForm({ ...labourForm, station: e.target.value })} />
            <Input label="Membrane status" value={labourForm.membraneStatus} onChange={(e) => setLabourForm({ ...labourForm, membraneStatus: e.target.value })} />
            <Input label="Contractions / 10 min" type="number" value={labourForm.contractionsPer10Min} onChange={(e) => setLabourForm({ ...labourForm, contractionsPer10Min: e.target.value })} />
            <Input label={t('Fetal heart rate')} type="number" value={labourForm.fetalHeartRate} onChange={(e) => setLabourForm({ ...labourForm, fetalHeartRate: e.target.value })} />
            <Input label={t('BP systolic')} type="number" value={labourForm.bpSystolic} onChange={(e) => setLabourForm({ ...labourForm, bpSystolic: e.target.value })} />
            <Input label={t('BP diastolic')} type="number" value={labourForm.bpDiastolic} onChange={(e) => setLabourForm({ ...labourForm, bpDiastolic: e.target.value })} />
            <Input label={t('Risk factors')} value={labourForm.riskFactors} onChange={(e) => setLabourForm({ ...labourForm, riskFactors: e.target.value })} />
          </div>
          <Input label={t('Notes')} value={labourForm.notes} onChange={(e) => setLabourForm({ ...labourForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      {/* --- Partogram modal --------------------------------------------------- */}
      <Modal
        open={Boolean(partoTarget)}
        onClose={() => setPartoTarget(null)}
        title={t('Partogram')}
        description={partoTarget ? patientName(partoTarget.patientId) : undefined}
        footer={
          <Button variant="outline" onClick={() => setPartoTarget(null)}>
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={14}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Time')}</TableHead>
                <TableHead>Dilatation</TableHead>
                <TableHead>Descent</TableHead>
                <TableHead>Contractions</TableHead>
                <TableHead>FHR</TableHead>
                <TableHead>BP / pulse</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {partoEntries.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No partogram entries.</TableCell>
                </TableRow>
              ) : null}
              {partoEntries.map((entry) => (
                <TableRow key={entry.id}>
                  <TableCell>{entry.recordedAt ? new Date(entry.recordedAt).toLocaleTimeString() : '-'}</TableCell>
                  <TableCell>{entry.cervicalDilationCm ?? '-'} cm</TableCell>
                  <TableCell>{entry.descentStation ?? '-'}</TableCell>
                  <TableCell>
                    {entry.contractionsPer10Min ?? '-'} / 10 min {entry.contractionDurationSec ? `(${entry.contractionDurationSec}s)` : ''}
                  </TableCell>
                  <TableCell>{entry.fetalHeartRate ?? '-'}</TableCell>
                  <TableCell>
                    {entry.bpSystolic ?? '-'}/{entry.bpDiastolic ?? '-'} / {entry.pulse ?? '-'}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="maternity:write:maternity">
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
              <Input label="Cervical dilatation (cm)" type="number" value={partoForm.cervicalDilationCm} onChange={(e) => setPartoForm({ ...partoForm, cervicalDilationCm: e.target.value })} />
              <Input label="Descent station" value={partoForm.descentStation} onChange={(e) => setPartoForm({ ...partoForm, descentStation: e.target.value })} />
              <Input label={t('Effacement (%)')} type="number" value={partoForm.effacementPercent} onChange={(e) => setPartoForm({ ...partoForm, effacementPercent: e.target.value })} />
              <Input label="Contractions / 10 min" type="number" value={partoForm.contractionsPer10Min} onChange={(e) => setPartoForm({ ...partoForm, contractionsPer10Min: e.target.value })} />
              <Input label="Contraction duration (sec)" type="number" value={partoForm.contractionDurationSec} onChange={(e) => setPartoForm({ ...partoForm, contractionDurationSec: e.target.value })} />
              <Input label={t('Fetal heart rate')} type="number" value={partoForm.fetalHeartRate} onChange={(e) => setPartoForm({ ...partoForm, fetalHeartRate: e.target.value })} />
              <Input label={t('BP systolic')} type="number" value={partoForm.bpSystolic} onChange={(e) => setPartoForm({ ...partoForm, bpSystolic: e.target.value })} />
              <Input label={t('BP diastolic')} type="number" value={partoForm.bpDiastolic} onChange={(e) => setPartoForm({ ...partoForm, bpDiastolic: e.target.value })} />
              <Input label={t('Pulse')} type="number" value={partoForm.pulse} onChange={(e) => setPartoForm({ ...partoForm, pulse: e.target.value })} />
              <Input label={t('Temperature')} type="number" value={partoForm.temperature} onChange={(e) => setPartoForm({ ...partoForm, temperature: e.target.value })} />
              <Input label="Urine output (ml)" type="number" value={partoForm.urineOutputMl} onChange={(e) => setPartoForm({ ...partoForm, urineOutputMl: e.target.value })} />
              <Input label="Amniotic fluid" value={partoForm.amnioticFluid} onChange={(e) => setPartoForm({ ...partoForm, amnioticFluid: e.target.value })} />
              <Input label="Oxytocin (units)" type="number" value={partoForm.oxytocinUnits} onChange={(e) => setPartoForm({ ...partoForm, oxytocinUnits: e.target.value })} />
            </div>
            <Button loading={busy} onClick={() => void addPartogram()}>
              Record partogram entry
            </Button>
          </Can>
        </Stack>
      </Modal>

      {/* --- Delivery modal ---------------------------------------------------- */}
      <Modal
        open={Boolean(deliveryTarget)}
        onClose={() => setDeliveryTarget(null)}
        title="Delivery record"
        description={deliveryTarget ? patientName(deliveryTarget.patientId) : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setDeliveryTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void createDelivery()}>
              Save delivery
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
            <Select label="Delivery mode" value={deliveryForm.deliveryMode} onChange={(e) => setDeliveryForm({ ...deliveryForm, deliveryMode: e.target.value })}>
              <option value="normal">Normal vaginal</option>
              <option value="assisted">Assisted vaginal</option>
              <option value="cesarean">Caesarean</option>
            </Select>
            <Select label={t('Outcome')} value={deliveryForm.outcome} onChange={(e) => setDeliveryForm({ ...deliveryForm, outcome: e.target.value })}>
              <option value="live_birth">Live birth</option>
              <option value="stillbirth">Stillbirth</option>
            </Select>
            <Input label="Presentation" value={deliveryForm.presentation} onChange={(e) => setDeliveryForm({ ...deliveryForm, presentation: e.target.value })} />
            <Input label="Blood loss (ml)" type="number" value={deliveryForm.bloodLossMl} onChange={(e) => setDeliveryForm({ ...deliveryForm, bloodLossMl: e.target.value })} />
            <Input label="Perineal tear" value={deliveryForm.perinealTear} onChange={(e) => setDeliveryForm({ ...deliveryForm, perinealTear: e.target.value })} />
            <Input label="APGAR 1 min" type="number" value={deliveryForm.apgar1} onChange={(e) => setDeliveryForm({ ...deliveryForm, apgar1: e.target.value })} />
            <Input label="APGAR 5 min" type="number" value={deliveryForm.apgar5} onChange={(e) => setDeliveryForm({ ...deliveryForm, apgar5: e.target.value })} />
          </div>
          <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
            <input type="checkbox" checked={deliveryForm.episiotomy} onChange={(e) => setDeliveryForm({ ...deliveryForm, episiotomy: e.target.checked })} />
            Episiotomy
          </label>
          <Input label={t('Complications')} value={deliveryForm.complications} onChange={(e) => setDeliveryForm({ ...deliveryForm, complications: e.target.value })} />
          <Input label={t('Notes')} value={deliveryForm.notes} onChange={(e) => setDeliveryForm({ ...deliveryForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      {/* --- Newborn modal ----------------------------------------------------- */}
      <Modal
        open={Boolean(newbornTarget)}
        onClose={() => setNewbornTarget(null)}
        title={t('Newborn record')}
        description={newbornTarget ? patientName(newbornTarget.patientId) : undefined}
        footer={
          <Button variant="outline" onClick={() => setNewbornTarget(null)}>
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={14}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Sex')}</TableHead>
                <TableHead>{t('Weight')}</TableHead>
                <TableHead>APGAR</TableHead>
                <TableHead>{t('Feeding')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {deliveryNewborns.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No newborn recorded.</TableCell>
                </TableRow>
              ) : null}
              {deliveryNewborns.map((baby) => (
                <TableRow key={baby.id}>
                  <TableCell>{baby.sex ?? '-'}</TableCell>
                  <TableCell>{baby.weightKg ?? '-'} kg</TableCell>
                  <TableCell>
                    {baby.apgar1 ?? '-'} / {baby.apgar5 ?? '-'}
                  </TableCell>
                  <TableCell>{formatStatus(baby.feedingType)}</TableCell>
                  <TableCell>
                    <Badge variant={statusTone(baby.status)}>{formatStatus(baby.status)}</Badge>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="maternity:write:maternity">
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
              <Select label={t('Sex')} value={newbornForm.sex} onChange={(e) => setNewbornForm({ ...newbornForm, sex: e.target.value })}>
                <option value="">Select</option>
                <option value="male">Male</option>
                <option value="female">Female</option>
                <option value="other">{t('Other')}</option>
              </Select>
              <Input label={t('Weight (kg)')} type="number" value={newbornForm.weightKg} onChange={(e) => setNewbornForm({ ...newbornForm, weightKg: e.target.value })} />
              <Input label="Length (cm)" type="number" value={newbornForm.lengthCm} onChange={(e) => setNewbornForm({ ...newbornForm, lengthCm: e.target.value })} />
              <Input label={t('Head circumference (cm)')} type="number" value={newbornForm.headCircumferenceCm} onChange={(e) => setNewbornForm({ ...newbornForm, headCircumferenceCm: e.target.value })} />
              <Input label="APGAR 1 min" type="number" value={newbornForm.apgar1} onChange={(e) => setNewbornForm({ ...newbornForm, apgar1: e.target.value })} />
              <Input label="APGAR 5 min" type="number" value={newbornForm.apgar5} onChange={(e) => setNewbornForm({ ...newbornForm, apgar5: e.target.value })} />
              <Input label="APGAR 10 min" type="number" value={newbornForm.apgar10} onChange={(e) => setNewbornForm({ ...newbornForm, apgar10: e.target.value })} />
              <Input label="Resuscitation" value={newbornForm.resuscitation} onChange={(e) => setNewbornForm({ ...newbornForm, resuscitation: e.target.value })} />
              <Select label={t('Feeding')} value={newbornForm.feedingType} onChange={(e) => setNewbornForm({ ...newbornForm, feedingType: e.target.value })}>
                <option value="breastfeeding">{t('Breastfeeding')}</option>
                <option value="formula">{t('Formula')}</option>
                <option value="mixed">Mixed</option>
              </Select>
              <Select label={t('Status')} value={newbornForm.status} onChange={(e) => setNewbornForm({ ...newbornForm, status: e.target.value })}>
                <option value="stable">Stable</option>
                <option value="nicu">NICU</option>
                <option value="observation">{t('Observation')}</option>
              </Select>
            </div>
            <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
              <input type="checkbox" checked={newbornForm.nicuAdmitted} onChange={(e) => setNewbornForm({ ...newbornForm, nicuAdmitted: e.target.checked })} />
              {t('Admit to NICU')}
            </label>
            <Input label={t('Notes')} value={newbornForm.notes} onChange={(e) => setNewbornForm({ ...newbornForm, notes: e.target.value })} />
            <Button loading={busy} onClick={() => void createNewborn()}>
              Save newborn
            </Button>
          </Can>
        </Stack>
      </Modal>

      {/* --- Postnatal care modal --------------------------------------------- */}
      <Modal
        open={postnatalOpen}
        onClose={() => setPostnatalOpen(false)}
        title={t('Record postnatal care')}
        footer={
          <>
            <Button variant="outline" onClick={() => setPostnatalOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void createPostnatal()}>
              Save postnatal care
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Select label={t('Delivery')} value={postnatalDeliveryId} onChange={(e) => setPostnatalDeliveryId(e.target.value)}>
            <option value="">Select patient below</option>
            {deliveries.map((delivery) => (
              <option key={delivery.id} value={delivery.id}>
                {patientName(delivery.patientId)} - {delivery.deliveredAt ? new Date(delivery.deliveredAt).toLocaleDateString() : delivery.id.slice(0, 8)}
              </option>
            ))}
          </Select>
          {!postnatalDeliveryId ? <PatientPicker apiFetch={apiFetch} selected={postnatalPatient} onSelect={setPostnatalPatient} /> : null}
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
            <Input label="Care date" type="date" value={postnatalForm.careDate} onChange={(e) => setPostnatalForm({ ...postnatalForm, careDate: e.target.value })} />
            <Input label={t('BP systolic')} type="number" value={postnatalForm.bpSystolic} onChange={(e) => setPostnatalForm({ ...postnatalForm, bpSystolic: e.target.value })} />
            <Input label={t('BP diastolic')} type="number" value={postnatalForm.bpDiastolic} onChange={(e) => setPostnatalForm({ ...postnatalForm, bpDiastolic: e.target.value })} />
            <Input label={t('Pulse')} type="number" value={postnatalForm.pulse} onChange={(e) => setPostnatalForm({ ...postnatalForm, pulse: e.target.value })} />
            <Input label={t('Temperature')} type="number" value={postnatalForm.temperature} onChange={(e) => setPostnatalForm({ ...postnatalForm, temperature: e.target.value })} />
            <Input label="Uterus involution" value={postnatalForm.uterusInvolution} onChange={(e) => setPostnatalForm({ ...postnatalForm, uterusInvolution: e.target.value })} />
            <Input label="Lochia" value={postnatalForm.lochia} onChange={(e) => setPostnatalForm({ ...postnatalForm, lochia: e.target.value })} />
            <Input label="Perineum" value={postnatalForm.perineum} onChange={(e) => setPostnatalForm({ ...postnatalForm, perineum: e.target.value })} />
            <Input label={t('Breastfeeding')} value={postnatalForm.breastfeeding} onChange={(e) => setPostnatalForm({ ...postnatalForm, breastfeeding: e.target.value })} />
            <Input label={t('Pain score')} type="number" value={postnatalForm.painScore} onChange={(e) => setPostnatalForm({ ...postnatalForm, painScore: e.target.value })} />
          </div>
          <Input label={t('Complications')} value={postnatalForm.complications} onChange={(e) => setPostnatalForm({ ...postnatalForm, complications: e.target.value })} />
          <Input label={t('Notes')} value={postnatalForm.notes} onChange={(e) => setPostnatalForm({ ...postnatalForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      {/* --- Discharge modal --------------------------------------------------- */}
      <Modal
        open={dischargeOpen}
        onClose={() => setDischargeOpen(false)}
        title="Record maternity discharge"
        footer={
          <>
            <Button variant="outline" onClick={() => setDischargeOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void createDischarge()}>
              Save discharge
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Select label={t('Delivery')} value={dischargeDeliveryId} onChange={(e) => setDischargeDeliveryId(e.target.value)}>
            <option value="">Select patient below</option>
            {deliveries.map((delivery) => (
              <option key={delivery.id} value={delivery.id}>
                {patientName(delivery.patientId)} - {delivery.deliveredAt ? new Date(delivery.deliveredAt).toLocaleDateString() : delivery.id.slice(0, 8)}
              </option>
            ))}
          </Select>
          {!dischargeDeliveryId ? <PatientPicker apiFetch={apiFetch} selected={dischargePatient} onSelect={setDischargePatient} /> : null}
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
            <Select
              label={t('IPD admission (link)')}
              value={dischargeForm.admissionId}
              onChange={(e) => setDischargeForm({ ...dischargeForm, admissionId: e.target.value })}
            >
              <option value="">{t('Not linked')}</option>
              {ipdAdmissions.map((admission) => (
                <option key={admission.id} value={admission.id}>
                  {admission.patientName ?? patientName(admission.patientId)} · {admission.id.slice(0, 8)}
                </option>
              ))}
            </Select>
            <Select label={t('Discharge type')} value={dischargeForm.dischargeType} onChange={(e) => setDischargeForm({ ...dischargeForm, dischargeType: e.target.value })}>
              <option value="routine">{t('Routine')}</option>
              <option value="referral">Referral</option>
              <option value="lama">LAMA</option>
              <option value="death">Death</option>
            </Select>
            <Input label={t('Follow-up date')} type="date" value={dischargeForm.followUpDate} onChange={(e) => setDischargeForm({ ...dischargeForm, followUpDate: e.target.value })} />
          </div>
          <Input label="Mother condition" value={dischargeForm.motherCondition} onChange={(e) => setDischargeForm({ ...dischargeForm, motherCondition: e.target.value })} />
          <Input label="Baby condition" value={dischargeForm.babyCondition} onChange={(e) => setDischargeForm({ ...dischargeForm, babyCondition: e.target.value })} />
          <Input label="Follow-up plan" value={dischargeForm.followUpPlan} onChange={(e) => setDischargeForm({ ...dischargeForm, followUpPlan: e.target.value })} />
          <Input label="Medications" value={dischargeForm.medications} onChange={(e) => setDischargeForm({ ...dischargeForm, medications: e.target.value })} />
          <Input label={t('Notes')} value={dischargeForm.notes} onChange={(e) => setDischargeForm({ ...dischargeForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      {/* --- NICU admission modal --------------------------------------------- */}
      <Modal
        open={nicuOpen}
        onClose={() => setNicuOpen(false)}
        title={t('Admit to NICU')}
        footer={
          <>
            <Button variant="outline" onClick={() => setNicuOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void createNicu()}>
              {t('Admit to NICU')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Select label={t('Newborn record')} value={nicuNewbornId} onChange={(e) => setNicuNewbornId(e.target.value)}>
            <option value="">No linked newborn record</option>
            {newborns.map((baby) => (
              <option key={baby.id} value={baby.id}>
                {patientName(baby.motherPatientId)} - {baby.sex ?? 'baby'} {baby.weightKg ? `${baby.weightKg} kg` : ''}
              </option>
            ))}
          </Select>
          {!nicuNewbornId ? <PatientPicker apiFetch={apiFetch} selected={nicuMother} onSelect={setNicuMother} /> : null}
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
            <Input label="Baby name" value={nicuForm.babyName} onChange={(e) => setNicuForm({ ...nicuForm, babyName: e.target.value })} />
            <Input label="Birth weight (kg)" type="number" value={nicuForm.birthWeightKg} onChange={(e) => setNicuForm({ ...nicuForm, birthWeightKg: e.target.value })} />
            <Input label="Bed label" value={nicuForm.bedLabel} onChange={(e) => setNicuForm({ ...nicuForm, bedLabel: e.target.value })} />
          </div>
          <Input label={t('Indication')} value={nicuForm.indication} onChange={(e) => setNicuForm({ ...nicuForm, indication: e.target.value })} />
          <Input label={t('Notes')} value={nicuForm.notes} onChange={(e) => setNicuForm({ ...nicuForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      {/* --- NICU chart modal -------------------------------------------------- */}
      <Modal
        open={Boolean(nicuTarget)}
        onClose={() => setNicuTarget(null)}
        title="NICU chart"
        description={nicuTarget ? nicuTarget.babyName ?? patientName(nicuTarget.patientId ?? nicuTarget.motherPatientId) : undefined}
        footer={
          <Button variant="outline" onClick={() => setNicuTarget(null)}>
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={16}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <div>
            <div style={{ fontSize: 13, fontWeight: 600, marginBottom: 6 }}>{t('Vitals')}</div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Time')}</TableHead>
                  <TableHead>{t('Temp')}</TableHead>
                  <TableHead>HR / RR</TableHead>
                  <TableHead>{t('SpO2')}</TableHead>
                  <TableHead>{t('BP')}</TableHead>
                  <TableHead>{t('Weight')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {nicuVitals.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={6}>{t('No vitals recorded.')}</TableCell>
                  </TableRow>
                ) : null}
                {nicuVitals.map((v) => (
                  <TableRow key={v.id}>
                    <TableCell>{v.recordedAt ? new Date(v.recordedAt).toLocaleTimeString() : '-'}</TableCell>
                    <TableCell>{v.temperature ?? '-'}</TableCell>
                    <TableCell>
                      {v.heartRate ?? '-'} / {v.respiratoryRate ?? '-'}
                    </TableCell>
                    <TableCell>{v.spo2 ?? '-'}%</TableCell>
                    <TableCell>
                      {v.bpSystolic ?? '-'}/{v.bpDiastolic ?? '-'}
                    </TableCell>
                    <TableCell>{v.weightKg ?? '-'} kg</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
            <Can anyOf="maternity:write:maternity">
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: 10, marginTop: 10 }}>
                <Input label={t('Temperature')} type="number" value={nicuChartForm.temperature} onChange={(e) => setNicuChartForm({ ...nicuChartForm, temperature: e.target.value })} />
                <Input label={t('Heart rate')} type="number" value={nicuChartForm.heartRate} onChange={(e) => setNicuChartForm({ ...nicuChartForm, heartRate: e.target.value })} />
                <Input label="Respiratory rate" type="number" value={nicuChartForm.respiratoryRate} onChange={(e) => setNicuChartForm({ ...nicuChartForm, respiratoryRate: e.target.value })} />
                <Input label={t('SpO2 (%)')} type="number" value={nicuChartForm.spo2} onChange={(e) => setNicuChartForm({ ...nicuChartForm, spo2: e.target.value })} />
                <Input label={t('BP systolic')} type="number" value={nicuChartForm.bpSystolic} onChange={(e) => setNicuChartForm({ ...nicuChartForm, bpSystolic: e.target.value })} />
                <Input label={t('BP diastolic')} type="number" value={nicuChartForm.bpDiastolic} onChange={(e) => setNicuChartForm({ ...nicuChartForm, bpDiastolic: e.target.value })} />
                <Input label={t('Weight (kg)')} type="number" value={nicuChartForm.weightKg} onChange={(e) => setNicuChartForm({ ...nicuChartForm, weightKg: e.target.value })} />
              </div>
              <Button size="sm" loading={busy} onClick={() => void addNicuVitals()}>
                {t('Record vitals')}
              </Button>
            </Can>
          </div>

          <div>
            <div style={{ fontSize: 13, fontWeight: 600, marginBottom: 6 }}>Feeds</div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Time')}</TableHead>
                  <TableHead>{t('Type')}</TableHead>
                  <TableHead>{t('Route')}</TableHead>
                  <TableHead>Volume</TableHead>
                  <TableHead>Tolerance</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {nicuFeeds.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={5}>No feeds recorded.</TableCell>
                  </TableRow>
                ) : null}
                {nicuFeeds.map((f) => (
                  <TableRow key={f.id}>
                    <TableCell>{f.fedAt ? new Date(f.fedAt).toLocaleTimeString() : '-'}</TableCell>
                    <TableCell>{formatStatus(f.feedType)}</TableCell>
                    <TableCell>{formatStatus(f.route)}</TableCell>
                    <TableCell>{f.volumeMl ?? '-'} ml</TableCell>
                    <TableCell>{f.tolerance ?? '-'}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
            <Can anyOf="maternity:write:maternity">
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: 10, marginTop: 10 }}>
                <Select label="Feed type" value={nicuChartForm.feedType} onChange={(e) => setNicuChartForm({ ...nicuChartForm, feedType: e.target.value })}>
                  <option value="breast_milk">Breast milk</option>
                  <option value="formula">{t('Formula')}</option>
                </Select>
                <Select label="Feed route" value={nicuChartForm.route} onChange={(e) => setNicuChartForm({ ...nicuChartForm, route: e.target.value })}>
                  <option value="oral">{t('Oral')}</option>
                  <option value="og">Orogastric</option>
                  <option value="ng">Nasogastric</option>
                </Select>
                <Input label="Feed volume (ml)" type="number" value={nicuChartForm.volumeMl} onChange={(e) => setNicuChartForm({ ...nicuChartForm, volumeMl: e.target.value })} />
                <Input label="Feed tolerance" value={nicuChartForm.tolerance} onChange={(e) => setNicuChartForm({ ...nicuChartForm, tolerance: e.target.value })} />
              </div>
              <Button size="sm" loading={busy} onClick={() => void addNicuFeed()}>
                Record feed
              </Button>
            </Can>
          </div>

          <div>
            <div style={{ fontSize: 13, fontWeight: 600, marginBottom: 6 }}>{t('Ventilation')}</div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Time')}</TableHead>
                  <TableHead>{t('Mode')}</TableHead>
                  <TableHead>{t('FiO2')}</TableHead>
                  <TableHead>{t('PEEP')}</TableHead>
                  <TableHead>{t('Rate')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {nicuVents.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={6}>No ventilation records.</TableCell>
                  </TableRow>
                ) : null}
                {nicuVents.map((r) => (
                  <TableRow key={r.id}>
                    <TableCell>{r.recordedAt ? new Date(r.recordedAt).toLocaleTimeString() : '-'}</TableCell>
                    <TableCell>{formatStatus(r.mode)}</TableCell>
                    <TableCell>{r.fio2Percent != null ? `${r.fio2Percent}%` : '-'}</TableCell>
                    <TableCell>{r.peep ?? '-'}</TableCell>
                    <TableCell>{r.rate ?? '-'}</TableCell>
                    <TableCell>
                      <Badge variant={statusTone(r.status)}>{formatStatus(r.status)}</Badge>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
            <Can anyOf="maternity:write:maternity">
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: 10, marginTop: 10 }}>
                <Select label="Ventilation mode" value={nicuChartForm.mode} onChange={(e) => setNicuChartForm({ ...nicuChartForm, mode: e.target.value })}>
                  <option value="room_air">Room air</option>
                  <option value="oxygen">Oxygen</option>
                  <option value="cpap">CPAP</option>
                  <option value="hfnc">HFNC</option>
                  <option value="ventilator">Ventilator</option>
                </Select>
                <Input label="FiO2 (%)" type="number" value={nicuChartForm.fio2Percent} onChange={(e) => setNicuChartForm({ ...nicuChartForm, fio2Percent: e.target.value })} />
                <Input label={t('PEEP')} type="number" value={nicuChartForm.peep} onChange={(e) => setNicuChartForm({ ...nicuChartForm, peep: e.target.value })} />
                <Input label="Ventilation rate" type="number" value={nicuChartForm.rate} onChange={(e) => setNicuChartForm({ ...nicuChartForm, rate: e.target.value })} />
              </div>
              <Button size="sm" loading={busy} onClick={() => void addNicuVentilation()}>
                Record ventilation
              </Button>
            </Can>
          </div>
        </Stack>
      </Modal>
    </div>
  );
}
