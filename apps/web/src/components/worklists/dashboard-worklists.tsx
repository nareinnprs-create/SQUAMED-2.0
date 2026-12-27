'use client';

import { useCallback, useEffect, useState } from 'react';
import { useOptionalAuth } from '@squamed/auth';
import { Badge, Button, ContentPanel, Stack, StatusIndicator } from '@squamed/ui';
import type { ApiFetch } from '@/components/pickers/types';
import { useOnlineStatus, readSummaryCache, writeSummaryCache } from '@/lib/worklists-offline';
import { visibleQuickActions, type WorklistSummary } from '@/lib/worklists';

/**
 * Role-aware dashboard strip: quick actions the seat can actually open plus live worklist counts.
 * A failed summary call (e.g. a role without worklist:read) degrades to quick actions only and
 * never blocks the existing analytics dashboard.
 */
export function DashboardWorklists({ apiFetch }: { apiFetch: ApiFetch }) {
  const auth = useOptionalAuth();
  const permissions = auth?.user?.permissions ?? [];
  const roles = auth?.user?.roles ?? [];
  const online = useOnlineStatus();
  const actions = visibleQuickActions(permissions, roles);
  const [summary, setSummary] = useState<WorklistSummary | null>(null);
  const [cachedAt, setCachedAt] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const data = await apiFetch<WorklistSummary>('/worklists/summary');
      if (data && Array.isArray(data.worklists)) {
        setSummary(data);
        setCachedAt(null);
        writeSummaryCache(data);
        setError(null);
      }
    } catch (e) {
      const cached = readSummaryCache();
      if (cached) {
        setSummary(cached.summary);
        setCachedAt(cached.cachedAt);
        setError(null);
      } else {
        setSummary(null);
        setError(e instanceof Error ? e.message : 'Worklist counts unavailable');
      }
    } finally {
      setLoading(false);
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  return (
    <ContentPanel>
      <Stack gap={12}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 8, flexWrap: 'wrap' }}>
          <div>
            <strong style={{ fontSize: 14 }}>My worklists</strong>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
              Role-aware queues and counters for{' '}
              {roles.length
                ? roles
                    .map((role) => role.replace(/_/g, ' ').toLowerCase().replace(/\b\w/g, (c) => c.toUpperCase()))
                    .join(', ')
                : 'your seat'}
              .
            </div>
          </div>
          <Button size="sm" variant="outline" loading={loading} onClick={() => void load()}>
            Refresh counts
          </Button>
        </div>

        {!online || cachedAt ? (
          <StatusIndicator
            tone="warning"
            label={
              !online
                ? 'Offline: showing cached worklist counts.'
                : `Showing cached counts from ${new Date(cachedAt ?? '').toLocaleTimeString('en-IN')}.`
            }
          />
        ) : null}

        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          {actions.map((action) => (
            <a
              key={action.id}
              href={action.href}
              style={{
                display: 'inline-flex',
                alignItems: 'center',
                minHeight: 36,
                padding: '0 12px',
                borderRadius: 8,
                border: '1px solid var(--sq-border)',
                backgroundColor: 'var(--sq-surface)',
                fontSize: 13,
                fontWeight: 500,
              }}
            >
              {action.label}
            </a>
          ))}
        </div>

        {summary && summary.worklists.length > 0 ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 10 }}>
            {summary.worklists.map((item) => (
              <a
                key={item.kind}
                href={item.href}
                style={{
                  display: 'flex',
                  flexDirection: 'column',
                  gap: 4,
                  padding: '10px 12px',
                  borderRadius: 8,
                  border: '1px solid var(--sq-border)',
                  backgroundColor: 'var(--sq-surface)',
                }}
              >
                <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{item.label}</span>
                <span style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                  <strong style={{ fontSize: 22, lineHeight: 1.1 }}>{item.count}</strong>
                  {item.count > 0 ? <Badge variant="warning">pending</Badge> : <Badge variant="success">clear</Badge>}
                </span>
              </a>
            ))}
          </div>
        ) : null}

        {error ? (
          <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
            Worklist counts are not available for this seat yet.
          </span>
        ) : null}
      </Stack>
    </ContentPanel>
  );
}
