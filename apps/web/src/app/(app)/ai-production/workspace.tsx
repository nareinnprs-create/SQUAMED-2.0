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

type Row = Record<string, unknown>;

interface Field {
  name: string;
  label: string;
  type?: 'number' | 'select';
  options?: string[];
  defaultValue?: string;
}

interface Column {
  label: string;
  key: string;
}

interface StatusAction {
  label: string;
  status: string;
  when: string[];
}

interface TabConfig {
  id: string;
  label: string;
  endpoint: string;
  columns: Column[];
  fields: Field[];
  required: string[];
  statusActions: StatusAction[];
  statusPermission?: string;
}

const WRITE = 'aiprod:write:ai';
const APPROVE = 'aiprod:approve:model';

const TABS: TabConfig[] = [
  {
    id: 'asr',
    label: 'ASR',
    endpoint: '/asr-sessions',
    columns: [
      { label: 'Patient', key: 'patientId' },
      { label: 'Language', key: 'languageCode' },
      { label: 'Audio ref', key: 'audioRef' },
      { label: 'Started at', key: 'startedAt' },
      { label: 'Completed at', key: 'completedAt' },
    ],
    fields: [
      { name: 'patientId', label: 'ASR patient ID' },
      { name: 'languageCode', label: 'ASR language', defaultValue: 'en' },
      { name: 'audioRef', label: 'Audio reference' },
    ],
    required: [],
    statusActions: [
      { label: 'Mark transcribed', status: 'TRANSCRIBED', when: ['QUEUED', 'FAILED'] },
      { label: 'Mark failed', status: 'FAILED', when: ['QUEUED', 'TRANSCRIBED'] },
    ],
  },
  {
    id: 'transcripts',
    label: 'Transcripts',
    endpoint: '/transcript-segments',
    columns: [
      { label: 'ASR session', key: 'asrSessionId' },
      { label: 'Speaker', key: 'speaker' },
      { label: 'Segment text', key: 'segmentText' },
      { label: 'Start ms', key: 'startMs' },
      { label: 'End ms', key: 'endMs' },
    ],
    fields: [
      { name: 'asrSessionId', label: 'Transcript ASR session ID' },
      { name: 'speaker', label: 'Speaker' },
      { name: 'segmentText', label: 'Segment text' },
      { name: 'startMs', label: 'Start ms', type: 'number' },
      { name: 'endMs', label: 'End ms', type: 'number' },
    ],
    required: [],
    statusActions: [
      { label: 'Mark edited', status: 'EDITED', when: ['TRANSCRIBED'] },
      { label: 'Mark transcribed', status: 'TRANSCRIBED', when: ['EDITED'] },
    ],
  },
  {
    id: 'rag',
    label: 'RAG',
    endpoint: '/rag-queries',
    columns: [
      { label: 'Patient', key: 'patientId' },
      { label: 'Query', key: 'query' },
      { label: 'Answer', key: 'answer' },
      { label: 'Asked by', key: 'askedBy' },
      { label: 'Asked at', key: 'askedAt' },
    ],
    fields: [
      { name: 'patientId', label: 'RAG patient ID' },
      { name: 'query', label: 'RAG query' },
      { name: 'answer', label: 'RAG answer' },
      { name: 'askedBy', label: 'Asked by user ID' },
    ],
    required: ['query'],
    statusActions: [
      { label: 'Escalate', status: 'ESCALATED', when: ['ANSWERED'] },
      { label: 'Mark answered', status: 'ANSWERED', when: ['ESCALATED'] },
    ],
  },
  {
    id: 'citations',
    label: 'Citations',
    endpoint: '/rag-citations',
    columns: [
      { label: 'RAG query', key: 'ragQueryId' },
      { label: 'Source title', key: 'sourceTitle' },
      { label: 'Source ref', key: 'sourceRef' },
      { label: 'Confidence', key: 'confidence' },
    ],
    fields: [
      { name: 'ragQueryId', label: 'Citation RAG query ID' },
      { name: 'sourceTitle', label: 'Source title' },
      { name: 'sourceRef', label: 'Source reference' },
      { name: 'confidence', label: 'Confidence', type: 'number' },
    ],
    required: ['sourceTitle'],
    statusActions: [
      { label: 'Reject citation', status: 'REJECTED', when: ['CITED'] },
      { label: 'Restore citation', status: 'CITED', when: ['REJECTED'] },
    ],
  },
  {
    id: 'datasets',
    label: 'Eval datasets',
    endpoint: '/eval-datasets',
    columns: [
      { label: 'Code', key: 'datasetCode' },
      { label: 'Title', key: 'title' },
      { label: 'Cases', key: 'caseCount' },
    ],
    fields: [
      { name: 'datasetCode', label: 'Dataset code' },
      { name: 'title', label: 'Dataset title' },
      { name: 'caseCount', label: 'Case count', type: 'number' },
    ],
    required: ['datasetCode', 'title'],
    statusActions: [
      { label: 'Activate dataset', status: 'ACTIVE', when: ['DRAFT', 'RETIRED'] },
      { label: 'Retire dataset', status: 'RETIRED', when: ['DRAFT', 'ACTIVE'] },
    ],
  },
  {
    id: 'cases',
    label: 'Eval cases',
    endpoint: '/eval-cases',
    columns: [
      { label: 'Dataset', key: 'datasetId' },
      { label: 'Input', key: 'inputText' },
      { label: 'Expected output', key: 'expectedOutput' },
    ],
    fields: [
      { name: 'datasetId', label: 'Case dataset ID' },
      { name: 'inputText', label: 'Case input' },
      { name: 'expectedOutput', label: 'Case expected output' },
    ],
    required: [],
    statusActions: [
      { label: 'Deactivate case', status: 'INACTIVE', when: ['ACTIVE'] },
      { label: 'Activate case', status: 'ACTIVE', when: ['INACTIVE'] },
    ],
  },
  {
    id: 'results',
    label: 'Eval results',
    endpoint: '/eval-results',
    columns: [
      { label: 'Dataset', key: 'datasetId' },
      { label: 'Model', key: 'modelCode' },
      { label: 'Metric', key: 'metric' },
      { label: 'Score', key: 'score' },
      { label: 'Ran at', key: 'ranAt' },
    ],
    fields: [
      { name: 'datasetId', label: 'Result dataset ID' },
      { name: 'modelCode', label: 'Result model code' },
      { name: 'metric', label: 'Metric' },
      { name: 'score', label: 'Score', type: 'number' },
      { name: 'status', label: 'Result status', type: 'select', options: ['PASS', 'FAIL', 'WARN'], defaultValue: 'PASS' },
    ],
    required: ['modelCode', 'metric', 'score'],
    statusActions: [],
  },
  {
    id: 'drift',
    label: 'Drift',
    endpoint: '/drift-metrics',
    columns: [
      { label: 'Model', key: 'modelCode' },
      { label: 'Metric', key: 'metricName' },
      { label: 'Baseline', key: 'baselineValue' },
      { label: 'Current', key: 'currentValue' },
      { label: 'Measured at', key: 'measuredAt' },
    ],
    fields: [
      { name: 'modelCode', label: 'Drift model code' },
      { name: 'metricName', label: 'Drift metric name' },
      { name: 'baselineValue', label: 'Baseline value', type: 'number' },
      { name: 'currentValue', label: 'Current value', type: 'number' },
    ],
    required: ['modelCode', 'metricName', 'baselineValue', 'currentValue'],
    statusActions: [
      { label: 'Mark drift warn', status: 'WARN', when: ['OK', 'CRITICAL'] },
      { label: 'Mark drift critical', status: 'CRITICAL', when: ['OK', 'WARN'] },
      { label: 'Mark drift ok', status: 'OK', when: ['WARN', 'CRITICAL'] },
    ],
  },
  {
    id: 'shadow',
    label: 'Shadow',
    endpoint: '/shadow-runs',
    columns: [
      { label: 'Model', key: 'modelCode' },
      { label: 'Patient', key: 'patientId' },
      { label: 'Shadow output', key: 'shadowOutput' },
      { label: 'Started at', key: 'startedAt' },
      { label: 'Completed at', key: 'completedAt' },
    ],
    fields: [
      { name: 'modelCode', label: 'Shadow model code' },
      { name: 'patientId', label: 'Shadow patient ID' },
    ],
    required: ['modelCode'],
    statusActions: [
      { label: 'Complete shadow run', status: 'COMPLETED', when: ['RUNNING', 'FAILED'] },
      { label: 'Fail shadow run', status: 'FAILED', when: ['RUNNING', 'COMPLETED'] },
    ],
  },
  {
    id: 'feedback',
    label: 'Feedback',
    endpoint: '/feedback',
    columns: [
      { label: 'Model', key: 'modelCode' },
      { label: 'User', key: 'userId' },
      { label: 'Rating', key: 'rating' },
      { label: 'Comments', key: 'comments' },
    ],
    fields: [
      { name: 'modelCode', label: 'Feedback model code' },
      { name: 'userId', label: 'Feedback user ID' },
      { name: 'rating', label: 'Feedback rating', type: 'number' },
      { name: 'comments', label: 'Feedback comments' },
    ],
    required: ['modelCode', 'rating'],
    statusActions: [],
  },
  {
    id: 'prompts',
    label: 'Prompts',
    endpoint: '/prompts',
    columns: [
      { label: 'Code', key: 'promptCode' },
      { label: 'Name', key: 'name' },
      { label: 'Version', key: 'version' },
      { label: 'Template', key: 'templateText' },
    ],
    fields: [
      { name: 'promptCode', label: 'Prompt code' },
      { name: 'name', label: 'Prompt name' },
      { name: 'version', label: 'Prompt version' },
      { name: 'templateText', label: 'Prompt template text' },
    ],
    required: ['promptCode', 'name'],
    statusActions: [
      { label: 'Activate prompt', status: 'ACTIVE', when: ['DRAFT', 'RETIRED'] },
      { label: 'Retire prompt', status: 'RETIRED', when: ['DRAFT', 'ACTIVE'] },
    ],
  },
  {
    id: 'deployment',
    label: 'Deployment',
    endpoint: '/deployment-targets',
    columns: [
      { label: 'Target', key: 'targetName' },
      { label: 'Mode', key: 'deploymentMode' },
      { label: 'Endpoint', key: 'endpointUrl' },
    ],
    fields: [
      { name: 'targetName', label: 'Deployment target name' },
      {
        name: 'deploymentMode',
        label: 'Deployment mode',
        type: 'select',
        options: ['ON_PREM', 'EDGE', 'INDIAN_CLOUD', 'CLOUD'],
        defaultValue: 'ON_PREM',
      },
      { name: 'endpointUrl', label: 'Deployment endpoint URL' },
    ],
    required: ['targetName'],
    statusActions: [
      { label: 'Activate deployment', status: 'ACTIVE', when: ['DRAFT', 'INACTIVE'] },
      { label: 'Deactivate deployment', status: 'INACTIVE', when: ['DRAFT', 'ACTIVE'] },
    ],
    statusPermission: APPROVE,
  },
  {
    id: 'agents',
    label: 'Agent runs',
    endpoint: '/agent-runs',
    columns: [
      { label: 'Agent', key: 'agentCode' },
      { label: 'Task', key: 'task' },
      { label: 'Output', key: 'output' },
      { label: 'Started at', key: 'startedAt' },
      { label: 'Completed at', key: 'completedAt' },
    ],
    fields: [
      { name: 'agentCode', label: 'Agent code' },
      { name: 'task', label: 'Agent task' },
    ],
    required: ['agentCode'],
    statusActions: [
      { label: 'Start agent run', status: 'RUNNING', when: ['QUEUED'] },
      { label: 'Complete agent run', status: 'COMPLETED', when: ['RUNNING'] },
      { label: 'Fail agent run', status: 'FAILED', when: ['QUEUED', 'RUNNING'] },
    ],
  },
  {
    id: 'rollbacks',
    label: 'Rollbacks',
    endpoint: '/rollbacks',
    columns: [
      { label: 'Model', key: 'modelCode' },
      { label: 'Reason', key: 'reason' },
      { label: 'Occurred at', key: 'occurredAt' },
    ],
    fields: [
      { name: 'modelCode', label: 'Rollback model code' },
      { name: 'reason', label: 'Rollback reason' },
    ],
    required: ['modelCode'],
    statusActions: [
      { label: 'Mark reverted', status: 'REVERTED', when: ['ROLLED_BACK'] },
      { label: 'Mark rolled back', status: 'ROLLED_BACK', when: ['REVERTED'] },
    ],
    statusPermission: APPROVE,
  },
];

