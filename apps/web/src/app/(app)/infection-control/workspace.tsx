'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, PageHeader, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow, Textarea, t } from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface Patient { id: string; firstName: string | null; lastName: string | null; mrn: string | null; }
interface Hai { id: string; patientId: string; infectionType: string; site: string | null; organism: string | null; multidrugResistant: boolean; deviceAssociated: boolean; deviceType: string | null; identifiedOn: string | null; status: string; resolvedOn: string | null; isolationRequired: boolean; }
interface Isolation { id: string; patientId: string; isolationType: string; reason: string | null; startDate: string | null; endDate: string | null; status: string; bedLabel: string | null; precautions: string | null; }
interface Stewardship { id: string; patientId: string; antibiotic: string; indication: string | null; dose: string | null; route: string | null; startDate: string | null; plannedEndDate: string | null; actualEndDate: string | null; cultureSent: boolean; cultureResult: string | null; deEscalation: string | null; approvalStatus: string; reviewNotes: string | null; status: string; }

const pname = (p: Patient | null) => (p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '');
const asList = <T,>(v: unknown): T[] => (Array.isArray(v) ? (v as T[]) : []);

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
        <div style={{ flex: 1 }}><Input label={t('Find patient')} value={query} onChange={(e) => setQuery(e.target.value)} placeholder={t('Name, MRN or phone')} /></div>
        <Button variant="outline" onClick={() => void search()}>{t('Find')}</Button>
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

