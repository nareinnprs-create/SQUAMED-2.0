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
  t,
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

interface FlowsheetRow {
  hourStart: string;
  vitals: { systolic: number | null; diastolic: number | null; heartRate: number | null; oxygenSaturation: number | null } | null;
  ventilation: { mode: string | null; fio2Percent: number | null; peep: number | null } | null;
  infusions: Array<{ drugName: string; rateMlPerHour: number | null }>;
  inputMl: number;
  outputMl: number;
  netMl: number;
}

interface Alert {
  id: string;
  patientId: string;
  alertType?: string | null;
  kind?: string | null;
  severity?: string | null;
  message: string | null;
  status: string;
  triggeredAt?: string | null;
  raisedAt?: string | null;
}

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

interface ApacheRow {
  id: string;
  patientId: string;
  total: number;
  acutePhysiologyScore: number;
  agePoints: number;
  chronicPoints: number;
  riskOfDeathPercent: number | null;
  recordedAt: string | null;
}

interface SeverityTrend {
  patientId: string;
  sofa: Array<{ id: string; total: number; recordedAt: string | null }>;
  apache: ApacheRow[];
}

interface CodeTeamEvent {
  id: string;
  patientId: string | null;
  eventType: string;
  location: string | null;
  calledAt: string | null;
  respondedAt: string | null;
  teamLead: string | null;
  outcome: string | null;
  status: string;
}

interface CriticalResultRow {
  id: string;
  patientId: string;
  testName: string;
  resultValue: string | null;
  criticality: string;
  status: string;
  escalatedLevel: number;
  ackedAt: string | null;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

function alertTone(status: string): BadgeVariant {
  if (status === 'acknowledged') return 'success';
  if (status === 'open') return 'critical';
  return 'warning';
}

/**
 * ICU: the patient flowsheet, charting (vitals, fluid, ventilation, infusion, severity) and the
 * critical-alert queue.
 */
export function IcuWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [patient, setPatient] = useState<PatientSummary | null>(null);
  const [query, setQuery] = useState('');
  const [results, setResults] = useState<PatientSummary[]>([]);
  const [flowsheet, setFlowsheet] = useState<FlowsheetRow[]>([]);
  const [alerts, setAlerts] = useState<Alert[]>([]);
  const [severityTrend, setSeverityTrend] = useState<SeverityTrend | null>(null);
  const [codeEvents, setCodeEvents] = useState<CodeTeamEvent[]>([]);
  const [criticalResults, setCriticalResults] = useState<CriticalResultRow[]>([]);
  const [codeForm, setCodeForm] = useState({ eventType: 'CODE_BLUE', location: '', teamLead: '', notes: '' });
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const loadCodeEvents = useCallback(async () => {
    try {
      const rows = await apiFetch<CodeTeamEvent[]>('/icu/code-team-events').catch(() => [] as CodeTeamEvent[]);
      setCodeEvents(Array.isArray(rows) ? rows : []);
    } catch {
      setCodeEvents([]);
    }
    try {
      const rows = await apiFetch<CriticalResultRow[]>('/clinical-safety/critical-results').catch(() => [] as CriticalResultRow[]);
      setCriticalResults(Array.isArray(rows) ? rows : []);
    } catch {
      setCriticalResults([]);
    }
  }, [apiFetch]);

