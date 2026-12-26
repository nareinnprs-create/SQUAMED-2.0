import { describe, expect, it } from 'vitest';
import { FacilitiesOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/facilities-ops/laundry' && method === 'GET') {
    return [
      {
        id: 'lb1',
        batchNo: 'LD-1001',
        linenType: 'Bedsheets',
        soiledCount: 40,
        cleanCount: 0,
        status: 'RECEIVED',
        receivedAt: '2026-01-01T10:00:00Z',
        completedAt: null,
      },
    ];
  }
  if (path === '/facilities-ops/laundry' && method === 'POST') return { id: 'lb2' };
  if (path.startsWith('/facilities-ops/laundry/') && method === 'PATCH') return { id: 'lb1', status: 'WASHING' };
  if (path === '/facilities-ops/engineering') {
    return [
      {
        id: 'wo1',
        assetOrArea: 'ICU HVAC',
        category: 'HVAC',
        issue: 'Cooling failure',
        priority: 'HIGH',
        status: 'OPEN',
        assignedTo: null,
        resolvedAt: null,
        downtimeMinutes: null,
      },
    ];
  }
  if (path === '/facilities-ops/medical-gas') {
    return [
      {
        id: 'gas1',
        location: 'OT-1',
        gasType: 'OXYGEN',
        pressureBar: 4.2,
        checkedAt: '2026-01-01T09:00:00Z',
        status: 'OK',
        notes: null,
      },
    ];
  }
  if (path === '/facilities-ops/fire-drills') {
    return [
      {
        id: 'fd1',
        drillDate: '2026-01-05',
        conductedBy: 'Safety Officer',
        evacuationTimeSec: 180,
        participants: 120,
        status: 'COMPLETED',
        findings: 'Clear exits',
      },
    ];
  }
  if (path === '/facilities-ops/gate-passes') {
    return [
      {
        id: 'gp1',
        passType: 'VISITOR',
        passNo: 'GP-77',
        personName: 'Ravi Kumar',
        purpose: 'Family visit',
        validFrom: '2026-01-01T10:00:00Z',
        validUntil: '2026-01-01T18:00:00Z',
        status: 'ISSUED',
      },
    ];
  }
  if (path === '/facilities-ops/helpdesk') {
    return [
      {
        id: 'hd1',
        category: 'IT',
        title: 'Printer offline',
        description: 'Ward printer not responding',
        priority: 'MEDIUM',
        status: 'OPEN',
        assignedTo: null,
        resolvedAt: null,
      },
    ];
  }
  if (path === '/facilities-ops/call-centre') {
    return [
      {
        id: 'cl1',
        callerPhone: '9876543210',
        callerName: 'Meena',
        callType: 'APPOINTMENT',
        languageCode: 'en',
        status: 'LOGGED',
        agentId: null,
        loggedAt: '2026-01-01T11:00:00Z',
      },
    ];
  }
  if (path === '/facilities-ops/summary') {
    return {
      laundryPending: 1,
      openWorkOrders: 2,
      gasAlerts: 0,
      fireDrillsCompleted: 1,
      activeGatePasses: 1,
      openHelpdesk: 1,
      openCalls: 1,
    };
  }
  return {};
}

describe('FacilitiesOpsWorkspace', () => {
  it('renders summary and all service tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<FacilitiesOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Laundry pending')).toBe(true);
    expect(textIncludes(mounted.container, 'Open work orders')).toBe(true);
    expect(textIncludes(mounted.container, 'LD-1001')).toBe(true);

    await clickButton(mounted.container, 'Engineering');
    await flush();
    expect(textIncludes(mounted.container, 'Cooling failure')).toBe(true);

    await clickButton(mounted.container, 'Medical gas');
    await flush();
    expect(textIncludes(mounted.container, 'OT-1')).toBe(true);

    await clickButton(mounted.container, 'Fire safety');
    await flush();
    expect(textIncludes(mounted.container, 'Safety Officer')).toBe(true);

    await clickButton(mounted.container, 'Gate passes');
    await flush();
    expect(textIncludes(mounted.container, 'GP-77')).toBe(true);

    await clickButton(mounted.container, 'Helpdesk');
    await flush();
    expect(textIncludes(mounted.container, 'Printer offline')).toBe(true);

    await clickButton(mounted.container, 'Call centre');
    await flush();
    expect(textIncludes(mounted.container, 'Meena')).toBe(true);

    mounted.unmount();
  });

  it('creates a laundry batch and advances status', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<FacilitiesOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Laundry batch no', 'LD-2002');
    await typeInto(mounted.container, 'Linen type', 'Scrubs');
    await typeInto(mounted.container, 'Soiled count', '25');
    await clickButton(mounted.container, 'Receive batch');
    await flush();

    const createCall = fixture.calls.find((c) => c.path === '/facilities-ops/laundry' && c.options?.method === 'POST');
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      batchNo: 'LD-2002',
      linenType: 'Scrubs',
      soiledCount: 25,
    });

    await clickButton(mounted.container, 'Advance');
    await flush();
    const statusCall = fixture.calls.find((c) => c.path === '/facilities-ops/laundry/lb1/status' && c.options?.method === 'PATCH');
    expect(statusCall).toBeTruthy();
    expect(JSON.parse(String(statusCall?.options?.body))).toMatchObject({ status: 'WASHING' });

    mounted.unmount();
  });
});
