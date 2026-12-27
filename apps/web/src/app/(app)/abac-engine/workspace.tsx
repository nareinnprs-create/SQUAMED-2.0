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

interface Policy {
  id: string;
  policyCode: string;
  roleCode: string;
  resourceType: string;
  departmentScope: string | null;
  locationScope: string | null;
  encounterScope: string | null;
  action: string;
  status: string;
}

interface ScopeAssignment {
  id: string;
  userId: string | null;
  roleCode: string | null;
  department: string | null;
  location: string | null;
  status: string;
}

interface AccessCheck {
  id: string;
  userId: string | null;
  roleCode: string | null;
  resourceType: string;
  resourceId: string | null;
  department: string | null;
  location: string | null;
  encounterId: string | null;
  decision: string;
  reason: string | null;
  checkedAt: string | null;
  status: string;
}

interface BreakGlassGrant {
  id: string;
  userId: string | null;
  patientId: string | null;
  reason: string | null;
  approvedBy: string | null;
  status: string;
  expiresAt: string | null;
}

interface BreakGlassReview {
  id: string;
  grantId: string;
  reviewerId: string | null;
  outcome: string | null;
  status: string;
  reviewedAt: string | null;
}

interface SessionPolicy {
  id: string;
  roleCode: string;
  maxIdleMinutes: number;
  mfaRequired: boolean;
  status: string;
}

interface Summary {
  activePolicies: number;
  activeAssignments: number;
  allowedChecks: number;
  deniedChecks: number;
  pendingBreakGlass: number;
  approvedBreakGlass: number;
  pendingReviews: number;
  activeSessionPolicies: number;
}

const emptyPolicyForm = {
  policyCode: '',
  roleCode: '',
  resourceType: '',
  departmentScope: '',
  locationScope: '',
  encounterScope: '',
  action: 'ALLOW',
};
const emptyAssignmentForm = { userId: '', roleCode: '', department: '', location: '' };
const emptyEvalForm = {
  userId: '',
  roleCode: '',
  resourceType: '',
  resourceId: '',
  department: '',
  location: '',
  encounterId: '',
};
const emptyBreakGlassForm = { userId: '', patientId: '', reason: '' };
const emptyReviewForm = { grantId: '', reviewerId: '', outcome: '' };
const emptySessionForm = { roleCode: '', maxIdleMinutes: '30', mfaRequired: false };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'APPROVED', 'ALLOW', 'LOGGED'].includes(upper)) return 'success';
  if (['INACTIVE', 'DENY', 'REJECTED', 'EXPIRED'].includes(upper)) return 'critical';
  if (['REQUESTED', 'PENDING'].includes(upper)) return 'warning';
  if (['ESCALATED'].includes(upper)) return 'information';
  return 'neutral';
}

