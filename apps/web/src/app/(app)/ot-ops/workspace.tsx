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
type TabKey = 'preop' | 'anesthesia' | 'implants' | 'recovery' | 'cssd';

interface Summary {
  pendingPreopChecklists: number;
  anesthesiaInProgress: number;
  unbilledImplants: number;
  inRecovery: number;
  cssdInProgress: number;
  cssdQuarantined: number;
}

interface Checklist {
  id: string;
  patientId: string;
  surgeryId: string | null;
  checklistItems: unknown;
  status: string;
  completedAt: string | null;
  notes: string | null;
}

interface Anesthesia {
  id: string;
  patientId: string;
  surgeryId: string | null;
  anesthesiaType: string;
  asaGrade: string | null;
  preopHr: number | null;
  preopBpSys: number | null;
  preopBpDia: number | null;
  inductionAgents: unknown;
  airway: string | null;
  estimatedBloodLossMl: number | null;
  fluidsMl: number | null;
  urineOutputMl: number | null;
  status: string;
  startedAt: string;
  completedAt: string | null;
  notes: string | null;
}

interface Implant {
  id: string;
  patientId: string;
  surgeryId: string | null;
  itemCode: string | null;
  itemName: string;
  batchNumber: string | null;
  serialNumber: string | null;
  quantity: number;
  unitPriceInr: number;
  gstRate: number;
  billed: boolean;
  chargeId: string | null;
  usedAt: string;
  notes: string | null;
}

interface Recovery {
  id: string;
  patientId: string;
  surgeryId: string | null;
  aldreteScore: number | null;
  bpSystolic: number | null;
  bpDiastolic: number | null;
  heartRate: number | null;
  spo2: number | null;
  painScore: number | null;
  status: string;
  admittedAt: string;
  dischargedAt: string | null;
  notes: string | null;
}

interface CssdCycle {
  id: string;
  cycleNumber: string;
  loadType: string;
  items: unknown;
  sterilizer: string | null;
  cycleStartedAt: string;
  cycleCompletedAt: string | null;
  biologicalIndicator: string;
  status: string;
  releasedBy: string | null;
  notes: string | null;
}

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

const TABS: { key: TabKey; label: string }[] = [
  { key: 'preop', label: 'Pre-op checklist' },
  { key: 'anesthesia', label: 'Anesthesia' },
  { key: 'implants', label: 'Implants' },
  { key: 'recovery', label: 'Recovery' },
  { key: 'cssd', label: 'CSSD' },
];

const CASE_WRITE = 'otops:write:case';
const CSSD_WRITE = 'otops:manage:cssd';

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

const num = (value: string) => (value.trim() ? Number(value) : undefined);

const parseList = (value: string) =>
  value
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean);

function itemsLabel(items: unknown): string {
  if (Array.isArray(items)) {
    return (
      items
        .map((item) => (typeof item === 'string' ? item : JSON.stringify(item)))
        .join(', ') || '-'
    );
  }
  if (typeof items === 'string') return items;
  return '-';
}

function statusTone(status: string): BadgeVariant {
  if (['COMPLETED', 'DISCHARGED', 'RELEASED', 'PASS'].includes(status)) return 'success';
  if (['QUARANTINED', 'FAIL'].includes(status)) return 'critical';
  if (['IN_PROGRESS', 'IN_RECOVERY', 'PENDING', 'TRANSFERRED'].includes(status)) return 'warning';
  return 'neutral';
}

const emptyChecklist = { patientId: '', surgeryId: '', items: '', notes: '' };
const emptyAnesthesia = {
  patientId: '',
  surgeryId: '',
  anesthesiaType: 'GENERAL',
  asaGrade: '',
  preopHr: '',
  preopBpSys: '',
  preopBpDia: '',
  inductionAgents: '',
  airway: '',
  estimatedBloodLossMl: '',
  fluidsMl: '',
  urineOutputMl: '',
  notes: '',
};
const emptyImplant = {
  patientId: '',
  surgeryId: '',
  itemCode: '',
  itemName: '',
  batchNumber: '',
  serialNumber: '',
  quantity: '1',
  unitPriceInr: '',
  gstRate: '5',
  notes: '',
};
const emptyRecovery = {
  patientId: '',
  surgeryId: '',
  aldreteScore: '',
  bpSystolic: '',
  bpDiastolic: '',
  heartRate: '',
  spo2: '',
  painScore: '',
  notes: '',
};
const emptyCssd = { cycleNumber: '', loadType: '', items: '', sterilizer: '', notes: '' };

