'use client';

import { useI18n } from '@squamed/ui';
import { useRealtime } from '@/providers/RealtimeProvider';

/**
 * The demo has to look alive: a seat that lost its socket is polling every 5-15 s and must say so,
 * instead of quietly showing a stale board while the presenter talks over it.
 */
export function LiveBadge() {
  const { t } = useI18n();
  const { connected } = useRealtime();
  return (
    <span
      title={
        connected
          ? t('Realtime connected — other seats’ actions appear here instantly')
          : t('Realtime reconnecting — this screen falls back to polling')
      }
      style={{
        display: 'inline-flex',
        alignItems: 'center',
        gap: 6,
        padding: '4px 8px',
        borderRadius: 999,
        fontSize: 11,
        fontWeight: 600,
        letterSpacing: 0.4,
        background: connected ? 'var(--sq-success-soft)' : 'var(--sq-critical-soft)',
        color: connected ? 'var(--sq-success-on-soft)' : 'var(--sq-critical-on-soft)',
      }}
    >
      <span
        aria-hidden="true"
        style={{
          width: 7,
          height: 7,
          borderRadius: '50%',
          background: connected ? 'var(--sq-success)' : 'var(--sq-critical)',
        }}
      />
      {connected ? t('LIVE') : t('RECONNECTING')}
    </span>
  );
}
