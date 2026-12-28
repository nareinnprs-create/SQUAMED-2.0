'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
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
} from '@squamed/ui';
import { Can } from '@/components/can';
import { PatientPicker, type PatientOption } from '@/components/patient-picker';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
type ApiFetchRaw = (path: string, options?: RequestInit) => Promise<Response>;

interface PatientSummary { id: string; firstName: string | null; lastName: string | null; mrn: string | null; }
interface Registration { id: string; patientId: string; arrivalMode: string; status: string; mlcFlag: boolean; presentingComplaint?: string | null; }
interface Trauma {
  id: string; patientId: string; registrationId: string | null; massCasualtyIncidentId: string | null; triageColor: string | null;
  mechanism: string | null; injuryType: string | null; injurySeverityScore: number | null; glasgowComaScale: number | null;
  traumaTeamActivated: boolean; outcome: string | null; disposition: string | null; bedId: string | null; admissionId: string | null;
  otScheduleId: string | null; otRequested: boolean; bloodGroup: string | null; bloodUnitsRequired: number | null;
  bloodReservationId: string | null; billingActivated: boolean; billingChargeId: string | null;
}
interface Mci {
  id: string; incidentCode: string; title: string; incidentType: string | null; declaredAt: string | null; status: string;
  commandLead: string | null; triageZone: string | null; totalCasualties: number; redCount: number; yellowCount: number;
  greenCount: number; blackCount: number; bedsRequired: number | null;
}
interface Ems {
  id: string; registrationId: string | null; patientId: string | null; agency: string | null; ambulanceUnit: string | null;
  crewLead: string | null; eta: string | null; handoverAt: string | null; prehospitalVitals: string | null;
  interventions: string | null; gcs: number | null; mechanism: string | null; status: string; dispatchId?: string | null;
}
interface Mlc {
  id: string; registrationId: string; patientId: string; admissionId?: string | null; mlcNumber: string | null;
  incidentType: string | null; policeStation: string | null; policeStationAddress?: string | null;
  policeOfficerName?: string | null; policeOfficerPhone?: string | null; firNumber: string | null;
  informedOfficer: string | null; informedAt: string | null; injuryDescription?: string | null; injuryReport?: string | null;
  ageEstimationYears?: number | null; ageEstimationBasis?: string | null; ageEstimationNotes?: string | null;
  firCopyFileName?: string | null; firCopySizeBytes?: number | null; firCopyUploadedAt?: string | null;
  samplesCollected: boolean; courtRequisition: boolean; status: string;
}
interface BroughtDead {
  id: string; registrationId: string | null; patientId: string; recordType: string; broughtByName: string | null;
  broughtFrom: string | null; broughtByPhone: string | null; declaredAt: string | null; policeCase: boolean;
  mlcRecordId: string | null; deathRegisterId: string | null; deathCertificateNumber: string | null;
  mrdReference: string | null; mrdStatus: string; mrdNotifiedAt: string | null; causeOfDeath: string | null;
  antecedentCause: string | null; manner: string | null; informant: string | null; notes: string | null; status: string;
}
interface Protocol {
  id: string; code: string; name: string; category: string | null; summary: string | null; steps: string | null;
  linkedOrderSetCode: string | null; linkedOrderSetId: string | null; stockKeywords: string | null; isActive: boolean;
}
interface StockAlert {
  alertKey: string; alertType: string; itemKeyword: string | null; stockId: string | null; drugName: string | null;
  quantityOnHand: number; reorderLevel: number; status: string; notes: string | null;
}
interface EquipmentCheck {
  id: string; equipmentType: string; equipmentName: string; location: string | null; status: string;
  checklistItems: string | null; findings: string | null; correctiveAction: string | null; checkedAt: string | null;
  nextDueAt: string | null; overdue: boolean;
}
interface Ambulance {
  id: string; vehicleNumber: string; callSign: string | null; type: string; status: string; driverName: string | null;
  driverPhone: string | null; lastLat: number | null; lastLng: number | null; lastLocationLabel: string | null; lastLocationAt: string | null;
}
interface Emt { id: string; fullName: string; role: string; certificationNo: string | null; phone: string | null; status: string; ambulanceId: string | null; }
interface Dispatch {
  id: string; dispatchNumber: string; ambulanceId: string | null; emtLeadId: string | null; callType: string; priority: string;
  patientId: string | null; registrationId: string | null; pickupLocation: string | null; dropLocation: string | null;
  status: string; currentLat: number | null; currentLng: number | null; lastPingAt: string | null; trackingLabel: string | null;
  handoverId: string | null; notes: string | null;
}
interface Cashless {
  id: string; registrationId: string | null; patientId: string; schemeType: string; schemeName: string | null;
  beneficiaryId: string | null; packageCode: string | null; packageName: string | null; preauthReference: string | null;
  requestedAmountInr: number; approvedAmountInr: number | null; status: string; decisionNotes: string | null;
}
interface Waiver {
  id: string; registrationId: string | null; patientId: string; amountInr: number; waiverType: string; reason: string | null;
  status: string; linkedCashlessId: string | null; notes: string | null;
}
interface WorklistRow {
  id: string; incidentId: string | null; traumaId: string | null; patientId: string | null; actionType: string;
  status: string; referenceId: string | null; notes: string | null; errorMessage: string | null; triggeredAt: string | null;
}
interface ProtocolApp { id: string; protocolId: string; patientId: string | null; ordersPlaced: number; appliedAt: string | null; linkedOrderSetCode: string | null; }
interface EdEncounter { id: string; patientId: string; triageLevel: number; chiefComplaint: string; status: string; }
interface Lookups {
  beds: { id: string; label: string; status: string; type: string }[];
  otRooms: { id: string; name: string; code: string; status: string }[];
  bloodUnits: { id: string; unitNumber: string; bloodGroup: string; component: string; status: string }[];
  orderSets: { id: string; code: string; name: string; category: string | null }[];
}

const EMPTY_LOOKUPS: Lookups = { beds: [], otRooms: [], bloodUnits: [], orderSets: [] };
const num = (v: string): number | undefined => (v.trim() === '' ? undefined : Number(v));
const asList = <T,>(v: unknown): T[] => (Array.isArray(v) ? (v as T[]) : []);
const pname = (p: PatientSummary | null) => (p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '');
const fmt = (v: string | null | undefined) => (v ? new Date(v).toLocaleString() : '—');

function fileToBase64(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const result = typeof reader.result === 'string' ? reader.result : '';
      resolve(result.includes(',') ? result.split(',')[1] : result);
    };
    reader.onerror = () => reject(new Error('Could not read the selected file'));
    reader.readAsDataURL(file);
  });
}

