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
import type { BadgeVariant, StatusTone } from '@squamed/ui';
import { Can } from '@/components/can';
import { formatIndianDateTime } from '@/lib/format-inr';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { statusLabel } from '@/lib/labels';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const TABS = ['Orders', 'Reference ranges', 'Analyzer'];

const ORDER_STATUS_OPTIONS = ['all', 'ordered', 'collected', 'received', 'processing', 'resulted', 'rejected'];
const RESULT_STATUS_OPTIONS = ['all', 'pending', 'verified', 'released'];
const PRIORITY_OPTIONS = ['routine', 'urgent', 'emergency'];

const statusVariants: Record<string, BadgeVariant> = {
  ordered: 'information',
  collected: 'information',
  received: 'warning',
  processing: 'warning',
  resulted: 'success',
  rejected: 'critical',
};

const resultStatusVariants: Record<string, BadgeVariant> = {
  pending: 'neutral',
  released: 'success',
  verified: 'information',
};

interface PatientSummary {
  id: string;
  mrn: string | null;
  firstName: string | null;
  lastName: string | null;
}

interface LabOrderView {
  id: string;
  orderNumber: string;
  patientId: string;
  priority: string;
  status: string;
  resultStatus: string | null;
  orderedAt: string;
}

interface LabTestView {
  id: string;
  testCode: string;
  testName: string;
  status: string;
  resultValue: string | null;
  unit: string | null;
  referenceRange: string | null;
  isAbnormal: boolean;
  abnormalFlag: string | null;
  priorValue: string | null;
  deltaPercent: number | null;
  isDeltaBlocked: boolean;
  enteredVia: string | null;
}

interface LabOrderDetail {
  order: LabOrderView;
  tests: LabTestView[];
  custody: Array<{ event: string; note: string | null; occurredAt: string | null }>;
}

interface TestCatalogItem {
  id: string;
  code: string;
  name: string;
  unit: string | null;
  referenceRange: string | null;
}

interface ReferenceRange {
  id: string;
  testCode: string;
  sex: string;
  ageMinYears: number;
  ageMaxYears: number;
  rangeText: string;
  lowValue: number | null;
  highValue: number | null;
  isActive: boolean;
}

interface TestRow {
  testCode: string;
  testName: string;
}

interface Notice {
  tone: StatusTone;
  label: string;
}

function fullName(patient: PatientSummary): string {
  return [patient.firstName, patient.lastName].filter(Boolean).join(' ') || 'Unnamed patient';
}

function formatDateTime(value: string | null | undefined): string {
  if (!value) return '-';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : formatIndianDateTime(date);
}

function flagLabel(flag: string | null | undefined): string {
  if (flag === 'H') return 'High';
  if (flag === 'L') return 'Low';
  if (flag === 'A') return 'Abnormal';
  return 'Normal';
}

function flagVariant(flag: string | null | undefined): BadgeVariant {
  return flag && flag !== 'N' ? 'critical' : 'success';
}

