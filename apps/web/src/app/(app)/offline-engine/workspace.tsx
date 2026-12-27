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

const PACK_SCOPES = ['WARD', 'OPD', 'ED', 'PHARMACY', 'LAB'];
const CACHE_POLICIES = ['READ', 'WRITE_QUEUE'];
const HEALTH_RESULTS = ['PASS', 'FAIL'];

interface OfflinePack {
  id: string;
  packCode: string;
  name: string;
  department: string | null;
  scope: string;
  version: string | null;
  status: string;
}

interface PackItem {
  id: string;
  packId: string | null;
  resourcePath: string;
  cachePolicy: string;
  status: string;
}

interface SyncQueueItem {
  id: string;
  userId: string | null;
  deviceId: string | null;
  entityType: string;
  entityRef: string;
  payloadJson: string | null;
  status: string;
  queuedAt: string | null;
  syncedAt: string | null;
}

interface SyncConflict {
  id: string;
  queueId: string | null;
  entityRef: string;
  localJson: string | null;
  serverJson: string | null;
  resolution: string | null;
  status: string;
  resolvedBy: string | null;
  resolvedAt: string | null;
}

interface PaperFallback {
  id: string;
  department: string;
  formCode: string;
  status: string;
  lastPrintedAt: string | null;
}

interface HealthCheck {
  id: string;
  deviceId: string | null;
  result: string;
  details: string | null;
  status: string;
  checkedAt: string | null;
}

interface Summary {
  activePacks: number;
  activePackItems: number;
  queuedSyncItems: number;
  failedSyncItems: number;
  openConflicts: number;
  readyPaperFallbacks: number;
  failedHealthChecks: number;
}

const emptyPackForm = { packCode: '', name: '', department: '', scope: 'WARD', version: '' };
const emptyItemForm = { packId: '', resourcePath: '', cachePolicy: 'READ' };
const emptyQueueForm = { deviceId: '', entityType: '', entityRef: '', payloadJson: '' };
const emptyConflictForm = { entityRef: '', queueId: '', localJson: '', serverJson: '' };
const emptyPaperForm = { department: '', formCode: '' };
const emptyHealthForm = { deviceId: '', result: 'PASS', details: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'SYNCED', 'RESOLVED', 'READY', 'PASS', 'COMPLETED'].includes(upper)) return 'success';
  if (['FAILED', 'FAIL', 'OUTDATED', 'INACTIVE'].includes(upper)) return 'critical';
  if (['QUEUED', 'OPEN'].includes(upper)) return 'warning';
  return 'neutral';
}

