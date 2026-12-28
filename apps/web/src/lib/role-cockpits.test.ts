import { describe, expect, it } from 'vitest';
import { ROLE_MODULES, allowedNavIdsForRoles } from './role-cockpits';

describe('role module catalog', () => {
  it('gives home to every staff role and not to patient or kiosk seats', () => {
    for (const [role, modules] of Object.entries(ROLE_MODULES)) {
      if (modules === '*') continue;
      if (role === 'PATIENT' || role === 'KIOSK') {
        expect(modules).not.toContain('home');
      } else {
        expect(modules, role).toContain('home');
      }
    }
  });

  it('keeps dashboard out of clinical role primary navigation', () => {
    expect(ROLE_MODULES.DOCTOR).not.toContain('dashboard');
    expect(ROLE_MODULES.NURSE).not.toContain('dashboard');
    expect(ROLE_MODULES.READ_ONLY_VIEWER).not.toContain('dashboard');
    expect(ROLE_MODULES.HOSPITAL_ADMIN).toContain('dashboard');
  });

  it('always allows home for staff roles even when a role list was not updated', () => {
    expect(allowedNavIdsForRoles(['NURSE'])?.has('home')).toBe(true);
    expect(allowedNavIdsForRoles(['PHARMACIST'])?.has('home')).toBe(true);
    expect(allowedNavIdsForRoles(['PATIENT', 'NURSE'])?.has('home')).toBe(true);
    expect(allowedNavIdsForRoles(['PATIENT'])?.has('home')).toBe(false);
    expect(allowedNavIdsForRoles(['KIOSK'])?.has('home')).toBe(false);
  });

  it('keeps legacy modules allowed for roles while the primary nav hides them', () => {
    const doctor = allowedNavIdsForRoles(['DOCTOR']);
    expect(doctor?.has('home')).toBe(true);
    expect(doctor?.has('telemedicine')).toBe(true);
    expect(doctor?.has('platform-ops')).toBe(false);
  });

  it('returns null for unknown or empty roles', () => {
    expect(allowedNavIdsForRoles([])).toBeNull();
    expect(allowedNavIdsForRoles(null)).toBeNull();
    expect(allowedNavIdsForRoles(['UNKNOWN_ROLE'])).toBeNull();
    expect(allowedNavIdsForRoles(['SYSTEM_ADMIN'])).toBeNull();
  });
});
