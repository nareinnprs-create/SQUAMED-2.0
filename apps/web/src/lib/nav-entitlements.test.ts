import { describe, expect, it } from 'vitest';
import {
  canAccessPath,
  landingPath,
  permissionForPath,
  retiredRedirectFor,
  visibleNavItems,
} from './nav-entitlements';
import { navItems } from './nav-items';
import { allowedNavIdsForRoles, roleDepartment, roleLocations } from './role-cockpits';

const items = [{ id: 'dashboard' }, { id: 'ai' }, { id: 'scribe' }, { id: 'patients' }];
const primaryIds = navItems.filter((item) => item.primary).map((item) => item.id);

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

  it('hides legacy and non-primary items from the sidebar', () => {
    expect(
      visibleNavItems(
        [
          { id: 'home', primary: true },
          { id: 'legacy', hidden: true },
          { id: 'secondary', primary: false },
        ],
        null,
      ).map((i) => i.id),
    ).toEqual(['home']);
  });

  it('exposes a small canonical primary navigation set', () => {
    expect(primaryIds.length).toBeLessThanOrEqual(20);
    expect(primaryIds).toEqual([
      'home',
      'dashboard',
      'worklists',
      'reception',
      'patients',
      'appointments',
      'consult',
      'orders',
      'emergency',
      'ward',
      'nursing',
      'surgery',
      'laboratory',
      'radiology',
      'pharmacy',
      'billing',
      'insurance',
      'settings',
      'role-cockpits',
    ]);
    expect(navItems.every((item) => item.hidden || item.primary)).toBe(true);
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

  it('lands a role on the first module it can actually read when no role is known', () => {
    expect(landingPath(nav, ['task:manage:task'])).toBe('/tasks');
  });

  it('lands a patient in the portal, not a refused dashboard', () => {
    expect(landingPath(nav, ['portal:read:self', 'portal:book:self'], ['PATIENT'])).toBe('/portal');
  });

  it('lands a kiosk on the kiosk surface', () => {
    expect(landingPath(nav, [], ['KIOSK'])).toBe('/kiosk');
  });

  it('lands staff roles on the role-aware home', () => {
    expect(landingPath(nav, ['portal:read:self', 'report:read:report'], ['HOSPITAL_ADMIN'])).toBe('/home');
    expect(landingPath(nav, ['task:manage:task', 'report:read:report'], ['NURSE'])).toBe('/home');
    expect(landingPath(nav, ['report:read:report'], ['READ_ONLY_VIEWER'])).toBe('/home');
    expect(landingPath(nav, ['report:read:report'], ['UNKNOWN_ROLE'])).toBe('/home');
  });

  it('falls back to the dashboard when nothing is readable', () => {
    expect(landingPath(nav, ['unrelated:read:thing'])).toBe('/dashboard');
  });
});

describe('role-scoped navigation', () => {
  const ids = (roles: string[], permissions: string[] | null = null) =>
    visibleNavItems(navItems, null, permissions, roles).map((item) => item.id);

  it('shows only primary modules for a read-only viewer', () => {
    const viewer = ids(['READ_ONLY_VIEWER']);
    expect(viewer).toContain('home');
    expect(viewer).toContain('patients');
    expect(viewer).toContain('pharmacy');
    expect(viewer).not.toContain('dashboard');
    expect(viewer).not.toContain('settings');
    expect(viewer).not.toContain('audit');
    expect(viewer).not.toContain('platform-ops');
    expect(viewer).not.toContain('master-data');
    expect(viewer).not.toContain('developer');
    expect(viewer).not.toContain('marketplace');
    expect(viewer).not.toContain('hr');
  });

  it('gives a pharmacist pharmacy modules but not HR or settings', () => {
    const pharmacist = ids(['PHARMACIST']);
    expect(pharmacist).toEqual(['home', 'worklists', 'patients', 'pharmacy', 'billing']);
    expect(pharmacist).not.toContain('hr');
    expect(pharmacist).not.toContain('settings');
    expect(pharmacist).not.toContain('platform-ops');
    expect(pharmacist).not.toContain('surgery');
  });

  it('gives a doctor clinical primary modules but not platform ops', () => {
    const doctor = ids(['DOCTOR']);
    expect(doctor).toContain('home');
    expect(doctor).toContain('consult');
    expect(doctor).toContain('orders');
    expect(doctor).toContain('patients');
    expect(doctor).toContain('ward');
    expect(doctor).toContain('laboratory');
    expect(doctor).toContain('radiology');
    expect(doctor).toContain('pharmacy');
    expect(doctor).not.toContain('dashboard');
    expect(doctor).not.toContain('settings');
    expect(doctor).not.toContain('platform-ops');
    expect(doctor).not.toContain('master-data');
    expect(doctor).not.toContain('hr');
    expect(doctor).not.toContain('telemedicine');
  });

  it('gives nurses their primary station modules', () => {
    const nurse = ids(['NURSE']);
    expect(nurse).toContain('home');
    expect(nurse).toContain('worklists');
    expect(nurse).toContain('ward');
    expect(nurse).toContain('nursing');
    expect(nurse).not.toContain('dashboard');
    expect(nurse).not.toContain('settings');
    expect(nurse).not.toContain('billing');
  });

  it('gives admins the primary admin modules within their scope', () => {
    expect(ids(['SYSTEM_ADMIN'])).toEqual(primaryIds);
    const hospitalAdmin = ids(['HOSPITAL_ADMIN']);
    expect(hospitalAdmin).toEqual(primaryIds);
    const allowed = allowedNavIdsForRoles(['HOSPITAL_ADMIN']);
    expect(allowed?.has('settings')).toBe(true);
    expect(allowed?.has('master-data')).toBe(true);
    expect(allowed?.has('hospital-config')).toBe(true);
    expect(allowed?.has('hr')).toBe(true);
    expect(allowed?.has('audit')).toBe(true);
    expect(allowed?.has('platform-ops')).toBe(false);
    expect(allowed?.has('developer')).toBe(false);
    expect(allowed?.has('marketplace')).toBe(false);
  });

  it('falls back to permissions for unknown roles', () => {
    const permissions = ['report:read:report'];
    expect(ids(['SOME_NEW_ROLE'], permissions)).toEqual(ids([], permissions));
    expect(ids(['SOME_NEW_ROLE'], permissions)).toEqual(['home', 'dashboard', 'settings']);
  });

  it('lets TPA and front desk see only their primary desks', () => {
    const tpa = ids(['TPA_INSURANCE_DESK']);
    expect(tpa).toEqual(['home', 'worklists', 'patients', 'billing', 'insurance']);
    const reception = ids(['RECEPTIONIST']);
    expect(reception).toContain('home');
    expect(reception).toContain('appointments');
    expect(reception).toContain('reception');
    expect(reception).not.toContain('settings');
    expect(reception).not.toContain('laboratory');
  });
});

