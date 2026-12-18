'use client';

import { useCallback, useEffect, useState } from 'react';
import { PageHeader,
  t,
} from '@squamed/ui';
import { useOptionalAuth } from '@squamed/auth';
import { useApi } from '@/lib/use-api';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { REALTIME_EVENT, useRealtime, type RealtimeFrame } from '@/providers/RealtimeProvider';

interface EdDashboard {
  waiting: number;
  inTreatment: number;
  resus: number;
  admitted: number;
  discharged: number;
}

interface BedRow {
  bedId: string;
  status: string;
}

interface Schedule {
  id: string;
  procedureName: string;
  status: string;
}

interface TickerItem {
  id: number;
  at: string;
  label: string;
}

const MAX_TICKER = 8;

function tile(label: string, value: string, tone?: 'critical' | 'warning') {
  return (
    <div
      key={label}
      style={{
        background: 'var(--sq-surface, #fff)',
        border: '1px solid var(--sq-border)',
        borderTop: tone ? `4px solid ${tone === 'critical' ? 'var(--sq-critical)' : 'var(--sq-warning, #b26a00)'}` : undefined,
        borderRadius: 12,
        padding: '18px 20px',
        minHeight: 110,
      }}
    >
      <div style={{ fontSize: 13, letterSpacing: 0.6, textTransform: 'uppercase', color: 'var(--sq-fg-muted)' }}>{label}</div>
      <div style={{ fontSize: 40, fontWeight: 700, lineHeight: 1.2 }}>{value}</div>
    </div>
  );
}

/**
 * Operations wallboard for a TV: the four numbers a hospital watches, plus the last events as they
 * land. Every panel refetches on a matching realtime frame, with a slow poll as the floor.
 */
export default function WallboardPage() {
  const { apiFetch, isReady } = useApi();
  const auth = useOptionalAuth();
  const { connected } = useRealtime();
  const permissions = auth?.user?.permissions ?? [];
  // Each panel is loaded only for seats that may read it, so a wallboard seat without ED or theatre
  // rights still gets the bed board instead of three 403s.
  const canRead = (permission: string) => permissions.length === 0 || permissions.includes(permission);
  const canReadEd = canRead('ops:read:ops');
  const canReadBeds = canRead('ipd:read:admission');
  const canReadTheatre = canRead('surgery:read:surgery');
  const [ed, setEd] = useState<EdDashboard | null>(null);
  const [beds, setBeds] = useState<BedRow[]>([]);
  const [theatre, setTheatre] = useState<Schedule[]>([]);
  const [ticker, setTicker] = useState<TickerItem[]>([]);
  const [clock, setClock] = useState(() => new Date());

  const load = useCallback(async () => {
    if (!isReady) return;
    const [edBoard, bedBoard, schedules] = await Promise.all([
      canReadEd ? apiFetch<EdDashboard>('/ops/ed/dashboard').catch(() => null) : Promise.resolve(null),
      canReadBeds ? apiFetch<BedRow[]>('/beds/board').catch(() => [] as BedRow[]) : Promise.resolve([] as BedRow[]),
      canReadTheatre ? apiFetch<Schedule[]>('/surgery/schedules').catch(() => [] as Schedule[]) : Promise.resolve([] as Schedule[]),
    ]);
    setEd(edBoard);
    setBeds(Array.isArray(bedBoard) ? bedBoard : []);
    setTheatre(Array.isArray(schedules) ? schedules : []);
  }, [apiFetch, isReady, canReadEd, canReadBeds, canReadTheatre]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15_000);
    return () => clearInterval(timer);
  }, [load]);

  useEffect(() => {
    const timer = setInterval(() => setClock(new Date()), 1_000);
    return () => clearInterval(timer);
  }, []);

  useRealtimeRefresh(['emergency', 'ops', 'admission', 'patient', 'surgery', 'anaesthesia', 'icu'], load);

  useEffect(() => {
    if (typeof window === 'undefined') return;
    const listener = (event: Event) => {
      const frame = (event as CustomEvent<RealtimeFrame>).detail;
      const payload = frame?.event as { eventType?: string; entityId?: string } | undefined;
      if (!payload?.eventType) return;
      setTicker((current) =>
        [
          {
            id: Date.now() + Math.random(),
            at: new Date().toLocaleTimeString(),
            label: `${payload.eventType}${payload.entityId ? ` · ${payload.entityId.slice(0, 8)}` : ''}`,
          },
          ...current,
        ].slice(0, MAX_TICKER),
      );
    };
    window.addEventListener(REALTIME_EVENT, listener);
    return () => window.removeEventListener(REALTIME_EVENT, listener);
  }, []);

  const occupied = beds.filter((bed) => bed.status && bed.status !== 'available').length;
  const inTheatre = theatre.filter((item) => /progress|in_theatre|ongoing/i.test(item.status)).length;

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Hospital wallboard')}
        description={`${connected ? 'Live' : 'Reconnecting — polling'} · ${clock.toLocaleTimeString()}`}
      />

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, minmax(0, 1fr))', gap: 16, marginTop: 16 }}>
        {tile('ED waiting', String(ed?.waiting ?? '—'), (ed?.waiting ?? 0) > 6 ? 'warning' : undefined)}
        {tile('ED in treatment', String(ed?.inTreatment ?? '—'))}
        {tile('Resus', String(ed?.resus ?? '—'), (ed?.resus ?? 0) > 0 ? 'critical' : undefined)}
        {tile('Beds occupied', `${occupied} / ${beds.length}`)}
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: '1.2fr 1fr', gap: 16, marginTop: 16 }}>
        <div style={{ background: 'var(--sq-surface, #fff)', border: '1px solid var(--sq-border)', borderRadius: 12, padding: 20 }}>
          <div style={{ fontSize: 13, letterSpacing: 0.6, textTransform: 'uppercase', color: 'var(--sq-fg-muted)' }}>
            Theatre · {inTheatre} in progress of {theatre.length}
          </div>
          <div style={{ marginTop: 12, display: 'flex', flexDirection: 'column', gap: 8 }}>
            {theatre.slice(0, 6).map((item) => (
              <div key={item.id} style={{ display: 'flex', justifyContent: 'space-between', fontSize: 15 }}>
                <span>{item.procedureName}</span>
                <span style={{ color: 'var(--sq-fg-muted)' }}>{item.status}</span>
              </div>
            ))}
            {theatre.length === 0 ? <div style={{ color: 'var(--sq-fg-muted)' }}>No cases scheduled</div> : null}
          </div>
        </div>

        <div style={{ background: 'var(--sq-surface, #fff)', border: '1px solid var(--sq-border)', borderRadius: 12, padding: 20 }}>
          <div style={{ fontSize: 13, letterSpacing: 0.6, textTransform: 'uppercase', color: 'var(--sq-fg-muted)' }}>
            Last events
          </div>
          <div style={{ marginTop: 12, display: 'flex', flexDirection: 'column', gap: 6, fontSize: 14 }}>
            {ticker.length === 0 ? (
              <div style={{ color: 'var(--sq-fg-muted)' }}>Waiting for the first write…</div>
            ) : (
              ticker.map((item) => (
                <div key={item.id} style={{ display: 'flex', gap: 8 }}>
                  <span style={{ color: 'var(--sq-fg-muted)', fontVariantNumeric: 'tabular-nums' }}>{item.at}</span>
                  <span>{item.label}</span>
                </div>
              ))
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
