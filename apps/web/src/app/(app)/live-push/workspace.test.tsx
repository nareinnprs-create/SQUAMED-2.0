import { describe, expect, it } from 'vitest';
import { LivePushWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/live-push/topics' && method === 'GET') {
    return [
      {
        id: 't1',
        topicCode: 'adt.events',
        name: 'ADT Events',
        description: 'Admission discharge transfer',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/live-push/topics' && method === 'POST') return { id: 't2' };
  if (path === '/live-push/subscriptions') {
    return [
      {
        id: 's1',
        userId: '11111111-1111-1111-1111-111111111111',
        topicCode: 'adt.events',
        filterJson: '{"ward":"ICU"}',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/live-push/deliveries') {
    return [
      {
        id: 'd1',
        topicCode: 'adt.events',
        eventId: 'evt-1',
        payload: '{"type":"admission"}',
        status: 'QUEUED',
        deliveredAt: null,
        acknowledgedAt: null,
      },
    ];
  }
  if (path === '/live-push/cursors') {
    return [
      {
        id: 'c1',
        userId: null,
        topicCode: 'adt.events',
        cursorRef: 'cur-1',
        lastEventAt: '2026-01-01T10:00:00Z',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/live-push/reconnect-sessions') {
    return [
      {
        id: 'r1',
        userId: null,
        connectionRef: 'conn-1',
        status: 'CONNECTED',
        connectedAt: '2026-01-01T10:00:00Z',
        disconnectedAt: null,
      },
    ];
  }
  if (path === '/live-push/alert-rules') {
    return [
      {
        id: 'a1',
        ruleCode: 'RULE-1',
        topicCode: 'adt.events',
        conditionSummary: 'Delivery failure spike',
        severity: 'HIGH',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/live-push/summary') {
    return {
      activeTopics: 1,
      activeSubscriptions: 2,
      queuedDeliveries: 3,
      acknowledgedDeliveries: 4,
      activeCursors: 5,
      connectedSessions: 6,
      activeAlertRules: 7,
    };
  }
  if (method === 'PATCH') return {};
  return {};
}

describe('LivePushWorkspace', () => {
  it('renders summary, topics, and switches across tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<LivePushWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Live Push & Realtime Subscriptions')).toBe(true);
    expect(textIncludes(mounted.container, 'Active topics')).toBe(true);
    expect(textIncludes(mounted.container, 'Queued deliveries')).toBe(true);
    expect(textIncludes(mounted.container, 'adt.events')).toBe(true);

    await clickButton(mounted.container, 'Subscriptions');
    await flush();
    expect(textIncludes(mounted.container, '{"ward":"ICU"}')).toBe(true);

    await clickButton(mounted.container, 'Deliveries');
    await flush();
    expect(textIncludes(mounted.container, 'evt-1')).toBe(true);

    await clickButton(mounted.container, 'Cursors');
    await flush();
    expect(textIncludes(mounted.container, 'cur-1')).toBe(true);

    await clickButton(mounted.container, 'Reconnect sessions');
    await flush();
    expect(textIncludes(mounted.container, 'conn-1')).toBe(true);

    await clickButton(mounted.container, 'Alert rules');
    await flush();
    expect(textIncludes(mounted.container, 'RULE-1')).toBe(true);
    mounted.unmount();
  });

  it('creates a topic and acknowledges a delivery', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<LivePushWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Topic code', 'lab.results');
    await typeInto(mounted.container, 'Topic name', 'Lab Results');
    await typeInto(mounted.container, 'Topic description', 'Critical lab values');
    await clickButton(mounted.container, 'Create topic');
    await flush();

    const topicCall = fixture.calls.find((c) => c.path === '/live-push/topics' && c.options?.method === 'POST');
    expect(topicCall).toBeTruthy();
    expect(JSON.parse(String(topicCall?.options?.body))).toMatchObject({
      topicCode: 'lab.results',
      name: 'Lab Results',
      description: 'Critical lab values',
    });

    await clickButton(mounted.container, 'Deliveries');
    await flush();
    await clickButton(mounted.container, 'Acknowledge');
    await flush();

    const ackCall = fixture.calls.find((c) => c.path === '/live-push/deliveries/d1/status' && c.options?.method === 'PATCH');
    expect(ackCall).toBeTruthy();
    expect(JSON.parse(String(ackCall?.options?.body))).toEqual({ status: 'ACKNOWLEDGED' });
    mounted.unmount();
  });
});
