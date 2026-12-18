import { describe, expect, it } from 'vitest';
import { PharmacyWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path.startsWith('/pharmacy/stock/expiry-alerts')) {
    return { windowDays: 30, expired: [], nearExpiry: [] };
  }
  if (path.startsWith('/pharmacy/stock')) {
    return [
      {
        id: 's1',
        drugId: 'd1',
        drugName: 'Paracetamol',
        drugCode: 'PARA-500',
        batchNumber: 'B1',
        expiryDate: '2027-01-01',
        daysToExpiry: 200,
        expiryStatus: 'OK',
        quantityOnHand: 20,
        reorderLevel: 5,
        unitPrice: 2,
        location: 'Main',
        schedule: 'OTC',
        isActive: true,
      },
    ];
  }
  if (path === '/master-data/drugs?size=200&active=true') return [{ id: 'd1', code: 'PARA-500', name: 'Paracetamol', isControlled: false, schedule: 'OTC' }];
  if (path === '/pharmacy/authorizers') return [{ id: 'u1', displayName: 'Mona Pharmacist', email: 'pharmacy@demo.squamed.local' }];
  if (path === '/pharmacy/indents') return [];
  if (path === '/pharmacy/purchase-orders') return [];
  if (path.startsWith('/pharmacy/controlled-register')) return [];
  if (path.startsWith('/pharmacy/dispensing-register')) return [];
  if (path.startsWith('/pharmacy/dispensations')) return [];
  return {};
}

describe('PharmacyWorkspace', () => {
  it('shows stock batches and opens the adjust form', async () => {
    const api = fixtureApi(fixtures);
    const mounted = mount(<PharmacyWorkspace apiFetch={api.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Paracetamol')).toBe(true);
    expect(textIncludes(mounted.container, 'B1')).toBe(true);

    await clickButton(mounted.container, 'Adjust');
    await typeInto(document.body, 'Quantity change', '-2');
    await typeInto(document.body, 'Reason', 'damaged');
    await clickButton(document.body, 'Save adjustment');
    await flush();
    const call = api.calls.find((entry) => entry.path === '/pharmacy/stock/s1/adjust' && entry.options?.method === 'POST');
    const body = JSON.parse(String(call?.options?.body));
    expect(body.quantityDelta).toBe(-2);
    expect(body.reason).toBe('damaged');
    mounted.unmount();
  });
});
