// @vitest-environment jsdom
import { act, createElement } from 'react';
import { createRoot } from 'react-dom/client';
import { afterEach, describe, expect, it, vi } from 'vitest';
import {
  AuthProvider,
  clearClientOfflineData,
  isOfflineClientStorageKey,
  useAuth,
} from './AuthProvider';
import type { AuthClient, AuthContextValue } from './types';

(globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;

function mockAuthClient(): AuthClient {
  return {
    login: vi.fn(),
    verifyMfa: vi.fn(),
    ssoCallback: vi.fn(),
    ldapLogin: vi.fn(),
    beginMfaEnrollment: vi.fn(),
    confirmMfaEnrollment: vi.fn(),
    refresh: vi.fn(),
    logout: vi.fn().mockResolvedValue(undefined),
  };
}

afterEach(() => {
  vi.restoreAllMocks();
  localStorage.clear();
  document.body.innerHTML = '';
});

describe('offline data clearing on logout', () => {
  it('identifies offline/draft storage keys', () => {
    expect(isOfflineClientStorageKey('squamed.outbox.v1')).toBe(true);
    expect(isOfflineClientStorageKey('squamed.worklists.cache.board')).toBe(true);
    expect(isOfflineClientStorageKey('sq.display-board.v1')).toBe(true);
    expect(isOfflineClientStorageKey('patient-form-draft')).toBe(true);
    expect(isOfflineClientStorageKey('squamed.a11y.preferences')).toBe(false);
  });

  it('wipes CacheStorage, offline drafts/outbox and notifies the service worker', async () => {
    const cacheKeys = ['squamed-mobile-v3', 'other'];
    const deleted: string[] = [];
    Object.defineProperty(globalThis, 'caches', {
      configurable: true,
      value: {
        keys: vi.fn().mockResolvedValue(cacheKeys),
        delete: vi.fn().mockImplementation(async (key: string) => {
          deleted.push(key);
          return true;
        }),
      },
    });
    const postMessage = vi.fn();
    Object.defineProperty(navigator, 'serviceWorker', {
      configurable: true,
      value: { controller: { postMessage } },
    });

    localStorage.setItem('squamed.outbox.v1', '[]');
    localStorage.setItem('smart-form-draft', '{}');
    localStorage.setItem('squamed.auth.user', '{}');
    localStorage.setItem('squamed.a11y.preferences', '{}');

    let ctx: AuthContextValue | null = null;
    function Probe() {
      ctx = useAuth();
      return null;
    }
    const root = createRoot(document.createElement('div'));
    const client = mockAuthClient();
    await act(async () => {
      root.render(createElement(AuthProvider, { authClient: client, children: createElement(Probe) }));
    });

    await act(async () => {
      await ctx?.logout();
    });

    expect(deleted.sort()).toEqual(['other', 'squamed-mobile-v3']);
    expect(postMessage).toHaveBeenCalledWith({ type: 'CLEAR_USER_CACHES' });
    expect(localStorage.getItem('squamed.outbox.v1')).toBeNull();
    expect(localStorage.getItem('smart-form-draft')).toBeNull();
    expect(localStorage.getItem('squamed.auth.user')).toBeNull();
    expect(localStorage.getItem('squamed.a11y.preferences')).toBe('{}');

    await act(async () => {
      root.unmount();
    });
  });

  it('clearClientOfflineData tolerates missing CacheStorage/service worker', async () => {
    Object.defineProperty(globalThis, 'caches', { configurable: true, value: undefined });
    await expect(clearClientOfflineData()).resolves.toBeUndefined();
  });
});
