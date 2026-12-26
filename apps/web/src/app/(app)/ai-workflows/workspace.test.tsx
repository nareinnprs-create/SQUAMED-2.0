import { describe, expect, it } from 'vitest';
import { AiWorkflowsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/ai-flow/deployment-profiles' && method === 'GET') {
    return [
      {
        id: 'dep1',
        profileName: 'Ward Triage On-Prem',
        deploymentMode: 'ON_PREM',
        region: 'Mumbai',
        modelEndpoint: 'https://ai.local/triage',
        status: 'DRAFT',
        activatedAt: null,
      },
    ];
  }
  if (path === '/ai-flow/deployment-profiles' && method === 'POST') return { id: 'dep2' };
  if (path === '/ai-flow/redaction-rules') {
    return [{ id: 'red1', entityType: 'AADHAAR', action: 'MASK', active: true }];
  }
  if (path === '/ai-flow/consent-routing') {
    return [
      {
        id: 'con1',
        purpose: 'TREATMENT',
        consentRequired: true,
        routingScope: 'INDIA',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/ai-flow/validation-runs') {
    return [
      {
        id: 'val1',
        modelCode: 'TRIAGE-V1',
        datasetRef: 'ds-2026-01',
        metric: 'AUROC',
        score: 0.91,
        threshold: 0.85,
        status: 'PASS',
        ranAt: '2026-02-01T10:00:00Z',
      },
    ];
  }
  if (path === '/ai-flow/workflows') {
    return [
      {
        id: 'wf1',
        workflowCode: 'DISCHARGE_SUMMARY',
        name: 'Discharge summary draft',
        triggerType: 'MANUAL',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/ai-flow/workflow-runs') {
    return [
      {
        id: 'run1',
        workflowId: 'wf1',
        status: 'RUNNING',
        startedAt: '2026-02-01T10:05:00Z',
        completedAt: null,
        outcome: null,
      },
    ];
  }
  if (path === '/ai-flow/workflow-steps') {
    return [
      {
        id: 'stp1',
        workflowRunId: 'run1',
        stepOrder: 1,
        stepName: 'Clinician approval',
        status: 'PENDING',
        requiresApproval: true,
        output: null,
      },
    ];
  }
  if (path === '/ai-flow/rollback-checkpoints') {
    return [
      {
        id: 'chk1',
        workflowRunId: 'run1',
        checkpointRef: 'CKPT-001',
        status: 'CREATED',
        rolledBackAt: null,
      },
    ];
  }
  if (path === '/ai-flow/approval-gates') {
    return [
      {
        id: 'gate1',
        workflowId: 'wf1',
        gateName: 'Clinician sign-off',
        approverRole: 'DOCTOR',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/ai-flow/summary') {
    return {
      deploymentProfiles: 1,
      activeDeployments: 0,
      activeRedactionRules: 1,
      activeConsentRules: 1,
      validationPassed: 1,
      validationFailed: 0,
      activeWorkflows: 1,
      openRuns: 1,
      rolledBackRuns: 0,
      pendingSteps: 1,
      rollbackCheckpoints: 1,
      activeGates: 1,
    };
  }
  return {};
}

describe('AiWorkflowsWorkspace', () => {
  it('renders summary, deployment profiles and redaction rules', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AiWorkflowsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'AI Deployment & Agentic Workflows')).toBe(true);
    expect(textIncludes(mounted.container, 'Active deployments')).toBe(true);
    expect(textIncludes(mounted.container, 'Ward Triage On-Prem')).toBe(true);
    await clickButton(mounted.container, 'Redaction');
    await flush();
    expect(textIncludes(mounted.container, 'AADHAAR')).toBe(true);
    await clickButton(mounted.container, 'Gates');
    await flush();
    expect(textIncludes(mounted.container, 'Clinician sign-off')).toBe(true);
    mounted.unmount();
  });

  it('creates a deployment profile', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AiWorkflowsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Profile name', 'Edge Triage');
    await typeInto(mounted.container, 'Region', 'Pune');
    await typeInto(mounted.container, 'Model endpoint', 'https://edge.local/triage');
    await clickButton(mounted.container, 'Create deployment profile');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/ai-flow/deployment-profiles' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      profileName: 'Edge Triage',
      deploymentMode: 'ON_PREM',
      region: 'Pune',
      modelEndpoint: 'https://edge.local/triage',
    });
    mounted.unmount();
  });

  it('starts a queued run and approves a step', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AiWorkflowsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Runs');
    await flush();
    expect(textIncludes(mounted.container, 'RUNNING')).toBe(true);

    await clickButton(mounted.container, 'Steps');
    await flush();
    await clickButton(mounted.container, 'Approve');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/ai-flow/workflow-steps/stp1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'APPROVED' });
    mounted.unmount();
  });
});
