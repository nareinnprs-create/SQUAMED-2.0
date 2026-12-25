'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  Modal,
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
  Textarea,
  t,
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { formatIndianDate, formatIndianDateTime } from '@/lib/format-inr';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const TABS = [
  'Source mappings',
  'Batches',
  'Row errors',
  'Dual-run comparison',
  'Cutover checklist',
  'Rollback plans',
];
const ENTITY_TYPES = ['PATIENT', 'DOCTOR', 'ITEM', 'PRICE', 'PAYER', 'ENCOUNTER', 'CHARGE'];
const CATEGORIES = ['DATA', 'CLINICAL', 'BILLING', 'INFRA', 'TRAINING'];

interface Mapping {
  id: string;
  hospitalId: string;
  sourceSystem: string;
  entityType: string;
  sourceField: string;
  targetField: string;
  transformRule?: string | null;
  status: string;
  notes?: string | null;
}

interface Batch {
  id: string;
  hospitalId: string;
  batchNumber: string;
  sourceSystem: string;
  entityType: string;
  totalRows: number;
  processedRows: number;
  succeededRows: number;
  failedRows: number;
  status: string;
  startedAt?: string | null;
  completedAt?: string | null;
  notes?: string | null;
}

interface RowError {
  id: string;
  hospitalId: string;
  batchId: string;
  rowNumber: number;
  sourceKey?: string | null;
  errorMessage: string;
  status: string;
  resolvedBy?: string | null;
  resolvedAt?: string | null;
  notes?: string | null;
}

interface DualRun {
  id: string;
  hospitalId: string;
  comparisonDate: string;
  module: string;
  sourceTotal: number;
  targetTotal: number;
  variance: number;
  status: string;
  reviewedBy?: string | null;
  notes?: string | null;
}

interface CutoverItem {
  id: string;
  hospitalId: string;
  goLiveDate?: string | null;
  itemCode: string;
  itemName: string;
  category: string;
  status: string;
  owner?: string | null;
  dueDate?: string | null;
  evidenceReference?: string | null;
  notes?: string | null;
}

interface RollbackPlan {
  id: string;
  hospitalId: string;
  planName: string;
  triggerCondition?: string | null;
  rollbackSteps?: unknown;
  status: string;
  testedAt?: string | null;
  approvedBy?: string | null;
  notes?: string | null;
}

interface Summary {
  openBatches: number;
  openRowErrors: number;
  dualRunVariances: number;
  cutoverBlocked: number;
  cutoverPending: number;
  approvedRollbackPlans: number;
}

type ModalKind = 'mapping' | 'batch' | 'error' | 'dual' | 'cutover' | 'rollback' | null;

function statusVariant(status: string): BadgeVariant {
  if (['ACTIVE', 'APPROVED', 'COMPLETED', 'RECONCILED', 'MATCH', 'RESOLVED', 'TESTED'].includes(status)) return 'success';
  if (['DRAFT', 'CREATED', 'RUNNING', 'PENDING', 'IN_PROGRESS', 'OPEN', 'REVIEW'].includes(status)) return 'warning';
  if (['FAILED', 'VARIANCE', 'BLOCKED'].includes(status)) return 'critical';
  return 'neutral';
}

function label(value: string | null | undefined): string {
  if (!value) return '-';
  return value.replace(/_/g, ' ').toLowerCase().replace(/^\w/, (c) => c.toUpperCase());
}

function SummaryCard({ label: cardLabel, value }: { label: string; value: string | number }) {
  return (
    <div
      style={{
        border: '1px solid var(--sq-border)',
        borderRadius: 8,
        padding: '10px 14px',
        minWidth: 140,
        flex: '1 1 140px',
        background: 'var(--sq-surface)',
      }}
    >
      <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{cardLabel}</div>
      <div style={{ fontSize: 20, fontWeight: 700 }}>{value}</div>
    </div>
  );
}

