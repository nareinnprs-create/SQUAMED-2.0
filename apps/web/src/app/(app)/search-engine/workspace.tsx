'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  PageHeader,
  Select,
  Stack,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
  Textarea,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { PageSkeleton } from '@/components/ux/page-skeleton';
import { GlobalSearchPanel } from '@/components/ux/global-search-panel';
import { statusLabel } from '@/lib/labels';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const ENTITY_TYPES = ['PATIENT', 'DOCTOR', 'ITEM', 'ORDER', 'CLAIM', 'DRUG', 'BED'];

interface IndexEntry {
  id: string;
  entityType: string;
  entityRef: string;
  title: string;
  subtitle: string | null;
  searchText: string | null;
  routePath: string | null;
  status: string;
  indexedAt: string | null;
}

interface QueryLog {
  id: string;
  userId: string | null;
  queryText: string;
  entityType: string | null;
  resultCount: number;
  status: string;
  searchedAt: string | null;
}

interface SavedSearch {
  id: string;
  userId: string | null;
  name: string;
  queryText: string;
  entityType: string | null;
  status: string;
}

interface Synonym {
  id: string;
  term: string;
  synonym: string;
  status: string;
}

interface FreshnessCheck {
  id: string;
  entityType: string;
  staleCount: number;
  status: string;
  checkedAt: string | null;
}

interface Suggestion {
  id: string;
  prefix: string;
  suggestion: string;
  rank: number;
  status: string;
}

interface Summary {
  activeIndexEntries: number;
  totalIndexEntries: number;
  totalQueries: number;
  noResultQueries: number;
  activeSavedSearches: number;
  activeSynonyms: number;
  staleChecks: number;
  activeSuggestions: number;
}

const emptyIndexForm = { entityType: 'PATIENT', entityRef: '', title: '', subtitle: '', searchText: '', routePath: '' };
const emptyQueryForm = { queryText: '', entityType: '' };
const emptySavedForm = { name: '', queryText: '', entityType: '' };
const emptySynonymForm = { term: '', synonym: '' };
const emptyFreshnessForm = { entityType: 'PATIENT', staleCount: '0' };
const emptySuggestionForm = { prefix: '', suggestion: '', rank: '0' };

function tracked<T>(failures: string[], promise: Promise<T>, fallback: T): Promise<T> {
  return promise.catch((e) => {
    failures.push(e instanceof Error ? e.message : 'Request failed');
    return fallback;
  });
}

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'FRESH', 'SEARCHED'].includes(upper)) return 'success';
  if (['INACTIVE', 'STALE'].includes(upper)) return 'warning';
  return 'neutral';
}

