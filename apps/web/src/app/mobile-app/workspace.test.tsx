import { act } from 'react';
import { describe, expect, it } from 'vitest';
import { MobileAppWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/mobile-shell/configs') {
    return [
      {
        id: 'cfg1',
        appName: 'Squamed Staff',
        audience: 'STAFF',
        themeColor: '#0f766e',
        offlineEnabled: true,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/mobile-shell/nav-items') {
    return [
      { id: 'nav1', label: 'Home', routePath: '/', icon: null, position: 0, roleScope: null, status: 'ACTIVE' },
      { id: 'nav2', label: 'Patients', routePath: '/patients', icon: null, position: 1, roleScope: null, status: 'ACTIVE' },
    ];
  }
  if (path === '/mobile-shell/cache-manifests') {
    return [{ id: 'cache1', resourcePath: '/worklists', cacheStrategy: 'NETWORK_FIRST', status: 'ACTIVE' }];
  }
  if (path === '/mobile-shell/install-prompts') {
    return [{ id: 'prompt1', platform: 'WEB', promptText: 'Add Squamed Mobile to your home screen', status: 'ACTIVE' }];
  }
  if (path === '/mobile-shell/push-registrations' && method === 'GET') {
    return [{ id: 'push1', userId: null, platform: 'WEB', endpointRef: 'device-1', status: 'REGISTERED' }];
  }
  if (path === '/mobile-shell/push-registrations' && method === 'POST') {
    return { id: 'push2', userId: null, platform: 'WEB', endpointRef: 'web-test', status: 'REGISTERED' };
  }
  if (path === '/mobile-shell/themes') {
    return [{ id: 'theme1', themeCode: 'TEAL', primaryColor: '#0f766e', status: 'ACTIVE' }];
  }
  if (path === '/mobile-shell/summary') {
    return {
      activeConfigs: 1,
      activeNavItems: 2,
      activeCacheManifests: 1,
      activeInstallPrompts: 1,
      registeredPushRegistrations: 1,
      activeThemes: 1,
    };
  }
  return {};
}

describe('MobileAppWorkspace', () => {
  it('renders the standalone shell, bottom nav, install prompt and quick links', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<MobileAppWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Squamed Mobile')).toBe(true);
    expect(textIncludes(mounted.container, 'Squamed Staff')).toBe(true);
    for (const label of ['Home', 'Patients', 'Tasks', 'Alerts', 'Profile']) {
      expect(textIncludes(mounted.container, label)).toBe(true);
    }
    expect(textIncludes(mounted.container, 'Add Squamed Mobile to your home screen')).toBe(true);
    expect(textIncludes(mounted.container, 'Active shell configs')).toBe(true);

    for (const href of ['/worklists', '/tasks', '/handoffs', '/approvals', '/patients', '/portal']) {
      expect(mounted.container.querySelector(`a[href="${href}"]`)).toBeTruthy();
    }
    expect(fixture.calls.some((call) => call.path === '/mobile-shell/summary')).toBe(true);
    mounted.unmount();
  });

  it('updates the offline indicator when connectivity changes', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<MobileAppWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    const indicator = () => mounted.container.querySelector('[data-testid="offline-indicator"]');
    expect(indicator()?.textContent).toBe('Online');

    await act(async () => {
      window.dispatchEvent(new Event('offline'));
    });
    expect(indicator()?.textContent).toBe('Offline');
    expect(textIncludes(mounted.container, 'You are offline')).toBe(true);

    await act(async () => {
      window.dispatchEvent(new Event('online'));
    });
    expect(indicator()?.textContent).toBe('Online');
    mounted.unmount();
  });

  it('changes language from the language picker', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<MobileAppWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await chooseOption(mounted.container, 'Language', 'hi');
    expect(document.documentElement.lang).toBe('hi');
    await clickButton(mounted.container, 'Profile');
    await flush();
    expect(textIncludes(mounted.container, 'Current language: Hindi')).toBe(true);
    mounted.unmount();
    document.documentElement.lang = 'en';
  });

  it('dismisses and accepts the install prompt', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<MobileAppWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Install app');
    expect(textIncludes(mounted.container, 'Squamed Mobile installed')).toBe(true);
    mounted.unmount();

    const second = mount(<MobileAppWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await clickButton(second.container, 'Not now');
    expect(textIncludes(second.container, 'Add Squamed Mobile to your home screen')).toBe(false);
    second.unmount();
  });

  it('renders the offline banner and install button, and uses a captured install prompt', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<MobileAppWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await act(async () => {
      window.dispatchEvent(new Event('offline'));
    });
    const banner = mounted.container.querySelector('[role="alert"]');
    expect(banner?.textContent).toContain('You are offline');
    const installButton = Array.from(mounted.container.querySelectorAll('button')).find(
      (button) => button.textContent?.trim() === 'Install app',
    );
    expect(installButton).toBeTruthy();

    let prompted = false;
    const promptEvent = new Event('beforeinstallprompt', { cancelable: true }) as Event & {
      prompt: () => Promise<void>;
      userChoice: Promise<{ outcome: 'accepted' | 'dismissed' }>;
    };
    promptEvent.prompt = async () => {
      prompted = true;
    };
    promptEvent.userChoice = Promise.resolve({ outcome: 'accepted' as const });
    await act(async () => {
      window.dispatchEvent(promptEvent);
    });
    await clickButton(mounted.container, 'Install app');
    await flush();
    expect(prompted).toBe(true);
    expect(textIncludes(mounted.container, 'Squamed Mobile installed')).toBe(true);
    mounted.unmount();
  });

  it('registers push notifications from the alerts tab', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<MobileAppWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Alerts');
    await flush();
    expect(textIncludes(mounted.container, 'device-1')).toBe(true);

    await clickButton(mounted.container, 'Enable push notifications');
    await flush();
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/mobile-shell/push-registrations' && entry.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ platform: 'WEB', status: 'REGISTERED' });
    expect(textIncludes(mounted.container, 'Push notifications registered on this device.')).toBe(true);
    mounted.unmount();
  });
});
