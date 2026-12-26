import { describe, expect, it } from 'vitest';
import { ConfigPlusWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/config-plus/forms' && method === 'GET') {
    return [
      {
        id: 'f1',
        formCode: 'FORM-001',
        name: 'Admission form',
        schemaJson: null,
        version: 1,
        status: 'DRAFT',
      },
    ];
  }
  if (path === '/config-plus/forms' && method === 'POST') return { id: 'f2' };
  if (path === '/config-plus/forms/f1/status' && method === 'PATCH') return { id: 'f1', status: 'ACTIVE' };
  if (path === '/config-plus/rules' && method === 'GET') {
    return [
      {
        id: 'r1',
        ruleCode: 'RULE-001',
        name: 'Discharge approval rule',
        expression: 'amount > 0',
        version: 1,
        status: 'DRAFT',
      },
    ];
  }
  if (path === '/config-plus/training-courses' && method === 'GET') {
    return [
      {
        id: 'c1',
        courseCode: 'TR-001',
        title: 'EMR basics',
        roleCode: 'NURSE',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/config-plus/training-assignments' && method === 'GET') {
    return [
      {
        id: 'a1',
        courseId: 'c1',
        staffName: 'Asha Rao',
        status: 'IN_PROGRESS',
        scorePct: null,
        completedAt: null,
      },
    ];
  }
  if (path === '/config-plus/summary') {
    return {
      activeForms: 1,
      activeRules: 2,
      activePrintTemplates: 3,
      activeWorkflows: 1,
      publishedConfigVersions: 2,
      approvedSops: 1,
      activeCourses: 1,
      completedAssignments: 2,
      certifiedSuperUsers: 1,
      approvedCutoverPlans: 1,
      openCutoverTasks: 3,
      openHypercare: 1,
      publishedReleaseNotes: 1,
      publishedHelpArticles: 2,
      openSlaTickets: 1,
      installedExtensions: 1,
      roiMetrics: 2,
      metPilotCriteria: 1,
    };
  }
  if (method === 'GET') return [];
  return {};
}

describe('ConfigPlusWorkspace', () => {
  it('renders summary, form definitions and switches tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ConfigPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Configuration, Implementation & Adoption')).toBe(true);
    expect(textIncludes(mounted.container, 'Active forms')).toBe(true);
    expect(textIncludes(mounted.container, 'Met pilot criteria')).toBe(true);
    expect(textIncludes(mounted.container, 'FORM-001')).toBe(true);

    await clickButton(mounted.container, 'Rules');
    await flush();
    expect(textIncludes(mounted.container, 'Discharge approval rule')).toBe(true);

    await clickButton(mounted.container, 'Training');
    await flush();
    expect(textIncludes(mounted.container, 'EMR basics')).toBe(true);
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    mounted.unmount();
  });

  it('creates a form definition and applies a status transition', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ConfigPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Form code', 'FORM-002');
    await typeInto(mounted.container, 'Form name', 'Discharge summary form');
    await clickButton(mounted.container, 'Create form');
    await flush();

    const createCall = fixture.calls.find((c) => c.path === '/config-plus/forms' && c.options?.method === 'POST');
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      formCode: 'FORM-002',
      name: 'Discharge summary form',
    });

    await clickButton(mounted.container, 'Activate');
    await flush();

    const patchCall = fixture.calls.find(
      (c) => c.path === '/config-plus/forms/f1/status' && c.options?.method === 'PATCH',
    );
    expect(patchCall).toBeTruthy();
    expect(JSON.parse(String(patchCall?.options?.body))).toMatchObject({ status: 'ACTIVE' });
    mounted.unmount();
  });
});
