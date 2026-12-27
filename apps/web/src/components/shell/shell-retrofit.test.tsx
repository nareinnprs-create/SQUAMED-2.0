import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { setLocale } from '@squamed/ui';
import { useShellStore } from '@/lib/shell-store';
import { SkipLink } from '@/components/ux/skip-link';
import { ShellHotkeys } from './shell-hotkeys';
import { ShellPreferences } from './shell-preferences';
import { GroupedNavPanel } from './grouped-nav-panel';
import { PatientContextBar } from './patient-context-bar';
import AppLayout from '@/app/(app)/layout';

const nav = vi.hoisted(() => ({
  push: vi.fn<(href: string) => void>(),
  replace: vi.fn<(href: string) => void>(),
  pathname: '/dashboard',
}));

vi.mock('next/navigation', () => ({
  useRouter: () => ({ push: nav.push, replace: nav.replace }),
  usePathname: () => nav.pathname,
  useParams: () => ({}),
}));

const auth = vi.hoisted(() => ({
  user: {
    userId: '11111111-1111-1111-1111-111111111111',
    email: 'admin@squamed.local',
    displayName: 'Scan Operator',
    roles: [],
    permissions: [],
    themePreference: 'system',
  },
  isAuthenticated: true,
  isLoading: false,
  refreshSession: vi.fn<() => Promise<boolean>>(() => Promise.resolve(true)),
  logout: vi.fn<() => Promise<void>>(),
}));

vi.mock('@squamed/auth', () => ({
  useAuth: () => auth,
  usePermission: () => true,
}));

const api = vi.hoisted(() => ({
  apiFetch: vi.fn<(path: string, options?: RequestInit) => Promise<unknown>>((path) =>
    Promise.resolve(path === '/entitlements' ? { managed: false, features: [] } : {}),
  ),
}));

vi.mock('@/lib/use-api', () => ({
  useApi: () => ({ apiFetch: api.apiFetch, apiFetchRaw: vi.fn(), isReady: true }),
}));

vi.mock('@/components/shell/hospital-selector', () => ({ HospitalSelector: () => <span>hospital</span> }));
vi.mock('@/components/shell/universal-search', () => ({ UniversalSearch: () => null }));
vi.mock('@/components/shell/notification-bell', () => ({ NotificationBell: () => null }));
vi.mock('@/components/shell/live-badge', () => ({ LiveBadge: () => null }));
vi.mock('@/components/shell/user-menu', () => ({ UserMenu: () => null }));
vi.mock('@/components/shell/alert-toaster', () => ({ AlertToaster: () => null }));
vi.mock('@/components/ai/command-bar', () => ({ CommandBar: () => null }));
vi.mock('@/components/require-module', () => ({ RequireModule: ({ children }: { children: React.ReactNode }) => <>{children}</> }));

const PATIENT = {
  id: 'p1',
  name: 'Asha Rao',
  mrn: 'MRN-1',
  dateOfBirth: '1990-01-01',
  gender: 'female',
  age: 36,
};

beforeEach(() => {
  window.localStorage.clear();
  window.sessionStorage.clear();
  useShellStore.setState({ locale: 'en', hospitalId: null, activePatient: null, activeVisit: null });
  setLocale('en');
  nav.push = vi.fn<(href: string) => void>();
  nav.replace = vi.fn<(href: string) => void>();
  nav.pathname = '/dashboard';
  api.apiFetch = vi.fn<(path: string, options?: RequestInit) => Promise<unknown>>((path) =>
    Promise.resolve(path === '/entitlements' ? { managed: false, features: [] } : {}),
  );
});

afterEach(() => {
  cleanup();
  setLocale('en');
  useShellStore.setState({ locale: 'en', activePatient: null, activeVisit: null });
});

