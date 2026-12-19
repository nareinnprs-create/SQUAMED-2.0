'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow, Textarea } from '@squamed/ui';
import { Can } from '@/components/can';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface Patient { id: string; firstName: string | null; lastName: string | null; mrn: string | null; }
interface Order { id: string; patientId: string; regimenName: string; status: string; }
interface Board { id: string; patientId: string; boardDate: string | null; decision: string | null; recommendation: string | null; status: string; }
interface Safety { id: string; orderId: string; checkedAt: string | null; heightWeightVerified: boolean; bsaVerified: boolean; drugDoseVerified: boolean; protocolVerified: boolean; allergyCheck: boolean; consentVerified: boolean; extravasationKitReady: boolean; }
interface Extrav { id: string; patientId: string; drugName: string; site: string | null; occurredAt: string | null; grade: string | null; antidoteGiven: string | null; outcome: string | null; }
interface Protocol { id: string; code: string; name: string; cancerType: string | null; drugs: string | null; cycleDays: number | null; active: boolean; }
interface Staging { id: string; patientId: string; assessedOn: string | null; stagingSystem: string | null; tnmT: string | null; tnmN: string | null; tnmM: string | null; overallStage: string | null; grade: string | null; }
interface Trial { id: string; patientId: string; trialCode: string; trialName: string | null; phase: string | null; status: string; }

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

