import { describe, expect, it } from 'vitest';
import { PrintEngineWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/print-engine/templates' && method === 'GET') {
    return [
      {
        id: 'tpl1',
        templateCode: 'INV-DEFAULT',
        name: 'Invoice default',
        printType: 'INVOICE',
        paperSize: 'A4',
        version: 1,
        status: 'DRAFT',
      },
    ];
  }
  if (path === '/print-engine/templates' && method === 'POST') return { id: 'tpl2' };
  if (path === '/print-engine/jobs' && method === 'GET') {
    return [
      {
        id: 'job1',
        templateCode: 'INV-DEFAULT',
        referenceRef: 'INV-1001',
        status: 'QUEUED',
        requestedAt: '2026-01-01T10:00:00Z',
        completedAt: null,
        fileRef: null,
      },
    ];
  }
  if (path === '/print-engine/jobs' && method === 'POST') return { id: 'job2' };
  if (path === '/print-engine/statutory-library') {
    return [{ id: 'st1', printCode: 'MLC', title: 'Medico-legal case register', status: 'ACTIVE' }];
  }
  if (path === '/print-engine/scheduled-reports') return [];
  if (path === '/print-engine/report-runs') return [];
  if (path === '/print-engine/mis-exports') return [];
  if (path === '/print-engine/summary') {
    return {
      templates: 1,
      activeTemplates: 0,
      queuedJobs: 1,
      printedJobs: 0,
      failedJobs: 0,
      activeStatutory: 1,
      activeScheduledReports: 0,
      completedReportRuns: 0,
      publishedMisExports: 0,
    };
  }
  return {};
}

describe('PrintEngineWorkspace', () => {
  it('renders summary, templates, jobs and statutory library', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PrintEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active templates')).toBe(true);
    expect(textIncludes(mounted.container, 'Queued jobs')).toBe(true);
    expect(textIncludes(mounted.container, 'INV-DEFAULT')).toBe(true);
    await clickButton(mounted.container, 'Jobs');
    await flush();
    expect(textIncludes(mounted.container, 'INV-1001')).toBe(true);
    await clickButton(mounted.container, 'Statutory library');
    await flush();
    expect(textIncludes(mounted.container, 'Medico-legal case register')).toBe(true);
    mounted.unmount();
  });

  it('creates a template and marks a job printed', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PrintEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Template code', 'LABEL-WARD');
    await typeInto(mounted.container, 'Template name', 'Ward label');
    await clickButton(mounted.container, 'Create template');
    await flush();

    const createCall = fixture.calls.find((c) => c.path === '/print-engine/templates' && c.options?.method === 'POST');
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      templateCode: 'LABEL-WARD',
      name: 'Ward label',
      printType: 'INVOICE',
      paperSize: 'A4',
    });

    await clickButton(mounted.container, 'Jobs');
    await flush();
    await clickButton(mounted.container, 'Mark printed');
    await flush();

    const patchCall = fixture.calls.find((c) => c.path === '/print-engine/jobs/job1/status' && c.options?.method === 'PATCH');
    expect(patchCall).toBeTruthy();
    expect(JSON.parse(String(patchCall?.options?.body))).toEqual({ status: 'PRINTED' });
    mounted.unmount();
  });
});
