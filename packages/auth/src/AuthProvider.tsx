'use client';

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from 'react';
import type { AuthUser, AuthClient, AuthContextValue, LoginStep } from './types';

const ACCESS_KEY = 'squamed.auth.access-token';
const REFRESH_KEY = 'squamed.auth.refresh-token';
const USER_KEY = 'squamed.auth.user';

function readStoredUser(): AuthUser | null {
  if (typeof window === 'undefined') return null;
  try {
    const raw = window.localStorage.getItem(USER_KEY);
    return raw ? (JSON.parse(raw) as AuthUser) : null;
  } catch {
    return null;
  }
}

function readStoredToken(key: string): string | null {
  if (typeof window === 'undefined') return null;
  return window.localStorage.getItem(key);
}

function tokenExpiryMs(token: string | null): number | null {
  if (!token) return null;
  try {
    const part = token.split('.')[1];
    if (!part) return null;
    const payload = JSON.parse(atob(part.replace(/-/g, '+').replace(/_/g, '/'))) as { exp?: number };
    return typeof payload.exp === 'number' ? payload.exp * 1000 : null;
  } catch {
    return null;
  }
}

const OFFLINE_STORAGE_PREFIXES = [
  'squamed.outbox',
  'squamed.worklists.cache.',
  'squamed.worklists.summary',
  'sq.display-board',
];

/** True for local drafts, offline outbox and cached worklists that may contain PHI. */
export function isOfflineClientStorageKey(key: string): boolean {
  return (
    OFFLINE_STORAGE_PREFIXES.some((prefix) => key.startsWith(prefix)) ||
    key.toLowerCase().includes('draft')
  );
}

/** Shared-device privacy: drop cached API/offline data and tell the service worker to wipe caches. */
export async function clearClientOfflineData(): Promise<void> {
  try {
    const keys: string[] = [];
    for (let index = 0; index < window.localStorage.length; index += 1) {
      const key = window.localStorage.key(index);
      if (key && isOfflineClientStorageKey(key)) keys.push(key);
    }
    keys.forEach((key) => window.localStorage.removeItem(key));
  } catch {
    /* storage unavailable */
  }
  try {
    if (typeof caches !== 'undefined') {
      const keys = await caches.keys();
      await Promise.all(keys.map((key) => caches.delete(key)));
    }
  } catch {
    /* CacheStorage unavailable */
  }
  try {
    if (typeof navigator !== 'undefined' && 'serviceWorker' in navigator) {
      navigator.serviceWorker.controller?.postMessage({ type: 'CLEAR_USER_CACHES' });
    }
  } catch {
    /* service worker unavailable */
  }
}

// Refresh early enough to absorb client/server clock skew.
const REFRESH_MARGIN_MS = 10 * 60_000;

function tokenNeedsRefresh(token: string | null): boolean {
  const expiry = tokenExpiryMs(token);
  if (expiry === null) return true;
  return expiry - Date.now() < REFRESH_MARGIN_MS;
}

