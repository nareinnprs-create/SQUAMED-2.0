import { describe, expect, it } from 'vitest';
import { FinanceExtWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/finance-ext/gl-lines' && method === 'GET') {
    return [
      {
        id: 'gl1',
        journalId: null,
        accountCode: '4000-REV',
        debitInr: 0,
        creditInr: 5000,
        narration: 'OPD revenue',
        status: 'POSTED',
        postedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/finance-ext/gl-lines' && method === 'POST') return { id: 'gl2' };
  if (path === '/finance-ext/gl-lines/gl1/status' && method === 'PATCH') return { id: 'gl1', status: 'REVERSED' };
  if (path === '/finance-ext/cost-centers') return [];
  if (path === '/finance-ext/budget-variances') return [];
  if (path === '/finance-ext/depreciation') return [];
  if (path === '/finance-ext/bank-lines') return [];
  if (path === '/finance-ext/tax-filings') {
    return [
      {
        id: 'tax1',
        filingType: 'GST',
        period: '2026-01',
        taxInr: 12000,
        status: 'PENDING',
        filedAt: null,
        referenceNo: null,
      },
    ];
  }
  if (path === '/finance-ext/tds-returns') return [];
  if (path === '/finance-ext/mis-packs') return [];
  if (path === '/finance-ext/summary') {
    return {
      postedGlLines: 1,
      activeCostCenters: 2,
      openBudgetVariances: 3,
      draftDepreciation: 1,
      unmatchedBankLines: 4,
      pendingTaxFilings: 1,
      pendingTdsReturns: 0,
      publishedMisPacks: 1,
    };
  }
  return {};
}

describe('FinanceExtWorkspace', () => {
  it('renders summary, GL lines and tax filings', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<FinanceExtWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Finance Extension & Tax')).toBe(true);
    expect(textIncludes(mounted.container, 'Posted GL lines')).toBe(true);
    expect(textIncludes(mounted.container, '4000-REV')).toBe(true);
    await clickButton(mounted.container, 'Tax filings');
    await flush();
    expect(textIncludes(mounted.container, '2026-01')).toBe(true);
    expect(textIncludes(mounted.container, 'PENDING')).toBe(true);
    mounted.unmount();
  });

  it('posts a GL line', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<FinanceExtWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'GL account code', '5000-EXP');
    await typeInto(mounted.container, 'GL debit (INR)', '1500');
    await typeInto(mounted.container, 'GL narration', 'Supplies');
    await clickButton(mounted.container, 'Post GL line');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/finance-ext/gl-lines' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      accountCode: '5000-EXP',
      debitInr: 1500,
      creditInr: 0,
      narration: 'Supplies',
    });
    mounted.unmount();
  });

  it('reverses a posted GL line', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<FinanceExtWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Reverse');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/finance-ext/gl-lines/gl1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'REVERSED' });
    mounted.unmount();
  });
});
