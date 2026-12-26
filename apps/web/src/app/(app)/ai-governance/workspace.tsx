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
  Textarea,
  t,
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { formatIndianDateTime } from '@/lib/format-inr';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const TABS = ['Models', 'Evaluations', 'Bias checks', 'Incidents', 'Consent policies', 'Kill switches', 'Cost caps'] as const;
type Tab = (typeof TABS)[number];

const MODEL_TYPES = ['LLM', 'CLASSIFIER', 'FORECAST', 'RULES'];
const RISK_LEVELS = ['LOW', 'MEDIUM', 'HIGH'];
const EVAL_TYPES = ['ACCURACY', 'BIAS', 'SAFETY', 'LATENCY'];
const EVAL_STATUSES = ['PASS', 'FAIL', 'REVIEW'];
const BIAS_ATTRIBUTES = ['GENDER', 'AGE', 'REGION', 'LANGUAGE', 'CASTE'];
const BIAS_STATUSES = ['ACCEPTABLE', 'REVIEW', 'FAIL'];
const INCIDENT_TYPES = ['HALLUCINATION', 'BIAS', 'PRIVACY', 'OUTAGE', 'MISUSE', 'OTHER'];
const SEVERITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
const INCIDENT_STATUSES = ['OPEN', 'INVESTIGATING', 'MITIGATED', 'CLOSED'];
const CONSENT_STATUSES = ['ACTIVE', 'DRAFT', 'RETIRED'];
const KILL_SWITCH_SCOPES = ['GLOBAL', 'MODEL', 'TASK_TYPE'];

interface Model {
  id: string;
  hospitalId: string;
  modelCode: string;
  name: string;
  provider: string;
  modelType: string;
  version: string;
  status: string;
  dataRegion?: string | null;
  riskLevel: string;
  approvedForClinical: boolean;
  approvedBy?: string | null;
  approvedAt?: string | null;
  notes?: string | null;
}

interface Evaluation {
  id: string;
  hospitalId: string;
  modelId: string;
  evalType: string;
  datasetReference: string;
  score: number;
  threshold: number;
  status: string;
  evaluatedAt?: string | null;
  notes?: string | null;
}

interface BiasCheck {
  id: string;
  hospitalId: string;
  modelId: string;
  attribute: string;
  groupName: string;
  sampleSize: number;
  metricValue: number;
  disparityRatio: number;
  status: string;
  checkedAt?: string | null;
  notes?: string | null;
}

interface Incident {
  id: string;
  hospitalId: string;
  modelId?: string | null;
  title: string;
  incidentType: string;
  severity: string;
  description: string;
  status: string;
  reportedAt?: string | null;
  resolvedAt?: string | null;
  notes?: string | null;
}

interface ConsentPolicy {
  id: string;
  hospitalId: string;
  policyName: string;
  purpose: string;
  consentRequired: boolean;
  phiRedactionRequired: boolean;
  retentionDays: number;
  status: string;
  notes?: string | null;
}

interface KillSwitch {
  id: string;
  hospitalId: string;
  scope: string;
  targetCode: string;
  active: boolean;
  reason?: string | null;
  activatedAt?: string | null;
  deactivatedAt?: string | null;
}

interface CostCap {
  id: string;
  hospitalId: string;
  periodMonth: string;
  costCapInr: number;
  spentInr: number;
  status: string;
  notes?: string | null;
}

interface Summary {
  activeModels: number;
  failedEvaluations: number;
  openIncidents: number;
  activeKillSwitches: number;
  costCapExceeded: number;
  activeConsentPolicies: number;
}

function statusVariant(status: string): BadgeVariant {
  if (['ACTIVE', 'PASS', 'ACCEPTABLE', 'CLOSED', 'OK'].includes(status)) return 'success';
  if (['SHADOW', 'REVIEW', 'INVESTIGATING', 'WARNING', 'DRAFT', 'OPEN'].includes(status)) return 'warning';
  if (['BLOCKED', 'FAIL', 'EXCEEDED', 'CRITICAL'].includes(status)) return 'critical';
  return 'neutral';
}

function label(value: string | boolean | null | undefined): string {
  if (value === null || value === undefined) return '-';
  if (typeof value === 'boolean') return value ? 'Yes' : 'No';
  return value.replace(/_/g, ' ').toLowerCase().replace(/^\w/, (c) => c.toUpperCase());
}

