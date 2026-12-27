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

const RULE_ACTIONS = ['WARN', 'REJECT', 'ADJUST'];

interface PayerRuleSet {
  id: string;
  payerCode: string;
  name: string;
  status: string;
  createdAt: string | null;
}

interface PayerRule {
  id: string;
  setId: string | null;
  ruleCode: string;
  conditionSummary: string | null;
  action: string;
  status: string;
  createdAt: string | null;
}

interface ScrubRun {
  id: string;
  claimRef: string;
  payerCode: string | null;
  score: number | null;
  findingsJson: string | null;
  status: string;
  ranAt: string | null;
}

interface DenialPrediction {
  id: string;
  claimRef: string;
  probability: number;
  riskLevel: string;
  status: string;
  predictedAt: string | null;
}

interface Settlement {
  id: string;
  claimRef: string;
  claimedInr: number;
  settledInr: number;
  shortfallInr: number;
  status: string;
  reconciledAt: string | null;
}

interface ReconItem {
  id: string;
  claimRef: string;
  itemRef: string | null;
  status: string;
  varianceInr: number;
  createdAt: string | null;
}

interface Summary {
  ruleSets: number;
  activeRuleSets: number;
  payerRules: number;
  activePayerRules: number;
  scrubRuns: number;
  failedScrubRuns: number;
  denialPredictions: number;
  highRiskDenials: number;
  settlements: number;
  settledSettlements: number;
  pendingSettlements: number;
  reconItems: number;
  mismatchedRecon: number;
  totalShortfallInr: number;
}

const emptyRuleSetForm = { payerCode: '', name: '' };
const emptyRuleForm = { ruleCode: '', conditionSummary: '', action: 'WARN' };
const emptyScrubForm = { claimRef: '', payerCode: '' };
const emptyDenialForm = { claimRef: '', probability: '' };
const emptySettlementForm = { claimRef: '', claimedInr: '', settledInr: '' };
const emptyReconForm = { claimRef: '', itemRef: '', varianceInr: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'COMPLETED', 'SETTLED', 'MATCHED', 'REVIEWED', 'LOW'].includes(upper)) return 'success';
  if (['FAILED', 'REJECT', 'HIGH', 'MISMATCH', 'RETIRED', 'INACTIVE'].includes(upper)) return 'critical';
  if (['PENDING', 'DRAFT', 'PREDICTED', 'PARTIAL'].includes(upper)) return 'warning';
  if (['WARN', 'ADJUST', 'MEDIUM'].includes(upper)) return 'information';
  return 'neutral';
}

