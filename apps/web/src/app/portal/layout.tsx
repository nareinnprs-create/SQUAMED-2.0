'use client';

import Link from 'next/link';
import { usePathname, useRouter } from 'next/navigation';
import { useEffect, useState } from 'react';
import { useAuth } from '@squamed/auth';
import { Button, setLocale, useI18n } from '@squamed/ui';
import type { Locale } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { useShellStore } from '@/lib/shell-store';

const LINKS = [
  { href: '/portal', label: 'Home' },
  { href: '/portal/appointments', label: 'Appointments' },
  { href: '/portal/reports', label: 'Results' },
  { href: '/portal/prescriptions', label: 'Prescriptions' },
  { href: '/portal/bills', label: 'Bills' },
  { href: '/portal/records', label: 'Records' },
  { href: '/portal/teleconsults', label: 'Teleconsult' },
  { href: '/portal/reminders', label: 'Reminders' },
  { href: '/portal/caregivers', label: 'Family & caregivers' },
  { href: '/portal/consents', label: 'Consents' },
  { href: '/portal/notifications', label: 'Notifications' },
  { href: '/portal/documents', label: 'Documents' },
  { href: '/portal/passes', label: 'Attendant passes' },
  { href: '/portal/rights', label: 'Rights & requests' },
  { href: '/portal/feedback', label: 'Feedback' },
  { href: '/portal/international', label: 'International desk' },
  { href: '/portal/profile', label: 'Profile' },
];

const LANGUAGES: Array<{ value: Locale; label: string }> = [
  { value: 'en', label: 'English' },
  { value: 'hi', label: 'हिन्दी' },
  { value: 'ta', label: 'தமிழ்' },
  { value: 'mr', label: 'मराठी' },
  { value: 'bn', label: 'বাংলা' },
  { value: 'te', label: 'తెలుగు' },
  { value: 'kn', label: 'ಕನ್ನಡ' },
  { value: 'ml', label: 'മലയാളം' },
  { value: 'gu', label: 'ગુજરાતી' },
];

