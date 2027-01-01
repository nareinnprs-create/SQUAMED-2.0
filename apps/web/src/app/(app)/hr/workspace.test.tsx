import { describe, expect, it } from 'vitest';
import { HrWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path.startsWith('/hr/employees')) {
    return [
      {
        id: 'e1',
        code: 'E-001',
        name: 'Asha Rao',
        department: 'Nursing',
        designation: 'Staff Nurse',
        licenseNumber: 'RN-100',
        licenseExpiry: '2027-01-01',
      },
    ];
  }
  if (path === '/hr/rosters') {
    return [
      {
        id: 'r1',
        weekStart: '2026-12-14',
        status: 'DRAFT',
        shifts: [{ id: 's1', employeeId: 'e1', shiftDate: '2026-12-15', shiftCode: 'EARLY', role: 'NURSE' }],
      },
    ];
  }
  if (path.startsWith('/hr/shifts')) {
    return [{ id: 's1', employeeId: 'e1', employeeName: 'Asha Rao', department: 'Nursing', shiftDate: '2026-12-15', shiftCode: 'EARLY', role: 'NURSE', rosterStatus: 'DRAFT' }];
  }
  if (path.startsWith('/hr/attendance')) return [];
  if (path === '/hr/leave') {
    return [{ id: 'l1', employeeId: 'e1', leaveType: 'CASUAL', fromDate: '2026-12-20', toDate: '2026-12-21', status: 'PENDING' }];
  }
  if (path.startsWith('/hr/leave/balances')) return [];
  if (path === '/hr/credentials') {
    return [{ id: 'c1', employeeId: 'e1', credentialType: 'MEDICAL_REGISTRATION', identifier: 'RN-100', expiresOn: '2027-01-01', status: 'ACTIVE' }];
  }
  if (path.startsWith('/hr/credentials/alerts')) {
    return [
      {
        id: 'c1',
        employeeId: 'e1',
        employeeName: 'Asha Rao',
        department: 'Nursing',
        credentialType: 'MEDICAL_REGISTRATION',
        identifier: 'RN-100',
        expiresOn: '2026-12-25',
        status: 'ACTIVE',
        daysToExpiry: 6,
      },
    ];
  }
  return [];
}

describe('HrWorkspace', () => {
  it('shows staff, roster week and assigned shift', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<HrWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    expect(textIncludes(mounted.container, 'Week 2026-12-14')).toBe(true);
    expect(textIncludes(mounted.container, 'Early')).toBe(true);
    expect(textIncludes(mounted.container, 'EARLY')).toBe(false);
    mounted.unmount();
  });

  it('shows a loading skeleton, retries after errors and humanizes roster statuses', async () => {
    let fail = true;
    const api = fixtureApi((path) => {
      if (path.startsWith('/hr/employees') && fail) throw new Error('HR_DOWN');
      return fixtures(path);
    });
    const mounted = mount(<HrWorkspace apiFetch={api.apiFetch} />);
    expect(mounted.container.querySelector('[aria-busy="true"]')).toBeTruthy();
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'HR_DOWN')).toBe(true);
    fail = false;
    await clickButton(mounted.container, 'Retry');
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    expect(textIncludes(mounted.container, 'Draft')).toBe(true);
    expect(textIncludes(mounted.container, 'DRAFT')).toBe(false);
    mounted.unmount();
  });
});
