'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, Stack } from '@squamed/ui';
import { Can } from '@/components/can';
import { DataTable, FormRow, Notice, Panel, SelectField, TextField, errorMessage, formatDate, toNumber, type ApiFetch } from '../shared';

interface AssuranceControl {
  code: string;
  name: string;
  status: string;
  detail: string;
}

interface AssuranceSummary {
  checkedAt: string;
  verdict: string;
  controls: AssuranceControl[];
  openIncidents: number;
  openVaptFindings: number;
  criticalVaptFindings: number;
  kmsKeysDue: number;
}

interface EncryptionStatus {
  checkedAt: string;
  databaseSsl: boolean;
  pgcryptoInstalled: boolean;
  encryptionAtRest: string;
  wormRetentionYears: number;
  kms: { provider: string; mode: string; ready: boolean; detail: string };
  controls: Array<{ name: string; passed: boolean; detail: string }>;
}

interface VaptFinding {
  id: string;
  scanType: string;
  title: string;
  severity: string;
  status: string;
  cvss: number | string | null;
  component: string | null;
  owner: string | null;
  dueDate: string | null;
  remediation: string | null;
  createdAt: string | null;
}

interface ChecklistItem {
  id: string;
  itemKey: string;
  title: string;
  description: string | null;
  status: string;
  owner: string | null;
  category: string | null;
}

interface Incident {
  id: string;
  incidentRef: string;
  title: string;
  severity: string;
  status: string;
  category: string;
  detectedAt: string;
  commander: string | null;
  summary: string | null;
  events: Array<{ id: string; message: string; occurredAt: string }>;
}

interface KmsStatus {
  kms: { provider: string; mode: string; ready: boolean; detail: string };
  activeKeys: number;
  dueWithin7Days: number;
  due: Array<{ id: string; keyAlias: string; keyVersion: number; nextRotationAt: string | null }>;
}

function badgeVariant(status: string): 'success' | 'warning' | 'critical' | 'neutral' | 'information' {
  if (status === 'PASS' || status === 'RESOLVED' || status === 'CLOSED') return 'success';
  if (status === 'PARTIAL' || status === 'OPEN' || status === 'IN_PROGRESS') return 'warning';
  if (status === 'FAIL' || status === 'ACTION_REQUIRED' || status === 'ACTIVE_INCIDENTS' || status === 'CRITICAL') return 'critical';
  return 'information';
}

