import { describe, expect, it } from 'vitest';
import { SearchEngineWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/search-engine/index' && method === 'GET') {
    return [
      {
        id: 'idx1',
        entityType: 'PATIENT',
        entityRef: 'patient-1',
        title: 'Asha Rao',
        subtitle: 'MRN 1001',
        searchText: 'asha rao mrn 1001',
        routePath: '/patients/patient-1',
        status: 'ACTIVE',
        indexedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/search-engine/index' && method === 'POST') return { id: 'idx2' };
  if (path.startsWith('/search-engine/index/') && method === 'PATCH') return { id: 'idx1', status: 'INACTIVE' };
  if (path.startsWith('/search-engine/query?') && method === 'GET') {
    return {
      queryText: 'asha',
      entityType: 'PATIENT',
      resultCount: 1,
      results: [
        {
          id: 'idx1',
          entityType: 'PATIENT',
          entityRef: 'patient-1',
          title: 'Asha Rao',
          subtitle: 'MRN 1001',
          routePath: '/patients/patient-1',
          status: 'ACTIVE',
        },
      ],
    };
  }
  if (path === '/search-engine/queries') return [];
  if (path === '/search-engine/saved-searches' && method === 'GET') {
    return [
      {
        id: 's1',
        userId: null,
        name: 'Diabetes patients',
        queryText: 'diabetes',
        entityType: 'PATIENT',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/search-engine/saved-searches' && method === 'POST') return { id: 's2' };
  if (path.startsWith('/search-engine/saved-searches/') && method === 'PATCH') return { id: 's1', status: 'INACTIVE' };
  if (path === '/search-engine/synonyms') {
    return [{ id: 'sy1', term: 'heart attack', synonym: 'myocardial infarction', status: 'ACTIVE' }];
  }
  if (path === '/search-engine/freshness') {
    return [{ id: 'f1', entityType: 'PATIENT', staleCount: 2, status: 'STALE', checkedAt: '2026-01-01T10:00:00Z' }];
  }
  if (path === '/search-engine/suggestions') {
    return [{ id: 'sg1', prefix: 'ash', suggestion: 'Asha Rao', rank: 1, status: 'ACTIVE' }];
  }
  if (path === '/search-engine/summary') {
    return {
      activeIndexEntries: 1,
      totalIndexEntries: 2,
      totalQueries: 3,
      noResultQueries: 1,
      activeSavedSearches: 1,
      activeSynonyms: 1,
      staleChecks: 1,
      activeSuggestions: 1,
    };
  }
  return {};
}

describe('SearchEngineWorkspace', () => {
  it('renders summary, index entries and saved searches', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SearchEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Global Search Engine')).toBe(true);
    expect(textIncludes(mounted.container, 'Active index entries')).toBe(true);
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);

    await clickButton(mounted.container, 'Saved searches');
    await flush();
    expect(textIncludes(mounted.container, 'Diabetes patients')).toBe(true);
    mounted.unmount();
  });

  it('creates an index entry', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SearchEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Entity reference', 'doctor-9');
    await typeInto(mounted.container, 'Title', 'Dr Mehta');
    await clickButton(mounted.container, 'Add to index');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/search-engine/index' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      entityType: 'PATIENT',
      entityRef: 'doctor-9',
      title: 'Dr Mehta',
    });
    mounted.unmount();
  });

  it('searches from the global search panel and saves the search', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SearchEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Query');
    await flush();
    await typeInto(mounted.container, 'Search across patients, doctors, items, orders, claims, drugs and beds', 'asha');
    await clickButton(mounted.container, 'Search');
    await flush();

    const searchCall = fixture.calls.find((c) => c.path.startsWith('/search-engine/query?'));
    expect(searchCall?.path).toContain('q=asha');
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    expect(textIncludes(mounted.container, 'MRN 1001')).toBe(true);

    await clickButton(mounted.container, 'Save search');
    await flush();
    const saveCall = fixture.calls.find((c) => c.path === '/search-engine/saved-searches' && c.options?.method === 'POST');
    expect(saveCall).toBeTruthy();
    expect(JSON.parse(String(saveCall?.options?.body))).toMatchObject({
      name: 'asha',
      queryText: 'asha',
      entityType: null,
    });
    mounted.unmount();
  });

  it('toggles index entry status', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SearchEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Deactivate');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/search-engine/index/idx1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'INACTIVE' });
    mounted.unmount();
  });

  it('shows a loading skeleton, retries after errors and humanizes statuses', async () => {
    let fail = true;
    const api = fixtureApi((path, options) => {
      if (path === '/search-engine/index' && (options?.method ?? 'GET') === 'GET' && fail) {
        throw new Error('SEARCH_DOWN');
      }
      return fixtures(path, options);
    });
    const mounted = mount(<SearchEngineWorkspace apiFetch={api.apiFetch} />);
    expect(mounted.container.querySelector('[aria-busy="true"]')).toBeTruthy();
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'SEARCH_DOWN')).toBe(true);
    fail = false;
    await clickButton(mounted.container, 'Retry');
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    expect(textIncludes(mounted.container, 'Active')).toBe(true);
    expect(textIncludes(mounted.container, 'ACTIVE')).toBe(false);
    await clickButton(mounted.container, 'Freshness');
    await flush();
    expect(textIncludes(mounted.container, 'Stale')).toBe(true);
    expect(textIncludes(mounted.container, 'STALE')).toBe(false);
    mounted.unmount();
  });
});
