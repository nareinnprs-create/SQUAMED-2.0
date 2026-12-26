import { describe, expect, it } from 'vitest';
import { SandboxRunnerWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/sandbox-runner/endpoints' && method === 'GET') {
    return [
      {
        id: 'ep1',
        endpointCode: 'FHIR_SANDBOX',
        name: 'FHIR sandbox',
        baseUrl: 'https://sandbox.example.test',
        authRef: 'vault:fhir',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/sandbox-runner/endpoints' && method === 'POST') return { id: 'ep2' };
  if (path === '/sandbox-runner/cases' && method === 'GET') {
    return [
      {
        id: 'c1',
        caseCode: 'PATIENT_GET',
        name: 'Read patient',
        endpointId: 'ep1',
        method: 'GET',
        path: '/Patient/1',
        requestBody: null,
        expectedStatus: 200,
        assertionsJson: null,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/sandbox-runner/runs' && method === 'GET') {
    return [
      {
        id: 'r1',
        caseId: 'c1',
        status: 'QUEUED',
        actualStatus: null,
        responseBody: null,
        durationMs: null,
        startedAt: '2026-01-01T10:00:00Z',
        completedAt: null,
      },
    ];
  }
  if (path === '/sandbox-runner/runs' && method === 'POST') return { id: 'r2' };
  if (path === '/sandbox-runner/runs/r1/status') return { id: 'r1', status: 'PASSED' };
  if (path === '/sandbox-runner/evidence') return [];
  if (path === '/sandbox-runner/schedules') {
    return [{ id: 's1', suiteCode: 'CORE', cronExpr: '0 * * * *', status: 'ACTIVE', lastRunAt: null }];
  }
  if (path === '/sandbox-runner/certificates') {
    return [{ id: 'ct1', suiteCode: 'CORE', certificateRef: null, validUntil: null, status: 'PENDING', issuedAt: null }];
  }
  if (path === '/sandbox-runner/certificates/ct1/status') return { id: 'ct1', status: 'CERTIFIED' };
  if (path === '/sandbox-runner/summary') {
    return {
      endpoints: 1,
      activeEndpoints: 1,
      cases: 1,
      runs: 1,
      runsPassed: 0,
      runsFailed: 0,
      evidenceAttached: 0,
      activeSchedules: 1,
      certifiedCertificates: 0,
    };
  }
  return {};
}

describe('SandboxRunnerWorkspace', () => {
  it('renders summary, endpoints and runs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SandboxRunnerWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Sandbox Certification Runner')).toBe(true);
    expect(textIncludes(mounted.container, 'Active endpoints')).toBe(true);
    expect(textIncludes(mounted.container, 'FHIR_SANDBOX')).toBe(true);
    await clickButton(mounted.container, 'Runs');
    await flush();
    expect(textIncludes(mounted.container, 'QUEUED')).toBe(true);
    mounted.unmount();
  });

  it('creates an endpoint', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SandboxRunnerWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Endpoint code', 'LAB_SANDBOX');
    await typeInto(mounted.container, 'Endpoint name', 'Lab sandbox');
    await clickButton(mounted.container, 'Create endpoint');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/sandbox-runner/endpoints' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      endpointCode: 'LAB_SANDBOX',
      name: 'Lab sandbox',
    });
    mounted.unmount();
  });

  it('executes a run and certifies a certificate', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SandboxRunnerWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Runs');
    await flush();
    await clickButton(mounted.container, 'Run');
    await flush();
    const runCall = fixture.calls.find((c) => c.path === '/sandbox-runner/runs/r1/status');
    expect(runCall?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(runCall?.options?.body))).toEqual({ status: 'RUNNING' });

    await clickButton(mounted.container, 'Certificates');
    await flush();
    await clickButton(mounted.container, 'Certify');
    await flush();
    const certCall = fixture.calls.find((c) => c.path === '/sandbox-runner/certificates/ct1/status');
    expect(certCall?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(certCall?.options?.body))).toEqual({ status: 'CERTIFIED' });
    mounted.unmount();
  });
});
