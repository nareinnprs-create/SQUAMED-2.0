import { describe, expect, it } from 'vitest';
import { DesignerWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/designer/forms' && method === 'GET') {
    return [
      {
        id: 'f1',
        formCode: 'FORM-001',
        name: 'OPD intake form',
        layoutJson: null,
        version: 1,
        status: 'DRAFT',
      },
    ];
  }
  if (path === '/designer/forms' && method === 'POST') return { id: 'f2' };
  if (path === '/designer/forms/f1/status' && method === 'PATCH') return { id: 'f1', status: 'ACTIVE' };
  if (path === '/designer/fields' && method === 'GET') {
    return [
      {
        id: 'fld1',
        formId: 'f1',
        fieldKey: 'chief_complaint',
        label: 'Chief complaint',
        fieldType: 'TEXT',
        required: true,
        position: 0,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/designer/rules' && method === 'GET') {
    return [
      {
        id: 'r1',
        ruleCode: 'RULE-001',
        name: 'Discharge approval rule',
        expression: 'amount > 0',
        version: 1,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/designer/prints' && method === 'GET') {
    return [
      {
        id: 'p1',
        layoutCode: 'PRINT-001',
        name: 'Discharge summary print',
        htmlTemplate: '<h1>Discharge</h1>',
        paperSize: 'A4',
        version: 1,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/designer/workflows' && method === 'GET') {
    return [
      {
        id: 'w1',
        graphCode: 'WF-001',
        name: 'Admission workflow',
        nodesJson: '[]',
        edgesJson: '[]',
        version: 1,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/designer/versions' && method === 'GET') {
    return [
      {
        id: 'v1',
        artifactType: 'FORM',
        artifactCode: 'FORM-001',
        version: 1,
        status: 'DRAFT',
        publishedAt: null,
      },
    ];
  }
  if (path === '/designer/versions/v1/status' && method === 'PATCH') return { id: 'v1', status: 'PUBLISHED' };
  if (path === '/designer/previews' && method === 'GET') {
    return [
      {
        id: 'pv1',
        artifactType: 'FORM',
        artifactCode: 'FORM-001',
        status: 'COMPLETED',
        ranAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/designer/publish-history' && method === 'GET') {
    return [
      {
        id: 'ph1',
        artifactType: 'FORM',
        artifactCode: 'FORM-001',
        version: 1,
        status: 'PUBLISHED',
        publishedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/designer/rollbacks' && method === 'GET') {
    return [
      {
        id: 'rb1',
        artifactType: 'FORM',
        artifactCode: 'FORM-001',
        fromVersion: 2,
        toVersion: 1,
        status: 'ROLLED_BACK',
        rolledBackAt: '2026-01-02T10:00:00Z',
      },
    ];
  }
  if (path === '/designer/summary') {
    return {
      forms: 1,
      activeForms: 1,
      fields: 1,
      rules: 1,
      prints: 1,
      workflows: 1,
      publishedVersions: 1,
      previews: 1,
      publishHistory: 1,
      rollbacks: 1,
    };
  }
  if (method === 'GET') return [];
  return {};
}

describe('DesignerWorkspace', () => {
  it('renders summary, tabs and records across the studio', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DesignerWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'No-Code Designer Studio')).toBe(true);
    expect(textIncludes(mounted.container, 'Active forms')).toBe(true);
    expect(textIncludes(mounted.container, 'Rollbacks')).toBe(true);
    expect(textIncludes(mounted.container, 'OPD intake form')).toBe(true);

    await clickButton(mounted.container, 'Fields');
    await flush();
    expect(textIncludes(mounted.container, 'Chief complaint')).toBe(true);

    await clickButton(mounted.container, 'Rules');
    await flush();
    expect(textIncludes(mounted.container, 'Discharge approval rule')).toBe(true);

    await clickButton(mounted.container, 'Prints');
    await flush();
    expect(textIncludes(mounted.container, 'Discharge summary print')).toBe(true);

    await clickButton(mounted.container, 'Workflows');
    await flush();
    expect(textIncludes(mounted.container, 'Admission workflow')).toBe(true);

    await clickButton(mounted.container, 'Previews');
    await flush();
    expect(textIncludes(mounted.container, 'COMPLETED')).toBe(true);

    await clickButton(mounted.container, 'Publish history');
    await flush();
    expect(textIncludes(mounted.container, 'PUBLISHED')).toBe(true);

    await clickButton(mounted.container, 'Rollbacks');
    await flush();
    expect(textIncludes(mounted.container, 'ROLLED_BACK')).toBe(true);
    mounted.unmount();
  });

  it('creates a form and applies a status transition', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DesignerWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Form code', 'FORM-002');
    await typeInto(mounted.container, 'Form name', 'Discharge summary form');
    await clickButton(mounted.container, 'Create form');
    await flush();

    const createCall = fixture.calls.find((c) => c.path === '/designer/forms' && c.options?.method === 'POST');
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      formCode: 'FORM-002',
      name: 'Discharge summary form',
    });

    await clickButton(mounted.container, 'Activate');
    await flush();

    const patchCall = fixture.calls.find(
      (c) => c.path === '/designer/forms/f1/status' && c.options?.method === 'PATCH',
    );
    expect(patchCall).toBeTruthy();
    expect(JSON.parse(String(patchCall?.options?.body))).toMatchObject({ status: 'ACTIVE' });
    mounted.unmount();
  });

  it('publishes a version from the Versions tab', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DesignerWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Versions');
    await flush();
    expect(textIncludes(mounted.container, 'FORM-001')).toBe(true);
    await clickButton(mounted.container, 'Publish');
    await flush();

    const patchCall = fixture.calls.find(
      (c) => c.path === '/designer/versions/v1/status' && c.options?.method === 'PATCH',
    );
    expect(patchCall).toBeTruthy();
    expect(JSON.parse(String(patchCall?.options?.body))).toMatchObject({ status: 'PUBLISHED' });
    mounted.unmount();
  });
});
