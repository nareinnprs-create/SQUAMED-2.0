'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  PageHeader,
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

interface Rule {
  id: string;
  ruleCode: string;
  domain: string;
  triggerAction: string | null;
  approverRole: string;
  escalationRole: string | null;
  slaMinutes: number;
  status: string;
}

interface RoutingRequest {
  id: string;
  ruleId: string | null;
  domain: string;
  entityRef: string;
  title: string;
  status: string;
  assignedRole: string | null;
  assignedUser: string | null;
  dueAt: string | null;
}

interface Step {
  id: string;
  requestId: string | null;
  stepOrder: number;
  approverRole: string | null;
  approverUser: string | null;
  status: string;
  decidedAt: string | null;
  comment: string | null;
}

interface Delegation {
  id: string;
  delegatorRole: string;
  delegateRole: string;
  domain: string | null;
  startsAt: string;
  endsAt: string;
  status: string;
}

interface Breach {
  id: string;
  requestId: string | null;
  breachedAt: string;
  escalatedToRole: string | null;
  status: string;
}

interface Audit {
  id: string;
  requestId: string | null;
  action: string;
  actorId: string | null;
  notes: string | null;
  occurredAt: string;
}

interface Summary {
  activeRules: number;
  pendingRequests: number;
  approvedRequests: number;
  escalatedRequests: number;
  pendingSteps: number;
  activeDelegations: number;
  openBreaches: number;
}

const emptyRuleForm = {
  ruleCode: '',
  domain: '',
  triggerAction: '',
  approverRole: '',
  escalationRole: '',
  slaMinutes: '60',
};
const emptyRequestForm = {
  ruleId: '',
  domain: '',
  entityRef: '',
  title: '',
  assignedRole: '',
};
const emptyStepForm = { requestId: '', stepOrder: '1', approverRole: '' };
const emptyDelegationForm = {
  delegatorRole: '',
  delegateRole: '',
  domain: '',
  startsAt: '',
  endsAt: '',
};
const emptyBreachForm = { requestId: '', escalatedToRole: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['APPROVED', 'ACTIVE', 'RESOLVED'].includes(upper)) return 'success';
  if (['REJECTED', 'INACTIVE'].includes(upper)) return 'critical';
  if (['PENDING', 'OPEN'].includes(upper)) return 'warning';
  if (['ESCALATED'].includes(upper)) return 'information';
  return 'neutral';
}

function toIso(value: string): string | null {
  if (!value.trim()) return null;
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toISOString();
}

