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
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import type { PickerOption } from '@/components/pickers/types';
import { EntityPicker } from '@/components/ux/entity-picker';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const VENT_STATUSES = ['READY', 'NOT_READY', 'IN_PROGRESS', 'EXTUBATED'];

interface FlowSheet {
  id: string;
  patientId: string;
  admissionId: string | null;
  shift: string | null;
  gcs: number | null;
  mapMmhg: number | null;
  urineMl: number | null;
  fluidBalanceMl: number | null;
  notes: string | null;
  status: string;
  recordedAt: string | null;
}

interface VentWeaning {
  id: string;
  patientId: string;
  mode: string;
  fio2Pct: number | null;
  peepCmh2o: number | null;
  tidalVolumeMl: number | null;
  rsbi: number | null;
  weaningReadiness: string;
  status: string;
  assessedAt: string | null;
}

interface Infusion {
  id: string;
  patientId: string;
  drugName: string;
  rateMlHr: number;
  dose: string | null;
  pumpCode: string | null;
  status: string;
  startedAt: string | null;
  stoppedAt: string | null;
}

interface NewsScore {
  id: string;
  patientId: string;
  score: number;
  riskLevel: string;
  respiration: number | null;
  spo2: number | null;
  bpSys: number | null;
  pulse: number | null;
  temperature: number | null;
  consciousness: string | null;
  escalated: boolean;
  recordedAt: string | null;
}

interface CodeBlue {
  id: string;
  patientId: string | null;
  location: string;
  calledAt: string | null;
  teamLead: string | null;
  outcome: string | null;
  status: string;
  endedAt: string | null;
  notes: string | null;
}

interface TeleIcu {
  id: string;
  patientId: string;
  requestingHospital: string | null;
  specialistName: string | null;
  reason: string | null;
  status: string;
  requestedAt: string | null;
  respondedAt: string | null;
  notes: string | null;
}

interface DeviceTelemetry {
  id: string;
  patientId: string | null;
  deviceCode: string;
  deviceType: string;
  metricName: string;
  metricValue: number;
  unit: string | null;
  status: string;
  recordedAt: string | null;
}

interface Summary {
  flowsheets: number;
  activeVentilations: number;
  runningInfusions: number;
  escalatedNews: number;
  activeCodeBlue: number;
  pendingTeleIcu: number;
  deviceAlarms: number;
}

const emptyFlowSheetForm = {
  patientId: '',
  admissionId: '',
  shift: '',
  gcs: '',
  mapMmhg: '',
  urineMl: '',
  fluidBalanceMl: '',
  notes: '',
};
const emptyVentForm = {
  patientId: '',
  mode: '',
  fio2Pct: '',
  peepCmh2o: '',
  tidalVolumeMl: '',
  rsbi: '',
  weaningReadiness: 'IN_PROGRESS',
};
const emptyInfusionForm = { patientId: '', drugName: '', rateMlHr: '', dose: '', pumpCode: '' };
const emptyNewsForm = {
  patientId: '',
  score: '',
  respiration: '',
  spo2: '',
  bpSys: '',
  pulse: '',
  temperature: '',
  consciousness: '',
};
const emptyCodeBlueForm = { patientId: '', location: '', notes: '' };
const emptyTeleIcuForm = { patientId: '', requestingHospital: '', specialistName: '', reason: '', notes: '' };
const emptyDeviceForm = { patientId: '', deviceCode: '', deviceType: '', metricName: '', metricValue: '', unit: '' };

function numOrNull(value: string): number | null {
  return value.trim() === '' ? null : Number(value);
}

function PatientPickerField({
  apiFetch,
  label,
  value,
  onChange,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  label: string;
  value: string;
  onChange: (id: string) => void;
}) {
  const [selected, setSelected] = useState<PickerOption | null>(null);
  return (
    <EntityPicker
      apiFetch={apiFetch}
      kind="patients"
      label={label}
      value={selected && selected.id === value ? selected : null}
      onChange={(option) => {
        setSelected(option);
        onChange(option?.id ?? '');
      }}
    />
  );
}

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['READY', 'RUNNING', 'ONLINE', 'COMPLETED', 'OUTCOME_RECORDED', 'REVIEWED', 'SIGNED', 'LOW'].includes(upper)) return 'success';
  if (['NOT_READY', 'STOPPED', 'CANCELLED', 'OFFLINE', 'ALARM', 'HIGH'].includes(upper)) return 'critical';
  if (['IN_PROGRESS', 'PAUSED', 'REQUESTED', 'MEDIUM', 'RECORDED'].includes(upper)) return 'warning';
  if (['ACCEPTED', 'ENDED'].includes(upper)) return 'information';
  return 'neutral';
}