export function RcmEngineWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('rule-sets');
  const [ruleSets, setRuleSets] = useState<PayerRuleSet[]>([]);
  const [rules, setRules] = useState<PayerRule[]>([]);
  const [scrubs, setScrubs] = useState<ScrubRun[]>([]);
  const [denials, setDenials] = useState<DenialPrediction[]>([]);
  const [settlements, setSettlements] = useState<Settlement[]>([]);
  const [recon, setRecon] = useState<ReconItem[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [ruleSetForm, setRuleSetForm] = useState(emptyRuleSetForm);
  const [ruleForm, setRuleForm] = useState(emptyRuleForm);
  const [scrubForm, setScrubForm] = useState(emptyScrubForm);
  const [denialForm, setDenialForm] = useState(emptyDenialForm);
  const [settlementForm, setSettlementForm] = useState(emptySettlementForm);
  const [reconForm, setReconForm] = useState(emptyReconForm);

  const load = useCallback(async () => {
    try {
      const [rs, pr, sr, dp, st, rc, sum] = await Promise.all([
        apiFetch<PayerRuleSet[]>('/rcm-engine/payer-rule-sets').catch(() => [] as PayerRuleSet[]),
        apiFetch<PayerRule[]>('/rcm-engine/payer-rules').catch(() => [] as PayerRule[]),
        apiFetch<ScrubRun[]>('/rcm-engine/scrub-runs').catch(() => [] as ScrubRun[]),
        apiFetch<DenialPrediction[]>('/rcm-engine/denial-predictions').catch(() => [] as DenialPrediction[]),
        apiFetch<Settlement[]>('/rcm-engine/settlements').catch(() => [] as Settlement[]),
        apiFetch<ReconItem[]>('/rcm-engine/reconciliation').catch(() => [] as ReconItem[]),
        apiFetch<Summary>('/rcm-engine/summary').catch(() => null),
      ]);
      setRuleSets(Array.isArray(rs) ? rs : []);
      setRules(Array.isArray(pr) ? pr : []);
      setScrubs(Array.isArray(sr) ? sr : []);
      setDenials(Array.isArray(dp) ? dp : []);
      setSettlements(Array.isArray(st) ? st : []);
      setRecon(Array.isArray(rc) ? rc : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load RCM engine workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['rcmengine'], load);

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

  async function createRuleSet() {
    const ok = await act('/rcm-engine/payer-rule-sets', 'rule-set', {
      payerCode: ruleSetForm.payerCode,
      name: ruleSetForm.name,
    });
    if (ok) {
      setRuleSetForm(emptyRuleSetForm);
      setNotice('Payer rule set created.');
    }
  }

  async function createRule() {
    const ok = await act('/rcm-engine/payer-rules', 'rule', {
      ruleCode: ruleForm.ruleCode,
      conditionSummary: ruleForm.conditionSummary || null,
      action: ruleForm.action,
    });
    if (ok) {
      setRuleForm(emptyRuleForm);
      setNotice('Payer rule created.');
    }
  }

  async function createScrub() {
    const ok = await act('/rcm-engine/scrub-runs', 'scrub', {
      claimRef: scrubForm.claimRef,
      payerCode: scrubForm.payerCode || null,
    });
    if (ok) {
      setScrubForm(emptyScrubForm);
      setNotice('Scrub run completed.');
    }
  }

  async function createDenial() {
    const ok = await act('/rcm-engine/denial-predictions', 'denial', {
      claimRef: denialForm.claimRef,
      probability: Number(denialForm.probability),
    });
    if (ok) {
      setDenialForm(emptyDenialForm);
      setNotice('Denial prediction recorded.');
    }
  }

  async function createSettlement() {
    const ok = await act('/rcm-engine/settlements', 'settlement', {
      claimRef: settlementForm.claimRef,
      claimedInr: Number(settlementForm.claimedInr),
      settledInr: Number(settlementForm.settledInr),
    });
    if (ok) {
      setSettlementForm(emptySettlementForm);
      setNotice('Settlement recorded.');
    }
  }

  async function createRecon() {
    const ok = await act('/rcm-engine/reconciliation', 'recon', {
      claimRef: reconForm.claimRef,
      itemRef: reconForm.itemRef || null,
      varianceInr: reconForm.varianceInr ? Number(reconForm.varianceInr) : 0,
    });
    if (ok) {
      setReconForm(emptyReconForm);
      setNotice('Reconciliation item added.');
    }
  }

  const cards = summary
    ? [
        { label: 'Rule sets', value: String(summary.ruleSets ?? 0) },
        { label: 'Active payer rules', value: String(summary.activePayerRules ?? 0) },
        { label: 'Scrub runs', value: String(summary.scrubRuns ?? 0) },
        { label: 'High risk denials', value: String(summary.highRiskDenials ?? 0) },
        { label: 'Settlements', value: String(summary.settlements ?? 0) },
        { label: 'Total shortfall', value: String(summary.totalShortfallInr ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('RCM Claim Scrub & Settlement Engine')}
        description="Payer rules, claim scrub scoring, denial prediction, settlement shortfall and claim reconciliation."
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
            <TabsTrigger value="rule-sets">Payer rule sets</TabsTrigger>
            <TabsTrigger value="rules">Payer rules</TabsTrigger>
            <TabsTrigger value="scrubs">Scrub runs</TabsTrigger>
            <TabsTrigger value="denials">Denial predictions</TabsTrigger>
            <TabsTrigger value="settlements">Settlements</TabsTrigger>
            <TabsTrigger value="recon">Reconciliation</TabsTrigger>
          </TabsList>

          <TabsContent value="rule-sets">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Payer code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {ruleSets.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No payer rule sets recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {ruleSets.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.payerCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="rcmengine:manage:payer">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `rule-set-${row.id}`}
                                  onClick={() =>
                                    void act(`/rcm-engine/payer-rule-sets/${row.id}/status`, `rule-set-${row.id}`, { status: 'ACTIVE' }, 'PATCH')
                                  }
                                >
                                  Activate
                                </Button>
                              ) : null}
                              {row.status !== 'RETIRED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `rule-set-${row.id}`}
                                  onClick={() =>
                                    void act(`/rcm-engine/payer-rule-sets/${row.id}/status`, `rule-set-${row.id}`, { status: 'RETIRED' }, 'PATCH')
                                  }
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

              <Can anyOf="rcmengine:manage:payer">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New payer rule set</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Rule set payer code" value={ruleSetForm.payerCode} onChange={(e) => setRuleSetForm({ ...ruleSetForm, payerCode: e.target.value })} />
                      <Input label="Rule set name" value={ruleSetForm.name} onChange={(e) => setRuleSetForm({ ...ruleSetForm, name: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'rule-set' || !ruleSetForm.payerCode.trim() || !ruleSetForm.name.trim()} onClick={() => void createRuleSet()}>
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
                      <TableHead>Condition</TableHead>
                      <TableHead>Action</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {rules.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No payer rules recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {rules.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.ruleCode}</TableCell>
                        <TableCell>{row.conditionSummary ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.action)}>{row.action}</Badge>
                        </TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="rcmengine:manage:payer">
                            <Button
                              size="sm"
                              variant={row.status === 'ACTIVE' ? 'outline' : undefined}
                              disabled={busy === `rule-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/rcm-engine/payer-rules/${row.id}/status`,
                                  `rule-${row.id}`,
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

              <Can anyOf="rcmengine:manage:payer">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New payer rule</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Payer rule code" value={ruleForm.ruleCode} onChange={(e) => setRuleForm({ ...ruleForm, ruleCode: e.target.value })} />
                      <Input label="Condition summary" value={ruleForm.conditionSummary} onChange={(e) => setRuleForm({ ...ruleForm, conditionSummary: e.target.value })} />
                      <Select label="Rule action" value={ruleForm.action} onChange={(e) => setRuleForm({ ...ruleForm, action: e.target.value })}>
                        {RULE_ACTIONS.map((a) => (
                          <option key={a} value={a}>
                            {a}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button disabled={busy === 'rule' || !ruleForm.ruleCode.trim()} onClick={() => void createRule()}>
                        Create payer rule
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="scrubs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Claim ref</TableHead>
                      <TableHead>Payer</TableHead>
                      <TableHead>Score</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Ran at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {scrubs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No scrub runs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {scrubs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.claimRef}</TableCell>
                        <TableCell>{row.payerCode ?? '-'}</TableCell>
                        <TableCell>{row.score ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.ranAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="rcmengine:write:rcm">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Run claim scrub</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Scrub claim reference" value={scrubForm.claimRef} onChange={(e) => setScrubForm({ ...scrubForm, claimRef: e.target.value })} />
                      <Input label="Scrub payer code" value={scrubForm.payerCode} onChange={(e) => setScrubForm({ ...scrubForm, payerCode: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'scrub' || !scrubForm.claimRef.trim()} onClick={() => void createScrub()}>
                        Run scrub
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="denials">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Claim ref</TableHead>
                      <TableHead>Probability</TableHead>
                      <TableHead>Risk level</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Predicted at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {denials.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No denial predictions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {denials.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.claimRef}</TableCell>
                        <TableCell>{row.probability}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.riskLevel)}>{row.riskLevel}</Badge>
                        </TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.predictedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="rcmengine:write:rcm">
                            {row.status === 'PREDICTED' ? (
                              <Button
                                size="sm"
                                disabled={busy === `denial-${row.id}`}
                                onClick={() =>
                                  void act(`/rcm-engine/denial-predictions/${row.id}/status`, `denial-${row.id}`, { status: 'REVIEWED' }, 'PATCH')
                                }
                              >
                                Mark reviewed
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="rcmengine:write:rcm">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New denial prediction</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Denial claim reference" value={denialForm.claimRef} onChange={(e) => setDenialForm({ ...denialForm, claimRef: e.target.value })} />
                      <Input label="Denial probability" type="number" value={denialForm.probability} onChange={(e) => setDenialForm({ ...denialForm, probability: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'denial' || !denialForm.claimRef.trim() || !denialForm.probability.trim()} onClick={() => void createDenial()}>
                        Predict denial
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="settlements">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Claim ref</TableHead>
                      <TableHead>Claimed</TableHead>
                      <TableHead>Settled</TableHead>
                      <TableHead>Shortfall</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {settlements.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No settlement records recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {settlements.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.claimRef}</TableCell>
                        <TableCell>{row.claimedInr}</TableCell>
                        <TableCell>{row.settledInr}</TableCell>
                        <TableCell>{row.shortfallInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="rcmengine:write:rcm">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `settlement-${row.id}`}
                                  onClick={() =>
                                    void act(`/rcm-engine/settlements/${row.id}/status`, `settlement-${row.id}`, { status: 'PARTIAL' }, 'PATCH')
                                  }
                                >
                                  Mark partial
                                </Button>
                              ) : null}
                              {row.status !== 'SETTLED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `settlement-${row.id}`}
                                  onClick={() =>
                                    void act(`/rcm-engine/settlements/${row.id}/status`, `settlement-${row.id}`, { status: 'SETTLED' }, 'PATCH')
                                  }
                                >
                                  Settle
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

              <Can anyOf="rcmengine:write:rcm">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New settlement record</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Settlement claim reference" value={settlementForm.claimRef} onChange={(e) => setSettlementForm({ ...settlementForm, claimRef: e.target.value })} />
                      <Input label="Claimed amount" type="number" value={settlementForm.claimedInr} onChange={(e) => setSettlementForm({ ...settlementForm, claimedInr: e.target.value })} />
                      <Input label="Settled amount" type="number" value={settlementForm.settledInr} onChange={(e) => setSettlementForm({ ...settlementForm, settledInr: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'settlement' || !settlementForm.claimRef.trim() || !settlementForm.claimedInr.trim() || !settlementForm.settledInr.trim()}
                        onClick={() => void createSettlement()}
                      >
                        Record settlement
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="recon">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Claim ref</TableHead>
                      <TableHead>Item ref</TableHead>
                      <TableHead>Variance</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {recon.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No reconciliation items recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {recon.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.claimRef}</TableCell>
                        <TableCell>{row.itemRef ?? '-'}</TableCell>
                        <TableCell>{row.varianceInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="rcmengine:write:rcm">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `recon-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/rcm-engine/reconciliation/${row.id}/status`,
                                  `recon-${row.id}`,
                                  { status: row.status === 'MATCHED' ? 'MISMATCH' : 'MATCHED' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'MATCHED' ? 'Mark mismatch' : 'Mark matched'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="rcmengine:write:rcm">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New reconciliation item</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Recon claim reference" value={reconForm.claimRef} onChange={(e) => setReconForm({ ...reconForm, claimRef: e.target.value })} />
                      <Input label="Recon item reference" value={reconForm.itemRef} onChange={(e) => setReconForm({ ...reconForm, itemRef: e.target.value })} />
                      <Input label="Variance amount" type="number" value={reconForm.varianceInr} onChange={(e) => setReconForm({ ...reconForm, varianceInr: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'recon' || !reconForm.claimRef.trim()} onClick={() => void createRecon()}>
                        Add recon item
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
