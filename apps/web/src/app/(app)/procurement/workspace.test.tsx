import { describe, expect, it } from 'vitest';
import { ProcurementWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path === '/ops/procurement/requisitions') {
    return [
      {
        id: 'r1',
        number: 'PR-000001',
        department: 'Theatre',
        status: 'APPROVED',
        notes: null,
        lines: [{ itemCode: 'GLOVE', itemName: 'Sterile gloves', quantity: 10, unitPriceInr: 5, drugId: null }],
        totalInr: 50,
      },
    ];
  }
  if (path === '/ops/procurement/orders') return [];
  if (path === '/ops/procurement/receipts') return [];
  if (path === '/ops/procurement/vendors') return [{ id: 'v1', code: 'V1', name: 'Acme Medical', contactPerson: null, phone: null, email: null, taxId: null, isActive: true }];
  if (path === '/ops/procurement/vendor-payments') return [];
  if (path === '/ops/procurement/stock') return [];
  if (path.startsWith('/master-data/drugs')) return [];
  return {};
}

describe('ProcurementWorkspace', () => {
  it('renders requisitions and submits a new requisition', async () => {
    const api = fixtureApi(fixtures);
    const mounted = mount(<ProcurementWorkspace apiFetch={api.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'PR-000001')).toBe(true);
    expect(textIncludes(mounted.container, 'Approved')).toBe(true);

    await clickButton(mounted.container, 'New requisition');
    await typeInto(document.body, 'Department', 'Pharmacy');
    await typeInto(document.body, 'Item code', 'PARA-500');
    await typeInto(document.body, 'Item name', 'Paracetamol');
    await typeInto(document.body, 'Quantity', '20');
    await typeInto(document.body, 'Unit price (INR)', '2.5');
    await clickButton(document.body, 'Create requisition');
    await flush();
    const call = api.calls.find((entry) => entry.path === '/ops/procurement/requisitions' && entry.options?.method === 'POST');
    const body = JSON.parse(String(call?.options?.body));
    expect(body.department).toBe('Pharmacy');
    expect(body.lines[0].itemCode).toBe('PARA-500');
    expect(body.lines[0].quantity).toBe(20);
    mounted.unmount();
  });
});
