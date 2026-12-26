import { describe, expect, it } from 'vitest';
import { DesignerCanvasWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/designer-canvas/projects' && method === 'GET') {
    return [
      {
        id: 'p1',
        projectCode: 'FORM-01',
        name: 'Admission Form',
        artifactType: 'FORM',
        status: 'DRAFT',
      },
    ];
  }
  if (path === '/designer-canvas/projects' && method === 'POST') return { id: 'p2' };
  if (path === '/designer-canvas/nodes' && method === 'GET') {
    return [
      {
        id: 'n1',
        projectId: 'p1',
        nodeKey: 'patient-name',
        nodeType: 'QUESTION',
        label: 'Patient name',
        configJson: null,
        x: 10,
        y: 20,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/designer-canvas/edges' && method === 'GET') {
    return [
      {
        id: 'e1',
        projectId: 'p1',
        sourceKey: 'patient-name',
        targetKey: 'triage',
        conditionJson: null,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/designer-canvas/validations' && method === 'GET') {
    return [
      {
        id: 'v1',
        projectId: 'p1',
        result: 'PASS',
        errorsJson: null,
        status: 'COMPLETED',
        ranAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/designer-canvas/snapshots' && method === 'GET') {
    return [
      {
        id: 's1',
        projectId: 'p1',
        snapshotJson: '{"nodes":[],"edges":[]}',
        version: 2,
        status: 'CREATED',
        createdBy: null,
        createdAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/designer-canvas/publishes' && method === 'GET') {
    return [
      {
        id: 'pub1',
        projectId: 'p1',
        version: 1,
        status: 'PUBLISHED',
        publishedBy: null,
        publishedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/designer-canvas/summary') {
    return {
      projects: 1,
      activeProjects: 0,
      publishedProjects: 0,
      nodes: 1,
      activeNodes: 1,
      edges: 1,
      activeEdges: 1,
      validations: 1,
      failedValidations: 0,
      snapshots: 1,
      publishes: 1,
      publishedReleases: 1,
    };
  }
  return {};
}

describe('DesignerCanvasWorkspace', () => {
  it('renders title, summary and all canvas tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DesignerCanvasWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Visual Designer Canvas')).toBe(true);
    expect(textIncludes(mounted.container, 'Active projects')).toBe(true);
    expect(textIncludes(mounted.container, 'Failed validations')).toBe(true);
    expect(textIncludes(mounted.container, 'FORM-01')).toBe(true);

    await clickButton(mounted.container, 'Nodes');
    await flush();
    expect(textIncludes(mounted.container, 'Patient name')).toBe(true);

    await clickButton(mounted.container, 'Edges');
    await flush();
    expect(textIncludes(mounted.container, 'patient-name')).toBe(true);

    await clickButton(mounted.container, 'Validations');
    await flush();
    expect(textIncludes(mounted.container, '2026-01-01T10:00:00Z')).toBe(true);

    await clickButton(mounted.container, 'Snapshots');
    await flush();
    expect(textIncludes(mounted.container, 'v2')).toBe(true);

    await clickButton(mounted.container, 'Publishes');
    await flush();
    expect(textIncludes(mounted.container, 'PUBLISHED')).toBe(true);
    mounted.unmount();
  });

  it('creates a project and patches project status', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DesignerCanvasWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Project code', 'RULE-02');
    await typeInto(mounted.container, 'Project name', 'Sepsis Rule');
    await chooseOption(mounted.container, 'Artifact type', 'RULE');
    await clickButton(mounted.container, 'Create project');
    await flush();

    const createCall = fixture.calls.find((c) => c.path === '/designer-canvas/projects' && c.options?.method === 'POST');
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      projectCode: 'RULE-02',
      name: 'Sepsis Rule',
      artifactType: 'RULE',
    });

    await clickButton(mounted.container, 'Activate');
    await flush();
    const patchCall = fixture.calls.find(
      (c) => c.path === '/designer-canvas/projects/p1/status' && c.options?.method === 'PATCH',
    );
    expect(patchCall).toBeTruthy();
    expect(JSON.parse(String(patchCall?.options?.body))).toMatchObject({ status: 'ACTIVE' });
    mounted.unmount();
  });

  it('creates node, edge, validation and snapshot records', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DesignerCanvasWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Nodes');
    await flush();
    await typeInto(mounted.container, 'Node key', 'triage');
    await typeInto(mounted.container, 'Node label', 'Triage level');
    await clickButton(mounted.container, 'Create node');
    await flush();
    const nodeCall = fixture.calls.find((c) => c.path === '/designer-canvas/nodes' && c.options?.method === 'POST');
    expect(JSON.parse(String(nodeCall?.options?.body))).toMatchObject({
      nodeKey: 'triage',
      label: 'Triage level',
      nodeType: 'QUESTION',
    });

    await clickButton(mounted.container, 'Edges');
    await flush();
    await typeInto(mounted.container, 'Edge source key', 'patient-name');
    await typeInto(mounted.container, 'Edge target key', 'triage');
    await clickButton(mounted.container, 'Create edge');
    await flush();
    const edgeCall = fixture.calls.find((c) => c.path === '/designer-canvas/edges' && c.options?.method === 'POST');
    expect(JSON.parse(String(edgeCall?.options?.body))).toMatchObject({
      sourceKey: 'patient-name',
      targetKey: 'triage',
    });

    await clickButton(mounted.container, 'Validations');
    await flush();
    await chooseOption(mounted.container, 'Validation result', 'FAIL');
    await typeInto(mounted.container, 'Validation errors JSON', '["missing edge"]');
    await clickButton(mounted.container, 'Record validation');
    await flush();
    const validationCall = fixture.calls.find(
      (c) => c.path === '/designer-canvas/validations' && c.options?.method === 'POST',
    );
    expect(JSON.parse(String(validationCall?.options?.body))).toMatchObject({
      result: 'FAIL',
      errorsJson: '["missing edge"]',
    });

    await clickButton(mounted.container, 'Snapshots');
    await flush();
    await typeInto(mounted.container, 'Snapshot JSON', '{"nodes":[]}');
    await typeInto(mounted.container, 'Snapshot version', '3');
    await clickButton(mounted.container, 'Save snapshot');
    await flush();
    const snapshotCall = fixture.calls.find(
      (c) => c.path === '/designer-canvas/snapshots' && c.options?.method === 'POST',
    );
    expect(JSON.parse(String(snapshotCall?.options?.body))).toMatchObject({
      snapshotJson: '{"nodes":[]}',
      version: 3,
    });

    await clickButton(mounted.container, 'Restore snapshot');
    await flush();
    const restoreCall = fixture.calls.find(
      (c) =>
        c.path === '/designer-canvas/snapshots' &&
        c.options?.method === 'POST' &&
        JSON.parse(String(c.options?.body)).status === 'RESTORED',
    );
    expect(restoreCall).toBeTruthy();
    mounted.unmount();
  });

  it('publishes and rolls back a project', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DesignerCanvasWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Publishes');
    await flush();
    await typeInto(mounted.container, 'Publish project ID', 'p1');
    await typeInto(mounted.container, 'Publish version', '2');
    await clickButton(mounted.container, 'Publish project');
    await flush();
    const publishCall = fixture.calls.find(
      (c) => c.path === '/designer-canvas/publishes' && c.options?.method === 'POST',
    );
    expect(JSON.parse(String(publishCall?.options?.body))).toMatchObject({
      projectId: 'p1',
      version: 2,
    });

    await clickButton(mounted.container, 'Roll back');
    await flush();
    const rollbackCall = fixture.calls.find(
      (c) =>
        c.path === '/designer-canvas/publishes' &&
        c.options?.method === 'POST' &&
        JSON.parse(String(c.options?.body)).status === 'ROLLED_BACK',
    );
    expect(rollbackCall).toBeTruthy();
    mounted.unmount();
  });
});
