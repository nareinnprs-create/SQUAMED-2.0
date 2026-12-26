import { describe, expect, it } from 'vitest';
import { SecurityPlusWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/security-plus/zero-trust' && method === 'GET') {
    return [
      {
        id: 'zt1',
        policyName: 'Zero trust clinical access',
        scope: 'Clinical applications',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/security-plus/zero-trust' && method === 'POST') return { id: 'zt2' };
  if (path === '/security-plus/siem-events' && method === 'GET') {
    return [
      {
        id: 's1',
        source: 'EDR',
        severity: 'CRITICAL',
        eventType: 'Ransomware beacon',
        status: 'OPEN',
        occurredAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/security-plus/siem-events' && method === 'POST') return { id: 's2' };
  if (path === '/security-plus/soc-incidents' && method === 'GET') {
    return [
      {
        id: 'soc1',
        title: 'Suspicious admin login',
        severity: 'HIGH',
        status: 'OPEN',
        assignedTo: null,
        openedAt: '2026-01-02T10:00:00Z',
      },
    ];
  }
  if (path === '/security-plus/restore-drills' && method === 'GET') {
    return [
      {
        id: 'r1',
        backupId: null,
        rpoMinutes: 15,
        rtoMinutes: 60,
        status: 'PLANNED',
        executedAt: null,
        evidenceRef: null,
      },
    ];
  }
  if (path === '/security-plus/summary') {
    return {
      activeZeroTrust: 1,
      openSiemEvents: 1,
      openSocIncidents: 1,
      activeWafRules: 2,
      pamRotationDue: 0,
      completedBackups: 3,
      completedRestoreDrills: 1,
      openIncidents: 1,
      pendingBreaches: 0,
      vulnerableSbom: 2,
    };
  }
  if (method === 'GET') return [];
  return { id: 'new' };
}

describe('SecurityPlusWorkspace', () => {
  it('renders summary, zero trust policies, SIEM events and SOC incidents', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SecurityPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Security, Resilience & Assurance Plus')).toBe(true);
    expect(textIncludes(mounted.container, 'Active zero trust policies')).toBe(true);
    expect(textIncludes(mounted.container, 'Vulnerable SBOM components')).toBe(true);
    expect(textIncludes(mounted.container, 'Zero trust clinical access')).toBe(true);
    await clickButton(mounted.container, 'SIEM');
    await flush();
    expect(textIncludes(mounted.container, 'Ransomware beacon')).toBe(true);
    await clickButton(mounted.container, 'SOC incidents');
    await flush();
    expect(textIncludes(mounted.container, 'Suspicious admin login')).toBe(true);
    await clickButton(mounted.container, 'Key custody');
    await flush();
    expect(textIncludes(mounted.container, 'No key custody records.')).toBe(true);
    mounted.unmount();
  });

  it('creates a zero trust policy and a critical SIEM event', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SecurityPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Policy name', 'Just-in-time admin access');
    await typeInto(mounted.container, 'Scope', 'Infrastructure');
    await clickButton(mounted.container, 'Create policy');
    await flush();

    const policyCall = fixture.calls.find((c) => c.path === '/security-plus/zero-trust' && c.options?.method === 'POST');
    expect(policyCall).toBeTruthy();
    expect(JSON.parse(String(policyCall?.options?.body))).toMatchObject({
      policyName: 'Just-in-time admin access',
      scope: 'Infrastructure',
    });

    await clickButton(mounted.container, 'SIEM');
    await flush();
    await typeInto(mounted.container, 'Source', 'Firewall');
    await typeInto(mounted.container, 'Event type', 'Outbound exfil attempt');
    await chooseOption(mounted.container, 'Severity', 'CRITICAL');
    await clickButton(mounted.container, 'Create SIEM event');
    await flush();

    const siemCall = fixture.calls.find((c) => c.path === '/security-plus/siem-events' && c.options?.method === 'POST');
    expect(siemCall).toBeTruthy();
    expect(JSON.parse(String(siemCall?.options?.body))).toMatchObject({
      source: 'Firewall',
      severity: 'CRITICAL',
      eventType: 'Outbound exfil attempt',
    });
    mounted.unmount();
  });

  it('transitions zero trust, SOC incident and restore drill statuses', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SecurityPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Pause');
    await flush();
    const pauseCall = fixture.calls.find((c) => c.path === '/security-plus/zero-trust/zt1/status');
    expect(pauseCall?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(pauseCall?.options?.body))).toEqual({ status: 'INACTIVE' });

    await clickButton(mounted.container, 'SOC incidents');
    await flush();
    await clickButton(mounted.container, 'Investigate');
    await flush();
    const socCall = fixture.calls.find((c) => c.path === '/security-plus/soc-incidents/soc1/status');
    expect(JSON.parse(String(socCall?.options?.body))).toEqual({ status: 'INVESTIGATING' });

    await clickButton(mounted.container, 'Restore drills');
    await flush();
    await clickButton(mounted.container, 'Mark completed');
    await flush();
    const restoreCall = fixture.calls.find((c) => c.path === '/security-plus/restore-drills/r1/status');
    expect(JSON.parse(String(restoreCall?.options?.body))).toEqual({ status: 'COMPLETED' });
    mounted.unmount();
  });
});
