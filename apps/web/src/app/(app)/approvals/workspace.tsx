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
import { PageSkeleton } from '@/components/ux/page-skeleton';
import { statusLabel } from '@/lib/labels';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];

interface ApprovalRequest {
  id: string;
  domain: string;
  entityType: string;
  entityId: string | null;
  title: string;
  summary: string | null;
  requestedBy: string | null;
  requestedAt: string | null;
  assigneeRole: string | null;
  priority: string;
  status: string;
  dueAt: string | null;
  escalatedTo: string | null;
  escalatedAt: string | null;
  decisionReason: string | null;
}

interface ApprovalRule {
  id: string;
  domain: string;
  ruleName: string;
  conditionSummary: string | null;
  approverRole: string;
  escalationRole: string | null;
  slaMinutes: number;
  active: boolean;
}

interface ApprovalDelegation {
  id: string;
  delegatorUserId: string | null;
  delegateUserId: string | null;
  roleCode: string | null;
  startsAt: string | null;
  endsAt: string | null;
  active: boolean;
}

interface ActionLog {
  id: string;
  requestId: string;
  action: string;
  actorId: string | null;
  comment: string | null;
  occurredAt: string | null;
}

interface Summary {
  pending: number;
  approved: number;
  rejected: number;
  escalated: number;
  overdue: number;
}

const emptyRequestForm = {
  domain: '',
  entityType: '',
  entityId: '',
  title: '',
  summary: '',
  priority: 'MEDIUM',
  assigneeRole: '',
  slaMinutes: '',
};

const emptyRuleForm = {
  domain: '',
  ruleName: '',
  conditionSummary: '',
  approverRole: '',
  escalationRole: '',
  slaMinutes: '60',
};

function tracked<T>(failures: string[], promise: Promise<T>, fallback: T): Promise<T> {
  return promise.catch((e) => {
    failures.push(e instanceof Error ? e.message : 'Request failed');
    return fallback;
  });
}

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (upper === 'APPROVED') return 'success';
  if (upper === 'REJECTED' || upper === 'CANCELLED') return 'critical';
  if (upper === 'PENDING') return 'warning';
  return 'neutral';
}