export function OfflineEngineWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('packs');
  const [packs, setPacks] = useState<OfflinePack[]>([]);
  const [packItems, setPackItems] = useState<PackItem[]>([]);
  const [queue, setQueue] = useState<SyncQueueItem[]>([]);
  const [conflicts, setConflicts] = useState<SyncConflict[]>([]);
  const [paperFallbacks, setPaperFallbacks] = useState<PaperFallback[]>([]);
  const [healthChecks, setHealthChecks] = useState<HealthCheck[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [packForm, setPackForm] = useState(emptyPackForm);
  const [itemForm, setItemForm] = useState(emptyItemForm);
  const [queueForm, setQueueForm] = useState(emptyQueueForm);
  const [conflictForm, setConflictForm] = useState(emptyConflictForm);
  const [paperForm, setPaperForm] = useState(emptyPaperForm);
  const [healthForm, setHealthForm] = useState(emptyHealthForm);

  const load = useCallback(async () => {
    try {
      const [pk, it, qu, cf, pf, hc, sum] = await Promise.all([
        apiFetch<OfflinePack[]>('/offline-engine/packs').catch(() => [] as OfflinePack[]),
        apiFetch<PackItem[]>('/offline-engine/pack-items').catch(() => [] as PackItem[]),
        apiFetch<SyncQueueItem[]>('/offline-engine/sync-queue').catch(() => [] as SyncQueueItem[]),
        apiFetch<SyncConflict[]>('/offline-engine/conflicts').catch(() => [] as SyncConflict[]),
        apiFetch<PaperFallback[]>('/offline-engine/paper-fallbacks').catch(() => [] as PaperFallback[]),
        apiFetch<HealthCheck[]>('/offline-engine/health-checks').catch(() => [] as HealthCheck[]),
        apiFetch<Summary>('/offline-engine/summary').catch(() => null),
      ]);
      setPacks(Array.isArray(pk) ? pk : []);
      setPackItems(Array.isArray(it) ? it : []);
      setQueue(Array.isArray(qu) ? qu : []);
      setConflicts(Array.isArray(cf) ? cf : []);
      setPaperFallbacks(Array.isArray(pf) ? pf : []);
      setHealthChecks(Array.isArray(hc) ? hc : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load offline sync workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['offlineengine'], load);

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

  async function createPack() {
    const ok = await act('/offline-engine/packs', 'pack', {
      packCode: packForm.packCode,
      name: packForm.name,
      department: packForm.department || null,
      scope: packForm.scope,
      version: packForm.version || null,
    });
    if (ok) {
      setPackForm(emptyPackForm);
      setNotice('Offline pack saved.');
    }
  }

  async function createPackItem() {
    const ok = await act('/offline-engine/pack-items', 'item', {
      packId: itemForm.packId || null,
      resourcePath: itemForm.resourcePath,
      cachePolicy: itemForm.cachePolicy,
    });
    if (ok) {
      setItemForm(emptyItemForm);
      setNotice('Pack item saved.');
    }
  }

  async function createQueueItem() {
    const ok = await act('/offline-engine/sync-queue', 'queue', {
      deviceId: queueForm.deviceId || null,
      entityType: queueForm.entityType,
      entityRef: queueForm.entityRef,
      payloadJson: queueForm.payloadJson || null,
    });
    if (ok) {
      setQueueForm(emptyQueueForm);
      setNotice('Sync item queued.');
    }
  }

  async function createConflict() {
    const ok = await act('/offline-engine/conflicts', 'conflict', {
      entityRef: conflictForm.entityRef,
      queueId: conflictForm.queueId || null,
      localJson: conflictForm.localJson || null,
      serverJson: conflictForm.serverJson || null,
    });
    if (ok) {
      setConflictForm(emptyConflictForm);
      setNotice('Conflict recorded.');
    }
  }

  async function createPaperFallback() {
    const ok = await act('/offline-engine/paper-fallbacks', 'paper', {
      department: paperForm.department,
      formCode: paperForm.formCode,
    });
    if (ok) {
      setPaperForm(emptyPaperForm);
      setNotice('Paper fallback saved.');
    }
  }

  async function createHealthCheck() {
    const ok = await act('/offline-engine/health-checks', 'health', {
      deviceId: healthForm.deviceId || null,
      result: healthForm.result,
      details: healthForm.details || null,
    });
    if (ok) {
      setHealthForm(emptyHealthForm);
      setNotice('Health check recorded.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active packs', value: String(summary.activePacks ?? 0) },
        { label: 'Active pack items', value: String(summary.activePackItems ?? 0) },
        { label: 'Queued sync items', value: String(summary.queuedSyncItems ?? 0) },
        { label: 'Failed sync items', value: String(summary.failedSyncItems ?? 0) },
        { label: 'Open conflicts', value: String(summary.openConflicts ?? 0) },
        { label: 'Ready paper fallbacks', value: String(summary.readyPaperFallbacks ?? 0) },
        { label: 'Failed health checks', value: String(summary.failedHealthChecks ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Offline Sync & Conflict Engine')}
        description="Offline packs, cache policies, sync queue, conflict resolution, paper fallbacks and sync health checks."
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
            <TabsTrigger value="packs">Packs</TabsTrigger>
            <TabsTrigger value="pack-items">Pack items</TabsTrigger>
            <TabsTrigger value="sync-queue">Sync queue</TabsTrigger>
            <TabsTrigger value="conflicts">Conflicts</TabsTrigger>
            <TabsTrigger value="paper-fallbacks">Paper fallbacks</TabsTrigger>
            <TabsTrigger value="health-checks">Health checks</TabsTrigger>
          </TabsList>

          <TabsContent value="packs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Department</TableHead>
                      <TableHead>Scope</TableHead>
                      <TableHead>Version</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {packs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No offline packs configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {packs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.packCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.department ?? '-'}</TableCell>
                        <TableCell>{row.scope}</TableCell>
                        <TableCell>{row.version ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="offlineengine:manage:pack">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `pack-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/offline-engine/packs/${row.id}/status`,
                                  `pack-${row.id}`,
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

              <Can anyOf="offlineengine:manage:pack">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New offline pack</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Pack code" value={packForm.packCode} onChange={(e) => setPackForm({ ...packForm, packCode: e.target.value })} />
                      <Input label="Pack name" value={packForm.name} onChange={(e) => setPackForm({ ...packForm, name: e.target.value })} />
                      <Input label="Pack department" value={packForm.department} onChange={(e) => setPackForm({ ...packForm, department: e.target.value })} />
                      <Select label="Pack scope" value={packForm.scope} onChange={(e) => setPackForm({ ...packForm, scope: e.target.value })}>
                        {PACK_SCOPES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                      <Input label="Pack version" value={packForm.version} onChange={(e) => setPackForm({ ...packForm, version: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'pack' || !packForm.packCode.trim() || !packForm.name.trim()}
                        onClick={() => void createPack()}
                      >
                        Create pack
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="pack-items">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Pack</TableHead>
                      <TableHead>Resource path</TableHead>
                      <TableHead>Cache policy</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {packItems.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No pack items configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {packItems.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.packId ? row.packId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.resourcePath}</TableCell>
                        <TableCell>{row.cachePolicy}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="offlineengine:manage:pack">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `item-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/offline-engine/pack-items/${row.id}/status`,
                                  `item-${row.id}`,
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

              <Can anyOf="offlineengine:manage:pack">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New pack item</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Item pack ID" value={itemForm.packId} onChange={(e) => setItemForm({ ...itemForm, packId: e.target.value })} />
                      <Input label="Resource path" value={itemForm.resourcePath} onChange={(e) => setItemForm({ ...itemForm, resourcePath: e.target.value })} />
                      <Select label="Cache policy" value={itemForm.cachePolicy} onChange={(e) => setItemForm({ ...itemForm, cachePolicy: e.target.value })}>
                        {CACHE_POLICIES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button disabled={busy === 'item' || !itemForm.resourcePath.trim()} onClick={() => void createPackItem()}>
                        Create pack item
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="sync-queue">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Entity type</TableHead>
                      <TableHead>Entity ref</TableHead>
                      <TableHead>Device</TableHead>
                      <TableHead>Queued at</TableHead>
                      <TableHead>Synced at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {queue.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>Sync queue is empty.</TableCell>
                      </TableRow>
                    ) : null}
                    {queue.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.entityType}</TableCell>
                        <TableCell>{row.entityRef}</TableCell>
                        <TableCell>{row.deviceId ?? '-'}</TableCell>
                        <TableCell>{row.queuedAt ?? '-'}</TableCell>
                        <TableCell>{row.syncedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="offlineengine:write:offline">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'SYNCED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `queue-${row.id}`}
                                  onClick={() =>
                                    void act(`/offline-engine/sync-queue/${row.id}/status`, `queue-${row.id}`, { status: 'SYNCED' }, 'PATCH')
                                  }
                                >
                                  Mark synced
                                </Button>
                              ) : null}
                              {row.status === 'QUEUED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `queue-${row.id}`}
                                  onClick={() =>
                                    void act(`/offline-engine/sync-queue/${row.id}/status`, `queue-${row.id}`, { status: 'FAILED' }, 'PATCH')
                                  }
                                >
                                  Mark failed
                                </Button>
                              ) : null}
                              {row.status === 'FAILED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `queue-${row.id}`}
                                  onClick={() =>
                                    void act(`/offline-engine/sync-queue/${row.id}/status`, `queue-${row.id}`, { status: 'QUEUED' }, 'PATCH')
                                  }
                                >
                                  Requeue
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

              <Can anyOf="offlineengine:write:offline">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue sync item</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Entity type" value={queueForm.entityType} onChange={(e) => setQueueForm({ ...queueForm, entityType: e.target.value })} />
                      <Input label="Entity ref" value={queueForm.entityRef} onChange={(e) => setQueueForm({ ...queueForm, entityRef: e.target.value })} />
                      <Input label="Device ID" value={queueForm.deviceId} onChange={(e) => setQueueForm({ ...queueForm, deviceId: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Payload JSON"
                      value={queueForm.payloadJson}
                      onChange={(e) => setQueueForm({ ...queueForm, payloadJson: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'queue' || !queueForm.entityType.trim() || !queueForm.entityRef.trim()}
                        onClick={() => void createQueueItem()}
                      >
                        Queue sync item
                      </Button>
                    </div>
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
                      <TableHead>Entity ref</TableHead>
                      <TableHead>Queue</TableHead>
                      <TableHead>Resolution</TableHead>
                      <TableHead>Resolved at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {conflicts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No sync conflicts recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {conflicts.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.entityRef}</TableCell>
                        <TableCell>{row.queueId ? row.queueId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.resolution ?? '-'}</TableCell>
                        <TableCell>{row.resolvedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="offlineengine:write:offline">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN'
                                ? ['KEEP_LOCAL', 'KEEP_SERVER', 'MERGED'].map((resolution) => (
                                    <Button
                                      key={resolution}
                                      size="sm"
                                      variant="outline"
                                      disabled={busy === `conflict-${row.id}`}
                                      onClick={() =>
                                        void act(
                                          `/offline-engine/conflicts/${row.id}/status`,
                                          `conflict-${row.id}`,
                                          { status: 'RESOLVED', resolution },
                                          'PATCH',
                                        )
                                      }
                                    >
                                      {resolution === 'KEEP_LOCAL' ? 'Keep local' : resolution === 'KEEP_SERVER' ? 'Keep server' : 'Merge'}
                                    </Button>
                                  ))
                                : null}
                              {row.status === 'RESOLVED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `conflict-${row.id}`}
                                  onClick={() =>
                                    void act(`/offline-engine/conflicts/${row.id}/status`, `conflict-${row.id}`, { status: 'OPEN' }, 'PATCH')
                                  }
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

              <Can anyOf="offlineengine:write:offline">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New sync conflict</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Conflict entity ref" value={conflictForm.entityRef} onChange={(e) => setConflictForm({ ...conflictForm, entityRef: e.target.value })} />
                      <Input label="Conflict queue ID" value={conflictForm.queueId} onChange={(e) => setConflictForm({ ...conflictForm, queueId: e.target.value })} />
                    </div>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 10 }}>
                      <Textarea
                        aria-label="Local JSON"
                        value={conflictForm.localJson}
                        onChange={(e) => setConflictForm({ ...conflictForm, localJson: e.target.value })}
                      />
                      <Textarea
                        aria-label="Server JSON"
                        value={conflictForm.serverJson}
                        onChange={(e) => setConflictForm({ ...conflictForm, serverJson: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button disabled={busy === 'conflict' || !conflictForm.entityRef.trim()} onClick={() => void createConflict()}>
                        Create conflict
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="paper-fallbacks">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Department</TableHead>
                      <TableHead>Form code</TableHead>
                      <TableHead>Last printed</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {paperFallbacks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No paper fallbacks configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {paperFallbacks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.department}</TableCell>
                        <TableCell>{row.formCode}</TableCell>
                        <TableCell>{row.lastPrintedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="offlineengine:write:offline">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `paper-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/offline-engine/paper-fallbacks/${row.id}/status`,
                                  `paper-${row.id}`,
                                  { status: row.status === 'READY' ? 'OUTDATED' : 'READY' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'READY' ? 'Mark outdated' : 'Mark ready'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="offlineengine:write:offline">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New paper fallback</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Paper department" value={paperForm.department} onChange={(e) => setPaperForm({ ...paperForm, department: e.target.value })} />
                      <Input label="Form code" value={paperForm.formCode} onChange={(e) => setPaperForm({ ...paperForm, formCode: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'paper' || !paperForm.department.trim() || !paperForm.formCode.trim()}
                        onClick={() => void createPaperFallback()}
                      >
                        Create paper fallback
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="health-checks">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Device</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Details</TableHead>
                      <TableHead>Checked at</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {healthChecks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No health checks recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {healthChecks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.deviceId ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.result)}>{row.result}</Badge>
                        </TableCell>
                        <TableCell>{row.details ?? '-'}</TableCell>
                        <TableCell>{row.checkedAt ?? '-'}</TableCell>
                        <TableCell>{row.status}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="offlineengine:write:offline">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record health check</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Health device ID" value={healthForm.deviceId} onChange={(e) => setHealthForm({ ...healthForm, deviceId: e.target.value })} />
                      <Select label="Health result" value={healthForm.result} onChange={(e) => setHealthForm({ ...healthForm, result: e.target.value })}>
                        {HEALTH_RESULTS.map((r) => (
                          <option key={r} value={r}>
                            {r}
                          </option>
                        ))}
                      </Select>
                      <Input label="Health details" value={healthForm.details} onChange={(e) => setHealthForm({ ...healthForm, details: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'health'} onClick={() => void createHealthCheck()}>
                        Record health check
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
