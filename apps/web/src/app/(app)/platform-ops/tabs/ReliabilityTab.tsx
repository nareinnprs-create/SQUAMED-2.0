'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, Stack } from '@squamed/ui';
import { Can } from '@/components/can';
import { DataTable, FormRow, Notice, Panel, RowActions, SelectField, TextField, errorMessage, formatDate, toNumber, type ApiFetch } from '../shared';

interface DrConfig {
  id: string;
  rtoMinutes: number;
  rpoMinutes: number;
  primaryRegion: string | null;
  drRegion: string | null;
  backupCron: string;
  backupType: string;
  retentionDays: number;
  lastDrillAt: string | null;
}

interface BackupDrill {
  id: string;
  backupType: string;
  backupAt: string;
  restoreStartedAt: string | null;
  restoreCompletedAt: string | null;
  rtoMinutes: number | null;
  rpoMinutes: number | null;
  status: string;
  notes: string | null;
}

interface ChecklistItem {
  id: string;
  hospitalId: string | null;
  checklistType: string;
  itemKey: string;
  title: string;
  status: string;
  owner: string | null;
  sortOrder: number;
}

interface QueueItem {
  id: string;
  module: string;
  operation: string;
  idempotencyKey: string;
  status: string;
  resolution: string | null;
  occurredAt: string;
}

interface IdempotencyResult {
  idempotencyKey: string;
  queued: boolean;
  queuedStatus: string | null;
  replayed: boolean;
  duplicate: boolean;
}

