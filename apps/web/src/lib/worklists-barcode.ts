'use client';

import { useEffect, useRef } from 'react';
import { isTypingTarget } from './worklists-hotkeys';

export interface BarcodeScannerOptions {
  onScan: (code: string) => void;
  enabled?: boolean;
  minLength?: number;
  /** Gap between keystrokes above which the buffer restarts (a human typing, not a scanner). */
  maxInterKeyMs?: number;
}

export function normalizeScanCode(raw: string): string {
  return raw.replace(/[\r\n\t]/g, '').trim();
}

/** Loose check for a scanned identifier (MRN, accession, barcode, ABHA number). */
export function isLikelyBarcode(value: string): boolean {
  const code = normalizeScanCode(value);
  if (code.length < 4) return false;
  return /[0-9]/.test(code) || /^[A-Z0-9][A-Z0-9._/-]+$/i.test(code);
}

/**
 * Global keyboard-wedge scanner listener: barcode scanners type characters very fast and finish
 * with Enter. The listener ignores real form inputs so manual typing is never misread as a scan.
 */
export function useBarcodeScanner({
  onScan,
  enabled = true,
  minLength = 4,
  maxInterKeyMs = 120,
}: BarcodeScannerOptions): void {
  const handlerRef = useRef(onScan);
  handlerRef.current = onScan;

  useEffect(() => {
    if (!enabled || typeof window === 'undefined') return;
    let buffer = '';
    let lastKeyAt = 0;

    const listener = (event: KeyboardEvent) => {
      if (event.ctrlKey || event.metaKey || event.altKey) return;
      if (isTypingTarget(event.target)) return;
      const now = Date.now();
      if (event.key === 'Enter') {
        const code = normalizeScanCode(buffer);
        buffer = '';
        lastKeyAt = 0;
        if (code.length >= minLength) {
          event.preventDefault();
          handlerRef.current(code);
        }
        return;
      }
      if (event.key.length !== 1) return;
      if (now - lastKeyAt > maxInterKeyMs) buffer = '';
      buffer += event.key;
      lastKeyAt = now;
    };

    window.addEventListener('keydown', listener);
    return () => window.removeEventListener('keydown', listener);
  }, [enabled, minLength, maxInterKeyMs]);
}
