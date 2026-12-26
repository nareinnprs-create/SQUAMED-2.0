import { describe, expect, it } from 'vitest';
import { RcmDepthWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/rcm-depth/estimates' && method === 'GET') {
    return [
      {
        id: 'e1',
        patientId: '11111111-1111-1111-1111-111111111111',
        packageName: 'Maternity package',
        estimatedAmountInr: 45000,
        status: 'ISSUED',
        validUntil: '2026-12-31',
      },
    ];
  }
  if (path === '/rcm-depth/estimates' && method === 'POST') return { id: 'e2' };
  if (path.startsWith('/rcm-depth/estimates/') && method === 'PATCH') return { id: 'e1', status: 'ACCEPTED' };
  if (path === '/rcm-depth/cashier-shifts') return [];
  if (path === '/rcm-depth/refunds' && method === 'GET') {
    return [
      {
        id: 'r1',
        patientId: null,
        invoiceRef: 'INV-100',
        amountInr: 1200,
        reason: 'Duplicate charge',
        status: 'REQUESTED',
        approvedBy: null,
      },
    ];
  }
  if (path === '/rcm-depth/refunds' && method === 'POST') return { id: 'r2' };
  if (path.startsWith('/rcm-depth/refunds/') && method === 'PATCH') return { id: 'r1', status: 'APPROVED' };
  if (path === '/rcm-depth/waivers') return [];
  if (path === '/rcm-depth/gst-exports') return [];
  if (path === '/rcm-depth/doctor-payouts') return [];
  if (path === '/rcm-depth/cost-allocations') return [];
  if (path === '/rcm-depth/reconciliation') return [];
  if (path === '/rcm-depth/summary') {
    return {
      issuedEstimates: 1,
      openShifts: 2,
      pendingRefunds: 1,
      pendingWaivers: 0,
      pendingGstExports: 3,
      draftPayouts: 2,
      draftCostAllocations: 1,
      openReconciliations: 1,
    };
  }
  return {};
}

describe('RcmDepthWorkspace', () => {
  it('renders summary, estimates and refunds tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RcmDepthWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'RCM Depth & Revenue Operations')).toBe(true);
    expect(textIncludes(mounted.container, 'Issued estimates')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending GST exports')).toBe(true);
    expect(textIncludes(mounted.container, 'Maternity package')).toBe(true);
    await clickButton(mounted.container, 'Refunds');
    await flush();
    expect(textIncludes(mounted.container, 'Duplicate charge')).toBe(true);
    expect(textIncludes(mounted.container, 'INV-100')).toBe(true);
    mounted.unmount();
  });

  it('creates an estimate and approves a refund with approver', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RcmDepthWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Estimate patient ID', '11111111-1111-1111-1111-111111111111');
    await typeInto(mounted.container, 'Package name', 'Cardiac package');
    await typeInto(mounted.container, 'Estimated amount (INR)', '75000');
    await clickButton(mounted.container, 'Create estimate');
    await flush();

    const estimateCall = fixture.calls.find((c) => c.path === '/rcm-depth/estimates' && c.options?.method === 'POST');
    expect(estimateCall).toBeTruthy();
    expect(JSON.parse(String(estimateCall?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      packageName: 'Cardiac package',
      estimatedAmountInr: 75000,
    });

    await clickButton(mounted.container, 'Refunds');
    await flush();
    await typeInto(mounted.container, 'Refund approver ID', '22222222-2222-2222-2222-222222222222');
    await clickButton(mounted.container, 'Approve refund');
    await flush();

    const refundCall = fixture.calls.find((c) => c.path === '/rcm-depth/refunds/r1/status' && c.options?.method === 'PATCH');
    expect(refundCall).toBeTruthy();
    expect(JSON.parse(String(refundCall?.options?.body))).toMatchObject({
      status: 'APPROVED',
      approvedBy: '22222222-2222-2222-2222-222222222222',
    });
    mounted.unmount();
  });
});
