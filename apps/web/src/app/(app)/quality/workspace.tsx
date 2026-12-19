'use client';

import { useCallback, useEffect, useState } from 'react';
import { DpdpPanel } from './dpdp-panel';
import { AbdmPanel } from './abdm-panel';
import { ConsentPanel } from './consent-panel';
import { DpdpOperationsPanel } from './dpdp-operations-panel';
import { NabhPanel } from './nabh-panel';
import { StatutoryExtraPanel } from './statutory-extra-panel';
import { QmsDepthPanel } from './qms-depth-panel';
import { StatutoryWorkflowPanel } from './statutory-workflow-panel';
import { Can } from '@/components/can';
import { PatientPicker, type PatientOption } from '@/components/patient-picker';
import { Button, ContentPanel, Input, PageHeader, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow,
  t,
} from '@squamed/ui';

type Row = Record<string, unknown>;
type Tab =
  | 'indicators'
  | 'incidents'
  | 'capa'
  | 'audits'
  | 'meetings'
  | 'risks'
  | 'mlc'
  | 'births'
  | 'deaths'
  | 'bmw'
  | 'idsp'
  | 'schedule-h'
  | 'consent'
  | 'dpdp-ops'
  | 'nabh'
  | 'pcpndt'
  | 'radiation'
  | 'clinical-establishment'
  | 'ndps'
  | 'fire-safety'
  | 'organ-donation'
  | 'trends'
  | 'regulatory-packs'
  | 'statutory-workflow';

const QMS_TABS: Tab[] = ['indicators', 'incidents', 'capa', 'audits', 'meetings', 'risks', 'trends', 'regulatory-packs', 'nabh'];
const STATUTORY_TABS: Tab[] = ['mlc', 'births', 'deaths', 'bmw', 'idsp', 'schedule-h', 'pcpndt', 'radiation', 'clinical-establishment', 'ndps', 'fire-safety', 'organ-donation'];
const EXTRA_TABS: Tab[] = ['pcpndt', 'radiation', 'clinical-establishment', 'ndps', 'fire-safety', 'organ-donation'];
const NEW_PANEL_TABS: Tab[] = ['consent', 'dpdp-ops', 'nabh', 'trends', 'regulatory-packs', 'statutory-workflow', ...EXTRA_TABS];

const TAB_LABELS: Record<Tab, string> = {
  indicators: 'Quality indicators (NABH)',
  incidents: 'Incident reporting',
  capa: 'CAPA workflow',
  audits: 'Internal audits',
  meetings: 'Committee meetings',
  risks: 'Risk register',
  mlc: 'MLC register',
  births: 'Birth register',
  deaths: 'Death register',
  bmw: 'Bio-medical waste',
  idsp: 'IDSP notifications',
  'schedule-h': 'Schedule H register',
  consent: 'E-consent lifecycle',
  'dpdp-ops': 'DPDP Act operations',
  nabh: 'NABH / NABH Digital readiness',
  pcpndt: 'PCPNDT register',
  radiation: 'AERB / radiation register',
  'clinical-establishment': 'Clinical Establishments Act',
  ndps: 'NDPS register',
  'fire-safety': 'Fire safety register',
  'organ-donation': 'Organ donation register',
  trends: 'Incident trends & CAPA depth',
  'regulatory-packs': 'Regulatory submission packs',
  'statutory-workflow': 'Licences, inspection pack, BMW & transplant workflow',
};

const STATUTORY_CONFIG: Record<
  string,
  {
    path: string;
    columns: Array<[string, string]>;
    fields: Array<[string, string]>;
    printPath?: (id: string) => string;
    municipalPath?: (id: string) => string;
  }
