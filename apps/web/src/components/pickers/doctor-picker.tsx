'use client';

import { useState } from 'react';
import { SearchablePicker } from './searchable-picker';
import { useRemoteOptions } from './use-remote-options';
import type { BasePickerProps, PickerOption } from './types';

interface PickerRow {
  id?: string | null;
  label?: string | null;
  name?: string | null;
  email?: string | null;
  subtitle?: string | null;
}

/** Searchable doctor picker backed by the tenant-scoped worklist picker source. */
export function DoctorPicker({
  apiFetch,
  value,
  onChange,
  label = 'Doctor',
  placeholder = 'Search doctor by name or email',
  disabled,
  allowClear = true,
}: BasePickerProps) {
  const [query, setQuery] = useState('');
  const path = `/worklists/pickers/doctors?query=${encodeURIComponent(query.trim())}`;
  const { options, loading, error } = useRemoteOptions<PickerRow>(
    apiFetch,
    path,
    (row): PickerOption | null => {
      const id = row.id ? String(row.id) : '';
      if (!id) return null;
      const labelText = row.label ?? row.name ?? row.email ?? 'Doctor';
      return { id, label: labelText, subtitle: row.subtitle ?? row.email ?? null };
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
      emptyText="No doctors found."
      disabled={disabled}
      allowClear={allowClear}
    />
  );
}
