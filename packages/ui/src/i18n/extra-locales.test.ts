import { afterEach, describe, expect, it } from 'vitest';
import { setLocale, t } from './index';

afterEach(() => setLocale('en'));

describe('extra Indian language catalogs', () => {
  it.each(['mr', 'bn', 'te', 'kn', 'ml', 'gu'] as const)('translates shell keys and portal phrases in %s', (locale) => {
    setLocale(locale);
    expect(t('shell.notifications.title')).not.toBe('Notifications');
    expect(t('Patient portal')).not.toBe('Patient portal');
    expect(t('Sign out')).not.toBe('Sign out');
  });

  it('falls back to English for untranslated phrases', () => {
    setLocale('mr');
    expect(t('never.added.anywhere')).toBe('never.added.anywhere');
  });
});
