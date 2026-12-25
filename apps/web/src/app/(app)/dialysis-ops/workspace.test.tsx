import { describe, expect, it } from 'vitest';
import { DialysisOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const session = {
  id: 's1',
  patientId: 'p1',
  admissionId: null,
  sessionDate: '2026-12-25',
  shift: 'MORNING',
  preWeightKg: 62.5,
  postWeightKg: 60.1,
  preBpSys: 148,
  preBpDia: 88,
  postBpSys: 132,
  postBpDia: 80,
  ufGoalMl: 2400,
  ufAchievedMl: 2300,
  bloodFlowMlMin: 300,
  dialysateFlowMlMin: 500,
  durationMin: 240,
  accessType: 'AV_FISTULA',
  dialyzerReuseCount: 2,
  status: 'SCHEDULED',
  notes: null,
};

function fixtures(path: string): unknown {
  if (path === '/dialysis-ops/summary') {
    return {
      sessionsToday: 1,
      completedToday: 0,
      activePrescriptions: 1,
      waterQualityFails: 0,
      activeAccesses: 1,
    };
  }
  if (path === '/dialysis-ops/sessions') return [session];
  if (path === '/dialysis-ops/prescriptions') return [];
  if (path === '/dialysis-ops/water-quality') return [];
  if (path === '/dialysis-ops/access') return [];
  if (path === '/dialysis-ops/labs') return [];
  return {};
}

describe('DialysisOpsWorkspace', () => {
  it('renders the summary cards and session row', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DialysisOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Sessions today')).toBe(true);
    expect(textIncludes(mounted.container, 'Completed today')).toBe(true);
    expect(textIncludes(mounted.container, 'Water quality fails')).toBe(true);
    expect(textIncludes(mounted.container, 'Active accesses')).toBe(true);
    expect(textIncludes(mounted.container, 'AV_FISTULA')).toBe(true);
    expect(textIncludes(mounted.container, 'SCHEDULED')).toBe(true);
    mounted.unmount();
  });

  it('creates a session through the API', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/dialysis-ops/sessions' && options?.method === 'POST') {
        return { ...session, id: 's2' };
      }
      return fixtures(path);
    });
    const mounted = mount(<DialysisOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Patient ID', 'p2');
    await typeInto(mounted.container, 'Pre weight kg', '64.2');
    await clickButton(mounted.container, 'Save session');
    await flush();

    const call = fixture.calls.find(
      (entry) => entry.path === '/dialysis-ops/sessions' && entry.options?.method === 'POST',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: 'p2',
      shift: 'MORNING',
      accessType: 'AV_FISTULA',
      preWeightKg: 64.2,
    });
    mounted.unmount();
  });
});
