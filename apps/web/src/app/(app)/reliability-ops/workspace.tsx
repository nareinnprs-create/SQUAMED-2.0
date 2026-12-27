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

const RULE_SEVERITIES = ['INFO', 'WARNING', 'CRITICAL'];
const SCRIPT_TYPES = ['LOAD', 'SOAK', 'CHAOS', 'DR'];
const WRITE = 'reliabilityops:write:reliability';
const ALERT = 'reliabilityops:manage:alert';

interface Slo {
  id: string;
  sloCode: string;
  name: string;
  serviceName: string;
  targetPct: number;
  status: string;
}

interface AlertRule {
  id: string;
  sloId: string | null;
  ruleName: string;
  thresholdPct: number;
  severity: string;
  status: string;
}

interface AlertEvent {
  id: string;
  ruleId: string | null;
  observedPct: number;
  status: string;
  triggeredAt: string | null;
  acknowledgedBy: string | null;
  acknowledgedAt: string | null;
}

interface Worker {
  id: string;
  workerName: string;
  lastHeartbeatAt: string | null;
  queueDepth: number;
  status: string;
}

interface CircuitBreaker {
  id: string;
  dependencyName: string;
  failureThreshold: number;
  state: string;
  status: string;
}

interface BackupJob {
  id: string;
  jobName: string;
  scheduleCron: string | null;
  lastRunStatus: string | null;
  lastRunAt: string | null;
  status: string;
}

interface ChaosScript {
  id: string;
  scriptName: string;
  scriptType: string;
  status: string;
  lastRunAt: string | null;
}

interface OncallContact {
  id: string;
  roleCode: string;
  contactName: string;
  channel: string | null;
  status: string;
}

interface Summary {
  activeSlos: number;
  activeAlertRules: number;
  openAlertEvents: number;
  degradedWorkers: number;
  openBreakers: number;
  activeBackupJobs: number;
  scriptsReady: number;
  activeOncall: number;
}

const emptySloForm = { sloCode: '', name: '', serviceName: '', targetPct: '99.9' };
const emptyRuleForm = { ruleName: '', thresholdPct: '99', severity: 'WARNING' };
const emptyEventForm = { observedPct: '98.5' };
const emptyWorkerForm = { workerName: '', queueDepth: '0' };
const emptyBreakerForm = { dependencyName: '', failureThreshold: '5' };
const emptyBackupForm = { jobName: '', scheduleCron: '' };
const emptyScriptForm = { scriptName: '', scriptType: 'LOAD' };
const emptyOncallForm = { roleCode: '', contactName: '', channel: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'HEALTHY', 'CLOSED', 'READY', 'PASSED', 'RESOLVED', 'ACKNOWLEDGED'].includes(upper)) return 'success';
  if (['FAILED', 'STOPPED', 'OPEN', 'CRITICAL'].includes(upper)) return 'critical';
  if (['DEGRADED', 'HALF_OPEN', 'RUNNING', 'WARNING', 'PAUSED'].includes(upper)) return 'warning';
  if (['INACTIVE', 'IN_PROGRESS'].includes(upper)) return 'neutral';
  return 'information';
}

