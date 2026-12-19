'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, Stack } from '@squamed/ui';
import { Can } from '@/components/can';
import { DataTable, FormRow, Notice, Panel, RowActions, SelectField, TextField, errorMessage, formatDate, toNumber, type ApiFetch } from '../shared';
import { AlertEvaluationsPanel } from './AssurancePanels';

interface AlertRule {
  id: string;
  code: string;
  name: string;
  metric: string;
  comparison: string;
  threshold: number | string;
  windowMinutes: number;
  severity: string;
  enabled: boolean;
}

interface Slo {
  id: string;
  service: string;
  indicator: string;
  targetPercent: number | string;
  windowDays: number;
  errorBudgetMinutes: number;
  enabled: boolean;
}

interface ErrorEvent {
  id: string;
  source: string;
  severity: string;
  message: string;
  status: string;
  occurredAt: string;
  fingerprint: string | null;
}

interface Release {
  id: string;
  version: string;
  environment: string;
  status: string;
  canaryPercent: number;
  rollbackVersion: string | null;
  deployedAt: string;
  commitSha: string | null;
}

interface HealthMetadata {
  service: string;
  version: string;
  environment: string;
  deploymentMode: string;
  status: string;
  timestamp: string;
  latestRelease: Release | null;
  canary: { version: string; canaryPercent: number; status: string; rollbackVersion: string | null } | null;
}

interface MetricsView {
  counters: Record<string, number>;
  gauges: Record<string, number>;
}

