'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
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
import type { BadgeVariant, StatusTone } from '@squamed/ui';
import { useOptionalAuth } from '@squamed/auth';
import { Can } from '@/components/can';
import { StaffPicker, type StaffOption } from '@/components/staff-picker';
import { useApi } from '../../../lib/use-api';
import { statusLabel } from '@/lib/labels';
import { IndiaClinicalPanel } from './IndiaClinicalPanel';
import { PrescriptionPrintSheet, type PrescriptionPrint } from './PrescriptionPrintSheet';

const TABS = ['Overview', 'Vitals', 'History', 'Note', 'Orders', 'Order sets', 'Rx', 'Procedures', 'Referrals', 'India', 'Safety'];

const orderStatusVariants: Record<string, BadgeVariant> = {
  pending: 'warning',
  'in-progress': 'information',
  completed: 'success',
  cancelled: 'critical',
};

interface PatientSummary {
  id: string | null;
  mrn: string | null;
  firstName: string | null;
  lastName: string | null;
  dateOfBirth: string | null;
  gender: string | null;
  phone: string | null;
}

interface EncounterView {
  id: string | null;
  patientId: string;
  status: string;
  reason: string | null;
  chiefComplaint: string | null;
  startedAt: string | null;
  endedAt: string | null;
}

interface VitalSign {
  id: string | null;
  patientId: string;
  bloodPressureSystolic: number | null;
  bloodPressureDiastolic: number | null;
  heartRate: number | null;
  temperatureC: number | null;
  spo2Percent: number | null;
  weightKg: number | null;
  heightCm: number | null;
  bmi: number | null;
  recordedAt: string | null;
}

interface ClinicalNote {
  id: string | null;
  noteType: string;
  title: string | null;
  subjective: string | null;
  objective: string | null;
  assessment: string | null;
  plan: string | null;
  isSigned: boolean;
  signedAt: string | null;
  signatureMethod: string | null;
  createdAt: string | null;
}

interface Diagnosis {
  id: string | null;
  code: string;
  name: string;
  type: string;
  system: string;
}

interface OrderEntry {
  id: string | null;
  orderType: string;
  orderCode: string | null;
  orderName: string;
  status: string;
  linkedOrderId?: string | null;
}

interface TriageSummary {
  esiLevel: number | null;
  triageCategory: string | null;
  priority: string;
  status: string;
  arrivalMode: string;
  presentingComplaint: string | null;
  painScale: number | null;
}

interface PatientContext {
  openEncounterId: string | null;
  openEncounterType: string | null;
  activeVisitId: string | null;
  visitNumber: string | null;
  activeToken: string | null;
  tokenQueueType: string | null;
  tokenStatus: string | null;
  triage: TriageSummary | null;
}

interface Prescription {
  id: string | null;
  drugName: string;
  genericName?: string | null;
  brandName?: string | null;
  scheduleClass?: string | null;
  dose: string | null;
  frequency: string | null;
  frequencyCode?: string | null;
  route: string | null;
  duration: string | null;
  quantity: number | null;
  status: string;
  overrideReason: string | null;
  allergyStatus: string | null;
  indication?: string | null;
  durationDays?: number | null;
  highAlert?: boolean;
  chemo?: boolean;
  prescriberRegistration?: string | null;
  prescriberQualification?: string | null;
}

interface FormularyDrug {
  id: string | null;
  code: string;
  name: string;
  genericName: string | null;
  brandName: string | null;
  strength: string | null;
  form: string | null;
  route: string | null;
  scheduleClass: string;
  aliases: string[];
  isAntibiotic: boolean;
  restrictedAntibiotic: boolean;
  isHighAlert: boolean;
  isChemo: boolean;
  matchReason: string | null;
}

interface ProcedureEntry {
  id: string | null;
  procedureCode: string | null;
  procedureName: string;
  status: string;
  performedAt: string | null;
  notes: string | null;
}

interface Referral {
  id: string | null;
  toSpecialty: string | null;
  targetFacility: string | null;
  reason: string;
  urgency: string;
  status: string;
}

interface NoteTemplate {
  id: string | null;
  specialty: string;
  name: string;
  subjectiveTemplate: string | null;
  objectiveTemplate: string | null;
  assessmentTemplate: string | null;
  planTemplate: string | null;
}

interface EncounterDetail {
  encounter: EncounterView;
  latestVitals: VitalSign | null;
  notes: ClinicalNote[];
  diagnoses: Diagnosis[];
  orders: OrderEntry[];
  prescriptions: Prescription[];
  procedures: ProcedureEntry[];
  referrals: Referral[];
}

interface Notice {
  tone: StatusTone;
  label: string;
}

interface ProblemItem {
  id: string | null;
  code: string | null;
  description: string;
  status: string;
  priority: string;
  onsetDate: string | null;
}

interface HistoryItem {
  id: string | null;
  historyType: string;
  category: string | null;
  description: string;
  status: string;
  source: string;
}

interface ImmunizationItem {
  id: string | null;
  vaccineName: string;
  doseNumber: number;
  dueDate: string;
  administeredDate: string | null;
  status: string;
}

interface GrowthItem {
  visitDate: string;
  ageMonths: number | null;
  weightKg: number | null;
  heightCm: number | null;
  bmi: number | null;
  growthStatus: string | null;
}

interface ContextSummary {
  patientId: string;
  problems: ProblemItem[];
  histories: HistoryItem[];
  immunizations: ImmunizationItem[];
  growth: GrowthItem[];
}

interface OrderSetItem {
  id?: string | null;
  orderType: string;
  orderCode: string | null;
  orderName: string;
  defaultPriority: string;
  defaultInstructions: string | null;
}

interface OrderSetTemplate {
  id: string | null;
  code: string;
  name: string;
  description: string | null;
  category: string | null;
  items: OrderSetItem[];
}

interface PathwayTemplate {
  id: string | null;
  code: string;
  name: string;
  description: string | null;
  conditionName: string | null;
  steps: Array<{ orderType: string; orderCode?: string | null; orderName: string; priority?: string | null }>;
}

interface SmartSuggestion {
  source: string;
  orderType: string;
  orderCode: string | null;
  orderName: string;
  priority: string;
  detail: string | null;
}

interface CdsFinding {
  type: string;
  severity: string;
  drugA: string | null;
  drugB: string | null;
  message: string;
}

interface CdsResult {
  findings: CdsFinding[];
  highestSeverity: string;
  renalAdjustments: Array<{ drugCode: string; adjustmentRequired: boolean; message: string }>;
  paediatricDoses: Array<{ drugCode: string; message: string }>;
}

interface AuditItem {
  id: string | null;
  reviewType: string;
  title: string;
  criteria: string | null;
  findings: string | null;
  recommendations: string | null;
  outcome: string;
  score: number | null;
}

function fullName(patient: PatientSummary): string {
  return [patient.firstName, patient.lastName].filter(Boolean).join(' ') || 'Unnamed patient';
}

function displayNumber(value: number | null | undefined): string {
  return value !== null && value !== undefined ? String(value) : '—';
}

