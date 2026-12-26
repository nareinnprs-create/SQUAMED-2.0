import { describe, expect, it } from 'vitest';
import { FinanceDepthWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/finance-depth/gl-accounts' && method === 'GET') {
    return [
      {
        id: 'gl1',
        accountCode: '1001',
        accountName: 'Cash',
        accountType: 'ASSET',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/finance-depth/gl-accounts' && method === 'POST') return { id: 'gl2' };
  if (path === '/finance-depth/journals') {
    return [
      {
        id: 'jr1',
        journalNo: 'JV-001',
        journalDate: '2026-04-01',
        narration: 'Opening entry',
        totalDebitInr: 1000,
        totalCreditInr: 1000,
        status: 'DRAFT',
        postedBy: null,
        postedAt: null,
      },
    ];
  }
  if (path === '/finance-depth/ap-invoices') {
    return [
      {
        id: 'ap1',
        vendorName: 'MedSupply',
        invoiceNo: 'AP-100',
        invoiceDate: '2026-04-02',
        amountInr: 5000,
        gstInr: 900,
        status: 'OPEN',
        paidAt: null,
      },
    ];
  }
  if (path === '/finance-depth/ar-invoices') return [];
  if (path === '/finance-depth/budgets') return [];
  if (path === '/finance-depth/fixed-assets') return [];
  if (path === '/finance-depth/bank-recon') return [];
  if (path === '/finance-depth/period-close') {
    return [{ id: 'pc1', period: '2026-04', status: 'OPEN', closedAt: null }];
  }
  if (path === '/finance-depth/mis-reports') return [];
  if (path === '/finance-depth/summary') {
    return {
      activeGlAccounts: 1,
      draftJournals: 1,
      postedJournals: 0,
      openApInvoices: 1,
      openApInr: 5000,
      openArInvoices: 0,
      openArInr: 0,
      activeBudgets: 0,
      activeAssets: 0,
      openBankRecons: 0,
      bankVariances: 0,
      openPeriods: 1,
      draftMisReports: 0,
    };
  }
  return {};
}

describe('FinanceDepthWorkspace', () => {
  it('renders summary, GL accounts, journals and AP invoices', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<FinanceDepthWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active GL accounts')).toBe(true);
    expect(textIncludes(mounted.container, 'Open AP invoices')).toBe(true);
    expect(textIncludes(mounted.container, '1001')).toBe(true);
    expect(textIncludes(mounted.container, 'Cash')).toBe(true);
    await clickButton(mounted.container, 'Journals');
    await flush();
    expect(textIncludes(mounted.container, 'JV-001')).toBe(true);
    await clickButton(mounted.container, 'AP');
    await flush();
    expect(textIncludes(mounted.container, 'MedSupply')).toBe(true);
    await clickButton(mounted.container, 'Period close');
    await flush();
    expect(textIncludes(mounted.container, 'Close period')).toBe(true);
    mounted.unmount();
  });

  it('creates a GL account', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<FinanceDepthWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Account code', '2001');
    await typeInto(mounted.container, 'Account name', 'Accounts Payable');
    await clickButton(mounted.container, 'Create GL account');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/finance-depth/gl-accounts' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      accountCode: '2001',
      accountName: 'Accounts Payable',
      accountType: 'ASSET',
    });
    mounted.unmount();
  });
});
