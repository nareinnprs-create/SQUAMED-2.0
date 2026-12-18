import { describe, expect, it } from 'vitest';
import { FinanceWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path.includes('/reports/trial-balance')) return [{ accountCode: '1000', debitInr: 25000, creditInr: 0 }];
  if (path.includes('/reports/pnl')) return { revenue: 25000, expenses: 0, net: 25000 };
  if (path.includes('/reports/balance-sheet')) return { assets: 25000, liabilities: 0 };
  if (path.includes('/reports/ar-aging')) return [];
  if (path === '/finance/ap/invoices' && method === 'GET') {
    return [{ id: 'ap1', vendorName: 'Gulf Medical Supplies', number: 'AP-1', status: 'OPEN', amountInr: 12500 }];
  }
  if (path === '/finance/ap/invoices' && method === 'POST') return { id: 'ap2', number: 'AP-2' };
  if (path.startsWith('/finance/ap/invoices/') && path.endsWith('/pay')) return { id: 'ap1', status: 'PARTIAL' };
  if (path.startsWith('/finance/journals') && method === 'GET') return [];
  if (path === '/finance/journals' && method === 'POST') return { id: 'j1' };
  if (path === '/finance/accounts') return [{ code: '1000', name: 'Cash & bank' }, { code: '4000', name: 'Patient revenue' }];
  if (path === '/finance/cost-centres') return [{ code: 'THEATRE', name: 'Theatre' }];
  if (path === '/finance/fx-rates' && method === 'GET') return [];
  if (path === '/finance/fx-rates' && method === 'POST') return { baseCurrency: 'USD', quoteCurrency: 'INR', rate: 83.5 };
  if (path === '/finance/fx-revaluation' && method === 'POST') return { netDelta: 10, baseCurrency: 'INR', lines: [{ documentRef: 'abcd1234', currency: 'USD', delta: 10 }] };
  if (path === '/finance/closes') return [];
  if (path === '/finance/gst') return [];
  if (path.includes('/finance/gst/') && path.endsWith('/generate')) return { period: '2026-12', status: 'DRAFT' };
  if (path.includes('/finance/gst/') && path.endsWith('/file')) return { period: '2026-12', status: 'FILED' };
  if (path.includes('/finance/gst/') && (path.endsWith('/summary') || path.endsWith('/export'))) {
    return {
      period: '2026-12',
      gstin: '27AABCS1429B1Z1',
      outward: [{ hsnCode: '3004', taxCategory: 'GOODS_GST_5', ratePct: 5, taxableValue: 1000, tax: 50 }],
      inward: [{ invoiceNumber: 'AP-1', vendorName: 'Gulf Medical Supplies', vendorGstin: '27VEND', taxableValue: 900, tax: 45 }],
      totals: { outwardTax: 50, inwardTax: 45, netTax: 5 },
    };
  }
  return {};
}

describe('FinanceWorkspace', () => {
  it('shows the trial balance and the payable', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<FinanceWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, '1000')).toBe(true);
    expect(textIncludes(mounted.container, 'Gulf Medical Supplies')).toBe(true);
    mounted.unmount();
  });

  it('records AP invoices/payments, posts journals, runs GST and FX forms', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<FinanceWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Vendor', 'Vendor A');
    await typeInto(mounted.container, 'Invoice number', 'AP-2');
    await typeInto(mounted.container, 'Amount (₹)', '1000');
    await typeInto(mounted.container, 'Vendor GSTIN', '27VEND123');
    await typeInto(mounted.container, 'Taxable (₹)', '900');
    await typeInto(mounted.container, 'GST (₹)', '50');
    await clickButton(mounted.container, 'Add AP invoice');
    await flush();
    const apCall = fixture.calls.find((call) => call.path === '/finance/ap/invoices' && call.options?.method === 'POST');
    expect(JSON.parse(String(apCall?.options?.body))).toMatchObject({
      vendorName: 'Vendor A',
      number: 'AP-2',
      amountInr: 1000,
      vendorGstin: '27VEND123',
      taxableValueInr: 900,
      taxInr: 50,
    });

    await chooseOption(mounted.container, 'AP invoice', 'ap1');
    await typeInto(mounted.container, 'Pay amount (₹)', '500');
    await clickButton(mounted.container, 'Pay AP invoice');
    await flush();
    const payCall = fixture.calls.find((call) => call.path === '/finance/ap/invoices/ap1/pay' && call.options?.method === 'POST');
    expect(JSON.parse(String(payCall?.options?.body))).toMatchObject({ amountInr: 500, method: 'bank' });

    await chooseOption(mounted.container, 'Account 1', '1000');
    await typeInto(mounted.container, 'Line 1 debit (₹)', '100');
    await chooseOption(mounted.container, 'Account 2', '4000');
    await typeInto(mounted.container, 'Line 2 credit (₹)', '100');
    await typeInto(mounted.container, 'Description', 'Manual adjustment');
    await clickButton(mounted.container, 'Post journal');
    await flush();
    const journalCall = fixture.calls.find((call) => call.path === '/finance/journals' && call.options?.method === 'POST');
    const journalBody = JSON.parse(String(journalCall?.options?.body));
    expect(journalBody.description).toBe('Manual adjustment');
    expect(journalBody.lines).toHaveLength(2);
    expect(journalBody.lines[0].debitInr).toBe(100);
    expect(journalBody.lines[1].creditInr).toBe(100);

    await clickButton(mounted.container, 'Generate GST return');
    await flush();
    expect(fixture.calls.some((call) => call.path.endsWith('/generate') && call.options?.method === 'POST')).toBe(true);
    await clickButton(mounted.container, 'Load GST summary');
    await flush();
    expect(textIncludes(mounted.container, '3004')).toBe(true);
    expect(textIncludes(mounted.container, '27VEND')).toBe(true);
    await clickButton(mounted.container, 'Export JSON');
    await flush();
    expect(fixture.calls.some((call) => call.path.endsWith('/export'))).toBe(true);

    await typeInto(mounted.container, 'Rate', '83.5');
    await clickButton(mounted.container, 'Save FX rate');
    await flush();
    const rateCall = fixture.calls.find((call) => call.path === '/finance/fx-rates' && call.options?.method === 'POST');
    expect(JSON.parse(String(rateCall?.options?.body))).toMatchObject({ baseCurrency: 'USD', quoteCurrency: 'INR', rate: 83.5 });

    await clickButton(mounted.container, 'Run FX revaluation');
    await flush();
    const revalCall = fixture.calls.find((call) => call.path === '/finance/fx-revaluation' && call.options?.method === 'POST');
    expect(JSON.parse(String(revalCall?.options?.body)).asOf).toBeTruthy();
    expect(textIncludes(mounted.container, '10')).toBe(true);

    mounted.unmount();
  }, 20000);
});
