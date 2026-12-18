'use client';

import { useRouter } from 'next/navigation';
import { useState } from 'react';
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

export default function LoginPage() {
  const { t } = useI18n();
  const router = useRouter();
  const { login, verifyMfa } = useAuth();
  const locale = useShellStore((state) => state.locale);
  const setStoreLocale = useShellStore((state) => state.setLocale);
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [mfaToken, setMfaToken] = useState<string | null>(null);
  const [mfaCode, setMfaCode] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [demoSeat, setDemoSeat] = useState('');
  const demoMode = process.env.NEXT_PUBLIC_DEMO_LOGINS === '1';

  function switchLanguage(next: Locale) {
    setLocale(next);
    setStoreLocale(next);
  }

  async function handleLogin(event: React.FormEvent) {
    event.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      const result = await login(username, password);
      if (result.step === 'success') {
        router.push(landingPath(navItems, result.user.permissions, result.user.roles));
      } else if (result.step === 'mfa_required') {
        setMfaToken(result.mfaToken);
      } else {
        // A hosted UI can be up while its API is not: say so instead of blaming the password.
        let apiReachable = true;
        try {
          await fetch(`${process.env.NEXT_PUBLIC_API_BASE_URL ?? 'http://localhost:8080/api/v1'}/health`, { method: 'GET' });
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
      // A thrown fetch (cold backend, network failure) must not leave the button spinning.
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
      const result = await verifyMfa(mfaToken, mfaCode);
      if (result.step === 'success') {
        router.push(landingPath(navItems, result.user.permissions, result.user.roles));
      } else {
        setError(t('Invalid verification code.'));
      }
    } catch {
      setError(t('The demo backend is waking up or unreachable. Wait a minute and try again.'));
    } finally {
      setSubmitting(false);
    }
  }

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
      <Card style={{ width: 380 }}>
        <CardContent>
          <div style={{ marginBottom: 20 }}>
            <h1 style={{ margin: 0, fontSize: 22, fontWeight: 700 }}>SQUAMED</h1>
            <p style={{ margin: '4px 0 0', fontSize: 13, color: 'var(--sq-fg-muted)' }}>
              {t('AI-native hospital operating system')}
            </p>
          </div>

          {mfaToken ? (
            <form onSubmit={handleMfa} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              <Input
                label={t('6-digit verification code')}
                value={mfaCode}
                onChange={(e) => setMfaCode(e.target.value)}
                placeholder="000000"
                size="md"
                autoFocus
              />
              {error ? <StatusIndicator tone="critical" label={error} /> : null}
              <Button type="submit" disabled={submitting || mfaCode.length !== 6}>
                {submitting ? t('Verifying...') : t('Verify')}
              </Button>
              <Button
                variant="ghost"
                size="sm"
                onClick={() => {
                  setMfaToken(null);
                  setMfaCode('');
                }}
              >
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
                placeholder="••••••••"
                size="md"
                autoComplete="current-password"
              />
              {error ? <StatusIndicator tone="critical" label={error} /> : null}
              <Button type="submit" disabled={submitting || !username || !password}>
                {submitting ? t('Signing in...') : t('Sign in')}
              </Button>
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
