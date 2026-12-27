'use client';

import { useState } from 'react';
import { Badge, Button, ContentPanel, Input, t } from '@squamed/ui';

export const SEARCH_ENTITY_TABS = ['ALL', 'PATIENT', 'DOCTOR', 'ITEM', 'ORDER', 'CLAIM', 'DRUG', 'BED'] as const;
export type SearchEntityTab = (typeof SEARCH_ENTITY_TABS)[number];

export interface GlobalSearchResult {
  id: string;
  entityType: string;
  entityRef: string;
  title: string;
  subtitle: string | null;
  routePath: string | null;
  status: string;
}

interface QueryResponse {
  queryText?: string;
  entityType?: string | null;
  resultCount?: number;
  results?: GlobalSearchResult[];
}

export function GlobalSearchPanel({
  apiFetch,
  initialEntity = 'ALL',
  onSaved,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  initialEntity?: SearchEntityTab;
  onSaved?: () => void;
}) {
  const [tab, setTab] = useState<SearchEntityTab>(initialEntity);
  const [query, setQuery] = useState('');
  const [results, setResults] = useState<GlobalSearchResult[]>([]);
  const [searched, setSearched] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function runSearch(entityTab: SearchEntityTab = tab) {
    const q = query.trim();
    if (!q) return;
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const params = new URLSearchParams({ q });
      if (entityTab !== 'ALL') params.set('entityType', entityTab);
      const res = await apiFetch<QueryResponse>(`/search-engine/query?${params.toString()}`);
      setResults(Array.isArray(res?.results) ? res.results : []);
      setSearched(true);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Search failed');
    } finally {
      setBusy(false);
    }
  }

  async function saveSearch() {
    const q = query.trim();
    if (!q) return;
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/search-engine/saved-searches', {
        method: 'POST',
        body: JSON.stringify({
          name: q.slice(0, 160),
          queryText: q,
          entityType: tab === 'ALL' ? null : tab,
        }),
      });
      setNotice('Search saved.');
      onSaved?.();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save search');
    } finally {
      setBusy(false);
    }
  }

  return (
    <ContentPanel>
      <div style={{ display: 'grid', gap: 10 }}>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
          <div style={{ flex: '1 1 240px' }}>
            <Input
              label={t('Search across patients, doctors, items, orders, claims, drugs and beds')}
              value={query}
              onChange={(e) => setQuery(e.target.value)}
            />
          </div>
          <Button disabled={busy || !query.trim()} onClick={() => void runSearch()}>
            {t('Search')}
          </Button>
          <Button variant="outline" disabled={busy || !query.trim()} onClick={() => void saveSearch()}>
            {t('Save search')}
          </Button>
        </div>

        <div role="tablist" aria-label={t('Entity tabs')} style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
          {SEARCH_ENTITY_TABS.map((entity) => (
            <Button
              key={entity}
              size="sm"
              role="tab"
              aria-selected={tab === entity}
              variant={tab === entity ? 'primary' : 'outline'}
              onClick={() => {
                setTab(entity);
                if (searched && query.trim()) void runSearch(entity);
              }}
            >
              {entity === 'ALL' ? t('All') : entity}
            </Button>
          ))}
        </div>

        {error ? <div role="alert" style={{ color: 'var(--sq-critical)' }}>{error}</div> : null}
        {notice ? <div role="status">{notice}</div> : null}

        {searched ? (
          <div style={{ display: 'grid', gap: 8 }}>
            {results.length === 0 ? (
              <div>{t('No results found.')}</div>
            ) : (
              results.map((row) => (
                <div
                  key={row.id}
                  data-testid="global-search-result"
                  style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}>
                    <strong>{row.title}</strong>
                    <Badge variant="neutral">{row.entityType}</Badge>
                  </div>
                  {row.subtitle ? <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{row.subtitle}</div> : null}
                  <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                    {row.entityRef}
                    {row.routePath ? ` · ${row.routePath}` : ''}
                  </div>
                </div>
              ))
            )}
          </div>
        ) : null}
      </div>
    </ContentPanel>
  );
}
