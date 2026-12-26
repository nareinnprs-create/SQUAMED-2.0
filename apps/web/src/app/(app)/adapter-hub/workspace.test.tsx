import { describe, expect, it } from 'vitest';
import { AdapterHubWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/adapter-hub/adapters' && method === 'GET') {
    return [
      {
        id: 'ad1',
        adapterCode: 'ADAPTER_ABDM',
        adapterName: 'ABDM / ABHA Adapter',
        category: 'ABDM',
        mode: 'SANDBOX',
        endpointUrl: null,
        credentialStatus: 'PENDING',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/adapter-hub/adapters' && method === 'POST') return { id: 'ad2' };
  if (path === '/adapter-hub/runs') return [];
  if (path === '/adapter-hub/dlq' && method === 'GET') {
    return [
      {
        id: 'd1',
        adapterCode: 'ADAPTER_NHCX',
        payload: '{"claim":1}',
        errorReason: 'Gateway timeout',
        status: 'OPEN',
        retryCount: 0,
        nextRetryAt: null,
        resolvedAt: null,
      },
    ];
  }
  if (path === '/adapter-hub/dlq' && method === 'POST') return { id: 'd2' };
  if (path === '/adapter-hub/replays' && method === 'GET') return [];
  if (path === '/adapter-hub/replays' && method === 'POST') return { id: 'r1' };
  if (path === '/adapter-hub/webhooks') return [];
  if (path === '/adapter-hub/api-clients') return [];
  if (path === '/adapter-hub/certifications') return [];
  if (path === '/adapter-hub/summary') {
    return {
      activeAdapters: 12,
      degradedAdapters: 1,
      failedRuns: 2,
      openDlq: 1,
      queuedReplays: 0,
      activeWebhooks: 3,
      failedDeliveries: 0,
      activeClients: 2,
      certifiedAdapters: 1,
      pendingCertifications: 1,
    };
  }
  return {};
}

describe('AdapterHubWorkspace', () => {
  it('renders summary, adapters and DLQ messages', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AdapterHubWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Integration Adapter Hub')).toBe(true);
    expect(textIncludes(mounted.container, 'Active adapters')).toBe(true);
    expect(textIncludes(mounted.container, 'ABDM / ABHA Adapter')).toBe(true);
    await clickButton(mounted.container, 'DLQ');
    await flush();
    expect(textIncludes(mounted.container, 'Gateway timeout')).toBe(true);
    mounted.unmount();
  });

  it('registers an adapter', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AdapterHubWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Adapter code', 'ADAPTER_RIS');
    await typeInto(mounted.container, 'Adapter name', 'RIS Reporting Adapter');
    await clickButton(mounted.container, 'Save adapter');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/adapter-hub/adapters' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      adapterCode: 'ADAPTER_RIS',
      adapterName: 'RIS Reporting Adapter',
      category: 'ABDM',
    });
    mounted.unmount();
  });

  it('queues a replay job', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AdapterHubWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Replays');
    await flush();
    await typeInto(mounted.container, 'Replay DLQ message ID', '11111111-1111-1111-1111-111111111111');
    await typeInto(mounted.container, 'Replay notes', 'Manual retry');
    await clickButton(mounted.container, 'Queue replay');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/adapter-hub/replays' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      dlqMessageId: '11111111-1111-1111-1111-111111111111',
      notes: 'Manual retry',
    });
    mounted.unmount();
  });
});
