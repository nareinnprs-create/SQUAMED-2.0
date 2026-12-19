'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow, Textarea } from '@squamed/ui';
import { Can } from '@/components/can';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface Patient { id: string; firstName: string | null; lastName: string | null; mrn: string | null; }
interface Registration { id: string; patientId: string; arrivalMode: string; status: string; mlcFlag: boolean; }
interface Trauma { id: string; patientId: string; mechanism: string | null; injuryType: string | null; injurySeverityScore: number | null; glasgowComaScale: number | null; traumaTeamActivated: boolean; outcome: string | null; disposition: string | null; }
interface Mci { id: string; incidentCode: string; title: string; incidentType: string | null; declaredAt: string | null; status: string; commandLead: string | null; triageZone: string | null; totalCasualties: number; redCount: number; yellowCount: number; greenCount: number; blackCount: number; bedsRequired: number | null; }
interface Ems { id: string; registrationId: string | null; patientId: string | null; agency: string | null; ambulanceUnit: string | null; crewLead: string | null; eta: string | null; handoverAt: string | null; prehospitalVitals: string | null; interventions: string | null; gcs: number | null; mechanism: string | null; status: string; }
interface Mlc { id: string; registrationId: string; patientId: string; mlcNumber: string | null; incidentType: string | null; policeStation: string | null; firNumber: string | null; informedOfficer: string | null; informedAt: string | null; samplesCollected: boolean; courtRequisition: boolean; status: string; }

const num = (v: string): number | undefined => (v.trim() === '' ? undefined : Number(v));
const asList = <T,>(v: unknown): T[] => (Array.isArray(v) ? (v as T[]) : []);
const pname = (p: Patient | null) => (p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '');

function PatientSearch({ apiFetch, selected, onSelect }: { apiFetch: ApiFetch; selected: Patient | null; onSelect: (p: Patient | null) => void }) {
  const [query, setQuery] = useState('');
  const [results, setResults] = useState<Patient[]>([]);
  async function search() {
    if (query.trim().length < 2) return setResults([]);
    try { setResults(asList<Patient>(await apiFetch<Patient[]>(`/patients?query=${encodeURIComponent(query.trim())}&size=8`))); } catch { setResults([]); }
  }
  return (
    <Stack gap={8}>
      <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
        <div style={{ flex: 1 }}><Input label="Find patient" value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Name, MRN or phone" /></div>
        <Button variant="outline" onClick={() => void search()}>Find</Button>
      </div>
      {selected ? <Badge variant="information">Selected: {pname(selected)}</Badge> : null}
      {results.length > 0 ? (
        <div style={{ display: 'grid', gap: 6 }}>
          {results.map((p) => <Button key={p.id} size="sm" variant={selected?.id === p.id ? 'primary' : 'outline'} onClick={() => onSelect(p)}>{pname(p)} — {p.mrn ?? p.id.slice(0, 8)}</Button>)}
        </div>
      ) : null}
    </Stack>
  );
}

