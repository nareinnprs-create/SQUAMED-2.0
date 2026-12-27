import { act } from 'react';
import { beforeEach, describe, expect, it } from 'vitest';
import { OpdFlowWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';
import { useShellStore } from '@/lib/shell-store';
import { selectPickerOption } from '../frontdesk/picker-test-helper';

beforeEach(() => {
  window.localStorage.clear();
  window.sessionStorage.clear();
  useShellStore.setState({ locale: 'en', hospitalId: null, activePatient: null, activeVisit: null });
});

async function typeIntoTextarea(container: HTMLElement, label: string, value: string) {
  const textarea = container.querySelector(`textarea[aria-label="${label}"]`);
  if (!(textarea instanceof HTMLTextAreaElement)) throw new Error(`No textarea labelled "${label}"`);
  await act(async () => {
    const setter = Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype, 'value')?.set;
    setter?.call(textarea, value);
    textarea.dispatchEvent(new Event('input', { bubbles: true }));
  });
}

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
  if (path.startsWith('/worklists/pickers/doctors')) {
    return [{ id: '22222222-2222-2222-2222-222222222222', firstName: 'Meera', lastName: 'Rao', email: 'meera@hospital.in' }];
  }
  if (path === '/opd-flow/visits' && method === 'GET') {
    return [
      {
        id: 'v1',
        patientId: '11111111-1111-1111-1111-111111111111',
        doctorId: '22222222-2222-2222-2222-222222222222',
        visitDate: '2026-12-27',
        tokenNo: 'A12',
        chiefComplaint: 'Fever',
        status: 'WAITING',
        startedAt: null,
        completedAt: null,
      },
    ];
  }
  if (path === '/opd-flow/visits' && method === 'POST') return { id: 'v2' };
  if (path.startsWith('/opd-flow/visits/') && method === 'PATCH') return { id: 'v1', status: 'IN_CONSULT' };
  if (path === '/opd-flow/notes' && method === 'GET') return [];
  if (path === '/opd-flow/notes' && method === 'POST') return { id: 'n1' };
  if (path.startsWith('/opd-flow/notes/') && method === 'PATCH') return { id: 'n1', status: 'SIGNED' };
  if (path === '/opd-flow/orders' && method === 'GET') {
    return [
      {
        id: 'o1',
        visitId: 'v1',
        patientId: '11111111-1111-1111-1111-111111111111',
        orderType: 'LAB',
        itemName: 'CBC',
        details: null,
        status: 'ORDERED',
        orderedAt: '2026-12-27T09:00:00Z',
      },
    ];
  }
  if (path === '/opd-flow/orders' && method === 'POST') return { id: 'o2' };
  if (path === '/opd-flow/results' && method === 'GET') {
    return [
      {
        id: 'r1',
        visitId: 'v1',
        orderId: 'o1',
        resultSummary: 'Hb 11.2',
        status: 'PENDING',
        reviewedBy: null,
        reviewedAt: null,
      },
    ];
  }
  if (path === '/opd-flow/results' && method === 'POST') return { id: 'r2' };
  if (path.startsWith('/opd-flow/results/') && method === 'PATCH') return { id: 'r1', status: 'REVIEWED' };
  if (path === '/opd-flow/prescriptions' && method === 'GET') {
    return [
      {
        id: 'p1',
        visitId: 'v1',
        patientId: '11111111-1111-1111-1111-111111111111',
        drugName: 'Paracetamol',
        dose: '500mg',
        frequency: 'TDS',
        durationDays: 3,
        languageCode: 'en',
        status: 'ISSUED',
        issuedAt: '2026-12-27T09:10:00Z',
      },
    ];
  }
  if (path === '/opd-flow/prescriptions' && method === 'POST') return { id: 'p2' };
  if (path === '/opd-flow/followups' && method === 'GET') {
    return [
      {
        id: 'f1',
        visitId: 'v1',
        patientId: '11111111-1111-1111-1111-111111111111',
        followUpDate: '2027-01-03',
        instructions: 'Review if fever persists',
        status: 'PLANNED',
      },
    ];
  }
  if (path === '/opd-flow/followups' && method === 'POST') return { id: 'f2' };
  if (path === '/opd-flow/summary') {
    return {
      todayVisits: 4,
      waitingVisits: 2,
      inConsultVisits: 1,
      completedVisits: 1,
      draftNotes: 1,
      signedNotes: 2,
      openOrders: 3,
      pendingResults: 1,
      escalatedResults: 0,
      issuedPrescriptions: 2,
      plannedFollowups: 1,
    };
  }
  return {};
}

describe('OpdFlowWorkspace', () => {
  it('renders summary, today visits and follow-ups', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OpdFlowWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Today visits')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending results')).toBe(true);
    expect(textIncludes(mounted.container, 'A12')).toBe(true);
    expect(textIncludes(mounted.container, 'Fever')).toBe(true);
    await clickButton(mounted.container, 'Follow-ups');
    await flush();
    expect(textIncludes(mounted.container, 'Review if fever persists')).toBe(true);
    mounted.unmount();
  });

  it('creates a visit and opens the consultation workspace', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OpdFlowWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await selectPickerOption(mounted.container, 'Visit patient', 'Asha', 'Asha Rao');
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    await selectPickerOption(mounted.container, 'Visit doctor', 'Meera', 'Meera Rao');
    await typeInto(mounted.container, 'Visit date', '2026-12-27');
    await typeInto(mounted.container, 'Token number', 'A13');
    await clickButton(mounted.container, 'Create visit');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/opd-flow/visits' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      doctorId: '22222222-2222-2222-2222-222222222222',
      visitDate: '2026-12-27',
      tokenNo: 'A13',
    });

    await clickButton(mounted.container, 'Start consult');
    await flush();
    const patch = fixture.calls.find((c) => c.path === '/opd-flow/visits/v1/status' && c.options?.method === 'PATCH');
    expect(patch).toBeTruthy();
    expect(textIncludes(mounted.container, 'Consultation workspace')).toBe(true);
    expect(textIncludes(mounted.container, 'Order quick-add')).toBe(true);
    expect(textIncludes(mounted.container, 'Rx builder')).toBe(true);
    mounted.unmount();
  });

  it('signs a SOAP note and moves to the next patient', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OpdFlowWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Start consult');
    await flush();
    await typeIntoTextarea(mounted.container, 'SOAP Subjective', 'Fever for 2 days');
    await clickButton(mounted.container, 'Next step');
    await typeIntoTextarea(mounted.container, 'SOAP Objective', 'Temp 101F');
    await clickButton(mounted.container, 'Sign & next patient');
    await flush();

    const noteCall = fixture.calls.find((c) => c.path === '/opd-flow/notes' && c.options?.method === 'POST');
    expect(noteCall).toBeTruthy();
    expect(JSON.parse(String(noteCall?.options?.body))).toMatchObject({
      visitId: 'v1',
      subjective: 'Fever for 2 days',
      objective: 'Temp 101F',
    });
    const signCall = fixture.calls.find((c) => c.path === '/opd-flow/notes/n1/status' && c.options?.method === 'PATCH');
    expect(signCall).toBeTruthy();
    expect(JSON.parse(String(signCall?.options?.body))).toMatchObject({
      status: 'SIGNED',
      signedBy: '22222222-2222-2222-2222-222222222222',
    });
    const completeCall = fixture.calls.find((c) => c.path === '/opd-flow/visits/v1/status' && c.options?.method === 'PATCH' && String(c.options?.body).includes('COMPLETED'));
    expect(completeCall).toBeTruthy();
    mounted.unmount();
  });
});
