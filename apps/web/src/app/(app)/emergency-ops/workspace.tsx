'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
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
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
  Textarea,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const DISPOSITION_TYPES = ['ADMIT', 'DISCHARGE', 'TRANSFER', 'LAMA', 'DEATH', 'MLC'];
const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];

interface EmsDispatch {
  id: string;
  patientName: string | null;
  patientId: string | null;
  callerPhone: string | null;
  location: string | null;
  complaint: string | null;
  priority: string;
  ambulanceCode: string | null;
  status: string;
  dispatchedAt: string | null;
  prearrivalAt: string | null;
  handoverAt: string | null;
}

interface MassCasualty {
  id: string;
  activationCode: string;
  incidentType: string;
  location: string | null;
  declaredAt: string | null;
  totalCasualties: number;
  redCount: number;
  yellowCount: number;
  greenCount: number;
  blackCount: number;
  status: string;
  deactivatedAt: string | null;
}

interface Observation {
  id: string;
  patientId: string;
  registrationId: string | null;
  triageLevel: string | null;
  bedCode: string | null;
  observations: string | null;
  status: string;
  startedAt: string | null;
  disposition: string | null;
  disposedAt: string | null;
}

interface CrashCartCheck {
  id: string;
  cartCode: string;
  location: string;
  checkedBy: string | null;
  checkedAt: string | null;
  sealIntact: boolean;
  defibrillatorOk: boolean;
  airwayOk: boolean;
  drugsOk: boolean;
  findings: string | null;
  status: string;
}

interface TriageRecord {
  id: string;
  patientId: string | null;
  registrationId: string | null;
  chiefComplaint: string | null;
  triageLevel: string;
  vitalsSummary: string | null;
  unknownPatient: boolean;
  status: string;
  triagedBy: string | null;
  triagedAt: string | null;
}

interface Disposition {
  id: string;
  patientId: string;
  registrationId: string | null;
  dispositionType: string;
  destination: string | null;
  notes: string | null;
  status: string;
  decidedBy: string | null;
  decidedAt: string | null;
}

interface Summary {
  activeDispatches: number;
  activeMassCasualty: number;
  observingPatients: number;
  failedCrashCarts: number;
  activeTriage: number;
  plannedDispositions: number;
}

const emptyEmsForm = {
  patientName: '',
  patientId: '',
  callerPhone: '',
  location: '',
  complaint: '',
  priority: 'HIGH',
  ambulanceCode: '',
};
const emptyCasualtyForm = {
  activationCode: '',
  incidentType: '',
  location: '',
  redCount: '0',
  yellowCount: '0',
  greenCount: '0',
  blackCount: '0',
};
const emptyObservationForm = {
  patientId: '',
  registrationId: '',
  triageLevel: '',
  bedCode: '',
  observations: '',
};
const emptyCrashCartForm = {
  cartCode: '',
  location: '',
  findings: '',
  sealIntact: true,
  defibrillatorOk: true,
  airwayOk: true,
  drugsOk: true,
};
const emptyTriageForm = {
  patientId: '',
  triageLevel: '',
  chiefComplaint: '',
  vitalsSummary: '',
  unknownPatient: false,
};
const emptyDispositionForm = {
  patientId: '',
  dispositionType: 'ADMIT',
  destination: '',
  notes: '',
};

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['HANDOVER', 'PASS', 'COMPLETED', 'DEACTIVATED', 'DISPOSED', 'ADMITTED', 'TRANSFERRED', 'DISPOSITIONED'].includes(upper)) {
    return 'success';
  }
  if (['CANCELLED', 'FAIL', 'ACTION_REQUIRED'].includes(upper)) return 'critical';
  if (['DISPATCHED', 'EN_ROUTE', 'ON_SCENE', 'PREARRIVAL', 'OBSERVING', 'TRIAGED', 'IN_TREATMENT', 'PLANNED', 'ACTIVE'].includes(upper)) {
    return 'warning';
  }
  return 'neutral';
}

function count(value: string): number {
  const parsed = Number(value);
  return Number.isFinite(parsed) && parsed > 0 ? Math.floor(parsed) : 0;
}

