'use client';

import { useState } from 'react';
import { SearchablePicker } from './searchable-picker';
import { useRemoteOptions } from './use-remote-options';
import type { BasePickerProps, PickerOption } from './types';

interface AdmissionRow {
  id?: string | null;
  patientId?: string | null;
  patientName?: string | null;
  admissionType?: string | null;
  status?: string | null;
  bedId?: string | null;
  admittedAt?: string | null;
}

export interface AdmissionPickerProps extends BasePickerProps {
  status?: string;
}

/** Searchable admission picker; defaults to currently admitted patients. */
export function AdmissionPicker({
  apiFetch,
  value,
  onChange,
  label = 'Admission',
  placeholder = 'Search admitted patient',
  disabled,
  allowClear = true,
  status = 'admitted',
}: AdmissionPickerProps) {
  const [query, setQuery] = useState('');
  const path = status ? `/admissions?status=${encodeURIComponent(status)}` : '/admissions';
  const { options, loading, error } = useRemoteOptions<AdmissionRow>(
    apiFetch,
    path,
    (row): PickerOption | null => {
      const id = row.id ? String(row.id) : '';
      if (!id) return null;
      const patient = row.patientName || (row.patientId ? `Patient ${row.patientId.slice(0, 8)}` : 'Admitted patient');
      const detail = [row.admissionType, row.status].filter(Boolean).join(' | ');
      return { id, label: patient, subtitle: detail || null };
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
      emptyText="No admissions found."
      disabled={disabled}
      allowClear={allowClear}
    />
  );
}
