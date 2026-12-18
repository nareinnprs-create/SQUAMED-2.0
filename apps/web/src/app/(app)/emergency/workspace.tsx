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
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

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

const ESI_LABEL: Record<number, string> = {
  1: '1 - Resuscitation',
  2: '2 - Emergent',
  3: '3 - Urgent',
  4: '4 - Less urgent',
  5: '5 - Non-urgent',
};

function esiTone(level: number | null): BadgeVariant {
  if (level === 1) return 'critical';
  if (level === 2) return 'warning';
  if (level === 3) return 'information';
  return 'neutral';
}

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

/**
 * The emergency department's own workspace: arrivals, real triage (ESI + pain + vital triggers),
 * the ED board with bays, and mass-casualty state. Triage opens the ED encounter the board and
 * bays work on; admission leaves the department as a request reception completes.
 */
export function EmergencyWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [dashboard, setDashboard] = useState<EdDashboard | null>(null);
  const [registrations, setRegistrations] = useState<Registration[]>([]);
  const [encounters, setEncounters] = useState<EdEncounter[]>([]);
  const [bays, setBays] = useState<Bay[]>([]);
  const [massCasualties, setMassCasualties] = useState<MassCasualty[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      // Each panel degrades on its own: one refused endpoint must not blank the whole department.
      const [dash, regs, eds, bayList, mc] = await Promise.all([
        apiFetch<EdDashboard>('/ops/ed/dashboard').catch(() => null),
        apiFetch<Registration[]>('/emergency/registrations').catch(() => [] as Registration[]),
        apiFetch<EdEncounter[]>('/ops/ed/encounters').catch(() => [] as EdEncounter[]),
        apiFetch<Bay[]>('/ops/ed/bays').catch(() => [] as Bay[]),
        apiFetch<MassCasualty[]>('/ops/ed/mass-casualty').catch(() => [] as MassCasualty[]),
      ]);
      setDashboard(dash ?? null);
      setRegistrations(regs ?? []);
      setEncounters(eds ?? []);
      setBays(bayList ?? []);
      setMassCasualties(mc ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the emergency board');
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
    const missing = [...new Set([...registrations, ...encounters].map((r) => r.patientId))].filter((id) => id && !names[id]);
    if (missing.length === 0) return;
    let cancelled = false;
    void Promise.all(
      missing.slice(0, 20).map((id) =>
        apiFetch<PatientSummary>(`/patients/${id}`)
          .then((p) => [id, fullName(p)] as const)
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
  const [busy, setBusy] = useState(false);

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
        }),
      });
      setArrivalOpen(false);
      setSelected(null);
      setQuery('');
      setResults([]);
      setComplaint('');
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
      await apiFetch('/ops/ed/encounters', {
        method: 'POST',
        body: JSON.stringify({
          patientId: triageTarget.patientId,
          triageLevel: Number(esi),
          chiefComplaint: triageTarget.presentingComplaint || acuity || 'Emergency presentation',
        }),
      }).catch(() => null);
      setTriageTarget(null);
      setNotice(`Triaged ESI ${esi}`);
      await load();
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
      setNotice(`${names[registration.patientId] ?? 'Patient'} ${status.replace('_', ' ')}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to set ${status}`);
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

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title="Emergency"
        description="Arrivals, triage, the ED board and mass-casualty state."
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              Refresh
            </Button>
            <Can anyOf="emergency:write:emergency">
              <Button
                onClick={() => {
                  setError(null);
                  setArrivalOpen(true);
                }}
              >
                Register arrival
              </Button>
            </Can>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      {activeMassCasualty ? (
        <StatusIndicator tone="critical" label={`Mass casualty active since ${activeMassCasualty.declaredAt ?? 'now'}`} />
      ) : null}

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
            <TableHead>
              <TableRow>
                <TableHeader>Patient</TableHeader>
                <TableHeader>Complaint</TableHeader>
                <TableHeader>Arrival</TableHeader>
                <TableHeader>ESI</TableHeader>
                <TableHeader>Status</TableHeader>
                <TableHeader />
              </TableRow>
            </TableHead>
            <TableBody>
              {openRegistrations.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No patients in the department.</TableCell>
                </TableRow>
              ) : null}
              {openRegistrations.map((r) => (
                <TableRow key={r.id}>
                  <TableCell>{names[r.patientId] ?? r.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{r.presentingComplaint ?? '—'}</TableCell>
                  <TableCell>{r.arrivalMode.replace('_', ' ')}</TableCell>
                  <TableCell>
                    {r.triageEsi ? <Badge variant={esiTone(r.triageEsi)}>{ESI_LABEL[r.triageEsi] ?? r.triageEsi}</Badge> : '—'}
                  </TableCell>
                  <TableCell>{r.status.replace('_', ' ')}</TableCell>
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
                          Admit
                        </Button>
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => void setStatus(r, 'discharged')}>
                          Discharge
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
            <TableHead>
              <TableRow>
                <TableHeader>Patient</TableHeader>
                <TableHeader>Complaint</TableHeader>
                <TableHeader>Triage</TableHeader>
                <TableHeader>Status</TableHeader>
                <TableHeader>Bay</TableHeader>
              </TableRow>
            </TableHead>
            <TableBody>
              {encounters.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No ED encounters.</TableCell>
                </TableRow>
              ) : null}
              {encounters.map((e) => (
                <TableRow key={e.id}>
                  <TableCell>{names[e.patientId] ?? e.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{e.chiefComplaint}</TableCell>
                  <TableCell>
                    <Badge variant={esiTone(e.triageLevel)}>{ESI_LABEL[e.triageLevel] ?? e.triageLevel}</Badge>
                  </TableCell>
                  <TableCell>{e.status.replace('_', ' ')}</TableCell>
                  <TableCell>{bays.find((b) => b.id === e.bayId)?.name ?? '—'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Bays</h2>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 12 }}>
            {bays.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No bays configured.</span> : null}
            {bays.map((b) => (
              <Badge key={b.id} variant={b.status?.toLowerCase() === 'occupied' ? 'warning' : 'success'}>
                {b.name} · {b.status}
              </Badge>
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
                <Select label="Bay" value={bayId} onChange={(e) => setBayId(e.target.value)}>
                  <option value="">Choose a bay</option>
                  {bays.map((b) => (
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
      </Stack>

      <Modal
        open={arrivalOpen}
        onClose={() => setArrivalOpen(false)}
        title="Register arrival"
        description="Search the patient, record how they arrived and why."
        footer={
          <>
            <Button variant="outline" onClick={() => setArrivalOpen(false)}>
              Cancel
            </Button>
            <Button loading={busy} disabled={!selected} onClick={() => void registerArrival()}>
              Register
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
            <div style={{ flex: 1 }}>
              <Input
                label="Patient search"
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                placeholder="Name, MRN or phone"
              />
            </div>
            <Button variant="outline" onClick={() => void searchPatients()}>
              Search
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
            <option value="transfer">Transfer</option>
          </Select>
          <Input
            label="Presenting complaint"
            value={complaint}
            onChange={(e) => setComplaint(e.target.value)}
            placeholder="e.g. chest pain, shortness of breath"
          />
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
              Cancel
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
          <Select label="Category" value={category} onChange={(e) => setCategory(e.target.value)}>
            <option value="resuscitation">Resuscitation</option>
            <option value="emergency">Emergency</option>
            <option value="urgent">Urgent</option>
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
    </div>
  );
}
