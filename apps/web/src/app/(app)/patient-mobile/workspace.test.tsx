import { describe, expect, it } from 'vitest';
import { PatientMobileWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/patient-mobile/sessions' && method === 'GET') {
    return [
      {
        id: 's1',
        patientId: '11111111-1111-1111-1111-111111111111',
        deviceId: 'device-1',
        platform: 'ANDROID',
        status: 'ACTIVE',
        startedAt: '2026-01-01T10:00:00Z',
        endedAt: null,
      },
    ];
  }
  if (path === '/patient-mobile/sessions' && method === 'POST') return { id: 's2' };
  if (path.startsWith('/patient-mobile/sessions/') && method === 'PATCH') return { id: 's1' };
  if (path === '/patient-mobile/push-tokens' && method === 'GET') {
    return [
      {
        id: 'p1',
        patientId: '11111111-1111-1111-1111-111111111111',
        platform: 'IOS',
        tokenRef: 'fcm-token-abc',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/patient-mobile/notifications' && method === 'GET') {
    return [
      {
        id: 'n1',
        patientId: null,
        title: 'Appointment reminder',
        body: 'Tomorrow at 10:00',
        status: 'QUEUED',
        sentAt: null,
      },
    ];
  }
  if (path === '/patient-mobile/notifications' && method === 'POST') return { id: 'n2' };
  if (path.startsWith('/patient-mobile/notifications/') && method === 'PATCH') return { id: 'n1' };
  if (path === '/patient-mobile/summary') {
    return {
      activeSessions: 1,
      activePushTokens: 2,
      enrolledBiometrics: 1,
      activeDeepLinks: 3,
      capturedConsents: 2,
      queuedOfflineRecords: 4,
      queuedNotifications: 1,
      activeLanguagePrefs: 2,
    };
  }
  if (method === 'GET') return [];
  return {};
}

describe('PatientMobileWorkspace', () => {
  it('renders summary, sessions, push tokens and notifications', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PatientMobileWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active sessions')).toBe(true);
    expect(textIncludes(mounted.container, 'Queued offline records')).toBe(true);
    expect(textIncludes(mounted.container, 'device-1')).toBe(true);

    await clickButton(mounted.container, 'Push tokens');
    await flush();
    expect(textIncludes(mounted.container, 'fcm-token-abc')).toBe(true);

    await clickButton(mounted.container, 'Notifications');
    await flush();
    expect(textIncludes(mounted.container, 'Appointment reminder')).toBe(true);
    mounted.unmount();
  });

  it('creates a mobile session', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PatientMobileWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Session patient ID', '11111111-1111-1111-1111-111111111111');
    await typeInto(mounted.container, 'Session device ID', 'device-2');
    await clickButton(mounted.container, 'Create session');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/patient-mobile/sessions' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      deviceId: 'device-2',
      platform: 'ANDROID',
    });
    mounted.unmount();
  });

  it('ends an active session and marks a notification sent', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PatientMobileWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'End');
    await flush();
    const endCall = fixture.calls.find((c) => c.path === '/patient-mobile/sessions/s1/status' && c.options?.method === 'PATCH');
    expect(endCall).toBeTruthy();
    expect(JSON.parse(String(endCall?.options?.body))).toEqual({ status: 'ENDED' });

    await clickButton(mounted.container, 'Notifications');
    await flush();
    await clickButton(mounted.container, 'Mark sent');
    await flush();
    const sentCall = fixture.calls.find((c) => c.path === '/patient-mobile/notifications/n1/status' && c.options?.method === 'PATCH');
    expect(sentCall).toBeTruthy();
    expect(JSON.parse(String(sentCall?.options?.body))).toEqual({ status: 'SENT' });
    mounted.unmount();
  });
});
