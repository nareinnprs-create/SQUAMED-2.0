'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, Stack } from '@squamed/ui';
import { Can } from '@/components/can';
import { DataTable, FormRow, Notice, Panel, SelectField, TextField, errorMessage, formatDate, toNumber, type ApiFetch } from '../shared';

interface Dataset {
  id: string;
  name: string;
  sourceTables: string | null;
  targetSchema: string;
  refreshCron: string;
  status: string;
  lastRefreshedAt: string | null;
  rowCount: number;
}

interface SyncRun {
  id: string;
  datasetId: string;
  status: string;
  startedAt: string;
  completedAt: string | null;
  rowsLoaded: number;
  errorMessage: string | null;
}

interface QualityCheck {
  id: string;
  code: string;
  name: string;
  datasetName: string;
  checkType: string;
  tableName: string;
  columnName: string | null;
  threshold: number | string | null;
  enabled: boolean;
}

interface QualityResult {
  id: string;
  checkId: string;
  status: string;
  observedValue: number | string | null;
  detail: string | null;
  runAt: string;
}

interface QualitySummary {
  checksRun: number;
  passed: number;
  failed: number;
}

interface ArchivalRule {
  id: string;
  entityType: string;
  tableName: string;
  archiveAfterDays: number;
  archiveTarget: string;
  archiveMode?: string;
  archivedCount: number;
  deletedCount?: number;
  lastRunAt: string | null;
}

interface ArchivalRun {
  id: string;
  entityType: string;
  tableName: string;
  archiveMode: string;
  candidates: number;
  archivedCount: number;
  deletedCount: number;
  status: string;
  detail: string | null;
  runAt: string | null;
}

interface SearchIndex {
  id: string;
  indexName: string;
  displayName: string;
  searchableFields: string[];
  enabled: boolean;
  lastReindexedAt: string | null;
}

interface SearchHit {
  id: string;
  type: string;
  title: string;
  subtitle: string | null;
}

interface SearchResponse {
  index: string | null;
  total: number;
  hits: SearchHit[];
}

