import { describe, expect, it } from 'vitest';
import { RealtimeOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/realtime-ops/boards' && method === 'GET') {
    return [
      {
        id: 'b1',
        boardCode: 'ED-MAIN',
        boardName: 'Emergency Main Board',
        boardType: 'ED',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/realtime-ops/boards' && method === 'POST') return { id: 'b2' };
  if (path === '/realtime-ops/columns') return [];
  if (path === '/realtime-ops/items') return [];
  if (path === '/realtime-ops/alerts' && method === 'GET') {
    return [
      {
        id: 'a1',
        boardCode: 'ED-MAIN',
        alertType: 'CODE_BLUE',
        severity: 'CRITICAL',
        message: 'Resus bay 2',
        status: 'OPEN',
        acknowledgedBy: null,
        acknowledgedAt: null,
      },
    ];
  }
  if (path === '/realtime-ops/alerts' && method === 'POST') return { id: 'a2' };
  if (path === '/realtime-ops/escalations') return [];
  if (path === '/realtime-ops/presence') return [];
  if (path === '/realtime-ops/subscriptions') return [];
  if (path === '/realtime-ops/events') return [];
  if (path === '/realtime-ops/summary') {
    return {
      activeBoards: 3,
      activeColumns: 4,
      activeItems: 5,
      openAlerts: 1,
      pendingEscalations: 2,
      onlinePresence: 6,
      activeSubscriptions: 7,
      publishedEvents: 8,
    };
  }
  return {};
}

describe('RealtimeOpsWorkspace', () => {
  it('renders summary, boards and alerts', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RealtimeOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Realtime Live Boards & Alerts')).toBe(true);
    expect(textIncludes(mounted.container, 'Active boards')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending escalations')).toBe(true);
    expect(textIncludes(mounted.container, 'Emergency Main Board')).toBe(true);
    await clickButton(mounted.container, 'Alerts');
    await flush();
    expect(textIncludes(mounted.container, 'CODE_BLUE')).toBe(true);
    mounted.unmount();
  });

  it('creates a board', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RealtimeOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Board code', 'ICU-NORTH');
    await typeInto(mounted.container, 'Board name', 'ICU North Board');
    await clickButton(mounted.container, 'Create board');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/realtime-ops/boards' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      boardCode: 'ICU-NORTH',
      boardName: 'ICU North Board',
      boardType: 'BED',
    });
    mounted.unmount();
  });

  it('acknowledges an open alert', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RealtimeOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Alerts');
    await flush();
    await clickButton(mounted.container, 'Acknowledge');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/realtime-ops/alerts/a1/status');
    expect(call).toBeTruthy();
    expect(call?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'ACKNOWLEDGED' });
    mounted.unmount();
  });
});
