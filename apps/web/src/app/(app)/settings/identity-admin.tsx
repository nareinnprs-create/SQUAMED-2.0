'use client';

import { useCallback, useEffect, useState } from 'react';
import { useOptionalAuth } from '@squamed/auth';

function can(permissions: readonly string[] | undefined, required: string): boolean {
  if (!permissions || permissions.length === 0) return true;
  const req = required.split(':');
  return permissions.some((granted) => {
    const parts = granted.split(':');
    if (parts.length < 2 || req.length < 2) return granted === required;
    if (parts[0] !== '*' && parts[0] !== req[0]) return false;
    if (parts[1] !== '*' && parts[1] !== req[1]) return false;
    if (parts.length > 2 && req.length > 2 && parts[2] !== '*' && parts[2] !== req[2]) return false;
    return true;
  });
}
import { Badge, Button, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow, useI18n } from '@squamed/ui';
import { Can } from '@/components/can';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface SsoConfig {
  id: string;
  hospitalId: string | null;
  code: string;
  name: string;
  providerType: string;
  enabled: boolean;
  mode: string;
  effectiveMode: string;
  ready: boolean;
  missingConfig: string[];
  config: Record<string, unknown>;
  defaultRole: string | null;
  lastTestedAt: string | null;
  lastTestOk: boolean | null;
  lastTestDetail: string | null;
}

interface ScimToken {
  id: string;
  hospitalId: string | null;
  name: string;
  tokenPrefix: string;
  defaultRole: string | null;
  status: string;
  lastUsedAt: string | null;
  expiresAt: string | null;
}

interface Policy {
  id: string | null;
  hospitalId: string | null;
  mfaRequiredAll: boolean;
  mfaRequiredRoles: string[];
  sessionIdleMinutes: number;
  maxActiveSessions: number;
  breakGlassMaxMinutes: number;
  notes: string | null;
}

interface BreakGlass {
  id: string;
  userId: string;
  reason: string;
  scope: string;
  status: string;
  requestedAt: string;
  expiresAt: string;
  approvedBy: string | null;
  decisionNote: string | null;
  active: boolean;
}

