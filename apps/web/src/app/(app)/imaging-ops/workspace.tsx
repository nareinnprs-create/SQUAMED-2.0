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

const PRIORITIES = ['ROUTINE', 'URGENT', 'STAT'];

interface PacsConnection {
  id: string;
  pacsName: string;
  aeTitle: string | null;
  host: string | null;
  port: number | null;
  status: string;
}

interface RisWorklistItem {
  id: string;
  patientId: string;
  modality: string;
  studyType: string;
  priority: string;
  accessionNo: string;
  status: string;
  scheduledAt: string | null;
}

interface ViewerSession {
  id: string;
  patientId: string | null;
  studyUid: string;
  viewerUrl: string | null;
  layout: string | null;
  status: string;
  openedAt: string | null;
}

interface RadiologyReport {
  id: string;
  patientId: string;
  studyUid: string | null;
  accessionNo: string | null;
  findings: string | null;
  impression: string | null;
  radiologistName: string | null;
  status: string;
  signedBy: string | null;
  signedAt: string | null;
}

interface TeleradiologyConsult {
  id: string;
  patientId: string | null;
  studyUid: string;
  remoteRadiologist: string | null;
  priority: string;
  status: string;
  sentAt: string | null;
  reportedAt: string | null;
  reportSummary: string | null;
}

interface DoseRecord {
  id: string;
  patientId: string;
  modality: string;
  studyType: string;
  doseMsv: number;
  aerbReference: string | null;
  status: string;
  recordedAt: string | null;
}

interface ContrastConsent {
  id: string;
  patientId: string;
  studyType: string;
  contrastAgent: string | null;
  egfr: number | null;
  allergyScreened: boolean;
  status: string;
  consentedAt: string | null;
}

interface AiRoute {
  id: string;
  patientId: string | null;
  studyUid: string | null;
  modelCode: string | null;
  priority: string;
  status: string;
  routedAt: string | null;
}

interface Summary {
  activePacs: number;
  scheduledWorklist: number;
  openViewerSessions: number;
  draftReports: number;
  pendingTeleradiology: number;
  doseRecords: number;
  pendingContrastConsents: number;
  queuedAiRoutes: number;
}

const emptyPacsForm = { pacsName: '', aeTitle: '', host: '', port: '' };
const emptyRisForm = { patientId: '', modality: 'CT', studyType: '', priority: 'ROUTINE', accessionNo: '' };
const emptyViewerForm = { patientId: '', studyUid: '', viewerUrl: '', layout: '1x1' };
const emptyReportForm = { patientId: '', studyUid: '', accessionNo: '', findings: '', impression: '', radiologistName: '' };
const emptyTeleradForm = { patientId: '', studyUid: '', remoteRadiologist: '', priority: 'ROUTINE', reportSummary: '' };
const emptyDoseForm = { patientId: '', modality: 'CT', studyType: '', doseMsv: '', aerbReference: '' };
const emptyConsentForm = { patientId: '', studyType: '', contrastAgent: '', egfr: '', allergyScreened: false };
const emptyAiForm = { patientId: '', studyUid: '', modelCode: '', priority: 'ROUTINE' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'ACQUIRED', 'READ', 'REPORTED', 'SIGNED', 'CONSENTED', 'ROUTED', 'RECORDED'].includes(upper)) return 'success';
  if (['ERROR', 'CANCELLED', 'DECLINED', 'CLOSED', 'ESCALATED'].includes(upper)) return 'critical';
  if (['SCHEDULED', 'PENDING', 'DRAFT', 'SENT', 'QUEUED', 'INACTIVE', 'OPENED', 'AMENDED'].includes(upper)) return 'warning';
  return 'neutral';
}

