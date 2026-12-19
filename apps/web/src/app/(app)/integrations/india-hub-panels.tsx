'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, Stack } from '@squamed/ui';
import { Can } from '@/components/can';
import { DataTable, FormRow, Notice, Panel, SelectField, TextField, errorMessage, formatDate, toNumber, type ApiFetch } from '../platform-ops/shared';

interface IntegrationRow {
  id: string | null;
  code: string;
  name: string;
  category: string;
  provider: string;
  mode: string;
  effectiveMode: string;
  enabled: boolean;
  baseUrl: string | null;
  ready: boolean;
  missingConfig: string[];
  status: string;
  lastProbeAt: string | null;
  lastProbeOk: boolean | null;
  lastProbeLatencyMs: number | null;
  lastError: string | null;
  envVars: string[];
  requiredConfig: string[];
  docs: string;
}

interface IntegrationHealth {
  verdict: string;
  counts: Record<string, number>;
  items: IntegrationRow[];
}

interface CatalogRow {
  code: string;
  name: string;
  category: string;
  transport: string;
  envVars: string[];
  requiredConfig: string[];
  samplePayload: Record<string, unknown>;
  docs: string;
}

interface ResidencyCheck {
  name: string;
  passed: boolean;
  detail: string;
  blocking: boolean;
}

interface ResidencyStatus {
  generatedAt: string;
  verdict: string;
  summary: string;
  jurisdiction: string;
  region: string;
  deploymentMode: string;
  hostingProvider: string;
  databaseHost: string | null;
  storageRegion: string | null;
  telemetryEndpoint: string | null;
  retentionDays: number;
  checks: ResidencyCheck[];
  externalConstraints: string[];
  policy: {
    id: string | null;
    region: string;
    deploymentMode: string;
    crossBorderAllowed: boolean;
    retentionDays: number;
    encryptionAtRest: string;
    backupRegion: string | null;
    notes: string | null;
  };
  routes: DataRoute[];
}

interface DataRoute {
  id: string | null;
  dataClass: string;
  destination: string;
  region: string;
  provider: string | null;
  allowed: boolean;
  encryption: string;
  notes: string | null;
}

function statusTone(status: string): 'success' | 'warning' | 'critical' | 'neutral' | 'information' {
  if (status === 'READY' || status === 'HEALTHY' || status === 'PASS') return 'success';
  if (status === 'SANDBOX' || status === 'PARTIAL' || status === 'READY_WITH_SANDBOX') return 'information';
  if (status === 'DEGRADED' || status === 'UNREACHABLE') return 'critical';
  return 'neutral';
}

