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
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { useOptionalAuth } from '@squamed/auth';
import { Can } from '@/components/can';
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

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

function statusTone(status: string): BadgeVariant {
  if (status === 'completed') return 'success';
  if (status === 'started') return 'warning';
  if (status === 'cancelled') return 'critical';
  if (status === 'checklist_done') return 'information';
  return 'neutral';
}

const CHECKLIST_STAGES = [
  { key: 'sign_in', label: 'Sign in (before induction)' },
  { key: 'time_out', label: 'Time out (before incision)' },
  { key: 'sign_out', label: 'Sign out (before leaving theatre)' },
] as const;

/**
 * OT / Surgery: the theatre list, the WHO surgical safety checklist, consumables, intra-op and
 * post-op notes, and the anaesthesia record with monitoring.
 */
export function SurgeryWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const auth = useOptionalAuth();
  const permissions = auth?.user?.permissions ?? [];
  const canReadPatients = permissions.length === 0 || permissions.includes('patient:read:patient');
  const canWriteSurgery = permissions.length === 0 || permissions.includes('surgery:write:surgery');
  const [rooms, setRooms] = useState<OtRoom[]>([]);
  const [schedules, setSchedules] = useState<Schedule[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [roomList, scheduleList] = await Promise.all([
        apiFetch<OtRoom[]>('/surgery/ot-rooms').catch(() => [] as OtRoom[]),
        apiFetch<Schedule[]>('/surgery/schedules').catch(() => [] as Schedule[]),
      ]);
      setRooms(roomList ?? []);
      setSchedules(scheduleList ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the theatre list');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  // Realtime: another seat's write repaints this board without waiting for the poll.
  useRealtimeRefresh(['anaesthesia', 'encounter'], load);

  useEffect(() => {
    if (!canReadPatients) return;
    const ids = [...new Set(schedules.map((s) => s.patientId))].filter((id) => id && !names[id]);
    if (ids.length === 0) return;
    let cancelled = false;
    void Promise.all(
      ids.slice(0, 25).map((id) =>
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
      setNotice(`${schedule.procedureName}: ${status.replace('_', ' ')}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to set ${status}`);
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

  // --- WHO checklist --------------------------------------------------------
  const [checklistTarget, setChecklistTarget] = useState<Schedule | null>(null);
  const [checklist, setChecklist] = useState<WhoChecklist | null>(null);
  const [newItem, setNewItem] = useState('');
  const [newStage, setNewStage] = useState('sign_in');

  async function openChecklist(schedule: Schedule) {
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
    setNoteTarget(schedule);
    setNoteMode(mode);
    setEventName('');
    setEventNotes('');
  }

  async function saveNote() {
    if (!noteTarget) return;
    setBusy(true);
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

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title="Theatre"
        description="Theatre list, WHO checklist, consumables, intra-op, post-op and anaesthesia."
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              Refresh
            </Button>
            <Can anyOf="surgery:write:surgery">
              <Button onClick={() => setNewOpen(true)}>Book a case</Button>
            </Can>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Theatres</h2>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            {rooms.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No theatres configured.</span> : null}
            {rooms.map((room) => (
              <Badge key={room.id} variant={room.status === 'available' ? 'success' : 'warning'}>
                {room.name} · {room.status}
              </Badge>
            ))}
          </div>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Theatre list</h2>
          <Table>
            <TableHead>
              <TableRow>
                <TableHeader>Patient</TableHeader>
                <TableHeader>Procedure</TableHeader>
                <TableHeader>Start</TableHeader>
                <TableHeader>Status</TableHeader>
                <TableHeader />
              </TableRow>
            </TableHead>
            <TableBody>
              {schedules.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No cases booked.</TableCell>
                </TableRow>
              ) : null}
              {schedules.map((schedule) => (
                <TableRow key={schedule.id}>
                  <TableCell>{names[schedule.patientId] ?? schedule.patientId.slice(0, 8)}</TableCell>
                  <TableCell>
                    {schedule.procedureName} {schedule.specialty ? <span style={{ color: 'var(--sq-fg-muted)' }}>· {schedule.specialty}</span> : null}
                  </TableCell>
                  <TableCell>{schedule.scheduledStartAt ? new Date(schedule.scheduledStartAt).toLocaleString() : '—'}</TableCell>
                  <TableCell>
                    <Badge variant={statusTone(schedule.status)}>{schedule.status.replace('_', ' ')}</Badge>
                  </TableCell>
                  <TableCell>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      {schedule.status === 'scheduled' ? (
                        <Can anyOf="surgery:write:surgery">
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void setStatus(schedule, 'confirmed')}>
                            Confirm
                          </Button>
                        </Can>
                      ) : null}
                      {!schedule.consentId && schedule.status !== 'completed' && schedule.status !== 'cancelled' ? (
                        <Can anyOf="surgery:write:surgery">
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => { setConsentSignedBy(''); setConsentTarget(schedule); }}>
                            Consent
                          </Button>
                        </Can>
                      ) : null}
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void openChecklist(schedule)}>
                        Checklist
                      </Button>
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void openConsumables(schedule)}>
                        Consumables
                      </Button>
                      {schedule.status === 'confirmed' || schedule.status === 'checklist_done' ? (
                        <Can anyOf="surgery:write:surgery">
                          <Button size="sm" disabled={busy} onClick={() => void setStatus(schedule, 'started')}>
                            Start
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
                              Complete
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
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => setAnaesthesiaTarget(schedule)}>
                          Anaesthesia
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
        open={newOpen}
        onClose={() => setNewOpen(false)}
        title="Book a theatre case"
        footer={
          <>
            <Button variant="outline" onClick={() => setNewOpen(false)}>
              Cancel
            </Button>
            <Button loading={busy} disabled={!patient || !procedure || !startAt} onClick={() => void createSchedule()}>
              Book
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
            <div style={{ flex: 1 }}>
              <Input label="Patient search" value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Name, MRN or phone" />
            </div>
            <Button variant="outline" onClick={() => void searchPatients()}>
              Search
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
          <Input label="Procedure" value={procedure} onChange={(e) => setProcedure(e.target.value)} placeholder="e.g. Laparoscopic cholecystectomy" />
          <Input label="Start" type="datetime-local" value={startAt} onChange={(e) => setStartAt(e.target.value)} />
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
            Close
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
                <Input label="Item" value={newItem} onChange={(e) => setNewItem(e.target.value)} placeholder="e.g. Antibiotic prophylaxis given" />
              </div>
              <Button variant="outline" disabled={!newItem || busy} onClick={() => void addChecklistItem()}>
                Add
              </Button>
            </div>
          </Can>
        </Stack>
      </Modal>

      <Modal
        open={Boolean(consumableTarget)}
        onClose={() => setConsumableTarget(null)}
        title="Consumables"
        description={consumableTarget?.procedureName}
        footer={
          <Button variant="outline" onClick={() => setConsumableTarget(null)}>
            Close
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
                <Input label="Item" value={consumableName} onChange={(e) => setConsumableName(e.target.value)} />
              </div>
              <div style={{ width: 100 }}>
                <Input label="Qty" type="number" value={consumableQty} onChange={(e) => setConsumableQty(e.target.value)} />
              </div>
              <Button variant="outline" disabled={!consumableName || busy} onClick={() => void addConsumable()}>
                Add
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
              Cancel
            </Button>
            <Button loading={busy} onClick={() => void saveNote()}>
              Save
            </Button>
          </>
        }
      >
        {error ? <StatusIndicator tone="critical" label={error} /> : null}
        {noteMode === 'intra' ? (
          <Stack gap={12}>
            <Input label="Event" value={eventName} onChange={(e) => setEventName(e.target.value)} placeholder="e.g. Incision, specimen sent" />
            <Input label="Notes" value={eventNotes} onChange={(e) => setEventNotes(e.target.value)} />
          </Stack>
        ) : (
          <Stack gap={12}>
            <Select label="Condition" value={condition} onChange={(e) => setCondition(e.target.value)}>
              <option value="stable">Stable</option>
              <option value="guarded">Guarded</option>
              <option value="critical">Critical</option>
            </Select>
            <Select label="Destination" value={destination} onChange={(e) => setDestination(e.target.value)}>
              <option value="ward">Ward</option>
              <option value="icu">ICU</option>
              <option value="recovery">Recovery</option>
              <option value="stepdown">Step-down</option>
            </Select>
            <Input label="Pain score" type="number" value={painScore} onChange={(e) => setPainScore(e.target.value)} />
          </Stack>
        )}
      </Modal>

      <Modal
        open={Boolean(anaesthesiaTarget)}
        onClose={() => {
          setAnaesthesiaTarget(null);
          setAnaesthesiaRecordId(null);
        }}
        title="Anaesthesia"
        description={anaesthesiaTarget?.procedureName}
        footer={
          <Button
            variant="outline"
            onClick={() => {
              setAnaesthesiaTarget(null);
              setAnaesthesiaRecordId(null);
            }}
          >
            Close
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
                <Input label="Systolic" type="number" value={monitoring.systolic} onChange={(e) => setMonitoring({ ...monitoring, systolic: e.target.value })} />
                <Input label="Diastolic" type="number" value={monitoring.diastolic} onChange={(e) => setMonitoring({ ...monitoring, diastolic: e.target.value })} />
              </div>
              <div style={{ display: 'flex', gap: 12 }}>
                <Input label="Heart rate" type="number" value={monitoring.heartRate} onChange={(e) => setMonitoring({ ...monitoring, heartRate: e.target.value })} />
                <Input label="SpO2" type="number" value={monitoring.spo2} onChange={(e) => setMonitoring({ ...monitoring, spo2: e.target.value })} />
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
              Cancel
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
