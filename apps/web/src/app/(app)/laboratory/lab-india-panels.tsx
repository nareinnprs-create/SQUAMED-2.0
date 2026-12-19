'use client';

import { useCallback, useEffect, useMemo, useState } from 'react';
import { useOptionalAuth } from '@squamed/auth';

function can(permissions: readonly string[] | undefined, required: string): boolean {
  if (!permissions || permissions.length === 0) return true;
  const req = required.split(':');
  return permissions.some((granted) => {
    const parts = granted.split(':');
    if (parts.length < 2 || req.length < 2) return granted === required;
    if (parts[0] !== '*' && parts[0] !== req[0]) return false;
    if (parts[1] !== '*' && parts[1] !== req[1]) return false;
    if (parts.length > 2 && req.length > 2 && parts[2] !== '*' && parts[2] !== req[2]) return false;
    return true;
  });
}
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  Select,
  Stack,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  Textarea,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { StaffPicker, type StaffOption } from '@/components/staff-picker';
import { formatIndianDateTime } from '@/lib/format-inr';
import { printHtmlDocument } from '@/lib/worklists-print';
import { statusLabel } from '@/lib/labels';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
type Notice = { tone: 'success' | 'critical' | 'warning' | 'information'; label: string };

interface LabOrderLite {
  id: string;
  orderNumber: string;
  patientId: string;
  priority: string;
  status: string;
  resultStatus?: string | null;
  orderedAt?: string | null;
  collectionMode?: string;
  collectionCenterName?: string | null;
  homeCollectionAddress?: string | null;
  homeCollectionAt?: string | null;
  outsourced?: boolean;
}

interface CollectionCenter {
  id: string;
  code: string;
  name: string;
  address: string | null;
  city: string | null;
  pincode: string | null;
  phone: string | null;
  contactPerson: string | null;
  isActive: boolean;
}

interface SpecimenLabel {
  orderId: string;
  orderNumber: string;
  barcode: string;
  patientId: string;
  patientName: string;
  patientMrn: string | null;
  testCode: string | null;
  testName: string | null;
  specimenType: string;
  priority: string;
  collectionMode: string;
  collectionCenterName: string | null;
  homeCollectionAddress: string | null;
  homeCollectionAt: string | null;
  orderedAt: string | null;
  printedAt: string | null;
}

interface ReferralRow {
  id: string;
  labOrderId: string;
  orderNumber: string | null;
  referralNo: string;
  externalLabName: string;
  externalLabCode: string | null;
  externalLabNabl: string | null;
  reason: string | null;
  status: string;
  trackingNo: string | null;
  sentAt: string | null;
  receivedAt: string | null;
  resultSummary: string | null;
  costInr: number | null;
  notes: string | null;
  createdAt: string | null;
}

interface NablRow {
  id: string;
  certificateNo: string;
  scope: string | null;
  issuedOn: string | null;
  validUntil: string | null;
  status: string;
  documentRef: string | null;
  notes: string | null;
}

interface EqasRow {
  id: string;
  testCode: string;
  programme: string;
  cycle: string;
  instrument: string | null;
  reportedAt: string | null;
  targetValue: number | null;
  observedValue: number | null;
  score: number | null;
  result: string;
  notes: string | null;
}

interface AmcRow {
  id: string;
  equipmentName: string;
  vendor: string;
  contractNo: string;
  startDate: string;
  endDate: string;
  costInr: number | null;
  serviceSchedule: string | null;
  status: string;
  nextServiceAt: string | null;
  notes: string | null;
}

interface TraceabilityRow {
  id: string;
  labOrderId: string;
  labTestRequestId: string | null;
  barcode: string | null;
  specimenType: string | null;
  instrument: string | null;
  reagentLot: string | null;
  calibratorLot: string | null;
  qcRunId: string | null;
  performedBy: string | null;
  performedAt: string | null;
  notes: string | null;
}

interface SynopticField {
  key: string;
  label: string;
  type: string;
  required?: boolean;
  options?: string[];
}

interface SynopticTemplate {
  id: string;
  hospitalId: string | null;
  code: string;
  name: string;
  subjectType: string;
  cancerSite: string | null;
  templateVersion: number;
  schemaJson: SynopticField[];
  isActive: boolean;
}

interface SynopticReport {
  id: string;
  templateCode: string;
  templateName: string;
  subjectType: string;
  pathSpecimenId: string | null;
  microCultureId: string | null;
  labOrderId: string | null;
  patientId: string | null;
  data: Record<string, unknown>;
  status: string;
  signedBy: string | null;
  signedAt: string | null;
  createdAt: string | null;
}

interface CriticalResultRow {
  id: string;
  hospitalId: string;
  labOrderId: string;
  labTestRequestId: string;
  patientId: string;
  testCode: string;
  testName: string;
  resultValue: string | null;
  criticality: string;
  status: string;
  slaMinutes: number;
  minutesOpen: number;
  escalationLevel: number;
  escalationRole: string;
  ackedBy: string | null;
  ackedAt: string | null;
  createdAt: string | null;
  treatingConsultantId: string | null;
  consultantNotifiedAt: string | null;
  patientInformedAt: string | null;
  closedAt: string | null;
  closedBy: string | null;
  documentationNote: string | null;
}

interface CriticalCommunication {
  id: string;
  criticalResultId: string;
  recipientType: string;
  recipientId: string | null;
  recipientName: string | null;
  channel: string;
  status: string;
  message: string | null;
  attemptedBy: string | null;
  attemptedAt: string | null;
  acknowledgedAt: string | null;
  notes: string | null;
}

interface AnalyzerStatus {
  enabled?: boolean;
  mode?: string;
  protocol?: string;
  endpointConfigured?: boolean;
  endpointHost?: string | null;
  timeoutMs?: number;
  sandboxFallback?: boolean;
  issues?: string[];
  supportedMessages?: string[];
  supportedTransports?: string[];
  recentChecks?: Array<{
    id: string;
    protocol: string;
    mode: string;
    status: string;
    issues: string[];
    detail: string | null;
    checkedAt: string | null;
  }>;
}

function fmt(value: string | null | undefined): string {
  if (!value) return '-';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : formatIndianDateTime(date);
}