export function AssurancePanels({ apiFetch }: { apiFetch: ApiFetch }) {
  const [summary, setSummary] = useState<AssuranceSummary | null>(null);
  const [encryption, setEncryption] = useState<EncryptionStatus | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [summaryData, encryptionData] = await Promise.all([
        apiFetch<AssuranceSummary>('/platform-ops/security/assurance-summary'),
        apiFetch<EncryptionStatus>('/platform-ops/security/encryption-status'),
      ]);
      setSummary(summaryData);
      setEncryption(encryptionData);
      setError(null);
    } catch (e) {
      setError(errorMessage(e, 'Failed to load assurance summary'));
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  return (
    <Stack gap={16}>
      <Notice error={error} notice={notice} />
      <Panel
        title="Security assurance summary"
        description="Aggregated VAPT, tenant isolation, audit WORM, encryption/KMS and incident response controls."
        actions={
          <Stack direction="row" gap={8}>
            <Button size="sm" variant="outline" onClick={() => window.print()}>
              Print / export
            </Button>
            <Button
              size="sm"
              variant="outline"
              loading={busy}
              onClick={() => {
                setBusy(true);
                void load().finally(() => setBusy(false));
              }}
            >
              Refresh
            </Button>
          </Stack>
        }
      >
        {summary ? (
          <Stack gap={10}>
            <div style={{ display: 'flex', gap: 12, alignItems: 'center', flexWrap: 'wrap', fontSize: 13 }}>
              <span>
                Verdict: <Badge variant={badgeVariant(summary.verdict)}>{summary.verdict}</Badge>
              </span>
              <span>Open incidents: <strong>{summary.openIncidents}</strong></span>
              <span>Open VAPT findings: <strong>{summary.openVaptFindings}</strong></span>
              <span>Critical findings: <strong>{summary.criticalVaptFindings}</strong></span>
              <span>KMS keys due (7d): <strong>{summary.kmsKeysDue}</strong></span>
              <span>Checked: {formatDate(summary.checkedAt)}</span>
            </div>
            <DataTable
              headers={['Control', 'Name', 'Status', 'Detail']}
              rows={summary.controls.map((control) => [
                control.code,
                control.name,
                <Badge key={control.code} variant={badgeVariant(control.status)} size="sm">
                  {control.status}
                </Badge>,
                control.detail,
              ])}
              empty="No assurance controls available."
            />
          </Stack>
        ) : (
          <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Loading assurance summary...</div>
        )}
      </Panel>

      <Panel title="Encryption, TLS, WORM and KMS status" description="Database SSL, pgcrypto, 10-year audit WORM retention and KMS hook readiness.">
        {encryption ? (
          <Stack gap={8}>
            <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap', fontSize: 13 }}>
              <span>PostgreSQL SSL: <Badge variant={encryption.databaseSsl ? 'success' : 'warning'} size="sm">{encryption.databaseSsl ? 'ON' : 'OFF/UNKNOWN'}</Badge></span>
              <span>pgcrypto: <Badge variant={encryption.pgcryptoInstalled ? 'success' : 'warning'} size="sm">{encryption.pgcryptoInstalled ? 'INSTALLED' : 'MISSING'}</Badge></span>
              <span>KMS: <Badge variant={encryption.kms.ready ? 'success' : 'information'} size="sm">{encryption.kms.mode} ({encryption.kms.provider})</Badge></span>
              <span>WORM retention: <strong>{encryption.wormRetentionYears} years</strong></span>
            </div>
            <div style={{ fontSize: 13 }}>{encryption.encryptionAtRest}</div>
            <DataTable
              headers={['Control', 'Passed', 'Detail']}
              rows={encryption.controls.map((check) => [check.name, check.passed ? 'Yes' : 'No', check.detail])}
              empty="No encryption controls."
            />
          </Stack>
        ) : (
          <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Loading encryption status...</div>
        )}
      </Panel>
    </Stack>
  );
}

