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
import { PatientPicker, type PatientOption } from '@/components/patient-picker';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
type Row = Record<string, unknown>;

interface GrievanceRow {
  id: string;
  patientId: string;
  patientName: string | null;
  grievanceNumber: string;
  category: string;
  subject: string;
  severity: string;
  status: string;
  slaHours: number;
  slaDueAt: string | null;
  overdue: boolean;
  escalationReason: string | null;
  resolution: string | null;
  createdAt: string | null;
}
interface RecordsRow {
  id: string;
  patientId: string;
  patientName: string | null;
  requestNumber: string;
  recordsRequested: string;
  deliveryMode: string;
  feeInr: number;
  paymentStatus: string;
  status: string;
  dueAt: string | null;
  rejectionReason: string | null;
  notes: string | null;
}
interface DpdpRow {
  id: string;
  patientId: string;
  patientName: string | null;
  requestType: string;
  details: string;
  status: string;
  response: string | null;
  dueAt: string | null;
  overdue: boolean;
}
interface PassRow {
  id: string;
  patientId: string;
  patientName: string | null;
  passNumber: string;
  visitorName: string;
  relation: string;
  qrToken: string;
  status: string;
  validUntil: string | null;
}
interface MovementRow {
  id: string;
  passNumber: string | null;
  patientName: string | null;
  gate: string;
  direction: string;
  result: string;
  reason: string | null;
  scannedAt: string | null;
}
interface ScanResult {
  allowed: boolean;
  result: string;
  reason: string | null;
  passNumber: string | null;
  visitorName: string | null;
  patientName: string | null;
  direction: string;
  gate: string;
  scannedAt: string | null;
}