export function DataPlatformTab({ apiFetch }: { apiFetch: ApiFetch }) {
  const [datasets, setDatasets] = useState<Dataset[]>([]);
  const [syncRuns, setSyncRuns] = useState<SyncRun[]>([]);
  const [checks, setChecks] = useState<QualityCheck[]>([]);
  const [results, setResults] = useState<QualityResult[]>([]);
  const [summary, setSummary] = useState<QualitySummary | null>(null);
  const [archival, setArchival] = useState<ArchivalRule[]>([]);
  const [archivalRuns, setArchivalRuns] = useState<ArchivalRun[]>([]);
  const [indexes, setIndexes] = useState<SearchIndex[]>([]);
  const [counts, setCounts] = useState<Record<string, number>>({});
  const [searchResult, setSearchResult] = useState<SearchResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [datasetForm, setDatasetForm] = useState({ name: '', sourceTables: 'patient.patient_record,clinical.encounter', targetSchema: 'analytics', refreshCron: '0 0 * * * *' });
  const [checkForm, setCheckForm] = useState({
    code: '',
    name: '',
    datasetName: 'clinical',
    checkType: 'NOT_NULL',
    tableName: 'patient.patient_record',
    columnName: 'mrn',
    threshold: '0',
  });
  const [archivalForm, setArchivalForm] = useState({ entityType: '', tableName: 'patient.patient_record', archiveAfterDays: '3650', archiveTarget: 'COLD_STORAGE', archiveMode: 'DRY_RUN' });
  const [indexForm, setIndexForm] = useState({ indexName: '', displayName: '', searchableFields: 'mrn,firstName,lastName' });
  const [searchForm, setSearchForm] = useState({ q: '', index: '' });

  const load = useCallback(async () => {
    try {
      const [datasetData, runData, checkData, resultData, archivalData, archivalRunData, indexData, countData] = await Promise.all([
        apiFetch<Dataset[]>('/data-platform/warehouse/datasets'),
        apiFetch<SyncRun[]>('/data-platform/warehouse/sync-runs'),
        apiFetch<QualityCheck[]>('/data-platform/quality/checks'),
        apiFetch<QualityResult[]>('/data-platform/quality/results'),
        apiFetch<ArchivalRule[]>('/data-platform/retention/archival-rules'),
        apiFetch<ArchivalRun[]>('/data-platform/retention/archival-runs').catch(() => [] as ArchivalRun[]),
        apiFetch<SearchIndex[]>('/data-platform/search/indices'),
        apiFetch<Record<string, number>>('/data-platform/search/counts').catch(() => ({}) as Record<string, number>),
      ]);
      setDatasets(datasetData);
      setSyncRuns(runData);
      setChecks(checkData);
      setResults(resultData);
      setArchival(archivalData);
      setArchivalRuns(Array.isArray(archivalRunData) ? archivalRunData : []);
      setIndexes(indexData);
      setCounts(countData);
      setError(null);
    } catch (e) {
      setError(errorMessage(e, 'Failed to load data platform data'));
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function run(action: () => Promise<void>, success: string, failure: string) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await action();
      setNotice(success);
      await load();
    } catch (e) {
      setError(errorMessage(e, failure));
    } finally {
      setBusy(false);
    }
  }

  async function runAllChecks() {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<QualitySummary>('/data-platform/quality/run-all', { method: 'POST', body: '{}' });
      setSummary(result);
      setNotice(`Ran ${result.checksRun} quality check(s): ${result.passed} passed, ${result.failed} failed.`);
      await load();
    } catch (e) {
      setError(errorMessage(e, 'Failed to run quality checks'));
    } finally {
      setBusy(false);
    }
  }

  async function executeSearch() {
    if (!searchForm.q.trim()) return;
    setBusy(true);
    setError(null);
    try {
      const indexQuery = searchForm.index ? `&index=${encodeURIComponent(searchForm.index)}` : '';
      setSearchResult(await apiFetch<SearchResponse>(`/data-platform/search/query?q=${encodeURIComponent(searchForm.q)}${indexQuery}`));
    } catch (e) {
      setError(errorMessage(e, 'Search query failed'));
    } finally {
      setBusy(false);
    }
  }

  return (
    <Stack gap={16}>
      <Notice error={error} notice={notice} />

      <Panel title="Reporting warehouse datasets" description="Datasets loaded from allow-listed source tables into the analytics schema.">
        <DataTable
          headers={['Name', 'Source tables', 'Target schema', 'Refresh cron', 'Status', 'Rows', 'Last refreshed', 'Actions']}
          rows={datasets.map((row) => [
            row.name,
            row.sourceTables ?? '-',
            row.targetSchema,
            row.refreshCron,
            row.status,
            row.rowCount,
            formatDate(row.lastRefreshedAt),
            <Can key={`${row.id}-actions`} anyOf="data-platform:manage:warehouse">
              <Button
                size="sm"
                loading={busy}
                onClick={() =>
                  void run(
                    async () => {
                      await apiFetch(`/data-platform/warehouse/datasets/${row.id}/sync`, { method: 'POST', body: '{}' });
                    },
                    'Dataset sync completed.',
                    'Failed to sync dataset',
                  )
                }
              >
                Sync now
              </Button>
            </Can>,
          ])}
          empty="No warehouse datasets."
        />
        <Can anyOf="data-platform:manage:warehouse">
          <FormRow>
            <TextField label="Dataset name" value={datasetForm.name} onChange={(value) => setDatasetForm({ ...datasetForm, name: value })} />
            <TextField label="Source tables (comma separated)" value={datasetForm.sourceTables} onChange={(value) => setDatasetForm({ ...datasetForm, sourceTables: value })} />
            <TextField label="Target schema" value={datasetForm.targetSchema} onChange={(value) => setDatasetForm({ ...datasetForm, targetSchema: value })} />
            <TextField label="Refresh cron" value={datasetForm.refreshCron} onChange={(value) => setDatasetForm({ ...datasetForm, refreshCron: value })} />
          </FormRow>
          <Button
            loading={busy}
            disabled={!datasetForm.name.trim()}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/data-platform/warehouse/datasets', {
                    method: 'POST',
                    body: JSON.stringify({
                      name: datasetForm.name,
                      sourceTables: datasetForm.sourceTables,
                      targetSchema: datasetForm.targetSchema,
                      refreshCron: datasetForm.refreshCron,
                    }),
                  });
                },
                'Dataset saved.',
                'Failed to save dataset',
              )
            }
          >
            Save dataset
          </Button>
        </Can>
        <DataTable
          headers={['Dataset', 'Status', 'Started', 'Completed', 'Rows loaded', 'Error']}
          rows={syncRuns.slice(0, 10).map((row) => [
            row.datasetId,
            row.status,
            formatDate(row.startedAt),
            formatDate(row.completedAt),
            row.rowsLoaded,
            row.errorMessage ?? '-',
          ])}
          empty="No sync runs yet."
        />
      </Panel>

      <Panel
        title="Data-quality checks"
        description="Checks run against allow-listed tables; results store observed values and pass/fail."
        actions={
          <Can anyOf="data-platform:manage:quality">
            <Button size="sm" loading={busy} onClick={() => void runAllChecks()}>
              Run all checks
            </Button>
          </Can>
        }
      >
        {summary ? (
          <div style={{ fontSize: 13 }}>
            Last run: {summary.checksRun} checks · {summary.passed} passed · {summary.failed} failed
          </div>
        ) : null}
        <DataTable
          headers={['Code', 'Name', 'Dataset', 'Type', 'Table', 'Column', 'Threshold', 'Actions']}
          rows={checks.map((row) => [
            row.code,
            row.name,
            row.datasetName,
            row.checkType,
            row.tableName,
            row.columnName ?? '-',
            row.threshold !== null ? String(row.threshold) : '-',
            <Can key={`${row.id}-actions`} anyOf="data-platform:manage:quality">
              <Button
                size="sm"
                loading={busy}
                onClick={() =>
                  void run(
                    async () => {
                      await apiFetch(`/data-platform/quality/checks/${row.id}/run`, { method: 'POST', body: '{}' });
                    },
                    'Quality check ran.',
                    'Failed to run quality check',
                  )
                }
              >
                Run
              </Button>
            </Can>,
          ])}
          empty="No quality checks configured."
        />
        <DataTable
          headers={['Check', 'Status', 'Observed', 'Detail', 'Run at']}
          rows={results.slice(0, 15).map((row) => [
            row.checkId,
            <Badge key={row.id} variant={row.status === 'PASS' ? 'success' : 'critical'}>
              {row.status}
            </Badge>,
            row.observedValue !== null ? String(row.observedValue) : '-',
            row.detail ?? '-',
            formatDate(row.runAt),
          ])}
          empty="No quality results yet."
        />
        <Can anyOf="data-platform:manage:quality">
          <FormRow>
            <TextField label="Code" value={checkForm.code} onChange={(value) => setCheckForm({ ...checkForm, code: value })} />
            <TextField label="Name" value={checkForm.name} onChange={(value) => setCheckForm({ ...checkForm, name: value })} />
            <TextField label="Dataset name" value={checkForm.datasetName} onChange={(value) => setCheckForm({ ...checkForm, datasetName: value })} />
            <SelectField
              label="Check type"
              value={checkForm.checkType}
              onChange={(value) => setCheckForm({ ...checkForm, checkType: value })}
              options={[
                { value: 'NOT_NULL', label: 'Not null' },
                { value: 'UNIQUE', label: 'Unique' },
                { value: 'ROW_COUNT', label: 'Row count' },
                { value: 'FRESHNESS', label: 'Freshness' },
                { value: 'ORPHAN', label: 'Orphan (no hospital)' },
              ]}
            />
            <SelectField
              label="Table"
              value={checkForm.tableName}
              onChange={(value) => setCheckForm({ ...checkForm, tableName: value })}
              options={[
                { value: 'patient.patient_record', label: 'patient.patient_record' },
                { value: 'clinical.encounter', label: 'clinical.encounter' },
                { value: 'audit.audit_log', label: 'audit.audit_log' },
              ]}
            />
            <TextField label="Column" value={checkForm.columnName} onChange={(value) => setCheckForm({ ...checkForm, columnName: value })} />
            <TextField label="Threshold" value={checkForm.threshold} onChange={(value) => setCheckForm({ ...checkForm, threshold: value })} />
          </FormRow>
          <Button
            loading={busy}
            disabled={!checkForm.code.trim() || !checkForm.name.trim()}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/data-platform/quality/checks', {
                    method: 'POST',
                    body: JSON.stringify({
                      code: checkForm.code,
                      name: checkForm.name,
                      datasetName: checkForm.datasetName,
                      checkType: checkForm.checkType,
                      tableName: checkForm.tableName,
                      columnName: checkForm.columnName || undefined,
                      threshold: checkForm.threshold.trim() ? toNumber(checkForm.threshold) : undefined,
                    }),
                  });
                },
                'Quality check saved.',
                'Failed to save quality check',
              )
            }
          >
            Save quality check
          </Button>
        </Can>
      </Panel>

      <Panel
        title="Retention and archival rules"
        description="DRY_RUN counts only; MOVE copies to the archive table then deletes; DELETE purges with PURGE target. audit.audit_log is WORM-protected."
        actions={
          <Can anyOf="data-platform:manage:retention">
            <Button
              size="sm"
              variant="outline"
              loading={busy}
              onClick={() =>
                void run(
                  async () => {
                    const summary = await apiFetch<{ datasetsSynced: number; archivalRulesRun: number; rowsLoaded: number; rowsArchived: number; rowsDeleted: number }>(
                      '/data-platform/jobs/run',
                      { method: 'POST', body: '{}' },
                    );
                    setNotice(
                      `Jobs run: ${summary.datasetsSynced} dataset(s), ${summary.archivalRulesRun} rule(s), loaded=${summary.rowsLoaded}, archived=${summary.rowsArchived}, deleted=${summary.rowsDeleted}`,
                    );
                  },
                  'Data platform jobs completed.',
                  'Data platform jobs failed',
                )
              }
            >
              Run sync & archival jobs
            </Button>
          </Can>
        }
      >
        <DataTable
          headers={['Entity', 'Table', 'After days', 'Target', 'Mode', 'Archived', 'Deleted', 'Last run', 'Actions']}
          rows={archival.map((row) => [
            row.entityType,
            row.tableName,
            row.archiveAfterDays,
            row.archiveTarget,
            row.archiveMode ?? 'DRY_RUN',
            row.archivedCount,
            row.deletedCount ?? 0,
            formatDate(row.lastRunAt),
            <Can key={`${row.id}-actions`} anyOf="data-platform:manage:retention">
              <Button
                size="sm"
                loading={busy}
                onClick={() =>
                  void run(
                    async () => {
                      await apiFetch(`/data-platform/retention/archival-rules/${row.id}/run`, { method: 'POST', body: '{}' });
                    },
                    'Archival rule evaluated.',
                    'Failed to run archival rule',
                  )
                }
              >
                Evaluate
              </Button>
            </Can>,
          ])}
          empty="No archival rules."
        />
        <Can anyOf="data-platform:manage:retention">
          <FormRow>
            <TextField label="Entity type" value={archivalForm.entityType} onChange={(value) => setArchivalForm({ ...archivalForm, entityType: value })} />
            <SelectField
              label="Table"
              value={archivalForm.tableName}
              onChange={(value) => setArchivalForm({ ...archivalForm, tableName: value })}
              options={[
                { value: 'patient.patient_record', label: 'patient.patient_record' },
                { value: 'clinical.encounter', label: 'clinical.encounter' },
                { value: 'audit.audit_log', label: 'audit.audit_log' },
              ]}
            />
            <TextField label="After days" value={archivalForm.archiveAfterDays} onChange={(value) => setArchivalForm({ ...archivalForm, archiveAfterDays: value })} />
            <SelectField
              label="Archive target"
              value={archivalForm.archiveTarget}
              onChange={(value) => setArchivalForm({ ...archivalForm, archiveTarget: value })}
              options={[
                { value: 'COLD_STORAGE', label: 'Cold storage' },
                { value: 'WORM_ARCHIVE', label: 'WORM archive' },
                { value: 'PURGE', label: 'Purge (required for DELETE)' },
              ]}
            />
            <SelectField
              label="Archive mode"
              value={archivalForm.archiveMode}
              onChange={(value) => setArchivalForm({ ...archivalForm, archiveMode: value })}
              options={[
                { value: 'DRY_RUN', label: 'Dry run (count only)' },
                { value: 'MOVE', label: 'Move to archive then delete' },
                { value: 'DELETE', label: 'Delete (PURGE target only)' },
              ]}
            />
          </FormRow>
          <Button
            loading={busy}
            disabled={!archivalForm.entityType.trim()}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/data-platform/retention/archival-rules', {
                    method: 'POST',
                    body: JSON.stringify({
                      entityType: archivalForm.entityType,
                      tableName: archivalForm.tableName,
                      archiveAfterDays: toNumber(archivalForm.archiveAfterDays, 365),
                      archiveTarget: archivalForm.archiveTarget,
                      archiveMode: archivalForm.archiveMode,
                    }),
                  });
                },
                'Archival rule saved.',
                'Failed to save archival rule',
              )
            }
          >
            Save archival rule
          </Button>
        </Can>
        <DataTable
          headers={['Entity', 'Table', 'Mode', 'Candidates', 'Archived', 'Deleted', 'Status', 'Run at', 'Detail']}
          rows={archivalRuns.slice(0, 15).map((run) => [
            run.entityType,
            run.tableName,
            run.archiveMode,
            run.candidates,
            run.archivedCount,
            run.deletedCount,
            run.status,
            formatDate(run.runAt),
            run.detail ?? '-',
          ])}
          empty="No archival runs recorded yet."
        />
      </Panel>

      <Panel title="Search index configuration and query" description="Tenant-aware search index metadata and live OpenSearch query.">
        <div style={{ fontSize: 13 }}>
          Index counts: {Object.entries(counts).map(([name, count]) => `${name}: ${count}`).join(' · ') || 'none'}
        </div>
        <DataTable
          headers={['Index', 'Display name', 'Fields', 'Enabled', 'Last reindexed', 'Actions']}
          rows={indexes.map((row) => [
            row.indexName,
            row.displayName,
            row.searchableFields.join(', '),
            row.enabled ? 'Yes' : 'No',
            formatDate(row.lastReindexedAt),
            <Can key={`${row.id}-actions`} anyOf="data-platform:manage:search">
              <Button
                size="sm"
                loading={busy}
                onClick={() =>
                  void run(
                    async () => {
                      await apiFetch(`/data-platform/search/indices/${row.id}/reindex`, { method: 'POST', body: '{}' });
                    },
                    'Reindex metadata updated.',
                    'Failed to update reindex metadata',
                  )
                }
              >
                Mark reindexed
              </Button>
            </Can>,
          ])}
          empty="No search index configuration."
        />
        <Can anyOf="data-platform:manage:search">
          <FormRow>
            <TextField label="Index name" value={indexForm.indexName} onChange={(value) => setIndexForm({ ...indexForm, indexName: value })} />
            <TextField label="Display name" value={indexForm.displayName} onChange={(value) => setIndexForm({ ...indexForm, displayName: value })} />
            <TextField label="Searchable fields" value={indexForm.searchableFields} onChange={(value) => setIndexForm({ ...indexForm, searchableFields: value })} />
          </FormRow>
          <Button
            loading={busy}
            disabled={!indexForm.indexName.trim() || !indexForm.displayName.trim()}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/data-platform/search/indices', {
                    method: 'POST',
                    body: JSON.stringify({
                      indexName: indexForm.indexName,
                      displayName: indexForm.displayName,
                      searchableFields: indexForm.searchableFields,
                    }),
                  });
                },
                'Search index saved.',
                'Failed to save search index',
              )
            }
          >
            Save search index
          </Button>
        </Can>
        <Can anyOf="data-platform:query:search">
          <FormRow>
            <TextField label="Search query" value={searchForm.q} onChange={(value) => setSearchForm({ ...searchForm, q: value })} />
            <TextField label="Index (optional)" value={searchForm.index} onChange={(value) => setSearchForm({ ...searchForm, index: value })} />
            <div style={{ display: 'flex', alignItems: 'flex-end' }}>
              <Button variant="outline" loading={busy} disabled={!searchForm.q.trim()} onClick={() => void executeSearch()}>
                Search
              </Button>
            </div>
          </FormRow>
        </Can>
        {searchResult ? (
          <DataTable
            headers={['Type', 'Title', 'Subtitle']}
            rows={searchResult.hits.map((hit) => [hit.type, hit.title, hit.subtitle ?? '-'])}
            empty={`No results (total ${searchResult.total}).`}
          />
        ) : null}
      </Panel>
    </Stack>
  );
}
