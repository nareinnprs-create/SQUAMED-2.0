import { beforeEach, describe, expect, it } from 'vitest';
import { IpdFlowWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';
import { useShellStore } from '@/lib/shell-store';
import { selectPickerOption } from '../frontdesk/picker-test-helper';

beforeEach(() => {
  window.localStorage.clear();
  window.sessionStorage.clear();
  useShellStore.setState({ locale: 'en', hospitalId: null, activePatient: null, activeVisit: null });
});

const PATIENT_ID = '11111111-1111-1111-1111-111111111111';
const CASE_ID = '22222222-2222-2222-2222-222222222222';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path.startsWith('/patients')) {
    return [
      {
        id: PATIENT_ID,
        mrn: 'MRN-1001',
        firstName: 'Asha',
        lastName: 'Rao',
        phone: '9876543210',
      },
    ];
  }
  if (path === '/ipd-flow/cases' && method === 'GET') {
    return [
      {
        id: CASE_ID,
        patientId: PATIENT_ID,
        admissionId: null,
        ward: 'General Ward',
        bedCode: 'GW-12',
        doctorId: null,
        nurseId: null,
        status: 'ADMITTED',
        admittedAt: '2026-12-25T10:00:00Z',
        expectedDischargeAt: null,
      },
    ];
  }
  if (path === '/ipd-flow/cases' && method === 'POST') return { id: 'c2' };
  if (path === '/ipd-flow/nursing-tasks') {
    return [
      {
        id: 't1',
        caseId: CASE_ID,
        taskType: 'VITALS',
        title: 'Record evening vitals',
        dueAt: '2026-12-27T18:00:00Z',
        status: 'OPEN',
        assignedTo: null,
        completedAt: null,
      },
    ];
  }
  if (path === '/ipd-flow/emar') {
    return [
      {
        id: 'e1',
        caseId: CASE_ID,
        patientId: PATIENT_ID,
        drugName: 'Paracetamol',
        dose: '500mg',
        dueAt: '2026-12-27T18:00:00Z',
        barcodeVerified: false,
        status: 'DUE',
        administeredBy: null,
        administeredAt: null,
      },
    ];
  }
  if (path === '/ipd-flow/discharge') {
    return [
      {
        id: 'd1',
        caseId: CASE_ID,
        patientId: PATIENT_ID,
        checklistJson: '[{"label":"Consent","done":true},{"label":"Bill","done":false}]',
        ttoJson: null,
        finalBillInr: 12500,
        status: 'PENDING',
        approvedBy: null,
        approvedAt: null,
      },
    ];
  }
  if (path === '/ipd-flow/transfers') {
    return [
      {
        id: 'tr1',
        caseId: CASE_ID,
        fromBed: 'GW-12',
        toBed: 'ICU-3',
        status: 'REQUESTED',
        completedAt: null,
      },
    ];
  }
  if (path === '/ipd-flow/round-notes') {
    return [
      {
        id: 'rn1',
        caseId: CASE_ID,
        note: 'Stable overnight',
        status: 'RECORDED',
        recordedBy: null,
        recordedAt: '2026-12-27T08:00:00Z',
      },
    ];
  }
  if (path === '/ipd-flow/summary') {
    return {
      admittedCases: 1,
      dischargePending: 0,
      openNursingTasks: 1,
      dueEmarDoses: 1,
      pendingDischarges: 1,
      pendingTransfers: 1,
    };
  }
  return {};
}

describe('IpdFlowWorkspace', () => {
  it('renders summary, patient card and admissions', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<IpdFlowWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Admitted cases')).toBe(true);
    expect(textIncludes(mounted.container, 'Open nursing tasks')).toBe(true);
    expect(textIncludes(mounted.container, 'GW-12')).toBe(true);
    expect(textIncludes(mounted.container, 'General Ward')).toBe(true);
    expect(textIncludes(mounted.container, '1/2')).toBe(true);
    expect(textIncludes(mounted.container, '1 pending tasks')).toBe(true);
    mounted.unmount();
  });

  it('creates an admission case', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<IpdFlowWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await selectPickerOption(mounted.container, 'Admission patient', 'Asha', 'Asha Rao');
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    await typeInto(mounted.container, 'Ward', 'ICU');
    await typeInto(mounted.container, 'Bed code', 'ICU-4');
    await clickButton(mounted.container, 'Admit patient');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/ipd-flow/cases' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: PATIENT_ID,
      ward: 'ICU',
      bedCode: 'ICU-4',
    });
    mounted.unmount();
  });

  it('updates discharge status and renders other tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<IpdFlowWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Nursing tasks');
    await flush();
    expect(textIncludes(mounted.container, 'Record evening vitals')).toBe(true);

    await clickButton(mounted.container, 'eMAR');
    await flush();
    expect(textIncludes(mounted.container, 'Paracetamol')).toBe(true);

    await clickButton(mounted.container, 'Discharge');
    await flush();
    await clickButton(mounted.container, 'Checklist done');
    await flush();
    const call = fixture.calls.find((c) => c.path === '/ipd-flow/discharge/d1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'CHECKLIST_DONE' });

    await clickButton(mounted.container, 'Transfers');
    await flush();
    expect(textIncludes(mounted.container, 'ICU-3')).toBe(true);

    await clickButton(mounted.container, 'Round notes');
    await flush();
    expect(textIncludes(mounted.container, 'Stable overnight')).toBe(true);
    mounted.unmount();
  });
});
