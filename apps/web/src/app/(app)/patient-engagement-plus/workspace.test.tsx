import { describe, expect, it } from 'vitest';
import { PatientEngagementPlusWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/patient-engagement-plus/abha-sessions' && method === 'GET') {
    return [
      {
        id: 'ab1',
        patientId: '11111111-1111-1111-1111-111111111111',
        abhaAddress: 'patient@abdm',
        sessionType: 'LINK',
        status: 'INITIATED',
        initiatedAt: '2026-01-01T10:00:00Z',
        completedAt: null,
      },
    ];
  }
  if (path === '/patient-engagement-plus/abha-sessions' && method === 'POST') return { id: 'ab2' };
  if (path === '/patient-engagement-plus/whatsapp') return [];
  if (path === '/patient-engagement-plus/ivr') return [];
  if (path === '/patient-engagement-plus/upi-links') return [];
  if (path === '/patient-engagement-plus/gate-scans' && method === 'GET') {
    return [
      {
        id: 'g1',
        passCode: 'PASS-123',
        gate: 'Main gate',
        scanResult: 'DENIED',
        status: 'SCANNED',
        scannedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/patient-engagement-plus/gate-scans' && method === 'POST') return { id: 'g2' };
  if (path === '/patient-engagement-plus/education-content') return [];
  if (path === '/patient-engagement-plus/education-delivery') return [];
  if (path === '/patient-engagement-plus/queue-wait') return [];
  if (path === '/patient-engagement-plus/feedback') return [];
  if (path === '/patient-engagement-plus/home-care') return [];
  if (path === '/patient-engagement-plus/summary') {
    return {
      linkedAbha: 2,
      whatsappQueued: 1,
      whatsappDelivered: 3,
      ivrQueued: 0,
      paidUpiLinks: 4,
      openUpiLinks: 1,
      deniedGateScans: 1,
      publishedContent: 2,
      educationDeliveries: 5,
      queueWaiting: 3,
      openFeedback: 1,
      activeHomeCare: 2,
    };
  }
  return {};
}

describe('PatientEngagementPlusWorkspace', () => {
  it('renders summary, ABHA sessions and gate scans', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PatientEngagementPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Patient Engagement Plus')).toBe(true);
    expect(textIncludes(mounted.container, 'Linked ABHA')).toBe(true);
    expect(textIncludes(mounted.container, 'Denied gate scans')).toBe(true);
    expect(textIncludes(mounted.container, 'patient@abdm')).toBe(true);
    await clickButton(mounted.container, 'Gate scan');
    await flush();
    expect(textIncludes(mounted.container, 'PASS-123')).toBe(true);
    mounted.unmount();
  });

  it('creates an ABHA session', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PatientEngagementPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'ABHA patient ID', '11111111-1111-1111-1111-111111111111');
    await typeInto(mounted.container, 'ABHA address', 'newpatient@abdm');
    await clickButton(mounted.container, 'Create ABHA session');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/patient-engagement-plus/abha-sessions' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      abhaAddress: 'newpatient@abdm',
      sessionType: 'LINK',
    });
    mounted.unmount();
  });

  it('updates gate scan status', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PatientEngagementPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Gate scan');
    await flush();
    await clickButton(mounted.container, 'Allow');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/patient-engagement-plus/gate-scans/g1/status');
    expect(call?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'ALLOWED' });
    mounted.unmount();
  });
});