export function VaptPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [findings, setFindings] = useState<VaptFinding[]>([]);
  const [checklist, setChecklist] = useState<ChecklistItem[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [form, setForm] = useState({
    scanType: 'VAPT',
    title: '',
    severity: 'MEDIUM',
    cvss: '',
    component: '',
    owner: '',
    dueDate: '',
    remediation: '',
  });

  const load = useCallback(async () => {
    try {
      const [findingData, checklistData] = await Promise.all([
        apiFetch<VaptFinding[]>('/platform-ops/security/vapt/findings'),
        apiFetch<ChecklistItem[]>('/platform-ops/security/vapt/checklist').catch(() => [] as ChecklistItem[]),
      ]);
      setFindings(Array.isArray(findingData) ? findingData : []);
      setChecklist(Array.isArray(checklistData) ? checklistData : []);
      setError(null);
    } catch (e) {
      setError(errorMessage(e, 'Failed to load VAPT data'));
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function createFinding() {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/platform-ops/security/vapt/findings', {
        method: 'POST',
        body: JSON.stringify({
          scanType: form.scanType,
          title: form.title,
          severity: form.severity,
          cvss: form.cvss.trim() ? toNumber(form.cvss) : undefined,
          component: form.component || undefined,
          owner: form.owner || undefined,
          dueDate: form.dueDate || undefined,
          remediation: form.remediation || undefined,
        }),
      });
      setForm({ ...form, title: '', cvss: '', component: '', owner: '', dueDate: '', remediation: '' });
      setNotice('VAPT finding recorded.');
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to record VAPT finding'));
    } finally {
      setBusy(false);
    }
  }

  async function updateStatus(id: string, status: string) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`/platform-ops/security/vapt/findings/${id}`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setNotice(`Finding marked ${status}.`);
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to update VAPT finding'));
    } finally {
      setBusy(false);
    }
  }

  async function completeChecklistItem(id: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/platform-ops/reliability/checklists/${id}`, {
        method: 'PATCH',
        body: JSON.stringify({ status: 'DONE' }),
      });
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to update VAPT checklist item'));
    } finally {
      setBusy(false);
    }
  }

  return (
    <Stack gap={12}>
      <Notice error={error} notice={notice} />
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
        <div style={{ fontSize: 14, fontWeight: 600 }}>VAPT / SAST / DAST findings and checklist</div>
        <Button size="sm" variant="outline" onClick={() => window.print()}>
          Print / export findings
        </Button>
      </div>
      <DataTable
        headers={['Checklist item', 'Category', 'Status', 'Action']}
        rows={checklist.map((item) => [
          <span key={item.id}>
            <strong>{item.title}</strong>
            {item.description ? <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{item.description}</div> : null}
          </span>,
          item.category ?? '-',
          <Badge key={`${item.id}-status`} variant={item.status === 'DONE' || item.status === 'COMPLETED' ? 'success' : 'warning'} size="sm">
            {item.status}
          </Badge>,
          <Can key={`${item.id}-action`} anyOf="platform-ops:manage:assurance">
            {item.status !== 'DONE' && item.status !== 'COMPLETED' ? (
              <Button size="sm" variant="outline" loading={busy} onClick={() => void completeChecklistItem(item.id)}>
                Mark done
              </Button>
            ) : null}
          </Can>,
        ])}
        empty="No VAPT checklist items seeded."
      />
      <DataTable
        headers={['Title', 'Type', 'Severity', 'Status', 'CVSS', 'Component', 'Owner', 'Due', 'Actions']}
        rows={findings.map((row) => [
          row.title,
          row.scanType,
          <Badge key={`${row.id}-sev`} variant={badgeVariant(row.severity)} size="sm">
            {row.severity}
          </Badge>,
          <Badge key={`${row.id}-st`} variant={badgeVariant(row.status)} size="sm">
            {row.status}
          </Badge>,
          row.cvss !== null ? String(row.cvss) : '-',
          row.component ?? '-',
          row.owner ?? '-',
          row.dueDate ?? '-',
          <Can key={`${row.id}-actions`} anyOf="platform-ops:manage:assurance">
            <Stack direction="row" gap={6}>
              {row.status === 'OPEN' ? (
                <Button size="sm" variant="outline" loading={busy} onClick={() => void updateStatus(row.id, 'IN_PROGRESS')}>
                  Start
                </Button>
              ) : null}
              {row.status !== 'RESOLVED' && row.status !== 'ACCEPTED' && row.status !== 'FALSE_POSITIVE' ? (
                <Button size="sm" loading={busy} onClick={() => void updateStatus(row.id, 'RESOLVED')}>
                  Resolve
                </Button>
              ) : null}
            </Stack>
          </Can>,
        ])}
        empty="No VAPT findings recorded."
      />
      <Can anyOf="platform-ops:manage:assurance">
        <FormRow>
          <SelectField
            label="Scan type"
            value={form.scanType}
            onChange={(value) => setForm({ ...form, scanType: value })}
            options={[
              { value: 'VAPT', label: 'VAPT' },
              { value: 'SAST', label: 'SAST' },
              { value: 'DAST', label: 'DAST' },
              { value: 'SBOM', label: 'SBOM' },
              { value: 'DEPENDENCY', label: 'Dependency' },
              { value: 'PENTEST', label: 'Pen test' },
            ]}
          />
          <TextField label="Title" value={form.title} onChange={(value) => setForm({ ...form, title: value })} />
          <SelectField
            label="Severity"
            value={form.severity}
            onChange={(value) => setForm({ ...form, severity: value })}
            options={[
              { value: 'CRITICAL', label: 'Critical' },
              { value: 'HIGH', label: 'High' },
              { value: 'MEDIUM', label: 'Medium' },
              { value: 'LOW', label: 'Low' },
              { value: 'INFO', label: 'Info' },
            ]}
          />
          <TextField label="CVSS" value={form.cvss} onChange={(value) => setForm({ ...form, cvss: value })} />
          <TextField label="Component" value={form.component} onChange={(value) => setForm({ ...form, component: value })} />
          <TextField label="Owner" value={form.owner} onChange={(value) => setForm({ ...form, owner: value })} />
          <TextField label="Due date" type="date" value={form.dueDate} onChange={(value) => setForm({ ...form, dueDate: value })} />
          <TextField label="Remediation" value={form.remediation} onChange={(value) => setForm({ ...form, remediation: value })} />
        </FormRow>
        <Button loading={busy} disabled={!form.title.trim()} onClick={() => void createFinding()}>
          Record VAPT finding
        </Button>
      </Can>
    </Stack>
  );
}

export function IncidentsPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [incidents, setIncidents] = useState<Incident[]>([]);
  const [checklist, setChecklist] = useState<ChecklistItem[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [form, setForm] = useState({ title: '', severity: 'SEV3', category: 'SECURITY', commander: '', summary: '', linkedAlertCode: '' });

  const load = useCallback(async () => {
    try {
      const [incidentData, checklistData] = await Promise.all([
        apiFetch<Incident[]>('/platform-ops/security/incidents'),
        apiFetch<ChecklistItem[]>('/platform-ops/security/incidents/checklist').catch(() => [] as ChecklistItem[]),
      ]);
      setIncidents(Array.isArray(incidentData) ? incidentData : []);
      setChecklist(Array.isArray(checklistData) ? checklistData : []);
      setError(null);
    } catch (e) {
      setError(errorMessage(e, 'Failed to load incidents'));
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function createIncident() {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/platform-ops/security/incidents', {
        method: 'POST',
        body: JSON.stringify({
          title: form.title,
          severity: form.severity,
          category: form.category,
          commander: form.commander || undefined,
          summary: form.summary || undefined,
          linkedAlertCode: form.linkedAlertCode || undefined,
        }),
      });
      setForm({ ...form, title: '', summary: '', linkedAlertCode: '' });
      setNotice('Incident declared.');
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to declare incident'));
    } finally {
      setBusy(false);
    }
  }

  async function setStatus(id: string, status: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/platform-ops/security/incidents/${id}`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setNotice(`Incident marked ${status}.`);
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to update incident'));
    } finally {
      setBusy(false);
    }
  }

  async function addEvent(id: string) {
    const message = typeof window !== 'undefined' ? window.prompt('Timeline update message') : null;
    if (!message || !message.trim()) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/platform-ops/security/incidents/${id}/events`, {
        method: 'POST',
        body: JSON.stringify({ eventType: 'UPDATE', message: message.trim() }),
      });
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to add incident event'));
    } finally {
      setBusy(false);
    }
  }

  async function completeChecklistItem(id: string) {
    setBusy(true);
    try {
      await apiFetch(`/platform-ops/reliability/checklists/${id}`, { method: 'PATCH', body: JSON.stringify({ status: 'DONE' }) });
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to update incident checklist item'));
    } finally {
      setBusy(false);
    }
  }

  return (
    <Stack gap={12}>
      <Notice error={error} notice={notice} />
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
        <div style={{ fontSize: 14, fontWeight: 600 }}>Security incidents</div>
        <Button size="sm" variant="outline" onClick={() => window.print()}>
          Print / export incidents
        </Button>
      </div>
      <DataTable
        headers={['Ref', 'Title', 'Severity', 'Status', 'Category', 'Commander', 'Detected', 'Events', 'Actions']}
        rows={incidents.map((row) => [
          row.incidentRef,
          row.title,
          <Badge key={`${row.id}-sev`} variant={badgeVariant(row.severity === 'SEV1' ? 'CRITICAL' : row.severity === 'SEV2' ? 'ACTION_REQUIRED' : 'PARTIAL')} size="sm">
            {row.severity}
          </Badge>,
          <Badge key={`${row.id}-st`} variant={badgeVariant(row.status === 'RESOLVED' || row.status === 'CLOSED' ? 'RESOLVED' : row.status === 'OPEN' ? 'OPEN' : 'PARTIAL')} size="sm">
            {row.status}
          </Badge>,
          row.category,
          row.commander ?? '-',
          formatDate(row.detectedAt),
          row.events.length,
          <Can key={`${row.id}-actions`} anyOf="platform-ops:manage:incident">
            <Stack direction="row" gap={6}>
              {row.status === 'OPEN' ? (
                <Button size="sm" variant="outline" loading={busy} onClick={() => void setStatus(row.id, 'ACKNOWLEDGED')}>
                  Ack
                </Button>
              ) : null}
              {row.status !== 'RESOLVED' && row.status !== 'CLOSED' ? (
                <>
                  <Button size="sm" variant="outline" loading={busy} onClick={() => void setStatus(row.id, 'MITIGATED')}>
                    Mitigate
                  </Button>
                  <Button size="sm" loading={busy} onClick={() => void setStatus(row.id, 'RESOLVED')}>
                    Resolve
                  </Button>
                </>
              ) : null}
              <Button size="sm" variant="ghost" loading={busy} onClick={() => void addEvent(row.id)}>
                Add update
              </Button>
            </Stack>
          </Can>,
        ])}
        empty="No incidents recorded."
      />
      <DataTable
        headers={['Response checklist', 'Status', 'Action']}
        rows={checklist.map((item) => [
          item.title,
          item.status,
          <Can key={`${item.id}-action`} anyOf="platform-ops:manage:incident">
            {item.status !== 'DONE' && item.status !== 'COMPLETED' ? (
              <Button size="sm" variant="outline" loading={busy} onClick={() => void completeChecklistItem(item.id)}>
                Mark done
              </Button>
            ) : null}
          </Can>,
        ])}
        empty="No incident response checklist seeded."
      />
      <Can anyOf="platform-ops:manage:incident">
        <FormRow>
          <TextField label="Incident title" value={form.title} onChange={(value) => setForm({ ...form, title: value })} />
          <SelectField
            label="Severity"
            value={form.severity}
            onChange={(value) => setForm({ ...form, severity: value })}
            options={[
              { value: 'SEV1', label: 'SEV1' },
              { value: 'SEV2', label: 'SEV2' },
              { value: 'SEV3', label: 'SEV3' },
              { value: 'SEV4', label: 'SEV4' },
            ]}
          />
          <SelectField
            label="Category"
            value={form.category}
            onChange={(value) => setForm({ ...form, category: value })}
            options={[
              { value: 'SECURITY', label: 'Security' },
              { value: 'AVAILABILITY', label: 'Availability' },
              { value: 'DATA', label: 'Data' },
              { value: 'INTEGRATION', label: 'Integration' },
            ]}
          />
          <TextField label="Commander" value={form.commander} onChange={(value) => setForm({ ...form, commander: value })} />
          <TextField label="Linked alert code" value={form.linkedAlertCode} onChange={(value) => setForm({ ...form, linkedAlertCode: value })} />
          <TextField label="Summary" value={form.summary} onChange={(value) => setForm({ ...form, summary: value })} />
        </FormRow>
        <Button loading={busy} disabled={!form.title.trim()} onClick={() => void createIncident()}>
          Declare incident
        </Button>
      </Can>
    </Stack>
  );
}

export function KmsHookPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [status, setStatus] = useState<KmsStatus | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [form, setForm] = useState({ keyAlias: '', provider: '', kmsKeyId: '' });

  const load = useCallback(async () => {
    try {
      setStatus(await apiFetch<KmsStatus>('/platform-ops/security/kms-status'));
      setError(null);
    } catch (e) {
      setError(errorMessage(e, 'Failed to load KMS status'));
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function rotate() {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<{ keyAlias: string; keyVersion: number; rotationMechanism: string; externalRef: string | null }>(
        '/platform-ops/security/kms-rotations/rotate',
        {
          method: 'POST',
          body: JSON.stringify({
            keyAlias: form.keyAlias,
            provider: form.provider || undefined,
            kmsKeyId: form.kmsKeyId || undefined,
          }),
        },
      );
      setNotice(`Rotated ${result.keyAlias} to v${result.keyVersion} (${result.rotationMechanism}); ref=${result.externalRef ?? '-'}`);
      setForm({ ...form, keyAlias: '', kmsKeyId: '' });
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to rotate KMS key'));
    } finally {
      setBusy(false);
    }
  }

  return (
    <Stack gap={12}>
      <Notice error={error} notice={notice} />
      {status ? (
        <div style={{ fontSize: 13, display: 'grid', gap: 4 }}>
          <div>
            KMS provider <strong>{status.kms.provider}</strong> mode{' '}
            <Badge variant={status.kms.mode === 'LIVE' ? 'success' : 'information'} size="sm">
              {status.kms.mode}
            </Badge>{' '}
            active keys <strong>{status.activeKeys}</strong>, due within 7 days <strong>{status.dueWithin7Days}</strong>
          </div>
          <div style={{ color: 'var(--sq-fg-muted)' }}>{status.kms.detail}</div>
        </div>
      ) : null}
      <Can anyOf="platform-ops:manage:security">
        <FormRow>
          <TextField label="Key alias" value={form.keyAlias} onChange={(value) => setForm({ ...form, keyAlias: value })} />
          <TextField label="Provider (optional)" value={form.provider} onChange={(value) => setForm({ ...form, provider: value })} placeholder="AWS_KMS" />
          <TextField label="KMS key id (optional)" value={form.kmsKeyId} onChange={(value) => setForm({ ...form, kmsKeyId: value })} />
        </FormRow>
        <Button loading={busy} disabled={!form.keyAlias.trim()} onClick={() => void rotate()}>
          Rotate key via KMS hook
        </Button>
      </Can>
    </Stack>
  );
}

export function AlertEvaluationsPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [rows, setRows] = useState<Array<{ id: string; ruleCode: string; metric: string; observedValue: number | string; threshold: number | string; status: string; severity: string; detail: string | null; evaluatedAt: string }>>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const data = await apiFetch<typeof rows>('/platform-ops/observability/alert-evaluations');
      setRows(Array.isArray(data) ? data : []);
      setError(null);
    } catch (e) {
      setError(errorMessage(e, 'Failed to load alert evaluations'));
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function evaluate() {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const results = await apiFetch<Array<{ ruleCode: string; status: string }>>('/platform-ops/observability/alert-rules/evaluate', {
        method: 'POST',
        body: '{}',
      });
      setNotice(`Evaluated ${results.length} rule(s): ${results.filter((r) => r.status === 'FIRED').length} fired.`);
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to evaluate alert rules'));
    } finally {
      setBusy(false);
    }
  }

  return (
    <Panel
      title="Alert evaluation scheduler"
      description="Scheduled rule evaluation persists results and opens deduplicated error events when thresholds are breached."
      actions={
        <Can anyOf="platform-ops:manage:observability">
          <Button size="sm" loading={busy} onClick={() => void evaluate()}>
            Evaluate now
          </Button>
        </Can>
      }
    >
      <Notice error={error} notice={notice} />
      <DataTable
        headers={['Rule', 'Metric', 'Observed', 'Threshold', 'Status', 'Severity', 'Evaluated', 'Detail']}
        rows={rows.slice(0, 30).map((row) => [
          row.ruleCode,
          row.metric,
          String(row.observedValue),
          String(row.threshold),
          <Badge key={`${row.id}-status`} variant={row.status === 'FIRED' ? 'critical' : 'success'} size="sm">
            {row.status}
          </Badge>,
          row.severity,
          formatDate(row.evaluatedAt),
          row.detail ?? '-',
        ])}
        empty="No alert evaluations yet."
      />
    </Panel>
  );
}
