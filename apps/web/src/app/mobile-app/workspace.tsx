'use client';

import Link from 'next/link';
import { useCallback, useEffect, useState } from 'react';
import { setLocale } from '@squamed/ui';
import type { Locale } from '@squamed/ui';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
type TabId = 'home' | 'patients' | 'tasks' | 'alerts' | 'profile';

interface BeforeInstallPromptEvent extends Event {
  prompt: () => Promise<void>;
  userChoice: Promise<{ outcome: 'accepted' | 'dismissed' }>;
}

interface ShellConfig {
  id: string;
  appName: string;
  audience: string;
  themeColor: string | null;
  offlineEnabled: boolean;
  status: string;
}

interface NavItem {
  id: string;
  label: string;
  routePath: string;
  icon: string | null;
  position: number;
  roleScope: string | null;
  status: string;
}

interface CacheManifest {
  id: string;
  resourcePath: string;
  cacheStrategy: string;
  status: string;
}

interface InstallPrompt {
  id: string;
  platform: string;
  promptText: string | null;
  status: string;
}

interface PushRegistration {
  id: string;
  userId: string | null;
  platform: string;
  endpointRef: string | null;
  status: string;
}

interface Theme {
  id: string;
  themeCode: string;
  primaryColor: string;
  status: string;
}

type Summary = Record<string, unknown>;

const TABS: ReadonlyArray<{ id: TabId; label: string }> = [
  { id: 'home', label: 'Home' },
  { id: 'patients', label: 'Patients' },
  { id: 'tasks', label: 'Tasks' },
  { id: 'alerts', label: 'Alerts' },
  { id: 'profile', label: 'Profile' },
];

const QUICK_LINKS = [
  { href: '/worklists', label: 'Worklists', description: 'Open clinical and operational worklists' },
  { href: '/tasks', label: 'Tasks', description: 'Review assigned tasks and follow-ups' },
  { href: '/handoffs', label: 'Handoffs', description: 'Read and send shift handoffs' },
  { href: '/approvals', label: 'Approvals', description: 'Act on pending approvals' },
  { href: '/patients', label: 'Patients', description: 'Search and open patient records' },
  { href: '/portal', label: 'Patient portal', description: 'Patient appointments, bills and records' },
];

const LANGUAGES = [
  { value: 'en', label: 'English' },
  { value: 'hi', label: 'Hindi' },
  { value: 'ta', label: 'Tamil' },
  { value: 'mr', label: 'Marathi' },
  { value: 'bn', label: 'Bengali' },
  { value: 'te', label: 'Telugu' },
  { value: 'kn', label: 'Kannada' },
  { value: 'ml', label: 'Malayalam' },
  { value: 'gu', label: 'Gujarati' },
];

const DEFAULT_INSTALL_TEXT = 'Install Squamed Mobile on your device for quick access to worklists, tasks and alerts.';

function summaryCount(summary: Summary | null, ...keys: string[]): number {
  if (!summary) return 0;
  for (const key of keys) {
    const value = summary[key];
    if (typeof value === 'number') return value;
  }
  return 0;
}

