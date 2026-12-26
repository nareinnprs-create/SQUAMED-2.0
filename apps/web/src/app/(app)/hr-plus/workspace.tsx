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

const SHIFT_CODES = ['MORNING', 'EVENING', 'NIGHT', 'GENERAL'];
const HEALTH_TYPES = ['IMMUNISATION', 'NEEDLE_STICK', 'FITNESS'];

interface RosterRow {
  id: string;
  staffId: string | null;
  staffName: string;
  department: string;
  roleCode: string | null;
  shiftDate: string;
  shiftCode: string;
  status: string;
}

interface DutyHoursRow {
  id: string;
  staffId: string | null;
  staffName: string;
  workDate: string;
  hoursWorked: number;
  overtimeHours: number;
  nightShift: boolean;
  status: string;
}

interface CredentialingRow {
  id: string;
  staffId: string | null;
  staffName: string;
  councilRegNo: string | null;
  qualification: string | null;
  specialty: string | null;
  privileges: string | null;
  validUntil: string | null;
  status: string;
  verifiedBy: string | null;
  verifiedAt: string | null;
}

interface TrainingRow {
  id: string;
  staffId: string | null;
  staffName: string;
  courseName: string;
  category: string | null;
  completedOn: string | null;
  scorePct: number | null;
  status: string;
}

interface HealthRow {
  id: string;
  staffId: string | null;
  staffName: string;
  recordType: string;
  details: string | null;
  dueDate: string | null;
  status: string;
  clearedBy: string | null;
  clearedAt: string | null;
}

interface BiometricRow {
  id: string;
  staffId: string | null;
  staffName: string;
  punchIn: string;
  punchOut: string | null;
  deviceCode: string | null;
  status: string;
}

interface PayrollRow {
  id: string;
  periodMonth: string;
  totalGrossInr: number;
  totalPfInr: number;
  totalEsiInr: number;
  totalPtInr: number;
  totalTdsInr: number;
  status: string;
  approvedBy: string | null;
  approvedAt: string | null;
}

interface Summary {
  publishedShifts: number;
  plannedShifts: number;
  flaggedDutyHours: number;
  pendingCredentialing: number;
  verifiedCredentials: number;
  enrolledTrainings: number;
  completedTrainings: number;
  openHealthRecords: number;
  clearedHealthRecords: number;
  presentAttendance: number;
  draftPayrollRuns: number;
  approvedPayrollRuns: number;
}

const emptyRosterForm = { staffName: '', department: '', roleCode: '', shiftDate: '', shiftCode: 'MORNING' };
const emptyDutyForm = { staffName: '', workDate: '', hoursWorked: '', overtimeHours: '0', nightShift: false };
const emptyCredForm = {
  staffName: '',
  councilRegNo: '',
  qualification: '',
  specialty: '',
  privileges: '',
  validUntil: '',
};
const emptyTrainingForm = { staffName: '', courseName: '', category: '', completedOn: '', scorePct: '' };
const emptyHealthForm = { staffName: '', recordType: 'IMMUNISATION', details: '', dueDate: '' };
const emptyBiometricForm = { staffName: '', punchIn: '', deviceCode: '' };
const emptyPayrollForm = {
  periodMonth: '',
  totalGrossInr: '',
  totalPfInr: '0',
  totalEsiInr: '0',
  totalPtInr: '0',
  totalTdsInr: '0',
};

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (
    ['PUBLISHED', 'COVERED', 'APPROVED', 'VERIFIED', 'COMPLETED', 'CLEARED', 'PRESENT', 'PAID'].includes(upper)
  ) {
    return 'success';
  }
  if (['ABSENT', 'FLAGGED', 'SUSPENDED', 'EXPIRED', 'FAILED'].includes(upper)) return 'critical';
  if (['PLANNED', 'RECORDED', 'PENDING', 'ENROLLED', 'OPEN', 'DRAFT', 'HALF_DAY'].includes(upper)) return 'warning';
  if (['FOLLOW_UP'].includes(upper)) return 'information';
  return 'neutral';
}

