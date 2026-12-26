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
  setLocale,
  useI18n,
  t,
  type Locale,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const UI_LOCALES: Array<{ value: Locale; label: string }> = [
  { value: 'en', label: 'English' },
  { value: 'hi', label: 'हिन्दी' },
  { value: 'ta', label: 'தமிழ்' },
  { value: 'mr', label: 'मराठी' },
  { value: 'bn', label: 'বাংলা' },
  { value: 'te', label: 'తెలుగు' },
  { value: 'kn', label: 'ಕನ್ನಡ' },
  { value: 'ml', label: 'മലയാളം' },
  { value: 'gu', label: 'ગુજરાતી' },
  { value: 'pa', label: 'ਪੰਜਾਬੀ' },
  { value: 'or', label: 'ଓଡ଼ିଆ' },
  { value: 'as', label: 'অসমীয়া' },
  { value: 'ur', label: 'اردو' },
];

interface LocaleRow {
  id: string;
  localeCode: string;
  languageName: string;
  nativeName: string;
  rtl: boolean;
  coveragePct: number;
  status: string;
}

interface BundleRow {
  id: string;
  localeCode: string;
  namespace: string;
  bundleJson: string | null;
  status: string;
}

interface RuleRow {
  id: string;
  ruleCode: string;
  standard: string;
  description: string | null;
  status: string;
}

interface FixRow {
  id: string;
  pageRef: string;
  issue: string | null;
  fixSummary: string | null;
  status: string;
  fixedBy: string | null;
  fixedAt: string | null;
}

interface LowLiteracyRow {
  id: string;
  topic: string;
  localeCode: string;
  iconMode: boolean;
  audioRef: string | null;
  status: string;
}

interface PrefRow {
  id: string;
  userId: string | null;
  localeCode: string;
  status: string;
}

interface Summary {
  totalLocales: number;
  activeLocales: number;
  draftLocales: number;
  publishedBundles: number;
  activeRules: number;
  pendingFixes: number;
  publishedLowLiteracy: number;
  activeLanguagePrefs: number;
}

const emptyLocaleForm = { localeCode: '', languageName: '', nativeName: '', rtl: false, coveragePct: '0' };
const emptyBundleForm = { localeCode: 'en', namespace: '', bundleJson: '' };
const emptyRuleForm = { ruleCode: '', standard: 'WCAG_2_2', description: '' };
const emptyFixForm = { pageRef: '', issue: '', fixSummary: '' };
const emptyLowLiteracyForm = { topic: '', localeCode: 'en', iconMode: true, audioRef: '' };
const emptyPrefForm = { userId: '', localeCode: 'en' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'PUBLISHED', 'VERIFIED', 'FIXED'].includes(upper)) return 'success';
  if (['INACTIVE'].includes(upper)) return 'critical';
  if (['PENDING', 'DRAFT'].includes(upper)) return 'warning';
  return 'neutral';
}

