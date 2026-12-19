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
import { humanizeLabel } from '@/lib/labels';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { BloodBankDepthPanel } from './blood-bank-depth-panel';

interface Unit {
  id: string;
  unitNumber: string;
  bloodGroup: string;
  component: string;
  expiryDate: string | null;
  status: string;
  screeningStatus: string;
}

interface Donor {
  id: string;
  donorNumber: string | null;
  fullName: string;
  bloodGroup: string;
  phone: string | null;
  status: string;
}

interface Crossmatch {
  id: string;
  patientId: string;
  unitId: string;
  technique: string;
  compatibility: string;
  resultNote?: string | null;
}

interface Issue {
  id: string;
  patientId: string;
  unitId: string;
  status: string;
  issuedAt: string | null;
}

interface Transfusion {
  id: string;
  patientId: string;
  unitId: string;
  startedAt: string | null;
  volumeMl: number | null;
  status?: string;
}

interface Reaction {
  id: string;
  patientId: string;
  transfusionRecordId: string;
  reactionType: string;
  severity: string;
  symptoms: string | null;
  resolution: string | null;
  resolvedAt: string | null;
}

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const GROUPS = ['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'];
const COMPONENTS = ['whole_blood', 'prbc', 'platelets', 'ffp', 'cryoprecipitate'];
const COMPONENT_LABELS: Record<string, string> = {
  whole_blood: 'Whole blood',
  prbc: 'PRBC',
  platelets: 'Platelets',
  ffp: 'FFP',
  cryoprecipitate: 'Cryoprecipitate',
};

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

function unitTone(status: string): BadgeVariant {
  const s = status.toLowerCase();
  if (s === 'available') return 'success';
  if (s === 'issued' || s === 'transfused' || s === 'reserved') return 'information';
  if (s === 'expired' || s === 'discarded') return 'critical';
  return 'neutral';
}

function screeningTone(status: string): BadgeVariant {
  const s = status.toUpperCase();
  if (s === 'CLEARED') return 'success';
  if (s === 'REJECTED') return 'critical';
  return 'warning';
}

function compatibilityTone(compatibility: string): BadgeVariant {
  const s = compatibility.toLowerCase();
  if (s === 'compatible') return 'success';
  if (s === 'incompatible') return 'critical';
  return 'warning';
}

function transfusionTone(status: string): BadgeVariant {
  const s = status.toLowerCase();
  if (s === 'completed') return 'success';
  if (s === 'stopped') return 'critical';
  return 'warning';
}

