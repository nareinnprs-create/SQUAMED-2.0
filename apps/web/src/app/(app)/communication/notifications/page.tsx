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
import { PatientPicker, type PatientOption } from '@/components/patient-picker';
import { useApi } from '@/lib/use-api';

interface ProviderView {
  channel: string;
  provider: string;
  enabled: boolean;
  mode: string;
  liveReady: boolean;
  config: Record<string, string | null>;
  secretsConfigured: string[];
  supportedProviders: string[];
  failoverProvider: string | null;
  failoverMode: string | null;
  failoverConfig: Record<string, string | null>;
  failoverSecretsConfigured: string[];
}

interface TemplateView {
  code: string;
  name: string;
  subject: string | null;
  body: string;
  enabled: boolean;
  hospitalOverride: boolean;
}

interface RequestView {
  id: string;
  patientId: string | null;
  recipientAddress: string | null;
  channel: string;
  type: string;
  title: string;
  status: string;
  provider: string | null;
  attemptCount: number;
  maxAttempts: number;
  receiptStatus: string | null;
  deliveredAt: string | null;
  errorMessage: string | null;
  createdAt: string | null;
}

interface PreferenceRow {
  id: string;
  category: string;
  channel: string;
  enabled: boolean;
  quietStartHour: number | null;
  quietEndHour: number | null;
}

const CHANNELS = ['sms', 'whatsapp', 'email', 'push'];
const PREF_CHANNELS = ['sms', 'whatsapp', 'email', 'push', 'in_app'];
const CATEGORIES = ['all', 'appointments', 'results', 'billing', 'campaign_reminder', 'critical'];

function parseConfig(raw: string): Record<string, string> {
  const trimmed = raw.trim();
  if (!trimmed) return {};
  const parsed = JSON.parse(trimmed);
  if (typeof parsed !== 'object' || parsed === null || Array.isArray(parsed)) throw new Error('Config must be a JSON object');
  const out: Record<string, string> = {};
  Object.entries(parsed).forEach(([k, v]) => {
    out[k] = v == null ? '' : String(v);
  });
  return out;
}

