import { beforeEach, describe, expect, it, vi } from 'vitest';
import { clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';
import { DEPARTMENT_HOME, departmentHomeForRoles } from '@/lib/department-home';
import { navItems } from '@/lib/nav-items';
import { ROLE_MODULES, roleDepartment } from '@/lib/role-cockpits';
import { HomeWorkspace } from './workspace';

const session = vi.hoisted(() => ({
  roles: ['DOCTOR'] as string[],
  permissions: [] as string[],
}));

vi.mock('@squamed/auth', () => ({
  useOptionalAuth: () => ({ user: { roles: session.roles, permissions: session.permissions } }),
}));

function summaryFixture() {
  return {
    generatedAt: '2026-12-27T08:00:00Z',
    worklists: [
      {
        kind: 'laboratory',
        label: 'Laboratory worklist',
        count: 4,
        href: '/worklists?tab=laboratory',
        permission: 'laboratory:read:lab',
      },
      {
        kind: 'radiology',
        label: 'Radiology worklist',
        count: 0,
        href: '/worklists?tab=radiology',
        permission: 'radiology:read:worklist',
      },
      {
        kind: 'front-desk',
        label: 'Front desk today',
        count: 7,
        href: '/worklists?tab=front-desk',
        permission: 'reception:read:visit',
      },
      {
        kind: 'ward-nurse',
        label: 'Ward nurse handover',
        count: 2,
        href: '/worklists?tab=ward-nurse',
        permission: 'nursing:read:nursing',
      },
    ],
  };
}

function linkTexts(container: HTMLElement): string[] {
  return Array.from(container.querySelectorAll('a')).map((link) => link.textContent?.trim() ?? '');
}

beforeEach(() => {
  session.roles = ['DOCTOR'];
  session.permissions = [];
});

describe('department home config', () => {
  it('maps every department and role to 4-8 canonical priority actions', () => {
    const canonicalHrefs = new Set(navItems.filter((item) => item.primary).map((item) => item.href));
    for (const [department, config] of Object.entries(DEPARTMENT_HOME)) {
      expect(config.title, department).toBeTruthy();
      expect(config.greeting, department).toBeTruthy();
      expect(config.actions.length, department).toBeGreaterThanOrEqual(4);
      expect(config.actions.length, department).toBeLessThanOrEqual(8);
      expect(Array.isArray(config.worklistKinds), department).toBe(true);
      for (const action of config.actions) {
        expect(canonicalHrefs.has(action.href), `${department}:${action.href}`).toBe(true);
        expect(action.moduleId, department).toBeTruthy();
      }
    }
    for (const role of Object.keys(ROLE_MODULES)) {
      expect(DEPARTMENT_HOME[roleDepartment([role])], role).toBeTruthy();
      expect(departmentHomeForRoles([role]).actions.length, role).toBeGreaterThanOrEqual(4);
    }
  });
});

describe('HomeWorkspace', () => {
  it('renders the doctor home with clinical actions, Doctor OPD card and priority queue counts', async () => {
    const api = fixtureApi(() => summaryFixture());
    const mounted = mount(<HomeWorkspace apiFetch={api.apiFetch} />);
    await flush();
    await flush();

    const summaryCall = api.calls.find((call) => call.path === '/worklists/summary');
    expect(summaryCall).toBeTruthy();
    expect(summaryCall?.options?.method).toBe('GET');

    expect(textIncludes(mounted.container, 'Doctor Home')).toBe(true);
    expect(textIncludes(mounted.container, 'Doctor OPD')).toBe(true);
    expect(mounted.container.querySelector('a[href="/consult"]')).not.toBeNull();
    expect(textIncludes(mounted.container, 'Consultation')).toBe(true);
    expect(textIncludes(mounted.container, "Today's patients")).toBe(true);
    expect(textIncludes(mounted.container, 'Orders')).toBe(true);
    expect(textIncludes(mounted.container, 'Laboratory')).toBe(true);
    expect(textIncludes(mounted.container, 'Radiology')).toBe(true);
    expect(textIncludes(mounted.container, 'Ward')).toBe(true);
    expect(textIncludes(mounted.container, 'Emergency')).toBe(true);
    expect(textIncludes(mounted.container, 'Pharmacy')).toBe(true);

    expect(textIncludes(mounted.container, 'Laboratory worklist')).toBe(true);
    expect(textIncludes(mounted.container, 'Radiology worklist')).toBe(true);
    expect(textIncludes(mounted.container, '4')).toBe(true);
    expect(textIncludes(mounted.container, 'pending')).toBe(true);
    expect(textIncludes(mounted.container, 'clear')).toBe(true);
    expect(textIncludes(mounted.container, 'Front desk today')).toBe(false);
    mounted.unmount();
  });

  it('renders nurse station actions and ward worklist counts', async () => {
    session.roles = ['NURSE'];
    const api = fixtureApi(() => summaryFixture());
    const mounted = mount(<HomeWorkspace apiFetch={api.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Nursing Station')).toBe(true);
    expect(textIncludes(mounted.container, 'Doctor OPD')).toBe(false);
    const links = linkTexts(mounted.container);
    expect(links).toContain('Ward');
    expect(links).toContain('Nursing');
    expect(links).toContain('Worklists');
    expect(links).not.toContain('Consultation');
    expect(textIncludes(mounted.container, 'Ward nurse handover')).toBe(true);
    expect(textIncludes(mounted.container, '2')).toBe(true);
    mounted.unmount();
  });

  it('maps front office, billing, pharmacy, lab, radiology, surgery and admin seats to their own homes', async () => {
    const cases: Array<[string, string, string[]]> = [
      ['RECEPTIONIST', 'Front Office', ['Reception', 'Patients', 'Appointments']],
      ['BILLING_STAFF', 'Billing & Revenue', ['Billing', 'Insurance']],
      ['PHARMACIST', 'Pharmacy', ['Pharmacy']],
      ['LAB_TECHNICIAN', 'Laboratory', ['Laboratory']],
      ['RADIOLOGIST', 'Radiology', ['Radiology']],
      ['SURGEON', 'Surgery & OT', ['Surgery']],
      ['SYSTEM_ADMIN', 'Admin Operations', ['Dashboard', 'Settings', 'Role Cockpits']],
    ];
    for (const [role, title, expectedLinks] of cases) {
      session.roles = [role];
      const api = fixtureApi(() => summaryFixture());
      const mounted = mount(<HomeWorkspace apiFetch={api.apiFetch} />);
      await flush();
      await flush();
      expect(textIncludes(mounted.container, title), role).toBe(true);
      const links = linkTexts(mounted.container);
      for (const label of expectedLinks) expect(links, role).toContain(label);
      mounted.unmount();
    }
  });

  it('shows a loading skeleton while queues are loading', () => {
    const api = fixtureApi(() => new Promise(() => {}));
    const mounted = mount(<HomeWorkspace apiFetch={api.apiFetch} />);
    expect(textIncludes(mounted.container, 'Doctor Home')).toBe(true);
    expect(mounted.container.querySelector('[aria-label="Loading queues"]')).not.toBeNull();
    mounted.unmount();
  });

  it('shows an empty state when no priority queues are waiting', async () => {
    const api = fixtureApi(() => ({ generatedAt: '2026-12-27T08:00:00Z', worklists: [] }));
    const mounted = mount(<HomeWorkspace apiFetch={api.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'No priority queues yet')).toBe(true);
    mounted.unmount();
  });

  it('shows an error state and retries the summary request', async () => {
    let fail = true;
    const api = fixtureApi(() => {
      if (fail) throw new Error('Summary unavailable');
      return summaryFixture();
    });
    const mounted = mount(<HomeWorkspace apiFetch={api.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Could not load today’s queues')).toBe(true);
    expect(textIncludes(mounted.container, 'Summary unavailable')).toBe(true);

    fail = false;
    await clickButton(mounted.container, 'Try again');
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Laboratory worklist')).toBe(true);
    expect(api.calls.filter((call) => call.path === '/worklists/summary').length).toBe(2);
    mounted.unmount();
  });
});
