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
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { VideoRoom } from '@/components/telehealth/video-room';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const SESSION_TYPES = ['TELECONSULT', 'FOLLOW_UP', 'REMOTE_REVIEW'];
const CALL_TYPES = ['APPOINTMENT', 'REMINDER', 'RESULT', 'EMERGENCY'];

interface VideoSession {
  id: string;
  patientId: string | null;
  doctorId: string | null;
  sessionType: string;
  roomRef: string | null;
  status: string;
  scheduledAt: string | null;
  startedAt: string | null;
  endedAt: string | null;
}

interface TelephonyCall {
  id: string;
  patientId: string | null;
  phone: string;
  callType: string;
  languageCode: string;
  providerRef: string | null;
  status: string;
  calledAt: string | null;
}

interface Enrollment {
  id: string;
  patientId: string;
  conditionName: string;
  deviceType: string | null;
  status: string;
  enrolledAt: string | null;
}

interface Reading {
  id: string;
  enrollmentId: string | null;
  patientId: string | null;
  metricName: string;
  metricValue: number;
  unit: string | null;
  status: string;
  recordedAt: string | null;
}

interface Recording {
  id: string;
  sessionId: string | null;
  recordingRef: string | null;
  consentRef: string | null;
  status: string;
}

interface Callback {
  id: string;
  callId: string | null;
  callbackRef: string | null;
  status: string;
  receivedAt: string | null;
}

interface Consent {
  id: string;
  patientId: string | null;
  sessionId: string | null;
  languageCode: string;
  status: string;
  capturedAt: string | null;
}

interface Summary {
  scheduledVideoSessions: number;
  inProgressVideoSessions: number;
  completedCalls: number;
  activeEnrollments: number;
  flaggedReadings: number;
  availableRecordings: number;
  pendingCallbacks: number;
  verifiedConsents: number;
}

const emptySessionForm = { patientId: '', sessionType: 'TELECONSULT', roomRef: '' };
const emptyCallForm = { patientId: '', phone: '', callType: 'APPOINTMENT', languageCode: 'en' };
const emptyEnrollmentForm = { patientId: '', conditionName: '', deviceType: '' };
const emptyReadingForm = { enrollmentId: '', patientId: '', metricName: '', metricValue: '', unit: '' };
const emptyRecordingForm = { sessionId: '', recordingRef: '', consentRef: '' };
const emptyCallbackForm = { callId: '', callbackRef: '' };
const emptyConsentForm = { patientId: '', sessionId: '', languageCode: 'en' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['COMPLETED', 'ACTIVE', 'REVIEWED', 'AVAILABLE', 'RECEIVED', 'VERIFIED'].includes(upper)) return 'success';
  if (['CANCELLED', 'FAILED', 'ENDED', 'DELETED'].includes(upper)) return 'critical';
  if (['SCHEDULED', 'QUEUED', 'PENDING', 'PAUSED', 'FLAGGED', 'CAPTURED'].includes(upper)) return 'warning';
  if (['IN_PROGRESS', 'CALLED', 'RECORDED'].includes(upper)) return 'information';
  return 'neutral';
}

function shortId(value: string | null): string {
  return value ? value.slice(0, 8) : '-';
}

