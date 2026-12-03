'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, ContentPanel, PageHeader, StatusIndicator } from '@squamed/ui';
import { useApi } from '@/lib/use-api';

interface Notification {
  id: string;
  type: string;
  title: string;
  body?: string | null;
  readAt?: string | null;
  createdAt?: string | null;
}

export default function PortalNotifications() {
  const { apiFetch, isReady } = useApi();
  const [rows, setRows] = useState<Notification[]>([]);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      setRows((await apiFetch<Notification[]>('/portal/notifications')) ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not load notifications');
    }
  }, [apiFetch]);

  useEffect(() => {
    if (isReady) void load();
  }, [isReady, load]);

  async function markRead(id: string) {
    try {
      await apiFetch(`/portal/notifications/${id}/read`, { method: 'POST', body: '{}' });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not mark it read');
    }
  }

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader title="Notifications" description="Appointment reminders, results and messages." />
      {error && <StatusIndicator tone="critical" label={error} />}
      <ContentPanel bordered>
        {rows.length === 0 && <p style={{ margin: 0, color: 'var(--sq-fg-muted)' }}>Nothing to read.</p>}
        <div style={{ display: 'grid', gap: 12 }}>
          {rows.map((n) => (
            <div
              key={n.id}
              style={{
                borderTop: '1px solid var(--sq-border)',
                paddingTop: 12,
                display: 'flex',
                gap: 12,
                alignItems: 'flex-start',
                opacity: n.readAt ? 0.65 : 1,
              }}
            >
              <div style={{ flex: 1 }}>
                <div style={{ fontWeight: n.readAt ? 400 : 600 }}>{n.title}</div>
                {n.body && <p style={{ margin: '4px 0 0', fontSize: 14 }}>{n.body}</p>}
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginTop: 4 }}>
                  {n.type}
                  {n.createdAt ? ` · ${new Date(n.createdAt).toLocaleString()}` : ''}
                </div>
              </div>
              {!n.readAt && <Button onClick={() => void markRead(n.id)}>Mark read</Button>}
            </div>
          ))}
        </div>
      </ContentPanel>
    </div>
  );
}
