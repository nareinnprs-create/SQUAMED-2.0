'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, ContentPanel, Input, PageHeader, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { PageSkeleton } from '@/components/ux/page-skeleton';
import { statusLabel } from '@/lib/labels';
import { HrDepthPanel } from './HrDepthPanel';
import { HrIndiaPanel } from './HrIndiaPanel';

type Row = Record<string, unknown>;
type Tab =
  | 'roster'
  | 'schedule'
  | 'attendance'
  | 'leave'
  | 'credentials'
  | 'staff'
  | 'payroll'
  | 'biometric'
  | 'privileges'
  | 'training'
  | 'appraisals'
  | 'self'
  | 'organogram'
  | 'consultants'
  | 'credentialing'
  | 'statutory'
  | 'statutory-payroll'
  | 'coverage'
  | 'wellness';
const DEPTH_TABS = new Set<Tab>(['payroll', 'biometric', 'privileges', 'training', 'appraisals', 'self']);
const INDIA_TABS = new Set<Tab>(['organogram', 'consultants', 'credentialing', 'statutory', 'statutory-payroll', 'coverage', 'wellness']);

const TABS: Array<{ id: Tab; label: string }> = [
  { id: 'roster', label: 'Roster & shifts' },
  { id: 'schedule', label: 'Schedule by staff/department' },
  { id: 'attendance', label: 'Attendance' },
  { id: 'leave', label: 'Leave & balances' },
  { id: 'credentials', label: 'Credentials & expiry' },
  { id: 'staff', label: 'Staff directory' },
  { id: 'organogram', label: 'Organogram & seats' },
  { id: 'consultants', label: 'Visiting consultants' },
  { id: 'payroll', label: 'Payroll & statutory' },
  { id: 'statutory', label: 'Statutory outputs, bank file & payslips' },
  { id: 'statutory-payroll', label: 'India statutory payroll (PF/ESI/PT/TDS)' },
  { id: 'credentialing', label: 'Credentialing enforcement' },
  { id: 'biometric', label: 'Biometric attendance' },
  { id: 'coverage', label: 'Biometric devices & ward coverage' },
  { id: 'privileges', label: 'Credentialing & privileging' },
  { id: 'training', label: 'Training' },
  { id: 'appraisals', label: 'Appraisals' },
  { id: 'wellness', label: 'Staff health, indemnity & exit' },
  { id: 'self', label: 'My self-service' },
];

function tracked<T>(failures: string[], promise: Promise<T>, fallback: T): Promise<T> {
  return promise.catch((e) => {
    failures.push(e instanceof Error ? e.message : 'Request failed');
    return fallback;
  });
}

function localDate(date: Date): string {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
}

function dayOffset(days: number): string {
  const now = new Date();
  return localDate(new Date(now.getFullYear(), now.getMonth(), now.getDate() + days));
}

function mondayOf(dateText: string): string {
  const date = new Date(`${dateText}T00:00:00`);
  if (Number.isNaN(date.getTime())) return dateText;
  const day = date.getDay();
  const diff = day === 0 ? -6 : 1 - day;
  return localDate(new Date(date.getFullYear(), date.getMonth(), date.getDate() + diff));
}

