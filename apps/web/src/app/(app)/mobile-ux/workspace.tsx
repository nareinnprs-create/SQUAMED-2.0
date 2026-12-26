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

const PUSH_PLATFORMS = ['ANDROID', 'IOS', 'WEB'];

interface PwaConfig {
  id: string;
  appName: string;
  themeColor: string | null;
  manifestUrl: string | null;
  status: string;
}

interface PushToken {
  id: string;
  userId: string | null;
  platform: string;
  tokenRef: string | null;
  status: string;
}

interface MobileSession {
  id: string;
  userId: string | null;
  deviceInfo: string | null;
  status: string;
  startedAt: string | null;
  endedAt: string | null;
}

interface SyncBatch {
  id: string;
  userId: string | null;
  deviceId: string | null;
  recordCount: number;
  status: string;
  syncedAt: string | null;
}

interface Conflict {
  id: string;
  batchId: string | null;
  entityRef: string;
  resolution: string | null;
  status: string;
  resolvedBy: string | null;
  resolvedAt: string | null;
}

interface LocalePack {
  id: string;
  localeCode: string;
  languageName: string;
  coveragePct: number;
  status: string;
}

interface Translation {
  id: string;
  localeCode: string;
  phraseKey: string;
  translatedText: string | null;
  status: string;
}

interface AccessibilityAudit {
  id: string;
  standard: string;
  pageRef: string | null;
  violations: number;
  status: string;
  auditedAt: string | null;
}

interface LowLiteracy {
  id: string;
  topic: string;
  languageCode: string;
  iconMode: boolean;
  status: string;
}

interface DeepLink {
  id: string;
  linkCode: string;
  targetPath: string;
  status: string;
}

interface Summary {
  activePwaConfigs: number;
  activePushTokens: number;
  activeSessions: number;
  queuedSyncBatches: number;
  failedSyncBatches: number;
  openConflicts: number;
  activeLocalePacks: number;
  activeTranslations: number;
  failedAudits: number;
  publishedLowLiteracy: number;
  activeDeepLinks: number;
}

const emptyPwaForm = { appName: '', themeColor: '#0f766e', manifestUrl: '' };
const emptyPushForm = { userId: '', platform: 'ANDROID', tokenRef: '' };
const emptySessionForm = { userId: '', deviceInfo: '' };
const emptySyncForm = { userId: '', deviceId: '', recordCount: '0' };
const emptyConflictForm = { batchId: '', entityRef: '' };
const emptyLocaleForm = { localeCode: 'hi', languageName: '', coveragePct: '0' };
const emptyTranslationForm = { localeCode: 'hi', phraseKey: '', translatedText: '' };
const emptyAuditForm = { standard: 'WCAG_2_2', pageRef: '', violations: '0' };
const emptyLowLiteracyForm = { topic: '', languageCode: 'hi', iconMode: true };
const emptyDeepLinkForm = { linkCode: '', targetPath: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'COMPLETED', 'RESOLVED', 'PASS', 'PUBLISHED'].includes(upper)) return 'success';
  if (['FAILED', 'FAIL', 'REVOKED', 'INACTIVE', 'ENDED'].includes(upper)) return 'critical';
  if (['PENDING', 'OPEN', 'QUEUED', 'DRAFT'].includes(upper)) return 'warning';
  return 'neutral';
}

