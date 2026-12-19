'use client';

import { useEffect, useState } from 'react';
import { SearchablePicker } from './searchable-picker';
import { useRemoteOptions } from './use-remote-options';
import type { BasePickerProps, PickerOption } from './types';

interface PatientRow {
  id?: string | null;
  mrn?: string | null;
  firstName?: string | null;
  lastName?: string | null;
  preferredName?: string | null;
  displayName?: string | null;
  phone?: string | null;
}

function toOption(row: PatientRow): PickerOption | null {
  const id = row.id ? String(row.id) : '';
  if (!id) return null;
  const name =
    row.displayName ||
    row.preferredName ||
    [row.firstName, row.lastName].filter(Boolean).join(' ') ||
    row.mrn ||
    'Unnamed patient';
  return { id, label: name, subtitle: [row.mrn ? `MRN ${row.mrn}` : null, row.phone].filter(Boolean).join(' | ') || null };
}

/**
 * Quick patient search for high-volume counters. Typing debounces; Enter (including a barcode
 * scanner's Enter) performs an immediate lookup and selects the patient when exactly one matches.
 */
export function PatientSearchPicker({
  apiFetch,
  value,
  onChange,
  label = 'Patient search',
  placeholder = 'Name, MRN, phone or scan barcode',
  disabled,
  allowClear = true,
}: BasePickerProps) {
  const [query, setQuery] = useState('');
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const term = query.trim();
  const path = term.length >= 2 ? `/patients?query=${encodeURIComponent(term)}&size=8` : null;
  const { options, loading, error } = useRemoteOptions<PatientRow>(apiFetch, path, toOption, 200);

  useEffect(() => {
    setSubmitError(null);
  }, [query]);

  async function submitImmediate() {
    const current = query.trim();
    if (!current || submitting) return;
    if (options.length === 1) {
      onChange(options[0]);
      setQuery('');
      return;
    }
    setSubmitting(true);
    setSubmitError(null);
    try {
      const data = await apiFetch<PatientRow[]>(`/patients?query=${encodeURIComponent(current)}&size=8`);
      const mapped = (Array.isArray(data) ? data : [])
        .map((row) => toOption(row))
        .filter((row): row is PickerOption => row !== null);
      if (mapped.length === 1) {
        onChange(mapped[0]);
        setQuery('');
      } else if (mapped.length === 0) {
        setSubmitError('No patients found for that search.');
      }
    } catch (e) {
      setSubmitError(e instanceof Error ? e.message : 'Patient search failed');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <SearchablePicker
      label={label}
      placeholder={placeholder}
      query={query}
      onQueryChange={setQuery}
      options={options}
      value={value}
      onChange={onChange}
      loading={loading || submitting}
      error={submitError ?? error}
      emptyText={term.length < 2 ? 'Type at least 2 characters or scan a barcode.' : 'No patients found.'}
      disabled={disabled}
      allowClear={allowClear}
      onSubmit={() => void submitImmediate()}
    />
  );
}
