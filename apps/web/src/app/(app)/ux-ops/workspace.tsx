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
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

interface NavGroup {
  id: string;
  groupCode: string;
  label: string;
  position: number;
  status: string;
}

interface NavItem {
  id: string;
  groupId: string | null;
  moduleId: string;
  label: string;
  href: string;
  position: number;
  status: string;
}

interface RoleHome {
  id: string;
  roleCode: string;
  title: string;
  subtitle: string | null;
  primaryAction: string | null;
  status: string;
}

interface Widget {
  id: string;
  homeId: string | null;
  widgetCode: string;
  label: string;
  routePath: string | null;
  position: number;
  status: string;
}

interface Preference {
  id: string;
  userId: string | null;
  localeCode: string;
  theme: string;
  density: string;
  status: string;
}

interface RecentModule {
  id: string;
  userId: string | null;
  moduleId: string;
  href: string;
  lastUsedAt: string | null;
  status: string;
}

interface FavoriteModule {
  id: string;
  userId: string | null;
  moduleId: string;
  href: string;
  position: number;
  status: string;
}

interface Summary {
  activeNavGroups: number;
  activeNavItems: number;
  activeRoleHomes: number;
  activeWidgets: number;
  activePreferences: number;
  recentModules: number;
  activeFavorites: number;
}

const emptyGroupForm = { groupCode: '', label: '', position: '0' };
const emptyItemForm = { groupId: '', moduleId: '', label: '', href: '', position: '0' };
const emptyHomeForm = { roleCode: '', title: '', subtitle: '', primaryAction: '' };
const emptyWidgetForm = { homeId: '', widgetCode: '', label: '', routePath: '', position: '0' };
const emptyPrefForm = { userId: '', localeCode: 'en', theme: 'light', density: 'comfortable' };
const emptyRecentForm = { userId: '', moduleId: '', href: '' };
const emptyFavoriteForm = { userId: '', moduleId: '', href: '', position: '0' };

function statusTone(status: string): 'success' | 'critical' | 'neutral' {
  const upper = status.toUpperCase();
  if (upper === 'ACTIVE') return 'success';
  if (upper === 'INACTIVE') return 'critical';
  return 'neutral';
}

function toInt(value: string): number {
  const parsed = Number(value);
  return Number.isFinite(parsed) ? Math.trunc(parsed) : 0;
}

