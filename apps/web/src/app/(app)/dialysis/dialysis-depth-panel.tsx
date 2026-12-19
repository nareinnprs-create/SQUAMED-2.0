'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow, Textarea } from '@squamed/ui';
import { Can } from '@/components/can';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface Session { id: string; patientId: string; machineNo: string | null; status: string; scheduledStartAt: string; }
interface Profile { id: string; patientId: string; accessType: string; status: string; }
interface Flowsheet { id: string; recordedAt: string | null; bloodFlowMlMin: number | null; dialysateFlowMlMin: number | null; arterialPressure: number | null; venousPressure: number | null; tmpMmhg: number | null; ufRemovedMl: number | null; conductivity: number | null; dialysateTempC: number | null; alarms: string | null; }
interface Reuse { id: string; dialyzerSerial: string; reuseNumber: number; reuseDate: string | null; disinfectant: string | null; residualTestResult: string | null; passed: boolean; patientId: string | null; }
interface Water { id: string; logDate: string | null; samplePoint: string; testType: string; resultValue: number | null; unit: string | null; limitValue: number | null; passed: boolean; actionTaken: string | null; }
interface Anemia { id: string; patientId: string; recordedDate: string | null; hemoglobin: number | null; hematocrit: number | null; ferritin: number | null; tsat: number | null; esaDose: string | null; ironDose: string | null; transfusionRequired: boolean; }
interface Access { id: string; patientId: string; accessType: string; site: string | null; insertionDate: string | null; status: string; lastCannulationDate: string | null; complications: string | null; }

const num = (v: string): number | undefined => (v.trim() === '' ? undefined : Number(v));
const asList = <T,>(v: unknown): T[] => (Array.isArray(v) ? (v as T[]) : []);