function esc(value: unknown): string {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function errorText(e: unknown, fallback: string): string {
  return e instanceof Error ? e.message : fallback;
}

function barcodeHtml(code: string): string {
  const bars = Array.from(code)
    .map((ch, index) => {
      const width = (ch.charCodeAt(0) + index) % 3 === 0 ? 3 : 1;
      return `<span style="display:inline-block;width:${width}px;height:34px;background:#000;margin-right:1px"></span>`;
    })
    .join('');
  return `<div style="margin:4px 0"><div>${bars}</div><div style="font-family:monospace;font-size:11px;letter-spacing:1px">${esc(code)}</div></div>`;
}

function printHtml(title: string, body: string) {
  const html = `<!doctype html><html><head><meta charset="utf-8"><title>${esc(title)}</title>
  <style>body{font-family:Arial,sans-serif;color:#111;padding:16px;font-size:12px}
  h1{font-size:16px;margin:0 0 4px}h2{font-size:13px;margin:12px 0 4px}
  table{border-collapse:collapse;width:100%;margin-top:8px}th,td{border:1px solid #999;padding:4px 6px;text-align:left;vertical-align:top}
  .label{border:1px dashed #333;padding:8px;margin-bottom:8px;page-break-inside:avoid}
  .muted{color:#555;font-size:11px}.grid{display:grid;grid-template-columns:repeat(2,1fr);gap:6px}
  @media print{body{padding:0}}</style></head><body>${body}</body></html>`;
  printHtmlDocument(html);
}

export function printLabLabels(labels: SpecimenLabel[]) {
  const body = labels
    .map(
      (label) => `<div class="label">
        <div class="grid">
          <div><strong>${esc(label.patientName)}</strong></div>
          <div>MRN: ${esc(label.patientMrn ?? '-')}</div>
          <div>Order: ${esc(label.orderNumber)}</div>
          <div>Priority: ${esc(label.priority)}</div>
          <div>Test: ${esc(label.testName ?? 'All tests')} ${label.testCode ? `(${esc(label.testCode)})` : ''}</div>
          <div>Mode: ${esc(label.collectionMode)}${label.collectionCenterName ? ` · ${esc(label.collectionCenterName)}` : ''}</div>
          ${label.homeCollectionAt ? `<div>Home visit: ${esc(fmt(label.homeCollectionAt))}</div>` : ''}
          ${label.homeCollectionAddress ? `<div>Address: ${esc(label.homeCollectionAddress)}</div>` : ''}
        </div>
        ${barcodeHtml(label.barcode)}
      </div>`,
    )
    .join('');
  printHtml(`Specimen labels ${labels[0]?.orderNumber ?? ''}`, `<h1>Specimen labels</h1>${body || '<p>No labels.</p>'}`);
}

export function LabOrderPrintActions({
  apiFetch,
  order,
  onNotice,
}: {
  apiFetch: ApiFetch;
  order: LabOrderLite;
  onNotice: (notice: Notice) => void;
}) {
  const [language, setLanguage] = useState('en');
  const [busy, setBusy] = useState<string | null>(null);
  const [deliveryVia, setDeliveryVia] = useState('COUNTER');
  const [error, setError] = useState<string | null>(null);

  async function printLabels() {
    setBusy('labels');
    setError(null);
    try {
      const labels = await apiFetch<SpecimenLabel[]>(`/lab/orders/${order.id}/labels/print`, { method: 'POST' });
      printLabLabels(Array.isArray(labels) ? labels : []);
      onNotice({ tone: 'success', label: 'Specimen labels prepared for printing' });
    } catch (e) {
      setError(errorText(e, 'Failed to print labels'));
    } finally {
      setBusy(null);
    }
  }

  async function printReport() {
    setBusy('report-print');
    setError(null);
    try {
      const data = await apiFetch<{
        orderNumber: string;
        hospitalName: string;
        patientName: string;
        patientMrn: string | null;
        patientDob: string | null;
        patientGender: string | null;
        orderedAt: string | null;
        releasedAt: string | null;
        language: string;
        labels: Record<string, string>;
        tests: Array<{
          testName: string;
          resultValue: string | null;
          unit: string | null;
          referenceRange: string | null;
          isAbnormal: boolean;
        }>;
        amendments: Array<{ amendedAt: string | null; oldValue: string | null; newValue: string; reason: string }>;
      }>(`/lab/orders/${order.id}/report-print?language=${encodeURIComponent(language)}`);
      const l = data.labels ?? {};
      const rows = (data.tests ?? [])
        .map(
          (row) => `<tr><td>${esc(row.testName)}</td><td>${esc(row.resultValue ?? '-')}</td><td>${esc(row.unit ?? '')}</td><td>${esc(row.referenceRange ?? '')}</td><td>${row.isAbnormal ? esc(l.abnormal ?? 'ABNORMAL') : ''}</td></tr>`,
        )
        .join('');
      const amendments = (data.amendments ?? [])
        .map((a) => `<li>${esc(fmt(a.amendedAt))}: ${esc(a.oldValue ?? '-')} → ${esc(a.newValue)} (${esc(a.reason)})</li>`)
        .join('');
      const body = `<h1>${esc(data.hospitalName)}</h1><h2>${esc(l.report ?? 'LABORATORY REPORT')}</h2>
        <div>${esc(l.order ?? 'Order')}: ${esc(data.orderNumber)}</div>
        <div>${esc(l.patient ?? 'Patient')}: ${esc(data.patientName)} · ${esc(l.mrn ?? 'MRN')}: ${esc(data.patientMrn ?? '-')} · ${esc(l.dob ?? 'DOB')}: ${esc(data.patientDob ?? '-')} · ${esc(l.sex ?? 'Sex')}: ${esc(data.patientGender ?? '-')}</div>
        <div>${esc(l.ordered ?? 'Ordered')}: ${esc(fmt(data.orderedAt))} · ${esc(l.released ?? 'Released')}: ${esc(fmt(data.releasedAt))}</div>
        <table><thead><tr><th>${esc(l.test ?? 'Test')}</th><th>${esc(l.result ?? 'Result')}</th><th>${esc(l.unit ?? 'Unit')}</th><th>${esc(l.reference ?? 'Reference')}</th><th>${esc(l.flag ?? 'Flag')}</th></tr></thead><tbody>${rows || '<tr><td colspan="5">No results</td></tr>'}</tbody></table>
        ${amendments ? `<h2>${esc(l.amendments ?? 'Amendments')}</h2><ul>${amendments}</ul>` : ''}
        <p class="muted">${esc(l.signature ?? '')} · ${esc(data.orderNumber)} · ${esc(data.language)}</p>`;
      printHtml(`Lab report ${data.orderNumber}`, body);
      onNotice({ tone: 'success', label: 'Report print view opened' });
    } catch (e) {
      setError(errorText(e, 'Failed to load report print view'));
    } finally {
      setBusy(null);
    }
  }

  async function publishReport() {
    setBusy('publish');
    setError(null);
    try {
      await apiFetch(`/lab/orders/${order.id}/report?language=${encodeURIComponent(language)}`, { method: 'POST' });
      onNotice({ tone: 'success', label: `Report published (${language})` });
    } catch (e) {
      setError(errorText(e, 'Failed to publish report'));
    } finally {
      setBusy(null);
    }
  }

  async function deliverReport() {
    setBusy('deliver');
    setError(null);
    try {
      const reports = await apiFetch<Array<{ id: string; deliveredVia: string | null }>>(`/lab/orders/${order.id}/reports`);
      const latest = (Array.isArray(reports) ? reports : []).find((r) => !r.deliveredVia) ?? (Array.isArray(reports) ? reports[0] : null);
      if (!latest) {
        setError('Publish a report first.');
        return;
      }
      await apiFetch(`/lab/reports/${latest.id}/deliver`, {
        method: 'POST',
        body: JSON.stringify({ via: deliveryVia }),
      });
      onNotice({ tone: 'success', label: `Report delivered via ${deliveryVia}` });
    } catch (e) {
      setError(errorText(e, 'Failed to deliver report'));
    } finally {
      setBusy(null);
    }
  }

  return (
    <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
      <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)' }}>PRINT & PATIENT DELIVERY</div>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      <Stack direction="row" gap={8} wrap align="flex-end">
        <div style={{ width: 150 }}>
          <Select label="Report language" value={language} onChange={(e) => setLanguage(e.target.value)}>
            <option value="en">English</option>
            <option value="hi">हिन्दी</option>
            <option value="ta">தமிழ்</option>
          </Select>
        </div>
        <Can anyOf="laboratory:collect:lab">
          <Button size="sm" variant="outline" loading={busy === 'labels'} onClick={() => void printLabels()}>
            Print specimen labels
          </Button>
        </Can>
        <Button size="sm" variant="outline" loading={busy === 'report-print'} onClick={() => void printReport()}>
          Print report
        </Button>
        <Can anyOf="laboratory:verify:lab">
          <Button size="sm" loading={busy === 'publish'} onClick={() => void publishReport()}>
            Publish report
          </Button>
        </Can>
        <Can anyOf="laboratory:deliver:report">
          <div style={{ width: 140 }}>
            <Select label="Deliver via" value={deliveryVia} onChange={(e) => setDeliveryVia(e.target.value)}>
              {['COUNTER', 'APP', 'PORTAL', 'WHATSAPP', 'EMAIL', 'SMS'].map((via) => (
                <option key={via} value={via}>
                  {via}
                </option>
              ))}
            </Select>
          </div>
          <Button size="sm" variant="outline" loading={busy === 'deliver'} onClick={() => void deliverReport()}>
            Deliver report
          </Button>
        </Can>
      </Stack>
    </Stack>
  );
}

