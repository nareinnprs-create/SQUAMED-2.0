'use client';

import { useCallback, useEffect, useState } from 'react';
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

interface RadOrderLite {
  id: string;
  patientId: string;
  accession: string;
  modality: string;
  bodyPart: string;
  priority: string;
  status: string;
  contrastRequired?: boolean;
  contrastAgent?: string | null;
}

interface ContrastConsent {
  id: string;
  orderId: string;
  accession: string | null;
  patientId: string;
  contrastAgent: string | null;
  consentId: string | null;
  status: string;
  signedByName: string | null;
  witnessName: string | null;
  renalCheckNote: string | null;
  allergyScreen: string | null;
  signedAt: string | null;
  declinedReason: string | null;
  notes: string | null;
  createdAt: string | null;
}

interface AerbLicence {
  id: string;
  licenceNo: string;
  facilityName: string;
  scope: string | null;
  issuedOn: string | null;
  validUntil: string | null;
  status: string;
  effectiveStatus: string;
  documentRef: string | null;
  notes: string | null;
}

interface AerbEquipment {
  id: string;
  licenceId: string | null;
  equipmentName: string;
  modality: string;
  model: string | null;
  serialNo: string | null;
  aerbRegNo: string;
  installationDate: string | null;
  status: string;
  notes: string | null;
}

interface TeleradCredential {
  id: string;
  userId: string;
  radiologistName: string;
  registrationNo: string;
  council: string | null;
  qualification: string | null;
  validUntil: string | null;
  status: string;
  effectiveStatus: string;
  payoutRateInr: number | null;
  payoutMode: string | null;
  notes: string | null;
}

interface TeleradPayout {
  id: string;
  assignmentId: string;
  credentialId: string | null;
  teleradiologistUserId: string;
  amountInr: number;
  status: string;
  periodStart: string | null;
  periodEnd: string | null;
  approvedAt: string | null;
  paidAt: string | null;
  paymentReference: string | null;
  notes: string | null;
  createdAt: string | null;
}

interface TeleradAssignmentLite {
  id: string;
  orderId: string;
  accession: string | null;
  modality: string | null;
  assignedTo: string;
  status: string;
  completedAt: string | null;
}

interface CriticalFindingRow {
  id: string;
  reportId: string;
  severity: string;
  finding: string;
  slaMinutes: number;
  status: string;
  escalationLevel: number;
  escalationRole: string;
  raisedAt: string | null;
  acknowledgedBy: string | null;
  acknowledgedAt: string | null;
  ackNote: string | null;
  treatingConsultantId: string | null;
  consultantNotifiedAt: string | null;
  patientInformedAt: string | null;
  closedAt: string | null;
  closedBy: string | null;
  documentationNote: string | null;
}

