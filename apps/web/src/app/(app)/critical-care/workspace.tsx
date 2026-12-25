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

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
type TabKey = 'flowsheets' | 'ventilator' | 'infusions' | 'news' | 'codeblue';

interface Summary {
  flowsheetsToday: number;
  highNewsOpen: number;
  runningInfusions: number;
  codeBlueEventsToday: number;
  ventilatorRecordsToday: number;
}

interface FlowSheet {
  id: string;
  patientId: string;
  shift: string;
  recordedAt: string;
  gcs: number | null;
  mapMmhg: number | null;
  heartRate: number | null;
  spo2: number | null;
  respiratoryRate: number | null;
  temperatureC: number | null;
  urineOutputMl: number | null;
  fluidBalanceMl: number | null;
  notes: string | null;
}

interface Ventilator {
  id: string;
  patientId: string;
  mode: string;
  fio2Pct: number | null;
  peepCmh2o: number | null;
  tidalVolumeMl: number | null;
  respiratoryRate: number | null;
  plateauPressure: number | null;
  spo2: number | null;
  recordedAt: string;
  notes: string | null;
}

interface Infusion {
  id: string;
  patientId: string;
  drugName: string;
  dose: string | null;
  unit: string | null;
  rateMlHr: number | null;
  startTime: string;
  endTime: string | null;
  status: string;
  notes: string | null;
}

interface NewsScore {
  id: string;
  patientId: string;
  score: number;
  riskLevel: string;
  triggers: unknown;
  recordedAt: string;
  acknowledged: boolean;
  notes: string | null;
}

interface CodeBlue {
  id: string;
  patientId: string | null;
  location: string;
  calledAt: string;
  arrivedAt: string | null;
  roscAt: string | null;
  outcome: string;
  teamLead: string | null;
  notes: string | null;
}

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

const TABS: { key: TabKey; label: string }[] = [
  { key: 'flowsheets', label: 'Flowsheets' },
  { key: 'ventilator', label: 'Ventilator' },
  { key: 'infusions', label: 'Infusions' },
  { key: 'news', label: 'NEWS/MEWS' },
  { key: 'codeblue', label: 'Code blue' },
];

const WRITE_PERM = 'criticalcare:write:flow';

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

const num = (value: string) => (value.trim() ? Number(value) : undefined);

function riskTone(level: string): BadgeVariant {
  if (level === 'HIGH') return 'critical';
  if (level === 'MEDIUM') return 'warning';
  return 'success';
}

function outcomeTone(outcome: string): BadgeVariant {
  if (outcome === 'ROSC') return 'success';
  if (outcome === 'DECEASED') return 'neutral';
  return 'critical';
}

function triggersLabel(triggers: unknown): string {
  if (Array.isArray(triggers)) return triggers.map((item) => String(item)).join(', ') || '-';
  if (typeof triggers === 'string') return triggers;
  return '-';
}

const emptyFlow = {
  patientId: '',
  shift: 'MORNING',
  gcs: '',
  mapMmhg: '',
  heartRate: '',
  spo2: '',
  respiratoryRate: '',
  temperatureC: '',
  urineOutputMl: '',
  fluidBalanceMl: '',
  notes: '',
};

const emptyVent = {
  patientId: '',
  mode: 'SIMV',
  fio2Pct: '',
  peepCmh2o: '',
  tidalVolumeMl: '',
  respiratoryRate: '',
  plateauPressure: '',
  spo2: '',
  notes: '',
};

const emptyInfusion = { patientId: '', drugName: '', dose: '', unit: 'mg', rateMlHr: '', notes: '' };
const emptyNews = { patientId: '', score: '', triggers: '', notes: '' };
const emptyCodeBlue = { patientId: '', location: 'ICU', teamLead: '', notes: '' };

/**
 * Critical Care depth: ICU flowsheets, ventilator charting, infusions, NEWS/MEWS and code blue.
 */
