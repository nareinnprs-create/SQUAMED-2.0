'use client';

import { useRouter } from 'next/navigation';
import { useCallback, useEffect, useState } from 'react';
import { useAuth } from '@squamed/auth';
import { landingPath } from '@/lib/nav-entitlements';
import { navItems } from '@/lib/nav-items';
import { Button, Card, CardContent, Input, Select, StatusIndicator, setLocale, useI18n } from '@squamed/ui';
import type { Locale } from '@squamed/ui';
import { useShellStore } from '@/lib/shell-store';
import { DEMO_LOGINS, DEMO_PASSWORD } from '@/lib/demo-logins';

const LANGUAGES: Array<{ value: Locale; label: string }> = [
  { value: 'en', label: 'English' },
  { value: 'hi', label: 'हिन्दी' },
  { value: 'ta', label: 'தமிழ்' },
];

const API_BASE = process.env.NEXT_PUBLIC_API_BASE_URL ?? 'http://localhost:8080/api/v1';

interface SsoProvider {
  code: string;
  name: string;
  providerType: string;
  mode: string;
}

interface MfaEnrollmentState {
  mfaToken: string;
  otpAuthUrl: string;
  secret: string;
  code: string;
  recoveryCodes: string[] | null;
  pendingUser: { permissions: string[]; roles: string[] } | null;
  error: string | null;
}

