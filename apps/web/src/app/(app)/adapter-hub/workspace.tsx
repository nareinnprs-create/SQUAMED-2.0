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

const CATEGORIES = ['ABDM', 'NHCX', 'ESANJEEVANI', 'IRP', 'DLT', 'WHATSAPP', 'PAYMENT', 'LIS', 'PACS', 'RIS', 'ERP', 'DEVICE', 'BIOMETRIC'];
const DIRECTIONS = ['INBOUND', 'OUTBOUND'];
const RUN_STATUSES = ['SUCCESS', 'FAILED', 'RETRYING'];

interface AdapterConfig {
  id: string;
  adapterCode: string;
  adapterName: string;
  category: string;
  mode: string;
  endpointUrl: string | null;
  credentialStatus: string;
  status: string;
}

interface AdapterRun {
  id: string;
  adapterId: string | null;
  direction: string;
  requestRef: string | null;
  status: string;
  attempt: number;
  latencyMs: number | null;
  errorMessage: string | null;
  ranAt: string | null;
}

interface DlqMessage {
  id: string;
  adapterCode: string;
  payload: string | null;
  errorReason: string | null;
  status: string;
  retryCount: number;
  nextRetryAt: string | null;
  resolvedAt: string | null;
}

interface ReplayJob {
  id: string;
  dlqMessageId: string | null;
  status: string;
  requestedBy: string | null;
  requestedAt: string | null;
  completedAt: string | null;
  notes: string | null;
}

interface WebhookSubscription {
  id: string;
  eventType: string;
  callbackUrl: string;
  secretRef: string | null;
  status: string;
}

interface ApiClient {
  id: string;
  clientName: string;
  clientId: string;
  scopes: string | null;
  status: string;
}

interface Certification {
  id: string;
  adapterCode: string;
  certificationType: string;
  certificateRef: string | null;
  validUntil: string | null;
  status: string;
  verifiedAt: string | null;
}

interface Summary {
  activeAdapters: number;
  degradedAdapters: number;
  failedRuns: number;
  openDlq: number;
  queuedReplays: number;
  activeWebhooks: number;
  failedDeliveries: number;
  activeClients: number;
  certifiedAdapters: number;
  pendingCertifications: number;
}

const emptyAdapterForm = {
  adapterCode: 'ADAPTER_',
  adapterName: '',
  category: 'ABDM',
  mode: 'SANDBOX',
  endpointUrl: '',
};
const emptyRunForm = { adapterId: '', direction: 'OUTBOUND', requestRef: '', status: 'SUCCESS', latencyMs: '' };
const emptyDlqForm = { adapterCode: 'ADAPTER_ABDM', payload: '', errorReason: '' };
const emptyReplayForm = { dlqMessageId: '', notes: '' };
const emptyWebhookForm = { eventType: '', callbackUrl: '', secretRef: '' };
const emptyClientForm = { clientName: '', clientId: '', scopes: '' };
const emptyCertForm = { adapterCode: 'ADAPTER_ABDM', certificationType: '', certificateRef: '', validUntil: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'SUCCESS', 'COMPLETED', 'RESOLVED', 'DELIVERED', 'CERTIFIED'].includes(upper)) return 'success';
  if (['FAILED', 'INACTIVE', 'REVOKED', 'EXPIRED', 'IGNORED'].includes(upper)) return 'critical';
  if (['PENDING', 'OPEN', 'QUEUED', 'RETRYING', 'DEGRADED', 'PAUSED'].includes(upper)) return 'warning';
  if (['RUNNING'].includes(upper)) return 'information';
  return 'neutral';
}

