import { describe, expect, it } from 'vitest';
import { SecurityOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/security-ops/summary') {
    return {
      openCriticalHighVulnerabilities: 2,
      openIncidents: 1,
      pendingAccessReviews: 1,
      overdueKeyRotations: 1,
      failedDrDrills: 0,
      compliantResidencyAttestations: 1,
    };
  }
  if (path === '/security-ops/vulnerabilities' && method === 'GET') {
    return [
      {
        id: 'v1',
        hospitalId: 'h1',
        scanType: 'VAPT',
        title: 'SQL injection in billing export',
        severity: 'CRITICAL',
        asset: 'billing-api',
        status: 'OPEN',
        foundAt: '2026-12-01T10:00:00Z',
        dueDate: '2026-12-20',
        owner: 'SecOps',
      },
    ];
  }
  if (path === '/security-ops/vulnerabilities' && method === 'POST') {
    return { id: 'v2', hospitalId: 'h1', scanType: 'SAST', title: 'Hardcoded secret in config', severity: 'HIGH', status: 'OPEN' };
  }
  if (path === '/security-ops/incidents' && method === 'GET') {
    return [
      {
        id: 'i1',
        hospitalId: 'h1',
        title: 'Suspicious admin login',
        incidentType: 'UNAUTHORIZED_ACCESS',
        severity: 'HIGH',
        status: 'OPEN',
        detectedAt: '2026-12-10T08:00:00Z',
        dpdpNotified: false,
      },
    ];
  }
  if (path === '/security-ops/access-reviews' && method === 'GET') {
    return [
      {
        id: 'a1',
        hospitalId: 'h1',
        reviewPeriod: 'Q4-2026',
        scope: 'EMR roles',
        reviewer: 'DPO',
        status: 'PENDING',
      },
    ];
  }
  if (path === '/security-ops/key-rotations' && method === 'GET') {
    return [
      {
        id: 'k1',
        hospitalId: 'h1',
        keyName: 'jwt-signing-key',
        keyType: 'JWT',
        status: 'OVERDUE',
        nextRotationDue: '2026-11-30',
      },
    ];
  }
  if (path === '/security-ops/dr-drills' && method === 'GET') {
    return [
      {
        id: 'd1',
        hospitalId: 'h1',
        drillType: 'BACKUP_RESTORE',
        scheduledDate: '2026-12-22',
        status: 'SCHEDULED',
      },
    ];
  }
  if (path === '/security-ops/residency' && method === 'GET') {
    return [
      {
        id: 'r1',
        hospitalId: 'h1',
        region: 'ap-south-1',
        cloudProvider: 'AWS Mumbai',
        dataCategories: 'PHI, audit logs',
        status: 'COMPLIANT',
        attestedBy: 'CISO',
        validUntil: '2027-03-31',
      },
    ];
  }
  return {};
}

describe('SecurityOpsWorkspace', () => {
  it('renders summary and tabs, creates a vulnerability and updates its status', async () => {
    const api = fixtureApi(fixtures);
    const mounted = mount(<SecurityOpsWorkspace apiFetch={api.apiFetch} />);
    await flush();
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Open critical/high vulns')).toBe(true);
    expect(textIncludes(mounted.container, 'Open incidents')).toBe(true);
    expect(textIncludes(mounted.container, 'SQL injection in billing export')).toBe(true);
    expect(textIncludes(mounted.container, 'billing-api')).toBe(true);

    await clickButton(mounted.container, 'New vulnerability');
    await flush();
    await typeInto(document.body, 'Title', 'Hardcoded secret in config');
    await typeInto(document.body, 'Asset', 'config-service');
    await clickButton(document.body, 'Save vulnerability');
    await flush();
    await flush();

    const createCall = api.calls.find(
      (entry) => entry.path === '/security-ops/vulnerabilities' && entry.options?.method === 'POST',
    );
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      scanType: 'VAPT',
      title: 'Hardcoded secret in config',
      severity: 'HIGH',
      asset: 'config-service',
    });
    expect(textIncludes(mounted.container, 'Vulnerability recorded')).toBe(true);

    await clickButton(mounted.container, 'Triage');
    await flush();
    const statusCall = api.calls.find(
      (entry) => entry.path === '/security-ops/vulnerabilities/v1/status' && entry.options?.method === 'PATCH',
    );
    expect(statusCall).toBeTruthy();

    await clickButton(mounted.container, 'Incidents');
    await flush();
    expect(textIncludes(mounted.container, 'Suspicious admin login')).toBe(true);
    await clickButton(mounted.container, 'Access reviews');
    await flush();
    expect(textIncludes(mounted.container, 'Q4-2026')).toBe(true);
    await clickButton(mounted.container, 'Key rotations');
    await flush();
    expect(textIncludes(mounted.container, 'jwt-signing-key')).toBe(true);
    await clickButton(mounted.container, 'DR drills');
    await flush();
    expect(textIncludes(mounted.container, 'Backup restore')).toBe(true);
    await clickButton(mounted.container, 'Residency');
    await flush();
    expect(textIncludes(mounted.container, 'AWS Mumbai')).toBe(true);

    mounted.unmount();
  }, 20000);
});
