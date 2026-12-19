'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, Input, StatusIndicator } from '@squamed/ui';

export interface PickerOption {
  id: string;
  label: string;
  detail?: string | null;
}

/**
 * Searchable select backed by a tenant-scoped picker endpoint. Replaces raw UUID inputs on the AI
 * screens so a clinician picks a patient/encounter/admission/claim by name instead of copying ids.
 */
export function SearchPicker({
  apiFetch,
  label,
  endpoint,
  value,
  onChange,
  placeholder = 'Search…',
  disabled = false,
  searchable = true,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  label: string;
  endpoint: string;
  value: PickerOption | null;
  onChange: (next: PickerOption | null) => void;
  placeholder?: string;
  disabled?: boolean;
  searchable?: boolean;
}) {
  const [query, setQuery] = useState('');
  const [options, setOptions] = useState<PickerOption[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(
    async (term: string) => {
      setLoading(true);
      setError(null);
      try {
        const path = searchable && term.trim() ? `${endpoint}?query=${encodeURIComponent(term.trim())}` : endpoint;
        const rows = await apiFetch<PickerOption[]>(path);
        setOptions(Array.isArray(rows) ? rows : []);
      } catch (e) {
        setOptions([]);
        setError(e instanceof Error ? e.message : 'Could not load options');
      } finally {
        setLoading(false);
      }
    },
    [apiFetch, endpoint, searchable],
  );

  useEffect(() => {
    if (!disabled) void load('');
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [endpoint, disabled]);

  return (
    <div style={{ display: 'grid', gap: 6 }}>
      {searchable ? (
        <div style={{ display: 'flex', gap: 6, alignItems: 'flex-end' }}>
          <div style={{ flex: 1 }}>
            <Input
              label={label}
              value={query}
              disabled={disabled}
              placeholder={placeholder}
              onChange={(e) => setQuery(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === 'Enter') {
                  e.preventDefault();
                  void load(query);
                }
              }}
            />
          </div>
          <Button size="sm" variant="outline" loading={loading} disabled={disabled} onClick={() => void load(query)}>
            Search
          </Button>
        </div>
      ) : (
        <Button size="sm" variant="outline" loading={loading} disabled={disabled} onClick={() => void load('')}>
          Load {label}
        </Button>
      )}
      {value ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <Badge variant="information" size="sm">
            {value.label}
          </Badge>
          {value.detail ? <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{value.detail}</span> : null}
          <Button size="sm" variant="ghost" disabled={disabled} onClick={() => onChange(null)}>
            Clear
          </Button>
        </div>
      ) : null}
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {!value && options.length > 0 ? (
        <div style={{ display: 'grid', gap: 4, maxHeight: 180, overflowY: 'auto', border: '1px solid var(--sq-border)', borderRadius: 6, padding: 6 }}>
          {options.slice(0, 12).map((option) => (
            <button
              key={option.id}
              type="button"
              disabled={disabled}
              onClick={() => {
                onChange(option);
                setOptions([]);
              }}
              style={{
                textAlign: 'left',
                padding: '6px 8px',
                borderRadius: 6,
                border: '1px solid transparent',
                background: 'transparent',
                cursor: 'pointer',
                fontFamily: 'inherit',
              }}
            >
              <div style={{ fontSize: 13, fontWeight: 600 }}>{option.label}</div>
              {option.detail ? <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{option.detail}</div> : null}
            </button>
          ))}
        </div>
      ) : null}
    </div>
  );
}