interface CriticalFindingCommunication {
  id: string;
  criticalFindingId: string;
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

interface ConnectorStatus {
  mode?: string;
  liveMode?: boolean;
  sandboxFallback?: boolean;
  timeoutMs?: number;
  activeConfigRecords?: number;
  issues?: string[];
  connectors?: Array<{
    type: string;
    configured: boolean;
    status: string;
    issues: string[];
    mode: string;
  }>;
  recentChecks?: Array<{
    id: string;
    connectorType: string;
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

function printHtml(title: string, body: string) {
  const html = `<!doctype html><html><head><meta charset="utf-8"><title>${esc(title)}</title>
  <style>body{font-family:Arial,sans-serif;color:#111;padding:16px;font-size:12px}
  h1{font-size:16px;margin:0 0 4px}h2{font-size:13px;margin:12px 0 4px}
  table{border-collapse:collapse;width:100%;margin-top:8px}th,td{border:1px solid #999;padding:4px 6px;text-align:left;vertical-align:top}
  .muted{color:#555;font-size:11px}.grid{display:grid;grid-template-columns:repeat(2,1fr);gap:6px}
  .sign{border-top:1px solid #333;margin-top:36px;padding-top:4px;width:240px}
  @media print{body{padding:0}}</style></head><body>${body}</body></html>`;
  printHtmlDocument(html);
}

export function printRadiologyReport(data: Record<string, unknown>) {
  const report = (data.report ?? null) as Record<string, unknown> | null;
  const body = `<h1>${esc(data.hospitalName)}</h1><h2>RADIOLOGY REPORT</h2>
    <div>${esc(data.modality)} ${esc(data.bodyPart)} · Accession ${esc(data.accession)} · Priority ${esc(data.priority)}</div>
    <div>Patient: ${esc(data.patientName)} · MRN: ${esc(data.patientMrn ?? '-')} · DOB: ${esc(data.patientDob ?? '-')} · Sex: ${esc(data.patientGender ?? '-')}</div>
    ${report ? `<div>Report v${esc(report.reportVersion)} · Signed: ${esc(fmt(String(report.signedAt ?? '')))}</div>
      <h2>Findings</h2><div>${esc(report.findings)}</div>
      <h2>Impression</h2><div>${esc(report.impression)}</div>
      <div class="muted">ICD: ${esc(Array.isArray(report.icdCodes) ? (report.icdCodes as string[]).join(', ') : '-')} · SNOMED: ${esc(Array.isArray(report.snomedCodes) ? (report.snomedCodes as string[]).join(', ') : '-')}</div>
      ${report.amendmentReason ? `<div class="muted">Amended: ${esc(report.amendmentReason)}</div>` : ''}`
      : '<p>No signed report available.</p>'}
    <div class="sign">Radiologist signature</div>`;
  printHtml(`Radiology report ${String(data.accession ?? '')}`, body);
}

export function printContrastConsent(order: RadOrderLite, consent: ContrastConsent | null) {
  const body = `<h1>${esc(order.modality)} ${esc(order.bodyPart)} — Contrast Consent</h1>
    <div>Accession: ${esc(order.accession)} · Patient: ${esc(order.patientId)}</div>
    <div>Contrast agent: ${esc(consent?.contrastAgent ?? order.contrastAgent ?? '-')}</div>
    <div>Status: ${esc(statusLabel(consent?.status ?? 'PENDING'))}</div>
    <p>I understand the purpose, benefits and risks of the contrast-enhanced imaging procedure and consent to its administration.</p>
    <div>Renal check: ${esc(consent?.renalCheckNote ?? '-')}</div>
    <div>Allergy screen: ${esc(consent?.allergyScreen ?? '-')}</div>
    <div>Signed by: ${esc(consent?.signedByName ?? '-')} · Witness: ${esc(consent?.witnessName ?? '-')} · Signed at: ${esc(fmt(consent?.signedAt))}</div>
    <div>Consent record: ${esc(consent?.consentId ?? '-')}</div>
    <div class="sign">Patient / guardian signature</div>
    <div class="sign">Witness signature</div>`;
  printHtml(`Contrast consent ${order.accession}`, body);
}

export function RadiologyReportPrintButton({ apiFetch, orderId }: { apiFetch: ApiFetch; orderId: string }) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  return (
    <>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      <Button
        size="sm"
        variant="outline"
        loading={busy}
        onClick={() => {
          setBusy(true);
          setError(null);
          void apiFetch<Record<string, unknown>>(`/radiology/orders/${orderId}/report-print`)
            .then((data) => printRadiologyReport(data ?? {}))
            .catch((e: Error) => setError(e.message))
            .finally(() => setBusy(false));
        }}
      >
        Print report
      </Button>
    </>
  );
}

// ---------------------------------------------------------------------------
// Contrast consent
// ---------------------------------------------------------------------------
export function RadiologyContrastPanel({
  apiFetch,
  orders,
  onNotice,
}: {
  apiFetch: ApiFetch;
  orders: RadOrderLite[];
  onNotice: (notice: Notice) => void;
}) {
  const [orderId, setOrderId] = useState('');
  const [consent, setConsent] = useState<ContrastConsent | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [form, setForm] = useState({
    contrastAgent: '',
    signedByName: '',
    witnessName: '',
    renalCheckNote: '',
    allergyScreen: '',
    signatureData: '',
    notes: '',
  });
  const selectedOrder = orders.find((order) => order.id === orderId) ?? null;

  const loadConsent = useCallback(
    async (id: string) => {
      if (!id) {
        setConsent(null);
        return;
      }
      try {
        const data = await apiFetch<ContrastConsent | null>(`/radiology/orders/${id}/contrast-consent`).catch(() => null);
        setConsent(data && typeof data === 'object' ? data : null);
      } catch {
        setConsent(null);
      }
    },
    [apiFetch],
  );

  useEffect(() => {
    void loadConsent(orderId);
  }, [orderId, loadConsent]);

  useEffect(() => {
    if (!orderId && orders.length > 0) setOrderId(orders[0].id);
  }, [orderId, orders]);

  async function saveConsent(sign: boolean) {
    if (!orderId) {
      setError('Select an imaging order.');
      return;
    }
    setError(null);
    if (sign && !form.signedByName.trim()) {
      setError('Signer name is required to sign the contrast consent.');
      return;
    }
    setBusy(sign ? 'sign' : 'save');
    try {
      const path = sign ? `/radiology/orders/${orderId}/contrast-consent/sign` : `/radiology/orders/${orderId}/contrast-consent`;
      const body = sign
        ? {
            signedByName: form.signedByName.trim(),
            signatureData: form.signatureData.trim() || undefined,
            witnessName: form.witnessName.trim() || undefined,
            renalCheckNote: form.renalCheckNote.trim() || undefined,
            allergyScreen: form.allergyScreen.trim() || undefined,
            notes: form.notes.trim() || undefined,
          }
        : {
            contrastAgent: form.contrastAgent.trim() || undefined,
            signedByName: form.signedByName.trim() || undefined,
            signatureData: form.signatureData.trim() || undefined,
            witnessName: form.witnessName.trim() || undefined,
            renalCheckNote: form.renalCheckNote.trim() || undefined,
            allergyScreen: form.allergyScreen.trim() || undefined,
            notes: form.notes.trim() || undefined,
          };
      const saved = await apiFetch<ContrastConsent>(path, { method: 'POST', body: JSON.stringify(body) });
      setConsent(saved);
      onNotice({ tone: 'success', label: sign ? 'Contrast consent signed' : 'Contrast consent saved' });
      setForm({ contrastAgent: '', signedByName: '', witnessName: '', renalCheckNote: '', allergyScreen: '', signatureData: '', notes: '' });
    } catch (e) {
      setError(errorText(e, 'Failed to save contrast consent'));
    } finally {
      setBusy(null);
    }
  }

  async function decline() {
    if (!orderId) return;
    setError(null);
    setBusy('decline');
    try {
      const saved = await apiFetch<ContrastConsent>(`/radiology/orders/${orderId}/contrast-consent/decline`, {
        method: 'POST',
        body: JSON.stringify({ reason: form.notes.trim() || 'Declined by patient' }),
      });
      setConsent(saved);
      onNotice({ tone: 'warning', label: 'Contrast consent declined' });
    } catch (e) {
      setError(errorText(e, 'Failed to decline contrast consent'));
    } finally {
      setBusy(null);
    }
  }

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      <ContentPanel>
        <h3 style={{ marginTop: 0 }}>Contrast consent linked to imaging order</h3>
        <Stack direction="row" gap={8} wrap align="flex-end">
          <div style={{ width: 300 }}>
            <Select label="Imaging order" value={orderId} onChange={(e) => setOrderId(e.target.value)}>
              <option value="">Select order</option>
              {orders.map((order) => (
                <option key={order.id} value={order.id}>
                  {order.accession} · {order.modality} {order.bodyPart}
                  {order.contrastRequired ? ' · contrast' : ''}
                </option>
              ))}
            </Select>
          </div>
          <Button size="sm" variant="outline" disabled={!selectedOrder} onClick={() => selectedOrder && printContrastConsent(selectedOrder, consent)}>
            Print consent
          </Button>
        </Stack>
        {selectedOrder ? (
          <div style={{ marginTop: 10 }}>
            <Badge variant={selectedOrder.contrastRequired ? 'warning' : 'neutral'}>
              {selectedOrder.contrastRequired ? `Contrast required${selectedOrder.contrastAgent ? ` · ${selectedOrder.contrastAgent}` : ''}` : 'No contrast required'}
            </Badge>
            {consent ? (
              <span style={{ marginLeft: 10 }}>
                <Badge variant={consent.status === 'SIGNED' ? 'success' : consent.status === 'DECLINED' ? 'critical' : 'warning'}>
                  Consent: {statusLabel(consent.status)}
                </Badge>
                {consent.signedByName ? <span style={{ marginLeft: 8, fontSize: 12, color: 'var(--sq-fg-muted)' }}>Signed by {consent.signedByName} · {fmt(consent.signedAt)}</span> : null}
              </span>
            ) : (
              <span style={{ marginLeft: 10, fontSize: 13, color: 'var(--sq-fg-muted)' }}>No contrast consent recorded.</span>
            )}
          </div>
        ) : null}
      </ContentPanel>

      <Can anyOf="radiology:manage:consent">
        <ContentPanel>
          <h3 style={{ marginTop: 0 }}>{consent?.status === 'SIGNED' ? 'Contrast consent (signed)' : 'Capture / sign contrast consent'}</h3>
          <Stack gap={10}>
            <Stack direction="row" gap={8} wrap align="flex-end">
              <div style={{ width: 200 }}>
                <Input label="Contrast agent" value={form.contrastAgent} onChange={(e) => setForm({ ...form, contrastAgent: e.target.value })} />
              </div>
              <div style={{ width: 200 }}>
                <Input label="Signed by (patient/guardian)" value={form.signedByName} onChange={(e) => setForm({ ...form, signedByName: e.target.value })} />
              </div>
              <div style={{ width: 200 }}>
                <Input label="Witness name" value={form.witnessName} onChange={(e) => setForm({ ...form, witnessName: e.target.value })} />
              </div>
              <div style={{ flex: 1, minWidth: 200 }}>
                <Input label="Renal check (eGFR/creatinine)" value={form.renalCheckNote} onChange={(e) => setForm({ ...form, renalCheckNote: e.target.value })} />
              </div>
            </Stack>
            <Stack direction="row" gap={8} wrap align="flex-end">
              <div style={{ flex: 1, minWidth: 220 }}>
                <Input label="Allergy screen" value={form.allergyScreen} onChange={(e) => setForm({ ...form, allergyScreen: e.target.value })} />
              </div>
              <div style={{ flex: 1, minWidth: 220 }}>
                <Input label="Signature reference (optional)" value={form.signatureData} onChange={(e) => setForm({ ...form, signatureData: e.target.value })} />
              </div>
              <div style={{ flex: 1, minWidth: 200 }}>
                <Input label="Notes / decline reason" value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} />
              </div>
            </Stack>
            <Stack direction="row" gap={8} wrap>
              <Button size="sm" variant="outline" loading={busy === 'save'} onClick={() => void saveConsent(false)}>
                Save draft
              </Button>
              <Button size="sm" loading={busy === 'sign'} onClick={() => void saveConsent(true)}>
                Sign consent
              </Button>
              <Button size="sm" variant="ghost" loading={busy === 'decline'} onClick={() => void decline()}>
                Decline
              </Button>
            </Stack>
          </Stack>
        </ContentPanel>
      </Can>
    </Stack>
  );
}

