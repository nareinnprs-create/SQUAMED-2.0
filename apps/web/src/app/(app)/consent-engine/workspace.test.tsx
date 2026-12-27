import { describe, expect, it } from 'vitest';
import { ConsentEngineWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/consent-engine/purpose-policies' && method === 'GET') {
    return [
      {
        id: 'pp1',
        purposeCode: 'TREATMENT',
        name: 'Care delivery',
        consentRequired: true,
        allowedRoles: 'DOCTOR,NURSE',
        retentionDays: 365,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/consent-engine/purpose-policies' && method === 'POST') return { id: 'pp2' };
  if (path === '/consent-engine/decisions') {
    return [
      {
        id: 'd1',
        patientId: '11111111-1111-1111-1111-111111111111',
        actorId: null,
        purposeCode: 'TREATMENT',
        resourceType: 'encounter',
        decision: 'DENY',
        reason: 'CONSENT_REQUIRED',
        status: 'LOGGED',
        decidedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/consent-engine/evaluate' && method === 'POST') {
    return { decision: 'DENY', reason: 'CONSENT_REQUIRED', decisionId: 'd2', purposeCode: 'TREATMENT' };
  }
  if (path === '/consent-engine/redaction-rules' && method === 'GET') {
    return [{ id: 'rr1', purposeCode: 'TREATMENT', fieldPattern: 'aadhaar.*', action: 'MASK', status: 'ACTIVE' }];
  }
  if (path === '/consent-engine/redaction-rules' && method === 'POST') return { id: 'rr2' };
  if (path === '/consent-engine/evidence-checks' && method === 'GET') {
    return [{ id: 'ev1', consentRef: 'CONS-1', evidenceType: 'OTP', result: 'VERIFIED', status: 'COMPLETED', checkedAt: '2026-01-01T10:00:00Z' }];
  }
  if (path === '/consent-engine/evidence-checks' && method === 'POST') return { id: 'ev2' };
  if (path === '/consent-engine/breaches' && method === 'GET') {
    return [{ id: 'br1', incidentRef: 'INC-2026-01', severity: 'HIGH', authorityNotified: false, status: 'OPEN', openedAt: '2026-01-01T10:00:00Z', closedAt: null }];
  }
  if (path === '/consent-engine/breaches' && method === 'POST') return { id: 'br2' };
  if (path.startsWith('/consent-engine/breaches/') && method === 'PATCH') return { id: 'br1', status: 'NOTIFIED' };
  if (path === '/consent-engine/breach-actions' && method === 'GET') {
    return [{ id: 'ba1', breachId: 'br1', actionType: 'Notify regulator', notes: null, status: 'PENDING', completedAt: null }];
  }
  if (path === '/consent-engine/breach-actions' && method === 'POST') return { id: 'ba2' };
  if (path === '/consent-engine/summary') {
    return {
      activePurposePolicies: 1,
      allowDecisions: 2,
      denyDecisions: 3,
      activeRedactionRules: 1,
      verifiedEvidence: 4,
      openBreaches: 1,
      pendingBreachActions: 2,
    };
  }
  return {};
}

describe('ConsentEngineWorkspace', () => {
  it('renders summary, purpose policies and access decisions', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ConsentEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active purpose policies')).toBe(true);
    expect(textIncludes(mounted.container, 'Denied decisions')).toBe(true);
    expect(textIncludes(mounted.container, 'Care delivery')).toBe(true);
    await clickButton(mounted.container, 'Access decisions');
    await flush();
    expect(textIncludes(mounted.container, 'CONSENT_REQUIRED')).toBe(true);
    mounted.unmount();
  });

  it('creates a purpose policy', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ConsentEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Purpose code', 'RESEARCH');
    await typeInto(mounted.container, 'Policy name', 'Research registry');
    await clickButton(mounted.container, 'Create purpose policy');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/consent-engine/purpose-policies' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      purposeCode: 'RESEARCH',
      name: 'Research registry',
      consentRequired: true,
    });
    mounted.unmount();
  });

  it('evaluates access and shows the decision', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ConsentEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Access decisions');
    await flush();
    await typeInto(mounted.container, 'Evaluate purpose code', 'TREATMENT');
    await typeInto(mounted.container, 'Evaluate resource type', 'encounter');
    await clickButton(mounted.container, 'Evaluate access');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/consent-engine/evaluate' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      purposeCode: 'TREATMENT',
      resourceType: 'encounter',
      hasConsent: false,
    });
    expect(textIncludes(mounted.container, 'Decision: DENY')).toBe(true);
    mounted.unmount();
  });

  it('notifies authority for an open breach', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ConsentEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Breaches');
    await flush();
    expect(textIncludes(mounted.container, 'INC-2026-01')).toBe(true);
    await clickButton(mounted.container, 'Notify authority');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/consent-engine/breaches/br1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'NOTIFIED' });
    mounted.unmount();
  });
});
