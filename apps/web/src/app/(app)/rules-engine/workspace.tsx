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

const DOMAINS = ['TARIFF', 'PACKAGE', 'SCHEME', 'GST', 'DOSE', 'RENAL', 'PAEDIATRIC', 'FEFO', 'REORDER'];
const RESULTS = ['PASS', 'FAIL'];

interface RuleSet {
  id: string;
  setCode: string;
  name: string;
  domain: string;
  status: string;
}

interface RuleDefinition {
  id: string;
  setId: string | null;
  ruleCode: string;
  conditionJson: string | null;
  actionJson: string | null;
  priority: number;
  version: number;
  status: string;
}

interface RuleEvaluation {
  id: string;
  setCode: string;
  inputJson: string | null;
  outputJson: string | null;
  status: string;
  evaluatedAt: string | null;
}

interface RuleVersion {
  id: string;
  ruleId: string | null;
  version: number;
  snapshotJson: string | null;
  status: string;
  publishedAt: string | null;
}

interface RuleTestCase {
  id: string;
  setId: string | null;
  inputJson: string | null;
  expectedJson: string | null;
  status: string;
}

interface RuleTestResult {
  id: string;
  caseId: string | null;
  result: string;
  actualJson: string | null;
  status: string;
  ranAt: string | null;
}

interface Summary {
  activeSets: number;
  activeRules: number;
  evaluations: number;
  publishedVersions: number;
  activeTestCases: number;
  passingTestResults: number;
}

const emptySetForm = { setCode: '', name: '', domain: 'TARIFF' };
const emptyRuleForm = { setId: '', ruleCode: '', conditionJson: '', actionJson: '', priority: '100' };
const emptyEvalForm = { setCode: '', inputJson: '{}' };
const emptyVersionForm = { ruleId: '', snapshotJson: '' };
const emptyCaseForm = { setId: '', inputJson: '{}', expectedJson: '' };
const emptyResultForm = { caseId: '', result: 'PASS', actualJson: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'PUBLISHED', 'EVALUATED', 'COMPLETED', 'PASS'].includes(upper)) return 'success';
  if (['FAILED', 'FAIL', 'RETIRED', 'INACTIVE', 'SUPERSEDED'].includes(upper)) return 'critical';
  if (['DRAFT'].includes(upper)) return 'warning';
  return 'neutral';
}

