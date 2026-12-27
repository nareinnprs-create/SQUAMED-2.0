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
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const CATEGORIES = ['CONSENT', 'PRINT', 'CLINICAL', 'PATIENT_EDUCATION', 'NAV'];
const LOCALES = ['en', 'hi', 'ta', 'mr', 'bn', 'te', 'kn', 'ml', 'gu', 'pa', 'or', 'as', 'ur'];
const EXPORT_FORMATS = ['JSON', 'CSV', 'XLSX', 'PDF'];

interface Phrase {
  id: string;
  phraseKey: string;
  category: string;
  sourceText: string;
  status: string;
}

interface Translation {
  id: string;
  phraseId: string | null;
  localeCode: string;
  translatedText: string;
  status: string;
  translatedBy: string | null;
}

interface LocalePack {
  id: string;
  localeCode: string;
  category: string;
  coveragePct: number;
  status: string;
}

interface Review {
  id: string;
  phraseId: string | null;
  localeCode: string;
  reviewerName: string | null;
  status: string;
  reviewedAt: string | null;
}

interface GlossaryEntry {
  id: string;
  term: string;
  definition: string | null;
  localeCode: string;
  status: string;
}

interface ExportJob {
  id: string;
  localeCode: string;
  format: string;
  status: string;
  fileRef: string | null;
  exportedAt: string | null;
}

interface Summary {
  totalPhrases: number;
  activePhrases: number;
  totalTranslations: number;
  publishedTranslations: number;
  totalLocalePacks: number;
  activeLocalePacks: number;
  pendingReviews: number;
  activeGlossaryTerms: number;
  totalExports: number;
  completedExports: number;
  localesCovered: number;
}

const emptyPhraseForm = { phraseKey: '', category: 'CONSENT', sourceText: '' };
const emptyTranslationForm = { phraseId: '', localeCode: 'hi', translatedText: '' };
const emptyPackForm = { localeCode: 'hi', category: 'CONSENT', coveragePct: '0' };
const emptyReviewForm = { phraseId: '', localeCode: 'hi', reviewerName: '' };
const emptyGlossaryForm = { term: '', definition: '', localeCode: 'en' };
const emptyExportForm = { localeCode: 'hi', format: 'JSON' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'PUBLISHED', 'APPROVED', 'COMPLETED'].includes(upper)) return 'success';
  if (['INACTIVE', 'REJECTED', 'FAILED'].includes(upper)) return 'critical';
  if (['PENDING', 'QUEUED'].includes(upper)) return 'warning';
  if (['DRAFT'].includes(upper)) return 'information';
  return 'neutral';
}

