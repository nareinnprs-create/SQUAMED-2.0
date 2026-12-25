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
type TabKey = 'protocols' | 'cycles' | 'extravasation' | 'tumour' | 'registry' | 'palliative';

interface Summary {
  cyclesPlanned: number;
  cyclesAdministered: number;
  openExtravasations: number;
  tumourBoardsScheduled: number;
  registryCases: number;
  hbcrNotified: number;
  ncrpNotified: number;
}

interface Protocol {
  code: string;
  name: string;
  cancerType: string | null;
  regimen: string | null;
  drugs: unknown;
  cycles: number | null;
  cycleDays: number | null;
  emetogenicLevel: string | null;
  extravasationRisk: string | null;
  isActive: boolean;
  sortOrder: number;
}

interface ChemoCycle {
  id: string;
  patientId: string;
  protocolCode: string;
  cycleNumber: number;
  plannedDate: string | null;
  administeredDate: string | null;
  status: string;
  bsa: number | null;
  doseModificationReason: string | null;
  premedicationGiven: boolean;
  notes: string | null;
}

interface Extravasation {
  id: string;
  patientId: string;
  chemoCycleId: string | null;
  drugName: string;
  site: string | null;
  severity: string;
  symptoms: string | null;
  antidoteGiven: boolean;
  actionTaken: string | null;
  reportedAt: string;
  status: string;
  notes: string | null;
}

interface TumorBoard {
  id: string;
  patientId: string;
  meetingDate: string;
  diagnosis: string | null;
  staging: string | null;
  attendees: string | null;
  recommendation: string | null;
  decision: string | null;
  status: string;
  notes: string | null;
}

interface RegistryCase {
  id: string;
  patientId: string;
  registryType: string;
  cancerSite: string;
  icdCode: string | null;
  histology: string | null;
  stage: string | null;
  diagnosisDate: string | null;
  treatmentStatus: string | null;
  followUpDate: string | null;
  notified: boolean;
  notes: string | null;
}

interface PalliativeVisit {
  id: string;
  patientId: string;
  visitDate: string;
  painScore: number | null;
  symptoms: string | null;
  performanceStatus: string | null;
  plan: string | null;
  notes: string | null;
}

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

const TABS: { key: TabKey; label: string }[] = [
  { key: 'protocols', label: 'Protocols' },
  { key: 'cycles', label: 'Chemo cycles' },
  { key: 'extravasation', label: 'Extravasation' },
  { key: 'tumour', label: 'Tumour board' },
  { key: 'registry', label: 'Cancer registry' },
  { key: 'palliative', label: 'Palliative' },
];

const WRITE_PERM = 'oncologyops:write:case';
const REGISTRY_PERM = 'oncologyops:manage:registry';

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

const num = (value: string) => (value.trim() ? Number(value) : undefined);

function statusTone(status: string): BadgeVariant {
  if (status === 'ADMINISTERED' || status === 'COMPLETED' || status === 'CLOSED') return 'success';
  if (status === 'CANCELLED' || status === 'SEVERE') return 'critical';
  if (status === 'DELAYED' || status === 'MODERATE' || status === 'OPEN') return 'warning';
  return 'information';
}

function drugsLabel(drugs: unknown): string {
  if (Array.isArray(drugs)) {
    return (
      drugs
        .map((item) => {
          if (item && typeof item === 'object') {
            const entry = item as Record<string, unknown>;
            const parts = [entry.drug, entry.dose, entry.day].filter(Boolean).map(String);
            return parts.join(' ');
          }
          return String(item);
        })
        .join('; ') || '-'
    );
  }
  if (typeof drugs === 'string') return drugs;
  return '-';
}

const emptyCycle = {
  patientId: '',
  protocolCode: 'CHOP',
  cycleNumber: '1',
  plannedDate: '',
  bsa: '',
  doseModificationReason: '',
  premedicationGiven: false,
  notes: '',
};

const emptyExtrav = {
  patientId: '',
  chemoCycleId: '',
  drugName: '',
  site: '',
  severity: 'MILD',
  symptoms: '',
  antidoteGiven: false,
  actionTaken: '',
  notes: '',
};