export function IcuOpsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('flowsheets');
  const [flowsheets, setFlowsheets] = useState<FlowSheet[]>([]);
  const [vents, setVents] = useState<VentWeaning[]>([]);
  const [infusions, setInfusions] = useState<Infusion[]>([]);
  const [news, setNews] = useState<NewsScore[]>([]);
  const [codeBlues, setCodeBlues] = useState<CodeBlue[]>([]);
  const [teleIcu, setTeleIcu] = useState<TeleIcu[]>([]);
  const [devices, setDevices] = useState<DeviceTelemetry[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [flowForm, setFlowForm] = useState(emptyFlowSheetForm);
  const [ventForm, setVentForm] = useState(emptyVentForm);
  const [infusionForm, setInfusionForm] = useState(emptyInfusionForm);
  const [newsForm, setNewsForm] = useState(emptyNewsForm);
  const [codeBlueForm, setCodeBlueForm] = useState(emptyCodeBlueForm);
  const [teleIcuForm, setTeleIcuForm] = useState(emptyTeleIcuForm);
  const [deviceForm, setDeviceForm] = useState(emptyDeviceForm);

  const load = useCallback(async () => {
    try {
      const [fs, vw, inf, ns, cb, ti, dev, sum] = await Promise.all([
        apiFetch<FlowSheet[]>('/icu-ops/flowsheets').catch(() => [] as FlowSheet[]),
        apiFetch<VentWeaning[]>('/icu-ops/vent-weaning').catch(() => [] as VentWeaning[]),
        apiFetch<Infusion[]>('/icu-ops/infusions').catch(() => [] as Infusion[]),
        apiFetch<NewsScore[]>('/icu-ops/news-scores').catch(() => [] as NewsScore[]),
        apiFetch<CodeBlue[]>('/icu-ops/code-blue').catch(() => [] as CodeBlue[]),
        apiFetch<TeleIcu[]>('/icu-ops/tele-icu').catch(() => [] as TeleIcu[]),
        apiFetch<DeviceTelemetry[]>('/icu-ops/devices').catch(() => [] as DeviceTelemetry[]),
        apiFetch<Summary>('/icu-ops/summary').catch(() => null),
      ]);
      setFlowsheets(Array.isArray(fs) ? fs : []);
      setVents(Array.isArray(vw) ? vw : []);
      setInfusions(Array.isArray(inf) ? inf : []);
      setNews(Array.isArray(ns) ? ns : []);
      setCodeBlues(Array.isArray(cb) ? cb : []);
      setTeleIcu(Array.isArray(ti) ? ti : []);
      setDevices(Array.isArray(dev) ? dev : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load ICU operations workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['icuops'], load);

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

  async function createFlowSheet() {
    const ok = await act('/icu-ops/flowsheets', 'flow', {
      patientId: flowForm.patientId,
      admissionId: flowForm.admissionId || null,
      shift: flowForm.shift || null,
      gcs: numOrNull(flowForm.gcs),
      mapMmhg: numOrNull(flowForm.mapMmhg),
      urineMl: numOrNull(flowForm.urineMl),
      fluidBalanceMl: numOrNull(flowForm.fluidBalanceMl),
      notes: flowForm.notes || null,
    });
    if (ok) {
      setFlowForm(emptyFlowSheetForm);
      setNotice('HDU flowsheet recorded.');
    }
  }

  async function createVent() {
    const ok = await act('/icu-ops/vent-weaning', 'vent', {
      patientId: ventForm.patientId,
      mode: ventForm.mode,
      fio2Pct: numOrNull(ventForm.fio2Pct),
      peepCmh2o: numOrNull(ventForm.peepCmh2o),
      tidalVolumeMl: numOrNull(ventForm.tidalVolumeMl),
      rsbi: numOrNull(ventForm.rsbi),
      weaningReadiness: ventForm.weaningReadiness,
    });
    if (ok) {
      setVentForm(emptyVentForm);
      setNotice('Ventilation assessment saved.');
    }
  }

  async function createInfusion() {
    const ok = await act('/icu-ops/infusions', 'infusion', {
      patientId: infusionForm.patientId,
      drugName: infusionForm.drugName,
      rateMlHr: Number(infusionForm.rateMlHr),
      dose: infusionForm.dose || null,
      pumpCode: infusionForm.pumpCode || null,
    });
    if (ok) {
      setInfusionForm(emptyInfusionForm);
      setNotice('Infusion pump started.');
    }
  }

  async function createNews() {
    const ok = await act('/icu-ops/news-scores', 'news', {
      patientId: newsForm.patientId,
      score: Number(newsForm.score),
      respiration: numOrNull(newsForm.respiration),
      spo2: numOrNull(newsForm.spo2),
      bpSys: numOrNull(newsForm.bpSys),
      pulse: numOrNull(newsForm.pulse),
      temperature: numOrNull(newsForm.temperature),
      consciousness: newsForm.consciousness || null,
    });
    if (ok) {
      setNewsForm(emptyNewsForm);
      setNotice('NEWS-MEWS score recorded.');
    }
  }

  async function createCodeBlue() {
    const ok = await act('/icu-ops/code-blue', 'codeblue', {
      patientId: codeBlueForm.patientId || null,
      location: codeBlueForm.location,
      notes: codeBlueForm.notes || null,
    });
    if (ok) {
      setCodeBlueForm(emptyCodeBlueForm);
      setNotice('Code blue event called.');
    }
  }

  async function createTeleIcu() {
    const ok = await act('/icu-ops/tele-icu', 'teleicu', {
      patientId: teleIcuForm.patientId,
      requestingHospital: teleIcuForm.requestingHospital || null,
      specialistName: teleIcuForm.specialistName || null,
      reason: teleIcuForm.reason || null,
      notes: teleIcuForm.notes || null,
    });
    if (ok) {
      setTeleIcuForm(emptyTeleIcuForm);
      setNotice('Tele-ICU consult requested.');
    }
  }

  async function createDevice() {
    const ok = await act('/icu-ops/devices', 'device', {
      patientId: deviceForm.patientId || null,
      deviceCode: deviceForm.deviceCode,
      deviceType: deviceForm.deviceType,
      metricName: deviceForm.metricName,
      metricValue: Number(deviceForm.metricValue),
      unit: deviceForm.unit || null,
    });
    if (ok) {
      setDeviceForm(emptyDeviceForm);
      setNotice('Device telemetry recorded.');
    }
  }

  const cards = summary
    ? [
        { label: 'Flowsheets', value: String(summary.flowsheets ?? 0) },
        { label: 'Active ventilations', value: String(summary.activeVentilations ?? 0) },
        { label: 'Running infusions', value: String(summary.runningInfusions ?? 0) },
        { label: 'Escalated NEWS', value: String(summary.escalatedNews ?? 0) },
        { label: 'Active code blue', value: String(summary.activeCodeBlue ?? 0) },
        { label: 'Pending tele-ICU', value: String(summary.pendingTeleIcu ?? 0) },
        { label: 'Device alarms', value: String(summary.deviceAlarms ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('ICU, HDU & Tele-ICU')}
        description="HDU flowsheets, ventilator weaning, infusion pumps, NEWS-MEWS escalation, code blue events, tele-ICU consults and device telemetry."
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
            <TabsTrigger value="flowsheets">Flowsheets</TabsTrigger>
            <TabsTrigger value="ventilation">Ventilation</TabsTrigger>
            <TabsTrigger value="infusions">Infusions</TabsTrigger>
            <TabsTrigger value="news">NEWS-MEWS</TabsTrigger>
            <TabsTrigger value="code-blue">Code blue</TabsTrigger>
            <TabsTrigger value="tele-icu">Tele-ICU</TabsTrigger>
            <TabsTrigger value="devices">Devices</TabsTrigger>
          </TabsList>

          <TabsContent value="flowsheets">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Shift</TableHead>
                      <TableHead>GCS</TableHead>
                      <TableHead>MAP</TableHead>
                      <TableHead>Urine (ml)</TableHead>
                      <TableHead>Fluid balance (ml)</TableHead>
                      <TableHead>Notes</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {flowsheets.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={9}>No HDU flowsheets recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {flowsheets.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.shift ?? '-'}</TableCell>
                        <TableCell>{row.gcs ?? '-'}</TableCell>
                        <TableCell>{row.mapMmhg ?? '-'}</TableCell>
                        <TableCell>{row.urineMl ?? '-'}</TableCell>
                        <TableCell>{row.fluidBalanceMl ?? '-'}</TableCell>
                        <TableCell>{row.notes ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="icuops:write:case">
                            {row.status !== 'SIGNED' ? (
                              <Button
                                size="sm"
                                disabled={busy === `flow-${row.id}`}
                                onClick={() =>
                                  void act(`/icu-ops/flowsheets/${row.id}/status`, `flow-${row.id}`, { status: 'SIGNED' }, 'PATCH')
                                }
                              >
                                Sign off
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="icuops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record HDU flowsheet</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Flowsheet patient"
                        value={flowForm.patientId}
                        onChange={(patientId) => setFlowForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Admission ID" value={flowForm.admissionId} onChange={(e) => setFlowForm({ ...flowForm, admissionId: e.target.value })} />
                      <Input label="Shift" value={flowForm.shift} onChange={(e) => setFlowForm({ ...flowForm, shift: e.target.value })} />
                      <Input label="GCS" value={flowForm.gcs} onChange={(e) => setFlowForm({ ...flowForm, gcs: e.target.value })} />
                      <Input label="MAP (mmHg)" value={flowForm.mapMmhg} onChange={(e) => setFlowForm({ ...flowForm, mapMmhg: e.target.value })} />
                      <Input label="Urine (ml)" value={flowForm.urineMl} onChange={(e) => setFlowForm({ ...flowForm, urineMl: e.target.value })} />
                      <Input label="Fluid balance (ml)" value={flowForm.fluidBalanceMl} onChange={(e) => setFlowForm({ ...flowForm, fluidBalanceMl: e.target.value })} />
                      <Input label="Flowsheet notes" value={flowForm.notes} onChange={(e) => setFlowForm({ ...flowForm, notes: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'flow' || !flowForm.patientId.trim()} onClick={() => void createFlowSheet()}>
                        Create flowsheet
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="ventilation">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Mode</TableHead>
                      <TableHead>FiO2 %</TableHead>
                      <TableHead>PEEP</TableHead>
                      <TableHead>Tidal volume</TableHead>
                      <TableHead>RSBI</TableHead>
                      <TableHead>Readiness</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {vents.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={9}>No ventilation assessments recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {vents.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.mode}</TableCell>
                        <TableCell>{row.fio2Pct ?? '-'}</TableCell>
                        <TableCell>{row.peepCmh2o ?? '-'}</TableCell>
                        <TableCell>{row.tidalVolumeMl ?? '-'}</TableCell>
                        <TableCell>{row.rsbi ?? '-'}</TableCell>
                        <TableCell>{row.weaningReadiness}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="icuops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'READY' && row.status !== 'EXTUBATED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `vent-${row.id}`}
                                  onClick={() => void act(`/icu-ops/vent-weaning/${row.id}/status`, `vent-${row.id}`, { status: 'READY' }, 'PATCH')}
                                >
                                  Mark ready
                                </Button>
                              ) : null}
                              {row.status !== 'EXTUBATED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `vent-${row.id}`}
                                  onClick={() => void act(`/icu-ops/vent-weaning/${row.id}/status`, `vent-${row.id}`, { status: 'EXTUBATED' }, 'PATCH')}
                                >
                                  Mark extubated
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

              <Can anyOf="icuops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New ventilation assessment</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Ventilation patient"
                        value={ventForm.patientId}
                        onChange={(patientId) => setVentForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Ventilator mode" value={ventForm.mode} onChange={(e) => setVentForm({ ...ventForm, mode: e.target.value })} />
                      <Input label="FiO2 (%)" value={ventForm.fio2Pct} onChange={(e) => setVentForm({ ...ventForm, fio2Pct: e.target.value })} />
                      <Input label="PEEP (cmH2O)" value={ventForm.peepCmh2o} onChange={(e) => setVentForm({ ...ventForm, peepCmh2o: e.target.value })} />
                      <Input label="Tidal volume (ml)" value={ventForm.tidalVolumeMl} onChange={(e) => setVentForm({ ...ventForm, tidalVolumeMl: e.target.value })} />
                      <Input label="RSBI" value={ventForm.rsbi} onChange={(e) => setVentForm({ ...ventForm, rsbi: e.target.value })} />
                      <Select
                        label="Weaning readiness"
                        value={ventForm.weaningReadiness}
                        onChange={(e) => setVentForm({ ...ventForm, weaningReadiness: e.target.value })}
                      >
                        {VENT_STATUSES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button disabled={busy === 'vent' || !ventForm.patientId.trim() || !ventForm.mode.trim()} onClick={() => void createVent()}>
                        Create ventilation assessment
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="infusions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Drug</TableHead>
                      <TableHead>Rate (ml/hr)</TableHead>
                      <TableHead>Dose</TableHead>
                      <TableHead>Pump</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Started at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {infusions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No infusion pumps recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {infusions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.drugName}</TableCell>
                        <TableCell>{row.rateMlHr}</TableCell>
                        <TableCell>{row.dose ?? '-'}</TableCell>
                        <TableCell>{row.pumpCode ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.startedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="icuops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'RUNNING' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `infusion-${row.id}`}
                                  onClick={() => void act(`/icu-ops/infusions/${row.id}/status`, `infusion-${row.id}`, { status: 'PAUSED' }, 'PATCH')}
                                >
                                  Pause
                                </Button>
                              ) : null}
                              {row.status === 'PAUSED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `infusion-${row.id}`}
                                  onClick={() => void act(`/icu-ops/infusions/${row.id}/status`, `infusion-${row.id}`, { status: 'RUNNING' }, 'PATCH')}
                                >
                                  Resume
                                </Button>
                              ) : null}
                              {row.status !== 'STOPPED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `infusion-${row.id}`}
                                  onClick={() => void act(`/icu-ops/infusions/${row.id}/status`, `infusion-${row.id}`, { status: 'STOPPED' }, 'PATCH')}
                                >
                                  Stop infusion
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

              <Can anyOf="icuops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Start infusion pump</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Infusion patient"
                        value={infusionForm.patientId}
                        onChange={(patientId) => setInfusionForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Drug name" value={infusionForm.drugName} onChange={(e) => setInfusionForm({ ...infusionForm, drugName: e.target.value })} />
                      <Input label="Rate (ml/hr)" value={infusionForm.rateMlHr} onChange={(e) => setInfusionForm({ ...infusionForm, rateMlHr: e.target.value })} />
                      <Input label="Dose" value={infusionForm.dose} onChange={(e) => setInfusionForm({ ...infusionForm, dose: e.target.value })} />
                      <Input label="Pump code" value={infusionForm.pumpCode} onChange={(e) => setInfusionForm({ ...infusionForm, pumpCode: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'infusion' ||
                          !infusionForm.patientId.trim() ||
                          !infusionForm.drugName.trim() ||
                          !infusionForm.rateMlHr.trim()
                        }
                        onClick={() => void createInfusion()}
                      >
                        Start infusion
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="news">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Score</TableHead>
                      <TableHead>Risk</TableHead>
                      <TableHead>Resp</TableHead>
                      <TableHead>SpO2</TableHead>
                      <TableHead>BP sys</TableHead>
                      <TableHead>Pulse</TableHead>
                      <TableHead>Temp</TableHead>
                      <TableHead>Escalated</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {news.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={10}>No NEWS-MEWS scores recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {news.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.score}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.riskLevel)}>{row.riskLevel}</Badge>
                        </TableCell>
                        <TableCell>{row.respiration ?? '-'}</TableCell>
                        <TableCell>{row.spo2 ?? '-'}</TableCell>
                        <TableCell>{row.bpSys ?? '-'}</TableCell>
                        <TableCell>{row.pulse ?? '-'}</TableCell>
                        <TableCell>{row.temperature ?? '-'}</TableCell>
                        <TableCell>{row.escalated ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Can anyOf="icuops:write:case">
                            {!row.escalated ? (
                              <Button
                                size="sm"
                                disabled={busy === `news-${row.id}`}
                                onClick={() => void act(`/icu-ops/news-scores/${row.id}/escalate`, `news-${row.id}`, {}, 'PATCH')}
                              >
                                Escalate
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="icuops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record NEWS-MEWS score</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="NEWS patient"
                        value={newsForm.patientId}
                        onChange={(patientId) => setNewsForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="NEWS score" value={newsForm.score} onChange={(e) => setNewsForm({ ...newsForm, score: e.target.value })} />
                      <Input label="Respiration" value={newsForm.respiration} onChange={(e) => setNewsForm({ ...newsForm, respiration: e.target.value })} />
                      <Input label="SpO2" value={newsForm.spo2} onChange={(e) => setNewsForm({ ...newsForm, spo2: e.target.value })} />
                      <Input label="BP systolic" value={newsForm.bpSys} onChange={(e) => setNewsForm({ ...newsForm, bpSys: e.target.value })} />
                      <Input label="Pulse" value={newsForm.pulse} onChange={(e) => setNewsForm({ ...newsForm, pulse: e.target.value })} />
                      <Input label="Temperature" value={newsForm.temperature} onChange={(e) => setNewsForm({ ...newsForm, temperature: e.target.value })} />
                      <Input label="Consciousness" value={newsForm.consciousness} onChange={(e) => setNewsForm({ ...newsForm, consciousness: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'news' || !newsForm.patientId.trim() || !newsForm.score.trim()}
                        onClick={() => void createNews()}
                      >
                        Record NEWS score
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="code-blue">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Location</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Called at</TableHead>
                      <TableHead>Team lead</TableHead>
                      <TableHead>Outcome</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {codeBlues.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No code blue events recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {codeBlues.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.location}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.calledAt ?? '-'}</TableCell>
                        <TableCell>{row.teamLead ?? '-'}</TableCell>
                        <TableCell>{row.outcome ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="icuops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `cb-${row.id}`}
                                  onClick={() => void act(`/icu-ops/code-blue/${row.id}/status`, `cb-${row.id}`, { status: 'ENDED' }, 'PATCH')}
                                >
                                  End event
                                </Button>
                              ) : null}
                              {row.status === 'ENDED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `cb-${row.id}`}
                                  onClick={() =>
                                    void act(
                                      `/icu-ops/code-blue/${row.id}/status`,
                                      `cb-${row.id}`,
                                      { status: 'OUTCOME_RECORDED', outcome: 'ROSC' },
                                      'PATCH',
                                    )
                                  }
                                >
                                  Record outcome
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

              <Can anyOf="icuops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Call code blue</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Code blue patient"
                        value={codeBlueForm.patientId}
                        onChange={(patientId) => setCodeBlueForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Code blue location" value={codeBlueForm.location} onChange={(e) => setCodeBlueForm({ ...codeBlueForm, location: e.target.value })} />
                      <Input label="Code blue notes" value={codeBlueForm.notes} onChange={(e) => setCodeBlueForm({ ...codeBlueForm, notes: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'codeblue' || !codeBlueForm.location.trim()} onClick={() => void createCodeBlue()}>
                        Call code blue
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="tele-icu">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Requesting hospital</TableHead>
                      <TableHead>Specialist</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Requested at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {teleIcu.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No tele-ICU consults requested.</TableCell>
                      </TableRow>
                    ) : null}
                    {teleIcu.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.requestingHospital ?? '-'}</TableCell>
                        <TableCell>{row.specialistName ?? '-'}</TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.requestedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="icuops:manage:teleicu">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REQUESTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `ti-${row.id}`}
                                    onClick={() => void act(`/icu-ops/tele-icu/${row.id}/status`, `ti-${row.id}`, { status: 'ACCEPTED' }, 'PATCH')}
                                  >
                                    Accept consult
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `ti-${row.id}`}
                                    onClick={() => void act(`/icu-ops/tele-icu/${row.id}/status`, `ti-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                  >
                                    Cancel consult
                                  </Button>
                                </>
                              ) : null}
                              {row.status === 'ACCEPTED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ti-${row.id}`}
                                  onClick={() => void act(`/icu-ops/tele-icu/${row.id}/status`, `ti-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete consult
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

              <Can anyOf="icuops:manage:teleicu">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Request tele-ICU consult</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Tele-ICU patient"
                        value={teleIcuForm.patientId}
                        onChange={(patientId) => setTeleIcuForm((f) => ({ ...f, patientId }))}
                      />
                      <Input
                        label="Requesting hospital"
                        value={teleIcuForm.requestingHospital}
                        onChange={(e) => setTeleIcuForm({ ...teleIcuForm, requestingHospital: e.target.value })}
                      />
                      <Input label="Specialist name" value={teleIcuForm.specialistName} onChange={(e) => setTeleIcuForm({ ...teleIcuForm, specialistName: e.target.value })} />
                      <Input label="Consult reason" value={teleIcuForm.reason} onChange={(e) => setTeleIcuForm({ ...teleIcuForm, reason: e.target.value })} />
                      <Input label="Consult notes" value={teleIcuForm.notes} onChange={(e) => setTeleIcuForm({ ...teleIcuForm, notes: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'teleicu' || !teleIcuForm.patientId.trim()} onClick={() => void createTeleIcu()}>
                        Request tele-ICU consult
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="devices">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Device</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Metric</TableHead>
                      <TableHead>Value</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Recorded at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {devices.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No device telemetry recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {devices.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.deviceCode}</TableCell>
                        <TableCell>{row.deviceType}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.metricName}</TableCell>
                        <TableCell>
                          {row.metricValue}
                          {row.unit ? ` ${row.unit}` : ''}
                        </TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.recordedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="icuops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'ALARM' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `device-${row.id}`}
                                  onClick={() => void act(`/icu-ops/devices/${row.id}/status`, `device-${row.id}`, { status: 'ALARM' }, 'PATCH')}
                                >
                                  Raise alarm
                                </Button>
                              ) : null}
                              {row.status !== 'ONLINE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `device-${row.id}`}
                                  onClick={() => void act(`/icu-ops/devices/${row.id}/status`, `device-${row.id}`, { status: 'ONLINE' }, 'PATCH')}
                                >
                                  Bring online
                                </Button>
                              ) : (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `device-${row.id}`}
                                  onClick={() => void act(`/icu-ops/devices/${row.id}/status`, `device-${row.id}`, { status: 'OFFLINE' }, 'PATCH')}
                                >
                                  Mark offline
                                </Button>
                              )}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="icuops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record device telemetry</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Device patient"
                        value={deviceForm.patientId}
                        onChange={(patientId) => setDeviceForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Device code" value={deviceForm.deviceCode} onChange={(e) => setDeviceForm({ ...deviceForm, deviceCode: e.target.value })} />
                      <Input label="Device type" value={deviceForm.deviceType} onChange={(e) => setDeviceForm({ ...deviceForm, deviceType: e.target.value })} />
                      <Input label="Metric name" value={deviceForm.metricName} onChange={(e) => setDeviceForm({ ...deviceForm, metricName: e.target.value })} />
                      <Input label="Metric value" value={deviceForm.metricValue} onChange={(e) => setDeviceForm({ ...deviceForm, metricValue: e.target.value })} />
                      <Input label="Metric unit" value={deviceForm.unit} onChange={(e) => setDeviceForm({ ...deviceForm, unit: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'device' ||
                          !deviceForm.deviceCode.trim() ||
                          !deviceForm.deviceType.trim() ||
                          !deviceForm.metricName.trim() ||
                          !deviceForm.metricValue.trim()
                        }
                        onClick={() => void createDevice()}
                      >
                        Record device telemetry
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
