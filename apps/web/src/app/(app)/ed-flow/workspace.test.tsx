import { beforeEach, describe, expect, it } from 'vitest';
import { EdFlowWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';
import { useShellStore } from '@/lib/shell-store';
import { selectPickerOption } from '../frontdesk/picker-test-helper';

beforeEach(() => {
  window.localStorage.clear();
  window.sessionStorage.clear();
  useShellStore.setState({ locale: 'en', hospitalId: null, activePatient: null, activeVisit: null });
});

const boardEntry = {
  id: 'b1',
  patientId: '11111111-1111-1111-1111-111111111111',
  patientName: 'Asha Rao',
  triageColor: 'RED',
  cubicleOrBed: 'Bed 3',
  doctorId: null,
  nurseId: null,
  status: 'WAITING',
  arrivedAt: new Date(Date.now() - 15 * 60000).toISOString(),
  dispositionAt: null,
};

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
    return [{ id: '22222222-2222-2222-2222-222222222222', firstName: 'Meera', lastName: 'Rao' }];
  }
  if (path.startsWith('/identity/directory')) {
    return [{ id: '33333333-3333-3333-3333-333333333333', firstName: 'Nisha', lastName: 'Sharma' }];
  }
  if (path === '/ed-flow/board' && method === 'GET') return [boardEntry];
  if (path === '/ed-flow/board' && method === 'POST') return { id: 'b2' };
  if (path === '/ed-flow/assessments' && method === 'GET') {
    return [
      {
        id: 'a1',
        entryId: 'b1',
        patientId: boardEntry.patientId,
        chiefComplaint: 'Chest pain',
        vitalsJson: '{"hr":110}',
        esiLevel: 2,
        status: 'RECORDED',
        assessedBy: null,
        assessedAt: '2026-12-27T09:05:00Z',
      },
    ];
  }
  if (path === '/ed-flow/orders' && method === 'GET') {
    return [
      {
        id: 'o1',
        entryId: 'b1',
        orderType: 'LAB',
        itemName: 'Troponin I',
        status: 'ORDERED',
        orderedAt: '2026-12-27T09:10:00Z',
      },
    ];
  }
  if (path === '/ed-flow/dispositions' && method === 'GET') return [];
  if (path === '/ed-flow/dispositions' && method === 'POST') return { id: 'd1' };
  if (path === '/ed-flow/crash-cart' && method === 'GET') return [];
  if (path === '/ed-flow/mlc' && method === 'GET') return [];
  if (path === '/ed-flow/ems-handovers' && method === 'GET') return [];
  if (path === '/ed-flow/summary') {
    return {
      boardTotal: 1,
      waiting: 1,
      inTreatment: 0,
      observation: 0,
      redAlerts: 1,
      recordedAssessments: 1,
      pendingOrders: 1,
      plannedDispositions: 0,
      crashCartAlerts: 0,
      openMlc: 0,
      emsPending: 0,
    };
  }
  return {};
}

describe('EdFlowWorkspace', () => {
  it('renders summary, triage board card and assessments', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<EdFlowWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Active board')).toBe(true);
    expect(textIncludes(mounted.container, 'Red alerts')).toBe(true);
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    expect(textIncludes(mounted.container, 'm in ED')).toBe(true);
    expect(textIncludes(mounted.container, 'Bed 3')).toBe(true);

    await clickButton(mounted.container, 'Assessments');
    await flush();
    expect(textIncludes(mounted.container, 'Chest pain')).toBe(true);
    expect(textIncludes(mounted.container, 'Mark reviewed')).toBe(true);
    mounted.unmount();
  });

  it('creates a RED board entry', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<EdFlowWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Board patient name', 'New Patient');
    await chooseOption(mounted.container, 'Triage color', 'RED');
    await typeInto(mounted.container, 'Cubicle or bed', 'Bed 9');
    await clickButton(mounted.container, 'Add to board');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/ed-flow/board' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientName: 'New Patient',
      triageColor: 'RED',
      cubicleOrBed: 'Bed 9',
    });
    mounted.unmount();
  });

  it('quick-dispositions a board patient and marks the entry dispositioned', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<EdFlowWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Discharge');
    await flush();
    await flush();
    await flush();

    const dispositionCall = fixture.calls.find(
      (c) => c.path === '/ed-flow/dispositions' && c.options?.method === 'POST',
    );
    expect(dispositionCall).toBeTruthy();
    expect(JSON.parse(String(dispositionCall?.options?.body))).toMatchObject({
      entryId: 'b1',
      disposition: 'DISCHARGE',
    });
    const statusCall = fixture.calls.find(
      (c) => c.path === '/ed-flow/board/b1/status' && c.options?.method === 'PATCH',
    );
    expect(statusCall).toBeTruthy();
    expect(JSON.parse(String(statusCall?.options?.body))).toMatchObject({ status: 'DISPOSITIONED' });
    mounted.unmount();
  });

  it('adds a board patient selected from pickers with doctor and nurse ids', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<EdFlowWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await selectPickerOption(mounted.container, 'Board patient', 'Asha', 'Asha Rao');
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    await selectPickerOption(mounted.container, 'Board doctor', 'Meera', 'Meera Rao');
    await selectPickerOption(mounted.container, 'Board nurse', 'Nisha', 'Nisha Sharma');
    await typeInto(mounted.container, 'Cubicle or bed', 'Bed 7');
    await clickButton(mounted.container, 'Add to board');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/ed-flow/board' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      patientName: 'Asha Rao',
      doctorId: '22222222-2222-2222-2222-222222222222',
      nurseId: '33333333-3333-3333-3333-333333333333',
      cubicleOrBed: 'Bed 7',
    });
    mounted.unmount();
  });
});