function fmt(value: string | null): string {
  if (!value) return '-';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

const OIDC_TEMPLATE = `{
  "issuer": "https://idp.example.in",
  "authorizationEndpoint": "https://idp.example.in/oauth2/authorize",
  "tokenEndpoint": "https://idp.example.in/oauth2/token",
  "userinfoEndpoint": "https://idp.example.in/oauth2/userinfo",
  "jwksUri": "https://idp.example.in/.well-known/jwks.json",
  "clientId": "squamed",
  "clientSecret": "",
  "redirectUri": "https://app.example.in/login",
  "sandboxEmail": "sso.doctor@example.in",
  "requireSignature": true
}`;

const SAML_TEMPLATE = `{
  "idpSsoUrl": "https://idp.example.in/saml/sso",
  "spEntityId": "https://app.example.in/saml",
  "redirectUri": "https://app.example.in/login",
  "idpCertificate": "-----BEGIN CERTIFICATE-----...-----END CERTIFICATE-----",
  "emailAttribute": "email",
  "sandboxEmail": "sso.doctor@example.in",
  "requireSignature": true
}`;

const LDAP_TEMPLATE = `{
  "url": "ldaps://ldap.example.in:636",
  "baseDn": "dc=hospital,dc=in",
  "bindDn": "cn=squamed,ou=services,dc=hospital,dc=in",
  "bindPassword": "",
  "searchFilter": "(|(uid={0})(mail={0}))",
  "emailAttribute": "mail",
  "nameAttribute": "cn",
  "sandboxEmail": "sso.doctor@example.in"
}`;

export function IdentityAdminPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const { t } = useI18n();
  const auth = useOptionalAuth();
  const canManageScim = can(auth?.user?.permissions, 'identity:manage:scim');
  const [configs, setConfigs] = useState<SsoConfig[]>([]);
  const [tokens, setTokens] = useState<ScimToken[]>([]);
  const [policies, setPolicies] = useState<Policy[]>([]);
  const [breakGlass, setBreakGlass] = useState<BreakGlass[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [issuedSecret, setIssuedSecret] = useState<string | null>(null);
  const [redeemedToken, setRedeemedToken] = useState<string | null>(null);

  const [ssoForm, setSsoForm] = useState({
    code: '',
    name: '',
    providerType: 'OIDC',
    mode: 'SANDBOX',
    defaultRole: '',
    enabled: 'true',
    config: OIDC_TEMPLATE,
  });
  const [scimForm, setScimForm] = useState({ name: '', defaultRole: '' });
  const [policyForm, setPolicyForm] = useState({
    mfaRequiredAll: 'false',
    mfaRequiredRoles: 'SYSTEM_ADMIN,HOSPITAL_ADMIN',
    sessionIdleMinutes: '480',
    maxActiveSessions: '10',
    breakGlassMaxMinutes: '120',
    notes: '',
  });
  const [breakForm, setBreakForm] = useState({ reason: '', scope: '' });

  const load = useCallback(async () => {
    try {
      const [ssoData, tokenData, policyData, breakData] = await Promise.all([
        apiFetch<SsoConfig[]>('/identity/sso/configs').catch(() => [] as SsoConfig[]),
        canManageScim ? apiFetch<ScimToken[]>('/identity/scim/tokens').catch(() => [] as ScimToken[]) : Promise.resolve([] as ScimToken[]),
        apiFetch<Policy[]>('/identity/security/policy').catch(() => [] as Policy[]),
        apiFetch<BreakGlass[]>('/identity/security/break-glass').catch(() => [] as BreakGlass[]),
      ]);
      setConfigs(Array.isArray(ssoData) ? ssoData : []);
      setTokens(Array.isArray(tokenData) ? tokenData : []);
      const policyList = Array.isArray(policyData) ? policyData : [];
      setPolicies(policyList);
      if (policyList.length > 0) {
        const first = policyList[0];
        setPolicyForm({
          mfaRequiredAll: first.mfaRequiredAll ? 'true' : 'false',
          mfaRequiredRoles: first.mfaRequiredRoles.join(','),
          sessionIdleMinutes: String(first.sessionIdleMinutes),
          maxActiveSessions: String(first.maxActiveSessions),
          breakGlassMaxMinutes: String(first.breakGlassMaxMinutes),
          notes: first.notes ?? '',
        });
      }
      setBreakGlass(Array.isArray(breakData) ? breakData : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load identity administration data');
    }
  }, [apiFetch, canManageScim]);

  useEffect(() => {
    void load();
  }, [load]);

  async function run(action: () => Promise<void>, success: string, failure: string) {
    setBusy('action');
    setError(null);
    setNotice(null);
    try {
      await action();
      setNotice(success);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : failure);
    } finally {
      setBusy(null);
    }
  }

  function applyTemplate(type: string) {
    const config = type === 'SAML' ? SAML_TEMPLATE : type === 'LDAP' ? LDAP_TEMPLATE : OIDC_TEMPLATE;
    setSsoForm({ ...ssoForm, providerType: type, config });
  }

  async function saveSso() {
    let parsed: Record<string, unknown>;
    try {
      parsed = JSON.parse(ssoForm.config) as Record<string, unknown>;
    } catch {
      setError('SSO config is not valid JSON.');
      return;
    }
    await run(
      async () => {
        await apiFetch('/identity/sso/configs', {
          method: 'POST',
          body: JSON.stringify({
            code: ssoForm.code,
            name: ssoForm.name,
            providerType: ssoForm.providerType,
            mode: ssoForm.mode,
            enabled: ssoForm.enabled === 'true',
            defaultRole: ssoForm.defaultRole || undefined,
            config: parsed,
          }),
        });
        setSsoForm({ ...ssoForm, code: '', name: '' });
      },
      'SSO provider saved.',
      'Failed to save SSO provider',
    );
  }

  async function createScimToken() {
    setBusy('scim');
    setError(null);
    setNotice(null);
    setIssuedSecret(null);
    try {
      const result = await apiFetch<{ token: ScimToken; secret: string }>('/identity/scim/tokens', {
        method: 'POST',
        body: JSON.stringify({ name: scimForm.name, defaultRole: scimForm.defaultRole || undefined }),
      });
      setIssuedSecret(result.secret);
      setScimForm({ name: '', defaultRole: '' });
      setNotice('SCIM token issued. Copy the secret now; it is shown once.');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to create SCIM token');
    } finally {
      setBusy(null);
    }
  }

  async function savePolicy() {
    await run(
      async () => {
        await apiFetch('/identity/security/policy', {
          method: 'PUT',
          body: JSON.stringify({
            mfaRequiredAll: policyForm.mfaRequiredAll === 'true',
            mfaRequiredRoles: policyForm.mfaRequiredRoles.split(',').map((r) => r.trim()).filter(Boolean),
            sessionIdleMinutes: Number(policyForm.sessionIdleMinutes) || 480,
            maxActiveSessions: Number(policyForm.maxActiveSessions) || 10,
            breakGlassMaxMinutes: Number(policyForm.breakGlassMaxMinutes) || 120,
            notes: policyForm.notes || undefined,
          }),
        });
      },
      'Security policy saved.',
      'Failed to save security policy',
    );
  }

  return (
    <Stack gap={20}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <div style={{ display: 'flex', gap: 8 }}>
        <Button size="sm" variant="outline" type="button" onClick={() => window.print()}>
          {t('Print identity security report')}
        </Button>
      </div>

      <div>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>{t('SSO providers (OIDC / SAML / LDAP)')}</h3>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Code</TableHead>
              <TableHead>Name</TableHead>
              <TableHead>Type</TableHead>
              <TableHead>Mode</TableHead>
              <TableHead>Ready</TableHead>
              <TableHead>Last test</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {configs.length === 0 ? (
              <TableRow>
                <TableCell colSpan={7}>No SSO providers configured.</TableCell>
              </TableRow>
            ) : (
              configs.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.code}</TableCell>
                  <TableCell>{row.name}</TableCell>
                  <TableCell>{row.providerType}</TableCell>
                  <TableCell>
                    <Badge variant={row.effectiveMode === 'LIVE' ? 'success' : 'information'} size="sm">
                      {row.effectiveMode}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    {row.ready ? 'Yes' : 'No'}
                    {row.missingConfig.length > 0 ? <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>missing: {row.missingConfig.join(', ')}</div> : null}
                  </TableCell>
                  <TableCell>
                    {row.lastTestOk === null ? '-' : row.lastTestOk ? 'OK' : 'Failed'}
                    {row.lastTestDetail ? <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{row.lastTestDetail}</div> : null}
                  </TableCell>
                  <TableCell>
                    <Can anyOf="identity:manage:sso">
                      <Stack direction="row" gap={6}>
                        <Button
                          size="sm"
                          variant="outline"
                          loading={busy === 'action'}
                          onClick={() =>
                            void run(
                              async () => {
                                await apiFetch(`/identity/sso/configs/${row.id}/test`, { method: 'POST', body: '{}' });
                              },
                              'SSO provider tested.',
                              'SSO test failed',
                            )
                          }
                        >
                          Test
                        </Button>
                        <Button
                          size="sm"
                          variant="danger"
                          loading={busy === 'action'}
                          onClick={() =>
                            void run(
                              async () => {
                                await apiFetch(`/identity/sso/configs/${row.id}`, { method: 'DELETE' });
                              },
                              'SSO provider removed.',
                              'Failed to delete SSO provider',
                            )
                          }
                        >
                          Delete
                        </Button>
                      </Stack>
                    </Can>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
        <Can anyOf="identity:manage:sso">
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 8, marginTop: 10 }}>
            <Input label="Provider code" value={ssoForm.code} onChange={(e) => setSsoForm({ ...ssoForm, code: e.target.value })} placeholder="hospital-sso" />
            <Input label="Display name" value={ssoForm.name} onChange={(e) => setSsoForm({ ...ssoForm, name: e.target.value })} />
            <Select
              label="Provider type"
              value={ssoForm.providerType}
              onChange={(e) => applyTemplate(e.target.value)}
            >
              <option value="OIDC">OIDC</option>
              <option value="SAML">SAML</option>
              <option value="LDAP">LDAP</option>
            </Select>
            <Select label="Mode" value={ssoForm.mode} onChange={(e) => setSsoForm({ ...ssoForm, mode: e.target.value })}>
              <option value="SANDBOX">Sandbox fallback</option>
              <option value="LIVE">Live IdP</option>
            </Select>
            <Input label="Default role" value={ssoForm.defaultRole} onChange={(e) => setSsoForm({ ...ssoForm, defaultRole: e.target.value })} placeholder="DOCTOR" />
            <Select label="Enabled" value={ssoForm.enabled} onChange={(e) => setSsoForm({ ...ssoForm, enabled: e.target.value })}>
              <option value="true">Enabled</option>
              <option value="false">Disabled</option>
            </Select>
          </div>
          <label style={{ display: 'grid', gap: 4, fontSize: 12, marginTop: 8 }}>
            Provider config JSON (secrets are masked after save)
            <textarea
              aria-label="SSO provider config JSON"
              rows={9}
              value={ssoForm.config}
              onChange={(e) => setSsoForm({ ...ssoForm, config: e.target.value })}
              style={{ fontFamily: 'monospace', fontSize: 12, padding: 8, borderRadius: 8, border: '1px solid var(--sq-border)' }}
            />
          </label>
          <div style={{ marginTop: 8 }}>
            <Button loading={busy === 'action'} disabled={!ssoForm.code.trim() || !ssoForm.name.trim()} onClick={() => void saveSso()}>
              Save SSO provider
            </Button>
          </div>
        </Can>
      </div>

      <div>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>{t('SCIM provisioning tokens')}</h3>
        {issuedSecret ? (
          <StatusIndicator tone="warning" label={`SCIM secret (shown once): ${issuedSecret}`} />
        ) : null}
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Name</TableHead>
              <TableHead>Prefix</TableHead>
              <TableHead>Default role</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Last used</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {tokens.length === 0 ? (
              <TableRow>
                <TableCell colSpan={6}>No SCIM tokens issued.</TableCell>
              </TableRow>
            ) : (
              tokens.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.name}</TableCell>
                  <TableCell><code>{row.tokenPrefix}</code></TableCell>
                  <TableCell>{row.defaultRole ?? '-'}</TableCell>
                  <TableCell>{row.status}</TableCell>
                  <TableCell>{fmt(row.lastUsedAt)}</TableCell>
                  <TableCell>
                    <Can anyOf="identity:manage:scim">
                      {row.status === 'ACTIVE' ? (
                        <Button
                          size="sm"
                          variant="outline"
                          loading={busy === 'action'}
                          onClick={() =>
                            void run(
                              async () => {
                                await apiFetch(`/identity/scim/tokens/${row.id}/revoke`, { method: 'POST', body: '{}' });
                              },
                              'SCIM token revoked.',
                              'Failed to revoke SCIM token',
                            )
                          }
                        >
                          Revoke
                        </Button>
                      ) : null}
                    </Can>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
        <Can anyOf="identity:manage:scim">
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginTop: 8 }}>
            <div style={{ width: 220 }}>
              <Input label="Token name" value={scimForm.name} onChange={(e) => setScimForm({ ...scimForm, name: e.target.value })} placeholder="HR sync" />
            </div>
            <div style={{ width: 180 }}>
              <Input label="Default role" value={scimForm.defaultRole} onChange={(e) => setScimForm({ ...scimForm, defaultRole: e.target.value })} placeholder="NURSE" />
            </div>
            <Button loading={busy === 'scim'} disabled={!scimForm.name.trim()} onClick={() => void createScimToken()}>
              Issue SCIM token
            </Button>
          </div>
          <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginTop: 6 }}>
            SCIM 2.0 base URL: <code>/api/v1/scim/v2</code> (Users, Groups, ServiceProviderConfig) with{' '}
            <code>Authorization: Bearer &lt;token&gt;</code>.
          </div>
        </Can>
      </div>

      <div>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>{t('Identity security policy (MFA enforcement and sessions)')}</h3>
        {policies.length === 0 ? <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>No policy loaded.</div> : null}
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 8 }}>
          <Select label="Require MFA for all users" value={policyForm.mfaRequiredAll} onChange={(e) => setPolicyForm({ ...policyForm, mfaRequiredAll: e.target.value })}>
            <option value="false">No</option>
            <option value="true">Yes</option>
          </Select>
          <Input label="MFA required roles (comma separated)" value={policyForm.mfaRequiredRoles} onChange={(e) => setPolicyForm({ ...policyForm, mfaRequiredRoles: e.target.value })} />
          <Input label="Session idle minutes" value={policyForm.sessionIdleMinutes} onChange={(e) => setPolicyForm({ ...policyForm, sessionIdleMinutes: e.target.value })} />
          <Input label="Max active sessions" value={policyForm.maxActiveSessions} onChange={(e) => setPolicyForm({ ...policyForm, maxActiveSessions: e.target.value })} />
          <Input label="Break-glass max minutes" value={policyForm.breakGlassMaxMinutes} onChange={(e) => setPolicyForm({ ...policyForm, breakGlassMaxMinutes: e.target.value })} />
          <Input label="Notes" value={policyForm.notes} onChange={(e) => setPolicyForm({ ...policyForm, notes: e.target.value })} />
        </div>
        <Can anyOf="identity:manage:security">
          <div style={{ marginTop: 8 }}>
            <Button loading={busy === 'action'} onClick={() => void savePolicy()}>
              Save security policy
            </Button>
          </div>
        </Can>
      </div>

      <div>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>{t('Break-glass access')}</h3>
        {redeemedToken ? (
          <StatusIndicator tone="warning" label={`Break-glass token (short-lived): ${redeemedToken}`} />
        ) : null}
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Scope</TableHead>
              <TableHead>Reason</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Requested</TableHead>
              <TableHead>Expires</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {breakGlass.length === 0 ? (
              <TableRow>
                <TableCell colSpan={6}>No break-glass requests.</TableCell>
              </TableRow>
            ) : (
              breakGlass.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.scope}</TableCell>
                  <TableCell>{row.reason}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'APPROVED' ? 'success' : row.status === 'PENDING' ? 'warning' : 'neutral'} size="sm">
                      {row.status}
                    </Badge>
                  </TableCell>
                  <TableCell>{fmt(row.requestedAt)}</TableCell>
                  <TableCell>{fmt(row.expiresAt)}</TableCell>
                  <TableCell>
                    <Stack direction="row" gap={6}>
                      <Can anyOf="identity:approve:breakglass">
                        {row.status === 'PENDING' ? (
                          <>
                            <Button
                              size="sm"
                              loading={busy === 'action'}
                              onClick={() =>
                                void run(
                                  async () => {
                                    await apiFetch(`/identity/security/break-glass/${row.id}/approve`, { method: 'POST', body: JSON.stringify({ note: 'Approved' }) });
                                  },
                                  'Break-glass approved.',
                                  'Failed to approve break-glass',
                                )
                              }
                            >
                              Approve
                            </Button>
                            <Button
                              size="sm"
                              variant="danger"
                              loading={busy === 'action'}
                              onClick={() =>
                                void run(
                                  async () => {
                                    await apiFetch(`/identity/security/break-glass/${row.id}/reject`, { method: 'POST', body: JSON.stringify({ note: 'Rejected' }) });
                                  },
                                  'Break-glass rejected.',
                                  'Failed to reject break-glass',
                                )
                              }
                            >
                              Reject
                            </Button>
                          </>
                        ) : null}
                      </Can>
                      <Can anyOf="identity:manage:security">
                        {row.status === 'APPROVED' || row.status === 'PENDING' ? (
                          <Button
                            size="sm"
                            variant="outline"
                            loading={busy === 'action'}
                            onClick={() =>
                              void run(
                                async () => {
                                  await apiFetch(`/identity/security/break-glass/${row.id}/revoke`, { method: 'POST', body: '{}' });
                                },
                                'Break-glass revoked.',
                                'Failed to revoke break-glass',
                              )
                            }
                          >
                            Revoke
                          </Button>
                        ) : null}
                      </Can>
                      {row.status === 'APPROVED' && row.active ? (
                        <Button
                          size="sm"
                          variant="outline"
                          loading={busy === 'action'}
                          onClick={() =>
                            void run(
                              async () => {
                                const result = await apiFetch<{ accessToken: string }>(`/identity/security/break-glass/${row.id}/redeem`, { method: 'POST', body: '{}' });
                                setRedeemedToken(result.accessToken);
                              },
                              'Break-glass token issued.',
                              'Failed to redeem break-glass',
                            )
                          }
                        >
                          Redeem
                        </Button>
                      ) : null}
                    </Stack>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginTop: 8 }}>
          <div style={{ width: 220 }}>
            <Input label="Break-glass reason" value={breakForm.reason} onChange={(e) => setBreakForm({ ...breakForm, reason: e.target.value })} />
          </div>
          <div style={{ width: 220 }}>
            <Input label="Break-glass scope" value={breakForm.scope} onChange={(e) => setBreakForm({ ...breakForm, scope: e.target.value })} placeholder="emergency clinical access" />
          </div>
          <Button
            loading={busy === 'action'}
            disabled={!breakForm.reason.trim() || !breakForm.scope.trim()}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/identity/security/break-glass', {
                    method: 'POST',
                    body: JSON.stringify({ reason: breakForm.reason, scope: breakForm.scope }),
                  });
                  setBreakForm({ reason: '', scope: '' });
                },
                'Break-glass request submitted.',
                'Failed to request break-glass access',
              )
            }
          >
            Request break-glass access
          </Button>
        </div>
      </div>
    </Stack>
  );
}
