'use client';

import { useCallback, useEffect, useMemo, useState } from 'react';
import { Badge, Button, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';
import { HrPrintSheet } from './HrPrintSheet';
import { HrSearchSelect } from './HrSearchSelect';
import { asArray, cleanBody, dayOffset, staffOptions, type HrApiFetch, type HrRow } from './HrShared';

export function HrConsultantPanel({ apiFetch, employees }: { apiFetch: HrApiFetch; employees: HrRow[] }) {
  const [consultants, setConsultants] = useState<HrRow[]>([]);
  const [payouts, setPayouts] = useState<HrRow[]>([]);
  const [sessions, setSessions] = useState<HrRow[]>([]);
  const [templates, setTemplates] = useState<HrRow[]>([]);
  const [selectedId, setSelectedId] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [printStatement, setPrintStatement] = useState<HrRow | null>(null);

  const [form, setForm] = useState({
    employeeId: '',
    doctorName: '',
    registrationNumber: '',
    qualification: '',
    specialty: '',
    department: '',
    consultantType: 'VISITING',
    opdDays: '',
    sessionsPerWeek: '2',
    sessionFee: '1500',
    consultationSharePct: '20',
    tdsPct: '10',
    billingServiceCode: '',
    scheduleTemplateId: '',
    contractRef: '',
    contractStart: dayOffset(0),
    contractEnd: dayOffset(365),
    pan: '',
    bankAccountNumber: '',
    bankIfsc: '',
    bankName: '',
    phone: '',
    email: '',
    notes: '',
  });
  const [sessionForm, setSessionForm] = useState({
    sessionDate: dayOffset(0),
    startTime: '09:00',
    endTime: '12:00',
    sessionType: 'OPD',
    room: '',
    tokenCap: '30',
    feeAmount: '',
    notes: '',
  });
  const [payoutForm, setPayoutForm] = useState({
    periodStart: dayOffset(-30),
    periodEnd: dayOffset(0),
    sessionsCount: '',
    consultationGross: '0',
    otherDeductions: '0',
    invoiceRef: '',
    notes: '',
  });

  const load = useCallback(async () => {
    try {
      const [c, p] = await Promise.all([
        apiFetch<HrRow[]>('/hr/consultants'),
        apiFetch<HrRow[]>('/hr/consultants/payouts').catch(() => [] as HrRow[]),
      ]);
      setConsultants(asArray(c));
      setPayouts(asArray(p));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load consultants');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    void apiFetch<HrRow[]>('/schedules/templates')
      .then((rows) => setTemplates(asArray(rows)))
      .catch(() => setTemplates([]));
  }, [apiFetch, load]);

  const loadSessions = useCallback(async () => {
    if (!selectedId) {
      setSessions([]);
      return;
    }
    try {
      const rows = await apiFetch<HrRow[]>(`/hr/consultants/${selectedId}/sessions`);
      setSessions(asArray(rows));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load sessions');
    }
  }, [apiFetch, selectedId]);

  useEffect(() => {
    void loadSessions();
  }, [loadSessions]);

  async function run(action: () => Promise<unknown>, message: string) {
    setBusy(true);
    setError(null);
    try {
      await action();
      setNotice(message);
      await load();
      await loadSessions();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Action failed');
    } finally {
      setBusy(false);
    }
  }

  const selected = consultants.find((c) => String(c.id) === selectedId) ?? null;
  const templateOptions = useMemo(
    () =>
      templates.map((t) => ({
        value: String(t.id ?? ''),
        label: `${String(t.doctorId ?? '').slice(0, 8)} / weekday ${String(t.weekday ?? '')} ${String(t.startTime ?? '')}-${String(t.endTime ?? '')}`,
        hint: [t.sessionType, t.departmentId].filter(Boolean).join(' / '),
      })),
    [templates],
  );

  async function openStatement(payoutId: string) {
    setError(null);
    try {
      const statement = await apiFetch<HrRow>(`/hr/consultants/payouts/${payoutId}/statement`);
      setPrintStatement(statement);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load payout statement');
    }
  }

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
        <Button variant="outline" loading={busy} onClick={() => void load()}>
          Refresh
        </Button>
      </div>

      <Can anyOf="hr:write:hr">
        <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
          <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Onboard visiting consultant</h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
            <div style={{ width: 240 }}>
              <HrSearchSelect
                label="Link staff"
                value={form.employeeId}
                onChange={(value) => {
                  const emp = employees.find((e) => String(e.id) === value);
                  setForm({
                    ...form,
                    employeeId: value,
                    doctorName: form.doctorName || String(emp?.name ?? ''),
                    registrationNumber: form.registrationNumber || String(emp?.licenseNumber ?? ''),
                    department: form.department || String(emp?.department ?? ''),
                    email: form.email || String(emp?.email ?? ''),
                    phone: form.phone || String(emp?.phone ?? ''),
                  });
                }}
                options={staffOptions(employees)}
                placeholder="Optional staff link"
              />
            </div>
            <div style={{ width: 200 }}>
              <Input label="Doctor name" value={form.doctorName} onChange={(e) => setForm({ ...form, doctorName: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Registration no." value={form.registrationNumber} onChange={(e) => setForm({ ...form, registrationNumber: e.target.value })} />
            </div>
            <div style={{ width: 200 }}>
              <Input label="Qualification" value={form.qualification} onChange={(e) => setForm({ ...form, qualification: e.target.value })} />
            </div>
            <div style={{ width: 160 }}>
              <Input label="Specialty" value={form.specialty} onChange={(e) => setForm({ ...form, specialty: e.target.value })} />
            </div>
            <div style={{ width: 160 }}>
              <Input label="Department" value={form.department} onChange={(e) => setForm({ ...form, department: e.target.value })} />
            </div>
            <div style={{ width: 130 }}>
              <Select label="Type" value={form.consultantType} onChange={(e) => setForm({ ...form, consultantType: e.target.value })}>
                <option value="VISITING">VISITING</option>
                <option value="FULL_TIME">FULL_TIME</option>
                <option value="PART_TIME">PART_TIME</option>
              </Select>
            </div>
            <div style={{ width: 180 }}>
              <Input label="OPD days" value={form.opdDays} onChange={(e) => setForm({ ...form, opdDays: e.target.value })} placeholder="Mon, Wed, Fri" />
            </div>
            <div style={{ width: 110 }}>
              <Input label="Sessions/week" type="number" value={form.sessionsPerWeek} onChange={(e) => setForm({ ...form, sessionsPerWeek: e.target.value })} />
            </div>
            <div style={{ width: 120 }}>
              <Input label="Session fee" type="number" value={form.sessionFee} onChange={(e) => setForm({ ...form, sessionFee: e.target.value })} />
            </div>
            <div style={{ width: 130 }}>
              <Input label="Consultation share %" type="number" value={form.consultationSharePct} onChange={(e) => setForm({ ...form, consultationSharePct: e.target.value })} />
            </div>
            <div style={{ width: 100 }}>
              <Input label="TDS 194J %" type="number" value={form.tdsPct} onChange={(e) => setForm({ ...form, tdsPct: e.target.value })} />
            </div>
            <div style={{ width: 160 }}>
              <Input label="Billing service code" value={form.billingServiceCode} onChange={(e) => setForm({ ...form, billingServiceCode: e.target.value })} />
            </div>
            <div style={{ width: 220 }}>
              <HrSearchSelect
                label="Schedule template"
                value={form.scheduleTemplateId}
                onChange={(value) => setForm({ ...form, scheduleTemplateId: value })}
                options={templateOptions}
                placeholder="Optional schedule link"
              />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Contract ref" value={form.contractRef} onChange={(e) => setForm({ ...form, contractRef: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Contract start" type="date" value={form.contractStart} onChange={(e) => setForm({ ...form, contractStart: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Contract end" type="date" value={form.contractEnd} onChange={(e) => setForm({ ...form, contractEnd: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="PAN" value={form.pan} onChange={(e) => setForm({ ...form, pan: e.target.value })} />
            </div>
            <div style={{ width: 170 }}>
              <Input label="Bank account" value={form.bankAccountNumber} onChange={(e) => setForm({ ...form, bankAccountNumber: e.target.value })} />
            </div>
            <div style={{ width: 130 }}>
              <Input label="IFSC" value={form.bankIfsc} onChange={(e) => setForm({ ...form, bankIfsc: e.target.value })} />
            </div>
            <div style={{ width: 170 }}>
              <Input label="Bank name" value={form.bankName} onChange={(e) => setForm({ ...form, bankName: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Phone" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
            </div>
            <div style={{ width: 190 }}>
              <Input label="Email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
            </div>
            <div style={{ width: 220 }}>
              <Input label="Notes" value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} />
            </div>
            <Button
              loading={busy}
              disabled={!form.doctorName.trim()}
              onClick={() =>
                void run(
                  () =>
                    apiFetch('/hr/consultants', {
                      method: 'POST',
                      body: JSON.stringify(
                        cleanBody({
                          ...form,
                          employeeId: form.employeeId || undefined,
                          scheduleTemplateId: form.scheduleTemplateId || undefined,
                          sessionsPerWeek: Number(form.sessionsPerWeek) || 2,
                          sessionFee: Number(form.sessionFee) || 0,
                          consultationSharePct: Number(form.consultationSharePct) || 0,
                          tdsPct: Number(form.tdsPct) || 10,
                        }),
                      ),
                    }),
                  'Consultant onboarded',
                )
              }
            >
              Save consultant
            </Button>
          </div>
        </div>
      </Can>

      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>Consultant</TableHead>
            <TableHead>Specialty / department</TableHead>
            <TableHead>OPD / sessions</TableHead>
            <TableHead>Fee / share / TDS</TableHead>
            <TableHead>Contract</TableHead>
            <TableHead>Onboarding</TableHead>
            <TableHead>Actions</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {consultants.length === 0 ? (
            <TableRow>
              <TableCell colSpan={7}>No visiting consultants recorded.</TableCell>
            </TableRow>
          ) : (
            consultants.map((c) => (
              <TableRow key={String(c.id)}>
                <TableCell>
                  <div style={{ fontWeight: 600 }}>{String(c.doctorName ?? '')}</div>
                  <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                    {String(c.registrationNumber ?? '-')} / {String(c.consultantType ?? '')}
                  </div>
                </TableCell>
                <TableCell>
                  {String(c.specialty ?? '-')}
                  <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{String(c.department ?? '-')}</div>
                </TableCell>
                <TableCell>
                  {String(c.opdDays ?? '-')} / {String(c.sessionsPerWeek ?? 0)} per week
                </TableCell>
                <TableCell>
                  {String(c.sessionFee ?? 0)} / {String(c.consultationSharePct ?? 0)}% / {String(c.tdsPct ?? 0)}%
                </TableCell>
                <TableCell>
                  {String(c.contractRef ?? '-')}
                  <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                    {String(c.contractStart ?? '-')} to {String(c.contractEnd ?? '-')}
                  </div>
                </TableCell>
                <TableCell>
                  <Badge variant={c.onboardingStatus === 'COMPLETE' ? 'success' : c.onboardingStatus === 'IN_PROGRESS' ? 'information' : 'warning'}>
                    {String(c.onboardingStatus ?? 'PENDING')}
                  </Badge>
                </TableCell>
                <TableCell>
                  <Button size="sm" variant="outline" onClick={() => setSelectedId(String(c.id))}>
                    Manage
                  </Button>
                </TableCell>
              </TableRow>
            ))
          )}
        </TableBody>
      </Table>

      {selected ? (
        <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
          <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>
            {String(selected.doctorName)} - onboarding, sessions & payouts
          </h3>
          <div style={{ display: 'grid', gap: 12 }}>
            <div>
              <h4 style={{ margin: '0 0 6px', fontSize: 13 }}>Onboarding checklist</h4>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Item</TableHead>
                    <TableHead>Mandatory</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead>Completed</TableHead>
                    <TableHead>Document</TableHead>
                    <TableHead>Actions</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {(selected.onboardingItems ?? []).map((item: HrRow) => (
                    <TableRow key={String(item.id)}>
                      <TableCell>{String(item.itemName ?? item.itemCode ?? '')}</TableCell>
                      <TableCell>{item.mandatory ? 'Yes' : 'No'}</TableCell>
                      <TableCell>
                        <Badge variant={item.status === 'COMPLETED' ? 'success' : item.status === 'IN_PROGRESS' ? 'information' : 'warning'}>
                          {String(item.status ?? 'PENDING')}
                        </Badge>
                      </TableCell>
                      <TableCell>{String(item.completedOn ?? '-')}</TableCell>
                      <TableCell>{String(item.documentRef ?? '-')}</TableCell>
                      <TableCell>
                        <Can anyOf="hr:write:hr">
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={busy}
                            onClick={() =>
                              void run(
                                () =>
                                  apiFetch(`/hr/consultants/${String(selected.id)}/onboarding/${String(item.id)}`, {
                                    method: 'PATCH',
                                    body: JSON.stringify({ status: item.status === 'COMPLETED' ? 'PENDING' : 'COMPLETED' }),
                                  }),
                                'Onboarding updated',
                              )
                            }
                          >
                            {item.status === 'COMPLETED' ? 'Reopen' : 'Complete'}
                          </Button>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </div>

            <div>
              <h4 style={{ margin: '0 0 6px', fontSize: 13 }}>OPD sessions</h4>
              <Can anyOf="hr:write:hr">
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 8 }}>
                  <div style={{ width: 150 }}>
                    <Input label="Session date" type="date" value={sessionForm.sessionDate} onChange={(e) => setSessionForm({ ...sessionForm, sessionDate: e.target.value })} />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input label="Start time" type="time" value={sessionForm.startTime} onChange={(e) => setSessionForm({ ...sessionForm, startTime: e.target.value })} />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input label="End time" type="time" value={sessionForm.endTime} onChange={(e) => setSessionForm({ ...sessionForm, endTime: e.target.value })} />
                  </div>
                  <div style={{ width: 120 }}>
                    <Select label="Session type" value={sessionForm.sessionType} onChange={(e) => setSessionForm({ ...sessionForm, sessionType: e.target.value })}>
                      <option value="OPD">OPD</option>
                      <option value="TELECONSULT">TELECONSULT</option>
                      <option value="PROCEDURE">PROCEDURE</option>
                    </Select>
                  </div>
                  <div style={{ width: 130 }}>
                    <Input label="Room" value={sessionForm.room} onChange={(e) => setSessionForm({ ...sessionForm, room: e.target.value })} />
                  </div>
                  <div style={{ width: 110 }}>
                    <Input label="Token cap" type="number" value={sessionForm.tokenCap} onChange={(e) => setSessionForm({ ...sessionForm, tokenCap: e.target.value })} />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input label="Fee amount" type="number" value={sessionForm.feeAmount} onChange={(e) => setSessionForm({ ...sessionForm, feeAmount: e.target.value })} />
                  </div>
                  <Button
                    loading={busy}
                    onClick={() =>
                      void run(
                        () =>
                          apiFetch(`/hr/consultants/${String(selected.id)}/sessions`, {
                            method: 'POST',
                            body: JSON.stringify({
                              sessionDate: sessionForm.sessionDate,
                              startTime: sessionForm.startTime,
                              endTime: sessionForm.endTime,
                              sessionType: sessionForm.sessionType,
                              room: sessionForm.room || undefined,
                              tokenCap: Number(sessionForm.tokenCap) || 30,
                              feeAmount: sessionForm.feeAmount ? Number(sessionForm.feeAmount) : undefined,
                              notes: sessionForm.notes || undefined,
                            }),
                          }),
                        'Session scheduled',
                      )
                    }
                  >
                    Add session
                  </Button>
                </div>
              </Can>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Date</TableHead>
                    <TableHead>Time</TableHead>
                    <TableHead>Type / room</TableHead>
                    <TableHead>Token cap</TableHead>
                    <TableHead>Fee</TableHead>
                    <TableHead>Status</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {sessions.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={6}>No sessions scheduled.</TableCell>
                    </TableRow>
                  ) : (
                    sessions.map((s) => (
                      <TableRow key={String(s.id)}>
                        <TableCell>{String(s.sessionDate ?? '')}</TableCell>
                        <TableCell>
                          {String(s.startTime ?? '')} - {String(s.endTime ?? '')}
                        </TableCell>
                        <TableCell>
                          {String(s.sessionType ?? '')} / {String(s.room ?? '-')}
                        </TableCell>
                        <TableCell>{String(s.tokenCap ?? '')}</TableCell>
                        <TableCell>{String(s.feeAmount ?? '')}</TableCell>
                        <TableCell>{String(s.status ?? '')}</TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </div>

            <div>
              <h4 style={{ margin: '0 0 6px', fontSize: 13 }}>Payouts & TDS 194J</h4>
              <Can anyOf="hr:write:hr">
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 8 }}>
                  <div style={{ width: 150 }}>
                    <Input label="Payout from" type="date" value={payoutForm.periodStart} onChange={(e) => setPayoutForm({ ...payoutForm, periodStart: e.target.value })} />
                  </div>
                  <div style={{ width: 150 }}>
                    <Input label="Payout to" type="date" value={payoutForm.periodEnd} onChange={(e) => setPayoutForm({ ...payoutForm, periodEnd: e.target.value })} />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input label="Sessions override" type="number" value={payoutForm.sessionsCount} onChange={(e) => setPayoutForm({ ...payoutForm, sessionsCount: e.target.value })} />
                  </div>
                  <div style={{ width: 150 }}>
                    <Input label="Consultation gross" type="number" value={payoutForm.consultationGross} onChange={(e) => setPayoutForm({ ...payoutForm, consultationGross: e.target.value })} />
                  </div>
                  <div style={{ width: 130 }}>
                    <Input label="Other deductions" type="number" value={payoutForm.otherDeductions} onChange={(e) => setPayoutForm({ ...payoutForm, otherDeductions: e.target.value })} />
                  </div>
                  <div style={{ width: 150 }}>
                    <Input label="Invoice ref" value={payoutForm.invoiceRef} onChange={(e) => setPayoutForm({ ...payoutForm, invoiceRef: e.target.value })} />
                  </div>
                  <Button
                    loading={busy}
                    onClick={() =>
                      void run(
                        () =>
                          apiFetch(`/hr/consultants/${String(selected.id)}/payouts`, {
                            method: 'POST',
                            body: JSON.stringify({
                              periodStart: payoutForm.periodStart,
                              periodEnd: payoutForm.periodEnd,
                              sessionsCount: payoutForm.sessionsCount ? Number(payoutForm.sessionsCount) : undefined,
                              consultationGross: Number(payoutForm.consultationGross) || 0,
                              otherDeductions: Number(payoutForm.otherDeductions) || 0,
                              invoiceRef: payoutForm.invoiceRef || undefined,
                            }),
                          }),
                        'Payout generated',
                      )
                    }
                  >
                    Generate payout
                  </Button>
                </div>
              </Can>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Consultant</TableHead>
                    <TableHead>Period</TableHead>
                    <TableHead>Sessions</TableHead>
                    <TableHead>Session fees</TableHead>
                    <TableHead>Share</TableHead>
                    <TableHead>TDS 194J</TableHead>
                    <TableHead>Net payout</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead>Actions</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {payouts.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={9}>No consultant payouts yet.</TableCell>
                    </TableRow>
                  ) : (
                    payouts.map((p) => (
                      <TableRow key={String(p.id)}>
                        <TableCell>{String(p.consultantName ?? '')}</TableCell>
                        <TableCell>
                          {String(p.periodStart ?? '')} to {String(p.periodEnd ?? '')}
                        </TableCell>
                        <TableCell>{String(p.sessionsCount ?? '')}</TableCell>
                        <TableCell>{String(p.sessionFeeTotal ?? '')}</TableCell>
                        <TableCell>{String(p.consultationShareAmount ?? '')}</TableCell>
                        <TableCell>
                          {String(p.tdsAmount ?? '')} ({String(p.tdsRate ?? '')}%)
                        </TableCell>
                        <TableCell>{String(p.netPayout ?? '')}</TableCell>
                        <TableCell>
                          <Badge variant={p.status === 'PAID' ? 'success' : p.status === 'APPROVED' ? 'information' : 'warning'}>{String(p.status ?? '')}</Badge>
                        </TableCell>
                        <TableCell>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            <Button size="sm" variant="outline" onClick={() => void openStatement(String(p.id))}>
                              Print statement
                            </Button>
                            <Can anyOf="hr:write:hr">
                              {p.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy}
                                  onClick={() => void run(() => apiFetch(`/hr/consultants/payouts/${String(p.id)}/approve`, { method: 'POST', body: '{}' }), 'Payout approved')}
                                >
                                  Approve
                                </Button>
                              ) : null}
                              {p.status === 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy}
                                  onClick={() => void run(() => apiFetch(`/hr/consultants/payouts/${String(p.id)}/pay`, { method: 'POST', body: '{}' }), 'Payout marked paid')}
                                >
                                  Mark paid
                                </Button>
                              ) : null}
                            </Can>
                          </div>
                        </TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </div>
          </div>
        </div>
      ) : null}

      {printStatement ? (
        <HrPrintSheet title="Consultant payout statement" onClose={() => setPrintStatement(null)}>
          <h2 style={{ marginTop: 0 }}>{String(printStatement.hospitalName ?? 'Hospital')}</h2>
          <h3>Visiting Consultant Payout Statement</h3>
          <p>
            <strong>Consultant:</strong> {String(printStatement.consultant?.doctorName ?? '')} ({String(printStatement.consultant?.registrationNumber ?? '-')})
            <br />
            <strong>Period:</strong> {String(printStatement.payout?.periodStart ?? '')} to {String(printStatement.payout?.periodEnd ?? '')}
            <br />
            <strong>PAN:</strong> {String(printStatement.consultant?.pan ?? '-')} | <strong>TDS section:</strong> {String(printStatement.payout?.tdsSection ?? '194J')}
          </p>
          <table style={{ width: '100%', borderCollapse: 'collapse', marginBottom: 12 }}>
            <tbody>
              {[
                ['Sessions', printStatement.payout?.sessionsCount],
                ['Session fee total', printStatement.payout?.sessionFeeTotal],
                ['Consultation gross', printStatement.payout?.consultationGross],
                ['Consultation share', printStatement.payout?.consultationShareAmount],
                ['TDS 194J', `${printStatement.payout?.tdsAmount} (${printStatement.payout?.tdsRate}%)`],
                ['Other deductions', printStatement.payout?.otherDeductions],
                ['Net payout', printStatement.payout?.netPayout],
              ].map(([label, value]) => (
                <tr key={String(label)}>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(label)}</td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(value ?? '')}</td>
                </tr>
              ))}
            </tbody>
          </table>
          <h4>Sessions</h4>
          <table style={{ width: '100%', borderCollapse: 'collapse' }}>
            <thead>
              <tr>
                <th style={{ border: '1px solid #999', padding: 4, textAlign: 'left' }}>Date</th>
                <th style={{ border: '1px solid #999', padding: 4, textAlign: 'left' }}>Time</th>
                <th style={{ border: '1px solid #999', padding: 4, textAlign: 'left' }}>Type</th>
                <th style={{ border: '1px solid #999', padding: 4, textAlign: 'left' }}>Fee</th>
              </tr>
            </thead>
            <tbody>
              {(printStatement.sessions ?? []).map((s: HrRow) => (
                <tr key={String(s.id)}>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(s.sessionDate ?? '')}</td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>
                    {String(s.startTime ?? '')} - {String(s.endTime ?? '')}
                  </td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(s.sessionType ?? '')}</td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(s.feeAmount ?? '')}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </HrPrintSheet>
      ) : null}
    </Stack>
  );
}