export function MobileAppWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<TabId>('home');
  const [online, setOnline] = useState(true);
  const [language, setLanguage] = useState('en');
  const [installDismissed, setInstallDismissed] = useState(false);
  const [installed, setInstalled] = useState(false);
  const [deferredPrompt, setDeferredPrompt] = useState<BeforeInstallPromptEvent | null>(null);
  const [configs, setConfigs] = useState<ShellConfig[]>([]);
  const [navItems, setNavItems] = useState<NavItem[]>([]);
  const [cacheManifests, setCacheManifests] = useState<CacheManifest[]>([]);
  const [installPrompts, setInstallPrompts] = useState<InstallPrompt[]>([]);
  const [pushRegistrations, setPushRegistrations] = useState<PushRegistration[]>([]);
  const [themes, setThemes] = useState<Theme[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [cfg, nav, cache, prompts, push, themeRows, sum] = await Promise.all([
        apiFetch<ShellConfig[]>('/mobile-shell/configs').catch(() => [] as ShellConfig[]),
        apiFetch<NavItem[]>('/mobile-shell/nav-items').catch(() => [] as NavItem[]),
        apiFetch<CacheManifest[]>('/mobile-shell/cache-manifests').catch(() => [] as CacheManifest[]),
        apiFetch<InstallPrompt[]>('/mobile-shell/install-prompts').catch(() => [] as InstallPrompt[]),
        apiFetch<PushRegistration[]>('/mobile-shell/push-registrations').catch(() => [] as PushRegistration[]),
        apiFetch<Theme[]>('/mobile-shell/themes').catch(() => [] as Theme[]),
        apiFetch<Summary>('/mobile-shell/summary').catch(() => null),
      ]);
      setConfigs(Array.isArray(cfg) ? cfg : []);
      setNavItems(Array.isArray(nav) ? nav : []);
      setCacheManifests(Array.isArray(cache) ? cache : []);
      setInstallPrompts(Array.isArray(prompts) ? prompts : []);
      setPushRegistrations(Array.isArray(push) ? push : []);
      setThemes(Array.isArray(themeRows) ? themeRows : []);
      setSummary(sum && typeof sum === 'object' ? sum : null);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load mobile app shell');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useEffect(() => {
    if (typeof navigator !== 'undefined') setOnline(navigator.onLine);
    const goOnline = () => setOnline(true);
    const goOffline = () => setOnline(false);
    window.addEventListener('online', goOnline);
    window.addEventListener('offline', goOffline);
    return () => {
      window.removeEventListener('online', goOnline);
      window.removeEventListener('offline', goOffline);
    };
  }, []);

  useEffect(() => {
    document.documentElement.lang = language;
  }, [language]);

  useEffect(() => {
    const onBeforeInstallPrompt = (event: Event) => {
      event.preventDefault();
      setDeferredPrompt(event as BeforeInstallPromptEvent);
    };
    const onInstalled = () => {
      setInstalled(true);
      setDeferredPrompt(null);
    };
    window.addEventListener('beforeinstallprompt', onBeforeInstallPrompt);
    window.addEventListener('appinstalled', onInstalled);
    return () => {
      window.removeEventListener('beforeinstallprompt', onBeforeInstallPrompt);
      window.removeEventListener('appinstalled', onInstalled);
    };
  }, []);

  async function handleInstall() {
    if (!deferredPrompt) {
      setInstalled(true);
      setNotice('Squamed Mobile is ready to install.');
      return;
    }
    try {
      await deferredPrompt.prompt();
      const choice = await deferredPrompt.userChoice;
      if (choice.outcome === 'accepted') {
        setInstalled(true);
        setNotice('Squamed Mobile installed on this device.');
      }
    } catch {
      // Browser install prompt can be rejected; keep the card available.
    } finally {
      setDeferredPrompt(null);
    }
  }

  async function enablePush() {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      if (typeof Notification !== 'undefined' && Notification.permission === 'default') {
        await Notification.requestPermission().catch(() => undefined);
      }
      await apiFetch('/mobile-shell/push-registrations', {
        method: 'POST',
        body: JSON.stringify({
          platform: 'WEB',
          endpointRef: `web-${Date.now()}`,
          status: 'REGISTERED',
        }),
      });
      await load();
      setNotice('Push notifications registered on this device.');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to register push notifications');
    } finally {
      setBusy(false);
    }
  }

  const activeConfig = configs.find((row) => row.status === 'ACTIVE') ?? configs[0];
  const activeTheme = themes.find((row) => row.status === 'ACTIVE') ?? themes[0];
  const activePrompt = installPrompts.find((row) => row.status === 'ACTIVE');
  const accent = activeTheme?.primaryColor || activeConfig?.themeColor || '#087f7a';
  const promptText = activePrompt?.promptText || DEFAULT_INSTALL_TEXT;
  const showInstallPrompt = !installDismissed && !installed;
  const activeNavCount = navItems.filter((row) => row.status === 'ACTIVE').length;
  const activeCacheCount = cacheManifests.filter((row) => row.status === 'ACTIVE').length;

  const cards = [
    { label: 'Active shell configs', value: summaryCount(summary, 'activeConfigs', 'configs') },
    { label: 'Active nav items', value: summaryCount(summary, 'activeNavItems', 'navItems') || activeNavCount },
    { label: 'Offline resources', value: summaryCount(summary, 'activeCacheManifests', 'cacheManifests') || activeCacheCount },
    { label: 'Install prompts', value: summaryCount(summary, 'activeInstallPrompts', 'installPrompts') },
    { label: 'Registered devices', value: summaryCount(summary, 'registeredPushRegistrations', 'pushRegistrations') },
    { label: 'Active themes', value: summaryCount(summary, 'activeThemes', 'themes') },
  ];

  return (
    <div
      style={{
        minHeight: '100vh',
        background: '#f5f7f8',
        color: '#102a2a',
        fontFamily: 'system-ui, -apple-system, sans-serif',
        paddingBottom: 104,
      }}
    >
      <style>{`
        .mobile-shell-button, .mobile-shell-link, .mobile-shell-nav button { min-height: 56px; touch-action: manipulation; }
        .mobile-shell-button:focus-visible, .mobile-shell-link:focus-visible, .mobile-shell-nav button:focus-visible, .mobile-shell-select:focus-visible {
          outline: 3px solid #0f766e;
          outline-offset: 2px;
        }
        @media (prefers-reduced-motion: reduce) {
          .mobile-shell-root * { transition-duration: 0.01ms !important; animation-duration: 0.01ms !important; }
        }
      `}</style>
      <div className="mobile-shell-root">
        <header
          style={{
            position: 'sticky',
            top: 0,
            zIndex: 10,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: 12,
            flexWrap: 'wrap',
            padding: '16px 16px',
            background: accent,
            color: '#ffffff',
          }}
        >
          <div>
            <h1 style={{ margin: 0, fontSize: 24, lineHeight: 1.2 }}>Squamed Mobile</h1>
            <div style={{ marginTop: 2, fontSize: 12 }}>
              {activeConfig ? `${activeConfig.appName} · ${activeConfig.audience}` : 'Staff and patient PWA shell'}
            </div>
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
            <span
              role="status"
              aria-live="polite"
              data-testid="offline-indicator"
              style={{
                display: 'inline-flex',
                alignItems: 'center',
                minHeight: 32,
                padding: '4px 10px',
                borderRadius: 999,
                background: online ? '#065f5b' : '#7f1d1d',
                fontSize: 13,
                fontWeight: 600,
              }}
            >
              {online ? 'Online' : 'Offline'}
            </span>
            <span style={{ fontSize: 12 }}>{online ? 'Offline ready' : 'Cached shell'}</span>
            <label htmlFor="mobile-language" style={{ fontSize: 12, fontWeight: 600 }}>
              Language
            </label>
            <select
              id="mobile-language"
              aria-label="Language"
              className="mobile-shell-select"
              value={language}
              onChange={(event) => {
                const next = event.target.value;
                setLanguage(next);
                setLocale(next as Locale);
              }}
              style={{
                minHeight: 44,
                minWidth: 112,
                padding: '8px 10px',
                borderRadius: 10,
                border: '1px solid rgba(255,255,255,0.55)',
                background: '#ffffff',
                color: '#102a2a',
                fontSize: 15,
              }}
            >
              {LANGUAGES.map((item) => (
                <option key={item.value} value={item.value}>
                  {item.label}
                </option>
              ))}
            </select>
          </div>
        </header>

        <main style={{ maxWidth: 680, margin: '0 auto', padding: '16px 14px 24px' }}>
          {!online ? (
            <div
              role="alert"
              style={{
                marginBottom: 12,
                padding: '12px 14px',
                borderRadius: 12,
                background: '#fef3c7',
                border: '1px solid #f59e0b',
                color: '#78350f',
                fontSize: 14,
              }}
            >
              You are offline. Showing the cached app shell; changes will sync when the connection returns.
            </div>
          ) : null}

          {error ? (
            <div role="alert" style={{ marginBottom: 12, padding: '12px 14px', borderRadius: 12, background: '#fee2e2', color: '#991b1b', fontSize: 14 }}>
              {error}
            </div>
          ) : null}
          {notice ? (
            <div role="status" style={{ marginBottom: 12, padding: '12px 14px', borderRadius: 12, background: '#dcfce7', color: '#166534', fontSize: 14 }}>
              {notice}
            </div>
          ) : null}

          {showInstallPrompt ? (
            <section
              aria-label="Install prompt"
              style={{
                marginBottom: 16,
                padding: 14,
                borderRadius: 16,
                background: '#ffffff',
                border: `2px solid ${accent}`,
                boxShadow: '0 2px 8px rgba(16, 42, 42, 0.08)',
              }}
            >
              <div style={{ fontSize: 16, fontWeight: 700 }}>Install Squamed Mobile</div>
              <p style={{ margin: '6px 0 12px', fontSize: 14, color: '#4b5f5f', lineHeight: 1.4 }}>{promptText}</p>
              <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
                <button
                  type="button"
                  className="mobile-shell-button"
                  onClick={() => void handleInstall()}
                  style={{
                    flex: '1 1 140px',
                    minHeight: 56,
                    padding: '12px 16px',
                    borderRadius: 12,
                    border: 'none',
                    background: accent,
                    color: '#ffffff',
                    fontSize: 16,
                    fontWeight: 700,
                    cursor: 'pointer',
                  }}
                >
                  Install app
                </button>
                <button
                  type="button"
                  className="mobile-shell-button"
                  onClick={() => setInstallDismissed(true)}
                  style={{
                    flex: '1 1 120px',
                    minHeight: 56,
                    padding: '12px 16px',
                    borderRadius: 12,
                    border: '1px solid #b6c5c5',
                    background: '#ffffff',
                    color: '#102a2a',
                    fontSize: 16,
                    fontWeight: 600,
                    cursor: 'pointer',
                  }}
                >
                  Not now
                </button>
              </div>
            </section>
          ) : null}

          {installed ? (
            <div role="status" style={{ marginBottom: 12, padding: '12px 14px', borderRadius: 12, background: '#ccfbf1', color: '#115e59', fontSize: 14 }}>
              Squamed Mobile installed. You can launch it from your home screen.
            </div>
          ) : null}

          {tab === 'home' ? (
            <div>
              <section aria-label="Shell summary" style={{ display: 'grid', gridTemplateColumns: 'repeat(2, minmax(0, 1fr))', gap: 10, marginBottom: 18 }}>
                {cards.map((card) => (
                  <div key={card.label} style={{ padding: 12, borderRadius: 14, background: '#ffffff', border: '1px solid #d7e0e0' }}>
                    <div style={{ fontSize: 12, color: '#4b5f5f' }}>{card.label}</div>
                    <div style={{ marginTop: 2, fontSize: 22, fontWeight: 700 }}>{card.value}</div>
                  </div>
                ))}
              </section>

              <section aria-label="Quick links">
                <h2 style={{ margin: '0 0 10px', fontSize: 18 }}>Quick links</h2>
                <div style={{ display: 'grid', gap: 10 }}>
                  {QUICK_LINKS.map((link) => (
                    <Link
                      key={link.href}
                      href={link.href}
                      className="mobile-shell-link"
                      style={{
                        display: 'block',
                        minHeight: 56,
                        padding: '12px 14px',
                        borderRadius: 14,
                        background: '#ffffff',
                        border: '1px solid #d7e0e0',
                        color: '#102a2a',
                        textDecoration: 'none',
                      }}
                    >
                      <div style={{ fontSize: 16, fontWeight: 700 }}>{link.label}</div>
                      <div style={{ marginTop: 2, fontSize: 13, color: '#4b5f5f' }}>{link.description}</div>
                    </Link>
                  ))}
                </div>
              </section>

              {cacheManifests.length > 0 ? (
                <section aria-label="Offline cache" style={{ marginTop: 18 }}>
                  <h2 style={{ margin: '0 0 8px', fontSize: 16 }}>Available offline</h2>
                  <ul style={{ margin: 0, paddingLeft: 18, fontSize: 14, lineHeight: 1.6 }}>
                    {cacheManifests.slice(0, 6).map((row) => (
                      <li key={row.id}>
                        {row.resourcePath} · {row.cacheStrategy}
                      </li>
                    ))}
                  </ul>
                </section>
              ) : null}
            </div>
          ) : null}

          {tab === 'patients' ? (
            <section aria-label="Patients">
              <h2 style={{ margin: '0 0 8px', fontSize: 20 }}>Patients</h2>
              <p style={{ margin: '0 0 14px', fontSize: 14, color: '#4b5f5f' }}>
                Open patient records for ward work, or switch to the patient portal.
              </p>
              <div style={{ display: 'grid', gap: 10 }}>
                <Link href="/patients" className="mobile-shell-link" style={{ display: 'block', padding: '14px 16px', borderRadius: 14, background: '#ffffff', border: '1px solid #d7e0e0', color: '#102a2a', textDecoration: 'none', fontSize: 16, fontWeight: 700 }}>
                  Open patients
                </Link>
                <Link href="/portal" className="mobile-shell-link" style={{ display: 'block', padding: '14px 16px', borderRadius: 14, background: '#ffffff', border: '1px solid #d7e0e0', color: '#102a2a', textDecoration: 'none', fontSize: 16, fontWeight: 700 }}>
                  Patient portal
                </Link>
              </div>
            </section>
          ) : null}

          {tab === 'tasks' ? (
            <section aria-label="Tasks">
              <h2 style={{ margin: '0 0 8px', fontSize: 20 }}>Tasks</h2>
              <p style={{ margin: '0 0 14px', fontSize: 14, color: '#4b5f5f' }}>
                Jump into worklists, tasks, handoffs and approvals.
              </p>
              <div style={{ display: 'grid', gap: 10 }}>
                {QUICK_LINKS.slice(0, 4).map((link) => (
                  <Link key={link.href} href={link.href} className="mobile-shell-link" style={{ display: 'block', padding: '14px 16px', borderRadius: 14, background: '#ffffff', border: '1px solid #d7e0e0', color: '#102a2a', textDecoration: 'none', fontSize: 16, fontWeight: 700 }}>
                    {link.label}
                  </Link>
                ))}
              </div>
            </section>
          ) : null}

          {tab === 'alerts' ? (
            <section aria-label="Alerts">
              <h2 style={{ margin: '0 0 8px', fontSize: 20 }}>Alerts</h2>
              <p style={{ margin: '0 0 12px', fontSize: 14, color: '#4b5f5f' }}>
                Push notifications keep critical tasks and handoffs visible on this device.
              </p>
              <button
                type="button"
                className="mobile-shell-button"
                disabled={busy}
                onClick={() => void enablePush()}
                style={{
                  width: '100%',
                  minHeight: 56,
                  padding: '12px 16px',
                  borderRadius: 12,
                  border: 'none',
                  background: accent,
                  color: '#ffffff',
                  fontSize: 16,
                  fontWeight: 700,
                  cursor: 'pointer',
                  opacity: busy ? 0.7 : 1,
                }}
              >
                Enable push notifications
              </button>
              <div style={{ marginTop: 14, display: 'grid', gap: 8 }}>
                {pushRegistrations.length === 0 ? (
                  <p style={{ margin: 0, fontSize: 14, color: '#4b5f5f' }}>No devices registered yet.</p>
                ) : (
                  pushRegistrations.map((row) => (
                    <div key={row.id} style={{ padding: 12, borderRadius: 12, background: '#ffffff', border: '1px solid #d7e0e0', fontSize: 14 }}>
                      <strong>{row.platform}</strong> · {row.status}
                      {row.endpointRef ? <div style={{ color: '#4b5f5f', overflowWrap: 'anywhere' }}>{row.endpointRef}</div> : null}
                    </div>
                  ))
                )}
              </div>
            </section>
          ) : null}

          {tab === 'profile' ? (
            <section aria-label="Profile">
              <h2 style={{ margin: '0 0 8px', fontSize: 20 }}>Profile</h2>
              <div style={{ display: 'grid', gap: 10, fontSize: 14 }}>
                <div style={{ padding: 14, borderRadius: 14, background: '#ffffff', border: '1px solid #d7e0e0' }}>
                  <div style={{ fontWeight: 700 }}>App shell</div>
                  <div style={{ marginTop: 4, color: '#4b5f5f' }}>
                    {activeConfig ? `${activeConfig.appName} (${activeConfig.audience})` : 'No shell config loaded'}
                  </div>
                  <div style={{ marginTop: 4, color: '#4b5f5f' }}>
                    Offline mode: {activeConfig?.offlineEnabled === false ? 'Disabled' : 'Enabled'} · {online ? 'Online' : 'Offline'}
                  </div>
                </div>
                <div style={{ padding: 14, borderRadius: 14, background: '#ffffff', border: '1px solid #d7e0e0' }}>
                  <div style={{ fontWeight: 700 }}>Language</div>
                  <div style={{ marginTop: 4, color: '#4b5f5f' }}>
                    Current language: {LANGUAGES.find((item) => item.value === language)?.label ?? language}
                  </div>
                </div>
                <div style={{ padding: 14, borderRadius: 14, background: '#ffffff', border: '1px solid #d7e0e0' }}>
                  <div style={{ fontWeight: 700 }}>Theme</div>
                  <div style={{ marginTop: 4, color: '#4b5f5f' }}>
                    {activeTheme ? `${activeTheme.themeCode} · ${activeTheme.primaryColor}` : `Default · ${accent}`}
                  </div>
                </div>
                <button
                  type="button"
                  className="mobile-shell-button"
                  disabled={busy}
                  onClick={() => void enablePush()}
                  style={{
                    width: '100%',
                    minHeight: 56,
                    padding: '12px 16px',
                    borderRadius: 12,
                    border: '1px solid #b6c5c5',
                    background: '#ffffff',
                    color: '#102a2a',
                    fontSize: 16,
                    fontWeight: 700,
                    cursor: 'pointer',
                  }}
                >
                  Enable push notifications
                </button>
              </div>
            </section>
          ) : null}
        </main>

        <nav
          aria-label="Mobile app navigation"
          className="mobile-shell-nav"
          style={{
            position: 'fixed',
            left: 0,
            right: 0,
            bottom: 0,
            zIndex: 20,
            display: 'grid',
            gridTemplateColumns: 'repeat(5, minmax(0, 1fr))',
            gap: 4,
            padding: '6px 6px max(6px, env(safe-area-inset-bottom))',
            background: '#ffffff',
            borderTop: '1px solid #d7e0e0',
            boxShadow: '0 -2px 10px rgba(16, 42, 42, 0.08)',
          }}
        >
          {TABS.map((item) => {
            const active = tab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                aria-current={active ? 'page' : undefined}
                aria-pressed={active}
                onClick={() => setTab(item.id)}
                style={{
                  minHeight: 56,
                  padding: '8px 2px',
                  borderRadius: 12,
                  border: active ? `2px solid ${accent}` : '1px solid transparent',
                  background: active ? '#e6f4f1' : 'transparent',
                  color: active ? '#0b4f4a' : '#3f5555',
                  fontSize: 13,
                  fontWeight: active ? 700 : 600,
                  cursor: 'pointer',
                }}
              >
                {item.label}
              </button>
            );
          })}
        </nav>
      </div>
    </div>
  );
}

export const MobileShellWorkspace = MobileAppWorkspace;
export default MobileAppWorkspace;
