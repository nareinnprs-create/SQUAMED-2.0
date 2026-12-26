import { act } from 'react';
import { describe, expect, it } from 'vitest';
import { StaffExperienceWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/staff-experience/role-cockpits' && method === 'GET') {
    return [
      {
        id: 'c1',
        roleCode: 'NURSE',
        name: 'Nurse cockpit',
        landingPath: '/wards',
        widgets: null,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/staff-experience/role-cockpits' && method === 'POST') return { id: 'c2' };
  if (path === '/staff-experience/role-cockpits/c1/status' && method === 'PATCH') return { id: 'c1' };
  if (path === '/staff-experience/support-tickets' && method === 'GET') {
    return [
      {
        id: 't1',
        ticketNo: 'SUP-001',
        subject: 'Login issue',
        priority: 'HIGH',
        slaHours: 4,
        dueAt: '2026-01-01T14:00:00Z',
        status: 'OPEN',
      },
    ];
  }
  if (path === '/staff-experience/support-tickets' && method === 'POST') return { id: 't2' };
  if (path === '/staff-experience/summary') {
    return {
      activeCockpits: 1,
      activeCourses: 2,
      completedAssignments: 3,
      certifiedSuperUsers: 1,
      openTickets: 1,
      breachedTickets: 0,
      activeSavedViews: 4,
      publishedHelpArticles: 2,
      activeGuidedTours: 1,
      activeNotificationPrefs: 5,
      publishedReleaseNotes: 1,
      pendingShiftHandovers: 1,
    };
  }
  return [];
}

describe('StaffExperienceWorkspace', () => {
  it('renders summary, role cockpits and support tickets', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<StaffExperienceWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Staff Experience Plus')).toBe(true);
    expect(textIncludes(mounted.container, 'Active cockpits')).toBe(true);
    expect(textIncludes(mounted.container, 'Open tickets')).toBe(true);
    expect(textIncludes(mounted.container, 'Nurse cockpit')).toBe(true);

    await clickButton(mounted.container, 'Support tickets');
    await flush();
    expect(textIncludes(mounted.container, 'SUP-001')).toBe(true);
    mounted.unmount();
  });

  it('creates a role cockpit and updates its status', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<StaffExperienceWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Role code', 'DOCTOR');
    await typeInto(mounted.container, 'Cockpit name', 'Doctor cockpit');
    await clickButton(mounted.container, 'Create role cockpit');
    await flush();

    const createCall = fixture.calls.find(
      (c) => c.path === '/staff-experience/role-cockpits' && c.options?.method === 'POST',
    );
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      roleCode: 'DOCTOR',
      name: 'Doctor cockpit',
    });

    const select = mounted.container.querySelector('select[aria-label="Status for c1"]') as HTMLSelectElement;
    await act(async () => {
      const setter = Object.getOwnPropertyDescriptor(HTMLSelectElement.prototype, 'value')?.set;
      setter?.call(select, 'INACTIVE');
      select.dispatchEvent(new Event('change', { bubbles: true }));
    });
    await clickButton(mounted.container, 'Update status');
    await flush();

    const patchCall = fixture.calls.find(
      (c) => c.path === '/staff-experience/role-cockpits/c1/status' && c.options?.method === 'PATCH',
    );
    expect(patchCall).toBeTruthy();
    expect(JSON.parse(String(patchCall?.options?.body))).toMatchObject({ status: 'INACTIVE' });
    mounted.unmount();
  });
});