export function OncologyDepthPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<'board' | 'safety' | 'extrav' | 'protocol' | 'staging' | 'trial'>('board');
  const [patient, setPatient] = useState<Patient | null>(null);
  const [orders, setOrders] = useState<Order[]>([]);
  const [boardList, setBoardList] = useState<Board[]>([]);
  const [safetyList, setSafetyList] = useState<Safety[]>([]);
  const [extravList, setExtravList] = useState<Extrav[]>([]);
  const [protocolList, setProtocolList] = useState<Protocol[]>([]);
  const [stagingList, setStagingList] = useState<Staging[]>([]);
  const [trialList, setTrialList] = useState<Trial[]>([]);
  const [orderId, setOrderId] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [boardForm, setBoardForm] = useState({ boardDate: '', presentation: '', stagingSummary: '', recommendation: '', attendees: '', notes: '' });
  const [safetyForm, setSafetyForm] = useState({ heightWeightVerified: false, bsaVerified: false, drugDoseVerified: false, protocolVerified: false, allergyCheck: false, consentVerified: false, extravasationKitReady: false, notes: '' });
  const [extravForm, setExtravForm] = useState({ drugName: '', site: '', grade: '1', symptoms: '', antidoteGiven: '', actionsTaken: '', outcome: '', notes: '' });
  const [protocolForm, setProtocolForm] = useState({ code: '', name: '', cancerType: '', drugs: '', cycleDays: '', notes: '' });
  const [stagingForm, setStagingForm] = useState({ assessedOn: '', stagingSystem: 'TNM', tnmT: '', tnmN: '', tnmM: '', overallStage: '', grade: '', notes: '' });
  const [trialForm, setTrialForm] = useState({ trialCode: '', trialName: '', phase: '', status: 'screening', eligibilityNotes: '' });

  const load = useCallback(async () => {
    try {
      const [o, b, e, p, s, t] = await Promise.all([
        apiFetch<Order[]>('/oncology/orders').catch(() => [] as Order[]),
        apiFetch<Board[]>('/oncology/tumour-board').catch(() => [] as Board[]),
        apiFetch<Extrav[]>('/oncology/extravasations').catch(() => [] as Extrav[]),
        apiFetch<Protocol[]>('/oncology/protocols').catch(() => [] as Protocol[]),
        apiFetch<Staging[]>('/oncology/staging-assessments').catch(() => [] as Staging[]),
        apiFetch<Trial[]>('/oncology/clinical-trials').catch(() => [] as Trial[]),
      ]);
      setOrders(asList<Order>(o)); setBoardList(asList<Board>(b)); setExtravList(asList<Extrav>(e)); setProtocolList(asList<Protocol>(p)); setStagingList(asList<Staging>(s)); setTrialList(asList<Trial>(t));
    } catch (err) { setError(err instanceof Error ? err.message : 'Failed to load oncology depth data'); }
  }, [apiFetch]);

  useEffect(() => { void load(); }, [load]);

  async function loadSafety(id: string) {
    if (!id) return setSafetyList([]);
    try { setSafetyList(asList<Safety>(await apiFetch<Safety[]>(`/oncology/orders/${id}/safety-checks`))); } catch { setSafetyList([]); }
  }

  async function post(path: string, body: unknown, message: string) {
    setBusy(true); setError(null); setNotice(null);
    try { await apiFetch(path, { method: 'POST', body: JSON.stringify(body) }); setNotice(message); await load(); return true; }
    catch (e) { setError(e instanceof Error ? e.message : message); return false; }
    finally { setBusy(false); }
  }

  return (
    <ContentPanel>
      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Tumour board, chemo safety, extravasation, protocols, staging trends & trials</h2>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', margin: '10px 0' }}>
        {(['board', 'safety', 'extrav', 'protocol', 'staging', 'trial'] as const).map((key) => (
          <Button key={key} size="sm" variant={tab === key ? 'primary' : 'outline'} onClick={() => setTab(key)}>
            {key === 'board' ? 'Tumour board' : key === 'safety' ? 'Chemo safety' : key === 'extrav' ? 'Extravasation' : key === 'protocol' ? 'Protocol templates' : key === 'staging' ? 'Staging trends' : 'Clinical trials'}
          </Button>
        ))}
      </div>

      {tab === 'board' ? (
        <Stack gap={12}>
          <Table>
            <TableHeader><TableRow><TableHead>Date</TableHead><TableHead>Patient</TableHead><TableHead>Recommendation</TableHead><TableHead>Decision</TableHead><TableHead>Status</TableHead></TableRow></TableHeader>
            <TableBody>
              {boardList.length === 0 ? <TableRow><TableCell colSpan={5}>No tumour board cases.</TableCell></TableRow> : null}
              {boardList.map((b) => (
                <TableRow key={b.id}>
                  <TableCell>{b.boardDate ?? '-'}</TableCell><TableCell>{b.patientId.slice(0, 8)}</TableCell><TableCell>{b.recommendation ?? '-'}</TableCell>
                  <TableCell>{b.decision ?? '-'}</TableCell><TableCell><Badge variant="information">{b.status}</Badge></TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="oncology:write:oncology">
            <PatientSearch apiFetch={apiFetch} selected={patient} onSelect={setPatient} />
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2, 1fr)', gap: 10 }}>
              <Input label="Board date" type="date" value={boardForm.boardDate} onChange={(e) => setBoardForm({ ...boardForm, boardDate: e.target.value })} />
              <Input label="Attendees" value={boardForm.attendees} onChange={(e) => setBoardForm({ ...boardForm, attendees: e.target.value })} />
            </div>
            <Textarea label="Presentation" value={boardForm.presentation} onChange={(e) => setBoardForm({ ...boardForm, presentation: e.target.value })} />
            <Textarea label="Staging summary" value={boardForm.stagingSummary} onChange={(e) => setBoardForm({ ...boardForm, stagingSummary: e.target.value })} />
            <Textarea label="Recommendation" value={boardForm.recommendation} onChange={(e) => setBoardForm({ ...boardForm, recommendation: e.target.value })} />
            <Button loading={busy} disabled={!patient} onClick={() => void post('/oncology/tumour-board', {
              patientId: patient?.id, boardDate: boardForm.boardDate || undefined, presentation: boardForm.presentation || undefined,
              stagingSummary: boardForm.stagingSummary || undefined, recommendation: boardForm.recommendation || undefined, attendees: boardForm.attendees || undefined, notes: boardForm.notes || undefined,
            }, 'Tumour board case created')}>Add tumour board case</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'safety' ? (
        <Stack gap={12}>
          <Select label="Chemotherapy order" value={orderId} onChange={(e) => { setOrderId(e.target.value); void loadSafety(e.target.value); }}>
            <option value="">Select order</option>
            {orders.map((o) => <option key={o.id} value={o.id}>{o.patientId.slice(0, 8)} — {o.regimenName} — {o.status}</option>)}
          </Select>
          <Table>
            <TableHeader><TableRow><TableHead>Checked</TableHead><TableHead>Height/weight</TableHead><TableHead>BSA</TableHead><TableHead>Drug dose</TableHead><TableHead>Protocol</TableHead><TableHead>Allergy</TableHead><TableHead>Consent</TableHead><TableHead>Extrav kit</TableHead></TableRow></TableHeader>
            <TableBody>
              {safetyList.length === 0 ? <TableRow><TableCell colSpan={8}>No safety checks recorded.</TableCell></TableRow> : null}
              {safetyList.map((s) => (
                <TableRow key={s.id}>
                  <TableCell>{s.checkedAt ? new Date(s.checkedAt).toLocaleString() : '-'}</TableCell>
                  {[s.heightWeightVerified, s.bsaVerified, s.drugDoseVerified, s.protocolVerified, s.allergyCheck, s.consentVerified, s.extravasationKitReady].map((v, i) => (
                    <TableCell key={i}><Badge variant={v ? 'success' : 'warning'}>{v ? 'yes' : 'no'}</Badge></TableCell>
                  ))}
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="oncology:write:oncology">
            <div style={{ display: 'flex', gap: 14, flexWrap: 'wrap' }}>
              {([
                ['heightWeightVerified', 'Height/weight verified'], ['bsaVerified', 'BSA verified'], ['drugDoseVerified', 'Drug dose verified'],
                ['protocolVerified', 'Protocol verified'], ['allergyCheck', 'Allergy check'], ['consentVerified', 'Consent verified'], ['extravasationKitReady', 'Extravasation kit ready'],
              ] as const).map(([key, label]) => (
                <label key={key} style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                  <input type="checkbox" checked={safetyForm[key]} onChange={(e) => setSafetyForm({ ...safetyForm, [key]: e.target.checked })} /> {label}
                </label>
              ))}
            </div>
            <Button loading={busy} disabled={!orderId} onClick={() => void post(`/oncology/orders/${orderId}/safety-check`, safetyForm, 'Chemo safety check saved')}>Record safety check</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'extrav' ? (
        <Stack gap={12}>
          <Table>
            <TableHeader><TableRow><TableHead>Occurred</TableHead><TableHead>Patient</TableHead><TableHead>Drug / site</TableHead><TableHead>Grade</TableHead><TableHead>Antidote</TableHead><TableHead>Outcome</TableHead></TableRow></TableHeader>
            <TableBody>
              {extravList.length === 0 ? <TableRow><TableCell colSpan={6}>No extravasation records.</TableCell></TableRow> : null}
              {extravList.map((x) => (
                <TableRow key={x.id}>
                  <TableCell>{x.occurredAt ? new Date(x.occurredAt).toLocaleString() : '-'}</TableCell><TableCell>{x.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{x.drugName} — {x.site ?? '-'}</TableCell><TableCell><Badge variant={x.grade === '3' || x.grade === '4' ? 'critical' : 'warning'}>{x.grade ?? '-'}</Badge></TableCell>
                  <TableCell>{x.antidoteGiven ?? '-'}</TableCell><TableCell>{x.outcome ?? '-'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="oncology:write:oncology">
            <PatientSearch apiFetch={apiFetch} selected={patient} onSelect={setPatient} />
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="Drug name" value={extravForm.drugName} onChange={(e) => setExtravForm({ ...extravForm, drugName: e.target.value })} />
              <Input label="Site" value={extravForm.site} onChange={(e) => setExtravForm({ ...extravForm, site: e.target.value })} />
              <Select label="Grade" value={extravForm.grade} onChange={(e) => setExtravForm({ ...extravForm, grade: e.target.value })}>
                <option value="1">1</option><option value="2">2</option><option value="3">3</option><option value="4">4</option>
              </Select>
              <Input label="Antidote given" value={extravForm.antidoteGiven} onChange={(e) => setExtravForm({ ...extravForm, antidoteGiven: e.target.value })} />
              <Input label="Outcome" value={extravForm.outcome} onChange={(e) => setExtravForm({ ...extravForm, outcome: e.target.value })} />
            </div>
            <Textarea label="Symptoms" value={extravForm.symptoms} onChange={(e) => setExtravForm({ ...extravForm, symptoms: e.target.value })} />
            <Textarea label="Actions taken" value={extravForm.actionsTaken} onChange={(e) => setExtravForm({ ...extravForm, actionsTaken: e.target.value })} />
            <Button loading={busy} disabled={!patient} onClick={() => void post('/oncology/extravasations', {
              patientId: patient?.id, drugName: extravForm.drugName, site: extravForm.site || undefined, grade: extravForm.grade,
              symptoms: extravForm.symptoms || undefined, antidoteGiven: extravForm.antidoteGiven || undefined, actionsTaken: extravForm.actionsTaken || undefined, outcome: extravForm.outcome || undefined,
            }, 'Extravasation record saved')}>Record extravasation</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'protocol' ? (
        <Stack gap={12}>
          <Table>
            <TableHeader><TableRow><TableHead>Code</TableHead><TableHead>Name</TableHead><TableHead>Cancer type</TableHead><TableHead>Drugs</TableHead><TableHead>Cycle days</TableHead><TableHead>Active</TableHead></TableRow></TableHeader>
            <TableBody>
              {protocolList.length === 0 ? <TableRow><TableCell colSpan={6}>No protocol templates.</TableCell></TableRow> : null}
              {protocolList.map((p) => (
                <TableRow key={p.id}>
                  <TableCell>{p.code}</TableCell><TableCell>{p.name}</TableCell><TableCell>{p.cancerType ?? '-'}</TableCell>
                  <TableCell>{p.drugs ?? '-'}</TableCell><TableCell>{p.cycleDays ?? '-'}</TableCell><TableCell><Badge variant={p.active ? 'success' : 'neutral'}>{p.active ? 'active' : 'inactive'}</Badge></TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="oncology:write:oncology">
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="Code" value={protocolForm.code} onChange={(e) => setProtocolForm({ ...protocolForm, code: e.target.value })} />
              <Input label="Name" value={protocolForm.name} onChange={(e) => setProtocolForm({ ...protocolForm, name: e.target.value })} />
              <Input label="Cancer type" value={protocolForm.cancerType} onChange={(e) => setProtocolForm({ ...protocolForm, cancerType: e.target.value })} />
              <Input label="Cycle days" type="number" value={protocolForm.cycleDays} onChange={(e) => setProtocolForm({ ...protocolForm, cycleDays: e.target.value })} />
            </div>
            <Textarea label="Drugs" value={protocolForm.drugs} onChange={(e) => setProtocolForm({ ...protocolForm, drugs: e.target.value })} />
            <Button loading={busy} onClick={() => void post('/oncology/protocols', { ...protocolForm, cycleDays: num(protocolForm.cycleDays), drugs: protocolForm.drugs || undefined }, 'Protocol template saved')}>Save protocol template</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'staging' ? (
        <Stack gap={12}>
          <Table>
            <TableHeader><TableRow><TableHead>Date</TableHead><TableHead>Patient</TableHead><TableHead>System</TableHead><TableHead>TNM</TableHead><TableHead>Stage</TableHead><TableHead>Grade</TableHead></TableRow></TableHeader>
            <TableBody>
              {stagingList.length === 0 ? <TableRow><TableCell colSpan={6}>No staging assessments.</TableCell></TableRow> : null}
              {stagingList.map((s) => (
                <TableRow key={s.id}>
                  <TableCell>{s.assessedOn ?? '-'}</TableCell><TableCell>{s.patientId.slice(0, 8)}</TableCell><TableCell>{s.stagingSystem ?? '-'}</TableCell>
                  <TableCell>{[s.tnmT, s.tnmN, s.tnmM].filter(Boolean).join(' ') || '-'}</TableCell><TableCell>{s.overallStage ?? '-'}</TableCell><TableCell>{s.grade ?? '-'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="oncology:write:oncology">
            <PatientSearch apiFetch={apiFetch} selected={patient} onSelect={setPatient} />
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 10 }}>
              <Input label="Assessed on" type="date" value={stagingForm.assessedOn} onChange={(e) => setStagingForm({ ...stagingForm, assessedOn: e.target.value })} />
              <Input label="Staging system" value={stagingForm.stagingSystem} onChange={(e) => setStagingForm({ ...stagingForm, stagingSystem: e.target.value })} />
              <Input label="T" value={stagingForm.tnmT} onChange={(e) => setStagingForm({ ...stagingForm, tnmT: e.target.value })} />
              <Input label="N" value={stagingForm.tnmN} onChange={(e) => setStagingForm({ ...stagingForm, tnmN: e.target.value })} />
              <Input label="M" value={stagingForm.tnmM} onChange={(e) => setStagingForm({ ...stagingForm, tnmM: e.target.value })} />
              <Input label="Overall stage" value={stagingForm.overallStage} onChange={(e) => setStagingForm({ ...stagingForm, overallStage: e.target.value })} />
              <Input label="Grade" value={stagingForm.grade} onChange={(e) => setStagingForm({ ...stagingForm, grade: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!patient} onClick={() => void post('/oncology/staging-assessments', {
              patientId: patient?.id, assessedOn: stagingForm.assessedOn || undefined, stagingSystem: stagingForm.stagingSystem || undefined,
              tnmT: stagingForm.tnmT || undefined, tnmN: stagingForm.tnmN || undefined, tnmM: stagingForm.tnmM || undefined,
              overallStage: stagingForm.overallStage || undefined, grade: stagingForm.grade || undefined,
            }, 'Staging assessment saved')}>Add staging assessment</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'trial' ? (
        <Stack gap={12}>
          <Table>
            <TableHeader><TableRow><TableHead>Trial</TableHead><TableHead>Patient</TableHead><TableHead>Phase</TableHead><TableHead>Status</TableHead><TableHead>Eligibility</TableHead></TableRow></TableHeader>
            <TableBody>
              {trialList.length === 0 ? <TableRow><TableCell colSpan={5}>No clinical trial flags.</TableCell></TableRow> : null}
              {trialList.map((t) => (
                <TableRow key={t.id}>
                  <TableCell>{t.trialCode}{t.trialName ? ` — ${t.trialName}` : ''}</TableCell><TableCell>{t.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{t.phase ?? '-'}</TableCell><TableCell><Badge variant={t.status === 'enrolled' ? 'success' : t.status === 'ineligible' ? 'critical' : 'information'}>{t.status}</Badge></TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="oncology:write:oncology">
            <PatientSearch apiFetch={apiFetch} selected={patient} onSelect={setPatient} />
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="Trial code" value={trialForm.trialCode} onChange={(e) => setTrialForm({ ...trialForm, trialCode: e.target.value })} />
              <Input label="Trial name" value={trialForm.trialName} onChange={(e) => setTrialForm({ ...trialForm, trialName: e.target.value })} />
              <Input label="Phase" value={trialForm.phase} onChange={(e) => setTrialForm({ ...trialForm, phase: e.target.value })} />
              <Select label="Status" value={trialForm.status} onChange={(e) => setTrialForm({ ...trialForm, status: e.target.value })}>
                <option value="screening">Screening</option><option value="eligible">Eligible</option><option value="enrolled">Enrolled</option><option value="ineligible">Ineligible</option><option value="closed">Closed</option>
              </Select>
            </div>
            <Textarea label="Eligibility notes" value={trialForm.eligibilityNotes} onChange={(e) => setTrialForm({ ...trialForm, eligibilityNotes: e.target.value })} />
            <Button loading={busy} disabled={!patient} onClick={() => void post('/oncology/clinical-trials', { ...trialForm, patientId: patient?.id }, 'Clinical trial flag saved')}>Flag clinical trial</Button>
          </Can>
        </Stack>
      ) : null}
    </ContentPanel>
  );
}
