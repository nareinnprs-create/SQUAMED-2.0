'use client';

import type { WorklistItem } from '@/lib/worklists';

const QUEUE_STYLE =
  '@media (max-width: 640px){.sq-queue-grid{grid-template-columns:repeat(2,minmax(0,1fr)) !important;}}' +
  '.sq-queue-card{min-width:0;}';

/** Compact waiting-room/counter token strip built from worklist rows that carry a token. */
export function QueueDisplay({ items, title = 'Queue now' }: { items: readonly WorklistItem[]; title?: string }) {
  const withTokens = items.filter((item) => Boolean(item.token) || ['waiting', 'called', 'in-progress'].includes(item.status ?? ''));
  const current = withTokens.filter((item) => item.status === 'called' || item.status === 'in-progress').slice(0, 4);
  const waiting = withTokens.filter((item) => item.status !== 'called' && item.status !== 'in-progress').slice(0, 8);
  if (withTokens.length === 0) return null;

  const card = (item: WorklistItem, tone: 'current' | 'waiting') => (
    <div
      key={`${tone}-${item.id}`}
      className="sq-queue-card"
      style={{
        padding: '10px 12px',
        borderRadius: 8,
        border: '1px solid var(--sq-border)',
        backgroundColor:
          tone === 'current'
            ? 'color-mix(in srgb, var(--sq-primary) 14%, var(--sq-surface))'
            : 'var(--sq-surface)',
        display: 'flex',
        flexDirection: 'column',
        gap: 2,
      }}
    >
      <span style={{ fontSize: 22, fontWeight: 700, lineHeight: 1.1 }}>
        {item.token || item.reference || item.id.slice(0, 6)}
      </span>
      <span style={{ fontSize: 12, fontWeight: 600, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
        {item.patientName ?? item.title}
      </span>
      <span style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>
        {tone === 'current' ? 'Now serving' : item.status ?? 'waiting'}
        {item.location ? ` | ${item.location}` : ''}
      </span>
    </div>
  );

  return (
    <section aria-label={title}>
      <style>{QUEUE_STYLE}</style>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 8, marginBottom: 8 }}>
        <strong style={{ fontSize: 13 }}>{title}</strong>
        <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
          {current.length} in service | {waiting.length} waiting
        </span>
      </div>
      <div
        className="sq-queue-grid"
        style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(120px, 1fr))', gap: 8 }}
      >
        {current.map((item) => card(item, 'current'))}
        {waiting.map((item) => card(item, 'waiting'))}
      </div>
    </section>
  );
}
