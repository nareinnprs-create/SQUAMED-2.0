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

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
type TabKey = 'pregnancy' | 'partogram' | 'deliveries' | 'mtp' | 'nicu';

const WRITE_PERM = 'maternityops:write:case';
const TABS: { key: TabKey; label: string }[] = [
  { key: 'pregnancy', label: 'High-risk pregnancy' },
  { key: 'partogram', label: 'Partogram' },
  { key: 'deliveries', label: 'Deliveries' },
  { key: 'mtp', label: 'MTP/PCPNDT' },
  { key: 'nicu', label: 'NICU/SNCU' },
];

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

interface Summary {
  activeHighRisk: number;
  deliveriesToday: number;
  mtpCount: number;
  nicuAdmitted: number;
}

interface Pregnancy {
  id: string;
  patientId: string;
  gravida: number | null;
  para: number | null;
  lmp: string | null;
  edd: string | null;
  riskFactors: unknown;
  riskLevel: string;
  status: string;
  notes: string | null;
}

interface Partogram {
  id: string;
  patientId: string;
  recordedAt: string | null;
  cervicalDilationCm: number | null;
  fetalHeartRate: number | null;
  contractionsPer10Min: number | null;
  membraneStatus: string | null;
  bpSystolic: number | null;
  bpDiastolic: number | null;
  temperature: number | null;
  urineOutput: number | null;
  notes: string | null;
}

interface Delivery {
  id: string;
  patientId: string;
  deliveryType: string;
  outcome: string;
  babySex: string | null;
  birthWeightKg: number | null;
  apgar1: number | null;
  apgar5: number | null;
  deliveredAt: string | null;
  bloodLossMl: number | null;
  placentaComplete: boolean;
  notes: string | null;
}

interface Mtp {
  id: string;
  patientId: string;
  mtpNumber: string;
  gestationWeeks: number | null;
  indication: string | null;
  method: string | null;
  consentRecorded: boolean;
  pcPndtCompliant: boolean;
  performedAt: string | null;
  performedBy: string | null;
  notes: string | null;
}

interface Nicu {
  id: string;
  patientId: string;
  birthWeightKg: number | null;
  gestationalAgeWeeks: number | null;
  nicuLevel: string;
  status: string;
  admittedAt: string | null;
  dischargedAt: string | null;
  kmcStarted: boolean;
  immunizationDueDate: string | null;
  notes: string | null;
}

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

const label = (v: string | null | undefined) => (v ? v.replace(/_/g, ' ') : '-');
const num = (v: string): number | undefined => (v.trim() === '' ? undefined : Number(v));
const iso = (v: string): string | undefined => (v ? new Date(v).toISOString() : undefined);
const dateText = (v: string | null | undefined) => (v ? new Date(v).toLocaleString() : '-');

const riskFactorsText = (value: unknown): string => {
  if (Array.isArray(value)) return value.join(', ');
  if (typeof value === 'string') return value;
  if (value && typeof value === 'object') return Object.values(value as Record<string, unknown>).join(', ');
  return '-';
};

const riskTone = (level: string): BadgeVariant =>
  level === 'CRITICAL' ? 'critical' : level === 'HIGH' ? 'warning' : 'success';

const emptyPregnancy = { patientId: '', gravida: '', para: '', lmp: '', edd: '', riskLevel: 'HIGH', riskFactors: '', notes: '' };
const emptyPartogram = {
  patientId: '',
  recordedAt: '',
  cervicalDilationCm: '',
  fetalHeartRate: '',
  contractionsPer10Min: '',
  membraneStatus: '',
  bpSystolic: '',
  bpDiastolic: '',
  temperature: '',
  urineOutput: '',
  notes: '',
};
const emptyDelivery = {
  patientId: '',
  deliveryType: 'NORMAL',
  outcome: 'LIVE_BIRTH',
  babySex: '',
  birthWeightKg: '',
  apgar1: '',
  apgar5: '',
  deliveredAt: '',
  bloodLossMl: '',
  placentaComplete: false,
  notes: '',
};
const emptyMtp = {
  patientId: '',
  mtpNumber: '',
  gestationWeeks: '',
  indication: '',
  method: '',
  consentRecorded: false,
  pcPndtCompliant: false,
  performedAt: '',
  performedBy: '',
  notes: '',
};
const emptyNicu = {
  patientId: '',
  birthWeightKg: '',
  gestationalAgeWeeks: '',
  nicuLevel: 'LEVEL_II',
  admittedAt: '',
  kmcStarted: false,
  immunizationDueDate: '',
  notes: '',
};

