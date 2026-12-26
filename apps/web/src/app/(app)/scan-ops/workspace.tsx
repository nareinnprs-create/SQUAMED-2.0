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
import { BarcodeScannerInput, PrintLabelPreview, ScanResultBadge } from '@/components/scan/barcode-scanner-input';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const SCANNER_TYPES = ['BARCODE', 'QR', 'RFID', 'BCMA'];
const SCAN_TYPES = ['WRISTBAND', 'SPECIMEN', 'DRUG', 'IMPLANT', 'PASS'];
const LABEL_TYPES = ['WRISTBAND', 'SPECIMEN', 'DRUG', 'IMPLANT', 'STATUTORY'];
const STATUTORY_TYPES = ['MLC', 'PCPNDT', 'BMW', 'NDPS', 'AERB', 'BIRTH_DEATH'];

interface ScannerDevice {
  id: string;
  deviceCode: string;
  location: string | null;
  scannerType: string;
  status: string;
}

interface BarcodeScan {
  id: string;
  scannerId: string | null;
  patientId: string | null;
  scanType: string;
  scannedCode: string;
  result: string;
  status: string;
  scannedAt: string | null;
}

interface LabelTemplate {
  id: string;
  templateCode: string;
  name: string;
  labelType: string;
  format: string;
  status: string;
}

interface LabelPrintJob {
  id: string;
  templateId: string | null;
  patientId: string | null;
  referenceRef: string | null;
  copies: number;
  status: string;
  printedAt: string | null;
}

interface WristbandPrint {
  id: string;
  patientId: string;
  bandCode: string;
  status: string;
  printedAt: string | null;
}

interface SpecimenLabel {
  id: string;
  patientId: string | null;
  specimenRef: string;
  barcode: string;
  status: string;
  printedAt: string | null;
}

interface StatutoryPrint {
  id: string;
  printType: string;
  referenceRef: string | null;
  status: string;
  printedAt: string | null;
}

interface Summary {
  activeScanners: number;
  recordedScans: number;
  mismatchedScans: number;
  activeTemplates: number;
  queuedPrintJobs: number;
  printedWristbands: number;
  printedSpecimenLabels: number;
  queuedStatutoryPrints: number;
}

const emptyScannerForm = { deviceCode: '', location: '', scannerType: 'BARCODE' };
const emptyScanForm = { scannerId: '', patientId: '', scanType: 'WRISTBAND', scannedCode: '' };
const emptyTemplateForm = { templateCode: '', name: '', labelType: 'WRISTBAND', format: 'ZPL' };
const emptyPrintJobForm = { templateId: '', patientId: '', referenceRef: '', copies: '1' };
const emptyWristbandForm = { patientId: '', bandCode: '' };
const emptySpecimenForm = { patientId: '', specimenRef: '', barcode: '' };
const emptyStatutoryForm = { printType: 'MLC', referenceRef: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'PRINTED', 'VERIFIED', 'MATCH'].includes(upper)) return 'success';
  if (['INACTIVE', 'FAILED', 'MISMATCH', 'VOID'].includes(upper)) return 'critical';
  if (['QUEUED', 'RECORDED', 'UNKNOWN'].includes(upper)) return 'warning';
  return 'neutral';
}

