'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  Modal,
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
  t,
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { useOptionalAuth } from '@squamed/auth';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { formatInr, formatIndianDateTime } from '@/lib/format-inr';
import { IpdOperationsPanel } from './IpdOperationsPanel';

interface BedRow {
  bedId: string;
  label: string;
  wardId: string | null;
  status: string;
  isolationType: string;
  admissionId: string | null;
  patientId: string | null;
  admittedAt: string | null;
  patientName?: string | null;
}

interface Admission {
  id: string;
  patientId: string;
  patientName?: string | null;
  admissionType: string;
  status: string;
  bedId: string | null;
  wardId: string | null;
  admissionDiagnosis: string | null;
  admittedAt: string | null;
}

interface AdmissionRequest {
  id: string;
  patientId: string;
  patientName?: string | null;
  reason: string | null;
  priority: string;
  status: string;
  createdAt: string | null;
}

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

function bedTone(status: string): BadgeVariant {
  if (status === 'available') return 'success';
  if (status === 'occupied') return 'warning';
  if (status === 'cleaning') return 'information';
  return 'neutral';
}

/**
 * Ward / IPD: the live bed board, the admissions list, the requests doctors raise, and the
 * transfer/discharge/checklist/diet actions reception and administration run.
 */
export function WardWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const auth = useOptionalAuth();
  const permissions = auth?.user?.permissions ?? [];
  const canReadPatients = permissions.length === 0 || permissions.includes('patient:read:patient');
  const [beds, setBeds] = useState<BedRow[]>([]);
  const [admissions, setAdmissions] = useState<Admission[]>([]);
  const [requests, setRequests] = useState<AdmissionRequest[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [board, active, openRequests] = await Promise.all([
        apiFetch<BedRow[]>('/beds/board').catch(() => [] as BedRow[]),
        apiFetch<Admission[]>('/admissions?status=admitted').catch(() => [] as Admission[]),
        apiFetch<AdmissionRequest[]>('/admissions/requests?status=requested').catch(() => [] as AdmissionRequest[]),
      ]);
      setBeds(board ?? []);
      setAdmissions(active ?? []);
      setRequests(openRequests ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the ward');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  // Realtime: admissions, transfers and discharges move beds immediately.
  useRealtimeRefresh(['admission', 'patient', 'encounter'], load);

  const patientLabel = (patientId: string | null | undefined, patientName?: string | null) =>
    patientName || (patientId ? names[patientId] ?? patientId.slice(0, 8) : '-');

  useEffect(() => {
    if (!canReadPatients) return;
    const ids = [
      ...new Set([
        ...admissions.filter((a) => !a.patientName).map((a) => a.patientId),
        ...requests.filter((r) => !r.patientName).map((r) => r.patientId),
        ...beds.filter((b) => !b.patientName).map((b) => b.patientId ?? ''),
      ]),
    ].filter((id) => id && !names[id]);
    if (ids.length === 0) return;
    let cancelled = false;
    void Promise.all(
      ids.slice(0, 25).map((id) =>
        apiFetch<PatientSummary>(`/patients/${id}`)
          .then((p) => [id, fullName(p)] as const)
          .catch(() => [id, id.slice(0, 8)] as const),
      ),
    ).then((pairs) => {
      if (!cancelled) setNames((current) => ({ ...current, ...Object.fromEntries(pairs) }));
    });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, admissions, requests, beds, names, canReadPatients]);

  const availableBeds = beds.filter((b) => b.status === 'available');

  // --- admit a request ------------------------------------------------------
  const [requestBed, setRequestBed] = useState<Record<string, string>>({});

  async function completeRequest(request: AdmissionRequest) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/admissions/requests/${request.id}/complete`, {
        method: 'POST',
        body: JSON.stringify({ admissionType: 'elective', bedId: requestBed[request.id] || undefined }),
      });
      setNotice(`${patientLabel(request.patientId, request.patientName) === '-' ? 'Patient' : patientLabel(request.patientId, request.patientName)} admitted`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to complete the admission');
    } finally {
      setBusy(false);
    }
  }

  async function cancelRequest(request: AdmissionRequest) {
    setBusy(true);
    try {
      await apiFetch(`/admissions/requests/${request.id}/cancel`, { method: 'POST', body: '{}' });
      setNotice('Request cancelled');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to cancel the request');
    } finally {
      setBusy(false);
    }
  }

  // --- direct admission -----------------------------------------------------
  const [admitOpen, setAdmitOpen] = useState(false);
  const [query, setQuery] = useState('');
  const [results, setResults] = useState<PatientSummary[]>([]);
  const [patient, setPatient] = useState<PatientSummary | null>(null);
  const [admitBed, setAdmitBed] = useState('');
  const [admitType, setAdmitType] = useState('elective');
  const [diagnosis, setDiagnosis] = useState('');

  async function searchPatients() {
    if (query.trim().length < 2) return setResults([]);
    try {
      setResults((await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(query.trim())}&size=8`)) ?? []);
    } catch {
      setResults([]);
    }
  }

  async function admitPatient() {
    if (!patient) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/admissions', {
        method: 'POST',
        body: JSON.stringify({
          patientId: patient.id,
          bedId: admitBed || undefined,
          admissionType: admitType,
          admissionDiagnosis: diagnosis || undefined,
          source: 'reception',
        }),
      });
      setAdmitOpen(false);
      setPatient(null);
      setQuery('');
      setResults([]);
      setDiagnosis('');
      setNotice(`${fullName(patient)} admitted`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to admit the patient');
    } finally {
      setBusy(false);
    }
  }

  // --- transfer / discharge / checklist / diet ------------------------------
  const [transferTarget, setTransferTarget] = useState<Admission | null>(null);
  const [transferBed, setTransferBed] = useState('');
  const [transferReason, setTransferReason] = useState('');

  async function transfer() {
    if (!transferTarget) return;
    setBusy(true);
    try {
      await apiFetch(`/admissions/${transferTarget.id}/transfer`, {
        method: 'POST',
        body: JSON.stringify({ toBedId: transferBed, reason: transferReason || undefined }),
      });
      setTransferTarget(null);
      setTransferBed('');
      setNotice('Patient transferred');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to transfer');
    } finally {
      setBusy(false);
    }
  }

  const [dischargeTarget, setDischargeTarget] = useState<Admission | null>(null);
  const [dischargeType, setDischargeType] = useState('routine');
  const [dischargeNotes, setDischargeNotes] = useState('');
  const [summaryText, setSummaryText] = useState('');
  const [pharmacyReturn, setPharmacyReturn] = useState(false);
  const [finalBill, setFinalBill] = useState(false);
  const [packet, setPacket] = useState<{
    summaryDraft: string;
    billTotal: number;
    openItems: string[];
    readyToDischarge: boolean;
    openInvoices?: Array<{ invoiceId: string | null; invoiceNumber: string; total: number; due: number }>;
  } | null>(null);
  const [packetBusy, setPacketBusy] = useState(false);
  const [icdCode, setIcdCode] = useState('');

  async function assemblePacket() {
    if (!dischargeTarget) return;
    setPacketBusy(true);
    setError(null);
    try {
      const data = await apiFetch<{
        summaryDraft: string;
        billTotal: number;
        openItems: string[];
        readyToDischarge: boolean;
        openInvoices?: Array<{ invoiceId: string | null; invoiceNumber: string; total: number; due: number }>;
      }>(`/admissions/${dischargeTarget.id}/discharge-packet`);
      setPacket(data);
      setSummaryText(data.summaryDraft);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to assemble the discharge packet');
    } finally {
      setPacketBusy(false);
    }
  }

  // V164: settle the open invoices from the discharge desk (needs billing:collect:payment).
  async function settleBill() {
    if (!packet?.openInvoices?.length) return;
    setBusy(true);
    setError(null);
    try {
      for (const invoice of packet.openInvoices) {
        if (!invoice.invoiceId || invoice.due <= 0) continue;
        await apiFetch(`/billing/invoices/${invoice.invoiceId}/payments`, {
          method: 'POST',
          body: JSON.stringify({ method: 'upi', amountInr: invoice.due, reference: `DISCHARGE-${dischargeTarget?.id?.slice(0, 8)}` }),
        });
      }
      setNotice('Bill settled');
      await assemblePacket();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to settle the bill');
    } finally {
      setBusy(false);
    }
  }

  async function discharge() {
    if (!dischargeTarget) return;
    setBusy(true);
    setError(null);
    try {
      // V164: the discharge gate is real - summary signed (with ICD), med-rec reviewed, pharmacy
      // return cleared, bill settled, then the admission closes.
      if (summaryText) {
        await apiFetch(`/admissions/${dischargeTarget.id}/discharge-summary`, {
          method: 'PUT',
          body: JSON.stringify({ summaryText, followUpPlan: null }),
        });
      }
      await apiFetch(`/admissions/${dischargeTarget.id}/checklist/med_rec`, { method: 'POST', body: '{}' });
      const codes = icdCode
        .split(/[,\s]+/)
        .map((c) => c.trim())
        .filter(Boolean);
      if (codes.length === 0) throw new Error('Enter at least one ICD-10 code to sign the summary.');
      await apiFetch(`/admissions/${dischargeTarget.id}/discharge-summary/sign`, {
        method: 'POST',
        body: JSON.stringify({ icdCodes: codes }),
      });
      if (pharmacyReturn) {
        await apiFetch(`/admissions/${dischargeTarget.id}/checklist/pharmacy_return`, { method: 'POST', body: '{}' });
      }
      if (finalBill) {
        await apiFetch(`/admissions/${dischargeTarget.id}/checklist/final_bill`, { method: 'POST', body: '{}' });
      }
      await apiFetch(`/admissions/${dischargeTarget.id}/discharge`, {
        method: 'POST',
        body: JSON.stringify({ dischargeType, dischargeNotes: dischargeNotes || undefined }),
      });
      setDischargeTarget(null);
      setDischargeNotes('');
      setSummaryText('');
      setIcdCode('');
      setPacket(null);
      setNotice('Patient discharged');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to discharge');
    } finally {
      setBusy(false);
    }
  }

  const [dietTarget, setDietTarget] = useState<Admission | null>(null);
  const [dietType, setDietType] = useState('regular');
  const [restrictions, setRestrictions] = useState('');

  async function orderDiet() {
    if (!dietTarget) return;
    setBusy(true);
    try {
      await apiFetch(`/admissions/${dietTarget.id}/diet-orders`, {
        method: 'POST',
        body: JSON.stringify({ dietType, restrictions: restrictions || undefined }),
      });
      setDietTarget(null);
      setRestrictions('');
      setNotice('Diet order placed');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to place the diet order');
    } finally {
      setBusy(false);
    }
  }

  async function setBedStatus(bed: BedRow, status: 'cleaning' | 'available') {
    setBusy(true);
    try {
      await apiFetch(`/beds/${bed.bedId}/${status}`, { method: 'POST', body: '{}' });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to mark the bed ${status}`);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Ward')}
        description={t('Bed board, admissions, transfers and discharge.')}
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
            <Can anyOf="ipd:write:admission">
              <Button onClick={() => setAdmitOpen(true)}>{t('Admit patient')}</Button>
            </Can>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Bed board')}</h2>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(150px, 1fr))', gap: 10 }}>
            {beds.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{t('No beds configured.')}</span> : null}
            {beds.map((bed) => (
              <div
                key={bed.bedId}
                style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 10, display: 'grid', gap: 4 }}
              >
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                  <strong>{bed.label}</strong>
                  <Badge variant={bedTone(bed.status)}>{bed.status}</Badge>
                </div>
                <div style={{ fontSize: 13, minHeight: 18 }}>{bed.patientId ? patientLabel(bed.patientId, bed.patientName) : '-'}</div>
                <Can anyOf="ipd:write:admission">
                  <div style={{ display: 'flex', gap: 6 }}>
                    <Button size="sm" variant="outline" disabled={busy || bed.status === 'cleaning'} onClick={() => void setBedStatus(bed, 'cleaning')}>
                      Clean
                    </Button>
                    <Button size="sm" variant="outline" disabled={busy || bed.status === 'available'} onClick={() => void setBedStatus(bed, 'available')}>
                      {t('Ready')}
                    </Button>
                  </div>
                </Can>
              </div>
            ))}
          </div>
        </ContentPanel>

        {requests.length > 0 ? (
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Admission requests')}</h2>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Reason')}</TableHead>
                  <TableHead>{t('Priority')}</TableHead>
                  <TableHead>{t('Bed')}</TableHead>
                  <TableHead />
                </TableRow>
              </TableHeader>
              <TableBody>
                {requests.map((request) => (
                  <TableRow key={request.id}>
                    <TableCell>{patientLabel(request.patientId, request.patientName)}</TableCell>
                    <TableCell>{request.reason ?? '—'}</TableCell>
                    <TableCell>{request.priority}</TableCell>
                    <TableCell>
                      <Select
                        label={t('Bed')}
                        value={requestBed[request.id] ?? ''}
                        onChange={(e) => setRequestBed((current) => ({ ...current, [request.id]: e.target.value }))}
                      >
                        <option value="">{t('Auto-allocate')}</option>
                        {availableBeds.map((bed) => (
                          <option key={bed.bedId} value={bed.bedId}>
                            {bed.label}
                          </option>
                        ))}
                      </Select>
                    </TableCell>
                    <TableCell>
                      <Can anyOf="ipd:write:admission">
                        <div style={{ display: 'flex', gap: 6 }}>
                          <Button size="sm" disabled={busy} onClick={() => void completeRequest(request)}>
                            {t('Admit')}
                          </Button>
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void cancelRequest(request)}>
                            {t('Cancel')}
                          </Button>
                        </div>
                      </Can>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        ) : null}

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Admitted patients')}</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Type')}</TableHead>
                <TableHead>{t('Bed')}</TableHead>
                <TableHead>Since</TableHead>
                <TableHead>{t('Diagnosis')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {admissions.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>{t('No patients admitted.')}</TableCell>
                </TableRow>
              ) : null}
              {admissions.map((admission) => (
                <TableRow key={admission.id}>
                  <TableCell>{patientLabel(admission.patientId, admission.patientName)}</TableCell>
                  <TableCell>{admission.admissionType}</TableCell>
                  <TableCell>{beds.find((b) => b.bedId === admission.bedId)?.label ?? '—'}</TableCell>
                  <TableCell>{admission.admittedAt ? formatIndianDateTime(admission.admittedAt) : '—'}</TableCell>
                  <TableCell>{admission.admissionDiagnosis ?? '—'}</TableCell>
                  <TableCell>
                    <Can anyOf="ipd:write:admission">
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => setTransferTarget(admission)}>
                          {t('Transfer')}
                        </Button>
                        <Button size="sm" variant="outline" disabled={busy} onClick={() => setDietTarget(admission)}>
                          {t('Diet')}
                        </Button>
                        <Button
                          size="sm"
                          disabled={busy}
                          onClick={() => {
                            setPacket(null);
                            setSummaryText('');
                            setIcdCode('');
                            setDischargeTarget(admission);
                          }}
                        >
                          {t('Discharge')}
                        </Button>
                      </div>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>
      </Stack>

      <div style={{ marginTop: 16 }}>
        <IpdOperationsPanel apiFetch={apiFetch} />
      </div>

      <Modal
        open={admitOpen}
        onClose={() => setAdmitOpen(false)}
        title={t('Admit patient')}
        description="Search the patient and allocate a bed."
        footer={
          <>
            <Button variant="outline" onClick={() => setAdmitOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!patient} onClick={() => void admitPatient()}>
              {t('Admit')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
            <div style={{ flex: 1 }}>
              <Input label={t('Patient search')} value={query} onChange={(e) => setQuery(e.target.value)} placeholder={t('Name, MRN or phone')} />
            </div>
            <Button variant="outline" onClick={() => void searchPatients()}>
              {t('Search')}
            </Button>
          </div>
          {results.length > 0 ? (
            <div style={{ display: 'grid', gap: 6 }}>
              {results.map((p) => (
                <Button key={p.id} variant={patient?.id === p.id ? 'primary' : 'outline'} onClick={() => setPatient(p)}>
                  {fullName(p)} · {p.mrn ?? p.id.slice(0, 8)}
                </Button>
              ))}
            </div>
          ) : null}
          <Select label={t('Bed')} value={admitBed} onChange={(e) => setAdmitBed(e.target.value)}>
            <option value="">{t('Auto-allocate')}</option>
            {availableBeds.map((bed) => (
              <option key={bed.bedId} value={bed.bedId}>
                {bed.label}
              </option>
            ))}
          </Select>
          <Select label="Admission type" value={admitType} onChange={(e) => setAdmitType(e.target.value)}>
            <option value="elective">Elective</option>
            <option value="emergency">{t('Emergency')}</option>
            <option value="day_care">Day care</option>
            <option value="observation">{t('Observation')}</option>
          </Select>
          <Input label="Admission diagnosis" value={diagnosis} onChange={(e) => setDiagnosis(e.target.value)} />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(transferTarget)}
        onClose={() => setTransferTarget(null)}
        title="Transfer patient"
        description={transferTarget ? patientLabel(transferTarget.patientId, transferTarget.patientName) : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setTransferTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} disabled={!transferBed} onClick={() => void transfer()}>
              {t('Transfer')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label="To bed" value={transferBed} onChange={(e) => setTransferBed(e.target.value)}>
            <option value="">Choose a bed</option>
            {availableBeds.map((bed) => (
              <option key={bed.bedId} value={bed.bedId}>
                {bed.label}
              </option>
            ))}
          </Select>
          <Input label={t('Reason')} value={transferReason} onChange={(e) => setTransferReason(e.target.value)} />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(dischargeTarget)}
        onClose={() => setDischargeTarget(null)}
        title="Discharge patient"
        description={dischargeTarget ? patientLabel(dischargeTarget.patientId, dischargeTarget.patientName) : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setDischargeTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void discharge()}>
              {t('Discharge')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          {/* H1.14: assemble the summary draft, open checklist and bill draft in one read. */}
          <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
            <Button
              size="sm"
              variant="outline"
              loading={packetBusy}
              onClick={() => void assemblePacket()}
            >
              Assemble packet
            </Button>
            {packet ? (
              <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
                Bill due {formatInr(packet.billTotal)} · {packet.readyToDischarge ? 'ready' : `open: ${packet.openItems.join(', ')}`}
              </span>
            ) : null}
          </div>
          {packet && (packet.openInvoices?.length ?? 0) > 0 ? (
            <Stack gap={6}>
              <StatusIndicator
                tone="warning"
                label={`Bill due on ${packet.openInvoices?.length} invoice(s): ${packet.openInvoices?.map((i) => `${i.invoiceNumber} ${formatInr(i.due)}`).join(', ')}`}
              />
              <Can anyOf="billing:collect:payment">
                <Button size="sm" variant="outline" loading={busy} onClick={() => void settleBill()}>
                  Settle bill (UPI)
                </Button>
              </Can>
              <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                The final-bill gate needs the invoice settled - collect at Billing/Cashier if you cannot take payment here.
              </span>
            </Stack>
          ) : null}
          <Input label="Discharge summary" value={summaryText} onChange={(e) => setSummaryText(e.target.value)} placeholder="Course, outcome, follow-up" />
          <Input
            label="ICD-10 code(s) for the signed summary"
            value={icdCode}
            onChange={(e) => setIcdCode(e.target.value)}
            placeholder="e.g. J18.9"
          />
          <Select label={t('Discharge type')} value={dischargeType} onChange={(e) => setDischargeType(e.target.value)}>
            <option value="routine">{t('Routine')}</option>
            <option value="against_advice">Against advice</option>
            <option value="transfer">{t('Transfer')}</option>
            <option value="deceased">Deceased</option>
          </Select>
          <Input label={t('Notes')} value={dischargeNotes} onChange={(e) => setDischargeNotes(e.target.value)} />
          <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
            <input type="checkbox" checked={pharmacyReturn} onChange={(e) => setPharmacyReturn(e.target.checked)} />
            Pharmacy return complete
          </label>
          <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
            <input type="checkbox" checked={finalBill} onChange={(e) => setFinalBill(e.target.checked)} />
            Final bill settled
          </label>
        </Stack>
      </Modal>

      <Modal
        open={Boolean(dietTarget)}
        onClose={() => setDietTarget(null)}
        title={t('Diet order')}
        description={dietTarget ? patientLabel(dietTarget.patientId, dietTarget.patientName) : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setDietTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void orderDiet()}>
              {t('Place order')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label="Diet type" value={dietType} onChange={(e) => setDietType(e.target.value)}>
            <option value="regular">{t('Regular')}</option>
            <option value="diabetic">{t('Diabetic')}</option>
            <option value="renal">{t('Renal')}</option>
            <option value="soft">Soft</option>
            <option value="npo">Nil by mouth</option>
          </Select>
          <Input label="Restrictions" value={restrictions} onChange={(e) => setRestrictions(e.target.value)} placeholder="e.g. no added salt" />
        </Stack>
      </Modal>
    </div>
  );
}
