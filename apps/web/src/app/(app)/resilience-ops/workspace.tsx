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

const BACKUP_TYPES = ['FULL', 'INCREMENTAL'];
const TENANT_RESULTS = ['PASS', 'FAIL'];

interface BackupRun {
  id: string;
  backupRef: string;
  backupType: string;
  sizeMb: number | null;
  immutabilityUntil: string | null;
  status: string;
  completedAt: string | null;
}

interface RestoreTest {
  id: string;
  backupId: string | null;
  rpoMinutes: number | null;
  rtoMinutes: number | null;
  status: string;
  executedAt: string | null;
  evidenceRef: string | null;
}

interface DrPlan {
  id: string;
  planName: string;
  region: string | null;
  rpoMinutes: number;
  rtoMinutes: number;
  status: string;
  approvedBy: string | null;
  approvedAt: string | null;
}

interface DrDrill {
  id: string;
  drPlanId: string | null;
  drillDate: string;
  status: string;
  result: string | null;
  evidenceRef: string | null;
}

interface ChaosExperiment {
  id: string;
  experimentName: string;
  targetComponent: string;
  status: string;
  result: string | null;
  executedAt: string | null;
}

interface LoadTestRun {
  id: string;
  scenario: string;
  virtualUsers: number;
  p95Ms: number | null;
  errorPct: number | null;
  status: string;
  executedAt: string | null;
}

interface TenantTest {
  id: string;
  testName: string;
  result: string;
  details: string | null;
  executedAt: string | null;
}

interface SloDefinition {
  id: string;
  sloCode: string;
  name: string;
  targetPct: number;
  windowDays: number;
  status: string;
}

interface SloMeasurement {
  id: string;
  sloId: string | null;
  period: string;
  actualPct: number;
  errorBudgetRemainingPct: number | null;
  status: string;
  measuredAt: string | null;
}

interface IncidentRunbook {
  id: string;
  runbookCode: string;
  title: string;
  steps: string | null;
  status: string;
  approvedAt: string | null;
}

interface StatusComponent {
  id: string;
  componentName: string;
  status: string;
  updatedAt: string | null;
}

interface BreachDrill {
  id: string;
  drillDate: string;
  authority: string | null;
  status: string;
  evidenceRef: string | null;
  executedAt: string | null;
}

interface Summary {
  completedBackups: number;
  failedBackups: number;
  failedRestores: number;
  approvedDrPlans: number;
  completedDrDrills: number;
  chaosFailures: number;
  passedLoadTests: number;
  tenantTestFailures: number;
  activeSlos: number;
  sloBreaches: number;
  approvedRunbooks: number;
  componentOutages: number;
  completedBreachDrills: number;
}

const WRITE = 'resilops:write:resilience';
const MANAGE_DR = 'resilops:manage:dr';

const emptyBackup = { backupRef: '', backupType: 'FULL', sizeMb: '' };
const emptyRestore = { backupId: '', rpoMinutes: '', rtoMinutes: '', evidenceRef: '' };
const emptyDrPlan = { planName: '', region: '', rpoMinutes: '', rtoMinutes: '' };
const emptyDrDrill = { drPlanId: '', drillDate: '', result: '', evidenceRef: '' };
const emptyChaos = { experimentName: '', targetComponent: '' };
const emptyLoad = { scenario: '', virtualUsers: '', p95Ms: '' };
const emptyTenant = { testName: '', result: 'PASS', details: '' };
const emptySlo = { sloCode: '', name: '', targetPct: '', windowDays: '' };
const emptyMeasurement = { sloId: '', period: '', actualPct: '', errorBudgetRemainingPct: '' };
const emptyRunbook = { runbookCode: '', title: '', steps: '' };
const emptyComponent = { componentName: '' };
const emptyBreachDrill = { drillDate: '', authority: '', evidenceRef: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['COMPLETED', 'APPROVED', 'PASS', 'PASSED', 'ACTIVE', 'MEASURED', 'OPERATIONAL'].includes(upper)) return 'success';
  if (['FAILED', 'FAIL', 'BREACHED', 'OUTAGE', 'RETIRED'].includes(upper)) return 'critical';
  if (['PLANNED', 'DRAFT', 'DEGRADED', 'RUNNING'].includes(upper)) return 'warning';
  if (['INACTIVE'].includes(upper)) return 'neutral';
  return 'information';
}

