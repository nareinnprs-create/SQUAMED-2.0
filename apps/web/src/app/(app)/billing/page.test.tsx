import { act } from 'react';
import { describe, expect, it, vi } from 'vitest';
import BillingPage from './page';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const fixture = vi.hoisted(() => ({
  apiFetch: null as unknown as <T>(p: string, o?: RequestInit) => Promise<T>,
}));

vi.mock('../../../lib/use-api', () => ({
  useApi: () => ({ apiFetch: fixture.apiFetch, apiFetchRaw: vi.fn(), isReady: true }),
}));

const invoiceDetail = {
  invoice: {
    id: 'i1',
    invoiceNumber: 'INV-2026-0001',
    subtotalQar: 100,
    totalQar: 90,
    amountPaidQar: 0,
    amountDueQar: 90,
    status: 'unpaid',
    issuedAt: null,
  },
  lines: [{ description: 'Consult', quantity: 1, unitPriceQar: 100, totalQar: 100 }],
  payments: [],
};

function respond(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path.startsWith('/patients?')) return [{ id: 'p1', mrn: 'MRN1', firstName: 'Test', lastName: 'Patient' }];
  if (path.startsWith('/billing/charges')) return method === 'POST' ? {} : [];
  if (path.startsWith('/billing/invoices')) return method === 'POST' ? invoiceDetail : [];
  if (path.startsWith('/billing/tariffs')) return [];
  return {};
}

async function selectPatient(container: HTMLElement) {
  await typeInto(container, 'Find patient', 'Test');
  await clickButton(container, 'Search');
  await flush();
  const button = Array.from(container.querySelectorAll('button')).find((entry) => entry.textContent?.includes('Test Patient'));
  await act(async () => {
    button?.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));
  });
}

describe('BillingPage write forms', () => {
  it('sends the charge reason and the invoice discount reason, and renders invoice lines', async () => {
    const api = fixtureApi(respond);
    fixture.apiFetch = api.apiFetch;
    const mounted = mount(<BillingPage />);
    await flush();

    await selectPatient(mounted.container);
    await clickButton(mounted.container, 'New charge');
    await typeInto(document.body, 'Charge name', 'Consult');
    await typeInto(document.body, 'Quantity', '1');
    await typeInto(document.body, 'Unit price (₹)', '100');
    await typeInto(document.body, 'Reason', 'manual entry');
    await clickButton(document.body, 'Post charge');
    await flush();
    const chargeCall = api.calls.find((call) => call.path === '/billing/charges' && call.options?.method === 'POST');
    expect(JSON.parse(String(chargeCall?.options?.body)).reason).toBe('manual entry');

    await clickButton(mounted.container, 'Invoices');
    await flush();
    await selectPatient(mounted.container);
    await clickButton(mounted.container, 'New invoice');
    await typeInto(document.body, 'Discount (₹)', '10');
    await typeInto(document.body, 'Discount reason', 'loyalty');
    await clickButton(document.body, 'Create invoice');
    await flush();
    await flush();
    const invoiceCall = api.calls.find((call) => call.path === '/billing/invoices' && call.options?.method === 'POST');
    const invoiceBody = JSON.parse(String(invoiceCall?.options?.body));
    expect(invoiceBody.discountQar).toBe(10);
    expect(invoiceBody.discountReason).toBe('loyalty');
    expect(textIncludes(document.body, 'Consult')).toBe(true);
    mounted.unmount();
  });
});
