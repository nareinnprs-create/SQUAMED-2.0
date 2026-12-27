import { beforeEach, describe, expect, it } from 'vitest';
import { PharmacyCounterWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';
import { useShellStore } from '@/lib/shell-store';
import { selectPickerOption } from '../frontdesk/picker-test-helper';

beforeEach(() => {
  window.localStorage.clear();
  window.sessionStorage.clear();
  useShellStore.setState({ locale: 'en', hospitalId: null, activePatient: null, activeVisit: null });
});

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path.startsWith('/patients')) {
    return [
      {
        id: '11111111-1111-1111-1111-111111111111',
        mrn: 'MRN-1001',
        firstName: 'Asha',
        lastName: 'Rao',
        phone: '9876543210',
      },
    ];
  }
  if (path === '/pharmacy-counter/queue' && method === 'GET') {
    return [
      {
        id: 'q1',
        patientId: '11111111-1111-1111-1111-111111111111',
        prescriptionRef: 'RX-1001',
        priority: 'NORMAL',
        status: 'WAITING',
        queuedAt: '2026-01-01T10:00:00Z',
        calledAt: null,
      },
    ];
  }
  if (path === '/pharmacy-counter/queue' && method === 'POST') return { id: 'q2' };
  if (path === '/pharmacy-counter/items' && method === 'GET') {
    return [
      {
        id: 'i1',
        queueId: 'q1',
        patientId: '11111111-1111-1111-1111-111111111111',
        drugName: 'Paracetamol 500',
        dose: '500mg',
        quantity: 10,
        batchNo: 'B-01',
        expiryDate: '2026-06-30',
        barcode: '8901234567890',
        status: 'PENDING',
      },
    ];
  }
  if (path === '/pharmacy-counter/fefo' && method === 'GET') {
    return [
      {
        id: 'f1',
        dispenseItemId: 'i1',
        batchNo: 'B-01',
        expiryDate: '2026-06-30',
        quantity: 10,
        status: 'ALLOCATED',
      },
    ];
  }
  if (path === '/pharmacy-counter/substitutions' && method === 'GET') {
    return [
      {
        id: 's1',
        dispenseItemId: 'i1',
        originalDrug: 'Crocin',
        genericDrug: 'Paracetamol',
        status: 'SUGGESTED',
        acceptedBy: null,
        acceptedAt: null,
      },
    ];
  }
  if (path === '/pharmacy-counter/labels' && method === 'GET') {
    return [
      {
        id: 'l1',
        queueId: 'q1',
        patientId: '11111111-1111-1111-1111-111111111111',
        labelText: 'Take one tablet twice daily',
        status: 'QUEUED',
        printedAt: null,
      },
    ];
  }
  if (path === '/pharmacy-counter/bills' && method === 'GET') {
    return [
      {
        id: 'b1',
        queueId: 'q1',
        patientId: '11111111-1111-1111-1111-111111111111',
        amountInr: 125.5,
        invoiceRef: null,
        status: 'PENDING',
        billedAt: null,
      },
    ];
  }
  if (path === '/pharmacy-counter/ward-indents' && method === 'GET') {
    return [
      {
        id: 'w1',
        ward: 'ICU',
        itemName: 'Inj Ceftriaxone',
        quantity: 5,
        status: 'REQUESTED',
        fulfilledAt: null,
      },
    ];
  }
  if (path === '/pharmacy-counter/ndps' && method === 'GET') {
    return [
      {
        id: 'n1',
        patientId: null,
        drugName: 'Morphine',
        quantity: 2,
        witnessName: 'Dr Rao',
        status: 'RECORDED',
        dispensedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/pharmacy-counter/summary') {
    return {
      waitingQueue: 2,
      calledQueue: 1,
      pendingItems: 3,
      dispensedItems: 4,
      allocatedFefo: 1,
      suggestedSubstitutions: 1,
      queuedLabels: 1,
      pendingBills: 1,
      requestedWardIndents: 1,
      recordedNdps: 1,
    };
  }
  return {};
}

describe('PharmacyCounterWorkspace', () => {
  it('renders summary, queue panel and NDPS tab', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PharmacyCounterWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Pharmacy Counter Flow')).toBe(true);
    expect(textIncludes(mounted.container, 'Waiting queue')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending bills')).toBe(true);
    expect(textIncludes(mounted.container, 'RX-1001')).toBe(true);
    expect(textIncludes(mounted.container, 'FEFO batch suggestion')).toBe(true);
    expect(textIncludes(mounted.container, 'Crocin')).toBe(true);
    expect(textIncludes(mounted.container, 'Take one tablet twice daily')).toBe(true);

    await clickButton(mounted.container, 'NDPS');
    await flush();
    expect(textIncludes(mounted.container, 'Morphine')).toBe(true);
    expect(textIncludes(mounted.container, 'Dr Rao')).toBe(true);
    mounted.unmount();
  });

  it('creates a queue entry', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PharmacyCounterWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await selectPickerOption(mounted.container, 'Queue patient', 'Asha', 'Asha Rao');
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    await typeInto(mounted.container, 'Prescription ref', 'RX-2002');
    await clickButton(mounted.container, 'Add to queue');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/pharmacy-counter/queue' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      prescriptionRef: 'RX-2002',
      priority: 'NORMAL',
    });
    mounted.unmount();
  });

  it('runs panel actions for call, FEFO consume, substitution accept and bill', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PharmacyCounterWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Call patient');
    await flush();
    let call = fixture.calls.find((c) => c.path === '/pharmacy-counter/queue/q1/status' && c.options?.method === 'PATCH');
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'CALLED' });

    await clickButton(mounted.container, 'Consume');
    await flush();
    call = fixture.calls.find((c) => c.path === '/pharmacy-counter/fefo/f1/status' && c.options?.method === 'PATCH');
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'CONSUMED' });

    await clickButton(mounted.container, 'Accept generic');
    await flush();
    call = fixture.calls.find((c) => c.path === '/pharmacy-counter/substitutions/s1/status' && c.options?.method === 'PATCH');
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'ACCEPTED' });

    await clickButton(mounted.container, 'Bill now');
    await flush();
    call = fixture.calls.find((c) => c.path === '/pharmacy-counter/bills/b1/status' && c.options?.method === 'PATCH');
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'BILLED' });
    mounted.unmount();
  });

  it('records an NDPS dispense log', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PharmacyCounterWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'NDPS');
    await flush();
    await typeInto(mounted.container, 'NDPS drug name', 'Fentanyl');
    await typeInto(mounted.container, 'NDPS quantity', '1');
    await typeInto(mounted.container, 'Witness name', 'Sr Mary');
    await clickButton(mounted.container, 'Record NDPS');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/pharmacy-counter/ndps' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      drugName: 'Fentanyl',
      quantity: 1,
      witnessName: 'Sr Mary',
    });
    mounted.unmount();
  });
});
