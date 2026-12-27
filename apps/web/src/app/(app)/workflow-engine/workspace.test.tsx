import { describe, expect, it } from 'vitest';
import { WorkflowEngineWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/workflow-engine/machines' && method === 'GET') {
    return [
      {
        id: 'm1',
        machineCode: 'OPD_VISIT',
        name: 'OPD Visit Flow',
        entityType: 'ENCOUNTER',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/workflow-engine/machines' && method === 'POST') return { id: 'm2' };
  if (path === '/workflow-engine/machines/m1/status' && method === 'PATCH') return { id: 'm1', status: 'INACTIVE' };
  if (path === '/workflow-engine/states') return [];
  if (path === '/workflow-engine/transitions') return [];
  if (path === '/workflow-engine/transition-logs' && method === 'GET') {
    return [
      {
        id: 'l1',
        machineCode: 'OPD_VISIT',
        entityRef: 'ENC-1001',
        fromState: 'REGISTERED',
        toState: 'TRIAGED',
        actorId: null,
        status: 'SUCCESS',
        occurredAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/workflow-engine/transition-logs' && method === 'POST') return { id: 'l2' };
  if (path === '/workflow-engine/sla-timers' && method === 'GET') {
    return [
      {
        id: 't1',
        machineCode: 'OPD_VISIT',
        entityRef: 'ENC-1001',
        dueAt: '2026-01-01T11:00:00Z',
        status: 'RUNNING',
        breachedAt: null,
      },
    ];
  }
  if (path === '/workflow-engine/sla-timers/t1/status' && method === 'PATCH') return { id: 't1', status: 'BREACHED' };
  if (path === '/workflow-engine/escalations') {
    return [
      {
        id: 'e1',
        timerId: 't1',
        escalateToRole: 'NURSE',
        status: 'PENDING',
        escalatedAt: null,
      },
    ];
  }
  if (path === '/workflow-engine/summary') {
    return {
      machines: 1,
      activeMachines: 1,
      states: 2,
      transitions: 1,
      transitionLogs: 1,
      rejectedTransitions: 0,
      runningTimers: 1,
      breachedTimers: 0,
      pendingEscalations: 1,
    };
  }
  return {};
}

describe('WorkflowEngineWorkspace', () => {
  it('renders summary, machines and transition logs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<WorkflowEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active machines')).toBe(true);
    expect(textIncludes(mounted.container, 'Running timers')).toBe(true);
    expect(textIncludes(mounted.container, 'OPD_VISIT')).toBe(true);
    await clickButton(mounted.container, 'Transition logs');
    await flush();
    expect(textIncludes(mounted.container, 'ENC-1001')).toBe(true);
    expect(textIncludes(mounted.container, 'SUCCESS')).toBe(true);
    await clickButton(mounted.container, 'Escalations');
    await flush();
    expect(textIncludes(mounted.container, 'NURSE')).toBe(true);
    mounted.unmount();
  });

  it('creates a state machine', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<WorkflowEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Machine code', 'IPD_ADMISSION');
    await typeInto(mounted.container, 'Machine name', 'IPD Admission Flow');
    await typeInto(mounted.container, 'Entity type', 'ADMISSION');
    await clickButton(mounted.container, 'Create machine');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/workflow-engine/machines' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      machineCode: 'IPD_ADMISSION',
      name: 'IPD Admission Flow',
      entityType: 'ADMISSION',
    });
    mounted.unmount();
  });

  it('deactivates a state machine and marks a timer breached', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<WorkflowEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Deactivate');
    await flush();
    const machineCall = fixture.calls.find((c) => c.path === '/workflow-engine/machines/m1/status');
    expect(machineCall?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(machineCall?.options?.body))).toEqual({ status: 'INACTIVE' });

    await clickButton(mounted.container, 'SLA timers');
    await flush();
    await clickButton(mounted.container, 'Mark breached');
    await flush();
    const timerCall = fixture.calls.find((c) => c.path === '/workflow-engine/sla-timers/t1/status');
    expect(timerCall?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(timerCall?.options?.body))).toEqual({ status: 'BREACHED' });
    mounted.unmount();
  });
});
