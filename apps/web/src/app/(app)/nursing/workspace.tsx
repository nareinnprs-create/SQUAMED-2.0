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
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { Can } from '@/components/can';

interface MarRow {
  id: string;
  patientId: string;
  admissionId: string | null;
  medicationName: string;
  dose: string | null;
  route: string | null;
  scheduledAt: string | null;
  administeredAt: string | null;
  status: string;
  drugCode: string | null;
  isPrn: boolean;
  highAlert: boolean;
}

interface VitalsRow {
  id: string;
  patientId: string;
  systolic: number | null;
  diastolic: number | null;
  heartRate: number | null;
  temperature: number | null;
  oxygenSaturation: number | null;
  recordedAt: string | null;
}

interface HandoverRow {
  id: string;
  shift: string;
  situation: string | null;
  background: string | null;
  assessment: string | null;
  recommendation: string | null;
  authoredAt: string | null;
}

interface AssessmentRow {
  id: string;
  patientId: string;
  assessmentType: string;
  findings: string | null;
  riskLevel: string | null;
  assessedAt: string | null;
}

interface CarePlanRow {
  id: string;
  patientId: string;
  title: string;
  goal: string | null;
  interventions: string | null;
  problem: string | null;
  status: string;
}

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const OMISSION_CODES = ['PATIENT_REFUSED', 'NPO', 'VOMITING', 'UNAVAILABLE', 'HELD_FOR_CLINICAL_REASON', 'PATIENT_ABSENT'];

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

function marTone(status: string): BadgeVariant {
  if (status === 'administered') return 'success';
  if (status === 'omitted') return 'warning';
  if (status === 'scheduled') return 'information';
  return 'neutral';
}

/**
 * Nursing / eMAR: the medication round with the barcode safety check, observations, handover,
 * assessments and care plans.
 */