export function MaternityOpsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<TabKey>('pregnancy');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [pregnancies, setPregnancies] = useState<Pregnancy[]>([]);
  const [partograms, setPartograms] = useState<Partogram[]>([]);
  const [deliveries, setDeliveries] = useState<Delivery[]>([]);
  const [mtps, setMtps] = useState<Mtp[]>([]);
  const [nicus, setNicus] = useState<Nicu[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [sum, preg, parto, dels, mtpList, nicuList] = await Promise.all([
        apiFetch<Summary>('/maternity-ops/summary').catch(() => null),
        apiFetch<Pregnancy[]>('/maternity-ops/pregnancies').catch(() => [] as Pregnancy[]),
        apiFetch<Partogram[]>('/maternity-ops/partogram').catch(() => [] as Partogram[]),
        apiFetch<Delivery[]>('/maternity-ops/deliveries').catch(() => [] as Delivery[]),
        apiFetch<Mtp[]>('/maternity-ops/mtp').catch(() => [] as Mtp[]),
        apiFetch<Nicu[]>('/maternity-ops/nicu').catch(() => [] as Nicu[]),
      ]);
      setSummary(sum ?? null);
      setPregnancies(preg ?? []);
      setPartograms(parto ?? []);
      setDeliveries(dels ?? []);
      setMtps(mtpList ?? []);
      setNicus(nicuList ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load maternity operations');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  useRealtimeRefresh(['maternityops'], load);

  useEffect(() => {
    const ids = [
      ...new Set([
        ...pregnancies.map((r) => r.patientId),
        ...partograms.map((r) => r.patientId),
        ...deliveries.map((r) => r.patientId),
        ...mtps.map((r) => r.patientId),
        ...nicus.map((r) => r.patientId),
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
  }, [apiFetch, pregnancies, partograms, deliveries, mtps, nicus, names]);

  const patientLabel = (patientId: string) => names[patientId] ?? patientId.slice(0, 8);

  const run = async (action: () => Promise<unknown>, success: string, fallback: string) => {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await action();
      setNotice(success);
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : fallback);
      return false;
    } finally {
      setBusy(false);
    }
  };

  // --- High-risk pregnancy ---------------------------------------------------
  const [pregOpen, setPregOpen] = useState(false);
  const [pregForm, setPregForm] = useState(emptyPregnancy);

  async function createPregnancy() {
    if (!pregForm.patientId.trim()) return setError('Patient ID is required.');
    const ok = await run(
      () =>
        apiFetch('/maternity-ops/pregnancies', {
          method: 'POST',
          body: JSON.stringify({
            patientId: pregForm.patientId.trim(),
            gravida: num(pregForm.gravida),
            para: num(pregForm.para),
            lmp: pregForm.lmp || undefined,
            edd: pregForm.edd || undefined,
            riskLevel: pregForm.riskLevel,
            riskFactors: pregForm.riskFactors.trim()
              ? pregForm.riskFactors.split(',').map((entry) => entry.trim()).filter(Boolean)
              : undefined,
            notes: pregForm.notes.trim() || undefined,
          }),
        }),
      'High-risk pregnancy recorded',
      'Failed to record the high-risk pregnancy',
    );
    if (ok) {
      setPregOpen(false);
      setPregForm(emptyPregnancy);
    }
  }

  async function setPregnancyStatus(row: Pregnancy, status: string) {
    await run(
      () => apiFetch(`/maternity-ops/pregnancies/${row.id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }),
      `Pregnancy marked ${label(status)}`,
      'Failed to update the pregnancy status',
    );
  }

  // --- Partogram -------------------------------------------------------------
  const [partoOpen, setPartoOpen] = useState(false);
  const [partoForm, setPartoForm] = useState(emptyPartogram);

  async function createPartogram() {
    if (!partoForm.patientId.trim()) return setError('Patient ID is required.');
    const ok = await run(
      () =>
        apiFetch('/maternity-ops/partogram', {
          method: 'POST',
          body: JSON.stringify({
            patientId: partoForm.patientId.trim(),
            recordedAt: iso(partoForm.recordedAt),
            cervicalDilationCm: num(partoForm.cervicalDilationCm),
            fetalHeartRate: num(partoForm.fetalHeartRate),
            contractionsPer10Min: num(partoForm.contractionsPer10Min),
            membraneStatus: partoForm.membraneStatus.trim() || undefined,
            bpSystolic: num(partoForm.bpSystolic),
            bpDiastolic: num(partoForm.bpDiastolic),
            temperature: num(partoForm.temperature),
            urineOutput: num(partoForm.urineOutput),
            notes: partoForm.notes.trim() || undefined,
          }),
        }),
      'Partogram entry recorded',
      'Failed to record the partogram entry',
    );
    if (ok) {
      setPartoOpen(false);
      setPartoForm(emptyPartogram);
    }
  }

  // --- Delivery --------------------------------------------------------------
  const [delOpen, setDelOpen] = useState(false);
  const [delForm, setDelForm] = useState(emptyDelivery);

  async function createDelivery() {
    if (!delForm.patientId.trim()) return setError('Patient ID is required.');
    const ok = await run(
      () =>
        apiFetch('/maternity-ops/deliveries', {
          method: 'POST',
          body: JSON.stringify({
            patientId: delForm.patientId.trim(),
            deliveryType: delForm.deliveryType,
            outcome: delForm.outcome,
            babySex: delForm.babySex.trim() || undefined,
            birthWeightKg: num(delForm.birthWeightKg),
            apgar1: num(delForm.apgar1),
            apgar5: num(delForm.apgar5),
            deliveredAt: iso(delForm.deliveredAt),
            bloodLossMl: num(delForm.bloodLossMl),
            placentaComplete: delForm.placentaComplete,
            notes: delForm.notes.trim() || undefined,
          }),
        }),
      'Delivery recorded',
      'Failed to record the delivery',
    );
    if (ok) {
      setDelOpen(false);
      setDelForm(emptyDelivery);
    }
  }

  // --- MTP / PCPNDT ----------------------------------------------------------
  const [mtpOpen, setMtpOpen] = useState(false);
  const [mtpForm, setMtpForm] = useState(emptyMtp);

  async function createMtp() {
    if (!mtpForm.patientId.trim()) return setError('Patient ID is required.');
    const ok = await run(
      () =>
        apiFetch('/maternity-ops/mtp', {
          method: 'POST',
          body: JSON.stringify({
            patientId: mtpForm.patientId.trim(),
            mtpNumber: mtpForm.mtpNumber.trim() || undefined,
            gestationWeeks: num(mtpForm.gestationWeeks),
            indication: mtpForm.indication.trim() || undefined,
            method: mtpForm.method.trim() || undefined,
            consentRecorded: mtpForm.consentRecorded,
            pcPndtCompliant: mtpForm.pcPndtCompliant,
            performedAt: iso(mtpForm.performedAt),
            performedBy: mtpForm.performedBy.trim() || undefined,
            notes: mtpForm.notes.trim() || undefined,
          }),
        }),
      'MTP record saved',
      'Failed to save the MTP record',
    );
    if (ok) {
      setMtpOpen(false);
      setMtpForm(emptyMtp);
    }
  }

  // --- NICU / SNCU -----------------------------------------------------------
  const [nicuOpen, setNicuOpen] = useState(false);
  const [nicuForm, setNicuForm] = useState(emptyNicu);

  async function createNicu() {
    if (!nicuForm.patientId.trim()) return setError('Patient ID is required.');
    const ok = await run(
      () =>
        apiFetch('/maternity-ops/nicu', {
          method: 'POST',
          body: JSON.stringify({
            patientId: nicuForm.patientId.trim(),
            birthWeightKg: num(nicuForm.birthWeightKg),
            gestationalAgeWeeks: num(nicuForm.gestationalAgeWeeks),
            nicuLevel: nicuForm.nicuLevel,
            admittedAt: iso(nicuForm.admittedAt),
            kmcStarted: nicuForm.kmcStarted,
            immunizationDueDate: nicuForm.immunizationDueDate || undefined,
            notes: nicuForm.notes.trim() || undefined,
          }),
        }),
      'NICU admission recorded',
      'Failed to admit to NICU',
    );
    if (ok) {
      setNicuOpen(false);
      setNicuForm(emptyNicu);
    }
  }

  async function updateNicu(row: Nicu, status: string, kmcStarted?: boolean) {
    await run(
      () =>
        apiFetch(`/maternity-ops/nicu/${row.id}/status`, {
          method: 'PATCH',
          body: JSON.stringify({ status, kmcStarted }),
        }),
      `NICU ${label(status).toLowerCase()}`,
      'Failed to update the NICU admission',
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Maternity / L&D / NICU')}
        description={t('High-risk pregnancy, partogram, deliveries, MTP/PCPNDT register and NICU/SNCU operations.')}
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
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Active high-risk')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.activeHighRisk ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Deliveries today')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.deliveriesToday ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('MTP count')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.mtpCount ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('NICU admitted')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.nicuAdmitted ?? 0}</div>
          </ContentPanel>
        </div>

        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
          {TABS.map((entry) => (
            <Button key={entry.key} size="sm" variant={tab === entry.key ? 'primary' : 'outline'} onClick={() => setTab(entry.key)}>
              {t(entry.label)}
            </Button>
          ))}
        </div>

        {tab === 'pregnancy' ? (
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>{t('High-risk pregnancy register')}</h2>
              <Can anyOf={WRITE_PERM}>
                <Button
                  size="sm"
                  onClick={() => {
                    setPregForm(emptyPregnancy);
                    setPregOpen(true);
                  }}
                >
                  {t('New high-risk pregnancy')}
                </Button>
              </Can>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>G / P</TableHead>
                  <TableHead>{t('EDD')}</TableHead>
                  <TableHead>{t('Risk factors')}</TableHead>
                  <TableHead>{t('Risk level')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {pregnancies.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={7}>{t('No high-risk pregnancies recorded.')}</TableCell>
                  </TableRow>
                ) : null}
                {pregnancies.map((row) => (
                  <TableRow key={row.id}>
                    <TableCell>{patientLabel(row.patientId)}</TableCell>
                    <TableCell>
                      G{row.gravida ?? '-'} P{row.para ?? '-'}
                    </TableCell>
                    <TableCell>{row.edd ?? '-'}</TableCell>
                    <TableCell>{riskFactorsText(row.riskFactors)}</TableCell>
                    <TableCell>
                      <Badge variant={riskTone(row.riskLevel)}>{label(row.riskLevel)}</Badge>
                    </TableCell>
                    <TableCell>
                      <Badge variant={row.status === 'ACTIVE' ? 'warning' : 'success'}>{label(row.status)}</Badge>
                    </TableCell>
                    <TableCell>
                      {row.status === 'ACTIVE' ? (
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          <Can anyOf={WRITE_PERM}>
                            <Button size="sm" disabled={busy} onClick={() => void setPregnancyStatus(row, 'DELIVERED')}>
                              {t('Delivered')}
                            </Button>
                            <Button size="sm" variant="outline" disabled={busy} onClick={() => void setPregnancyStatus(row, 'CLOSED')}>
                              {t('Close')}
                            </Button>
                          </Can>
                        </div>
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

        {tab === 'partogram' ? (
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>{t('Partogram records')}</h2>
              <Can anyOf={WRITE_PERM}>
                <Button
                  size="sm"
                  onClick={() => {
                    setPartoForm(emptyPartogram);
                    setPartoOpen(true);
                  }}
                >
                  {t('Record partogram')}
                </Button>
              </Can>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Recorded at')}</TableHead>
                  <TableHead>{t('Dilation (cm)')}</TableHead>
                  <TableHead>FHR</TableHead>
                  <TableHead>{t('Contractions / 10 min')}</TableHead>
                  <TableHead>{t('Membranes')}</TableHead>
                  <TableHead>{t('BP')}</TableHead>
                  <TableHead>{t('Temp')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {partograms.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={8}>{t('No partogram entries recorded.')}</TableCell>
                  </TableRow>
                ) : null}
                {partograms.map((row) => (
                  <TableRow key={row.id}>
                    <TableCell>{patientLabel(row.patientId)}</TableCell>
                    <TableCell>{dateText(row.recordedAt)}</TableCell>
                    <TableCell>{row.cervicalDilationCm ?? '-'}</TableCell>
                    <TableCell>{row.fetalHeartRate ?? '-'}</TableCell>
                    <TableCell>{row.contractionsPer10Min ?? '-'}</TableCell>
                    <TableCell>{label(row.membraneStatus)}</TableCell>
                    <TableCell>
                      {row.bpSystolic ?? '-'}/{row.bpDiastolic ?? '-'}
                    </TableCell>
                    <TableCell>{row.temperature ?? '-'}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        ) : null}

        {tab === 'deliveries' ? (
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>{t('Delivery records')}</h2>
              <Can anyOf={WRITE_PERM}>
                <Button
                  size="sm"
                  onClick={() => {
                    setDelForm(emptyDelivery);
                    setDelOpen(true);
                  }}
                >
                  {t('Record delivery')}
                </Button>
              </Can>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Delivered at')}</TableHead>
                  <TableHead>{t('Type')}</TableHead>
                  <TableHead>{t('Outcome')}</TableHead>
                  <TableHead>{t('Baby')}</TableHead>
                  <TableHead>APGAR</TableHead>
                  <TableHead>{t('Blood loss (ml)')}</TableHead>
                  <TableHead>{t('Placenta')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {deliveries.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={8}>{t('No deliveries recorded.')}</TableCell>
                  </TableRow>
                ) : null}
                {deliveries.map((row) => (
                  <TableRow key={row.id}>
                    <TableCell>{patientLabel(row.patientId)}</TableCell>
                    <TableCell>{dateText(row.deliveredAt)}</TableCell>
                    <TableCell>
                      <Badge variant={row.deliveryType === 'CESAREAN' ? 'warning' : 'neutral'}>{label(row.deliveryType)}</Badge>
                    </TableCell>
                    <TableCell>
                      <Badge variant={row.outcome === 'LIVE_BIRTH' ? 'success' : 'critical'}>{label(row.outcome)}</Badge>
                    </TableCell>
                    <TableCell>
                      {[row.babySex, row.birthWeightKg != null ? `${row.birthWeightKg} kg` : null].filter(Boolean).join(' · ') || '-'}
                    </TableCell>
                    <TableCell>
                      {row.apgar1 ?? '-'} / {row.apgar5 ?? '-'}
                    </TableCell>
                    <TableCell>{row.bloodLossMl ?? '-'}</TableCell>
                    <TableCell>{row.placentaComplete ? t('Complete') : t('Incomplete')}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        ) : null}

        {tab === 'mtp' ? (
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>{t('MTP / PCPNDT register')}</h2>
              <Can anyOf={WRITE_PERM}>
                <Button
                  size="sm"
                  onClick={() => {
                    setMtpForm(emptyMtp);
                    setMtpOpen(true);
                  }}
                >
                  {t('Record MTP')}
                </Button>
              </Can>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('MTP number')}</TableHead>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Gestation (weeks)')}</TableHead>
                  <TableHead>{t('Indication')}</TableHead>
                  <TableHead>{t('Method')}</TableHead>
                  <TableHead>{t('Consent')}</TableHead>
                  <TableHead>PCPNDT</TableHead>
                  <TableHead>{t('Performed at')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {mtps.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={8}>{t('No MTP records recorded.')}</TableCell>
                  </TableRow>
                ) : null}
                {mtps.map((row) => (
                  <TableRow key={row.id}>
                    <TableCell>{row.mtpNumber}</TableCell>
                    <TableCell>{patientLabel(row.patientId)}</TableCell>
                    <TableCell>{row.gestationWeeks ?? '-'}</TableCell>
                    <TableCell>{row.indication ?? '-'}</TableCell>
                    <TableCell>{row.method ?? '-'}</TableCell>
                    <TableCell>
                      <Badge variant={row.consentRecorded ? 'success' : 'critical'}>
                        {row.consentRecorded ? t('Recorded') : t('Missing')}
                      </Badge>
                    </TableCell>
                    <TableCell>
                      <Badge variant={row.pcPndtCompliant ? 'success' : 'critical'}>
                        {row.pcPndtCompliant ? t('Compliant') : t('Non-compliant')}
                      </Badge>
                    </TableCell>
                    <TableCell>{dateText(row.performedAt)}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        ) : null}

        {tab === 'nicu' ? (
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>{t('NICU / SNCU admissions')}</h2>
              <Can anyOf={WRITE_PERM}>
                <Button
                  size="sm"
                  onClick={() => {
                    setNicuForm(emptyNicu);
                    setNicuOpen(true);
                  }}
                >
                  {t('Admit to NICU')}
                </Button>
              </Can>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Level')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Birth weight')}</TableHead>
                  <TableHead>{t('Gestation')}</TableHead>
                  <TableHead>KMC</TableHead>
                  <TableHead>{t('Admitted at')}</TableHead>
                  <TableHead>{t('Immunisation due')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {nicus.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={9}>{t('No NICU admissions recorded.')}</TableCell>
                  </TableRow>
                ) : null}
                {nicus.map((row) => (
                  <TableRow key={row.id}>
                    <TableCell>{patientLabel(row.patientId)}</TableCell>
                    <TableCell>
                      <Badge variant={row.nicuLevel === 'LEVEL_III' ? 'critical' : 'warning'}>{label(row.nicuLevel)}</Badge>
                    </TableCell>
                    <TableCell>
                      <Badge variant={row.status === 'ADMITTED' ? 'warning' : 'success'}>{label(row.status)}</Badge>
                    </TableCell>
                    <TableCell>{row.birthWeightKg != null ? `${row.birthWeightKg} kg` : '-'}</TableCell>
                    <TableCell>{row.gestationalAgeWeeks != null ? `${row.gestationalAgeWeeks} w` : '-'}</TableCell>
                    <TableCell>
                      <Badge variant={row.kmcStarted ? 'success' : 'neutral'}>{row.kmcStarted ? t('Started') : t('Not started')}</Badge>
                    </TableCell>
                    <TableCell>{dateText(row.admittedAt)}</TableCell>
                    <TableCell>{row.immunizationDueDate ?? '-'}</TableCell>
                    <TableCell>
                      {row.status === 'ADMITTED' ? (
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          <Can anyOf={WRITE_PERM}>
                            {!row.kmcStarted ? (
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateNicu(row, 'ADMITTED', true)}>
                                {t('Start KMC')}
                              </Button>
                            ) : null}
                            <Button size="sm" disabled={busy} onClick={() => void updateNicu(row, 'DISCHARGED')}>
                              {t('Discharge')}
                            </Button>
                            <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateNicu(row, 'TRANSFERRED')}>
                              {t('Transfer')}
                            </Button>
                          </Can>
                        </div>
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
      </Stack>

      <Modal
        open={pregOpen}
        onClose={() => setPregOpen(false)}
        title={t('New high-risk pregnancy')}
        footer={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => setPregOpen(false)}>
              {t('Close')}
            </Button>
            <Button loading={busy} disabled={!pregForm.patientId.trim()} onClick={() => void createPregnancy()}>
              {t('Save pregnancy')}
            </Button>
          </div>
        }
      >
        <Stack gap={10}>
          <Input label={t('Patient ID')} value={pregForm.patientId} onChange={(e) => setPregForm({ ...pregForm, patientId: e.target.value })} placeholder="Patient UUID" />
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: 8 }}>
            <Input label="Gravida" type="number" value={pregForm.gravida} onChange={(e) => setPregForm({ ...pregForm, gravida: e.target.value })} />
            <Input label="Para" type="number" value={pregForm.para} onChange={(e) => setPregForm({ ...pregForm, para: e.target.value })} />
            <Select label={t('Risk level')} value={pregForm.riskLevel} onChange={(e) => setPregForm({ ...pregForm, riskLevel: e.target.value })}>
              <option value="LOW">Low</option>
              <option value="HIGH">High</option>
              <option value="CRITICAL">Critical</option>
            </Select>
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <Input label="LMP" type="date" value={pregForm.lmp} onChange={(e) => setPregForm({ ...pregForm, lmp: e.target.value })} />
            <Input label="EDD" type="date" value={pregForm.edd} onChange={(e) => setPregForm({ ...pregForm, edd: e.target.value })} />
          </div>
          <Input
            label={t('Risk factors')}
            value={pregForm.riskFactors}
            onChange={(e) => setPregForm({ ...pregForm, riskFactors: e.target.value })}
            placeholder="PIH, previous caesarean, anaemia"
          />
          <Input label={t('Notes')} value={pregForm.notes} onChange={(e) => setPregForm({ ...pregForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={partoOpen}
        onClose={() => setPartoOpen(false)}
        title={t('Record partogram entry')}
        footer={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => setPartoOpen(false)}>
              {t('Close')}
            </Button>
            <Button loading={busy} disabled={!partoForm.patientId.trim()} onClick={() => void createPartogram()}>
              {t('Save partogram')}
            </Button>
          </div>
        }
      >
        <Stack gap={10}>
          <Input label={t('Patient ID')} value={partoForm.patientId} onChange={(e) => setPartoForm({ ...partoForm, patientId: e.target.value })} placeholder="Patient UUID" />
          <Input label={t('Recorded at')} type="datetime-local" value={partoForm.recordedAt} onChange={(e) => setPartoForm({ ...partoForm, recordedAt: e.target.value })} />
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: 8 }}>
            <Input label={t('Dilation (cm)')} type="number" step="0.5" value={partoForm.cervicalDilationCm} onChange={(e) => setPartoForm({ ...partoForm, cervicalDilationCm: e.target.value })} />
            <Input label="Fetal heart rate" type="number" value={partoForm.fetalHeartRate} onChange={(e) => setPartoForm({ ...partoForm, fetalHeartRate: e.target.value })} />
            <Input label="Contractions / 10 min" type="number" value={partoForm.contractionsPer10Min} onChange={(e) => setPartoForm({ ...partoForm, contractionsPer10Min: e.target.value })} />
            <Input label="Membrane status" value={partoForm.membraneStatus} onChange={(e) => setPartoForm({ ...partoForm, membraneStatus: e.target.value })} placeholder="Intact / ruptured" />
            <Input label="BP systolic" type="number" value={partoForm.bpSystolic} onChange={(e) => setPartoForm({ ...partoForm, bpSystolic: e.target.value })} />
            <Input label="BP diastolic" type="number" value={partoForm.bpDiastolic} onChange={(e) => setPartoForm({ ...partoForm, bpDiastolic: e.target.value })} />
            <Input label="Temperature" type="number" step="0.1" value={partoForm.temperature} onChange={(e) => setPartoForm({ ...partoForm, temperature: e.target.value })} />
            <Input label="Urine output (ml)" type="number" value={partoForm.urineOutput} onChange={(e) => setPartoForm({ ...partoForm, urineOutput: e.target.value })} />
          </div>
          <Input label={t('Notes')} value={partoForm.notes} onChange={(e) => setPartoForm({ ...partoForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={delOpen}
        onClose={() => setDelOpen(false)}
        title={t('Record delivery')}
        footer={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => setDelOpen(false)}>
              {t('Close')}
            </Button>
            <Button loading={busy} disabled={!delForm.patientId.trim()} onClick={() => void createDelivery()}>
              {t('Save delivery')}
            </Button>
          </div>
        }
      >
        <Stack gap={10}>
          <Input label={t('Patient ID')} value={delForm.patientId} onChange={(e) => setDelForm({ ...delForm, patientId: e.target.value })} placeholder="Patient UUID" />
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <Select label={t('Delivery type')} value={delForm.deliveryType} onChange={(e) => setDelForm({ ...delForm, deliveryType: e.target.value })}>
              <option value="NORMAL">Normal</option>
              <option value="ASSISTED">Assisted</option>
              <option value="CESAREAN">Cesarean</option>
              <option value="OTHER">Other</option>
            </Select>
            <Select label={t('Outcome')} value={delForm.outcome} onChange={(e) => setDelForm({ ...delForm, outcome: e.target.value })}>
              <option value="LIVE_BIRTH">Live birth</option>
              <option value="STILL_BIRTH">Still birth</option>
              <option value="MATERNAL_DEATH">Maternal death</option>
            </Select>
            <Select label="Baby sex" value={delForm.babySex} onChange={(e) => setDelForm({ ...delForm, babySex: e.target.value })}>
              <option value="">Not recorded</option>
              <option value="MALE">Male</option>
              <option value="FEMALE">Female</option>
              <option value="OTHER">Other</option>
            </Select>
            <Input label="Birth weight (kg)" type="number" step="0.01" value={delForm.birthWeightKg} onChange={(e) => setDelForm({ ...delForm, birthWeightKg: e.target.value })} />
            <Input label="APGAR 1 min" type="number" value={delForm.apgar1} onChange={(e) => setDelForm({ ...delForm, apgar1: e.target.value })} />
            <Input label="APGAR 5 min" type="number" value={delForm.apgar5} onChange={(e) => setDelForm({ ...delForm, apgar5: e.target.value })} />
            <Input label="Delivered at" type="datetime-local" value={delForm.deliveredAt} onChange={(e) => setDelForm({ ...delForm, deliveredAt: e.target.value })} />
            <Input label="Blood loss (ml)" type="number" value={delForm.bloodLossMl} onChange={(e) => setDelForm({ ...delForm, bloodLossMl: e.target.value })} />
          </div>
          <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
            <input type="checkbox" checked={delForm.placentaComplete} onChange={(e) => setDelForm({ ...delForm, placentaComplete: e.target.checked })} />
            {t('Placenta complete')}
          </label>
          <Input label={t('Notes')} value={delForm.notes} onChange={(e) => setDelForm({ ...delForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={mtpOpen}
        onClose={() => setMtpOpen(false)}
        title={t('Record MTP')}
        footer={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => setMtpOpen(false)}>
              {t('Close')}
            </Button>
            <Button loading={busy} disabled={!mtpForm.patientId.trim()} onClick={() => void createMtp()}>
              {t('Save MTP')}
            </Button>
          </div>
        }
      >
        <Stack gap={10}>
          <Input label={t('Patient ID')} value={mtpForm.patientId} onChange={(e) => setMtpForm({ ...mtpForm, patientId: e.target.value })} placeholder="Patient UUID" />
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <Input label="MTP number" value={mtpForm.mtpNumber} onChange={(e) => setMtpForm({ ...mtpForm, mtpNumber: e.target.value })} placeholder="Auto-generated if blank" />
            <Input label="Gestation (weeks)" type="number" step="0.1" value={mtpForm.gestationWeeks} onChange={(e) => setMtpForm({ ...mtpForm, gestationWeeks: e.target.value })} />
            <Input label="Method" value={mtpForm.method} onChange={(e) => setMtpForm({ ...mtpForm, method: e.target.value })} placeholder="Medical / surgical" />
            <Input label="Performed by" value={mtpForm.performedBy} onChange={(e) => setMtpForm({ ...mtpForm, performedBy: e.target.value })} />
            <Input label="Performed at" type="datetime-local" value={mtpForm.performedAt} onChange={(e) => setMtpForm({ ...mtpForm, performedAt: e.target.value })} />
          </div>
          <Input label="Indication" value={mtpForm.indication} onChange={(e) => setMtpForm({ ...mtpForm, indication: e.target.value })} />
          <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
            <input type="checkbox" checked={mtpForm.consentRecorded} onChange={(e) => setMtpForm({ ...mtpForm, consentRecorded: e.target.checked })} />
            {t('Consent recorded')}
          </label>
          <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
            <input type="checkbox" checked={mtpForm.pcPndtCompliant} onChange={(e) => setMtpForm({ ...mtpForm, pcPndtCompliant: e.target.checked })} />
            {t('PCPNDT compliant')}
          </label>
          <Input label={t('Notes')} value={mtpForm.notes} onChange={(e) => setMtpForm({ ...mtpForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={nicuOpen}
        onClose={() => setNicuOpen(false)}
        title={t('Admit to NICU / SNCU')}
        footer={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => setNicuOpen(false)}>
              {t('Close')}
            </Button>
            <Button loading={busy} disabled={!nicuForm.patientId.trim()} onClick={() => void createNicu()}>
              {t('Save admission')}
            </Button>
          </div>
        }
      >
        <Stack gap={10}>
          <Input label={t('Patient ID')} value={nicuForm.patientId} onChange={(e) => setNicuForm({ ...nicuForm, patientId: e.target.value })} placeholder="Baby patient UUID" />
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <Input label="Birth weight (kg)" type="number" step="0.01" value={nicuForm.birthWeightKg} onChange={(e) => setNicuForm({ ...nicuForm, birthWeightKg: e.target.value })} />
            <Input label="Gestational age (weeks)" type="number" step="0.1" value={nicuForm.gestationalAgeWeeks} onChange={(e) => setNicuForm({ ...nicuForm, gestationalAgeWeeks: e.target.value })} />
            <Select label="NICU level" value={nicuForm.nicuLevel} onChange={(e) => setNicuForm({ ...nicuForm, nicuLevel: e.target.value })}>
              <option value="LEVEL_II">Level II (SNCU)</option>
              <option value="LEVEL_III">Level III (NICU)</option>
            </Select>
            <Input label="Admitted at" type="datetime-local" value={nicuForm.admittedAt} onChange={(e) => setNicuForm({ ...nicuForm, admittedAt: e.target.value })} />
            <Input label="Immunisation due date" type="date" value={nicuForm.immunizationDueDate} onChange={(e) => setNicuForm({ ...nicuForm, immunizationDueDate: e.target.value })} />
          </div>
          <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
            <input type="checkbox" checked={nicuForm.kmcStarted} onChange={(e) => setNicuForm({ ...nicuForm, kmcStarted: e.target.checked })} />
            {t('KMC started')}
          </label>
          <Input label={t('Notes')} value={nicuForm.notes} onChange={(e) => setNicuForm({ ...nicuForm, notes: e.target.value })} />
        </Stack>
      </Modal>
    </div>
  );
}
