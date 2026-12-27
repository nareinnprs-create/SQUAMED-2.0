import { describe, expect, it } from 'vitest';
import { AbacEngineWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/abac-engine/policies' && method === 'GET') {
    return [
      {
        id: 'p1',
        policyCode: 'RAD_ALLOW',
        roleCode: 'RADIOLOGIST',
        resourceType: 'PATIENT_RECORD',
        departmentScope: 'RADIOLOGY',
        locationScope: null,
        encounterScope: null,
        action: 'ALLOW',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/abac-engine/policies' && method === 'POST') return { id: 'p2' };
  if (path === '/abac-engine/policies/p1/status') return { id: 'p1', status: 'INACTIVE' };
  if (path === '/abac-engine/assignments' && method === 'GET') {
    return [
      {
        id: 'a1',
        userId: '22222222-2222-2222-2222-222222222222',
        roleCode: 'RADIOLOGIST',
        department: 'RADIOLOGY',
        location: 'BLOCK_A',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/abac-engine/assignments' && method === 'POST') return { id: 'a2' };
  if (path === '/abac-engine/checks') {
    return [
      {
        id: 'c1',
        userId: '22222222-2222-2222-2222-222222222222',
        roleCode: 'RADIOLOGIST',
        resourceType: 'PATIENT_RECORD',
        resourceId: 'rec-1',
        department: 'RADIOLOGY',
        location: 'BLOCK_A',
        encounterId: null,
        decision: 'ALLOW',
        reason: 'ABACENGINE_ALLOWED_BY_POLICY:RAD_ALLOW',
        checkedAt: '2026-01-01T10:00:00Z',
        status: 'LOGGED',
      },
    ];
  }
  if (path === '/abac-engine/evaluate') {
    return { id: 'c2', decision: 'DENY', reason: 'ABACENGINE_DEFAULT_DENY' };
  }
  if (path === '/abac-engine/break-glass' && method === 'GET') {
    return [
      {
        id: 'g1',
        userId: '22222222-2222-2222-2222-222222222222',
        patientId: '33333333-3333-3333-3333-333333333333',
        reason: 'Emergency override',
        approvedBy: null,
        status: 'REQUESTED',
        expiresAt: null,
      },
    ];
  }
  if (path === '/abac-engine/break-glass' && method === 'POST') return { id: 'g2' };
  if (path === '/abac-engine/break-glass/g1/status') return { id: 'g1', status: 'APPROVED' };
  if (path === '/abac-engine/break-glass-reviews' && method === 'GET') {
    return [
      {
        id: 'r1',
        grantId: 'g1',
        reviewerId: null,
        outcome: null,
        status: 'PENDING',
        reviewedAt: null,
      },
    ];
  }
  if (path === '/abac-engine/break-glass-reviews' && method === 'POST') return { id: 'r2' };
  if (path === '/abac-engine/session-policies' && method === 'GET') {
    return [
      {
        id: 's1',
        roleCode: 'DOCTOR',
        maxIdleMinutes: 15,
        mfaRequired: true,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/abac-engine/session-policies' && method === 'POST') return { id: 's2' };
  if (path === '/abac-engine/summary') {
    return {
      activePolicies: 4,
      activeAssignments: 3,
      allowedChecks: 10,
      deniedChecks: 2,
      pendingBreakGlass: 1,
      approvedBreakGlass: 2,
      pendingReviews: 1,
      activeSessionPolicies: 2,
    };
  }
  return {};
}

describe('AbacEngineWorkspace', () => {
  it('renders summary, policies and access checks', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AbacEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active policies')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending break-glass')).toBe(true);
    expect(textIncludes(mounted.container, 'RAD_ALLOW')).toBe(true);
    await clickButton(mounted.container, 'Access checks');
    await flush();
    expect(textIncludes(mounted.container, 'ABACENGINE_ALLOWED_BY_POLICY:RAD_ALLOW')).toBe(true);
    mounted.unmount();
  });

  it('creates a policy and evaluates an access check', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AbacEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Policy code', 'WARD_DENY');
    await typeInto(mounted.container, 'Policy role', 'NURSE');
    await typeInto(mounted.container, 'Policy resource type', 'BILLING_LEDGER');
    await typeInto(mounted.container, 'Department scope', 'ICU');
    await clickButton(mounted.container, 'Create policy');
    await flush();

    const createCall = fixture.calls.find((c) => c.path === '/abac-engine/policies' && c.options?.method === 'POST');
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      policyCode: 'WARD_DENY',
      roleCode: 'NURSE',
      resourceType: 'BILLING_LEDGER',
      departmentScope: 'ICU',
      action: 'ALLOW',
    });

    await clickButton(mounted.container, 'Access checks');
    await flush();
    await typeInto(mounted.container, 'Check role', 'NURSE');
    await typeInto(mounted.container, 'Check resource type', 'BILLING_LEDGER');
    await clickButton(mounted.container, 'Evaluate access');
    await flush();

    const evalCall = fixture.calls.find((c) => c.path === '/abac-engine/evaluate');
    expect(evalCall).toBeTruthy();
    expect(JSON.parse(String(evalCall?.options?.body))).toMatchObject({
      roleCode: 'NURSE',
      resourceType: 'BILLING_LEDGER',
    });
    expect(textIncludes(mounted.container, 'Access decision: DENY')).toBe(true);
    mounted.unmount();
  });

  it('approves a break-glass request with an approver', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AbacEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Break-glass');
    await flush();
    expect(textIncludes(mounted.container, 'Emergency override')).toBe(true);
    await typeInto(mounted.container, 'Break-glass approver ID', '44444444-4444-4444-4444-444444444444');
    await clickButton(mounted.container, 'Approve');
    await flush();

    const patchCall = fixture.calls.find((c) => c.path === '/abac-engine/break-glass/g1/status');
    expect(patchCall).toBeTruthy();
    expect(patchCall?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(patchCall?.options?.body))).toMatchObject({
      status: 'APPROVED',
      approvedBy: '44444444-4444-4444-4444-444444444444',
    });
    mounted.unmount();
  });
});