export function LaboratoryWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState('Orders');
  const [status, setStatus] = useState('all');
  const [resultStatus, setResultStatus] = useState('all');
  const [orders, setOrders] = useState<LabOrderView[]>([]);
  const [catalog, setCatalog] = useState<TestCatalogItem[]>([]);
  const [ranges, setRanges] = useState<ReferenceRange[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [modalError, setModalError] = useState<string | null>(null);
  const [notice, setNotice] = useState<Notice | null>(null);

  const [newOpen, setNewOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [patientQuery, setPatientQuery] = useState('');
  const [patientResults, setPatientResults] = useState<PatientSummary[]>([]);
  const [searching, setSearching] = useState(false);
  const [selectedPatient, setSelectedPatient] = useState<PatientSummary | null>(null);
  const [tests, setTests] = useState<TestRow[]>([{ testCode: '', testName: '' }]);
  const [priority, setPriority] = useState('routine');

  const [detailOpen, setDetailOpen] = useState(false);
  const [detail, setDetail] = useState<LabOrderDetail | null>(null);
  const [working, setWorking] = useState<string | null>(null);
  const [rejectReason, setRejectReason] = useState('');
  const [overrideNote, setOverrideNote] = useState('');
  const [resultsDrafts, setResultsDrafts] = useState<Record<string, { resultValue: string; unit: string; referenceRange: string }>>({});

  const [rangeForm, setRangeForm] = useState({
    testCode: '',
    sex: 'ANY',
    ageMinYears: '0',
    ageMaxYears: '200',
    rangeText: '',
    lowValue: '',
    highValue: '',
  });
  const [hl7Raw, setHl7Raw] = useState('');
  const [hl7Config, setHl7Config] = useState<{ enabled: boolean; supportedMessages: string[] } | null>(null);
  const [hl7Result, setHl7Result] = useState<string | null>(null);

  const loadOrders = useCallback(async () => {
    try {
      const params = new URLSearchParams();
      if (status !== 'all') params.set('status', status);
      if (resultStatus !== 'all') params.set('resultStatus', resultStatus);
      const query = params.toString() ? `?${params.toString()}` : '';
      setOrders((await apiFetch<LabOrderView[]>(`/lab/orders${query}`)) ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load lab orders');
    }
  }, [apiFetch, status, resultStatus]);

  const loadRanges = useCallback(async () => {
    try {
      setRanges((await apiFetch<ReferenceRange[]>('/lab/reference-ranges')) ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load reference ranges');
    }
  }, [apiFetch]);

  useEffect(() => {
    void loadOrders();
  }, [loadOrders]);

  useEffect(() => {
    void apiFetch<TestCatalogItem[]>('/master-data/lab-tests?size=200&active=true')
      .then((rows) => setCatalog(rows ?? []))
      .catch(() => setCatalog([]));
    void apiFetch<{ enabled: boolean; supportedMessages: string[] }>('/lab/analyzer/config')
      .then((cfg) => setHl7Config(cfg))
      .catch(() => setHl7Config(null));
  }, [apiFetch]);

  useEffect(() => {
    if (tab === 'Reference ranges') void loadRanges();
  }, [tab, loadRanges]);

  useRealtimeRefresh(['lab', 'encounter'], loadOrders);

  async function searchPatients() {
    const term = patientQuery.trim();
    if (!term) return;
    setSearching(true);
    setError(null);
    try {
      setPatientResults((await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(term)}`)) ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to search patients');
      setPatientResults([]);
    } finally {
      setSearching(false);
    }
  }

  async function submitOrder() {
    setModalError(null);
    if (!selectedPatient) {
      setModalError('Select a patient first.');
      return;
    }
    const validTests = tests.filter((t) => t.testCode.trim() !== '' && t.testName.trim() !== '');
    if (validTests.length === 0) {
      setModalError('Add at least one test with a code and name.');
      return;
    }
    setSubmitting(true);
    try {
      await apiFetch('/lab/orders', {
        method: 'POST',
        body: JSON.stringify({
          patientId: selectedPatient.id,
          priority,
          tests: validTests.map((t) => ({ testCode: t.testCode.trim(), testName: t.testName.trim() })),
        }),
      });
      setNotice({ tone: 'success', label: 'Lab order created' });
      setNewOpen(false);
      setSelectedPatient(null);
      setPatientQuery('');
      setPatientResults([]);
      setTests([{ testCode: '', testName: '' }]);
      setPriority('routine');
      await loadOrders();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to create lab order');
    } finally {
      setSubmitting(false);
    }
  }

  async function openDetail(order: LabOrderView) {
    setDetailOpen(true);
    setDetail(null);
    setModalError(null);
    setError(null);
    setRejectReason('');
    setOverrideNote('');
    setResultsDrafts({});
    try {
      const data = await apiFetch<LabOrderDetail>(`/lab/orders/${order.id}`);
      setDetail(data);
      const drafts: Record<string, { resultValue: string; unit: string; referenceRange: string }> = {};
      for (const test of data.tests) {
        drafts[test.id] = {
          resultValue: test.resultValue ?? '',
          unit: test.unit ?? '',
          referenceRange: test.referenceRange ?? '',
        };
      }
      setResultsDrafts(drafts);
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to load order detail');
    }
  }

  async function refreshDetail(id: string) {
    const data = await apiFetch<LabOrderDetail>(`/lab/orders/${id}`);
    setDetail(data);
    const drafts: Record<string, { resultValue: string; unit: string; referenceRange: string }> = {};
    for (const test of data.tests) {
      drafts[test.id] = {
        resultValue: test.resultValue ?? '',
        unit: test.unit ?? '',
        referenceRange: test.referenceRange ?? '',
      };
    }
    setResultsDrafts(drafts);
  }

  async function runWorkflow(action: 'collect' | 'receive' | 'start' | 'verify' | 'release') {
    if (!detail) return;
    setModalError(null);
    setWorking(action);
    try {
      const body = action === 'verify' && overrideNote.trim() ? { overrideNote: overrideNote.trim() } : {};
      await apiFetch(`/lab/orders/${detail.order.id}/${action}`, {
        method: 'POST',
        body: JSON.stringify(body),
      });
      await refreshDetail(detail.order.id);
      await loadOrders();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : `Failed to ${action} order`);
    } finally {
      setWorking(null);
    }
  }

  async function rejectOrder() {
    if (!detail) return;
    setModalError(null);
    if (!rejectReason.trim()) {
      setModalError('Reject reason is required.');
      return;
    }
    setWorking('reject');
    try {
      await apiFetch(`/lab/orders/${detail.order.id}/reject`, {
        method: 'POST',
        body: JSON.stringify({ reason: rejectReason.trim() }),
      });
      await refreshDetail(detail.order.id);
      await loadOrders();
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to reject order');
    } finally {
      setWorking(null);
    }
  }

  async function saveResults() {
    if (!detail) return;
    setModalError(null);
    const missing = detail.tests.filter((test) => !(resultsDrafts[test.id]?.resultValue ?? '').trim());
    if (missing.length > 0) {
      setModalError(`Enter a result for: ${missing.map((test) => test.testName).join(', ')}`);
      return;
    }
    setWorking('results');
    try {
      const results = detail.tests.map((test) => {
        const d = resultsDrafts[test.id];
        return {
          testRequestId: test.id,
          resultValue: d?.resultValue ?? '',
          unit: d?.unit ? d.unit : undefined,
          referenceRange: d?.referenceRange ? d.referenceRange : undefined,
        };
      });
      await apiFetch(`/lab/orders/${detail.order.id}/results`, {
        method: 'POST',
        body: JSON.stringify({ results }),
      });
      await refreshDetail(detail.order.id);
      await loadOrders();
      setNotice({ tone: 'success', label: 'Results saved' });
    } catch (e) {
      setModalError(e instanceof Error ? e.message : 'Failed to save results');
    } finally {
      setWorking(null);
    }
  }

  async function createRange() {
    setModalError(null);
    if (!rangeForm.testCode.trim() || !rangeForm.rangeText.trim()) {
      setModalError('Test code and range text are required.');
      return;
    }
    setWorking('range');
    try {
      await apiFetch('/lab/reference-ranges', {
        method: 'POST',
        body: JSON.stringify({
          testCode: rangeForm.testCode.trim(),
          sex: rangeForm.sex,
          ageMinYears: Number(rangeForm.ageMinYears || '0'),
          ageMaxYears: Number(rangeForm.ageMaxYears || '200'),
          rangeText: rangeForm.rangeText.trim(),
          lowValue: rangeForm.lowValue.trim() === '' ? undefined : Number(rangeForm.lowValue),
          highValue: rangeForm.highValue.trim() === '' ? undefined : Number(rangeForm.highValue),
        }),
      });
      setRangeForm({ testCode: '', sex: 'ANY', ageMinYears: '0', ageMaxYears: '200', rangeText: '', lowValue: '', highValue: '' });
      setNotice({ tone: 'success', label: 'Reference range added' });
      await loadRanges();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to add reference range');
    } finally {
      setWorking(null);
    }
  }

  async function submitHl7() {
    setError(null);
    setHl7Result(null);
    if (!hl7Raw.trim()) {
      setError('Paste an HL7 message first.');
      return;
    }
    setWorking('hl7');
    try {
      const result = await apiFetch<Record<string, unknown>>('/lab/analyzer/hl7', {
        method: 'POST',
        body: JSON.stringify({ raw: hl7Raw }),
      });
      setHl7Result(JSON.stringify(result, null, 2));
      setNotice({ tone: 'success', label: 'HL7 message processed' });
      await loadOrders();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to process HL7 message');
    } finally {
      setWorking(null);
    }
  }

  const order = detail?.order;
  const orderStatus = order?.status;

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Laboratory')}
        description="Orders, specimen workflow, validated results, reference ranges and analyzer inbound messages."
        actions={
          <Can anyOf="laboratory:write:lab">
            <Button
              size="sm"
              onClick={() => {
                setModalError(null);
                setNewOpen(true);
              }}
            >
              {t('New lab order')}
            </Button>
          </Can>
        }
      />

      {notice ? <StatusIndicator tone={notice.tone} label={notice.label} /> : null}
      {error ? <StatusIndicator tone="critical" label={error} /> : null}

      <div style={{ height: 16 }} />

      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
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

      {tab === 'Orders' ? (
        <Stack gap={12}>
          <Stack direction="row" gap={8} align="flex-end" wrap>
            <div style={{ width: 200 }}>
              <Select label={t('Order status')} value={status} onChange={(e) => setStatus(e.target.value)}>
                {ORDER_STATUS_OPTIONS.map((s) => (
                  <option key={s} value={s}>
                    {s === 'all' ? 'All order statuses' : statusLabel(s)}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 200 }}>
              <Select label="Result status" value={resultStatus} onChange={(e) => setResultStatus(e.target.value)}>
                {RESULT_STATUS_OPTIONS.map((s) => (
                  <option key={s} value={s}>
                    {s === 'all' ? 'All result statuses' : statusLabel(s)}
                  </option>
                ))}
              </Select>
            </div>
            <Button variant="outline" onClick={() => void loadOrders()}>
              {t('Refresh')}
            </Button>
          </Stack>

          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Order #</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>Result status</TableHead>
                  <TableHead>{t('Priority')}</TableHead>
                  <TableHead>{t('Ordered')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {orders.length === 0 ? (
                  <TableRow>
                    <TableCell>No lab orders match these filters.</TableCell>
                  </TableRow>
                ) : (
                  orders.map((o) => (
                    <TableRow key={o.id}>
                      <TableCell>
                        <strong>{o.orderNumber}</strong>
                      </TableCell>
                      <TableCell>
                        <Badge variant={statusVariants[o.status] ?? 'neutral'}>{statusLabel(o.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Badge variant={resultStatusVariants[o.resultStatus ?? 'pending'] ?? 'neutral'}>
                          {statusLabel(o.resultStatus ?? 'pending')}
                        </Badge>
                      </TableCell>
                      <TableCell>
                        <Badge variant={o.priority === 'routine' ? 'information' : 'warning'} size="sm">
                          {statusLabel(o.priority)}
                        </Badge>
                      </TableCell>
                      <TableCell>{formatDateTime(o.orderedAt)}</TableCell>
                      <TableCell>
                        <Button size="sm" variant="outline" onClick={() => void openDetail(o)}>
                          Manage
                        </Button>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Reference ranges' ? (
        <Stack gap={12}>
          <Can anyOf="laboratory:verify:lab">
            <ContentPanel>
              <h3 style={{ marginTop: 0 }}>Add reference range</h3>
              <Stack direction="row" gap={8} wrap align="flex-end">
                <div style={{ width: 220 }}>
                  <Select label="Test" value={rangeForm.testCode} onChange={(e) => setRangeForm({ ...rangeForm, testCode: e.target.value })}>
                    <option value="">Select test</option>
                    {catalog.map((item) => (
                      <option key={item.id} value={item.code}>
                        {item.name} ({item.code})
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 100 }}>
                  <Select label={t('Sex')} value={rangeForm.sex} onChange={(e) => setRangeForm({ ...rangeForm, sex: e.target.value })}>
                    {['ANY', 'M', 'F'].map((value) => (
                      <option key={value} value={value}>
                        {value}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 100 }}>
                  <Input
                    label="Age min"
                    type="number"
                    value={rangeForm.ageMinYears}
                    onChange={(e) => setRangeForm({ ...rangeForm, ageMinYears: e.target.value })}
                  />
                </div>
                <div style={{ width: 100 }}>
                  <Input
                    label="Age max"
                    type="number"
                    value={rangeForm.ageMaxYears}
                    onChange={(e) => setRangeForm({ ...rangeForm, ageMaxYears: e.target.value })}
                  />
                </div>
                <div style={{ width: 160 }}>
                  <Input
                    label="Range text"
                    value={rangeForm.rangeText}
                    onChange={(e) => setRangeForm({ ...rangeForm, rangeText: e.target.value })}
                  />
                </div>
                <div style={{ width: 110 }}>
                  <Input
                    label="Low value"
                    type="number"
                    value={rangeForm.lowValue}
                    onChange={(e) => setRangeForm({ ...rangeForm, lowValue: e.target.value })}
                  />
                </div>
                <div style={{ width: 110 }}>
                  <Input
                    label="High value"
                    type="number"
                    value={rangeForm.highValue}
                    onChange={(e) => setRangeForm({ ...rangeForm, highValue: e.target.value })}
                  />
                </div>
                <Button loading={working === 'range'} onClick={() => void createRange()}>
                  Add range
                </Button>
              </Stack>
            </ContentPanel>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Test code</TableHead>
                  <TableHead>{t('Sex')}</TableHead>
                  <TableHead>Age range</TableHead>
                  <TableHead>Range</TableHead>
                  <TableHead>Numeric bounds</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {ranges.length === 0 ? (
                  <TableRow>
                    <TableCell>No reference ranges configured.</TableCell>
                  </TableRow>
                ) : (
                  ranges.map((range) => (
                    <TableRow key={range.id}>
                      <TableCell>
                        <strong>{range.testCode}</strong>
                      </TableCell>
                      <TableCell>{range.sex}</TableCell>
                      <TableCell>
                        {range.ageMinYears}-{range.ageMaxYears} years
                      </TableCell>
                      <TableCell>{range.rangeText}</TableCell>
                      <TableCell>
                        {range.lowValue != null || range.highValue != null
                          ? `${range.lowValue ?? '-'} to ${range.highValue ?? '-'}`
                          : '-'}
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Analyzer' ? (
        <Stack gap={12}>
          <ContentPanel>
            <h3 style={{ marginTop: 0 }}>HL7 analyzer inbound</h3>
            <p style={{ marginTop: 0, color: 'var(--sq-fg-muted)', fontSize: 13 }}>
              {hl7Config?.enabled
                ? `Inbound enabled for ${hl7Config.supportedMessages.join(', ')}.`
                : 'Inbound HL7 is disabled or config unavailable.'}
            </p>
            <Stack gap={12}>
              <Textarea
                label="HL7 message"
                rows={8}
                value={hl7Raw}
                onChange={(e) => setHl7Raw(e.target.value)}
              />
              <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                <Can anyOf="laboratory:write:lab">
                  <Button loading={working === 'hl7'} onClick={() => void submitHl7()}>
                    Process message
                  </Button>
                </Can>
              </div>
              {hl7Result ? (
                <pre style={{ margin: 0, padding: 12, background: 'var(--sq-surface-alt)', borderRadius: 8, overflow: 'auto', fontSize: 12 }}>
                  {hl7Result}
                </pre>
              ) : null}
            </Stack>
          </ContentPanel>
        </Stack>
      ) : null}

      <Modal
        open={newOpen}
        onClose={() => setNewOpen(false)}
        title={t('New lab order')}
        description="Select a patient and add the tests to request."
        size="lg"
        footer={
          <>
            <Button variant="outline" onClick={() => setNewOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={submitting} onClick={() => void submitOrder()}>
              Create order
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          <Stack direction="row" gap={8} align="flex-end" wrap>
            <div style={{ flex: 1, minWidth: 220 }}>
              <Input
                label={t('Find patient')}
                placeholder={t('Name, MRN, phone...')}
                value={patientQuery}
                onChange={(e) => setPatientQuery(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') void searchPatients();
                }}
              />
            </div>
            <Button variant="outline" loading={searching} onClick={() => void searchPatients()}>
              {t('Search')}
            </Button>
          </Stack>

          {patientResults.length > 0 ? (
            <Stack gap={4}>
              {patientResults.map((patient) => (
                <button
                  key={patient.id}
                  type="button"
                  onClick={() => {
                    setSelectedPatient(patient);
                    setPatientResults([]);
                    setPatientQuery('');
                  }}
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    gap: 12,
                    width: '100%',
                    padding: '8px 10px',
                    border: '1px solid var(--sq-border)',
                    borderRadius: 8,
                    background: 'var(--sq-surface)',
                    color: 'var(--sq-fg)',
                    textAlign: 'left',
                    fontFamily: 'inherit',
                    fontSize: 14,
                    cursor: 'pointer',
                  }}
                >
                  <strong>{fullName(patient)}</strong>
                  <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>MRN {patient.mrn ?? '-'}</span>
                </button>
              ))}
            </Stack>
          ) : null}

          {selectedPatient ? <StatusIndicator tone="success" label={`Patient: ${fullName(selectedPatient)}`} /> : null}

          <Stack direction="row" gap={8} align="flex-end">
            <div style={{ width: 160 }}>
              <Select label={t('Priority')} value={priority} onChange={(e) => setPriority(e.target.value)}>
                {PRIORITY_OPTIONS.map((p) => (
                  <option key={p} value={p}>
                    {statusLabel(p)}
                  </option>
                ))}
              </Select>
            </div>
            <Button variant="outline" size="sm" onClick={() => setTests((prev) => [...prev, { testCode: '', testName: '' }])}>
              Add test
            </Button>
          </Stack>

          {tests.map((test, index) => (
            <Stack key={index} gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
              <Select
                label="Catalog test (optional)"
                value=""
                onChange={(e) => {
                  const item = catalog.find((entry) => entry.code === e.target.value);
                  if (!item) return;
                  const next = [...tests];
                  next[index] = { testCode: item.code, testName: item.name };
                  setTests(next);
                }}
              >
                <option value="">Pick from lab catalog</option>
                {catalog.map((item) => (
                  <option key={item.id} value={item.code}>
                    {item.name} ({item.code})
                  </option>
                ))}
              </Select>
              <Stack direction="row" gap={8} wrap>
                <div style={{ flex: 1, minWidth: 140 }}>
                  <Input
                    label="Test code"
                    placeholder="e.g. CBC"
                    value={test.testCode}
                    onChange={(e) => {
                      const next = [...tests];
                      next[index] = { ...next[index], testCode: e.target.value };
                      setTests(next);
                    }}
                  />
                </div>
                <div style={{ flex: 2, minWidth: 200 }}>
                  <Input
                    label="Test name"
                    placeholder="e.g. Complete blood count"
                    value={test.testName}
                    onChange={(e) => {
                      const next = [...tests];
                      next[index] = { ...next[index], testName: e.target.value };
                      setTests(next);
                    }}
                  />
                </div>
                {tests.length > 1 ? (
                  <Button variant="ghost" size="sm" onClick={() => setTests(tests.filter((_, i) => i !== index))}>
                    {t('Remove')}
                  </Button>
                ) : null}
              </Stack>
            </Stack>
          ))}
        </Stack>
      </Modal>

      <Modal
        open={detailOpen}
        onClose={() => setDetailOpen(false)}
        title={order ? `Order ${order.orderNumber}` : 'Lab order'}
        description={order ? `${statusLabel(order.status)} - ${statusLabel(order.priority)} - results ${statusLabel(order.resultStatus ?? 'pending')}` : undefined}
        size="lg"
        footer={null}
      >
        <Stack gap={14}>
          {modalError ? <StatusIndicator tone="critical" label={modalError} /> : null}
          {detail ? (
            <>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Test</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead>{t('Result')}</TableHead>
                    <TableHead>{t('Unit')}</TableHead>
                    <TableHead>{t('Reference')}</TableHead>
                    <TableHead>Flag</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {detail.tests.map((test) => (
                    <TableRow key={test.id}>
                      <TableCell>
                        <strong>{test.testName}</strong>
                        <span style={{ color: 'var(--sq-fg-muted)', fontSize: 12 }}> ({test.testCode})</span>
                      </TableCell>
                      <TableCell>
                        <Badge size="sm" variant={statusVariants[test.status] ?? 'neutral'}>
                          {statusLabel(test.status)}
                        </Badge>
                      </TableCell>
                      <TableCell>
                        {test.resultValue ?? '-'}
                        {test.isDeltaBlocked ? (
                          <Badge variant="critical" size="sm">
                            Delta block
                          </Badge>
                        ) : null}
                      </TableCell>
                      <TableCell>{test.unit ?? '-'}</TableCell>
                      <TableCell>{test.referenceRange ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={flagVariant(test.abnormalFlag)}>{flagLabel(test.abnormalFlag)}</Badge>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>

              {detail.custody.length > 0 ? (
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                  {detail.custody.map((entry, index) => (
                    <span key={`${entry.event}-${index}`}>
                      {index > 0 ? ' -> ' : ''}
                      {entry.event}
                      {entry.note ? ` (${entry.note})` : ''}
                    </span>
                  ))}
                </div>
              ) : null}

              <Stack direction="row" gap={8} wrap align="flex-end">
                {orderStatus === 'ordered' ? (
                  <Can anyOf="laboratory:collect:lab">
                    <Button size="sm" loading={working === 'collect'} onClick={() => void runWorkflow('collect')}>
                      Collect
                    </Button>
                  </Can>
                ) : null}
                {orderStatus === 'ordered' || orderStatus === 'collected' ? (
                  <Can anyOf="laboratory:write:lab">
                    <Button size="sm" loading={working === 'receive'} onClick={() => void runWorkflow('receive')}>
                      Receive
                    </Button>
                  </Can>
                ) : null}
                {orderStatus === 'received' ? (
                  <Can anyOf="laboratory:write:lab">
                    <Button size="sm" loading={working === 'start'} onClick={() => void runWorkflow('start')}>
                      {t('Start')}
                    </Button>
                  </Can>
                ) : null}
                {orderStatus === 'processing' ? (
                  <Can anyOf="laboratory:write:lab">
                    <Button size="sm" loading={working === 'results'} onClick={() => void saveResults()}>
                      Save results
                    </Button>
                  </Can>
                ) : null}
                {orderStatus === 'resulted' && order?.resultStatus !== 'verified' && order?.resultStatus !== 'released' ? (
                  <>
                    {detail.tests.some((test) => test.isDeltaBlocked) ? (
                      <div style={{ width: 240 }}>
                        <Input
                          label="Delta override note"
                          value={overrideNote}
                          onChange={(e) => setOverrideNote(e.target.value)}
                        />
                      </div>
                    ) : null}
                    <Can anyOf="laboratory:verify:lab">
                      <Button size="sm" loading={working === 'verify'} onClick={() => void runWorkflow('verify')}>
                        {t('Verify')}
                      </Button>
                    </Can>
                  </>
                ) : null}
                {orderStatus === 'resulted' && order?.resultStatus === 'verified' ? (
                  <Can anyOf="laboratory:verify:lab">
                    <Button size="sm" loading={working === 'release'} onClick={() => void runWorkflow('release')}>
                      Release
                    </Button>
                  </Can>
                ) : null}
                <div style={{ flex: 1 }} />
                {orderStatus === 'ordered' || orderStatus === 'collected' ? (
                  <Can anyOf="laboratory:write:lab">
                    <Stack direction="row" gap={8} align="flex-end" wrap>
                      <div style={{ width: 180 }}>
                        <Input label="Reject reason" value={rejectReason} onChange={(e) => setRejectReason(e.target.value)} />
                      </div>
                      <Button size="sm" variant="danger" loading={working === 'reject'} onClick={() => void rejectOrder()}>
                        {t('Reject')}
                      </Button>
                    </Stack>
                  </Can>
                ) : null}
              </Stack>

              {orderStatus === 'processing' ? (
                <Stack gap={10}>
                  <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)' }}>ENTER RESULTS</div>
                  {detail.tests.map((test) => {
                    const d = resultsDrafts[test.id] ?? { resultValue: '', unit: '', referenceRange: '' };
                    return (
                      <Stack key={test.id} direction="row" gap={8} wrap>
                        <div style={{ flex: 2, minWidth: 180 }}>
                          <Input
                            label={`Result - ${test.testName}`}
                            value={d.resultValue}
                            onChange={(e) =>
                              setResultsDrafts({ ...resultsDrafts, [test.id]: { ...d, resultValue: e.target.value } })
                            }
                          />
                        </div>
                        <div style={{ flex: 1, minWidth: 120 }}>
                          <Input
                            label={`Unit - ${test.testCode}`}
                            value={d.unit}
                            onChange={(e) => setResultsDrafts({ ...resultsDrafts, [test.id]: { ...d, unit: e.target.value } })}
                          />
                        </div>
                        <div style={{ flex: 1, minWidth: 140 }}>
                          <Input
                            label={`Reference range - ${test.testCode}`}
                            value={d.referenceRange}
                            onChange={(e) =>
                              setResultsDrafts({ ...resultsDrafts, [test.id]: { ...d, referenceRange: e.target.value } })
                            }
                          />
                        </div>
                      </Stack>
                    );
                  })}
                </Stack>
              ) : null}
            </>
          ) : modalError ? null : (
            <StatusIndicator tone="information" label="Loading order..." />
          )}
        </Stack>
      </Modal>
    </div>
  );
}
