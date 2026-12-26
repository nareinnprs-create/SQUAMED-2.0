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

const SSO_PROTOCOLS = ['SAML', 'OIDC'];
const SCIM_STATUSES = ['SUCCESS', 'FAILED'];
const MFA_METHODS = ['TOTP', 'SMS', 'EMAIL', 'WEBAUTHN'];

interface SsoProvider {
  id: string;
  providerName: string;
  protocol: string;
  metadataUrl: string | null;
  clientId: string | null;
  status: string;
}

interface ScimSync {
  id: string;
  providerName: string;
  usersSynced: number;
  groupsSynced: number;
  status: string;
  syncedAt: string | null;
}

interface MfaEnrollment {
  id: string;
  userId: string | null;
  method: string;
  status: string;
  enrolledAt: string | null;
}

interface PamSession {
  id: string;
  userId: string | null;
  resourceName: string;
  reason: string | null;
  approvedBy: string | null;
  status: string;
  startedAt: string | null;
  endedAt: string | null;
}

interface BreakGlass {
  id: string;
  userId: string | null;
  patientId: string | null;
  reason: string | null;
  status: string;
  approvedBy: string | null;
  approvedAt: string | null;
  expiresAt: string | null;
}

interface SharedService {
  id: string;
  serviceCode: string;
  serviceName: string;
  ownerDepartment: string | null;
  status: string;
}

interface TransferOrder {
  id: string;
  fromHospital: string | null;
  toHospital: string | null;
  itemName: string;
  quantity: number;
  status: string;
  completedAt: string | null;
}

interface FranchiseInvoice {
  id: string;
  franchiseName: string;
  period: string;
  feePct: number;
  amountInr: number;
  status: string;
}

interface BenchmarkMetric {
  id: string;
  metricCode: string;
  period: string;
  value: number;
  percentile: number | null;
  status: string;
}

interface ReleaseRing {
  id: string;
  ringName: string;
  releaseVersion: string;
  status: string;
  rolledOutAt: string | null;
}

interface ConfigDrift {
  id: string;
  configKey: string;
  expectedValue: string | null;
  actualValue: string | null;
  status: string;
  resolvedAt: string | null;
}

interface Summary {
  activeSsoProviders: number;
  scimFailed: number;
  enrolledMfa: number;
  activePamSessions: number;
  pendingBreakGlass: number;
  approvedBreakGlass: number;
  activeSharedServices: number;
  inTransitTransfers: number;
  openFranchiseInvoices: number;
  openDrift: number;
  plannedReleases: number;
}

const emptySsoForm = { providerName: '', protocol: 'SAML', metadataUrl: '', clientId: '' };
const emptyScimForm = { providerName: '', usersSynced: '0', groupsSynced: '0', status: 'SUCCESS' };
const emptyMfaForm = { userId: '', method: 'TOTP' };
const emptyPamForm = { userId: '', resourceName: '', reason: '' };
const emptyBreakGlassForm = { userId: '', patientId: '', reason: '' };
const emptySharedForm = { serviceCode: '', serviceName: '', ownerDepartment: '' };
const emptyTransferForm = { fromHospital: '', toHospital: '', itemName: '', quantity: '' };
const emptyFranchiseForm = { franchiseName: '', period: '', feePct: '', amountInr: '' };
const emptyBenchmarkForm = { metricCode: '', period: '', value: '', percentile: '' };
const emptyReleaseForm = { ringName: '', releaseVersion: '' };
const emptyDriftForm = { configKey: '', expectedValue: '', actualValue: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'SUCCESS', 'ENROLLED', 'APPROVED', 'COMPLETED', 'PAID', 'PUBLISHED', 'RESOLVED'].includes(upper)) return 'success';
  if (['INACTIVE', 'FAILED', 'REVOKED', 'REJECTED', 'EXPIRED', 'CANCELLED', 'ROLLED_BACK'].includes(upper)) return 'critical';
  if (['PENDING', 'REQUESTED', 'OPEN', 'DRAFT', 'PLANNED'].includes(upper)) return 'warning';
  if (['IN_PROGRESS', 'IN_TRANSIT', 'INVOICED', 'ACCEPTED'].includes(upper)) return 'information';
  return 'neutral';
}

