import { describe, expect, it } from 'vitest';
import { OpsRunnerWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/ops-runner/targets' && method === 'GET') {
    return [
      {
        id: 't1',
        targetCode: 'BKUP-PG',
        name: 'Postgres backup',
        targetType: 'BACKUP',
        endpointUrl: 'https://ops.example/backup',
        authRef: 'vault:backup',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/ops-runner/targets' && method === 'POST') return { id: 't2' };
  if (path === '/ops-runner/targets/t1/status') return { id: 't1', status: 'INACTIVE' };
  if (path === '/ops-runner/jobs' && method === 'GET') {
    return [
      {
        id: 'j1',
        jobCode: 'DR-DRILL',
        jobName: 'Quarterly DR drill',
        targetId: 't1',
        jobType: 'DR',
        payloadJson: null,
        status: 'QUEUED',
        requestedAt: '2026-01-01T10:00:00Z',
        startedAt: null,
        completedAt: null,
      },
    ];
  }
  if (path === '/ops-runner/jobs' && method === 'POST') return { id: 'j2' };
  if (path === '/ops-runner/jobs/j1/status') return { id: 'j1', status: 'RUNNING' };
  if (path === '/ops-runner/steps') return [];
  if (path === '/ops-runner/callbacks') return [];
  if (path === '/ops-runner/schedules') return [];
  if (path === '/ops-runner/evidence') return [];
  if (path === '/ops-runner/summary') {
    return {
      activeTargets: 2,
      queuedJobs: 1,
      runningJobs: 0,
      completedJobs: 3,
      failedJobs: 0,
      pendingSteps: 2,
      activeSchedules: 1,
      attachedEvidence: 4,
    };
  }
  return {};
}

describe('OpsRunnerWorkspace', () => {
  it('renders summary, targets and jobs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OpsRunnerWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Operations Runner')).toBe(true);
    expect(textIncludes(mounted.container, 'Active targets')).toBe(true);
    expect(textIncludes(mounted.container, 'BKUP-PG')).toBe(true);
    await clickButton(mounted.container, 'Jobs');
    await flush();
    expect(textIncludes(mounted.container, 'DR-DRILL')).toBe(true);
    mounted.unmount();
  });

  it('creates a target', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OpsRunnerWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Target code', 'SIEM-01');
    await typeInto(mounted.container, 'Target name', 'SIEM collector');
    await clickButton(mounted.container, 'Create target');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/ops-runner/targets' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      targetCode: 'SIEM-01',
      name: 'SIEM collector',
      targetType: 'BACKUP',
    });
    mounted.unmount();
  });

  it('starts a queued job', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OpsRunnerWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Jobs');
    await flush();
    await clickButton(mounted.container, 'Start');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/ops-runner/jobs/j1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'RUNNING' });
    mounted.unmount();
  });
});
