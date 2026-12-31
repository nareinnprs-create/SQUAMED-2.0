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
import { PatientPicker, type PatientOption } from '@/components/patient-picker';
import { formatIndianDateTime } from '@/lib/format-inr';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { statusLabel } from '@/lib/labels';
import {
  LabCollectionPanel,
  LabCompliancePanel,
  LabConnectorPanel,
  LabCriticalPanel,
  LabOrderPrintActions,
  LabReferralsPanel,
  LabSynopticPanel,
} from './lab-india-panels';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

function fmtNum(value: unknown): string {
  const n = Number(value);
  return Number.isFinite(n) ? n.toFixed(2) : '-';
}

function zNum(value: unknown): number {
  const n = Number(value);
  return Number.isFinite(n) ? n : 0;
}

const TABS = [
  'Orders',
  'Collection',
  'Microbiology',
  'Histopathology',
  'Synoptic',
  'Critical results',
  'Referrals',
  'Compliance',
  'Quality control',
  'Calibrations',
  'Chain of custody',
  'Reference ranges',
  'Analyzer',
];

interface CollectionCenterOption {
  id: string;
  code: string;
  name: string;
  isActive: boolean;
}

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

interface MicroCulture {
  id: string;
  labOrderId: string;
  specimenType: string;
  status: string;
  organismCode: string | null;
  organismName: string | null;
  notes: string | null;
  createdAt: string | null;
}

interface MicroAst {
  id: string;
  antibioticCode: string;
  antibioticName: string;
  susceptibility: string;
  mic: number | null;
  panel: string;
}

interface CultureDetail {
  culture: MicroCulture;
  ast: MicroAst[];
}

interface PathSpecimen {
  id: string;
  patientId: string;
  accessionNo: string;
  specimenType: string;
  site: string | null;
  grossDescription: string | null;
  status: string;
  diagnosisCode: string | null;
  diagnosisText: string | null;
  createdAt: string | null;
}

interface PathSlide {
  id: string;
  slideNo: number;
  stain: string;
  status: string;
  readyAt: string | null;
}

interface SpecimenDetail {
  specimen: PathSpecimen;
  slides: PathSlide[];
}

interface QcRun {
  id: string;
  instrument: string | null;
  testCode: string;
  level: string;
  observedValue: number;
  targetMean: number;
  targetSd: number;
  zValue: number;
  westgardRules: string | null;
  status: string;
  note: string | null;
  runAt: string | null;
}

interface LeveyJenningsPoint {
  id: string;
  runAt: string | null;
  observedValue: number;
  targetMean: number;
  targetSd: number;
  zValue: number;
  westgardRules: string[];
  status: string;
  instrument: string | null;
  level: string;
  note: string | null;
}

interface LeveyJennings {
  testCode: string;
  level: string | null;
  instrument: string | null;
  targetMean: number | null;
  targetSd: number | null;
  acceptedCount: number;
  warningCount: number;
  rejectedCount: number;
  points: LeveyJenningsPoint[];
}

interface CalibrationRecord {
  id: string;
  instrument: string;
  testCode: string;
  calibrationType: string;
  standardLot: string | null;
  expectedValue: number | null;
  measuredValue: number | null;
  unit: string | null;
  acceptanceLimitPct: number;
  deviationPct: number | null;
  result: string;
  notes: string | null;
  performedAt: string | null;
  nextDueAt: string | null;
}

