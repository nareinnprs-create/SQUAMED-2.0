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

const WRITE_PERM = 'diagnosticsplus:write:case';
const DICOM_PERM = 'diagnosticsplus:manage:dicom';
const TELERADIOLOGY_PRIORITIES = ['ROUTINE', 'URGENT', 'STAT'];

interface Histopath {
  id: string;
  patientId: string;
  specimenType: string;
  accessionNo: string;
  grossFinding: string | null;
  microscopy: string | null;
  diagnosis: string | null;
  status: string;
  reportedBy: string | null;
  reportedAt: string | null;
}

interface Micro {
  id: string;
  patientId: string;
  specimenType: string;
  organism: string | null;
  sensitivity: string | null;
  status: string;
  resultAt: string | null;
}

interface Molecular {
  id: string;
  patientId: string;
  testCode: string;
  testName: string;
  method: string | null;
  result: string | null;
  status: string;
  resultedAt: string | null;
}

interface Phlebotomy {
  id: string;
  ward: string;
  patientId: string;
  collectorId: string | null;
  scheduledAt: string | null;
  collectedAt: string | null;
  samplesCount: number;
  status: string;
}

interface Teleradiology {
  id: string;
  patientId: string;
  studyType: string;
  remoteRadiologist: string | null;
  priority: string;
  status: string;
  sentAt: string | null;
  reportedAt: string | null;
  reportSummary: string | null;
}

interface RadiationDose {
  id: string;
  patientId: string;
  modality: string;
  studyType: string;
  doseMsv: number;
  bodyPart: string | null;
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
  consentedBy: string | null;
  consentedAt: string | null;
}

interface DicomLink {
  id: string;
  patientId: string;
  accessionNo: string;
  studyUid: string;
  pacsUrl: string | null;
  modality: string | null;
  status: string;
  linkedAt: string | null;
}

interface Summary {
  pendingHistopath: number;
  activeMicro: number;
  pendingMolecular: number;
  scheduledPhlebotomy: number;
  openTeleradiology: number;
  radiationDoseRecords: number;
  pendingContrastConsents: number;
  linkedDicomStudies: number;
}

const emptyHistopathForm = {
  patientId: '',
  specimenType: '',
  accessionNo: '',
  grossFinding: '',
  microscopy: '',
  diagnosis: '',
};
const emptyMicroForm = { patientId: '', specimenType: '', organism: '', sensitivity: '' };
const emptyMolecularForm = { patientId: '', testCode: '', testName: '', method: '' };
const emptyPhlebotomyForm = { ward: '', patientId: '', collectorId: '', scheduledAt: '', samplesCount: '0' };
const emptyTeleradiologyForm = { patientId: '', studyType: '', remoteRadiologist: '', priority: 'ROUTINE' };
const emptyDoseForm = { patientId: '', modality: '', studyType: '', doseMsv: '', bodyPart: '', aerbReference: '' };
const emptyContrastForm = { patientId: '', studyType: '', contrastAgent: '', egfr: '', allergyScreened: false };
const emptyDicomForm = { patientId: '', accessionNo: '', studyUid: '', pacsUrl: '', modality: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['REPORTED', 'RESULTED', 'COLLECTED', 'CONSENTED', 'LINKED', 'NEGATIVE'].includes(upper)) return 'success';
  if (['POSITIVE', 'ESCALATED', 'DECLINED', 'MISSED', 'UNLINKED'].includes(upper)) return 'critical';
  if (['RECEIVED', 'PROCESSED', 'COLLECTED', 'SCHEDULED', 'SENT', 'PENDING', 'ORDERED', 'INCUBATING'].includes(upper)) {
    return upper === 'INCUBATING' || upper === 'IN_PROGRESS' ? 'information' : 'warning';
  }
  if (['AMENDED', 'RECORDED', 'IN_PROGRESS'].includes(upper)) return 'information';
  return 'neutral';
}

