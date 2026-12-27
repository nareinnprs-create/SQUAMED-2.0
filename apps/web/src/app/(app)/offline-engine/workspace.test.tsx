import { describe, expect, it } from 'vitest';
import { OfflineEngineWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/offline-engine/packs' && method === 'GET') {
    return [
      {
        id: 'p1',
        packCode: 'WARD-BASIC',
        name: 'Ward basic pack',
        department: 'General Ward',
        scope: 'WARD',
        version: '1.0',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/offline-engine/packs' && method === 'POST') return { id: 'p2' };
  if (path === '/offline-engine/packs/p1/status') return { id: 'p1', status: 'INACTIVE' };
  if (path === '/offline-engine/pack-items') {
    return [
      {
        id: 'i1',
        packId: 'p1',
        resourcePath: '/api/v1/wards/notes',
        cachePolicy: 'WRITE_QUEUE',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/offline-engine/sync-queue') {
    return [
      {
        id: 'q1',
        userId: null,
        deviceId: 'TAB-01',
        entityType: 'VITALS',
        entityRef: 'vitals-1',
        payloadJson: '{"hr":80}',
        status: 'QUEUED',
        queuedAt: '2026-01-01T10:00:00Z',
        syncedAt: null,
      },
    ];
  }
  if (path === '/offline-engine/sync-queue/q1/status') return { id: 'q1', status: 'FAILED' };
  if (path === '/offline-engine/conflicts') {
    return [
      {
        id: 'c1',
        queueId: 'q1',
        entityRef: 'vitals-1',
        localJson: '{"hr":82}',
        serverJson: '{"hr":80}',
        resolution: null,
        status: 'OPEN',
        resolvedBy: null,
        resolvedAt: null,
      },
    ];
  }
  if (path === '/offline-engine/conflicts/c1/status') return { id: 'c1', status: 'RESOLVED', resolution: 'KEEP_LOCAL' };
  if (path === '/offline-engine/paper-fallbacks') {
    return [
      {
        id: 'f1',
        department: 'Emergency',
        formCode: 'ED-TRIAGE',
        status: 'READY',
        lastPrintedAt: null,
      },
    ];
  }
  if (path === '/offline-engine/health-checks') {
    return [
      {
        id: 'h1',
        deviceId: 'TAB-01',
        result: 'PASS',
        details: null,
        status: 'COMPLETED',
        checkedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/offline-engine/summary') {
    return {
      activePacks: 1,
      activePackItems: 1,
      queuedSyncItems: 1,
      failedSyncItems: 0,
      openConflicts: 1,
      readyPaperFallbacks: 1,
      failedHealthChecks: 0,
    };
  }
  return {};
}

describe('OfflineEngineWorkspace', () => {
  it('renders summary, packs and conflicts', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OfflineEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Offline Sync & Conflict Engine')).toBe(true);
    expect(textIncludes(mounted.container, 'Active packs')).toBe(true);
    expect(textIncludes(mounted.container, 'Open conflicts')).toBe(true);
    expect(textIncludes(mounted.container, 'WARD-BASIC')).toBe(true);
    await clickButton(mounted.container, 'Conflicts');
    await flush();
    expect(textIncludes(mounted.container, 'vitals-1')).toBe(true);
    mounted.unmount();
  });

  it('creates an offline pack', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OfflineEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Pack code', 'ED-FAST');
    await typeInto(mounted.container, 'Pack name', 'ED fast track');
    await typeInto(mounted.container, 'Pack department', 'Emergency');
    await typeInto(mounted.container, 'Pack version', '2.0');
    await clickButton(mounted.container, 'Create pack');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/offline-engine/packs' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      packCode: 'ED-FAST',
      name: 'ED fast track',
      department: 'Emergency',
      scope: 'WARD',
      version: '2.0',
    });
    mounted.unmount();
  });

  it('marks a queued item failed and resolves a conflict', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OfflineEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Sync queue');
    await flush();
    await clickButton(mounted.container, 'Mark failed');
    await flush();
    const failed = fixture.calls.find((c) => c.path === '/offline-engine/sync-queue/q1/status');
    expect(failed?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(failed?.options?.body))).toMatchObject({ status: 'FAILED' });

    await clickButton(mounted.container, 'Conflicts');
    await flush();
    await clickButton(mounted.container, 'Keep local');
    await flush();
    const resolved = fixture.calls.find((c) => c.path === '/offline-engine/conflicts/c1/status');
    expect(resolved?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(resolved?.options?.body))).toMatchObject({
      status: 'RESOLVED',
      resolution: 'KEEP_LOCAL',
    });
    mounted.unmount();
  });
});
