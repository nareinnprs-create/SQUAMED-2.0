import { describe, expect, it } from 'vitest';
import { PatientEngageWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';
import { selectPickerOption } from '../frontdesk/picker-test-helper';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path.startsWith('/patients?')) {
    return [{ id: '11111111-1111-1111-1111-111111111111', mrn: 'MRN-1001', firstName: 'Asha', lastName: 'Rao' }];
  }
  if (path === '/patient-engage/templates' && method === 'GET') {
    return [
      {
        id: 'tpl1',
        templateKey: 'appt_reminder',
        name: 'Appointment reminder',
        channel: 'WHATSAPP',
        category: 'REMINDER',
        languageCode: 'en',
        dltTemplateId: 'DLT-1001',
        body: 'Hello {{patientName}}, your appointment is confirmed.',
        variables: ['patientName'],
        isActive: true,
      },
    ];
  }
  if (path === '/patient-engage/preferences') return [];
  if (path === '/patient-engage/campaigns') return [];
  if (path === '/patient-engage/messages') {
    return [
      {
        id: 'm1',
        campaignId: null,
        patientId: 'p1',
        channel: 'WHATSAPP',
        recipientAddress: '+919999999999',
        languageCode: 'en',
        templateKey: 'appt_reminder',
        body: 'Hello Test Patient, your appointment is confirmed.',
        status: 'SENT',
        providerReference: 'MOCK-1',
        errorMessage: null,
        createdAt: null,
      },
    ];
  }
  if (path === '/patient-engage/feedback') {
    return [{ id: 'f1', patientId: 'p1', npsScore: 9, rating: 5, comments: 'Great care', category: 'OPD', status: 'NEW' }];
  }
  if (path === '/patient-engage/summary') {
    return {
      templates: 1,
      activeTemplates: 1,
      campaigns: 0,
      queuedMessages: 0,
      sentMessages: 1,
      failedMessages: 0,
      averageNps: 9,
      averageRating: 5,
      openFeedback: 1,
    };
  }
  if (path === '/patient-engage/templates' && method === 'POST') return { id: 'tpl2' };
  if (path === '/patient-engage/messages/send') return { id: 'm2', status: 'SENT' };
  return {};
}

describe('PatientEngageWorkspace', () => {
  it('renders summary, templates and feedback', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PatientEngageWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Appointment reminder')).toBe(true);
    expect(textIncludes(mounted.container, 'Open feedback')).toBe(true);
    await clickButton(mounted.container, 'Feedback');
    await flush();
    expect(textIncludes(mounted.container, 'Great care')).toBe(true);
    mounted.unmount();
  });

  it('creates a template', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PatientEngageWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Template key', 'payment_due');
    await typeInto(mounted.container, 'Name', 'Payment due');
    const body = mounted.container.querySelector('textarea[aria-label="Template body"]') as HTMLTextAreaElement | null;
    expect(body).not.toBeNull();
    const setter = Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype, 'value')?.set;
    setter?.call(body, 'Dear {{patientName}}, payment is due.');
    body?.dispatchEvent(new Event('input', { bubbles: true }));
    await flush();

    await clickButton(mounted.container, 'Create template');
    await flush();
    const call = fixture.calls.find((c) => c.path === '/patient-engage/templates' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      templateKey: 'payment_due',
      name: 'Payment due',
      channel: 'WHATSAPP',
      category: 'APPOINTMENT',
    });
    mounted.unmount();
  });

  it('sends a message', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PatientEngageWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Messages');
    await flush();
    await selectPickerOption(mounted.container, 'Patient', 'Asha', 'Asha Rao');
    await typeInto(mounted.container, 'Message template key', 'appt_reminder');
    await clickButton(mounted.container, 'Send message');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/patient-engage/messages/send' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      templateKey: 'appt_reminder',
      channel: 'WHATSAPP',
    });
    mounted.unmount();
  });
});
