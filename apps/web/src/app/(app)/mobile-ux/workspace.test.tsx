import { describe, expect, it } from 'vitest';
import { MobileUxWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/mobile-ux/pwa-configs' && method === 'GET') {
    return [
      {
        id: 'pwa1',
        appName: 'Squamed Care',
        themeColor: '#0f766e',
        manifestUrl: '/manifest.webmanifest',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/mobile-ux/pwa-configs' && method === 'POST') return { id: 'pwa2' };
  if (path.startsWith('/mobile-ux/pwa-configs/') && method === 'PATCH') return { id: 'pwa1', status: 'INACTIVE' };
  if (path === '/mobile-ux/push-tokens') return [];
  if (path === '/mobile-ux/mobile-sessions') return [];
  if (path === '/mobile-ux/sync-batches' && method === 'GET') {
    return [
      {
        id: 'sb1',
        userId: null,
        deviceId: 'ward-tablet-01',
        recordCount: 12,
        status: 'QUEUED',
        syncedAt: null,
      },
    ];
  }
  if (path === '/mobile-ux/sync-batches' && method === 'POST') return { id: 'sb2' };
  if (path === '/mobile-ux/conflicts') return [];
  if (path === '/mobile-ux/locale-packs') return [];
  if (path === '/mobile-ux/translations') return [];
  if (path === '/mobile-ux/accessibility-audits') return [];
  if (path === '/mobile-ux/low-literacy') return [];
  if (path === '/mobile-ux/deep-links') return [];
  if (path === '/mobile-ux/summary') {
    return {
      activePwaConfigs: 1,
      activePushTokens: 2,
      activeSessions: 3,
      queuedSyncBatches: 1,
      failedSyncBatches: 0,
      openConflicts: 1,
      activeLocalePacks: 1,
      activeTranslations: 4,
      failedAudits: 1,
      publishedLowLiteracy: 1,
      activeDeepLinks: 2,
    };
  }
  return [];
}

describe('MobileUxWorkspace', () => {
  it('renders summary, PWA configs and sync batches', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<MobileUxWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active PWA configs')).toBe(true);
    expect(textIncludes(mounted.container, 'Open conflicts')).toBe(true);
    expect(textIncludes(mounted.container, 'Squamed Care')).toBe(true);
    await clickButton(mounted.container, 'Sync batches');
    await flush();
    expect(textIncludes(mounted.container, 'ward-tablet-01')).toBe(true);
    mounted.unmount();
  });

  it('creates a PWA config', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<MobileUxWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'PWA app name', 'Squamed Field');
    await typeInto(mounted.container, 'PWA theme color', '#1d4ed8');
    await typeInto(mounted.container, 'PWA manifest URL', '/field.webmanifest');
    await clickButton(mounted.container, 'Create PWA config');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/mobile-ux/pwa-configs' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      appName: 'Squamed Field',
      themeColor: '#1d4ed8',
      manifestUrl: '/field.webmanifest',
    });
    mounted.unmount();
  });

  it('updates PWA status', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<MobileUxWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Deactivate');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/mobile-ux/pwa-configs/pwa1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'INACTIVE' });
    mounted.unmount();
  });
});
