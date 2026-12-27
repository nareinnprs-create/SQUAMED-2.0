'use client';

import { useEffect, useRef, useState } from 'react';

export interface A11yPreferences {
  fontScale: number;
  highContrast: boolean;
  reduceMotion: boolean;
  keyboardOnly: boolean;
}

export const DEFAULT_A11Y_PREFERENCES: A11yPreferences = {
  fontScale: 1,
  highContrast: false,
  reduceMotion: false,
  keyboardOnly: false,
};

export const A11Y_PREFERENCES_STORAGE_KEY = 'squamed.a11y.preferences';

const FONT_SCALES = [0.9, 1, 1.15, 1.25, 1.5];

const HIGH_CONTRAST_VARS: Record<string, string> = {
  '--sq-bg': '#000000',
  '--sq-surface': '#000000',
  '--sq-secondary': '#1a1a1a',
  '--sq-fg': '#ffffff',
  '--sq-fg-muted': '#f0f0f0',
  '--sq-border': '#ffffff',
  '--sq-primary': '#ffff00',
  '--sq-primary-fg': '#000000',
  '--sq-focus-ring': '#ffff00',
  '--color-canvas': '#000000',
  '--color-surface': '#000000',
  '--color-primary-text': '#ffffff',
  '--color-secondary-text': '#f0f0f0',
  '--color-border': '#ffffff',
  '--color-identity': '#ffff00',
};

function clampPrefs(raw: Partial<A11yPreferences> | null | undefined): A11yPreferences {
  const fontScale =
    typeof raw?.fontScale === 'number' && Number.isFinite(raw.fontScale) && raw.fontScale > 0
      ? Math.min(5, Math.max(0.5, raw.fontScale))
      : DEFAULT_A11Y_PREFERENCES.fontScale;
  return {
    fontScale,
    highContrast: Boolean(raw?.highContrast),
    reduceMotion: Boolean(raw?.reduceMotion),
    keyboardOnly: Boolean(raw?.keyboardOnly),
  };
}

function readStoredPreferences(): A11yPreferences {
  if (typeof window === 'undefined') return DEFAULT_A11Y_PREFERENCES;
  try {
    const raw = window.localStorage.getItem(A11Y_PREFERENCES_STORAGE_KEY);
    return clampPrefs(raw ? (JSON.parse(raw) as Partial<A11yPreferences>) : null);
  } catch {
    return DEFAULT_A11Y_PREFERENCES;
  }
}

function applyPreferences(prefs: A11yPreferences): void {
  if (typeof document === 'undefined') return;
  const root = document.documentElement;
  root.style.fontSize = `${Math.round(16 * prefs.fontScale)}px`;
  root.style.setProperty('--sq-font-scale', String(prefs.fontScale));
  root.dataset.a11yContrast = prefs.highContrast ? 'high' : 'normal';
  root.dataset.a11yMotion = prefs.reduceMotion ? 'reduced' : 'normal';
  root.dataset.a11yKeyboard = prefs.keyboardOnly ? 'true' : 'false';

  for (const [name, value] of Object.entries(HIGH_CONTRAST_VARS)) {
    if (prefs.highContrast) root.style.setProperty(name, value);
    else root.style.removeProperty(name);
  }

  const motionStyleId = 'squamed-a11y-reduce-motion';
  const existingMotion = document.getElementById(motionStyleId);
  if (prefs.reduceMotion) {
    if (!existingMotion) {
      const style = document.createElement('style');
      style.id = motionStyleId;
      style.textContent =
        '*, *::before, *::after { animation-duration: 0.001ms !important; animation-iteration-count: 1 !important; transition-duration: 0.001ms !important; scroll-behavior: auto !important; }';
      document.head.appendChild(style);
    }
  } else if (existingMotion) {
    existingMotion.remove();
  }
}

export function AccessibilityToolbar({
  apiFetch,
}: {
  apiFetch?: <T>(path: string, options?: RequestInit) => Promise<T>;
}) {
  const [prefs, setPrefs] = useState<A11yPreferences>(DEFAULT_A11Y_PREFERENCES);
  const hydrated = useRef(false);

  useEffect(() => {
    const stored = readStoredPreferences();
    setPrefs(stored);
    applyPreferences(stored);
    hydrated.current = true;
  }, []);

  useEffect(() => {
    if (!hydrated.current) return;
    applyPreferences(prefs);
    if (typeof window !== 'undefined') {
      try {
        window.localStorage.setItem(A11Y_PREFERENCES_STORAGE_KEY, JSON.stringify(prefs));
      } catch {
        // Storage may be unavailable (private mode); the preference still applies for this session.
      }
    }
    if (apiFetch) {
      void apiFetch('/a11y-ops/preferences', {
        method: 'POST',
        body: JSON.stringify({
          fontScale: prefs.fontScale,
          highContrast: prefs.highContrast,
          reduceMotion: prefs.reduceMotion,
          keyboardOnly: prefs.keyboardOnly,
        }),
      }).catch(() => {});
    }
  }, [prefs, apiFetch]);

  function update(patch: Partial<A11yPreferences>) {
    setPrefs((current) => clampPrefs({ ...current, ...patch }));
  }

  return (
    <div
      role="region"
      aria-label="Accessibility preferences"
      style={{
        display: 'flex',
        flexWrap: 'wrap',
        alignItems: 'center',
        gap: 10,
        padding: '6px 10px',
        border: '1px solid var(--sq-border, #dde2df)',
        borderRadius: 6,
        background: 'var(--sq-surface, #ffffff)',
        color: 'var(--sq-fg, #15191a)',
        fontSize: 12,
      }}
    >
      <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
        Font scale
        <select
          aria-label="Font scale"
          value={prefs.fontScale}
          onChange={(event) => update({ fontScale: Number(event.target.value) })}
          style={{ fontSize: 12 }}
        >
          {FONT_SCALES.map((scale) => (
            <option key={scale} value={scale}>
              {Math.round(scale * 100)}%
            </option>
          ))}
        </select>
      </label>
      <button
        type="button"
        aria-pressed={prefs.highContrast}
        onClick={() => update({ highContrast: !prefs.highContrast })}
        style={{ fontSize: 12, fontWeight: prefs.highContrast ? 700 : 400 }}
      >
        High contrast
      </button>
      <button
        type="button"
        aria-pressed={prefs.reduceMotion}
        onClick={() => update({ reduceMotion: !prefs.reduceMotion })}
        style={{ fontSize: 12, fontWeight: prefs.reduceMotion ? 700 : 400 }}
      >
        Reduce motion
      </button>
      <button
        type="button"
        aria-pressed={prefs.keyboardOnly}
        onClick={() => update({ keyboardOnly: !prefs.keyboardOnly })}
        style={{ fontSize: 12, fontWeight: prefs.keyboardOnly ? 700 : 400 }}
      >
        Keyboard only
      </button>
    </div>
  );
}
