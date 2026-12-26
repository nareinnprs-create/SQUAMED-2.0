import { describe, expect, it } from 'vitest';
import { WorkforcePlusWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/workforce-plus/shift-swaps' && method === 'GET') {
    return [
      {
        id: 'sw1',
        requesterName: 'Asha Rao',
        shiftDate: '2026-12-28',
        shiftCode: 'NIGHT',
        targetStaffName: 'Vikram Shah',
        status: 'REQUESTED',
      },
    ];
  }
  if (path === '/workforce-plus/shift-swaps' && method === 'POST') return { id: 'sw2' };
  if (path === '/workforce-plus/leave') {
    return [
      {
        id: 'lv1',
        staffName: 'Meera Nair',
        leaveType: 'SICK',
        fromDate: '2026-12-29',
        toDate: '2026-12-30',
        status: 'REQUESTED',
      },
    ];
  }
  if (path === '/workforce-plus/overtime') return [];
  if (path === '/workforce-plus/fatigue') {
    return [
      {
        id: 'ft1',
        staffName: 'Rohan Das',
        period: '2026-W52',
        consecutiveNights: 4,
        hoursLast7d: 58,
        score: 82,
        status: 'HIGH',
        recordedAt: '2026-12-26T08:00:00Z',
      },
    ];
  }
  if (path === '/workforce-plus/credential-alerts') return [];
  if (path === '/workforce-plus/training-matrix') return [];
  if (path === '/workforce-plus/training-compliance') return [];
  if (path === '/workforce-plus/roster-forecast') {
    return [
      {
        id: 'rf1',
        ward: 'ICU',
        shiftDate: '2026-12-28',
        shiftCode: 'NIGHT',
        requiredStaff: 6,
        availableStaff: 4,
        status: 'SHORTAGE',
      },
    ];
  }
  if (path === '/workforce-plus/summary') {
    return {
      pendingShiftSwaps: 1,
      pendingLeaveRequests: 1,
      pendingOvertime: 0,
      highFatigueScores: 1,
      openCredentialAlerts: 0,
      activeTrainingMatrix: 0,
      dueTrainingCompliance: 0,
      rosterShortages: 1,
    };
  }
  return {};
}

describe('WorkforcePlusWorkspace', () => {
  it('renders summary, shift swaps and other tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<WorkforcePlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Workforce Plus')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending shift swaps')).toBe(true);
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);

    await clickButton(mounted.container, 'Leave');
    await flush();
    expect(textIncludes(mounted.container, 'Meera Nair')).toBe(true);

    await clickButton(mounted.container, 'Fatigue');
    await flush();
    expect(textIncludes(mounted.container, 'Rohan Das')).toBe(true);

    await clickButton(mounted.container, 'Roster forecast');
    await flush();
    expect(textIncludes(mounted.container, 'SHORTAGE')).toBe(true);
    mounted.unmount();
  });

  it('creates a shift swap request', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<WorkforcePlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Swap requester', 'Neha Iyer');
    await typeInto(mounted.container, 'Shift date', '2026-12-31');
    await typeInto(mounted.container, 'Shift code', 'DAY');
    await typeInto(mounted.container, 'Target staff', 'Karan Mehta');
    await clickButton(mounted.container, 'Create shift swap');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/workforce-plus/shift-swaps' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      requesterName: 'Neha Iyer',
      shiftDate: '2026-12-31',
      shiftCode: 'DAY',
      targetStaffName: 'Karan Mehta',
    });
    mounted.unmount();
  });

  it('approves a leave request via status patch', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<WorkforcePlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Leave');
    await flush();
    await clickButton(mounted.container, 'Approve');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/workforce-plus/leave/lv1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'APPROVED' });
    mounted.unmount();
  });
});
