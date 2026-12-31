'use client';

import { statusLabel } from '@/lib/labels';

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
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
  Textarea,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { formatIndianDateTime } from '@/lib/format-inr';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface PatientSummary {
  id: string | null;
  mrn: string | null;
  firstName: string | null;
  lastName: string | null;
  preferredName: string | null;
  displayName?: string | null;
}

interface SelectedPatient {
  id: string;
  label: string;
}

function patientName(p: PatientSummary): string {
  if (p.displayName) return p.displayName;
  if (p.preferredName) return p.preferredName;
  return [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || 'Unnamed patient';
}

function PatientLookup({
  apiFetch,
  value,
  onSelect,
}: {
  apiFetch: ApiFetch;
  value: SelectedPatient | null;
  onSelect: (patient: SelectedPatient | null) => void;
}) {
  const [query, setQuery] = useState('');
  const [results, setResults] = useState<PatientSummary[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [searching, setSearching] = useState(false);

  async function search() {
    if (!query.trim()) return;
    setSearching(true);
    setError(null);
    try {
      const rows = await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(query.trim())}`);
      setResults(rows ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Patient search failed');
      setResults([]);
    } finally {
      setSearching(false);
    }
  }

  return (
    <Stack gap={6}>
      <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
        <div style={{ minWidth: 240 }}>
          <Input
            label={value ? 'Change patient' : 'Patient'}
            placeholder="Search by name or MRN"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === 'Enter') void search();
            }}
          />
        </div>
        <Button size="sm" variant="outline" loading={searching} onClick={() => void search()}>
          Search
        </Button>
        {value ? (
          <Button size="sm" variant="ghost" onClick={() => onSelect(null)}>
            Clear
          </Button>
        ) : null}
      </div>
      {value ? <StatusIndicator tone="success" label={`Selected: ${value.label}`} /> : null}
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {results.length > 0 ? (
        <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, maxHeight: 160, overflowY: 'auto' }}>
          {results.map((p) => {
            if (!p.id) return null;
            return (
              <button
                key={p.id}
                type="button"
                onClick={() => {
                  onSelect({ id: p.id as string, label: patientName(p) });
                  setResults([]);
                }}
                style={{
                  display: 'block',
                  width: '100%',
                  padding: '7px 10px',
                  textAlign: 'left',
                  border: 'none',
                  borderBottom: '1px solid var(--sq-border)',
                  background: 'transparent',
                  color: 'var(--sq-fg)',
                  fontSize: 13,
                  cursor: 'pointer',
                }}
              >
                {patientName(p)}
                {p.mrn ? <span style={{ color: 'var(--sq-fg-muted)' }}> · {p.mrn}</span> : null}
              </button>
            );
          })}
        </div>
      ) : null}
    </Stack>
  );
}

interface VisitorPass {
  id: string;
  patientId: string;
  visitId: string | null;
  passNumber: string;
  visitorName: string;
  relation: string;
  phone: string | null;
  purpose: string | null;
  hostName: string | null;
  qrToken: string;
  status: string;
  validUntil: string | null;
  issuedAt?: string | null;
  createdAt: string | null;
}

function VisitorPassesPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [patient, setPatient] = useState<SelectedPatient | null>(null);
  const [passes, setPasses] = useState<VisitorPass[]>([]);
  const [statusFilter, setStatusFilter] = useState('all');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [form, setForm] = useState({
    visitorName: '',
    relation: 'attendant',
    phone: '',
    idReference: '',
    purpose: '',
    hostName: '',
    validMinutes: '480',
  });

  const load = useCallback(async () => {
    setError(null);
    try {
      const query = statusFilter === 'all' ? '' : `?status=${encodeURIComponent(statusFilter)}`;
      const rows = await apiFetch<VisitorPass[]>(`/frontoffice/visitor-passes${query}`);
      setPasses(rows ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load visitor passes');
    }
  }, [apiFetch, statusFilter]);

  useEffect(() => {
    void load();
  }, [load]);

  async function issue() {
    if (!patient) {
      setError('Select a patient first');
      return;
    }
    if (!form.visitorName.trim()) {
      setError('Visitor name is required');
      return;
    }
    setBusy('issue');
    setError(null);
    try {
      const minutes = Number(form.validMinutes);
      await apiFetch<VisitorPass>('/frontoffice/visitor-passes', {
        method: 'POST',
        body: JSON.stringify({
          patientId: patient.id,
          visitorName: form.visitorName.trim(),
          relation: form.relation,
          phone: form.phone.trim() || undefined,
          idReference: form.idReference.trim() || undefined,
          purpose: form.purpose.trim() || undefined,
          hostName: form.hostName.trim() || undefined,
          validMinutes: Number.isFinite(minutes) && minutes > 0 ? minutes : undefined,
        }),
      });
      setForm({ ...form, visitorName: '', phone: '', idReference: '', purpose: '', hostName: '' });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to issue visitor pass');
    } finally {
      setBusy(null);
    }
  }

  async function act(pass: VisitorPass, action: 'return' | 'revoke') {
    setBusy(`${action}:${pass.id}`);
    setError(null);
    try {
      await apiFetch<VisitorPass>(`/frontoffice/visitor-passes/${pass.id}/${action}`, {
        method: 'PATCH',
        body: action === 'revoke' ? JSON.stringify({ reason: 'Revoked at reception' }) : undefined,
      });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to ${action} pass`);
    } finally {
      setBusy(null);
    }
  }

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      <PatientLookup apiFetch={apiFetch} value={patient} onSelect={setPatient} />
      <Can anyOf="frontoffice:write:frontoffice">
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
          <div style={{ width: 170 }}>
            <Input
              label="Visitor name"
              value={form.visitorName}
              onChange={(e) => setForm({ ...form, visitorName: e.target.value })}
            />
          </div>
          <div style={{ width: 130 }}>
            <Select label="Relation" value={form.relation} onChange={(e) => setForm({ ...form, relation: e.target.value })}>
              <option value="attendant">Attendant</option>
              <option value="visitor">Visitor</option>
              <option value="caregiver">Caregiver</option>
            </Select>
          </div>
          <div style={{ width: 140 }}>
            <Input label="Phone" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
          </div>
          <div style={{ width: 150 }}>
            <Input
              label="ID reference"
              value={form.idReference}
              onChange={(e) => setForm({ ...form, idReference: e.target.value })}
            />
          </div>
          <div style={{ width: 160 }}>
            <Input label="Purpose" value={form.purpose} onChange={(e) => setForm({ ...form, purpose: e.target.value })} />
          </div>
          <div style={{ width: 140 }}>
            <Input label="Host" value={form.hostName} onChange={(e) => setForm({ ...form, hostName: e.target.value })} />
          </div>
          <div style={{ width: 110 }}>
            <Input
              label="Valid (min)"
              type="number"
              min="15"
              value={form.validMinutes}
              onChange={(e) => setForm({ ...form, validMinutes: e.target.value })}
            />
          </div>
          <Button loading={busy === 'issue'} onClick={() => void issue()}>
            Issue pass
          </Button>
        </div>
      </Can>
      <div style={{ display: 'flex', alignItems: 'flex-end', gap: 12 }}>
        <div style={{ width: 170 }}>
          <Select label="Status" value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
            <option value="all">All</option>
            <option value="active">Active</option>
            <option value="returned">Returned</option>
            <option value="revoked">Revoked</option>
            <option value="expired">Expired</option>
          </Select>
        </div>
        <Button size="sm" variant="outline" onClick={() => void load()}>
          Refresh
        </Button>
      </div>
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>Pass</TableHead>
            <TableHead>Visitor</TableHead>
            <TableHead>Purpose / host</TableHead>
            <TableHead>Status</TableHead>
            <TableHead>Valid until</TableHead>
            <TableHead>QR token</TableHead>
            <TableHead>Actions</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {passes.length === 0 ? (
            <TableRow>
              <TableCell>No visitor passes issued.</TableCell>
            </TableRow>
          ) : (
            passes.map((pass) => (
              <TableRow key={pass.id}>
                <TableCell>{pass.passNumber}</TableCell>
                <TableCell>
                  {pass.visitorName} ({pass.relation})
                </TableCell>
                <TableCell>
                  {[pass.purpose, pass.hostName].filter(Boolean).join(' / ') || '-'}
                </TableCell>
                <TableCell>
                  <Badge variant={pass.status === 'active' ? 'success' : pass.status === 'revoked' ? 'critical' : 'neutral'}>
                    {statusLabel(pass.status)}
                  </Badge>
                </TableCell>
                <TableCell>{pass.validUntil ? formatIndianDateTime(pass.validUntil) : '-'}</TableCell>
                <TableCell>
                  <code style={{ fontSize: 11 }}>{pass.qrToken.slice(0, 8)}</code>
                </TableCell>
                <TableCell>
                  {pass.status === 'active' ? (
                    <Can anyOf="frontoffice:write:frontoffice">
                      <div style={{ display: 'flex', gap: 6 }}>
                        <Button
                          size="sm"
                          variant="outline"
                          loading={busy === `return:${pass.id}`}
                          onClick={() => void act(pass, 'return')}
                        >
                          Return
                        </Button>
                        <Button
                          size="sm"
                          variant="ghost"
                          loading={busy === `revoke:${pass.id}`}
                          onClick={() => void act(pass, 'revoke')}
                        >
                          Revoke
                        </Button>
                      </div>
                    </Can>
                  ) : null}
                </TableCell>
              </TableRow>
            ))
          )}
        </TableBody>
      </Table>
    </Stack>
  );
}