describe('shell retrofit', () => {
  it('renders SkipLink pointing at the main-content landmark', () => {
    render(<SkipLink />);
    const link = screen.getByRole('link', { name: 'Skip to main content' });
    expect(link).toHaveAttribute('href', '#main-content');
  });

  it('renders the grouped navigation panel with permission-filtered links', async () => {
    const user = userEvent.setup();
    render(
      <GroupedNavPanel
        items={[
          { id: 'dashboard', label: 'Dashboard', href: '/dashboard' },
          { id: 'patients', label: 'Patients', href: '/patients' },
          { id: 'no-href', label: 'No href' },
        ]}
        activeHref="/dashboard"
      />,
    );
    expect(screen.queryByRole('link', { name: 'Patients' })).toBeNull();
    await user.click(screen.getByRole('button', { name: 'All modules' }));
    expect(screen.getByRole('link', { name: 'Patients' })).toHaveAttribute('href', '/patients');
    expect(screen.queryByText('No href')).toBeNull();
  });

  it('persists accessibility and language preferences best-effort through apiFetch', async () => {
    const user = userEvent.setup();
    const apiFetch = vi.fn<(path: string, options?: RequestInit) => Promise<unknown>>(() =>
      Promise.resolve({ id: 'pref-1' }),
    ) as unknown as <T>(path: string, options?: RequestInit) => Promise<T>;
    render(<ShellPreferences apiFetch={apiFetch} userId={auth.user.userId} />);

    await user.click(screen.getByRole('button', { name: 'Preferences' }));
    expect(screen.getByRole('region', { name: 'Accessibility preferences' })).toBeTruthy();
    expect(screen.getByRole('group', { name: 'Language' })).toBeTruthy();

    await user.click(screen.getByRole('button', { name: 'हिन्दी' }));
    await waitFor(() =>
      expect(apiFetch).toHaveBeenCalledWith(
        '/ux-ops/preferences',
        expect.objectContaining({ method: 'POST' }),
      ),
    );
    expect(useShellStore.getState().locale).toBe('hi');

    await user.click(screen.getByRole('button', { name: 'High contrast' }));
    await waitFor(() =>
      expect(apiFetch).toHaveBeenCalledWith(
        '/a11y-ops/preferences',
        expect.objectContaining({ method: 'POST' }),
      ),
    );
    await waitFor(() => {
      const stored = JSON.parse(window.localStorage.getItem('squamed.a11y.preferences') ?? '{}');
      expect(stored.highContrast).toBe(true);
    });
  });

  it('toggles the hotkey help overlay and ignores shortcuts while typing', async () => {
    render(
      <>
        <input aria-label="Search" />
        <ShellHotkeys />
      </>,
    );

    fireEvent.keyDown(window, { key: '?' });
    expect(screen.getByRole('dialog', { name: 'Keyboard shortcuts' })).toBeTruthy();
    fireEvent.keyDown(window, { key: 'Escape' });
    expect(screen.queryByRole('dialog', { name: 'Keyboard shortcuts' })).toBeNull();

    const input = screen.getByRole('textbox', { name: 'Search' });
    fireEvent.keyDown(input, { key: '?' });
    expect(screen.queryByRole('dialog', { name: 'Keyboard shortcuts' })).toBeNull();
    fireEvent.keyDown(input, { key: 'g' });
    fireEvent.keyDown(input, { key: 'd' });
    expect(nav.push).not.toHaveBeenCalled();

    const jumps: Array<[string, string]> = [
      ['d', '/dashboard'],
      ['p', '/patients'],
      ['w', '/worklists'],
      ['a', '/approvals'],
    ];
    for (const [key, route] of jumps) {
      fireEvent.keyDown(window, { key: 'g' });
      fireEvent.keyDown(window, { key });
      expect(nav.push).toHaveBeenLastCalledWith(route);
    }
    expect(nav.push).toHaveBeenCalledTimes(4);
  });

  it('hydrates the patient context bar from session storage and persists changes', async () => {
    window.sessionStorage.setItem('squamed.patient-context', JSON.stringify(PATIENT));
    render(<PatientContextBar />);
    expect(await screen.findByText(/Asha Rao/)).toBeTruthy();
    expect(useShellStore.getState().activePatient?.id).toBe('p1');

    act(() => {
      useShellStore.getState().setPatient({ ...PATIENT, name: 'Asha Rao Updated' });
    });
    await waitFor(() => {
      expect(JSON.parse(window.sessionStorage.getItem('squamed.patient-context') ?? '{}').name).toBe(
        'Asha Rao Updated',
      );
    });
  });

  it('retrofits the app layout with skip link, main landmark, preferences, grouped nav, hotkeys and patient carry', async () => {
    window.sessionStorage.setItem('squamed.patient-context', JSON.stringify(PATIENT));
    const user = userEvent.setup();
    render(
      <AppLayout>
        <div>Page body</div>
      </AppLayout>,
    );

    expect(await screen.findByText('Page body')).toBeTruthy();
    expect(screen.getByRole('link', { name: 'Skip to main content' })).toHaveAttribute('href', '#main-content');
    await waitFor(() => expect(document.querySelector('main#main-content')).not.toBeNull());
    expect(await screen.findByText(/Asha Rao/)).toBeTruthy();

    await user.click(screen.getByRole('button', { name: 'Preferences' }));
    expect(screen.getByRole('region', { name: 'Accessibility preferences' })).toBeTruthy();
    expect(screen.getByRole('group', { name: 'Language' })).toBeTruthy();

    await user.click(screen.getByRole('button', { name: 'All modules' }));
    expect(document.querySelector('#shell-all-modules a[href="/patients"]')).not.toBeNull();

    fireEvent.keyDown(window, { key: '?' });
    expect(screen.getByRole('dialog', { name: 'Keyboard shortcuts' })).toBeTruthy();
    fireEvent.keyDown(window, { key: 'Escape' });

    fireEvent.keyDown(window, { key: 'g' });
    fireEvent.keyDown(window, { key: 'p' });
    expect(nav.push).toHaveBeenCalledWith('/patients');
  });
});
