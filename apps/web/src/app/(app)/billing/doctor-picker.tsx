'use client';

import { useEffect, useState } from 'react';
import { Input, Stack, StatusIndicator, t } from '@squamed/ui';

interface DoctorRow {
  id: string;
  displayName: string;
  email?: string;
  roles?: string[];
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

/** Searchable billing-scoped doctor picker backed by GET /billing/doctors. */
export function BillingDoctorPicker({
  apiFetch,
  value,
  onChange,
  label,
}: {
  apiFetch: ApiFetch;
  value: string;
  onChange: (doctorId: string) => void;
  label?: string;
}) {
  const [query, setQuery] = useState('');
  const [rows, setRows] = useState<DoctorRow[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    let cancelled = false;
    const timer = setTimeout(() => {
      setLoading(true);
      setError(null);
      void apiFetch<DoctorRow[]>(`/billing/doctors?query=${encodeURIComponent(query.trim())}`)
        .then((data) => {
          if (cancelled) return;
          setRows(
            (Array.isArray(data) ? data : [])
              .map((row) => ({
                id: String(row.id ?? ''),
                displayName: String(row.displayName ?? row.email ?? 'Doctor'),
                email: row.email,
                roles: row.roles,
              }))
              .filter((row) => row.id),
          );
        })
        .catch((e) => {
          if (!cancelled) {
            setRows([]);
            setError(e instanceof Error ? e.message : t('Could not load doctors'));
          }
        })
        .finally(() => {
          if (!cancelled) setLoading(false);
        });
    }, 200);
    return () => {
      cancelled = true;
      clearTimeout(timer);
    };
  }, [apiFetch, query]);

  const selected = rows.find((row) => row.id === value);

  return (
    <Stack gap={6}>
      {value ? (
        <StatusIndicator tone="success" label={`${t('Selected doctor')}: ${selected?.displayName ?? value.slice(0, 8)}`} />
      ) : null}
      <Input
        label={label ?? t('Search doctor')}
        placeholder={t('Search doctor by name or email')}
        value={query}
        onChange={(e) => setQuery(e.target.value)}
      />
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {loading && rows.length === 0 ? <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Loading...')}</span> : null}
      {rows.length > 0 ? (
        <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, maxHeight: 160, overflowY: 'auto' }}>
          {rows.slice(0, 40).map((row) => (
            <button
              key={row.id}
              type="button"
              aria-pressed={row.id === value}
              onClick={() => {
                onChange(row.id);
                setQuery('');
              }}
              style={{
                display: 'block',
                width: '100%',
                padding: '8px 12px',
                textAlign: 'left',
                border: 'none',
                borderBottom: '1px solid var(--sq-border)',
                background: row.id === value ? 'color-mix(in srgb, var(--sq-primary) 10%, transparent)' : 'transparent',
                color: 'var(--sq-fg)',
                fontSize: 13,
                cursor: 'pointer',
                fontFamily: 'inherit',
              }}
            >
              {row.displayName}
              {row.email ? <span style={{ color: 'var(--sq-fg-muted)' }}> — {row.email}</span> : null}
            </button>
          ))}
        </div>
      ) : null}
    </Stack>
  );
}
