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
  t,
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { formatInr, formatIndianDate, formatIndianDateTime } from '@/lib/format-inr';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const TABS = ['Transfers', 'Central contracts', 'Shared services', 'Benchmarks'];
const SERVICE_TYPES = ['FINANCE', 'HR', 'IT', 'PROCUREMENT', 'BIOMEDICAL', 'OTHER'];

interface Transfer {
  id: string;
  sourceHospitalId: string;
  targetHospitalId: string;
  transferNumber: string;
  patientId: string;
  reason: string;
  status: string;
  requestedAt?: string | null;
  approvedAt?: string | null;
  completedAt?: string | null;
  notes?: string | null;
}

interface Contract {
  id: string;
  groupId: string;
  contractNumber: string;
  title: string;
  vendorName: string;
  category?: string | null;
  valueInr: number;
  status: string;
  validFrom?: string | null;
  validUntil?: string | null;
  notes?: string | null;
}

interface SharedService {
  id: string;
  groupId: string;
  hospitalId: string;
  serviceType: string;
  title: string;
  status: string;
  requestedAt?: string | null;
  completedAt?: string | null;
  notes?: string | null;
}

interface Benchmark {
  id: string;
  groupId: string;
  hospitalId: string;
  metricCode: string;
  metricName: string;
  period: string;
  value: number;
  unit?: string | null;
  notes?: string | null;
}

interface Summary {
  openTransfers: number;
  activeContractsValueInr: number;
  openSharedServiceRequests: number;
  benchmarkCount: number;
}

