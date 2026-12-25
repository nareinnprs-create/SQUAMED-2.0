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
type TabKey = 'hai' | 'isolation' | 'amr' | 'bmw' | 'needle' | 'audits';

interface Summary {
  confirmedHai: number;
  activeIsolations: number;
  openAmrReviews: number;
  bmwWeightTotal: number;
  openNeedleStick: number;
  failedAudits: number;
}

interface Hai {
  id: string;
  patientId: string;
  admissionId: string | null;
  infectionType: string;
  organism: string | null;
  specimenDate: string;
  status: string;
  isolationRequired: boolean;
  notes: string | null;
}

interface Isolation {
  id: string;
  patientId: string;
  precautionType: string;
  reason: string | null;
  startDate: string;
  endDate: string | null;
  status: string;
  roomOrBed: string | null;
  notes: string | null;
}

interface Amr {
  id: string;
  patientId: string;
  antibioticName: string;
  indication: string | null;
  cultureSent: boolean;
  deEscalationPlanned: boolean;
  durationDays: number | null;
  status: string;
  notes: string | null;
}

interface Bmw {
  id: string;
  category: string;
  weightKg: number;
  bagsCount: number | null;
  collectedAt: string;
  vendorName: string | null;
  manifestNumber: string | null;
  status: string;
  notes: string | null;
}

interface NeedleStick {
  id: string;
  staffName: string;
  department: string | null;
  exposureDate: string;
  sourcePatientId: string | null;
  injuryType: string | null;
  pepStarted: boolean;
  status: string;
  followUpDate: string | null;
  notes: string | null;
}

interface Audit {
  id: string;
  area: string;
  auditDate: string;
  score: number | null;
  checklist: unknown;
  status: string;
  correctiveAction: string | null;
  notes: string | null;
}

const TABS: { key: TabKey; label: string }[] = [
  { key: 'hai', label: 'HAI surveillance' },
  { key: 'isolation', label: 'Isolation' },
  { key: 'amr', label: 'AMR stewardship' },
  { key: 'bmw', label: 'BMW' },
  { key: 'needle', label: 'Needle-stick' },
  { key: 'audits', label: 'Disinfection audits' },
];

const WRITE_PERM = 'infectionops:write:case';
const BMW_PERM = 'infectionops:manage:bmw';
const HAI_TYPES = ['CAUTI', 'CLABSI', 'VAP', 'SSI', 'OTHER'];
const PRECAUTION_TYPES = ['CONTACT', 'DROPLET', 'AIRBORNE', 'PROTECTIVE'];
const BMW_CATEGORIES = ['YELLOW', 'RED', 'BLUE', 'WHITE'];

const num = (value: string) => (value.trim() ? Number(value) : undefined);
const bool = (value: string) => value === 'true';

function statusTone(status: string): BadgeVariant {
  switch (status) {
    case 'CONFIRMED':
    case 'APPROVED':
    case 'COMPLETED':
    case 'DISPOSED':
    case 'CLOSED':
    case 'PASS':
      return 'success';
    case 'SUSPECTED':
    case 'REVIEW':
    case 'ACTIVE':
    case 'UNDER_FOLLOWUP':
    case 'COLLECTED':
    case 'STORED':
    case 'HANDED_OVER':
      return 'warning';
    case 'RULED_OUT':
    case 'DISCONTINUED':
    case 'STOPPED':
    case 'FAIL':
      return 'critical';
    default:
      return 'neutral';
  }
}

const emptyHai = {
  patientId: '',
  admissionId: '',
  infectionType: 'CAUTI',
  organism: '',
  specimenDate: '',
  isolationRequired: 'false',
  notes: '',
};

const emptyIsolation = {
  patientId: '',
  precautionType: 'CONTACT',
  reason: '',
  startDate: '',
  roomOrBed: '',
  notes: '',
};

const emptyAmr = {
  patientId: '',
  antibioticName: '',
  indication: '',
  cultureSent: 'false',
  deEscalationPlanned: 'false',
  durationDays: '',
  notes: '',
};