describe('canAccessPath', () => {
  it('refuses a module outside the role allowlist even when no permission is mapped', () => {
    expect(canAccessPath('/settings', [], ['READ_ONLY_VIEWER'])).toBe(false);
    expect(canAccessPath('/settings', [], ['SYSTEM_ADMIN'])).toBe(true);
    expect(canAccessPath('/hr', ['hr:read:hr'], ['PHARMACIST'])).toBe(false);
  });

  it('still checks permissions for allowed modules', () => {
    expect(canAccessPath('/pharmacy', ['pharmacy:read:stock'], ['PHARMACIST'])).toBe(true);
    expect(canAccessPath('/pharmacy', ['patient:read:patient'], ['PHARMACIST'])).toBe(false);
    expect(canAccessPath('/platform-ops', [], ['UNKNOWN_ROLE'])).toBe(true);
  });

  it('keeps public paths open for every role', () => {
    expect(canAccessPath('/portal/records', [], ['READ_ONLY_VIEWER'])).toBe(true);
  });

  it('always allows home for staff roles but not patients or kiosks', () => {
    expect(canAccessPath('/home', [], ['NURSE'])).toBe(true);
    expect(canAccessPath('/home', [], ['HOSPITAL_ADMIN'])).toBe(true);
    expect(canAccessPath('/home', [], ['PATIENT'])).toBe(false);
    expect(canAccessPath('/home', [], ['KIOSK'])).toBe(false);
  });

  it('never blocks retired flow routes so their server redirect can run', () => {
    expect(retiredRedirectFor('/frontdesk')).toBe('/reception');
    expect(retiredRedirectFor('/opd-flow/visits')).toBe('/consult/visits');
    expect(retiredRedirectFor('/bed-board')).toBe('/ward');
    expect(permissionForPath('/frontdesk')).toBeNull();
    expect(permissionForPath('/opd-flow/visits')).toBeNull();
    expect(canAccessPath('/bed-board', [], ['RECEPTIONIST'])).toBe(true);
    expect(canAccessPath('/admissions', [], ['RECEPTIONIST'])).toBe(true);
  });
});

describe('role cockpit metadata', () => {
  it('maps roles to departments and satellite locations', () => {
    expect(roleDepartment(['PHARMACIST'])).toBe('PHARMACY');
    expect(roleDepartment(['NURSE'])).toBe('NURSING');
    expect(roleDepartment(['UNKNOWN_ROLE'])).toBe('GENERAL');
    expect(roleLocations(['PHARMACIST'])).toContain('MAIN');
    expect(roleLocations(['PHARMACIST'])).toContain('EMERGENCY');
    expect(roleLocations(['SURGEON'])).toEqual(['OT']);
    expect(roleLocations(['AMBULANCE_EMT'])).toEqual(['EMERGENCY']);
  });
});