> = {
  mlc: {
    path: '/statutory/mlc',
    columns: [
      ['caseNumber', 'Case'],
      ['policeStation', 'Police station'],
      ['injuryType', 'Injury'],
      ['policeIntimationStatus', 'Police intimation'],
      ['status', 'Status'],
    ],
    fields: [
      ['patientId', 'Patient'],
      ['policeStation', 'Police station'],
      ['firNumber', 'FIR number'],
      ['broughtBy', 'Brought by'],
      ['injuryType', 'Injury type'],
      ['department', 'Department'],
    ],
    printPath: (id) => `/statutory/mlc/${id}/intimation`,
  },
  births: {
    path: '/statutory/births',
    columns: [
      ['registrationNumber', 'Registration'],
      ['babySex', 'Sex'],
      ['weightGrams', 'Weight (g)'],
      ['deliveryType', 'Delivery'],
      ['municipalStatus', 'Municipal reporting'],
    ],
    fields: [
      ['motherPatientId', 'Mother'],
      ['babySex', 'Baby sex (male/female)'],
      ['babyName', 'Baby name'],
      ['motherName', 'Mother name'],
      ['fatherName', 'Father name'],
      ['placeOfBirth', 'Place of birth'],
      ['weightGrams', 'Weight (g)'],
      ['deliveryType', 'Delivery type'],
    ],
    printPath: (id) => `/statutory/births/${id}/certificate`,
    municipalPath: (id) => `/statutory/births/${id}/municipal-report`,
  },
  deaths: {
    path: '/statutory/deaths',
    columns: [
      ['registrationNumber', 'Registration'],
      ['immediateCause', 'Immediate cause'],
      ['manner', 'Manner'],
      ['municipalStatus', 'Municipal reporting'],
    ],
    fields: [
      ['patientId', 'Patient'],
      ['immediateCause', 'Immediate cause'],
      ['antecedentCause', 'Antecedent cause'],
      ['manner', 'Manner'],
      ['ageAtDeath', 'Age at death'],
      ['sex', 'Sex'],
      ['placeOfDeath', 'Place of death'],
    ],
    printPath: (id) => `/statutory/deaths/${id}/certificate`,
    municipalPath: (id) => `/statutory/deaths/${id}/municipal-report`,
  },
  bmw: {
    path: '/statutory/bmw',
    columns: [
      ['category', 'Category'],
      ['weightKg', 'Weight (kg)'],
      ['manifestNumber', 'Manifest'],
      ['handedTo', 'Handed to'],
    ],
    fields: [
      ['category', 'Category (YELLOW/RED/WHITE/BLUE)'],
      ['weightKg', 'Weight (kg)'],
      ['handedTo', 'Handed to'],
    ],
  },
  idsp: {
    path: '/statutory/idsp',
    columns: [
      ['diseaseCode', 'Disease'],
      ['status', 'Status'],
      ['notes', 'Notes'],
    ],
    fields: [
      ['patientId', 'Patient'],
      ['diseaseCode', 'Disease code'],
      ['patientName', 'Patient name'],
      ['age', 'Age'],
      ['sex', 'Sex'],
      ['address', 'Address'],
      ['facilityCode', 'Facility code'],
      ['notes', 'Notes'],
    ],
  },
  'schedule-h': {
    path: '/statutory/schedule-h',
    columns: [
      ['drugName', 'Drug'],
      ['schedule', 'Schedule'],
      ['quantity', 'Qty'],
      ['dispensedAt', 'Dispensed'],
    ],
    fields: [],
  },
};

function cleanForm(form: Record<string, string>): Record<string, unknown> {
  const body: Record<string, unknown> = {};
  for (const [key, value] of Object.entries(form)) {
    if (value.trim() !== '') body[key] = value.trim();
  }
  return body;
}

function triggerDownload(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  link.click();
  URL.revokeObjectURL(url);
}

