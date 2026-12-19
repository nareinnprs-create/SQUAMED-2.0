'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow, Textarea } from '@squamed/ui';
import { SearchPicker, type PickerOption } from './search-picker';

type Row = Record<string, unknown>;

export function AiProductionPanel({
  apiFetch,
  canManageRegistry,
  canApprove,
  canReadAgent = true,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  canManageRegistry: boolean;
  canApprove: boolean;
  canReadAgent?: boolean;
}) {
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [models, setModels] = useState<Row[]>([]);
  const [approvals, setApprovals] = useState<Row[]>([]);
  const [killSwitch, setKillSwitch] = useState<Row | null>(null);
  const [budgets, setBudgets] = useState<Row[]>([]);
  const [validations, setValidations] = useState<Row[]>([]);
  const [incidents, setIncidents] = useState<Row[]>([]);
  const [incidentForm, setIncidentForm] = useState({ capability: 'chat', severity: 'medium', summary: '', detail: '' });

  const [modelForm, setModelForm] = useState({
    modelKey: '',
    name: '',
    provider: 'ECHO',
    version: '1.0',
    purpose: '',
    riskClass: 'LIMITED',
    biasAssessment: '',
    explainabilityMethod: '',
    evalScore: '',
  });
  const [approvalForm, setApprovalForm] = useState({ subjectType: 'model_release', subjectRef: '', summary: '', riskClass: 'MEDIUM' });
  const [redactText, setRedactText] = useState('');
  const [redactResult, setRedactResult] = useState<Row | null>(null);
  const [consentPatient, setConsentPatient] = useState<PickerOption | null>(null);
  const [consentPurpose, setConsentPurpose] = useState('treatment');
  const [consentResult, setConsentResult] = useState<Row | null>(null);
  const [killReason, setKillReason] = useState('');
  const [budgetEdits, setBudgetEdits] = useState<Record<string, { daily: string; monthly: string }>>({});
  const [validationForm, setValidationForm] = useState({
    modelKey: '',
    version: '1.0',
    deviceClass: 'CLASS_A',
    cdscoRegistrationNo: '',
    intendedUse: '',
    validationSummary: '',
  });

  const load = useCallback(async () => {
    try {
      const [m, a, k, b, v, inc] = await Promise.all([
        apiFetch<Row[]>('/ai/registry/models').catch(() => [] as Row[]),
        canReadAgent ? apiFetch<Row[]>('/ai/approvals').catch(() => [] as Row[]) : Promise.resolve([] as Row[]),
        apiFetch<Row>('/ai/governance/kill-switch').catch(() => null),
        apiFetch<Row[]>('/ai/governance/cost-budgets').catch(() => [] as Row[]),
        apiFetch<Row[]>('/ai/governance/clinical-validations').catch(() => [] as Row[]),
        canReadAgent ? apiFetch<Row[]>('/ai/governance/incidents').catch(() => [] as Row[]) : Promise.resolve([] as Row[]),
      ]);
      setModels(Array.isArray(m) ? m : []);
      setApprovals(Array.isArray(a) ? a : []);
      setKillSwitch(k);
      setBudgets(Array.isArray(b) ? b : []);
      setValidations(Array.isArray(v) ? v : []);
      setIncidents(Array.isArray(inc) ? inc : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load AI production controls');
    }
  }, [apiFetch, canReadAgent]);

  useEffect(() => {
    void load();
  }, [load]);

  async function run(key: string, fn: () => Promise<void>) {
    setBusy(key);
    setError(null);
    try {
      await fn();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Request failed');
    } finally {
      setBusy(null);
    }
  }

  async function saveModel() {
    if (!modelForm.modelKey.trim() || !modelForm.name.trim()) {
      setError('Model key and name are required.');
      return;
    }
    await run('model', async () => {
      await apiFetch('/ai/registry/models', {
        method: 'POST',
        body: JSON.stringify({
          modelKey: modelForm.modelKey.trim(),
          name: modelForm.name.trim(),
          provider: modelForm.provider,
          version: modelForm.version,
          purpose: modelForm.purpose || null,
          riskClass: modelForm.riskClass,
          biasAssessment: modelForm.biasAssessment || null,
          explainabilityMethod: modelForm.explainabilityMethod || null,
          evalScore: modelForm.evalScore.trim() ? Number(modelForm.evalScore) : null,
        }),
      });
      setNotice('Model registry card saved');
      setModelForm({ ...modelForm, modelKey: '', name: '', purpose: '', biasAssessment: '', explainabilityMethod: '', evalScore: '' });
      await load();
    });
  }

  async function approveModel(model: Row) {
    await run(`model-approve:${String(model.id)}`, async () => {
      await apiFetch(`/ai/registry/models/${String(model.id)}`, {
        method: 'PUT',
        body: JSON.stringify({
          modelKey: String(model.modelKey ?? ''),
          name: String(model.name ?? ''),
          provider: String(model.provider ?? 'ECHO'),
          version: String(model.version ?? '1.0'),
          purpose: model.purpose ?? null,
          riskClass: String(model.riskClass ?? 'LIMITED'),
          validationStatus: 'APPROVED',
          biasAssessment: model.biasAssessment ?? null,
          explainabilityMethod: model.explainabilityMethod ?? null,
          evalScore: model.evalScore ?? null,
        }),
      });
      setNotice('Model approved');
      await load();
    });
  }

  async function createApproval() {
    if (!approvalForm.subjectRef.trim() || !approvalForm.summary.trim()) {
      setError('Subject reference and summary are required.');
      return;
    }
    await run('approval-create', async () => {
      await apiFetch('/ai/approvals', { method: 'POST', body: JSON.stringify(approvalForm) });
      setNotice('Approval request queued');
      setApprovalForm({ ...approvalForm, subjectRef: '', summary: '' });
      await load();
    });
  }

  async function decideApproval(row: Row, decision: 'approve' | 'reject') {
    const reason = decision === 'reject' ? window.prompt('Reason for rejection') ?? '' : '';
    if (decision === 'reject' && !reason.trim()) return;
    await run(`approval:${String(row.id)}`, async () => {
      await apiFetch(`/ai/approvals/${String(row.id)}/${decision}`, {
        method: 'POST',
        body: JSON.stringify({ reason: reason || undefined }),
      });
      setNotice(`Approval ${decision}d`);
      await load();
    });
  }

  async function redact() {
    if (!redactText.trim()) return;
    await run('redact', async () => {
      const result = await apiFetch<Row>('/ai/governance/redact', { method: 'POST', body: JSON.stringify({ text: redactText }) });
      setRedactResult(result);
    });
  }

  async function checkConsent() {
    if (!consentPatient) {
      setError('Pick a patient for the consent check.');
      return;
    }
    await run('consent', async () => {
      const result = await apiFetch<Row>(
        `/ai/governance/consent-check?patientId=${encodeURIComponent(consentPatient.id)}&purpose=${encodeURIComponent(consentPurpose)}`,
      );
      setConsentResult(result);
    });
  }

  async function toggleKillSwitch() {
    const engaged = !Boolean(killSwitch?.engaged);
    if (engaged && !killReason.trim()) {
      setError('Enter a reason before engaging the kill switch.');
      return;
    }
    await run('kill', async () => {
      await apiFetch('/ai/governance/kill-switch', {
        method: 'POST',
        body: JSON.stringify({ engaged, reason: killReason.trim() || undefined }),
      });
      setNotice(engaged ? 'AI kill switch engaged' : 'AI kill switch released');
      setKillReason('');
      await load();
    });
  }

  async function saveBudget(capability: string) {
    const edit = budgetEdits[capability];
    if (!edit) return;
    await run(`budget:${capability}`, async () => {
      await apiFetch('/ai/governance/cost-budgets', {
        method: 'PUT',
        body: JSON.stringify({
          capability,
          dailyCostCapUsd: edit.daily.trim() ? Number(edit.daily) : null,
          monthlyCostCapUsd: edit.monthly.trim() ? Number(edit.monthly) : null,
        }),
      });
      setNotice(`Cost budget saved for ${capability}`);
      await load();
    });
  }

  async function createValidation() {
    if (!validationForm.modelKey.trim() || !validationForm.intendedUse.trim()) {
      setError('Model key and intended use are required.');
      return;
    }
    await run('validation-create', async () => {
      await apiFetch('/ai/governance/clinical-validations', { method: 'POST', body: JSON.stringify(validationForm) });
      setNotice('Clinical validation record created');
      setValidationForm({ ...validationForm, modelKey: '', intendedUse: '', validationSummary: '', cdscoRegistrationNo: '' });
      await load();
    });
  }

  async function reportIncident() {
    if (!incidentForm.summary.trim()) {
      setError('Incident summary is required.');
      return;
    }
    await run('incident', async () => {
      await apiFetch('/ai/governance/incidents', {
        method: 'POST',
        body: JSON.stringify({
          capability: incidentForm.capability,
          severity: incidentForm.severity,
          summary: incidentForm.summary.trim(),
          detail: incidentForm.detail.trim() || null,
        }),
      });
      setNotice('AI incident reported');
      setIncidentForm({ ...incidentForm, summary: '', detail: '' });
      await load();
    });
  }

  async function updateValidation(row: Row, status: string) {
    await run(`validation:${String(row.id)}`, async () => {
      await apiFetch(`/ai/governance/clinical-validations/${String(row.id)}`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setNotice(`Validation marked ${status}`);
      await load();
    });
  }

  return (
    <Stack gap={16}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Kill switch &amp; cost caps</h2>
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
          <Badge variant={killSwitch?.engaged ? 'critical' : 'success'}>
            {killSwitch?.engaged ? 'AI KILL SWITCH ENGAGED' : 'AI OPERATIONAL'}
          </Badge>
          {canManageRegistry ? (
            <>
              <div style={{ width: 260 }}>
                <Input label="Reason" value={killReason} onChange={(e) => setKillReason(e.target.value)} placeholder="Reason for kill switch" />
              </div>
              <Button variant={killSwitch?.engaged ? 'outline' : 'danger'} loading={busy === 'kill'} onClick={() => void toggleKillSwitch()}>
                {killSwitch?.engaged ? 'Release kill switch' : 'Engage kill switch'}
              </Button>
            </>
          ) : null}
        </div>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Capability</TableHead>
              <TableHead>Daily cost cap (USD)</TableHead>
              <TableHead>Monthly cost cap (USD)</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {budgets.map((budget) => {
              const capability = String(budget.capability ?? '');
              const edit = budgetEdits[capability] ?? {
                daily: budget.dailyCostCapUsd != null ? String(budget.dailyCostCapUsd) : '',
                monthly: budget.monthlyCostCapUsd != null ? String(budget.monthlyCostCapUsd) : '',
              };
              return (
                <TableRow key={capability}>
                  <TableCell>{capability}</TableCell>
                  <TableCell>
                    <Input
                      label={`Daily ${capability}`}
                      value={edit.daily}
                      disabled={!canManageRegistry}
                      onChange={(e) => setBudgetEdits({ ...budgetEdits, [capability]: { ...edit, daily: e.target.value } })}
                    />
                  </TableCell>
                  <TableCell>
                    <Input
                      label={`Monthly ${capability}`}
                      value={edit.monthly}
                      disabled={!canManageRegistry}
                      onChange={(e) => setBudgetEdits({ ...budgetEdits, [capability]: { ...edit, monthly: e.target.value } })}
                    />
                  </TableCell>
                  <TableCell>
                    {canManageRegistry ? (
                      <Button size="sm" variant="outline" loading={busy === `budget:${capability}`} onClick={() => void saveBudget(capability)}>
                        Save
                      </Button>
                    ) : null}
                  </TableCell>
                </TableRow>
              );
            })}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Model registry &amp; eval/bias/explainability metadata</h2>
        {canManageRegistry ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 8, marginBottom: 12 }}>
            <Input label="Model key" value={modelForm.modelKey} onChange={(e) => setModelForm({ ...modelForm, modelKey: e.target.value })} />
            <Input label="Name" value={modelForm.name} onChange={(e) => setModelForm({ ...modelForm, name: e.target.value })} />
            <Input label="Provider" value={modelForm.provider} onChange={(e) => setModelForm({ ...modelForm, provider: e.target.value })} />
            <Input label="Version" value={modelForm.version} onChange={(e) => setModelForm({ ...modelForm, version: e.target.value })} />
            <Input label="Purpose" value={modelForm.purpose} onChange={(e) => setModelForm({ ...modelForm, purpose: e.target.value })} />
            <label style={{ fontSize: 12 }}>
              Risk class
              <select
                value={modelForm.riskClass}
                onChange={(e) => setModelForm({ ...modelForm, riskClass: e.target.value })}
                style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6, width: '100%' }}
              >
                <option value="LOW">LOW</option>
                <option value="LIMITED">LIMITED</option>
                <option value="HIGH">HIGH</option>
                <option value="UNACCEPTABLE">UNACCEPTABLE</option>
              </select>
            </label>
            <Input label="Eval score %" value={modelForm.evalScore} onChange={(e) => setModelForm({ ...modelForm, evalScore: e.target.value })} />
            <Input
              label="Explainability method"
              value={modelForm.explainabilityMethod}
              onChange={(e) => setModelForm({ ...modelForm, explainabilityMethod: e.target.value })}
            />
            <div style={{ gridColumn: '1 / -1' }}>
              <Textarea
                label="Bias assessment"
                rows={2}
                value={modelForm.biasAssessment}
                onChange={(e) => setModelForm({ ...modelForm, biasAssessment: e.target.value })}
              />
            </div>
            <div>
              <Button loading={busy === 'model'} onClick={() => void saveModel()}>
                Save model card
              </Button>
            </div>
          </div>
        ) : null}
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Model</TableHead>
              <TableHead>Provider / version</TableHead>
              <TableHead>Risk</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Eval</TableHead>
              <TableHead>Bias / explainability</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {models.length === 0 ? (
              <TableRow>
                <TableCell colSpan={7}>No model cards registered yet.</TableCell>
              </TableRow>
            ) : null}
            {models.map((model) => (
              <TableRow key={String(model.id)}>
                <TableCell>
                  {String(model.name ?? '-')}
                  <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{String(model.modelKey ?? '')}</div>
                </TableCell>
                <TableCell>
                  {String(model.provider ?? '-')} / {String(model.version ?? '-')}
                </TableCell>
                <TableCell>
                  <Badge variant={String(model.riskClass) === 'HIGH' ? 'warning' : 'neutral'}>{String(model.riskClass ?? '-')}</Badge>
                </TableCell>
                <TableCell>{String(model.validationStatus ?? '-')}</TableCell>
                <TableCell>{model.evalScore != null ? `${String(model.evalScore)}%` : '-'}</TableCell>
                <TableCell>
                  {String(model.biasAssessment ?? '-')}
                  <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{String(model.explainabilityMethod ?? '')}</div>
                </TableCell>
                <TableCell>
                  {canManageRegistry && String(model.validationStatus) !== 'APPROVED' ? (
                    <Button size="sm" variant="outline" loading={busy === `model-approve:${String(model.id)}`} onClick={() => void approveModel(model)}>
                      Approve
                    </Button>
                  ) : null}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      {canReadAgent ? (
      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Human-in-the-loop approvals</h2>
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
          <div style={{ width: 160 }}>
            <Input label="Subject type" value={approvalForm.subjectType} onChange={(e) => setApprovalForm({ ...approvalForm, subjectType: e.target.value })} />
          </div>
          <div style={{ width: 180 }}>
            <Input label="Subject ref" value={approvalForm.subjectRef} onChange={(e) => setApprovalForm({ ...approvalForm, subjectRef: e.target.value })} />
          </div>
          <div style={{ flex: 1, minWidth: 220 }}>
            <Input label="Summary" value={approvalForm.summary} onChange={(e) => setApprovalForm({ ...approvalForm, summary: e.target.value })} />
          </div>
          <Button loading={busy === 'approval-create'} onClick={() => void createApproval()}>
            Queue approval
          </Button>
        </div>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Subject</TableHead>
              <TableHead>Summary</TableHead>
              <TableHead>Risk</TableHead>
              <TableHead>Status</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {approvals.length === 0 ? (
              <TableRow>
                <TableCell colSpan={5}>No approval requests.</TableCell>
              </TableRow>
            ) : null}
            {approvals.map((row) => (
              <TableRow key={String(row.id)}>
                <TableCell>
                  {String(row.subjectType ?? '-')}: {String(row.subjectRef ?? '-')}
                </TableCell>
                <TableCell>{String(row.summary ?? '-')}</TableCell>
                <TableCell>{String(row.riskClass ?? '-')}</TableCell>
                <TableCell>
                  <Badge variant={String(row.status) === 'APPROVED' ? 'success' : String(row.status) === 'REJECTED' ? 'critical' : 'warning'}>
                    {String(row.status ?? '-')}
                  </Badge>
                </TableCell>
                <TableCell>
                  {canApprove && String(row.status) === 'PENDING' ? (
                    <div style={{ display: 'flex', gap: 6 }}>
                      <Button size="sm" loading={busy === `approval:${String(row.id)}`} onClick={() => void decideApproval(row, 'approve')}>
                        Approve
                      </Button>
                      <Button size="sm" variant="outline" loading={busy === `approval:${String(row.id)}`} onClick={() => void decideApproval(row, 'reject')}>
                        Reject
                      </Button>
                    </div>
                  ) : null}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>
      ) : null}

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>PHI redaction &amp; consent check</h2>
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 16 }}>
          <Stack gap={8}>
            <Textarea label="Text to redact" rows={3} value={redactText} onChange={(e) => setRedactText(e.target.value)} />
            <Button size="sm" variant="outline" loading={busy === 'redact'} onClick={() => void redact()}>
              Redact PHI
            </Button>
            {redactResult ? (
              <div style={{ fontSize: 13 }}>
                <strong>{String(redactResult.hits ?? 0)} identifier(s) redacted</strong>
                <div style={{ marginTop: 4 }}>{String(redactResult.redactedText ?? '')}</div>
              </div>
            ) : null}
          </Stack>
          <Stack gap={8}>
            <SearchPicker
              apiFetch={apiFetch}
              label="Patient"
              endpoint="/ai/workflows/pickers/patients"
              value={consentPatient}
              onChange={setConsentPatient}
              placeholder="Search patient name, MRN or phone"
            />
            <label style={{ fontSize: 12 }}>
              Purpose
              <select
                value={consentPurpose}
                onChange={(e) => setConsentPurpose(e.target.value)}
                style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6 }}
              >
                <option value="treatment">treatment</option>
                <option value="data_sharing">data_sharing</option>
                <option value="ai_processing">ai_processing</option>
              </select>
            </label>
            <Button size="sm" variant="outline" loading={busy === 'consent'} onClick={() => void checkConsent()}>
              Check consent
            </Button>
            {consentResult ? (
              <div style={{ fontSize: 13 }}>
                <Badge variant={consentResult.allowed ? 'success' : 'critical'}>{consentResult.allowed ? 'ALLOWED' : 'BLOCKED'}</Badge>
                <div style={{ marginTop: 4 }}>{String(consentResult.reason ?? '')}</div>
              </div>
            ) : null}
          </Stack>
        </div>
      </ContentPanel>

      {canReadAgent ? (
      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>AI incident reporting</h2>
        <div style={{ display: 'grid', gridTemplateColumns: '160px 140px 1fr', gap: 8, marginBottom: 10 }}>
          <label style={{ fontSize: 12 }}>
            Capability
            <select
              value={incidentForm.capability}
              onChange={(e) => setIncidentForm({ ...incidentForm, capability: e.target.value })}
              style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6, width: '100%' }}
            >
              <option value="chat">chat</option>
              <option value="command">command</option>
              <option value="scribe">scribe</option>
              <option value="report">report</option>
              <option value="agent">agent</option>
            </select>
          </label>
          <label style={{ fontSize: 12 }}>
            Severity
            <select
              value={incidentForm.severity}
              onChange={(e) => setIncidentForm({ ...incidentForm, severity: e.target.value })}
              style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6, width: '100%' }}
            >
              <option value="low">low</option>
              <option value="medium">medium</option>
              <option value="high">high</option>
              <option value="critical">critical</option>
            </select>
          </label>
          <Input label="Summary" value={incidentForm.summary} onChange={(e) => setIncidentForm({ ...incidentForm, summary: e.target.value })} />
          <div style={{ gridColumn: '1 / -1' }}>
            <Textarea label="Detail" rows={2} value={incidentForm.detail} onChange={(e) => setIncidentForm({ ...incidentForm, detail: e.target.value })} />
          </div>
          <div>
            <Button size="sm" loading={busy === 'incident'} onClick={() => void reportIncident()}>
              Report incident
            </Button>
          </div>
        </div>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Capability</TableHead>
              <TableHead>Severity</TableHead>
              <TableHead>Summary</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Reported</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {incidents.length === 0 ? (
              <TableRow>
                <TableCell colSpan={5}>No AI incidents reported.</TableCell>
              </TableRow>
            ) : null}
            {incidents.slice(0, 20).map((row) => (
              <TableRow key={String(row.id)}>
                <TableCell>{String(row.capability ?? '-')}</TableCell>
                <TableCell>{String(row.severity ?? '-')}</TableCell>
                <TableCell>{String(row.summary ?? '-')}</TableCell>
                <TableCell>{String(row.status ?? '-')}</TableCell>
                <TableCell>{String(row.reportedAt ?? '-')}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>
      ) : null}

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>CDSCO / clinical validation</h2>
        {canManageRegistry ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 8, marginBottom: 12 }}>
            <Input label="Model key" value={validationForm.modelKey} onChange={(e) => setValidationForm({ ...validationForm, modelKey: e.target.value })} />
            <Input label="Version" value={validationForm.version} onChange={(e) => setValidationForm({ ...validationForm, version: e.target.value })} />
            <label style={{ fontSize: 12 }}>
              Device class
              <select
                value={validationForm.deviceClass}
                onChange={(e) => setValidationForm({ ...validationForm, deviceClass: e.target.value })}
                style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6, width: '100%' }}
              >
                <option value="CLASS_A">CLASS_A</option>
                <option value="CLASS_B">CLASS_B</option>
                <option value="CLASS_C">CLASS_C</option>
                <option value="CLASS_D">CLASS_D</option>
              </select>
            </label>
            <Input
              label="CDSCO registration no"
              value={validationForm.cdscoRegistrationNo}
              onChange={(e) => setValidationForm({ ...validationForm, cdscoRegistrationNo: e.target.value })}
            />
            <div style={{ gridColumn: '1 / -1' }}>
              <Input label="Intended use" value={validationForm.intendedUse} onChange={(e) => setValidationForm({ ...validationForm, intendedUse: e.target.value })} />
            </div>
            <div style={{ gridColumn: '1 / -1' }}>
              <Textarea
                label="Validation summary"
                rows={2}
                value={validationForm.validationSummary}
                onChange={(e) => setValidationForm({ ...validationForm, validationSummary: e.target.value })}
              />
            </div>
            <div>
              <Button loading={busy === 'validation-create'} onClick={() => void createValidation()}>
                Save validation record
              </Button>
            </div>
          </div>
        ) : null}
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Model</TableHead>
              <TableHead>Class</TableHead>
              <TableHead>CDSCO no</TableHead>
              <TableHead>Intended use</TableHead>
              <TableHead>Status</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {validations.length === 0 ? (
              <TableRow>
                <TableCell colSpan={6}>No clinical validation records.</TableCell>
              </TableRow>
            ) : null}
            {validations.map((row) => (
              <TableRow key={String(row.id)}>
                <TableCell>
                  {String(row.modelKey ?? '-')} v{String(row.version ?? '')}
                </TableCell>
                <TableCell>{String(row.deviceClass ?? '-')}</TableCell>
                <TableCell>{String(row.cdscoRegistrationNo ?? '-')}</TableCell>
                <TableCell>{String(row.intendedUse ?? '-')}</TableCell>
                <TableCell>
                  <Badge variant={String(row.status) === 'APPROVED' ? 'success' : String(row.status) === 'REJECTED' ? 'critical' : 'warning'}>
                    {String(row.status ?? '-')}
                  </Badge>
                </TableCell>
                <TableCell>
                  {canManageRegistry && String(row.status) !== 'APPROVED' && String(row.status) !== 'REJECTED' ? (
                    <div style={{ display: 'flex', gap: 6 }}>
                      <Button size="sm" loading={busy === `validation:${String(row.id)}`} onClick={() => void updateValidation(row, 'APPROVED')}>
                        Approve
                      </Button>
                      <Button size="sm" variant="outline" loading={busy === `validation:${String(row.id)}`} onClick={() => void updateValidation(row, 'REJECTED')}>
                        Reject
                      </Button>
                    </div>
                  ) : null}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>
    </Stack>
  );
}