function numOrNull(v: string): number | null {
  const trimmed = v.trim();
  if (!trimmed) return null;
  const n = Number(trimmed);
  return Number.isFinite(n) ? n : null;
}

export function ResilienceOpsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('backups');
  const [backups, setBackups] = useState<BackupRun[]>([]);
  const [restores, setRestores] = useState<RestoreTest[]>([]);
  const [drPlans, setDrPlans] = useState<DrPlan[]>([]);
  const [drDrills, setDrDrills] = useState<DrDrill[]>([]);
  const [chaos, setChaos] = useState<ChaosExperiment[]>([]);
  const [loadTests, setLoadTests] = useState<LoadTestRun[]>([]);
  const [tenantTests, setTenantTests] = useState<TenantTest[]>([]);
  const [slos, setSlos] = useState<SloDefinition[]>([]);
  const [measurements, setMeasurements] = useState<SloMeasurement[]>([]);
  const [runbooks, setRunbooks] = useState<IncidentRunbook[]>([]);
  const [components, setComponents] = useState<StatusComponent[]>([]);
  const [breachDrills, setBreachDrills] = useState<BreachDrill[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [backupForm, setBackupForm] = useState(emptyBackup);
  const [restoreForm, setRestoreForm] = useState(emptyRestore);
  const [drPlanForm, setDrPlanForm] = useState(emptyDrPlan);
  const [drDrillForm, setDrDrillForm] = useState(emptyDrDrill);
  const [chaosForm, setChaosForm] = useState(emptyChaos);
  const [loadForm, setLoadForm] = useState(emptyLoad);
  const [tenantForm, setTenantForm] = useState(emptyTenant);
  const [sloForm, setSloForm] = useState(emptySlo);
  const [measurementForm, setMeasurementForm] = useState(emptyMeasurement);
  const [runbookForm, setRunbookForm] = useState(emptyRunbook);
  const [componentForm, setComponentForm] = useState(emptyComponent);
  const [breachDrillForm, setBreachDrillForm] = useState(emptyBreachDrill);

  const load = useCallback(async () => {
    try {
      const [bk, rt, dp, dd, ch, lt, tt, sl, sm, rb, sc, bd, sum] = await Promise.all([
        apiFetch<BackupRun[]>('/resilience-ops/backups').catch(() => [] as BackupRun[]),
        apiFetch<RestoreTest[]>('/resilience-ops/restore-tests').catch(() => [] as RestoreTest[]),
        apiFetch<DrPlan[]>('/resilience-ops/dr-plans').catch(() => [] as DrPlan[]),
        apiFetch<DrDrill[]>('/resilience-ops/dr-drills').catch(() => [] as DrDrill[]),
        apiFetch<ChaosExperiment[]>('/resilience-ops/chaos').catch(() => [] as ChaosExperiment[]),
        apiFetch<LoadTestRun[]>('/resilience-ops/load-tests').catch(() => [] as LoadTestRun[]),
        apiFetch<TenantTest[]>('/resilience-ops/tenant-tests').catch(() => [] as TenantTest[]),
        apiFetch<SloDefinition[]>('/resilience-ops/slos').catch(() => [] as SloDefinition[]),
        apiFetch<SloMeasurement[]>('/resilience-ops/slo-measurements').catch(() => [] as SloMeasurement[]),
        apiFetch<IncidentRunbook[]>('/resilience-ops/runbooks').catch(() => [] as IncidentRunbook[]),
        apiFetch<StatusComponent[]>('/resilience-ops/status-components').catch(() => [] as StatusComponent[]),
        apiFetch<BreachDrill[]>('/resilience-ops/breach-drills').catch(() => [] as BreachDrill[]),
        apiFetch<Summary>('/resilience-ops/summary').catch(() => null),
      ]);
      setBackups(Array.isArray(bk) ? bk : []);
      setRestores(Array.isArray(rt) ? rt : []);
      setDrPlans(Array.isArray(dp) ? dp : []);
      setDrDrills(Array.isArray(dd) ? dd : []);
      setChaos(Array.isArray(ch) ? ch : []);
      setLoadTests(Array.isArray(lt) ? lt : []);
      setTenantTests(Array.isArray(tt) ? tt : []);
      setSlos(Array.isArray(sl) ? sl : []);
      setMeasurements(Array.isArray(sm) ? sm : []);
      setRunbooks(Array.isArray(rb) ? rb : []);
      setComponents(Array.isArray(sc) ? sc : []);
      setBreachDrills(Array.isArray(bd) ? bd : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load resilience operations workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['resilops'], load);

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

  const cards = summary
    ? [
        { label: 'Completed backups', value: String(summary.completedBackups ?? 0) },
        { label: 'Failed restores', value: String(summary.failedRestores ?? 0) },
        { label: 'Approved DR plans', value: String(summary.approvedDrPlans ?? 0) },
        { label: 'Active SLOs', value: String(summary.activeSlos ?? 0) },
        { label: 'SLO breaches', value: String(summary.sloBreaches ?? 0) },
        { label: 'Component outages', value: String(summary.componentOutages ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Resilience Operations & DR')}
        description="Backup, DR, chaos, load, tenant isolation, SLO, runbooks, status page and breach drills."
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
            <TabsTrigger value="backups">Backups</TabsTrigger>
            <TabsTrigger value="restores">Restore tests</TabsTrigger>
            <TabsTrigger value="dr-plans">DR plans</TabsTrigger>
            <TabsTrigger value="dr-drills">DR drills</TabsTrigger>
            <TabsTrigger value="chaos">Chaos</TabsTrigger>
            <TabsTrigger value="load">Load tests</TabsTrigger>
            <TabsTrigger value="tenant">Tenant tests</TabsTrigger>
            <TabsTrigger value="slos">SLOs</TabsTrigger>
            <TabsTrigger value="measurements">SLO measurements</TabsTrigger>
            <TabsTrigger value="runbooks">Runbooks</TabsTrigger>
            <TabsTrigger value="components">Status components</TabsTrigger>
            <TabsTrigger value="breach">Breach drills</TabsTrigger>
          </TabsList>

          <TabsContent value="backups">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Reference</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Size (MB)</TableHead>
                      <TableHead>Immutability until</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {backups.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No backups recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {backups.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.backupRef}</TableCell>
                        <TableCell>{row.backupType}</TableCell>
                        <TableCell>{row.sizeMb ?? '-'}</TableCell>
                        <TableCell>{row.immutabilityUntil ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf={WRITE}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              <Button
                                size="sm"
                                disabled={busy === `bk-${row.id}`}
                                onClick={() => void act(`/resilience-ops/backups/${row.id}/status`, `bk-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                              >
                                Completed
                              </Button>
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `bk-${row.id}`}
                                onClick={() => void act(`/resilience-ops/backups/${row.id}/status`, `bk-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                              >
                                Failed
                              </Button>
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
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record backup</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Backup reference" value={backupForm.backupRef} onChange={(e) => setBackupForm({ ...backupForm, backupRef: e.target.value })} />
                    <Select label="Backup type" value={backupForm.backupType} onChange={(e) => setBackupForm({ ...backupForm, backupType: e.target.value })}>
                      {BACKUP_TYPES.map((b) => (
                        <option key={b} value={b}>
                          {b}
                        </option>
                      ))}
                    </Select>
                    <Input label="Backup size MB" value={backupForm.sizeMb} onChange={(e) => setBackupForm({ ...backupForm, sizeMb: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'backup' || !backupForm.backupRef.trim()}
                      onClick={async () => {
                        const ok = await act('/resilience-ops/backups', 'backup', {
                          backupRef: backupForm.backupRef,
                          backupType: backupForm.backupType,
                          sizeMb: numOrNull(backupForm.sizeMb),
                        });
                        if (ok) {
                          setBackupForm(emptyBackup);
                          setNotice('Backup recorded.');
                        }
                      }}
                    >
                      Record backup
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="restores">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Backup</TableHead>
                      <TableHead>RPO (min)</TableHead>
                      <TableHead>RTO (min)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Executed at</TableHead>
                      <TableHead>Evidence</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {restores.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No restore tests recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {restores.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.backupId ? row.backupId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.rpoMinutes ?? '-'}</TableCell>
                        <TableCell>{row.rtoMinutes ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.executedAt ?? '-'}</TableCell>
                        <TableCell>{row.evidenceRef ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf={WRITE}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              <Button
                                size="sm"
                                disabled={busy === `rt-${row.id}`}
                                onClick={() => void act(`/resilience-ops/restore-tests/${row.id}/status`, `rt-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                              >
                                Completed
                              </Button>
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `rt-${row.id}`}
                                onClick={() => void act(`/resilience-ops/restore-tests/${row.id}/status`, `rt-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                              >
                                Failed
                              </Button>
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
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Plan restore test</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Restore backup ID" value={restoreForm.backupId} onChange={(e) => setRestoreForm({ ...restoreForm, backupId: e.target.value })} />
                    <Input label="Restore RPO minutes" value={restoreForm.rpoMinutes} onChange={(e) => setRestoreForm({ ...restoreForm, rpoMinutes: e.target.value })} />
                    <Input label="Restore RTO minutes" value={restoreForm.rtoMinutes} onChange={(e) => setRestoreForm({ ...restoreForm, rtoMinutes: e.target.value })} />
                    <Input label="Restore evidence ref" value={restoreForm.evidenceRef} onChange={(e) => setRestoreForm({ ...restoreForm, evidenceRef: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'restore'}
                      onClick={async () => {
                        const ok = await act('/resilience-ops/restore-tests', 'restore', {
                          backupId: restoreForm.backupId.trim() || null,
                          rpoMinutes: numOrNull(restoreForm.rpoMinutes),
                          rtoMinutes: numOrNull(restoreForm.rtoMinutes),
                          evidenceRef: restoreForm.evidenceRef || null,
                        });
                        if (ok) {
                          setRestoreForm(emptyRestore);
                          setNotice('Restore test planned.');
                        }
                      }}
                    >
                      Plan restore test
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="dr-plans">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Plan</TableHead>
                      <TableHead>Region</TableHead>
                      <TableHead>RPO (min)</TableHead>
                      <TableHead>RTO (min)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Approved at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {drPlans.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No DR plans recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {drPlans.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.planName}</TableCell>
                        <TableCell>{row.region ?? '-'}</TableCell>
                        <TableCell>{row.rpoMinutes}</TableCell>
                        <TableCell>{row.rtoMinutes}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.approvedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf={MANAGE_DR}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `dp-${row.id}`}
                                  onClick={() => void act(`/resilience-ops/dr-plans/${row.id}/status`, `dp-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                >
                                  Approve
                                </Button>
                              ) : null}
                              {row.status !== 'RETIRED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `dp-${row.id}`}
                                  onClick={() => void act(`/resilience-ops/dr-plans/${row.id}/status`, `dp-${row.id}`, { status: 'RETIRED' }, 'PATCH')}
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

              <Can anyOf={MANAGE_DR}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New DR plan</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="DR plan name" value={drPlanForm.planName} onChange={(e) => setDrPlanForm({ ...drPlanForm, planName: e.target.value })} />
                    <Input label="DR region" value={drPlanForm.region} onChange={(e) => setDrPlanForm({ ...drPlanForm, region: e.target.value })} />
                    <Input label="DR plan RPO minutes" value={drPlanForm.rpoMinutes} onChange={(e) => setDrPlanForm({ ...drPlanForm, rpoMinutes: e.target.value })} />
                    <Input label="DR plan RTO minutes" value={drPlanForm.rtoMinutes} onChange={(e) => setDrPlanForm({ ...drPlanForm, rtoMinutes: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={
                        busy === 'drplan' ||
                        !drPlanForm.planName.trim() ||
                        !drPlanForm.rpoMinutes.trim() ||
                        !drPlanForm.rtoMinutes.trim()
                      }
                      onClick={async () => {
                        const ok = await act('/resilience-ops/dr-plans', 'drplan', {
                          planName: drPlanForm.planName,
                          region: drPlanForm.region || null,
                          rpoMinutes: numOrNull(drPlanForm.rpoMinutes),
                          rtoMinutes: numOrNull(drPlanForm.rtoMinutes),
                        });
                        if (ok) {
                          setDrPlanForm(emptyDrPlan);
                          setNotice('DR plan created.');
                        }
                      }}
                    >
                      Create DR plan
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="dr-drills">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Drill date</TableHead>
                      <TableHead>DR plan</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Evidence</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {drDrills.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No DR drills recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {drDrills.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.drillDate}</TableCell>
                        <TableCell>{row.drPlanId ? row.drPlanId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.result ?? '-'}</TableCell>
                        <TableCell>{row.evidenceRef ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf={MANAGE_DR}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              <Button
                                size="sm"
                                disabled={busy === `dd-${row.id}`}
                                onClick={() => void act(`/resilience-ops/dr-drills/${row.id}/status`, `dd-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                              >
                                Completed
                              </Button>
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `dd-${row.id}`}
                                onClick={() => void act(`/resilience-ops/dr-drills/${row.id}/status`, `dd-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                              >
                                Failed
                              </Button>
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf={MANAGE_DR}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Plan DR drill</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Drill date" type="date" value={drDrillForm.drillDate} onChange={(e) => setDrDrillForm({ ...drDrillForm, drillDate: e.target.value })} />
                    <Input label="Drill DR plan ID" value={drDrillForm.drPlanId} onChange={(e) => setDrDrillForm({ ...drDrillForm, drPlanId: e.target.value })} />
                    <Input label="Drill result" value={drDrillForm.result} onChange={(e) => setDrDrillForm({ ...drDrillForm, result: e.target.value })} />
                    <Input label="Drill evidence ref" value={drDrillForm.evidenceRef} onChange={(e) => setDrDrillForm({ ...drDrillForm, evidenceRef: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'drdrill' || !drDrillForm.drillDate}
                      onClick={async () => {
                        const ok = await act('/resilience-ops/dr-drills', 'drdrill', {
                          drPlanId: drDrillForm.drPlanId.trim() || null,
                          drillDate: drDrillForm.drillDate,
                          result: drDrillForm.result || null,
                          evidenceRef: drDrillForm.evidenceRef || null,
                        });
                        if (ok) {
                          setDrDrillForm(emptyDrDrill);
                          setNotice('DR drill planned.');
                        }
                      }}
                    >
                      Plan DR drill
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="chaos">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Experiment</TableHead>
                      <TableHead>Target component</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Executed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {chaos.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No chaos experiments recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {chaos.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.experimentName}</TableCell>
                        <TableCell>{row.targetComponent}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.result ?? '-'}</TableCell>
                        <TableCell>{row.executedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf={WRITE}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              <Button
                                size="sm"
                                disabled={busy === `ch-${row.id}`}
                                onClick={() => void act(`/resilience-ops/chaos/${row.id}/status`, `ch-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                              >
                                Completed
                              </Button>
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `ch-${row.id}`}
                                onClick={() => void act(`/resilience-ops/chaos/${row.id}/status`, `ch-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                              >
                                Failed
                              </Button>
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
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New chaos experiment</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Chaos experiment name" value={chaosForm.experimentName} onChange={(e) => setChaosForm({ ...chaosForm, experimentName: e.target.value })} />
                    <Input label="Chaos target component" value={chaosForm.targetComponent} onChange={(e) => setChaosForm({ ...chaosForm, targetComponent: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'chaos' || !chaosForm.experimentName.trim() || !chaosForm.targetComponent.trim()}
                      onClick={async () => {
                        const ok = await act('/resilience-ops/chaos', 'chaos', {
                          experimentName: chaosForm.experimentName,
                          targetComponent: chaosForm.targetComponent,
                        });
                        if (ok) {
                          setChaosForm(emptyChaos);
                          setNotice('Chaos experiment created.');
                        }
                      }}
                    >
                      Create chaos experiment
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="load">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Scenario</TableHead>
                      <TableHead>Virtual users</TableHead>
                      <TableHead>p95 (ms)</TableHead>
                      <TableHead>Error %</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Executed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {loadTests.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No load test runs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {loadTests.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.scenario}</TableCell>
                        <TableCell>{row.virtualUsers}</TableCell>
                        <TableCell>{row.p95Ms ?? '-'}</TableCell>
                        <TableCell>{row.errorPct ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.executedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf={WRITE}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PLANNED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `lt-${row.id}`}
                                  onClick={() => void act(`/resilience-ops/load-tests/${row.id}/status`, `lt-${row.id}`, { status: 'RUNNING' }, 'PATCH')}
                                >
                                  Start
                                </Button>
                              ) : null}
                              <Button
                                size="sm"
                                disabled={busy === `lt-${row.id}`}
                                onClick={() => void act(`/resilience-ops/load-tests/${row.id}/status`, `lt-${row.id}`, { status: 'PASSED' }, 'PATCH')}
                              >
                                Passed
                              </Button>
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `lt-${row.id}`}
                                onClick={() => void act(`/resilience-ops/load-tests/${row.id}/status`, `lt-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                              >
                                Failed
                              </Button>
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
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New load test</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Load scenario" value={loadForm.scenario} onChange={(e) => setLoadForm({ ...loadForm, scenario: e.target.value })} />
                    <Input label="Load virtual users" value={loadForm.virtualUsers} onChange={(e) => setLoadForm({ ...loadForm, virtualUsers: e.target.value })} />
                    <Input label="Load p95 ms" value={loadForm.p95Ms} onChange={(e) => setLoadForm({ ...loadForm, p95Ms: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'load' || !loadForm.scenario.trim() || !loadForm.virtualUsers.trim()}
                      onClick={async () => {
                        const ok = await act('/resilience-ops/load-tests', 'load', {
                          scenario: loadForm.scenario,
                          virtualUsers: numOrNull(loadForm.virtualUsers),
                          p95Ms: numOrNull(loadForm.p95Ms),
                        });
                        if (ok) {
                          setLoadForm(emptyLoad);
                          setNotice('Load test created.');
                        }
                      }}
                    >
                      Create load test
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="tenant">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Test</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Details</TableHead>
                      <TableHead>Executed at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {tenantTests.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No tenant isolation tests recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {tenantTests.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.testName}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.result)}>{row.result}</Badge>
                        </TableCell>
                        <TableCell>{row.details ?? '-'}</TableCell>
                        <TableCell>{row.executedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf={WRITE}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record tenant test</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Tenant test name" value={tenantForm.testName} onChange={(e) => setTenantForm({ ...tenantForm, testName: e.target.value })} />
                    <Select label="Tenant test result" value={tenantForm.result} onChange={(e) => setTenantForm({ ...tenantForm, result: e.target.value })}>
                      {TENANT_RESULTS.map((r) => (
                        <option key={r} value={r}>
                          {r}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Textarea
                      aria-label="Tenant test details"
                      rows={2}
                      value={tenantForm.details}
                      onChange={(e) => setTenantForm({ ...tenantForm, details: e.target.value })}
                    />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'tenant' || !tenantForm.testName.trim()}
                      onClick={async () => {
                        const ok = await act('/resilience-ops/tenant-tests', 'tenant', {
                          testName: tenantForm.testName,
                          result: tenantForm.result,
                          details: tenantForm.details || null,
                        });
                        if (ok) {
                          setTenantForm(emptyTenant);
                          setNotice('Tenant test recorded.');
                        }
                      }}
                    >
                      Record tenant test
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="slos">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Target %</TableHead>
                      <TableHead>Window (days)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {slos.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No SLO definitions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {slos.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.sloCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.targetPct}</TableCell>
                        <TableCell>{row.windowDays}</TableCell>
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
                                void act(
                                  `/resilience-ops/slos/${row.id}/status`,
                                  `slo-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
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
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New SLO</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="SLO code" value={sloForm.sloCode} onChange={(e) => setSloForm({ ...sloForm, sloCode: e.target.value })} />
                    <Input label="SLO name" value={sloForm.name} onChange={(e) => setSloForm({ ...sloForm, name: e.target.value })} />
                    <Input label="SLO target pct" value={sloForm.targetPct} onChange={(e) => setSloForm({ ...sloForm, targetPct: e.target.value })} />
                    <Input label="SLO window days" value={sloForm.windowDays} onChange={(e) => setSloForm({ ...sloForm, windowDays: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'slo' || !sloForm.sloCode.trim() || !sloForm.name.trim() || !sloForm.targetPct.trim() || !sloForm.windowDays.trim()}
                      onClick={async () => {
                        const ok = await act('/resilience-ops/slos', 'slo', {
                          sloCode: sloForm.sloCode,
                          name: sloForm.name,
                          targetPct: numOrNull(sloForm.targetPct),
                          windowDays: numOrNull(sloForm.windowDays),
                        });
                        if (ok) {
                          setSloForm(emptySlo);
                          setNotice('SLO created.');
                        }
                      }}
                    >
                      Create SLO
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="measurements">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>SLO</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Actual %</TableHead>
                      <TableHead>Error budget remaining %</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Measured at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {measurements.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No SLO measurements recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {measurements.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.sloId ? row.sloId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.actualPct}</TableCell>
                        <TableCell>{row.errorBudgetRemainingPct ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.measuredAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf={WRITE}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record SLO measurement</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Measurement SLO ID" value={measurementForm.sloId} onChange={(e) => setMeasurementForm({ ...measurementForm, sloId: e.target.value })} />
                    <Input label="Measurement period" value={measurementForm.period} onChange={(e) => setMeasurementForm({ ...measurementForm, period: e.target.value })} />
                    <Input label="Measurement actual pct" value={measurementForm.actualPct} onChange={(e) => setMeasurementForm({ ...measurementForm, actualPct: e.target.value })} />
                    <Input
                      label="Measurement error budget pct"
                      value={measurementForm.errorBudgetRemainingPct}
                      onChange={(e) => setMeasurementForm({ ...measurementForm, errorBudgetRemainingPct: e.target.value })}
                    />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'measurement' || !measurementForm.period.trim() || !measurementForm.actualPct.trim()}
                      onClick={async () => {
                        const ok = await act('/resilience-ops/slo-measurements', 'measurement', {
                          sloId: measurementForm.sloId.trim() || null,
                          period: measurementForm.period,
                          actualPct: numOrNull(measurementForm.actualPct),
                          errorBudgetRemainingPct: numOrNull(measurementForm.errorBudgetRemainingPct),
                        });
                        if (ok) {
                          setMeasurementForm(emptyMeasurement);
                          setNotice('SLO measurement recorded.');
                        }
                      }}
                    >
                      Record measurement
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="runbooks">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Title</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Approved at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {runbooks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No incident runbooks recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {runbooks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.runbookCode}</TableCell>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.approvedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf={MANAGE_DR}>
                            {row.status === 'DRAFT' ? (
                              <Button
                                size="sm"
                                disabled={busy === `rb-${row.id}`}
                                onClick={() => void act(`/resilience-ops/runbooks/${row.id}/status`, `rb-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                              >
                                Approve
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf={MANAGE_DR}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New runbook</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Runbook code" value={runbookForm.runbookCode} onChange={(e) => setRunbookForm({ ...runbookForm, runbookCode: e.target.value })} />
                    <Input label="Runbook title" value={runbookForm.title} onChange={(e) => setRunbookForm({ ...runbookForm, title: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Textarea
                      aria-label="Runbook steps"
                      rows={3}
                      value={runbookForm.steps}
                      onChange={(e) => setRunbookForm({ ...runbookForm, steps: e.target.value })}
                    />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'runbook' || !runbookForm.runbookCode.trim() || !runbookForm.title.trim()}
                      onClick={async () => {
                        const ok = await act('/resilience-ops/runbooks', 'runbook', {
                          runbookCode: runbookForm.runbookCode,
                          title: runbookForm.title,
                          steps: runbookForm.steps || null,
                        });
                        if (ok) {
                          setRunbookForm(emptyRunbook);
                          setNotice('Runbook created.');
                        }
                      }}
                    >
                      Create runbook
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="components">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Component</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Updated at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {components.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No status page components recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {components.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.componentName}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.updatedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf={WRITE}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              <Button
                                size="sm"
                                disabled={busy === `sc-${row.id}`}
                                onClick={() => void act(`/resilience-ops/status-components/${row.id}/status`, `sc-${row.id}`, { status: 'OPERATIONAL' }, 'PATCH')}
                              >
                                Operational
                              </Button>
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `sc-${row.id}`}
                                onClick={() => void act(`/resilience-ops/status-components/${row.id}/status`, `sc-${row.id}`, { status: 'DEGRADED' }, 'PATCH')}
                              >
                                Degraded
                              </Button>
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `sc-${row.id}`}
                                onClick={() => void act(`/resilience-ops/status-components/${row.id}/status`, `sc-${row.id}`, { status: 'OUTAGE' }, 'PATCH')}
                              >
                                Outage
                              </Button>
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
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New status component</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Status component name" value={componentForm.componentName} onChange={(e) => setComponentForm({ ...componentForm, componentName: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'component' || !componentForm.componentName.trim()}
                      onClick={async () => {
                        const ok = await act('/resilience-ops/status-components', 'component', {
                          componentName: componentForm.componentName,
                        });
                        if (ok) {
                          setComponentForm(emptyComponent);
                          setNotice('Status component created.');
                        }
                      }}
                    >
                      Create status component
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="breach">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Drill date</TableHead>
                      <TableHead>Authority</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Evidence</TableHead>
                      <TableHead>Executed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {breachDrills.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No breach drills recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {breachDrills.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.drillDate}</TableCell>
                        <TableCell>{row.authority ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.evidenceRef ?? '-'}</TableCell>
                        <TableCell>{row.executedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf={WRITE}>
                            {row.status === 'PLANNED' ? (
                              <Button
                                size="sm"
                                disabled={busy === `bd-${row.id}`}
                                onClick={() => void act(`/resilience-ops/breach-drills/${row.id}/status`, `bd-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                              >
                                Completed
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf={WRITE}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Plan breach drill</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Breach drill date" type="date" value={breachDrillForm.drillDate} onChange={(e) => setBreachDrillForm({ ...breachDrillForm, drillDate: e.target.value })} />
                    <Input label="Breach drill authority" value={breachDrillForm.authority} onChange={(e) => setBreachDrillForm({ ...breachDrillForm, authority: e.target.value })} />
                    <Input label="Breach drill evidence ref" value={breachDrillForm.evidenceRef} onChange={(e) => setBreachDrillForm({ ...breachDrillForm, evidenceRef: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'breach' || !breachDrillForm.drillDate}
                      onClick={async () => {
                        const ok = await act('/resilience-ops/breach-drills', 'breach', {
                          drillDate: breachDrillForm.drillDate,
                          authority: breachDrillForm.authority || null,
                          evidenceRef: breachDrillForm.evidenceRef || null,
                        });
                        if (ok) {
                          setBreachDrillForm(emptyBreachDrill);
                          setNotice('Breach drill planned.');
                        }
                      }}
                    >
                      Plan breach drill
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
