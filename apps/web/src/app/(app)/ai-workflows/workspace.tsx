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
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const DEPLOYMENT_MODES = ['ON_PREM', 'EDGE', 'INDIAN_CLOUD', 'CLOUD'];
const REDACTION_ENTITIES = ['NAME', 'PHONE', 'ABHA', 'AADHAAR', 'ADDRESS'];
const REDACTION_ACTIONS = ['MASK', 'REDACT', 'BLOCK'];
const VALIDATION_OUTCOMES = ['PASS', 'FAIL', 'WARN'];
const WORKFLOW_TRIGGERS = ['MANUAL', 'SCHEDULED', 'EVENT'];

interface DeploymentProfile {
  id: string;
  profileName: string;
  deploymentMode: string;
  region: string | null;
  modelEndpoint: string | null;
  status: string;
  activatedAt: string | null;
}

interface RedactionRule {
  id: string;
  entityType: string;
  action: string;
  active: boolean;
}

interface ConsentRoutingRule {
  id: string;
  purpose: string;
  consentRequired: boolean;
  routingScope: string | null;
  status: string;
}

interface ValidationRun {
  id: string;
  modelCode: string;
  datasetRef: string | null;
  metric: string;
  score: number;
  threshold: number;
  status: string;
  ranAt: string | null;
}

interface Workflow {
  id: string;
  workflowCode: string;
  name: string;
  triggerType: string | null;
  status: string;
}

interface WorkflowRun {
  id: string;
  workflowId: string | null;
  status: string;
  startedAt: string | null;
  completedAt: string | null;
  outcome: string | null;
}

interface WorkflowStep {
  id: string;
  workflowRunId: string | null;
  stepOrder: number;
  stepName: string;
  status: string;
  requiresApproval: boolean;
  output: string | null;
}

interface RollbackCheckpoint {
  id: string;
  workflowRunId: string | null;
  checkpointRef: string;
  status: string;
  rolledBackAt: string | null;
}

interface ApprovalGate {
  id: string;
  workflowId: string | null;
  gateName: string;
  approverRole: string;
  status: string;
}

interface Summary {
  deploymentProfiles: number;
  activeDeployments: number;
  activeRedactionRules: number;
  activeConsentRules: number;
  validationPassed: number;
  validationFailed: number;
  activeWorkflows: number;
  openRuns: number;
  rolledBackRuns: number;
  pendingSteps: number;
  rollbackCheckpoints: number;
  activeGates: number;
}

const emptyProfileForm = { profileName: '', deploymentMode: 'ON_PREM', region: '', modelEndpoint: '' };
const emptyRedactionForm = { entityType: 'NAME', action: 'MASK' };
const emptyConsentForm = { purpose: '', consentRequired: true, routingScope: '' };
const emptyValidationForm = {
  modelCode: '',
  datasetRef: '',
  metric: '',
  score: '',
  threshold: '',
  status: 'PASS',
};
const emptyWorkflowForm = { workflowCode: '', name: '', triggerType: 'MANUAL' };
const emptyRunForm = { workflowId: '', outcome: '' };
const emptyStepForm = { workflowRunId: '', stepOrder: '1', stepName: '', requiresApproval: true };
const emptyCheckpointForm = { workflowRunId: '', checkpointRef: '' };
const emptyGateForm = { workflowId: '', gateName: '', approverRole: 'DOCTOR' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'PASS', 'COMPLETED', 'APPROVED'].includes(upper)) return 'success';
  if (['FAIL', 'FAILED', 'REJECTED', 'INACTIVE', 'RETIRED'].includes(upper)) return 'critical';
  if (['DRAFT', 'QUEUED', 'PENDING', 'WARN'].includes(upper)) return 'warning';
  if (['RUNNING'].includes(upper)) return 'information';
  return 'neutral';
}