export function UxOpsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('nav-groups');
  const [groups, setGroups] = useState<NavGroup[]>([]);
  const [items, setItems] = useState<NavItem[]>([]);
  const [homes, setHomes] = useState<RoleHome[]>([]);
  const [widgets, setWidgets] = useState<Widget[]>([]);
  const [preferences, setPreferences] = useState<Preference[]>([]);
  const [recents, setRecents] = useState<RecentModule[]>([]);
  const [favorites, setFavorites] = useState<FavoriteModule[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [groupForm, setGroupForm] = useState(emptyGroupForm);
  const [itemForm, setItemForm] = useState(emptyItemForm);
  const [homeForm, setHomeForm] = useState(emptyHomeForm);
  const [widgetForm, setWidgetForm] = useState(emptyWidgetForm);
  const [prefForm, setPrefForm] = useState(emptyPrefForm);
  const [recentForm, setRecentForm] = useState(emptyRecentForm);
  const [favoriteForm, setFavoriteForm] = useState(emptyFavoriteForm);

  const load = useCallback(async () => {
    try {
      const [grp, itm, hom, wid, pre, rec, fav, sum] = await Promise.all([
        apiFetch<NavGroup[]>('/ux-ops/nav-groups').catch(() => [] as NavGroup[]),
        apiFetch<NavItem[]>('/ux-ops/nav-items').catch(() => [] as NavItem[]),
        apiFetch<RoleHome[]>('/ux-ops/role-homes').catch(() => [] as RoleHome[]),
        apiFetch<Widget[]>('/ux-ops/widgets').catch(() => [] as Widget[]),
        apiFetch<Preference[]>('/ux-ops/preferences').catch(() => [] as Preference[]),
        apiFetch<RecentModule[]>('/ux-ops/recents').catch(() => [] as RecentModule[]),
        apiFetch<FavoriteModule[]>('/ux-ops/favorites').catch(() => [] as FavoriteModule[]),
        apiFetch<Summary>('/ux-ops/summary').catch(() => null),
      ]);
      setGroups(Array.isArray(grp) ? grp : []);
      setItems(Array.isArray(itm) ? itm : []);
      setHomes(Array.isArray(hom) ? hom : []);
      setWidgets(Array.isArray(wid) ? wid : []);
      setPreferences(Array.isArray(pre) ? pre : []);
      setRecents(Array.isArray(rec) ? rec : []);
      setFavorites(Array.isArray(fav) ? fav : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load UX foundation workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['uxops'], load);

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

  async function createGroup() {
    const ok = await act('/ux-ops/nav-groups', 'group', {
      groupCode: groupForm.groupCode,
      label: groupForm.label,
      position: toInt(groupForm.position),
    });
    if (ok) {
      setGroupForm(emptyGroupForm);
      setNotice('Navigation group saved.');
    }
  }

  async function createItem() {
    const ok = await act('/ux-ops/nav-items', 'item', {
      groupId: itemForm.groupId || null,
      moduleId: itemForm.moduleId,
      label: itemForm.label,
      href: itemForm.href,
      position: toInt(itemForm.position),
    });
    if (ok) {
      setItemForm(emptyItemForm);
      setNotice('Navigation item saved.');
    }
  }

  async function createHome() {
    const ok = await act('/ux-ops/role-homes', 'home', {
      roleCode: homeForm.roleCode,
      title: homeForm.title,
      subtitle: homeForm.subtitle || null,
      primaryAction: homeForm.primaryAction || null,
    });
    if (ok) {
      setHomeForm(emptyHomeForm);
      setNotice('Role home saved.');
    }
  }

  async function createWidget() {
    const ok = await act('/ux-ops/widgets', 'widget', {
      homeId: widgetForm.homeId || null,
      widgetCode: widgetForm.widgetCode,
      label: widgetForm.label,
      routePath: widgetForm.routePath || null,
      position: toInt(widgetForm.position),
    });
    if (ok) {
      setWidgetForm(emptyWidgetForm);
      setNotice('Widget saved.');
    }
  }

  async function createPreference() {
    const ok = await act('/ux-ops/preferences', 'preference', {
      userId: prefForm.userId || null,
      localeCode: prefForm.localeCode,
      theme: prefForm.theme,
      density: prefForm.density,
    });
    if (ok) {
      setPrefForm(emptyPrefForm);
      setNotice('Preference saved.');
    }
  }

  async function createRecent() {
    const ok = await act('/ux-ops/recents', 'recent', {
      userId: recentForm.userId || null,
      moduleId: recentForm.moduleId,
      href: recentForm.href,
    });
    if (ok) {
      setRecentForm(emptyRecentForm);
      setNotice('Recent module recorded.');
    }
  }

  async function createFavorite() {
    const ok = await act('/ux-ops/favorites', 'favorite', {
      userId: favoriteForm.userId || null,
      moduleId: favoriteForm.moduleId,
      href: favoriteForm.href,
      position: toInt(favoriteForm.position),
    });
    if (ok) {
      setFavoriteForm(emptyFavoriteForm);
      setNotice('Favorite saved.');
    }
  }

  function toggleStatus(resource: string, id: string, status: string) {
    return act(`/ux-ops/${resource}/${id}/status`, `${resource}-${id}`, { status: status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' }, 'PATCH');
  }

  const cards = summary
    ? [
        { label: 'Active nav groups', value: String(summary.activeNavGroups ?? 0) },
        { label: 'Active nav items', value: String(summary.activeNavItems ?? 0) },
        { label: 'Active role homes', value: String(summary.activeRoleHomes ?? 0) },
        { label: 'Active widgets', value: String(summary.activeWidgets ?? 0) },
        { label: 'Active preferences', value: String(summary.activePreferences ?? 0) },
        { label: 'Recent modules', value: String(summary.recentModules ?? 0) },
        { label: 'Active favorites', value: String(summary.activeFavorites ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('UX Foundation & Navigation')}
        description="Navigation groups, role homes, widgets, UI preferences, recents and favorites."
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
            <TabsTrigger value="nav-groups">Nav groups</TabsTrigger>
            <TabsTrigger value="nav-items">Nav items</TabsTrigger>
            <TabsTrigger value="role-homes">Role homes</TabsTrigger>
            <TabsTrigger value="widgets">Widgets</TabsTrigger>
            <TabsTrigger value="preferences">Preferences</TabsTrigger>
            <TabsTrigger value="recents">Recents</TabsTrigger>
            <TabsTrigger value="favorites">Favorites</TabsTrigger>
          </TabsList>

          <TabsContent value="nav-groups">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Group code</TableHead>
                      <TableHead>Label</TableHead>
                      <TableHead>Position</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {groups.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No navigation groups configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {groups.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.groupCode}</TableCell>
                        <TableCell>{row.label}</TableCell>
                        <TableCell>{row.position}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="uxops:manage:nav">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `nav-groups-${row.id}`}
                              onClick={() => void toggleStatus('nav-groups', row.id, row.status)}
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

              <Can anyOf="uxops:manage:nav">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create navigation group</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Group code" value={groupForm.groupCode} onChange={(e) => setGroupForm({ ...groupForm, groupCode: e.target.value })} />
                      <Input label="Group label" value={groupForm.label} onChange={(e) => setGroupForm({ ...groupForm, label: e.target.value })} />
                      <Input label="Group position" value={groupForm.position} onChange={(e) => setGroupForm({ ...groupForm, position: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'group' || !groupForm.groupCode.trim() || !groupForm.label.trim()} onClick={() => void createGroup()}>
                        Create nav group
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="nav-items">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Group</TableHead>
                      <TableHead>Module</TableHead>
                      <TableHead>Label</TableHead>
                      <TableHead>Href</TableHead>
                      <TableHead>Position</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {items.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No navigation items configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {items.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.groupId ? row.groupId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.moduleId}</TableCell>
                        <TableCell>{row.label}</TableCell>
                        <TableCell>{row.href}</TableCell>
                        <TableCell>{row.position}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="uxops:manage:nav">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `nav-items-${row.id}`}
                              onClick={() => void toggleStatus('nav-items', row.id, row.status)}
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

              <Can anyOf="uxops:manage:nav">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create navigation item</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Item group ID" value={itemForm.groupId} onChange={(e) => setItemForm({ ...itemForm, groupId: e.target.value })} />
                      <Input label="Module ID" value={itemForm.moduleId} onChange={(e) => setItemForm({ ...itemForm, moduleId: e.target.value })} />
                      <Input label="Item label" value={itemForm.label} onChange={(e) => setItemForm({ ...itemForm, label: e.target.value })} />
                      <Input label="Item href" value={itemForm.href} onChange={(e) => setItemForm({ ...itemForm, href: e.target.value })} />
                      <Input label="Item position" value={itemForm.position} onChange={(e) => setItemForm({ ...itemForm, position: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'item' || !itemForm.moduleId.trim() || !itemForm.label.trim() || !itemForm.href.trim()}
                        onClick={() => void createItem()}
                      >
                        Create nav item
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="role-homes">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Role</TableHead>
                      <TableHead>Title</TableHead>
                      <TableHead>Subtitle</TableHead>
                      <TableHead>Primary action</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {homes.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No role homes configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {homes.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.roleCode}</TableCell>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.subtitle ?? '-'}</TableCell>
                        <TableCell>{row.primaryAction ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="uxops:write:ux">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `role-homes-${row.id}`}
                              onClick={() => void toggleStatus('role-homes', row.id, row.status)}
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

              <Can anyOf="uxops:write:ux">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create role home</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Role code" value={homeForm.roleCode} onChange={(e) => setHomeForm({ ...homeForm, roleCode: e.target.value })} />
                      <Input label="Home title" value={homeForm.title} onChange={(e) => setHomeForm({ ...homeForm, title: e.target.value })} />
                      <Input label="Home subtitle" value={homeForm.subtitle} onChange={(e) => setHomeForm({ ...homeForm, subtitle: e.target.value })} />
                      <Input label="Primary action" value={homeForm.primaryAction} onChange={(e) => setHomeForm({ ...homeForm, primaryAction: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'home' || !homeForm.roleCode.trim() || !homeForm.title.trim()} onClick={() => void createHome()}>
                        Create role home
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="widgets">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Home</TableHead>
                      <TableHead>Widget code</TableHead>
                      <TableHead>Label</TableHead>
                      <TableHead>Route</TableHead>
                      <TableHead>Position</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {widgets.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No widgets configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {widgets.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.homeId ? row.homeId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.widgetCode}</TableCell>
                        <TableCell>{row.label}</TableCell>
                        <TableCell>{row.routePath ?? '-'}</TableCell>
                        <TableCell>{row.position}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="uxops:write:ux">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `widgets-${row.id}`}
                              onClick={() => void toggleStatus('widgets', row.id, row.status)}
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

              <Can anyOf="uxops:write:ux">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create widget</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Widget home ID" value={widgetForm.homeId} onChange={(e) => setWidgetForm({ ...widgetForm, homeId: e.target.value })} />
                      <Input label="Widget code" value={widgetForm.widgetCode} onChange={(e) => setWidgetForm({ ...widgetForm, widgetCode: e.target.value })} />
                      <Input label="Widget label" value={widgetForm.label} onChange={(e) => setWidgetForm({ ...widgetForm, label: e.target.value })} />
                      <Input label="Widget route" value={widgetForm.routePath} onChange={(e) => setWidgetForm({ ...widgetForm, routePath: e.target.value })} />
                      <Input label="Widget position" value={widgetForm.position} onChange={(e) => setWidgetForm({ ...widgetForm, position: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'widget' || !widgetForm.widgetCode.trim() || !widgetForm.label.trim()} onClick={() => void createWidget()}>
                        Create widget
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="preferences">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>User</TableHead>
                      <TableHead>Locale</TableHead>
                      <TableHead>Theme</TableHead>
                      <TableHead>Density</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {preferences.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No UI preferences saved.</TableCell>
                      </TableRow>
                    ) : null}
                    {preferences.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : 'default'}</TableCell>
                        <TableCell>{row.localeCode}</TableCell>
                        <TableCell>{row.theme}</TableCell>
                        <TableCell>{row.density}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="uxops:write:ux">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `preferences-${row.id}`}
                              onClick={() => void toggleStatus('preferences', row.id, row.status)}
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

              <Can anyOf="uxops:write:ux">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Save UI preference</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Preference user ID" value={prefForm.userId} onChange={(e) => setPrefForm({ ...prefForm, userId: e.target.value })} />
                      <Input label="Locale code" value={prefForm.localeCode} onChange={(e) => setPrefForm({ ...prefForm, localeCode: e.target.value })} />
                      <Select label="Theme" value={prefForm.theme} onChange={(e) => setPrefForm({ ...prefForm, theme: e.target.value })}>
                        <option value="light">light</option>
                        <option value="dark">dark</option>
                        <option value="system">system</option>
                      </Select>
                      <Select label="Density" value={prefForm.density} onChange={(e) => setPrefForm({ ...prefForm, density: e.target.value })}>
                        <option value="comfortable">comfortable</option>
                        <option value="compact">compact</option>
                      </Select>
                    </div>
                    <div>
                      <Button disabled={busy === 'preference'} onClick={() => void createPreference()}>
                        Save preference
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="recents">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>User</TableHead>
                      <TableHead>Module</TableHead>
                      <TableHead>Href</TableHead>
                      <TableHead>Last used</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {recents.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No recent modules recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {recents.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : 'default'}</TableCell>
                        <TableCell>{row.moduleId}</TableCell>
                        <TableCell>{row.href}</TableCell>
                        <TableCell>{row.lastUsedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="uxops:write:ux">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record recent module</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Recent user ID" value={recentForm.userId} onChange={(e) => setRecentForm({ ...recentForm, userId: e.target.value })} />
                      <Input label="Recent module ID" value={recentForm.moduleId} onChange={(e) => setRecentForm({ ...recentForm, moduleId: e.target.value })} />
                      <Input label="Recent href" value={recentForm.href} onChange={(e) => setRecentForm({ ...recentForm, href: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'recent' || !recentForm.moduleId.trim() || !recentForm.href.trim()} onClick={() => void createRecent()}>
                        Record recent
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="favorites">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>User</TableHead>
                      <TableHead>Module</TableHead>
                      <TableHead>Href</TableHead>
                      <TableHead>Position</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {favorites.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No favorites saved.</TableCell>
                      </TableRow>
                    ) : null}
                    {favorites.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.userId ? row.userId.slice(0, 8) : 'default'}</TableCell>
                        <TableCell>{row.moduleId}</TableCell>
                        <TableCell>{row.href}</TableCell>
                        <TableCell>{row.position}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="uxops:write:ux">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `favorites-${row.id}`}
                              onClick={() => void toggleStatus('favorites', row.id, row.status)}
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

              <Can anyOf="uxops:write:ux">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add favorite module</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Favorite user ID" value={favoriteForm.userId} onChange={(e) => setFavoriteForm({ ...favoriteForm, userId: e.target.value })} />
                      <Input label="Favorite module ID" value={favoriteForm.moduleId} onChange={(e) => setFavoriteForm({ ...favoriteForm, moduleId: e.target.value })} />
                      <Input label="Favorite href" value={favoriteForm.href} onChange={(e) => setFavoriteForm({ ...favoriteForm, href: e.target.value })} />
                      <Input label="Favorite position" value={favoriteForm.position} onChange={(e) => setFavoriteForm({ ...favoriteForm, position: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'favorite' || !favoriteForm.moduleId.trim() || !favoriteForm.href.trim()} onClick={() => void createFavorite()}>
                        Add favorite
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
