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

const DENSITIES = ['comfortable', 'compact', 'spacious'];
const EXPORT_FORMATS = ['CSV', 'XLSX', 'PDF'];

interface SavedView {
  id: string;
  userId: string | null;
  tableCode: string;
  name: string;
  filtersJson: string | null;
  sortJson: string | null;
  columnsJson: string | null;
  status: string;
  createdAt: string | null;
}

interface TablePreference {
  id: string;
  userId: string | null;
  tableCode: string;
  density: string;
  pageSize: number;
  columnsJson: string | null;
  status: string;
}

interface BulkJob {
  id: string;
  tableCode: string;
  actionCode: string;
  recordIdsJson: string | null;
  status: string;
  requestedBy: string | null;
  requestedAt: string | null;
  completedAt: string | null;
  resultJson: string | null;
}

interface ExportJob {
  id: string;
  tableCode: string;
  format: string;
  filtersJson: string | null;
  status: string;
  requestedBy: string | null;
  requestedAt: string | null;
  completedAt: string | null;
  fileRef: string | null;
}

interface Summary {
  activeViews: number;
  activePreferences: number;
  queuedBulkJobs: number;
  completedBulkJobs: number;
  queuedExportJobs: number;
  completedExportJobs: number;
}

const emptyViewForm = { tableCode: '', name: '', filtersJson: '', sortJson: '', columnsJson: '' };
const emptyPrefForm = { tableCode: '', density: 'comfortable', pageSize: '25', columnsJson: '' };
const emptyBulkForm = { tableCode: '', actionCode: '', recordIdsJson: '' };
const emptyExportForm = { tableCode: '', format: 'CSV', filtersJson: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'COMPLETED'].includes(upper)) return 'success';
  if (['FAILED', 'INACTIVE'].includes(upper)) return 'critical';
  if (['QUEUED'].includes(upper)) return 'warning';
  if (['RUNNING'].includes(upper)) return 'information';
  return 'neutral';
}

