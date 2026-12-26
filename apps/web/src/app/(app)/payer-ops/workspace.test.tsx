import { describe, expect, it } from 'vitest';
import { PayerOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/payer-ops/schemes' && method === 'GET') {
    return [
      {
        id: 'sc1',
        payerCode: 'PMJAY',
        payerName: 'Ayushman Bharat PM-JAY',
        payerType: 'PMJAY',
        empanelmentNo: 'PMJAY-EMP-001',
        active: true,
      },
    ];
  }
  if (path === '/payer-ops/schemes' && method === 'POST') return { id: 'sc2' };
  if (path === '/payer-ops/packages') return [];
  if (path === '/payer-ops/preauths') return [];
  if (path === '/payer-ops/claims') {
    return [
      {
        id: 'cl1',
        patientId: '11111111-1111-1111-1111-111111111111',
        payerSchemeId: 'sc1',
        preauthId: null,
        claimNo: 'CLM-ABC12345',
        claimedAmountInr: 45000,
        status: 'SUBMITTED',
        submittedAt: '2026-01-02T10:00:00Z',
        settledAmountInr: null,
      },
    ];
  }
  if (path === '/payer-ops/denials') return [];
  if (path === '/payer-ops/settlements') return [];
  if (path === '/payer-ops/price-estimates') return [];
  if (path === '/payer-ops/summary') {
    return {
      activeSchemes: 9,
      activePackages: 4,
      submittedPreauths: 2,
      openClaims: 3,
      openDenials: 1,
      pendingSettlements: 1,
      issuedEstimates: 5,
    };
  }
  return {};
}

describe('PayerOpsWorkspace', () => {
  it('renders summary, schemes and claims', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PayerOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active schemes')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending settlements')).toBe(true);
    expect(textIncludes(mounted.container, 'Ayushman Bharat PM-JAY')).toBe(true);
    await clickButton(mounted.container, 'Claims');
    await flush();
    expect(textIncludes(mounted.container, 'CLM-ABC12345')).toBe(true);
    mounted.unmount();
  });

  it('creates a payer scheme', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PayerOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Payer code', 'ESIC');
    await typeInto(mounted.container, 'Payer name', 'Employees State Insurance Corporation');
    await clickButton(mounted.container, 'Create payer scheme');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/payer-ops/schemes' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      payerCode: 'ESIC',
      payerName: 'Employees State Insurance Corporation',
      payerType: 'PMJAY',
    });
    mounted.unmount();
  });
});