function initialForm(tab: TabConfig): Record<string, string> {
  return Object.fromEntries(tab.fields.map((f) => [f.name, f.defaultValue ?? '']));
}

function buildBody(tab: TabConfig, values: Record<string, string>): Record<string, unknown> {
  const body: Record<string, unknown> = {};
  for (const field of tab.fields) {
    const raw = (values[field.name] ?? '').trim();
    if (!raw) continue;
    body[field.name] = field.type === 'number' ? Number(raw) : raw;
  }
  return body;
}

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'TRANSCRIBED', 'ANSWERED', 'CITED', 'PASS', 'OK', 'COMPLETED', 'REVIEWED', 'ROLLED_BACK'].includes(upper)) {
    return 'success';
  }
  if (['FAILED', 'FAIL', 'CRITICAL', 'REJECTED', 'RETIRED', 'INACTIVE', 'ESCALATED', 'REVERTED'].includes(upper)) {
    return 'critical';
  }
  if (['QUEUED', 'DRAFT', 'RUNNING', 'WARN', 'RECORDED'].includes(upper)) return 'warning';
  if (['EDITED'].includes(upper)) return 'information';
  return 'neutral';
}

function cellText(key: string, value: unknown): string {
  if (value === null || value === undefined || value === '') return '-';
  if (typeof value === 'string' && (key.endsWith('Id') || key === 'askedBy' || key === 'userId')) return value.slice(0, 8);
  return String(value);
}

