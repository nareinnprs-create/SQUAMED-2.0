import { describe, expect, it } from 'vitest';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';
import { BillingPaymentForm } from './billing-payment-form';
import { WorklistsWorkspace } from './worklists-workspace';

function workspaceFixtures(path: string): unknown {
  if (path === '/worklists/summary') {
    return {
      generatedAt: '2026-12-19T08:00:00Z',
      worklists: [{ kind: 'front-desk', label: 'Front desk today', count: 1, href: '/worklists?tab=front-desk', permission: 'reception:read:visit' }],
    };
  }
  if (path === '/worklists/front-desk') {
    return [
      {
        id: 'v1',
        kind: 'front-desk',
        title: 'Asha Rao',
        subtitle: 'V-1 | outpatient | fever',
        detail: 'Token: A-01',
        patientName: 'Asha Rao',
        mrn: 'MRN-1001',
        reference: 'V-1',
        token: 'A-01',
        status: 'waiting',
        deepLink: '/reception',
      },
    ];
  }
  if (path.startsWith('/worklists/pickers/')) return [];
  if (path === '/beds/board') return [];
  return [];
}

describe('WorklistsWorkspace', () => {
  it('loads the front desk worklist and filters rows with keyboard-first search', async () => {
    const api = fixtureApi(workspaceFixtures);
    const mounted = mount(<WorklistsWorkspace apiFetch={api.apiFetch} />);
    await flush();
    await flush();

    expect(api.calls.some((call) => call.path === '/worklists/front-desk')).toBe(true);
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    expect(textIncludes(mounted.container, 'A-01')).toBe(true);

    await typeInto(mounted.container, 'Filter worklist', 'no-such-patient');
    await flush();
    expect(textIncludes(mounted.container, 'No rows match')).toBe(true);
    expect(textIncludes(mounted.container, '1 row')).toBe(false);
    mounted.unmount();
  });
});

describe('BillingPaymentForm', () => {
  it('records a payment through the invoice payments endpoint and shows the receipt notice', async () => {
    const api = fixtureApi((path, options) => {
      if (path === '/billing/invoices/i1/payments' && options?.method === 'POST') {
        return { id: 'pay1', amountInr: 500, method: 'cash', reference: null, receivedAt: '2026-12-19T09:00:00Z' };
      }
      return {};
    });
    const mounted = mount(
      <BillingPaymentForm
        apiFetch={api.apiFetch}
        item={{
          id: 'i1',
          kind: 'billing',
          title: 'Asha Rao',
          patientName: 'Asha Rao',
          mrn: 'MRN-1001',
          reference: 'INV-1',
          amountDueInr: 500,
          status: 'unpaid',
        }}
      />,
    );
    await flush();
    await typeInto(mounted.container, 'Amount (INR)', '500');
    await clickButton(mounted.container, 'Record payment and print receipt');
    await flush();

    const call = api.calls.find((entry) => entry.path === '/billing/invoices/i1/payments');
    expect(call?.options?.method).toBe('POST');
    const body = JSON.parse(String(call?.options?.body));
    expect(body.amountInr).toBe(500);
    expect(body.method).toBe('cash');
    expect(textIncludes(mounted.container, 'Payment of 500.00 recorded')).toBe(true);
    mounted.unmount();
  });
});
