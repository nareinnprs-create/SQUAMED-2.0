'use client';

import { useMemo, useState } from 'react';
import { Input, Select } from '@squamed/ui';

export interface PickerOption {
  value: string;
  label: string;
  hint?: string;
}

/** Searchable select used across HR so no form ever asks a user to type a raw UUID. */
export function HrSearchSelect({
  label,
  value,
  onChange,
  options,
  placeholder = 'Select',
  disabled = false,
  required = false,
}: {
  label: string;
  value: string;
  onChange: (value: string) => void;
  options: PickerOption[];
  placeholder?: string;
  disabled?: boolean;
  required?: boolean;
}) {
  const [filter, setFilter] = useState('');
  const visible = useMemo(() => {
    const needle = filter.trim().toLowerCase();
    const selected = options.find((option) => option.value === value);
    const filtered = needle
      ? options.filter((option) =>
          `${option.label} ${option.hint ?? ''} ${option.value}`.toLowerCase().includes(needle),
        )
      : options;
    if (selected && !filtered.some((option) => option.value === selected.value)) {
      return [selected, ...filtered];
    }
    return filtered;
  }, [filter, options, value]);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
      <Input
        label={`Search ${label}`}
        value={filter}
        disabled={disabled}
        placeholder="Type to filter..."
        onChange={(e) => setFilter(e.target.value)}
      />
      <Select
        label={label}
        value={value}
        disabled={disabled}
        required={required}
        onChange={(e) => onChange(e.target.value)}
      >
        <option value="">{placeholder}</option>
        {visible.map((option) => (
          <option key={option.value} value={option.value}>
            {option.label}
            {option.hint ? ` - ${option.hint}` : ''}
          </option>
        ))}
      </Select>
    </div>
  );
}