  async function escalateCriticalResult(row: CriticalResultRow) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/clinical-safety/critical-results/${row.id}/escalate`, {
        method: 'POST',
        body: JSON.stringify({ channel: 'ICU', notifiedTo: 'On-call clinician' }),
      });
      await loadCodeEvents();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to escalate critical result');
    } finally {
      setBusy(false);
    }
  }

  async function acknowledgeCriticalResult(row: CriticalResultRow) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/clinical-safety/critical-results/${row.id}/acknowledge`, {
        method: 'POST',
        body: JSON.stringify({ notes: 'Acknowledged from ICU workspace' }),
      });
      await loadCodeEvents();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to acknowledge critical result');
    } finally {
      setBusy(false);
    }
  }

  const loadAlerts = useCallback(async () => {
    try {
      const rows = await apiFetch<Alert[]>('/icu/alerts').catch(() => [] as Alert[]);
      setAlerts(rows ?? []);
    } catch {
      setAlerts([]);
    }
  }, [apiFetch]);

  const loadFlowsheet = useCallback(async () => {
    if (!patient) {
      setFlowsheet([]);
      setSeverityTrend(null);
      return;
    }
    try {
      setFlowsheet((await apiFetch<FlowsheetRow[]>(`/icu/patients/${patient.id}/flowsheet`)) ?? []);
      const trend = await apiFetch<SeverityTrend>(`/icu/patients/${patient.id}/severity-trend`).catch(() => null);
      setSeverityTrend(trend && Array.isArray(trend.sofa) && Array.isArray(trend.apache) ? trend : null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the flowsheet');
    }
  }, [apiFetch, patient]);

  useEffect(() => {
    void loadAlerts();
    void loadCodeEvents();
    const timer = setInterval(() => void loadAlerts(), 15000);
    return () => clearInterval(timer);
  }, [loadAlerts, loadCodeEvents]);

  // Realtime: another seat's write repaints this board without waiting for the poll.
  useRealtimeRefresh(['icu', 'nursing'], loadAlerts);

  useEffect(() => {
    void loadFlowsheet();
  }, [loadFlowsheet]);

  useEffect(() => {
    const ids = [...new Set(alerts.map((a) => a.patientId))].filter((id) => id && !names[id]);
    if (ids.length === 0) return;
    let cancelled = false;
    void Promise.all(
      ids.slice(0, 20).map((id) =>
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
  }, [apiFetch, alerts, names]);

  async function searchPatients() {
    if (query.trim().length < 2) return setResults([]);
    try {
      setResults((await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(query.trim())}&size=8`)) ?? []);
    } catch {
      setResults([]);
    }
  }

  async function acknowledge(alert: Alert) {
    setBusy(true);
    try {
      await apiFetch(`/icu/alerts/${alert.id}/acknowledge`, { method: 'PATCH', body: '{}' });
      await loadAlerts();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to acknowledge the alert');
    } finally {
      setBusy(false);
    }
  }

  // --- charting -------------------------------------------------------------
  const [kind, setKind] = useState('vitals');
  const [chart, setChart] = useState({
    systolic: '',
    diastolic: '',
    heartRate: '',
    spo2: '',
    inputMl: '',
    outputMl: '',
    mode: 'SIMV',
    fio2: '',
    peep: '',
    drugName: '',
    rate: '',
    pao2: '',
    severityFio2: '',
    platelets: '',
    bilirubin: '',
    map: '',
    gcs: '',
    creatinine: '',
    vasopressor: '',
    ventilated: false,
    ageYears: '',
    apacheTemp: '',
    apacheMap: '',
    apacheHr: '',
    apacheRr: '',
    apachePh: '',
    sodium: '',
    potassium: '',
    hematocrit: '',
    wbc: '',
    chronicPoints: '0',
  });

  async function createCodeEvent() {
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/icu/code-team-events', {
        method: 'POST',
        body: JSON.stringify({
          patientId: patient?.id ?? undefined,
          eventType: codeForm.eventType,
          location: codeForm.location || undefined,
          teamLead: codeForm.teamLead || undefined,
          notes: codeForm.notes || undefined,
        }),
      });
      setCodeForm({ eventType: 'CODE_BLUE', location: '', teamLead: '', notes: '' });
      setNotice('Code team event logged');
      await loadCodeEvents();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to log the code team event');
    } finally {
      setBusy(false);
    }
  }

  async function resolveCodeEvent(row: CodeTeamEvent) {
    setBusy(true);
    try {
      await apiFetch(`/icu/code-team-events/${row.id}/resolve`, {
        method: 'PATCH',
        body: JSON.stringify({ outcome: 'resolved', respondedAt: new Date().toISOString() }),
      });
      await loadCodeEvents();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to resolve the code team event');
    } finally {
      setBusy(false);
    }
  }

  async function saveChart() {
    if (!patient) return;
    setBusy(true);
    setError(null);
    try {
      if (kind === 'vitals') {
        await apiFetch('/icu/vitals', {
          method: 'POST',
          body: JSON.stringify({
            patientId: patient.id,
            systolic: chart.systolic ? Number(chart.systolic) : undefined,
            diastolic: chart.diastolic ? Number(chart.diastolic) : undefined,
            heartRate: chart.heartRate ? Number(chart.heartRate) : undefined,
            oxygenSaturation: chart.spo2 ? Number(chart.spo2) : undefined,
          }),
        });
      } else if (kind === 'fluid') {
        await apiFetch('/icu/fluid-balance', {
          method: 'POST',
          body: JSON.stringify({
            patientId: patient.id,
            inputMl: chart.inputMl ? Number(chart.inputMl) : undefined,
            outputMl: chart.outputMl ? Number(chart.outputMl) : undefined,
          }),
        });
      } else if (kind === 'ventilation') {
        await apiFetch('/icu/ventilation', {
          method: 'POST',
          body: JSON.stringify({
            patientId: patient.id,
            mode: chart.mode,
            fio2Percent: chart.fio2 ? Number(chart.fio2) : undefined,
            peep: chart.peep ? Number(chart.peep) : undefined,
          }),
        });
      } else if (kind === 'infusion') {
        await apiFetch('/icu/infusions', {
          method: 'POST',
          body: JSON.stringify({
            patientId: patient.id,
            drugName: chart.drugName,
            rateMlPerHour: chart.rate ? Number(chart.rate) : undefined,
            route: 'IV',
          }),
        });
      } else if (kind === 'severity') {
        await apiFetch('/icu/severity-scores', {
          method: 'POST',
          body: JSON.stringify({
            patientId: patient.id,
            pao2: chart.pao2 ? Number(chart.pao2) : undefined,
            fio2: chart.severityFio2 ? Number(chart.severityFio2) : undefined,
            platelets: chart.platelets ? Number(chart.platelets) : undefined,
            bilirubin: chart.bilirubin ? Number(chart.bilirubin) : undefined,
            map: chart.map ? Number(chart.map) : undefined,
            gcs: chart.gcs ? Number(chart.gcs) : undefined,
            creatinine: chart.creatinine ? Number(chart.creatinine) : undefined,
            vasopressor: chart.vasopressor || undefined,
            ventilated: chart.ventilated,
          }),
        });
      } else {
        await apiFetch('/icu/apache-scores', {
          method: 'POST',
          body: JSON.stringify({
            patientId: patient.id,
            ageYears: chart.ageYears ? Number(chart.ageYears) : undefined,
            temperature: chart.apacheTemp ? Number(chart.apacheTemp) : undefined,
            meanArterialPressure: chart.apacheMap ? Number(chart.apacheMap) : undefined,
            heartRate: chart.apacheHr ? Number(chart.apacheHr) : undefined,
            respiratoryRate: chart.apacheRr ? Number(chart.apacheRr) : undefined,
            fio2: chart.severityFio2 ? Number(chart.severityFio2) : undefined,
            pao2: chart.pao2 ? Number(chart.pao2) : undefined,
            ph: chart.apachePh ? Number(chart.apachePh) : undefined,
            sodium: chart.sodium ? Number(chart.sodium) : undefined,
            potassium: chart.potassium ? Number(chart.potassium) : undefined,
            creatinine: chart.creatinine ? Number(chart.creatinine) : undefined,
            hematocrit: chart.hematocrit ? Number(chart.hematocrit) : undefined,
            wbc: chart.wbc ? Number(chart.wbc) : undefined,
            gcs: chart.gcs ? Number(chart.gcs) : undefined,
            chronicHealthPoints: chart.chronicPoints ? Number(chart.chronicPoints) : 0,
          }),
        });
      }
      setNotice(`${kind} charted`);
      await loadFlowsheet();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to chart');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('ICU')}
        description={t('Flowsheet, charting and the critical-alert queue.')}
        actions={
          <Button variant="outline" onClick={() => void loadAlerts()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Critical alerts</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Kind')}</TableHead>
                <TableHead>{t('Message')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {alerts.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No alerts.</TableCell>
                </TableRow>
              ) : null}
              {alerts.map((alert) => (
                <TableRow key={alert.id}>
                  <TableCell>{names[alert.patientId] ?? alert.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{alert.alertType ?? alert.kind ?? '—'}</TableCell>
                  <TableCell>{alert.message ?? '—'}</TableCell>
                  <TableCell>
                    <Badge variant={alertTone(alert.status)}>{alert.status}</Badge>
                  </TableCell>
                  <TableCell>
                    {alert.status !== 'acknowledged' ? (
                      <Can anyOf="icu:write:icu">
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => void acknowledge(alert)}>
                          {t('Acknowledge')}
                        </Button>
                      </Can>
                    ) : null}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Patient')}</h2>
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
            <div style={{ flex: 1, minWidth: 220 }}>
              <Input label={t('Patient search')} value={query} onChange={(e) => setQuery(e.target.value)} placeholder={t('Name, MRN or phone')} />
            </div>
            <Button variant="outline" onClick={() => void searchPatients()}>
              {t('Search')}
            </Button>
            {patient ? <Badge variant="information">{fullName(patient)}</Badge> : null}
          </div>
          {results.length > 0 ? (
            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 10 }}>
              {results.map((p) => (
                <Button key={p.id} variant={patient?.id === p.id ? 'primary' : 'outline'} onClick={() => setPatient(p)}>
                  {fullName(p)} · {p.mrn ?? p.id.slice(0, 8)}
                </Button>
              ))}
            </div>
          ) : null}
        </ContentPanel>

        {patient ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Flowsheet</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Hour</TableHead>
                    <TableHead>{t('BP')}</TableHead>
                    <TableHead>{t('HR')}</TableHead>
                    <TableHead>{t('SpO2')}</TableHead>
                    <TableHead>{t('Ventilation')}</TableHead>
                    <TableHead>Infusions</TableHead>
                    <TableHead>In / Out / Net</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {flowsheet.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>No charted data.</TableCell>
                    </TableRow>
                  ) : null}
                  {flowsheet.map((row) => (
                    <TableRow key={row.hourStart}>
                      <TableCell>{new Date(row.hourStart).toLocaleTimeString()}</TableCell>
                      <TableCell>{row.vitals?.systolic ? `${row.vitals.systolic}/${row.vitals.diastolic ?? '—'}` : '—'}</TableCell>
                      <TableCell>{row.vitals?.heartRate ?? '—'}</TableCell>
                      <TableCell>{row.vitals?.oxygenSaturation ?? '—'}</TableCell>
                      <TableCell>{row.ventilation ? `${row.ventilation.mode ?? ''} FiO2 ${row.ventilation.fio2Percent ?? '—'}` : '—'}</TableCell>
                      <TableCell>{row.infusions.map((i) => `${i.drugName} ${i.rateMlPerHour ?? ''}`).join(', ') || '—'}</TableCell>
                      <TableCell>
                        {row.inputMl} / {row.outputMl} / {row.netMl}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Chart')}</h2>
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                <div style={{ width: 170 }}>
                  <Select label={t('Type')} value={kind} onChange={(e) => setKind(e.target.value)}>
                    <option value="vitals">{t('Vitals')}</option>
                    <option value="fluid">Fluid balance</option>
                    <option value="ventilation">{t('Ventilation')}</option>
                    <option value="infusion">{t('Infusion')}</option>
                    <option value="severity">SOFA severity score</option>
                    <option value="apache">APACHE II score</option>
                  </Select>
                </div>
                {kind === 'vitals' ? (
                  <>
                    <Input label={t('Systolic')} type="number" value={chart.systolic} onChange={(e) => setChart({ ...chart, systolic: e.target.value })} />
                    <Input label={t('Diastolic')} type="number" value={chart.diastolic} onChange={(e) => setChart({ ...chart, diastolic: e.target.value })} />
                    <Input label={t('Heart rate')} type="number" value={chart.heartRate} onChange={(e) => setChart({ ...chart, heartRate: e.target.value })} />
                    <Input label={t('SpO2')} type="number" value={chart.spo2} onChange={(e) => setChart({ ...chart, spo2: e.target.value })} />
                  </>
                ) : null}
                {kind === 'fluid' ? (
                  <>
                    <Input label="Input ml" type="number" value={chart.inputMl} onChange={(e) => setChart({ ...chart, inputMl: e.target.value })} />
                    <Input label="Output ml" type="number" value={chart.outputMl} onChange={(e) => setChart({ ...chart, outputMl: e.target.value })} />
                  </>
                ) : null}
                {kind === 'ventilation' ? (
                  <>
                    <Input label={t('Mode')} value={chart.mode} onChange={(e) => setChart({ ...chart, mode: e.target.value })} />
                    <Input label={t('FiO2')} type="number" value={chart.fio2} onChange={(e) => setChart({ ...chart, fio2: e.target.value })} />
                    <Input label={t('PEEP')} type="number" value={chart.peep} onChange={(e) => setChart({ ...chart, peep: e.target.value })} />
                  </>
                ) : null}
                {kind === 'infusion' ? (
                  <>
                    <Input label={t('Drug')} value={chart.drugName} onChange={(e) => setChart({ ...chart, drugName: e.target.value })} />
                    <Input label="Rate ml/h" type="number" value={chart.rate} onChange={(e) => setChart({ ...chart, rate: e.target.value })} />
                  </>
                ) : null}
                {kind === 'severity' ? (
                  <>
                    <Input label="PaO2" type="number" value={chart.pao2} onChange={(e) => setChart({ ...chart, pao2: e.target.value })} />
                    <Input
                      label="FiO2 (fraction)"
                      type="number"
                      step="0.01"
                      value={chart.severityFio2}
                      onChange={(e) => setChart({ ...chart, severityFio2: e.target.value })}
                    />
                    <Input label="Platelets" type="number" value={chart.platelets} onChange={(e) => setChart({ ...chart, platelets: e.target.value })} />
                    <Input label="Bilirubin" type="number" step="0.1" value={chart.bilirubin} onChange={(e) => setChart({ ...chart, bilirubin: e.target.value })} />
                    <Input label="MAP" type="number" value={chart.map} onChange={(e) => setChart({ ...chart, map: e.target.value })} />
                    <Input label="GCS" type="number" value={chart.gcs} onChange={(e) => setChart({ ...chart, gcs: e.target.value })} />
                    <Input label="Creatinine" type="number" step="0.1" value={chart.creatinine} onChange={(e) => setChart({ ...chart, creatinine: e.target.value })} />
                    <Select label="Vasopressor" value={chart.vasopressor} onChange={(e) => setChart({ ...chart, vasopressor: e.target.value })}>
                      <option value="">{t('None')}</option>
                      <option value="low">{t('Low')}</option>
                      <option value="moderate">{t('Moderate')}</option>
                      <option value="high">{t('High')}</option>
                    </Select>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 14 }}>
                      <input
                        type="checkbox"
                        checked={chart.ventilated}
                        onChange={(e) => setChart({ ...chart, ventilated: e.target.checked })}
                      />
                      Ventilated
                    </label>
                  </>
                ) : null}
                {kind === 'apache' ? (
                  <>
                    <Input label="Age (years)" type="number" value={chart.ageYears} onChange={(e) => setChart({ ...chart, ageYears: e.target.value })} />
                    <Input label="APACHE temperature" type="number" step="0.1" value={chart.apacheTemp} onChange={(e) => setChart({ ...chart, apacheTemp: e.target.value })} />
                    <Input label="APACHE MAP" type="number" value={chart.apacheMap} onChange={(e) => setChart({ ...chart, apacheMap: e.target.value })} />
                    <Input label="APACHE HR" type="number" value={chart.apacheHr} onChange={(e) => setChart({ ...chart, apacheHr: e.target.value })} />
                    <Input label="APACHE RR" type="number" value={chart.apacheRr} onChange={(e) => setChart({ ...chart, apacheRr: e.target.value })} />
                    <Input label="APACHE pH" type="number" step="0.01" value={chart.apachePh} onChange={(e) => setChart({ ...chart, apachePh: e.target.value })} />
                    <Input label="APACHE sodium" type="number" value={chart.sodium} onChange={(e) => setChart({ ...chart, sodium: e.target.value })} />
                    <Input label="APACHE potassium" type="number" step="0.1" value={chart.potassium} onChange={(e) => setChart({ ...chart, potassium: e.target.value })} />
                    <Input label="APACHE hematocrit" type="number" step="0.1" value={chart.hematocrit} onChange={(e) => setChart({ ...chart, hematocrit: e.target.value })} />
                    <Input label="APACHE WBC" type="number" step="0.1" value={chart.wbc} onChange={(e) => setChart({ ...chart, wbc: e.target.value })} />
                    <Input label="APACHE GCS" type="number" value={chart.gcs} onChange={(e) => setChart({ ...chart, gcs: e.target.value })} />
                    <Input label="APACHE creatinine" type="number" step="0.1" value={chart.creatinine} onChange={(e) => setChart({ ...chart, creatinine: e.target.value })} />
                    <Input label="APACHE PaO2" type="number" value={chart.pao2} onChange={(e) => setChart({ ...chart, pao2: e.target.value })} />
                    <Input label="APACHE FiO2 (fraction)" type="number" step="0.01" value={chart.severityFio2} onChange={(e) => setChart({ ...chart, severityFio2: e.target.value })} />
                    <Select label="Chronic health points" value={chart.chronicPoints} onChange={(e) => setChart({ ...chart, chronicPoints: e.target.value })}>
                      <option value="0">0 - none</option>
                      <option value="2">2 - elective post-op</option>
                      <option value="5">5 - non-operative / emergency</option>
                    </Select>
                  </>
                ) : null}
                <Can anyOf="icu:write:icu">
                  <Button loading={busy} onClick={() => void saveChart()}>
                    {t('Chart')}
                  </Button>
                </Can>
              </div>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>SOFA / APACHE II trend</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Recorded</TableHead>
                    <TableHead>Score</TableHead>
                    <TableHead>Total</TableHead>
                    <TableHead>Risk of death %</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {!severityTrend || (severityTrend.sofa.length === 0 && severityTrend.apache.length === 0) ? (
                    <TableRow>
                      <TableCell colSpan={4}>No severity scores recorded.</TableCell>
                    </TableRow>
                  ) : null}
                  {severityTrend?.sofa.map((row) => (
                    <TableRow key={`sofa-${row.id}`}>
                      <TableCell>{row.recordedAt ? new Date(row.recordedAt).toLocaleString() : '-'}</TableCell>
                      <TableCell>SOFA</TableCell>
                      <TableCell>{row.total}</TableCell>
                      <TableCell>-</TableCell>
                    </TableRow>
                  ))}
                  {severityTrend?.apache.map((row) => (
                    <TableRow key={`apache-${row.id}`}>
                      <TableCell>{row.recordedAt ? new Date(row.recordedAt).toLocaleString() : '-'}</TableCell>
                      <TableCell>APACHE II</TableCell>
                      <TableCell>{row.total}</TableCell>
                      <TableCell>{row.riskOfDeathPercent ?? '-'}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Critical result escalation</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>Test</TableHead>
                <TableHead>Result</TableHead>
                <TableHead>Criticality</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {criticalResults.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No critical results.</TableCell>
                </TableRow>
              ) : null}
              {criticalResults.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{names[row.patientId] ?? row.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{row.testName}</TableCell>
                  <TableCell>{row.resultValue ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant="critical">{row.criticality}</Badge>
                  </TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'ACKNOWLEDGED' ? 'success' : 'warning'}>
                      {row.status} (L{row.escalatedLevel})
                    </Badge>
                  </TableCell>
                  <TableCell>
                    {row.status !== 'ACKNOWLEDGED' ? (
                      <Can anyOf="clinicalsafety:write:clinicalsafety">
                        <div style={{ display: 'flex', gap: 6 }}>
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void escalateCriticalResult(row)}>
                            Escalate
                          </Button>
                          <Button size="sm" disabled={busy} onClick={() => void acknowledgeCriticalResult(row)}>
                            Acknowledge result
                          </Button>
                        </div>
                      </Can>
                    ) : null}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Code blue / rapid response log</h2>
          <Can anyOf="icu:write:icu">
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
              <Select label="Code event type" value={codeForm.eventType} onChange={(e) => setCodeForm({ ...codeForm, eventType: e.target.value })}>
                <option value="CODE_BLUE">Code blue</option>
                <option value="RAPID_RESPONSE">Rapid response</option>
                <option value="CODE_STROKE">Code stroke</option>
                <option value="CODE_SEPSIS">Code sepsis</option>
              </Select>
              <Input label="Code event location" value={codeForm.location} onChange={(e) => setCodeForm({ ...codeForm, location: e.target.value })} />
              <Input label="Code team lead" value={codeForm.teamLead} onChange={(e) => setCodeForm({ ...codeForm, teamLead: e.target.value })} />
              <Button loading={busy} onClick={() => void createCodeEvent()}>
                Log code event
              </Button>
            </div>
          </Can>
          <div style={{ height: 10 }} />
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Type</TableHead>
                <TableHead>Location</TableHead>
                <TableHead>Called</TableHead>
                <TableHead>Lead</TableHead>
                <TableHead>Status</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {codeEvents.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No code team events logged.</TableCell>
                </TableRow>
              ) : null}
              {codeEvents.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.eventType}</TableCell>
                  <TableCell>{row.location ?? '-'}</TableCell>
                  <TableCell>{row.calledAt ? new Date(row.calledAt).toLocaleString() : '-'}</TableCell>
                  <TableCell>{row.teamLead ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'resolved' ? 'success' : 'critical'}>{row.status}</Badge>
                  </TableCell>
                  <TableCell>
                    {row.status !== 'resolved' ? (
                      <Can anyOf="icu:write:icu">
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => void resolveCodeEvent(row)}>
                          Resolve event
                        </Button>
                      </Can>
                    ) : null}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>
      </Stack>
    </div>
  );
}
