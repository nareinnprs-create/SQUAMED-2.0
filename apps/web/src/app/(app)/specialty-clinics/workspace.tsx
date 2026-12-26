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
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
  Textarea,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const SCORE_TYPES = ['NIHSS', 'CHA2DS2_VASC', 'GRACE', 'MMSE', 'PHQ9', 'OSA', 'EDSS', 'GCS', 'APGAR', 'BMI'];
const SCREENING_TYPES = ['VISION', 'HEARING', 'DENTAL', 'DERM', 'SLEEP', 'NUTRITION', 'WOUND', 'DIABETIC_FOOT'];

interface Visit {
  id: string;
  patientId: string;
  specialtyCode: string;
  clinicCode: string | null;
  visitDate: string;
  chiefComplaint: string | null;
  assessment: string | null;
  plan: string | null;
  followUpDate: string | null;
  status: string;
}

interface Score {
  id: string;
  patientId: string;
  specialtyCode: string;
  scoreType: string;
  scoreValue: number;
  riskLevel: string | null;
  status: string;
  recordedAt: string | null;
}

interface Screening {
  id: string;
  patientId: string;
  specialtyCode: string;
  screeningType: string;
  result: string | null;
  status: string;
  screenedAt: string | null;
}

interface Procedure {
  id: string;
  patientId: string;
  specialtyCode: string;
  procedureName: string;
  procedureDate: string;
  status: string;
}

interface Followup {
  id: string;
  patientId: string;
  specialtyCode: string;
  dueDate: string;
  status: string;
  notes: string | null;
}

interface RegistryEntry {
  id: string;
  specialtyCode: string;
  registryCode: string;
  patientId: string | null;
  enrolledOn: string;
  status: string;
}

interface ClinicPage {
  id: string;
  specialtyCode: string;
  title: string;
  description: string | null;
  sections: string | null;
  active: boolean;
  status: string;
}

interface Summary {
  completedVisits: number;
  recordedScores: number;
  referredScreenings: number;
  plannedProcedures: number;
  plannedFollowups: number;
  enrolledRegistry: number;
  activePages: number;
}

const emptyVisitForm = {
  patientId: '',
  specialtyCode: '',
  clinicCode: '',
  visitDate: '',
  chiefComplaint: '',
  assessment: '',
  plan: '',
  followUpDate: '',
};
const emptyScoreForm = { patientId: '', specialtyCode: '', scoreType: 'NIHSS', scoreValue: '', riskLevel: '' };
const emptyScreeningForm = { patientId: '', specialtyCode: '', screeningType: 'VISION', result: '' };
const emptyProcedureForm = { patientId: '', specialtyCode: '', procedureName: '', procedureDate: '' };
const emptyFollowupForm = { patientId: '', specialtyCode: '', dueDate: '', notes: '' };
const emptyRegistryForm = { specialtyCode: '', registryCode: '', patientId: '', enrolledOn: '' };
const emptyPageForm = { specialtyCode: '', title: '', description: '', sections: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['COMPLETED', 'REVIEWED', 'ACTIVE', 'ENROLLED'].includes(upper)) return 'success';
  if (['CANCELLED', 'LOST', 'CLOSED', 'INACTIVE'].includes(upper)) return 'critical';
  if (['PLANNED', 'FOLLOW_UP', 'REFERRED', 'RECORDED', 'SCREENED'].includes(upper)) return 'warning';
  return 'neutral';
}