/** Blood bank: stock, donors, crossmatch, issue with the bedside check, and transfusion reactions. */
export function BloodBankWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [units, setUnits] = useState<Unit[]>([]);
  const [donors, setDonors] = useState<Donor[]>([]);
  const [crossmatches, setCrossmatches] = useState<Crossmatch[]>([]);
  const [issues, setIssues] = useState<Issue[]>([]);
  const [transfusions, setTransfusions] = useState<Transfusion[]>([]);
  const [reactions, setReactions] = useState<Reaction[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [mrns, setMrns] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [unitList, donorList, crossmatchList, issueList, transfusionList] = await Promise.all([
        apiFetch<Unit[]>('/blood-bank/units').catch(() => [] as Unit[]),
        apiFetch<Donor[]>('/blood-bank/donors').catch(() => [] as Donor[]),
        apiFetch<Crossmatch[]>('/blood-bank/crossmatch').catch(() => [] as Crossmatch[]),
        apiFetch<Issue[]>('/blood-bank/issues').catch(() => [] as Issue[]),
        apiFetch<Transfusion[]>('/blood-bank/transfusions').catch(() => [] as Transfusion[]),
      ]);
      const reactionLists = await Promise.all(
        (transfusionList ?? []).map((t) =>
          apiFetch<Reaction[]>(`/blood-bank/transfusions/${t.id}/reactions`).catch(() => [] as Reaction[]),
        ),
      );
      setUnits(unitList ?? []);
      setDonors(donorList ?? []);
      setCrossmatches(crossmatchList ?? []);
      setIssues(issueList ?? []);
      setTransfusions(transfusionList ?? []);
      setReactions(reactionLists.flat());
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the blood bank');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 20000);
    return () => clearInterval(timer);
  }, [load]);

  // Realtime: another seat's write repaints this board without waiting for the poll.
  useRealtimeRefresh(['bloodbank'], load);

  useEffect(() => {
    const ids = [
      ...new Set([
        ...crossmatches.map((c) => c.patientId),
        ...issues.map((i) => i.patientId),
        ...transfusions.map((t) => t.patientId),
        ...reactions.map((r) => r.patientId),
      ]),
    ].filter((id) => id && names[id] === undefined);
    if (ids.length === 0) return;
    let cancelled = false;
    void Promise.all(
      ids.slice(0, 20).map((id) =>
        apiFetch<PatientSummary>(`/patients/${id}`)
          .then((p) => [id, fullName(p) || id.slice(0, 8), p.mrn ?? ''] as const)
          .catch(() => [id, id.slice(0, 8), ''] as const),
      ),
    ).then((rows) => {
      if (cancelled) return;
      setNames((current) => ({ ...current, ...Object.fromEntries(rows.map((r) => [r[0], r[1]])) }));
      setMrns((current) => ({ ...current, ...Object.fromEntries(rows.map((r) => [r[0], r[2]])) }));
    });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, crossmatches, issues, transfusions, reactions, names]);

  const availableUnits = units.filter((u) => u.status === 'available' || u.status === 'reserved');
  const issueableUnits = units.filter(
    (u) => (u.status === 'available' || u.status === 'reserved') && u.screeningStatus === 'CLEARED',
  );

  // --- add unit / donor -----------------------------------------------------
  const [unitOpen, setUnitOpen] = useState(false);
  const [unitForm, setUnitForm] = useState({ unitNumber: '', bloodGroup: 'O+', component: 'prbc', expiryDate: '', volumeMl: '450' });

  async function addUnit() {
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/blood-bank/units', {
        method: 'POST',
        body: JSON.stringify({
          unitNumber: unitForm.unitNumber,
          bloodGroup: unitForm.bloodGroup,
          component: unitForm.component,
          expiryDate: unitForm.expiryDate || undefined,
          volumeMl: unitForm.volumeMl ? Number(unitForm.volumeMl) : undefined,
        }),
      });
      setUnitOpen(false);
      setUnitForm({ unitNumber: '', bloodGroup: 'O+', component: 'prbc', expiryDate: '', volumeMl: '450' });
      setNotice('Unit added to stock');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to add the unit');
    } finally {
      setBusy(false);
    }
  }

  const [donorOpen, setDonorOpen] = useState(false);
  const [donorForm, setDonorForm] = useState({ donorNumber: '', fullName: '', bloodGroup: 'O+', phone: '' });

  async function addDonor() {
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/blood-bank/donors', {
        method: 'POST',
        body: JSON.stringify({
          donorNumber: donorForm.donorNumber || undefined,
          fullName: donorForm.fullName,
          bloodGroup: donorForm.bloodGroup,
          phone: donorForm.phone || undefined,
        }),
      });
      setDonorOpen(false);
      setDonorForm({ donorNumber: '', fullName: '', bloodGroup: 'O+', phone: '' });
      setNotice('Donor registered');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to register the donor');
    } finally {
      setBusy(false);
    }
  }

  // --- screening / discard --------------------------------------------------
  const [screenTarget, setScreenTarget] = useState<Unit | null>(null);
  const [screenTti, setScreenTti] = useState('CLEARED');
  const [screenNat, setScreenNat] = useState('CLEARED');

  function openScreen(unit: Unit) {
    setError(null);
    setScreenTarget(unit);
    setScreenTti('CLEARED');
    setScreenNat('CLEARED');
  }

  async function saveScreening() {
    if (!screenTarget) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/blood-bank/units/${screenTarget.id}/screening`, {
        method: 'POST',
        body: JSON.stringify({ ttiResult: screenTti, natResult: screenNat || undefined }),
      });
      const cleared = screenTti === 'CLEARED' && screenNat !== 'REACTIVE';
      setScreenTarget(null);
      setNotice(cleared ? 'Unit screened and cleared' : 'Screening rejected — unit discarded');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record the screening');
    } finally {
      setBusy(false);
    }
  }

  const [discardTarget, setDiscardTarget] = useState<Unit | null>(null);

  async function discardUnit() {
    if (!discardTarget) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/blood-bank/units/${discardTarget.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status: 'discarded' }),
      });
      setDiscardTarget(null);
      setNotice('Unit discarded');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to discard the unit');
    } finally {
      setBusy(false);
    }
  }

  // --- crossmatch / issue / transfusion ------------------------------------
  const [patientQuery, setPatientQuery] = useState('');
  const [patientResults, setPatientResults] = useState<PatientSummary[]>([]);
  const [patient, setPatient] = useState<PatientSummary | null>(null);

  async function searchPatients() {
    if (patientQuery.trim().length < 2) return setPatientResults([]);
    try {
      setPatientResults((await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(patientQuery.trim())}&size=8`)) ?? []);
    } catch {
      setPatientResults([]);
    }
  }

  const [crossOpen, setCrossOpen] = useState(false);
  const [crossUnit, setCrossUnit] = useState('');
  const [crossTechnique, setCrossTechnique] = useState('gel');

  async function createCrossmatch() {
    if (!patient || !crossUnit) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/blood-bank/crossmatch', {
        method: 'POST',
        body: JSON.stringify({ patientId: patient.id, unitId: crossUnit, technique: crossTechnique }),
      });
      setCrossOpen(false);
      setCrossUnit('');
      setNotice('Crossmatch requested');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to request the crossmatch');
    } finally {
      setBusy(false);
    }
  }

  const [crossResultTarget, setCrossResultTarget] = useState<Crossmatch | null>(null);
  const [crossCompatibility, setCrossCompatibility] = useState('compatible');
  const [crossNote, setCrossNote] = useState('');

  function openCrossResult(crossmatch: Crossmatch) {
    setError(null);
    setCrossResultTarget(crossmatch);
    setCrossCompatibility(crossmatch.compatibility === 'equivocal' ? 'compatible' : crossmatch.compatibility);
    setCrossNote(crossmatch.resultNote ?? '');
  }

  async function saveCrossResult() {
    if (!crossResultTarget) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/blood-bank/crossmatch/${crossResultTarget.id}/result`, {
        method: 'PATCH',
        body: JSON.stringify({ compatibility: crossCompatibility, resultNote: crossNote || undefined }),
      });
      setCrossResultTarget(null);
      setNotice('Crossmatch result recorded');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record the crossmatch result');
    } finally {
      setBusy(false);
    }
  }

  const [issueOpen, setIssueOpen] = useState(false);
  const [issueUnit, setIssueUnit] = useState('');
  const [issueBarcode, setIssueBarcode] = useState('');
  const [issueName, setIssueName] = useState('');

  async function issueUnitAction() {
    if (!patient || !issueUnit) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/blood-bank/issues', {
        method: 'POST',
        body: JSON.stringify({
          patientId: patient.id,
          unitId: issueUnit,
          patientBarcode: issueBarcode || undefined,
          confirmPatientName: issueName || undefined,
        }),
      });
      setIssueOpen(false);
      setIssueUnit('');
      setIssueBarcode('');
      setIssueName('');
      setNotice('Unit issued');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to issue the unit');
    } finally {
      setBusy(false);
    }
  }

  const [transfuseTarget, setTransfuseTarget] = useState<Issue | null>(null);
  const [transfuseRate, setTransfuseRate] = useState('100');
  const [transfuseVolume, setTransfuseVolume] = useState('');

  async function startTransfusion() {
    if (!transfuseTarget) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/blood-bank/transfusions', {
        method: 'POST',
        body: JSON.stringify({
          patientId: transfuseTarget.patientId,
          unitId: transfuseTarget.unitId,
          startRateMlPerHour: transfuseRate ? Number(transfuseRate) : undefined,
          volumeMl: transfuseVolume ? Number(transfuseVolume) : undefined,
        }),
      });
      setTransfuseTarget(null);
      setNotice('Transfusion started');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to start the transfusion');
    } finally {
      setBusy(false);
    }
  }

  async function updateTransfusionStatus(transfusion: Transfusion, status: 'completed' | 'stopped') {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/blood-bank/transfusions/${transfusion.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setNotice(status === 'completed' ? 'Transfusion completed' : 'Transfusion stopped');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update the transfusion');
    } finally {
      setBusy(false);
    }
  }

  const [reactionTarget, setReactionTarget] = useState<Transfusion | null>(null);
  const [reactionType, setReactionType] = useState('febrile');
  const [reactionSeverity, setReactionSeverity] = useState('mild');
  const [reactionSymptoms, setReactionSymptoms] = useState('');

  function openReaction(transfusion: Transfusion) {
    setError(null);
    setReactionTarget(transfusion);
    setReactionType('febrile');
    setReactionSeverity('mild');
    setReactionSymptoms('');
  }

  async function reportReaction() {
    if (!reactionTarget) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/blood-bank/transfusions/${reactionTarget.id}/reactions`, {
        method: 'POST',
        body: JSON.stringify({ reactionType, severity: reactionSeverity, symptoms: reactionSymptoms || undefined }),
      });
      setReactionTarget(null);
      setReactionSymptoms('');
      setNotice('Reaction reported');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to report the reaction');
    } finally {
      setBusy(false);
    }
  }

  const [resolveTarget, setResolveTarget] = useState<Reaction | null>(null);
  const [resolveNote, setResolveNote] = useState('');

  function openResolve(reaction: Reaction) {
    setError(null);
    setResolveTarget(reaction);
    setResolveNote('');
  }

  async function resolveReaction() {
    if (!resolveTarget) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/blood-bank/transfusions/${resolveTarget.transfusionRecordId}/reactions/${resolveTarget.id}/resolve`, {
        method: 'PATCH',
        body: JSON.stringify({ resolution: resolveNote }),
      });
      setResolveTarget(null);
      setResolveNote('');
      setNotice('Reaction resolved');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to resolve the reaction');
    } finally {
      setBusy(false);
    }
  }

  const patientPicker = (
    <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
      <div style={{ flex: 1, minWidth: 200 }}>
        <Input label={t('Patient search')} value={patientQuery} onChange={(e) => setPatientQuery(e.target.value)} placeholder={t('Name, MRN or phone')} />
      </div>
      <Button variant="outline" onClick={() => void searchPatients()}>
        {t('Search')}
      </Button>
      {patient ? <Badge variant="information">{fullName(patient)}</Badge> : null}
    </div>
  );

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Blood bank')}
        description={t('Stock, donors, crossmatch, issue and transfusion.')}
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
            <Can anyOf="bloodbank:write:bloodbank">
              <Button
                variant="outline"
                onClick={() => {
                  setError(null);
                  setDonorOpen(true);
                }}
              >
                {t('Register donor')}
              </Button>
              <Button
                onClick={() => {
                  setError(null);
                  setUnitOpen(true);
                }}
              >
                Add unit
              </Button>
            </Can>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Stock</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Unit')}</TableHead>
                <TableHead>{t('Group')}</TableHead>
                <TableHead>{t('Component')}</TableHead>
                <TableHead>{t('Expiry')}</TableHead>
                <TableHead>Screening</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>{t('Actions')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {units.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={7}>No units in stock.</TableCell>
                </TableRow>
              ) : null}
              {units.map((unit) => (
                <TableRow key={unit.id}>
                  <TableCell>{unit.unitNumber}</TableCell>
                  <TableCell>{unit.bloodGroup}</TableCell>
                  <TableCell>{COMPONENT_LABELS[unit.component] ?? humanizeLabel(unit.component)}</TableCell>
                  <TableCell>{unit.expiryDate ?? '—'}</TableCell>
                  <TableCell>
                    <Badge variant={screeningTone(unit.screeningStatus)}>{humanizeLabel(unit.screeningStatus)}</Badge>
                  </TableCell>
                  <TableCell>
                    <Badge variant={unitTone(unit.status)}>{humanizeLabel(unit.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="bloodbank:write:bloodbank">
                      {unit.status === 'available' || unit.status === 'reserved' ? (
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => openScreen(unit)}>
                            Screen
                          </Button>
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={busy}
                            onClick={() => {
                              setError(null);
                              setDiscardTarget(unit);
                            }}
                          >
                            Discard
                          </Button>
                        </div>
                      ) : null}
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Donors</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Donor</TableHead>
                <TableHead>{t('Group')}</TableHead>
                <TableHead>{t('Phone')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {donors.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={4}>No donors.</TableCell>
                </TableRow>
              ) : null}
              {donors.map((donor) => (
                <TableRow key={donor.id}>
                  <TableCell>{donor.fullName}</TableCell>
                  <TableCell>{donor.bloodGroup}</TableCell>
                  <TableCell>{donor.phone ?? '—'}</TableCell>
                  <TableCell>
                    <Badge variant={donor.status === 'active' ? 'success' : donor.status === 'deferred' ? 'warning' : 'neutral'}>
                      {humanizeLabel(donor.status)}
                    </Badge>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
            <h2 style={{ margin: 0, fontSize: 16 }}>Crossmatch</h2>
            <Can anyOf="bloodbank:write:bloodbank">
              <Button
                size="sm"
                variant="outline"
                onClick={() => {
                  setError(null);
                  setCrossOpen(true);
                }}
              >
                {t('Request crossmatch')}
              </Button>
            </Can>
          </div>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Unit')}</TableHead>
                <TableHead>Technique</TableHead>
                <TableHead>{t('Compatibility')}</TableHead>
                <TableHead>{t('Actions')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {crossmatches.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No crossmatches.</TableCell>
                </TableRow>
              ) : null}
              {crossmatches.map((crossmatch) => (
                <TableRow key={crossmatch.id}>
                  <TableCell>{names[crossmatch.patientId] ?? crossmatch.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{units.find((u) => u.id === crossmatch.unitId)?.unitNumber ?? crossmatch.unitId.slice(0, 8)}</TableCell>
                  <TableCell>{humanizeLabel(crossmatch.technique)}</TableCell>
                  <TableCell>
                    <Badge variant={compatibilityTone(crossmatch.compatibility)}>{humanizeLabel(crossmatch.compatibility)}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="bloodbank:write:bloodbank">
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => openCrossResult(crossmatch)}>
                        {t('Record result')}
                      </Button>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
            <h2 style={{ margin: 0, fontSize: 16 }}>Issued units</h2>
            <Can anyOf="bloodbank:write:bloodbank">
              <Button
                size="sm"
                variant="outline"
                onClick={() => {
                  setError(null);
                  setIssueOpen(true);
                }}
              >
                {t('Issue a unit')}
              </Button>
            </Can>
          </div>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Unit')}</TableHead>
                <TableHead>{t('Issued')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {issues.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No units issued.</TableCell>
                </TableRow>
              ) : null}
              {issues.map((issue) => (
                <TableRow key={issue.id}>
                  <TableCell>{names[issue.patientId] ?? issue.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{units.find((u) => u.id === issue.unitId)?.unitNumber ?? issue.unitId.slice(0, 8)}</TableCell>
                  <TableCell>{issue.issuedAt ? new Date(issue.issuedAt).toLocaleString() : '—'}</TableCell>
                  <TableCell>{humanizeLabel(issue.status)}</TableCell>
                  <TableCell>
                    <Can anyOf="bloodbank:write:bloodbank">
                      <Button
                        size="sm"
                        disabled={busy}
                        onClick={() => {
                          setError(null);
                          setTransfuseTarget(issue);
                        }}
                      >
                        Transfuse
                      </Button>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Transfusions</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Unit')}</TableHead>
                <TableHead>Started</TableHead>
                <TableHead>Volume</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>{t('Actions')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {transfusions.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No transfusions.</TableCell>
                </TableRow>
              ) : null}
              {transfusions.map((transfusion) => {
                const status = transfusion.status ?? 'in_progress';
                return (
                  <TableRow key={transfusion.id}>
                    <TableCell>{names[transfusion.patientId] ?? transfusion.patientId.slice(0, 8)}</TableCell>
                    <TableCell>{units.find((u) => u.id === transfusion.unitId)?.unitNumber ?? transfusion.unitId.slice(0, 8)}</TableCell>
                    <TableCell>{transfusion.startedAt ? new Date(transfusion.startedAt).toLocaleString() : '—'}</TableCell>
                    <TableCell>{transfusion.volumeMl ?? '—'}</TableCell>
                    <TableCell>
                      <Badge variant={transfusionTone(status)}>{humanizeLabel(status)}</Badge>
                    </TableCell>
                    <TableCell>
                      <Can anyOf="bloodbank:write:bloodbank">
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          {status === 'in_progress' ? (
                            <>
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateTransfusionStatus(transfusion, 'completed')}>
                                {t('Complete')}
                              </Button>
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateTransfusionStatus(transfusion, 'stopped')}>
                                Stop
                              </Button>
                            </>
                          ) : null}
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => openReaction(transfusion)}>
                            {t('Reaction')}
                          </Button>
                        </div>
                      </Can>
                    </TableCell>
                  </TableRow>
                );
              })}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Reactions</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Unit')}</TableHead>
                <TableHead>{t('Reaction')}</TableHead>
                <TableHead>{t('Severity')}</TableHead>
                <TableHead>Symptoms</TableHead>
                <TableHead>Resolution</TableHead>
                <TableHead>{t('Actions')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {reactions.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={7}>No reactions reported.</TableCell>
                </TableRow>
              ) : null}
              {reactions.map((reaction) => {
                const transfusion = transfusions.find((t) => t.id === reaction.transfusionRecordId);
                return (
                  <TableRow key={reaction.id}>
                    <TableCell>{names[reaction.patientId] ?? reaction.patientId.slice(0, 8)}</TableCell>
                    <TableCell>{units.find((u) => u.id === transfusion?.unitId)?.unitNumber ?? '—'}</TableCell>
                    <TableCell>{humanizeLabel(reaction.reactionType)}</TableCell>
                    <TableCell>{humanizeLabel(reaction.severity)}</TableCell>
                    <TableCell>{reaction.symptoms ?? '—'}</TableCell>
                    <TableCell>{reaction.resolvedAt ? reaction.resolution ?? 'Resolved' : 'Open'}</TableCell>
                    <TableCell>
                      {!reaction.resolvedAt ? (
                        <Can anyOf="bloodbank:write:bloodbank">
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => openResolve(reaction)}>
                            Resolve
                          </Button>
                        </Can>
                      ) : null}
                    </TableCell>
                  </TableRow>
                );
              })}
            </TableBody>
          </Table>
        </ContentPanel>

        <BloodBankDepthPanel apiFetch={apiFetch} />
      </Stack>

      <Modal
        open={unitOpen}
        onClose={() => setUnitOpen(false)}
        title="Add a unit"
        footer={
          <>
            <Button variant="outline" onClick={() => setUnitOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!unitForm.unitNumber || !unitForm.expiryDate} onClick={() => void addUnit()}>
              {t('Add')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label="Unit number" value={unitForm.unitNumber} onChange={(e) => setUnitForm({ ...unitForm, unitNumber: e.target.value })} />
          <Select label={t('Blood group')} value={unitForm.bloodGroup} onChange={(e) => setUnitForm({ ...unitForm, bloodGroup: e.target.value })}>
            {GROUPS.map((group) => (
              <option key={group} value={group}>
                {group}
              </option>
            ))}
          </Select>
          <Select label={t('Component')} value={unitForm.component} onChange={(e) => setUnitForm({ ...unitForm, component: e.target.value })}>
            {COMPONENTS.map((component) => (
              <option key={component} value={component}>
                {COMPONENT_LABELS[component] ?? component}
              </option>
            ))}
          </Select>
          <Input label={t('Expiry')} type="date" value={unitForm.expiryDate} onChange={(e) => setUnitForm({ ...unitForm, expiryDate: e.target.value })} />
          <Input label="Volume ml" type="number" value={unitForm.volumeMl} onChange={(e) => setUnitForm({ ...unitForm, volumeMl: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={donorOpen}
        onClose={() => setDonorOpen(false)}
        title={t('Register donor')}
        footer={
          <>
            <Button variant="outline" onClick={() => setDonorOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!donorForm.fullName} onClick={() => void addDonor()}>
              {t('Register')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label="Donor number" value={donorForm.donorNumber} onChange={(e) => setDonorForm({ ...donorForm, donorNumber: e.target.value })} />
          <Input label={t('Full name')} value={donorForm.fullName} onChange={(e) => setDonorForm({ ...donorForm, fullName: e.target.value })} />
          <Select label={t('Blood group')} value={donorForm.bloodGroup} onChange={(e) => setDonorForm({ ...donorForm, bloodGroup: e.target.value })}>
            {GROUPS.map((group) => (
              <option key={group} value={group}>
                {group}
              </option>
            ))}
          </Select>
          <Input label={t('Phone')} value={donorForm.phone} onChange={(e) => setDonorForm({ ...donorForm, phone: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(screenTarget)}
        onClose={() => setScreenTarget(null)}
        title="Unit screening"
        description={screenTarget ? `${screenTarget.unitNumber} · ${screenTarget.bloodGroup}` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setScreenTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void saveScreening()}>
              Save screening
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label="TTI result" value={screenTti} onChange={(e) => setScreenTti(e.target.value)}>
            <option value="CLEARED">{t('Cleared')}</option>
            <option value="REACTIVE">{t('Reactive')}</option>
          </Select>
          <Select label="NAT result" value={screenNat} onChange={(e) => setScreenNat(e.target.value)}>
            <option value="CLEARED">{t('Cleared')}</option>
            <option value="REACTIVE">{t('Reactive')}</option>
            <option value="">Not done</option>
          </Select>
          <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
            A reactive TTI or NAT result rejects the unit and discards it from stock.
          </span>
        </Stack>
      </Modal>

      <Modal
        open={Boolean(discardTarget)}
        onClose={() => setDiscardTarget(null)}
        title="Discard unit"
        description={discardTarget ? `${discardTarget.unitNumber} · ${discardTarget.bloodGroup} ${COMPONENT_LABELS[discardTarget.component] ?? discardTarget.component}` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setDiscardTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void discardUnit()}>
              Confirm discard
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <span style={{ fontSize: 14 }}>The unit will be removed from issuable stock. This cannot be undone.</span>
        </Stack>
      </Modal>

      <Modal
        open={crossOpen}
        onClose={() => setCrossOpen(false)}
        title={t('Request crossmatch')}
        footer={
          <>
            <Button variant="outline" onClick={() => setCrossOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!patient || !crossUnit} onClick={() => void createCrossmatch()}>
              {t('Request')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          {patientPicker}
          {patientResults.length > 0 ? (
            <div style={{ display: 'grid', gap: 6 }}>
              {patientResults.map((p) => (
                <Button key={p.id} variant={patient?.id === p.id ? 'primary' : 'outline'} onClick={() => setPatient(p)}>
                  {fullName(p)} · {p.mrn ?? p.id.slice(0, 8)}
                </Button>
              ))}
            </div>
          ) : null}
          <Select label={t('Unit')} value={crossUnit} onChange={(e) => setCrossUnit(e.target.value)}>
            <option value="">{t('Choose a unit')}</option>
            {availableUnits.map((unit) => (
              <option key={unit.id} value={unit.id}>
                {unit.unitNumber} · {unit.bloodGroup} {COMPONENT_LABELS[unit.component] ?? unit.component} · {humanizeLabel(unit.screeningStatus)}
              </option>
            ))}
          </Select>
          <Select label="Technique" value={crossTechnique} onChange={(e) => setCrossTechnique(e.target.value)}>
            <option value="gel">Gel</option>
            <option value="saline">Saline</option>
            <option value="antiglobulin">Antiglobulin</option>
          </Select>
        </Stack>
      </Modal>

      <Modal
        open={Boolean(crossResultTarget)}
        onClose={() => setCrossResultTarget(null)}
        title="Crossmatch result"
        description={crossResultTarget ? `${names[crossResultTarget.patientId] ?? crossResultTarget.patientId.slice(0, 8)} · ${units.find((u) => u.id === crossResultTarget.unitId)?.unitNumber ?? crossResultTarget.unitId.slice(0, 8)}` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setCrossResultTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void saveCrossResult()}>
              Save result
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label={t('Compatibility')} value={crossCompatibility} onChange={(e) => setCrossCompatibility(e.target.value)}>
            <option value="compatible">Compatible</option>
            <option value="incompatible">Incompatible</option>
            <option value="equivocal">Equivocal</option>
          </Select>
          <Input label="Result note" value={crossNote} onChange={(e) => setCrossNote(e.target.value)} />
        </Stack>
      </Modal>

      <Modal
        open={issueOpen}
        onClose={() => setIssueOpen(false)}
        title={t('Issue a unit')}
        description="Bedside two-identifier check: patient barcode and name."
        footer={
          <>
            <Button variant="outline" onClick={() => setIssueOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button
              loading={busy}
              disabled={!patient || !issueUnit || !issueBarcode.trim() || !issueName.trim()}
              onClick={() => void issueUnitAction()}
            >
              {t('Issue')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          {patientPicker}
          {patientResults.length > 0 ? (
            <div style={{ display: 'grid', gap: 6 }}>
              {patientResults.map((p) => (
                <Button key={p.id} variant={patient?.id === p.id ? 'primary' : 'outline'} onClick={() => setPatient(p)}>
                  {fullName(p)} · {p.mrn ?? p.id.slice(0, 8)}
                </Button>
              ))}
            </div>
          ) : null}
          <Select label={t('Unit')} value={issueUnit} onChange={(e) => setIssueUnit(e.target.value)}>
            <option value="">{t('Choose a unit')}</option>
            {issueableUnits.map((unit) => (
              <option key={unit.id} value={unit.id}>
                {unit.unitNumber} · {unit.bloodGroup} {COMPONENT_LABELS[unit.component] ?? unit.component}
              </option>
            ))}
          </Select>
          {issueableUnits.length === 0 ? (
            <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
              No screened units are available. Screen and clear a unit first.
            </span>
          ) : null}
          <Input label="Patient barcode (MRN)" value={issueBarcode} onChange={(e) => setIssueBarcode(e.target.value)} />
          <Input label="Confirm patient name" value={issueName} onChange={(e) => setIssueName(e.target.value)} />
          <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
            Demo aid — patient MRN: {patient ? mrns[patient.id] || patient.mrn || 'loading…' : ''} · name: {patient ? fullName(patient) : ''}
          </span>
        </Stack>
      </Modal>

      <Modal
        open={Boolean(transfuseTarget)}
        onClose={() => setTransfuseTarget(null)}
        title="Start transfusion"
        footer={
          <>
            <Button variant="outline" onClick={() => setTransfuseTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void startTransfusion()}>
              {t('Start')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label="Start rate ml/h" type="number" value={transfuseRate} onChange={(e) => setTransfuseRate(e.target.value)} />
          <Input label="Volume ml" type="number" value={transfuseVolume} onChange={(e) => setTransfuseVolume(e.target.value)} />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(reactionTarget)}
        onClose={() => setReactionTarget(null)}
        title="Report transfusion reaction"
        footer={
          <>
            <Button variant="outline" onClick={() => setReactionTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void reportReaction()}>
              {t('Report')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label={t('Reaction')} value={reactionType} onChange={(e) => setReactionType(e.target.value)}>
            <option value="febrile">Febrile</option>
            <option value="allergic">Allergic</option>
            <option value="hemolytic">Hemolytic</option>
            <option value="tac">TAC</option>
            <option value="taco">TACO</option>
            <option value="other">{t('Other')}</option>
          </Select>
          <Select label={t('Severity')} value={reactionSeverity} onChange={(e) => setReactionSeverity(e.target.value)}>
            <option value="mild">{t('Mild')}</option>
            <option value="moderate">{t('Moderate')}</option>
            <option value="severe">{t('Severe')}</option>
          </Select>
          <Input label="Symptoms" value={reactionSymptoms} onChange={(e) => setReactionSymptoms(e.target.value)} />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(resolveTarget)}
        onClose={() => setResolveTarget(null)}
        title="Resolve transfusion reaction"
        description={resolveTarget ? `${humanizeLabel(resolveTarget.reactionType)} · ${humanizeLabel(resolveTarget.severity)}` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setResolveTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!resolveNote.trim()} onClick={() => void resolveReaction()}>
              Save resolution
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label="Resolution notes" value={resolveNote} onChange={(e) => setResolveNote(e.target.value)} />
        </Stack>
      </Modal>
    </div>
  );
}
