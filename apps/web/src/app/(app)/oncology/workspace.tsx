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
import { OncologyDepthPanel } from './oncology-depth-panel';

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

interface Diagnosis {
  id: string;
  patientId: string;
  cancerType: string;
  primarySite: string | null;
  histology: string | null;
  icdCode: string | null;
  stagingSystem: string | null;
  tnmT: string | null;
  tnmN: string | null;
  tnmM: string | null;
  overallStage: string | null;
  grade: string | null;
  diagnosisDate: string | null;
  oncologistName: string | null;
  status: string;
  notes: string | null;
}

interface OrderDrug {
  id: string;
  drugName: string;
  dosePerM2: number | null;
  doseMg: number | null;
  doseUnit: string;
  route: string;
  infusionDurationMin: number | null;
  dayNumber: number;
  notes: string | null;
}

interface ChemoOrder {
  id: string;
  patientId: string;
  diagnosisId: string | null;
  regimenName: string;
  regimenCode: string | null;
  cycleNumber: number;
  totalCycles: number | null;
  heightCm: number;
  weightKg: number;
  bsaM2: number;
  plannedDate: string | null;
  status: string;
  orderedByName: string | null;
  notes: string | null;
  drugs: OrderDrug[];
}

interface ChecklistItem {
  id: string;
  orderId: string;
  itemCode: string;
  itemName: string;
  category: string;
  required: boolean;
  checked: boolean;
  resultValue: string | null;
  notes: string | null;
  checkedAt: string | null;
}

interface DaycareAdmission {
  id: string;
  patientId: string;
  chemoOrderId: string | null;
  admissionNumber: string | null;
  unitName: string;
  resourceType: string | null;
  resourceLabel: string | null;
  attendingDoctor: string | null;
  status: string;
  admittedAt: string;
  dischargedAt: string | null;
  notes: string | null;
}

interface Infusion {
  id: string;
  patientId: string;
  chemoOrderId: string | null;
  daycareAdmissionId: string | null;
  drugName: string;
  dose: string | null;
  doseMg: number | null;
  rateMlPerHr: number | null;
  route: string;
  startTime: string;
  endTime: string | null;
  status: string;
  adverseReaction: string | null;
  reactionSeverity: string | null;
  reactionAction: string | null;
  notes: string | null;
}

interface SupportiveMed {
  id: string;
  patientId: string;
  chemoOrderId: string | null;
  drugName: string;
  dose: string | null;
  route: string | null;
  frequency: string | null;
  status: string;
  givenAt: string | null;
  notes: string | null;
}

interface FollowUp {
  id: string;
  patientId: string;
  diagnosisId: string | null;
  chemoOrderId: string | null;
  followUpDate: string;
  purpose: string | null;
  clinicianName: string | null;
  status: string;
  outcome: string | null;
  notes: string | null;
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
  if (status === 'completed' || status === 'cleared' || status === 'administered' || status === 'active' || status === 'remission') return 'success';
  if (status === 'cancelled' || status === 'closed' || status === 'missed' || status === 'stopped') return 'critical';
  if (status === 'in_progress' || status === 'running' || status === 'planned' || status === 'recurrence') return 'warning';
  if (status === 'scheduled' || status === 'admitted' || status === 'in_session') return 'information';
  return 'neutral';
}

interface DrugForm {
  drugName: string;
  dosePerM2: string;
  doseMg: string;
  doseUnit: string;
  route: string;
  infusionDurationMin: string;
  dayNumber: string;
}

const emptyDrug = (): DrugForm => ({
  drugName: '',
  dosePerM2: '',
  doseMg: '',
  doseUnit: 'mg',
  route: 'IV',
  infusionDurationMin: '',
  dayNumber: '1',
});

const emptyOrderForm = () => ({
  regimenName: '',
  regimenCode: '',
  cycleNumber: '1',
  totalCycles: '',
  heightCm: '',
  weightKg: '',
  plannedDate: '',
  orderedByName: '',
  notes: '',
  drugs: [emptyDrug()],
});

const emptyDiagnosisForm = () => ({
  cancerType: '',
  primarySite: '',
  histology: '',
  icdCode: '',
  stagingSystem: 'TNM',
  tnmT: '',
  tnmN: '',
  tnmM: '',
  overallStage: '',
  grade: '',
  diagnosisDate: '',
  oncologistName: '',
  notes: '',
});

/**
 * Oncology & Day Care: cancer diagnosis/staging, chemotherapy regimen cycle orders with BSA/dose
 * calculation, pre-chemo clearance checklist, day-care chair/bed admission, infusion record,
 * supportive medications and follow-up.
 */