/** OT / Anesthesia / CSSD depth: pre-op checklists, anesthesia, implants billing, recovery and CSSD cycles. */
export function OtOpsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<TabKey>('preop');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [checklists, setChecklists] = useState<Checklist[]>([]);
  const [anesthesia, setAnesthesia] = useState<Anesthesia[]>([]);
  const [implants, setImplants] = useState<Implant[]>([]);
  const [recoveries, setRecoveries] = useState<Recovery[]>([]);
  const [cycles, setCycles] = useState<CssdCycle[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [checklistForm, setChecklistForm] = useState(emptyChecklist);
  const [anesthesiaForm, setAnesthesiaForm] = useState(emptyAnesthesia);
  const [implantForm, setImplantForm] = useState(emptyImplant);
  const [recoveryForm, setRecoveryForm] = useState(emptyRecovery);
  const [cssdForm, setCssdForm] = useState(emptyCssd);

  const load = useCallback(async () => {
    try {
      const [summaryView, checklistList, anesthesiaList, implantList, recoveryList, cssdList] = await Promise.all([
        apiFetch<Summary>('/ot-ops/summary').catch(() => null),
        apiFetch<Checklist[]>('/ot-ops/checklists').catch(() => [] as Checklist[]),
        apiFetch<Anesthesia[]>('/ot-ops/anesthesia').catch(() => [] as Anesthesia[]),
        apiFetch<Implant[]>('/ot-ops/implants').catch(() => [] as Implant[]),
        apiFetch<Recovery[]>('/ot-ops/recovery').catch(() => [] as Recovery[]),
        apiFetch<CssdCycle[]>('/ot-ops/cssd').catch(() => [] as CssdCycle[]),
      ]);
      setSummary(summaryView ?? null);
      setChecklists(checklistList ?? []);
      setAnesthesia(anesthesiaList ?? []);
      setImplants(implantList ?? []);
      setRecoveries(recoveryList ?? []);
      setCycles(cssdList ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load OT operations data');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  useRealtimeRefresh(['otops'], load);

  useEffect(() => {
    const ids = [
      ...new Set([
        ...checklists.map((r) => r.patientId),
        ...anesthesia.map((r) => r.patientId),
        ...implants.map((r) => r.patientId),
        ...recoveries.map((r) => r.patientId),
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
  }, [apiFetch, checklists, anesthesia, implants, recoveries, names]);

  const patientLabel = (patientId: string | null) => (patientId ? names[patientId] ?? patientId.slice(0, 8) : '-');

  async function run(action: () => Promise<void>, success: string, failure: string) {
    setBusy(true);
    setError(null);
    try {
      await action();
      setNotice(success);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : failure);
    } finally {
      setBusy(false);
    }
  }

  async function saveChecklist() {
    if (!checklistForm.patientId.trim()) return setError('Patient ID is required.');
    await run(
      async () => {
        await apiFetch('/ot-ops/checklists', {
          method: 'POST',
          body: JSON.stringify({
            patientId: checklistForm.patientId.trim(),
            surgeryId: checklistForm.surgeryId.trim() || undefined,
            checklistItems: parseList(checklistForm.items),
            notes: checklistForm.notes.trim() || undefined,
          }),
        });
        setChecklistForm(emptyChecklist);
      },
      'Pre-op checklist created',
      'Failed to create the checklist',
    );
  }

  async function completeChecklist(row: Checklist) {
    await run(
      () => apiFetch(`/ot-ops/checklists/${row.id}/complete`, { method: 'PATCH', body: '{}' }),
      'Pre-op checklist completed',
      'Failed to complete the checklist',
    );
  }

  async function saveAnesthesia() {
    if (!anesthesiaForm.patientId.trim()) return setError('Patient ID is required.');
    await run(
      async () => {
        await apiFetch('/ot-ops/anesthesia', {
          method: 'POST',
          body: JSON.stringify({
            patientId: anesthesiaForm.patientId.trim(),
            surgeryId: anesthesiaForm.surgeryId.trim() || undefined,
            anesthesiaType: anesthesiaForm.anesthesiaType,
            asaGrade: anesthesiaForm.asaGrade.trim() || undefined,
            preopHr: num(anesthesiaForm.preopHr),
            preopBpSys: num(anesthesiaForm.preopBpSys),
            preopBpDia: num(anesthesiaForm.preopBpDia),
            inductionAgents: parseList(anesthesiaForm.inductionAgents),
            airway: anesthesiaForm.airway.trim() || undefined,
            estimatedBloodLossMl: num(anesthesiaForm.estimatedBloodLossMl),
            fluidsMl: num(anesthesiaForm.fluidsMl),
            urineOutputMl: num(anesthesiaForm.urineOutputMl),
            notes: anesthesiaForm.notes.trim() || undefined,
          }),
        });
        setAnesthesiaForm(emptyAnesthesia);
      },
      'Anesthesia record started',
      'Failed to start the anesthesia record',
    );
  }

  async function completeAnesthesia(row: Anesthesia) {
    await run(
      () =>
        apiFetch(`/ot-ops/anesthesia/${row.id}/status`, {
          method: 'PATCH',
          body: JSON.stringify({ status: 'COMPLETED' }),
        }),
      'Anesthesia record completed',
      'Failed to complete the anesthesia record',
    );
  }

  async function saveImplant() {
    if (!implantForm.patientId.trim() || !implantForm.itemName.trim() || !implantForm.unitPriceInr.trim()) {
      return setError('Patient ID, item name and unit price are required.');
    }
    await run(
      async () => {
        await apiFetch('/ot-ops/implants', {
          method: 'POST',
          body: JSON.stringify({
            patientId: implantForm.patientId.trim(),
            surgeryId: implantForm.surgeryId.trim() || undefined,
            itemCode: implantForm.itemCode.trim() || undefined,
            itemName: implantForm.itemName.trim(),
            batchNumber: implantForm.batchNumber.trim() || undefined,
            serialNumber: implantForm.serialNumber.trim() || undefined,
            quantity: num(implantForm.quantity) ?? 1,
            unitPriceInr: num(implantForm.unitPriceInr),
            gstRate: num(implantForm.gstRate) ?? 0,
            notes: implantForm.notes.trim() || undefined,
          }),
        });
        setImplantForm(emptyImplant);
      },
      'Implant use recorded',
      'Failed to record the implant',
    );
  }

  async function billImplant(row: Implant) {
    await run(
      () => apiFetch(`/ot-ops/implants/${row.id}/bill`, { method: 'POST', body: '{}' }),
      `${row.itemName} billed`,
      'Failed to bill the implant',
    );
  }

  async function saveRecovery() {
    if (!recoveryForm.patientId.trim()) return setError('Patient ID is required.');
    await run(
      async () => {
        await apiFetch('/ot-ops/recovery', {
          method: 'POST',
          body: JSON.stringify({
            patientId: recoveryForm.patientId.trim(),
            surgeryId: recoveryForm.surgeryId.trim() || undefined,
            aldreteScore: num(recoveryForm.aldreteScore),
            bpSystolic: num(recoveryForm.bpSystolic),
            bpDiastolic: num(recoveryForm.bpDiastolic),
            heartRate: num(recoveryForm.heartRate),
            spo2: num(recoveryForm.spo2),
            painScore: num(recoveryForm.painScore),
            notes: recoveryForm.notes.trim() || undefined,
          }),
        });
        setRecoveryForm(emptyRecovery);
      },
      'Recovery record created',
      'Failed to create the recovery record',
    );
  }

  async function updateRecoveryStatus(row: Recovery, status: string) {
    await run(
      () =>
        apiFetch(`/ot-ops/recovery/${row.id}/status`, {
          method: 'PATCH',
          body: JSON.stringify({ status }),
        }),
      `Recovery marked ${status}`,
      'Failed to update the recovery status',
    );
  }

  async function saveCssd() {
    if (!cssdForm.cycleNumber.trim() || !cssdForm.loadType.trim()) {
      return setError('Cycle number and load type are required.');
    }
    await run(
      async () => {
        await apiFetch('/ot-ops/cssd', {
          method: 'POST',
          body: JSON.stringify({
            cycleNumber: cssdForm.cycleNumber.trim(),
            loadType: cssdForm.loadType.trim(),
            items: parseList(cssdForm.items),
            sterilizer: cssdForm.sterilizer.trim() || undefined,
            notes: cssdForm.notes.trim() || undefined,
          }),
        });
        setCssdForm(emptyCssd);
      },
      'CSSD cycle started',
      'Failed to start the CSSD cycle',
    );
  }

  async function updateCssdStatus(row: CssdCycle, status: string, biologicalIndicator?: string) {
    await run(
      () =>
        apiFetch(`/ot-ops/cssd/${row.id}/status`, {
          method: 'PATCH',
          body: JSON.stringify({
            status,
            biologicalIndicator,
          }),
        }),
      `CSSD cycle ${row.cycleNumber} marked ${status}`,
      'Failed to update the CSSD cycle',
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('OT & CSSD')}
        description={t('Pre-op checklists, anesthesia records, implant billing, recovery and CSSD cycles.')}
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
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Pending pre-op')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.pendingPreopChecklists ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Anesthesia in progress')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.anesthesiaInProgress ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Unbilled implants')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.unbilledImplants ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('In recovery')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.inRecovery ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('CSSD in progress')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.cssdInProgress ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('CSSD quarantined')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.cssdQuarantined ?? 0}</div>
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

        {tab === 'preop' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Create pre-op checklist')}</h2>
              <Can anyOf={CASE_WRITE}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={checklistForm.patientId} onChange={(e) => setChecklistForm({ ...checklistForm, patientId: e.target.value })} />
                  <Input label={t('Surgery ID')} value={checklistForm.surgeryId} onChange={(e) => setChecklistForm({ ...checklistForm, surgeryId: e.target.value })} />
                  <Input label={t('Checklist items')} value={checklistForm.items} onChange={(e) => setChecklistForm({ ...checklistForm, items: e.target.value })} placeholder="Consent, NPO, Allergies" />
                  <Input label={t('Notes')} value={checklistForm.notes} onChange={(e) => setChecklistForm({ ...checklistForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveChecklist()}>
                    {t('Save checklist')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Pre-op checklists')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Surgery')}</TableHead>
                    <TableHead>{t('Items')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead>{t('Completed')}</TableHead>
                    <TableHead>{t('Notes')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {checklists.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No pre-op checklists.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {checklists.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{patientLabel(row.patientId)}</TableCell>
                      <TableCell>{row.surgeryId ?? '-'}</TableCell>
                      <TableCell>{itemsLabel(row.checklistItems)}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>{row.completedAt ? new Date(row.completedAt).toLocaleString() : '-'}</TableCell>
                      <TableCell>{row.notes ?? '-'}</TableCell>
                      <TableCell>
                        {row.status === 'PENDING' ? (
                          <Can anyOf={CASE_WRITE}>
                            <Button size="sm" disabled={busy} onClick={() => void completeChecklist(row)}>
                              {t('Complete')}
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

        {tab === 'anesthesia' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Start anesthesia record')}</h2>
              <Can anyOf={CASE_WRITE}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={anesthesiaForm.patientId} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, patientId: e.target.value })} />
                  <Input label={t('Surgery ID')} value={anesthesiaForm.surgeryId} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, surgeryId: e.target.value })} />
                  <Select label={t('Anesthesia type')} value={anesthesiaForm.anesthesiaType} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, anesthesiaType: e.target.value })}>
                    <option value="GENERAL">{t('General')}</option>
                    <option value="SPINAL">{t('Spinal')}</option>
                    <option value="EPIDURAL">{t('Epidural')}</option>
                    <option value="LOCAL">{t('Local')}</option>
                    <option value="SEDATION">{t('Sedation')}</option>
                  </Select>
                  <Input label={t('ASA grade')} value={anesthesiaForm.asaGrade} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, asaGrade: e.target.value })} />
                  <Input label={t('Preop HR')} type="number" value={anesthesiaForm.preopHr} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, preopHr: e.target.value })} />
                  <Input label={t('Preop BP sys')} type="number" value={anesthesiaForm.preopBpSys} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, preopBpSys: e.target.value })} />
                  <Input label={t('Preop BP dia')} type="number" value={anesthesiaForm.preopBpDia} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, preopBpDia: e.target.value })} />
                  <Input label={t('Induction agents')} value={anesthesiaForm.inductionAgents} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, inductionAgents: e.target.value })} placeholder="Propofol, Fentanyl" />
                  <Input label={t('Airway')} value={anesthesiaForm.airway} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, airway: e.target.value })} />
                  <Input label={t('Blood loss ml')} type="number" value={anesthesiaForm.estimatedBloodLossMl} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, estimatedBloodLossMl: e.target.value })} />
                  <Input label={t('Fluids ml')} type="number" value={anesthesiaForm.fluidsMl} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, fluidsMl: e.target.value })} />
                  <Input label={t('Urine output ml')} type="number" value={anesthesiaForm.urineOutputMl} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, urineOutputMl: e.target.value })} />
                  <Input label={t('Notes')} value={anesthesiaForm.notes} onChange={(e) => setAnesthesiaForm({ ...anesthesiaForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveAnesthesia()}>
                    {t('Save anesthesia')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Anesthesia records')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Type')}</TableHead>
                    <TableHead>{t('ASA')}</TableHead>
                    <TableHead>{t('Preop HR / BP')}</TableHead>
                    <TableHead>{t('Agents / Airway')}</TableHead>
                    <TableHead>{t('Blood loss / fluids / urine')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {anesthesia.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={8}>{t('No anesthesia records.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {anesthesia.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{patientLabel(row.patientId)}</TableCell>
                      <TableCell>{row.anesthesiaType}</TableCell>
                      <TableCell>{row.asaGrade ?? '-'}</TableCell>
                      <TableCell>
                        {row.preopHr ?? '-'} / {row.preopBpSys ?? '-'}/{row.preopBpDia ?? '-'}
                      </TableCell>
                      <TableCell>
                        {itemsLabel(row.inductionAgents)} / {row.airway ?? '-'}
                      </TableCell>
                      <TableCell>
                        {row.estimatedBloodLossMl ?? '-'} / {row.fluidsMl ?? '-'} / {row.urineOutputMl ?? '-'}
                      </TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        {row.status === 'IN_PROGRESS' ? (
                          <Can anyOf={CASE_WRITE}>
                            <Button size="sm" disabled={busy} onClick={() => void completeAnesthesia(row)}>
                              {t('Complete')}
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

        {tab === 'implants' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record implant use')}</h2>
              <Can anyOf={CASE_WRITE}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={implantForm.patientId} onChange={(e) => setImplantForm({ ...implantForm, patientId: e.target.value })} />
                  <Input label={t('Surgery ID')} value={implantForm.surgeryId} onChange={(e) => setImplantForm({ ...implantForm, surgeryId: e.target.value })} />
                  <Input label={t('Item code')} value={implantForm.itemCode} onChange={(e) => setImplantForm({ ...implantForm, itemCode: e.target.value })} />
                  <Input label={t('Item name')} value={implantForm.itemName} onChange={(e) => setImplantForm({ ...implantForm, itemName: e.target.value })} />
                  <Input label={t('Batch number')} value={implantForm.batchNumber} onChange={(e) => setImplantForm({ ...implantForm, batchNumber: e.target.value })} />
                  <Input label={t('Serial number')} value={implantForm.serialNumber} onChange={(e) => setImplantForm({ ...implantForm, serialNumber: e.target.value })} />
                  <Input label={t('Quantity')} type="number" value={implantForm.quantity} onChange={(e) => setImplantForm({ ...implantForm, quantity: e.target.value })} />
                  <Input label={t('Unit price INR')} type="number" step="0.01" value={implantForm.unitPriceInr} onChange={(e) => setImplantForm({ ...implantForm, unitPriceInr: e.target.value })} />
                  <Input label={t('GST rate')} type="number" value={implantForm.gstRate} onChange={(e) => setImplantForm({ ...implantForm, gstRate: e.target.value })} />
                  <Input label={t('Notes')} value={implantForm.notes} onChange={(e) => setImplantForm({ ...implantForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveImplant()}>
                    {t('Save implant')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Implant use')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Item')}</TableHead>
                    <TableHead>{t('Batch / serial')}</TableHead>
                    <TableHead>{t('Qty')}</TableHead>
                    <TableHead>{t('Unit price')}</TableHead>
                    <TableHead>{t('GST')}</TableHead>
                    <TableHead>{t('Billing')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {implants.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={8}>{t('No implants recorded.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {implants.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{patientLabel(row.patientId)}</TableCell>
                      <TableCell>
                        {row.itemName}
                        {row.itemCode ? ` (${row.itemCode})` : ''}
                      </TableCell>
                      <TableCell>
                        {[row.batchNumber, row.serialNumber].filter(Boolean).join(' / ') || '-'}
                      </TableCell>
                      <TableCell>{row.quantity}</TableCell>
                      <TableCell>{row.unitPriceInr}</TableCell>
                      <TableCell>{row.gstRate}%</TableCell>
                      <TableCell>
                        <Badge variant={row.billed ? 'success' : 'warning'}>{row.billed ? t('Billed') : t('Unbilled')}</Badge>
                      </TableCell>
                      <TableCell>
                        {!row.billed ? (
                          <Can anyOf={CASE_WRITE}>
                            <Button size="sm" disabled={busy} onClick={() => void billImplant(row)}>
                              {t('Bill')}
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

        {tab === 'recovery' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Admit to recovery')}</h2>
              <Can anyOf={CASE_WRITE}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={recoveryForm.patientId} onChange={(e) => setRecoveryForm({ ...recoveryForm, patientId: e.target.value })} />
                  <Input label={t('Surgery ID')} value={recoveryForm.surgeryId} onChange={(e) => setRecoveryForm({ ...recoveryForm, surgeryId: e.target.value })} />
                  <Input label={t('Aldrete score')} type="number" value={recoveryForm.aldreteScore} onChange={(e) => setRecoveryForm({ ...recoveryForm, aldreteScore: e.target.value })} />
                  <Input label={t('BP systolic')} type="number" value={recoveryForm.bpSystolic} onChange={(e) => setRecoveryForm({ ...recoveryForm, bpSystolic: e.target.value })} />
                  <Input label={t('BP diastolic')} type="number" value={recoveryForm.bpDiastolic} onChange={(e) => setRecoveryForm({ ...recoveryForm, bpDiastolic: e.target.value })} />
                  <Input label={t('Heart rate')} type="number" value={recoveryForm.heartRate} onChange={(e) => setRecoveryForm({ ...recoveryForm, heartRate: e.target.value })} />
                  <Input label={t('SpO2')} type="number" value={recoveryForm.spo2} onChange={(e) => setRecoveryForm({ ...recoveryForm, spo2: e.target.value })} />
                  <Input label={t('Pain score')} type="number" value={recoveryForm.painScore} onChange={(e) => setRecoveryForm({ ...recoveryForm, painScore: e.target.value })} />
                  <Input label={t('Notes')} value={recoveryForm.notes} onChange={(e) => setRecoveryForm({ ...recoveryForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveRecovery()}>
                    {t('Save recovery')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Recovery records')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Aldrete')}</TableHead>
                    <TableHead>{t('BP / HR / SpO2')}</TableHead>
                    <TableHead>{t('Pain')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead>{t('Admitted / discharged')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {recoveries.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No recovery records.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {recoveries.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{patientLabel(row.patientId)}</TableCell>
                      <TableCell>{row.aldreteScore ?? '-'}</TableCell>
                      <TableCell>
                        {row.bpSystolic ?? '-'}/{row.bpDiastolic ?? '-'} / {row.heartRate ?? '-'} / {row.spo2 ?? '-'}
                      </TableCell>
                      <TableCell>{row.painScore ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        {new Date(row.admittedAt).toLocaleString()}
                        {row.dischargedAt ? ` / ${new Date(row.dischargedAt).toLocaleString()}` : ''}
                      </TableCell>
                      <TableCell>
                        {row.status === 'IN_RECOVERY' ? (
                          <Can anyOf={CASE_WRITE}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              <Button size="sm" disabled={busy} onClick={() => void updateRecoveryStatus(row, 'DISCHARGED')}>
                                {t('Discharge')}
                              </Button>
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateRecoveryStatus(row, 'TRANSFERRED')}>
                                {t('Transfer')}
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

        {tab === 'cssd' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Start CSSD cycle')}</h2>
              <Can anyOf={CSSD_WRITE}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Cycle number')} value={cssdForm.cycleNumber} onChange={(e) => setCssdForm({ ...cssdForm, cycleNumber: e.target.value })} />
                  <Input label={t('Load type')} value={cssdForm.loadType} onChange={(e) => setCssdForm({ ...cssdForm, loadType: e.target.value })} placeholder="Instruments, linen" />
                  <Input label={t('Items')} value={cssdForm.items} onChange={(e) => setCssdForm({ ...cssdForm, items: e.target.value })} placeholder="Tray 1, Tray 2" />
                  <Input label={t('Sterilizer')} value={cssdForm.sterilizer} onChange={(e) => setCssdForm({ ...cssdForm, sterilizer: e.target.value })} />
                  <Input label={t('Notes')} value={cssdForm.notes} onChange={(e) => setCssdForm({ ...cssdForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveCssd()}>
                    {t('Save CSSD cycle')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('CSSD cycles')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Cycle')}</TableHead>
                    <TableHead>{t('Load type')}</TableHead>
                    <TableHead>{t('Items')}</TableHead>
                    <TableHead>{t('Sterilizer')}</TableHead>
                    <TableHead>{t('Biological indicator')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead>{t('Started / completed')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {cycles.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={8}>{t('No CSSD cycles.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {cycles.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.cycleNumber}</TableCell>
                      <TableCell>{row.loadType}</TableCell>
                      <TableCell>{itemsLabel(row.items)}</TableCell>
                      <TableCell>{row.sterilizer ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.biologicalIndicator)}>{row.biologicalIndicator}</Badge>
                      </TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        {new Date(row.cycleStartedAt).toLocaleString()}
                        {row.cycleCompletedAt ? ` / ${new Date(row.cycleCompletedAt).toLocaleString()}` : ''}
                      </TableCell>
                      <TableCell>
                        {row.status !== 'RELEASED' ? (
                          <Can anyOf={CSSD_WRITE}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'IN_PROGRESS' ? (
                                <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateCssdStatus(row, 'COMPLETED')}>
                                  {t('Complete')}
                                </Button>
                              ) : null}
                              {row.status === 'IN_PROGRESS' || row.status === 'COMPLETED' ? (
                                <>
                                  <Button size="sm" disabled={busy} onClick={() => void updateCssdStatus(row, 'RELEASED', 'PASS')}>
                                    {t('Release')}
                                  </Button>
                                  <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateCssdStatus(row, 'QUARANTINED', 'FAIL')}>
                                    {t('Quarantine')}
                                  </Button>
                                </>
                              ) : null}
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
      </Stack>
    </div>
  );
}
