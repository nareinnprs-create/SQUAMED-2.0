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
import { formatInr } from '@/lib/format-inr';
import { humanizeLabel } from '@/lib/labels';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface CathSummary {
  totalCases: number;
  byStatus: Record<string, number>;
  byPriority: Record<string, number>;
  pendingConsents: number;
  unbilledConsumablesCount: number;
  unbilledConsumablesValue: number | string;
}

interface CathCase {
  id: string;
  hospitalId: string;
  patientId: string;
  encounterId: string | null;
  caseNumber: string;
  procedureCode: string | null;
  procedureName: string;
  priority: string;
  status: string;
  scheduledAt: string | null;
  startedAt: string | null;
  completedAt: string | null;
  operatorName: string | null;
  assistantName: string | null;
  accessSite: string | null;
  diagnosis: string | null;
  findings: string | null;
  complication: string | null;
  notes: string | null;
}

interface ContrastConsent {
  id: string;
  hospitalId: string;
  cathCaseId: string | null;
  patientId: string;
  consentStatus: string;
  consentedBy: string | null;
  witnessName: string | null;
  egfr: number | null;
  allergyHistory: string | null;
  contrastType: string | null;
  contrastVolumeMl: number | null;
  signedAt: string | null;
  notes: string | null;
}

interface CathConsumable {
  id: string;
  hospitalId: string;
  cathCaseId: string;
  itemCode: string | null;
  itemName: string;
  batchNumber: string | null;
  serialNumber: string | null;
  quantity: number;
  unitPriceInr: number | string;
  gstRate: number | string;
  billed: boolean;
  chargeId: string | null;
  usedAt: string | null;
  notes: string | null;
}

interface CathProtocolStep {
  step: number;
  title: string;
  detail: string;
  critical: boolean;
}

interface CathProtocol {
  code: string;
  name: string;
  category: string;
  steps: CathProtocolStep[];
  firstLineDrugs: string[];
  isActive: boolean;
  sortOrder: number;
}

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

type TabKey = 'cases' | 'consents' | 'consumables' | 'protocols';

const TABS: { key: TabKey; label: string }[] = [
  { key: 'cases', label: 'Cases' },
  { key: 'consents', label: 'Consents' },
  { key: 'consumables', label: 'Consumables' },
  { key: 'protocols', label: 'Protocols' },
];

const PRIORITIES = ['ROUTINE', 'URGENT', 'EMERGENCY', 'STEMI'];
const WRITE_PERM = 'cathlab:write:case';

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

function caseStatusTone(status: string): BadgeVariant {
  if (status === 'COMPLETED') return 'success';
  if (status === 'IN_PROGRESS') return 'warning';
  if (status === 'CANCELLED') return 'critical';
  return 'information';
}

function priorityTone(priority: string): BadgeVariant {
  if (priority === 'STEMI' || priority === 'EMERGENCY') return 'critical';
  if (priority === 'URGENT') return 'warning';
  return 'neutral';
}

function consentTone(status: string): BadgeVariant {
  if (status === 'SIGNED') return 'success';
  if (status === 'REFUSED') return 'critical';
  return 'warning';
}

const emptyCaseForm = {
  patientId: '',
  encounterId: '',
  procedureCode: '',
  procedureName: '',
  priority: 'ROUTINE',
  scheduledAt: '',
  diagnosis: '',
  operatorName: '',
};

const emptyConsentForm = {
  patientId: '',
  cathCaseId: '',
  consentedBy: '',
  witnessName: '',
  egfr: '',
  allergyHistory: '',
  contrastType: '',
  contrastVolumeMl: '',
  notes: '',
};

const emptyConsumableForm = {
  cathCaseId: '',
  itemCode: '',
  itemName: '',
  batchNumber: '',
  serialNumber: '',
  quantity: '1',
  unitPriceInr: '0',
  gstRate: '0',
};

/**
 * Cath Lab & Interventional Cardiology: case board, contrast consent with renal/allergy
 * checks, consumable capture with billing hand-off, and clinical protocols.
 */