export function DiagnosticsPlusWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('histopath');
  const [histopath, setHistopath] = useState<Histopath[]>([]);
  const [micro, setMicro] = useState<Micro[]>([]);
  const [molecular, setMolecular] = useState<Molecular[]>([]);
  const [phlebotomy, setPhlebotomy] = useState<Phlebotomy[]>([]);
  const [teleradiology, setTeleradiology] = useState<Teleradiology[]>([]);
  const [dose, setDose] = useState<RadiationDose[]>([]);
  const [contrast, setContrast] = useState<ContrastConsent[]>([]);
  const [dicom, setDicom] = useState<DicomLink[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [histopathForm, setHistopathForm] = useState(emptyHistopathForm);
  const [microForm, setMicroForm] = useState(emptyMicroForm);
  const [molecularForm, setMolecularForm] = useState(emptyMolecularForm);
  const [phlebotomyForm, setPhlebotomyForm] = useState(emptyPhlebotomyForm);
  const [teleradiologyForm, setTeleradiologyForm] = useState(emptyTeleradiologyForm);
  const [doseForm, setDoseForm] = useState(emptyDoseForm);
  const [contrastForm, setContrastForm] = useState(emptyContrastForm);
  const [dicomForm, setDicomForm] = useState(emptyDicomForm);

  const load = useCallback(async () => {
    try {
      const [hp, mi, mo, ph, tr, dr, co, di, sum] = await Promise.all([
        apiFetch<Histopath[]>('/diagnostics-plus/histopath').catch(() => [] as Histopath[]),
        apiFetch<Micro[]>('/diagnostics-plus/micro').catch(() => [] as Micro[]),
        apiFetch<Molecular[]>('/diagnostics-plus/molecular').catch(() => [] as Molecular[]),
        apiFetch<Phlebotomy[]>('/diagnostics-plus/phlebotomy').catch(() => [] as Phlebotomy[]),
        apiFetch<Teleradiology[]>('/diagnostics-plus/teleradiology').catch(() => [] as Teleradiology[]),
        apiFetch<RadiationDose[]>('/diagnostics-plus/radiation-dose').catch(() => [] as RadiationDose[]),
        apiFetch<ContrastConsent[]>('/diagnostics-plus/contrast-consents').catch(() => [] as ContrastConsent[]),
        apiFetch<DicomLink[]>('/diagnostics-plus/dicom-links').catch(() => [] as DicomLink[]),
        apiFetch<Summary>('/diagnostics-plus/summary').catch(() => null),
      ]);
      setHistopath(Array.isArray(hp) ? hp : []);
      setMicro(Array.isArray(mi) ? mi : []);
      setMolecular(Array.isArray(mo) ? mo : []);
      setPhlebotomy(Array.isArray(ph) ? ph : []);
      setTeleradiology(Array.isArray(tr) ? tr : []);
      setDose(Array.isArray(dr) ? dr : []);
      setContrast(Array.isArray(co) ? co : []);
      setDicom(Array.isArray(di) ? di : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load diagnostics depth plus workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['diagnosticsplus'], load);

  async function act(path: string, key: string, body: Record<string, unknown> = {}, method = 'POST', message?: string) {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      await load();
      if (message) setNotice(message);
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
      return false;
    } finally {
      setBusy(null);
    }
  }

  async function createHistopath() {
    const ok = await act(
      '/diagnostics-plus/histopath',
      'histopath',
      {
        patientId: histopathForm.patientId,
        specimenType: histopathForm.specimenType,
        accessionNo: histopathForm.accessionNo,
        grossFinding: histopathForm.grossFinding || null,
        microscopy: histopathForm.microscopy || null,
        diagnosis: histopathForm.diagnosis || null,
      },
      'POST',
      'Histopathology case created.',
    );
    if (ok) setHistopathForm(emptyHistopathForm);
  }

  async function createMicro() {
    const ok = await act(
      '/diagnostics-plus/micro',
      'micro',
      {
        patientId: microForm.patientId,
        specimenType: microForm.specimenType,
        organism: microForm.organism || null,
        sensitivity: microForm.sensitivity || null,
      },
      'POST',
      'Microbiology culture created.',
    );
    if (ok) setMicroForm(emptyMicroForm);
  }

  async function createMolecular() {
    const ok = await act(
      '/diagnostics-plus/molecular',
      'molecular',
      {
        patientId: molecularForm.patientId,
        testCode: molecularForm.testCode,
        testName: molecularForm.testName,
        method: molecularForm.method || null,
      },
      'POST',
      'Molecular test ordered.',
    );
    if (ok) setMolecularForm(emptyMolecularForm);
  }

  async function createPhlebotomy() {
    const ok = await act(
      '/diagnostics-plus/phlebotomy',
      'phlebotomy',
      {
        ward: phlebotomyForm.ward,
        patientId: phlebotomyForm.patientId,
        collectorId: phlebotomyForm.collectorId || null,
        scheduledAt: phlebotomyForm.scheduledAt,
        samplesCount: Number(phlebotomyForm.samplesCount || 0),
      },
      'POST',
      'Phlebotomy round scheduled.',
    );
    if (ok) setPhlebotomyForm(emptyPhlebotomyForm);
  }

  async function createTeleradiology() {
    const ok = await act(
      '/diagnostics-plus/teleradiology',
      'teleradiology',
      {
        patientId: teleradiologyForm.patientId,
        studyType: teleradiologyForm.studyType,
        remoteRadiologist: teleradiologyForm.remoteRadiologist || null,
        priority: teleradiologyForm.priority,
      },
      'POST',
      'Teleradiology case sent.',
    );
    if (ok) setTeleradiologyForm(emptyTeleradiologyForm);
  }

  async function createDose() {
    const ok = await act(
      '/diagnostics-plus/radiation-dose',
      'dose',
      {
        patientId: doseForm.patientId,
        modality: doseForm.modality,
        studyType: doseForm.studyType,
        doseMsv: Number(doseForm.doseMsv),
        bodyPart: doseForm.bodyPart || null,
        aerbReference: doseForm.aerbReference || null,
      },
      'POST',
      'Radiation dose recorded.',
    );
    if (ok) setDoseForm(emptyDoseForm);
  }

  async function createContrast() {
    const ok = await act(
      '/diagnostics-plus/contrast-consents',
      'contrast',
      {
        patientId: contrastForm.patientId,
        studyType: contrastForm.studyType,
        contrastAgent: contrastForm.contrastAgent || null,
        egfr: contrastForm.egfr ? Number(contrastForm.egfr) : null,
        allergyScreened: contrastForm.allergyScreened,
      },
      'POST',
      'Contrast consent created.',
    );
    if (ok) setContrastForm(emptyContrastForm);
  }

  async function createDicom() {
    const ok = await act(
      '/diagnostics-plus/dicom-links',
      'dicom',
      {
        patientId: dicomForm.patientId,
        accessionNo: dicomForm.accessionNo,
        studyUid: dicomForm.studyUid,
        pacsUrl: dicomForm.pacsUrl || null,
        modality: dicomForm.modality || null,
      },
      'POST',
      'DICOM study linked.',
    );
    if (ok) setDicomForm(emptyDicomForm);
  }

  const cards = summary
    ? [
        { label: 'Pending histopath', value: String(summary.pendingHistopath ?? 0) },
        { label: 'Active microbiology', value: String(summary.activeMicro ?? 0) },
        { label: 'Pending molecular', value: String(summary.pendingMolecular ?? 0) },
        { label: 'Scheduled phlebotomy', value: String(summary.scheduledPhlebotomy ?? 0) },
        { label: 'Open teleradiology', value: String(summary.openTeleradiology ?? 0) },
        { label: 'Radiation dose records', value: String(summary.radiationDoseRecords ?? 0) },
        { label: 'Pending contrast consents', value: String(summary.pendingContrastConsents ?? 0) },
        { label: 'Linked DICOM studies', value: String(summary.linkedDicomStudies ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Diagnostics Depth Plus')}
        description="Histopathology, microbiology, molecular, phlebotomy, teleradiology, radiation dose, contrast consent and DICOM linking."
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
            <TabsTrigger value="histopath">Histopath</TabsTrigger>
            <TabsTrigger value="micro">Microbiology</TabsTrigger>
            <TabsTrigger value="molecular">Molecular</TabsTrigger>
            <TabsTrigger value="phlebotomy">Phlebotomy</TabsTrigger>
            <TabsTrigger value="teleradiology">Teleradiology</TabsTrigger>
            <TabsTrigger value="radiation">Radiation dose</TabsTrigger>
            <TabsTrigger value="contrast">Contrast consent</TabsTrigger>
            <TabsTrigger value="dicom">DICOM</TabsTrigger>
          </TabsList>

          <TabsContent value="histopath">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Accession</TableHead>
                      <TableHead>Specimen</TableHead>
                      <TableHead>Diagnosis</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Reported at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {histopath.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No histopathology cases recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {histopath.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.accessionNo}</TableCell>
                        <TableCell>{row.specimenType}</TableCell>
                        <TableCell>{row.diagnosis ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.reportedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'RECEIVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `histopath-${row.id}`}
                                  onClick={() => void act(`/diagnostics-plus/histopath/${row.id}/status`, `histopath-${row.id}`, { status: 'PROCESSED' }, 'PATCH')}
                                >
                                  Mark processed
                                </Button>
                              ) : null}
                              {row.status === 'PROCESSED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `histopath-${row.id}`}
                                  onClick={() => void act(`/diagnostics-plus/histopath/${row.id}/status`, `histopath-${row.id}`, { status: 'REPORTED' }, 'PATCH')}
                                >
                                  Mark reported
                                </Button>
                              ) : null}
                              {row.status === 'REPORTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `histopath-${row.id}`}
                                  onClick={() => void act(`/diagnostics-plus/histopath/${row.id}/status`, `histopath-${row.id}`, { status: 'AMENDED' }, 'PATCH')}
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

              <Can anyOf={WRITE_PERM}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New histopathology case</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Histopath patient ID" value={histopathForm.patientId} onChange={(e) => setHistopathForm({ ...histopathForm, patientId: e.target.value })} />
                      <Input label="Specimen type" value={histopathForm.specimenType} onChange={(e) => setHistopathForm({ ...histopathForm, specimenType: e.target.value })} />
                      <Input label="Accession number" value={histopathForm.accessionNo} onChange={(e) => setHistopathForm({ ...histopathForm, accessionNo: e.target.value })} />
                    </div>
                    <Textarea aria-label="Gross finding" rows={2} value={histopathForm.grossFinding} onChange={(e) => setHistopathForm({ ...histopathForm, grossFinding: e.target.value })} />
                    <Textarea aria-label="Microscopy" rows={2} value={histopathForm.microscopy} onChange={(e) => setHistopathForm({ ...histopathForm, microscopy: e.target.value })} />
                    <Textarea aria-label="Diagnosis" rows={2} value={histopathForm.diagnosis} onChange={(e) => setHistopathForm({ ...histopathForm, diagnosis: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'histopath' || !histopathForm.patientId.trim() || !histopathForm.specimenType.trim() || !histopathForm.accessionNo.trim()}
                        onClick={() => void createHistopath()}
                      >
                        Create histopath case
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="micro">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Specimen</TableHead>
                      <TableHead>Organism</TableHead>
                      <TableHead>Sensitivity</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Result at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {micro.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No microbiology cultures recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {micro.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.specimenType}</TableCell>
                        <TableCell>{row.organism ?? '-'}</TableCell>
                        <TableCell>{row.sensitivity ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.resultAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'COLLECTED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `micro-${row.id}`}
                                  onClick={() => void act(`/diagnostics-plus/micro/${row.id}/status`, `micro-${row.id}`, { status: 'INCUBATING' }, 'PATCH')}
                                >
                                  Incubate
                                </Button>
                              ) : null}
                              {row.status === 'INCUBATING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `micro-${row.id}`}
                                    onClick={() => void act(`/diagnostics-plus/micro/${row.id}/status`, `micro-${row.id}`, { status: 'POSITIVE' }, 'PATCH')}
                                  >
                                    Mark positive
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `micro-${row.id}`}
                                    onClick={() => void act(`/diagnostics-plus/micro/${row.id}/status`, `micro-${row.id}`, { status: 'NEGATIVE' }, 'PATCH')}
                                  >
                                    Mark negative
                                  </Button>
                                </>
                              ) : null}
                              {['POSITIVE', 'NEGATIVE'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `micro-${row.id}`}
                                  onClick={() => void act(`/diagnostics-plus/micro/${row.id}/status`, `micro-${row.id}`, { status: 'REPORTED' }, 'PATCH')}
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

              <Can anyOf={WRITE_PERM}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New microbiology culture</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Micro patient ID" value={microForm.patientId} onChange={(e) => setMicroForm({ ...microForm, patientId: e.target.value })} />
                      <Input label="Micro specimen type" value={microForm.specimenType} onChange={(e) => setMicroForm({ ...microForm, specimenType: e.target.value })} />
                      <Input label="Organism" value={microForm.organism} onChange={(e) => setMicroForm({ ...microForm, organism: e.target.value })} />
                    </div>
                    <Textarea aria-label="Sensitivity" rows={2} value={microForm.sensitivity} onChange={(e) => setMicroForm({ ...microForm, sensitivity: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'micro' || !microForm.patientId.trim() || !microForm.specimenType.trim()}
                        onClick={() => void createMicro()}
                      >
                        Create culture
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="molecular">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Code</TableHead>
                      <TableHead>Test</TableHead>
                      <TableHead>Method</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Resulted at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {molecular.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No molecular tests ordered.</TableCell>
                      </TableRow>
                    ) : null}
                    {molecular.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.testCode}</TableCell>
                        <TableCell>{row.testName}</TableCell>
                        <TableCell>{row.method ?? '-'}</TableCell>
                        <TableCell>{row.result ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.resultedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ORDERED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `molecular-${row.id}`}
                                  onClick={() => void act(`/diagnostics-plus/molecular/${row.id}/status`, `molecular-${row.id}`, { status: 'IN_PROGRESS' }, 'PATCH')}
                                >
                                  Start
                                </Button>
                              ) : null}
                              {row.status === 'IN_PROGRESS' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `molecular-${row.id}`}
                                  onClick={() => void act(`/diagnostics-plus/molecular/${row.id}/status`, `molecular-${row.id}`, { status: 'RESULTED' }, 'PATCH')}
                                >
                                  Mark resulted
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

              <Can anyOf={WRITE_PERM}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Order molecular test</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Molecular patient ID" value={molecularForm.patientId} onChange={(e) => setMolecularForm({ ...molecularForm, patientId: e.target.value })} />
                      <Input label="Test code" value={molecularForm.testCode} onChange={(e) => setMolecularForm({ ...molecularForm, testCode: e.target.value })} />
                      <Input label="Test name" value={molecularForm.testName} onChange={(e) => setMolecularForm({ ...molecularForm, testName: e.target.value })} />
                      <Input label="Method" value={molecularForm.method} onChange={(e) => setMolecularForm({ ...molecularForm, method: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'molecular' || !molecularForm.patientId.trim() || !molecularForm.testCode.trim() || !molecularForm.testName.trim()}
                        onClick={() => void createMolecular()}
                      >
                        Order test
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="phlebotomy">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Ward</TableHead>
                      <TableHead>Collector</TableHead>
                      <TableHead>Scheduled at</TableHead>
                      <TableHead>Collected at</TableHead>
                      <TableHead>Samples</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {phlebotomy.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No phlebotomy rounds scheduled.</TableCell>
                      </TableRow>
                    ) : null}
                    {phlebotomy.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.ward}</TableCell>
                        <TableCell>{row.collectorId ? row.collectorId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.scheduledAt ?? '-'}</TableCell>
                        <TableCell>{row.collectedAt ?? '-'}</TableCell>
                        <TableCell>{row.samplesCount}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'SCHEDULED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `phlebotomy-${row.id}`}
                                    onClick={() => void act(`/diagnostics-plus/phlebotomy/${row.id}/status`, `phlebotomy-${row.id}`, { status: 'COLLECTED' }, 'PATCH')}
                                  >
                                    Mark collected
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `phlebotomy-${row.id}`}
                                    onClick={() => void act(`/diagnostics-plus/phlebotomy/${row.id}/status`, `phlebotomy-${row.id}`, { status: 'MISSED' }, 'PATCH')}
                                  >
                                    Mark missed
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

              <Can anyOf={WRITE_PERM}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Schedule phlebotomy round</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Ward" value={phlebotomyForm.ward} onChange={(e) => setPhlebotomyForm({ ...phlebotomyForm, ward: e.target.value })} />
                      <Input label="Phlebotomy patient ID" value={phlebotomyForm.patientId} onChange={(e) => setPhlebotomyForm({ ...phlebotomyForm, patientId: e.target.value })} />
                      <Input label="Collector ID" value={phlebotomyForm.collectorId} onChange={(e) => setPhlebotomyForm({ ...phlebotomyForm, collectorId: e.target.value })} />
                      <Input label="Scheduled at" type="datetime-local" value={phlebotomyForm.scheduledAt} onChange={(e) => setPhlebotomyForm({ ...phlebotomyForm, scheduledAt: e.target.value })} />
                      <Input label="Samples count" type="number" value={phlebotomyForm.samplesCount} onChange={(e) => setPhlebotomyForm({ ...phlebotomyForm, samplesCount: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'phlebotomy' || !phlebotomyForm.ward.trim() || !phlebotomyForm.patientId.trim() || !phlebotomyForm.scheduledAt}
                        onClick={() => void createPhlebotomy()}
                      >
                        Schedule round
                      </Button>
                    </div>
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
                      <TableHead>Study</TableHead>
                      <TableHead>Remote radiologist</TableHead>
                      <TableHead>Priority</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Sent at</TableHead>
                      <TableHead>Reported at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {teleradiology.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No teleradiology cases sent.</TableCell>
                      </TableRow>
                    ) : null}
                    {teleradiology.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.studyType}</TableCell>
                        <TableCell>{row.remoteRadiologist ?? '-'}</TableCell>
                        <TableCell>{row.priority}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.sentAt ?? '-'}</TableCell>
                        <TableCell>{row.reportedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'REPORTED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `teleradiology-${row.id}`}
                                  onClick={() => void act(`/diagnostics-plus/teleradiology/${row.id}/status`, `teleradiology-${row.id}`, { status: 'REPORTED' }, 'PATCH')}
                                >
                                  Mark reported
                                </Button>
                              ) : null}
                              {row.status === 'SENT' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `teleradiology-${row.id}`}
                                  onClick={() => void act(`/diagnostics-plus/teleradiology/${row.id}/status`, `teleradiology-${row.id}`, { status: 'ESCALATED' }, 'PATCH')}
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

              <Can anyOf={WRITE_PERM}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Send teleradiology case</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Teleradiology patient ID" value={teleradiologyForm.patientId} onChange={(e) => setTeleradiologyForm({ ...teleradiologyForm, patientId: e.target.value })} />
                      <Input label="Study type" value={teleradiologyForm.studyType} onChange={(e) => setTeleradiologyForm({ ...teleradiologyForm, studyType: e.target.value })} />
                      <Input label="Remote radiologist" value={teleradiologyForm.remoteRadiologist} onChange={(e) => setTeleradiologyForm({ ...teleradiologyForm, remoteRadiologist: e.target.value })} />
                      <Select label="Priority" value={teleradiologyForm.priority} onChange={(e) => setTeleradiologyForm({ ...teleradiologyForm, priority: e.target.value })}>
                        {TELERADIOLOGY_PRIORITIES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'teleradiology' || !teleradiologyForm.patientId.trim() || !teleradiologyForm.studyType.trim()}
                        onClick={() => void createTeleradiology()}
                      >
                        Send case
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="radiation">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Modality</TableHead>
                      <TableHead>Study</TableHead>
                      <TableHead>Dose (mSv)</TableHead>
                      <TableHead>Body part</TableHead>
                      <TableHead>AERB reference</TableHead>
                      <TableHead>Recorded at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {dose.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No radiation dose records.</TableCell>
                      </TableRow>
                    ) : null}
                    {dose.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.modality}</TableCell>
                        <TableCell>{row.studyType}</TableCell>
                        <TableCell>{row.doseMsv}</TableCell>
                        <TableCell>{row.bodyPart ?? '-'}</TableCell>
                        <TableCell>{row.aerbReference ?? '-'}</TableCell>
                        <TableCell>{row.recordedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf={WRITE_PERM}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record radiation dose</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Dose patient ID" value={doseForm.patientId} onChange={(e) => setDoseForm({ ...doseForm, patientId: e.target.value })} />
                      <Input label="Modality" value={doseForm.modality} onChange={(e) => setDoseForm({ ...doseForm, modality: e.target.value })} />
                      <Input label="Dose study type" value={doseForm.studyType} onChange={(e) => setDoseForm({ ...doseForm, studyType: e.target.value })} />
                      <Input label="Dose mSv" type="number" value={doseForm.doseMsv} onChange={(e) => setDoseForm({ ...doseForm, doseMsv: e.target.value })} />
                      <Input label="Body part" value={doseForm.bodyPart} onChange={(e) => setDoseForm({ ...doseForm, bodyPart: e.target.value })} />
                      <Input label="AERB reference" value={doseForm.aerbReference} onChange={(e) => setDoseForm({ ...doseForm, aerbReference: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'dose' || !doseForm.patientId.trim() || !doseForm.modality.trim() || !doseForm.studyType.trim() || !doseForm.doseMsv}
                        onClick={() => void createDose()}
                      >
                        Record dose
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="contrast">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Study</TableHead>
                      <TableHead>Agent</TableHead>
                      <TableHead>eGFR</TableHead>
                      <TableHead>Allergy screened</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Consented at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {contrast.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No contrast consents recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {contrast.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.studyType}</TableCell>
                        <TableCell>{row.contrastAgent ?? '-'}</TableCell>
                        <TableCell>{row.egfr ?? '-'}</TableCell>
                        <TableCell>{row.allergyScreened ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.consentedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `contrast-${row.id}`}
                                    onClick={() => void act(`/diagnostics-plus/contrast-consents/${row.id}/status`, `contrast-${row.id}`, { status: 'CONSENTED' }, 'PATCH')}
                                  >
                                    Mark consented
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `contrast-${row.id}`}
                                    onClick={() => void act(`/diagnostics-plus/contrast-consents/${row.id}/status`, `contrast-${row.id}`, { status: 'DECLINED' }, 'PATCH')}
                                  >
                                    Mark declined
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

              <Can anyOf={WRITE_PERM}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New contrast consent</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Contrast patient ID" value={contrastForm.patientId} onChange={(e) => setContrastForm({ ...contrastForm, patientId: e.target.value })} />
                      <Input label="Contrast study type" value={contrastForm.studyType} onChange={(e) => setContrastForm({ ...contrastForm, studyType: e.target.value })} />
                      <Input label="Contrast agent" value={contrastForm.contrastAgent} onChange={(e) => setContrastForm({ ...contrastForm, contrastAgent: e.target.value })} />
                      <Input label="eGFR" type="number" value={contrastForm.egfr} onChange={(e) => setContrastForm({ ...contrastForm, egfr: e.target.value })} />
                      <Select
                        label="Allergy screened"
                        value={contrastForm.allergyScreened ? 'true' : 'false'}
                        onChange={(e) => setContrastForm({ ...contrastForm, allergyScreened: e.target.value === 'true' })}
                      >
                        <option value="false">No</option>
                        <option value="true">Yes</option>
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'contrast' || !contrastForm.patientId.trim() || !contrastForm.studyType.trim()}
                        onClick={() => void createContrast()}
                      >
                        Create contrast consent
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
                      <TableHead>Patient</TableHead>
                      <TableHead>Accession</TableHead>
                      <TableHead>Study UID</TableHead>
                      <TableHead>PACS URL</TableHead>
                      <TableHead>Modality</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Linked at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {dicom.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No DICOM studies linked.</TableCell>
                      </TableRow>
                    ) : null}
                    {dicom.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.accessionNo}</TableCell>
                        <TableCell>{row.studyUid}</TableCell>
                        <TableCell>{row.pacsUrl ?? '-'}</TableCell>
                        <TableCell>{row.modality ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.linkedAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf={DICOM_PERM}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Link DICOM study</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="DICOM patient ID" value={dicomForm.patientId} onChange={(e) => setDicomForm({ ...dicomForm, patientId: e.target.value })} />
                      <Input label="DICOM accession number" value={dicomForm.accessionNo} onChange={(e) => setDicomForm({ ...dicomForm, accessionNo: e.target.value })} />
                      <Input label="Study UID" value={dicomForm.studyUid} onChange={(e) => setDicomForm({ ...dicomForm, studyUid: e.target.value })} />
                      <Input label="PACS URL" value={dicomForm.pacsUrl} onChange={(e) => setDicomForm({ ...dicomForm, pacsUrl: e.target.value })} />
                      <Input label="DICOM modality" value={dicomForm.modality} onChange={(e) => setDicomForm({ ...dicomForm, modality: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'dicom' || !dicomForm.patientId.trim() || !dicomForm.accessionNo.trim() || !dicomForm.studyUid.trim()}
                        onClick={() => void createDicom()}
                      >
                        Link DICOM study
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
