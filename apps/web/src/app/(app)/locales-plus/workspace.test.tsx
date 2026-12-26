import { afterEach, describe, expect, it } from 'vitest';
import { setLocale } from '@squamed/ui';
import { LocalePlusWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/locales-plus/locales' && method === 'GET') {
    return [
      {
        id: 'loc1',
        localeCode: 'en',
        languageName: 'English',
        nativeName: 'English',
        rtl: false,
        coveragePct: 100,
        status: 'ACTIVE',
      },
      {
        id: 'loc2',
        localeCode: 'pa',
        languageName: 'Punjabi',
        nativeName: 'ਪੰਜਾਬੀ',
        rtl: false,
        coveragePct: 90,
        status: 'DRAFT',
      },
    ];
  }
  if (path === '/locales-plus/locales' && method === 'POST') return { id: 'loc3' };
  if (path.startsWith('/locales-plus/locales/') && method === 'PATCH') return { id: 'loc2' };
  if (path === '/locales-plus/bundles' && method === 'GET') {
    return [
      {
        id: 'b1',
        localeCode: 'pa',
        namespace: 'shell',
        bundleJson: '{"shell.loading":"ਲੋਡ ਹੋ ਰਿਹਾ ਹੈ..."}',
        status: 'DRAFT',
      },
    ];
  }
  if (path.startsWith('/locales-plus/bundles/') && method === 'PATCH') return { id: 'b1' };
  if (path === '/locales-plus/a11y-rules') {
    return [
      {
        id: 'r1',
        ruleCode: 'WCAG-1.1.1',
        standard: 'WCAG_2_2',
        description: 'Non-text content',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/locales-plus/a11y-fixes') {
    return [
      {
        id: 'f1',
        pageRef: '/dashboard',
        issue: 'Missing alt text',
        fixSummary: null,
        status: 'PENDING',
        fixedBy: null,
        fixedAt: null,
      },
    ];
  }
  if (path === '/locales-plus/low-literacy') {
    return [
      {
        id: 'l1',
        topic: 'Discharge medicines',
        localeCode: 'hi',
        iconMode: true,
        audioRef: null,
        status: 'DRAFT',
      },
    ];
  }
  if (path === '/locales-plus/language-prefs') {
    return [{ id: 'p1', userId: null, localeCode: 'hi', status: 'ACTIVE' }];
  }
  if (path === '/locales-plus/summary') {
    return {
      totalLocales: 18,
      activeLocales: 9,
      draftLocales: 9,
      publishedBundles: 4,
      activeRules: 3,
      pendingFixes: 1,
      publishedLowLiteracy: 2,
      activeLanguagePrefs: 5,
    };
  }
  return {};
}

afterEach(() => setLocale('en'));

describe('LocalePlusWorkspace', () => {
  it('renders summary, locales and switches tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<LocalePlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Locales & Accessibility')).toBe(true);
    expect(textIncludes(mounted.container, 'Active locales')).toBe(true);
    expect(textIncludes(mounted.container, 'Published bundles')).toBe(true);
    expect(textIncludes(mounted.container, 'Punjabi')).toBe(true);

    await clickButton(mounted.container, 'Translation bundles');
    await flush();
    expect(textIncludes(mounted.container, 'shell')).toBe(true);

    await clickButton(mounted.container, 'A11y fixes');
    await flush();
    expect(textIncludes(mounted.container, 'Missing alt text')).toBe(true);
    mounted.unmount();
  });

  it('creates a locale', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<LocalePlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Locale code', 'ur');
    await typeInto(mounted.container, 'Language name', 'Urdu');
    await typeInto(mounted.container, 'Native name', 'اردو');
    await clickButton(mounted.container, 'Create locale');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/locales-plus/locales' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      localeCode: 'ur',
      languageName: 'Urdu',
      nativeName: 'اردو',
    });
    mounted.unmount();
  });

  it('publishes a translation bundle and activates a locale', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<LocalePlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Activate locale');
    await flush();
    const localePatch = fixture.calls.find(
      (c) => c.path === '/locales-plus/locales/loc2/status' && c.options?.method === 'PATCH',
    );
    expect(JSON.parse(String(localePatch?.options?.body))).toMatchObject({ status: 'ACTIVE' });

    await clickButton(mounted.container, 'Translation bundles');
    await flush();
    await clickButton(mounted.container, 'Publish bundle');
    await flush();
    const bundlePatch = fixture.calls.find(
      (c) => c.path === '/locales-plus/bundles/b1/status' && c.options?.method === 'PATCH',
    );
    expect(JSON.parse(String(bundlePatch?.options?.body))).toMatchObject({ status: 'PUBLISHED' });
    mounted.unmount();
  });

  it('switches the interface locale including RTL Urdu', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<LocalePlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await chooseOption(mounted.container, 'Interface language', 'ur');
    await flush();
    const select = mounted.container.querySelector('select');
    expect(select?.value).toBe('ur');
    mounted.unmount();
  });
});