const SUMMARY_CARDS: Array<{ key: string; label: string }> = [
  { key: 'asrSessions', label: 'ASR sessions' },
  { key: 'transcribedAsr', label: 'Transcribed ASR' },
  { key: 'ragQueries', label: 'RAG queries' },
  { key: 'escalatedRag', label: 'Escalated RAG' },
  { key: 'activeDatasets', label: 'Active datasets' },
  { key: 'failingEvals', label: 'Failing evals' },
  { key: 'criticalDrift', label: 'Critical drift' },
  { key: 'runningShadow', label: 'Running shadow runs' },
  { key: 'recordedFeedback', label: 'Recorded feedback' },
  { key: 'activePrompts', label: 'Active prompts' },
  { key: 'activeDeployments', label: 'Active deployments' },
  { key: 'runningAgents', label: 'Running agent runs' },
  { key: 'rollbacks', label: 'Rollback events' },
];

export function AiProductionWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState(TABS[0].id);
  const [rows, setRows] = useState<Record<string, Row[]>>({});
  const [summary, setSummary] = useState<Record<string, unknown> | null>(null);
  const [forms, setForms] = useState<Record<string, Record<string, string>>>(() =>
    Object.fromEntries(TABS.map((entry) => [entry.id, initialForm(entry)])),
  );
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const results = await Promise.all([
        ...TABS.map((entry) => apiFetch<Row[]>(`/ai-production${entry.endpoint}`).catch(() => [] as Row[])),
        apiFetch<Record<string, unknown>>('/ai-production/summary').catch(() => null),
      ]);
      const next: Record<string, Row[]> = {};
      TABS.forEach((entry, index) => {
        const data = results[index];
        next[entry.id] = Array.isArray(data) ? (data as Row[]) : [];
      });
      setRows(next);
      setSummary(results[TABS.length] as Record<string, unknown> | null);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load AI production workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['aiprod'], load);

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

  async function createRow(config: TabConfig) {
    const ok = await act(`/ai-production${config.endpoint}`, `${config.id}-create`, buildBody(config, forms[config.id] ?? {}));
    if (ok) {
      setForms({ ...forms, [config.id]: initialForm(config) });
      setNotice(`${config.label} record created.`);
    }
  }

  async function changeStatus(config: TabConfig, row: Row, status: string) {
    await act(`/ai-production${config.endpoint}/${String(row.id)}/status`, `${config.id}-${String(row.id)}`, { status }, 'PATCH');
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('AI Production & MLOps')}
        description="ASR, RAG citations, evals, drift, shadow mode, feedback, prompts, deployments, agent sandbox and rollbacks."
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
            {SUMMARY_CARDS.map((card) => (
              <ContentPanel key={card.key}>
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{card.label}</div>
                <div style={{ fontSize: 20, fontWeight: 600 }}>{String(summary[card.key] ?? 0)}</div>
              </ContentPanel>
            ))}
          </div>
        ) : null}

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            {TABS.map((entry) => (
              <TabsTrigger key={entry.id} value={entry.id}>
                {entry.label}
              </TabsTrigger>
            ))}
          </TabsList>

          {TABS.map((config) => {
            const list = rows[config.id] ?? [];
            const form = forms[config.id] ?? {};
            const canSubmit = config.required.every((name) => (form[name] ?? '').trim().length > 0);
            return (
              <TabsContent key={config.id} value={config.id}>
                <Stack gap={16}>
                  <ContentPanel>
                    <Table>
                      <TableHeader>
                        <TableRow>
                          {config.columns.map((column) => (
                            <TableHead key={column.key}>{column.label}</TableHead>
                          ))}
                          <TableHead>Status</TableHead>
                          <TableHead />
                        </TableRow>
                      </TableHeader>
                      <TableBody>
                        {list.length === 0 ? (
                          <TableRow>
                            <TableCell colSpan={config.columns.length + 2}>No {config.label.toLowerCase()} records.</TableCell>
                          </TableRow>
                        ) : null}
                        {list.map((row) => {
                          const status = String(row.status ?? '');
                          return (
                            <TableRow key={String(row.id)}>
                              {config.columns.map((column) => (
                                <TableCell key={column.key}>{cellText(column.key, row[column.key])}</TableCell>
                              ))}
                              <TableCell>
                                <Badge variant={statusTone(status)}>{status}</Badge>
                              </TableCell>
                              <TableCell>
                                <Can anyOf={config.statusPermission ?? WRITE}>
                                  <div style={{ display: 'flex', gap: 6 }}>
                                    {config.statusActions
                                      .filter((action) => action.when.includes(status))
                                      .map((action) => (
                                        <Button
                                          key={action.label}
                                          size="sm"
                                          variant={action.status === 'FAILED' || action.status === 'CRITICAL' || action.status === 'REJECTED' || action.status === 'RETIRED' || action.status === 'INACTIVE' ? 'outline' : undefined}
                                          disabled={busy === `${config.id}-${String(row.id)}`}
                                          onClick={() => void changeStatus(config, row, action.status)}
                                        >
                                          {action.label}
                                        </Button>
                                      ))}
                                  </div>
                                </Can>
                              </TableCell>
                            </TableRow>
                          );
                        })}
                      </TableBody>
                    </Table>
                  </ContentPanel>

                  <Can anyOf={WRITE}>
                    <ContentPanel>
                      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New {config.label.toLowerCase()} record</h2>
                      <div style={{ display: 'grid', gap: 10 }}>
                        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                          {config.fields.map((field) =>
                            field.type === 'select' ? (
                              <Select
                                key={field.name}
                                label={field.label}
                                value={form[field.name] ?? ''}
                                onChange={(e) => setForms({ ...forms, [config.id]: { ...form, [field.name]: e.target.value } })}
                              >
                                {(field.options ?? []).map((option) => (
                                  <option key={option} value={option}>
                                    {option}
                                  </option>
                                ))}
                              </Select>
                            ) : (
                              <Input
                                key={field.name}
                                label={field.label}
                                type={field.type === 'number' ? 'number' : 'text'}
                                value={form[field.name] ?? ''}
                                onChange={(e) => setForms({ ...forms, [config.id]: { ...form, [field.name]: e.target.value } })}
                              />
                            ),
                          )}
                        </div>
                        <div>
                          <Button
                            disabled={busy === `${config.id}-create` || !canSubmit}
                            onClick={() => void createRow(config)}
                          >
                            Create {config.label.toLowerCase()} record
                          </Button>
                        </div>
                      </div>
                    </ContentPanel>
                  </Can>
                </Stack>
              </TabsContent>
            );
          })}
        </Tabs>
      </Stack>
    </div>
  );
}
