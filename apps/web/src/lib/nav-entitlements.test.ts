import { describe, expect, it } from 'vitest';
import { landingPath, visibleNavItems } from './nav-entitlements';

const items = [{ id: 'dashboard' }, { id: 'ai' }, { id: 'scribe' }, { id: 'patients' }];

describe('visibleNavItems', () => {
  it('shows everything when the hospital is unmanaged or the entitlement call failed', () => {
    expect(visibleNavItems(items, null).map((i) => i.id)).toEqual(['dashboard', 'ai', 'scribe', 'patients']);
  });

  it('hides the AI and scribe modules on a CORE plan', () => {
    expect(visibleNavItems(items, ['patients', 'billing']).map((i) => i.id)).toEqual(['dashboard', 'patients']);
  });

  it('keeps every item on a FULL plan', () => {
    expect(visibleNavItems(items, ['patients', 'ai', 'scribe']).map((i) => i.id)).toEqual([
      'dashboard',
      'ai',
      'scribe',
      'patients',
    ]);
  });

  it('never hides an item that has no feature mapping', () => {
    expect(visibleNavItems([{ id: 'unknown-module' }], []).map((i) => i.id)).toEqual(['unknown-module']);
  });
});
describe('role-aware navigation', () => {
  const nav = [
    { id: 'dashboard' },
    { id: 'patients' },
    { id: 'billing' },
    { id: 'settings' },
  ];

  it('hides modules the role has no permission for', () => {
    const nurse = ['patient:read:patient'];
    expect(visibleNavItems(nav, null, nurse).map((i) => i.id)).toEqual(['patients', 'settings']);
  });

  it('keeps a module the role can read', () => {
    const admin = ['report:read:report', 'patient:read:patient', 'billing:read:invoice'];
    expect(visibleNavItems(nav, null, admin).map((i) => i.id)).toEqual(['dashboard', 'patients', 'billing', 'settings']);
  });

  it('shows a module when the role holds any of its permissions', () => {
    expect(visibleNavItems([{ id: 'ward' }], null, ['ipd:write:admission']).map((i) => i.id)).toEqual(['ward']);
    expect(visibleNavItems([{ id: 'ward' }], null, ['ipd:read:admission']).map((i) => i.id)).toEqual(['ward']);
    expect(visibleNavItems([{ id: 'ward' }], null, ['patient:read:patient']).map((i) => i.id)).toEqual([]);
  });
  it('fails open when permissions are unknown, like the entitlement call does', () => {
    expect(visibleNavItems(nav, null, []).map((i) => i.id)).toEqual(['dashboard', 'patients', 'billing', 'settings']);
    expect(visibleNavItems(nav, null, null).map((i) => i.id)).toEqual(['dashboard', 'patients', 'billing', 'settings']);
  });

  it('never hides an item with no permission mapping', () => {
    expect(visibleNavItems([{ id: 'settings' }], null, ['nothing']).map((i) => i.id)).toEqual(['settings']);
  });
});

describe('landingPath', () => {
  const nav = [
    { id: 'dashboard', href: '/dashboard' },
    { id: 'tasks', href: '/tasks' },
    { id: 'patients', href: '/patients' },
  ];

  it('lands a role on the first module it can actually read', () => {
    expect(landingPath(nav, ['task:manage:task'])).toBe('/tasks');
  });

  it('lands a patient in the portal, not a refused dashboard', () => {
    expect(landingPath(nav, ['portal:read:self', 'portal:book:self'], ['PATIENT'])).toBe('/portal');
  });

  it('keeps staff who also hold portal permissions in the staff shell', () => {
    expect(landingPath(nav, ['portal:read:self', 'report:read:report'], ['HOSPITAL_ADMIN'])).toBe('/dashboard');
  });

  it('falls back to the dashboard when nothing is readable', () => {
    expect(landingPath(nav, ['unrelated:read:thing'])).toBe('/dashboard');
  });
});