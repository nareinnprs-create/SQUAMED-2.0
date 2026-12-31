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
import { humanizeLabel } from '@/lib/labels';
import { PageSkeleton } from '@/components/ux/page-skeleton';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

interface OtRoom {
  id: string;
  name: string;
  code: string;
  status: string;
}

interface Schedule {
  id: string;
  patientId: string;
  patientName?: string | null;
  procedureName: string;
  procedureCode: string | null;
  specialty: string | null;
  status: string;
  scheduledStartAt: string | null;
  scheduledEndAt: string | null;
  consentId?: string | null;
}

interface ChecklistItem {
  id: string;
  checklistItem: string;
  category: string | null;
  checked: boolean;
}

interface WhoChecklist {
  signIn: ChecklistItem[];
  timeOut: ChecklistItem[];
  signOut: ChecklistItem[];
}

interface Consumable {
  id: string;
  name: string;
  quantity: number;
}

interface TeamMember {
  id: string;
  staffName: string;
  role: string;
}

interface Instrument {
  id: string;
  instrumentName: string;
  setName: string | null;
  status: string;
}

interface Implant {
  id: string;
  implantName: string;
  catalogNumber: string | null;
  lotNumber: string | null;
  expiryDate: string | null;
  quantity: number;
  notes: string | null;
}

interface Allocation {
  id: string;
  otRoomId: string;
  startTime: string;
  endTime: string | null;
  status: string;
}

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

type DetailTab = 'team' | 'instruments' | 'implants' | 'ot' | 'ssi';

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

function hasPermission(permissions: string[], required: string): boolean {
  if (permissions.length === 0) return true;
  const requiredParts = required.split(':');
  return permissions.some((granted) => {
    if (granted === required) return true;
    const grantedParts = granted.split(':');
    if (grantedParts.length < 2 || requiredParts.length < 2) return false;
    if (grantedParts[0] !== '*' && grantedParts[0] !== requiredParts[0]) return false;
    if (grantedParts[1] !== '*' && grantedParts[1] !== requiredParts[1]) return false;
    if (
      grantedParts.length > 2 &&
      requiredParts.length > 2 &&
      grantedParts[2] !== '*' &&
      grantedParts[2] !== requiredParts[2]
    ) {
      return false;
    }
    return true;
  });
}

function statusTone(status: string): BadgeVariant {
  const s = status.toLowerCase();
  if (s === 'completed') return 'success';
  if (s === 'started') return 'warning';
  if (s === 'cancelled') return 'critical';
  if (s === 'checklist_done') return 'information';
  return 'neutral';
}

function roomTone(status: string): BadgeVariant {
  const s = status.toLowerCase();
  return s === 'available' || s === 'operational' ? 'success' : 'warning';
}