export function OncologyWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const auth = useOptionalAuth();
  const permissions = auth?.user?.permissions ?? [];
  const canReadPatients = permissions.length === 0 || permissions.includes('patient:read:patient');
  const canWrite = permissions.length === 0 || permissions.includes('oncology:write:oncology');

  const [diagnoses, setDiagnoses] = useState<Diagnosis[]>([]);
  const [orders, setOrders] = useState<ChemoOrder[]>([]);
  const [admissions, setAdmissions] = useState<DaycareAdmission[]>([]);
  const [followUps, setFollowUps] = useState<FollowUp[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [modalError, setModalError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [diagnosisList, orderList, admissionList, followUpList] = await Promise.all([
        apiFetch<Diagnosis[]>('/oncology/diagnoses').catch(() => [] as Diagnosis[]),
        apiFetch<ChemoOrder[]>('/oncology/orders').catch(() => [] as ChemoOrder[]),
        apiFetch<DaycareAdmission[]>('/oncology/daycare/admissions').catch(() => [] as DaycareAdmission[]),
        apiFetch<FollowUp[]>('/oncology/follow-ups').catch(() => [] as FollowUp[]),
      ]);
      setDiagnoses(diagnosisList ?? []);
      setOrders(orderList ?? []);
      setAdmissions(admissionList ?? []);
      setFollowUps(followUpList ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load oncology data');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  useRealtimeRefresh(['oncology', 'encounter'], load);

  useEffect(() => {
    if (!canReadPatients) return;
    const ids = [
      ...new Set([
        ...diagnoses.map((d) => d.patientId),
        ...orders.map((o) => o.patientId),
        ...admissions.map((a) => a.patientId),
        ...followUps.map((f) => f.patientId),
      ]),
    ].filter((id) => id && !names[id]);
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
  }, [apiFetch, diagnoses, orders, admissions, followUps, names, canReadPatients]);

  // --- diagnosis / staging --------------------------------------------------

  const [diagnosisOpen, setDiagnosisOpen] = useState(false);
  const [diagPatientQuery, setDiagPatientQuery] = useState('');
  const [diagPatientResults, setDiagPatientResults] = useState<PatientSummary[]>([]);
  const [diagPatient, setDiagPatient] = useState<PatientSummary | null>(null);
  const [diagnosisForm, setDiagnosisForm] = useState(emptyDiagnosisForm());

  function openNewDiagnosis() {
    setDiagPatient(null);
    setDiagPatientQuery('');
    setDiagPatientResults([]);
    setDiagnosisForm(emptyDiagnosisForm());
    setModalError(null);
    setDiagnosisOpen(true);
  }

  async function searchDiagnosisPatients() {
    if (diagPatientQuery.trim().length < 2) {
      setDiagPatientResults([]);
      return;
    }
    try {
      setDiagPatientResults(
        (await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(diagPatientQuery.trim())}&size=8`)) ?? [],
      );
    } catch {
      setDiagPatientResults([]);
    }
  }

  async function saveDiagnosis() {
    if (!diagPatient) {
      setModalError('Select a patient before recording a cancer diagnosis.');
      return;
    }
    if (!diagnosisForm.cancerType.trim()) {
      setModalError('Cancer type / diagnosis is required.');
      return;
    }
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch('/oncology/diagnoses', {
        method: 'POST',
        body: JSON.stringify({
          patientId: diagPatient.id,
          cancerType: diagnosisForm.cancerType.trim(),
          primarySite: diagnosisForm.primarySite.trim() || undefined,
          histology: diagnosisForm.histology.trim() || undefined,
          icdCode: diagnosisForm.icdCode.trim() || undefined,
          stagingSystem: diagnosisForm.stagingSystem.trim() || undefined,
          tnmT: diagnosisForm.tnmT.trim() || undefined,
          tnmN: diagnosisForm.tnmN.trim() || undefined,
          tnmM: diagnosisForm.tnmM.trim() || undefined,
          overallStage: diagnosisForm.overallStage.trim() || undefined,
          grade: diagnosisForm.grade.trim() || undefined,
          diagnosisDate: diagnosisForm.diagnosisDate || undefined,
          oncologistName: diagnosisForm.oncologistName.trim() || undefined,
          notes: diagnosisForm.notes.trim() || undefined,
        }),
      });
      setDiagnosisOpen(false);
      setNotice('Cancer diagnosis recorded');
      await load();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to record the diagnosis');
    } finally {
      setBusy(false);
    }
  }

  const [editDiagTarget, setEditDiagTarget] = useState<Diagnosis | null>(null);
  const [editDiagForm, setEditDiagForm] = useState({
    status: 'active',
    overallStage: '',
    tnmT: '',
    tnmN: '',
    tnmM: '',
    grade: '',
    notes: '',
  });

  function openEditDiagnosis(diagnosis: Diagnosis) {
    setEditDiagTarget(diagnosis);
    setEditDiagForm({
      status: diagnosis.status,
      overallStage: diagnosis.overallStage ?? '',
      tnmT: diagnosis.tnmT ?? '',
      tnmN: diagnosis.tnmN ?? '',
      tnmM: diagnosis.tnmM ?? '',
      grade: diagnosis.grade ?? '',
      notes: diagnosis.notes ?? '',
    });
    setModalError(null);
  }

  async function saveDiagnosisUpdate() {
    if (!editDiagTarget) return;
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/oncology/diagnoses/${editDiagTarget.id}`, {
        method: 'PATCH',
        body: JSON.stringify({
          status: editDiagForm.status,
          overallStage: editDiagForm.overallStage.trim(),
          tnmT: editDiagForm.tnmT.trim(),
          tnmN: editDiagForm.tnmN.trim(),
          tnmM: editDiagForm.tnmM.trim(),
          grade: editDiagForm.grade.trim(),
          notes: editDiagForm.notes.trim(),
        }),
      });
      setEditDiagTarget(null);
      setNotice('Staging updated');
      await load();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to update staging');
    } finally {
      setBusy(false);
    }
  }

  // --- chemotherapy order ---------------------------------------------------

  const [orderOpen, setOrderOpen] = useState(false);
  const [orderPatientId, setOrderPatientId] = useState<string | null>(null);
  const [orderPatientLabel, setOrderPatientLabel] = useState('');
  const [orderPatientQuery, setOrderPatientQuery] = useState('');
  const [orderPatientResults, setOrderPatientResults] = useState<PatientSummary[]>([]);
  const [orderDiagnosisId, setOrderDiagnosisId] = useState('');
  const [orderForm, setOrderForm] = useState(emptyOrderForm());

  function openNewOrder(patientId?: string, diagnosisId?: string) {
    setOrderPatientId(patientId ?? null);
    setOrderPatientLabel(patientId ? names[patientId] ?? patientId.slice(0, 8) : '');
    setOrderPatientQuery('');
    setOrderPatientResults([]);
    setOrderDiagnosisId(diagnosisId ?? '');
    setOrderForm(emptyOrderForm());
    setModalError(null);
    setOrderOpen(true);
  }

  async function searchOrderPatients() {
    if (orderPatientQuery.trim().length < 2) {
      setOrderPatientResults([]);
      return;
    }
    try {
      setOrderPatientResults(
        (await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(orderPatientQuery.trim())}&size=8`)) ?? [],
      );
    } catch {
      setOrderPatientResults([]);
    }
  }

  function updateDrug(index: number, patch: Partial<DrugForm>) {
    setOrderForm((current) => ({
      ...current,
      drugs: current.drugs.map((drug, i) => (i === index ? { ...drug, ...patch } : drug)),
    }));
  }

  async function saveOrder() {
    if (!orderPatientId) {
      setModalError('Select a patient before ordering chemotherapy.');
      return;
    }
    if (!orderForm.regimenName.trim()) {
      setModalError('Regimen name is required.');
      return;
    }
    const height = numOrUndefined(orderForm.heightCm);
    const weight = numOrUndefined(orderForm.weightKg);
    if (!height || !weight) {
      setModalError('Height and weight are required to calculate BSA.');
      return;
    }
    const drugs = orderForm.drugs
      .filter((d) => d.drugName.trim())
      .map((d) => ({
        drugName: d.drugName.trim(),
        dosePerM2: numOrUndefined(d.dosePerM2),
        doseMg: numOrUndefined(d.doseMg),
        doseUnit: d.doseUnit.trim() || 'mg',
        route: d.route.trim() || 'IV',
        infusionDurationMin: numOrUndefined(d.infusionDurationMin),
        dayNumber: numOrUndefined(d.dayNumber) ?? 1,
      }));
    if (drugs.length === 0) {
      setModalError('Add at least one chemotherapy drug.');
      return;
    }
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch('/oncology/orders', {
        method: 'POST',
        body: JSON.stringify({
          patientId: orderPatientId,
          diagnosisId: orderDiagnosisId || undefined,
          regimenName: orderForm.regimenName.trim(),
          regimenCode: orderForm.regimenCode.trim() || undefined,
          cycleNumber: numOrUndefined(orderForm.cycleNumber) ?? 1,
          totalCycles: numOrUndefined(orderForm.totalCycles),
          heightCm: height,
          weightKg: weight,
          plannedDate: orderForm.plannedDate || undefined,
          orderedByName: orderForm.orderedByName.trim() || undefined,
          notes: orderForm.notes.trim() || undefined,
          drugs,
        }),
      });
      setOrderOpen(false);
      setNotice('Chemotherapy cycle ordered');
      await load();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to create the chemotherapy order');
    } finally {
      setBusy(false);
    }
  }

  async function changeOrderStatus(order: ChemoOrder, status: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/oncology/orders/${order.id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) });
      setNotice(`${order.regimenName}: ${formatStatus(status)}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to set ${status}`);
    } finally {
      setBusy(false);
    }
  }

  async function nextCycle(order: ChemoOrder) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/oncology/orders/${order.id}/next-cycle`, { method: 'POST', body: '{}' });
      setNotice(`${order.regimenName}: next cycle ordered`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to order the next cycle');
    } finally {
      setBusy(false);
    }
  }

  // --- pre-chemo checklist --------------------------------------------------

  const [checklistTarget, setChecklistTarget] = useState<ChemoOrder | null>(null);
  const [checklistList, setChecklistList] = useState<ChecklistItem[]>([]);
  const [checklistValues, setChecklistValues] = useState<Record<string, string>>({});

  async function openChecklist(order: ChemoOrder) {
    setChecklistTarget(order);
    setChecklistList([]);
    setChecklistValues({});
    setModalError(null);
    try {
      let items = await apiFetch<ChecklistItem[]>(`/oncology/orders/${order.id}/checklist`);
      if ((!items || items.length === 0) && canWrite) {
        items = await apiFetch<ChecklistItem[]>(`/oncology/orders/${order.id}/checklist/seed`, { method: 'POST' });
      }
      setChecklistList(items ?? []);
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to load the pre-chemo checklist');
    }
  }

  async function checkItem(item: ChecklistItem) {
    if (!checklistTarget) return;
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/oncology/orders/${checklistTarget.id}/checklist/${item.id}/check`, {
        method: 'PATCH',
        body: JSON.stringify({ resultValue: checklistValues[item.id]?.trim() || undefined }),
      });
      setChecklistList((await apiFetch<ChecklistItem[]>(`/oncology/orders/${checklistTarget.id}/checklist`)) ?? []);
      setChecklistValues((current) => ({ ...current, [item.id]: '' }));
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to update the checklist');
    } finally {
      setBusy(false);
    }
  }

  // --- day-care admission / chair-bed assignment ---------------------------

  const [admitTarget, setAdmitTarget] = useState<{ patientId: string; chemoOrderId: string } | null>(null);
  const [admitForm, setAdmitForm] = useState({ resourceType: 'chair', resourceLabel: '', attendingDoctor: '', notes: '' });

  function openAdmit(order: ChemoOrder) {
    setAdmitTarget({ patientId: order.patientId, chemoOrderId: order.id });
    setAdmitForm({ resourceType: 'chair', resourceLabel: '', attendingDoctor: order.orderedByName ?? '', notes: '' });
    setModalError(null);
  }

  async function saveAdmit() {
    if (!admitTarget) return;
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch('/oncology/daycare/admissions', {
        method: 'POST',
        body: JSON.stringify({
          patientId: admitTarget.patientId,
          chemoOrderId: admitTarget.chemoOrderId,
          resourceType: admitForm.resourceType,
          resourceLabel: admitForm.resourceLabel.trim() || undefined,
          attendingDoctor: admitForm.attendingDoctor.trim() || undefined,
          notes: admitForm.notes.trim() || undefined,
        }),
      });
      setAdmitTarget(null);
      setNotice('Day-care admission created');
      await load();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to admit the patient');
    } finally {
      setBusy(false);
    }
  }

  const [assignTarget, setAssignTarget] = useState<DaycareAdmission | null>(null);
  const [assignForm, setAssignForm] = useState({ resourceType: 'chair', resourceLabel: '' });

  function openAssignAdmission(admission: DaycareAdmission) {
    setAssignTarget(admission);
    setAssignForm({ resourceType: admission.resourceType ?? 'chair', resourceLabel: admission.resourceLabel ?? '' });
    setModalError(null);
  }

  async function saveAssignAdmission() {
    if (!assignTarget) return;
    if (!assignForm.resourceLabel.trim()) {
      setModalError('Chair or bed label is required.');
      return;
    }
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/oncology/daycare/admissions/${assignTarget.id}/assign`, {
        method: 'PATCH',
        body: JSON.stringify({ resourceType: assignForm.resourceType, resourceLabel: assignForm.resourceLabel.trim() }),
      });
      setAssignTarget(null);
      setNotice('Chair / bed assigned');
      await load();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to assign the chair / bed');
    } finally {
      setBusy(false);
    }
  }

  async function dischargeAdmission(admission: DaycareAdmission) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/oncology/daycare/admissions/${admission.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status: 'discharged' }),
      });
      setNotice('Day-care admission discharged');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to discharge the admission');
    } finally {
      setBusy(false);
    }
  }

  // --- infusion administration record --------------------------------------

  const [infusionTarget, setInfusionTarget] = useState<ChemoOrder | null>(null);
  const [infusionList, setInfusionList] = useState<Infusion[]>([]);
  const [infusionForm, setInfusionForm] = useState({ drugName: '', dose: '', rateMlPerHr: '', route: 'IV' });
  const [reactionTarget, setReactionTarget] = useState<Infusion | null>(null);
  const [reactionForm, setReactionForm] = useState({ reactionSeverity: 'mild', adverseReaction: '', reactionAction: '' });

  async function loadInfusions(orderId: string) {
    try {
      setInfusionList((await apiFetch<Infusion[]>(`/oncology/infusions?orderId=${orderId}`)) ?? []);
    } catch {
      setInfusionList([]);
    }
  }

  async function openInfusion(order: ChemoOrder) {
    setInfusionTarget(order);
    setInfusionList([]);
    setReactionTarget(null);
    const firstDrug = order.drugs?.[0];
    setInfusionForm({
      drugName: firstDrug?.drugName ?? '',
      dose: firstDrug?.doseMg != null ? String(firstDrug.doseMg) : '',
      rateMlPerHr: '',
      route: firstDrug?.route ?? 'IV',
    });
    setModalError(null);
    await loadInfusions(order.id);
  }

  async function startInfusion() {
    if (!infusionTarget) return;
    if (!infusionForm.drugName.trim()) {
      setModalError('Drug name is required.');
      return;
    }
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch('/oncology/infusions', {
        method: 'POST',
        body: JSON.stringify({
          patientId: infusionTarget.patientId,
          chemoOrderId: infusionTarget.id,
          drugName: infusionForm.drugName.trim(),
          dose: infusionForm.dose.trim() || undefined,
          rateMlPerHr: numOrUndefined(infusionForm.rateMlPerHr),
          route: infusionForm.route || undefined,
        }),
      });
      setInfusionForm({ ...infusionForm, dose: '', rateMlPerHr: '' });
      await loadInfusions(infusionTarget.id);
      await load();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to start the infusion');
    } finally {
      setBusy(false);
    }
  }

  async function endInfusion(infusion: Infusion) {
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/oncology/infusions/${infusion.id}`, {
        method: 'PATCH',
        body: JSON.stringify({ status: 'completed' }),
      });
      if (infusionTarget) await loadInfusions(infusionTarget.id);
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to end the infusion');
    } finally {
      setBusy(false);
    }
  }

  function openReaction(infusion: Infusion) {
    setReactionTarget(infusion);
    setReactionForm({
      reactionSeverity: infusion.reactionSeverity ?? 'mild',
      adverseReaction: infusion.adverseReaction ?? '',
      reactionAction: infusion.reactionAction ?? '',
    });
  }

  async function saveReaction() {
    if (!reactionTarget) return;
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/oncology/infusions/${reactionTarget.id}`, {
        method: 'PATCH',
        body: JSON.stringify({
          adverseReaction: reactionForm.adverseReaction.trim() || undefined,
          reactionSeverity: reactionForm.reactionSeverity,
          reactionAction: reactionForm.reactionAction.trim() || undefined,
        }),
      });
      setReactionTarget(null);
      if (infusionTarget) await loadInfusions(infusionTarget.id);
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to record the reaction');
    } finally {
      setBusy(false);
    }
  }

  // --- supportive medications ----------------------------------------------

  const [suppTarget, setSuppTarget] = useState<ChemoOrder | null>(null);
  const [suppList, setSuppList] = useState<SupportiveMed[]>([]);
  const [suppForm, setSuppForm] = useState({ drugName: '', dose: '', route: 'oral', frequency: '' });

  async function loadSupportive(orderId: string) {
    try {
      setSuppList((await apiFetch<SupportiveMed[]>(`/oncology/supportive-meds?orderId=${orderId}`)) ?? []);
    } catch {
      setSuppList([]);
    }
  }

  async function openSupportive(order: ChemoOrder) {
    setSuppTarget(order);
    setSuppList([]);
    setSuppForm({ drugName: '', dose: '', route: 'oral', frequency: '' });
    setModalError(null);
    await loadSupportive(order.id);
  }

  async function addSupportive() {
    if (!suppTarget) return;
    if (!suppForm.drugName.trim()) {
      setModalError('Drug name is required.');
      return;
    }
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch('/oncology/supportive-meds', {
        method: 'POST',
        body: JSON.stringify({
          patientId: suppTarget.patientId,
          chemoOrderId: suppTarget.id,
          drugName: suppForm.drugName.trim(),
          dose: suppForm.dose.trim() || undefined,
          route: suppForm.route || undefined,
          frequency: suppForm.frequency.trim() || undefined,
        }),
      });
      setSuppForm({ drugName: '', dose: '', route: suppForm.route, frequency: '' });
      await loadSupportive(suppTarget.id);
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to add the supportive medication');
    } finally {
      setBusy(false);
    }
  }

  async function administerSupportive(med: SupportiveMed) {
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch(`/oncology/supportive-meds/${med.id}/administer`, { method: 'PATCH', body: '{}' });
      if (suppTarget) await loadSupportive(suppTarget.id);
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to mark the medication administered');
    } finally {
      setBusy(false);
    }
  }

  // --- follow-up ------------------------------------------------------------

  const [followUpOpen, setFollowUpOpen] = useState(false);
  const [fuPatientQuery, setFuPatientQuery] = useState('');
  const [fuPatientResults, setFuPatientResults] = useState<PatientSummary[]>([]);
  const [fuPatient, setFuPatient] = useState<PatientSummary | null>(null);
  const [fuForm, setFuForm] = useState({ followUpDate: '', purpose: '', clinicianName: '', notes: '' });

  function openFollowUp() {
    setFuPatient(null);
    setFuPatientQuery('');
    setFuPatientResults([]);
    setFuForm({ followUpDate: '', purpose: '', clinicianName: '', notes: '' });
    setModalError(null);
    setFollowUpOpen(true);
  }

  async function searchFollowUpPatients() {
    if (fuPatientQuery.trim().length < 2) {
      setFuPatientResults([]);
      return;
    }
    try {
      setFuPatientResults(
        (await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(fuPatientQuery.trim())}&size=8`)) ?? [],
      );
    } catch {
      setFuPatientResults([]);
    }
  }

  async function saveFollowUp() {
    if (!fuPatient) {
      setModalError('Select a patient before scheduling follow-up.');
      return;
    }
    if (!fuForm.followUpDate) {
      setModalError('Follow-up date is required.');
      return;
    }
    setBusy(true);
    setModalError(null);
    try {
      await apiFetch('/oncology/follow-ups', {
        method: 'POST',
        body: JSON.stringify({
          patientId: fuPatient.id,
          followUpDate: fuForm.followUpDate,
          purpose: fuForm.purpose.trim() || undefined,
          clinicianName: fuForm.clinicianName.trim() || undefined,
          notes: fuForm.notes.trim() || undefined,
        }),
      });
      setFollowUpOpen(false);
      setNotice('Follow-up scheduled');
      await load();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to schedule the follow-up');
    } finally {
      setBusy(false);
    }
  }

  async function completeFollowUp(followUp: FollowUp) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/oncology/follow-ups/${followUp.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status: 'completed' }),
      });
      setNotice('Follow-up completed');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update the follow-up');
    } finally {
      setBusy(false);
    }
  }

  const orderPatientDiagnoses = diagnoses.filter((d) => d.patientId === orderPatientId);
  const bsaPreview = (() => {
    const h = numOrUndefined(orderForm.heightCm);
    const w = numOrUndefined(orderForm.weightKg);
    if (!h || !w) return null;
    return Math.sqrt((h * w) / 3600).toFixed(3);
  })();

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Oncology & Day Care')}
        description="Cancer diagnosis and staging, chemotherapy orders, pre-chemo checklist, day-care admissions, infusions and follow-up."
        actions={
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <Button variant="outline" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
            <Can anyOf="oncology:write:oncology">
              <>
                <Button variant="outline" onClick={openNewDiagnosis}>
                  New diagnosis
                </Button>
                <Button variant="outline" onClick={() => openNewOrder()}>
                  New chemo order
                </Button>
                <Button variant="outline" onClick={openFollowUp}>
                  New follow-up
                </Button>
              </>
            </Can>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Cancer diagnoses & staging</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>Diagnosis / site</TableHead>
                <TableHead>Staging</TableHead>
                <TableHead>Diagnosed</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {diagnoses.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No cancer diagnoses recorded.</TableCell>
                </TableRow>
              ) : null}
              {diagnoses.map((diagnosis) => (
                <TableRow key={diagnosis.id}>
                  <TableCell>{names[diagnosis.patientId] ?? diagnosis.patientId.slice(0, 8)}</TableCell>
                  <TableCell>
                    {diagnosis.cancerType}
                    {diagnosis.primarySite ? <span style={{ color: 'var(--sq-fg-muted)' }}> · {diagnosis.primarySite}</span> : null}
                  </TableCell>
                  <TableCell>
                    {diagnosis.overallStage ?? '—'}
                    {diagnosis.tnmT || diagnosis.tnmN || diagnosis.tnmM
                      ? ` · ${diagnosis.tnmT ?? 'T?'}${diagnosis.tnmN ?? 'N?'}${diagnosis.tnmM ?? 'M?'}`
                      : ''}
                  </TableCell>
                  <TableCell>{diagnosis.diagnosisDate ?? '—'}</TableCell>
                  <TableCell>
                    <Badge variant={statusTone(diagnosis.status)}>{formatStatus(diagnosis.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <Can anyOf="oncology:write:oncology">
                        <>
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => openEditDiagnosis(diagnosis)}>
                            Update staging
                          </Button>
                          <Button size="sm" disabled={busy} onClick={() => openNewOrder(diagnosis.patientId, diagnosis.id)}>
                            Order chemo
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
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Chemotherapy orders</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>Regimen / cycle</TableHead>
                <TableHead>BSA / doses</TableHead>
                <TableHead>Planned</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {orders.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No chemotherapy orders.</TableCell>
                </TableRow>
              ) : null}
              {orders.map((order) => (
                <TableRow key={order.id}>
                  <TableCell>{names[order.patientId] ?? order.patientId.slice(0, 8)}</TableCell>
                  <TableCell>
                    {order.regimenName}
                    {order.regimenCode ? <span style={{ color: 'var(--sq-fg-muted)' }}> · {order.regimenCode}</span> : null}
                    <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                      Cycle {order.cycleNumber}
                      {order.totalCycles != null ? ` of ${order.totalCycles}` : ''}
                    </div>
                  </TableCell>
                  <TableCell>
                    <div>BSA {Number(order.bsaM2).toFixed(3)} m²</div>
                    <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                      {order.drugs.map((d) => `${d.drugName} ${d.doseMg != null ? `${d.doseMg}${d.doseUnit}` : ''}`).join(', ') || '—'}
                    </div>
                  </TableCell>
                  <TableCell>{order.plannedDate ?? '—'}</TableCell>
                  <TableCell>
                    <Badge variant={statusTone(order.status)}>{formatStatus(order.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void openChecklist(order)}>
                        {t('Checklist')}
                      </Button>
                      <Can anyOf="oncology:write:oncology">
                        <>
                          {order.status === 'planned' ? (
                            <Button size="sm" disabled={busy} onClick={() => void changeOrderStatus(order, 'cleared')}>
                              Clear order
                            </Button>
                          ) : null}
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => openAdmit(order)}>
                            {t('Admit')}
                          </Button>
                        </>
                      </Can>
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void openInfusion(order)}>
                        {t('Infusion')}
                      </Button>
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void openSupportive(order)}>
                        Supportive meds
                      </Button>
                      <Can anyOf="oncology:write:oncology">
                        {order.status !== 'cancelled' && (order.totalCycles == null || order.cycleNumber < order.totalCycles) ? (
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void nextCycle(order)}>
                            Next cycle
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
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Day-care admissions</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>Admission</TableHead>
                <TableHead>Chair / bed</TableHead>
                <TableHead>{t('Admitted')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {admissions.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No day-care admissions.</TableCell>
                </TableRow>
              ) : null}
              {admissions.map((admission) => (
                <TableRow key={admission.id}>
                  <TableCell>{names[admission.patientId] ?? admission.patientId.slice(0, 8)}</TableCell>
                  <TableCell>
                    {admission.admissionNumber ?? '—'} · {admission.unitName}
                  </TableCell>
                  <TableCell>
                    {admission.resourceLabel ? `${formatStatus(admission.resourceType)} ${admission.resourceLabel}` : '—'}
                  </TableCell>
                  <TableCell>{new Date(admission.admittedAt).toLocaleString()}</TableCell>
                  <TableCell>
                    <Badge variant={statusTone(admission.status)}>{formatStatus(admission.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <Can anyOf="oncology:write:oncology">
                        {admission.status !== 'discharged' ? (
                          <>
                            <Button size="sm" variant="outline" disabled={busy} onClick={() => openAssignAdmission(admission)}>
                              Assign chair / bed
                            </Button>
                            <Button size="sm" disabled={busy} onClick={() => void dischargeAdmission(admission)}>
                              {t('Discharge')}
                            </Button>
                          </>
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
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Follow-ups</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Date')}</TableHead>
                <TableHead>{t('Purpose')}</TableHead>
                <TableHead>{t('Clinician')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {followUps.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No follow-ups scheduled.</TableCell>
                </TableRow>
              ) : null}
              {followUps.map((followUp) => (
                <TableRow key={followUp.id}>
                  <TableCell>{names[followUp.patientId] ?? followUp.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{followUp.followUpDate}</TableCell>
                  <TableCell>{followUp.purpose ?? '—'}</TableCell>
                  <TableCell>{followUp.clinicianName ?? '—'}</TableCell>
                  <TableCell>
                    <Badge variant={statusTone(followUp.status)}>{formatStatus(followUp.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="oncology:write:oncology">
                      {followUp.status === 'scheduled' ? (
                        <Button size="sm" disabled={busy} onClick={() => void completeFollowUp(followUp)}>
                          Complete follow-up
                        </Button>
                      ) : null}
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <OncologyDepthPanel apiFetch={apiFetch} />
      </Stack>

      <Modal
        open={diagnosisOpen}
        onClose={() => setDiagnosisOpen(false)}
        title="New cancer diagnosis"
        size="lg"
        footer={
          <>
            <Button variant="outline" onClick={() => setDiagnosisOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void saveDiagnosis()}>
              Save diagnosis
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
            <div style={{ flex: 1 }}>
              <Input label={t('Patient search')} value={diagPatientQuery} onChange={(e) => setDiagPatientQuery(e.target.value)} placeholder={t('Name, MRN or phone')} />
            </div>
            <Button variant="outline" onClick={() => void searchDiagnosisPatients()}>
              {t('Search')}
            </Button>
          </div>
          {diagPatientResults.length > 0 ? (
            <div style={{ display: 'grid', gap: 6 }}>
              {diagPatientResults.map((p) => (
                <Button key={p.id} variant={diagPatient?.id === p.id ? 'primary' : 'outline'} onClick={() => setDiagPatient(p)}>
                  {fullName(p)} · {p.mrn ?? p.id.slice(0, 8)}
                </Button>
              ))}
            </div>
          ) : null}
          {diagPatient ? <Badge variant="information">Selected: {fullName(diagPatient)}</Badge> : null}
          <div style={{ display: 'flex', gap: 12 }}>
            <Input label="Cancer type / diagnosis" value={diagnosisForm.cancerType} onChange={(e) => setDiagnosisForm({ ...diagnosisForm, cancerType: e.target.value })} placeholder="e.g. Carcinoma breast" />
            <Input label="Primary site" value={diagnosisForm.primarySite} onChange={(e) => setDiagnosisForm({ ...diagnosisForm, primarySite: e.target.value })} placeholder="e.g. Left breast" />
          </div>
          <div style={{ display: 'flex', gap: 12 }}>
            <Input label="Histology" value={diagnosisForm.histology} onChange={(e) => setDiagnosisForm({ ...diagnosisForm, histology: e.target.value })} placeholder="e.g. Invasive ductal carcinoma" />
            <Input label="ICD code" value={diagnosisForm.icdCode} onChange={(e) => setDiagnosisForm({ ...diagnosisForm, icdCode: e.target.value })} placeholder="e.g. C50.9" />
          </div>
          <div style={{ display: 'flex', gap: 12 }}>
            <Select label="Staging system" value={diagnosisForm.stagingSystem} onChange={(e) => setDiagnosisForm({ ...diagnosisForm, stagingSystem: e.target.value })}>
              <option value="TNM">TNM</option>
              <option value="FIGO">FIGO</option>
              <option value="Ann Arbor">Ann Arbor</option>
            </Select>
            <Input label={t('Overall stage')} value={diagnosisForm.overallStage} onChange={(e) => setDiagnosisForm({ ...diagnosisForm, overallStage: e.target.value })} placeholder="e.g. Stage IIA" />
            <Input label={t('Grade')} value={diagnosisForm.grade} onChange={(e) => setDiagnosisForm({ ...diagnosisForm, grade: e.target.value })} placeholder="e.g. G2" />
          </div>
          <div style={{ display: 'flex', gap: 12 }}>
            <Input label="TNM T" value={diagnosisForm.tnmT} onChange={(e) => setDiagnosisForm({ ...diagnosisForm, tnmT: e.target.value })} placeholder="e.g. T2" />
            <Input label="TNM N" value={diagnosisForm.tnmN} onChange={(e) => setDiagnosisForm({ ...diagnosisForm, tnmN: e.target.value })} placeholder="e.g. N1" />
            <Input label="TNM M" value={diagnosisForm.tnmM} onChange={(e) => setDiagnosisForm({ ...diagnosisForm, tnmM: e.target.value })} placeholder="e.g. M0" />
          </div>
          <div style={{ display: 'flex', gap: 12 }}>
            <Input label="Diagnosis date" type="date" value={diagnosisForm.diagnosisDate} onChange={(e) => setDiagnosisForm({ ...diagnosisForm, diagnosisDate: e.target.value })} />
            <Input label="Oncologist" value={diagnosisForm.oncologistName} onChange={(e) => setDiagnosisForm({ ...diagnosisForm, oncologistName: e.target.value })} />
          </div>
          <Textarea label="Diagnosis notes" value={diagnosisForm.notes} onChange={(e) => setDiagnosisForm({ ...diagnosisForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(editDiagTarget)}
        onClose={() => setEditDiagTarget(null)}
        title="Update cancer staging"
        description={editDiagTarget?.cancerType}
        footer={
          <>
            <Button variant="outline" onClick={() => setEditDiagTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void saveDiagnosisUpdate()}>
              Save staging
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Select label={t('Status')} value={editDiagForm.status} onChange={(e) => setEditDiagForm({ ...editDiagForm, status: e.target.value })}>
            <option value="active">{t('Active')}</option>
            <option value="remission">Remission</option>
            <option value="recurrence">Recurrence</option>
            <option value="closed">{t('Closed')}</option>
          </Select>
          <div style={{ display: 'flex', gap: 12 }}>
            <Input label={t('Overall stage')} value={editDiagForm.overallStage} onChange={(e) => setEditDiagForm({ ...editDiagForm, overallStage: e.target.value })} />
            <Input label={t('Grade')} value={editDiagForm.grade} onChange={(e) => setEditDiagForm({ ...editDiagForm, grade: e.target.value })} />
          </div>
          <div style={{ display: 'flex', gap: 12 }}>
            <Input label="TNM T" value={editDiagForm.tnmT} onChange={(e) => setEditDiagForm({ ...editDiagForm, tnmT: e.target.value })} />
            <Input label="TNM N" value={editDiagForm.tnmN} onChange={(e) => setEditDiagForm({ ...editDiagForm, tnmN: e.target.value })} />
            <Input label="TNM M" value={editDiagForm.tnmM} onChange={(e) => setEditDiagForm({ ...editDiagForm, tnmM: e.target.value })} />
          </div>
          <Textarea label="Staging notes" value={editDiagForm.notes} onChange={(e) => setEditDiagForm({ ...editDiagForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={orderOpen}
        onClose={() => setOrderOpen(false)}
        title="New chemotherapy cycle order"
        size="lg"
        footer={
          <>
            <Button variant="outline" onClick={() => setOrderOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void saveOrder()}>
              Order chemotherapy
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          {!orderPatientId ? (
            <>
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
                <div style={{ flex: 1 }}>
                  <Input label={t('Patient search')} value={orderPatientQuery} onChange={(e) => setOrderPatientQuery(e.target.value)} placeholder={t('Name, MRN or phone')} />
                </div>
                <Button variant="outline" onClick={() => void searchOrderPatients()}>
                  {t('Search')}
                </Button>
              </div>
              {orderPatientResults.length > 0 ? (
                <div style={{ display: 'grid', gap: 6 }}>
                  {orderPatientResults.map((p) => (
                    <Button
                      key={p.id}
                      variant="outline"
                      onClick={() => {
                        setOrderPatientId(p.id);
                        setOrderPatientLabel(fullName(p));
                        setOrderDiagnosisId('');
                      }}
                    >
                      {fullName(p)} · {p.mrn ?? p.id.slice(0, 8)}
                    </Button>
                  ))}
                </div>
              ) : null}
            </>
          ) : (
            <Badge variant="information">Patient: {orderPatientLabel}</Badge>
          )}
          {orderPatientId ? (
            <Select label="Cancer diagnosis" value={orderDiagnosisId} onChange={(e) => setOrderDiagnosisId(e.target.value)}>
              <option value="">No linked diagnosis</option>
              {orderPatientDiagnoses.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.cancerType} {d.overallStage ? `· ${d.overallStage}` : ''}
                </option>
              ))}
            </Select>
          ) : null}
          <div style={{ display: 'flex', gap: 12 }}>
            <Input label="Regimen" value={orderForm.regimenName} onChange={(e) => setOrderForm({ ...orderForm, regimenName: e.target.value })} placeholder="e.g. AC (Doxorubicin + Cyclophosphamide)" />
            <Input label="Regimen code" value={orderForm.regimenCode} onChange={(e) => setOrderForm({ ...orderForm, regimenCode: e.target.value })} placeholder="e.g. AC-21" />
          </div>
          <div style={{ display: 'flex', gap: 12 }}>
            <Input label="Cycle number" type="number" value={orderForm.cycleNumber} onChange={(e) => setOrderForm({ ...orderForm, cycleNumber: e.target.value })} />
            <Input label="Total cycles" type="number" value={orderForm.totalCycles} onChange={(e) => setOrderForm({ ...orderForm, totalCycles: e.target.value })} />
            <Input label="Planned date" type="date" value={orderForm.plannedDate} onChange={(e) => setOrderForm({ ...orderForm, plannedDate: e.target.value })} />
          </div>
          <div style={{ display: 'flex', gap: 12 }}>
            <Input label={t('Height (cm)')} type="number" step="0.1" value={orderForm.heightCm} onChange={(e) => setOrderForm({ ...orderForm, heightCm: e.target.value })} />
            <Input label={t('Weight (kg)')} type="number" step="0.1" value={orderForm.weightKg} onChange={(e) => setOrderForm({ ...orderForm, weightKg: e.target.value })} />
            <Input label="Ordering oncologist" value={orderForm.orderedByName} onChange={(e) => setOrderForm({ ...orderForm, orderedByName: e.target.value })} />
          </div>
          {bsaPreview ? (
            <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Calculated BSA (Mosteller): {bsaPreview} m² — drug doses are computed on the server.</span>
          ) : null}
          <div style={{ fontSize: 13, fontWeight: 600 }}>Regimen drugs</div>
          {orderForm.drugs.map((drug, index) => (
            <div key={index} style={{ display: 'grid', gap: 8, border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
                <div style={{ flex: 1 }}>
                  <Input label={`Drug ${index + 1}`} value={drug.drugName} onChange={(e) => updateDrug(index, { drugName: e.target.value })} placeholder="e.g. Doxorubicin" />
                </div>
                {orderForm.drugs.length > 1 ? (
                  <Button
                    variant="outline"
                    onClick={() => setOrderForm((current) => ({ ...current, drugs: current.drugs.filter((_, i) => i !== index) }))}
                  >
                    {t('Remove')}
                  </Button>
                ) : null}
              </div>
              <div style={{ display: 'flex', gap: 8 }}>
                <Input label={`Dose per m² (${index + 1})`} type="number" step="0.01" value={drug.dosePerM2} onChange={(e) => updateDrug(index, { dosePerM2: e.target.value })} />
                <Input label={`Or fixed dose (${index + 1})`} type="number" step="0.01" value={drug.doseMg} onChange={(e) => updateDrug(index, { doseMg: e.target.value })} />
                <Input label={`Dose unit (${index + 1})`} value={drug.doseUnit} onChange={(e) => updateDrug(index, { doseUnit: e.target.value })} />
              </div>
              <div style={{ display: 'flex', gap: 8 }}>
                <Input label={`Route (${index + 1})`} value={drug.route} onChange={(e) => updateDrug(index, { route: e.target.value })} />
                <Input label={`Infusion minutes (${index + 1})`} type="number" value={drug.infusionDurationMin} onChange={(e) => updateDrug(index, { infusionDurationMin: e.target.value })} />
                <Input label={`Day (${index + 1})`} type="number" value={drug.dayNumber} onChange={(e) => updateDrug(index, { dayNumber: e.target.value })} />
              </div>
            </div>
          ))}
          <Button variant="outline" onClick={() => setOrderForm((current) => ({ ...current, drugs: [...current.drugs, emptyDrug()] }))}>
            Add drug
          </Button>
          <Textarea label="Order notes" value={orderForm.notes} onChange={(e) => setOrderForm({ ...orderForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(checklistTarget)}
        onClose={() => setChecklistTarget(null)}
        title="Pre-chemo labs clearance checklist"
        description={checklistTarget ? `${checklistTarget.regimenName} · cycle ${checklistTarget.cycleNumber}` : undefined}
        size="lg"
        footer={
          <Button variant="outline" onClick={() => setChecklistTarget(null)}>
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          {checklistList.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No checklist items.</span> : null}
          {checklistList.map((item) => (
            <div key={item.id} style={{ borderBottom: '1px solid var(--sq-border)', paddingBottom: 8, display: 'grid', gap: 6 }}>
              <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
                <strong style={{ fontSize: 14 }}>{item.itemName}</strong>
                <Badge variant={item.required ? 'warning' : 'neutral'}>{item.required ? 'Required' : 'Optional'}</Badge>
                <Badge variant={item.checked ? 'success' : 'neutral'}>{item.checked ? 'Checked' : 'Pending'}</Badge>
                {item.resultValue ? <span style={{ fontSize: 13 }}>Result: {item.resultValue}</span> : null}
              </div>
              {!item.checked && canWrite ? (
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
                  <div style={{ flex: 1 }}>
                    <Input
                      label={`Result for ${item.itemCode}`}
                      value={checklistValues[item.id] ?? ''}
                      onChange={(e) => setChecklistValues((current) => ({ ...current, [item.id]: e.target.value }))}
                      placeholder="e.g. Hb 11.2, ANC 2.4, platelets 180"
                    />
                  </div>
                  <Button variant="outline" disabled={busy} onClick={() => void checkItem(item)}>
                    Mark checked
                  </Button>
                </div>
              ) : null}
            </div>
          ))}
        </Stack>
      </Modal>

      <Modal
        open={Boolean(admitTarget)}
        onClose={() => setAdmitTarget(null)}
        title="Day-care admission"
        footer={
          <>
            <Button variant="outline" onClick={() => setAdmitTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void saveAdmit()}>
              Admit to day care
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Select label="Resource type" value={admitForm.resourceType} onChange={(e) => setAdmitForm({ ...admitForm, resourceType: e.target.value })}>
            <option value="chair">Chemo chair</option>
            <option value="bed">{t('Day-care bed')}</option>
          </Select>
          <Input label={t('Chair / bed label')} value={admitForm.resourceLabel} onChange={(e) => setAdmitForm({ ...admitForm, resourceLabel: e.target.value })} placeholder="e.g. Chair 3" />
          <Input label="Attending doctor" value={admitForm.attendingDoctor} onChange={(e) => setAdmitForm({ ...admitForm, attendingDoctor: e.target.value })} />
          <Textarea label="Admission notes" value={admitForm.notes} onChange={(e) => setAdmitForm({ ...admitForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(assignTarget)}
        onClose={() => setAssignTarget(null)}
        title="Assign day-care chair / bed"
        description={assignTarget?.admissionNumber ?? undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setAssignTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void saveAssignAdmission()}>
              {t('Save assignment')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Select label="Resource type" value={assignForm.resourceType} onChange={(e) => setAssignForm({ ...assignForm, resourceType: e.target.value })}>
            <option value="chair">Chemo chair</option>
            <option value="bed">{t('Day-care bed')}</option>
          </Select>
          <Input label={t('Chair / bed label')} value={assignForm.resourceLabel} onChange={(e) => setAssignForm({ ...assignForm, resourceLabel: e.target.value })} placeholder="e.g. Bed 2" />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(infusionTarget)}
        onClose={() => {
          setInfusionTarget(null);
          setReactionTarget(null);
        }}
        title="Infusion administration record"
        description={infusionTarget ? `${infusionTarget.regimenName} · cycle ${infusionTarget.cycleNumber}` : undefined}
        size="lg"
        footer={
          <Button
            variant="outline"
            onClick={() => {
              setInfusionTarget(null);
              setReactionTarget(null);
            }}
          >
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          {infusionList.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No infusions recorded.</span> : null}
          {infusionList.map((infusion) => (
            <div key={infusion.id} style={{ borderBottom: '1px solid var(--sq-border)', paddingBottom: 8, display: 'grid', gap: 4 }}>
              <div style={{ fontSize: 14 }}>
                <strong>{infusion.drugName}</strong> {infusion.dose ? `· ${infusion.dose}` : ''} {infusion.rateMlPerHr != null ? `· ${infusion.rateMlPerHr} ml/hr` : ''} · {infusion.route}
                {' · '}
                <Badge variant={statusTone(infusion.status)}>{formatStatus(infusion.status)}</Badge>
              </div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                Start {new Date(infusion.startTime).toLocaleString()} · End {infusion.endTime ? new Date(infusion.endTime).toLocaleString() : '—'}
              </div>
              {infusion.adverseReaction ? (
                <div style={{ fontSize: 12 }}>
                  Reaction: {infusion.adverseReaction} · {formatStatus(infusion.reactionSeverity)} · Action: {infusion.reactionAction ?? '—'}
                </div>
              ) : null}
              {canWrite ? (
                <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                  {infusion.status === 'running' ? (
                    <Button size="sm" variant="outline" disabled={busy} onClick={() => void endInfusion(infusion)}>
                      End infusion
                    </Button>
                  ) : null}
                  <Button size="sm" variant="outline" disabled={busy} onClick={() => openReaction(infusion)}>
                    {t('Reaction')}
                  </Button>
                </div>
              ) : null}
            </div>
          ))}
          {canWrite && reactionTarget ? (
            <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10, display: 'grid', gap: 8 }}>
              <div style={{ fontSize: 13, fontWeight: 600 }}>Adverse reaction — {reactionTarget.drugName}</div>
              <Select label="Reaction severity" value={reactionForm.reactionSeverity} onChange={(e) => setReactionForm({ ...reactionForm, reactionSeverity: e.target.value })}>
                <option value="none">{t('None')}</option>
                <option value="mild">{t('Mild')}</option>
                <option value="moderate">{t('Moderate')}</option>
                <option value="severe">{t('Severe')}</option>
              </Select>
              <Input label="Adverse reaction" value={reactionForm.adverseReaction} onChange={(e) => setReactionForm({ ...reactionForm, adverseReaction: e.target.value })} placeholder="e.g. Chills, rash, extravasation" />
              <Input label="Reaction action taken" value={reactionForm.reactionAction} onChange={(e) => setReactionForm({ ...reactionForm, reactionAction: e.target.value })} placeholder="e.g. Infusion stopped, antihistamine given" />
              <Button loading={busy} onClick={() => void saveReaction()}>
                Save reaction
              </Button>
            </div>
          ) : null}
          {canWrite ? (
            <div style={{ borderTop: '1px solid var(--sq-border)', paddingTop: 10, display: 'grid', gap: 8 }}>
              <div style={{ fontSize: 13, fontWeight: 600 }}>Start infusion</div>
              <div style={{ display: 'flex', gap: 8 }}>
                <Input label="Infusion drug" value={infusionForm.drugName} onChange={(e) => setInfusionForm({ ...infusionForm, drugName: e.target.value })} />
                <Input label="Infusion dose" value={infusionForm.dose} onChange={(e) => setInfusionForm({ ...infusionForm, dose: e.target.value })} />
              </div>
              <div style={{ display: 'flex', gap: 8 }}>
                <Input label="Rate (ml/hr)" type="number" step="0.1" value={infusionForm.rateMlPerHr} onChange={(e) => setInfusionForm({ ...infusionForm, rateMlPerHr: e.target.value })} />
                <Select label="Infusion route" value={infusionForm.route} onChange={(e) => setInfusionForm({ ...infusionForm, route: e.target.value })}>
                  <option value="IV">{t('IV')}</option>
                  <option value="SC">SC</option>
                  <option value="IM">IM</option>
                </Select>
              </div>
              <Button loading={busy} onClick={() => void startInfusion()}>
                Start infusion
              </Button>
            </div>
          ) : null}
        </Stack>
      </Modal>

      <Modal
        open={Boolean(suppTarget)}
        onClose={() => setSuppTarget(null)}
        title="Supportive medications"
        description={suppTarget ? `${suppTarget.regimenName} · cycle ${suppTarget.cycleNumber}` : undefined}
        footer={
          <Button variant="outline" onClick={() => setSuppTarget(null)}>
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          {suppList.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No supportive medications recorded.</span> : null}
          {suppList.map((med) => (
            <div key={med.id} style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap', fontSize: 13, borderBottom: '1px solid var(--sq-border)', paddingBottom: 6 }}>
              <span>
                {med.drugName} {med.dose ? `· ${med.dose}` : ''} {med.route ? `· ${med.route}` : ''} {med.frequency ? `· ${med.frequency}` : ''}
              </span>
              <Badge variant={statusTone(med.status)}>{formatStatus(med.status)}</Badge>
              {canWrite && med.status !== 'administered' ? (
                <Button size="sm" variant="outline" disabled={busy} onClick={() => void administerSupportive(med)}>
                  {t('Administer')}
                </Button>
              ) : null}
            </div>
          ))}
          {canWrite ? (
            <>
              <div style={{ display: 'flex', gap: 8 }}>
                <Input label="Supportive drug" value={suppForm.drugName} onChange={(e) => setSuppForm({ ...suppForm, drugName: e.target.value })} placeholder="e.g. Ondansetron" />
                <Input label="Supportive dose" value={suppForm.dose} onChange={(e) => setSuppForm({ ...suppForm, dose: e.target.value })} placeholder="e.g. 8 mg" />
              </div>
              <div style={{ display: 'flex', gap: 8 }}>
                <Select label="Supportive route" value={suppForm.route} onChange={(e) => setSuppForm({ ...suppForm, route: e.target.value })}>
                  <option value="oral">{t('Oral')}</option>
                  <option value="iv">{t('IV')}</option>
                  <option value="sc">Subcutaneous</option>
                </Select>
                <Input label={t('Frequency')} value={suppForm.frequency} onChange={(e) => setSuppForm({ ...suppForm, frequency: e.target.value })} placeholder="e.g. SOS / 8 hourly" />
              </div>
              <Button loading={busy} onClick={() => void addSupportive()}>
                Add supportive medication
              </Button>
            </>
          ) : null}
        </Stack>
      </Modal>

      <Modal
        open={followUpOpen}
        onClose={() => setFollowUpOpen(false)}
        title="Schedule follow-up"
        footer={
          <>
            <Button variant="outline" onClick={() => setFollowUpOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void saveFollowUp()}>
              Schedule follow-up
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
            <div style={{ flex: 1 }}>
              <Input label={t('Patient search')} value={fuPatientQuery} onChange={(e) => setFuPatientQuery(e.target.value)} placeholder={t('Name, MRN or phone')} />
            </div>
            <Button variant="outline" onClick={() => void searchFollowUpPatients()}>
              {t('Search')}
            </Button>
          </div>
          {fuPatientResults.length > 0 ? (
            <div style={{ display: 'grid', gap: 6 }}>
              {fuPatientResults.map((p) => (
                <Button key={p.id} variant={fuPatient?.id === p.id ? 'primary' : 'outline'} onClick={() => setFuPatient(p)}>
                  {fullName(p)} · {p.mrn ?? p.id.slice(0, 8)}
                </Button>
              ))}
            </div>
          ) : null}
          {fuPatient ? <Badge variant="information">Selected: {fullName(fuPatient)}</Badge> : null}
          <div style={{ display: 'flex', gap: 12 }}>
            <Input label={t('Follow-up date')} type="date" value={fuForm.followUpDate} onChange={(e) => setFuForm({ ...fuForm, followUpDate: e.target.value })} />
            <Input label={t('Clinician')} value={fuForm.clinicianName} onChange={(e) => setFuForm({ ...fuForm, clinicianName: e.target.value })} />
          </div>
          <Input label={t('Purpose')} value={fuForm.purpose} onChange={(e) => setFuForm({ ...fuForm, purpose: e.target.value })} placeholder="e.g. Post-cycle review and CBC" />
          <Textarea label="Follow-up notes" value={fuForm.notes} onChange={(e) => setFuForm({ ...fuForm, notes: e.target.value })} />
        </Stack>
      </Modal>
    </div>
  );
}
