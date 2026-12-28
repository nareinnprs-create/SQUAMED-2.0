import { Skeleton } from '@squamed/ui';

/** Route-transition placeholder: header, summary cards and a table. */
export function PageSkeleton() {
  return (
    <div
      role="status"
      aria-busy="true"
      aria-label="Loading page"
      style={{ padding: 24, display: 'flex', flexDirection: 'column', gap: 16 }}
    >
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 16 }}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8, flex: 1 }}>
          <Skeleton width={220} height={24} radius={6} />
          <Skeleton width={320} height={12} radius={4} />
        </div>
        <Skeleton width={140} height={38} radius={8} />
      </div>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
        {[0, 1, 2].map((card) => (
          <div
            key={card}
            style={{
              border: '1px solid var(--sq-border)',
              borderRadius: 8,
              padding: 16,
              display: 'flex',
              flexDirection: 'column',
              gap: 10,
              backgroundColor: 'var(--sq-surface)',
            }}
          >
            <Skeleton width="45%" height={12} radius={4} />
            <Skeleton width="65%" height={22} radius={6} />
          </div>
        ))}
      </div>
      <div
        style={{
          border: '1px solid var(--sq-border)',
          borderRadius: 8,
          padding: 14,
          display: 'flex',
          flexDirection: 'column',
          gap: 12,
          backgroundColor: 'var(--sq-surface)',
        }}
      >
        <div style={{ display: 'flex', gap: 16 }}>
          {[0, 1, 2, 3, 4].map((cell) => (
            <Skeleton key={cell} width="20%" height={12} radius={4} />
          ))}
        </div>
        {[0, 1, 2, 3, 4, 5].map((row) => (
          <div key={row} style={{ display: 'flex', gap: 16 }}>
            {[0, 1, 2, 3, 4].map((cell) => (
              <Skeleton key={cell} width="20%" height={14} radius={4} />
            ))}
          </div>
        ))}
      </div>
      <span style={{ position: 'absolute', width: 1, height: 1, overflow: 'hidden', clip: 'rect(0 0 0 0)' }}>
        Loading…
      </span>
    </div>
  );
}
