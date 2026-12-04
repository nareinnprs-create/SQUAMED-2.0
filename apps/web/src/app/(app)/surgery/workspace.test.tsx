import { describe, expect, it } from 'vitest';
import { SurgeryWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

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
});
