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
  Textarea,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { PatientPicker, type PatientOption } from '@/components/patient-picker';
import { formatIndianDate, formatInr } from '@/lib/format-inr';
import { PrintableDocumentModal, type PrintableDocumentView } from './printable-document';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface Referral {
  id: string;
  patientId: string;
  patientName?: string | null;
  patientMrn?: string | null;
  visitNumber?: string | null;
  referralNumber: string;
  referralDate: string;
  referringDoctorName: string;
  referringDoctorRegistration?: string | null;
  referringHospital?: string | null;
  referringPhone?: string | null;
  referredToDepartmentId?: string | null;
  referredToDepartmentName?: string | null;
  referredToDoctorName?: string | null;
  referredToFacility?: string | null;
  diagnosis?: string | null;
  reason?: string | null;
  referralLetter?: string | null;
  status: string;
  trackingNotes?: string | null;
}

interface Commission {
  id: string;
  referralId: string;
  referringDoctorName: string;
  referringDoctorRegistration?: string | null;
  referringHospital?: string | null;
  commissionType: string;
  commissionValue: number | string;
  baseAmountInr?: number | string | null;
  commissionAmountInr: number | string;
  payoutStatus: string;
  payoutDate?: string | null;
  payoutReference?: string | null;
  notes?: string | null;
}

interface DepartmentOption {
  id: string;
  name: string;
}

const REFERRAL_STATUSES = ['received', 'scheduled', 'consulted', 'closed', 'cancelled'];

