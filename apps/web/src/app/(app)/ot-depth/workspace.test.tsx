import { describe, expect, it } from 'vitest';
import { OtDepthWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/ot-depth/schedules' && method === 'GET') {
    return [
      {
        id: 's1',
        patientId: '11111111-1111-1111-1111-111111111111',
        theatre: 'OT-1',
        procedureName: 'Laparoscopic cholecystectomy',
        surgeonName: 'Dr Rao',
        anaesthetistName: 'Dr Iyer',
        scheduledStart: '2026-01-01T09:00:00Z',
        scheduledEnd: '2026-01-01T11:00:00Z',
        status: 'SCHEDULED',
      },
    ];
  }
  if (path === '/ot-depth/schedules' && method === 'POST') return { id: 's2' };
  if (path === '/ot-depth/pac') return [];
  if (path === '/ot-depth/checklists' && method === 'GET') {
    return [
      {
        id: 'c1',
        patientId: '11111111-1111-1111-1111-111111111111',
        otScheduleId: 's1',
        signIn: false,
        timeOut: false,
        signOut: false,
        teamMembers: null,
        notes: null,
        status: 'IN_PROGRESS',
        completedAt: null,
      },
    ];
  }
  if (path === '/ot-depth/checklists' && method === 'POST') return { id: 'c2' };
  if (path === '/ot-depth/anesthesia') return [];
  if (path === '/ot-depth/pacu') return [];
  if (path === '/ot-depth/implants' && method === 'GET') {
    return [
      {
        id: 'i1',
        patientId: '11111111-1111-1111-1111-111111111111',
        otScheduleId: 's1',
        implantCode: 'IMP-HIP-42',
        serialNumber: 'SN-9988',
        lotNumber: 'LOT-7',
        manufacturer: 'OrthoCo',
        expiryDate: '2028-01-01',
        status: 'IMPLANTED',
      },
    ];
  }
  if (path === '/ot-depth/implants' && method === 'POST') return { id: 'i2' };
  if (path === '/ot-depth/cssd-cycles') return [];
  if (path === '/ot-depth/summary') {
    return {
      scheduledCases: 1,
      pendingPac: 2,
      approvedPac: 3,
      signedChecklists: 1,
      activeAnesthesia: 1,
      inPacu: 2,
      implantedDevices: 1,
      cssdInProgress: 4,
      cssdQuarantined: 1,
    };
  }
  return {};
}

describe('OtDepthWorkspace', () => {
  it('renders summary, schedules and implants tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OtDepthWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Scheduled cases')).toBe(true);
    expect(textIncludes(mounted.container, 'CSSD quarantined')).toBe(true);
    expect(textIncludes(mounted.container, 'Laparoscopic cholecystectomy')).toBe(true);
    await clickButton(mounted.container, 'Implants');
    await flush();
    expect(textIncludes(mounted.container, 'IMP-HIP-42')).toBe(true);
    mounted.unmount();
  });

  it('creates an OT schedule', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OtDepthWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Schedule patient ID', '11111111-1111-1111-1111-111111111111');
    await typeInto(mounted.container, 'Theatre', 'OT-2');
    await typeInto(mounted.container, 'Procedure', 'Appendectomy');
    await typeInto(mounted.container, 'Scheduled start', '2026-01-02T09:00');
    await typeInto(mounted.container, 'Scheduled end', '2026-01-02T10:00');
    await clickButton(mounted.container, 'Create OT schedule');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/ot-depth/schedules' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      theatre: 'OT-2',
      procedureName: 'Appendectomy',
    });
    mounted.unmount();
  });

  it('signs a WHO checklist', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OtDepthWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'WHO checklist');
    await flush();
    await clickButton(mounted.container, 'Sign checklist');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/ot-depth/checklists/c1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      status: 'SIGNED',
      signIn: true,
      timeOut: true,
      signOut: true,
    });
    mounted.unmount();
  });
});