function statusVariant(status: string): BadgeVariant {
  if (['APPROVED', 'COMPLETED', 'ACTIVE'].includes(status)) return 'success';
  if (['IN_TRANSIT', 'IN_PROGRESS'].includes(status)) return 'warning';
  if (['CANCELLED', 'EXPIRED'].includes(status)) return 'critical';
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

export function GroupOpsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState('Transfers');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [transfers, setTransfers] = useState<Transfer[]>([]);
  const [contracts, setContracts] = useState<Contract[]>([]);
  const [sharedServices, setSharedServices] = useState<SharedService[]>([]);
  const [benchmarks, setBenchmarks] = useState<Benchmark[]>([]);
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [sum, tr, ct, ss, bm] = await Promise.all([
        apiFetch<Summary>('/group-ops/summary').catch(() => null),
        apiFetch<Transfer[]>('/group-ops/transfers').catch(() => [] as Transfer[]),
        apiFetch<Contract[]>('/group-ops/contracts').catch(() => [] as Contract[]),
        apiFetch<SharedService[]>('/group-ops/shared-services').catch(() => [] as SharedService[]),
        apiFetch<Benchmark[]>('/group-ops/benchmarks').catch(() => [] as Benchmark[]),
      ]);
      setSummary(sum);
      setTransfers(Array.isArray(tr) ? tr : []);
      setContracts(Array.isArray(ct) ? ct : []);
      setSharedServices(Array.isArray(ss) ? ss : []);
      setBenchmarks(Array.isArray(bm) ? bm : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load group operations');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['groupops'], load);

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

  // --- transfer form ---------------------------------------------------------
  const [transferOpen, setTransferOpen] = useState(false);
  const [transferForm, setTransferForm] = useState({
    sourceHospitalId: '',
    targetHospitalId: '',
    patientId: '',
    reason: '',
    notes: '',
  });

  async function createTransfer() {
    if (
      !transferForm.sourceHospitalId.trim() ||
      !transferForm.targetHospitalId.trim() ||
      !transferForm.patientId.trim() ||
      !transferForm.reason.trim()
    ) {
      setError('Source hospital, target hospital, patient and reason are required.');
      return;
    }
    const ok = await send(
      '/group-ops/transfers',
      'POST',
      {
        sourceHospitalId: transferForm.sourceHospitalId.trim(),
        targetHospitalId: transferForm.targetHospitalId.trim(),
        patientId: transferForm.patientId.trim(),
        reason: transferForm.reason.trim(),
        notes: transferForm.notes.trim() || undefined,
      },
      'transfer',
      'Transfer requested',
    );
    if (ok) {
      setTransferOpen(false);
      setTransferForm({ sourceHospitalId: '', targetHospitalId: '', patientId: '', reason: '', notes: '' });
    }
  }

  function transferActions(status: string): Array<{ status: string; label: string }> {
    if (status === 'REQUESTED') {
      return [
        { status: 'APPROVED', label: 'Approve' },
        { status: 'CANCELLED', label: 'Cancel transfer' },
      ];
    }
    if (status === 'APPROVED') {
      return [
        { status: 'IN_TRANSIT', label: 'Start transit' },
        { status: 'CANCELLED', label: 'Cancel transfer' },
      ];
    }
    if (status === 'IN_TRANSIT') {
      return [
        { status: 'COMPLETED', label: 'Complete' },
        { status: 'CANCELLED', label: 'Cancel transfer' },
      ];
    }
    return [];
  }

  // --- contract form ---------------------------------------------------------
  const [contractOpen, setContractOpen] = useState(false);
  const [contractForm, setContractForm] = useState({
    groupId: '',
    contractNumber: '',
    title: '',
    vendorName: '',
    category: '',
    valueInr: '',
    validFrom: '',
    validUntil: '',
    notes: '',
  });

  async function createContract() {
    if (!contractForm.groupId.trim() || !contractForm.title.trim() || !contractForm.vendorName.trim()) {
      setError('Group ID, title and vendor name are required.');
      return;
    }
    const ok = await send(
      '/group-ops/contracts',
      'POST',
      {
        groupId: contractForm.groupId.trim(),
        contractNumber: contractForm.contractNumber.trim() || undefined,
        title: contractForm.title.trim(),
        vendorName: contractForm.vendorName.trim(),
        category: contractForm.category.trim() || undefined,
        valueInr: Number(contractForm.valueInr || '0'),
        validFrom: contractForm.validFrom || undefined,
        validUntil: contractForm.validUntil || undefined,
        notes: contractForm.notes.trim() || undefined,
      },
      'contract',
      'Contract saved',
    );
    if (ok) {
      setContractOpen(false);
      setContractForm({
        groupId: '',
        contractNumber: '',
        title: '',
        vendorName: '',
        category: '',
        valueInr: '',
        validFrom: '',
        validUntil: '',
        notes: '',
      });
    }
  }

  function contractActions(status: string): Array<{ status: string; label: string }> {
    if (status === 'DRAFT') {
      return [
        { status: 'ACTIVE', label: 'Activate' },
        { status: 'CANCELLED', label: 'Cancel contract' },
      ];
    }
    if (status === 'ACTIVE') {
      return [
        { status: 'EXPIRED', label: 'Expire' },
        { status: 'CANCELLED', label: 'Cancel contract' },
      ];
    }
    return [];
  }

  // --- shared-service form ---------------------------------------------------
  const [sharedOpen, setSharedOpen] = useState(false);
  const [sharedForm, setSharedForm] = useState({
    groupId: '',
    hospitalId: '',
    serviceType: 'FINANCE',
    title: '',
    notes: '',
  });

  async function createSharedService() {
    if (!sharedForm.groupId.trim() || !sharedForm.hospitalId.trim() || !sharedForm.title.trim()) {
      setError('Group ID, hospital ID and title are required.');
      return;
    }
    const ok = await send(
      '/group-ops/shared-services',
      'POST',
      {
        groupId: sharedForm.groupId.trim(),
        hospitalId: sharedForm.hospitalId.trim(),
        serviceType: sharedForm.serviceType,
        title: sharedForm.title.trim(),
        notes: sharedForm.notes.trim() || undefined,
      },
      'shared',
      'Shared-service request created',
    );
    if (ok) {
      setSharedOpen(false);
      setSharedForm({ groupId: '', hospitalId: '', serviceType: 'FINANCE', title: '', notes: '' });
    }
  }

  function sharedActions(status: string): Array<{ status: string; label: string }> {
    if (status === 'OPEN') {
      return [
        { status: 'IN_PROGRESS', label: 'Start work' },
        { status: 'CANCELLED', label: 'Cancel request' },
      ];
    }
    if (status === 'IN_PROGRESS') {
      return [
        { status: 'COMPLETED', label: 'Complete request' },
        { status: 'CANCELLED', label: 'Cancel request' },
      ];
    }
    return [];
  }

  // --- benchmark form --------------------------------------------------------
  const [benchmarkOpen, setBenchmarkOpen] = useState(false);
  const [benchmarkForm, setBenchmarkForm] = useState({
    groupId: '',
    hospitalId: '',
    metricCode: '',
    metricName: '',
    period: '',
    value: '',
    unit: '',
    notes: '',
  });

  async function saveBenchmark() {
    if (
      !benchmarkForm.groupId.trim() ||
      !benchmarkForm.hospitalId.trim() ||
      !benchmarkForm.metricCode.trim() ||
      !benchmarkForm.metricName.trim() ||
      !benchmarkForm.period.trim() ||
      benchmarkForm.value === ''
    ) {
      setError('Group ID, hospital ID, metric code, metric name, period and value are required.');
      return;
    }
    const ok = await send(
      '/group-ops/benchmarks',
      'POST',
      {
        groupId: benchmarkForm.groupId.trim(),
        hospitalId: benchmarkForm.hospitalId.trim(),
        metricCode: benchmarkForm.metricCode.trim(),
        metricName: benchmarkForm.metricName.trim(),
        period: benchmarkForm.period.trim(),
        value: Number(benchmarkForm.value),
        unit: benchmarkForm.unit.trim() || undefined,
        notes: benchmarkForm.notes.trim() || undefined,
      },
      'benchmark',
      'Benchmark saved',
    );
    if (ok) {
      setBenchmarkOpen(false);
      setBenchmarkForm({ groupId: '', hospitalId: '', metricCode: '', metricName: '', period: '', value: '', unit: '', notes: '' });
    }
  }

  return (
    <div>
      <PageHeader
        title={t('Group operations')}
        description={t('Inter-branch transfers, central contracts, shared services and group benchmarks.')}
      />
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack direction="row" gap={10} wrap style={{ marginBottom: 14 }}>
        <SummaryCard label={t('Open transfers')} value={summary?.openTransfers ?? 0} />
        <SummaryCard
          label={t('Active contracts value')}
          value={formatInr(summary?.activeContractsValueInr ?? 0)}
        />
        <SummaryCard label={t('Open shared-service requests')} value={summary?.openSharedServiceRequests ?? 0} />
        <SummaryCard label={t('Benchmarks')} value={summary?.benchmarkCount ?? 0} />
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

      {tab === 'Transfers' ? (
        <Stack gap={12}>
          <Can anyOf="groupops:write:ops">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setTransferOpen(true)}>
                {t('New transfer')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Transfer')}</TableHead>
                  <TableHead>{t('Route')}</TableHead>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Reason')}</TableHead>
                  <TableHead>{t('Requested')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {transfers.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No inter-branch transfers recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  transfers.map((transfer) => (
                    <TableRow key={transfer.id}>
                      <TableCell>
                        <strong>{transfer.transferNumber}</strong>
                      </TableCell>
                      <TableCell>
                        {transfer.sourceHospitalId} → {transfer.targetHospitalId}
                      </TableCell>
                      <TableCell>{transfer.patientId}</TableCell>
                      <TableCell>{transfer.reason}</TableCell>
                      <TableCell>{formatIndianDateTime(transfer.requestedAt)}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(transfer.status)}>{label(transfer.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="groupops:approve:transfer">
                          <Stack direction="row" gap={6} wrap>
                            {transferActions(transfer.status).map((action) => (
                              <Button
                                key={action.status}
                                size="sm"
                                variant={action.status === 'CANCELLED' ? 'outline' : 'primary'}
                                loading={busy === `transfer-${transfer.id}-${action.status}`}
                                onClick={() =>
                                  void send(
                                    `/group-ops/transfers/${transfer.id}/status`,
                                    'PATCH',
                                    { status: action.status },
                                    `transfer-${transfer.id}-${action.status}`,
                                    `Transfer ${action.status.toLowerCase()}`,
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

      {tab === 'Central contracts' ? (
        <Stack gap={12}>
          <Can anyOf="groupops:write:ops">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setContractOpen(true)}>
                {t('New contract')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Contract')}</TableHead>
                  <TableHead>{t('Title')}</TableHead>
                  <TableHead>{t('Vendor')}</TableHead>
                  <TableHead>{t('Category')}</TableHead>
                  <TableHead>{t('Value')}</TableHead>
                  <TableHead>{t('Valid until')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {contracts.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No central contracts recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  contracts.map((contract) => (
                    <TableRow key={contract.id}>
                      <TableCell>
                        <strong>{contract.contractNumber}</strong>
                      </TableCell>
                      <TableCell>{contract.title}</TableCell>
                      <TableCell>{contract.vendorName}</TableCell>
                      <TableCell>{contract.category ?? '-'}</TableCell>
                      <TableCell>{formatInr(contract.valueInr)}</TableCell>
                      <TableCell>{formatIndianDate(contract.validUntil)}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(contract.status)}>{label(contract.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="groupops:write:ops">
                          <Stack direction="row" gap={6} wrap>
                            {contractActions(contract.status).map((action) => (
                              <Button
                                key={action.status}
                                size="sm"
                                variant={action.status === 'CANCELLED' ? 'outline' : 'primary'}
                                loading={busy === `contract-${contract.id}-${action.status}`}
                                onClick={() =>
                                  void send(
                                    `/group-ops/contracts/${contract.id}/status`,
                                    'PATCH',
                                    { status: action.status },
                                    `contract-${contract.id}-${action.status}`,
                                    `Contract ${action.status.toLowerCase()}`,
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

      {tab === 'Shared services' ? (
        <Stack gap={12}>
          <Can anyOf="groupops:write:ops">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setSharedOpen(true)}>
                {t('New shared-service request')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Title')}</TableHead>
                  <TableHead>{t('Service')}</TableHead>
                  <TableHead>{t('Group')}</TableHead>
                  <TableHead>{t('Hospital')}</TableHead>
                  <TableHead>{t('Requested')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {sharedServices.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No shared-service requests recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  sharedServices.map((request) => (
                    <TableRow key={request.id}>
                      <TableCell>
                        <strong>{request.title}</strong>
                      </TableCell>
                      <TableCell>{label(request.serviceType)}</TableCell>
                      <TableCell>{request.groupId}</TableCell>
                      <TableCell>{request.hospitalId}</TableCell>
                      <TableCell>{formatIndianDateTime(request.requestedAt)}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(request.status)}>{label(request.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="groupops:write:ops">
                          <Stack direction="row" gap={6} wrap>
                            {sharedActions(request.status).map((action) => (
                              <Button
                                key={action.status}
                                size="sm"
                                variant={action.status === 'CANCELLED' ? 'outline' : 'primary'}
                                loading={busy === `shared-${request.id}-${action.status}`}
                                onClick={() =>
                                  void send(
                                    `/group-ops/shared-services/${request.id}/status`,
                                    'PATCH',
                                    { status: action.status },
                                    `shared-${request.id}-${action.status}`,
                                    `Request ${action.status.toLowerCase()}`,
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

      {tab === 'Benchmarks' ? (
        <Stack gap={12}>
          <Can anyOf="groupops:write:ops">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setBenchmarkOpen(true)}>
                {t('New benchmark')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Metric')}</TableHead>
                  <TableHead>{t('Code')}</TableHead>
                  <TableHead>{t('Hospital')}</TableHead>
                  <TableHead>{t('Period')}</TableHead>
                  <TableHead>{t('Value')}</TableHead>
                  <TableHead>{t('Unit')}</TableHead>
                  <TableHead>{t('Notes')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {benchmarks.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No benchmarks recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  benchmarks.map((benchmark) => (
                    <TableRow key={benchmark.id}>
                      <TableCell>
                        <strong>{benchmark.metricName}</strong>
                      </TableCell>
                      <TableCell>{benchmark.metricCode}</TableCell>
                      <TableCell>{benchmark.hospitalId}</TableCell>
                      <TableCell>{benchmark.period}</TableCell>
                      <TableCell>{benchmark.value}</TableCell>
                      <TableCell>{benchmark.unit ?? '-'}</TableCell>
                      <TableCell>{benchmark.notes ?? '-'}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {transferOpen ? (
        <Modal
          open
          onClose={() => setTransferOpen(false)}
          title={t('New inter-branch transfer')}
          footer={
            <>
              <Button variant="outline" onClick={() => setTransferOpen(false)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'transfer'} onClick={() => void createTransfer()}>
                {t('Save transfer')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Input
              label={t('Source hospital ID')}
              value={transferForm.sourceHospitalId}
              onChange={(e) => setTransferForm({ ...transferForm, sourceHospitalId: e.target.value })}
            />
            <Input
              label={t('Target hospital ID')}
              value={transferForm.targetHospitalId}
              onChange={(e) => setTransferForm({ ...transferForm, targetHospitalId: e.target.value })}
            />
            <Input
              label={t('Patient ID')}
              value={transferForm.patientId}
              onChange={(e) => setTransferForm({ ...transferForm, patientId: e.target.value })}
            />
            <Input
              label={t('Reason')}
              value={transferForm.reason}
              onChange={(e) => setTransferForm({ ...transferForm, reason: e.target.value })}
            />
            <Input
              label={t('Transfer notes')}
              value={transferForm.notes}
              onChange={(e) => setTransferForm({ ...transferForm, notes: e.target.value })}
            />
          </Stack>
        </Modal>
      ) : null}

      {contractOpen ? (
        <Modal
          open
          onClose={() => setContractOpen(false)}
          title={t('New central contract')}
          footer={
            <>
              <Button variant="outline" onClick={() => setContractOpen(false)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'contract'} onClick={() => void createContract()}>
                {t('Save contract')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Input
              label={t('Group ID')}
              value={contractForm.groupId}
              onChange={(e) => setContractForm({ ...contractForm, groupId: e.target.value })}
            />
            <Input
              label={t('Contract number')}
              value={contractForm.contractNumber}
              onChange={(e) => setContractForm({ ...contractForm, contractNumber: e.target.value })}
            />
            <Input
              label={t('Title')}
              value={contractForm.title}
              onChange={(e) => setContractForm({ ...contractForm, title: e.target.value })}
            />
            <Input
              label={t('Vendor name')}
              value={contractForm.vendorName}
              onChange={(e) => setContractForm({ ...contractForm, vendorName: e.target.value })}
            />
            <Stack direction="row" gap={8}>
              <div style={{ flex: 1 }}>
                <Input
                  label={t('Category')}
                  value={contractForm.category}
                  onChange={(e) => setContractForm({ ...contractForm, category: e.target.value })}
                />
              </div>
              <div style={{ flex: 1 }}>
                <Input
                  label={t('Value (INR)')}
                  type="number"
                  value={contractForm.valueInr}
                  onChange={(e) => setContractForm({ ...contractForm, valueInr: e.target.value })}
                />
              </div>
            </Stack>
            <Stack direction="row" gap={8}>
              <div style={{ flex: 1 }}>
                <Input
                  label={t('Valid from')}
                  type="date"
                  value={contractForm.validFrom}
                  onChange={(e) => setContractForm({ ...contractForm, validFrom: e.target.value })}
                />
              </div>
              <div style={{ flex: 1 }}>
                <Input
                  label={t('Valid until')}
                  type="date"
                  value={contractForm.validUntil}
                  onChange={(e) => setContractForm({ ...contractForm, validUntil: e.target.value })}
                />
              </div>
            </Stack>
            <Input
              label={t('Contract notes')}
              value={contractForm.notes}
              onChange={(e) => setContractForm({ ...contractForm, notes: e.target.value })}
            />
          </Stack>
        </Modal>
      ) : null}

      {sharedOpen ? (
        <Modal
          open
          onClose={() => setSharedOpen(false)}
          title={t('New shared-service request')}
          footer={
            <>
              <Button variant="outline" onClick={() => setSharedOpen(false)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'shared'} onClick={() => void createSharedService()}>
                {t('Save request')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Input
              label={t('Group ID')}
              value={sharedForm.groupId}
              onChange={(e) => setSharedForm({ ...sharedForm, groupId: e.target.value })}
            />
            <Input
              label={t('Hospital ID')}
              value={sharedForm.hospitalId}
              onChange={(e) => setSharedForm({ ...sharedForm, hospitalId: e.target.value })}
            />
            <Select
              label={t('Service type')}
              value={sharedForm.serviceType}
              onChange={(e) => setSharedForm({ ...sharedForm, serviceType: e.target.value })}
            >
              {SERVICE_TYPES.map((type) => (
                <option key={type} value={type}>
                  {label(type)}
                </option>
              ))}
            </Select>
            <Input
              label={t('Title')}
              value={sharedForm.title}
              onChange={(e) => setSharedForm({ ...sharedForm, title: e.target.value })}
            />
            <Input
              label={t('Shared-service notes')}
              value={sharedForm.notes}
              onChange={(e) => setSharedForm({ ...sharedForm, notes: e.target.value })}
            />
          </Stack>
        </Modal>
      ) : null}

      {benchmarkOpen ? (
        <Modal
          open
          onClose={() => setBenchmarkOpen(false)}
          title={t('New benchmark')}
          footer={
            <>
              <Button variant="outline" onClick={() => setBenchmarkOpen(false)}>
                {t('Cancel')}
              </Button>
              <Button loading={busy === 'benchmark'} onClick={() => void saveBenchmark()}>
                {t('Save benchmark')}
              </Button>
            </>
          }
        >
          <Stack gap={12}>
            <Input
              label={t('Group ID')}
              value={benchmarkForm.groupId}
              onChange={(e) => setBenchmarkForm({ ...benchmarkForm, groupId: e.target.value })}
            />
            <Input
              label={t('Hospital ID')}
              value={benchmarkForm.hospitalId}
              onChange={(e) => setBenchmarkForm({ ...benchmarkForm, hospitalId: e.target.value })}
            />
            <Stack direction="row" gap={8}>
              <div style={{ flex: 1 }}>
                <Input
                  label={t('Metric code')}
                  value={benchmarkForm.metricCode}
                  onChange={(e) => setBenchmarkForm({ ...benchmarkForm, metricCode: e.target.value })}
                />
              </div>
              <div style={{ flex: 1 }}>
                <Input
                  label={t('Metric name')}
                  value={benchmarkForm.metricName}
                  onChange={(e) => setBenchmarkForm({ ...benchmarkForm, metricName: e.target.value })}
                />
              </div>
            </Stack>
            <Stack direction="row" gap={8}>
              <div style={{ flex: 1 }}>
                <Input
                  label={t('Period')}
                  value={benchmarkForm.period}
                  onChange={(e) => setBenchmarkForm({ ...benchmarkForm, period: e.target.value })}
                />
              </div>
              <div style={{ flex: 1 }}>
                <Input
                  label={t('Value')}
                  type="number"
                  value={benchmarkForm.value}
                  onChange={(e) => setBenchmarkForm({ ...benchmarkForm, value: e.target.value })}
                />
              </div>
              <div style={{ flex: 1 }}>
                <Input
                  label={t('Unit')}
                  value={benchmarkForm.unit}
                  onChange={(e) => setBenchmarkForm({ ...benchmarkForm, unit: e.target.value })}
                />
              </div>
            </Stack>
            <Input
              label={t('Benchmark notes')}
              value={benchmarkForm.notes}
              onChange={(e) => setBenchmarkForm({ ...benchmarkForm, notes: e.target.value })}
            />
          </Stack>
        </Modal>
      ) : null}
    </div>
  );
}
