import { describe, expect, it } from 'vitest';
import { EnterpriseOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/enterprise-ops/sso-providers' && method === 'GET') {
    return [
      {
        id: 'sso1',
        providerName: 'Okta SAML',
        protocol: 'SAML',
        metadataUrl: 'https://idp.example.com/metadata',
        clientId: null,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/enterprise-ops/sso-providers' && method === 'POST') return { id: 'sso2' };
  if (path === '/enterprise-ops/scim-syncs') return [];
  if (path === '/enterprise-ops/mfa-enrollments') return [];
  if (path === '/enterprise-ops/pam-sessions') return [];
  if (path === '/enterprise-ops/break-glass' && method === 'GET') {
    return [
      {
        id: 'bg1',
        userId: '11111111-1111-1111-1111-111111111111',
        patientId: '22222222-2222-2222-2222-222222222222',
        reason: 'Emergency trauma access',
        status: 'REQUESTED',
        approvedBy: null,
        approvedAt: null,
        expiresAt: null,
      },
    ];
  }
  if (path === '/enterprise-ops/break-glass' && method === 'POST') return { id: 'bg2' };
  if (path === '/enterprise-ops/shared-services') return [];
  if (path === '/enterprise-ops/transfer-orders') return [];
  if (path === '/enterprise-ops/franchise-invoices') return [];
  if (path === '/enterprise-ops/benchmarks') return [];
  if (path === '/enterprise-ops/release-rings') return [];
  if (path === '/enterprise-ops/config-drift') return [];
  if (path === '/enterprise-ops/summary') {
    return {
      activeSsoProviders: 1,
      scimFailed: 0,
      enrolledMfa: 2,
      activePamSessions: 1,
      pendingBreakGlass: 1,
      approvedBreakGlass: 0,
      activeSharedServices: 3,
      inTransitTransfers: 0,
      openFranchiseInvoices: 0,
      openDrift: 1,
      plannedReleases: 0,
    };
  }
  return {};
}

describe('EnterpriseOpsWorkspace', () => {
  it('renders summary and SSO providers', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<EnterpriseOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Enterprise Operations Depth')).toBe(true);
    expect(textIncludes(mounted.container, 'Active SSO providers')).toBe(true);
    expect(textIncludes(mounted.container, 'Enrolled MFA')).toBe(true);
    expect(textIncludes(mounted.container, 'Okta SAML')).toBe(true);
    mounted.unmount();
  });

  it('creates an SSO provider', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<EnterpriseOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Provider name', 'Azure OIDC');
    await typeInto(mounted.container, 'Metadata URL', 'https://login.example.com/meta');
    await clickButton(mounted.container, 'Add SSO provider');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/enterprise-ops/sso-providers' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      providerName: 'Azure OIDC',
      protocol: 'SAML',
      metadataUrl: 'https://login.example.com/meta',
    });
    mounted.unmount();
  });

  it('approves break-glass access with an approver', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<EnterpriseOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Break-glass');
    await flush();
    expect(textIncludes(mounted.container, 'Emergency trauma access')).toBe(true);
    await typeInto(mounted.container, 'Approver user ID', '33333333-3333-3333-3333-333333333333');
    await clickButton(mounted.container, 'Approve');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/enterprise-ops/break-glass/bg1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      status: 'APPROVED',
      approvedBy: '33333333-3333-3333-3333-333333333333',
    });
    mounted.unmount();
  });
});