export function AuthProvider({
  children,
  authClient,
}: {
  children: ReactNode;
  authClient: AuthClient;
}) {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [accessToken, setAccessToken] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const refreshPromise = useRef<Promise<boolean> | null>(null);

  useEffect(() => {
    const storedUser = readStoredUser();
    const storedAccess = readStoredToken(ACCESS_KEY);
    const storedRefresh = readStoredToken(REFRESH_KEY);
    if (storedUser && storedAccess && storedRefresh) {
      setUser(storedUser);
      setAccessToken(storedAccess);
      if (tokenNeedsRefresh(storedAccess)) {
        void refreshSessionAsync(storedRefresh).then(() => {
          setIsLoading(false);
        });
      } else {
        setIsLoading(false);
      }
    } else {
      setIsLoading(false);
    }
  }, []);

  const refreshSessionAsync = useCallback(
    async (refreshToken: string): Promise<boolean> => {
      const result = await authClient.refresh(refreshToken);
      if (result.step === 'success') {
        setUser(result.user);
        setAccessToken(result.accessToken);
        try {
          window.localStorage.setItem(ACCESS_KEY, result.accessToken);
          window.localStorage.setItem(REFRESH_KEY, result.refreshToken);
          window.localStorage.setItem(USER_KEY, JSON.stringify(result.user));
        } catch {
          /* storage unavailable */
        }
        return true;
      }
      void clearSession();
      return false;
    },
    [],
  );

  const refreshSession = useCallback(
    async (): Promise<boolean> => {
      const refreshToken = readStoredToken(REFRESH_KEY);
      if (!refreshToken) return false;
      if (!refreshPromise.current) {
        refreshPromise.current = refreshSessionAsync(refreshToken).finally(() => {
          refreshPromise.current = null;
        });
      }
      return refreshPromise.current;
    },
    [refreshSessionAsync],
  );

  useEffect(() => {
    if (!accessToken) return;
    const expiry = tokenExpiryMs(accessToken);
    if (expiry === null) return;
    const delay = Math.max(5_000, expiry - Date.now() - REFRESH_MARGIN_MS);
    const timer = window.setTimeout(() => {
      void refreshSession();
    }, delay);
    return () => window.clearTimeout(timer);
  }, [accessToken, refreshSession]);

  const clearSession = useCallback((): Promise<void> => {
    setUser(null);
    setAccessToken(null);
    try {
      window.localStorage.removeItem(ACCESS_KEY);
      window.localStorage.removeItem(REFRESH_KEY);
      window.localStorage.removeItem(USER_KEY);
    } catch {
      /* storage unavailable */
    }
    return clearClientOfflineData();
  }, []);

  const applySuccessfulStep = useCallback((result: Extract<LoginStep, { step: 'success' }>) => {
    setUser(result.user);
    setAccessToken(result.accessToken);
    try {
      window.localStorage.setItem(ACCESS_KEY, result.accessToken);
      window.localStorage.setItem(REFRESH_KEY, result.refreshToken);
      window.localStorage.setItem(USER_KEY, JSON.stringify(result.user));
    } catch {
      /* storage unavailable */
    }
  }, []);

  const login = useCallback(
    async (username: string, password: string, hospitalId?: string): Promise<LoginStep> => {
      const result = await authClient.login(username, password, hospitalId);
      if (result.step === 'success') {
        applySuccessfulStep(result);
      }
      return result;
    },
    [authClient, applySuccessfulStep],
  );

  const verifyMfa = useCallback(
    async (mfaToken: string, code: string): Promise<LoginStep> => {
      const result = await authClient.verifyMfa(mfaToken, code);
      if (result.step === 'success') {
        applySuccessfulStep(result);
      }
      return result;
    },
    [authClient, applySuccessfulStep],
  );

  const ssoCallback = useCallback(
    async (code: string, params: Record<string, string>): Promise<LoginStep> => {
      const result = await authClient.ssoCallback(code, params);
      if (result.step === 'success') {
        applySuccessfulStep(result);
      }
      return result;
    },
    [authClient, applySuccessfulStep],
  );

  const ldapLogin = useCallback(
    async (code: string, username: string, password: string): Promise<LoginStep> => {
      const result = await authClient.ldapLogin(code, username, password);
      if (result.step === 'success') {
        applySuccessfulStep(result);
      }
      return result;
    },
    [authClient, applySuccessfulStep],
  );

  const beginMfaEnrollment = useCallback(
    async (mfaToken: string) => authClient.beginMfaEnrollment(mfaToken),
    [authClient],
  );

  const confirmMfaEnrollment = useCallback(
    async (mfaToken: string, code: string) => {
      const outcome = await authClient.confirmMfaEnrollment(mfaToken, code);
      const result = outcome.result;
      if (result.step === 'success') {
        applySuccessfulStep(result);
      }
      return outcome;
    },
    [authClient, applySuccessfulStep],
  );

  const logout = useCallback(async (): Promise<void> => {
    try {
      const token = readStoredToken(ACCESS_KEY);
      await authClient.logout(token);
    } catch {
      /* best-effort */
    }
    await clearSession();
  }, [authClient, clearSession]);

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      isAuthenticated: user !== null,
      isLoading,
      accessToken,
      login,
      verifyMfa,
      ssoCallback,
      ldapLogin,
      beginMfaEnrollment,
      confirmMfaEnrollment,
      logout,
      refreshSession,
    }),
    [user, isLoading, accessToken, login, verifyMfa, ssoCallback, ldapLogin, beginMfaEnrollment, confirmMfaEnrollment, logout, refreshSession],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return ctx;
}

/** For presentational guards that must still render outside a provider (tests, embeds). */
export function useOptionalAuth(): AuthContextValue | null {
  return useContext(AuthContext) ?? null;
}