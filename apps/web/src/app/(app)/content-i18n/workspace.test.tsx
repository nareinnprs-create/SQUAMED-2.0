import { describe, expect, it } from 'vitest';
import { ContentI18nWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/content-i18n/phrases' && method === 'GET') {
    return [
      {
        id: 'p1',
        phraseKey: 'consent.informed_consent',
        category: 'CONSENT',
        sourceText: 'Informed consent for treatment',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/content-i18n/phrases' && method === 'POST') return { id: 'p2' };
  if (path === '/content-i18n/translations' && method === 'GET') {
    return [
      {
        id: 't1',
        phraseId: 'p1',
        localeCode: 'hi',
        translatedText: 'उपचार के लिए सूचित सहमति',
        status: 'DRAFT',
        translatedBy: null,
      },
    ];
  }
  if (path === '/content-i18n/translations' && method === 'POST') return { id: 't2' };
  if (path.startsWith('/content-i18n/translations/') && method === 'PATCH') return { id: 't1', status: 'PUBLISHED' };
  if (path === '/content-i18n/locale-packs') {
    return method === 'GET'
      ? [{ id: 'lp1', localeCode: 'hi', category: 'CONSENT', coveragePct: 75, status: 'DRAFT' }]
      : { id: 'lp2' };
  }
  if (path === '/content-i18n/reviews') {
    return method === 'GET'
      ? [
          {
            id: 'r1',
            phraseId: 'p1',
            localeCode: 'hi',
            reviewerName: 'Dr Sharma',
            status: 'PENDING',
            reviewedAt: null,
          },
        ]
      : { id: 'r2' };
  }
  if (path === '/content-i18n/glossary') {
    return method === 'GET'
      ? [{ id: 'g1', term: 'Triage', definition: 'Priority sorting', localeCode: 'en', status: 'ACTIVE' }]
      : { id: 'g2' };
  }
  if (path === '/content-i18n/exports') {
    return method === 'GET'
      ? [{ id: 'e1', localeCode: 'hi', format: 'JSON', status: 'QUEUED', fileRef: null, exportedAt: null }]
      : { id: 'e2' };
  }
  if (path === '/content-i18n/summary') {
    return {
      totalPhrases: 43,
      activePhrases: 43,
      totalTranslations: 156,
      publishedTranslations: 156,
      totalLocalePacks: 1,
      activeLocalePacks: 0,
      pendingReviews: 1,
      activeGlossaryTerms: 1,
      totalExports: 1,
      completedExports: 0,
      localesCovered: 13,
    };
  }
  return {};
}

describe('ContentI18nWorkspace', () => {
  it('renders summary, phrases and switches tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ContentI18nWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Total phrases')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending reviews')).toBe(true);
    expect(textIncludes(mounted.container, 'consent.informed_consent')).toBe(true);

    await clickButton(mounted.container, 'Translations');
    await flush();
    expect(textIncludes(mounted.container, 'उपचार के लिए सूचित सहमति')).toBe(true);

    await clickButton(mounted.container, 'Reviews');
    await flush();
    expect(textIncludes(mounted.container, 'Dr Sharma')).toBe(true);
    mounted.unmount();
  });

  it('creates a phrase', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ContentI18nWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Phrase key', 'print.new_phrase');
    await typeInto(mounted.container, 'Source text', 'New printable instruction');
    await clickButton(mounted.container, 'Create phrase');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/content-i18n/phrases' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      phraseKey: 'print.new_phrase',
      category: 'CONSENT',
      sourceText: 'New printable instruction',
    });
    mounted.unmount();
  });

  it('publishes a draft translation', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ContentI18nWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Translations');
    await flush();
    await clickButton(mounted.container, 'Publish');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/content-i18n/translations/t1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'PUBLISHED' });
    mounted.unmount();
  });
});
