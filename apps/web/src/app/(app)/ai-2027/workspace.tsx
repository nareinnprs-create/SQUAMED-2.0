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
import type { PickerOption } from '@/components/pickers/types';
import { EntityPicker } from '@/components/ux/entity-picker';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const LETTER_TYPES = ['DISCHARGE', 'REFERRAL'];
const CAMPAIGN_TYPES = ['APPOINTMENT_REMINDER', 'MEDICATION_ADHERENCE', 'SCREENING', 'FOLLOW_UP', 'VACCINATION'];
const CHANNELS = ['WHATSAPP', 'SMS', 'IVR', 'APP'];
const IMAGING_PRIORITIES = ['ROUTINE', 'URGENT', 'STAT'];

interface AmbientSession {
  id: string;
  patientId: string | null;
  encounterId: string | null;
  languageCode: string;
  status: string;
  transcript: string | null;
  clinicianAttested: boolean;
  attestedBy: string | null;
  attestedAt: string | null;
}

interface CopilotQuery {
  id: string;
  patientId: string | null;
  question: string;
  answer: string | null;
  citations: string | null;
  status: string;
}

interface HandoverSummary {
  id: string;
  patientId: string | null;
  ward: string | null;
  shift: string | null;
  summary: string | null;
  status: string;
}

interface TriagePrediction {
  id: string;
  patientId: string | null;
  inputSummary: string | null;
  predictedLevel: string;
  confidence: number | null;
  status: string;
}

interface SepsisScore {
  id: string;
  patientId: string | null;
  score: number;
  risk: string;
  status: string;
}

interface LetterDraft {
  id: string;
  patientId: string | null;
  letterType: string;
  languageCode: string;
  content: string | null;
  status: string;
}

interface EngagementRun {
  id: string;
  patientId: string | null;
  campaignType: string;
  channel: string;
  languageCode: string;
  status: string;
  scheduledAt: string | null;
}

interface TrialMatch {
  id: string;
  patientId: string | null;
  trialCode: string;
  criteriaSummary: string | null;
  matchScore: number | null;
  status: string;
}

interface ImagingRoute {
  id: string;
  patientId: string | null;
  studyUid: string | null;
  priority: string;
  modelCode: string | null;
  status: string;
  routedAt: string | null;
}

interface Summary {
  ambientSessions: number;
  attestedSessions: number;
  copilotQueries: number;
  escalatedQueries: number;
  handoverDrafts: number;
  approvedHandovers: number;
  triageSuggestions: number;
  sepsisComputed: number;
  sepsisEscalated: number;
  letterDrafts: number;
  approvedLetters: number;
  engagementQueued: number;
  trialMatches: number;
  imagingQueued: number;
}

const emptyAmbientForm = { patientId: '', encounterId: '', languageCode: 'en', transcript: '' };
const emptyCopilotForm = { patientId: '', question: '' };
const emptyHandoverForm = { patientId: '', ward: '', shift: '', summary: '' };
const emptyTriageForm = { patientId: '', inputSummary: '' };
const emptySepsisForm = { patientId: '', score: '' };
const emptyLetterForm = { patientId: '', letterType: 'DISCHARGE', languageCode: 'en', content: '' };
const emptyEngagementForm = { patientId: '', campaignType: 'APPOINTMENT_REMINDER', channel: 'WHATSAPP', languageCode: 'en' };
const emptyTrialForm = { patientId: '', trialCode: '', criteriaSummary: '' };
const emptyImagingForm = { patientId: '', studyUid: '', priority: 'ROUTINE', modelCode: '' };