function formatDateTime(value: string | null | undefined): string {
  if (!value) return '—';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

export default function ConsultBoardPage() {
  const { apiFetch, isReady } = useApi();
  const auth = useOptionalAuth();
  const permissions = auth?.user?.permissions ?? [];
  const canWriteEncounter = permissions.length === 0 || permissions.includes('encounter:write:encounter');
  const [query, setQuery] = useState('');
  const [results, setResults] = useState<PatientSummary[]>([]);
  const [searching, setSearching] = useState(false);
  const [selectedPatient, setSelectedPatient] = useState<PatientSummary | null>(null);
  const [patientCtx, setPatientCtx] = useState<PatientContext | null>(null);
  const [allergyBlocked, setAllergyBlocked] = useState(false);
  const [recordingNka, setRecordingNka] = useState(false);
  const [encounterId, setEncounterId] = useState<string | null>(null);
  const [detail, setDetail] = useState<EncounterDetail | null>(null);
  const [vitalsHistory, setVitalsHistory] = useState<VitalSign[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<Notice | null>(null);
  const [tab, setTab] = useState('Overview');

  const [vitalsOpen, setVitalsOpen] = useState(false);
  const [savingVitals, setSavingVitals] = useState(false);
  const [admissionOpen, setAdmissionOpen] = useState(false);
  const [admissionReason, setAdmissionReason] = useState('');
  const [requestingAdmission, setRequestingAdmission] = useState(false);
  const [vitals, setVitals] = useState({
    heartRate: '',
    bloodPressureSystolic: '',
    bloodPressureDiastolic: '',
    temperatureC: '',
    spo2Percent: '',
    weightKg: '',
    heightCm: '',
  });

  const [soap, setSoap] = useState({ subjective: '', objective: '', assessment: '', plan: '' });
  const [savingNote, setSavingNote] = useState(false);

  const [orderOpen, setOrderOpen] = useState(false);
  const [savingOrder, setSavingOrder] = useState(false);
  const [orderForm, setOrderForm] = useState({ orderType: 'lab', orderCode: '', orderName: '' });

  const [rxOpen, setRxOpen] = useState(false);
  const [savingRx, setSavingRx] = useState(false);
  const [rxWarnRequired, setRxWarnRequired] = useState(false);
  const [rxForm, setRxForm] = useState({
    drugId: '',
    drugName: '',
    genericName: '',
    brandName: '',
    scheduleClass: '',
    dose: '',
    frequency: '',
    frequencyCode: '',
    route: 'oral',
    duration: '',
    quantity: '',
    indication: '',
    durationDays: '',
    followUpDate: '',
    followUpAdvice: '',
    overrideReason: '',
  });
  const [rxSecondChecker, setRxSecondChecker] = useState<StaffOption | null>(null);
  const [formularyQuery, setFormularyQuery] = useState('');
  const [formularyResults, setFormularyResults] = useState<FormularyDrug[]>([]);
  const [formularyLoading, setFormularyLoading] = useState(false);
  const [printData, setPrintData] = useState<PrescriptionPrint | null>(null);

  const [procedureOpen, setProcedureOpen] = useState(false);
  const [savingProcedure, setSavingProcedure] = useState(false);
  const [procedureForm, setProcedureForm] = useState({ procedureCode: '', procedureName: '', status: 'completed', notes: '' });

  const [referralOpen, setReferralOpen] = useState(false);
  const [savingReferral, setSavingReferral] = useState(false);
  const [referralForm, setReferralForm] = useState({ toSpecialty: '', targetFacility: '', reason: '', urgency: 'routine' });

  const [templates, setTemplates] = useState<NoteTemplate[]>([]);
  const [signOpen, setSignOpen] = useState(false);
  const [signing, setSigning] = useState(false);
  const [pendingNoteId, setPendingNoteId] = useState<string | null>(null);
  const [signPin, setSignPin] = useState('');

  const [completing, setCompleting] = useState(false);
  const [followUpOpen, setFollowUpOpen] = useState(false);
  const [followUpBusy, setFollowUpBusy] = useState(false);
  const [followUpForm, setFollowUpForm] = useState({ followUpDate: '', followUpAdvice: '', slotId: '' });
  const autoLoadedPatientRef = useRef<string | null>(null);

  // G5 + M1/M2 clinical safety context, order sets, CPOE CDS and audits.
  const [contextSummary, setContextSummary] = useState<ContextSummary | null>(null);
  const [orderSets, setOrderSets] = useState<OrderSetTemplate[]>([]);
  const [pathways, setPathways] = useState<PathwayTemplate[]>([]);
  const [problemForm, setProblemForm] = useState({ code: '', description: '', priority: 'primary' });
  const [historyForm, setHistoryForm] = useState({ historyType: 'medical', category: '', description: '' });
  const [smartQuery, setSmartQuery] = useState('');
  const [smartResults, setSmartResults] = useState<SmartSuggestion[]>([]);
  const [cdsForm, setCdsForm] = useState({ drugNames: '', doseMgPerDay: '' });
  const [cdsResult, setCdsResult] = useState<CdsResult | null>(null);
  const [audits, setAudits] = useState<AuditItem[]>([]);
  const [auditForm, setAuditForm] = useState({ reviewType: 'audit', title: '', criteria: '' });
  const [safetyBusy, setSafetyBusy] = useState(false);

  const loadContext = useCallback(
    async (patientId: string) => {
      try {
        const data = await apiFetch<ContextSummary>(`/clinical-safety/patients/${patientId}/context-summary`);
        setContextSummary(data ?? null);
      } catch {
        setContextSummary(null);
      }
    },
    [apiFetch],
  );

  const loadOrderTemplates = useCallback(async () => {
    try {
      const [sets, paths] = await Promise.all([
        apiFetch<OrderSetTemplate[]>('/clinical-safety/order-sets'),
        apiFetch<PathwayTemplate[]>('/clinical-safety/pathways'),
      ]);
      setOrderSets(Array.isArray(sets) ? sets : []);
      setPathways(Array.isArray(paths) ? paths : []);
    } catch (e) {
      setOrderSets([]);
      setPathways([]);
      setError(e instanceof Error ? e.message : 'Failed to load order sets');
    }
  }, [apiFetch]);

  const loadAudits = useCallback(async () => {
    try {
      const rows = await apiFetch<AuditItem[]>('/clinical-safety/audits');
      setAudits(Array.isArray(rows) ? rows : []);
    } catch (e) {
      setAudits([]);
      setError(e instanceof Error ? e.message : 'Failed to load audits');
    }
  }, [apiFetch]);

  useEffect(() => {
    void loadOrderTemplates();
  }, [loadOrderTemplates]);

  // Deep link from the patient chart: /consult?patientId=<id> loads the patient and resumes/starts the encounter.
  useEffect(() => {
    if (!isReady) return;
    const linkedPatientId = new URLSearchParams(window.location.search).get('patientId');
    if (!linkedPatientId || autoLoadedPatientRef.current === linkedPatientId) return;
    autoLoadedPatientRef.current = linkedPatientId;
    void (async () => {
      try {
        const patient = await apiFetch<PatientSummary>(`/patients/${encodeURIComponent(linkedPatientId)}`);
        if (patient?.id) await startEncounter(patient);
      } catch (e) {
        setError(e instanceof Error ? e.message : 'Failed to load the linked patient');
      }
    })();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [apiFetch, isReady]);

  useEffect(() => {
    if (selectedPatient?.id) {
      void loadContext(selectedPatient.id);
      void loadAudits();
    }
  }, [selectedPatient, loadContext, loadAudits]);

  async function saveProblem() {
    if (!selectedPatient?.id || !problemForm.description.trim()) return;
    setSafetyBusy(true);
    setError(null);
    try {
      await apiFetch(`/clinical-safety/patients/${selectedPatient.id}/problems`, {
        method: 'POST',
        body: JSON.stringify({
          code: problemForm.code || undefined,
          description: problemForm.description,
          priority: problemForm.priority,
          encounterId: encounterId ?? undefined,
        }),
      });
      setProblemForm({ code: '', description: '', priority: 'primary' });
      setNotice({ tone: 'success', label: 'Problem added' });
      await loadContext(selectedPatient.id);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to add problem');
    } finally {
      setSafetyBusy(false);
    }
  }

  async function resolveProblem(id: string) {
    if (!selectedPatient?.id) return;
    setSafetyBusy(true);
    try {
      await apiFetch(`/clinical-safety/problems/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status: 'resolved' }) });
      await loadContext(selectedPatient.id);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to resolve problem');
    } finally {
      setSafetyBusy(false);
    }
  }

  async function saveHistory() {
    if (!selectedPatient?.id || !historyForm.description.trim()) return;
    setSafetyBusy(true);
    setError(null);
    try {
      await apiFetch(`/clinical-safety/patients/${selectedPatient.id}/history`, {
        method: 'POST',
        body: JSON.stringify({
          historyType: historyForm.historyType,
          category: historyForm.category || undefined,
          description: historyForm.description,
        }),
      });
      setHistoryForm({ historyType: historyForm.historyType, category: '', description: '' });
      setNotice({ tone: 'success', label: 'History saved' });
      await loadContext(selectedPatient.id);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save history');
    } finally {
      setSafetyBusy(false);
    }
  }

  async function applyOrderSet(id: string) {
    if (!encounterId) return;
    setSafetyBusy(true);
    setError(null);
    try {
      await apiFetch(`/clinical-safety/order-sets/${id}/apply`, { method: 'POST', body: JSON.stringify({ encounterId }) });
      setNotice({ tone: 'success', label: 'Order set applied to encounter' });
      await loadDetail(encounterId);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to apply order set');
    } finally {
      setSafetyBusy(false);
    }
  }

  async function applyPathway(id: string) {
    if (!encounterId) return;
    setSafetyBusy(true);
    setError(null);
    try {
      await apiFetch(`/clinical-safety/pathways/${id}/apply`, { method: 'POST', body: JSON.stringify({ encounterId }) });
      setNotice({ tone: 'success', label: 'Pathway applied to encounter' });
      await loadDetail(encounterId);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to apply pathway');
    } finally {
      setSafetyBusy(false);
    }
  }

  async function searchSmartOrders() {
    if (smartQuery.trim().length < 2) return setSmartResults([]);
    try {
      const rows = await apiFetch<SmartSuggestion[]>(`/clinical-safety/cpoe/smart-search?query=${encodeURIComponent(smartQuery.trim())}`);
      setSmartResults(Array.isArray(rows) ? rows : []);
    } catch {
      setSmartResults([]);
    }
  }

  async function runCdsCheck() {
    if (!selectedPatient?.id) return;
    setSafetyBusy(true);
    setError(null);
    try {
      const drugNames = cdsForm.drugNames
        .split(',')
        .map((name) => name.trim())
        .filter(Boolean);
      const result = await apiFetch<CdsResult>('/medication-safety/cpoe-check', {
        method: 'POST',
        body: JSON.stringify({
          patientId: selectedPatient.id,
          drugNames,
          doseMgPerDay: cdsForm.doseMgPerDay !== '' ? Number(cdsForm.doseMgPerDay) : undefined,
        }),
      });
      setCdsResult(result ?? null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'CDS check failed');
    } finally {
      setSafetyBusy(false);
    }
  }

  async function createAudit() {
    if (!auditForm.title.trim()) return;
    setSafetyBusy(true);
    setError(null);
    try {
      await apiFetch('/clinical-safety/audits', {
        method: 'POST',
        body: JSON.stringify({
          reviewType: auditForm.reviewType,
          title: auditForm.title,
          criteria: auditForm.criteria || undefined,
          patientId: selectedPatient?.id ?? undefined,
          encounterId: encounterId ?? undefined,
        }),
      });
      setAuditForm({ reviewType: 'audit', title: '', criteria: '' });
      setNotice({ tone: 'success', label: 'Audit case created' });
      await loadAudits();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to create audit');
    } finally {
      setSafetyBusy(false);
    }
  }

  async function completeAudit(id: string) {
    setSafetyBusy(true);
    try {
      await apiFetch(`/clinical-safety/audits/${id}/complete`, {
        method: 'PATCH',
        body: JSON.stringify({ outcome: 'completed', findings: 'Reviewed in consultation safety tab' }),
      });
      await loadAudits();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to complete audit');
    } finally {
      setSafetyBusy(false);
    }
  }

  const loadTemplates = useCallback(async () => {
    try {
      const data = await apiFetch<NoteTemplate[]>('/encounters/note-templates');
      setTemplates(data ?? []);
    } catch (e) {
      setTemplates([]);
      setError(e instanceof Error ? e.message : 'Failed to load note templates');
    }
  }, [apiFetch]);

  const loadVitals = useCallback(
    async (patientId: string) => {
      try {
        const data = await apiFetch<VitalSign[]>(`/encounters/patients/${patientId}/vitals`);
        setVitalsHistory(data ?? []);
      } catch {
        setVitalsHistory([]);
      }
    },
    [apiFetch],
  );

  const [loadingDetail, setLoadingDetail] = useState(false);

  const loadDetail = useCallback(
    async (id: string) => {
      setLoadingDetail(true);
      try {
        const data = await apiFetch<EncounterDetail>(`/encounters/${id}`);
        setDetail(data);
        setError(null);
        if (data?.encounter?.patientId) void loadVitals(data.encounter.patientId);
      } catch (e) {
        setError(e instanceof Error ? e.message : 'Failed to load encounter');
      } finally {
        setLoadingDetail(false);
      }
    },
    [apiFetch, loadVitals],
  );

  async function searchPatients() {
    const term = query.trim();
    if (!term || !isReady) return;
    setSearching(true);
    setError(null);
    try {
      const data = await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(term)}`);
      setResults(data ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to search patients');
      setResults([]);
    } finally {
      setSearching(false);
    }
  }

  async function startEncounter(patient: PatientSummary) {
    if (!patient.id) return;
    setError(null);
    setNotice(null);
    setAllergyBlocked(false);
    try {
      // V164: one read gives the open encounter, the active visit/token and the ED triage.
      const ctx = await apiFetch<PatientContext>(`/encounters/patient-context/${patient.id}`);
      setSelectedPatient(patient);
      setPatientCtx(ctx);
      if (ctx?.openEncounterId) {
        setEncounterId(ctx.openEncounterId);
        setTab('Overview');
        await loadDetail(ctx.openEncounterId);
        await loadTemplates();
        setNotice({ tone: 'information', label: 'Resumed the open encounter' });
        return;
      }
      if (!canWriteEncounter) {
        setError('Your role cannot start an encounter.');
        return;
      }
      const encounter = await apiFetch<EncounterView>('/encounters', {
        method: 'POST',
        body: JSON.stringify({ patientId: patient.id, visitId: ctx?.activeVisitId ?? undefined }),
      });
      setEncounterId(encounter.id ?? null);
      setTab('Overview');
      if (encounter.id) await loadDetail(encounter.id);
      await loadTemplates();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to start encounter');
    }
  }

  // V164: record the no-known-allergies attestation inline instead of sending the doctor to another page.
  async function recordNka() {
    if (!selectedPatient?.id) return;
    setRecordingNka(true);
    try {
      await apiFetch(`/patients/${selectedPatient.id}/allergies`, {
        method: 'POST',
        body: JSON.stringify({ allergen: 'NKA', severity: 'none', reaction: 'No known allergies' }),
      });
      setAllergyBlocked(false);
      setError(null);
      setNotice({ tone: 'success', label: 'NKA recorded - save the prescription again' });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record NKA');
    } finally {
      setRecordingNka(false);
    }
  }

  async function completeEncounter() {
    if (!encounterId) return;
    setCompleting(true);
    setError(null);
    try {
      await apiFetch(`/encounters/${encounterId}/complete`, { method: 'PATCH' });
      setNotice({ tone: 'success', label: 'Encounter completed' });
      await loadDetail(encounterId);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to complete encounter');
    } finally {
      setCompleting(false);
    }
  }

  async function saveVitals() {
    if (!encounterId) return;
    setSavingVitals(true);
    setError(null);
    try {
      await apiFetch(`/encounters/${encounterId}/vitals`, {
        method: 'POST',
        body: JSON.stringify({
          heartRate: vitals.heartRate !== '' ? Number(vitals.heartRate) : undefined,
          bloodPressureSystolic: vitals.bloodPressureSystolic !== '' ? Number(vitals.bloodPressureSystolic) : undefined,
          bloodPressureDiastolic: vitals.bloodPressureDiastolic !== '' ? Number(vitals.bloodPressureDiastolic) : undefined,
          temperatureC: vitals.temperatureC !== '' ? Number(vitals.temperatureC) : undefined,
          spo2Percent: vitals.spo2Percent !== '' ? Number(vitals.spo2Percent) : undefined,
          weightKg: vitals.weightKg !== '' ? Number(vitals.weightKg) : undefined,
          heightCm: vitals.heightCm !== '' ? Number(vitals.heightCm) : undefined,
          patientMrn: selectedPatient?.mrn ?? undefined,
        }),
      });
      setVitalsOpen(false);
      setVitals({ heartRate: '', bloodPressureSystolic: '', bloodPressureDiastolic: '', temperatureC: '', spo2Percent: '', weightKg: '', heightCm: '' });
      setNotice({ tone: 'success', label: 'Vitals recorded' });
      await loadDetail(encounterId);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record vitals');
    } finally {
      setSavingVitals(false);
    }
  }

  // The doctor does not admit: this raises a request that reception or hospital administration
  // completes by allocating a bed.
  async function requestAdmission() {
    if (!selectedPatient?.id) return;
    setRequestingAdmission(true);
    setError(null);
    try {
      await apiFetch('/admissions/requests', {
        method: 'POST',
        body: JSON.stringify({
          patientId: selectedPatient.id,
          encounterId: encounterId ?? undefined,
          reason: admissionReason || undefined,
          priority: 'routine',
        }),
      });
      setAdmissionOpen(false);
      setAdmissionReason('');
      setNotice({ tone: 'success', label: 'Admission requested - reception will allocate a bed' });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to request admission');
    } finally {
      setRequestingAdmission(false);
    }
  }

  function applyTemplate(templateId: string) {
    const template = templates.find((t) => t.id === templateId);
    if (!template) return;
    setSoap({
      subjective: template.subjectiveTemplate ?? '',
      objective: template.objectiveTemplate ?? '',
      assessment: template.assessmentTemplate ?? '',
      plan: template.planTemplate ?? '',
    });
  }

  async function saveAndSignNote() {
    if (!encounterId) return;
    setSavingNote(true);
    setError(null);
    try {
      const note = await apiFetch<ClinicalNote>(`/encounters/${encounterId}/notes`, {
        method: 'POST',
        body: JSON.stringify({ noteType: 'consultation', ...soap, patientMrn: selectedPatient?.mrn ?? undefined }),
      });
      setSoap({ subjective: '', objective: '', assessment: '', plan: '' });
      await loadDetail(encounterId);
      if (note?.id) {
        setPendingNoteId(note.id);
        setSignPin('');
        setSignOpen(true);
      } else {
        setNotice({ tone: 'success', label: 'Note saved' });
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save note');
    } finally {
      setSavingNote(false);
    }
  }

  async function confirmSign() {
    if (!pendingNoteId || !encounterId) return;
    setSigning(true);
    setError(null);
    try {
      await apiFetch(`/encounters/notes/${pendingNoteId}/sign`, {
        method: 'POST',
        body: JSON.stringify({ method: 'PIN', pin: signPin, patientMrn: selectedPatient?.mrn ?? undefined }),
      });
      setSignOpen(false);
      setPendingNoteId(null);
      setNotice({ tone: 'success', label: 'Note saved and signed' });
      await loadDetail(encounterId);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to sign note');
    } finally {
      setSigning(false);
    }
  }

  async function saveOrder() {
    if (!encounterId) return;
    setSavingOrder(true);
    setError(null);
    try {
      await apiFetch(`/encounters/${encounterId}/orders`, {
        method: 'POST',
        body: JSON.stringify({
          orderType: orderForm.orderType,
          orderCode: orderForm.orderCode !== '' ? orderForm.orderCode : undefined,
          orderName: orderForm.orderName,
          patientMrn: selectedPatient?.mrn ?? undefined,
        }),
      });
      setOrderOpen(false);
      setOrderForm({ orderType: 'lab', orderCode: '', orderName: '' });
      setNotice({ tone: 'success', label: 'Order placed' });
      await loadDetail(encounterId);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to place order');
    } finally {
      setSavingOrder(false);
    }
  }

  async function searchFormulary() {
    const term = formularyQuery.trim();
    if (term.length < 2) {
      setFormularyResults([]);
      return;
    }
    setFormularyLoading(true);
    setError(null);
    try {
      const rows = await apiFetch<FormularyDrug[]>(`/medication-safety/formulary?query=${encodeURIComponent(term)}`);
      setFormularyResults(Array.isArray(rows) ? rows : []);
    } catch (e) {
      setFormularyResults([]);
      setError(e instanceof Error ? e.message : 'Failed to search the Indian drug formulary');
    } finally {
      setFormularyLoading(false);
    }
  }

  function pickFormularyDrug(drug: FormularyDrug) {
    setRxForm({
      ...rxForm,
      drugId: drug.id ?? '',
      drugName: drug.name,
      genericName: drug.genericName ?? '',
      brandName: drug.brandName ?? drug.aliases[0] ?? '',
      scheduleClass: drug.scheduleClass,
      route: drug.route ?? rxForm.route,
    });
    setFormularyResults([]);
    setFormularyQuery('');
  }

  async function loadPrescriptionPrint() {
    if (!encounterId) return;
    setError(null);
    try {
      const data = await apiFetch<PrescriptionPrint>(`/encounters/${encounterId}/prescription-print`);
      setPrintData(data ?? null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load prescription print');
    }
  }

  async function savePrescription() {
    if (!encounterId) return;
    setSavingRx(true);
    setError(null);
    try {
      await apiFetch(`/encounters/${encounterId}/prescriptions`, {
        method: 'POST',
        body: JSON.stringify({
          drugId: rxForm.drugId || undefined,
          drugName: rxForm.drugName,
          genericName: rxForm.genericName || undefined,
          brandName: rxForm.brandName || undefined,
          scheduleClass: rxForm.scheduleClass || undefined,
          dose: rxForm.dose !== '' ? rxForm.dose : undefined,
          frequency: rxForm.frequency !== '' ? rxForm.frequency : undefined,
          frequencyCode: rxForm.frequencyCode !== '' ? rxForm.frequencyCode : undefined,
          route: rxForm.route,
          duration: rxForm.duration !== '' ? rxForm.duration : undefined,
          quantity: rxForm.quantity !== '' ? Number(rxForm.quantity) : undefined,
          indication: rxForm.indication || undefined,
          durationDays: rxForm.durationDays !== '' ? Number(rxForm.durationDays) : undefined,
          secondCheckerId: rxSecondChecker?.id || undefined,
          followUpDate: rxForm.followUpDate || undefined,
          followUpAdvice: rxForm.followUpAdvice || undefined,
          patientMrn: selectedPatient?.mrn ?? undefined,
          overrideReason: rxForm.overrideReason !== '' ? rxForm.overrideReason : undefined,
        }),
      });
      setRxOpen(false);
      setRxWarnRequired(false);
      setRxSecondChecker(null);
      setFormularyResults([]);
      setRxForm({
        drugId: '',
        drugName: '',
        genericName: '',
        brandName: '',
        scheduleClass: '',
        dose: '',
        frequency: '',
        frequencyCode: '',
        route: 'oral',
        duration: '',
        quantity: '',
        indication: '',
        durationDays: '',
        followUpDate: '',
        followUpAdvice: '',
        overrideReason: '',
      });
      setNotice({ tone: 'success', label: 'Prescription saved' });
      await loadDetail(encounterId);
    } catch (e) {
      if (e instanceof Error && e.message.includes('ALLERGY_WARN_REASON_REQUIRED')) {
        // CS-03: allergy warn - keep the modal open and require a typed override reason.
        setRxWarnRequired(true);
        setNotice(null);
        setError('Allergy interaction detected - enter an override reason to proceed.');
      } else if (e instanceof Error && e.message.includes('ALLERGY_BLOCK')) {
        setNotice(null);
        setError('Blocked: the patient has a documented allergy to this drug.');
      } else if (e instanceof Error && e.message.includes('ALLERGY_NOT_DOCUMENTED')) {
        // SAFETY L49: no allergy documented - the modal offers the NKA attestation inline.
        setNotice(null);
        setAllergyBlocked(true);
        setError('No allergies documented for this patient - record NKA or an allergy to proceed.');
      } else if (e instanceof Error && e.message.includes('PATIENT_MISMATCH')) {
        setNotice(null);
        setError('Patient identity confirm failed - check the MRN.');
      } else if (e instanceof Error && e.message.includes('CHEMO_SECOND_CHECK_REQUIRED')) {
        setNotice(null);
        setError('Chemotherapy requires a second checker different from the prescriber.');
      } else if (e instanceof Error && e.message.includes('ANTIBIOTIC_INDICATION_REQUIRED')) {
        setNotice(null);
        setError('Restricted antibiotic: record the indication before prescribing.');
      } else if (e instanceof Error && e.message.includes('ANTIBIOTIC_DURATION_REQUIRED')) {
        setNotice(null);
        setError('Restricted antibiotic: record the duration in days before prescribing.');
      } else if (e instanceof Error && e.message.includes('MEDICATION_SAFETY_BLOCK')) {
        setNotice(null);
        setError('Medication safety block: enter an override reason to proceed.');
      } else {
        setError(e instanceof Error ? e.message : 'Failed to save prescription');
      }
    } finally {
      setSavingRx(false);
    }
  }

  const encounterActive = Boolean(encounterId) && detail?.encounter.status !== 'completed';

  async function saveFollowUp() {
    if (!encounterId) return;
    const followUpDate = followUpForm.followUpDate;
    const followUpAdvice = followUpForm.followUpAdvice.trim();
    const slotId = followUpForm.slotId.trim();
    if (!followUpDate && !followUpAdvice && !slotId) {
      setError('Enter a follow-up date, advice or an appointment slot ID.');
      return;
    }
    setFollowUpBusy(true);
    setError(null);
    setNotice(null);
    try {
      // Backend contract: date/advice are stored by PATCH follow-up-plan; POST follow-up books a slotId.
      if (followUpDate || followUpAdvice) {
        await apiFetch(`/encounters/${encounterId}/follow-up-plan`, {
          method: 'PATCH',
          body: JSON.stringify({
            followUpDate: followUpDate || undefined,
            followUpAdvice: followUpAdvice || undefined,
          }),
        });
      }
      if (slotId) {
        await apiFetch(`/encounters/${encounterId}/follow-up`, {
          method: 'POST',
          body: JSON.stringify({ slotId }),
        });
      }
      setFollowUpOpen(false);
      setFollowUpForm({ followUpDate: '', followUpAdvice: '', slotId: '' });
      setNotice({
        tone: 'success',
        label: slotId ? 'Follow-up appointment booked' : 'Follow-up plan saved',
      });
      await loadDetail(encounterId);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save the follow-up');
    } finally {
      setFollowUpBusy(false);
    }
  }

  async function saveProcedure() {
    if (!encounterId) return;
    setSavingProcedure(true);
    setError(null);
    try {
      await apiFetch(`/encounters/${encounterId}/procedures`, {
        method: 'POST',
        body: JSON.stringify({
          procedureCode: procedureForm.procedureCode !== '' ? procedureForm.procedureCode : undefined,
          procedureName: procedureForm.procedureName,
          status: procedureForm.status,
          notes: procedureForm.notes !== '' ? procedureForm.notes : undefined,
          patientMrn: selectedPatient?.mrn ?? undefined,
        }),
      });
      setProcedureOpen(false);
      setProcedureForm({ procedureCode: '', procedureName: '', status: 'completed', notes: '' });
      setNotice({ tone: 'success', label: 'Procedure recorded' });
      await loadDetail(encounterId);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record procedure');
    } finally {
      setSavingProcedure(false);
    }
  }

  async function saveReferral() {
    if (!encounterId) return;
    setSavingReferral(true);
    setError(null);
    try {
      await apiFetch(`/encounters/${encounterId}/referrals`, {
        method: 'POST',
        body: JSON.stringify({
          toSpecialty: referralForm.toSpecialty !== '' ? referralForm.toSpecialty : undefined,
          targetFacility: referralForm.targetFacility !== '' ? referralForm.targetFacility : undefined,
          reason: referralForm.reason,
          urgency: referralForm.urgency,
          patientMrn: selectedPatient?.mrn ?? undefined,
        }),
      });
      setReferralOpen(false);
      setReferralForm({ toSpecialty: '', targetFacility: '', reason: '', urgency: 'routine' });
      setNotice({ tone: 'success', label: 'Referral created' });
      await loadDetail(encounterId);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to create referral');
    } finally {
      setSavingReferral(false);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Consultation')}
        description={t('Find a patient and run an outpatient consultation.')}
        actions={
          encounterActive ? (
            <>
              <Button variant="outline" onClick={() => { setError(null); setNotice(null); setFollowUpOpen(true); }}>
                Book follow-up
              </Button>
              <Can anyOf="ipd:request:admission">
                <Button variant="outline" onClick={() => setAdmissionOpen(true)}>
                  {t('Request admission')}
                </Button>
              </Can>
              <Can anyOf="encounter:write:encounter">
                <Button variant="outline" loading={completing} onClick={() => void completeEncounter()}>
                  Complete encounter
                </Button>
              </Can>
            </>
          ) : null
        }
      />

      {notice ? <StatusIndicator tone={notice.tone} label={notice.label} /> : null}
      {error ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <StatusIndicator tone="critical" label={error} />
          {encounterId ? (
            <Button size="sm" variant="outline" onClick={() => void loadDetail(encounterId)}>
              {t('Retry')}
            </Button>
          ) : null}
        </div>
      ) : null}

      {printData ? <PrescriptionPrintSheet printData={printData} onClose={() => setPrintData(null)} /> : null}

      <div style={{ height: 16 }} />

      <Stack direction="row" gap={8} align="flex-end" wrap>
        <div style={{ width: 360 }}>
          <Input
            label={t('Find patient')}
            placeholder={t('Name, MRN, phone...')}
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === 'Enter') void searchPatients();
            }}
          />
        </div>
        <Button loading={searching} onClick={() => void searchPatients()}>
          {t('Search')}
        </Button>
      </Stack>

      {results.length > 0 ? (
        <>
          <div style={{ height: 12 }} />
          <ContentPanel>
            <Stack gap={4}>
              {results.map((patient) => (
                <button
                  key={patient.id ?? `${patient.mrn ?? ''}-${patient.firstName ?? ''}-${patient.lastName ?? ''}`}
                  type="button"
                  onClick={() => void startEncounter(patient)}
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    gap: 12,
                    width: '100%',
                    padding: '8px 10px',
                    border: 'none',
                    borderBottom: '1px solid var(--sq-border)',
                    background: 'transparent',
                    color: 'var(--sq-fg)',
                    textAlign: 'left',
                    fontFamily: 'inherit',
                    fontSize: 14,
                    cursor: 'pointer',
                  }}
                >
                  <span>
                    <strong>{fullName(patient)}</strong>
                    <span style={{ marginLeft: 8, fontSize: 12, color: 'var(--sq-fg-muted)' }}>MRN {patient.mrn ?? '—'}</span>
                  </span>
                  <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                    {patient.gender ?? ''}
                    {patient.dateOfBirth ? ` · ${patient.dateOfBirth}` : ''}
                  </span>
                </button>
              ))}
            </Stack>
          </ContentPanel>
        </>
      ) : null}

      {loadingDetail && !detail ? (
        <div style={{ marginTop: 16 }}>
          <StatusIndicator tone="information" label="Loading encounter..." />
        </div>
      ) : null}

      {selectedPatient ? (
        <>
          <div style={{ height: 16 }} />
          <div
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: 14,
              padding: '10px 16px',
              background: 'var(--sq-surface)',
              border: '1px solid var(--sq-border)',
              borderLeft: '4px solid var(--sq-primary)',
              borderRadius: 8,
              flexWrap: 'wrap',
            }}
          >
            <strong style={{ fontSize: 15 }}>{fullName(selectedPatient)}</strong>
            <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>MRN {selectedPatient.mrn ?? '—'}</span>
            {detail ? (
              <Badge variant={detail.encounter.status === 'completed' ? 'success' : 'information'}>
                {statusLabel(detail.encounter.status)}
              </Badge>
            ) : null}
            {detail?.encounter.chiefComplaint ? (
              <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
                Chief complaint: {detail.encounter.chiefComplaint}
              </span>
            ) : null}
            {patientCtx?.visitNumber || patientCtx?.activeToken ? (
              <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                {patientCtx?.visitNumber ? `Visit ${patientCtx.visitNumber}` : ''}
                {patientCtx?.activeToken
                  ? ` · Token ${patientCtx.activeToken}${patientCtx.tokenQueueType ? ` (${statusLabel(patientCtx.tokenQueueType)})` : ''} · ${statusLabel(patientCtx.tokenStatus)}`
                  : ''}
              </span>
            ) : null}
            {patientCtx?.triage?.esiLevel ? (
              <Badge variant={patientCtx.triage.esiLevel <= 2 ? 'critical' : patientCtx.triage.esiLevel === 3 ? 'warning' : 'success'}>
                ED triage ESI {patientCtx.triage.esiLevel}
                {patientCtx.triage.triageCategory ? ` · ${patientCtx.triage.triageCategory}` : ''}
                {patientCtx.triage.presentingComplaint ? ` · ${patientCtx.triage.presentingComplaint}` : ''}
              </Badge>
            ) : null}
          </div>
        </>
      ) : null}

      {detail ? (
        <>
          <div style={{ height: 16 }} />
          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
            {TABS.map((name) => (
              <button
                key={name}
                type="button"
                onClick={() => setTab(name)}
                style={{
                  padding: '7px 14px',
                  border: '1px solid var(--sq-border)',
                  borderRadius: 8,
                  background: tab === name ? 'var(--sq-primary-soft)' : 'var(--sq-surface)',
                  color: tab === name ? 'var(--sq-primary)' : 'var(--sq-fg)',
                  fontWeight: 600,
                  fontSize: 13,
                  fontFamily: 'inherit',
                  cursor: 'pointer',
                }}
              >
                {name}
              </button>
            ))}
          </div>

          <div style={{ height: 16 }} />

          {tab === 'Overview' ? (
            <Stack gap={12}>
              <ContentPanel>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>
                  LATEST VITALS
                </div>
                {detail.latestVitals ? (
                  <Stack direction="row" gap={16} wrap>
                    <span>BP {displayNumber(detail.latestVitals.bloodPressureSystolic)}/{displayNumber(detail.latestVitals.bloodPressureDiastolic)}</span>
                    <span>HR {displayNumber(detail.latestVitals.heartRate)} bpm</span>
                    <span>Temp {displayNumber(detail.latestVitals.temperatureC)} C</span>
                    <span>SpO2 {displayNumber(detail.latestVitals.spo2Percent)}%</span>
                    <span>BMI {displayNumber(detail.latestVitals.bmi)}</span>
                  </Stack>
                ) : (
                  <span style={{ color: 'var(--sq-fg-muted)' }}>{t('No vitals recorded yet.')}</span>
                )}
              </ContentPanel>
              <ContentPanel>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>
                  DIAGNOSES
                </div>
                {detail.diagnoses.length === 0 ? (
                  <span style={{ color: 'var(--sq-fg-muted)' }}>No diagnoses recorded.</span>
                ) : (
                  <Stack gap={8}>
                    {detail.diagnoses.map((diagnosis) => (
                      <Badge key={diagnosis.id ?? `${diagnosis.code}-${diagnosis.name}`} variant="neutral">
                        {diagnosis.code} · {diagnosis.name} ({statusLabel(diagnosis.type)})
                      </Badge>
                    ))}
                  </Stack>
                )}
              </ContentPanel>
              <ContentPanel>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>
                  PRESCRIPTIONS
                </div>
                {detail.prescriptions.length === 0 ? (
                  <span style={{ color: 'var(--sq-fg-muted)' }}>{t('No prescriptions.')}</span>
                ) : (
                  <Stack gap={8}>
                    {detail.prescriptions.map((rx) => (
                      <div key={rx.id ?? rx.drugName}>
                        <span style={{ fontWeight: 600 }}>{rx.drugName}</span>
                        <span style={{ color: 'var(--sq-fg-muted)' }}>
                          {' '}— {[rx.dose, rx.frequency, rx.route].filter(Boolean).join(' · ')}
                        </span>
                      </div>
                    ))}
                  </Stack>
                )}
              </ContentPanel>
            </Stack>
          ) : null}

          {tab === 'Vitals' ? (
            <Stack gap={12}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <strong>Vitals history</strong>
                <Can anyOf="clinical:write:vital">
                  <Button size="sm" onClick={() => setVitalsOpen(true)}>
                    {t('Record vitals')}
                  </Button>
                </Can>
              </div>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>{t('Recorded')}</TableHead>
                      <TableHead>BP (mmHg)</TableHead>
                      <TableHead>HR (bpm)</TableHead>
                      <TableHead>Temp (C)</TableHead>
                      <TableHead>{t('SpO2 (%)')}</TableHead>
                      <TableHead>{t('Weight (kg)')}</TableHead>
                      <TableHead>{t('Height (cm)')}</TableHead>
                      <TableHead>BMI</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {vitalsHistory.length === 0 ? (
                      <TableRow>
                        <TableCell>{t('No vitals recorded yet.')}</TableCell>
                      </TableRow>
                    ) : (
                      vitalsHistory.map((vital) => (
                        <TableRow key={vital.id ?? formatDateTime(vital.recordedAt)}>
                          <TableCell>{formatDateTime(vital.recordedAt)}</TableCell>
                          <TableCell>
                            {displayNumber(vital.bloodPressureSystolic)}/{displayNumber(vital.bloodPressureDiastolic)}
                          </TableCell>
                          <TableCell>{displayNumber(vital.heartRate)}</TableCell>
                          <TableCell>{displayNumber(vital.temperatureC)}</TableCell>
                          <TableCell>{displayNumber(vital.spo2Percent)}</TableCell>
                          <TableCell>{displayNumber(vital.weightKg)}</TableCell>
                          <TableCell>{displayNumber(vital.heightCm)}</TableCell>
                          <TableCell>{displayNumber(vital.bmi)}</TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          ) : null}

          {tab === 'Note' ? (
            <Stack gap={12}>
              <ContentPanel>
                <Stack gap={12}>
                  <Select
                    label="Specialty template"
                    value=""
                    onChange={(e) => {
                      if (e.target.value) applyTemplate(e.target.value);
                    }}
                  >
                    <option value="">Blank note</option>
                    {templates.map((template) => (
                      <option key={template.id ?? template.name} value={template.id ?? ''}>
                        {template.specialty} — {template.name}
                      </option>
                    ))}
                  </Select>
                  <Textarea
                    label="Subjective"
                    placeholder="Symptoms and history"
                    value={soap.subjective}
                    onChange={(e) => setSoap({ ...soap, subjective: e.target.value })}
                  />
                  <Textarea
                    label="Objective"
                    placeholder="Examination findings"
                    value={soap.objective}
                    onChange={(e) => setSoap({ ...soap, objective: e.target.value })}
                  />
                  <Textarea
                    label={t('Assessment')}
                    placeholder="Assessment and diagnosis"
                    value={soap.assessment}
                    onChange={(e) => setSoap({ ...soap, assessment: e.target.value })}
                  />
                  <Textarea
                    label={t('Plan')}
                    placeholder="Treatment plan"
                    value={soap.plan}
                    onChange={(e) => setSoap({ ...soap, plan: e.target.value })}
                  />
                  <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                    <Can anyOf="clinical:write:note">
                      <Button loading={savingNote} onClick={() => void saveAndSignNote()}>
                        Save &amp; sign
                      </Button>
                    </Can>
                  </div>
                </Stack>
              </ContentPanel>
              <ContentPanel>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>
                  NOTES
                </div>
                {detail.notes.length === 0 ? (
                  <span style={{ color: 'var(--sq-fg-muted)' }}>No notes yet.</span>
                ) : (
                  <Stack gap={10}>
                    {detail.notes.map((note) => (
                      <div key={note.id ?? formatDateTime(note.createdAt)}>
                        <Badge variant={note.isSigned ? 'success' : 'neutral'} size="sm">
                          {note.isSigned ? `Signed${note.signatureMethod ? ` · ${note.signatureMethod}` : ''}` : 'Draft'}
                        </Badge>
                        <div style={{ marginTop: 4 }}>
                          {[note.subjective, note.objective, note.assessment, note.plan].filter(Boolean).join(' ')}
                        </div>
                      </div>
                    ))}
                  </Stack>
                )}
              </ContentPanel>
            </Stack>
          ) : null}

          {tab === 'Orders' ? (
            <Stack gap={12}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <strong>{t('Orders')}</strong>
                <Can anyOf="encounter:write:encounter">
                  <Button size="sm" onClick={() => setOrderOpen(true)}>
                    {t('New order')}
                  </Button>
                </Can>
              </div>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>{t('Type')}</TableHead>
                      <TableHead>{t('Name')}</TableHead>
                      <TableHead>{t('Code')}</TableHead>
                      <TableHead>{t('Status')}</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {detail.orders.length === 0 ? (
                      <TableRow>
                        <TableCell>No orders yet.</TableCell>
                      </TableRow>
                    ) : (
                      detail.orders.map((order) => (
                        <TableRow key={order.id ?? `${order.orderType}-${order.orderName}`}>
                          <TableCell>{statusLabel(order.orderType)}</TableCell>
                          <TableCell>{order.orderName}</TableCell>
                          <TableCell>{order.orderCode ?? '—'}</TableCell>
                          <TableCell>
                            <Badge variant={orderStatusVariants[order.status] ?? 'neutral'} size="sm">
                              {statusLabel(order.status)}
                            </Badge>
                            {order.linkedOrderId ? (
                              <Badge variant="success" size="sm">
                                sent to worklist
                              </Badge>
                            ) : null}
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          ) : null}

          {tab === 'Rx' ? (
            <Stack gap={12}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <strong>{t('Prescriptions')}</strong>
                <div style={{ display: 'flex', gap: 8 }}>
                  <Can anyOf="encounter:read:encounter">
                    <Button size="sm" variant="outline" disabled={detail.prescriptions.length === 0} onClick={() => void loadPrescriptionPrint()}>
                      Print prescription
                    </Button>
                  </Can>
                  <Can anyOf="clinical:write:prescription">
                    <Button size="sm" onClick={() => setRxOpen(true)}>
                      {t('Prescribe')}
                    </Button>
                  </Can>
                </div>
              </div>
              <ContentPanel>
                {detail.prescriptions.length === 0 ? (
                  <span style={{ color: 'var(--sq-fg-muted)' }}>No prescriptions yet.</span>
                ) : (
                  <Stack gap={10}>
                    {detail.prescriptions.map((rx) => (
                      <div
                        key={rx.id ?? `${rx.drugName}-${rx.dose ?? ''}`}
                        style={{
                          display: 'flex',
                          justifyContent: 'space-between',
                          alignItems: 'center',
                          gap: 12,
                          padding: '8px 0',
                          borderBottom: '1px solid var(--sq-border)',
                        }}
                      >
                        <div>
                          <strong>{rx.genericName ?? rx.drugName}</strong>
                          {rx.brandName ? <span style={{ color: 'var(--sq-fg-muted)' }}> ({rx.brandName})</span> : null}
                          <span style={{ color: 'var(--sq-fg-muted)' }}>
                            {' '}- {[rx.dose, rx.frequency, rx.route, rx.duration].filter(Boolean).join(' · ')}
                            {rx.quantity !== null && rx.quantity !== undefined ? ` · Qty ${rx.quantity}` : ''}
                          </span>
                          {rx.scheduleClass && rx.scheduleClass !== 'OTC' ? (
                            <Badge variant="neutral" size="sm">
                              Sch {rx.scheduleClass}
                            </Badge>
                          ) : null}
                          {rx.chemo ? (
                            <Badge variant="critical" size="sm">
                              chemo double-check
                            </Badge>
                          ) : rx.highAlert ? (
                            <Badge variant="warning" size="sm">
                              high alert
                            </Badge>
                          ) : null}
                        </div>
                        <Badge variant={rx.allergyStatus === 'warn_override' ? 'warning' : 'success'} size="sm">
                          {rx.allergyStatus === 'warn_override' ? 'allergy override' : statusLabel(rx.status)}
                        </Badge>
                      </div>
                    ))}
                  </Stack>
                )}
              </ContentPanel>
            </Stack>
          ) : null}

          {tab === 'Procedures' ? (
            <Stack gap={12}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <strong>Procedures</strong>
                <Can anyOf="clinical:write:note">
                  <Button size="sm" onClick={() => setProcedureOpen(true)}>
                    {t('Record procedure')}
                  </Button>
                </Can>
              </div>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>{t('Name')}</TableHead>
                      <TableHead>{t('Code')}</TableHead>
                      <TableHead>{t('Status')}</TableHead>
                      <TableHead>Performed</TableHead>
                      <TableHead>{t('Notes')}</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {detail.procedures.length === 0 ? (
                      <TableRow>
                        <TableCell>No procedures recorded.</TableCell>
                      </TableRow>
                    ) : (
                      detail.procedures.map((procedure) => (
                        <TableRow key={procedure.id ?? `${procedure.procedureName}-${procedure.performedAt ?? ''}`}>
                          <TableCell>{procedure.procedureName}</TableCell>
                          <TableCell>{procedure.procedureCode ?? '—'}</TableCell>
                          <TableCell>
                            <Badge variant={procedure.status === 'completed' ? 'success' : 'warning'} size="sm">
                              {statusLabel(procedure.status)}
                            </Badge>
                          </TableCell>
                          <TableCell>{formatDateTime(procedure.performedAt)}</TableCell>
                          <TableCell>{procedure.notes ?? '—'}</TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          ) : null}

          {tab === 'Referrals' ? (
            <Stack gap={12}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <strong>{t('Referrals')}</strong>
                <Can anyOf="clinical:manage:referral">
                  <Button size="sm" onClick={() => setReferralOpen(true)}>
                    {t('New referral')}
                  </Button>
                </Can>
              </div>
              <ContentPanel>
                {detail.referrals.length === 0 ? (
                  <span style={{ color: 'var(--sq-fg-muted)' }}>{t('No referrals yet.')}</span>
                ) : (
                  <Stack gap={10}>
                    {detail.referrals.map((referral) => (
                      <div
                        key={referral.id ?? `${referral.toSpecialty ?? ''}-${referral.reason}`}
                        style={{ padding: '8px 0', borderBottom: '1px solid var(--sq-border)' }}
                      >
                        <div>
                          <strong>{referral.toSpecialty ?? referral.targetFacility ?? 'Referral'}</strong>
                          <span style={{ color: 'var(--sq-fg-muted)' }}> — {referral.reason}</span>
                        </div>
                        <div style={{ marginTop: 4 }}>
                          <Badge variant={referral.urgency === 'urgent' ? 'warning' : 'neutral'} size="sm">
                            {statusLabel(referral.urgency)}
                          </Badge>{' '}
                          <Badge variant="information" size="sm">
                            {statusLabel(referral.status)}
                          </Badge>
                        </div>
                      </div>
                    ))}
                  </Stack>
                )}
              </ContentPanel>
            </Stack>
          ) : null}

          {tab === 'History' ? (
            <Stack gap={12}>
              <ContentPanel>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>PROBLEM LIST</div>
                {!contextSummary || contextSummary.problems.length === 0 ? (
                  <span style={{ color: 'var(--sq-fg-muted)' }}>No problems recorded.</span>
                ) : (
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead>Code</TableHead>
                        <TableHead>Problem</TableHead>
                        <TableHead>Priority</TableHead>
                        <TableHead>Status</TableHead>
                        <TableHead />
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {contextSummary.problems.map((problem) => (
                        <TableRow key={problem.id ?? problem.description}>
                          <TableCell>{problem.code ?? '-'}</TableCell>
                          <TableCell>{problem.description}</TableCell>
                          <TableCell>{statusLabel(problem.priority)}</TableCell>
                          <TableCell>
                            <Badge variant={problem.status === 'active' ? 'warning' : 'success'} size="sm">
                              {statusLabel(problem.status)}
                            </Badge>
                          </TableCell>
                          <TableCell>
                            {problem.status === 'active' && problem.id ? (
                              <Can anyOf="clinicalsafety:write:clinicalsafety">
                                <Button size="sm" variant="outline" disabled={safetyBusy} onClick={() => void resolveProblem(problem.id!)}>
                                  Resolve
                                </Button>
                              </Can>
                            ) : null}
                          </TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                )}
                <div style={{ height: 12 }} />
                <Can anyOf="clinicalsafety:write:clinicalsafety">
                  <Stack direction="row" gap={8} align="flex-end" wrap>
                    <Input label="Problem code" value={problemForm.code} onChange={(e) => setProblemForm({ ...problemForm, code: e.target.value })} />
                    <Input
                      label="Problem description"
                      value={problemForm.description}
                      onChange={(e) => setProblemForm({ ...problemForm, description: e.target.value })}
                    />
                    <Select label="Priority" value={problemForm.priority} onChange={(e) => setProblemForm({ ...problemForm, priority: e.target.value })}>
                      <option value="primary">Primary</option>
                      <option value="secondary">Secondary</option>
                      <option value="chronic">Chronic</option>
                    </Select>
                    <Button loading={safetyBusy} onClick={() => void saveProblem()}>
                      Add problem
                    </Button>
                  </Stack>
                </Can>
              </ContentPanel>

              <ContentPanel>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>
                  MEDICAL / SURGICAL / FAMILY / SOCIAL HISTORY
                </div>
                {!contextSummary || contextSummary.histories.length === 0 ? (
                  <span style={{ color: 'var(--sq-fg-muted)' }}>No history recorded.</span>
                ) : (
                  <Stack gap={8}>
                    {contextSummary.histories.map((item) => (
                      <div key={`${item.source}-${item.id ?? item.description}`} style={{ borderBottom: '1px solid var(--sq-border)', paddingBottom: 6 }}>
                        <Badge variant="neutral" size="sm">
                          {item.historyType}
                        </Badge>{' '}
                        <span>{item.description}</span>
                        {item.category ? <span style={{ color: 'var(--sq-fg-muted)' }}> ({item.category})</span> : null}
                      </div>
                    ))}
                  </Stack>
                )}
                <div style={{ height: 12 }} />
                <Can anyOf="clinicalsafety:write:clinicalsafety">
                  <Stack direction="row" gap={8} align="flex-end" wrap>
                    <Select
                      label="History type"
                      value={historyForm.historyType}
                      onChange={(e) => setHistoryForm({ ...historyForm, historyType: e.target.value })}
                    >
                      <option value="medical">Medical</option>
                      <option value="surgical">Surgical</option>
                      <option value="family">Family</option>
                      <option value="social">Social</option>
                    </Select>
                    <Input label="History category" value={historyForm.category} onChange={(e) => setHistoryForm({ ...historyForm, category: e.target.value })} />
                    <Input
                      label="History details"
                      value={historyForm.description}
                      onChange={(e) => setHistoryForm({ ...historyForm, description: e.target.value })}
                    />
                    <Button loading={safetyBusy} onClick={() => void saveHistory()}>
                      Add history
                    </Button>
                  </Stack>
                </Can>
              </ContentPanel>

              <ContentPanel>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>IMMUNIZATION &amp; GROWTH SUMMARY</div>
                {!contextSummary || contextSummary.immunizations.length === 0 ? (
                  <span style={{ color: 'var(--sq-fg-muted)' }}>No immunizations recorded.</span>
                ) : (
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead>Vaccine</TableHead>
                        <TableHead>Dose</TableHead>
                        <TableHead>Due</TableHead>
                        <TableHead>Given</TableHead>
                        <TableHead>Status</TableHead>
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {contextSummary.immunizations.map((row) => (
                        <TableRow key={row.id ?? `${row.vaccineName}-${row.doseNumber}`}>
                          <TableCell>{row.vaccineName}</TableCell>
                          <TableCell>{row.doseNumber}</TableCell>
                          <TableCell>{row.dueDate}</TableCell>
                          <TableCell>{row.administeredDate ?? '-'}</TableCell>
                          <TableCell>{statusLabel(row.status)}</TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                )}
                <div style={{ height: 10 }} />
                {!contextSummary || contextSummary.growth.length === 0 ? (
                  <span style={{ color: 'var(--sq-fg-muted)' }}>No growth measurements recorded.</span>
                ) : (
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead>Visit</TableHead>
                        <TableHead>Weight (kg)</TableHead>
                        <TableHead>Height (cm)</TableHead>
                        <TableHead>BMI</TableHead>
                        <TableHead>Growth</TableHead>
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {contextSummary.growth.map((row) => (
                        <TableRow key={row.visitDate}>
                          <TableCell>{row.visitDate}</TableCell>
                          <TableCell>{row.weightKg ?? '-'}</TableCell>
                          <TableCell>{row.heightCm ?? '-'}</TableCell>
                          <TableCell>{row.bmi ?? '-'}</TableCell>
                          <TableCell>{row.growthStatus ?? '-'}</TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                )}
              </ContentPanel>
            </Stack>
          ) : null}

          {tab === 'Order sets' ? (
            <Stack gap={12}>
              <ContentPanel>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>CPOE SMART ORDER SEARCH</div>
                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <Input label="Search orders" value={smartQuery} onChange={(e) => setSmartQuery(e.target.value)} placeholder="e.g. lactate, aspirin, CBC" />
                  <Button variant="outline" onClick={() => void searchSmartOrders()}>
                    Search
                  </Button>
                </Stack>
                {smartResults.length > 0 ? (
                  <Stack gap={6}>
                    {smartResults.map((item) => (
                      <div key={`${item.source}-${item.orderType}-${item.orderName}`} style={{ borderBottom: '1px solid var(--sq-border)', paddingBottom: 6 }}>
                        <Badge variant="information" size="sm">
                          {item.orderType}
                        </Badge>{' '}
                        <strong>{item.orderName}</strong>
                        <span style={{ color: 'var(--sq-fg-muted)' }}>
                          {' '}
                          {item.orderCode ? `(${item.orderCode}) ` : ''}
                          {item.detail ? `- ${item.detail}` : ''}
                        </span>
                      </div>
                    ))}
                  </Stack>
                ) : null}
              </ContentPanel>
              <ContentPanel>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>ORDER SETS</div>
                {orderSets.length === 0 ? (
                  <span style={{ color: 'var(--sq-fg-muted)' }}>No order sets available.</span>
                ) : (
                  <Stack gap={10}>
                    {orderSets.map((set) => (
                      <div key={set.id ?? set.code} style={{ borderBottom: '1px solid var(--sq-border)', paddingBottom: 8 }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                          <div>
                            <strong>{set.name}</strong>
                            <span style={{ color: 'var(--sq-fg-muted)' }}> - {set.description ?? set.category ?? ''}</span>
                          </div>
                          <Can anyOf="clinicalsafety:write:clinicalsafety">
                            <Button
                              size="sm"
                              disabled={!encounterId || safetyBusy}
                              onClick={() => {
                                if (set.id) void applyOrderSet(set.id);
                              }}
                            >
                              Apply order set
                            </Button>
                          </Can>
                        </div>
                        <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginTop: 4 }}>
                          {set.items.map((item) => item.orderName).join(' | ')}
                        </div>
                      </div>
                    ))}
                  </Stack>
                )}
              </ContentPanel>
              <ContentPanel>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>CLINICAL PATHWAYS</div>
                {pathways.length === 0 ? (
                  <span style={{ color: 'var(--sq-fg-muted)' }}>No pathway templates available.</span>
                ) : (
                  <Stack gap={10}>
                    {pathways.map((pathway) => (
                      <div key={pathway.id ?? pathway.code} style={{ borderBottom: '1px solid var(--sq-border)', paddingBottom: 8 }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                          <div>
                            <strong>{pathway.name}</strong>
                            <span style={{ color: 'var(--sq-fg-muted)' }}> - {pathway.conditionName ?? pathway.description ?? ''}</span>
                          </div>
                          <Can anyOf="clinicalsafety:write:clinicalsafety">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={!encounterId || safetyBusy}
                              onClick={() => {
                                if (pathway.id) void applyPathway(pathway.id);
                              }}
                            >
                              Apply pathway
                            </Button>
                          </Can>
                        </div>
                        <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginTop: 4 }}>
                          {pathway.steps.map((step) => step.orderName).join(' | ')}
                        </div>
                      </div>
                    ))}
                  </Stack>
                )}
              </ContentPanel>
            </Stack>
          ) : null}

          {tab === 'India' ? (
            selectedPatient && selectedPatient.id ? (
              <IndiaClinicalPanel
                apiFetch={apiFetch}
                patientId={selectedPatient.id}
                patientName={fullName(selectedPatient)}
                patientMrn={selectedPatient.mrn}
                encounterId={encounterId}
                referrals={detail.referrals}
              />
            ) : (
              <span style={{ color: 'var(--sq-fg-muted)' }}>Select a patient to use India clinical workflows.</span>
            )
          ) : null}

          {tab === 'Safety' ? (
            <Stack gap={12}>
              <ContentPanel>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>CPOE CLINICAL DECISION SUPPORT</div>
                <Stack direction="row" gap={8} align="flex-end" wrap>
                  <Input
                    label="Drug names (comma separated)"
                    value={cdsForm.drugNames}
                    onChange={(e) => setCdsForm({ ...cdsForm, drugNames: e.target.value })}
                    placeholder="e.g. warfarin, aspirin"
                  />
                  <Input
                    label="Daily dose (mg)"
                    type="number"
                    value={cdsForm.doseMgPerDay}
                    onChange={(e) => setCdsForm({ ...cdsForm, doseMgPerDay: e.target.value })}
                  />
                  <Button loading={safetyBusy} onClick={() => void runCdsCheck()}>
                    Run CDS check
                  </Button>
                </Stack>
                {cdsResult ? (
                  <Stack gap={6}>
                    <div>
                      Highest severity: <Badge variant={cdsResult.highestSeverity === 'BLOCK' ? 'critical' : cdsResult.highestSeverity === 'WARN' ? 'warning' : 'success'}>{statusLabel(cdsResult.highestSeverity)}</Badge>
                    </div>
                    {cdsResult.findings.map((finding, index) => (
                      <div key={`${finding.type}-${index}`}>
                        <Badge variant={finding.severity === 'BLOCK' ? 'critical' : 'warning'} size="sm">
                          {statusLabel(finding.type)}
                        </Badge>{' '}
                        {finding.message}
                      </div>
                    ))}
                    {cdsResult.renalAdjustments.map((row) => (
                      <div key={`renal-${row.drugCode}`}>
                        <Badge variant={row.adjustmentRequired ? 'warning' : 'success'} size="sm">
                          RENAL
                        </Badge>{' '}
                        {row.message}
                      </div>
                    ))}
                    {cdsResult.paediatricDoses.map((row) => (
                      <div key={`paed-${row.drugCode}`}>
                        <Badge variant="information" size="sm">
                          PAEDIATRIC
                        </Badge>{' '}
                        {row.message}
                      </div>
                    ))}
                    {cdsResult.findings.length === 0 && cdsResult.renalAdjustments.length === 0 && cdsResult.paediatricDoses.length === 0 ? (
                      <span style={{ color: 'var(--sq-fg-muted)' }}>No safety findings.</span>
                    ) : null}
                  </Stack>
                ) : null}
              </ContentPanel>
              <ContentPanel>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>CLINICAL AUDIT &amp; PEER REVIEW</div>
                <Can anyOf="clinicalsafety:write:clinicalsafety">
                  <Stack direction="row" gap={8} align="flex-end" wrap>
                    <Select label="Review type" value={auditForm.reviewType} onChange={(e) => setAuditForm({ ...auditForm, reviewType: e.target.value })}>
                      <option value="audit">Clinical audit</option>
                      <option value="peer_review">Peer review</option>
                    </Select>
                    <Input label="Audit title" value={auditForm.title} onChange={(e) => setAuditForm({ ...auditForm, title: e.target.value })} />
                    <Input label="Audit criteria" value={auditForm.criteria} onChange={(e) => setAuditForm({ ...auditForm, criteria: e.target.value })} />
                    <Button loading={safetyBusy} onClick={() => void createAudit()}>
                      Create audit
                    </Button>
                  </Stack>
                </Can>
                <div style={{ height: 10 }} />
                {audits.length === 0 ? (
                  <span style={{ color: 'var(--sq-fg-muted)' }}>No audit or peer-review cases.</span>
                ) : (
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead>Type</TableHead>
                        <TableHead>Title</TableHead>
                        <TableHead>Outcome</TableHead>
                        <TableHead />
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {audits.map((audit) => (
                        <TableRow key={audit.id ?? audit.title}>
                          <TableCell>{audit.reviewType}</TableCell>
                          <TableCell>{audit.title}</TableCell>
                          <TableCell>{audit.outcome}</TableCell>
                          <TableCell>
                            {audit.outcome === 'open' && audit.id ? (
                              <Can anyOf="clinicalsafety:write:clinicalsafety">
                                <Button size="sm" variant="outline" disabled={safetyBusy} onClick={() => void completeAudit(audit.id!)}>
                                  Complete
                                </Button>
                              </Can>
                            ) : null}
                          </TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                )}
              </ContentPanel>
            </Stack>
          ) : null}
        </>
      ) : null}

      <Modal
        open={admissionOpen}
        onClose={() => setAdmissionOpen(false)}
        title={t('Request admission')}
        description={selectedPatient ? `${fullName(selectedPatient)} - MRN ${selectedPatient.mrn ?? '-'}` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setAdmissionOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={requestingAdmission} onClick={() => void requestAdmission()}>
              Send to reception
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input
            label="Reason for admission"
            value={admissionReason}
            onChange={(e) => setAdmissionReason(e.target.value)}
            placeholder="e.g. IV antibiotics, observation, planned surgery"
          />
          <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
            Reception or hospital administration allocates the bed and completes the admission.
          </span>
        </Stack>
      </Modal>

      <Modal
        open={vitalsOpen}
        onClose={() => setVitalsOpen(false)}
        title={t('Record vitals')}
        description={selectedPatient ? `${fullName(selectedPatient)} — MRN ${selectedPatient.mrn ?? '—'}` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setVitalsOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={savingVitals} onClick={() => void saveVitals()}>
              {t('Save')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input
            label="Heart rate (bpm)"
            type="number"
            value={vitals.heartRate}
            onChange={(e) => setVitals({ ...vitals, heartRate: e.target.value })}
          />
          <Stack direction="row" gap={12}>
            <Input
              label={t('BP systolic')}
              type="number"
              value={vitals.bloodPressureSystolic}
              onChange={(e) => setVitals({ ...vitals, bloodPressureSystolic: e.target.value })}
            />
            <Input
              label={t('BP diastolic')}
              type="number"
              value={vitals.bloodPressureDiastolic}
              onChange={(e) => setVitals({ ...vitals, bloodPressureDiastolic: e.target.value })}
            />
          </Stack>
          <Stack direction="row" gap={12}>
            <Input
              label="Temperature (C)"
              type="number"
              step="0.1"
              value={vitals.temperatureC}
              onChange={(e) => setVitals({ ...vitals, temperatureC: e.target.value })}
            />
            <Input
              label={t('SpO2 (%)')}
              type="number"
              value={vitals.spo2Percent}
              onChange={(e) => setVitals({ ...vitals, spo2Percent: e.target.value })}
            />
          </Stack>
          <Stack direction="row" gap={12}>
            <Input
              label={t('Weight (kg)')}
              type="number"
              step="0.1"
              value={vitals.weightKg}
              onChange={(e) => setVitals({ ...vitals, weightKg: e.target.value })}
            />
            <Input
              label={t('Height (cm)')}
              type="number"
              step="0.1"
              value={vitals.heightCm}
              onChange={(e) => setVitals({ ...vitals, heightCm: e.target.value })}
            />
          </Stack>
        </Stack>
      </Modal>

      <Modal
        open={orderOpen}
        onClose={() => setOrderOpen(false)}
        title={t('New order')}
        description={selectedPatient ? `${fullName(selectedPatient)} — MRN ${selectedPatient.mrn ?? '—'}` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setOrderOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={savingOrder} onClick={() => void saveOrder()}>
              {t('Place order')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select
            label={t('Order type')}
            value={orderForm.orderType}
            onChange={(e) => setOrderForm({ ...orderForm, orderType: e.target.value })}
          >
            {['lab', 'imaging', 'procedure', 'medication', 'referral'].map((type) => (
              <option key={type} value={type}>
                {type}
              </option>
            ))}
          </Select>
          <Input
            label="Order code"
            placeholder="Optional order code"
            value={orderForm.orderCode}
            onChange={(e) => setOrderForm({ ...orderForm, orderCode: e.target.value })}
          />
          <Input
            label="Order name"
            placeholder="Order description"
            value={orderForm.orderName}
            onChange={(e) => setOrderForm({ ...orderForm, orderName: e.target.value })}
          />
        </Stack>
      </Modal>

      <Modal
        open={rxOpen}
        onClose={() => setRxOpen(false)}
        title={t('Prescribe')}
        description={selectedPatient ? `${fullName(selectedPatient)} — MRN ${selectedPatient.mrn ?? '—'}` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setRxOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={savingRx} onClick={() => void savePrescription()}>
              {t('Prescribe')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          {allergyBlocked ? (
            <Stack gap={8}>
              <StatusIndicator tone="warning" label="No allergy status recorded for this patient." />
              <Button size="sm" variant="outline" loading={recordingNka} onClick={() => void recordNka()}>
                Record NKA (no known allergies)
              </Button>
            </Stack>
          ) : null}
          <Stack direction="row" gap={8} align="flex-end" wrap>
            <Input
              label="Search Indian brand / generic"
              placeholder="e.g. Dolo 650, Augmentin, Ceftriaxone"
              value={formularyQuery}
              onChange={(e) => setFormularyQuery(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === 'Enter') {
                  e.preventDefault();
                  void searchFormulary();
                }
              }}
            />
            <Button type="button" variant="outline" size="sm" loading={formularyLoading} onClick={() => void searchFormulary()}>
              Search formulary
            </Button>
          </Stack>
          {formularyResults.length > 0 ? (
            <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, maxHeight: 170, overflowY: 'auto' }}>
              {formularyResults.map((drug) => (
                <button
                  key={drug.id ?? drug.code}
                  type="button"
                  onClick={() => pickFormularyDrug(drug)}
                  style={{
                    display: 'block',
                    width: '100%',
                    padding: '8px 12px',
                    textAlign: 'left',
                    border: 'none',
                    borderBottom: '1px solid var(--sq-border)',
                    background: 'transparent',
                    color: 'var(--sq-fg)',
                    fontSize: 13,
                    cursor: 'pointer',
                    fontFamily: 'inherit',
                  }}
                >
                  <strong>{drug.genericName ?? drug.name}</strong>
                  {drug.brandName ? ` (${drug.brandName})` : ''} {drug.strength ?? ''}
                  {drug.aliases.length > 0 ? <span style={{ color: 'var(--sq-fg-muted)' }}> - {drug.aliases.slice(0, 3).join(', ')}</span> : null}
                  {drug.restrictedAntibiotic ? <Badge variant="warning" size="sm">restricted antibiotic</Badge> : drug.isAntibiotic ? <Badge variant="neutral" size="sm">antibiotic</Badge> : null}
                  {drug.isChemo ? <Badge variant="critical" size="sm">chemo</Badge> : drug.isHighAlert ? <Badge variant="warning" size="sm">high alert</Badge> : null}
                </button>
              ))}
            </div>
          ) : null}
          <Input
            label={t('Drug name')}
            value={rxForm.drugName}
            onChange={(e) =>
              setRxForm({ ...rxForm, drugName: e.target.value, drugId: '', genericName: '', brandName: '', scheduleClass: '' })
            }
          />
          {rxForm.genericName || rxForm.brandName || rxForm.scheduleClass ? (
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
              Generic: {rxForm.genericName || '-'} | Brand: {rxForm.brandName || '-'} | Schedule: {rxForm.scheduleClass || 'OTC'}
            </div>
          ) : null}
          <Stack direction="row" gap={12}>
            <Input
              label={t('Dose')}
              placeholder="e.g. 500 mg"
              value={rxForm.dose}
              onChange={(e) => setRxForm({ ...rxForm, dose: e.target.value })}
            />
            <Input
              label={t('Frequency')}
              placeholder="e.g. twice daily"
              value={rxForm.frequency}
              onChange={(e) => setRxForm({ ...rxForm, frequency: e.target.value })}
            />
            <Select
              label="Indian notation"
              value={rxForm.frequencyCode}
              onChange={(e) => setRxForm({ ...rxForm, frequencyCode: e.target.value })}
            >
              <option value="">—</option>
              <option value="1-0-0">1-0-0 (morning)</option>
              <option value="0-0-1">0-0-1 (night)</option>
              <option value="1-0-1">1-0-1 (morning + night)</option>
              <option value="1-1-1">1-1-1 (three times)</option>
              <option value="1-1-1-1">1-1-1-1 (four times)</option>
              <option value="SOS">SOS (if needed)</option>
              <option value="HS">HS (at bedtime)</option>
            </Select>
          </Stack>
          <Stack direction="row" gap={12}>
            <Select
              label={t('Route')}
              value={rxForm.route}
              onChange={(e) => setRxForm({ ...rxForm, route: e.target.value })}
            >
              {['oral', 'IV', 'IM', 'topical'].map((route) => (
                <option key={route} value={route}>
                  {route}
                </option>
              ))}
            </Select>
            <Input
              label={t('Duration')}
              placeholder="e.g. 7 days"
              value={rxForm.duration}
              onChange={(e) => setRxForm({ ...rxForm, duration: e.target.value })}
            />
          </Stack>
          <Stack direction="row" gap={12} wrap>
            <Input
              label={t('Quantity')}
              type="number"
              value={rxForm.quantity}
              onChange={(e) => setRxForm({ ...rxForm, quantity: e.target.value })}
            />
            <Input
              label="Indication (antibiotic stewardship)"
              value={rxForm.indication}
              onChange={(e) => setRxForm({ ...rxForm, indication: e.target.value })}
            />
            <Input
              label="Duration (days)"
              type="number"
              value={rxForm.durationDays}
              onChange={(e) => setRxForm({ ...rxForm, durationDays: e.target.value })}
            />
          </Stack>
          <Stack direction="row" gap={12} wrap>
            <Input
              label="Follow-up date"
              type="date"
              value={rxForm.followUpDate}
              onChange={(e) => setRxForm({ ...rxForm, followUpDate: e.target.value })}
            />
            <Input
              label="Follow-up advice"
              value={rxForm.followUpAdvice}
              onChange={(e) => setRxForm({ ...rxForm, followUpAdvice: e.target.value })}
            />
          </Stack>
          <StaffPicker
            apiFetch={apiFetch}
            label="Second checker for high-alert / chemotherapy (required for chemo)"
            value={rxSecondChecker ? [rxSecondChecker] : []}
            onChange={(picked) => setRxSecondChecker(picked[0] ?? null)}
          />
          {rxWarnRequired ? (
            <Input
              label="Allergy / medication safety override reason (required)"
              placeholder="Why is this drug safe despite the allergy or safety block?"
              value={rxForm.overrideReason}
              onChange={(e) => setRxForm({ ...rxForm, overrideReason: e.target.value })}
            />
          ) : null}
        </Stack>
      </Modal>

      <Modal
        open={procedureOpen}
        onClose={() => setProcedureOpen(false)}
        title={t('Record procedure')}
        description={selectedPatient ? `${fullName(selectedPatient)} — MRN ${selectedPatient.mrn ?? '—'}` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setProcedureOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={savingProcedure} onClick={() => void saveProcedure()}>
              Record
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input
            label="Procedure name"
            value={procedureForm.procedureName}
            onChange={(e) => setProcedureForm({ ...procedureForm, procedureName: e.target.value })}
          />
          <Stack direction="row" gap={12}>
            <Input
              label={t('Code')}
              placeholder="Optional code"
              value={procedureForm.procedureCode}
              onChange={(e) => setProcedureForm({ ...procedureForm, procedureCode: e.target.value })}
            />
            <Select
              label={t('Status')}
              value={procedureForm.status}
              onChange={(e) => setProcedureForm({ ...procedureForm, status: e.target.value })}
            >
              {['planned', 'completed', 'cancelled'].map((status) => (
                <option key={status} value={status}>
                  {status}
                </option>
              ))}
            </Select>
          </Stack>
          <Textarea
            label={t('Notes')}
            value={procedureForm.notes}
            onChange={(e) => setProcedureForm({ ...procedureForm, notes: e.target.value })}
          />
        </Stack>
      </Modal>

      <Modal
        open={referralOpen}
        onClose={() => setReferralOpen(false)}
        title={t('New referral')}
        description={selectedPatient ? `${fullName(selectedPatient)} — MRN ${selectedPatient.mrn ?? '—'}` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setReferralOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button
              loading={savingReferral}
              disabled={referralForm.toSpecialty.trim() === '' && referralForm.targetFacility.trim() === ''}
              onClick={() => void saveReferral()}
            >
              {t('Create referral')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Stack direction="row" gap={12}>
            <Input
              label="To specialty"
              placeholder="e.g. Cardiology"
              value={referralForm.toSpecialty}
              onChange={(e) => setReferralForm({ ...referralForm, toSpecialty: e.target.value })}
            />
            <Select
              label="Urgency"
              value={referralForm.urgency}
              onChange={(e) => setReferralForm({ ...referralForm, urgency: e.target.value })}
            >
              {['routine', 'urgent', 'emergency'].map((urgency) => (
                <option key={urgency} value={urgency}>
                  {urgency}
                </option>
              ))}
            </Select>
          </Stack>
          <Input
            label="Target facility"
            placeholder="Optional external facility"
            value={referralForm.targetFacility}
            onChange={(e) => setReferralForm({ ...referralForm, targetFacility: e.target.value })}
          />
          <Textarea
            label={t('Reason')}
            value={referralForm.reason}
            onChange={(e) => setReferralForm({ ...referralForm, reason: e.target.value })}
          />
        </Stack>
      </Modal>

      <Modal
        open={followUpOpen}
        onClose={() => setFollowUpOpen(false)}
        title="Book follow-up"
        description={selectedPatient ? `${fullName(selectedPatient)} - MRN ${selectedPatient.mrn ?? '-'}` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setFollowUpOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={followUpBusy} onClick={() => void saveFollowUp()}>
              Save follow-up
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input
            label="Follow-up date"
            type="date"
            value={followUpForm.followUpDate}
            onChange={(e) => setFollowUpForm({ ...followUpForm, followUpDate: e.target.value })}
          />
          <Input
            label="Follow-up advice"
            value={followUpForm.followUpAdvice}
            onChange={(e) => setFollowUpForm({ ...followUpForm, followUpAdvice: e.target.value })}
            placeholder="Review, reports, red-flag symptoms"
          />
          <Input
            label="Appointment slot ID (optional)"
            value={followUpForm.slotId}
            onChange={(e) => setFollowUpForm({ ...followUpForm, slotId: e.target.value })}
            placeholder="Slot UUID from scheduling"
          />
          <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
            Date and advice are saved on the encounter. Enter a slot ID to also book the appointment, or
            choose a slot in{' '}
            <a href="/appointments" style={{ textDecoration: 'underline' }}>
              Appointments
            </a>
            .
          </span>
        </Stack>
      </Modal>

      <Modal
        open={signOpen}
        onClose={() => setSignOpen(false)}
        title="Sign note"
        description="Enter your signing PIN. The note becomes immutable once signed."
        footer={
          <>
            <Button variant="outline" onClick={() => setSignOpen(false)}>
              Sign later
            </Button>
            <Button loading={signing} onClick={() => void confirmSign()}>
              Sign note
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input
            label="Signing PIN"
            type="password"
            value={signPin}
            onChange={(e) => setSignPin(e.target.value)}
          />
        </Stack>
      </Modal>
    </div>
  );
}