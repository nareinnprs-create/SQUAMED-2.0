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

type ApiFetch = <T>(p: string, o?: RequestInit) => Promise<T>;
type Act = (path: string, key: string, body?: Record<string, unknown>, method?: string, message?: string) => Promise<boolean>;

interface SharedService {
  id: string;
  groupId: string | null;
  hospitalId: string | null;
  serviceCode: string;
  serviceName: string;
  ownerDepartment: string | null;
  status: string;
}

interface Transfer {
  id: string;
  groupId: string | null;
  fromHospitalId: string;
  toHospitalId: string;
  itemName: string;
  quantity: number;
  valueInr: number;
  status: string;
  requestedAt: string | null;
  completedAt: string | null;
}

interface PricingRule {
  id: string;
  groupId: string | null;
  serviceCode: string;
  pricingMethod: string;
  ratePct: number;
  status: string;
}

interface SsoConfig {
  id: string;
  hospitalId: string;
  providerName: string;
  protocol: string;
  entityId: string | null;
  metadataUrl: string | null;
  status: string;
}

interface ScimSync {
  id: string;
  hospitalId: string;
  providerName: string;
  usersSynced: number;
  groupsSynced: number;
  status: string;
  syncedAt: string | null;
}

interface MfaPolicy {
  id: string;
  hospitalId: string;
  roleCode: string;
  mfaRequired: boolean;
  methods: string | null;
  status: string;
}

interface PamSession {
  id: string;
  hospitalId: string;
  userId: string | null;
  resourceName: string;
  reason: string | null;
  status: string;
  startedAt: string | null;
  endedAt: string | null;
}

interface ReleaseRing {
  id: string;
  groupId: string | null;
  ringName: string;
  version: string;
  status: string;
  rolledOutAt: string | null;
}

interface ConfigDrift {
  id: string;
  hospitalId: string;
  configKey: string;
  expectedValue: string | null;
  actualValue: string | null;
  status: string;
  detectedAt: string | null;
  resolvedAt: string | null;
}

interface BenchmarkMetric {
  id: string;
  groupId: string | null;
  metricCode: string;
  hospitalId: string | null;
  period: string;
  value: number;
  percentile: number | null;
  status: string;
}

interface FranchiseBilling {
  id: string;
  groupId: string | null;
  franchiseName: string;
  hospitalId: string | null;
  feePct: number;
  period: string;
  amountInr: number;
  status: string;
}

interface Summary {
  activeSharedServices: number;
  openTransfers: number;
  activePricingRules: number;
  activeSsoConfigs: number;
  successfulScimSyncs: number;
  activeMfaPolicies: number;
  activePamSessions: number;
  openReleaseRings: number;
  openConfigDrift: number;
  publishedBenchmarks: number;
  unpaidFranchiseBills: number;
}

interface StatusAction {
  to: string;
  label: string;
  when: string[];
  variant?: 'outline';
  notice: string;
}

const SHARED_ACTIONS: StatusAction[] = [
  { to: 'INACTIVE', label: 'Deactivate', when: ['ACTIVE'], notice: 'Shared service deactivated.' },
  { to: 'ACTIVE', label: 'Activate', when: ['INACTIVE'], notice: 'Shared service activated.' },
];

const TRANSFER_ACTIONS: StatusAction[] = [
  { to: 'IN_TRANSIT', label: 'Start transit', when: ['REQUESTED'], notice: 'Transfer in transit.' },
  { to: 'COMPLETED', label: 'Complete transfer', when: ['IN_TRANSIT'], notice: 'Transfer completed.' },
  { to: 'CANCELLED', label: 'Cancel transfer', when: ['REQUESTED', 'IN_TRANSIT'], variant: 'outline', notice: 'Transfer cancelled.' },
];

const PRICING_ACTIONS: StatusAction[] = [
  { to: 'RETIRED', label: 'Retire', when: ['ACTIVE'], variant: 'outline', notice: 'Pricing rule retired.' },
];

const SSO_ACTIONS: StatusAction[] = [
  { to: 'INACTIVE', label: 'Disable SSO', when: ['ACTIVE'], notice: 'SSO config disabled.' },
  { to: 'ACTIVE', label: 'Enable SSO', when: ['INACTIVE'], notice: 'SSO config enabled.' },
];

