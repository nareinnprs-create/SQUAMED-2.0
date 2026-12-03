'use client';

import { useEffect, useState } from 'react';
import { ContentPanel, PageHeader, StatusIndicator } from '@squamed/ui';
import { useApi } from '@/lib/use-api';

interface Me {
  accountId?: string | null;
  patientId: string;
  hospitalId: string;
  mrn: string;
  name: string;
  abhaNumber?: string | null;
  abhaAddress?: string | null;
}

export default function PortalProfile() {
  const { apiFetch, isReady } = useApi();
  const [me, setMe] = useState<Me | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isReady) return;
    void (async () => {
      try {
        setMe(await apiFetch<Me>('/portal/me'));
        setError(null);
      } catch (e) {
        setError(e instanceof Error ? e.message : 'Could not load your profile');
      }
    })();
  }, [apiFetch, isReady]);

  const rows: Array<[string, string]> = me
    ? [
        ['Name', me.name],
        ['Medical record number', me.mrn],
        ['ABHA number', me.abhaNumber ?? '—'],
        ['ABHA address', me.abhaAddress ?? '—'],
        ['Linked account', me.accountId ? 'Yes' : 'No'],
      ]
    : [];

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader title="Profile" description="The identity your portal account is linked to." />
      {error && <StatusIndicator tone="critical" label={error} />}
      <ContentPanel bordered>
        {!me && !error && <p style={{ margin: 0, color: 'var(--sq-fg-muted)' }}>Loading…</p>}
        <dl style={{ margin: 0, display: 'grid', gridTemplateColumns: 'max-content 1fr', gap: '10px 24px' }}>
          {rows.map(([label, value]) => (
            <div key={label} style={{ display: 'contents' }}>
              <dt style={{ color: 'var(--sq-fg-muted)', fontSize: 13 }}>{label}</dt>
              <dd style={{ margin: 0 }}>{value}</dd>
            </div>
          ))}
        </dl>
      </ContentPanel>
    </div>
  );
}
