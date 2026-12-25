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
  t,
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
type TabKey = 'eqas' | 'home' | 'outsourced' | 'amc' | 'traceability' | 'critical';

interface Summary {
  pendingEqas: number;
  homeCollectionsScheduled: number;
  outsourcedPending: number;
  amcExpiring: number;
  criticalResultsOpen: number;
}

interface Eqas {
  id: string;
  labSection: string;
  analyte: string;
  cyclePeriod: string;
  resultValue: number | null;
  targetValue: number | null;
  deviationPct: number | null;
  status: string;
  reviewedBy: string | null;
  reviewedAt: string | null;
  notes: string | null;
}

interface HomeCollection {
  id: string;
  patientId: string;
  collectorName: string;
  address: string | null;
  city: string | null;
  pincode: string | null;
  scheduledAt: string | null;
  collectedAt: string | null;
  status: string;
  specimenCount: number | null;
  notes: string | null;
}

interface OutsourcedLab {
  id: string;
  patientId: string;
  partnerLabName: string;
  testName: string;
  sentAt: string | null;
  expectedAt: string | null;
  receivedAt: string | null;
  status: string;
  reportReference: string | null;
  costInr: number | null;
  notes: string | null;
}

interface AnalyzerAmc {
  id: string;
  analyzerName: string;
  serialNumber: string | null;
  vendorName: string;
  amcStart: string | null;
  amcEnd: string | null;
  status: string;
  lastPmDate: string | null;
  nextPmDate: string | null;
  notes: string | null;
}

interface Traceability {
  id: string;
  barcode: string;
  specimenType: string | null;
  collectedBy: string | null;
  collectedAt: string | null;
  receivedAt: string | null;
  processedAt: string | null;
  reportedAt: string | null;
  status: string;
  notes: string | null;
}

interface CriticalClosure {
  id: string;
  patientId: string;
  testName: string;
  resultValue: string | null;
  criticalFlag: boolean;
  calledTo: string | null;
  calledAt: string | null;
  acknowledgedBy: string | null;
  acknowledgedAt: string | null;
  status: string;
  notes: string | null;
}

const TABS: { key: TabKey; label: string }[] = [
  { key: 'eqas', label: 'EQAS' },
  { key: 'home', label: 'Home collection' },
  { key: 'outsourced', label: 'Outsourced lab' },
  { key: 'amc', label: 'Analyzer AMC' },
  { key: 'traceability', label: 'Traceability' },
  { key: 'critical', label: 'Critical closures' },
];

const WRITE_PERM = 'diagnosticsops:write:case';
const MANAGE_PERM = 'diagnosticsops:manage:quality';

const num = (value: string) => (value.trim() ? Number(value) : undefined);
const iso = (value: string) => (value ? new Date(value).toISOString() : undefined);
const dt = (value: string | null) => (value ? value.slice(0, 16).replace('T', ' ') : '-');

function statusTone(status: string): BadgeVariant {
  switch (status) {
    case 'ACCEPTABLE':
    case 'COLLECTED':
    case 'RECEIVED':
    case 'REPORTED':
    case 'ACTIVE':
    case 'CLOSED':
      return 'success';
    case 'PENDING':
    case 'SCHEDULED':
    case 'SENT':
    case 'IN_TRANSIT':
    case 'EXPIRING':
    case 'PROCESSED':
    case 'CALLED':
    case 'ACKNOWLEDGED':
      return 'warning';
    case 'UNACCEPTABLE':
    case 'CANCELLED':
    case 'EXPIRED':
    case 'REJECTED':
      return 'critical';
    case 'OPEN':
      return 'information';
    default:
      return 'neutral';
  }
}

const emptyEqas = { labSection: '', analyte: '', cyclePeriod: '', resultValue: '', targetValue: '', notes: '' };
const emptyHome = { patientId: '', collectorName: '', address: '', city: '', pincode: '', scheduledAt: '', notes: '' };
const emptyOutsourced = { patientId: '', partnerLabName: '', testName: '', expectedAt: '', costInr: '', notes: '' };
const emptyAmc = {
  analyzerName: '',
  serialNumber: '',
  vendorName: '',
  amcStart: '',
  amcEnd: '',
  lastPmDate: '',
  nextPmDate: '',
  notes: '',
};
const emptyTrace = { barcode: '', specimenType: '', collectedBy: '', notes: '' };
const emptyCritical = { patientId: '', testName: '', resultValue: '', criticalFlag: 'true', notes: '' };

