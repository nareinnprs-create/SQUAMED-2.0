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

const DQ_SEVERITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
const DQ_RUN_STATUSES = ['PASS', 'WARN', 'FAIL'];

interface Lineage {
  id: string;
  sourceEntity: string;
  targetEntity: string;
  transformRule: string | null;
  status: string;
}

interface DqRule {
  id: string;
  ruleCode: string;
  dataset: string;
  ruleSql: string | null;
  severity: string;
  active: boolean;
}

interface DqRun {
  id: string;
  ruleId: string | null;
  dataset: string;
  passedRows: number;
  failedRows: number;
  status: string;
  ranAt: string | null;
}

interface PopulationMetric {
  id: string;
  metricCode: string;
  district: string | null;
  period: string;
  value: number;
  unit: string | null;
  status: string;
}

interface ResearchExtract {
  id: string;
  studyCode: string;
  title: string;
  consentRequired: boolean;
  deidentified: boolean;
  status: string;
  approvedBy: string | null;
  approvedAt: string | null;
}

interface RegistryExport {
  id: string;
  registryCode: string;
  period: string;
  rowCount: number;
  status: string;
  exportedAt: string | null;
}

interface EmpiCandidate {
  id: string;
  leftPatientId: string | null;
  rightPatientId: string | null;
  matchScore: number;
  status: string;
  reviewedBy: string | null;
  reviewedAt: string | null;
}

interface TenantCheck {
  id: string;
  checkName: string;
  result: string;
  details: string | null;
  checkedAt: string | null;
}

interface Summary {
  activeLineage: number;
  activeDqRules: number;
  failedDqRuns: number;
  publishedMetrics: number;
  pendingResearch: number;
  draftRegistryExports: number;
  pendingEmpiCandidates: number;
  failedTenantChecks: number;
}

const emptyLineageForm = { sourceEntity: '', targetEntity: '', transformRule: '' };
const emptyRuleForm = { ruleCode: '', dataset: '', ruleSql: '', severity: 'MEDIUM' };
const emptyRunForm = { dataset: '', passedRows: '0', failedRows: '0', status: 'PASS' };
const emptyMetricForm = { metricCode: '', district: '', period: '', value: '', unit: '' };
const emptyResearchForm = { studyCode: '', title: '', consentRequired: true, deidentified: true };
const emptyRegistryForm = { registryCode: '', period: '', rowCount: '0' };
const emptyEmpiForm = { leftPatientId: '', rightPatientId: '', matchScore: '' };
const emptyCheckForm = { checkName: '', result: 'PASS', details: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'PASS', 'PUBLISHED', 'APPROVED', 'COMPLETED', 'ACCEPTED', 'MATCHED'].includes(upper)) return 'success';
  if (['FAIL', 'FAILED', 'REJECTED', 'DEPRECATED'].includes(upper)) return 'critical';
  if (['PENDING', 'REQUESTED', 'DRAFT', 'WARN', 'SUBMITTED'].includes(upper)) return 'warning';
  return 'neutral';
}

