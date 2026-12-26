import { describe, expect, it } from 'vitest';
import { TelehealthWorkspace } from './workspace';
import { VideoRoom } from '@/components/telehealth/video-room';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/telehealth/video-sessions' && method === 'GET') {
    return [
      {
        id: 's1',
        patientId: '11111111-1111-1111-1111-111111111111',
        doctorId: null,
        sessionType: 'TELECONSULT',
        roomRef: 'room-alpha',
        status: 'SCHEDULED',
        scheduledAt: '2026-01-01T10:00:00Z',
        startedAt: null,
        endedAt: null,
      },
    ];
  }
  if (path === '/telehealth/video-sessions' && method === 'POST') return { id: 's2' };
  if (path === '/telehealth/video-sessions/s1/status') return { id: 's1', status: 'IN_PROGRESS' };
  if (path === '/telehealth/calls' && method === 'GET') return [];
  if (path === '/telehealth/calls' && method === 'POST') return { id: 'c1' };
  if (path === '/telehealth/enrollments') return [];
  if (path === '/telehealth/readings' && method === 'GET') {
    return [
      {
        id: 'r1',
        enrollmentId: null,
        patientId: '11111111-1111-1111-1111-111111111111',
        metricName: 'SpO2',
        metricValue: 91,
        unit: '%',
        status: 'RECORDED',
        recordedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/telehealth/readings' && method === 'POST') return { id: 'r2' };
  if (path === '/telehealth/recordings') return [];
  if (path === '/telehealth/callbacks') return [];
  if (path === '/telehealth/consents') return [];
  if (path === '/telehealth/summary') {
    return {
      scheduledVideoSessions: 1,
      inProgressVideoSessions: 0,
      completedCalls: 2,
      activeEnrollments: 1,
      flaggedReadings: 1,
      availableRecordings: 3,
      pendingCallbacks: 1,
      verifiedConsents: 1,
    };
  }
  return {};
}

describe('TelehealthWorkspace', () => {
  it('renders summary, video sessions and readings', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<TelehealthWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Scheduled video sessions')).toBe(true);
    expect(textIncludes(mounted.container, 'Flagged readings')).toBe(true);
    expect(textIncludes(mounted.container, 'room-alpha')).toBe(true);
    await clickButton(mounted.container, 'Readings');
    await flush();
    expect(textIncludes(mounted.container, 'SpO2')).toBe(true);
    mounted.unmount();
  });

  it('creates a video session and starts it', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<TelehealthWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Video patient ID', '11111111-1111-1111-1111-111111111111');
    await typeInto(mounted.container, 'Room reference', 'room-beta');
    await clickButton(mounted.container, 'Schedule video session');
    await flush();

    const create = fixture.calls.find((c) => c.path === '/telehealth/video-sessions' && c.options?.method === 'POST');
    expect(create).toBeTruthy();
    expect(JSON.parse(String(create?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      sessionType: 'TELECONSULT',
      roomRef: 'room-beta',
    });

    await clickButton(mounted.container, 'Start');
    await flush();
    const start = fixture.calls.find(
      (c) => c.path === '/telehealth/video-sessions/s1/status' && c.options?.method === 'PATCH',
    );
    expect(start).toBeTruthy();
    expect(JSON.parse(String(start?.options?.body))).toEqual({ status: 'IN_PROGRESS' });
    mounted.unmount();
  });

  it('records a reading', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<TelehealthWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await clickButton(mounted.container, 'Readings');
    await flush();

    await typeInto(mounted.container, 'Metric name', 'Heart rate');
    await typeInto(mounted.container, 'Metric value', '88');
    await clickButton(mounted.container, 'Record reading');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/telehealth/readings' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      metricName: 'Heart rate',
      metricValue: 88,
    });
    mounted.unmount();
  });
});

describe('VideoRoom', () => {
  it('renders room shell and toggles controls', async () => {
    const mounted = mount(<VideoRoom roomRef="room-alpha" consentStatus="VERIFIED" />);
    await flush();
    expect(textIncludes(mounted.container, 'room-alpha')).toBe(true);
    expect(textIncludes(mounted.container, 'Consent: VERIFIED')).toBe(true);
    expect(textIncludes(mounted.container, 'Waiting for remote participant')).toBe(true);
    await clickButton(mounted.container, 'Mute');
    expect(textIncludes(mounted.container, 'Unmute')).toBe(true);
    await clickButton(mounted.container, 'Camera off');
    expect(textIncludes(mounted.container, 'Camera on')).toBe(true);
    await clickButton(mounted.container, 'End call');
    mounted.unmount();
  });
});
