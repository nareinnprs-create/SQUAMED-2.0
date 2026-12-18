'use client';

import { useState } from 'react';
import { Button, Input, Stack, StatusIndicator, useI18n } from '@squamed/ui';

export interface PatientOption {
  id: string;
  label: string;
  mrn?: string | null;
}

interface PatientSummary {
  id: string | null;
  mrn: string | null;
  firstName: string | null;
  lastName: string | null;
  preferredName?: string | null;
  displayName?: string | null;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

function patientName(p: PatientSummary): string {
  if (p.displayName) return p.displayName;
  if (p.preferredName) return p.preferredName;
  const full = [p.firstName, p.lastName].filter(Boolean).join(' ');
  return full || p.mrn || 'Unnamed patient';
}

interface PatientPickerProps {
  apiFetch: ApiFetch;
  value: PatientOption | null;
  onSelect: (patient: PatientOption) => void;
  label?: string;
  placeholder?: string;
  onClear?: () => void;
}

/** Searchable hospital-wide patient picker (not limited to rows already on screen). */
export function PatientPicker({ apiFetch, value, onSelect, label, placeholder, onClear }: PatientPickerProps) {
  const { t } = useI18n();
  const [query, setQuery] = useState('');
  const [results, setResults] = useState<PatientSummary[]>([]);
  const [searched, setSearched] = useState(false);
  const [searching, setSearching] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function search() {
    const q = query.trim();
    if (!q) return;
    setSearching(true);
    setError(null);
    try {
      const data = await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(q)}&size=8`);
      setResults(Array.isArray(data) ? data : []);
      setSearched(true);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Patient search failed'));
      setResults([]);
      setSearched(true);
    } finally {
      setSearching(false);
    }
  }

  return (
    <Stack gap={8}>
      {value ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <StatusIndicator tone="success" label={`${t('Selected')}: ${value.label}${value.mrn ? ` · ${value.mrn}` : ''}`} />
          {onClear ? (
            <Button size="sm" variant="ghost" onClick={onClear}>
              {t('Change')}
            </Button>
          ) : null}
        </div>
      ) : null}
      <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
        <Input
          label={label ?? t('Patient search')}
          placeholder={placeholder ?? t('Search by name or MRN')}
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === 'Enter') {
              e.preventDefault();
              void search();
            }
          }}
        />
        <Button type="button" variant="outline" size="sm" loading={searching} onClick={() => void search()}>
          {t('Search')}
        </Button>
      </div>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {searched && results.length === 0 ? (
        <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{t('No patients found.')}</span>
      ) : null}
      {results.length > 0 ? (
        <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, maxHeight: 180, overflowY: 'auto' }}>
          {results.map((p) => {
            const id = p.id;
            if (!id) return null;
            return (
              <button
                key={id}
                type="button"
                onClick={() => {
                  onSelect({ id, label: patientName(p), mrn: p.mrn });
                  setResults([]);
                  setQuery('');
                  setSearched(false);
                }}
                style={{
                  display: 'block',
                  width: '100%',
                  padding: '8px 12px',
                  textAlign: 'left',
                  border: 'none',
                  borderBottom: '1px solid var(--sq-border)',
                  background: 'transparent',
                  color: 'var(--sq-fg)',
                  fontSize: 13,
                  cursor: 'pointer',
                  fontFamily: 'inherit',
                }}
              >
                {patientName(p)}
                {p.mrn ? <span style={{ color: 'var(--sq-fg-muted)' }}> · {p.mrn}</span> : null}
              </button>
            );
          })}
        </div>
      ) : null}
    </Stack>
  );
}
