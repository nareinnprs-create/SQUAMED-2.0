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

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

/** Scopes are typed as one line; commas, semicolons and whitespace all separate them. */
export function parseScopes(input: string): string[] {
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
    scopes: parseScopes(form.scopes),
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

  const loadCredentials = useCallback(
    async (appId: string) => {
      setSelectedAppId(appId);
      setCredentials([]);
      try {
        setCredentials(await apiFetch<CredentialDto[]>(`/developer/apps/${appId}/credentials`));
      } catch (cause) {
        setError(cause instanceof Error ? cause.message : 'Could not load credentials.');
      }
    },
    [apiFetch],
  );

  async function submitAccount() {
    setBusy(true);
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
          <Button variant="secondary" onClick={() => setAccountOpen(true)}>
            Register account
          </Button>
        }
      >
        {developers.length === 0 ? (
          <EmptyState
            title="No developer accounts yet"
            description="An app belongs to a developer account. Register the account first."
            action={<Button onClick={() => setAccountOpen(true)}>Register account</Button>}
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
          <Button onClick={() => setAppOpen(true)} disabled={developers.length === 0}>
            New app
          </Button>
        }
      >
        {apps.length === 0 ? (
          <EmptyState
            title="No apps yet"
            description="An app holds the scopes, the keys and the webhooks a third party integrates with."
            action={
              <Button onClick={() => setAppOpen(true)} disabled={developers.length === 0}>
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
              disabled={busy || !appForm.developerId || !appForm.name.trim() || parseScopes(appForm.scopes).length === 0}
            >
              Register
            </Button>
          </>
        }
      >
        <Stack gap={16}>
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
