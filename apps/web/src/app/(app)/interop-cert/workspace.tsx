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

const PROTOCOLS = ['FHIR', 'HL7V2', 'DICOM', 'API', 'SFTP'];
const DIRECTIONS = ['INBOUND', 'OUTBOUND', 'BIDIRECTIONAL'];
const CREDENTIAL_TYPES = ['API_KEY', 'OAUTH', 'SFTP', 'CLIENT_CERT'];
const TEST_ENVIRONMENTS = ['SANDBOX', 'UAT', 'PROD'];
const TEST_RESULTS = ['PASS', 'FAIL'];

interface InterfaceRow {
  id: string;
  interfaceCode: string;
  interfaceName: string;
  protocol: string;
  direction: string;
  owner: string | null;
  status: string;
}

interface CredentialRow {
  id: string;
  interfaceId: string | null;
  credentialType: string;
  vaultRef: string | null;
  expiresAt: string | null;
  status: string;
}

interface ChecklistRow {
  id: string;
  interfaceId: string | null;
  checklistItem: string;
  status: string;
  verifiedBy: string | null;
  verifiedAt: string | null;
}

interface TestRow {
  id: string;
  interfaceId: string | null;
  testName: string;
  environment: string;
  result: string;
  status: string;
  executedAt: string | null;
  evidenceRef: string | null;
}

interface CertificationRow {
  id: string;
  interfaceCode: string;
  certificationType: string;
  certificateRef: string | null;
  validUntil: string | null;
  status: string;
  certifiedAt: string | null;
}

interface ReplayRow {
  id: string;
  interfaceCode: string;
  messageRef: string;
  status: string;
  requestedAt: string | null;
  completedAt: string | null;
  notes: string | null;
}

interface ReconciliationRow {
  id: string;
  interfaceCode: string;
  period: string;
  sentCount: number;
  receivedCount: number;
  mismatchCount: number;
  status: string;
  reconciledAt: string | null;
}

interface RateLimitRow {
  id: string;
  interfaceCode: string;
  limitPerMinute: number;
  status: string;
}

interface Summary {
  totalInterfaces: number;
  activeInterfaces: number;
  activeCredentials: number;
  pendingChecklists: number;
  failedTests: number;
  certifiedAdapters: number;
  queuedReplays: number;
  reconciliationMismatches: number;
  activeRateLimits: number;
}

const emptyInterfaceForm = { interfaceCode: '', interfaceName: '', protocol: 'FHIR', direction: 'INBOUND', owner: '' };
const emptyCredentialForm = { interfaceId: '', credentialType: 'API_KEY', vaultRef: '', expiresAt: '' };
const emptyChecklistForm = { interfaceId: '', checklistItem: '' };
const emptyTestForm = { interfaceId: '', testName: '', environment: 'SANDBOX', result: 'PASS', evidenceRef: '' };
const emptyCertificationForm = { interfaceCode: '', certificationType: '', certificateRef: '', validUntil: '' };
const emptyReplayForm = { interfaceCode: '', messageRef: '', notes: '' };
const emptyReconciliationForm = { interfaceCode: '', period: '', sentCount: '0', receivedCount: '0', mismatchCount: '0' };
const emptyRateLimitForm = { interfaceCode: '', limitPerMinute: '60' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'COMPLETED', 'PASS', 'VERIFIED', 'CERTIFIED', 'MATCHED', 'RECONCILED'].includes(upper)) return 'success';
  if (['FAILED', 'FAIL', 'REVOKED', 'EXPIRED', 'MISMATCH'].includes(upper)) return 'critical';
  if (['PENDING', 'PLANNED', 'QUEUED', 'EXPIRING'].includes(upper)) return 'warning';
  if (['RUNNING'].includes(upper)) return 'information';
  return 'neutral';
}

function shortId(value: string | null | undefined): string {
  return value ? value.slice(0, 8) : '-';
}