const MFA_ACTIONS: StatusAction[] = [
  { to: 'INACTIVE', label: 'Disable MFA', when: ['ACTIVE'], notice: 'MFA policy disabled.' },
  { to: 'ACTIVE', label: 'Enable MFA', when: ['INACTIVE'], notice: 'MFA policy enabled.' },
];

const PAM_ACTIONS: StatusAction[] = [
  { to: 'ENDED', label: 'End session', when: ['ACTIVE'], notice: 'PAM session ended.' },
  { to: 'REVOKED', label: 'Revoke session', when: ['ACTIVE'], variant: 'outline', notice: 'PAM session revoked.' },
];

const RELEASE_ACTIONS: StatusAction[] = [
  { to: 'IN_PROGRESS', label: 'Start rollout', when: ['PLANNED'], notice: 'Release rollout started.' },
  { to: 'COMPLETED', label: 'Complete release', when: ['IN_PROGRESS'], notice: 'Release completed.' },
  { to: 'ROLLED_BACK', label: 'Roll back', when: ['IN_PROGRESS'], variant: 'outline', notice: 'Release rolled back.' },
];

const DRIFT_ACTIONS: StatusAction[] = [
  { to: 'RESOLVED', label: 'Resolve drift', when: ['OPEN'], notice: 'Config drift resolved.' },
  { to: 'ACCEPTED', label: 'Accept drift', when: ['OPEN'], variant: 'outline', notice: 'Config drift accepted.' },
];

const FRANCHISE_ACTIONS: StatusAction[] = [
  { to: 'APPROVED', label: 'Approve bill', when: ['DRAFT'], notice: 'Franchise bill approved.' },
  { to: 'INVOICED', label: 'Mark invoiced', when: ['APPROVED'], notice: 'Franchise bill invoiced.' },
  { to: 'PAID', label: 'Mark paid', when: ['INVOICED'], notice: 'Franchise bill paid.' },
];

const emptyForms = {
  shared: { groupId: '', serviceCode: '', serviceName: '', ownerDepartment: '' },
  transfer: { groupId: '', toHospitalId: '', itemName: '', quantity: '', valueInr: '' },
  pricing: { groupId: '', serviceCode: '', pricingMethod: 'COST_PLUS', ratePct: '' },
  sso: { providerName: '', protocol: 'SAML', entityId: '', metadataUrl: '' },
  scim: { providerName: '', usersSynced: '', groupsSynced: '', status: 'SUCCESS' },
  mfa: { roleCode: '', mfaRequired: 'true', methods: '' },
  pam: { resourceName: '', reason: '' },
  release: { groupId: '', ringName: '', version: '' },
  drift: { configKey: '', expectedValue: '', actualValue: '' },
  benchmark: { groupId: '', metricCode: '', period: '', value: '', percentile: '' },
  franchise: { groupId: '', franchiseName: '', feePct: '', period: '', amountInr: '' },
};

type Forms = typeof emptyForms;

const gridStyle = { display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'COMPLETED', 'SUCCESS', 'PAID', 'RESOLVED', 'PUBLISHED'].includes(upper)) return 'success';
  if (['FAILED', 'CANCELLED', 'REVOKED', 'ROLLED_BACK', 'INACTIVE', 'RETIRED'].includes(upper)) return 'critical';
  if (['REQUESTED', 'OPEN', 'DRAFT', 'PLANNED'].includes(upper)) return 'warning';
  if (['IN_PROGRESS', 'IN_TRANSIT', 'APPROVED', 'INVOICED', 'ACCEPTED'].includes(upper)) return 'information';
  return 'neutral';
}

function StatusActions({
  id,
  status,
  endpoint,
  actions,
  permission,
  busy,
  act,
}: {
  id: string;
  status: string;
  endpoint: string;
  actions: StatusAction[];
  permission: string;
  busy: string | null;
  act: Act;
}) {
  const available = actions.filter((a) => a.when.includes(status));
  if (available.length === 0) return null;
  const key = `${endpoint}-${id}`;
  return (
    <Can anyOf={permission}>
      <div style={{ display: 'flex', gap: 6 }}>
        {available.map((a) => (
          <Button
            key={a.to}
            size="sm"
            variant={a.variant}
            disabled={busy === key}
            onClick={() => void act(`${endpoint}/${id}/status`, key, { status: a.to }, 'PATCH', a.notice)}
          >
            {a.label}
          </Button>
        ))}
      </div>
    </Can>
  );
}

