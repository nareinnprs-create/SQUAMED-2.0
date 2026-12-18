import { act } from 'react';
import { describe, expect, it } from 'vitest';
import { GroupWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/group/groups' && method === 'GET') {
    return [
      {
        id: 'g1',
        code: 'SHG',
        name: 'Squamed Health Group',
        hospitals: [
          { id: 'h1', name: 'Squamed Demo Hospital', code: 'SDH' },
          { id: 'h2', name: 'Squamed North Hospital', code: 'SNH' },
        ],
      },
      {
        id: 'g2',
        code: 'NEW',
        name: 'New Group',
        hospitals: [
          { id: 'h1', name: 'Squamed Demo Hospital', code: 'SDH' },
          { id: 'h2', name: 'Squamed North Hospital', code: 'SNH' },
        ],
      },
    ];
  }
  if (path === '/group/groups' && method === 'POST') return { id: 'g2', code: 'NEW', name: 'New Group', hospitals: [] };
  if (path === '/group/hospitals') return [
    { id: 'h1', name: 'Squamed Demo Hospital', code: 'SDH' },
    { id: 'h2', name: 'Squamed North Hospital', code: 'SNH' },
    { id: 'h3', name: 'Squamed South Hospital', code: 'SSH' },
  ];
  if (path.startsWith('/hospital-config/hospitals')) return [{ id: 'h1', name: 'Squamed Demo Hospital', code: 'SDH' }];
  if (path.includes('/hospitals/') && method === 'POST') return { id: 'g2', code: 'NEW', name: 'New Group', hospitals: [] };
  if (path.includes('/consolidation')) return { totalRevenue: 25000, totalExpenses: 5000, totalNet: 20000, hospitals: [{ hospitalName: 'Squamed Demo Hospital', revenue: 25000 }] };
  if (path.includes('/intercompany')) return [];
  if (path.includes('/transfer-recommendations')) return [];
  if (path.includes('/intelligence')) return { hospitals: [] };
  if (path.includes('/benchmarks')) return { rows: [] };
  if (path.startsWith('/group/referrals') && method === 'GET') {
    return [
      {
        id: 'r1',
        patientId: 'p1',
        fromHospitalId: 'h1',
        toHospitalId: 'h2',
        reason: 'Cardiology opinion',
        status: 'PENDING',
      },
    ];
  }
  if (path.startsWith('/group/referrals') && method === 'POST') return { id: 'r2', patientId: 'p1', status: 'PENDING' };
  if (path.includes('/referrals/') && method === 'PATCH') return { id: 'r1', status: 'ACCEPTED' };
  if (path.includes('/directory')) return [];
  if (path.startsWith('/patients?')) return [{ id: 'p1', mrn: 'MRN1', firstName: 'Test', lastName: 'Patient' }];
  if (path.startsWith('/consents') && method === 'GET') {
    return [{ id: 'c1', patientId: 'p1', purpose: 'data_sharing', status: 'granted', scope: 'cross_hospital' }];
  }
  if (path.startsWith('/consents') && method === 'POST') return { id: 'c2', patientId: 'p1', purpose: 'data_sharing', status: 'granted' };
  if (path.includes('/share-candidates')) return [{ patientId: 'p2', mrn: 'MRN2', name: 'Other Patient', matchReason: 'QID', score: 100 }];
  if (path.includes('/share') && method === 'POST') return { id: 's1', patientId: 'p1', toHospitalId: 'h2', status: 'ACTIVE' };
  if (path.includes('/revoke') && method === 'POST') return { id: 's1', patientId: 'p1', toHospitalId: 'h2', status: 'REVOKED' };
  if (path.endsWith('/config') && method === 'PUT') return { type: 'working-hours', source: 'group', documentVersion: 2, content: { timezone: 'Asia/Kolkata' } };
  if (path.startsWith('/group/config/')) return { type: 'working-hours', source: 'group', documentVersion: 1, content: { timezone: 'Asia/Kolkata' } };
  return {};
}