/** QMS workflow (incidents, CAPA, audits, indicators, meetings) plus the statutory registers. */
export function QualityWorkspace({
  apiFetch,
  apiFetchRaw,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  apiFetchRaw?: (p: string, o?: RequestInit) => Promise<Response>;
}) {
  const [tab, setTab] = useState<Tab>('mlc');
  const [rows, setRows] = useState<Row[]>([]);
  const [indicators, setIndicators] = useState<Row[]>([]);
  const [qmsIndicators, setQmsIndicators] = useState<Row[]>([]);
  const [auditDetail, setAuditDetail] = useState<Row | null>(null);
  const [selectedAuditId, setSelectedAuditId] = useState('');
  const [selectedIncidentId, setSelectedIncidentId] = useState('');
  const [selectedMeetingId, setSelectedMeetingId] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [form, setForm] = useState<Record<string, string>>({});
  const [pickedPatients, setPickedPatients] = useState<Record<string, PatientOption | null>>({});
  const [incidentEdit, setIncidentEdit] = useState<Record<string, string>>({});
  const [meetingEdit, setMeetingEdit] = useState<Record<string, string>>({});
  const [auditFindings, setAuditFindings] = useState('');

  const isStatutory = STATUTORY_TABS.includes(tab) && !EXTRA_TABS.includes(tab);
  const statutory = isStatutory ? STATUTORY_CONFIG[tab] : null;
  const isExtraStatutory = EXTRA_TABS.includes(tab);
  const isNewPanel = NEW_PANEL_TABS.includes(tab);

  const load = useCallback(async () => {
    if (isNewPanel) {
      setRows([]);
      setIndicators([]);
      setQmsIndicators([]);
      setAuditDetail(null);
      setError(null);
      setBusy(false);
      return;
    }
    setBusy(true);
    try {
      const indicatorPromise = apiFetch<Row[]>('/statutory/indicators').catch(() => [] as Row[]);
      const qmsIndicatorPromise = apiFetch<{ rows?: Row[] }>('/qms/indicators/dashboard')
        .then((data) => data?.rows ?? [])
        .catch(() => [] as Row[]);
      let listPromise: Promise<Row[]>;
      if (tab === 'incidents') listPromise = apiFetch<Row[]>('/qms/incidents').catch(() => [] as Row[]);
      else if (tab === 'capa') listPromise = apiFetch<Row[]>('/qms/capa').catch(() => [] as Row[]);
      else if (tab === 'audits') listPromise = apiFetch<Row[]>('/qms/audits').catch(() => [] as Row[]);
      else if (tab === 'meetings') listPromise = apiFetch<Row[]>('/qms/meetings').catch(() => [] as Row[]);
      else if (tab === 'risks') listPromise = apiFetch<Row[]>('/qms/risks').catch(() => [] as Row[]);
      else if (statutory) listPromise = apiFetch<Row[]>(statutory.path).catch(() => [] as Row[]);
      else listPromise = Promise.resolve([] as Row[]);

      const [list, inds, qmsInds] = await Promise.all([listPromise, indicatorPromise, qmsIndicatorPromise]);
      setRows(list ?? []);
      setIndicators(inds ?? []);
      setQmsIndicators(qmsInds ?? []);
      if (tab === 'audits' && selectedAuditId) {
        const detail = await apiFetch<Row>(`/qms/audits/${selectedAuditId}`).catch(() => null);
        setAuditDetail(detail);
      } else if (tab !== 'audits') {
        setAuditDetail(null);
      }
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load quality data');
    } finally {
      setBusy(false);
    }
  }, [apiFetch, tab, statutory, selectedAuditId, isNewPanel]);

  useEffect(() => {
    void load();
  }, [load]);

  useEffect(() => {
    setForm({});
    setPickedPatients({});
    setSelectedIncidentId('');
    setSelectedMeetingId('');
    setSelectedAuditId('');
    setAuditDetail(null);
  }, [tab]);

  async function run(action: () => Promise<unknown>, message: string) {
    setBusy(true);
    setError(null);
    try {
      await action();
      setNotice(message);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Action failed');
    } finally {
      setBusy(false);
    }
  }

  async function fileStatutory() {
    if (!statutory) return;
    await run(() => apiFetch(statutory.path, { method: 'POST', body: JSON.stringify(cleanForm(form)) }), `Entry filed in ${TAB_LABELS[tab]}`);
    setForm({});
    setPickedPatients({});
  }

  async function printReport(path: string, filename: string) {
    if (!apiFetchRaw) return;
    setBusy(true);
    setError(null);
    try {
      const blob = await (await apiFetchRaw(path)).blob();
      const url = URL.createObjectURL(blob);
      const win = window.open(url, '_blank');
      if (!win) triggerDownload(blob, filename);
      setNotice('Printable report generated.');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to generate printable report');
    } finally {
      setBusy(false);
    }
  }

  async function exportCsv() {
    if (!apiFetchRaw) return;
    setBusy(true);
    setError(null);
    try {
      const response = await apiFetchRaw(`/statutory/${tab}/export`);
      triggerDownload(await response.blob(), `${tab}.csv`);
      setNotice(`Exported ${TAB_LABELS[tab]} CSV.`);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to export');
    } finally {
      setBusy(false);
    }
  }

  async function printStatutory(row: Row, path?: string) {
    const target = path ?? statutory?.printPath?.(String(row.id));
    if (!apiFetchRaw || !target) return;
    setBusy(true);
    setError(null);
    try {
      const response = await apiFetchRaw(target);
      const blob = await response.blob();
      const url = URL.createObjectURL(blob);
      const win = window.open(url, '_blank');
      if (!win) triggerDownload(blob, `${tab}-${String(row.id)}.html`);
      setNotice('Printable output generated.');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to generate printable output');
    } finally {
      setBusy(false);
    }
  }

  function startIncidentEdit(row: Row) {
    setSelectedIncidentId(String(row.id ?? ''));
    setIncidentEdit({
      title: String(row.title ?? ''),
      severity: String(row.severity ?? 'MEDIUM'),
      status: String(row.status ?? 'OPEN'),
      rootCause: String(row.rootCause ?? ''),
      correctiveAction: String(row.correctiveAction ?? ''),
      preventiveAction: String(row.preventiveAction ?? ''),
    });
  }

  function startMeetingEdit(row: Row) {
    setSelectedMeetingId(String(row.id ?? ''));
    setMeetingEdit({
      status: String(row.status ?? 'SCHEDULED'),
      minutes: String(row.minutes ?? ''),
      actionItems: String(row.actionItems ?? ''),
    });
  }

  const renderActions = (row: Row) => {
    if (tab === 'incidents') {
      return (
        <Can anyOf="qms:write:qms">
          <div style={{ display: 'flex', gap: 6 }}>
            {row.status !== 'CLOSED' ? (
              <>
                <Button variant="outline" onClick={() => startIncidentEdit(row)}>
                  Update
                </Button>
                <Button
                  variant="outline"
                  loading={busy}
                  onClick={() =>
                    void run(
                      () => apiFetch(`/qms/incidents/${String(row.id)}/capa`, { method: 'POST', body: '{}' }),
                      'CAPA created from incident',
                    )
                  }
                >
                  {t('Create CAPA')}
                </Button>
              </>
            ) : (
              '—'
            )}
          </div>
        </Can>
      );
    }
    if (tab === 'capa') {
      return (
        <Can anyOf="qms:write:qms">
          {row.status !== 'CLOSED' ? (
            <div style={{ display: 'flex', gap: 6 }}>
              {row.status === 'OPEN' ? (
                <Button
                  variant="outline"
                  loading={busy}
                  onClick={() =>
                    void run(
                      () => apiFetch(`/qms/capa/${String(row.id)}`, { method: 'PATCH', body: JSON.stringify({ status: 'IN_PROGRESS' }) }),
                      'CAPA moved to in progress',
                    )
                  }
                >
                  {t('Start')}
                </Button>
              ) : null}
              <Button
                variant="outline"
                loading={busy}
                onClick={() => void run(() => apiFetch(`/qms/capa/${String(row.id)}/close`, { method: 'POST', body: '{}' }), 'CAPA closed')}
              >
                {t('Close')}
              </Button>
            </div>
          ) : (
            '—'
          )}
        </Can>
      );
    }
    if (tab === 'audits') {
      return (
        <Button
          variant="outline"
          onClick={() => {
            setSelectedAuditId(String(row.id ?? ''));
            setAuditFindings(String(row.findings ?? ''));
          }}
        >
          {t('Checklist')}
        </Button>
      );
    }
    if (tab === 'meetings') {
      return (
        <Can anyOf="qms:write:qms">
          <Button variant="outline" onClick={() => startMeetingEdit(row)}>
            Update
          </Button>
        </Can>
      );
    }
    if (isStatutory && statutory?.printPath) {
      return (
        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
          <Button variant="outline" loading={busy} onClick={() => void printStatutory(row)}>
            Print
          </Button>
          {statutory.municipalPath ? (
            <Button variant="outline" loading={busy} onClick={() => void printStatutory(row, statutory.municipalPath?.(String(row.id)))}>
              Municipal report
            </Button>
          ) : null}
        </div>
      );
    }
    return null;
  };

  const qmsColumns: Record<string, Array<[string, string]>> = {
    incidents: [
      ['code', 'Code'],
      ['title', 'Title'],
      ['incidentType', 'Type'],
      ['severity', 'Severity'],
      ['status', 'Status'],
      ['rootCause', 'Root cause'],
      ['correctiveAction', 'Corrective'],
      ['preventiveAction', 'Preventive'],
    ],
    capa: [
      ['code', 'Code'],
      ['title', 'Title'],
      ['severity', 'Severity'],
      ['status', 'Status'],
      ['rootCause', 'Root cause'],
      ['correctiveAction', 'Corrective'],
      ['preventiveAction', 'Preventive'],
      ['dueOn', 'Due'],
    ],
    audits: [
      ['title', 'Title'],
      ['scheduledOn', 'Scheduled'],
      ['status', 'Status'],
      ['findings', 'Findings'],
    ],
    meetings: [
      ['title', 'Title'],
      ['committee', 'Committee'],
      ['scheduledOn', 'Scheduled'],
      ['status', 'Status'],
      ['minutes', 'Minutes'],
      ['actionItems', 'Action items'],
    ],
    risks: [
      ['title', 'Title'],
      ['likelihood', 'Likelihood'],
      ['impact', 'Impact'],
      ['score', 'Score'],
      ['owner', 'Owner'],
      ['status', 'Status'],
    ],
  };

  const columns = isStatutory && statutory ? statutory.columns : (qmsColumns[tab] ?? []);
  const showActions =
    tab === 'incidents' || tab === 'capa' || tab === 'audits' || tab === 'meetings' || (isStatutory && Boolean(statutory?.printPath));
  const showIndicators = tab === 'indicators';
  const showExportCsv = isStatutory && !isExtraStatutory;

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Quality & statutory registers')}
        description="Incidents, CAPA, audits, NABH indicators, committee meetings, MLC and statutory registers."
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            {tab === 'mlc' && apiFetchRaw ? (
              <Button variant="outline" loading={busy} onClick={() => void printReport('/statutory/mlc/register/html', 'mlc-register.html')}>
                Print register
              </Button>
            ) : null}
            {tab === 'idsp' && apiFetchRaw ? (
              <Button variant="outline" loading={busy} onClick={() => void printReport('/statutory/idsp/weekly/html', 'idsp-weekly.html')}>
                Print weekly report
              </Button>
            ) : null}
            {showExportCsv && apiFetchRaw ? (
              <Button variant="outline" loading={busy} onClick={() => void exportCsv()}>
                {t('Export CSV')}
              </Button>
            ) : null}
            <Button variant="outline" loading={busy} onClick={() => void load()}>
              {t('Refresh')}
            </Button>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <DpdpPanel apiFetch={apiFetch} />

        <Can anyOf="abdm:read:abdm">
          <AbdmPanel apiFetch={apiFetch} />
        </Can>

        <ContentPanel>
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginBottom: 12, flexWrap: 'wrap' }}>
            <div style={{ width: 260 }}>
              <Select label="Module" value={tab} onChange={(e) => setTab(e.target.value as Tab)}>
                {[...QMS_TABS, ...STATUTORY_TABS, 'consent', 'dpdp-ops', 'statutory-workflow'].map((t) => (
                  <option key={t} value={t}>
                    {TAB_LABELS[t as Tab]}
                  </option>
                ))}
              </Select>
            </div>
          </div>

          {showIndicators ? (
            <Stack gap={12}>
              <h3 style={{ margin: 0, fontSize: 15 }}>QMS indicators (target vs actual)</h3>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Code')}</TableHead>
                    <TableHead>{t('Indicator')}</TableHead>
                    <TableHead>{t('Period')}</TableHead>
                    <TableHead>{t('Target')}</TableHead>
                    <TableHead>Actual</TableHead>
                    <TableHead>Variance</TableHead>
                    <TableHead>Achievement %</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {qmsIndicators.length === 0 ? (
                    <TableRow>
                      <TableCell>No QMS indicators recorded yet.</TableCell>
                    </TableRow>
                  ) : (
                    qmsIndicators.map((row, index) => (
                      <TableRow key={String(row.id ?? index)}>
                        <TableCell>{String(row.code ?? '')}</TableCell>
                        <TableCell>{String(row.name ?? '')}</TableCell>
                        <TableCell>{String(row.period ?? '')}</TableCell>
                        <TableCell>{String(row.target ?? '')}</TableCell>
                        <TableCell>{String(row.actual ?? '')}</TableCell>
                        <TableCell>{String(row.variance ?? '')}</TableCell>
                        <TableCell>{row.achievementPct === null || row.achievementPct === undefined ? '—' : String(row.achievementPct)}</TableCell>
                        <TableCell>{String(row.status ?? '')}</TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
              <Can anyOf="qms:write:qms">
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  {[
                    ['code', 'Indicator code'],
                    ['name', 'Indicator name'],
                    ['target', 'Target'],
                    ['actual', 'Actual'],
                    ['period', 'Period (yyyy-MM)'],
                  ].map(([key, label]) => (
                    <div key={key} style={{ width: 180 }}>
                      <Input label={label} value={form[key] ?? ''} onChange={(e) => setForm({ ...form, [key]: e.target.value })} />
                    </div>
                  ))}
                  <Button
                    loading={busy}
                    onClick={() =>
                      void run(
                        () =>
                          apiFetch('/qms/indicators', {
                            method: 'POST',
                            body: JSON.stringify({
                              ...cleanForm(form),
                              target: Number(form.target ?? 0),
                              actual: Number(form.actual ?? 0),
                            }),
                          }),
                        'Indicator saved',
                      )
                    }
                  >
                    Save indicator
                  </Button>
                </div>
              </Can>
              <h3 style={{ margin: '8px 0 0', fontSize: 15 }}>Derived statutory indicators</h3>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Indicator')}</TableHead>
                    <TableHead>Value</TableHead>
                    <TableHead>Basis</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {indicators.length === 0 ? (
                    <TableRow>
                      <TableCell>No indicators yet.</TableCell>
                    </TableRow>
                  ) : (
                    indicators.map((row, index) => (
                      <TableRow key={index}>
                        <TableCell>{String(row.label ?? row.code ?? '')}</TableCell>
                        <TableCell>
                          {String(row.value ?? '')} {String(row.unit ?? '')}
                        </TableCell>
                        <TableCell>{String(row.basis ?? '')}</TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </Stack>
          ) : null}

          {tab === 'incidents' ? (
            <Can anyOf="qms:write:qms">
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
                <div style={{ width: 220 }}>
                  <Input label="Incident title" value={form.title ?? ''} onChange={(e) => setForm({ ...form, title: e.target.value })} />
                </div>
                <div style={{ width: 160 }}>
                  <Input label="Incident type" value={form.incidentType ?? ''} onChange={(e) => setForm({ ...form, incidentType: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Select label={t('Severity')} value={form.severity ?? 'MEDIUM'} onChange={(e) => setForm({ ...form, severity: e.target.value })}>
                    <option value="LOW">LOW</option>
                    <option value="MEDIUM">MEDIUM</option>
                    <option value="HIGH">HIGH</option>
                    <option value="CRITICAL">CRITICAL</option>
                  </Select>
                </div>
                <div style={{ width: 160 }}>
                  <Input label={t('Location')} value={form.location ?? ''} onChange={(e) => setForm({ ...form, location: e.target.value })} />
                </div>
                <div style={{ width: 220 }}>
                  <Input label={t('Description')} value={form.description ?? ''} onChange={(e) => setForm({ ...form, description: e.target.value })} />
                </div>
                <Button
                  loading={busy}
                  onClick={() => {
                    void run(() => apiFetch('/qms/incidents', { method: 'POST', body: JSON.stringify(cleanForm(form)) }), 'Incident reported');
                    setForm({});
                  }}
                >
                  Report incident
                </Button>
              </div>
            </Can>
          ) : null}

          {tab === 'capa' ? (
            <Can anyOf="qms:write:qms">
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
                {[
                  ['code', 'CAPA code'],
                  ['title', 'CAPA title'],
                  ['rootCause', 'Root cause'],
                  ['correctiveAction', 'Corrective action'],
                  ['preventiveAction', 'Preventive action'],
                  ['dueOn', 'Due date (yyyy-MM-dd)'],
                ].map(([key, label]) => (
                  <div key={key} style={{ width: 190 }}>
                    <Input label={label} value={form[key] ?? ''} onChange={(e) => setForm({ ...form, [key]: e.target.value })} />
                  </div>
                ))}
                <Button
                  loading={busy}
                  onClick={() => {
                    void run(() => apiFetch('/qms/capa', { method: 'POST', body: JSON.stringify(cleanForm(form)) }), 'CAPA created');
                    setForm({});
                  }}
                >
                  {t('Create CAPA')}
                </Button>
              </div>
            </Can>
          ) : null}

          {tab === 'audits' ? (
            <Can anyOf="qms:write:qms">
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
                <div style={{ width: 240 }}>
                  <Input label="Audit title" value={form.title ?? ''} onChange={(e) => setForm({ ...form, title: e.target.value })} />
                </div>
                <div style={{ width: 160 }}>
                  <Input label="Scheduled on" type="date" value={form.scheduledOn ?? ''} onChange={(e) => setForm({ ...form, scheduledOn: e.target.value })} />
                </div>
                <Button
                  loading={busy}
                  onClick={() => {
                    void run(() => apiFetch('/qms/audits', { method: 'POST', body: JSON.stringify(cleanForm(form)) }), 'Audit scheduled');
                    setForm({});
                  }}
                >
                  Schedule audit
                </Button>
              </div>
            </Can>
          ) : null}

          {tab === 'meetings' ? (
            <Can anyOf="qms:write:qms">
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
                <div style={{ width: 220 }}>
                  <Input label="Meeting title" value={form.title ?? ''} onChange={(e) => setForm({ ...form, title: e.target.value })} />
                </div>
                <div style={{ width: 180 }}>
                  <Input label="Committee" value={form.committee ?? ''} onChange={(e) => setForm({ ...form, committee: e.target.value })} />
                </div>
                <div style={{ width: 160 }}>
                  <Input label="Meeting date" type="date" value={form.scheduledOn ?? ''} onChange={(e) => setForm({ ...form, scheduledOn: e.target.value })} />
                </div>
                <div style={{ width: 220 }}>
                  <Input label="Agenda" value={form.agenda ?? ''} onChange={(e) => setForm({ ...form, agenda: e.target.value })} />
                </div>
                <Button
                  loading={busy}
                  onClick={() => {
                    void run(() => apiFetch('/qms/meetings', { method: 'POST', body: JSON.stringify(cleanForm(form)) }), 'Committee meeting scheduled');
                    setForm({});
                  }}
                >
                  Schedule meeting
                </Button>
              </div>
            </Can>
          ) : null}

          {tab === 'risks' ? (
            <Can anyOf="qms:write:qms">
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
                <div style={{ width: 240 }}>
                  <Input label="Risk title" value={form.title ?? ''} onChange={(e) => setForm({ ...form, title: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Input label="Likelihood (1-5)" value={form.likelihood ?? ''} onChange={(e) => setForm({ ...form, likelihood: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Input label="Impact (1-5)" value={form.impact ?? ''} onChange={(e) => setForm({ ...form, impact: e.target.value })} />
                </div>
                <div style={{ width: 180 }}>
                  <Input label="Risk owner" value={form.owner ?? ''} onChange={(e) => setForm({ ...form, owner: e.target.value })} />
                </div>
                <Button
                  loading={busy}
                  onClick={() => {
                    void run(
                      () =>
                        apiFetch('/qms/risks', {
                          method: 'POST',
                          body: JSON.stringify({
                            ...cleanForm(form),
                            likelihood: Number(form.likelihood ?? 1),
                            impact: Number(form.impact ?? 1),
                          }),
                        }),
                      'Risk recorded',
                    );
                    setForm({});
                  }}
                >
                  Add risk
                </Button>
              </div>
            </Can>
          ) : null}

          {isStatutory && statutory && statutory.fields.length > 0 ? (
            <Can anyOf="qms:write:qms">
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
                {statutory.fields.map(([key, label]) =>
                  key === 'patientId' || key === 'motherPatientId' ? (
                    <div key={key} style={{ width: 300 }}>
                      <PatientPicker
                        apiFetch={apiFetch}
                        label={label}
                        value={pickedPatients[key] ?? null}
                        onSelect={(patient) => {
                          setPickedPatients({ ...pickedPatients, [key]: patient });
                          setForm({ ...form, [key]: patient.id });
                        }}
                        onClear={() => {
                          setPickedPatients({ ...pickedPatients, [key]: null });
                          setForm({ ...form, [key]: '' });
                        }}
                      />
                    </div>
                  ) : (
                    <div key={key} style={{ width: 240 }}>
                      <Input label={label} value={form[key] ?? ''} onChange={(e) => setForm({ ...form, [key]: e.target.value })} />
                    </div>
                  ),
                )}
                <Button loading={busy} onClick={() => void fileStatutory()}>
                  File entry
                </Button>
              </div>
            </Can>
          ) : null}

          {tab === 'schedule-h' ? (
            <StatusIndicator tone="information" label="Derived from dispensations of Schedule H / H1 / X drugs." />
          ) : null}

          {tab === 'consent' ? <ConsentPanel apiFetch={apiFetch} apiFetchRaw={apiFetchRaw} /> : null}
          {tab === 'dpdp-ops' ? <DpdpOperationsPanel apiFetch={apiFetch} /> : null}
          {tab === 'nabh' ? <NabhPanel apiFetch={apiFetch} apiFetchRaw={apiFetchRaw} /> : null}
          {tab === 'trends' || tab === 'regulatory-packs' ? <QmsDepthPanel apiFetch={apiFetch} /> : null}
          {tab === 'statutory-workflow' ? <StatutoryWorkflowPanel apiFetch={apiFetch} apiFetchRaw={apiFetchRaw} /> : null}
          {isExtraStatutory ? <StatutoryExtraPanel apiFetch={apiFetch} apiFetchRaw={apiFetchRaw} register={tab} /> : null}

          {!isNewPanel && tab !== 'indicators' ? (
            <Table>
              <TableHeader>
                <TableRow>
                  {columns.map(([key, label]) => (
                    <TableHead key={key}>{label}</TableHead>
                  ))}
                  {showActions ? <TableHead>{t('Actions')}</TableHead> : null}
                </TableRow>
              </TableHeader>
              <TableBody>
                {rows.length === 0 ? (
                  <TableRow>
                    <TableCell>No entries yet.</TableCell>
                  </TableRow>
                ) : (
                  rows.map((row, index) => (
                    <TableRow key={String(row.id ?? index)}>
                      {columns.map(([key]) => (
                        <TableCell key={key}>{row[key] === null || row[key] === undefined ? '—' : String(row[key])}</TableCell>
                      ))}
                      {showActions ? <TableCell>{renderActions(row)}</TableCell> : null}
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          ) : null}

          {tab === 'incidents' && selectedIncidentId ? (
            <Can anyOf="qms:write:qms">
              <div style={{ marginTop: 16 }}>
                <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Update incident {selectedIncidentId}</h3>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <div style={{ width: 220 }}>
                    <Input label="Update title" value={incidentEdit.title ?? ''} onChange={(e) => setIncidentEdit({ ...incidentEdit, title: e.target.value })} />
                  </div>
                  <div style={{ width: 140 }}>
                    <Select label="Update severity" value={incidentEdit.severity ?? 'MEDIUM'} onChange={(e) => setIncidentEdit({ ...incidentEdit, severity: e.target.value })}>
                      <option value="LOW">LOW</option>
                      <option value="MEDIUM">MEDIUM</option>
                      <option value="HIGH">HIGH</option>
                      <option value="CRITICAL">CRITICAL</option>
                    </Select>
                  </div>
                  <div style={{ width: 160 }}>
                    <Select label="Update status" value={incidentEdit.status ?? 'OPEN'} onChange={(e) => setIncidentEdit({ ...incidentEdit, status: e.target.value })}>
                      <option value="OPEN">OPEN</option>
                      <option value="INVESTIGATING">INVESTIGATING</option>
                      <option value="CAPA_INITIATED">CAPA_INITIATED</option>
                      <option value="CLOSED">CLOSED</option>
                    </Select>
                  </div>
                  <div style={{ width: 200 }}>
                    <Input label="Incident root cause" value={incidentEdit.rootCause ?? ''} onChange={(e) => setIncidentEdit({ ...incidentEdit, rootCause: e.target.value })} />
                  </div>
                  <div style={{ width: 200 }}>
                    <Input label="Incident corrective" value={incidentEdit.correctiveAction ?? ''} onChange={(e) => setIncidentEdit({ ...incidentEdit, correctiveAction: e.target.value })} />
                  </div>
                  <div style={{ width: 200 }}>
                    <Input label="Incident preventive" value={incidentEdit.preventiveAction ?? ''} onChange={(e) => setIncidentEdit({ ...incidentEdit, preventiveAction: e.target.value })} />
                  </div>
                  <Button
                    loading={busy}
                    onClick={() =>
                      void run(
                        () => apiFetch(`/qms/incidents/${selectedIncidentId}`, { method: 'PATCH', body: JSON.stringify(cleanForm(incidentEdit)) }),
                        'Incident updated',
                      )
                    }
                  >
                    Save incident
                  </Button>
                </div>
              </div>
            </Can>
          ) : null}

          {tab === 'meetings' && selectedMeetingId ? (
            <Can anyOf="qms:write:qms">
              <div style={{ marginTop: 16 }}>
                <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Update meeting {selectedMeetingId}</h3>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <div style={{ width: 160 }}>
                    <Select label="Meeting status" value={meetingEdit.status ?? 'SCHEDULED'} onChange={(e) => setMeetingEdit({ ...meetingEdit, status: e.target.value })}>
                      <option value="SCHEDULED">SCHEDULED</option>
                      <option value="HELD">HELD</option>
                      <option value="CLOSED">CLOSED</option>
                      <option value="CANCELLED">CANCELLED</option>
                    </Select>
                  </div>
                  <div style={{ width: 240 }}>
                    <Input label="Meeting minutes" value={meetingEdit.minutes ?? ''} onChange={(e) => setMeetingEdit({ ...meetingEdit, minutes: e.target.value })} />
                  </div>
                  <div style={{ width: 240 }}>
                    <Input label="Meeting action items" value={meetingEdit.actionItems ?? ''} onChange={(e) => setMeetingEdit({ ...meetingEdit, actionItems: e.target.value })} />
                  </div>
                  <Button
                    loading={busy}
                    onClick={() =>
                      void run(
                        () => apiFetch(`/qms/meetings/${selectedMeetingId}`, { method: 'PATCH', body: JSON.stringify(cleanForm(meetingEdit)) }),
                        'Meeting updated',
                      )
                    }
                  >
                    Save meeting
                  </Button>
                </div>
              </div>
            </Can>
          ) : null}

          {tab === 'audits' && selectedAuditId && auditDetail ? (
            <div style={{ marginTop: 16 }}>
              <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>
                Checklist for {String((auditDetail.audit as Row | undefined)?.title ?? selectedAuditId)} (
                {String((auditDetail.audit as Row | undefined)?.status ?? '')})
              </h3>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Checklist item')}</TableHead>
                    <TableHead>Compliant</TableHead>
                    <TableHead>{t('Finding')}</TableHead>
                    <TableHead>{t('Action')}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {(() => {
                    const checklist = Array.isArray(auditDetail.checklist) ? (auditDetail.checklist as Row[]) : [];
                    if (checklist.length === 0) {
                      return (
                        <TableRow>
                          <TableCell>No checklist items yet.</TableCell>
                        </TableRow>
                      );
                    }
                    return checklist.map((item, index) => (
                      <TableRow key={String(item.id ?? index)}>
                        <TableCell>{String(item.item ?? '')}</TableCell>
                        <TableCell>{item.compliant === null || item.compliant === undefined ? '—' : item.compliant ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{String(item.finding ?? '—')}</TableCell>
                        <TableCell>{String(item.action ?? '—')}</TableCell>
                      </TableRow>
                    ));
                  })()}
                </TableBody>
              </Table>
              <Can anyOf="qms:write:qms">
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginTop: 12 }}>
                  <div style={{ width: 220 }}>
                    <Input label={t('Checklist item')} value={form.item ?? ''} onChange={(e) => setForm({ ...form, item: e.target.value })} />
                  </div>
                  <div style={{ width: 140 }}>
                    <Select label="Checklist compliant" value={form.compliant ?? ''} onChange={(e) => setForm({ ...form, compliant: e.target.value })}>
                      <option value="">Not assessed</option>
                      <option value="true">{t('Yes')}</option>
                      <option value="false">{t('No')}</option>
                    </Select>
                  </div>
                  <div style={{ width: 200 }}>
                    <Input label="Checklist finding" value={form.finding ?? ''} onChange={(e) => setForm({ ...form, finding: e.target.value })} />
                  </div>
                  <div style={{ width: 200 }}>
                    <Input label="Checklist action" value={form.action ?? ''} onChange={(e) => setForm({ ...form, action: e.target.value })} />
                  </div>
                  <Button
                    loading={busy}
                    onClick={() => {
                      const body: Record<string, unknown> = cleanForm({ item: form.item ?? '', finding: form.finding ?? '', action: form.action ?? '' });
                      if (form.compliant === 'true') body.compliant = true;
                      if (form.compliant === 'false') body.compliant = false;
                      void run(() => apiFetch(`/qms/audits/${selectedAuditId}/checklist`, { method: 'POST', body: JSON.stringify(body) }), 'Checklist item added');
                      setForm({});
                    }}
                  >
                    Add checklist item
                  </Button>
                  <div style={{ width: 240 }}>
                    <Input label="Audit closure findings" value={auditFindings} onChange={(e) => setAuditFindings(e.target.value)} />
                  </div>
                  <Button
                    loading={busy}
                    onClick={() => void run(() => apiFetch(`/qms/audits/${selectedAuditId}/complete`, { method: 'POST', body: JSON.stringify({ findings: auditFindings }) }), 'Audit completed')}
                  >
                    Close audit
                  </Button>
                </div>
              </Can>
            </div>
          ) : null}
        </ContentPanel>
      </Stack>
    </div>
  );
}
