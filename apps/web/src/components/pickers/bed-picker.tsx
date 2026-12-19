'use client';

import { useState } from 'react';
import { SearchablePicker } from './searchable-picker';
import { useRemoteOptions } from './use-remote-options';
import type { BasePickerProps, PickerOption } from './types';

interface BedBoardRow {
  bedId?: string | null;
  label?: string | null;
  status?: string | null;
  isolationType?: string | null;
}

export interface BedPickerProps extends BasePickerProps {
  onlyAvailable?: boolean;
}

/** Searchable bed picker backed by the live bed board. */
export function BedPicker({
  apiFetch,
  value,
  onChange,
  label = 'Bed',
  placeholder = 'Search bed label',
  disabled,
  allowClear = true,
  onlyAvailable = false,
}: BedPickerProps) {
  const [query, setQuery] = useState('');
  const { options, loading, error } = useRemoteOptions<BedBoardRow>(
    apiFetch,
    '/beds/board',
    (row): PickerOption | null => {
      const id = row.bedId ? String(row.bedId) : '';
      if (!id) return null;
      if (onlyAvailable && row.status !== 'available') return null;
      const status = row.status ?? 'unknown';
      const isolation = row.isolationType && row.isolationType !== 'NONE' ? ` | ${row.isolationType}` : '';
      return { id, label: row.label ?? 'Bed', subtitle: `${status}${isolation}` };
    },
    0,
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
      emptyText={onlyAvailable ? 'No available beds found.' : 'No beds found.'}
      disabled={disabled}
      allowClear={allowClear}
    />
  );
}
