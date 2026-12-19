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

/** Searchable department picker backed by the tenant-scoped worklist picker source. */
export function DepartmentPicker({
  apiFetch,
  value,
  onChange,
  label = 'Department',
  placeholder = 'Search department',
  disabled,
  allowClear = true,
}: BasePickerProps) {
  const [query, setQuery] = useState('');
  const path = `/worklists/pickers/departments?query=${encodeURIComponent(query.trim())}`;
  const { options, loading, error } = useRemoteOptions<PickerRow>(
    apiFetch,
    path,
    (row): PickerOption | null => {
      const id = row.id ? String(row.id) : '';
      if (!id) return null;
      return { id, label: row.label ?? 'Department', subtitle: row.subtitle ?? null };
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
      emptyText="No departments found."
      disabled={disabled}
      allowClear={allowClear}
    />
  );
}