export function HrWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState<Tab>('roster');
  const [employees, setEmployees] = useState<Row[]>([]);
  const [rosters, setRosters] = useState<Row[]>([]);
  const [selectedRosterId, setSelectedRosterId] = useState('');
  const [schedule, setSchedule] = useState<Row[]>([]);
  const [attendance, setAttendance] = useState<Row[]>([]);
  const [leaves, setLeaves] = useState<Row[]>([]);
  const [balances, setBalances] = useState<Row[]>([]);
  const [credentials, setCredentials] = useState<Row[]>([]);
  const [alerts, setAlerts] = useState<Row[]>([]);
  const [wards, setWards] = useState<Array<{ id: string; name: string; code?: string | null }>>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);

  const [scheduleFilter, setScheduleFilter] = useState({ from: dayOffset(-7), to: dayOffset(7), employeeId: '', department: '' });
  const [attendanceDate, setAttendanceDate] = useState(() => localDate(new Date()));
  const [balanceYear, setBalanceYear] = useState(String(new Date().getFullYear()));

  const [rosterForm, setRosterForm] = useState({ weekStart: mondayOf(localDate(new Date())), wardId: '' });
  const [shiftForm, setShiftForm] = useState({ employeeId: '', shiftDate: localDate(new Date()), shiftCode: 'EARLY', role: 'NURSE' });
  const [attendanceForm, setAttendanceForm] = useState({ employeeId: '', status: 'PRESENT' });
  const [punchForm, setPunchForm] = useState({ employeeId: '' });
  const [leaveForm, setLeaveForm] = useState({ employeeId: '', leaveType: 'CASUAL', fromDate: localDate(new Date()), toDate: localDate(new Date()), reason: '' });
  const [balanceForm, setBalanceForm] = useState({ employeeId: '', leaveType: 'CASUAL', year: String(new Date().getFullYear()), entitledDays: '12' });
  const [credentialForm, setCredentialForm] = useState({ employeeId: '', credentialType: 'MEDICAL_REGISTRATION', identifier: '', expiresOn: dayOffset(60) });

  const employeeName = useCallback(
    (id: unknown) => {
      const employee = employees.find((e) => String(e.id) === String(id));
      return employee ? `${String(employee.name ?? '')} (${String(employee.code ?? '')})` : String(id ?? '').slice(0, 8);
    },
    [employees],
  );

  const load = useCallback(async () => {
    setBusy(true);
    setLoading(true);
    const failures: string[] = [];
    try {
      const scheduleQuery = new URLSearchParams();
      if (scheduleFilter.from) scheduleQuery.set('from', scheduleFilter.from);
      if (scheduleFilter.to) scheduleQuery.set('to', scheduleFilter.to);
      if (scheduleFilter.employeeId) scheduleQuery.set('employeeId', scheduleFilter.employeeId);
      if (scheduleFilter.department) scheduleQuery.set('department', scheduleFilter.department);
      const [emp, ros, sch, att, lv, bal, cred, alrt] = await Promise.all([
        tracked(failures, apiFetch<Row[]>('/hr/employees'), [] as Row[]),
        tracked(failures, apiFetch<Row[]>('/hr/rosters'), [] as Row[]),
        tracked(failures, apiFetch<Row[]>(`/hr/shifts?${scheduleQuery.toString()}`), [] as Row[]),
        tracked(failures, apiFetch<Row[]>(`/hr/attendance?date=${encodeURIComponent(attendanceDate)}`), [] as Row[]),
        tracked(failures, apiFetch<Row[]>('/hr/leave'), [] as Row[]),
        tracked(failures, apiFetch<Row[]>(`/hr/leave/balances?year=${encodeURIComponent(balanceYear)}`), [] as Row[]),
        tracked(failures, apiFetch<Row[]>('/hr/credentials'), [] as Row[]),
        tracked(failures, apiFetch<Row[]>('/hr/credentials/alerts?days=30'), [] as Row[]),
      ]);
      setEmployees(emp ?? []);
      setRosters(ros ?? []);
      setSchedule(sch ?? []);
      setAttendance(att ?? []);
      setLeaves(lv ?? []);
      setBalances(bal ?? []);
      setCredentials(cred ?? []);
      setAlerts(alrt ?? []);
      setError(failures[0] ?? null);
      setSelectedRosterId((current) => current || (ros && ros.length > 0 ? String(ros[0].id ?? '') : ''));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load workforce data');
    } finally {
      setBusy(false);
      setLoading(false);
    }
  }, [apiFetch, attendanceDate, balanceYear, scheduleFilter]);

  useEffect(() => {
    void load();
  }, [load]);

  useEffect(() => {
    void apiFetch<Array<{ id: string; name: string; code?: string | null }>>('/beds/wards')
      .then((rows) => setWards(Array.isArray(rows) ? rows : []))
      .catch(() => setWards([]));
  }, [apiFetch]);

  async function run(action: () => Promise<unknown>, message: string) {
    setBusy(true);
    setError(null);
    try {
      await action();
      setNotice(message);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Action failed');
    } finally {
      setBusy(false);
    }
  }

  function cleanForm(form: Record<string, string>): Record<string, unknown> {
    const body: Record<string, unknown> = {};
    for (const [key, value] of Object.entries(form)) {
      if (value.trim() !== '') body[key] = value.trim();
    }
    return body;
  }

  const selectedRoster = rosters.find((r) => String(r.id) === selectedRosterId) ?? null;
  const selectedShifts = Array.isArray(selectedRoster?.shifts) ? (selectedRoster?.shifts as Row[]) : [];

  const employeeOptions = (
    <>
      <option value="">Select staff</option>
      {employees.map((employee) => (
        <option key={String(employee.id)} value={String(employee.id)}>
          {String(employee.name ?? employee.code ?? employee.id)} ({String(employee.code ?? '')})
        </option>
      ))}
    </>
  );

  if (loading && employees.length === 0 && rosters.length === 0) {
    return (
      <div style={{ padding: 24 }}>
        <PageSkeleton />
      </div>
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('HR & workforce')}
        description={t('Rosters, shift scheduling, attendance, leave balances and clinical credential expiry.')}
        actions={
          <Button variant="outline" loading={busy} onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <StatusIndicator tone="critical" label={error} />
          <Button size="sm" variant="outline" onClick={() => void load()}>
            {t('Retry')}
          </Button>
        </div>
      ) : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginBottom: 12, flexWrap: 'wrap' }}>
            <div style={{ width: 260 }}>
              <Select label="Workforce area" value={tab} onChange={(e) => setTab(e.target.value as Tab)}>
                {TABS.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.label}
                  </option>
                ))}
              </Select>
            </div>
          </div>

          {DEPTH_TABS.has(tab) ? <HrDepthPanel apiFetch={apiFetch} tab={tab} employees={employees} /> : null}
          {INDIA_TABS.has(tab) ? <HrIndiaPanel apiFetch={apiFetch} tab={tab} employees={employees} /> : null}

          {tab === 'roster' ? (
            <Stack gap={12}>
              <Can anyOf="hr:write:hr">
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <div style={{ width: 180 }}>
                    <Input label="Week start (Mon)" type="date" value={rosterForm.weekStart} onChange={(e) => setRosterForm({ ...rosterForm, weekStart: e.target.value })} />
                  </div>
                  <div style={{ width: 220 }}>
                    <Select label="Ward (optional)" value={rosterForm.wardId} onChange={(e) => setRosterForm({ ...rosterForm, wardId: e.target.value })}>
                      <option value="">All wards</option>
                      {wards.map((ward) => (
                        <option key={ward.id} value={ward.id}>
                          {ward.name}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <Button
                    loading={busy}
                    onClick={() => void run(() => apiFetch('/hr/rosters', { method: 'POST', body: JSON.stringify(cleanForm(rosterForm)) }), 'Roster week created')}
                  >
                    Create roster week
                  </Button>
                </div>
              </Can>

              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                <div style={{ width: 320 }}>
                  <Select label="Roster" value={selectedRosterId} onChange={(e) => setSelectedRosterId(e.target.value)}>
                    <option value="">Select roster</option>
                    {rosters.map((roster) => (
                      <option key={String(roster.id)} value={String(roster.id)}>
                        Week {String(roster.weekStart)} — {statusLabel(String(roster.status ?? ''))}
                      </option>
                    ))}
                  </Select>
                </div>
                <Can anyOf="hr:write:hr">
                  <Button
                    variant="outline"
                    disabled={!selectedRosterId}
                    loading={busy}
                    onClick={() => void run(() => apiFetch(`/hr/rosters/${selectedRosterId}/publish`, { method: 'POST', body: '{}' }), 'Roster published')}
                  >
                    Publish roster
                  </Button>
                </Can>
              </div>

              <Can anyOf="hr:write:hr">
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <div style={{ width: 240 }}>
                    <Select label={t('Staff')} value={shiftForm.employeeId} onChange={(e) => setShiftForm({ ...shiftForm, employeeId: e.target.value })}>
                      {employeeOptions}
                    </Select>
                  </div>
                  <div style={{ width: 160 }}>
                    <Input label="Shift date" type="date" value={shiftForm.shiftDate} onChange={(e) => setShiftForm({ ...shiftForm, shiftDate: e.target.value })} />
                  </div>
                  <div style={{ width: 140 }}>
                    <Select label={t('Shift')} value={shiftForm.shiftCode} onChange={(e) => setShiftForm({ ...shiftForm, shiftCode: e.target.value })}>
                      <option value="EARLY">{statusLabel('EARLY')}</option>
                      <option value="LATE">{statusLabel('LATE')}</option>
                      <option value="NIGHT">{statusLabel('NIGHT')}</option>
                    </Select>
                  </div>
                  <div style={{ width: 160 }}>
                    <Input label={t('Role')} value={shiftForm.role} onChange={(e) => setShiftForm({ ...shiftForm, role: e.target.value })} />
                  </div>
                  <Button
                    loading={busy}
                    disabled={!selectedRosterId || !shiftForm.employeeId}
                    onClick={() =>
                      void run(
                        () => apiFetch(`/hr/rosters/${selectedRosterId}/shifts`, { method: 'POST', body: JSON.stringify(cleanForm(shiftForm)) }),
                        'Shift assigned',
                      )
                    }
                  >
                    Assign shift
                  </Button>
                </div>
              </Can>

              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Staff')}</TableHead>
                    <TableHead>{t('Date')}</TableHead>
                    <TableHead>{t('Shift')}</TableHead>
                    <TableHead>{t('Role')}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {selectedShifts.length === 0 ? (
                    <TableRow>
                      <TableCell>No shifts assigned in this roster yet.</TableCell>
                    </TableRow>
                  ) : (
                    selectedShifts.map((shift, index) => (
                      <TableRow key={String(shift.id ?? index)}>
                        <TableCell>{employeeName(shift.employeeId)}</TableCell>
                        <TableCell>{String(shift.shiftDate ?? '')}</TableCell>
                        <TableCell>{statusLabel(String(shift.shiftCode ?? ''))}</TableCell>
                        <TableCell>{String(shift.role ?? '')}</TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </Stack>
          ) : null}

          {tab === 'schedule' ? (
            <Stack gap={12}>
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                <div style={{ width: 150 }}>
                  <Input label={t('From')} type="date" value={scheduleFilter.from} onChange={(e) => setScheduleFilter({ ...scheduleFilter, from: e.target.value })} />
                </div>
                <div style={{ width: 150 }}>
                  <Input label={t('To')} type="date" value={scheduleFilter.to} onChange={(e) => setScheduleFilter({ ...scheduleFilter, to: e.target.value })} />
                </div>
                <div style={{ width: 240 }}>
                  <Select label={t('Staff')} value={scheduleFilter.employeeId} onChange={(e) => setScheduleFilter({ ...scheduleFilter, employeeId: e.target.value })}>
                    <option value="">All staff</option>
                    {employees.map((employee) => (
                      <option key={String(employee.id)} value={String(employee.id)}>
                        {String(employee.name ?? employee.code ?? employee.id)}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 180 }}>
                  <Input label={t('Department')} value={scheduleFilter.department} onChange={(e) => setScheduleFilter({ ...scheduleFilter, department: e.target.value })} />
                </div>
                <Button variant="outline" loading={busy} onClick={() => void load()}>
                  Apply
                </Button>
              </div>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Staff')}</TableHead>
                    <TableHead>{t('Department')}</TableHead>
                    <TableHead>{t('Date')}</TableHead>
                    <TableHead>{t('Shift')}</TableHead>
                    <TableHead>{t('Role')}</TableHead>
                    <TableHead>Roster status</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {schedule.length === 0 ? (
                    <TableRow>
                      <TableCell>No scheduled shifts in this range.</TableCell>
                    </TableRow>
                  ) : (
                    schedule.map((row, index) => (
                      <TableRow key={String(row.id ?? index)}>
                        <TableCell>{String(row.employeeName ?? employeeName(row.employeeId))}</TableCell>
                        <TableCell>{String(row.department ?? '—')}</TableCell>
                        <TableCell>{String(row.shiftDate ?? '')}</TableCell>
                        <TableCell>{statusLabel(String(row.shiftCode ?? ''))}</TableCell>
                        <TableCell>{String(row.role ?? '')}</TableCell>
                        <TableCell>{row.rosterStatus ? statusLabel(String(row.rosterStatus)) : '—'}</TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </Stack>
          ) : null}

          {tab === 'attendance' ? (
            <Stack gap={12}>
              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                <div style={{ width: 160 }}>
                  <Input label="Work date" type="date" value={attendanceDate} onChange={(e) => setAttendanceDate(e.target.value)} />
                </div>
              </div>
              <Can anyOf="hr:write:hr">
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <div style={{ width: 240 }}>
                    <Select label="Staff to mark" value={attendanceForm.employeeId} onChange={(e) => setAttendanceForm({ ...attendanceForm, employeeId: e.target.value })}>
                      {employeeOptions}
                    </Select>
                  </div>
                  <div style={{ width: 150 }}>
                    <Select label={t('Status')} value={attendanceForm.status} onChange={(e) => setAttendanceForm({ ...attendanceForm, status: e.target.value })}>
                      <option value="PRESENT">{statusLabel('PRESENT')}</option>
                      <option value="ABSENT">{statusLabel('ABSENT')}</option>
                      <option value="LEAVE">{statusLabel('LEAVE')}</option>
                      <option value="HALF_DAY">{statusLabel('HALF_DAY')}</option>
                    </Select>
                  </div>
                  <Button
                    loading={busy}
                    disabled={!attendanceForm.employeeId}
                    onClick={() =>
                      void run(
                        () =>
                          apiFetch('/hr/attendance', {
                            method: 'POST',
                            body: JSON.stringify({ employeeId: attendanceForm.employeeId, workDate: attendanceDate, status: attendanceForm.status }),
                          }),
                        'Attendance marked',
                      )
                    }
                  >
                    Mark attendance
                  </Button>
                  <div style={{ width: 240 }}>
                    <Select label="Staff to punch" value={punchForm.employeeId} onChange={(e) => setPunchForm({ employeeId: e.target.value })}>
                      {employeeOptions}
                    </Select>
                  </div>
                  <Button
                    variant="outline"
                    loading={busy}
                    disabled={!punchForm.employeeId}
                    onClick={() =>
                      void run(
                        () => apiFetch('/hr/attendance/check-in', { method: 'POST', body: JSON.stringify({ employeeId: punchForm.employeeId, workDate: attendanceDate }) }),
                        'Checked in',
                      )
                    }
                  >
                    {t('Check in')}
                  </Button>
                  <Button
                    variant="outline"
                    loading={busy}
                    disabled={!punchForm.employeeId}
                    onClick={() =>
                      void run(
                        () => apiFetch('/hr/attendance/check-out', { method: 'POST', body: JSON.stringify({ employeeId: punchForm.employeeId, workDate: attendanceDate }) }),
                        'Checked out',
                      )
                    }
                  >
                    {t('Check out')}
                  </Button>
                </div>
              </Can>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Staff')}</TableHead>
                    <TableHead>{t('Date')}</TableHead>
                    <TableHead>{t('Check in')}</TableHead>
                    <TableHead>{t('Check out')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {attendance.length === 0 ? (
                    <TableRow>
                      <TableCell>No attendance records for this date.</TableCell>
                    </TableRow>
                  ) : (
                    attendance.map((row, index) => (
                      <TableRow key={String(row.id ?? index)}>
                        <TableCell>{employeeName(row.employeeId)}</TableCell>
                        <TableCell>{String(row.workDate ?? '')}</TableCell>
                        <TableCell>{row.checkInAt ? String(row.checkInAt) : '—'}</TableCell>
                        <TableCell>{row.checkOutAt ? String(row.checkOutAt) : '—'}</TableCell>
                        <TableCell>{statusLabel(String(row.status ?? ''))}</TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </Stack>
          ) : null}

          {tab === 'leave' ? (
            <Stack gap={12}>
              <Can anyOf="hr:write:hr">
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <div style={{ width: 220 }}>
                    <Select label="Staff (leave)" value={leaveForm.employeeId} onChange={(e) => setLeaveForm({ ...leaveForm, employeeId: e.target.value })}>
                      {employeeOptions}
                    </Select>
                  </div>
                  <div style={{ width: 150 }}>
                    <Input label="Leave type" value={leaveForm.leaveType} onChange={(e) => setLeaveForm({ ...leaveForm, leaveType: e.target.value })} />
                  </div>
                  <div style={{ width: 150 }}>
                    <Input label="From date" type="date" value={leaveForm.fromDate} onChange={(e) => setLeaveForm({ ...leaveForm, fromDate: e.target.value })} />
                  </div>
                  <div style={{ width: 150 }}>
                    <Input label="To date" type="date" value={leaveForm.toDate} onChange={(e) => setLeaveForm({ ...leaveForm, toDate: e.target.value })} />
                  </div>
                  <div style={{ width: 180 }}>
                    <Input label={t('Reason')} value={leaveForm.reason} onChange={(e) => setLeaveForm({ ...leaveForm, reason: e.target.value })} />
                  </div>
                  <Button
                    loading={busy}
                    disabled={!leaveForm.employeeId}
                    onClick={() => void run(() => apiFetch('/hr/leave', { method: 'POST', body: JSON.stringify(cleanForm(leaveForm)) }), 'Leave requested')}
                  >
                    Apply leave
                  </Button>
                </div>
              </Can>

              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Staff')}</TableHead>
                    <TableHead>{t('Type')}</TableHead>
                    <TableHead>{t('From')}</TableHead>
                    <TableHead>{t('To')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead>{t('Actions')}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {leaves.length === 0 ? (
                    <TableRow>
                      <TableCell>No leave requests yet.</TableCell>
                    </TableRow>
                  ) : (
                    leaves.map((row, index) => (
                      <TableRow key={String(row.id ?? index)}>
                        <TableCell>{employeeName(row.employeeId)}</TableCell>
                        <TableCell>{statusLabel(String(row.leaveType ?? ''))}</TableCell>
                        <TableCell>{String(row.fromDate ?? '')}</TableCell>
                        <TableCell>{String(row.toDate ?? '')}</TableCell>
                        <TableCell>{statusLabel(String(row.status ?? ''))}</TableCell>
                        <TableCell>
                          {row.status === 'PENDING' ? (
                            <Can anyOf="hr:approve:leave">
                              <div style={{ display: 'flex', gap: 6 }}>
                                <Button
                                  variant="outline"
                                  loading={busy}
                                  onClick={() =>
                                    void run(
                                      () => apiFetch(`/hr/leave/${String(row.id)}`, { method: 'PATCH', body: JSON.stringify({ status: 'APPROVED' }) }),
                                      'Leave approved',
                                    )
                                  }
                                >
                                  {t('Approve')}
                                </Button>
                                <Button
                                  variant="outline"
                                  loading={busy}
                                  onClick={() =>
                                    void run(
                                      () => apiFetch(`/hr/leave/${String(row.id)}`, { method: 'PATCH', body: JSON.stringify({ status: 'REJECTED' }) }),
                                      'Leave rejected',
                                    )
                                  }
                                >
                                  {t('Reject')}
                                </Button>
                              </div>
                            </Can>
                          ) : (
                            '—'
                          )}
                        </TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>

              <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                <div style={{ width: 140 }}>
                  <Input label="Balances for year" value={balanceYear} onChange={(e) => setBalanceYear(e.target.value)} />
                </div>
              </div>
              <Can anyOf="hr:write:hr">
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <div style={{ width: 220 }}>
                    <Select label="Staff (balance)" value={balanceForm.employeeId} onChange={(e) => setBalanceForm({ ...balanceForm, employeeId: e.target.value })}>
                      {employeeOptions}
                    </Select>
                  </div>
                  <div style={{ width: 140 }}>
                    <Input label="Balance type" value={balanceForm.leaveType} onChange={(e) => setBalanceForm({ ...balanceForm, leaveType: e.target.value })} />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input label="Entitlement year" value={balanceForm.year} onChange={(e) => setBalanceForm({ ...balanceForm, year: e.target.value })} />
                  </div>
                  <div style={{ width: 130 }}>
                    <Input label="Entitled days" value={balanceForm.entitledDays} onChange={(e) => setBalanceForm({ ...balanceForm, entitledDays: e.target.value })} />
                  </div>
                  <Button
                    loading={busy}
                    disabled={!balanceForm.employeeId}
                    onClick={() =>
                      void run(
                        () =>
                          apiFetch('/hr/leave/balances', {
                            method: 'POST',
                            body: JSON.stringify({
                              employeeId: balanceForm.employeeId,
                              leaveType: balanceForm.leaveType,
                              year: Number(balanceForm.year),
                              entitledDays: Number(balanceForm.entitledDays),
                            }),
                          }),
                        'Leave balance updated',
                      )
                    }
                  >
                    Save balance
                  </Button>
                </div>
              </Can>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Staff')}</TableHead>
                    <TableHead>{t('Type')}</TableHead>
                    <TableHead>Year</TableHead>
                    <TableHead>Entitled</TableHead>
                    <TableHead>Used</TableHead>
                    <TableHead>Remaining</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {balances.length === 0 ? (
                    <TableRow>
                      <TableCell>No leave balances recorded for this year.</TableCell>
                    </TableRow>
                  ) : (
                    balances.map((row, index) => (
                      <TableRow key={String(row.id ?? index)}>
                        <TableCell>{String(row.employeeName ?? employeeName(row.employeeId))}</TableCell>
                        <TableCell>{statusLabel(String(row.leaveType ?? ''))}</TableCell>
                        <TableCell>{String(row.year ?? '')}</TableCell>
                        <TableCell>{String(row.entitledDays ?? '')}</TableCell>
                        <TableCell>{String(row.usedDays ?? '')}</TableCell>
                        <TableCell>{String(row.remainingDays ?? '')}</TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </Stack>
          ) : null}

          {tab === 'credentials' ? (
            <Stack gap={12}>
              <Can anyOf="hr:write:hr">
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <div style={{ width: 220 }}>
                    <Select label="Staff (credential)" value={credentialForm.employeeId} onChange={(e) => setCredentialForm({ ...credentialForm, employeeId: e.target.value })}>
                      {employeeOptions}
                    </Select>
                  </div>
                  <div style={{ width: 220 }}>
                    <Input label="Credential type" value={credentialForm.credentialType} onChange={(e) => setCredentialForm({ ...credentialForm, credentialType: e.target.value })} />
                  </div>
                  <div style={{ width: 200 }}>
                    <Input label={t('Registration / licence no.')} value={credentialForm.identifier} onChange={(e) => setCredentialForm({ ...credentialForm, identifier: e.target.value })} />
                  </div>
                  <div style={{ width: 160 }}>
                    <Input label={t('Expires on')} type="date" value={credentialForm.expiresOn} onChange={(e) => setCredentialForm({ ...credentialForm, expiresOn: e.target.value })} />
                  </div>
                  <Button
                    loading={busy}
                    disabled={!credentialForm.employeeId}
                    onClick={() => void run(() => apiFetch('/hr/credentials', { method: 'POST', body: JSON.stringify(cleanForm(credentialForm)) }), 'Credential recorded')}
                  >
                    Add credential
                  </Button>
                  <Button variant="outline" loading={busy} onClick={() => void run(() => apiFetch('/hr/credentials/scan', { method: 'POST', body: '{}' }), 'Credential expiry scan complete')}>
                    Run expiry scan
                  </Button>
                </div>
              </Can>

              <h3 style={{ margin: '8px 0 0', fontSize: 14 }}>Expiry alerts (within 30 days or expired)</h3>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Staff')}</TableHead>
                    <TableHead>{t('Department')}</TableHead>
                    <TableHead>{t('Credential')}</TableHead>
                    <TableHead>{t('Registration / licence no.')}</TableHead>
                    <TableHead>{t('Expires on')}</TableHead>
                    <TableHead>Days to expiry</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {alerts.length === 0 ? (
                    <TableRow>
                      <TableCell>No credentials expiring in the next 30 days.</TableCell>
                    </TableRow>
                  ) : (
                    alerts.map((row, index) => (
                      <TableRow key={String(row.id ?? index)}>
                        <TableCell>{String(row.employeeName ?? employeeName(row.employeeId))}</TableCell>
                        <TableCell>{String(row.department ?? '—')}</TableCell>
                        <TableCell>{String(row.credentialType ?? '')}</TableCell>
                        <TableCell>{String(row.identifier ?? '—')}</TableCell>
                        <TableCell>{String(row.expiresOn ?? '')}</TableCell>
                        <TableCell>{String(row.daysToExpiry ?? '')}</TableCell>
                        <TableCell>{statusLabel(String(row.status ?? ''))}</TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>

              <h3 style={{ margin: '8px 0 0', fontSize: 14 }}>All credentials</h3>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Staff')}</TableHead>
                    <TableHead>{t('Credential')}</TableHead>
                    <TableHead>{t('Registration / licence no.')}</TableHead>
                    <TableHead>{t('Expires on')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {credentials.length === 0 ? (
                    <TableRow>
                      <TableCell>No credentials recorded yet.</TableCell>
                    </TableRow>
                  ) : (
                    credentials.map((row, index) => (
                      <TableRow key={String(row.id ?? index)}>
                        <TableCell>{employeeName(row.employeeId)}</TableCell>
                        <TableCell>{String(row.credentialType ?? '')}</TableCell>
                        <TableCell>{String(row.identifier ?? '—')}</TableCell>
                        <TableCell>{String(row.expiresOn ?? '')}</TableCell>
                        <TableCell>{statusLabel(String(row.status ?? ''))}</TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </Stack>
          ) : null}

          {tab === 'staff' ? (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Code')}</TableHead>
                  <TableHead>{t('Name')}</TableHead>
                  <TableHead>{t('Department')}</TableHead>
                  <TableHead>Designation</TableHead>
                  <TableHead>Licence no.</TableHead>
                  <TableHead>Licence expiry</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {employees.length === 0 ? (
                  <TableRow>
                    <TableCell>No staff records yet.</TableCell>
                  </TableRow>
                ) : (
                  employees.map((row, index) => (
                    <TableRow key={String(row.id ?? index)}>
                      <TableCell>{String(row.code ?? '')}</TableCell>
                      <TableCell>{String(row.name ?? '')}</TableCell>
                      <TableCell>{String(row.department ?? '—')}</TableCell>
                      <TableCell>{String(row.designation ?? '—')}</TableCell>
                      <TableCell>{String(row.licenseNumber ?? '—')}</TableCell>
                      <TableCell>{String(row.licenseExpiry ?? '—')}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          ) : null}
        </ContentPanel>
      </Stack>
    </div>
  );
}
