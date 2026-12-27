import { describe, expect, it } from 'vitest';
import { ChargeEngineWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';
import { selectPickerOption } from '../frontdesk/picker-test-helper';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path.startsWith('/patients')) {
    return [{ id: '11111111-1111-1111-1111-111111111111', mrn: 'MRN-1001', firstName: 'Asha', lastName: 'Rao' }];
  }
  if (path === '/charge-engine/event-types' && method === 'GET') {
    return [
      {
        id: 'et1',
        eventCode: 'CONSULT',
        name: 'OPD consultation',
        defaultPriceInr: 500,
        taxPct: 0,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/charge-engine/event-types' && method === 'POST') return { id: 'et2' };
  if (path === '/charge-engine/events' && method === 'GET') {
    return [
      {
        id: 'ev1',
        patientId: '11111111-1111-1111-1111-111111111111',
        encounterId: null,
        eventCode: 'CONSULT',
        sourceRef: 'OPD-1',
        quantity: 2,
        unitPriceInr: 500,
        totalInr: 1000,
        status: 'CAPTURED',
        capturedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/charge-engine/events' && method === 'POST') return { id: 'ev2' };
  if (path === '/charge-engine/postings') return [];
  if (path === '/charge-engine/reversals') return [];
  if (path === '/charge-engine/charge-rules') return [];
  if (path === '/charge-engine/reconciliation') {
    return [
      {
        id: 'rec1',
        businessDate: '2026-01-01',
        totalChargesInr: 1000,
        totalBilledInr: 900,
        varianceInr: 100,
        status: 'VARIANCE',
        reconciledAt: null,
      },
    ];
  }
  if (path === '/charge-engine/summary') {
    return {
      activeEventTypes: 1,
      capturedEvents: 1,
      postedEvents: 0,
      reversedEvents: 0,
      postedPostings: 0,
      failedPostings: 0,
      postedReversals: 0,
      activeRules: 0,
      openReconciliations: 0,
      varianceReconciliations: 1,
    };
  }
  return {};
}

describe('ChargeEngineWorkspace', () => {
  it('renders summary, event types, charge events and reconciliation', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ChargeEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Charge Capture Engine')).toBe(true);
    expect(textIncludes(mounted.container, 'Active event types')).toBe(true);
    expect(textIncludes(mounted.container, 'OPD consultation')).toBe(true);
    await clickButton(mounted.container, 'Charge events');
    await flush();
    expect(textIncludes(mounted.container, 'OPD-1')).toBe(true);
    await clickButton(mounted.container, 'Reconciliation');
    await flush();
    expect(textIncludes(mounted.container, '2026-01-01')).toBe(true);
    mounted.unmount();
  });

  it('captures a charge event', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ChargeEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await clickButton(mounted.container, 'Charge events');
    await flush();

    await selectPickerOption(mounted.container, 'Charge patient', 'Asha', 'Asha Rao');
    await typeInto(mounted.container, 'Charge event code', 'CONSULT');
    await typeInto(mounted.container, 'Source reference', 'OPD-2');
    await typeInto(mounted.container, 'Quantity', '3');
    await typeInto(mounted.container, 'Unit price (INR)', '250');
    await clickButton(mounted.container, 'Capture charge');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/charge-engine/events' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      eventCode: 'CONSULT',
      sourceRef: 'OPD-2',
      quantity: 3,
      unitPriceInr: 250,
    });
    mounted.unmount();
  });

  it('posts a captured charge event', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ChargeEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await clickButton(mounted.container, 'Charge events');
    await flush();
    await clickButton(mounted.container, 'Mark posted');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/charge-engine/events/ev1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'POSTED' });
    mounted.unmount();
  });
});