export function HitlEngineWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('rules');
  const [rules, setRules] = useState<Rule[]>([]);
  const [requests, setRequests] = useState<RoutingRequest[]>([]);
  const [steps, setSteps] = useState<Step[]>([]);
  const [delegations, setDelegations] = useState<Delegation[]>([]);
  const [breaches, setBreaches] = useState<Breach[]>([]);
  const [audit, setAudit] = useState<Audit[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [ruleForm, setRuleForm] = useState(emptyRuleForm);
  const [requestForm, setRequestForm] = useState(emptyRequestForm);
  const [stepForm, setStepForm] = useState(emptyStepForm);
  const [delegationForm, setDelegationForm] = useState(emptyDelegationForm);
  const [breachForm, setBreachForm] = useState(emptyBreachForm);

  const load = useCallback(async () => {
    try {
      const [ru, rq, st, dl, br, au, sum] = await Promise.all([
        apiFetch<Rule[]>('/hitl-engine/rules').catch(() => [] as Rule[]),
        apiFetch<RoutingRequest[]>('/hitl-engine/requests').catch(() => [] as RoutingRequest[]),
        apiFetch<Step[]>('/hitl-engine/steps').catch(() => [] as Step[]),
        apiFetch<Delegation[]>('/hitl-engine/delegations').catch(() => [] as Delegation[]),
        apiFetch<Breach[]>('/hitl-engine/breaches').catch(() => [] as Breach[]),
        apiFetch<Audit[]>('/hitl-engine/audit').catch(() => [] as Audit[]),
        apiFetch<Summary>('/hitl-engine/summary').catch(() => null),
      ]);
      setRules(Array.isArray(ru) ? ru : []);
      setRequests(Array.isArray(rq) ? rq : []);
      setSteps(Array.isArray(st) ? st : []);
      setDelegations(Array.isArray(dl) ? dl : []);
      setBreaches(Array.isArray(br) ? br : []);
      setAudit(Array.isArray(au) ? au : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load HITL engine workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['hitlengine'], load);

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

  async function createRule() {
    const ok = await act('/hitl-engine/rules', 'rule', {
      ruleCode: ruleForm.ruleCode,
      domain: ruleForm.domain,
      triggerAction: ruleForm.triggerAction || null,
      approverRole: ruleForm.approverRole,
      escalationRole: ruleForm.escalationRole || null,
      slaMinutes: Number(ruleForm.slaMinutes || 60),
    });
    if (ok) {
      setRuleForm(emptyRuleForm);
      setNotice('Routing rule created.');
    }
  }

  async function createRequest() {
    const ok = await act('/hitl-engine/requests', 'request', {
      ruleId: requestForm.ruleId || null,
      domain: requestForm.domain || null,
      entityRef: requestForm.entityRef,
      title: requestForm.title,
      assignedRole: requestForm.assignedRole || null,
    });
    if (ok) {
      setRequestForm(emptyRequestForm);
      setNotice('Routing request created.');
    }
  }

  async function createStep() {
    const ok = await act('/hitl-engine/steps', 'step', {
      requestId: stepForm.requestId || null,
      stepOrder: Number(stepForm.stepOrder || 1),
      approverRole: stepForm.approverRole || null,
    });
    if (ok) {
      setStepForm(emptyStepForm);
      setNotice('Routing step created.');
    }
  }

  async function createDelegation() {
    const ok = await act('/hitl-engine/delegations', 'delegation', {
      delegatorRole: delegationForm.delegatorRole,
      delegateRole: delegationForm.delegateRole,
      domain: delegationForm.domain || null,
      startsAt: toIso(delegationForm.startsAt),
      endsAt: toIso(delegationForm.endsAt),
    });
    if (ok) {
      setDelegationForm(emptyDelegationForm);
      setNotice('Delegation rule created.');
    }
  }

  async function createBreach() {
    const ok = await act('/hitl-engine/breaches', 'breach', {
      requestId: breachForm.requestId || null,
      escalatedToRole: breachForm.escalatedToRole || null,
    });
    if (ok) {
      setBreachForm(emptyBreachForm);
      setNotice('SLA breach recorded.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active rules', value: String(summary.activeRules ?? 0) },
        { label: 'Pending requests', value: String(summary.pendingRequests ?? 0) },
        { label: 'Approved requests', value: String(summary.approvedRequests ?? 0) },
        { label: 'Escalated requests', value: String(summary.escalatedRequests ?? 0) },
        { label: 'Pending steps', value: String(summary.pendingSteps ?? 0) },
        { label: 'Active delegations', value: String(summary.activeDelegations ?? 0) },
        { label: 'Open breaches', value: String(summary.openBreaches ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('HITL Routing & Escalation Engine')}
        description="Human-in-the-loop routing rules, approval requests, steps, delegations, SLA breaches and audit trail."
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
            <TabsTrigger value="rules">Rules</TabsTrigger>
            <TabsTrigger value="requests">Requests</TabsTrigger>
            <TabsTrigger value="steps">Steps</TabsTrigger>
            <TabsTrigger value="delegations">Delegations</TabsTrigger>
            <TabsTrigger value="breaches">Breaches</TabsTrigger>
            <TabsTrigger value="audit">Audit</TabsTrigger>
          </TabsList>

          <TabsContent value="rules">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Rule code</TableHead>
                      <TableHead>Domain</TableHead>
                      <TableHead>Trigger</TableHead>
                      <TableHead>Approver role</TableHead>
                      <TableHead>Escalation role</TableHead>
                      <TableHead>SLA (min)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {rules.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No routing rules configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {rules.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.ruleCode}</TableCell>
                        <TableCell>{row.domain}</TableCell>
                        <TableCell>{row.triggerAction ?? '-'}</TableCell>
                        <TableCell>{row.approverRole}</TableCell>
                        <TableCell>{row.escalationRole ?? '-'}</TableCell>
                        <TableCell>{row.slaMinutes}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hitlengine:manage:rule">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `rule-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/hitl-engine/rules/${row.id}/status`,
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

              <Can anyOf="hitlengine:manage:rule">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New routing rule</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Rule code" value={ruleForm.ruleCode} onChange={(e) => setRuleForm({ ...ruleForm, ruleCode: e.target.value })} />
                      <Input label="Rule domain" value={ruleForm.domain} onChange={(e) => setRuleForm({ ...ruleForm, domain: e.target.value })} />
                      <Input label="Trigger action" value={ruleForm.triggerAction} onChange={(e) => setRuleForm({ ...ruleForm, triggerAction: e.target.value })} />
                      <Input label="Approver role" value={ruleForm.approverRole} onChange={(e) => setRuleForm({ ...ruleForm, approverRole: e.target.value })} />
                      <Input label="Escalation role" value={ruleForm.escalationRole} onChange={(e) => setRuleForm({ ...ruleForm, escalationRole: e.target.value })} />
                      <Input label="SLA minutes" value={ruleForm.slaMinutes} onChange={(e) => setRuleForm({ ...ruleForm, slaMinutes: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'rule' || !ruleForm.ruleCode.trim() || !ruleForm.domain.trim() || !ruleForm.approverRole.trim()}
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

          <TabsContent value="requests">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Title</TableHead>
                      <TableHead>Domain</TableHead>
                      <TableHead>Entity</TableHead>
                      <TableHead>Assigned role</TableHead>
                      <TableHead>Due at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {requests.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No routing requests.</TableCell>
                      </TableRow>
                    ) : null}
                    {requests.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.domain}</TableCell>
                        <TableCell>{row.entityRef}</TableCell>
                        <TableCell>{row.assignedRole ?? '-'}</TableCell>
                        <TableCell>{row.dueAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hitlengine:write:routing">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `request-${row.id}`}
                                    onClick={() =>
                                      void act(`/hitl-engine/requests/${row.id}/status`, `request-${row.id}`, { status: 'APPROVED' }, 'PATCH')
                                    }
                                  >
                                    Approve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `request-${row.id}`}
                                    onClick={() =>
                                      void act(`/hitl-engine/requests/${row.id}/status`, `request-${row.id}`, { status: 'REJECTED' }, 'PATCH')
                                    }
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

              <Can anyOf="hitlengine:write:routing">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New routing request</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Rule ID (optional)" value={requestForm.ruleId} onChange={(e) => setRequestForm({ ...requestForm, ruleId: e.target.value })} />
                      <Input label="Request domain" value={requestForm.domain} onChange={(e) => setRequestForm({ ...requestForm, domain: e.target.value })} />
                      <Input label="Entity reference" value={requestForm.entityRef} onChange={(e) => setRequestForm({ ...requestForm, entityRef: e.target.value })} />
                      <Input label="Request title" value={requestForm.title} onChange={(e) => setRequestForm({ ...requestForm, title: e.target.value })} />
                      <Input label="Assigned role" value={requestForm.assignedRole} onChange={(e) => setRequestForm({ ...requestForm, assignedRole: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'request' || !requestForm.title.trim() || !requestForm.entityRef.trim()}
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

          <TabsContent value="steps">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Request</TableHead>
                      <TableHead>Order</TableHead>
                      <TableHead>Approver role</TableHead>
                      <TableHead>Approver user</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Decided at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {steps.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No routing steps.</TableCell>
                      </TableRow>
                    ) : null}
                    {steps.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.requestId ? row.requestId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.stepOrder}</TableCell>
                        <TableCell>{row.approverRole ?? '-'}</TableCell>
                        <TableCell>{row.approverUser ? row.approverUser.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.decidedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="hitlengine:write:routing">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `step-${row.id}`}
                                    onClick={() => void act(`/hitl-engine/steps/${row.id}/status`, `step-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                  >
                                    Approve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `step-${row.id}`}
                                    onClick={() => void act(`/hitl-engine/steps/${row.id}/status`, `step-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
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

              <Can anyOf="hitlengine:write:routing">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New routing step</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Step request ID" value={stepForm.requestId} onChange={(e) => setStepForm({ ...stepForm, requestId: e.target.value })} />
                      <Input label="Step order" value={stepForm.stepOrder} onChange={(e) => setStepForm({ ...stepForm, stepOrder: e.target.value })} />
                      <Input label="Step approver role" value={stepForm.approverRole} onChange={(e) => setStepForm({ ...stepForm, approverRole: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'step'} onClick={() => void createStep()}>
                        Create step
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="delegations">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Delegator role</TableHead>
                      <TableHead>Delegate role</TableHead>
                      <TableHead>Domain</TableHead>
                      <TableHead>Starts at</TableHead>
                      <TableHead>Ends at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {delegations.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No delegation rules.</TableCell>
                      </TableRow>
                    ) : null}
                    {delegations.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.delegatorRole}</TableCell>
                        <TableCell>{row.delegateRole}</TableCell>
                        <TableCell>{row.domain ?? '-'}</TableCell>
                        <TableCell>{row.startsAt}</TableCell>
                        <TableCell>{row.endsAt}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hitlengine:write:routing">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `delegation-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/hitl-engine/delegations/${row.id}/status`,
                                  `delegation-${row.id}`,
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

              <Can anyOf="hitlengine:write:routing">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New delegation rule</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Delegator role" value={delegationForm.delegatorRole} onChange={(e) => setDelegationForm({ ...delegationForm, delegatorRole: e.target.value })} />
                      <Input label="Delegate role" value={delegationForm.delegateRole} onChange={(e) => setDelegationForm({ ...delegationForm, delegateRole: e.target.value })} />
                      <Input label="Delegation domain" value={delegationForm.domain} onChange={(e) => setDelegationForm({ ...delegationForm, domain: e.target.value })} />
                      <Input
                        label="Delegation starts at"
                        type="datetime-local"
                        value={delegationForm.startsAt}
                        onChange={(e) => setDelegationForm({ ...delegationForm, startsAt: e.target.value })}
                      />
                      <Input
                        label="Delegation ends at"
                        type="datetime-local"
                        value={delegationForm.endsAt}
                        onChange={(e) => setDelegationForm({ ...delegationForm, endsAt: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'delegation' ||
                          !delegationForm.delegatorRole.trim() ||
                          !delegationForm.delegateRole.trim() ||
                          !delegationForm.startsAt ||
                          !delegationForm.endsAt
                        }
                        onClick={() => void createDelegation()}
                      >
                        Create delegation
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="breaches">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Request</TableHead>
                      <TableHead>Breached at</TableHead>
                      <TableHead>Escalated to</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {breaches.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No SLA breaches recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {breaches.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.requestId ? row.requestId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.breachedAt}</TableCell>
                        <TableCell>{row.escalatedToRole ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hitlengine:write:routing">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'ESCALATED' && row.status !== 'RESOLVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `breach-${row.id}`}
                                  onClick={() => void act(`/hitl-engine/breaches/${row.id}/status`, `breach-${row.id}`, { status: 'ESCALATED' }, 'PATCH')}
                                >
                                  Escalate
                                </Button>
                              ) : null}
                              {row.status !== 'RESOLVED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `breach-${row.id}`}
                                  onClick={() => void act(`/hitl-engine/breaches/${row.id}/status`, `breach-${row.id}`, { status: 'RESOLVED' }, 'PATCH')}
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

              <Can anyOf="hitlengine:write:routing">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record SLA breach</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Breach request ID" value={breachForm.requestId} onChange={(e) => setBreachForm({ ...breachForm, requestId: e.target.value })} />
                      <Input label="Breach escalation role" value={breachForm.escalatedToRole} onChange={(e) => setBreachForm({ ...breachForm, escalatedToRole: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'breach'} onClick={() => void createBreach()}>
                        Create breach
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="audit">
            <ContentPanel>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Occurred at</TableHead>
                    <TableHead>Action</TableHead>
                    <TableHead>Request</TableHead>
                    <TableHead>Actor</TableHead>
                    <TableHead>Notes</TableHead>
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
                      <TableCell>{row.occurredAt}</TableCell>
                      <TableCell>{row.action}</TableCell>
                      <TableCell>{row.requestId ? row.requestId.slice(0, 8) : '-'}</TableCell>
                      <TableCell>{row.actorId ? row.actorId.slice(0, 8) : '-'}</TableCell>
                      <TableCell>{row.notes ?? '-'}</TableCell>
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
