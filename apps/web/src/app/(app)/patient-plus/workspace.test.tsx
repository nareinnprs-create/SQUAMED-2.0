import { describe, expect, it } from 'vitest';
import { PatientPlusWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/patient-plus/attendant-passes' && method === 'GET') {
    return [
      {
        id: 'ap1',
        patientId: '11111111-1111-1111-1111-111111111111',
        attendantName: 'Asha Rao',
        relation: 'Sister',
        phone: '9876543210',
        passCode: 'AP-12345678',
        ward: 'Cardiology',
        validFrom: '2026-01-01T10:00:00Z',
        validUntil: '2026-01-02T10:00:00Z',
        status: 'ISSUED',
      },
    ];
  }
  if (path === '/patient-plus/attendant-passes' && method === 'POST') return { id: 'ap2' };
  if (path === '/patient-plus/attendant-passes/ap1/status' && method === 'PATCH') return { id: 'ap1', status: 'ACTIVE' };
  if (path === '/patient-plus/international-desk') {
    if (method === 'GET') {
      return [
        {
          id: 'id1',
          patientName: 'John Doe',
          country: 'Kenya',
          passportNo: 'P123456',
          languageCode: 'en',
          serviceRequested: 'Cardiac consult',
          coordinatorId: null,
          status: 'OPEN',
        },
      ];
    }
    return { id: 'id2' };
  }
  if (path === '/patient-plus/price-transparency') {
    if (method === 'GET') {
      return [
        {
          id: 'pr1',
          itemOrPackage: 'MRI Brain',
          category: 'Imaging',
          indicativePriceInr: 8500,
          notes: null,
          status: 'PUBLISHED',
        },
      ];
    }
    return { id: 'pr2' };
  }
  if (path === '/patient-plus/queue-wait') return method === 'GET' ? [] : { id: 'q2' };
  if (path === '/patient-plus/education') return method === 'GET' ? [] : { id: 'e2' };
  if (path === '/patient-plus/home-care') return method === 'GET' ? [] : { id: 'h2' };
  if (path === '/patient-plus/summary') {
    return {
      activePasses: 1,
      openInternationalCases: 2,
      publishedPriceItems: 3,
      queuedWaits: 4,
      educationCompleted: 5,
      openHomeCareRequests: 6,
    };
  }
  return {};
}

describe('PatientPlusWorkspace', () => {
  it('renders summary, attendant passes and international cases', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PatientPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active passes')).toBe(true);
    expect(textIncludes(mounted.container, 'Open home care requests')).toBe(true);
    expect(textIncludes(mounted.container, 'AP-12345678')).toBe(true);
    await clickButton(mounted.container, 'International desk');
    await flush();
    expect(textIncludes(mounted.container, 'John Doe')).toBe(true);
    mounted.unmount();
  });

  it('issues an attendant pass and activates an existing pass', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PatientPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Pass patient ID', '11111111-1111-1111-1111-111111111111');
    await typeInto(mounted.container, 'Attendant name', 'Ravi Kumar');
    await typeInto(mounted.container, 'Valid until', '2026-12-31T18:00');
    await clickButton(mounted.container, 'Issue pass');
    await flush();

    const createCall = fixture.calls.find((c) => c.path === '/patient-plus/attendant-passes' && c.options?.method === 'POST');
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      attendantName: 'Ravi Kumar',
    });

    await clickButton(mounted.container, 'Activate');
    await flush();
    const patchCall = fixture.calls.find((c) => c.path === '/patient-plus/attendant-passes/ap1/status' && c.options?.method === 'PATCH');
    expect(patchCall).toBeTruthy();
    expect(JSON.parse(String(patchCall?.options?.body))).toMatchObject({ status: 'ACTIVE' });
    mounted.unmount();
  });
});