const emptyBoard = {
  patientId: '',
  meetingDate: '',
  diagnosis: '',
  staging: '',
  attendees: '',
  recommendation: '',
  decision: '',
  notes: '',
};

const emptyRegistry = {
  patientId: '',
  registryType: 'HOSPITAL',
  cancerSite: '',
  icdCode: '',
  histology: '',
  stage: '',
  diagnosisDate: '',
  treatmentStatus: '',
  followUpDate: '',
  notes: '',
};

const emptyPalliative = {
  patientId: '',
  visitDate: '',
  painScore: '',
  symptoms: '',
  performanceStatus: '',
  plan: '',
  notes: '',
};

/**
 * India Oncology depth (CLN-15 / IND-07 / HBCR / NCRP): chemo protocols, cycle tracking,
 * extravasation events, tumour board, cancer registry and palliative visits.
 */
export function OncologyOpsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<TabKey>('protocols');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [protocols, setProtocols] = useState<Protocol[]>([]);
  const [cycles, setCycles] = useState<ChemoCycle[]>([]);
  const [extravasations, setExtravasations] = useState<Extravasation[]>([]);
  const [boards, setBoards] = useState<TumorBoard[]>([]);
  const [registry, setRegistry] = useState<RegistryCase[]>([]);
  const [palliative, setPalliative] = useState<PalliativeVisit[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [cycleForm, setCycleForm] = useState(emptyCycle);
  const [extravForm, setExtravForm] = useState(emptyExtrav);
  const [boardForm, setBoardForm] = useState(emptyBoard);
  const [registryForm, setRegistryForm] = useState(emptyRegistry);
  const [palliativeForm, setPalliativeForm] = useState(emptyPalliative);

  const load = useCallback(async () => {
    try {
      const [summaryView, protocolList, cycleList, extravList, boardList, registryList, palliativeList] =
        await Promise.all([
          apiFetch<Summary>('/oncology-ops/summary').catch(() => null),
          apiFetch<Protocol[]>('/oncology-ops/protocols').catch(() => [] as Protocol[]),
          apiFetch<ChemoCycle[]>('/oncology-ops/cycles').catch(() => [] as ChemoCycle[]),
          apiFetch<Extravasation[]>('/oncology-ops/extravasations').catch(() => [] as Extravasation[]),
          apiFetch<TumorBoard[]>('/oncology-ops/tumor-boards').catch(() => [] as TumorBoard[]),
          apiFetch<RegistryCase[]>('/oncology-ops/registry').catch(() => [] as RegistryCase[]),
          apiFetch<PalliativeVisit[]>('/oncology-ops/palliative').catch(() => [] as PalliativeVisit[]),
        ]);
      setSummary(summaryView ?? null);
      setProtocols(protocolList ?? []);
      setCycles(cycleList ?? []);
      setExtravasations(extravList ?? []);
      setBoards(boardList ?? []);
      setRegistry(registryList ?? []);
      setPalliative(palliativeList ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load oncology operations data');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  useRealtimeRefresh(['oncologyops'], load);

  useEffect(() => {
    const ids = [
      ...new Set([
        ...cycles.map((r) => r.patientId),
        ...extravasations.map((r) => r.patientId),
        ...boards.map((r) => r.patientId),
        ...registry.map((r) => r.patientId),
        ...palliative.map((r) => r.patientId),
      ]),
    ].filter((id) => id && names[id] === undefined);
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
  }, [apiFetch, cycles, extravasations, boards, registry, palliative, names]);

  const patientLabel = (patientId: string | null) => (patientId ? names[patientId] ?? patientId.slice(0, 8) : '-');

  async function saveCycle() {
    if (!cycleForm.patientId.trim()) return setError('Patient ID is required.');
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/oncology-ops/cycles', {
        method: 'POST',
        body: JSON.stringify({
          patientId: cycleForm.patientId.trim(),
          protocolCode: cycleForm.protocolCode,
          cycleNumber: num(cycleForm.cycleNumber) ?? 1,
          plannedDate: cycleForm.plannedDate || undefined,
          bsa: num(cycleForm.bsa),
          doseModificationReason: cycleForm.doseModificationReason.trim() || undefined,
          premedicationGiven: cycleForm.premedicationGiven,
          notes: cycleForm.notes.trim() || undefined,
        }),
      });
      setCycleForm(emptyCycle);
      setNotice('Chemo cycle planned');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to plan the chemo cycle');
    } finally {
      setBusy(false);
    }
  }

  async function updateCycleStatus(row: ChemoCycle, status: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/oncology-ops/cycles/${row.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({
          status,
          administeredDate: status === 'ADMINISTERED' ? new Date().toISOString().slice(0, 10) : undefined,
        }),
      });
      setNotice(`Cycle ${row.cycleNumber} marked ${status}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update the chemo cycle');
    } finally {
      setBusy(false);
    }
  }

  async function saveExtravasation() {
    if (!extravForm.patientId.trim() || !extravForm.drugName.trim()) {
      return setError('Patient ID and drug name are required.');
    }
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/oncology-ops/extravasations', {
        method: 'POST',
        body: JSON.stringify({
          patientId: extravForm.patientId.trim(),
          chemoCycleId: extravForm.chemoCycleId || undefined,
          drugName: extravForm.drugName.trim(),
          site: extravForm.site.trim() || undefined,
          severity: extravForm.severity,
          symptoms: extravForm.symptoms.trim() || undefined,
          antidoteGiven: extravForm.antidoteGiven,
          actionTaken: extravForm.actionTaken.trim() || undefined,
          notes: extravForm.notes.trim() || undefined,
        }),
      });
      setExtravForm(emptyExtrav);
      setNotice('Extravasation event reported');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to report the extravasation');
    } finally {
      setBusy(false);
    }
  }

  async function closeExtravasation(row: Extravasation) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/oncology-ops/extravasations/${row.id}/close`, { method: 'PATCH', body: '{}' });
      setNotice('Extravasation event closed');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to close the extravasation event');
    } finally {
      setBusy(false);
    }
  }

  async function saveBoard() {
    if (!boardForm.patientId.trim()) return setError('Patient ID is required.');
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/oncology-ops/tumor-boards', {
        method: 'POST',
        body: JSON.stringify({
          patientId: boardForm.patientId.trim(),
          meetingDate: boardForm.meetingDate || undefined,
          diagnosis: boardForm.diagnosis.trim() || undefined,
          staging: boardForm.staging.trim() || undefined,
          attendees: boardForm.attendees.trim() || undefined,
          recommendation: boardForm.recommendation.trim() || undefined,
          decision: boardForm.decision.trim() || undefined,
          notes: boardForm.notes.trim() || undefined,
        }),
      });
      setBoardForm(emptyBoard);
      setNotice('Tumour board case scheduled');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to schedule the tumour board case');
    } finally {
      setBusy(false);
    }
  }

  async function updateBoardStatus(row: TumorBoard, status: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/oncology-ops/tumor-boards/${row.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setNotice(`Tumour board marked ${status}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update the tumour board case');
    } finally {
      setBusy(false);
    }
  }

  async function saveRegistry() {
    if (!registryForm.patientId.trim() || !registryForm.cancerSite.trim()) {
      return setError('Patient ID and cancer site are required.');
    }
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/oncology-ops/registry', {
        method: 'POST',
        body: JSON.stringify({
          patientId: registryForm.patientId.trim(),
          registryType: registryForm.registryType,
          cancerSite: registryForm.cancerSite.trim(),
          icdCode: registryForm.icdCode.trim() || undefined,
          histology: registryForm.histology.trim() || undefined,
          stage: registryForm.stage.trim() || undefined,
          diagnosisDate: registryForm.diagnosisDate || undefined,
          treatmentStatus: registryForm.treatmentStatus.trim() || undefined,
          followUpDate: registryForm.followUpDate || undefined,
          notes: registryForm.notes.trim() || undefined,
        }),
      });
      setRegistryForm(emptyRegistry);
      setNotice('Cancer registry case added');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to add the cancer registry case');
    } finally {
      setBusy(false);
    }
  }

  async function notifyRegistry(row: RegistryCase) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/oncology-ops/registry/${row.id}/notify`, { method: 'POST', body: '{}' });
      setNotice(`${row.registryType} case notified`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to notify the cancer registry');
    } finally {
      setBusy(false);
    }
  }

  async function savePalliative() {
    if (!palliativeForm.patientId.trim()) return setError('Patient ID is required.');
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/oncology-ops/palliative', {
        method: 'POST',
        body: JSON.stringify({
          patientId: palliativeForm.patientId.trim(),
          visitDate: palliativeForm.visitDate || undefined,
          painScore: num(palliativeForm.painScore),
          symptoms: palliativeForm.symptoms.trim() || undefined,
          performanceStatus: palliativeForm.performanceStatus.trim() || undefined,
          plan: palliativeForm.plan.trim() || undefined,
          notes: palliativeForm.notes.trim() || undefined,
        }),
      });
      setPalliativeForm(emptyPalliative);
      setNotice('Palliative visit recorded');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record the palliative visit');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Oncology Operations')}
        description={t('Chemo protocols, cycle tracking, extravasation, tumour board, cancer registry (HBCR/NCRP) and palliative care.')}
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
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Cycles planned')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.cyclesPlanned ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Cycles administered')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.cyclesAdministered ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Open extravasations')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.openExtravasations ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Tumour boards scheduled')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.tumourBoardsScheduled ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Registry cases')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.registryCases ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('HBCR/NCRP notified')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>
              {summary?.hbcrNotified ?? 0} / {summary?.ncrpNotified ?? 0}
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
              {t(entry.label)}
            </Button>
          ))}
        </div>

        {tab === 'protocols' ? (
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Chemo protocols')}</h2>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Code')}</TableHead>
                  <TableHead>{t('Name')}</TableHead>
                  <TableHead>{t('Cancer type')}</TableHead>
                  <TableHead>{t('Regimen / drugs')}</TableHead>
                  <TableHead>{t('Cycles / days')}</TableHead>
                  <TableHead>{t('Emetogenic')}</TableHead>
                  <TableHead>{t('Extravasation risk')}</TableHead>
                  <TableHead>{t('Active')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {protocols.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={8}>{t('No protocols configured.')}</TableCell>
                  </TableRow>
                ) : null}
                {protocols.map((row) => (
                  <TableRow key={row.code}>
                    <TableCell>{row.code}</TableCell>
                    <TableCell>{row.name}</TableCell>
                    <TableCell>{row.cancerType ?? '-'}</TableCell>
                    <TableCell>
                      <div>{row.regimen ?? '-'}</div>
                      <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{drugsLabel(row.drugs)}</div>
                    </TableCell>
                    <TableCell>
                      {row.cycles ?? '-'} / {row.cycleDays ?? '-'}
                    </TableCell>
                    <TableCell>
                      <Badge variant={row.emetogenicLevel === 'HIGH' ? 'critical' : row.emetogenicLevel === 'MODERATE' ? 'warning' : 'neutral'}>
                        {row.emetogenicLevel ?? '-'}
                      </Badge>
                    </TableCell>
                    <TableCell>{row.extravasationRisk ?? '-'}</TableCell>
                    <TableCell>
                      <Badge variant={row.isActive ? 'success' : 'neutral'}>{row.isActive ? t('Active') : t('Inactive')}</Badge>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        ) : null}

        {tab === 'cycles' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Plan chemo cycle')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={cycleForm.patientId} onChange={(e) => setCycleForm({ ...cycleForm, patientId: e.target.value })} />
                  <Select label={t('Protocol')} value={cycleForm.protocolCode} onChange={(e) => setCycleForm({ ...cycleForm, protocolCode: e.target.value })}>
                    {(protocols.length > 0 ? protocols : [{ code: 'CHOP' } as Protocol]).map((p) => (
                      <option key={p.code} value={p.code}>
                        {p.code}
                      </option>
                    ))}
                  </Select>
                  <Input label={t('Cycle number')} type="number" value={cycleForm.cycleNumber} onChange={(e) => setCycleForm({ ...cycleForm, cycleNumber: e.target.value })} />
                  <Input label={t('Planned date')} type="date" value={cycleForm.plannedDate} onChange={(e) => setCycleForm({ ...cycleForm, plannedDate: e.target.value })} />
                  <Input label={t('BSA m2')} type="number" step="0.01" value={cycleForm.bsa} onChange={(e) => setCycleForm({ ...cycleForm, bsa: e.target.value })} />
                  <Input label={t('Dose modification reason')} value={cycleForm.doseModificationReason} onChange={(e) => setCycleForm({ ...cycleForm, doseModificationReason: e.target.value })} />
                  <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                    <input type="checkbox" checked={cycleForm.premedicationGiven} onChange={(e) => setCycleForm({ ...cycleForm, premedicationGiven: e.target.checked })} />
                    {t('Premedication given')}
                  </label>
                  <Input label={t('Notes')} value={cycleForm.notes} onChange={(e) => setCycleForm({ ...cycleForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveCycle()}>
                    {t('Create cycle')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Chemo cycles')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Protocol')}</TableHead>
                    <TableHead>{t('Cycle')}</TableHead>
                    <TableHead>{t('Planned / administered')}</TableHead>
                    <TableHead>BSA</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {cycles.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No chemo cycles recorded.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {cycles.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{patientLabel(row.patientId)}</TableCell>
                      <TableCell>{row.protocolCode}</TableCell>
                      <TableCell>{row.cycleNumber}</TableCell>
                      <TableCell>
                        {row.plannedDate ?? '-'} / {row.administeredDate ?? '-'}
                      </TableCell>
                      <TableCell>{row.bsa ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        {row.status === 'PLANNED' || row.status === 'DELAYED' ? (
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              <Button size="sm" disabled={busy} onClick={() => void updateCycleStatus(row, 'ADMINISTERED')}>
                                {t('Mark administered')}
                              </Button>
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateCycleStatus(row, 'DELAYED')}>
                                {t('Delay')}
                              </Button>
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateCycleStatus(row, 'CANCELLED')}>
                                {t('Cancel')}
                              </Button>
                            </div>
                          </Can>
                        ) : null}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'extravasation' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Report extravasation')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={extravForm.patientId} onChange={(e) => setExtravForm({ ...extravForm, patientId: e.target.value })} />
                  <Select label={t('Chemo cycle')} value={extravForm.chemoCycleId} onChange={(e) => setExtravForm({ ...extravForm, chemoCycleId: e.target.value })}>
                    <option value="">{t('No linked cycle')}</option>
                    {cycles.map((c) => (
                      <option key={c.id} value={c.id}>
                        {patientLabel(c.patientId)} · {c.protocolCode} #{c.cycleNumber}
                      </option>
                    ))}
                  </Select>
                  <Input label={t('Drug name')} value={extravForm.drugName} onChange={(e) => setExtravForm({ ...extravForm, drugName: e.target.value })} />
                  <Input label={t('Site')} value={extravForm.site} onChange={(e) => setExtravForm({ ...extravForm, site: e.target.value })} />
                  <Select label={t('Severity')} value={extravForm.severity} onChange={(e) => setExtravForm({ ...extravForm, severity: e.target.value })}>
                    <option value="MILD">MILD</option>
                    <option value="MODERATE">MODERATE</option>
                    <option value="SEVERE">SEVERE</option>
                  </Select>
                  <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                    <input type="checkbox" checked={extravForm.antidoteGiven} onChange={(e) => setExtravForm({ ...extravForm, antidoteGiven: e.target.checked })} />
                    {t('Antidote given')}
                  </label>
                  <Input label={t('Symptoms')} value={extravForm.symptoms} onChange={(e) => setExtravForm({ ...extravForm, symptoms: e.target.value })} />
                  <Input label={t('Action taken')} value={extravForm.actionTaken} onChange={(e) => setExtravForm({ ...extravForm, actionTaken: e.target.value })} />
                  <Input label={t('Notes')} value={extravForm.notes} onChange={(e) => setExtravForm({ ...extravForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveExtravasation()}>
                    {t('Report extravasation')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Extravasation events')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Drug / site')}</TableHead>
                    <TableHead>{t('Severity')}</TableHead>
                    <TableHead>{t('Antidote')}</TableHead>
                    <TableHead>{t('Reported')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {extravasations.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No extravasation events.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {extravasations.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{patientLabel(row.patientId)}</TableCell>
                      <TableCell>
                        {row.drugName} · {row.site ?? '-'}
                      </TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.severity)}>{row.severity}</Badge>
                      </TableCell>
                      <TableCell>{row.antidoteGiven ? t('Yes') : t('No')}</TableCell>
                      <TableCell>{new Date(row.reportedAt).toLocaleString()}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        {row.status === 'OPEN' ? (
                          <Can anyOf={WRITE_PERM}>
                            <Button size="sm" variant="outline" disabled={busy} onClick={() => void closeExtravasation(row)}>
                              {t('Close')}
                            </Button>
                          </Can>
                        ) : null}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'tumour' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Schedule tumour board case')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={boardForm.patientId} onChange={(e) => setBoardForm({ ...boardForm, patientId: e.target.value })} />
                  <Input label={t('Meeting date')} type="date" value={boardForm.meetingDate} onChange={(e) => setBoardForm({ ...boardForm, meetingDate: e.target.value })} />
                  <Input label={t('Diagnosis')} value={boardForm.diagnosis} onChange={(e) => setBoardForm({ ...boardForm, diagnosis: e.target.value })} />
                  <Input label={t('Staging')} value={boardForm.staging} onChange={(e) => setBoardForm({ ...boardForm, staging: e.target.value })} />
                  <Input label={t('Attendees')} value={boardForm.attendees} onChange={(e) => setBoardForm({ ...boardForm, attendees: e.target.value })} />
                  <Input label={t('Recommendation')} value={boardForm.recommendation} onChange={(e) => setBoardForm({ ...boardForm, recommendation: e.target.value })} />
                  <Input label={t('Decision')} value={boardForm.decision} onChange={(e) => setBoardForm({ ...boardForm, decision: e.target.value })} />
                  <Input label={t('Notes')} value={boardForm.notes} onChange={(e) => setBoardForm({ ...boardForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveBoard()}>
                    {t('Schedule board')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Tumour board')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Meeting')}</TableHead>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Diagnosis / staging')}</TableHead>
                    <TableHead>{t('Recommendation')}</TableHead>
                    <TableHead>{t('Decision')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {boards.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No tumour board cases.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {boards.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.meetingDate}</TableCell>
                      <TableCell>{patientLabel(row.patientId)}</TableCell>
                      <TableCell>
                        {row.diagnosis ?? '-'}
                        {row.staging ? ` · ${row.staging}` : ''}
                      </TableCell>
                      <TableCell>{row.recommendation ?? '-'}</TableCell>
                      <TableCell>{row.decision ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        {row.status === 'SCHEDULED' ? (
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              <Button size="sm" disabled={busy} onClick={() => void updateBoardStatus(row, 'COMPLETED')}>
                                {t('Complete')}
                              </Button>
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateBoardStatus(row, 'CANCELLED')}>
                                {t('Cancel')}
                              </Button>
                            </div>
                          </Can>
                        ) : null}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'registry' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Add cancer registry case')}</h2>
              <Can anyOf={REGISTRY_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={registryForm.patientId} onChange={(e) => setRegistryForm({ ...registryForm, patientId: e.target.value })} />
                  <Select label={t('Registry type')} value={registryForm.registryType} onChange={(e) => setRegistryForm({ ...registryForm, registryType: e.target.value })}>
                    <option value="HOSPITAL">HOSPITAL</option>
                    <option value="HBCR">HBCR</option>
                    <option value="NCRP">NCRP</option>
                  </Select>
                  <Input label={t('Cancer site')} value={registryForm.cancerSite} onChange={(e) => setRegistryForm({ ...registryForm, cancerSite: e.target.value })} />
                  <Input label={t('ICD code')} value={registryForm.icdCode} onChange={(e) => setRegistryForm({ ...registryForm, icdCode: e.target.value })} />
                  <Input label={t('Histology')} value={registryForm.histology} onChange={(e) => setRegistryForm({ ...registryForm, histology: e.target.value })} />
                  <Input label={t('Stage')} value={registryForm.stage} onChange={(e) => setRegistryForm({ ...registryForm, stage: e.target.value })} />
                  <Input label={t('Diagnosis date')} type="date" value={registryForm.diagnosisDate} onChange={(e) => setRegistryForm({ ...registryForm, diagnosisDate: e.target.value })} />
                  <Input label={t('Treatment status')} value={registryForm.treatmentStatus} onChange={(e) => setRegistryForm({ ...registryForm, treatmentStatus: e.target.value })} />
                  <Input label={t('Follow-up date')} type="date" value={registryForm.followUpDate} onChange={(e) => setRegistryForm({ ...registryForm, followUpDate: e.target.value })} />
                  <Input label={t('Notes')} value={registryForm.notes} onChange={(e) => setRegistryForm({ ...registryForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveRegistry()}>
                    {t('Add registry case')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Cancer registry (HBCR / NCRP)')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Registry')}</TableHead>
                    <TableHead>{t('Cancer site / ICD')}</TableHead>
                    <TableHead>{t('Histology / stage')}</TableHead>
                    <TableHead>{t('Diagnosed / follow-up')}</TableHead>
                    <TableHead>{t('Notified')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {registry.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No cancer registry cases.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {registry.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{patientLabel(row.patientId)}</TableCell>
                      <TableCell>
                        <Badge variant="information">{row.registryType}</Badge>
                      </TableCell>
                      <TableCell>
                        {row.cancerSite}
                        {row.icdCode ? ` · ${row.icdCode}` : ''}
                      </TableCell>
                      <TableCell>
                        {row.histology ?? '-'} · {row.stage ?? '-'}
                      </TableCell>
                      <TableCell>
                        {row.diagnosisDate ?? '-'} / {row.followUpDate ?? '-'}
                      </TableCell>
                      <TableCell>
                        <Badge variant={row.notified ? 'success' : 'warning'}>{row.notified ? t('Notified') : t('Pending')}</Badge>
                      </TableCell>
                      <TableCell>
                        {!row.notified ? (
                          <Can anyOf={REGISTRY_PERM}>
                            <Button size="sm" disabled={busy} onClick={() => void notifyRegistry(row)}>
                              {t('Notify registry')}
                            </Button>
                          </Can>
                        ) : null}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'palliative' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record palliative visit')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={palliativeForm.patientId} onChange={(e) => setPalliativeForm({ ...palliativeForm, patientId: e.target.value })} />
                  <Input label={t('Visit date')} type="date" value={palliativeForm.visitDate} onChange={(e) => setPalliativeForm({ ...palliativeForm, visitDate: e.target.value })} />
                  <Input label={t('Pain score')} type="number" value={palliativeForm.painScore} onChange={(e) => setPalliativeForm({ ...palliativeForm, painScore: e.target.value })} />
                  <Input label={t('Performance status')} value={palliativeForm.performanceStatus} onChange={(e) => setPalliativeForm({ ...palliativeForm, performanceStatus: e.target.value })} placeholder="ECOG 0-4 / Karnofsky" />
                  <Input label={t('Symptoms')} value={palliativeForm.symptoms} onChange={(e) => setPalliativeForm({ ...palliativeForm, symptoms: e.target.value })} />
                  <Textarea label={t('Plan')} value={palliativeForm.plan} onChange={(e) => setPalliativeForm({ ...palliativeForm, plan: e.target.value })} />
                  <Input label={t('Notes')} value={palliativeForm.notes} onChange={(e) => setPalliativeForm({ ...palliativeForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void savePalliative()}>
                    {t('Save palliative visit')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Palliative visits')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Visit')}</TableHead>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Pain score')}</TableHead>
                    <TableHead>{t('Performance status')}</TableHead>
                    <TableHead>{t('Symptoms')}</TableHead>
                    <TableHead>{t('Plan')}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {palliative.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={6}>{t('No palliative visits.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {palliative.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.visitDate}</TableCell>
                      <TableCell>{patientLabel(row.patientId)}</TableCell>
                      <TableCell>{row.painScore ?? '-'}</TableCell>
                      <TableCell>{row.performanceStatus ?? '-'}</TableCell>
                      <TableCell>{row.symptoms ?? '-'}</TableCell>
                      <TableCell>{row.plan ?? '-'}</TableCell>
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