export default function LoginPage() {
  const { t } = useI18n();
  const router = useRouter();
  const { login, verifyMfa, ssoCallback, ldapLogin, beginMfaEnrollment, confirmMfaEnrollment } = useAuth();
  const locale = useShellStore((state) => state.locale);
  const setStoreLocale = useShellStore((state) => state.setLocale);
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [mfaToken, setMfaToken] = useState<string | null>(null);
  const [mfaCode, setMfaCode] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [demoSeat, setDemoSeat] = useState('');
  const [providers, setProviders] = useState<SsoProvider[]>([]);
  const [ldapProvider, setLdapProvider] = useState<string | null>(null);
  const [ldapUsername, setLdapUsername] = useState('');
  const [ldapPassword, setLdapPassword] = useState('');
  const [enrollment, setEnrollment] = useState<MfaEnrollmentState | null>(null);
  const demoMode = process.env.NEXT_PUBLIC_DEMO_LOGINS === '1';

  const goAfterLogin = useCallback(
    (user: { permissions: string[]; roles: string[] }) => {
      router.push(landingPath(navItems, user.permissions, user.roles));
    },
    [router],
  );

  const startEnrollment = useCallback(
    async (token: string) => {
      setSubmitting(true);
      setError(null);
      try {
        const setup = await beginMfaEnrollment(token);
        setEnrollment({
          mfaToken: token,
          otpAuthUrl: setup.otpAuthUrl,
          secret: setup.secret,
          code: '',
          recoveryCodes: null,
          pendingUser: null,
          error: null,
        });
      } catch (e) {
        setError(e instanceof Error ? e.message : t('MFA enrollment could not start.'));
      } finally {
        setSubmitting(false);
      }
    },
    [beginMfaEnrollment, t],
  );

  // Handle SSO callback query parameters (?code=&state= or ?SAMLResponse=...) and load enabled providers.
  useEffect(() => {
    let active = true;
    void (async () => {
      let loaded: SsoProvider[] = [];
      try {
        const response = await fetch(`${API_BASE}/auth/sso/providers`);
        if (response.ok) {
          const json = (await response.json()) as { data: SsoProvider[] };
          loaded = Array.isArray(json.data) ? json.data : [];
          if (active) setProviders(loaded);
        }
      } catch {
        loaded = [];
      }
      if (!active || typeof window === 'undefined') return;
      const params = new URLSearchParams(window.location.search);
      const providerCode =
        params.get('provider') ||
        params.get('sso') ||
        window.localStorage.getItem('squamed.sso.provider') ||
        (loaded.length === 1 ? loaded[0].code : null);
      const isCallback = params.has('code') || params.has('SAMLResponse') || params.has('sandbox');
      if (!isCallback || !providerCode) return;
      const payload: Record<string, string> = {};
      params.forEach((value, key) => {
        if (key !== 'provider' && key !== 'sso') payload[key] = value;
      });
      setSubmitting(true);
      setError(null);
      try {
        const result = await ssoCallback(providerCode, payload);
        if (result.step === 'success') {
          goAfterLogin(result.user);
        } else if (result.step === 'mfa_required') {
          setMfaToken(result.mfaToken);
        } else if (result.step === 'mfa_enrollment_required') {
          await startEnrollment(result.mfaToken);
        } else {
          setError(t('Single sign-on could not be completed.'));
        }
      } catch (e) {
        setError(e instanceof Error ? e.message : t('Single sign-on could not be completed.'));
      } finally {
        setSubmitting(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [goAfterLogin, ssoCallback, startEnrollment, t]);

  function switchLanguage(next: Locale) {
    setLocale(next);
    setStoreLocale(next);
  }

  async function startSso(provider: SsoProvider) {
    if (provider.providerType === 'LDAP') {
      setLdapProvider(provider.code);
      setError(null);
      return;
    }
    setSubmitting(true);
    setError(null);
    try {
      if (typeof window !== 'undefined') window.localStorage.setItem('squamed.sso.provider', provider.code);
      const redirectUri = typeof window !== 'undefined' ? `${window.location.origin}/login` : undefined;
      const query = redirectUri ? `?redirectUri=${encodeURIComponent(redirectUri)}` : '';
      const response = await fetch(`${API_BASE}/auth/sso/${encodeURIComponent(provider.code)}/start${query}`, { method: 'POST' });
      const json = (await response.json()) as { data?: { redirectUrl?: string | null; detail?: string }; error?: { message?: string } };
      if (!response.ok) throw new Error(json.error?.message ?? `SSO start failed (${response.status})`);
      if (json.data?.redirectUrl) {
        window.location.href = json.data.redirectUrl;
      } else {
        setError(json.data?.detail ?? t('SSO provider did not return a redirect URL.'));
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not start single sign-on.'));
    } finally {
      setSubmitting(false);
    }
  }

  async function submitLdap(event: React.FormEvent) {
    event.preventDefault();
    if (!ldapProvider) return;
    setSubmitting(true);
    setError(null);
    try {
      const result = await ldapLogin(ldapProvider, ldapUsername, ldapPassword);
      if (result.step === 'success') {
        goAfterLogin(result.user);
      } else if (result.step === 'mfa_required') {
        setMfaToken(result.mfaToken);
      } else if (result.step === 'mfa_enrollment_required') {
        await startEnrollment(result.mfaToken);
      } else {
        setError(t('Invalid LDAP credentials.'));
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : t('LDAP sign-in failed.'));
    } finally {
      setSubmitting(false);
    }
  }

  async function handleLogin(event: React.FormEvent) {
    event.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      const result = await login(username, password);
      if (result.step === 'success') {
        goAfterLogin(result.user);
      } else if (result.step === 'mfa_required') {
        setMfaToken(result.mfaToken);
      } else if (result.step === 'mfa_enrollment_required') {
        await startEnrollment(result.mfaToken);
      } else {
        let apiReachable = true;
        try {
          await fetch(`${API_BASE}/health`, { method: 'GET' });
        } catch {
          apiReachable = false;
        }
        setError(
          apiReachable
            ? t('Invalid credentials. Please check your username and password.')
            : t('The API is not reachable yet. The demo backend is not connected to this URL.'),
        );
      }
    } catch {
      setError(t('The demo backend is waking up or unreachable. Wait a minute and try again.'));
    } finally {
      setSubmitting(false);
    }
  }

  async function handleMfa(event: React.FormEvent) {
    event.preventDefault();
    if (!mfaToken) return;
    setSubmitting(true);
    setError(null);
    try {
      const result = await verifyMfa(mfaToken, mfaCode.trim());
      if (result.step === 'success') {
        goAfterLogin(result.user);
      } else {
        setError(t('Invalid verification or recovery code.'));
      }
    } catch {
      setError(t('The demo backend is waking up or unreachable. Wait a minute and try again.'));
    } finally {
      setSubmitting(false);
    }
  }

  async function handleEnrollmentConfirm(event: React.FormEvent) {
    event.preventDefault();
    if (!enrollment) return;
    setSubmitting(true);
    setEnrollment({ ...enrollment, error: null });
    try {
      const outcome = await confirmMfaEnrollment(enrollment.mfaToken, enrollment.code.trim());
      const result = outcome.result;
      if (result.step === 'success') {
        setEnrollment({
          ...enrollment,
          recoveryCodes: outcome.recoveryCodes,
          pendingUser: { permissions: result.user.permissions, roles: result.user.roles },
        });
      } else {
        setEnrollment({ ...enrollment, error: t('MFA enrollment could not be completed.') });
      }
    } catch (e) {
      setEnrollment({ ...enrollment, error: e instanceof Error ? e.message : t('Invalid verification code.') });
    } finally {
      setSubmitting(false);
    }
  }

  const cardWidth = 420;

  return (
    <div
      style={{
        minHeight: '100vh',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        background: 'var(--sq-bg)',
      }}
    >
      <Card style={{ width: cardWidth }}>
        <CardContent>
          <div style={{ marginBottom: 20 }}>
            <h1 style={{ margin: 0, fontSize: 22, fontWeight: 700 }}>SQUAMED</h1>
            <p style={{ margin: '4px 0 0', fontSize: 13, color: 'var(--sq-fg-muted)' }}>
              {t('AI-native hospital operating system')}
            </p>
          </div>

          {enrollment ? (
            enrollment.recoveryCodes ? (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                <StatusIndicator tone="success" label={t('MFA is enabled. Store these recovery codes safely - they are shown once.')} />
                <div
                  style={{
                    display: 'grid',
                    gridTemplateColumns: '1fr 1fr',
                    gap: 6,
                    fontFamily: 'monospace',
                    fontSize: 14,
                    padding: 10,
                    border: '1px solid var(--sq-border)',
                    borderRadius: 8,
                  }}
                >
                  {enrollment.recoveryCodes.map((code) => (
                    <span key={code}>{code}</span>
                  ))}
                </div>
                <div style={{ display: 'flex', gap: 8 }}>
                  <Button variant="outline" type="button" onClick={() => window.print()}>
                    {t('Print recovery codes')}
                  </Button>
                  <Button
                    type="button"
                    onClick={() => {
                      if (enrollment.pendingUser) goAfterLogin(enrollment.pendingUser);
                    }}
                  >
                    {t('Continue')}
                  </Button>
                </div>
              </div>
            ) : (
              <form onSubmit={handleEnrollmentConfirm} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                <StatusIndicator tone="information" label={t('Your hospital policy requires MFA. Enrol your authenticator app to continue.')} />
                <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
                  {t('Add this secret to your authenticator app, then enter the current 6-digit code.')}
                </div>
                <code
                  style={{
                    display: 'inline-block',
                    padding: '8px 12px',
                    borderRadius: 8,
                    border: '1px solid var(--sq-border)',
                    background: 'var(--sq-surface)',
                    fontFamily: 'monospace',
                    fontSize: 14,
                    letterSpacing: 1,
                  }}
                >
                  {enrollment.secret}
                </code>
                <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)', wordBreak: 'break-all' }}>{enrollment.otpAuthUrl}</div>
                <Input
                  label={t('6-digit verification code')}
                  value={enrollment.code}
                  onChange={(e) => setEnrollment({ ...enrollment, code: e.target.value })}
                  placeholder="000000"
                  size="md"
                  autoFocus
                />
                {enrollment.error ? <StatusIndicator tone="critical" label={enrollment.error} /> : null}
                <Button type="submit" disabled={submitting || enrollment.code.trim().length !== 6}>
                  {submitting ? t('Verifying...') : t('Confirm and enable MFA')}
                </Button>
                <Button variant="ghost" size="sm" type="button" onClick={() => setEnrollment(null)}>
                  {t('Back to sign in')}
                </Button>
              </form>
            )
          ) : mfaToken ? (
            <form onSubmit={handleMfa} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              <Input
                label={t('6-digit verification code or recovery code')}
                value={mfaCode}
                onChange={(e) => setMfaCode(e.target.value)}
                placeholder="000000 or XXXX-XXXX"
                size="md"
                autoFocus
              />
              {error ? <StatusIndicator tone="critical" label={error} /> : null}
              <Button type="submit" disabled={submitting || mfaCode.trim().length < 6}>
                {submitting ? t('Verifying...') : t('Verify')}
              </Button>
              <Button
                variant="ghost"
                size="sm"
                type="button"
                onClick={() => {
                  setMfaToken(null);
                  setMfaCode('');
                }}
              >
                {t('Back to sign in')}
              </Button>
            </form>
          ) : ldapProvider ? (
            <form onSubmit={submitLdap} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              <div style={{ fontSize: 13, fontWeight: 600 }}>{t('LDAP sign-in')} - {ldapProvider}</div>
              <Input
                label={t('LDAP username')}
                value={ldapUsername}
                onChange={(e) => setLdapUsername(e.target.value)}
                size="md"
                autoComplete="username"
              />
              <Input
                label={t('LDAP password')}
                type="password"
                value={ldapPassword}
                onChange={(e) => setLdapPassword(e.target.value)}
                size="md"
                autoComplete="current-password"
              />
              {error ? <StatusIndicator tone="critical" label={error} /> : null}
              <Button type="submit" disabled={submitting || !ldapUsername || !ldapPassword}>
                {submitting ? t('Signing in...') : t('Sign in with LDAP')}
              </Button>
              <Button variant="ghost" size="sm" type="button" onClick={() => setLdapProvider(null)}>
                {t('Back to sign in')}
              </Button>
            </form>
          ) : (
            <form onSubmit={handleLogin} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              {demoMode ? (
                <Select
                  label={t('Demo seat')}
                  value={demoSeat}
                  onChange={(e) => {
                    const seat = DEMO_LOGINS.find((item) => item.email === e.target.value);
                    setDemoSeat(e.target.value);
                    setUsername(seat?.email ?? '');
                    setPassword(seat ? DEMO_PASSWORD : '');
                  }}
                  size="md"
                >
                  <option value="">{t('Sign in as.')}</option>
                  {DEMO_LOGINS.map((item) => (
                    <option key={item.email} value={item.email}>
                      {item.department} - {item.role}
                    </option>
                  ))}
                </Select>
              ) : null}
              <Input
                label={t('Email or phone')}
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                placeholder="admin@squamed.local"
                size="md"
                autoComplete="username"
              />
              <Input
                label={t('Password')}
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder=" "
                size="md"
                autoComplete="current-password"
              />
              {error ? <StatusIndicator tone="critical" label={error} /> : null}
              <Button type="submit" disabled={submitting || !username || !password}>
                {submitting ? t('Signing in...') : t('Sign in')}
              </Button>
              {providers.length > 0 ? (
                <div style={{ display: 'grid', gap: 6, paddingTop: 4 }}>
                  <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', textAlign: 'center' }}>{t('Or sign in with')}</div>
                  {providers.map((provider) => (
                    <Button
                      key={provider.code}
                      type="button"
                      variant="outline"
                      disabled={submitting}
                      onClick={() => void startSso(provider)}
                    >
                      {provider.name} ({provider.providerType}
                      {provider.mode === 'SANDBOX' ? ' · sandbox' : ''})
                    </Button>
                  ))}
                </div>
              ) : null}
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', textAlign: 'center' }}>
                {demoMode
                  ? t('Every demo seat uses the password Demo@12345')
                  : t('Default dev account: admin@squamed.local')}
              </div>
              <div style={{ display: 'flex', justifyContent: 'center', gap: 6, paddingTop: 4 }}>
                {LANGUAGES.map((language) => (
                  <Button
                    key={language.value}
                    type="button"
                    variant={locale === language.value ? 'primary' : 'outline'}
                    size="sm"
                    aria-pressed={locale === language.value}
                    onClick={() => switchLanguage(language.value)}
                  >
                    {language.label}
                  </Button>
                ))}
              </div>
            </form>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
