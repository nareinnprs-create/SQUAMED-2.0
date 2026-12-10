'use client';

import { useEffect, useRef } from 'react';
import { REALTIME_EVENT, type RealtimeFrame } from '@/providers/RealtimeProvider';

/**
 * Refetch a board when a matching domain event arrives, instead of waiting for the next poll.
 * Prefixes match the event type (`emergency` covers `emergency.triaged` and `emergency.registered`).
 * Reloads are debounced: a burst of events must not turn into a burst of requests.
 */
export function useRealtimeRefresh(prefixes: string[], reload: () => void, debounceMs = 300) {
  const reloadRef = useRef(reload);
  reloadRef.current = reload;
  const prefixesRef = useRef(prefixes);
  prefixesRef.current = prefixes;

  useEffect(() => {
    if (typeof window === 'undefined') return;
    let timer: ReturnType<typeof setTimeout> | null = null;

    const listener = (event: Event) => {
      const frame = (event as CustomEvent<RealtimeFrame>).detail;
      const payload = frame?.event as { eventType?: string } | undefined;
      const eventType = payload?.eventType ?? (typeof frame?.type === 'string' ? frame.type : '');
      if (!eventType) return;
      const matches = prefixesRef.current.some(
        (prefix) => eventType === prefix || eventType.startsWith(`${prefix}.`) || eventType.startsWith(prefix),
      );
      if (!matches) return;
      if (timer) clearTimeout(timer);
      timer = setTimeout(() => reloadRef.current(), debounceMs);
    };

    window.addEventListener(REALTIME_EVENT, listener);
    return () => {
      window.removeEventListener(REALTIME_EVENT, listener);
      if (timer) clearTimeout(timer);
    };
  }, [debounceMs]);
}
