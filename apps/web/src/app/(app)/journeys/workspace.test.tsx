import { describe, expect, it } from 'vitest';
import { JourneyOpsWorkspace } from './workspace';
import { JourneyProgress } from '@/components/ux/journey-progress';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/journeys/definitions' && method === 'GET') {
    return [
      {
        id: 'def1',
        journeyCode: 'OPD-01',
        name: 'Outpatient visit',
        journeyType: 'OPD',
        status: 'DRAFT',
      },
    ];
  }
  if (path === '/journeys/definitions' && method === 'POST') return { id: 'def2' };
  if (path === '/journeys/definitions/def1/status' && method === 'PATCH') return { id: 'def1', status: 'ACTIVE' };
  if (path === '/journeys/steps') return [];
  if (path === '/journeys/runs') {
    return [
      {
        id: 'run1',
        journeyId: 'def1',
        patientId: '11111111-1111-1111-1111-111111111111',
        encounterId: null,
        currentStepOrder: 1,
        status: 'IN_PROGRESS',
        startedAt: '2026-01-01T10:00:00Z',
        completedAt: null,
      },
    ];
  }
  if (path === '/journeys/runs/run1/status' && method === 'PATCH') return { id: 'run1', status: 'COMPLETED' };
  if (path === '/journeys/run-steps') return [];
  if (path === '/journeys/events') return [];
  if (path === '/journeys/bottlenecks') {
    return [
      {
        id: 'btl1',
        journeyId: 'def1',
        stepCode: 'TRIAGE',
        avgMinutes: 45.5,
        breachCount: 3,
        status: 'OPEN',
        measuredAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/journeys/bottlenecks/btl1/status' && method === 'PATCH') return { id: 'btl1', status: 'REVIEWED' };
  if (path === '/journeys/summary') {
    return {
      activeDefinitions: 2,
      activeSteps: 5,
      runsInProgress: 1,
      completedRuns: 4,
      openBottlenecks: 1,
      pendingRunSteps: 2,
      recordedEvents: 7,
    };
  }
  return {};
}

describe('JourneyOpsWorkspace', () => {
  it('renders summary, definitions and bottlenecks', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<JourneyOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Hospital Journeys & Orchestration')).toBe(true);
    expect(textIncludes(mounted.container, 'Active definitions')).toBe(true);
    expect(textIncludes(mounted.container, 'OPD-01')).toBe(true);
    await clickButton(mounted.container, 'Bottlenecks');
    await flush();
    expect(textIncludes(mounted.container, 'TRIAGE')).toBe(true);
    mounted.unmount();
  });

  it('creates a definition and completes a run', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<JourneyOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Journey code', 'ED-01');
    await typeInto(mounted.container, 'Journey name', 'Emergency visit');
    await clickButton(mounted.container, 'Create definition');
    await flush();

    const createCall = fixture.calls.find((c) => c.path === '/journeys/definitions' && c.options?.method === 'POST');
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      journeyCode: 'ED-01',
      name: 'Emergency visit',
      journeyType: 'OPD',
    });

    await clickButton(mounted.container, 'Runs');
    await flush();
    await clickButton(mounted.container, 'Complete');
    await flush();

    const patchCall = fixture.calls.find((c) => c.path === '/journeys/runs/run1/status' && c.options?.method === 'PATCH');
    expect(patchCall).toBeTruthy();
    expect(JSON.parse(String(patchCall?.options?.body))).toEqual({ status: 'COMPLETED' });
    mounted.unmount();
  });

  it('renders journey progress with SLA badge and next action', async () => {
    const mounted = mount(
      <JourneyProgress
        patient={{ id: '11111111-1111-1111-1111-111111111111', name: 'Asha Rao', context: 'OPD • Visit' }}
        steps={[
          { code: 'REG', name: 'Registration', slaMinutes: 10 },
          { code: 'TRIAGE', name: 'Triage', slaMinutes: 15 },
        ]}
        currentStepOrder={2}
        elapsedMinutes={20}
        nextAction={{ label: 'Open Triage', href: '/triage' }}
      />,
    );
    await flush();
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    expect(textIncludes(mounted.container, 'SLA breached')).toBe(true);
    expect(textIncludes(mounted.container, 'Triage')).toBe(true);
    expect(mounted.container.querySelector('a[href="/triage"]')?.textContent).toBe('Open Triage');
    mounted.unmount();
  });
});
