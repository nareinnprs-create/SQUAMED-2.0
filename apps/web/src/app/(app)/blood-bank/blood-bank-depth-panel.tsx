'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow, Textarea } from '@squamed/ui';
import { Can } from '@/components/can';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface Patient { id: string; firstName: string | null; lastName: string | null; mrn: string | null; }
interface Donor { id: string; fullName: string; bloodGroup: string; status: string; }
interface Unit { id: string; unitNumber: string; bloodGroup: string; component: string; status: string; screeningStatus: string; }
interface Camp { id: string; campCode: string; name: string; location: string | null; campDate: string | null; status: string; targetUnits: number | null; collectedUnits: number; }
interface Screening { id: string; screeningDate: string | null; hemoglobin: number | null; weightKg: number | null; eligible: boolean; deferralReason: string | null; }
interface Separation { id: string; parentUnitId: string; separatedAt: string | null; method: string | null; prbcUnitId: string | null; ffpUnitId: string | null; plateletUnitId: string | null; cryoUnitId: string | null; }
interface Antibody { id: string; patientId: string; screenDate: string | null; result: string; antibodyIdentified: string | null; autocontrol: string | null; }
interface Reaction { id: string; patientId: string; reactionType: string; severity: string; transfusionRecordId: string; }
interface Hemo { id: string; reactionId: string; patientId: string; reportDate: string | null; imputability: string | null; severityGrade: string | null; outcome: string | null; status: string; reportedToAuthority: boolean; }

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

