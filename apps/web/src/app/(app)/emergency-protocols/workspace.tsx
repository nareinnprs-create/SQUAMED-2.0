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
  Textarea,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const PROTOCOL_CODES = [
  'SNAKE_BITE',
  'RABIES',
  'POISONING',
  'HEATSTROKE',
  'DROWNING',
  'ELECTROCUTION',
  'TRAUMA',
  'STROKE',
  'STEMI',
  'OBSTETRIC_EMERGENCY',
  'NEONATAL_EMERGENCY',
];
const PRODUCT_TYPES = ['ASV', 'ARV', 'ANTIDOTE'];

interface ProtocolCase {
  id: string;
  patientId: string | null;
  protocolCode: string;
  severity: string | null;
  status: string;
  startedAt: string | null;
  closedAt: string | null;
}

interface StepLog {
  id: string;
  protocolCaseId: string | null;
  stepCode: string;
  stepName: string;
  status: string;
  performedAt: string | null;
  notes: string | null;
}

interface AntivenomRecord {
  id: string;
  protocolCaseId: string | null;
  patientId: string | null;
  productType: string;
  dose: string | null;
  batchNo: string | null;
  administeredAt: string | null;
  status: string;
}

interface TriageRecord {
  id: string;
  patientId: string | null;
  esiLevel: number;
  chiefComplaint: string | null;
  status: string;
  triagedAt: string | null;
}

interface ObservationChart {
  id: string;
  patientId: string | null;
  protocolCaseId: string | null;
  vitalsSummary: string | null;
  gcs: number | null;
  status: string;
  recordedAt: string | null;
}

interface DisasterActivation {
  id: string;
  activationCode: string;
  incidentType: string;
  declaredAt: string | null;
  status: string;
  deactivatedAt: string | null;
}

interface MlcRecord {
  id: string;
  patientId: string | null;
  mlcNo: string;
  policeStation: string | null;
  firNo: string | null;
  injuryType: string | null;
  status: string;
  reportedAt: string | null;
}

interface Summary {
  activeCases: number;
  pendingSteps: number;
  antivenomGiven: number;
  triagedPatients: number;
  observingPatients: number;
  activeDisasters: number;
  openMlc: number;
}

const emptyCaseForm = { patientId: '', protocolCode: 'SNAKE_BITE', severity: '' };
const emptyStepForm = { protocolCaseId: '', stepCode: '', stepName: '', notes: '' };
const emptyAntivenomForm = { protocolCaseId: '', patientId: '', productType: 'ASV', dose: '', batchNo: '' };
const emptyTriageForm = { patientId: '', esiLevel: '2', chiefComplaint: '' };
const emptyObservationForm = { patientId: '', protocolCaseId: '', vitalsSummary: '', gcs: '' };
const emptyDisasterForm = { activationCode: '', incidentType: '' };
const emptyMlcForm = { patientId: '', mlcNo: '', policeStation: '', firNo: '', injuryType: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'COMPLETED', 'GIVEN', 'DISPOSITIONED', 'DISCHARGED', 'CLOSED', 'REPORTED'].includes(upper)) return 'success';
  if (['ADVERSE_REACTION', 'REFERRED', 'TRANSFERRED', 'DEACTIVATED', 'SKIPPED'].includes(upper)) return 'critical';
  if (['PENDING', 'HELD', 'TRIAGED', 'OBSERVING', 'REGISTERED'].includes(upper)) return 'warning';
  if (['IN_TREATMENT', 'ADMITTED'].includes(upper)) return 'information';
  return 'neutral';
}

