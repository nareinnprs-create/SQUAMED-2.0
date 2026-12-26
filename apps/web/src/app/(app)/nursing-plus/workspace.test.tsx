import { describe, expect, it } from 'vitest';
import { NursingPlusWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/nursing-plus/census' && method === 'GET') {
    return [
      {
        id: 'c1',
        ward: 'ICU',
        shift: 'MORNING',
        censusDate: '2026-01-01',
        totalBeds: 20,
        occupiedBeds: 15,
        admissions: 2,
        discharges: 1,
        transfers: 0,
        status: 'DRAFT',
        submittedBy: null,
        submittedAt: null,
      },
    ];
  }
  if (path === '/nursing-plus/census' && method === 'POST') return { id: 'c2' };
  if (path === '/nursing-plus/tasks' && method === 'GET') {
    return [
      {
        id: 't1',
        patientId: '11111111-1111-1111-1111-111111111111',
        ward: 'ICU',
        taskType: 'VITALS',
        title: 'Hourly vitals check',
        dueAt: null,
        priority: 'HIGH',
        status: 'OPEN',
        assignedTo: null,
        completedAt: null,
      },
    ];
  }
  if (path === '/nursing-plus/tasks' && method === 'POST') return { id: 't2' };
  if (path === '/nursing-plus/assignments') return [];
  if (path === '/nursing-plus/acuity') return [];
  if (path === '/nursing-plus/handovers') return [];
  if (path === '/nursing-plus/bed-turnover') return [];
  if (path === '/nursing-plus/quality-checks') return [];
  if (path === '/nursing-plus/summary') {
    return {
      submittedCensus: 1,
      openTasks: 2,
      escalatedTasks: 1,
      activeAssignments: 3,
      highAcuityPatients: 1,
      pendingHandovers: 2,
      pendingBedTurnover: 1,
      qualityActions: 1,
    };
  }
  return {};
}

describe('NursingPlusWorkspace', () => {
  it('renders summary, shift census and tasks', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<NursingPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Submitted census')).toBe(true);
    expect(textIncludes(mounted.container, 'Open tasks')).toBe(true);
    expect(textIncludes(mounted.container, 'ICU')).toBe(true);
    await clickButton(mounted.container, 'Tasks');
    await flush();
    expect(textIncludes(mounted.container, 'Hourly vitals check')).toBe(true);
    mounted.unmount();
  });

  it('creates a nursing task', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<NursingPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Tasks');
    await flush();
    await typeInto(mounted.container, 'Task title', 'Administer IV antibiotics');
    await clickButton(mounted.container, 'Create task');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/nursing-plus/tasks' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      title: 'Administer IV antibiotics',
      taskType: 'VITALS',
      priority: 'MEDIUM',
    });
    mounted.unmount();
  });

  it('creates a shift census and submits it', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<NursingPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Census ward', 'General Ward');
    await typeInto(mounted.container, 'Census date', '2026-01-02');
    await typeInto(mounted.container, 'Total beds', '30');
    await typeInto(mounted.container, 'Occupied beds', '24');
    await clickButton(mounted.container, 'Create census');
    await flush();

    const create = fixture.calls.find((c) => c.path === '/nursing-plus/census' && c.options?.method === 'POST');
    expect(create).toBeTruthy();
    expect(JSON.parse(String(create?.options?.body))).toMatchObject({
      ward: 'General Ward',
      shift: 'MORNING',
      censusDate: '2026-01-02',
      totalBeds: 30,
      occupiedBeds: 24,
    });

    await clickButton(mounted.container, 'Submit');
    await flush();
    const patch = fixture.calls.find((c) => c.path === '/nursing-plus/census/c1/status' && c.options?.method === 'PATCH');
    expect(patch).toBeTruthy();
    expect(JSON.parse(String(patch?.options?.body))).toMatchObject({ status: 'SUBMITTED' });
    mounted.unmount();
  });
});
