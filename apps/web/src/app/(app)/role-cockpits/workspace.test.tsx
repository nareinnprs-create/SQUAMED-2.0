import { describe, expect, it } from 'vitest';
import { RoleCockpitsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/role-cockpits/definitions' && method === 'GET') {
    return [
      {
        id: 'def1',
        roleCode: 'DOCTOR',
        name: 'Doctor Cockpit',
        subtitle: 'Today rounds',
        primaryActionLabel: 'Open OPD queue',
        primaryActionRoute: '/opd',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/role-cockpits/definitions' && method === 'POST') return { id: 'def2' };
  if (path === '/role-cockpits/tasks' && method === 'GET') {
    return [
      {
        id: 't1',
        cockpitId: 'def1',
        taskCode: 'ROUNDS',
        label: 'Morning rounds',
        routePath: '/opd',
        icon: null,
        position: 1,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/role-cockpits/queues' && method === 'GET') {
    return [
      {
        id: 'q1',
        cockpitId: 'def1',
        queueCode: 'OPD',
        label: 'OPD Queue',
        sourceUrl: '/api/v1/opd',
        filterJson: null,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/role-cockpits/metrics' && method === 'GET') {
    return [
      {
        id: 'm1',
        cockpitId: 'def1',
        metricCode: 'WAITING',
        label: 'Patients waiting',
        sourceUrl: '/api/v1/opd/count',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/role-cockpits/preferences' && method === 'GET') return [];
  if (path === '/role-cockpits/shortcuts' && method === 'GET') {
    return [
      {
        id: 's1',
        roleCode: 'DOCTOR',
        shortcutCode: 'PRESCRIBE',
        label: 'Write prescription',
        routePath: '/prescriptions/new',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/role-cockpits/shortcuts' && method === 'POST') return { id: 's2' };
  if (path === '/role-cockpits/summary') {
    return {
      activeDefinitions: 1,
      activeTasks: 1,
      activeQueues: 1,
      activeMetrics: 1,
      activePreferences: 0,
      activeShortcuts: 1,
    };
  }
  return {};
}

describe('RoleCockpitsWorkspace', () => {
  it('renders summary, cockpit home and shortcuts', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RoleCockpitsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Role Cockpit Engine')).toBe(true);
    expect(textIncludes(mounted.container, 'Active definitions')).toBe(true);
    expect(textIncludes(mounted.container, 'Doctor Cockpit')).toBe(true);
    expect(textIncludes(mounted.container, 'Open OPD queue')).toBe(true);
    expect(textIncludes(mounted.container, 'Morning rounds')).toBe(true);
    await clickButton(mounted.container, 'Shortcuts');
    await flush();
    expect(textIncludes(mounted.container, 'Write prescription')).toBe(true);
    mounted.unmount();
  });

  it('creates a cockpit definition and a shortcut', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RoleCockpitsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Role code', 'NURSE');
    await typeInto(mounted.container, 'Cockpit name', 'Nurse Cockpit');
    await clickButton(mounted.container, 'Create definition');
    await flush();

    const defCall = fixture.calls.find((c) => c.path === '/role-cockpits/definitions' && c.options?.method === 'POST');
    expect(defCall).toBeTruthy();
    expect(JSON.parse(String(defCall?.options?.body))).toMatchObject({
      roleCode: 'NURSE',
      name: 'Nurse Cockpit',
    });

    await clickButton(mounted.container, 'Shortcuts');
    await flush();
    await typeInto(mounted.container, 'Shortcut role code', 'DOCTOR');
    await typeInto(mounted.container, 'Shortcut code', 'LABS');
    await typeInto(mounted.container, 'Shortcut label', 'Review labs');
    await typeInto(mounted.container, 'Shortcut route', '/labs');
    await clickButton(mounted.container, 'Create shortcut');
    await flush();

    const scCall = fixture.calls.find((c) => c.path === '/role-cockpits/shortcuts' && c.options?.method === 'POST');
    expect(scCall).toBeTruthy();
    expect(JSON.parse(String(scCall?.options?.body))).toMatchObject({
      roleCode: 'DOCTOR',
      shortcutCode: 'LABS',
      label: 'Review labs',
      routePath: '/labs',
    });
    mounted.unmount();
  });

  it('shows a loading skeleton, retries after errors and humanizes statuses', async () => {
    let fail = true;
    const api = fixtureApi((path, options) => {
      if (path === '/role-cockpits/definitions' && (options?.method ?? 'GET') === 'GET' && fail) {
        throw new Error('COCKPIT_DOWN');
      }
      return fixtures(path, options);
    });
    const mounted = mount(<RoleCockpitsWorkspace apiFetch={api.apiFetch} />);
    expect(mounted.container.querySelector('[aria-busy="true"]')).toBeTruthy();
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'COCKPIT_DOWN')).toBe(true);
    fail = false;
    await clickButton(mounted.container, 'Retry');
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Doctor Cockpit')).toBe(true);
    const definitionsTable = Array.from(mounted.container.querySelectorAll('table')).find((table) =>
      table.textContent?.includes('Doctor Cockpit'),
    );
    expect(definitionsTable?.textContent).toContain('Active');
    expect(definitionsTable?.textContent).not.toContain('ACTIVE');
    mounted.unmount();
  });
});
