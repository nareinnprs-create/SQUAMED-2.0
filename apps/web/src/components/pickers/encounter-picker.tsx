'use client';

import { useState } from 'react';
import { SearchablePicker } from './searchable-picker';
import { useRemoteOptions } from './use-remote-options';
import type { BasePickerProps, PickerOption } from './types';

interface PickerRow {
  id?: string | null;
  label?: string | null;
  subtitle?: string | null;
}

export interface EncounterPickerProps extends BasePickerProps {
  patientId?: string | null;
}

/** Searchable encounter picker, optionally narrowed to one patient. */
export function EncounterPicker({
  apiFetch,
  value,
  onChange,
  label = 'Encounter',
  placeholder = 'Search encounter by patient, MRN or type',
  disabled,
  allowClear = true,
  patientId,
}: EncounterPickerProps) {
  const [query, setQuery] = useState('');
  const params = new URLSearchParams({ query: query.trim() });
  if (patientId) params.set('patientId', patientId);
  const path = `/worklists/pickers/encounters?${params.toString()}`;
  const { options, loading, error } = useRemoteOptions<PickerRow>(
    apiFetch,
    path,
    (row): PickerOption | null => {
      const id = row.id ? String(row.id) : '';
      if (!id) return null;
      return { id, label: row.label ?? 'Encounter', subtitle: row.subtitle ?? null };
    },
    200,
  );

  return (
    <SearchablePicker
      label={label}
      placeholder={placeholder}
      query={query}
      onQueryChange={setQuery}
      options={options}
      value={value}
      onChange={onChange}
      loading={loading}
      error={error}
      emptyText="No encounters found."
      disabled={disabled}
      allowClear={allowClear}
    />
  );
}
