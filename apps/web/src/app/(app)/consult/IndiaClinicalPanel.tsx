'use client';

import { statusLabel } from '@/lib/labels';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow, Textarea } from '@squamed/ui';
import { Can } from '@/components/can';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface AgeEstimation {
  id: string | null;
  estimatedAgeYears: number;
  estimatedDob: string | null;
  method: string;
  confidence: string | null;
  notes: string | null;
  recordedAt: string | null;
}

interface DeathSummary {
  id: string | null;
  deathDateTime: string;
  deathType: string | null;
  immediateCause: string;
  antecedentCause: string | null;
  underlyingCause: string | null;
  mannerOfDeath: string | null;
  placeOfDeath: string | null;
  mlcNumber: string | null;
  postmortemRequired: boolean;
  informantName: string | null;
  informantRelation: string | null;
  informantPhone: string | null;
  bodyHandedTo: string | null;
  declaredByDoctorName: string | null;
  notes: string | null;
  status: string;
  finalizedAt: string | null;
}

interface DamaConsent {
  id: string | null;
  consentType: string;
  reasonCategory: string | null;
  reasonDetail: string | null;
  risksExplained: string;
  risksAcknowledged: boolean;
  understandingConfirmed: boolean;
  capacityAssessed: boolean;
  consentBy: string;
  relativeName: string | null;
  relativeRelation: string | null;
  relativePhone: string | null;
  witnessName: string | null;
  doctorName: string | null;
  signedAt: string;
}

interface ReferralPacket {
  id: string | null;
  referralId: string | null;
  targetFacility: string;
  referralLevel: string | null;
  reasonForReferral: string;
  diagnosisSummary: string | null;
  vitalsSnapshot: string | null;
  investigationsSummary: string | null;
  treatmentGiven: string | null;
  medications: string | null;
  allergies: string | null;
  pregnancyStatus: string | null;
  consentObtained: boolean;
  transportMode: string | null;
  escortDetails: string | null;
  receivingFacilityContact: string | null;
  referringDoctorName: string | null;
  referringDoctorRegistration: string | null;
  packetStatus: string;
  sentAt: string | null;
  notes: string | null;
}

interface OutcomeEvent {
  id: string | null;
  patientId: string;
  eventType: string;
  eventDate: string;
  category: string | null;
  severity: string | null;
  outcome: string | null;
  readmissionWithinDays: number | null;
  ssiGrade: string | null;
  reactionType: string | null;
  notes: string | null;
  reportedAt: string | null;
}

interface NabhIndicator {
  code: string;
  name: string;
  description: string | null;
  targetPercent: number | null;
  numeratorLabel: string | null;
  denominatorLabel: string | null;
  numerator: number;
  denominator: number;
  ratePercent: number | null;
  status: string;
  periodDays: number;
}

interface ReferralOption {
  id: string | null;
  toSpecialty: string | null;
  targetFacility: string | null;
  reason: string;
}

interface IndiaClinicalPanelProps {
  apiFetch: ApiFetch;
  patientId: string;
  patientName: string;
  patientMrn: string | null;
  encounterId: string | null;
  referrals: ReferralOption[];
}

