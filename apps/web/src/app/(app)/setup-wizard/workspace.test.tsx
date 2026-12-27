import { describe, expect, it } from 'vitest';
import { SetupWizardWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/setup-wizard/projects' && method === 'GET') {
    return [
      {
        id: 'p1',
        projectCode: 'HOSP-GO-LIVE',
        name: 'City Hospital Go-Live',
        status: 'DRAFT',
        currentStep: 1,
        startedBy: null,
        startedAt: '2026-01-01T10:00:00Z',
        completedAt: null,
      },
    ];
  }
  if (path === '/setup-wizard/projects' && method === 'POST') return { id: 'p2' };
  if (path === '/setup-wizard/steps') {
    return [
      {
        id: 's1',
        projectId: 'p1',
        stepOrder: 1,
        stepCode: 'MASTERS',
        title: 'Master data setup',
        routePath: '/masters',
        mandatory: true,
        status: 'COMPLETED',
        completedAt: '2026-01-02T10:00:00Z',
      },
      {
        id: 's2',
        projectId: 'p1',
        stepOrder: 2,
        stepCode: 'ROLES',
        title: 'Role configuration',
        routePath: '/roles',
        mandatory: true,
        status: 'PENDING',
        completedAt: null,
      },
    ];
  }
  if (path === '/setup-wizard/checklist') {
    return [
      {
        id: 'c1',
        projectId: 'p1',
        category: 'MASTER',
        itemName: 'Departments configured',
        status: 'PENDING',
        evidenceRef: null,
      },
    ];
  }
  if (path === '/setup-wizard/role-tasks') {
    return [
      {
        id: 'r1',
        projectId: 'p1',
        roleCode: 'DOCTOR',
        taskName: 'Doctor role review',
        status: 'PENDING',
        assignedTo: null,
      },
    ];
  }
  if (path === '/setup-wizard/print-tasks') {
    return [
      {
        id: 'pt1',
        projectId: 'p1',
        templateCode: 'OP_BILL',
        status: 'PENDING',
        configuredBy: null,
        configuredAt: null,
      },
    ];
  }
  if (path === '/setup-wizard/readiness') {
    return [
      {
        id: 'rd1',
        projectId: 'p1',
        readinessPct: 40,
        blockersJson: '["Pending print templates"]',
        status: 'NOT_READY',
        assessedAt: '2026-01-03T10:00:00Z',
      },
    ];
  }
  if (path === '/setup-wizard/summary') {
    return {
      projects: 1,
      activeProjects: 0,
      completedProjects: 0,
      steps: 2,
      completedSteps: 1,
      blockedSteps: 0,
      checklistTotal: 1,
      checklistCompleted: 0,
      roleTasksTotal: 1,
      roleTasksCompleted: 0,
      printTasksTotal: 1,
      printTasksCompleted: 0,
      readinessStatus: 'NOT_READY',
      readinessPct: 40,
      nextStep: { id: 's2', stepCode: 'ROLES', title: 'Role configuration', routePath: '/roles' },
    };
  }
  return {};
}

describe('SetupWizardWorkspace', () => {
  it('renders summary, wizard panel, projects and all setup tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SetupWizardWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Hospital Setup Wizard')).toBe(true);
    expect(textIncludes(mounted.container, 'Completed projects')).toBe(true);
    expect(textIncludes(mounted.container, 'Setup progress')).toBe(true);
    expect(textIncludes(mounted.container, 'Checklist progress')).toBe(true);
    expect(textIncludes(mounted.container, 'Go-live readiness')).toBe(true);
    expect(textIncludes(mounted.container, 'HOSP-GO-LIVE')).toBe(true);
    expect(textIncludes(mounted.container, 'Master data setup')).toBe(true);
    expect(textIncludes(mounted.container, 'Next step')).toBe(true);
    expect(textIncludes(mounted.container, 'Role configuration')).toBe(true);

    await clickButton(mounted.container, 'Steps');
    await flush();
    expect(textIncludes(mounted.container, 'Start step')).toBe(true);

    await clickButton(mounted.container, 'Checklist');
    await flush();
    expect(textIncludes(mounted.container, 'Departments configured')).toBe(true);
    expect(textIncludes(mounted.container, 'Complete item')).toBe(true);

    await clickButton(mounted.container, 'Role tasks');
    await flush();
    expect(textIncludes(mounted.container, 'Doctor role review')).toBe(true);

    await clickButton(mounted.container, 'Print tasks');
    await flush();
    expect(textIncludes(mounted.container, 'OP_BILL')).toBe(true);

    await clickButton(mounted.container, 'Go-live readiness');
    await flush();
    expect(textIncludes(mounted.container, 'Pending print templates')).toBe(true);
    expect(textIncludes(mounted.container, 'Mark ready')).toBe(true);

    mounted.unmount();
  });

  it('creates a setup project', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SetupWizardWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Project code', 'CITY-01');
    await typeInto(mounted.container, 'Project name', 'City Hospital');
    await clickButton(mounted.container, 'Create project');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/setup-wizard/projects' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      projectCode: 'CITY-01',
      name: 'City Hospital',
    });
    mounted.unmount();
  });

  it('starts a project and marks go-live readiness ready', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SetupWizardWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Start project');
    await flush();
    const projectCall = fixture.calls.find((c) => c.path === '/setup-wizard/projects/p1/status' && c.options?.method === 'PATCH');
    expect(projectCall).toBeTruthy();
    expect(JSON.parse(String(projectCall?.options?.body))).toMatchObject({ status: 'IN_PROGRESS' });

    await clickButton(mounted.container, 'Go-live readiness');
    await flush();
    await clickButton(mounted.container, 'Mark ready');
    await flush();
    const readinessCall = fixture.calls.find((c) => c.path === '/setup-wizard/readiness/rd1/status' && c.options?.method === 'PATCH');
    expect(readinessCall).toBeTruthy();
    expect(JSON.parse(String(readinessCall?.options?.body))).toMatchObject({ status: 'READY' });

    mounted.unmount();
  });
});
