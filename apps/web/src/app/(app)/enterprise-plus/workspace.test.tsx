import { describe, expect, it } from 'vitest';
import { EnterprisePlusWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/enterprise-plus/summary') {
    return {
      activeSharedServices: 3,
      openTransfers: 2,
      activePricingRules: 1,
      activeSsoConfigs: 1,
      successfulScimSyncs: 4,
      activeMfaPolicies: 2,
      activePamSessions: 1,
      openReleaseRings: 1,
      openConfigDrift: 1,
      publishedBenchmarks: 5,
      unpaidFranchiseBills: 2,
    };
  }
  if (path === '/enterprise-plus/shared-services' && method === 'GET') {
    return [
      {
        id: 'ss1',
        groupId: 'g1',
        hospitalId: 'h1',
        serviceCode: 'RAD-CORE',
        serviceName: 'Central radiology reporting',
        ownerDepartment: 'Radiology',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/enterprise-plus/shared-services' && method === 'POST') return { id: 'ss2' };
  if (path === '/enterprise-plus/inter-branch-transfers' && method === 'GET') {
    return [
      {
        id: 't1',
        groupId: 'g1',
        fromHospitalId: 'h1',
        toHospitalId: 'h2',
        itemName: 'MRI contrast',
        quantity: 12,
        valueInr: 48000,
        status: 'REQUESTED',
        requestedAt: '2026-12-25T08:00:00Z',
        completedAt: null,
      },
    ];
  }
  if (path === '/enterprise-plus/transfer-pricing' && method === 'GET') {
    return [{ id: 'p1', groupId: 'g1', serviceCode: 'RAD-CORE', pricingMethod: 'COST_PLUS', ratePct: 12.5, status: 'ACTIVE' }];
  }
  if (path === '/enterprise-plus/sso-configs' && method === 'GET') {
    return [
      {
        id: 's1',
        hospitalId: 'h1',
        providerName: 'Azure AD',
        protocol: 'OIDC',
        entityId: 'ent-1',
        metadataUrl: null,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/enterprise-plus/scim-syncs') return [];
  if (path === '/enterprise-plus/mfa-policies') return [];
  if (path === '/enterprise-plus/pam-sessions') return [];
  if (path === '/enterprise-plus/release-rings') return [];
  if (path === '/enterprise-plus/config-drift') return [];
  if (path === '/enterprise-plus/benchmarks') return [];
  if (path === '/enterprise-plus/franchise-billing') return [];
  if (path.includes('/status') && method === 'PATCH') return { id: 's1', status: 'INACTIVE' };
  return {};
}

describe('EnterprisePlusWorkspace', () => {
  it('renders summary, shared services and switches tabs with status action', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<EnterprisePlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Enterprise Plus')).toBe(true);
    expect(textIncludes(mounted.container, 'Active shared services')).toBe(true);
    expect(textIncludes(mounted.container, 'Central radiology reporting')).toBe(true);

    await clickButton(mounted.container, 'Transfers');
    await flush();
    expect(textIncludes(mounted.container, 'MRI contrast')).toBe(true);

    await clickButton(mounted.container, 'SSO');
    await flush();
    expect(textIncludes(mounted.container, 'Azure AD')).toBe(true);

    await clickButton(mounted.container, 'Disable SSO');
    await flush();
    await flush();
    const statusCall = fixture.calls.find(
      (c) => c.path === '/enterprise-plus/sso-configs/s1/status' && c.options?.method === 'PATCH',
    );
    expect(statusCall).toBeTruthy();
    expect(JSON.parse(String(statusCall?.options?.body))).toEqual({ status: 'INACTIVE' });

    mounted.unmount();
  }, 20000);

  it('creates a shared service', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<EnterprisePlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Shared group ID', 'g1');
    await typeInto(mounted.container, 'Service code', 'LAB-OUT');
    await typeInto(mounted.container, 'Service name', 'Outsourced histopathology');
    await typeInto(mounted.container, 'Owner department', 'Laboratory');
    await clickButton(mounted.container, 'Create shared service');
    await flush();
    await flush();

    const call = fixture.calls.find(
      (c) => c.path === '/enterprise-plus/shared-services' && c.options?.method === 'POST',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      groupId: 'g1',
      serviceCode: 'LAB-OUT',
      serviceName: 'Outsourced histopathology',
      ownerDepartment: 'Laboratory',
    });
    mounted.unmount();
  }, 20000);
});
