import { describe, expect, it } from 'vitest';
import { SecurityConsoleWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/security-console/siem-alerts' && method === 'GET') {
    return [
      {
        id: 'si1',
        source: 'EDR',
        severity: 'CRITICAL',
        alertType: 'Ransomware beacon',
        status: 'OPEN',
        occurredAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/security-console/siem-alerts' && method === 'POST') return { id: 'si2' };
  if (path === '/security-console/soc-tickets') return [];
  if (path === '/security-console/waf-policies') return [];
  if (path === '/security-console/ddos-events') return [];
  if (path === '/security-console/pam-approvals' && method === 'GET') {
    return [
      {
        id: 'p1',
        userId: null,
        resourceName: 'prod-db-readonly',
        reason: 'Incident triage',
        status: 'PENDING',
        approvedBy: null,
        approvedAt: null,
      },
    ];
  }
  if (path === '/security-console/pam-approvals' && method === 'POST') return { id: 'p2' };
  if (path.startsWith('/security-console/pam-approvals/') && method === 'PATCH') return { id: 'p1', status: 'APPROVED' };
  if (path === '/security-console/break-glass-reviews') return [];
  if (path === '/security-console/sbom-scans') return [];
  if (path === '/security-console/vulnerability-scans') return [];
  if (path === '/security-console/red-team') return [];
  if (path === '/security-console/forensics') return [];
  if (path === '/security-console/key-rotations') return [];
  if (path === '/security-console/tenant-checks') return [];
  if (path === '/security-console/summary') {
    return {
      openSiemAlerts: 1,
      criticalSiemAlerts: 1,
      openSocTickets: 2,
      activeWafPolicies: 3,
      ongoingDdosEvents: 0,
      pendingPamApprovals: 1,
      pendingBreakGlassReviews: 0,
      vulnerableSbomScans: 1,
      criticalVulnerabilities: 4,
      openRedTeamFindings: 1,
      openForensicsCases: 0,
      keysDueRotation: 1,
      failedTenantChecks: 0,
    };
  }
  return {};
}

describe('SecurityConsoleWorkspace', () => {
  it('renders summary and SIEM alerts', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SecurityConsoleWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Open SIEM alerts')).toBe(true);
    expect(textIncludes(mounted.container, 'Critical vulnerabilities')).toBe(true);
    expect(textIncludes(mounted.container, 'Ransomware beacon')).toBe(true);
    mounted.unmount();
  });

  it('creates a PAM approval and approves it', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SecurityConsoleWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'PAM');
    await flush();
    expect(textIncludes(mounted.container, 'prod-db-readonly')).toBe(true);

    await typeInto(mounted.container, 'PAM user ID', '22222222-2222-2222-2222-222222222222');
    await typeInto(mounted.container, 'PAM resource', 'prod-db-admin');
    await typeInto(mounted.container, 'PAM reason', 'Break-fix');
    await clickButton(mounted.container, 'Request approval');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/security-console/pam-approvals' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      userId: '22222222-2222-2222-2222-222222222222',
      resourceName: 'prod-db-admin',
      reason: 'Break-fix',
    });

    await clickButton(mounted.container, 'Approve');
    await flush();
    const patch = fixture.calls.find((c) => c.path === '/security-console/pam-approvals/p1/status' && c.options?.method === 'PATCH');
    expect(patch).toBeTruthy();
    expect(JSON.parse(String(patch?.options?.body))).toMatchObject({ status: 'APPROVED' });
    mounted.unmount();
  });
});
