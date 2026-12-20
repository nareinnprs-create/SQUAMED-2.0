'use client';

import { createContext, useContext, useEffect, useRef, useState } from 'react';
import type { ReactNode } from 'react';
import { useAuth } from '@squamed/auth';
import { PHARMACY_SATELLITE_LOCATIONS, roleLocations } from '@/lib/role-cockpits';

export const REALTIME_EVENT = 'squamed:realtime';

function subscribeFrame(roles: readonly string[] | undefined, permissions: readonly string[] | undefined) {
  const perms = permissions ?? [];
  const topics = new Set<string>(['notification', 'message', 'handoff', 'admission', 'encounter']);
  const has = (prefix: string) => perms.some((permission) => permission.startsWith(prefix));
  if (has('emergency:')) topics.add('emergency');
  if (has('pharmacy:')) topics.add('pharmacy');
  if (has('billing:')) topics.add('billing');
  if (has('laboratory:')) {
    topics.add('laboratory');
    topics.add('lab');
  }
  if (has('radiology:')) topics.add('radiology');
  if (has('ipd:')) topics.add('ipd');
  if (has('surgery:')) topics.add('surgery');
  if (has('workflow:')) topics.add('workflow');
  const codes = (roles ?? []).map((role) => role.toUpperCase());
  const frame: { type: 'subscribe'; topics: string[]; locations?: string[] } = {
    type: 'subscribe',
    topics: [...topics],
  };
  if (codes.some((code) => code === 'PHARMACIST' || code === 'PHARMACY_ASSISTANT')) {
    frame.locations = ['MAIN', 'PHARMACY', ...PHARMACY_SATELLITE_LOCATIONS];
  } else if (codes.some((code) => code === 'AMBULANCE_EMT' || code.includes('EMERGENCY'))) {
    frame.locations = ['EMERGENCY', 'IPD', 'OT', 'ICU', 'LABORATORY', 'RADIOLOGY', 'PHARMACY', 'BILLING'];
  } else {
    // General clinical seats receive every hospital event their topic permissions allow.
    const scoped = roleLocations(roles);
    if (scoped.length > 1) frame.locations = scoped;
  }
  return frame;
}

function resolveWsBase(): string {
  const explicit = process.env.NEXT_PUBLIC_WS_URL;
  if (explicit) return explicit;
  const apiBase = process.env.NEXT_PUBLIC_API_BASE_URL;
  if (apiBase) {
    return (
      apiBase.replace('https://', 'wss://').replace('http://', 'ws://').replace(/\/api\/v1\/?$/, '') +
      '/ws'
    );
  }
  return 'ws://localhost:8080/ws';
}

const WS_BASE = resolveWsBase();

export type RealtimeFrame = Record<string, unknown>;

interface RealtimeContextValue {
  connected: boolean;
  lastEvent: RealtimeFrame | null;
}

const RealtimeContext = createContext<RealtimeContextValue>({
  connected: false,
  lastEvent: null,
});

export function RealtimeProvider({ children }: { children: ReactNode }) {
  const { accessToken, user } = useAuth();
  const tokenRef = useRef(accessToken);
  tokenRef.current = accessToken;
  const userRef = useRef(user);
  userRef.current = user;
  const hasSession = Boolean(accessToken);
  const [connected, setConnected] = useState(false);
  const [lastEvent, setLastEvent] = useState<RealtimeFrame | null>(null);

  useEffect(() => {
    if (typeof window === 'undefined') return;
    if (!hasSession) {
      setConnected(false);
      return;
    }

    let disposed = false;
    let socket: WebSocket | null = null;
    let retry = 0;
    let reconnectTimer: ReturnType<typeof setTimeout> | null = null;
    let heartbeat: ReturnType<typeof setInterval> | null = null;

    const scheduleReconnect = () => {
      if (disposed || reconnectTimer) return;
      const delay = Math.min(30_000, 1_000 * 2 ** retry);
      retry += 1;
      reconnectTimer = setTimeout(() => {
        reconnectTimer = null;
        connect();
      }, delay);
    };

    const connect = () => {
      if (disposed) return;
      try {
        socket = new WebSocket(`${WS_BASE}?token=${tokenRef.current ?? ''}`);
      } catch {
        setConnected(false);
        scheduleReconnect();
        return;
      }

      socket.onopen = () => {
        if (disposed) return;
        retry = 0;
        setConnected(true);
        // Role/location-scoped subscription: the server filters event frames per seat.
        socket?.send(JSON.stringify(subscribeFrame(userRef.current?.roles, userRef.current?.permissions)));
      };

      socket.onmessage = (event: MessageEvent) => {
        if (disposed) return;
        let parsed: unknown = null;
        try {
          parsed = JSON.parse(event.data as string);
        } catch {
          return;
        }
        if (typeof parsed !== 'object' || parsed === null) return;
        const frame = parsed as RealtimeFrame;
        setLastEvent(frame);
        window.dispatchEvent(new CustomEvent<RealtimeFrame>(REALTIME_EVENT, { detail: frame }));
      };

      // A demo runs on hotel wifi and through proxies that idle-close sockets: reconnect forever,
      // with capped backoff, or the wall stops moving mid-presentation.
      socket.onclose = () => {
        if (disposed) return;
        setConnected(false);
        scheduleReconnect();
      };

      socket.onerror = () => {
        if (!disposed) setConnected(false);
      };
    };

    connect();
    heartbeat = setInterval(() => {
      if (socket?.readyState === WebSocket.OPEN) socket.send('{"type":"ping"}');
    }, 25_000);

    return () => {
      disposed = true;
      if (reconnectTimer) clearTimeout(reconnectTimer);
      if (heartbeat) clearInterval(heartbeat);
      if (socket) socket.close();
    };
  }, [hasSession]);

  return (
    <RealtimeContext.Provider value={{ connected, lastEvent }}>
      {children}
    </RealtimeContext.Provider>
  );
}

export function useRealtime(): RealtimeContextValue {
  return useContext(RealtimeContext);
}

export function useNotificationsRealtime(onNotification: (notification: unknown) => void) {
  const callbackRef = useRef(onNotification);
  callbackRef.current = onNotification;

  useEffect(() => {
    if (typeof window === 'undefined') return;
    const listener = (event: Event) => {
      const detail = (event as CustomEvent<RealtimeFrame>).detail;
      if (detail && detail.type === 'notification.created') {
        callbackRef.current(detail.notification);
      }
    };
    window.addEventListener(REALTIME_EVENT, listener);
    return () => window.removeEventListener(REALTIME_EVENT, listener);
  }, []);
}