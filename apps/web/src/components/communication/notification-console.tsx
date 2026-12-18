'use client';

import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  Select,
  Stack,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { PatientPicker, type PatientOption } from '@/components/patient-picker';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface ProviderConfigView {
  channel: string;
  provider: string;
  enabled: boolean;
  mode: string;
  liveReady: boolean;
  config: Record<string, string | null>;
  secretsConfigured: string[];
  supportedProviders: string[];
  updatedAt: string | null;
}

interface NotificationTemplateView {
  id: string | null;
  code: string;
  name: string;
  subject: string | null;
  body: string;
  enabled: boolean;
  hospitalOverride: boolean;
}

interface NotificationRequestView {
  id: string | null;
  patientId: string | null;
  recipientAddress: string | null;
  channel: string;
  type: string;
  title: string;
  body: string | null;
  status: string;
  providerRef: string | null;
  errorMessage: string | null;
  templateCode: string | null;
  provider: string | null;
  attemptCount: number;
  maxAttempts: number;
  lastAttemptAt: string | null;
  nextAttemptAt: string | null;
  createdAt: string | null;
}

const CHANNELS = ['sms', 'whatsapp', 'email', 'push'];

const PROVIDER_FIELDS: Record<string, Record<string, Array<{ key: string; label: string; secret?: boolean }>>> = {
  sms: {
    sandbox: [],
    twilio: [
      { key: 'accountSid', label: 'Twilio account SID' },
      { key: 'authToken', label: 'Twilio auth token', secret: true },
      { key: 'fromNumber', label: 'Twilio from number' },
      { key: 'baseUrl', label: 'Twilio base URL (optional)' },
    ],
    generic_http: [
      { key: 'url', label: 'Provider URL' },
      { key: 'apiKey', label: 'API key', secret: true },
    ],
  },
  whatsapp: {
    sandbox: [],
    whatsapp_cloud: [
      { key: 'accessToken', label: 'WhatsApp Cloud access token', secret: true },
      { key: 'phoneNumberId', label: 'Phone number ID' },
      { key: 'apiVersion', label: 'Graph API version (optional)' },
      { key: 'baseUrl', label: 'Graph base URL (optional)' },
    ],
    generic_http: [
      { key: 'url', label: 'Provider URL' },
      { key: 'apiKey', label: 'API key', secret: true },
    ],
  },
  email: {
    sandbox: [],
    smtp: [
      { key: 'host', label: 'SMTP host' },
      { key: 'port', label: 'SMTP port' },
      { key: 'username', label: 'SMTP username' },
      { key: 'password', label: 'SMTP password', secret: true },
      { key: 'from', label: 'From address' },
    ],
  },
  push: {
    sandbox: [],
    generic_http: [
      { key: 'url', label: 'Provider URL' },
      { key: 'apiKey', label: 'API key', secret: true },
    ],
  },
};

const PROVIDER_LABELS: Record<string, string> = {
  sandbox: 'Sandbox (simulate)',
  twilio: 'Twilio SMS',
  whatsapp_cloud: 'WhatsApp Cloud API',
  smtp: 'SMTP email',
  generic_http: 'Generic HTTP',
};

