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

  it.each(['pa', 'or', 'as', 'ur'] as const)('translates shell keys and portal phrases in %s', (locale) => {
    setLocale(locale);
    expect(t('shell.notifications.title')).not.toBe('Notifications');
    expect(t('shell.user.signOut')).not.toBe('Sign out');
    expect(t('Patient portal')).not.toBe('Patient portal');
    expect(t('Sign out')).not.toBe('Sign out');
  });

  it.each(['pa', 'or', 'as', 'ur'] as const)('translates print and consent phrases in %s', (locale) => {
    setLocale(locale);
    for (const phrase of [
      'Discharge instructions',
      'Medication schedule',
      'Payment receipt',
      'Patient rights charter',
      'Print',
      'Consent recorded.',
      'Take medicines exactly as prescribed.',
      'Grievance / feedback',
    ]) {
      expect(t(phrase)).not.toBe(phrase);
    }
  });

  it.each(['mr', 'bn', 'te', 'kn', 'ml', 'gu', 'pa', 'or', 'as', 'ur'] as const)(
    'translates primary nav and home phrases in %s',
    (locale) => {
      setLocale(locale);
      for (const phrase of ['Worklists', 'Reception', 'Surgery', 'Role Cockpits', "Today's queues", 'Doctor OPD', 'All modules']) {
        expect(t(phrase), `${locale}: ${phrase}`).not.toBe(phrase);
      }
    },
  );

  it.each(['mr', 'bn', 'te', 'kn', 'ml', 'gu', 'pa', 'or', 'as', 'ur'] as const)(
    'translates shared core form and consent labels in %s',
    (locale) => {
      setLocale(locale);
      for (const phrase of ['Patient ID', 'Retry', 'Bill', 'Witness name', 'Signed at', 'New consent', 'Save consent']) {
        expect(t(phrase), `${locale}: ${phrase}`).not.toBe(phrase);
      }
    },
  );

  it('falls back to English for untranslated phrases', () => {
    setLocale('mr');
    expect(t('never.added.anywhere')).toBe('never.added.anywhere');
  });

  it.each(['mr', 'bn', 'te', 'kn', 'ml', 'gu'] as const)('translates print, consent and discharge phrases in %s', (locale) => {
    setLocale(locale);
    for (const phrase of [
      'Discharge instructions',
      'Medication schedule',
      'Payment receipt',
      'Patient rights charter',
      'Print',
      'Consent recorded.',
      'Take medicines exactly as prescribed.',
      'Grievance / feedback',
    ]) {
      expect(t(phrase)).not.toBe(phrase);
    }
  });
});