export function InteropCertWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('interfaces');
  const [interfaces, setInterfaces] = useState<InterfaceRow[]>([]);
  const [credentials, setCredentials] = useState<CredentialRow[]>([]);
  const [checklists, setChecklists] = useState<ChecklistRow[]>([]);
  const [tests, setTests] = useState<TestRow[]>([]);
  const [certifications, setCertifications] = useState<CertificationRow[]>([]);
  const [replays, setReplays] = useState<ReplayRow[]>([]);
  const [reconciliations, setReconciliations] = useState<ReconciliationRow[]>([]);
  const [rateLimits, setRateLimits] = useState<RateLimitRow[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [interfaceForm, setInterfaceForm] = useState(emptyInterfaceForm);
  const [credentialForm, setCredentialForm] = useState(emptyCredentialForm);
  const [checklistForm, setChecklistForm] = useState(emptyChecklistForm);
  const [testForm, setTestForm] = useState(emptyTestForm);
  const [certificationForm, setCertificationForm] = useState(emptyCertificationForm);
  const [replayForm, setReplayForm] = useState(emptyReplayForm);
  const [reconciliationForm, setReconciliationForm] = useState(emptyReconciliationForm);
  const [rateLimitForm, setRateLimitForm] = useState(emptyRateLimitForm);

  const load = useCallback(async () => {
    try {
      const [ifc, cred, chk, tst, cert, rep, rec, rl, sum] = await Promise.all([
        apiFetch<InterfaceRow[]>('/interop-cert/interfaces').catch(() => [] as InterfaceRow[]),
        apiFetch<CredentialRow[]>('/interop-cert/credentials').catch(() => [] as CredentialRow[]),
        apiFetch<ChecklistRow[]>('/interop-cert/checklists').catch(() => [] as ChecklistRow[]),
        apiFetch<TestRow[]>('/interop-cert/tests').catch(() => [] as TestRow[]),
        apiFetch<CertificationRow[]>('/interop-cert/certifications').catch(() => [] as CertificationRow[]),
        apiFetch<ReplayRow[]>('/interop-cert/replays').catch(() => [] as ReplayRow[]),
        apiFetch<ReconciliationRow[]>('/interop-cert/reconciliations').catch(() => [] as ReconciliationRow[]),
        apiFetch<RateLimitRow[]>('/interop-cert/rate-limits').catch(() => [] as RateLimitRow[]),
        apiFetch<Summary>('/interop-cert/summary').catch(() => null),
      ]);
      setInterfaces(Array.isArray(ifc) ? ifc : []);
      setCredentials(Array.isArray(cred) ? cred : []);
      setChecklists(Array.isArray(chk) ? chk : []);
      setTests(Array.isArray(tst) ? tst : []);
      setCertifications(Array.isArray(cert) ? cert : []);
      setReplays(Array.isArray(rep) ? rep : []);
      setReconciliations(Array.isArray(rec) ? rec : []);
      setRateLimits(Array.isArray(rl) ? rl : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load interop certification workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['interopcert'], load);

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

  async function createInterface() {
    const ok = await act('/interop-cert/interfaces', 'interface', {
      interfaceCode: interfaceForm.interfaceCode,
      interfaceName: interfaceForm.interfaceName,
      protocol: interfaceForm.protocol,
      direction: interfaceForm.direction,
      owner: interfaceForm.owner || null,
    });
    if (ok) {
      setInterfaceForm(emptyInterfaceForm);
      setNotice('Interface saved.');
    }
  }

  async function createCredential() {
    const ok = await act('/interop-cert/credentials', 'credential', {
      interfaceId: credentialForm.interfaceId || null,
      credentialType: credentialForm.credentialType,
      vaultRef: credentialForm.vaultRef || null,
      expiresAt: credentialForm.expiresAt || null,
    });
    if (ok) {
      setCredentialForm(emptyCredentialForm);
      setNotice('Credential reference saved.');
    }
  }

  async function createChecklist() {
    const ok = await act('/interop-cert/checklists', 'checklist', {
      interfaceId: checklistForm.interfaceId || null,
      checklistItem: checklistForm.checklistItem,
    });
    if (ok) {
      setChecklistForm(emptyChecklistForm);
      setNotice('Checklist item saved.');
    }
  }

  async function createTest() {
    const ok = await act('/interop-cert/tests', 'test', {
      interfaceId: testForm.interfaceId || null,
      testName: testForm.testName,
      environment: testForm.environment,
      result: testForm.result,
      evidenceRef: testForm.evidenceRef || null,
    });
    if (ok) {
      setTestForm(emptyTestForm);
      setNotice('Certification test recorded.');
    }
  }

  async function createCertification() {
    const ok = await act('/interop-cert/certifications', 'certification', {
      interfaceCode: certificationForm.interfaceCode,
      certificationType: certificationForm.certificationType,
      certificateRef: certificationForm.certificateRef || null,
      validUntil: certificationForm.validUntil || null,
    });
    if (ok) {
      setCertificationForm(emptyCertificationForm);
      setNotice('Adapter certification saved.');
    }
  }

  async function createReplay() {
    const ok = await act('/interop-cert/replays', 'replay', {
      interfaceCode: replayForm.interfaceCode,
      messageRef: replayForm.messageRef,
      notes: replayForm.notes || null,
    });
    if (ok) {
      setReplayForm(emptyReplayForm);
      setNotice('Message replay queued.');
    }
  }

  async function createReconciliation() {
    const ok = await act('/interop-cert/reconciliations', 'reconciliation', {
      interfaceCode: reconciliationForm.interfaceCode,
      period: reconciliationForm.period,
      sentCount: Number(reconciliationForm.sentCount || 0),
      receivedCount: Number(reconciliationForm.receivedCount || 0),
      mismatchCount: Number(reconciliationForm.mismatchCount || 0),
    });
    if (ok) {
      setReconciliationForm(emptyReconciliationForm);
      setNotice('Reconciliation record saved.');
    }
  }

  async function createRateLimit() {
    const ok = await act('/interop-cert/rate-limits', 'rate-limit', {
      interfaceCode: rateLimitForm.interfaceCode,
      limitPerMinute: Number(rateLimitForm.limitPerMinute || 0),
    });
    if (ok) {
      setRateLimitForm(emptyRateLimitForm);
      setNotice('Rate limit policy saved.');
    }
  }

  const cards = summary
    ? [
        { label: 'Total interfaces', value: String(summary.totalInterfaces ?? 0) },
        { label: 'Active interfaces', value: String(summary.activeInterfaces ?? 0) },
        { label: 'Active credentials', value: String(summary.activeCredentials ?? 0) },
        { label: 'Pending checklists', value: String(summary.pendingChecklists ?? 0) },
        { label: 'Failed tests', value: String(summary.failedTests ?? 0) },
        { label: 'Certified adapters', value: String(summary.certifiedAdapters ?? 0) },
        { label: 'Queued replays', value: String(summary.queuedReplays ?? 0) },
        { label: 'Reconciliation mismatches', value: String(summary.reconciliationMismatches ?? 0) },
        { label: 'Active rate limits', value: String(summary.activeRateLimits ?? 0) },
      ]
    : [];

  const formGrid = { display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 } as const;

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Interop Certification & Interface Hub')}
        description="Interface inventory, credential vault references, certification checklists and tests, adapter certifications, message replays, reconciliations and rate limits."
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
            <TabsTrigger value="interfaces">Interfaces</TabsTrigger>
            <TabsTrigger value="credentials">Credentials</TabsTrigger>
            <TabsTrigger value="checklists">Checklists</TabsTrigger>
            <TabsTrigger value="tests">Tests</TabsTrigger>
            <TabsTrigger value="certifications">Certifications</TabsTrigger>
            <TabsTrigger value="replays">Replays</TabsTrigger>
            <TabsTrigger value="reconciliations">Reconciliations</TabsTrigger>
            <TabsTrigger value="rate-limits">Rate limits</TabsTrigger>
          </TabsList>

          <TabsContent value="interfaces">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Protocol</TableHead>
                      <TableHead>Direction</TableHead>
                      <TableHead>Owner</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {interfaces.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No interfaces registered.</TableCell>
                      </TableRow>
                    ) : null}
                    {interfaces.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.interfaceCode}</TableCell>
                        <TableCell>{row.interfaceName}</TableCell>
                        <TableCell>{row.protocol}</TableCell>
                        <TableCell>{row.direction}</TableCell>
                        <TableCell>{row.owner ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="interopcert:write:cert">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ifc-${row.id}`}
                                  onClick={() => void act(`/interop-cert/interfaces/${row.id}/status`, `ifc-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                                >
                                  Activate
                                </Button>
                              ) : (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `ifc-${row.id}`}
                                  onClick={() => void act(`/interop-cert/interfaces/${row.id}/status`, `ifc-${row.id}`, { status: 'INACTIVE' }, 'PATCH')}
                                >
                                  Deactivate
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

              <Can anyOf="interopcert:write:cert">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Register interface</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={formGrid}>
                      <Input label="Interface code" value={interfaceForm.interfaceCode} onChange={(e) => setInterfaceForm({ ...interfaceForm, interfaceCode: e.target.value })} />
                      <Input label="Interface name" value={interfaceForm.interfaceName} onChange={(e) => setInterfaceForm({ ...interfaceForm, interfaceName: e.target.value })} />
                      <Select label="Protocol" value={interfaceForm.protocol} onChange={(e) => setInterfaceForm({ ...interfaceForm, protocol: e.target.value })}>
                        {PROTOCOLS.map((p) => (
                          <option key={p} value={p}>{p}</option>
                        ))}
                      </Select>
                      <Select label="Direction" value={interfaceForm.direction} onChange={(e) => setInterfaceForm({ ...interfaceForm, direction: e.target.value })}>
                        {DIRECTIONS.map((d) => (
                          <option key={d} value={d}>{d}</option>
                        ))}
                      </Select>
                      <Input label="Owner" value={interfaceForm.owner} onChange={(e) => setInterfaceForm({ ...interfaceForm, owner: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'interface' || !interfaceForm.interfaceCode.trim() || !interfaceForm.interfaceName.trim()}
                        onClick={() => void createInterface()}
                      >
                        Create interface
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="credentials">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Type</TableHead>
                      <TableHead>Interface</TableHead>
                      <TableHead>Vault reference</TableHead>
                      <TableHead>Expires at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {credentials.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No credential references recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {credentials.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.credentialType}</TableCell>
                        <TableCell>{shortId(row.interfaceId)}</TableCell>
                        <TableCell>{row.vaultRef ?? '-'}</TableCell>
                        <TableCell>{row.expiresAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="interopcert:manage:credential">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'REVOKED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `cred-${row.id}`}
                                  onClick={() => void act(`/interop-cert/credentials/${row.id}/status`, `cred-${row.id}`, { status: 'REVOKED' }, 'PATCH')}
                                >
                                  Revoke
                                </Button>
                              ) : (
                                <Button
                                  size="sm"
                                  disabled={busy === `cred-${row.id}`}
                                  onClick={() => void act(`/interop-cert/credentials/${row.id}/status`, `cred-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                                >
                                  Activate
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

              <Can anyOf="interopcert:manage:credential">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add credential reference</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={formGrid}>
                      <Input label="Credential interface ID" value={credentialForm.interfaceId} onChange={(e) => setCredentialForm({ ...credentialForm, interfaceId: e.target.value })} />
                      <Select label="Credential type" value={credentialForm.credentialType} onChange={(e) => setCredentialForm({ ...credentialForm, credentialType: e.target.value })}>
                        {CREDENTIAL_TYPES.map((c) => (
                          <option key={c} value={c}>{c}</option>
                        ))}
                      </Select>
                      <Input label="Vault reference" value={credentialForm.vaultRef} onChange={(e) => setCredentialForm({ ...credentialForm, vaultRef: e.target.value })} />
                      <Input label="Credential expires at" value={credentialForm.expiresAt} onChange={(e) => setCredentialForm({ ...credentialForm, expiresAt: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'credential'} onClick={() => void createCredential()}>
                        Create credential reference
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="checklists">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Checklist item</TableHead>
                      <TableHead>Interface</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Verified at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {checklists.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No checklist items recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {checklists.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.checklistItem}</TableCell>
                        <TableCell>{shortId(row.interfaceId)}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.verifiedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="interopcert:write:cert">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'VERIFIED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `chk-${row.id}`}
                                  onClick={() => void act(`/interop-cert/checklists/${row.id}/status`, `chk-${row.id}`, { status: 'VERIFIED' }, 'PATCH')}
                                >
                                  Verify
                                </Button>
                              ) : null}
                              {row.status !== 'FAILED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `chk-${row.id}`}
                                  onClick={() => void act(`/interop-cert/checklists/${row.id}/status`, `chk-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                >
                                  Mark failed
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

              <Can anyOf="interopcert:write:cert">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add checklist item</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={formGrid}>
                      <Input label="Checklist interface ID" value={checklistForm.interfaceId} onChange={(e) => setChecklistForm({ ...checklistForm, interfaceId: e.target.value })} />
                      <Input label="Checklist item" value={checklistForm.checklistItem} onChange={(e) => setChecklistForm({ ...checklistForm, checklistItem: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'checklist' || !checklistForm.checklistItem.trim()}
                        onClick={() => void createChecklist()}
                      >
                        Create checklist item
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="tests">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Test</TableHead>
                      <TableHead>Interface</TableHead>
                      <TableHead>Environment</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Executed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {tests.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No certification tests recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {tests.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.testName}</TableCell>
                        <TableCell>{shortId(row.interfaceId)}</TableCell>
                        <TableCell>{row.environment}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.result)}>{row.result}</Badge>
                        </TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.executedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="interopcert:write:cert">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'FAILED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `test-${row.id}`}
                                  onClick={() => void act(`/interop-cert/tests/${row.id}/status`, `test-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                >
                                  Mark failed
                                </Button>
                              ) : (
                                <Button
                                  size="sm"
                                  disabled={busy === `test-${row.id}`}
                                  onClick={() => void act(`/interop-cert/tests/${row.id}/status`, `test-${row.id}`, { status: 'COMPLETED', result: 'PASS' }, 'PATCH')}
                                >
                                  Mark completed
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

              <Can anyOf="interopcert:write:cert">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record test</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={formGrid}>
                      <Input label="Test interface ID" value={testForm.interfaceId} onChange={(e) => setTestForm({ ...testForm, interfaceId: e.target.value })} />
                      <Input label="Test name" value={testForm.testName} onChange={(e) => setTestForm({ ...testForm, testName: e.target.value })} />
                      <Select label="Test environment" value={testForm.environment} onChange={(e) => setTestForm({ ...testForm, environment: e.target.value })}>
                        {TEST_ENVIRONMENTS.map((env) => (
                          <option key={env} value={env}>{env}</option>
                        ))}
                      </Select>
                      <Select label="Test result" value={testForm.result} onChange={(e) => setTestForm({ ...testForm, result: e.target.value })}>
                        {TEST_RESULTS.map((r) => (
                          <option key={r} value={r}>{r}</option>
                        ))}
                      </Select>
                      <Input label="Evidence reference" value={testForm.evidenceRef} onChange={(e) => setTestForm({ ...testForm, evidenceRef: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'test' || !testForm.testName.trim()} onClick={() => void createTest()}>
                        Create test
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="certifications">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Interface code</TableHead>
                      <TableHead>Certification type</TableHead>
                      <TableHead>Certificate reference</TableHead>
                      <TableHead>Valid until</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Certified at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {certifications.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No adapter certifications recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {certifications.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.interfaceCode}</TableCell>
                        <TableCell>{row.certificationType}</TableCell>
                        <TableCell>{row.certificateRef ?? '-'}</TableCell>
                        <TableCell>{row.validUntil ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.certifiedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="interopcert:write:cert">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'CERTIFIED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `cert-${row.id}`}
                                  onClick={() => void act(`/interop-cert/certifications/${row.id}/status`, `cert-${row.id}`, { status: 'CERTIFIED' }, 'PATCH')}
                                >
                                  Certify
                                </Button>
                              ) : (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `cert-${row.id}`}
                                  onClick={() => void act(`/interop-cert/certifications/${row.id}/status`, `cert-${row.id}`, { status: 'EXPIRED' }, 'PATCH')}
                                >
                                  Expire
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

              <Can anyOf="interopcert:write:cert">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add adapter certification</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={formGrid}>
                      <Input label="Certification interface code" value={certificationForm.interfaceCode} onChange={(e) => setCertificationForm({ ...certificationForm, interfaceCode: e.target.value })} />
                      <Input label="Certification type" value={certificationForm.certificationType} onChange={(e) => setCertificationForm({ ...certificationForm, certificationType: e.target.value })} />
                      <Input label="Certificate reference" value={certificationForm.certificateRef} onChange={(e) => setCertificationForm({ ...certificationForm, certificateRef: e.target.value })} />
                      <Input label="Valid until" type="date" value={certificationForm.validUntil} onChange={(e) => setCertificationForm({ ...certificationForm, validUntil: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'certification' || !certificationForm.interfaceCode.trim() || !certificationForm.certificationType.trim()}
                        onClick={() => void createCertification()}
                      >
                        Create certification
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="replays">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Interface code</TableHead>
                      <TableHead>Message reference</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Requested at</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {replays.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No message replays queued.</TableCell>
                      </TableRow>
                    ) : null}
                    {replays.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.interfaceCode}</TableCell>
                        <TableCell>{row.messageRef}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.requestedAt ?? '-'}</TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="interopcert:write:cert">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `rep-${row.id}`}
                                  onClick={() => void act(`/interop-cert/replays/${row.id}/status`, `rep-${row.id}`, { status: 'RUNNING' }, 'PATCH')}
                                >
                                  Start
                                </Button>
                              ) : null}
                              {['QUEUED', 'RUNNING'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `rep-${row.id}`}
                                    onClick={() => void act(`/interop-cert/replays/${row.id}/status`, `rep-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `rep-${row.id}`}
                                    onClick={() => void act(`/interop-cert/replays/${row.id}/status`, `rep-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                  >
                                    Fail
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

              <Can anyOf="interopcert:write:cert">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue message replay</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={formGrid}>
                      <Input label="Replay interface code" value={replayForm.interfaceCode} onChange={(e) => setReplayForm({ ...replayForm, interfaceCode: e.target.value })} />
                      <Input label="Message reference" value={replayForm.messageRef} onChange={(e) => setReplayForm({ ...replayForm, messageRef: e.target.value })} />
                      <Input label="Replay notes" value={replayForm.notes} onChange={(e) => setReplayForm({ ...replayForm, notes: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'replay' || !replayForm.interfaceCode.trim() || !replayForm.messageRef.trim()}
                        onClick={() => void createReplay()}
                      >
                        Create replay
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="reconciliations">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Interface code</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Sent</TableHead>
                      <TableHead>Received</TableHead>
                      <TableHead>Mismatches</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Reconciled at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {reconciliations.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No reconciliation records.</TableCell>
                      </TableRow>
                    ) : null}
                    {reconciliations.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.interfaceCode}</TableCell>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.sentCount}</TableCell>
                        <TableCell>{row.receivedCount}</TableCell>
                        <TableCell>{row.mismatchCount}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.reconciledAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="interopcert:write:cert">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'RECONCILED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `rec-${row.id}`}
                                  onClick={() => void act(`/interop-cert/reconciliations/${row.id}/status`, `rec-${row.id}`, { status: 'RECONCILED' }, 'PATCH')}
                                >
                                  Reconcile
                                </Button>
                              ) : null}
                              {row.status !== 'MISMATCH' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `rec-${row.id}`}
                                  onClick={() => void act(`/interop-cert/reconciliations/${row.id}/status`, `rec-${row.id}`, { status: 'MISMATCH' }, 'PATCH')}
                                >
                                  Mark mismatch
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

              <Can anyOf="interopcert:write:cert">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add reconciliation record</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={formGrid}>
                      <Input label="Reconciliation interface code" value={reconciliationForm.interfaceCode} onChange={(e) => setReconciliationForm({ ...reconciliationForm, interfaceCode: e.target.value })} />
                      <Input label="Reconciliation period" value={reconciliationForm.period} onChange={(e) => setReconciliationForm({ ...reconciliationForm, period: e.target.value })} />
                      <Input label="Sent count" value={reconciliationForm.sentCount} onChange={(e) => setReconciliationForm({ ...reconciliationForm, sentCount: e.target.value })} />
                      <Input label="Received count" value={reconciliationForm.receivedCount} onChange={(e) => setReconciliationForm({ ...reconciliationForm, receivedCount: e.target.value })} />
                      <Input label="Mismatch count" value={reconciliationForm.mismatchCount} onChange={(e) => setReconciliationForm({ ...reconciliationForm, mismatchCount: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'reconciliation' || !reconciliationForm.interfaceCode.trim() || !reconciliationForm.period.trim()}
                        onClick={() => void createReconciliation()}
                      >
                        Create reconciliation
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="rate-limits">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Interface code</TableHead>
                      <TableHead>Limit per minute</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {rateLimits.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No rate limit policies.</TableCell>
                      </TableRow>
                    ) : null}
                    {rateLimits.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.interfaceCode}</TableCell>
                        <TableCell>{row.limitPerMinute}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="interopcert:write:cert">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `rl-${row.id}`}
                                  onClick={() => void act(`/interop-cert/rate-limits/${row.id}/status`, `rl-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                                >
                                  Activate
                                </Button>
                              ) : (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `rl-${row.id}`}
                                  onClick={() => void act(`/interop-cert/rate-limits/${row.id}/status`, `rl-${row.id}`, { status: 'INACTIVE' }, 'PATCH')}
                                >
                                  Deactivate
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

              <Can anyOf="interopcert:write:cert">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add rate limit policy</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={formGrid}>
                      <Input label="Rate limit interface code" value={rateLimitForm.interfaceCode} onChange={(e) => setRateLimitForm({ ...rateLimitForm, interfaceCode: e.target.value })} />
                      <Input label="Limit per minute" value={rateLimitForm.limitPerMinute} onChange={(e) => setRateLimitForm({ ...rateLimitForm, limitPerMinute: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'rate-limit' || !rateLimitForm.interfaceCode.trim() || !rateLimitForm.limitPerMinute.trim()}
                        onClick={() => void createRateLimit()}
                      >
                        Create rate limit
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
