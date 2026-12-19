'use client';

import { useState } from 'react';
import { SearchablePicker } from './searchable-picker';
import { useRemoteOptions } from './use-remote-options';
import type { BasePickerProps, PickerOption } from './types';

interface PayerRow {
  id?: string | null;
  code?: string | null;
  name?: string | null;
  payerType?: string | null;
  active?: boolean | null;
}

/** Searchable payer/TPA picker backed by GET /insurance/payers. */
export function PayerPicker({
  apiFetch,
  value,
  onChange,
  label = 'Payer / TPA',
  placeholder = 'Search payer or scheme',
  disabled,
  allowClear = true,
}: BasePickerProps) {
  const [query, setQuery] = useState('');
  const { options, loading, error } = useRemoteOptions<PayerRow>(
    apiFetch,
    '/insurance/payers',
    (row): PickerOption | null => {
      const id = row.id ? String(row.id) : '';
      if (!id || row.active === false) return null;
      return {
        id,
        label: row.name ?? 'Payer',
        subtitle: [row.code, row.payerType].filter(Boolean).join(' | ') || null,
      };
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
      emptyText="No payers found."
      disabled={disabled}
      allowClear={allowClear}
    />
  );
}
