import { describe, expect, it } from 'vitest';
import { canAccessPath, landingPath, visibleNavItems } from './nav-entitlements';
import { navItems } from './nav-items';
import { roleDepartment, roleLocations } from './role-cockpits';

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

  it('lands a role on its first allowed module, not a hidden one', () => {
    expect(landingPath(nav, ['task:manage:task', 'report:read:report'], ['NURSE'])).toBe('/tasks');
    expect(landingPath(nav, ['report:read:report'], ['READ_ONLY_VIEWER'])).toBe('/dashboard');
    expect(landingPath(nav, ['report:read:report'], ['UNKNOWN_ROLE'])).toBe('/dashboard');
  });
});

describe('role-scoped navigation', () => {
  const ids = (roles: string[], permissions: string[] | null = null) =>
    visibleNavItems(navItems, null, permissions, roles).map((item) => item.id);

  it('hides admin-only modules from a read-only viewer', () => {
    const viewer = ids(['READ_ONLY_VIEWER']);
    expect(viewer).toContain('dashboard');
    expect(viewer).toContain('patients');
    expect(viewer).toContain('pharmacy');
    expect(viewer).toContain('audit');
    expect(viewer).not.toContain('settings');
    expect(viewer).not.toContain('platform-ops');
    expect(viewer).not.toContain('master-data');
    expect(viewer).not.toContain('developer');
    expect(viewer).not.toContain('marketplace');
    expect(viewer).not.toContain('hr');
  });

  it('gives a pharmacist pharmacy modules but not HR or settings', () => {
    const pharmacist = ids(['PHARMACIST']);
    expect(pharmacist).toContain('pharmacy');
    expect(pharmacist).toContain('procurement');
    expect(pharmacist).toContain('patients');
    expect(pharmacist).not.toContain('hr');
    expect(pharmacist).not.toContain('settings');
    expect(pharmacist).not.toContain('platform-ops');
    expect(pharmacist).not.toContain('surgery');
  });

  it('gives a doctor clinical modules but not platform ops', () => {
    const doctor = ids(['DOCTOR']);
    expect(doctor).toContain('consult');
    expect(doctor).toContain('orders');
    expect(doctor).toContain('patients');
    expect(doctor).toContain('ward');
    expect(doctor).toContain('telemedicine');
    expect(doctor).not.toContain('platform-ops');
    expect(doctor).not.toContain('settings');
    expect(doctor).not.toContain('master-data');
    expect(doctor).not.toContain('hr');
  });

  it('gives admins the admin modules within their scope', () => {
    expect(ids(['SYSTEM_ADMIN'])).toEqual(navItems.map((item) => item.id));
    const hospitalAdmin = ids(['HOSPITAL_ADMIN']);
    expect(hospitalAdmin).toContain('settings');
    expect(hospitalAdmin).toContain('master-data');
    expect(hospitalAdmin).toContain('hospital-config');
    expect(hospitalAdmin).toContain('hr');
    expect(hospitalAdmin).toContain('audit');
    expect(hospitalAdmin).not.toContain('platform-ops');
    expect(hospitalAdmin).not.toContain('developer');
    expect(hospitalAdmin).not.toContain('marketplace');
  });

  it('falls back to permissions for unknown roles', () => {
    const permissions = ['report:read:report'];
    expect(ids(['SOME_NEW_ROLE'], permissions)).toEqual(ids([], permissions));
    expect(ids(['SOME_NEW_ROLE'], permissions)).toEqual(['dashboard', 'command-centre', 'settings']);
  });

  it('lets TPA and front desk see only their desks', () => {
    const tpa = ids(['TPA_INSURANCE_DESK']);
    expect(tpa).toEqual(['worklists', 'handoffs', 'revenue-integrity', 'rcm-workbench', 'patients', 'insurance', 'billing', 'communication']);
    const reception = ids(['RECEPTIONIST']);
    expect(reception).toContain('appointments');
    expect(reception).toContain('queue');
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