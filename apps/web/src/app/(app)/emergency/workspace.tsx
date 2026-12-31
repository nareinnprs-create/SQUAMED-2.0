'use client';

import { useCallback, useEffect, useMemo, useState } from 'react';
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
import { Can } from '@/components/can';
import { humanizeLabel } from '@/lib/labels';
import { PageSkeleton } from '@/components/ux/page-skeleton';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { EmergencyDepthPanel } from './emergency-depth-panel';
import { IndiaEmergencyProtocolsPanel } from './IndiaEmergencyProtocolsPanel';
import { SatelliteStockPanel } from '../pharmacy/SatelliteStockPanel';

interface Registration {
  id: string;
  patientId: string;
  arrivalMode: string;
  arrivalAt: string | null;
  presentingComplaint: string | null;
  status: string;
  triageEsi: number | null;
  priority: string;
  admittedAdmissionId: string | null;
  emsAgency?: string | null;
  emsUnit?: string | null;
  emsContact?: string | null;
  mlcFlag?: boolean;
  mlcNotes?: string | null;
  policeIntimatedAt?: string | null;
}

interface EdEncounter {
  id: string;
  patientId: string;
  triageLevel: number;
  chiefComplaint: string;
  status: string;
  bayId: string | null;
  resusActivated: boolean;
}

interface Bay {
  id: string;
  code: string;
  name: string;
  type: string;
  status: string;
}

interface EdDashboard {
  waiting: number;
  inTreatment: number;
  resus: number;
  admitted: number;
  discharged: number;
  byTriage: Record<string, number>;
}

interface MassCasualty {
  id: string;
  status: string;
  declaredAt: string | null;
}

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
type ApiFetchRaw = (path: string, options?: RequestInit) => Promise<Response>;

const ESI_LABEL: Record<number, string> = {
  1: '1 - Resuscitation',
  2: '2 - Emergent',
  3: '3 - Urgent',
  4: '4 - Less urgent',
  5: '5 - Non-urgent',
};

const ARRIVAL_LABELS: Record<string, string> = {
  walk_in: 'Walk-in',
  ambulance: 'Ambulance',
  transfer: 'Transfer',
};

const BAY_TYPES = ['resus', 'acute', 'minor'];

function esiTone(level: number | null): BadgeVariant {
  if (level === 1) return 'critical';
  if (level === 2) return 'warning';
  if (level === 3) return 'information';
  return 'neutral';
}

function bayTone(status: string): BadgeVariant {
  return status.toUpperCase() === 'OCCUPIED' ? 'warning' : 'success';
}

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

/**
 * The emergency department's own workspace: arrivals, real triage (ESI + pain + vital triggers),
 * the ED board with bays, and mass-casualty state. Triage opens the ED encounter the board and
 * bays work on; admission leaves the department as a request reception completes.
 */