export function DataPlusWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('lineage');
  const [lineage, setLineage] = useState<Lineage[]>([]);
  const [rules, setRules] = useState<DqRule[]>([]);
  const [runs, setRuns] = useState<DqRun[]>([]);
  const [metrics, setMetrics] = useState<PopulationMetric[]>([]);
  const [research, setResearch] = useState<ResearchExtract[]>([]);
  const [registry, setRegistry] = useState<RegistryExport[]>([]);
  const [empi, setEmpi] = useState<EmpiCandidate[]>([]);
  const [checks, setChecks] = useState<TenantCheck[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [lineageForm, setLineageForm] = useState(emptyLineageForm);
  const [ruleForm, setRuleForm] = useState(emptyRuleForm);
  const [runForm, setRunForm] = useState(emptyRunForm);
  const [metricForm, setMetricForm] = useState(emptyMetricForm);
  const [researchForm, setResearchForm] = useState(emptyResearchForm);
  const [registryForm, setRegistryForm] = useState(emptyRegistryForm);
  const [empiForm, setEmpiForm] = useState(emptyEmpiForm);
  const [checkForm, setCheckForm] = useState(emptyCheckForm);

  const load = useCallback(async () => {
    try {
      const [ln, ru, rn, me, re, rg, em, tc, sum] = await Promise.all([
        apiFetch<Lineage[]>('/data-plus/lineage').catch(() => [] as Lineage[]),
        apiFetch<DqRule[]>('/data-plus/dq-rules').catch(() => [] as DqRule[]),
        apiFetch<DqRun[]>('/data-plus/dq-runs').catch(() => [] as DqRun[]),
        apiFetch<PopulationMetric[]>('/data-plus/population-metrics').catch(() => [] as PopulationMetric[]),
        apiFetch<ResearchExtract[]>('/data-plus/research-extracts').catch(() => [] as ResearchExtract[]),
        apiFetch<RegistryExport[]>('/data-plus/registry-exports').catch(() => [] as RegistryExport[]),
        apiFetch<EmpiCandidate[]>('/data-plus/empi-candidates').catch(() => [] as EmpiCandidate[]),
        apiFetch<TenantCheck[]>('/data-plus/tenant-checks').catch(() => [] as TenantCheck[]),
        apiFetch<Summary>('/data-plus/summary').catch(() => null),
      ]);
      setLineage(Array.isArray(ln) ? ln : []);
      setRules(Array.isArray(ru) ? ru : []);
      setRuns(Array.isArray(rn) ? rn : []);
      setMetrics(Array.isArray(me) ? me : []);
      setResearch(Array.isArray(re) ? re : []);
      setRegistry(Array.isArray(rg) ? rg : []);
      setEmpi(Array.isArray(em) ? em : []);
      setChecks(Array.isArray(tc) ? tc : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load data platform workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['dataplus'], load);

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

  async function createLineage() {
    const ok = await act('/data-plus/lineage', 'lineage', {
      sourceEntity: lineageForm.sourceEntity,
      targetEntity: lineageForm.targetEntity,
      transformRule: lineageForm.transformRule || null,
    });
    if (ok) {
      setLineageForm(emptyLineageForm);
      setNotice('Lineage edge saved.');
    }
  }

  async function createRule() {
    const ok = await act('/data-plus/dq-rules', 'rule', {
      ruleCode: ruleForm.ruleCode,
      dataset: ruleForm.dataset,
      ruleSql: ruleForm.ruleSql || null,
      severity: ruleForm.severity,
    });
    if (ok) {
      setRuleForm(emptyRuleForm);
      setNotice('DQ rule created.');
    }
  }

  async function createRun() {
    const ok = await act('/data-plus/dq-runs', 'run', {
      dataset: runForm.dataset,
      passedRows: Number(runForm.passedRows || 0),
      failedRows: Number(runForm.failedRows || 0),
      status: runForm.status,
    });
    if (ok) {
      setRunForm(emptyRunForm);
      setNotice('DQ run recorded.');
    }
  }

  async function createMetric() {
    const ok = await act('/data-plus/population-metrics', 'metric', {
      metricCode: metricForm.metricCode,
      district: metricForm.district || null,
      period: metricForm.period,
      value: Number(metricForm.value),
      unit: metricForm.unit || null,
    });
    if (ok) {
      setMetricForm(emptyMetricForm);
      setNotice('Population metric created.');
    }
  }

  async function createResearch() {
    const ok = await act('/data-plus/research-extracts', 'research', {
      studyCode: researchForm.studyCode,
      title: researchForm.title,
      consentRequired: researchForm.consentRequired,
      deidentified: researchForm.deidentified,
    });
    if (ok) {
      setResearchForm(emptyResearchForm);
      setNotice('Research extract requested.');
    }
  }

  async function createRegistry() {
    const ok = await act('/data-plus/registry-exports', 'registry', {
      registryCode: registryForm.registryCode,
      period: registryForm.period,
      rowCount: Number(registryForm.rowCount || 0),
    });
    if (ok) {
      setRegistryForm(emptyRegistryForm);
      setNotice('Registry export created.');
    }
  }

  async function createEmpi() {
    const ok = await act('/data-plus/empi-candidates', 'empi', {
      leftPatientId: empiForm.leftPatientId || null,
      rightPatientId: empiForm.rightPatientId || null,
      matchScore: Number(empiForm.matchScore),
    });
    if (ok) {
      setEmpiForm(emptyEmpiForm);
      setNotice('EMPI candidate recorded.');
    }
  }

  async function createCheck() {
    const ok = await act('/data-plus/tenant-checks', 'check', {
      checkName: checkForm.checkName,
      result: checkForm.result,
      details: checkForm.details || null,
    });
    if (ok) {
      setCheckForm(emptyCheckForm);
      setNotice('Tenant check recorded.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active lineage', value: String(summary.activeLineage ?? 0) },
        { label: 'Active DQ rules', value: String(summary.activeDqRules ?? 0) },
        { label: 'Failed DQ runs', value: String(summary.failedDqRuns ?? 0) },
        { label: 'Published metrics', value: String(summary.publishedMetrics ?? 0) },
        { label: 'Pending research', value: String(summary.pendingResearch ?? 0) },
        { label: 'Draft registry exports', value: String(summary.draftRegistryExports ?? 0) },
        { label: 'Pending EMPI candidates', value: String(summary.pendingEmpiCandidates ?? 0) },
        { label: 'Failed tenant checks', value: String(summary.failedTenantChecks ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Data Platform Plus')}
        description="Lineage, data quality, population health metrics, research extracts, registry exports, EMPI review and tenant isolation checks."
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
            <TabsTrigger value="lineage">Lineage</TabsTrigger>
            <TabsTrigger value="dq-rules">DQ rules</TabsTrigger>
            <TabsTrigger value="dq-runs">DQ runs</TabsTrigger>
            <TabsTrigger value="population">Population health</TabsTrigger>
            <TabsTrigger value="research">Research</TabsTrigger>
            <TabsTrigger value="registry">Registry exports</TabsTrigger>
            <TabsTrigger value="empi">EMPI</TabsTrigger>
            <TabsTrigger value="tenant">Tenant checks</TabsTrigger>
          </TabsList>

          <TabsContent value="lineage">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Source entity</TableHead>
                      <TableHead>Target entity</TableHead>
                      <TableHead>Transform rule</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {lineage.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No lineage edges recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {lineage.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.sourceEntity}</TableCell>
                        <TableCell>{row.targetEntity}</TableCell>
                        <TableCell>{row.transformRule ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="dataplus:write:data">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add lineage edge</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Source entity" value={lineageForm.sourceEntity} onChange={(e) => setLineageForm({ ...lineageForm, sourceEntity: e.target.value })} />
                      <Input label="Target entity" value={lineageForm.targetEntity} onChange={(e) => setLineageForm({ ...lineageForm, targetEntity: e.target.value })} />
                    </div>
                    <Textarea label="Transform rule" value={lineageForm.transformRule} onChange={(e) => setLineageForm({ ...lineageForm, transformRule: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'lineage' || !lineageForm.sourceEntity.trim() || !lineageForm.targetEntity.trim()}
                        onClick={() => void createLineage()}
                      >
                        Create lineage edge
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="dq-rules">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Rule code</TableHead>
                      <TableHead>Dataset</TableHead>
                      <TableHead>Severity</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {rules.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No DQ rules defined.</TableCell>
                      </TableRow>
                    ) : null}
                    {rules.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.ruleCode}</TableCell>
                        <TableCell>{row.dataset}</TableCell>
                        <TableCell>{row.severity}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.active ? 'ACTIVE' : 'INACTIVE')}>{row.active ? 'ACTIVE' : 'INACTIVE'}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="dataplus:write:data">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `rule-${row.id}`}
                              onClick={() =>
                                void act(`/data-plus/dq-rules/${row.id}/status`, `rule-${row.id}`, { status: row.active ? 'INACTIVE' : 'ACTIVE' }, 'PATCH')
                              }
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

              <Can anyOf="dataplus:write:data">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New DQ rule</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Rule code" value={ruleForm.ruleCode} onChange={(e) => setRuleForm({ ...ruleForm, ruleCode: e.target.value })} />
                      <Input label="Dataset" value={ruleForm.dataset} onChange={(e) => setRuleForm({ ...ruleForm, dataset: e.target.value })} />
                      <Select label="Severity" value={ruleForm.severity} onChange={(e) => setRuleForm({ ...ruleForm, severity: e.target.value })}>
                        {DQ_SEVERITIES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Textarea label="Rule SQL" value={ruleForm.ruleSql} onChange={(e) => setRuleForm({ ...ruleForm, ruleSql: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'rule' || !ruleForm.ruleCode.trim() || !ruleForm.dataset.trim()} onClick={() => void createRule()}>
                        Create DQ rule
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="dq-runs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Dataset</TableHead>
                      <TableHead>Passed</TableHead>
                      <TableHead>Failed</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Ran at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {runs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No DQ runs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {runs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.dataset}</TableCell>
                        <TableCell>{row.passedRows}</TableCell>
                        <TableCell>{row.failedRows}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.ranAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="dataplus:write:data">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record DQ run</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Run dataset" value={runForm.dataset} onChange={(e) => setRunForm({ ...runForm, dataset: e.target.value })} />
                      <Input label="Passed rows" type="number" value={runForm.passedRows} onChange={(e) => setRunForm({ ...runForm, passedRows: e.target.value })} />
                      <Input label="Failed rows" type="number" value={runForm.failedRows} onChange={(e) => setRunForm({ ...runForm, failedRows: e.target.value })} />
                      <Select label="Run status" value={runForm.status} onChange={(e) => setRunForm({ ...runForm, status: e.target.value })}>
                        {DQ_RUN_STATUSES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button disabled={busy === 'run' || !runForm.dataset.trim()} onClick={() => void createRun()}>
                        Create DQ run
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="population">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Metric code</TableHead>
                      <TableHead>District</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Value</TableHead>
                      <TableHead>Unit</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {metrics.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No population metrics recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {metrics.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.metricCode}</TableCell>
                        <TableCell>{row.district ?? '-'}</TableCell>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.value}</TableCell>
                        <TableCell>{row.unit ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="dataplus:write:data">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `metric-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/data-plus/population-metrics/${row.id}/status`,
                                  `metric-${row.id}`,
                                  { status: row.status === 'PUBLISHED' ? 'DRAFT' : 'PUBLISHED' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'PUBLISHED' ? 'Unpublish' : 'Publish'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="dataplus:write:data">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New population metric</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Metric code" value={metricForm.metricCode} onChange={(e) => setMetricForm({ ...metricForm, metricCode: e.target.value })} />
                      <Input label="District" value={metricForm.district} onChange={(e) => setMetricForm({ ...metricForm, district: e.target.value })} />
                      <Input label="Period" value={metricForm.period} onChange={(e) => setMetricForm({ ...metricForm, period: e.target.value })} />
                      <Input label="Value" type="number" value={metricForm.value} onChange={(e) => setMetricForm({ ...metricForm, value: e.target.value })} />
                      <Input label="Unit" value={metricForm.unit} onChange={(e) => setMetricForm({ ...metricForm, unit: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'metric' || !metricForm.metricCode.trim() || !metricForm.period.trim() || metricForm.value === ''}
                        onClick={() => void createMetric()}
                      >
                        Create population metric
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="research">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Study code</TableHead>
                      <TableHead>Title</TableHead>
                      <TableHead>Consent</TableHead>
                      <TableHead>Deidentified</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {research.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No research extracts requested.</TableCell>
                      </TableRow>
                    ) : null}
                    {research.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.studyCode}</TableCell>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.consentRequired ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{row.deidentified ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="dataplus:manage:research">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REQUESTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `research-${row.id}`}
                                    onClick={() =>
                                      void act(`/data-plus/research-extracts/${row.id}/status`, `research-${row.id}`, { status: 'APPROVED' }, 'PATCH')
                                    }
                                  >
                                    Approve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `research-${row.id}`}
                                    onClick={() =>
                                      void act(`/data-plus/research-extracts/${row.id}/status`, `research-${row.id}`, { status: 'REJECTED' }, 'PATCH')
                                    }
                                  >
                                    Reject
                                  </Button>
                                </>
                              ) : null}
                              {row.status === 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `research-${row.id}`}
                                  onClick={() =>
                                    void act(`/data-plus/research-extracts/${row.id}/status`, `research-${row.id}`, { status: 'COMPLETED' }, 'PATCH')
                                  }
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

              <Can anyOf="dataplus:write:data">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Request research extract</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Study code" value={researchForm.studyCode} onChange={(e) => setResearchForm({ ...researchForm, studyCode: e.target.value })} />
                      <Input label="Study title" value={researchForm.title} onChange={(e) => setResearchForm({ ...researchForm, title: e.target.value })} />
                    </div>
                    <div style={{ display: 'flex', gap: 16, flexWrap: 'wrap' }}>
                      <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                        <input
                          type="checkbox"
                          checked={researchForm.consentRequired}
                          onChange={(e) => setResearchForm({ ...researchForm, consentRequired: e.target.checked })}
                        />
                        Consent required
                      </label>
                      <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                        <input
                          type="checkbox"
                          checked={researchForm.deidentified}
                          onChange={(e) => setResearchForm({ ...researchForm, deidentified: e.target.checked })}
                        />
                        Deidentified
                      </label>
                    </div>
                    <div>
                      <Button disabled={busy === 'research' || !researchForm.studyCode.trim() || !researchForm.title.trim()} onClick={() => void createResearch()}>
                        Create research request
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="registry">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Registry code</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Rows</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Exported at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {registry.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No registry exports created.</TableCell>
                      </TableRow>
                    ) : null}
                    {registry.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.registryCode}</TableCell>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.rowCount}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.exportedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="dataplus:write:data">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `registry-${row.id}`}
                                  onClick={() =>
                                    void act(`/data-plus/registry-exports/${row.id}/status`, `registry-${row.id}`, { status: 'SUBMITTED' }, 'PATCH')
                                  }
                                >
                                  Submit
                                </Button>
                              ) : null}
                              {row.status === 'SUBMITTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `registry-${row.id}`}
                                  onClick={() =>
                                    void act(`/data-plus/registry-exports/${row.id}/status`, `registry-${row.id}`, { status: 'ACCEPTED' }, 'PATCH')
                                  }
                                >
                                  Mark accepted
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

              <Can anyOf="dataplus:write:data">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New registry export</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Registry code" value={registryForm.registryCode} onChange={(e) => setRegistryForm({ ...registryForm, registryCode: e.target.value })} />
                      <Input label="Registry period" value={registryForm.period} onChange={(e) => setRegistryForm({ ...registryForm, period: e.target.value })} />
                      <Input label="Row count" type="number" value={registryForm.rowCount} onChange={(e) => setRegistryForm({ ...registryForm, rowCount: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'registry' || !registryForm.registryCode.trim() || !registryForm.period.trim()} onClick={() => void createRegistry()}>
                        Create registry export
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="empi">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Left patient</TableHead>
                      <TableHead>Right patient</TableHead>
                      <TableHead>Match score</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {empi.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No EMPI candidates pending review.</TableCell>
                      </TableRow>
                    ) : null}
                    {empi.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.leftPatientId ? row.leftPatientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.rightPatientId ? row.rightPatientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.matchScore}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="dataplus:write:data">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `empi-${row.id}`}
                                    onClick={() => void act(`/data-plus/empi-candidates/${row.id}/status`, `empi-${row.id}`, { status: 'MATCHED' }, 'PATCH')}
                                  >
                                    Match
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `empi-${row.id}`}
                                    onClick={() => void act(`/data-plus/empi-candidates/${row.id}/status`, `empi-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                  >
                                    Reject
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

              <Can anyOf="dataplus:write:data">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New EMPI candidate</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Left patient ID" value={empiForm.leftPatientId} onChange={(e) => setEmpiForm({ ...empiForm, leftPatientId: e.target.value })} />
                      <Input label="Right patient ID" value={empiForm.rightPatientId} onChange={(e) => setEmpiForm({ ...empiForm, rightPatientId: e.target.value })} />
                      <Input label="Match score" type="number" value={empiForm.matchScore} onChange={(e) => setEmpiForm({ ...empiForm, matchScore: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'empi' || empiForm.matchScore === '' || (!empiForm.leftPatientId.trim() && !empiForm.rightPatientId.trim())}
                        onClick={() => void createEmpi()}
                      >
                        Create EMPI candidate
                      </Button>
                    </div>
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
                      <TableHead>Check name</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Details</TableHead>
                      <TableHead>Checked at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {checks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No tenant isolation checks recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {checks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.checkName}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.result)}>{row.result}</Badge>
                        </TableCell>
                        <TableCell>{row.details ?? '-'}</TableCell>
                        <TableCell>{row.checkedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="dataplus:write:data">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record tenant check</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Check name" value={checkForm.checkName} onChange={(e) => setCheckForm({ ...checkForm, checkName: e.target.value })} />
                      <Select label="Check result" value={checkForm.result} onChange={(e) => setCheckForm({ ...checkForm, result: e.target.value })}>
                        <option value="PASS">PASS</option>
                        <option value="FAIL">FAIL</option>
                      </Select>
                    </div>
                    <Textarea label="Check details" value={checkForm.details} onChange={(e) => setCheckForm({ ...checkForm, details: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'check' || !checkForm.checkName.trim()} onClick={() => void createCheck()}>
                        Create tenant check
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