function fmt(value: string | null | undefined): string {
  if (!value) return '-';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

export function PatientDocsPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [grievances, setGrievances] = useState<GrievanceRow[]>([]);
  const [records, setRecords] = useState<RecordsRow[]>([]);
  const [dpdp, setDpdp] = useState<DpdpRow[]>([]);
  const [passes, setPasses] = useState<PassRow[]>([]);
  const [movements, setMovements] = useState<MovementRow[]>([]);
  const [overdueOnly, setOverdueOnly] = useState(false);
  const [resolutionDraft, setResolutionDraft] = useState<Record<string, string>>({});
  const [dpdpDraft, setDpdpDraft] = useState<Record<string, { status: string; response: string }>>({});
  const [rejectDraft, setRejectDraft] = useState<Record<string, string>>({});
  const [passPatient, setPassPatient] = useState<PatientOption | null>(null);
  const [passForm, setPassForm] = useState({
    visitorName: '',
    relation: 'attendant',
    phone: '',
    idReference: '',
    purpose: '',
    validMinutes: '480',
  });
  const [scanForm, setScanForm] = useState({ qrToken: '', gate: 'MAIN_GATE', direction: 'ENTRY' });
  const [scanResult, setScanResult] = useState<ScanResult | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [g, r, d, p, m] = await Promise.all([
        apiFetch<GrievanceRow[]>(`/patientdocs/grievances?overdueOnly=${overdueOnly ? 'true' : 'false'}`).catch(() => []),
        apiFetch<RecordsRow[]>('/patientdocs/medical-records').catch(() => []),
        apiFetch<DpdpRow[]>('/patientdocs/dpdp-requests').catch(() => []),
        apiFetch<PassRow[]>('/patientdocs/passes').catch(() => []),
        apiFetch<MovementRow[]>('/patientdocs/passes/movements').catch(() => []),
      ]);
      setGrievances(Array.isArray(g) ? g : []);
      setRecords(Array.isArray(r) ? r : []);
      setDpdp(Array.isArray(d) ? d : []);
      setPasses(Array.isArray(p) ? p : []);
      setMovements(Array.isArray(m) ? m : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load patient documents workflows');
    }
  }, [apiFetch, overdueOnly]);

  useEffect(() => {
    void load();
  }, [load]);

  async function act(key: string, path: string, body: unknown = {}, method = 'POST') {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Action failed');
      return false;
    } finally {
      setBusy(null);
    }
  }

  async function issuePass() {
    if (!passPatient) return;
    setBusy('issue-pass');
    setError(null);
    setNotice(null);
    try {
      const created = await apiFetch<Row>('/patientdocs/passes', {
        method: 'POST',
        body: JSON.stringify({
          patientId: passPatient.id,
          visitorName: passForm.visitorName,
          relation: passForm.relation,
          phone: passForm.phone || null,
          idReference: passForm.idReference || null,
          purpose: passForm.purpose || null,
          validMinutes: Number(passForm.validMinutes) || 480,
        }),
      });
      setNotice(`Pass ${String(created?.passNumber ?? '')} issued for ${String(created?.visitorName ?? '')}.`);
      setPassForm({ visitorName: '', relation: 'attendant', phone: '', idReference: '', purpose: '', validMinutes: '480' });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not issue pass');
    } finally {
      setBusy(null);
    }
  }

  async function scanPass() {
    setBusy('scan');
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<ScanResult>('/patientdocs/passes/scan', {
        method: 'POST',
        body: JSON.stringify(scanForm),
      });
      setScanResult(result);
      setNotice(result.allowed ? `${result.direction} allowed at ${result.gate}.` : `Denied: ${result.reason ?? 'invalid pass'}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Gate scan failed');
    } finally {
      setBusy(null);
    }
  }

  return (
    <Stack gap={16}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <ContentPanel>
        <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap', marginBottom: 10 }}>
          <h2 style={{ margin: 0, fontSize: 16, flex: 1 }}>Grievance SLA queue</h2>
          <Button size="sm" variant={overdueOnly ? 'primary' : 'outline'} onClick={() => setOverdueOnly((value) => !value)}>
            {overdueOnly ? 'Showing overdue' : 'Show overdue only'}
          </Button>
          <Button size="sm" variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        </div>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Number</TableHead>
              <TableHead>Patient</TableHead>
              <TableHead>Subject</TableHead>
              <TableHead>Severity</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>SLA due</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {grievances.length === 0 ? (
              <TableRow>
                <TableCell colSpan={7}>No grievances.</TableCell>
              </TableRow>
            ) : null}
            {grievances.map((row) => (
              <TableRow key={row.id}>
                <TableCell>{row.grievanceNumber}</TableCell>
                <TableCell>{row.patientName ?? row.patientId.slice(0, 8)}</TableCell>
                <TableCell>
                  <div>{row.subject}</div>
                  <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{row.category}</div>
                </TableCell>
                <TableCell>{row.severity}</TableCell>
                <TableCell>
                  <Badge variant={row.status === 'RESOLVED' ? 'success' : row.overdue || row.status === 'ESCALATED' ? 'critical' : 'warning'}>
                    {row.overdue ? `${row.status} - overdue` : row.status}
                  </Badge>
                  {row.resolution ? <div style={{ fontSize: 11, marginTop: 4 }}>{row.resolution}</div> : null}
                </TableCell>
                <TableCell>{fmt(row.slaDueAt)}</TableCell>
                <TableCell>
                  <Can anyOf="patientdocs:write:patientdocs">
                    {row.status !== 'RESOLVED' ? (
                      <div style={{ display: 'grid', gap: 6, minWidth: 220 }}>
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          {row.status === 'OPEN' ? (
                            <Button size="sm" variant="outline" disabled={busy === `ack-${row.id}`} onClick={() => void act(`ack-${row.id}`, `/patientdocs/grievances/${row.id}/acknowledge`, { notes: 'Acknowledged by patient experience desk' })}>
                              Acknowledge
                            </Button>
                          ) : null}
                          {row.status !== 'ESCALATED' ? (
                            <Button size="sm" variant="outline" disabled={busy === `esc-${row.id}`} onClick={() => void act(`esc-${row.id}`, `/patientdocs/grievances/${row.id}/escalate`, { notes: 'Escalated for senior review' })}>
                              Escalate
                            </Button>
                          ) : null}
                        </div>
                        <Input
                          aria-label={`Resolution for ${row.grievanceNumber}`}
                          placeholder="Resolution note"
                          value={resolutionDraft[row.id] ?? ''}
                          onChange={(e) => setResolutionDraft((current) => ({ ...current, [row.id]: e.target.value }))}
                        />
                        <Button
                          size="sm"
                          disabled={busy === `res-${row.id}` || !(resolutionDraft[row.id] ?? '').trim()}
                          onClick={() =>
                            void act(`res-${row.id}`, `/patientdocs/grievances/${row.id}/resolve`, {
                              resolution: resolutionDraft[row.id],
                            }).then((ok) => {
                              if (ok) setResolutionDraft((current) => ({ ...current, [row.id]: '' }));
                            })
                          }
                        >
                          Resolve
                        </Button>
                      </div>
                    ) : (
                      '-'
                    )}
                  </Can>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Medical records requests & fees</h2>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Request</TableHead>
              <TableHead>Patient</TableHead>
              <TableHead>Records</TableHead>
              <TableHead>Fee</TableHead>
              <TableHead>Payment</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {records.length === 0 ? (
              <TableRow>
                <TableCell colSpan={7}>No medical records requests.</TableCell>
              </TableRow>
            ) : null}
            {records.map((row) => (
              <TableRow key={row.id}>
                <TableCell>{row.requestNumber}</TableCell>
                <TableCell>{row.patientName ?? row.patientId.slice(0, 8)}</TableCell>
                <TableCell>
                  {row.recordsRequested}
                  <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{row.deliveryMode}</div>
                </TableCell>
                <TableCell>INR {Number(row.feeInr).toFixed(2)}</TableCell>
                <TableCell>
                  <Badge variant={row.paymentStatus === 'PAID' || row.paymentStatus === 'WAIVED' ? 'success' : 'warning'}>{row.paymentStatus}</Badge>
                </TableCell>
                <TableCell>{row.status}</TableCell>
                <TableCell>
                  <Can anyOf="patientdocs:write:patientdocs">
                    {row.status !== 'FULFILLED' && row.status !== 'REJECTED' ? (
                      <div style={{ display: 'grid', gap: 6, minWidth: 220 }}>
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          {row.status === 'REQUESTED' ? (
                            <Button size="sm" variant="outline" disabled={busy === `approve-${row.id}`} onClick={() => void act(`approve-${row.id}`, `/patientdocs/medical-records/${row.id}/update`, { status: 'APPROVED' })}>
                              Approve
                            </Button>
                          ) : null}
                          {row.paymentStatus === 'PENDING' ? (
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `paid-${row.id}`}
                              onClick={() =>
                                void act(`paid-${row.id}`, `/patientdocs/medical-records/${row.id}/update`, {
                                  paymentStatus: 'PAID',
                                  paymentReference: `DESK-${row.requestNumber}`,
                                })
                              }
                            >
                              Mark fee paid
                            </Button>
                          ) : null}
                          <Button size="sm" disabled={busy === `fulfil-${row.id}`} onClick={() => void act(`fulfil-${row.id}`, `/patientdocs/medical-records/${row.id}/update`, { status: 'FULFILLED' })}>
                            Mark fulfilled
                          </Button>
                        </div>
                        <div style={{ display: 'flex', gap: 6 }}>
                          <Input
                            aria-label={`Rejection reason for ${row.requestNumber}`}
                            placeholder="Rejection reason"
                            value={rejectDraft[row.id] ?? ''}
                            onChange={(e) => setRejectDraft((current) => ({ ...current, [row.id]: e.target.value }))}
                          />
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={busy === `reject-${row.id}` || !(rejectDraft[row.id] ?? '').trim()}
                            onClick={() => void act(`reject-${row.id}`, `/patientdocs/medical-records/${row.id}/update`, { status: 'REJECTED', rejectionReason: rejectDraft[row.id] })}
                          >
                            Reject
                          </Button>
                        </div>
                      </div>
                    ) : (
                      row.rejectionReason ?? '-'
                    )}
                  </Can>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>DPDP privacy requests</h2>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Patient</TableHead>
              <TableHead>Type</TableHead>
              <TableHead>Details</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Due</TableHead>
              <TableHead>Respond</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {dpdp.length === 0 ? (
              <TableRow>
                <TableCell colSpan={6}>No privacy requests.</TableCell>
              </TableRow>
            ) : null}
            {dpdp.map((row) => {
              const draft = dpdpDraft[row.id] ?? { status: row.status, response: row.response ?? '' };
              return (
                <TableRow key={row.id}>
                  <TableCell>{row.patientName ?? row.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{row.requestType}</TableCell>
                  <TableCell>{row.details}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'COMPLETED' ? 'success' : row.overdue ? 'critical' : 'warning'}>{row.status}</Badge>
                  </TableCell>
                  <TableCell>{fmt(row.dueAt)}</TableCell>
                  <TableCell>
                    <Can anyOf="patientdocs:write:patientdocs">
                      <div style={{ display: 'grid', gap: 6, minWidth: 240 }}>
                        <Select
                          aria-label={`DPDP status for ${row.id}`}
                          value={draft.status}
                          onChange={(e) => setDpdpDraft((current) => ({ ...current, [row.id]: { ...draft, status: e.target.value } }))}
                        >
                          <option value="RECEIVED">RECEIVED</option>
                          <option value="IN_PROGRESS">IN_PROGRESS</option>
                          <option value="COMPLETED">COMPLETED</option>
                          <option value="REJECTED">REJECTED</option>
                        </Select>
                        <Textarea
                          aria-label={`DPDP response for ${row.id}`}
                          rows={2}
                          placeholder="Response to patient"
                          value={draft.response}
                          onChange={(e) => setDpdpDraft((current) => ({ ...current, [row.id]: { ...draft, response: e.target.value } }))}
                        />
                        <Button
                          size="sm"
                          disabled={busy === `dpdp-${row.id}` || !draft.response.trim()}
                          onClick={() => void act(`dpdp-${row.id}`, `/patientdocs/dpdp-requests/${row.id}/respond`, draft)}
                        >
                          Save response
                        </Button>
                      </div>
                    </Can>
                  </TableCell>
                </TableRow>
              );
            })}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Attendant pass gate & entry/exit log</h2>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))', gap: 12, marginBottom: 12 }}>
          <div style={{ display: 'grid', gap: 8, padding: 12, border: '1px solid var(--sq-border)', borderRadius: 8 }}>
            <strong style={{ fontSize: 14 }}>Issue attendant pass</strong>
            <PatientPicker
              apiFetch={apiFetch}
              value={passPatient}
              label={t('Patient')}
              onSelect={setPassPatient}
              onClear={() => setPassPatient(null)}
            />
            <Input label="Visitor name" value={passForm.visitorName} onChange={(e) => setPassForm({ ...passForm, visitorName: e.target.value })} />
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
              <Input label="Relation" value={passForm.relation} onChange={(e) => setPassForm({ ...passForm, relation: e.target.value })} />
              <Input label="Phone" value={passForm.phone} onChange={(e) => setPassForm({ ...passForm, phone: e.target.value })} />
            </div>
            <Input label="ID reference" value={passForm.idReference} onChange={(e) => setPassForm({ ...passForm, idReference: e.target.value })} />
            <Input label="Purpose" value={passForm.purpose} onChange={(e) => setPassForm({ ...passForm, purpose: e.target.value })} />
            <Input label="Valid minutes" type="number" value={passForm.validMinutes} onChange={(e) => setPassForm({ ...passForm, validMinutes: e.target.value })} />
            <Can anyOf="patientdocs:write:patientdocs">
              <Button
                disabled={busy === 'issue-pass' || !passPatient || !passForm.visitorName.trim()}
                onClick={() => void issuePass()}
              >
                Issue pass
              </Button>
            </Can>
          </div>

          <div style={{ display: 'grid', gap: 8, padding: 12, border: '1px solid var(--sq-border)', borderRadius: 8 }}>
            <strong style={{ fontSize: 14 }}>Gate scan (QR token)</strong>
            <Input
              label="QR token"
              value={scanForm.qrToken}
              placeholder="Scan or paste QR token"
              onChange={(e) => setScanForm({ ...scanForm, qrToken: e.target.value })}
            />
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
              <Input label="Gate" value={scanForm.gate} onChange={(e) => setScanForm({ ...scanForm, gate: e.target.value })} />
              <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
                Direction
                <Select aria-label="Direction" value={scanForm.direction} onChange={(e) => setScanForm({ ...scanForm, direction: e.target.value })}>
                  <option value="ENTRY">ENTRY</option>
                  <option value="EXIT">EXIT</option>
                </Select>
              </label>
            </div>
            <Can anyOf="patientdocs:write:patientdocs">
              <Button disabled={busy === 'scan' || !scanForm.qrToken.trim()} onClick={() => void scanPass()}>
                Verify & log movement
              </Button>
            </Can>
            {scanResult ? (
              <StatusIndicator
                tone={scanResult.allowed ? 'success' : 'critical'}
                label={
                  scanResult.allowed
                    ? `${scanResult.direction} ALLOWED - ${scanResult.passNumber ?? ''} ${scanResult.visitorName ?? ''} (${scanResult.patientName ?? ''})`
                    : `DENIED (${scanResult.reason ?? 'invalid'}) - ${scanResult.passNumber ?? 'unknown pass'}`
                }
              />
            ) : null}
          </div>
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))', gap: 16 }}>
          <div>
            <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Passes</h3>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Pass</TableHead>
                  <TableHead>Visitor</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Valid until</TableHead>
                  <TableHead />
                </TableRow>
              </TableHeader>
              <TableBody>
                {passes.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={5}>No passes.</TableCell>
                  </TableRow>
                ) : null}
                {passes.slice(0, 30).map((row) => (
                  <TableRow key={row.id}>
                    <TableCell>{row.passNumber}</TableCell>
                    <TableCell>
                      {row.visitorName}
                      <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{row.patientName ?? ''}</div>
                    </TableCell>
                    <TableCell>
                      <Badge variant={row.status === 'active' ? 'success' : row.status === 'expired' ? 'critical' : 'neutral'}>{row.status}</Badge>
                    </TableCell>
                    <TableCell>{fmt(row.validUntil)}</TableCell>
                    <TableCell>
                      <Can anyOf="patientdocs:write:patientdocs">
                        {row.status === 'active' ? (
                          <div style={{ display: 'flex', gap: 6 }}>
                            <Button size="sm" variant="outline" disabled={busy === `return-${row.id}`} onClick={() => void act(`return-${row.id}`, `/patientdocs/passes/${row.id}/return`)}>
                              Return
                            </Button>
                            <Button size="sm" variant="outline" disabled={busy === `revoke-${row.id}`} onClick={() => void act(`revoke-${row.id}`, `/patientdocs/passes/${row.id}/revoke`, { reason: 'Revoked at gate desk' })}>
                              Revoke
                            </Button>
                          </div>
                        ) : (
                          '-'
                        )}
                      </Can>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
          <div>
            <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Gate movements</h3>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>When</TableHead>
                  <TableHead>Pass</TableHead>
                  <TableHead>Gate</TableHead>
                  <TableHead>Direction</TableHead>
                  <TableHead>Result</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {movements.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={5}>No gate scans yet.</TableCell>
                  </TableRow>
                ) : null}
                {movements.slice(0, 30).map((row) => (
                  <TableRow key={row.id}>
                    <TableCell>{fmt(row.scannedAt)}</TableCell>
                    <TableCell>
                      {row.passNumber ?? '-'}
                      <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{row.patientName ?? ''}</div>
                    </TableCell>
                    <TableCell>{row.gate}</TableCell>
                    <TableCell>{row.direction}</TableCell>
                    <TableCell>
                      <Badge variant={row.result === 'ALLOWED' ? 'success' : 'critical'}>{row.result}</Badge>
                      {row.reason ? <div style={{ fontSize: 11 }}>{row.reason}</div> : null}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
        </div>
      </ContentPanel>
    </Stack>
  );
}
