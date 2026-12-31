'use client';

import { useRouter, usePathname } from 'next/navigation';
import { Suspense, useEffect, useState } from 'react';
import { AppShell, ToastProvider, useI18n } from '@squamed/ui';
import { PageSkeleton } from '@/components/ux/page-skeleton';
import { useAuth } from '@squamed/auth';
import { HospitalSelector } from '@/components/shell/hospital-selector';
import { UniversalSearch } from '@/components/shell/universal-search';
import { UserMenu } from '@/components/shell/user-menu';
import { PatientContextBar } from '@/components/shell/patient-context-bar';
import { NotificationBell } from '@/components/shell/notification-bell';
import { LiveBadge } from '@/components/shell/live-badge';
import { RequireModule } from '@/components/require-module';
import { AlertToaster } from '@/components/shell/alert-toaster';
import { ShellHotkeys } from '@/components/shell/shell-hotkeys';
import { ShellPreferences } from '@/components/shell/shell-preferences';
import { GroupedNavPanel } from '@/components/shell/grouped-nav-panel';
import { SkipLink } from '@/components/ux/skip-link';
import { CommandBar } from '@/components/ai/command-bar';
import { useApi } from '@/lib/use-api';
import { usePatientContextCarry } from '@/lib/use-patient-context-carry';
import { visibleNavItems } from '@/lib/nav-entitlements';
import { navItems } from '@/lib/nav-items';


export default function AppLayout({ children }: { children: React.ReactNode }) {
  const { t } = useI18n();
  const router = useRouter();
  const pathname = usePathname() ?? '';
  const { isAuthenticated, isLoading, refreshSession, user } = useAuth();
  const { apiFetch, isReady } = useApi();
  // Keep the active patient across route remounts (also hydrates the shell bar on load).
  usePatientContextCarry();
  // 01.10: null = unmanaged or not yet known, which shows every module.
  const [features, setFeatures] = useState<string[] | null>(null);

  // packages/ui AppShell renders the <main> landmark without an id; name it for SkipLink.
  useEffect(() => {
    const main = document.querySelector<HTMLElement>('.sq-app-shell main');
    if (main && !main.id) main.id = 'main-content';
  }, []);

  useEffect(() => {
    if (!isReady) return;
    let cancelled = false;
    void apiFetch<{ managed: boolean; features: string[] }>('/entitlements')
      .then((entitlement) => {
        if (!cancelled) setFeatures(entitlement.managed ? entitlement.features : null);
      })
      // Fail open: an entitlement outage must not empty the menu.
      .catch(() => {
        if (!cancelled) setFeatures(null);
      });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, isReady]);

  useEffect(() => {
    if (!isLoading && !isAuthenticated) {
      router.replace('/login');
    }
  }, [isLoading, isAuthenticated, router]);

  // A patient holds no staff seat; the staff shell would only refuse every module. Staff roles may
  // also hold portal permissions (to link accounts), so they keep the shell.
  useEffect(() => {
    if (user?.roles?.includes('PATIENT')) {
      router.replace('/portal');
    }
  }, [user, router]);

  useEffect(() => {
    const interval = setInterval(() => {
      void refreshSession();
    }, 5 * 60 * 1000);
    return () => clearInterval(interval);
  }, [refreshSession]);

  if (isLoading || !isAuthenticated) {
    return (
      <div style={{ display: 'flex', minHeight: '100vh', alignItems: 'center', justifyContent: 'center' }}>
        {t('shell.loading')}
      </div>
    );
  }

  const activeNavId = pathname.split('/')[1] || 'dashboard';
  const navWithSpaNav = visibleNavItems(navItems, features, user?.permissions ?? null, user?.roles ?? null).map((item) => ({
    ...item,
    label: t(item.label),
    onClick: () => router.push(item.href ?? `/${item.id}`),
  }));

  // Kiosk / waiting-room display / wallboard are full-screen surfaces: same auth guard and
  // providers, no staff chrome.
  const isStandalone = ['/kiosk', '/display', '/wallboard'].some(
    (prefix) => pathname === prefix || pathname.startsWith(`${prefix}/`),
  );
  if (isStandalone) {
    return (
      <ToastProvider>
        <div className="sq-standalone-surface">{children}</div>
      </ToastProvider>
    );
  }

  return (
    <ToastProvider>
      <SkipLink />
      <AppShell
        navItems={navWithSpaNav}
        activeNavId={activeNavId}
        topbar={{
          title: t('shell.workspace'),
          leftSlot: <HospitalSelector />,
          centerSlot: <UniversalSearch />,
          rightSlot: (
            <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
              <LiveBadge />
              <NotificationBell />
              <ShellPreferences apiFetch={apiFetch} userId={user?.userId ?? null} />
              <UserMenu />
            </div>
          ),
        }}
      >
        <AlertToaster />
        <PatientContextBar />
        <GroupedNavPanel items={navWithSpaNav} activeHref={pathname} />
        <Suspense fallback={<PageSkeleton />}>
          <RequireModule>{children}</RequireModule>
        </Suspense>
        <CommandBar />
        <ShellHotkeys />
      </AppShell>
    </ToastProvider>
  );
}