function PatientPickerField({
  apiFetch,
  label,
  value,
  onChange,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  label: string;
  value: string;
  onChange: (id: string) => void;
}) {
  const [selected, setSelected] = useState<PickerOption | null>(null);
  return (
    <EntityPicker
      apiFetch={apiFetch}
      kind="patients"
      label={label}
      value={selected && selected.id === value ? selected : null}
      onChange={(option) => {
        setSelected(option);
        onChange(option?.id ?? '');
      }}
    />
  );
}

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ATTESTED', 'APPROVED', 'ANSWERED', 'ACCEPTED', 'REVIEWED', 'SENT', 'ENROLLED', 'REPORTED', 'ROUTED'].includes(upper)) {
    return 'success';
  }
  if (['REJECTED', 'FAILED', 'ESCALATED', 'OVERRIDDEN'].includes(upper)) return 'critical';
  if (['RECORDING', 'TRANSCRIBED', 'DRAFT', 'SUGGESTED', 'COMPUTED', 'QUEUED'].includes(upper)) return 'warning';
  return 'neutral';
}

function shortId(value: string | null): string {
  return value ? value.slice(0, 8) : '-';
}

export function Ai2027Workspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('ambient');
  const [ambient, setAmbient] = useState<AmbientSession[]>([]);
  const [queries, setQueries] = useState<CopilotQuery[]>([]);
  const [handovers, setHandovers] = useState<HandoverSummary[]>([]);
  const [triage, setTriage] = useState<TriagePrediction[]>([]);
  const [sepsis, setSepsis] = useState<SepsisScore[]>([]);
  const [letters, setLetters] = useState<LetterDraft[]>([]);
  const [engagement, setEngagement] = useState<EngagementRun[]>([]);
  const [trials, setTrials] = useState<TrialMatch[]>([]);
  const [imaging, setImaging] = useState<ImagingRoute[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [attestedBy, setAttestedBy] = useState('');

  const [ambientForm, setAmbientForm] = useState(emptyAmbientForm);
  const [copilotForm, setCopilotForm] = useState(emptyCopilotForm);
  const [handoverForm, setHandoverForm] = useState(emptyHandoverForm);
  const [triageForm, setTriageForm] = useState(emptyTriageForm);
  const [sepsisForm, setSepsisForm] = useState(emptySepsisForm);
  const [letterForm, setLetterForm] = useState(emptyLetterForm);
  const [engagementForm, setEngagementForm] = useState(emptyEngagementForm);
  const [trialForm, setTrialForm] = useState(emptyTrialForm);
  const [imagingForm, setImagingForm] = useState(emptyImagingForm);

  const load = useCallback(async () => {
    try {
      const [amb, qry, hnd, tri, sep, let_, eng, trl, img, sum] = await Promise.all([
        apiFetch<AmbientSession[]>('/ai-2027/ambient-sessions').catch(() => [] as AmbientSession[]),
        apiFetch<CopilotQuery[]>('/ai-2027/copilot-queries').catch(() => [] as CopilotQuery[]),
        apiFetch<HandoverSummary[]>('/ai-2027/handover-summaries').catch(() => [] as HandoverSummary[]),
        apiFetch<TriagePrediction[]>('/ai-2027/triage-predictions').catch(() => [] as TriagePrediction[]),
        apiFetch<SepsisScore[]>('/ai-2027/sepsis-scores').catch(() => [] as SepsisScore[]),
        apiFetch<LetterDraft[]>('/ai-2027/letter-drafts').catch(() => [] as LetterDraft[]),
        apiFetch<EngagementRun[]>('/ai-2027/engagement-runs').catch(() => [] as EngagementRun[]),
        apiFetch<TrialMatch[]>('/ai-2027/trial-matches').catch(() => [] as TrialMatch[]),
        apiFetch<ImagingRoute[]>('/ai-2027/imaging-routes').catch(() => [] as ImagingRoute[]),
        apiFetch<Summary>('/ai-2027/summary').catch(() => null),
      ]);
      setAmbient(Array.isArray(amb) ? amb : []);
      setQueries(Array.isArray(qry) ? qry : []);
      setHandovers(Array.isArray(hnd) ? hnd : []);
      setTriage(Array.isArray(tri) ? tri : []);
      setSepsis(Array.isArray(sep) ? sep : []);
      setLetters(Array.isArray(let_) ? let_ : []);
      setEngagement(Array.isArray(eng) ? eng : []);
      setTrials(Array.isArray(trl) ? trl : []);
      setImaging(Array.isArray(img) ? img : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load AI 2027 workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['ai2027'], load);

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

  async function createAmbient() {
    const ok = await act('/ai-2027/ambient-sessions', 'ambient', {
      patientId: ambientForm.patientId.trim() || null,
      encounterId: ambientForm.encounterId.trim() || null,
      languageCode: ambientForm.languageCode,
      transcript: ambientForm.transcript || null,
    });
    if (ok) {
      setAmbientForm(emptyAmbientForm);
      setNotice('Ambient session recorded.');
    }
  }

  async function attestAmbient(id: string) {
    const ok = await act(
      `/ai-2027/ambient-sessions/${id}/status`,
      `ambient-${id}`,
      { status: 'ATTESTED', clinicianAttested: true, attestedBy: attestedBy.trim() },
      'PATCH',
    );
    if (ok) setNotice('Ambient session attested.');
  }

  async function createCopilot() {
    const ok = await act('/ai-2027/copilot-queries', 'copilot', {
      patientId: copilotForm.patientId.trim() || null,
      question: copilotForm.question,
    });
    if (ok) {
      setCopilotForm(emptyCopilotForm);
      setNotice('Copilot query answered.');
    }
  }

  async function createHandover() {
    const ok = await act('/ai-2027/handover-summaries', 'handover', {
      patientId: handoverForm.patientId.trim() || null,
      ward: handoverForm.ward || null,
      shift: handoverForm.shift || null,
      summary: handoverForm.summary || null,
    });
    if (ok) {
      setHandoverForm(emptyHandoverForm);
      setNotice('Handover summary drafted.');
    }
  }

  async function createTriage() {
    const ok = await act('/ai-2027/triage-predictions', 'triage', {
      patientId: triageForm.patientId.trim() || null,
      inputSummary: triageForm.inputSummary || null,
    });
    if (ok) {
      setTriageForm(emptyTriageForm);
      setNotice('Triage suggestion recorded.');
    }
  }

  async function createSepsis() {
    const ok = await act('/ai-2027/sepsis-scores', 'sepsis', {
      patientId: sepsisForm.patientId.trim() || null,
      score: Number(sepsisForm.score),
    });
    if (ok) {
      setSepsisForm(emptySepsisForm);
      setNotice('Sepsis score computed.');
    }
  }

  async function createLetter() {
    const ok = await act('/ai-2027/letter-drafts', 'letter', {
      patientId: letterForm.patientId.trim() || null,
      letterType: letterForm.letterType,
      languageCode: letterForm.languageCode,
      content: letterForm.content || null,
    });
    if (ok) {
      setLetterForm(emptyLetterForm);
      setNotice('Letter draft created.');
    }
  }

  async function createEngagement() {
    const ok = await act('/ai-2027/engagement-runs', 'engagement', {
      patientId: engagementForm.patientId.trim() || null,
      campaignType: engagementForm.campaignType,
      channel: engagementForm.channel,
      languageCode: engagementForm.languageCode,
    });
    if (ok) {
      setEngagementForm(emptyEngagementForm);
      setNotice('Engagement run queued.');
    }
  }

  async function createTrial() {
    const ok = await act('/ai-2027/trial-matches', 'trial', {
      patientId: trialForm.patientId.trim() || null,
      trialCode: trialForm.trialCode,
      criteriaSummary: trialForm.criteriaSummary || null,
    });
    if (ok) {
      setTrialForm(emptyTrialForm);
      setNotice('Trial match suggested.');
    }
  }

  async function createImaging() {
    const ok = await act('/ai-2027/imaging-routes', 'imaging', {
      patientId: imagingForm.patientId.trim() || null,
      studyUid: imagingForm.studyUid || null,
      priority: imagingForm.priority,
      modelCode: imagingForm.modelCode || null,
    });
    if (ok) {
      setImagingForm(emptyImagingForm);
      setNotice('Imaging route queued.');
    }
  }

  const cards = summary
    ? [
        { label: 'Ambient sessions', value: String(summary.ambientSessions ?? 0) },
        { label: 'Attested sessions', value: String(summary.attestedSessions ?? 0) },
        { label: 'Copilot queries', value: String(summary.copilotQueries ?? 0) },
        { label: 'Escalated queries', value: String(summary.escalatedQueries ?? 0) },
        { label: 'Handover drafts', value: String(summary.handoverDrafts ?? 0) },
        { label: 'Approved handovers', value: String(summary.approvedHandovers ?? 0) },
        { label: 'Triage suggestions', value: String(summary.triageSuggestions ?? 0) },
        { label: 'Sepsis computed', value: String(summary.sepsisComputed ?? 0) },
        { label: 'Sepsis escalated', value: String(summary.sepsisEscalated ?? 0) },
        { label: 'Letter drafts', value: String(summary.letterDrafts ?? 0) },
        { label: 'Approved letters', value: String(summary.approvedLetters ?? 0) },
        { label: 'Engagement queued', value: String(summary.engagementQueued ?? 0) },
        { label: 'Trial matches', value: String(summary.trialMatches ?? 0) },
        { label: 'Imaging queued', value: String(summary.imagingQueued ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('AI 2027 Clinical & Automation')}
        description="Rule-based clinical and automation suggestions with human review: ambient scribe, copilot, handover, triage, sepsis, letters, engagement, trials and imaging routing."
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
            <TabsTrigger value="ambient">Ambient</TabsTrigger>
            <TabsTrigger value="copilot">Copilot</TabsTrigger>
            <TabsTrigger value="handover">Handover</TabsTrigger>
            <TabsTrigger value="triage">Triage</TabsTrigger>
            <TabsTrigger value="sepsis">Sepsis</TabsTrigger>
            <TabsTrigger value="letters">Letters</TabsTrigger>
            <TabsTrigger value="engagement">Engagement</TabsTrigger>
            <TabsTrigger value="trials">Trials</TabsTrigger>
            <TabsTrigger value="imaging">Imaging routes</TabsTrigger>
          </TabsList>

          <TabsContent value="ambient">
            <Stack gap={16}>
              <ContentPanel>
                <Input label="Attested by user ID" value={attestedBy} onChange={(e) => setAttestedBy(e.target.value)} />
              </ContentPanel>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Encounter</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Attested by</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {ambient.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No ambient sessions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {ambient.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{shortId(row.encounterId)}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{shortId(row.attestedBy)}</TableCell>
                        <TableCell>
                          <Can anyOf="ai2027:approve:ai">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'RECORDING' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `ambient-${row.id}`}
                                  onClick={() => void act(`/ai-2027/ambient-sessions/${row.id}/status`, `ambient-${row.id}`, { status: 'TRANSCRIBED' }, 'PATCH')}
                                >
                                  Transcribe
                                </Button>
                              ) : null}
                              {row.status !== 'ATTESTED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ambient-${row.id}` || !attestedBy.trim()}
                                  onClick={() => void attestAmbient(row.id)}
                                >
                                  Attest
                                </Button>
                              ) : null}
                              {row.status !== 'REJECTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `ambient-${row.id}`}
                                  onClick={() => void act(`/ai-2027/ambient-sessions/${row.id}/status`, `ambient-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                >
                                  Reject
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

              <Can anyOf="ai2027:write:ai">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record ambient session</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Ambient patient"
                        value={ambientForm.patientId}
                        onChange={(patientId) => setAmbientForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Encounter ID" value={ambientForm.encounterId} onChange={(e) => setAmbientForm({ ...ambientForm, encounterId: e.target.value })} />
                      <Input label="Ambient language" value={ambientForm.languageCode} onChange={(e) => setAmbientForm({ ...ambientForm, languageCode: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Ambient transcript"
                      rows={2}
                      value={ambientForm.transcript}
                      onChange={(e) => setAmbientForm({ ...ambientForm, transcript: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'ambient'} onClick={() => void createAmbient()}>
                        Start ambient session
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="copilot">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Question</TableHead>
                      <TableHead>Answer</TableHead>
                      <TableHead>Citations</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {queries.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No copilot queries recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {queries.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.question}</TableCell>
                        <TableCell>{row.answer ?? '-'}</TableCell>
                        <TableCell>{row.citations ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="ai2027:write:ai">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Ask copilot</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Copilot patient"
                        value={copilotForm.patientId}
                        onChange={(patientId) => setCopilotForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Copilot question" value={copilotForm.question} onChange={(e) => setCopilotForm({ ...copilotForm, question: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'copilot' || !copilotForm.question.trim()} onClick={() => void createCopilot()}>
                        Ask copilot
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="handover">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Ward</TableHead>
                      <TableHead>Shift</TableHead>
                      <TableHead>Summary</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {handovers.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No handover summaries recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {handovers.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.ward ?? '-'}</TableCell>
                        <TableCell>{row.shift ?? '-'}</TableCell>
                        <TableCell>{row.summary ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="ai2027:approve:ai">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `handover-${row.id}`}
                                    onClick={() => void act(`/ai-2027/handover-summaries/${row.id}/status`, `handover-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                  >
                                    Approve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `handover-${row.id}`}
                                    onClick={() => void act(`/ai-2027/handover-summaries/${row.id}/status`, `handover-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                  >
                                    Reject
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

              <Can anyOf="ai2027:write:ai">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Draft handover summary</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Handover patient"
                        value={handoverForm.patientId}
                        onChange={(patientId) => setHandoverForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Ward" value={handoverForm.ward} onChange={(e) => setHandoverForm({ ...handoverForm, ward: e.target.value })} />
                      <Input label="Shift" value={handoverForm.shift} onChange={(e) => setHandoverForm({ ...handoverForm, shift: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Handover summary"
                      rows={2}
                      value={handoverForm.summary}
                      onChange={(e) => setHandoverForm({ ...handoverForm, summary: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'handover'} onClick={() => void createHandover()}>
                        Draft handover
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="triage">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Input summary</TableHead>
                      <TableHead>Predicted level</TableHead>
                      <TableHead>Confidence</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {triage.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No triage predictions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {triage.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.inputSummary ?? '-'}</TableCell>
                        <TableCell>{row.predictedLevel}</TableCell>
                        <TableCell>{row.confidence ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="ai2027:approve:ai">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'SUGGESTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `triage-${row.id}`}
                                    onClick={() => void act(`/ai-2027/triage-predictions/${row.id}/status`, `triage-${row.id}`, { status: 'ACCEPTED' }, 'PATCH')}
                                  >
                                    Accept
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `triage-${row.id}`}
                                    onClick={() => void act(`/ai-2027/triage-predictions/${row.id}/status`, `triage-${row.id}`, { status: 'OVERRIDDEN' }, 'PATCH')}
                                  >
                                    Override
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

              <Can anyOf="ai2027:write:ai">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Suggest triage level</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <PatientPickerField
                      apiFetch={apiFetch}
                      label="Triage patient"
                      value={triageForm.patientId}
                      onChange={(patientId) => setTriageForm((f) => ({ ...f, patientId }))}
                    />
                    <Textarea
                      aria-label="Triage input summary"
                      rows={2}
                      value={triageForm.inputSummary}
                      onChange={(e) => setTriageForm({ ...triageForm, inputSummary: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'triage' || !triageForm.inputSummary.trim()} onClick={() => void createTriage()}>
                        Suggest triage
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="sepsis">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Score</TableHead>
                      <TableHead>Risk</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {sepsis.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No sepsis scores computed.</TableCell>
                      </TableRow>
                    ) : null}
                    {sepsis.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.score}</TableCell>
                        <TableCell>{row.risk}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="ai2027:approve:ai">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'COMPUTED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `sepsis-${row.id}`}
                                  onClick={() => void act(`/ai-2027/sepsis-scores/${row.id}/status`, `sepsis-${row.id}`, { status: 'REVIEWED' }, 'PATCH')}
                                >
                                  Review
                                </Button>
                              ) : null}
                              {row.status !== 'ESCALATED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `sepsis-${row.id}`}
                                  onClick={() => void act(`/ai-2027/sepsis-scores/${row.id}/status`, `sepsis-${row.id}`, { status: 'ESCALATED' }, 'PATCH')}
                                >
                                  Escalate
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

              <Can anyOf="ai2027:write:ai">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Compute sepsis score</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Sepsis patient"
                        value={sepsisForm.patientId}
                        onChange={(patientId) => setSepsisForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Sepsis score" value={sepsisForm.score} onChange={(e) => setSepsisForm({ ...sepsisForm, score: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'sepsis' || !sepsisForm.score.trim()} onClick={() => void createSepsis()}>
                        Compute sepsis score
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="letters">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Content</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {letters.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No letter drafts recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {letters.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.letterType}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>{row.content ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="ai2027:approve:ai">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `letter-${row.id}`}
                                    onClick={() => void act(`/ai-2027/letter-drafts/${row.id}/status`, `letter-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                  >
                                    Approve
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `letter-${row.id}`}
                                    onClick={() => void act(`/ai-2027/letter-drafts/${row.id}/status`, `letter-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                  >
                                    Reject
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

              <Can anyOf="ai2027:write:ai">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Draft clinical letter</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Letter patient"
                        value={letterForm.patientId}
                        onChange={(patientId) => setLetterForm((f) => ({ ...f, patientId }))}
                      />
                      <Select label="Letter type" value={letterForm.letterType} onChange={(e) => setLetterForm({ ...letterForm, letterType: e.target.value })}>
                        {LETTER_TYPES.map((type) => (
                          <option key={type} value={type}>
                            {type}
                          </option>
                        ))}
                      </Select>
                      <Input label="Letter language" value={letterForm.languageCode} onChange={(e) => setLetterForm({ ...letterForm, languageCode: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Letter content"
                      rows={2}
                      value={letterForm.content}
                      onChange={(e) => setLetterForm({ ...letterForm, content: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'letter'} onClick={() => void createLetter()}>
                        Draft letter
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="engagement">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Campaign</TableHead>
                      <TableHead>Channel</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Scheduled at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {engagement.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No engagement runs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {engagement.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.campaignType}</TableCell>
                        <TableCell>{row.channel}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.scheduledAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="ai2027:write:ai">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `engagement-${row.id}`}
                                    onClick={() => void act(`/ai-2027/engagement-runs/${row.id}/status`, `engagement-${row.id}`, { status: 'SENT' }, 'PATCH')}
                                  >
                                    Mark sent
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `engagement-${row.id}`}
                                    onClick={() => void act(`/ai-2027/engagement-runs/${row.id}/status`, `engagement-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                  >
                                    Mark failed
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

              <Can anyOf="ai2027:write:ai">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue engagement run</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <PatientPickerField
                      apiFetch={apiFetch}
                      label="Engagement patient"
                      value={engagementForm.patientId}
                      onChange={(patientId) => setEngagementForm((f) => ({ ...f, patientId }))}
                    />
                    <Select label="Campaign type" value={engagementForm.campaignType} onChange={(e) => setEngagementForm({ ...engagementForm, campaignType: e.target.value })}>
                      {CAMPAIGN_TYPES.map((type) => (
                        <option key={type} value={type}>
                          {type}
                        </option>
                      ))}
                    </Select>
                    <Select label="Engagement channel" value={engagementForm.channel} onChange={(e) => setEngagementForm({ ...engagementForm, channel: e.target.value })}>
                      {CHANNELS.map((channel) => (
                        <option key={channel} value={channel}>
                          {channel}
                        </option>
                      ))}
                    </Select>
                    <Input label="Engagement language" value={engagementForm.languageCode} onChange={(e) => setEngagementForm({ ...engagementForm, languageCode: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'engagement'} onClick={() => void createEngagement()}>
                      Queue engagement
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="trials">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Trial code</TableHead>
                      <TableHead>Criteria summary</TableHead>
                      <TableHead>Match score</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {trials.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No trial matches recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {trials.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.trialCode}</TableCell>
                        <TableCell>{row.criteriaSummary ?? '-'}</TableCell>
                        <TableCell>{row.matchScore ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="ai2027:approve:ai">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'SUGGESTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `trial-${row.id}`}
                                    onClick={() => void act(`/ai-2027/trial-matches/${row.id}/status`, `trial-${row.id}`, { status: 'ENROLLED' }, 'PATCH')}
                                  >
                                    Enroll
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `trial-${row.id}`}
                                    onClick={() => void act(`/ai-2027/trial-matches/${row.id}/status`, `trial-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                  >
                                    Reject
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

              <Can anyOf="ai2027:write:ai">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Suggest trial match</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Trial patient"
                        value={trialForm.patientId}
                        onChange={(patientId) => setTrialForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Trial code" value={trialForm.trialCode} onChange={(e) => setTrialForm({ ...trialForm, trialCode: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Trial criteria summary"
                      rows={2}
                      value={trialForm.criteriaSummary}
                      onChange={(e) => setTrialForm({ ...trialForm, criteriaSummary: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'trial' || !trialForm.trialCode.trim()} onClick={() => void createTrial()}>
                        Suggest trial match
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="imaging">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Study UID</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Model</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Routed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {imaging.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No imaging routes recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {imaging.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.studyUid ?? '-'}</TableCell>
                        <TableCell>{row.priority}</TableCell>
                        <TableCell>{row.modelCode ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.routedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="ai2027:write:ai">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `imaging-${row.id}`}
                                  onClick={() => void act(`/ai-2027/imaging-routes/${row.id}/status`, `imaging-${row.id}`, { status: 'ROUTED' }, 'PATCH')}
                                >
                                  Mark routed
                                </Button>
                              ) : null}
                              {row.status !== 'REPORTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `imaging-${row.id}`}
                                  onClick={() => void act(`/ai-2027/imaging-routes/${row.id}/status`, `imaging-${row.id}`, { status: 'REPORTED' }, 'PATCH')}
                                >
                                  Mark reported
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

              <Can anyOf="ai2027:write:ai">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue imaging route</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Imaging patient"
                        value={imagingForm.patientId}
                        onChange={(patientId) => setImagingForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Study UID" value={imagingForm.studyUid} onChange={(e) => setImagingForm({ ...imagingForm, studyUid: e.target.value })} />
                      <Select label="Imaging priority" value={imagingForm.priority} onChange={(e) => setImagingForm({ ...imagingForm, priority: e.target.value })}>
                        {IMAGING_PRIORITIES.map((priority) => (
                          <option key={priority} value={priority}>
                            {priority}
                          </option>
                        ))}
                      </Select>
                      <Input label="Model code" value={imagingForm.modelCode} onChange={(e) => setImagingForm({ ...imagingForm, modelCode: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'imaging'} onClick={() => void createImaging()}>
                        Queue imaging route
                      </Button>
                    </div>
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
