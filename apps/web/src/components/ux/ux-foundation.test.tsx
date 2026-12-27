import { act } from 'react';
import { beforeEach, describe, expect, it } from 'vitest';
import { setLocale } from '@squamed/ui';
import { GroupedNav } from './grouped-nav';
import { RoleHome } from './role-home';
import { LanguageSwitcher } from './language-switcher';
import { usePatientContextCarry } from '@/lib/use-patient-context-carry';
import { useShellStore } from '@/lib/shell-store';
import { clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

beforeEach(() => {
  window.localStorage.clear();
  window.sessionStorage.clear();
  setLocale('en');
  useShellStore.setState({ locale: 'en', hospitalId: null, activePatient: null, activeVisit: null });
});

function CarryHarness() {
  const patient = usePatientContextCarry();
  return <div>{patient ? patient.name : 'none'}</div>;
}

describe('UX foundation components', () => {
  it('renders collapsible grouped navigation with favorites and recents', async () => {
    const mounted = mount(
      <GroupedNav
        groups={[
          {
            groupCode: 'clinical',
            label: 'Clinical',
            items: [
              { moduleId: 'dashboard', label: 'Dashboard', href: '/dashboard' },
              { moduleId: 'ward', label: 'Ward', href: '/ward' },
            ],
          },
        ]}
        favorites={[{ moduleId: 'patients', label: 'Patients', href: '/patients' }]}
        recents={[{ moduleId: 'dashboard', label: 'Dashboard', href: '/dashboard' }]}
        activeHref="/dashboard"
      />,
    );
    expect(textIncludes(mounted.container, 'Favorites')).toBe(true);
    expect(textIncludes(mounted.container, 'Recents')).toBe(true);
    expect(textIncludes(mounted.container, 'Ward')).toBe(true);
    const toggle = mounted.container.querySelector('button[aria-expanded]');
    expect(toggle).toBeTruthy();
    await act(async () => {
      toggle?.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));
    });
    expect(toggle?.getAttribute('aria-expanded')).toBe('false');
    expect(textIncludes(mounted.container, 'Ward')).toBe(false);
    mounted.unmount();
  });

  it('renders task-first role home cards with primary action', async () => {
    const mounted = mount(
      <RoleHome
        title="Front Desk"
        subtitle="Start with check-in"
        primaryAction={{ label: 'Check in patient', href: '/front-office' }}
        widgets={[
          { widgetCode: 'queue', label: 'Today queue', routePath: '/queue' },
          { widgetCode: 'tasks', label: 'My tasks', routePath: null },
        ]}
      />,
    );
    expect(textIncludes(mounted.container, 'Front Desk')).toBe(true);
    expect(textIncludes(mounted.container, 'Check in patient')).toBe(true);
    expect(textIncludes(mounted.container, 'Today queue')).toBe(true);
    expect(textIncludes(mounted.container, 'My tasks')).toBe(true);
    mounted.unmount();
  });

  it('language switcher sets locale and persists preference through apiFetch', async () => {
    const fixture = fixtureApi(() => ({ id: 'pref1' }));
    const mounted = mount(<LanguageSwitcher apiFetch={fixture.apiFetch} userId="11111111-1111-1111-1111-111111111111" />);
    await clickButton(mounted.container, 'हिन्दी');
    await flush();
    expect(useShellStore.getState().locale).toBe('hi');
    const call = fixture.calls.find((c) => c.path === '/ux-ops/preferences' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      userId: '11111111-1111-1111-1111-111111111111',
      localeCode: 'hi',
    });
    mounted.unmount();
  });

  it('carries patient context across route remounts and clears it when dismissed', async () => {
    window.sessionStorage.setItem(
      'squamed.patient-context',
      JSON.stringify({ id: 'p1', name: 'Asha Rao', mrn: 'MRN-1' }),
    );
    const first = mount(<CarryHarness />);
    await flush();
    await flush();
    expect(useShellStore.getState().activePatient?.id).toBe('p1');
    expect(textIncludes(first.container, 'Asha Rao')).toBe(true);
    first.unmount();

    const second = mount(<CarryHarness />);
    await flush();
    await flush();
    expect(textIncludes(second.container, 'Asha Rao')).toBe(true);
    await act(async () => {
      useShellStore.getState().setPatient(null);
    });
    await flush();
    expect(window.sessionStorage.getItem('squamed.patient-context')).toBeNull();
    second.unmount();
  });
});