interface DocumentRow {
  id: string;
  patientId: string;
  name: string;
  category: string;
  documentType: string | null;
  captureSource: string | null;
  ocrStatus: string;
  ocrText: string | null;
  ocrConfidence: number | null;
  ocrLanguage: string | null;
  verified: boolean;
  createdAt: string | null;
}

interface DocumentQueue {
  total: number;
  pendingOcr: number;
  failedOcr: number;
  unverified: number;
  documents: DocumentRow[];
}

function DocumentsPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [patient, setPatient] = useState<SelectedPatient | null>(null);
  const [queue, setQueue] = useState<DocumentQueue | null>(null);
  const [ocrFilter, setOcrFilter] = useState('all');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [file, setFile] = useState<File | null>(null);
  const [uploadForm, setUploadForm] = useState({
    name: '',
    category: 'id',
    documentType: 'id_proof',
    captureSource: 'reception-scan',
  });
  const [ocrTarget, setOcrTarget] = useState<DocumentRow | null>(null);
  const [ocrForm, setOcrForm] = useState({ ocrStatus: 'COMPLETED', ocrText: '', ocrConfidence: '95', ocrLanguage: 'en' });

  const load = useCallback(async () => {
    setError(null);
    try {
      const params = new URLSearchParams();
      if (patient?.id) params.set('patientId', patient.id);
      if (ocrFilter !== 'all') params.set('ocrStatus', ocrFilter);
      const qs = params.toString();
      const data = await apiFetch<DocumentQueue>(`/frontoffice/documents${qs ? `?${qs}` : ''}`);
      setQueue(data);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load document queue');
    }
  }, [apiFetch, patient, ocrFilter]);

  useEffect(() => {
    void load();
  }, [load]);

  async function upload() {
    if (!patient) {
      setError('Select a patient first');
      return;
    }
    if (!file) {
      setError('Choose a file to capture');
      return;
    }
    setBusy('upload');
    setError(null);
    try {
      const body = new FormData();
      body.append('file', file);
      body.append('name', uploadForm.name.trim() || file.name);
      body.append('category', uploadForm.category);
      body.append('documentType', uploadForm.documentType);
      body.append('captureSource', uploadForm.captureSource);
      await apiFetch<DocumentRow>(`/patients/${patient.id}/documents`, { method: 'POST', body });
      setFile(null);
      setUploadForm({ ...uploadForm, name: '' });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Document upload failed');
    } finally {
      setBusy(null);
    }
  }

  async function requestOcr(doc: DocumentRow) {
    setBusy(`ocr-request:${doc.id}`);
    setError(null);
    try {
      await apiFetch<DocumentRow>(`/frontoffice/documents/${doc.id}/ocr/request`, { method: 'POST' });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to request OCR');
    } finally {
      setBusy(null);
    }
  }

  async function saveOcr() {
    if (!ocrTarget) return;
    setBusy(`ocr-save:${ocrTarget.id}`);
    setError(null);
    try {
      const confidence = Number(ocrForm.ocrConfidence);
      await apiFetch<DocumentRow>(`/frontoffice/documents/${ocrTarget.id}/ocr`, {
        method: 'PATCH',
        body: JSON.stringify({
          ocrStatus: ocrForm.ocrStatus,
          ocrText: ocrForm.ocrText,
          ocrConfidence: Number.isFinite(confidence) ? confidence : undefined,
          ocrLanguage: ocrForm.ocrLanguage.trim() || undefined,
        }),
      });
      setOcrTarget(null);
      setOcrForm({ ocrStatus: 'COMPLETED', ocrText: '', ocrConfidence: '95', ocrLanguage: 'en' });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save OCR metadata');
    } finally {
      setBusy(null);
    }
  }

  async function verify(doc: DocumentRow) {
    setBusy(`verify:${doc.id}`);
    setError(null);
    try {
      await apiFetch<DocumentRow>(`/frontoffice/documents/${doc.id}/verify`, { method: 'POST' });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to verify document');
    } finally {
      setBusy(null);
    }
  }

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      <PatientLookup apiFetch={apiFetch} value={patient} onSelect={setPatient} />
      <Can anyOf="frontoffice:write:frontoffice">
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
          <input
            type="file"
            accept="application/pdf,image/jpeg,image/png,image/webp"
            onChange={(e) => setFile(e.target.files?.[0] ?? null)}
          />
          <div style={{ width: 180 }}>
            <Input
              label="Document name"
              value={uploadForm.name}
              onChange={(e) => setUploadForm({ ...uploadForm, name: e.target.value })}
            />
          </div>
          <div style={{ width: 140 }}>
            <Select
              label="Category"
              value={uploadForm.category}
              onChange={(e) => setUploadForm({ ...uploadForm, category: e.target.value })}
            >
              <option value="id">ID proof</option>
              <option value="insurance">Insurance</option>
              <option value="report">Report</option>
              <option value="prescription">Prescription</option>
              <option value="referral">Referral</option>
              <option value="other">Other</option>
            </Select>
          </div>
          <div style={{ width: 150 }}>
            <Select
              label="Document type"
              value={uploadForm.documentType}
              onChange={(e) => setUploadForm({ ...uploadForm, documentType: e.target.value })}
            >
              <option value="id_proof">ID proof</option>
              <option value="insurance_card">Insurance card</option>
              <option value="referral_letter">Referral letter</option>
              <option value="lab_report">Lab report</option>
              <option value="consent_form">Consent form</option>
            </Select>
          </div>
          <div style={{ width: 140 }}>
            <Select
              label="Capture source"
              value={uploadForm.captureSource}
              onChange={(e) => setUploadForm({ ...uploadForm, captureSource: e.target.value })}
            >
              <option value="reception-scan">Reception scan</option>
              <option value="mobile-photo">Mobile photo</option>
              <option value="kiosk">Kiosk</option>
              <option value="patient-portal">Patient portal</option>
            </Select>
          </div>
          <Button loading={busy === 'upload'} onClick={() => void upload()}>
            Capture document
          </Button>
        </div>
      </Can>
      <div style={{ display: 'flex', alignItems: 'flex-end', gap: 12, flexWrap: 'wrap' }}>
        <div style={{ width: 180 }}>
          <Select label="OCR status" value={ocrFilter} onChange={(e) => setOcrFilter(e.target.value)}>
            <option value="all">All</option>
            <option value="NOT_REQUESTED">Not requested</option>
            <option value="PENDING">Pending</option>
            <option value="COMPLETED">Completed</option>
            <option value="FAILED">Failed</option>
          </Select>
        </div>
        <Button size="sm" variant="outline" onClick={() => void load()}>
          Refresh
        </Button>
        {queue ? (
          <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
            {queue.total} documents · {queue.pendingOcr} OCR pending · {queue.failedOcr} failed · {queue.unverified} unverified
          </span>
        ) : null}
      </div>
      {ocrTarget ? (
        <ContentPanel>
          <Stack gap={8}>
            <strong style={{ fontSize: 14 }}>Record OCR result: {ocrTarget.name}</strong>
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
              <div style={{ width: 160 }}>
                <Select label="OCR status" value={ocrForm.ocrStatus} onChange={(e) => setOcrForm({ ...ocrForm, ocrStatus: e.target.value })}>
                  <option value="PENDING">Pending</option>
                  <option value="COMPLETED">Completed</option>
                  <option value="FAILED">Failed</option>
                </Select>
              </div>
              <div style={{ width: 120 }}>
                <Input
                  label="Confidence %"
                  type="number"
                  min="0"
                  max="100"
                  value={ocrForm.ocrConfidence}
                  onChange={(e) => setOcrForm({ ...ocrForm, ocrConfidence: e.target.value })}
                />
              </div>
              <div style={{ width: 100 }}>
                <Input
                  label="Language"
                  value={ocrForm.ocrLanguage}
                  onChange={(e) => setOcrForm({ ...ocrForm, ocrLanguage: e.target.value })}
                />
              </div>
            </div>
            <Textarea
              label="OCR text"
              rows={4}
              value={ocrForm.ocrText}
              onChange={(e) => setOcrForm({ ...ocrForm, ocrText: e.target.value })}
            />
            <div style={{ display: 'flex', gap: 8 }}>
              <Button loading={busy === `ocr-save:${ocrTarget.id}`} onClick={() => void saveOcr()}>
                Save OCR result
              </Button>
              <Button variant="outline" onClick={() => setOcrTarget(null)}>
                Cancel
              </Button>
            </div>
          </Stack>
        </ContentPanel>
      ) : null}
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>Document</TableHead>
            <TableHead>Type / source</TableHead>
            <TableHead>OCR</TableHead>
            <TableHead>Verified</TableHead>
            <TableHead>Actions</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {!queue || queue.documents.length === 0 ? (
            <TableRow>
              <TableCell>No documents captured yet.</TableCell>
            </TableRow>
          ) : (
            queue.documents.map((doc) => (
              <TableRow key={doc.id}>
                <TableCell>
                  {doc.name}
                  <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{doc.category}</div>
                </TableCell>
                <TableCell>
                  {doc.documentType ?? '-'} / {doc.captureSource ?? '-'}
                </TableCell>
                <TableCell>
                  <Badge
                    variant={
                      doc.ocrStatus === 'COMPLETED'
                        ? 'success'
                        : doc.ocrStatus === 'FAILED'
                          ? 'critical'
                          : doc.ocrStatus === 'PENDING'
                            ? 'warning'
                            : 'neutral'
                    }
                  >
                    {doc.ocrStatus}
                  </Badge>
                  {doc.ocrConfidence != null ? (
                    <span style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}> · {doc.ocrConfidence}%</span>
                  ) : null}
                </TableCell>
                <TableCell>
                  <Badge variant={doc.verified ? 'success' : 'neutral'}>{doc.verified ? 'verified' : 'unverified'}</Badge>
                </TableCell>
                <TableCell>
                  <Can anyOf="frontoffice:write:frontoffice">
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <Button
                        size="sm"
                        variant="outline"
                        loading={busy === `ocr-request:${doc.id}`}
                        onClick={() => void requestOcr(doc)}
                      >
                        Request OCR
                      </Button>
                      <Button
                        size="sm"
                        variant="outline"
                        onClick={() => {
                          setOcrTarget(doc);
                          setOcrForm({
                            ocrStatus: doc.ocrStatus === 'NOT_REQUESTED' ? 'COMPLETED' : doc.ocrStatus,
                            ocrText: doc.ocrText ?? '',
                            ocrConfidence: doc.ocrConfidence != null ? String(doc.ocrConfidence) : '95',
                            ocrLanguage: doc.ocrLanguage ?? 'en',
                          });
                        }}
                      >
                        Record OCR
                      </Button>
                      {!doc.verified ? (
                        <Button
                          size="sm"
                          loading={busy === `verify:${doc.id}`}
                          onClick={() => void verify(doc)}
                        >
                          Verify
                        </Button>
                      ) : null}
                    </div>
                  </Can>
                </TableCell>
              </TableRow>
            ))
          )}
        </TableBody>
      </Table>
    </Stack>
  );
}

