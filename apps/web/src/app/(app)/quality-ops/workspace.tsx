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
  Textarea,
  t,
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
type TabKey = 'indicators' | 'values' | 'audits' | 'capa' | 'surveys' | 'safety';

interface Summary {
  activeIndicators: number;
  offTargetValues: number;
  openCapa: number;
  followUpSurveys: number;
  openSafetyEvents: number;
  sentinelEvents: number;
}

interface Indicator {
  id: string;
  indicatorCode: string;
  indicatorName: string;
  category: string;
  targetValue: number | null;
  unit: string | null;
  frequency: string;
  isActive: boolean;
  notes: string | null;
}

interface IndicatorValue {
  id: string;
  indicatorId: string;
  period: string;
  numerator: number | null;
  denominator: number | null;
  value: number | null;
  status: string;
  notes: string | null;
}

interface ClinicalAudit {
  id: string;
  auditType: string;
  auditDate: string;
  department: string | null;
  totalCases: number;
  compliantCases: number;
  compliancePct: number | null;
  findings: string | null;
  recommendations: string | null;
  status: string;
  notes: string | null;
}

interface Capa {
  id: string;
  sourceType: string;
  sourceReference: string | null;
  rootCause: string | null;
  correctiveAction: string | null;
  preventiveAction: string | null;
  owner: string | null;
  dueDate: string | null;
  status: string;
  closedAt: string | null;
  evidenceReference: string | null;
  notes: string | null;
}

interface MockSurvey {
  id: string;
  standard: string;
  surveyDate: string;
  score: number | null;
  maxScore: number | null;
  status: string;
  assessor: string | null;
  findings: string | null;
  notes: string | null;
}

interface SafetyEvent {
  id: string;
  patientId: string | null;
  eventType: string;
  severity: string;
  description: string;
  status: string;
  reportedAt: string;
  notes: string | null;
}

const TABS: { key: TabKey; label: string }[] = [
  { key: 'indicators', label: 'Indicators' },
  { key: 'values', label: 'Indicator values' },
  { key: 'audits', label: 'Clinical audits' },
  { key: 'capa', label: 'CAPA' },
  { key: 'surveys', label: 'Mock surveys' },
  { key: 'safety', label: 'Patient safety events' },
];

const WRITE_INDICATOR = 'qualityops:write:indicator';
const MANAGE_AUDIT = 'qualityops:manage:audit';

const CATEGORIES = ['CLINICAL', 'INFECTION', 'SAFETY', 'PATIENT_EXPERIENCE', 'OPERATIONAL'];
const FREQUENCIES = ['MONTHLY', 'QUARTERLY'];
const VALUE_STATUSES = ['ON_TARGET', 'OFF_TARGET', 'NO_DATA'];
const AUDIT_TYPES = ['MORTALITY', 'MORBIDITY', 'ANTIBIOTIC', 'TRANSFUSION', 'PRESCRIPTION', 'CASE_RECORD', 'OTHER'];
const CAPA_SOURCES = ['AUDIT', 'INCIDENT', 'INSPECTION', 'INDICATOR'];
const SURVEY_STANDARDS = ['NABH', 'JCI', 'NABL'];
const EVENT_TYPES = ['FALL', 'MEDICATION_ERROR', 'PRESSURE_ULCER', 'SUICIDE_ATTEMPT', 'WRONG_SITE', 'OTHER'];
const SEVERITIES = ['NEAR_MISS', 'MINOR', 'MODERATE', 'MAJOR', 'SENTINEL'];

const num = (value: string) => (value.trim() ? Number(value) : undefined);

function statusTone(status: string): BadgeVariant {
  switch (status) {
    case 'ON_TARGET':
    case 'COMPLETED':
    case 'VERIFIED':
    case 'CLOSED':
      return 'success';
    case 'OFF_TARGET':
    case 'DRAFT':
    case 'OPEN':
    case 'IN_PROGRESS':
    case 'PLANNED':
    case 'FOLLOW_UP':
    case 'REPORTED':
    case 'UNDER_REVIEW':
    case 'RCA_DONE':
      return 'warning';
    case 'NO_DATA':
      return 'neutral';
    default:
      return 'neutral';
  }
}

function severityTone(severity: string): BadgeVariant {
  switch (severity) {
    case 'SENTINEL':
    case 'MAJOR':
      return 'critical';
    case 'MODERATE':
      return 'warning';
    case 'NEAR_MISS':
      return 'success';
    default:
      return 'neutral';
  }
}