export function SpecialtyClinicsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('visits');
  const [visits, setVisits] = useState<Visit[]>([]);
  const [scores, setScores] = useState<Score[]>([]);
  const [screenings, setScreenings] = useState<Screening[]>([]);
  const [procedures, setProcedures] = useState<Procedure[]>([]);
  const [followups, setFollowups] = useState<Followup[]>([]);
  const [registry, setRegistry] = useState<RegistryEntry[]>([]);
  const [pages, setPages] = useState<ClinicPage[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [visitForm, setVisitForm] = useState(emptyVisitForm);
  const [scoreForm, setScoreForm] = useState(emptyScoreForm);
  const [screeningForm, setScreeningForm] = useState(emptyScreeningForm);
  const [procedureForm, setProcedureForm] = useState(emptyProcedureForm);
  const [followupForm, setFollowupForm] = useState(emptyFollowupForm);
  const [registryForm, setRegistryForm] = useState(emptyRegistryForm);
  const [pageForm, setPageForm] = useState(emptyPageForm);

  const load = useCallback(async () => {
    try {
      const [vi, sc, sn, pr, fu, re, pg, sum] = await Promise.all([
        apiFetch<Visit[]>('/specialty-clinics/visits').catch(() => [] as Visit[]),
        apiFetch<Score[]>('/specialty-clinics/scores').catch(() => [] as Score[]),
        apiFetch<Screening[]>('/specialty-clinics/screenings').catch(() => [] as Screening[]),
        apiFetch<Procedure[]>('/specialty-clinics/procedures').catch(() => [] as Procedure[]),
        apiFetch<Followup[]>('/specialty-clinics/followups').catch(() => [] as Followup[]),
        apiFetch<RegistryEntry[]>('/specialty-clinics/registry').catch(() => [] as RegistryEntry[]),
        apiFetch<ClinicPage[]>('/specialty-clinics/pages').catch(() => [] as ClinicPage[]),
        apiFetch<Summary>('/specialty-clinics/summary').catch(() => null),
      ]);
      setVisits(Array.isArray(vi) ? vi : []);
      setScores(Array.isArray(sc) ? sc : []);
      setScreenings(Array.isArray(sn) ? sn : []);
      setProcedures(Array.isArray(pr) ? pr : []);
      setFollowups(Array.isArray(fu) ? fu : []);
      setRegistry(Array.isArray(re) ? re : []);
      setPages(Array.isArray(pg) ? pg : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load specialty clinics workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['specclinic'], load);

  async function act(path: string, key: string, body: Record<string, unknown> = {}, method = 'POST') {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
      return false;
    } finally {
      setBusy(null);
    }
  }

  async function createVisit() {
    const ok = await act('/specialty-clinics/visits', 'visit', {
      patientId: visitForm.patientId,
      specialtyCode: visitForm.specialtyCode,
      clinicCode: visitForm.clinicCode || null,
      visitDate: visitForm.visitDate,
      chiefComplaint: visitForm.chiefComplaint || null,
      assessment: visitForm.assessment || null,
      plan: visitForm.plan || null,
      followUpDate: visitForm.followUpDate || null,
    });
    if (ok) {
      setVisitForm(emptyVisitForm);
      setNotice('Visit saved.');
    }
  }

  async function createScore() {
    const ok = await act('/specialty-clinics/scores', 'score', {
      patientId: scoreForm.patientId,
      specialtyCode: scoreForm.specialtyCode,
      scoreType: scoreForm.scoreType,
      scoreValue: Number(scoreForm.scoreValue),
      riskLevel: scoreForm.riskLevel || null,
    });
    if (ok) {
      setScoreForm(emptyScoreForm);
      setNotice('Score recorded.');
    }
  }

  async function createScreening() {
    const ok = await act('/specialty-clinics/screenings', 'screening', {
      patientId: screeningForm.patientId,
      specialtyCode: screeningForm.specialtyCode,
      screeningType: screeningForm.screeningType,
      result: screeningForm.result || null,
    });
    if (ok) {
      setScreeningForm(emptyScreeningForm);
      setNotice('Screening recorded.');
    }
  }

  async function createProcedure() {
    const ok = await act('/specialty-clinics/procedures', 'procedure', {
      patientId: procedureForm.patientId,
      specialtyCode: procedureForm.specialtyCode,
      procedureName: procedureForm.procedureName,
      procedureDate: procedureForm.procedureDate,
    });
    if (ok) {
      setProcedureForm(emptyProcedureForm);
      setNotice('Procedure planned.');
    }
  }

  async function createFollowup() {
    const ok = await act('/specialty-clinics/followups', 'followup', {
      patientId: followupForm.patientId,
      specialtyCode: followupForm.specialtyCode,
      dueDate: followupForm.dueDate,
      notes: followupForm.notes || null,
    });
    if (ok) {
      setFollowupForm(emptyFollowupForm);
      setNotice('Follow-up scheduled.');
    }
  }

  async function createRegistry() {
    const ok = await act('/specialty-clinics/registry', 'registry', {
      specialtyCode: registryForm.specialtyCode,
      registryCode: registryForm.registryCode,
      patientId: registryForm.patientId || null,
      enrolledOn: registryForm.enrolledOn || null,
    });
    if (ok) {
      setRegistryForm(emptyRegistryForm);
      setNotice('Registry enrollment saved.');
    }
  }

  async function createPage() {
    const ok = await act('/specialty-clinics/pages', 'page', {
      specialtyCode: pageForm.specialtyCode,
      title: pageForm.title,
      description: pageForm.description || null,
      sections: pageForm.sections || null,
    });
    if (ok) {
      setPageForm(emptyPageForm);
      setNotice('Clinic page created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Completed visits', value: String(summary.completedVisits ?? 0) },
        { label: 'Recorded scores', value: String(summary.recordedScores ?? 0) },
        { label: 'Referred screenings', value: String(summary.referredScreenings ?? 0) },
        { label: 'Planned procedures', value: String(summary.plannedProcedures ?? 0) },
        { label: 'Planned follow-ups', value: String(summary.plannedFollowups ?? 0) },
        { label: 'Enrolled registry', value: String(summary.enrolledRegistry ?? 0) },
        { label: 'Active pages', value: String(summary.activePages ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Specialty Clinics Depth')}
        description="Specialty clinic visits, clinical scores, screenings, procedures, follow-ups, registries and clinic pages."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        {summary ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))', gap: 10 }}>
            {cards.map((card) => (
              <ContentPanel key={card.label}>
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{card.label}</div>
                <div style={{ fontSize: 20, fontWeight: 600 }}>{card.value}</div>
              </ContentPanel>
            ))}
          </div>
        ) : null}

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="visits">Visits</TabsTrigger>
            <TabsTrigger value="scores">Scores</TabsTrigger>
            <TabsTrigger value="screenings">Screenings</TabsTrigger>
            <TabsTrigger value="procedures">Procedures</TabsTrigger>
            <TabsTrigger value="followups">Follow-ups</TabsTrigger>
            <TabsTrigger value="registry">Registry</TabsTrigger>
            <TabsTrigger value="pages">Clinic pages</TabsTrigger>
          </TabsList>

          <TabsContent value="visits">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Specialty</TableHead>
                      <TableHead>Visit date</TableHead>
                      <TableHead>Complaint</TableHead>
                      <TableHead>Assessment</TableHead>
                      <TableHead>Follow-up</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {visits.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No specialty visits recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {visits.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>
                          <a href={`/specialties/${encodeURIComponent(row.specialtyCode)}`}>{row.specialtyCode}</a>
                        </TableCell>
                        <TableCell>{row.visitDate}</TableCell>
                        <TableCell>{row.chiefComplaint ?? '-'}</TableCell>
                        <TableCell>{row.assessment ?? '-'}</TableCell>
                        <TableCell>{row.followUpDate ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="specclinic:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'FOLLOW_UP' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `visit-${row.id}`}
                                  onClick={() => void act(`/specialty-clinics/visits/${row.id}/status`, `visit-${row.id}`, { status: 'FOLLOW_UP' }, 'PATCH')}
                                >
                                  Mark follow-up
                                </Button>
                              ) : null}
                              {row.status !== 'REFERRED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `visit-${row.id}`}
                                  onClick={() => void act(`/specialty-clinics/visits/${row.id}/status`, `visit-${row.id}`, { status: 'REFERRED' }, 'PATCH')}
                                >
                                  Refer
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

              <Can anyOf="specclinic:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New specialty visit</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Visit patient ID" value={visitForm.patientId} onChange={(e) => setVisitForm({ ...visitForm, patientId: e.target.value })} />
                      <Input label="Specialty code" value={visitForm.specialtyCode} onChange={(e) => setVisitForm({ ...visitForm, specialtyCode: e.target.value })} />
                      <Input label="Clinic code" value={visitForm.clinicCode} onChange={(e) => setVisitForm({ ...visitForm, clinicCode: e.target.value })} />
                      <Input label="Visit date" type="date" value={visitForm.visitDate} onChange={(e) => setVisitForm({ ...visitForm, visitDate: e.target.value })} />
                      <Input label="Follow-up date" type="date" value={visitForm.followUpDate} onChange={(e) => setVisitForm({ ...visitForm, followUpDate: e.target.value })} />
                    </div>
                    <Input label="Chief complaint" value={visitForm.chiefComplaint} onChange={(e) => setVisitForm({ ...visitForm, chiefComplaint: e.target.value })} />
                    <Textarea aria-label="Structured assessment" rows={2} value={visitForm.assessment} onChange={(e) => setVisitForm({ ...visitForm, assessment: e.target.value })} />
                    <Textarea aria-label="Structured plan" rows={2} value={visitForm.plan} onChange={(e) => setVisitForm({ ...visitForm, plan: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'visit' || !visitForm.patientId.trim() || !visitForm.specialtyCode.trim() || !visitForm.visitDate}
                        onClick={() => void createVisit()}
                      >
                        Create visit
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="scores">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Specialty</TableHead>
                      <TableHead>Score type</TableHead>
                      <TableHead>Value</TableHead>
                      <TableHead>Risk</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {scores.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No scores recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {scores.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.specialtyCode}</TableCell>
                        <TableCell>{row.scoreType}</TableCell>
                        <TableCell>{row.scoreValue}</TableCell>
                        <TableCell>{row.riskLevel ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="specclinic:write:case">
                            {row.status === 'RECORDED' ? (
                              <Button
                                size="sm"
                                disabled={busy === `score-${row.id}`}
                                onClick={() => void act(`/specialty-clinics/scores/${row.id}/status`, `score-${row.id}`, { status: 'REVIEWED' }, 'PATCH')}
                              >
                                Mark reviewed
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="specclinic:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record score</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Score patient ID" value={scoreForm.patientId} onChange={(e) => setScoreForm({ ...scoreForm, patientId: e.target.value })} />
                    <Input label="Score specialty code" value={scoreForm.specialtyCode} onChange={(e) => setScoreForm({ ...scoreForm, specialtyCode: e.target.value })} />
                    <Select label="Score type" value={scoreForm.scoreType} onChange={(e) => setScoreForm({ ...scoreForm, scoreType: e.target.value })}>
                      {SCORE_TYPES.map((s) => (
                        <option key={s} value={s}>
                          {s}
                        </option>
                      ))}
                    </Select>
                    <Input label="Score value" value={scoreForm.scoreValue} onChange={(e) => setScoreForm({ ...scoreForm, scoreValue: e.target.value })} />
                    <Input label="Risk level" value={scoreForm.riskLevel} onChange={(e) => setScoreForm({ ...scoreForm, riskLevel: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'score' || !scoreForm.patientId.trim() || !scoreForm.specialtyCode.trim() || !scoreForm.scoreValue.trim()}
                      onClick={() => void createScore()}
                    >
                      Record score
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="screenings">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Specialty</TableHead>
                      <TableHead>Screening</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {screenings.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No screenings recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {screenings.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.specialtyCode}</TableCell>
                        <TableCell>{row.screeningType}</TableCell>
                        <TableCell>{row.result ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="specclinic:write:case">
                            {row.status === 'SCREENED' ? (
                              <Button
                                size="sm"
                                disabled={busy === `screening-${row.id}`}
                                onClick={() => void act(`/specialty-clinics/screenings/${row.id}/status`, `screening-${row.id}`, { status: 'REFERRED' }, 'PATCH')}
                              >
                                Refer
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="specclinic:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record screening</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Screening patient ID" value={screeningForm.patientId} onChange={(e) => setScreeningForm({ ...screeningForm, patientId: e.target.value })} />
                    <Input label="Screening specialty code" value={screeningForm.specialtyCode} onChange={(e) => setScreeningForm({ ...screeningForm, specialtyCode: e.target.value })} />
                    <Select label="Screening type" value={screeningForm.screeningType} onChange={(e) => setScreeningForm({ ...screeningForm, screeningType: e.target.value })}>
                      {SCREENING_TYPES.map((s) => (
                        <option key={s} value={s}>
                          {s}
                        </option>
                      ))}
                    </Select>
                    <Input label="Screening result" value={screeningForm.result} onChange={(e) => setScreeningForm({ ...screeningForm, result: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'screening' || !screeningForm.patientId.trim() || !screeningForm.specialtyCode.trim()}
                      onClick={() => void createScreening()}
                    >
                      Record screening
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="procedures">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Specialty</TableHead>
                      <TableHead>Procedure</TableHead>
                      <TableHead>Date</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {procedures.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No procedures planned.</TableCell>
                      </TableRow>
                    ) : null}
                    {procedures.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.specialtyCode}</TableCell>
                        <TableCell>{row.procedureName}</TableCell>
                        <TableCell>{row.procedureDate}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="specclinic:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PLANNED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `procedure-${row.id}`}
                                    onClick={() => void act(`/specialty-clinics/procedures/${row.id}/status`, `procedure-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `procedure-${row.id}`}
                                    onClick={() => void act(`/specialty-clinics/procedures/${row.id}/status`, `procedure-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                  >
                                    Cancel
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="specclinic:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Plan procedure</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Procedure patient ID" value={procedureForm.patientId} onChange={(e) => setProcedureForm({ ...procedureForm, patientId: e.target.value })} />
                    <Input label="Procedure specialty code" value={procedureForm.specialtyCode} onChange={(e) => setProcedureForm({ ...procedureForm, specialtyCode: e.target.value })} />
                    <Input label="Procedure name" value={procedureForm.procedureName} onChange={(e) => setProcedureForm({ ...procedureForm, procedureName: e.target.value })} />
                    <Input label="Procedure date" type="date" value={procedureForm.procedureDate} onChange={(e) => setProcedureForm({ ...procedureForm, procedureDate: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={
                        busy === 'procedure' ||
                        !procedureForm.patientId.trim() ||
                        !procedureForm.specialtyCode.trim() ||
                        !procedureForm.procedureName.trim() ||
                        !procedureForm.procedureDate
                      }
                      onClick={() => void createProcedure()}
                    >
                      Plan procedure
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="followups">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Specialty</TableHead>
                      <TableHead>Due date</TableHead>
                      <TableHead>Notes</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {followups.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No follow-ups scheduled.</TableCell>
                      </TableRow>
                    ) : null}
                    {followups.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.specialtyCode}</TableCell>
                        <TableCell>{row.dueDate}</TableCell>
                        <TableCell>{row.notes ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="specclinic:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PLANNED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `followup-${row.id}`}
                                    onClick={() => void act(`/specialty-clinics/followups/${row.id}/status`, `followup-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `followup-${row.id}`}
                                    onClick={() => void act(`/specialty-clinics/followups/${row.id}/status`, `followup-${row.id}`, { status: 'LOST' }, 'PATCH')}
                                  >
                                    Mark lost
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="specclinic:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Schedule follow-up</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Follow-up patient ID" value={followupForm.patientId} onChange={(e) => setFollowupForm({ ...followupForm, patientId: e.target.value })} />
                    <Input label="Follow-up specialty code" value={followupForm.specialtyCode} onChange={(e) => setFollowupForm({ ...followupForm, specialtyCode: e.target.value })} />
                    <Input label="Due date" type="date" value={followupForm.dueDate} onChange={(e) => setFollowupForm({ ...followupForm, dueDate: e.target.value })} />
                    <Input label="Follow-up notes" value={followupForm.notes} onChange={(e) => setFollowupForm({ ...followupForm, notes: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'followup' || !followupForm.patientId.trim() || !followupForm.specialtyCode.trim() || !followupForm.dueDate}
                      onClick={() => void createFollowup()}
                    >
                      Schedule follow-up
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="registry">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Specialty</TableHead>
                      <TableHead>Registry</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Enrolled on</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {registry.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No registry enrollments.</TableCell>
                      </TableRow>
                    ) : null}
                    {registry.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.specialtyCode}</TableCell>
                        <TableCell>{row.registryCode}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.enrolledOn}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="specclinic:manage:registry">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ENROLLED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `registry-${row.id}`}
                                  onClick={() => void act(`/specialty-clinics/registry/${row.id}/status`, `registry-${row.id}`, { status: 'FOLLOW_UP' }, 'PATCH')}
                                >
                                  Follow-up
                                </Button>
                              ) : null}
                              {row.status !== 'CLOSED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `registry-${row.id}`}
                                  onClick={() => void act(`/specialty-clinics/registry/${row.id}/status`, `registry-${row.id}`, { status: 'CLOSED' }, 'PATCH')}
                                >
                                  Close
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

              <Can anyOf="specclinic:manage:registry">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Enroll in registry</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Registry specialty code" value={registryForm.specialtyCode} onChange={(e) => setRegistryForm({ ...registryForm, specialtyCode: e.target.value })} />
                    <Input label="Registry code" value={registryForm.registryCode} onChange={(e) => setRegistryForm({ ...registryForm, registryCode: e.target.value })} />
                    <Input label="Registry patient ID" value={registryForm.patientId} onChange={(e) => setRegistryForm({ ...registryForm, patientId: e.target.value })} />
                    <Input label="Enrolled on" type="date" value={registryForm.enrolledOn} onChange={(e) => setRegistryForm({ ...registryForm, enrolledOn: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'registry' || !registryForm.specialtyCode.trim() || !registryForm.registryCode.trim()}
                      onClick={() => void createRegistry()}
                    >
                      Enroll registry
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="pages">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Specialty</TableHead>
                      <TableHead>Title</TableHead>
                      <TableHead>Description</TableHead>
                      <TableHead>Sections</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {pages.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No clinic pages configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {pages.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>
                          <a href={`/specialties/${encodeURIComponent(row.specialtyCode)}`}>{row.specialtyCode}</a>
                        </TableCell>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.description ?? '-'}</TableCell>
                        <TableCell>{row.sections ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="specclinic:write:case">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `page-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/specialty-clinics/pages/${row.id}/status`,
                                  `page-${row.id}`,
                                  { status: row.active ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.active ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="specclinic:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New clinic page</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Page specialty code" value={pageForm.specialtyCode} onChange={(e) => setPageForm({ ...pageForm, specialtyCode: e.target.value })} />
                    <Input label="Page title" value={pageForm.title} onChange={(e) => setPageForm({ ...pageForm, title: e.target.value })} />
                    <Input label="Page description" value={pageForm.description} onChange={(e) => setPageForm({ ...pageForm, description: e.target.value })} />
                    <Input label="Page sections" value={pageForm.sections} onChange={(e) => setPageForm({ ...pageForm, sections: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'page' || !pageForm.specialtyCode.trim() || !pageForm.title.trim()}
                      onClick={() => void createPage()}
                    >
                      Create clinic page
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>
        </Tabs>
      </Stack>
    </div>
  );
}
