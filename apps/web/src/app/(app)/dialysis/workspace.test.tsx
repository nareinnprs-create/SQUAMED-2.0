import { describe, expect, it, vi } from 'vitest';
import { DialysisWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

const authState = vi.hoisted(() => ({ permissions: [] as string[] }));
vi.mock('@squamed/auth', () => ({
  useOptionalAuth: () => ({ user: { permissions: authState.permissions } }),
}));

const profile = {
  id: 'dp1',
  patientId: 'p1',
  accessType: 'avf',
  dryWeightKg: 62.5,
  hepatitisStatus: 'negative',
  bloodGroup: 'B+',
  dialysisStartDate: null,
  frequency: '3x/week',
  targetDurationMin: 240,
  nephrologistName: 'Dr Mehta',
  status: 'active',
  notes: null,
};

const session = {
  id: 'ds1',
  patientId: 'p1',
  profileId: 'dp1',
  scheduledStartAt: '2026-12-19T09:00:00Z',
  shift: 'morning',
  machineNo: 'HD-03',
  dialyzerName: 'F6 HPS',
  ufGoalMl: 2500,
  status: 'in_progress',
  startedAt: '2026-12-19T09:05:00Z',
  completedAt: null,
  preWeightKg: 65.0,
  postWeightKg: null,
  notes: null,
};

function fixtures(path: string): unknown {
  if (path === '/dialysis/patients') return [profile];
  if (path === '/dialysis/sessions') return [session];
  if (path.startsWith('/patients/')) return { id: 'p1', firstName: 'Asha', lastName: 'Rao', mrn: 'MQ-0001' };
  if (path.startsWith('/patients?')) return [];
  if (path.endsWith('/vitals')) return [];
  if (path.endsWith('/prescription')) throw new Error('DIALYSIS_PRESCRIPTION_NOT_FOUND');
  if (path.endsWith('/medications') || path.endsWith('/complications') || path.endsWith('/consumables')) return [];
  return {};
}

describe('DialysisWorkspace', () => {
  it('shows the dialysis patient, access type and session with title-cased status', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DialysisWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    expect(textIncludes(mounted.container, 'Avf')).toBe(true);
    expect(textIncludes(mounted.container, 'HD-03')).toBe(true);
    expect(textIncludes(mounted.container, 'In Progress')).toBe(true);
    mounted.unmount();
  });

  it('completes an in-progress session through the API', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DialysisWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Complete');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/dialysis/sessions/ds1/status');
    expect(call?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'completed' });
    mounted.unmount();
  });

  it('hides write actions for a read-only seat', async () => {
    authState.permissions = ['dialysis:read:dialysis'];
    try {
      const fixture = fixtureApi(fixtures);
      const mounted = mount(<DialysisWorkspace apiFetch={fixture.apiFetch} />);
      await flush();
      await flush();

      expect(textIncludes(mounted.container, 'Register dialysis patient')).toBe(false);
      expect(textIncludes(mounted.container, 'Schedule session')).toBe(false);
      expect(textIncludes(mounted.container, 'Complete')).toBe(false);
      expect(textIncludes(mounted.container, 'Vitals')).toBe(true);
      mounted.unmount();
    } finally {
      authState.permissions = [];
    }
  });

  it('shows an in-modal error when recording vitals fails', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/dialysis/sessions/ds1/vitals' && options?.method === 'POST') {
        throw new Error('DIALYSIS_PRE_VITALS_REQUIRED');
      }
      return fixtures(path);
    });
    const mounted = mount(<DialysisWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Vitals');
    await flush();
    await clickButton(document.body, 'Record vitals');
    await flush();

    expect(textIncludes(document.body, 'DIALYSIS_PRE_VITALS_REQUIRED')).toBe(true);
    mounted.unmount();
  });
});