export function EnterpriseOpsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('sso');
  const [sso, setSso] = useState<SsoProvider[]>([]);
  const [scim, setScim] = useState<ScimSync[]>([]);
  const [mfa, setMfa] = useState<MfaEnrollment[]>([]);
  const [pam, setPam] = useState<PamSession[]>([]);
  const [breakGlass, setBreakGlass] = useState<BreakGlass[]>([]);
  const [sharedServices, setSharedServices] = useState<SharedService[]>([]);
  const [transfers, setTransfers] = useState<TransferOrder[]>([]);
  const [franchise, setFranchise] = useState<FranchiseInvoice[]>([]);
  const [benchmarks, setBenchmarks] = useState<BenchmarkMetric[]>([]);
  const [releases, setReleases] = useState<ReleaseRing[]>([]);
  const [drift, setDrift] = useState<ConfigDrift[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [approver, setApprover] = useState('');

  const [ssoForm, setSsoForm] = useState(emptySsoForm);
  const [scimForm, setScimForm] = useState(emptyScimForm);
  const [mfaForm, setMfaForm] = useState(emptyMfaForm);
  const [pamForm, setPamForm] = useState(emptyPamForm);
  const [breakGlassForm, setBreakGlassForm] = useState(emptyBreakGlassForm);
  const [sharedForm, setSharedForm] = useState(emptySharedForm);
  const [transferForm, setTransferForm] = useState(emptyTransferForm);
  const [franchiseForm, setFranchiseForm] = useState(emptyFranchiseForm);
  const [benchmarkForm, setBenchmarkForm] = useState(emptyBenchmarkForm);
  const [releaseForm, setReleaseForm] = useState(emptyReleaseForm);
  const [driftForm, setDriftForm] = useState(emptyDriftForm);

  const load = useCallback(async () => {
    try {
      const [sp, sc, mf, pm, bg, ss, tr, fr, bm, rr, cd, sum] = await Promise.all([
        apiFetch<SsoProvider[]>('/enterprise-ops/sso-providers').catch(() => [] as SsoProvider[]),
        apiFetch<ScimSync[]>('/enterprise-ops/scim-syncs').catch(() => [] as ScimSync[]),
        apiFetch<MfaEnrollment[]>('/enterprise-ops/mfa-enrollments').catch(() => [] as MfaEnrollment[]),
        apiFetch<PamSession[]>('/enterprise-ops/pam-sessions').catch(() => [] as PamSession[]),
        apiFetch<BreakGlass[]>('/enterprise-ops/break-glass').catch(() => [] as BreakGlass[]),
        apiFetch<SharedService[]>('/enterprise-ops/shared-services').catch(() => [] as SharedService[]),
        apiFetch<TransferOrder[]>('/enterprise-ops/transfer-orders').catch(() => [] as TransferOrder[]),
        apiFetch<FranchiseInvoice[]>('/enterprise-ops/franchise-invoices').catch(() => [] as FranchiseInvoice[]),
        apiFetch<BenchmarkMetric[]>('/enterprise-ops/benchmarks').catch(() => [] as BenchmarkMetric[]),
        apiFetch<ReleaseRing[]>('/enterprise-ops/release-rings').catch(() => [] as ReleaseRing[]),
        apiFetch<ConfigDrift[]>('/enterprise-ops/config-drift').catch(() => [] as ConfigDrift[]),
        apiFetch<Summary>('/enterprise-ops/summary').catch(() => null),
      ]);
      setSso(Array.isArray(sp) ? sp : []);
      setScim(Array.isArray(sc) ? sc : []);
      setMfa(Array.isArray(mf) ? mf : []);
      setPam(Array.isArray(pm) ? pm : []);
      setBreakGlass(Array.isArray(bg) ? bg : []);
      setSharedServices(Array.isArray(ss) ? ss : []);
      setTransfers(Array.isArray(tr) ? tr : []);
      setFranchise(Array.isArray(fr) ? fr : []);
      setBenchmarks(Array.isArray(bm) ? bm : []);
      setReleases(Array.isArray(rr) ? rr : []);
      setDrift(Array.isArray(cd) ? cd : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load enterprise operations workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['entops'], load);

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

  async function createSso() {
    const ok = await act('/enterprise-ops/sso-providers', 'sso', {
      providerName: ssoForm.providerName,
      protocol: ssoForm.protocol,
      metadataUrl: ssoForm.metadataUrl || null,
      clientId: ssoForm.clientId || null,
    });
    if (ok) {
      setSsoForm(emptySsoForm);
      setNotice('SSO provider saved.');
    }
  }

  async function createScim() {
    const ok = await act('/enterprise-ops/scim-syncs', 'scim', {
      providerName: scimForm.providerName,
      usersSynced: Number(scimForm.usersSynced),
      groupsSynced: Number(scimForm.groupsSynced),
      status: scimForm.status,
    });
    if (ok) {
      setScimForm(emptyScimForm);
      setNotice('SCIM sync recorded.');
    }
  }

  async function createMfa() {
    const ok = await act('/enterprise-ops/mfa-enrollments', 'mfa', {
      userId: mfaForm.userId || null,
      method: mfaForm.method,
    });
    if (ok) {
      setMfaForm(emptyMfaForm);
      setNotice('MFA enrollment created.');
    }
  }

  async function createPam() {
    const ok = await act('/enterprise-ops/pam-sessions', 'pam', {
      userId: pamForm.userId || null,
      resourceName: pamForm.resourceName,
      reason: pamForm.reason || null,
    });
    if (ok) {
      setPamForm(emptyPamForm);
      setNotice('PAM session started.');
    }
  }

  async function createBreakGlass() {
    const ok = await act('/enterprise-ops/break-glass', 'bg', {
      userId: breakGlassForm.userId || null,
      patientId: breakGlassForm.patientId || null,
      reason: breakGlassForm.reason,
    });
    if (ok) {
      setBreakGlassForm(emptyBreakGlassForm);
      setNotice('Break-glass access requested.');
    }
  }

  async function createSharedService() {
    const ok = await act('/enterprise-ops/shared-services', 'shared', {
      serviceCode: sharedForm.serviceCode,
      serviceName: sharedForm.serviceName,
      ownerDepartment: sharedForm.ownerDepartment || null,
    });
    if (ok) {
      setSharedForm(emptySharedForm);
      setNotice('Shared service saved.');
    }
  }

  async function createTransfer() {
    const ok = await act('/enterprise-ops/transfer-orders', 'transfer', {
      fromHospital: transferForm.fromHospital || null,
      toHospital: transferForm.toHospital || null,
      itemName: transferForm.itemName,
      quantity: Number(transferForm.quantity),
    });
    if (ok) {
      setTransferForm(emptyTransferForm);
      setNotice('Transfer order created.');
    }
  }

  async function createFranchise() {
    const ok = await act('/enterprise-ops/franchise-invoices', 'franchise', {
      franchiseName: franchiseForm.franchiseName,
      period: franchiseForm.period,
      feePct: Number(franchiseForm.feePct),
      amountInr: Number(franchiseForm.amountInr),
    });
    if (ok) {
      setFranchiseForm(emptyFranchiseForm);
      setNotice('Franchise invoice created.');
    }
  }

  async function createBenchmark() {
    const ok = await act('/enterprise-ops/benchmarks', 'benchmark', {
      metricCode: benchmarkForm.metricCode,
      period: benchmarkForm.period,
      value: Number(benchmarkForm.value),
      percentile: benchmarkForm.percentile ? Number(benchmarkForm.percentile) : null,
    });
    if (ok) {
      setBenchmarkForm(emptyBenchmarkForm);
      setNotice('Benchmark published.');
    }
  }

  async function createRelease() {
    const ok = await act('/enterprise-ops/release-rings', 'release', {
      ringName: releaseForm.ringName,
      releaseVersion: releaseForm.releaseVersion,
    });
    if (ok) {
      setReleaseForm(emptyReleaseForm);
      setNotice('Release ring created.');
    }
  }

  async function createDrift() {
    const ok = await act('/enterprise-ops/config-drift', 'drift', {
      configKey: driftForm.configKey,
      expectedValue: driftForm.expectedValue || null,
      actualValue: driftForm.actualValue || null,
    });
    if (ok) {
      setDriftForm(emptyDriftForm);
      setNotice('Config drift recorded.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active SSO providers', value: String(summary.activeSsoProviders ?? 0) },
        { label: 'SCIM failed', value: String(summary.scimFailed ?? 0) },
        { label: 'Enrolled MFA', value: String(summary.enrolledMfa ?? 0) },
        { label: 'Active PAM sessions', value: String(summary.activePamSessions ?? 0) },
        { label: 'Pending break-glass', value: String(summary.pendingBreakGlass ?? 0) },
        { label: 'Approved break-glass', value: String(summary.approvedBreakGlass ?? 0) },
        { label: 'Active shared services', value: String(summary.activeSharedServices ?? 0) },
        { label: 'Open transfers', value: String(summary.inTransitTransfers ?? 0) },
        { label: 'Open franchise invoices', value: String(summary.openFranchiseInvoices ?? 0) },
        { label: 'Open drift', value: String(summary.openDrift ?? 0) },
        { label: 'Planned releases', value: String(summary.plannedReleases ?? 0) },
      ]
    : [];

  const gridStyle = { display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 } as const;
  const panelTitle = { margin: '0 0 10px', fontSize: 16 } as const;

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Enterprise Operations Depth')}
        description="SSO/SCIM/MFA/PAM, break-glass, shared services, transfers, franchise, benchmarks, release rings and config drift."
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
            <TabsTrigger value="sso">SSO</TabsTrigger>
            <TabsTrigger value="scim">SCIM</TabsTrigger>
            <TabsTrigger value="mfa">MFA</TabsTrigger>
            <TabsTrigger value="pam">PAM</TabsTrigger>
            <TabsTrigger value="breakglass">Break-glass</TabsTrigger>
            <TabsTrigger value="shared">Shared services</TabsTrigger>
            <TabsTrigger value="transfers">Transfers</TabsTrigger>
            <TabsTrigger value="franchise">Franchise</TabsTrigger>
            <TabsTrigger value="benchmarks">Benchmarks</TabsTrigger>
            <TabsTrigger value="releases">Release rings</TabsTrigger>
            <TabsTrigger value="drift">Config drift</TabsTrigger>
          </TabsList>

          <TabsContent value="sso">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Provider</TableHead>
                      <TableHead>Protocol</TableHead>
                      <TableHead>Metadata URL</TableHead>
                      <TableHead>Client ID</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {sso.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No SSO providers configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {sso.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.providerName}</TableCell>
                        <TableCell>{row.protocol}</TableCell>
                        <TableCell>{row.metadataUrl ?? '-'}</TableCell>
                        <TableCell>{row.clientId ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="entops:manage:security">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `sso-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/enterprise-ops/sso-providers/${row.id}/status`,
                                  `sso-${row.id}`,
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

              <Can anyOf="entops:write:ops">
                <ContentPanel>
                  <h2 style={panelTitle}>Add SSO provider</h2>
                  <div style={gridStyle}>
                    <Input label="Provider name" value={ssoForm.providerName} onChange={(e) => setSsoForm({ ...ssoForm, providerName: e.target.value })} />
                    <Select label="Protocol" value={ssoForm.protocol} onChange={(e) => setSsoForm({ ...ssoForm, protocol: e.target.value })}>
                      {SSO_PROTOCOLS.map((p) => (
                        <option key={p} value={p}>
                          {p}
                        </option>
                      ))}
                    </Select>
                    <Input label="Metadata URL" value={ssoForm.metadataUrl} onChange={(e) => setSsoForm({ ...ssoForm, metadataUrl: e.target.value })} />
                    <Input label="Client ID" value={ssoForm.clientId} onChange={(e) => setSsoForm({ ...ssoForm, clientId: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'sso' || !ssoForm.providerName.trim()} onClick={() => void createSso()}>
                      Add SSO provider
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="scim">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Provider</TableHead>
                      <TableHead>Users synced</TableHead>
                      <TableHead>Groups synced</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Synced at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {scim.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No SCIM sync logs.</TableCell>
                      </TableRow>
                    ) : null}
                    {scim.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.providerName}</TableCell>
                        <TableCell>{row.usersSynced}</TableCell>
                        <TableCell>{row.groupsSynced}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.syncedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="entops:write:ops">
                <ContentPanel>
                  <h2 style={panelTitle}>Record SCIM sync</h2>
                  <div style={gridStyle}>
                    <Input label="SCIM provider name" value={scimForm.providerName} onChange={(e) => setScimForm({ ...scimForm, providerName: e.target.value })} />
                    <Input label="Users synced" value={scimForm.usersSynced} onChange={(e) => setScimForm({ ...scimForm, usersSynced: e.target.value })} />
                    <Input label="Groups synced" value={scimForm.groupsSynced} onChange={(e) => setScimForm({ ...scimForm, groupsSynced: e.target.value })} />
                    <Select label="SCIM status" value={scimForm.status} onChange={(e) => setScimForm({ ...scimForm, status: e.target.value })}>
                      {SCIM_STATUSES.map((s) => (
                        <option key={s} value={s}>
                          {s}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'scim' || !scimForm.providerName.trim()} onClick={() => void createScim()}>
                      Record SCIM sync
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="mfa">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>User</TableHead>
                      <TableHead>Method</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Enrolled at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {mfa.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No MFA enrollments.</TableCell>
                      </TableRow>
                    ) : null}
                    {mfa.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.method}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.enrolledAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="entops:manage:security">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `mfa-${row.id}`}
                                  onClick={() => void act(`/enterprise-ops/mfa-enrollments/${row.id}/status`, `mfa-${row.id}`, { status: 'ENROLLED' }, 'PATCH')}
                                >
                                  Enroll
                                </Button>
                              ) : null}
                              {row.status !== 'REVOKED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `mfa-${row.id}`}
                                  onClick={() => void act(`/enterprise-ops/mfa-enrollments/${row.id}/status`, `mfa-${row.id}`, { status: 'REVOKED' }, 'PATCH')}
                                >
                                  Revoke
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

              <Can anyOf="entops:write:ops">
                <ContentPanel>
                  <h2 style={panelTitle}>Create MFA enrollment</h2>
                  <div style={gridStyle}>
                    <Input label="MFA user ID" value={mfaForm.userId} onChange={(e) => setMfaForm({ ...mfaForm, userId: e.target.value })} />
                    <Select label="MFA method" value={mfaForm.method} onChange={(e) => setMfaForm({ ...mfaForm, method: e.target.value })}>
                      {MFA_METHODS.map((m) => (
                        <option key={m} value={m}>
                          {m}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'mfa'} onClick={() => void createMfa()}>
                      Create MFA enrollment
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="pam">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>User</TableHead>
                      <TableHead>Resource</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Started at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {pam.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No PAM sessions.</TableCell>
                      </TableRow>
                    ) : null}
                    {pam.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.resourceName}</TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.startedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="entops:manage:security">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `pam-${row.id}`}
                                  onClick={() => void act(`/enterprise-ops/pam-sessions/${row.id}/status`, `pam-${row.id}`, { status: 'ENDED' }, 'PATCH')}
                                >
                                  End session
                                </Button>
                              ) : null}
                              {row.status !== 'REVOKED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `pam-${row.id}`}
                                  onClick={() => void act(`/enterprise-ops/pam-sessions/${row.id}/status`, `pam-${row.id}`, { status: 'REVOKED' }, 'PATCH')}
                                >
                                  Revoke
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

              <Can anyOf="entops:write:ops">
                <ContentPanel>
                  <h2 style={panelTitle}>Start PAM session</h2>
                  <div style={gridStyle}>
                    <Input label="PAM user ID" value={pamForm.userId} onChange={(e) => setPamForm({ ...pamForm, userId: e.target.value })} />
                    <Input label="Resource name" value={pamForm.resourceName} onChange={(e) => setPamForm({ ...pamForm, resourceName: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Textarea
                      aria-label="PAM reason"
                      rows={2}
                      value={pamForm.reason}
                      onChange={(e) => setPamForm({ ...pamForm, reason: e.target.value })}
                    />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'pam' || !pamForm.resourceName.trim()} onClick={() => void createPam()}>
                      Start PAM session
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="breakglass">
            <Stack gap={16}>
              <ContentPanel>
                <Input label="Approver user ID" value={approver} onChange={(e) => setApprover(e.target.value)} />
              </ContentPanel>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>User</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Expires at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {breakGlass.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No break-glass requests.</TableCell>
                      </TableRow>
                    ) : null}
                    {breakGlass.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.expiresAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="entops:manage:security">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REQUESTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `bg-${row.id}` || !approver.trim()}
                                    onClick={() =>
                                      void act(`/enterprise-ops/break-glass/${row.id}/status`, `bg-${row.id}`, { status: 'APPROVED', approvedBy: approver.trim() }, 'PATCH')
                                    }
                                  >
                                    Approve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `bg-${row.id}`}
                                    onClick={() => void act(`/enterprise-ops/break-glass/${row.id}/status`, `bg-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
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
                                  onClick={() => void act(`/enterprise-ops/break-glass/${row.id}/status`, `bg-${row.id}`, { status: 'EXPIRED' }, 'PATCH')}
                                >
                                  Expire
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

              <Can anyOf="entops:write:ops">
                <ContentPanel>
                  <h2 style={panelTitle}>Request break-glass access</h2>
                  <div style={gridStyle}>
                    <Input label="Break-glass user ID" value={breakGlassForm.userId} onChange={(e) => setBreakGlassForm({ ...breakGlassForm, userId: e.target.value })} />
                    <Input label="Break-glass patient ID" value={breakGlassForm.patientId} onChange={(e) => setBreakGlassForm({ ...breakGlassForm, patientId: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Textarea
                      aria-label="Break-glass reason"
                      rows={2}
                      value={breakGlassForm.reason}
                      onChange={(e) => setBreakGlassForm({ ...breakGlassForm, reason: e.target.value })}
                    />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'bg' || !breakGlassForm.reason.trim()} onClick={() => void createBreakGlass()}>
                      Request break-glass
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="shared">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Service</TableHead>
                      <TableHead>Owner department</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {sharedServices.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No shared services.</TableCell>
                      </TableRow>
                    ) : null}
                    {sharedServices.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.serviceCode}</TableCell>
                        <TableCell>{row.serviceName}</TableCell>
                        <TableCell>{row.ownerDepartment ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="entops:write:ops">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `shared-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/enterprise-ops/shared-services/${row.id}/status`,
                                  `shared-${row.id}`,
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

              <Can anyOf="entops:write:ops">
                <ContentPanel>
                  <h2 style={panelTitle}>Add shared service</h2>
                  <div style={gridStyle}>
                    <Input label="Service code" value={sharedForm.serviceCode} onChange={(e) => setSharedForm({ ...sharedForm, serviceCode: e.target.value })} />
                    <Input label="Service name" value={sharedForm.serviceName} onChange={(e) => setSharedForm({ ...sharedForm, serviceName: e.target.value })} />
                    <Input label="Owner department" value={sharedForm.ownerDepartment} onChange={(e) => setSharedForm({ ...sharedForm, ownerDepartment: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'shared' || !sharedForm.serviceCode.trim() || !sharedForm.serviceName.trim()} onClick={() => void createSharedService()}>
                      Add shared service
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="transfers">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>From</TableHead>
                      <TableHead>To</TableHead>
                      <TableHead>Item</TableHead>
                      <TableHead>Quantity</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {transfers.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No transfer orders.</TableCell>
                      </TableRow>
                    ) : null}
                    {transfers.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.fromHospital ?? '-'}</TableCell>
                        <TableCell>{row.toHospital ?? '-'}</TableCell>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="entops:write:ops">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REQUESTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `transfer-${row.id}`}
                                  onClick={() => void act(`/enterprise-ops/transfer-orders/${row.id}/status`, `transfer-${row.id}`, { status: 'IN_TRANSIT' }, 'PATCH')}
                                >
                                  In transit
                                </Button>
                              ) : null}
                              {['REQUESTED', 'IN_TRANSIT'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `transfer-${row.id}`}
                                    onClick={() => void act(`/enterprise-ops/transfer-orders/${row.id}/status`, `transfer-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `transfer-${row.id}`}
                                    onClick={() => void act(`/enterprise-ops/transfer-orders/${row.id}/status`, `transfer-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                  >
                                    Cancel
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

              <Can anyOf="entops:write:ops">
                <ContentPanel>
                  <h2 style={panelTitle}>Create transfer order</h2>
                  <div style={gridStyle}>
                    <Input label="From hospital" value={transferForm.fromHospital} onChange={(e) => setTransferForm({ ...transferForm, fromHospital: e.target.value })} />
                    <Input label="To hospital" value={transferForm.toHospital} onChange={(e) => setTransferForm({ ...transferForm, toHospital: e.target.value })} />
                    <Input label="Item name" value={transferForm.itemName} onChange={(e) => setTransferForm({ ...transferForm, itemName: e.target.value })} />
                    <Input label="Quantity" value={transferForm.quantity} onChange={(e) => setTransferForm({ ...transferForm, quantity: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'transfer' || !transferForm.itemName.trim() || !transferForm.quantity.trim()} onClick={() => void createTransfer()}>
                      Create transfer order
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="franchise">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Franchise</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Fee %</TableHead>
                      <TableHead>Amount (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {franchise.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No franchise invoices.</TableCell>
                      </TableRow>
                    ) : null}
                    {franchise.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.franchiseName}</TableCell>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.feePct}</TableCell>
                        <TableCell>{row.amountInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="entops:write:ops">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `franchise-${row.id}`}
                                  onClick={() => void act(`/enterprise-ops/franchise-invoices/${row.id}/status`, `franchise-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                >
                                  Approve
                                </Button>
                              ) : null}
                              {row.status === 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `franchise-${row.id}`}
                                  onClick={() => void act(`/enterprise-ops/franchise-invoices/${row.id}/status`, `franchise-${row.id}`, { status: 'INVOICED' }, 'PATCH')}
                                >
                                  Invoice
                                </Button>
                              ) : null}
                              {row.status === 'INVOICED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `franchise-${row.id}`}
                                  onClick={() => void act(`/enterprise-ops/franchise-invoices/${row.id}/status`, `franchise-${row.id}`, { status: 'PAID' }, 'PATCH')}
                                >
                                  Mark paid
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

              <Can anyOf="entops:write:ops">
                <ContentPanel>
                  <h2 style={panelTitle}>Create franchise invoice</h2>
                  <div style={gridStyle}>
                    <Input label="Franchise name" value={franchiseForm.franchiseName} onChange={(e) => setFranchiseForm({ ...franchiseForm, franchiseName: e.target.value })} />
                    <Input label="Period" value={franchiseForm.period} onChange={(e) => setFranchiseForm({ ...franchiseForm, period: e.target.value })} />
                    <Input label="Fee %" value={franchiseForm.feePct} onChange={(e) => setFranchiseForm({ ...franchiseForm, feePct: e.target.value })} />
                    <Input label="Amount (INR)" value={franchiseForm.amountInr} onChange={(e) => setFranchiseForm({ ...franchiseForm, amountInr: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={
                        busy === 'franchise' ||
                        !franchiseForm.franchiseName.trim() ||
                        !franchiseForm.period.trim() ||
                        !franchiseForm.feePct.trim() ||
                        !franchiseForm.amountInr.trim()
                      }
                      onClick={() => void createFranchise()}
                    >
                      Create franchise invoice
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="benchmarks">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Metric</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Value</TableHead>
                      <TableHead>Percentile</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {benchmarks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No benchmark metrics.</TableCell>
                      </TableRow>
                    ) : null}
                    {benchmarks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.metricCode}</TableCell>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.value}</TableCell>
                        <TableCell>{row.percentile ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="entops:write:ops">
                <ContentPanel>
                  <h2 style={panelTitle}>Publish benchmark metric</h2>
                  <div style={gridStyle}>
                    <Input label="Metric code" value={benchmarkForm.metricCode} onChange={(e) => setBenchmarkForm({ ...benchmarkForm, metricCode: e.target.value })} />
                    <Input label="Benchmark period" value={benchmarkForm.period} onChange={(e) => setBenchmarkForm({ ...benchmarkForm, period: e.target.value })} />
                    <Input label="Benchmark value" value={benchmarkForm.value} onChange={(e) => setBenchmarkForm({ ...benchmarkForm, value: e.target.value })} />
                    <Input label="Percentile" value={benchmarkForm.percentile} onChange={(e) => setBenchmarkForm({ ...benchmarkForm, percentile: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'benchmark' || !benchmarkForm.metricCode.trim() || !benchmarkForm.period.trim() || !benchmarkForm.value.trim()}
                      onClick={() => void createBenchmark()}
                    >
                      Publish benchmark
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="releases">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Ring</TableHead>
                      <TableHead>Version</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Rolled out at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {releases.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No release rings.</TableCell>
                      </TableRow>
                    ) : null}
                    {releases.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.ringName}</TableCell>
                        <TableCell>{row.releaseVersion}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.rolledOutAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="entops:write:ops">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PLANNED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `release-${row.id}`}
                                  onClick={() => void act(`/enterprise-ops/release-rings/${row.id}/status`, `release-${row.id}`, { status: 'IN_PROGRESS' }, 'PATCH')}
                                >
                                  Start rollout
                                </Button>
                              ) : null}
                              {['PLANNED', 'IN_PROGRESS'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `release-${row.id}`}
                                    onClick={() => void act(`/enterprise-ops/release-rings/${row.id}/status`, `release-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `release-${row.id}`}
                                    onClick={() => void act(`/enterprise-ops/release-rings/${row.id}/status`, `release-${row.id}`, { status: 'ROLLED_BACK' }, 'PATCH')}
                                  >
                                    Roll back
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

              <Can anyOf="entops:write:ops">
                <ContentPanel>
                  <h2 style={panelTitle}>Create release ring</h2>
                  <div style={gridStyle}>
                    <Input label="Ring name" value={releaseForm.ringName} onChange={(e) => setReleaseForm({ ...releaseForm, ringName: e.target.value })} />
                    <Input label="Release version" value={releaseForm.releaseVersion} onChange={(e) => setReleaseForm({ ...releaseForm, releaseVersion: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'release' || !releaseForm.ringName.trim() || !releaseForm.releaseVersion.trim()} onClick={() => void createRelease()}>
                      Create release ring
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="drift">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Config key</TableHead>
                      <TableHead>Expected</TableHead>
                      <TableHead>Actual</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Resolved at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {drift.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No config drift detected.</TableCell>
                      </TableRow>
                    ) : null}
                    {drift.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.configKey}</TableCell>
                        <TableCell>{row.expectedValue ?? '-'}</TableCell>
                        <TableCell>{row.actualValue ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.resolvedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="entops:write:ops">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `drift-${row.id}`}
                                    onClick={() => void act(`/enterprise-ops/config-drift/${row.id}/status`, `drift-${row.id}`, { status: 'RESOLVED' }, 'PATCH')}
                                  >
                                    Resolve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `drift-${row.id}`}
                                    onClick={() => void act(`/enterprise-ops/config-drift/${row.id}/status`, `drift-${row.id}`, { status: 'ACCEPTED' }, 'PATCH')}
                                  >
                                    Accept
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

              <Can anyOf="entops:write:ops">
                <ContentPanel>
                  <h2 style={panelTitle}>Record config drift</h2>
                  <div style={gridStyle}>
                    <Input label="Config key" value={driftForm.configKey} onChange={(e) => setDriftForm({ ...driftForm, configKey: e.target.value })} />
                    <Input label="Expected value" value={driftForm.expectedValue} onChange={(e) => setDriftForm({ ...driftForm, expectedValue: e.target.value })} />
                    <Input label="Actual value" value={driftForm.actualValue} onChange={(e) => setDriftForm({ ...driftForm, actualValue: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'drift' || !driftForm.configKey.trim()} onClick={() => void createDrift()}>
                      Record config drift
                    </Button>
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