const emptyIndicator = {
  indicatorCode: '',
  indicatorName: '',
  category: 'CLINICAL',
  targetValue: '',
  unit: '',
  frequency: 'MONTHLY',
  notes: '',
};

const emptyValue = {
  indicatorId: '',
  period: '',
  numerator: '',
  denominator: '',
  value: '',
  status: '',
  notes: '',
};

const emptyAudit = {
  auditType: 'CASE_RECORD',
  auditDate: '',
  department: '',
  totalCases: '',
  compliantCases: '',
  compliancePct: '',
  findings: '',
  recommendations: '',
  notes: '',
};

const emptyCapa = {
  sourceType: 'AUDIT',
  sourceReference: '',
  rootCause: '',
  correctiveAction: '',
  preventiveAction: '',
  owner: '',
  dueDate: '',
  notes: '',
};

const emptySurvey = {
  standard: 'NABH',
  surveyDate: '',
  score: '',
  maxScore: '',
  assessor: '',
  findings: '',
  notes: '',
};

const emptySafety = {
  patientId: '',
  eventType: 'FALL',
  severity: 'NEAR_MISS',
  description: '',
  notes: '',
};

/**
 * NABH/JCI continuous quality & clinical audit workspace (IND-20 / QSR-01 / QSR-02 / CLN-25):
 * quality indicators, indicator values, clinical audits, CAPA, mock surveys and patient safety events.
 */
