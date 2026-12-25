import { describe, expect, it } from 'vitest';
import { CommunityOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const camp = {
  id: 'c1',
  campCode: 'CAMP-20261225-AB12',
  title: 'Village BP Screening',
  campType: 'SCREENING',
  location: 'Panchayat Hall',
  villageOrWard: 'Ward 4',
  plannedDate: '2026-12-28',
  status: 'PLANNED',
  expectedBeneficiaries: 120,
  actualBeneficiaries: null,
  notes: null,
};

const partner = {
  id: 'pt1',
  name: 'Sunrise Diagnostics',
  partnerType: 'DIAGNOSTIC',
  contactPerson: 'Ravi Kumar',
  phone: '9876543210',
  address: 'MG Road',
  city: 'Pune',
  status: 'ACTIVE',
  notes: null,
};

function fixtures(path: string): unknown {
  if (path === '/community-ops/summary') {
    return {
      plannedCamps: 1,
      ongoingCamps: 0,
      screeningsTotal: 0,
      highRiskReferred: 0,
      homeVisitsScheduled: 0,
      activePartners: 1,
      openReferrals: 0,
    };
  }
  if (path === '/community-ops/camps') return [camp];
  if (path === '/community-ops/screenings') return [];
  if (path === '/community-ops/home-visits') return [];
  if (path === '/community-ops/partners') return [partner];
  if (path === '/community-ops/referrals') return [];
  return {};
}

describe('CommunityOpsWorkspace', () => {
  it('renders summary cards and seeded outreach camps', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<CommunityOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Planned camps')).toBe(true);
    expect(textIncludes(mounted.container, 'High-risk referred')).toBe(true);
    expect(textIncludes(mounted.container, 'Open referrals')).toBe(true);
    expect(textIncludes(mounted.container, 'Village BP Screening')).toBe(true);
    expect(textIncludes(mounted.container, 'CAMP-20261225-AB12')).toBe(true);
    expect(textIncludes(mounted.container, 'PLANNED')).toBe(true);
    mounted.unmount();
  });

  it('creates an outreach camp through the API', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/community-ops/camps' && options?.method === 'POST') {
        return { ...camp, id: 'c2', title: 'School Eye Camp', campType: 'SCHOOL' };
      }
      return fixtures(path);
    });
    const mounted = mount(<CommunityOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Camp title', 'School Eye Camp');
    await typeInto(mounted.container, 'Expected beneficiaries', '80');
    await clickButton(mounted.container, 'Create camp');
    await flush();

    const call = fixture.calls.find(
      (entry) => entry.path === '/community-ops/camps' && entry.options?.method === 'POST',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      title: 'School Eye Camp',
      campType: 'SCREENING',
      expectedBeneficiaries: 80,
    });
    mounted.unmount();
  });
});
