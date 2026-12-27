import { describe, expect, it } from 'vitest';
import { RcmEngineWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/rcm-engine/payer-rule-sets' && method === 'GET') {
    return [
      {
        id: 'rs1',
        payerCode: 'STAR',
        name: 'Star Health Rules',
        status: 'DRAFT',
        createdAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/rcm-engine/payer-rule-sets' && method === 'POST') return { id: 'rs2' };
  if (path === '/rcm-engine/payer-rules' && method === 'GET') {
    return [
      {
        id: 'pr1',
        setId: 'rs1',
        ruleCode: 'RCM-001',
        conditionSummary: 'Missing pre-auth',
        action: 'REJECT',
        status: 'ACTIVE',
        createdAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/rcm-engine/payer-rules' && method === 'POST') return { id: 'pr2' };
  if (path === '/rcm-engine/scrub-runs' && method === 'GET') {
    return [
      {
        id: 'sr1',
        claimRef: 'CLM-100',
        payerCode: 'STAR',
        score: 75,
        findingsJson: '{}',
        status: 'COMPLETED',
        ranAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/rcm-engine/scrub-runs' && method === 'POST') return { id: 'sr2' };
  if (path === '/rcm-engine/denial-predictions' && method === 'GET') {
    return [
      {
        id: 'dp1',
        claimRef: 'CLM-100',
        probability: 82,
        riskLevel: 'HIGH',
        status: 'PREDICTED',
        predictedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/rcm-engine/denial-predictions' && method === 'POST') return { id: 'dp2' };
  if (path === '/rcm-engine/settlements' && method === 'GET') {
    return [
      {
        id: 'st1',
        claimRef: 'CLM-100',
        claimedInr: 50000,
        settledInr: 42000,
        shortfallInr: 8000,
        status: 'PENDING',
        reconciledAt: null,
      },
    ];
  }
  if (path === '/rcm-engine/settlements' && method === 'POST') return { id: 'st2' };
  if (path === '/rcm-engine/reconciliation' && method === 'GET') {
    return [
      {
        id: 'rc1',
        claimRef: 'CLM-100',
        itemRef: 'ITEM-1',
        status: 'MATCHED',
        varianceInr: 0,
        createdAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/rcm-engine/reconciliation' && method === 'POST') return { id: 'rc2' };
  if (path === '/rcm-engine/summary') {
    return {
      ruleSets: 1,
      activeRuleSets: 0,
      payerRules: 1,
      activePayerRules: 1,
      scrubRuns: 1,
      failedScrubRuns: 0,
      denialPredictions: 1,
      highRiskDenials: 1,
      settlements: 1,
      settledSettlements: 0,
      pendingSettlements: 1,
      reconItems: 1,
      mismatchedRecon: 0,
      totalShortfallInr: 8000,
    };
  }
  return {};
}

describe('RcmEngineWorkspace', () => {
  it('renders summary, payer rule sets, scrub runs and settlements', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RcmEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'RCM Claim Scrub & Settlement Engine')).toBe(true);
    expect(textIncludes(mounted.container, 'Rule sets')).toBe(true);
    expect(textIncludes(mounted.container, 'Total shortfall')).toBe(true);
    expect(textIncludes(mounted.container, 'Star Health Rules')).toBe(true);
    await clickButton(mounted.container, 'Payer rules');
    await flush();
    expect(textIncludes(mounted.container, 'RCM-001')).toBe(true);
    await clickButton(mounted.container, 'Scrub runs');
    await flush();
    expect(textIncludes(mounted.container, 'CLM-100')).toBe(true);
    await clickButton(mounted.container, 'Settlements');
    await flush();
    expect(textIncludes(mounted.container, '8000')).toBe(true);
    mounted.unmount();
  });

  it('creates a payer rule set', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RcmEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Rule set payer code', 'HDFC');
    await typeInto(mounted.container, 'Rule set name', 'HDFC Ergo Rules');
    await clickButton(mounted.container, 'Create rule set');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/rcm-engine/payer-rule-sets' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      payerCode: 'HDFC',
      name: 'HDFC Ergo Rules',
    });
    mounted.unmount();
  });

  it('settles a settlement record via PATCH', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RcmEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Settlements');
    await flush();
    await clickButton(mounted.container, 'Settle');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/rcm-engine/settlements/st1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'SETTLED' });
    mounted.unmount();
  });
});
