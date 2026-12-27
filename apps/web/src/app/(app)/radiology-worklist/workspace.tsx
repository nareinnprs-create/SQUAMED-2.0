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
import { RadiologyWorklistBoard, type RadiologyWorklistBoardEntry } from '@/components/ux/radiology-worklist-board';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { EntityField, PatientContextBanner, PatientField, StatusBadge, type StatusVariant } from '../frontdesk/journey-ui';

const MODALITIES = ['XRAY', 'CT', 'MRI', 'USG', 'MAMMO', 'PET'];
const PRIORITIES = ['ROUTINE', 'URGENT', 'STAT'];

interface WorklistEntry {
  id: string;
  patientId: string;
  modality: string;
  studyType: string;
  priority: string;
  accessionNo: string;
  status: string;
  scheduledAt: string | null;
}

interface Acquisition {
  id: string;
  worklistId: string | null;
  patientId: string | null;
  studyUid: string | null;
  imageCount: number;
  status: string;
  acquiredAt: string | null;
}

interface ReadingSession {
  id: string;
  worklistId: string | null;
  radiologistId: string | null;
  startedAt: string | null;
  completedAt: string | null;
  status: string;
}

interface Report {
  id: string;
  worklistId: string | null;
  patientId: string | null;
  findings: string | null;
  impression: string | null;
  status: string;
  signedBy: string | null;
  signedAt: string | null;
}

interface DicomLink {
  id: string;
  worklistId: string | null;
  studyUid: string;
  viewerUrl: string | null;
  status: string;
}

interface TeleradHandoff {
  id: string;
  worklistId: string | null;
  remoteRadiologist: string | null;
  status: string;
  sentAt: string | null;
  reportedAt: string | null;
}

interface Summary {
  worklistTotal: number;
  scheduledWorklists: number;
  acquiredWorklists: number;
  readingWorklists: number;
  reportedWorklists: number;
  pendingAcquisitions: number;
  completedAcquisitions: number;
  activeReadingSessions: number;
  draftReports: number;
  signedReports: number;
  linkedDicoms: number;
  teleradSent: number;
  teleradReported: number;
}

const emptyWorklistForm = {
  patientId: '',
  modality: 'XRAY',
  studyType: '',
  priority: 'ROUTINE',
  accessionNo: '',
  scheduledAt: '',
};
const emptyAcquisitionForm = { worklistId: '', studyUid: '', imageCount: '0' };
const emptySessionForm = { worklistId: '', radiologistId: '' };
const emptyReportForm = { worklistId: '', findings: '', impression: '' };
const emptyDicomForm = { worklistId: '', studyUid: '', viewerUrl: '' };
const emptyTeleradForm = { worklistId: '', remoteRadiologist: '' };

function statusTone(status: string): StatusVariant {
  const upper = status.toUpperCase();
  if (['ACQUIRED', 'COMPLETED', 'REPORTED', 'SIGNED', 'LINKED'].includes(upper)) return 'success';
  if (['CANCELLED', 'FAILED', 'UNLINKED'].includes(upper)) return 'critical';
  if (['SCHEDULED', 'PENDING', 'SENT', 'ESCALATED', 'DRAFT', 'AMENDED'].includes(upper)) return 'warning';
  if (['READING', 'IN_PROGRESS'].includes(upper)) return 'information';
  return 'neutral';
}

function optional(value: string): string | null {
  return value.trim() || null;
}