export function EmergencyDepthPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<'trauma' | 'mci' | 'ems' | 'mlc'>('trauma');
  const [patient, setPatient] = useState<Patient | null>(null);
  const [registrations, setRegistrations] = useState<Registration[]>([]);
  const [traumaList, setTraumaList] = useState<Trauma[]>([]);
  const [mciList, setMciList] = useState<Mci[]>([]);
  const [emsList, setEmsList] = useState<Ems[]>([]);
  const [mlcList, setMlcList] = useState<Mlc[]>([]);
  const [registrationId, setRegistrationId] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [traumaForm, setTraumaForm] = useState({ mechanism: '', injuryType: '', bodyRegion: '', injurySeverityScore: '', glasgowComaScale: '', traumaTeamActivated: false, outcome: '', disposition: '', notes: '' });
  const [mciForm, setMciForm] = useState({ incidentCode: '', title: '', incidentType: '', commandLead: '', triageZone: '', redCount: '', yellowCount: '', greenCount: '', blackCount: '', bedsRequired: '', notes: '' });
  const [emsForm, setEmsForm] = useState({ agency: '', ambulanceUnit: '', crewLead: '', eta: '', prehospitalVitals: '', interventions: '', gcs: '', mechanism: '', notes: '' });
  const [mlcForm, setMlcForm] = useState({ mlcNumber: '', incidentType: '', policeStation: '', firNumber: '', informedOfficer: '', informed: false, injuryDescription: '', samplesCollected: false, handedOverTo: '', courtRequisition: false, notes: '' });

  const load = useCallback(async () => {
    try {
      const [r, t, m, e, l] = await Promise.all([
        apiFetch<Registration[]>('/emergency/registrations').catch(() => [] as Registration[]),
        apiFetch<Trauma[]>('/emergency/trauma-registry').catch(() => [] as Trauma[]),
        apiFetch<Mci[]>('/emergency/mass-casualty').catch(() => [] as Mci[]),
        apiFetch<Ems[]>('/emergency/ems-handovers').catch(() => [] as Ems[]),
        apiFetch<Mlc[]>('/emergency/mlc-records').catch(() => [] as Mlc[]),
      ]);
      setRegistrations(asList<Registration>(r)); setTraumaList(asList<Trauma>(t)); setMciList(asList<Mci>(m)); setEmsList(asList<Ems>(e)); setMlcList(asList<Mlc>(l));
    } catch (err) { setError(err instanceof Error ? err.message : 'Failed to load emergency depth data'); }
  }, [apiFetch]);

  useEffect(() => { void load(); }, [load]);

  async function post(path: string, body: unknown, message: string) {
    setBusy(true); setError(null); setNotice(null);
    try { await apiFetch(path, { method: 'POST', body: JSON.stringify(body) }); setNotice(message); await load(); return true; }
    catch (e) { setError(e instanceof Error ? e.message : message); return false; }
    finally { setBusy(false); }
  }

  async function patch(path: string, body: unknown, message: string) {
    setBusy(true); setError(null); setNotice(null);
    try { await apiFetch(path, { method: 'PATCH', body: JSON.stringify(body) }); setNotice(message); await load(); }
    catch (e) { setError(e instanceof Error ? e.message : message); }
    finally { setBusy(false); }
  }

  return (
    <ContentPanel>
      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Trauma registry, mass-casualty command, EMS handover & MLC workflow</h2>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', margin: '10px 0' }}>
        {(['trauma', 'mci', 'ems', 'mlc'] as const).map((key) => (
          <Button key={key} size="sm" variant={tab === key ? 'primary' : 'outline'} onClick={() => setTab(key)}>
            {key === 'trauma' ? 'Trauma registry' : key === 'mci' ? 'Mass casualty command' : key === 'ems' ? 'EMS handover' : 'MLC records'}
          </Button>
        ))}
      </div>

      {tab === 'trauma' ? (
        <Stack gap={12}>
          <Table>
            <TableHeader><TableRow><TableHead>Patient</TableHead><TableHead>Mechanism / injury</TableHead><TableHead>ISS</TableHead><TableHead>GCS</TableHead><TableHead>Team activated</TableHead><TableHead>Outcome / disposition</TableHead></TableRow></TableHeader>
            <TableBody>
              {traumaList.length === 0 ? <TableRow><TableCell colSpan={6}>No trauma registry entries.</TableCell></TableRow> : null}
              {traumaList.map((t) => (
                <TableRow key={t.id}>
                  <TableCell>{t.patientId.slice(0, 8)}</TableCell><TableCell>{t.mechanism ?? '-'}{t.injuryType ? ` — ${t.injuryType}` : ''}</TableCell>
                  <TableCell>{t.injurySeverityScore ?? '-'}</TableCell><TableCell>{t.glasgowComaScale ?? '-'}</TableCell>
                  <TableCell><Badge variant={t.traumaTeamActivated ? 'critical' : 'neutral'}>{t.traumaTeamActivated ? 'yes' : 'no'}</Badge></TableCell>
                  <TableCell>{[t.outcome, t.disposition].filter(Boolean).join(' / ') || '-'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="emergency:write:emergency">
            <PatientSearch apiFetch={apiFetch} selected={patient} onSelect={setPatient} />
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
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
            <Button loading={busy} disabled={!patient} onClick={() => void post('/emergency/trauma-registry', {
              patientId: patient?.id, mechanism: traumaForm.mechanism || undefined, injuryType: traumaForm.injuryType || undefined, bodyRegion: traumaForm.bodyRegion || undefined,
              injurySeverityScore: num(traumaForm.injurySeverityScore), glasgowComaScale: num(traumaForm.glasgowComaScale), traumaTeamActivated: traumaForm.traumaTeamActivated,
              outcome: traumaForm.outcome || undefined, disposition: traumaForm.disposition || undefined, notes: traumaForm.notes || undefined,
            }, 'Trauma registry entry saved')}>Add trauma registry entry</Button>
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
                  <TableCell>{m.incidentCode} — {m.title}</TableCell>
                  <TableCell>{m.declaredAt ? new Date(m.declaredAt).toLocaleString() : '-'}</TableCell>
                  <TableCell>{[m.commandLead, m.triageZone].filter(Boolean).join(' / ') || '-'}</TableCell>
                  <TableCell>{m.totalCasualties}</TableCell>
                  <TableCell>{m.redCount} / {m.yellowCount} / {m.greenCount} / {m.blackCount}</TableCell>
                  <TableCell><Badge variant={m.status === 'active' ? 'critical' : 'success'}>{m.status}</Badge></TableCell>
                  <TableCell>
                    <Can anyOf="emergency:write:emergency">
                      {m.status === 'active' ? (
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => void patch(`/emergency/mass-casualty/${m.id}/stand-down`, {}, 'Mass casualty stood down')}>Stand down</Button>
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
            <Button loading={busy} onClick={() => void post('/emergency/mass-casualty', {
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
            <TableHeader><TableRow><TableHead>Agency / unit</TableHead><TableHead>Crew lead</TableHead><TableHead>ETA / handover</TableHead><TableHead>Vitals / GCS</TableHead><TableHead>Interventions</TableHead><TableHead>Status</TableHead><TableHead /></TableRow></TableHeader>
            <TableBody>
              {emsList.length === 0 ? <TableRow><TableCell colSpan={7}>No EMS handovers.</TableCell></TableRow> : null}
              {emsList.map((e) => (
                <TableRow key={e.id}>
                  <TableCell>{[e.agency, e.ambulanceUnit].filter(Boolean).join(' — ') || '-'}</TableCell>
                  <TableCell>{e.crewLead ?? '-'}</TableCell>
                  <TableCell>{e.eta ? new Date(e.eta).toLocaleString() : '-'}{e.handoverAt ? ` / ${new Date(e.handoverAt).toLocaleTimeString()}` : ''}</TableCell>
                  <TableCell>{e.prehospitalVitals ?? '-'}{e.gcs != null ? ` (GCS ${e.gcs})` : ''}</TableCell>
                  <TableCell>{e.interventions ?? '-'}</TableCell>
                  <TableCell><Badge variant={e.status === 'received' ? 'success' : 'information'}>{e.status}</Badge></TableCell>
                  <TableCell>
                    <Can anyOf="emergency:write:emergency">
                      {e.status !== 'received' ? (
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => void patch(`/emergency/ems-handovers/${e.id}/status`, { status: 'received' }, 'EMS handover received')}>Receive</Button>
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
            <Button loading={busy} onClick={() => void post('/emergency/ems-handovers', {
              agency: emsForm.agency || undefined, ambulanceUnit: emsForm.ambulanceUnit || undefined, crewLead: emsForm.crewLead || undefined,
              eta: emsForm.eta ? new Date(emsForm.eta).toISOString() : undefined, prehospitalVitals: emsForm.prehospitalVitals || undefined,
              interventions: emsForm.interventions || undefined, gcs: num(emsForm.gcs), mechanism: emsForm.mechanism || undefined,
            }, 'EMS handover recorded')}>Record EMS handover</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'mlc' ? (
        <Stack gap={12}>
          <Table>
            <TableHeader><TableRow><TableHead>MLC #</TableHead><TableHead>Patient</TableHead><TableHead>Incident / police station</TableHead><TableHead>FIR / officer</TableHead><TableHead>Informed</TableHead><TableHead>Samples</TableHead><TableHead>Status</TableHead></TableRow></TableHeader>
            <TableBody>
              {mlcList.length === 0 ? <TableRow><TableCell colSpan={7}>No MLC records.</TableCell></TableRow> : null}
              {mlcList.map((m) => (
                <TableRow key={m.id}>
                  <TableCell>{m.mlcNumber ?? '-'}</TableCell><TableCell>{m.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{m.incidentType ?? '-'}{m.policeStation ? ` — ${m.policeStation}` : ''}</TableCell>
                  <TableCell>{[m.firNumber, m.informedOfficer].filter(Boolean).join(' / ') || '-'}</TableCell>
                  <TableCell>{m.informedAt ? new Date(m.informedAt).toLocaleString() : 'No'}</TableCell>
                  <TableCell><Badge variant={m.samplesCollected ? 'success' : 'neutral'}>{m.samplesCollected ? 'collected' : 'pending'}</Badge></TableCell>
                  <TableCell><Badge variant={m.status === 'closed' ? 'success' : 'warning'}>{m.status}</Badge></TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="emergency:write:emergency">
            <Select label="ED registration" value={registrationId} onChange={(e) => setRegistrationId(e.target.value)}>
              <option value="">Select registration</option>
              {registrations.map((r) => <option key={r.id} value={r.id}>{r.patientId.slice(0, 8)} — {r.status}{r.mlcFlag ? ' — MLC' : ''}</option>)}
            </Select>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="MLC number" value={mlcForm.mlcNumber} onChange={(e) => setMlcForm({ ...mlcForm, mlcNumber: e.target.value })} />
              <Input label="Incident type" value={mlcForm.incidentType} onChange={(e) => setMlcForm({ ...mlcForm, incidentType: e.target.value })} />
              <Input label="Police station" value={mlcForm.policeStation} onChange={(e) => setMlcForm({ ...mlcForm, policeStation: e.target.value })} />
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
            <Button loading={busy} disabled={!registrationId} onClick={() => void post(`/emergency/registrations/${registrationId}/mlc-record`, {
              mlcNumber: mlcForm.mlcNumber || undefined, incidentType: mlcForm.incidentType || undefined, policeStation: mlcForm.policeStation || undefined,
              firNumber: mlcForm.firNumber || undefined, informedOfficer: mlcForm.informedOfficer || undefined, informed: mlcForm.informed,
              injuryDescription: mlcForm.injuryDescription || undefined, samplesCollected: mlcForm.samplesCollected, handedOverTo: mlcForm.handedOverTo || undefined,
              courtRequisition: mlcForm.courtRequisition, notes: mlcForm.notes || undefined,
            }, 'MLC record created')}>Create MLC record</Button>
          </Can>
        </Stack>
      ) : null}
    </ContentPanel>
  );
}
