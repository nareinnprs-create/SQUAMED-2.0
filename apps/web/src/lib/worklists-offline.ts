'use client';

import { useCallback, useEffect, useState } from 'react';
import type { WorklistItem, WorklistSummary } from './worklists';

const CACHE_PREFIX = 'squamed.worklists.cache.';
const SUMMARY_CACHE_KEY = 'squamed.worklists.summary';
const LOW_BANDWIDTH_KEY = 'squamed.low-bandwidth';

export interface CachedWorklist {
  items: WorklistItem[];
  cachedAt: string;
}

function storageAvailable(): boolean {
  return typeof window !== 'undefined' && typeof window.localStorage !== 'undefined';
}

export function readWorklistCache(kind: string): CachedWorklist | null {
  if (!storageAvailable()) return null;
  try {
    const raw = window.localStorage.getItem(`${CACHE_PREFIX}${kind}`);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Partial<CachedWorklist>;
    if (!Array.isArray(parsed.items) || typeof parsed.cachedAt !== 'string') return null;
    return { items: parsed.items as WorklistItem[], cachedAt: parsed.cachedAt };
  } catch {
    return null;
  }
}

export function writeWorklistCache(kind: string, items: WorklistItem[]): void {
  if (!storageAvailable()) return;
  try {
    window.localStorage.setItem(
      `${CACHE_PREFIX}${kind}`,
      JSON.stringify({ items, cachedAt: new Date().toISOString() } satisfies CachedWorklist),
    );
  } catch {
    /* quota or private mode: the live screen still works */
  }
}

export function readSummaryCache(): { summary: WorklistSummary; cachedAt: string } | null {
  if (!storageAvailable()) return null;
  try {
    const raw = window.localStorage.getItem(SUMMARY_CACHE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as { summary?: WorklistSummary; cachedAt?: string };
    if (!parsed.summary || !Array.isArray(parsed.summary.worklists) || !parsed.cachedAt) return null;
    return { summary: parsed.summary, cachedAt: parsed.cachedAt };
  } catch {
    return null;
  }
}

export function writeSummaryCache(summary: WorklistSummary): void {
  if (!storageAvailable()) return;
  try {
    window.localStorage.setItem(SUMMARY_CACHE_KEY, JSON.stringify({ summary, cachedAt: new Date().toISOString() }));
  } catch {
    /* ignore */
  }
}

export function useOnlineStatus(): boolean {
  const [online, setOnline] = useState(true);

  useEffect(() => {
    if (typeof window === 'undefined') return;
    const update = () => setOnline(window.navigator.onLine !== false);
    update();
    window.addEventListener('online', update);
    window.addEventListener('offline', update);
    return () => {
      window.removeEventListener('online', update);
      window.removeEventListener('offline', update);
    };
  }, []);

  return online;
}

/**
 * Low-bandwidth mode: pauses realtime refresh and lengthens polling for slow ward/OPD links.
 * Stored locally so the choice survives a reload.
 */
export function useLowBandwidthMode(): [boolean, (next: boolean) => void] {
  const [enabled, setEnabled] = useState(false);

  useEffect(() => {
    if (!storageAvailable()) return;
    try {
      setEnabled(window.localStorage.getItem(LOW_BANDWIDTH_KEY) === '1');
    } catch {
      setEnabled(false);
    }
  }, []);

  const update = useCallback((next: boolean) => {
    setEnabled(next);
    if (!storageAvailable()) return;
    try {
      if (next) window.localStorage.setItem(LOW_BANDWIDTH_KEY, '1');
      else window.localStorage.removeItem(LOW_BANDWIDTH_KEY);
    } catch {
      /* ignore */
    }
  }, []);

  return [enabled, update];
}