export function ScanOpsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('scanners');
  const [scanners, setScanners] = useState<ScannerDevice[]>([]);
  const [scans, setScans] = useState<BarcodeScan[]>([]);
  const [templates, setTemplates] = useState<LabelTemplate[]>([]);
  const [printJobs, setPrintJobs] = useState<LabelPrintJob[]>([]);
  const [wristbands, setWristbands] = useState<WristbandPrint[]>([]);
  const [specimens, setSpecimens] = useState<SpecimenLabel[]>([]);
  const [statutory, setStatutory] = useState<StatutoryPrint[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [scannerForm, setScannerForm] = useState(emptyScannerForm);
  const [scanForm, setScanForm] = useState(emptyScanForm);
  const [templateForm, setTemplateForm] = useState(emptyTemplateForm);
  const [printJobForm, setPrintJobForm] = useState(emptyPrintJobForm);
  const [wristbandForm, setWristbandForm] = useState(emptyWristbandForm);
  const [specimenForm, setSpecimenForm] = useState(emptySpecimenForm);
  const [statutoryForm, setStatutoryForm] = useState(emptyStatutoryForm);

  const load = useCallback(async () => {
    try {
      const [sc, sn, tp, pj, wb, sp, st, sum] = await Promise.all([
        apiFetch<ScannerDevice[]>('/scan-ops/scanners').catch(() => [] as ScannerDevice[]),
        apiFetch<BarcodeScan[]>('/scan-ops/scans').catch(() => [] as BarcodeScan[]),
        apiFetch<LabelTemplate[]>('/scan-ops/label-templates').catch(() => [] as LabelTemplate[]),
        apiFetch<LabelPrintJob[]>('/scan-ops/print-jobs').catch(() => [] as LabelPrintJob[]),
        apiFetch<WristbandPrint[]>('/scan-ops/wristbands').catch(() => [] as WristbandPrint[]),
        apiFetch<SpecimenLabel[]>('/scan-ops/specimen-labels').catch(() => [] as SpecimenLabel[]),
        apiFetch<StatutoryPrint[]>('/scan-ops/statutory-prints').catch(() => [] as StatutoryPrint[]),
        apiFetch<Summary>('/scan-ops/summary').catch(() => null),
      ]);
      setScanners(Array.isArray(sc) ? sc : []);
      setScans(Array.isArray(sn) ? sn : []);
      setTemplates(Array.isArray(tp) ? tp : []);
      setPrintJobs(Array.isArray(pj) ? pj : []);
      setWristbands(Array.isArray(wb) ? wb : []);
      setSpecimens(Array.isArray(sp) ? sp : []);
      setStatutory(Array.isArray(st) ? st : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load scan operations workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['scanops'], load);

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

  async function createScanner() {
    const ok = await act('/scan-ops/scanners', 'scanner', {
      deviceCode: scannerForm.deviceCode,
      location: scannerForm.location || null,
      scannerType: scannerForm.scannerType,
    });
    if (ok) {
      setScannerForm(emptyScannerForm);
      setNotice('Scanner registered.');
    }
  }

  async function createScan() {
    const ok = await act('/scan-ops/scans', 'scan', {
      scannerId: scanForm.scannerId || null,
      patientId: scanForm.patientId || null,
      scanType: scanForm.scanType,
      scannedCode: scanForm.scannedCode,
    });
    if (ok) {
      setScanForm(emptyScanForm);
      setNotice('Scan recorded.');
    }
  }

  async function createTemplate() {
    const ok = await act('/scan-ops/label-templates', 'template', {
      templateCode: templateForm.templateCode,
      name: templateForm.name,
      labelType: templateForm.labelType,
      format: templateForm.format || 'ZPL',
    });
    if (ok) {
      setTemplateForm(emptyTemplateForm);
      setNotice('Label template created.');
    }
  }

  async function createPrintJob() {
    const ok = await act('/scan-ops/print-jobs', 'printJob', {
      templateId: printJobForm.templateId || null,
      patientId: printJobForm.patientId || null,
      referenceRef: printJobForm.referenceRef || null,
      copies: Number(printJobForm.copies) || 1,
    });
    if (ok) {
      setPrintJobForm(emptyPrintJobForm);
      setNotice('Print job queued.');
    }
  }

  async function createWristband() {
    const ok = await act('/scan-ops/wristbands', 'wristband', {
      patientId: wristbandForm.patientId,
      bandCode: wristbandForm.bandCode,
    });
    if (ok) {
      setWristbandForm(emptyWristbandForm);
      setNotice('Wristband printed.');
    }
  }

  async function createSpecimenLabel() {
    const ok = await act('/scan-ops/specimen-labels', 'specimen', {
      patientId: specimenForm.patientId || null,
      specimenRef: specimenForm.specimenRef,
      barcode: specimenForm.barcode,
    });
    if (ok) {
      setSpecimenForm(emptySpecimenForm);
      setNotice('Specimen label printed.');
    }
  }

  async function createStatutoryPrint() {
    const ok = await act('/scan-ops/statutory-prints', 'statutory', {
      printType: statutoryForm.printType,
      referenceRef: statutoryForm.referenceRef || null,
    });
    if (ok) {
      setStatutoryForm(emptyStatutoryForm);
      setNotice('Statutory print queued.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active scanners', value: String(summary.activeScanners ?? 0) },
        { label: 'Recorded scans', value: String(summary.recordedScans ?? 0) },
        { label: 'Mismatched scans', value: String(summary.mismatchedScans ?? 0) },
        { label: 'Active templates', value: String(summary.activeTemplates ?? 0) },
        { label: 'Queued print jobs', value: String(summary.queuedPrintJobs ?? 0) },
        { label: 'Printed wristbands', value: String(summary.printedWristbands ?? 0) },
        { label: 'Printed specimen labels', value: String(summary.printedSpecimenLabels ?? 0) },
        { label: 'Queued statutory prints', value: String(summary.queuedStatutoryPrints ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Scan, BCMA & Label Printing')}
        description="Scanner devices, barcode scans with BCMA mismatch alerts, label templates, print jobs, wristbands, specimen labels and statutory prints."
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
            <TabsTrigger value="scanners">Scanners</TabsTrigger>
            <TabsTrigger value="scans">Scans</TabsTrigger>
            <TabsTrigger value="templates">Label templates</TabsTrigger>
            <TabsTrigger value="print-jobs">Print jobs</TabsTrigger>
            <TabsTrigger value="wristbands">Wristbands</TabsTrigger>
            <TabsTrigger value="specimens">Specimen labels</TabsTrigger>
            <TabsTrigger value="statutory">Statutory prints</TabsTrigger>
          </TabsList>

          <TabsContent value="scanners">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Device code</TableHead>
                      <TableHead>Location</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {scanners.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No scanners registered.</TableCell>
                      </TableRow>
                    ) : null}
                    {scanners.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.deviceCode}</TableCell>
                        <TableCell>{row.location ?? '-'}</TableCell>
                        <TableCell>{row.scannerType}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="scanops:write:scan">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `scanner-${row.id}`}
                              onClick={() =>
                                void act(`/scan-ops/scanners/${row.id}/status`, `scanner-${row.id}`, {
                                  status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE',
                                }, 'PATCH')
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="scanops:write:scan">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Register scanner</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Scanner device code" value={scannerForm.deviceCode} onChange={(e) => setScannerForm({ ...scannerForm, deviceCode: e.target.value })} />
                      <Input label="Scanner location" value={scannerForm.location} onChange={(e) => setScannerForm({ ...scannerForm, location: e.target.value })} />
                      <Select label="Scanner type" value={scannerForm.scannerType} onChange={(e) => setScannerForm({ ...scannerForm, scannerType: e.target.value })}>
                        {SCANNER_TYPES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button disabled={busy === 'scanner' || !scannerForm.deviceCode.trim()} onClick={() => void createScanner()}>
                        Register scanner
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="scans">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Scanner</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Scanned code</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead /> 
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {scans.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No barcode scans recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {scans.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.scannerId ? row.scannerId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.scanType}</TableCell>
                        <TableCell>{row.scannedCode}</TableCell>
                        <TableCell>
                          <ScanResultBadge result={row.result} />
                        </TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="scanops:write:scan">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'VERIFIED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `scan-${row.id}`}
                                  onClick={() => void act(`/scan-ops/scans/${row.id}/status`, `scan-${row.id}`, { status: 'VERIFIED' }, 'PATCH')}
                                >
                                  Verify
                                </Button>
                              ) : null}
                              {row.status === 'RECORDED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `scan-${row.id}`}
                                  onClick={() => void act(`/scan-ops/scans/${row.id}/status`, `scan-${row.id}`, { status: 'MISMATCH' }, 'PATCH')}
                                >
                                  Mark mismatch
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

              <Can anyOf="scanops:write:scan">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record scan</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <BarcodeScannerInput onScan={(code) => setScanForm((prev) => ({ ...prev, scannedCode: code }))} busy={busy === 'scan'} />
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Scan scanner ID" value={scanForm.scannerId} onChange={(e) => setScanForm({ ...scanForm, scannerId: e.target.value })} />
                      <Input label="Scan patient ID" value={scanForm.patientId} onChange={(e) => setScanForm({ ...scanForm, patientId: e.target.value })} />
                      <Select label="Scan type" value={scanForm.scanType} onChange={(e) => setScanForm({ ...scanForm, scanType: e.target.value })}>
                        {SCAN_TYPES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                      <Input label="Scanned code" value={scanForm.scannedCode} onChange={(e) => setScanForm({ ...scanForm, scannedCode: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'scan' || !scanForm.scannedCode.trim()} onClick={() => void createScan()}>
                        Record scan
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="templates">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Template code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Label type</TableHead>
                      <TableHead>Format</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {templates.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No label templates.</TableCell>
                      </TableRow>
                    ) : null}
                    {templates.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.templateCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.labelType}</TableCell>
                        <TableCell>{row.format}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="scanops:print:label">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `template-${row.id}`}
                              onClick={() =>
                                void act(`/scan-ops/label-templates/${row.id}/status`, `template-${row.id}`, {
                                  status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE',
                                }, 'PATCH')
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="scanops:print:label">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New label template</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Template code" value={templateForm.templateCode} onChange={(e) => setTemplateForm({ ...templateForm, templateCode: e.target.value })} />
                      <Input label="Template name" value={templateForm.name} onChange={(e) => setTemplateForm({ ...templateForm, name: e.target.value })} />
                      <Select label="Label type" value={templateForm.labelType} onChange={(e) => setTemplateForm({ ...templateForm, labelType: e.target.value })}>
                        {LABEL_TYPES.map((l) => (
                          <option key={l} value={l}>
                            {l}
                          </option>
                        ))}
                      </Select>
                      <Input label="Template format" value={templateForm.format} onChange={(e) => setTemplateForm({ ...templateForm, format: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'template' || !templateForm.templateCode.trim() || !templateForm.name.trim()} onClick={() => void createTemplate()}>
                        Create label template
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="print-jobs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Template</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Reference</TableHead>
                      <TableHead>Copies</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Printed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {printJobs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No print jobs.</TableCell>
                      </TableRow>
                    ) : null}
                    {printJobs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.templateId ? row.templateId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.referenceRef ?? '-'}</TableCell>
                        <TableCell>{row.copies}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.printedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="scanops:print:label">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `printJob-${row.id}`}
                                    onClick={() => void act(`/scan-ops/print-jobs/${row.id}/status`, `printJob-${row.id}`, { status: 'PRINTED' }, 'PATCH')}
                                  >
                                    Mark printed
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `printJob-${row.id}`}
                                    onClick={() => void act(`/scan-ops/print-jobs/${row.id}/status`, `printJob-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                  >
                                    Mark failed
                                  </Button>
                                </>
                              ) : null}
                              {row.status === 'FAILED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `printJob-${row.id}`}
                                  onClick={() => void act(`/scan-ops/print-jobs/${row.id}/status`, `printJob-${row.id}`, { status: 'QUEUED' }, 'PATCH')}
                                >
                                  Requeue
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

              <Can anyOf="scanops:print:label">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue print job</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Print template ID" value={printJobForm.templateId} onChange={(e) => setPrintJobForm({ ...printJobForm, templateId: e.target.value })} />
                      <Input label="Print patient ID" value={printJobForm.patientId} onChange={(e) => setPrintJobForm({ ...printJobForm, patientId: e.target.value })} />
                      <Input label="Print reference" value={printJobForm.referenceRef} onChange={(e) => setPrintJobForm({ ...printJobForm, referenceRef: e.target.value })} />
                      <Input label="Print copies" value={printJobForm.copies} onChange={(e) => setPrintJobForm({ ...printJobForm, copies: e.target.value })} />
                    </div>
                    <PrintLabelPreview
                      title="Label preview"
                      labelType={templates.find((item) => item.id === printJobForm.templateId)?.labelType ?? 'WRISTBAND'}
                      lines={[
                        { label: 'Patient', value: printJobForm.patientId ? printJobForm.patientId.slice(0, 8) : '' },
                        { label: 'Reference', value: printJobForm.referenceRef },
                        { label: 'Copies', value: printJobForm.copies || '1' },
                      ]}
                    />
                    <div>
                      <Button disabled={busy === 'printJob'} onClick={() => void createPrintJob()}>
                        Queue print job
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="wristbands">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Band code</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Printed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {wristbands.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No wristbands printed.</TableCell>
                      </TableRow>
                    ) : null}
                    {wristbands.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.bandCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.printedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="scanops:print:label">
                            {row.status === 'PRINTED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `wristband-${row.id}`}
                                onClick={() => void act(`/scan-ops/wristbands/${row.id}/status`, `wristband-${row.id}`, { status: 'VOID' }, 'PATCH')}
                              >
                                Void
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="scanops:print:label">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Print wristband</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Wristband patient ID" value={wristbandForm.patientId} onChange={(e) => setWristbandForm({ ...wristbandForm, patientId: e.target.value })} />
                      <Input label="Wristband band code" value={wristbandForm.bandCode} onChange={(e) => setWristbandForm({ ...wristbandForm, bandCode: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'wristband' || !wristbandForm.patientId.trim() || !wristbandForm.bandCode.trim()} onClick={() => void createWristband()}>
                        Print wristband
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="specimens">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Specimen ref</TableHead>
                      <TableHead>Barcode</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Printed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {specimens.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No specimen labels printed.</TableCell>
                      </TableRow>
                    ) : null}
                    {specimens.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.specimenRef}</TableCell>
                        <TableCell>{row.barcode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.printedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="scanops:print:label">
                            {row.status === 'PRINTED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `specimen-${row.id}`}
                                onClick={() => void act(`/scan-ops/specimen-labels/${row.id}/status`, `specimen-${row.id}`, { status: 'VOID' }, 'PATCH')}
                              >
                                Void
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="scanops:print:label">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Print specimen label</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Specimen patient ID" value={specimenForm.patientId} onChange={(e) => setSpecimenForm({ ...specimenForm, patientId: e.target.value })} />
                      <Input label="Specimen reference" value={specimenForm.specimenRef} onChange={(e) => setSpecimenForm({ ...specimenForm, specimenRef: e.target.value })} />
                      <Input label="Specimen barcode" value={specimenForm.barcode} onChange={(e) => setSpecimenForm({ ...specimenForm, barcode: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'specimen' || !specimenForm.specimenRef.trim() || !specimenForm.barcode.trim()}
                        onClick={() => void createSpecimenLabel()}
                      >
                        Print specimen label
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="statutory">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Type</TableHead>
                      <TableHead>Reference</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Printed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {statutory.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No statutory prints.</TableCell>
                      </TableRow>
                    ) : null}
                    {statutory.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.printType}</TableCell>
                        <TableCell>{row.referenceRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.printedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="scanops:print:label">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `statutory-${row.id}`}
                                    onClick={() => void act(`/scan-ops/statutory-prints/${row.id}/status`, `statutory-${row.id}`, { status: 'PRINTED' }, 'PATCH')}
                                  >
                                    Mark printed
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `statutory-${row.id}`}
                                    onClick={() => void act(`/scan-ops/statutory-prints/${row.id}/status`, `statutory-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                  >
                                    Mark failed
                                  </Button>
                                </>
                              ) : null}
                              {row.status === 'FAILED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `statutory-${row.id}`}
                                  onClick={() => void act(`/scan-ops/statutory-prints/${row.id}/status`, `statutory-${row.id}`, { status: 'QUEUED' }, 'PATCH')}
                                >
                                  Requeue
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

              <Can anyOf="scanops:print:label">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue statutory print</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Select label="Statutory print type" value={statutoryForm.printType} onChange={(e) => setStatutoryForm({ ...statutoryForm, printType: e.target.value })}>
                        {STATUTORY_TYPES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                      <Input label="Statutory reference" value={statutoryForm.referenceRef} onChange={(e) => setStatutoryForm({ ...statutoryForm, referenceRef: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'statutory'} onClick={() => void createStatutoryPrint()}>
                        Queue statutory print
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
