'use client';

import { useCallback, useEffect, useRef, useState } from 'react';

export interface LivePushEvent {
  type?: string;
  eventType?: string;
  topic?: string;
  topicCode?: string;
  occurredAt?: string;
  [key: string]: unknown;
}

export type LivePushConnectionStatus = 'idle' | 'connecting' | 'connected' | 'reconnecting' | 'unavailable';

export interface LivePushHookOptions {
  apiFetch?: <T>(path: string, options?: RequestInit) => Promise<T>;
  topics: string[];
  enabled?: boolean;
  maxEvents?: number;
}

export interface LivePushHookState {
  status: LivePushConnectionStatus;
  events: LivePushEvent[];
  lastEventAt: string | null;
  backfill: () => Promise<void>;
}

const MAX_BACKOFF_MS = 30_000;
const BASE_BACKOFF_MS = 1_000;

export function resolveLivePushEndpoint(): string | null {
  // Only connect when an authenticated push endpoint is explicitly configured; the REST cursor
  // backfill remains available otherwise.
  return process.env.NEXT_PUBLIC_LIVE_PUSH_URL ?? process.env.NEXT_PUBLIC_LIVE_PUSH_WS_URL ?? null;
}

/**
 * Live push transport: subscribes to topics over WebSocket, reconnects with exponential backoff
 * and backfills missed deliveries from the cursor/delivery API. Falls back to a no-op when no
 * endpoint or WebSocket implementation is available.
 */
export function useLivePush({
  apiFetch,
  topics,
  enabled = true,
  maxEvents = 100,
}: LivePushHookOptions): LivePushHookState {
  const [status, setStatus] = useState<LivePushConnectionStatus>('idle');
  const [events, setEvents] = useState<LivePushEvent[]>([]);
  const [lastEventAt, setLastEventAt] = useState<string | null>(null);
  const topicsRef = useRef(topics);
  topicsRef.current = topics;
  const apiFetchRef = useRef(apiFetch);
  apiFetchRef.current = apiFetch;
  const maxEventsRef = useRef(maxEvents);
  maxEventsRef.current = maxEvents;

  const appendEvent = useCallback((event: LivePushEvent) => {
    setEvents((prev) => [...prev.slice(-(maxEventsRef.current - 1)), event]);
    const at = typeof event.occurredAt === 'string' ? event.occurredAt : new Date().toISOString();
    setLastEventAt(at);
  }, []);

  const backfill = useCallback(async () => {
    const fetchApi = apiFetchRef.current;
    if (!fetchApi) return;
    try {
      const cursors = await fetchApi<Array<Record<string, unknown>>>('/live-push/cursors').catch(() => []);
      const latestCursor = (Array.isArray(cursors) ? cursors : [])
        .map((cursor) => (typeof cursor.lastEventAt === 'string' ? cursor.lastEventAt : null))
        .filter((value): value is string => Boolean(value))
        .sort()
        .pop();
      if (latestCursor) {
        setLastEventAt((prev) => (prev && prev > latestCursor ? prev : latestCursor));
      }
      const deliveries = await fetchApi<Array<Record<string, unknown>>>('/live-push/deliveries').catch(() => []);
      const missed = (Array.isArray(deliveries) ? deliveries : [])
        .filter((delivery) => {
          const createdAt = typeof delivery.createdAt === 'string' ? delivery.createdAt : null;
          return latestCursor ? createdAt !== null && createdAt > latestCursor : true;
        })
        .map((delivery) => ({
          type: 'delivery',
          eventType: 'livepush.delivery',
          topicCode: typeof delivery.topicCode === 'string' ? delivery.topicCode : undefined,
          occurredAt: typeof delivery.createdAt === 'string' ? delivery.createdAt : undefined,
          delivery,
        })) as LivePushEvent[];
      for (const event of missed) appendEvent(event);
    } catch {
      // Backfill is best-effort; the live stream still delivers new events.
    }
  }, [appendEvent]);

  const topicsKey = topics.join('|');

  useEffect(() => {
    if (!enabled) {
      setStatus('idle');
      return;
    }
    const endpoint = resolveLivePushEndpoint();
    const WebSocketCtor = typeof window !== 'undefined' ? window.WebSocket : undefined;
    if (!endpoint || typeof WebSocketCtor === 'undefined') {
      setStatus('unavailable');
      return;
    }

    let disposed = false;
    let socket: WebSocket | null = null;
    let timer: ReturnType<typeof setTimeout> | null = null;
    let attempt = 0;

    const scheduleReconnect = () => {
      if (disposed) return;
      setStatus('reconnecting');
      const delay = Math.min(MAX_BACKOFF_MS, BASE_BACKOFF_MS * 2 ** attempt);
      attempt += 1;
      timer = setTimeout(connect, delay);
    };

    const connect = () => {
      if (disposed) return;
      setStatus(attempt === 0 ? 'connecting' : 'reconnecting');
      try {
        socket = new WebSocketCtor(endpoint);
      } catch {
        scheduleReconnect();
        return;
      }
      socket.onopen = () => {
        attempt = 0;
        setStatus('connected');
        try {
          socket?.send(JSON.stringify({ type: 'subscribe', topics: topicsRef.current }));
        } catch {
          // Ignore subscribe send failures; reconnect will retry.
        }
        void backfill();
      };
      socket.onmessage = (message: MessageEvent) => {
        try {
          const raw = JSON.parse(String(message.data)) as Record<string, unknown>;
          const nested = raw && typeof raw.event === 'object' && raw.event !== null ? (raw.event as Record<string, unknown>) : null;
          appendEvent((nested ?? raw) as LivePushEvent);
        } catch {
          // Skip malformed frames.
        }
      };
      socket.onerror = () => {
        try {
          socket?.close();
        } catch {
          // Close is best-effort.
        }
      };
      socket.onclose = () => {
        if (disposed) return;
        scheduleReconnect();
      };
    };

    connect();

    return () => {
      disposed = true;
      if (timer) clearTimeout(timer);
      if (socket) {
        socket.onopen = null;
        socket.onmessage = null;
        socket.onerror = null;
        socket.onclose = null;
        try {
          socket.close();
        } catch {
          // Ignore close failures during cleanup.
        }
      }
    };
  }, [enabled, topicsKey, appendEvent, backfill]);

  return { status, events, lastEventAt, backfill };
}
