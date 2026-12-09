'use client';

import { useEffect, useState } from 'react';
import { REALTIME_EVENT, type RealtimeFrame } from '@/providers/RealtimeProvider';

interface Alert {
  id: string;
  tone: 'critical' | 'warning';
  title: string;
  detail: string;
}

// Only events a clinician must see within a second. Routine writes belong on the boards, not here.
const ALERTS: Record<string, { tone: Alert['tone']; title: string }> = {
  'icu.critical_alert': { tone: 'critical', title: 'ICU critical alert' },
  'bloodbank.transfusion_reaction': { tone: 'critical', title: 'Transfusion reaction' },
  'emergency.trauma_activated': { tone: 'warning', title: 'Trauma team activated' },
  'ops.mass_casualty_declared': { tone: 'critical', title: 'Mass casualty declared' },
  'audit.chain_broken': { tone: 'critical', title: 'Audit chain broken' },
  'ai.incident_reported': { tone: 'warning', title: 'AI incident reported' },
};

const DISMISS_MS = 10_000;
const MAX_VISIBLE = 3;

function describe(payload: Record<string, unknown> | undefined): string {
  if (!payload) return 'Open the module for detail';
  const parts = ['severity', 'message', 'reactionType', 'alertType', 'patientId']
    .map((key) => (payload[key] == null ? null : `${key}: ${String(payload[key])}`))
    .filter(Boolean) as string[];
  return parts.length > 0 ? parts.join(' · ') : 'Open the module for detail';
}

export function AlertToaster() {
  const [alerts, setAlerts] = useState<Alert[]>([]);

  useEffect(() => {
    if (typeof window === 'undefined') return;
    const timers = new Map<string, ReturnType<typeof setTimeout>>();

    const listener = (event: Event) => {
      const frame = (event as CustomEvent<RealtimeFrame>).detail;
      const payload = frame?.event as { eventType?: string; entityId?: string; payload?: Record<string, unknown> } | undefined;
      const eventType = payload?.eventType;
      if (!eventType || !ALERTS[eventType]) return;

      const id = `${eventType}:${payload?.entityId ?? Date.now()}`;
      setAlerts((current) => {
        if (current.some((alert) => alert.id === id)) return current;
        const next = [{ id, tone: ALERTS[eventType].tone, title: ALERTS[eventType].title, detail: describe(payload?.payload) }, ...current];
        return next.slice(0, MAX_VISIBLE);
      });

      if (!timers.has(id)) {
        timers.set(
          id,
          setTimeout(() => {
            timers.delete(id);
            setAlerts((current) => current.filter((alert) => alert.id !== id));
          }, DISMISS_MS),
        );
      }
    };

    window.addEventListener(REALTIME_EVENT, listener);
    return () => {
      window.removeEventListener(REALTIME_EVENT, listener);
      timers.forEach((timer) => clearTimeout(timer));
    };
  }, []);

  if (alerts.length === 0) return null;

  return (
    <div
      aria-live="assertive"
      style={{ position: 'fixed', top: 64, right: 16, zIndex: 60, display: 'flex', flexDirection: 'column', gap: 8, width: 320 }}
    >
      {alerts.map((alert) => (
        <button
          key={alert.id}
          type="button"
          onClick={() => setAlerts((current) => current.filter((item) => item.id !== alert.id))}
          style={{
            textAlign: 'left',
            cursor: 'pointer',
            border: '1px solid var(--sq-border)',
            borderLeft: `4px solid ${alert.tone === 'critical' ? 'var(--sq-critical)' : 'var(--sq-warning, #b26a00)'}`,
            borderRadius: 8,
            padding: '10px 12px',
            background: 'var(--sq-surface, #fff)',
            boxShadow: '0 6px 24px rgba(0,0,0,0.12)',
          }}
        >
          <div style={{ fontSize: 13, fontWeight: 700 }}>{alert.title}</div>
          <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginTop: 2 }}>{alert.detail}</div>
        </button>
      ))}
    </div>
  );
}