export function InfectionControlWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<'hai' | 'isolation' | 'stewardship'>('hai');
  const [patient, setPatient] = useState<Patient | null>(null);
  const [haiList, setHaiList] = useState<Hai[]>([]);
  const [isolationList, setIsolationList] = useState<Isolation[]>([]);
  const [stewardshipList, setStewardshipList] = useState<Stewardship[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [haiForm, setHaiForm] = useState({ infectionType: '', site: '', organism: '', multidrugResistant: false, deviceAssociated: false, deviceType: '', identifiedOn: '', isolationRequired: false, notes: '' });
  const [isoForm, setIsoForm] = useState({ isolationType: 'contact', reason: '', startDate: '', bedLabel: '', precautions: '', notes: '' });
  const [stewForm, setStewForm] = useState({ antibiotic: '', indication: '', dose: '', route: 'IV', startDate: '', plannedEndDate: '', cultureSent: false, cultureResult: '', notes: '' });

  const load = useCallback(async () => {
    try {
      const [h, i, s] = await Promise.all([
        apiFetch<Hai[]>('/infection-control/hai').catch(() => [] as Hai[]),
        apiFetch<Isolation[]>('/infection-control/isolation').catch(() => [] as Isolation[]),
        apiFetch<Stewardship[]>('/infection-control/stewardship').catch(() => [] as Stewardship[]),
      ]);
      setHaiList(asList<Hai>(h)); setIsolationList(asList<Isolation>(i)); setStewardshipList(asList<Stewardship>(s));
    } catch (err) { setError(err instanceof Error ? err.message : 'Failed to load infection control data'); }
  }, [apiFetch]);

  useEffect(() => { void load(); }, [load]);
  useRealtimeRefresh(['ipc', 'infection-control'], load);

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
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Infection Control')}
        description={t('HAI surveillance, isolation management and antibiotic stewardship.')}
        actions={<Button variant="outline" onClick={() => void load()}>{t('Refresh')}</Button>}
      />
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <div style={{ display: 'flex', gap: 8, margin: '12px 0' }}>
        {([
          ['hai', 'HAI surveillance'],
          ['isolation', 'Isolation management'],
          ['stewardship', 'Antibiotic stewardship'],
        ] as const).map(([key, label]) => (
          <Button key={key} variant={tab === key ? 'primary' : 'outline'} onClick={() => setTab(key)}>{label}</Button>
        ))}
      </div>

      {tab === 'hai' ? (
        <Stack gap={16}>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>HAI surveillance</h2>
            <Table>
              <TableHeader><TableRow><TableHead>{t('Patient')}</TableHead><TableHead>Infection / site</TableHead><TableHead>Organism</TableHead><TableHead>MDR / device</TableHead><TableHead>Identified</TableHead><TableHead>{t('Status')}</TableHead><TableHead /></TableRow></TableHeader>
              <TableBody>
                {haiList.length === 0 ? <TableRow><TableCell colSpan={7}>No HAI cases recorded.</TableCell></TableRow> : null}
                {haiList.map((h) => (
                  <TableRow key={h.id}>
                    <TableCell>{h.patientId.slice(0, 8)}</TableCell>
                    <TableCell>{h.infectionType}{h.site ? ` — ${h.site}` : ''}</TableCell>
                    <TableCell>{h.organism ?? '-'}</TableCell>
                    <TableCell>
                      {h.multidrugResistant ? <Badge variant="critical">MDR</Badge> : null}
                      {h.deviceAssociated ? <Badge variant="warning">{h.deviceType ?? 'device'}</Badge> : null}
                      {!h.multidrugResistant && !h.deviceAssociated ? '-' : null}
                    </TableCell>
                    <TableCell>{h.identifiedOn ?? '-'}</TableCell>
                    <TableCell><Badge variant={h.status === 'resolved' ? 'success' : 'critical'}>{h.status}</Badge></TableCell>
                    <TableCell>
                      <Can anyOf="ipc:write:ipc">
                        {h.status === 'active' ? (
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void patch(`/infection-control/hai/${h.id}/resolve`, {}, 'HAI case resolved')}>Resolve</Button>
                        ) : null}
                      </Can>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record HAI case</h2>
            <Can anyOf="ipc:write:ipc">
              <Stack gap={12}>
                <PatientSearch apiFetch={apiFetch} selected={patient} onSelect={setPatient} />
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
                  <Input label="Infection type" value={haiForm.infectionType} onChange={(e) => setHaiForm({ ...haiForm, infectionType: e.target.value })} placeholder="CAUTI, CLABSI, SSI, VAP" />
                  <Input label="Site" value={haiForm.site} onChange={(e) => setHaiForm({ ...haiForm, site: e.target.value })} />
                  <Input label="Organism" value={haiForm.organism} onChange={(e) => setHaiForm({ ...haiForm, organism: e.target.value })} />
                  <Input label="Device type" value={haiForm.deviceType} onChange={(e) => setHaiForm({ ...haiForm, deviceType: e.target.value })} />
                  <Input label="Identified on" type="date" value={haiForm.identifiedOn} onChange={(e) => setHaiForm({ ...haiForm, identifiedOn: e.target.value })} />
                </div>
                <div style={{ display: 'flex', gap: 14, flexWrap: 'wrap' }}>
                  <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                    <input type="checkbox" checked={haiForm.multidrugResistant} onChange={(e) => setHaiForm({ ...haiForm, multidrugResistant: e.target.checked })} /> Multidrug resistant
                  </label>
                  <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                    <input type="checkbox" checked={haiForm.deviceAssociated} onChange={(e) => setHaiForm({ ...haiForm, deviceAssociated: e.target.checked })} /> Device associated
                  </label>
                  <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                    <input type="checkbox" checked={haiForm.isolationRequired} onChange={(e) => setHaiForm({ ...haiForm, isolationRequired: e.target.checked })} /> Isolation required
                  </label>
                </div>
                <Textarea label={t('Notes')} value={haiForm.notes} onChange={(e) => setHaiForm({ ...haiForm, notes: e.target.value })} />
                <Button loading={busy} disabled={!patient || !haiForm.infectionType.trim()} onClick={() => void post('/infection-control/hai', { ...haiForm, patientId: patient?.id, identifiedOn: haiForm.identifiedOn || undefined }, 'HAI case recorded')}>Record HAI case</Button>
              </Stack>
            </Can>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'isolation' ? (
        <Stack gap={16}>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Isolation management</h2>
            <Table>
              <TableHeader><TableRow><TableHead>{t('Patient')}</TableHead><TableHead>Type</TableHead><TableHead>Reason</TableHead><TableHead>Bed</TableHead><TableHead>Start / end</TableHead><TableHead>{t('Status')}</TableHead><TableHead /></TableRow></TableHeader>
              <TableBody>
                {isolationList.length === 0 ? <TableRow><TableCell colSpan={7}>No isolation records.</TableCell></TableRow> : null}
                {isolationList.map((i) => (
                  <TableRow key={i.id}>
                    <TableCell>{i.patientId.slice(0, 8)}</TableCell>
                    <TableCell><Badge variant="warning">{i.isolationType}</Badge></TableCell>
                    <TableCell>{i.reason ?? '-'}</TableCell>
                    <TableCell>{i.bedLabel ?? '-'}</TableCell>
                    <TableCell>{i.startDate ?? '-'}{i.endDate ? ` → ${i.endDate}` : ''}</TableCell>
                    <TableCell><Badge variant={i.status === 'active' ? 'warning' : 'success'}>{i.status}</Badge></TableCell>
                    <TableCell>
                      <Can anyOf="ipc:write:ipc">
                        {i.status === 'active' ? (
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void patch(`/infection-control/isolation/${i.id}/end`, {}, 'Isolation ended')}>End</Button>
                        ) : null}
                      </Can>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Start isolation</h2>
            <Can anyOf="ipc:write:ipc">
              <Stack gap={12}>
                <PatientSearch apiFetch={apiFetch} selected={patient} onSelect={setPatient} />
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
                  <Select label="Isolation type" value={isoForm.isolationType} onChange={(e) => setIsoForm({ ...isoForm, isolationType: e.target.value })}>
                    <option value="contact">Contact</option><option value="droplet">Droplet</option><option value="airborne">Airborne</option><option value="protective">Protective</option>
                  </Select>
                  <Input label="Reason" value={isoForm.reason} onChange={(e) => setIsoForm({ ...isoForm, reason: e.target.value })} />
                  <Input label="Start date" type="date" value={isoForm.startDate} onChange={(e) => setIsoForm({ ...isoForm, startDate: e.target.value })} />
                  <Input label="Bed label" value={isoForm.bedLabel} onChange={(e) => setIsoForm({ ...isoForm, bedLabel: e.target.value })} />
                </div>
                <Textarea label="Precautions" value={isoForm.precautions} onChange={(e) => setIsoForm({ ...isoForm, precautions: e.target.value })} />
                <Button loading={busy} disabled={!patient} onClick={() => void post('/infection-control/isolation', { ...isoForm, patientId: patient?.id, startDate: isoForm.startDate || undefined }, 'Isolation started')}>Start isolation</Button>
              </Stack>
            </Can>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'stewardship' ? (
        <Stack gap={16}>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Antibiotic stewardship</h2>
            <Table>
              <TableHeader><TableRow><TableHead>{t('Patient')}</TableHead><TableHead>Antibiotic / indication</TableHead><TableHead>Dose / route</TableHead><TableHead>Dates</TableHead><TableHead>Culture</TableHead><TableHead>Approval</TableHead><TableHead /></TableRow></TableHeader>
              <TableBody>
                {stewardshipList.length === 0 ? <TableRow><TableCell colSpan={7}>No stewardship records.</TableCell></TableRow> : null}
                {stewardshipList.map((s) => (
                  <TableRow key={s.id}>
                    <TableCell>{s.patientId.slice(0, 8)}</TableCell>
                    <TableCell>{s.antibiotic}{s.indication ? ` — ${s.indication}` : ''}</TableCell>
                    <TableCell>{[s.dose, s.route].filter(Boolean).join(' / ') || '-'}</TableCell>
                    <TableCell>{s.startDate ?? '-'}{s.plannedEndDate ? ` → ${s.plannedEndDate}` : ''}{s.actualEndDate ? ` (ended ${s.actualEndDate})` : ''}</TableCell>
                    <TableCell>{s.cultureSent ? (s.cultureResult ?? 'sent') : 'not sent'}</TableCell>
                    <TableCell><Badge variant={s.approvalStatus === 'approved' ? 'success' : s.approvalStatus === 'denied' ? 'critical' : 'warning'}>{s.approvalStatus}</Badge></TableCell>
                    <TableCell>
                      <Can anyOf="ipc:write:ipc">
                        {s.approvalStatus === 'pending' ? (
                          <div style={{ display: 'flex', gap: 6 }}>
                            <Button size="sm" disabled={busy} onClick={() => void patch(`/infection-control/stewardship/${s.id}/review`, { approvalStatus: 'approved' }, 'Antibiotic approved')}>Approve</Button>
                            <Button size="sm" variant="outline" disabled={busy} onClick={() => void patch(`/infection-control/stewardship/${s.id}/review`, { approvalStatus: 'denied' }, 'Antibiotic denied')}>Deny</Button>
                          </div>
                        ) : null}
                      </Can>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New antibiotic request</h2>
            <Can anyOf="ipc:write:ipc">
              <Stack gap={12}>
                <PatientSearch apiFetch={apiFetch} selected={patient} onSelect={setPatient} />
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
                  <Input label="Antibiotic" value={stewForm.antibiotic} onChange={(e) => setStewForm({ ...stewForm, antibiotic: e.target.value })} />
                  <Input label="Indication" value={stewForm.indication} onChange={(e) => setStewForm({ ...stewForm, indication: e.target.value })} />
                  <Input label="Dose" value={stewForm.dose} onChange={(e) => setStewForm({ ...stewForm, dose: e.target.value })} />
                  <Input label="Route" value={stewForm.route} onChange={(e) => setStewForm({ ...stewForm, route: e.target.value })} />
                  <Input label="Start date" type="date" value={stewForm.startDate} onChange={(e) => setStewForm({ ...stewForm, startDate: e.target.value })} />
                  <Input label="Planned end date" type="date" value={stewForm.plannedEndDate} onChange={(e) => setStewForm({ ...stewForm, plannedEndDate: e.target.value })} />
                </div>
                <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                  <input type="checkbox" checked={stewForm.cultureSent} onChange={(e) => setStewForm({ ...stewForm, cultureSent: e.target.checked })} /> Culture sent
                </label>
                <Button loading={busy} disabled={!patient || !stewForm.antibiotic.trim()} onClick={() => void post('/infection-control/stewardship', {
                  patientId: patient?.id, antibiotic: stewForm.antibiotic, indication: stewForm.indication || undefined, dose: stewForm.dose || undefined, route: stewForm.route || undefined,
                  startDate: stewForm.startDate || undefined, plannedEndDate: stewForm.plannedEndDate || undefined, cultureSent: stewForm.cultureSent, notes: stewForm.notes || undefined,
                }, 'Stewardship request recorded')}>Record antibiotic request</Button>
              </Stack>
            </Can>
          </ContentPanel>
        </Stack>
      ) : null}
    </div>
  );
}
