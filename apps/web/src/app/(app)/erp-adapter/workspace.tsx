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

const ERP_NAMES = ['TALLY', 'ZOHO', 'SAP', 'ORACLE', 'CUSTOM'];
const EXPORT_TYPES = ['GL', 'AP', 'AR', 'INVENTORY'];
const FILING_TYPES = ['GSTR1', 'GSTR3B', 'TDS_24Q', 'TDS_26Q'];

interface ErpConnection {
  id: string;
  erpName: string;
  endpointUrl: string | null;
  credentialRef: string | null;
  status: string;
  createdAt: string | null;
}

interface ExportBatch {
  id: string;
  connectionId: string | null;
  batchCode: string;
  exportType: string;
  payloadJson: string | null;
  status: string;
  exportedAt: string | null;
}

interface GstSubmission {
  id: string;
  invoiceRef: string;
  hsnSac: string | null;
  taxableInr: number;
  gstInr: number;
  irn: string | null;
  status: string;
  submittedAt: string | null;
}

interface IrpAttempt {
  id: string;
  gstSubmissionId: string | null;
  attemptNo: number;
  responseJson: string | null;
  status: string;
  attemptedAt: string | null;
}

interface TdsSubmission {
  id: string;
  quarter: string;
  deducteeCount: number;
  tdsInr: number;
  challanRef: string | null;
  status: string;
  filedAt: string | null;
}

interface FilingAttempt {
  id: string;
  filingType: string;
  referenceRef: string | null;
  responseJson: string | null;
  status: string;
  attemptedAt: string | null;
}

interface Reconciliation {
  id: string;
  connectionId: string | null;
  period: string;
  sentCount: number;
  receivedCount: number;
  mismatchCount: number;
  status: string;
  reconciledAt: string | null;
}

interface Summary {
  connections: number;
  activeConnections: number;
  exportBatches: number;
  queuedBatches: number;
  gstSubmissions: number;
  acceptedGst: number;
  irpAttempts: number;
  tdsSubmissions: number;
  filedTds: number;
  filingAttempts: number;
  reconciliations: number;
  mismatches: number;
}

const emptyConnectionForm = { erpName: 'TALLY', endpointUrl: '', credentialRef: '' };
const emptyBatchForm = { connectionId: '', batchCode: '', exportType: 'GL', payloadJson: '' };
const emptyGstForm = { invoiceRef: '', hsnSac: '', taxableInr: '', gstInr: '', irn: '' };
const emptyIrpForm = { gstSubmissionId: '', attemptNo: '1', responseJson: '' };
const emptyTdsForm = { quarter: '', deducteeCount: '', tdsInr: '', challanRef: '' };
const emptyFilingForm = { filingType: 'GSTR1', referenceRef: '', responseJson: '' };
const emptyReconciliationForm = {
  connectionId: '',
  period: '',
  sentCount: '',
  receivedCount: '',
  mismatchCount: '',
};

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'EXPORTED', 'ACCEPTED', 'SUCCESS', 'FILED', 'REVISED', 'MATCHED', 'RECONCILED'].includes(upper)) {
    return 'success';
  }
  if (['FAILED', 'MISMATCH', 'INACTIVE'].includes(upper)) return 'critical';
  if (['PENDING', 'QUEUED'].includes(upper)) return 'warning';
  if (['SUBMITTED'].includes(upper)) return 'information';
  return 'neutral';
}

