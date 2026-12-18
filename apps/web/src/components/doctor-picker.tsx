'use client';

import { useEffect, useState } from 'react';
import { Input, Stack, useI18n } from '@squamed/ui';

interface DoctorOption {
  id: string;
  name: string;
  email: string;
  roles: string[];
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface DoctorPickerProps {
  apiFetch: ApiFetch;
  value: string;
  onChange: (doctorId: string) => void;
  label?: string;
}

/** Searchable doctor picker backed by GET /schedules/doctors. */
export function DoctorPicker({ apiFetch, value, onChange, label }: DoctorPickerProps) {
  const { t } = useI18n();
  const [query, setQuery] = useState('');
  const [doctors, setDoctors] = useState<DoctorOption[]>([]);
  const [selectedName, setSelectedName] = useState('');
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;
    void apiFetch<DoctorOption[]>('/schedules/doctors')
      .then((rows) => {
        if (cancelled) return;
        const list = Array.isArray(rows) ? rows : [];
        setDoctors(list);
        if (value) {
          const match = list.find((row) => row.id === value);
          if (match) setSelectedName(match.name);
        }
      })
      .catch((e) => {
        if (!cancelled) {
          setDoctors([]);
          setError(e instanceof Error ? e.message : t('Could not load doctors'));
        }
      });
    return () => {
      cancelled = true;
    };
    // Only resolve the initial list once; value changes are handled by the user selecting an option.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [apiFetch]);

  useEffect(() => {
    if (!value) setSelectedName('');
  }, [value]);

  const needle = query.trim().toLowerCase();
  const filtered = needle
    ? doctors.filter((row) => row.name.toLowerCase().includes(needle) || row.email.toLowerCase().includes(needle))
    : doctors;

  return (
    <Stack gap={8}>
      {value ? (
        <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
          {t('Selected doctor')}: <strong style={{ color: 'var(--sq-fg)' }}>{selectedName || value.slice(0, 8)}</strong>
        </span>
      ) : null}
      <Input
        label={label ?? t('Search doctor')}
        placeholder={t('Search by name')}
        value={query}
        onChange={(e) => setQuery(e.target.value)}
      />
      {error ? <span style={{ fontSize: 12, color: 'var(--sq-critical)' }}>{error}</span> : null}
      <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, maxHeight: 160, overflowY: 'auto' }}>
        {filtered.length === 0 ? (
          <div style={{ padding: '8px 12px', fontSize: 13, color: 'var(--sq-fg-muted)' }}>{t('No doctors found.')}</div>
        ) : (
          filtered.slice(0, 40).map((doctor) => {
            const active = doctor.id === value;
            return (
              <button
                key={doctor.id}
                type="button"
                aria-pressed={active}
                onClick={() => {
                  setSelectedName(doctor.name);
                  onChange(doctor.id);
                  setQuery('');
                }}
                style={{
                  display: 'block',
                  width: '100%',
                  padding: '8px 12px',
                  textAlign: 'left',
                  border: 'none',
                  borderBottom: '1px solid var(--sq-border)',
                  background: active ? 'color-mix(in srgb, var(--sq-primary) 10%, transparent)' : 'transparent',
                  color: 'var(--sq-fg)',
                  fontSize: 13,
                  cursor: 'pointer',
                  fontFamily: 'inherit',
                }}
              >
                {doctor.name}
                <span style={{ color: 'var(--sq-fg-muted)' }}> · {doctor.email}</span>
              </button>
            );
          })
        )}
      </div>
    </Stack>
  );
}