/**
 * Diagnostics operations (IND-10 / CLN-01 / CLN-21): NABL/EQAS, home collection,
 * outsourced lab, analyzer AMC, sample traceability and critical result closure.
 */
export function DiagnosticsOpsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<TabKey>('eqas');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [eqasRows, setEqasRows] = useState<Eqas[]>([]);
  const [homeRows, setHomeRows] = useState<HomeCollection[]>([]);
  const [outsourcedRows, setOutsourcedRows] = useState<OutsourcedLab[]>([]);
  const [amcRows, setAmcRows] = useState<AnalyzerAmc[]>([]);
  const [traceRows, setTraceRows] = useState<Traceability[]>([]);
  const [criticalRows, setCriticalRows] = useState<CriticalClosure[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [eqasForm, setEqasForm] = useState(emptyEqas);
  const [homeForm, setHomeForm] = useState(emptyHome);
  const [outsourcedForm, setOutsourcedForm] = useState(emptyOutsourced);
  const [amcForm, setAmcForm] = useState(emptyAmc);
  const [traceForm, setTraceForm] = useState(emptyTrace);
  const [criticalForm, setCriticalForm] = useState(emptyCritical);

  const load = useCallback(async () => {
    try {
      const [summaryView, eqasList, homeList, outsourcedList, amcList, traceList, criticalList] = await Promise.all([
        apiFetch<Summary>('/diagnostics-ops/summary').catch(() => null),
        apiFetch<Eqas[]>('/diagnostics-ops/eqas').catch(() => [] as Eqas[]),
        apiFetch<HomeCollection[]>('/diagnostics-ops/home-collections').catch(() => [] as HomeCollection[]),
        apiFetch<OutsourcedLab[]>('/diagnostics-ops/outsourced').catch(() => [] as OutsourcedLab[]),
        apiFetch<AnalyzerAmc[]>('/diagnostics-ops/amc').catch(() => [] as AnalyzerAmc[]),
        apiFetch<Traceability[]>('/diagnostics-ops/traceability').catch(() => [] as Traceability[]),
        apiFetch<CriticalClosure[]>('/diagnostics-ops/critical-closures').catch(() => [] as CriticalClosure[]),
      ]);
      setSummary(summaryView ?? null);
      setEqasRows(eqasList ?? []);
      setHomeRows(homeList ?? []);
      setOutsourcedRows(outsourcedList ?? []);
      setAmcRows(amcList ?? []);
      setTraceRows(traceList ?? []);
      setCriticalRows(criticalList ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load diagnostics operations data');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  useRealtimeRefresh(['diagnosticsops'], load);

  async function mutate(path: string, method: string, body: unknown, message: string, onSuccess?: () => void) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      setNotice(message);
      onSuccess?.();
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : message);
    } finally {
      setBusy(false);
    }
  }

  function saveEqas() {
    if (!eqasForm.labSection.trim() || !eqasForm.analyte.trim() || !eqasForm.cyclePeriod.trim()) {
      return setError('Lab section, analyte and cycle period are required.');
    }
    void mutate(
      '/diagnostics-ops/eqas',
      'POST',
      {
        labSection: eqasForm.labSection.trim(),
        analyte: eqasForm.analyte.trim(),
        cyclePeriod: eqasForm.cyclePeriod.trim(),
        resultValue: num(eqasForm.resultValue),
        targetValue: num(eqasForm.targetValue),
        notes: eqasForm.notes.trim() || undefined,
      },
      'EQAS record saved',
      () => setEqasForm(emptyEqas),
    );
  }

  function saveHome() {
    if (!homeForm.patientId.trim() || !homeForm.collectorName.trim()) {
      return setError('Patient ID and collector name are required.');
    }
    void mutate(
      '/diagnostics-ops/home-collections',
      'POST',
      {
        patientId: homeForm.patientId.trim(),
        collectorName: homeForm.collectorName.trim(),
        address: homeForm.address.trim() || undefined,
        city: homeForm.city.trim() || undefined,
        pincode: homeForm.pincode.trim() || undefined,
        scheduledAt: iso(homeForm.scheduledAt),
        notes: homeForm.notes.trim() || undefined,
      },
      'Home collection scheduled',
      () => setHomeForm(emptyHome),
    );
  }

  function saveOutsourced() {
    if (!outsourcedForm.patientId.trim() || !outsourcedForm.partnerLabName.trim() || !outsourcedForm.testName.trim()) {
      return setError('Patient ID, partner lab and test name are required.');
    }
    void mutate(
      '/diagnostics-ops/outsourced',
      'POST',
      {
        patientId: outsourcedForm.patientId.trim(),
        partnerLabName: outsourcedForm.partnerLabName.trim(),
        testName: outsourcedForm.testName.trim(),
        expectedAt: iso(outsourcedForm.expectedAt),
        costInr: num(outsourcedForm.costInr),
        notes: outsourcedForm.notes.trim() || undefined,
      },
      'Outsourced test saved',
      () => setOutsourcedForm(emptyOutsourced),
    );
  }

  function saveAmc() {
    if (!amcForm.analyzerName.trim() || !amcForm.vendorName.trim()) {
      return setError('Analyzer name and vendor name are required.');
    }
    void mutate(
      '/diagnostics-ops/amc',
      'POST',
      {
        analyzerName: amcForm.analyzerName.trim(),
        serialNumber: amcForm.serialNumber.trim() || undefined,
        vendorName: amcForm.vendorName.trim(),
        amcStart: amcForm.amcStart || undefined,
        amcEnd: amcForm.amcEnd || undefined,
        lastPmDate: amcForm.lastPmDate || undefined,
        nextPmDate: amcForm.nextPmDate || undefined,
        notes: amcForm.notes.trim() || undefined,
      },
      'Analyzer AMC saved',
      () => setAmcForm(emptyAmc),
    );
  }

  function saveTrace() {
    if (!traceForm.barcode.trim()) return setError('Barcode is required.');
    void mutate(
      '/diagnostics-ops/traceability',
      'POST',
      {
        barcode: traceForm.barcode.trim(),
        specimenType: traceForm.specimenType.trim() || undefined,
        collectedBy: traceForm.collectedBy.trim() || undefined,
        notes: traceForm.notes.trim() || undefined,
      },
      'Sample registered',
      () => setTraceForm(emptyTrace),
    );
  }

  function saveCritical() {
    if (!criticalForm.patientId.trim() || !criticalForm.testName.trim()) {
      return setError('Patient ID and test name are required.');
    }
    void mutate(
      '/diagnostics-ops/critical-closures',
      'POST',
      {
        patientId: criticalForm.patientId.trim(),
        testName: criticalForm.testName.trim(),
        resultValue: criticalForm.resultValue.trim() || undefined,
        criticalFlag: criticalForm.criticalFlag === 'true',
        notes: criticalForm.notes.trim() || undefined,
      },
      'Critical result logged',
      () => setCriticalForm(emptyCritical),
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Diagnostics Operations')}
        description={t('NABL/EQAS, home collection, outsourced lab, analyzer AMC, traceability and critical result closure.')}
        actions={
          <Button variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 12 }}>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Pending EQAS')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.pendingEqas ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Home collections scheduled')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.homeCollectionsScheduled ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Outsourced pending')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.outsourcedPending ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('AMC expiring')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.amcExpiring ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Critical results open')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.criticalResultsOpen ?? 0}</div>
          </ContentPanel>
        </div>

        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
          {TABS.map((entry) => (
            <Button key={entry.key} size="sm" variant={tab === entry.key ? 'primary' : 'outline'} onClick={() => setTab(entry.key)}>
              {t(entry.label)}
            </Button>
          ))}
        </div>

        {tab === 'eqas' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record EQAS cycle')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Lab section')} value={eqasForm.labSection} onChange={(e) => setEqasForm({ ...eqasForm, labSection: e.target.value })} />
                  <Input label={t('Analyte')} value={eqasForm.analyte} onChange={(e) => setEqasForm({ ...eqasForm, analyte: e.target.value })} />
                  <Input label={t('Cycle period')} value={eqasForm.cyclePeriod} onChange={(e) => setEqasForm({ ...eqasForm, cyclePeriod: e.target.value })} />
                  <Input label={t('Result value')} type="number" step="0.01" value={eqasForm.resultValue} onChange={(e) => setEqasForm({ ...eqasForm, resultValue: e.target.value })} />
                  <Input label={t('Target value')} type="number" step="0.01" value={eqasForm.targetValue} onChange={(e) => setEqasForm({ ...eqasForm, targetValue: e.target.value })} />
                  <Input label={t('Notes')} value={eqasForm.notes} onChange={(e) => setEqasForm({ ...eqasForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveEqas}>{t('Save EQAS')}</Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('EQAS records')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Section')}</TableHead>
                    <TableHead>{t('Analyte')}</TableHead>
                    <TableHead>{t('Cycle')}</TableHead>
                    <TableHead>{t('Result / target')}</TableHead>
                    <TableHead>{t('Deviation %')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead>{t('Notes')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {eqasRows.length === 0 ? <TableRow><TableCell colSpan={8}>{t('No EQAS records.')}</TableCell></TableRow> : null}
                  {eqasRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.labSection}</TableCell>
                      <TableCell>{row.analyte}</TableCell>
                      <TableCell>{row.cyclePeriod}</TableCell>
                      <TableCell>{row.resultValue ?? '-'} / {row.targetValue ?? '-'}</TableCell>
                      <TableCell>{row.deviationPct != null ? row.deviationPct.toFixed(2) : '-'}</TableCell>
                      <TableCell><Badge variant={statusTone(row.status)}>{row.status}</Badge></TableCell>
                      <TableCell>{row.notes ?? '-'}</TableCell>
                      <TableCell>
                        <Can anyOf={MANAGE_PERM}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status !== 'ACCEPTABLE' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/diagnostics-ops/eqas/${row.id}/status`, 'PATCH', { status: 'ACCEPTABLE' }, 'EQAS marked acceptable')}>
                                {t('Accept')}
                              </Button>
                            ) : null}
                            {row.status !== 'UNACCEPTABLE' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/diagnostics-ops/eqas/${row.id}/status`, 'PATCH', { status: 'UNACCEPTABLE' }, 'EQAS marked unacceptable')}>
                                {t('Unacceptable')}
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
          </>
        ) : null}

        {tab === 'home' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Schedule home collection')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={homeForm.patientId} onChange={(e) => setHomeForm({ ...homeForm, patientId: e.target.value })} />
                  <Input label={t('Collector name')} value={homeForm.collectorName} onChange={(e) => setHomeForm({ ...homeForm, collectorName: e.target.value })} />
                  <Input label={t('Address')} value={homeForm.address} onChange={(e) => setHomeForm({ ...homeForm, address: e.target.value })} />
                  <Input label={t('City')} value={homeForm.city} onChange={(e) => setHomeForm({ ...homeForm, city: e.target.value })} />
                  <Input label={t('Pincode')} value={homeForm.pincode} onChange={(e) => setHomeForm({ ...homeForm, pincode: e.target.value })} />
                  <Input label={t('Scheduled at')} type="datetime-local" value={homeForm.scheduledAt} onChange={(e) => setHomeForm({ ...homeForm, scheduledAt: e.target.value })} />
                  <Input label={t('Notes')} value={homeForm.notes} onChange={(e) => setHomeForm({ ...homeForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveHome}>{t('Save home collection')}</Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Home collections')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Collector')}</TableHead>
                    <TableHead>{t('Address')}</TableHead>
                    <TableHead>{t('Scheduled')}</TableHead>
                    <TableHead>{t('Collected')}</TableHead>
                    <TableHead>{t('Specimens')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {homeRows.length === 0 ? <TableRow><TableCell colSpan={8}>{t('No home collections.')}</TableCell></TableRow> : null}
                  {homeRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.collectorName}</TableCell>
                      <TableCell>{[row.address, row.city, row.pincode].filter(Boolean).join(', ') || '-'}</TableCell>
                      <TableCell>{dt(row.scheduledAt)}</TableCell>
                      <TableCell>{dt(row.collectedAt)}</TableCell>
                      <TableCell>{row.specimenCount ?? '-'}</TableCell>
                      <TableCell><Badge variant={statusTone(row.status)}>{row.status}</Badge></TableCell>
                      <TableCell>
                        <Can anyOf={WRITE_PERM}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status === 'SCHEDULED' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/diagnostics-ops/home-collections/${row.id}/status`, 'PATCH', { status: 'COLLECTED' }, 'Home collection completed')}>
                                {t('Mark collected')}
                              </Button>
                            ) : null}
                            {row.status !== 'CANCELLED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/diagnostics-ops/home-collections/${row.id}/status`, 'PATCH', { status: 'CANCELLED' }, 'Home collection cancelled')}>
                                {t('Cancel')}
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
          </>
        ) : null}

        {tab === 'outsourced' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Send outsourced test')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={outsourcedForm.patientId} onChange={(e) => setOutsourcedForm({ ...outsourcedForm, patientId: e.target.value })} />
                  <Input label={t('Partner lab')} value={outsourcedForm.partnerLabName} onChange={(e) => setOutsourcedForm({ ...outsourcedForm, partnerLabName: e.target.value })} />
                  <Input label={t('Test name')} value={outsourcedForm.testName} onChange={(e) => setOutsourcedForm({ ...outsourcedForm, testName: e.target.value })} />
                  <Input label={t('Expected at')} type="datetime-local" value={outsourcedForm.expectedAt} onChange={(e) => setOutsourcedForm({ ...outsourcedForm, expectedAt: e.target.value })} />
                  <Input label={t('Cost INR')} type="number" step="0.01" value={outsourcedForm.costInr} onChange={(e) => setOutsourcedForm({ ...outsourcedForm, costInr: e.target.value })} />
                  <Input label={t('Notes')} value={outsourcedForm.notes} onChange={(e) => setOutsourcedForm({ ...outsourcedForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveOutsourced}>{t('Save outsourced')}</Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Outsourced lab')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Partner lab')}</TableHead>
                    <TableHead>{t('Test')}</TableHead>
                    <TableHead>{t('Sent')}</TableHead>
                    <TableHead>{t('Expected')}</TableHead>
                    <TableHead>{t('Received')}</TableHead>
                    <TableHead>{t('Report ref')}</TableHead>
                    <TableHead>{t('Cost INR')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {outsourcedRows.length === 0 ? <TableRow><TableCell colSpan={10}>{t('No outsourced tests.')}</TableCell></TableRow> : null}
                  {outsourcedRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.partnerLabName}</TableCell>
                      <TableCell>{row.testName}</TableCell>
                      <TableCell>{dt(row.sentAt)}</TableCell>
                      <TableCell>{dt(row.expectedAt)}</TableCell>
                      <TableCell>{dt(row.receivedAt)}</TableCell>
                      <TableCell>{row.reportReference ?? '-'}</TableCell>
                      <TableCell>{row.costInr ?? '-'}</TableCell>
                      <TableCell><Badge variant={statusTone(row.status)}>{row.status}</Badge></TableCell>
                      <TableCell>
                        <Can anyOf={WRITE_PERM}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status === 'SENT' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/diagnostics-ops/outsourced/${row.id}/status`, 'PATCH', { status: 'IN_TRANSIT' }, 'Outsourced test in transit')}>
                                {t('In transit')}
                              </Button>
                            ) : null}
                            {row.status === 'SENT' || row.status === 'IN_TRANSIT' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/diagnostics-ops/outsourced/${row.id}/status`, 'PATCH', { status: 'RECEIVED' }, 'Outsourced report received')}>
                                {t('Mark received')}
                              </Button>
                            ) : null}
                            {row.status !== 'CANCELLED' && row.status !== 'RECEIVED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/diagnostics-ops/outsourced/${row.id}/status`, 'PATCH', { status: 'CANCELLED' }, 'Outsourced test cancelled')}>
                                {t('Cancel')}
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
          </>
        ) : null}

        {tab === 'amc' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Add analyzer AMC')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Analyzer name')} value={amcForm.analyzerName} onChange={(e) => setAmcForm({ ...amcForm, analyzerName: e.target.value })} />
                  <Input label={t('Serial number')} value={amcForm.serialNumber} onChange={(e) => setAmcForm({ ...amcForm, serialNumber: e.target.value })} />
                  <Input label={t('Vendor name')} value={amcForm.vendorName} onChange={(e) => setAmcForm({ ...amcForm, vendorName: e.target.value })} />
                  <Input label={t('AMC start')} type="date" value={amcForm.amcStart} onChange={(e) => setAmcForm({ ...amcForm, amcStart: e.target.value })} />
                  <Input label={t('AMC end')} type="date" value={amcForm.amcEnd} onChange={(e) => setAmcForm({ ...amcForm, amcEnd: e.target.value })} />
                  <Input label={t('Last PM date')} type="date" value={amcForm.lastPmDate} onChange={(e) => setAmcForm({ ...amcForm, lastPmDate: e.target.value })} />
                  <Input label={t('Next PM date')} type="date" value={amcForm.nextPmDate} onChange={(e) => setAmcForm({ ...amcForm, nextPmDate: e.target.value })} />
                  <Input label={t('Notes')} value={amcForm.notes} onChange={(e) => setAmcForm({ ...amcForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveAmc}>{t('Save AMC')}</Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Analyzer AMC')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Analyzer')}</TableHead>
                    <TableHead>{t('Serial')}</TableHead>
                    <TableHead>{t('Vendor')}</TableHead>
                    <TableHead>{t('AMC period')}</TableHead>
                    <TableHead>{t('Last / next PM')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {amcRows.length === 0 ? <TableRow><TableCell colSpan={7}>{t('No analyzer AMC records.')}</TableCell></TableRow> : null}
                  {amcRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.analyzerName}</TableCell>
                      <TableCell>{row.serialNumber ?? '-'}</TableCell>
                      <TableCell>{row.vendorName}</TableCell>
                      <TableCell>{row.amcStart ?? '-'} to {row.amcEnd ?? '-'}</TableCell>
                      <TableCell>{row.lastPmDate ?? '-'} / {row.nextPmDate ?? '-'}</TableCell>
                      <TableCell><Badge variant={statusTone(row.status)}>{row.status}</Badge></TableCell>
                      <TableCell>
                        <Can anyOf={WRITE_PERM}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status !== 'ACTIVE' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/diagnostics-ops/amc/${row.id}/status`, 'PATCH', { status: 'ACTIVE' }, 'AMC marked active')}>
                                {t('Active')}
                              </Button>
                            ) : null}
                            {row.status !== 'EXPIRING' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/diagnostics-ops/amc/${row.id}/status`, 'PATCH', { status: 'EXPIRING' }, 'AMC marked expiring')}>
                                {t('Expiring')}
                              </Button>
                            ) : null}
                            {row.status !== 'EXPIRED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/diagnostics-ops/amc/${row.id}/status`, 'PATCH', { status: 'EXPIRED' }, 'AMC marked expired')}>
                                {t('Expired')}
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
          </>
        ) : null}

        {tab === 'traceability' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Register sample barcode')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Barcode')} value={traceForm.barcode} onChange={(e) => setTraceForm({ ...traceForm, barcode: e.target.value })} />
                  <Input label={t('Specimen type')} value={traceForm.specimenType} onChange={(e) => setTraceForm({ ...traceForm, specimenType: e.target.value })} />
                  <Input label={t('Collected by')} value={traceForm.collectedBy} onChange={(e) => setTraceForm({ ...traceForm, collectedBy: e.target.value })} />
                  <Input label={t('Notes')} value={traceForm.notes} onChange={(e) => setTraceForm({ ...traceForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveTrace}>{t('Save sample')}</Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Sample traceability')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Barcode')}</TableHead>
                    <TableHead>{t('Specimen')}</TableHead>
                    <TableHead>{t('Collected by')}</TableHead>
                    <TableHead>{t('Collected')}</TableHead>
                    <TableHead>{t('Received')}</TableHead>
                    <TableHead>{t('Processed')}</TableHead>
                    <TableHead>{t('Reported')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {traceRows.length === 0 ? <TableRow><TableCell colSpan={9}>{t('No samples tracked.')}</TableCell></TableRow> : null}
                  {traceRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.barcode}</TableCell>
                      <TableCell>{row.specimenType ?? '-'}</TableCell>
                      <TableCell>{row.collectedBy ?? '-'}</TableCell>
                      <TableCell>{dt(row.collectedAt)}</TableCell>
                      <TableCell>{dt(row.receivedAt)}</TableCell>
                      <TableCell>{dt(row.processedAt)}</TableCell>
                      <TableCell>{dt(row.reportedAt)}</TableCell>
                      <TableCell><Badge variant={statusTone(row.status)}>{row.status}</Badge></TableCell>
                      <TableCell>
                        <Can anyOf={WRITE_PERM}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status === 'COLLECTED' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/diagnostics-ops/traceability/${row.id}/status`, 'PATCH', { status: 'RECEIVED' }, 'Sample received')}>
                                {t('Receive')}
                              </Button>
                            ) : null}
                            {row.status === 'RECEIVED' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/diagnostics-ops/traceability/${row.id}/status`, 'PATCH', { status: 'PROCESSED' }, 'Sample processed')}>
                                {t('Process')}
                              </Button>
                            ) : null}
                            {row.status === 'PROCESSED' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/diagnostics-ops/traceability/${row.id}/status`, 'PATCH', { status: 'REPORTED' }, 'Sample reported')}>
                                {t('Report')}
                              </Button>
                            ) : null}
                            {row.status !== 'REJECTED' && row.status !== 'REPORTED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/diagnostics-ops/traceability/${row.id}/status`, 'PATCH', { status: 'REJECTED' }, 'Sample rejected')}>
                                {t('Reject')}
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
          </>
        ) : null}

        {tab === 'critical' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Log critical result')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={criticalForm.patientId} onChange={(e) => setCriticalForm({ ...criticalForm, patientId: e.target.value })} />
                  <Input label={t('Test name')} value={criticalForm.testName} onChange={(e) => setCriticalForm({ ...criticalForm, testName: e.target.value })} />
                  <Input label={t('Result value')} value={criticalForm.resultValue} onChange={(e) => setCriticalForm({ ...criticalForm, resultValue: e.target.value })} />
                  <Select label={t('Critical flag')} value={criticalForm.criticalFlag} onChange={(e) => setCriticalForm({ ...criticalForm, criticalFlag: e.target.value })}>
                    <option value="true">{t('Yes')}</option>
                    <option value="false">{t('No')}</option>
                  </Select>
                  <Input label={t('Notes')} value={criticalForm.notes} onChange={(e) => setCriticalForm({ ...criticalForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveCritical}>{t('Save critical result')}</Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Critical result closure')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Test')}</TableHead>
                    <TableHead>{t('Result')}</TableHead>
                    <TableHead>{t('Critical')}</TableHead>
                    <TableHead>{t('Called to')}</TableHead>
                    <TableHead>{t('Called at')}</TableHead>
                    <TableHead>{t('Acknowledged by')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {criticalRows.length === 0 ? <TableRow><TableCell colSpan={9}>{t('No critical results logged.')}</TableCell></TableRow> : null}
                  {criticalRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.testName}</TableCell>
                      <TableCell>{row.resultValue ?? '-'}</TableCell>
                      <TableCell>{row.criticalFlag ? t('Yes') : t('No')}</TableCell>
                      <TableCell>{row.calledTo ?? '-'}</TableCell>
                      <TableCell>{dt(row.calledAt)}</TableCell>
                      <TableCell>{row.acknowledgedBy ?? '-'}</TableCell>
                      <TableCell><Badge variant={statusTone(row.status)}>{row.status}</Badge></TableCell>
                      <TableCell>
                        <Can anyOf={WRITE_PERM}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status === 'OPEN' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/diagnostics-ops/critical-closures/${row.id}/status`, 'PATCH', { status: 'CALLED' }, 'Critical result called')}>
                                {t('Mark called')}
                              </Button>
                            ) : null}
                            {row.status === 'CALLED' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/diagnostics-ops/critical-closures/${row.id}/status`, 'PATCH', { status: 'ACKNOWLEDGED' }, 'Critical result acknowledged')}>
                                {t('Acknowledge')}
                              </Button>
                            ) : null}
                            {row.status !== 'CLOSED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/diagnostics-ops/critical-closures/${row.id}/status`, 'PATCH', { status: 'CLOSED' }, 'Critical result closed')}>
                                {t('Close')}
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
          </>
        ) : null}
      </Stack>
    </div>
  );
}