export function CriticalCareWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<TabKey>('flowsheets');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [flowsheets, setFlowsheets] = useState<FlowSheet[]>([]);
  const [ventilators, setVentilators] = useState<Ventilator[]>([]);
  const [infusions, setInfusions] = useState<Infusion[]>([]);
  const [news, setNews] = useState<NewsScore[]>([]);
  const [codeBlues, setCodeBlues] = useState<CodeBlue[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [flowForm, setFlowForm] = useState(emptyFlow);
  const [ventForm, setVentForm] = useState(emptyVent);
  const [infusionForm, setInfusionForm] = useState(emptyInfusion);
  const [newsForm, setNewsForm] = useState(emptyNews);
  const [codeBlueForm, setCodeBlueForm] = useState(emptyCodeBlue);

  const load = useCallback(async () => {
    try {
      const [summaryView, flowList, ventList, infusionList, newsList, codeBlueList] = await Promise.all([
        apiFetch<Summary>('/critical-care/summary').catch(() => null),
        apiFetch<FlowSheet[]>('/critical-care/flowsheets').catch(() => [] as FlowSheet[]),
        apiFetch<Ventilator[]>('/critical-care/ventilators').catch(() => [] as Ventilator[]),
        apiFetch<Infusion[]>('/critical-care/infusions').catch(() => [] as Infusion[]),
        apiFetch<NewsScore[]>('/critical-care/news').catch(() => [] as NewsScore[]),
        apiFetch<CodeBlue[]>('/critical-care/code-blue').catch(() => [] as CodeBlue[]),
      ]);
      setSummary(summaryView ?? null);
      setFlowsheets(flowList ?? []);
      setVentilators(ventList ?? []);
      setInfusions(infusionList ?? []);
      setNews(newsList ?? []);
      setCodeBlues(codeBlueList ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load critical care data');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  useRealtimeRefresh(['criticalcare'], load);

  useEffect(() => {
    const ids = [
      ...new Set([
        ...flowsheets.map((r) => r.patientId),
        ...ventilators.map((r) => r.patientId),
        ...infusions.map((r) => r.patientId),
        ...news.map((r) => r.patientId),
        ...codeBlues.map((r) => r.patientId).filter((id): id is string => Boolean(id)),
      ]),
    ].filter((id) => id && names[id] === undefined);
    if (ids.length === 0) return;
    let cancelled = false;
    void Promise.all(
      ids.slice(0, 25).map((id) =>
        apiFetch<PatientSummary>(`/patients/${id}`)
          .then((p) => [id, fullName(p) || id.slice(0, 8)] as const)
          .catch(() => [id, id.slice(0, 8)] as const),
      ),
    ).then((pairs) => {
      if (!cancelled) setNames((current) => ({ ...current, ...Object.fromEntries(pairs) }));
    });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, flowsheets, ventilators, infusions, news, codeBlues, names]);

  const patientLabel = (patientId: string | null) => (patientId ? names[patientId] ?? patientId.slice(0, 8) : '-');

  async function saveFlowSheet() {
    if (!flowForm.patientId.trim()) return setError('Patient ID is required.');
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/critical-care/flowsheets', {
        method: 'POST',
        body: JSON.stringify({
          patientId: flowForm.patientId.trim(),
          shift: flowForm.shift,
          gcs: num(flowForm.gcs),
          mapMmhg: num(flowForm.mapMmhg),
          heartRate: num(flowForm.heartRate),
          spo2: num(flowForm.spo2),
          respiratoryRate: num(flowForm.respiratoryRate),
          temperatureC: num(flowForm.temperatureC),
          urineOutputMl: num(flowForm.urineOutputMl),
          fluidBalanceMl: num(flowForm.fluidBalanceMl),
          notes: flowForm.notes.trim() || undefined,
        }),
      });
      setFlowForm(emptyFlow);
      setNotice('Flowsheet recorded');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record the flowsheet');
    } finally {
      setBusy(false);
    }
  }

  async function saveVentilator() {
    if (!ventForm.patientId.trim()) return setError('Patient ID is required.');
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/critical-care/ventilators', {
        method: 'POST',
        body: JSON.stringify({
          patientId: ventForm.patientId.trim(),
          mode: ventForm.mode,
          fio2Pct: num(ventForm.fio2Pct),
          peepCmh2o: num(ventForm.peepCmh2o),
          tidalVolumeMl: num(ventForm.tidalVolumeMl),
          respiratoryRate: num(ventForm.respiratoryRate),
          plateauPressure: num(ventForm.plateauPressure),
          spo2: num(ventForm.spo2),
          notes: ventForm.notes.trim() || undefined,
        }),
      });
      setVentForm(emptyVent);
      setNotice('Ventilator record saved');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save the ventilator record');
    } finally {
      setBusy(false);
    }
  }

  async function startInfusion() {
    if (!infusionForm.patientId.trim() || !infusionForm.drugName.trim()) {
      return setError('Patient ID and drug name are required.');
    }
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/critical-care/infusions', {
        method: 'POST',
        body: JSON.stringify({
          patientId: infusionForm.patientId.trim(),
          drugName: infusionForm.drugName.trim(),
          dose: infusionForm.dose.trim() || undefined,
          unit: infusionForm.unit.trim() || undefined,
          rateMlHr: num(infusionForm.rateMlHr),
          notes: infusionForm.notes.trim() || undefined,
        }),
      });
      setInfusionForm(emptyInfusion);
      setNotice('Infusion started');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to start the infusion');
    } finally {
      setBusy(false);
    }
  }

  async function stopInfusion(row: Infusion) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/critical-care/infusions/${row.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status: 'STOPPED' }),
      });
      setNotice(`${row.drugName} stopped`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to stop the infusion');
    } finally {
      setBusy(false);
    }
  }

  async function recordNews() {
    if (!newsForm.patientId.trim() || !newsForm.score.trim()) {
      return setError('Patient ID and NEWS score are required.');
    }
    setBusy(true);
    setError(null);
    try {
      const triggers = newsForm.triggers
        .split(',')
        .map((item) => item.trim())
        .filter(Boolean);
      await apiFetch('/critical-care/news', {
        method: 'POST',
        body: JSON.stringify({
          patientId: newsForm.patientId.trim(),
          score: Number(newsForm.score),
          triggers,
          notes: newsForm.notes.trim() || undefined,
        }),
      });
      setNewsForm(emptyNews);
      setNotice('NEWS score recorded');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record the NEWS score');
    } finally {
      setBusy(false);
    }
  }

  async function acknowledgeNews(row: NewsScore) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/critical-care/news/${row.id}/acknowledge`, { method: 'PATCH', body: '{}' });
      setNotice('NEWS score acknowledged');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to acknowledge the NEWS score');
    } finally {
      setBusy(false);
    }
  }

  async function callCodeBlue() {
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/critical-care/code-blue', {
        method: 'POST',
        body: JSON.stringify({
          patientId: codeBlueForm.patientId.trim() || undefined,
          location: codeBlueForm.location.trim() || 'ICU',
          teamLead: codeBlueForm.teamLead.trim() || undefined,
          notes: codeBlueForm.notes.trim() || undefined,
        }),
      });
      setCodeBlueForm(emptyCodeBlue);
      setNotice('Code blue event logged');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to log the code blue event');
    } finally {
      setBusy(false);
    }
  }

  async function updateCodeBlue(row: CodeBlue, outcome: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/critical-care/code-blue/${row.id}`, {
        method: 'PATCH',
        body: JSON.stringify({
          outcome,
          arrivedAt: row.arrivedAt ?? new Date().toISOString(),
          roscAt: outcome === 'ROSC' ? new Date().toISOString() : undefined,
        }),
      });
      setNotice(`Code blue marked ${outcome}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update the code blue event');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Critical Care')}
        description={t('ICU flowsheets, ventilation, infusions, NEWS/MEWS and code blue.')}
        actions={
          <Button variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 12 }}>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Flowsheets today')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.flowsheetsToday ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('High NEWS open')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.highNewsOpen ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Running infusions')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.runningInfusions ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Code blue today')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.codeBlueEventsToday ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Ventilator records today')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.ventilatorRecordsToday ?? 0}</div>
          </ContentPanel>
        </div>

        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
          {TABS.map((entry) => (
            <Button
              key={entry.key}
              size="sm"
              variant={tab === entry.key ? 'primary' : 'outline'}
              onClick={() => setTab(entry.key)}
            >
              {t(entry.label)}
            </Button>
          ))}
        </div>

        {tab === 'flowsheets' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record ICU flowsheet')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={flowForm.patientId} onChange={(e) => setFlowForm({ ...flowForm, patientId: e.target.value })} />
                  <Select label={t('Shift')} value={flowForm.shift} onChange={(e) => setFlowForm({ ...flowForm, shift: e.target.value })}>
                    <option value="MORNING">{t('Morning')}</option>
                    <option value="EVENING">{t('Evening')}</option>
                    <option value="NIGHT">{t('Night')}</option>
                  </Select>
                  <Input label={t('GCS')} type="number" value={flowForm.gcs} onChange={(e) => setFlowForm({ ...flowForm, gcs: e.target.value })} />
                  <Input label={t('MAP')} type="number" value={flowForm.mapMmhg} onChange={(e) => setFlowForm({ ...flowForm, mapMmhg: e.target.value })} />
                  <Input label={t('Heart rate')} type="number" value={flowForm.heartRate} onChange={(e) => setFlowForm({ ...flowForm, heartRate: e.target.value })} />
                  <Input label={t('SpO2')} type="number" value={flowForm.spo2} onChange={(e) => setFlowForm({ ...flowForm, spo2: e.target.value })} />
                  <Input label={t('Respiratory rate')} type="number" value={flowForm.respiratoryRate} onChange={(e) => setFlowForm({ ...flowForm, respiratoryRate: e.target.value })} />
                  <Input label={t('Temperature C')} type="number" step="0.1" value={flowForm.temperatureC} onChange={(e) => setFlowForm({ ...flowForm, temperatureC: e.target.value })} />
                  <Input label={t('Urine output ml')} type="number" value={flowForm.urineOutputMl} onChange={(e) => setFlowForm({ ...flowForm, urineOutputMl: e.target.value })} />
                  <Input label={t('Fluid balance ml')} type="number" value={flowForm.fluidBalanceMl} onChange={(e) => setFlowForm({ ...flowForm, fluidBalanceMl: e.target.value })} />
                  <Input label={t('Notes')} value={flowForm.notes} onChange={(e) => setFlowForm({ ...flowForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveFlowSheet()}>
                    {t('Save flowsheet')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Flowsheets')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Shift')}</TableHead>
                    <TableHead>{t('Recorded')}</TableHead>
                    <TableHead>{t('GCS / MAP')}</TableHead>
                    <TableHead>{t('HR / RR / SpO2')}</TableHead>
                    <TableHead>{t('Temp')}</TableHead>
                    <TableHead>{t('Urine / Balance')}</TableHead>
                    <TableHead>{t('Notes')}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {flowsheets.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={8}>{t('No flowsheets recorded.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {flowsheets.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{patientLabel(row.patientId)}</TableCell>
                      <TableCell>
                        <Badge variant="information">{row.shift}</Badge>
                      </TableCell>
                      <TableCell>{new Date(row.recordedAt).toLocaleString()}</TableCell>
                      <TableCell>
                        {row.gcs ?? '-'} / {row.mapMmhg ?? '-'}
                      </TableCell>
                      <TableCell>
                        {row.heartRate ?? '-'} / {row.respiratoryRate ?? '-'} / {row.spo2 ?? '-'}
                      </TableCell>
                      <TableCell>{row.temperatureC ?? '-'}</TableCell>
                      <TableCell>
                        {row.urineOutputMl ?? '-'} / {row.fluidBalanceMl ?? '-'}
                      </TableCell>
                      <TableCell>{row.notes ?? '-'}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'ventilator' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record ventilator settings')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={ventForm.patientId} onChange={(e) => setVentForm({ ...ventForm, patientId: e.target.value })} />
                  <Input label={t('Mode')} value={ventForm.mode} onChange={(e) => setVentForm({ ...ventForm, mode: e.target.value })} />
                  <Input label={t('FiO2 %')} type="number" value={ventForm.fio2Pct} onChange={(e) => setVentForm({ ...ventForm, fio2Pct: e.target.value })} />
                  <Input label={t('PEEP cmH2O')} type="number" step="0.5" value={ventForm.peepCmh2o} onChange={(e) => setVentForm({ ...ventForm, peepCmh2o: e.target.value })} />
                  <Input label={t('Tidal volume ml')} type="number" value={ventForm.tidalVolumeMl} onChange={(e) => setVentForm({ ...ventForm, tidalVolumeMl: e.target.value })} />
                  <Input label={t('Respiratory rate')} type="number" value={ventForm.respiratoryRate} onChange={(e) => setVentForm({ ...ventForm, respiratoryRate: e.target.value })} />
                  <Input label={t('Plateau pressure')} type="number" step="0.1" value={ventForm.plateauPressure} onChange={(e) => setVentForm({ ...ventForm, plateauPressure: e.target.value })} />
                  <Input label={t('SpO2')} type="number" value={ventForm.spo2} onChange={(e) => setVentForm({ ...ventForm, spo2: e.target.value })} />
                  <Input label={t('Notes')} value={ventForm.notes} onChange={(e) => setVentForm({ ...ventForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveVentilator()}>
                    {t('Save ventilator')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Ventilator records')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Mode')}</TableHead>
                    <TableHead>FiO2 / PEEP</TableHead>
                    <TableHead>{t('TV / RR')}</TableHead>
                    <TableHead>{t('Plateau / SpO2')}</TableHead>
                    <TableHead>{t('Recorded')}</TableHead>
                    <TableHead>{t('Notes')}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {ventilators.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No ventilator records.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {ventilators.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{patientLabel(row.patientId)}</TableCell>
                      <TableCell>{row.mode}</TableCell>
                      <TableCell>
                        {row.fio2Pct ?? '-'} / {row.peepCmh2o ?? '-'}
                      </TableCell>
                      <TableCell>
                        {row.tidalVolumeMl ?? '-'} / {row.respiratoryRate ?? '-'}
                      </TableCell>
                      <TableCell>
                        {row.plateauPressure ?? '-'} / {row.spo2 ?? '-'}
                      </TableCell>
                      <TableCell>{new Date(row.recordedAt).toLocaleString()}</TableCell>
                      <TableCell>{row.notes ?? '-'}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'infusions' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Start infusion')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={infusionForm.patientId} onChange={(e) => setInfusionForm({ ...infusionForm, patientId: e.target.value })} />
                  <Input label={t('Drug name')} value={infusionForm.drugName} onChange={(e) => setInfusionForm({ ...infusionForm, drugName: e.target.value })} />
                  <Input label={t('Dose')} value={infusionForm.dose} onChange={(e) => setInfusionForm({ ...infusionForm, dose: e.target.value })} />
                  <Input label={t('Unit')} value={infusionForm.unit} onChange={(e) => setInfusionForm({ ...infusionForm, unit: e.target.value })} />
                  <Input label={t('Rate ml/hr')} type="number" value={infusionForm.rateMlHr} onChange={(e) => setInfusionForm({ ...infusionForm, rateMlHr: e.target.value })} />
                  <Input label={t('Notes')} value={infusionForm.notes} onChange={(e) => setInfusionForm({ ...infusionForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void startInfusion()}>
                    {t('Start infusion')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Infusions')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Drug')}</TableHead>
                    <TableHead>{t('Dose')}</TableHead>
                    <TableHead>{t('Rate ml/hr')}</TableHead>
                    <TableHead>{t('Started')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {infusions.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No infusions.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {infusions.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{patientLabel(row.patientId)}</TableCell>
                      <TableCell>{row.drugName}</TableCell>
                      <TableCell>
                        {[row.dose, row.unit].filter(Boolean).join(' ') || '-'}
                      </TableCell>
                      <TableCell>{row.rateMlHr ?? '-'}</TableCell>
                      <TableCell>{new Date(row.startTime).toLocaleString()}</TableCell>
                      <TableCell>
                        <Badge variant={row.status === 'RUNNING' ? 'success' : 'neutral'}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        {row.status === 'RUNNING' ? (
                          <Can anyOf={WRITE_PERM}>
                            <Button size="sm" variant="outline" disabled={busy} onClick={() => void stopInfusion(row)}>
                              {t('Stop')}
                            </Button>
                          </Can>
                        ) : null}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'news' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record NEWS/MEWS')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={newsForm.patientId} onChange={(e) => setNewsForm({ ...newsForm, patientId: e.target.value })} />
                  <Input label={t('NEWS score')} type="number" value={newsForm.score} onChange={(e) => setNewsForm({ ...newsForm, score: e.target.value })} />
                  <Input label={t('Triggers')} value={newsForm.triggers} onChange={(e) => setNewsForm({ ...newsForm, triggers: e.target.value })} placeholder="SpO2 low, HR high" />
                  <Input label={t('Notes')} value={newsForm.notes} onChange={(e) => setNewsForm({ ...newsForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void recordNews()}>
                    {t('Record NEWS')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>NEWS/MEWS</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Score')}</TableHead>
                    <TableHead>{t('Risk')}</TableHead>
                    <TableHead>{t('Triggers')}</TableHead>
                    <TableHead>{t('Recorded')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {news.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No NEWS scores.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {news.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{patientLabel(row.patientId)}</TableCell>
                      <TableCell>{row.score}</TableCell>
                      <TableCell>
                        <Badge variant={riskTone(row.riskLevel)}>{row.riskLevel}</Badge>
                      </TableCell>
                      <TableCell>{triggersLabel(row.triggers)}</TableCell>
                      <TableCell>{new Date(row.recordedAt).toLocaleString()}</TableCell>
                      <TableCell>
                        <Badge variant={row.acknowledged ? 'success' : 'warning'}>
                          {row.acknowledged ? t('Acknowledged') : t('Open')}
                        </Badge>
                      </TableCell>
                      <TableCell>
                        {!row.acknowledged ? (
                          <Can anyOf={WRITE_PERM}>
                            <Button size="sm" variant="outline" disabled={busy} onClick={() => void acknowledgeNews(row)}>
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
          </>
        ) : null}

        {tab === 'codeblue' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Log code blue')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={codeBlueForm.patientId} onChange={(e) => setCodeBlueForm({ ...codeBlueForm, patientId: e.target.value })} />
                  <Input label={t('Location')} value={codeBlueForm.location} onChange={(e) => setCodeBlueForm({ ...codeBlueForm, location: e.target.value })} />
                  <Input label={t('Team lead')} value={codeBlueForm.teamLead} onChange={(e) => setCodeBlueForm({ ...codeBlueForm, teamLead: e.target.value })} />
                  <Input label={t('Notes')} value={codeBlueForm.notes} onChange={(e) => setCodeBlueForm({ ...codeBlueForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void callCodeBlue()}>
                    {t('Call code blue')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Code blue events')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Location')}</TableHead>
                    <TableHead>{t('Called')}</TableHead>
                    <TableHead>{t('Team lead')}</TableHead>
                    <TableHead>{t('Outcome')}</TableHead>
                    <TableHead>{t('Notes')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {codeBlues.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No code blue events.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {codeBlues.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{patientLabel(row.patientId)}</TableCell>
                      <TableCell>{row.location}</TableCell>
                      <TableCell>{new Date(row.calledAt).toLocaleString()}</TableCell>
                      <TableCell>{row.teamLead ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={outcomeTone(row.outcome)}>{row.outcome}</Badge>
                      </TableCell>
                      <TableCell>{row.notes ?? '-'}</TableCell>
                      <TableCell>
                        {row.outcome === 'ONGOING' ? (
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              <Button size="sm" disabled={busy} onClick={() => void updateCodeBlue(row, 'ROSC')}>
                                {t('ROSC')}
                              </Button>
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateCodeBlue(row, 'DECEASED')}>
                                {t('Deceased')}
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
          </>
        ) : null}
      </Stack>
    </div>
  );
}