// ---------------------------------------------------------------------------
// AERB licence + equipment registration
// ---------------------------------------------------------------------------
export function RadiologyAerbPanel({
  apiFetch,
  onNotice,
}: {
  apiFetch: ApiFetch;
  onNotice: (notice: Notice) => void;
}) {
  const [licences, setLicences] = useState<AerbLicence[]>([]);
  const [equipment, setEquipment] = useState<AerbEquipment[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [licenceForm, setLicenceForm] = useState({ licenceNo: '', facilityName: '', scope: '', issuedOn: '', validUntil: '', status: 'ACTIVE', documentRef: '', notes: '' });
  const [equipmentForm, setEquipmentForm] = useState({ licenceId: '', equipmentName: '', modality: 'CT', model: '', serialNo: '', aerbRegNo: '', installationDate: '', status: 'ACTIVE', notes: '' });

  const load = useCallback(async () => {
    try {
      const [l, e] = await Promise.all([
        apiFetch<AerbLicence[]>('/radiology/aerb/licences').catch(() => [] as AerbLicence[]),
        apiFetch<AerbEquipment[]>('/radiology/aerb/equipment').catch(() => [] as AerbEquipment[]),
      ]);
      setLicences(Array.isArray(l) ? l : []);
      setEquipment(Array.isArray(e) ? e : []);
      setError(null);
    } catch (err) {
      setError(errorText(err, 'Failed to load AERB records'));
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function saveLicence() {
    setError(null);
    if (!licenceForm.licenceNo.trim() || !licenceForm.facilityName.trim()) {
      setError('Licence number and facility name are required.');
      return;
    }
    setBusy('licence');
    try {
      await apiFetch('/radiology/aerb/licences', {
        method: 'POST',
        body: JSON.stringify({
          licenceNo: licenceForm.licenceNo.trim(),
          facilityName: licenceForm.facilityName.trim(),
          scope: licenceForm.scope.trim() || undefined,
          issuedOn: licenceForm.issuedOn || undefined,
          validUntil: licenceForm.validUntil || undefined,
          status: licenceForm.status,
          documentRef: licenceForm.documentRef.trim() || undefined,
          notes: licenceForm.notes.trim() || undefined,
        }),
      });
      setLicenceForm({ licenceNo: '', facilityName: '', scope: '', issuedOn: '', validUntil: '', status: 'ACTIVE', documentRef: '', notes: '' });
      onNotice({ tone: 'success', label: 'AERB licence saved' });
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to save AERB licence'));
    } finally {
      setBusy(null);
    }
  }

  async function saveEquipment() {
    setError(null);
    if (!equipmentForm.equipmentName.trim() || !equipmentForm.aerbRegNo.trim()) {
      setError('Equipment name and AERB registration number are required.');
      return;
    }
    setBusy('equipment');
    try {
      await apiFetch('/radiology/aerb/equipment', {
        method: 'POST',
        body: JSON.stringify({
          licenceId: equipmentForm.licenceId || undefined,
          equipmentName: equipmentForm.equipmentName.trim(),
          modality: equipmentForm.modality.trim().toUpperCase(),
          model: equipmentForm.model.trim() || undefined,
          serialNo: equipmentForm.serialNo.trim() || undefined,
          aerbRegNo: equipmentForm.aerbRegNo.trim(),
          installationDate: equipmentForm.installationDate || undefined,
          status: equipmentForm.status,
          notes: equipmentForm.notes.trim() || undefined,
        }),
      });
      setEquipmentForm({ licenceId: '', equipmentName: '', modality: 'CT', model: '', serialNo: '', aerbRegNo: '', installationDate: '', status: 'ACTIVE', notes: '' });
      onNotice({ tone: 'success', label: 'Equipment registration saved' });
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to save equipment registration'));
    } finally {
      setBusy(null);
    }
  }

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      <Can anyOf="radiology:manage:compliance">
        <ContentPanel>
          <h3 style={{ marginTop: 0 }}>AERB licence</h3>
          <Stack direction="row" gap={8} wrap align="flex-end">
            <div style={{ width: 170 }}>
              <Input label="Licence no." value={licenceForm.licenceNo} onChange={(e) => setLicenceForm({ ...licenceForm, licenceNo: e.target.value })} />
            </div>
            <div style={{ flex: 1, minWidth: 180 }}>
              <Input label="Facility name" value={licenceForm.facilityName} onChange={(e) => setLicenceForm({ ...licenceForm, facilityName: e.target.value })} />
            </div>
            <div style={{ flex: 1, minWidth: 180 }}>
              <Input label="Scope" value={licenceForm.scope} onChange={(e) => setLicenceForm({ ...licenceForm, scope: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Valid until" type="date" value={licenceForm.validUntil} onChange={(e) => setLicenceForm({ ...licenceForm, validUntil: e.target.value })} />
            </div>
            <div style={{ width: 130 }}>
              <Select label="Status" value={licenceForm.status} onChange={(e) => setLicenceForm({ ...licenceForm, status: e.target.value })}>
                {['ACTIVE', 'EXPIRED', 'SUSPENDED'].map((s) => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </Select>
            </div>
            <Button loading={busy === 'licence'} onClick={() => void saveLicence()}>
              Save licence
            </Button>
          </Stack>
        </ContentPanel>
      </Can>
      <ContentPanel>
        <h3 style={{ marginTop: 0 }}>AERB licences</h3>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Licence</TableHead>
              <TableHead>Facility</TableHead>
              <TableHead>Scope</TableHead>
              <TableHead>Valid until</TableHead>
              <TableHead>Status</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {licences.length === 0 ? (
              <TableRow>
                <TableCell>No AERB licences recorded.</TableCell>
              </TableRow>
            ) : (
              licences.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>
                    <strong>{row.licenceNo}</strong>
                  </TableCell>
                  <TableCell>{row.facilityName}</TableCell>
                  <TableCell>{row.scope ?? '-'}</TableCell>
                  <TableCell>{row.validUntil ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={row.effectiveStatus === 'ACTIVE' ? 'success' : 'critical'}>{statusLabel(row.effectiveStatus)}</Badge>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>

      <Can anyOf="radiology:manage:compliance">
        <ContentPanel>
          <h3 style={{ marginTop: 0 }}>Equipment registration</h3>
          <Stack direction="row" gap={8} wrap align="flex-end">
            <div style={{ width: 200 }}>
              <Select label="Licence" value={equipmentForm.licenceId} onChange={(e) => setEquipmentForm({ ...equipmentForm, licenceId: e.target.value })}>
                <option value="">Not linked</option>
                {licences.map((licence) => (
                  <option key={licence.id} value={licence.id}>
                    {licence.licenceNo}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 170 }}>
              <Input label="Equipment name" value={equipmentForm.equipmentName} onChange={(e) => setEquipmentForm({ ...equipmentForm, equipmentName: e.target.value })} />
            </div>
            <div style={{ width: 100 }}>
              <Select label="Modality" value={equipmentForm.modality} onChange={(e) => setEquipmentForm({ ...equipmentForm, modality: e.target.value })}>
                {['CT', 'MRI', 'MR', 'XR', 'DX', 'CR', 'US', 'MG', 'NM', 'PT', 'XA', 'RF', 'OT'].map((m) => (
                  <option key={m} value={m}>
                    {m}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 150 }}>
              <Input label="AERB reg no." value={equipmentForm.aerbRegNo} onChange={(e) => setEquipmentForm({ ...equipmentForm, aerbRegNo: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Input label="Model" value={equipmentForm.model} onChange={(e) => setEquipmentForm({ ...equipmentForm, model: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Input label="Serial no." value={equipmentForm.serialNo} onChange={(e) => setEquipmentForm({ ...equipmentForm, serialNo: e.target.value })} />
            </div>
            <Button loading={busy === 'equipment'} onClick={() => void saveEquipment()}>
              Save equipment
            </Button>
          </Stack>
        </ContentPanel>
      </Can>
      <ContentPanel>
        <h3 style={{ marginTop: 0 }}>Registered equipment</h3>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Equipment</TableHead>
              <TableHead>Modality</TableHead>
              <TableHead>AERB reg no.</TableHead>
              <TableHead>Serial</TableHead>
              <TableHead>Status</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {equipment.length === 0 ? (
              <TableRow>
                <TableCell>No equipment registrations.</TableCell>
              </TableRow>
            ) : (
              equipment.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.equipmentName}</TableCell>
                  <TableCell>{row.modality}</TableCell>
                  <TableCell>{row.aerbRegNo}</TableCell>
                  <TableCell>{row.serialNo ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'ACTIVE' ? 'success' : 'neutral'}>{statusLabel(row.status)}</Badge>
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
// Teleradiology credentialing + payout
// ---------------------------------------------------------------------------
export function RadiologyTeleradPanel({
  apiFetch,
  onNotice,
}: {
  apiFetch: ApiFetch;
  onNotice: (notice: Notice) => void;
}) {
  const [credentials, setCredentials] = useState<TeleradCredential[]>([]);
  const [payouts, setPayouts] = useState<TeleradPayout[]>([]);
  const [assignments, setAssignments] = useState<TeleradAssignmentLite[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [user, setUser] = useState<StaffOption[]>([]);
  const [credForm, setCredForm] = useState({ radiologistName: '', registrationNo: '', council: '', qualification: '', validUntil: '', payoutRateInr: '', payoutMode: 'Bank transfer', notes: '' });
  const [payoutForm, setPayoutForm] = useState({ assignmentId: '', amountInr: '', notes: '' });
  const [payTarget, setPayTarget] = useState<{ row: TeleradPayout; next: string } | null>(null);
  const [payRef, setPayRef] = useState('');

  const load = useCallback(async () => {
    try {
      const [cred, pay, assign] = await Promise.all([
        apiFetch<TeleradCredential[]>('/radiology/teleradiology/credentials').catch(() => [] as TeleradCredential[]),
        apiFetch<TeleradPayout[]>('/radiology/teleradiology/payouts').catch(() => [] as TeleradPayout[]),
        apiFetch<TeleradAssignmentLite[]>('/radiology/teleradiology/assignments').catch(() => [] as TeleradAssignmentLite[]),
      ]);
      setCredentials(Array.isArray(cred) ? cred : []);
      setPayouts(Array.isArray(pay) ? pay : []);
      setAssignments(Array.isArray(assign) ? assign : []);
      setError(null);
    } catch (err) {
      setError(errorText(err, 'Failed to load teleradiology records'));
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function saveCredential() {
    setError(null);
    const selected = user[0];
    if (!selected) {
      setError('Select a radiologist.');
      return;
    }
    if (!credForm.radiologistName.trim() || !credForm.registrationNo.trim()) {
      setError('Radiologist name and council registration number are required.');
      return;
    }
    setBusy('credential');
    try {
      await apiFetch('/radiology/teleradiology/credentials', {
        method: 'POST',
        body: JSON.stringify({
          userId: selected.id,
          radiologistName: credForm.radiologistName.trim(),
          registrationNo: credForm.registrationNo.trim(),
          council: credForm.council.trim() || undefined,
          qualification: credForm.qualification.trim() || undefined,
          validUntil: credForm.validUntil || undefined,
          payoutRateInr: credForm.payoutRateInr.trim() ? Number(credForm.payoutRateInr) : undefined,
          payoutMode: credForm.payoutMode.trim() || undefined,
          notes: credForm.notes.trim() || undefined,
        }),
      });
      setUser([]);
      setCredForm({ radiologistName: '', registrationNo: '', council: '', qualification: '', validUntil: '', payoutRateInr: '', payoutMode: 'Bank transfer', notes: '' });
      onNotice({ tone: 'success', label: 'Teleradiologist credential saved' });
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to save credential'));
    } finally {
      setBusy(null);
    }
  }

  async function toggleCredential(row: TeleradCredential) {
    setError(null);
    setBusy(`cred-${row.id}`);
    try {
      const next = row.status === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
      await apiFetch(`/radiology/teleradiology/credentials/${row.id}/status`, { method: 'POST', body: JSON.stringify({ status: next }) });
      onNotice({ tone: 'success', label: `Credential marked ${next}` });
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to update credential'));
    } finally {
      setBusy(null);
    }
  }

  async function createPayout() {
    setError(null);
    if (!payoutForm.assignmentId) {
      setError('Select a completed teleradiology assignment.');
      return;
    }
    setBusy('payout');
    try {
      await apiFetch('/radiology/teleradiology/payouts', {
        method: 'POST',
        body: JSON.stringify({
          assignmentId: payoutForm.assignmentId,
          amountInr: payoutForm.amountInr.trim() ? Number(payoutForm.amountInr) : undefined,
          notes: payoutForm.notes.trim() || undefined,
        }),
      });
      setPayoutForm({ assignmentId: '', amountInr: '', notes: '' });
      onNotice({ tone: 'success', label: 'Teleradiology payout created' });
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to create payout'));
    } finally {
      setBusy(null);
    }
  }

  async function updatePayout() {
    if (!payTarget) return;
    setError(null);
    if (payTarget.next === 'PAID' && !payRef.trim()) {
      setError('Payment reference is required to mark a payout paid.');
      return;
    }
    setBusy(`pay-${payTarget.row.id}`);
    try {
      await apiFetch(`/radiology/teleradiology/payouts/${payTarget.row.id}/status`, {
        method: 'POST',
        body: JSON.stringify({ status: payTarget.next, paymentReference: payRef.trim() || undefined }),
      });
      setPayTarget(null);
      setPayRef('');
      onNotice({ tone: 'success', label: `Payout marked ${payTarget.next}` });
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to update payout'));
    } finally {
      setBusy(null);
    }
  }

  const completedAssignments = assignments.filter(
    (a) => a.status === 'COMPLETED' && !payouts.some((p) => p.assignmentId === a.id),
  );

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      <Can anyOf="radiology:manage:credential">
        <ContentPanel>
          <h3 style={{ marginTop: 0 }}>Add teleradiologist credential</h3>
          <Stack gap={8}>
            <StaffPicker apiFetch={apiFetch} value={user} onChange={setUser} label="Search radiologist" />
            <Stack direction="row" gap={8} wrap align="flex-end">
              <div style={{ width: 180 }}>
                <Input label="Radiologist name" value={credForm.radiologistName} onChange={(e) => setCredForm({ ...credForm, radiologistName: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input label="Registration no." value={credForm.registrationNo} onChange={(e) => setCredForm({ ...credForm, registrationNo: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input label="Council" value={credForm.council} onChange={(e) => setCredForm({ ...credForm, council: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input label="Qualification" value={credForm.qualification} onChange={(e) => setCredForm({ ...credForm, qualification: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Input label="Valid until" type="date" value={credForm.validUntil} onChange={(e) => setCredForm({ ...credForm, validUntil: e.target.value })} />
              </div>
              <div style={{ width: 130 }}>
                <Input label="Rate (₹)" type="number" value={credForm.payoutRateInr} onChange={(e) => setCredForm({ ...credForm, payoutRateInr: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Input label="Payout mode" value={credForm.payoutMode} onChange={(e) => setCredForm({ ...credForm, payoutMode: e.target.value })} />
              </div>
              <Button loading={busy === 'credential'} onClick={() => void saveCredential()}>
                Save credential
              </Button>
            </Stack>
          </Stack>
        </ContentPanel>
      </Can>

      <ContentPanel>
        <h3 style={{ marginTop: 0 }}>Teleradiologist credentials</h3>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Radiologist</TableHead>
              <TableHead>Registration</TableHead>
              <TableHead>Council / qualification</TableHead>
              <TableHead>Valid until</TableHead>
              <TableHead>Rate</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {credentials.length === 0 ? (
              <TableRow>
                <TableCell>No teleradiologist credentials.</TableCell>
              </TableRow>
            ) : (
              credentials.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>
                    <strong>{row.radiologistName}</strong>
                  </TableCell>
                  <TableCell>{row.registrationNo}</TableCell>
                  <TableCell>
                    {row.council ?? '-'} · {row.qualification ?? '-'}
                  </TableCell>
                  <TableCell>{row.validUntil ?? '-'}</TableCell>
                  <TableCell>{row.payoutRateInr != null ? `₹${row.payoutRateInr}` : '-'}</TableCell>
                  <TableCell>
                    <Badge variant={row.effectiveStatus === 'ACTIVE' ? 'success' : 'critical'}>{statusLabel(row.effectiveStatus)}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="radiology:manage:credential">
                      <Button size="sm" variant="outline" loading={busy === `cred-${row.id}`} onClick={() => void toggleCredential(row)}>
                        {row.status === 'ACTIVE' ? 'Suspend' : 'Activate'}
                      </Button>
                    </Can>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>

      <Can anyOf="radiology:manage:payout">
        <ContentPanel>
          <h3 style={{ marginTop: 0 }}>Create payout for completed assignment</h3>
          <Stack direction="row" gap={8} wrap align="flex-end">
            <div style={{ width: 300 }}>
              <Select label="Completed assignment" value={payoutForm.assignmentId} onChange={(e) => setPayoutForm({ ...payoutForm, assignmentId: e.target.value })}>
                <option value="">Select assignment</option>
                {completedAssignments.map((a) => (
                  <option key={a.id} value={a.id}>
                    {a.accession ?? a.orderId.slice(0, 8)} · {a.modality ?? ''} · {fmt(a.completedAt)}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 140 }}>
              <Input label="Amount (₹)" type="number" value={payoutForm.amountInr} onChange={(e) => setPayoutForm({ ...payoutForm, amountInr: e.target.value })} />
            </div>
            <div style={{ flex: 1, minWidth: 180 }}>
              <Input label="Notes" value={payoutForm.notes} onChange={(e) => setPayoutForm({ ...payoutForm, notes: e.target.value })} />
            </div>
            <Button loading={busy === 'payout'} onClick={() => void createPayout()}>
              Create payout
            </Button>
          </Stack>
        </ContentPanel>
      </Can>

      <ContentPanel>
        <h3 style={{ marginTop: 0 }}>Teleradiology payouts</h3>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Assignment</TableHead>
              <TableHead>Amount</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Approved</TableHead>
              <TableHead>Paid</TableHead>
              <TableHead>Reference</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {payouts.length === 0 ? (
              <TableRow>
                <TableCell>No teleradiology payouts.</TableCell>
              </TableRow>
            ) : (
              payouts.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{assignments.find((a) => a.id === row.assignmentId)?.accession ?? row.assignmentId.slice(0, 8)}</TableCell>
                  <TableCell>₹{row.amountInr}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'PAID' ? 'success' : row.status === 'CANCELLED' ? 'neutral' : 'warning'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>{fmt(row.approvedAt)}</TableCell>
                  <TableCell>{fmt(row.paidAt)}</TableCell>
                  <TableCell>{row.paymentReference ?? '-'}</TableCell>
                  <TableCell>
                    <Can anyOf="radiology:manage:payout">
                      <Stack direction="row" gap={6} wrap>
                        {row.status === 'PENDING' ? (
                          <Button size="sm" variant="outline" onClick={() => { setPayRef(''); setPayTarget({ row, next: 'APPROVED' }); }}>
                            Approve
                          </Button>
                        ) : null}
                        {row.status === 'APPROVED' ? (
                          <Button size="sm" onClick={() => { setPayRef(''); setPayTarget({ row, next: 'PAID' }); }}>
                            Mark paid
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
        {payTarget ? (
          <Stack gap={8} style={{ marginTop: 12, border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
            <div style={{ fontSize: 13, fontWeight: 600 }}>Mark payout {statusLabel(payTarget.next)}</div>
            {payTarget.next === 'PAID' ? (
              <Input label="Payment reference" value={payRef} onChange={(e) => setPayRef(e.target.value)} />
            ) : null}
            <Stack direction="row" gap={8}>
              <Button size="sm" loading={busy === `pay-${payTarget.row.id}`} onClick={() => void updatePayout()}>
                Confirm
              </Button>
              <Button size="sm" variant="outline" onClick={() => setPayTarget(null)}>
                Cancel
              </Button>
            </Stack>
          </Stack>
        ) : null}
      </ContentPanel>
    </Stack>
  );
}

// ---------------------------------------------------------------------------
// PACS / DICOM / MWL connector status + validation + test
// ---------------------------------------------------------------------------
export function RadiologyConnectorPanel({
  apiFetch,
  onNotice,
}: {
  apiFetch: ApiFetch;
  onNotice: (notice: Notice) => void;
}) {
  const [status, setStatus] = useState<ConnectorStatus | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [form, setForm] = useState({ connectorType: 'PACS', aeTitle: '', host: '', port: '8042', pacsUrl: '' });
  const [result, setResult] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const data = await apiFetch<ConnectorStatus>('/radiology/connectors/status').catch(() => null);
      setStatus(data && typeof data === 'object' ? data : null);
    } catch (e) {
      setError(errorText(e, 'Failed to load connector status'));
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function validate() {
    setError(null);
    setResult(null);
    const port = Number(form.port);
    if (!form.aeTitle.trim() || !form.host.trim() || !Number.isInteger(port) || port < 1 || port > 65535) {
      setError('Enter AE title, host and a valid port.');
      return;
    }
    setBusy('validate');
    try {
      const res = await apiFetch<Record<string, unknown>>('/radiology/connectors/validate', {
        method: 'POST',
        body: JSON.stringify({
          connectorType: form.connectorType,
          aeTitle: form.aeTitle.trim(),
          host: form.host.trim(),
          port,
          pacsUrl: form.pacsUrl.trim() || undefined,
        }),
      });
      setResult(JSON.stringify(res, null, 2));
      onNotice({ tone: res.valid ? 'success' : 'warning', label: res.valid ? 'Connector configuration valid' : 'Connector configuration has issues' });
      await load();
    } catch (e) {
      setError(errorText(e, 'Failed to validate connector'));
    } finally {
      setBusy(null);
    }
  }

  async function test(type: string) {
    setError(null);
    setResult(null);
    setBusy(`test-${type}`);
    try {
      const res = await apiFetch<Record<string, unknown>>(`/radiology/connectors/${encodeURIComponent(type)}/test`, { method: 'POST' });
      setResult(JSON.stringify(res, null, 2));
      onNotice({ tone: 'success', label: `${type} connector test: ${String(res.status ?? 'OK')}` });
      await load();
    } catch (e) {
      setError(errorText(e, `Failed to test ${type} connector`));
    } finally {
      setBusy(null);
    }
  }

  const connectors = Array.isArray(status?.connectors) ? status?.connectors ?? [] : [];
  const checks = Array.isArray(status?.recentChecks) ? status?.recentChecks ?? [] : [];

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      <ContentPanel>
        <Stack direction="row" gap={8} align="center" wrap>
          <h3 style={{ margin: 0 }}>PACS / DICOM / MWL connector status</h3>
          <Badge variant={status?.mode === 'LIVE' ? 'success' : 'information'}>{status?.mode ?? 'SANDBOX'}</Badge>
          <Badge variant={status?.sandboxFallback ? 'information' : 'neutral'}>Sandbox fallback</Badge>
          <Badge variant="neutral">Active configs: {status?.activeConfigRecords ?? 0}</Badge>
          <Button size="sm" variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        </Stack>
        <div style={{ marginTop: 10 }}>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Connector</TableHead>
                <TableHead>Configured</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Issues</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {connectors.length === 0 ? (
                <TableRow>
                  <TableCell>No connector status available.</TableCell>
                </TableRow>
              ) : (
                connectors.map((connector) => (
                  <TableRow key={connector.type}>
                    <TableCell>
                      <strong>{connector.type}</strong>
                    </TableCell>
                    <TableCell>{connector.configured ? 'Yes' : 'No'}</TableCell>
                    <TableCell>
                      <Badge variant={connector.status === 'READY' ? 'success' : connector.status === 'WARNING' ? 'warning' : 'information'}>
                        {statusLabel(connector.status)}
                      </Badge>
                    </TableCell>
                    <TableCell>{(connector.issues ?? []).join(', ') || '-'}</TableCell>
                    <TableCell>
                      <Can anyOf="radiology:manage:connector">
                        <Button size="sm" variant="outline" loading={busy === `test-${connector.type}`} onClick={() => void test(connector.type)}>
                          Test connection
                        </Button>
                      </Can>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </div>
        {checks.length > 0 ? (
          <div style={{ marginTop: 12 }}>
            <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)', marginBottom: 6 }}>RECENT CONNECTOR CHECKS</div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Checked</TableHead>
                  <TableHead>Type</TableHead>
                  <TableHead>Mode</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Detail</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {checks.map((check) => (
                  <TableRow key={check.id}>
                    <TableCell>{fmt(check.checkedAt)}</TableCell>
                    <TableCell>{check.connectorType}</TableCell>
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

      <Can anyOf="radiology:manage:connector">
        <ContentPanel>
          <h3 style={{ marginTop: 0 }}>Validate connector configuration</h3>
          <Stack direction="row" gap={8} wrap align="flex-end">
            <div style={{ width: 120 }}>
              <Select label="Type" value={form.connectorType} onChange={(e) => setForm({ ...form, connectorType: e.target.value })}>
                {['PACS', 'MWL', 'DICOM'].map((value) => (
                  <option key={value} value={value}>
                    {value}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 130 }}>
              <Input label="AE title" value={form.aeTitle} onChange={(e) => setForm({ ...form, aeTitle: e.target.value })} />
            </div>
            <div style={{ width: 160 }}>
              <Input label="Host" value={form.host} onChange={(e) => setForm({ ...form, host: e.target.value })} />
            </div>
            <div style={{ width: 100 }}>
              <Input label="Port" type="number" value={form.port} onChange={(e) => setForm({ ...form, port: e.target.value })} />
            </div>
            <div style={{ flex: 1, minWidth: 200 }}>
              <Input label="PACS URL (optional)" value={form.pacsUrl} onChange={(e) => setForm({ ...form, pacsUrl: e.target.value })} />
            </div>
            <Button loading={busy === 'validate'} onClick={() => void validate()}>
              Validate
            </Button>
          </Stack>
          {result ? (
            <pre style={{ marginTop: 10, padding: 12, background: 'var(--sq-surface-alt)', borderRadius: 8, overflow: 'auto', fontSize: 12 }}>
              {result}
            </pre>
          ) : null}
        </ContentPanel>
      </Can>
    </Stack>
  );
}

// ---------------------------------------------------------------------------
// Closed-loop radiology critical findings
// ---------------------------------------------------------------------------
export function RadiologyCriticalPanel({
  apiFetch,
  onNotice,
}: {
  apiFetch: ApiFetch;
  onNotice: (notice: Notice) => void;
}) {
  const [rows, setRows] = useState<CriticalFindingRow[]>([]);
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [target, setTarget] = useState<CriticalFindingRow | null>(null);
  const [comms, setComms] = useState<CriticalFindingCommunication[]>([]);
  const [consultant, setConsultant] = useState<StaffOption[]>([]);
  const [form, setForm] = useState({ recipientType: 'CONSULTANT', channel: 'PHONE', status: 'NOTIFIED', recipientName: '', message: '', notes: '' });
  const [closeNote, setCloseNote] = useState('');

  const load = useCallback(async () => {
    try {
      const query = statusFilter === 'ALL' ? '' : `?status=${encodeURIComponent(statusFilter)}`;
      const data = await apiFetch<CriticalFindingRow[]>(`/radiology/critical-findings${query}`).catch(() => [] as CriticalFindingRow[]);
      setRows(Array.isArray(data) ? data : []);
      setError(null);
    } catch (e) {
      setError(errorText(e, 'Failed to load critical findings'));
    }
  }, [apiFetch, statusFilter]);

  useEffect(() => {
    void load();
  }, [load]);

  async function openTarget(row: CriticalFindingRow) {
    setTarget(row);
    setCloseNote(row.documentationNote ?? '');
    setForm({ recipientType: 'CONSULTANT', channel: 'PHONE', status: 'NOTIFIED', recipientName: '', message: '', notes: '' });
    setConsultant([]);
    try {
      const data = await apiFetch<CriticalFindingCommunication[]>(`/radiology/critical-findings/${row.id}/communications`);
      setComms(Array.isArray(data) ? data : []);
    } catch {
      setComms([]);
    }
  }

  async function refreshComms(id: string) {
    const data = await apiFetch<CriticalFindingCommunication[]>(`/radiology/critical-findings/${id}/communications`);
    setComms(Array.isArray(data) ? data : []);
  }

  async function addCommunication() {
    if (!target) return;
    setError(null);
    if (form.recipientType === 'CONSULTANT' && !form.recipientName.trim() && consultant.length === 0 && !target.treatingConsultantId) {
      setError('Select the treating consultant.');
      return;
    }
    setBusy('comm');
    try {
      const selected = consultant[0];
      await apiFetch(`/radiology/critical-findings/${target.id}/communications`, {
        method: 'POST',
        body: JSON.stringify({
          recipientType: form.recipientType,
          recipientId: selected?.id ?? undefined,
          recipientName: form.recipientName.trim() || selected?.displayName || undefined,
          channel: form.channel,
          status: form.status,
          message: form.message.trim() || undefined,
          notes: form.notes.trim() || undefined,
        }),
      });
      setForm({ recipientType: form.recipientType, channel: form.channel, status: 'NOTIFIED', recipientName: '', message: '', notes: '' });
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

  async function closeFinding() {
    if (!target) return;
    setError(null);
    if (!closeNote.trim()) {
      setError('Documentation note is required to close the loop.');
      return;
    }
    setBusy('close');
    try {
      await apiFetch(`/radiology/critical-findings/${target.id}/close`, {
        method: 'POST',
        body: JSON.stringify({ documentationNote: closeNote.trim() }),
      });
      onNotice({ tone: 'success', label: 'Critical finding loop closed' });
      await load();
      setTarget(null);
    } catch (e) {
      setError(errorText(e, 'Failed to close critical finding'));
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
              <TableHead>Severity</TableHead>
              <TableHead>Finding</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Escalation</TableHead>
              <TableHead>Consultant notified</TableHead>
              <TableHead>Patient informed</TableHead>
              <TableHead>Closed</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {rows.length === 0 ? (
              <TableRow>
                <TableCell>No critical findings.</TableCell>
              </TableRow>
            ) : (
              rows.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>
                    <Badge variant={row.severity === 'critical' ? 'critical' : 'warning'}>{statusLabel(row.severity)}</Badge>
                  </TableCell>
                  <TableCell>{row.finding}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'OPEN' ? 'critical' : 'success'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    L{row.escalationLevel} {row.escalationRole}
                  </TableCell>
                  <TableCell>{row.consultantNotifiedAt ? fmt(row.consultantNotifiedAt) : '-'}</TableCell>
                  <TableCell>{row.patientInformedAt ? fmt(row.patientInformedAt) : '-'}</TableCell>
                  <TableCell>{row.closedAt ? fmt(row.closedAt) : '-'}</TableCell>
                  <TableCell>
                    <Button size="sm" variant="outline" onClick={() => void openTarget(row)}>
                      Communication
                    </Button>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>

      {target ? (
        <ContentPanel>
          <h3 style={{ marginTop: 0 }}>Critical finding · {target.finding}</h3>
          <Stack gap={12}>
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
                      <TableCell>{statusLabel(comm.status)}</TableCell>
                      <TableCell>{comm.message ?? '-'}</TableCell>
                      <TableCell>{fmt(comm.attemptedAt)}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>

            <Can anyOf="radiology:communicate:critical">
              <Stack gap={10} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)' }}>DOCUMENT COMMUNICATION</div>
                <Stack direction="row" gap={8} wrap align="flex-end">
                  <div style={{ width: 150 }}>
                    <Select label="Recipient type" value={form.recipientType} onChange={(e) => setForm({ ...form, recipientType: e.target.value })}>
                      {['CONSULTANT', 'PATIENT', 'HOD', 'CMO', 'OTHER'].map((value) => (
                        <option key={value} value={value}>
                          {statusLabel(value)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 130 }}>
                    <Select label="Channel" value={form.channel} onChange={(e) => setForm({ ...form, channel: e.target.value })}>
                      {['PHONE', 'SMS', 'WHATSAPP', 'EMAIL', 'IN_APP', 'PORTAL'].map((value) => (
                        <option key={value} value={value}>
                          {value}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 150 }}>
                    <Select label="Status" value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
                      {['NOTIFIED', 'ACKNOWLEDGED', 'FAILED'].map((value) => (
                        <option key={value} value={value}>
                          {value}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ flex: 1, minWidth: 200 }}>
                    <Input label="Recipient name" value={form.recipientName} onChange={(e) => setForm({ ...form, recipientName: e.target.value })} />
                  </div>
                </Stack>
                {form.recipientType === 'CONSULTANT' ? (
                  <StaffPicker apiFetch={apiFetch} value={consultant} onChange={setConsultant} label="Search treating consultant" />
                ) : null}
                <Input label="Message" value={form.message} onChange={(e) => setForm({ ...form, message: e.target.value })} />
                <div>
                  <Button size="sm" loading={busy === 'comm'} onClick={() => void addCommunication()}>
                    Add communication
                  </Button>
                </div>
              </Stack>
            </Can>

            <Can anyOf="radiology:communicate:critical">
              <Stack gap={8} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10 }}>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--sq-fg-muted)' }}>CLOSE THE LOOP</div>
                <Textarea label="Documentation note" rows={2} value={closeNote} onChange={(e) => setCloseNote(e.target.value)} />
                <div>
                  <Button size="sm" loading={busy === 'close'} onClick={() => void closeFinding()}>
                    Close critical finding loop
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
