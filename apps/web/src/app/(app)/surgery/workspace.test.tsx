import { describe, expect, it } from 'vitest';
import { SurgeryWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const schedules = [
  {
    id: 's1',
    patientId: 'p1',
    procedureName: 'Laparoscopic cholecystectomy',
    procedureCode: null,
    specialty: 'General surgery',
    status: 'scheduled',
    scheduledStartAt: '2026-12-05T09:00:00Z',
    scheduledEndAt: '2026-12-05T11:00:00Z',
  },
];

function fixtures(path: string): unknown {
  if (path === '/surgery/ot-rooms') return [{ id: 'r1', name: 'Theatre 1', code: 'OT-1', status: 'available' }];
  if (path === '/surgery/schedules') return schedules;
  if (path.startsWith('/patients/')) return { id: 'p1', firstName: 'Asha', lastName: 'Rao', mrn: 'MQ-0001' };
  return {};
}

describe('SurgeryWorkspace', () => {
  it('shows the theatre list with the procedure', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SurgeryWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Laparoscopic cholecystectomy')).toBe(true);
    expect(textIncludes(mounted.container, 'Theatre 1')).toBe(true);
    mounted.unmount();
  });

  it('confirms a scheduled case through the API', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SurgeryWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Confirm');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/surgery/schedules/s1/status');
    expect(call?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'confirmed' });
    mounted.unmount();
  });

  it('opens case details and adds a team member', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/surgery/schedules/s1/team' && options?.method === 'POST') return { id: 'tm1', staffName: 'Dr. Ayesha', role: 'surgeon' };
      if (path === '/surgery/schedules/s1/team') return [];
      if (path === '/surgery/schedules/s1/instruments') return [];
      if (path === '/surgery/schedules/s1/implants') return [];
      if (path === '/surgery/schedules/s1/ot-allocation') return null;
      return fixtures(path);
    });
    const mounted = mount(<SurgeryWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Details');
    await flush();
    expect(textIncludes(document.body, 'Case details')).toBe(true);
    await typeInto(document.body, 'Staff name', 'Dr. Ayesha');
    await clickButton(document.body, 'Add member');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/surgery/schedules/s1/team' && entry.options?.method === 'POST');
    expect(JSON.parse(String(call?.options?.body))).toEqual({ staffName: 'Dr. Ayesha', role: 'surgeon' });
    mounted.unmount();
  });

  it('saves an OT allocation from the case details tab', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/surgery/schedules/s1/team') return [];
      if (path === '/surgery/schedules/s1/instruments') return [];
      if (path === '/surgery/schedules/s1/implants') return [];
      if (path === '/surgery/schedules/s1/ot-allocation' && options?.method === 'POST') {
        return { id: 'a1', otRoomId: 'r1', startTime: '2026-12-05T09:00:00Z', endTime: null, status: 'allocated' };
      }
      if (path === '/surgery/schedules/s1/ot-allocation') return null;
      return fixtures(path);
    });
    const mounted = mount(<SurgeryWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Details');
    await flush();
    await clickButton(document.body, 'OT allocation');
    await chooseOption(document.body, 'OT room', 'r1');
    await typeInto(document.body, 'Allocation start', '2026-12-05T09:00');
    await clickButton(document.body, 'Save allocation');
    await flush();

    const call = fixture.calls.find(
      (entry) => entry.path === '/surgery/schedules/s1/ot-allocation' && entry.options?.method === 'POST',
    );
    const body = JSON.parse(String(call?.options?.body));
    expect(body.otRoomId).toBe('r1');
    expect(typeof body.startTime).toBe('string');
    mounted.unmount();
  });
});
