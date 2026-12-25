'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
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

const TABS = ['Insights', 'Run agents', 'Runs', 'Audit'] as const;
type Tab = (typeof TABS)[number];

const AGENT_CODES = ['DENIAL_RISK', 'NO_SHOW', 'BED_FORECAST', 'OT_UTILISATION', 'INVENTORY', 'COLLECTION', 'CODING'];
const INSIGHT_TYPES = [
  'DENIAL_RISK',
  'NO_SHOW_RISK',
  'BED_FORECAST',
  'OT_UTILISATION',
  'INVENTORY_REORDER',
  'COLLECTION_FORECAST',
  'CODING_SUGGESTION',
];
const INSIGHT_STATUSES = ['OPEN', 'ACKNOWLEDGED', 'ACTED', 'DISMISSED'];

interface Insight {
  id: string;
  hospitalId: string;
  insightType: string;
  entityType: string;
  entityId?: string | null;
  riskScore: number;
  confidence?: number | null;
  recommendation: string;
  factors?: Record<string, unknown> | null;
  status: string;
  modelName?: string | null;
  generatedAt?: string | null;
  reviewedBy?: string | null;
  reviewedAt?: string | null;
  notes?: string | null;
}

interface AgentRun {
  id: string;
  hospitalId: string;
  agentCode: string;
  triggerType: string;
  status: string;
  startedAt?: string | null;
  completedAt?: string | null;
  insightsCreated: number;
  notes?: string | null;
}

interface AgentAudit {
  id: string;
  hospitalId: string;
  runId?: string | null;
  insightId?: string | null;
  action: string;
  actorId?: string | null;
  details?: Record<string, unknown> | null;
  occurredAt?: string | null;
}

interface Summary {
  openInsights: number;
  openInsightsByType: Record<string, number>;
  highRiskCount: number;
  runsCompleted: number;
  actedCount: number;
  totalInsights: number;
  totalRuns: number;
}

function statusVariant(status: string): BadgeVariant {
  if (['ACTED', 'COMPLETED'].includes(status)) return 'success';
  if (['ACKNOWLEDGED', 'RUNNING'].includes(status)) return 'warning';
  if (['DISMISSED', 'FAILED'].includes(status)) return 'critical';
  return 'neutral';
}

function riskVariant(score: number): BadgeVariant {
  if (score >= 70) return 'critical';
  if (score >= 40) return 'warning';
  return 'success';
}