function toLocalInput(iso: string | null | undefined): string {
  if (!iso) return '';
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return '';
  const pad = (value: number) => String(value).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

const CHECKLIST_STAGES = [
  { key: 'sign_in', label: 'Sign in (before induction)' },
  { key: 'time_out', label: 'Time out (before incision)' },
  { key: 'sign_out', label: 'Sign out (before leaving theatre)' },
] as const;

const TEAM_ROLES = ['surgeon', 'assistant', 'anaesthetist', 'nurse', 'scout', 'technician', 'perfusionist'];
const INSTRUMENT_STATUSES = ['booked', 'checked_in', 'sterilized', 'in_use', 'returned', 'decontaminated'];
const DETAIL_TABS: { key: DetailTab; label: string }[] = [
  { key: 'team', label: 'Team' },
  { key: 'instruments', label: 'Instruments' },
  { key: 'implants', label: 'Implants' },
  { key: 'ot', label: 'OT allocation' },
  { key: 'ssi', label: 'SSI flag' },
];

/**
 * OT / Surgery: the theatre list, the WHO surgical safety checklist, consumables, intra-op and
 * post-op notes, and the anaesthesia record with monitoring.
 */
export function SurgeryWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const auth = useOptionalAuth();
  const permissions = auth?.user?.permissions ?? [];
  const canReadPatients = hasPermission(permissions, 'patient:read:patient');
  const canWriteSurgery = hasPermission(permissions, 'surgery:write:surgery');
  const [rooms, setRooms] = useState<OtRoom[]>([]);
  const [schedules, setSchedules] = useState<Schedule[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [roomList, scheduleList] = await Promise.all([
        apiFetch<OtRoom[]>('/surgery/ot-rooms'),
        apiFetch<Schedule[]>('/surgery/schedules'),
      ]);
      setRooms(roomList ?? []);
      setSchedules(scheduleList ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the theatre list');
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
  useRealtimeRefresh(['anaesthesia', 'encounter'], load);

  const patientLabel = (patientId: string | null | undefined, patientName?: string | null) =>
    patientName || (patientId ? names[patientId] ?? patientId.slice(0, 8) : '-');

  useEffect(() => {
    if (!canReadPatients) return;
    const ids = [...new Set(schedules.filter((s) => !s.patientName).map((s) => s.patientId))].filter(
      (id) => id && names[id] === undefined,
    );
    if (ids.length === 0) return;
    let cancelled = false;
    void Promise.all(
      ids.slice(0, 25).map((id) =>
        apiFetch<PatientSummary>(`/patients/${id}`)
          .then((p) => [id, fullName(p) || id.slice(0, 8)] as const)
          .catch(() => [id, id.slice(0, 8)] as const),
      ),
    ).then((pairs) => {
      if (!cancelled) setNames((current) => ({ ...current, ...Object.fromEntries(pairs) }));
    });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, schedules, names, canReadPatients]);

  const [consentTarget, setConsentTarget] = useState<Schedule | null>(null);
  const [consentSignedBy, setConsentSignedBy] = useState('');

  async function recordConsent() {
    if (!consentTarget || !consentSignedBy.trim()) return;
    setBusy(true);
    setError(null);
    try {
      const consent = await apiFetch<{ id: string }>('/consents', {
        method: 'POST',
        body: JSON.stringify({
          patientId: consentTarget.patientId,
          purpose: 'treatment',
          scope: 'surgery',
          signedByName: consentSignedBy.trim(),
        }),
      });
      await apiFetch(`/surgery/schedules/${consentTarget.id}/consent`, {
        method: 'POST',
        body: JSON.stringify({ consentId: consent.id }),
      });
      setConsentTarget(null);
      setConsentSignedBy('');
      setNotice('Surgical consent attached');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record the consent');
    } finally {
      setBusy(false);
    }
  }

  async function setStatus(schedule: Schedule, status: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/surgery/schedules/${schedule.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setNotice(`${schedule.procedureName}: ${humanizeLabel(status)}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to set ${humanizeLabel(status)}`);
    } finally {
      setBusy(false);
    }
  }

  // --- new schedule ---------------------------------------------------------
  const [newOpen, setNewOpen] = useState(false);
  const [query, setQuery] = useState('');
  const [results, setResults] = useState<PatientSummary[]>([]);
  const [patient, setPatient] = useState<PatientSummary | null>(null);
  const [procedure, setProcedure] = useState('');
  const [startAt, setStartAt] = useState('');
  const [endAt, setEndAt] = useState('');

  async function searchPatients() {
    if (query.trim().length < 2) return setResults([]);
    try {
      setResults((await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(query.trim())}&size=8`)) ?? []);
    } catch {
      setResults([]);
    }
  }

  async function createSchedule() {
    if (!patient || !procedure || !startAt) {
      setError('Patient, procedure and start time are required to book a case.');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/surgery/schedules', {
        method: 'POST',
        body: JSON.stringify({
          patientId: patient.id,
          procedureName: procedure,
          scheduledStartAt: new Date(startAt).toISOString(),
          scheduledEndAt: endAt ? new Date(endAt).toISOString() : undefined,
        }),
      });
      setNewOpen(false);
      setPatient(null);
      setQuery('');
      setResults([]);
      setProcedure('');
      setStartAt('');
      setEndAt('');
      setNotice('Theatre case booked');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to book the case');
    } finally {
      setBusy(false);
    }
  }

  // --- case details: team, instruments, implants, OT allocation, SSI ---------
  const [detailTarget, setDetailTarget] = useState<Schedule | null>(null);
  const [detailTab, setDetailTab] = useState<DetailTab>('team');
  const [team, setTeam] = useState<TeamMember[]>([]);
  const [instruments, setInstruments] = useState<Instrument[]>([]);
  const [implants, setImplants] = useState<Implant[]>([]);
  const [allocation, setAllocation] = useState<Allocation | null>(null);
  const [teamForm, setTeamForm] = useState({ staffName: '', role: 'surgeon' });
  const [instrumentForm, setInstrumentForm] = useState({ instrumentName: '', setName: '' });
  const [implantForm, setImplantForm] = useState({
    implantName: '',
    catalogNumber: '',
    lotNumber: '',
    expiryDate: '',
    quantity: '1',
    notes: '',
  });
  const [allocForm, setAllocForm] = useState({ otRoomId: '', startTime: '', endTime: '' });
  const [ssiNote, setSsiNote] = useState('');
  const [ssiResult, setSsiResult] = useState<string | null>(null);

  async function openDetails(schedule: Schedule) {
    setError(null);
    setDetailTarget(schedule);
    setDetailTab('team');
    setTeam([]);
    setInstruments([]);
    setImplants([]);
    setAllocation(null);
    setTeamForm({ staffName: '', role: 'surgeon' });
    setInstrumentForm({ instrumentName: '', setName: '' });
    setImplantForm({ implantName: '', catalogNumber: '', lotNumber: '', expiryDate: '', quantity: '1', notes: '' });
    setSsiNote('');
    setSsiResult(null);
    const base = `/surgery/schedules/${schedule.id}`;
    try {
      const [teamList, instrumentList, implantList, allocationView] = await Promise.all([
        apiFetch<TeamMember[]>(`${base}/team`),
        apiFetch<Instrument[]>(`${base}/instruments`),
        apiFetch<Implant[]>(`${base}/implants`),
        apiFetch<Allocation | null>(`${base}/ot-allocation`),
      ]);
      const alloc = allocationView && allocationView.otRoomId ? allocationView : null;
      setTeam(teamList ?? []);
      setInstruments(instrumentList ?? []);
      setImplants(implantList ?? []);
      setAllocation(alloc);
      setAllocForm(
        alloc
          ? { otRoomId: alloc.otRoomId, startTime: toLocalInput(alloc.startTime), endTime: toLocalInput(alloc.endTime) }
          : { otRoomId: '', startTime: toLocalInput(schedule.scheduledStartAt), endTime: toLocalInput(schedule.scheduledEndAt) },
      );
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the case details');
    }
  }

  async function addTeamMember() {
    if (!detailTarget || !teamForm.staffName.trim()) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/surgery/schedules/${detailTarget.id}/team`, {
        method: 'POST',
        body: JSON.stringify({ staffName: teamForm.staffName.trim(), role: teamForm.role }),
      });
      setTeam((await apiFetch<TeamMember[]>(`/surgery/schedules/${detailTarget.id}/team`)) ?? team);
      setTeamForm((current) => ({ ...current, staffName: '' }));
      setNotice('Team member added');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to add the team member');
    } finally {
      setBusy(false);
    }
  }

  async function addInstrument() {
    if (!detailTarget || !instrumentForm.instrumentName.trim()) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/surgery/schedules/${detailTarget.id}/instruments`, {
        method: 'POST',
        body: JSON.stringify({
          instrumentName: instrumentForm.instrumentName.trim(),
          setName: instrumentForm.setName || undefined,
        }),
      });
      setInstruments(
        (await apiFetch<Instrument[]>(`/surgery/schedules/${detailTarget.id}/instruments`)) ?? instruments,
      );
      setInstrumentForm((current) => ({ ...current, instrumentName: '', setName: '' }));
      setNotice('Instrument recorded');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to add the instrument');
    } finally {
      setBusy(false);
    }
  }

  async function updateInstrumentStatus(instrument: Instrument, status: string) {
    if (!detailTarget) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/surgery/schedules/${detailTarget.id}/instruments/${instrument.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setInstruments(
        (await apiFetch<Instrument[]>(`/surgery/schedules/${detailTarget.id}/instruments`)) ?? instruments,
      );
      setNotice(`Instrument ${humanizeLabel(status).toLowerCase()}`);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update the instrument');
    } finally {
      setBusy(false);
    }
  }

  async function addImplant() {
    if (!detailTarget || !implantForm.implantName.trim()) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/surgery/schedules/${detailTarget.id}/implants`, {
        method: 'POST',
        body: JSON.stringify({
          implantName: implantForm.implantName.trim(),
          catalogNumber: implantForm.catalogNumber || undefined,
          lotNumber: implantForm.lotNumber || undefined,
          expiryDate: implantForm.expiryDate || undefined,
          quantity: Number(implantForm.quantity) || 1,
          notes: implantForm.notes || undefined,
        }),
      });
      setImplants((await apiFetch<Implant[]>(`/surgery/schedules/${detailTarget.id}/implants`)) ?? implants);
      setImplantForm({ implantName: '', catalogNumber: '', lotNumber: '', expiryDate: '', quantity: '1', notes: '' });
      setNotice('Implant recorded');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record the implant');
    } finally {
      setBusy(false);
    }
  }

  async function saveAllocation() {
    if (!detailTarget || !allocForm.otRoomId || !allocForm.startTime) return;
    setBusy(true);
    setError(null);
    try {
      const saved = await apiFetch<Allocation>(`/surgery/schedules/${detailTarget.id}/ot-allocation`, {
        method: 'POST',
        body: JSON.stringify({
          otRoomId: allocForm.otRoomId,
          startTime: new Date(allocForm.startTime).toISOString(),
          endTime: allocForm.endTime ? new Date(allocForm.endTime).toISOString() : undefined,
        }),
      });
      setAllocation(saved);
      setNotice('OT allocation saved');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to allocate the OT');
    } finally {
      setBusy(false);
    }
  }

  async function flagSsi() {
    if (!detailTarget || !ssiNote.trim()) return;
    setBusy(true);
    setError(null);
    try {
      const result = await apiFetch<{ taskId?: string; status?: string }>(`/surgery/schedules/${detailTarget.id}/ssi-flag`, {
        method: 'POST',
        body: JSON.stringify({ note: ssiNote.trim() }),
      });
      setSsiNote('');
      setSsiResult(result?.taskId ? String(result.taskId).slice(0, 8) : 'opened');
      setNotice('SSI flagged for IPC follow-up');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to flag the SSI');
    } finally {
      setBusy(false);
    }
  }

  // --- WHO checklist --------------------------------------------------------
  const [checklistTarget, setChecklistTarget] = useState<Schedule | null>(null);
  const [checklist, setChecklist] = useState<WhoChecklist | null>(null);
  const [newItem, setNewItem] = useState('');
  const [newStage, setNewStage] = useState('sign_in');

  async function openChecklist(schedule: Schedule) {
    setError(null);
    setChecklistTarget(schedule);
    setChecklist(null);
    const path = `/surgery/schedules/${schedule.id}/checklist/who`;
    try {
      // Writers seed the standard WHO items on first open (idempotent); readers only read.
      setChecklist(canWriteSurgery ? await apiFetch<WhoChecklist>(path, { method: 'POST' }) : await apiFetch<WhoChecklist>(path));
    } catch {
      setChecklist({ signIn: [], timeOut: [], signOut: [] });
    }
  }

  async function addChecklistItem() {
    if (!checklistTarget || !newItem) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/surgery/schedules/${checklistTarget.id}/checklist`, {
        method: 'POST',
        body: JSON.stringify({ checklistItem: newItem, stage: newStage, category: 'who' }),
      });
      setNewItem('');
      setChecklist(await apiFetch<WhoChecklist>(`/surgery/schedules/${checklistTarget.id}/checklist/who`));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to add the checklist item');
    } finally {
      setBusy(false);
    }
  }

  async function checkItem(item: ChecklistItem) {
    if (!checklistTarget || item.checked) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/surgery/schedules/${checklistTarget.id}/checklist/${item.id}/check`, { method: 'PATCH', body: '{}' });
      setChecklist(await apiFetch<WhoChecklist>(`/surgery/schedules/${checklistTarget.id}/checklist/who`));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to check the item');
    } finally {
      setBusy(false);
    }
  }

  // --- consumables ----------------------------------------------------------
  const [consumableTarget, setConsumableTarget] = useState<Schedule | null>(null);
  const [consumables, setConsumables] = useState<Consumable[]>([]);
  const [consumableName, setConsumableName] = useState('');
  const [consumableQty, setConsumableQty] = useState('1');

  async function openConsumables(schedule: Schedule) {
    setError(null);
    setConsumableTarget(schedule);
    setConsumables([]);
    try {
      setConsumables((await apiFetch<Consumable[]>(`/surgery/schedules/${schedule.id}/consumables`)) ?? []);
    } catch {
      setConsumables([]);
    }
  }

  async function addConsumable() {
    if (!consumableTarget || !consumableName) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/surgery/schedules/${consumableTarget.id}/consumables`, {
        method: 'POST',
        body: JSON.stringify({ name: consumableName, quantity: Number(consumableQty) || 1 }),
      });
      setConsumables((await apiFetch<Consumable[]>(`/surgery/schedules/${consumableTarget.id}/consumables`)) ?? []);
      setConsumableName('');
      setConsumableQty('1');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record the consumable');
    } finally {
      setBusy(false);
    }
  }

  // --- intra-op / post-op ---------------------------------------------------
  const [noteTarget, setNoteTarget] = useState<Schedule | null>(null);
  const [noteMode, setNoteMode] = useState<'intra' | 'post'>('intra');
  const [eventName, setEventName] = useState('');
  const [eventNotes, setEventNotes] = useState('');
  const [condition, setCondition] = useState('stable');
  const [destination, setDestination] = useState('ward');
  const [painScore, setPainScore] = useState('3');

  function openNote(schedule: Schedule, mode: 'intra' | 'post') {
    setError(null);
    setNoteTarget(schedule);
    setNoteMode(mode);
    setEventName('');
    setEventNotes('');
  }

  async function saveNote() {
    if (!noteTarget) return;
    setBusy(true);
    setError(null);
    try {
      if (noteMode === 'intra') {
        await apiFetch(`/surgery/schedules/${noteTarget.id}/intra-op`, {
          method: 'POST',
          body: JSON.stringify({ eventName, notes: eventNotes || undefined }),
        });
      } else {
        await apiFetch(`/surgery/schedules/${noteTarget.id}/post-op`, {
          method: 'POST',
          body: JSON.stringify({
            patientCondition: condition,
            destination,
            painScore: Number(painScore) || 0,
          }),
        });
      }
      setNoteTarget(null);
      setNotice(noteMode === 'intra' ? 'Intra-op note saved' : 'Post-op note saved');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save the note');
    } finally {
      setBusy(false);
    }
  }

  // --- anaesthesia ----------------------------------------------------------
  const [anaesthesiaTarget, setAnaesthesiaTarget] = useState<Schedule | null>(null);
  const [anaesthesiaRecordId, setAnaesthesiaRecordId] = useState<string | null>(null);
  const [airway, setAirway] = useState('ett');
  const [monitoring, setMonitoring] = useState({ systolic: '', diastolic: '', heartRate: '', spo2: '' });

  async function startAnaesthesia() {
    if (!anaesthesiaTarget) return;
    setBusy(true);
    setError(null);
    try {
      const record = await apiFetch<{ id: string }>('/anaesthesia/records', {
        method: 'POST',
        body: JSON.stringify({
          surgeryScheduleId: anaesthesiaTarget.id,
          patientId: anaesthesiaTarget.patientId,
          airwayDevice: airway,
        }),
      });
      setAnaesthesiaRecordId(record.id);
      setNotice('Anaesthesia record started');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to start the anaesthesia record');
    } finally {
      setBusy(false);
    }
  }

  async function addMonitoring() {
    if (!anaesthesiaRecordId) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/anaesthesia/records/${anaesthesiaRecordId}/monitoring`, {
        method: 'POST',
        body: JSON.stringify({
          systolic: monitoring.systolic ? Number(monitoring.systolic) : undefined,
          diastolic: monitoring.diastolic ? Number(monitoring.diastolic) : undefined,
          heartRate: monitoring.heartRate ? Number(monitoring.heartRate) : undefined,
          oxygenSaturation: monitoring.spo2 ? Number(monitoring.spo2) : undefined,
        }),
      });
      setMonitoring({ systolic: '', diastolic: '', heartRate: '', spo2: '' });
      setNotice('Monitoring recorded');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record monitoring');
    } finally {
      setBusy(false);
    }
  }

  const stages = checklist
    ? [
        { key: 'sign_in', label: CHECKLIST_STAGES[0].label, items: checklist.signIn ?? [] },
        { key: 'time_out', label: CHECKLIST_STAGES[1].label, items: checklist.timeOut ?? [] },
        { key: 'sign_out', label: CHECKLIST_STAGES[2].label, items: checklist.signOut ?? [] },
      ]
    : [];

  if (loading && rooms.length === 0 && schedules.length === 0) {
    return (
      <div style={{ padding: 24 }}>
        <PageSkeleton />
      </div>
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Theatre')}
        description={t('Theatre list, WHO checklist, consumables, intra-op, post-op and anaesthesia.')}
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
            <Can anyOf="surgery:write:surgery">
              <Button
                onClick={() => {
                  setError(null);
                  setNewOpen(true);
                }}
              >
                {t('Book a case')}
              </Button>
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
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Theatres')}</h2>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            {rooms.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{t('No theatres configured yet.')}</span> : null}
            {rooms.map((room) => (
              <Badge key={room.id} variant={roomTone(room.status)}>
                {room.name} · {humanizeLabel(room.status)}
              </Badge>
            ))}
          </div>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Theatre list')}</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Procedure')}</TableHead>
                <TableHead>{t('Start')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {schedules.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>{t('No cases booked yet.')}</TableCell>
                </TableRow>
              ) : null}
              {schedules.map((schedule) => (
                <TableRow key={schedule.id}>
                  <TableCell>{patientLabel(schedule.patientId, schedule.patientName)}</TableCell>
                  <TableCell>
                    {schedule.procedureName} {schedule.specialty ? <span style={{ color: 'var(--sq-fg-muted)' }}>· {schedule.specialty}</span> : null}
                  </TableCell>
                  <TableCell>{schedule.scheduledStartAt ? new Date(schedule.scheduledStartAt).toLocaleString() : '—'}</TableCell>
                  <TableCell>
                    <Badge variant={statusTone(schedule.status)}>{humanizeLabel(schedule.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      {schedule.status === 'scheduled' ? (
                        <Can anyOf="surgery:write:surgery">
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void setStatus(schedule, 'confirmed')}>
                            {t('Confirm')}
                          </Button>
                        </Can>
                      ) : null}
                      {!schedule.consentId && schedule.status !== 'completed' && schedule.status !== 'cancelled' ? (
                        <Can anyOf="surgery:write:surgery">
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={busy}
                            onClick={() => {
                              setError(null);
                              setConsentSignedBy('');
                              setConsentTarget(schedule);
                            }}
                          >
                            {t('Consent')}
                          </Button>
                        </Can>
                      ) : null}
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void openChecklist(schedule)}>
                        {t('Checklist')}
                      </Button>
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void openConsumables(schedule)}>
                        {t('Consumables')}
                      </Button>
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void openDetails(schedule)}>
                        {t('Details')}
                      </Button>
                      {schedule.status === 'confirmed' || schedule.status === 'checklist_done' ? (
                        <Can anyOf="surgery:write:surgery">
                          <Button size="sm" disabled={busy} onClick={() => void setStatus(schedule, 'started')}>
                            {t('Start')}
                          </Button>
                        </Can>
                      ) : null}
                      {schedule.status === 'started' ? (
                        <Can anyOf="surgery:write:surgery">
                          <>
                            <Button size="sm" variant="outline" disabled={busy} onClick={() => openNote(schedule, 'intra')}>
                              Intra-op
                            </Button>
                            <Button size="sm" disabled={busy} onClick={() => void setStatus(schedule, 'completed')}>
                              {t('Complete')}
                            </Button>
                          </>
                        </Can>
                      ) : null}
                      {schedule.status === 'completed' ? (
                        <Can anyOf="surgery:write:surgery">
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => openNote(schedule, 'post')}>
                            Post-op
                          </Button>
                        </Can>
                      ) : null}
                      <Can anyOf="anaesthesia:write:anaesthesia">
                        <Button
                          size="sm"
                          variant="outline"
                          disabled={busy}
                          onClick={() => {
                            setError(null);
                            setAnaesthesiaTarget(schedule);
                          }}
                        >
                          {t('Anaesthesia')}
                        </Button>
                      </Can>
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>
      </Stack>

      <Modal
        open={Boolean(detailTarget)}
        onClose={() => setDetailTarget(null)}
        title="Case details"
        description={detailTarget?.procedureName}
        footer={
          <Button variant="outline" onClick={() => setDetailTarget(null)}>
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={14}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
            {DETAIL_TABS.map((tab) => (
              <Button
                key={tab.key}
                size="sm"
                variant={detailTab === tab.key ? 'primary' : 'outline'}
                onClick={() => setDetailTab(tab.key)}
              >
                {tab.label}
              </Button>
            ))}
          </div>

          {detailTab === 'team' ? (
            <Stack gap={10}>
              {team.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No team members recorded.</span> : null}
              {team.map((member) => (
                <div key={member.id} style={{ fontSize: 14 }}>
                  {member.staffName} · {humanizeLabel(member.role)}
                </div>
              ))}
              {canWriteSurgery ? (
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <div style={{ flex: 1, minWidth: 160 }}>
                    <Input label="Staff name" value={teamForm.staffName} onChange={(e) => setTeamForm({ ...teamForm, staffName: e.target.value })} />
                  </div>
                  <div style={{ width: 160 }}>
                    <Select label={t('Role')} value={teamForm.role} onChange={(e) => setTeamForm({ ...teamForm, role: e.target.value })}>
                      {TEAM_ROLES.map((role) => (
                        <option key={role} value={role}>
                          {humanizeLabel(role)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <Button variant="outline" disabled={!teamForm.staffName.trim() || busy} onClick={() => void addTeamMember()}>
                    Add member
                  </Button>
                </div>
              ) : null}
            </Stack>
          ) : null}

          {detailTab === 'instruments' ? (
            <Stack gap={10}>
              {instruments.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No instruments recorded.</span> : null}
              {instruments.map((instrument) => (
                <div key={instrument.id} style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap', fontSize: 14 }}>
                  <span>
                    {instrument.instrumentName}
                    {instrument.setName ? ` · ${instrument.setName}` : ''}
                  </span>
                  <Badge variant={instrument.status === 'returned' ? 'success' : instrument.status === 'in_use' ? 'warning' : 'neutral'}>
                    {humanizeLabel(instrument.status)}
                  </Badge>
                  {canWriteSurgery ? (
                    <select
                      aria-label={`Status for ${instrument.instrumentName}`}
                      value={instrument.status}
                      disabled={busy}
                      onChange={(e) => void updateInstrumentStatus(instrument, e.target.value)}
                    >
                      {INSTRUMENT_STATUSES.map((status) => (
                        <option key={status} value={status}>
                          {humanizeLabel(status)}
                        </option>
                      ))}
                    </select>
                  ) : null}
                </div>
              ))}
              {canWriteSurgery ? (
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <div style={{ flex: 1, minWidth: 160 }}>
                    <Input
                      label="Instrument name"
                      value={instrumentForm.instrumentName}
                      onChange={(e) => setInstrumentForm({ ...instrumentForm, instrumentName: e.target.value })}
                    />
                  </div>
                  <div style={{ flex: 1, minWidth: 140 }}>
                    <Input
                      label="Set name"
                      value={instrumentForm.setName}
                      onChange={(e) => setInstrumentForm({ ...instrumentForm, setName: e.target.value })}
                    />
                  </div>
                  <Button variant="outline" disabled={!instrumentForm.instrumentName.trim() || busy} onClick={() => void addInstrument()}>
                    Add instrument
                  </Button>
                </div>
              ) : null}
            </Stack>
          ) : null}

          {detailTab === 'implants' ? (
            <Stack gap={10}>
              {implants.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No implants recorded.</span> : null}
              {implants.map((implant) => (
                <div key={implant.id} style={{ fontSize: 14 }}>
                  {implant.implantName} × {implant.quantity}
                  {implant.catalogNumber ? ` · catalog ${implant.catalogNumber}` : ''}
                  {implant.lotNumber ? ` · lot ${implant.lotNumber}` : ''}
                  {implant.expiryDate ? ` · exp ${implant.expiryDate}` : ''}
                </div>
              ))}
              {canWriteSurgery ? (
                <Stack gap={8}>
                  <Input label="Implant name" value={implantForm.implantName} onChange={(e) => setImplantForm({ ...implantForm, implantName: e.target.value })} />
                  <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                    <Input
                      label="Catalog number"
                      value={implantForm.catalogNumber}
                      onChange={(e) => setImplantForm({ ...implantForm, catalogNumber: e.target.value })}
                    />
                    <Input label="Lot number" value={implantForm.lotNumber} onChange={(e) => setImplantForm({ ...implantForm, lotNumber: e.target.value })} />
                  </div>
                  <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                    <Input
                      label="Implant expiry"
                      type="date"
                      value={implantForm.expiryDate}
                      onChange={(e) => setImplantForm({ ...implantForm, expiryDate: e.target.value })}
                    />
                    <Input
                      label={t('Quantity')}
                      type="number"
                      value={implantForm.quantity}
                      onChange={(e) => setImplantForm({ ...implantForm, quantity: e.target.value })}
                    />
                  </div>
                  <Input label="Implant notes" value={implantForm.notes} onChange={(e) => setImplantForm({ ...implantForm, notes: e.target.value })} />
                  <Button variant="outline" disabled={!implantForm.implantName.trim() || busy} onClick={() => void addImplant()}>
                    Add implant
                  </Button>
                </Stack>
              ) : null}
            </Stack>
          ) : null}

          {detailTab === 'ot' ? (
            <Stack gap={10}>
              {allocation ? (
                <span style={{ fontSize: 14 }}>
                  {rooms.find((room) => room.id === allocation.otRoomId)?.name ?? allocation.otRoomId.slice(0, 8)} ·{' '}
                  {new Date(allocation.startTime).toLocaleString()} →{' '}
                  {allocation.endTime ? new Date(allocation.endTime).toLocaleString() : 'open'} · {humanizeLabel(allocation.status)}
                </span>
              ) : (
                <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No OT allocation yet.</span>
              )}
              {canWriteSurgery ? (
                <>
                  <Select label="OT room" value={allocForm.otRoomId} onChange={(e) => setAllocForm({ ...allocForm, otRoomId: e.target.value })}>
                    <option value="">Choose a theatre</option>
                    {rooms.map((room) => (
                      <option key={room.id} value={room.id}>
                        {room.name} · {room.code}
                      </option>
                    ))}
                  </Select>
                  <Input
                    label="Allocation start"
                    type="datetime-local"
                    value={allocForm.startTime}
                    onChange={(e) => setAllocForm({ ...allocForm, startTime: e.target.value })}
                  />
                  <Input
                    label="Allocation end"
                    type="datetime-local"
                    value={allocForm.endTime}
                    onChange={(e) => setAllocForm({ ...allocForm, endTime: e.target.value })}
                  />
                  <Button variant="outline" disabled={!allocForm.otRoomId || !allocForm.startTime || busy} onClick={() => void saveAllocation()}>
                    Save allocation
                  </Button>
                </>
              ) : null}
            </Stack>
          ) : null}

          {detailTab === 'ssi' ? (
            <Stack gap={10}>
              <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
                Flags a suspected surgical site infection and opens a high-priority IPC follow-up task.
              </span>
              {ssiResult ? <StatusIndicator tone="success" label={`SSI flagged — task ${ssiResult}`} /> : null}
              {canWriteSurgery ? (
                <>
                  <Input label="SSI note" value={ssiNote} onChange={(e) => setSsiNote(e.target.value)} />
                  <Button variant="outline" disabled={!ssiNote.trim() || busy} onClick={() => void flagSsi()}>
                    Flag SSI
                  </Button>
                </>
              ) : null}
            </Stack>
          ) : null}
        </Stack>
      </Modal>

      <Modal
        open={newOpen}
        onClose={() => setNewOpen(false)}
        title="Book a theatre case"
        footer={
          <>
            <Button variant="outline" onClick={() => setNewOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!patient || !procedure || !startAt} onClick={() => void createSchedule()}>
              {t('Book')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
            <div style={{ flex: 1 }}>
              <Input label={t('Patient search')} value={query} onChange={(e) => setQuery(e.target.value)} placeholder={t('Name, MRN or phone')} />
            </div>
            <Button variant="outline" onClick={() => void searchPatients()}>
              {t('Search')}
            </Button>
          </div>
          {results.length > 0 ? (
            <div style={{ display: 'grid', gap: 6 }}>
              {results.map((p) => (
                <Button key={p.id} variant={patient?.id === p.id ? 'primary' : 'outline'} onClick={() => setPatient(p)}>
                  {fullName(p)} · {p.mrn ?? p.id.slice(0, 8)}
                </Button>
              ))}
            </div>
          ) : null}
          <Input label={t('Procedure')} value={procedure} onChange={(e) => setProcedure(e.target.value)} placeholder="e.g. Laparoscopic cholecystectomy" />
          <Input label={t('Start')} type="datetime-local" value={startAt} onChange={(e) => setStartAt(e.target.value)} />
          <Input label="End" type="datetime-local" value={endAt} onChange={(e) => setEndAt(e.target.value)} />
          <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
            Patient, procedure and start time are required. A signed consent is required before the case can be started.
          </span>
          {!patient || !procedure || !startAt ? (
            <StatusIndicator
              tone="information"
              label={`Missing: ${[!patient ? 'patient' : null, !procedure ? 'procedure' : null, !startAt ? 'start time' : null].filter(Boolean).join(', ')}`}
            />
          ) : null}
        </Stack>
      </Modal>

      <Modal
        open={Boolean(checklistTarget)}
        onClose={() => setChecklistTarget(null)}
        title="WHO surgical safety checklist"
        description={checklistTarget?.procedureName}
        footer={
          <Button variant="outline" onClick={() => setChecklistTarget(null)}>
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={14}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          {stages.map((stage) => (
            <div key={stage.key}>
              <div style={{ fontSize: 13, fontWeight: 600, marginBottom: 6 }}>{stage.label}</div>
              {stage.items.length === 0 ? <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No items.</div> : null}
              <div style={{ display: 'grid', gap: 6 }}>
                {stage.items.map((item) => (
                  <label key={item.id} style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
                    <input
                      type="checkbox"
                      checked={item.checked}
                      disabled={item.checked || busy || !canWriteSurgery}
                      onChange={() => void checkItem(item)}
                    />
                    {item.checklistItem}
                  </label>
                ))}
              </div>
            </div>
          ))}
          <Can anyOf="surgery:write:surgery">
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
              <div style={{ width: 200 }}>
                <Select label="Stage" value={newStage} onChange={(e) => setNewStage(e.target.value)}>
                  {CHECKLIST_STAGES.map((stage) => (
                    <option key={stage.key} value={stage.key}>
                      {stage.label}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ flex: 1 }}>
                <Input label={t('Item')} value={newItem} onChange={(e) => setNewItem(e.target.value)} placeholder="e.g. Antibiotic prophylaxis given" />
              </div>
              <Button variant="outline" disabled={!newItem || busy} onClick={() => void addChecklistItem()}>
                {t('Add')}
              </Button>
            </div>
          </Can>
        </Stack>
      </Modal>

      <Modal
        open={Boolean(consumableTarget)}
        onClose={() => setConsumableTarget(null)}
        title={t('Consumables')}
        description={consumableTarget?.procedureName}
        footer={
          <Button variant="outline" onClick={() => setConsumableTarget(null)}>
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          {consumables.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>None recorded.</span> : null}
          {consumables.map((c) => (
            <div key={c.id} style={{ fontSize: 14 }}>
              {c.name} × {c.quantity}
            </div>
          ))}
          <Can anyOf="surgery:write:surgery">
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
              <div style={{ flex: 1 }}>
                <Input label={t('Item')} value={consumableName} onChange={(e) => setConsumableName(e.target.value)} />
              </div>
              <div style={{ width: 100 }}>
                <Input label={t('Qty')} type="number" value={consumableQty} onChange={(e) => setConsumableQty(e.target.value)} />
              </div>
              <Button variant="outline" disabled={!consumableName || busy} onClick={() => void addConsumable()}>
                {t('Add')}
              </Button>
            </div>
          </Can>
        </Stack>
      </Modal>

      <Modal
        open={Boolean(noteTarget)}
        onClose={() => setNoteTarget(null)}
        title={noteMode === 'intra' ? 'Intra-op note' : 'Post-op note'}
        description={noteTarget?.procedureName}
        footer={
          <>
            <Button variant="outline" onClick={() => setNoteTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void saveNote()}>
              {t('Save')}
            </Button>
          </>
        }
      >
        {error ? <StatusIndicator tone="critical" label={error} /> : null}
        {noteMode === 'intra' ? (
          <Stack gap={12}>
            <Input label={t('Event')} value={eventName} onChange={(e) => setEventName(e.target.value)} placeholder="e.g. Incision, specimen sent" />
            <Input label={t('Notes')} value={eventNotes} onChange={(e) => setEventNotes(e.target.value)} />
          </Stack>
        ) : (
          <Stack gap={12}>
            <Select label="Condition" value={condition} onChange={(e) => setCondition(e.target.value)}>
              <option value="stable">Stable</option>
              <option value="guarded">Guarded</option>
              <option value="critical">{t('Critical')}</option>
            </Select>
            <Select label="Destination" value={destination} onChange={(e) => setDestination(e.target.value)}>
              <option value="ward">{t('Ward')}</option>
              <option value="icu">{t('ICU')}</option>
              <option value="recovery">Recovery</option>
              <option value="stepdown">Step-down</option>
            </Select>
            <Input label={t('Pain score')} type="number" value={painScore} onChange={(e) => setPainScore(e.target.value)} />
          </Stack>
        )}
      </Modal>

      <Modal
        open={Boolean(anaesthesiaTarget)}
        onClose={() => {
          setAnaesthesiaTarget(null);
          setAnaesthesiaRecordId(null);
        }}
        title={t('Anaesthesia')}
        description={anaesthesiaTarget?.procedureName}
        footer={
          <Button
            variant="outline"
            onClick={() => {
              setAnaesthesiaTarget(null);
              setAnaesthesiaRecordId(null);
            }}
          >
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          {!anaesthesiaRecordId ? (
            <>
              <Select label="Airway" value={airway} onChange={(e) => setAirway(e.target.value)}>
                <option value="ett">Endotracheal tube</option>
                <option value="lma">Laryngeal mask</option>
                <option value="mask">Face mask</option>
                <option value="double_lumen">Double-lumen tube</option>
              </Select>
              <Button loading={busy} onClick={() => void startAnaesthesia()}>
                Start anaesthesia record
              </Button>
            </>
          ) : (
            <>
              <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Record started. Enter a monitoring set.</div>
              <div style={{ display: 'flex', gap: 12 }}>
                <Input label={t('Systolic')} type="number" value={monitoring.systolic} onChange={(e) => setMonitoring({ ...monitoring, systolic: e.target.value })} />
                <Input label={t('Diastolic')} type="number" value={monitoring.diastolic} onChange={(e) => setMonitoring({ ...monitoring, diastolic: e.target.value })} />
              </div>
              <div style={{ display: 'flex', gap: 12 }}>
                <Input label={t('Heart rate')} type="number" value={monitoring.heartRate} onChange={(e) => setMonitoring({ ...monitoring, heartRate: e.target.value })} />
                <Input label={t('SpO2')} type="number" value={monitoring.spo2} onChange={(e) => setMonitoring({ ...monitoring, spo2: e.target.value })} />
              </div>
              <Button loading={busy} onClick={() => void addMonitoring()}>
                Record monitoring
              </Button>
            </>
          )}
        </Stack>
      </Modal>

      <Modal
        open={Boolean(consentTarget)}
        onClose={() => setConsentTarget(null)}
        title="Record surgical consent"
        description={consentTarget?.procedureName}
        footer={
          <>
            <Button variant="outline" onClick={() => setConsentTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!consentSignedBy.trim()} onClick={() => void recordConsent()}>
              Attach consent
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input
            label="Signed by (patient or guardian)"
            value={consentSignedBy}
            onChange={(e) => setConsentSignedBy(e.target.value)}
          />
        </Stack>
      </Modal>
    </div>
  );
}