export function AbacEngineWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('policies');
  const [policies, setPolicies] = useState<Policy[]>([]);
  const [assignments, setAssignments] = useState<ScopeAssignment[]>([]);
  const [checks, setChecks] = useState<AccessCheck[]>([]);
  const [grants, setGrants] = useState<BreakGlassGrant[]>([]);
  const [reviews, setReviews] = useState<BreakGlassReview[]>([]);
  const [sessionPolicies, setSessionPolicies] = useState<SessionPolicy[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [policyForm, setPolicyForm] = useState(emptyPolicyForm);
  const [assignmentForm, setAssignmentForm] = useState(emptyAssignmentForm);
  const [evalForm, setEvalForm] = useState(emptyEvalForm);
  const [breakGlassForm, setBreakGlassForm] = useState(emptyBreakGlassForm);
  const [approverId, setApproverId] = useState('');
  const [reviewForm, setReviewForm] = useState(emptyReviewForm);
  const [sessionForm, setSessionForm] = useState(emptySessionForm);

  const load = useCallback(async () => {
    try {
      const [pol, asg, chk, bg, rev, ses, sum] = await Promise.all([
        apiFetch<Policy[]>('/abac-engine/policies').catch(() => [] as Policy[]),
        apiFetch<ScopeAssignment[]>('/abac-engine/assignments').catch(() => [] as ScopeAssignment[]),
        apiFetch<AccessCheck[]>('/abac-engine/checks').catch(() => [] as AccessCheck[]),
        apiFetch<BreakGlassGrant[]>('/abac-engine/break-glass').catch(() => [] as BreakGlassGrant[]),
        apiFetch<BreakGlassReview[]>('/abac-engine/break-glass-reviews').catch(() => [] as BreakGlassReview[]),
        apiFetch<SessionPolicy[]>('/abac-engine/session-policies').catch(() => [] as SessionPolicy[]),
        apiFetch<Summary>('/abac-engine/summary').catch(() => null),
      ]);
      setPolicies(Array.isArray(pol) ? pol : []);
      setAssignments(Array.isArray(asg) ? asg : []);
      setChecks(Array.isArray(chk) ? chk : []);
      setGrants(Array.isArray(bg) ? bg : []);
      setReviews(Array.isArray(rev) ? rev : []);
      setSessionPolicies(Array.isArray(ses) ? ses : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load ABAC workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['abacengine'], load);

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

  async function createPolicy() {
    const ok = await act('/abac-engine/policies', 'policy', {
      policyCode: policyForm.policyCode,
      roleCode: policyForm.roleCode,
      resourceType: policyForm.resourceType,
      departmentScope: policyForm.departmentScope || null,
      locationScope: policyForm.locationScope || null,
      encounterScope: policyForm.encounterScope || null,
      action: policyForm.action,
    });
    if (ok) {
      setPolicyForm(emptyPolicyForm);
      setNotice('Policy created.');
    }
  }

  async function createAssignment() {
    const ok = await act('/abac-engine/assignments', 'assignment', {
      userId: assignmentForm.userId.trim() || null,
      roleCode: assignmentForm.roleCode || null,
      department: assignmentForm.department || null,
      location: assignmentForm.location || null,
    });
    if (ok) {
      setAssignmentForm(emptyAssignmentForm);
      setNotice('Scope assignment created.');
    }
  }

  async function evaluate() {
    setBusy('evaluate');
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<AccessCheck>('/abac-engine/evaluate', {
        method: 'POST',
        body: JSON.stringify({
          userId: evalForm.userId.trim() || null,
          roleCode: evalForm.roleCode,
          resourceType: evalForm.resourceType,
          resourceId: evalForm.resourceId || null,
          department: evalForm.department || null,
          location: evalForm.location || null,
          encounterId: evalForm.encounterId.trim() || null,
        }),
      });
      await load();
      setNotice(`Access decision: ${result.decision}${result.reason ? ` (${result.reason})` : ''}`);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
    } finally {
      setBusy(null);
    }
  }

  async function createBreakGlass() {
    const ok = await act('/abac-engine/break-glass', 'breakglass', {
      userId: breakGlassForm.userId.trim() || null,
      patientId: breakGlassForm.patientId.trim() || null,
      reason: breakGlassForm.reason || null,
    });
    if (ok) {
      setBreakGlassForm(emptyBreakGlassForm);
      setNotice('Break-glass request created.');
    }
  }

  async function createReview() {
    const ok = await act('/abac-engine/break-glass-reviews', 'review', {
      grantId: reviewForm.grantId.trim() || null,
      reviewerId: reviewForm.reviewerId.trim() || null,
      outcome: reviewForm.outcome || null,
    });
    if (ok) {
      setReviewForm(emptyReviewForm);
      setNotice('Break-glass review created.');
    }
  }

  async function createSessionPolicy() {
    const ok = await act('/abac-engine/session-policies', 'session', {
      roleCode: sessionForm.roleCode,
      maxIdleMinutes: Number(sessionForm.maxIdleMinutes),
      mfaRequired: sessionForm.mfaRequired,
    });
    if (ok) {
      setSessionForm(emptySessionForm);
      setNotice('Session policy created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active policies', value: String(summary.activePolicies ?? 0) },
        { label: 'Active assignments', value: String(summary.activeAssignments ?? 0) },
        { label: 'Allowed checks', value: String(summary.allowedChecks ?? 0) },
        { label: 'Denied checks', value: String(summary.deniedChecks ?? 0) },
        { label: 'Pending break-glass', value: String(summary.pendingBreakGlass ?? 0) },
        { label: 'Approved break-glass', value: String(summary.approvedBreakGlass ?? 0) },
        { label: 'Pending reviews', value: String(summary.pendingReviews ?? 0) },
        { label: 'Active session policies', value: String(summary.activeSessionPolicies ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('ABAC Scope & Break-Glass Engine')}
        description="Attribute-based policies with department, location and encounter scope, access check audit, break-glass grants and session policies."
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
            <TabsTrigger value="policies">Policies</TabsTrigger>
            <TabsTrigger value="assignments">Assignments</TabsTrigger>
            <TabsTrigger value="checks">Access checks</TabsTrigger>
            <TabsTrigger value="break-glass">Break-glass</TabsTrigger>
            <TabsTrigger value="reviews">Break-glass reviews</TabsTrigger>
            <TabsTrigger value="session-policies">Session policies</TabsTrigger>
          </TabsList>

          <TabsContent value="policies">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Policy code</TableHead>
                      <TableHead>Role</TableHead>
                      <TableHead>Resource</TableHead>
                      <TableHead>Department scope</TableHead>
                      <TableHead>Location scope</TableHead>
                      <TableHead>Encounter scope</TableHead>
                      <TableHead>Action</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {policies.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={9}>No ABAC policies configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {policies.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.policyCode}</TableCell>
                        <TableCell>{row.roleCode}</TableCell>
                        <TableCell>{row.resourceType}</TableCell>
                        <TableCell>{row.departmentScope ?? 'Any'}</TableCell>
                        <TableCell>{row.locationScope ?? 'Any'}</TableCell>
                        <TableCell>{row.encounterScope ?? 'Any'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.action)}>{row.action}</Badge>
                        </TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="abacengine:write:abac">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `policy-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/abac-engine/policies/${row.id}/status`,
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

              <Can anyOf="abacengine:write:abac">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New policy</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Policy code" value={policyForm.policyCode} onChange={(e) => setPolicyForm({ ...policyForm, policyCode: e.target.value })} />
                      <Input label="Policy role" value={policyForm.roleCode} onChange={(e) => setPolicyForm({ ...policyForm, roleCode: e.target.value })} />
                      <Input label="Policy resource type" value={policyForm.resourceType} onChange={(e) => setPolicyForm({ ...policyForm, resourceType: e.target.value })} />
                      <Input label="Department scope" value={policyForm.departmentScope} onChange={(e) => setPolicyForm({ ...policyForm, departmentScope: e.target.value })} />
                      <Input label="Location scope" value={policyForm.locationScope} onChange={(e) => setPolicyForm({ ...policyForm, locationScope: e.target.value })} />
                      <Input label="Encounter scope" value={policyForm.encounterScope} onChange={(e) => setPolicyForm({ ...policyForm, encounterScope: e.target.value })} />
                      <Select label="Policy action" value={policyForm.action} onChange={(e) => setPolicyForm({ ...policyForm, action: e.target.value })}>
                        <option value="ALLOW">ALLOW</option>
                        <option value="DENY">DENY</option>
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'policy' ||
                          !policyForm.policyCode.trim() ||
                          !policyForm.roleCode.trim() ||
                          !policyForm.resourceType.trim()
                        }
                        onClick={() => void createPolicy()}
                      >
                        Create policy
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="assignments">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>User</TableHead>
                      <TableHead>Role</TableHead>
                      <TableHead>Department</TableHead>
                      <TableHead>Location</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {assignments.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No scope assignments configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {assignments.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.roleCode ?? '-'}</TableCell>
                        <TableCell>{row.department ?? '-'}</TableCell>
                        <TableCell>{row.location ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="abacengine:write:abac">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `assignment-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/abac-engine/assignments/${row.id}/status`,
                                  `assignment-${row.id}`,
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

              <Can anyOf="abacengine:write:abac">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New scope assignment</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Assignment user ID" value={assignmentForm.userId} onChange={(e) => setAssignmentForm({ ...assignmentForm, userId: e.target.value })} />
                      <Input label="Assignment role" value={assignmentForm.roleCode} onChange={(e) => setAssignmentForm({ ...assignmentForm, roleCode: e.target.value })} />
                      <Input label="Assignment department" value={assignmentForm.department} onChange={(e) => setAssignmentForm({ ...assignmentForm, department: e.target.value })} />
                      <Input label="Assignment location" value={assignmentForm.location} onChange={(e) => setAssignmentForm({ ...assignmentForm, location: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'assignment' ||
                          !assignmentForm.userId.trim() &&
                            !assignmentForm.roleCode.trim() &&
                            !assignmentForm.department.trim() &&
                            !assignmentForm.location.trim()
                        }
                        onClick={() => void createAssignment()}
                      >
                        Create assignment
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="checks">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Checked at</TableHead>
                      <TableHead>User</TableHead>
                      <TableHead>Role</TableHead>
                      <TableHead>Resource</TableHead>
                      <TableHead>Department</TableHead>
                      <TableHead>Location</TableHead>
                      <TableHead>Decision</TableHead>
                      <TableHead>Reason</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {checks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No access checks recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {checks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.checkedAt ?? '-'}</TableCell>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.roleCode ?? '-'}</TableCell>
                        <TableCell>{row.resourceType}{row.resourceId ? ` / ${row.resourceId}` : ''}</TableCell>
                        <TableCell>{row.department ?? '-'}</TableCell>
                        <TableCell>{row.location ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.decision)}>{row.decision}</Badge>
                        </TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="abacengine:write:abac">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Evaluate access</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Check user ID" value={evalForm.userId} onChange={(e) => setEvalForm({ ...evalForm, userId: e.target.value })} />
                      <Input label="Check role" value={evalForm.roleCode} onChange={(e) => setEvalForm({ ...evalForm, roleCode: e.target.value })} />
                      <Input label="Check resource type" value={evalForm.resourceType} onChange={(e) => setEvalForm({ ...evalForm, resourceType: e.target.value })} />
                      <Input label="Check resource ID" value={evalForm.resourceId} onChange={(e) => setEvalForm({ ...evalForm, resourceId: e.target.value })} />
                      <Input label="Check department" value={evalForm.department} onChange={(e) => setEvalForm({ ...evalForm, department: e.target.value })} />
                      <Input label="Check location" value={evalForm.location} onChange={(e) => setEvalForm({ ...evalForm, location: e.target.value })} />
                      <Input label="Check encounter ID" value={evalForm.encounterId} onChange={(e) => setEvalForm({ ...evalForm, encounterId: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'evaluate' || !evalForm.roleCode.trim() || !evalForm.resourceType.trim()}
                        onClick={() => void evaluate()}
                      >
                        Evaluate access
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="break-glass">
            <Stack gap={16}>
              <Can anyOf="abacengine:manage:breakglass">
                <ContentPanel>
                  <Input label="Break-glass approver ID" value={approverId} onChange={(e) => setApproverId(e.target.value)} />
                </ContentPanel>
              </Can>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>User</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Approved by</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Expires at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {grants.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No break-glass requests.</TableCell>
                      </TableRow>
                    ) : null}
                    {grants.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                        <TableCell>{row.approvedBy ? row.approvedBy.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.expiresAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="abacengine:manage:breakglass">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REQUESTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `bg-${row.id}` || !approverId.trim()}
                                    onClick={() =>
                                      void act(
                                        `/abac-engine/break-glass/${row.id}/status`,
                                        `bg-${row.id}`,
                                        { status: 'APPROVED', approvedBy: approverId.trim() },
                                        'PATCH',
                                      )
                                    }
                                  >
                                    Approve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `bg-${row.id}`}
                                    onClick={() =>
                                      void act(
                                        `/abac-engine/break-glass/${row.id}/status`,
                                        `bg-${row.id}`,
                                        { status: 'REJECTED' },
                                        'PATCH',
                                      )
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
                                  disabled={busy === `bg-${row.id}`}
                                  onClick={() =>
                                    void act(
                                      `/abac-engine/break-glass/${row.id}/status`,
                                      `bg-${row.id}`,
                                      { status: 'EXPIRED' },
                                      'PATCH',
                                    )
                                  }
                                >
                                  Mark expired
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

              <Can anyOf="abacengine:manage:breakglass">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Request break-glass</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Break-glass user ID" value={breakGlassForm.userId} onChange={(e) => setBreakGlassForm({ ...breakGlassForm, userId: e.target.value })} />
                      <Input label="Break-glass patient ID" value={breakGlassForm.patientId} onChange={(e) => setBreakGlassForm({ ...breakGlassForm, patientId: e.target.value })} />
                    </div>
                    <Textarea label="Break-glass reason" value={breakGlassForm.reason} onChange={(e) => setBreakGlassForm({ ...breakGlassForm, reason: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'breakglass' || !breakGlassForm.userId.trim() || !breakGlassForm.reason.trim()}
                        onClick={() => void createBreakGlass()}
                      >
                        Request break-glass
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="reviews">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Grant</TableHead>
                      <TableHead>Reviewer</TableHead>
                      <TableHead>Outcome</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Reviewed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {reviews.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No break-glass reviews.</TableCell>
                      </TableRow>
                    ) : null}
                    {reviews.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.grantId.slice(0, 8)}</TableCell>
                        <TableCell>{row.reviewerId ? row.reviewerId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.outcome ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.reviewedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="abacengine:manage:breakglass">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `review-${row.id}`}
                                    onClick={() =>
                                      void act(
                                        `/abac-engine/break-glass-reviews/${row.id}/status`,
                                        `review-${row.id}`,
                                        { status: 'APPROVED' },
                                        'PATCH',
                                      )
                                    }
                                  >
                                    Approve review
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `review-${row.id}`}
                                    onClick={() =>
                                      void act(
                                        `/abac-engine/break-glass-reviews/${row.id}/status`,
                                        `review-${row.id}`,
                                        { status: 'ESCALATED' },
                                        'PATCH',
                                      )
                                    }
                                  >
                                    Escalate review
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

              <Can anyOf="abacengine:manage:breakglass">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New break-glass review</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Review grant ID" value={reviewForm.grantId} onChange={(e) => setReviewForm({ ...reviewForm, grantId: e.target.value })} />
                      <Input label="Review reviewer ID" value={reviewForm.reviewerId} onChange={(e) => setReviewForm({ ...reviewForm, reviewerId: e.target.value })} />
                      <Input label="Review outcome" value={reviewForm.outcome} onChange={(e) => setReviewForm({ ...reviewForm, outcome: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'review' || !reviewForm.grantId.trim()}
                        onClick={() => void createReview()}
                      >
                        Create review
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="session-policies">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Role</TableHead>
                      <TableHead>Max idle (minutes)</TableHead>
                      <TableHead>MFA required</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {sessionPolicies.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No session policies configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {sessionPolicies.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.roleCode}</TableCell>
                        <TableCell>{row.maxIdleMinutes}</TableCell>
                        <TableCell>{row.mfaRequired ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="abacengine:write:abac">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `session-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/abac-engine/session-policies/${row.id}/status`,
                                  `session-${row.id}`,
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

              <Can anyOf="abacengine:write:abac">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New session policy</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Session role" value={sessionForm.roleCode} onChange={(e) => setSessionForm({ ...sessionForm, roleCode: e.target.value })} />
                      <Input label="Max idle minutes" value={sessionForm.maxIdleMinutes} onChange={(e) => setSessionForm({ ...sessionForm, maxIdleMinutes: e.target.value })} />
                    </div>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input
                        type="checkbox"
                        checked={sessionForm.mfaRequired}
                        onChange={(e) => setSessionForm({ ...sessionForm, mfaRequired: e.target.checked })}
                      />
                      Require MFA
                    </label>
                    <div>
                      <Button
                        disabled={busy === 'session' || !sessionForm.roleCode.trim() || !sessionForm.maxIdleMinutes.trim()}
                        onClick={() => void createSessionPolicy()}
                      >
                        Create session policy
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
