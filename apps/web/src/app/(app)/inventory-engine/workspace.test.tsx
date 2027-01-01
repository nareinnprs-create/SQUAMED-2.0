import { describe, expect, it } from 'vitest';
import { InventoryEngineWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/inventory-engine/stock-items' && method === 'GET') {
    return [
      {
        id: 'st1',
        itemCode: 'PARA-500',
        itemName: 'Paracetamol 500mg',
        location: 'Main Store',
        batchNo: 'B-101',
        expiryDate: '2027-03-31',
        quantity: 120,
        reorderLevel: 50,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/inventory-engine/stock-items' && method === 'POST') return { id: 'st2' };
  if (path.startsWith('/inventory-engine/stock-items/') && method === 'PATCH') return { id: 'st1', status: 'QUARANTINED' };
  if (path === '/inventory-engine/fefo-runs' && method === 'GET') {
    return [
      {
        id: 'run1',
        requestRef: 'REQ-001',
        itemCode: 'PARA-500',
        requestedQty: 40,
        allocatedQty: 40,
        status: 'COMPLETED',
        ranAt: '2026-01-02T10:00:00Z',
      },
    ];
  }
  if (path === '/inventory-engine/fefo-runs' && method === 'POST') return { id: 'run2' };
  if (path === '/inventory-engine/fefo-lines') {
    return [
      {
        id: 'ln1',
        runId: 'run1',
        stockItemId: 'st1',
        batchNo: 'B-101',
        expiryDate: '2027-03-31',
        qty: 40,
        status: 'ALLOCATED',
      },
    ];
  }
  if (path === '/inventory-engine/reorder-suggestions' && method === 'GET') {
    return [
      {
        id: 'ro1',
        itemCode: 'PARA-500',
        location: 'Main Store',
        currentQty: 20,
        reorderLevel: 50,
        suggestedQty: 30,
        status: 'OPEN',
      },
    ];
  }
  if (path === '/inventory-engine/reorder-suggestions' && method === 'POST') return { id: 'ro2' };
  if (path.startsWith('/inventory-engine/reorder-suggestions/') && method === 'PATCH') return { id: 'ro1', status: 'ORDERED' };
  if (path === '/inventory-engine/expiry-quarantine' && method === 'GET') {
    return [
      {
        id: 'q1',
        stockItemId: 'st1',
        itemCode: 'PARA-500',
        expiryDate: '2026-02-01',
        quantity: 10,
        status: 'QUARANTINED',
        actionedBy: null,
        actionedAt: null,
      },
    ];
  }
  if (path === '/inventory-engine/expiry-quarantine' && method === 'POST') return { id: 'q2' };
  if (path.startsWith('/inventory-engine/expiry-quarantine/') && method === 'PATCH') return { id: 'q1', status: 'DISCARDED' };
  if (path === '/inventory-engine/stock-billing-recon' && method === 'GET') {
    return [
      {
        id: 'rc1',
        businessDate: '2026-01-02',
        stockIssuedValueInr: 10000,
        billedValueInr: 9500,
        varianceInr: 500,
        status: 'OPEN',
        reconciledAt: null,
      },
    ];
  }
  if (path === '/inventory-engine/stock-billing-recon' && method === 'POST') return { id: 'rc2' };
  if (path.startsWith('/inventory-engine/stock-billing-recon/') && method === 'PATCH') return { id: 'rc1', status: 'VARIANCE' };
  if (path === '/inventory-engine/summary') {
    return {
      activeStockItems: 1,
      completedFefoRuns: 1,
      shortFefoLines: 0,
      openReorderSuggestions: 1,
      quarantinedItems: 1,
      openRecons: 1,
      varianceRecons: 0,
    };
  }
  return {};
}

describe('InventoryEngineWorkspace', () => {
  it('renders summary, stock items and reorder suggestions', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<InventoryEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active stock items')).toBe(true);
    expect(textIncludes(mounted.container, 'Quarantined items')).toBe(true);
    expect(textIncludes(mounted.container, 'Paracetamol 500mg')).toBe(true);
    await clickButton(mounted.container, 'Reorder suggestions');
    await flush();
    expect(textIncludes(mounted.container, 'PARA-500')).toBe(true);
    expect(textIncludes(mounted.container, '30')).toBe(true);
    mounted.unmount();
  });

  it('creates a stock item', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<InventoryEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Item code', 'AMOX-250');
    await typeInto(mounted.container, 'Item name', 'Amoxicillin 250mg');
    await typeInto(mounted.container, 'Location', 'Ward Store');
    await typeInto(mounted.container, 'Quantity', '60');
    await clickButton(mounted.container, 'Create stock item');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/inventory-engine/stock-items' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      itemCode: 'AMOX-250',
      itemName: 'Amoxicillin 250mg',
      location: 'Ward Store',
      quantity: 60,
    });
    mounted.unmount();
  });

  it('marks a reorder suggestion as ordered', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<InventoryEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Reorder suggestions');
    await flush();
    await clickButton(mounted.container, 'Mark ordered');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/inventory-engine/reorder-suggestions/ro1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'ORDERED' });
    mounted.unmount();
  });

  it('shows a loading skeleton, retries after errors and humanizes statuses', async () => {
    let fail = true;
    const api = fixtureApi((path, options) => {
      if (path === '/inventory-engine/stock-items' && (options?.method ?? 'GET') === 'GET' && fail) {
        throw new Error('STOCK_DOWN');
      }
      return fixtures(path, options);
    });
    const mounted = mount(<InventoryEngineWorkspace apiFetch={api.apiFetch} />);
    expect(mounted.container.querySelector('[aria-busy="true"]')).toBeTruthy();
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'STOCK_DOWN')).toBe(true);
    fail = false;
    await clickButton(mounted.container, 'Retry');
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Paracetamol 500mg')).toBe(true);
    expect(textIncludes(mounted.container, 'Active')).toBe(true);
    expect(textIncludes(mounted.container, 'ACTIVE')).toBe(false);
    mounted.unmount();
  });
});