export function SearchEngineWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('index');
  const [index, setIndex] = useState<IndexEntry[]>([]);
  const [queries, setQueries] = useState<QueryLog[]>([]);
  const [saved, setSaved] = useState<SavedSearch[]>([]);
  const [synonyms, setSynonyms] = useState<Synonym[]>([]);
  const [freshness, setFreshness] = useState<FreshnessCheck[]>([]);
  const [suggestions, setSuggestions] = useState<Suggestion[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState<string | null>(null);

  const [indexForm, setIndexForm] = useState(emptyIndexForm);
  const [queryForm, setQueryForm] = useState(emptyQueryForm);
  const [savedForm, setSavedForm] = useState(emptySavedForm);
  const [synonymForm, setSynonymForm] = useState(emptySynonymForm);
  const [freshnessForm, setFreshnessForm] = useState(emptyFreshnessForm);
  const [suggestionForm, setSuggestionForm] = useState(emptySuggestionForm);

  const load = useCallback(async () => {
    setLoading(true);
    const failures: string[] = [];
    try {
      const [idx, qry, sav, syn, fre, sug, sum] = await Promise.all([
        tracked(failures, apiFetch<IndexEntry[]>('/search-engine/index'), [] as IndexEntry[]),
        tracked(failures, apiFetch<QueryLog[]>('/search-engine/queries'), [] as QueryLog[]),
        tracked(failures, apiFetch<SavedSearch[]>('/search-engine/saved-searches'), [] as SavedSearch[]),
        tracked(failures, apiFetch<Synonym[]>('/search-engine/synonyms'), [] as Synonym[]),
        tracked(failures, apiFetch<FreshnessCheck[]>('/search-engine/freshness'), [] as FreshnessCheck[]),
        tracked(failures, apiFetch<Suggestion[]>('/search-engine/suggestions'), [] as Suggestion[]),
        tracked(failures, apiFetch<Summary>('/search-engine/summary'), null),
      ]);
      setIndex(Array.isArray(idx) ? idx : []);
      setQueries(Array.isArray(qry) ? qry : []);
      setSaved(Array.isArray(sav) ? sav : []);
      setSynonyms(Array.isArray(syn) ? syn : []);
      setFreshness(Array.isArray(fre) ? fre : []);
      setSuggestions(Array.isArray(sug) ? sug : []);
      setSummary(sum);
      setError(failures[0] ?? null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load search engine workspace');
    } finally {
      setLoading(false);
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['searchengine'], load);

  async function act(path: string, key: string, body: Record<string, unknown> = {}, method = 'POST') {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
      return false;
    } finally {
      setBusy(null);
    }
  }

  async function createIndex() {
    const ok = await act('/search-engine/index', 'index', {
      entityType: indexForm.entityType,
      entityRef: indexForm.entityRef,
      title: indexForm.title,
      subtitle: indexForm.subtitle || null,
      searchText: indexForm.searchText || null,
      routePath: indexForm.routePath || null,
    });
    if (ok) {
      setIndexForm(emptyIndexForm);
      setNotice('Index entry added.');
    }
  }

  async function createQueryLog() {
    const ok = await act('/search-engine/queries', 'query', {
      queryText: queryForm.queryText,
      entityType: queryForm.entityType || null,
    });
    if (ok) {
      setQueryForm(emptyQueryForm);
      setNotice('Query logged.');
    }
  }

  async function createSaved() {
    const ok = await act('/search-engine/saved-searches', 'saved', {
      name: savedForm.name,
      queryText: savedForm.queryText,
      entityType: savedForm.entityType || null,
    });
    if (ok) {
      setSavedForm(emptySavedForm);
      setNotice('Saved search created.');
    }
  }

  async function createSynonym() {
    const ok = await act('/search-engine/synonyms', 'synonym', {
      term: synonymForm.term,
      synonym: synonymForm.synonym,
    });
    if (ok) {
      setSynonymForm(emptySynonymForm);
      setNotice('Synonym added.');
    }
  }

  async function createFreshness() {
    const ok = await act('/search-engine/freshness', 'freshness', {
      entityType: freshnessForm.entityType,
      staleCount: Number(freshnessForm.staleCount || 0),
    });
    if (ok) {
      setFreshnessForm(emptyFreshnessForm);
      setNotice('Freshness check recorded.');
    }
  }

  async function createSuggestion() {
    const ok = await act('/search-engine/suggestions', 'suggestion', {
      prefix: suggestionForm.prefix,
      suggestion: suggestionForm.suggestion,
      rank: Number(suggestionForm.rank || 0),
    });
    if (ok) {
      setSuggestionForm(emptySuggestionForm);
      setNotice('Suggestion added.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active index entries', value: String(summary.activeIndexEntries ?? 0) },
        { label: 'Total index entries', value: String(summary.totalIndexEntries ?? 0) },
        { label: 'Total queries', value: String(summary.totalQueries ?? 0) },
        { label: 'No-result queries', value: String(summary.noResultQueries ?? 0) },
        { label: 'Active saved searches', value: String(summary.activeSavedSearches ?? 0) },
        { label: 'Active synonyms', value: String(summary.activeSynonyms ?? 0) },
        { label: 'Stale checks', value: String(summary.staleChecks ?? 0) },
        { label: 'Active suggestions', value: String(summary.activeSuggestions ?? 0) },
      ]
    : [];

  if (
    loading &&
    index.length === 0 &&
    queries.length === 0 &&
    saved.length === 0 &&
    synonyms.length === 0 &&
    freshness.length === 0 &&
    suggestions.length === 0 &&
    !summary
  ) {
    return (
      <div style={{ padding: 24 }}>
        <PageSkeleton />
      </div>
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Global Search Engine')}
        description="Cross-entity search index, query log, saved searches, synonyms, freshness checks and suggestions."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <StatusIndicator tone="critical" label={error} />
          <Button size="sm" variant="outline" onClick={() => void load()}>
            {t('Retry')}
          </Button>
        </div>
      ) : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        {summary ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))', gap: 10 }}>
            {cards.map((card) => (
              <ContentPanel key={card.label}>
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{card.label}</div>
                <div style={{ fontSize: 20, fontWeight: 600 }}>{card.value}</div>
              </ContentPanel>
            ))}
          </div>
        ) : null}

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="index">Index</TabsTrigger>
            <TabsTrigger value="query">Query</TabsTrigger>
            <TabsTrigger value="queries">Query log</TabsTrigger>
            <TabsTrigger value="saved">Saved searches</TabsTrigger>
            <TabsTrigger value="synonyms">Synonyms</TabsTrigger>
            <TabsTrigger value="freshness">Freshness</TabsTrigger>
            <TabsTrigger value="suggestions">Suggestions</TabsTrigger>
          </TabsList>

          <TabsContent value="index">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Type</TableHead>
                      <TableHead>Title</TableHead>
                      <TableHead>Reference</TableHead>
                      <TableHead>Route</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {index.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No index entries.</TableCell>
                      </TableRow>
                    ) : null}
                    {index.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{statusLabel(row.entityType)}</TableCell>
                        <TableCell>
                          {row.title}
                          {row.subtitle ? <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{row.subtitle}</div> : null}
                        </TableCell>
                        <TableCell>{row.entityRef}</TableCell>
                        <TableCell>{row.routePath ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="searchengine:manage:index">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `idx-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/search-engine/index/${row.id}/status`,
                                  `idx-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="searchengine:manage:index">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add index entry</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Select label="Entity type" value={indexForm.entityType} onChange={(e) => setIndexForm({ ...indexForm, entityType: e.target.value })}>
                        {ENTITY_TYPES.map((et) => (
                          <option key={et} value={et}>
                            {statusLabel(et)}
                          </option>
                        ))}
                      </Select>
                      <Input label="Entity reference" value={indexForm.entityRef} onChange={(e) => setIndexForm({ ...indexForm, entityRef: e.target.value })} />
                      <Input label="Title" value={indexForm.title} onChange={(e) => setIndexForm({ ...indexForm, title: e.target.value })} />
                      <Input label="Subtitle" value={indexForm.subtitle} onChange={(e) => setIndexForm({ ...indexForm, subtitle: e.target.value })} />
                      <Input label="Route path" value={indexForm.routePath} onChange={(e) => setIndexForm({ ...indexForm, routePath: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Search text"
                      rows={2}
                      value={indexForm.searchText}
                      onChange={(e) => setIndexForm({ ...indexForm, searchText: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'index' || !indexForm.entityRef.trim() || !indexForm.title.trim()}
                        onClick={() => void createIndex()}
                      >
                        Add to index
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="query">
            <GlobalSearchPanel apiFetch={apiFetch} onSaved={() => void load()} />
          </TabsContent>

          <TabsContent value="queries">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Query</TableHead>
                      <TableHead>Entity type</TableHead>
                      <TableHead>Results</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Searched at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {queries.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No queries logged.</TableCell>
                      </TableRow>
                    ) : null}
                    {queries.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.queryText}</TableCell>
                        <TableCell>{row.entityType ? statusLabel(row.entityType) : '-'}</TableCell>
                        <TableCell>{row.resultCount}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                        </TableCell>
                        <TableCell>{row.searchedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="searchengine:write:search">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Log query</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Query text" value={queryForm.queryText} onChange={(e) => setQueryForm({ ...queryForm, queryText: e.target.value })} />
                    <Select label="Query entity type" value={queryForm.entityType} onChange={(e) => setQueryForm({ ...queryForm, entityType: e.target.value })}>
                      <option value="">Any</option>
                      {ENTITY_TYPES.map((et) => (
                        <option key={et} value={et}>
                          {statusLabel(et)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'query' || !queryForm.queryText.trim()} onClick={() => void createQueryLog()}>
                      Log query
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="saved">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Name</TableHead>
                      <TableHead>Query</TableHead>
                      <TableHead>Entity type</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {saved.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No saved searches.</TableCell>
                      </TableRow>
                    ) : null}
                    {saved.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.queryText}</TableCell>
                        <TableCell>{row.entityType ? statusLabel(row.entityType) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="searchengine:write:search">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `saved-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/search-engine/saved-searches/${row.id}/status`,
                                  `saved-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="searchengine:write:search">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Save search</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Saved search name" value={savedForm.name} onChange={(e) => setSavedForm({ ...savedForm, name: e.target.value })} />
                    <Input label="Saved search query" value={savedForm.queryText} onChange={(e) => setSavedForm({ ...savedForm, queryText: e.target.value })} />
                    <Select label="Saved search entity type" value={savedForm.entityType} onChange={(e) => setSavedForm({ ...savedForm, entityType: e.target.value })}>
                      <option value="">Any</option>
                      {ENTITY_TYPES.map((et) => (
                        <option key={et} value={et}>
                          {statusLabel(et)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'saved' || !savedForm.name.trim() || !savedForm.queryText.trim()} onClick={() => void createSaved()}>
                      Save search
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="synonyms">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Term</TableHead>
                      <TableHead>Synonym</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {synonyms.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No synonyms configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {synonyms.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.term}</TableCell>
                        <TableCell>{row.synonym}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="searchengine:write:search">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `syn-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/search-engine/synonyms/${row.id}/status`,
                                  `syn-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="searchengine:write:search">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add synonym</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Synonym term" value={synonymForm.term} onChange={(e) => setSynonymForm({ ...synonymForm, term: e.target.value })} />
                    <Input label="Synonym value" value={synonymForm.synonym} onChange={(e) => setSynonymForm({ ...synonymForm, synonym: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'synonym' || !synonymForm.term.trim() || !synonymForm.synonym.trim()} onClick={() => void createSynonym()}>
                      Add synonym
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="freshness">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Entity type</TableHead>
                      <TableHead>Stale count</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Checked at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {freshness.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No freshness checks recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {freshness.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{statusLabel(row.entityType)}</TableCell>
                        <TableCell>{row.staleCount}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                        </TableCell>
                        <TableCell>{row.checkedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="searchengine:manage:index">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record freshness check</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Select
                      label="Freshness entity type"
                      value={freshnessForm.entityType}
                      onChange={(e) => setFreshnessForm({ ...freshnessForm, entityType: e.target.value })}
                    >
                      {ENTITY_TYPES.map((et) => (
                        <option key={et} value={et}>
                          {statusLabel(et)}
                        </option>
                      ))}
                    </Select>
                    <Input label="Stale count" value={freshnessForm.staleCount} onChange={(e) => setFreshnessForm({ ...freshnessForm, staleCount: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'freshness'} onClick={() => void createFreshness()}>
                      Record check
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="suggestions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Prefix</TableHead>
                      <TableHead>Suggestion</TableHead>
                      <TableHead>Rank</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {suggestions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No suggestions configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {suggestions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.prefix}</TableCell>
                        <TableCell>{row.suggestion}</TableCell>
                        <TableCell>{row.rank}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{statusLabel(row.status)}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="searchengine:write:search">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `sug-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/search-engine/suggestions/${row.id}/status`,
                                  `sug-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="searchengine:write:search">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add suggestion</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Suggestion prefix" value={suggestionForm.prefix} onChange={(e) => setSuggestionForm({ ...suggestionForm, prefix: e.target.value })} />
                    <Input label="Suggestion text" value={suggestionForm.suggestion} onChange={(e) => setSuggestionForm({ ...suggestionForm, suggestion: e.target.value })} />
                    <Input label="Suggestion rank" value={suggestionForm.rank} onChange={(e) => setSuggestionForm({ ...suggestionForm, rank: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'suggestion' || !suggestionForm.prefix.trim() || !suggestionForm.suggestion.trim()} onClick={() => void createSuggestion()}>
                      Add suggestion
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>
        </Tabs>
      </Stack>
    </div>
  );
}
