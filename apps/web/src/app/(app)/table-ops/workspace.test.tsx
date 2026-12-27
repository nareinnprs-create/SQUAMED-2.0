import { describe, expect, it } from 'vitest';
import { TableOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/table-ops/views' && method === 'GET') {
    return [
      {
        id: 'v1',
        userId: null,
        tableCode: 'patients',
        name: 'Active patients',
        filtersJson: null,
        sortJson: null,
        columnsJson: '["name"]',
        status: 'ACTIVE',
        createdAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/table-ops/views' && method === 'POST') return { id: 'v2' };
  if (path === '/table-ops/preferences') {
    return [
      {
        id: 'p1',
        userId: null,
        tableCode: 'patients',
        density: 'compact',
        pageSize: 25,
        columnsJson: null,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/table-ops/bulk-jobs' && method === 'GET') {
    return [
      {
        id: 'b1',
        tableCode: 'patients',
        actionCode: 'DISCHARGE',
        recordIdsJson: '["r1"]',
        status: 'QUEUED',
        requestedBy: null,
        requestedAt: '2026-01-01T10:00:00Z',
        completedAt: null,
        resultJson: null,
      },
    ];
  }
  if (path === '/table-ops/bulk-jobs' && method === 'POST') return { id: 'b2' };
  if (path === '/table-ops/export-jobs' && method === 'GET') {
    return [
      {
        id: 'e1',
        tableCode: 'patients',
        format: 'CSV',
        filtersJson: null,
        status: 'QUEUED',
        requestedBy: null,
        requestedAt: '2026-01-01T10:00:00Z',
        completedAt: null,
        fileRef: null,
      },
    ];
  }
  if (path === '/table-ops/export-jobs' && method === 'POST') return { id: 'e2' };
  if (path === '/table-ops/summary') {
    return {
      activeViews: 1,
      activePreferences: 1,
      queuedBulkJobs: 1,
      completedBulkJobs: 0,
      queuedExportJobs: 1,
      completedExportJobs: 0,
    };
  }
  return {};
}

describe('TableOpsWorkspace', () => {
  it('renders summary and saved views', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<TableOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Data Table Operations')).toBe(true);
    expect(textIncludes(mounted.container, 'Active views')).toBe(true);
    expect(textIncludes(mounted.container, 'Active patients')).toBe(true);
    mounted.unmount();
  });

  it('creates a saved view', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<TableOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'View table code', 'patients');
    await typeInto(mounted.container, 'View name', 'My view');
    await clickButton(mounted.container, 'Save view');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/table-ops/views' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ tableCode: 'patients', name: 'My view' });
    mounted.unmount();
  });

  it('completes a bulk job and queues an export job', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<TableOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Bulk jobs');
    await flush();
    expect(textIncludes(mounted.container, 'DISCHARGE')).toBe(true);
    await clickButton(mounted.container, 'Complete');
    await flush();
    const bulkCall = fixture.calls.find((c) => c.path === '/table-ops/bulk-jobs/b1/status' && c.options?.method === 'PATCH');
    expect(bulkCall).toBeTruthy();
    expect(JSON.parse(String(bulkCall?.options?.body))).toEqual({ status: 'COMPLETED' });

    await clickButton(mounted.container, 'Export jobs');
    await flush();
    expect(textIncludes(mounted.container, 'CSV')).toBe(true);
    await typeInto(mounted.container, 'Export table code', 'patients');
    await clickButton(mounted.container, 'Queue export');
    await flush();
    const exportCall = fixture.calls.find((c) => c.path === '/table-ops/export-jobs' && c.options?.method === 'POST');
    expect(exportCall).toBeTruthy();
    expect(JSON.parse(String(exportCall?.options?.body))).toMatchObject({ tableCode: 'patients', format: 'CSV' });
    mounted.unmount();
  });
});
