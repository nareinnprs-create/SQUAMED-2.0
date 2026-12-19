'use client';

import { useEffect, useRef, useState } from 'react';
import type { ApiFetch, PickerOption } from './types';

/**
 * Debounced loader shared by the searchable pickers. `path` is null when the picker should stay
 * idle (for example a patient search with fewer than two characters).
 */
export function useRemoteOptions<T>(
  apiFetch: ApiFetch,
  path: string | null,
  map: (row: T) => PickerOption | null,
  debounceMs = 200,
): { options: PickerOption[]; loading: boolean; error: string | null } {
  const [options, setOptions] = useState<PickerOption[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const mapRef = useRef(map);
  mapRef.current = map;

  useEffect(() => {
    if (!path) {
      setOptions([]);
      setLoading(false);
      setError(null);
      return;
    }
    let cancelled = false;
    setLoading(true);
    setError(null);
    const run = () => {
      void apiFetch<unknown>(path)
        .then((data) => {
          if (cancelled) return;
          const rows = Array.isArray(data) ? (data as T[]) : [];
          setOptions(rows.map((row) => mapRef.current(row)).filter((row): row is PickerOption => row !== null));
        })
        .catch((e) => {
          if (cancelled) return;
          setOptions([]);
          setError(e instanceof Error ? e.message : 'Could not load options');
        })
        .finally(() => {
          if (!cancelled) setLoading(false);
        });
    };
    const timer = debounceMs > 0 ? setTimeout(run, debounceMs) : null;
    if (timer === null) run();
    return () => {
      cancelled = true;
      if (timer !== null) clearTimeout(timer);
    };
  }, [apiFetch, path, debounceMs]);

  return { options, loading, error };
}
