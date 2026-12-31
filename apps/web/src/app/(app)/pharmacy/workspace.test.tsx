import { act } from 'react';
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
  it('humanizes stock expiry status and retries after a stock load error', async () => {
    let fail = true;
    const api = fixtureApi((path) => {
      if (path.startsWith('/pharmacy/stock/expiry-alerts')) return { windowDays: 30, expired: [], nearExpiry: [] };
      if (path.startsWith('/pharmacy/stock')) {
        if (fail) throw new Error('STOCK_DOWN');
        return [
          {
            id: 's1',
            drugId: 'd1',
            drugName: 'Paracetamol',
            drugCode: 'PARA-500',
            batchNumber: 'B1',
            expiryDate: '2027-01-01',
            daysToExpiry: 200,
            expiryStatus: 'NEAR_EXPIRY',
            quantityOnHand: 20,
            reorderLevel: 5,
            unitPrice: 2,
            location: 'Main',
            schedule: 'OTC',
            isActive: true,
          },
        ];
      }
      return fixtures(path);
    });
    const mounted = mount(<PharmacyWorkspace apiFetch={api.apiFetch} />);
    await clickButton(mounted.container, 'Stock');
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'STOCK_DOWN')).toBe(true);
    fail = false;
    await clickButton(mounted.container, 'Retry');
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Near Expiry')).toBe(true);
    expect(textIncludes(mounted.container, 'NEAR_EXPIRY')).toBe(false);
    mounted.unmount();
  });

  it('shows stock batches and opens the adjust form', async () => {
    const api = fixtureApi(fixtures);
    const mounted = mount(<PharmacyWorkspace apiFetch={api.apiFetch} />);
    await flush();
    await flush();
    await clickButton(mounted.container, 'Stock');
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

  it('opens on Dispensing and shows the billing result after a prescription dispense', async () => {
    const api = fixtureApi((path, options) => {
      const method = (options?.method ?? 'GET').toUpperCase();
      if (path === '/pharmacy/dispensations' && method === 'POST') {
        return { totalPrice: 40, billed: true, chargeId: 'ch1', invoiceId: 'inv1' };
      }
      if (path === '/patients?query=Asha') return [{ id: 'p1', firstName: 'Asha', lastName: 'Rao', mrn: 'MRN-1' }];
      if (path.startsWith('/pharmacy/stock?search=Para')) {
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
      return fixtures(path);
    });
    const mounted = mount(<PharmacyWorkspace apiFetch={api.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Dispensing')).toBe(true);

    await typeInto(mounted.container, 'Find patient', 'Asha');
    await clickButton(mounted.container, 'Search');
    await flush();
    const patientButton = Array.from(mounted.container.querySelectorAll('button')).find((entry) =>
      entry.textContent?.includes('Asha Rao'),
    );
    await act(async () => {
      patientButton?.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));
    });
    await flush();
    await typeInto(mounted.container, 'Drug lookup', 'Para');
    const searchButtons = Array.from(mounted.container.querySelectorAll('button')).filter(
      (entry) => entry.textContent?.trim() === 'Search',
    );
    await act(async () => {
      searchButtons[searchButtons.length - 1]?.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));
    });
    await flush();
    const drugButton = Array.from(mounted.container.querySelectorAll('button')).find((entry) =>
      entry.textContent?.includes('Paracetamol'),
    );
    await act(async () => {
      drugButton?.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));
    });
    await flush();
    await typeInto(mounted.container, 'Quantity', '20');
    await clickButton(mounted.container, 'Dispense');
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'invoice inv1')).toBe(true);
    const billingLink = Array.from(mounted.container.querySelectorAll('a')).find((entry) =>
      entry.getAttribute('href')?.includes('/billing?patientId=p1&invoiceId=inv1'),
    );
    expect(billingLink).toBeTruthy();
    mounted.unmount();
  });
});