export function ReliabilityTab({ apiFetch }: { apiFetch: ApiFetch }) {
  const [drConfigs, setDrConfigs] = useState<DrConfig[]>([]);
  const [drills, setDrills] = useState<BackupDrill[]>([]);
  const [checklist, setChecklist] = useState<ChecklistItem[]>([]);
  const [queue, setQueue] = useState<QueueItem[]>([]);
  const [dlq, setDlq] = useState<QueueItem[]>([]);
  const [idempotency, setIdempotency] = useState<IdempotencyResult | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [drForm, setDrForm] = useState({
    rtoMinutes: '60',
    rpoMinutes: '15',
    primaryRegion: 'ap-south-1',
    drRegion: 'ap-south-2',
    backupCron: '0 0 2 * * *',
    backupType: 'FULL',
    retentionDays: '30',
  });
  const [drillType, setDrillType] = useState('FULL');
  const [idemKey, setIdemKey] = useState('');
  const [restoreResult, setRestoreResult] = useState<{ detail: string; totalRows: number; status: string; rtoMinutes: number | null } | null>(null);

  const load = useCallback(async () => {
    try {
      const [drData, drillData, checklistData, queueData, dlqData] = await Promise.all([
        apiFetch<DrConfig[]>('/platform-ops/reliability/dr-config'),
        apiFetch<BackupDrill[]>('/platform-ops/reliability/backup-drills'),
        apiFetch<ChecklistItem[]>('/platform-ops/reliability/checklists?type=FAILOVER'),
        apiFetch<QueueItem[]>('/platform-ops/reliability/queue'),
        apiFetch<QueueItem[]>('/platform-ops/reliability/dlq'),
      ]);
      setDrConfigs(drData);
      setDrills(drillData);
      setChecklist(checklistData);
      setQueue(queueData);
      setDlq(dlqData);
      setError(null);
    } catch (e) {
      setError(errorMessage(e, 'Failed to load reliability data'));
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

  async function checkIdempotency() {
    if (!idemKey.trim()) return;
    setBusy(true);
    setError(null);
    try {
      setIdempotency(
        await apiFetch<IdempotencyResult>('/platform-ops/reliability/idempotency/check', {
          method: 'POST',
          body: JSON.stringify({ idempotencyKey: idemKey }),
        }),
      );
    } catch (e) {
      setError(errorMessage(e, 'Failed to check idempotency key'));
    } finally {
      setBusy(false);
    }
  }

  return (
    <Stack gap={16}>
      <Notice error={error} notice={notice} />

      <Panel
        title="DR restore drill"
        description="Verifies key tables are readable, records RTO/RPO and marks the DR config drill time."
        actions={
          <Can anyOf="platform-ops:manage:reliability">
            <Button
              size="sm"
              loading={busy}
              onClick={() =>
                void run(
                  async () => {
                    const result = await apiFetch<{ detail: string; totalRows: number; drill: { status: string; rtoMinutes: number | null } }>(
                      '/platform-ops/reliability/backup-drills/restore-drill',
                      { method: 'POST', body: JSON.stringify({ backupType: 'FULL', notes: 'Restore drill from platform ops' }) },
                    );
                    setRestoreResult({ detail: result.detail, totalRows: result.totalRows, status: result.drill.status, rtoMinutes: result.drill.rtoMinutes });
                  },
                  'Restore drill completed.',
                  'Restore drill failed',
                )
              }
            >
              Run restore drill
            </Button>
          </Can>
        }
      >
        {restoreResult ? (
          <div style={{ fontSize: 13 }}>
            Status: <Badge variant={restoreResult.status === 'PASS' ? 'success' : 'critical'}>{restoreResult.status}</Badge> - {restoreResult.detail} (RTO {restoreResult.rtoMinutes ?? '-'} min)
          </div>
        ) : (
          <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Run a restore drill to verify backup readability and record RTO.</div>
        )}
      </Panel>

      <Panel title="DR configuration and backup schedule" description="RTO/RPO targets, regions, backup cron and retention.">
        <DataTable
          headers={['RTO min', 'RPO min', 'Primary', 'DR', 'Backup cron', 'Type', 'Retention days', 'Last drill']}
          rows={drConfigs.map((row) => [
            row.rtoMinutes,
            row.rpoMinutes,
            row.primaryRegion ?? '-',
            row.drRegion ?? '-',
            row.backupCron,
            row.backupType,
            row.retentionDays,
            formatDate(row.lastDrillAt),
          ])}
          empty="No DR configuration yet."
        />
        <Can anyOf="platform-ops:manage:reliability">
          <FormRow>
            <TextField label="RTO (min)" value={drForm.rtoMinutes} onChange={(value) => setDrForm({ ...drForm, rtoMinutes: value })} />
            <TextField label="RPO (min)" value={drForm.rpoMinutes} onChange={(value) => setDrForm({ ...drForm, rpoMinutes: value })} />
            <TextField label="Primary region" value={drForm.primaryRegion} onChange={(value) => setDrForm({ ...drForm, primaryRegion: value })} />
            <TextField label="DR region" value={drForm.drRegion} onChange={(value) => setDrForm({ ...drForm, drRegion: value })} />
            <TextField label="Backup cron" value={drForm.backupCron} onChange={(value) => setDrForm({ ...drForm, backupCron: value })} />
            <SelectField
              label="Backup type"
              value={drForm.backupType}
              onChange={(value) => setDrForm({ ...drForm, backupType: value })}
              options={[
                { value: 'FULL', label: 'Full' },
                { value: 'INCREMENTAL', label: 'Incremental' },
                { value: 'SNAPSHOT', label: 'Snapshot' },
              ]}
            />
            <TextField label="Retention days" value={drForm.retentionDays} onChange={(value) => setDrForm({ ...drForm, retentionDays: value })} />
          </FormRow>
          <Button
            loading={busy}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/platform-ops/reliability/dr-config', {
                    method: 'POST',
                    body: JSON.stringify({
                      rtoMinutes: toNumber(drForm.rtoMinutes, 60),
                      rpoMinutes: toNumber(drForm.rpoMinutes, 15),
                      primaryRegion: drForm.primaryRegion || undefined,
                      drRegion: drForm.drRegion || undefined,
                      backupCron: drForm.backupCron,
                      backupType: drForm.backupType,
                      retentionDays: toNumber(drForm.retentionDays, 30),
                    }),
                  });
                },
                'DR configuration saved.',
                'Failed to save DR configuration',
              )
            }
          >
            Save DR config
          </Button>
        </Can>
      </Panel>

      <Panel title="Backup-restore drills" description="Record backup/restore drills and complete them with measured RTO/RPO.">
        <DataTable
          headers={['Backup type', 'Backup at', 'Restore completed', 'RTO min', 'RPO min', 'Status', 'Actions']}
          rows={drills.map((row) => [
            row.backupType,
            formatDate(row.backupAt),
            formatDate(row.restoreCompletedAt),
            row.rtoMinutes ?? '-',
            row.rpoMinutes ?? '-',
            <Badge key={row.id} variant={row.status === 'PASS' ? 'success' : row.status === 'FAIL' ? 'critical' : 'warning'}>
              {row.status}
            </Badge>,
            <Can key={`${row.id}-actions`} anyOf="platform-ops:manage:reliability">
              {row.status !== 'PASS' && row.status !== 'FAIL' ? (
                <RowActions>
                  <Button
                    size="sm"
                    loading={busy}
                    onClick={() =>
                      void run(
                        async () => {
                          const now = new Date().toISOString();
                          await apiFetch(`/platform-ops/reliability/backup-drills/${row.id}/complete`, {
                            method: 'POST',
                            body: JSON.stringify({
                              restoreStartedAt: now,
                              restoreCompletedAt: now,
                              status: 'PASS',
                              notes: 'Restore verified from platform ops console',
                            }),
                          });
                        },
                        'Drill completed.',
                        'Failed to complete drill',
                      )
                    }
                  >
                    Mark passed
                  </Button>
                  <Button
                    size="sm"
                    variant="danger"
                    loading={busy}
                    onClick={() =>
                      void run(
                        async () => {
                          await apiFetch(`/platform-ops/reliability/backup-drills/${row.id}/complete`, {
                            method: 'POST',
                            body: JSON.stringify({ status: 'FAIL', notes: 'Drill failed from platform ops console' }),
                          });
                        },
                        'Drill marked failed.',
                        'Failed to update drill',
                      )
                    }
                  >
                    Mark failed
                  </Button>
                </RowActions>
              ) : null}
            </Can>,
          ])}
          empty="No backup-restore drills recorded."
        />
        <Can anyOf="platform-ops:manage:reliability">
          <FormRow>
            <SelectField
              label="Backup type"
              value={drillType}
              onChange={setDrillType}
              options={[
                { value: 'FULL', label: 'Full' },
                { value: 'INCREMENTAL', label: 'Incremental' },
                { value: 'SNAPSHOT', label: 'Snapshot' },
              ]}
            />
          </FormRow>
          <Button
            loading={busy}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/platform-ops/reliability/backup-drills', {
                    method: 'POST',
                    body: JSON.stringify({ backupType: drillType, backupAt: new Date().toISOString(), status: 'PENDING' }),
                  });
                },
                'Backup drill scheduled.',
                'Failed to schedule drill',
              )
            }
          >
            Schedule drill
          </Button>
        </Can>
      </Panel>

      <Panel title="Failover checklist" description="Ordered steps for regional failover; completing an item records the check timestamp.">
        <DataTable
          headers={['Step', 'Key', 'Title', 'Status', 'Owner', 'Actions']}
          rows={checklist.map((row) => [
            row.sortOrder,
            row.itemKey,
            row.title,
            <Badge key={row.id} variant={row.status === 'DONE' || row.status === 'PASSED' ? 'success' : row.status === 'BLOCKED' ? 'critical' : 'warning'}>
              {row.status}
            </Badge>,
            row.owner ?? '-',
            <Can key={`${row.id}-actions`} anyOf="platform-ops:manage:reliability">
              <RowActions>
                <Button
                  size="sm"
                  loading={busy}
                  onClick={() =>
                    void run(
                      async () => {
                        await apiFetch(`/platform-ops/reliability/checklists/${row.id}`, {
                          method: 'PATCH',
                          body: JSON.stringify({ status: 'DONE' }),
                        });
                      },
                      'Checklist step completed.',
                      'Failed to update checklist step',
                    )
                  }
                >
                  Done
                </Button>
                <Button
                  size="sm"
                  variant="outline"
                  loading={busy}
                  onClick={() =>
                    void run(
                      async () => {
                        await apiFetch(`/platform-ops/reliability/checklists/${row.id}`, {
                          method: 'PATCH',
                          body: JSON.stringify({ status: 'PENDING' }),
                        });
                      },
                      'Checklist step reset.',
                      'Failed to update checklist step',
                    )
                  }
                >
                  Reset
                </Button>
              </RowActions>
            </Can>,
          ])}
          empty="No failover checklist items."
        />
      </Panel>

      <Panel title="Queue, DLQ and idempotency" description="Inspect degraded-mode queued writes, move to DLQ, retry, and check idempotency keys.">
        <DataTable
          headers={['Module', 'Operation', 'Idempotency key', 'Status', 'Resolution', 'Occurred', 'Actions']}
          rows={queue.map((row) => [
            row.module,
            row.operation,
            row.idempotencyKey,
            row.status,
            row.resolution ?? '-',
            formatDate(row.occurredAt),
            <Can key={`${row.id}-actions`} anyOf="platform-ops:manage:reliability">
              <RowActions>
                {row.status === 'DEAD_LETTER' || row.status === 'REJECTED' ? (
                  <Button
                    size="sm"
                    loading={busy}
                    onClick={() =>
                      void run(
                        async () => {
                          await apiFetch(`/platform-ops/reliability/queue/${row.id}/retry`, { method: 'POST', body: '{}' });
                        },
                        'Queue item requeued.',
                        'Failed to retry queue item',
                      )
                    }
                  >
                    Retry
                  </Button>
                ) : (
                  <Button
                    size="sm"
                    variant="danger"
                    loading={busy}
                    onClick={() =>
                      void run(
                        async () => {
                          await apiFetch(`/platform-ops/reliability/queue/${row.id}/dead-letter`, {
                            method: 'POST',
                            body: JSON.stringify({ reason: 'Moved to DLQ from platform ops' }),
                          });
                        },
                        'Queue item moved to DLQ.',
                        'Failed to move item to DLQ',
                      )
                    }
                  >
                    Dead-letter
                  </Button>
                )}
              </RowActions>
            </Can>,
          ])}
          empty="No queued writes."
        />
        <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Dead-letter queue: {dlq.length} item(s)</div>
        <FormRow>
          <TextField label="Idempotency key" value={idemKey} onChange={setIdemKey} />
          <div style={{ display: 'flex', alignItems: 'flex-end' }}>
            <Button variant="outline" loading={busy} disabled={!idemKey.trim()} onClick={() => void checkIdempotency()}>
              Check idempotency
            </Button>
          </div>
        </FormRow>
        {idempotency ? (
          <div style={{ fontSize: 13 }}>
            Key <strong>{idempotency.idempotencyKey}</strong>: queued={String(idempotency.queued)} ({idempotency.queuedStatus ?? '-'}), replayed=
            {String(idempotency.replayed)}, duplicate=<strong>{String(idempotency.duplicate)}</strong>
          </div>
        ) : null}
      </Panel>
    </Stack>
  );
}
