import { describe, expect, it } from 'vitest';
import { CpoeWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const PATIENT_ID = '11111111-1111-1111-1111-111111111111';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/cpoe-ops/order-sets' && method === 'GET') {
    return [
      {
        id: 'os1',
        code: 'SEPSIS',
        name: 'Sepsis bundle',
        specialty: 'Critical Care',
        description: null,
        active: true,
      },
    ];
  }
  if (path === '/cpoe-ops/order-sets' && method === 'POST') return { id: 'os2' };
  if (path === '/cpoe-ops/order-sets/os1/items') return [];
  if (path === '/cpoe-ops/orders' && method === 'GET') {
    return [
      {
        id: 'ord1',
        patientId: PATIENT_ID,
        orderSetId: null,
        orderType: 'DRUG',
        itemName: 'Ceftriaxone 1g',
        dose: '1g',
        route: 'IV',
        frequency: 'OD',
        priority: 'STAT',
        status: 'ORDERED',
        allergyChecked: true,
        renalChecked: false,
        paediatricChecked: false,
        overrideReason: null,
        orderedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/cpoe-ops/orders' && method === 'POST') return { id: 'ord2' };
  if (path === '/cpoe-ops/emar' && method === 'GET') {
    return [
      {
        id: 'em1',
        cpoeOrderId: 'ord1',
        patientId: PATIENT_ID,
        administeredBy: null,
        administeredAt: null,
        dose: '1g',
        route: 'IV',
        status: 'DUE',
        barcodeVerified: false,
        witnessId: null,
        notes: null,
      },
    ];
  }
  if (path === '/cpoe-ops/emar' && method === 'POST') return { id: 'em2' };
  if (path === '/cpoe-ops/bcma' && method === 'GET') {
    return [
      {
        id: 'sc1',
        patientId: PATIENT_ID,
        emarAdministrationId: 'em1',
        wristbandCode: 'WRONG',
        drugBarcode: '',
        result: 'MISMATCH',
        scannedBy: null,
        scannedAt: '2026-01-01T10:05:00Z',
      },
    ];
  }
  if (path === '/cpoe-ops/bcma/scan') return { id: 'sc2', result: 'MATCH' };
  if (path === '/cpoe-ops/critical-results' && method === 'GET') {
    return [
      {
        id: 'cr1',
        patientId: PATIENT_ID,
        orderType: 'LAB',
        resultSummary: 'Potassium 7.1 mmol/L',
        criticalValue: '7.1',
        status: 'OPEN',
        acknowledgedBy: null,
        acknowledgedAt: null,
        readBackBy: null,
        escalatedTo: null,
        escalatedAt: null,
      },
    ];
  }
  if (path === '/cpoe-ops/critical-results' && method === 'POST') return { id: 'cr2' };
  if (path === '/cpoe-ops/summary') {
    return {
      orderSets: 1,
      activeOrderSets: 1,
      activeOrders: 1,
      completedOrders: 0,
      emarDue: 1,
      emarAdministered: 0,
      bcmaMismatches: 1,
      openCriticalResults: 1,
      escalatedCriticalResults: 0,
    };
  }
  return {};
}

describe('CpoeWorkspace', () => {
  it('renders summary, order sets and orders', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<CpoeWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Open critical results')).toBe(true);
    expect(textIncludes(mounted.container, 'BCMA mismatches')).toBe(true);
    expect(textIncludes(mounted.container, 'Sepsis bundle')).toBe(true);
    await clickButton(mounted.container, 'Orders');
    await flush();
    expect(textIncludes(mounted.container, 'Ceftriaxone 1g')).toBe(true);
    mounted.unmount();
  });

  it('places a CPOE order', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<CpoeWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await clickButton(mounted.container, 'Orders');
    await flush();

    await typeInto(mounted.container, 'Order patient ID', PATIENT_ID);
    await typeInto(mounted.container, 'Order item name', 'Paracetamol 500mg');
    await typeInto(mounted.container, 'Order dose', '500mg');
    await clickButton(mounted.container, 'Place order');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/cpoe-ops/orders' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: PATIENT_ID,
      orderType: 'DRUG',
      itemName: 'Paracetamol 500mg',
      dose: '500mg',
      priority: 'ROUTINE',
    });
    mounted.unmount();
  });

  it('acknowledges a critical result with read-back', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<CpoeWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await clickButton(mounted.container, 'Critical results');
    await flush();
    expect(textIncludes(mounted.container, 'Potassium 7.1 mmol/L')).toBe(true);

    await typeInto(mounted.container, 'Read-back by', '22222222-2222-2222-2222-222222222222');
    await clickButton(mounted.container, 'Acknowledge');
    await flush();

    const call = fixture.calls.find(
      (c) => c.path === '/cpoe-ops/critical-results/cr1/acknowledge' && c.options?.method === 'POST',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      readBackBy: '22222222-2222-2222-2222-222222222222',
    });
    mounted.unmount();
  });
});