export function TableOpsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('views');
  const [views, setViews] = useState<SavedView[]>([]);
  const [preferences, setPreferences] = useState<TablePreference[]>([]);
  const [bulkJobs, setBulkJobs] = useState<BulkJob[]>([]);
  const [exportJobs, setExportJobs] = useState<ExportJob[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [viewForm, setViewForm] = useState(emptyViewForm);
  const [prefForm, setPrefForm] = useState(emptyPrefForm);
  const [bulkForm, setBulkForm] = useState(emptyBulkForm);
  const [exportForm, setExportForm] = useState(emptyExportForm);

  const load = useCallback(async () => {
    try {
      const [v, p, b, e, s] = await Promise.all([
        apiFetch<SavedView[]>('/table-ops/views').catch(() => [] as SavedView[]),
        apiFetch<TablePreference[]>('/table-ops/preferences').catch(() => [] as TablePreference[]),
        apiFetch<BulkJob[]>('/table-ops/bulk-jobs').catch(() => [] as BulkJob[]),
        apiFetch<ExportJob[]>('/table-ops/export-jobs').catch(() => [] as ExportJob[]),
        apiFetch<Summary>('/table-ops/summary').catch(() => null),
      ]);
      setViews(Array.isArray(v) ? v : []);
      setPreferences(Array.isArray(p) ? p : []);
      setBulkJobs(Array.isArray(b) ? b : []);
      setExportJobs(Array.isArray(e) ? e : []);
      setSummary(s);
      setError(null);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load data table operations');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['tableops'], load);

  async function act(path: string, key: string, body: Record<string, unknown> = {}, method = 'POST') {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      await load();
      return true;
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed');
      return false;
    } finally {
      setBusy(null);
    }
  }

  async function createView() {
    const ok = await act('/table-ops/views', 'view', {
      tableCode: viewForm.tableCode,
      name: viewForm.name,
      filtersJson: viewForm.filtersJson || null,
      sortJson: viewForm.sortJson || null,
      columnsJson: viewForm.columnsJson || null,
    });
    if (ok) {
      setViewForm(emptyViewForm);
      setNotice('Saved view created.');
    }
  }

  async function createPreference() {
    const ok = await act('/table-ops/preferences', 'pref', {
      tableCode: prefForm.tableCode,
      density: prefForm.density,
      pageSize: Number(prefForm.pageSize),
      columnsJson: prefForm.columnsJson || null,
    });
    if (ok) {
      setPrefForm(emptyPrefForm);
      setNotice('Table preference saved.');
    }
  }

  async function createBulkJob() {
    const ok = await act('/table-ops/bulk-jobs', 'bulk', {
      tableCode: bulkForm.tableCode,
      actionCode: bulkForm.actionCode,
      recordIdsJson: bulkForm.recordIdsJson || null,
    });
    if (ok) {
      setBulkForm(emptyBulkForm);
      setNotice('Bulk action job queued.');
    }
  }

  async function createExportJob() {
    const ok = await act('/table-ops/export-jobs', 'export', {
      tableCode: exportForm.tableCode,
      format: exportForm.format,
      filtersJson: exportForm.filtersJson || null,
    });
    if (ok) {
      setExportForm(emptyExportForm);
      setNotice('Export job queued.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active views', value: String(summary.activeViews ?? 0) },
        { label: 'Active preferences', value: String(summary.activePreferences ?? 0) },
        { label: 'Queued bulk jobs', value: String(summary.queuedBulkJobs ?? 0) },
        { label: 'Completed bulk jobs', value: String(summary.completedBulkJobs ?? 0) },
        { label: 'Queued exports', value: String(summary.queuedExportJobs ?? 0) },
        { label: 'Completed exports', value: String(summary.completedExportJobs ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Data Table Operations')}
        description="Saved views, table preferences, bulk action jobs and export jobs for server data tables."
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
            <TabsTrigger value="views">Saved views</TabsTrigger>
            <TabsTrigger value="preferences">Preferences</TabsTrigger>
            <TabsTrigger value="bulk">Bulk jobs</TabsTrigger>
            <TabsTrigger value="export">Export jobs</TabsTrigger>
          </TabsList>

          <TabsContent value="views">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Name</TableHead>
                      <TableHead>Table</TableHead>
                      <TableHead>Columns</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {views.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No saved views recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {views.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.tableCode}</TableCell>
                        <TableCell>{row.columnsJson ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="tableops:write:table">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `view-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/table-ops/views/${row.id}/status`,
                                  `view-${row.id}`,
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

              <Can anyOf="tableops:write:table">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create saved view</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="View table code" value={viewForm.tableCode} onChange={(e) => setViewForm({ ...viewForm, tableCode: e.target.value })} />
                      <Input label="View name" value={viewForm.name} onChange={(e) => setViewForm({ ...viewForm, name: e.target.value })} />
                      <Input label="View filters JSON" value={viewForm.filtersJson} onChange={(e) => setViewForm({ ...viewForm, filtersJson: e.target.value })} />
                      <Input label="View sort JSON" value={viewForm.sortJson} onChange={(e) => setViewForm({ ...viewForm, sortJson: e.target.value })} />
                      <Input label="View columns JSON" value={viewForm.columnsJson} onChange={(e) => setViewForm({ ...viewForm, columnsJson: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'view' || !viewForm.tableCode.trim() || !viewForm.name.trim()} onClick={() => void createView()}>
                        Save view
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
                      <TableHead>Table</TableHead>
                      <TableHead>Density</TableHead>
                      <TableHead>Page size</TableHead>
                      <TableHead>Columns</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {preferences.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No table preferences recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {preferences.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.tableCode}</TableCell>
                        <TableCell>{row.density}</TableCell>
                        <TableCell>{row.pageSize}</TableCell>
                        <TableCell>{row.columnsJson ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="tableops:write:table">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `pref-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/table-ops/preferences/${row.id}/status`,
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

              <Can anyOf="tableops:write:table">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Save table preference</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Preference table code" value={prefForm.tableCode} onChange={(e) => setPrefForm({ ...prefForm, tableCode: e.target.value })} />
                    <Select label="Preference density" value={prefForm.density} onChange={(e) => setPrefForm({ ...prefForm, density: e.target.value })}>
                      {DENSITIES.map((d) => (
                        <option key={d} value={d}>
                          {d}
                        </option>
                      ))}
                    </Select>
                    <Input label="Preference page size" value={prefForm.pageSize} onChange={(e) => setPrefForm({ ...prefForm, pageSize: e.target.value })} />
                    <Input label="Preference columns JSON" value={prefForm.columnsJson} onChange={(e) => setPrefForm({ ...prefForm, columnsJson: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'pref' || !prefForm.tableCode.trim()} onClick={() => void createPreference()}>
                      Save preference
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="bulk">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Table</TableHead>
                      <TableHead>Action</TableHead>
                      <TableHead>Records</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Requested at</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {bulkJobs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No bulk action jobs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {bulkJobs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.tableCode}</TableCell>
                        <TableCell>{row.actionCode}</TableCell>
                        <TableCell>{row.recordIdsJson ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.requestedAt ?? '-'}</TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="tableops:write:table">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `bulk-${row.id}`}
                                  onClick={() => void act(`/table-ops/bulk-jobs/${row.id}/status`, `bulk-${row.id}`, { status: 'RUNNING' }, 'PATCH')}
                                >
                                  Start
                                </Button>
                              ) : null}
                              {row.status === 'QUEUED' || row.status === 'RUNNING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `bulk-${row.id}`}
                                    onClick={() =>
                                      void act(`/table-ops/bulk-jobs/${row.id}/status`, `bulk-${row.id}`, { status: 'COMPLETED' }, 'PATCH')
                                    }
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `bulk-${row.id}`}
                                    onClick={() => void act(`/table-ops/bulk-jobs/${row.id}/status`, `bulk-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                  >
                                    Fail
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

              <Can anyOf="tableops:write:table">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue bulk action job</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Bulk table code" value={bulkForm.tableCode} onChange={(e) => setBulkForm({ ...bulkForm, tableCode: e.target.value })} />
                    <Input label="Bulk action code" value={bulkForm.actionCode} onChange={(e) => setBulkForm({ ...bulkForm, actionCode: e.target.value })} />
                    <Input label="Bulk record IDs JSON" value={bulkForm.recordIdsJson} onChange={(e) => setBulkForm({ ...bulkForm, recordIdsJson: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'bulk' || !bulkForm.tableCode.trim() || !bulkForm.actionCode.trim()} onClick={() => void createBulkJob()}>
                      Queue bulk job
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="export">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Table</TableHead>
                      <TableHead>Format</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Requested at</TableHead>
                      <TableHead>File</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {exportJobs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No export jobs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {exportJobs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.tableCode}</TableCell>
                        <TableCell>{row.format}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.requestedAt ?? '-'}</TableCell>
                        <TableCell>{row.fileRef ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="tableops:export:table">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `export-${row.id}`}
                                  onClick={() => void act(`/table-ops/export-jobs/${row.id}/status`, `export-${row.id}`, { status: 'RUNNING' }, 'PATCH')}
                                >
                                  Start
                                </Button>
                              ) : null}
                              {row.status === 'QUEUED' || row.status === 'RUNNING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `export-${row.id}`}
                                    onClick={() =>
                                      void act(`/table-ops/export-jobs/${row.id}/status`, `export-${row.id}`, { status: 'COMPLETED' }, 'PATCH')
                                    }
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `export-${row.id}`}
                                    onClick={() => void act(`/table-ops/export-jobs/${row.id}/status`, `export-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                  >
                                    Fail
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

              <Can anyOf="tableops:export:table">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue export job</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Export table code" value={exportForm.tableCode} onChange={(e) => setExportForm({ ...exportForm, tableCode: e.target.value })} />
                    <Select label="Export format" value={exportForm.format} onChange={(e) => setExportForm({ ...exportForm, format: e.target.value })}>
                      {EXPORT_FORMATS.map((f) => (
                        <option key={f} value={f}>
                          {f}
                        </option>
                      ))}
                    </Select>
                    <Input label="Export filters JSON" value={exportForm.filtersJson} onChange={(e) => setExportForm({ ...exportForm, filtersJson: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'export' || !exportForm.tableCode.trim()} onClick={() => void createExportJob()}>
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
