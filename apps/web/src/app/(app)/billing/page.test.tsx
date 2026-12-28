import { act } from 'react';
import { describe, expect, it, vi } from 'vitest';
import BillingPage from './page';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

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
    subtotalInr: 100,
    totalInr: 90,
    amountPaidInr: 0,
    amountDueInr: 90,
    status: 'unpaid',
    issuedAt: null,
  },
  lines: [{ description: 'Consult', quantity: 1, unitPriceInr: 100, totalInr: 100 }],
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
    expect(invoiceBody.discountInr).toBe(10);
    expect(invoiceBody.discountReason).toBe('loyalty');
    expect(textIncludes(document.body, 'Consult')).toBe(true);
    mounted.unmount();
  });

  it('records UPI payments, partial refunds, credit notes, e-invoice sandbox and tariff HSN', async () => {
    const detail = {
      ...invoiceDetail,
      invoice: { ...invoiceDetail.invoice, id: 'i1', eInvoiceRequired: true },
      payments: [{ id: 'pay1', method: 'cash', amountInr: 100, reference: null, status: 'completed' }],
      taxLines: [{ hsnCode: '3004', taxCategory: 'GOODS_GST_5', taxableInr: 100, ratePct: 5, taxInr: 5, isExempt: false }],
      creditNotes: [],
    };
    function respond2(path: string, options?: RequestInit): unknown {
      const method = (options?.method ?? 'GET').toUpperCase();
      if (path.startsWith('/patients?')) return [{ id: 'p1', mrn: 'MRN1', firstName: 'Test', lastName: 'Patient' }];
      if (path.startsWith('/billing/invoices?') && method === 'GET') return [detail.invoice];
      if (path === '/billing/invoices/i1' && method === 'GET') return detail;
      if (path === '/billing/invoices/i1/payments' && method === 'POST') return { id: 'pay2', method: 'upi', amountInr: 50, reference: 'UPI-123' };
      if (path === '/billing/refunds' && method === 'GET') return [{ id: 'r1', paymentId: 'pay1', invoiceId: 'i1', amountInr: 20, reason: 'goodwill', status: 'issued' }];
      if (path === '/billing/payments/pay1/refund' && method === 'POST') return { id: 'r2', paymentId: 'pay1', invoiceId: 'i1', amountInr: 20, reason: 'goodwill', status: 'issued' };
      if (path === '/billing/invoices/i1/credit-notes' && method === 'POST') return { id: 'cn1', noteNumber: 'CN-1', amountInr: 10, reason: 'price correction', status: 'issued' };
      if (path === '/billing/invoices/i1/e-invoice' && method === 'GET') return { Version: '1.1', DocDtls: { No: 'INV-2026-0001' } };
      if (path === '/billing/invoices/i1/e-invoice/send' && method === 'POST') {
        return { id: 'ei1', invoiceId: 'i1', mode: 'sandbox', status: 'SANDBOX_ACKNOWLEDGED', irn: 'IRN1', ackNo: 'ACK1' };
      }
      if (path === '/billing/invoices/i1/e-invoice/submissions' && method === 'GET') {
        return [{ id: 'ei1', invoiceId: 'i1', mode: 'sandbox', status: 'SANDBOX_ACKNOWLEDGED', irn: 'IRN1', ackNo: 'ACK1' }];
      }
      if (path === '/billing/tariffs' && method === 'GET') return [];
      if (path === '/billing/tariffs' && method === 'POST') return { id: 't1' };
      if (path === '/billing/packages') return [];
      return {};
    }
    const api = fixtureApi(respond2);
    fixture.apiFetch = api.apiFetch;
    const mounted = mount(<BillingPage />);
    await flush();
    await clickButton(mounted.container, 'Invoices');
    await flush();
    await selectPatient(mounted.container);
    await clickButton(mounted.container, 'View');
    await flush();
    await flush();

    await chooseOption(document.body, 'Method', 'upi');
    await typeInto(document.body, 'Amount (₹)', '50');
    await typeInto(document.body, 'Payment reference', 'UPI-123');
    await clickButton(document.body, 'Record payment');
    await flush();
    const paymentCall = api.calls.find((call) => call.path === '/billing/invoices/i1/payments' && call.options?.method === 'POST');
    expect(JSON.parse(String(paymentCall?.options?.body))).toMatchObject({ method: 'upi', amountInr: 50, reference: 'UPI-123' });

    await chooseOption(document.body, 'Refund payment', 'pay1');
    await typeInto(document.body, 'Refund amount (₹)', '20');
    await typeInto(document.body, 'Refund reason', 'goodwill');
    await clickButton(document.body, 'Issue refund');
    await flush();
    const refundCall = api.calls.find((call) => call.path === '/billing/payments/pay1/refund' && call.options?.method === 'POST');
    expect(JSON.parse(String(refundCall?.options?.body))).toEqual({ amountInr: 20, reason: 'goodwill' });

    await typeInto(document.body, 'Credit note amount (₹)', '10');
    await typeInto(document.body, 'Credit note reason', 'price correction');
    await clickButton(document.body, 'Issue credit note');
    await flush();
    const creditCall = api.calls.find((call) => call.path === '/billing/invoices/i1/credit-notes' && call.options?.method === 'POST');
    expect(JSON.parse(String(creditCall?.options?.body))).toEqual({ amountInr: 10, reason: 'price correction' });

    await clickButton(document.body, 'Generate e-invoice JSON');
    await flush();
    expect(api.calls.some((call) => call.path === '/billing/invoices/i1/e-invoice')).toBe(true);
    expect(textIncludes(document.body, 'INV-2026-0001')).toBe(true);
    await clickButton(document.body, 'Send to IRP (sandbox)');
    await flush();
    const eInvoiceCall = api.calls.find((call) => call.path === '/billing/invoices/i1/e-invoice/send' && call.options?.method === 'POST');
    expect(JSON.parse(String(eInvoiceCall?.options?.body))).toEqual({ mode: 'sandbox' });
    expect(textIncludes(document.body, 'SANDBOX_ACKNOWLEDGED')).toBe(true);

    await clickButton(mounted.container, 'Tariffs');
    await flush();
    await clickButton(mounted.container, 'Add tariff');
    await typeInto(document.body, 'Code', 'CONS');
    await typeInto(document.body, 'Name', 'Consultation');
    await typeInto(document.body, 'Tariff HSN/SAC', '9993');
    await typeInto(document.body, 'Price (₹)', '500');
    await clickButton(document.body, 'Add');
    await flush();
    const tariffCall = api.calls.find((call) => call.path === '/billing/tariffs' && call.options?.method === 'POST');
    expect(JSON.parse(String(tariffCall?.options?.body))).toMatchObject({ code: 'CONS', hsnCode: '9993', priceInr: 500 });

    mounted.unmount();
  }, 20000);

  it('sends the selected visit and posted charge ids when creating an invoice', async () => {
    function respond3(path: string, options?: RequestInit): unknown {
      const method = (options?.method ?? 'GET').toUpperCase();
      if (path.startsWith('/patients?')) return [{ id: 'p1', mrn: 'MRN1', firstName: 'Test', lastName: 'Patient' }];
      if (path.startsWith('/billing/charges?')) {
        return [
          {
            id: 'c1',
            chargeCode: 'CONS',
            chargeName: 'Consult',
            category: 'OPD',
            quantity: 1,
            unitPriceInr: 100,
            totalInr: 100,
            status: 'posted',
            postedAt: null,
            visitId: 'v1',
          },
        ];
      }
      if (path === '/patient360/p1') {
        return {
          visits: [{ id: 'v1', visitNumber: 'V-1', visitType: 'OPD', status: 'open' }],
          encounters: [],
        };
      }
      if (path === '/encounters/patient-context/p1') return { activeVisitId: 'v1', visitNumber: 'V-1' };
      if (path === '/billing/invoices' && method === 'POST') return invoiceDetail;
      if (path.startsWith('/billing/invoices')) return [];
      return {};
    }
    const api = fixtureApi(respond3);
    fixture.apiFetch = api.apiFetch;
    const mounted = mount(<BillingPage />);
    await flush();
    await clickButton(mounted.container, 'Invoices');
    await flush();
    await selectPatient(mounted.container);
    await clickButton(mounted.container, 'New invoice');
    await flush();
    await chooseOption(document.body, 'Visit / encounter context', 'visit:v1');
    await clickButton(document.body, 'Create invoice');
    await flush();
    const invoiceCall = api.calls.find((call) => call.path === '/billing/invoices' && call.options?.method === 'POST');
    expect(JSON.parse(String(invoiceCall?.options?.body))).toMatchObject({
      patientId: 'p1',
      visitId: 'v1',
      chargeIds: ['c1'],
    });
    mounted.unmount();
  });
});
