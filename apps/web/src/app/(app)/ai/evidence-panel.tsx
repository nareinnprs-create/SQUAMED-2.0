'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  Stack,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  Textarea,
} from '@squamed/ui';
import { DataTable } from '@/components/data-table';

type Row = Record<string, unknown>;

function parseJsonMap(raw: string): Record<string, unknown> | null {
  if (!raw.trim()) return null;
  const parsed = JSON.parse(raw) as unknown;
  if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
    throw new Error('JSON must be an object');
  }
  return parsed as Record<string, unknown>;
}

export function AiEvidencePanel({
  apiFetch,
  apiFetchRaw,
  canManageEvidence,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  apiFetchRaw?: (p: string, o?: RequestInit) => Promise<Response>;
  canManageEvidence: boolean;
}) {
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [evidence, setEvidence] = useState<Row | null>(null);
  const [evaluations, setEvaluations] = useState<Row[]>([]);
  const [runs, setRuns] = useState<Row[]>([]);
  const [filterKey, setFilterKey] = useState('');

  const [evalForm, setEvalForm] = useState({
    modelKey: '',
    modelVersion: '1.0',
    evaluationType: 'EVAL',
    datasetName: '',
    datasetSize: '100',
    fairnessScore: '',
    verdict: 'PASS',
    metricsJson: '',
    subgroupJson: '',
    notes: '',
  });
  const [runForm, setRunForm] = useState({
    modelKey: '',
    modelVersion: '1.0',
    validationType: 'LOCAL_VALIDATION',
    protocolRef: '',
    datasetRef: '',
    casesTotal: '100',
    casesPassed: '95',
    sensitivity: '',
    specificity: '',
    auc: '',
    verdict: 'PASS',
    cdscoClass: 'CLASS_A',
    cdscoRegistrationNo: '',
    status: 'COMPLETED',
    notes: '',
  });

  const load = useCallback(async () => {
    setBusy('load');
    setError(null);
    try {
      const suffix = filterKey.trim() ? `?modelKey=${encodeURIComponent(filterKey.trim())}` : '';
      const [ev, evals, vrs] = await Promise.all([
        apiFetch<Row>(`/ai/governance/evidence${suffix}`),
        apiFetch<Row[]>(`/ai/governance/model-evaluations${suffix}`).catch(() => [] as Row[]),
        apiFetch<Row[]>(`/ai/governance/validation-runs${suffix}`).catch(() => [] as Row[]),
      ]);
      setEvidence(ev);
      setEvaluations(Array.isArray(evals) ? evals : []);
      setRuns(Array.isArray(vrs) ? vrs : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load validation evidence');
    } finally {
      setBusy(null);
    }
  }, [apiFetch, filterKey]);

  useEffect(() => {
    void load();
  }, [load]);

  async function run(key: string, fn: () => Promise<void>) {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await fn();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Request failed');
    } finally {
      setBusy(null);
    }
  }

  async function saveEvaluation() {
    if (!evalForm.modelKey.trim() || !evalForm.datasetName.trim()) {
      setError('Model key and dataset name are required.');
      return;
    }
    let metrics: Record<string, unknown> | null = null;
    let subgroupMetrics: Record<string, unknown> | null = null;
    try {
      metrics = parseJsonMap(evalForm.metricsJson);
      subgroupMetrics = parseJsonMap(evalForm.subgroupJson);
    } catch {
      setError('Metrics and subgroup metrics must be valid JSON objects.');
      return;
    }
    await run('eval', async () => {
      await apiFetch('/ai/governance/model-evaluations', {
        method: 'POST',
        body: JSON.stringify({
          modelKey: evalForm.modelKey.trim(),
          modelVersion: evalForm.modelVersion.trim() || '1.0',
          evaluationType: evalForm.evaluationType,
          datasetName: evalForm.datasetName.trim(),
          datasetSize: Number(evalForm.datasetSize) || 0,
          metrics,
          subgroupMetrics,
          fairnessScore: evalForm.fairnessScore.trim() ? Number(evalForm.fairnessScore) : null,
          verdict: evalForm.verdict,
          notes: evalForm.notes.trim() || null,
        }),
      });
      setNotice('Model evaluation / fairness record saved');
      setEvalForm({ ...evalForm, datasetName: '', metricsJson: '', subgroupJson: '', fairnessScore: '', notes: '' });
      await load();
    });
  }

  async function saveValidationRun() {
    if (!runForm.modelKey.trim()) {
      setError('Model key is required.');
      return;
    }
    const total = Number(runForm.casesTotal) || 0;
    const passed = Number(runForm.casesPassed) || 0;
    if (passed > total) {
      setError('Cases passed cannot exceed total cases.');
      return;
    }
    await run('run', async () => {
      await apiFetch('/ai/governance/validation-runs', {
        method: 'POST',
        body: JSON.stringify({
          modelKey: runForm.modelKey.trim(),
          modelVersion: runForm.modelVersion.trim() || '1.0',
          validationType: runForm.validationType,
          protocolRef: runForm.protocolRef.trim() || null,
          datasetRef: runForm.datasetRef.trim() || null,
          casesTotal: total,
          casesPassed: passed,
          sensitivity: runForm.sensitivity.trim() ? Number(runForm.sensitivity) : null,
          specificity: runForm.specificity.trim() ? Number(runForm.specificity) : null,
          auc: runForm.auc.trim() ? Number(runForm.auc) : null,
          verdict: runForm.verdict,
          cdscoClass: runForm.cdscoClass,
          cdscoRegistrationNo: runForm.cdscoRegistrationNo.trim() || null,
          status: runForm.status,
          notes: runForm.notes.trim() || null,
        }),
      });
      setNotice('Validation run record saved');
      setRunForm({ ...runForm, protocolRef: '', datasetRef: '', cdscoRegistrationNo: '', notes: '' });
      await load();
    });
  }

  async function exportEvidence() {
    if (!apiFetchRaw) return;
    await run('export', async () => {
      const suffix = filterKey.trim() ? `?modelKey=${encodeURIComponent(filterKey.trim())}` : '';
      const response = await apiFetchRaw(`/ai/governance/evidence/export${suffix}`);
      const blob = await response.blob();
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = 'ai-validation-evidence.csv';
      link.click();
      URL.revokeObjectURL(url);
      setNotice('Validation evidence exported');
    });
  }

  const readiness = Array.isArray(evidence?.cdscoReadiness) ? (evidence?.cdscoReadiness as Row[]) : [];
  const incidents = Array.isArray(evidence?.incidents) ? (evidence?.incidents as Row[]) : [];
  const outputStats = (evidence?.outputStats ?? null) as Row | null;
  const killSwitch = (evidence?.killSwitch ?? null) as Row | null;
  const providerConfig = (evidence?.providerConfig ?? null) as Row | null;

  return (
    <Stack gap={16}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <ContentPanel>
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
          <div style={{ width: 240 }}>
            <Input label="Filter model key (optional)" value={filterKey} onChange={(e) => setFilterKey(e.target.value)} />
          </div>
          <Button size="sm" loading={busy === 'load'} onClick={() => void load()}>
            Refresh evidence
          </Button>
          <Button size="sm" variant="outline" loading={busy === 'export'} onClick={() => void exportEvidence()}>
            Export CSV
          </Button>
          <Button size="sm" variant="outline" onClick={() => window.print()}>
            Print
          </Button>
        </div>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
          <Badge variant={killSwitch?.engaged ? 'critical' : 'success'}>
            {killSwitch?.engaged ? 'AI KILL SWITCH ENGAGED' : 'AI OPERATIONAL'}
          </Badge>
          <Badge variant="information">LLM provider: {String(providerConfig?.llmProvider ?? 'ECHO')}</Badge>
          <Badge variant="information">STT provider: {String(providerConfig?.sttProvider ?? 'echo')}</Badge>
          <Badge variant="neutral">Outputs: {String(outputStats?.total ?? 0)}</Badge>
          <Badge variant={Number(outputStats?.pendingReview ?? 0) > 0 ? 'warning' : 'success'}>
            Pending review: {String(outputStats?.pendingReview ?? 0)}
          </Badge>
          <Badge variant="neutral">Approved: {String(outputStats?.approved ?? 0)}</Badge>
          <Badge variant="neutral">Rejected: {String(outputStats?.rejected ?? 0)}</Badge>
        </div>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>CDSCO / clinical validation readiness</h2>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Model</TableHead>
              <TableHead>Risk</TableHead>
              <TableHead>Validation status</TableHead>
              <TableHead>Device class</TableHead>
              <TableHead>CDSCO registration</TableHead>
              <TableHead>Evals / runs</TableHead>
              <TableHead>Readiness</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {readiness.length === 0 ? (
              <TableRow>
                <TableCell colSpan={7}>No model cards registered yet.</TableCell>
              </TableRow>
            ) : null}
            {readiness.map((row) => (
              <TableRow key={`${String(row.modelKey)}-${String(row.modelVersion)}`}>
                <TableCell>
                  {String(row.name ?? row.modelKey)} <span style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{String(row.modelKey)}@{String(row.modelVersion)}</span>
                </TableCell>
                <TableCell>{String(row.riskClass ?? '-')}</TableCell>
                <TableCell>{String(row.validationStatus ?? '-')}</TableCell>
                <TableCell>{String(row.deviceClass ?? '-')}</TableCell>
                <TableCell>{String(row.cdscoRegistrationNo ?? '-')}</TableCell>
                <TableCell>
                  {String(row.evaluationCount ?? 0)} / {String(row.validationRunCount ?? 0)}
                </TableCell>
                <TableCell>
                  <Badge variant={String(row.readiness) === 'READY' ? 'success' : String(row.readiness) === 'IN_REVIEW' ? 'warning' : 'neutral'}>
                    {String(row.readiness ?? '-')}
                  </Badge>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      {canManageEvidence ? (
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record model evaluation / bias / fairness</h2>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 8, marginBottom: 10 }}>
            <Input label="Model key" value={evalForm.modelKey} onChange={(e) => setEvalForm({ ...evalForm, modelKey: e.target.value })} />
            <Input label="Model version" value={evalForm.modelVersion} onChange={(e) => setEvalForm({ ...evalForm, modelVersion: e.target.value })} />
            <label style={{ fontSize: 12 }}>
              Evaluation type
              <select value={evalForm.evaluationType} onChange={(e) => setEvalForm({ ...evalForm, evaluationType: e.target.value })} style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6, width: '100%' }}>
                <option value="EVAL">EVAL</option>
                <option value="BIAS">BIAS</option>
                <option value="FAIRNESS">FAIRNESS</option>
              </select>
            </label>
            <Input label="Dataset name" value={evalForm.datasetName} onChange={(e) => setEvalForm({ ...evalForm, datasetName: e.target.value })} />
            <Input label="Dataset size" value={evalForm.datasetSize} onChange={(e) => setEvalForm({ ...evalForm, datasetSize: e.target.value })} />
            <Input label="Fairness score %" value={evalForm.fairnessScore} onChange={(e) => setEvalForm({ ...evalForm, fairnessScore: e.target.value })} />
            <label style={{ fontSize: 12 }}>
              Verdict
              <select value={evalForm.verdict} onChange={(e) => setEvalForm({ ...evalForm, verdict: e.target.value })} style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6, width: '100%' }}>
                <option value="PASS">PASS</option>
                <option value="FAIL">FAIL</option>
                <option value="REVIEW">REVIEW</option>
              </select>
            </label>
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8, marginBottom: 10 }}>
            <Textarea label="Metrics JSON (optional)" rows={2} value={evalForm.metricsJson} onChange={(e) => setEvalForm({ ...evalForm, metricsJson: e.target.value })} placeholder='{"accuracy": 92.5, "sensitivity": 89}' />
            <Textarea label="Subgroup metrics JSON (bias/fairness, optional)" rows={2} value={evalForm.subgroupJson} onChange={(e) => setEvalForm({ ...evalForm, subgroupJson: e.target.value })} placeholder='{"gender": {"male": 90, "female": 88}, "language": {"hi": 87, "ta": 85}}' />
          </div>
          <Textarea label="Notes" rows={2} value={evalForm.notes} onChange={(e) => setEvalForm({ ...evalForm, notes: e.target.value })} />
          <div style={{ marginTop: 8 }}>
            <Button size="sm" loading={busy === 'eval'} onClick={() => void saveEvaluation()}>
              Save evaluation record
            </Button>
          </div>
        </ContentPanel>
      ) : null}

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Model evaluation / bias / fairness registry</h2>
        <DataTable rows={evaluations} empty="No evaluation records yet." />
      </ContentPanel>

      {canManageEvidence ? (
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record clinical validation / CDSCO run</h2>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 8, marginBottom: 10 }}>
            <Input label="Model key" value={runForm.modelKey} onChange={(e) => setRunForm({ ...runForm, modelKey: e.target.value })} />
            <Input label="Model version" value={runForm.modelVersion} onChange={(e) => setRunForm({ ...runForm, modelVersion: e.target.value })} />
            <label style={{ fontSize: 12 }}>
              Validation type
              <select value={runForm.validationType} onChange={(e) => setRunForm({ ...runForm, validationType: e.target.value })} style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6, width: '100%' }}>
                <option value="LOCAL_VALIDATION">LOCAL_VALIDATION</option>
                <option value="CLINICAL_VALIDATION">CLINICAL_VALIDATION</option>
                <option value="CDSCO_SUBMISSION">CDSCO_SUBMISSION</option>
                <option value="EXTERNAL_AUDIT">EXTERNAL_AUDIT</option>
              </select>
            </label>
            <Input label="Protocol ref" value={runForm.protocolRef} onChange={(e) => setRunForm({ ...runForm, protocolRef: e.target.value })} />
            <Input label="Dataset ref" value={runForm.datasetRef} onChange={(e) => setRunForm({ ...runForm, datasetRef: e.target.value })} />
            <Input label="Cases total" value={runForm.casesTotal} onChange={(e) => setRunForm({ ...runForm, casesTotal: e.target.value })} />
            <Input label="Cases passed" value={runForm.casesPassed} onChange={(e) => setRunForm({ ...runForm, casesPassed: e.target.value })} />
            <Input label="Sensitivity %" value={runForm.sensitivity} onChange={(e) => setRunForm({ ...runForm, sensitivity: e.target.value })} />
            <Input label="Specificity %" value={runForm.specificity} onChange={(e) => setRunForm({ ...runForm, specificity: e.target.value })} />
            <Input label="AUC %" value={runForm.auc} onChange={(e) => setRunForm({ ...runForm, auc: e.target.value })} />
            <label style={{ fontSize: 12 }}>
              Verdict
              <select value={runForm.verdict} onChange={(e) => setRunForm({ ...runForm, verdict: e.target.value })} style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6, width: '100%' }}>
                <option value="PASS">PASS</option>
                <option value="FAIL">FAIL</option>
                <option value="REVIEW">REVIEW</option>
              </select>
            </label>
            <label style={{ fontSize: 12 }}>
              CDSCO class
              <select value={runForm.cdscoClass} onChange={(e) => setRunForm({ ...runForm, cdscoClass: e.target.value })} style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6, width: '100%' }}>
                <option value="CLASS_A">CLASS_A</option>
                <option value="CLASS_B">CLASS_B</option>
                <option value="CLASS_C">CLASS_C</option>
                <option value="CLASS_D">CLASS_D</option>
              </select>
            </label>
            <Input label="CDSCO registration no." value={runForm.cdscoRegistrationNo} onChange={(e) => setRunForm({ ...runForm, cdscoRegistrationNo: e.target.value })} />
            <label style={{ fontSize: 12 }}>
              Status
              <select value={runForm.status} onChange={(e) => setRunForm({ ...runForm, status: e.target.value })} style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6, width: '100%' }}>
                <option value="COMPLETED">COMPLETED</option>
                <option value="IN_REVIEW">IN_REVIEW</option>
                <option value="SUBMITTED">SUBMITTED</option>
                <option value="APPROVED">APPROVED</option>
                <option value="REJECTED">REJECTED</option>
              </select>
            </label>
          </div>
          <Textarea label="Notes" rows={2} value={runForm.notes} onChange={(e) => setRunForm({ ...runForm, notes: e.target.value })} />
          <div style={{ marginTop: 8 }}>
            <Button size="sm" loading={busy === 'run'} onClick={() => void saveValidationRun()}>
              Save validation run
            </Button>
          </div>
        </ContentPanel>
      ) : null}

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Clinical validation / CDSCO run records</h2>
        <DataTable rows={runs} empty="No validation runs yet." />
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>AI incidents &amp; cost budgets</h2>
        <DataTable rows={incidents} empty="No AI incidents." />
        <div style={{ height: 12 }} />
        <DataTable rows={Array.isArray(evidence?.costBudgets) ? (evidence?.costBudgets as Row[]) : []} empty="No cost budgets." />
      </ContentPanel>
    </Stack>
  );
}
