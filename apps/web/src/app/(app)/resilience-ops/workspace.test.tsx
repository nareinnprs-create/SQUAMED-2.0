import { describe, expect, it } from 'vitest';
import { ResilienceOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/resilience-ops/backups' && method === 'GET') {
    return [
      {
        id: 'bk1',
        backupRef: 'bk-full-2026-01-01',
        backupType: 'FULL',
        sizeMb: 512.5,
        immutabilityUntil: '2026-02-01T00:00:00Z',
        status: 'COMPLETED',
        completedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/resilience-ops/backups' && method === 'POST') return { id: 'bk2' };
  if (path === '/resilience-ops/restore-tests') {
    return [
      {
        id: 'rt1',
        backupId: 'bk1',
        rpoMinutes: 15,
        rtoMinutes: 60,
        status: 'PLANNED',
        executedAt: null,
        evidenceRef: null,
      },
    ];
  }
  if (path === '/resilience-ops/dr-plans') return [];
  if (path === '/resilience-ops/dr-drills') return [];
  if (path === '/resilience-ops/chaos') return [];
  if (path === '/resilience-ops/load-tests') return [];
  if (path === '/resilience-ops/tenant-tests') return [];
  if (path === '/resilience-ops/slos') {
    return [
      {
        id: 'slo1',
        sloCode: 'API_AVAILABILITY',
        name: 'API availability',
        targetPct: 99.9,
        windowDays: 30,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/resilience-ops/slo-measurements') return [];
  if (path === '/resilience-ops/runbooks') return [];
  if (path === '/resilience-ops/status-components') {
    return [
      {
        id: 'sc1',
        componentName: 'Core API',
        status: 'OPERATIONAL',
        updatedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/resilience-ops/breach-drills') return [];
  if (path === '/resilience-ops/summary') {
    return {
      completedBackups: 1,
      failedBackups: 0,
      failedRestores: 0,
      approvedDrPlans: 1,
      completedDrDrills: 2,
      chaosFailures: 0,
      passedLoadTests: 3,
      tenantTestFailures: 0,
      activeSlos: 2,
      sloBreaches: 1,
      approvedRunbooks: 1,
      componentOutages: 0,
      completedBreachDrills: 0,
    };
  }
  return {};
}

describe('ResilienceOpsWorkspace', () => {
  it('renders summary, backups and SLOs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ResilienceOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Completed backups')).toBe(true);
    expect(textIncludes(mounted.container, 'Active SLOs')).toBe(true);
    expect(textIncludes(mounted.container, 'bk-full-2026-01-01')).toBe(true);
    await clickButton(mounted.container, 'SLOs');
    await flush();
    expect(textIncludes(mounted.container, 'API_AVAILABILITY')).toBe(true);
    await clickButton(mounted.container, 'Status components');
    await flush();
    expect(textIncludes(mounted.container, 'Core API')).toBe(true);
    mounted.unmount();
  });

  it('records a backup', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ResilienceOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Backup reference', 'bk-inc-2026-01-02');
    await clickButton(mounted.container, 'Record backup');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/resilience-ops/backups' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      backupRef: 'bk-inc-2026-01-02',
      backupType: 'FULL',
    });
    mounted.unmount();
  });

  it('marks a restore test failed', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ResilienceOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Restore tests');
    await flush();
    await clickButton(mounted.container, 'Failed');
    await flush();

    const call = fixture.calls.find(
      (c) => c.path === '/resilience-ops/restore-tests/rt1/status' && c.options?.method === 'PATCH',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'FAILED' });
    mounted.unmount();
  });
});
