'use client';

import { useEffect, useRef } from 'react';
import { useShellStore } from '@/lib/shell-store';
import type { ActivePatientContext } from '@/lib/shell-store';

const STORAGE_KEY = 'squamed.patient-context';

/**
 * Persists the active patient across route changes using sessionStorage.
 * The shell store keeps the patient in memory only, so a full route remount
 * would otherwise drop it.
 */
export function usePatientContextCarry(): ActivePatientContext | null {
  const activePatient = useShellStore((state) => state.activePatient);
  const setPatient = useShellStore((state) => state.setPatient);
  const hydrated = useRef(false);

  useEffect(() => {
    if (useShellStore.getState().activePatient == null) {
      try {
        const raw = typeof window !== 'undefined' ? window.sessionStorage.getItem(STORAGE_KEY) : null;
        if (raw) setPatient(JSON.parse(raw) as ActivePatientContext);
      } catch {
        try {
          window.sessionStorage.removeItem(STORAGE_KEY);
        } catch {
          // Storage unavailable; carry-over is best effort.
        }
      }
    }
    hydrated.current = true;
  }, [setPatient]);

  useEffect(() => {
    if (!hydrated.current) return;
    try {
      if (activePatient) {
        window.sessionStorage.setItem(STORAGE_KEY, JSON.stringify(activePatient));
      } else {
        window.sessionStorage.removeItem(STORAGE_KEY);
      }
    } catch {
      // Storage unavailable; carry-over is best effort.
    }
  }, [activePatient]);

  return activePatient;
}
