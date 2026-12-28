'use client';

import { useCallback, useEffect, useMemo, useState } from 'react';
import { useOptionalAuth } from '@squamed/auth';
import {
  Badge,
  Button,
  ContentPanel,
  EmptyState,
  ErrorState,
  PageHeader,
  Skeleton,
  Stack,
} from '@squamed/ui';
import type { ApiFetch } from '@/components/pickers/types';
import { departmentHomeForRoles } from '@/lib/department-home';
import { visibleNavItems } from '@/lib/nav-entitlements';
import { navItems } from '@/lib/nav-items';
import type { WorklistSummary } from '@/lib/worklists';

const linkCardStyle = {
  display: 'flex',
  flexDirection: 'column',
  gap: 4,
  padding: '10px 12px',
  borderRadius: 8,
  border: '1px solid var(--sq-border)',
  backgroundColor: 'var(--sq-surface)',
  color: 'var(--sq-fg)',
  textDecoration: 'none',
} as const;

export function HomeWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const auth = useOptionalAuth();
  const permissions = auth?.user?.permissions ?? [];
  const roles = auth?.user?.roles ?? [];
  const config = useMemo(() => departmentHomeForRoles(roles), [roles]);
  const visibleIds = useMemo(
    () => new Set(visibleNavItems(navItems, null, permissions, roles).map((item) => item.id)),
    [permissions, roles],
  );
  const actions = config.actions.filter((action) => visibleIds.has(action.moduleId));

  const [summary, setSummary] = useState<WorklistSummary | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await apiFetch<WorklistSummary>('/worklists/summary', { method: 'GET' });
      setSummary(data && Array.isArray(data.worklists) ? data : { generatedAt: '', worklists: [] });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load today’s queues');
    } finally {
      setLoading(false);
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  const priorityKinds = useMemo(() => new Set(config.worklistKinds), [config]);
  const worklists = (summary?.worklists ?? []).filter(
    (item) => priorityKinds.size === 0 || priorityKinds.has(item.kind),
  );

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={config.title}
        description={config.greeting}
        actions={
          <Button size="sm" variant="outline" loading={loading} onClick={() => void load()}>
            Refresh
          </Button>
        }
      />

      <Stack gap={16}>
        <ContentPanel>
          <Stack gap={12}>
            <strong style={{ fontSize: 14 }}>Priority actions</strong>
            {actions.length === 0 ? (
              <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
                No priority actions are available for your role yet.
              </span>
            ) : (
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 10 }}>
                {actions.map((action) => (
                  <a key={`${action.moduleId}-${action.href}`} href={action.href} style={linkCardStyle}>
                    <span style={{ fontSize: 13, fontWeight: 600 }}>{action.label}</span>
                  </a>
                ))}
              </div>
            )}
          </Stack>
        </ContentPanel>

        {config.doctorOpdCard ? (
          <ContentPanel>
            <Stack gap={8}>
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 8, flexWrap: 'wrap' }}>
                <div>
                  <strong style={{ fontSize: 14 }}>Doctor OPD</strong>
                  <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                    Today&apos;s outpatient consultations and follow-ups.
                  </div>
                </div>
                <a href="/consult" style={{ ...linkCardStyle, padding: '8px 12px' }}>
                  <span style={{ fontSize: 13, fontWeight: 600 }}>Open Doctor OPD</span>
                </a>
              </div>
            </Stack>
          </ContentPanel>
        ) : null}

        <ContentPanel>
          <Stack gap={12}>
            <strong style={{ fontSize: 14 }}>Today&apos;s queues</strong>
            {loading && !summary ? (
              <div
                aria-label="Loading queues"
                style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 10 }}
              >
                {[0, 1, 2, 3].map((key) => (
                  <div
                    key={key}
                    style={{
                      display: 'flex',
                      flexDirection: 'column',
                      gap: 8,
                      padding: '10px 12px',
                      borderRadius: 8,
                      border: '1px solid var(--sq-border)',
                    }}
                  >
                    <Skeleton height={12} width="60%" />
                    <Skeleton height={22} width="35%" />
                  </div>
                ))}
              </div>
            ) : error ? (
              <ErrorState
                title="Could not load today’s queues"
                description={error}
                onRetry={() => void load()}
                retrying={loading}
              />
            ) : worklists.length === 0 ? (
              <EmptyState
                title="No priority queues yet"
                description="Queue counts for your department will appear here when work is waiting."
                action={
                  <Button size="sm" variant="outline" onClick={() => void load()}>
                    Refresh
                  </Button>
                }
              />
            ) : (
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 10 }}>
                {worklists.map((item) => (
                  <a key={item.kind} href={item.href} style={linkCardStyle}>
                    <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{item.label}</span>
                    <span style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                      <strong style={{ fontSize: 22, lineHeight: 1.1 }}>{item.count}</strong>
                      {item.count > 0 ? <Badge variant="warning">pending</Badge> : <Badge variant="success">clear</Badge>}
                    </span>
                  </a>
                ))}
              </div>
            )}
          </Stack>
        </ContentPanel>
      </Stack>
    </div>
  );
}
