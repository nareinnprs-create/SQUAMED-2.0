import { describe, expect, it } from 'vitest';
import { UxOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/ux-ops/nav-groups' && method === 'GET') {
    return [
      {
        id: 'grp1',
        groupCode: 'clinical',
        label: 'Clinical',
        position: 10,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/ux-ops/nav-groups' && method === 'POST') return { id: 'grp2' };
  if (path === '/ux-ops/nav-items' && method === 'GET') {
    return [
      {
        id: 'itm1',
        groupId: 'grp1',
        moduleId: 'dashboard',
        label: 'Dashboard',
        href: '/dashboard',
        position: 1,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/ux-ops/role-homes') return [];
  if (path === '/ux-ops/widgets') return [];
  if (path === '/ux-ops/preferences') return [];
  if (path === '/ux-ops/recents') return [];
  if (path === '/ux-ops/favorites' && method === 'GET') {
    return [
      {
        id: 'fav1',
        userId: null,
        moduleId: 'dashboard',
        href: '/dashboard',
        position: 1,
        status: 'ACTIVE',
      },
    ];
  }
  if (path.startsWith('/ux-ops/favorites/') && method === 'PATCH') return { id: 'fav1' };
  if (path === '/ux-ops/summary') {
    return {
      activeNavGroups: 8,
      activeNavItems: 12,
      activeRoleHomes: 3,
      activeWidgets: 5,
      activePreferences: 2,
      recentModules: 4,
      activeFavorites: 1,
    };
  }
  return {};
}

describe('UxOpsWorkspace', () => {
  it('renders summary, navigation groups and favorites', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<UxOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'UX Foundation & Navigation')).toBe(true);
    expect(textIncludes(mounted.container, 'Active nav groups')).toBe(true);
    expect(textIncludes(mounted.container, 'Clinical')).toBe(true);
    await clickButton(mounted.container, 'Favorites');
    await flush();
    expect(textIncludes(mounted.container, 'dashboard')).toBe(true);
    mounted.unmount();
  });

  it('creates a navigation group', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<UxOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Group code', 'radiology');
    await typeInto(mounted.container, 'Group label', 'Radiology');
    await typeInto(mounted.container, 'Group position', '90');
    await clickButton(mounted.container, 'Create nav group');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/ux-ops/nav-groups' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      groupCode: 'radiology',
      label: 'Radiology',
      position: 90,
    });
    mounted.unmount();
  });

  it('deactivates a favorite through the status endpoint', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<UxOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Favorites');
    await flush();
    await clickButton(mounted.container, 'Deactivate');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/ux-ops/favorites/fav1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'INACTIVE' });
    mounted.unmount();
  });
});