export function ReliabilityOpsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('slos');
  const [slos, setSlos] = useState<Slo[]>([]);
  const [rules, setRules] = useState<AlertRule[]>([]);
  const [events, setEvents] = useState<AlertEvent[]>([]);
  const [workers, setWorkers] = useState<Worker[]>([]);
  const [breakers, setBreakers] = useState<CircuitBreaker[]>([]);
  const [backups, setBackups] = useState<BackupJob[]>([]);
  const [scripts, setScripts] = useState<ChaosScript[]>([]);
  const [oncall, setOncall] = useState<OncallContact[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [sloForm, setSloForm] = useState(emptySloForm);
  const [ruleForm, setRuleForm] = useState(emptyRuleForm);
  const [eventForm, setEventForm] = useState(emptyEventForm);
  const [workerForm, setWorkerForm] = useState(emptyWorkerForm);
  const [breakerForm, setBreakerForm] = useState(emptyBreakerForm);
  const [backupForm, setBackupForm] = useState(emptyBackupForm);
  const [scriptForm, setScriptForm] = useState(emptyScriptForm);
  const [oncallForm, setOncallForm] = useState(emptyOncallForm);

  const load = useCallback(async () => {
    try {
      const [s, r, e, w, b, bk, sc, oc, sum] = await Promise.all([
        apiFetch<Slo[]>('/reliability-ops/slos').catch(() => [] as Slo[]),
        apiFetch<AlertRule[]>('/reliability-ops/alert-rules').catch(() => [] as AlertRule[]),
        apiFetch<AlertEvent[]>('/reliability-ops/alert-events').catch(() => [] as AlertEvent[]),
        apiFetch<Worker[]>('/reliability-ops/workers').catch(() => [] as Worker[]),
        apiFetch<CircuitBreaker[]>('/reliability-ops/circuit-breakers').catch(() => [] as CircuitBreaker[]),
        apiFetch<BackupJob[]>('/reliability-ops/backup-automation').catch(() => [] as BackupJob[]),
        apiFetch<ChaosScript[]>('/reliability-ops/scripts').catch(() => [] as ChaosScript[]),
        apiFetch<OncallContact[]>('/reliability-ops/oncall').catch(() => [] as OncallContact[]),
        apiFetch<Summary>('/reliability-ops/summary').catch(() => null),
      ]);
      setSlos(Array.isArray(s) ? s : []);
      setRules(Array.isArray(r) ? r : []);
      setEvents(Array.isArray(e) ? e : []);
      setWorkers(Array.isArray(w) ? w : []);
      setBreakers(Array.isArray(b) ? b : []);
      setBackups(Array.isArray(bk) ? bk : []);
      setScripts(Array.isArray(sc) ? sc : []);
      setOncall(Array.isArray(oc) ? oc : []);
      setSummary(sum);
      setError(null);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load reliability workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['reliabilityops'], load);

  async function act(path: string, key: string, body: Record<string, unknown> = {}, method = 'POST') {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      await load();
      return true;
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed');
      return false;
    } finally {
      setBusy(null);
    }
  }

  async function createSlo() {
    const ok = await act('/reliability-ops/slos', 'slo', {
      sloCode: sloForm.sloCode,
      name: sloForm.name,
      serviceName: sloForm.serviceName,
      targetPct: Number(sloForm.targetPct),
    });
    if (ok) {
      setSloForm(emptySloForm);
      setNotice('SLO created.');
    }
  }

  async function createRule() {
    const ok = await act('/reliability-ops/alert-rules', 'rule', {
      ruleName: ruleForm.ruleName,
      thresholdPct: Number(ruleForm.thresholdPct),
      severity: ruleForm.severity,
    });
    if (ok) {
      setRuleForm(emptyRuleForm);
      setNotice('Alert rule created.');
    }
  }

  async function createEvent() {
    const ok = await act('/reliability-ops/alert-events', 'event', {
      observedPct: Number(eventForm.observedPct),
    });
    if (ok) {
      setEventForm(emptyEventForm);
      setNotice('Alert event triggered.');
    }
  }

  async function createWorker() {
    const ok = await act('/reliability-ops/workers', 'worker', {
      workerName: workerForm.workerName,
      queueDepth: Number(workerForm.queueDepth),
    });
    if (ok) {
      setWorkerForm(emptyWorkerForm);
      setNotice('Worker registered.');
    }
  }

  async function createBreaker() {
    const ok = await act('/reliability-ops/circuit-breakers', 'breaker', {
      dependencyName: breakerForm.dependencyName,
      failureThreshold: Number(breakerForm.failureThreshold),
    });
    if (ok) {
      setBreakerForm(emptyBreakerForm);
      setNotice('Circuit breaker created.');
    }
  }

  async function createBackup() {
    const ok = await act('/reliability-ops/backup-automation', 'backup', {
      jobName: backupForm.jobName,
      scheduleCron: backupForm.scheduleCron || null,
    });
    if (ok) {
      setBackupForm(emptyBackupForm);
      setNotice('Backup job created.');
    }
  }

  async function createScript() {
    const ok = await act('/reliability-ops/scripts', 'script', {
      scriptName: scriptForm.scriptName,
      scriptType: scriptForm.scriptType,
    });
    if (ok) {
      setScriptForm(emptyScriptForm);
      setNotice('Script created.');
    }
  }

  async function createOncall() {
    const ok = await act('/reliability-ops/oncall', 'oncall', {
      roleCode: oncallForm.roleCode,
      contactName: oncallForm.contactName,
      channel: oncallForm.channel || null,
    });
    if (ok) {
      setOncallForm(emptyOncallForm);
      setNotice('On-call contact added.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active SLOs', value: String(summary.activeSlos ?? 0) },
        { label: 'Active alert rules', value: String(summary.activeAlertRules ?? 0) },
        { label: 'Open alert events', value: String(summary.openAlertEvents ?? 0) },
        { label: 'Degraded workers', value: String(summary.degradedWorkers ?? 0) },
        { label: 'Open breakers', value: String(summary.openBreakers ?? 0) },
        { label: 'Active backup jobs', value: String(summary.activeBackupJobs ?? 0) },
        { label: 'Scripts ready', value: String(summary.scriptsReady ?? 0) },
        { label: 'Active on-call', value: String(summary.activeOncall ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Reliability & Observability')}
        description="SLO alerts, worker monitoring, circuit breakers, backup automation, load/chaos scripts and on-call contacts."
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
            <TabsTrigger value="slos">SLOs</TabsTrigger>
            <TabsTrigger value="alert-rules">Alert rules</TabsTrigger>
            <TabsTrigger value="alert-events">Alert events</TabsTrigger>
            <TabsTrigger value="workers">Workers</TabsTrigger>
            <TabsTrigger value="circuit-breakers">Circuit breakers</TabsTrigger>
            <TabsTrigger value="backup-automation">Backup automation</TabsTrigger>
            <TabsTrigger value="scripts">Load &amp; chaos scripts</TabsTrigger>
            <TabsTrigger value="oncall">On-call</TabsTrigger>
          </TabsList>

          <TabsContent value="slos">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Service</TableHead>
                      <TableHead>Target %</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {slos.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No SLOs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {slos.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.sloCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.serviceName}</TableCell>
                        <TableCell>{row.targetPct}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf={WRITE}>
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `slo-${row.id}`}
                              onClick={() =>
                                void act(`/reliability-ops/slos/${row.id}/status`, `slo-${row.id}`, {
                                  status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE',
                                }, 'PATCH')
                              }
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

              <Can anyOf={WRITE}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create SLO</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="SLO code" value={sloForm.sloCode} onChange={(e) => setSloForm({ ...sloForm, sloCode: e.target.value })} />
                      <Input label="SLO name" value={sloForm.name} onChange={(e) => setSloForm({ ...sloForm, name: e.target.value })} />
                      <Input label="SLO service" value={sloForm.serviceName} onChange={(e) => setSloForm({ ...sloForm, serviceName: e.target.value })} />
                      <Input label="SLO target %" value={sloForm.targetPct} onChange={(e) => setSloForm({ ...sloForm, targetPct: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'slo' || !sloForm.sloCode.trim() || !sloForm.name.trim() || !sloForm.serviceName.trim()}
                        onClick={() => void createSlo()}
                      >
                        Create SLO
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="alert-rules">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Rule</TableHead>
                      <TableHead>Threshold %</TableHead>
                      <TableHead>Severity</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {rules.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No alert rules recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {rules.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.ruleName}</TableCell>
                        <TableCell>{row.thresholdPct}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.severity)}>{row.severity}</Badge>
                        </TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf={ALERT}>
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `rule-${row.id}`}
                              onClick={() =>
                                void act(`/reliability-ops/alert-rules/${row.id}/status`, `rule-${row.id}`, {
                                  status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE',
                                }, 'PATCH')
                              }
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

              <Can anyOf={ALERT}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create alert rule</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Rule name" value={ruleForm.ruleName} onChange={(e) => setRuleForm({ ...ruleForm, ruleName: e.target.value })} />
                      <Input label="Threshold %" value={ruleForm.thresholdPct} onChange={(e) => setRuleForm({ ...ruleForm, thresholdPct: e.target.value })} />
                      <Select label="Severity" value={ruleForm.severity} onChange={(e) => setRuleForm({ ...ruleForm, severity: e.target.value })}>
                        {RULE_SEVERITIES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'rule' || !ruleForm.ruleName.trim()}
                        onClick={() => void createRule()}
                      >
                        Create alert rule
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="alert-events">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Observed %</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Triggered at</TableHead>
                      <TableHead>Acknowledged at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {events.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No alert events recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {events.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.observedPct}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.triggeredAt ?? '-'}</TableCell>
                        <TableCell>{row.acknowledgedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf={ALERT}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `event-${row.id}`}
                                  onClick={() =>
                                    void act(`/reliability-ops/alert-events/${row.id}/status`, `event-${row.id}`, { status: 'ACKNOWLEDGED' }, 'PATCH')
                                  }
                                >
                                  Acknowledge
                                </Button>
                              ) : null}
                              {row.status !== 'RESOLVED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `event-${row.id}`}
                                  onClick={() =>
                                    void act(`/reliability-ops/alert-events/${row.id}/status`, `event-${row.id}`, { status: 'RESOLVED' }, 'PATCH')
                                  }
                                >
                                  Resolve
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

              <Can anyOf={ALERT}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Trigger alert event</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Observed %" value={eventForm.observedPct} onChange={(e) => setEventForm({ ...eventForm, observedPct: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'event'} onClick={() => void createEvent()}>
                        Trigger alert event
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="workers">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Worker</TableHead>
                      <TableHead>Queue depth</TableHead>
                      <TableHead>Last heartbeat</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {workers.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No workers monitored.</TableCell>
                      </TableRow>
                    ) : null}
                    {workers.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.workerName}</TableCell>
                        <TableCell>{row.queueDepth}</TableCell>
                        <TableCell>{row.lastHeartbeatAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf={WRITE}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'DEGRADED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `worker-${row.id}`}
                                  onClick={() =>
                                    void act(`/reliability-ops/workers/${row.id}/status`, `worker-${row.id}`, { status: 'DEGRADED' }, 'PATCH')
                                  }
                                >
                                  Mark degraded
                                </Button>
                              ) : null}
                              {row.status !== 'HEALTHY' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `worker-${row.id}`}
                                  onClick={() =>
                                    void act(`/reliability-ops/workers/${row.id}/status`, `worker-${row.id}`, { status: 'HEALTHY' }, 'PATCH')
                                  }
                                >
                                  Mark healthy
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

              <Can anyOf={WRITE}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Register worker</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Worker name" value={workerForm.workerName} onChange={(e) => setWorkerForm({ ...workerForm, workerName: e.target.value })} />
                      <Input label="Queue depth" value={workerForm.queueDepth} onChange={(e) => setWorkerForm({ ...workerForm, queueDepth: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'worker' || !workerForm.workerName.trim()} onClick={() => void createWorker()}>
                        Register worker
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="circuit-breakers">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Dependency</TableHead>
                      <TableHead>Failure threshold</TableHead>
                      <TableHead>State</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {breakers.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No circuit breakers recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {breakers.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.dependencyName}</TableCell>
                        <TableCell>{row.failureThreshold}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.state)}>{row.state}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf={WRITE}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.state !== 'OPEN' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `breaker-${row.id}`}
                                  onClick={() =>
                                    void act(`/reliability-ops/circuit-breakers/${row.id}/status`, `breaker-${row.id}`, { status: 'OPEN' }, 'PATCH')
                                  }
                                >
                                  Open breaker
                                </Button>
                              ) : null}
                              {row.state === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `breaker-${row.id}`}
                                  onClick={() =>
                                    void act(`/reliability-ops/circuit-breakers/${row.id}/status`, `breaker-${row.id}`, { status: 'HALF_OPEN' }, 'PATCH')
                                  }
                                >
                                  Half-open
                                </Button>
                              ) : null}
                              {row.state !== 'CLOSED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `breaker-${row.id}`}
                                  onClick={() =>
                                    void act(`/reliability-ops/circuit-breakers/${row.id}/status`, `breaker-${row.id}`, { status: 'CLOSED' }, 'PATCH')
                                  }
                                >
                                  Close breaker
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

              <Can anyOf={WRITE}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create circuit breaker</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Dependency name" value={breakerForm.dependencyName} onChange={(e) => setBreakerForm({ ...breakerForm, dependencyName: e.target.value })} />
                      <Input label="Failure threshold" value={breakerForm.failureThreshold} onChange={(e) => setBreakerForm({ ...breakerForm, failureThreshold: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'breaker' || !breakerForm.dependencyName.trim()} onClick={() => void createBreaker()}>
                        Create circuit breaker
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="backup-automation">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Job</TableHead>
                      <TableHead>Schedule</TableHead>
                      <TableHead>Last run status</TableHead>
                      <TableHead>Last run at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {backups.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No backup jobs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {backups.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.jobName}</TableCell>
                        <TableCell>{row.scheduleCron ?? '-'}</TableCell>
                        <TableCell>{row.lastRunStatus ?? '-'}</TableCell>
                        <TableCell>{row.lastRunAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf={WRITE}>
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `backup-${row.id}`}
                              onClick={() =>
                                void act(`/reliability-ops/backup-automation/${row.id}/status`, `backup-${row.id}`, {
                                  status: row.status === 'ACTIVE' ? 'PAUSED' : 'ACTIVE',
                                }, 'PATCH')
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Pause' : 'Resume'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf={WRITE}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create backup job</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Job name" value={backupForm.jobName} onChange={(e) => setBackupForm({ ...backupForm, jobName: e.target.value })} />
                      <Input label="Schedule cron" value={backupForm.scheduleCron} onChange={(e) => setBackupForm({ ...backupForm, scheduleCron: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'backup' || !backupForm.jobName.trim()} onClick={() => void createBackup()}>
                        Create backup job
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="scripts">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Script</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Last run at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {scripts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No load or chaos scripts recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {scripts.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.scriptName}</TableCell>
                        <TableCell>{row.scriptType}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.lastRunAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf={WRITE}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'READY' || row.status === 'FAILED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `script-${row.id}`}
                                  onClick={() =>
                                    void act(`/reliability-ops/scripts/${row.id}/status`, `script-${row.id}`, { status: 'RUNNING' }, 'PATCH')
                                  }
                                >
                                  Run script
                                </Button>
                              ) : null}
                              {row.status === 'RUNNING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `script-${row.id}`}
                                    onClick={() =>
                                      void act(`/reliability-ops/scripts/${row.id}/status`, `script-${row.id}`, { status: 'PASSED' }, 'PATCH')
                                    }
                                  >
                                    Mark passed
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `script-${row.id}`}
                                    onClick={() =>
                                      void act(`/reliability-ops/scripts/${row.id}/status`, `script-${row.id}`, { status: 'FAILED' }, 'PATCH')
                                    }
                                  >
                                    Mark failed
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

              <Can anyOf={WRITE}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create script</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Script name" value={scriptForm.scriptName} onChange={(e) => setScriptForm({ ...scriptForm, scriptName: e.target.value })} />
                      <Select label="Script type" value={scriptForm.scriptType} onChange={(e) => setScriptForm({ ...scriptForm, scriptType: e.target.value })}>
                        {SCRIPT_TYPES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button disabled={busy === 'script' || !scriptForm.scriptName.trim()} onClick={() => void createScript()}>
                        Create script
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="oncall">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Role</TableHead>
                      <TableHead>Contact</TableHead>
                      <TableHead>Channel</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {oncall.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No on-call contacts recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {oncall.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.roleCode}</TableCell>
                        <TableCell>{row.contactName}</TableCell>
                        <TableCell>{row.channel ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf={WRITE}>
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `oncall-${row.id}`}
                              onClick={() =>
                                void act(`/reliability-ops/oncall/${row.id}/status`, `oncall-${row.id}`, {
                                  status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE',
                                }, 'PATCH')
                              }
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

              <Can anyOf={WRITE}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add on-call contact</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Role code" value={oncallForm.roleCode} onChange={(e) => setOncallForm({ ...oncallForm, roleCode: e.target.value })} />
                      <Input label="Contact name" value={oncallForm.contactName} onChange={(e) => setOncallForm({ ...oncallForm, contactName: e.target.value })} />
                      <Input label="Channel" value={oncallForm.channel} onChange={(e) => setOncallForm({ ...oncallForm, channel: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'oncall' || !oncallForm.roleCode.trim() || !oncallForm.contactName.trim()}
                        onClick={() => void createOncall()}
                      >
                        Add on-call contact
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