export function EmergencyDepthPanel({ apiFetch, apiFetchRaw }: { apiFetch: ApiFetch; apiFetchRaw?: ApiFetchRaw }) {
  const [tab, setTab] = useState<'trauma' | 'mci' | 'ems' | 'dispatch' | 'mlc' | 'brought_dead' | 'protocols' | 'checks' | 'schemes'>('trauma');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [registrations, setRegistrations] = useState<Registration[]>([]);
  const [encounters, setEncounters] = useState<EdEncounter[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [traumaList, setTraumaList] = useState<Trauma[]>([]);
  const [mciList, setMciList] = useState<Mci[]>([]);
  const [emsList, setEmsList] = useState<Ems[]>([]);
  const [mlcList, setMlcList] = useState<Mlc[]>([]);
  const [broughtDeadList, setBroughtDeadList] = useState<BroughtDead[]>([]);
  const [protocols, setProtocols] = useState<Protocol[]>([]);
  const [protocolApps, setProtocolApps] = useState<ProtocolApp[]>([]);
  const [stockAlerts, setStockAlerts] = useState<StockAlert[]>([]);
  const [equipmentChecks, setEquipmentChecks] = useState<EquipmentCheck[]>([]);
  const [ambulances, setAmbulances] = useState<Ambulance[]>([]);
  const [emts, setEmts] = useState<Emt[]>([]);
  const [dispatches, setDispatches] = useState<Dispatch[]>([]);
  const [cashlessList, setCashlessList] = useState<Cashless[]>([]);
  const [waivers, setWaivers] = useState<Waiver[]>([]);
  const [worklist, setWorklist] = useState<WorklistRow[]>([]);
  const [lookups, setLookups] = useState<Lookups>(EMPTY_LOOKUPS);

  const load = useCallback(async () => {
    try {
      const [
        r, enc, t, m, e, l, bd, pr, pa, sa, eq, amb, emt, dsp, ca, wv, wl, lk,
      ] = await Promise.all([
        apiFetch<Registration[]>('/emergency/registrations').catch(() => [] as Registration[]),
        apiFetch<EdEncounter[]>('/ops/ed/encounters').catch(() => [] as EdEncounter[]),
        apiFetch<Trauma[]>('/emergency/trauma-registry').catch(() => [] as Trauma[]),
        apiFetch<Mci[]>('/emergency/mass-casualty').catch(() => [] as Mci[]),
        apiFetch<Ems[]>('/emergency/ems-handovers').catch(() => [] as Ems[]),
        apiFetch<Mlc[]>('/emergency/mlc-records').catch(() => [] as Mlc[]),
        apiFetch<BroughtDead[]>('/emergency/brought-dead').catch(() => [] as BroughtDead[]),
        apiFetch<Protocol[]>('/emergency/protocols').catch(() => [] as Protocol[]),
        apiFetch<unknown[]>('/emergency/protocol-applications').catch(() => [] as unknown[]),
        apiFetch<StockAlert[]>('/emergency/protocols/stock-alerts').catch(() => [] as StockAlert[]),
        apiFetch<EquipmentCheck[]>('/emergency/equipment-checks').catch(() => [] as EquipmentCheck[]),
        apiFetch<Ambulance[]>('/emergency/ambulances').catch(() => [] as Ambulance[]),
        apiFetch<Emt[]>('/emergency/emts').catch(() => [] as Emt[]),
        apiFetch<Dispatch[]>('/emergency/ambulance-dispatches').catch(() => [] as Dispatch[]),
        apiFetch<Cashless[]>('/emergency/cashless-authorizations').catch(() => [] as Cashless[]),
        apiFetch<Waiver[]>('/emergency/deposit-waivers').catch(() => [] as Waiver[]),
        apiFetch<WorklistRow[]>('/emergency/activation-worklist').catch(() => [] as WorklistRow[]),
        apiFetch<Lookups>('/emergency/lookups').catch(() => EMPTY_LOOKUPS),
      ]);
      setRegistrations(asList<Registration>(r));
      setEncounters(asList<EdEncounter>(enc));
      setTraumaList(asList<Trauma>(t));
      setMciList(asList<Mci>(m));
      setEmsList(asList<Ems>(e));
      setMlcList(asList<Mlc>(l));
      setBroughtDeadList(asList<BroughtDead>(bd));
      setProtocols(asList<Protocol>(pr));
      setProtocolApps(asList<ProtocolApp>(pa));
      setStockAlerts(asList<StockAlert>(sa));
      setEquipmentChecks(asList<EquipmentCheck>(eq));
      setAmbulances(asList<Ambulance>(amb));
      setEmts(asList<Emt>(emt));
      setDispatches(asList<Dispatch>(dsp));
      setCashlessList(asList<Cashless>(ca));
      setWaivers(asList<Waiver>(wv));
      setWorklist(asList<WorklistRow>(wl));
      setLookups(lk && typeof lk === 'object' ? { ...EMPTY_LOOKUPS, ...lk } : EMPTY_LOOKUPS);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load emergency depth data');
    }
  }, [apiFetch]);

  useEffect(() => { void load(); }, [load]);

  useEffect(() => {
    const ids = new Set<string>();
    registrations.forEach((r) => ids.add(r.patientId));
    traumaList.forEach((t) => ids.add(t.patientId));
    emsList.forEach((e) => { if (e.patientId) ids.add(e.patientId); });
    mlcList.forEach((m) => ids.add(m.patientId));
    broughtDeadList.forEach((b) => ids.add(b.patientId));
    dispatches.forEach((d) => { if (d.patientId) ids.add(d.patientId); });
    cashlessList.forEach((c) => ids.add(c.patientId));
    waivers.forEach((w) => ids.add(w.patientId));
    const missing = [...ids].filter((id) => id && names[id] === undefined);
    if (missing.length === 0) return;
    let cancelled = false;
    void Promise.all(
      missing.slice(0, 40).map((id) =>
        apiFetch<PatientSummary>(`/patients/${id}`)
          .then((p) => [id, pname(p) || id.slice(0, 8)] as const)
          .catch(() => [id, id.slice(0, 8)] as const),
      ),
    ).then((pairs) => {
      if (cancelled) return;
      setNames((cur) => ({ ...cur, ...Object.fromEntries(pairs) }));
    });
    return () => { cancelled = true; };
  }, [apiFetch, registrations, traumaList, emsList, mlcList, broughtDeadList, dispatches, cashlessList, waivers, names]);

  async function request(path: string, method: string, body: unknown, message: string) {
    setBusy(true); setError(null); setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body ?? {}) });
      setNotice(message);
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : message);
      return false;
    } finally {
      setBusy(false);
    }
  }

  async function printDoc(path: string) {
    if (!apiFetchRaw) {
      setError('Printing is unavailable in this view.');
      return;
    }
    setBusy(true); setError(null);
    try {
      const response = await apiFetchRaw(path);
      const blob = await response.blob();
      const url = URL.createObjectURL(blob);
      const win = window.open(url, '_blank');
      if (!win) {
        const a = document.createElement('a');
        a.href = url;
        a.download = path.split('/').filter(Boolean).slice(-1)[0] || 'emergency-print.html';
        a.click();
      }
      setNotice('Printable document generated.');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to generate printable document');
    } finally {
      setBusy(false);
    }
  }

  const regLabel = (r: Registration) => `${names[r.patientId] ?? r.id.slice(0, 8)} · ${r.status}${r.mlcFlag ? ' · MLC' : ''}`;
  const patientLabel = (id: string | null | undefined) => (id ? names[id] ?? id.slice(0, 8) : '—');
  const ambulanceLabel = (id: string | null | undefined) => {
    if (!id) return '—';
    const a = ambulances.find((x) => x.id === id);
    return a ? `${a.vehicleNumber}${a.callSign ? ` (${a.callSign})` : ''}` : id.slice(0, 8);
  };
  const emtLabel = (id: string | null | undefined) => {
    if (!id) return '—';
    return emts.find((x) => x.id === id)?.fullName ?? id.slice(0, 8);
  };

  // --- trauma form + activation ------------------------------------------------
  const [traumaPatient, setTraumaPatient] = useState<PatientOption | null>(null);
  const [traumaRegId, setTraumaRegId] = useState('');
  const [traumaForm, setTraumaForm] = useState({
    massCasualtyIncidentId: '', triageColor: '', mechanism: '', injuryType: '', bodyRegion: '',
    injurySeverityScore: '', glasgowComaScale: '', traumaTeamActivated: false, outcome: '', disposition: '', notes: '',
  });
  const [activateTraumaId, setActivateTraumaId] = useState('');
  const [activateAction, setActivateAction] = useState('bed');
  const [activateForm, setActivateForm] = useState({
    bedId: '', otRoomId: '', procedureName: '', bloodUnitId: '', bloodGroup: '', bloodUnitsRequired: '',
    amountInr: '', notes: '',
  });

  async function addTrauma() {
    if (!traumaPatient) return;
    await request('/emergency/trauma-registry', 'POST', {
      patientId: traumaPatient.id,
      registrationId: traumaRegId || undefined,
      massCasualtyIncidentId: traumaForm.massCasualtyIncidentId || undefined,
      triageColor: traumaForm.triageColor || undefined,
      mechanism: traumaForm.mechanism || undefined,
      injuryType: traumaForm.injuryType || undefined,
      bodyRegion: traumaForm.bodyRegion || undefined,
      injurySeverityScore: num(traumaForm.injurySeverityScore),
      glasgowComaScale: num(traumaForm.glasgowComaScale),
      traumaTeamActivated: traumaForm.traumaTeamActivated,
      outcome: traumaForm.outcome || undefined,
      disposition: traumaForm.disposition || undefined,
      notes: traumaForm.notes || undefined,
    }, 'Trauma registry entry saved');
  }

  async function activateTrauma() {
    if (!activateTraumaId) return;
    await request(`/emergency/trauma-registry/${activateTraumaId}/activate`, 'POST', {
      action: activateAction,
      bedId: activateForm.bedId || undefined,
      otRoomId: activateForm.otRoomId || undefined,
      procedureName: activateForm.procedureName || undefined,
      bloodUnitId: activateForm.bloodUnitId || undefined,
      bloodGroup: activateForm.bloodGroup || undefined,
      bloodUnitsRequired: num(activateForm.bloodUnitsRequired),
      amountInr: num(activateForm.amountInr),
      notes: activateForm.notes || undefined,
    }, `Activation ${activateAction} completed`);
  }

  // --- mass casualty -----------------------------------------------------------
  const [mciForm, setMciForm] = useState({
    incidentCode: '', title: '', incidentType: '', commandLead: '', triageZone: '', redCount: '', yellowCount: '',
    greenCount: '', blackCount: '', bedsRequired: '', notes: '',
  });

  // --- EMS handover + ambulance/EMT -------------------------------------------
  const [emsForm, setEmsForm] = useState({
    agency: '', ambulanceUnit: '', crewLead: '', eta: '', prehospitalVitals: '', interventions: '', gcs: '', mechanism: '', notes: '',
  });
  const [ambForm, setAmbForm] = useState({ vehicleNumber: '', callSign: '', type: 'BLS', driverName: '', driverPhone: '', notes: '' });
  const [emtForm, setEmtForm] = useState({ fullName: '', role: 'EMT', certificationNo: '', phone: '', ambulanceId: '' });

  // --- dispatch ----------------------------------------------------------------
  const [dispatchPatient, setDispatchPatient] = useState<PatientOption | null>(null);
  const [dispatchRegId, setDispatchRegId] = useState('');
  const [dispatchForm, setDispatchForm] = useState({
    ambulanceId: '', emtLeadId: '', callType: 'emergency', priority: 'routine', pickupLocation: '', dropLocation: '',
    destinationHospital: '', requesterName: '', requesterPhone: '', notes: '',
  });
  const [dispatchControlId, setDispatchControlId] = useState('');
  const [dispatchStatus, setDispatchStatus] = useState('dispatched');
  const [dispatchLocation, setDispatchLocation] = useState({ lat: '', lng: '', trackingLabel: '' });
  const [dispatchHandover, setDispatchHandover] = useState({ prehospitalVitals: '', interventions: '', gcs: '', mechanism: '', notes: '' });

  async function createDispatch() {
    if (!dispatchForm.ambulanceId) return;
    await request('/emergency/ambulance-dispatches', 'POST', {
      ambulanceId: dispatchForm.ambulanceId,
      emtLeadId: dispatchForm.emtLeadId || undefined,
      callType: dispatchForm.callType,
      priority: dispatchForm.priority,
      patientId: dispatchPatient?.id || undefined,
      registrationId: dispatchRegId || undefined,
      pickupLocation: dispatchForm.pickupLocation || undefined,
      dropLocation: dispatchForm.dropLocation || undefined,
      destinationHospital: dispatchForm.destinationHospital || undefined,
      requesterName: dispatchForm.requesterName || undefined,
      requesterPhone: dispatchForm.requesterPhone || undefined,
      notes: dispatchForm.notes || undefined,
    }, 'Ambulance dispatched');
  }

  async function updateDispatchStatus() {
    if (!dispatchControlId) return;
    await request(`/emergency/ambulance-dispatches/${dispatchControlId}/status`, 'PATCH', {
      status: dispatchStatus,
      lat: num(dispatchLocation.lat),
      lng: num(dispatchLocation.lng),
      trackingLabel: dispatchLocation.trackingLabel || undefined,
    }, 'Dispatch status updated');
  }

  async function pingDispatch() {
    if (!dispatchControlId) return;
    await request(`/emergency/ambulance-dispatches/${dispatchControlId}/location`, 'PATCH', {
      lat: num(dispatchLocation.lat),
      lng: num(dispatchLocation.lng),
      trackingLabel: dispatchLocation.trackingLabel || undefined,
    }, 'Tracking location updated');
  }

  async function recordDispatchHandover() {
    if (!dispatchControlId) return;
    await request(`/emergency/ambulance-dispatches/${dispatchControlId}/handover`, 'POST', {
      prehospitalVitals: dispatchHandover.prehospitalVitals || undefined,
      interventions: dispatchHandover.interventions || undefined,
      gcs: num(dispatchHandover.gcs),
      mechanism: dispatchHandover.mechanism || undefined,
      notes: dispatchHandover.notes || undefined,
    }, 'EMS handover recorded from dispatch');
  }

  // --- MLC ---------------------------------------------------------------------
  const [mlcRegId, setMlcRegId] = useState('');
  const [mlcForm, setMlcForm] = useState({
    incidentType: '', policeStation: '', policeStationAddress: '', policeOfficerName: '', policeOfficerPhone: '',
    firNumber: '', informedOfficer: '', informed: false, injuryDescription: '', samplesCollected: false,
    courtRequisition: false, handedOverTo: '', notes: '',
  });
  const [mlcControlId, setMlcControlId] = useState('');
  const [ageForm, setAgeForm] = useState({ ageYears: '', basis: '', notes: '' });
  const [injuryForm, setInjuryForm] = useState({ injuryReport: '', injuryDescription: '' });
  const [firFile, setFirFile] = useState<File | null>(null);

  async function createMlc() {
    if (!mlcRegId) return;
    const ok = await request(`/emergency/registrations/${mlcRegId}/mlc-record`, 'POST', {
      incidentType: mlcForm.incidentType || undefined,
      policeStation: mlcForm.policeStation || undefined,
      policeStationAddress: mlcForm.policeStationAddress || undefined,
      policeOfficerName: mlcForm.policeOfficerName || undefined,
      policeOfficerPhone: mlcForm.policeOfficerPhone || undefined,
      firNumber: mlcForm.firNumber || undefined,
      informedOfficer: mlcForm.informedOfficer || undefined,
      informed: mlcForm.informed,
      injuryDescription: mlcForm.injuryDescription || undefined,
      samplesCollected: mlcForm.samplesCollected,
      handedOverTo: mlcForm.handedOverTo || undefined,
      courtRequisition: mlcForm.courtRequisition,
      notes: mlcForm.notes || undefined,
    }, 'MLC record created');
    if (ok) setMlcRegId('');
  }

  async function saveAgeEstimation() {
    if (!mlcControlId) return;
    await request(`/emergency/mlc-records/${mlcControlId}/age-estimation`, 'PATCH', {
      ageYears: num(ageForm.ageYears),
      basis: ageForm.basis,
      notes: ageForm.notes || undefined,
    }, 'Age estimation saved');
  }

  async function saveInjuryReport() {
    if (!mlcControlId) return;
    await request(`/emergency/mlc-records/${mlcControlId}/injury-report`, 'PATCH', {
      injuryReport: injuryForm.injuryReport,
      injuryDescription: injuryForm.injuryDescription || undefined,
    }, 'Injury report saved');
  }

  async function uploadFirCopy() {
    if (!mlcControlId || !firFile) return;
    setBusy(true); setError(null); setNotice(null);
    try {
      const contentBase64 = await fileToBase64(firFile);
      await apiFetch(`/emergency/mlc-records/${mlcControlId}/fir-copy`, {
        method: 'PUT',
        body: JSON.stringify({ fileName: firFile.name, contentType: firFile.type || 'application/octet-stream', contentBase64 }),
      });
      setNotice('FIR copy attached');
      setFirFile(null);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to attach FIR copy');
    } finally {
      setBusy(false);
    }
  }

  // --- brought dead ------------------------------------------------------------
  const [bdPatient, setBdPatient] = useState<PatientOption | null>(null);
  const [bdRegId, setBdRegId] = useState('');
  const [bdForm, setBdForm] = useState({
    recordType: 'brought_dead', broughtByName: '', broughtFrom: '', broughtByPhone: '', declaredAt: '',
    policeCase: false, policeStation: '', firNumber: '', causeOfDeath: '', antecedentCause: '', manner: '',
    informant: '', notes: '', notifyMrd: true,
  });
  const [bdControlId, setBdControlId] = useState('');
  const [mrdForm, setMrdForm] = useState({ mrdStatus: 'notified', mrdReference: '', notes: '' });

  async function createBroughtDead() {
    if (!bdPatient && !bdRegId) return;
    await request('/emergency/brought-dead', 'POST', {
      patientId: bdPatient?.id,
      registrationId: bdRegId || undefined,
      recordType: bdForm.recordType,
      broughtByName: bdForm.broughtByName || undefined,
      broughtFrom: bdForm.broughtFrom || undefined,
      broughtByPhone: bdForm.broughtByPhone || undefined,
      declaredAt: bdForm.declaredAt ? new Date(bdForm.declaredAt).toISOString() : undefined,
      policeCase: bdForm.policeCase,
      policeStation: bdForm.policeStation || undefined,
      firNumber: bdForm.firNumber || undefined,
      causeOfDeath: bdForm.causeOfDeath || undefined,
      antecedentCause: bdForm.antecedentCause || undefined,
      manner: bdForm.manner || undefined,
      informant: bdForm.informant || undefined,
      notes: bdForm.notes || undefined,
      notifyMrd: bdForm.notifyMrd,
    }, 'Brought-dead / DOA record created');
  }

  async function updateMrd() {
    if (!bdControlId) return;
    await request(`/emergency/brought-dead/${bdControlId}/mrd`, 'PATCH', {
      mrdStatus: mrdForm.mrdStatus,
      mrdReference: mrdForm.mrdReference || undefined,
      notes: mrdForm.notes || undefined,
    }, 'MRD status updated');
  }

  // --- protocols ---------------------------------------------------------------
  const [protocolId, setProtocolId] = useState('');
  const [protocolRegId, setProtocolRegId] = useState('');
  const [protocolEncounterId, setProtocolEncounterId] = useState('');
  const [protocolApplyOrders, setProtocolApplyOrders] = useState(true);
  const [protocolNotes, setProtocolNotes] = useState('');
  const [equipmentForm, setEquipmentForm] = useState({
    equipmentType: 'emergency_tray', equipmentName: '', location: '', status: 'ok', checklistItems: '', findings: '',
    correctiveAction: '', nextDueAt: '',
  });

  async function applyProtocol() {
    if (!protocolId) return;
    if (protocolApplyOrders && !protocolEncounterId.trim()) {
      setError('Select an ED encounter to place the linked order set, or untick "Apply linked clinical order set".');
      return;
    }
    await request(`/emergency/protocols/${protocolId}/apply`, 'POST', {
      registrationId: protocolRegId || undefined,
      encounterId: protocolEncounterId.trim() || undefined,
      applyOrderSet: protocolApplyOrders,
      notes: protocolNotes || undefined,
    }, 'Protocol applied');
  }

  async function ackAlert(alert: StockAlert) {
    await request('/emergency/protocols/stock-alerts/acknowledge', 'POST', {
      alertKey: alert.alertKey,
      alertType: alert.alertType,
      itemKeyword: alert.itemKeyword || undefined,
      stockId: alert.stockId || undefined,
      drugName: alert.drugName || undefined,
      quantityOnHand: alert.quantityOnHand,
      reorderLevel: alert.reorderLevel,
    }, 'Stock alert acknowledged');
  }

  async function addEquipmentCheck() {
    await request('/emergency/equipment-checks', 'POST', {
      equipmentType: equipmentForm.equipmentType,
      equipmentName: equipmentForm.equipmentName,
      location: equipmentForm.location || undefined,
      status: equipmentForm.status,
      checklistItems: equipmentForm.checklistItems || undefined,
      findings: equipmentForm.findings || undefined,
      correctiveAction: equipmentForm.correctiveAction || undefined,
      nextDueAt: equipmentForm.nextDueAt ? new Date(equipmentForm.nextDueAt).toISOString() : undefined,
    }, 'Equipment check recorded');
  }

  // --- cashless / waiver -------------------------------------------------------
  const [schemePatient, setSchemePatient] = useState<PatientOption | null>(null);
  const [schemeRegId, setSchemeRegId] = useState('');
  const [cashlessForm, setCashlessForm] = useState({
    schemeType: 'pmjay', schemeName: '', schemeCode: '', beneficiaryId: '', packageCode: '', packageName: '',
    preauthReference: '', requestedAmountInr: '', documentsNotes: '', notes: '',
  });
  const [waiverForm, setWaiverForm] = useState({
    amountInr: '', waiverType: 'emergency_free_treatment', reason: '', linkedCashlessId: '', notes: '',
  });

  async function createCashless() {
    if (!schemePatient && !schemeRegId) return;
    await request('/emergency/cashless-authorizations', 'POST', {
      patientId: schemePatient?.id,
      registrationId: schemeRegId || undefined,
      schemeType: cashlessForm.schemeType,
      schemeName: cashlessForm.schemeName || undefined,
      schemeCode: cashlessForm.schemeCode || undefined,
      beneficiaryId: cashlessForm.beneficiaryId || undefined,
      packageCode: cashlessForm.packageCode || undefined,
      packageName: cashlessForm.packageName || undefined,
      preauthReference: cashlessForm.preauthReference || undefined,
      requestedAmountInr: num(cashlessForm.requestedAmountInr),
      documentsNotes: cashlessForm.documentsNotes || undefined,
      notes: cashlessForm.notes || undefined,
    }, 'Cashless authorization requested');
  }

  async function decideCashless(id: string, status: string, requested: number) {
    await request(`/emergency/cashless-authorizations/${id}/decision`, 'PATCH', {
      status,
      approvedAmountInr: status === 'approved' ? requested : undefined,
    }, `Cashless request ${status}`);
  }

  async function createWaiver() {
    if (!schemePatient && !schemeRegId) return;
    await request('/emergency/deposit-waivers', 'POST', {
      patientId: schemePatient?.id,
      registrationId: schemeRegId || undefined,
      amountInr: num(waiverForm.amountInr),
      waiverType: waiverForm.waiverType,
      reason: waiverForm.reason || undefined,
      linkedCashlessId: waiverForm.linkedCashlessId || undefined,
      notes: waiverForm.notes || undefined,
    }, 'Deposit waiver requested');
  }

  async function decideWaiver(id: string, status: string) {
    await request(`/emergency/deposit-waivers/${id}/decision`, 'PATCH', { status }, `Deposit waiver ${status}`);
  }

  const tabs: { key: typeof tab; label: string }[] = [
    { key: 'trauma', label: 'Trauma registry' },
    { key: 'mci', label: 'Mass casualty command' },
    { key: 'ems', label: 'EMS handover' },
    { key: 'dispatch', label: 'Ambulance dispatch' },
    { key: 'mlc', label: 'MLC records' },
    { key: 'brought_dead', label: 'Brought dead / DOA' },
    { key: 'protocols', label: 'Protocols' },
    { key: 'checks', label: 'Tray & defib checks' },
    { key: 'schemes', label: 'Cashless & waiver' },
  ];

  return (
    <ContentPanel>
      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Trauma registry, mass-casualty command, EMS dispatch & MLC workflow</h2>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', margin: '10px 0' }}>
        {tabs.map((item) => (
          <Button key={item.key} size="sm" variant={tab === item.key ? 'primary' : 'outline'} onClick={() => setTab(item.key)}>
            {item.label}
          </Button>
        ))}
      </div>

      {tab === 'trauma' ? (
        <Stack gap={12}>
          <Table>
            <TableHeader><TableRow><TableHead>Patient</TableHead><TableHead>Mechanism / injury</TableHead><TableHead>MCI / colour</TableHead><TableHead>ISS</TableHead><TableHead>GCS</TableHead><TableHead>Team</TableHead><TableHead>Activations</TableHead><TableHead>Outcome</TableHead></TableRow></TableHeader>
            <TableBody>
              {traumaList.length === 0 ? <TableRow><TableCell colSpan={8}>No trauma registry entries.</TableCell></TableRow> : null}
              {traumaList.map((t) => (
                <TableRow key={t.id}>
                  <TableCell>{patientLabel(t.patientId)}</TableCell>
                  <TableCell>{t.mechanism ?? '—'}{t.injuryType ? ` — ${t.injuryType}` : ''}</TableCell>
                  <TableCell>{mciList.find((m) => m.id === t.massCasualtyIncidentId)?.incidentCode ?? '—'}{t.triageColor ? ` · ${t.triageColor.toUpperCase()}` : ''}</TableCell>
                  <TableCell>{t.injurySeverityScore ?? '—'}</TableCell>
                  <TableCell>{t.glasgowComaScale ?? '—'}</TableCell>
                  <TableCell><Badge variant={t.traumaTeamActivated ? 'critical' : 'neutral'}>{t.traumaTeamActivated ? 'yes' : 'no'}</Badge></TableCell>
                  <TableCell>
                    <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
                      <Badge variant={t.admissionId ? 'success' : 'neutral'}>Bed {t.admissionId ? '✓' : '—'}</Badge>
                      <Badge variant={t.otScheduleId ? 'success' : 'neutral'}>OT {t.otScheduleId ? '✓' : '—'}</Badge>
                      <Badge variant={t.bloodReservationId ? 'success' : 'neutral'}>Blood {t.bloodReservationId ? '✓' : '—'}</Badge>
                      <Badge variant={t.billingActivated ? 'success' : 'neutral'}>Billing {t.billingActivated ? '✓' : '—'}</Badge>
                    </div>
                  </TableCell>
                  <TableCell>{[t.outcome, t.disposition].filter(Boolean).join(' / ') || '—'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="emergency:write:emergency">
            <h3 style={{ margin: '6px 0 0', fontSize: 14 }}>Add trauma registry entry</h3>
            <PatientPicker apiFetch={apiFetch} value={traumaPatient} onSelect={setTraumaPatient} label="Trauma patient" />
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Select label="ED registration" value={traumaRegId} onChange={(e) => setTraumaRegId(e.target.value)}>
                <option value="">Optional registration</option>
                {registrations.map((r) => <option key={r.id} value={r.id}>{regLabel(r)}</option>)}
              </Select>
              <Select label="Mass casualty incident" value={traumaForm.massCasualtyIncidentId} onChange={(e) => setTraumaForm({ ...traumaForm, massCasualtyIncidentId: e.target.value })}>
                <option value="">Not part of an incident</option>
                {mciList.map((m) => <option key={m.id} value={m.id}>{m.incidentCode} — {m.title}</option>)}
              </Select>
              <Select label="Triage colour" value={traumaForm.triageColor} onChange={(e) => setTraumaForm({ ...traumaForm, triageColor: e.target.value })}>
                <option value="">None</option><option value="red">Red</option><option value="yellow">Yellow</option>
                <option value="green">Green</option><option value="black">Black</option>
              </Select>
              <Input label="Mechanism" value={traumaForm.mechanism} onChange={(e) => setTraumaForm({ ...traumaForm, mechanism: e.target.value })} />
              <Input label="Injury type" value={traumaForm.injuryType} onChange={(e) => setTraumaForm({ ...traumaForm, injuryType: e.target.value })} />
              <Input label="Body region" value={traumaForm.bodyRegion} onChange={(e) => setTraumaForm({ ...traumaForm, bodyRegion: e.target.value })} />
              <Input label="ISS (0-75)" type="number" value={traumaForm.injurySeverityScore} onChange={(e) => setTraumaForm({ ...traumaForm, injurySeverityScore: e.target.value })} />
              <Input label="GCS (3-15)" type="number" value={traumaForm.glasgowComaScale} onChange={(e) => setTraumaForm({ ...traumaForm, glasgowComaScale: e.target.value })} />
              <Input label="Outcome" value={traumaForm.outcome} onChange={(e) => setTraumaForm({ ...traumaForm, outcome: e.target.value })} />
              <Input label="Disposition" value={traumaForm.disposition} onChange={(e) => setTraumaForm({ ...traumaForm, disposition: e.target.value })} />
            </div>
            <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
              <input type="checkbox" checked={traumaForm.traumaTeamActivated} onChange={(e) => setTraumaForm({ ...traumaForm, traumaTeamActivated: e.target.checked })} /> Trauma team activated
            </label>
            <Button loading={busy} disabled={!traumaPatient} onClick={() => void addTrauma()}>Add trauma registry entry</Button>

            <h3 style={{ margin: '6px 0 0', fontSize: 14 }}>Activate bed / OT / blood bank / billing</h3>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Select label="Trauma entry" value={activateTraumaId} onChange={(e) => setActivateTraumaId(e.target.value)}>
                <option value="">Choose trauma entry</option>
                {traumaList.map((t) => <option key={t.id} value={t.id}>{patientLabel(t.patientId)} · {t.mechanism ?? t.injuryType ?? 'trauma'}</option>)}
              </Select>
              <Select label="Activation action" value={activateAction} onChange={(e) => setActivateAction(e.target.value)}>
                <option value="bed">Bed / admission</option><option value="ot">OT schedule</option>
                <option value="blood_bank">Blood bank reservation</option><option value="billing">Billing activation</option>
              </Select>
              {activateAction === 'bed' ? (
                <Select label="Bed" value={activateForm.bedId} onChange={(e) => setActivateForm({ ...activateForm, bedId: e.target.value })}>
                  <option value="">Auto-allocate available bed</option>
                  {lookups.beds.filter((b) => b.status === 'available').map((b) => <option key={b.id} value={b.id}>{b.label} · {b.type}</option>)}
                </Select>
              ) : null}
              {activateAction === 'ot' ? (
                <>
                  <Select label="OT room" value={activateForm.otRoomId} onChange={(e) => setActivateForm({ ...activateForm, otRoomId: e.target.value })}>
                    <option value="">Assign later</option>
                    {lookups.otRooms.map((r) => <option key={r.id} value={r.id}>{r.name} ({r.code}) · {r.status}</option>)}
                  </Select>
                  <Input label="Procedure" value={activateForm.procedureName} onChange={(e) => setActivateForm({ ...activateForm, procedureName: e.target.value })} />
                </>
              ) : null}
              {activateAction === 'blood_bank' ? (
                <>
                  <Select label="Blood unit" value={activateForm.bloodUnitId} onChange={(e) => setActivateForm({ ...activateForm, bloodUnitId: e.target.value })}>
                    <option value="">Request only (pending worklist)</option>
                    {lookups.bloodUnits.map((u) => <option key={u.id} value={u.id}>{u.unitNumber} · {u.bloodGroup} · {u.component}</option>)}
                  </Select>
                  <Input label="Blood group" value={activateForm.bloodGroup} onChange={(e) => setActivateForm({ ...activateForm, bloodGroup: e.target.value })} />
                  <Input label="Units required" type="number" value={activateForm.bloodUnitsRequired} onChange={(e) => setActivateForm({ ...activateForm, bloodUnitsRequired: e.target.value })} />
                </>
              ) : null}
              {activateAction === 'billing' ? (
                <Input label="Activation charge (INR)" type="number" value={activateForm.amountInr} onChange={(e) => setActivateForm({ ...activateForm, amountInr: e.target.value })} />
              ) : null}
              <Input label="Activation notes" value={activateForm.notes} onChange={(e) => setActivateForm({ ...activateForm, notes: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!activateTraumaId} onClick={() => void activateTrauma()}>Activate resource</Button>

            <h3 style={{ margin: '6px 0 0', fontSize: 14 }}>Activation worklist</h3>
            <Table>
              <TableHeader><TableRow><TableHead>Patient</TableHead><TableHead>Action</TableHead><TableHead>Status</TableHead><TableHead>Reference</TableHead><TableHead>Triggered</TableHead><TableHead>Notes</TableHead></TableRow></TableHeader>
              <TableBody>
                {worklist.length === 0 ? <TableRow><TableCell colSpan={6}>No activation actions yet.</TableCell></TableRow> : null}
                {worklist.map((w) => (
                  <TableRow key={w.id}>
                    <TableCell>{patientLabel(w.patientId)}</TableCell><TableCell>{w.actionType}</TableCell>
                    <TableCell><Badge variant={w.status === 'completed' ? 'success' : w.status === 'failed' ? 'critical' : 'warning'}>{w.status}</Badge></TableCell>
                    <TableCell>{w.referenceId ? w.referenceId.slice(0, 8) : '—'}</TableCell><TableCell>{fmt(w.triggeredAt)}</TableCell>
                    <TableCell>{w.errorMessage ?? w.notes ?? '—'}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </Can>
        </Stack>
      ) : null}

      {tab === 'mci' ? (
        <Stack gap={12}>
          <Table>
            <TableHeader><TableRow><TableHead>Code / title</TableHead><TableHead>Declared</TableHead><TableHead>Command lead / zone</TableHead><TableHead>Total</TableHead><TableHead>Red / yellow / green / black</TableHead><TableHead>Status</TableHead><TableHead /></TableRow></TableHeader>
            <TableBody>
              {mciList.length === 0 ? <TableRow><TableCell colSpan={7}>No mass-casualty incidents.</TableCell></TableRow> : null}
              {mciList.map((m) => (
                <TableRow key={m.id}>
                  <TableCell>{m.incidentCode} — {m.title}</TableCell><TableCell>{fmt(m.declaredAt)}</TableCell>
                  <TableCell>{[m.commandLead, m.triageZone].filter(Boolean).join(' / ') || '—'}</TableCell>
                  <TableCell>{m.totalCasualties}</TableCell><TableCell>{m.redCount} / {m.yellowCount} / {m.greenCount} / {m.blackCount}</TableCell>
                  <TableCell><Badge variant={m.status === 'active' ? 'critical' : 'success'}>{m.status}</Badge></TableCell>
                  <TableCell>
                    <Can anyOf="emergency:write:emergency">
                      {m.status === 'active' ? (
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => void request(`/emergency/mass-casualty/${m.id}/stand-down`, 'PATCH', {}, 'Mass casualty stood down')}>Stand down</Button>
                      ) : null}
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="emergency:write:emergency">
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="Incident code" value={mciForm.incidentCode} onChange={(e) => setMciForm({ ...mciForm, incidentCode: e.target.value })} />
              <Input label="Title" value={mciForm.title} onChange={(e) => setMciForm({ ...mciForm, title: e.target.value })} />
              <Input label="Incident type" value={mciForm.incidentType} onChange={(e) => setMciForm({ ...mciForm, incidentType: e.target.value })} />
              <Input label="Command lead" value={mciForm.commandLead} onChange={(e) => setMciForm({ ...mciForm, commandLead: e.target.value })} />
              <Input label="Triage zone" value={mciForm.triageZone} onChange={(e) => setMciForm({ ...mciForm, triageZone: e.target.value })} />
              <Input label="Beds required" type="number" value={mciForm.bedsRequired} onChange={(e) => setMciForm({ ...mciForm, bedsRequired: e.target.value })} />
              <Input label="Red" type="number" value={mciForm.redCount} onChange={(e) => setMciForm({ ...mciForm, redCount: e.target.value })} />
              <Input label="Yellow" type="number" value={mciForm.yellowCount} onChange={(e) => setMciForm({ ...mciForm, yellowCount: e.target.value })} />
              <Input label="Green" type="number" value={mciForm.greenCount} onChange={(e) => setMciForm({ ...mciForm, greenCount: e.target.value })} />
              <Input label="Black" type="number" value={mciForm.blackCount} onChange={(e) => setMciForm({ ...mciForm, blackCount: e.target.value })} />
            </div>
            <Button loading={busy} onClick={() => void request('/emergency/mass-casualty', 'POST', {
              incidentCode: mciForm.incidentCode || undefined, title: mciForm.title, incidentType: mciForm.incidentType || undefined,
              commandLead: mciForm.commandLead || undefined, triageZone: mciForm.triageZone || undefined,
              redCount: num(mciForm.redCount), yellowCount: num(mciForm.yellowCount), greenCount: num(mciForm.greenCount), blackCount: num(mciForm.blackCount),
              bedsRequired: num(mciForm.bedsRequired), notes: mciForm.notes || undefined,
            }, 'Mass-casualty incident declared')}>Declare mass-casualty incident</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'ems' ? (
        <Stack gap={12}>
          <Table>
            <TableHeader><TableRow><TableHead>Patient</TableHead><TableHead>Agency / unit</TableHead><TableHead>Crew lead</TableHead><TableHead>ETA / handover</TableHead><TableHead>Vitals / GCS</TableHead><TableHead>Interventions</TableHead><TableHead>Status</TableHead><TableHead /></TableRow></TableHeader>
            <TableBody>
              {emsList.length === 0 ? <TableRow><TableCell colSpan={8}>No EMS handovers.</TableCell></TableRow> : null}
              {emsList.map((e) => (
                <TableRow key={e.id}>
                  <TableCell>{patientLabel(e.patientId)}</TableCell>
                  <TableCell>{[e.agency, e.ambulanceUnit].filter(Boolean).join(' — ') || '—'}</TableCell>
                  <TableCell>{e.crewLead ?? '—'}</TableCell>
                  <TableCell>{fmt(e.eta)} / {fmt(e.handoverAt)}</TableCell>
                  <TableCell>{e.prehospitalVitals ?? '—'}{e.gcs != null ? ` (GCS ${e.gcs})` : ''}</TableCell>
                  <TableCell>{e.interventions ?? '—'}</TableCell>
                  <TableCell><Badge variant={e.status === 'received' ? 'success' : 'information'}>{e.status}</Badge></TableCell>
                  <TableCell>
                    <Can anyOf="emergency:write:emergency">
                      {e.status !== 'received' ? (
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => void request(`/emergency/ems-handovers/${e.id}/status`, 'PATCH', { status: 'received' }, 'EMS handover received')}>Receive</Button>
                      ) : null}
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="emergency:write:emergency">
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="Agency" value={emsForm.agency} onChange={(e) => setEmsForm({ ...emsForm, agency: e.target.value })} />
              <Input label="Ambulance unit" value={emsForm.ambulanceUnit} onChange={(e) => setEmsForm({ ...emsForm, ambulanceUnit: e.target.value })} />
              <Input label="Crew lead" value={emsForm.crewLead} onChange={(e) => setEmsForm({ ...emsForm, crewLead: e.target.value })} />
              <Input label="ETA" type="datetime-local" value={emsForm.eta} onChange={(e) => setEmsForm({ ...emsForm, eta: e.target.value })} />
              <Input label="GCS" type="number" value={emsForm.gcs} onChange={(e) => setEmsForm({ ...emsForm, gcs: e.target.value })} />
              <Input label="Mechanism" value={emsForm.mechanism} onChange={(e) => setEmsForm({ ...emsForm, mechanism: e.target.value })} />
            </div>
            <Textarea label="Prehospital vitals" value={emsForm.prehospitalVitals} onChange={(e) => setEmsForm({ ...emsForm, prehospitalVitals: e.target.value })} />
            <Textarea label="Interventions" value={emsForm.interventions} onChange={(e) => setEmsForm({ ...emsForm, interventions: e.target.value })} />
            <Button loading={busy} onClick={() => void request('/emergency/ems-handovers', 'POST', {
              agency: emsForm.agency || undefined, ambulanceUnit: emsForm.ambulanceUnit || undefined, crewLead: emsForm.crewLead || undefined,
              eta: emsForm.eta ? new Date(emsForm.eta).toISOString() : undefined, prehospitalVitals: emsForm.prehospitalVitals || undefined,
              interventions: emsForm.interventions || undefined, gcs: num(emsForm.gcs), mechanism: emsForm.mechanism || undefined,
            }, 'EMS handover recorded')}>Record EMS handover</Button>

            <h3 style={{ margin: '8px 0 0', fontSize: 14 }}>Ambulance records</h3>
            <Table>
              <TableHeader><TableRow><TableHead>Vehicle</TableHead><TableHead>Call sign / type</TableHead><TableHead>Status</TableHead><TableHead>Driver</TableHead><TableHead>Last tracked location</TableHead></TableRow></TableHeader>
              <TableBody>
                {ambulances.length === 0 ? <TableRow><TableCell colSpan={5}>No ambulances registered.</TableCell></TableRow> : null}
                {ambulances.map((a) => (
                  <TableRow key={a.id}>
                    <TableCell>{a.vehicleNumber}</TableCell><TableCell>{a.callSign ?? '—'} · {a.type}</TableCell>
                    <TableCell><Badge variant={a.status === 'available' ? 'success' : 'warning'}>{a.status}</Badge></TableCell>
                    <TableCell>{[a.driverName, a.driverPhone].filter(Boolean).join(' / ') || '—'}</TableCell>
                    <TableCell>{a.lastLocationLabel ?? '—'}{a.lastLat != null ? ` (${a.lastLat}, ${a.lastLng})` : ''} {fmt(a.lastLocationAt)}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="Ambulance vehicle number" value={ambForm.vehicleNumber} onChange={(e) => setAmbForm({ ...ambForm, vehicleNumber: e.target.value })} />
              <Input label="Call sign" value={ambForm.callSign} onChange={(e) => setAmbForm({ ...ambForm, callSign: e.target.value })} />
              <Select label="Ambulance type" value={ambForm.type} onChange={(e) => setAmbForm({ ...ambForm, type: e.target.value })}>
                <option value="BLS">BLS</option><option value="ALS">ALS</option><option value="PATIENT_TRANSPORT">Patient transport</option><option value="NEONATAL">Neonatal</option><option value="MORTUARY">Mortuary</option>
              </Select>
              <Input label="Driver name" value={ambForm.driverName} onChange={(e) => setAmbForm({ ...ambForm, driverName: e.target.value })} />
              <Input label="Driver phone" value={ambForm.driverPhone} onChange={(e) => setAmbForm({ ...ambForm, driverPhone: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!ambForm.vehicleNumber.trim()} onClick={() => void request('/emergency/ambulances', 'POST', {
              vehicleNumber: ambForm.vehicleNumber, callSign: ambForm.callSign || undefined, type: ambForm.type,
              driverName: ambForm.driverName || undefined, driverPhone: ambForm.driverPhone || undefined, notes: ambForm.notes || undefined,
            }, 'Ambulance saved')}>Add ambulance</Button>

            <h3 style={{ margin: '8px 0 0', fontSize: 14 }}>EMT / crew records</h3>
            <Table>
              <TableHeader><TableRow><TableHead>Name</TableHead><TableHead>Role</TableHead><TableHead>Certification</TableHead><TableHead>Phone</TableHead><TableHead>Status</TableHead><TableHead>Assigned ambulance</TableHead></TableRow></TableHeader>
              <TableBody>
                {emts.length === 0 ? <TableRow><TableCell colSpan={6}>No EMT records.</TableCell></TableRow> : null}
                {emts.map((x) => (
                  <TableRow key={x.id}>
                    <TableCell>{x.fullName}</TableCell><TableCell>{x.role}</TableCell><TableCell>{x.certificationNo ?? '—'}</TableCell>
                    <TableCell>{x.phone ?? '—'}</TableCell><TableCell><Badge variant={x.status === 'active' ? 'success' : 'neutral'}>{x.status}</Badge></TableCell>
                    <TableCell>{ambulanceLabel(x.ambulanceId)}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="EMT full name" value={emtForm.fullName} onChange={(e) => setEmtForm({ ...emtForm, fullName: e.target.value })} />
              <Select label="EMT role" value={emtForm.role} onChange={(e) => setEmtForm({ ...emtForm, role: e.target.value })}>
                <option value="EMT">EMT</option><option value="PARAMEDIC">Paramedic</option><option value="DRIVER">Driver</option><option value="DOCTOR">Doctor</option><option value="NURSE">Nurse</option>
              </Select>
              <Input label="Certification number" value={emtForm.certificationNo} onChange={(e) => setEmtForm({ ...emtForm, certificationNo: e.target.value })} />
              <Input label="EMT phone" value={emtForm.phone} onChange={(e) => setEmtForm({ ...emtForm, phone: e.target.value })} />
              <Select label="Assigned ambulance" value={emtForm.ambulanceId} onChange={(e) => setEmtForm({ ...emtForm, ambulanceId: e.target.value })}>
                <option value="">Unassigned</option>
                {ambulances.map((a) => <option key={a.id} value={a.id}>{a.vehicleNumber}{a.callSign ? ` (${a.callSign})` : ''}</option>)}
              </Select>
            </div>
            <Button loading={busy} disabled={!emtForm.fullName.trim()} onClick={() => void request('/emergency/emts', 'POST', {
              fullName: emtForm.fullName, role: emtForm.role, certificationNo: emtForm.certificationNo || undefined,
              phone: emtForm.phone || undefined, ambulanceId: emtForm.ambulanceId || undefined,
            }, 'EMT record saved')}>Add EMT</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'dispatch' ? (
        <Stack gap={12}>
          <Table>
            <TableHeader><TableRow><TableHead>Dispatch #</TableHead><TableHead>Ambulance / EMT</TableHead><TableHead>Patient</TableHead><TableHead>Pickup / drop</TableHead><TableHead>Status</TableHead><TableHead>Tracking</TableHead><TableHead>Handover</TableHead></TableRow></TableHeader>
            <TableBody>
              {dispatches.length === 0 ? <TableRow><TableCell colSpan={7}>No ambulance dispatches.</TableCell></TableRow> : null}
              {dispatches.map((d) => (
                <TableRow key={d.id}>
                  <TableCell>{d.dispatchNumber}<div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{d.callType} · {d.priority}</div></TableCell>
                  <TableCell>{ambulanceLabel(d.ambulanceId)} / {emtLabel(d.emtLeadId)}</TableCell>
                  <TableCell>{patientLabel(d.patientId)}</TableCell>
                  <TableCell>{d.pickupLocation ?? '—'} → {d.dropLocation ?? '—'}</TableCell>
                  <TableCell><Badge variant={['handover', 'arrived'].includes(d.status) ? 'success' : d.status === 'cancelled' ? 'neutral' : 'warning'}>{d.status}</Badge></TableCell>
                  <TableCell>{d.trackingLabel ?? '—'}{d.currentLat != null ? ` (${d.currentLat}, ${d.currentLng})` : ''}<div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{fmt(d.lastPingAt)}</div></TableCell>
                  <TableCell>{d.handoverId ? 'Received' : 'Pending'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="emergency:write:emergency">
            <h3 style={{ margin: '6px 0 0', fontSize: 14 }}>New dispatch</h3>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Select label="Ambulance" value={dispatchForm.ambulanceId} onChange={(e) => setDispatchForm({ ...dispatchForm, ambulanceId: e.target.value })}>
                <option value="">Choose ambulance</option>
                {ambulances.map((a) => <option key={a.id} value={a.id}>{a.vehicleNumber}{a.callSign ? ` (${a.callSign})` : ''} · {a.status}</option>)}
              </Select>
              <Select label="EMT lead" value={dispatchForm.emtLeadId} onChange={(e) => setDispatchForm({ ...dispatchForm, emtLeadId: e.target.value })}>
                <option value="">Optional EMT lead</option>
                {emts.map((x) => <option key={x.id} value={x.id}>{x.fullName} · {x.role}</option>)}
              </Select>
              <Select label="Call type" value={dispatchForm.callType} onChange={(e) => setDispatchForm({ ...dispatchForm, callType: e.target.value })}>
                <option value="emergency">Emergency</option><option value="interfacility">Interfacility</option><option value="event">Event</option><option value="patient_transport">Patient transport</option><option value="mortuary">Mortuary</option>
              </Select>
              <Select label="Priority" value={dispatchForm.priority} onChange={(e) => setDispatchForm({ ...dispatchForm, priority: e.target.value })}>
                <option value="routine">Routine</option><option value="urgent">Urgent</option><option value="critical">Critical</option>
              </Select>
              <Select label="ED registration" value={dispatchRegId} onChange={(e) => setDispatchRegId(e.target.value)}>
                <option value="">Optional registration</option>
                {registrations.map((r) => <option key={r.id} value={r.id}>{regLabel(r)}</option>)}
              </Select>
              <Input label="Pickup location" value={dispatchForm.pickupLocation} onChange={(e) => setDispatchForm({ ...dispatchForm, pickupLocation: e.target.value })} />
              <Input label="Drop location" value={dispatchForm.dropLocation} onChange={(e) => setDispatchForm({ ...dispatchForm, dropLocation: e.target.value })} />
              <Input label="Destination hospital" value={dispatchForm.destinationHospital} onChange={(e) => setDispatchForm({ ...dispatchForm, destinationHospital: e.target.value })} />
              <Input label="Requester name" value={dispatchForm.requesterName} onChange={(e) => setDispatchForm({ ...dispatchForm, requesterName: e.target.value })} />
              <Input label="Requester phone" value={dispatchForm.requesterPhone} onChange={(e) => setDispatchForm({ ...dispatchForm, requesterPhone: e.target.value })} />
            </div>
            <PatientPicker apiFetch={apiFetch} value={dispatchPatient} onSelect={setDispatchPatient} label="Patient (optional)" />
            <Button loading={busy} disabled={!dispatchForm.ambulanceId} onClick={() => void createDispatch()}>Dispatch ambulance</Button>

            <h3 style={{ margin: '6px 0 0', fontSize: 14 }}>Update dispatch status, tracking & handover</h3>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Select label="Dispatch" value={dispatchControlId} onChange={(e) => setDispatchControlId(e.target.value)}>
                <option value="">Choose dispatch</option>
                {dispatches.map((d) => <option key={d.id} value={d.id}>{d.dispatchNumber} · {ambulanceLabel(d.ambulanceId)} · {d.status}</option>)}
              </Select>
              <Select label="Status" value={dispatchStatus} onChange={(e) => setDispatchStatus(e.target.value)}>
                <option value="requested">Requested</option><option value="dispatched">Dispatched</option><option value="en_route">En route</option>
                <option value="on_scene">On scene</option><option value="transporting">Transporting</option><option value="arrived">Arrived</option>
                <option value="handover">Handover</option><option value="cancelled">Cancelled</option>
              </Select>
              <Input label="Tracking label" value={dispatchLocation.trackingLabel} onChange={(e) => setDispatchLocation({ ...dispatchLocation, trackingLabel: e.target.value })} />
              <Input label="Latitude" type="number" value={dispatchLocation.lat} onChange={(e) => setDispatchLocation({ ...dispatchLocation, lat: e.target.value })} />
              <Input label="Longitude" type="number" value={dispatchLocation.lng} onChange={(e) => setDispatchLocation({ ...dispatchLocation, lng: e.target.value })} />
            </div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              <Button loading={busy} disabled={!dispatchControlId} onClick={() => void updateDispatchStatus()}>Update status</Button>
              <Button variant="outline" loading={busy} disabled={!dispatchControlId} onClick={() => void pingDispatch()}>Ping location</Button>
            </div>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2, 1fr)', gap: 10 }}>
              <Input label="GCS at handover" type="number" value={dispatchHandover.gcs} onChange={(e) => setDispatchHandover({ ...dispatchHandover, gcs: e.target.value })} />
              <Input label="Mechanism at handover" value={dispatchHandover.mechanism} onChange={(e) => setDispatchHandover({ ...dispatchHandover, mechanism: e.target.value })} />
            </div>
            <Textarea label="Prehospital vitals at handover" value={dispatchHandover.prehospitalVitals} onChange={(e) => setDispatchHandover({ ...dispatchHandover, prehospitalVitals: e.target.value })} />
            <Textarea label="Interventions at handover" value={dispatchHandover.interventions} onChange={(e) => setDispatchHandover({ ...dispatchHandover, interventions: e.target.value })} />
            <Button loading={busy} disabled={!dispatchControlId} onClick={() => void recordDispatchHandover()}>Record handover</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'mlc' ? (
        <Stack gap={12}>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <Can anyOf="emergency:read:emergency">
              <Button size="sm" variant="outline" loading={busy} onClick={() => void printDoc('/emergency/mlc-register/print')}>Print MLC register</Button>
            </Can>
          </div>
          <Table>
            <TableHeader><TableRow><TableHead>MLC #</TableHead><TableHead>Patient</TableHead><TableHead>Incident / police station</TableHead><TableHead>FIR / officer</TableHead><TableHead>Age estimate</TableHead><TableHead>Informed</TableHead><TableHead>Status</TableHead><TableHead>Print</TableHead></TableRow></TableHeader>
            <TableBody>
              {mlcList.length === 0 ? <TableRow><TableCell colSpan={8}>No MLC records.</TableCell></TableRow> : null}
              {mlcList.map((m) => (
                <TableRow key={m.id}>
                  <TableCell>{m.mlcNumber ?? '—'}{m.admissionId ? <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>Adm {m.admissionId.slice(0, 8)}</div> : null}</TableCell>
                  <TableCell>{patientLabel(m.patientId)}</TableCell>
                  <TableCell>{m.incidentType ?? '—'}{m.policeStation ? ` — ${m.policeStation}` : ''}<div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{[m.policeOfficerName, m.policeOfficerPhone].filter(Boolean).join(' / ')}</div></TableCell>
                  <TableCell>{[m.firNumber, m.informedOfficer].filter(Boolean).join(' / ') || '—'}<div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{m.firCopyFileName ? `FIR copy: ${m.firCopyFileName}` : 'No FIR copy'}</div></TableCell>
                  <TableCell>{m.ageEstimationYears != null ? `${m.ageEstimationYears} y` : '—'}{m.ageEstimationBasis ? ` · ${m.ageEstimationBasis}` : ''}</TableCell>
                  <TableCell>{fmt(m.informedAt)}</TableCell>
                  <TableCell><Badge variant={m.status === 'closed' ? 'success' : 'warning'}>{m.status}</Badge></TableCell>
                  <TableCell>
                    <Can anyOf="emergency:read:emergency">
                      <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
                        <Button size="sm" variant="outline" loading={busy} onClick={() => void printDoc(`/emergency/mlc-records/${m.id}/intimation`)}>Intimation</Button>
                        <Button size="sm" variant="outline" loading={busy} onClick={() => void printDoc(`/emergency/mlc-records/${m.id}/injury-report/print`)}>Injury report</Button>
                        {m.firCopyFileName && apiFetchRaw ? (
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void printDoc(`/emergency/mlc-records/${m.id}/fir-copy`)}>FIR copy</Button>
                        ) : null}
                      </div>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="emergency:write:emergency">
            <Select label="ED registration" value={mlcRegId} onChange={(e) => setMlcRegId(e.target.value)}>
              <option value="">Select registration</option>
              {registrations.map((r) => <option key={r.id} value={r.id}>{regLabel(r)}</option>)}
            </Select>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="Incident type" value={mlcForm.incidentType} onChange={(e) => setMlcForm({ ...mlcForm, incidentType: e.target.value })} />
              <Input label="Police station" value={mlcForm.policeStation} onChange={(e) => setMlcForm({ ...mlcForm, policeStation: e.target.value })} />
              <Input label="Police station address" value={mlcForm.policeStationAddress} onChange={(e) => setMlcForm({ ...mlcForm, policeStationAddress: e.target.value })} />
              <Input label="Police officer name" value={mlcForm.policeOfficerName} onChange={(e) => setMlcForm({ ...mlcForm, policeOfficerName: e.target.value })} />
              <Input label="Police officer phone" value={mlcForm.policeOfficerPhone} onChange={(e) => setMlcForm({ ...mlcForm, policeOfficerPhone: e.target.value })} />
              <Input label="FIR number" value={mlcForm.firNumber} onChange={(e) => setMlcForm({ ...mlcForm, firNumber: e.target.value })} />
              <Input label="Informed officer" value={mlcForm.informedOfficer} onChange={(e) => setMlcForm({ ...mlcForm, informedOfficer: e.target.value })} />
              <Input label="Handed over to" value={mlcForm.handedOverTo} onChange={(e) => setMlcForm({ ...mlcForm, handedOverTo: e.target.value })} />
            </div>
            <div style={{ display: 'flex', gap: 14, flexWrap: 'wrap' }}>
              <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                <input type="checkbox" checked={mlcForm.informed} onChange={(e) => setMlcForm({ ...mlcForm, informed: e.target.checked })} /> Police informed
              </label>
              <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                <input type="checkbox" checked={mlcForm.samplesCollected} onChange={(e) => setMlcForm({ ...mlcForm, samplesCollected: e.target.checked })} /> Samples collected
              </label>
              <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                <input type="checkbox" checked={mlcForm.courtRequisition} onChange={(e) => setMlcForm({ ...mlcForm, courtRequisition: e.target.checked })} /> Court requisition
              </label>
            </div>
            <Textarea label="Injury description" value={mlcForm.injuryDescription} onChange={(e) => setMlcForm({ ...mlcForm, injuryDescription: e.target.value })} />
            <Button loading={busy} disabled={!mlcRegId} onClick={() => void createMlc()}>Create MLC record</Button>

            <h3 style={{ margin: '8px 0 0', fontSize: 14 }}>MLC record details (age estimation, injury report, FIR copy)</h3>
            <Select label="MLC record" value={mlcControlId} onChange={(e) => setMlcControlId(e.target.value)}>
              <option value="">Choose MLC record</option>
              {mlcList.map((m) => <option key={m.id} value={m.id}>{m.mlcNumber ?? m.id.slice(0, 8)} · {patientLabel(m.patientId)}</option>)}
            </Select>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="Estimated age (years)" type="number" value={ageForm.ageYears} onChange={(e) => setAgeForm({ ...ageForm, ageYears: e.target.value })} />
              <Input label="Age estimation basis" value={ageForm.basis} onChange={(e) => setAgeForm({ ...ageForm, basis: e.target.value })} placeholder="Dental, bone age, clinical" />
              <Input label="Age estimation notes" value={ageForm.notes} onChange={(e) => setAgeForm({ ...ageForm, notes: e.target.value })} />
            </div>
            <Button variant="outline" loading={busy} disabled={!mlcControlId} onClick={() => void saveAgeEstimation()}>Save age estimation</Button>
            <Textarea label="Injury report" value={injuryForm.injuryReport} onChange={(e) => setInjuryForm({ ...injuryForm, injuryReport: e.target.value })} />
            <Button variant="outline" loading={busy} disabled={!mlcControlId} onClick={() => void saveInjuryReport()}>Save injury report</Button>
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
              <div>
                <label style={{ display: 'block', fontSize: 13, marginBottom: 4 }}>FIR copy attachment</label>
                <input type="file" onChange={(e) => setFirFile(e.target.files?.[0] ?? null)} />
              </div>
              <Button variant="outline" loading={busy} disabled={!mlcControlId || !firFile} onClick={() => void uploadFirCopy()}>Attach FIR copy</Button>
            </div>
          </Can>
        </Stack>
      ) : null}

      {tab === 'brought_dead' ? (
        <Stack gap={12}>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <Can anyOf="emergency:read:emergency">
              <Button size="sm" variant="outline" loading={busy} onClick={() => void printDoc('/emergency/brought-dead/register/print')}>Print brought-dead register</Button>
            </Can>
          </div>
          <Table>
            <TableHeader><TableRow><TableHead>Declared</TableHead><TableHead>Type</TableHead><TableHead>Patient</TableHead><TableHead>Brought by / from</TableHead><TableHead>Police / MLC</TableHead><TableHead>Death certificate</TableHead><TableHead>MRD</TableHead><TableHead>Print</TableHead></TableRow></TableHeader>
            <TableBody>
              {broughtDeadList.length === 0 ? <TableRow><TableCell colSpan={8}>No brought-dead / DOA records.</TableCell></TableRow> : null}
              {broughtDeadList.map((b) => (
                <TableRow key={b.id}>
                  <TableCell>{fmt(b.declaredAt)}</TableCell>
                  <TableCell>{b.recordType}</TableCell>
                  <TableCell>{patientLabel(b.patientId)}</TableCell>
                  <TableCell>{[b.broughtByName, b.broughtFrom, b.broughtByPhone].filter(Boolean).join(' / ') || '—'}</TableCell>
                  <TableCell>{b.policeCase ? 'Police case' : 'No'}{b.mlcRecordId ? ` · MLC ${b.mlcRecordId.slice(0, 8)}` : ''}</TableCell>
                  <TableCell>{b.deathCertificateNumber ?? '—'}</TableCell>
                  <TableCell><Badge variant={b.mrdStatus === 'pending' ? 'warning' : 'success'}>{b.mrdStatus}</Badge><div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{b.mrdReference ?? ''}</div></TableCell>
                  <TableCell>
                    <Can anyOf="emergency:read:emergency">
                      <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
                        <Button size="sm" variant="outline" loading={busy} onClick={() => void printDoc(`/emergency/brought-dead/${b.id}/intimation`)}>Death intimation</Button>
                        {b.deathRegisterId ? (
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void printDoc(`/emergency/brought-dead/${b.id}/death-certificate`)}>Death certificate</Button>
                        ) : null}
                      </div>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="emergency:write:emergency">
            <h3 style={{ margin: '6px 0 0', fontSize: 14 }}>Record brought dead / DOA</h3>
            <PatientPicker apiFetch={apiFetch} value={bdPatient} onSelect={setBdPatient} label="Deceased patient" />
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Select label="ED registration (optional)" value={bdRegId} onChange={(e) => setBdRegId(e.target.value)}>
                <option value="">Create new ED registration if omitted</option>
                {registrations.map((r) => <option key={r.id} value={r.id}>{regLabel(r)}</option>)}
              </Select>
              <Select label="Record type" value={bdForm.recordType} onChange={(e) => setBdForm({ ...bdForm, recordType: e.target.value })}>
                <option value="brought_dead">Brought dead</option><option value="doa">Dead on arrival (DOA)</option><option value="died_in_ed">Died in ED</option>
              </Select>
              <Input label="Declared at" type="datetime-local" value={bdForm.declaredAt} onChange={(e) => setBdForm({ ...bdForm, declaredAt: e.target.value })} />
              <Input label="Brought by" value={bdForm.broughtByName} onChange={(e) => setBdForm({ ...bdForm, broughtByName: e.target.value })} />
              <Input label="Brought from" value={bdForm.broughtFrom} onChange={(e) => setBdForm({ ...bdForm, broughtFrom: e.target.value })} />
              <Input label="Brought by phone" value={bdForm.broughtByPhone} onChange={(e) => setBdForm({ ...bdForm, broughtByPhone: e.target.value })} />
              <Input label="Cause of death" value={bdForm.causeOfDeath} onChange={(e) => setBdForm({ ...bdForm, causeOfDeath: e.target.value })} />
              <Input label="Antecedent cause" value={bdForm.antecedentCause} onChange={(e) => setBdForm({ ...bdForm, antecedentCause: e.target.value })} />
              <Input label="Manner" value={bdForm.manner} onChange={(e) => setBdForm({ ...bdForm, manner: e.target.value })} />
              <Input label="Informant" value={bdForm.informant} onChange={(e) => setBdForm({ ...bdForm, informant: e.target.value })} />
              <Input label="Police station (if MLC)" value={bdForm.policeStation} onChange={(e) => setBdForm({ ...bdForm, policeStation: e.target.value })} />
              <Input label="FIR number (if MLC)" value={bdForm.firNumber} onChange={(e) => setBdForm({ ...bdForm, firNumber: e.target.value })} />
            </div>
            <div style={{ display: 'flex', gap: 14, flexWrap: 'wrap' }}>
              <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                <input type="checkbox" checked={bdForm.policeCase} onChange={(e) => setBdForm({ ...bdForm, policeCase: e.target.checked })} /> Police case / auto-open MLC
              </label>
              <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                <input type="checkbox" checked={bdForm.notifyMrd} onChange={(e) => setBdForm({ ...bdForm, notifyMrd: e.target.checked })} /> Notify MRD
              </label>
            </div>
            <Textarea label="Brought-dead notes" value={bdForm.notes} onChange={(e) => setBdForm({ ...bdForm, notes: e.target.value })} />
            <Button loading={busy} disabled={!bdPatient && !bdRegId} onClick={() => void createBroughtDead()}>Create brought-dead record</Button>

            <h3 style={{ margin: '8px 0 0', fontSize: 14 }}>MRD notification</h3>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Select label="Brought-dead record" value={bdControlId} onChange={(e) => setBdControlId(e.target.value)}>
                <option value="">Choose record</option>
                {broughtDeadList.map((b) => <option key={b.id} value={b.id}>{patientLabel(b.patientId)} · {fmt(b.declaredAt)}</option>)}
              </Select>
              <Select label="MRD status" value={mrdForm.mrdStatus} onChange={(e) => setMrdForm({ ...mrdForm, mrdStatus: e.target.value })}>
                <option value="pending">Pending</option><option value="notified">Notified</option><option value="received">Received</option>
              </Select>
              <Input label="MRD reference" value={mrdForm.mrdReference} onChange={(e) => setMrdForm({ ...mrdForm, mrdReference: e.target.value })} />
            </div>
            <Button variant="outline" loading={busy} disabled={!bdControlId} onClick={() => void updateMrd()}>Update MRD</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'protocols' ? (
        <Stack gap={12}>
          <h3 style={{ margin: 0, fontSize: 14 }}>Indian emergency protocols</h3>
          <div style={{ display: 'grid', gap: 10 }}>
            {protocols.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No emergency protocols seeded.</span> : null}
            {protocols.map((p) => (
              <div key={p.id} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, flexWrap: 'wrap' }}>
                  <strong>{p.name}</strong>
                  <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{p.code} · {p.category ?? 'general'}{p.linkedOrderSetCode ? ` · order set ${p.linkedOrderSetCode}` : ''}</span>
                </div>
                <div style={{ fontSize: 13, marginTop: 4 }}>{p.summary}</div>
                <pre style={{ whiteSpace: 'pre-wrap', fontFamily: 'inherit', fontSize: 13, margin: '8px 0 0' }}>{p.steps}</pre>
                {p.stockKeywords ? <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginTop: 6 }}>Stock watch: {p.stockKeywords}</div> : null}
              </div>
            ))}
          </div>
          <Can anyOf="emergency:write:emergency">
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2, 1fr)', gap: 10 }}>
              <Select label="Protocol" value={protocolId} onChange={(e) => setProtocolId(e.target.value)}>
                <option value="">Choose protocol</option>
                {protocols.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
              </Select>
              <Select label="ED registration" value={protocolRegId} onChange={(e) => setProtocolRegId(e.target.value)}>
                <option value="">Optional registration</option>
                {registrations.map((r) => <option key={r.id} value={r.id}>{regLabel(r)}</option>)}
              </Select>
              <Select label="ED encounter (mapped to core encounter for orders)" value={protocolEncounterId} onChange={(e) => setProtocolEncounterId(e.target.value)}>
                <option value="">No encounter selected</option>
                {encounters.map((e) => <option key={e.id} value={e.id}>{patientLabel(e.patientId)} · {e.chiefComplaint}</option>)}
              </Select>
              <Input label="Protocol notes" value={protocolNotes} onChange={(e) => setProtocolNotes(e.target.value)} />
            </div>
            <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
              The server resolves the ED encounter to its core clinical encounter before applying the linked order set.
            </span>
            <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
              <input type="checkbox" checked={protocolApplyOrders} onChange={(e) => setProtocolApplyOrders(e.target.checked)} /> Apply linked clinical order set to the encounter
            </label>
            <Button loading={busy} disabled={!protocolId} onClick={() => void applyProtocol()}>Apply protocol</Button>
            <Table>
              <TableHeader><TableRow><TableHead>Patient</TableHead><TableHead>Protocol</TableHead><TableHead>Order set</TableHead><TableHead>Orders placed</TableHead><TableHead>Applied</TableHead></TableRow></TableHeader>
              <TableBody>
                {protocolApps.length === 0 ? <TableRow><TableCell colSpan={5}>No protocol applications yet.</TableCell></TableRow> : null}
                {protocolApps.map((a) => (
                  <TableRow key={a.id}>
                    <TableCell>{patientLabel(a.patientId)}</TableCell>
                    <TableCell>{protocols.find((p) => p.id === a.protocolId)?.name ?? '—'}</TableCell>
                    <TableCell>{a.linkedOrderSetCode ?? '—'}</TableCell><TableCell>{a.ordersPlaced}</TableCell><TableCell>{fmt(a.appliedAt)}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </Can>
        </Stack>
      ) : null}

      {tab === 'checks' ? (
        <Stack gap={12}>
          <h3 style={{ margin: 0, fontSize: 14 }}>Anti-snake venom / anti-rabies stock alerts</h3>
          <Table>
            <TableHeader><TableRow><TableHead>Alert</TableHead><TableHead>Drug</TableHead><TableHead>On hand / threshold</TableHead><TableHead>Status</TableHead><TableHead /></TableRow></TableHeader>
            <TableBody>
              {stockAlerts.length === 0 ? <TableRow><TableCell colSpan={5}>No low-stock alerts for anti-snake venom or anti-rabies stock.</TableCell></TableRow> : null}
              {stockAlerts.map((a) => (
                <TableRow key={a.alertKey}>
                  <TableCell>{a.alertType.replace('_', ' ')}</TableCell>
                  <TableCell>{a.drugName ?? '—'}</TableCell>
                  <TableCell>{a.quantityOnHand} / {a.reorderLevel}</TableCell>
                  <TableCell><Badge variant={a.status === 'acknowledged' ? 'success' : 'critical'}>{a.status}</Badge></TableCell>
                  <TableCell>
                    <Can anyOf="emergency:write:emergency">
                      {a.status !== 'acknowledged' ? (
                        <Button size="sm" variant="outline" loading={busy} onClick={() => void ackAlert(a)}>Acknowledge</Button>
                      ) : null}
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <h3 style={{ margin: 0, fontSize: 14 }}>Emergency tray & defibrillator checks</h3>
          <Table>
            <TableHeader><TableRow><TableHead>Equipment</TableHead><TableHead>Type / location</TableHead><TableHead>Status</TableHead><TableHead>Checked</TableHead><TableHead>Next due</TableHead><TableHead>Findings / action</TableHead></TableRow></TableHeader>
            <TableBody>
              {equipmentChecks.length === 0 ? <TableRow><TableCell colSpan={6}>No equipment checks recorded.</TableCell></TableRow> : null}
              {equipmentChecks.map((c) => (
                <TableRow key={c.id}>
                  <TableCell>{c.equipmentName}</TableCell><TableCell>{c.equipmentType.replace('_', ' ')}{c.location ? ` · ${c.location}` : ''}</TableCell>
                  <TableCell><Badge variant={c.overdue || c.status !== 'ok' ? 'critical' : 'success'}>{c.overdue ? 'overdue' : c.status}</Badge></TableCell>
                  <TableCell>{fmt(c.checkedAt)}</TableCell><TableCell>{fmt(c.nextDueAt)}</TableCell>
                  <TableCell>{[c.findings, c.correctiveAction].filter(Boolean).join(' / ') || c.checklistItems || '—'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="emergency:write:emergency">
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Select label="Equipment type" value={equipmentForm.equipmentType} onChange={(e) => setEquipmentForm({ ...equipmentForm, equipmentType: e.target.value })}>
                <option value="emergency_tray">Emergency tray</option><option value="defibrillator">Defibrillator</option>
                <option value="crash_cart">Crash cart</option><option value="airway_trolley">Airway trolley</option>
              </Select>
              <Input label="Equipment name" value={equipmentForm.equipmentName} onChange={(e) => setEquipmentForm({ ...equipmentForm, equipmentName: e.target.value })} />
              <Input label="Location" value={equipmentForm.location} onChange={(e) => setEquipmentForm({ ...equipmentForm, location: e.target.value })} />
              <Select label="Check status" value={equipmentForm.status} onChange={(e) => setEquipmentForm({ ...equipmentForm, status: e.target.value })}>
                <option value="ok">OK</option><option value="issue">Issue found</option><option value="overdue">Overdue</option>
              </Select>
              <Input label="Next due" type="datetime-local" value={equipmentForm.nextDueAt} onChange={(e) => setEquipmentForm({ ...equipmentForm, nextDueAt: e.target.value })} />
              <Input label="Findings" value={equipmentForm.findings} onChange={(e) => setEquipmentForm({ ...equipmentForm, findings: e.target.value })} />
              <Input label="Corrective action" value={equipmentForm.correctiveAction} onChange={(e) => setEquipmentForm({ ...equipmentForm, correctiveAction: e.target.value })} />
            </div>
            <Textarea label="Checklist items" value={equipmentForm.checklistItems} onChange={(e) => setEquipmentForm({ ...equipmentForm, checklistItems: e.target.value })} placeholder="Laryngoscope, ET tubes, suction, defib pads, battery, drugs" />
            <Button loading={busy} disabled={!equipmentForm.equipmentName.trim()} onClick={() => void addEquipmentCheck()}>Record equipment check</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'schemes' ? (
        <Stack gap={12}>
          <h3 style={{ margin: 0, fontSize: 14 }}>Emergency cashless / free treatment (PM-JAY, state schemes)</h3>
          <Table>
            <TableHeader><TableRow><TableHead>Patient</TableHead><TableHead>Scheme</TableHead><TableHead>Package / beneficiary</TableHead><TableHead>Requested / approved</TableHead><TableHead>Status</TableHead><TableHead /></TableRow></TableHeader>
            <TableBody>
              {cashlessList.length === 0 ? <TableRow><TableCell colSpan={6}>No cashless authorizations.</TableCell></TableRow> : null}
              {cashlessList.map((c) => (
                <TableRow key={c.id}>
                  <TableCell>{patientLabel(c.patientId)}</TableCell>
                  <TableCell>{c.schemeType}{c.schemeName ? ` — ${c.schemeName}` : ''}</TableCell>
                  <TableCell>{[c.packageCode, c.packageName, c.beneficiaryId].filter(Boolean).join(' / ') || '—'}</TableCell>
                  <TableCell>₹{c.requestedAmountInr}{c.approvedAmountInr != null ? ` / ₹${c.approvedAmountInr}` : ''}</TableCell>
                  <TableCell><Badge variant={c.status === 'approved' ? 'success' : c.status === 'rejected' ? 'critical' : 'warning'}>{c.status}</Badge></TableCell>
                  <TableCell>
                    <Can anyOf="emergency:write:emergency">
                      {c.status === 'requested' || c.status === 'queried' ? (
                        <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void decideCashless(c.id, 'approved', c.requestedAmountInr)}>Approve</Button>
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void decideCashless(c.id, 'rejected', c.requestedAmountInr)}>Reject</Button>
                        </div>
                      ) : null}
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <h3 style={{ margin: 0, fontSize: 14 }}>Emergency deposit waivers</h3>
          <Table>
            <TableHeader><TableRow><TableHead>Patient</TableHead><TableHead>Type / reason</TableHead><TableHead>Amount</TableHead><TableHead>Status</TableHead><TableHead /></TableRow></TableHeader>
            <TableBody>
              {waivers.length === 0 ? <TableRow><TableCell colSpan={5}>No deposit waivers.</TableCell></TableRow> : null}
              {waivers.map((w) => (
                <TableRow key={w.id}>
                  <TableCell>{patientLabel(w.patientId)}</TableCell>
                  <TableCell>{w.waiverType}{w.reason ? ` — ${w.reason}` : ''}</TableCell>
                  <TableCell>₹{w.amountInr}</TableCell>
                  <TableCell><Badge variant={w.status === 'approved' ? 'success' : w.status === 'rejected' ? 'critical' : 'warning'}>{w.status}</Badge></TableCell>
                  <TableCell>
                    <Can anyOf="emergency:write:emergency">
                      {w.status === 'requested' ? (
                        <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void decideWaiver(w.id, 'approved')}>Approve</Button>
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void decideWaiver(w.id, 'rejected')}>Reject</Button>
                        </div>
                      ) : null}
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="emergency:write:emergency">
            <PatientPicker apiFetch={apiFetch} value={schemePatient} onSelect={setSchemePatient} label="Patient for scheme / waiver" />
            <Select label="ED registration (optional)" value={schemeRegId} onChange={(e) => setSchemeRegId(e.target.value)}>
              <option value="">Optional registration</option>
              {registrations.map((r) => <option key={r.id} value={r.id}>{regLabel(r)}</option>)}
            </Select>
            <h4 style={{ margin: '4px 0 0', fontSize: 13 }}>New cashless authorization</h4>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Select label="Scheme type" value={cashlessForm.schemeType} onChange={(e) => setCashlessForm({ ...cashlessForm, schemeType: e.target.value })}>
                <option value="pmjay">PM-JAY</option><option value="state_scheme">State scheme</option><option value="cghs">CGHS</option>
                <option value="esic">ESIC</option><option value="other">Other</option>
              </Select>
              <Input label="Scheme name" value={cashlessForm.schemeName} onChange={(e) => setCashlessForm({ ...cashlessForm, schemeName: e.target.value })} />
              <Input label="Scheme code" value={cashlessForm.schemeCode} onChange={(e) => setCashlessForm({ ...cashlessForm, schemeCode: e.target.value })} />
              <Input label="Beneficiary / PM-JAY ID" value={cashlessForm.beneficiaryId} onChange={(e) => setCashlessForm({ ...cashlessForm, beneficiaryId: e.target.value })} />
              <Input label="Package code" value={cashlessForm.packageCode} onChange={(e) => setCashlessForm({ ...cashlessForm, packageCode: e.target.value })} />
              <Input label="Package name" value={cashlessForm.packageName} onChange={(e) => setCashlessForm({ ...cashlessForm, packageName: e.target.value })} />
              <Input label="Pre-auth reference" value={cashlessForm.preauthReference} onChange={(e) => setCashlessForm({ ...cashlessForm, preauthReference: e.target.value })} />
              <Input label="Requested amount (INR)" type="number" value={cashlessForm.requestedAmountInr} onChange={(e) => setCashlessForm({ ...cashlessForm, requestedAmountInr: e.target.value })} />
              <Input label="Documents / notes" value={cashlessForm.documentsNotes} onChange={(e) => setCashlessForm({ ...cashlessForm, documentsNotes: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!schemePatient && !schemeRegId} onClick={() => void createCashless()}>Request cashless authorization</Button>

            <h4 style={{ margin: '4px 0 0', fontSize: 13 }}>New emergency deposit waiver</h4>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="Waiver amount (INR)" type="number" value={waiverForm.amountInr} onChange={(e) => setWaiverForm({ ...waiverForm, amountInr: e.target.value })} />
              <Select label="Waiver type" value={waiverForm.waiverType} onChange={(e) => setWaiverForm({ ...waiverForm, waiverType: e.target.value })}>
                <option value="emergency_free_treatment">Emergency free treatment</option><option value="cashless_scheme">Cashless scheme</option>
                <option value="indigent">Indigent patient</option><option value="other">Other</option>
              </Select>
              <Select label="Linked cashless authorization" value={waiverForm.linkedCashlessId} onChange={(e) => setWaiverForm({ ...waiverForm, linkedCashlessId: e.target.value })}>
                <option value="">None</option>
                {cashlessList.map((c) => <option key={c.id} value={c.id}>{c.schemeType} · {patientLabel(c.patientId)} · {c.status}</option>)}
              </Select>
              <Input label="Waiver reason" value={waiverForm.reason} onChange={(e) => setWaiverForm({ ...waiverForm, reason: e.target.value })} />
              <Input label="Waiver notes" value={waiverForm.notes} onChange={(e) => setWaiverForm({ ...waiverForm, notes: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!schemePatient && !schemeRegId} onClick={() => void createWaiver()}>Request deposit waiver</Button>
          </Can>
        </Stack>
      ) : null}
    </ContentPanel>
  );
}