export function HrPlusWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('roster');
  const [roster, setRoster] = useState<RosterRow[]>([]);
  const [dutyHours, setDutyHours] = useState<DutyHoursRow[]>([]);
  const [credentialing, setCredentialing] = useState<CredentialingRow[]>([]);
  const [training, setTraining] = useState<TrainingRow[]>([]);
  const [employeeHealth, setEmployeeHealth] = useState<HealthRow[]>([]);
  const [biometric, setBiometric] = useState<BiometricRow[]>([]);
  const [payrollRuns, setPayrollRuns] = useState<PayrollRow[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [rosterForm, setRosterForm] = useState(emptyRosterForm);
  const [dutyForm, setDutyForm] = useState(emptyDutyForm);
  const [credForm, setCredForm] = useState(emptyCredForm);
  const [trainingForm, setTrainingForm] = useState(emptyTrainingForm);
  const [healthForm, setHealthForm] = useState(emptyHealthForm);
  const [biometricForm, setBiometricForm] = useState(emptyBiometricForm);
  const [payrollForm, setPayrollForm] = useState(emptyPayrollForm);
  const [approverId, setApproverId] = useState('');

  const load = useCallback(async () => {
    try {
      const [ro, dh, cr, tr, eh, bio, pay, sum] = await Promise.all([
        apiFetch<RosterRow[]>('/hr-plus/roster').catch(() => [] as RosterRow[]),
        apiFetch<DutyHoursRow[]>('/hr-plus/duty-hours').catch(() => [] as DutyHoursRow[]),
        apiFetch<CredentialingRow[]>('/hr-plus/credentialing').catch(() => [] as CredentialingRow[]),
        apiFetch<TrainingRow[]>('/hr-plus/training').catch(() => [] as TrainingRow[]),
        apiFetch<HealthRow[]>('/hr-plus/employee-health').catch(() => [] as HealthRow[]),
        apiFetch<BiometricRow[]>('/hr-plus/biometric').catch(() => [] as BiometricRow[]),
        apiFetch<PayrollRow[]>('/hr-plus/payroll-runs').catch(() => [] as PayrollRow[]),
        apiFetch<Summary>('/hr-plus/summary').catch(() => null),
      ]);
      setRoster(Array.isArray(ro) ? ro : []);
      setDutyHours(Array.isArray(dh) ? dh : []);
      setCredentialing(Array.isArray(cr) ? cr : []);
      setTraining(Array.isArray(tr) ? tr : []);
      setEmployeeHealth(Array.isArray(eh) ? eh : []);
      setBiometric(Array.isArray(bio) ? bio : []);
      setPayrollRuns(Array.isArray(pay) ? pay : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load HR workforce compliance workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['hrplus'], load);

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

  async function createRoster() {
    const ok = await act('/hr-plus/roster', 'roster', {
      staffName: rosterForm.staffName,
      department: rosterForm.department,
      roleCode: rosterForm.roleCode || null,
      shiftDate: rosterForm.shiftDate,
      shiftCode: rosterForm.shiftCode,
    });
    if (ok) {
      setRosterForm(emptyRosterForm);
      setNotice('Roster shift saved.');
    }
  }

  async function createDutyHours() {
    const ok = await act('/hr-plus/duty-hours', 'duty', {
      staffName: dutyForm.staffName,
      workDate: dutyForm.workDate,
      hoursWorked: Number(dutyForm.hoursWorked),
      overtimeHours: Number(dutyForm.overtimeHours || 0),
      nightShift: dutyForm.nightShift,
    });
    if (ok) {
      setDutyForm(emptyDutyForm);
      setNotice('Duty hours recorded.');
    }
  }

  async function createCredentialing() {
    const ok = await act('/hr-plus/credentialing', 'cred', {
      staffName: credForm.staffName,
      councilRegNo: credForm.councilRegNo || null,
      qualification: credForm.qualification || null,
      specialty: credForm.specialty || null,
      privileges: credForm.privileges || null,
      validUntil: credForm.validUntil || null,
    });
    if (ok) {
      setCredForm(emptyCredForm);
      setNotice('Credentialing record saved.');
    }
  }

  async function createTraining() {
    const ok = await act('/hr-plus/training', 'training', {
      staffName: trainingForm.staffName,
      courseName: trainingForm.courseName,
      category: trainingForm.category || null,
      completedOn: trainingForm.completedOn || null,
      scorePct: trainingForm.scorePct === '' ? null : Number(trainingForm.scorePct),
    });
    if (ok) {
      setTrainingForm(emptyTrainingForm);
      setNotice('Training record saved.');
    }
  }

  async function createHealth() {
    const ok = await act('/hr-plus/employee-health', 'health', {
      staffName: healthForm.staffName,
      recordType: healthForm.recordType,
      details: healthForm.details || null,
      dueDate: healthForm.dueDate || null,
    });
    if (ok) {
      setHealthForm(emptyHealthForm);
      setNotice('Employee health record saved.');
    }
  }

  async function createBiometric() {
    const ok = await act('/hr-plus/biometric', 'biometric', {
      staffName: biometricForm.staffName,
      punchIn: biometricForm.punchIn,
      deviceCode: biometricForm.deviceCode || null,
    });
    if (ok) {
      setBiometricForm(emptyBiometricForm);
      setNotice('Biometric punch recorded.');
    }
  }

  async function createPayrollRun() {
    const ok = await act('/hr-plus/payroll-runs', 'payroll', {
      periodMonth: payrollForm.periodMonth,
      totalGrossInr: Number(payrollForm.totalGrossInr),
      totalPfInr: Number(payrollForm.totalPfInr || 0),
      totalEsiInr: Number(payrollForm.totalEsiInr || 0),
      totalPtInr: Number(payrollForm.totalPtInr || 0),
      totalTdsInr: Number(payrollForm.totalTdsInr || 0),
    });
    if (ok) {
      setPayrollForm(emptyPayrollForm);
      setNotice('Payroll run created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Published shifts', value: String(summary.publishedShifts ?? 0) },
        { label: 'Planned shifts', value: String(summary.plannedShifts ?? 0) },
        { label: 'Flagged duty hours', value: String(summary.flaggedDutyHours ?? 0) },
        { label: 'Pending credentialing', value: String(summary.pendingCredentialing ?? 0) },
        { label: 'Verified credentials', value: String(summary.verifiedCredentials ?? 0) },
        { label: 'Completed trainings', value: String(summary.completedTrainings ?? 0) },
        { label: 'Open health records', value: String(summary.openHealthRecords ?? 0) },
        { label: 'Draft payroll runs', value: String(summary.draftPayrollRuns ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('HR Workforce Compliance Plus')}
        description="Duty roster, duty hours, credentialing, training, employee health, biometric attendance and payroll runs."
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
            <TabsTrigger value="roster">Roster</TabsTrigger>
            <TabsTrigger value="duty-hours">Duty hours</TabsTrigger>
            <TabsTrigger value="credentialing">Credentialing</TabsTrigger>
            <TabsTrigger value="training">Training</TabsTrigger>
            <TabsTrigger value="employee-health">Employee health</TabsTrigger>
            <TabsTrigger value="biometric">Biometric</TabsTrigger>
            <TabsTrigger value="payroll-runs">Payroll runs</TabsTrigger>
          </TabsList>

          <TabsContent value="roster">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Staff</TableHead>
                      <TableHead>Department</TableHead>
                      <TableHead>Role</TableHead>
                      <TableHead>Shift date</TableHead>
                      <TableHead>Shift</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {roster.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No roster shifts planned.</TableCell>
                      </TableRow>
                    ) : null}
                    {roster.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.staffName}</TableCell>
                        <TableCell>{row.department}</TableCell>
                        <TableCell>{row.roleCode ?? '-'}</TableCell>
                        <TableCell>{row.shiftDate}</TableCell>
                        <TableCell>{row.shiftCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hrplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PLANNED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `roster-${row.id}`}
                                  onClick={() =>
                                    void act(`/hr-plus/roster/${row.id}/status`, `roster-${row.id}`, { status: 'PUBLISHED' }, 'PATCH')
                                  }
                                >
                                  Publish
                                </Button>
                              ) : null}
                              {row.status === 'PUBLISHED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `roster-${row.id}`}
                                  onClick={() =>
                                    void act(`/hr-plus/roster/${row.id}/status`, `roster-${row.id}`, { status: 'COVERED' }, 'PATCH')
                                  }
                                >
                                  Mark covered
                                </Button>
                              ) : null}
                              {['PLANNED', 'PUBLISHED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `roster-${row.id}`}
                                  onClick={() =>
                                    void act(`/hr-plus/roster/${row.id}/status`, `roster-${row.id}`, { status: 'ABSENT' }, 'PATCH')
                                  }
                                >
                                  Mark absent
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

              <Can anyOf="hrplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New roster shift</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Roster staff name" value={rosterForm.staffName} onChange={(e) => setRosterForm({ ...rosterForm, staffName: e.target.value })} />
                      <Input label="Roster department" value={rosterForm.department} onChange={(e) => setRosterForm({ ...rosterForm, department: e.target.value })} />
                      <Input label="Roster role code" value={rosterForm.roleCode} onChange={(e) => setRosterForm({ ...rosterForm, roleCode: e.target.value })} />
                      <Input label="Roster shift date" type="date" value={rosterForm.shiftDate} onChange={(e) => setRosterForm({ ...rosterForm, shiftDate: e.target.value })} />
                      <Select label="Roster shift code" value={rosterForm.shiftCode} onChange={(e) => setRosterForm({ ...rosterForm, shiftCode: e.target.value })}>
                        {SHIFT_CODES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'roster' || !rosterForm.staffName.trim() || !rosterForm.department.trim() || !rosterForm.shiftDate}
                        onClick={() => void createRoster()}
                      >
                        Create roster shift
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="duty-hours">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Staff</TableHead>
                      <TableHead>Work date</TableHead>
                      <TableHead>Hours</TableHead>
                      <TableHead>Overtime</TableHead>
                      <TableHead>Night shift</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {dutyHours.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No duty hours recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {dutyHours.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.staffName}</TableCell>
                        <TableCell>{row.workDate}</TableCell>
                        <TableCell>{row.hoursWorked}</TableCell>
                        <TableCell>{row.overtimeHours}</TableCell>
                        <TableCell>{row.nightShift ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hrplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `duty-${row.id}`}
                                  onClick={() =>
                                    void act(`/hr-plus/duty-hours/${row.id}/status`, `duty-${row.id}`, { status: 'APPROVED' }, 'PATCH')
                                  }
                                >
                                  Approve hours
                                </Button>
                              ) : null}
                              {row.status !== 'FLAGGED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `duty-${row.id}`}
                                  onClick={() =>
                                    void act(`/hr-plus/duty-hours/${row.id}/status`, `duty-${row.id}`, { status: 'FLAGGED' }, 'PATCH')
                                  }
                                >
                                  Flag hours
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

              <Can anyOf="hrplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record duty hours</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Duty staff name" value={dutyForm.staffName} onChange={(e) => setDutyForm({ ...dutyForm, staffName: e.target.value })} />
                      <Input label="Duty work date" type="date" value={dutyForm.workDate} onChange={(e) => setDutyForm({ ...dutyForm, workDate: e.target.value })} />
                      <Input label="Hours worked" value={dutyForm.hoursWorked} onChange={(e) => setDutyForm({ ...dutyForm, hoursWorked: e.target.value })} />
                      <Input label="Overtime hours" value={dutyForm.overtimeHours} onChange={(e) => setDutyForm({ ...dutyForm, overtimeHours: e.target.value })} />
                    </div>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input
                        type="checkbox"
                        checked={dutyForm.nightShift}
                        onChange={(e) => setDutyForm({ ...dutyForm, nightShift: e.target.checked })}
                      />
                      Night shift
                    </label>
                    <div>
                      <Button
                        disabled={busy === 'duty' || !dutyForm.staffName.trim() || !dutyForm.workDate || !dutyForm.hoursWorked.trim()}
                        onClick={() => void createDutyHours()}
                      >
                        Record duty hours
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="credentialing">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Staff</TableHead>
                      <TableHead>Council reg no</TableHead>
                      <TableHead>Qualification</TableHead>
                      <TableHead>Specialty</TableHead>
                      <TableHead>Valid until</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {credentialing.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No credentialing records.</TableCell>
                      </TableRow>
                    ) : null}
                    {credentialing.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.staffName}</TableCell>
                        <TableCell>{row.councilRegNo ?? '-'}</TableCell>
                        <TableCell>{row.qualification ?? '-'}</TableCell>
                        <TableCell>{row.specialty ?? '-'}</TableCell>
                        <TableCell>{row.validUntil ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hrplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'VERIFIED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `cred-${row.id}`}
                                  onClick={() =>
                                    void act(`/hr-plus/credentialing/${row.id}/status`, `cred-${row.id}`, { status: 'VERIFIED' }, 'PATCH')
                                  }
                                >
                                  Verify credential
                                </Button>
                              ) : null}
                              {row.status === 'VERIFIED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `cred-${row.id}`}
                                  onClick={() =>
                                    void act(`/hr-plus/credentialing/${row.id}/status`, `cred-${row.id}`, { status: 'SUSPENDED' }, 'PATCH')
                                  }
                                >
                                  Suspend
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

              <Can anyOf="hrplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New credentialing record</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Credential staff name" value={credForm.staffName} onChange={(e) => setCredForm({ ...credForm, staffName: e.target.value })} />
                      <Input label="Council reg no" value={credForm.councilRegNo} onChange={(e) => setCredForm({ ...credForm, councilRegNo: e.target.value })} />
                      <Input label="Qualification" value={credForm.qualification} onChange={(e) => setCredForm({ ...credForm, qualification: e.target.value })} />
                      <Input label="Specialty" value={credForm.specialty} onChange={(e) => setCredForm({ ...credForm, specialty: e.target.value })} />
                      <Input label="Valid until" type="date" value={credForm.validUntil} onChange={(e) => setCredForm({ ...credForm, validUntil: e.target.value })} />
                    </div>
                    <Textarea label="Privileges" value={credForm.privileges} onChange={(e) => setCredForm({ ...credForm, privileges: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'cred' || !credForm.staffName.trim()} onClick={() => void createCredentialing()}>
                        Create credentialing record
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="training">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Staff</TableHead>
                      <TableHead>Course</TableHead>
                      <TableHead>Category</TableHead>
                      <TableHead>Completed on</TableHead>
                      <TableHead>Score %</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {training.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No training records.</TableCell>
                      </TableRow>
                    ) : null}
                    {training.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.staffName}</TableCell>
                        <TableCell>{row.courseName}</TableCell>
                        <TableCell>{row.category ?? '-'}</TableCell>
                        <TableCell>{row.completedOn ?? '-'}</TableCell>
                        <TableCell>{row.scorePct ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hrplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ENROLLED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `training-${row.id}`}
                                    onClick={() =>
                                      void act(`/hr-plus/training/${row.id}/status`, `training-${row.id}`, { status: 'COMPLETED' }, 'PATCH')
                                    }
                                  >
                                    Complete training
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `training-${row.id}`}
                                    onClick={() =>
                                      void act(`/hr-plus/training/${row.id}/status`, `training-${row.id}`, { status: 'FAILED' }, 'PATCH')
                                    }
                                  >
                                    Mark failed
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="hrplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New training record</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Training staff name" value={trainingForm.staffName} onChange={(e) => setTrainingForm({ ...trainingForm, staffName: e.target.value })} />
                      <Input label="Course name" value={trainingForm.courseName} onChange={(e) => setTrainingForm({ ...trainingForm, courseName: e.target.value })} />
                      <Input label="Training category" value={trainingForm.category} onChange={(e) => setTrainingForm({ ...trainingForm, category: e.target.value })} />
                      <Input label="Training completed on" type="date" value={trainingForm.completedOn} onChange={(e) => setTrainingForm({ ...trainingForm, completedOn: e.target.value })} />
                      <Input label="Training score" value={trainingForm.scorePct} onChange={(e) => setTrainingForm({ ...trainingForm, scorePct: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'training' || !trainingForm.staffName.trim() || !trainingForm.courseName.trim()}
                        onClick={() => void createTraining()}
                      >
                        Create training record
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="employee-health">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Staff</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Details</TableHead>
                      <TableHead>Due date</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {employeeHealth.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No employee health records.</TableCell>
                      </TableRow>
                    ) : null}
                    {employeeHealth.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.staffName}</TableCell>
                        <TableCell>{row.recordType}</TableCell>
                        <TableCell>{row.details ?? '-'}</TableCell>
                        <TableCell>{row.dueDate ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hrplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'CLEARED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `health-${row.id}`}
                                  onClick={() =>
                                    void act(`/hr-plus/employee-health/${row.id}/status`, `health-${row.id}`, { status: 'CLEARED' }, 'PATCH')
                                  }
                                >
                                  Clear health record
                                </Button>
                              ) : null}
                              {row.status === 'CLEARED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `health-${row.id}`}
                                  onClick={() =>
                                    void act(`/hr-plus/employee-health/${row.id}/status`, `health-${row.id}`, { status: 'FOLLOW_UP' }, 'PATCH')
                                  }
                                >
                                  Mark follow-up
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

              <Can anyOf="hrplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New employee health record</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Health staff name" value={healthForm.staffName} onChange={(e) => setHealthForm({ ...healthForm, staffName: e.target.value })} />
                      <Select label="Health record type" value={healthForm.recordType} onChange={(e) => setHealthForm({ ...healthForm, recordType: e.target.value })}>
                        {HEALTH_TYPES.map((type) => (
                          <option key={type} value={type}>
                            {type}
                          </option>
                        ))}
                      </Select>
                      <Input label="Health due date" type="date" value={healthForm.dueDate} onChange={(e) => setHealthForm({ ...healthForm, dueDate: e.target.value })} />
                    </div>
                    <Textarea label="Health details" value={healthForm.details} onChange={(e) => setHealthForm({ ...healthForm, details: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'health' || !healthForm.staffName.trim()} onClick={() => void createHealth()}>
                        Create health record
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="biometric">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Staff</TableHead>
                      <TableHead>Punch in</TableHead>
                      <TableHead>Punch out</TableHead>
                      <TableHead>Device</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {biometric.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No biometric attendance recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {biometric.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.staffName}</TableCell>
                        <TableCell>{row.punchIn}</TableCell>
                        <TableCell>{row.punchOut ?? '-'}</TableCell>
                        <TableCell>{row.deviceCode ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hrplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'PRESENT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `bio-${row.id}`}
                                  onClick={() =>
                                    void act(`/hr-plus/biometric/${row.id}/status`, `bio-${row.id}`, { status: 'PRESENT' }, 'PATCH')
                                  }
                                >
                                  Mark present
                                </Button>
                              ) : null}
                              {row.status === 'PRESENT' ? (
                                <>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `bio-${row.id}`}
                                    onClick={() =>
                                      void act(`/hr-plus/biometric/${row.id}/status`, `bio-${row.id}`, { status: 'HALF_DAY' }, 'PATCH')
                                    }
                                  >
                                    Mark half day
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `bio-${row.id}`}
                                    onClick={() =>
                                      void act(`/hr-plus/biometric/${row.id}/status`, `bio-${row.id}`, { status: 'ABSENT' }, 'PATCH')
                                    }
                                  >
                                    Mark absent attendance
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="hrplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New biometric punch</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Biometric staff name" value={biometricForm.staffName} onChange={(e) => setBiometricForm({ ...biometricForm, staffName: e.target.value })} />
                      <Input label="Biometric punch in" type="datetime-local" value={biometricForm.punchIn} onChange={(e) => setBiometricForm({ ...biometricForm, punchIn: e.target.value })} />
                      <Input label="Biometric device code" value={biometricForm.deviceCode} onChange={(e) => setBiometricForm({ ...biometricForm, deviceCode: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'biometric' || !biometricForm.staffName.trim() || !biometricForm.punchIn}
                        onClick={() => void createBiometric()}
                      >
                        Record punch
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="payroll-runs">
            <Stack gap={16}>
              <ContentPanel>
                <div style={{ display: 'grid', gap: 10, marginBottom: 12 }}>
                  <Input label="Payroll approver ID" value={approverId} onChange={(e) => setApproverId(e.target.value)} />
                </div>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Period</TableHead>
                      <TableHead>Gross (INR)</TableHead>
                      <TableHead>PF</TableHead>
                      <TableHead>ESI</TableHead>
                      <TableHead>PT</TableHead>
                      <TableHead>TDS</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {payrollRuns.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No payroll runs.</TableCell>
                      </TableRow>
                    ) : null}
                    {payrollRuns.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.periodMonth}</TableCell>
                        <TableCell>{row.totalGrossInr}</TableCell>
                        <TableCell>{row.totalPfInr}</TableCell>
                        <TableCell>{row.totalEsiInr}</TableCell>
                        <TableCell>{row.totalPtInr}</TableCell>
                        <TableCell>{row.totalTdsInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hrplus:manage:payroll">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `payroll-${row.id}` || !approverId.trim()}
                                  onClick={() =>
                                    void act(
                                      `/hr-plus/payroll-runs/${row.id}/status`,
                                      `payroll-${row.id}`,
                                      { status: 'APPROVED', approvedBy: approverId.trim() },
                                      'PATCH',
                                    )
                                  }
                                >
                                  Approve payroll
                                </Button>
                              ) : null}
                              {row.status === 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `payroll-${row.id}`}
                                  onClick={() =>
                                    void act(`/hr-plus/payroll-runs/${row.id}/status`, `payroll-${row.id}`, { status: 'PAID' }, 'PATCH')
                                  }
                                >
                                  Mark payroll paid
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

              <Can anyOf="hrplus:manage:payroll">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New payroll run</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Payroll period month" placeholder="YYYY-MM" value={payrollForm.periodMonth} onChange={(e) => setPayrollForm({ ...payrollForm, periodMonth: e.target.value })} />
                      <Input label="Payroll total gross" value={payrollForm.totalGrossInr} onChange={(e) => setPayrollForm({ ...payrollForm, totalGrossInr: e.target.value })} />
                      <Input label="Payroll total PF" value={payrollForm.totalPfInr} onChange={(e) => setPayrollForm({ ...payrollForm, totalPfInr: e.target.value })} />
                      <Input label="Payroll total ESI" value={payrollForm.totalEsiInr} onChange={(e) => setPayrollForm({ ...payrollForm, totalEsiInr: e.target.value })} />
                      <Input label="Payroll total PT" value={payrollForm.totalPtInr} onChange={(e) => setPayrollForm({ ...payrollForm, totalPtInr: e.target.value })} />
                      <Input label="Payroll total TDS" value={payrollForm.totalTdsInr} onChange={(e) => setPayrollForm({ ...payrollForm, totalTdsInr: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'payroll' || !payrollForm.periodMonth.trim() || !payrollForm.totalGrossInr.trim()}
                        onClick={() => void createPayrollRun()}
                      >
                        Create payroll run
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