function SummaryCard({ cardLabel, value }: { cardLabel: string; value: string | number }) {
  return (
    <div
      style={{
        border: '1px solid var(--sq-border)',
        borderRadius: 8,
        padding: '10px 14px',
        minWidth: 140,
        flex: '1 1 140px',
        background: 'var(--sq-surface)',
      }}
    >
      <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{cardLabel}</div>
      <div style={{ fontSize: 20, fontWeight: 700 }}>{value}</div>
    </div>
  );
}

export function AiGovernanceWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<Tab>('Models');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [models, setModels] = useState<Model[]>([]);
  const [evaluations, setEvaluations] = useState<Evaluation[]>([]);
  const [biasChecks, setBiasChecks] = useState<BiasCheck[]>([]);
  const [incidents, setIncidents] = useState<Incident[]>([]);
  const [consentPolicies, setConsentPolicies] = useState<ConsentPolicy[]>([]);
  const [killSwitches, setKillSwitches] = useState<KillSwitch[]>([]);
  const [costCaps, setCostCaps] = useState<CostCap[]>([]);
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [sum, md, ev, bc, inc, cp, ks, cc] = await Promise.all([
        apiFetch<Summary>('/ai-governance/summary').catch(() => null),
        apiFetch<Model[]>('/ai-governance/models').catch(() => [] as Model[]),
        apiFetch<Evaluation[]>('/ai-governance/evaluations').catch(() => [] as Evaluation[]),
        apiFetch<BiasCheck[]>('/ai-governance/bias-checks').catch(() => [] as BiasCheck[]),
        apiFetch<Incident[]>('/ai-governance/incidents').catch(() => [] as Incident[]),
        apiFetch<ConsentPolicy[]>('/ai-governance/consent-policies').catch(() => [] as ConsentPolicy[]),
        apiFetch<KillSwitch[]>('/ai-governance/kill-switches').catch(() => [] as KillSwitch[]),
        apiFetch<CostCap[]>('/ai-governance/cost-caps').catch(() => [] as CostCap[]),
      ]);
      setSummary(sum);
      setModels(Array.isArray(md) ? md : []);
      setEvaluations(Array.isArray(ev) ? ev : []);
      setBiasChecks(Array.isArray(bc) ? bc : []);
      setIncidents(Array.isArray(inc) ? inc : []);
      setConsentPolicies(Array.isArray(cp) ? cp : []);
      setKillSwitches(Array.isArray(ks) ? ks : []);
      setCostCaps(Array.isArray(cc) ? cc : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load AI governance');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['aigovernance'], load);

  async function create(path: string, body: unknown, successMessage: string) {
    setBusy('create');
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method: 'POST', body: JSON.stringify(body) });
      setNotice(successMessage);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Request failed');
    } finally {
      setBusy(null);
    }
  }

  async function patchStatus(path: string, body: unknown, successMessage: string) {
    setBusy(`patch:${path}`);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method: 'PATCH', body: JSON.stringify(body) });
      setNotice(successMessage);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update status');
    } finally {
      setBusy(null);
    }
  }

  // --- model form -----------------------------------------------------------
  const [modelCode, setModelCode] = useState('');
  const [modelName, setModelName] = useState('');
  const [modelProvider, setModelProvider] = useState('');
  const [modelType, setModelType] = useState('LLM');
  const [modelVersion, setModelVersion] = useState('1.0.0');
  const [dataRegion, setDataRegion] = useState('IN');
  const [riskLevel, setRiskLevel] = useState('MEDIUM');

  async function createModel() {
    await create(
      '/ai-governance/models',
      { modelCode, name: modelName, provider: modelProvider, modelType, version: modelVersion, dataRegion, riskLevel },
      'Model registered',
    );
    setModelCode('');
    setModelName('');
    setModelProvider('');
  }

  // --- evaluation form ------------------------------------------------------
  const [evalModelId, setEvalModelId] = useState('');
  const [evalType, setEvalType] = useState('ACCURACY');
  const [datasetReference, setDatasetReference] = useState('');
  const [evalScore, setEvalScore] = useState('');
  const [evalThreshold, setEvalThreshold] = useState('');
  const [evalStatus, setEvalStatus] = useState('REVIEW');

  async function createEvaluation() {
    await create(
      '/ai-governance/evaluations',
      {
        modelId: evalModelId || models[0]?.id,
        evalType,
        datasetReference,
        score: Number(evalScore),
        threshold: Number(evalThreshold),
        status: evalStatus,
      },
      'Evaluation recorded',
    );
    setDatasetReference('');
    setEvalScore('');
    setEvalThreshold('');
  }

  // --- bias form ------------------------------------------------------------
  const [biasModelId, setBiasModelId] = useState('');
  const [biasAttribute, setBiasAttribute] = useState('GENDER');
  const [groupName, setGroupName] = useState('');
  const [sampleSize, setSampleSize] = useState('');
  const [metricValue, setMetricValue] = useState('');
  const [disparityRatio, setDisparityRatio] = useState('');

  async function createBiasCheck() {
    await create(
      '/ai-governance/bias-checks',
      {
        modelId: biasModelId || models[0]?.id,
        attribute: biasAttribute,
        groupName,
        sampleSize: Number(sampleSize || 0),
        metricValue: Number(metricValue),
        disparityRatio: Number(disparityRatio),
      },
      'Bias check recorded',
    );
    setGroupName('');
    setSampleSize('');
    setMetricValue('');
    setDisparityRatio('');
  }

  // --- incident form --------------------------------------------------------
  const [incidentTitle, setIncidentTitle] = useState('');
  const [incidentType, setIncidentType] = useState('HALLUCINATION');
  const [incidentSeverity, setIncidentSeverity] = useState('MEDIUM');
  const [incidentDescription, setIncidentDescription] = useState('');
  const [incidentModelId, setIncidentModelId] = useState('');

  async function createIncident() {
    await create(
      '/ai-governance/incidents',
      {
        modelId: incidentModelId || undefined,
        title: incidentTitle,
        incidentType,
        severity: incidentSeverity,
        description: incidentDescription,
      },
      'Incident reported',
    );
    setIncidentTitle('');
    setIncidentDescription('');
  }

  // --- consent form ---------------------------------------------------------
  const [policyName, setPolicyName] = useState('');
  const [purpose, setPurpose] = useState('');
  const [consentRequired, setConsentRequired] = useState('true');
  const [phiRedactionRequired, setPhiRedactionRequired] = useState('true');
  const [retentionDays, setRetentionDays] = useState('365');

  async function createConsentPolicy() {
    await create(
      '/ai-governance/consent-policies',
      {
        policyName,
        purpose,
        consentRequired: consentRequired === 'true',
        phiRedactionRequired: phiRedactionRequired === 'true',
        retentionDays: Number(retentionDays),
      },
      'Consent policy created',
    );
    setPolicyName('');
    setPurpose('');
  }

  // --- kill switch form -----------------------------------------------------
  const [killScope, setKillScope] = useState('GLOBAL');
  const [targetCode, setTargetCode] = useState('');
  const [killReason, setKillReason] = useState('');

  async function createKillSwitch() {
    await create(
      '/ai-governance/kill-switches',
      { scope: killScope, targetCode, active: true, reason: killReason },
      'Kill switch activated',
    );
    setTargetCode('');
    setKillReason('');
  }

  // --- cost cap form --------------------------------------------------------
  const [periodMonth, setPeriodMonth] = useState('');
  const [costCapInr, setCostCapInr] = useState('');
  const [spentInr, setSpentInr] = useState('');
  const [spentEdits, setSpentEdits] = useState<Record<string, string>>({});

  async function saveCostCap() {
    await create(
      '/ai-governance/cost-caps',
      { periodMonth, costCapInr: Number(costCapInr), spentInr: Number(spentInr || 0) },
      'Cost cap saved',
    );
    setPeriodMonth('');
    setCostCapInr('');
    setSpentInr('');
  }

  function modelLabel(modelId?: string | null): string {
    if (!modelId) return '-';
    const found = models.find((m) => m.id === modelId);
    return found ? `${found.modelCode} v${found.version}` : modelId;
  }

  return (
    <div>
      <PageHeader
        title={t('AI Governance & Model Operations')}
        description={t('Model registry, evaluations, bias checks, incidents, consent policies, kill switches and cost caps.')}
      />
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack direction="row" gap={10} wrap style={{ marginBottom: 14 }}>
        <SummaryCard cardLabel={t('Active models')} value={summary?.activeModels ?? 0} />
        <SummaryCard cardLabel={t('Failed evaluations')} value={summary?.failedEvaluations ?? 0} />
        <SummaryCard cardLabel={t('Open incidents')} value={summary?.openIncidents ?? 0} />
        <SummaryCard cardLabel={t('Active kill switches')} value={summary?.activeKillSwitches ?? 0} />
        <SummaryCard cardLabel={t('Cost cap exceeded')} value={summary?.costCapExceeded ?? 0} />
        <SummaryCard cardLabel={t('Active consent policies')} value={summary?.activeConsentPolicies ?? 0} />
      </Stack>

      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
        {TABS.map((name) => (
          <button
            key={name}
            type="button"
            onClick={() => setTab(name)}
            style={{
              padding: '7px 14px',
              border: '1px solid var(--sq-border)',
              borderRadius: 8,
              background: tab === name ? 'var(--sq-primary-soft)' : 'var(--sq-surface)',
              color: 'var(--sq-fg)',
              fontWeight: 600,
              fontSize: 13,
              fontFamily: 'inherit',
              cursor: 'pointer',
            }}
          >
            {name}
          </button>
        ))}
      </div>

      <div style={{ height: 16 }} />

      {tab === 'Models' ? (
        <Stack gap={12}>
          <Can anyOf="aigovernance:write:model">
            <ContentPanel>
              <Stack gap={12}>
                <Stack direction="row" gap={10} wrap>
                  <div style={{ width: 180 }}>
                    <Input label={t('Model code')} value={modelCode} onChange={(e) => setModelCode(e.target.value)} />
                  </div>
                  <div style={{ width: 220 }}>
                    <Input label={t('Name')} value={modelName} onChange={(e) => setModelName(e.target.value)} />
                  </div>
                  <div style={{ width: 180 }}>
                    <Input label={t('Provider')} value={modelProvider} onChange={(e) => setModelProvider(e.target.value)} />
                  </div>
                  <div style={{ width: 160 }}>
                    <Select label={t('Model type')} value={modelType} onChange={(e) => setModelType(e.target.value)}>
                      {MODEL_TYPES.map((type) => (
                        <option key={type} value={type}>
                          {label(type)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 120 }}>
                    <Input label={t('Version')} value={modelVersion} onChange={(e) => setModelVersion(e.target.value)} />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input label={t('Data region')} value={dataRegion} onChange={(e) => setDataRegion(e.target.value)} />
                  </div>
                  <div style={{ width: 140 }}>
                    <Select label={t('Risk level')} value={riskLevel} onChange={(e) => setRiskLevel(e.target.value)}>
                      {RISK_LEVELS.map((level) => (
                        <option key={level} value={level}>
                          {label(level)}
                        </option>
                      ))}
                    </Select>
                  </div>
                </Stack>
                <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                  <Button loading={busy === 'create'} onClick={() => void createModel()}>
                    {t('Create model')}
                  </Button>
                </div>
              </Stack>
            </ContentPanel>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Code')}</TableHead>
                  <TableHead>{t('Name')}</TableHead>
                  <TableHead>{t('Provider')}</TableHead>
                  <TableHead>{t('Type')}</TableHead>
                  <TableHead>{t('Version')}</TableHead>
                  <TableHead>{t('Risk')}</TableHead>
                  <TableHead>{t('Clinical')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {models.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No models registered yet.')}</TableCell>
                  </TableRow>
                ) : (
                  models.map((model) => (
                    <TableRow key={model.id}>
                      <TableCell>{model.modelCode}</TableCell>
                      <TableCell>{model.name}</TableCell>
                      <TableCell>{model.provider}</TableCell>
                      <TableCell>{label(model.modelType)}</TableCell>
                      <TableCell>{model.version}</TableCell>
                      <TableCell>
                        <Badge variant={model.riskLevel === 'HIGH' ? 'critical' : model.riskLevel === 'MEDIUM' ? 'warning' : 'success'}>
                          {label(model.riskLevel)}
                        </Badge>
                      </TableCell>
                      <TableCell>{label(model.approvedForClinical)}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(model.status)}>{label(model.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="aigovernance:write:model">
                          <Stack direction="row" gap={6} wrap>
                            {model.status !== 'ACTIVE' ? (
                              <Button
                                size="sm"
                                loading={busy === `patch:/ai-governance/models/${model.id}/status`}
                                onClick={() =>
                                  void patchStatus(
                                    `/ai-governance/models/${model.id}/status`,
                                    { status: 'ACTIVE', approvedForClinical: true },
                                    'Model activated',
                                  )
                                }
                              >
                                {t('Activate')}
                              </Button>
                            ) : null}
                            {model.status !== 'BLOCKED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                loading={busy === `patch:/ai-governance/models/${model.id}/status`}
                                onClick={() =>
                                  void patchStatus(
                                    `/ai-governance/models/${model.id}/status`,
                                    { status: 'BLOCKED' },
                                    'Model blocked',
                                  )
                                }
                              >
                                {t('Block')}
                              </Button>
                            ) : null}
                          </Stack>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Evaluations' ? (
        <Stack gap={12}>
          <Can anyOf="aigovernance:write:model">
            <ContentPanel>
              <Stack gap={12}>
                <Stack direction="row" gap={10} wrap>
                  <div style={{ width: 200 }}>
                    <Select label={t('Model')} value={evalModelId} onChange={(e) => setEvalModelId(e.target.value)}>
                      <option value="">{t('Select model')}</option>
                      {models.map((model) => (
                        <option key={model.id} value={model.id}>
                          {model.modelCode} v{model.version}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 160 }}>
                    <Select label={t('Eval type')} value={evalType} onChange={(e) => setEvalType(e.target.value)}>
                      {EVAL_TYPES.map((type) => (
                        <option key={type} value={type}>
                          {label(type)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 220 }}>
                    <Input label={t('Dataset reference')} value={datasetReference} onChange={(e) => setDatasetReference(e.target.value)} />
                  </div>
                  <div style={{ width: 110 }}>
                    <Input label={t('Score')} value={evalScore} onChange={(e) => setEvalScore(e.target.value)} />
                  </div>
                  <div style={{ width: 110 }}>
                    <Input label={t('Threshold')} value={evalThreshold} onChange={(e) => setEvalThreshold(e.target.value)} />
                  </div>
                  <div style={{ width: 140 }}>
                    <Select label={t('Evaluation status')} value={evalStatus} onChange={(e) => setEvalStatus(e.target.value)}>
                      {EVAL_STATUSES.map((status) => (
                        <option key={status} value={status}>
                          {label(status)}
                        </option>
                      ))}
                    </Select>
                  </div>
                </Stack>
                <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                  <Button loading={busy === 'create'} onClick={() => void createEvaluation()}>
                    {t('Create evaluation')}
                  </Button>
                </div>
              </Stack>
            </ContentPanel>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Model')}</TableHead>
                  <TableHead>{t('Type')}</TableHead>
                  <TableHead>{t('Dataset')}</TableHead>
                  <TableHead>{t('Score')}</TableHead>
                  <TableHead>{t('Threshold')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Evaluated')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {evaluations.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No evaluations recorded yet.')}</TableCell>
                  </TableRow>
                ) : (
                  evaluations.map((ev) => (
                    <TableRow key={ev.id}>
                      <TableCell>{modelLabel(ev.modelId)}</TableCell>
                      <TableCell>{label(ev.evalType)}</TableCell>
                      <TableCell>{ev.datasetReference}</TableCell>
                      <TableCell>{ev.score}</TableCell>
                      <TableCell>{ev.threshold}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(ev.status)}>{label(ev.status)}</Badge>
                      </TableCell>
                      <TableCell>{formatIndianDateTime(ev.evaluatedAt)}</TableCell>
                      <TableCell>
                        <Can anyOf="aigovernance:write:model">
                          <Stack direction="row" gap={6} wrap>
                            {EVAL_STATUSES.filter((status) => status !== ev.status).map((status) => (
                              <Button
                                key={status}
                                size="sm"
                                variant="outline"
                                loading={busy === `patch:/ai-governance/evaluations/${ev.id}/status`}
                                onClick={() =>
                                  void patchStatus(
                                    `/ai-governance/evaluations/${ev.id}/status`,
                                    { status },
                                    `Evaluation marked ${status.toLowerCase()}`,
                                  )
                                }
                              >
                                {label(status)}
                              </Button>
                            ))}
                          </Stack>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Bias checks' ? (
        <Stack gap={12}>
          <Can anyOf="aigovernance:write:model">
            <ContentPanel>
              <Stack gap={12}>
                <Stack direction="row" gap={10} wrap>
                  <div style={{ width: 200 }}>
                    <Select label={t('Model')} value={biasModelId} onChange={(e) => setBiasModelId(e.target.value)}>
                      <option value="">{t('Select model')}</option>
                      {models.map((model) => (
                        <option key={model.id} value={model.id}>
                          {model.modelCode} v{model.version}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 150 }}>
                    <Select label={t('Attribute')} value={biasAttribute} onChange={(e) => setBiasAttribute(e.target.value)}>
                      {BIAS_ATTRIBUTES.map((attr) => (
                        <option key={attr} value={attr}>
                          {label(attr)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 180 }}>
                    <Input label={t('Group name')} value={groupName} onChange={(e) => setGroupName(e.target.value)} />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input label={t('Sample size')} value={sampleSize} onChange={(e) => setSampleSize(e.target.value)} />
                  </div>
                  <div style={{ width: 130 }}>
                    <Input label={t('Metric value')} value={metricValue} onChange={(e) => setMetricValue(e.target.value)} />
                  </div>
                  <div style={{ width: 140 }}>
                    <Input label={t('Disparity ratio')} value={disparityRatio} onChange={(e) => setDisparityRatio(e.target.value)} />
                  </div>
                </Stack>
                <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                  <Button loading={busy === 'create'} onClick={() => void createBiasCheck()}>
                    {t('Create bias check')}
                  </Button>
                </div>
              </Stack>
            </ContentPanel>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Model')}</TableHead>
                  <TableHead>{t('Attribute')}</TableHead>
                  <TableHead>{t('Group')}</TableHead>
                  <TableHead>{t('Sample size')}</TableHead>
                  <TableHead>{t('Metric')}</TableHead>
                  <TableHead>{t('Disparity')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {biasChecks.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No bias checks recorded yet.')}</TableCell>
                  </TableRow>
                ) : (
                  biasChecks.map((check) => (
                    <TableRow key={check.id}>
                      <TableCell>{modelLabel(check.modelId)}</TableCell>
                      <TableCell>{label(check.attribute)}</TableCell>
                      <TableCell>{check.groupName}</TableCell>
                      <TableCell>{check.sampleSize}</TableCell>
                      <TableCell>{check.metricValue}</TableCell>
                      <TableCell>{check.disparityRatio}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(check.status)}>{label(check.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="aigovernance:write:model">
                          <Stack direction="row" gap={6} wrap>
                            {BIAS_STATUSES.filter((status) => status !== check.status).map((status) => (
                              <Button
                                key={status}
                                size="sm"
                                variant="outline"
                                loading={busy === `patch:/ai-governance/bias-checks/${check.id}/status`}
                                onClick={() =>
                                  void patchStatus(
                                    `/ai-governance/bias-checks/${check.id}/status`,
                                    { status },
                                    `Bias check marked ${status.toLowerCase()}`,
                                  )
                                }
                              >
                                {label(status)}
                              </Button>
                            ))}
                          </Stack>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Incidents' ? (
        <Stack gap={12}>
          <Can anyOf="aigovernance:manage:governance">
            <ContentPanel>
              <Stack gap={12}>
                <Stack direction="row" gap={10} wrap>
                  <div style={{ width: 240 }}>
                    <Input label={t('Incident title')} value={incidentTitle} onChange={(e) => setIncidentTitle(e.target.value)} />
                  </div>
                  <div style={{ width: 170 }}>
                    <Select label={t('Incident type')} value={incidentType} onChange={(e) => setIncidentType(e.target.value)}>
                      {INCIDENT_TYPES.map((type) => (
                        <option key={type} value={type}>
                          {label(type)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 140 }}>
                    <Select label={t('Severity')} value={incidentSeverity} onChange={(e) => setIncidentSeverity(e.target.value)}>
                      {SEVERITIES.map((sev) => (
                        <option key={sev} value={sev}>
                          {label(sev)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 200 }}>
                    <Select label={t('Affected model')} value={incidentModelId} onChange={(e) => setIncidentModelId(e.target.value)}>
                      <option value="">{t('None')}</option>
                      {models.map((model) => (
                        <option key={model.id} value={model.id}>
                          {model.modelCode} v{model.version}
                        </option>
                      ))}
                    </Select>
                  </div>
                </Stack>
                <Textarea
                  label={t('Description')}
                  rows={3}
                  value={incidentDescription}
                  onChange={(e) => setIncidentDescription(e.target.value)}
                />
                <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                  <Button loading={busy === 'create'} onClick={() => void createIncident()}>
                    {t('Report incident')}
                  </Button>
                </div>
              </Stack>
            </ContentPanel>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Title')}</TableHead>
                  <TableHead>{t('Type')}</TableHead>
                  <TableHead>{t('Severity')}</TableHead>
                  <TableHead>{t('Model')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Reported')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {incidents.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No incidents reported yet.')}</TableCell>
                  </TableRow>
                ) : (
                  incidents.map((incident) => (
                    <TableRow key={incident.id}>
                      <TableCell>{incident.title}</TableCell>
                      <TableCell>{label(incident.incidentType)}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(incident.severity)}>{label(incident.severity)}</Badge>
                      </TableCell>
                      <TableCell>{modelLabel(incident.modelId)}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(incident.status)}>{label(incident.status)}</Badge>
                      </TableCell>
                      <TableCell>{formatIndianDateTime(incident.reportedAt)}</TableCell>
                      <TableCell>
                        <Can anyOf="aigovernance:manage:governance">
                          <Stack direction="row" gap={6} wrap>
                            {INCIDENT_STATUSES.filter((status) => status !== incident.status).map((status) => (
                              <Button
                                key={status}
                                size="sm"
                                variant="outline"
                                loading={busy === `patch:/ai-governance/incidents/${incident.id}/status`}
                                onClick={() =>
                                  void patchStatus(
                                    `/ai-governance/incidents/${incident.id}/status`,
                                    { status },
                                    `Incident marked ${status.toLowerCase()}`,
                                  )
                                }
                              >
                                {label(status)}
                              </Button>
                            ))}
                          </Stack>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Consent policies' ? (
        <Stack gap={12}>
          <Can anyOf="aigovernance:manage:governance">
            <ContentPanel>
              <Stack gap={12}>
                <Stack direction="row" gap={10} wrap>
                  <div style={{ width: 220 }}>
                    <Input label={t('Policy name')} value={policyName} onChange={(e) => setPolicyName(e.target.value)} />
                  </div>
                  <div style={{ width: 260 }}>
                    <Input label={t('Purpose')} value={purpose} onChange={(e) => setPurpose(e.target.value)} />
                  </div>
                  <div style={{ width: 140 }}>
                    <Select label={t('Consent required')} value={consentRequired} onChange={(e) => setConsentRequired(e.target.value)}>
                      <option value="true">{t('Yes')}</option>
                      <option value="false">{t('No')}</option>
                    </Select>
                  </div>
                  <div style={{ width: 170 }}>
                    <Select
                      label={t('PHI redaction required')}
                      value={phiRedactionRequired}
                      onChange={(e) => setPhiRedactionRequired(e.target.value)}
                    >
                      <option value="true">{t('Yes')}</option>
                      <option value="false">{t('No')}</option>
                    </Select>
                  </div>
                  <div style={{ width: 130 }}>
                    <Input label={t('Retention days')} value={retentionDays} onChange={(e) => setRetentionDays(e.target.value)} />
                  </div>
                </Stack>
                <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                  <Button loading={busy === 'create'} onClick={() => void createConsentPolicy()}>
                    {t('Create consent policy')}
                  </Button>
                </div>
              </Stack>
            </ContentPanel>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Policy')}</TableHead>
                  <TableHead>{t('Purpose')}</TableHead>
                  <TableHead>{t('Consent')}</TableHead>
                  <TableHead>{t('PHI redaction')}</TableHead>
                  <TableHead>{t('Retention days')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {consentPolicies.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No consent policies defined yet.')}</TableCell>
                  </TableRow>
                ) : (
                  consentPolicies.map((policy) => (
                    <TableRow key={policy.id}>
                      <TableCell>{policy.policyName}</TableCell>
                      <TableCell>{policy.purpose}</TableCell>
                      <TableCell>{label(policy.consentRequired)}</TableCell>
                      <TableCell>{label(policy.phiRedactionRequired)}</TableCell>
                      <TableCell>{policy.retentionDays}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(policy.status)}>{label(policy.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="aigovernance:manage:governance">
                          <Stack direction="row" gap={6} wrap>
                            {CONSENT_STATUSES.filter((status) => status !== policy.status).map((status) => (
                              <Button
                                key={status}
                                size="sm"
                                variant="outline"
                                loading={busy === `patch:/ai-governance/consent-policies/${policy.id}/status`}
                                onClick={() =>
                                  void patchStatus(
                                    `/ai-governance/consent-policies/${policy.id}/status`,
                                    { status },
                                    `Consent policy marked ${status.toLowerCase()}`,
                                  )
                                }
                              >
                                {label(status)}
                              </Button>
                            ))}
                          </Stack>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Kill switches' ? (
        <Stack gap={12}>
          <Can anyOf="aigovernance:manage:governance">
            <ContentPanel>
              <Stack gap={12}>
                <Stack direction="row" gap={10} wrap>
                  <div style={{ width: 160 }}>
                    <Select label={t('Scope')} value={killScope} onChange={(e) => setKillScope(e.target.value)}>
                      {KILL_SWITCH_SCOPES.map((scope) => (
                        <option key={scope} value={scope}>
                          {label(scope)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 200 }}>
                    <Input label={t('Target code')} value={targetCode} onChange={(e) => setTargetCode(e.target.value)} />
                  </div>
                  <div style={{ width: 300 }}>
                    <Input label={t('Reason')} value={killReason} onChange={(e) => setKillReason(e.target.value)} />
                  </div>
                </Stack>
                <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                  <Button loading={busy === 'create'} onClick={() => void createKillSwitch()}>
                    {t('Create kill switch')}
                  </Button>
                </div>
              </Stack>
            </ContentPanel>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Scope')}</TableHead>
                  <TableHead>{t('Target')}</TableHead>
                  <TableHead>{t('Active')}</TableHead>
                  <TableHead>{t('Reason')}</TableHead>
                  <TableHead>{t('Activated')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {killSwitches.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No kill switches configured yet.')}</TableCell>
                  </TableRow>
                ) : (
                  killSwitches.map((kill) => (
                    <TableRow key={kill.id}>
                      <TableCell>{label(kill.scope)}</TableCell>
                      <TableCell>{kill.targetCode}</TableCell>
                      <TableCell>
                        <Badge variant={kill.active ? 'critical' : 'success'}>{label(kill.active)}</Badge>
                      </TableCell>
                      <TableCell>{kill.reason ?? '-'}</TableCell>
                      <TableCell>{formatIndianDateTime(kill.activatedAt)}</TableCell>
                      <TableCell>
                        <Can anyOf="aigovernance:manage:governance">
                          <Button
                            size="sm"
                            variant="outline"
                            loading={busy === `patch:/ai-governance/kill-switches/${kill.id}/status`}
                            onClick={() =>
                              void patchStatus(
                                `/ai-governance/kill-switches/${kill.id}/status`,
                                { active: !kill.active },
                                kill.active ? 'Kill switch deactivated' : 'Kill switch activated',
                              )
                            }
                          >
                            {kill.active ? t('Deactivate') : t('Activate')}
                          </Button>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Cost caps' ? (
        <Stack gap={12}>
          <Can anyOf="aigovernance:manage:governance">
            <ContentPanel>
              <Stack gap={12}>
                <Stack direction="row" gap={10} wrap>
                  <div style={{ width: 160 }}>
                    <Input label={t('Period month')} placeholder="YYYY-MM" value={periodMonth} onChange={(e) => setPeriodMonth(e.target.value)} />
                  </div>
                  <div style={{ width: 160 }}>
                    <Input label={t('Cost cap INR')} value={costCapInr} onChange={(e) => setCostCapInr(e.target.value)} />
                  </div>
                  <div style={{ width: 160 }}>
                    <Input label={t('Spent INR')} value={spentInr} onChange={(e) => setSpentInr(e.target.value)} />
                  </div>
                </Stack>
                <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                  <Button loading={busy === 'create'} onClick={() => void saveCostCap()}>
                    {t('Save cost cap')}
                  </Button>
                </div>
              </Stack>
            </ContentPanel>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Period')}</TableHead>
                  <TableHead>{t('Cost cap INR')}</TableHead>
                  <TableHead>{t('Spent INR')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Update spend')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {costCaps.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No cost caps configured yet.')}</TableCell>
                  </TableRow>
                ) : (
                  costCaps.map((cap) => (
                    <TableRow key={cap.id}>
                      <TableCell>{cap.periodMonth}</TableCell>
                      <TableCell>{cap.costCapInr}</TableCell>
                      <TableCell>{cap.spentInr}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(cap.status)}>{label(cap.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="aigovernance:manage:governance">
                          <Stack direction="row" gap={6}>
                            <input
                              aria-label={`Spent INR ${cap.periodMonth}`}
                              value={spentEdits[cap.id] ?? String(cap.spentInr)}
                              onChange={(e) => setSpentEdits((prev) => ({ ...prev, [cap.id]: e.target.value }))}
                              style={{
                                width: 100,
                                padding: '4px 8px',
                                border: '1px solid var(--sq-border)',
                                borderRadius: 6,
                                background: 'var(--sq-surface)',
                                color: 'var(--sq-fg)',
                              }}
                            />
                            <Button
                              size="sm"
                              variant="outline"
                              loading={busy === `patch:/ai-governance/cost-caps/${cap.id}/status`}
                              onClick={() =>
                                void patchStatus(
                                  `/ai-governance/cost-caps/${cap.id}/status`,
                                  { spentInr: Number(spentEdits[cap.id] ?? cap.spentInr) },
                                  'Cost cap updated',
                                )
                              }
                            >
                              {t('Update spend')}
                            </Button>
                          </Stack>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}
    </div>
  );
}
