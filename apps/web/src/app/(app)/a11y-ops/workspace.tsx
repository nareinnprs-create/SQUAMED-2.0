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

const ISSUE_SEVERITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];

interface Preference {
  id: string;
  userId: string | null;
  fontScale: number;
  highContrast: boolean;
  reduceMotion: boolean;
  keyboardOnly: boolean;
  status: string;
}

interface Issue {
  id: string;
  pageRef: string;
  ruleCode: string;
  severity: string;
  description: string | null;
  status: string;
  fixedBy: string | null;
  fixedAt: string | null;
}

interface Shortcut {
  id: string;
  shortcutCode: string;
  keys: string;
  actionLabel: string;
  routePath: string | null;
  roleScope: string | null;
  status: string;
}

interface FocusRule {
  id: string;
  pageRef: string;
  selector: string;
  orderIndex: number;
  status: string;
}

interface SrLabel {
  id: string;
  pageRef: string;
  elementSelector: string;
  ariaLabel: string;
  status: string;
}

interface ContrastTheme {
  id: string;
  themeCode: string;
  foreground: string;
  background: string;
  ratio: number | null;
  status: string;
}

interface Summary {
  activePreferences: number;
  openIssues: number;
  fixedIssues: number;
  verifiedIssues: number;
  activeShortcuts: number;
  activeFocusRules: number;
  activeSrLabels: number;
  activeThemes: number;
}

const emptyPrefForm = {
  userId: '',
  fontScale: '1',
  highContrast: false,
  reduceMotion: false,
  keyboardOnly: false,
};
const emptyIssueForm = { pageRef: '', ruleCode: '', severity: 'MEDIUM', description: '' };
const emptyShortcutForm = { shortcutCode: '', keys: '', actionLabel: '', routePath: '', roleScope: '' };
const emptyFocusForm = { pageRef: '', selector: '', orderIndex: '0' };
const emptySrForm = { pageRef: '', elementSelector: '', ariaLabel: '' };
const emptyThemeForm = { themeCode: '', foreground: '', background: '', ratio: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'FIXED', 'VERIFIED'].includes(upper)) return 'success';
  if (['INACTIVE'].includes(upper)) return 'neutral';
  if (['OPEN'].includes(upper)) return 'warning';
  return 'neutral';
}

function boolLabel(value: boolean): string {
  return value ? 'Yes' : 'No';
}

