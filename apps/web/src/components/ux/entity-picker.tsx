'use client';

import { useEffect, useMemo, useRef, useState } from 'react';
import { SearchablePicker } from '@/components/pickers/searchable-picker';
import type { ApiFetch, PickerOption } from '@/components/pickers/types';

export type EntityPickerKind = 'patients' | 'doctors' | 'staff' | 'payers' | 'items';

interface PickerConfig {
  label: string;
  placeholder: string;
  emptyText: string;
  path: (query: string) => string;
  clientFilter: boolean;
}

const CONFIG: Record<EntityPickerKind, PickerConfig> = {
  patients: {
    label: 'Patient',
    placeholder: 'Search by name or MRN',
    emptyText: 'No patients found.',
    path: (query) => `/patients?query=${encodeURIComponent(query)}&size=8`,
    clientFilter: false,
  },
  doctors: {
    label: 'Doctor',
    placeholder: 'Search doctor by name or email',
    emptyText: 'No doctors found.',
    path: (query) => `/worklists/pickers/doctors?query=${encodeURIComponent(query)}`,
    clientFilter: false,
  },
  staff: {
    label: 'Staff',
    placeholder: 'Search staff by name or email',
    emptyText: 'No staff found.',
    path: (query) => `/identity/directory?query=${encodeURIComponent(query)}`,
    clientFilter: false,
  },
  payers: {
    label: 'Payer / TPA',
    placeholder: 'Search payer or scheme',
    emptyText: 'No payers found.',
    path: () => '/insurance/payers',
    clientFilter: true,
  },
  items: {
    label: 'Item',
    placeholder: 'Search item by name or code',
    emptyText: 'No items found.',
    path: (query) => `/inventory-engine/stock-items?query=${encodeURIComponent(query)}`,
    clientFilter: true,
  },
};

function toOption(row: Record<string, unknown>): PickerOption | null {
  const id = row.id ? String(row.id) : '';
  if (!id) return null;
  const name =
    (typeof row.label === 'string' && row.label) ||
    (typeof row.displayName === 'string' && row.displayName) ||
    (typeof row.name === 'string' && row.name) ||
    (typeof row.firstName === 'string' || typeof row.lastName === 'string'
      ? [row.firstName, row.lastName].filter(Boolean).join(' ')
      : '') ||
    (typeof row.itemName === 'string' && row.itemName) ||
    (typeof row.mrn === 'string' && row.mrn) ||
    (typeof row.code === 'string' && row.code) ||
    id;
  const subtitle =
    (typeof row.subtitle === 'string' && row.subtitle) ||
    [
      typeof row.mrn === 'string' ? `MRN ${row.mrn}` : null,
      typeof row.code === 'string' ? row.code : null,
      typeof row.email === 'string' ? row.email : null,
      typeof row.payerType === 'string' ? row.payerType : null,
      typeof row.itemCode === 'string' ? row.itemCode : null,
    ]
      .filter(Boolean)
      .join(' | ') ||
    null;
  return { id, label: name, subtitle };
}

export interface EntityPickerProps {
  apiFetch: ApiFetch;
  kind: EntityPickerKind;
  value: PickerOption | null;
  onChange: (option: PickerOption | null) => void;
  label?: string;
  placeholder?: string;
  disabled?: boolean;
  allowClear?: boolean;
  debounceMs?: number;
}

/** Async searchable picker for patients, doctors, staff, payers and stock items. */
export function EntityPicker({
  apiFetch,
  kind,
  value,
  onChange,
  label,
  placeholder,
  disabled = false,
  allowClear = true,
  debounceMs = 200,
}: EntityPickerProps) {
  const config = CONFIG[kind];
  const [query, setQuery] = useState('');
  const [rows, setRows] = useState<PickerOption[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const apiFetchRef = useRef(apiFetch);
  apiFetchRef.current = apiFetch;

  const term = query.trim();

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError(null);
    const run = () => {
      const path = config.path(term);
      void apiFetchRef
        .current<unknown>(path)
        .then((data) => {
          if (cancelled) return;
          const list = Array.isArray(data) ? (data as Record<string, unknown>[]) : [];
          const mapped = list
            .filter((row) => !config.clientFilter || !row || row.active !== false)
            .map((row) => toOption(row ?? {}))
            .filter((option): option is PickerOption => option !== null);
          const needle = term.toLowerCase();
          const filtered =
            config.clientFilter && needle
              ? mapped.filter((option) => `${option.label} ${option.subtitle ?? ''}`.toLowerCase().includes(needle))
              : mapped;
          setRows(filtered.slice(0, 40));
        })
        .catch((e: unknown) => {
          if (cancelled) return;
          setRows([]);
          setError(e instanceof Error ? e.message : 'Could not load options');
        })
        .finally(() => {
          if (!cancelled) setLoading(false);
        });
    };
    const timer = setTimeout(run, debounceMs);
    return () => {
      cancelled = true;
      clearTimeout(timer);
    };
  }, [apiFetch, config, term, debounceMs]);

  const visibleOptions = useMemo(() => rows, [rows]);

  return (
    <SearchablePicker
      label={label ?? config.label}
      placeholder={placeholder ?? config.placeholder}
      query={query}
      onQueryChange={setQuery}
      options={visibleOptions}
      value={value}
      onChange={onChange}
      loading={loading}
      error={error}
      emptyText={config.emptyText}
      disabled={disabled}
      allowClear={allowClear}
    />
  );
}