export function EmergencyWorkspace({ apiFetch, apiFetchRaw }: { apiFetch: ApiFetch; apiFetchRaw?: ApiFetchRaw }) {
  const [tab, setTab] = useState<'board' | 'pharmacy' | 'india'>('board');
  const [dashboard, setDashboard] = useState<EdDashboard | null>(null);
  const [registrations, setRegistrations] = useState<Registration[]>([]);
  const [encounters, setEncounters] = useState<EdEncounter[]>([]);
  const [bays, setBays] = useState<Bay[]>([]);
  const [massCasualties, setMassCasualties] = useState<MassCasualty[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [dash, regs, eds, bayList, mc] = await Promise.all([
        apiFetch<EdDashboard>('/ops/ed/dashboard'),
        apiFetch<Registration[]>('/emergency/registrations'),
        apiFetch<EdEncounter[]>('/ops/ed/encounters'),
        apiFetch<Bay[]>('/ops/ed/bays'),
        apiFetch<MassCasualty[]>('/ops/ed/mass-casualty'),
      ]);
      setDashboard(dash ?? null);
      setRegistrations(regs ?? []);
      setEncounters(eds ?? []);
      setBays(bayList ?? []);
      setMassCasualties(mc ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the emergency board');
    } finally {
      setLoading(false);
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    // The board is a live screen: refresh every 10 seconds, and on demand.
    const timer = setInterval(() => void load(), 10000);
    return () => clearInterval(timer);
  }, [load]);

  // Realtime: an arrival or triage anywhere in the hospital repaints this board immediately.
  useRealtimeRefresh(['emergency', 'ops'], load);

  // Resolve patient names for the rows on screen (the registration view carries ids only).
  useEffect(() => {
    const missing = [...new Set([...registrations, ...encounters].map((r) => r.patientId))].filter(
      (id) => id && names[id] === undefined,
    );
    if (missing.length === 0) return;
    let cancelled = false;
    void Promise.all(
      missing.slice(0, 20).map((id) =>
        apiFetch<PatientSummary>(`/patients/${id}`)
          .then((p) => [id, fullName(p) || id.slice(0, 8)] as const)
          .catch(() => [id, id.slice(0, 8)] as const),
      ),
    ).then((pairs) => {
      if (cancelled) return;
      setNames((current) => ({ ...current, ...Object.fromEntries(pairs) }));
    });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, registrations, encounters, names]);

  // --- arrival registration -------------------------------------------------
  const [arrivalOpen, setArrivalOpen] = useState(false);
  const [query, setQuery] = useState('');
  const [results, setResults] = useState<PatientSummary[]>([]);
  const [selected, setSelected] = useState<PatientSummary | null>(null);
  const [arrivalMode, setArrivalMode] = useState('walk_in');
  const [complaint, setComplaint] = useState('');
  const [emsAgency, setEmsAgency] = useState('');
  const [emsUnit, setEmsUnit] = useState('');
  const [emsContact, setEmsContact] = useState('');
  const [arrivalMlc, setArrivalMlc] = useState(false);
  const [arrivalMlcNotes, setArrivalMlcNotes] = useState('');
  const [busy, setBusy] = useState(false);

  function openArrival() {
    setError(null);
    setArrivalOpen(true);
  }

  async function searchPatients() {
    if (query.trim().length < 2) {
      setResults([]);
      return;
    }
    try {
      setResults((await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(query.trim())}&size=8`)) ?? []);
    } catch {
      setResults([]);
    }
  }

  async function registerArrival() {
    if (!selected?.id) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/emergency/registrations', {
        method: 'POST',
        body: JSON.stringify({
          patientId: selected.id,
          arrivalMode,
          presentingComplaint: complaint || undefined,
          emsAgency: emsAgency || undefined,
          emsUnit: emsUnit || undefined,
          emsContact: emsContact || undefined,
          mlcFlag: arrivalMlc || undefined,
          mlcNotes: arrivalMlcNotes || undefined,
        }),
      });
      setArrivalOpen(false);
      setSelected(null);
      setQuery('');
      setResults([]);
      setComplaint('');
      setArrivalMode('walk_in');
      setEmsAgency('');
      setEmsUnit('');
      setEmsContact('');
      setArrivalMlc(false);
      setArrivalMlcNotes('');
      setNotice(`${fullName(selected)} registered in the emergency department`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to register the arrival');
    } finally {
      setBusy(false);
    }
  }

  // --- triage ---------------------------------------------------------------
  const [triageTarget, setTriageTarget] = useState<Registration | null>(null);
  const [esi, setEsi] = useState('3');
  const [category, setCategory] = useState('urgent');
  const [pain, setPain] = useState('5');
  const [vitalTriggers, setVitalTriggers] = useState(false);
  const [acuity, setAcuity] = useState('');

  function openTriage(registration: Registration) {
    setError(null);
    setTriageTarget(registration);
    setEsi('3');
    setCategory('urgent');
    setPain('5');
    setVitalTriggers(false);
    setAcuity('');
  }

  async function submitTriage() {
    if (!triageTarget) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/emergency/registrations/${triageTarget.id}/triage`, {
        method: 'POST',
        body: JSON.stringify({
          esiLevel: Number(esi),
          triageCategory: category,
          painScale: pain === '' ? undefined : Number(pain),
          vitalTriggers,
          acuityNotes: acuity || undefined,
        }),
      });
      // Triage opens the ED encounter the board and bay allocation work on. A failure here is not
      // fatal to the triage itself, so it is reported without undoing the assessment.
      let encounterError: string | null = null;
      await apiFetch('/ops/ed/encounters', {
        method: 'POST',
        body: JSON.stringify({
          patientId: triageTarget.patientId,
          triageLevel: Number(esi),
          chiefComplaint: triageTarget.presentingComplaint || acuity || 'Emergency presentation',
        }),
      }).catch((e: Error) => {
        encounterError = e.message || 'Triage saved, but opening the ED encounter failed';
      });
      setTriageTarget(null);
      setNotice(`Triaged ESI ${esi}`);
      await load();
      if (encounterError) setError(encounterError);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save the triage assessment');
    } finally {
      setBusy(false);
    }
  }

  // --- disposition ----------------------------------------------------------
  async function setStatus(registration: Registration, status: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/emergency/registrations/${registration.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setNotice(`${names[registration.patientId] ?? 'Patient'} — ${humanizeLabel(status)}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to set ${humanizeLabel(status)}`);
    } finally {
      setBusy(false);
    }
  }

  async function requestAdmission(registration: Registration) {
    setBusy(true);
    setError(null);
    try {
      // India: the ED admits directly; the API allocates a bed and returns the admission.
      const view = await apiFetch<{ admittedAdmissionId?: string | null }>(
        `/emergency/registrations/${registration.id}/status`,
        {
          method: 'PATCH',
          body: JSON.stringify({ status: 'admitted' }),
        },
      );
      setNotice(
        `${names[registration.patientId] ?? 'Patient'} admitted from the ED${
          view?.admittedAdmissionId ? ` (${String(view.admittedAdmissionId).slice(0, 8)})` : ''
        }`,
      );
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to admit from the ED');
    } finally {
      setBusy(false);
    }
  }

  // --- MLC / police intimation ---------------------------------------------
  const [mlcTarget, setMlcTarget] = useState<Registration | null>(null);
  const [mlcFlag, setMlcFlag] = useState(false);
  const [mlcNotes, setMlcNotes] = useState('');
  const [policeIntimated, setPoliceIntimated] = useState(false);

  function openMlc(registration: Registration) {
    setError(null);
    setMlcTarget(registration);
    setMlcFlag(Boolean(registration.mlcFlag));
    setMlcNotes(registration.mlcNotes ?? '');
    setPoliceIntimated(Boolean(registration.policeIntimatedAt));
  }

  async function saveMlc() {
    if (!mlcTarget) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/emergency/registrations/${mlcTarget.id}/mlc`, {
        method: 'PATCH',
        body: JSON.stringify({
          mlcFlag,
          mlcNotes: mlcNotes || undefined,
          policeIntimated,
        }),
      });
      setMlcTarget(null);
      setNotice('MLC / police intimation updated');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update the MLC details');
    } finally {
      setBusy(false);
    }
  }

  // --- bays -----------------------------------------------------------------
  const [bayEncounterId, setBayEncounterId] = useState('');
  const [bayId, setBayId] = useState('');

  async function assignBay() {
    if (!bayEncounterId || !bayId) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/ops/ed/encounters/${bayEncounterId}/bay`, {
        method: 'POST',
        body: JSON.stringify({ bayId }),
      });
      setNotice('Bay allocated');
      setBayEncounterId('');
      setBayId('');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to allocate the bay');
    } finally {
      setBusy(false);
    }
  }

  const [bayOpen, setBayOpen] = useState(false);
  const [editingBay, setEditingBay] = useState<Bay | null>(null);
  const [bayForm, setBayForm] = useState({ code: '', name: '', type: 'acute' });

  function openBayModal(bay: Bay | null = null) {
    setError(null);
    setEditingBay(bay);
    setBayForm(bay ? { code: bay.code, name: bay.name, type: bay.type } : { code: '', name: '', type: 'acute' });
    setBayOpen(true);
  }

  async function saveBay() {
    setBusy(true);
    setError(null);
    try {
      if (editingBay) {
        await apiFetch(`/ops/ed/bays/${editingBay.id}`, { method: 'PUT', body: JSON.stringify(bayForm) });
      } else {
        await apiFetch('/ops/ed/bays', { method: 'POST', body: JSON.stringify(bayForm) });
      }
      setBayOpen(false);
      setEditingBay(null);
      setNotice(editingBay ? 'Bay updated' : 'Bay added');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save the bay');
    } finally {
      setBusy(false);
    }
  }

  async function freeBay(bay: Bay) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/ops/ed/bays/${bay.id}/free`, { method: 'POST', body: '{}' });
      setNotice(`${bay.name} freed`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to free the bay');
    } finally {
      setBusy(false);
    }
  }

  async function transitionEncounter(encounter: EdEncounter, status: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/ops/ed/encounters/${encounter.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setNotice(`${names[encounter.patientId] ?? 'Patient'} — ${humanizeLabel(status)}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update the ED encounter');
    } finally {
      setBusy(false);
    }
  }

  // --- mass casualty --------------------------------------------------------
  const activeMassCasualty = useMemo(() => massCasualties.find((m) => m.status?.toLowerCase() === 'active') ?? null, [massCasualties]);

  async function declareMassCasualty() {
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/ops/ed/mass-casualty', { method: 'POST', body: JSON.stringify({ note: 'Declared from the ED board' }) });
      setNotice('Mass casualty declared');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to declare mass casualty');
    } finally {
      setBusy(false);
    }
  }

  async function standDown() {
    if (!activeMassCasualty) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/ops/ed/mass-casualty/${activeMassCasualty.id}/stand-down`, { method: 'POST', body: '{}' });
      setNotice('Mass casualty stood down');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to stand down');
    } finally {
      setBusy(false);
    }
  }

  const openRegistrations = registrations.filter((r) => r.status !== 'discharged' && r.status !== 'admitted');
  const availableBays = bays.filter((b) => b.status.toUpperCase() === 'AVAILABLE');

  if (loading && registrations.length === 0 && bays.length === 0 && !dashboard) {
    return (
      <div style={{ padding: 24 }}>
        <PageSkeleton />
      </div>
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Emergency')}
        description={t('Arrivals, triage, the ED board and mass-casualty state.')}
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
            <Can anyOf="emergency:write:emergency">
              <Button onClick={openArrival}>{t('Register arrival')}</Button>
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

      {activeMassCasualty ? (
        <StatusIndicator tone="critical" label={`Mass casualty active since ${activeMassCasualty.declaredAt ?? 'now'}`} />
      ) : null}

      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginBottom: 16 }}>
        {([
          ['board', 'ED board'],
          ['pharmacy', 'ED pharmacy'],
          ['india', 'India protocols'],
        ] as const).map(([value, label]) => (
          <button
            key={value}
            type="button"
            onClick={() => setTab(value)}
            style={{
              padding: '7px 14px',
              border: '1px solid var(--sq-border)',
              borderRadius: 8,
              background: tab === value ? 'var(--sq-primary-soft)' : 'var(--sq-surface)',
              color: 'var(--sq-fg)',
              fontWeight: 600,
              fontSize: 13,
              fontFamily: 'inherit',
              cursor: 'pointer',
            }}
          >
            {label}
          </button>
        ))}
      </div>

      {tab === 'pharmacy' ? <SatelliteStockPanel apiFetch={apiFetch} defaultLocation="EMERGENCY" /> : null}

      {tab === 'india' ? <IndiaEmergencyProtocolsPanel apiFetch={apiFetch} /> : null}

      {tab === 'board' ? (
      <Stack gap={16}>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))', gap: 12 }}>
          {[
            ['Waiting', dashboard?.waiting ?? 0],
            ['In treatment', dashboard?.inTreatment ?? 0],
            ['Resus', dashboard?.resus ?? 0],
            ['Admitted', dashboard?.admitted ?? 0],
            ['Discharged', dashboard?.discharged ?? 0],
          ].map(([label, value]) => (
            <ContentPanel key={String(label)}>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{label}</div>
              <div style={{ fontSize: 26 }}>{value}</div>
            </ContentPanel>
          ))}
        </div>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Arrivals</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Complaint')}</TableHead>
                <TableHead>Arrival</TableHead>
                <TableHead>ESI</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>{t('MLC')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {openRegistrations.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={7}>No patients in the department yet.</TableCell>
                </TableRow>
              ) : null}
              {openRegistrations.map((r) => (
                <TableRow key={r.id}>
                  <TableCell>{names[r.patientId] ?? r.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{r.presentingComplaint ?? '—'}</TableCell>
                  <TableCell>
                    {ARRIVAL_LABELS[r.arrivalMode] ?? humanizeLabel(r.arrivalMode)}
                    {r.emsAgency || r.emsUnit ? (
                      <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                        {[r.emsAgency, r.emsUnit, r.emsContact].filter(Boolean).join(' · ')}
                      </div>
                    ) : null}
                  </TableCell>
                  <TableCell>
                    {r.triageEsi ? <Badge variant={esiTone(r.triageEsi)}>{ESI_LABEL[r.triageEsi] ?? r.triageEsi}</Badge> : '—'}
                  </TableCell>
                  <TableCell>{humanizeLabel(r.status)}</TableCell>
                  <TableCell>
                    {r.mlcFlag ? (
                      <div style={{ display: 'grid', gap: 4 }}>
                        <Badge variant="critical">{t('MLC')}</Badge>
                        <span style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>
                          {r.policeIntimatedAt ? 'Police informed' : 'Police not informed'}
                        </span>
                      </div>
                    ) : (
                      '—'
                    )}
                  </TableCell>
                  <TableCell>
                    <Can anyOf="emergency:write:emergency">
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        {!r.triageEsi ? (
                          <Button size="sm" disabled={busy} onClick={() => openTriage(r)}>
                            Triage
                          </Button>
                        ) : null}
                        {r.status === 'triaged' ? (
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void setStatus(r, 'in_treatment')}>
                            Start treatment
                          </Button>
                        ) : null}
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => void requestAdmission(r)}>
                          {t('Admit')}
                        </Button>
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => void setStatus(r, 'discharged')}>
                          {t('Discharge')}
                        </Button>
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => openMlc(r)}>
                          {t('MLC')}
                        </Button>
                      </div>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>ED board</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Complaint')}</TableHead>
                <TableHead>Triage</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>{t('Bay')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {encounters.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No ED encounters yet.</TableCell>
                </TableRow>
              ) : null}
              {encounters.map((e) => (
                <TableRow key={e.id}>
                  <TableCell>{names[e.patientId] ?? e.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{e.chiefComplaint}</TableCell>
                  <TableCell>
                    <Badge variant={esiTone(e.triageLevel)}>{ESI_LABEL[e.triageLevel] ?? e.triageLevel}</Badge>
                  </TableCell>
                  <TableCell>{humanizeLabel(e.status)}</TableCell>
                  <TableCell>{bays.find((b) => b.id === e.bayId)?.name ?? '—'}</TableCell>
                  <TableCell>
                    <Can anyOf="ops:write:ed">
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        {e.status.toUpperCase() === 'WAITING' || e.status.toUpperCase() === 'RESUS' ? (
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void transitionEncounter(e, 'IN_TREATMENT')}>
                            Start treatment
                          </Button>
                        ) : null}
                        {e.status.toUpperCase() !== 'DISCHARGED' && e.status.toUpperCase() !== 'ADMITTED' ? (
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void transitionEncounter(e, 'DISCHARGED')}>
                            {t('Discharge')}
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

        <ContentPanel>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
            <h2 style={{ margin: 0, fontSize: 16 }}>Bays</h2>
            <Can anyOf="ops:write:ed">
              <Button size="sm" variant="outline" onClick={() => openBayModal()}>
                Add bay
              </Button>
            </Can>
          </div>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 12 }}>
            {bays.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No bays configured yet.</span> : null}
            {bays.map((b) => (
              <div key={b.id} style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                <Badge variant={bayTone(b.status)}>
                  {b.name} · {humanizeLabel(b.type)} · {humanizeLabel(b.status)}
                </Badge>
                <Can anyOf="ops:write:ed">
                  <Button size="sm" variant="outline" disabled={busy} onClick={() => openBayModal(b)}>
                    {t('Edit')}
                  </Button>
                  {b.status.toUpperCase() !== 'AVAILABLE' ? (
                    <Button size="sm" variant="outline" disabled={busy} onClick={() => void freeBay(b)}>
                      Free
                    </Button>
                  ) : null}
                </Can>
              </div>
            ))}
          </div>
          <Can anyOf="ops:write:ed">
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
              <div style={{ width: 260 }}>
                <Select label="ED encounter" value={bayEncounterId} onChange={(e) => setBayEncounterId(e.target.value)}>
                  <option value="">Choose an encounter</option>
                  {encounters.map((e) => (
                    <option key={e.id} value={e.id}>
                      {names[e.patientId] ?? e.patientId.slice(0, 8)} · {e.chiefComplaint}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 200 }}>
                <Select label={t('Bay')} value={bayId} onChange={(e) => setBayId(e.target.value)}>
                  <option value="">Choose a bay</option>
                  {availableBays.map((b) => (
                    <option key={b.id} value={b.id}>
                      {b.name}
                    </option>
                  ))}
                </Select>
              </div>
              <Button disabled={busy || !bayEncounterId || !bayId} onClick={() => void assignBay()}>
                Allocate
              </Button>
            </div>
          </Can>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Mass casualty</h2>
          <Can anyOf="ops:write:ed">
            <div style={{ display: 'flex', gap: 8 }}>
              <Button variant="outline" disabled={busy || Boolean(activeMassCasualty)} onClick={() => void declareMassCasualty()}>
                Declare
              </Button>
              <Button variant="outline" disabled={busy || !activeMassCasualty} onClick={() => void standDown()}>
                Stand down
              </Button>
            </div>
          </Can>
        </ContentPanel>

        <EmergencyDepthPanel apiFetch={apiFetch} apiFetchRaw={apiFetchRaw} />
      </Stack>
      ) : null}

      <Modal
        open={arrivalOpen}
        onClose={() => setArrivalOpen(false)}
        title={t('Register arrival')}
        description="Search the patient, record how they arrived and why."
        footer={
          <>
            <Button variant="outline" onClick={() => setArrivalOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!selected} onClick={() => void registerArrival()}>
              {t('Register')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
            <div style={{ flex: 1 }}>
              <Input
                label={t('Patient search')}
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                placeholder={t('Name, MRN or phone')}
              />
            </div>
            <Button variant="outline" onClick={() => void searchPatients()}>
              {t('Search')}
            </Button>
          </div>
          {results.length > 0 ? (
            <div style={{ display: 'grid', gap: 6 }}>
              {results.map((p) => (
                <Button
                  key={p.id}
                  variant={selected?.id === p.id ? 'primary' : 'outline'}
                  onClick={() => setSelected(p)}
                >
                  {fullName(p)} · {p.mrn ?? p.id.slice(0, 8)}
                </Button>
              ))}
            </div>
          ) : null}
          <Select label="Arrival mode" value={arrivalMode} onChange={(e) => setArrivalMode(e.target.value)}>
            <option value="walk_in">Walk-in</option>
            <option value="ambulance">Ambulance</option>
            <option value="transfer">{t('Transfer')}</option>
          </Select>
          {arrivalMode !== 'walk_in' ? (
            <>
              <Input label="EMS agency" value={emsAgency} onChange={(e) => setEmsAgency(e.target.value)} />
              <Input label="EMS unit / call sign" value={emsUnit} onChange={(e) => setEmsUnit(e.target.value)} />
              <Input label="EMS contact phone" value={emsContact} onChange={(e) => setEmsContact(e.target.value)} />
            </>
          ) : null}
          <Input
            label="Presenting complaint"
            value={complaint}
            onChange={(e) => setComplaint(e.target.value)}
            placeholder="e.g. chest pain, shortness of breath"
          />
          <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
            <input type="checkbox" checked={arrivalMlc} onChange={(e) => setArrivalMlc(e.target.checked)} />
            Medico-legal / police case (MLC)
          </label>
          {arrivalMlc ? (
            <Input
              label={t('MLC / police notes')}
              value={arrivalMlcNotes}
              onChange={(e) => setArrivalMlcNotes(e.target.value)}
              placeholder="Police station, brought by, injury details"
            />
          ) : null}
        </Stack>
      </Modal>

      <Modal
        open={Boolean(triageTarget)}
        onClose={() => setTriageTarget(null)}
        title="Triage assessment"
        description={triageTarget ? names[triageTarget.patientId] ?? triageTarget.patientId.slice(0, 8) : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setTriageTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void submitTriage()}>
              Save triage
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label="ESI level" value={esi} onChange={(e) => setEsi(e.target.value)}>
            {[1, 2, 3, 4, 5].map((level) => (
              <option key={level} value={String(level)}>
                {ESI_LABEL[level]}
              </option>
            ))}
          </Select>
          <Select label={t('Category')} value={category} onChange={(e) => setCategory(e.target.value)}>
            <option value="resuscitation">Resuscitation</option>
            <option value="emergency">{t('Emergency')}</option>
            <option value="urgent">{t('Urgent')}</option>
            <option value="semi_urgent">Semi-urgent</option>
            <option value="non_urgent">Non-urgent</option>
          </Select>
          <Input label="Pain score (0-10)" type="number" value={pain} onChange={(e) => setPain(e.target.value)} />
          <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
            <input type="checkbox" checked={vitalTriggers} onChange={(e) => setVitalTriggers(e.target.checked)} />
            Vital-sign triggers present
          </label>
          <Input label="Acuity notes" value={acuity} onChange={(e) => setAcuity(e.target.value)} placeholder="Observations, red flags" />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(mlcTarget)}
        onClose={() => setMlcTarget(null)}
        title="MLC / police intimation"
        description={mlcTarget ? names[mlcTarget.patientId] ?? mlcTarget.patientId.slice(0, 8) : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setMlcTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void saveMlc()}>
              {t('Save')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
            <input type="checkbox" checked={mlcFlag} onChange={(e) => setMlcFlag(e.target.checked)} />
            Medico-legal case (MLC)
          </label>
          <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
            <input type="checkbox" checked={policeIntimated} onChange={(e) => setPoliceIntimated(e.target.checked)} />
            Police informed
          </label>
          <Input label={t('MLC / police notes')} value={mlcNotes} onChange={(e) => setMlcNotes(e.target.value)} />
          <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
            The statutory MLC register is maintained under Quality &amp; Registers.
          </span>
        </Stack>
      </Modal>

      <Modal
        open={bayOpen}
        onClose={() => setBayOpen(false)}
        title={editingBay ? 'Edit bay' : 'Add bay'}
        footer={
          <>
            <Button variant="outline" onClick={() => setBayOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!bayForm.code.trim() || !bayForm.name.trim()} onClick={() => void saveBay()}>
              Save bay
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label="Bay code" value={bayForm.code} onChange={(e) => setBayForm({ ...bayForm, code: e.target.value })} />
          <Input label="Bay name" value={bayForm.name} onChange={(e) => setBayForm({ ...bayForm, name: e.target.value })} />
          <Select label="Bay type" value={bayForm.type} onChange={(e) => setBayForm({ ...bayForm, type: e.target.value })}>
            {BAY_TYPES.map((type) => (
              <option key={type} value={type}>
                {humanizeLabel(type)}
              </option>
            ))}
          </Select>
        </Stack>
      </Modal>
    </div>
  );
}