export function EmergencyOpsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('ems');
  const [dispatches, setDispatches] = useState<EmsDispatch[]>([]);
  const [casualties, setCasualties] = useState<MassCasualty[]>([]);
  const [observations, setObservations] = useState<Observation[]>([]);
  const [crashCarts, setCrashCarts] = useState<CrashCartCheck[]>([]);
  const [triage, setTriage] = useState<TriageRecord[]>([]);
  const [dispositions, setDispositions] = useState<Disposition[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [emsForm, setEmsForm] = useState(emptyEmsForm);
  const [casualtyForm, setCasualtyForm] = useState(emptyCasualtyForm);
  const [observationForm, setObservationForm] = useState(emptyObservationForm);
  const [crashCartForm, setCrashCartForm] = useState(emptyCrashCartForm);
  const [triageForm, setTriageForm] = useState(emptyTriageForm);
  const [dispositionForm, setDispositionForm] = useState(emptyDispositionForm);

  const load = useCallback(async () => {
    try {
      const [ems, mc, obs, cc, tri, dis, sum] = await Promise.all([
        apiFetch<EmsDispatch[]>('/emergency-ops/ems-dispatches').catch(() => [] as EmsDispatch[]),
        apiFetch<MassCasualty[]>('/emergency-ops/mass-casualty').catch(() => [] as MassCasualty[]),
        apiFetch<Observation[]>('/emergency-ops/observations').catch(() => [] as Observation[]),
        apiFetch<CrashCartCheck[]>('/emergency-ops/crash-cart-checks').catch(() => [] as CrashCartCheck[]),
        apiFetch<TriageRecord[]>('/emergency-ops/triage').catch(() => [] as TriageRecord[]),
        apiFetch<Disposition[]>('/emergency-ops/dispositions').catch(() => [] as Disposition[]),
        apiFetch<Summary>('/emergency-ops/summary').catch(() => null),
      ]);
      setDispatches(Array.isArray(ems) ? ems : []);
      setCasualties(Array.isArray(mc) ? mc : []);
      setObservations(Array.isArray(obs) ? obs : []);
      setCrashCarts(Array.isArray(cc) ? cc : []);
      setTriage(Array.isArray(tri) ? tri : []);
      setDispositions(Array.isArray(dis) ? dis : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load emergency operations workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['emergencyops'], load);

  async function act(path: string, key: string, body: Record<string, unknown> = {}, method = 'POST') {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
      return false;
    } finally {
      setBusy(null);
    }
  }

  async function createDispatch() {
    const ok = await act('/emergency-ops/ems-dispatches', 'ems', {
      patientName: emsForm.patientName || null,
      patientId: emsForm.patientId || null,
      callerPhone: emsForm.callerPhone || null,
      location: emsForm.location || null,
      complaint: emsForm.complaint || null,
      priority: emsForm.priority,
      ambulanceCode: emsForm.ambulanceCode || null,
    });
    if (ok) {
      setEmsForm(emptyEmsForm);
      setNotice('EMS dispatch recorded.');
    }
  }

  async function createCasualty() {
    const ok = await act('/emergency-ops/mass-casualty', 'casualty', {
      activationCode: casualtyForm.activationCode,
      incidentType: casualtyForm.incidentType,
      location: casualtyForm.location || null,
      redCount: count(casualtyForm.redCount),
      yellowCount: count(casualtyForm.yellowCount),
      greenCount: count(casualtyForm.greenCount),
      blackCount: count(casualtyForm.blackCount),
    });
    if (ok) {
      setCasualtyForm(emptyCasualtyForm);
      setNotice('Mass casualty activated.');
    }
  }

  async function createObservation() {
    const ok = await act('/emergency-ops/observations', 'observation', {
      patientId: observationForm.patientId,
      registrationId: observationForm.registrationId || null,
      triageLevel: observationForm.triageLevel || null,
      bedCode: observationForm.bedCode || null,
      observations: observationForm.observations || null,
    });
    if (ok) {
      setObservationForm(emptyObservationForm);
      setNotice('Observation started.');
    }
  }

  async function createCrashCart() {
    const ok = await act('/emergency-ops/crash-cart-checks', 'crash-cart', {
      cartCode: crashCartForm.cartCode,
      location: crashCartForm.location,
      findings: crashCartForm.findings || null,
      sealIntact: crashCartForm.sealIntact,
      defibrillatorOk: crashCartForm.defibrillatorOk,
      airwayOk: crashCartForm.airwayOk,
      drugsOk: crashCartForm.drugsOk,
    });
    if (ok) {
      setCrashCartForm(emptyCrashCartForm);
      setNotice('Crash cart check recorded.');
    }
  }

  async function createTriage() {
    const ok = await act('/emergency-ops/triage', 'triage', {
      patientId: triageForm.patientId || null,
      triageLevel: triageForm.triageLevel,
      chiefComplaint: triageForm.chiefComplaint || null,
      vitalsSummary: triageForm.vitalsSummary || null,
      unknownPatient: triageForm.unknownPatient,
    });
    if (ok) {
      setTriageForm(emptyTriageForm);
      setNotice('Triage record saved.');
    }
  }

  async function createDisposition() {
    const ok = await act('/emergency-ops/dispositions', 'disposition', {
      patientId: dispositionForm.patientId,
      dispositionType: dispositionForm.dispositionType,
      destination: dispositionForm.destination || null,
      notes: dispositionForm.notes || null,
    });
    if (ok) {
      setDispositionForm(emptyDispositionForm);
      setNotice('Disposition planned.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active dispatches', value: String(summary.activeDispatches ?? 0) },
        { label: 'Active mass casualty', value: String(summary.activeMassCasualty ?? 0) },
        { label: 'Observing patients', value: String(summary.observingPatients ?? 0) },
        { label: 'Failed crash carts', value: String(summary.failedCrashCarts ?? 0) },
        { label: 'Active triage', value: String(summary.activeTriage ?? 0) },
        { label: 'Planned dispositions', value: String(summary.plannedDispositions ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Emergency Depth Operations')}
        description="EMS dispatch, mass casualty activation, ED observation, crash cart checks, triage and disposition operations."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        {summary ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))', gap: 10 }}>
            {cards.map((card) => (
              <ContentPanel key={card.label}>
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{card.label}</div>
                <div style={{ fontSize: 20, fontWeight: 600 }}>{card.value}</div>
              </ContentPanel>
            ))}
          </div>
        ) : null}

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="ems">EMS</TabsTrigger>
            <TabsTrigger value="mass-casualty">Mass casualty</TabsTrigger>
            <TabsTrigger value="observation">Observation</TabsTrigger>
            <TabsTrigger value="crash-carts">Crash carts</TabsTrigger>
            <TabsTrigger value="triage">Triage</TabsTrigger>
            <TabsTrigger value="dispositions">Dispositions</TabsTrigger>
          </TabsList>

          <TabsContent value="ems">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Phone</TableHead>
                      <TableHead>Location</TableHead>
                      <TableHead>Complaint</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Ambulance</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {dispatches.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No EMS dispatches recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {dispatches.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientName ?? (row.patientId ? row.patientId.slice(0, 8) : '-')}</TableCell>
                        <TableCell>{row.callerPhone ?? '-'}</TableCell>
                        <TableCell>{row.location ?? '-'}</TableCell>
                        <TableCell>{row.complaint ?? '-'}</TableCell>
                        <TableCell>{row.priority}</TableCell>
                        <TableCell>{row.ambulanceCode ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="emergencyops:write:case">
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              {row.status === 'DISPATCHED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ems-${row.id}`}
                                  onClick={() => void act(`/emergency-ops/ems-dispatches/${row.id}/status`, `ems-${row.id}`, { status: 'EN_ROUTE' }, 'PATCH')}
                                >
                                  En route
                                </Button>
                              ) : null}
                              {row.status === 'EN_ROUTE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ems-${row.id}`}
                                  onClick={() => void act(`/emergency-ops/ems-dispatches/${row.id}/status`, `ems-${row.id}`, { status: 'ON_SCENE' }, 'PATCH')}
                                >
                                  On scene
                                </Button>
                              ) : null}
                              {row.status === 'ON_SCENE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ems-${row.id}`}
                                  onClick={() => void act(`/emergency-ops/ems-dispatches/${row.id}/status`, `ems-${row.id}`, { status: 'PREARRIVAL' }, 'PATCH')}
                                >
                                  Pre-arrival
                                </Button>
                              ) : null}
                              {row.status === 'PREARRIVAL' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ems-${row.id}`}
                                  onClick={() => void act(`/emergency-ops/ems-dispatches/${row.id}/status`, `ems-${row.id}`, { status: 'HANDOVER' }, 'PATCH')}
                                >
                                  Handover
                                </Button>
                              ) : null}
                              {!['HANDOVER', 'CANCELLED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `ems-${row.id}`}
                                  onClick={() => void act(`/emergency-ops/ems-dispatches/${row.id}/status`, `ems-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                >
                                  Cancel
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

              <Can anyOf="emergencyops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New EMS dispatch</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="EMS patient name" value={emsForm.patientName} onChange={(e) => setEmsForm({ ...emsForm, patientName: e.target.value })} />
                      <Input label="EMS patient ID" value={emsForm.patientId} onChange={(e) => setEmsForm({ ...emsForm, patientId: e.target.value })} />
                      <Input label="Caller phone" value={emsForm.callerPhone} onChange={(e) => setEmsForm({ ...emsForm, callerPhone: e.target.value })} />
                      <Input label="EMS location" value={emsForm.location} onChange={(e) => setEmsForm({ ...emsForm, location: e.target.value })} />
                      <Input label="Ambulance code" value={emsForm.ambulanceCode} onChange={(e) => setEmsForm({ ...emsForm, ambulanceCode: e.target.value })} />
                      <Select label="Priority" value={emsForm.priority} onChange={(e) => setEmsForm({ ...emsForm, priority: e.target.value })}>
                        {PRIORITIES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Textarea
                      aria-label="EMS complaint"
                      rows={2}
                      value={emsForm.complaint}
                      onChange={(e) => setEmsForm({ ...emsForm, complaint: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'ems' || (!emsForm.patientName.trim() && !emsForm.patientId.trim())}
                        onClick={() => void createDispatch()}
                      >
                        Dispatch EMS
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="mass-casualty">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Incident</TableHead>
                      <TableHead>Location</TableHead>
                      <TableHead>Casualties</TableHead>
                      <TableHead>Red / Yellow / Green / Black</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {casualties.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No mass casualty activations recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {casualties.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.activationCode}</TableCell>
                        <TableCell>{row.incidentType}</TableCell>
                        <TableCell>{row.location ?? '-'}</TableCell>
                        <TableCell>{row.totalCasualties}</TableCell>
                        <TableCell>
                          {row.redCount} / {row.yellowCount} / {row.greenCount} / {row.blackCount}
                        </TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="emergencyops:manage:disaster">
                            {row.status === 'ACTIVE' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `mc-${row.id}`}
                                onClick={() => void act(`/emergency-ops/mass-casualty/${row.id}/status`, `mc-${row.id}`, { status: 'DEACTIVATED' }, 'PATCH')}
                              >
                                Deactivate
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `mc-${row.id}`}
                                onClick={() => void act(`/emergency-ops/mass-casualty/${row.id}/status`, `mc-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                              >
                                Reactivate
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="emergencyops:manage:disaster">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Activate mass casualty</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Activation code" value={casualtyForm.activationCode} onChange={(e) => setCasualtyForm({ ...casualtyForm, activationCode: e.target.value })} />
                      <Input label="Incident type" value={casualtyForm.incidentType} onChange={(e) => setCasualtyForm({ ...casualtyForm, incidentType: e.target.value })} />
                      <Input label="Mass casualty location" value={casualtyForm.location} onChange={(e) => setCasualtyForm({ ...casualtyForm, location: e.target.value })} />
                      <Input label="Red count" value={casualtyForm.redCount} onChange={(e) => setCasualtyForm({ ...casualtyForm, redCount: e.target.value })} />
                      <Input label="Yellow count" value={casualtyForm.yellowCount} onChange={(e) => setCasualtyForm({ ...casualtyForm, yellowCount: e.target.value })} />
                      <Input label="Green count" value={casualtyForm.greenCount} onChange={(e) => setCasualtyForm({ ...casualtyForm, greenCount: e.target.value })} />
                      <Input label="Black count" value={casualtyForm.blackCount} onChange={(e) => setCasualtyForm({ ...casualtyForm, blackCount: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'casualty' || !casualtyForm.activationCode.trim() || !casualtyForm.incidentType.trim()}
                        onClick={() => void createCasualty()}
                      >
                        Activate mass casualty
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="observation">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Triage</TableHead>
                      <TableHead>Bed</TableHead>
                      <TableHead>Observations</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Disposition</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {observations.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No ED observations recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {observations.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.triageLevel ?? '-'}</TableCell>
                        <TableCell>{row.bedCode ?? '-'}</TableCell>
                        <TableCell>{row.observations ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.disposition ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="emergencyops:write:case">
                            {row.status === 'OBSERVING' ? (
                              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                                <Button
                                  size="sm"
                                  disabled={busy === `obs-${row.id}`}
                                  onClick={() => void act(`/emergency-ops/observations/${row.id}/status`, `obs-${row.id}`, { status: 'DISPOSED' }, 'PATCH')}
                                >
                                  Dispose
                                </Button>
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `obs-${row.id}`}
                                  onClick={() => void act(`/emergency-ops/observations/${row.id}/status`, `obs-${row.id}`, { status: 'ADMITTED' }, 'PATCH')}
                                >
                                  Admit
                                </Button>
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `obs-${row.id}`}
                                  onClick={() => void act(`/emergency-ops/observations/${row.id}/status`, `obs-${row.id}`, { status: 'TRANSFERRED' }, 'PATCH')}
                                >
                                  Transfer
                                </Button>
                              </div>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="emergencyops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Start observation</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Observation patient ID" value={observationForm.patientId} onChange={(e) => setObservationForm({ ...observationForm, patientId: e.target.value })} />
                      <Input label="Observation registration ID" value={observationForm.registrationId} onChange={(e) => setObservationForm({ ...observationForm, registrationId: e.target.value })} />
                      <Input label="Observation triage level" value={observationForm.triageLevel} onChange={(e) => setObservationForm({ ...observationForm, triageLevel: e.target.value })} />
                      <Input label="Bed code" value={observationForm.bedCode} onChange={(e) => setObservationForm({ ...observationForm, bedCode: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Observation notes"
                      rows={2}
                      value={observationForm.observations}
                      onChange={(e) => setObservationForm({ ...observationForm, observations: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'observation' || !observationForm.patientId.trim()}
                        onClick={() => void createObservation()}
                      >
                        Start observation
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="crash-carts">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Cart</TableHead>
                      <TableHead>Location</TableHead>
                      <TableHead>Checked at</TableHead>
                      <TableHead>Seal</TableHead>
                      <TableHead>Defibrillator</TableHead>
                      <TableHead>Airway</TableHead>
                      <TableHead>Drugs</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {crashCarts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No crash cart checks recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {crashCarts.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.cartCode}</TableCell>
                        <TableCell>{row.location}</TableCell>
                        <TableCell>{row.checkedAt ?? '-'}</TableCell>
                        <TableCell>{row.sealIntact ? 'OK' : 'Issue'}</TableCell>
                        <TableCell>{row.defibrillatorOk ? 'OK' : 'Issue'}</TableCell>
                        <TableCell>{row.airwayOk ? 'OK' : 'Issue'}</TableCell>
                        <TableCell>{row.drugsOk ? 'OK' : 'Issue'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="emergencyops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record crash cart check</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Cart code" value={crashCartForm.cartCode} onChange={(e) => setCrashCartForm({ ...crashCartForm, cartCode: e.target.value })} />
                      <Input label="Crash cart location" value={crashCartForm.location} onChange={(e) => setCrashCartForm({ ...crashCartForm, location: e.target.value })} />
                    </div>
                    <div style={{ display: 'flex', gap: 16, flexWrap: 'wrap' }}>
                      <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                        <input type="checkbox" checked={crashCartForm.sealIntact} onChange={(e) => setCrashCartForm({ ...crashCartForm, sealIntact: e.target.checked })} />
                        Seal intact
                      </label>
                      <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                        <input type="checkbox" checked={crashCartForm.defibrillatorOk} onChange={(e) => setCrashCartForm({ ...crashCartForm, defibrillatorOk: e.target.checked })} />
                        Defibrillator OK
                      </label>
                      <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                        <input type="checkbox" checked={crashCartForm.airwayOk} onChange={(e) => setCrashCartForm({ ...crashCartForm, airwayOk: e.target.checked })} />
                        Airway OK
                      </label>
                      <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                        <input type="checkbox" checked={crashCartForm.drugsOk} onChange={(e) => setCrashCartForm({ ...crashCartForm, drugsOk: e.target.checked })} />
                        Drugs OK
                      </label>
                    </div>
                    <Textarea
                      aria-label="Crash cart findings"
                      rows={2}
                      value={crashCartForm.findings}
                      onChange={(e) => setCrashCartForm({ ...crashCartForm, findings: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'crash-cart' || !crashCartForm.cartCode.trim() || !crashCartForm.location.trim()}
                        onClick={() => void createCrashCart()}
                      >
                        Record cart check
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="triage">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Chief complaint</TableHead>
                      <TableHead>Triage level</TableHead>
                      <TableHead>Unknown patient</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {triage.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No triage records.</TableCell>
                      </TableRow>
                    ) : null}
                    {triage.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : 'Unknown'}</TableCell>
                        <TableCell>{row.chiefComplaint ?? '-'}</TableCell>
                        <TableCell>{row.triageLevel}</TableCell>
                        <TableCell>{row.unknownPatient ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="emergencyops:write:case">
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              {row.status === 'TRIAGED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `tri-${row.id}`}
                                  onClick={() => void act(`/emergency-ops/triage/${row.id}/status`, `tri-${row.id}`, { status: 'IN_TREATMENT' }, 'PATCH')}
                                >
                                  Start treatment
                                </Button>
                              ) : null}
                              {['TRIAGED', 'IN_TREATMENT'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `tri-${row.id}`}
                                  onClick={() => void act(`/emergency-ops/triage/${row.id}/status`, `tri-${row.id}`, { status: 'DISPOSITIONED' }, 'PATCH')}
                                >
                                  Mark dispositioned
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

              <Can anyOf="emergencyops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record triage</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Triage patient ID" value={triageForm.patientId} onChange={(e) => setTriageForm({ ...triageForm, patientId: e.target.value })} />
                      <Input label="Triage level" value={triageForm.triageLevel} onChange={(e) => setTriageForm({ ...triageForm, triageLevel: e.target.value })} />
                    </div>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input type="checkbox" checked={triageForm.unknownPatient} onChange={(e) => setTriageForm({ ...triageForm, unknownPatient: e.target.checked })} />
                      Unknown patient
                    </label>
                    <Textarea
                      aria-label="Chief complaint"
                      rows={2}
                      value={triageForm.chiefComplaint}
                      onChange={(e) => setTriageForm({ ...triageForm, chiefComplaint: e.target.value })}
                    />
                    <Input label="Vitals summary" value={triageForm.vitalsSummary} onChange={(e) => setTriageForm({ ...triageForm, vitalsSummary: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'triage' || !triageForm.triageLevel.trim() || (!triageForm.unknownPatient && !triageForm.patientId.trim())}
                        onClick={() => void createTriage()}
                      >
                        Record triage
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="dispositions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Destination</TableHead>
                      <TableHead>Notes</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {dispositions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No dispositions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {dispositions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.dispositionType}</TableCell>
                        <TableCell>{row.destination ?? '-'}</TableCell>
                        <TableCell>{row.notes ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="emergencyops:write:case">
                            {row.status === 'PLANNED' ? (
                              <div style={{ display: 'flex', gap: 6 }}>
                                <Button
                                  size="sm"
                                  disabled={busy === `dis-${row.id}`}
                                  onClick={() => void act(`/emergency-ops/dispositions/${row.id}/status`, `dis-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete
                                </Button>
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `dis-${row.id}`}
                                  onClick={() => void act(`/emergency-ops/dispositions/${row.id}/status`, `dis-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                >
                                  Cancel
                                </Button>
                              </div>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="emergencyops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Plan disposition</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Disposition patient ID" value={dispositionForm.patientId} onChange={(e) => setDispositionForm({ ...dispositionForm, patientId: e.target.value })} />
                      <Select label="Disposition type" value={dispositionForm.dispositionType} onChange={(e) => setDispositionForm({ ...dispositionForm, dispositionType: e.target.value })}>
                        {DISPOSITION_TYPES.map((d) => (
                          <option key={d} value={d}>
                            {d}
                          </option>
                        ))}
                      </Select>
                      <Input label="Destination" value={dispositionForm.destination} onChange={(e) => setDispositionForm({ ...dispositionForm, destination: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Disposition notes"
                      rows={2}
                      value={dispositionForm.notes}
                      onChange={(e) => setDispositionForm({ ...dispositionForm, notes: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'disposition' || !dispositionForm.patientId.trim()}
                        onClick={() => void createDisposition()}
                      >
                        Plan disposition
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>
        </Tabs>
      </Stack>
    </div>
  );
}
