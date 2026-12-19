'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow, Textarea } from '@squamed/ui';
import { Can } from '@/components/can';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface Labour { id: string; patientId: string; status: string; admittedAt: string | null; }
interface Nicu { id: string; babyName: string | null; patientId: string | null; motherPatientId: string | null; status: string; }
interface Newborn { id: string; motherPatientId: string; babyPatientId: string | null; deliveryRecordId: string; sex: string | null; weightKg: number | null; status: string; }
interface Stage { id: string; stage: string; startedAt: string | null; endedAt: string | null; durationMin: number | null; notes: string | null; }
interface Ctg { id: string; recordedAt: string | null; baselineFhr: number | null; variability: string | null; decelerations: string | null; category: string | null; contractionsPer10Min: number | null; }
interface Flowsheet { id: string; recordedAt: string | null; shift: string | null; intakeMl: number | null; outputMl: number | null; urineMl: number | null; stoolMl: number | null; phototherapy: string | null; oxygenSupport: string | null; weightKg: number | null; }

const num = (v: string): number | undefined => (v.trim() === '' ? undefined : Number(v));
const asList = <T,>(v: unknown): T[] => (Array.isArray(v) ? (v as T[]) : []);

export function MaternityDepthPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<'stages' | 'ctg' | 'flowsheet' | 'link'>('stages');
  const [labours, setLabours] = useState<Labour[]>([]);
  const [nicu, setNicu] = useState<Nicu[]>([]);
  const [newborns, setNewborns] = useState<Newborn[]>([]);
  const [labourId, setLabourId] = useState('');
  const [nicuId, setNicuId] = useState('');
  const [stages, setStages] = useState<Stage[]>([]);
  const [ctgs, setCtgs] = useState<Ctg[]>([]);
  const [flowsheets, setFlowsheets] = useState<Flowsheet[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [stageForm, setStageForm] = useState({ stage: 'first', startedAt: '', endedAt: '', durationMin: '', notes: '' });
  const [ctgForm, setCtgForm] = useState({ baselineFhr: '', variability: '', accelerations: '', decelerations: '', contractionsPer10Min: '', category: 'I', notes: '' });
  const [flowForm, setFlowForm] = useState({ shift: '', intakeMl: '', outputMl: '', urineMl: '', stoolMl: '', phototherapy: '', oxygenSupport: '', weightKg: '', notes: '' });
  const [linkNewbornId, setLinkNewbornId] = useState('');
  const [babyPatientId, setBabyPatientId] = useState('');

  const load = useCallback(async () => {
    try {
      const [l, n, nb] = await Promise.all([
        apiFetch<Labour[]>('/maternity/labour-admissions').catch(() => [] as Labour[]),
        apiFetch<Nicu[]>('/maternity/nicu-admissions').catch(() => [] as Nicu[]),
        apiFetch<Newborn[]>('/maternity/newborns').catch(() => [] as Newborn[]),
      ]);
      setLabours(asList<Labour>(l));
      setNicu(asList<Nicu>(n));
      setNewborns(asList<Newborn>(nb));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load maternity depth data');
    }
  }, [apiFetch]);

  useEffect(() => { void load(); }, [load]);

  async function loadLabourDetails(id: string) {
    if (!id) { setStages([]); setCtgs([]); return; }
    try {
      const [s, c] = await Promise.all([
        apiFetch<Stage[]>(`/maternity/labour-admissions/${id}/stages`).catch(() => [] as Stage[]),
        apiFetch<Ctg[]>(`/maternity/labour-admissions/${id}/ctg`).catch(() => [] as Ctg[]),
      ]);
      setStages(asList<Stage>(s));
      setCtgs(asList<Ctg>(c));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load labour records');
    }
  }

  async function loadNicuDetails(id: string) {
    if (!id) { setFlowsheets([]); return; }
    try {
      setFlowsheets(asList<Flowsheet>(await apiFetch<Flowsheet[]>(`/maternity/nicu-admissions/${id}/flowsheets`)));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load NICU flowsheets');
    }
  }

  async function addStage() {
    if (!labourId) return setError('Choose a labour admission.');
    setBusy(true); setError(null); setNotice(null);
    try {
      await apiFetch(`/maternity/labour-admissions/${labourId}/stages`, {
        method: 'POST',
        body: JSON.stringify({
          stage: stageForm.stage,
          startedAt: stageForm.startedAt ? new Date(stageForm.startedAt).toISOString() : undefined,
          endedAt: stageForm.endedAt ? new Date(stageForm.endedAt).toISOString() : undefined,
          durationMin: num(stageForm.durationMin),
          notes: stageForm.notes || undefined,
        }),
      });
      setStageForm({ stage: 'first', startedAt: '', endedAt: '', durationMin: '', notes: '' });
      setNotice('Labour stage recorded');
      await loadLabourDetails(labourId);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record labour stage');
    } finally { setBusy(false); }
  }

  async function addCtg() {
    if (!labourId) return setError('Choose a labour admission.');
    setBusy(true); setError(null); setNotice(null);
    try {
      await apiFetch(`/maternity/labour-admissions/${labourId}/ctg`, {
        method: 'POST',
        body: JSON.stringify({
          baselineFhr: num(ctgForm.baselineFhr),
          variability: ctgForm.variability || undefined,
          accelerations: num(ctgForm.accelerations),
          decelerations: ctgForm.decelerations || undefined,
          contractionsPer10Min: num(ctgForm.contractionsPer10Min),
          category: ctgForm.category || undefined,
          notes: ctgForm.notes || undefined,
        }),
      });
      setCtgForm({ baselineFhr: '', variability: '', accelerations: '', decelerations: '', contractionsPer10Min: '', category: 'I', notes: '' });
      setNotice('CTG tracing recorded');
      await loadLabourDetails(labourId);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record CTG tracing');
    } finally { setBusy(false); }
  }

  async function addFlowsheet() {
    if (!nicuId) return setError('Choose a NICU admission.');
    setBusy(true); setError(null); setNotice(null);
    try {
      await apiFetch(`/maternity/nicu-admissions/${nicuId}/flowsheets`, {
        method: 'POST',
        body: JSON.stringify({
          shift: flowForm.shift || undefined,
          intakeMl: num(flowForm.intakeMl),
          outputMl: num(flowForm.outputMl),
          urineMl: num(flowForm.urineMl),
          stoolMl: num(flowForm.stoolMl),
          phototherapy: flowForm.phototherapy || undefined,
          oxygenSupport: flowForm.oxygenSupport || undefined,
          weightKg: num(flowForm.weightKg),
          notes: flowForm.notes || undefined,
        }),
      });
      setFlowForm({ shift: '', intakeMl: '', outputMl: '', urineMl: '', stoolMl: '', phototherapy: '', oxygenSupport: '', weightKg: '', notes: '' });
      setNotice('NICU flowsheet recorded');
      await loadNicuDetails(nicuId);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record NICU flowsheet');
    } finally { setBusy(false); }
  }

  async function linkBaby() {
    if (!linkNewbornId || !babyPatientId.trim()) return setError('Choose a newborn and enter the baby patient ID.');
    setBusy(true); setError(null); setNotice(null);
    try {
      await apiFetch(`/maternity/newborns/${linkNewbornId}/link-baby`, {
        method: 'PATCH',
        body: JSON.stringify({ babyPatientId: babyPatientId.trim() }),
      });
      setLinkNewbornId('');
      setBabyPatientId('');
      setNotice('Mother-newborn linkage updated');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to link newborn');
    } finally { setBusy(false); }
  }

  return (
    <ContentPanel>
      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Labour, CTG, NICU flowsheets & newborn linkage</h2>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', margin: '10px 0' }}>
        {(['stages', 'ctg', 'flowsheet', 'link'] as const).map((key) => (
          <Button key={key} size="sm" variant={tab === key ? 'primary' : 'outline'} onClick={() => setTab(key)}>
            {key === 'stages' ? 'Labour stages' : key === 'ctg' ? 'CTG tracing' : key === 'flowsheet' ? 'NICU flowsheet' : 'Mother-newborn link'}
          </Button>
        ))}
      </div>

      {tab === 'stages' ? (
        <Stack gap={12}>
          <Select label="Labour admission" value={labourId} onChange={(e) => { setLabourId(e.target.value); void loadLabourDetails(e.target.value); }}>
            <option value="">Select labour admission</option>
            {labours.map((l) => <option key={l.id} value={l.id}>{l.patientId.slice(0, 8)} — {l.status}</option>)}
          </Select>
          <Table>
            <TableHeader><TableRow><TableHead>Stage</TableHead><TableHead>Started</TableHead><TableHead>Ended</TableHead><TableHead>Duration (min)</TableHead><TableHead>Notes</TableHead></TableRow></TableHeader>
            <TableBody>
              {stages.length === 0 ? <TableRow><TableCell colSpan={5}>No labour stages recorded.</TableCell></TableRow> : null}
              {stages.map((s) => (
                <TableRow key={s.id}>
                  <TableCell><Badge variant="information">{s.stage}</Badge></TableCell>
                  <TableCell>{s.startedAt ? new Date(s.startedAt).toLocaleString() : '-'}</TableCell>
                  <TableCell>{s.endedAt ? new Date(s.endedAt).toLocaleString() : '-'}</TableCell>
                  <TableCell>{s.durationMin ?? '-'}</TableCell>
                  <TableCell>{s.notes ?? '-'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="maternity:write:maternity">
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 10 }}>
              <Select label="Stage" value={stageForm.stage} onChange={(e) => setStageForm({ ...stageForm, stage: e.target.value })}>
                <option value="first">First</option><option value="second">Second</option><option value="third">Third</option><option value="fourth">Fourth</option>
              </Select>
              <Input label="Started at" type="datetime-local" value={stageForm.startedAt} onChange={(e) => setStageForm({ ...stageForm, startedAt: e.target.value })} />
              <Input label="Ended at" type="datetime-local" value={stageForm.endedAt} onChange={(e) => setStageForm({ ...stageForm, endedAt: e.target.value })} />
              <Input label="Duration (min)" type="number" value={stageForm.durationMin} onChange={(e) => setStageForm({ ...stageForm, durationMin: e.target.value })} />
            </div>
            <Textarea label="Notes" value={stageForm.notes} onChange={(e) => setStageForm({ ...stageForm, notes: e.target.value })} />
            <Button loading={busy} onClick={() => void addStage()}>Record labour stage</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'ctg' ? (
        <Stack gap={12}>
          <Select label="Labour admission" value={labourId} onChange={(e) => { setLabourId(e.target.value); void loadLabourDetails(e.target.value); }}>
            <option value="">Select labour admission</option>
            {labours.map((l) => <option key={l.id} value={l.id}>{l.patientId.slice(0, 8)} — {l.status}</option>)}
          </Select>
          <Table>
            <TableHeader><TableRow><TableHead>Time</TableHead><TableHead>Baseline FHR</TableHead><TableHead>Variability</TableHead><TableHead>Decelerations</TableHead><TableHead>Contractions/10m</TableHead><TableHead>Category</TableHead></TableRow></TableHeader>
            <TableBody>
              {ctgs.length === 0 ? <TableRow><TableCell colSpan={6}>No CTG tracings recorded.</TableCell></TableRow> : null}
              {ctgs.map((c) => (
                <TableRow key={c.id}>
                  <TableCell>{c.recordedAt ? new Date(c.recordedAt).toLocaleString() : '-'}</TableCell>
                  <TableCell>{c.baselineFhr ?? '-'}</TableCell>
                  <TableCell>{c.variability ?? '-'}</TableCell>
                  <TableCell>{c.decelerations ?? '-'}</TableCell>
                  <TableCell>{c.contractionsPer10Min ?? '-'}</TableCell>
                  <TableCell><Badge variant={c.category === 'III' ? 'critical' : c.category === 'II' ? 'warning' : 'success'}>{c.category ?? '-'}</Badge></TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="maternity:write:maternity">
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="Baseline FHR" type="number" value={ctgForm.baselineFhr} onChange={(e) => setCtgForm({ ...ctgForm, baselineFhr: e.target.value })} />
              <Input label="Variability" value={ctgForm.variability} onChange={(e) => setCtgForm({ ...ctgForm, variability: e.target.value })} />
              <Input label="Accelerations" type="number" value={ctgForm.accelerations} onChange={(e) => setCtgForm({ ...ctgForm, accelerations: e.target.value })} />
              <Input label="Decelerations" value={ctgForm.decelerations} onChange={(e) => setCtgForm({ ...ctgForm, decelerations: e.target.value })} />
              <Input label="Contractions / 10 min" type="number" value={ctgForm.contractionsPer10Min} onChange={(e) => setCtgForm({ ...ctgForm, contractionsPer10Min: e.target.value })} />
              <Select label="Category" value={ctgForm.category} onChange={(e) => setCtgForm({ ...ctgForm, category: e.target.value })}>
                <option value="I">Category I</option><option value="II">Category II</option><option value="III">Category III</option>
              </Select>
            </div>
            <Textarea label="Notes" value={ctgForm.notes} onChange={(e) => setCtgForm({ ...ctgForm, notes: e.target.value })} />
            <Button loading={busy} onClick={() => void addCtg()}>Record CTG tracing</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'flowsheet' ? (
        <Stack gap={12}>
          <Select label="NICU admission" value={nicuId} onChange={(e) => { setNicuId(e.target.value); void loadNicuDetails(e.target.value); }}>
            <option value="">Select NICU admission</option>
            {nicu.map((n) => <option key={n.id} value={n.id}>{n.babyName ?? n.patientId?.slice(0, 8) ?? n.motherPatientId?.slice(0, 8) ?? n.id.slice(0, 8)} — {n.status}</option>)}
          </Select>
          <Table>
            <TableHeader><TableRow><TableHead>Time</TableHead><TableHead>Shift</TableHead><TableHead>Intake</TableHead><TableHead>Output</TableHead><TableHead>Urine / stool</TableHead><TableHead>Support</TableHead><TableHead>Weight</TableHead></TableRow></TableHeader>
            <TableBody>
              {flowsheets.length === 0 ? <TableRow><TableCell colSpan={7}>No flowsheets recorded.</TableCell></TableRow> : null}
              {flowsheets.map((f) => (
                <TableRow key={f.id}>
                  <TableCell>{f.recordedAt ? new Date(f.recordedAt).toLocaleString() : '-'}</TableCell>
                  <TableCell>{f.shift ?? '-'}</TableCell>
                  <TableCell>{f.intakeMl ?? '-'} ml</TableCell>
                  <TableCell>{f.outputMl ?? '-'} ml</TableCell>
                  <TableCell>{f.urineMl ?? '-'} / {f.stoolMl ?? '-'} ml</TableCell>
                  <TableCell>{[f.phototherapy, f.oxygenSupport].filter(Boolean).join(' / ') || '-'}</TableCell>
                  <TableCell>{f.weightKg != null ? `${f.weightKg} kg` : '-'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="maternity:write:maternity">
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
              <Input label="Shift" value={flowForm.shift} onChange={(e) => setFlowForm({ ...flowForm, shift: e.target.value })} />
              <Input label="Intake (ml)" type="number" value={flowForm.intakeMl} onChange={(e) => setFlowForm({ ...flowForm, intakeMl: e.target.value })} />
              <Input label="Output (ml)" type="number" value={flowForm.outputMl} onChange={(e) => setFlowForm({ ...flowForm, outputMl: e.target.value })} />
              <Input label="Urine (ml)" type="number" value={flowForm.urineMl} onChange={(e) => setFlowForm({ ...flowForm, urineMl: e.target.value })} />
              <Input label="Stool (ml)" type="number" value={flowForm.stoolMl} onChange={(e) => setFlowForm({ ...flowForm, stoolMl: e.target.value })} />
              <Input label="Weight (kg)" type="number" value={flowForm.weightKg} onChange={(e) => setFlowForm({ ...flowForm, weightKg: e.target.value })} />
              <Input label="Phototherapy" value={flowForm.phototherapy} onChange={(e) => setFlowForm({ ...flowForm, phototherapy: e.target.value })} />
              <Input label="Oxygen support" value={flowForm.oxygenSupport} onChange={(e) => setFlowForm({ ...flowForm, oxygenSupport: e.target.value })} />
            </div>
            <Textarea label="Notes" value={flowForm.notes} onChange={(e) => setFlowForm({ ...flowForm, notes: e.target.value })} />
            <Button loading={busy} onClick={() => void addFlowsheet()}>Record NICU flowsheet</Button>
          </Can>
        </Stack>
      ) : null}

      {tab === 'link' ? (
        <Stack gap={12}>
          <Table>
            <TableHeader><TableRow><TableHead>Newborn</TableHead><TableHead>Mother</TableHead><TableHead>Baby patient</TableHead><TableHead>Sex / weight</TableHead><TableHead>Status</TableHead></TableRow></TableHeader>
            <TableBody>
              {newborns.length === 0 ? <TableRow><TableCell colSpan={5}>No newborn records.</TableCell></TableRow> : null}
              {newborns.map((n) => (
                <TableRow key={n.id}>
                  <TableCell>{n.id.slice(0, 8)}</TableCell>
                  <TableCell>{n.motherPatientId.slice(0, 8)}</TableCell>
                  <TableCell>{n.babyPatientId ? n.babyPatientId.slice(0, 8) : <Badge variant="warning">unlinked</Badge>}</TableCell>
                  <TableCell>{n.sex ?? '-'} / {n.weightKg != null ? `${n.weightKg} kg` : '-'}</TableCell>
                  <TableCell>{n.status}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="maternity:write:maternity">
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
              <Select label="Newborn record" value={linkNewbornId} onChange={(e) => setLinkNewbornId(e.target.value)}>
                <option value="">Select newborn</option>
                {newborns.map((n) => <option key={n.id} value={n.id}>{n.motherPatientId.slice(0, 8)} — {n.id.slice(0, 8)}</option>)}
              </Select>
              <Input label="Baby patient ID" value={babyPatientId} onChange={(e) => setBabyPatientId(e.target.value)} placeholder="Patient UUID" />
            </div>
            <Button loading={busy} onClick={() => void linkBaby()}>Link baby patient</Button>
          </Can>
        </Stack>
      ) : null}
    </ContentPanel>
  );
}
