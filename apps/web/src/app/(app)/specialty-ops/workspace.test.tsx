import { describe, expect, it } from 'vitest';
import { SpecialtyOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/specialty-ops/clinics' && method === 'GET') {
    return [
      {
        id: 'c1',
        code: 'CARDIOLOGY',
        name: 'Cardiology Clinic',
        department: 'Cardiology',
        headDoctor: 'Dr. A. Deshmukh',
        room: 'OPD-101',
        scheduleSummary: 'Mon/Wed/Fri 09:00-13:00',
        active: true,
      },
    ];
  }
  if (path === '/specialty-ops/clinics' && method === 'POST') return { id: 'c2' };
  if (path === '/specialty-ops/referrals' && method === 'GET') {
    return [
      {
        id: 'r1',
        patientId: '11111111-1111-1111-1111-111111111111',
        fromDepartment: 'General Medicine',
        toSpecialty: 'CARDIOLOGY',
        reason: 'Chest pain evaluation',
        priority: 'URGENT',
        status: 'REFERRED',
        referredAt: '2026-01-01T10:00:00Z',
        acceptedAt: null,
      },
    ];
  }
  if (path === '/specialty-ops/referrals' && method === 'POST') return { id: 'r2' };
  if (path.startsWith('/specialty-ops/referrals/') && method === 'PATCH') return { id: 'r1' };
  if (path === '/specialty-ops/protocols') return [];
  if (path === '/specialty-ops/visits') return [];
  if (path === '/specialty-ops/care-plans') return [];
  if (path === '/specialty-ops/registry') return [];
  if (path === '/specialty-ops/summary') {
    return {
      activeClinics: 20,
      pendingReferrals: 1,
      activeProtocols: 0,
      completedVisits: 0,
      activeCarePlans: 0,
      enrolledRegistries: 0,
    };
  }
  return {};
}

describe('SpecialtyOpsWorkspace', () => {
  it('renders summary, clinics and referrals', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SpecialtyOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active clinics')).toBe(true);
    expect(textIncludes(mounted.container, 'Cardiology Clinic')).toBe(true);
    await clickButton(mounted.container, 'Referrals');
    await flush();
    expect(textIncludes(mounted.container, 'Chest pain evaluation')).toBe(true);
    mounted.unmount();
  });

  it('creates a referral', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SpecialtyOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Referrals');
    await flush();
    await typeInto(mounted.container, 'Referral patient ID', '11111111-1111-1111-1111-111111111111');
    await typeInto(mounted.container, 'To specialty', 'NEUROLOGY');
    await clickButton(mounted.container, 'Create referral');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/specialty-ops/referrals' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      toSpecialty: 'NEUROLOGY',
    });
    mounted.unmount();
  });

  it('accepts a referral', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SpecialtyOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Referrals');
    await flush();
    await clickButton(mounted.container, 'Accept');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/specialty-ops/referrals/r1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'ACCEPTED' });
    mounted.unmount();
  });
});
