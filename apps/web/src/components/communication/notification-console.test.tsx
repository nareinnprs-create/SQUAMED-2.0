import { describe, expect, it } from 'vitest';
import { NotificationConsole } from './notification-console';
import { clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

const provider = {
  channel: 'sms',
  provider: 'twilio',
  enabled: true,
  mode: 'LIVE',
  liveReady: true,
  config: { accountSid: 'AC123', authToken: '********', fromNumber: '+97400000000' },
  secretsConfigured: ['authToken'],
  supportedProviders: ['sandbox', 'twilio', 'generic_http'],
  updatedAt: null,
};

const template = {
  id: 't1',
  code: 'appointment_confirmation',
  name: 'Appointment confirmation',
  subject: 'Appointment confirmed',
  body: 'Dear {{patientName}}',
  enabled: true,
  hospitalOverride: false,
};

const failed = {
  id: 'r1',
  patientId: 'p1',
  recipientAddress: '+97400000000',
  channel: 'sms',
  type: 'appointment_confirmation',
  title: 'Appointment confirmed',
  body: 'Dear Asha',
  status: 'FAILED',
  providerRef: null,
  errorMessage: 'TWILIO_PROVIDER_ERROR: HTTP 500',
  templateCode: 'appointment_confirmation',
  provider: 'twilio',
  attemptCount: 1,
  maxAttempts: 8,
  lastAttemptAt: null,
  nextAttemptAt: null,
  createdAt: '2026-12-01T10:00:00Z',
};

describe('NotificationConsole', () => {
  it('loads provider config, templates and dispatch logs, and retries a failed send', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/notifications/providers' && !options?.method) return [provider];
      if (path === '/notifications/templates') return [template];
      if (path === '/notifications/requests') return [failed];
      if (path === '/notifications/requests/r1/retry' && options?.method === 'POST') {
        return { ...failed, status: 'SENT', attemptCount: 2 };
      }
      return {};
    });
    const mounted = mount(<NotificationConsole apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Outbound provider configuration')).toBe(true);
    expect(textIncludes(mounted.container, 'Dispatch logs')).toBe(true);
    expect(textIncludes(mounted.container, 'FAILED')).toBe(true);
    expect(textIncludes(mounted.container, 'Appointment confirmation')).toBe(true);

    await clickButton(mounted.container, 'Retry');
    await flush();
    await flush();

    const retryCall = fixture.calls.find((entry) => entry.path === '/notifications/requests/r1/retry');
    expect(retryCall?.options?.method).toBe('POST');
    expect(textIncludes(mounted.container, 'Retry SENT')).toBe(true);
    mounted.unmount();
  });
});
