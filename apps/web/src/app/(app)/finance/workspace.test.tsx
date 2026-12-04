import { describe, expect, it } from 'vitest';
import { FinanceWorkspace } from './workspace';
import { fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path.includes('/reports/trial-balance')) return [{ accountCode: '1000', debitQar: 25000, creditQar: 0 }];
  if (path.includes('/reports/pnl')) return { revenue: 25000, expenses: 0, net: 25000 };
  if (path.includes('/reports/balance-sheet')) return { assets: 25000, liabilities: 0 };
  if (path.includes('/reports/ar-aging')) return [];
  if (path === '/finance/ap/invoices') return [{ id: 'ap1', vendorName: 'Gulf Medical Supplies', amountQar: 12500 }];
  if (path === '/finance/closes') return [];
  if (path === '/finance/gst') return [];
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
});