export function RadiologyWorklistWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('worklist');
  const [worklist, setWorklist] = useState<WorklistEntry[]>([]);
  const [acquisitions, setAcquisitions] = useState<Acquisition[]>([]);
  const [sessions, setSessions] = useState<ReadingSession[]>([]);
  const [reports, setReports] = useState<Report[]>([]);
  const [dicomLinks, setDicomLinks] = useState<DicomLink[]>([]);
  const [telerad, setTelerad] = useState<TeleradHandoff[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [worklistForm, setWorklistForm] = useState(emptyWorklistForm);
  const [acquisitionForm, setAcquisitionForm] = useState(emptyAcquisitionForm);
  const [sessionForm, setSessionForm] = useState(emptySessionForm);
  const [reportForm, setReportForm] = useState(emptyReportForm);
  const [dicomForm, setDicomForm] = useState(emptyDicomForm);
  const [teleradForm, setTeleradForm] = useState(emptyTeleradForm);
  const [signerId, setSignerId] = useState('');

  const load = useCallback(async () => {
    try {
      const [wl, acq, sess, rep, dic, tel, sum] = await Promise.all([
        apiFetch<WorklistEntry[]>('/radiology-flow/worklist').catch(() => [] as WorklistEntry[]),
        apiFetch<Acquisition[]>('/radiology-flow/acquisitions').catch(() => [] as Acquisition[]),
        apiFetch<ReadingSession[]>('/radiology-flow/reading-sessions').catch(() => [] as ReadingSession[]),
        apiFetch<Report[]>('/radiology-flow/reports').catch(() => [] as Report[]),
        apiFetch<DicomLink[]>('/radiology-flow/dicom-links').catch(() => [] as DicomLink[]),
        apiFetch<TeleradHandoff[]>('/radiology-flow/telerad').catch(() => [] as TeleradHandoff[]),
        apiFetch<Summary>('/radiology-flow/summary').catch(() => null),
      ]);
      setWorklist(Array.isArray(wl) ? wl : []);
      setAcquisitions(Array.isArray(acq) ? acq : []);
      setSessions(Array.isArray(sess) ? sess : []);
      setReports(Array.isArray(rep) ? rep : []);
      setDicomLinks(Array.isArray(dic) ? dic : []);
      setTelerad(Array.isArray(tel) ? tel : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load radiology worklist');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['radflow'], load);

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

  async function createWorklist() {
    const scheduledAt = worklistForm.scheduledAt
      ? new Date(`${worklistForm.scheduledAt}T09:00:00Z`).toISOString()
      : null;
    const ok = await act('/radiology-flow/worklist', 'worklist', {
      patientId: worklistForm.patientId,
      modality: worklistForm.modality,
      studyType: worklistForm.studyType,
      priority: worklistForm.priority,
      accessionNo: worklistForm.accessionNo,
      scheduledAt,
    });
    if (ok) {
      setWorklistForm(emptyWorklistForm);
      setNotice('Worklist entry scheduled.');
    }
  }

  async function createAcquisition() {
    const ok = await act('/radiology-flow/acquisitions', 'acquisition', {
      worklistId: optional(acquisitionForm.worklistId),
      studyUid: optional(acquisitionForm.studyUid),
      imageCount: Number(acquisitionForm.imageCount || '0'),
    });
    if (ok) {
      setAcquisitionForm(emptyAcquisitionForm);
      setNotice('Acquisition queued.');
    }
  }

  async function createSession() {
    const ok = await act('/radiology-flow/reading-sessions', 'session', {
      worklistId: optional(sessionForm.worklistId),
      radiologistId: optional(sessionForm.radiologistId),
    });
    if (ok) {
      setSessionForm(emptySessionForm);
      setNotice('Reading session started.');
    }
  }

  async function createReport() {
    const ok = await act('/radiology-flow/reports', 'report', {
      worklistId: optional(reportForm.worklistId),
      findings: optional(reportForm.findings),
      impression: optional(reportForm.impression),
    });
    if (ok) {
      setReportForm(emptyReportForm);
      setNotice('Report draft saved.');
    }
  }

  async function createDicomLink() {
    const ok = await act('/radiology-flow/dicom-links', 'dicom', {
      worklistId: optional(dicomForm.worklistId),
      studyUid: dicomForm.studyUid,
      viewerUrl: optional(dicomForm.viewerUrl),
    });
    if (ok) {
      setDicomForm(emptyDicomForm);
      setNotice('DICOM link saved.');
    }
  }

  async function createTelerad() {
    const ok = await act('/radiology-flow/telerad', 'telerad', {
      worklistId: optional(teleradForm.worklistId),
      remoteRadiologist: optional(teleradForm.remoteRadiologist),
    });
    if (ok) {
      setTeleradForm(emptyTeleradForm);
      setNotice('Teleradiology handoff sent.');
    }
  }

  function boardQuickAction(entry: RadiologyWorklistBoardEntry, nextStatus: string) {
    void act(`/radiology-flow/worklist/${entry.id}/status`, entry.id, { status: nextStatus }, 'PATCH');
  }

  const cards = summary
    ? [
        { label: 'Scheduled worklists', value: summary.scheduledWorklists ?? 0 },
        { label: 'Pending acquisitions', value: summary.pendingAcquisitions ?? 0 },
        { label: 'Active reading sessions', value: summary.activeReadingSessions ?? 0 },
        { label: 'Draft reports', value: summary.draftReports ?? 0 },
        { label: 'Signed reports', value: summary.signedReports ?? 0 },
        { label: 'Linked DICOM', value: summary.linkedDicoms ?? 0 },
        { label: 'Telerad sent', value: summary.teleradSent ?? 0 },
        { label: 'Telerad reported', value: summary.teleradReported ?? 0 },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Radiology Worklist & Reading')}
        description="Modality worklist, acquisition, radiologist reading, report signing, DICOM linking and teleradiology handoffs."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <PatientContextBanner />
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
            <TabsTrigger value="worklist">Worklist</TabsTrigger>
            <TabsTrigger value="acquisitions">Acquisitions</TabsTrigger>
            <TabsTrigger value="sessions">Reading sessions</TabsTrigger>
            <TabsTrigger value="reports">Reports</TabsTrigger>
            <TabsTrigger value="dicom">DICOM links</TabsTrigger>
            <TabsTrigger value="telerad">Teleradiology</TabsTrigger>
          </TabsList>

          <TabsContent value="worklist">
            <Stack gap={16}>
              <Can anyOf="radflow:write:rad">
                <RadiologyWorklistBoard entries={worklist} busyId={busy} onQuickAction={boardQuickAction} />
              </Can>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Modality</TableHead>
                      <TableHead>Study</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Accession</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Scheduled</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {worklist.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No worklist entries yet — schedule the first study below.</TableCell>
                      </TableRow>
                    ) : null}
                    {worklist.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.modality}</TableCell>
                        <TableCell>{row.studyType}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.priority)}>{row.priority}</Badge>
                        </TableCell>
                        <TableCell>{row.accessionNo}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.scheduledAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="radflow:write:rad">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'SCHEDULED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `wl-${row.id}`}
                                  onClick={() => void act(`/radiology-flow/worklist/${row.id}/status`, `wl-${row.id}`, { status: 'ACQUIRED' }, 'PATCH')}
                                >
                                  Mark acquired
                                </Button>
                              ) : null}
                              {row.status === 'ACQUIRED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `wl-${row.id}`}
                                  onClick={() => void act(`/radiology-flow/worklist/${row.id}/status`, `wl-${row.id}`, { status: 'READING' }, 'PATCH')}
                                >
                                  Begin reading
                                </Button>
                              ) : null}
                              {row.status === 'READING' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `wl-${row.id}`}
                                  onClick={() => void act(`/radiology-flow/worklist/${row.id}/status`, `wl-${row.id}`, { status: 'REPORTED' }, 'PATCH')}
                                >
                                  Mark reported
                                </Button>
                              ) : null}
                              {['SCHEDULED', 'ACQUIRED', 'READING'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `wl-${row.id}`}
                                  onClick={() => void act(`/radiology-flow/worklist/${row.id}/status`, `wl-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                >
                                  Cancel worklist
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

              <Can anyOf="radflow:write:rad">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Schedule worklist entry</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientField
                        apiFetch={apiFetch}
                        label="Worklist patient"
                        value={worklistForm.patientId}
                        onChange={(patientId) => setWorklistForm((f) => ({ ...f, patientId }))}
                      />
                      <Select label="Modality" value={worklistForm.modality} onChange={(e) => setWorklistForm({ ...worklistForm, modality: e.target.value })}>
                        {MODALITIES.map((m) => (
                          <option key={m} value={m}>
                            {m}
                          </option>
                        ))}
                      </Select>
                      <Input label="Study type" value={worklistForm.studyType} onChange={(e) => setWorklistForm({ ...worklistForm, studyType: e.target.value })} />
                      <Select label="Priority" value={worklistForm.priority} onChange={(e) => setWorklistForm({ ...worklistForm, priority: e.target.value })}>
                        {PRIORITIES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                      <Input label="Accession number" value={worklistForm.accessionNo} onChange={(e) => setWorklistForm({ ...worklistForm, accessionNo: e.target.value })} />
                      <Input label="Scheduled date" type="date" value={worklistForm.scheduledAt} onChange={(e) => setWorklistForm({ ...worklistForm, scheduledAt: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'worklist' ||
                          !worklistForm.patientId.trim() ||
                          !worklistForm.studyType.trim() ||
                          !worklistForm.accessionNo.trim()
                        }
                        onClick={() => void createWorklist()}
                      >
                        Schedule worklist entry
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="acquisitions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Worklist</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Study UID</TableHead>
                      <TableHead>Images</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Acquired at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {acquisitions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No acquisitions recorded yet — queue the first acquisition below.</TableCell>
                      </TableRow>
                    ) : null}
                    {acquisitions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.worklistId ? row.worklistId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.studyUid ?? '-'}</TableCell>
                        <TableCell>{row.imageCount}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.acquiredAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="radflow:write:rad">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `acq-${row.id}`}
                                    onClick={() => void act(`/radiology-flow/acquisitions/${row.id}/status`, `acq-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                  >
                                    Complete acquisition
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `acq-${row.id}`}
                                    onClick={() => void act(`/radiology-flow/acquisitions/${row.id}/status`, `acq-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                  >
                                    Fail acquisition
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

              <Can anyOf="radflow:write:rad">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue acquisition</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Acquisition worklist ID" value={acquisitionForm.worklistId} onChange={(e) => setAcquisitionForm({ ...acquisitionForm, worklistId: e.target.value })} />
                    <Input label="Study UID" value={acquisitionForm.studyUid} onChange={(e) => setAcquisitionForm({ ...acquisitionForm, studyUid: e.target.value })} />
                    <Input label="Image count" value={acquisitionForm.imageCount} onChange={(e) => setAcquisitionForm({ ...acquisitionForm, imageCount: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'acquisition' || !acquisitionForm.worklistId.trim()} onClick={() => void createAcquisition()}>
                      Queue acquisition
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="sessions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Worklist</TableHead>
                      <TableHead>Radiologist</TableHead>
                      <TableHead>Started at</TableHead>
                      <TableHead>Completed at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {sessions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No reading sessions yet — start the first session below.</TableCell>
                      </TableRow>
                    ) : null}
                    {sessions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.worklistId ? row.worklistId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.radiologistId ? row.radiologistId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.startedAt ?? '-'}</TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="radflow:write:rad">
                            {row.status === 'IN_PROGRESS' ? (
                              <Button
                                size="sm"
                                disabled={busy === `sess-${row.id}`}
                                onClick={() => void act(`/radiology-flow/reading-sessions/${row.id}/status`, `sess-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                              >
                                Complete reading
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="radflow:write:rad">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Start reading session</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Reading worklist ID" value={sessionForm.worklistId} onChange={(e) => setSessionForm({ ...sessionForm, worklistId: e.target.value })} />
                    <EntityField
                      apiFetch={apiFetch}
                      kind="doctors"
                      label="Radiologist"
                      value={sessionForm.radiologistId}
                      onChange={(radiologistId) => setSessionForm((f) => ({ ...f, radiologistId }))}
                    />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'session' || !sessionForm.worklistId.trim()} onClick={() => void createSession()}>
                      Start reading session
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="reports">
            <Stack gap={16}>
              <ContentPanel>
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10, marginBottom: 10 }}>
                  <EntityField
                    apiFetch={apiFetch}
                    kind="doctors"
                    label="Signing radiologist"
                    value={signerId}
                    onChange={setSignerId}
                  />
                </div>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Worklist</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Findings</TableHead>
                      <TableHead>Impression</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Signed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {reports.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No report drafts yet — save the first draft below.</TableCell>
                      </TableRow>
                    ) : null}
                    {reports.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.worklistId ? row.worklistId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.findings ?? '-'}</TableCell>
                        <TableCell>{row.impression ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.signedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="radflow:sign:report">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'SIGNED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `rep-${row.id}` || !signerId.trim()}
                                  onClick={() =>
                                    void act(
                                      `/radiology-flow/reports/${row.id}/status`,
                                      `rep-${row.id}`,
                                      { status: 'SIGNED', signedBy: signerId.trim() },
                                      'PATCH',
                                    )
                                  }
                                >
                                  Sign report
                                </Button>
                              ) : (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `rep-${row.id}`}
                                  onClick={() => void act(`/radiology-flow/reports/${row.id}/status`, `rep-${row.id}`, { status: 'AMENDED' }, 'PATCH')}
                                >
                                  Amend report
                                </Button>
                              )}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="radflow:write:rad">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New report draft</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <Input label="Report worklist ID" value={reportForm.worklistId} onChange={(e) => setReportForm({ ...reportForm, worklistId: e.target.value })} />
                    <Textarea
                      aria-label="Findings"
                      rows={2}
                      value={reportForm.findings}
                      onChange={(e) => setReportForm({ ...reportForm, findings: e.target.value })}
                    />
                    <Textarea
                      aria-label="Impression"
                      rows={2}
                      value={reportForm.impression}
                      onChange={(e) => setReportForm({ ...reportForm, impression: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'report' || !reportForm.worklistId.trim()} onClick={() => void createReport()}>
                        Save report draft
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="dicom">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Worklist</TableHead>
                      <TableHead>Study UID</TableHead>
                      <TableHead>Viewer URL</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {dicomLinks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No DICOM links yet — link the first study below.</TableCell>
                      </TableRow>
                    ) : null}
                    {dicomLinks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.worklistId ? row.worklistId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.studyUid}</TableCell>
                        <TableCell>{row.viewerUrl ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf="radflow:write:rad">
                            {row.status === 'LINKED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `dic-${row.id}`}
                                onClick={() => void act(`/radiology-flow/dicom-links/${row.id}/status`, `dic-${row.id}`, { status: 'UNLINKED' }, 'PATCH')}
                              >
                                Unlink DICOM
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                disabled={busy === `dic-${row.id}`}
                                onClick={() => void act(`/radiology-flow/dicom-links/${row.id}/status`, `dic-${row.id}`, { status: 'LINKED' }, 'PATCH')}
                              >
                                Relink DICOM
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="radflow:write:rad">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Link DICOM study</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="DICOM worklist ID" value={dicomForm.worklistId} onChange={(e) => setDicomForm({ ...dicomForm, worklistId: e.target.value })} />
                    <Input label="DICOM study UID" value={dicomForm.studyUid} onChange={(e) => setDicomForm({ ...dicomForm, studyUid: e.target.value })} />
                    <Input label="Viewer URL" value={dicomForm.viewerUrl} onChange={(e) => setDicomForm({ ...dicomForm, viewerUrl: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'dicom' || !dicomForm.studyUid.trim()} onClick={() => void createDicomLink()}>
                      Link DICOM study
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="telerad">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Worklist</TableHead>
                      <TableHead>Remote radiologist</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Sent at</TableHead>
                      <TableHead>Reported at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {telerad.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No teleradiology handoffs yet — send the first handoff below.</TableCell>
                      </TableRow>
                    ) : null}
                    {telerad.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.worklistId ? row.worklistId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.remoteRadiologist ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.sentAt ?? '-'}</TableCell>
                        <TableCell>{row.reportedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="radflow:write:rad">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'REPORTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `tel-${row.id}`}
                                    onClick={() => void act(`/radiology-flow/telerad/${row.id}/status`, `tel-${row.id}`, { status: 'REPORTED' }, 'PATCH')}
                                  >
                                    Mark telerad reported
                                  </Button>
                                  {row.status === 'SENT' ? (
                                    <Button
                                      size="sm"
                                      variant="outline"
                                      disabled={busy === `tel-${row.id}`}
                                      onClick={() => void act(`/radiology-flow/telerad/${row.id}/status`, `tel-${row.id}`, { status: 'ESCALATED' }, 'PATCH')}
                                    >
                                      Escalate telerad
                                    </Button>
                                  ) : null}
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

              <Can anyOf="radflow:write:rad">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Send teleradiology handoff</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Telerad worklist ID" value={teleradForm.worklistId} onChange={(e) => setTeleradForm({ ...teleradForm, worklistId: e.target.value })} />
                    <Input label="Remote radiologist" value={teleradForm.remoteRadiologist} onChange={(e) => setTeleradForm({ ...teleradForm, remoteRadiologist: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'telerad' || !teleradForm.worklistId.trim()} onClick={() => void createTelerad()}>
                      Send telerad handoff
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