export function DialysisDepthPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<'flowsheet' | 'reuse' | 'water' | 'anemia' | 'access'>('flowsheet');
  const [sessions, setSessions] = useState<Session[]>([]);
  const [profiles, setProfiles] = useState<Profile[]>([]);
  const [reuseList, setReuseList] = useState<Reuse[]>([]);
  const [waterList, setWaterList] = useState<Water[]>([]);
  const [anemiaList, setAnemiaList] = useState<Anemia[]>([]);
  const [accessList, setAccessList] = useState<Access[]>([]);
  const [flowsheets, setFlowsheets] = useState<Flowsheet[]>([]);
  const [sessionId, setSessionId] = useState('');
  const [patientId, setPatientId] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [flowForm, setFlowForm] = useState({ bloodFlowMlMin: '', dialysateFlowMlMin: '', arterialPressure: '', venousPressure: '', tmpMmhg: '', ufRemovedMl: '', conductivity: '', dialysateTempC: '', alarms: '', notes: '' });
  const [reuseForm, setReuseForm] = useState({ sessionId: '', dialyzerSerial: '', reuseNumber: '1', reuseDate: '', disinfectant: '', residualTestResult: '', passed: true, notes: '' });
  const [waterForm, setWaterForm] = useState({ logDate: '', samplePoint: '', testType: '', resultValue: '', unit: '', limitValue: '', actionTaken: '', notes: '' });
  const [anemiaForm, setAnemiaForm] = useState({ recordedDate: '', hemoglobin: '', hematocrit: '', ferritin: '', tsat: '', esaDose: '', ironDose: '', transfusionRequired: false, notes: '' });
  const [accessForm, setAccessForm] = useState({ accessType: 'avf', site: '', insertionDate: '', status: 'active', lastCannulationDate: '', complications: '', notes: '' });

  const load = useCallback(async () => {
    try {
      const [s, p, r, w, a, v] = await Promise.all([
        apiFetch<Session[]>('/dialysis/sessions').catch(() => [] as Session[]),
        apiFetch<Profile[]>('/dialysis/patients').catch(() => [] as Profile[]),
        apiFetch<Reuse[]>('/dialysis/reuse').catch(() => [] as Reuse[]),
        apiFetch<Water[]>('/dialysis/water-quality').catch(() => [] as Water[]),
        apiFetch<Anemia[]>('/dialysis/anemia').catch(() => [] as Anemia[]),
        apiFetch<Access[]>('/dialysis/vascular-access').catch(() => [] as Access[]),
      ]);
      setSessions(asList<Session>(s)); setProfiles(asList<Profile>(p)); setReuseList(asList<Reuse>(r)); setWaterList(asList<Water>(w)); setAnemiaList(asList<Anemia>(a)); setAccessList(asList<Access>(v));
    } catch (e) { setError(e instanceof Error ? e.message : 'Failed to load dialysis depth data'); }
  }, [apiFetch]);

  useEffect(() => { void load(); }, [load]);

  async function loadFlowsheets(id: string) {
    if (!id) return setFlowsheets([]);
    try { setFlowsheets(asList<Flowsheet>(await apiFetch<Flowsheet[]>(`/dialysis/sessions/${id}/flowsheets`))); } catch { setFlowsheets([]); }
  }

  async function post(path: string, body: unknown, message: string) {
    setBusy(true); setError(null); setNotice(null);
    try { await apiFetch(path, { method: 'POST', body: JSON.stringify(body) }); setNotice(message); await load(); return true; }
    catch (e) { setError(e instanceof Error ? e.message : message); return false; }
    finally { setBusy(false); }
  }

  async function addFlowsheet() {
    if (!sessionId) return setError('Choose a session.');
    const ok = await post(`/dialysis/sessions/${sessionId}/flowsheets`, {
      bloodFlowMlMin: num(flowForm.bloodFlowMlMin), dialysateFlowMlMin: num(flowForm.dialysateFlowMlMin), arterialPressure: num(flowForm.arterialPressure),
      venousPressure: num(flowForm.venousPressure), tmpMmhg: num(flowForm.tmpMmhg), ufRemovedMl: num(flowForm.ufRemovedMl), conductivity: num(flowForm.conductivity),
      dialysateTempC: num(flowForm.dialysateTempC), alarms: flowForm.alarms || undefined, notes: flowForm.notes || undefined,
    }, 'Machine flowsheet recorded');
    if (ok) { setFlowForm({ bloodFlowMlMin: '', dialysateFlowMlMin: '', arterialPressure: '', venousPressure: '', tmpMmhg: '', ufRemovedMl: '', conductivity: '', dialysateTempC: '', alarms: '', notes: '' }); await loadFlowsheets(sessionId); }
  }

  return (
    <ContentPanel>
      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Machine flowsheets, reuse, water quality, anaemia & vascular access</h2>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', margin: '10px 0' }}>
        {(['flowsheet', 'reuse', 'water', 'anemia', 'access'] as const).map((key) => (
          <Button key={key} size="sm" variant={tab === key ? 'primary' : 'outline'} onClick={() => setTab(key)}>
            {key === 'flowsheet' ? 'Session flowsheet' : key === 'reuse' ? 'Dialyzer reuse' : key === 'water' ? 'Water quality' : key === 'anemia' ? 'Anaemia' : 'Vascular access'}
          </Button>
        ))}
      </div>

      {tab === 'flowsheet' ? (
        <Stack gap={12}>
          <Select label="Dialysis session" value={sessionId} onChange={(e) => { setSessionId(e.target.value); void loadFlowsheets(e.target.value); }}>
            <option value="">Select session</option>
            {sessions.map((s) => <option key={s.id} value={s.id}>{s.patientId.slice(0, 8)} — {s.machineNo ?? 'machine?'} — {s.status}</option>)}
          </Select>
          <Table>
            <TableHeader><TableRow><TableHead>Time</TableHead><TableHead>Qb / Qd</TableHead><TableHead>Art / Ven pressure</TableHead><TableHead>TMP</TableHead><TableHead>UF removed</TableHead><TableHead>Conductivity / temp</TableHead><TableHead>Alarms</TableHead></TableRow></TableHeader>
            <TableBody>
              {flowsheets.length === 0 ? <TableRow><TableCell colSpan={7}>No machine flowsheets recorded.</TableCell></TableRow> : null}
              {flowsheets.map((f) => (
                <TableRow key={f.id}>
                  <TableCell>{f.recordedAt ? new Date(f.recordedAt).toLocaleTimeString() : '-'}</TableCell>
                  <TableCell>{f.bloodFlowMlMin ?? '-'} / {f.dialysateFlowMlMin ?? '-'}</TableCell>
                  <TableCell>{f.arterialPressure ?? '-'} / {f.venousPressure ?? '-'}</TableCell>
                  <TableCell>{f.tmpMmhg ?? '-'}</TableCell>
                  <TableCell>{f.ufRemovedMl ?? '-'} ml</TableCell>
                  <TableCell>{f.conductivity ?? '-'} / {f.dialysateTempC ?? '-'}°C</TableCell>
                  <TableCell>{f.alarms ?? '-'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="dialysis:write:dialysis">
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="Blood flow (ml/min)" type="number" value={flowForm.bloodFlowMlMin} onChange={(e) => setFlowForm({ ...flowForm, bloodFlowMlMin: e.target.value })} />
              <Input label="Dialysate flow (ml/min)" type="number" value={flowForm.dialysateFlowMlMin} onChange={(e) => setFlowForm({ ...flowForm, dialysateFlowMlMin: e.target.value })} />
              <Input label="Arterial pressure" type="number" value={flowForm.arterialPressure} onChange={(e) => setFlowForm({ ...flowForm, arterialPressure: e.target.value })} />
              <Input label="Venous pressure" type="number" value={flowForm.venousPressure} onChange={(e) => setFlowForm({ ...flowForm, venousPressure: e.target.value })} />
              <Input label="TMP (mmHg)" type="number" value={flowForm.tmpMmhg} onChange={(e) => setFlowForm({ ...flowForm, tmpMmhg: e.target.value })} />
              <Input label="UF removed (ml)" type="number" value={flowForm.ufRemovedMl} onChange={(e) => setFlowForm({ ...flowForm, ufRemovedMl: e.target.value })} />
              <Input label="Conductivity" type="number" value={flowForm.conductivity} onChange={(e) => setFlowForm({ ...flowForm, conductivity: e.target.value })} />
              <Input label="Dialysate temp (°C)" type="number" value={flowForm.dialysateTempC} onChange={(e) => setFlowForm({ ...flowForm, dialysateTempC: e.target.value })} />
              <Input label="Alarms" value={flowForm.alarms} onChange={(e) => setFlowForm({ ...flowForm, alarms: e.target.value })} />
            </div>
            <Textarea label="Notes" value={flowForm.notes} onChange={(e) => setFlowForm({ ...flowForm, notes: e.target.value })} />
            <Button loading={busy} onClick={() => void addFlowsheet()}>Record machine flowsheet</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'reuse' ? (
        <Stack gap={12}>
          <Table>
            <TableHeader><TableRow><TableHead>Serial</TableHead><TableHead>Reuse #</TableHead><TableHead>Date</TableHead><TableHead>Disinfectant</TableHead><TableHead>Residual test</TableHead><TableHead>Passed</TableHead></TableRow></TableHeader>
            <TableBody>
              {reuseList.length === 0 ? <TableRow><TableCell colSpan={6}>No reuse logs.</TableCell></TableRow> : null}
              {reuseList.map((r) => (
                <TableRow key={r.id}>
                  <TableCell>{r.dialyzerSerial}</TableCell><TableCell>{r.reuseNumber}</TableCell><TableCell>{r.reuseDate ?? '-'}</TableCell>
                  <TableCell>{r.disinfectant ?? '-'}</TableCell><TableCell>{r.residualTestResult ?? '-'}</TableCell>
                  <TableCell><Badge variant={r.passed ? 'success' : 'critical'}>{r.passed ? 'passed' : 'failed'}</Badge></TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="dialysis:write:dialysis">
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Select label="Session (optional)" value={reuseForm.sessionId} onChange={(e) => setReuseForm({ ...reuseForm, sessionId: e.target.value })}>
                <option value="">No session</option>
                {sessions.map((s) => <option key={s.id} value={s.id}>{s.patientId.slice(0, 8)} — {s.machineNo ?? s.id.slice(0, 8)}</option>)}
              </Select>
              <Input label="Dialyzer serial" value={reuseForm.dialyzerSerial} onChange={(e) => setReuseForm({ ...reuseForm, dialyzerSerial: e.target.value })} />
              <Input label="Reuse number" type="number" value={reuseForm.reuseNumber} onChange={(e) => setReuseForm({ ...reuseForm, reuseNumber: e.target.value })} />
              <Input label="Reuse date" type="date" value={reuseForm.reuseDate} onChange={(e) => setReuseForm({ ...reuseForm, reuseDate: e.target.value })} />
              <Input label="Disinfectant" value={reuseForm.disinfectant} onChange={(e) => setReuseForm({ ...reuseForm, disinfectant: e.target.value })} />
              <Input label="Residual test result" value={reuseForm.residualTestResult} onChange={(e) => setReuseForm({ ...reuseForm, residualTestResult: e.target.value })} />
            </div>
            <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
              <input type="checkbox" checked={reuseForm.passed} onChange={(e) => setReuseForm({ ...reuseForm, passed: e.target.checked })} /> Passed
            </label>
            <Button loading={busy} onClick={() => void post('/dialysis/reuse', {
              sessionId: reuseForm.sessionId || undefined, dialyzerSerial: reuseForm.dialyzerSerial, reuseNumber: Number(reuseForm.reuseNumber) || 1,
              reuseDate: reuseForm.reuseDate || undefined, disinfectant: reuseForm.disinfectant || undefined, residualTestResult: reuseForm.residualTestResult || undefined, passed: reuseForm.passed,
            }, 'Reuse log recorded')}>Record reuse log</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'water' ? (
        <Stack gap={12}>
          <Table>
            <TableHeader><TableRow><TableHead>Date</TableHead><TableHead>Sample point</TableHead><TableHead>Test</TableHead><TableHead>Result / limit</TableHead><TableHead>Passed</TableHead><TableHead>Action</TableHead></TableRow></TableHeader>
            <TableBody>
              {waterList.length === 0 ? <TableRow><TableCell colSpan={6}>No water quality logs.</TableCell></TableRow> : null}
              {waterList.map((w) => (
                <TableRow key={w.id}>
                  <TableCell>{w.logDate ?? '-'}</TableCell><TableCell>{w.samplePoint}</TableCell><TableCell>{w.testType}</TableCell>
                  <TableCell>{w.resultValue ?? '-'} {w.unit ?? ''} / {w.limitValue ?? '-'}</TableCell>
                  <TableCell><Badge variant={w.passed ? 'success' : 'critical'}>{w.passed ? 'passed' : 'failed'}</Badge></TableCell>
                  <TableCell>{w.actionTaken ?? '-'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="dialysis:write:dialysis">
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="Log date" type="date" value={waterForm.logDate} onChange={(e) => setWaterForm({ ...waterForm, logDate: e.target.value })} />
              <Input label="Sample point" value={waterForm.samplePoint} onChange={(e) => setWaterForm({ ...waterForm, samplePoint: e.target.value })} />
              <Input label="Test type" value={waterForm.testType} onChange={(e) => setWaterForm({ ...waterForm, testType: e.target.value })} />
              <Input label="Result value" type="number" value={waterForm.resultValue} onChange={(e) => setWaterForm({ ...waterForm, resultValue: e.target.value })} />
              <Input label="Unit" value={waterForm.unit} onChange={(e) => setWaterForm({ ...waterForm, unit: e.target.value })} />
              <Input label="Limit value" type="number" value={waterForm.limitValue} onChange={(e) => setWaterForm({ ...waterForm, limitValue: e.target.value })} />
            </div>
            <Textarea label="Action taken" value={waterForm.actionTaken} onChange={(e) => setWaterForm({ ...waterForm, actionTaken: e.target.value })} />
            <Button loading={busy} onClick={() => void post('/dialysis/water-quality', {
              logDate: waterForm.logDate || undefined, samplePoint: waterForm.samplePoint, testType: waterForm.testType, resultValue: num(waterForm.resultValue),
              unit: waterForm.unit || undefined, limitValue: num(waterForm.limitValue), actionTaken: waterForm.actionTaken || undefined,
            }, 'Water quality log recorded')}>Record water quality</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'anemia' ? (
        <Stack gap={12}>
          <Select label="Dialysis patient" value={patientId} onChange={(e) => setPatientId(e.target.value)}>
            <option value="">Select patient</option>
            {profiles.map((p) => <option key={p.id} value={p.patientId}>{p.patientId.slice(0, 8)} — {p.accessType}</option>)}
          </Select>
          <Table>
            <TableHeader><TableRow><TableHead>Date</TableHead><TableHead>Patient</TableHead><TableHead>Hb / Hct</TableHead><TableHead>Ferritin / TSAT</TableHead><TableHead>ESA / iron</TableHead><TableHead>Transfusion</TableHead></TableRow></TableHeader>
            <TableBody>
              {anemiaList.length === 0 ? <TableRow><TableCell colSpan={6}>No anaemia records.</TableCell></TableRow> : null}
              {anemiaList.map((a) => (
                <TableRow key={a.id}>
                  <TableCell>{a.recordedDate ?? '-'}</TableCell><TableCell>{a.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{a.hemoglobin ?? '-'} / {a.hematocrit ?? '-'}</TableCell><TableCell>{a.ferritin ?? '-'} / {a.tsat ?? '-'}</TableCell>
                  <TableCell>{[a.esaDose, a.ironDose].filter(Boolean).join(' / ') || '-'}</TableCell>
                  <TableCell>{a.transfusionRequired ? <Badge variant="warning">required</Badge> : '-'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="dialysis:write:dialysis">
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="Recorded date" type="date" value={anemiaForm.recordedDate} onChange={(e) => setAnemiaForm({ ...anemiaForm, recordedDate: e.target.value })} />
              <Input label="Hemoglobin" type="number" value={anemiaForm.hemoglobin} onChange={(e) => setAnemiaForm({ ...anemiaForm, hemoglobin: e.target.value })} />
              <Input label="Hematocrit" type="number" value={anemiaForm.hematocrit} onChange={(e) => setAnemiaForm({ ...anemiaForm, hematocrit: e.target.value })} />
              <Input label="Ferritin" type="number" value={anemiaForm.ferritin} onChange={(e) => setAnemiaForm({ ...anemiaForm, ferritin: e.target.value })} />
              <Input label="TSAT" type="number" value={anemiaForm.tsat} onChange={(e) => setAnemiaForm({ ...anemiaForm, tsat: e.target.value })} />
              <Input label="ESA dose" value={anemiaForm.esaDose} onChange={(e) => setAnemiaForm({ ...anemiaForm, esaDose: e.target.value })} />
              <Input label="Iron dose" value={anemiaForm.ironDose} onChange={(e) => setAnemiaForm({ ...anemiaForm, ironDose: e.target.value })} />
            </div>
            <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
              <input type="checkbox" checked={anemiaForm.transfusionRequired} onChange={(e) => setAnemiaForm({ ...anemiaForm, transfusionRequired: e.target.checked })} /> Transfusion required
            </label>
            <Button loading={busy} disabled={!patientId} onClick={() => void post(`/dialysis/patients/${patientId}/anemia`, {
              recordedDate: anemiaForm.recordedDate || undefined, hemoglobin: num(anemiaForm.hemoglobin), hematocrit: num(anemiaForm.hematocrit), ferritin: num(anemiaForm.ferritin),
              tsat: num(anemiaForm.tsat), esaDose: anemiaForm.esaDose || undefined, ironDose: anemiaForm.ironDose || undefined, transfusionRequired: anemiaForm.transfusionRequired,
            }, 'Anaemia record saved')}>Record anaemia</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'access' ? (
        <Stack gap={12}>
          <Select label="Dialysis patient" value={patientId} onChange={(e) => setPatientId(e.target.value)}>
            <option value="">Select patient</option>
            {profiles.map((p) => <option key={p.id} value={p.patientId}>{p.patientId.slice(0, 8)} — {p.accessType}</option>)}
          </Select>
          <Table>
            <TableHeader><TableRow><TableHead>Patient</TableHead><TableHead>Type / site</TableHead><TableHead>Inserted</TableHead><TableHead>Status</TableHead><TableHead>Last cannulation</TableHead><TableHead>Complications</TableHead></TableRow></TableHeader>
            <TableBody>
              {accessList.length === 0 ? <TableRow><TableCell colSpan={6}>No vascular access records.</TableCell></TableRow> : null}
              {accessList.map((v) => (
                <TableRow key={v.id}>
                  <TableCell>{v.patientId.slice(0, 8)}</TableCell><TableCell>{v.accessType} {v.site ? `— ${v.site}` : ''}</TableCell>
                  <TableCell>{v.insertionDate ?? '-'}</TableCell><TableCell><Badge variant={v.status === 'active' ? 'success' : 'warning'}>{v.status}</Badge></TableCell>
                  <TableCell>{v.lastCannulationDate ?? '-'}</TableCell><TableCell>{v.complications ?? '-'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="dialysis:write:dialysis">
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Select label="Access type" value={accessForm.accessType} onChange={(e) => setAccessForm({ ...accessForm, accessType: e.target.value })}>
                <option value="avf">AV fistula</option><option value="avg">AV graft</option><option value="cvc">CVC</option><option value="permcath">Permcath</option>
              </Select>
              <Input label="Site" value={accessForm.site} onChange={(e) => setAccessForm({ ...accessForm, site: e.target.value })} />
              <Input label="Insertion date" type="date" value={accessForm.insertionDate} onChange={(e) => setAccessForm({ ...accessForm, insertionDate: e.target.value })} />
              <Select label="Status" value={accessForm.status} onChange={(e) => setAccessForm({ ...accessForm, status: e.target.value })}>
                <option value="active">Active</option><option value="failing">Failing</option><option value="thrombosed">Thrombosed</option><option value="removed">Removed</option>
              </Select>
              <Input label="Last cannulation" type="date" value={accessForm.lastCannulationDate} onChange={(e) => setAccessForm({ ...accessForm, lastCannulationDate: e.target.value })} />
              <Input label="Complications" value={accessForm.complications} onChange={(e) => setAccessForm({ ...accessForm, complications: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!patientId} onClick={() => void post(`/dialysis/patients/${patientId}/vascular-access`, {
              accessType: accessForm.accessType, site: accessForm.site || undefined, insertionDate: accessForm.insertionDate || undefined,
              status: accessForm.status, lastCannulationDate: accessForm.lastCannulationDate || undefined, complications: accessForm.complications || undefined,
            }, 'Vascular access recorded')}>Record vascular access</Button>
          </Can>
        </Stack>
      ) : null}
    </ContentPanel>
  );
}