function formatDateTime(value: string | null | undefined): string {
  if (!value) return '-';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

function statusVariant(status: string): 'success' | 'critical' | 'warning' | 'neutral' | 'information' {
  if (status === 'SENT') return 'success';
  if (status === 'FAILED') return 'critical';
  if (status === 'BLOCKED_NO_CONSENT' || status === 'DEFERRED_DND') return 'warning';
  if (status.startsWith('SKIPPED')) return 'neutral';
  return 'information';
}

function parseVariables(raw: string): Record<string, string> | undefined {
  const pairs = raw
    .split(/[,\n]/)
    .map((entry) => entry.trim())
    .filter(Boolean)
    .map((entry) => {
      const index = entry.indexOf('=');
      return index > 0 ? ([entry.slice(0, index).trim(), entry.slice(index + 1).trim()] as const) : null;
    })
    .filter((entry): entry is readonly [string, string] => entry !== null);
  return pairs.length > 0 ? Object.fromEntries(pairs) : undefined;
}

/** Configure outbound providers, test/send messages and inspect the dispatch ledger. */
export function NotificationConsole({ apiFetch }: { apiFetch: ApiFetch }) {
  const [providers, setProviders] = useState<ProviderConfigView[]>([]);
  const [templates, setTemplates] = useState<NotificationTemplateView[]>([]);
  const [requests, setRequests] = useState<NotificationRequestView[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [channel, setChannel] = useState('sms');
  const [provider, setProvider] = useState('sandbox');
  const [enabled, setEnabled] = useState(true);
  const [configFields, setConfigFields] = useState<Record<string, string>>({});
  const [testTo, setTestTo] = useState('');

  const [sendForm, setSendForm] = useState({
    patientId: '',
    channel: 'sms',
    recipientAddress: '',
    templateCode: 'appointment_confirmation',
    title: '',
    body: '',
    variables: '',
  });
  const [logPatientId, setLogPatientId] = useState('');
  const [sendPatient, setSendPatient] = useState<PatientOption | null>(null);
  const [logPatient, setLogPatient] = useState<PatientOption | null>(null);

  const loadProviders = useCallback(async () => {
    try {
      const rows = await apiFetch<ProviderConfigView[]>('/notifications/providers');
      setProviders(Array.isArray(rows) ? rows : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load providers');
    }
  }, [apiFetch]);

  const loadTemplates = useCallback(async () => {
    try {
      const rows = await apiFetch<NotificationTemplateView[]>('/notifications/templates');
      setTemplates(Array.isArray(rows) ? rows : []);
    } catch {
      setTemplates([]);
    }
  }, [apiFetch]);

  const loadRequests = useCallback(async () => {
    try {
      const query = logPatientId.trim() ? `?patientId=${encodeURIComponent(logPatientId.trim())}` : '';
      const rows = await apiFetch<NotificationRequestView[]>(`/notifications/requests${query}`);
      setRequests(Array.isArray(rows) ? rows : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load dispatch logs');
    }
  }, [apiFetch, logPatientId]);

  useEffect(() => {
    void loadProviders();
    void loadTemplates();
  }, [loadProviders, loadTemplates]);

  useEffect(() => {
    void loadRequests();
  }, [loadRequests]);

  const activeProvider = useMemo(() => providers.find((row) => row.channel === channel) ?? null, [providers, channel]);

  useEffect(() => {
    if (!activeProvider) {
      setProvider('sandbox');
      setEnabled(true);
      setConfigFields({});
      return;
    }
    setProvider(activeProvider.provider);
    setEnabled(activeProvider.enabled);
    const next: Record<string, string> = {};
    Object.entries(activeProvider.config ?? {}).forEach(([key, value]) => {
      next[key] = activeProvider.secretsConfigured?.includes(key) ? '' : (value ?? '');
    });
    setConfigFields(next);
  }, [activeProvider]);

  const fields = PROVIDER_FIELDS[channel]?.[provider] ?? [];

  function changeChannel(nextChannel: string) {
    setChannel(nextChannel);
    setProvider(providers.find((row) => row.channel === nextChannel)?.provider ?? 'sandbox');
    setConfigFields({});
    setTestTo('');
  }

  function changeProvider(nextProvider: string) {
    setProvider(nextProvider);
    const existing = activeProvider?.config ?? {};
    const next: Record<string, string> = {};
    (PROVIDER_FIELDS[channel]?.[nextProvider] ?? []).forEach((field) => {
      const isSetSecret = Boolean(field.secret && activeProvider?.secretsConfigured?.includes(field.key));
      next[field.key] = isSetSecret ? '' : (existing[field.key] ?? '');
    });
    setConfigFields(next);
  }

  async function saveProvider() {
    setBusy('provider-save');
    setError(null);
    setNotice(null);
    try {
      await apiFetch<ProviderConfigView>(`/notifications/providers/${channel}`, {
        method: 'PUT',
        body: JSON.stringify({ provider, enabled, config: configFields }),
      });
      setNotice(`${channel.toUpperCase()} provider saved.`);
      await loadProviders();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save provider');
    } finally {
      setBusy(null);
    }
  }

  async function testProvider() {
    if (!testTo.trim()) {
      setError('Enter a destination address to send the test.');
      return;
    }
    setBusy('provider-test');
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<NotificationRequestView>(`/notifications/providers/${channel}/test`, {
        method: 'POST',
        body: JSON.stringify({ to: testTo.trim() }),
      });
      setNotice(`Test ${result.status} via ${result.provider ?? 'provider'}${result.providerRef ? ` (${result.providerRef})` : ''}.`);
      await loadRequests();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Provider test failed');
    } finally {
      setBusy(null);
    }
  }

  async function sendMessage() {
    setBusy('send');
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<NotificationRequestView>('/notifications/send', {
        method: 'POST',
        body: JSON.stringify({
          patientId: sendForm.patientId.trim() || undefined,
          channel: sendForm.channel,
          recipientAddress: sendForm.recipientAddress.trim() || undefined,
          templateCode: sendForm.templateCode || undefined,
          title: sendForm.title.trim() || undefined,
          body: sendForm.body.trim() || undefined,
          variables: parseVariables(sendForm.variables),
        }),
      });
      setNotice(`Dispatch ${result.status} (${result.channel}).`);
      await loadRequests();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to send the notification');
    } finally {
      setBusy(null);
    }
  }

  async function retry(row: NotificationRequestView) {
    if (!row.id) return;
    setBusy(row.id);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<NotificationRequestView>(`/notifications/requests/${row.id}/retry`, {
        method: 'POST',
        body: '{}',
      });
      setNotice(`Retry ${result.status} (attempt ${result.attemptCount}/${result.maxAttempts}).`);
      await loadRequests();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Retry failed');
    } finally {
      setBusy(null);
    }
  }

  return (
    <Stack gap={16}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <ContentPanel>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 12, marginBottom: 10 }}>
          <h2 style={{ margin: 0, fontSize: 16 }}>Outbound provider configuration</h2>
          {activeProvider ? (
            <Badge variant={activeProvider.mode === 'LIVE' ? 'success' : activeProvider.mode === 'DISABLED' ? 'neutral' : 'warning'}>
              {activeProvider.mode}
            </Badge>
          ) : null}
        </div>
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
          <div style={{ width: 150 }}>
            <Select label="Channel" value={channel} onChange={(e) => changeChannel(e.target.value)}>
              {CHANNELS.map((entry) => (
                <option key={entry} value={entry}>
                  {entry.toUpperCase()}
                </option>
              ))}
            </Select>
          </div>
          <div style={{ width: 210 }}>
            <Select label="Provider" value={provider} onChange={(e) => changeProvider(e.target.value)}>
              {(activeProvider?.supportedProviders ?? ['sandbox']).map((entry) => (
                <option key={entry} value={entry}>
                  {PROVIDER_LABELS[entry] ?? entry}
                </option>
              ))}
            </Select>
          </div>
          <Button size="sm" variant={enabled ? 'primary' : 'outline'} onClick={() => setEnabled((value) => !value)}>
            {enabled ? 'Enabled' : 'Disabled'}
          </Button>
        </div>
        {fields.length > 0 ? (
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
            {fields.map((field) => {
              const secretSet = Boolean(field.secret && activeProvider?.secretsConfigured?.includes(field.key));
              return (
                <div key={field.key} style={{ width: 230 }}>
                  <Input
                    label={field.label}
                    type={field.secret ? 'password' : 'text'}
                    value={configFields[field.key] ?? ''}
                    placeholder={secretSet ? 'Saved - leave blank to keep' : undefined}
                    onChange={(e) => setConfigFields({ ...configFields, [field.key]: e.target.value })}
                  />
                </div>
              );
            })}
          </div>
        ) : (
          <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)', marginBottom: 12 }}>
            Sandbox mode simulates delivery and records the attempt as SENT with provider=sandbox.
          </div>
        )}
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
          <Can anyOf="notification:manage:provider">
            <Button loading={busy === 'provider-save'} onClick={() => void saveProvider()}>
              Save provider
            </Button>
          </Can>
          <Can anyOf="notification:send:notification">
            <div style={{ width: 240 }}>
              <Input label="Test destination" value={testTo} onChange={(e) => setTestTo(e.target.value)} placeholder="Phone or email" />
            </div>
            <Button variant="outline" loading={busy === 'provider-test'} onClick={() => void testProvider()}>
              Send test
            </Button>
          </Can>
        </div>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Send notification</h2>
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
          <div style={{ width: 280 }}>
            <PatientPicker
              apiFetch={apiFetch}
              label="Patient"
              value={sendPatient}
              onSelect={(patient) => {
                setSendPatient(patient);
                setSendForm((current) => ({ ...current, patientId: patient.id }));
              }}
              onClear={() => {
                setSendPatient(null);
                setSendForm((current) => ({ ...current, patientId: '' }));
              }}
            />
          </div>
          <div style={{ width: 130 }}>
            <Select
              label="Send channel"
              value={sendForm.channel}
              onChange={(e) => setSendForm({ ...sendForm, channel: e.target.value })}
            >
              {CHANNELS.map((entry) => (
                <option key={entry} value={entry}>
                  {entry.toUpperCase()}
                </option>
              ))}
            </Select>
          </div>
          <div style={{ width: 250 }}>
            <Select
              label="Template"
              value={sendForm.templateCode}
              onChange={(e) => setSendForm({ ...sendForm, templateCode: e.target.value })}
            >
              <option value="">Custom message</option>
              {templates.map((template) => (
                <option key={template.code} value={template.code}>
                  {template.name}
                </option>
              ))}
            </Select>
          </div>
          <div style={{ width: 230 }}>
            <Input
              label="Recipient address (optional)"
              value={sendForm.recipientAddress}
              onChange={(e) => setSendForm({ ...sendForm, recipientAddress: e.target.value })}
            />
          </div>
        </div>
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
          <div style={{ flex: 1, minWidth: 220 }}>
            <Input
              label="Custom title"
              value={sendForm.title}
              onChange={(e) => setSendForm({ ...sendForm, title: e.target.value })}
            />
          </div>
          <div style={{ flex: 1, minWidth: 240 }}>
            <Input
              label="Custom body"
              value={sendForm.body}
              onChange={(e) => setSendForm({ ...sendForm, body: e.target.value })}
            />
          </div>
          <div style={{ flex: 1, minWidth: 220 }}>
            <Input
              label="Variables"
              value={sendForm.variables}
              placeholder="tokenNumber=A-12, appointmentTime=10:30"
              onChange={(e) => setSendForm({ ...sendForm, variables: e.target.value })}
            />
          </div>
          <Can anyOf="notification:send:notification">
            <Button loading={busy === 'send'} onClick={() => void sendMessage()}>
              Send notification
            </Button>
          </Can>
        </div>
        <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
          Outbound sends pass the patient&apos;s per-channel consent and DND gates; a blocked attempt still appears in the ledger.
        </div>
      </ContentPanel>

      <ContentPanel>
        <div style={{ display: 'flex', alignItems: 'flex-end', gap: 8, flexWrap: 'wrap', marginBottom: 10 }}>
          <h2 style={{ margin: 0, fontSize: 16, flex: 1 }}>Dispatch logs</h2>
          <div style={{ width: 280 }}>
            <PatientPicker
              apiFetch={apiFetch}
              label="Filter by patient"
              value={logPatient}
              onSelect={(patient) => {
                setLogPatient(patient);
                setLogPatientId(patient.id);
              }}
              onClear={() => {
                setLogPatient(null);
                setLogPatientId('');
              }}
            />
          </div>
          <Button size="sm" variant="outline" onClick={() => void loadRequests()}>
            Refresh logs
          </Button>
        </div>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Created</TableHead>
              <TableHead>Type / template</TableHead>
              <TableHead>Channel</TableHead>
              <TableHead>Recipient</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Provider</TableHead>
              <TableHead>Attempts</TableHead>
              <TableHead>Error</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {requests.length === 0 ? (
              <TableRow>
                <TableCell colSpan={9}>No dispatch attempts yet.</TableCell>
              </TableRow>
            ) : (
              requests.map((row) => (
                <TableRow key={row.id ?? `${row.channel}-${row.createdAt}`}>
                  <TableCell>{formatDateTime(row.createdAt)}</TableCell>
                  <TableCell>{row.templateCode ?? row.type}</TableCell>
                  <TableCell>{row.channel}</TableCell>
                  <TableCell>{row.recipientAddress ?? row.patientId?.slice(0, 8) ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={statusVariant(row.status)} size="sm">
                      {row.status}
                    </Badge>
                  </TableCell>
                  <TableCell>{row.provider ?? '-'}</TableCell>
                  <TableCell>
                    {row.attemptCount}/{row.maxAttempts}
                  </TableCell>
                  <TableCell>{row.errorMessage ?? '-'}</TableCell>
                  <TableCell>
                    {row.status !== 'SENT' && row.id ? (
                      <Can anyOf="notification:send:notification">
                        <Button size="sm" variant="outline" loading={busy === row.id} onClick={() => void retry(row)}>
                          Retry
                        </Button>
                      </Can>
                    ) : null}
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>
    </Stack>
  );
}
