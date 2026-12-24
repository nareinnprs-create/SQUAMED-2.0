import { describe, expect, it } from 'vitest';
import { RevenueIntegrityWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path.startsWith('/revenue-integrity/summary')) {
    return {
      businessDate: '2026-12-25',
      reconciliationStatus: 'DRAFT',
      billedTotalInr: 125000,
      collectedTotalInr: 98000,
      stockConsumedValueInr: 22000,
      varianceInr: 27000,
      openWaiverCount: 1,
      openWaiverAmountInr: 5000,
      openLeakageCount: 2,
      openLeakageBySeverity: { HIGH: 1, MEDIUM: 1, LOW: 0 },
      schemeDeductionTotalInr: 1500,
    };
  }
  if (path.startsWith('/revenue-integrity/reconciliation') && method === 'GET') {
    return {
      id: null,
      status: 'DRAFT',
      billedTotalInr: 125000,
      collectedTotalInr: 98000,
      stockConsumedValueInr: 22000,
      varianceInr: 27000,
    };
  }
  if (path === '/revenue-integrity/reconciliation/open' && method === 'POST') {
    return { id: 'r1', status: 'OPEN' };
  }
  if (path === '/revenue-integrity/waivers' && method === 'GET') {
    return [
      {
        id: 'w1',
        patientId: 'p1',
        amountInr: 5000,
        reasonCategory: 'CHARITY',
        reason: 'BPL patient',
        status: 'PENDING',
      },
    ];
  }
  if (path === '/revenue-integrity/leakage' && method === 'GET') {
    return [
      {
        id: 'l1',
        alertType: 'UNCHARGED_DISPENSE',
        severity: 'HIGH',
        referenceType: 'DISPENSATION',
        referenceId: 'd1',
        amountInr: 2500,
        status: 'OPEN',
        detail: 'Dispensed Paracetamol has no billing charge',
      },
    ];
  }
  if (path === '/revenue-integrity/leakage/scan' && method === 'POST') {
    return { createdCount: 1, updatedCount: 0, skippedCount: 0, alerts: [] };
  }
  if (path === '/revenue-integrity/deductions' && method === 'GET') {
    return [
      {
        id: 'sd1',
        invoiceId: 'inv1',
        schemeCode: 'PMJAY',
        deductionType: 'TPA_DEDUCTION',
        amountInr: 1500,
        status: 'RECORDED',
      },
    ];
  }
  return {};
}

describe('RevenueIntegrityWorkspace', () => {
  it('renders summary, opens reconciliation and runs leakage scan', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RevenueIntegrityWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Billed')).toBe(true);
    expect(textIncludes(mounted.container, 'Open leakage alerts')).toBe(true);
    expect(textIncludes(mounted.container, 'Daily reconciliation')).toBe(true);

    await clickButton(mounted.container, 'Open day');
    await flush();
    const openCall = fixture.calls.find(
      (call) => call.path === '/revenue-integrity/reconciliation/open' && call.options?.method === 'POST',
    );
    expect(openCall).toBeTruthy();
    expect(JSON.parse(String(openCall?.options?.body))).toMatchObject({ businessDate: expect.any(String) });

    await clickButton(mounted.container, 'Waivers');
    await flush();
    expect(textIncludes(mounted.container, 'BPL patient')).toBe(true);

    await clickButton(mounted.container, 'Leakage alerts');
    await flush();
    expect(textIncludes(mounted.container, 'UNCHARGED_DISPENSE')).toBe(true);
    await clickButton(mounted.container, 'Scan for leakage');
    await flush();
    const scanCall = fixture.calls.find(
      (call) => call.path === '/revenue-integrity/leakage/scan' && call.options?.method === 'POST',
    );
    expect(scanCall).toBeTruthy();

    await clickButton(mounted.container, 'Scheme deductions');
    await flush();
    expect(textIncludes(mounted.container, 'PMJAY')).toBe(true);

    mounted.unmount();
  });
});
