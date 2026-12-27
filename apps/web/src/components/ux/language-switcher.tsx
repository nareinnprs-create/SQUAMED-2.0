'use client';

import { useState } from 'react';
import { Button, setLocale, useI18n } from '@squamed/ui';
import type { Locale } from '@squamed/ui';
import { useShellStore } from '@/lib/shell-store';

export const UX_LANGUAGES: Array<{ value: Locale; label: string }> = [
  { value: 'en', label: 'English' },
  { value: 'hi', label: 'हिन्दी' },
  { value: 'ta', label: 'தமிழ்' },
];

export interface LanguageSwitcherProps {
  apiFetch?: <T>(path: string, options?: RequestInit) => Promise<T>;
  userId?: string | null;
}

export function LanguageSwitcher({ apiFetch, userId }: LanguageSwitcherProps) {
  const { locale } = useI18n();
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function choose(next: Locale) {
    setLocale(next);
    useShellStore.getState().setLocale(next);
    if (!apiFetch) return;
    setSaving(true);
    setError(null);
    try {
      await apiFetch('/ux-ops/preferences', {
        method: 'POST',
        body: JSON.stringify({ userId: userId ?? null, localeCode: next }),
      });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save language preference');
    } finally {
      setSaving(false);
    }
  }

  return (
    <div role="group" aria-label="Language" style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
      {UX_LANGUAGES.map((language) => (
        <Button
          key={language.value}
          variant={locale === language.value ? 'primary' : 'outline'}
          size="sm"
          aria-pressed={locale === language.value}
          disabled={saving}
          onClick={() => void choose(language.value)}
        >
          {language.label}
        </Button>
      ))}
      {error ? <span role="alert">{error}</span> : null}
    </div>
  );
}
