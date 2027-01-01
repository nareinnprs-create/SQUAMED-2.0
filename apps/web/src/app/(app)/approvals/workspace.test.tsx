import { describe, expect, it } from 'vitest';
import { HitlApprovalsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/hitl/requests' && method === 'GET') {
    return [
      {
        id: 'req1',
        domain: 'billing',
        entityType: 'refund',
        entityId: null,
        title: 'Approve patient refund',
        summary: 'Duplicate payment',
        requestedBy: null,
        requestedAt: '2026-01-01T10:00:00Z',
        assigneeRole: 'HOSPITAL_ADMIN',
        priority: 'HIGH',
        status: 'PENDING',
        dueAt: null,
        escalatedTo: null,
        escalatedAt: null,
        decisionReason: null,
      },
    ];
  }
  if (path === '/hitl/requests' && method === 'POST') return { id: 'req2' };
  if (path === '/hitl/requests/req1/approve') return { id: 'req1', status: 'APPROVED' };
  if (path === '/hitl/rules') return [];
  if (path === '/hitl/delegations') return [];
  if (path === '/hitl/audit') return [];
  if (path === '/hitl/summary') {
    return { pending: 1, approved: 2, rejected: 1, escalated: 0, overdue: 0 };
  }
  return {};
}

describe('HitlApprovalsWorkspace', () => {
  it('renders summary and pending requests', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<HitlApprovalsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Human-in-the-loop approvals')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending')).toBe(true);
    expect(textIncludes(mounted.container, 'Overdue')).toBe(true);
    expect(textIncludes(mounted.container, 'Approve patient refund')).toBe(true);
    mounted.unmount();
  });

  it('creates a request and approves an existing one', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<HitlApprovalsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Domain', 'billing');
    await typeInto(mounted.container, 'Entity type', 'refund');
    await typeInto(mounted.container, 'Title', 'Approve write-off');
    await clickButton(mounted.container, 'Create request');
    await flush();

    const createCall = fixture.calls.find((c) => c.path === '/hitl/requests' && c.options?.method === 'POST');
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      domain: 'billing',
      entityType: 'refund',
      title: 'Approve write-off',
      priority: 'MEDIUM',
    });

    await clickButton(mounted.container, 'Approve');
    await flush();
    const approveCall = fixture.calls.find((c) => c.path === '/hitl/requests/req1/approve');
    expect(approveCall).toBeTruthy();
    mounted.unmount();
  });

  it('shows a loading skeleton, surfaces errors with retry and humanizes statuses', async () => {
    let fail = true;
    const api = fixtureApi((path, options) => {
      if (path === '/hitl/requests' && (options?.method ?? 'GET') === 'GET' && fail) {
        throw new Error('HITL_DOWN');
      }
      return fixtures(path, options);
    });
    const mounted = mount(<HitlApprovalsWorkspace apiFetch={api.apiFetch} />);
    expect(mounted.container.querySelector('[aria-busy="true"]')).toBeTruthy();
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'HITL_DOWN')).toBe(true);
    fail = false;
    await clickButton(mounted.container, 'Retry');
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Approve patient refund')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending')).toBe(true);
    expect(textIncludes(mounted.container, 'PENDING')).toBe(false);
    expect(textIncludes(mounted.container, 'High')).toBe(true);
    expect(textIncludes(mounted.container, 'HIGH')).toBe(false);
    mounted.unmount();
  });
});