export function RulesEngineWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('sets');
  const [sets, setSets] = useState<RuleSet[]>([]);
  const [rules, setRules] = useState<RuleDefinition[]>([]);
  const [evaluations, setEvaluations] = useState<RuleEvaluation[]>([]);
  const [versions, setVersions] = useState<RuleVersion[]>([]);
  const [testCases, setTestCases] = useState<RuleTestCase[]>([]);
  const [testResults, setTestResults] = useState<RuleTestResult[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [setForm, setSetForm] = useState(emptySetForm);
  const [ruleForm, setRuleForm] = useState(emptyRuleForm);
  const [evalForm, setEvalForm] = useState(emptyEvalForm);
  const [versionForm, setVersionForm] = useState(emptyVersionForm);
  const [caseForm, setCaseForm] = useState(emptyCaseForm);
  const [resultForm, setResultForm] = useState(emptyResultForm);

  const load = useCallback(async () => {
    try {
      const [st, ru, ev, ve, tc, tr, sum] = await Promise.all([
        apiFetch<RuleSet[]>('/rules-engine/sets').catch(() => [] as RuleSet[]),
        apiFetch<RuleDefinition[]>('/rules-engine/rules').catch(() => [] as RuleDefinition[]),
        apiFetch<RuleEvaluation[]>('/rules-engine/evaluations').catch(() => [] as RuleEvaluation[]),
        apiFetch<RuleVersion[]>('/rules-engine/versions').catch(() => [] as RuleVersion[]),
        apiFetch<RuleTestCase[]>('/rules-engine/test-cases').catch(() => [] as RuleTestCase[]),
        apiFetch<RuleTestResult[]>('/rules-engine/test-results').catch(() => [] as RuleTestResult[]),
        apiFetch<Summary>('/rules-engine/summary').catch(() => null),
      ]);
      setSets(Array.isArray(st) ? st : []);
      setRules(Array.isArray(ru) ? ru : []);
      setEvaluations(Array.isArray(ev) ? ev : []);
      setVersions(Array.isArray(ve) ? ve : []);
      setTestCases(Array.isArray(tc) ? tc : []);
      setTestResults(Array.isArray(tr) ? tr : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load rules engine workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['rulesengine'], load);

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

  async function createSet() {
    const ok = await act('/rules-engine/sets', 'set', {
      setCode: setForm.setCode,
      name: setForm.name,
      domain: setForm.domain,
    });
    if (ok) {
      setSetForm(emptySetForm);
      setNotice('Rule set created.');
    }
  }

  async function createRule() {
    const ok = await act('/rules-engine/rules', 'rule', {
      setId: ruleForm.setId || null,
      ruleCode: ruleForm.ruleCode,
      conditionJson: ruleForm.conditionJson || null,
      actionJson: ruleForm.actionJson || null,
      priority: Number(ruleForm.priority) || 100,
    });
    if (ok) {
      setRuleForm(emptyRuleForm);
      setNotice('Rule created.');
    }
  }

  async function evaluate() {
    const ok = await act('/rules-engine/evaluations', 'eval', {
      setCode: evalForm.setCode,
      inputJson: evalForm.inputJson,
    });
    if (ok) setNotice('Evaluation completed.');
  }

  async function publishVersion() {
    const ok = await act('/rules-engine/versions', 'version', {
      ruleId: versionForm.ruleId || null,
      snapshotJson: versionForm.snapshotJson || null,
    });
    if (ok) {
      setVersionForm(emptyVersionForm);
      setNotice('Rule version published.');
    }
  }

  async function createTestCase() {
    const ok = await act('/rules-engine/test-cases', 'case', {
      setId: caseForm.setId || null,
      inputJson: caseForm.inputJson || null,
      expectedJson: caseForm.expectedJson || null,
    });
    if (ok) {
      setCaseForm(emptyCaseForm);
      setNotice('Test case created.');
    }
  }

  async function createTestResult() {
    const ok = await act('/rules-engine/test-results', 'result', {
      caseId: resultForm.caseId || null,
      result: resultForm.result,
      actualJson: resultForm.actualJson || null,
    });
    if (ok) {
      setResultForm(emptyResultForm);
      setNotice('Test result recorded.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active sets', value: String(summary.activeSets ?? 0) },
        { label: 'Active rules', value: String(summary.activeRules ?? 0) },
        { label: 'Evaluations', value: String(summary.evaluations ?? 0) },
        { label: 'Published versions', value: String(summary.publishedVersions ?? 0) },
        { label: 'Active test cases', value: String(summary.activeTestCases ?? 0) },
        { label: 'Passing test results', value: String(summary.passingTestResults ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Rules & Calculation Engine')}
        description="Unified rule sets, deterministic rule evaluation, version publishing and test coverage across tariff, package, scheme, GST, dose, renal, paediatric, FEFO and reorder domains."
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
            <TabsTrigger value="sets">Rule sets</TabsTrigger>
            <TabsTrigger value="rules">Rules</TabsTrigger>
            <TabsTrigger value="evaluations">Evaluations</TabsTrigger>
            <TabsTrigger value="versions">Versions</TabsTrigger>
            <TabsTrigger value="test-cases">Test cases</TabsTrigger>
            <TabsTrigger value="test-results">Test results</TabsTrigger>
          </TabsList>

          <TabsContent value="sets">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Set code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Domain</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {sets.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No rule sets defined.</TableCell>
                      </TableRow>
                    ) : null}
                    {sets.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.setCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.domain}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="rulesengine:write:rule">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `set-${row.id}`}
                                  onClick={() => void act(`/rules-engine/sets/${row.id}/status`, `set-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                                >
                                  Activate
                                </Button>
                              ) : null}
                              {row.status === 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `set-${row.id}`}
                                  onClick={() => void act(`/rules-engine/sets/${row.id}/status`, `set-${row.id}`, { status: 'RETIRED' }, 'PATCH')}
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

              <Can anyOf="rulesengine:write:rule">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New rule set</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Set code" value={setForm.setCode} onChange={(e) => setSetForm({ ...setForm, setCode: e.target.value })} />
                      <Input label="Set name" value={setForm.name} onChange={(e) => setSetForm({ ...setForm, name: e.target.value })} />
                      <Select label="Set domain" value={setForm.domain} onChange={(e) => setSetForm({ ...setForm, domain: e.target.value })}>
                        {DOMAINS.map((d) => (
                          <option key={d} value={d}>
                            {d}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button disabled={busy === 'set' || !setForm.setCode.trim() || !setForm.name.trim()} onClick={() => void createSet()}>
                        Create rule set
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="rules">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Rule code</TableHead>
                      <TableHead>Set</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Version</TableHead>
                      <TableHead>Condition</TableHead>
                      <TableHead>Action</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {rules.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No rules defined.</TableCell>
                      </TableRow>
                    ) : null}
                    {rules.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.ruleCode}</TableCell>
                        <TableCell>{row.setId ? row.setId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.priority}</TableCell>
                        <TableCell>{row.version}</TableCell>
                        <TableCell>{row.conditionJson ?? '-'}</TableCell>
                        <TableCell>{row.actionJson ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="rulesengine:write:rule">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `rule-${row.id}`}
                                  onClick={() => void act(`/rules-engine/rules/${row.id}/status`, `rule-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                                >
                                  Activate
                                </Button>
                              ) : null}
                              {row.status === 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `rule-${row.id}`}
                                  onClick={() => void act(`/rules-engine/rules/${row.id}/status`, `rule-${row.id}`, { status: 'RETIRED' }, 'PATCH')}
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

              <Can anyOf="rulesengine:write:rule">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New rule</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Rule code" value={ruleForm.ruleCode} onChange={(e) => setRuleForm({ ...ruleForm, ruleCode: e.target.value })} />
                      <Input label="Rule set ID" value={ruleForm.setId} onChange={(e) => setRuleForm({ ...ruleForm, setId: e.target.value })} />
                      <Input label="Rule priority" value={ruleForm.priority} onChange={(e) => setRuleForm({ ...ruleForm, priority: e.target.value })} />
                    </div>
                    <Input label="Condition JSON" value={ruleForm.conditionJson} onChange={(e) => setRuleForm({ ...ruleForm, conditionJson: e.target.value })} />
                    <Input label="Action JSON" value={ruleForm.actionJson} onChange={(e) => setRuleForm({ ...ruleForm, actionJson: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'rule' || !ruleForm.ruleCode.trim()} onClick={() => void createRule()}>
                        Create rule
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="evaluations">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Set code</TableHead>
                      <TableHead>Input</TableHead>
                      <TableHead>Output</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Evaluated at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {evaluations.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No evaluations recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {evaluations.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.setCode}</TableCell>
                        <TableCell>{row.inputJson ?? '-'}</TableCell>
                        <TableCell>{row.outputJson ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.evaluatedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="rulesengine:write:rule">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Run evaluation</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <Input label="Evaluation set code" value={evalForm.setCode} onChange={(e) => setEvalForm({ ...evalForm, setCode: e.target.value })} />
                    <Textarea
                      aria-label="Evaluation input JSON"
                      rows={3}
                      value={evalForm.inputJson}
                      onChange={(e) => setEvalForm({ ...evalForm, inputJson: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'eval' || !evalForm.setCode.trim() || !evalForm.inputJson.trim()} onClick={() => void evaluate()}>
                        Evaluate rules
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="versions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Rule</TableHead>
                      <TableHead>Version</TableHead>
                      <TableHead>Snapshot</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Published at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {versions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No published versions.</TableCell>
                      </TableRow>
                    ) : null}
                    {versions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.ruleId ? row.ruleId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>v{row.version}</TableCell>
                        <TableCell>{row.snapshotJson ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.publishedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="rulesengine:publish:rule">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Publish version</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <Input label="Version rule ID" value={versionForm.ruleId} onChange={(e) => setVersionForm({ ...versionForm, ruleId: e.target.value })} />
                    <Input
                      label="Version snapshot JSON"
                      value={versionForm.snapshotJson}
                      onChange={(e) => setVersionForm({ ...versionForm, snapshotJson: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'version' || (!versionForm.ruleId.trim() && !versionForm.snapshotJson.trim())}
                        onClick={() => void publishVersion()}
                      >
                        Publish version
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="test-cases">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Set</TableHead>
                      <TableHead>Input</TableHead>
                      <TableHead>Expected</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {testCases.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No test cases defined.</TableCell>
                      </TableRow>
                    ) : null}
                    {testCases.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.setId ? row.setId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.inputJson ?? '-'}</TableCell>
                        <TableCell>{row.expectedJson ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="rulesengine:write:rule">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `case-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/rules-engine/test-cases/${row.id}/status`,
                                  `case-${row.id}`,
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

              <Can anyOf="rulesengine:write:rule">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New test case</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <Input label="Test case set ID" value={caseForm.setId} onChange={(e) => setCaseForm({ ...caseForm, setId: e.target.value })} />
                    <Input label="Test case input JSON" value={caseForm.inputJson} onChange={(e) => setCaseForm({ ...caseForm, inputJson: e.target.value })} />
                    <Input label="Test case expected JSON" value={caseForm.expectedJson} onChange={(e) => setCaseForm({ ...caseForm, expectedJson: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'case' || !caseForm.inputJson.trim()} onClick={() => void createTestCase()}>
                        Create test case
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="test-results">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Case</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Actual</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Ran at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {testResults.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No test results recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {testResults.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.caseId ? row.caseId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.result)}>{row.result}</Badge>
                        </TableCell>
                        <TableCell>{row.actualJson ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.ranAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="rulesengine:write:rule">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record test result</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Result case ID" value={resultForm.caseId} onChange={(e) => setResultForm({ ...resultForm, caseId: e.target.value })} />
                      <Select label="Result outcome" value={resultForm.result} onChange={(e) => setResultForm({ ...resultForm, result: e.target.value })}>
                        {RESULTS.map((r) => (
                          <option key={r} value={r}>
                            {r}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Input label="Result actual JSON" value={resultForm.actualJson} onChange={(e) => setResultForm({ ...resultForm, actualJson: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'result'} onClick={() => void createTestResult()}>
                        Record test result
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
