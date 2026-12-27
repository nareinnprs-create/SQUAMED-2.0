import { beforeEach, describe, expect, it } from 'vitest';
import { OtFlowWorkspace } from './workspace';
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
        id: '22222222-2222-2222-2222-222222222222',
        mrn: 'MRN-2002',
        firstName: 'Asha',
        lastName: 'Rao',
        phone: '9876543210',
      },
    ];
  }
  if (path === '/ot-flow/board' && method === 'GET') {
    return [
      {
        id: 'case1',
        patientId: '11111111-1111-1111-1111-111111111111',
        theatre: 'OT-1',
        procedureName: 'Laparoscopic cholecystectomy',
        surgeonName: 'Dr Rao',
        anaesthetistName: 'Dr Mehta',
        scheduledStart: '2026-01-02T09:00:00Z',
        status: 'SCHEDULED',
      },
    ];
  }
  if (path === '/ot-flow/board' && method === 'POST') return { id: 'case2' };
  if (path === '/ot-flow/board/case1/status' && method === 'PATCH') return { id: 'case1' };
  if (path === '/ot-flow/pac') return [];
  if (path === '/ot-flow/who') {
    return [
      {
        id: 'who1',
        caseId: 'case1',
        signIn: true,
        timeOut: true,
        signOut: false,
        status: 'IN_PROGRESS',
        completedAt: null,
      },
    ];
  }
  if (path === '/ot-flow/recovery') return [];
  if (path === '/ot-flow/implant-billing') {
    return [
      {
        id: 'imp1',
        caseId: 'case1',
        patientId: '11111111-1111-1111-1111-111111111111',
        implantCode: 'IMP-MESH-01',
        serialNo: 'SN-1001',
        amountInr: 18500,
        status: 'RECORDED',
      },
    ];
  }
  if (path === '/ot-flow/utilization') return [];
  if (path === '/ot-flow/summary') {
    return {
      scheduledCases: 2,
      inTheatreCases: 1,
      completedCases: 4,
      pendingPac: 1,
      whoSigned: 2,
      inRecovery: 1,
      recordedImplants: 1,
      billedImplants: 3,
      averageUtilizationPct: 72.5,
    };
  }
  return {};
}

describe('OtFlowWorkspace', () => {
  it('renders summary, theatre board, WHO progress and implants', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OtFlowWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'OT Flow & Theatre Board')).toBe(true);
    expect(textIncludes(mounted.container, 'Scheduled cases')).toBe(true);
    expect(textIncludes(mounted.container, 'Avg utilization %')).toBe(true);
    expect(textIncludes(mounted.container, 'Laparoscopic cholecystectomy')).toBe(true);
    await clickButton(mounted.container, 'WHO checklist');
    await flush();
    expect(textIncludes(mounted.container, 'Time out: Done')).toBe(true);
    expect(textIncludes(mounted.container, 'Sign out: Pending')).toBe(true);
    await clickButton(mounted.container, 'Implants & billing');
    await flush();
    expect(textIncludes(mounted.container, 'IMP-MESH-01')).toBe(true);
    mounted.unmount();
  });

  it('schedules a theatre case and moves a case status', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OtFlowWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await selectPickerOption(mounted.container, 'Case patient', 'Asha', 'Asha Rao');
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    await typeInto(mounted.container, 'Theatre', 'OT-2');
    await typeInto(mounted.container, 'Procedure name', 'Appendectomy');
    await typeInto(mounted.container, 'Scheduled start', '2026-01-03T10:30');
    await clickButton(mounted.container, 'Schedule case');
    await flush();

    const post = fixture.calls.find((c) => c.path === '/ot-flow/board' && c.options?.method === 'POST');
    expect(post).toBeTruthy();
    expect(JSON.parse(String(post?.options?.body))).toMatchObject({
      patientId: '22222222-2222-2222-2222-222222222222',
      theatre: 'OT-2',
      procedureName: 'Appendectomy',
    });

    await clickButton(mounted.container, 'In theatre');
    await flush();
    const patch = fixture.calls.find((c) => c.path === '/ot-flow/board/case1/status' && c.options?.method === 'PATCH');
    expect(patch).toBeTruthy();
    expect(JSON.parse(String(patch?.options?.body))).toEqual({ status: 'IN_THEATRE' });
    mounted.unmount();
  });
});
