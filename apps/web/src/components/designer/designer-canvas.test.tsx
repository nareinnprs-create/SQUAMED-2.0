import { act } from 'react';
import { describe, expect, it } from 'vitest';
import { DESIGNER_NODE_TYPES, DesignerCanvas } from './designer-canvas';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(fullPath: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  const path = fullPath.split('?')[0];
  if (path === '/designer-canvas/nodes' && method === 'GET') return [];
  if (path === '/designer-canvas/edges' && method === 'GET') return [];
  if (path === '/designer-canvas/snapshots' && method === 'GET') {
    return [
      {
        id: 's1',
        projectId: 'p1',
        snapshotJson: JSON.stringify({
          nodes: [
            {
              nodeKey: 'restored-q',
              nodeType: 'QUESTION',
              label: 'Restored Question',
              configJson: '',
              x: 10,
              y: 20,
              status: 'ACTIVE',
            },
          ],
          edges: [],
        }),
        version: 2,
        status: 'CREATED',
        createdAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  return { id: 'created' };
}

describe('DesignerCanvas', () => {
  it('shows the full node palette and adds/edits/exports nodes', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DesignerCanvas apiFetch={fixture.apiFetch} projectId="p1" />);
    await flush();
    await flush();

    for (const type of DESIGNER_NODE_TYPES) {
      expect(textIncludes(mounted.container, type)).toBe(true);
    }

    await clickButton(mounted.container, 'QUESTION');
    await flush();
    expect(textIncludes(mounted.container, 'question-1')).toBe(true);

    await typeInto(mounted.container, 'Node label', 'Patient Name');
    await flush();
    expect(textIncludes(mounted.container, 'Patient Name')).toBe(true);

    await clickButton(mounted.container, 'Export JSON');
    await flush();
    expect(textIncludes(mounted.container, '"nodeKey": "question-1"')).toBe(true);
    expect(textIncludes(mounted.container, '"label": "Patient Name"')).toBe(true);
    mounted.unmount();
  });

  it('drags a node on the canvas', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DesignerCanvas apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'STEP');
    await flush();
    const node = mounted.container.querySelector('[data-node-key="step-1"]');
    const surface = mounted.container.querySelector('[data-testid="designer-canvas-surface"]');
    expect(node).toBeTruthy();
    expect(surface).toBeTruthy();

    await act(async () => {
      node!.dispatchEvent(new MouseEvent('mousedown', { bubbles: true, clientX: 10, clientY: 10 }));
      surface!.dispatchEvent(new MouseEvent('mousemove', { bubbles: true, clientX: 110, clientY: 60 }));
      surface!.dispatchEvent(new MouseEvent('mouseup', { bubbles: true }));
    });
    expect(textIncludes(mounted.container, 'x: 140, y: 90')).toBe(true);
    mounted.unmount();
  });

  it('connects an edge, validates and publishes', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DesignerCanvas apiFetch={fixture.apiFetch} projectId="p1" />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'QUESTION');
    await clickButton(mounted.container, 'RULE');
    await flush();

    await chooseOption(mounted.container, 'Edge source', 'question-1');
    await chooseOption(mounted.container, 'Edge target', 'rule-2');
    await clickButton(mounted.container, 'Connect edge');
    await flush();
    expect(textIncludes(mounted.container, 'Edge question-1 -> rule-2 connected.')).toBe(true);

    await clickButton(mounted.container, 'Validate');
    await flush();
    const validationCall = fixture.calls.find(
      (c) => c.path === '/designer-canvas/validations' && c.options?.method === 'POST',
    );
    expect(JSON.parse(String(validationCall?.options?.body))).toMatchObject({
      projectId: 'p1',
      result: 'PASS',
      errorsJson: null,
    });

    await clickButton(mounted.container, 'Publish');
    await flush();
    const publishCall = fixture.calls.find(
      (c) => c.path === '/designer-canvas/publishes' && c.options?.method === 'POST',
    );
    expect(JSON.parse(String(publishCall?.options?.body))).toMatchObject({
      projectId: 'p1',
      version: 1,
    });
    mounted.unmount();
  });

  it('restores a snapshot into the canvas', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DesignerCanvas apiFetch={fixture.apiFetch} projectId="p1" />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Restore snapshot v2');
    await flush();
    expect(textIncludes(mounted.container, 'Restored Question')).toBe(true);
    const restoreCall = fixture.calls.find(
      (c) =>
        c.path === '/designer-canvas/snapshots' &&
        c.options?.method === 'POST' &&
        JSON.parse(String(c.options?.body)).status === 'RESTORED',
    );
    expect(restoreCall).toBeTruthy();
    expect(JSON.parse(String(restoreCall?.options?.body))).toMatchObject({ projectId: 'p1', version: 2 });
    mounted.unmount();
  });
});