export function ObservabilityTab({ apiFetch }: { apiFetch: ApiFetch }) {
  const [rules, setRules] = useState<AlertRule[]>([]);
  const [slos, setSlos] = useState<Slo[]>([]);
  const [errors, setErrors] = useState<ErrorEvent[]>([]);
  const [releases, setReleases] = useState<Release[]>([]);
  const [health, setHealth] = useState<HealthMetadata | null>(null);
  const [metrics, setMetrics] = useState<MetricsView | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [alertForm, setAlertForm] = useState({ code: '', name: '', metric: '', threshold: '1', windowMinutes: '5', severity: 'WARNING' });
  const [sloForm, setSloForm] = useState({ service: 'squamed-core', indicator: 'http_success_rate', targetPercent: '99.9', windowDays: '30' });
  const [errorForm, setErrorForm] = useState({ source: 'ui', message: '', severity: 'ERROR' });
  const [releaseForm, setReleaseForm] = useState({ version: '', environment: 'production', commitSha: '', canaryPercent: '0' });

  const load = useCallback(async () => {
    try {
      const [ruleData, sloData, errorData, releaseData, healthData, metricData] = await Promise.all([
        apiFetch<AlertRule[]>('/platform-ops/observability/alert-rules'),
        apiFetch<Slo[]>('/platform-ops/observability/slos'),
        apiFetch<ErrorEvent[]>('/platform-ops/observability/errors'),
        apiFetch<Release[]>('/platform-ops/observability/releases'),
        apiFetch<HealthMetadata>('/platform-ops/observability/health-metadata'),
        apiFetch<MetricsView>('/platform-ops/observability/metrics'),
      ]);
      setRules(ruleData);
      setSlos(sloData);
      setErrors(errorData);
      setReleases(releaseData);
      setHealth(healthData);
      setMetrics(metricData);
      setError(null);
    } catch (e) {
      setError(errorMessage(e, 'Failed to load observability data'));
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function submitAlert() {
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/platform-ops/observability/alert-rules', {
        method: 'POST',
        body: JSON.stringify({
          code: alertForm.code,
          name: alertForm.name,
          metric: alertForm.metric,
          threshold: toNumber(alertForm.threshold),
          windowMinutes: toNumber(alertForm.windowMinutes, 5),
          severity: alertForm.severity,
        }),
      });
      setNotice('Alert rule saved.');
      setAlertForm({ code: '', name: '', metric: '', threshold: '1', windowMinutes: '5', severity: 'WARNING' });
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to save alert rule'));
    } finally {
      setBusy(false);
    }
  }

  async function submitSlo() {
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/platform-ops/observability/slos', {
        method: 'POST',
        body: JSON.stringify({
          service: sloForm.service,
          indicator: sloForm.indicator,
          targetPercent: toNumber(sloForm.targetPercent, 99.9),
          windowDays: toNumber(sloForm.windowDays, 30),
        }),
      });
      setNotice('SLO saved.');
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to save SLO'));
    } finally {
      setBusy(false);
    }
  }

  async function submitError() {
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/platform-ops/observability/errors', {
        method: 'POST',
        body: JSON.stringify({ source: errorForm.source, message: errorForm.message, severity: errorForm.severity }),
      });
      setNotice('Error event recorded.');
      setErrorForm({ ...errorForm, message: '' });
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to record error event'));
    } finally {
      setBusy(false);
    }
  }

  async function submitRelease() {
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/platform-ops/observability/releases', {
        method: 'POST',
        body: JSON.stringify({
          version: releaseForm.version,
          environment: releaseForm.environment,
          commitSha: releaseForm.commitSha || undefined,
          canaryPercent: toNumber(releaseForm.canaryPercent, 0),
        }),
      });
      setNotice('Release recorded.');
      setReleaseForm({ version: '', environment: 'production', commitSha: '', canaryPercent: '0' });
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to record release'));
    } finally {
      setBusy(false);
    }
  }

  async function canary(release: Release, percent: number, status: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/platform-ops/observability/releases/${release.id}/canary`, {
        method: 'POST',
        body: JSON.stringify({ canaryPercent: percent, status }),
      });
      setNotice(`Canary updated for ${release.version}.`);
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to update canary'));
    } finally {
      setBusy(false);
    }
  }

  async function rollback(release: Release) {
    setBusy(true);
    setError(null);
    try {
      const result = await apiFetch<Release>(`/platform-ops/observability/releases/${release.id}/rollback`, {
        method: 'POST',
        body: JSON.stringify({}),
      });
      setNotice(`Rolled back ${release.version} to ${result.rollbackVersion ?? 'previous release'}.`);
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to roll back release'));
    } finally {
      setBusy(false);
    }
  }

  async function recordTrace() {
    setBusy(true);
    setError(null);
    try {
      const result = await apiFetch<{ name: string; traceId: string | null }>('/platform-ops/observability/traces', {
        method: 'POST',
        body: JSON.stringify({ name: 'ui.manual.trace', attributes: { origin: 'platform-ops-ui' }, durationMs: 25 }),
      });
      setNotice(`Trace hook recorded (${result.name}${result.traceId ? `, trace ${result.traceId}` : ''}).`);
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to record trace hook'));
    } finally {
      setBusy(false);
    }
  }

  async function acknowledge(row: ErrorEvent) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/platform-ops/observability/errors/${row.id}/status`, {
        method: 'POST',
        body: JSON.stringify({ status: 'ACKNOWLEDGED' }),
      });
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to update error event'));
    } finally {
      setBusy(false);
    }
  }

  const counters: Record<string, number> = metrics?.counters ?? {};
  const counterRows = Object.entries(counters).slice(0, 12);

  return (
    <Stack gap={16}>
      <Notice error={error} notice={notice} />

      <Panel title="Service health and release metadata" description="Deployment mode, release version and canary state.">
        {health ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: 8, fontSize: 13 }}>
            <div>Service: <strong>{health.service}</strong></div>
            <div>Version: <strong>{health.version}</strong></div>
            <div>Environment: <strong>{health.environment}</strong></div>
            <div>Deployment mode: <strong>{health.deploymentMode}</strong></div>
            <div>Status: <Badge variant="success">{health.status}</Badge></div>
            <div>Latest release: <strong>{health.latestRelease?.version ?? 'none'}</strong></div>
            <div>Canary: <strong>{health.canary ? `${health.canary.canaryPercent}% (${health.canary.status})` : 'n/a'}</strong></div>
            <div>Checked: {formatDate(health.timestamp)}</div>
          </div>
        ) : (
          <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Loading metadata...</div>
        )}
        <Can anyOf="platform-ops:manage:observability">
          <RowActions>
            <Button size="sm" variant="outline" loading={busy} onClick={() => void recordTrace()}>
              Record trace hook
            </Button>
          </RowActions>
        </Can>
      </Panel>

      <Panel title="Alert rules" description="Threshold-based alert definitions evaluated against platform metrics.">
        <DataTable
          headers={['Code', 'Name', 'Metric', 'Rule', 'Window', 'Severity', 'Enabled']}
          rows={rules.map((rule) => [
            rule.code,
            rule.name,
            rule.metric,
            `${rule.comparison} ${rule.threshold}`,
            `${rule.windowMinutes} min`,
            rule.severity,
            rule.enabled ? 'Yes' : 'No',
          ])}
          empty="No alert rules configured."
        />
        <Can anyOf="platform-ops:manage:observability">
          <FormRow>
            <TextField label="Code" value={alertForm.code} onChange={(value) => setAlertForm({ ...alertForm, code: value })} />
            <TextField label="Name" value={alertForm.name} onChange={(value) => setAlertForm({ ...alertForm, name: value })} />
            <TextField label="Metric" value={alertForm.metric} onChange={(value) => setAlertForm({ ...alertForm, metric: value })} />
            <TextField label="Threshold" value={alertForm.threshold} onChange={(value) => setAlertForm({ ...alertForm, threshold: value })} />
            <TextField label="Window (min)" value={alertForm.windowMinutes} onChange={(value) => setAlertForm({ ...alertForm, windowMinutes: value })} />
            <SelectField
              label="Severity"
              value={alertForm.severity}
              onChange={(value) => setAlertForm({ ...alertForm, severity: value })}
              options={[
                { value: 'INFO', label: 'INFO' },
                { value: 'WARNING', label: 'WARNING' },
                { value: 'CRITICAL', label: 'CRITICAL' },
              ]}
            />
          </FormRow>
          <Button loading={busy} disabled={!alertForm.code.trim() || !alertForm.name.trim() || !alertForm.metric.trim()} onClick={() => void submitAlert()}>
            Save alert rule
          </Button>
        </Can>
      </Panel>

      <Panel title="SLO definitions" description="Service-level objectives and error budgets.">
        <DataTable
          headers={['Service', 'Indicator', 'Target %', 'Window days', 'Error budget (min)', 'Enabled']}
          rows={slos.map((slo) => [slo.service, slo.indicator, `${slo.targetPercent}%`, slo.windowDays, slo.errorBudgetMinutes, slo.enabled ? 'Yes' : 'No'])}
          empty="No SLOs defined."
        />
        <Can anyOf="platform-ops:manage:observability">
          <FormRow>
            <TextField label="Service" value={sloForm.service} onChange={(value) => setSloForm({ ...sloForm, service: value })} />
            <TextField label="Indicator" value={sloForm.indicator} onChange={(value) => setSloForm({ ...sloForm, indicator: value })} />
            <TextField label="Target %" value={sloForm.targetPercent} onChange={(value) => setSloForm({ ...sloForm, targetPercent: value })} />
            <TextField label="Window days" value={sloForm.windowDays} onChange={(value) => setSloForm({ ...sloForm, windowDays: value })} />
          </FormRow>
          <Button loading={busy} disabled={!sloForm.service.trim() || !sloForm.indicator.trim()} onClick={() => void submitSlo()}>
            Save SLO
          </Button>
        </Can>
      </Panel>

      <Panel title="Error tracking" description="Captured application errors with fingerprint and resolution status.">
        <DataTable
          headers={['Source', 'Severity', 'Message', 'Status', 'Occurred', 'Action']}
          rows={errors.map((row) => [
            row.source,
            row.severity,
            row.message,
            row.status,
            formatDate(row.occurredAt),
            <Can key={row.id} anyOf="platform-ops:manage:observability">
              {row.status === 'OPEN' ? (
                <Button size="sm" variant="outline" loading={busy} onClick={() => void acknowledge(row)}>
                  Acknowledge
                </Button>
              ) : null}
            </Can>,
          ])}
          empty="No error events recorded."
        />
        <Can anyOf="platform-ops:manage:observability">
          <FormRow>
            <TextField label="Source" value={errorForm.source} onChange={(value) => setErrorForm({ ...errorForm, source: value })} />
            <TextField label="Severity" value={errorForm.severity} onChange={(value) => setErrorForm({ ...errorForm, severity: value })} />
            <TextField label="Message" value={errorForm.message} onChange={(value) => setErrorForm({ ...errorForm, message: value })} />
          </FormRow>
          <Button loading={busy} disabled={!errorForm.source.trim() || !errorForm.message.trim()} onClick={() => void submitError()}>
            Record error event
          </Button>
        </Can>
      </Panel>

      <Panel title="Releases and canary / rollback" description="Track deployed versions and roll back to the previous release.">
        <DataTable
          headers={['Version', 'Environment', 'Status', 'Canary %', 'Rollback version', 'Deployed', 'Actions']}
          rows={releases.map((release) => [
            release.version,
            release.environment,
            release.status,
            release.canaryPercent,
            release.rollbackVersion ?? '-',
            formatDate(release.deployedAt),
            <Can key={release.id} anyOf="platform-ops:manage:observability">
              <RowActions>
                <Button size="sm" variant="outline" loading={busy} onClick={() => void canary(release, 100, 'DEPLOYED')}>
                  Promote 100%
                </Button>
                <Button size="sm" variant="danger" loading={busy} disabled={release.status === 'ROLLED_BACK'} onClick={() => void rollback(release)}>
                  Rollback
                </Button>
              </RowActions>
            </Can>,
          ])}
          empty="No releases recorded."
        />
        <Can anyOf="platform-ops:manage:observability">
          <FormRow>
            <TextField label="Version" value={releaseForm.version} onChange={(value) => setReleaseForm({ ...releaseForm, version: value })} />
            <TextField label="Environment" value={releaseForm.environment} onChange={(value) => setReleaseForm({ ...releaseForm, environment: value })} />
            <TextField label="Commit SHA" value={releaseForm.commitSha} onChange={(value) => setReleaseForm({ ...releaseForm, commitSha: value })} />
            <TextField label="Canary %" value={releaseForm.canaryPercent} onChange={(value) => setReleaseForm({ ...releaseForm, canaryPercent: value })} />
          </FormRow>
          <Button loading={busy} disabled={!releaseForm.version.trim()} onClick={() => void submitRelease()}>
            Record release
          </Button>
        </Can>
      </Panel>

      <Panel title="Metric hooks" description="Counters registered through the trace/metric hook endpoints.">
        <DataTable
          headers={['Metric', 'Count']}
          rows={counterRows.map(([name, value]) => [name, value.toFixed(0)])}
          empty="No metric hooks recorded yet."
        />
      </Panel>

      <AlertEvaluationsPanel apiFetch={apiFetch} />
    </Stack>
  );
}