const emptyBmw = {
  category: 'YELLOW',
  weightKg: '',
  bagsCount: '',
  collectedAt: '',
  vendorName: '',
  manifestNumber: '',
  notes: '',
};

const emptyNeedle = {
  staffName: '',
  department: '',
  exposureDate: '',
  sourcePatientId: '',
  injuryType: '',
  pepStarted: 'false',
  followUpDate: '',
  notes: '',
};

const emptyAudit = {
  area: '',
  auditDate: '',
  score: '',
  checklist: '{}',
  status: 'REVIEW',
  correctiveAction: '',
  notes: '',
};

/**
 * India infection control & AMR / BMW operations (IND-12 / CLN-23 / QSR-03): HAI surveillance,
 * isolation precautions, AMR stewardship, biomedical waste, needle-stick exposures and
 * disinfection audits.
 */
export function InfectionOpsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<TabKey>('hai');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [haiRows, setHaiRows] = useState<Hai[]>([]);
  const [isolationRows, setIsolationRows] = useState<Isolation[]>([]);
  const [amrRows, setAmrRows] = useState<Amr[]>([]);
  const [bmwRows, setBmwRows] = useState<Bmw[]>([]);
  const [needleRows, setNeedleRows] = useState<NeedleStick[]>([]);
  const [auditRows, setAuditRows] = useState<Audit[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [haiForm, setHaiForm] = useState(emptyHai);
  const [isolationForm, setIsolationForm] = useState(emptyIsolation);
  const [amrForm, setAmrForm] = useState(emptyAmr);
  const [bmwForm, setBmwForm] = useState(emptyBmw);
  const [needleForm, setNeedleForm] = useState(emptyNeedle);
  const [auditForm, setAuditForm] = useState(emptyAudit);

  const load = useCallback(async () => {
    try {
      const [summaryView, haiList, isolationList, amrList, bmwList, needleList, auditList] = await Promise.all([
        apiFetch<Summary>('/infection-ops/summary').catch(() => null),
        apiFetch<Hai[]>('/infection-ops/hai').catch(() => [] as Hai[]),
        apiFetch<Isolation[]>('/infection-ops/isolation').catch(() => [] as Isolation[]),
        apiFetch<Amr[]>('/infection-ops/amr').catch(() => [] as Amr[]),
        apiFetch<Bmw[]>('/infection-ops/bmw').catch(() => [] as Bmw[]),
        apiFetch<NeedleStick[]>('/infection-ops/needle-stick').catch(() => [] as NeedleStick[]),
        apiFetch<Audit[]>('/infection-ops/disinfection-audits').catch(() => [] as Audit[]),
      ]);
      setSummary(summaryView ?? null);
      setHaiRows(haiList ?? []);
      setIsolationRows(isolationList ?? []);
      setAmrRows(amrList ?? []);
      setBmwRows(bmwList ?? []);
      setNeedleRows(needleList ?? []);
      setAuditRows(auditList ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load infection operations data');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  useRealtimeRefresh(['infectionops'], load);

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

  function saveHai() {
    if (!haiForm.patientId.trim()) return setError('Patient ID is required.');
    void mutate(
      '/infection-ops/hai',
      'POST',
      {
        patientId: haiForm.patientId.trim(),
        admissionId: haiForm.admissionId.trim() || undefined,
        infectionType: haiForm.infectionType,
        organism: haiForm.organism.trim() || undefined,
        specimenDate: haiForm.specimenDate || undefined,
        isolationRequired: bool(haiForm.isolationRequired),
        notes: haiForm.notes.trim() || undefined,
      },
      'HAI surveillance record saved',
      () => setHaiForm(emptyHai),
    );
  }

  function saveIsolation() {
    if (!isolationForm.patientId.trim()) return setError('Patient ID is required.');
    void mutate(
      '/infection-ops/isolation',
      'POST',
      {
        patientId: isolationForm.patientId.trim(),
        precautionType: isolationForm.precautionType,
        reason: isolationForm.reason.trim() || undefined,
        startDate: isolationForm.startDate || undefined,
        roomOrBed: isolationForm.roomOrBed.trim() || undefined,
        notes: isolationForm.notes.trim() || undefined,
      },
      'Isolation precaution saved',
      () => setIsolationForm(emptyIsolation),
    );
  }

  function saveAmr() {
    if (!amrForm.patientId.trim()) return setError('Patient ID is required.');
    if (!amrForm.antibioticName.trim()) return setError('Antibiotic name is required.');
    void mutate(
      '/infection-ops/amr',
      'POST',
      {
        patientId: amrForm.patientId.trim(),
        antibioticName: amrForm.antibioticName.trim(),
        indication: amrForm.indication.trim() || undefined,
        cultureSent: bool(amrForm.cultureSent),
        deEscalationPlanned: bool(amrForm.deEscalationPlanned),
        durationDays: num(amrForm.durationDays),
        notes: amrForm.notes.trim() || undefined,
      },
      'AMR stewardship record saved',
      () => setAmrForm(emptyAmr),
    );
  }

  function saveBmw() {
    if (!bmwForm.weightKg.trim()) return setError('Weight is required.');
    void mutate(
      '/infection-ops/bmw',
      'POST',
      {
        category: bmwForm.category,
        weightKg: num(bmwForm.weightKg),
        bagsCount: num(bmwForm.bagsCount),
        collectedAt: bmwForm.collectedAt || undefined,
        vendorName: bmwForm.vendorName.trim() || undefined,
        manifestNumber: bmwForm.manifestNumber.trim() || undefined,
        notes: bmwForm.notes.trim() || undefined,
      },
      'BMW record saved',
      () => setBmwForm(emptyBmw),
    );
  }

  function saveNeedle() {
    if (!needleForm.staffName.trim()) return setError('Staff name is required.');
    void mutate(
      '/infection-ops/needle-stick',
      'POST',
      {
        staffName: needleForm.staffName.trim(),
        department: needleForm.department.trim() || undefined,
        exposureDate: needleForm.exposureDate || undefined,
        sourcePatientId: needleForm.sourcePatientId.trim() || undefined,
        injuryType: needleForm.injuryType.trim() || undefined,
        pepStarted: bool(needleForm.pepStarted),
        followUpDate: needleForm.followUpDate || undefined,
        notes: needleForm.notes.trim() || undefined,
      },
      'Needle-stick exposure reported',
      () => setNeedleForm(emptyNeedle),
    );
  }

  function saveAudit() {
    if (!auditForm.area.trim()) return setError('Area is required.');
    let checklist: unknown;
    try {
      checklist = auditForm.checklist.trim() ? JSON.parse(auditForm.checklist) : undefined;
    } catch {
      return setError('Checklist must be valid JSON.');
    }
    void mutate(
      '/infection-ops/disinfection-audits',
      'POST',
      {
        area: auditForm.area.trim(),
        auditDate: auditForm.auditDate || undefined,
        score: num(auditForm.score),
        checklist,
        status: auditForm.status,
        correctiveAction: auditForm.correctiveAction.trim() || undefined,
        notes: auditForm.notes.trim() || undefined,
      },
      'Disinfection audit saved',
      () => setAuditForm(emptyAudit),
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Infection Control & AMR / BMW')}
        description={t('HAI surveillance, isolation, AMR stewardship, biomedical waste, needle-stick and disinfection audits.')}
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
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Confirmed HAI')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.confirmedHai ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Active isolations')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.activeIsolations ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Open AMR reviews')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.openAmrReviews ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('BMW weight total (kg)')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.bmwWeightTotal ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Open needle-stick')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.openNeedleStick ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Failed audits')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.failedAudits ?? 0}</div>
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

        {tab === 'hai' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record HAI surveillance')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={haiForm.patientId} onChange={(e) => setHaiForm({ ...haiForm, patientId: e.target.value })} />
                  <Input label={t('Admission ID')} value={haiForm.admissionId} onChange={(e) => setHaiForm({ ...haiForm, admissionId: e.target.value })} />
                  <Select label={t('Infection type')} value={haiForm.infectionType} onChange={(e) => setHaiForm({ ...haiForm, infectionType: e.target.value })}>
                    {HAI_TYPES.map((v) => <option key={v} value={v}>{v}</option>)}
                  </Select>
                  <Input label={t('Organism')} value={haiForm.organism} onChange={(e) => setHaiForm({ ...haiForm, organism: e.target.value })} />
                  <Input label={t('Specimen date')} type="date" value={haiForm.specimenDate} onChange={(e) => setHaiForm({ ...haiForm, specimenDate: e.target.value })} />
                  <Select label={t('Isolation required')} value={haiForm.isolationRequired} onChange={(e) => setHaiForm({ ...haiForm, isolationRequired: e.target.value })}>
                    <option value="false">{t('No')}</option>
                    <option value="true">{t('Yes')}</option>
                  </Select>
                  <Input label={t('Notes')} value={haiForm.notes} onChange={(e) => setHaiForm({ ...haiForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveHai}>{t('Save HAI')}</Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('HAI surveillance')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Type')}</TableHead>
                    <TableHead>{t('Organism')}</TableHead>
                    <TableHead>{t('Specimen date')}</TableHead>
                    <TableHead>{t('Isolation')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {haiRows.length === 0 ? (
                    <TableRow><TableCell colSpan={7}>{t('No HAI surveillance records.')}</TableCell></TableRow>
                  ) : null}
                  {haiRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.infectionType}</TableCell>
                      <TableCell>{row.organism ?? '-'}</TableCell>
                      <TableCell>{row.specimenDate}</TableCell>
                      <TableCell>{row.isolationRequired ? t('Required') : '-'}</TableCell>
                      <TableCell><Badge variant={statusTone(row.status)}>{row.status}</Badge></TableCell>
                      <TableCell>
                        <Can anyOf={WRITE_PERM}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status !== 'CONFIRMED' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/infection-ops/hai/${row.id}/status`, 'PATCH', { status: 'CONFIRMED' }, 'HAI confirmed')}>
                                {t('Confirm')}
                              </Button>
                            ) : null}
                            {row.status !== 'RULED_OUT' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/infection-ops/hai/${row.id}/status`, 'PATCH', { status: 'RULED_OUT' }, 'HAI ruled out')}>
                                {t('Rule out')}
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

        {tab === 'isolation' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Start isolation precaution')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={isolationForm.patientId} onChange={(e) => setIsolationForm({ ...isolationForm, patientId: e.target.value })} />
                  <Select label={t('Precaution type')} value={isolationForm.precautionType} onChange={(e) => setIsolationForm({ ...isolationForm, precautionType: e.target.value })}>
                    {PRECAUTION_TYPES.map((v) => <option key={v} value={v}>{v}</option>)}
                  </Select>
                  <Input label={t('Reason')} value={isolationForm.reason} onChange={(e) => setIsolationForm({ ...isolationForm, reason: e.target.value })} />
                  <Input label={t('Start date')} type="date" value={isolationForm.startDate} onChange={(e) => setIsolationForm({ ...isolationForm, startDate: e.target.value })} />
                  <Input label={t('Room or bed')} value={isolationForm.roomOrBed} onChange={(e) => setIsolationForm({ ...isolationForm, roomOrBed: e.target.value })} />
                  <Input label={t('Notes')} value={isolationForm.notes} onChange={(e) => setIsolationForm({ ...isolationForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveIsolation}>{t('Save isolation')}</Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Isolation precautions')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Type')}</TableHead>
                    <TableHead>{t('Reason')}</TableHead>
                    <TableHead>{t('Room / bed')}</TableHead>
                    <TableHead>{t('Start / end')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {isolationRows.length === 0 ? (
                    <TableRow><TableCell colSpan={7}>{t('No isolation precautions.')}</TableCell></TableRow>
                  ) : null}
                  {isolationRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.precautionType}</TableCell>
                      <TableCell>{row.reason ?? '-'}</TableCell>
                      <TableCell>{row.roomOrBed ?? '-'}</TableCell>
                      <TableCell>{row.startDate} / {row.endDate ?? '-'}</TableCell>
                      <TableCell><Badge variant={statusTone(row.status)}>{row.status}</Badge></TableCell>
                      <TableCell>
                        <Can anyOf={WRITE_PERM}>
                          {row.status === 'ACTIVE' ? (
                            <Button size="sm" disabled={busy} onClick={() => void mutate(`/infection-ops/isolation/${row.id}/status`, 'PATCH', { status: 'DISCONTINUED' }, 'Isolation discontinued')}>
                              {t('Discontinue')}
                            </Button>
                          ) : null}
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'amr' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record AMR stewardship review')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={amrForm.patientId} onChange={(e) => setAmrForm({ ...amrForm, patientId: e.target.value })} />
                  <Input label={t('Antibiotic name')} value={amrForm.antibioticName} onChange={(e) => setAmrForm({ ...amrForm, antibioticName: e.target.value })} />
                  <Input label={t('Indication')} value={amrForm.indication} onChange={(e) => setAmrForm({ ...amrForm, indication: e.target.value })} />
                  <Select label={t('Culture sent')} value={amrForm.cultureSent} onChange={(e) => setAmrForm({ ...amrForm, cultureSent: e.target.value })}>
                    <option value="false">{t('No')}</option>
                    <option value="true">{t('Yes')}</option>
                  </Select>
                  <Select label={t('De-escalation planned')} value={amrForm.deEscalationPlanned} onChange={(e) => setAmrForm({ ...amrForm, deEscalationPlanned: e.target.value })}>
                    <option value="false">{t('No')}</option>
                    <option value="true">{t('Yes')}</option>
                  </Select>
                  <Input label={t('Duration days')} type="number" value={amrForm.durationDays} onChange={(e) => setAmrForm({ ...amrForm, durationDays: e.target.value })} />
                  <Input label={t('Notes')} value={amrForm.notes} onChange={(e) => setAmrForm({ ...amrForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveAmr}>{t('Save AMR review')}</Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('AMR stewardship')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Antibiotic')}</TableHead>
                    <TableHead>{t('Indication')}</TableHead>
                    <TableHead>{t('Culture / de-escalation')}</TableHead>
                    <TableHead>{t('Duration days')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {amrRows.length === 0 ? (
                    <TableRow><TableCell colSpan={7}>{t('No AMR stewardship reviews.')}</TableCell></TableRow>
                  ) : null}
                  {amrRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.antibioticName}</TableCell>
                      <TableCell>{row.indication ?? '-'}</TableCell>
                      <TableCell>{row.cultureSent ? t('Yes') : t('No')} / {row.deEscalationPlanned ? t('Yes') : t('No')}</TableCell>
                      <TableCell>{row.durationDays ?? '-'}</TableCell>
                      <TableCell><Badge variant={statusTone(row.status)}>{row.status}</Badge></TableCell>
                      <TableCell>
                        <Can anyOf={WRITE_PERM}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status !== 'APPROVED' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/infection-ops/amr/${row.id}/status`, 'PATCH', { status: 'APPROVED' }, 'AMR review approved')}>
                                {t('Approve')}
                              </Button>
                            ) : null}
                            {row.status !== 'STOPPED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/infection-ops/amr/${row.id}/status`, 'PATCH', { status: 'STOPPED' }, 'AMR antibiotic stopped')}>
                                {t('Stop')}
                              </Button>
                            ) : null}
                            {row.status !== 'COMPLETED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/infection-ops/amr/${row.id}/status`, 'PATCH', { status: 'COMPLETED' }, 'AMR review completed')}>
                                {t('Complete')}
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

        {tab === 'bmw' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record biomedical waste')}</h2>
              <Can anyOf={BMW_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Select label={t('Category')} value={bmwForm.category} onChange={(e) => setBmwForm({ ...bmwForm, category: e.target.value })}>
                    {BMW_CATEGORIES.map((v) => <option key={v} value={v}>{v}</option>)}
                  </Select>
                  <Input label={t('Weight kg')} type="number" step="0.01" value={bmwForm.weightKg} onChange={(e) => setBmwForm({ ...bmwForm, weightKg: e.target.value })} />
                  <Input label={t('Bags count')} type="number" value={bmwForm.bagsCount} onChange={(e) => setBmwForm({ ...bmwForm, bagsCount: e.target.value })} />
                  <Input label={t('Collected date')} type="date" value={bmwForm.collectedAt} onChange={(e) => setBmwForm({ ...bmwForm, collectedAt: e.target.value })} />
                  <Input label={t('Vendor name')} value={bmwForm.vendorName} onChange={(e) => setBmwForm({ ...bmwForm, vendorName: e.target.value })} />
                  <Input label={t('Manifest number')} value={bmwForm.manifestNumber} onChange={(e) => setBmwForm({ ...bmwForm, manifestNumber: e.target.value })} />
                  <Input label={t('Notes')} value={bmwForm.notes} onChange={(e) => setBmwForm({ ...bmwForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveBmw}>{t('Save BMW record')}</Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Biomedical waste records')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Category')}</TableHead>
                    <TableHead>{t('Weight kg')}</TableHead>
                    <TableHead>{t('Bags')}</TableHead>
                    <TableHead>{t('Collected')}</TableHead>
                    <TableHead>{t('Vendor / manifest')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {bmwRows.length === 0 ? (
                    <TableRow><TableCell colSpan={7}>{t('No BMW records.')}</TableCell></TableRow>
                  ) : null}
                  {bmwRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.category}</TableCell>
                      <TableCell>{row.weightKg}</TableCell>
                      <TableCell>{row.bagsCount ?? '-'}</TableCell>
                      <TableCell>{row.collectedAt}</TableCell>
                      <TableCell>{[row.vendorName, row.manifestNumber].filter(Boolean).join(' / ') || '-'}</TableCell>
                      <TableCell><Badge variant={statusTone(row.status)}>{row.status}</Badge></TableCell>
                      <TableCell>
                        <Can anyOf={BMW_PERM}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status === 'COLLECTED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/infection-ops/bmw/${row.id}/status`, 'PATCH', { status: 'STORED' }, 'BMW stored')}>
                                {t('Store')}
                              </Button>
                            ) : null}
                            {row.status === 'COLLECTED' || row.status === 'STORED' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/infection-ops/bmw/${row.id}/status`, 'PATCH', { status: 'HANDED_OVER' }, 'BMW handed over')}>
                                {t('Hand over')}
                              </Button>
                            ) : null}
                            {row.status !== 'DISPOSED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/infection-ops/bmw/${row.id}/status`, 'PATCH', { status: 'DISPOSED' }, 'BMW disposed')}>
                                {t('Dispose')}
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

        {tab === 'needle' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Report needle-stick exposure')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Staff name')} value={needleForm.staffName} onChange={(e) => setNeedleForm({ ...needleForm, staffName: e.target.value })} />
                  <Input label={t('Department')} value={needleForm.department} onChange={(e) => setNeedleForm({ ...needleForm, department: e.target.value })} />
                  <Input label={t('Exposure date')} type="date" value={needleForm.exposureDate} onChange={(e) => setNeedleForm({ ...needleForm, exposureDate: e.target.value })} />
                  <Input label={t('Source patient ID')} value={needleForm.sourcePatientId} onChange={(e) => setNeedleForm({ ...needleForm, sourcePatientId: e.target.value })} />
                  <Input label={t('Injury type')} value={needleForm.injuryType} onChange={(e) => setNeedleForm({ ...needleForm, injuryType: e.target.value })} />
                  <Select label={t('PEP started')} value={needleForm.pepStarted} onChange={(e) => setNeedleForm({ ...needleForm, pepStarted: e.target.value })}>
                    <option value="false">{t('No')}</option>
                    <option value="true">{t('Yes')}</option>
                  </Select>
                  <Input label={t('Follow-up date')} type="date" value={needleForm.followUpDate} onChange={(e) => setNeedleForm({ ...needleForm, followUpDate: e.target.value })} />
                  <Input label={t('Notes')} value={needleForm.notes} onChange={(e) => setNeedleForm({ ...needleForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={saveNeedle}>{t('Report exposure')}</Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Needle-stick exposures')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Staff')}</TableHead>
                    <TableHead>{t('Department')}</TableHead>
                    <TableHead>{t('Exposure date')}</TableHead>
                    <TableHead>{t('Injury')}</TableHead>
                    <TableHead>{t('PEP')}</TableHead>
                    <TableHead>{t('Follow-up')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {needleRows.length === 0 ? (
                    <TableRow><TableCell colSpan={8}>{t('No needle-stick exposures.')}</TableCell></TableRow>
                  ) : null}
                  {needleRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.staffName}</TableCell>
                      <TableCell>{row.department ?? '-'}</TableCell>
                      <TableCell>{row.exposureDate}</TableCell>
                      <TableCell>{row.injuryType ?? '-'}</TableCell>
                      <TableCell>{row.pepStarted ? t('Started') : '-'}</TableCell>
                      <TableCell>{row.followUpDate ?? '-'}</TableCell>
                      <TableCell><Badge variant={statusTone(row.status)}>{row.status}</Badge></TableCell>
                      <TableCell>
                        <Can anyOf={WRITE_PERM}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status === 'REPORTED' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/infection-ops/needle-stick/${row.id}/status`, 'PATCH', { status: 'UNDER_FOLLOWUP' }, 'Exposure moved to follow-up')}>
                                {t('Follow up')}
                              </Button>
                            ) : null}
                            {row.status !== 'CLOSED' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/infection-ops/needle-stick/${row.id}/status`, 'PATCH', { status: 'CLOSED' }, 'Exposure closed')}>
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

        {tab === 'audits' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record disinfection audit')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Area')} value={auditForm.area} onChange={(e) => setAuditForm({ ...auditForm, area: e.target.value })} />
                  <Input label={t('Audit date')} type="date" value={auditForm.auditDate} onChange={(e) => setAuditForm({ ...auditForm, auditDate: e.target.value })} />
                  <Input label={t('Score')} type="number" step="0.1" value={auditForm.score} onChange={(e) => setAuditForm({ ...auditForm, score: e.target.value })} />
                  <Select label={t('Status')} value={auditForm.status} onChange={(e) => setAuditForm({ ...auditForm, status: e.target.value })}>
                    <option value="REVIEW">REVIEW</option>
                    <option value="PASS">PASS</option>
                    <option value="FAIL">FAIL</option>
                  </Select>
                  <Input label={t('Corrective action')} value={auditForm.correctiveAction} onChange={(e) => setAuditForm({ ...auditForm, correctiveAction: e.target.value })} />
                  <Input label={t('Notes')} value={auditForm.notes} onChange={(e) => setAuditForm({ ...auditForm, notes: e.target.value })} />
                  <div style={{ minWidth: 240 }}>
                    <Textarea label={t('Checklist (JSON)')} value={auditForm.checklist} onChange={(e) => setAuditForm({ ...auditForm, checklist: e.target.value })} />
                  </div>
                  <Button loading={busy} onClick={saveAudit}>{t('Save audit')}</Button>
                </div>
              </Can>
            </ContentPanel>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Disinfection audits')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Area')}</TableHead>
                    <TableHead>{t('Audit date')}</TableHead>
                    <TableHead>{t('Score')}</TableHead>
                    <TableHead>{t('Corrective action')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {auditRows.length === 0 ? (
                    <TableRow><TableCell colSpan={6}>{t('No disinfection audits.')}</TableCell></TableRow>
                  ) : null}
                  {auditRows.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.area}</TableCell>
                      <TableCell>{row.auditDate}</TableCell>
                      <TableCell>{row.score ?? '-'}</TableCell>
                      <TableCell>{row.correctiveAction ?? '-'}</TableCell>
                      <TableCell><Badge variant={statusTone(row.status)}>{row.status}</Badge></TableCell>
                      <TableCell>
                        <Can anyOf={WRITE_PERM}>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status !== 'PASS' ? (
                              <Button size="sm" disabled={busy} onClick={() => void mutate(`/infection-ops/disinfection-audits/${row.id}/status`, 'PATCH', { status: 'PASS' }, 'Audit marked pass')}>
                                {t('Mark pass')}
                              </Button>
                            ) : null}
                            {row.status !== 'FAIL' ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void mutate(`/infection-ops/disinfection-audits/${row.id}/status`, 'PATCH', { status: 'FAIL' }, 'Audit marked fail')}>
                                {t('Mark fail')}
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