export function IndiaIntegrationHubPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [rows, setRows] = useState<IntegrationRow[]>([]);
  const [health, setHealth] = useState<IntegrationHealth | null>(null);
  const [catalog, setCatalog] = useState<CatalogRow[]>([]);
  const [payload, setPayload] = useState<Record<string, unknown> | null>(null);
  const [payloadCode, setPayloadCode] = useState('ABDM');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [form, setForm] = useState({
    code: 'ABDM',
    mode: 'SANDBOX',
    enabled: 'true',
    baseUrl: '',
    healthPath: '',
    clientId: '',
    clientSecret: '',
    apiKey: '',
    username: '',
    password: '',
    notes: '',
  });

  const load = useCallback(async () => {
    try {
      const [items, healthData, catalogData] = await Promise.all([
        apiFetch<IntegrationRow[]>('/integration-hub/integrations'),
        apiFetch<IntegrationHealth>('/integration-hub/health'),
        apiFetch<CatalogRow[]>('/integration-hub/catalog').catch(() => [] as CatalogRow[]),
      ]);
      setRows(Array.isArray(items) ? items : []);
      setHealth(healthData);
      setCatalog(Array.isArray(catalogData) ? catalogData : []);
      setError(null);
    } catch (e) {
      setError(errorMessage(e, 'Failed to load integration hub'));
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function run(action: () => Promise<void>, success: string, failure: string) {
    setBusy('action');
    setError(null);
    setNotice(null);
    try {
      await action();
      setNotice(success);
      await load();
    } catch (e) {
      setError(errorMessage(e, failure));
    } finally {
      setBusy(null);
    }
  }

  async function probe(code: string) {
    setBusy(`probe:${code}`);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<{ status: string; detail: string; latencyMs: number }>(`/integration-hub/integrations/${code}/probe`, { method: 'POST', body: '{}' });
      setNotice(`${code} probe: ${result.status} (${result.latencyMs} ms) - ${result.detail}`);
      await load();
    } catch (e) {
      setError(errorMessage(e, `Failed to probe ${code}`));
    } finally {
      setBusy(null);
    }
  }

  async function probeAll() {
    setBusy('probe-all');
    setError(null);
    setNotice(null);
    try {
      const results = await apiFetch<Array<{ code: string; status: string }>>('/integration-hub/probe-all', { method: 'POST', body: '{}' });
      setNotice(`Probed ${results.length} adapter(s): ${results.map((r) => `${r.code}=${r.status}`).join(', ')}`);
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to probe integrations'));
    } finally {
      setBusy(null);
    }
  }

  async function save() {
    const config: Record<string, unknown> = {};
    if (form.clientId.trim()) config.clientId = form.clientId.trim();
    if (form.clientSecret.trim()) config.clientSecret = form.clientSecret.trim();
    if (form.apiKey.trim()) config.apiKey = form.apiKey.trim();
    if (form.username.trim()) config.username = form.username.trim();
    if (form.password.trim()) config.password = form.password.trim();
    await run(
      async () => {
        await apiFetch('/integration-hub/integrations', {
          method: 'POST',
          body: JSON.stringify({
            code: form.code,
            mode: form.mode,
            enabled: form.enabled === 'true',
            baseUrl: form.baseUrl || undefined,
            healthPath: form.healthPath || undefined,
            config,
            notes: form.notes || undefined,
          }),
        });
        setForm({ ...form, clientSecret: '', apiKey: '', password: '' });
      },
      `${form.code} configuration saved.`,
      'Failed to save integration configuration',
    );
  }

  async function loadPayload(code: string) {
    setPayloadCode(code);
    setBusy('payload');
    setError(null);
    try {
      setPayload(await apiFetch<Record<string, unknown>>(`/integration-hub/catalog/${code}/payload`));
    } catch (e) {
      setError(errorMessage(e, 'Failed to load adapter payload'));
    } finally {
      setBusy(null);
    }
  }

  return (
    <Stack gap={16}>
      <Notice error={error} notice={notice} />
      <Panel
        title="India integration hub"
        description="Live India adapters with sandbox fallback: ABDM/ABHA/HFR/HPR, NHCX, eSanjeevani, IRP/GSTN, UPI/PSP, SMS/WhatsApp/email, PACS and LIS."
        actions={
          <Stack direction="row" gap={8}>
            <Button size="sm" variant="outline" onClick={() => window.print()}>
              Print / export
            </Button>
            <Can anyOf="integrationhub:probe:integration">
              <Button size="sm" variant="outline" loading={busy === 'probe-all'} onClick={() => void probeAll()}>
                Probe all
              </Button>
            </Can>
          </Stack>
        }
      >
        {health ? (
          <div style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap', fontSize: 13 }}>
            <span>
              Health verdict: <Badge variant={statusTone(health.verdict)}>{health.verdict}</Badge>
            </span>
            {Object.entries(health.counts).map(([key, value]) => (
              <span key={key}>
                {key}: <strong>{value}</strong>
              </span>
            ))}
          </div>
        ) : null}
        <DataTable
          headers={['Code', 'Name', 'Category', 'Mode', 'Status', 'Ready', 'Last probe', 'Actions']}
          rows={rows.map((row) => [
            <strong key={`${row.code}-code`}>{row.code}</strong>,
            row.name,
            row.category,
            <Badge key={`${row.code}-mode`} variant={row.effectiveMode === 'LIVE' ? 'success' : row.effectiveMode === 'DISABLED' ? 'neutral' : 'information'} size="sm">
              {row.effectiveMode}
            </Badge>,
            <Badge key={`${row.code}-status`} variant={statusTone(row.status)} size="sm">
              {row.status}
            </Badge>,
            row.ready ? 'Yes' : `No${row.missingConfig.length ? ` (missing: ${row.missingConfig.join(', ')})` : ''}`,
            row.lastProbeAt ? `${formatDate(row.lastProbeAt)} (${row.lastProbeLatencyMs ?? 0} ms)` : '-',
            <Can key={`${row.code}-actions`} anyOf="integrationhub:probe:integration">
              <Button size="sm" variant="outline" loading={busy === `probe:${row.code}`} onClick={() => void probe(row.code)}>
                Probe
              </Button>
            </Can>,
          ])}
          empty="No integrations registered."
        />
      </Panel>

      <Panel title="Configure adapter" description="Tenant override of an adapter. Secrets are masked after save; blank secret fields keep the existing value.">
        <Can anyOf="integrationhub:manage:integration">
          <FormRow>
            <SelectField
              label="Adapter"
              value={form.code}
              onChange={(value) => setForm({ ...form, code: value })}
              options={rows.map((row) => ({ value: row.code, label: `${row.code} - ${row.name}` }))}
            />
            <SelectField
              label="Mode"
              value={form.mode}
              onChange={(value) => setForm({ ...form, mode: value })}
              options={[
                { value: 'SANDBOX', label: 'Sandbox fallback' },
                { value: 'LIVE', label: 'Live' },
                { value: 'DISABLED', label: 'Disabled' },
              ]}
            />
            <SelectField
              label="Enabled"
              value={form.enabled}
              onChange={(value) => setForm({ ...form, enabled: value })}
              options={[
                { value: 'true', label: 'Yes' },
                { value: 'false', label: 'No' },
              ]}
            />
            <TextField label="Base URL" value={form.baseUrl} onChange={(value) => setForm({ ...form, baseUrl: value })} placeholder="https://sandbox.abdm.gov.in" />
            <TextField label="Health path" value={form.healthPath} onChange={(value) => setForm({ ...form, healthPath: value })} placeholder="/v0.5/health" />
            <TextField label="Client ID" value={form.clientId} onChange={(value) => setForm({ ...form, clientId: value })} />
            <TextField label="Client secret" type="password" value={form.clientSecret} onChange={(value) => setForm({ ...form, clientSecret: value })} />
            <TextField label="API key / token" type="password" value={form.apiKey} onChange={(value) => setForm({ ...form, apiKey: value })} />
            <TextField label="Username" value={form.username} onChange={(value) => setForm({ ...form, username: value })} />
            <TextField label="Password" type="password" value={form.password} onChange={(value) => setForm({ ...form, password: value })} />
            <TextField label="Notes" value={form.notes} onChange={(value) => setForm({ ...form, notes: value })} />
          </FormRow>
          <Button loading={busy === 'action'} onClick={() => void save()}>
            Save adapter configuration
          </Button>
        </Can>
      </Panel>

      <Panel
        title="Adapter payload documentation"
        description="Documented request payload, environment variables and required config per adapter."
        actions={
          <Stack direction="row" gap={8}>
            <SelectField
              label="Catalog adapter"
              value={payloadCode}
              onChange={(value) => void loadPayload(value)}
              options={catalog.map((row) => ({ value: row.code, label: `${row.code} - ${row.name}` }))}
            />
          </Stack>
        }
      >
        {payload ? (
          <div style={{ display: 'grid', gap: 8 }}>
            <div style={{ fontSize: 13 }}>{String(payload.docs ?? '')}</div>
            <div style={{ fontSize: 12 }}>
              <strong>Env vars:</strong> <code>{Array.isArray(payload.envVars) ? (payload.envVars as string[]).join(', ') : '-'}</code>
            </div>
            <div style={{ fontSize: 12 }}>
              <strong>Required config:</strong> <code>{Array.isArray(payload.requiredConfig) ? (payload.requiredConfig as string[]).join(', ') : '-'}</code>
            </div>
            <pre style={{ overflow: 'auto', fontSize: 12, maxHeight: 280, background: 'var(--sq-surface)', padding: 10, borderRadius: 8 }}>
              {JSON.stringify(payload.samplePayload ?? {}, null, 2)}
            </pre>
          </div>
        ) : (
          <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Choose an adapter to view its documented payload.</div>
        )}
      </Panel>
    </Stack>
  );
}

export function IndiaResidencyPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [status, setStatus] = useState<ResidencyStatus | null>(null);
  const [routes, setRoutes] = useState<DataRoute[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [policyForm, setPolicyForm] = useState({
    region: 'ap-south-1',
    deploymentMode: 'NEON_MUMBAI',
    crossBorderAllowed: 'false',
    retentionDays: '3650',
    encryptionAtRest: 'AES-256',
    backupRegion: 'ap-south-1',
    notes: '',
  });
  const [routeForm, setRouteForm] = useState({
    dataClass: 'CLINICAL',
    destination: 'squamed-postgres',
    region: 'ap-south-1',
    provider: 'Postgres/Neon Mumbai',
    allowed: 'true',
    encryption: 'TLS1.3+AES-256',
  });

  const load = useCallback(async () => {
    try {
      const [statusData, routeData] = await Promise.all([
        apiFetch<ResidencyStatus>('/integration-hub/residency/status'),
        apiFetch<DataRoute[]>('/integration-hub/residency/routes'),
      ]);
      setStatus(statusData);
      setRoutes(Array.isArray(routeData) ? routeData : []);
      if (statusData?.policy) {
        setPolicyForm({
          region: statusData.policy.region,
          deploymentMode: statusData.policy.deploymentMode,
          crossBorderAllowed: statusData.policy.crossBorderAllowed ? 'true' : 'false',
          retentionDays: String(statusData.policy.retentionDays),
          encryptionAtRest: statusData.policy.encryptionAtRest,
          backupRegion: statusData.policy.backupRegion ?? '',
          notes: statusData.policy.notes ?? '',
        });
      }
      setError(null);
    } catch (e) {
      setError(errorMessage(e, 'Failed to load residency status'));
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function run(action: () => Promise<void>, success: string, failure: string) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await action();
      setNotice(success);
      await load();
    } catch (e) {
      setError(errorMessage(e, failure));
    } finally {
      setBusy(false);
    }
  }

  return (
    <Stack gap={16}>
      <Notice error={error} notice={notice} />
      <Panel
        title="India data residency status"
        description="Evaluates jurisdiction, region, data routes, encryption, backups and telemetry against the India-first policy."
        actions={
          <Button size="sm" variant="outline" onClick={() => window.print()}>
            Print / export status
          </Button>
        }
      >
        {status ? (
          <Stack gap={10}>
            <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', alignItems: 'center', fontSize: 13 }}>
              <span>
                Verdict: <Badge variant={statusTone(status.verdict)}>{status.verdict}</Badge>
              </span>
              <span>Region: <strong>{status.region}</strong></span>
              <span>Mode: <strong>{status.deploymentMode}</strong></span>
              <span>Hosting: <strong>{status.hostingProvider}</strong></span>
              <span>Retention: <strong>{status.retentionDays} days</strong></span>
              <span>Checked: {formatDate(status.generatedAt)}</span>
            </div>
            <div style={{ fontSize: 13 }}>{status.summary}</div>
            {status.externalConstraints.length > 0 ? (
              <div style={{ padding: 10, borderRadius: 8, border: '1px solid var(--sq-warning, #d97706)', fontSize: 13 }}>
                <strong>External hosting constraints:</strong>
                <ul style={{ margin: '6px 0 0 18px' }}>
                  {status.externalConstraints.map((item) => (
                    <li key={item}>{item}</li>
                  ))}
                </ul>
              </div>
            ) : null}
            <DataTable
              headers={['Check', 'Passed', 'Blocking', 'Detail']}
              rows={status.checks.map((check) => [
                check.name,
                <Badge key={check.name} variant={check.passed ? 'success' : 'critical'} size="sm">
                  {check.passed ? 'PASS' : 'FAIL'}
                </Badge>,
                check.blocking ? 'Yes' : 'No',
                check.detail,
              ])}
              empty="No residency checks ran."
            />
          </Stack>
        ) : (
          <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Loading residency status...</div>
        )}
      </Panel>

      <Panel title="Residency policy" description="Tenant override of jurisdiction, region, deployment mode, retention and encryption.">
        <Can anyOf="integrationhub:manage:residency">
          <FormRow>
            <TextField label="Region" value={policyForm.region} onChange={(value) => setPolicyForm({ ...policyForm, region: value })} placeholder="ap-south-1" />
            <SelectField
              label="Deployment mode"
              value={policyForm.deploymentMode}
              onChange={(value) => setPolicyForm({ ...policyForm, deploymentMode: value })}
              options={[
                { value: 'NEON_MUMBAI', label: 'Neon Mumbai' },
                { value: 'ON_PREM', label: 'On-prem' },
                { value: 'CLOUD', label: 'Cloud (in-region)' },
                { value: 'HYBRID', label: 'Hybrid' },
                { value: 'SOVEREIGN', label: 'Sovereign' },
              ]}
            />
            <SelectField
              label="Cross-border allowed"
              value={policyForm.crossBorderAllowed}
              onChange={(value) => setPolicyForm({ ...policyForm, crossBorderAllowed: value })}
              options={[
                { value: 'false', label: 'No (India only)' },
                { value: 'true', label: 'Yes' },
              ]}
            />
            <TextField label="Retention days" value={policyForm.retentionDays} onChange={(value) => setPolicyForm({ ...policyForm, retentionDays: value })} />
            <TextField label="Encryption at rest" value={policyForm.encryptionAtRest} onChange={(value) => setPolicyForm({ ...policyForm, encryptionAtRest: value })} />
            <TextField label="Backup region" value={policyForm.backupRegion} onChange={(value) => setPolicyForm({ ...policyForm, backupRegion: value })} />
            <TextField label="Notes" value={policyForm.notes} onChange={(value) => setPolicyForm({ ...policyForm, notes: value })} />
          </FormRow>
          <Button
            loading={busy}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/integration-hub/residency/policies', {
                    method: 'POST',
                    body: JSON.stringify({
                      region: policyForm.region,
                      deploymentMode: policyForm.deploymentMode,
                      crossBorderAllowed: policyForm.crossBorderAllowed === 'true',
                      retentionDays: toNumber(policyForm.retentionDays, 3650),
                      encryptionAtRest: policyForm.encryptionAtRest,
                      backupRegion: policyForm.backupRegion || undefined,
                      notes: policyForm.notes || undefined,
                    }),
                  });
                },
                'Residency policy saved.',
                'Failed to save residency policy',
              )
            }
          >
            Save residency policy
          </Button>
        </Can>
      </Panel>

      <Panel title="Data routing controls" description="Destination, region, provider, allowance and encryption for each data class.">
        <DataTable
          headers={['Data class', 'Destination', 'Region', 'Provider', 'Allowed', 'Encryption', 'Notes']}
          rows={routes.map((route) => [
            route.dataClass,
            route.destination,
            route.region,
            route.provider ?? '-',
            route.allowed ? 'Yes' : 'No',
            route.encryption,
            route.notes ?? '-',
          ])}
          empty="No data routes configured."
        />
        <Can anyOf="integrationhub:manage:residency">
          <FormRow>
            <TextField label="Data class" value={routeForm.dataClass} onChange={(value) => setRouteForm({ ...routeForm, dataClass: value })} />
            <TextField label="Destination" value={routeForm.destination} onChange={(value) => setRouteForm({ ...routeForm, destination: value })} />
            <TextField label="Region" value={routeForm.region} onChange={(value) => setRouteForm({ ...routeForm, region: value })} />
            <TextField label="Provider" value={routeForm.provider} onChange={(value) => setRouteForm({ ...routeForm, provider: value })} />
            <SelectField
              label="Allowed"
              value={routeForm.allowed}
              onChange={(value) => setRouteForm({ ...routeForm, allowed: value })}
              options={[
                { value: 'true', label: 'Allowed' },
                { value: 'false', label: 'Blocked' },
              ]}
            />
            <TextField label="Encryption" value={routeForm.encryption} onChange={(value) => setRouteForm({ ...routeForm, encryption: value })} />
          </FormRow>
          <Button
            loading={busy}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/integration-hub/residency/routes', {
                    method: 'POST',
                    body: JSON.stringify({
                      dataClass: routeForm.dataClass,
                      destination: routeForm.destination,
                      region: routeForm.region,
                      provider: routeForm.provider || undefined,
                      allowed: routeForm.allowed === 'true',
                      encryption: routeForm.encryption,
                    }),
                  });
                },
                'Data route saved.',
                'Failed to save data route',
              )
            }
          >
            Save data route
          </Button>
        </Can>
      </Panel>
    </Stack>
  );
}