export function ImagingOpsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('pacs');
  const [pacs, setPacs] = useState<PacsConnection[]>([]);
  const [worklist, setWorklist] = useState<RisWorklistItem[]>([]);
  const [sessions, setSessions] = useState<ViewerSession[]>([]);
  const [reports, setReports] = useState<RadiologyReport[]>([]);
  const [consults, setConsults] = useState<TeleradiologyConsult[]>([]);
  const [doses, setDoses] = useState<DoseRecord[]>([]);
  const [consents, setConsents] = useState<ContrastConsent[]>([]);
  const [routes, setRoutes] = useState<AiRoute[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [signerId, setSignerId] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [pacsForm, setPacsForm] = useState(emptyPacsForm);
  const [risForm, setRisForm] = useState(emptyRisForm);
  const [viewerForm, setViewerForm] = useState(emptyViewerForm);
  const [reportForm, setReportForm] = useState(emptyReportForm);
  const [teleradForm, setTeleradForm] = useState(emptyTeleradForm);
  const [doseForm, setDoseForm] = useState(emptyDoseForm);
  const [consentForm, setConsentForm] = useState(emptyConsentForm);
  const [aiForm, setAiForm] = useState(emptyAiForm);

  const load = useCallback(async () => {
    try {
      const [pc, wl, vs, rp, tr, ds, cc, ar, sum] = await Promise.all([
        apiFetch<PacsConnection[]>('/imaging-ops/pacs-connections').catch(() => [] as PacsConnection[]),
        apiFetch<RisWorklistItem[]>('/imaging-ops/ris-worklist').catch(() => [] as RisWorklistItem[]),
        apiFetch<ViewerSession[]>('/imaging-ops/viewer-sessions').catch(() => [] as ViewerSession[]),
        apiFetch<RadiologyReport[]>('/imaging-ops/reports').catch(() => [] as RadiologyReport[]),
        apiFetch<TeleradiologyConsult[]>('/imaging-ops/teleradiology').catch(() => [] as TeleradiologyConsult[]),
        apiFetch<DoseRecord[]>('/imaging-ops/dose-records').catch(() => [] as DoseRecord[]),
        apiFetch<ContrastConsent[]>('/imaging-ops/contrast-consents').catch(() => [] as ContrastConsent[]),
        apiFetch<AiRoute[]>('/imaging-ops/ai-routes').catch(() => [] as AiRoute[]),
        apiFetch<Summary>('/imaging-ops/summary').catch(() => null),
      ]);
      setPacs(Array.isArray(pc) ? pc : []);
      setWorklist(Array.isArray(wl) ? wl : []);
      setSessions(Array.isArray(vs) ? vs : []);
      setReports(Array.isArray(rp) ? rp : []);
      setConsults(Array.isArray(tr) ? tr : []);
      setDoses(Array.isArray(ds) ? ds : []);
      setConsents(Array.isArray(cc) ? cc : []);
      setRoutes(Array.isArray(ar) ? ar : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load imaging operations workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['imagingops'], load);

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

  async function createPacs() {
    const ok = await act('/imaging-ops/pacs-connections', 'pacs', {
      pacsName: pacsForm.pacsName,
      aeTitle: pacsForm.aeTitle || null,
      host: pacsForm.host || null,
      port: pacsForm.port ? Number(pacsForm.port) : null,
    });
    if (ok) {
      setPacsForm(emptyPacsForm);
      setNotice('PACS connection saved.');
    }
  }

  async function createWorklistItem() {
    const ok = await act('/imaging-ops/ris-worklist', 'ris', {
      patientId: risForm.patientId,
      modality: risForm.modality,
      studyType: risForm.studyType,
      priority: risForm.priority,
      accessionNo: risForm.accessionNo,
    });
    if (ok) {
      setRisForm(emptyRisForm);
      setNotice('Worklist item scheduled.');
    }
  }

  async function createViewerSession() {
    const ok = await act('/imaging-ops/viewer-sessions', 'viewer', {
      patientId: viewerForm.patientId || null,
      studyUid: viewerForm.studyUid,
      viewerUrl: viewerForm.viewerUrl || null,
      layout: viewerForm.layout || null,
    });
    if (ok) {
      setViewerForm(emptyViewerForm);
      setNotice('Viewer session opened.');
    }
  }

  async function createReport() {
    const ok = await act('/imaging-ops/reports', 'report', {
      patientId: reportForm.patientId,
      studyUid: reportForm.studyUid || null,
      accessionNo: reportForm.accessionNo || null,
      findings: reportForm.findings || null,
      impression: reportForm.impression || null,
      radiologistName: reportForm.radiologistName || null,
    });
    if (ok) {
      setReportForm(emptyReportForm);
      setNotice('Report draft created.');
    }
  }

  async function createConsult() {
    const ok = await act('/imaging-ops/teleradiology', 'telerad', {
      patientId: teleradForm.patientId || null,
      studyUid: teleradForm.studyUid,
      remoteRadiologist: teleradForm.remoteRadiologist || null,
      priority: teleradForm.priority,
      reportSummary: teleradForm.reportSummary || null,
    });
    if (ok) {
      setTeleradForm(emptyTeleradForm);
      setNotice('Teleradiology consult sent.');
    }
  }

  async function createDose() {
    const ok = await act('/imaging-ops/dose-records', 'dose', {
      patientId: doseForm.patientId,
      modality: doseForm.modality,
      studyType: doseForm.studyType,
      doseMsv: Number(doseForm.doseMsv),
      aerbReference: doseForm.aerbReference || null,
    });
    if (ok) {
      setDoseForm(emptyDoseForm);
      setNotice('Dose record saved.');
    }
  }

  async function createConsent() {
    const ok = await act('/imaging-ops/contrast-consents', 'consent', {
      patientId: consentForm.patientId,
      studyType: consentForm.studyType,
      contrastAgent: consentForm.contrastAgent || null,
      egfr: consentForm.egfr ? Number(consentForm.egfr) : null,
      allergyScreened: consentForm.allergyScreened,
    });
    if (ok) {
      setConsentForm(emptyConsentForm);
      setNotice('Contrast consent created.');
    }
  }

  async function createAiRoute() {
    const ok = await act('/imaging-ops/ai-routes', 'ai', {
      patientId: aiForm.patientId || null,
      studyUid: aiForm.studyUid || null,
      modelCode: aiForm.modelCode || null,
      priority: aiForm.priority,
    });
    if (ok) {
      setAiForm(emptyAiForm);
      setNotice('AI route queued.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active PACS', value: String(summary.activePacs ?? 0) },
        { label: 'Scheduled worklist', value: String(summary.scheduledWorklist ?? 0) },
        { label: 'Open viewer sessions', value: String(summary.openViewerSessions ?? 0) },
        { label: 'Draft reports', value: String(summary.draftReports ?? 0) },
        { label: 'Pending teleradiology', value: String(summary.pendingTeleradiology ?? 0) },
        { label: 'Dose records', value: String(summary.doseRecords ?? 0) },
        { label: 'Pending contrast consents', value: String(summary.pendingContrastConsents ?? 0) },
        { label: 'Queued AI routes', value: String(summary.queuedAiRoutes ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Imaging Operations & DICOM')}
        description="PACS connectivity, RIS worklist, DICOM viewer sessions, radiology reports, teleradiology, dose records, contrast consent and AI routing."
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
            <TabsTrigger value="pacs">PACS</TabsTrigger>
            <TabsTrigger value="ris">RIS worklist</TabsTrigger>
            <TabsTrigger value="viewer">Viewer sessions</TabsTrigger>
            <TabsTrigger value="reports">Reports</TabsTrigger>
            <TabsTrigger value="teleradiology">Teleradiology</TabsTrigger>
            <TabsTrigger value="dose">Dose</TabsTrigger>
            <TabsTrigger value="consent">Contrast consent</TabsTrigger>
            <TabsTrigger value="ai">AI routes</TabsTrigger>
          </TabsList>

          <TabsContent value="pacs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>PACS name</TableHead>
                      <TableHead>AE title</TableHead>
                      <TableHead>Host</TableHead>
                      <TableHead>Port</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {pacs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No PACS connections configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {pacs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.pacsName}</TableCell>
                        <TableCell>{row.aeTitle ?? '-'}</TableCell>
                        <TableCell>{row.host ?? '-'}</TableCell>
                        <TableCell>{row.port ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="imagingops:manage:dicom">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `pacs-${row.id}`}
                                  onClick={() => void act(`/imaging-ops/pacs-connections/${row.id}/status`, `pacs-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                                >
                                  Activate
                                </Button>
                              ) : null}
                              {row.status !== 'INACTIVE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `pacs-${row.id}`}
                                  onClick={() => void act(`/imaging-ops/pacs-connections/${row.id}/status`, `pacs-${row.id}`, { status: 'INACTIVE' }, 'PATCH')}
                                >
                                  Deactivate
                                </Button>
                              ) : null}
                              {row.status !== 'ERROR' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `pacs-${row.id}`}
                                  onClick={() => void act(`/imaging-ops/pacs-connections/${row.id}/status`, `pacs-${row.id}`, { status: 'ERROR' }, 'PATCH')}
                                >
                                  Mark error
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

              <Can anyOf="imagingops:manage:dicom">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add PACS connection</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="PACS name" value={pacsForm.pacsName} onChange={(e) => setPacsForm({ ...pacsForm, pacsName: e.target.value })} />
                    <Input label="AE title" value={pacsForm.aeTitle} onChange={(e) => setPacsForm({ ...pacsForm, aeTitle: e.target.value })} />
                    <Input label="PACS host" value={pacsForm.host} onChange={(e) => setPacsForm({ ...pacsForm, host: e.target.value })} />
                    <Input label="PACS port" value={pacsForm.port} onChange={(e) => setPacsForm({ ...pacsForm, port: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'pacs' || !pacsForm.pacsName.trim()} onClick={() => void createPacs()}>
                      Save PACS connection
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="ris">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Modality</TableHead>
                      <TableHead>Study type</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Accession</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {worklist.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No worklist items scheduled.</TableCell>
                      </TableRow>
                    ) : null}
                    {worklist.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.modality}</TableCell>
                        <TableCell>{row.studyType}</TableCell>
                        <TableCell>{row.priority}</TableCell>
                        <TableCell>{row.accessionNo}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="imagingops:write:imaging">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'SCHEDULED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ris-${row.id}`}
                                  onClick={() => void act(`/imaging-ops/ris-worklist/${row.id}/status`, `ris-${row.id}`, { status: 'ACQUIRED' }, 'PATCH')}
                                >
                                  Acquired
                                </Button>
                              ) : null}
                              {row.status === 'ACQUIRED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ris-${row.id}`}
                                  onClick={() => void act(`/imaging-ops/ris-worklist/${row.id}/status`, `ris-${row.id}`, { status: 'READ' }, 'PATCH')}
                                >
                                  Mark read
                                </Button>
                              ) : null}
                              {row.status === 'READ' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ris-${row.id}`}
                                  onClick={() => void act(`/imaging-ops/ris-worklist/${row.id}/status`, `ris-${row.id}`, { status: 'REPORTED' }, 'PATCH')}
                                >
                                  Reported
                                </Button>
                              ) : null}
                              {['SCHEDULED', 'ACQUIRED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `ris-${row.id}`}
                                  onClick={() => void act(`/imaging-ops/ris-worklist/${row.id}/status`, `ris-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                >
                                  Cancel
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

              <Can anyOf="imagingops:write:imaging">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Schedule worklist item</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Worklist patient ID" value={risForm.patientId} onChange={(e) => setRisForm({ ...risForm, patientId: e.target.value })} />
                    <Input label="Modality" value={risForm.modality} onChange={(e) => setRisForm({ ...risForm, modality: e.target.value })} />
                    <Input label="Study type" value={risForm.studyType} onChange={(e) => setRisForm({ ...risForm, studyType: e.target.value })} />
                    <Select label="Priority" value={risForm.priority} onChange={(e) => setRisForm({ ...risForm, priority: e.target.value })}>
                      {PRIORITIES.map((p) => (
                        <option key={p} value={p}>
                          {p}
                        </option>
                      ))}
                    </Select>
                    <Input label="Accession no" value={risForm.accessionNo} onChange={(e) => setRisForm({ ...risForm, accessionNo: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'ris' || !risForm.patientId.trim() || !risForm.studyType.trim() || !risForm.accessionNo.trim()}
                      onClick={() => void createWorklistItem()}
                    >
                      Schedule study
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="viewer">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Study UID</TableHead>
                      <TableHead>Layout</TableHead>
                      <TableHead>Viewer URL</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Opened at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {sessions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No viewer sessions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {sessions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.studyUid}</TableCell>
                        <TableCell>{row.layout ?? '-'}</TableCell>
                        <TableCell>{row.viewerUrl ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.openedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="imagingops:write:imaging">
                            {row.status === 'OPENED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `viewer-${row.id}`}
                                onClick={() => void act(`/imaging-ops/viewer-sessions/${row.id}/status`, `viewer-${row.id}`, { status: 'CLOSED' }, 'PATCH')}
                              >
                                Close session
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="imagingops:write:imaging">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Open viewer session</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Viewer patient ID" value={viewerForm.patientId} onChange={(e) => setViewerForm({ ...viewerForm, patientId: e.target.value })} />
                    <Input label="Study UID" value={viewerForm.studyUid} onChange={(e) => setViewerForm({ ...viewerForm, studyUid: e.target.value })} />
                    <Input label="Viewer URL" value={viewerForm.viewerUrl} onChange={(e) => setViewerForm({ ...viewerForm, viewerUrl: e.target.value })} />
                    <Input label="Viewer layout" value={viewerForm.layout} onChange={(e) => setViewerForm({ ...viewerForm, layout: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'viewer' || !viewerForm.studyUid.trim()} onClick={() => void createViewerSession()}>
                      Open viewer
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="reports">
            <Stack gap={16}>
              <ContentPanel>
                <div style={{ marginBottom: 10, maxWidth: 280 }}>
                  <Input label="Signer user ID" value={signerId} onChange={(e) => setSignerId(e.target.value)} />
                </div>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Accession</TableHead>
                      <TableHead>Radiologist</TableHead>
                      <TableHead>Impression</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Signed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {reports.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No radiology reports recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {reports.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.accessionNo ?? '-'}</TableCell>
                        <TableCell>{row.radiologistName ?? '-'}</TableCell>
                        <TableCell>{row.impression ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.signedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="imagingops:write:imaging">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `report-${row.id}` || !signerId.trim()}
                                  onClick={() =>
                                    void act(
                                      `/imaging-ops/reports/${row.id}/status`,
                                      `report-${row.id}`,
                                      { status: 'SIGNED', signedBy: signerId.trim() },
                                      'PATCH',
                                    )
                                  }
                                >
                                  Sign report
                                </Button>
                              ) : null}
                              {row.status === 'SIGNED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `report-${row.id}`}
                                  onClick={() => void act(`/imaging-ops/reports/${row.id}/status`, `report-${row.id}`, { status: 'AMENDED' }, 'PATCH')}
                                >
                                  Amend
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

              <Can anyOf="imagingops:write:imaging">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New radiology report</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Report patient ID" value={reportForm.patientId} onChange={(e) => setReportForm({ ...reportForm, patientId: e.target.value })} />
                    <Input label="Report study UID" value={reportForm.studyUid} onChange={(e) => setReportForm({ ...reportForm, studyUid: e.target.value })} />
                    <Input label="Report accession" value={reportForm.accessionNo} onChange={(e) => setReportForm({ ...reportForm, accessionNo: e.target.value })} />
                    <Input label="Radiologist name" value={reportForm.radiologistName} onChange={(e) => setReportForm({ ...reportForm, radiologistName: e.target.value })} />
                  </div>
                  <div style={{ display: 'grid', gap: 10, marginTop: 10 }}>
                    <Textarea
                      aria-label="Report findings"
                      rows={2}
                      value={reportForm.findings}
                      onChange={(e) => setReportForm({ ...reportForm, findings: e.target.value })}
                    />
                    <Textarea
                      aria-label="Report impression"
                      rows={2}
                      value={reportForm.impression}
                      onChange={(e) => setReportForm({ ...reportForm, impression: e.target.value })}
                    />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'report' || !reportForm.patientId.trim()} onClick={() => void createReport()}>
                      Create report draft
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="teleradiology">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Study UID</TableHead>
                      <TableHead>Remote radiologist</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Reported at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {consults.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No teleradiology consults.</TableCell>
                      </TableRow>
                    ) : null}
                    {consults.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.studyUid}</TableCell>
                        <TableCell>{row.remoteRadiologist ?? '-'}</TableCell>
                        <TableCell>{row.priority}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.reportedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="imagingops:write:imaging">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'REPORTED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `telerad-${row.id}`}
                                  onClick={() => void act(`/imaging-ops/teleradiology/${row.id}/status`, `telerad-${row.id}`, { status: 'REPORTED' }, 'PATCH')}
                                >
                                  Reported
                                </Button>
                              ) : null}
                              {row.status === 'SENT' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `telerad-${row.id}`}
                                  onClick={() => void act(`/imaging-ops/teleradiology/${row.id}/status`, `telerad-${row.id}`, { status: 'ESCALATED' }, 'PATCH')}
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

              <Can anyOf="imagingops:write:imaging">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Send teleradiology consult</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Teleradiology patient ID" value={teleradForm.patientId} onChange={(e) => setTeleradForm({ ...teleradForm, patientId: e.target.value })} />
                    <Input label="Teleradiology study UID" value={teleradForm.studyUid} onChange={(e) => setTeleradForm({ ...teleradForm, studyUid: e.target.value })} />
                    <Input
                      label="Remote radiologist"
                      value={teleradForm.remoteRadiologist}
                      onChange={(e) => setTeleradForm({ ...teleradForm, remoteRadiologist: e.target.value })}
                    />
                    <Select label="Teleradiology priority" value={teleradForm.priority} onChange={(e) => setTeleradForm({ ...teleradForm, priority: e.target.value })}>
                      {PRIORITIES.map((p) => (
                        <option key={p} value={p}>
                          {p}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'telerad' || !teleradForm.studyUid.trim()} onClick={() => void createConsult()}>
                      Send consult
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="dose">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Modality</TableHead>
                      <TableHead>Study type</TableHead>
                      <TableHead>Dose (mSv)</TableHead>
                      <TableHead>AERB reference</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Recorded at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {doses.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No dose records recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {doses.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.modality}</TableCell>
                        <TableCell>{row.studyType}</TableCell>
                        <TableCell>{row.doseMsv}</TableCell>
                        <TableCell>{row.aerbReference ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.recordedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="imagingops:write:imaging">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record radiation dose</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Dose patient ID" value={doseForm.patientId} onChange={(e) => setDoseForm({ ...doseForm, patientId: e.target.value })} />
                    <Input label="Dose modality" value={doseForm.modality} onChange={(e) => setDoseForm({ ...doseForm, modality: e.target.value })} />
                    <Input label="Dose study type" value={doseForm.studyType} onChange={(e) => setDoseForm({ ...doseForm, studyType: e.target.value })} />
                    <Input label="Dose mSv" value={doseForm.doseMsv} onChange={(e) => setDoseForm({ ...doseForm, doseMsv: e.target.value })} />
                    <Input label="AERB reference" value={doseForm.aerbReference} onChange={(e) => setDoseForm({ ...doseForm, aerbReference: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'dose' || !doseForm.patientId.trim() || !doseForm.studyType.trim() || !doseForm.doseMsv.trim()}
                      onClick={() => void createDose()}
                    >
                      Save dose record
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="consent">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Study type</TableHead>
                      <TableHead>Contrast agent</TableHead>
                      <TableHead>eGFR</TableHead>
                      <TableHead>Allergy screened</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {consents.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No contrast consents recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {consents.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.studyType}</TableCell>
                        <TableCell>{row.contrastAgent ?? '-'}</TableCell>
                        <TableCell>{row.egfr ?? '-'}</TableCell>
                        <TableCell>{row.allergyScreened ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="imagingops:write:imaging">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `consent-${row.id}`}
                                    onClick={() => void act(`/imaging-ops/contrast-consents/${row.id}/status`, `consent-${row.id}`, { status: 'CONSENTED' }, 'PATCH')}
                                  >
                                    Consented
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `consent-${row.id}`}
                                    onClick={() => void act(`/imaging-ops/contrast-consents/${row.id}/status`, `consent-${row.id}`, { status: 'DECLINED' }, 'PATCH')}
                                  >
                                    Declined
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

              <Can anyOf="imagingops:write:imaging">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record contrast consent</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Consent patient ID" value={consentForm.patientId} onChange={(e) => setConsentForm({ ...consentForm, patientId: e.target.value })} />
                    <Input label="Consent study type" value={consentForm.studyType} onChange={(e) => setConsentForm({ ...consentForm, studyType: e.target.value })} />
                    <Input label="Contrast agent" value={consentForm.contrastAgent} onChange={(e) => setConsentForm({ ...consentForm, contrastAgent: e.target.value })} />
                    <Input label="eGFR" value={consentForm.egfr} onChange={(e) => setConsentForm({ ...consentForm, egfr: e.target.value })} />
                  </div>
                  <label style={{ display: 'flex', gap: 6, alignItems: 'center', margin: '10px 0' }}>
                    <input
                      type="checkbox"
                      checked={consentForm.allergyScreened}
                      onChange={(e) => setConsentForm({ ...consentForm, allergyScreened: e.target.checked })}
                    />
                    Allergy screened
                  </label>
                  <Button disabled={busy === 'consent' || !consentForm.patientId.trim() || !consentForm.studyType.trim()} onClick={() => void createConsent()}>
                    Create contrast consent
                  </Button>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="ai">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Study UID</TableHead>
                      <TableHead>Model</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Routed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {routes.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No AI routes queued.</TableCell>
                      </TableRow>
                    ) : null}
                    {routes.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.studyUid ?? '-'}</TableCell>
                        <TableCell>{row.modelCode ?? '-'}</TableCell>
                        <TableCell>{row.priority}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.routedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="imagingops:write:imaging">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ai-${row.id}`}
                                  onClick={() => void act(`/imaging-ops/ai-routes/${row.id}/status`, `ai-${row.id}`, { status: 'ROUTED' }, 'PATCH')}
                                >
                                  Route
                                </Button>
                              ) : null}
                              {row.status === 'ROUTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `ai-${row.id}`}
                                  onClick={() => void act(`/imaging-ops/ai-routes/${row.id}/status`, `ai-${row.id}`, { status: 'REPORTED' }, 'PATCH')}
                                >
                                  Reported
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

              <Can anyOf="imagingops:write:imaging">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue AI route</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="AI patient ID" value={aiForm.patientId} onChange={(e) => setAiForm({ ...aiForm, patientId: e.target.value })} />
                    <Input label="AI study UID" value={aiForm.studyUid} onChange={(e) => setAiForm({ ...aiForm, studyUid: e.target.value })} />
                    <Input label="Model code" value={aiForm.modelCode} onChange={(e) => setAiForm({ ...aiForm, modelCode: e.target.value })} />
                    <Select label="AI priority" value={aiForm.priority} onChange={(e) => setAiForm({ ...aiForm, priority: e.target.value })}>
                      {PRIORITIES.map((p) => (
                        <option key={p} value={p}>
                          {p}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'ai' || !aiForm.studyUid.trim()} onClick={() => void createAiRoute()}>
                      Queue AI route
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
