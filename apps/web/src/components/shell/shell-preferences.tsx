'use client';

import { useEffect, useRef, useState } from 'react';
import { Button, t, useOptionalTheme } from '@squamed/ui';
import type { SquamedThemeMode } from '@squamed/design-system';
import { AccessibilityToolbar } from '@/components/ux/accessibility-toolbar';
import { LanguageSwitcher } from '@/components/ux/language-switcher';

const THEME_MODES: Array<{ mode: SquamedThemeMode; label: string }> = [
  { mode: 'clinical', label: 'Clinical' },
  { mode: 'enterprise', label: 'Enterprise' },
  { mode: 'command', label: 'Dark' },
];

export interface ShellPreferencesProps {
  apiFetch?: <T>(path: string, options?: RequestInit) => Promise<T>;
  userId?: string | null;
}

/** Topbar popover that hosts the accessibility toolbar and language switcher. */
export function ShellPreferences({ apiFetch, userId }: ShellPreferencesProps) {
  const [open, setOpen] = useState(false);
  const rootRef = useRef<HTMLDivElement>(null);
  const theme = useOptionalTheme();

  useEffect(() => {
    if (!open) return;
    function onPointerDown(event: PointerEvent) {
      if (rootRef.current && !rootRef.current.contains(event.target as Node)) setOpen(false);
    }
    document.addEventListener('pointerdown', onPointerDown);
    return () => document.removeEventListener('pointerdown', onPointerDown);
  }, [open]);

  return (
    <div ref={rootRef} style={{ position: 'relative' }}>
      <Button
        variant="ghost"
        size="sm"
        aria-expanded={open}
        aria-label={t('Preferences')}
        title={t('Accessibility and language')}
        onClick={() => setOpen((value) => !value)}
      >
        {t('Aa')}
      </Button>
      {open ? (
        <div
          role="dialog"
          aria-label={t('Shell preferences')}
          style={{
            position: 'absolute',
            top: 'calc(100% + 8px)',
            right: 0,
            width: 420,
            maxWidth: '90vw',
            zIndex: 900,
            display: 'grid',
            gap: 10,
            padding: 12,
            borderRadius: 12,
            background: 'var(--sq-surface)',
            border: '1px solid var(--sq-border)',
            boxShadow: '0 16px 48px color-mix(in srgb, var(--sq-fg) 20%, transparent)',
          }}
        >
          <AccessibilityToolbar apiFetch={apiFetch} />
          {theme ? (
            <div role="group" aria-label={t('Theme')} style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
              <span style={{ fontSize: 13 }}>{t('Theme')}</span>
              {THEME_MODES.map(({ mode, label }) => (
                <Button
                  key={mode}
                  size="sm"
                  variant={theme.mode === mode ? 'primary' : 'secondary'}
                  aria-pressed={theme.mode === mode}
                  onClick={() => theme.setMode(mode)}
                >
                  {t(label)}
                </Button>
              ))}
            </div>
          ) : null}
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
            <span style={{ fontSize: 13 }}>{t('Language')}</span>
            <LanguageSwitcher apiFetch={apiFetch} userId={userId} />
          </div>
        </div>
      ) : null}
    </div>
  );
}
