'use client';

import { useEffect, useRef } from 'react';
import { useAuth } from '@squamed/auth';
import { flushOutbox } from '@/lib/offline/outbox';
import { API_BASE } from '@/lib/use-api';

/**
 * Chunk-00 item 13 client runtime: registers the offline shell service worker
 * and drains the store-and-forward outbox when connectivity returns (plus once
 * per mount/token change, covering writes queued while the tab was closed).
 */
export function ServiceWorkerRegistrar() {
  const { accessToken } = useAuth();
  const tokenRef = useRef(accessToken);

  useEffect(() => {
    tokenRef.current = accessToken;
  }, [accessToken]);

  useEffect(() => {
    if ('serviceWorker' in navigator) {
      void navigator.serviceWorker.register('/sw.js').catch(() => undefined);
    }

    const drain = () => {
      const token = tokenRef.current;
      // The outbox stores API paths; without the base URL a replay hits the web origin and 404s.
      void flushOutbox({
        baseUrl: API_BASE,
        ...(token ? { headers: { Authorization: `Bearer ${token}` } } : {}),
      });
    };
    window.addEventListener('online', drain);
    drain();
    return () => window.removeEventListener('online', drain);
  }, [accessToken]);

  return null;
}
