import { describe, expect, it } from 'vitest';
import { TelemedicineWorkspace } from './workspace';
import { fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path === '/telemedicine/consults') return [{ id: 'c1', patientId: 'p1', doctorUserId: 'd1', consultType: 'follow_up', mode: 'video', status: 'scheduled', scheduledAt: '2026-12-04T12:00:00Z', meetingRef: 'room-1' }];
  return {};
}

describe('TelemedicineWorkspace', () => {
  it('shows the scheduled consult', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<TelemedicineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'follow_up')).toBe(true);
    expect(textIncludes(mounted.container, 'video')).toBe(true);
    mounted.unmount();
  });
});
