'use client';

import { useCallback, useEffect, useState } from 'react';
import type { ReactNode } from 'react';
import {
  Badge,
  Button,
  Card,
  CardContent,
  CardHeader,
  EmptyState,
  Input,
  Modal,
  Select,
  Spinner,
  Stack,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  t,
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { Can } from '@/components/can';
import { statusLabel } from '@/lib/labels';

export interface DeveloperDto {
  id: string;
  name: string;
  email: string;
  organization: string | null;
  status: string;
}

export interface AppDto {
  id: string;
  developerId: string;
  hospitalId: string | null;
  name: string;
  description: string | null;
  scopes: string[];
  status: string;
}

export interface CredentialDto {
  id: string;
  appId: string;
  keyPrefix: string;
  scopes: string[];
  status: string;
  expiresAt: string | null;
  lastUsedAt: string | null;
}

export interface IssuedCredentialDto {
  credential: CredentialDto;
  secret: string;
}

export interface WebhookDto {
  id: string;
  appId: string;
  url: string;
  eventTypes: string[];
  status: string;
}

export interface DeliveryDto {
  id: string;
  eventId: string;
  eventType: string;
  status: string;
  attempts: number;
  lastError: string | null;
}

export interface AgentDto {
  id: string;
  appId: string;
  code: string;
  name: string;
  status: string;
  tools: string[];
  events: string[];
  dailyCostCapUsd: number;
  suspendedReason: string | null;
}

export const SUGGESTED_SCOPES = [
  'patient:read:patient',
  'patient:write:patient',
  'encounter:read:encounter',
  'orders:read:order',
  'orders:write:order',
  'laboratory:read:lab',
  'radiology:read:worklist',
  'pharmacy:read:stock',
  'billing:read:invoice',
  'communication:read:message',
  'scheduling:read:appointment',
  'task:manage:task',
];

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

/** Scopes and event types are both typed as one line; commas, semicolons and whitespace separate them. */
export function parseList(input: string): string[] {
  const seen = new Set<string>();
  return input
    .split(/[,;\s]+/)
    .map((scope) => scope.trim())
    .filter((scope) => {
      if (!scope || seen.has(scope)) return false;
      seen.add(scope);
      return true;
    });
}

export interface AppForm {
  developerId: string;
  hospitalId: string;
  name: string;
  description: string;
  scopes: string;
}

export interface HospitalDto {
  id: string;
  name: string;
  code?: string | null;
}

export function buildAppPayload(form: AppForm): {
  developerId: string;
  hospitalId: string;
  name: string;
  description?: string;
  scopes: string[];
} {
  return {
    developerId: form.developerId,
    hospitalId: form.hospitalId,
    name: form.name.trim(),
    ...(form.description.trim() ? { description: form.description.trim() } : {}),
    scopes: parseList(form.scopes),
  };
}

export function credentialBadge(status: string): { tone: BadgeVariant; label: string } {
  switch (status) {
    case 'ACTIVE':
      return { tone: 'success', label: 'Active' };
    case 'REVOKED':
      return { tone: 'critical', label: 'Revoked' };
    case 'EXPIRED':
      return { tone: 'warning', label: 'Expired' };
    default:
      return { tone: 'neutral', label: statusLabel(status) };
  }
}

function formatMoment(value: string | null): string {
  if (!value) return 'Never';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

function shortId(value: string | null | undefined): string {
  if (!value) return '—';
  return value.length > 8 ? value.slice(0, 8) : value;
}

export function DeveloperWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [developers, setDevelopers] = useState<DeveloperDto[]>([]);
  const [apps, setApps] = useState<AppDto[]>([]);
  const [hospitals, setHospitals] = useState<HospitalDto[]>([]);
  const [credentials, setCredentials] = useState<CredentialDto[]>([]);
  const [selectedAppId, setSelectedAppId] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [accountOpen, setAccountOpen] = useState(false);
  const [appOpen, setAppOpen] = useState(false);
  const [accountForm, setAccountForm] = useState({ name: '', email: '', organization: '' });
  const [appForm, setAppForm] = useState<AppForm>({
    developerId: '',
    hospitalId: '',
    name: '',
    description: '',
    scopes: '',
  });
  const [accountError, setAccountError] = useState<string | null>(null);
  const [appError, setAppError] = useState<string | null>(null);
  const [issued, setIssued] = useState<IssuedCredentialDto | null>(null);
  const [busy, setBusy] = useState(false);

  const [webhooks, setWebhooks] = useState<WebhookDto[]>([]);
  const [deliveries, setDeliveries] = useState<DeliveryDto[] | null>(null);
  const [agents, setAgents] = useState<AgentDto[]>([]);
  const [webhookOpen, setWebhookOpen] = useState(false);
  const [agentOpen, setAgentOpen] = useState(false);
  const [webhookForm, setWebhookForm] = useState({ url: '', eventTypes: '' });
  const [agentForm, setAgentForm] = useState({ code: '', name: '', tools: '', events: '', cap: '1' });
  const [webhookError, setWebhookError] = useState<string | null>(null);
  const [agentError, setAgentError] = useState<string | null>(null);
  const [suspendTarget, setSuspendTarget] = useState<AgentDto | null>(null);
  const [suspendReason, setSuspendReason] = useState('');
  const [suspendError, setSuspendError] = useState<string | null>(null);
  const [evalTarget, setEvalTarget] = useState<AgentDto | null>(null);
  const [evalForm, setEvalForm] = useState({
    suiteName: 'third_party_agent',
    casesPassed: '10',
    casesTotal: '10',
    notes: '',
  });
  const [evalError, setEvalError] = useState<string | null>(null);

  const selectedApp = apps.find((app) => app.id === selectedAppId) ?? null;

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [accounts, registered, hospitalList] = await Promise.all([
        apiFetch<DeveloperDto[]>('/developer/accounts'),
        apiFetch<AppDto[]>('/developer/apps'),
        apiFetch<HospitalDto[]>('/hospital-config/hospitals').catch(() => [] as HospitalDto[]),
      ]);
      setDevelopers(Array.isArray(accounts) ? accounts : []);
      setApps(Array.isArray(registered) ? registered : []);
      setHospitals(Array.isArray(hospitalList) ? hospitalList : []);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not load the developer platform.');
    } finally {
      setLoading(false);
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['config', 'notification'], load);

  const loadCredentials = useCallback(
    async (appId: string) => {
      setSelectedAppId(appId);
      setCredentials([]);
      setWebhooks([]);
      setAgents([]);
      setDeliveries(null);
      try {
        const [keys, hooks, registered] = await Promise.all([
          apiFetch<CredentialDto[]>(`/developer/apps/${appId}/credentials`),
          apiFetch<WebhookDto[]>(`/developer/apps/${appId}/webhooks`),
          apiFetch<AgentDto[]>(`/agent-sdk/agents?appId=${appId}`),
        ]);
        setCredentials(keys);
        setWebhooks(hooks);
        setAgents(registered);
      } catch (cause) {
        setError(cause instanceof Error ? cause.message : 'Could not load the app.');
      }
    },
    [apiFetch],
  );

  async function loadDeliveries(endpointId: string) {
    try {
      setDeliveries(await apiFetch<DeliveryDto[]>(`/developer/webhooks/${endpointId}/deliveries`));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not load deliveries.');
    }
  }

  async function submitWebhook() {
    if (!selectedApp) return;
    setBusy(true);
    setWebhookError(null);
    try {
      await apiFetch(`/developer/apps/${selectedApp.id}/webhooks`, {
        method: 'POST',
        body: JSON.stringify({ url: webhookForm.url.trim(), eventTypes: parseList(webhookForm.eventTypes) }),
      });
      setWebhookOpen(false);
      setWebhookForm({ url: '', eventTypes: '' });
      setNotice('Webhook endpoint registered');
      await loadCredentials(selectedApp.id);
    } catch (cause) {
      setWebhookError(cause instanceof Error ? cause.message : 'Could not register the endpoint.');
    } finally {
      setBusy(false);
    }
  }

  async function submitAgent() {
    if (!selectedApp) return;
    setBusy(true);
    setAgentError(null);
    try {
      await apiFetch('/agent-sdk/agents', {
        method: 'POST',
        body: JSON.stringify({
          appId: selectedApp.id,
          code: agentForm.code.trim(),
          name: agentForm.name.trim(),
          tools: parseList(agentForm.tools),
          events: parseList(agentForm.events),
          dailyCostCapUsd: Number(agentForm.cap),
        }),
      });
      setAgentOpen(false);
      setAgentForm({ code: '', name: '', tools: '', events: '', cap: '1' });
      setNotice('Agent registered');
      await loadCredentials(selectedApp.id);
    } catch (cause) {
      setAgentError(cause instanceof Error ? cause.message : 'Could not register the agent.');
    } finally {
      setBusy(false);
    }
  }

  async function activateAgent(agentId: string) {
    if (!selectedApp) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/agent-sdk/agents/${agentId}/activate`, { method: 'POST', body: '{}' });
      setNotice('Agent activated');
      await loadCredentials(selectedApp.id);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not activate the agent.');
    } finally {
      setBusy(false);
    }
  }

  function openSuspend(agent: AgentDto) {
    setSuspendTarget(agent);
    setSuspendReason('');
    setSuspendError(null);
  }

  async function confirmSuspend() {
    if (!selectedApp || !suspendTarget) return;
    if (!suspendReason.trim()) {
      setSuspendError('Enter a reason for suspending this agent.');
      return;
    }
    setBusy(true);
    setSuspendError(null);
    try {
      await apiFetch(`/agent-sdk/agents/${suspendTarget.id}/suspend`, {
        method: 'POST',
        body: JSON.stringify({ reason: suspendReason.trim() }),
      });
      setSuspendTarget(null);
      setSuspendReason('');
      setNotice('Agent suspended');
      await loadCredentials(selectedApp.id);
    } catch (cause) {
      setSuspendError(cause instanceof Error ? cause.message : 'Could not suspend the agent.');
    } finally {
      setBusy(false);
    }
  }

  function openEval(agent: AgentDto) {
    setEvalTarget(agent);
    setEvalForm({ suiteName: 'third_party_agent', casesPassed: '10', casesTotal: '10', notes: '' });
    setEvalError(null);
  }

  async function submitEval() {
    if (!selectedApp || !evalTarget) return;
    const casesPassed = Number(evalForm.casesPassed);
    const casesTotal = Number(evalForm.casesTotal);
    if (
      !Number.isInteger(casesPassed) ||
      !Number.isInteger(casesTotal) ||
      casesTotal <= 0 ||
      casesPassed < 0 ||
      casesPassed > casesTotal
    ) {
      setEvalError('Enter whole numbers with 0 ≤ passed ≤ total.');
      return;
    }
    setBusy(true);
    setEvalError(null);
    try {
      const result = await apiFetch<{ verdict?: string }>(`/agent-sdk/agents/${evalTarget.id}/evals`, {
        method: 'POST',
        body: JSON.stringify({
          suiteName: evalForm.suiteName.trim() || 'third_party_agent',
          casesPassed,
          casesTotal,
          ...(evalForm.notes.trim() ? { notes: evalForm.notes.trim() } : {}),
        }),
      });
      setEvalTarget(null);
      setNotice(`Eval recorded${result?.verdict ? `: ${result.verdict}` : ''}`);
      await loadCredentials(selectedApp.id);
    } catch (cause) {
      setEvalError(cause instanceof Error ? cause.message : 'Could not record the eval run.');
    } finally {
      setBusy(false);
    }
  }

  async function submitAccount() {
    setBusy(true);
    setAccountError(null);
    try {
      await apiFetch('/developer/accounts', {
        method: 'POST',
        body: JSON.stringify({
          name: accountForm.name.trim(),
          email: accountForm.email.trim(),
          ...(accountForm.organization.trim() ? { organization: accountForm.organization.trim() } : {}),
        }),
      });
      setAccountOpen(false);
      setAccountForm({ name: '', email: '', organization: '' });
      setNotice('Developer account registered');
      await load();
    } catch (cause) {
      setAccountError(cause instanceof Error ? cause.message : 'Could not register the developer.');
    } finally {
      setBusy(false);
    }
  }

  async function submitApp() {
    setBusy(true);
    setAppError(null);
    try {
      await apiFetch('/developer/apps', { method: 'POST', body: JSON.stringify(buildAppPayload(appForm)) });
      setAppOpen(false);
      setAppForm({ developerId: '', hospitalId: '', name: '', description: '', scopes: '' });
      setNotice('App registered');
      await load();
    } catch (cause) {
      setAppError(cause instanceof Error ? cause.message : 'Could not register the app.');
    } finally {
      setBusy(false);
    }
  }

  async function issueKey(appId: string) {
    setBusy(true);
    setError(null);
    try {
      setIssued(await apiFetch<IssuedCredentialDto>(`/developer/apps/${appId}/credentials`, { method: 'POST', body: '{}' }));
      await loadCredentials(appId);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not issue a key.');
    } finally {
      setBusy(false);
    }
  }

  async function revokeKey(credentialId: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/developer/credentials/${credentialId}/revoke`, { method: 'POST', body: '{}' });
      if (selectedAppId) await loadCredentials(selectedAppId);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not revoke the key.');
    } finally {
      setBusy(false);
    }
  }

  if (loading) {
    return (
      <Card>
        <CardContent>
          <Spinner label="Loading the developer platform" />
        </CardContent>
      </Card>
    );
  }

  return (
    <Stack gap={24}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Panel
        title="Developer accounts"
        action={
          <Can anyOf="developer:manage:app">
            <Button variant="secondary" onClick={() => { setAccountError(null); setAccountOpen(true); }}>
              {t('Register account')}
            </Button>
          </Can>
        }
      >
        {developers.length === 0 ? (
          <EmptyState
            title="No developer accounts yet"
            description="An app belongs to a developer account. Register the account first."
            action={
              <Can anyOf="developer:manage:app">
                <Button onClick={() => { setAccountError(null); setAccountOpen(true); }}>{t('Register account')}</Button>
              </Can>
            }
          />
        ) : (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Name')}</TableHead>
                <TableHead>{t('Email')}</TableHead>
                <TableHead>{t('Organization')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {developers.map((developer) => (
                <TableRow key={developer.id}>
                  <TableCell>{developer.name}</TableCell>
                  <TableCell>{developer.email}</TableCell>
                  <TableCell>{developer.organization ?? '—'}</TableCell>
                  <TableCell>
                    <Badge variant={developer.status === 'ACTIVE' ? 'success' : 'neutral'}>{statusLabel(developer.status)}</Badge>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </Panel>

      <Panel
        title="Apps"
        action={
          <Can anyOf="developer:manage:app">
            <Button onClick={() => { setAppError(null); setAppOpen(true); }} disabled={developers.length === 0}>
              {t('New app')}
            </Button>
          </Can>
        }
      >
        {apps.length === 0 ? (
          <EmptyState
            title="No apps yet"
            description={t('An app holds the scopes, the keys and the webhooks a third party integrates with.')}
            action={
              <Can anyOf="developer:manage:app">
                <Button onClick={() => { setAppError(null); setAppOpen(true); }} disabled={developers.length === 0}>
                  {t('New app')}
                </Button>
              </Can>
            }
          />
        ) : (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Name')}</TableHead>
                <TableHead>{t('Developer')}</TableHead>
                <TableHead>{t('Hospital')}</TableHead>
                <TableHead>{t('Scopes')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>Keys</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {apps.map((app) => (
                <TableRow key={app.id}>
                  <TableCell>{app.name}</TableCell>
                  <TableCell>{developers.find((developer) => developer.id === app.developerId)?.name ?? app.developerId}</TableCell>
                  <TableCell>
                    {hospitals.find((hospital) => hospital.id === app.hospitalId)?.name ??
                      (app.hospitalId ? shortId(app.hospitalId) : '—')}
                  </TableCell>
                  <TableCell>{app.scopes.join(', ')}</TableCell>
                  <TableCell>
                    <Badge variant={app.status === 'ACTIVE' ? 'success' : 'neutral'}>{statusLabel(app.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <Button variant="ghost" onClick={() => void loadCredentials(app.id)}>
                      Manage keys
                    </Button>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </Panel>

      {selectedApp ? (
        <Panel
          title={`Keys for ${selectedApp.name}`}
          action={
            <Can anyOf="developer:manage:app">
              <Button onClick={() => void issueKey(selectedApp.id)} disabled={busy}>
                Issue key
              </Button>
            </Can>
          }
        >
          {credentials.length === 0 ? (
            <EmptyState title="No keys" description="A key is shown once when it is issued; only its hash is stored." />
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Prefix</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Expires')}</TableHead>
                  <TableHead>Last used</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {credentials.map((credential) => {
                  const badge = credentialBadge(credential.status);
                  return (
                    <TableRow key={credential.id}>
                      <TableCell>{credential.keyPrefix}…</TableCell>
                      <TableCell>
                        <Badge variant={badge.tone}>{badge.label}</Badge>
                      </TableCell>
                      <TableCell>{formatMoment(credential.expiresAt)}</TableCell>
                      <TableCell>{formatMoment(credential.lastUsedAt)}</TableCell>
                      <TableCell>
                        <Can anyOf="developer:manage:app">
                          <Button
                            variant="danger"
                            onClick={() => void revokeKey(credential.id)}
                            disabled={busy || credential.status !== 'ACTIVE'}
                          >
                            Revoke
                          </Button>
                        </Can>
                      </TableCell>
                    </TableRow>
                  );
                })}
              </TableBody>
            </Table>
          )}
        </Panel>
      ) : null}

      {selectedApp ? (
        <Panel
          title="Webhook endpoints"
          action={
            <Can anyOf="developer:manage:app">
              <Button onClick={() => { setWebhookError(null); setWebhookOpen(true); }} disabled={busy}>
                Add endpoint
              </Button>
            </Can>
          }
        >
          {webhooks.length === 0 ? (
            <EmptyState
              title="No endpoints"
              description="An endpoint receives the events the app subscribes to, HMAC-signed and retried."
            />
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>URL</TableHead>
                  <TableHead>{t('Events')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Deliveries')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {webhooks.map((hook) => (
                  <TableRow key={hook.id}>
                    <TableCell>{hook.url}</TableCell>
                    <TableCell>{hook.eventTypes.join(', ')}</TableCell>
                    <TableCell>
                      <Badge variant={hook.status === 'ACTIVE' ? 'success' : 'neutral'}>{statusLabel(hook.status)}</Badge>
                    </TableCell>
                    <TableCell>
                      <Button variant="ghost" onClick={() => void loadDeliveries(hook.id)}>
                        Show
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </Panel>
      ) : null}

      {deliveries ? (
        <Panel title={t('Deliveries')}>
          {deliveries.length === 0 ? (
            <EmptyState title="No deliveries yet" description="A delivery appears the first time a subscribed event fires." />
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Event')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>Attempts</TableHead>
                  <TableHead>Last error</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {deliveries.map((delivery) => (
                  <TableRow key={delivery.id}>
                    <TableCell>{delivery.eventType}</TableCell>
                    <TableCell>
                      <Badge variant={delivery.status === 'DELIVERED' ? 'success' : 'warning'}>{statusLabel(delivery.status)}</Badge>
                    </TableCell>
                    <TableCell>{delivery.attempts}</TableCell>
                    <TableCell>{delivery.lastError ?? '—'}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </Panel>
      ) : null}

      {selectedApp ? (
        <Panel
          title="Agents"
          action={
            <Can anyOf="agent-sdk:manage:agent">
              <Button onClick={() => { setAgentError(null); setAgentOpen(true); }} disabled={busy}>
                New agent
              </Button>
            </Can>
          }
        >
          {agents.length === 0 ? (
            <EmptyState
              title="No agents"
              description="An agent runs against the tools you allow and is gated on a passing eval run before it can be activated."
            />
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Code')}</TableHead>
                  <TableHead>{t('Name')}</TableHead>
                  <TableHead>Tools</TableHead>
                  <TableHead>Daily cap</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {agents.map((agent) => (
                  <TableRow key={agent.id}>
                    <TableCell>{agent.code}</TableCell>
                    <TableCell>{agent.name}</TableCell>
                    <TableCell>{agent.tools.join(', ')}</TableCell>
                    <TableCell>${agent.dailyCostCapUsd}</TableCell>
                    <TableCell>
                      <Badge variant={agent.status === 'ACTIVE' ? 'success' : 'neutral'}>{statusLabel(agent.status)}</Badge>
                      {agent.suspendedReason ? (
                        <div style={{ marginTop: 4, fontSize: 12, color: 'var(--sq-fg-muted)' }}>{agent.suspendedReason}</div>
                      ) : null}
                    </TableCell>
                    <TableCell>
                      <Can anyOf="agent-sdk:manage:agent">
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          <Button size="sm" variant="outline" onClick={() => openEval(agent)} disabled={busy}>
                            {t('Record eval')}
                          </Button>
                          {agent.status === 'ACTIVE' ? (
                            <Button size="sm" variant="danger" onClick={() => openSuspend(agent)} disabled={busy}>
                              {t('Suspend')}
                            </Button>
                          ) : (
                            <Button size="sm" onClick={() => void activateAgent(agent.id)} disabled={busy}>
                              {t('Activate')}
                            </Button>
                          )}
                        </div>
                      </Can>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </Panel>
      ) : null}

      <Modal
        open={accountOpen}
        onClose={() => setAccountOpen(false)}
        title="Register developer account"
        footer={
          <>
            <Button variant="ghost" onClick={() => setAccountOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button onClick={() => void submitAccount()} disabled={busy || !accountForm.name.trim() || !accountForm.email.trim()}>
              {t('Register')}
            </Button>
          </>
        }
      >
        <Stack gap={16}>
          {accountError ? <StatusIndicator tone="critical" label={accountError} /> : null}
          <Input
            label={t('Name')}
            required
            value={accountForm.name}
            onChange={(event) => setAccountForm({ ...accountForm, name: event.target.value })}
          />
          <Input
            label={t('Email')}
            type="email"
            required
            value={accountForm.email}
            onChange={(event) => setAccountForm({ ...accountForm, email: event.target.value })}
          />
          <Input
            label={t('Organization')}
            value={accountForm.organization}
            onChange={(event) => setAccountForm({ ...accountForm, organization: event.target.value })}
          />
        </Stack>
      </Modal>

      <Modal
        open={appOpen}
        onClose={() => setAppOpen(false)}
        title="Register app"
        footer={
          <>
            <Button variant="ghost" onClick={() => setAppOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button
              onClick={() => void submitApp()}
              disabled={
                busy ||
                !appForm.developerId ||
                !appForm.hospitalId ||
                !appForm.name.trim() ||
                parseList(appForm.scopes).length === 0
              }
            >
              {t('Register')}
            </Button>
          </>
        }
      >
        <Stack gap={16}>
          {appError ? <StatusIndicator tone="critical" label={appError} /> : null}
          <Select
            label={t('Developer')}
            required
            value={appForm.developerId}
            onChange={(event) => setAppForm({ ...appForm, developerId: event.target.value })}
          >
            <option value="">Select a developer</option>
            {developers.map((developer) => (
              <option key={developer.id} value={developer.id}>
                {developer.name}
              </option>
            ))}
          </Select>
          <Select
            label={t('Hospital')}
            required
            hint="The app and its API keys are scoped to this hospital; agents inherit it for the eval gate."
            value={appForm.hospitalId}
            onChange={(event) => setAppForm({ ...appForm, hospitalId: event.target.value })}
          >
            <option value="">Select a hospital</option>
            {hospitals.map((hospital) => (
              <option key={hospital.id} value={hospital.id}>
                {hospital.name}
              </option>
            ))}
          </Select>
          <Input label={t('Name')} required value={appForm.name} onChange={(event) => setAppForm({ ...appForm, name: event.target.value })} />
          <Input
            label={t('Description')}
            value={appForm.description}
            onChange={(event) => setAppForm({ ...appForm, description: event.target.value })}
          />
          <Input
            label={t('Scopes')}
            required
            hint="Each scope has three parts: domain:action:resource — e.g. patient:read:patient, laboratory:read:lab. Separate with commas."
            value={appForm.scopes}
            onChange={(event) => setAppForm({ ...appForm, scopes: event.target.value })}
          />
          <div>
            <div style={{ fontSize: 12, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 6 }}>
              {t('Suggested scopes (click to toggle)')}
            </div>
            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
              {SUGGESTED_SCOPES.map((scope) => {
                const active = parseList(appForm.scopes).includes(scope);
                return (
                  <button
                    key={scope}
                    type="button"
                    aria-pressed={active}
                    onClick={() => {
                      const current = parseList(appForm.scopes);
                      const next = active ? current.filter((item) => item !== scope) : [...current, scope];
                      setAppForm({ ...appForm, scopes: next.join(', ') });
                    }}
                    style={{
                      padding: '4px 10px',
                      borderRadius: 999,
                      border: '1px solid var(--sq-border)',
                      background: active ? 'var(--sq-primary)' : 'transparent',
                      color: active ? 'var(--sq-primary-contrast, #fff)' : 'var(--sq-fg)',
                      fontSize: 12,
                      cursor: 'pointer',
                      fontFamily: 'inherit',
                    }}
                  >
                    {scope}
                  </button>
                );
              })}
            </div>
          </div>
        </Stack>
      </Modal>

      <Modal
        open={issued !== null}
        onClose={() => setIssued(null)}
        title="Key issued"
        description="This secret is shown once. Store it now; only its hash is kept."
        footer={
          <Button onClick={() => setIssued(null)}>I have stored it</Button>
        }
      >
        <Stack gap={16}>
          <StatusIndicator tone="warning" label="Copy the secret before closing this dialog." />
          <Input label="Secret" readOnly value={issued?.secret ?? ''} />
        </Stack>
      </Modal>

      <Modal
        open={webhookOpen}
        onClose={() => setWebhookOpen(false)}
        title="Add webhook endpoint"
        footer={
          <>
            <Button variant="ghost" onClick={() => setWebhookOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button
              onClick={() => void submitWebhook()}
              disabled={busy || !webhookForm.url.trim() || parseList(webhookForm.eventTypes).length === 0}
            >
              {t('Add')}
            </Button>
          </>
        }
      >
        <Stack gap={16}>
          {webhookError ? <StatusIndicator tone="critical" label={webhookError} /> : null}
          <Input
            label="URL"
            type="url"
            required
            hint="Absolute http(s) address that accepts a POST."
            value={webhookForm.url}
            onChange={(event) => setWebhookForm({ ...webhookForm, url: event.target.value })}
          />
          <Input
            label="Event types"
            required
            hint="Separate with commas, e.g. patient.created, admission.admitted."
            value={webhookForm.eventTypes}
            onChange={(event) => setWebhookForm({ ...webhookForm, eventTypes: event.target.value })}
          />
        </Stack>
      </Modal>

      <Modal
        open={agentOpen}
        onClose={() => setAgentOpen(false)}
        title="Register agent"
        footer={
          <>
            <Button variant="ghost" onClick={() => setAgentOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button
              onClick={() => void submitAgent()}
              disabled={
                busy ||
                !agentForm.code.trim() ||
                !agentForm.name.trim() ||
                parseList(agentForm.tools).length === 0 ||
                !(Number(agentForm.cap) > 0)
              }
            >
              {t('Register')}
            </Button>
          </>
        }
      >
        <Stack gap={16}>
          {agentError ? <StatusIndicator tone="critical" label={agentError} /> : null}
          <Input
            label={t('Code')}
            required
            value={agentForm.code}
            onChange={(event) => setAgentForm({ ...agentForm, code: event.target.value })}
          />
          <Input
            label={t('Name')}
            required
            value={agentForm.name}
            onChange={(event) => setAgentForm({ ...agentForm, name: event.target.value })}
          />
          <Input
            label="Tools"
            required
            hint="From the platform's tool registry; anything else is refused."
            value={agentForm.tools}
            onChange={(event) => setAgentForm({ ...agentForm, tools: event.target.value })}
          />
          <Input
            label={t('Events')}
            hint="Optional. The agent is offered these events as they fire."
            value={agentForm.events}
            onChange={(event) => setAgentForm({ ...agentForm, events: event.target.value })}
          />
          <Input
            label="Daily cost cap (USD)"
            type="number"
            required
            value={agentForm.cap}
            onChange={(event) => setAgentForm({ ...agentForm, cap: event.target.value })}
          />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(suspendTarget)}
        onClose={() => setSuspendTarget(null)}
        title="Suspend agent"
        description={suspendTarget ? `Suspend ${suspendTarget.code} (${suspendTarget.name}). The kill switch takes effect on the next call.` : undefined}
        footer={
          <>
            <Button variant="ghost" onClick={() => setSuspendTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button
              variant="danger"
              loading={busy}
              disabled={!suspendReason.trim()}
              onClick={() => void confirmSuspend()}
            >
              {t('Suspend')}
            </Button>
          </>
        }
      >
        <Stack gap={16}>
          {suspendError ? <StatusIndicator tone="critical" label={suspendError} /> : null}
          <Input
            label={t('Reason')}
            required
            hint="Recorded on the agent and shown in the portal."
            value={suspendReason}
            onChange={(event) => setSuspendReason(event.target.value)}
          />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(evalTarget)}
        onClose={() => setEvalTarget(null)}
        title="Record eval run"
        description={evalTarget ? `Evaluate ${evalTarget.code} (${evalTarget.name}). Activation requires a PASS verdict.` : undefined}
        footer={
          <>
            <Button variant="ghost" onClick={() => setEvalTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void submitEval()}>
              {t('Record eval')}
            </Button>
          </>
        }
      >
        <Stack gap={16}>
          {evalError ? <StatusIndicator tone="critical" label={evalError} /> : null}
          <Input
            label="Suite name"
            required
            value={evalForm.suiteName}
            onChange={(event) => setEvalForm({ ...evalForm, suiteName: event.target.value })}
          />
          <Input
            label="Cases passed"
            type="number"
            required
            value={evalForm.casesPassed}
            onChange={(event) => setEvalForm({ ...evalForm, casesPassed: event.target.value })}
          />
          <Input
            label="Cases total"
            type="number"
            required
            value={evalForm.casesTotal}
            onChange={(event) => setEvalForm({ ...evalForm, casesTotal: event.target.value })}
          />
          <Input
            label={t('Notes')}
            value={evalForm.notes}
            onChange={(event) => setEvalForm({ ...evalForm, notes: event.target.value })}
          />
        </Stack>
      </Modal>
    </Stack>
  );
}

/** The house panel: Card + header row + content, with an optional action on the right. */
function Panel({
  title,
  action,
  children,
}: {
  title: string;
  action?: ReactNode;
  children: ReactNode;
}) {
  return (
    <Card>
      <CardHeader>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 12 }}>
          {/* CardTitle renders h3; the page heading is h1, so a panel heading must be h2 or the order skips. */}
          <h2 style={{ margin: 0, fontSize: 16, fontWeight: 700, lineHeight: 1.3, color: 'var(--sq-fg)' }}>{title}</h2>
          {action}
        </div>
      </CardHeader>
      <CardContent>{children}</CardContent>
    </Card>
  );
}