export function LocalePlusWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const { locale } = useI18n();
  const [tab, setTab] = useState('locales');
  const [locales, setLocales] = useState<LocaleRow[]>([]);
  const [bundles, setBundles] = useState<BundleRow[]>([]);
  const [rules, setRules] = useState<RuleRow[]>([]);
  const [fixes, setFixes] = useState<FixRow[]>([]);
  const [lowLiteracy, setLowLiteracy] = useState<LowLiteracyRow[]>([]);
  const [prefs, setPrefs] = useState<PrefRow[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [localeForm, setLocaleForm] = useState(emptyLocaleForm);
  const [bundleForm, setBundleForm] = useState(emptyBundleForm);
  const [ruleForm, setRuleForm] = useState(emptyRuleForm);
  const [fixForm, setFixForm] = useState(emptyFixForm);
  const [lowLiteracyForm, setLowLiteracyForm] = useState(emptyLowLiteracyForm);
  const [prefForm, setPrefForm] = useState(emptyPrefForm);

  const load = useCallback(async () => {
    try {
      const [loc, bun, rul, fix, low, prf, sum] = await Promise.all([
        apiFetch<LocaleRow[]>('/locales-plus/locales').catch(() => [] as LocaleRow[]),
        apiFetch<BundleRow[]>('/locales-plus/bundles').catch(() => [] as BundleRow[]),
        apiFetch<RuleRow[]>('/locales-plus/a11y-rules').catch(() => [] as RuleRow[]),
        apiFetch<FixRow[]>('/locales-plus/a11y-fixes').catch(() => [] as FixRow[]),
        apiFetch<LowLiteracyRow[]>('/locales-plus/low-literacy').catch(() => [] as LowLiteracyRow[]),
        apiFetch<PrefRow[]>('/locales-plus/language-prefs').catch(() => [] as PrefRow[]),
        apiFetch<Summary>('/locales-plus/summary').catch(() => null),
      ]);
      setLocales(Array.isArray(loc) ? loc : []);
      setBundles(Array.isArray(bun) ? bun : []);
      setRules(Array.isArray(rul) ? rul : []);
      setFixes(Array.isArray(fix) ? fix : []);
      setLowLiteracy(Array.isArray(low) ? low : []);
      setPrefs(Array.isArray(prf) ? prf : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load locales workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['localeplus'], load);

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

  async function createLocale() {
    const ok = await act('/locales-plus/locales', 'locale', {
      localeCode: localeForm.localeCode,
      languageName: localeForm.languageName,
      nativeName: localeForm.nativeName,
      rtl: localeForm.rtl,
      coveragePct: Number(localeForm.coveragePct || 0),
    });
    if (ok) {
      setLocaleForm(emptyLocaleForm);
      setNotice('Locale saved.');
    }
  }

  async function createBundle() {
    const ok = await act('/locales-plus/bundles', 'bundle', {
      localeCode: bundleForm.localeCode,
      namespace: bundleForm.namespace,
      bundleJson: bundleForm.bundleJson || null,
    });
    if (ok) {
      setBundleForm(emptyBundleForm);
      setNotice('Translation bundle saved.');
    }
  }

  async function createRule() {
    const ok = await act('/locales-plus/a11y-rules', 'rule', {
      ruleCode: ruleForm.ruleCode,
      standard: ruleForm.standard,
      description: ruleForm.description || null,
    });
    if (ok) {
      setRuleForm(emptyRuleForm);
      setNotice('Accessibility rule saved.');
    }
  }

  async function createFix() {
    const ok = await act('/locales-plus/a11y-fixes', 'fix', {
      pageRef: fixForm.pageRef,
      issue: fixForm.issue || null,
      fixSummary: fixForm.fixSummary || null,
    });
    if (ok) {
      setFixForm(emptyFixForm);
      setNotice('Accessibility fix saved.');
    }
  }

  async function createLowLiteracy() {
    const ok = await act('/locales-plus/low-literacy', 'low', {
      topic: lowLiteracyForm.topic,
      localeCode: lowLiteracyForm.localeCode,
      iconMode: lowLiteracyForm.iconMode,
      audioRef: lowLiteracyForm.audioRef || null,
    });
    if (ok) {
      setLowLiteracyForm(emptyLowLiteracyForm);
      setNotice('Low-literacy asset saved.');
    }
  }

  async function createPref() {
    const ok = await act('/locales-plus/language-prefs', 'pref', {
      userId: prefForm.userId || null,
      localeCode: prefForm.localeCode,
    });
    if (ok) {
      setPrefForm(emptyPrefForm);
      setNotice('Language preference saved.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active locales', value: String(summary.activeLocales ?? 0) },
        { label: 'Published bundles', value: String(summary.publishedBundles ?? 0) },
        { label: 'Active a11y rules', value: String(summary.activeRules ?? 0) },
        { label: 'Pending a11y fixes', value: String(summary.pendingFixes ?? 0) },
        { label: 'Published low-literacy assets', value: String(summary.publishedLowLiteracy ?? 0) },
        { label: 'Active language prefs', value: String(summary.activeLanguagePrefs ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Locales & Accessibility')}
        description="Locale registry, translation bundles, WCAG 2.2 accessibility content, low-literacy assets and language preferences."
        actions={
          <div style={{ display: 'flex', gap: 10, alignItems: 'flex-end', flexWrap: 'wrap' }}>
            <div style={{ width: 180 }}>
              <Select
                label="Interface language"
                value={locale}
                onChange={(e) => setLocale(e.target.value as Locale)}
              >
                {UI_LOCALES.map((option) => (
                  <option key={option.value} value={option.value}>
                    {option.label}
                  </option>
                ))}
              </Select>
            </div>
            <Button variant="outline" size="sm" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
          </div>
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
            <TabsTrigger value="locales">Locales</TabsTrigger>
            <TabsTrigger value="bundles">Translation bundles</TabsTrigger>
            <TabsTrigger value="rules">A11y rules</TabsTrigger>
            <TabsTrigger value="fixes">A11y fixes</TabsTrigger>
            <TabsTrigger value="lowLiteracy">Low literacy</TabsTrigger>
            <TabsTrigger value="prefs">Language prefs</TabsTrigger>
          </TabsList>

          <TabsContent value="locales">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Native name</TableHead>
                      <TableHead>RTL</TableHead>
                      <TableHead>Coverage %</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {locales.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No locales registered.</TableCell>
                      </TableRow>
                    ) : null}
                    {locales.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.localeCode}</TableCell>
                        <TableCell>{row.languageName}</TableCell>
                        <TableCell>{row.nativeName}</TableCell>
                        <TableCell>{row.rtl ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{row.coveragePct}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="localeplus:write:locale">
                            {row.status === 'DRAFT' ? (
                              <Button
                                size="sm"
                                disabled={busy === `locale-${row.id}`}
                                onClick={() =>
                                  void act(`/locales-plus/locales/${row.id}/status`, `locale-${row.id}`, { status: 'ACTIVE' }, 'PATCH')
                                }
                              >
                                Activate locale
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `locale-${row.id}`}
                                onClick={() =>
                                  void act(`/locales-plus/locales/${row.id}/status`, `locale-${row.id}`, { status: 'DRAFT' }, 'PATCH')
                                }
                              >
                                Deactivate locale
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="localeplus:write:locale">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add locale</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Locale code" value={localeForm.localeCode} onChange={(e) => setLocaleForm({ ...localeForm, localeCode: e.target.value })} />
                      <Input label="Language name" value={localeForm.languageName} onChange={(e) => setLocaleForm({ ...localeForm, languageName: e.target.value })} />
                      <Input label="Native name" value={localeForm.nativeName} onChange={(e) => setLocaleForm({ ...localeForm, nativeName: e.target.value })} />
                      <Input label="Coverage percent" value={localeForm.coveragePct} onChange={(e) => setLocaleForm({ ...localeForm, coveragePct: e.target.value })} />
                    </div>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input
                        type="checkbox"
                        checked={localeForm.rtl}
                        onChange={(e) => setLocaleForm({ ...localeForm, rtl: e.target.checked })}
                      />
                      Right-to-left
                    </label>
                    <div>
                      <Button
                        disabled={
                          busy === 'locale' ||
                          !localeForm.localeCode.trim() ||
                          !localeForm.languageName.trim() ||
                          !localeForm.nativeName.trim()
                        }
                        onClick={() => void createLocale()}
                      >
                        Create locale
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="bundles">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Locale</TableHead>
                      <TableHead>Namespace</TableHead>
                      <TableHead>Bundle JSON</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {bundles.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No translation bundles.</TableCell>
                      </TableRow>
                    ) : null}
                    {bundles.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.localeCode}</TableCell>
                        <TableCell>{row.namespace}</TableCell>
                        <TableCell>{row.bundleJson ? row.bundleJson.slice(0, 60) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="localeplus:manage:bundle">
                            {row.status === 'DRAFT' ? (
                              <Button
                                size="sm"
                                disabled={busy === `bundle-${row.id}`}
                                onClick={() =>
                                  void act(`/locales-plus/bundles/${row.id}/status`, `bundle-${row.id}`, { status: 'PUBLISHED' }, 'PATCH')
                                }
                              >
                                Publish bundle
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `bundle-${row.id}`}
                                onClick={() =>
                                  void act(`/locales-plus/bundles/${row.id}/status`, `bundle-${row.id}`, { status: 'DRAFT' }, 'PATCH')
                                }
                              >
                                Unpublish bundle
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="localeplus:manage:bundle">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add translation bundle</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Bundle locale" value={bundleForm.localeCode} onChange={(e) => setBundleForm({ ...bundleForm, localeCode: e.target.value })} />
                      <Input label="Bundle namespace" value={bundleForm.namespace} onChange={(e) => setBundleForm({ ...bundleForm, namespace: e.target.value })} />
                    </div>
                    <Textarea label="Bundle JSON" value={bundleForm.bundleJson} onChange={(e) => setBundleForm({ ...bundleForm, bundleJson: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'bundle' || !bundleForm.localeCode.trim() || !bundleForm.namespace.trim()}
                        onClick={() => void createBundle()}
                      >
                        Create bundle
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="rules">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Rule code</TableHead>
                      <TableHead>Standard</TableHead>
                      <TableHead>Description</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {rules.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No accessibility rules.</TableCell>
                      </TableRow>
                    ) : null}
                    {rules.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.ruleCode}</TableCell>
                        <TableCell>{row.standard}</TableCell>
                        <TableCell>{row.description ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="localeplus:write:locale">
                            {row.status === 'ACTIVE' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `rule-${row.id}`}
                                onClick={() =>
                                  void act(`/locales-plus/a11y-rules/${row.id}/status`, `rule-${row.id}`, { status: 'INACTIVE' }, 'PATCH')
                                }
                              >
                                Deactivate rule
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                disabled={busy === `rule-${row.id}`}
                                onClick={() =>
                                  void act(`/locales-plus/a11y-rules/${row.id}/status`, `rule-${row.id}`, { status: 'ACTIVE' }, 'PATCH')
                                }
                              >
                                Activate rule
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="localeplus:write:locale">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add accessibility rule</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Rule code" value={ruleForm.ruleCode} onChange={(e) => setRuleForm({ ...ruleForm, ruleCode: e.target.value })} />
                      <Input label="Standard" value={ruleForm.standard} onChange={(e) => setRuleForm({ ...ruleForm, standard: e.target.value })} />
                    </div>
                    <Input label="Rule description" value={ruleForm.description} onChange={(e) => setRuleForm({ ...ruleForm, description: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'rule' || !ruleForm.ruleCode.trim()} onClick={() => void createRule()}>
                        Create a11y rule
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="fixes">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Page</TableHead>
                      <TableHead>Issue</TableHead>
                      <TableHead>Fix summary</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Fixed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {fixes.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No accessibility fixes.</TableCell>
                      </TableRow>
                    ) : null}
                    {fixes.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.pageRef}</TableCell>
                        <TableCell>{row.issue ?? '-'}</TableCell>
                        <TableCell>{row.fixSummary ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.fixedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="localeplus:write:locale">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `fix-${row.id}`}
                                  onClick={() =>
                                    void act(`/locales-plus/a11y-fixes/${row.id}/status`, `fix-${row.id}`, { status: 'FIXED' }, 'PATCH')
                                  }
                                >
                                  Mark fixed
                                </Button>
                              ) : null}
                              {row.status === 'FIXED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `fix-${row.id}`}
                                  onClick={() =>
                                    void act(`/locales-plus/a11y-fixes/${row.id}/status`, `fix-${row.id}`, { status: 'VERIFIED' }, 'PATCH')
                                  }
                                >
                                  Verify fix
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

              <Can anyOf="localeplus:write:locale">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add accessibility fix</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Fix page reference" value={fixForm.pageRef} onChange={(e) => setFixForm({ ...fixForm, pageRef: e.target.value })} />
                      <Input label="Fix issue" value={fixForm.issue} onChange={(e) => setFixForm({ ...fixForm, issue: e.target.value })} />
                      <Input label="Fix summary" value={fixForm.fixSummary} onChange={(e) => setFixForm({ ...fixForm, fixSummary: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'fix' || !fixForm.pageRef.trim()} onClick={() => void createFix()}>
                        Create a11y fix
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="lowLiteracy">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Topic</TableHead>
                      <TableHead>Locale</TableHead>
                      <TableHead>Icon mode</TableHead>
                      <TableHead>Audio ref</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {lowLiteracy.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No low-literacy assets.</TableCell>
                      </TableRow>
                    ) : null}
                    {lowLiteracy.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.topic}</TableCell>
                        <TableCell>{row.localeCode}</TableCell>
                        <TableCell>{row.iconMode ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{row.audioRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="localeplus:write:locale">
                            {row.status === 'DRAFT' ? (
                              <Button
                                size="sm"
                                disabled={busy === `low-${row.id}`}
                                onClick={() =>
                                  void act(`/locales-plus/low-literacy/${row.id}/status`, `low-${row.id}`, { status: 'PUBLISHED' }, 'PATCH')
                                }
                              >
                                Publish asset
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `low-${row.id}`}
                                onClick={() =>
                                  void act(`/locales-plus/low-literacy/${row.id}/status`, `low-${row.id}`, { status: 'DRAFT' }, 'PATCH')
                                }
                              >
                                Unpublish asset
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="localeplus:write:locale">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add low-literacy asset</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Asset topic" value={lowLiteracyForm.topic} onChange={(e) => setLowLiteracyForm({ ...lowLiteracyForm, topic: e.target.value })} />
                      <Input label="Asset locale" value={lowLiteracyForm.localeCode} onChange={(e) => setLowLiteracyForm({ ...lowLiteracyForm, localeCode: e.target.value })} />
                      <Input label="Audio reference" value={lowLiteracyForm.audioRef} onChange={(e) => setLowLiteracyForm({ ...lowLiteracyForm, audioRef: e.target.value })} />
                    </div>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input
                        type="checkbox"
                        checked={lowLiteracyForm.iconMode}
                        onChange={(e) => setLowLiteracyForm({ ...lowLiteracyForm, iconMode: e.target.checked })}
                      />
                      Icon mode
                    </label>
                    <div>
                      <Button
                        disabled={busy === 'low' || !lowLiteracyForm.topic.trim() || !lowLiteracyForm.localeCode.trim()}
                        onClick={() => void createLowLiteracy()}
                      >
                        Create low-literacy asset
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="prefs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>User</TableHead>
                      <TableHead>Locale</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {prefs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No language preferences.</TableCell>
                      </TableRow>
                    ) : null}
                    {prefs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : 'Default'}</TableCell>
                        <TableCell>{row.localeCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="localeplus:write:locale">
                            {row.status === 'ACTIVE' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `pref-${row.id}`}
                                onClick={() =>
                                  void act(`/locales-plus/language-prefs/${row.id}/status`, `pref-${row.id}`, { status: 'INACTIVE' }, 'PATCH')
                                }
                              >
                                Deactivate preference
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                disabled={busy === `pref-${row.id}`}
                                onClick={() =>
                                  void act(`/locales-plus/language-prefs/${row.id}/status`, `pref-${row.id}`, { status: 'ACTIVE' }, 'PATCH')
                                }
                              >
                                Activate preference
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="localeplus:write:locale">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add language preference</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Preference user ID" value={prefForm.userId} onChange={(e) => setPrefForm({ ...prefForm, userId: e.target.value })} />
                    <Input label="Preference locale" value={prefForm.localeCode} onChange={(e) => setPrefForm({ ...prefForm, localeCode: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'pref' || !prefForm.localeCode.trim()} onClick={() => void createPref()}>
                      Create language preference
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