export function TelehealthWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('video-sessions');
  const [sessions, setSessions] = useState<VideoSession[]>([]);
  const [calls, setCalls] = useState<TelephonyCall[]>([]);
  const [enrollments, setEnrollments] = useState<Enrollment[]>([]);
  const [readings, setReadings] = useState<Reading[]>([]);
  const [recordings, setRecordings] = useState<Recording[]>([]);
  const [callbacks, setCallbacks] = useState<Callback[]>([]);
  const [consents, setConsents] = useState<Consent[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [activeRoom, setActiveRoom] = useState<{ roomRef: string; consentStatus: string } | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [sessionForm, setSessionForm] = useState(emptySessionForm);
  const [callForm, setCallForm] = useState(emptyCallForm);
  const [enrollmentForm, setEnrollmentForm] = useState(emptyEnrollmentForm);
  const [readingForm, setReadingForm] = useState(emptyReadingForm);
  const [recordingForm, setRecordingForm] = useState(emptyRecordingForm);
  const [callbackForm, setCallbackForm] = useState(emptyCallbackForm);
  const [consentForm, setConsentForm] = useState(emptyConsentForm);

  const load = useCallback(async () => {
    try {
      const [vs, cl, en, rd, rc, cb, cs, sum] = await Promise.all([
        apiFetch<VideoSession[]>('/telehealth/video-sessions').catch(() => [] as VideoSession[]),
        apiFetch<TelephonyCall[]>('/telehealth/calls').catch(() => [] as TelephonyCall[]),
        apiFetch<Enrollment[]>('/telehealth/enrollments').catch(() => [] as Enrollment[]),
        apiFetch<Reading[]>('/telehealth/readings').catch(() => [] as Reading[]),
        apiFetch<Recording[]>('/telehealth/recordings').catch(() => [] as Recording[]),
        apiFetch<Callback[]>('/telehealth/callbacks').catch(() => [] as Callback[]),
        apiFetch<Consent[]>('/telehealth/consents').catch(() => [] as Consent[]),
        apiFetch<Summary>('/telehealth/summary').catch(() => null),
      ]);
      setSessions(Array.isArray(vs) ? vs : []);
      setCalls(Array.isArray(cl) ? cl : []);
      setEnrollments(Array.isArray(en) ? en : []);
      setReadings(Array.isArray(rd) ? rd : []);
      setRecordings(Array.isArray(rc) ? rc : []);
      setCallbacks(Array.isArray(cb) ? cb : []);
      setConsents(Array.isArray(cs) ? cs : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load telehealth workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['clinicaltele'], load);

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

  async function createSession() {
    const ok = await act('/telehealth/video-sessions', 'session', {
      patientId: sessionForm.patientId.trim() || null,
      sessionType: sessionForm.sessionType,
      roomRef: sessionForm.roomRef.trim() || null,
    });
    if (ok) {
      setSessionForm(emptySessionForm);
      setNotice('Video session scheduled.');
    }
  }

  async function createCall() {
    const ok = await act('/telehealth/calls', 'call', {
      patientId: callForm.patientId.trim() || null,
      phone: callForm.phone,
      callType: callForm.callType,
      languageCode: callForm.languageCode,
    });
    if (ok) {
      setCallForm(emptyCallForm);
      setNotice('Call queued.');
    }
  }

  async function createEnrollment() {
    const ok = await act('/telehealth/enrollments', 'enrollment', {
      patientId: enrollmentForm.patientId,
      conditionName: enrollmentForm.conditionName,
      deviceType: enrollmentForm.deviceType || null,
    });
    if (ok) {
      setEnrollmentForm(emptyEnrollmentForm);
      setNotice('Patient enrolled in remote monitoring.');
    }
  }

  async function createReading() {
    const ok = await act('/telehealth/readings', 'reading', {
      enrollmentId: readingForm.enrollmentId.trim() || null,
      patientId: readingForm.patientId.trim() || null,
      metricName: readingForm.metricName,
      metricValue: Number(readingForm.metricValue),
      unit: readingForm.unit || null,
    });
    if (ok) {
      setReadingForm(emptyReadingForm);
      setNotice('Reading recorded.');
    }
  }

  async function createRecording() {
    const ok = await act('/telehealth/recordings', 'recording', {
      sessionId: recordingForm.sessionId.trim() || null,
      recordingRef: recordingForm.recordingRef || null,
      consentRef: recordingForm.consentRef || null,
    });
    if (ok) {
      setRecordingForm(emptyRecordingForm);
      setNotice('Recording saved.');
    }
  }

  async function createCallback() {
    const ok = await act('/telehealth/callbacks', 'callback', {
      callId: callbackForm.callId.trim() || null,
      callbackRef: callbackForm.callbackRef || null,
    });
    if (ok) {
      setCallbackForm(emptyCallbackForm);
      setNotice('Callback logged.');
    }
  }

  async function createConsent() {
    const ok = await act('/telehealth/consents', 'consent', {
      patientId: consentForm.patientId.trim() || null,
      sessionId: consentForm.sessionId.trim() || null,
      languageCode: consentForm.languageCode,
    });
    if (ok) {
      setConsentForm(emptyConsentForm);
      setNotice('Consent captured.');
    }
  }

  function joinRoom(row: VideoSession) {
    const consent = consents.find((c) => c.sessionId === row.id);
    setActiveRoom({ roomRef: row.roomRef ?? `room-${row.id.slice(0, 8)}`, consentStatus: consent?.status ?? 'CAPTURED' });
  }

  const cards = summary
    ? [
        { label: 'Scheduled video sessions', value: String(summary.scheduledVideoSessions ?? 0) },
        { label: 'In-progress video sessions', value: String(summary.inProgressVideoSessions ?? 0) },
        { label: 'Completed calls', value: String(summary.completedCalls ?? 0) },
        { label: 'Active enrollments', value: String(summary.activeEnrollments ?? 0) },
        { label: 'Flagged readings', value: String(summary.flaggedReadings ?? 0) },
        { label: 'Available recordings', value: String(summary.availableRecordings ?? 0) },
        { label: 'Pending callbacks', value: String(summary.pendingCallbacks ?? 0) },
        { label: 'Verified consents', value: String(summary.verifiedConsents ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Telehealth Video, Telephony & Remote Monitoring')}
        description="Video consultations, telephony calls, remote monitoring enrollments, readings, recordings, callbacks and telehealth consent."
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

        {activeRoom ? (
          <VideoRoom
            roomRef={activeRoom.roomRef}
            consentStatus={activeRoom.consentStatus}
            onEnd={() => setActiveRoom(null)}
          />
        ) : null}

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="video-sessions">Video sessions</TabsTrigger>
            <TabsTrigger value="calls">Calls</TabsTrigger>
            <TabsTrigger value="enrollments">Enrollments</TabsTrigger>
            <TabsTrigger value="readings">Readings</TabsTrigger>
            <TabsTrigger value="recordings">Recordings</TabsTrigger>
            <TabsTrigger value="callbacks">Callbacks</TabsTrigger>
            <TabsTrigger value="consents">Consents</TabsTrigger>
          </TabsList>

          <TabsContent value="video-sessions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Doctor</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Room</TableHead>
                      <TableHead>Scheduled at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {sessions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No video sessions scheduled.</TableCell>
                      </TableRow>
                    ) : null}
                    {sessions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{shortId(row.doctorId)}</TableCell>
                        <TableCell>{row.sessionType}</TableCell>
                        <TableCell>{row.roomRef ?? '-'}</TableCell>
                        <TableCell>{row.scheduledAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {row.status === 'IN_PROGRESS' ? (
                              <Button size="sm" variant="outline" onClick={() => joinRoom(row)}>
                                Join room
                              </Button>
                            ) : null}
                            <Can anyOf="clinicaltele:manage:session">
                              {row.status === 'SCHEDULED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `vs-${row.id}`}
                                    onClick={() => void act(`/telehealth/video-sessions/${row.id}/status`, `vs-${row.id}`, { status: 'IN_PROGRESS' }, 'PATCH')}
                                  >
                                    Start
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `vs-${row.id}`}
                                    onClick={() => void act(`/telehealth/video-sessions/${row.id}/status`, `vs-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                  >
                                    Cancel
                                  </Button>
                                </>
                              ) : null}
                              {row.status === 'IN_PROGRESS' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `vs-${row.id}`}
                                  onClick={() => void act(`/telehealth/video-sessions/${row.id}/status`, `vs-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete
                                </Button>
                              ) : null}
                            </Can>
                          </div>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="clinicaltele:write:tele">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Schedule video session</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Video patient ID" value={sessionForm.patientId} onChange={(e) => setSessionForm({ ...sessionForm, patientId: e.target.value })} />
                      <Select label="Session type" value={sessionForm.sessionType} onChange={(e) => setSessionForm({ ...sessionForm, sessionType: e.target.value })}>
                        {SESSION_TYPES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                      <Input label="Room reference" value={sessionForm.roomRef} onChange={(e) => setSessionForm({ ...sessionForm, roomRef: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'session'} onClick={() => void createSession()}>
                        Schedule video session
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="calls">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Phone</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Called at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {calls.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No telephony calls recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {calls.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.phone}</TableCell>
                        <TableCell>{row.callType}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.calledAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="clinicaltele:write:tele">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `call-${row.id}`}
                                    onClick={() => void act(`/telehealth/calls/${row.id}/status`, `call-${row.id}`, { status: 'CALLED' }, 'PATCH')}
                                  >
                                    Mark called
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `call-${row.id}`}
                                    onClick={() => void act(`/telehealth/calls/${row.id}/status`, `call-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                  >
                                    Mark failed
                                  </Button>
                                </>
                              ) : null}
                              {row.status === 'CALLED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `call-${row.id}`}
                                    onClick={() => void act(`/telehealth/calls/${row.id}/status`, `call-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `call-${row.id}`}
                                    onClick={() => void act(`/telehealth/calls/${row.id}/status`, `call-${row.id}`, { status: 'FAILED' }, 'PATCH')}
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

              <Can anyOf="clinicaltele:write:tele">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue call</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Call patient ID" value={callForm.patientId} onChange={(e) => setCallForm({ ...callForm, patientId: e.target.value })} />
                      <Input label="Call phone" value={callForm.phone} onChange={(e) => setCallForm({ ...callForm, phone: e.target.value })} />
                      <Select label="Call type" value={callForm.callType} onChange={(e) => setCallForm({ ...callForm, callType: e.target.value })}>
                        {CALL_TYPES.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Input label="Call language" value={callForm.languageCode} onChange={(e) => setCallForm({ ...callForm, languageCode: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'call' || !callForm.phone.trim()} onClick={() => void createCall()}>
                        Queue call
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="enrollments">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Condition</TableHead>
                      <TableHead>Device</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Enrolled at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {enrollments.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No remote monitoring enrollments.</TableCell>
                      </TableRow>
                    ) : null}
                    {enrollments.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{row.conditionName}</TableCell>
                        <TableCell>{row.deviceType ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.enrolledAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="clinicaltele:write:tele">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `enr-${row.id}`}
                                  onClick={() => void act(`/telehealth/enrollments/${row.id}/status`, `enr-${row.id}`, { status: 'PAUSED' }, 'PATCH')}
                                >
                                  Pause
                                </Button>
                              ) : null}
                              {row.status === 'PAUSED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `enr-${row.id}`}
                                  onClick={() => void act(`/telehealth/enrollments/${row.id}/status`, `enr-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                                >
                                  Resume
                                </Button>
                              ) : null}
                              {row.status !== 'ENDED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `enr-${row.id}`}
                                  onClick={() => void act(`/telehealth/enrollments/${row.id}/status`, `enr-${row.id}`, { status: 'ENDED' }, 'PATCH')}
                                >
                                  End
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

              <Can anyOf="clinicaltele:write:tele">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Enroll patient</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Enrollment patient ID" value={enrollmentForm.patientId} onChange={(e) => setEnrollmentForm({ ...enrollmentForm, patientId: e.target.value })} />
                      <Input label="Condition name" value={enrollmentForm.conditionName} onChange={(e) => setEnrollmentForm({ ...enrollmentForm, conditionName: e.target.value })} />
                      <Input label="Device type" value={enrollmentForm.deviceType} onChange={(e) => setEnrollmentForm({ ...enrollmentForm, deviceType: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'enrollment' || !enrollmentForm.patientId.trim() || !enrollmentForm.conditionName.trim()}
                        onClick={() => void createEnrollment()}
                      >
                        Enroll patient
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="readings">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Enrollment</TableHead>
                      <TableHead>Metric</TableHead>
                      <TableHead>Value</TableHead>
                      <TableHead>Unit</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Recorded at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {readings.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No remote monitoring readings.</TableCell>
                      </TableRow>
                    ) : null}
                    {readings.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{shortId(row.enrollmentId)}</TableCell>
                        <TableCell>{row.metricName}</TableCell>
                        <TableCell>{row.metricValue}</TableCell>
                        <TableCell>{row.unit ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.recordedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="clinicaltele:write:tele">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'RECORDED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `rd-${row.id}`}
                                  onClick={() => void act(`/telehealth/readings/${row.id}/status`, `rd-${row.id}`, { status: 'FLAGGED' }, 'PATCH')}
                                >
                                  Flag
                                </Button>
                              ) : null}
                              {row.status !== 'REVIEWED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `rd-${row.id}`}
                                  onClick={() => void act(`/telehealth/readings/${row.id}/status`, `rd-${row.id}`, { status: 'REVIEWED' }, 'PATCH')}
                                >
                                  Mark reviewed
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

              <Can anyOf="clinicaltele:write:tele">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record reading</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Reading enrollment ID" value={readingForm.enrollmentId} onChange={(e) => setReadingForm({ ...readingForm, enrollmentId: e.target.value })} />
                      <Input label="Reading patient ID" value={readingForm.patientId} onChange={(e) => setReadingForm({ ...readingForm, patientId: e.target.value })} />
                      <Input label="Metric name" value={readingForm.metricName} onChange={(e) => setReadingForm({ ...readingForm, metricName: e.target.value })} />
                      <Input label="Metric value" value={readingForm.metricValue} onChange={(e) => setReadingForm({ ...readingForm, metricValue: e.target.value })} />
                      <Input label="Unit" value={readingForm.unit} onChange={(e) => setReadingForm({ ...readingForm, unit: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'reading' || !readingForm.metricName.trim() || !readingForm.metricValue.trim()}
                        onClick={() => void createReading()}
                      >
                        Record reading
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="recordings">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Session</TableHead>
                      <TableHead>Recording reference</TableHead>
                      <TableHead>Consent reference</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {recordings.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No video recordings.</TableCell>
                      </TableRow>
                    ) : null}
                    {recordings.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.sessionId)}</TableCell>
                        <TableCell>{row.recordingRef ?? '-'}</TableCell>
                        <TableCell>{row.consentRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="clinicaltele:write:tele">
                            {row.status === 'AVAILABLE' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `rec-${row.id}`}
                                onClick={() => void act(`/telehealth/recordings/${row.id}/status`, `rec-${row.id}`, { status: 'DELETED' }, 'PATCH')}
                              >
                                Delete
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="clinicaltele:write:tele">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Save recording</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Recording session ID" value={recordingForm.sessionId} onChange={(e) => setRecordingForm({ ...recordingForm, sessionId: e.target.value })} />
                      <Input label="Recording reference" value={recordingForm.recordingRef} onChange={(e) => setRecordingForm({ ...recordingForm, recordingRef: e.target.value })} />
                      <Input label="Consent reference" value={recordingForm.consentRef} onChange={(e) => setRecordingForm({ ...recordingForm, consentRef: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'recording'} onClick={() => void createRecording()}>
                        Save recording
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="callbacks">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Call</TableHead>
                      <TableHead>Callback reference</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Received at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {callbacks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No callbacks logged.</TableCell>
                      </TableRow>
                    ) : null}
                    {callbacks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.callId)}</TableCell>
                        <TableCell>{row.callbackRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.receivedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="clinicaltele:write:tele">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `cb-${row.id}`}
                                    onClick={() => void act(`/telehealth/callbacks/${row.id}/status`, `cb-${row.id}`, { status: 'RECEIVED' }, 'PATCH')}
                                  >
                                    Mark received
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `cb-${row.id}`}
                                    onClick={() => void act(`/telehealth/callbacks/${row.id}/status`, `cb-${row.id}`, { status: 'FAILED' }, 'PATCH')}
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

              <Can anyOf="clinicaltele:write:tele">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Log callback</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Callback call ID" value={callbackForm.callId} onChange={(e) => setCallbackForm({ ...callbackForm, callId: e.target.value })} />
                      <Input label="Callback reference" value={callbackForm.callbackRef} onChange={(e) => setCallbackForm({ ...callbackForm, callbackRef: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'callback'} onClick={() => void createCallback()}>
                        Log callback
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="consents">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Session</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Captured at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {consents.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No telehealth consents captured.</TableCell>
                      </TableRow>
                    ) : null}
                    {consents.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{shortId(row.patientId)}</TableCell>
                        <TableCell>{shortId(row.sessionId)}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.capturedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="clinicaltele:manage:session">
                            {row.status === 'CAPTURED' ? (
                              <Button
                                size="sm"
                                disabled={busy === `consent-${row.id}`}
                                onClick={() => void act(`/telehealth/consents/${row.id}/status`, `consent-${row.id}`, { status: 'VERIFIED' }, 'PATCH')}
                              >
                                Verify
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="clinicaltele:write:tele">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Capture consent</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Consent patient ID" value={consentForm.patientId} onChange={(e) => setConsentForm({ ...consentForm, patientId: e.target.value })} />
                      <Input label="Consent session ID" value={consentForm.sessionId} onChange={(e) => setConsentForm({ ...consentForm, sessionId: e.target.value })} />
                      <Input label="Consent language" value={consentForm.languageCode} onChange={(e) => setConsentForm({ ...consentForm, languageCode: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'consent'} onClick={() => void createConsent()}>
                        Capture consent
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
