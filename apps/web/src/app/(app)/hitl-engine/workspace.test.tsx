import { describe, expect, it } from 'vitest';
import { HitlEngineWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/hitl-engine/rules' && method === 'GET') {
    return [
      {
        id: 'rule1',
        ruleCode: 'DISCHARGE-REFUND',
        domain: 'BILLING',
        triggerAction: 'REFUND',
        approverRole: 'HOSPITAL_ADMIN',
        escalationRole: 'CFO',
        slaMinutes: 60,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/hitl-engine/rules' && method === 'POST') return { id: 'rule2' };
  if (path === '/hitl-engine/requests') {
    return [
      {
        id: 'req1',
        ruleId: 'rule1',
        domain: 'BILLING',
        entityRef: 'INV-1001',
        title: 'Refund approval',
        status: 'PENDING',
        assignedRole: 'HOSPITAL_ADMIN',
        assignedUser: null,
        dueAt: '2026-01-01T11:00:00Z',
      },
    ];
  }
  if (path === '/hitl-engine/steps') return [];
  if (path === '/hitl-engine/delegations') return [];
  if (path === '/hitl-engine/breaches') {
    return [
      {
        id: 'br1',
        requestId: 'req1',
        breachedAt: '2026-01-01T11:05:00Z',
        escalatedToRole: 'CFO',
        status: 'OPEN',
      },
    ];
  }
  if (path === '/hitl-engine/audit') {
    return [
      {
        id: 'au1',
        requestId: 'req1',
        action: 'REQUEST_CREATED',
        actorId: null,
        notes: 'Request created',
        occurredAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/hitl-engine/summary') {
    return {
      activeRules: 1,
      pendingRequests: 1,
      approvedRequests: 0,
      escalatedRequests: 0,
      pendingSteps: 0,
      activeDelegations: 0,
      openBreaches: 1,
    };
  }
  return {};
}

describe('HitlEngineWorkspace', () => {
  it('renders summary, rules, requests and breaches', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<HitlEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active rules')).toBe(true);
    expect(textIncludes(mounted.container, 'Open breaches')).toBe(true);
    expect(textIncludes(mounted.container, 'DISCHARGE-REFUND')).toBe(true);
    await clickButton(mounted.container, 'Requests');
    await flush();
    expect(textIncludes(mounted.container, 'Refund approval')).toBe(true);
    await clickButton(mounted.container, 'Breaches');
    await flush();
    expect(textIncludes(mounted.container, 'CFO')).toBe(true);
    mounted.unmount();
  });

  it('creates a routing rule and approves a request', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<HitlEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Rule code', 'LAB-ESCALATION');
    await typeInto(mounted.container, 'Rule domain', 'LAB');
    await typeInto(mounted.container, 'Approver role', 'PATHOLOGIST');
    await clickButton(mounted.container, 'Create rule');
    await flush();

    const createCall = fixture.calls.find((c) => c.path === '/hitl-engine/rules' && c.options?.method === 'POST');
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      ruleCode: 'LAB-ESCALATION',
      domain: 'LAB',
      approverRole: 'PATHOLOGIST',
      slaMinutes: 60,
    });

    await clickButton(mounted.container, 'Requests');
    await flush();
    await clickButton(mounted.container, 'Approve');
    await flush();

    const patchCall = fixture.calls.find((c) => c.path === '/hitl-engine/requests/req1/status');
    expect(patchCall).toBeTruthy();
    expect(patchCall?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(patchCall?.options?.body))).toMatchObject({ status: 'APPROVED' });
    mounted.unmount();
  });
});