export function AiWorkflowsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('deployment');
  const [profiles, setProfiles] = useState<DeploymentProfile[]>([]);
  const [redactions, setRedactions] = useState<RedactionRule[]>([]);
  const [consents, setConsents] = useState<ConsentRoutingRule[]>([]);
  const [validations, setValidations] = useState<ValidationRun[]>([]);
  const [workflows, setWorkflows] = useState<Workflow[]>([]);
  const [runs, setRuns] = useState<WorkflowRun[]>([]);
  const [steps, setSteps] = useState<WorkflowStep[]>([]);
  const [checkpoints, setCheckpoints] = useState<RollbackCheckpoint[]>([]);
  const [gates, setGates] = useState<ApprovalGate[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [profileForm, setProfileForm] = useState(emptyProfileForm);
  const [redactionForm, setRedactionForm] = useState(emptyRedactionForm);
  const [consentForm, setConsentForm] = useState(emptyConsentForm);
  const [validationForm, setValidationForm] = useState(emptyValidationForm);
  const [workflowForm, setWorkflowForm] = useState(emptyWorkflowForm);
  const [runForm, setRunForm] = useState(emptyRunForm);
  const [stepForm, setStepForm] = useState(emptyStepForm);
  const [checkpointForm, setCheckpointForm] = useState(emptyCheckpointForm);
  const [gateForm, setGateForm] = useState(emptyGateForm);

  const load = useCallback(async () => {
    try {
      const [dep, red, con, val, wf, run, stp, chk, gate, sum] = await Promise.all([
        apiFetch<DeploymentProfile[]>('/ai-flow/deployment-profiles').catch(() => [] as DeploymentProfile[]),
        apiFetch<RedactionRule[]>('/ai-flow/redaction-rules').catch(() => [] as RedactionRule[]),
        apiFetch<ConsentRoutingRule[]>('/ai-flow/consent-routing').catch(() => [] as ConsentRoutingRule[]),
        apiFetch<ValidationRun[]>('/ai-flow/validation-runs').catch(() => [] as ValidationRun[]),
        apiFetch<Workflow[]>('/ai-flow/workflows').catch(() => [] as Workflow[]),
        apiFetch<WorkflowRun[]>('/ai-flow/workflow-runs').catch(() => [] as WorkflowRun[]),
        apiFetch<WorkflowStep[]>('/ai-flow/workflow-steps').catch(() => [] as WorkflowStep[]),
        apiFetch<RollbackCheckpoint[]>('/ai-flow/rollback-checkpoints').catch(() => [] as RollbackCheckpoint[]),
        apiFetch<ApprovalGate[]>('/ai-flow/approval-gates').catch(() => [] as ApprovalGate[]),
        apiFetch<Summary>('/ai-flow/summary').catch(() => null),
      ]);
      setProfiles(Array.isArray(dep) ? dep : []);
      setRedactions(Array.isArray(red) ? red : []);
      setConsents(Array.isArray(con) ? con : []);
      setValidations(Array.isArray(val) ? val : []);
      setWorkflows(Array.isArray(wf) ? wf : []);
      setRuns(Array.isArray(run) ? run : []);
      setSteps(Array.isArray(stp) ? stp : []);
      setCheckpoints(Array.isArray(chk) ? chk : []);
      setGates(Array.isArray(gate) ? gate : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load AI workflows workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['aiflow'], load);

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

  async function createProfile() {
    const ok = await act('/ai-flow/deployment-profiles', 'profile', {
      profileName: profileForm.profileName,
      deploymentMode: profileForm.deploymentMode,
      region: profileForm.region || null,
      modelEndpoint: profileForm.modelEndpoint || null,
    });
    if (ok) {
      setProfileForm(emptyProfileForm);
      setNotice('Deployment profile created.');
    }
  }

  async function createRedaction() {
    const ok = await act('/ai-flow/redaction-rules', 'redaction', {
      entityType: redactionForm.entityType,
      action: redactionForm.action,
    });
    if (ok) {
      setRedactionForm(emptyRedactionForm);
      setNotice('Redaction rule created.');
    }
  }

  async function createConsent() {
    const ok = await act('/ai-flow/consent-routing', 'consent', {
      purpose: consentForm.purpose,
      consentRequired: consentForm.consentRequired,
      routingScope: consentForm.routingScope || null,
    });
    if (ok) {
      setConsentForm(emptyConsentForm);
      setNotice('Consent routing rule created.');
    }
  }

  async function createValidation() {
    const ok = await act('/ai-flow/validation-runs', 'validation', {
      modelCode: validationForm.modelCode,
      datasetRef: validationForm.datasetRef || null,
      metric: validationForm.metric,
      score: Number(validationForm.score),
      threshold: Number(validationForm.threshold),
      status: validationForm.status,
    });
    if (ok) {
      setValidationForm(emptyValidationForm);
      setNotice('Validation run recorded.');
    }
  }

  async function createWorkflow() {
    const ok = await act('/ai-flow/workflows', 'workflow', {
      workflowCode: workflowForm.workflowCode,
      name: workflowForm.name,
      triggerType: workflowForm.triggerType,
    });
    if (ok) {
      setWorkflowForm(emptyWorkflowForm);
      setNotice('Workflow created.');
    }
  }

  async function createRun() {
    const ok = await act('/ai-flow/workflow-runs', 'run', {
      workflowId: runForm.workflowId || null,
      outcome: runForm.outcome || null,
    });
    if (ok) {
      setRunForm(emptyRunForm);
      setNotice('Workflow run queued.');
    }
  }

  async function createStep() {
    const ok = await act('/ai-flow/workflow-steps', 'step', {
      workflowRunId: stepForm.workflowRunId || null,
      stepOrder: Number(stepForm.stepOrder),
      stepName: stepForm.stepName,
      requiresApproval: stepForm.requiresApproval,
    });
    if (ok) {
      setStepForm(emptyStepForm);
      setNotice('Workflow step created.');
    }
  }

  async function createCheckpoint() {
    const ok = await act('/ai-flow/rollback-checkpoints', 'checkpoint', {
      workflowRunId: checkpointForm.workflowRunId || null,
      checkpointRef: checkpointForm.checkpointRef,
    });
    if (ok) {
      setCheckpointForm(emptyCheckpointForm);
      setNotice('Rollback checkpoint created.');
    }
  }

  async function createGate() {
    const ok = await act('/ai-flow/approval-gates', 'gate', {
      workflowId: gateForm.workflowId || null,
      gateName: gateForm.gateName,
      approverRole: gateForm.approverRole,
    });
    if (ok) {
      setGateForm(emptyGateForm);
      setNotice('Approval gate created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active deployments', value: String(summary.activeDeployments ?? 0) },
        { label: 'Active redaction rules', value: String(summary.activeRedactionRules ?? 0) },
        { label: 'Active consent rules', value: String(summary.activeConsentRules ?? 0) },
        { label: 'Validation passed', value: String(summary.validationPassed ?? 0) },
        { label: 'Validation failed', value: String(summary.validationFailed ?? 0) },
        { label: 'Active workflows', value: String(summary.activeWorkflows ?? 0) },
        { label: 'Open runs', value: String(summary.openRuns ?? 0) },
        { label: 'Pending steps', value: String(summary.pendingSteps ?? 0) },
        { label: 'Active gates', value: String(summary.activeGates ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('AI Deployment & Agentic Workflows')}
        description="AI deployment profiles, PHI redaction, consent routing, validation runs and approval-gated agentic workflows."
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
            <TabsTrigger value="deployment">Deployment</TabsTrigger>
            <TabsTrigger value="redaction">Redaction</TabsTrigger>
            <TabsTrigger value="consent">Consent routing</TabsTrigger>
            <TabsTrigger value="validation">Validation</TabsTrigger>
            <TabsTrigger value="workflows">Workflows</TabsTrigger>
            <TabsTrigger value="runs">Runs</TabsTrigger>
            <TabsTrigger value="steps">Steps</TabsTrigger>
            <TabsTrigger value="rollbacks">Rollbacks</TabsTrigger>
            <TabsTrigger value="gates">Gates</TabsTrigger>
          </TabsList>

          <TabsContent value="deployment">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Profile</TableHead>
                      <TableHead>Mode</TableHead>
                      <TableHead>Region</TableHead>
                      <TableHead>Model endpoint</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Activated at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {profiles.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No deployment profiles recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {profiles.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.profileName}</TableCell>
                        <TableCell>{row.deploymentMode}</TableCell>
                        <TableCell>{row.region ?? '-'}</TableCell>
                        <TableCell>{row.modelEndpoint ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.activatedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="aiflow:manage:deployment">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `dep-${row.id}`}
                                  onClick={() => void act(`/ai-flow/deployment-profiles/${row.id}/status`, `dep-${row.id}`, { status: 'INACTIVE' }, 'PATCH')}
                                >
                                  Deactivate
                                </Button>
                              ) : (
                                <Button
                                  size="sm"
                                  disabled={busy === `dep-${row.id}`}
                                  onClick={() => void act(`/ai-flow/deployment-profiles/${row.id}/status`, `dep-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                                >
                                  Activate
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

              <Can anyOf="aiflow:manage:deployment">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New deployment profile</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Profile name" value={profileForm.profileName} onChange={(e) => setProfileForm({ ...profileForm, profileName: e.target.value })} />
                    <Select label="Deployment mode" value={profileForm.deploymentMode} onChange={(e) => setProfileForm({ ...profileForm, deploymentMode: e.target.value })}>
                      {DEPLOYMENT_MODES.map((m) => (
                        <option key={m} value={m}>
                          {m}
                        </option>
                      ))}
                    </Select>
                    <Input label="Region" value={profileForm.region} onChange={(e) => setProfileForm({ ...profileForm, region: e.target.value })} />
                    <Input label="Model endpoint" value={profileForm.modelEndpoint} onChange={(e) => setProfileForm({ ...profileForm, modelEndpoint: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'profile' || !profileForm.profileName.trim()} onClick={() => void createProfile()}>
                      Create deployment profile
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="redaction">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Entity type</TableHead>
                      <TableHead>Action</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {redactions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No PHI redaction rules recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {redactions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.entityType}</TableCell>
                        <TableCell>{row.action}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.active ? 'ACTIVE' : 'INACTIVE')}>{row.active ? 'ACTIVE' : 'INACTIVE'}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="aiflow:manage:deployment">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `red-${row.id}`}
                              onClick={() => void act(`/ai-flow/redaction-rules/${row.id}/status`, `red-${row.id}`, { status: row.active ? 'INACTIVE' : 'ACTIVE' }, 'PATCH')}
                            >
                              {row.active ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="aiflow:manage:deployment">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New redaction rule</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Select label="Entity type" value={redactionForm.entityType} onChange={(e) => setRedactionForm({ ...redactionForm, entityType: e.target.value })}>
                      {REDACTION_ENTITIES.map((entity) => (
                        <option key={entity} value={entity}>
                          {entity}
                        </option>
                      ))}
                    </Select>
                    <Select label="Redaction action" value={redactionForm.action} onChange={(e) => setRedactionForm({ ...redactionForm, action: e.target.value })}>
                      {REDACTION_ACTIONS.map((action) => (
                        <option key={action} value={action}>
                          {action}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'redaction'} onClick={() => void createRedaction()}>
                      Create redaction rule
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="consent">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Purpose</TableHead>
                      <TableHead>Consent required</TableHead>
                      <TableHead>Routing scope</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {consents.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No consent routing rules recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {consents.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.purpose}</TableCell>
                        <TableCell>{row.consentRequired ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{row.routingScope ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="aiflow:manage:deployment">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `con-${row.id}`}
                              onClick={() => void act(`/ai-flow/consent-routing/${row.id}/status`, `con-${row.id}`, { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' }, 'PATCH')}
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="aiflow:manage:deployment">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New consent routing rule</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Consent purpose" value={consentForm.purpose} onChange={(e) => setConsentForm({ ...consentForm, purpose: e.target.value })} />
                    <Input label="Routing scope" value={consentForm.routingScope} onChange={(e) => setConsentForm({ ...consentForm, routingScope: e.target.value })} />
                  </div>
                  <label style={{ display: 'flex', gap: 6, alignItems: 'center', margin: '10px 0' }}>
                    <input
                      type="checkbox"
                      checked={consentForm.consentRequired}
                      onChange={(e) => setConsentForm({ ...consentForm, consentRequired: e.target.checked })}
                    />
                    Consent required
                  </label>
                  <Button disabled={busy === 'consent' || !consentForm.purpose.trim()} onClick={() => void createConsent()}>
                    Create consent route
                  </Button>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="validation">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Model</TableHead>
                      <TableHead>Dataset</TableHead>
                      <TableHead>Metric</TableHead>
                      <TableHead>Score</TableHead>
                      <TableHead>Threshold</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Ran at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {validations.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No validation runs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {validations.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.modelCode}</TableCell>
                        <TableCell>{row.datasetRef ?? '-'}</TableCell>
                        <TableCell>{row.metric}</TableCell>
                        <TableCell>{row.score}</TableCell>
                        <TableCell>{row.threshold}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.ranAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="aiflow:manage:deployment">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record validation run</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Validation model code" value={validationForm.modelCode} onChange={(e) => setValidationForm({ ...validationForm, modelCode: e.target.value })} />
                    <Input label="Validation dataset ref" value={validationForm.datasetRef} onChange={(e) => setValidationForm({ ...validationForm, datasetRef: e.target.value })} />
                    <Input label="Validation metric" value={validationForm.metric} onChange={(e) => setValidationForm({ ...validationForm, metric: e.target.value })} />
                    <Input label="Validation score" value={validationForm.score} onChange={(e) => setValidationForm({ ...validationForm, score: e.target.value })} />
                    <Input label="Validation threshold" value={validationForm.threshold} onChange={(e) => setValidationForm({ ...validationForm, threshold: e.target.value })} />
                    <Select label="Validation outcome" value={validationForm.status} onChange={(e) => setValidationForm({ ...validationForm, status: e.target.value })}>
                      {VALIDATION_OUTCOMES.map((outcome) => (
                        <option key={outcome} value={outcome}>
                          {outcome}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={
                        busy === 'validation' ||
                        !validationForm.modelCode.trim() ||
                        !validationForm.metric.trim() ||
                        !validationForm.score.trim() ||
                        !validationForm.threshold.trim()
                      }
                      onClick={() => void createValidation()}
                    >
                      Record validation run
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="workflows">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Trigger</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {workflows.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No workflows recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {workflows.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.workflowCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.triggerType ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="aiflow:write:workflow">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `wf-${row.id}`}
                                  onClick={() => void act(`/ai-flow/workflows/${row.id}/status`, `wf-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                                >
                                  Activate
                                </Button>
                              ) : null}
                              {row.status === 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `wf-${row.id}`}
                                  onClick={() => void act(`/ai-flow/workflows/${row.id}/status`, `wf-${row.id}`, { status: 'RETIRED' }, 'PATCH')}
                                >
                                  Retire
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

              <Can anyOf="aiflow:write:workflow">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New workflow</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Workflow code" value={workflowForm.workflowCode} onChange={(e) => setWorkflowForm({ ...workflowForm, workflowCode: e.target.value })} />
                    <Input label="Workflow name" value={workflowForm.name} onChange={(e) => setWorkflowForm({ ...workflowForm, name: e.target.value })} />
                    <Select label="Workflow trigger" value={workflowForm.triggerType} onChange={(e) => setWorkflowForm({ ...workflowForm, triggerType: e.target.value })}>
                      {WORKFLOW_TRIGGERS.map((trigger) => (
                        <option key={trigger} value={trigger}>
                          {trigger}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'workflow' || !workflowForm.workflowCode.trim() || !workflowForm.name.trim()}
                      onClick={() => void createWorkflow()}
                    >
                      Create workflow
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="runs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Workflow</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Started at</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead>Outcome</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {runs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No workflow runs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {runs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.workflowId ? row.workflowId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.startedAt ?? '-'}</TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>{row.outcome ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="aiflow:write:workflow">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `run-${row.id}`}
                                  onClick={() => void act(`/ai-flow/workflow-runs/${row.id}/status`, `run-${row.id}`, { status: 'RUNNING' }, 'PATCH')}
                                >
                                  Start
                                </Button>
                              ) : null}
                              {row.status === 'RUNNING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `run-${row.id}`}
                                    onClick={() => void act(`/ai-flow/workflow-runs/${row.id}/status`, `run-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `run-${row.id}`}
                                    onClick={() => void act(`/ai-flow/workflow-runs/${row.id}/status`, `run-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                  >
                                    Fail
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `run-${row.id}`}
                                    onClick={() => void act(`/ai-flow/workflow-runs/${row.id}/status`, `run-${row.id}`, { status: 'ROLLED_BACK' }, 'PATCH')}
                                  >
                                    Roll back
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

              <Can anyOf="aiflow:write:workflow">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue workflow run</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Run workflow ID" value={runForm.workflowId} onChange={(e) => setRunForm({ ...runForm, workflowId: e.target.value })} />
                    <Input label="Run outcome" value={runForm.outcome} onChange={(e) => setRunForm({ ...runForm, outcome: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'run'} onClick={() => void createRun()}>
                      Queue workflow run
                    </Button>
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
                      <TableHead>Run</TableHead>
                      <TableHead>Order</TableHead>
                      <TableHead>Step</TableHead>
                      <TableHead>Approval</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Output</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {steps.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No workflow steps recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {steps.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.workflowRunId ? row.workflowRunId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.stepOrder}</TableCell>
                        <TableCell>{row.stepName}</TableCell>
                        <TableCell>{row.requiresApproval ? 'Required' : 'Not required'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.output ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="aiflow:write:workflow">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `step-${row.id}`}
                                    onClick={() => void act(`/ai-flow/workflow-steps/${row.id}/status`, `step-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                  >
                                    Approve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `step-${row.id}`}
                                    onClick={() => void act(`/ai-flow/workflow-steps/${row.id}/status`, `step-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                  >
                                    Reject
                                  </Button>
                                </>
                              ) : null}
                              {row.status === 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `step-${row.id}`}
                                  onClick={() => void act(`/ai-flow/workflow-steps/${row.id}/status`, `step-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete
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

              <Can anyOf="aiflow:write:workflow">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New workflow step</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Step run ID" value={stepForm.workflowRunId} onChange={(e) => setStepForm({ ...stepForm, workflowRunId: e.target.value })} />
                    <Input label="Step order" value={stepForm.stepOrder} onChange={(e) => setStepForm({ ...stepForm, stepOrder: e.target.value })} />
                    <Input label="Step name" value={stepForm.stepName} onChange={(e) => setStepForm({ ...stepForm, stepName: e.target.value })} />
                  </div>
                  <label style={{ display: 'flex', gap: 6, alignItems: 'center', margin: '10px 0' }}>
                    <input
                      type="checkbox"
                      checked={stepForm.requiresApproval}
                      onChange={(e) => setStepForm({ ...stepForm, requiresApproval: e.target.checked })}
                    />
                    Step requires approval
                  </label>
                  <Button disabled={busy === 'step' || !stepForm.stepName.trim() || !stepForm.stepOrder.trim()} onClick={() => void createStep()}>
                    Create workflow step
                  </Button>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="rollbacks">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Run</TableHead>
                      <TableHead>Checkpoint reference</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Rolled back at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {checkpoints.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No rollback checkpoints recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {checkpoints.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.workflowRunId ? row.workflowRunId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.checkpointRef}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.rolledBackAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="aiflow:write:workflow">
                            {row.status === 'CREATED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `chk-${row.id}`}
                                onClick={() => void act(`/ai-flow/rollback-checkpoints/${row.id}/status`, `chk-${row.id}`, { status: 'ROLLED_BACK' }, 'PATCH')}
                              >
                                Roll back
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="aiflow:write:workflow">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New rollback checkpoint</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Checkpoint run ID" value={checkpointForm.workflowRunId} onChange={(e) => setCheckpointForm({ ...checkpointForm, workflowRunId: e.target.value })} />
                    <Input label="Checkpoint reference" value={checkpointForm.checkpointRef} onChange={(e) => setCheckpointForm({ ...checkpointForm, checkpointRef: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'checkpoint' || !checkpointForm.checkpointRef.trim()} onClick={() => void createCheckpoint()}>
                      Create checkpoint
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="gates">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Workflow</TableHead>
                      <TableHead>Gate</TableHead>
                      <TableHead>Approver role</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {gates.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No approval gates recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {gates.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.workflowId ? row.workflowId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.gateName}</TableCell>
                        <TableCell>{row.approverRole}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="aiflow:write:workflow">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `gate-${row.id}`}
                              onClick={() => void act(`/ai-flow/approval-gates/${row.id}/status`, `gate-${row.id}`, { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' }, 'PATCH')}
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="aiflow:write:workflow">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New approval gate</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Gate workflow ID" value={gateForm.workflowId} onChange={(e) => setGateForm({ ...gateForm, workflowId: e.target.value })} />
                    <Input label="Gate name" value={gateForm.gateName} onChange={(e) => setGateForm({ ...gateForm, gateName: e.target.value })} />
                    <Input label="Approver role" value={gateForm.approverRole} onChange={(e) => setGateForm({ ...gateForm, approverRole: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'gate' || !gateForm.gateName.trim() || !gateForm.approverRole.trim()}
                      onClick={() => void createGate()}
                    >
                      Create approval gate
                    </Button>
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