export function QualityOpsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<TabKey>('indicators');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [indicatorRows, setIndicatorRows] = useState<Indicator[]>([]);
  const [valueRows, setValueRows] = useState<IndicatorValue[]>([]);
  const [auditRows, setAuditRows] = useState<ClinicalAudit[]>([]);
  const [capaRows, setCapaRows] = useState<Capa[]>([]);
  const [surveyRows, setSurveyRows] = useState<MockSurvey[]>([]);
  const [safetyRows, setSafetyRows] = useState<SafetyEvent[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [indicatorForm, setIndicatorForm] = useState(emptyIndicator);
  const [valueForm, setValueForm] = useState(emptyValue);
  const [auditForm, setAuditForm] = useState(emptyAudit);
  const [capaForm, setCapaForm] = useState(emptyCapa);
  const [surveyForm, setSurveyForm] = useState(emptySurvey);
  const [safetyForm, setSafetyForm] = useState(emptySafety);

  const load = useCallback(async () => {
    try {
      const [summaryView, indicators, values, audits, capa, surveys, safety] = await Promise.all([
        apiFetch<Summary>('/quality-ops/summary').catch(() => null),
        apiFetch<Indicator[]>('/quality-ops/indicators').catch(() => [] as Indicator[]),
        apiFetch<IndicatorValue[]>('/quality-ops/values').catch(() => [] as IndicatorValue[]),
        apiFetch<ClinicalAudit[]>('/quality-ops/audits').catch(() => [] as ClinicalAudit[]),
        apiFetch<Capa[]>('/quality-ops/capa').catch(() => [] as Capa[]),
        apiFetch<MockSurvey[]>('/quality-ops/mock-surveys').catch(() => [] as MockSurvey[]),
        apiFetch<SafetyEvent[]>('/quality-ops/safety-events').catch(() => [] as SafetyEvent[]),
      ]);
      setSummary(summaryView ?? null);
      setIndicatorRows(indicators ?? []);
      setValueRows(values ?? []);
      setAuditRows(audits ?? []);
      setCapaRows(capa ?? []);
      setSurveyRows(surveys ?? []);
      setSafetyRows(safety ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load quality operations data');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  useRealtimeRefresh(['qualityops'], load);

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

  function indicatorLabel(id: string): string {
    const found = indicatorRows.find((entry) => entry.id === id);
    return found ? `${found.indicatorCode} — ${found.indicatorName}` : id.slice(0, 8);
  }

  function saveIndicator() {
    if (!indicatorForm.indicatorCode.trim()) return setError('Indicator code is required.');
    if (!indicatorForm.indicatorName.trim()) return setError('Indicator name is required.');
    void mutate(
      '/quality-ops/indicators',
      'POST',
      {
        indicatorCode: indicatorForm.indicatorCode.trim(),
        indicatorName: indicatorForm.indicatorName.trim(),
        category: indicatorForm.category,
        targetValue: num(indicatorForm.targetValue),
        unit: indicatorForm.unit.trim() || undefined,
        frequency: indicatorForm.frequency,
        notes: indicatorForm.notes.trim() || undefined,
      },
      'Quality indicator saved',
      () => setIndicatorForm(emptyIndicator),
    );
  }

  function saveValue() {
    if (!valueForm.indicatorId) return setError('Indicator is required.');
    if (!valueForm.period.trim()) return setError('Period is required.');
    void mutate(
      '/quality-ops/values',
      'POST',
      {
        indicatorId: valueForm.indicatorId,
        period: valueForm.period.trim(),
        numerator: num(valueForm.numerator),
        denominator: num(valueForm.denominator),
        value: num(valueForm.value),
        status: valueForm.status || undefined,
        notes: valueForm.notes.trim() || undefined,
      },
      'Indicator value recorded',
      () => setValueForm(emptyValue),
    );
  }

  function saveAudit() {
    void mutate(
      '/quality-ops/audits',
      'POST',
      {
        auditType: auditForm.auditType,
        auditDate: auditForm.auditDate || undefined,
        department: auditForm.department.trim() || undefined,
        totalCases: num(auditForm.totalCases),
        compliantCases: num(auditForm.compliantCases),
        compliancePct: num(auditForm.compliancePct),
        findings: auditForm.findings.trim() || undefined,
        recommendations: auditForm.recommendations.trim() || undefined,
        notes: auditForm.notes.trim() || undefined,
      },
      'Clinical audit saved',
      () => setAuditForm(emptyAudit),
    );
  }

  function saveCapa() {
    void mutate(
      '/quality-ops/capa',
      'POST',
      {
        sourceType: capaForm.sourceType,
        sourceReference: capaForm.sourceReference.trim() || undefined,
        rootCause: capaForm.rootCause.trim() || undefined,
        correctiveAction: capaForm.correctiveAction.trim() || undefined,
        preventiveAction: capaForm.preventiveAction.trim() || undefined,
        owner: capaForm.owner.trim() || undefined,
        dueDate: capaForm.dueDate || undefined,
        notes: capaForm.notes.trim() || undefined,
      },
      'CAPA action saved',
      () => setCapaForm(emptyCapa),
    );
  }

  function saveSurvey() {
    void mutate(
      '/quality-ops/mock-surveys',
      'POST',
      {
        standard: surveyForm.standard,
        surveyDate: surveyForm.surveyDate || undefined,
        score: num(surveyForm.score),
        maxScore: num(surveyForm.maxScore),
        assessor: surveyForm.assessor.trim() || undefined,
        findings: surveyForm.findings.trim() || undefined,
        notes: surveyForm.notes.trim() || undefined,
      },
      'Mock survey saved',
      () => setSurveyForm(emptySurvey),
    );
  }

  function saveSafety() {
    if (!safetyForm.description.trim()) return setError('Description is required.');
    void mutate(
      '/quality-ops/safety-events',
      'POST',
      {
        patientId: safetyForm.patientId.trim() || undefined,
        eventType: safetyForm.eventType,
        severity: safetyForm.severity,
        description: safetyForm.description.trim(),
        notes: safetyForm.notes.trim() || undefined,
      },
      'Patient safety event reported',
      () => setSafetyForm(emptySafety),
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Continuous Quality & Clinical Audit')}
        description={t('NABH/JCI quality indicators, clinical audits, CAPA, mock surveys and patient safety events.')}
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
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Active indicators')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.activeIndicators ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Off-target values')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.offTargetValues ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Open CAPA')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.openCapa ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Mock surveys follow-up')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.followUpSurveys ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Open safety events')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.openSafetyEvents ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Sentinel events')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.sentinelEvents ?? 0}</div>
          </ContentPanel>
        </div>

        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
          {TABS.map((entry) => (
            <Button
              key={entry.key}
              size="sm"
              variant={tab === entry.key ? 'primary' : 'outline'}
              onClick={() => setTab(entry.key)}
            >
              {t(entry.label)}
            </Button>
          ))}
        </div>

        {tab === 'indicators' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Add quality indicator')}</h2>
              <Can anyOf={WRITE_INDICATOR}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Indicator code')} value={indicatorForm.indicatorCode} onChange={(e) => setIndicatorForm({ ...indicatorForm, indicatorCode: e.target.value })} />
                  <Input label={t('Indicator name')} value={indicatorForm.indicatorName} onChange={(e) => setIndicatorForm({ ...indicatorForm, indicatorName: e.target.value })} />
                  <Select label={t('Category')} value={indicatorForm.category} onChange={(e) => setIndicatorForm({ ...indicatorForm, category: e.target.value })}>
                    {CATEGORIES.map((v) => <option key={v} value={v}>{v}</option>)}
                  </Select>
                  <Input label={t('Target value')} type="number" step="0.01" value={indicatorForm.targetValue} onChange={(e) => setIndicatorForm({ ...indicatorForm, targetValue: e.target.value })} />
                  <Input label={t('Unit')} value={indicatorForm.unit} onChange={(e) => setIndicatorForm({ ...indicatorForm, unit: e.target.value })} />
                  <Select label={t('Frequency')} value={indicatorForm.frequency} onChange={(e) => setIndicatorForm({ ...indicatorForm, frequency: e.target.value })}>
                    {FREQUENCIES.map((v) => <option key={v} value={v}>{v}</option>)}
                  </Select>
                  <Input label={t('Notes')} value={indicatorForm.notes} onChange={(e) => setIndicatorForm({ ...indicatorForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveIndicator}>{t('Save indicator')}</Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Quality indicators')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Code')}</TableHead>
                    <TableHead>{t('Indicator')}</TableHead>
                    <TableHead>{t('Category')}</TableHead>
                    <TableHead>{t('Target')}</TableHead>
                    <TableHead>{t('Frequency')}</TableHead>
                    <TableHead>{t('Active')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {indicatorRows.length === 0 ? (
                    <TableRow><TableCell colSpan={7}>{t('No quality indicators.')}</TableCell></TableRow>
                  ) : null}
                  {indicatorRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.indicatorCode}</TableCell>
                      <TableCell>{row.indicatorName}</TableCell>
                      <TableCell>{row.category}</TableCell>
                      <TableCell>{row.targetValue ?? '-'}{row.unit ? ` ${row.unit}` : ''}</TableCell>
                      <TableCell>{row.frequency}</TableCell>
                      <TableCell><Badge variant={row.isActive ? 'success' : 'neutral'}>{row.isActive ? t('Active') : t('Inactive')}</Badge></TableCell>
                      <TableCell>
                        <Can anyOf={WRITE_INDICATOR}>
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={busy}
                            onClick={() =>
                              void mutate(
                                `/quality-ops/indicators/${row.id}/status`,
                                'PATCH',
                                { isActive: !row.isActive },
                                row.isActive ? 'Indicator deactivated' : 'Indicator activated',
                              )
                            }
                          >
                            {row.isActive ? t('Deactivate') : t('Activate')}
                          </Button>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'values' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record indicator value')}</h2>
              <Can anyOf={WRITE_INDICATOR}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Select label={t('Indicator')} value={valueForm.indicatorId} onChange={(e) => setValueForm({ ...valueForm, indicatorId: e.target.value })}>
                    <option value="">{t('Select indicator')}</option>
                    {indicatorRows.map((entry) => (
                      <option key={entry.id} value={entry.id}>{entry.indicatorCode} — {entry.indicatorName}</option>
                    ))}
                  </Select>
                  <Input label={t('Period')} value={valueForm.period} onChange={(e) => setValueForm({ ...valueForm, period: e.target.value })} />
                  <Input label={t('Numerator')} type="number" value={valueForm.numerator} onChange={(e) => setValueForm({ ...valueForm, numerator: e.target.value })} />
                  <Input label={t('Denominator')} type="number" value={valueForm.denominator} onChange={(e) => setValueForm({ ...valueForm, denominator: e.target.value })} />
                  <Input label={t('Value')} type="number" step="0.01" value={valueForm.value} onChange={(e) => setValueForm({ ...valueForm, value: e.target.value })} />
                  <Select label={t('Status')} value={valueForm.status} onChange={(e) => setValueForm({ ...valueForm, status: e.target.value })}>
                    <option value="">{t('Auto')}</option>
                    {VALUE_STATUSES.map((v) => <option key={v} value={v}>{v}</option>)}
                  </Select>
                  <Input label={t('Notes')} value={valueForm.notes} onChange={(e) => setValueForm({ ...valueForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveValue}>{t('Save value')}</Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Indicator values')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Indicator')}</TableHead>
                    <TableHead>{t('Period')}</TableHead>
                    <TableHead>{t('Numerator / denominator')}</TableHead>
                    <TableHead>{t('Value')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {valueRows.length === 0 ? (
                    <TableRow><TableCell colSpan={6}>{t('No indicator values recorded.')}</TableCell></TableRow>
                  ) : null}
                  {valueRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{indicatorLabel(row.indicatorId)}</TableCell>
                      <TableCell>{row.period}</TableCell>
                      <TableCell>{row.numerator ?? '-'} / {row.denominator ?? '-'}</TableCell>
                      <TableCell>{row.value ?? '-'}</TableCell>
                      <TableCell><Badge variant={statusTone(row.status)}>{row.status}</Badge></TableCell>
                      <TableCell>
                        <Can anyOf={WRITE_INDICATOR}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {VALUE_STATUSES.filter((s) => s !== row.status).map((status) => (
                              <Button
                                key={status}
                                size="sm"
                                variant="outline"
                                disabled={busy}
                                onClick={() => void mutate(`/quality-ops/values/${row.id}/status`, 'PATCH', { status }, `Indicator value marked ${status}`)}
                              >
                                {status}
                              </Button>
                            ))}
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

        {tab === 'audits' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record clinical audit')}</h2>
              <Can anyOf={MANAGE_AUDIT}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Select label={t('Audit type')} value={auditForm.auditType} onChange={(e) => setAuditForm({ ...auditForm, auditType: e.target.value })}>
                    {AUDIT_TYPES.map((v) => <option key={v} value={v}>{v}</option>)}
                  </Select>
                  <Input label={t('Audit date')} type="date" value={auditForm.auditDate} onChange={(e) => setAuditForm({ ...auditForm, auditDate: e.target.value })} />
                  <Input label={t('Department')} value={auditForm.department} onChange={(e) => setAuditForm({ ...auditForm, department: e.target.value })} />
                  <Input label={t('Total cases')} type="number" value={auditForm.totalCases} onChange={(e) => setAuditForm({ ...auditForm, totalCases: e.target.value })} />
                  <Input label={t('Compliant cases')} type="number" value={auditForm.compliantCases} onChange={(e) => setAuditForm({ ...auditForm, compliantCases: e.target.value })} />
                  <Input label={t('Compliance %')} type="number" step="0.01" value={auditForm.compliancePct} onChange={(e) => setAuditForm({ ...auditForm, compliancePct: e.target.value })} />
                  <Input label={t('Findings')} value={auditForm.findings} onChange={(e) => setAuditForm({ ...auditForm, findings: e.target.value })} />
                  <Input label={t('Recommendations')} value={auditForm.recommendations} onChange={(e) => setAuditForm({ ...auditForm, recommendations: e.target.value })} />
                  <Input label={t('Notes')} value={auditForm.notes} onChange={(e) => setAuditForm({ ...auditForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveAudit}>{t('Save audit')}</Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Clinical audits')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Type')}</TableHead>
                    <TableHead>{t('Date')}</TableHead>
                    <TableHead>{t('Department')}</TableHead>
                    <TableHead>{t('Cases')}</TableHead>
                    <TableHead>{t('Compliance %')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {auditRows.length === 0 ? (
                    <TableRow><TableCell colSpan={7}>{t('No clinical audits.')}</TableCell></TableRow>
                  ) : null}
                  {auditRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.auditType}</TableCell>
                      <TableCell>{row.auditDate}</TableCell>
                      <TableCell>{row.department ?? '-'}</TableCell>
                      <TableCell>{row.compliantCases} / {row.totalCases}</TableCell>
                      <TableCell>{row.compliancePct ?? '-'}</TableCell>
                      <TableCell><Badge variant={statusTone(row.status)}>{row.status}</Badge></TableCell>
                      <TableCell>
                        <Can anyOf={MANAGE_AUDIT}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status === 'DRAFT' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/quality-ops/audits/${row.id}/status`, 'PATCH', { status: 'COMPLETED' }, 'Clinical audit completed')}>
                                {t('Complete')}
                              </Button>
                            ) : null}
                            {row.status !== 'CLOSED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/quality-ops/audits/${row.id}/status`, 'PATCH', { status: 'CLOSED' }, 'Clinical audit closed')}>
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

        {tab === 'capa' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Add CAPA action')}</h2>
              <Can anyOf={MANAGE_AUDIT}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Select label={t('Source type')} value={capaForm.sourceType} onChange={(e) => setCapaForm({ ...capaForm, sourceType: e.target.value })}>
                    {CAPA_SOURCES.map((v) => <option key={v} value={v}>{v}</option>)}
                  </Select>
                  <Input label={t('Source reference')} value={capaForm.sourceReference} onChange={(e) => setCapaForm({ ...capaForm, sourceReference: e.target.value })} />
                  <Input label={t('Root cause')} value={capaForm.rootCause} onChange={(e) => setCapaForm({ ...capaForm, rootCause: e.target.value })} />
                  <Input label={t('Corrective action')} value={capaForm.correctiveAction} onChange={(e) => setCapaForm({ ...capaForm, correctiveAction: e.target.value })} />
                  <Input label={t('Preventive action')} value={capaForm.preventiveAction} onChange={(e) => setCapaForm({ ...capaForm, preventiveAction: e.target.value })} />
                  <Input label={t('Owner')} value={capaForm.owner} onChange={(e) => setCapaForm({ ...capaForm, owner: e.target.value })} />
                  <Input label={t('Due date')} type="date" value={capaForm.dueDate} onChange={(e) => setCapaForm({ ...capaForm, dueDate: e.target.value })} />
                  <Input label={t('Notes')} value={capaForm.notes} onChange={(e) => setCapaForm({ ...capaForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveCapa}>{t('Save CAPA')}</Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('CAPA actions')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Source')}</TableHead>
                    <TableHead>{t('Root cause')}</TableHead>
                    <TableHead>{t('Actions')}</TableHead>
                    <TableHead>{t('Owner / due')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {capaRows.length === 0 ? (
                    <TableRow><TableCell colSpan={6}>{t('No CAPA actions.')}</TableCell></TableRow>
                  ) : null}
                  {capaRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.sourceType}{row.sourceReference ? ` — ${row.sourceReference}` : ''}</TableCell>
                      <TableCell>{row.rootCause ?? '-'}</TableCell>
                      <TableCell>{[row.correctiveAction, row.preventiveAction].filter(Boolean).join(' / ') || '-'}</TableCell>
                      <TableCell>{row.owner ?? '-'} / {row.dueDate ?? '-'}</TableCell>
                      <TableCell><Badge variant={statusTone(row.status)}>{row.status}</Badge></TableCell>
                      <TableCell>
                        <Can anyOf={MANAGE_AUDIT}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status === 'OPEN' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/quality-ops/capa/${row.id}/status`, 'PATCH', { status: 'IN_PROGRESS' }, 'CAPA moved to in progress')}>
                                {t('Start')}
                              </Button>
                            ) : null}
                            {row.status !== 'VERIFIED' && row.status !== 'CLOSED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/quality-ops/capa/${row.id}/status`, 'PATCH', { status: 'VERIFIED' }, 'CAPA verified')}>
                                {t('Verify')}
                              </Button>
                            ) : null}
                            {row.status !== 'CLOSED' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/quality-ops/capa/${row.id}/status`, 'PATCH', { status: 'CLOSED' }, 'CAPA closed')}>
                                {t('Close CAPA')}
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

        {tab === 'surveys' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Plan mock survey')}</h2>
              <Can anyOf={MANAGE_AUDIT}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Select label={t('Standard')} value={surveyForm.standard} onChange={(e) => setSurveyForm({ ...surveyForm, standard: e.target.value })}>
                    {SURVEY_STANDARDS.map((v) => <option key={v} value={v}>{v}</option>)}
                  </Select>
                  <Input label={t('Survey date')} type="date" value={surveyForm.surveyDate} onChange={(e) => setSurveyForm({ ...surveyForm, surveyDate: e.target.value })} />
                  <Input label={t('Score')} type="number" step="0.1" value={surveyForm.score} onChange={(e) => setSurveyForm({ ...surveyForm, score: e.target.value })} />
                  <Input label={t('Max score')} type="number" step="0.1" value={surveyForm.maxScore} onChange={(e) => setSurveyForm({ ...surveyForm, maxScore: e.target.value })} />
                  <Input label={t('Assessor')} value={surveyForm.assessor} onChange={(e) => setSurveyForm({ ...surveyForm, assessor: e.target.value })} />
                  <Input label={t('Findings')} value={surveyForm.findings} onChange={(e) => setSurveyForm({ ...surveyForm, findings: e.target.value })} />
                  <Input label={t('Notes')} value={surveyForm.notes} onChange={(e) => setSurveyForm({ ...surveyForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveSurvey}>{t('Save mock survey')}</Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Mock surveys')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Standard')}</TableHead>
                    <TableHead>{t('Survey date')}</TableHead>
                    <TableHead>{t('Score')}</TableHead>
                    <TableHead>{t('Assessor')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {surveyRows.length === 0 ? (
                    <TableRow><TableCell colSpan={6}>{t('No mock surveys.')}</TableCell></TableRow>
                  ) : null}
                  {surveyRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.standard}</TableCell>
                      <TableCell>{row.surveyDate}</TableCell>
                      <TableCell>{row.score ?? '-'} / {row.maxScore ?? '-'}</TableCell>
                      <TableCell>{row.assessor ?? '-'}</TableCell>
                      <TableCell><Badge variant={statusTone(row.status)}>{row.status}</Badge></TableCell>
                      <TableCell>
                        <Can anyOf={MANAGE_AUDIT}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status === 'PLANNED' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/quality-ops/mock-surveys/${row.id}/status`, 'PATCH', { status: 'COMPLETED' }, 'Mock survey completed')}>
                                {t('Complete survey')}
                              </Button>
                            ) : null}
                            {row.status !== 'FOLLOW_UP' && row.status !== 'CLOSED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/quality-ops/mock-surveys/${row.id}/status`, 'PATCH', { status: 'FOLLOW_UP' }, 'Mock survey follow-up')}>
                                {t('Follow up')}
                              </Button>
                            ) : null}
                            {row.status !== 'CLOSED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/quality-ops/mock-surveys/${row.id}/status`, 'PATCH', { status: 'CLOSED' }, 'Mock survey closed')}>
                                {t('Close survey')}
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

        {tab === 'safety' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Report patient safety event')}</h2>
              <Can anyOf={WRITE_INDICATOR}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={safetyForm.patientId} onChange={(e) => setSafetyForm({ ...safetyForm, patientId: e.target.value })} />
                  <Select label={t('Event type')} value={safetyForm.eventType} onChange={(e) => setSafetyForm({ ...safetyForm, eventType: e.target.value })}>
                    {EVENT_TYPES.map((v) => <option key={v} value={v}>{v}</option>)}
                  </Select>
                  <Select label={t('Severity')} value={safetyForm.severity} onChange={(e) => setSafetyForm({ ...safetyForm, severity: e.target.value })}>
                    {SEVERITIES.map((v) => <option key={v} value={v}>{v}</option>)}
                  </Select>
                  <div style={{ minWidth: 240 }}>
                    <Textarea label={t('Description')} value={safetyForm.description} onChange={(e) => setSafetyForm({ ...safetyForm, description: e.target.value })} />
                  </div>
                  <Input label={t('Notes')} value={safetyForm.notes} onChange={(e) => setSafetyForm({ ...safetyForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveSafety}>{t('Report event')}</Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Patient safety events')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Type')}</TableHead>
                    <TableHead>{t('Severity')}</TableHead>
                    <TableHead>{t('Description')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {safetyRows.length === 0 ? (
                    <TableRow><TableCell colSpan={6}>{t('No patient safety events.')}</TableCell></TableRow>
                  ) : null}
                  {safetyRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                      <TableCell>{row.eventType}</TableCell>
                      <TableCell><Badge variant={severityTone(row.severity)}>{row.severity}</Badge></TableCell>
                      <TableCell>{row.description}</TableCell>
                      <TableCell><Badge variant={statusTone(row.status)}>{row.status}</Badge></TableCell>
                      <TableCell>
                        <Can anyOf={MANAGE_AUDIT}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status === 'REPORTED' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/quality-ops/safety-events/${row.id}/status`, 'PATCH', { status: 'UNDER_REVIEW' }, 'Safety event under review')}>
                                {t('Under review')}
                              </Button>
                            ) : null}
                            {row.status !== 'RCA_DONE' && row.status !== 'CLOSED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/quality-ops/safety-events/${row.id}/status`, 'PATCH', { status: 'RCA_DONE' }, 'Safety event RCA done')}>
                                {t('RCA done')}
                              </Button>
                            ) : null}
                            {row.status !== 'CLOSED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/quality-ops/safety-events/${row.id}/status`, 'PATCH', { status: 'CLOSED' }, 'Safety event closed')}>
                                {t('Close event')}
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
