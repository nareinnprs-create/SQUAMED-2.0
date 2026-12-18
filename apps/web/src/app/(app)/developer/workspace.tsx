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
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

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
  name: string;
  description: string;
  scopes: string;
}

export function buildAppPayload(form: AppForm): { developerId: string; name: string; description?: string; scopes: string[] } {
  return {
    developerId: form.developerId,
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
      return { tone: 'neutral', label: status };
  }
}

function formatMoment(value: string | null): string {
  if (!value) return 'Never';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

export function DeveloperWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [developers, setDevelopers] = useState<DeveloperDto[]>([]);
  const [apps, setApps] = useState<AppDto[]>([]);
  const [credentials, setCredentials] = useState<CredentialDto[]>([]);
  const [selectedAppId, setSelectedAppId] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [accountOpen, setAccountOpen] = useState(false);
  const [appOpen, setAppOpen] = useState(false);
  const [accountForm, setAccountForm] = useState({ name: '', email: '', organization: '' });
  const [appForm, setAppForm] = useState<AppForm>({ developerId: '', name: '', description: '', scopes: '' });
  const [issued, setIssued] = useState<IssuedCredentialDto | null>(null);
  const [busy, setBusy] = useState(false);

  const [webhooks, setWebhooks] = useState<WebhookDto[]>([]);
  const [deliveries, setDeliveries] = useState<DeliveryDto[] | null>(null);
  const [agents, setAgents] = useState<AgentDto[]>([]);
  const [webhookOpen, setWebhookOpen] = useState(false);
  const [agentOpen, setAgentOpen] = useState(false);
  const [webhookForm, setWebhookForm] = useState({ url: '', eventTypes: '' });
  const [agentForm, setAgentForm] = useState({ code: '', name: '', tools: '', events: '', cap: '1' });

  const selectedApp = apps.find((app) => app.id === selectedAppId) ?? null;

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [accounts, registered] = await Promise.all([
        apiFetch<DeveloperDto[]>('/developer/accounts'),
        apiFetch<AppDto[]>('/developer/apps'),
      ]);
      setDevelopers(accounts);
      setApps(registered);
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
    setError(null);
    try {
      await apiFetch(`/developer/apps/${selectedApp.id}/webhooks`, {
        method: 'POST',
        body: JSON.stringify({ url: webhookForm.url.trim(), eventTypes: parseList(webhookForm.eventTypes) }),
      });
      setWebhookOpen(false);
      setWebhookForm({ url: '', eventTypes: '' });
      await loadCredentials(selectedApp.id);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not register the endpoint.');
    } finally {
      setBusy(false);
    }
  }

  async function submitAgent() {
    if (!selectedApp) return;
    setBusy(true);
    setError(null);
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
      await loadCredentials(selectedApp.id);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not register the agent.');
    } finally {
      setBusy(false);
    }
  }

  async function changeAgent(
    agentId: string,
    action: 'activate' | 'suspend',
  ) {
    if (!selectedApp) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/agent-sdk/agents/${agentId}/${action}`, {
        method: 'POST',
        body: JSON.stringify(action === 'suspend' ? { reason: 'Suspended from developer console' } : {}),
      });
      await loadCredentials(selectedApp.id);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : `Could not ${action} the agent.`);
    } finally {
      setBusy(false);
    }
  }

  async function submitAccount() {
    setBusy(true);
    setError(null);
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
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not register the developer.');
    } finally {
      setBusy(false);
    }
  }

  async function submitApp() {
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/developer/apps', { method: 'POST', body: JSON.stringify(buildAppPayload(appForm)) });
      setAppOpen(false);
      setAppForm({ developerId: '', name: '', description: '', scopes: '' });
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not register the app.');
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

      <Panel
        title="Developer accounts"
        action={
          <Button variant="secondary" onClick={() => { setError(null); setAccountOpen(true); }}>
            Register account
          </Button>
        }
      >
        {developers.length === 0 ? (
          <EmptyState
            title="No developer accounts yet"
            description="An app belongs to a developer account. Register the account first."
            action={<Button onClick={() => { setError(null); setAccountOpen(true); }}>Register account</Button>}
          />
        ) : (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Name</TableHead>
                <TableHead>Email</TableHead>
                <TableHead>Organization</TableHead>
                <TableHead>Status</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {developers.map((developer) => (
                <TableRow key={developer.id}>
                  <TableCell>{developer.name}</TableCell>
                  <TableCell>{developer.email}</TableCell>
                  <TableCell>{developer.organization ?? '—'}</TableCell>
                  <TableCell>
                    <Badge variant={developer.status === 'ACTIVE' ? 'success' : 'neutral'}>{developer.status}</Badge>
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
          <Button onClick={() => { setError(null); setAppOpen(true); }} disabled={developers.length === 0}>
            New app
          </Button>
        }
      >
        {apps.length === 0 ? (
          <EmptyState
            title="No apps yet"
            description="An app holds the scopes, the keys and the webhooks a third party integrates with."
            action={
              <Button onClick={() => { setError(null); setAppOpen(true); }} disabled={developers.length === 0}>
                New app
              </Button>
            }
          />
        ) : (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Name</TableHead>
                <TableHead>Developer</TableHead>
                <TableHead>Scopes</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Keys</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {apps.map((app) => (
                <TableRow key={app.id}>
                  <TableCell>{app.name}</TableCell>
                  <TableCell>{developers.find((developer) => developer.id === app.developerId)?.name ?? app.developerId}</TableCell>
                  <TableCell>{app.scopes.join(', ')}</TableCell>
                  <TableCell>
                    <Badge variant={app.status === 'ACTIVE' ? 'success' : 'neutral'}>{app.status}</Badge>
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
            <Button onClick={() => void issueKey(selectedApp.id)} disabled={busy}>
              Issue key
            </Button>
          }
        >
          {credentials.length === 0 ? (
            <EmptyState title="No keys" description="A key is shown once when it is issued; only its hash is stored." />
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Prefix</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Expires</TableHead>
                  <TableHead>Last used</TableHead>
                  <TableHead>Actions</TableHead>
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
                        <Button
                          variant="danger"
                          onClick={() => void revokeKey(credential.id)}
                          disabled={busy || credential.status !== 'ACTIVE'}
                        >
                          Revoke
                        </Button>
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
            <Button onClick={() => { setError(null); setWebhookOpen(true); }} disabled={busy}>
              Add endpoint
            </Button>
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
                  <TableHead>Events</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Deliveries</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {webhooks.map((hook) => (
                  <TableRow key={hook.id}>
                    <TableCell>{hook.url}</TableCell>
                    <TableCell>{hook.eventTypes.join(', ')}</TableCell>
                    <TableCell>
                      <Badge variant={hook.status === 'ACTIVE' ? 'success' : 'neutral'}>{hook.status}</Badge>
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
        <Panel title="Deliveries">
          {deliveries.length === 0 ? (
            <EmptyState title="No deliveries yet" description="A delivery appears the first time a subscribed event fires." />
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Event</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Attempts</TableHead>
                  <TableHead>Last error</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {deliveries.map((delivery) => (
                  <TableRow key={delivery.id}>
                    <TableCell>{delivery.eventType}</TableCell>
                    <TableCell>
                      <Badge variant={delivery.status === 'DELIVERED' ? 'success' : 'warning'}>{delivery.status}</Badge>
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
            <Button onClick={() => { setError(null); setAgentOpen(true); }} disabled={busy}>
              New agent
            </Button>
          }
        >
          {agents.length === 0 ? (
            <EmptyState
              title="No agents"
              description="An agent runs against the tools you allow and is gated on an eval run before it can act."
            />
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Code</TableHead>
                  <TableHead>Name</TableHead>
                  <TableHead>Tools</TableHead>
                  <TableHead>Daily cap</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Actions</TableHead>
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
                      <Badge variant={agent.status === 'ACTIVE' ? 'success' : 'neutral'}>{agent.status}</Badge>
                    </TableCell>
                    <TableCell>
                      {agent.status === 'ACTIVE' ? (
                        <Button variant="danger" onClick={() => void changeAgent(agent.id, 'suspend')} disabled={busy}>
                          Suspend
                        </Button>
                      ) : (
                        <Button onClick={() => void changeAgent(agent.id, 'activate')} disabled={busy}>
                          Activate
                        </Button>
                      )}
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
              Cancel
            </Button>
            <Button onClick={() => void submitAccount()} disabled={busy || !accountForm.name.trim() || !accountForm.email.trim()}>
              Register
            </Button>
          </>
        }
      >
        <Stack gap={16}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input
            label="Name"
            required
            value={accountForm.name}
            onChange={(event) => setAccountForm({ ...accountForm, name: event.target.value })}
          />
          <Input
            label="Email"
            type="email"
            required
            value={accountForm.email}
            onChange={(event) => setAccountForm({ ...accountForm, email: event.target.value })}
          />
          <Input
            label="Organization"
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
              Cancel
            </Button>
            <Button
              onClick={() => void submitApp()}
              disabled={busy || !appForm.developerId || !appForm.name.trim() || parseList(appForm.scopes).length === 0}
            >
              Register
            </Button>
          </>
        }
      >
        <Stack gap={16}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select
            label="Developer"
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
          <Input label="Name" required value={appForm.name} onChange={(event) => setAppForm({ ...appForm, name: event.target.value })} />
          <Input
            label="Description"
            value={appForm.description}
            onChange={(event) => setAppForm({ ...appForm, description: event.target.value })}
          />
          <Input
            label="Scopes"
            required
            hint="Separate with commas. Each scope is checked per request."
            value={appForm.scopes}
            onChange={(event) => setAppForm({ ...appForm, scopes: event.target.value })}
          />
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
              Cancel
            </Button>
            <Button
              onClick={() => void submitWebhook()}
              disabled={busy || !webhookForm.url.trim() || parseList(webhookForm.eventTypes).length === 0}
            >
              Add
            </Button>
          </>
        }
      >
        <Stack gap={16}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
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
              Cancel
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
              Register
            </Button>
          </>
        }
      >
        <Stack gap={16}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input
            label="Code"
            required
            value={agentForm.code}
            onChange={(event) => setAgentForm({ ...agentForm, code: event.target.value })}
          />
          <Input
            label="Name"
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
            label="Events"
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