export default function NotificationSettingsPage() {
  const { apiFetch, isReady } = useApi();
  const [tab, setTab] = useState('providers');
  const [providers, setProviders] = useState<ProviderView[]>([]);
  const [templates, setTemplates] = useState<TemplateView[]>([]);
  const [requests, setRequests] = useState<RequestView[]>([]);
  const [preferences, setPreferences] = useState<PreferenceRow[]>([]);
  const [prefPatient, setPrefPatient] = useState<PatientOption | null>(null);
  const [receipts, setReceipts] = useState<Array<Record<string, unknown>>>([]);
  const [selectedRequest, setSelectedRequest] = useState<RequestView | null>(null);

  const [channel, setChannel] = useState('sms');
  const [providerForm, setProviderForm] = useState({ provider: 'sandbox', enabled: true, failoverProvider: '', config: '{}', failoverConfig: '{}' });
  const [templateCode, setTemplateCode] = useState('');
  const [templateForm, setTemplateForm] = useState({ name: '', subject: '', body: '', enabled: true });
  const [previewVars, setPreviewVars] = useState('{"patientName":"Asha","hospitalName":"SQUAMED"}');
  const [preview, setPreview] = useState<{ title: string; body: string } | null>(null);
  const [newTemplate, setNewTemplate] = useState({ code: '', name: '', subject: '', body: '' });
  const [receiptForm, setReceiptForm] = useState({ status: 'DELIVERED', detail: '' });

  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const loadProviders = useCallback(async () => {
    try {
      const rows = await apiFetch<ProviderView[]>('/notifications/providers');
      setProviders(Array.isArray(rows) ? rows : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load providers');
    }
  }, [apiFetch]);

  const loadTemplates = useCallback(async () => {
    try {
      const rows = await apiFetch<TemplateView[]>('/notifications/templates');
      setTemplates(Array.isArray(rows) ? rows : []);
    } catch {
      setTemplates([]);
    }
  }, [apiFetch]);

  const loadRequests = useCallback(async () => {
    try {
      const rows = await apiFetch<RequestView[]>('/notifications/requests');
      setRequests(Array.isArray(rows) ? rows : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load dispatch log');
    }
  }, [apiFetch]);

  const loadPreferences = useCallback(
    async (patientId: string) => {
      if (!patientId) {
        setPreferences([]);
        return;
      }
      try {
        const rows = await apiFetch<PreferenceRow[]>(`/notifications/preferences?patientId=${encodeURIComponent(patientId)}`);
        setPreferences(Array.isArray(rows) ? rows : []);
      } catch (e) {
        setError(e instanceof Error ? e.message : 'Failed to load preferences');
      }
    },
    [apiFetch],
  );

  useEffect(() => {
    if (!isReady) return;
    void loadProviders();
    void loadTemplates();
    void loadRequests();
  }, [isReady, loadProviders, loadTemplates, loadRequests]);

  useEffect(() => {
    const current = providers.find((p) => p.channel === channel);
    if (!current) {
      setProviderForm({ provider: 'sandbox', enabled: true, failoverProvider: '', config: '{}', failoverConfig: '{}' });
      return;
    }
    setProviderForm({
      provider: current.provider,
      enabled: current.enabled,
      failoverProvider: current.failoverProvider ?? '',
      config: JSON.stringify(current.config ?? {}, null, 2),
      failoverConfig: JSON.stringify(current.failoverConfig ?? {}, null, 2),
    });
  }, [providers, channel]);

  const activeProvider = providers.find((p) => p.channel === channel) ?? null;

  async function saveProvider() {
    setBusy('provider');
    setError(null);
    setNotice(null);
    try {
      const config = parseConfig(providerForm.config);
      const failoverConfig = parseConfig(providerForm.failoverConfig);
      await apiFetch(`/notifications/providers/${channel}`, {
        method: 'PUT',
        body: JSON.stringify({
          provider: providerForm.provider,
          enabled: providerForm.enabled,
          config,
          failoverProvider: providerForm.failoverProvider || null,
          failoverConfig,
        }),
      });
      setNotice(`${channel.toUpperCase()} provider saved.`);
      await loadProviders();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not save provider');
    } finally {
      setBusy(null);
    }
  }

  function pickTemplate(row: TemplateView) {
    setTemplateCode(row.code);
    setTemplateForm({ name: row.name, subject: row.subject ?? '', body: row.body, enabled: row.enabled });
    setPreview(null);
  }

  async function saveTemplate(code: string, form: { name: string; subject: string; body: string; enabled?: boolean }) {
    setBusy(`template-${code}`);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`/notifications/templates/${encodeURIComponent(code)}`, {
        method: 'PUT',
        body: JSON.stringify({ name: form.name || undefined, subject: form.subject || undefined, body: form.body, enabled: form.enabled ?? true }),
      });
      setNotice(`Template ${code} saved.`);
      await loadTemplates();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not save template');
    } finally {
      setBusy(null);
    }
  }

  async function previewTemplate(code: string) {
    setBusy(`preview-${code}`);
    setError(null);
    try {
      const variables = parseConfig(previewVars);
      const result = await apiFetch<{ title: string; body: string }>(`/notifications/templates/${encodeURIComponent(code)}/preview`, {
        method: 'POST',
        body: JSON.stringify({ variables }),
      });
      setPreview(result);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Preview failed');
    } finally {
      setBusy(null);
    }
  }

  async function resetTemplate(code: string) {
    setBusy(`reset-${code}`);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`/notifications/templates/${encodeURIComponent(code)}`, { method: 'DELETE' });
      setNotice(`Hospital override for ${code} removed.`);
      await loadTemplates();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not reset template');
    } finally {
      setBusy(null);
    }
  }

  async function togglePreference(category: string, prefChannel: string) {
    if (!prefPatient) return;
    const existing = preferences.find((p) => p.category === category && p.channel === prefChannel);
    const enabled = existing ? !existing.enabled : false;
    setBusy(`pref-${category}-${prefChannel}`);
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/notifications/preferences', {
        method: 'PUT',
        body: JSON.stringify({ patientId: prefPatient.id, category, channel: prefChannel, enabled }),
      });
      await loadPreferences(prefPatient.id);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not save preference');
    } finally {
      setBusy(null);
    }
  }

  async function loadReceipts(request: RequestView) {
    setSelectedRequest(request);
    setError(null);
    try {
      const rows = await apiFetch<Array<Record<string, unknown>>>(`/notifications/requests/${request.id}/receipts`);
      setReceipts(Array.isArray(rows) ? rows : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not load receipts');
    }
  }

  async function recordReceipt() {
    if (!selectedRequest) return;
    setBusy('receipt');
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/notifications/receipts', {
        method: 'POST',
        body: JSON.stringify({ requestId: selectedRequest.id, status: receiptForm.status, detail: receiptForm.detail || null }),
      });
      setReceiptForm({ status: receiptForm.status, detail: '' });
      setNotice('Delivery receipt recorded.');
      await loadReceipts(selectedRequest);
      await loadRequests();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not record receipt');
    } finally {
      setBusy(null);
    }
  }

  async function retryRequest(request: RequestView) {
    setBusy(`retry-${request.id}`);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`/notifications/requests/${request.id}/retry`, { method: 'POST', body: '{}' });
      setNotice('Notification retried.');
      await loadRequests();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Retry failed');
    } finally {
      setBusy(null);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader title={t('Notification settings')} description="Providers with failover, preference centre, delivery receipts and template management." />
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Tabs value={tab} onValueChange={setTab}>
        <TabsList style={{ marginBottom: 16, flexWrap: 'wrap' }}>
          <TabsTrigger value="providers">Providers & failover</TabsTrigger>
          <TabsTrigger value="preferences">Preference centre</TabsTrigger>
          <TabsTrigger value="receipts">Dispatch & receipts</TabsTrigger>
          <TabsTrigger value="templates">Templates</TabsTrigger>
        </TabsList>

        <TabsContent value="providers">
          <Stack gap={16}>
            <ContentPanel>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center', marginBottom: 12 }}>
                <Select aria-label="Channel" value={channel} onChange={(e) => setChannel(e.target.value)}>
                  {CHANNELS.map((ch) => (
                    <option key={ch} value={ch}>
                      {ch.toUpperCase()}
                    </option>
                  ))}
                </Select>
                {activeProvider && (
                  <>
                    <Badge variant={activeProvider.mode === 'LIVE' ? 'success' : activeProvider.mode === 'DISABLED' ? 'critical' : 'warning'}>
                      {activeProvider.mode}
                    </Badge>
                    {activeProvider.failoverProvider && (
                      <Badge variant="information">
                        Failover: {activeProvider.failoverProvider} ({activeProvider.failoverMode ?? 'SANDBOX'})
                      </Badge>
                    )}
                  </>
                )}
              </div>
              <div style={{ display: 'grid', gap: 12, gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))' }}>
                <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
                  Primary provider
                  <Select
                    aria-label="Primary provider"
                    value={providerForm.provider}
                    onChange={(e) => setProviderForm({ ...providerForm, provider: e.target.value })}
                  >
                    {(activeProvider?.supportedProviders ?? ['sandbox']).map((p) => (
                      <option key={p} value={p}>
                        {p}
                      </option>
                    ))}
                  </Select>
                </label>
                <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
                  Failover provider
                  <Select
                    aria-label="Failover provider"
                    value={providerForm.failoverProvider}
                    onChange={(e) => setProviderForm({ ...providerForm, failoverProvider: e.target.value })}
                  >
                    <option value="">None</option>
                    {(activeProvider?.supportedProviders ?? ['sandbox']).map((p) => (
                      <option key={p} value={p}>
                        {p}
                      </option>
                    ))}
                  </Select>
                </label>
                <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 13, paddingTop: 22 }}>
                  <input
                    type="checkbox"
                    checked={providerForm.enabled}
                    onChange={(e) => setProviderForm({ ...providerForm, enabled: e.target.checked })}
                  />
                  Enabled
                </label>
              </div>
              <div style={{ display: 'grid', gap: 12, gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))', marginTop: 12 }}>
                <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
                  Primary config JSON (secrets are masked on read)
                  <Textarea
                    aria-label="Primary provider config JSON"
                    rows={7}
                    value={providerForm.config}
                    onChange={(e) => setProviderForm({ ...providerForm, config: e.target.value })}
                  />
                </label>
                <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
                  Failover config JSON
                  <Textarea
                    aria-label="Failover provider config JSON"
                    rows={7}
                    value={providerForm.failoverConfig}
                    onChange={(e) => setProviderForm({ ...providerForm, failoverConfig: e.target.value })}
                  />
                </label>
              </div>
              <Can anyOf="notification:manage:provider">
                <div style={{ marginTop: 12 }}>
                  <Button disabled={busy === 'provider'} onClick={() => void saveProvider()}>
                    {busy === 'provider' ? 'Saving...' : 'Save provider'}
                  </Button>
                </div>
              </Can>
            </ContentPanel>
          </Stack>
        </TabsContent>

        <TabsContent value="preferences">
          <ContentPanel>
            <div style={{ maxWidth: 360, marginBottom: 12 }}>
              <PatientPicker
                apiFetch={apiFetch}
                value={prefPatient}
                label="Patient"
                onSelect={(p) => {
                  setPrefPatient(p);
                  void loadPreferences(p.id);
                }}
                onClear={() => {
                  setPrefPatient(null);
                  setPreferences([]);
                }}
              />
            </div>
            {!prefPatient && <p style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Select a patient to manage their notification preferences.</p>}
            {prefPatient && (
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Category</TableHead>
                    {PREF_CHANNELS.map((ch) => (
                      <TableHead key={ch}>{ch}</TableHead>
                    ))}
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {CATEGORIES.map((category) => (
                    <TableRow key={category}>
                      <TableCell>{category}</TableCell>
                      {PREF_CHANNELS.map((ch) => {
                        const row = preferences.find((p) => p.category === category && p.channel === ch);
                        const state = row ? (row.enabled ? 'ON' : 'OFF') : 'DEFAULT';
                        return (
                          <TableCell key={ch}>
                            <Can anyOf="notification:manage:preference">
                              <Button
                                size="sm"
                                variant={row?.enabled ? 'primary' : 'outline'}
                                disabled={busy === `pref-${category}-${ch}`}
                                onClick={() => void togglePreference(category, ch)}
                              >
                                {state}
                              </Button>
                            </Can>
                          </TableCell>
                        );
                      })}
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            )}
          </ContentPanel>
        </TabsContent>

        <TabsContent value="receipts">
          <Stack gap={16}>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Dispatch ledger</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Channel</TableHead>
                    <TableHead>Recipient</TableHead>
                    <TableHead>Title</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead>Attempts</TableHead>
                    <TableHead>Receipt</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {requests.length === 0 && (
                    <TableRow>
                      <TableCell colSpan={7}>No dispatch requests yet.</TableCell>
                    </TableRow>
                  )}
                  {requests.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.channel}</TableCell>
                      <TableCell>{row.recipientAddress ?? row.patientId?.slice(0, 8) ?? '-'}</TableCell>
                      <TableCell>{row.title}</TableCell>
                      <TableCell>
                        <Badge variant={row.status === 'SENT' ? 'success' : row.status === 'FAILED' ? 'critical' : 'warning'}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        {row.attemptCount} / {row.maxAttempts}
                      </TableCell>
                      <TableCell>
                        {row.receiptStatus ? (
                          <Badge variant={row.receiptStatus === 'DELIVERED' || row.receiptStatus === 'READ' ? 'success' : 'warning'}>
                            {row.receiptStatus}
                          </Badge>
                        ) : (
                          '-'
                        )}
                      </TableCell>
                      <TableCell>
                        <Can anyOf="notification:send:notification">
                          <div style={{ display: 'flex', gap: 6 }}>
                            <Button size="sm" variant="outline" onClick={() => void loadReceipts(row)}>
                              Receipts
                            </Button>
                            {row.status === 'FAILED' && (
                              <Button size="sm" disabled={busy === `retry-${row.id}`} onClick={() => void retryRequest(row)}>
                                Retry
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

            {selectedRequest && (
              <ContentPanel>
                <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Receipts for {selectedRequest.title}</h2>
                {receipts.length === 0 ? (
                  <p style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No receipts recorded yet.</p>
                ) : (
                  <div style={{ display: 'grid', gap: 6 }}>
                    {receipts.map((r) => (
                      <div key={String(r.id)} style={{ fontSize: 13, display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                        <Badge variant="information">{String(r.status)}</Badge>
                        <span>{String(r.provider ?? '-')}</span>
                        <span>{String(r.detail ?? '')}</span>
                        <span>{r.receivedAt ? new Date(String(r.receivedAt)).toLocaleString() : ''}</span>
                      </div>
                    ))}
                  </div>
                )}
                <Can anyOf="notification:send:notification">
                  <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginTop: 12 }}>
                    <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
                      Receipt status
                      <Select aria-label="Receipt status" value={receiptForm.status} onChange={(e) => setReceiptForm({ ...receiptForm, status: e.target.value })}>
                        <option value="DELIVERED">DELIVERED</option>
                        <option value="READ">READ</option>
                        <option value="FAILED">FAILED</option>
                        <option value="UNDELIVERED">UNDELIVERED</option>
                      </Select>
                    </label>
                    <Input
                      label="Detail"
                      value={receiptForm.detail}
                      onChange={(e) => setReceiptForm({ ...receiptForm, detail: e.target.value })}
                    />
                    <Button disabled={busy === 'receipt'} onClick={() => void recordReceipt()}>
                      Record receipt
                    </Button>
                  </div>
                </Can>
              </ContentPanel>
            )}
          </Stack>
        </TabsContent>

        <TabsContent value="templates">
          <Stack gap={16}>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Templates</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Code</TableHead>
                    <TableHead>Name</TableHead>
                    <TableHead>Subject</TableHead>
                    <TableHead>Scope</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {templates.map((row) => (
                    <TableRow key={row.code}>
                      <TableCell>
                        <code>{row.code}</code>
                      </TableCell>
                      <TableCell>{row.name}</TableCell>
                      <TableCell>{row.subject ?? '-'}</TableCell>
                      <TableCell>{row.hospitalOverride ? 'Hospital override' : 'Global'}</TableCell>
                      <TableCell>
                        <Badge variant={row.enabled ? 'success' : 'neutral'}>{row.enabled ? 'ENABLED' : 'DISABLED'}</Badge>
                      </TableCell>
                      <TableCell>
                        <div style={{ display: 'flex', gap: 6 }}>
                          <Button size="sm" variant="outline" onClick={() => pickTemplate(row)}>
                            Edit
                          </Button>
                          <Can anyOf="notification:manage:template">
                            {row.hospitalOverride && (
                              <Button size="sm" variant="outline" disabled={busy === `reset-${row.code}`} onClick={() => void resetTemplate(row.code)}>
                                Reset
                              </Button>
                            )}
                          </Can>
                        </div>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>

            {templateCode && (
              <ContentPanel>
                <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Edit template: {templateCode}</h2>
                <div style={{ display: 'grid', gap: 10 }}>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 10 }}>
                    <Input label="Name" value={templateForm.name} onChange={(e) => setTemplateForm({ ...templateForm, name: e.target.value })} />
                    <Input label="Subject" value={templateForm.subject} onChange={(e) => setTemplateForm({ ...templateForm, subject: e.target.value })} />
                  </div>
                  <Textarea
                    aria-label="Template body"
                    rows={4}
                    value={templateForm.body}
                    onChange={(e) => setTemplateForm({ ...templateForm, body: e.target.value })}
                  />
                  <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 13 }}>
                    <input
                      type="checkbox"
                      checked={templateForm.enabled}
                      onChange={(e) => setTemplateForm({ ...templateForm, enabled: e.target.checked })}
                    />
                    Enabled
                  </label>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 10 }}>
                    <Input label="Preview variables JSON" value={previewVars} onChange={(e) => setPreviewVars(e.target.value)} />
                    <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                      <Can anyOf="notification:manage:template">
                        <Button disabled={busy === `template-${templateCode}`} onClick={() => void saveTemplate(templateCode, templateForm)}>
                          Save template
                        </Button>
                      </Can>
                      <Can anyOf="notification:send:notification">
                        <Button variant="outline" disabled={busy === `preview-${templateCode}`} onClick={() => void previewTemplate(templateCode)}>
                          Preview
                        </Button>
                      </Can>
                    </div>
                  </div>
                  {preview && (
                    <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
                      <div style={{ fontWeight: 600 }}>{preview.title}</div>
                      <p style={{ margin: '6px 0 0', fontSize: 13 }}>{preview.body}</p>
                    </div>
                  )}
                </div>
              </ContentPanel>
            )}

            <Can anyOf="notification:manage:template">
              <ContentPanel>
                <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create / override template</h2>
                <div style={{ display: 'grid', gap: 10 }}>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: 10 }}>
                    <Input label="Code" value={newTemplate.code} onChange={(e) => setNewTemplate({ ...newTemplate, code: e.target.value.toLowerCase() })} />
                    <Input label="Name" value={newTemplate.name} onChange={(e) => setNewTemplate({ ...newTemplate, name: e.target.value })} />
                    <Input label="Subject" value={newTemplate.subject} onChange={(e) => setNewTemplate({ ...newTemplate, subject: e.target.value })} />
                  </div>
                  <Textarea
                    aria-label="New template body"
                    rows={3}
                    placeholder="Dear {{patientName}}, ..."
                    value={newTemplate.body}
                    onChange={(e) => setNewTemplate({ ...newTemplate, body: e.target.value })}
                  />
                  <div>
                    <Button
                      disabled={busy === `template-${newTemplate.code}` || !newTemplate.code.trim() || !newTemplate.body.trim()}
                      onClick={() => void saveTemplate(newTemplate.code.trim(), { ...newTemplate, enabled: true })}
                    >
                      Save template
                    </Button>
                  </div>
                </div>
              </ContentPanel>
            </Can>
          </Stack>
        </TabsContent>
      </Tabs>
    </div>
  );
}