export function MigrationOpsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState('Source mappings');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [mappings, setMappings] = useState<Mapping[]>([]);
  const [batches, setBatches] = useState<Batch[]>([]);
  const [errors, setErrors] = useState<RowError[]>([]);
  const [dualRuns, setDualRuns] = useState<DualRun[]>([]);
  const [cutover, setCutover] = useState<CutoverItem[]>([]);
  const [rollbacks, setRollbacks] = useState<RollbackPlan[]>([]);
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [modal, setModal] = useState<ModalKind>(null);

  const load = useCallback(async () => {
    try {
      const [sum, map, bat, err, dual, cut, rob] = await Promise.all([
        apiFetch<Summary>('/migration-ops/summary').catch(() => null),
        apiFetch<Mapping[]>('/migration-ops/mappings').catch(() => [] as Mapping[]),
        apiFetch<Batch[]>('/migration-ops/batches').catch(() => [] as Batch[]),
        apiFetch<RowError[]>('/migration-ops/errors').catch(() => [] as RowError[]),
        apiFetch<DualRun[]>('/migration-ops/dual-run').catch(() => [] as DualRun[]),
        apiFetch<CutoverItem[]>('/migration-ops/cutover').catch(() => [] as CutoverItem[]),
        apiFetch<RollbackPlan[]>('/migration-ops/rollback-plans').catch(() => [] as RollbackPlan[]),
      ]);
      setSummary(sum);
      setMappings(Array.isArray(map) ? map : []);
      setBatches(Array.isArray(bat) ? bat : []);
      setErrors(Array.isArray(err) ? err : []);
      setDualRuns(Array.isArray(dual) ? dual : []);
      setCutover(Array.isArray(cut) ? cut : []);
      setRollbacks(Array.isArray(rob) ? rob : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load migration operations');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['migrationops'], load);

  async function send(path: string, method: string, body: unknown, key: string, done: string): Promise<boolean> {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: body === undefined ? undefined : JSON.stringify(body) });
      setNotice(done);
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : done);
      return false;
    } finally {
      setBusy(null);
    }
  }

  const [mappingForm, setMappingForm] = useState({
    sourceSystem: '',
    entityType: 'PATIENT',
    sourceField: '',
    targetField: '',
    transformRule: '',
    notes: '',
  });
  const [batchForm, setBatchForm] = useState({
    batchNumber: '',
    sourceSystem: '',
    entityType: 'PATIENT',
    totalRows: '0',
    notes: '',
  });
  const [errorForm, setErrorForm] = useState({
    batchId: '',
    rowNumber: '1',
    sourceKey: '',
    errorMessage: '',
    notes: '',
  });
  const [dualForm, setDualForm] = useState({
    comparisonDate: '',
    module: '',
    sourceTotal: '0',
    targetTotal: '0',
    notes: '',
  });
  const [cutoverForm, setCutoverForm] = useState({
    itemCode: '',
    itemName: '',
    category: 'DATA',
    goLiveDate: '',
    owner: '',
    dueDate: '',
    evidenceReference: '',
    notes: '',
  });
  const [rollbackForm, setRollbackForm] = useState({
    planName: '',
    triggerCondition: '',
    rollbackSteps: '',
    notes: '',
  });

  async function createMapping() {
    if (!mappingForm.sourceSystem.trim() || !mappingForm.sourceField.trim() || !mappingForm.targetField.trim()) {
      setError('Source system, source field and target field are required.');
      return;
    }
    const ok = await send(
      '/migration-ops/mappings',
      'POST',
      {
        sourceSystem: mappingForm.sourceSystem.trim(),
        entityType: mappingForm.entityType,
        sourceField: mappingForm.sourceField.trim(),
        targetField: mappingForm.targetField.trim(),
        transformRule: mappingForm.transformRule.trim() || undefined,
        notes: mappingForm.notes.trim() || undefined,
      },
      'mapping',
      'Source mapping created',
    );
    if (ok) {
      setModal(null);
      setMappingForm({ sourceSystem: '', entityType: 'PATIENT', sourceField: '', targetField: '', transformRule: '', notes: '' });
    }
  }

  async function createBatch() {
    if (!batchForm.batchNumber.trim() || !batchForm.sourceSystem.trim()) {
      setError('Batch number and source system are required.');
      return;
    }
    const totalRows = Number(batchForm.totalRows);
    const ok = await send(
      '/migration-ops/batches',
      'POST',
      {
        batchNumber: batchForm.batchNumber.trim(),
        sourceSystem: batchForm.sourceSystem.trim(),
        entityType: batchForm.entityType,
        totalRows: Number.isFinite(totalRows) ? totalRows : 0,
        notes: batchForm.notes.trim() || undefined,
      },
      'batch',
      'Migration batch created',
    );
    if (ok) {
      setModal(null);
      setBatchForm({ batchNumber: '', sourceSystem: '', entityType: 'PATIENT', totalRows: '0', notes: '' });
    }
  }

  async function createRowError() {
    if (!errorForm.batchId.trim() || !errorForm.errorMessage.trim()) {
      setError('Batch ID and error message are required.');
      return;
    }
    const rowNumber = Number(errorForm.rowNumber);
    const ok = await send(
      '/migration-ops/errors',
      'POST',
      {
        batchId: errorForm.batchId.trim(),
        rowNumber: Number.isFinite(rowNumber) ? rowNumber : 1,
        sourceKey: errorForm.sourceKey.trim() || undefined,
        errorMessage: errorForm.errorMessage.trim(),
        notes: errorForm.notes.trim() || undefined,
      },
      'error',
      'Row error recorded',
    );
    if (ok) {
      setModal(null);
      setErrorForm({ batchId: '', rowNumber: '1', sourceKey: '', errorMessage: '', notes: '' });
    }
  }

  async function createDualRun() {
    if (!dualForm.comparisonDate || !dualForm.module.trim()) {
      setError('Comparison date and module are required.');
      return;
    }
    const sourceTotal = Number(dualForm.sourceTotal);
    const targetTotal = Number(dualForm.targetTotal);
    const ok = await send(
      '/migration-ops/dual-run',
      'POST',
      {
        comparisonDate: dualForm.comparisonDate,
        module: dualForm.module.trim(),
        sourceTotal: Number.isFinite(sourceTotal) ? sourceTotal : 0,
        targetTotal: Number.isFinite(targetTotal) ? targetTotal : 0,
        notes: dualForm.notes.trim() || undefined,
      },
      'dual',
      'Dual-run comparison recorded',
    );
    if (ok) {
      setModal(null);
      setDualForm({ comparisonDate: '', module: '', sourceTotal: '0', targetTotal: '0', notes: '' });
    }
  }

  async function createCutover() {
    if (!cutoverForm.itemCode.trim() || !cutoverForm.itemName.trim()) {
      setError('Item code and item name are required.');
      return;
    }
    const ok = await send(
      '/migration-ops/cutover',
      'POST',
      {
        itemCode: cutoverForm.itemCode.trim(),
        itemName: cutoverForm.itemName.trim(),
        category: cutoverForm.category,
        goLiveDate: cutoverForm.goLiveDate || undefined,
        owner: cutoverForm.owner.trim() || undefined,
        dueDate: cutoverForm.dueDate || undefined,
        evidenceReference: cutoverForm.evidenceReference.trim() || undefined,
        notes: cutoverForm.notes.trim() || undefined,
      },
      'cutover',
      'Cutover item created',
    );
    if (ok) {
      setModal(null);
      setCutoverForm({ itemCode: '', itemName: '', category: 'DATA', goLiveDate: '', owner: '', dueDate: '', evidenceReference: '', notes: '' });
    }
  }

  async function createRollback() {
    if (!rollbackForm.planName.trim() || !rollbackForm.triggerCondition.trim()) {
      setError('Plan name and trigger condition are required.');
      return;
    }
    const steps = rollbackForm.rollbackSteps
      .split('\n')
      .map((line) => line.trim())
      .filter(Boolean);
    const ok = await send(
      '/migration-ops/rollback-plans',
      'POST',
      {
        planName: rollbackForm.planName.trim(),
        triggerCondition: rollbackForm.triggerCondition.trim(),
        rollbackSteps: steps,
        notes: rollbackForm.notes.trim() || undefined,
      },
      'rollback',
      'Rollback plan created',
    );
    if (ok) {
      setModal(null);
      setRollbackForm({ planName: '', triggerCondition: '', rollbackSteps: '', notes: '' });
    }
  }

  function mappingActions(status: string): Array<{ status: string; label: string }> {
    if (status === 'DRAFT') return [{ status: 'APPROVED', label: 'Approve' }];
    if (status === 'APPROVED') return [{ status: 'ACTIVE', label: 'Activate' }];
    return [];
  }

  function batchActions(status: string): Array<{ status: string; label: string }> {
    if (status === 'CREATED') return [{ status: 'RUNNING', label: 'Start' }, { status: 'FAILED', label: 'Fail' }];
    if (status === 'RUNNING') return [{ status: 'COMPLETED', label: 'Complete' }, { status: 'FAILED', label: 'Fail' }];
    if (status === 'FAILED') return [{ status: 'RUNNING', label: 'Retry' }];
    if (status === 'COMPLETED') return [{ status: 'RECONCILED', label: 'Reconcile' }];
    return [];
  }

  function errorActions(status: string): Array<{ status: string; label: string }> {
    if (status === 'OPEN') return [{ status: 'RESOLVED', label: 'Resolve' }, { status: 'IGNORED', label: 'Ignore' }];
    return [{ status: 'OPEN', label: 'Reopen' }];
  }

  function dualActions(status: string): Array<{ status: string; label: string }> {
    if (status === 'VARIANCE') return [{ status: 'REVIEW', label: 'Review' }, { status: 'MATCH', label: 'Mark match' }];
    if (status === 'REVIEW') return [{ status: 'MATCH', label: 'Mark match' }, { status: 'VARIANCE', label: 'Flag variance' }];
    return [];
  }

  function cutoverActions(status: string): Array<{ status: string; label: string }> {
    if (status === 'PENDING') return [{ status: 'IN_PROGRESS', label: 'Start' }, { status: 'BLOCKED', label: 'Block' }];
    if (status === 'IN_PROGRESS') return [{ status: 'COMPLETED', label: 'Complete' }, { status: 'BLOCKED', label: 'Block' }];
    if (status === 'BLOCKED') return [{ status: 'IN_PROGRESS', label: 'Unblock' }];
    return [{ status: 'PENDING', label: 'Reopen' }];
  }

  function rollbackActions(status: string): Array<{ status: string; label: string }> {
    if (status === 'DRAFT') return [{ status: 'APPROVED', label: 'Approve plan' }];
    if (status === 'APPROVED') return [{ status: 'TESTED', label: 'Mark tested' }];
    return [];
  }

  return (
    <div>
      <PageHeader
        title={t('Legacy migration & dual-run workbench')}
        description={t('Source mappings, migration batches, row errors, dual-run reconciliation, cutover and rollback readiness.')}
      />
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack direction="row" gap={10} wrap style={{ marginBottom: 14 }}>
        <SummaryCard label={t('Open batches')} value={summary?.openBatches ?? 0} />
        <SummaryCard label={t('Open row errors')} value={summary?.openRowErrors ?? 0} />
        <SummaryCard label={t('Dual-run variances')} value={summary?.dualRunVariances ?? 0} />
        <SummaryCard label={t('Cutover blocked')} value={summary?.cutoverBlocked ?? 0} />
        <SummaryCard label={t('Cutover pending')} value={summary?.cutoverPending ?? 0} />
        <SummaryCard label={t('Approved rollback plans')} value={summary?.approvedRollbackPlans ?? 0} />
      </Stack>

      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
        {TABS.map((name) => (
          <button
            key={name}
            type="button"
            onClick={() => setTab(name)}
            style={{
              padding: '7px 14px',
              border: '1px solid var(--sq-border)',
              borderRadius: 8,
              background: tab === name ? 'var(--sq-primary-soft)' : 'var(--sq-surface)',
              color: 'var(--sq-fg)',
              fontWeight: 600,
              fontSize: 13,
              fontFamily: 'inherit',
              cursor: 'pointer',
            }}
          >
            {name}
          </button>
        ))}
      </div>

      <div style={{ height: 16 }} />

      {tab === 'Source mappings' ? (
        <Stack gap={12}>
          <Can anyOf="migrationops:write:batch">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setModal('mapping')}>
                {t('New source mapping')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Source system')}</TableHead>
                  <TableHead>{t('Entity')}</TableHead>
                  <TableHead>{t('Source field')}</TableHead>
                  <TableHead>{t('Target field')}</TableHead>
                  <TableHead>{t('Transform')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {mappings.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No source mappings recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  mappings.map((mapping) => (
                    <TableRow key={mapping.id}>
                      <TableCell>
                        <strong>{mapping.sourceSystem}</strong>
                      </TableCell>
                      <TableCell>{label(mapping.entityType)}</TableCell>
                      <TableCell>{mapping.sourceField}</TableCell>
                      <TableCell>{mapping.targetField}</TableCell>
                      <TableCell>{mapping.transformRule ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(mapping.status)}>{label(mapping.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="migrationops:write:batch">
                          <Stack direction="row" gap={6} wrap>
                            {mappingActions(mapping.status).map((action) => (
                              <Button
                                key={action.status}
                                size="sm"
                                variant="outline"
                                loading={busy === `mapping-${mapping.id}-${action.status}`}
                                onClick={() =>
                                  void send(
                                    `/migration-ops/mappings/${mapping.id}/status`,
                                    'PATCH',
                                    { status: action.status },
                                    `mapping-${mapping.id}-${action.status}`,
                                    `Mapping ${action.status.toLowerCase()}`,
                                  )
                                }
                              >
                                {action.label}
                              </Button>
                            ))}
                          </Stack>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Batches' ? (
        <Stack gap={12}>
          <Can anyOf="migrationops:write:batch">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setModal('batch')}>
                {t('New batch')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Batch')}</TableHead>
                  <TableHead>{t('Source')}</TableHead>
                  <TableHead>{t('Entity')}</TableHead>
                  <TableHead>{t('Progress')}</TableHead>
                  <TableHead>{t('Failed')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Completed')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {batches.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No migration batches recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  batches.map((batch) => (
                    <TableRow key={batch.id}>
                      <TableCell>
                        <strong>{batch.batchNumber}</strong>
                      </TableCell>
                      <TableCell>{batch.sourceSystem}</TableCell>
                      <TableCell>{label(batch.entityType)}</TableCell>
                      <TableCell>
                        {batch.processedRows}/{batch.totalRows} ({batch.succeededRows} ok)
                      </TableCell>
                      <TableCell>{batch.failedRows}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(batch.status)}>{label(batch.status)}</Badge>
                      </TableCell>
                      <TableCell>{batch.completedAt ? formatIndianDateTime(batch.completedAt) : '-'}</TableCell>
                      <TableCell>
                        <Can anyOf="migrationops:write:batch">
                          <Stack direction="row" gap={6} wrap>
                            {batchActions(batch.status).map((action) => (
                              <Button
                                key={action.status}
                                size="sm"
                                variant={action.status === 'FAILED' ? 'outline' : 'primary'}
                                loading={busy === `batch-${batch.id}-${action.status}`}
                                onClick={() =>
                                  void send(
                                    `/migration-ops/batches/${batch.id}/status`,
                                    'PATCH',
                                    { status: action.status },
                                    `batch-${batch.id}-${action.status}`,
                                    `Batch ${action.status.toLowerCase()}`,
                                  )
                                }
                              >
                                {action.label}
                              </Button>
                            ))}
                          </Stack>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Row errors' ? (
        <Stack gap={12}>
          <Can anyOf="migrationops:write:batch">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setModal('error')}>
                {t('New row error')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Batch')}</TableHead>
                  <TableHead>{t('Row')}</TableHead>
                  <TableHead>{t('Source key')}</TableHead>
                  <TableHead>{t('Error')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Resolved')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {errors.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No row errors recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  errors.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.batchId.slice(0, 8)}</TableCell>
                      <TableCell>{row.rowNumber}</TableCell>
                      <TableCell>{row.sourceKey ?? '-'}</TableCell>
                      <TableCell>{row.errorMessage}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(row.status)}>{label(row.status)}</Badge>
                      </TableCell>
                      <TableCell>{row.resolvedAt ? formatIndianDateTime(row.resolvedAt) : '-'}</TableCell>
                      <TableCell>
                        <Can anyOf="migrationops:write:batch">
                          <Stack direction="row" gap={6} wrap>
                            {errorActions(row.status).map((action) => (
                              <Button
                                key={action.status}
                                size="sm"
                                variant="outline"
                                loading={busy === `error-${row.id}-${action.status}`}
                                onClick={() =>
                                  void send(
                                    `/migration-ops/errors/${row.id}/status`,
                                    'PATCH',
                                    { status: action.status },
                                    `error-${row.id}-${action.status}`,
                                    `Row error ${action.status.toLowerCase()}`,
                                  )
                                }
                              >
                                {action.label}
                              </Button>
                            ))}
                          </Stack>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Dual-run comparison' ? (
        <Stack gap={12}>
          <Can anyOf="migrationops:write:batch">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setModal('dual')}>
                {t('New comparison')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Date')}</TableHead>
                  <TableHead>{t('Module')}</TableHead>
                  <TableHead>{t('Source total')}</TableHead>
                  <TableHead>{t('Target total')}</TableHead>
                  <TableHead>{t('Variance')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {dualRuns.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No dual-run comparisons recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  dualRuns.map((run) => (
                    <TableRow key={run.id}>
                      <TableCell>{formatIndianDate(run.comparisonDate)}</TableCell>
                      <TableCell>
                        <strong>{run.module}</strong>
                      </TableCell>
                      <TableCell>{run.sourceTotal}</TableCell>
                      <TableCell>{run.targetTotal}</TableCell>
                      <TableCell>{run.variance}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(run.status)}>{label(run.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="migrationops:write:batch">
                          <Stack direction="row" gap={6} wrap>
                            {dualActions(run.status).map((action) => (
                              <Button
                                key={action.status}
                                size="sm"
                                variant="outline"
                                loading={busy === `dual-${run.id}-${action.status}`}
                                onClick={() =>
                                  void send(
                                    `/migration-ops/dual-run/${run.id}/status`,
                                    'PATCH',
                                    { status: action.status },
                                    `dual-${run.id}-${action.status}`,
                                    `Comparison ${action.status.toLowerCase()}`,
                                  )
                                }
                              >
                                {action.label}
                              </Button>
                            ))}
                          </Stack>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Cutover checklist' ? (
        <Stack gap={12}>
          <Can anyOf="migrationops:write:batch">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setModal('cutover')}>
                {t('New cutover item')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Code')}</TableHead>
                  <TableHead>{t('Item')}</TableHead>
                  <TableHead>{t('Category')}</TableHead>
                  <TableHead>{t('Owner')}</TableHead>
                  <TableHead>{t('Due')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Evidence')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {cutover.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No cutover checklist items recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  cutover.map((item) => (
                    <TableRow key={item.id}>
                      <TableCell>
                        <strong>{item.itemCode}</strong>
                      </TableCell>
                      <TableCell>{item.itemName}</TableCell>
                      <TableCell>{label(item.category)}</TableCell>
                      <TableCell>{item.owner ?? '-'}</TableCell>
                      <TableCell>{formatIndianDate(item.dueDate)}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(item.status)}>{label(item.status)}</Badge>
                      </TableCell>
                      <TableCell>{item.evidenceReference ?? '-'}</TableCell>
                      <TableCell>
                        <Can anyOf="migrationops:approve:cutover">
                          <Stack direction="row" gap={6} wrap>
                            {cutoverActions(item.status).map((action) => (
                              <Button
                                key={action.status}
                                size="sm"
                                variant="outline"
                                loading={busy === `cutover-${item.id}-${action.status}`}
                                onClick={() =>
                                  void send(
                                    `/migration-ops/cutover/${item.id}/status`,
                                    'PATCH',
                                    { status: action.status },
                                    `cutover-${item.id}-${action.status}`,
                                    `Cutover item ${action.status.toLowerCase()}`,
                                  )
                                }
                              >
                                {action.label}
                              </Button>
                            ))}
                          </Stack>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Rollback plans' ? (
        <Stack gap={12}>
          <Can anyOf="migrationops:write:batch">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setModal('rollback')}>
                {t('New rollback plan')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Plan')}</TableHead>
                  <TableHead>{t('Trigger')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Tested')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {rollbacks.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No rollback plans recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  rollbacks.map((plan) => (
                    <TableRow key={plan.id}>
                      <TableCell>
                        <strong>{plan.planName}</strong>
                      </TableCell>
                      <TableCell>{plan.triggerCondition ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(plan.status)}>{label(plan.status)}</Badge>
                      </TableCell>
                      <TableCell>{plan.testedAt ? formatIndianDateTime(plan.testedAt) : '-'}</TableCell>
                      <TableCell>
                        <Can anyOf="migrationops:approve:cutover">
                          <Stack direction="row" gap={6} wrap>
                            {rollbackActions(plan.status).map((action) => (
                              <Button
                                key={action.status}
                                size="sm"
                                variant="outline"
                                loading={busy === `rollback-${plan.id}-${action.status}`}
                                onClick={() =>
                                  void send(
                                    `/migration-ops/rollback-plans/${plan.id}/status`,
                                    'PATCH',
                                    { status: action.status },
                                    `rollback-${plan.id}-${action.status}`,
                                    `Rollback plan ${action.status.toLowerCase()}`,
                                  )
                                }
                              >
                                {action.label}
                              </Button>
                            ))}
                          </Stack>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {modal === 'mapping' ? (
        <Modal
          open
          onClose={() => setModal(null)}
          title={t('New source mapping')}
          footer={
            <>
              <Button variant="outline" onClick={() => setModal(null)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'mapping'} onClick={() => void createMapping()}>
                {t('Save mapping')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Input
              label={t('Source system')}
              value={mappingForm.sourceSystem}
              onChange={(e) => setMappingForm({ ...mappingForm, sourceSystem: e.target.value })}
            />
            <Select
              label={t('Entity type')}
              value={mappingForm.entityType}
              onChange={(e) => setMappingForm({ ...mappingForm, entityType: e.target.value })}
            >
              {ENTITY_TYPES.map((type) => (
                <option key={type} value={type}>
                  {label(type)}
                </option>
              ))}
            </Select>
            <Input
              label={t('Source field')}
              value={mappingForm.sourceField}
              onChange={(e) => setMappingForm({ ...mappingForm, sourceField: e.target.value })}
            />
            <Input
              label={t('Target field')}
              value={mappingForm.targetField}
              onChange={(e) => setMappingForm({ ...mappingForm, targetField: e.target.value })}
            />
            <Input
              label={t('Transform rule')}
              value={mappingForm.transformRule}
              onChange={(e) => setMappingForm({ ...mappingForm, transformRule: e.target.value })}
            />
            <Input
              label={t('Mapping notes')}
              value={mappingForm.notes}
              onChange={(e) => setMappingForm({ ...mappingForm, notes: e.target.value })}
            />
          </Stack>
        </Modal>
      ) : null}

      {modal === 'batch' ? (
        <Modal
          open
          onClose={() => setModal(null)}
          title={t('New migration batch')}
          footer={
            <>
              <Button variant="outline" onClick={() => setModal(null)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'batch'} onClick={() => void createBatch()}>
                {t('Save batch')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Input
              label={t('Batch number')}
              value={batchForm.batchNumber}
              onChange={(e) => setBatchForm({ ...batchForm, batchNumber: e.target.value })}
            />
            <Input
              label={t('Batch source system')}
              value={batchForm.sourceSystem}
              onChange={(e) => setBatchForm({ ...batchForm, sourceSystem: e.target.value })}
            />
            <Select
              label={t('Batch entity type')}
              value={batchForm.entityType}
              onChange={(e) => setBatchForm({ ...batchForm, entityType: e.target.value })}
            >
              {ENTITY_TYPES.map((type) => (
                <option key={type} value={type}>
                  {label(type)}
                </option>
              ))}
            </Select>
            <Input
              label={t('Total rows')}
              type="number"
              value={batchForm.totalRows}
              onChange={(e) => setBatchForm({ ...batchForm, totalRows: e.target.value })}
            />
            <Input
              label={t('Batch notes')}
              value={batchForm.notes}
              onChange={(e) => setBatchForm({ ...batchForm, notes: e.target.value })}
            />
          </Stack>
        </Modal>
      ) : null}

      {modal === 'error' ? (
        <Modal
          open
          onClose={() => setModal(null)}
          title={t('New row error')}
          footer={
            <>
              <Button variant="outline" onClick={() => setModal(null)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'error'} onClick={() => void createRowError()}>
                {t('Save row error')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Input
              label={t('Batch ID')}
              value={errorForm.batchId}
              onChange={(e) => setErrorForm({ ...errorForm, batchId: e.target.value })}
            />
            <Input
              label={t('Row number')}
              type="number"
              value={errorForm.rowNumber}
              onChange={(e) => setErrorForm({ ...errorForm, rowNumber: e.target.value })}
            />
            <Input
              label={t('Source key')}
              value={errorForm.sourceKey}
              onChange={(e) => setErrorForm({ ...errorForm, sourceKey: e.target.value })}
            />
            <Input
              label={t('Error message')}
              value={errorForm.errorMessage}
              onChange={(e) => setErrorForm({ ...errorForm, errorMessage: e.target.value })}
            />
            <Input
              label={t('Error notes')}
              value={errorForm.notes}
              onChange={(e) => setErrorForm({ ...errorForm, notes: e.target.value })}
            />
          </Stack>
        </Modal>
      ) : null}

      {modal === 'dual' ? (
        <Modal
          open
          onClose={() => setModal(null)}
          title={t('New dual-run comparison')}
          footer={
            <>
              <Button variant="outline" onClick={() => setModal(null)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'dual'} onClick={() => void createDualRun()}>
                {t('Save comparison')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Input
              label={t('Comparison date')}
              type="date"
              value={dualForm.comparisonDate}
              onChange={(e) => setDualForm({ ...dualForm, comparisonDate: e.target.value })}
            />
            <Input
              label={t('Module')}
              value={dualForm.module}
              onChange={(e) => setDualForm({ ...dualForm, module: e.target.value })}
            />
            <Input
              label={t('Source total')}
              type="number"
              value={dualForm.sourceTotal}
              onChange={(e) => setDualForm({ ...dualForm, sourceTotal: e.target.value })}
            />
            <Input
              label={t('Target total')}
              type="number"
              value={dualForm.targetTotal}
              onChange={(e) => setDualForm({ ...dualForm, targetTotal: e.target.value })}
            />
            <Input
              label={t('Comparison notes')}
              value={dualForm.notes}
              onChange={(e) => setDualForm({ ...dualForm, notes: e.target.value })}
            />
          </Stack>
        </Modal>
      ) : null}

      {modal === 'cutover' ? (
        <Modal
          open
          onClose={() => setModal(null)}
          title={t('New cutover item')}
          footer={
            <>
              <Button variant="outline" onClick={() => setModal(null)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'cutover'} onClick={() => void createCutover()}>
                {t('Save cutover item')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Input
              label={t('Item code')}
              value={cutoverForm.itemCode}
              onChange={(e) => setCutoverForm({ ...cutoverForm, itemCode: e.target.value })}
            />
            <Input
              label={t('Item name')}
              value={cutoverForm.itemName}
              onChange={(e) => setCutoverForm({ ...cutoverForm, itemName: e.target.value })}
            />
            <Select
              label={t('Category')}
              value={cutoverForm.category}
              onChange={(e) => setCutoverForm({ ...cutoverForm, category: e.target.value })}
            >
              {CATEGORIES.map((category) => (
                <option key={category} value={category}>
                  {label(category)}
                </option>
              ))}
            </Select>
            <Input
              label={t('Go-live date')}
              type="date"
              value={cutoverForm.goLiveDate}
              onChange={(e) => setCutoverForm({ ...cutoverForm, goLiveDate: e.target.value })}
            />
            <Input
              label={t('Owner')}
              value={cutoverForm.owner}
              onChange={(e) => setCutoverForm({ ...cutoverForm, owner: e.target.value })}
            />
            <Input
              label={t('Due date')}
              type="date"
              value={cutoverForm.dueDate}
              onChange={(e) => setCutoverForm({ ...cutoverForm, dueDate: e.target.value })}
            />
            <Input
              label={t('Evidence reference')}
              value={cutoverForm.evidenceReference}
              onChange={(e) => setCutoverForm({ ...cutoverForm, evidenceReference: e.target.value })}
            />
            <Input
              label={t('Cutover notes')}
              value={cutoverForm.notes}
              onChange={(e) => setCutoverForm({ ...cutoverForm, notes: e.target.value })}
            />
          </Stack>
        </Modal>
      ) : null}

      {modal === 'rollback' ? (
        <Modal
          open
          onClose={() => setModal(null)}
          title={t('New rollback plan')}
          footer={
            <>
              <Button variant="outline" onClick={() => setModal(null)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'rollback'} onClick={() => void createRollback()}>
                {t('Save rollback plan')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Input
              label={t('Plan name')}
              value={rollbackForm.planName}
              onChange={(e) => setRollbackForm({ ...rollbackForm, planName: e.target.value })}
            />
            <Textarea
              label={t('Trigger condition')}
              rows={2}
              value={rollbackForm.triggerCondition}
              onChange={(e) => setRollbackForm({ ...rollbackForm, triggerCondition: e.target.value })}
            />
            <Textarea
              label={t('Rollback steps')}
              rows={4}
              placeholder="One step per line"
              value={rollbackForm.rollbackSteps}
              onChange={(e) => setRollbackForm({ ...rollbackForm, rollbackSteps: e.target.value })}
            />
            <Input
              label={t('Rollback notes')}
              value={rollbackForm.notes}
              onChange={(e) => setRollbackForm({ ...rollbackForm, notes: e.target.value })}
            />
          </Stack>
        </Modal>
      ) : null}
    </div>
  );
}