interface CustodyEntry {
  event: string;
  actorId: string | null;
  note: string | null;
  occurredAt: string | null;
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

function shortId(value: string | null | undefined): string {
  if (!value) return '-';
  return value.length > 8 ? `${value.slice(0, 8)}...` : value;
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
  const [loadingOrders, setLoadingOrders] = useState(true);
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
  const [collectionMode, setCollectionMode] = useState('CENTER');
  const [collectionCenterId, setCollectionCenterId] = useState('');
  const [homeAddress, setHomeAddress] = useState('');
  const [homeCollectionAt, setHomeCollectionAt] = useState('');
  const [collectionCenters, setCollectionCenters] = useState<CollectionCenterOption[]>([]);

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

  // Microbiology
  const [cultures, setCultures] = useState<MicroCulture[]>([]);
  const [cultureStatus, setCultureStatus] = useState('ALL');
  const [cultureForm, setCultureForm] = useState({ labOrderId: '', specimenType: '', notes: '' });
  const [cultureDetail, setCultureDetail] = useState<CultureDetail | null>(null);
  const [organismForm, setOrganismForm] = useState({ organismCode: '', organismName: '' });
  const [astForm, setAstForm] = useState({
    panel: '',
    antibioticCode: '',
    antibioticName: '',
    susceptibility: 'S',
    mic: '',
  });

  // Histopathology / cytology
  const [specimens, setSpecimens] = useState<PathSpecimen[]>([]);
  const [specimenForm, setSpecimenForm] = useState({ patientId: '', specimenType: 'HISTO', site: '' });
  const [specimenPatient, setSpecimenPatient] = useState<PatientOption | null>(null);
  const [specimenDetail, setSpecimenDetail] = useState<SpecimenDetail | null>(null);
  const [grossText, setGrossText] = useState('');
  const [slideStain, setSlideStain] = useState('H&E');
  const [signOutForm, setSignOutForm] = useState({ diagnosisCode: '', diagnosisText: '' });

  // Quality control / Levey-Jennings
  const [qcRuns, setQcRuns] = useState<QcRun[]>([]);
  const [qcForm, setQcForm] = useState({
    testCode: '',
    level: 'NORMAL',
    observedValue: '',
    targetMean: '',
    targetSd: '',
    instrument: '',
    note: '',
  });
  const [ljTestCode, setLjTestCode] = useState('');
  const [ljLevel, setLjLevel] = useState('');
  const [leveyJennings, setLeveyJennings] = useState<LeveyJennings | null>(null);

  // Calibrations
  const [calibrations, setCalibrations] = useState<CalibrationRecord[]>([]);
  const [calibrationForm, setCalibrationForm] = useState({
    instrument: '',
    testCode: '',
    calibrationType: 'ROUTINE',
    standardLot: '',
    expectedValue: '',
    measuredValue: '',
    unit: '',
    acceptanceLimitPct: '2',
    notes: '',
    nextDueAt: '',
  });

  // Chain of custody
  const [custodyOrderId, setCustodyOrderId] = useState('');
  const [custodyRows, setCustodyRows] = useState<CustodyEntry[]>([]);
  const [custodyForm, setCustodyForm] = useState({ event: '', note: '' });

  const loadOrders = useCallback(async () => {
    setLoadingOrders(true);
    try {
      const params = new URLSearchParams();
      if (status !== 'all') params.set('status', status);
      if (resultStatus !== 'all') params.set('resultStatus', resultStatus);
      const query = params.toString() ? `?${params.toString()}` : '';
      setOrders((await apiFetch<LabOrderView[]>(`/lab/orders${query}`)) ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load lab orders');
    } finally {
      setLoadingOrders(false);
    }
  }, [apiFetch, status, resultStatus]);

  const loadRanges = useCallback(async () => {
    try {
      setRanges((await apiFetch<ReferenceRange[]>('/lab/reference-ranges')) ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load reference ranges');
    }
  }, [apiFetch]);

  const loadCultures = useCallback(async () => {
    try {
      const query = cultureStatus !== 'ALL' ? `?status=${encodeURIComponent(cultureStatus)}` : '';
      setCultures((await apiFetch<MicroCulture[]>(`/lab/micro/cultures${query}`)) ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load cultures');
    }
  }, [apiFetch, cultureStatus]);

  const loadSpecimens = useCallback(async () => {
    try {
      setSpecimens((await apiFetch<PathSpecimen[]>('/lab/pathology/specimens')) ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load pathology specimens');
    }
  }, [apiFetch]);

  const loadQcRuns = useCallback(async () => {
    try {
      const rows = (await apiFetch<QcRun[]>('/lab/qc-runs')) ?? [];
      setQcRuns(rows);
      setLjTestCode((current) => current || rows[0]?.testCode || '');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load QC runs');
    }
  }, [apiFetch]);

  const loadLeveyJennings = useCallback(async () => {
    if (!ljTestCode.trim()) {
      setLeveyJennings(null);
      return;
    }
    try {
      const params = new URLSearchParams({ testCode: ljTestCode.trim() });
      if (ljLevel.trim()) params.set('level', ljLevel.trim());
      setLeveyJennings((await apiFetch<LeveyJennings>(`/lab/qc-runs/levey-jennings?${params.toString()}`)) ?? null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load Levey-Jennings chart');
    }
  }, [apiFetch, ljTestCode, ljLevel]);

  const loadCalibrations = useCallback(async () => {
    try {
      setCalibrations((await apiFetch<CalibrationRecord[]>('/lab/calibrations')) ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load calibration records');
    }
  }, [apiFetch]);

  const loadCustody = useCallback(
    async (orderId: string) => {
      if (!orderId) {
        setCustodyRows([]);
        return;
      }
      try {
        setCustodyRows((await apiFetch<CustodyEntry[]>(`/lab/orders/${orderId}/custody`)) ?? []);
      } catch (e) {
        setError(e instanceof Error ? e.message : 'Failed to load chain of custody');
      }
    },
    [apiFetch],
  );

  useEffect(() => {
    void loadOrders();
  }, [loadOrders]);

  useEffect(() => {
    void apiFetch<TestCatalogItem[]>('/master-data/lab-tests?size=200&active=true')
      .then((rows) => setCatalog(rows ?? []))
      .catch((e: Error) => {
        setCatalog([]);
        setError(e.message || 'Failed to load lab test catalog');
      });
    void apiFetch<{ enabled: boolean; supportedMessages: string[] }>('/lab/analyzer/config')
      .then((cfg) => setHl7Config(cfg))
      .catch((e: Error) => {
        setHl7Config(null);
        setError(e.message || 'Failed to load analyzer configuration');
      });
    void apiFetch<CollectionCenterOption[]>('/lab/collection-centers')
      .then((rows) => setCollectionCenters(Array.isArray(rows) ? rows : []))
      .catch((e: Error) => {
        setCollectionCenters([]);
        setError(e.message || 'Failed to load collection centers');
      });
  }, [apiFetch]);

  useEffect(() => {
    if (tab === 'Reference ranges') void loadRanges();
  }, [tab, loadRanges]);

  useEffect(() => {
    if (tab === 'Microbiology') void loadCultures();
  }, [tab, loadCultures]);

  useEffect(() => {
    if (tab === 'Histopathology') void loadSpecimens();
  }, [tab, loadSpecimens]);

  useEffect(() => {
    if (tab === 'Quality control') void loadQcRuns();
  }, [tab, loadQcRuns]);

  useEffect(() => {
    if (tab === 'Quality control' && ljTestCode.trim()) void loadLeveyJennings();
  }, [tab, ljTestCode, ljLevel, loadLeveyJennings]);

  useEffect(() => {
    if (tab === 'Calibrations') void loadCalibrations();
  }, [tab, loadCalibrations]);

  useEffect(() => {
    if (tab === 'Chain of custody' && !custodyOrderId && orders.length > 0) {
      setCustodyOrderId(orders[0].id);
    }
  }, [tab, custodyOrderId, orders]);

  useEffect(() => {
    if (tab === 'Chain of custody' && custodyOrderId) void loadCustody(custodyOrderId);
  }, [tab, custodyOrderId, loadCustody]);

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
    if (collectionMode === 'HOME') {
      if (!homeAddress.trim()) {
        setModalError('Home collection address is required.');
        return;
      }
      if (!homeCollectionAt) {
        setModalError('Home collection date and time are required.');
        return;
      }
    }
    setSubmitting(true);
    try {
      await apiFetch('/lab/orders', {
        method: 'POST',
        body: JSON.stringify({
          patientId: selectedPatient.id,
          priority,
          tests: validTests.map((t) => ({ testCode: t.testCode.trim(), testName: t.testName.trim() })),
          collectionMode,
          collectionCenterId: collectionMode === 'CENTER' && collectionCenterId ? collectionCenterId : undefined,
          homeCollectionAddress: collectionMode === 'HOME' ? homeAddress.trim() : undefined,
          homeCollectionAt: collectionMode === 'HOME' ? new Date(homeCollectionAt).toISOString() : undefined,
        }),
      });
      setNotice({ tone: 'success', label: 'Lab order created' });
      setNewOpen(false);
      setSelectedPatient(null);
      setPatientQuery('');
      setPatientResults([]);
      setTests([{ testCode: '', testName: '' }]);
      setPriority('routine');
      setCollectionMode('CENTER');
      setCollectionCenterId('');
      setHomeAddress('');
      setHomeCollectionAt('');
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

  // ---- Microbiology actions ----
  async function createCulture() {
    setError(null);
    if (!cultureForm.labOrderId || !cultureForm.specimenType.trim()) {
      setError('Select a lab order and enter a specimen type.');
      return;
    }
    setWorking('culture');
    try {
      const saved = await apiFetch<MicroCulture>('/lab/micro/cultures', {
        method: 'POST',
        body: JSON.stringify({
          labOrderId: cultureForm.labOrderId,
          specimenType: cultureForm.specimenType.trim(),
          notes: cultureForm.notes.trim() || undefined,
        }),
      });
      setCultureForm({ labOrderId: '', specimenType: '', notes: '' });
      setNotice({ tone: 'success', label: 'Culture accessioned' });
      await loadCultures();
      if (saved?.id) setCultureDetail({ culture: saved, ast: [] });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to create culture');
    } finally {
      setWorking(null);
    }
  }

  async function openCulture(culture: MicroCulture) {
    setError(null);
    setOrganismForm({ organismCode: culture.organismCode ?? '', organismName: culture.organismName ?? '' });
    setAstForm({ panel: '', antibioticCode: '', antibioticName: '', susceptibility: 'S', mic: '' });
    try {
      setCultureDetail((await apiFetch<CultureDetail>(`/lab/micro/cultures/${culture.id}`)) ?? null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load culture');
    }
  }

  async function refreshCulture(id: string) {
    setCultureDetail((await apiFetch<CultureDetail>(`/lab/micro/cultures/${id}`)) ?? null);
  }

  async function identifyOrganism() {
    if (!cultureDetail) return;
    setError(null);
    if (!organismForm.organismCode.trim() || !organismForm.organismName.trim()) {
      setError('Organism code and name are required.');
      return;
    }
    setWorking('organism');
    try {
      await apiFetch(`/lab/micro/cultures/${cultureDetail.culture.id}/identify`, {
        method: 'POST',
        body: JSON.stringify({
          organismCode: organismForm.organismCode.trim(),
          organismName: organismForm.organismName.trim(),
        }),
      });
      await refreshCulture(cultureDetail.culture.id);
      await loadCultures();
      setNotice({ tone: 'success', label: 'Organism identified' });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to identify organism');
    } finally {
      setWorking(null);
    }
  }

  async function addAstResult() {
    if (!cultureDetail) return;
    setError(null);
    if (!astForm.panel.trim() || !astForm.antibioticCode.trim() || !astForm.antibioticName.trim()) {
      setError('Panel, antibiotic code and antibiotic name are required.');
      return;
    }
    const micValue = astForm.mic.trim() === '' ? undefined : Number(astForm.mic);
    if (micValue !== undefined && (!Number.isFinite(micValue) || micValue < 0)) {
      setError('MIC must be a non-negative number.');
      return;
    }
    setWorking('ast');
    try {
      await apiFetch(`/lab/micro/cultures/${cultureDetail.culture.id}/ast`, {
        method: 'POST',
        body: JSON.stringify({
          panel: astForm.panel.trim(),
          results: [
            {
              antibioticCode: astForm.antibioticCode.trim(),
              antibioticName: astForm.antibioticName.trim(),
              result: astForm.susceptibility,
              mic: micValue,
            },
          ],
        }),
      });
      setAstForm({ panel: astForm.panel, antibioticCode: '', antibioticName: '', susceptibility: 'S', mic: '' });
      await refreshCulture(cultureDetail.culture.id);
      setNotice({ tone: 'success', label: 'AST result recorded' });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record AST result');
    } finally {
      setWorking(null);
    }
  }

  async function finalizeCulture() {
    if (!cultureDetail) return;
    setError(null);
    setWorking('finalizeCulture');
    try {
      await apiFetch(`/lab/micro/cultures/${cultureDetail.culture.id}/finalize`, { method: 'POST' });
      await refreshCulture(cultureDetail.culture.id);
      await loadCultures();
      setNotice({ tone: 'success', label: 'Culture finalized' });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to finalize culture');
    } finally {
      setWorking(null);
    }
  }

  // ---- Histopathology / cytology actions ----
  async function accessionSpecimen() {
    setError(null);
    if (!specimenPatient) {
      setError('Select a patient first.');
      return;
    }
    setWorking('specimen');
    try {
      const saved = await apiFetch<PathSpecimen>('/lab/pathology/specimens', {
        method: 'POST',
        body: JSON.stringify({
          patientId: specimenPatient.id,
          specimenType: specimenForm.specimenType,
          site: specimenForm.site.trim() || undefined,
        }),
      });
      setSpecimenForm({ patientId: '', specimenType: 'HISTO', site: '' });
      setSpecimenPatient(null);
      setNotice({ tone: 'success', label: 'Specimen accessioned' });
      await loadSpecimens();
      if (saved?.id) {
        setSpecimenDetail({ specimen: saved, slides: [] });
        setGrossText('');
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to accession specimen');
    } finally {
      setWorking(null);
    }
  }

  async function openSpecimen(specimen: PathSpecimen) {
    setError(null);
    setGrossText(specimen.grossDescription ?? '');
    setSignOutForm({ diagnosisCode: specimen.diagnosisCode ?? '', diagnosisText: specimen.diagnosisText ?? '' });
    try {
      setSpecimenDetail((await apiFetch<SpecimenDetail>(`/lab/pathology/specimens/${specimen.id}`)) ?? null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load specimen');
    }
  }

  async function refreshSpecimen(id: string) {
    setSpecimenDetail((await apiFetch<SpecimenDetail>(`/lab/pathology/specimens/${id}`)) ?? null);
  }

  async function saveGross() {
    if (!specimenDetail) return;
    setError(null);
    if (!grossText.trim()) {
      setError('Gross description is required.');
      return;
    }
    setWorking('gross');
    try {
      await apiFetch(`/lab/pathology/specimens/${specimenDetail.specimen.id}/gross`, {
        method: 'POST',
        body: JSON.stringify({ description: grossText.trim() }),
      });
      await refreshSpecimen(specimenDetail.specimen.id);
      await loadSpecimens();
      setNotice({ tone: 'success', label: 'Gross description saved' });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save gross description');
    } finally {
      setWorking(null);
    }
  }

  async function addSlide() {
    if (!specimenDetail) return;
    setError(null);
    if (!slideStain.trim()) {
      setError('Stain is required.');
      return;
    }
    setWorking('slide');
    try {
      await apiFetch(`/lab/pathology/specimens/${specimenDetail.specimen.id}/slides`, {
        method: 'POST',
        body: JSON.stringify({ stain: slideStain.trim() }),
      });
      await refreshSpecimen(specimenDetail.specimen.id);
      setNotice({ tone: 'success', label: 'Slide added' });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to add slide');
    } finally {
      setWorking(null);
    }
  }

  async function markSlideReady(slideId: string) {
    if (!specimenDetail) return;
    setError(null);
    setWorking(`slide-${slideId}`);
    try {
      await apiFetch(`/lab/pathology/specimens/${specimenDetail.specimen.id}/slides/${slideId}/ready`, { method: 'POST' });
      await refreshSpecimen(specimenDetail.specimen.id);
      await loadSpecimens();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to mark slide ready');
    } finally {
      setWorking(null);
    }
  }

  async function signOutSpecimen() {
    if (!specimenDetail) return;
    setError(null);
    if (!signOutForm.diagnosisCode.trim() || !signOutForm.diagnosisText.trim()) {
      setError('Diagnosis code and text are required.');
      return;
    }
    setWorking('signOut');
    try {
      await apiFetch(`/lab/pathology/specimens/${specimenDetail.specimen.id}/sign-out`, {
        method: 'POST',
        body: JSON.stringify({
          diagnosisCode: signOutForm.diagnosisCode.trim(),
          diagnosisText: signOutForm.diagnosisText.trim(),
        }),
      });
      await refreshSpecimen(specimenDetail.specimen.id);
      await loadSpecimens();
      setNotice({ tone: 'success', label: 'Specimen signed out' });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to sign out specimen');
    } finally {
      setWorking(null);
    }
  }

  // ---- QC / Levey-Jennings actions ----
  async function createQcRun() {
    setError(null);
    const observed = Number(qcForm.observedValue);
    const mean = Number(qcForm.targetMean);
    const sd = Number(qcForm.targetSd);
    if (!qcForm.testCode.trim() || !Number.isFinite(observed) || !Number.isFinite(mean) || !Number.isFinite(sd)) {
      setError('Test code, observed value, target mean and target SD are required.');
      return;
    }
    if (sd <= 0) {
      setError('Target SD must be greater than zero.');
      return;
    }
    setWorking('qc');
    try {
      await apiFetch('/lab/qc-runs', {
        method: 'POST',
        body: JSON.stringify({
          testCode: qcForm.testCode.trim(),
          level: qcForm.level,
          observedValue: observed,
          targetMean: mean,
          targetSd: sd,
          instrument: qcForm.instrument.trim() || undefined,
          note: qcForm.note.trim() || undefined,
        }),
      });
      const code = qcForm.testCode.trim();
      setQcForm({ testCode: '', level: qcForm.level, observedValue: '', targetMean: '', targetSd: '', instrument: qcForm.instrument, note: '' });
      setLjTestCode(code);
      setNotice({ tone: 'success', label: 'QC run recorded' });
      await loadQcRuns();
      await loadLeveyJennings();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record QC run');
    } finally {
      setWorking(null);
    }
  }

  // ---- Calibration actions ----
  async function createCalibration() {
    setError(null);
    if (!calibrationForm.instrument.trim() || !calibrationForm.testCode.trim()) {
      setError('Instrument and test code are required.');
      return;
    }
    if (!calibrationForm.expectedValue.trim() || !calibrationForm.measuredValue.trim()) {
      setError('Expected and measured values are required to grade the calibration.');
      return;
    }
    const expected = Number(calibrationForm.expectedValue);
    const measured = Number(calibrationForm.measuredValue);
    const limit = Number(calibrationForm.acceptanceLimitPct || '2');
    if (!Number.isFinite(expected) || !Number.isFinite(measured) || !Number.isFinite(limit) || limit <= 0) {
      setError('Enter numeric expected/measured values and a positive acceptance limit.');
      return;
    }
    setWorking('calibration');
    try {
      await apiFetch('/lab/calibrations', {
        method: 'POST',
        body: JSON.stringify({
          instrument: calibrationForm.instrument.trim(),
          testCode: calibrationForm.testCode.trim(),
          calibrationType: calibrationForm.calibrationType,
          standardLot: calibrationForm.standardLot.trim() || undefined,
          expectedValue: expected,
          measuredValue: measured,
          unit: calibrationForm.unit.trim() || undefined,
          acceptanceLimitPct: limit,
          notes: calibrationForm.notes.trim() || undefined,
          nextDueAt: calibrationForm.nextDueAt ? new Date(calibrationForm.nextDueAt).toISOString() : undefined,
        }),
      });
      setCalibrationForm({
        instrument: calibrationForm.instrument,
        testCode: '',
        calibrationType: 'ROUTINE',
        standardLot: '',
        expectedValue: '',
        measuredValue: '',
        unit: '',
        acceptanceLimitPct: '2',
        notes: '',
        nextDueAt: '',
      });
      setNotice({ tone: 'success', label: 'Calibration recorded' });
      await loadCalibrations();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record calibration');
    } finally {
      setWorking(null);
    }
  }

  // ---- Chain of custody actions ----
  async function addCustodyEvent() {
    setError(null);
    if (!custodyOrderId) {
      setError('Select a lab order first.');
      return;
    }
    if (!custodyForm.event.trim()) {
      setError('Custody event is required.');
      return;
    }
    setWorking('custody');
    try {
      await apiFetch(`/lab/orders/${custodyOrderId}/custody`, {
        method: 'POST',
        body: JSON.stringify({ event: custodyForm.event.trim(), note: custodyForm.note.trim() || undefined }),
      });
      setCustodyForm({ event: '', note: '' });
      await loadCustody(custodyOrderId);
      setNotice({ tone: 'success', label: 'Custody event recorded' });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record custody event');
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
      {error ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <StatusIndicator tone="critical" label={error} />
          <Button size="sm" variant="outline" onClick={() => void loadOrders()}>
            {t('Retry')}
          </Button>
        </div>
      ) : null}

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
          {loadingOrders && orders.length > 0 ? <StatusIndicator tone="information" label="Loading lab orders..." /> : null}

          <ContentPanel>
            {loadingOrders && orders.length === 0 ? (
              <StatusIndicator tone="information" label="Loading lab orders..." />
            ) : (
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
                    <TableCell>
                      {status === 'all' && resultStatus === 'all' ? 'No lab orders yet.' : 'No lab orders match these filters.'}
                    </TableCell>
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
                        <Stack direction="row" gap={8} align="center" wrap>
                          <Button size="sm" variant="outline" onClick={() => void openDetail(o)}>
                            Manage
                          </Button>
                          <a href={`/patients/${encodeURIComponent(o.patientId)}`} style={{ fontSize: 12 }}>
                            Patient
                          </a>
                          <a href={`/billing?patientId=${encodeURIComponent(o.patientId)}`} style={{ fontSize: 12 }}>
                            Billing
                          </a>
                        </Stack>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
            )}
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Microbiology' ? (
        <Stack gap={12}>
          <Can anyOf="laboratory:write:lab">
            <ContentPanel>
              <h3 style={{ marginTop: 0 }}>Accession culture</h3>
              <Stack direction="row" gap={8} wrap align="flex-end">
                <div style={{ width: 260 }}>
                  <Select
                    label="Lab order"
                    value={cultureForm.labOrderId}
                    onChange={(e) => setCultureForm({ ...cultureForm, labOrderId: e.target.value })}
                  >
                    <option value="">Select lab order</option>
                    {orders.map((o) => (
                      <option key={o.id} value={o.id}>
                        {o.orderNumber}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 180 }}>
                  <Input
                    label="Specimen type"
                    placeholder="e.g. Blood, Urine, Sputum"
                    value={cultureForm.specimenType}
                    onChange={(e) => setCultureForm({ ...cultureForm, specimenType: e.target.value })}
                  />
                </div>
                <div style={{ flex: 1, minWidth: 180 }}>
                  <Input
                    label="Notes"
                    value={cultureForm.notes}
                    onChange={(e) => setCultureForm({ ...cultureForm, notes: e.target.value })}
                  />
                </div>
                <Button loading={working === 'culture'} onClick={() => void createCulture()}>
                  Create culture
                </Button>
              </Stack>
            </ContentPanel>
          </Can>

          <ContentPanel>
            <Stack direction="row" gap={8} align="flex-end" wrap>
              <div style={{ width: 200 }}>
                <Select label="Culture status" value={cultureStatus} onChange={(e) => setCultureStatus(e.target.value)}>
                  {['ALL', 'PENDING', 'ORGANISM_IDENTIFIED', 'FINAL'].map((value) => (
                    <option key={value} value={value}>
                      {value === 'ALL' ? 'All statuses' : statusLabel(value)}
                    </option>
                  ))}
                </Select>
              </div>
              <Button variant="outline" onClick={() => void loadCultures()}>
                {t('Refresh')}
              </Button>
            </Stack>
            <div style={{ height: 12 }} />
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Specimen</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>Organism</TableHead>
                  <TableHead>Order</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {cultures.length === 0 ? (
                  <TableRow>
                    <TableCell>No microbiology cultures.</TableCell>
                  </TableRow>
                ) : (
                  cultures.map((culture) => (
                    <TableRow key={culture.id}>
                      <TableCell>{culture.specimenType}</TableCell>
                      <TableCell>
                        <Badge variant={culture.status === 'FINAL' ? 'success' : culture.status === 'PENDING' ? 'warning' : 'information'}>
                          {statusLabel(culture.status)}
                        </Badge>
                      </TableCell>
                      <TableCell>{culture.organismName ?? '-'}</TableCell>
                      <TableCell>{shortId(culture.labOrderId)}</TableCell>
                      <TableCell>
                        <Button size="sm" variant="outline" onClick={() => void openCulture(culture)}>
                          Manage
                        </Button>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>

          {cultureDetail ? (
            <ContentPanel>
              <h3 style={{ marginTop: 0 }}>
                Culture {cultureDetail.culture.specimenType} - {statusLabel(cultureDetail.culture.status)}
              </h3>
              <Stack gap={12}>
                {cultureDetail.culture.organismName ? (
                  <StatusIndicator
                    tone="information"
                    label={`Organism: ${cultureDetail.culture.organismName} (${cultureDetail.culture.organismCode ?? '-'})`}
                  />
                ) : null}
                {cultureDetail.culture.status === 'PENDING' ? (
                  <Can anyOf="laboratory:write:lab">
                    <Stack direction="row" gap={8} wrap align="flex-end">
                      <div style={{ width: 160 }}>
                        <Input
                          label="Organism code"
                          value={organismForm.organismCode}
                          onChange={(e) => setOrganismForm({ ...organismForm, organismCode: e.target.value })}
                        />
                      </div>
                      <div style={{ flex: 1, minWidth: 200 }}>
                        <Input
                          label="Organism name"
                          value={organismForm.organismName}
                          onChange={(e) => setOrganismForm({ ...organismForm, organismName: e.target.value })}
                        />
                      </div>
                      <Button loading={working === 'organism'} onClick={() => void identifyOrganism()}>
                        Identify
                      </Button>
                    </Stack>
                  </Can>
                ) : null}
                {cultureDetail.culture.organismCode && cultureDetail.culture.status !== 'FINAL' ? (
                  <Can anyOf="laboratory:write:lab">
                    <Stack gap={8}>
                      <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)' }}>ADD AST RESULT</div>
                      <Stack direction="row" gap={8} wrap align="flex-end">
                        <div style={{ width: 140 }}>
                          <Input label="Panel" value={astForm.panel} onChange={(e) => setAstForm({ ...astForm, panel: e.target.value })} />
                        </div>
                        <div style={{ width: 130 }}>
                          <Input
                            label="Antibiotic code"
                            value={astForm.antibioticCode}
                            onChange={(e) => setAstForm({ ...astForm, antibioticCode: e.target.value })}
                          />
                        </div>
                        <div style={{ flex: 1, minWidth: 160 }}>
                          <Input
                            label="Antibiotic name"
                            value={astForm.antibioticName}
                            onChange={(e) => setAstForm({ ...astForm, antibioticName: e.target.value })}
                          />
                        </div>
                        <div style={{ width: 100 }}>
                          <Select
                            label="Result"
                            value={astForm.susceptibility}
                            onChange={(e) => setAstForm({ ...astForm, susceptibility: e.target.value })}
                          >
                            {['S', 'I', 'R'].map((value) => (
                              <option key={value} value={value}>
                                {value}
                              </option>
                            ))}
                          </Select>
                        </div>
                        <div style={{ width: 100 }}>
                          <Input label="MIC" value={astForm.mic} onChange={(e) => setAstForm({ ...astForm, mic: e.target.value })} />
                        </div>
                        <Button loading={working === 'ast'} onClick={() => void addAstResult()}>
                          Add AST
                        </Button>
                      </Stack>
                    </Stack>
                  </Can>
                ) : null}
                {cultureDetail.ast.length > 0 ? (
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead>Antibiotic</TableHead>
                        <TableHead>Panel</TableHead>
                        <TableHead>Result</TableHead>
                        <TableHead>MIC</TableHead>
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {cultureDetail.ast.map((row) => (
                        <TableRow key={row.id}>
                          <TableCell>
                            {row.antibioticName} ({row.antibioticCode})
                          </TableCell>
                          <TableCell>{row.panel}</TableCell>
                          <TableCell>
                            <Badge variant={row.susceptibility === 'S' ? 'success' : row.susceptibility === 'R' ? 'critical' : 'warning'}>
                              {row.susceptibility}
                            </Badge>
                          </TableCell>
                          <TableCell>{row.mic ?? '-'}</TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                ) : null}
                {cultureDetail.culture.status !== 'FINAL' ? (
                  <div>
                    <Can anyOf="laboratory:verify:lab">
                      <Button loading={working === 'finalizeCulture'} onClick={() => void finalizeCulture()}>
                        Finalize culture
                      </Button>
                    </Can>
                  </div>
                ) : null}
              </Stack>
            </ContentPanel>
          ) : null}
        </Stack>
      ) : null}

      {tab === 'Histopathology' ? (
        <Stack gap={12}>
          <Can anyOf="laboratory:write:lab">
            <ContentPanel>
              <h3 style={{ marginTop: 0 }}>Accession specimen</h3>
              <Stack gap={8}>
                <PatientPicker
                  apiFetch={apiFetch}
                  value={specimenPatient}
                  onSelect={(patient) => setSpecimenPatient(patient)}
                  onClear={() => setSpecimenPatient(null)}
                  label={t('Patient')}
                />
              <Stack direction="row" gap={8} wrap align="flex-end">
                <div style={{ width: 140 }}>
                  <Select
                    label="Specimen type"
                    value={specimenForm.specimenType}
                    onChange={(e) => setSpecimenForm({ ...specimenForm, specimenType: e.target.value })}
                  >
                    <option value="HISTO">Histopathology</option>
                    <option value="CYTO">Cytology</option>
                  </Select>
                </div>
                <div style={{ flex: 1, minWidth: 160 }}>
                  <Input
                    label="Site"
                    value={specimenForm.site}
                    onChange={(e) => setSpecimenForm({ ...specimenForm, site: e.target.value })}
                  />
                </div>
                <Button loading={working === 'specimen'} onClick={() => void accessionSpecimen()}>
                  Accession
                </Button>
              </Stack>
              </Stack>
            </ContentPanel>
          </Can>

          <ContentPanel>
            <Stack direction="row" gap={8} align="flex-end" wrap>
              <h3 style={{ margin: 0 }}>Pathology specimens</h3>
              <Button variant="outline" onClick={() => void loadSpecimens()}>
                {t('Refresh')}
              </Button>
            </Stack>
            <div style={{ height: 12 }} />
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Accession</TableHead>
                  <TableHead>Type</TableHead>
                  <TableHead>Site</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>Diagnosis</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {specimens.length === 0 ? (
                  <TableRow>
                    <TableCell>No pathology specimens.</TableCell>
                  </TableRow>
                ) : (
                  specimens.map((specimen) => (
                    <TableRow key={specimen.id}>
                      <TableCell>
                        <strong>{specimen.accessionNo}</strong>
                      </TableCell>
                      <TableCell>{specimen.specimenType}</TableCell>
                      <TableCell>{specimen.site ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={specimen.status === 'SIGNED_OUT' ? 'success' : 'information'}>
                          {statusLabel(specimen.status)}
                        </Badge>
                      </TableCell>
                      <TableCell>{specimen.diagnosisCode ? `${specimen.diagnosisCode} ${specimen.diagnosisText ?? ''}` : '-'}</TableCell>
                      <TableCell>
                        <Button size="sm" variant="outline" onClick={() => void openSpecimen(specimen)}>
                          Manage
                        </Button>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>

          {specimenDetail ? (
            <ContentPanel>
              <h3 style={{ marginTop: 0 }}>
                Specimen {specimenDetail.specimen.accessionNo} - {statusLabel(specimenDetail.specimen.status)}
              </h3>
              <Stack gap={12}>
                {specimenDetail.specimen.status === 'ACCESSIONED' ? (
                  <Can anyOf="laboratory:write:lab">
                    <Stack gap={8}>
                      <Textarea label="Gross description" rows={3} value={grossText} onChange={(e) => setGrossText(e.target.value)} />
                      <div>
                        <Button loading={working === 'gross'} onClick={() => void saveGross()}>
                          Save gross
                        </Button>
                      </div>
                    </Stack>
                  </Can>
                ) : specimenDetail.specimen.grossDescription ? (
                  <div style={{ fontSize: 13 }}>
                    <strong>Gross:</strong> {specimenDetail.specimen.grossDescription}
                  </div>
                ) : null}

                {specimenDetail.specimen.status !== 'SIGNED_OUT' ? (
                  <Can anyOf="laboratory:write:lab">
                    <Stack direction="row" gap={8} wrap align="flex-end">
                      <div style={{ width: 180 }}>
                        <Input label="Slide stain" value={slideStain} onChange={(e) => setSlideStain(e.target.value)} />
                      </div>
                      <Button variant="outline" loading={working === 'slide'} onClick={() => void addSlide()}>
                        Add slide
                      </Button>
                    </Stack>
                  </Can>
                ) : null}

                {specimenDetail.slides.length > 0 ? (
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead>Slide #</TableHead>
                        <TableHead>Stain</TableHead>
                        <TableHead>{t('Status')}</TableHead>
                        <TableHead>{t('Actions')}</TableHead>
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {specimenDetail.slides.map((slide) => (
                        <TableRow key={slide.id}>
                          <TableCell>{slide.slideNo}</TableCell>
                          <TableCell>{slide.stain}</TableCell>
                          <TableCell>
                            <Badge variant={slide.status === 'READY' ? 'success' : 'warning'}>{statusLabel(slide.status)}</Badge>
                          </TableCell>
                          <TableCell>
                            {slide.status !== 'READY' && specimenDetail.specimen.status !== 'SIGNED_OUT' ? (
                              <Can anyOf="laboratory:write:lab">
                                <Button
                                  size="sm"
                                  variant="outline"
                                  loading={working === `slide-${slide.id}`}
                                  onClick={() => void markSlideReady(slide.id)}
                                >
                                  Mark ready
                                </Button>
                              </Can>
                            ) : (
                              '-'
                            )}
                          </TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                ) : null}

                {specimenDetail.specimen.status === 'SLIDES_READY' ? (
                  <Can anyOf="laboratory:verify:lab">
                    <Stack gap={8}>
                      <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)' }}>SIGN OUT</div>
                      <Stack direction="row" gap={8} wrap align="flex-end">
                        <div style={{ width: 160 }}>
                          <Input
                            label="Diagnosis code"
                            value={signOutForm.diagnosisCode}
                            onChange={(e) => setSignOutForm({ ...signOutForm, diagnosisCode: e.target.value })}
                          />
                        </div>
                        <div style={{ flex: 1, minWidth: 240 }}>
                          <Input
                            label="Diagnosis text"
                            value={signOutForm.diagnosisText}
                            onChange={(e) => setSignOutForm({ ...signOutForm, diagnosisText: e.target.value })}
                          />
                        </div>
                        <Button loading={working === 'signOut'} onClick={() => void signOutSpecimen()}>
                          Sign out
                        </Button>
                      </Stack>
                    </Stack>
                  </Can>
                ) : null}

                {specimenDetail.specimen.status === 'SIGNED_OUT' ? (
                  <StatusIndicator
                    tone="success"
                    label={`Signed out: ${specimenDetail.specimen.diagnosisCode ?? ''} ${specimenDetail.specimen.diagnosisText ?? ''}`}
                  />
                ) : null}
              </Stack>
            </ContentPanel>
          ) : null}
        </Stack>
      ) : null}

      {tab === 'Quality control' ? (
        <Stack gap={12}>
          <Can anyOf="laboratory:write:lab">
            <ContentPanel>
              <h3 style={{ marginTop: 0 }}>Record QC run</h3>
              <Stack direction="row" gap={8} wrap align="flex-end">
                <div style={{ width: 130 }}>
                  <Input label="Test code" value={qcForm.testCode} onChange={(e) => setQcForm({ ...qcForm, testCode: e.target.value })} />
                </div>
                <div style={{ width: 110 }}>
                  <Select label="Level" value={qcForm.level} onChange={(e) => setQcForm({ ...qcForm, level: e.target.value })}>
                    {['LOW', 'NORMAL', 'HIGH'].map((value) => (
                      <option key={value} value={value}>
                        {value}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 120 }}>
                  <Input
                    label="Observed"
                    type="number"
                    value={qcForm.observedValue}
                    onChange={(e) => setQcForm({ ...qcForm, observedValue: e.target.value })}
                  />
                </div>
                <div style={{ width: 120 }}>
                  <Input
                    label="Target mean"
                    type="number"
                    value={qcForm.targetMean}
                    onChange={(e) => setQcForm({ ...qcForm, targetMean: e.target.value })}
                  />
                </div>
                <div style={{ width: 110 }}>
                  <Input
                    label="Target SD"
                    type="number"
                    value={qcForm.targetSd}
                    onChange={(e) => setQcForm({ ...qcForm, targetSd: e.target.value })}
                  />
                </div>
                <div style={{ width: 140 }}>
                  <Input label="Instrument" value={qcForm.instrument} onChange={(e) => setQcForm({ ...qcForm, instrument: e.target.value })} />
                </div>
                <div style={{ flex: 1, minWidth: 140 }}>
                  <Input label="Note" value={qcForm.note} onChange={(e) => setQcForm({ ...qcForm, note: e.target.value })} />
                </div>
                <Button loading={working === 'qc'} onClick={() => void createQcRun()}>
                  Save QC run
                </Button>
              </Stack>
            </ContentPanel>
          </Can>

          <ContentPanel>
            <h3 style={{ marginTop: 0 }}>Levey-Jennings chart</h3>
            <Stack direction="row" gap={8} wrap align="flex-end">
              <div style={{ width: 160 }}>
                <Input label="Chart test code" value={ljTestCode} onChange={(e) => setLjTestCode(e.target.value)} />
              </div>
              <div style={{ width: 130 }}>
                <Select label="Chart level" value={ljLevel} onChange={(e) => setLjLevel(e.target.value)}>
                  <option value="">All levels</option>
                  {['LOW', 'NORMAL', 'HIGH'].map((value) => (
                    <option key={value} value={value}>
                      {value}
                    </option>
                  ))}
                </Select>
              </div>
              <Button variant="outline" onClick={() => void loadLeveyJennings()}>
                Load chart
              </Button>
              <Button variant="ghost" onClick={() => void loadQcRuns()}>
                Refresh runs
              </Button>
            </Stack>
            {leveyJennings ? (
              <Stack gap={8} style={{ marginTop: 12 }}>
                <Stack direction="row" gap={8} wrap>
                  <Badge variant="success">Accepted {leveyJennings.acceptedCount}</Badge>
                  <Badge variant="warning">Warning {leveyJennings.warningCount}</Badge>
                  <Badge variant="critical">Rejected {leveyJennings.rejectedCount}</Badge>
                  {leveyJennings.targetMean != null && leveyJennings.targetSd != null ? (
                    <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                      Mean {leveyJennings.targetMean} · SD {leveyJennings.targetSd}
                    </span>
                  ) : null}
                </Stack>
                {leveyJennings.points.length === 0 ? (
                  <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No QC runs for this test yet.</span>
                ) : (
                  <svg viewBox="0 0 640 180" role="img" aria-label="Levey-Jennings chart" style={{ width: '100%', height: 200, background: 'var(--sq-surface-alt)', borderRadius: 8 }}>
                    {[-3, -2, -1, 0, 1, 2, 3].map((line) => {
                      const y = 90 - line * 18.75;
                      return (
                        <g key={line}>
                          <line
                            x1={30}
                            x2={620}
                            y1={y}
                            y2={y}
                            stroke={line === 0 ? 'var(--sq-fg-muted)' : Math.abs(line) >= 2 ? 'var(--sq-critical, #c0392b)' : 'var(--sq-border)'}
                            strokeDasharray={line === 0 ? undefined : '4 4'}
                            strokeWidth={line === 0 ? 1.5 : 1}
                          />
                          <text x={4} y={y + 4} fontSize={10} fill="var(--sq-fg-muted)">
                            {line > 0 ? `+${line}S` : `${line}S`}
                          </text>
                        </g>
                      );
                    })}
                    {leveyJennings.points.map((point, index) => {
                      const count = leveyJennings.points.length;
                      const x = count === 1 ? 325 : 40 + (index * 570) / (count - 1);
                      const clampedZ = Math.max(-4, Math.min(4, zNum(point.zValue)));
                      const y = 90 - clampedZ * 18.75;
                      const color = point.status === 'REJECTED' ? '#c0392b' : point.status === 'WARNING' ? '#d68910' : '#1e8449';
                      return (
                        <g key={point.id}>
                          {index > 0
                            ? (() => {
                                const prev = leveyJennings.points[index - 1];
                                const prevX = count === 1 ? 325 : 40 + ((index - 1) * 570) / (count - 1);
                                const prevY = 90 - Math.max(-4, Math.min(4, zNum(prev.zValue))) * 18.75;
                                return <line x1={prevX} y1={prevY} x2={x} y2={y} stroke="var(--sq-fg-muted)" strokeWidth={1} />;
                              })()
                            : null}
                          <circle cx={x} cy={y} r={4.5} fill={color}>
                            <title>{`${point.runAt ?? ''} · z=${fmtNum(point.zValue)} · ${point.status}`}</title>
                          </circle>
                        </g>
                      );
                    })}
                  </svg>
                )}
              </Stack>
            ) : (
              <div style={{ marginTop: 10, fontSize: 13, color: 'var(--sq-fg-muted)' }}>Enter a test code and load the chart.</div>
            )}
          </ContentPanel>

          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Test</TableHead>
                  <TableHead>Level</TableHead>
                  <TableHead>Instrument</TableHead>
                  <TableHead>Observed</TableHead>
                  <TableHead>Z</TableHead>
                  <TableHead>Rules</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>Run at</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {qcRuns.length === 0 ? (
                  <TableRow>
                    <TableCell>No QC runs recorded.</TableCell>
                  </TableRow>
                ) : (
                  qcRuns.map((run) => (
                    <TableRow key={run.id}>
                      <TableCell>
                        <strong>{run.testCode}</strong>
                      </TableCell>
                      <TableCell>{run.level}</TableCell>
                      <TableCell>{run.instrument ?? '-'}</TableCell>
                      <TableCell>{run.observedValue}</TableCell>
                      <TableCell>{fmtNum(run.zValue)}</TableCell>
                      <TableCell>{run.westgardRules || '-'}</TableCell>
                      <TableCell>
                        <Badge variant={run.status === 'ACCEPTED' ? 'success' : run.status === 'WARNING' ? 'warning' : 'critical'}>
                          {statusLabel(run.status)}
                        </Badge>
                      </TableCell>
                      <TableCell>{formatDateTime(run.runAt)}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Calibrations' ? (
        <Stack gap={12}>
          <Can anyOf="laboratory:manage:calibration">
            <ContentPanel>
              <h3 style={{ marginTop: 0 }}>Record calibration</h3>
              <Stack gap={10}>
                <Stack direction="row" gap={8} wrap align="flex-end">
                  <div style={{ width: 180 }}>
                    <Input
                      label="Instrument"
                      value={calibrationForm.instrument}
                      onChange={(e) => setCalibrationForm({ ...calibrationForm, instrument: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 130 }}>
                    <Input
                      label="Test code"
                      value={calibrationForm.testCode}
                      onChange={(e) => setCalibrationForm({ ...calibrationForm, testCode: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 160 }}>
                    <Select
                      label="Calibration type"
                      value={calibrationForm.calibrationType}
                      onChange={(e) => setCalibrationForm({ ...calibrationForm, calibrationType: e.target.value })}
                    >
                      {['ROUTINE', 'TWO_POINT', 'ONE_POINT', 'VERIFICATION'].map((value) => (
                        <option key={value} value={value}>
                          {value}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 150 }}>
                    <Input
                      label="Standard lot"
                      value={calibrationForm.standardLot}
                      onChange={(e) => setCalibrationForm({ ...calibrationForm, standardLot: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input
                      label="Expected value"
                      type="number"
                      value={calibrationForm.expectedValue}
                      onChange={(e) => setCalibrationForm({ ...calibrationForm, expectedValue: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input
                      label="Measured value"
                      type="number"
                      value={calibrationForm.measuredValue}
                      onChange={(e) => setCalibrationForm({ ...calibrationForm, measuredValue: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 100 }}>
                    <Input label="Unit" value={calibrationForm.unit} onChange={(e) => setCalibrationForm({ ...calibrationForm, unit: e.target.value })} />
                  </div>
                </Stack>
                <Stack direction="row" gap={8} wrap align="flex-end">
                  <div style={{ width: 140 }}>
                    <Input
                      label="Acceptance limit %"
                      type="number"
                      value={calibrationForm.acceptanceLimitPct}
                      onChange={(e) => setCalibrationForm({ ...calibrationForm, acceptanceLimitPct: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 220 }}>
                    <Input
                      label="Next due"
                      type="datetime-local"
                      value={calibrationForm.nextDueAt}
                      onChange={(e) => setCalibrationForm({ ...calibrationForm, nextDueAt: e.target.value })}
                    />
                  </div>
                  <div style={{ flex: 1, minWidth: 180 }}>
                    <Input label="Notes" value={calibrationForm.notes} onChange={(e) => setCalibrationForm({ ...calibrationForm, notes: e.target.value })} />
                  </div>
                  <Button loading={working === 'calibration'} onClick={() => void createCalibration()}>
                    Save calibration
                  </Button>
                </Stack>
              </Stack>
            </ContentPanel>
          </Can>

          <ContentPanel>
            <Stack direction="row" gap={8} align="flex-end" wrap>
              <h3 style={{ margin: 0 }}>Calibration records</h3>
              <Button variant="outline" onClick={() => void loadCalibrations()}>
                {t('Refresh')}
              </Button>
            </Stack>
            <div style={{ height: 12 }} />
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Instrument</TableHead>
                  <TableHead>Test</TableHead>
                  <TableHead>Type</TableHead>
                  <TableHead>Lot</TableHead>
                  <TableHead>Expected / Measured</TableHead>
                  <TableHead>Deviation</TableHead>
                  <TableHead>Result</TableHead>
                  <TableHead>Performed</TableHead>
                  <TableHead>Next due</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {calibrations.length === 0 ? (
                  <TableRow>
                    <TableCell>No calibration records.</TableCell>
                  </TableRow>
                ) : (
                  calibrations.map((record) => (
                    <TableRow key={record.id}>
                      <TableCell>{record.instrument}</TableCell>
                      <TableCell>
                        <strong>{record.testCode}</strong>
                      </TableCell>
                      <TableCell>{record.calibrationType}</TableCell>
                      <TableCell>{record.standardLot ?? '-'}</TableCell>
                      <TableCell>
                        {record.expectedValue ?? '-'} / {record.measuredValue ?? '-'} {record.unit ?? ''}
                      </TableCell>
                      <TableCell>{record.deviationPct != null ? `${fmtNum(record.deviationPct)}%` : '-'}</TableCell>
                      <TableCell>
                        <Badge variant={record.result === 'PASS' ? 'success' : 'critical'}>{record.result}</Badge>
                      </TableCell>
                      <TableCell>{formatDateTime(record.performedAt)}</TableCell>
                      <TableCell>{formatDateTime(record.nextDueAt)}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Chain of custody' ? (
        <Stack gap={12}>
          <ContentPanel>
            <Stack direction="row" gap={8} align="flex-end" wrap>
              <div style={{ width: 280 }}>
                <Select label="Lab order" value={custodyOrderId} onChange={(e) => setCustodyOrderId(e.target.value)}>
                  <option value="">Select lab order</option>
                  {orders.map((o) => (
                    <option key={o.id} value={o.id}>
                      {o.orderNumber} ({statusLabel(o.status)})
                    </option>
                  ))}
                </Select>
              </div>
              <Button variant="outline" onClick={() => void loadCustody(custodyOrderId)}>
                {t('Refresh')}
              </Button>
            </Stack>
            <div style={{ height: 12 }} />
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Event</TableHead>
                  <TableHead>Note</TableHead>
                  <TableHead>Actor</TableHead>
                  <TableHead>Occurred</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {custodyRows.length === 0 ? (
                  <TableRow>
                    <TableCell>No custody events for this order.</TableCell>
                  </TableRow>
                ) : (
                  custodyRows.map((entry, index) => (
                    <TableRow key={`${entry.event}-${entry.occurredAt}-${index}`}>
                      <TableCell>
                        <Badge variant="information">{entry.event}</Badge>
                      </TableCell>
                      <TableCell>{entry.note ?? '-'}</TableCell>
                      <TableCell>{entry.actorId ? shortId(entry.actorId) : '-'}</TableCell>
                      <TableCell>{formatDateTime(entry.occurredAt)}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
          <Can anyOf="laboratory:write:lab">
            <ContentPanel>
              <h3 style={{ marginTop: 0 }}>Add custody event</h3>
              <Stack direction="row" gap={8} wrap align="flex-end">
                <div style={{ width: 200 }}>
                  <Input
                    label="Event"
                    placeholder="e.g. HANDOFF, TRANSPORT, STORAGE"
                    value={custodyForm.event}
                    onChange={(e) => setCustodyForm({ ...custodyForm, event: e.target.value })}
                  />
                </div>
                <div style={{ flex: 1, minWidth: 200 }}>
                  <Input label="Note" value={custodyForm.note} onChange={(e) => setCustodyForm({ ...custodyForm, note: e.target.value })} />
                </div>
                <Button loading={working === 'custody'} onClick={() => void addCustodyEvent()}>
                  Add event
                </Button>
              </Stack>
            </ContentPanel>
          </Can>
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

      {tab === 'Collection' ? (
        <LabCollectionPanel apiFetch={apiFetch} onNotice={setNotice} onRefreshOrders={loadOrders} />
      ) : null}

      {tab === 'Referrals' ? (
        <LabReferralsPanel apiFetch={apiFetch} orders={orders} onNotice={setNotice} onRefreshOrders={loadOrders} />
      ) : null}

      {tab === 'Compliance' ? (
        <LabCompliancePanel apiFetch={apiFetch} orders={orders} onNotice={setNotice} />
      ) : null}

      {tab === 'Synoptic' ? <LabSynopticPanel apiFetch={apiFetch} onNotice={setNotice} /> : null}

      {tab === 'Critical results' ? <LabCriticalPanel apiFetch={apiFetch} onNotice={setNotice} /> : null}

      {tab === 'Analyzer' ? (
        <Stack gap={12}>
          <LabConnectorPanel apiFetch={apiFetch} orders={orders} onNotice={setNotice} onRefreshOrders={loadOrders} />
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
            <div style={{ width: 190 }}>
              <Select label="Collection mode" value={collectionMode} onChange={(e) => setCollectionMode(e.target.value)}>
                <option value="CENTER">Collection centre</option>
                <option value="HOME">Home collection</option>
              </Select>
            </div>
            <Button variant="outline" size="sm" onClick={() => setTests((prev) => [...prev, { testCode: '', testName: '' }])}>
              Add test
            </Button>
          </Stack>

          {collectionMode === 'CENTER' ? (
            <Select label="Collection centre (optional)" value={collectionCenterId} onChange={(e) => setCollectionCenterId(e.target.value)}>
              <option value="">Main laboratory</option>
              {collectionCenters.filter((center) => center.isActive).map((center) => (
                <option key={center.id} value={center.id}>
                  {center.name} ({center.code})
                </option>
              ))}
            </Select>
          ) : (
            <Stack direction="row" gap={8} wrap align="flex-end">
              <div style={{ flex: 1, minWidth: 220 }}>
                <Input label="Home collection address" value={homeAddress} onChange={(e) => setHomeAddress(e.target.value)} />
              </div>
              <div style={{ width: 220 }}>
                <Input label="Home visit date & time" type="datetime-local" value={homeCollectionAt} onChange={(e) => setHomeCollectionAt(e.target.value)} />
              </div>
            </Stack>
          )}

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
          {order ? (
            <Stack direction="row" gap={12} wrap>
              <a href={`/patients/${encodeURIComponent(order.patientId)}`} style={{ fontSize: 12 }}>
                Open patient chart
              </a>
              <a href={`/billing?patientId=${encodeURIComponent(order.patientId)}`} style={{ fontSize: 12 }}>
                Open billing charges / invoices
              </a>
            </Stack>
          ) : null}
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

              <LabOrderPrintActions apiFetch={apiFetch} order={detail.order} onNotice={setNotice} />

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