export function HitlApprovalsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('inbox');
  const [requests, setRequests] = useState<ApprovalRequest[]>([]);
  const [rules, setRules] = useState<ApprovalRule[]>([]);
  const [delegations, setDelegations] = useState<ApprovalDelegation[]>([]);
  const [audit, setAudit] = useState<ActionLog[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState<string | null>(null);
  const [escalateTo, setEscalateTo] = useState('');
  const [decisionComment, setDecisionComment] = useState('');
  const [requestForm, setRequestForm] = useState(emptyRequestForm);
  const [ruleForm, setRuleForm] = useState(emptyRuleForm);

  const load = useCallback(async () => {
    setLoading(true);
    const failures: string[] = [];
    try {
      const [reqs, rls, dels, logs, sum] = await Promise.all([
        tracked(failures, apiFetch<ApprovalRequest[]>('/hitl/requests'), [] as ApprovalRequest[]),
        tracked(failures, apiFetch<ApprovalRule[]>('/hitl/rules'), [] as ApprovalRule[]),
        tracked(failures, apiFetch<ApprovalDelegation[]>('/hitl/delegations'), [] as ApprovalDelegation[]),
        tracked(failures, apiFetch<ActionLog[]>('/hitl/audit'), [] as ActionLog[]),
        tracked(failures, apiFetch<Summary>('/hitl/summary'), null),
      ]);
      setRequests(Array.isArray(reqs) ? reqs : []);
      setRules(Array.isArray(rls) ? rls : []);
      setDelegations(Array.isArray(dels) ? dels : []);
      setAudit(Array.isArray(logs) ? logs : []);
      setSummary(sum);
      setError(failures[0] ?? null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load approvals');
    } finally {
      setLoading(false);
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['hitlops'], load);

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

  async function createRequest() {
    const ok = await act('/hitl/requests', 'create', {
      domain: requestForm.domain,
      entityType: requestForm.entityType,
      entityId: requestForm.entityId || null,
      title: requestForm.title,
      summary: requestForm.summary || null,
      priority: requestForm.priority,
      assigneeRole: requestForm.assigneeRole || null,
      slaMinutes: requestForm.slaMinutes ? Number(requestForm.slaMinutes) : null,
    });
    if (ok) {
      setRequestForm(emptyRequestForm);
      setNotice('Approval request created.');
    }
  }

  async function decide(id: string, decision: 'approve' | 'reject') {
    const ok = await act(`/hitl/requests/${id}/${decision}`, `${decision}-${id}`, { comment: decisionComment || null });
    if (ok) {
      setDecisionComment('');
      setNotice(decision === 'approve' ? 'Request approved.' : 'Request rejected.');
    }
  }

  async function escalate(id: string) {
    const ok = await act(`/hitl/requests/${id}/escalate`, `escalate-${id}`, {
      escalatedTo: escalateTo,
      comment: decisionComment || null,
    });
    if (ok) {
      setEscalateTo('');
      setDecisionComment('');
      setNotice('Request escalated.');
    }
  }

  async function createRule() {
    const ok = await act('/hitl/rules', 'rule', {
      domain: ruleForm.domain,
      ruleName: ruleForm.ruleName,
      conditionSummary: ruleForm.conditionSummary || null,
      approverRole: ruleForm.approverRole,
      escalationRole: ruleForm.escalationRole || null,
      slaMinutes: Number(ruleForm.slaMinutes),
    });
    if (ok) {
      setRuleForm(emptyRuleForm);
      setNotice('Approval rule created.');
    }
  }

  async function toggleRule(id: string) {
    await act(`/hitl/rules/${id}/toggle`, `toggle-${id}`, {}, 'PATCH');
  }

  const cards = summary
    ? [
        { label: 'Pending', value: String(summary.pending ?? 0) },
        { label: 'Approved', value: String(summary.approved ?? 0) },
        { label: 'Rejected', value: String(summary.rejected ?? 0) },
        { label: 'Escalated', value: String(summary.escalated ?? 0) },
        { label: 'Overdue', value: String(summary.overdue ?? 0) },
      ]
    : [];

  if (loading && requests.length === 0 && rules.length === 0 && delegations.length === 0 && audit.length === 0 && !summary) {
    return (
      <div style={{ padding: 24 }}>
        <PageSkeleton />
      </div>
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Human-in-the-loop approvals')}
        description="Unified approval inbox across domains: requests, decision rules, delegations and audit trail."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <StatusIndicator tone="critical" label={error} />
          <Button size="sm" variant="outline" onClick={() => void load()}>
            {t('Retry')}
          </Button>
        </div>
      ) : null}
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
            <TabsTrigger value="inbox">Inbox</TabsTrigger>
            <TabsTrigger value="rules">Rules</TabsTrigger>
            <TabsTrigger value="delegations">Delegations</TabsTrigger>
            <TabsTrigger value="audit">Audit</TabsTrigger>
          </TabsList>

          <TabsContent value="inbox">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Title</TableHead>
                      <TableHead>Domain</TableHead>
                      <TableHead>Entity</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Assignee role</TableHead>
                      <TableHead>Due at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {requests.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No approval requests.</TableCell>
                      </TableRow>
                    ) : null}
                    {requests.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.domain}</TableCell>
                        <TableCell>{row.entityType}</TableCell>
                        <TableCell>{statusLabel(row.priority)}</TableCell>
                        <TableCell>{row.assigneeRole ? statusLabel(row.assigneeRole) : '-'}</TableCell>
                        <TableCell>{row.dueAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                          {row.escalatedAt ? <Badge variant="information">{statusLabel('ESCALATED')}</Badge> : null}
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hitlops:write:approval">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `approve-${row.id}`}
                                    onClick={() => void decide(row.id, 'approve')}
                                  >
                                    Approve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `reject-${row.id}`}
                                    onClick={() => void decide(row.id, 'reject')}
                                  >
                                    Reject
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `escalate-${row.id}` || !escalateTo.trim()}
                                    onClick={() => void escalate(row.id)}
                                  >
                                    Escalate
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

              <Can anyOf="hitlops:write:approval">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Decision controls</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 10 }}>
                    <Input label="Decision comment" value={decisionComment} onChange={(e) => setDecisionComment(e.target.value)} />
                    <Input label="Escalate to user ID" value={escalateTo} onChange={(e) => setEscalateTo(e.target.value)} />
                  </div>
                </ContentPanel>
              </Can>

              <Can anyOf="hitlops:write:approval">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create request</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Domain" value={requestForm.domain} onChange={(e) => setRequestForm({ ...requestForm, domain: e.target.value })} />
                      <Input label="Entity type" value={requestForm.entityType} onChange={(e) => setRequestForm({ ...requestForm, entityType: e.target.value })} />
                      <Input label="Entity ID" value={requestForm.entityId} onChange={(e) => setRequestForm({ ...requestForm, entityId: e.target.value })} />
                      <Input label="Title" value={requestForm.title} onChange={(e) => setRequestForm({ ...requestForm, title: e.target.value })} />
                      <Select label="Priority" value={requestForm.priority} onChange={(e) => setRequestForm({ ...requestForm, priority: e.target.value })}>
                        {PRIORITIES.map((p) => (
                          <option key={p} value={p}>
                            {statusLabel(p)}
                          </option>
                        ))}
                      </Select>
                      <Input label="Assignee role" value={requestForm.assigneeRole} onChange={(e) => setRequestForm({ ...requestForm, assigneeRole: e.target.value })} />
                      <Input label="SLA minutes" type="number" value={requestForm.slaMinutes} onChange={(e) => setRequestForm({ ...requestForm, slaMinutes: e.target.value })} />
                    </div>
                    <Input label="Summary" value={requestForm.summary} onChange={(e) => setRequestForm({ ...requestForm, summary: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'create' || !requestForm.domain.trim() || !requestForm.entityType.trim() || !requestForm.title.trim()}
                        onClick={() => void createRequest()}
                      >
                        Create request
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
                      <TableHead>Rule</TableHead>
                      <TableHead>Domain</TableHead>
                      <TableHead>Approver role</TableHead>
                      <TableHead>Escalation role</TableHead>
                      <TableHead>SLA (min)</TableHead>
                      <TableHead>Active</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {rules.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No approval rules.</TableCell>
                      </TableRow>
                    ) : null}
                    {rules.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.ruleName}</TableCell>
                        <TableCell>{row.domain}</TableCell>
                        <TableCell>{row.approverRole}</TableCell>
                        <TableCell>{row.escalationRole ?? '-'}</TableCell>
                        <TableCell>{row.slaMinutes}</TableCell>
                        <TableCell>
                          <Badge variant={row.active ? 'success' : 'neutral'}>{row.active ? statusLabel('ACTIVE') : statusLabel('INACTIVE')}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hitlops:manage:rule">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `toggle-${row.id}`}
                              onClick={() => void toggleRule(row.id)}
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

              <Can anyOf="hitlops:manage:rule">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New rule</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Rule domain" value={ruleForm.domain} onChange={(e) => setRuleForm({ ...ruleForm, domain: e.target.value })} />
                      <Input label="Rule name" value={ruleForm.ruleName} onChange={(e) => setRuleForm({ ...ruleForm, ruleName: e.target.value })} />
                      <Input label="Approver role" value={ruleForm.approverRole} onChange={(e) => setRuleForm({ ...ruleForm, approverRole: e.target.value })} />
                      <Input label="Escalation role" value={ruleForm.escalationRole} onChange={(e) => setRuleForm({ ...ruleForm, escalationRole: e.target.value })} />
                      <Input label="Rule SLA minutes" type="number" value={ruleForm.slaMinutes} onChange={(e) => setRuleForm({ ...ruleForm, slaMinutes: e.target.value })} />
                    </div>
                    <Input label="Condition summary" value={ruleForm.conditionSummary} onChange={(e) => setRuleForm({ ...ruleForm, conditionSummary: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'rule' || !ruleForm.domain.trim() || !ruleForm.ruleName.trim() || !ruleForm.approverRole.trim()}
                        onClick={() => void createRule()}
                      >
                        Create rule
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="delegations">
            <ContentPanel>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Delegator</TableHead>
                    <TableHead>Delegate</TableHead>
                    <TableHead>Role</TableHead>
                    <TableHead>Starts at</TableHead>
                    <TableHead>Ends at</TableHead>
                    <TableHead>Active</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {delegations.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={6}>No delegations.</TableCell>
                    </TableRow>
                  ) : null}
                  {delegations.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.delegatorUserId ?? '-'}</TableCell>
                      <TableCell>{row.delegateUserId ?? '-'}</TableCell>
                      <TableCell>{row.roleCode ? statusLabel(row.roleCode) : '-'}</TableCell>
                      <TableCell>{row.startsAt ?? '-'}</TableCell>
                      <TableCell>{row.endsAt ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={row.active ? 'success' : 'neutral'}>{row.active ? 'ACTIVE' : 'INACTIVE'}</Badge>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </TabsContent>

          <TabsContent value="audit">
            <ContentPanel>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Request</TableHead>
                    <TableHead>Action</TableHead>
                    <TableHead>Actor</TableHead>
                    <TableHead>Comment</TableHead>
                    <TableHead>Occurred at</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {audit.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={5}>No audit entries.</TableCell>
                    </TableRow>
                  ) : null}
                  {audit.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.requestId.slice(0, 8)}</TableCell>
                      <TableCell>{statusLabel(row.action)}</TableCell>
                      <TableCell>{row.actorId ? row.actorId.slice(0, 8) : '-'}</TableCell>
                      <TableCell>{row.comment ?? '-'}</TableCell>
                      <TableCell>{row.occurredAt ?? '-'}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </TabsContent>
        </Tabs>
      </Stack>
    </div>
  );
}