function label(value: string | null | undefined): string {
  if (!value) return '-';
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

export function AiOpsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<Tab>('Insights');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [insights, setInsights] = useState<Insight[]>([]);
  const [runs, setRuns] = useState<AgentRun[]>([]);
  const [audits, setAudits] = useState<AgentAudit[]>([]);
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [sum, ins, rn, au] = await Promise.all([
        apiFetch<Summary>('/ai-ops/summary').catch(() => null),
        apiFetch<Insight[]>('/ai-ops/insights').catch(() => [] as Insight[]),
        apiFetch<AgentRun[]>('/ai-ops/runs').catch(() => [] as AgentRun[]),
        apiFetch<AgentAudit[]>('/ai-ops/audit').catch(() => [] as AgentAudit[]),
      ]);
      setSummary(sum);
      setInsights(Array.isArray(ins) ? ins : []);
      setRuns(Array.isArray(rn) ? rn : []);
      setAudits(Array.isArray(au) ? au : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load AI operations agents');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['aiops'], load);

  // --- run agent ------------------------------------------------------------
  const [agentCode, setAgentCode] = useState('DENIAL_RISK');
  const [inputJson, setInputJson] = useState('{}');

  async function runAgent() {
    let parsed: unknown;
    try {
      parsed = inputJson.trim() ? JSON.parse(inputJson) : {};
    } catch {
      setError('Input must be valid JSON.');
      return;
    }
    setBusy('run');
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/ai-ops/agents/run', {
        method: 'POST',
        body: JSON.stringify({ agentCode, input: parsed }),
      });
      setNotice('Agent run completed');
      setTab('Insights');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to run agent');
    } finally {
      setBusy(null);
    }
  }

  // --- insight actions ------------------------------------------------------
  async function updateStatus(insight: Insight, status: string) {
    setBusy(`status:${insight.id}:${status}`);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`/ai-ops/insights/${insight.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setNotice(`Insight ${label(status).toLowerCase()}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update insight');
    } finally {
      setBusy(null);
    }
  }

  // --- filters --------------------------------------------------------------
  const [insightTypeFilter, setInsightTypeFilter] = useState('ALL');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const filteredInsights = insights.filter(
    (insight) =>
      (insightTypeFilter === 'ALL' || insight.insightType === insightTypeFilter) &&
      (statusFilter === 'ALL' || insight.status === statusFilter),
  );

  return (
    <div>
      <PageHeader
        title={t('AI Operations & Revenue Agents')}
        description={t('Deterministic rule-based denial, no-show, capacity, inventory, collection and coding insights.')}
      />
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack direction="row" gap={10} wrap style={{ marginBottom: 14 }}>
        <SummaryCard cardLabel={t('Open insights')} value={summary?.openInsights ?? 0} />
        <SummaryCard cardLabel={t('High risk')} value={summary?.highRiskCount ?? 0} />
        <SummaryCard cardLabel={t('Runs completed')} value={summary?.runsCompleted ?? 0} />
        <SummaryCard cardLabel={t('Acted')} value={summary?.actedCount ?? 0} />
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

      {tab === 'Insights' ? (
        <Stack gap={12}>
          <Stack direction="row" gap={8} wrap>
            <div style={{ width: 220 }}>
              <Select label={t('Insight type')} value={insightTypeFilter} onChange={(e) => setInsightTypeFilter(e.target.value)}>
                <option value="ALL">{t('All types')}</option>
                {INSIGHT_TYPES.map((type) => (
                  <option key={type} value={type}>
                    {label(type)}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 200 }}>
              <Select label={t('Insight status')} value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
                <option value="ALL">{t('All statuses')}</option>
                {INSIGHT_STATUSES.map((status) => (
                  <option key={status} value={status}>
                    {label(status)}
                  </option>
                ))}
              </Select>
            </div>
          </Stack>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Type')}</TableHead>
                  <TableHead>{t('Entity')}</TableHead>
                  <TableHead>{t('Risk')}</TableHead>
                  <TableHead>{t('Confidence')}</TableHead>
                  <TableHead>{t('Recommendation')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Generated')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {filteredInsights.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No insights generated yet.')}</TableCell>
                  </TableRow>
                ) : (
                  filteredInsights.map((insight) => (
                    <TableRow key={insight.id}>
                      <TableCell>{label(insight.insightType)}</TableCell>
                      <TableCell>
                        {label(insight.entityType)}
                        {insight.entityId ? ` - ${insight.entityId}` : ''}
                      </TableCell>
                      <TableCell>
                        <Badge variant={riskVariant(insight.riskScore)}>{Math.round(insight.riskScore)}</Badge>
                      </TableCell>
                      <TableCell>{insight.confidence ?? '-'}</TableCell>
                      <TableCell>{insight.recommendation}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(insight.status)}>{label(insight.status)}</Badge>
                      </TableCell>
                      <TableCell>{formatIndianDateTime(insight.generatedAt)}</TableCell>
                      <TableCell>
                        <Stack direction="row" gap={6} wrap>
                          {insight.status === 'OPEN' || insight.status === 'ACKNOWLEDGED' ? (
                            <Can anyOf="aiops:write:insight">
                              {insight.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  loading={busy === `status:${insight.id}:ACKNOWLEDGED`}
                                  onClick={() => void updateStatus(insight, 'ACKNOWLEDGED')}
                                >
                                  {t('Acknowledge')}
                                </Button>
                              ) : null}
                              <Button
                                size="sm"
                                loading={busy === `status:${insight.id}:ACTED`}
                                onClick={() => void updateStatus(insight, 'ACTED')}
                              >
                                {t('Act')}
                              </Button>
                              <Button
                                size="sm"
                                variant="outline"
                                loading={busy === `status:${insight.id}:DISMISSED`}
                                onClick={() => void updateStatus(insight, 'DISMISSED')}
                              >
                                {t('Dismiss')}
                              </Button>
                            </Can>
                          ) : null}
                        </Stack>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Run agents' ? (
        <ContentPanel>
          <Can anyOf="aiops:run:agent">
            <Stack gap={12}>
              <Select label={t('Agent code')} value={agentCode} onChange={(e) => setAgentCode(e.target.value)}>
                {AGENT_CODES.map((code) => (
                  <option key={code} value={code}>
                    {label(code)}
                  </option>
                ))}
              </Select>
              <Textarea
                label={t('Input JSON')}
                rows={8}
                value={inputJson}
                onChange={(e) => setInputJson(e.target.value)}
                hint={t('Optional deterministic seed metrics, e.g. claimAmount, denialHistory, bedOccupancy, orStockQty, revenue, outstanding. Leave empty for defaults.')}
              />
              <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                <Button loading={busy === 'run'} onClick={() => void runAgent()}>
                  {t('Run agent')}
                </Button>
              </div>
            </Stack>
          </Can>
        </ContentPanel>
      ) : null}

      {tab === 'Runs' ? (
        <ContentPanel>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Agent')}</TableHead>
                <TableHead>{t('Trigger')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>{t('Insights created')}</TableHead>
                <TableHead>{t('Started')}</TableHead>
                <TableHead>{t('Completed')}</TableHead>
                <TableHead>{t('Notes')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {runs.length === 0 ? (
                <TableRow>
                  <TableCell>{t('No agent runs yet.')}</TableCell>
                </TableRow>
              ) : (
                runs.map((run) => (
                  <TableRow key={run.id}>
                    <TableCell>{label(run.agentCode)}</TableCell>
                    <TableCell>{label(run.triggerType)}</TableCell>
                    <TableCell>
                      <Badge variant={statusVariant(run.status)}>{label(run.status)}</Badge>
                    </TableCell>
                    <TableCell>{run.insightsCreated}</TableCell>
                    <TableCell>{formatIndianDateTime(run.startedAt)}</TableCell>
                    <TableCell>{formatIndianDateTime(run.completedAt)}</TableCell>
                    <TableCell>{run.notes ?? '-'}</TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </ContentPanel>
      ) : null}

      {tab === 'Audit' ? (
        <ContentPanel>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Occurred')}</TableHead>
                <TableHead>{t('Action')}</TableHead>
                <TableHead>{t('Run')}</TableHead>
                <TableHead>{t('Insight')}</TableHead>
                <TableHead>{t('Actor')}</TableHead>
                <TableHead>{t('Details')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {audits.length === 0 ? (
                <TableRow>
                  <TableCell>{t('No audit events recorded.')}</TableCell>
                </TableRow>
              ) : (
                audits.map((event) => (
                  <TableRow key={event.id}>
                    <TableCell>{formatIndianDateTime(event.occurredAt)}</TableCell>
                    <TableCell>
                      <Badge variant="information">{label(event.action)}</Badge>
                    </TableCell>
                    <TableCell>{event.runId ?? '-'}</TableCell>
                    <TableCell>{event.insightId ?? '-'}</TableCell>
                    <TableCell>{event.actorId ?? '-'}</TableCell>
                    <TableCell>{event.details ? JSON.stringify(event.details) : '-'}</TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </ContentPanel>
      ) : null}
    </div>
  );
}
