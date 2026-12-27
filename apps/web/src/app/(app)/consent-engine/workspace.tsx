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

const REDACTION_ACTIONS = ['MASK', 'REDACT'];
const EVIDENCE_RESULTS = ['VERIFIED', 'FAILED'];
const DECISIONS = ['ALLOW', 'DENY'];

interface PurposePolicy {
  id: string;
  purposeCode: string;
  name: string;
  consentRequired: boolean;
  allowedRoles: string | null;
  retentionDays: number | null;
  status: string;
}

interface AccessDecision {
  id: string;
  patientId: string | null;
  actorId: string | null;
  purposeCode: string;
  resourceType: string;
  decision: string;
  reason: string | null;
  status: string;
  decidedAt: string | null;
}

interface RedactionRule {
  id: string;
  purposeCode: string;
  fieldPattern: string;
  action: string;
  status: string;
}

interface EvidenceCheck {
  id: string;
  consentRef: string;
  evidenceType: string;
  result: string;
  status: string;
  checkedAt: string | null;
}

interface Breach {
  id: string;
  incidentRef: string;
  severity: string;
  authorityNotified: boolean;
  status: string;
  openedAt: string | null;
  closedAt: string | null;
}

interface BreachAction {
  id: string;
  breachId: string | null;
  actionType: string;
  notes: string | null;
  status: string;
  completedAt: string | null;
}

interface EvaluateResult {
  decision: string;
  reason: string | null;
  decisionId: string | null;
  purposeCode: string;
}

interface Summary {
  activePurposePolicies: number;
  allowDecisions: number;
  denyDecisions: number;
  activeRedactionRules: number;
  verifiedEvidence: number;
  openBreaches: number;
  pendingBreachActions: number;
}

const emptyPolicyForm = {
  purposeCode: '',
  name: '',
  consentRequired: 'true',
  allowedRoles: '',
  retentionDays: '',
};
const emptyDecisionForm = { purposeCode: '', resourceType: '', decision: 'ALLOW', reason: '' };
const emptyEvaluateForm = {
  patientId: '',
  actorId: '',
  purposeCode: '',
  resourceType: '',
  hasConsent: 'false',
  roleCode: '',
};
const emptyRedactionForm = { purposeCode: '', fieldPattern: '', action: 'MASK' };
const emptyEvidenceForm = { consentRef: '', evidenceType: 'OTP', result: 'VERIFIED' };
const emptyBreachForm = { incidentRef: '', severity: 'MEDIUM' };
const emptyActionForm = { breachId: '', actionType: '', notes: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'ALLOW', 'VERIFIED', 'COMPLETED', 'CLOSED'].includes(upper)) return 'success';
  if (['INACTIVE', 'DENY', 'FAILED'].includes(upper)) return 'critical';
  if (['OPEN', 'PENDING'].includes(upper)) return 'warning';
  if (['NOTIFIED', 'LOGGED'].includes(upper)) return 'information';
  return 'neutral';
}