interface AbhaLink {
  id: string;
  patientId: string;
  abhaNumber: string | null;
  abhaAddress: string | null;
  displayName: string | null;
  status: string;
  mode: string;
  verifiedAt: string | null;
}

interface AbhaVerifyResult {
  verified: boolean;
  mode: string;
  abhaNumber: string | null;
  abhaAddress: string | null;
  displayName: string | null;
  message: string;
}

function AbhaPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [patient, setPatient] = useState<SelectedPatient | null>(null);
  const [abhaNumber, setAbhaNumber] = useState('');
  const [abhaAddress, setAbhaAddress] = useState('');
  const [otp, setOtp] = useState('');
  const [links, setLinks] = useState<AbhaLink[]>([]);
  const [verification, setVerification] = useState<AbhaVerifyResult | null>(null);
  const [gatewayStatus, setGatewayStatus] = useState<Record<string, unknown> | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const loadLinks = useCallback(async () => {
    setError(null);
    try {
      const query = patient?.id ? `?patientId=${encodeURIComponent(patient.id)}` : '';
      const rows = await apiFetch<AbhaLink[]>(`/abdm/abha/links${query}`);
      setLinks(rows ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load ABHA links');
    }
  }, [apiFetch, patient]);

  useEffect(() => {
    void loadLinks();
  }, [loadLinks]);

  useEffect(() => {
    void apiFetch<Record<string, unknown>>('/abdm/status')
      .then((s) => setGatewayStatus(s))
      .catch(() => setGatewayStatus(null));
  }, [apiFetch]);

  async function verify() {
    if (!abhaNumber.trim() && !abhaAddress.trim()) {
      setError('Enter an ABHA number or ABHA address');
      return;
    }
    setBusy('verify');
    setError(null);
    setVerification(null);
    try {
      const result = await apiFetch<AbhaVerifyResult>('/abdm/abha/verify', {
        method: 'POST',
        body: JSON.stringify({
          abhaNumber: abhaNumber.trim() || undefined,
          abhaAddress: abhaAddress.trim() || undefined,
          patientId: patient?.id,
        }),
      });
      setVerification(result);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'ABHA verification failed');
    } finally {
      setBusy(null);
    }
  }

  async function link() {
    if (!patient) {
      setError('Select a patient first');
      return;
    }
    if (!abhaNumber.trim() && !abhaAddress.trim()) {
      setError('Enter an ABHA number or ABHA address');
      return;
    }
    setBusy('link');
    setError(null);
    try {
      await apiFetch<AbhaLink>('/abdm/abha/link', {
        method: 'POST',
        body: JSON.stringify({
          patientId: patient.id,
          abhaNumber: abhaNumber.trim() || undefined,
          abhaAddress: abhaAddress.trim() || undefined,
          otp: otp.trim() || undefined,
        }),
      });
      await loadLinks();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'ABHA linking failed');
    } finally {
      setBusy(null);
    }
  }

  const rawMode = gatewayStatus?.mode;
  const mode = typeof rawMode === 'string' ? rawMode : null;

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {mode ? <StatusIndicator tone="information" label={`ABDM gateway mode: ${mode}`} /> : null}
      <PatientLookup apiFetch={apiFetch} value={patient} onSelect={setPatient} />
      <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
        <div style={{ width: 200 }}>
          <Input
            label="ABHA number"
            placeholder="12-3456-7890-1234"
            value={abhaNumber}
            onChange={(e) => setAbhaNumber(e.target.value)}
          />
        </div>
        <div style={{ width: 200 }}>
          <Input
            label="ABHA address"
            placeholder="name@abdm"
            value={abhaAddress}
            onChange={(e) => setAbhaAddress(e.target.value)}
          />
        </div>
        <div style={{ width: 110 }}>
          <Input label="OTP (live)" value={otp} onChange={(e) => setOtp(e.target.value)} />
        </div>
        <Can anyOf="abdm:write:abdm">
          <Button variant="outline" loading={busy === 'verify'} onClick={() => void verify()}>
            Verify ABHA
          </Button>
          <Button loading={busy === 'link'} onClick={() => void link()}>
            Link ABHA
          </Button>
        </Can>
      </div>
      {verification ? (
        <StatusIndicator
          tone={verification.verified ? 'success' : 'critical'}
          label={`${verification.verified ? 'Verified' : 'Not verified'} (${verification.mode})${verification.displayName ? ` · ${verification.displayName}` : ''}: ${verification.message}`}
        />
      ) : null}
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>Patient</TableHead>
            <TableHead>ABHA number</TableHead>
            <TableHead>ABHA address</TableHead>
            <TableHead>Status</TableHead>
            <TableHead>Mode</TableHead>
            <TableHead>Verified at</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {links.length === 0 ? (
            <TableRow>
              <TableCell>No ABHA links for this selection.</TableCell>
            </TableRow>
          ) : (
            links.map((link) => (
              <TableRow key={link.id}>
                <TableCell>{link.displayName ?? link.patientId.slice(0, 8)}</TableCell>
                <TableCell>{link.abhaNumber ?? '-'}</TableCell>
                <TableCell>{link.abhaAddress ?? '-'}</TableCell>
                <TableCell>
                  <Badge variant={link.status === 'LINKED' ? 'success' : 'neutral'}>{statusLabel(link.status)}</Badge>
                </TableCell>
                <TableCell>{link.mode}</TableCell>
                <TableCell>{link.verifiedAt ? formatIndianDateTime(link.verifiedAt) : '-'}</TableCell>
              </TableRow>
            ))
          )}
        </TableBody>
      </Table>
    </Stack>
  );
}

