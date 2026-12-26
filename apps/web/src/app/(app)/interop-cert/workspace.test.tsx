import { describe, expect, it } from 'vitest';
import { InteropCertWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/interop-cert/interfaces' && method === 'GET') {
    return [
      {
        id: 'if1',
        interfaceCode: 'LAB-HL7',
        interfaceName: 'Lab HL7 Feed',
        protocol: 'HL7V2',
        direction: 'INBOUND',
        owner: 'Integration Team',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/interop-cert/interfaces' && method === 'POST') return { id: 'if2' };
  if (path === '/interop-cert/credentials' && method === 'GET') {
    return [
      {
        id: 'cr1',
        interfaceId: 'if1',
        credentialType: 'OAUTH',
        vaultRef: 'vault://interop/lab',
        expiresAt: null,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/interop-cert/checklists') return [];
  if (path === '/interop-cert/tests') {
    return [
      {
        id: 'ts1',
        interfaceId: 'if1',
        testName: 'ADT A01 round-trip',
        environment: 'UAT',
        result: 'FAIL',
        status: 'FAILED',
        executedAt: '2026-01-02T10:00:00Z',
        evidenceRef: 's3://evidence/adt',
      },
    ];
  }
  if (path === '/interop-cert/certifications') {
    return [
      {
        id: 'ce1',
        interfaceCode: 'LAB-HL7',
        certificationType: 'ADAPTER',
        certificateRef: 'CERT-2026-01',
        validUntil: '2027-01-01',
        status: 'CERTIFIED',
        certifiedAt: '2026-01-03T10:00:00Z',
      },
    ];
  }
  if (path === '/interop-cert/replays') return [];
  if (path === '/interop-cert/reconciliations') return [];
  if (path === '/interop-cert/rate-limits') return [];
  if (path === '/interop-cert/summary') {
    return {
      totalInterfaces: 1,
      activeInterfaces: 1,
      activeCredentials: 1,
      pendingChecklists: 0,
      failedTests: 1,
      certifiedAdapters: 1,
      queuedReplays: 0,
      reconciliationMismatches: 0,
      activeRateLimits: 0,
    };
  }
  return {};
}

describe('InteropCertWorkspace', () => {
  it('renders summary, interfaces and tests', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<InteropCertWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active interfaces')).toBe(true);
    expect(textIncludes(mounted.container, 'Failed tests')).toBe(true);
    expect(textIncludes(mounted.container, 'LAB-HL7')).toBe(true);
    await clickButton(mounted.container, 'Tests');
    await flush();
    expect(textIncludes(mounted.container, 'ADT A01 round-trip')).toBe(true);
    mounted.unmount();
  });

  it('creates an interface', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<InteropCertWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Interface code', 'RAD-FHIR');
    await typeInto(mounted.container, 'Interface name', 'Radiology FHIR API');
    await clickButton(mounted.container, 'Create interface');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/interop-cert/interfaces' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      interfaceCode: 'RAD-FHIR',
      interfaceName: 'Radiology FHIR API',
      protocol: 'FHIR',
      direction: 'INBOUND',
    });
    mounted.unmount();
  });
});
