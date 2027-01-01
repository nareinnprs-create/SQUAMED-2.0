import { cleanup, render } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import { dirOf, getLocale, I18nProvider, setLocale, t } from './index';

afterEach(() => {
  cleanup();
  setLocale('en');
});

describe('i18n catalogs', () => {
  it('translates in en, hi and ta with parameter substitution', () => {
    expect(t('datagrid.empty')).toBe('No data');
    setLocale('hi');
    expect(t('datagrid.empty')).toBe('कोई डेटा नहीं');
    setLocale('ta');
    expect(t('datagrid.empty')).toBe('தரவு இல்லை');
    setLocale('en');
    expect(t('datagrid.pageOf', { page: 2, pages: 5 })).toBe('Page 2 of 5');
    setLocale('hi');
    expect(t('datagrid.pageOf', { page: 2, pages: 5 })).toBe('पृष्ठ 2 / 5');
  });

  it('falls back to the key itself when a key exists nowhere', () => {
    setLocale('hi');
    expect(t('taskcard.open')).toBe('कार्य खोलें');
    expect(t('never.added.anywhere')).toBe('never.added.anywhere');
  });

  it('translates English source phrases and falls back to English for untranslated ones', () => {
    setLocale('hi');
    expect(t('Dashboard')).toBe('डैशबोर्ड');
    expect(t('An untranslated phrase')).toBe('An untranslated phrase');
    setLocale('ta');
    expect(t('Dashboard')).toBe('டாஷ்போர்டு');
  });

  it('translates print, consent and discharge-instruction phrases in hi and ta', () => {
    for (const locale of ['hi', 'ta'] as const) {
      setLocale(locale);
      for (const phrase of [
        'Discharge instructions',
        'Medication schedule',
        'Payment receipt',
        'Patient rights charter',
        'Print',
        'Consent recorded.',
        'Take medicines exactly as prescribed.',
      ]) {
        expect(t(phrase)).not.toBe(phrase);
      }
    }
  });

  it('translates primary nav, department home, worklists and kiosk phrases in hi and ta', () => {
    for (const locale of ['hi', 'ta'] as const) {
      setLocale(locale);
      for (const phrase of [
        'Worklists',
        'Reception',
        'Surgery',
        'Role Cockpits',
        'Priority actions',
        "Today's queues",
        'Doctor OPD',
        'Open Doctor OPD',
        'All modules',
        'Doctor Home',
        'Clinical Home',
        'Nursing Station',
        'Front Office',
        'Admin Operations',
        'Hospital Home',
        'My worklists',
        'Billing counter',
        'Pharmacy queue',
        'Laboratory worklist',
        'Radiology worklist',
        'Self-service kiosk',
        'Payment method',
        'Cash',
        'Card',
        'UPI payment is not available at this kiosk yet. Please check in and pay at the reception counter.',
        'Your details are used only for this check-in and are not stored on this kiosk.',
      ]) {
        expect(t(phrase), `${locale}: ${phrase}`).not.toBe(phrase);
      }
    }
  });

  it('translates high-frequency form, status, consent and module labels in hi and ta', () => {
    for (const locale of ['hi', 'ta'] as const) {
      setLocale(locale);
      for (const phrase of [
        'Patient ID',
        'Retry',
        'Bill',
        'Test',
        'Barcode',
        'Witness name',
        'Signed at',
        'New consent',
        'Pending consents',
        'Save consent',
        'Visit date',
        'Critical Care',
        'Clinical Translation Content',
        'DICOM Viewer & Image Rendering',
      ]) {
        expect(t(phrase), `${locale}: ${phrase}`).not.toBe(phrase);
      }
    }
  });

  it('keeps module-level locale in sync with the provider', () => {
    expect(getLocale()).toBe('en');
    render(
      <I18nProvider locale="hi">
        <span>child</span>
      </I18nProvider>,
    );
    expect(getLocale()).toBe('hi');
    expect(document.documentElement.lang).toBe('hi');
    expect(document.documentElement.dir).toBe('ltr');
  });
});

describe('dirOf', () => {
  it('maps the RTL set to rtl and en/hi/ta to ltr', () => {
    expect(dirOf('ar')).toBe('rtl');
    expect(dirOf('he')).toBe('rtl');
    expect(dirOf('fa')).toBe('rtl');
    expect(dirOf('ur')).toBe('rtl');
    expect(dirOf('ur-PK')).toBe('rtl');
    expect(dirOf('en')).toBe('ltr');
    expect(dirOf('en-US')).toBe('ltr');
    expect(dirOf('hi')).toBe('ltr');
    expect(dirOf('ta')).toBe('ltr');
  });
});

describe('ICU plural subset', () => {
  it('uses exact =0 / =1 selectors and # substitution in en', () => {
    setLocale('en');
    expect(t('shell.notifications.count', { count: 0 })).toBe('No new notifications');
    expect(t('shell.notifications.count', { count: 1 })).toBe('1 new notification');
    expect(t('shell.notifications.count', { count: 5 })).toBe('5 new notifications');
    expect(t('shell.notifications.count', { count: 12 })).toBe('12 new notifications');
  });

  it('selects the Intl.PluralRules category per locale in hi', () => {
    setLocale('hi');
    expect(t('shell.notifications.count', { count: 0 })).toBe('कोई नई सूचना नहीं');
    expect(t('shell.notifications.count', { count: 1 })).toBe('1 नई सूचना');
    expect(t('shell.notifications.count', { count: 3 })).toBe('3 नई सूचनाएँ');
  });

  it('keeps plain {param} interpolation working alongside plurals', () => {
    setLocale('en');
    expect(t('datagrid.pageOf', { page: 2, pages: 5 })).toBe('Page 2 of 5');
  });

  it('returns the template unchanged when params are absent', () => {
    expect(t('shell.notifications.count')).toBe(
      '{count, plural, =0 {No new notifications} =1 {1 new notification} other {# new notifications}}',
    );
  });
});