export function ContentI18nWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('phrases');
  const [phrases, setPhrases] = useState<Phrase[]>([]);
  const [translations, setTranslations] = useState<Translation[]>([]);
  const [localePacks, setLocalePacks] = useState<LocalePack[]>([]);
  const [reviews, setReviews] = useState<Review[]>([]);
  const [glossary, setGlossary] = useState<GlossaryEntry[]>([]);
  const [exportsList, setExportsList] = useState<ExportJob[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [phraseForm, setPhraseForm] = useState(emptyPhraseForm);
  const [translationForm, setTranslationForm] = useState(emptyTranslationForm);
  const [packForm, setPackForm] = useState(emptyPackForm);
  const [reviewForm, setReviewForm] = useState(emptyReviewForm);
  const [glossaryForm, setGlossaryForm] = useState(emptyGlossaryForm);
  const [exportForm, setExportForm] = useState(emptyExportForm);

  const load = useCallback(async () => {
    try {
      const [ph, tr, lp, rv, gl, ex, sum] = await Promise.all([
        apiFetch<Phrase[]>('/content-i18n/phrases').catch(() => [] as Phrase[]),
        apiFetch<Translation[]>('/content-i18n/translations').catch(() => [] as Translation[]),
        apiFetch<LocalePack[]>('/content-i18n/locale-packs').catch(() => [] as LocalePack[]),
        apiFetch<Review[]>('/content-i18n/reviews').catch(() => [] as Review[]),
        apiFetch<GlossaryEntry[]>('/content-i18n/glossary').catch(() => [] as GlossaryEntry[]),
        apiFetch<ExportJob[]>('/content-i18n/exports').catch(() => [] as ExportJob[]),
        apiFetch<Summary>('/content-i18n/summary').catch(() => null),
      ]);
      setPhrases(Array.isArray(ph) ? ph : []);
      setTranslations(Array.isArray(tr) ? tr : []);
      setLocalePacks(Array.isArray(lp) ? lp : []);
      setReviews(Array.isArray(rv) ? rv : []);
      setGlossary(Array.isArray(gl) ? gl : []);
      setExportsList(Array.isArray(ex) ? ex : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load translation content workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['contenti18n'], load);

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

  async function createPhrase() {
    const ok = await act('/content-i18n/phrases', 'phrase', {
      phraseKey: phraseForm.phraseKey,
      category: phraseForm.category,
      sourceText: phraseForm.sourceText,
    });
    if (ok) {
      setPhraseForm(emptyPhraseForm);
      setNotice('Phrase created.');
    }
  }

  async function createTranslation() {
    const ok = await act('/content-i18n/translations', 'translation', {
      phraseId: translationForm.phraseId || null,
      localeCode: translationForm.localeCode,
      translatedText: translationForm.translatedText,
    });
    if (ok) {
      setTranslationForm(emptyTranslationForm);
      setNotice('Translation saved.');
    }
  }

  async function createPack() {
    const ok = await act('/content-i18n/locale-packs', 'pack', {
      localeCode: packForm.localeCode,
      category: packForm.category,
      coveragePct: Number(packForm.coveragePct),
    });
    if (ok) {
      setPackForm(emptyPackForm);
      setNotice('Locale pack created.');
    }
  }

  async function createReview() {
    const ok = await act('/content-i18n/reviews', 'review', {
      phraseId: reviewForm.phraseId || null,
      localeCode: reviewForm.localeCode,
      reviewerName: reviewForm.reviewerName || null,
    });
    if (ok) {
      setReviewForm(emptyReviewForm);
      setNotice('Review requested.');
    }
  }

  async function createGlossary() {
    const ok = await act('/content-i18n/glossary', 'glossary', {
      term: glossaryForm.term,
      definition: glossaryForm.definition || null,
      localeCode: glossaryForm.localeCode,
    });
    if (ok) {
      setGlossaryForm(emptyGlossaryForm);
      setNotice('Glossary term added.');
    }
  }

  async function createExport() {
    const ok = await act('/content-i18n/exports', 'export', {
      localeCode: exportForm.localeCode,
      format: exportForm.format,
    });
    if (ok) {
      setExportForm(emptyExportForm);
      setNotice('Export queued.');
    }
  }

  const cards = summary
    ? [
        { label: 'Total phrases', value: String(summary.totalPhrases ?? 0) },
        { label: 'Active phrases', value: String(summary.activePhrases ?? 0) },
        { label: 'Published translations', value: String(summary.publishedTranslations ?? 0) },
        { label: 'Active locale packs', value: String(summary.activeLocalePacks ?? 0) },
        { label: 'Pending reviews', value: String(summary.pendingReviews ?? 0) },
        { label: 'Glossary terms', value: String(summary.activeGlossaryTerms ?? 0) },
        { label: 'Completed exports', value: String(summary.completedExports ?? 0) },
        { label: 'Locales covered', value: String(summary.localesCovered ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Clinical Translation Content')}
        description="Manage clinical, print, consent and patient education phrases, translations, locale packs, reviews, glossary and exports."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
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
            <TabsTrigger value="phrases">Phrases</TabsTrigger>
            <TabsTrigger value="translations">Translations</TabsTrigger>
            <TabsTrigger value="locale-packs">Locale packs</TabsTrigger>
            <TabsTrigger value="reviews">Reviews</TabsTrigger>
            <TabsTrigger value="glossary">Glossary</TabsTrigger>
            <TabsTrigger value="exports">Exports</TabsTrigger>
          </TabsList>

          <TabsContent value="phrases">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Key</TableHead>
                      <TableHead>Category</TableHead>
                      <TableHead>Source text</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {phrases.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No phrases recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {phrases.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.phraseKey}</TableCell>
                        <TableCell>{row.category}</TableCell>
                        <TableCell>{row.sourceText}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="contenti18n:write:content">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `phrase-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/content-i18n/phrases/${row.id}/status`,
                                  `phrase-${row.id}`,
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

              <Can anyOf="contenti18n:write:content">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New phrase</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Phrase key" value={phraseForm.phraseKey} onChange={(e) => setPhraseForm({ ...phraseForm, phraseKey: e.target.value })} />
                      <Select label="Phrase category" value={phraseForm.category} onChange={(e) => setPhraseForm({ ...phraseForm, category: e.target.value })}>
                        {CATEGORIES.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Input label="Source text" value={phraseForm.sourceText} onChange={(e) => setPhraseForm({ ...phraseForm, sourceText: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'phrase' || !phraseForm.phraseKey.trim() || !phraseForm.sourceText.trim()}
                        onClick={() => void createPhrase()}
                      >
                        Create phrase
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="translations">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Locale</TableHead>
                      <TableHead>Phrase</TableHead>
                      <TableHead>Translated text</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {translations.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No translations recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {translations.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.localeCode}</TableCell>
                        <TableCell>{row.phraseId ? row.phraseId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.translatedText}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="contenti18n:approve:content">
                            <Button
                              size="sm"
                              disabled={busy === `tr-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/content-i18n/translations/${row.id}/status`,
                                  `tr-${row.id}`,
                                  { status: row.status === 'PUBLISHED' ? 'DRAFT' : 'PUBLISHED' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'PUBLISHED' ? 'Move to draft' : 'Publish'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="contenti18n:write:content">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New translation</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Translation phrase ID" value={translationForm.phraseId} onChange={(e) => setTranslationForm({ ...translationForm, phraseId: e.target.value })} />
                      <Select label="Translation locale" value={translationForm.localeCode} onChange={(e) => setTranslationForm({ ...translationForm, localeCode: e.target.value })}>
                        {LOCALES.map((l) => (
                          <option key={l} value={l}>
                            {l}
                          </option>
                        ))}
                      </Select>
                      <Input label="Translated text" value={translationForm.translatedText} onChange={(e) => setTranslationForm({ ...translationForm, translatedText: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'translation' || !translationForm.translatedText.trim()}
                        onClick={() => void createTranslation()}
                      >
                        Save translation
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="locale-packs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Locale</TableHead>
                      <TableHead>Category</TableHead>
                      <TableHead>Coverage %</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {localePacks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No locale packs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {localePacks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.localeCode}</TableCell>
                        <TableCell>{row.category}</TableCell>
                        <TableCell>{row.coveragePct}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="contenti18n:write:content">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `pack-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/content-i18n/locale-packs/${row.id}/status`,
                                  `pack-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'DRAFT' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Set draft' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="contenti18n:write:content">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New locale pack</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Select label="Pack locale" value={packForm.localeCode} onChange={(e) => setPackForm({ ...packForm, localeCode: e.target.value })}>
                        {LOCALES.map((l) => (
                          <option key={l} value={l}>
                            {l}
                          </option>
                        ))}
                      </Select>
                      <Select label="Pack category" value={packForm.category} onChange={(e) => setPackForm({ ...packForm, category: e.target.value })}>
                        {CATEGORIES.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Input label="Coverage percent" value={packForm.coveragePct} onChange={(e) => setPackForm({ ...packForm, coveragePct: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'pack'} onClick={() => void createPack()}>
                        Create locale pack
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="reviews">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Locale</TableHead>
                      <TableHead>Phrase</TableHead>
                      <TableHead>Reviewer</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Reviewed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {reviews.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No reviews recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {reviews.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.localeCode}</TableCell>
                        <TableCell>{row.phraseId ? row.phraseId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.reviewerName ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.reviewedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="contenti18n:approve:content">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `rv-${row.id}`}
                                  onClick={() => void act(`/content-i18n/reviews/${row.id}/status`, `rv-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                >
                                  Approve
                                </Button>
                              ) : null}
                              {row.status !== 'REJECTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `rv-${row.id}`}
                                  onClick={() => void act(`/content-i18n/reviews/${row.id}/status`, `rv-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                >
                                  Reject
                                </Button>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="contenti18n:write:content">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Request review</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Review phrase ID" value={reviewForm.phraseId} onChange={(e) => setReviewForm({ ...reviewForm, phraseId: e.target.value })} />
                      <Select label="Review locale" value={reviewForm.localeCode} onChange={(e) => setReviewForm({ ...reviewForm, localeCode: e.target.value })}>
                        {LOCALES.map((l) => (
                          <option key={l} value={l}>
                            {l}
                          </option>
                        ))}
                      </Select>
                      <Input label="Reviewer name" value={reviewForm.reviewerName} onChange={(e) => setReviewForm({ ...reviewForm, reviewerName: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'review'} onClick={() => void createReview()}>
                        Request review
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="glossary">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Term</TableHead>
                      <TableHead>Definition</TableHead>
                      <TableHead>Locale</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {glossary.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No glossary terms recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {glossary.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.term}</TableCell>
                        <TableCell>{row.definition ?? '-'}</TableCell>
                        <TableCell>{row.localeCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="contenti18n:write:content">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `gl-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/content-i18n/glossary/${row.id}/status`,
                                  `gl-${row.id}`,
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

              <Can anyOf="contenti18n:write:content">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New glossary term</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Glossary term" value={glossaryForm.term} onChange={(e) => setGlossaryForm({ ...glossaryForm, term: e.target.value })} />
                      <Select label="Glossary locale" value={glossaryForm.localeCode} onChange={(e) => setGlossaryForm({ ...glossaryForm, localeCode: e.target.value })}>
                        {LOCALES.map((l) => (
                          <option key={l} value={l}>
                            {l}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Textarea
                      aria-label="Glossary definition"
                      rows={2}
                      value={glossaryForm.definition}
                      onChange={(e) => setGlossaryForm({ ...glossaryForm, definition: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'glossary' || !glossaryForm.term.trim()} onClick={() => void createGlossary()}>
                        Add glossary term
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="exports">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Locale</TableHead>
                      <TableHead>Format</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>File reference</TableHead>
                      <TableHead>Exported at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {exportsList.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No exports recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {exportsList.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.localeCode}</TableCell>
                        <TableCell>{row.format}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.fileRef ?? '-'}</TableCell>
                        <TableCell>{row.exportedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="contenti18n:write:content">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'COMPLETED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ex-${row.id}`}
                                  onClick={() => void act(`/content-i18n/exports/${row.id}/status`, `ex-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Mark completed
                                </Button>
                              ) : null}
                              {row.status !== 'FAILED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `ex-${row.id}`}
                                  onClick={() => void act(`/content-i18n/exports/${row.id}/status`, `ex-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                >
                                  Mark failed
                                </Button>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="contenti18n:write:content">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New export</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Select label="Export locale" value={exportForm.localeCode} onChange={(e) => setExportForm({ ...exportForm, localeCode: e.target.value })}>
                      {LOCALES.map((l) => (
                        <option key={l} value={l}>
                          {l}
                        </option>
                      ))}
                    </Select>
                    <Select label="Export format" value={exportForm.format} onChange={(e) => setExportForm({ ...exportForm, format: e.target.value })}>
                      {EXPORT_FORMATS.map((f) => (
                        <option key={f} value={f}>
                          {f}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'export'} onClick={() => void createExport()}>
                      Queue export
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
