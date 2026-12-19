'use client';

import { useEffect, useId, useMemo, useRef, useState } from 'react';
import type { RefObject } from 'react';
import { Button, Input, Stack, StatusIndicator } from '@squamed/ui';
import type { PickerOption } from './types';

export interface SearchablePickerProps {
  label: string;
  placeholder?: string;
  query: string;
  onQueryChange: (query: string) => void;
  options: readonly PickerOption[];
  value: PickerOption | null;
  onChange: (option: PickerOption | null) => void;
  loading?: boolean;
  error?: string | null;
  emptyText?: string;
  loadingText?: string;
  disabled?: boolean;
  allowClear?: boolean;
  /** Called on Enter when no option is highlighted, e.g. an immediate barcode lookup. */
  onSubmit?: () => void;
  inputRef?: RefObject<HTMLInputElement | null>;
  maxVisible?: number;
}

function optionMatches(option: PickerOption, needle: string): boolean {
  if (!needle) return true;
  return `${option.label} ${option.subtitle ?? ''}`.toLowerCase().includes(needle);
}

/**
 * Shared searchable listbox used by all entity pickers. Supports keyboard selection
 * (Up/Down/Enter/Escape), barcode-scan Enter and a clearable selected chip.
 */
export function SearchablePicker({
  label,
  placeholder,
  query,
  onQueryChange,
  options,
  value,
  onChange,
  loading = false,
  error = null,
  emptyText = 'No matches.',
  loadingText = 'Loading...',
  disabled = false,
  allowClear = true,
  onSubmit,
  inputRef,
  maxVisible = 40,
}: SearchablePickerProps) {
  const listId = useId();
  const fallbackRef = useRef<HTMLInputElement | null>(null);
  const resolvedRef = inputRef ?? fallbackRef;
  const [activeIndex, setActiveIndex] = useState(0);
  const needle = query.trim().toLowerCase();
  const visible = useMemo(
    () => options.filter((option) => optionMatches(option, needle)).slice(0, maxVisible),
    [options, needle, maxVisible],
  );

  useEffect(() => {
    setActiveIndex(0);
  }, [query, options]);

  function choose(option: PickerOption) {
    onChange(option);
    onQueryChange('');
    setActiveIndex(0);
  }

  function clear() {
    onChange(null);
    onQueryChange('');
  }

  return (
    <Stack gap={8}>
      {value ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <span
            style={{
              display: 'inline-flex',
              alignItems: 'center',
              gap: 6,
              padding: '4px 10px',
              borderRadius: 999,
              backgroundColor: 'color-mix(in srgb, var(--sq-primary) 12%, transparent)',
              color: 'var(--sq-fg)',
              fontSize: 13,
            }}
          >
            <strong>{value.label}</strong>
            {value.subtitle ? <span style={{ color: 'var(--sq-fg-muted)' }}>{value.subtitle}</span> : null}
          </span>
          {allowClear ? (
            <Button size="sm" variant="ghost" onClick={clear} disabled={disabled}>
              Change
            </Button>
          ) : null}
        </div>
      ) : null}
      <Input
        ref={resolvedRef}
        label={label}
        placeholder={placeholder}
        value={query}
        disabled={disabled}
        role="combobox"
        aria-expanded={visible.length > 0}
        aria-controls={listId}
        aria-autocomplete="list"
        autoComplete="off"
        onChange={(event) => onQueryChange(event.target.value)}
        onKeyDown={(event) => {
          if (event.key === 'ArrowDown') {
            event.preventDefault();
            setActiveIndex((index) => Math.min(index + 1, Math.max(visible.length - 1, 0)));
          } else if (event.key === 'ArrowUp') {
            event.preventDefault();
            setActiveIndex((index) => Math.max(index - 1, 0));
          } else if (event.key === 'Enter') {
            event.preventDefault();
            if (visible.length > 0) {
              const picked = visible[Math.min(activeIndex, visible.length - 1)];
              if (picked) choose(picked);
            } else {
              onSubmit?.();
            }
          } else if (event.key === 'Escape') {
            if (query) onQueryChange('');
            else if (value && allowClear) onChange(null);
          }
        }}
      />
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {loading && visible.length === 0 ? (
        <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{loadingText}</span>
      ) : null}
      {!loading && !error && visible.length === 0 ? (
        <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{emptyText}</span>
      ) : null}
      {visible.length > 0 ? (
        <div
          id={listId}
          role="listbox"
          aria-label={label}
          style={{
            border: '1px solid var(--sq-border)',
            borderRadius: 8,
            maxHeight: 220,
            overflowY: 'auto',
            backgroundColor: 'var(--sq-surface)',
          }}
        >
          {visible.map((option, index) => {
            const active = index === activeIndex;
            const selected = value?.id === option.id;
            return (
              <button
                key={option.id}
                type="button"
                role="option"
                aria-selected={selected}
                onMouseEnter={() => setActiveIndex(index)}
                onClick={() => choose(option)}
                style={{
                  display: 'block',
                  width: '100%',
                  padding: '8px 12px',
                  textAlign: 'left',
                  border: 'none',
                  borderBottom: '1px solid var(--sq-border)',
                  background: active
                    ? 'color-mix(in srgb, var(--sq-primary) 12%, transparent)'
                    : selected
                      ? 'color-mix(in srgb, var(--sq-primary) 7%, transparent)'
                      : 'transparent',
                  color: 'var(--sq-fg)',
                  fontSize: 13,
                  cursor: 'pointer',
                  fontFamily: 'inherit',
                }}
              >
                {option.label}
                {option.subtitle ? (
                  <span style={{ color: 'var(--sq-fg-muted)' }}> | {option.subtitle}</span>
                ) : null}
              </button>
            );
          })}
        </div>
      ) : null}
    </Stack>
  );
}