export function MobileUxWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('pwa');
  const [pwaConfigs, setPwaConfigs] = useState<PwaConfig[]>([]);
  const [pushTokens, setPushTokens] = useState<PushToken[]>([]);
  const [sessions, setSessions] = useState<MobileSession[]>([]);
  const [batches, setBatches] = useState<SyncBatch[]>([]);
  const [conflicts, setConflicts] = useState<Conflict[]>([]);
  const [localePacks, setLocalePacks] = useState<LocalePack[]>([]);
  const [translations, setTranslations] = useState<Translation[]>([]);
  const [audits, setAudits] = useState<AccessibilityAudit[]>([]);
  const [lowLiteracy, setLowLiteracy] = useState<LowLiteracy[]>([]);
  const [deepLinks, setDeepLinks] = useState<DeepLink[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [pwaForm, setPwaForm] = useState(emptyPwaForm);
  const [pushForm, setPushForm] = useState(emptyPushForm);
  const [sessionForm, setSessionForm] = useState(emptySessionForm);
  const [syncForm, setSyncForm] = useState(emptySyncForm);
  const [conflictForm, setConflictForm] = useState(emptyConflictForm);
  const [localeForm, setLocaleForm] = useState(emptyLocaleForm);
  const [translationForm, setTranslationForm] = useState(emptyTranslationForm);
  const [auditForm, setAuditForm] = useState(emptyAuditForm);
  const [lowLiteracyForm, setLowLiteracyForm] = useState(emptyLowLiteracyForm);
  const [deepLinkForm, setDeepLinkForm] = useState(emptyDeepLinkForm);

  const load = useCallback(async () => {
    try {
      const [pwa, push, ses, sync, conf, loc, tr, aud, low, link, sum] = await Promise.all([
        apiFetch<PwaConfig[]>('/mobile-ux/pwa-configs').catch(() => [] as PwaConfig[]),
        apiFetch<PushToken[]>('/mobile-ux/push-tokens').catch(() => [] as PushToken[]),
        apiFetch<MobileSession[]>('/mobile-ux/mobile-sessions').catch(() => [] as MobileSession[]),
        apiFetch<SyncBatch[]>('/mobile-ux/sync-batches').catch(() => [] as SyncBatch[]),
        apiFetch<Conflict[]>('/mobile-ux/conflicts').catch(() => [] as Conflict[]),
        apiFetch<LocalePack[]>('/mobile-ux/locale-packs').catch(() => [] as LocalePack[]),
        apiFetch<Translation[]>('/mobile-ux/translations').catch(() => [] as Translation[]),
        apiFetch<AccessibilityAudit[]>('/mobile-ux/accessibility-audits').catch(() => [] as AccessibilityAudit[]),
        apiFetch<LowLiteracy[]>('/mobile-ux/low-literacy').catch(() => [] as LowLiteracy[]),
        apiFetch<DeepLink[]>('/mobile-ux/deep-links').catch(() => [] as DeepLink[]),
        apiFetch<Summary>('/mobile-ux/summary').catch(() => null),
      ]);
      setPwaConfigs(Array.isArray(pwa) ? pwa : []);
      setPushTokens(Array.isArray(push) ? push : []);
      setSessions(Array.isArray(ses) ? ses : []);
      setBatches(Array.isArray(sync) ? sync : []);
      setConflicts(Array.isArray(conf) ? conf : []);
      setLocalePacks(Array.isArray(loc) ? loc : []);
      setTranslations(Array.isArray(tr) ? tr : []);
      setAudits(Array.isArray(aud) ? aud : []);
      setLowLiteracy(Array.isArray(low) ? low : []);
      setDeepLinks(Array.isArray(link) ? link : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load mobile UX workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['mobileux'], load);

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

  async function createPwa() {
    const ok = await act('/mobile-ux/pwa-configs', 'pwa', {
      appName: pwaForm.appName,
      themeColor: pwaForm.themeColor || null,
      manifestUrl: pwaForm.manifestUrl || null,
    });
    if (ok) {
      setPwaForm(emptyPwaForm);
      setNotice('PWA config saved.');
    }
  }

  async function createPush() {
    const ok = await act('/mobile-ux/push-tokens', 'push', {
      userId: pushForm.userId || null,
      platform: pushForm.platform,
      tokenRef: pushForm.tokenRef || null,
    });
    if (ok) {
      setPushForm(emptyPushForm);
      setNotice('Push token registered.');
    }
  }

  async function createSession() {
    const ok = await act('/mobile-ux/mobile-sessions', 'session', {
      userId: sessionForm.userId || null,
      deviceInfo: sessionForm.deviceInfo || null,
    });
    if (ok) {
      setSessionForm(emptySessionForm);
      setNotice('Mobile session started.');
    }
  }

  async function createSyncBatch() {
    const ok = await act('/mobile-ux/sync-batches', 'sync', {
      userId: syncForm.userId || null,
      deviceId: syncForm.deviceId || null,
      recordCount: Number(syncForm.recordCount) || 0,
    });
    if (ok) {
      setSyncForm(emptySyncForm);
      setNotice('Sync batch queued.');
    }
  }

  async function createConflict() {
    const ok = await act('/mobile-ux/conflicts', 'conflict', {
      batchId: conflictForm.batchId || null,
      entityRef: conflictForm.entityRef,
    });
    if (ok) {
      setConflictForm(emptyConflictForm);
      setNotice('Conflict recorded.');
    }
  }

  async function createLocalePack() {
    const ok = await act('/mobile-ux/locale-packs', 'locale', {
      localeCode: localeForm.localeCode,
      languageName: localeForm.languageName,
      coveragePct: Number(localeForm.coveragePct) || 0,
    });
    if (ok) {
      setLocaleForm(emptyLocaleForm);
      setNotice('Locale pack saved.');
    }
  }

  async function createTranslation() {
    const ok = await act('/mobile-ux/translations', 'translation', {
      localeCode: translationForm.localeCode,
      phraseKey: translationForm.phraseKey,
      translatedText: translationForm.translatedText || null,
    });
    if (ok) {
      setTranslationForm(emptyTranslationForm);
      setNotice('Translation saved.');
    }
  }

  async function createAudit() {
    const ok = await act('/mobile-ux/accessibility-audits', 'audit', {
      standard: auditForm.standard,
      pageRef: auditForm.pageRef || null,
      violations: Number(auditForm.violations) || 0,
    });
    if (ok) {
      setAuditForm(emptyAuditForm);
      setNotice('Accessibility audit scheduled.');
    }
  }

  async function createLowLiteracy() {
    const ok = await act('/mobile-ux/low-literacy', 'low', {
      topic: lowLiteracyForm.topic,
      languageCode: lowLiteracyForm.languageCode,
      iconMode: lowLiteracyForm.iconMode,
    });
    if (ok) {
      setLowLiteracyForm(emptyLowLiteracyForm);
      setNotice('Low-literacy content saved.');
    }
  }

  async function createDeepLink() {
    const ok = await act('/mobile-ux/deep-links', 'link', {
      linkCode: deepLinkForm.linkCode,
      targetPath: deepLinkForm.targetPath,
    });
    if (ok) {
      setDeepLinkForm(emptyDeepLinkForm);
      setNotice('Deep link saved.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active PWA configs', value: String(summary.activePwaConfigs ?? 0) },
        { label: 'Active push tokens', value: String(summary.activePushTokens ?? 0) },
        { label: 'Active sessions', value: String(summary.activeSessions ?? 0) },
        { label: 'Queued sync batches', value: String(summary.queuedSyncBatches ?? 0) },
        { label: 'Open conflicts', value: String(summary.openConflicts ?? 0) },
        { label: 'Active locale packs', value: String(summary.activeLocalePacks ?? 0) },
        { label: 'Active translations', value: String(summary.activeTranslations ?? 0) },
        { label: 'Failed audits', value: String(summary.failedAudits ?? 0) },
        { label: 'Published low literacy', value: String(summary.publishedLowLiteracy ?? 0) },
        { label: 'Active deep links', value: String(summary.activeDeepLinks ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Mobile UX, Offline & Localization')}
        description="PWA config, push tokens, mobile sessions, offline sync and conflicts, locale packs, translations, accessibility audits, low-literacy content and deep links."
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
            <TabsTrigger value="pwa">PWA</TabsTrigger>
            <TabsTrigger value="push">Push</TabsTrigger>
            <TabsTrigger value="sessions">Mobile sessions</TabsTrigger>
            <TabsTrigger value="sync">Sync batches</TabsTrigger>
            <TabsTrigger value="conflicts">Conflicts</TabsTrigger>
            <TabsTrigger value="locales">Locale packs</TabsTrigger>
            <TabsTrigger value="translations">Translations</TabsTrigger>
            <TabsTrigger value="accessibility">Accessibility</TabsTrigger>
            <TabsTrigger value="low-literacy">Low literacy</TabsTrigger>
            <TabsTrigger value="deep-links">Deep links</TabsTrigger>
          </TabsList>

          <TabsContent value="pwa">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>App name</TableHead>
                      <TableHead>Theme color</TableHead>
                      <TableHead>Manifest URL</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {pwaConfigs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No PWA configs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {pwaConfigs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.appName}</TableCell>
                        <TableCell>{row.themeColor ?? '-'}</TableCell>
                        <TableCell>{row.manifestUrl ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="mobileux:write:ux">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `pwa-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/mobile-ux/pwa-configs/${row.id}/status`,
                                  `pwa-${row.id}`,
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

              <Can anyOf="mobileux:write:ux">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New PWA config</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="PWA app name" value={pwaForm.appName} onChange={(e) => setPwaForm({ ...pwaForm, appName: e.target.value })} />
                    <Input label="PWA theme color" value={pwaForm.themeColor} onChange={(e) => setPwaForm({ ...pwaForm, themeColor: e.target.value })} />
                    <Input label="PWA manifest URL" value={pwaForm.manifestUrl} onChange={(e) => setPwaForm({ ...pwaForm, manifestUrl: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'pwa' || !pwaForm.appName.trim()} onClick={() => void createPwa()}>
                      Create PWA config
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="push">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>User</TableHead>
                      <TableHead>Platform</TableHead>
                      <TableHead>Token reference</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {pushTokens.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No push tokens registered.</TableCell>
                      </TableRow>
                    ) : null}
                    {pushTokens.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.platform}</TableCell>
                        <TableCell>{row.tokenRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="mobileux:write:ux">
                            {row.status === 'ACTIVE' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `push-${row.id}`}
                                onClick={() => void act(`/mobile-ux/push-tokens/${row.id}/status`, `push-${row.id}`, { status: 'REVOKED' }, 'PATCH')}
                              >
                                Revoke
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="mobileux:write:ux">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Register push token</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Push user ID" value={pushForm.userId} onChange={(e) => setPushForm({ ...pushForm, userId: e.target.value })} />
                    <Select label="Push platform" value={pushForm.platform} onChange={(e) => setPushForm({ ...pushForm, platform: e.target.value })}>
                      {PUSH_PLATFORMS.map((p) => (
                        <option key={p} value={p}>
                          {p}
                        </option>
                      ))}
                    </Select>
                    <Input label="Push token reference" value={pushForm.tokenRef} onChange={(e) => setPushForm({ ...pushForm, tokenRef: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'push'} onClick={() => void createPush()}>
                      Register push token
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="sessions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>User</TableHead>
                      <TableHead>Device</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Started at</TableHead>
                      <TableHead>Ended at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {sessions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No mobile sessions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {sessions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.deviceInfo ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.startedAt ?? '-'}</TableCell>
                        <TableCell>{row.endedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="mobileux:write:ux">
                            {row.status === 'ACTIVE' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `session-${row.id}`}
                                onClick={() => void act(`/mobile-ux/mobile-sessions/${row.id}/status`, `session-${row.id}`, { status: 'ENDED' }, 'PATCH')}
                              >
                                End session
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="mobileux:write:ux">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Start mobile session</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Session user ID" value={sessionForm.userId} onChange={(e) => setSessionForm({ ...sessionForm, userId: e.target.value })} />
                    <Input label="Session device info" value={sessionForm.deviceInfo} onChange={(e) => setSessionForm({ ...sessionForm, deviceInfo: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'session'} onClick={() => void createSession()}>
                      Start session
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="sync">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>User</TableHead>
                      <TableHead>Device ID</TableHead>
                      <TableHead>Records</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Synced at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {batches.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No sync batches queued.</TableCell>
                      </TableRow>
                    ) : null}
                    {batches.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.deviceId ?? '-'}</TableCell>
                        <TableCell>{row.recordCount}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.syncedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="mobileux:write:ux">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `sync-${row.id}`}
                                    onClick={() => void act(`/mobile-ux/sync-batches/${row.id}/status`, `sync-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete sync
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `sync-${row.id}`}
                                    onClick={() => void act(`/mobile-ux/sync-batches/${row.id}/status`, `sync-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                  >
                                    Fail sync
                                  </Button>
                                </>
                              ) : null}
                              {row.status === 'FAILED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `sync-${row.id}`}
                                  onClick={() => void act(`/mobile-ux/sync-batches/${row.id}/status`, `sync-${row.id}`, { status: 'QUEUED' }, 'PATCH')}
                                >
                                  Requeue sync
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

              <Can anyOf="mobileux:write:ux">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue sync batch</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Sync user ID" value={syncForm.userId} onChange={(e) => setSyncForm({ ...syncForm, userId: e.target.value })} />
                    <Input label="Sync device ID" value={syncForm.deviceId} onChange={(e) => setSyncForm({ ...syncForm, deviceId: e.target.value })} />
                    <Input label="Sync record count" value={syncForm.recordCount} onChange={(e) => setSyncForm({ ...syncForm, recordCount: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'sync'} onClick={() => void createSyncBatch()}>
                      Queue sync batch
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="conflicts">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Batch</TableHead>
                      <TableHead>Entity reference</TableHead>
                      <TableHead>Resolution</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Resolved at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {conflicts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No offline conflicts recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {conflicts.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.batchId ? row.batchId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.entityRef}</TableCell>
                        <TableCell>{row.resolution ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.resolvedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="mobileux:write:ux">
                            {row.status === 'OPEN' ? (
                              <Button
                                size="sm"
                                disabled={busy === `conflict-${row.id}`}
                                onClick={() =>
                                  void act(
                                    `/mobile-ux/conflicts/${row.id}/status`,
                                    `conflict-${row.id}`,
                                    { status: 'RESOLVED', resolution: 'Resolved in console' },
                                    'PATCH',
                                  )
                                }
                              >
                                Resolve conflict
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="mobileux:write:ux">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record conflict</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Conflict batch ID" value={conflictForm.batchId} onChange={(e) => setConflictForm({ ...conflictForm, batchId: e.target.value })} />
                    <Input label="Conflict entity reference" value={conflictForm.entityRef} onChange={(e) => setConflictForm({ ...conflictForm, entityRef: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'conflict' || !conflictForm.entityRef.trim()} onClick={() => void createConflict()}>
                      Record conflict
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="locales">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Locale</TableHead>
                      <TableHead>Language</TableHead>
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
                        <TableCell>{row.languageName}</TableCell>
                        <TableCell>{row.coveragePct}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="mobileux:manage:locale">
                            {row.status === 'DRAFT' ? (
                              <Button
                                size="sm"
                                disabled={busy === `locale-${row.id}`}
                                onClick={() => void act(`/mobile-ux/locale-packs/${row.id}/status`, `locale-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                              >
                                Activate locale
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="mobileux:manage:locale">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New locale pack</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Locale code" value={localeForm.localeCode} onChange={(e) => setLocaleForm({ ...localeForm, localeCode: e.target.value })} />
                    <Input label="Language name" value={localeForm.languageName} onChange={(e) => setLocaleForm({ ...localeForm, languageName: e.target.value })} />
                    <Input label="Coverage percent" value={localeForm.coveragePct} onChange={(e) => setLocaleForm({ ...localeForm, coveragePct: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'locale' || !localeForm.localeCode.trim() || !localeForm.languageName.trim()}
                      onClick={() => void createLocalePack()}
                    >
                      Create locale pack
                    </Button>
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
                      <TableHead>Phrase key</TableHead>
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
                        <TableCell>{row.phraseKey}</TableCell>
                        <TableCell>{row.translatedText ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="mobileux:manage:locale">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `translation-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/mobile-ux/translations/${row.id}/status`,
                                  `translation-${row.id}`,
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

              <Can anyOf="mobileux:manage:locale">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New translation</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Translation locale code" value={translationForm.localeCode} onChange={(e) => setTranslationForm({ ...translationForm, localeCode: e.target.value })} />
                    <Input label="Translation phrase key" value={translationForm.phraseKey} onChange={(e) => setTranslationForm({ ...translationForm, phraseKey: e.target.value })} />
                  </div>
                  <Textarea
                    aria-label="Translated text"
                    rows={2}
                    value={translationForm.translatedText}
                    onChange={(e) => setTranslationForm({ ...translationForm, translatedText: e.target.value })}
                  />
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'translation' || !translationForm.localeCode.trim() || !translationForm.phraseKey.trim()}
                      onClick={() => void createTranslation()}
                    >
                      Create translation
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="accessibility">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Standard</TableHead>
                      <TableHead>Page reference</TableHead>
                      <TableHead>Violations</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Audited at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {audits.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No accessibility audits recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {audits.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.standard}</TableCell>
                        <TableCell>{row.pageRef ?? '-'}</TableCell>
                        <TableCell>{row.violations}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.auditedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="mobileux:write:ux">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `audit-${row.id}`}
                                    onClick={() => void act(`/mobile-ux/accessibility-audits/${row.id}/status`, `audit-${row.id}`, { status: 'PASS' }, 'PATCH')}
                                  >
                                    Mark pass
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `audit-${row.id}`}
                                    onClick={() => void act(`/mobile-ux/accessibility-audits/${row.id}/status`, `audit-${row.id}`, { status: 'FAIL' }, 'PATCH')}
                                  >
                                    Mark fail
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="mobileux:write:ux">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New accessibility audit</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Select label="Audit standard" value={auditForm.standard} onChange={(e) => setAuditForm({ ...auditForm, standard: e.target.value })}>
                      <option value="WCAG_2_2">WCAG_2_2</option>
                    </Select>
                    <Input label="Audit page reference" value={auditForm.pageRef} onChange={(e) => setAuditForm({ ...auditForm, pageRef: e.target.value })} />
                    <Input label="Audit violations" value={auditForm.violations} onChange={(e) => setAuditForm({ ...auditForm, violations: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'audit'} onClick={() => void createAudit()}>
                      Schedule audit
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="low-literacy">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Topic</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Icon mode</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {lowLiteracy.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No low-literacy content recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {lowLiteracy.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.topic}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>{row.iconMode ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="mobileux:write:ux">
                            {row.status === 'DRAFT' ? (
                              <Button
                                size="sm"
                                disabled={busy === `low-${row.id}`}
                                onClick={() => void act(`/mobile-ux/low-literacy/${row.id}/status`, `low-${row.id}`, { status: 'PUBLISHED' }, 'PATCH')}
                              >
                                Publish content
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="mobileux:write:ux">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New low-literacy content</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Low literacy topic" value={lowLiteracyForm.topic} onChange={(e) => setLowLiteracyForm({ ...lowLiteracyForm, topic: e.target.value })} />
                    <Input
                      label="Low literacy language code"
                      value={lowLiteracyForm.languageCode}
                      onChange={(e) => setLowLiteracyForm({ ...lowLiteracyForm, languageCode: e.target.value })}
                    />
                  </div>
                  <label style={{ display: 'flex', gap: 6, alignItems: 'center', margin: '10px 0' }}>
                    <input
                      type="checkbox"
                      checked={lowLiteracyForm.iconMode}
                      onChange={(e) => setLowLiteracyForm({ ...lowLiteracyForm, iconMode: e.target.checked })}
                    />
                    Icon-led mode
                  </label>
                  <Button disabled={busy === 'low' || !lowLiteracyForm.topic.trim() || !lowLiteracyForm.languageCode.trim()} onClick={() => void createLowLiteracy()}>
                    Create low-literacy content
                  </Button>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="deep-links">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Link code</TableHead>
                      <TableHead>Target path</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {deepLinks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No deep links recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {deepLinks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.linkCode}</TableCell>
                        <TableCell>{row.targetPath}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="mobileux:write:ux">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `link-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/mobile-ux/deep-links/${row.id}/status`,
                                  `link-${row.id}`,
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

              <Can anyOf="mobileux:write:ux">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New deep link</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Deep link code" value={deepLinkForm.linkCode} onChange={(e) => setDeepLinkForm({ ...deepLinkForm, linkCode: e.target.value })} />
                    <Input label="Deep link target path" value={deepLinkForm.targetPath} onChange={(e) => setDeepLinkForm({ ...deepLinkForm, targetPath: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'link' || !deepLinkForm.linkCode.trim() || !deepLinkForm.targetPath.trim()} onClick={() => void createDeepLink()}>
                      Create deep link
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