// The patient's own shell: no staff sidebar, no hospital modules, only what belongs to them.
export default function PortalLayout({ children }: { children: React.ReactNode }) {
  const { t } = useI18n();
  const router = useRouter();
  const pathname = usePathname() ?? '';
  const { user, isAuthenticated, isLoading, logout } = useAuth();
  const { apiFetch, isReady } = useApi();
  const locale = useShellStore((state) => state.locale);
  const setStoreLocale = useShellStore((state) => state.setLocale);
  const canPortal = user?.permissions?.includes('portal:read:self') ?? false;
  // The header names the patient whose record this is, not the login identity: they can differ
  // when a relative or a clerk holds the account.
  const [patientName, setPatientName] = useState<string | null>(null);
  const [lowBandwidth, setLowBandwidth] = useState(false);

  useEffect(() => {
    const stored = window.localStorage.getItem('sq-portal-low-bandwidth');
    const connection = (navigator as Navigator & { connection?: { saveData?: boolean } }).connection;
    setLowBandwidth(stored === 'true' || (stored === null && Boolean(connection?.saveData)));
  }, []);

  function toggleLowBandwidth() {
    setLowBandwidth((current) => {
      const next = !current;
      window.localStorage.setItem('sq-portal-low-bandwidth', String(next));
      return next;
    });
  }

  useEffect(() => {
    if (!isReady || !canPortal) return;
    void apiFetch<{ name: string }>('/portal/me')
      .then((me) => setPatientName(me?.name ?? null))
      .catch(() => setPatientName(null));
  }, [apiFetch, isReady, canPortal]);

  useEffect(() => {
    if (isLoading) return;
    if (!isAuthenticated) {
      router.replace('/login');
      return;
    }
    if (!canPortal) router.replace('/dashboard');
  }, [isLoading, isAuthenticated, canPortal, router]);

  if (!isAuthenticated || !canPortal) return null;

  function switchLanguage(next: Locale) {
    setLocale(next);
    setStoreLocale(next);
  }

  return (
    <div style={{ minHeight: '100vh', background: 'var(--sq-bg)', color: 'var(--sq-fg)' }}>
      <a
        href="#portal-main"
        style={{
          position: 'absolute',
          left: -9999,
          top: 8,
          padding: '8px 12px',
          background: 'var(--sq-primary)',
          color: '#fff',
          borderRadius: 6,
          zIndex: 100,
        }}
        onFocus={(event) => {
          event.currentTarget.style.left = '12px';
        }}
        onBlur={(event) => {
          event.currentTarget.style.left = '-9999px';
        }}
      >
        {t('Skip to main content')}
      </a>
      <style>{`
        .portal-shell a:focus-visible, .portal-shell button:focus-visible, .portal-shell input:focus-visible, .portal-shell select:focus-visible, .portal-shell textarea:focus-visible {
          outline: 2px solid var(--sq-primary);
          outline-offset: 2px;
        }
        .portal-shell button, .portal-shell a[role="button"] { min-height: 44px; }
        @media (prefers-reduced-motion: reduce) {
          .portal-shell *, .portal-shell *::before, .portal-shell *::after { animation-duration: 0.01ms !important; transition-duration: 0.01ms !important; }
        }
        .portal-shell[data-low-bandwidth="true"] * { box-shadow: none !important; }
        .portal-shell[data-low-bandwidth="true"] { background: #fff !important; }
        .portal-shell[data-low-bandwidth="true"] main { padding-top: 16px !important; }
        @media (max-width: 640px) {
          .portal-shell header { padding: 10px 14px !important; gap: 10px !important; }
          .portal-shell main { padding: 16px 12px 40px !important; }
          .portal-shell nav { order: 4; width: 100%; }
        }
      `}</style>
      <div className="portal-shell" data-low-bandwidth={lowBandwidth ? 'true' : 'false'}>
      <header
        style={{
          display: 'flex',
          alignItems: 'center',
          gap: 24,
          padding: '14px 28px',
          background: 'var(--sq-surface)',
          borderBottom: '1px solid var(--sq-border)',
          flexWrap: 'wrap',
        }}
      >
        <Link href="/portal" style={{ fontWeight: 700, letterSpacing: '0.04em', color: 'var(--sq-primary)' }}>
          SQUAMED
        </Link>
        <span style={{ color: 'var(--sq-fg-muted)', fontSize: 13 }}>{t('Patient portal')}</span>
        <nav aria-label={t('Portal navigation')} style={{ display: 'flex', gap: 16, flex: 1, flexWrap: 'wrap' }}>
          {LINKS.map((link) => {
            const active = link.href === '/portal' ? pathname === '/portal' : pathname.startsWith(link.href);
            return (
              <Link
                key={link.href}
                href={link.href}
                aria-current={active ? 'page' : undefined}
                style={{
                  fontSize: 14,
                  color: active ? 'var(--sq-primary)' : 'var(--sq-fg-muted)',
                  fontWeight: active ? 600 : 400,
                  textDecoration: 'none',
                }}
              >
                {t(link.label)}
              </Link>
            );
          })}
        </nav>
        <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{patientName ?? user?.displayName ?? user?.email}</span>
        <Button
          size="sm"
          variant={lowBandwidth ? 'primary' : 'outline'}
          aria-pressed={lowBandwidth}
          onClick={toggleLowBandwidth}
        >
          {t('Low bandwidth')}
        </Button>
        <div role="group" aria-label={t('Language')} style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
          {LANGUAGES.map((language) => (
            <Button
              key={language.value}
              size="sm"
              variant={locale === language.value ? 'primary' : 'outline'}
              aria-pressed={locale === language.value}
              lang={language.value}
              onClick={() => switchLanguage(language.value)}
            >
              {language.label}
            </Button>
          ))}
        </div>
        <button
          type="button"
          onClick={() => {
            logout();
            router.replace('/login');
          }}
          style={{
            fontSize: 13,
            padding: '6px 12px',
            borderRadius: 8,
            border: '1px solid var(--sq-border)',
            background: 'transparent',
            color: 'var(--sq-fg)',
            cursor: 'pointer',
          }}
        >
          {t('Sign out')}
        </button>
      </header>
      <main id="portal-main" tabIndex={-1} style={{ maxWidth: 1080, margin: '0 auto', padding: '28px 20px 60px' }}>{children}</main>
      </div>
    </div>
  );
}