interface BirthRow {
  id: string;
  motherPatientId: string;
  registrationNumber: string;
  babySex: string;
  birthAt: string;
  weightGrams: number | null;
  deliveryType: string | null;
  informant: string | null;
}

interface DeathRow {
  id: string;
  patientId: string;
  registrationNumber: string;
  deathAt: string;
  immediateCause: string;
  antecedentCause: string | null;
  manner: string | null;
  informant: string | null;
}

function StatutoryPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [kind, setKind] = useState<'birth' | 'death'>('birth');
  const [patient, setPatient] = useState<SelectedPatient | null>(null);
  const [births, setBirths] = useState<BirthRow[]>([]);
  const [deaths, setDeaths] = useState<DeathRow[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [birthForm, setBirthForm] = useState({
    registrationNumber: '',
    babySex: 'male',
    birthAt: '',
    weightGrams: '',
    deliveryType: 'normal',
    informant: '',
  });
  const [deathForm, setDeathForm] = useState({
    registrationNumber: '',
    deathAt: '',
    immediateCause: '',
    antecedentCause: '',
    manner: 'natural',
    informant: '',
  });

  const load = useCallback(async () => {
    setError(null);
    try {
      const [b, d] = await Promise.all([
        apiFetch<BirthRow[]>('/statutory/births'),
        apiFetch<DeathRow[]>('/statutory/deaths'),
      ]);
      setBirths(b ?? []);
      setDeaths(d ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load statutory registers');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function submitBirth() {
    if (!patient) {
      setError('Select the mother patient first');
      return;
    }
    setBusy(true);
    setError(null);
    setMessage(null);
    try {
      const weight = Number(birthForm.weightGrams);
      await apiFetch<BirthRow>('/statutory/births', {
        method: 'POST',
        body: JSON.stringify({
          motherPatientId: patient.id,
          registrationNumber: birthForm.registrationNumber.trim() || undefined,
          babySex: birthForm.babySex,
          birthAt: birthForm.birthAt ? new Date(birthForm.birthAt).toISOString() : undefined,
          weightGrams: Number.isFinite(weight) && birthForm.weightGrams ? weight : undefined,
          deliveryType: birthForm.deliveryType,
          informant: birthForm.informant.trim() || undefined,
        }),
      });
      setMessage('Birth registered.');
      setBirthForm({ ...birthForm, registrationNumber: '', weightGrams: '', informant: '' });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Birth registration failed');
    } finally {
      setBusy(false);
    }
  }

  async function submitDeath() {
    if (!patient) {
      setError('Select the patient first');
      return;
    }
    if (!deathForm.immediateCause.trim()) {
      setError('Immediate cause of death is required');
      return;
    }
    setBusy(true);
    setError(null);
    setMessage(null);
    try {
      await apiFetch<DeathRow>('/statutory/deaths', {
        method: 'POST',
        body: JSON.stringify({
          patientId: patient.id,
          registrationNumber: deathForm.registrationNumber.trim() || undefined,
          deathAt: deathForm.deathAt ? new Date(deathForm.deathAt).toISOString() : undefined,
          immediateCause: deathForm.immediateCause.trim(),
          antecedentCause: deathForm.antecedentCause.trim() || undefined,
          manner: deathForm.manner,
          informant: deathForm.informant.trim() || undefined,
        }),
      });
      setMessage('Death registered.');
      setDeathForm({ ...deathForm, registrationNumber: '', immediateCause: '', antecedentCause: '', informant: '' });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Death registration failed');
    } finally {
      setBusy(false);
    }
  }

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {message ? <StatusIndicator tone="success" label={message} /> : null}
      <Tabs value={kind} onValueChange={(value) => setKind(value === 'death' ? 'death' : 'birth')}>
        <TabsList>
          <TabsTrigger value="birth">Birth registration</TabsTrigger>
          <TabsTrigger value="death">Death registration</TabsTrigger>
        </TabsList>
        <TabsContent value="birth">
          <Stack gap={12}>
            <PatientLookup apiFetch={apiFetch} value={patient} onSelect={setPatient} />
            <Can anyOf="qms:write:qms">
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                <div style={{ width: 160 }}>
                  <Input
                    label="Registration no."
                    value={birthForm.registrationNumber}
                    onChange={(e) => setBirthForm({ ...birthForm, registrationNumber: e.target.value })}
                  />
                </div>
                <div style={{ width: 120 }}>
                  <Select
                    label="Baby sex"
                    value={birthForm.babySex}
                    onChange={(e) => setBirthForm({ ...birthForm, babySex: e.target.value })}
                  >
                    <option value="male">Male</option>
                    <option value="female">Female</option>
                    <option value="other">Other</option>
                  </Select>
                </div>
                <div style={{ width: 200 }}>
                  <Input
                    label="Birth time"
                    type="datetime-local"
                    value={birthForm.birthAt}
                    onChange={(e) => setBirthForm({ ...birthForm, birthAt: e.target.value })}
                  />
                </div>
                <div style={{ width: 110 }}>
                  <Input
                    label="Weight (g)"
                    type="number"
                    value={birthForm.weightGrams}
                    onChange={(e) => setBirthForm({ ...birthForm, weightGrams: e.target.value })}
                  />
                </div>
                <div style={{ width: 130 }}>
                  <Select
                    label="Delivery"
                    value={birthForm.deliveryType}
                    onChange={(e) => setBirthForm({ ...birthForm, deliveryType: e.target.value })}
                  >
                    <option value="normal">Normal</option>
                    <option value="cesarean">Cesarean</option>
                    <option value="assisted">Assisted</option>
                  </Select>
                </div>
                <div style={{ width: 160 }}>
                  <Input
                    label="Informant"
                    value={birthForm.informant}
                    onChange={(e) => setBirthForm({ ...birthForm, informant: e.target.value })}
                  />
                </div>
                <Button loading={busy} onClick={() => void submitBirth()}>
                  Register birth
                </Button>
              </div>
            </Can>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Registration</TableHead>
                  <TableHead>Mother</TableHead>
                  <TableHead>Baby sex</TableHead>
                  <TableHead>Birth time</TableHead>
                  <TableHead>Weight</TableHead>
                  <TableHead>Delivery</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {births.length === 0 ? (
                  <TableRow>
                    <TableCell>No births registered.</TableCell>
                  </TableRow>
                ) : (
                  births.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.registrationNumber}</TableCell>
                      <TableCell>{row.motherPatientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.babySex}</TableCell>
                      <TableCell>{formatIndianDateTime(row.birthAt)}</TableCell>
                      <TableCell>{row.weightGrams ?? '-'}</TableCell>
                      <TableCell>{row.deliveryType ?? '-'}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </Stack>
        </TabsContent>
        <TabsContent value="death">
          <Stack gap={12}>
            <PatientLookup apiFetch={apiFetch} value={patient} onSelect={setPatient} />
            <Can anyOf="qms:write:qms">
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                <div style={{ width: 160 }}>
                  <Input
                    label="Registration no."
                    value={deathForm.registrationNumber}
                    onChange={(e) => setDeathForm({ ...deathForm, registrationNumber: e.target.value })}
                  />
                </div>
                <div style={{ width: 200 }}>
                  <Input
                    label="Death time"
                    type="datetime-local"
                    value={deathForm.deathAt}
                    onChange={(e) => setDeathForm({ ...deathForm, deathAt: e.target.value })}
                  />
                </div>
                <div style={{ width: 200 }}>
                  <Input
                    label="Immediate cause"
                    value={deathForm.immediateCause}
                    onChange={(e) => setDeathForm({ ...deathForm, immediateCause: e.target.value })}
                  />
                </div>
                <div style={{ width: 180 }}>
                  <Input
                    label="Antecedent cause"
                    value={deathForm.antecedentCause}
                    onChange={(e) => setDeathForm({ ...deathForm, antecedentCause: e.target.value })}
                  />
                </div>
                <div style={{ width: 130 }}>
                  <Select
                    label="Manner"
                    value={deathForm.manner}
                    onChange={(e) => setDeathForm({ ...deathForm, manner: e.target.value })}
                  >
                    <option value="natural">Natural</option>
                    <option value="accident">Accident</option>
                    <option value="suicide">Suicide</option>
                    <option value="homicide">Homicide</option>
                    <option value="undetermined">Undetermined</option>
                  </Select>
                </div>
                <div style={{ width: 150 }}>
                  <Input
                    label="Informant"
                    value={deathForm.informant}
                    onChange={(e) => setDeathForm({ ...deathForm, informant: e.target.value })}
                  />
                </div>
                <Button loading={busy} onClick={() => void submitDeath()}>
                  Register death
                </Button>
              </div>
            </Can>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Registration</TableHead>
                  <TableHead>Patient</TableHead>
                  <TableHead>Death time</TableHead>
                  <TableHead>Immediate cause</TableHead>
                  <TableHead>Manner</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {deaths.length === 0 ? (
                  <TableRow>
                    <TableCell>No deaths registered.</TableCell>
                  </TableRow>
                ) : (
                  deaths.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.registrationNumber}</TableCell>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{formatIndianDateTime(row.deathAt)}</TableCell>
                      <TableCell>{row.immediateCause}</TableCell>
                      <TableCell>{row.manner ?? '-'}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </Stack>
        </TabsContent>
      </Tabs>
    </Stack>
  );
}

export function FrontOfficeDepth({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState('visitor');
  return (
    <ContentPanel>
      <Stack gap={12}>
        <div>
          <h2 style={{ margin: 0, fontSize: 16 }}>Front-office depth</h2>
          <p style={{ margin: '4px 0 0', fontSize: 13, color: 'var(--sq-fg-muted)' }}>
            Visitor passes, document capture/OCR metadata, ABHA verification/linking and statutory birth/death registration.
          </p>
        </div>
        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="visitor">Visitor passes</TabsTrigger>
            <TabsTrigger value="documents">Documents &amp; OCR</TabsTrigger>
            <TabsTrigger value="abha">ABHA</TabsTrigger>
            <TabsTrigger value="statutory">Birth / Death</TabsTrigger>
          </TabsList>
          <TabsContent value="visitor">
            <VisitorPassesPanel apiFetch={apiFetch} />
          </TabsContent>
          <TabsContent value="documents">
            <DocumentsPanel apiFetch={apiFetch} />
          </TabsContent>
          <TabsContent value="abha">
            <AbhaPanel apiFetch={apiFetch} />
          </TabsContent>
          <TabsContent value="statutory">
            <StatutoryPanel apiFetch={apiFetch} />
          </TabsContent>
        </Tabs>
      </Stack>
    </ContentPanel>
  );
}