export function CathLabWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<TabKey>('cases');
  const [summary, setSummary] = useState<CathSummary | null>(null);
  const [cases, setCases] = useState<CathCase[]>([]);
  const [consents, setConsents] = useState<ContrastConsent[]>([]);
  const [consumables, setConsumables] = useState<CathConsumable[]>([]);
  const [protocols, setProtocols] = useState<CathProtocol[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [summaryView, caseList, protocolList, consentList, consumableList] = await Promise.all([
        apiFetch<CathSummary>('/cath-lab/summary').catch(() => null),
        apiFetch<CathCase[]>('/cath-lab/cases').catch(() => [] as CathCase[]),
        apiFetch<CathProtocol[]>('/cath-lab/protocols').catch(() => [] as CathProtocol[]),
        apiFetch<ContrastConsent[]>('/cath-lab/consents').catch(() => [] as ContrastConsent[]),
        apiFetch<CathConsumable[]>('/cath-lab/consumables').catch(() => [] as CathConsumable[]),
      ]);
      setSummary(summaryView ?? null);
      setCases(caseList ?? []);
      setProtocols(protocolList ?? []);
      setConsents(consentList ?? []);
      setConsumables(consumableList ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the cath lab board');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  useRealtimeRefresh(['cathlab'], load);

  useEffect(() => {
    const ids = [...new Set([...cases.map((c) => c.patientId), ...consents.map((c) => c.patientId)])].filter(
      (id) => id && names[id] === undefined,
    );
    if (ids.length === 0) return;
    let cancelled = false;
    void Promise.all(
      ids.slice(0, 25).map((id) =>
        apiFetch<PatientSummary>(`/patients/${id}`)
          .then((p) => [id, fullName(p) || id.slice(0, 8)] as const)
          .catch(() => [id, id.slice(0, 8)] as const),
      ),
    ).then((pairs) => {
      if (!cancelled) setNames((current) => ({ ...current, ...Object.fromEntries(pairs) }));
    });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, cases, consents, names]);

  const patientLabel = (patientId: string) => names[patientId] ?? patientId.slice(0, 8);
  const caseLabel = (caseId: string | null) => {
    if (!caseId) return '-';
    return cases.find((entry) => entry.id === caseId)?.caseNumber ?? caseId.slice(0, 8);
  };

  // --- new case -------------------------------------------------------------
  const [caseOpen, setCaseOpen] = useState(false);
  const [caseForm, setCaseForm] = useState(emptyCaseForm);

  async function createCase() {
    if (!caseForm.patientId.trim() || !caseForm.procedureName.trim()) {
      setError('Patient ID and procedure name are required.');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/cath-lab/cases', {
        method: 'POST',
        body: JSON.stringify({
          patientId: caseForm.patientId.trim(),
          encounterId: caseForm.encounterId.trim() || undefined,
          procedureCode: caseForm.procedureCode.trim() || undefined,
          procedureName: caseForm.procedureName.trim(),
          priority: caseForm.priority,
          scheduledAt: caseForm.scheduledAt ? new Date(caseForm.scheduledAt).toISOString() : undefined,
          diagnosis: caseForm.diagnosis.trim() || undefined,
          operatorName: caseForm.operatorName.trim() || undefined,
        }),
      });
      setCaseOpen(false);
      setCaseForm(emptyCaseForm);
      setNotice('Cath lab case created');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to create the cath lab case');
    } finally {
      setBusy(false);
    }
  }

  async function setStatus(cathCase: CathCase, status: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/cath-lab/cases/${cathCase.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setNotice(`${cathCase.caseNumber}: ${humanizeLabel(status)}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to set ${humanizeLabel(status)}`);
    } finally {
      setBusy(false);
    }
  }

  // --- report ---------------------------------------------------------------
  const [reportTarget, setReportTarget] = useState<CathCase | null>(null);
  const [reportForm, setReportForm] = useState({ findings: '', complication: '', notes: '' });

  function openReport(cathCase: CathCase) {
    setError(null);
    setReportTarget(cathCase);
    setReportForm({
      findings: cathCase.findings ?? '',
      complication: cathCase.complication ?? '',
      notes: cathCase.notes ?? '',
    });
  }

  async function saveReport() {
    if (!reportTarget) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/cath-lab/cases/${reportTarget.id}/report`, {
        method: 'PATCH',
        body: JSON.stringify({
          findings: reportForm.findings.trim(),
          complication: reportForm.complication.trim(),
          notes: reportForm.notes.trim(),
        }),
      });
      setReportTarget(null);
      setNotice(`${reportTarget.caseNumber} report saved`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save the cath report');
    } finally {
      setBusy(false);
    }
  }

  // --- consents -------------------------------------------------------------
  const [consentOpen, setConsentOpen] = useState(false);
  const [consentForm, setConsentForm] = useState(emptyConsentForm);

  async function createConsent() {
    if (!consentForm.patientId.trim() && !consentForm.cathCaseId) {
      setError('Patient ID or case is required for a contrast consent.');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/cath-lab/consents', {
        method: 'POST',
        body: JSON.stringify({
          patientId: consentForm.patientId.trim() || undefined,
          cathCaseId: consentForm.cathCaseId || undefined,
          consentedBy: consentForm.consentedBy.trim() || undefined,
          witnessName: consentForm.witnessName.trim() || undefined,
          egfr: consentForm.egfr.trim() ? Number(consentForm.egfr) : undefined,
          allergyHistory: consentForm.allergyHistory.trim() || undefined,
          contrastType: consentForm.contrastType.trim() || undefined,
          contrastVolumeMl: consentForm.contrastVolumeMl.trim() ? Number(consentForm.contrastVolumeMl) : undefined,
          notes: consentForm.notes.trim() || undefined,
        }),
      });
      setConsentOpen(false);
      setConsentForm(emptyConsentForm);
      setNotice('Contrast consent recorded');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record the contrast consent');
    } finally {
      setBusy(false);
    }
  }

  async function signConsent(consent: ContrastConsent) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/cath-lab/consents/${consent.id}/sign`, { method: 'PATCH', body: '{}' });
      setNotice('Contrast consent signed');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to sign the contrast consent');
    } finally {
      setBusy(false);
    }
  }

  // --- consumables ----------------------------------------------------------
  const [consumableOpen, setConsumableOpen] = useState(false);
  const [consumableForm, setConsumableForm] = useState(emptyConsumableForm);

  async function addConsumable() {
    if (!consumableForm.cathCaseId || !consumableForm.itemName.trim()) {
      setError('Case and item name are required for a consumable.');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/cath-lab/consumables', {
        method: 'POST',
        body: JSON.stringify({
          cathCaseId: consumableForm.cathCaseId,
          itemCode: consumableForm.itemCode.trim() || undefined,
          itemName: consumableForm.itemName.trim(),
          batchNumber: consumableForm.batchNumber.trim() || undefined,
          serialNumber: consumableForm.serialNumber.trim() || undefined,
          quantity: Number(consumableForm.quantity) || 1,
          unitPriceInr: Number(consumableForm.unitPriceInr) || 0,
          gstRate: Number(consumableForm.gstRate) || 0,
        }),
      });
      setConsumableOpen(false);
      setConsumableForm(emptyConsumableForm);
      setNotice('Consumable recorded');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record the consumable');
    } finally {
      setBusy(false);
    }
  }

  async function billConsumable(consumable: CathConsumable) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/cath-lab/consumables/${consumable.id}/bill`, { method: 'POST', body: '{}' });
      setNotice(`${consumable.itemName} billed to patient`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to bill the consumable');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Cath Lab')}
        description={t('Interventional cardiology cases, contrast consent, consumables and protocols.')}
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
            <Can anyOf={WRITE_PERM}>
              <Button
                onClick={() => {
                  setError(null);
                  setCaseForm(emptyCaseForm);
                  setCaseOpen(true);
                }}
              >
                {t('New case')}
              </Button>
            </Can>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 12 }}>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Total cases')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.totalCases ?? cases.length}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Scheduled')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.byStatus?.SCHEDULED ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('In progress')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.byStatus?.IN_PROGRESS ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Completed')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.byStatus?.COMPLETED ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Pending consents')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.pendingConsents ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Unbilled consumables')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>
              {summary?.unbilledConsumablesCount ?? 0} · {formatInr(summary?.unbilledConsumablesValue ?? 0)}
            </div>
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
              {entry.label}
            </Button>
          ))}
        </div>

        {tab === 'cases' ? (
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Cath lab cases')}</h2>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Case')}</TableHead>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Procedure')}</TableHead>
                  <TableHead>{t('Priority')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Scheduled')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {cases.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={7}>{t('No cath lab cases yet.')}</TableCell>
                  </TableRow>
                ) : null}
                {cases.map((cathCase) => (
                  <TableRow key={cathCase.id}>
                    <TableCell>
                      <div style={{ fontWeight: 600 }}>{cathCase.caseNumber}</div>
                      {cathCase.operatorName ? (
                        <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{cathCase.operatorName}</div>
                      ) : null}
                    </TableCell>
                    <TableCell>{patientLabel(cathCase.patientId)}</TableCell>
                    <TableCell>
                      {cathCase.procedureName}
                      {cathCase.procedureCode ? (
                        <span style={{ color: 'var(--sq-fg-muted)' }}> · {cathCase.procedureCode}</span>
                      ) : null}
                    </TableCell>
                    <TableCell>
                      <Badge variant={priorityTone(cathCase.priority)}>{humanizeLabel(cathCase.priority)}</Badge>
                    </TableCell>
                    <TableCell>
                      <Badge variant={caseStatusTone(cathCase.status)}>{humanizeLabel(cathCase.status)}</Badge>
                    </TableCell>
                    <TableCell>
                      {cathCase.scheduledAt ? new Date(cathCase.scheduledAt).toLocaleString() : '-'}
                    </TableCell>
                    <TableCell>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        {cathCase.status === 'SCHEDULED' ? (
                          <Can anyOf={WRITE_PERM}>
                            <Button size="sm" disabled={busy} onClick={() => void setStatus(cathCase, 'IN_PROGRESS')}>
                              {t('Start')}
                            </Button>
                          </Can>
                        ) : null}
                        {cathCase.status === 'IN_PROGRESS' ? (
                          <Can anyOf={WRITE_PERM}>
                            <Button size="sm" disabled={busy} onClick={() => void setStatus(cathCase, 'COMPLETED')}>
                              {t('Complete')}
                            </Button>
                          </Can>
                        ) : null}
                        {cathCase.status === 'SCHEDULED' || cathCase.status === 'IN_PROGRESS' ? (
                          <Can anyOf={WRITE_PERM}>
                            <Button size="sm" variant="outline" disabled={busy} onClick={() => void setStatus(cathCase, 'CANCELLED')}>
                              {t('Cancel')}
                            </Button>
                          </Can>
                        ) : null}
                        {cathCase.status !== 'CANCELLED' ? (
                          <Can anyOf={WRITE_PERM}>
                            <Button size="sm" variant="outline" disabled={busy} onClick={() => openReport(cathCase)}>
                              {t('Report')}
                            </Button>
                          </Can>
                        ) : null}
                      </div>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        ) : null}

        {tab === 'consents' ? (
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>{t('Contrast consents')}</h2>
              <Can anyOf={WRITE_PERM}>
                <Button
                  size="sm"
                  onClick={() => {
                    setError(null);
                    setConsentForm(emptyConsentForm);
                    setConsentOpen(true);
                  }}
                >
                  {t('New consent')}
                </Button>
              </Can>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Case')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Consented by')}</TableHead>
                  <TableHead>eGFR</TableHead>
                  <TableHead>{t('Contrast')}</TableHead>
                  <TableHead>{t('Signed at')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {consents.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={8}>{t('No contrast consents recorded.')}</TableCell>
                  </TableRow>
                ) : null}
                {consents.map((consent) => (
                  <TableRow key={consent.id}>
                    <TableCell>{patientLabel(consent.patientId)}</TableCell>
                    <TableCell>{caseLabel(consent.cathCaseId)}</TableCell>
                    <TableCell>
                      <Badge variant={consentTone(consent.consentStatus)}>{humanizeLabel(consent.consentStatus)}</Badge>
                    </TableCell>
                    <TableCell>{consent.consentedBy ?? '-'}</TableCell>
                    <TableCell>{consent.egfr != null ? `${consent.egfr}` : '-'}</TableCell>
                    <TableCell>
                      {consent.contrastType ?? '-'}
                      {consent.contrastVolumeMl != null ? ` · ${consent.contrastVolumeMl} mL` : ''}
                    </TableCell>
                    <TableCell>{consent.signedAt ? new Date(consent.signedAt).toLocaleString() : '-'}</TableCell>
                    <TableCell>
                      {consent.consentStatus !== 'SIGNED' && consent.consentStatus !== 'REFUSED' ? (
                        <Can anyOf={WRITE_PERM}>
                          <Button size="sm" disabled={busy} onClick={() => void signConsent(consent)}>
                            {t('Sign')}
                          </Button>
                        </Can>
                      ) : (
                        <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>-</span>
                      )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        ) : null}

        {tab === 'consumables' ? (
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>{t('Cath consumables')}</h2>
              <Can anyOf={WRITE_PERM}>
                <Button
                  size="sm"
                  onClick={() => {
                    setError(null);
                    setConsumableForm(emptyConsumableForm);
                    setConsumableOpen(true);
                  }}
                >
                  {t('Add consumable')}
                </Button>
              </Can>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Item')}</TableHead>
                  <TableHead>{t('Case')}</TableHead>
                  <TableHead>{t('Batch / serial')}</TableHead>
                  <TableHead>{t('Quantity')}</TableHead>
                  <TableHead>{t('Unit price')}</TableHead>
                  <TableHead>GST</TableHead>
                  <TableHead>{t('Billed')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {consumables.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={8}>{t('No consumables recorded.')}</TableCell>
                  </TableRow>
                ) : null}
                {consumables.map((consumable) => (
                  <TableRow key={consumable.id}>
                    <TableCell>
                      <div style={{ fontWeight: 600 }}>{consumable.itemName}</div>
                      {consumable.itemCode ? (
                        <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{consumable.itemCode}</div>
                      ) : null}
                    </TableCell>
                    <TableCell>{caseLabel(consumable.cathCaseId)}</TableCell>
                    <TableCell>
                      {[consumable.batchNumber, consumable.serialNumber].filter(Boolean).join(' / ') || '-'}
                    </TableCell>
                    <TableCell>{consumable.quantity}</TableCell>
                    <TableCell>{formatInr(consumable.unitPriceInr)}</TableCell>
                    <TableCell>{Number(consumable.gstRate ?? 0)}%</TableCell>
                    <TableCell>
                      <Badge variant={consumable.billed ? 'success' : 'warning'}>
                        {consumable.billed ? t('Billed') : t('Unbilled')}
                      </Badge>
                    </TableCell>
                    <TableCell>
                      {!consumable.billed ? (
                        <Can anyOf={WRITE_PERM}>
                          <Button size="sm" disabled={busy} onClick={() => void billConsumable(consumable)}>
                            {t('Bill')}
                          </Button>
                        </Can>
                      ) : (
                        <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                          {consumable.chargeId ? consumable.chargeId.slice(0, 8) : '-'}
                        </span>
                      )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        ) : null}

        {tab === 'protocols' ? (
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Cath lab protocols')}</h2>
            {protocols.length === 0 ? (
              <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{t('No cath lab protocols configured.')}</span>
            ) : null}
            <div style={{ display: 'grid', gap: 10 }}>
              {protocols.map((protocol) => (
                <div key={protocol.code} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, flexWrap: 'wrap' }}>
                    <strong>{protocol.name}</strong>
                    <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                      {protocol.code} · {humanizeLabel(protocol.category)}
                    </span>
                  </div>
                  <ol style={{ margin: '8px 0 0', paddingLeft: 20, fontSize: 13 }}>
                    {(protocol.steps ?? []).map((step) => (
                      <li key={step.step} style={{ marginBottom: 4 }}>
                        <strong>{step.title}</strong>
                        {step.critical ? <Badge variant="critical">critical</Badge> : null}
                        <div style={{ color: 'var(--sq-fg-muted)' }}>{step.detail}</div>
                      </li>
                    ))}
                  </ol>
                  <div style={{ marginTop: 8, display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
                    <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>First-line drugs:</span>
                    {(protocol.firstLineDrugs ?? []).map((drug) => (
                      <Badge key={drug} variant="information">
                        {drug}
                      </Badge>
                    ))}
                  </div>
                </div>
              ))}
            </div>
          </ContentPanel>
        ) : null}
      </Stack>

      <Modal
        open={caseOpen}
        onClose={() => setCaseOpen(false)}
        title={t('New cath lab case')}
        footer={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => setCaseOpen(false)}>
              {t('Close')}
            </Button>
            <Button loading={busy} disabled={!caseForm.patientId.trim() || !caseForm.procedureName.trim()} onClick={() => void createCase()}>
              {t('Create case')}
            </Button>
          </div>
        }
      >
        <Stack gap={10}>
          <Input
            label={t('Patient ID')}
            value={caseForm.patientId}
            onChange={(e) => setCaseForm({ ...caseForm, patientId: e.target.value })}
            placeholder="Patient UUID"
          />
          <Input
            label={t('Procedure name')}
            value={caseForm.procedureName}
            onChange={(e) => setCaseForm({ ...caseForm, procedureName: e.target.value })}
            placeholder="Coronary angiography / PTCA"
          />
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <Input
              label={t('Procedure code')}
              value={caseForm.procedureCode}
              onChange={(e) => setCaseForm({ ...caseForm, procedureCode: e.target.value })}
              placeholder="CATH / PTCA"
            />
            <Select
              label={t('Priority')}
              value={caseForm.priority}
              onChange={(e) => setCaseForm({ ...caseForm, priority: e.target.value })}
            >
              {PRIORITIES.map((priority) => (
                <option key={priority} value={priority}>
                  {humanizeLabel(priority)}
                </option>
              ))}
            </Select>
          </div>
          <Input
            label={t('Scheduled at')}
            type="datetime-local"
            value={caseForm.scheduledAt}
            onChange={(e) => setCaseForm({ ...caseForm, scheduledAt: e.target.value })}
          />
          <Input
            label={t('Operator name')}
            value={caseForm.operatorName}
            onChange={(e) => setCaseForm({ ...caseForm, operatorName: e.target.value })}
          />
          <Input
            label={t('Diagnosis')}
            value={caseForm.diagnosis}
            onChange={(e) => setCaseForm({ ...caseForm, diagnosis: e.target.value })}
          />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(reportTarget)}
        onClose={() => setReportTarget(null)}
        title={t('Cath case report')}
        description={reportTarget?.caseNumber}
        footer={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => setReportTarget(null)}>
              {t('Close')}
            </Button>
            <Button loading={busy} onClick={() => void saveReport()}>
              {t('Save report')}
            </Button>
          </div>
        }
      >
        <Stack gap={10}>
          <Input
            label={t('Findings')}
            value={reportForm.findings}
            onChange={(e) => setReportForm({ ...reportForm, findings: e.target.value })}
            placeholder="Culprit vessel, TIMI flow, stent details"
          />
          <Input
            label={t('Complication')}
            value={reportForm.complication}
            onChange={(e) => setReportForm({ ...reportForm, complication: e.target.value })}
            placeholder="None / access-site haematoma / dissection"
          />
          <Input
            label={t('Notes')}
            value={reportForm.notes}
            onChange={(e) => setReportForm({ ...reportForm, notes: e.target.value })}
          />
        </Stack>
      </Modal>

      <Modal
        open={consentOpen}
        onClose={() => setConsentOpen(false)}
        title={t('New contrast consent')}
        footer={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => setConsentOpen(false)}>
              {t('Close')}
            </Button>
            <Button
              loading={busy}
              disabled={!consentForm.patientId.trim() && !consentForm.cathCaseId}
              onClick={() => void createConsent()}
            >
              {t('Save consent')}
            </Button>
          </div>
        }
      >
        <Stack gap={10}>
          <Select
            label={t('Case')}
            value={consentForm.cathCaseId}
            onChange={(e) => setConsentForm({ ...consentForm, cathCaseId: e.target.value })}
          >
            <option value="">No linked case</option>
            {cases.map((cathCase) => (
              <option key={cathCase.id} value={cathCase.id}>
                {cathCase.caseNumber} · {cathCase.procedureName}
              </option>
            ))}
          </Select>
          <Input
            label={t('Patient ID')}
            value={consentForm.patientId}
            onChange={(e) => setConsentForm({ ...consentForm, patientId: e.target.value })}
            placeholder="Required if no case selected"
          />
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <Input
              label={t('Consented by')}
              value={consentForm.consentedBy}
              onChange={(e) => setConsentForm({ ...consentForm, consentedBy: e.target.value })}
            />
            <Input
              label={t('Witness name')}
              value={consentForm.witnessName}
              onChange={(e) => setConsentForm({ ...consentForm, witnessName: e.target.value })}
            />
          </div>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <Input
              label="eGFR"
              type="number"
              value={consentForm.egfr}
              onChange={(e) => setConsentForm({ ...consentForm, egfr: e.target.value })}
            />
            <Input
              label={t('Contrast type')}
              value={consentForm.contrastType}
              onChange={(e) => setConsentForm({ ...consentForm, contrastType: e.target.value })}
              placeholder="Iohexol / Iopamidol"
            />
            <Input
              label={t('Contrast volume (mL)')}
              type="number"
              value={consentForm.contrastVolumeMl}
              onChange={(e) => setConsentForm({ ...consentForm, contrastVolumeMl: e.target.value })}
            />
          </div>
          <Input
            label={t('Allergy history')}
            value={consentForm.allergyHistory}
            onChange={(e) => setConsentForm({ ...consentForm, allergyHistory: e.target.value })}
            placeholder="Contrast allergy, asthma, prior reaction"
          />
          <Input
            label={t('Notes')}
            value={consentForm.notes}
            onChange={(e) => setConsentForm({ ...consentForm, notes: e.target.value })}
          />
        </Stack>
      </Modal>

      <Modal
        open={consumableOpen}
        onClose={() => setConsumableOpen(false)}
        title={t('Add consumable')}
        footer={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => setConsumableOpen(false)}>
              {t('Close')}
            </Button>
            <Button
              loading={busy}
              disabled={!consumableForm.cathCaseId || !consumableForm.itemName.trim()}
              onClick={() => void addConsumable()}
            >
              {t('Save consumable')}
            </Button>
          </div>
        }
      >
        <Stack gap={10}>
          <Select
            label={t('Case')}
            value={consumableForm.cathCaseId}
            onChange={(e) => setConsumableForm({ ...consumableForm, cathCaseId: e.target.value })}
          >
            <option value="">Choose a case</option>
            {cases.map((cathCase) => (
              <option key={cathCase.id} value={cathCase.id}>
                {cathCase.caseNumber} · {cathCase.procedureName}
              </option>
            ))}
          </Select>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <Input
              label={t('Item code')}
              value={consumableForm.itemCode}
              onChange={(e) => setConsumableForm({ ...consumableForm, itemCode: e.target.value })}
              placeholder="DES / BALLOON / GUIDE"
            />
            <Input
              label={t('Item name')}
              value={consumableForm.itemName}
              onChange={(e) => setConsumableForm({ ...consumableForm, itemName: e.target.value })}
              placeholder="Drug-eluting stent 3.0 x 18 mm"
            />
          </div>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <Input
              label={t('Batch number')}
              value={consumableForm.batchNumber}
              onChange={(e) => setConsumableForm({ ...consumableForm, batchNumber: e.target.value })}
            />
            <Input
              label={t('Serial number')}
              value={consumableForm.serialNumber}
              onChange={(e) => setConsumableForm({ ...consumableForm, serialNumber: e.target.value })}
            />
          </div>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <Input
              label={t('Quantity')}
              type="number"
              value={consumableForm.quantity}
              onChange={(e) => setConsumableForm({ ...consumableForm, quantity: e.target.value })}
            />
            <Input
              label={t('Unit price (INR)')}
              type="number"
              value={consumableForm.unitPriceInr}
              onChange={(e) => setConsumableForm({ ...consumableForm, unitPriceInr: e.target.value })}
            />
            <Input
              label={t('GST rate (%)')}
              type="number"
              value={consumableForm.gstRate}
              onChange={(e) => setConsumableForm({ ...consumableForm, gstRate: e.target.value })}
            />
          </div>
        </Stack>
      </Modal>
    </div>
  );
}