function formatDateTime(value: string | null | undefined): string {
  if (!value) return '-';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

export function IndiaClinicalPanel({ apiFetch, patientId, patientName, patientMrn, encounterId, referrals }: IndiaClinicalPanelProps) {
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  // -- age estimation -------------------------------------------------------
  const [ageLatest, setAgeLatest] = useState<AgeEstimation | null>(null);
  const [ageForm, setAgeForm] = useState({ estimatedAgeYears: '', method: 'clinical', confidence: 'medium', notes: '' });

  const loadAge = useCallback(async () => {
    try {
      setAgeLatest((await apiFetch<AgeEstimation | null>(`/clinical-safety/patients/${patientId}/age-estimation`)) ?? null);
    } catch {
      setAgeLatest(null);
    }
  }, [apiFetch, patientId]);

  useEffect(() => {
    void loadAge();
  }, [loadAge]);

  async function saveAge() {
    const age = Number(ageForm.estimatedAgeYears);
    if (!Number.isFinite(age) || age < 0 || age > 120) {
      setError('Enter an estimated age between 0 and 120 years.');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      const row = await apiFetch<AgeEstimation>(`/clinical-safety/patients/${patientId}/age-estimation`, {
        method: 'POST',
        body: JSON.stringify({
          estimatedAgeYears: age,
          method: ageForm.method,
          confidence: ageForm.confidence || undefined,
          notes: ageForm.notes || undefined,
        }),
      });
      setAgeLatest(row ?? null);
      setAgeForm({ estimatedAgeYears: '', method: 'clinical', confidence: 'medium', notes: '' });
      setNotice(`Age estimation recorded (${age} years).`);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save age estimation');
    } finally {
      setBusy(false);
    }
  }

  // -- death summary --------------------------------------------------------
  const [deathList, setDeathList] = useState<DeathSummary[]>([]);
  const [deathForm, setDeathForm] = useState({
    deathDateTime: '',
    deathType: 'natural',
    immediateCause: '',
    antecedentCause: '',
    underlyingCause: '',
    durationOfIllness: '',
    mannerOfDeath: 'natural',
    placeOfDeath: 'IPD',
    mlcNumber: '',
    postmortemRequired: false,
    informantName: '',
    informantRelation: '',
    informantPhone: '',
    bodyHandedTo: '',
    notes: '',
  });

  const loadDeaths = useCallback(async () => {
    try {
      const rows = await apiFetch<DeathSummary[]>(`/clinical-safety/patients/${patientId}/death-summaries`);
      setDeathList(Array.isArray(rows) ? rows : []);
    } catch {
      setDeathList([]);
    }
  }, [apiFetch, patientId]);

  useEffect(() => {
    void loadDeaths();
  }, [loadDeaths]);

  async function saveDeath() {
    if (!deathForm.immediateCause.trim()) {
      setError('Immediate cause of death is required.');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await apiFetch<DeathSummary>(`/clinical-safety/patients/${patientId}/death-summaries`, {
        method: 'POST',
        body: JSON.stringify({
          encounterId: encounterId ?? undefined,
          deathDateTime: deathForm.deathDateTime ? new Date(deathForm.deathDateTime).toISOString() : undefined,
          deathType: deathForm.deathType,
          immediateCause: deathForm.immediateCause,
          antecedentCause: deathForm.antecedentCause || undefined,
          underlyingCause: deathForm.underlyingCause || undefined,
          durationOfIllness: deathForm.durationOfIllness || undefined,
          mannerOfDeath: deathForm.mannerOfDeath,
          placeOfDeath: deathForm.placeOfDeath || undefined,
          mlcNumber: deathForm.mlcNumber || undefined,
          postmortemRequired: deathForm.postmortemRequired,
          informantName: deathForm.informantName || undefined,
          informantRelation: deathForm.informantRelation || undefined,
          informantPhone: deathForm.informantPhone || undefined,
          bodyHandedTo: deathForm.bodyHandedTo || undefined,
          notes: deathForm.notes || undefined,
        }),
      });
      setNotice('Death summary saved as draft.');
      await loadDeaths();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save death summary');
    } finally {
      setBusy(false);
    }
  }

  async function finalizeDeath(id: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/clinical-safety/death-summaries/${id}/finalize`, { method: 'PATCH' });
      setNotice('Death summary finalized and patient marked deceased.');
      await loadDeaths();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to finalize death summary');
    } finally {
      setBusy(false);
    }
  }

  // -- DAMA / LAMA ----------------------------------------------------------
  const [damaList, setDamaList] = useState<DamaConsent[]>([]);
  const [damaForm, setDamaForm] = useState({
    consentType: 'DAMA',
    reasonCategory: 'financial',
    reasonDetail: '',
    risksExplained: '',
    risksAcknowledged: false,
    understandingConfirmed: false,
    capacityAssessed: false,
    consentBy: 'patient',
    relativeName: '',
    relativeRelation: '',
    relativePhone: '',
    witnessName: '',
    notes: '',
  });

  const loadDama = useCallback(async () => {
    try {
      const rows = await apiFetch<DamaConsent[]>(`/clinical-safety/patients/${patientId}/dama-consents`);
      setDamaList(Array.isArray(rows) ? rows : []);
    } catch {
      setDamaList([]);
    }
  }, [apiFetch, patientId]);

  useEffect(() => {
    void loadDama();
  }, [loadDama]);

  async function saveDama() {
    if (!damaForm.risksExplained.trim()) {
      setError('Document the risks explained to the patient/relative.');
      return;
    }
    if (!damaForm.risksAcknowledged || !damaForm.understandingConfirmed || !damaForm.capacityAssessed) {
      setError('Confirm risk acknowledgement, understanding and capacity assessment.');
      return;
    }
    if (damaForm.consentBy !== 'patient' && (!damaForm.relativeName.trim() || !damaForm.relativeRelation.trim())) {
      setError('Relative/guardian name and relation are required when consent is not by the patient.');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await apiFetch<DamaConsent>(`/clinical-safety/patients/${patientId}/dama-consents`, {
        method: 'POST',
        body: JSON.stringify({
          encounterId: encounterId ?? undefined,
          consentType: damaForm.consentType,
          reasonCategory: damaForm.reasonCategory || undefined,
          reasonDetail: damaForm.reasonDetail || undefined,
          risksExplained: damaForm.risksExplained,
          risksAcknowledged: damaForm.risksAcknowledged,
          understandingConfirmed: damaForm.understandingConfirmed,
          capacityAssessed: damaForm.capacityAssessed,
          consentBy: damaForm.consentBy,
          relativeName: damaForm.relativeName || undefined,
          relativeRelation: damaForm.relativeRelation || undefined,
          relativePhone: damaForm.relativePhone || undefined,
          witnessName: damaForm.witnessName || undefined,
          notes: damaForm.notes || undefined,
        }),
      });
      setNotice('DAMA/LAMA risk consent recorded.');
      setDamaForm({
        ...damaForm,
        reasonDetail: '',
        risksExplained: '',
        risksAcknowledged: false,
        understandingConfirmed: false,
        capacityAssessed: false,
        relativeName: '',
        relativeRelation: '',
        relativePhone: '',
        witnessName: '',
        notes: '',
      });
      await loadDama();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save DAMA/LAMA consent');
    } finally {
      setBusy(false);
    }
  }

  // -- referral-to-higher-centre packet -------------------------------------
  const [packets, setPackets] = useState<ReferralPacket[]>([]);
  const [packetForm, setPacketForm] = useState({
    referralId: '',
    targetFacility: '',
    referralLevel: 'tertiary',
    reasonForReferral: '',
    diagnosisSummary: '',
    investigationsSummary: '',
    treatmentGiven: '',
    allergies: '',
    pregnancyStatus: '',
    consentObtained: false,
    transportMode: 'ambulance',
    escortDetails: '',
    receivingFacilityContact: '',
    notes: '',
  });

  const loadPackets = useCallback(async () => {
    if (!encounterId) {
      setPackets([]);
      return;
    }
    try {
      const rows = await apiFetch<ReferralPacket[]>(`/clinical-safety/encounters/${encounterId}/referral-packets`);
      setPackets(Array.isArray(rows) ? rows : []);
    } catch {
      setPackets([]);
    }
  }, [apiFetch, encounterId]);

  useEffect(() => {
    void loadPackets();
  }, [loadPackets]);

  async function savePacket() {
    if (!encounterId) {
      setError('Open an encounter before creating a referral packet.');
      return;
    }
    if (!packetForm.targetFacility.trim() || !packetForm.reasonForReferral.trim()) {
      setError('Target facility and reason for referral are required.');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await apiFetch<ReferralPacket>(`/clinical-safety/encounters/${encounterId}/referral-packets`, {
        method: 'POST',
        body: JSON.stringify({
          referralId: packetForm.referralId || undefined,
          targetFacility: packetForm.targetFacility,
          referralLevel: packetForm.referralLevel,
          reasonForReferral: packetForm.reasonForReferral,
          diagnosisSummary: packetForm.diagnosisSummary || undefined,
          investigationsSummary: packetForm.investigationsSummary || undefined,
          treatmentGiven: packetForm.treatmentGiven || undefined,
          allergies: packetForm.allergies || undefined,
          pregnancyStatus: packetForm.pregnancyStatus || undefined,
          consentObtained: packetForm.consentObtained,
          transportMode: packetForm.transportMode || undefined,
          escortDetails: packetForm.escortDetails || undefined,
          receivingFacilityContact: packetForm.receivingFacilityContact || undefined,
          notes: packetForm.notes || undefined,
        }),
      });
      setNotice('Referral-to-higher-centre packet created.');
      setPacketForm({ ...packetForm, reasonForReferral: '', investigationsSummary: '', treatmentGiven: '', notes: '' });
      await loadPackets();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to create referral packet');
    } finally {
      setBusy(false);
    }
  }

  async function markPacketSent(id: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/clinical-safety/referral-packets/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status: 'sent' }) });
      setNotice('Referral packet marked sent.');
      await loadPackets();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update referral packet');
    } finally {
      setBusy(false);
    }
  }

  // -- outcome registry + NABH indicators -----------------------------------
  const [outcomeEvents, setOutcomeEvents] = useState<OutcomeEvent[]>([]);
  const [indicators, setIndicators] = useState<NabhIndicator[]>([]);
  const [outcomeForm, setOutcomeForm] = useState({
    eventType: 'MORTALITY',
    eventDate: '',
    category: '',
    severity: '',
    outcome: '',
    readmissionWithinDays: '',
    ssiGrade: 'superficial',
    reactionType: 'febrile_non_haemolytic',
    notes: '',
  });

  const loadOutcomes = useCallback(async () => {
    try {
      const rows = await apiFetch<OutcomeEvent[]>('/clinical-safety/outcome-events');
      setOutcomeEvents(Array.isArray(rows) ? rows.slice(0, 50) : []);
    } catch {
      setOutcomeEvents([]);
    }
    try {
      const rows = await apiFetch<NabhIndicator[]>('/clinical-safety/outcome-indicators?days=90');
      setIndicators(Array.isArray(rows) ? rows : []);
    } catch {
      setIndicators([]);
    }
  }, [apiFetch]);

  useEffect(() => {
    void loadOutcomes();
  }, [loadOutcomes]);

  async function saveOutcome() {
    setBusy(true);
    setError(null);
    try {
      await apiFetch<OutcomeEvent>('/clinical-safety/outcome-events', {
        method: 'POST',
        body: JSON.stringify({
          patientId,
          encounterId: encounterId ?? undefined,
          eventType: outcomeForm.eventType,
          eventDate: outcomeForm.eventDate || undefined,
          category: outcomeForm.category || undefined,
          severity: outcomeForm.severity || undefined,
          outcome: outcomeForm.outcome || undefined,
          readmissionWithinDays: outcomeForm.readmissionWithinDays ? Number(outcomeForm.readmissionWithinDays) : undefined,
          ssiGrade: outcomeForm.eventType === 'SSI' ? outcomeForm.ssiGrade : undefined,
          reactionType: outcomeForm.eventType === 'TRANSFUSION_REACTION' ? outcomeForm.reactionType : undefined,
          notes: outcomeForm.notes || undefined,
        }),
      });
      setNotice('Outcome registry event recorded.');
      setOutcomeForm({ ...outcomeForm, category: '', severity: '', outcome: '', readmissionWithinDays: '', notes: '' });
      await loadOutcomes();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record outcome event');
    } finally {
      setBusy(false);
    }
  }

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <ContentPanel>
        <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>
          AGE ESTIMATION (UNKNOWN DOB)
        </div>
        <div style={{ fontSize: 13, marginBottom: 8 }}>
          {patientName} {patientMrn ? `- MRN ${patientMrn}` : ''}
          {ageLatest ? (
            <span style={{ color: 'var(--sq-fg-muted)' }}>
              {' '}
              - latest estimate {ageLatest.estimatedAgeYears} years ({ageLatest.method}, {formatDateTime(ageLatest.recordedAt)})
            </span>
          ) : (
            <span style={{ color: 'var(--sq-fg-muted)' }}> - no age estimation recorded</span>
          )}
        </div>
        <Can anyOf="clinicalsafety:write:clinicalsafety">
          <Stack direction="row" gap={8} align="flex-end" wrap>
            <Input
              label="Estimated age (years)"
              type="number"
              value={ageForm.estimatedAgeYears}
              onChange={(e) => setAgeForm({ ...ageForm, estimatedAgeYears: e.target.value })}
            />
            <Select label="Method" value={ageForm.method} onChange={(e) => setAgeForm({ ...ageForm, method: e.target.value })}>
              <option value="clinical">Clinical assessment</option>
              <option value="dental">Dental examination</option>
              <option value="radiographic">Radiographic (bone age)</option>
              <option value="physical">Physical / pubertal</option>
              <option value="document">Document / relative history</option>
            </Select>
            <Select label="Confidence" value={ageForm.confidence} onChange={(e) => setAgeForm({ ...ageForm, confidence: e.target.value })}>
              <option value="high">High</option>
              <option value="medium">Medium</option>
              <option value="low">Low</option>
            </Select>
            <Input label="Notes" value={ageForm.notes} onChange={(e) => setAgeForm({ ...ageForm, notes: e.target.value })} />
            <Button loading={busy} onClick={() => void saveAge()}>
              Save age estimate
            </Button>
          </Stack>
        </Can>
      </ContentPanel>

      <ContentPanel>
        <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>STRUCTURED DEATH SUMMARY</div>
        <Can anyOf="clinicalsafety:write:clinicalsafety">
          <Stack gap={8}>
            <Stack direction="row" gap={8} wrap>
              <Input
                label="Death date/time"
                type="datetime-local"
                value={deathForm.deathDateTime}
                onChange={(e) => setDeathForm({ ...deathForm, deathDateTime: e.target.value })}
              />
              <Select label="Death type" value={deathForm.deathType} onChange={(e) => setDeathForm({ ...deathForm, deathType: e.target.value })}>
                <option value="natural">Natural</option>
                <option value="unnatural">Unnatural / medico-legal</option>
                <option value="maternal">Maternal</option>
                <option value="neonatal">Neonatal</option>
                <option value="infant">Infant</option>
              </Select>
              <Select label="Manner" value={deathForm.mannerOfDeath} onChange={(e) => setDeathForm({ ...deathForm, mannerOfDeath: e.target.value })}>
                <option value="natural">Natural</option>
                <option value="accident">Accident</option>
                <option value="suicide">Suicide</option>
                <option value="homicide">Homicide</option>
                <option value="undetermined">Undetermined</option>
              </Select>
              <Input label="Place" value={deathForm.placeOfDeath} onChange={(e) => setDeathForm({ ...deathForm, placeOfDeath: e.target.value })} />
            </Stack>
            <Input
              label="Immediate cause of death"
              value={deathForm.immediateCause}
              onChange={(e) => setDeathForm({ ...deathForm, immediateCause: e.target.value })}
            />
            <Stack direction="row" gap={8} wrap>
              <Input
                label="Antecedent cause"
                value={deathForm.antecedentCause}
                onChange={(e) => setDeathForm({ ...deathForm, antecedentCause: e.target.value })}
              />
              <Input
                label="Underlying cause"
                value={deathForm.underlyingCause}
                onChange={(e) => setDeathForm({ ...deathForm, underlyingCause: e.target.value })}
              />
              <Input
                label="Duration of illness"
                value={deathForm.durationOfIllness}
                onChange={(e) => setDeathForm({ ...deathForm, durationOfIllness: e.target.value })}
              />
              <Input label="MLC number" value={deathForm.mlcNumber} onChange={(e) => setDeathForm({ ...deathForm, mlcNumber: e.target.value })} />
            </Stack>
            <Stack direction="row" gap={8} wrap>
              <Input label="Informant name" value={deathForm.informantName} onChange={(e) => setDeathForm({ ...deathForm, informantName: e.target.value })} />
              <Input
                label="Relation"
                value={deathForm.informantRelation}
                onChange={(e) => setDeathForm({ ...deathForm, informantRelation: e.target.value })}
              />
              <Input label="Phone" value={deathForm.informantPhone} onChange={(e) => setDeathForm({ ...deathForm, informantPhone: e.target.value })} />
              <Input label="Body handed to" value={deathForm.bodyHandedTo} onChange={(e) => setDeathForm({ ...deathForm, bodyHandedTo: e.target.value })} />
            </Stack>
            <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
              <input
                type="checkbox"
                checked={deathForm.postmortemRequired}
                onChange={(e) => setDeathForm({ ...deathForm, postmortemRequired: e.target.checked })}
              />
              Postmortem required / MLC case
            </label>
            <Textarea label="Notes" value={deathForm.notes} onChange={(e) => setDeathForm({ ...deathForm, notes: e.target.value })} />
            <div>
              <Button loading={busy} onClick={() => void saveDeath()}>
                Save death summary draft
              </Button>
            </div>
          </Stack>
        </Can>
        <div style={{ height: 10 }} />
        {deathList.length === 0 ? (
          <span style={{ color: 'var(--sq-fg-muted)' }}>No death summary recorded for this patient.</span>
        ) : (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Date</TableHead>
                <TableHead>Immediate cause</TableHead>
                <TableHead>MLC</TableHead>
                <TableHead>Status</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {deathList.map((row) => (
                <TableRow key={row.id ?? row.deathDateTime}>
                  <TableCell>{formatDateTime(row.deathDateTime)}</TableCell>
                  <TableCell>{row.immediateCause}</TableCell>
                  <TableCell>{row.mlcNumber ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'final' ? 'success' : 'warning'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    {row.status !== 'final' && row.id ? (
                      <Can anyOf="clinicalsafety:write:clinicalsafety">
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => void finalizeDeath(row.id!)}>
                          Finalize
                        </Button>
                      </Can>
                    ) : null}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </ContentPanel>

      <ContentPanel>
        <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>DAMA / LAMA RISK CONSENT</div>
        <Can anyOf="clinicalsafety:write:clinicalsafety">
          <Stack gap={8}>
            <Stack direction="row" gap={8} wrap>
              <Select label="Type" value={damaForm.consentType} onChange={(e) => setDamaForm({ ...damaForm, consentType: e.target.value })}>
                <option value="DAMA">DAMA (against medical advice)</option>
                <option value="LAMA">LAMA (left against medical advice)</option>
              </Select>
              <Select
                label="Reason category"
                value={damaForm.reasonCategory}
                onChange={(e) => setDamaForm({ ...damaForm, reasonCategory: e.target.value })}
              >
                <option value="financial">Financial</option>
                <option value="family">Family / social</option>
                <option value="dissatisfaction">Dissatisfaction</option>
                <option value="improvement">Feels improved</option>
                <option value="transfer">Transfer to another hospital</option>
                <option value="other">Other</option>
              </Select>
              <Select label="Consent by" value={damaForm.consentBy} onChange={(e) => setDamaForm({ ...damaForm, consentBy: e.target.value })}>
                <option value="patient">Patient</option>
                <option value="relative">Relative</option>
                <option value="guardian">Guardian</option>
              </Select>
              <Input label="Witness name" value={damaForm.witnessName} onChange={(e) => setDamaForm({ ...damaForm, witnessName: e.target.value })} />
            </Stack>
            <Textarea
              label="Risks explained (mandatory)"
              value={damaForm.risksExplained}
              onChange={(e) => setDamaForm({ ...damaForm, risksExplained: e.target.value })}
            />
            <Input
              label="Reason detail"
              value={damaForm.reasonDetail}
              onChange={(e) => setDamaForm({ ...damaForm, reasonDetail: e.target.value })}
            />
            {damaForm.consentBy !== 'patient' ? (
              <Stack direction="row" gap={8} wrap>
                <Input label="Relative name" value={damaForm.relativeName} onChange={(e) => setDamaForm({ ...damaForm, relativeName: e.target.value })} />
                <Input
                  label="Relation"
                  value={damaForm.relativeRelation}
                  onChange={(e) => setDamaForm({ ...damaForm, relativeRelation: e.target.value })}
                />
                <Input label="Phone" value={damaForm.relativePhone} onChange={(e) => setDamaForm({ ...damaForm, relativePhone: e.target.value })} />
              </Stack>
            ) : null}
            <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
              <input
                type="checkbox"
                checked={damaForm.risksAcknowledged}
                onChange={(e) => setDamaForm({ ...damaForm, risksAcknowledged: e.target.checked })}
              />
              Risks acknowledged by patient/relative
            </label>
            <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
              <input
                type="checkbox"
                checked={damaForm.understandingConfirmed}
                onChange={(e) => setDamaForm({ ...damaForm, understandingConfirmed: e.target.checked })}
              />
              Understanding of risks confirmed
            </label>
            <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
              <input
                type="checkbox"
                checked={damaForm.capacityAssessed}
                onChange={(e) => setDamaForm({ ...damaForm, capacityAssessed: e.target.checked })}
              />
              Decision-making capacity assessed
            </label>
            <Textarea label="Reason detail / notes" value={damaForm.notes} onChange={(e) => setDamaForm({ ...damaForm, notes: e.target.value })} />
            <div>
              <Button loading={busy} onClick={() => void saveDama()}>
                Record DAMA/LAMA consent
              </Button>
            </div>
          </Stack>
        </Can>
        <div style={{ height: 10 }} />
        {damaList.length === 0 ? (
          <span style={{ color: 'var(--sq-fg-muted)' }}>No DAMA/LAMA consent recorded.</span>
        ) : (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Signed</TableHead>
                <TableHead>Type</TableHead>
                <TableHead>Consent by</TableHead>
                <TableHead>Relative</TableHead>
                <TableHead>Doctor</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {damaList.map((row) => (
                <TableRow key={row.id ?? row.signedAt}>
                  <TableCell>{formatDateTime(row.signedAt)}</TableCell>
                  <TableCell>{row.consentType}</TableCell>
                  <TableCell>{row.consentBy}</TableCell>
                  <TableCell>{row.relativeName ? `${row.relativeName} (${row.relativeRelation ?? '-'})` : '-'}</TableCell>
                  <TableCell>{row.doctorName ?? '-'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </ContentPanel>

      <ContentPanel>
        <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>REFERRAL TO HIGHER CENTRE PACKET</div>
        <Can anyOf="clinicalsafety:write:clinicalsafety">
          <Stack gap={8}>
            <Stack direction="row" gap={8} wrap>
              <Select label="Linked referral" value={packetForm.referralId} onChange={(e) => setPacketForm({ ...packetForm, referralId: e.target.value })}>
                <option value="">New referral packet</option>
                {referrals
                  .filter((row) => row.id)
                  .map((row) => (
                    <option key={row.id!} value={row.id!}>
                      {row.toSpecialty ?? row.targetFacility ?? 'Referral'} - {row.reason}
                    </option>
                  ))}
              </Select>
              <Select label="Referral level" value={packetForm.referralLevel} onChange={(e) => setPacketForm({ ...packetForm, referralLevel: e.target.value })}>
                <option value="primary">Primary (PHC/CHC)</option>
                <option value="secondary">Secondary (district)</option>
                <option value="tertiary">Tertiary (medical college / super-speciality)</option>
              </Select>
              <Input
                label="Target facility"
                value={packetForm.targetFacility}
                onChange={(e) => setPacketForm({ ...packetForm, targetFacility: e.target.value })}
              />
              <Select label="Transport" value={packetForm.transportMode} onChange={(e) => setPacketForm({ ...packetForm, transportMode: e.target.value })}>
                <option value="ambulance">Ambulance</option>
                <option value="108">108 EMRI</option>
                <option value="private">Private vehicle</option>
                <option value="air">Air ambulance</option>
                <option value="walk-in">Walk-in</option>
              </Select>
            </Stack>
            <Textarea
              label="Reason for referral (mandatory)"
              value={packetForm.reasonForReferral}
              onChange={(e) => setPacketForm({ ...packetForm, reasonForReferral: e.target.value })}
            />
            <Stack direction="row" gap={8} wrap>
              <Input
                label="Receiving facility contact"
                value={packetForm.receivingFacilityContact}
                onChange={(e) => setPacketForm({ ...packetForm, receivingFacilityContact: e.target.value })}
              />
              <Input label="Escort details" value={packetForm.escortDetails} onChange={(e) => setPacketForm({ ...packetForm, escortDetails: e.target.value })} />
              <Input label="Pregnancy status" value={packetForm.pregnancyStatus} onChange={(e) => setPacketForm({ ...packetForm, pregnancyStatus: e.target.value })} />
            </Stack>
            <Textarea
              label="Diagnosis summary (auto-filled from encounter if blank)"
              value={packetForm.diagnosisSummary}
              onChange={(e) => setPacketForm({ ...packetForm, diagnosisSummary: e.target.value })}
            />
            <Textarea
              label="Investigations summary"
              value={packetForm.investigationsSummary}
              onChange={(e) => setPacketForm({ ...packetForm, investigationsSummary: e.target.value })}
            />
            <Textarea
              label="Treatment given"
              value={packetForm.treatmentGiven}
              onChange={(e) => setPacketForm({ ...packetForm, treatmentGiven: e.target.value })}
            />
            <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
              <input
                type="checkbox"
                checked={packetForm.consentObtained}
                onChange={(e) => setPacketForm({ ...packetForm, consentObtained: e.target.checked })}
              />
              Referral consent obtained
            </label>
            <div>
              <Button loading={busy} onClick={() => void savePacket()}>
                Create referral packet
              </Button>
            </div>
          </Stack>
        </Can>
        <div style={{ height: 10 }} />
        {packets.length === 0 ? (
          <span style={{ color: 'var(--sq-fg-muted)' }}>No referral packet for this encounter.</span>
        ) : (
          <Stack gap={8}>
            {packets.map((row) => (
              <div key={row.id ?? row.targetFacility} style={{ borderBottom: '1px solid var(--sq-border)', paddingBottom: 8 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, alignItems: 'center' }}>
                  <div>
                    <strong>{row.targetFacility}</strong>{' '}
                    <Badge variant={row.packetStatus === 'sent' ? 'success' : 'warning'} size="sm">
                      {row.packetStatus}
                    </Badge>
                    <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginTop: 4 }}>
                      {row.reasonForReferral}
                      {row.diagnosisSummary ? ` | Dx: ${row.diagnosisSummary}` : ''}
                      {row.referringDoctorName ? ` | Ref: ${row.referringDoctorName}` : ''}
                    </div>
                  </div>
                  {row.id && row.packetStatus === 'draft' ? (
                    <Can anyOf="clinicalsafety:write:clinicalsafety">
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => void markPacketSent(row.id!)}>
                        Mark sent
                      </Button>
                    </Can>
                  ) : null}
                </div>
              </div>
            ))}
          </Stack>
        )}
      </ContentPanel>

      <ContentPanel>
        <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>
          CLINICAL OUTCOME REGISTRY &amp; NABH INDICATORS
        </div>
        <Can anyOf="clinicalsafety:write:registry">
          <Stack gap={8}>
            <Stack direction="row" gap={8} wrap>
              <Select label="Event type" value={outcomeForm.eventType} onChange={(e) => setOutcomeForm({ ...outcomeForm, eventType: e.target.value })}>
                <option value="MORTALITY">Mortality</option>
                <option value="MORBIDITY">Morbidity</option>
                <option value="READMISSION">Readmission</option>
                <option value="SSI">Surgical site infection</option>
                <option value="TRANSFUSION_REACTION">Transfusion reaction</option>
              </Select>
              <Input label="Event date" type="date" value={outcomeForm.eventDate} onChange={(e) => setOutcomeForm({ ...outcomeForm, eventDate: e.target.value })} />
              <Input label="Category" value={outcomeForm.category} onChange={(e) => setOutcomeForm({ ...outcomeForm, category: e.target.value })} />
              <Select label="Severity" value={outcomeForm.severity} onChange={(e) => setOutcomeForm({ ...outcomeForm, severity: e.target.value })}>
                <option value="">-</option>
                <option value="mild">Mild</option>
                <option value="moderate">Moderate</option>
                <option value="severe">Severe</option>
                <option value="death">Death</option>
              </Select>
            </Stack>
            {outcomeForm.eventType === 'READMISSION' ? (
              <Input
                label="Readmission within days"
                type="number"
                value={outcomeForm.readmissionWithinDays}
                onChange={(e) => setOutcomeForm({ ...outcomeForm, readmissionWithinDays: e.target.value })}
              />
            ) : null}
            {outcomeForm.eventType === 'SSI' ? (
              <Select label="SSI grade" value={outcomeForm.ssiGrade} onChange={(e) => setOutcomeForm({ ...outcomeForm, ssiGrade: e.target.value })}>
                <option value="superficial">Superficial incisional</option>
                <option value="deep">Deep incisional</option>
                <option value="organ_space">Organ / space</option>
              </Select>
            ) : null}
            {outcomeForm.eventType === 'TRANSFUSION_REACTION' ? (
              <Select label="Reaction type" value={outcomeForm.reactionType} onChange={(e) => setOutcomeForm({ ...outcomeForm, reactionType: e.target.value })}>
                <option value="febrile_non_haemolytic">Febrile non-haemolytic</option>
                <option value="allergic">Allergic</option>
                <option value="haemolytic">Haemolytic</option>
                <option value="TRALI">TRALI</option>
                <option value="TACO">TACO</option>
                <option value="sepsis">Transfusion-transmitted sepsis</option>
                <option value="other">Other</option>
              </Select>
            ) : null}
            <Input label="Outcome" value={outcomeForm.outcome} onChange={(e) => setOutcomeForm({ ...outcomeForm, outcome: e.target.value })} />
            <Textarea label="Notes" value={outcomeForm.notes} onChange={(e) => setOutcomeForm({ ...outcomeForm, notes: e.target.value })} />
            <div>
              <Button loading={busy} onClick={() => void saveOutcome()}>
                Record outcome event
              </Button>
            </div>
          </Stack>
        </Can>
        <div style={{ height: 10 }} />
        <Can anyOf="clinicalsafety:read:registry">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>NABH indicator</TableHead>
                <TableHead>Numerator</TableHead>
                <TableHead>Denominator</TableHead>
                <TableHead>Rate %</TableHead>
                <TableHead>Target %</TableHead>
                <TableHead>Status</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {indicators.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No indicator data available.</TableCell>
                </TableRow>
              ) : null}
              {indicators.map((row) => (
                <TableRow key={row.code}>
                  <TableCell>{row.name}</TableCell>
                  <TableCell>{row.numerator}</TableCell>
                  <TableCell>{row.denominator}</TableCell>
                  <TableCell>{row.ratePercent ?? '-'}</TableCell>
                  <TableCell>{row.targetPercent ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'MET' ? 'success' : row.status === 'NO_DATA' ? 'neutral' : 'warning'} size="sm">
                      {statusLabel(row.status)}
                    </Badge>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <div style={{ height: 10 }} />
          {outcomeEvents.length === 0 ? (
            <span style={{ color: 'var(--sq-fg-muted)' }}>No outcome registry events recorded.</span>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Date</TableHead>
                  <TableHead>Type</TableHead>
                  <TableHead>Category</TableHead>
                  <TableHead>Severity</TableHead>
                  <TableHead>Detail</TableHead>
                  <TableHead>Notes</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {outcomeEvents.map((row) => (
                  <TableRow key={row.id ?? `${row.eventType}-${row.eventDate}`}>
                    <TableCell>{row.eventDate}</TableCell>
                    <TableCell>{row.eventType}</TableCell>
                    <TableCell>{row.category ?? '-'}</TableCell>
                    <TableCell>{row.severity ?? '-'}</TableCell>
                    <TableCell>
                      {row.readmissionWithinDays ? `${row.readmissionWithinDays} days` : row.ssiGrade ?? row.reactionType ?? row.outcome ?? '-'}
                    </TableCell>
                    <TableCell>{row.notes ?? '-'}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </Can>
      </ContentPanel>
    </Stack>
  );
}