export function AdapterHubWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('adapters');
  const [adapters, setAdapters] = useState<AdapterConfig[]>([]);
  const [runs, setRuns] = useState<AdapterRun[]>([]);
  const [dlq, setDlq] = useState<DlqMessage[]>([]);
  const [replays, setReplays] = useState<ReplayJob[]>([]);
  const [webhooks, setWebhooks] = useState<WebhookSubscription[]>([]);
  const [clients, setClients] = useState<ApiClient[]>([]);
  const [certifications, setCertifications] = useState<Certification[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [adapterForm, setAdapterForm] = useState(emptyAdapterForm);
  const [runForm, setRunForm] = useState(emptyRunForm);
  const [dlqForm, setDlqForm] = useState(emptyDlqForm);
  const [replayForm, setReplayForm] = useState(emptyReplayForm);
  const [webhookForm, setWebhookForm] = useState(emptyWebhookForm);
  const [clientForm, setClientForm] = useState(emptyClientForm);
  const [certForm, setCertForm] = useState(emptyCertForm);

  const load = useCallback(async () => {
    try {
      const [ad, ru, dq, rp, wh, cl, ce, sum] = await Promise.all([
        apiFetch<AdapterConfig[]>('/adapter-hub/adapters').catch(() => [] as AdapterConfig[]),
        apiFetch<AdapterRun[]>('/adapter-hub/runs').catch(() => [] as AdapterRun[]),
        apiFetch<DlqMessage[]>('/adapter-hub/dlq').catch(() => [] as DlqMessage[]),
        apiFetch<ReplayJob[]>('/adapter-hub/replays').catch(() => [] as ReplayJob[]),
        apiFetch<WebhookSubscription[]>('/adapter-hub/webhooks').catch(() => [] as WebhookSubscription[]),
        apiFetch<ApiClient[]>('/adapter-hub/api-clients').catch(() => [] as ApiClient[]),
        apiFetch<Certification[]>('/adapter-hub/certifications').catch(() => [] as Certification[]),
        apiFetch<Summary>('/adapter-hub/summary').catch(() => null),
      ]);
      setAdapters(Array.isArray(ad) ? ad : []);
      setRuns(Array.isArray(ru) ? ru : []);
      setDlq(Array.isArray(dq) ? dq : []);
      setReplays(Array.isArray(rp) ? rp : []);
      setWebhooks(Array.isArray(wh) ? wh : []);
      setClients(Array.isArray(cl) ? cl : []);
      setCertifications(Array.isArray(ce) ? ce : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load integration adapter hub');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['adapterhub'], load);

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

  async function createAdapter() {
    const ok = await act('/adapter-hub/adapters', 'adapter', {
      adapterCode: adapterForm.adapterCode,
      adapterName: adapterForm.adapterName,
      category: adapterForm.category,
      mode: adapterForm.mode,
      endpointUrl: adapterForm.endpointUrl || null,
    });
    if (ok) {
      setAdapterForm(emptyAdapterForm);
      setNotice('Adapter saved.');
    }
  }

  async function createRun() {
    const ok = await act('/adapter-hub/runs', 'run', {
      adapterId: runForm.adapterId || null,
      direction: runForm.direction,
      requestRef: runForm.requestRef || null,
      status: runForm.status,
      latencyMs: runForm.latencyMs ? Number(runForm.latencyMs) : null,
    });
    if (ok) {
      setRunForm(emptyRunForm);
      setNotice('Run recorded.');
    }
  }

  async function createDlq() {
    const ok = await act('/adapter-hub/dlq', 'dlq', {
      adapterCode: dlqForm.adapterCode,
      payload: dlqForm.payload || null,
      errorReason: dlqForm.errorReason || null,
    });
    if (ok) {
      setDlqForm(emptyDlqForm);
      setNotice('DLQ message recorded.');
    }
  }

  async function createReplay() {
    const ok = await act('/adapter-hub/replays', 'replay', {
      dlqMessageId: replayForm.dlqMessageId || null,
      notes: replayForm.notes || null,
    });
    if (ok) {
      setReplayForm(emptyReplayForm);
      setNotice('Replay queued.');
    }
  }

  async function createWebhook() {
    const ok = await act('/adapter-hub/webhooks', 'webhook', {
      eventType: webhookForm.eventType,
      callbackUrl: webhookForm.callbackUrl,
      secretRef: webhookForm.secretRef || null,
    });
    if (ok) {
      setWebhookForm(emptyWebhookForm);
      setNotice('Webhook subscription saved.');
    }
  }

  async function createClient() {
    const ok = await act('/adapter-hub/api-clients', 'client', {
      clientName: clientForm.clientName,
      clientId: clientForm.clientId,
      scopes: clientForm.scopes || null,
    });
    if (ok) {
      setClientForm(emptyClientForm);
      setNotice('API client registered.');
    }
  }

  async function createCertification() {
    const ok = await act('/adapter-hub/certifications', 'cert', {
      adapterCode: certForm.adapterCode,
      certificationType: certForm.certificationType,
      certificateRef: certForm.certificateRef || null,
      validUntil: certForm.validUntil || null,
    });
    if (ok) {
      setCertForm(emptyCertForm);
      setNotice('Certification recorded.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active adapters', value: String(summary.activeAdapters ?? 0) },
        { label: 'Degraded adapters', value: String(summary.degradedAdapters ?? 0) },
        { label: 'Failed runs', value: String(summary.failedRuns ?? 0) },
        { label: 'Open DLQ', value: String(summary.openDlq ?? 0) },
        { label: 'Queued replays', value: String(summary.queuedReplays ?? 0) },
        { label: 'Active webhooks', value: String(summary.activeWebhooks ?? 0) },
        { label: 'Failed deliveries', value: String(summary.failedDeliveries ?? 0) },
        { label: 'Active API clients', value: String(summary.activeClients ?? 0) },
        { label: 'Certified adapters', value: String(summary.certifiedAdapters ?? 0) },
        { label: 'Pending certifications', value: String(summary.pendingCertifications ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Integration Adapter Hub')}
        description="Adapters, runs, dead-letter queue, replays, webhook subscriptions, API clients and certifications."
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
            <TabsTrigger value="adapters">Adapters</TabsTrigger>
            <TabsTrigger value="runs">Runs</TabsTrigger>
            <TabsTrigger value="dlq">DLQ</TabsTrigger>
            <TabsTrigger value="replays">Replays</TabsTrigger>
            <TabsTrigger value="webhooks">Webhooks</TabsTrigger>
            <TabsTrigger value="clients">API clients</TabsTrigger>
            <TabsTrigger value="certifications">Certifications</TabsTrigger>
          </TabsList>

          <TabsContent value="adapters">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Category</TableHead>
                      <TableHead>Mode</TableHead>
                      <TableHead>Endpoint</TableHead>
                      <TableHead>Credential</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {adapters.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No adapters configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {adapters.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.adapterCode}</TableCell>
                        <TableCell>{row.adapterName}</TableCell>
                        <TableCell>{row.category}</TableCell>
                        <TableCell>{row.mode}</TableCell>
                        <TableCell>{row.endpointUrl ?? '-'}</TableCell>
                        <TableCell>{row.credentialStatus}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="adapterhub:write:hub">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `adapter-${row.id}`}
                                  onClick={() => void act(`/adapter-hub/adapters/${row.id}/status`, `adapter-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                                >
                                  Activate
                                </Button>
                              ) : null}
                              {row.status !== 'DEGRADED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `adapter-${row.id}`}
                                  onClick={() => void act(`/adapter-hub/adapters/${row.id}/status`, `adapter-${row.id}`, { status: 'DEGRADED' }, 'PATCH')}
                                >
                                  Degrade
                                </Button>
                              ) : null}
                              {row.status !== 'INACTIVE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `adapter-${row.id}`}
                                  onClick={() => void act(`/adapter-hub/adapters/${row.id}/status`, `adapter-${row.id}`, { status: 'INACTIVE' }, 'PATCH')}
                                >
                                  Disable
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

              <Can anyOf="adapterhub:write:hub">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Register adapter</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Adapter code" value={adapterForm.adapterCode} onChange={(e) => setAdapterForm({ ...adapterForm, adapterCode: e.target.value })} />
                      <Input label="Adapter name" value={adapterForm.adapterName} onChange={(e) => setAdapterForm({ ...adapterForm, adapterName: e.target.value })} />
                      <Select label="Adapter category" value={adapterForm.category} onChange={(e) => setAdapterForm({ ...adapterForm, category: e.target.value })}>
                        {CATEGORIES.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Input label="Adapter mode" value={adapterForm.mode} onChange={(e) => setAdapterForm({ ...adapterForm, mode: e.target.value })} />
                      <Input label="Endpoint URL" value={adapterForm.endpointUrl} onChange={(e) => setAdapterForm({ ...adapterForm, endpointUrl: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'adapter' || !adapterForm.adapterCode.trim() || !adapterForm.adapterName.trim()}
                        onClick={() => void createAdapter()}
                      >
                        Save adapter
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="runs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Adapter</TableHead>
                      <TableHead>Direction</TableHead>
                      <TableHead>Request ref</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Attempt</TableHead>
                      <TableHead>Latency (ms)</TableHead>
                      <TableHead>Error</TableHead>
                      <TableHead>Ran at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {runs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No adapter runs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {runs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.adapterId ? row.adapterId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.direction}</TableCell>
                        <TableCell>{row.requestRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.attempt}</TableCell>
                        <TableCell>{row.latencyMs ?? '-'}</TableCell>
                        <TableCell>{row.errorMessage ?? '-'}</TableCell>
                        <TableCell>{row.ranAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="adapterhub:write:hub">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record run</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Run adapter ID" value={runForm.adapterId} onChange={(e) => setRunForm({ ...runForm, adapterId: e.target.value })} />
                      <Select label="Run direction" value={runForm.direction} onChange={(e) => setRunForm({ ...runForm, direction: e.target.value })}>
                        {DIRECTIONS.map((d) => (
                          <option key={d} value={d}>
                            {d}
                          </option>
                        ))}
                      </Select>
                      <Input label="Request ref" value={runForm.requestRef} onChange={(e) => setRunForm({ ...runForm, requestRef: e.target.value })} />
                      <Select label="Run status" value={runForm.status} onChange={(e) => setRunForm({ ...runForm, status: e.target.value })}>
                        {RUN_STATUSES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                      <Input label="Latency ms" value={runForm.latencyMs} onChange={(e) => setRunForm({ ...runForm, latencyMs: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'run'} onClick={() => void createRun()}>
                        Save run
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="dlq">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Adapter</TableHead>
                      <TableHead>Error</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Retries</TableHead>
                      <TableHead>Next retry</TableHead>
                      <TableHead>Resolved at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {dlq.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No dead-letter messages.</TableCell>
                      </TableRow>
                    ) : null}
                    {dlq.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.adapterCode}</TableCell>
                        <TableCell>{row.errorReason ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.retryCount}</TableCell>
                        <TableCell>{row.nextRetryAt ?? '-'}</TableCell>
                        <TableCell>{row.resolvedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="adapterhub:write:hub">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {['OPEN', 'RETRYING'].includes(row.status) ? (
                                <>
                                  {row.status === 'OPEN' ? (
                                    <Button
                                      size="sm"
                                      variant="outline"
                                      disabled={busy === `dlq-${row.id}`}
                                      onClick={() => void act(`/adapter-hub/dlq/${row.id}/status`, `dlq-${row.id}`, { status: 'RETRYING' }, 'PATCH')}
                                    >
                                      Retry
                                    </Button>
                                  ) : null}
                                  <Button
                                    size="sm"
                                    disabled={busy === `dlq-${row.id}`}
                                    onClick={() => void act(`/adapter-hub/dlq/${row.id}/status`, `dlq-${row.id}`, { status: 'RESOLVED' }, 'PATCH')}
                                  >
                                    Resolve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `dlq-${row.id}`}
                                    onClick={() => void act(`/adapter-hub/dlq/${row.id}/status`, `dlq-${row.id}`, { status: 'IGNORED' }, 'PATCH')}
                                  >
                                    Ignore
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

              <Can anyOf="adapterhub:write:hub">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record DLQ message</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="DLQ adapter code" value={dlqForm.adapterCode} onChange={(e) => setDlqForm({ ...dlqForm, adapterCode: e.target.value })} />
                      <Input label="DLQ error reason" value={dlqForm.errorReason} onChange={(e) => setDlqForm({ ...dlqForm, errorReason: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="DLQ payload"
                      rows={2}
                      value={dlqForm.payload}
                      onChange={(e) => setDlqForm({ ...dlqForm, payload: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'dlq' || !dlqForm.adapterCode.trim()} onClick={() => void createDlq()}>
                        Open DLQ message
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
                      <TableHead>DLQ message</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Requested at</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead>Notes</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {replays.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No replay jobs.</TableCell>
                      </TableRow>
                    ) : null}
                    {replays.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.dlqMessageId ? row.dlqMessageId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.requestedAt ?? '-'}</TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>{row.notes ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="adapterhub:manage:replay">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {['QUEUED', 'RUNNING'].includes(row.status) ? (
                                <>
                                  {row.status === 'QUEUED' ? (
                                    <Button
                                      size="sm"
                                      variant="outline"
                                      disabled={busy === `replay-${row.id}`}
                                      onClick={() => void act(`/adapter-hub/replays/${row.id}/status`, `replay-${row.id}`, { status: 'RUNNING' }, 'PATCH')}
                                    >
                                      Start
                                    </Button>
                                  ) : null}
                                  <Button
                                    size="sm"
                                    disabled={busy === `replay-${row.id}`}
                                    onClick={() => void act(`/adapter-hub/replays/${row.id}/status`, `replay-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `replay-${row.id}`}
                                    onClick={() => void act(`/adapter-hub/replays/${row.id}/status`, `replay-${row.id}`, { status: 'FAILED' }, 'PATCH')}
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

              <Can anyOf="adapterhub:manage:replay">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue replay</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Replay DLQ message ID" value={replayForm.dlqMessageId} onChange={(e) => setReplayForm({ ...replayForm, dlqMessageId: e.target.value })} />
                      <Input label="Replay notes" value={replayForm.notes} onChange={(e) => setReplayForm({ ...replayForm, notes: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'replay'} onClick={() => void createReplay()}>
                        Queue replay
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="webhooks">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Event type</TableHead>
                      <TableHead>Callback URL</TableHead>
                      <TableHead>Secret ref</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {webhooks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No webhook subscriptions.</TableCell>
                      </TableRow>
                    ) : null}
                    {webhooks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.eventType}</TableCell>
                        <TableCell>{row.callbackUrl}</TableCell>
                        <TableCell>{row.secretRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="adapterhub:write:hub">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `webhook-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/adapter-hub/webhooks/${row.id}/status`,
                                  `webhook-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'PAUSED' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Pause' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="adapterhub:write:hub">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add webhook subscription</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Webhook event type" value={webhookForm.eventType} onChange={(e) => setWebhookForm({ ...webhookForm, eventType: e.target.value })} />
                      <Input label="Callback URL" value={webhookForm.callbackUrl} onChange={(e) => setWebhookForm({ ...webhookForm, callbackUrl: e.target.value })} />
                      <Input label="Secret ref" value={webhookForm.secretRef} onChange={(e) => setWebhookForm({ ...webhookForm, secretRef: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'webhook' || !webhookForm.eventType.trim() || !webhookForm.callbackUrl.trim()}
                        onClick={() => void createWebhook()}
                      >
                        Save webhook
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="clients">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Client name</TableHead>
                      <TableHead>Client ID</TableHead>
                      <TableHead>Scopes</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {clients.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No API clients registered.</TableCell>
                      </TableRow>
                    ) : null}
                    {clients.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.clientName}</TableCell>
                        <TableCell>{row.clientId}</TableCell>
                        <TableCell>{row.scopes ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="adapterhub:write:hub">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Register API client</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Client name" value={clientForm.clientName} onChange={(e) => setClientForm({ ...clientForm, clientName: e.target.value })} />
                      <Input label="Client ID" value={clientForm.clientId} onChange={(e) => setClientForm({ ...clientForm, clientId: e.target.value })} />
                      <Input label="Client scopes" value={clientForm.scopes} onChange={(e) => setClientForm({ ...clientForm, scopes: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'client' || !clientForm.clientName.trim() || !clientForm.clientId.trim()} onClick={() => void createClient()}>
                        Save API client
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
                      <TableHead>Adapter</TableHead>
                      <TableHead>Certification type</TableHead>
                      <TableHead>Certificate ref</TableHead>
                      <TableHead>Valid until</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Verified at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {certifications.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No certification records.</TableCell>
                      </TableRow>
                    ) : null}
                    {certifications.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.adapterCode}</TableCell>
                        <TableCell>{row.certificationType}</TableCell>
                        <TableCell>{row.certificateRef ?? '-'}</TableCell>
                        <TableCell>{row.validUntil ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.verifiedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="adapterhub:write:hub">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'CERTIFIED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `cert-${row.id}`}
                                  onClick={() => void act(`/adapter-hub/certifications/${row.id}/status`, `cert-${row.id}`, { status: 'CERTIFIED' }, 'PATCH')}
                                >
                                  Certify
                                </Button>
                              ) : null}
                              {row.status !== 'EXPIRED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `cert-${row.id}`}
                                  onClick={() => void act(`/adapter-hub/certifications/${row.id}/status`, `cert-${row.id}`, { status: 'EXPIRED' }, 'PATCH')}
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

              <Can anyOf="adapterhub:write:hub">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record certification</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Certification adapter code" value={certForm.adapterCode} onChange={(e) => setCertForm({ ...certForm, adapterCode: e.target.value })} />
                      <Input label="Certification type" value={certForm.certificationType} onChange={(e) => setCertForm({ ...certForm, certificationType: e.target.value })} />
                      <Input label="Certificate ref" value={certForm.certificateRef} onChange={(e) => setCertForm({ ...certForm, certificateRef: e.target.value })} />
                      <Input label="Valid until" type="date" value={certForm.validUntil} onChange={(e) => setCertForm({ ...certForm, validUntil: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'cert' || !certForm.adapterCode.trim() || !certForm.certificationType.trim()}
                        onClick={() => void createCertification()}
                      >
                        Save certification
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
