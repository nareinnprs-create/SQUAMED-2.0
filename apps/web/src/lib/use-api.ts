'use client';

import { useCallback } from 'react';
import { useAuth } from '@squamed/auth';
import { enqueueOfflineWrite } from '@/lib/offline/outbox';
import { isWriteAllowed } from '@/lib/offline/write-whitelist';
import { registerOfflineFlows } from '@/lib/offline/offline-flows';

// H3.2: the three offline-safe flows register once, before any request can be queued.
registerOfflineFlows();

export const API_BASE = process.env.NEXT_PUBLIC_API_BASE_URL ?? 'http://localhost:8080/api/v1';

/** Carries the HTTP status so a caller can tell "your role cannot read this" from "the call broke". */
export class ApiError extends Error {
  constructor(
    message: string,
    readonly status: number,
  ) {
    super(message);
    this.name = 'ApiError';
  }
}

export function useApi() {
  const { accessToken, isLoading, refreshSession } = useAuth();

  const fetchWithAuth = useCallback(
    async (path: string, options: RequestInit = {}): Promise<Response> => {
      const headersFor = (token: string | null): Record<string, string> => ({
        ...(options.body instanceof FormData ? {} : { 'Content-Type': 'application/json' }),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...(options.headers as Record<string, string> | undefined),
      });
      const storedToken = (): string | null =>
        typeof window !== 'undefined' ? window.localStorage.getItem('squamed.auth.access-token') : accessToken;
      const expiresSoon = (token: string | null): boolean => {
        if (!token) return false;
        try {
          const part = token.split('.')[1];
          if (!part) return false;
          const payload = JSON.parse(atob(part.replace(/-/g, '+').replace(/_/g, '/'))) as { exp?: number };
          // 10-minute margin absorbs client/server clock skew before the server rejects the token.
          return typeof payload.exp === 'number' && payload.exp * 1000 - Date.now() < 600_000;
        } catch {
          return false;
        }
      };
      let token = accessToken;
      if (expiresSoon(token)) {
        try {
          if (await refreshSession()) token = storedToken();
        } catch {
          // Fall through; the 401 path below will retry.
        }
      }
      let response = await fetch(`${API_BASE}${path}`, { ...options, headers: headersFor(token) });
      if (response.status === 401) {
        try {
          const refreshed = await refreshSession();
          if (refreshed) {
            response = await fetch(`${API_BASE}${path}`, { ...options, headers: headersFor(storedToken()) });
          }
        } catch {
          // Fall through to the normal 401 error handling.
        }
      }
      return response;
    },
    [accessToken, refreshSession],
  );

  const apiFetch = useCallback(
    async <T,>(path: string, options: RequestInit = {}): Promise<T> => {
      const method = (options.method ?? 'GET').toUpperCase();
      let response: Response;
      try {
        response = await fetchWithAuth(path, options);
      } catch (error) {
        // H3.2: a network failure on a whitelisted clinical write is queued, not lost. The caller gets
        // a queued marker so the screen can say "saved offline" instead of showing a red error.
        if (method !== 'GET' && isWriteAllowed(method, path)) {
          const body = typeof options.body === 'string' ? JSON.parse(options.body) : undefined;
          const queued = enqueueOfflineWrite(method as 'POST' | 'PUT' | 'PATCH' | 'DELETE', path, body);
          if (queued.accepted) return { queued: true, idempotencyKey: queued.idempotencyKey } as T;
        }
        throw error instanceof Error ? error : new Error('The network is unreachable');
      }
      if (!response.ok) {
        const body = await response.json().catch(() => null);
        // A refused permission is not an error to show raw: 'Permission ... is required for
        // AnalyticsController.overview(..)' tells a nurse nothing and reads like a crash.
        if (response.status === 403) {
          throw new ApiError('Your role does not include this area.', 403);
        }
        throw new ApiError(body?.error?.message ?? `Request failed (${response.status})`, response.status);
      }
      const json = (await response.json()) as { data: T; success: boolean };
      return json.data;
    },
    [fetchWithAuth],
  );

  /** Raw response for non-JSON payloads (e.g. patient photo bytes). */
  const apiFetchRaw = useCallback(
    async (path: string, options: RequestInit = {}): Promise<Response> => {
      const response = await fetchWithAuth(path, options);
      if (!response.ok) {
        const body = await response.json().catch(() => null);
        // A refused permission is not an error to show raw: 'Permission ... is required for
        // AnalyticsController.overview(..)' tells a nurse nothing and reads like a crash.
        if (response.status === 403) {
          throw new ApiError('Your role does not include this area.', 403);
        }
        throw new ApiError(body?.error?.message ?? `Request failed (${response.status})`, response.status);
      }
      return response;
    },
    [fetchWithAuth],
  );

  return { apiFetch, apiFetchRaw, isReady: accessToken !== null && !isLoading };
}
