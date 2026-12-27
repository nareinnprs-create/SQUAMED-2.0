import { describe, expect, it } from 'vitest';
import { ReliabilityOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/reliability-ops/slos' && method === 'GET') {
    return [
      {
        id: 's1',
        sloCode: 'API-AVAIL',
        name: 'API availability',
        serviceName: 'squamed-api',
        targetPct: 99.9,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/reliability-ops/slos' && method === 'POST') return { id: 's2' };
  if (path === '/reliability-ops/alert-rules') {
    return [
      {
        id: 'r1',
        sloId: 's1',
        ruleName: 'API latency warning',
        thresholdPct: 99,
        severity: 'WARNING',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/reliability-ops/alert-events') {
    return [
      {
        id: 'e1',
        ruleId: 'r1',
        observedPct: 98.2,
        status: 'OPEN',
        triggeredAt: '2026-01-01T10:00:00Z',
        acknowledgedBy: null,
        acknowledgedAt: null,
      },
    ];
  }
  if (path === '/reliability-ops/workers') {
    return [
      {
        id: 'w1',
        workerName: 'billing-worker',
        lastHeartbeatAt: '2026-01-01T10:00:00Z',
        queueDepth: 3,
        status: 'HEALTHY',
      },
    ];
  }
  if (path === '/reliability-ops/circuit-breakers') {
    return [
      {
        id: 'b1',
        dependencyName: 'payment-gateway',
        failureThreshold: 5,
        state: 'CLOSED',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/reliability-ops/backup-automation') {
    return [
      {
        id: 'bk1',
        jobName: 'nightly-db-backup',
        scheduleCron: '0 2 * * *',
        lastRunStatus: 'SUCCESS',
        lastRunAt: '2026-01-01T02:00:00Z',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/reliability-ops/scripts') {
    return [
      {
        id: 'sc1',
        scriptName: 'checkout-load',
        scriptType: 'LOAD',
        status: 'READY',
        lastRunAt: null,
      },
    ];
  }
  if (path === '/reliability-ops/oncall') {
    return [
      {
        id: 'o1',
        roleCode: 'PLATFORM',
        contactName: 'Asha Rao',
        channel: 'pager',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/reliability-ops/summary') {
    return {
      activeSlos: 1,
      activeAlertRules: 1,
      openAlertEvents: 1,
      degradedWorkers: 0,
      openBreakers: 0,
      activeBackupJobs: 1,
      scriptsReady: 1,
      activeOncall: 1,
    };
  }
  return {};
}

describe('ReliabilityOpsWorkspace', () => {
  it('renders summary, SLOs and alert events', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ReliabilityOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Reliability & Observability')).toBe(true);
    expect(textIncludes(mounted.container, 'Active SLOs')).toBe(true);
    expect(textIncludes(mounted.container, 'Open alert events')).toBe(true);
    expect(textIncludes(mounted.container, 'API-AVAIL')).toBe(true);
    await clickButton(mounted.container, 'Alert events');
    await flush();
    expect(textIncludes(mounted.container, '98.2')).toBe(true);
    mounted.unmount();
  });

  it('creates an SLO', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ReliabilityOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'SLO code', 'DB-AVAIL');
    await typeInto(mounted.container, 'SLO name', 'Database availability');
    await typeInto(mounted.container, 'SLO service', 'postgres');
    await typeInto(mounted.container, 'SLO target %', '99.95');
    await clickButton(mounted.container, 'Create SLO');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/reliability-ops/slos' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      sloCode: 'DB-AVAIL',
      name: 'Database availability',
      serviceName: 'postgres',
      targetPct: 99.95,
    });
    mounted.unmount();
  });

  it('acknowledges an alert event', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ReliabilityOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Alert events');
    await flush();
    await clickButton(mounted.container, 'Acknowledge');
    await flush();

    const call = fixture.calls.find(
      (c) => c.path === '/reliability-ops/alert-events/e1/status' && c.options?.method === 'PATCH',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'ACKNOWLEDGED' });
    mounted.unmount();
  });

  it('opens a circuit breaker', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ReliabilityOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Circuit breakers');
    await flush();
    await clickButton(mounted.container, 'Open breaker');
    await flush();

    const call = fixture.calls.find(
      (c) => c.path === '/reliability-ops/circuit-breakers/b1/status' && c.options?.method === 'PATCH',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'OPEN' });
    mounted.unmount();
  });
});