export function ExternalReferralPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [referrals, setReferrals] = useState<Referral[]>([]);
  const [departments, setDepartments] = useState<DepartmentOption[]>([]);
  const [statusFilter, setStatusFilter] = useState('all');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [patient, setPatient] = useState<PatientOption | null>(null);
  const [form, setForm] = useState({
    referringDoctorName: '',
    referringDoctorRegistration: '',
    referringHospital: '',
    referringPhone: '',
    referredToDepartmentId: '',
    referredToDoctorName: '',
    referredToFacility: '',
    diagnosis: '',
    reason: '',
    referralLetter: '',
  });
  const [printDoc, setPrintDoc] = useState<PrintableDocumentView | null>(null);
  const [selectedReferralId, setSelectedReferralId] = useState('');
  const [commissions, setCommissions] = useState<Commission[]>([]);
  const [commissionForm, setCommissionForm] = useState({
    commissionType: 'fixed',
    commissionValue: '',
    baseAmountInr: '',
    payoutStatus: 'pending',
    payoutDate: '',
    payoutReference: '',
    notes: '',
  });

  const loadReferrals = useCallback(async () => {
    setError(null);
    try {
      const query = statusFilter === 'all' ? '' : `?status=${encodeURIComponent(statusFilter)}`;
      const rows = await apiFetch<Referral[]>(`/reception/referrals${query}`);
      setReferrals(Array.isArray(rows) ? rows : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load external referrals');
    }
  }, [apiFetch, statusFilter]);

  useEffect(() => {
    void loadReferrals();
  }, [loadReferrals]);

  useEffect(() => {
    apiFetch<{ departments?: DepartmentOption[] }>('/schedules/opd/options')
      .then((data) => {
        const list = data?.departments;
        setDepartments(Array.isArray(list) ? list : []);
      })
      .catch((e: Error) => { setDepartments([]); setError(e.message || 'Failed to load departments'); });
  }, [apiFetch]);

  const loadCommissions = useCallback(
    async (referralId: string) => {
      if (!referralId) {
        setCommissions([]);
        return;
      }
      try {
        const rows = await apiFetch<Commission[]>(`/reception/referrals/${referralId}/commissions`);
        setCommissions(Array.isArray(rows) ? rows : []);
      } catch (e) {
        setCommissions([]);
        setError(e instanceof Error ? e.message : 'Failed to load referral payouts');
      }
    },
    [apiFetch],
  );

  useEffect(() => {
    void loadCommissions(selectedReferralId);
  }, [loadCommissions, selectedReferralId]);

  async function createReferral() {
    if (!patient?.id) {
      setError('Select a patient first');
      return;
    }
    if (!form.referringDoctorName.trim()) {
      setError('Referring doctor name is required');
      return;
    }
    setBusy('create');
    setError(null);
    setNotice(null);
    try {
      await apiFetch<Referral>('/reception/referrals', {
        method: 'POST',
        body: JSON.stringify({
          patientId: patient.id,
          referringDoctorName: form.referringDoctorName.trim(),
          referringDoctorRegistration: form.referringDoctorRegistration.trim() || undefined,
          referringHospital: form.referringHospital.trim() || undefined,
          referringPhone: form.referringPhone.trim() || undefined,
          referredToDepartmentId: form.referredToDepartmentId || undefined,
          referredToDoctorName: form.referredToDoctorName.trim() || undefined,
          referredToFacility: form.referredToFacility.trim() || undefined,
          diagnosis: form.diagnosis.trim() || undefined,
          reason: form.reason.trim() || undefined,
          referralLetter: form.referralLetter.trim() || undefined,
        }),
      });
      setNotice('External referral recorded');
      setForm({
        ...form,
        referringDoctorName: '',
        referringDoctorRegistration: '',
        referringHospital: '',
        referringPhone: '',
        referredToDoctorName: '',
        referredToFacility: '',
        diagnosis: '',
        reason: '',
        referralLetter: '',
      });
      setPatient(null);
      await loadReferrals();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to create external referral');
    } finally {
      setBusy(null);
    }
  }

  async function updateStatus(referral: Referral, status: string) {
    setBusy(`status:${referral.id}`);
    setError(null);
    try {
      await apiFetch<Referral>(`/reception/referrals/${referral.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      await loadReferrals();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update referral status');
    } finally {
      setBusy(null);
    }
  }

  async function printReferral(referral: Referral) {
    setBusy(`print:${referral.id}`);
    setError(null);
    try {
      const doc = await apiFetch<PrintableDocumentView>(`/reception/referrals/${referral.id}/print`);
      setPrintDoc(doc);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load referral letter');
    } finally {
      setBusy(null);
    }
  }

  async function addCommission() {
    if (!selectedReferralId) {
      setError('Select a referral for the payout record');
      return;
    }
    const value = Number(commissionForm.commissionValue || 0);
    const base = commissionForm.baseAmountInr ? Number(commissionForm.baseAmountInr) : undefined;
    if (!Number.isFinite(value) || value < 0) {
      setError('Commission value must be a non-negative number');
      return;
    }
    setBusy('commission');
    setError(null);
    setNotice(null);
    try {
      await apiFetch<Commission>(`/reception/referrals/${selectedReferralId}/commissions`, {
        method: 'POST',
        body: JSON.stringify({
          commissionType: commissionForm.commissionType,
          commissionValue: value,
          baseAmountInr: base,
          payoutStatus: commissionForm.payoutStatus,
          payoutDate: commissionForm.payoutDate || undefined,
          payoutReference: commissionForm.payoutReference.trim() || undefined,
          notes: commissionForm.notes.trim() || undefined,
        }),
      });
      setNotice('Commission/payout record saved');
      setCommissionForm({ ...commissionForm, commissionValue: '', baseAmountInr: '', payoutReference: '', notes: '' });
      await loadCommissions(selectedReferralId);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save commission record');
    } finally {
      setBusy(null);
    }
  }

  async function updateCommissionStatus(commission: Commission, payoutStatus: string) {
    setBusy(`commission:${commission.id}`);
    setError(null);
    try {
      await apiFetch<Commission>(`/reception/referrals/commissions/${commission.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ payoutStatus }),
      });
      await loadCommissions(selectedReferralId);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update payout status');
    } finally {
      setBusy(null);
    }
  }

  return (
    <ContentPanel>
      <Stack gap={12}>
        <div>
          <h2 style={{ margin: 0, fontSize: 16 }}>External referral doctor workflow</h2>
          <p style={{ margin: '4px 0 0', fontSize: 13, color: 'var(--sq-fg-muted)' }}>
            Referring doctor name/registration/hospital, referral letter, tracking and separate commission/payout ledger.
          </p>
        </div>
        {error ? <StatusIndicator tone="critical" label={error} /> : null}
        {notice ? <StatusIndicator tone="success" label={notice} /> : null}
        <Can anyOf="reception:write:referral">
          <Stack gap={8}>
            <PatientPicker apiFetch={apiFetch} value={patient} onSelect={setPatient} onClear={() => setPatient(null)} label="Patient" />
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 190 }}>
                <Input
                  label="Referring doctor"
                  value={form.referringDoctorName}
                  onChange={(e) => setForm({ ...form, referringDoctorName: e.target.value })}
                />
              </div>
              <div style={{ width: 160 }}>
                <Input
                  label="Registration no."
                  value={form.referringDoctorRegistration}
                  onChange={(e) => setForm({ ...form, referringDoctorRegistration: e.target.value })}
                />
              </div>
              <div style={{ width: 200 }}>
                <Input
                  label="Referring hospital/clinic"
                  value={form.referringHospital}
                  onChange={(e) => setForm({ ...form, referringHospital: e.target.value })}
                />
              </div>
              <div style={{ width: 140 }}>
                <Input
                  label="Phone"
                  value={form.referringPhone}
                  onChange={(e) => setForm({ ...form, referringPhone: e.target.value })}
                />
              </div>
              <div style={{ width: 180 }}>
                <Select
                  label="Department"
                  value={form.referredToDepartmentId}
                  onChange={(e) => setForm({ ...form, referredToDepartmentId: e.target.value })}
                >
                  <option value="">Select department</option>
                  {departments.map((dept) => (
                    <option key={dept.id} value={dept.id}>
                      {dept.name}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 180 }}>
                <Input
                  label="Referred doctor"
                  value={form.referredToDoctorName}
                  onChange={(e) => setForm({ ...form, referredToDoctorName: e.target.value })}
                />
              </div>
              <div style={{ width: 180 }}>
                <Input
                  label="Referred facility"
                  value={form.referredToFacility}
                  onChange={(e) => setForm({ ...form, referredToFacility: e.target.value })}
                />
              </div>
            </div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              <div style={{ flex: 1, minWidth: 220 }}>
                <Input label="Diagnosis" value={form.diagnosis} onChange={(e) => setForm({ ...form, diagnosis: e.target.value })} />
              </div>
              <div style={{ flex: 1, minWidth: 220 }}>
                <Input label="Reason" value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} />
              </div>
            </div>
            <Textarea
              label="Referral letter"
              rows={3}
              value={form.referralLetter}
              onChange={(e) => setForm({ ...form, referralLetter: e.target.value })}
            />
            <div>
              <Button loading={busy === 'create'} onClick={() => void createReferral()}>
                Record external referral
              </Button>
            </div>
          </Stack>
        </Can>
        <div style={{ display: 'flex', gap: 10, alignItems: 'flex-end', flexWrap: 'wrap' }}>
          <div style={{ width: 180 }}>
            <Select label="Status" value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
              <option value="all">All</option>
              {REFERRAL_STATUSES.map((status) => (
                <option key={status} value={status}>
                  {statusLabel(status)}
                </option>
              ))}
            </Select>
          </div>
          <Button size="sm" variant="outline" onClick={() => void loadReferrals()}>
            Refresh
          </Button>
        </div>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Referral</TableHead>
              <TableHead>Patient</TableHead>
              <TableHead>Referring doctor</TableHead>
              <TableHead>Referred to</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {referrals.length === 0 ? (
              <TableRow>
                <TableCell>No external referrals recorded.</TableCell>
              </TableRow>
            ) : (
              referrals.map((referral) => (
                <TableRow key={referral.id}>
                  <TableCell>
                    {referral.referralNumber}
                    <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>{formatIndianDate(referral.referralDate)}</div>
                  </TableCell>
                  <TableCell>
                    {referral.patientName ?? referral.patientId.slice(0, 8)}
                    {referral.patientMrn ? ` · ${referral.patientMrn}` : ''}
                  </TableCell>
                  <TableCell>
                    {referral.referringDoctorName}
                    <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>
                      {[referral.referringDoctorRegistration, referral.referringHospital].filter(Boolean).join(' · ')}
                    </div>
                  </TableCell>
                  <TableCell>
                    {[referral.referredToDepartmentName, referral.referredToDoctorName, referral.referredToFacility]
                      .filter(Boolean)
                      .join(' / ') || '-'}
                  </TableCell>
                  <TableCell>
                    <Badge
                      variant={
                        referral.status === 'closed'
                          ? 'success'
                          : referral.status === 'cancelled'
                            ? 'critical'
                            : referral.status === 'consulted'
                              ? 'information'
                              : 'warning'
                      }
                    >
                      {statusLabel(referral.status)}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <Can anyOf="reception:read:referral">
                        <Button
                          size="sm"
                          variant="outline"
                          loading={busy === `print:${referral.id}`}
                          onClick={() => void printReferral(referral)}
                        >
                          Print letter
                        </Button>
                      </Can>
                      <Can anyOf="reception:write:referral">
                        <Select
                          aria-label={`Update status ${referral.referralNumber}`}
                          value={referral.status}
                          disabled={busy === `status:${referral.id}`}
                          onChange={(e) => void updateStatus(referral, e.target.value)}
                          style={{ width: 130 }}
                        >
                          {REFERRAL_STATUSES.map((status) => (
                            <option key={status} value={status}>
                              {statusLabel(status)}
                            </option>
                          ))}
                        </Select>
                      </Can>
                      <Can anyOf="reception:read:referralpayout">
                        <Button size="sm" variant="ghost" onClick={() => setSelectedReferralId(referral.id)}>
                          Payouts
                        </Button>
                      </Can>
                    </div>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>

        <Can anyOf="reception:read:referralpayout">
          <Stack gap={8}>
            <div style={{ display: 'flex', gap: 10, alignItems: 'flex-end', flexWrap: 'wrap' }}>
              <div style={{ width: 260 }}>
                <Select
                  label="Referral for commission/payout"
                  value={selectedReferralId}
                  onChange={(e) => setSelectedReferralId(e.target.value)}
                >
                  <option value="">Select referral</option>
                  {referrals.map((referral) => (
                    <option key={referral.id} value={referral.id}>
                      {referral.referralNumber} · {referral.referringDoctorName}
                    </option>
                  ))}
                </Select>
              </div>
              <Can anyOf="reception:manage:referralpayout">
                <div style={{ width: 120 }}>
                  <Select
                    label="Type"
                    value={commissionForm.commissionType}
                    onChange={(e) => setCommissionForm({ ...commissionForm, commissionType: e.target.value })}
                  >
                    <option value="fixed">Fixed ₹</option>
                    <option value="percentage">Percent %</option>
                  </Select>
                </div>
                <div style={{ width: 120 }}>
                  <Input
                    label="Value"
                    type="number"
                    min="0"
                    value={commissionForm.commissionValue}
                    onChange={(e) => setCommissionForm({ ...commissionForm, commissionValue: e.target.value })}
                  />
                </div>
                <div style={{ width: 130 }}>
                  <Input
                    label="Base amount ₹"
                    type="number"
                    min="0"
                    value={commissionForm.baseAmountInr}
                    onChange={(e) => setCommissionForm({ ...commissionForm, baseAmountInr: e.target.value })}
                  />
                </div>
                <div style={{ width: 130 }}>
                  <Select
                    label="Payout status"
                    value={commissionForm.payoutStatus}
                    onChange={(e) => setCommissionForm({ ...commissionForm, payoutStatus: e.target.value })}
                  >
                    <option value="pending">Pending</option>
                    <option value="approved">Approved</option>
                    <option value="paid">Paid</option>
                    <option value="cancelled">Cancelled</option>
                  </Select>
                </div>
                <div style={{ width: 150 }}>
                  <Input
                    label="Payout date"
                    type="date"
                    value={commissionForm.payoutDate}
                    onChange={(e) => setCommissionForm({ ...commissionForm, payoutDate: e.target.value })}
                  />
                </div>
                <div style={{ width: 160 }}>
                  <Input
                    label="Payout reference"
                    value={commissionForm.payoutReference}
                    onChange={(e) => setCommissionForm({ ...commissionForm, payoutReference: e.target.value })}
                  />
                </div>
                <Button loading={busy === 'commission'} onClick={() => void addCommission()}>
                  Add payout record
                </Button>
              </Can>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Doctor</TableHead>
                  <TableHead>Type / value</TableHead>
                  <TableHead>Commission</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Payout</TableHead>
                  <TableHead>Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {commissions.length === 0 ? (
                  <TableRow>
                    <TableCell>No commission/payout records for this referral.</TableCell>
                  </TableRow>
                ) : (
                  commissions.map((commission) => (
                    <TableRow key={commission.id}>
                      <TableCell>
                        {commission.referringDoctorName}
                        <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>
                          {[commission.referringDoctorRegistration, commission.referringHospital].filter(Boolean).join(' · ')}
                        </div>
                      </TableCell>
                      <TableCell>
                        {commission.commissionType} {commission.commissionValue}
                      </TableCell>
                      <TableCell>{formatInr(commission.commissionAmountInr)}</TableCell>
                      <TableCell>
                        <Badge
                          variant={
                            commission.payoutStatus === 'paid'
                              ? 'success'
                              : commission.payoutStatus === 'cancelled'
                                ? 'critical'
                                : commission.payoutStatus === 'approved'
                                  ? 'information'
                                  : 'warning'
                          }
                        >
                          {commission.payoutStatus}
                        </Badge>
                      </TableCell>
                      <TableCell>
                        {commission.payoutDate ? formatIndianDate(commission.payoutDate) : '-'}
                        {commission.payoutReference ? ` · ${commission.payoutReference}` : ''}
                      </TableCell>
                      <TableCell>
                        <Can anyOf="reception:manage:referralpayout">
                          <div style={{ display: 'flex', gap: 6 }}>
                            {commission.payoutStatus === 'pending' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `commission:${commission.id}`}
                                onClick={() => void updateCommissionStatus(commission, 'approved')}
                              >
                                Approve
                              </Button>
                            ) : null}
                            {commission.payoutStatus !== 'paid' && commission.payoutStatus !== 'cancelled' ? (
                              <Button
                                size="sm"
                                disabled={busy === `commission:${commission.id}`}
                                onClick={() => void updateCommissionStatus(commission, 'paid')}
                              >
                                Mark paid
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
        </Can>
      </Stack>
      <PrintableDocumentModal doc={printDoc} onClose={() => setPrintDoc(null)} />
    </ContentPanel>
  );
}
