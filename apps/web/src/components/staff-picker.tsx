'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Input, Stack, StatusIndicator, useI18n } from '@squamed/ui';

export interface StaffOption {
  id: string;
  displayName: string;
  email?: string;
  roles?: string[];
}

interface DirectoryRow {
  id?: string | null;
  userId?: string | null;
  displayName: string;
  email: string;
  roles?: string[];
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface StaffPickerProps {
  apiFetch: ApiFetch;
  endpoint?: string;
  value: StaffOption[];
  onChange: (next: StaffOption[]) => void;
  multiple?: boolean;
  label?: string;
  placeholder?: string;
}

/** Searchable staff directory picker backed by the identity directory (or a domain endpoint). */
export function StaffPicker({
  apiFetch,
  endpoint = '/identity/directory',
  value,
  onChange,
  multiple = false,
  label,
  placeholder,
}: StaffPickerProps) {
  const { t } = useI18n();
  const [query, setQuery] = useState('');
  const [rows, setRows] = useState<StaffOption[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(
    async (q: string) => {
      setLoading(true);
      setError(null);
      try {
        const sep = endpoint.includes('?') ? '&' : '?';
        const data = await apiFetch<DirectoryRow[]>(`${endpoint}${sep}query=${encodeURIComponent(q)}`);
        setRows(
          (Array.isArray(data) ? data : [])
            .map((row) => ({
              id: String(row.id ?? row.userId ?? ''),
              displayName: row.displayName,
              email: row.email,
              roles: row.roles,
            }))
            .filter((row) => row.id),
        );
      } catch (e) {
        setError(e instanceof Error ? e.message : t('Could not load staff'));
        setRows([]);
      } finally {
        setLoading(false);
      }
    },
    [apiFetch, endpoint, t],
  );

  useEffect(() => {
    const timer = setTimeout(() => void load(query.trim()), 200);
    return () => clearTimeout(timer);
  }, [load, query]);

  function toggle(option: StaffOption) {
    const selected = value.some((item) => item.id === option.id);
    if (multiple) {
      onChange(selected ? value.filter((item) => item.id !== option.id) : [...value, option]);
    } else {
      onChange(selected ? [] : [option]);
    }
  }

  return (
    <Stack gap={8}>
      {value.length > 0 ? (
        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
          {value.map((selected) => (
            <Badge key={selected.id} variant="information" appearance="soft">
              {selected.displayName}
              <button
                type="button"
                aria-label={`${t('Remove')} ${selected.displayName}`}
                onClick={() => onChange(value.filter((item) => item.id !== selected.id))}
                style={{
                  marginLeft: 6,
                  border: 'none',
                  background: 'transparent',
                  color: 'inherit',
                  cursor: 'pointer',
                  padding: 0,
                }}
              >
                ×
              </button>
            </Badge>
          ))}
        </div>
      ) : null}
      <Input
        label={label ?? t('Search staff')}
        placeholder={placeholder ?? t('Search by name or email')}
        value={query}
        onChange={(e) => setQuery(e.target.value)}
      />
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {loading && rows.length === 0 ? (
        <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Loading...')}</span>
      ) : null}
      {!loading && rows.length === 0 && !error ? (
        <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('No staff found.')}</span>
      ) : null}
      {rows.length > 0 ? (
        <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, maxHeight: 180, overflowY: 'auto' }}>
          {rows.slice(0, 40).map((row) => {
            const selected = value.some((item) => item.id === row.id);
            return (
              <button
                key={row.id}
                type="button"
                aria-pressed={selected}
                onClick={() => toggle(row)}
                style={{
                  display: 'flex',
                  width: '100%',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  gap: 8,
                  padding: '8px 12px',
                  textAlign: 'left',
                  border: 'none',
                  borderBottom: '1px solid var(--sq-border)',
                  background: selected ? 'color-mix(in srgb, var(--sq-primary) 10%, transparent)' : 'transparent',
                  color: 'var(--sq-fg)',
                  fontSize: 13,
                  cursor: 'pointer',
                  fontFamily: 'inherit',
                }}
              >
                <span>
                  {row.displayName}
                  {row.email ? <span style={{ color: 'var(--sq-fg-muted)' }}> · {row.email}</span> : null}
                </span>
                {row.roles && row.roles.length > 0 ? (
                  <span style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{row.roles[0]}</span>
                ) : null}
              </button>
            );
          })}
        </div>
      ) : null}
    </Stack>
  );
}