describe('GroupWorkspace', () => {
  it('shows the consolidated revenue and the hospital', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<GroupWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await flush();
    expect(textIncludes(mounted.container, '₹25,000.00')).toBe(true);
    expect(textIncludes(mounted.container, 'Squamed Demo Hospital')).toBe(true);
    mounted.unmount();
  });

  it('creates a group, publishes and resolves config, shares with consent and handles referrals', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<GroupWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await flush();

    await typeInto(mounted.container, 'Group code', 'NEW');
    await typeInto(mounted.container, 'Group name', 'New Group');
    await clickButton(mounted.container, 'Create group');
    await flush();
    const createCall = fixture.calls.find((call) => call.path === '/group/groups' && call.options?.method === 'POST');
    expect(JSON.parse(String(createCall?.options?.body))).toEqual({ code: 'NEW', name: 'New Group' });

    await chooseOption(mounted.container, 'Hospital to attach', 'h3');
    await clickButton(mounted.container, 'Attach hospital');
    await flush();
    expect(fixture.calls.some((call) => call.path === '/group/groups/g2/hospitals/h3' && call.options?.method === 'POST')).toBe(true);

    await clickButton(mounted.container, 'Publish group config');
    await flush();
    const publishCall = fixture.calls.find((call) => call.path === '/group/groups/g2/config' && call.options?.method === 'PUT');
    const publishBody = JSON.parse(String(publishCall?.options?.body));
    expect(publishBody.type).toBe('working-hours');
    expect(publishBody.content.timezone).toBeTruthy();

    await clickButton(mounted.container, 'Resolve config');
    await flush();
    expect(fixture.calls.some((call) => call.path.startsWith('/group/config/working-hours'))).toBe(true);
    expect(textIncludes(mounted.container, 'Resolved working-hours from group')).toBe(true);

    await typeInto(mounted.container, 'Find patient', 'Test');
    await clickButton(mounted.container, 'Search patient');
    await flush();
    const patientButton = Array.from(mounted.container.querySelectorAll('button')).find((entry) => entry.textContent?.includes('Test Patient'));
    await act(async () => {
      patientButton?.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));
    });
    await flush();
    await chooseOption(mounted.container, 'Share to hospital', 'h2');
    await flush();
    await chooseOption(mounted.container, 'Consent', 'c1');
    await clickButton(mounted.container, 'Share record');
    await flush();
    const shareCall = fixture.calls.find((call) => call.path === '/group/patients/p1/share' && call.options?.method === 'POST');
    expect(JSON.parse(String(shareCall?.options?.body))).toEqual({ toHospitalId: 'h2', consentId: 'c1' });
    expect(textIncludes(mounted.container, 'Patient record shared')).toBe(true);

    await clickButton(mounted.container, 'Revoke');
    await flush();
    expect(fixture.calls.some((call) => call.path === '/group/shares/s1/revoke' && call.options?.method === 'POST')).toBe(true);

    await chooseOption(mounted.container, 'Referral patient', 'p1');
    await chooseOption(mounted.container, 'Refer to hospital', 'h2');
    await typeInto(mounted.container, 'Reason', 'Cardiology opinion');
    await clickButton(mounted.container, 'Create referral');
    await flush();
    const referralCall = fixture.calls.find((call) => call.path === '/group/referrals' && call.options?.method === 'POST');
    expect(JSON.parse(String(referralCall?.options?.body))).toMatchObject({ patientId: 'p1', toHospitalId: 'h2', reason: 'Cardiology opinion' });

    await clickButton(mounted.container, 'Accept');
    await flush();
    const decideCall = fixture.calls.find((call) => call.path === '/group/referrals/r1/status' && call.options?.method === 'PATCH');
    expect(JSON.parse(String(decideCall?.options?.body))).toEqual({ status: 'ACCEPTED' });

    mounted.unmount();
  }, 20000);
});