export function NursingWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [mar, setMar] = useState<MarRow[]>([]);
  const [vitals, setVitals] = useState<VitalsRow[]>([]);
  const [handovers, setHandovers] = useState<HandoverRow[]>([]);
  const [assessments, setAssessments] = useState<AssessmentRow[]>([]);
  const [carePlans, setCarePlans] = useState<CarePlanRow[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [mrns, setMrns] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [meds, obs, handoverList, assessmentList, planList] = await Promise.all([
        apiFetch<MarRow[]>('/nursing/mar').catch(() => [] as MarRow[]),
        apiFetch<VitalsRow[]>('/nursing/vitals').catch(() => [] as VitalsRow[]),
        apiFetch<HandoverRow[]>('/nursing/handovers').catch(() => [] as HandoverRow[]),
        apiFetch<AssessmentRow[]>('/nursing/assessments').catch(() => [] as AssessmentRow[]),
        apiFetch<CarePlanRow[]>('/nursing/careplans').catch(() => [] as CarePlanRow[]),
      ]);
      setMar(meds ?? []);
      setVitals(obs ?? []);
      setHandovers(handoverList ?? []);
      setAssessments(assessmentList ?? []);
      setCarePlans(planList ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the nursing workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  // Realtime: another seat's write repaints this board without waiting for the poll.
  useRealtimeRefresh(['nursing', 'admission', 'encounter'], load);

  useEffect(() => {
    const ids = [...new Set([...mar, ...vitals, ...assessments, ...carePlans].map((r) => r.patientId))].filter((id) => id && !names[id]);
    if (ids.length === 0) return;
    let cancelled = false;
    void Promise.all(
      ids.slice(0, 25).map((id) =>
        apiFetch<PatientSummary>(`/patients/${id}`)
          .then((p) => [id, fullName(p), p.mrn ?? ''] as const)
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
  }, [apiFetch, mar, vitals, assessments, carePlans, names]);

  // --- administer / omit ----------------------------------------------------
  const [medTarget, setMedTarget] = useState<MarRow | null>(null);
  const [patientBarcode, setPatientBarcode] = useState('');
  const [drugBarcode, setDrugBarcode] = useState('');
  const [prnReason, setPrnReason] = useState('');
  const [secondCheckerId, setSecondCheckerId] = useState('');

  function openAdminister(row: MarRow) {
    setMedTarget(row);
    setPatientBarcode('');
    setDrugBarcode('');
    setPrnReason('');
    setSecondCheckerId('');
  }

  async function administer() {
    if (!medTarget) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/nursing/mar/${medTarget.id}/administer`, {
        method: 'POST',
        body: JSON.stringify({
          patientBarcode,
          drugBarcode,
          prnReason: prnReason.trim() || undefined,
          secondCheckerId: secondCheckerId.trim() || undefined,
        }),
      });
      setMedTarget(null);
      setNotice(`${medTarget.medicationName} administered`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to administer');
    } finally {
      setBusy(false);
    }
  }

  const [omitTarget, setOmitTarget] = useState<MarRow | null>(null);
  const [omitCode, setOmitCode] = useState('PATIENT_REFUSED');
  const [omitReason, setOmitReason] = useState('');

  async function omit() {
    if (!omitTarget) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/nursing/mar/${omitTarget.id}/omit`, {
        method: 'POST',
        body: JSON.stringify({ code: omitCode, reason: omitReason }),
      });
      setOmitTarget(null);
      setOmitReason('');
      setNotice(`${omitTarget.medicationName} omitted`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to omit the dose');
    } finally {
      setBusy(false);
    }
  }

  // --- vitals ---------------------------------------------------------------
  const [vitalsOpen, setVitalsOpen] = useState(false);
  const [vitalsForm, setVitalsForm] = useState({ systolic: '', diastolic: '', heartRate: '', temperature: '', oxygenSaturation: '' });
  const [vitalsPatient, setVitalsPatient] = useState('');

  async function recordVitals() {
    if (!vitalsPatient) return;
    setBusy(true);
    try {
      await apiFetch('/nursing/vitals', {
        method: 'POST',
        body: JSON.stringify({
          patientId: vitalsPatient,
          systolic: vitalsForm.systolic ? Number(vitalsForm.systolic) : undefined,
          diastolic: vitalsForm.diastolic ? Number(vitalsForm.diastolic) : undefined,
          heartRate: vitalsForm.heartRate ? Number(vitalsForm.heartRate) : undefined,
          temperature: vitalsForm.temperature ? Number(vitalsForm.temperature) : undefined,
          oxygenSaturation: vitalsForm.oxygenSaturation ? Number(vitalsForm.oxygenSaturation) : undefined,
        }),
      });
      setVitalsOpen(false);
      setVitalsForm({ systolic: '', diastolic: '', heartRate: '', temperature: '', oxygenSaturation: '' });
      setNotice('Observations recorded');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record observations');
    } finally {
      setBusy(false);
    }
  }

  // --- handover -------------------------------------------------------------
  const [handoverOpen, setHandoverOpen] = useState(false);
  const [handoverForm, setHandoverForm] = useState({ shift: 'morning', situation: '', background: '', assessment: '', recommendation: '' });

  async function saveHandover() {
    setBusy(true);
    try {
      await apiFetch('/nursing/handovers', {
        method: 'POST',
        body: JSON.stringify(handoverForm),
      });
      setHandoverOpen(false);
      setHandoverForm({ shift: 'morning', situation: '', background: '', assessment: '', recommendation: '' });
      setNotice('Handover saved');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save the handover');
    } finally {
      setBusy(false);
    }
  }

  // --- assessment -----------------------------------------------------------
  const [assessmentOpen, setAssessmentOpen] = useState(false);
  const [assessmentForm, setAssessmentForm] = useState({ patientId: '', assessmentType: 'nursing', findings: '', riskLevel: 'low' });

  async function saveAssessment() {
    if (!assessmentForm.patientId) return;
    setBusy(true);
    try {
      await apiFetch('/nursing/assessments', {
        method: 'POST',
        body: JSON.stringify(assessmentForm),
      });
      setAssessmentOpen(false);
      setAssessmentForm({ patientId: '', assessmentType: 'nursing', findings: '', riskLevel: 'low' });
      setNotice('Assessment saved');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save the assessment');
    } finally {
      setBusy(false);
    }
  }

  // --- care plan ------------------------------------------------------------
  const [planOpen, setPlanOpen] = useState(false);
  const [planForm, setPlanForm] = useState({ patientId: '', title: '', problem: '', goal: '', interventions: '' });

  async function savePlan() {
    if (!planForm.patientId) return;
    setBusy(true);
    try {
      await apiFetch('/nursing/careplans', { method: 'POST', body: JSON.stringify(planForm) });
      setPlanOpen(false);
      setPlanForm({ patientId: '', title: '', problem: '', goal: '', interventions: '' });
      setNotice('Care plan saved');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save the care plan');
    } finally {
      setBusy(false);
    }
  }

  const patientOptions = Object.entries(names);

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title="Nursing"
        description="Medication round, observations, handover, assessments and care plans."
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              Refresh
            </Button>
            <Can anyOf="nursing:write:nursing">
              <Button variant="outline" onClick={() => setVitalsOpen(true)}>
                Record observations
              </Button>
              <Button onClick={() => setHandoverOpen(true)}>New handover</Button>
            </Can>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Medication round (eMAR)</h2>
          <Table>
            <TableHead>
              <TableRow>
                <TableHeader>Patient</TableHeader>
                <TableHeader>Medicine</TableHeader>
                <TableHeader>Dose</TableHeader>
                <TableHeader>Route</TableHeader>
                <TableHeader>Scheduled</TableHeader>
                <TableHeader>Status</TableHeader>
                <TableHeader />
              </TableRow>
            </TableHead>
            <TableBody>
              {mar.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={7}>No medication scheduled.</TableCell>
                </TableRow>
              ) : null}
              {mar.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{names[row.patientId] ?? row.patientId.slice(0, 8)}</TableCell>
                  <TableCell>
                    {row.medicationName} {row.highAlert ? <Badge variant="critical">high alert</Badge> : null}
                  </TableCell>
                  <TableCell>{row.dose ?? '—'}</TableCell>
                  <TableCell>{row.route ?? '—'}</TableCell>
                  <TableCell>{row.scheduledAt ? new Date(row.scheduledAt).toLocaleString() : '—'}</TableCell>
                  <TableCell>
                    <Badge variant={marTone(row.status)}>{row.status}</Badge>
                  </TableCell>
                  <TableCell>
                    {row.status === 'scheduled' ? (
                      <Can anyOf="nursing:write:nursing">
                        <div style={{ display: 'flex', gap: 6 }}>
                          <Button size="sm" disabled={busy} onClick={() => openAdminister(row)}>
                            Administer
                          </Button>
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => setOmitTarget(row)}>
                            Omit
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

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Observations</h2>
          <Table>
            <TableHead>
              <TableRow>
                <TableHeader>Patient</TableHeader>
                <TableHeader>BP</TableHeader>
                <TableHeader>HR</TableHeader>
                <TableHeader>Temp</TableHeader>
                <TableHeader>SpO2</TableHeader>
                <TableHeader>Recorded</TableHeader>
              </TableRow>
            </TableHead>
            <TableBody>
              {vitals.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No observations recorded.</TableCell>
                </TableRow>
              ) : null}
              {vitals.map((v) => (
                <TableRow key={v.id}>
                  <TableCell>{names[v.patientId] ?? v.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{v.systolic && v.diastolic ? `${v.systolic}/${v.diastolic}` : '—'}</TableCell>
                  <TableCell>{v.heartRate ?? '—'}</TableCell>
                  <TableCell>{v.temperature ?? '—'}</TableCell>
                  <TableCell>{v.oxygenSaturation ?? '—'}</TableCell>
                  <TableCell>{v.recordedAt ? new Date(v.recordedAt).toLocaleString() : '—'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))', gap: 16 }}>
          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>Handover</h2>
              <Can anyOf="nursing:write:nursing">
                <Button size="sm" variant="outline" onClick={() => setHandoverOpen(true)}>
                  New
                </Button>
              </Can>
            </div>
            {handovers.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No handovers.</span> : null}
            <div style={{ display: 'grid', gap: 10 }}>
              {handovers.slice(0, 5).map((h) => (
                <div key={h.id} style={{ borderTop: '1px solid var(--sq-border)', paddingTop: 8 }}>
                  <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
                    {h.shift} shift · {h.authoredAt ? new Date(h.authoredAt).toLocaleString() : ''}
                  </div>
                  <div style={{ fontSize: 14 }}>{h.situation ?? '—'}</div>
                </div>
              ))}
            </div>
          </ContentPanel>

          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>Assessments</h2>
              <Can anyOf="nursing:write:nursing">
                <Button size="sm" variant="outline" onClick={() => setAssessmentOpen(true)}>
                  New
                </Button>
              </Can>
            </div>
            {assessments.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No assessments.</span> : null}
            <div style={{ display: 'grid', gap: 8 }}>
              {assessments.slice(0, 5).map((a) => (
                <div key={a.id} style={{ borderTop: '1px solid var(--sq-border)', paddingTop: 8 }}>
                  <div style={{ fontSize: 14 }}>
                    {names[a.patientId] ?? a.patientId.slice(0, 8)} · {a.assessmentType} · {a.riskLevel ?? '—'}
                  </div>
                  <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{a.findings ?? '—'}</div>
                </div>
              ))}
            </div>
          </ContentPanel>

          <ContentPanel>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
              <h2 style={{ margin: 0, fontSize: 16 }}>Care plans</h2>
              <Can anyOf="nursing:write:nursing">
                <Button size="sm" variant="outline" onClick={() => setPlanOpen(true)}>
                  New
                </Button>
              </Can>
            </div>
            {carePlans.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No care plans.</span> : null}
            <div style={{ display: 'grid', gap: 8 }}>
              {carePlans.slice(0, 5).map((c) => (
                <div key={c.id} style={{ borderTop: '1px solid var(--sq-border)', paddingTop: 8 }}>
                  <div style={{ fontSize: 14 }}>
                    {c.title} <span style={{ color: 'var(--sq-fg-muted)' }}>({c.status})</span>
                  </div>
                  <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{c.goal ?? c.problem ?? '—'}</div>
                </div>
              ))}
            </div>
          </ContentPanel>
        </div>
      </Stack>

      <Modal
        open={Boolean(medTarget)}
        onClose={() => setMedTarget(null)}
        title="Administer medicine"
        description={medTarget ? `${medTarget.medicationName} ${medTarget.dose ?? ''}` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setMedTarget(null)}>
              Cancel
            </Button>
            <Button
              loading={busy}
              disabled={
                !patientBarcode ||
                !drugBarcode ||
                Boolean(medTarget?.isPrn && !prnReason.trim()) ||
                Boolean(medTarget?.highAlert && !secondCheckerId.trim())
              }
              onClick={() => void administer()}
            >
              Confirm administration
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label="Scan patient wristband (MRN)" value={patientBarcode} onChange={(e) => setPatientBarcode(e.target.value)} />
          <Input label="Scan medicine barcode" value={drugBarcode} onChange={(e) => setDrugBarcode(e.target.value)} />
          {medTarget?.isPrn ? (
            <Input label="PRN reason (required)" value={prnReason} onChange={(e) => setPrnReason(e.target.value)} />
          ) : null}
          {medTarget?.highAlert ? (
            <Input
              label="Second checker user ID (required)"
              value={secondCheckerId}
              onChange={(e) => setSecondCheckerId(e.target.value)}
            />
          ) : null}
          <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
            Demo aid — patient MRN: {medTarget ? mrns[medTarget.patientId] || 'loading…' : ''} · medicine barcode:{' '}
            {medTarget?.drugCode ?? 'none on this order'}
          </span>
        </Stack>
      </Modal>

      <Modal
        open={Boolean(omitTarget)}
        onClose={() => setOmitTarget(null)}
        title="Omit dose"
        description={omitTarget?.medicationName}
        footer={
          <>
            <Button variant="outline" onClick={() => setOmitTarget(null)}>
              Cancel
            </Button>
            <Button loading={busy} disabled={!omitReason} onClick={() => void omit()}>
              Omit
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label="Reason code" value={omitCode} onChange={(e) => setOmitCode(e.target.value)}>
            {OMISSION_CODES.map((code) => (
              <option key={code} value={code}>
                {code.replace(/_/g, ' ').toLowerCase()}
              </option>
            ))}
          </Select>
          <Input label="Reason" value={omitReason} onChange={(e) => setOmitReason(e.target.value)} />
        </Stack>
      </Modal>

      <Modal
        open={vitalsOpen}
        onClose={() => setVitalsOpen(false)}
        title="Record observations"
        footer={
          <>
            <Button variant="outline" onClick={() => setVitalsOpen(false)}>
              Cancel
            </Button>
            <Button loading={busy} disabled={!vitalsPatient} onClick={() => void recordVitals()}>
              Save
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label="Patient" value={vitalsPatient} onChange={(e) => setVitalsPatient(e.target.value)}>
            <option value="">Choose a patient</option>
            {patientOptions.map(([id, name]) => (
              <option key={id} value={id}>
                {name}
              </option>
            ))}
          </Select>
          <div style={{ display: 'flex', gap: 12 }}>
            <Input label="Systolic" type="number" value={vitalsForm.systolic} onChange={(e) => setVitalsForm({ ...vitalsForm, systolic: e.target.value })} />
            <Input label="Diastolic" type="number" value={vitalsForm.diastolic} onChange={(e) => setVitalsForm({ ...vitalsForm, diastolic: e.target.value })} />
          </div>
          <div style={{ display: 'flex', gap: 12 }}>
            <Input label="Heart rate" type="number" value={vitalsForm.heartRate} onChange={(e) => setVitalsForm({ ...vitalsForm, heartRate: e.target.value })} />
            <Input label="Temperature" type="number" value={vitalsForm.temperature} onChange={(e) => setVitalsForm({ ...vitalsForm, temperature: e.target.value })} />
            <Input label="SpO2" type="number" value={vitalsForm.oxygenSaturation} onChange={(e) => setVitalsForm({ ...vitalsForm, oxygenSaturation: e.target.value })} />
          </div>
        </Stack>
      </Modal>

      <Modal
        open={handoverOpen}
        onClose={() => setHandoverOpen(false)}
        title="New handover"
        footer={
          <>
            <Button variant="outline" onClick={() => setHandoverOpen(false)}>
              Cancel
            </Button>
            <Button loading={busy} onClick={() => void saveHandover()}>
              Save
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label="Shift" value={handoverForm.shift} onChange={(e) => setHandoverForm({ ...handoverForm, shift: e.target.value })}>
            <option value="morning">Morning</option>
            <option value="evening">Evening</option>
            <option value="night">Night</option>
          </Select>
          <Input label="Situation" value={handoverForm.situation} onChange={(e) => setHandoverForm({ ...handoverForm, situation: e.target.value })} />
          <Input label="Background" value={handoverForm.background} onChange={(e) => setHandoverForm({ ...handoverForm, background: e.target.value })} />
          <Input label="Assessment" value={handoverForm.assessment} onChange={(e) => setHandoverForm({ ...handoverForm, assessment: e.target.value })} />
          <Input label="Recommendation" value={handoverForm.recommendation} onChange={(e) => setHandoverForm({ ...handoverForm, recommendation: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={assessmentOpen}
        onClose={() => setAssessmentOpen(false)}
        title="New assessment"
        footer={
          <>
            <Button variant="outline" onClick={() => setAssessmentOpen(false)}>
              Cancel
            </Button>
            <Button loading={busy} disabled={!assessmentForm.patientId} onClick={() => void saveAssessment()}>
              Save
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label="Patient" value={assessmentForm.patientId} onChange={(e) => setAssessmentForm({ ...assessmentForm, patientId: e.target.value })}>
            <option value="">Choose a patient</option>
            {patientOptions.map(([id, name]) => (
              <option key={id} value={id}>
                {name}
              </option>
            ))}
          </Select>
          <Input label="Type" value={assessmentForm.assessmentType} onChange={(e) => setAssessmentForm({ ...assessmentForm, assessmentType: e.target.value })} />
          <Select label="Risk" value={assessmentForm.riskLevel} onChange={(e) => setAssessmentForm({ ...assessmentForm, riskLevel: e.target.value })}>
            <option value="low">Low</option>
            <option value="medium">Medium</option>
            <option value="high">High</option>
          </Select>
          <Input label="Findings" value={assessmentForm.findings} onChange={(e) => setAssessmentForm({ ...assessmentForm, findings: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={planOpen}
        onClose={() => setPlanOpen(false)}
        title="New care plan"
        footer={
          <>
            <Button variant="outline" onClick={() => setPlanOpen(false)}>
              Cancel
            </Button>
            <Button loading={busy} disabled={!planForm.patientId || !planForm.title} onClick={() => void savePlan()}>
              Save
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label="Patient" value={planForm.patientId} onChange={(e) => setPlanForm({ ...planForm, patientId: e.target.value })}>
            <option value="">Choose a patient</option>
            {patientOptions.map(([id, name]) => (
              <option key={id} value={id}>
                {name}
              </option>
            ))}
          </Select>
          <Input label="Title" value={planForm.title} onChange={(e) => setPlanForm({ ...planForm, title: e.target.value })} />
          <Input label="Problem" value={planForm.problem} onChange={(e) => setPlanForm({ ...planForm, problem: e.target.value })} />
          <Input label="Goal" value={planForm.goal} onChange={(e) => setPlanForm({ ...planForm, goal: e.target.value })} />
          <Input label="Interventions" value={planForm.interventions} onChange={(e) => setPlanForm({ ...planForm, interventions: e.target.value })} />
        </Stack>
      </Modal>
    </div>
  );
}