export function EmergencyProtocolsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('cases');
  const [cases, setCases] = useState<ProtocolCase[]>([]);
  const [steps, setSteps] = useState<StepLog[]>([]);
  const [antivenom, setAntivenom] = useState<AntivenomRecord[]>([]);
  const [triage, setTriage] = useState<TriageRecord[]>([]);
  const [observations, setObservations] = useState<ObservationChart[]>([]);
  const [disasters, setDisasters] = useState<DisasterActivation[]>([]);
  const [mlc, setMlc] = useState<MlcRecord[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [caseForm, setCaseForm] = useState(emptyCaseForm);
  const [stepForm, setStepForm] = useState(emptyStepForm);
  const [antivenomForm, setAntivenomForm] = useState(emptyAntivenomForm);
  const [triageForm, setTriageForm] = useState(emptyTriageForm);
  const [observationForm, setObservationForm] = useState(emptyObservationForm);
  const [disasterForm, setDisasterForm] = useState(emptyDisasterForm);
  const [mlcForm, setMlcForm] = useState(emptyMlcForm);

  const load = useCallback(async () => {
    try {
      const [cs, st, av, tr, ob, di, ml, sum] = await Promise.all([
        apiFetch<ProtocolCase[]>('/emergency-protocols/cases').catch(() => [] as ProtocolCase[]),
        apiFetch<StepLog[]>('/emergency-protocols/steps').catch(() => [] as StepLog[]),
        apiFetch<AntivenomRecord[]>('/emergency-protocols/antivenom').catch(() => [] as AntivenomRecord[]),
        apiFetch<TriageRecord[]>('/emergency-protocols/triage').catch(() => [] as TriageRecord[]),
        apiFetch<ObservationChart[]>('/emergency-protocols/observations').catch(() => [] as ObservationChart[]),
        apiFetch<DisasterActivation[]>('/emergency-protocols/disasters').catch(() => [] as DisasterActivation[]),
        apiFetch<MlcRecord[]>('/emergency-protocols/mlc').catch(() => [] as MlcRecord[]),
        apiFetch<Summary>('/emergency-protocols/summary').catch(() => null),
      ]);
      setCases(Array.isArray(cs) ? cs : []);
      setSteps(Array.isArray(st) ? st : []);
      setAntivenom(Array.isArray(av) ? av : []);
      setTriage(Array.isArray(tr) ? tr : []);
      setObservations(Array.isArray(ob) ? ob : []);
      setDisasters(Array.isArray(di) ? di : []);
      setMlc(Array.isArray(ml) ? ml : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load emergency protocols workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['emergproto'], load);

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

  async function createCase() {
    const ok = await act('/emergency-protocols/cases', 'case', {
      patientId: caseForm.patientId.trim() || null,
      protocolCode: caseForm.protocolCode,
      severity: caseForm.severity.trim() || null,
    });
    if (ok) {
      setCaseForm(emptyCaseForm);
      setNotice('Protocol case started.');
    }
  }

  async function createStep() {
    const ok = await act('/emergency-protocols/steps', 'step', {
      protocolCaseId: stepForm.protocolCaseId.trim() || null,
      stepCode: stepForm.stepCode,
      stepName: stepForm.stepName,
      notes: stepForm.notes.trim() || null,
    });
    if (ok) {
      setStepForm(emptyStepForm);
      setNotice('Protocol step added.');
    }
  }

  async function createAntivenom() {
    const ok = await act('/emergency-protocols/antivenom', 'antivenom', {
      protocolCaseId: antivenomForm.protocolCaseId.trim() || null,
      patientId: antivenomForm.patientId.trim() || null,
      productType: antivenomForm.productType,
      dose: antivenomForm.dose.trim() || null,
      batchNo: antivenomForm.batchNo.trim() || null,
    });
    if (ok) {
      setAntivenomForm(emptyAntivenomForm);
      setNotice('Antivenom/ARV recorded.');
    }
  }

  async function createTriage() {
    const ok = await act('/emergency-protocols/triage', 'triage', {
      patientId: triageForm.patientId.trim() || null,
      esiLevel: Number(triageForm.esiLevel),
      chiefComplaint: triageForm.chiefComplaint.trim() || null,
    });
    if (ok) {
      setTriageForm(emptyTriageForm);
      setNotice('Triage recorded.');
    }
  }

  async function createObservation() {
    const ok = await act('/emergency-protocols/observations', 'observation', {
      patientId: observationForm.patientId.trim() || null,
      protocolCaseId: observationForm.protocolCaseId.trim() || null,
      vitalsSummary: observationForm.vitalsSummary.trim() || null,
      gcs: observationForm.gcs.trim() ? Number(observationForm.gcs) : null,
    });
    if (ok) {
      setObservationForm(emptyObservationForm);
      setNotice('Observation chart recorded.');
    }
  }

  async function createDisaster() {
    const ok = await act('/emergency-protocols/disasters', 'disaster', {
      activationCode: disasterForm.activationCode,
      incidentType: disasterForm.incidentType,
    });
    if (ok) {
      setDisasterForm(emptyDisasterForm);
      setNotice('Disaster activated.');
    }
  }

  async function createMlc() {
    const ok = await act('/emergency-protocols/mlc', 'mlc', {
      patientId: mlcForm.patientId.trim() || null,
      mlcNo: mlcForm.mlcNo,
      policeStation: mlcForm.policeStation.trim() || null,
      firNo: mlcForm.firNo.trim() || null,
      injuryType: mlcForm.injuryType.trim() || null,
    });
    if (ok) {
      setMlcForm(emptyMlcForm);
      setNotice('MLC registered.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active protocol cases', value: String(summary.activeCases ?? 0) },
        { label: 'Pending steps', value: String(summary.pendingSteps ?? 0) },
        { label: 'Antivenom/ARV given', value: String(summary.antivenomGiven ?? 0) },
        { label: 'Triaged patients', value: String(summary.triagedPatients ?? 0) },
        { label: 'Observing patients', value: String(summary.observingPatients ?? 0) },
        { label: 'Active disasters', value: String(summary.activeDisasters ?? 0) },
        { label: 'Open MLCs', value: String(summary.openMlc ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('India Emergency Protocols')}
        description="Emergency protocol workflows: snake bite, rabies, poisoning, STEMI, stroke, triage, observation, disaster activation and medico-legal records."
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
            <TabsTrigger value="cases">Cases</TabsTrigger>
            <TabsTrigger value="steps">Steps</TabsTrigger>
            <TabsTrigger value="antivenom">Antivenom &amp; ARV</TabsTrigger>
            <TabsTrigger value="triage">Triage</TabsTrigger>
            <TabsTrigger value="observation">Observation</TabsTrigger>
            <TabsTrigger value="disasters">Disasters</TabsTrigger>
            <TabsTrigger value="mlc">MLC</TabsTrigger>
          </TabsList>

          <TabsContent value="cases">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Protocol</TableHead>
                      <TableHead>Severity</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Started at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {cases.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No protocol cases recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {cases.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.protocolCode}</TableCell>
                        <TableCell>{row.severity ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.startedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="emergproto:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ACTIVE' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `case-${row.id}`}
                                    onClick={() =>
                                      void act(`/emergency-protocols/cases/${row.id}/status`, `case-${row.id}`, { status: 'CLOSED' }, 'PATCH')
                                    }
                                  >
                                    Close case
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `case-${row.id}`}
                                    onClick={() =>
                                      void act(`/emergency-protocols/cases/${row.id}/status`, `case-${row.id}`, { status: 'REFERRED' }, 'PATCH')
                                    }
                                  >
                                    Refer case
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="emergproto:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Start protocol case</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Case patient ID" value={caseForm.patientId} onChange={(e) => setCaseForm({ ...caseForm, patientId: e.target.value })} />
                      <Select
                        label="Protocol code"
                        value={caseForm.protocolCode}
                        onChange={(e) => setCaseForm({ ...caseForm, protocolCode: e.target.value })}
                      >
                        {PROTOCOL_CODES.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Input label="Severity" value={caseForm.severity} onChange={(e) => setCaseForm({ ...caseForm, severity: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'case' || !caseForm.protocolCode} onClick={() => void createCase()}>
                        Start protocol case
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="steps">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Case</TableHead>
                      <TableHead>Step code</TableHead>
                      <TableHead>Step name</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Performed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {steps.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No protocol steps recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {steps.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.protocolCaseId ? row.protocolCaseId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.stepCode}</TableCell>
                        <TableCell>{row.stepName}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.performedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="emergproto:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `step-${row.id}`}
                                    onClick={() =>
                                      void act(`/emergency-protocols/steps/${row.id}/status`, `step-${row.id}`, { status: 'COMPLETED' }, 'PATCH')
                                    }
                                  >
                                    Complete step
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `step-${row.id}`}
                                    onClick={() =>
                                      void act(`/emergency-protocols/steps/${row.id}/status`, `step-${row.id}`, { status: 'SKIPPED' }, 'PATCH')
                                    }
                                  >
                                    Skip step
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="emergproto:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add protocol step</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Step case ID" value={stepForm.protocolCaseId} onChange={(e) => setStepForm({ ...stepForm, protocolCaseId: e.target.value })} />
                      <Input label="Step code" value={stepForm.stepCode} onChange={(e) => setStepForm({ ...stepForm, stepCode: e.target.value })} />
                      <Input label="Step name" value={stepForm.stepName} onChange={(e) => setStepForm({ ...stepForm, stepName: e.target.value })} />
                    </div>
                    <Textarea label="Step notes" value={stepForm.notes} onChange={(e) => setStepForm({ ...stepForm, notes: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'step' || !stepForm.stepCode.trim() || !stepForm.stepName.trim()} onClick={() => void createStep()}>
                        Add protocol step
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="antivenom">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Case</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Product</TableHead>
                      <TableHead>Dose</TableHead>
                      <TableHead>Batch</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Administered at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {antivenom.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No antivenom/ARV records.</TableCell>
                      </TableRow>
                    ) : null}
                    {antivenom.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.protocolCaseId ? row.protocolCaseId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.productType}</TableCell>
                        <TableCell>{row.dose ?? '-'}</TableCell>
                        <TableCell>{row.batchNo ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.administeredAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="emergproto:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'GIVEN' ? (
                                <>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `antivenom-${row.id}`}
                                    onClick={() =>
                                      void act(`/emergency-protocols/antivenom/${row.id}/status`, `antivenom-${row.id}`, { status: 'HELD' }, 'PATCH')
                                    }
                                  >
                                    Hold dose
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `antivenom-${row.id}`}
                                    onClick={() =>
                                      void act(
                                        `/emergency-protocols/antivenom/${row.id}/status`,
                                        `antivenom-${row.id}`,
                                        { status: 'ADVERSE_REACTION' },
                                        'PATCH',
                                      )
                                    }
                                  >
                                    Log adverse reaction
                                  </Button>
                                </>
                              ) : (
                                <Button
                                  size="sm"
                                  disabled={busy === `antivenom-${row.id}`}
                                  onClick={() =>
                                    void act(`/emergency-protocols/antivenom/${row.id}/status`, `antivenom-${row.id}`, { status: 'GIVEN' }, 'PATCH')
                                  }
                                >
                                  Mark given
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

              <Can anyOf="emergproto:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record antivenom / ARV</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Antivenom case ID"
                        value={antivenomForm.protocolCaseId}
                        onChange={(e) => setAntivenomForm({ ...antivenomForm, protocolCaseId: e.target.value })}
                      />
                      <Input
                        label="Antivenom patient ID"
                        value={antivenomForm.patientId}
                        onChange={(e) => setAntivenomForm({ ...antivenomForm, patientId: e.target.value })}
                      />
                      <Select
                        label="Product type"
                        value={antivenomForm.productType}
                        onChange={(e) => setAntivenomForm({ ...antivenomForm, productType: e.target.value })}
                      >
                        {PRODUCT_TYPES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                      <Input label="Dose" value={antivenomForm.dose} onChange={(e) => setAntivenomForm({ ...antivenomForm, dose: e.target.value })} />
                      <Input label="Batch number" value={antivenomForm.batchNo} onChange={(e) => setAntivenomForm({ ...antivenomForm, batchNo: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'antivenom'} onClick={() => void createAntivenom()}>
                        Record antivenom/ARV
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="triage">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>ESI level</TableHead>
                      <TableHead>Chief complaint</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Triaged at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {triage.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No triage records.</TableCell>
                      </TableRow>
                    ) : null}
                    {triage.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.esiLevel}</TableCell>
                        <TableCell>{row.chiefComplaint ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.triagedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="emergproto:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'TRIAGED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `triage-${row.id}`}
                                  onClick={() =>
                                    void act(
                                      `/emergency-protocols/triage/${row.id}/status`,
                                      `triage-${row.id}`,
                                      { status: 'IN_TREATMENT' },
                                      'PATCH',
                                    )
                                  }
                                >
                                  Start treatment
                                </Button>
                              ) : null}
                              {row.status !== 'DISPOSITIONED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `triage-${row.id}`}
                                  onClick={() =>
                                    void act(
                                      `/emergency-protocols/triage/${row.id}/status`,
                                      `triage-${row.id}`,
                                      { status: 'DISPOSITIONED' },
                                      'PATCH',
                                    )
                                  }
                                >
                                  Mark dispositioned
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

              <Can anyOf="emergproto:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record triage</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Triage patient ID" value={triageForm.patientId} onChange={(e) => setTriageForm({ ...triageForm, patientId: e.target.value })} />
                      <Select label="ESI level" value={triageForm.esiLevel} onChange={(e) => setTriageForm({ ...triageForm, esiLevel: e.target.value })}>
                        {['1', '2', '3', '4', '5'].map((l) => (
                          <option key={l} value={l}>
                            {l}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Textarea
                      label="Chief complaint"
                      value={triageForm.chiefComplaint}
                      onChange={(e) => setTriageForm({ ...triageForm, chiefComplaint: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'triage'} onClick={() => void createTriage()}>
                        Record triage
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="observation">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Case</TableHead>
                      <TableHead>Vitals</TableHead>
                      <TableHead>GCS</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Recorded at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {observations.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No observation charts.</TableCell>
                      </TableRow>
                    ) : null}
                    {observations.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.protocolCaseId ? row.protocolCaseId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.vitalsSummary ?? '-'}</TableCell>
                        <TableCell>{row.gcs ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.recordedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="emergproto:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OBSERVING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `obs-${row.id}`}
                                    onClick={() =>
                                      void act(`/emergency-protocols/observations/${row.id}/status`, `obs-${row.id}`, { status: 'ADMITTED' }, 'PATCH')
                                    }
                                  >
                                    Admit
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `obs-${row.id}`}
                                    onClick={() =>
                                      void act(`/emergency-protocols/observations/${row.id}/status`, `obs-${row.id}`, { status: 'DISCHARGED' }, 'PATCH')
                                    }
                                  >
                                    Discharge
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `obs-${row.id}`}
                                    onClick={() =>
                                      void act(`/emergency-protocols/observations/${row.id}/status`, `obs-${row.id}`, { status: 'TRANSFERRED' }, 'PATCH')
                                    }
                                  >
                                    Transfer
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="emergproto:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record observation</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Observation patient ID"
                        value={observationForm.patientId}
                        onChange={(e) => setObservationForm({ ...observationForm, patientId: e.target.value })}
                      />
                      <Input
                        label="Observation case ID"
                        value={observationForm.protocolCaseId}
                        onChange={(e) => setObservationForm({ ...observationForm, protocolCaseId: e.target.value })}
                      />
                      <Input label="GCS" value={observationForm.gcs} onChange={(e) => setObservationForm({ ...observationForm, gcs: e.target.value })} />
                    </div>
                    <Textarea
                      label="Vitals summary"
                      value={observationForm.vitalsSummary}
                      onChange={(e) => setObservationForm({ ...observationForm, vitalsSummary: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'observation'} onClick={() => void createObservation()}>
                        Record observation
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="disasters">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Activation code</TableHead>
                      <TableHead>Incident type</TableHead>
                      <TableHead>Declared at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Deactivated at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {disasters.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No disaster activations.</TableCell>
                      </TableRow>
                    ) : null}
                    {disasters.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.activationCode}</TableCell>
                        <TableCell>{row.incidentType}</TableCell>
                        <TableCell>{row.declaredAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.deactivatedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="emergproto:manage:disaster">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `disaster-${row.id}`}
                                  onClick={() =>
                                    void act(
                                      `/emergency-protocols/disasters/${row.id}/status`,
                                      `disaster-${row.id}`,
                                      { status: 'DEACTIVATED' },
                                      'PATCH',
                                    )
                                  }
                                >
                                  Deactivate disaster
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

              <Can anyOf="emergproto:manage:disaster">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Activate disaster</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Activation code"
                        value={disasterForm.activationCode}
                        onChange={(e) => setDisasterForm({ ...disasterForm, activationCode: e.target.value })}
                      />
                      <Input
                        label="Incident type"
                        value={disasterForm.incidentType}
                        onChange={(e) => setDisasterForm({ ...disasterForm, incidentType: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button disabled={busy === 'disaster' || !disasterForm.activationCode.trim() || !disasterForm.incidentType.trim()} onClick={() => void createDisaster()}>
                        Activate disaster
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="mlc">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>MLC no</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Police station</TableHead>
                      <TableHead>FIR no</TableHead>
                      <TableHead>Injury type</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Reported at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {mlc.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No medico-legal cases recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {mlc.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.mlcNo}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.policeStation ?? '-'}</TableCell>
                        <TableCell>{row.firNo ?? '-'}</TableCell>
                        <TableCell>{row.injuryType ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.reportedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="emergproto:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REGISTERED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `mlc-${row.id}`}
                                  onClick={() =>
                                    void act(`/emergency-protocols/mlc/${row.id}/status`, `mlc-${row.id}`, { status: 'REPORTED' }, 'PATCH')
                                  }
                                >
                                  Mark reported
                                </Button>
                              ) : null}
                              {row.status === 'REPORTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `mlc-${row.id}`}
                                  onClick={() =>
                                    void act(`/emergency-protocols/mlc/${row.id}/status`, `mlc-${row.id}`, { status: 'CLOSED' }, 'PATCH')
                                  }
                                >
                                  Close MLC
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

              <Can anyOf="emergproto:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Register MLC</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="MLC patient ID" value={mlcForm.patientId} onChange={(e) => setMlcForm({ ...mlcForm, patientId: e.target.value })} />
                      <Input label="MLC number" value={mlcForm.mlcNo} onChange={(e) => setMlcForm({ ...mlcForm, mlcNo: e.target.value })} />
                      <Input label="Police station" value={mlcForm.policeStation} onChange={(e) => setMlcForm({ ...mlcForm, policeStation: e.target.value })} />
                      <Input label="FIR number" value={mlcForm.firNo} onChange={(e) => setMlcForm({ ...mlcForm, firNo: e.target.value })} />
                      <Input label="Injury type" value={mlcForm.injuryType} onChange={(e) => setMlcForm({ ...mlcForm, injuryType: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'mlc' || !mlcForm.mlcNo.trim()} onClick={() => void createMlc()}>
                        Register MLC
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
