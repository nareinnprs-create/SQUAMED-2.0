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
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const loadAlerts = useCallback(async () => {
    try {
      const rows = await apiFetch<Alert[]>('/icu/alerts').catch(() => [] as Alert[]);
      setAlerts(rows ?? []);
    } catch {
      setAlerts([]);
    }
  }, [apiFetch]);

  const loadFlowsheet = useCallback(async () => {
    if (!patient) return setFlowsheet([]);
    try {
      setFlowsheet((await apiFetch<FlowsheetRow[]>(`/icu/patients/${patient.id}/flowsheet`)) ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the flowsheet');
    }
  }, [apiFetch, patient]);

  useEffect(() => {
    void loadAlerts();
    const timer = setInterval(() => void loadAlerts(), 15000);
    return () => clearInterval(timer);
  }, [loadAlerts]);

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
  });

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
      } else {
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
                    <option value="severity">Severity score</option>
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
                <Can anyOf="icu:write:icu">
                  <Button loading={busy} onClick={() => void saveChart()}>
                    {t('Chart')}
                  </Button>
                </Can>
              </div>
            </ContentPanel>
          </>
        ) : null}
      </Stack>
    </div>
  );
}
