import { beforeEach, describe, expect, it } from 'vitest';
import { BillingCounterWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';
import { useShellStore } from '@/lib/shell-store';
import { selectPickerOption } from '../frontdesk/picker-test-helper';

beforeEach(() => {
  window.localStorage.clear();
  window.sessionStorage.clear();
  useShellStore.setState({ locale: 'en', hospitalId: null, activePatient: null, activeVisit: null });
});

const BILL_OPEN = {
  id: 'b1',
  patientId: '11111111-1111-1111-1111-111111111111',
  visitRef: 'VIS-1001',
  grossInr: 1200,
  discountInr: 200,
  netInr: 1000,
  status: 'OPEN',
};

const BILL_PAID = {
  id: 'b2',
  patientId: null,
  visitRef: 'VIS-1002',
  grossInr: 500,
  discountInr: 0,
  netInr: 500,
  status: 'PAID',
};

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path.startsWith('/patients')) {
    return [
      {
        id: '11111111-1111-1111-1111-111111111111',
        mrn: 'MRN-1001',
        firstName: 'Asha',
        lastName: 'Rao',
        phone: '9876543210',
      },
    ];
  }
  if (path.startsWith('/identity/directory')) {
    return [{ id: '22222222-2222-2222-2222-222222222222', firstName: 'Nisha', lastName: 'Sharma' }];
  }
  if (path === '/billing-counter/bills' && method === 'GET') return [BILL_OPEN, BILL_PAID];
  if (path === '/billing-counter/bills' && method === 'POST') return { id: 'b-new' };
  if (path.startsWith('/billing-counter/bills/') && method === 'PATCH') return BILL_OPEN;
  if (path === '/billing-counter/split-payments' && method === 'GET') return [];
  if (path === '/billing-counter/split-payments' && method === 'POST') {
    return { id: 'sp1', receiptRef: 'RCPT-TEST' };
  }
  if (path === '/billing-counter/estimates' && method === 'GET') {
    return [
      {
        id: 'e1',
        patientId: null,
        packageName: 'Health checkup',
        estimatedInr: 2500,
        status: 'ISSUED',
        validUntil: '2026-12-31',
      },
    ];
  }
  if (path === '/billing-counter/estimates' && method === 'POST') return { id: 'e-new' };
  if (path.startsWith('/billing-counter/estimates/') && method === 'PATCH') return {};
  if (path === '/billing-counter/refund-waivers' && method === 'GET') {
    return [
      {
        id: 'rf1',
        billId: 'b1',
        patientId: null,
        requestType: 'REFUND',
        amountInr: 300,
        reason: 'Duplicate charge',
        status: 'REQUESTED',
        approvedBy: null,
        approvedAt: null,
      },
    ];
  }
  if (path === '/billing-counter/refund-waivers' && method === 'POST') return { id: 'rf-new' };
  if (path.startsWith('/billing-counter/refund-waivers/') && method === 'PATCH') return {};
  if (path === '/billing-counter/cash-handovers' && method === 'GET') return [];
  if (path === '/billing-counter/cash-handovers' && method === 'POST') return { id: 'ho-new' };
  if (path.startsWith('/billing-counter/cash-handovers/') && method === 'PATCH') return {};
  if (path === '/billing-counter/prints' && method === 'GET') return [];
  if (path === '/billing-counter/prints' && method === 'POST') return { id: 'pr-new' };
  if (path.startsWith('/billing-counter/prints/') && method === 'PATCH') return {};
  if (path === '/billing-counter/summary') {
    return {
      openBills: 1,
      paidBills: 1,
      completedSplitPayments: 0,
      collectedInr: 500,
      issuedEstimates: 1,
      pendingRefundWaivers: 1,
      openCashHandovers: 0,
      cashVarianceHandovers: 0,
      queuedPrints: 0,
    };
  }
  return {};
}

describe('BillingCounterWorkspace', () => {
  it('renders summary, bills and records a split payment with auto-total', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<BillingCounterWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Billing Counter Flow')).toBe(true);
    expect(textIncludes(mounted.container, 'Open bills')).toBe(true);
    expect(textIncludes(mounted.container, 'VIS-1001')).toBe(true);

    await clickButton(mounted.container, 'Split payments');
    await flush();
    expect(textIncludes(mounted.container, 'Bill summary')).toBe(true);
    expect(textIncludes(mounted.container, 'Print receipt')).toBe(true);

    await typeInto(mounted.container, 'Cash (INR)', '400');
    await typeInto(mounted.container, 'UPI (INR)', '300');
    await typeInto(mounted.container, 'Card (INR)', '300');
    expect(textIncludes(mounted.container, '1,000.00')).toBe(true);

    await clickButton(mounted.container, 'Record split payment');
    await flush();
    await flush();

    const call = fixture.calls.find((c) => c.path === '/billing-counter/split-payments' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      billId: 'b1',
      cashInr: 400,
      upiInr: 300,
      cardInr: 300,
    });
    mounted.unmount();
  });

  it('creates a counter bill', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<BillingCounterWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await selectPickerOption(mounted.container, 'Bill patient', 'Asha', 'Asha Rao');
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    await typeInto(mounted.container, 'Visit reference', 'VIS-2002');
    await typeInto(mounted.container, 'Gross amount (INR)', '800');
    await typeInto(mounted.container, 'Discount (INR)', '50');
    await clickButton(mounted.container, 'Create bill');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/billing-counter/bills' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      visitRef: 'VIS-2002',
      grossInr: 800,
      discountInr: 50,
    });
    mounted.unmount();
  });

  it('approves a refund waiver with approver id', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<BillingCounterWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Refund & waiver');
    await flush();
    await selectPickerOption(mounted.container, 'Approver', 'Nisha', 'Nisha Sharma');
    await clickButton(mounted.container, 'Approve');
    await flush();

    const call = fixture.calls.find(
      (c) => c.path === '/billing-counter/refund-waivers/rf1/status' && c.options?.method === 'PATCH',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      status: 'APPROVED',
      approvedBy: '22222222-2222-2222-2222-222222222222',
    });
    mounted.unmount();
  });
});