export function ConsentEngineWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('policies');
  const [policies, setPolicies] = useState<PurposePolicy[]>([]);
  const [decisions, setDecisions] = useState<AccessDecision[]>([]);
  const [rules, setRules] = useState<RedactionRule[]>([]);
  const [evidence, setEvidence] = useState<EvidenceCheck[]>([]);
  const [breaches, setBreaches] = useState<Breach[]>([]);
  const [actions, setActions] = useState<BreachAction[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [policyForm, setPolicyForm] = useState(emptyPolicyForm);
  const [decisionForm, setDecisionForm] = useState(emptyDecisionForm);
  const [evaluateForm, setEvaluateForm] = useState(emptyEvaluateForm);
  const [redactionForm, setRedactionForm] = useState(emptyRedactionForm);
  const [evidenceForm, setEvidenceForm] = useState(emptyEvidenceForm);
  const [breachForm, setBreachForm] = useState(emptyBreachForm);
  const [actionForm, setActionForm] = useState(emptyActionForm);

  const load = useCallback(async () => {
    try {
      const [pol, dec, red, ev, br, act, sum] = await Promise.all([
        apiFetch<PurposePolicy[]>('/consent-engine/purpose-policies').catch(() => [] as PurposePolicy[]),
        apiFetch<AccessDecision[]>('/consent-engine/decisions').catch(() => [] as AccessDecision[]),
        apiFetch<RedactionRule[]>('/consent-engine/redaction-rules').catch(() => [] as RedactionRule[]),
        apiFetch<EvidenceCheck[]>('/consent-engine/evidence-checks').catch(() => [] as EvidenceCheck[]),
        apiFetch<Breach[]>('/consent-engine/breaches').catch(() => [] as Breach[]),
        apiFetch<BreachAction[]>('/consent-engine/breach-actions').catch(() => [] as BreachAction[]),
        apiFetch<Summary>('/consent-engine/summary').catch(() => null),
      ]);
      setPolicies(Array.isArray(pol) ? pol : []);
      setDecisions(Array.isArray(dec) ? dec : []);
      setRules(Array.isArray(red) ? red : []);
      setEvidence(Array.isArray(ev) ? ev : []);
      setBreaches(Array.isArray(br) ? br : []);
      setActions(Array.isArray(act) ? act : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load consent engine workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['consentengine'], load);

  async function act(path: string, key: string, body: Record<string, unknown> = {}, method = 'POST') {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<unknown>(path, { method, body: JSON.stringify(body) });
      await load();
      return result;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
      return null;
    } finally {
      setBusy(null);
    }
  }

  async function createPolicy() {
    const ok = await act('/consent-engine/purpose-policies', 'policy', {
      purposeCode: policyForm.purposeCode,
      name: policyForm.name,
      consentRequired: policyForm.consentRequired === 'true',
      allowedRoles: policyForm.allowedRoles || null,
      retentionDays: policyForm.retentionDays ? Number(policyForm.retentionDays) : null,
    });
    if (ok) {
      setPolicyForm(emptyPolicyForm);
      setNotice('Purpose policy created.');
    }
  }

  async function createDecision() {
    const ok = await act('/consent-engine/access-decisions', 'decision', {
      purposeCode: decisionForm.purposeCode,
      resourceType: decisionForm.resourceType,
      decision: decisionForm.decision,
      reason: decisionForm.reason || null,
    });
    if (ok) {
      setDecisionForm(emptyDecisionForm);
      setNotice('Access decision logged.');
    }
  }

  async function evaluate() {
    const result = await act('/consent-engine/evaluate', 'evaluate', {
      patientId: evaluateForm.patientId || null,
      actorId: evaluateForm.actorId || null,
      purposeCode: evaluateForm.purposeCode,
      resourceType: evaluateForm.resourceType,
      hasConsent: evaluateForm.hasConsent === 'true',
      roleCode: evaluateForm.roleCode || null,
    });
    if (result) {
      const res = result as EvaluateResult;
      setNotice(`Decision: ${res.decision}${res.reason ? ` (${res.reason})` : ''}`);
    }
  }

  async function createRedaction() {
    const ok = await act('/consent-engine/redaction-rules', 'redaction', {
      purposeCode: redactionForm.purposeCode,
      fieldPattern: redactionForm.fieldPattern,
      action: redactionForm.action,
    });
    if (ok) {
      setRedactionForm(emptyRedactionForm);
      setNotice('Redaction rule created.');
    }
  }

  async function createEvidence() {
    const ok = await act('/consent-engine/evidence-checks', 'evidence', {
      consentRef: evidenceForm.consentRef,
      evidenceType: evidenceForm.evidenceType,
      result: evidenceForm.result,
    });
    if (ok) {
      setEvidenceForm(emptyEvidenceForm);
      setNotice('Evidence check recorded.');
    }
  }

  async function createBreach() {
    const ok = await act('/consent-engine/breaches', 'breach', {
      incidentRef: breachForm.incidentRef,
      severity: breachForm.severity,
    });
    if (ok) {
      setBreachForm(emptyBreachForm);
      setNotice('Breach opened.');
    }
  }

  async function createAction() {
    const ok = await act('/consent-engine/breach-actions', 'action', {
      breachId: actionForm.breachId || null,
      actionType: actionForm.actionType,
      notes: actionForm.notes || null,
    });
    if (ok) {
      setActionForm(emptyActionForm);
      setNotice('Breach action created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active purpose policies', value: String(summary.activePurposePolicies ?? 0) },
        { label: 'Allowed decisions', value: String(summary.allowDecisions ?? 0) },
        { label: 'Denied decisions', value: String(summary.denyDecisions ?? 0) },
        { label: 'Active redaction rules', value: String(summary.activeRedactionRules ?? 0) },
        { label: 'Verified evidence', value: String(summary.verifiedEvidence ?? 0) },
        { label: 'Open breaches', value: String(summary.openBreaches ?? 0) },
        { label: 'Pending breach actions', value: String(summary.pendingBreachActions ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Consent Access Enforcement Engine')}
        description="Purpose policies, access decisions, field redaction rules, consent evidence checks and breach workflows."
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
            <TabsTrigger value="policies">Purpose policies</TabsTrigger>
            <TabsTrigger value="decisions">Access decisions</TabsTrigger>
            <TabsTrigger value="redaction">Redaction rules</TabsTrigger>
            <TabsTrigger value="evidence">Evidence checks</TabsTrigger>
            <TabsTrigger value="breaches">Breaches</TabsTrigger>
            <TabsTrigger value="actions">Breach actions</TabsTrigger>
          </TabsList>

          <TabsContent value="policies">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Purpose</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Consent required</TableHead>
                      <TableHead>Allowed roles</TableHead>
                      <TableHead>Retention days</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {policies.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No purpose policies recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {policies.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.purposeCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.consentRequired ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{row.allowedRoles ?? '-'}</TableCell>
                        <TableCell>{row.retentionDays ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="consentengine:write:consent">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `policy-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/consent-engine/purpose-policies/${row.id}/status`,
                                  `policy-${row.id}`,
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

              <Can anyOf="consentengine:write:consent">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create purpose policy</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Purpose code" value={policyForm.purposeCode} onChange={(e) => setPolicyForm({ ...policyForm, purposeCode: e.target.value })} />
                      <Input label="Policy name" value={policyForm.name} onChange={(e) => setPolicyForm({ ...policyForm, name: e.target.value })} />
                      <Select label="Consent required" value={policyForm.consentRequired} onChange={(e) => setPolicyForm({ ...policyForm, consentRequired: e.target.value })}>
                        <option value="true">Yes</option>
                        <option value="false">No</option>
                      </Select>
                      <Input label="Allowed roles" value={policyForm.allowedRoles} onChange={(e) => setPolicyForm({ ...policyForm, allowedRoles: e.target.value })} />
                      <Input label="Retention days" value={policyForm.retentionDays} onChange={(e) => setPolicyForm({ ...policyForm, retentionDays: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'policy' || !policyForm.purposeCode.trim() || !policyForm.name.trim()}
                        onClick={() => void createPolicy()}
                      >
                        Create purpose policy
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="decisions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Purpose</TableHead>
                      <TableHead>Resource</TableHead>
                      <TableHead>Decision</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Decided at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {decisions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No access decisions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {decisions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.purposeCode}</TableCell>
                        <TableCell>{row.resourceType}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.decision)}>{row.decision}</Badge>
                        </TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                        <TableCell>{row.decidedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="consentengine:write:consent">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Evaluate access</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Evaluate patient ID" value={evaluateForm.patientId} onChange={(e) => setEvaluateForm({ ...evaluateForm, patientId: e.target.value })} />
                      <Input label="Evaluate actor ID" value={evaluateForm.actorId} onChange={(e) => setEvaluateForm({ ...evaluateForm, actorId: e.target.value })} />
                      <Input label="Evaluate purpose code" value={evaluateForm.purposeCode} onChange={(e) => setEvaluateForm({ ...evaluateForm, purposeCode: e.target.value })} />
                      <Input label="Evaluate resource type" value={evaluateForm.resourceType} onChange={(e) => setEvaluateForm({ ...evaluateForm, resourceType: e.target.value })} />
                      <Input label="Evaluate role code" value={evaluateForm.roleCode} onChange={(e) => setEvaluateForm({ ...evaluateForm, roleCode: e.target.value })} />
                      <Select label="Has consent" value={evaluateForm.hasConsent} onChange={(e) => setEvaluateForm({ ...evaluateForm, hasConsent: e.target.value })}>
                        <option value="false">No</option>
                        <option value="true">Yes</option>
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'evaluate' || !evaluateForm.purposeCode.trim() || !evaluateForm.resourceType.trim()}
                        onClick={() => void evaluate()}
                      >
                        Evaluate access
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>

              <Can anyOf="consentengine:write:consent">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Log access decision</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Decision purpose code" value={decisionForm.purposeCode} onChange={(e) => setDecisionForm({ ...decisionForm, purposeCode: e.target.value })} />
                      <Input label="Decision resource type" value={decisionForm.resourceType} onChange={(e) => setDecisionForm({ ...decisionForm, resourceType: e.target.value })} />
                      <Select label="Decision" value={decisionForm.decision} onChange={(e) => setDecisionForm({ ...decisionForm, decision: e.target.value })}>
                        {DECISIONS.map((d) => (
                          <option key={d} value={d}>
                            {d}
                          </option>
                        ))}
                      </Select>
                      <Input label="Decision reason" value={decisionForm.reason} onChange={(e) => setDecisionForm({ ...decisionForm, reason: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'decision' || !decisionForm.purposeCode.trim() || !decisionForm.resourceType.trim()}
                        onClick={() => void createDecision()}
                      >
                        Log access decision
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="redaction">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Purpose</TableHead>
                      <TableHead>Field pattern</TableHead>
                      <TableHead>Action</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {rules.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No redaction rules recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {rules.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.purposeCode}</TableCell>
                        <TableCell>{row.fieldPattern}</TableCell>
                        <TableCell>{row.action}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="consentengine:write:consent">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `redaction-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/consent-engine/redaction-rules/${row.id}/status`,
                                  `redaction-${row.id}`,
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

              <Can anyOf="consentengine:write:consent">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create redaction rule</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Redaction purpose code" value={redactionForm.purposeCode} onChange={(e) => setRedactionForm({ ...redactionForm, purposeCode: e.target.value })} />
                      <Input label="Field pattern" value={redactionForm.fieldPattern} onChange={(e) => setRedactionForm({ ...redactionForm, fieldPattern: e.target.value })} />
                      <Select label="Redaction action" value={redactionForm.action} onChange={(e) => setRedactionForm({ ...redactionForm, action: e.target.value })}>
                        {REDACTION_ACTIONS.map((a) => (
                          <option key={a} value={a}>
                            {a}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'redaction' || !redactionForm.purposeCode.trim() || !redactionForm.fieldPattern.trim()}
                        onClick={() => void createRedaction()}
                      >
                        Create redaction rule
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="evidence">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Consent ref</TableHead>
                      <TableHead>Evidence type</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Checked at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {evidence.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No evidence checks recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {evidence.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.consentRef}</TableCell>
                        <TableCell>{row.evidenceType}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.result)}>{row.result}</Badge>
                        </TableCell>
                        <TableCell>{row.checkedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="consentengine:write:consent">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record evidence check</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Consent reference" value={evidenceForm.consentRef} onChange={(e) => setEvidenceForm({ ...evidenceForm, consentRef: e.target.value })} />
                      <Input label="Evidence type" value={evidenceForm.evidenceType} onChange={(e) => setEvidenceForm({ ...evidenceForm, evidenceType: e.target.value })} />
                      <Select label="Evidence result" value={evidenceForm.result} onChange={(e) => setEvidenceForm({ ...evidenceForm, result: e.target.value })}>
                        {EVIDENCE_RESULTS.map((r) => (
                          <option key={r} value={r}>
                            {r}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'evidence' || !evidenceForm.consentRef.trim() || !evidenceForm.evidenceType.trim()}
                        onClick={() => void createEvidence()}
                      >
                        Create evidence check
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
                      <TableHead>Incident ref</TableHead>
                      <TableHead>Severity</TableHead>
                      <TableHead>Authority notified</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Opened at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {breaches.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No breach workflows recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {breaches.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.incidentRef}</TableCell>
                        <TableCell>{row.severity}</TableCell>
                        <TableCell>{row.authorityNotified ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.openedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="consentengine:manage:breach">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `breach-${row.id}`}
                                  onClick={() =>
                                    void act(`/consent-engine/breaches/${row.id}/status`, `breach-${row.id}`, { status: 'NOTIFIED' }, 'PATCH')
                                  }
                                >
                                  Notify authority
                                </Button>
                              ) : null}
                              {row.status !== 'CLOSED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `breach-${row.id}`}
                                  onClick={() =>
                                    void act(`/consent-engine/breaches/${row.id}/status`, `breach-${row.id}`, { status: 'CLOSED' }, 'PATCH')
                                  }
                                >
                                  Close breach
                                </Button>
                              ) : (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `breach-${row.id}`}
                                  onClick={() =>
                                    void act(`/consent-engine/breaches/${row.id}/status`, `breach-${row.id}`, { status: 'OPEN' }, 'PATCH')
                                  }
                                >
                                  Reopen breach
                                </Button>
                              )}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="consentengine:manage:breach">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Open breach</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Incident reference" value={breachForm.incidentRef} onChange={(e) => setBreachForm({ ...breachForm, incidentRef: e.target.value })} />
                      <Input label="Severity" value={breachForm.severity} onChange={(e) => setBreachForm({ ...breachForm, severity: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'breach' || !breachForm.incidentRef.trim() || !breachForm.severity.trim()}
                        onClick={() => void createBreach()}
                      >
                        Open breach
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="actions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Breach</TableHead>
                      <TableHead>Action type</TableHead>
                      <TableHead>Notes</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {actions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No breach actions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {actions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.breachId ? row.breachId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.actionType}</TableCell>
                        <TableCell>{row.notes ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="consentengine:manage:breach">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `action-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/consent-engine/breach-actions/${row.id}/status`,
                                  `action-${row.id}`,
                                  { status: row.status === 'PENDING' ? 'COMPLETED' : 'PENDING' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'PENDING' ? 'Complete action' : 'Reopen action'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="consentengine:manage:breach">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create breach action</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Breach ID" value={actionForm.breachId} onChange={(e) => setActionForm({ ...actionForm, breachId: e.target.value })} />
                      <Input label="Action type" value={actionForm.actionType} onChange={(e) => setActionForm({ ...actionForm, actionType: e.target.value })} />
                      <Input label="Action notes" value={actionForm.notes} onChange={(e) => setActionForm({ ...actionForm, notes: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'action' || !actionForm.actionType.trim()}
                        onClick={() => void createAction()}
                      >
                        Create breach action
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
