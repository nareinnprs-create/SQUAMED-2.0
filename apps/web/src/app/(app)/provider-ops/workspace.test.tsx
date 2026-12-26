import { describe, expect, it } from 'vitest';
import { ProviderOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/provider-ops/accounts' && method === 'GET') {
    return [
      {
        id: 'acc1',
        providerType: 'WHATSAPP',
        providerName: 'QA WhatsApp BSP',
        endpointUrl: null,
        credentialRef: 'vault://wa',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/provider-ops/accounts' && method === 'POST') return { id: 'acc2' };
  if (path === '/provider-ops/messages' && method === 'GET') {
    return [
      {
        id: 'msg1',
        providerAccountId: 'acc1',
        patientId: null,
        channel: 'WHATSAPP',
        templateCode: 'APPT_REMINDER',
        languageCode: 'en',
        recipient: '9876543210',
        body: 'Reminder',
        status: 'QUEUED',
        sentAt: null,
      },
    ];
  }
  if (path === '/provider-ops/messages' && method === 'POST') return { id: 'msg2' };
  if (path.startsWith('/provider-ops/messages/') && method === 'PATCH') return { id: 'msg1', status: 'SENT' };
  if (path === '/provider-ops/attempts') return [];
  if (path === '/provider-ops/callbacks') return [];
  if (path === '/provider-ops/upi-qr' && method === 'GET') {
    return [
      {
        id: 'upi1',
        patientId: null,
        invoiceRef: 'INV-100',
        amountInr: 250,
        upiUri: 'upi://pay?pa=qa@upi&pn=Squamed&am=250&cu=INR&tn=INV-100',
        status: 'GENERATED',
        paidAt: null,
      },
    ];
  }
  if (path === '/provider-ops/abha-sessions') return [];
  if (path === '/provider-ops/ivr-calls') return [];
  if (path === '/provider-ops/summary') {
    return {
      activeAccounts: 1,
      queuedMessages: 2,
      sentMessages: 3,
      pendingCallbacks: 1,
      paidUpi: 1,
      linkedAbha: 1,
      queuedIvr: 2,
    };
  }
  return {};
}

describe('ProviderOpsWorkspace', () => {
  it('renders title, summary cards and UPI QR rows', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ProviderOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Provider Ops - WhatsApp, UPI, ABHA, IVR')).toBe(true);
    expect(textIncludes(mounted.container, 'Active accounts')).toBe(true);
    expect(textIncludes(mounted.container, 'Queued IVR')).toBe(true);
    expect(textIncludes(mounted.container, 'QA WhatsApp BSP')).toBe(true);
    await clickButton(mounted.container, 'UPI QR');
    await flush();
    expect(textIncludes(mounted.container, 'upi://pay?pa=qa@upi&pn=Squamed&am=250&cu=INR&tn=INV-100')).toBe(true);
    mounted.unmount();
  });

  it('queues a message and marks it sent', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ProviderOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Messages');
    await flush();
    await typeInto(mounted.container, 'Message template code', 'LAB_REPORT');
    await typeInto(mounted.container, 'Message recipient', '9998887776');
    await clickButton(mounted.container, 'Queue message');
    await flush();

    const create = fixture.calls.find((c) => c.path === '/provider-ops/messages' && c.options?.method === 'POST');
    expect(create).toBeTruthy();
    expect(JSON.parse(String(create?.options?.body))).toMatchObject({
      channel: 'WHATSAPP',
      templateCode: 'LAB_REPORT',
      languageCode: 'en',
      recipient: '9998887776',
    });

    await clickButton(mounted.container, 'Mark sent');
    await flush();
    const patch = fixture.calls.find((c) => c.path === '/provider-ops/messages/msg1/status' && c.options?.method === 'PATCH');
    expect(patch).toBeTruthy();
    expect(JSON.parse(String(patch?.options?.body))).toEqual({ status: 'SENT' });
    mounted.unmount();
  });
});