export function BloodBankDepthPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<'camp' | 'screen' | 'separate' | 'antibody' | 'hemo'>('camp');
  const [patient, setPatient] = useState<Patient | null>(null);
  const [donors, setDonors] = useState<Donor[]>([]);
  const [units, setUnits] = useState<Unit[]>([]);
  const [camps, setCamps] = useState<Camp[]>([]);
  const [separations, setSeparations] = useState<Separation[]>([]);
  const [antibodies, setAntibodies] = useState<Antibody[]>([]);
  const [hemos, setHemos] = useState<Hemo[]>([]);
  const [reactions, setReactions] = useState<Reaction[]>([]);
  const [screenings, setScreenings] = useState<Screening[]>([]);
  const [donorId, setDonorId] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [campForm, setCampForm] = useState({ campCode: '', name: '', location: '', campDate: '', startTime: '', endTime: '', organizer: '', contactPerson: '', contactPhone: '', targetUnits: '', notes: '' });
  const [screenForm, setScreenForm] = useState({ hemoglobin: '', weightKg: '', bpSystolic: '', bpDiastolic: '', pulse: '', temperatureC: '', questionnaireClear: true, eligible: true, deferralReason: '', notes: '' });
  const [sepForm, setSepForm] = useState({ parentUnitId: '', method: '', notes: '' });
  const [abForm, setAbForm] = useState({ screenDate: '', result: 'negative', antibodyIdentified: '', autocontrol: '', notes: '' });
  const [hemoForm, setHemoForm] = useState({ reactionId: '', reporterName: '', imputability: 'possible', severityGrade: '', outcome: '', investigationSummary: '', bloodBankComment: '', reportedToAuthority: false, authorityRef: '' });

  const load = useCallback(async () => {
    try {
      const [d, u, c, s, a, h, t] = await Promise.all([
        apiFetch<Donor[]>('/blood-bank/donors').catch(() => [] as Donor[]),
        apiFetch<Unit[]>('/blood-bank/units').catch(() => [] as Unit[]),
        apiFetch<Camp[]>('/blood-bank/donor-camps').catch(() => [] as Camp[]),
        apiFetch<Separation[]>('/blood-bank/component-separation').catch(() => [] as Separation[]),
        apiFetch<Antibody[]>('/blood-bank/antibody-screens').catch(() => [] as Antibody[]),
        apiFetch<Hemo[]>('/blood-bank/hemovigilance').catch(() => [] as Hemo[]),
        apiFetch<Array<{ id: string }>>('/blood-bank/transfusions').catch(() => [] as Array<{ id: string }>),
      ]);
      setDonors(asList<Donor>(d)); setUnits(asList<Unit>(u)); setCamps(asList<Camp>(c)); setSeparations(asList<Separation>(s)); setAntibodies(asList<Antibody>(a)); setHemos(asList<Hemo>(h));
      const transfusions = asList<{ id: string }>(t);
      const reactionLists = await Promise.all(transfusions.map((tr) => apiFetch<Reaction[]>(`/blood-bank/transfusions/${tr.id}/reactions`).catch(() => [] as Reaction[])));
      setReactions(reactionLists.flatMap((x) => asList<Reaction>(x)));
    } catch (err) { setError(err instanceof Error ? err.message : 'Failed to load blood bank depth data'); }
  }, [apiFetch]);

  useEffect(() => { void load(); }, [load]);

  async function loadScreenings(id: string) {
    if (!id) return setScreenings([]);
    try { setScreenings(asList<Screening>(await apiFetch<Screening[]>(`/blood-bank/donors/${id}/screenings`))); } catch { setScreenings([]); }
  }

  async function post(path: string, body: unknown, message: string) {
    setBusy(true); setError(null); setNotice(null);
    try { await apiFetch(path, { method: 'POST', body: JSON.stringify(body) }); setNotice(message); await load(); return true; }
    catch (e) { setError(e instanceof Error ? e.message : message); return false; }
    finally { setBusy(false); }
  }

  return (
    <ContentPanel>
      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Donor camps, screening, component separation, antibody screen & haemovigilance</h2>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', margin: '10px 0' }}>
        {(['camp', 'screen', 'separate', 'antibody', 'hemo'] as const).map((key) => (
          <Button key={key} size="sm" variant={tab === key ? 'primary' : 'outline'} onClick={() => setTab(key)}>
            {key === 'camp' ? 'Donor camps' : key === 'screen' ? 'Donor screening' : key === 'separate' ? 'Component separation' : key === 'antibody' ? 'Antibody screen' : 'Haemovigilance'}
          </Button>
        ))}
      </div>

      {tab === 'camp' ? (
        <Stack gap={12}>
          <Table>
            <TableHeader><TableRow><TableHead>Code</TableHead><TableHead>Name / location</TableHead><TableHead>Date</TableHead><TableHead>Units (collected / target)</TableHead><TableHead>Status</TableHead><TableHead /></TableRow></TableHeader>
            <TableBody>
              {camps.length === 0 ? <TableRow><TableCell colSpan={6}>No donor camps.</TableCell></TableRow> : null}
              {camps.map((c) => (
                <TableRow key={c.id}>
                  <TableCell>{c.campCode}</TableCell><TableCell>{c.name}{c.location ? ` — ${c.location}` : ''}</TableCell><TableCell>{c.campDate ?? '-'}</TableCell>
                  <TableCell>{c.collectedUnits} / {c.targetUnits ?? '-'}</TableCell><TableCell><Badge variant={c.status === 'completed' ? 'success' : 'information'}>{c.status}</Badge></TableCell>
                  <TableCell>
                    <Can anyOf="bloodbank:write:bloodbank">
                      {c.status !== 'completed' ? (
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => void apiFetch(`/blood-bank/donor-camps/${c.id}/status`, { method: 'PATCH', body: JSON.stringify({ status: 'completed' }) }).then(() => load()).catch((e) => setError(e instanceof Error ? e.message : 'Failed to update camp'))}>Complete</Button>
                      ) : null}
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="bloodbank:write:bloodbank">
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="Camp code" value={campForm.campCode} onChange={(e) => setCampForm({ ...campForm, campCode: e.target.value })} />
              <Input label="Name" value={campForm.name} onChange={(e) => setCampForm({ ...campForm, name: e.target.value })} />
              <Input label="Location" value={campForm.location} onChange={(e) => setCampForm({ ...campForm, location: e.target.value })} />
              <Input label="Camp date" type="date" value={campForm.campDate} onChange={(e) => setCampForm({ ...campForm, campDate: e.target.value })} />
              <Input label="Organizer" value={campForm.organizer} onChange={(e) => setCampForm({ ...campForm, organizer: e.target.value })} />
              <Input label="Contact person" value={campForm.contactPerson} onChange={(e) => setCampForm({ ...campForm, contactPerson: e.target.value })} />
              <Input label="Contact phone" value={campForm.contactPhone} onChange={(e) => setCampForm({ ...campForm, contactPhone: e.target.value })} />
              <Input label="Target units" type="number" value={campForm.targetUnits} onChange={(e) => setCampForm({ ...campForm, targetUnits: e.target.value })} />
            </div>
            <Button loading={busy} onClick={() => void post('/blood-bank/donor-camps', { ...campForm, targetUnits: num(campForm.targetUnits), location: campForm.location || undefined, campDate: campForm.campDate || undefined }, 'Donor camp created')}>Create donor camp</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'screen' ? (
        <Stack gap={12}>
          <Select label="Donor" value={donorId} onChange={(e) => { setDonorId(e.target.value); void loadScreenings(e.target.value); }}>
            <option value="">Select donor</option>
            {donors.map((d) => <option key={d.id} value={d.id}>{d.fullName} — {d.bloodGroup} — {d.status}</option>)}
          </Select>
          <Table>
            <TableHeader><TableRow><TableHead>Date</TableHead><TableHead>Hb</TableHead><TableHead>Weight</TableHead><TableHead>Eligible</TableHead><TableHead>Deferral reason</TableHead></TableRow></TableHeader>
            <TableBody>
              {screenings.length === 0 ? <TableRow><TableCell colSpan={5}>No screening records for this donor.</TableCell></TableRow> : null}
              {screenings.map((s) => (
                <TableRow key={s.id}>
                  <TableCell>{s.screeningDate ?? '-'}</TableCell><TableCell>{s.hemoglobin ?? '-'}</TableCell><TableCell>{s.weightKg != null ? `${s.weightKg} kg` : '-'}</TableCell>
                  <TableCell><Badge variant={s.eligible ? 'success' : 'critical'}>{s.eligible ? 'eligible' : 'deferred'}</Badge></TableCell>
                  <TableCell>{s.deferralReason ?? '-'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="bloodbank:write:bloodbank">
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="Hemoglobin" type="number" value={screenForm.hemoglobin} onChange={(e) => setScreenForm({ ...screenForm, hemoglobin: e.target.value })} />
              <Input label="Weight (kg)" type="number" value={screenForm.weightKg} onChange={(e) => setScreenForm({ ...screenForm, weightKg: e.target.value })} />
              <Input label="BP systolic" type="number" value={screenForm.bpSystolic} onChange={(e) => setScreenForm({ ...screenForm, bpSystolic: e.target.value })} />
              <Input label="BP diastolic" type="number" value={screenForm.bpDiastolic} onChange={(e) => setScreenForm({ ...screenForm, bpDiastolic: e.target.value })} />
              <Input label="Pulse" type="number" value={screenForm.pulse} onChange={(e) => setScreenForm({ ...screenForm, pulse: e.target.value })} />
              <Input label="Temperature (°C)" type="number" value={screenForm.temperatureC} onChange={(e) => setScreenForm({ ...screenForm, temperatureC: e.target.value })} />
            </div>
            <div style={{ display: 'flex', gap: 14, flexWrap: 'wrap' }}>
              <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                <input type="checkbox" checked={screenForm.questionnaireClear} onChange={(e) => setScreenForm({ ...screenForm, questionnaireClear: e.target.checked })} /> Questionnaire clear
              </label>
              <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                <input type="checkbox" checked={screenForm.eligible} onChange={(e) => setScreenForm({ ...screenForm, eligible: e.target.checked })} /> Eligible
              </label>
            </div>
            <Input label="Deferral reason (if not eligible)" value={screenForm.deferralReason} onChange={(e) => setScreenForm({ ...screenForm, deferralReason: e.target.value })} />
            <Button loading={busy} disabled={!donorId} onClick={() => void post(`/blood-bank/donors/${donorId}/screenings`, {
              hemoglobin: num(screenForm.hemoglobin), weightKg: num(screenForm.weightKg), bpSystolic: num(screenForm.bpSystolic), bpDiastolic: num(screenForm.bpDiastolic),
              pulse: num(screenForm.pulse), temperatureC: num(screenForm.temperatureC), questionnaireClear: screenForm.questionnaireClear, eligible: screenForm.eligible, deferralReason: screenForm.deferralReason || undefined,
            }, 'Donor screening recorded').then(async (ok) => { if (ok) await loadScreenings(donorId); })}>Record screening</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'separate' ? (
        <Stack gap={12}>
          <Table>
            <TableHeader><TableRow><TableHead>Parent unit</TableHead><TableHead>Separated</TableHead><TableHead>Method</TableHead><TableHead>PRBC</TableHead><TableHead>FFP</TableHead><TableHead>Platelets</TableHead><TableHead>Cryo</TableHead></TableRow></TableHeader>
            <TableBody>
              {separations.length === 0 ? <TableRow><TableCell colSpan={7}>No component separations.</TableCell></TableRow> : null}
              {separations.map((s) => (
                <TableRow key={s.id}>
                  <TableCell>{units.find((u) => u.id === s.parentUnitId)?.unitNumber ?? s.parentUnitId.slice(0, 8)}</TableCell>
                  <TableCell>{s.separatedAt ? new Date(s.separatedAt).toLocaleString() : '-'}</TableCell><TableCell>{s.method ?? '-'}</TableCell>
                  <TableCell>{s.prbcUnitId ? s.prbcUnitId.slice(0, 8) : '-'}</TableCell><TableCell>{s.ffpUnitId ? s.ffpUnitId.slice(0, 8) : '-'}</TableCell>
                  <TableCell>{s.plateletUnitId ? s.plateletUnitId.slice(0, 8) : '-'}</TableCell><TableCell>{s.cryoUnitId ? s.cryoUnitId.slice(0, 8) : '-'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="bloodbank:write:bloodbank">
            <Select label="Whole blood unit (available, screened)" value={sepForm.parentUnitId} onChange={(e) => setSepForm({ ...sepForm, parentUnitId: e.target.value })}>
              <option value="">Select unit</option>
              {units.filter((u) => u.component === 'whole_blood' && u.status === 'available' && u.screeningStatus === 'CLEARED').map((u) => (
                <option key={u.id} value={u.id}>{u.unitNumber} — {u.bloodGroup}</option>
              ))}
            </Select>
            <Input label="Method" value={sepForm.method} onChange={(e) => setSepForm({ ...sepForm, method: e.target.value })} />
            <Textarea label="Notes" value={sepForm.notes} onChange={(e) => setSepForm({ ...sepForm, notes: e.target.value })} />
            <Button loading={busy} disabled={!sepForm.parentUnitId} onClick={() => void post('/blood-bank/component-separation', { parentUnitId: sepForm.parentUnitId, method: sepForm.method || undefined, notes: sepForm.notes || undefined }, 'Components separated')}>Separate components</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'antibody' ? (
        <Stack gap={12}>
          <Table>
            <TableHeader><TableRow><TableHead>Date</TableHead><TableHead>Patient</TableHead><TableHead>Result</TableHead><TableHead>Antibody</TableHead><TableHead>Autocontrol</TableHead></TableRow></TableHeader>
            <TableBody>
              {antibodies.length === 0 ? <TableRow><TableCell colSpan={5}>No antibody screens.</TableCell></TableRow> : null}
              {antibodies.map((a) => (
                <TableRow key={a.id}>
                  <TableCell>{a.screenDate ?? '-'}</TableCell><TableCell>{a.patientId.slice(0, 8)}</TableCell>
                  <TableCell><Badge variant={a.result === 'negative' ? 'success' : 'warning'}>{a.result}</Badge></TableCell>
                  <TableCell>{a.antibodyIdentified ?? '-'}</TableCell><TableCell>{a.autocontrol ?? '-'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="bloodbank:write:bloodbank">
            <PatientSearch apiFetch={apiFetch} selected={patient} onSelect={setPatient} />
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="Screen date" type="date" value={abForm.screenDate} onChange={(e) => setAbForm({ ...abForm, screenDate: e.target.value })} />
              <Select label="Result" value={abForm.result} onChange={(e) => setAbForm({ ...abForm, result: e.target.value })}>
                <option value="negative">Negative</option><option value="positive">Positive</option><option value="equivocal">Equivocal</option>
              </Select>
              <Input label="Antibody identified" value={abForm.antibodyIdentified} onChange={(e) => setAbForm({ ...abForm, antibodyIdentified: e.target.value })} />
              <Input label="Autocontrol" value={abForm.autocontrol} onChange={(e) => setAbForm({ ...abForm, autocontrol: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!patient} onClick={() => void post('/blood-bank/antibody-screens', {
              patientId: patient?.id, screenDate: abForm.screenDate || undefined, result: abForm.result,
              antibodyIdentified: abForm.antibodyIdentified || undefined, autocontrol: abForm.autocontrol || undefined, notes: abForm.notes || undefined,
            }, 'Antibody screen recorded')}>Record antibody screen</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'hemo' ? (
        <Stack gap={12}>
          <Table>
            <TableHeader><TableRow><TableHead>Report date</TableHead><TableHead>Patient</TableHead><TableHead>Imputability</TableHead><TableHead>Severity</TableHead><TableHead>Outcome</TableHead><TableHead>Authority</TableHead><TableHead>Status</TableHead><TableHead /></TableRow></TableHeader>
            <TableBody>
              {hemos.length === 0 ? <TableRow><TableCell colSpan={8}>No haemovigilance reports.</TableCell></TableRow> : null}
              {hemos.map((h) => (
                <TableRow key={h.id}>
                  <TableCell>{h.reportDate ?? '-'}</TableCell><TableCell>{h.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{h.imputability ?? '-'}</TableCell><TableCell>{h.severityGrade ?? '-'}</TableCell><TableCell>{h.outcome ?? '-'}</TableCell>
                  <TableCell>{h.reportedToAuthority ? 'reported' : '-'}</TableCell><TableCell><Badge variant={h.status === 'closed' ? 'success' : 'warning'}>{h.status}</Badge></TableCell>
                  <TableCell>
                    <Can anyOf="bloodbank:write:bloodbank">
                      {h.status !== 'closed' ? (
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => void apiFetch(`/blood-bank/hemovigilance/${h.id}/close`, { method: 'PATCH', body: JSON.stringify({}) }).then(() => load()).catch((e) => setError(e instanceof Error ? e.message : 'Failed to close report'))}>Close</Button>
                      ) : null}
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="bloodbank:write:bloodbank">
            <Select label="Transfusion reaction" value={hemoForm.reactionId} onChange={(e) => setHemoForm({ ...hemoForm, reactionId: e.target.value })}>
              <option value="">Select reaction</option>
              {reactions.map((r) => <option key={r.id} value={r.id}>{r.patientId.slice(0, 8)} — {r.reactionType} — {r.severity}</option>)}
            </Select>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="Reporter name" value={hemoForm.reporterName} onChange={(e) => setHemoForm({ ...hemoForm, reporterName: e.target.value })} />
              <Select label="Imputability" value={hemoForm.imputability} onChange={(e) => setHemoForm({ ...hemoForm, imputability: e.target.value })}>
                <option value="certain">Certain</option><option value="probable">Probable</option><option value="possible">Possible</option><option value="unlikely">Unlikely</option>
              </Select>
              <Input label="Severity grade" value={hemoForm.severityGrade} onChange={(e) => setHemoForm({ ...hemoForm, severityGrade: e.target.value })} />
              <Input label="Outcome" value={hemoForm.outcome} onChange={(e) => setHemoForm({ ...hemoForm, outcome: e.target.value })} />
              <Input label="Authority ref" value={hemoForm.authorityRef} onChange={(e) => setHemoForm({ ...hemoForm, authorityRef: e.target.value })} />
            </div>
            <Textarea label="Investigation summary" value={hemoForm.investigationSummary} onChange={(e) => setHemoForm({ ...hemoForm, investigationSummary: e.target.value })} />
            <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
              <input type="checkbox" checked={hemoForm.reportedToAuthority} onChange={(e) => setHemoForm({ ...hemoForm, reportedToAuthority: e.target.checked })} /> Reported to authority
            </label>
            <Button loading={busy} disabled={!hemoForm.reactionId} onClick={() => void post('/blood-bank/hemovigilance', {
              reactionId: hemoForm.reactionId, reporterName: hemoForm.reporterName || undefined, imputability: hemoForm.imputability || undefined,
              severityGrade: hemoForm.severityGrade || undefined, outcome: hemoForm.outcome || undefined, investigationSummary: hemoForm.investigationSummary || undefined,
              bloodBankComment: hemoForm.bloodBankComment || undefined, reportedToAuthority: hemoForm.reportedToAuthority, authorityRef: hemoForm.authorityRef || undefined,
            }, 'Haemovigilance report created')}>Create haemovigilance report</Button>
          </Can>
        </Stack>
      ) : null}
    </ContentPanel>
  );
}
