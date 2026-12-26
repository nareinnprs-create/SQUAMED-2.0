import { describe, expect, it } from 'vitest';
import { HrPlusWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/hr-plus/roster' && method === 'GET') {
    return [
      {
        id: 'r1',
        staffId: null,
        staffName: 'Dr Asha Rao',
        department: 'ICU',
        roleCode: 'DOCTOR',
        shiftDate: '2026-12-26',
        shiftCode: 'NIGHT',
        status: 'PLANNED',
      },
    ];
  }
  if (path === '/hr-plus/roster' && method === 'POST') return { id: 'r2' };
  if (path === '/hr-plus/duty-hours') {
    return [
      {
        id: 'd1',
        staffId: null,
        staffName: 'Nurse Priya',
        workDate: '2026-12-25',
        hoursWorked: 14,
        overtimeHours: 2,
        nightShift: true,
        status: 'FLAGGED',
      },
    ];
  }
  if (path === '/hr-plus/credentialing') return [];
  if (path === '/hr-plus/training') return [];
  if (path === '/hr-plus/employee-health') return [];
  if (path === '/hr-plus/biometric') return [];
  if (path === '/hr-plus/payroll-runs' && method === 'GET') {
    return [
      {
        id: 'p1',
        periodMonth: '2026-11',
        totalGrossInr: 2500000,
        totalPfInr: 180000,
        totalEsiInr: 21000,
        totalPtInr: 20000,
        totalTdsInr: 150000,
        status: 'DRAFT',
        approvedBy: null,
        approvedAt: null,
      },
    ];
  }
  if (path === '/hr-plus/payroll-runs' && method === 'POST') return { id: 'p2' };
  if (path.startsWith('/hr-plus/payroll-runs/') && method === 'PATCH') return { id: 'p1', status: 'APPROVED' };
  if (path === '/hr-plus/summary') {
    return {
      publishedShifts: 4,
      plannedShifts: 6,
      flaggedDutyHours: 1,
      pendingCredentialing: 2,
      verifiedCredentials: 3,
      enrolledTrainings: 1,
      completedTrainings: 5,
      openHealthRecords: 2,
      clearedHealthRecords: 1,
      presentAttendance: 10,
      draftPayrollRuns: 1,
      approvedPayrollRuns: 0,
    };
  }
  return {};
}

describe('HrPlusWorkspace', () => {
  it('renders summary, roster and flagged duty hours', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<HrPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Published shifts')).toBe(true);
    expect(textIncludes(mounted.container, 'Flagged duty hours')).toBe(true);
    expect(textIncludes(mounted.container, 'Dr Asha Rao')).toBe(true);
    await clickButton(mounted.container, 'Duty hours');
    await flush();
    expect(textIncludes(mounted.container, 'Nurse Priya')).toBe(true);
    expect(textIncludes(mounted.container, 'FLAGGED')).toBe(true);
    mounted.unmount();
  });

  it('creates a roster shift', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<HrPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Roster staff name', 'Nurse Meera');
    await typeInto(mounted.container, 'Roster department', 'Emergency');
    await typeInto(mounted.container, 'Roster shift date', '2026-12-27');
    await clickButton(mounted.container, 'Create roster shift');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/hr-plus/roster' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      staffName: 'Nurse Meera',
      department: 'Emergency',
      shiftDate: '2026-12-27',
      shiftCode: 'MORNING',
    });
    mounted.unmount();
  });

  it('approves a payroll run with an approver id', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<HrPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Payroll runs');
    await flush();
    expect(textIncludes(mounted.container, '2026-11')).toBe(true);
    await typeInto(mounted.container, 'Payroll approver ID', '22222222-2222-2222-2222-222222222222');
    await clickButton(mounted.container, 'Approve payroll');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/hr-plus/payroll-runs/p1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      status: 'APPROVED',
      approvedBy: '22222222-2222-2222-2222-222222222222',
    });
    mounted.unmount();
  });
});