function scopeLabel(hospitalId: string | null, groupId: string | null): string {
  if (hospitalId) return `Hospital ${hospitalId.slice(0, 8)}`;
  if (groupId) return `Group ${groupId.slice(0, 8)}`;
  return 'Group-wide';
}

export function EnterprisePlusWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState('shared');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [shared, setShared] = useState<SharedService[]>([]);
  const [transfers, setTransfers] = useState<Transfer[]>([]);
  const [pricing, setPricing] = useState<PricingRule[]>([]);
  const [sso, setSso] = useState<SsoConfig[]>([]);
  const [scim, setScim] = useState<ScimSync[]>([]);
  const [mfa, setMfa] = useState<MfaPolicy[]>([]);
  const [pam, setPam] = useState<PamSession[]>([]);
  const [releases, setReleases] = useState<ReleaseRing[]>([]);
  const [drift, setDrift] = useState<ConfigDrift[]>([]);
  const [benchmarks, setBenchmarks] = useState<BenchmarkMetric[]>([]);
  const [franchise, setFranchise] = useState<FranchiseBilling[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [forms, setForms] = useState<Forms>(emptyForms);

  function setForm<K extends keyof Forms>(key: K, patch: Partial<Forms[K]>) {
    setForms((prev) => ({ ...prev, [key]: { ...prev[key], ...patch } }) as Forms);
  }

  const load = useCallback(async () => {
    try {
      const [sum, sh, tr, pr, ss, sc, mf, pm, rr, cd, bm, fr] = await Promise.all([
        apiFetch<Summary>('/enterprise-plus/summary').catch(() => null),
        apiFetch<SharedService[]>('/enterprise-plus/shared-services').catch(() => [] as SharedService[]),
        apiFetch<Transfer[]>('/enterprise-plus/inter-branch-transfers').catch(() => [] as Transfer[]),
        apiFetch<PricingRule[]>('/enterprise-plus/transfer-pricing').catch(() => [] as PricingRule[]),
        apiFetch<SsoConfig[]>('/enterprise-plus/sso-configs').catch(() => [] as SsoConfig[]),
        apiFetch<ScimSync[]>('/enterprise-plus/scim-syncs').catch(() => [] as ScimSync[]),
        apiFetch<MfaPolicy[]>('/enterprise-plus/mfa-policies').catch(() => [] as MfaPolicy[]),
        apiFetch<PamSession[]>('/enterprise-plus/pam-sessions').catch(() => [] as PamSession[]),
        apiFetch<ReleaseRing[]>('/enterprise-plus/release-rings').catch(() => [] as ReleaseRing[]),
        apiFetch<ConfigDrift[]>('/enterprise-plus/config-drift').catch(() => [] as ConfigDrift[]),
        apiFetch<BenchmarkMetric[]>('/enterprise-plus/benchmarks').catch(() => [] as BenchmarkMetric[]),
        apiFetch<FranchiseBilling[]>('/enterprise-plus/franchise-billing').catch(() => [] as FranchiseBilling[]),
      ]);
      setSummary(sum);
      setShared(Array.isArray(sh) ? sh : []);
      setTransfers(Array.isArray(tr) ? tr : []);
      setPricing(Array.isArray(pr) ? pr : []);
      setSso(Array.isArray(ss) ? ss : []);
      setScim(Array.isArray(sc) ? sc : []);
      setMfa(Array.isArray(mf) ? mf : []);
      setPam(Array.isArray(pm) ? pm : []);
      setReleases(Array.isArray(rr) ? rr : []);
      setDrift(Array.isArray(cd) ? cd : []);
      setBenchmarks(Array.isArray(bm) ? bm : []);
      setFranchise(Array.isArray(fr) ? fr : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load enterprise plus workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['enterpriseplus'], load);

  async function act(path: string, key: string, body: Record<string, unknown> = {}, method = 'POST', message?: string) {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      await load();
      setNotice(message ?? 'Saved.');
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
      return false;
    } finally {
      setBusy(null);
    }
  }

  async function createShared() {
    const f = forms.shared;
    const ok = await act('/enterprise-plus/shared-services', 'shared', {
      groupId: f.groupId.trim() || null,
      serviceCode: f.serviceCode.trim(),
      serviceName: f.serviceName.trim(),
      ownerDepartment: f.ownerDepartment.trim() || null,
    }, 'POST', 'Shared service created.');
    if (ok) setForm('shared', emptyForms.shared);
  }

  async function createTransfer() {
    const f = forms.transfer;
    const ok = await act('/enterprise-plus/inter-branch-transfers', 'transfer', {
      groupId: f.groupId.trim() || null,
      toHospitalId: f.toHospitalId.trim(),
      itemName: f.itemName.trim(),
      quantity: Number(f.quantity),
      valueInr: Number(f.valueInr),
    }, 'POST', 'Transfer requested.');
    if (ok) setForm('transfer', emptyForms.transfer);
  }

  async function createPricing() {
    const f = forms.pricing;
    const ok = await act('/enterprise-plus/transfer-pricing', 'pricing', {
      groupId: f.groupId.trim() || null,
      serviceCode: f.serviceCode.trim(),
      pricingMethod: f.pricingMethod,
      ratePct: Number(f.ratePct),
    }, 'POST', 'Pricing rule created.');
    if (ok) setForm('pricing', emptyForms.pricing);
  }

  async function createSso() {
    const f = forms.sso;
    const ok = await act('/enterprise-plus/sso-configs', 'sso', {
      providerName: f.providerName.trim(),
      protocol: f.protocol,
      entityId: f.entityId.trim() || null,
      metadataUrl: f.metadataUrl.trim() || null,
    }, 'POST', 'SSO config created.');
    if (ok) setForm('sso', emptyForms.sso);
  }

  async function createScim() {
    const f = forms.scim;
    const ok = await act('/enterprise-plus/scim-syncs', 'scim', {
      providerName: f.providerName.trim(),
      usersSynced: Number(f.usersSynced || 0),
      groupsSynced: Number(f.groupsSynced || 0),
      status: f.status,
    }, 'POST', 'SCIM sync recorded.');
    if (ok) setForm('scim', emptyForms.scim);
  }

  async function createMfa() {
    const f = forms.mfa;
    const ok = await act('/enterprise-plus/mfa-policies', 'mfa', {
      roleCode: f.roleCode.trim(),
      mfaRequired: f.mfaRequired === 'true',
      methods: f.methods.trim() || null,
    }, 'POST', 'MFA policy created.');
    if (ok) setForm('mfa', emptyForms.mfa);
  }

  async function createPam() {
    const f = forms.pam;
    const ok = await act('/enterprise-plus/pam-sessions', 'pam', {
      resourceName: f.resourceName.trim(),
      reason: f.reason.trim() || null,
    }, 'POST', 'PAM session started.');
    if (ok) setForm('pam', emptyForms.pam);
  }

  async function createRelease() {
    const f = forms.release;
    const ok = await act('/enterprise-plus/release-rings', 'release', {
      groupId: f.groupId.trim() || null,
      ringName: f.ringName.trim(),
      version: f.version.trim(),
    }, 'POST', 'Release ring created.');
    if (ok) setForm('release', emptyForms.release);
  }

  async function createDrift() {
    const f = forms.drift;
    const ok = await act('/enterprise-plus/config-drift', 'drift', {
      configKey: f.configKey.trim(),
      expectedValue: f.expectedValue.trim() || null,
      actualValue: f.actualValue.trim() || null,
    }, 'POST', 'Config drift recorded.');
    if (ok) setForm('drift', emptyForms.drift);
  }

  async function createBenchmark() {
    const f = forms.benchmark;
    const ok = await act('/enterprise-plus/benchmarks', 'benchmark', {
      groupId: f.groupId.trim() || null,
      metricCode: f.metricCode.trim(),
      period: f.period.trim(),
      value: Number(f.value),
      percentile: f.percentile.trim() ? Number(f.percentile) : null,
    }, 'POST', 'Benchmark published.');
    if (ok) setForm('benchmark', emptyForms.benchmark);
  }

  async function createFranchise() {
    const f = forms.franchise;
    const ok = await act('/enterprise-plus/franchise-billing', 'franchise', {
      groupId: f.groupId.trim() || null,
      franchiseName: f.franchiseName.trim(),
      feePct: Number(f.feePct),
      period: f.period.trim(),
      amountInr: Number(f.amountInr),
    }, 'POST', 'Franchise bill created.');
    if (ok) setForm('franchise', emptyForms.franchise);
  }

  const cards = summary
    ? [
        { label: 'Active shared services', value: summary.activeSharedServices ?? 0 },
        { label: 'Open transfers', value: summary.openTransfers ?? 0 },
        { label: 'Active pricing rules', value: summary.activePricingRules ?? 0 },
        { label: 'Active SSO configs', value: summary.activeSsoConfigs ?? 0 },
        { label: 'Successful SCIM syncs', value: summary.successfulScimSyncs ?? 0 },
        { label: 'Active MFA policies', value: summary.activeMfaPolicies ?? 0 },
        { label: 'Active PAM sessions', value: summary.activePamSessions ?? 0 },
        { label: 'Open release rings', value: summary.openReleaseRings ?? 0 },
        { label: 'Open config drift', value: summary.openConfigDrift ?? 0 },
        { label: 'Published benchmarks', value: summary.publishedBenchmarks ?? 0 },
        { label: 'Unpaid franchise bills', value: summary.unpaidFranchiseBills ?? 0 },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Enterprise Plus')}
        description="Shared services, SSO/SCIM/MFA/PAM, transfer pricing, release rings, config drift, benchmarking and franchise billing."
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
            <TabsTrigger value="shared">Shared services</TabsTrigger>
            <TabsTrigger value="transfers">Transfers</TabsTrigger>
            <TabsTrigger value="pricing">Transfer pricing</TabsTrigger>
            <TabsTrigger value="sso">SSO</TabsTrigger>
            <TabsTrigger value="scim">SCIM</TabsTrigger>
            <TabsTrigger value="mfa">MFA</TabsTrigger>
            <TabsTrigger value="pam">PAM</TabsTrigger>
            <TabsTrigger value="release">Release rings</TabsTrigger>
            <TabsTrigger value="drift">Config drift</TabsTrigger>
            <TabsTrigger value="benchmarks">Benchmarks</TabsTrigger>
            <TabsTrigger value="franchise">Franchise</TabsTrigger>
          </TabsList>

          <TabsContent value="shared">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Service</TableHead>
                      <TableHead>Owner department</TableHead>
                      <TableHead>Scope</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {shared.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No shared services configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {shared.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.serviceCode}</TableCell>
                        <TableCell>{row.serviceName}</TableCell>
                        <TableCell>{row.ownerDepartment ?? '-'}</TableCell>
                        <TableCell>{scopeLabel(row.hospitalId, row.groupId)}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <StatusActions id={row.id} status={row.status} endpoint="/enterprise-plus/shared-services" actions={SHARED_ACTIONS} permission="enterpriseplus:write:ops" busy={busy} act={act} />
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="enterpriseplus:write:ops">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New shared service</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={gridStyle}>
                      <Input label="Shared group ID" value={forms.shared.groupId} onChange={(e) => setForm('shared', { groupId: e.target.value })} />
                      <Input label="Service code" value={forms.shared.serviceCode} onChange={(e) => setForm('shared', { serviceCode: e.target.value })} />
                      <Input label="Service name" value={forms.shared.serviceName} onChange={(e) => setForm('shared', { serviceName: e.target.value })} />
                      <Input label="Owner department" value={forms.shared.ownerDepartment} onChange={(e) => setForm('shared', { ownerDepartment: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'shared' || !forms.shared.serviceCode.trim() || !forms.shared.serviceName.trim()}
                        onClick={() => void createShared()}
                      >
                        Create shared service
                      </Button>
                    </div>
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
                      <TableHead>Item</TableHead>
                      <TableHead>From</TableHead>
                      <TableHead>To</TableHead>
                      <TableHead>Quantity</TableHead>
                      <TableHead>Value (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Requested at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {transfers.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No inter-branch transfers.</TableCell>
                      </TableRow>
                    ) : null}
                    {transfers.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>{row.fromHospitalId.slice(0, 8)}</TableCell>
                        <TableCell>{row.toHospitalId.slice(0, 8)}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell>{row.valueInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.requestedAt ?? '-'}</TableCell>
                        <TableCell>
                          <StatusActions id={row.id} status={row.status} endpoint="/enterprise-plus/inter-branch-transfers" actions={TRANSFER_ACTIONS} permission="enterpriseplus:write:ops" busy={busy} act={act} />
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="enterpriseplus:write:ops">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New transfer</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={gridStyle}>
                      <Input label="Transfer group ID" value={forms.transfer.groupId} onChange={(e) => setForm('transfer', { groupId: e.target.value })} />
                      <Input label="To hospital ID" value={forms.transfer.toHospitalId} onChange={(e) => setForm('transfer', { toHospitalId: e.target.value })} />
                      <Input label="Item name" value={forms.transfer.itemName} onChange={(e) => setForm('transfer', { itemName: e.target.value })} />
                      <Input label="Quantity" value={forms.transfer.quantity} onChange={(e) => setForm('transfer', { quantity: e.target.value })} />
                      <Input label="Value (INR)" value={forms.transfer.valueInr} onChange={(e) => setForm('transfer', { valueInr: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'transfer' || !forms.transfer.toHospitalId.trim() || !forms.transfer.itemName.trim() || !forms.transfer.quantity.trim() || !forms.transfer.valueInr.trim()}
                        onClick={() => void createTransfer()}
                      >
                        Request transfer
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="pricing">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Service code</TableHead>
                      <TableHead>Pricing method</TableHead>
                      <TableHead>Rate %</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {pricing.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No transfer pricing rules.</TableCell>
                      </TableRow>
                    ) : null}
                    {pricing.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.serviceCode}</TableCell>
                        <TableCell>{row.pricingMethod}</TableCell>
                        <TableCell>{row.ratePct}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <StatusActions id={row.id} status={row.status} endpoint="/enterprise-plus/transfer-pricing" actions={PRICING_ACTIONS} permission="enterpriseplus:write:ops" busy={busy} act={act} />
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="enterpriseplus:write:ops">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New pricing rule</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={gridStyle}>
                      <Input label="Pricing group ID" value={forms.pricing.groupId} onChange={(e) => setForm('pricing', { groupId: e.target.value })} />
                      <Input label="Pricing service code" value={forms.pricing.serviceCode} onChange={(e) => setForm('pricing', { serviceCode: e.target.value })} />
                      <Select label="Pricing method" value={forms.pricing.pricingMethod} onChange={(e) => setForm('pricing', { pricingMethod: e.target.value })}>
                        {['COST_PLUS', 'MARKUP_PCT', 'MARKET_RATE', 'FIXED'].map((m) => (
                          <option key={m} value={m}>
                            {m}
                          </option>
                        ))}
                      </Select>
                      <Input label="Rate %" value={forms.pricing.ratePct} onChange={(e) => setForm('pricing', { ratePct: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'pricing' || !forms.pricing.serviceCode.trim() || !forms.pricing.ratePct.trim()}
                        onClick={() => void createPricing()}
                      >
                        Create pricing rule
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="sso">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Provider</TableHead>
                      <TableHead>Protocol</TableHead>
                      <TableHead>Entity ID</TableHead>
                      <TableHead>Metadata URL</TableHead>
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
                        <TableCell>{row.entityId ?? '-'}</TableCell>
                        <TableCell>{row.metadataUrl ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <StatusActions id={row.id} status={row.status} endpoint="/enterprise-plus/sso-configs" actions={SSO_ACTIONS} permission="enterpriseplus:manage:security" busy={busy} act={act} />
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="enterpriseplus:manage:security">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add SSO config</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={gridStyle}>
                      <Input label="SSO provider name" value={forms.sso.providerName} onChange={(e) => setForm('sso', { providerName: e.target.value })} />
                      <Select label="SSO protocol" value={forms.sso.protocol} onChange={(e) => setForm('sso', { protocol: e.target.value })}>
                        {['SAML', 'OIDC'].map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                      <Input label="Entity ID" value={forms.sso.entityId} onChange={(e) => setForm('sso', { entityId: e.target.value })} />
                      <Input label="Metadata URL" value={forms.sso.metadataUrl} onChange={(e) => setForm('sso', { metadataUrl: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'sso' || !forms.sso.providerName.trim()} onClick={() => void createSso()}>
                        Add SSO config
                      </Button>
                    </div>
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
                        <TableCell colSpan={5}>No SCIM sync runs.</TableCell>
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

              <Can anyOf="enterpriseplus:manage:security">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record SCIM sync</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={gridStyle}>
                      <Input label="SCIM provider name" value={forms.scim.providerName} onChange={(e) => setForm('scim', { providerName: e.target.value })} />
                      <Input label="Users synced" value={forms.scim.usersSynced} onChange={(e) => setForm('scim', { usersSynced: e.target.value })} />
                      <Input label="Groups synced" value={forms.scim.groupsSynced} onChange={(e) => setForm('scim', { groupsSynced: e.target.value })} />
                      <Select label="SCIM status" value={forms.scim.status} onChange={(e) => setForm('scim', { status: e.target.value })}>
                        {['SUCCESS', 'FAILED'].map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button disabled={busy === 'scim' || !forms.scim.providerName.trim()} onClick={() => void createScim()}>
                        Record SCIM sync
                      </Button>
                    </div>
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
                      <TableHead>Role</TableHead>
                      <TableHead>MFA required</TableHead>
                      <TableHead>Methods</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {mfa.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No MFA policies configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {mfa.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.roleCode}</TableCell>
                        <TableCell>{row.mfaRequired ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{row.methods ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <StatusActions id={row.id} status={row.status} endpoint="/enterprise-plus/mfa-policies" actions={MFA_ACTIONS} permission="enterpriseplus:manage:security" busy={busy} act={act} />
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="enterpriseplus:manage:security">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New MFA policy</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={gridStyle}>
                      <Input label="MFA role code" value={forms.mfa.roleCode} onChange={(e) => setForm('mfa', { roleCode: e.target.value })} />
                      <Select label="MFA required" value={forms.mfa.mfaRequired} onChange={(e) => setForm('mfa', { mfaRequired: e.target.value })}>
                        <option value="true">Yes</option>
                        <option value="false">No</option>
                      </Select>
                      <Input label="MFA methods" value={forms.mfa.methods} onChange={(e) => setForm('mfa', { methods: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'mfa' || !forms.mfa.roleCode.trim()} onClick={() => void createMfa()}>
                        Create MFA policy
                      </Button>
                    </div>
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
                      <TableHead>Resource</TableHead>
                      <TableHead>User</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Started at</TableHead>
                      <TableHead>Ended at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {pam.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No PAM sessions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {pam.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.resourceName}</TableCell>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.startedAt ?? '-'}</TableCell>
                        <TableCell>{row.endedAt ?? '-'}</TableCell>
                        <TableCell>
                          <StatusActions id={row.id} status={row.status} endpoint="/enterprise-plus/pam-sessions" actions={PAM_ACTIONS} permission="enterpriseplus:manage:security" busy={busy} act={act} />
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="enterpriseplus:manage:security">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Start PAM session</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <Input label="PAM resource name" value={forms.pam.resourceName} onChange={(e) => setForm('pam', { resourceName: e.target.value })} />
                    <Textarea
                      aria-label="PAM reason"
                      rows={2}
                      value={forms.pam.reason}
                      onChange={(e) => setForm('pam', { reason: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'pam' || !forms.pam.resourceName.trim()} onClick={() => void createPam()}>
                        Start PAM session
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="release">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Ring</TableHead>
                      <TableHead>Version</TableHead>
                      <TableHead>Scope</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Rolled out at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {releases.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No release rings planned.</TableCell>
                      </TableRow>
                    ) : null}
                    {releases.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.ringName}</TableCell>
                        <TableCell>{row.version}</TableCell>
                        <TableCell>{scopeLabel(null, row.groupId)}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.rolledOutAt ?? '-'}</TableCell>
                        <TableCell>
                          <StatusActions id={row.id} status={row.status} endpoint="/enterprise-plus/release-rings" actions={RELEASE_ACTIONS} permission="enterpriseplus:write:ops" busy={busy} act={act} />
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="enterpriseplus:write:ops">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New release ring</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={gridStyle}>
                      <Input label="Release group ID" value={forms.release.groupId} onChange={(e) => setForm('release', { groupId: e.target.value })} />
                      <Input label="Ring name" value={forms.release.ringName} onChange={(e) => setForm('release', { ringName: e.target.value })} />
                      <Input label="Version" value={forms.release.version} onChange={(e) => setForm('release', { version: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'release' || !forms.release.ringName.trim() || !forms.release.version.trim()} onClick={() => void createRelease()}>
                        Create release ring
                      </Button>
                    </div>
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
                      <TableHead>Detected at</TableHead>
                      <TableHead>Resolved at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {drift.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No configuration drift detected.</TableCell>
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
                        <TableCell>{row.detectedAt ?? '-'}</TableCell>
                        <TableCell>{row.resolvedAt ?? '-'}</TableCell>
                        <TableCell>
                          <StatusActions id={row.id} status={row.status} endpoint="/enterprise-plus/config-drift" actions={DRIFT_ACTIONS} permission="enterpriseplus:write:ops" busy={busy} act={act} />
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="enterpriseplus:write:ops">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record config drift</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={gridStyle}>
                      <Input label="Config key" value={forms.drift.configKey} onChange={(e) => setForm('drift', { configKey: e.target.value })} />
                      <Input label="Expected value" value={forms.drift.expectedValue} onChange={(e) => setForm('drift', { expectedValue: e.target.value })} />
                      <Input label="Actual value" value={forms.drift.actualValue} onChange={(e) => setForm('drift', { actualValue: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'drift' || !forms.drift.configKey.trim()} onClick={() => void createDrift()}>
                        Record drift
                      </Button>
                    </div>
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
                      <TableHead>Scope</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Value</TableHead>
                      <TableHead>Percentile</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {benchmarks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No benchmark metrics published.</TableCell>
                      </TableRow>
                    ) : null}
                    {benchmarks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.metricCode}</TableCell>
                        <TableCell>{scopeLabel(row.hospitalId, row.groupId)}</TableCell>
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

              <Can anyOf="enterpriseplus:write:ops">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Publish benchmark</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={gridStyle}>
                      <Input label="Benchmark group ID" value={forms.benchmark.groupId} onChange={(e) => setForm('benchmark', { groupId: e.target.value })} />
                      <Input label="Metric code" value={forms.benchmark.metricCode} onChange={(e) => setForm('benchmark', { metricCode: e.target.value })} />
                      <Input label="Benchmark period" value={forms.benchmark.period} onChange={(e) => setForm('benchmark', { period: e.target.value })} />
                      <Input label="Metric value" value={forms.benchmark.value} onChange={(e) => setForm('benchmark', { value: e.target.value })} />
                      <Input label="Percentile" value={forms.benchmark.percentile} onChange={(e) => setForm('benchmark', { percentile: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'benchmark' || !forms.benchmark.metricCode.trim() || !forms.benchmark.period.trim() || !forms.benchmark.value.trim()}
                        onClick={() => void createBenchmark()}
                      >
                        Publish benchmark
                      </Button>
                    </div>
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
                      <TableHead>Scope</TableHead>
                      <TableHead>Fee %</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Amount (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {franchise.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No franchise billing records.</TableCell>
                      </TableRow>
                    ) : null}
                    {franchise.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.franchiseName}</TableCell>
                        <TableCell>{scopeLabel(row.hospitalId, row.groupId)}</TableCell>
                        <TableCell>{row.feePct}</TableCell>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.amountInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <StatusActions id={row.id} status={row.status} endpoint="/enterprise-plus/franchise-billing" actions={FRANCHISE_ACTIONS} permission="enterpriseplus:write:ops" busy={busy} act={act} />
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="enterpriseplus:write:ops">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New franchise bill</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={gridStyle}>
                      <Input label="Franchise group ID" value={forms.franchise.groupId} onChange={(e) => setForm('franchise', { groupId: e.target.value })} />
                      <Input label="Franchise name" value={forms.franchise.franchiseName} onChange={(e) => setForm('franchise', { franchiseName: e.target.value })} />
                      <Input label="Fee %" value={forms.franchise.feePct} onChange={(e) => setForm('franchise', { feePct: e.target.value })} />
                      <Input label="Franchise period" value={forms.franchise.period} onChange={(e) => setForm('franchise', { period: e.target.value })} />
                      <Input label="Amount (INR)" value={forms.franchise.amountInr} onChange={(e) => setForm('franchise', { amountInr: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'franchise' ||
                          !forms.franchise.franchiseName.trim() ||
                          !forms.franchise.feePct.trim() ||
                          !forms.franchise.period.trim() ||
                          !forms.franchise.amountInr.trim()
                        }
                        onClick={() => void createFranchise()}
                      >
                        Create franchise bill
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
