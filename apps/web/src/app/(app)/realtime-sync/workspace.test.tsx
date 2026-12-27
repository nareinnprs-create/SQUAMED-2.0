import { describe, expect, it } from 'vitest';
import { RealtimeSyncWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/realtime-sync/ws-tokens' && method === 'GET') {
    return [
      {
        id: 't1',
        userId: null,
        tokenRef: 'tok-abc-123',
        expiresAt: '2026-01-01T10:00:00Z',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/realtime-sync/ws-tokens' && method === 'POST') return { id: 't2' };
  if (path === '/realtime-sync/subscriptions') return [];
  if (path === '/realtime-sync/sessions') return [];
  if (path === '/realtime-sync/presence') return [];
  if (path === '/realtime-sync/replays') {
    return [
      {
        id: 'r1',
        userId: null,
        topic: 'patientaccess.events',
        fromCursor: 'c-100',
        status: 'QUEUED',
        requestedAt: '2026-01-01T10:00:00Z',
        completedAt: null,
      },
    ];
  }
  if (path === '/realtime-sync/replay-events') return [];
  if (path === '/realtime-sync/dlq') {
    return [
      {
        id: 'd1',
        topic: 'billing.events',
        payload: null,
        error: 'Timeout',
        status: 'OPEN',
        retriedAt: null,
      },
    ];
  }
  if (path === '/realtime-sync/summary') {
    return {
      activeTokens: 1,
      activeSubscriptions: 2,
      connectedSessions: 3,
      onlinePresence: 4,
      queuedReplays: 1,
      deliveredEvents: 5,
      openDlq: 1,
    };
  }
  return {};
}

describe('RealtimeSyncWorkspace', () => {
  it('renders summary, tokens, replays and DLQ tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RealtimeSyncWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active tokens')).toBe(true);
    expect(textIncludes(mounted.container, 'Open DLQ')).toBe(true);
    expect(textIncludes(mounted.container, 'tok-abc-123')).toBe(true);

    await clickButton(mounted.container, 'Replays');
    await flush();
    expect(textIncludes(mounted.container, 'patientaccess.events')).toBe(true);

    await clickButton(mounted.container, 'DLQ');
    await flush();
    expect(textIncludes(mounted.container, 'Timeout')).toBe(true);
    mounted.unmount();
  });

  it('issues a WS token', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RealtimeSyncWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Token reference', 'tok-new-456');
    await clickButton(mounted.container, 'Issue token');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/realtime-sync/ws-tokens' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      tokenRef: 'tok-new-456',
      userId: null,
    });
    mounted.unmount();
  });

  it('completes a replay', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RealtimeSyncWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Replays');
    await flush();
    await clickButton(mounted.container, 'Complete');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/realtime-sync/replays/r1/status');
    expect(call).toBeTruthy();
    expect(call?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'COMPLETED' });
    mounted.unmount();
  });
});
