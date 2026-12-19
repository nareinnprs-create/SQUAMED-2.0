'use client';

import { useRef, useState } from 'react';
import type { RefObject } from 'react';
import { Button, Input } from '@squamed/ui';
import { normalizeScanCode } from '@/lib/worklists-barcode';

export interface ScanFieldProps {
  onScan: (code: string) => void;
  label?: string;
  placeholder?: string;
  buttonLabel?: string;
  disabled?: boolean;
  clearOnScan?: boolean;
  inputRef?: RefObject<HTMLInputElement | null>;
}

/**
 * Visible barcode/MRN scan box for counters. Keyboard-wedge scanners finish with Enter, which
 * fires onScan; the value can also be submitted with the button.
 */
export function ScanField({
  onScan,
  label = 'Scan barcode / MRN',
  placeholder = 'Scan or type code and press Enter',
  buttonLabel = 'Find',
  disabled = false,
  clearOnScan = true,
  inputRef,
}: ScanFieldProps) {
  const [value, setValue] = useState('');
  const fallbackRef = useRef<HTMLInputElement | null>(null);
  const resolvedRef = inputRef ?? fallbackRef;

  function submit() {
    const code = normalizeScanCode(value);
    if (!code) return;
    onScan(code);
    if (clearOnScan) setValue('');
  }

  return (
    <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
      <div style={{ flex: '1 1 220px', minWidth: 180 }}>
        <Input
          ref={resolvedRef}
          label={label}
          placeholder={placeholder}
          value={value}
          disabled={disabled}
          autoComplete="off"
          inputMode="text"
          onChange={(event) => setValue(event.target.value)}
          onKeyDown={(event) => {
            if (event.key === 'Enter') {
              event.preventDefault();
              submit();
            }
          }}
        />
      </div>
      <Button size="sm" variant="outline" onClick={submit} disabled={disabled || !value.trim()}>
        {buttonLabel}
      </Button>
    </div>
  );
}