export function A11yOpsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('preferences');
  const [preferences, setPreferences] = useState<Preference[]>([]);
  const [issues, setIssues] = useState<Issue[]>([]);
  const [shortcuts, setShortcuts] = useState<Shortcut[]>([]);
  const [focusRules, setFocusRules] = useState<FocusRule[]>([]);
  const [srLabels, setSrLabels] = useState<SrLabel[]>([]);
  const [themes, setThemes] = useState<ContrastTheme[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [prefForm, setPrefForm] = useState(emptyPrefForm);
  const [issueForm, setIssueForm] = useState(emptyIssueForm);
  const [shortcutForm, setShortcutForm] = useState(emptyShortcutForm);
  const [focusForm, setFocusForm] = useState(emptyFocusForm);
  const [srForm, setSrForm] = useState(emptySrForm);
  const [themeForm, setThemeForm] = useState(emptyThemeForm);

  const load = useCallback(async () => {
    try {
      const [pref, iss, sc, fr, sr, th, sum] = await Promise.all([
        apiFetch<Preference[]>('/a11y-ops/preferences').catch(() => [] as Preference[]),
        apiFetch<Issue[]>('/a11y-ops/issues').catch(() => [] as Issue[]),
        apiFetch<Shortcut[]>('/a11y-ops/shortcuts').catch(() => [] as Shortcut[]),
        apiFetch<FocusRule[]>('/a11y-ops/focus-rules').catch(() => [] as FocusRule[]),
        apiFetch<SrLabel[]>('/a11y-ops/sr-labels').catch(() => [] as SrLabel[]),
        apiFetch<ContrastTheme[]>('/a11y-ops/themes').catch(() => [] as ContrastTheme[]),
        apiFetch<Summary>('/a11y-ops/summary').catch(() => null),
      ]);
      setPreferences(Array.isArray(pref) ? pref : []);
      setIssues(Array.isArray(iss) ? iss : []);
      setShortcuts(Array.isArray(sc) ? sc : []);
      setFocusRules(Array.isArray(fr) ? fr : []);
      setSrLabels(Array.isArray(sr) ? sr : []);
      setThemes(Array.isArray(th) ? th : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load accessibility workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['a11yops'], load);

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

  async function savePreference() {
    const ok = await act('/a11y-ops/preferences', 'pref', {
      userId: prefForm.userId.trim() || null,
      fontScale: Number(prefForm.fontScale),
      highContrast: prefForm.highContrast,
      reduceMotion: prefForm.reduceMotion,
      keyboardOnly: prefForm.keyboardOnly,
    });
    if (ok) setNotice('Accessibility preference saved.');
  }

  async function createIssue() {
    const ok = await act('/a11y-ops/issues', 'issue', {
      pageRef: issueForm.pageRef,
      ruleCode: issueForm.ruleCode,
      severity: issueForm.severity,
      description: issueForm.description || null,
    });
    if (ok) {
      setIssueForm(emptyIssueForm);
      setNotice('Accessibility issue recorded.');
    }
  }

  async function createShortcut() {
    const ok = await act('/a11y-ops/shortcuts', 'shortcut', {
      shortcutCode: shortcutForm.shortcutCode,
      keys: shortcutForm.keys,
      actionLabel: shortcutForm.actionLabel,
      routePath: shortcutForm.routePath || null,
      roleScope: shortcutForm.roleScope || null,
    });
    if (ok) {
      setShortcutForm(emptyShortcutForm);
      setNotice('Keyboard shortcut saved.');
    }
  }

  async function createFocusRule() {
    const ok = await act('/a11y-ops/focus-rules', 'focus', {
      pageRef: focusForm.pageRef,
      selector: focusForm.selector,
      orderIndex: Number(focusForm.orderIndex),
    });
    if (ok) {
      setFocusForm(emptyFocusForm);
      setNotice('Focus order rule saved.');
    }
  }

  async function createSrLabel() {
    const ok = await act('/a11y-ops/sr-labels', 'sr', {
      pageRef: srForm.pageRef,
      elementSelector: srForm.elementSelector,
      ariaLabel: srForm.ariaLabel,
    });
    if (ok) {
      setSrForm(emptySrForm);
      setNotice('Screen reader label saved.');
    }
  }

  async function createTheme() {
    const ok = await act('/a11y-ops/themes', 'theme', {
      themeCode: themeForm.themeCode,
      foreground: themeForm.foreground,
      background: themeForm.background,
      ratio: themeForm.ratio.trim() ? Number(themeForm.ratio) : null,
    });
    if (ok) {
      setThemeForm(emptyThemeForm);
      setNotice('Contrast theme saved.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active preferences', value: String(summary.activePreferences ?? 0) },
        { label: 'Open issues', value: String(summary.openIssues ?? 0) },
        { label: 'Fixed issues', value: String(summary.fixedIssues ?? 0) },
        { label: 'Verified issues', value: String(summary.verifiedIssues ?? 0) },
        { label: 'Active shortcuts', value: String(summary.activeShortcuts ?? 0) },
        { label: 'Active focus rules', value: String(summary.activeFocusRules ?? 0) },
        { label: 'Active SR labels', value: String(summary.activeSrLabels ?? 0) },
        { label: 'Active contrast themes', value: String(summary.activeThemes ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Accessibility & Inclusive UX')}
        description="Accessibility preferences, WCAG audit issues, keyboard shortcuts, focus order, screen reader labels and contrast themes."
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
            <TabsTrigger value="preferences">Preferences</TabsTrigger>
            <TabsTrigger value="issues">Issues</TabsTrigger>
            <TabsTrigger value="shortcuts">Shortcuts</TabsTrigger>
            <TabsTrigger value="focus-rules">Focus rules</TabsTrigger>
            <TabsTrigger value="sr-labels">Screen reader labels</TabsTrigger>
            <TabsTrigger value="themes">Contrast themes</TabsTrigger>
          </TabsList>

          <TabsContent value="preferences">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>User</TableHead>
                      <TableHead>Font scale</TableHead>
                      <TableHead>High contrast</TableHead>
                      <TableHead>Reduce motion</TableHead>
                      <TableHead>Keyboard only</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {preferences.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No accessibility preferences recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {preferences.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : 'Default'}</TableCell>
                        <TableCell>{row.fontScale}</TableCell>
                        <TableCell>{boolLabel(row.highContrast)}</TableCell>
                        <TableCell>{boolLabel(row.reduceMotion)}</TableCell>
                        <TableCell>{boolLabel(row.keyboardOnly)}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="a11yops:write:a11y">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `pref-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/a11y-ops/preferences/${row.id}/status`,
                                  `pref-${row.id}`,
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

              <Can anyOf="a11yops:write:a11y">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Save preference</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Preference user ID" value={prefForm.userId} onChange={(e) => setPrefForm({ ...prefForm, userId: e.target.value })} />
                      <Input label="Font scale" value={prefForm.fontScale} onChange={(e) => setPrefForm({ ...prefForm, fontScale: e.target.value })} />
                    </div>
                    <div style={{ display: 'flex', gap: 16, flexWrap: 'wrap' }}>
                      <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                        <input
                          type="checkbox"
                          checked={prefForm.highContrast}
                          onChange={(e) => setPrefForm({ ...prefForm, highContrast: e.target.checked })}
                        />
                        High contrast
                      </label>
                      <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                        <input
                          type="checkbox"
                          checked={prefForm.reduceMotion}
                          onChange={(e) => setPrefForm({ ...prefForm, reduceMotion: e.target.checked })}
                        />
                        Reduce motion
                      </label>
                      <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                        <input
                          type="checkbox"
                          checked={prefForm.keyboardOnly}
                          onChange={(e) => setPrefForm({ ...prefForm, keyboardOnly: e.target.checked })}
                        />
                        Keyboard only
                      </label>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'pref' || !prefForm.fontScale.trim() || Number.isNaN(Number(prefForm.fontScale))}
                        onClick={() => void savePreference()}
                      >
                        Save preference
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="issues">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Page</TableHead>
                      <TableHead>Rule</TableHead>
                      <TableHead>Severity</TableHead>
                      <TableHead>Description</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Fixed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {issues.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No accessibility issues recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {issues.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.pageRef}</TableCell>
                        <TableCell>{row.ruleCode}</TableCell>
                        <TableCell>{row.severity}</TableCell>
                        <TableCell>{row.description ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.fixedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="a11yops:manage:audit">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `issue-${row.id}`}
                                  onClick={() => void act(`/a11y-ops/issues/${row.id}/status`, `issue-${row.id}`, { status: 'FIXED' }, 'PATCH')}
                                >
                                  Mark fixed
                                </Button>
                              ) : null}
                              {row.status === 'FIXED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `issue-${row.id}`}
                                  onClick={() => void act(`/a11y-ops/issues/${row.id}/status`, `issue-${row.id}`, { status: 'VERIFIED' }, 'PATCH')}
                                >
                                  Verify
                                </Button>
                              ) : null}
                              {row.status !== 'OPEN' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `issue-${row.id}`}
                                  onClick={() => void act(`/a11y-ops/issues/${row.id}/status`, `issue-${row.id}`, { status: 'OPEN' }, 'PATCH')}
                                >
                                  Reopen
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

              <Can anyOf="a11yops:manage:audit">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record issue</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Issue page reference" value={issueForm.pageRef} onChange={(e) => setIssueForm({ ...issueForm, pageRef: e.target.value })} />
                      <Input label="Issue rule code" value={issueForm.ruleCode} onChange={(e) => setIssueForm({ ...issueForm, ruleCode: e.target.value })} />
                      <Select label="Issue severity" value={issueForm.severity} onChange={(e) => setIssueForm({ ...issueForm, severity: e.target.value })}>
                        {ISSUE_SEVERITIES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Textarea
                      aria-label="Issue description"
                      rows={2}
                      value={issueForm.description}
                      onChange={(e) => setIssueForm({ ...issueForm, description: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'issue' || !issueForm.pageRef.trim() || !issueForm.ruleCode.trim()}
                        onClick={() => void createIssue()}
                      >
                        Create issue
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="shortcuts">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Keys</TableHead>
                      <TableHead>Action</TableHead>
                      <TableHead>Route</TableHead>
                      <TableHead>Role scope</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {shortcuts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No keyboard shortcuts configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {shortcuts.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.shortcutCode}</TableCell>
                        <TableCell>{row.keys}</TableCell>
                        <TableCell>{row.actionLabel}</TableCell>
                        <TableCell>{row.routePath ?? '-'}</TableCell>
                        <TableCell>{row.roleScope ?? 'All'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="a11yops:write:a11y">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `shortcut-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/a11y-ops/shortcuts/${row.id}/status`,
                                  `shortcut-${row.id}`,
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

              <Can anyOf="a11yops:write:a11y">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add shortcut</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Shortcut code" value={shortcutForm.shortcutCode} onChange={(e) => setShortcutForm({ ...shortcutForm, shortcutCode: e.target.value })} />
                      <Input label="Shortcut keys" value={shortcutForm.keys} onChange={(e) => setShortcutForm({ ...shortcutForm, keys: e.target.value })} />
                      <Input label="Shortcut action" value={shortcutForm.actionLabel} onChange={(e) => setShortcutForm({ ...shortcutForm, actionLabel: e.target.value })} />
                      <Input label="Shortcut route" value={shortcutForm.routePath} onChange={(e) => setShortcutForm({ ...shortcutForm, routePath: e.target.value })} />
                      <Input label="Shortcut role scope" value={shortcutForm.roleScope} onChange={(e) => setShortcutForm({ ...shortcutForm, roleScope: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'shortcut' ||
                          !shortcutForm.shortcutCode.trim() ||
                          !shortcutForm.keys.trim() ||
                          !shortcutForm.actionLabel.trim()
                        }
                        onClick={() => void createShortcut()}
                      >
                        Create shortcut
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="focus-rules">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Page</TableHead>
                      <TableHead>Selector</TableHead>
                      <TableHead>Order</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {focusRules.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No focus order rules configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {focusRules.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.pageRef}</TableCell>
                        <TableCell>{row.selector}</TableCell>
                        <TableCell>{row.orderIndex}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="a11yops:write:a11y">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `focus-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/a11y-ops/focus-rules/${row.id}/status`,
                                  `focus-${row.id}`,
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

              <Can anyOf="a11yops:write:a11y">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add focus rule</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Focus page reference" value={focusForm.pageRef} onChange={(e) => setFocusForm({ ...focusForm, pageRef: e.target.value })} />
                      <Input label="Focus selector" value={focusForm.selector} onChange={(e) => setFocusForm({ ...focusForm, selector: e.target.value })} />
                      <Input label="Focus order index" value={focusForm.orderIndex} onChange={(e) => setFocusForm({ ...focusForm, orderIndex: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'focus' ||
                          !focusForm.pageRef.trim() ||
                          !focusForm.selector.trim() ||
                          !focusForm.orderIndex.trim()
                        }
                        onClick={() => void createFocusRule()}
                      >
                        Add focus rule
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="sr-labels">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Page</TableHead>
                      <TableHead>Element selector</TableHead>
                      <TableHead>ARIA label</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {srLabels.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No screen reader labels configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {srLabels.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.pageRef}</TableCell>
                        <TableCell>{row.elementSelector}</TableCell>
                        <TableCell>{row.ariaLabel}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="a11yops:write:a11y">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `sr-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/a11y-ops/sr-labels/${row.id}/status`,
                                  `sr-${row.id}`,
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

              <Can anyOf="a11yops:write:a11y">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add screen reader label</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Label page reference" value={srForm.pageRef} onChange={(e) => setSrForm({ ...srForm, pageRef: e.target.value })} />
                      <Input label="Label element selector" value={srForm.elementSelector} onChange={(e) => setSrForm({ ...srForm, elementSelector: e.target.value })} />
                      <Input label="Label ARIA text" value={srForm.ariaLabel} onChange={(e) => setSrForm({ ...srForm, ariaLabel: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'sr' ||
                          !srForm.pageRef.trim() ||
                          !srForm.elementSelector.trim() ||
                          !srForm.ariaLabel.trim()
                        }
                        onClick={() => void createSrLabel()}
                      >
                        Add label
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="themes">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Theme</TableHead>
                      <TableHead>Foreground</TableHead>
                      <TableHead>Background</TableHead>
                      <TableHead>Contrast ratio</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {themes.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No contrast themes configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {themes.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.themeCode}</TableCell>
                        <TableCell>{row.foreground}</TableCell>
                        <TableCell>{row.background}</TableCell>
                        <TableCell>{row.ratio ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="a11yops:write:a11y">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `theme-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/a11y-ops/themes/${row.id}/status`,
                                  `theme-${row.id}`,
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

              <Can anyOf="a11yops:write:a11y">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add contrast theme</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Theme code" value={themeForm.themeCode} onChange={(e) => setThemeForm({ ...themeForm, themeCode: e.target.value })} />
                      <Input label="Theme foreground" value={themeForm.foreground} onChange={(e) => setThemeForm({ ...themeForm, foreground: e.target.value })} />
                      <Input label="Theme background" value={themeForm.background} onChange={(e) => setThemeForm({ ...themeForm, background: e.target.value })} />
                      <Input label="Theme contrast ratio" value={themeForm.ratio} onChange={(e) => setThemeForm({ ...themeForm, ratio: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'theme' ||
                          !themeForm.themeCode.trim() ||
                          !themeForm.foreground.trim() ||
                          !themeForm.background.trim()
                        }
                        onClick={() => void createTheme()}
                      >
                        Create theme
                      </Button>
                    </div>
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
