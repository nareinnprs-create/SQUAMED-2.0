import { describe, expect, it } from 'vitest';
import { BloodBankPlusWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/blood-bank-plus/camps' && method === 'GET') {
    return [
      {
        id: 'c1',
        campName: 'World Blood Donor Camp',
        location: 'City Hall',
        campDate: '2026-02-10',
        organizer: 'Red Cross',
        targetUnits: 50,
        collectedUnits: 12,
        status: 'PLANNED',
      },
    ];
  }
  if (path === '/blood-bank-plus/camps' && method === 'POST') return { id: 'c2' };
  if (path === '/blood-bank-plus/donor-appointments') return [];
  if (path === '/blood-bank-plus/components' && method === 'GET') {
    return [
      {
        id: 'comp1',
        componentCode: 'PRBC-001',
        bloodGroup: 'O+',
        componentType: 'PRBC',
        expiryDate: '2026-03-01',
        storageLocation: 'Fridge A',
        status: 'AVAILABLE',
      },
    ];
  }
  if (path === '/blood-bank-plus/nat-tests' && method === 'GET') {
    return [
      {
        id: 'n1',
        componentId: 'comp1',
        testType: 'HIV',
        result: 'NON_REACTIVE',
        status: 'PENDING',
        testedAt: null,
      },
    ];
  }
  if (path === '/blood-bank-plus/nat-tests/n1/status') return { id: 'n1', status: 'REACTIVE' };
  if (path === '/blood-bank-plus/crossmatches') return [];
  if (path === '/blood-bank-plus/issues') return [];
  if (path === '/blood-bank-plus/returns') return [];
  if (path === '/blood-bank-plus/reactions' && method === 'GET') {
    return [
      {
        id: 'r1',
        patientId: null,
        issueId: null,
        reactionType: 'Febrile',
        severity: 'MILD',
        description: 'Fever after transfusion',
        status: 'REPORTED',
        reviewedBy: null,
        reviewedAt: null,
      },
    ];
  }
  if (path === '/blood-bank-plus/hemovigilance') return [];
  if (path === '/blood-bank-plus/eraktkosh') return [];
  if (path === '/blood-bank-plus/licence-register' && method === 'GET') {
    return [{ id: 'l1', licenceNo: 'BB-LIC-2026', validUntil: '2026-12-31', status: 'VALID' }];
  }
  if (path === '/blood-bank-plus/summary') {
    return {
      activeCamps: 1,
      bookedAppointments: 2,
      availableComponents: 3,
      pendingNatTests: 1,
      pendingCrossmatches: 0,
      openIssues: 0,
      pendingReturns: 0,
      openReactions: 1,
      pendingHemovigilance: 0,
      pendingEraktkosh: 0,
      validLicences: 1,
    };
  }
  return {};
}

describe('BloodBankPlusWorkspace', () => {
  it('renders summary, camps, components and reactions across tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<BloodBankPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Blood Bank & Transfusion Plus')).toBe(true);
    expect(textIncludes(mounted.container, 'Available components')).toBe(true);
    expect(textIncludes(mounted.container, 'World Blood Donor Camp')).toBe(true);
    await clickButton(mounted.container, 'Components');
    await flush();
    expect(textIncludes(mounted.container, 'PRBC-001')).toBe(true);
    await clickButton(mounted.container, 'Reactions');
    await flush();
    expect(textIncludes(mounted.container, 'Febrile')).toBe(true);
    mounted.unmount();
  });

  it('creates a donor camp', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<BloodBankPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Camp name', 'Camp Blood Drive');
    await typeInto(mounted.container, 'Camp date', '2026-03-05');
    await clickButton(mounted.container, 'Create camp');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/blood-bank-plus/camps' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      campName: 'Camp Blood Drive',
      campDate: '2026-03-05',
    });
    mounted.unmount();
  });

  it('marks a NAT test reactive', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<BloodBankPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'NAT');
    await flush();
    await clickButton(mounted.container, 'Reactive');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/blood-bank-plus/nat-tests/n1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'REACTIVE' });
    mounted.unmount();
  });
});