// ---------------------------------------------------------------------------
// Collection centres / phlebotomy / home collection
// ---------------------------------------------------------------------------
export function LabCollectionPanel({
  apiFetch,
  onNotice,
  onRefreshOrders,
}: {
  apiFetch: ApiFetch;
  onNotice: (notice: Notice) => void;
  onRefreshOrders: () => Promise<void> | void;
}) {
  const auth = useOptionalAuth();
  const canCollect = can(auth?.user?.permissions, 'laboratory:collect:lab');
  const [centers, setCenters] = useState<CollectionCenter[]>([]);
  const [worklist, setWorklist] = useState<LabOrderLite[]>([]);
  const [modeFilter, setModeFilter] = useState('ALL');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [form, setForm] = useState({
    code: '',
    name: '',
    address: '',
    city: '',
    pincode: '',
    phone: '',
    contactPerson: '',
    isActive: true,
  });

  const load = useCallback(async () => {
    try {
      const [centerRows, workRows] = await Promise.all([
        apiFetch<CollectionCenter[]>('/lab/collection-centers').catch(() => [] as CollectionCenter[]),
        canCollect ? apiFetch<LabOrderLite[]>('/lab/phlebotomy/worklist').catch(() => [] as LabOrderLite[]) : Promise.resolve([] as LabOrderLite[]),
      ]);
      setCenters(Array.isArray(centerRows) ? centerRows : []);
      setWorklist(Array.isArray(workRows) ? workRows : []);
      setError(null);
    } catch (e) {
      setError(errorText(e, 'Failed to load collection data'));
    }
  }, [apiFetch, canCollect]);

  useEffect(() => {
    void load();
  }, [load]);

  async function createCenter() {
    setError(null);
    if (!form.code.trim() || !form.name.trim()) {
      setError('Collection centre code and name are required.');
      return;
    }
    setBusy('center');
    try {
      await apiFetch('/lab/collection-centers', {
        method: 'POST',
        body: JSON.stringify({
          code: form.code.trim(),
          name: form.name.trim(),
          address: form.address.trim() || undefined,
          city: form.city.trim() || undefined,
          pincode: form.pincode.trim() || undefined,
          phone: form.phone.trim() || undefined,
          contactPerson: form.contactPerson.trim() || undefined,
          isActive: form.isActive,
        }),
      });
      setForm({ code: '', name: '', address: '', city: '', pincode: '', phone: '', contactPerson: '', isActive: true });
      onNotice({ tone: 'success', label: 'Collection centre added' });
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to add collection centre'));
    } finally {
      setBusy(null);
    }
  }

  async function collect(order: LabOrderLite) {
    setError(null);
    setBusy(`collect-${order.id}`);
    try {
      await apiFetch(`/lab/orders/${order.id}/collect`, { method: 'POST', body: JSON.stringify({}) });
      onNotice({ tone: 'success', label: `Specimen collected for ${order.orderNumber}` });
      await load();
      await onRefreshOrders();
    } catch (e) {
      setError(errorText(e, 'Failed to collect specimen'));
    } finally {
      setBusy(null);
    }
  }

  async function printLabels(order: LabOrderLite) {
    setError(null);
    setBusy(`label-${order.id}`);
    try {
      const labels = await apiFetch<SpecimenLabel[]>(`/lab/orders/${order.id}/labels/print`, { method: 'POST' });
      printLabLabels(Array.isArray(labels) ? labels : []);
      onNotice({ tone: 'success', label: `Labels printed for ${order.orderNumber}` });
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to print labels'));
    } finally {
      setBusy(null);
    }
  }

  const filteredWorklist = worklist.filter((row) => modeFilter === 'ALL' || (row.collectionMode ?? 'CENTER') === modeFilter);
  const homeCount = worklist.filter((row) => row.collectionMode === 'HOME').length;

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      <Can anyOf="laboratory:manage:collection">
        <ContentPanel>
          <h3 style={{ marginTop: 0 }}>Add collection centre</h3>
          <Stack direction="row" gap={8} wrap align="flex-end">
            <div style={{ width: 130 }}>
              <Input label="Code" value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} />
            </div>
            <div style={{ flex: 1, minWidth: 180 }}>
              <Input label="Name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
            </div>
            <div style={{ flex: 1, minWidth: 180 }}>
              <Input label="Address" value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} />
            </div>
            <div style={{ width: 130 }}>
              <Input label="City" value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} />
            </div>
            <div style={{ width: 110 }}>
              <Input label="Pincode" value={form.pincode} onChange={(e) => setForm({ ...form, pincode: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Input label="Phone" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
            </div>
            <div style={{ width: 160 }}>
              <Input label="Contact person" value={form.contactPerson} onChange={(e) => setForm({ ...form, contactPerson: e.target.value })} />
            </div>
            <Button loading={busy === 'center'} onClick={() => void createCenter()}>
              Add centre
            </Button>
          </Stack>
        </ContentPanel>
      </Can>

      <ContentPanel>
        <h3 style={{ marginTop: 0 }}>Collection centres</h3>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Code</TableHead>
              <TableHead>Name</TableHead>
              <TableHead>City</TableHead>
              <TableHead>Phone</TableHead>
              <TableHead>Contact</TableHead>
              <TableHead>Status</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {centers.length === 0 ? (
              <TableRow>
                <TableCell>No collection centres configured.</TableCell>
              </TableRow>
            ) : (
              centers.map((center) => (
                <TableRow key={center.id}>
                  <TableCell>{center.code}</TableCell>
                  <TableCell>{center.name}</TableCell>
                  <TableCell>{center.city ?? '-'}</TableCell>
                  <TableCell>{center.phone ?? '-'}</TableCell>
                  <TableCell>{center.contactPerson ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={center.isActive ? 'success' : 'neutral'}>{statusLabel(center.isActive ? 'ACTIVE' : 'INACTIVE')}</Badge>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <Stack direction="row" gap={8} align="flex-end" wrap>
          <h3 style={{ margin: 0 }}>Phlebotomy worklist</h3>
          <div style={{ width: 170 }}>
            <Select label="Collection mode" value={modeFilter} onChange={(e) => setModeFilter(e.target.value)}>
              <option value="ALL">All modes</option>
              <option value="CENTER">Collection centre</option>
              <option value="HOME">Home collection</option>
            </Select>
          </div>
          <Badge variant="information">Home collections: {homeCount}</Badge>
          <Button variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        </Stack>
        <div style={{ height: 12 }} />
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Order</TableHead>
              <TableHead>Priority</TableHead>
              <TableHead>Mode</TableHead>
              <TableHead>Centre / home visit</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {filteredWorklist.length === 0 ? (
              <TableRow>
                <TableCell>No pending specimen collections.</TableCell>
              </TableRow>
            ) : (
              filteredWorklist.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>
                    <strong>{row.orderNumber}</strong>
                  </TableCell>
                  <TableCell>{statusLabel(row.priority)}</TableCell>
                  <TableCell>{statusLabel(row.collectionMode ?? 'CENTER')}</TableCell>
                  <TableCell>
                    {row.collectionMode === 'HOME'
                      ? `${row.homeCollectionAddress ?? '-'} · ${fmt(row.homeCollectionAt)}`
                      : row.collectionCenterName ?? '-'}
                  </TableCell>
                  <TableCell>{statusLabel(row.status)}</TableCell>
                  <TableCell>
                    <Stack direction="row" gap={6} wrap>
                      <Can anyOf="laboratory:collect:lab">
                        <Button size="sm" loading={busy === `collect-${row.id}`} onClick={() => void collect(row)}>
                          Collect
                        </Button>
                        <Button size="sm" variant="outline" loading={busy === `label-${row.id}`} onClick={() => void printLabels(row)}>
                          Print labels
                        </Button>
                      </Can>
                    </Stack>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>
    </Stack>
  );
}

// ---------------------------------------------------------------------------
// Outsourced lab referrals
// ---------------------------------------------------------------------------
export function LabReferralsPanel({
  apiFetch,
  orders,
  onNotice,
  onRefreshOrders,
}: {
  apiFetch: ApiFetch;
  orders: LabOrderLite[];
  onNotice: (notice: Notice) => void;
  onRefreshOrders: () => Promise<void> | void;
}) {
  const [referrals, setReferrals] = useState<ReferralRow[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [form, setForm] = useState({
    labOrderId: '',
    externalLabName: '',
    externalLabCode: '',
    externalLabNabl: '',
    reason: '',
    trackingNo: '',
    costInr: '',
    notes: '',
  });
  const [receiveTarget, setReceiveTarget] = useState<ReferralRow | null>(null);
  const [receiveSummary, setReceiveSummary] = useState('');
  const [receiveTracking, setReceiveTracking] = useState('');
  const [orderTests, setOrderTests] = useState<Array<{ id: string; testCode: string; testName: string; resultValue: string | null }>>([]);
  const [resultDrafts, setResultDrafts] = useState<Record<string, string>>({});

  const load = useCallback(async () => {
    try {
      const rows = await apiFetch<ReferralRow[]>('/lab/referrals').catch(() => [] as ReferralRow[]);
      setReferrals(Array.isArray(rows) ? rows : []);
      setError(null);
    } catch (e) {
      setError(errorText(e, 'Failed to load referrals'));
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function createReferral() {
    setError(null);
    if (!form.labOrderId || !form.externalLabName.trim()) {
      setError('Select a lab order and enter the external lab name.');
      return;
    }
    setBusy('create');
    try {
      await apiFetch(`/lab/orders/${form.labOrderId}/referrals`, {
        method: 'POST',
        body: JSON.stringify({
          externalLabName: form.externalLabName.trim(),
          externalLabCode: form.externalLabCode.trim() || undefined,
          externalLabNabl: form.externalLabNabl.trim() || undefined,
          reason: form.reason.trim() || undefined,
          trackingNo: form.trackingNo.trim() || undefined,
          costInr: form.costInr.trim() ? Number(form.costInr) : undefined,
          notes: form.notes.trim() || undefined,
        }),
      });
      setForm({ labOrderId: '', externalLabName: '', externalLabCode: '', externalLabNabl: '', reason: '', trackingNo: '', costInr: '', notes: '' });
      onNotice({ tone: 'success', label: 'Outsourced referral created' });
      await load();
      await onRefreshOrders();
    } catch (e) {
      setError(errorText(e, 'Failed to create referral'));
    } finally {
      setBusy(null);
    }
  }

  async function sendReferral(row: ReferralRow) {
    setError(null);
    setBusy(`send-${row.id}`);
    try {
      await apiFetch(`/lab/referrals/${row.id}/send`, { method: 'POST', body: JSON.stringify({ trackingNo: row.trackingNo || undefined }) });
      onNotice({ tone: 'success', label: `Referral ${row.referralNo} marked sent` });
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to send referral'));
    } finally {
      setBusy(null);
    }
  }

  async function cancelReferral(row: ReferralRow) {
    setError(null);
    setBusy(`cancel-${row.id}`);
    try {
      await apiFetch(`/lab/referrals/${row.id}/cancel`, { method: 'POST', body: JSON.stringify({ reason: 'Cancelled by lab' }) });
      onNotice({ tone: 'success', label: `Referral ${row.referralNo} cancelled` });
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to cancel referral'));
    } finally {
      setBusy(null);
    }
  }

  async function openReceive(row: ReferralRow) {
    setReceiveTarget(row);
    setReceiveSummary(row.resultSummary ?? '');
    setReceiveTracking(row.trackingNo ?? '');
    setOrderTests([]);
    setResultDrafts({});
    try {
      const detail = await apiFetch<{ tests: Array<{ id: string; testCode: string; testName: string; resultValue: string | null }> }>(
        `/lab/orders/${row.labOrderId}`,
      );
      const tests = Array.isArray(detail?.tests) ? detail.tests : [];
      setOrderTests(tests);
      setResultDrafts(Object.fromEntries(tests.map((test) => [test.id, test.resultValue ?? ''])));
    } catch {
      setOrderTests([]);
    }
  }

  async function receiveReferral() {
    if (!receiveTarget) return;
    setError(null);
    if (!receiveSummary.trim() && orderTests.every((test) => !(resultDrafts[test.id] ?? '').trim())) {
      setError('Enter a result summary or import at least one result.');
      return;
    }
    setBusy(`receive-${receiveTarget.id}`);
    try {
      const results = orderTests
        .filter((test) => (resultDrafts[test.id] ?? '').trim())
        .map((test) => ({ testRequestId: test.id, resultValue: resultDrafts[test.id].trim() }));
      await apiFetch(`/lab/referrals/${receiveTarget.id}/receive`, {
        method: 'POST',
        body: JSON.stringify({
          resultSummary: receiveSummary.trim() || undefined,
          trackingNo: receiveTracking.trim() || undefined,
          results,
        }),
      });
      setReceiveTarget(null);
      onNotice({ tone: 'success', label: 'Referral results received' });
      await load();
      await onRefreshOrders();
    } catch (e) {
      setError(errorText(e, 'Failed to receive referral'));
    } finally {
      setBusy(null);
    }
  }

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      <Can anyOf="laboratory:manage:referral">
        <ContentPanel>
          <h3 style={{ marginTop: 0 }}>Refer order to external lab</h3>
          <Stack direction="row" gap={8} wrap align="flex-end">
            <div style={{ width: 230 }}>
              <Select label="Lab order" value={form.labOrderId} onChange={(e) => setForm({ ...form, labOrderId: e.target.value })}>
                <option value="">Select lab order</option>
                {orders.map((order) => (
                  <option key={order.id} value={order.id}>
                    {order.orderNumber} · {statusLabel(order.status)}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 200 }}>
              <Input label="External lab" value={form.externalLabName} onChange={(e) => setForm({ ...form, externalLabName: e.target.value })} />
            </div>
            <div style={{ width: 130 }}>
              <Input label="Lab code" value={form.externalLabCode} onChange={(e) => setForm({ ...form, externalLabCode: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="NABL no." value={form.externalLabNabl} onChange={(e) => setForm({ ...form, externalLabNabl: e.target.value })} />
            </div>
            <div style={{ flex: 1, minWidth: 160 }}>
              <Input label="Reason" value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} />
            </div>
            <div style={{ width: 130 }}>
              <Input label="Tracking no." value={form.trackingNo} onChange={(e) => setForm({ ...form, trackingNo: e.target.value })} />
            </div>
            <div style={{ width: 110 }}>
              <Input label="Cost (₹)" type="number" value={form.costInr} onChange={(e) => setForm({ ...form, costInr: e.target.value })} />
            </div>
            <Button loading={busy === 'create'} onClick={() => void createReferral()}>
              Create referral
            </Button>
          </Stack>
        </ContentPanel>
      </Can>

      <ContentPanel>
        <Stack direction="row" gap={8} align="flex-end" wrap>
          <h3 style={{ margin: 0 }}>Outsourced referrals</h3>
          <Button variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        </Stack>
        <div style={{ height: 12 }} />
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Referral</TableHead>
              <TableHead>Order</TableHead>
              <TableHead>External lab</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Tracking</TableHead>
              <TableHead>Cost</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {referrals.length === 0 ? (
              <TableRow>
                <TableCell>No outsourced referrals.</TableCell>
              </TableRow>
            ) : (
              referrals.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>
                    <strong>{row.referralNo}</strong>
                  </TableCell>
                  <TableCell>{row.orderNumber ?? row.labOrderId.slice(0, 8)}</TableCell>
                  <TableCell>
                    {row.externalLabName}
                    {row.externalLabNabl ? <span style={{ color: 'var(--sq-fg-muted)', fontSize: 12 }}> · NABL {row.externalLabNabl}</span> : null}
                  </TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'RECEIVED' ? 'success' : row.status === 'CANCELLED' ? 'neutral' : 'information'}>
                      {statusLabel(row.status)}
                    </Badge>
                  </TableCell>
                  <TableCell>{row.trackingNo ?? '-'}</TableCell>
                  <TableCell>{row.costInr != null ? `₹${row.costInr}` : '-'}</TableCell>
                  <TableCell>
                    <Can anyOf="laboratory:manage:referral">
                      <Stack direction="row" gap={6} wrap>
                        {row.status === 'CREATED' ? (
                          <Button size="sm" variant="outline" loading={busy === `send-${row.id}`} onClick={() => void sendReferral(row)}>
                            Send
                          </Button>
                        ) : null}
                        {row.status === 'SENT' ? (
                          <Button size="sm" onClick={() => void openReceive(row)}>
                            Receive results
                          </Button>
                        ) : null}
                        {['CREATED', 'SENT'].includes(row.status) ? (
                          <Button size="sm" variant="ghost" loading={busy === `cancel-${row.id}`} onClick={() => void cancelReferral(row)}>
                            Cancel
                          </Button>
                        ) : null}
                      </Stack>
                    </Can>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>

      {receiveTarget ? (
        <ContentPanel>
          <h3 style={{ marginTop: 0 }}>Receive results · {receiveTarget.referralNo}</h3>
          <Stack gap={10}>
            <Input label="Result summary" value={receiveSummary} onChange={(e) => setReceiveSummary(e.target.value)} />
            <Input label="Tracking no." value={receiveTracking} onChange={(e) => setReceiveTracking(e.target.value)} />
            {orderTests.length > 0 ? (
              <Stack gap={8}>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)' }}>IMPORT RESULTS (OPTIONAL)</div>
                {orderTests.map((test) => (
                  <Input
                    key={test.id}
                    label={`${test.testName} (${test.testCode})`}
                    value={resultDrafts[test.id] ?? ''}
                    onChange={(e) => setResultDrafts({ ...resultDrafts, [test.id]: e.target.value })}
                  />
                ))}
              </Stack>
            ) : null}
            <Stack direction="row" gap={8}>
              <Button loading={busy === `receive-${receiveTarget.id}`} onClick={() => void receiveReferral()}>
                Mark received
              </Button>
              <Button variant="outline" onClick={() => setReceiveTarget(null)}>
                Cancel
              </Button>
            </Stack>
          </Stack>
        </ContentPanel>
      ) : null}
    </Stack>
  );
}

// ---------------------------------------------------------------------------
// NABL / EQAS / AMC / traceability
// ---------------------------------------------------------------------------
export function LabCompliancePanel({
  apiFetch,
  orders,
  onNotice,
}: {
  apiFetch: ApiFetch;
  orders: LabOrderLite[];
  onNotice: (notice: Notice) => void;
}) {
  const [section, setSection] = useState('NABL');
  const [nabl, setNabl] = useState<NablRow[]>([]);
  const [eqas, setEqas] = useState<EqasRow[]>([]);
  const [amc, setAmc] = useState<AmcRow[]>([]);
  const [trace, setTrace] = useState<TraceabilityRow[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [nablForm, setNablForm] = useState({ certificateNo: '', scope: '', issuedOn: '', validUntil: '', status: 'ACTIVE', documentRef: '', notes: '' });
  const [eqasForm, setEqasForm] = useState({ testCode: '', programme: '', cycle: '', instrument: '', targetValue: '', observedValue: '', score: '', result: 'PENDING', notes: '' });
  const [amcForm, setAmcForm] = useState({ equipmentName: '', vendor: '', contractNo: '', startDate: '', endDate: '', costInr: '', serviceSchedule: '', status: 'ACTIVE', nextServiceAt: '', notes: '' });
  const [traceForm, setTraceForm] = useState({ labOrderId: '', labTestRequestId: '', barcode: '', specimenType: '', instrument: '', reagentLot: '', calibratorLot: '', qcRunId: '', notes: '' });
  const [orderTests, setOrderTests] = useState<Array<{ id: string; testCode: string; testName: string }>>([]);

  const load = useCallback(async () => {
    try {
      const [n, e, a, tr] = await Promise.all([
        apiFetch<NablRow[]>('/lab/compliance/nabl').catch(() => [] as NablRow[]),
        apiFetch<EqasRow[]>('/lab/compliance/eqas').catch(() => [] as EqasRow[]),
        apiFetch<AmcRow[]>('/lab/compliance/amc').catch(() => [] as AmcRow[]),
        apiFetch<TraceabilityRow[]>('/lab/compliance/traceability').catch(() => [] as TraceabilityRow[]),
      ]);
      setNabl(Array.isArray(n) ? n : []);
      setEqas(Array.isArray(e) ? e : []);
      setAmc(Array.isArray(a) ? a : []);
      setTrace(Array.isArray(tr) ? tr : []);
      setError(null);
    } catch (err) {
      setError(errorText(err, 'Failed to load compliance records'));
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function loadOrderTests(orderId: string) {
    setTraceForm((f) => ({ ...f, labOrderId: orderId, labTestRequestId: '' }));
    if (!orderId) {
      setOrderTests([]);
      return;
    }
    try {
      const detail = await apiFetch<{ tests: Array<{ id: string; testCode: string; testName: string }> }>(`/lab/orders/${orderId}`);
      setOrderTests(Array.isArray(detail?.tests) ? detail.tests : []);
    } catch {
      setOrderTests([]);
    }
  }

  async function saveNabl() {
    setError(null);
    if (!nablForm.certificateNo.trim()) {
      setError('NABL certificate number is required.');
      return;
    }
    setBusy('nabl');
    try {
      await apiFetch('/lab/compliance/nabl', {
        method: 'POST',
        body: JSON.stringify({
          certificateNo: nablForm.certificateNo.trim(),
          scope: nablForm.scope.trim() || undefined,
          issuedOn: nablForm.issuedOn || undefined,
          validUntil: nablForm.validUntil || undefined,
          status: nablForm.status,
          documentRef: nablForm.documentRef.trim() || undefined,
          notes: nablForm.notes.trim() || undefined,
        }),
      });
      setNablForm({ certificateNo: '', scope: '', issuedOn: '', validUntil: '', status: 'ACTIVE', documentRef: '', notes: '' });
      onNotice({ tone: 'success', label: 'NABL record saved' });
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to save NABL record'));
    } finally {
      setBusy(null);
    }
  }

  async function saveEqas() {
    setError(null);
    if (!eqasForm.testCode.trim() || !eqasForm.programme.trim() || !eqasForm.cycle.trim()) {
      setError('EQAS test code, programme and cycle are required.');
      return;
    }
    setBusy('eqas');
    try {
      await apiFetch('/lab/compliance/eqas', {
        method: 'POST',
        body: JSON.stringify({
          testCode: eqasForm.testCode.trim(),
          programme: eqasForm.programme.trim(),
          cycle: eqasForm.cycle.trim(),
          instrument: eqasForm.instrument.trim() || undefined,
          targetValue: eqasForm.targetValue.trim() ? Number(eqasForm.targetValue) : undefined,
          observedValue: eqasForm.observedValue.trim() ? Number(eqasForm.observedValue) : undefined,
          score: eqasForm.score.trim() ? Number(eqasForm.score) : undefined,
          result: eqasForm.result,
          notes: eqasForm.notes.trim() || undefined,
        }),
      });
      setEqasForm({ testCode: '', programme: '', cycle: '', instrument: '', targetValue: '', observedValue: '', score: '', result: 'PENDING', notes: '' });
      onNotice({ tone: 'success', label: 'EQAS record saved' });
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to save EQAS record'));
    } finally {
      setBusy(null);
    }
  }

  async function saveAmc() {
    setError(null);
    if (!amcForm.equipmentName.trim() || !amcForm.vendor.trim() || !amcForm.contractNo.trim() || !amcForm.startDate || !amcForm.endDate) {
      setError('AMC equipment, vendor, contract no. and dates are required.');
      return;
    }
    setBusy('amc');
    try {
      await apiFetch('/lab/compliance/amc', {
        method: 'POST',
        body: JSON.stringify({
          equipmentName: amcForm.equipmentName.trim(),
          vendor: amcForm.vendor.trim(),
          contractNo: amcForm.contractNo.trim(),
          startDate: amcForm.startDate,
          endDate: amcForm.endDate,
          costInr: amcForm.costInr.trim() ? Number(amcForm.costInr) : undefined,
          serviceSchedule: amcForm.serviceSchedule.trim() || undefined,
          status: amcForm.status,
          nextServiceAt: amcForm.nextServiceAt ? new Date(amcForm.nextServiceAt).toISOString() : undefined,
          notes: amcForm.notes.trim() || undefined,
        }),
      });
      setAmcForm({ equipmentName: '', vendor: '', contractNo: '', startDate: '', endDate: '', costInr: '', serviceSchedule: '', status: 'ACTIVE', nextServiceAt: '', notes: '' });
      onNotice({ tone: 'success', label: 'AMC record saved' });
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to save AMC record'));
    } finally {
      setBusy(null);
    }
  }

  async function saveTrace() {
    setError(null);
    if (!traceForm.labOrderId) {
      setError('Select a lab order for the traceability record.');
      return;
    }
    setBusy('trace');
    try {
      await apiFetch('/lab/compliance/traceability', {
        method: 'POST',
        body: JSON.stringify({
          labOrderId: traceForm.labOrderId,
          labTestRequestId: traceForm.labTestRequestId || undefined,
          barcode: traceForm.barcode.trim() || undefined,
          specimenType: traceForm.specimenType.trim() || undefined,
          instrument: traceForm.instrument.trim() || undefined,
          reagentLot: traceForm.reagentLot.trim() || undefined,
          calibratorLot: traceForm.calibratorLot.trim() || undefined,
          qcRunId: traceForm.qcRunId.trim() || undefined,
          notes: traceForm.notes.trim() || undefined,
        }),
      });
      setTraceForm({ labOrderId: '', labTestRequestId: '', barcode: '', specimenType: '', instrument: '', reagentLot: '', calibratorLot: '', qcRunId: '', notes: '' });
      setOrderTests([]);
      onNotice({ tone: 'success', label: 'Traceability record saved' });
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to save traceability record'));
    } finally {
      setBusy(null);
    }
  }

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
        {['NABL', 'EQAS', 'AMC', 'Traceability'].map((name) => (
          <button
            key={name}
            type="button"
            onClick={() => setSection(name)}
            style={{
              padding: '6px 12px',
              border: '1px solid var(--sq-border)',
              borderRadius: 8,
              background: section === name ? 'var(--sq-primary-soft)' : 'var(--sq-surface)',
              color: 'var(--sq-fg)',
              fontSize: 13,
              fontFamily: 'inherit',
              cursor: 'pointer',
            }}
          >
            {name}
          </button>
        ))}
        <Button size="sm" variant="outline" onClick={() => void load()}>
          {t('Refresh')}
        </Button>
      </div>

      {section === 'NABL' ? (
        <Stack gap={12}>
          <Can anyOf="laboratory:manage:compliance">
            <ContentPanel>
              <h3 style={{ marginTop: 0 }}>Add NABL accreditation</h3>
              <Stack direction="row" gap={8} wrap align="flex-end">
                <div style={{ width: 170 }}>
                  <Input label="Certificate no." value={nablForm.certificateNo} onChange={(e) => setNablForm({ ...nablForm, certificateNo: e.target.value })} />
                </div>
                <div style={{ flex: 1, minWidth: 180 }}>
                  <Input label="Scope" value={nablForm.scope} onChange={(e) => setNablForm({ ...nablForm, scope: e.target.value })} />
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Issued on" type="date" value={nablForm.issuedOn} onChange={(e) => setNablForm({ ...nablForm, issuedOn: e.target.value })} />
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Valid until" type="date" value={nablForm.validUntil} onChange={(e) => setNablForm({ ...nablForm, validUntil: e.target.value })} />
                </div>
                <div style={{ width: 130 }}>
                  <Select label="Status" value={nablForm.status} onChange={(e) => setNablForm({ ...nablForm, status: e.target.value })}>
                    {['ACTIVE', 'PENDING', 'EXPIRED', 'SUSPENDED'].map((s) => (
                      <option key={s} value={s}>
                        {s}
                      </option>
                    ))}
                  </Select>
                </div>
                <Button loading={busy === 'nabl'} onClick={() => void saveNabl()}>
                  Save NABL
                </Button>
              </Stack>
            </ContentPanel>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Certificate</TableHead>
                  <TableHead>Scope</TableHead>
                  <TableHead>Issued</TableHead>
                  <TableHead>Valid until</TableHead>
                  <TableHead>Status</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {nabl.length === 0 ? (
                  <TableRow>
                    <TableCell>No NABL records.</TableCell>
                  </TableRow>
                ) : (
                  nabl.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>
                        <strong>{row.certificateNo}</strong>
                      </TableCell>
                      <TableCell>{row.scope ?? '-'}</TableCell>
                      <TableCell>{row.issuedOn ?? '-'}</TableCell>
                      <TableCell>{row.validUntil ?? '-'}</TableCell>
                      <TableCell>{statusLabel(row.status)}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {section === 'EQAS' ? (
        <Stack gap={12}>
          <Can anyOf="laboratory:manage:compliance">
            <ContentPanel>
              <h3 style={{ marginTop: 0 }}>Add EQAS cycle record</h3>
              <Stack direction="row" gap={8} wrap align="flex-end">
                <div style={{ width: 110 }}>
                  <Input label="Test code" value={eqasForm.testCode} onChange={(e) => setEqasForm({ ...eqasForm, testCode: e.target.value })} />
                </div>
                <div style={{ width: 170 }}>
                  <Input label="Programme" value={eqasForm.programme} onChange={(e) => setEqasForm({ ...eqasForm, programme: e.target.value })} />
                </div>
                <div style={{ width: 120 }}>
                  <Input label="Cycle" value={eqasForm.cycle} onChange={(e) => setEqasForm({ ...eqasForm, cycle: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Input label="Instrument" value={eqasForm.instrument} onChange={(e) => setEqasForm({ ...eqasForm, instrument: e.target.value })} />
                </div>
                <div style={{ width: 100 }}>
                  <Input label="Target" type="number" value={eqasForm.targetValue} onChange={(e) => setEqasForm({ ...eqasForm, targetValue: e.target.value })} />
                </div>
                <div style={{ width: 100 }}>
                  <Input label="Observed" type="number" value={eqasForm.observedValue} onChange={(e) => setEqasForm({ ...eqasForm, observedValue: e.target.value })} />
                </div>
                <div style={{ width: 90 }}>
                  <Input label="Score" type="number" value={eqasForm.score} onChange={(e) => setEqasForm({ ...eqasForm, score: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Select label="Result" value={eqasForm.result} onChange={(e) => setEqasForm({ ...eqasForm, result: e.target.value })}>
                    {['PENDING', 'ACCEPTABLE', 'UNACCEPTABLE'].map((s) => (
                      <option key={s} value={s}>
                        {s}
                      </option>
                    ))}
                  </Select>
                </div>
                <Button loading={busy === 'eqas'} onClick={() => void saveEqas()}>
                  Save EQAS
                </Button>
              </Stack>
            </ContentPanel>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Test</TableHead>
                  <TableHead>Programme</TableHead>
                  <TableHead>Cycle</TableHead>
                  <TableHead>Observed / Target</TableHead>
                  <TableHead>Score</TableHead>
                  <TableHead>Result</TableHead>
                  <TableHead>Reported</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {eqas.length === 0 ? (
                  <TableRow>
                    <TableCell>No EQAS records.</TableCell>
                  </TableRow>
                ) : (
                  eqas.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.testCode}</TableCell>
                      <TableCell>{row.programme}</TableCell>
                      <TableCell>{row.cycle}</TableCell>
                      <TableCell>
                        {row.observedValue ?? '-'} / {row.targetValue ?? '-'}
                      </TableCell>
                      <TableCell>{row.score ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={row.result === 'ACCEPTABLE' ? 'success' : row.result === 'UNACCEPTABLE' ? 'critical' : 'warning'}>
                          {statusLabel(row.result)}
                        </Badge>
                      </TableCell>
                      <TableCell>{fmt(row.reportedAt)}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {section === 'AMC' ? (
        <Stack gap={12}>
          <Can anyOf="laboratory:manage:compliance">
            <ContentPanel>
              <h3 style={{ marginTop: 0 }}>Add AMC contract</h3>
              <Stack direction="row" gap={8} wrap align="flex-end">
                <div style={{ width: 170 }}>
                  <Input label="Equipment" value={amcForm.equipmentName} onChange={(e) => setAmcForm({ ...amcForm, equipmentName: e.target.value })} />
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Vendor" value={amcForm.vendor} onChange={(e) => setAmcForm({ ...amcForm, vendor: e.target.value })} />
                </div>
                <div style={{ width: 130 }}>
                  <Input label="Contract no." value={amcForm.contractNo} onChange={(e) => setAmcForm({ ...amcForm, contractNo: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Input label="Start date" type="date" value={amcForm.startDate} onChange={(e) => setAmcForm({ ...amcForm, startDate: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Input label="End date" type="date" value={amcForm.endDate} onChange={(e) => setAmcForm({ ...amcForm, endDate: e.target.value })} />
                </div>
                <div style={{ width: 100 }}>
                  <Input label="Cost (₹)" type="number" value={amcForm.costInr} onChange={(e) => setAmcForm({ ...amcForm, costInr: e.target.value })} />
                </div>
                <div style={{ width: 150 }}>
                  <Input label="Schedule" value={amcForm.serviceSchedule} onChange={(e) => setAmcForm({ ...amcForm, serviceSchedule: e.target.value })} />
                </div>
                <Button loading={busy === 'amc'} onClick={() => void saveAmc()}>
                  Save AMC
                </Button>
              </Stack>
            </ContentPanel>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Equipment</TableHead>
                  <TableHead>Vendor</TableHead>
                  <TableHead>Contract</TableHead>
                  <TableHead>Period</TableHead>
                  <TableHead>Cost</TableHead>
                  <TableHead>Status</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {amc.length === 0 ? (
                  <TableRow>
                    <TableCell>No AMC records.</TableCell>
                  </TableRow>
                ) : (
                  amc.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.equipmentName}</TableCell>
                      <TableCell>{row.vendor}</TableCell>
                      <TableCell>{row.contractNo}</TableCell>
                      <TableCell>
                        {row.startDate} → {row.endDate}
                      </TableCell>
                      <TableCell>{row.costInr != null ? `₹${row.costInr}` : '-'}</TableCell>
                      <TableCell>{statusLabel(row.status)}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {section === 'Traceability' ? (
        <Stack gap={12}>
          <Can anyOf="laboratory:manage:compliance">
            <ContentPanel>
              <h3 style={{ marginTop: 0 }}>Add traceability record</h3>
              <Stack direction="row" gap={8} wrap align="flex-end">
                <div style={{ width: 220 }}>
                  <Select label="Lab order" value={traceForm.labOrderId} onChange={(e) => void loadOrderTests(e.target.value)}>
                    <option value="">Select lab order</option>
                    {orders.map((order) => (
                      <option key={order.id} value={order.id}>
                        {order.orderNumber}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 200 }}>
                  <Select
                    label="Test request (optional)"
                    value={traceForm.labTestRequestId}
                    onChange={(e) => setTraceForm({ ...traceForm, labTestRequestId: e.target.value })}
                  >
                    <option value="">All tests</option>
                    {orderTests.map((test) => (
                      <option key={test.id} value={test.id}>
                        {test.testName} ({test.testCode})
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 130 }}>
                  <Input label="Barcode" value={traceForm.barcode} onChange={(e) => setTraceForm({ ...traceForm, barcode: e.target.value })} />
                </div>
                <div style={{ width: 120 }}>
                  <Input label="Specimen type" value={traceForm.specimenType} onChange={(e) => setTraceForm({ ...traceForm, specimenType: e.target.value })} />
                </div>
                <div style={{ width: 140 }}>
                  <Input label="Instrument" value={traceForm.instrument} onChange={(e) => setTraceForm({ ...traceForm, instrument: e.target.value })} />
                </div>
                <div style={{ width: 110 }}>
                  <Input label="Reagent lot" value={traceForm.reagentLot} onChange={(e) => setTraceForm({ ...traceForm, reagentLot: e.target.value })} />
                </div>
                <div style={{ width: 110 }}>
                  <Input label="Calibrator lot" value={traceForm.calibratorLot} onChange={(e) => setTraceForm({ ...traceForm, calibratorLot: e.target.value })} />
                </div>
                <Button loading={busy === 'trace'} onClick={() => void saveTrace()}>
                  Save record
                </Button>
              </Stack>
            </ContentPanel>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Order</TableHead>
                  <TableHead>Barcode</TableHead>
                  <TableHead>Instrument</TableHead>
                  <TableHead>Reagent lot</TableHead>
                  <TableHead>Calibrator lot</TableHead>
                  <TableHead>Performed</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {trace.length === 0 ? (
                  <TableRow>
                    <TableCell>No traceability records.</TableCell>
                  </TableRow>
                ) : (
                  trace.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{orders.find((o) => o.id === row.labOrderId)?.orderNumber ?? row.labOrderId.slice(0, 8)}</TableCell>
                      <TableCell>{row.barcode ?? '-'}</TableCell>
                      <TableCell>{row.instrument ?? '-'}</TableCell>
                      <TableCell>{row.reagentLot ?? '-'}</TableCell>
                      <TableCell>{row.calibratorLot ?? '-'}</TableCell>
                      <TableCell>{fmt(row.performedAt)}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}
    </Stack>
  );
}

// ---------------------------------------------------------------------------
// Synoptic reporting
// ---------------------------------------------------------------------------
export function LabSynopticPanel({
  apiFetch,
  onNotice,
}: {
  apiFetch: ApiFetch;
  onNotice: (notice: Notice) => void;
}) {
  const [templates, setTemplates] = useState<SynopticTemplate[]>([]);
  const [reports, setReports] = useState<SynopticReport[]>([]);
  const [specimens, setSpecimens] = useState<Array<{ id: string; accessionNo: string; patientId: string; specimenType: string; site: string | null }>>([]);
  const [cultures, setCultures] = useState<Array<{ id: string; labOrderId: string; specimenType: string; organismName: string | null }>>([]);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [subjectType, setSubjectType] = useState('HISTO');
  const [templateCode, setTemplateCode] = useState('');
  const [targetId, setTargetId] = useState('');
  const [values, setValues] = useState<Record<string, string>>({});
  const [editing, setEditing] = useState<SynopticReport | null>(null);
  const [templateOpen, setTemplateOpen] = useState(false);
  const [templateForm, setTemplateForm] = useState({ code: '', name: '', subjectType: 'HISTO', cancerSite: '', schemaJson: '' });

  const load = useCallback(async () => {
    try {
      const [tpl, rep, spec, cult] = await Promise.all([
        apiFetch<SynopticTemplate[]>('/lab/synoptic/templates').catch(() => [] as SynopticTemplate[]),
        apiFetch<SynopticReport[]>('/lab/synoptic/reports').catch(() => [] as SynopticReport[]),
        apiFetch<Array<{ id: string; accessionNo: string; patientId: string; specimenType: string; site: string | null }>>('/lab/pathology/specimens').catch(() => []),
        apiFetch<Array<{ id: string; labOrderId: string; specimenType: string; organismName: string | null }>>('/lab/micro/cultures').catch(() => []),
      ]);
      setTemplates(Array.isArray(tpl) ? tpl : []);
      setReports(Array.isArray(rep) ? rep : []);
      setSpecimens(Array.isArray(spec) ? spec : []);
      setCultures(Array.isArray(cult) ? cult : []);
      setError(null);
    } catch (e) {
      setError(errorText(e, 'Failed to load synoptic data'));
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  const availableTemplates = useMemo(
    () => templates.filter((tpl) => tpl.subjectType === subjectType),
    [templates, subjectType],
  );
  const selectedTemplate = availableTemplates.find((tpl) => tpl.code === templateCode) ?? null;

  async function createTemplate() {
    setError(null);
    if (!templateForm.code.trim() || !templateForm.name.trim()) {
      setError('Template code and name are required.');
      return;
    }
    let schema: unknown;
    try {
      schema = JSON.parse(templateForm.schemaJson);
    } catch {
      setError('Schema JSON is not valid JSON.');
      return;
    }
    if (!Array.isArray(schema) || schema.length === 0) {
      setError('Schema JSON must be a non-empty array of fields.');
      return;
    }
    setBusy('template');
    try {
      await apiFetch('/lab/synoptic/templates', {
        method: 'POST',
        body: JSON.stringify({
          code: templateForm.code.trim(),
          name: templateForm.name.trim(),
          subjectType: templateForm.subjectType,
          cancerSite: templateForm.cancerSite.trim() || undefined,
          schemaJson: schema,
        }),
      });
      setTemplateForm({ code: '', name: '', subjectType: 'HISTO', cancerSite: '', schemaJson: '' });
      setTemplateOpen(false);
      onNotice({ tone: 'success', label: 'Synoptic template saved' });
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to save synoptic template'));
    } finally {
      setBusy(null);
    }
  }

  async function saveReport(finalize: boolean) {
    setError(null);
    if (!selectedTemplate) {
      setError('Select a synoptic template.');
      return;
    }
    if (!targetId) {
      setError(subjectType === 'HISTO' ? 'Select a pathology specimen.' : 'Select a microbiology culture.');
      return;
    }
    const payload = {
      templateCode: selectedTemplate.code,
      subjectType,
      pathSpecimenId: subjectType === 'HISTO' ? targetId : undefined,
      microCultureId: subjectType === 'MICRO' ? targetId : undefined,
      data: values,
    };
    setBusy(finalize ? 'finalize' : 'save');
    try {
      const saved = editing
        ? await apiFetch<SynopticReport>(`/lab/synoptic/reports/${editing.id}`, { method: 'PUT', body: JSON.stringify(payload) })
        : await apiFetch<SynopticReport>('/lab/synoptic/reports', { method: 'POST', body: JSON.stringify(payload) });
      if (finalize && saved?.id) {
        await apiFetch(`/lab/synoptic/reports/${saved.id}/finalize`, { method: 'POST' });
      }
      setEditing(null);
      setTemplateCode('');
      setTargetId('');
      setValues({});
      onNotice({ tone: 'success', label: finalize ? 'Synoptic report finalized' : 'Synoptic draft saved' });
      await load();
    } catch (e) {
      setError(errorText(e, finalize ? 'Failed to finalize synoptic report' : 'Failed to save synoptic draft'));
    } finally {
      setBusy(null);
    }
  }

  function openReport(report: SynopticReport) {
    setEditing(report);
    setSubjectType(report.subjectType);
    setTemplateCode(report.templateCode);
    setTargetId(report.pathSpecimenId ?? report.microCultureId ?? '');
    setValues(
      Object.fromEntries(
        Object.entries(report.data ?? {}).map(([key, value]) => [key, value == null ? '' : String(value)]),
      ),
    );
  }

  const readOnly = editing?.status === 'FINAL';

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      <Can anyOf="laboratory:manage:synoptic">
        <ContentPanel>
          <Stack direction="row" gap={8} align="center" wrap>
            <h3 style={{ margin: 0 }}>Synoptic report</h3>
            <Button size="sm" variant="outline" onClick={() => setTemplateOpen((v) => !v)}>
              {templateOpen ? 'Hide template form' : 'New template'}
            </Button>
          </Stack>
          {templateOpen ? (
            <Stack gap={8} style={{ marginTop: 10 }}>
              <Stack direction="row" gap={8} wrap align="flex-end">
                <div style={{ width: 160 }}>
                  <Input label="Code" value={templateForm.code} onChange={(e) => setTemplateForm({ ...templateForm, code: e.target.value })} />
                </div>
                <div style={{ flex: 1, minWidth: 180 }}>
                  <Input label="Name" value={templateForm.name} onChange={(e) => setTemplateForm({ ...templateForm, name: e.target.value })} />
                </div>
                <div style={{ width: 130 }}>
                  <Select label="Subject" value={templateForm.subjectType} onChange={(e) => setTemplateForm({ ...templateForm, subjectType: e.target.value })}>
                    <option value="HISTO">Histopathology</option>
                    <option value="MICRO">Microbiology</option>
                  </Select>
                </div>
                <div style={{ width: 140 }}>
                  <Input label="Cancer site" value={templateForm.cancerSite} onChange={(e) => setTemplateForm({ ...templateForm, cancerSite: e.target.value })} />
                </div>
              </Stack>
              <Textarea
                label="Schema JSON (fields: key,label,type,required,options)"
                rows={5}
                value={templateForm.schemaJson}
                onChange={(e) => setTemplateForm({ ...templateForm, schemaJson: e.target.value })}
              />
              <div>
                <Button size="sm" loading={busy === 'template'} onClick={() => void createTemplate()}>
                  Save template
                </Button>
              </div>
            </Stack>
          ) : null}

          <div style={{ height: 10 }} />
          <Stack direction="row" gap={8} wrap align="flex-end">
            <div style={{ width: 150 }}>
              <Select
                label="Subject type"
                value={subjectType}
                onChange={(e) => {
                  setSubjectType(e.target.value);
                  setTemplateCode('');
                  setTargetId('');
                  setValues({});
                  setEditing(null);
                }}
              >
                <option value="HISTO">Histopathology</option>
                <option value="MICRO">Microbiology</option>
              </Select>
            </div>
            <div style={{ width: 250 }}>
              <Select
                label="Synoptic template"
                value={templateCode}
                onChange={(e) => {
                  setTemplateCode(e.target.value);
                  setValues({});
                }}
              >
                <option value="">Select template</option>
                {availableTemplates.map((tpl) => (
                  <option key={tpl.id} value={tpl.code}>
                    {tpl.name} (v{tpl.templateVersion})
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 260 }}>
              {subjectType === 'HISTO' ? (
                <Select label="Pathology specimen" value={targetId} onChange={(e) => setTargetId(e.target.value)}>
                  <option value="">Select specimen</option>
                  {specimens.map((specimen) => (
                    <option key={specimen.id} value={specimen.id}>
                      {specimen.accessionNo} · {specimen.specimenType} {specimen.site ? `· ${specimen.site}` : ''}
                    </option>
                  ))}
                </Select>
              ) : (
                <Select label="Microbiology culture" value={targetId} onChange={(e) => setTargetId(e.target.value)}>
                  <option value="">Select culture</option>
                  {cultures.map((culture) => (
                    <option key={culture.id} value={culture.id}>
                      {culture.specimenType} {culture.organismName ? `· ${culture.organismName}` : ''}
                    </option>
                  ))}
                </Select>
              )}
            </div>
            {editing ? (
              <Button size="sm" variant="ghost" onClick={() => { setEditing(null); setTemplateCode(''); setTargetId(''); setValues({}); }}>
                Clear selection
              </Button>
            ) : null}
          </Stack>

          {selectedTemplate ? (
            <Stack gap={8} style={{ marginTop: 12 }}>
              {(selectedTemplate.schemaJson ?? []).map((field) => {
                const value = values[field.key] ?? '';
                const onChange = (next: string) => setValues({ ...values, [field.key]: next });
                if (field.type === 'select') {
                  return (
                    <Select key={field.key} label={`${field.label}${field.required ? ' *' : ''}`} value={value} disabled={readOnly} onChange={(e) => onChange(e.target.value)}>
                      <option value="">Select</option>
                      {(field.options ?? []).map((option) => (
                        <option key={option} value={option}>
                          {option}
                        </option>
                      ))}
                    </Select>
                  );
                }
                if (field.type === 'textarea') {
                  return (
                    <Textarea key={field.key} label={`${field.label}${field.required ? ' *' : ''}`} rows={2} value={value} disabled={readOnly} onChange={(e) => onChange(e.target.value)} />
                  );
                }
                return (
                  <Input
                    key={field.key}
                    label={`${field.label}${field.required ? ' *' : ''}`}
                    type={field.type === 'number' ? 'number' : field.type === 'date' ? 'date' : 'text'}
                    value={value}
                    disabled={readOnly}
                    onChange={(e) => onChange(e.target.value)}
                  />
                );
              })}
              {!readOnly ? (
                <Stack direction="row" gap={8}>
                  <Button size="sm" variant="outline" loading={busy === 'save'} onClick={() => void saveReport(false)}>
                    Save draft
                  </Button>
                  <Button size="sm" loading={busy === 'finalize'} onClick={() => void saveReport(true)}>
                    Finalize synoptic report
                  </Button>
                </Stack>
              ) : (
                <StatusIndicator tone="success" label="Finalized synoptic report (read-only)" />
              )}
            </Stack>
          ) : null}
        </ContentPanel>
      </Can>

      <ContentPanel>
        <Stack direction="row" gap={8} align="flex-end" wrap>
          <h3 style={{ margin: 0 }}>Synoptic reports</h3>
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        </Stack>
        <div style={{ height: 10 }} />
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Template</TableHead>
              <TableHead>Subject</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Signed</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {reports.length === 0 ? (
              <TableRow>
                <TableCell>No synoptic reports.</TableCell>
              </TableRow>
            ) : (
              reports.map((report) => (
                <TableRow key={report.id}>
                  <TableCell>
                    <strong>{report.templateName}</strong> ({report.templateCode})
                  </TableCell>
                  <TableCell>{statusLabel(report.subjectType)}</TableCell>
                  <TableCell>
                    <Badge variant={report.status === 'FINAL' ? 'success' : 'warning'}>{statusLabel(report.status)}</Badge>
                  </TableCell>
                  <TableCell>{fmt(report.signedAt)}</TableCell>
                  <TableCell>
                    <Button size="sm" variant="outline" onClick={() => openReport(report)}>
                      {report.status === 'FINAL' ? 'View' : 'Edit'}
                    </Button>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>
    </Stack>
  );
}

// ---------------------------------------------------------------------------
// Closed-loop critical result communication
// ---------------------------------------------------------------------------
export function LabCriticalPanel({
  apiFetch,
  onNotice,
}: {
  apiFetch: ApiFetch;
  onNotice: (notice: Notice) => void;
}) {
  const [rows, setRows] = useState<CriticalResultRow[]>([]);
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [target, setTarget] = useState<CriticalResultRow | null>(null);
  const [comms, setComms] = useState<CriticalCommunication[]>([]);
  const [consultant, setConsultant] = useState<StaffOption[]>([]);
  const [commForm, setCommForm] = useState({ recipientType: 'CONSULTANT', channel: 'PHONE', status: 'NOTIFIED', recipientName: '', message: '', notes: '' });
  const [closeNote, setCloseNote] = useState('');
  const [ackNote, setAckNote] = useState('');

  const load = useCallback(async () => {
    try {
      const query = statusFilter === 'ALL' ? '' : `?status=${encodeURIComponent(statusFilter)}`;
      const data = await apiFetch<CriticalResultRow[]>(`/lab/critical-results${query}`).catch(() => [] as CriticalResultRow[]);
      setRows(Array.isArray(data) ? data : []);
      setError(null);
    } catch (e) {
      setError(errorText(e, 'Failed to load critical results'));
    }
  }, [apiFetch, statusFilter]);

  useEffect(() => {
    void load();
  }, [load]);

  async function openTarget(row: CriticalResultRow) {
    setTarget(row);
    setAckNote('');
    setCloseNote(row.documentationNote ?? '');
    setCommForm({ recipientType: 'CONSULTANT', channel: 'PHONE', status: 'NOTIFIED', recipientName: '', message: '', notes: '' });
    setConsultant([]);
    try {
      const data = await apiFetch<CriticalCommunication[]>(`/lab/critical-results/${row.id}/communications`);
      setComms(Array.isArray(data) ? data : []);
    } catch {
      setComms([]);
    }
  }

  async function refreshComms(id: string) {
    const data = await apiFetch<CriticalCommunication[]>(`/lab/critical-results/${id}/communications`);
    setComms(Array.isArray(data) ? data : []);
  }

  async function acknowledge(row: CriticalResultRow) {
    setError(null);
    setBusy(`ack-${row.id}`);
    try {
      await apiFetch(`/lab/critical-results/${row.id}/ack`, { method: 'POST', body: JSON.stringify({ note: ackNote.trim() || undefined }) });
      onNotice({ tone: 'success', label: 'Critical result acknowledged' });
      await load();
      if (target?.id === row.id) await openTarget({ ...row, status: 'ACKNOWLEDGED' });
    } catch (e) {
      setError(errorText(e, 'Failed to acknowledge critical result'));
    } finally {
      setBusy(null);
    }
  }

  async function addCommunication() {
    if (!target) return;
    setError(null);
    if (commForm.recipientType === 'CONSULTANT' && !commForm.recipientName.trim() && consultant.length === 0 && !target.treatingConsultantId) {
      setError('Select the treating consultant.');
      return;
    }
    setBusy('comm');
    try {
      const selected = consultant[0];
      await apiFetch(`/lab/critical-results/${target.id}/communications`, {
        method: 'POST',
        body: JSON.stringify({
          recipientType: commForm.recipientType,
          recipientId: selected?.id ?? undefined,
          recipientName: commForm.recipientName.trim() || selected?.displayName || undefined,
          channel: commForm.channel,
          status: commForm.status,
          message: commForm.message.trim() || undefined,
          notes: commForm.notes.trim() || undefined,
        }),
      });
      setCommForm({ recipientType: commForm.recipientType, channel: commForm.channel, status: 'NOTIFIED', recipientName: '', message: '', notes: '' });
      setConsultant([]);
      onNotice({ tone: 'success', label: 'Communication documented' });
      await refreshComms(target.id);
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to document communication'));
    } finally {
      setBusy(null);
    }
  }

  async function closeResult() {
    if (!target) return;
    setError(null);
    if (!closeNote.trim()) {
      setError('Documentation note is required to close the loop.');
      return;
    }
    setBusy('close');
    try {
      await apiFetch(`/lab/critical-results/${target.id}/close`, {
        method: 'POST',
        body: JSON.stringify({ documentationNote: closeNote.trim() }),
      });
      onNotice({ tone: 'success', label: 'Critical result loop closed' });
      await load();
      setTarget(null);
    } catch (e) {
      setError(errorText(e, 'Failed to close critical result'));
    } finally {
      setBusy(null);
    }
  }

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      <ContentPanel>
        <Stack direction="row" gap={8} align="flex-end" wrap>
          <div style={{ width: 180 }}>
            <Select label="Status" value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
              <option value="ALL">All</option>
              <option value="OPEN">Open</option>
              <option value="ACKNOWLEDGED">Acknowledged</option>
            </Select>
          </div>
          <Button variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        </Stack>
        <div style={{ height: 12 }} />
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Test</TableHead>
              <TableHead>Result</TableHead>
              <TableHead>Criticality</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>SLA / escalation</TableHead>
              <TableHead>Consultant</TableHead>
              <TableHead>Patient informed</TableHead>
              <TableHead>Closed</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {rows.length === 0 ? (
              <TableRow>
                <TableCell>No critical results.</TableCell>
              </TableRow>
            ) : (
              rows.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>
                    <strong>{row.testName}</strong> ({row.testCode})
                  </TableCell>
                  <TableCell>{row.resultValue ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant="critical">{statusLabel(row.criticality)}</Badge>
                  </TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'OPEN' ? 'critical' : 'success'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    {row.slaMinutes} min · L{row.escalationLevel} {row.escalationRole}
                  </TableCell>
                  <TableCell>{row.consultantNotifiedAt ? fmt(row.consultantNotifiedAt) : '-'}</TableCell>
                  <TableCell>{row.patientInformedAt ? fmt(row.patientInformedAt) : '-'}</TableCell>
                  <TableCell>{row.closedAt ? fmt(row.closedAt) : '-'}</TableCell>
                  <TableCell>
                    <Stack direction="row" gap={6} wrap>
                      <Button size="sm" variant="outline" onClick={() => void openTarget(row)}>
                        Communication
                      </Button>
                      {row.status === 'OPEN' ? (
                        <Can anyOf="laboratory:verify:lab">
                          <Button size="sm" loading={busy === `ack-${row.id}`} onClick={() => void acknowledge(row)}>
                            Acknowledge
                          </Button>
                        </Can>
                      ) : null}
                    </Stack>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>

      {target ? (
        <ContentPanel>
          <h3 style={{ marginTop: 0 }}>
            Critical result · {target.testName} {target.resultValue ?? ''}
          </h3>
          <Stack gap={12}>
            {target.status === 'OPEN' ? (
              <Stack direction="row" gap={8} align="flex-end" wrap>
                <div style={{ flex: 1, minWidth: 200 }}>
                  <Input label="Acknowledgement note" value={ackNote} onChange={(e) => setAckNote(e.target.value)} />
                </div>
                <Can anyOf="laboratory:verify:lab">
                  <Button size="sm" loading={busy === `ack-${target.id}`} onClick={() => void acknowledge(target)}>
                    Acknowledge
                  </Button>
                </Can>
              </Stack>
            ) : null}

            <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)' }}>COMMUNICATION TRAIL</div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Recipient</TableHead>
                  <TableHead>Channel</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Message</TableHead>
                  <TableHead>Attempted</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {comms.length === 0 ? (
                  <TableRow>
                    <TableCell>No communication documented yet.</TableCell>
                  </TableRow>
                ) : (
                  comms.map((comm) => (
                    <TableRow key={comm.id}>
                      <TableCell>
                        {statusLabel(comm.recipientType)} {comm.recipientName ? `· ${comm.recipientName}` : ''}
                      </TableCell>
                      <TableCell>{comm.channel}</TableCell>
                      <TableCell>
                        <Badge variant={comm.status === 'FAILED' ? 'critical' : comm.status === 'ACKNOWLEDGED' ? 'success' : 'information'}>
                          {statusLabel(comm.status)}
                        </Badge>
                      </TableCell>
                      <TableCell>{comm.message ?? '-'}</TableCell>
                      <TableCell>{fmt(comm.attemptedAt)}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>

            <Can anyOf="laboratory:communicate:critical">
              <Stack gap={10} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)' }}>DOCUMENT COMMUNICATION</div>
                <Stack direction="row" gap={8} wrap align="flex-end">
                  <div style={{ width: 150 }}>
                    <Select label="Recipient type" value={commForm.recipientType} onChange={(e) => setCommForm({ ...commForm, recipientType: e.target.value })}>
                      {['CONSULTANT', 'PATIENT', 'HOD', 'CMO', 'OTHER'].map((value) => (
                        <option key={value} value={value}>
                          {statusLabel(value)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 130 }}>
                    <Select label="Channel" value={commForm.channel} onChange={(e) => setCommForm({ ...commForm, channel: e.target.value })}>
                      {['PHONE', 'SMS', 'WHATSAPP', 'EMAIL', 'IN_APP', 'PORTAL'].map((value) => (
                        <option key={value} value={value}>
                          {value}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 150 }}>
                    <Select label="Status" value={commForm.status} onChange={(e) => setCommForm({ ...commForm, status: e.target.value })}>
                      {['NOTIFIED', 'ACKNOWLEDGED', 'FAILED'].map((value) => (
                        <option key={value} value={value}>
                          {value}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ flex: 1, minWidth: 200 }}>
                    <Input label="Recipient name" value={commForm.recipientName} onChange={(e) => setCommForm({ ...commForm, recipientName: e.target.value })} />
                  </div>
                </Stack>
                {commForm.recipientType === 'CONSULTANT' ? (
                  <StaffPicker apiFetch={apiFetch} value={consultant} onChange={setConsultant} label="Search treating consultant" />
                ) : null}
                <Input label="Message" value={commForm.message} onChange={(e) => setCommForm({ ...commForm, message: e.target.value })} />
                <div>
                  <Button size="sm" loading={busy === 'comm'} onClick={() => void addCommunication()}>
                    Add communication
                  </Button>
                </div>
              </Stack>
            </Can>

            <Can anyOf="laboratory:communicate:critical">
              <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)' }}>CLOSE THE LOOP</div>
                <Textarea label="Documentation note" rows={2} value={closeNote} onChange={(e) => setCloseNote(e.target.value)} />
                <div>
                  <Button size="sm" loading={busy === 'close'} onClick={() => void closeResult()}>
                    Close critical result loop
                  </Button>
                </div>
              </Stack>
            </Can>
          </Stack>
        </ContentPanel>
      ) : null}
    </Stack>
  );
}

// ---------------------------------------------------------------------------
// Analyzer / HL7 / ASTM connector status, validation, sandbox fallback
// ---------------------------------------------------------------------------
export function LabConnectorPanel({
  apiFetch,
  orders,
  onNotice,
  onRefreshOrders,
}: {
  apiFetch: ApiFetch;
  orders: LabOrderLite[];
  onNotice: (notice: Notice) => void;
  onRefreshOrders: () => Promise<void> | void;
}) {
  const [status, setStatus] = useState<AnalyzerStatus | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [raw, setRaw] = useState('');
  const [format, setFormat] = useState('HL7V2');
  const [result, setResult] = useState<string | null>(null);
  const [outboundOrderId, setOutboundOrderId] = useState('');
  const [outboundType, setOutboundType] = useState('ORM');

  const load = useCallback(async () => {
    try {
      const data = await apiFetch<AnalyzerStatus>('/lab/analyzer/status').catch(() => null);
      setStatus(data && typeof data === 'object' ? data : null);
    } catch (e) {
      setError(errorText(e, 'Failed to load analyzer status'));
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function validate() {
    setError(null);
    setResult(null);
    if (!raw.trim()) {
      setError('Paste an HL7 or ASTM message to validate.');
      return;
    }
    setBusy('validate');
    try {
      const res = await apiFetch<Record<string, unknown>>('/lab/analyzer/validate', {
        method: 'POST',
        body: JSON.stringify({ raw, format }),
      });
      setResult(JSON.stringify(res, null, 2));
      onNotice({ tone: res.valid ? 'success' : 'warning', label: res.valid ? 'Message is valid' : 'Message has validation issues' });
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to validate message'));
    } finally {
      setBusy(null);
    }
  }

  async function receive() {
    setError(null);
    setResult(null);
    if (!raw.trim()) {
      setError('Paste an HL7 or ASTM message first.');
      return;
    }
    setBusy('receive');
    try {
      const path = format === 'ASTM' ? '/lab/analyzer/astm' : '/lab/analyzer/hl7';
      const res = await apiFetch<Record<string, unknown>>(path, { method: 'POST', body: JSON.stringify({ raw }) });
      setResult(JSON.stringify(res, null, 2));
      onNotice({ tone: 'success', label: format === 'ASTM' ? 'ASTM message processed' : 'HL7 message processed' });
      await load();
      await onRefreshOrders();
    } catch (e) {
      setError(errorText(e, 'Failed to process analyzer message'));
    } finally {
      setBusy(null);
    }
  }

  async function sendOutbound() {
    setError(null);
    setResult(null);
    if (!outboundOrderId) {
      setError('Select an order to send to the analyzer.');
      return;
    }
    setBusy('send');
    try {
      const res = await apiFetch<Record<string, unknown>>('/lab/analyzer/send', {
        method: 'POST',
        body: JSON.stringify({ orderId: outboundOrderId, messageType: outboundType }),
      });
      setResult(JSON.stringify(res, null, 2));
      onNotice({ tone: 'success', label: `Analyzer dispatch: ${String(res.status ?? 'SENT')}` });
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to send order to analyzer'));
    } finally {
      setBusy(null);
    }
  }

  const issues = Array.isArray(status?.issues) ? status?.issues ?? [] : [];
  const checks = Array.isArray(status?.recentChecks) ? status?.recentChecks ?? [] : [];

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      <ContentPanel>
        <Stack direction="row" gap={8} align="center" wrap>
          <h3 style={{ margin: 0 }}>Analyzer connector status</h3>
          <Badge variant={status?.mode === 'LIVE' ? 'success' : 'information'}>{status?.mode ?? 'SANDBOX'}</Badge>
          <Badge variant={status?.enabled ? 'success' : 'warning'}>{status?.enabled ? 'Inbound enabled' : 'Inbound disabled'}</Badge>
          <Badge variant={status?.sandboxFallback ? 'information' : 'neutral'}>Sandbox fallback</Badge>
          <Button size="sm" variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        </Stack>
        <div style={{ marginTop: 8, fontSize: 13, color: 'var(--sq-fg-muted)' }}>
          Protocol {status?.protocol ?? 'HL7'} · endpoint {status?.endpointHost ?? (status?.endpointConfigured ? 'configured' : 'not configured')} · timeout {status?.timeoutMs ?? '-'} ms
        </div>
        {issues.length > 0 ? (
          <Stack gap={4} style={{ marginTop: 8 }}>
            {issues.map((issue) => (
              <StatusIndicator key={issue} tone="warning" label={issue} />
            ))}
          </Stack>
        ) : (
          <div style={{ marginTop: 8 }}>
            <StatusIndicator tone="success" label="Connector configuration valid" />
          </div>
        )}
        {checks.length > 0 ? (
          <div style={{ marginTop: 10 }}>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Checked</TableHead>
                  <TableHead>Protocol</TableHead>
                  <TableHead>Mode</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Detail</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {checks.map((check) => (
                  <TableRow key={check.id}>
                    <TableCell>{fmt(check.checkedAt)}</TableCell>
                    <TableCell>{check.protocol}</TableCell>
                    <TableCell>{check.mode}</TableCell>
                    <TableCell>{statusLabel(check.status)}</TableCell>
                    <TableCell>{check.detail ?? (check.issues ?? []).join(', ') ?? '-'}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
        ) : null}
      </ContentPanel>

      <ContentPanel>
        <h3 style={{ marginTop: 0 }}>Validate / process HL7 or ASTM message</h3>
        <Stack gap={10}>
          <div style={{ width: 170 }}>
            <Select label="Format" value={format} onChange={(e) => setFormat(e.target.value)}>
              <option value="HL7V2">HL7 v2</option>
              <option value="ASTM">ASTM E1381/E1394</option>
            </Select>
          </div>
          <Textarea label="Raw message" rows={8} value={raw} onChange={(e) => setRaw(e.target.value)} />
          <Stack direction="row" gap={8} wrap>
            <Can anyOf="laboratory:read:lab">
              <Button variant="outline" loading={busy === 'validate'} onClick={() => void validate()}>
                Validate
              </Button>
            </Can>
            <Can anyOf="laboratory:write:lab">
              <Button loading={busy === 'receive'} onClick={() => void receive()}>
                Process message
              </Button>
            </Can>
          </Stack>
          {result ? (
            <pre style={{ margin: 0, padding: 12, background: 'var(--sq-surface-alt)', borderRadius: 8, overflow: 'auto', fontSize: 12 }}>
              {result}
            </pre>
          ) : null}
        </Stack>
      </ContentPanel>

      <Can anyOf="laboratory:manage:analyzer">
        <ContentPanel>
          <h3 style={{ marginTop: 0 }}>Outbound analyzer dispatch (live with sandbox fallback)</h3>
          <Stack direction="row" gap={8} wrap align="flex-end">
            <div style={{ width: 240 }}>
              <Select label="Lab order" value={outboundOrderId} onChange={(e) => setOutboundOrderId(e.target.value)}>
                <option value="">Select lab order</option>
                {orders.map((order) => (
                  <option key={order.id} value={order.id}>
                    {order.orderNumber} · {statusLabel(order.status)}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 140 }}>
              <Select label="Message" value={outboundType} onChange={(e) => setOutboundType(e.target.value)}>
                <option value="ORM">ORM^O01 (order)</option>
                <option value="ORU">ORU^R01 (results)</option>
              </Select>
            </div>
            <Button loading={busy === 'send'} onClick={() => void sendOutbound()}>
              Send to analyzer
            </Button>
          </Stack>
        </ContentPanel>
      </Can>
    </Stack>
  );
}