export function ErpAdapterWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('connections');
  const [connections, setConnections] = useState<ErpConnection[]>([]);
  const [batches, setBatches] = useState<ExportBatch[]>([]);
  const [gst, setGst] = useState<GstSubmission[]>([]);
  const [irp, setIrp] = useState<IrpAttempt[]>([]);
  const [tds, setTds] = useState<TdsSubmission[]>([]);
  const [filings, setFilings] = useState<FilingAttempt[]>([]);
  const [reconciliations, setReconciliations] = useState<Reconciliation[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [connectionForm, setConnectionForm] = useState(emptyConnectionForm);
  const [batchForm, setBatchForm] = useState(emptyBatchForm);
  const [gstForm, setGstForm] = useState(emptyGstForm);
  const [irpForm, setIrpForm] = useState(emptyIrpForm);
  const [tdsForm, setTdsForm] = useState(emptyTdsForm);
  const [filingForm, setFilingForm] = useState(emptyFilingForm);
  const [reconciliationForm, setReconciliationForm] = useState(emptyReconciliationForm);

  const load = useCallback(async () => {
    try {
      const [cn, ba, gs, ir, td, fi, rc, sm] = await Promise.all([
        apiFetch<ErpConnection[]>('/erp-adapter/connections').catch(() => [] as ErpConnection[]),
        apiFetch<ExportBatch[]>('/erp-adapter/export-batches').catch(() => [] as ExportBatch[]),
        apiFetch<GstSubmission[]>('/erp-adapter/gst-submissions').catch(() => [] as GstSubmission[]),
        apiFetch<IrpAttempt[]>('/erp-adapter/irp-attempts').catch(() => [] as IrpAttempt[]),
        apiFetch<TdsSubmission[]>('/erp-adapter/tds-submissions').catch(() => [] as TdsSubmission[]),
        apiFetch<FilingAttempt[]>('/erp-adapter/filing-attempts').catch(() => [] as FilingAttempt[]),
        apiFetch<Reconciliation[]>('/erp-adapter/reconciliations').catch(() => [] as Reconciliation[]),
        apiFetch<Summary>('/erp-adapter/summary').catch(() => null),
      ]);
      setConnections(Array.isArray(cn) ? cn : []);
      setBatches(Array.isArray(ba) ? ba : []);
      setGst(Array.isArray(gs) ? gs : []);
      setIrp(Array.isArray(ir) ? ir : []);
      setTds(Array.isArray(td) ? td : []);
      setFilings(Array.isArray(fi) ? fi : []);
      setReconciliations(Array.isArray(rc) ? rc : []);
      setSummary(sm);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load ERP adapter workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['erpadapter'], load);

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

  async function createConnection() {
    const ok = await act('/erp-adapter/connections', 'connection', {
      erpName: connectionForm.erpName,
      endpointUrl: connectionForm.endpointUrl || null,
      credentialRef: connectionForm.credentialRef || null,
    });
    if (ok) {
      setConnectionForm(emptyConnectionForm);
      setNotice('ERP connection saved.');
    }
  }

  async function createBatch() {
    const ok = await act('/erp-adapter/export-batches', 'batch', {
      connectionId: batchForm.connectionId || null,
      batchCode: batchForm.batchCode,
      exportType: batchForm.exportType,
      payloadJson: batchForm.payloadJson || null,
    });
    if (ok) {
      setBatchForm(emptyBatchForm);
      setNotice('Export batch queued.');
    }
  }

  async function createGst() {
    const ok = await act('/erp-adapter/gst-submissions', 'gst', {
      invoiceRef: gstForm.invoiceRef,
      hsnSac: gstForm.hsnSac || null,
      taxableInr: Number(gstForm.taxableInr || 0),
      gstInr: Number(gstForm.gstInr || 0),
      irn: gstForm.irn || null,
    });
    if (ok) {
      setGstForm(emptyGstForm);
      setNotice('GST submission created.');
    }
  }

  async function createIrp() {
    const ok = await act('/erp-adapter/irp-attempts', 'irp', {
      gstSubmissionId: irpForm.gstSubmissionId || null,
      attemptNo: Number(irpForm.attemptNo || 1),
      responseJson: irpForm.responseJson || null,
    });
    if (ok) {
      setIrpForm(emptyIrpForm);
      setNotice('IRP attempt recorded.');
    }
  }

  async function createTds() {
    const ok = await act('/erp-adapter/tds-submissions', 'tds', {
      quarter: tdsForm.quarter,
      deducteeCount: Number(tdsForm.deducteeCount || 0),
      tdsInr: Number(tdsForm.tdsInr || 0),
      challanRef: tdsForm.challanRef || null,
    });
    if (ok) {
      setTdsForm(emptyTdsForm);
      setNotice('TDS submission created.');
    }
  }

  async function createFiling() {
    const ok = await act('/erp-adapter/filing-attempts', 'filing', {
      filingType: filingForm.filingType,
      referenceRef: filingForm.referenceRef || null,
      responseJson: filingForm.responseJson || null,
    });
    if (ok) {
      setFilingForm(emptyFilingForm);
      setNotice('Filing attempt recorded.');
    }
  }

  async function createReconciliation() {
    const ok = await act('/erp-adapter/reconciliations', 'reconciliation', {
      connectionId: reconciliationForm.connectionId || null,
      period: reconciliationForm.period,
      sentCount: Number(reconciliationForm.sentCount || 0),
      receivedCount: Number(reconciliationForm.receivedCount || 0),
      mismatchCount: Number(reconciliationForm.mismatchCount || 0),
    });
    if (ok) {
      setReconciliationForm(emptyReconciliationForm);
      setNotice('Reconciliation created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active connections', value: String(summary.activeConnections ?? 0) },
        { label: 'Queued batches', value: String(summary.queuedBatches ?? 0) },
        { label: 'Accepted GST', value: String(summary.acceptedGst ?? 0) },
        { label: 'Filed TDS', value: String(summary.filedTds ?? 0) },
        { label: 'Reconciliations', value: String(summary.reconciliations ?? 0) },
        { label: 'Mismatches', value: String(summary.mismatches ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('ERP, GST & TDS Adapters')}
        description="ERP accounting connectors, export batches, GST/IRP e-invoicing, TDS filing and reconciliation."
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
            <TabsTrigger value="connections">Connections</TabsTrigger>
            <TabsTrigger value="batches">Export batches</TabsTrigger>
            <TabsTrigger value="gst">GST submissions</TabsTrigger>
            <TabsTrigger value="irp">IRP attempts</TabsTrigger>
            <TabsTrigger value="tds">TDS submissions</TabsTrigger>
            <TabsTrigger value="filings">Filing attempts</TabsTrigger>
            <TabsTrigger value="reconciliations">Reconciliations</TabsTrigger>
          </TabsList>

          <TabsContent value="connections">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>ERP</TableHead>
                      <TableHead>Endpoint URL</TableHead>
                      <TableHead>Credential ref</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {connections.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No ERP connections configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {connections.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.erpName}</TableCell>
                        <TableCell>{row.endpointUrl ?? '-'}</TableCell>
                        <TableCell>{row.credentialRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="erpadapter:write:erp">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `conn-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/erp-adapter/connections/${row.id}/status`,
                                  `conn-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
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

              <Can anyOf="erpadapter:write:erp">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New ERP connection</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Select label="ERP name" value={connectionForm.erpName} onChange={(e) => setConnectionForm({ ...connectionForm, erpName: e.target.value })}>
                        {ERP_NAMES.map((n) => (
                          <option key={n} value={n}>
                            {n}
                          </option>
                        ))}
                      </Select>
                      <Input label="Endpoint URL" value={connectionForm.endpointUrl} onChange={(e) => setConnectionForm({ ...connectionForm, endpointUrl: e.target.value })} />
                      <Input label="Credential reference" value={connectionForm.credentialRef} onChange={(e) => setConnectionForm({ ...connectionForm, credentialRef: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'connection'} onClick={() => void createConnection()}>
                        Create connection
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="batches">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Batch code</TableHead>
                      <TableHead>Export type</TableHead>
                      <TableHead>Connection</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Exported at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {batches.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No export batches queued.</TableCell>
                      </TableRow>
                    ) : null}
                    {batches.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.batchCode}</TableCell>
                        <TableCell>{row.exportType}</TableCell>
                        <TableCell>{row.connectionId ? row.connectionId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.exportedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="erpadapter:write:erp">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'EXPORTED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `batch-${row.id}`}
                                  onClick={() => void act(`/erp-adapter/export-batches/${row.id}/status`, `batch-${row.id}`, { status: 'EXPORTED' }, 'PATCH')}
                                >
                                  Mark exported
                                </Button>
                              ) : null}
                              {row.status === 'QUEUED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `batch-${row.id}`}
                                  onClick={() => void act(`/erp-adapter/export-batches/${row.id}/status`, `batch-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                >
                                  Mark failed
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

              <Can anyOf="erpadapter:write:erp">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New export batch</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Batch code" value={batchForm.batchCode} onChange={(e) => setBatchForm({ ...batchForm, batchCode: e.target.value })} />
                      <Select label="Export type" value={batchForm.exportType} onChange={(e) => setBatchForm({ ...batchForm, exportType: e.target.value })}>
                        {EXPORT_TYPES.map((x) => (
                          <option key={x} value={x}>
                            {x}
                          </option>
                        ))}
                      </Select>
                      <Input label="Connection ID" value={batchForm.connectionId} onChange={(e) => setBatchForm({ ...batchForm, connectionId: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Batch payload JSON"
                      rows={2}
                      value={batchForm.payloadJson}
                      onChange={(e) => setBatchForm({ ...batchForm, payloadJson: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'batch' || !batchForm.batchCode.trim()} onClick={() => void createBatch()}>
                        Queue export batch
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="gst">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Invoice</TableHead>
                      <TableHead>HSN/SAC</TableHead>
                      <TableHead>Taxable (INR)</TableHead>
                      <TableHead>GST (INR)</TableHead>
                      <TableHead>IRN</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {gst.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No GST submissions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {gst.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.invoiceRef}</TableCell>
                        <TableCell>{row.hsnSac ?? '-'}</TableCell>
                        <TableCell>{row.taxableInr}</TableCell>
                        <TableCell>{row.gstInr}</TableCell>
                        <TableCell>{row.irn ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="erpadapter:file:tax">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {['PENDING', 'FAILED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `gst-${row.id}`}
                                  onClick={() => void act(`/erp-adapter/gst-submissions/${row.id}/status`, `gst-${row.id}`, { status: 'SUBMITTED' }, 'PATCH')}
                                >
                                  Submit to IRP
                                </Button>
                              ) : null}
                              {row.status === 'SUBMITTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `gst-${row.id}`}
                                  onClick={() => void act(`/erp-adapter/gst-submissions/${row.id}/status`, `gst-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                >
                                  Mark failed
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

              <Can anyOf="erpadapter:write:erp">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New GST submission</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Invoice reference" value={gstForm.invoiceRef} onChange={(e) => setGstForm({ ...gstForm, invoiceRef: e.target.value })} />
                      <Input label="HSN/SAC" value={gstForm.hsnSac} onChange={(e) => setGstForm({ ...gstForm, hsnSac: e.target.value })} />
                      <Input label="Taxable value (INR)" value={gstForm.taxableInr} onChange={(e) => setGstForm({ ...gstForm, taxableInr: e.target.value })} />
                      <Input label="GST amount (INR)" value={gstForm.gstInr} onChange={(e) => setGstForm({ ...gstForm, gstInr: e.target.value })} />
                      <Input label="IRN (optional)" value={gstForm.irn} onChange={(e) => setGstForm({ ...gstForm, irn: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'gst' || !gstForm.invoiceRef.trim()} onClick={() => void createGst()}>
                        Create GST submission
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="irp">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>GST submission</TableHead>
                      <TableHead>Attempt</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Attempted at</TableHead>
                      <TableHead>Response</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {irp.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No IRP attempts recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {irp.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.gstSubmissionId ? row.gstSubmissionId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.attemptNo}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.attemptedAt ?? '-'}</TableCell>
                        <TableCell>{row.responseJson ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="erpadapter:file:tax">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'SUCCESS' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `irp-${row.id}`}
                                  onClick={() => void act(`/erp-adapter/irp-attempts/${row.id}/status`, `irp-${row.id}`, { status: 'SUCCESS' }, 'PATCH')}
                                >
                                  Mark success
                                </Button>
                              ) : null}
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `irp-${row.id}`}
                                  onClick={() => void act(`/erp-adapter/irp-attempts/${row.id}/status`, `irp-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                >
                                  Mark failed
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

              <Can anyOf="erpadapter:write:erp">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New IRP attempt</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="GST submission ID" value={irpForm.gstSubmissionId} onChange={(e) => setIrpForm({ ...irpForm, gstSubmissionId: e.target.value })} />
                      <Input label="Attempt number" value={irpForm.attemptNo} onChange={(e) => setIrpForm({ ...irpForm, attemptNo: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="IRP response JSON"
                      rows={2}
                      value={irpForm.responseJson}
                      onChange={(e) => setIrpForm({ ...irpForm, responseJson: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'irp'} onClick={() => void createIrp()}>
                        Record IRP attempt
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="tds">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Quarter</TableHead>
                      <TableHead>Deductees</TableHead>
                      <TableHead>TDS (INR)</TableHead>
                      <TableHead>Challan ref</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Filed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {tds.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No TDS submissions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {tds.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.quarter}</TableCell>
                        <TableCell>{row.deducteeCount}</TableCell>
                        <TableCell>{row.tdsInr}</TableCell>
                        <TableCell>{row.challanRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.filedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="erpadapter:file:tax">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `tds-${row.id}`}
                                  onClick={() => void act(`/erp-adapter/tds-submissions/${row.id}/status`, `tds-${row.id}`, { status: 'FILED' }, 'PATCH')}
                                >
                                  File TDS
                                </Button>
                              ) : null}
                              {row.status === 'FILED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `tds-${row.id}`}
                                  onClick={() => void act(`/erp-adapter/tds-submissions/${row.id}/status`, `tds-${row.id}`, { status: 'REVISED' }, 'PATCH')}
                                >
                                  Mark revised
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

              <Can anyOf="erpadapter:write:erp">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New TDS submission</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Quarter" value={tdsForm.quarter} onChange={(e) => setTdsForm({ ...tdsForm, quarter: e.target.value })} />
                      <Input label="Deductee count" value={tdsForm.deducteeCount} onChange={(e) => setTdsForm({ ...tdsForm, deducteeCount: e.target.value })} />
                      <Input label="TDS amount (INR)" value={tdsForm.tdsInr} onChange={(e) => setTdsForm({ ...tdsForm, tdsInr: e.target.value })} />
                      <Input label="Challan reference" value={tdsForm.challanRef} onChange={(e) => setTdsForm({ ...tdsForm, challanRef: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'tds' || !tdsForm.quarter.trim()} onClick={() => void createTds()}>
                        Create TDS submission
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="filings">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Filing type</TableHead>
                      <TableHead>Reference</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Attempted at</TableHead>
                      <TableHead>Response</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {filings.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No filing attempts recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {filings.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.filingType}</TableCell>
                        <TableCell>{row.referenceRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.attemptedAt ?? '-'}</TableCell>
                        <TableCell>{row.responseJson ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="erpadapter:file:tax">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'SUCCESS' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `filing-${row.id}`}
                                  onClick={() => void act(`/erp-adapter/filing-attempts/${row.id}/status`, `filing-${row.id}`, { status: 'SUCCESS' }, 'PATCH')}
                                >
                                  Mark success
                                </Button>
                              ) : null}
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `filing-${row.id}`}
                                  onClick={() => void act(`/erp-adapter/filing-attempts/${row.id}/status`, `filing-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                >
                                  Mark failed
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

              <Can anyOf="erpadapter:write:erp">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New filing attempt</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Select label="Filing type" value={filingForm.filingType} onChange={(e) => setFilingForm({ ...filingForm, filingType: e.target.value })}>
                        {FILING_TYPES.map((f) => (
                          <option key={f} value={f}>
                            {f}
                          </option>
                        ))}
                      </Select>
                      <Input label="Filing reference" value={filingForm.referenceRef} onChange={(e) => setFilingForm({ ...filingForm, referenceRef: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Filing response JSON"
                      rows={2}
                      value={filingForm.responseJson}
                      onChange={(e) => setFilingForm({ ...filingForm, responseJson: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'filing'} onClick={() => void createFiling()}>
                        Record filing attempt
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="reconciliations">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Period</TableHead>
                      <TableHead>Connection</TableHead>
                      <TableHead>Sent</TableHead>
                      <TableHead>Received</TableHead>
                      <TableHead>Mismatches</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {reconciliations.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No reconciliations recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {reconciliations.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.connectionId ? row.connectionId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.sentCount}</TableCell>
                        <TableCell>{row.receivedCount}</TableCell>
                        <TableCell>{row.mismatchCount}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="erpadapter:write:erp">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `rec-${row.id}`}
                                    onClick={() => void act(`/erp-adapter/reconciliations/${row.id}/status`, `rec-${row.id}`, { status: 'MATCHED' }, 'PATCH')}
                                  >
                                    Mark matched
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `rec-${row.id}`}
                                    onClick={() => void act(`/erp-adapter/reconciliations/${row.id}/status`, `rec-${row.id}`, { status: 'MISMATCH' }, 'PATCH')}
                                  >
                                    Mark mismatch
                                  </Button>
                                </>
                              ) : null}
                              {row.status === 'MATCHED' || row.status === 'MISMATCH' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `rec-${row.id}`}
                                  onClick={() => void act(`/erp-adapter/reconciliations/${row.id}/status`, `rec-${row.id}`, { status: 'RECONCILED' }, 'PATCH')}
                                >
                                  Reconcile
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

              <Can anyOf="erpadapter:write:erp">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New reconciliation</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Reconciliation period" value={reconciliationForm.period} onChange={(e) => setReconciliationForm({ ...reconciliationForm, period: e.target.value })} />
                      <Input label="Reconciliation connection ID" value={reconciliationForm.connectionId} onChange={(e) => setReconciliationForm({ ...reconciliationForm, connectionId: e.target.value })} />
                      <Input label="Sent count" value={reconciliationForm.sentCount} onChange={(e) => setReconciliationForm({ ...reconciliationForm, sentCount: e.target.value })} />
                      <Input label="Received count" value={reconciliationForm.receivedCount} onChange={(e) => setReconciliationForm({ ...reconciliationForm, receivedCount: e.target.value })} />
                      <Input label="Mismatch count" value={reconciliationForm.mismatchCount} onChange={(e) => setReconciliationForm({ ...reconciliationForm, mismatchCount: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'reconciliation' || !reconciliationForm.period.trim()} onClick={() => void createReconciliation()}>
                        Create reconciliation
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
