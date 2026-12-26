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

const BASE = '/hr-payroll';
const APPLICATION_STAGES = ['APPLIED', 'SCREENED', 'INTERVIEWED', 'OFFERED', 'HIRED', 'REJECTED'];
const NEXT_STAGE: Record<string, string> = {
  APPLIED: 'SCREENED',
  SCREENED: 'INTERVIEWED',
  INTERVIEWED: 'OFFERED',
  OFFERED: 'HIRED',
};

interface PayrollRun {
  id: string;
  periodMonth: string;
  totalGrossInr: number;
  totalPfInr: number;
  totalEsiInr: number;
  totalPtInr: number;
  totalTdsInr: number;
  totalGratuityInr: number;
  totalBonusInr: number;
  status: string;
  approvedBy: string | null;
  approvedAt: string | null;
  paidAt: string | null;
}

interface Payslip {
  id: string;
  payrollRunId: string | null;
  staffName: string;
  grossInr: number;
  pfInr: number;
  esiInr: number;
  ptInr: number;
  tdsInr: number;
  netInr: number;
  status: string;
}

interface BiometricDevice {
  id: string;
  deviceCode: string;
  location: string;
  lastSyncAt: string | null;
  status: string;
}

interface Attendance {
  id: string;
  staffName: string;
  workDate: string;
  punchIn: string | null;
  punchOut: string | null;
  hoursWorked: number | null;
  status: string;
}

interface Credential {
  id: string;
  staffName: string;
  councilRegNo: string | null;
  specialty: string | null;
  privileges: string | null;
  validUntil: string | null;
  status: string;
  verifiedBy: string | null;
  verifiedAt: string | null;
}

interface Consultant {
  id: string;
  consultantName: string;
  specialty: string | null;
  payoutModel: string | null;
  status: string;
}

interface Opening {
  id: string;
  position: string;
  department: string | null;
  vacancies: number;
  status: string;
}

interface Application {
  id: string;
  openingId: string | null;
  candidateName: string;
  stage: string;
  status: string;
}

interface Training {
  id: string;
  staffName: string;
  courseName: string;
  dueDate: string | null;
  status: string;
  completedOn: string | null;
}

interface Summary {
  payrollRuns: number;
  paidPayrollRuns: number;
  totalGrossInr: number;
  payslips: number;
  activeBiometricDevices: number;
  presentAttendance: number;
  pendingCredentials: number;
  activeConsultants: number;
  openOpenings: number;
  activeApplications: number;
  pendingTraining: number;
}

const emptyPayrollForm = {
  periodMonth: '',
  totalGrossInr: '',
  totalPfInr: '',
  totalEsiInr: '',
  totalPtInr: '',
  totalTdsInr: '',
  totalGratuityInr: '',
  totalBonusInr: '',
};
const emptyPayslipForm = {
  payrollRunId: '',
  staffName: '',
  grossInr: '',
  pfInr: '',
  esiInr: '',
  ptInr: '',
  tdsInr: '',
  netInr: '',
};
const emptyDeviceForm = { deviceCode: '', location: '' };
const emptyAttendanceForm = { staffName: '', workDate: '', hoursWorked: '', status: 'PRESENT' };
const emptyCredentialForm = { staffName: '', councilRegNo: '', specialty: '', privileges: '', validUntil: '' };
const emptyConsultantForm = { consultantName: '', specialty: '', payoutModel: '' };
const emptyOpeningForm = { position: '', department: '', vacancies: '1' };
const emptyApplicationForm = { openingId: '', candidateName: '', stage: 'APPLIED' };
const emptyTrainingForm = { staffName: '', courseName: '', dueDate: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['PAID', 'APPROVED', 'ACTIVE', 'SYNCED', 'PRESENT', 'VERIFIED', 'HIRED', 'COMPLETED', 'CLOSED', 'OPEN'].includes(upper)) {
    return 'success';
  }
  if (['OFFLINE', 'ABSENT', 'SUSPENDED', 'EXPIRED', 'INACTIVE', 'REJECTED', 'OVERDUE'].includes(upper)) return 'critical';
  if (['DRAFT', 'PENDING', 'HALF_DAY', 'ASSIGNED', 'APPLIED', 'OFFERED'].includes(upper)) return 'warning';
  if (['COMPUTED', 'SCREENED', 'INTERVIEWED'].includes(upper)) return 'information';
  return 'neutral';
}

function num(value: string): number {
  return Number(value || 0);
}

export function HrPayrollWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('payroll');
  const [runs, setRuns] = useState<PayrollRun[]>([]);
  const [payslips, setPayslips] = useState<Payslip[]>([]);
  const [devices, setDevices] = useState<BiometricDevice[]>([]);
  const [attendance, setAttendance] = useState<Attendance[]>([]);
  const [credentials, setCredentials] = useState<Credential[]>([]);
  const [consultants, setConsultants] = useState<Consultant[]>([]);
  const [openings, setOpenings] = useState<Opening[]>([]);
  const [applications, setApplications] = useState<Application[]>([]);
  const [training, setTraining] = useState<Training[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [approverId, setApproverId] = useState('');

  const [payrollForm, setPayrollForm] = useState(emptyPayrollForm);
  const [payslipForm, setPayslipForm] = useState(emptyPayslipForm);
  const [deviceForm, setDeviceForm] = useState(emptyDeviceForm);
  const [attendanceForm, setAttendanceForm] = useState(emptyAttendanceForm);
  const [credentialForm, setCredentialForm] = useState(emptyCredentialForm);
  const [consultantForm, setConsultantForm] = useState(emptyConsultantForm);
  const [openingForm, setOpeningForm] = useState(emptyOpeningForm);
  const [applicationForm, setApplicationForm] = useState(emptyApplicationForm);
  const [trainingForm, setTrainingForm] = useState(emptyTrainingForm);

  const load = useCallback(async () => {
    try {
      const [pr, ps, bd, at, cr, vc, op, ap, tr, sum] = await Promise.all([
        apiFetch<PayrollRun[]>(`${BASE}/payroll-runs`).catch(() => [] as PayrollRun[]),
        apiFetch<Payslip[]>(`${BASE}/payslips`).catch(() => [] as Payslip[]),
        apiFetch<BiometricDevice[]>(`${BASE}/biometric-devices`).catch(() => [] as BiometricDevice[]),
        apiFetch<Attendance[]>(`${BASE}/attendance`).catch(() => [] as Attendance[]),
        apiFetch<Credential[]>(`${BASE}/credentials`).catch(() => [] as Credential[]),
        apiFetch<Consultant[]>(`${BASE}/visiting-consultants`).catch(() => [] as Consultant[]),
        apiFetch<Opening[]>(`${BASE}/openings`).catch(() => [] as Opening[]),
        apiFetch<Application[]>(`${BASE}/applications`).catch(() => [] as Application[]),
        apiFetch<Training[]>(`${BASE}/training`).catch(() => [] as Training[]),
        apiFetch<Summary>(`${BASE}/summary`).catch(() => null),
      ]);
      setRuns(Array.isArray(pr) ? pr : []);
      setPayslips(Array.isArray(ps) ? ps : []);
      setDevices(Array.isArray(bd) ? bd : []);
      setAttendance(Array.isArray(at) ? at : []);
      setCredentials(Array.isArray(cr) ? cr : []);
      setConsultants(Array.isArray(vc) ? vc : []);
      setOpenings(Array.isArray(op) ? op : []);
      setApplications(Array.isArray(ap) ? ap : []);
      setTraining(Array.isArray(tr) ? tr : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load HR payroll workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['hrpay'], load);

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

  async function createPayrollRun() {
    const ok = await act(`${BASE}/payroll-runs`, 'payroll', {
      periodMonth: payrollForm.periodMonth,
      totalGrossInr: num(payrollForm.totalGrossInr),
      totalPfInr: num(payrollForm.totalPfInr),
      totalEsiInr: num(payrollForm.totalEsiInr),
      totalPtInr: num(payrollForm.totalPtInr),
      totalTdsInr: num(payrollForm.totalTdsInr),
      totalGratuityInr: num(payrollForm.totalGratuityInr),
      totalBonusInr: num(payrollForm.totalBonusInr),
    });
    if (ok) {
      setPayrollForm(emptyPayrollForm);
      setNotice('Payroll run created.');
    }
  }

  async function createPayslip() {
    const ok = await act(`${BASE}/payslips`, 'payslip', {
      payrollRunId: payslipForm.payrollRunId || null,
      staffName: payslipForm.staffName,
      grossInr: num(payslipForm.grossInr),
      pfInr: num(payslipForm.pfInr),
      esiInr: num(payslipForm.esiInr),
      ptInr: num(payslipForm.ptInr),
      tdsInr: num(payslipForm.tdsInr),
      netInr: payslipForm.netInr.trim() ? num(payslipForm.netInr) : null,
    });
    if (ok) {
      setPayslipForm(emptyPayslipForm);
      setNotice('Payslip saved.');
    }
  }

  async function createDevice() {
    const ok = await act(`${BASE}/biometric-devices`, 'device', {
      deviceCode: deviceForm.deviceCode,
      location: deviceForm.location,
    });
    if (ok) {
      setDeviceForm(emptyDeviceForm);
      setNotice('Biometric device added.');
    }
  }

  async function createAttendance() {
    const ok = await act(`${BASE}/attendance`, 'attendance', {
      staffName: attendanceForm.staffName,
      workDate: attendanceForm.workDate,
      hoursWorked: attendanceForm.hoursWorked.trim() ? num(attendanceForm.hoursWorked) : null,
      status: attendanceForm.status,
    });
    if (ok) {
      setAttendanceForm(emptyAttendanceForm);
      setNotice('Attendance recorded.');
    }
  }

  async function createCredential() {
    const ok = await act(`${BASE}/credentials`, 'credential', {
      staffName: credentialForm.staffName,
      councilRegNo: credentialForm.councilRegNo || null,
      specialty: credentialForm.specialty || null,
      privileges: credentialForm.privileges || null,
      validUntil: credentialForm.validUntil || null,
    });
    if (ok) {
      setCredentialForm(emptyCredentialForm);
      setNotice('Credential recorded.');
    }
  }

  async function createConsultant() {
    const ok = await act(`${BASE}/visiting-consultants`, 'consultant', {
      consultantName: consultantForm.consultantName,
      specialty: consultantForm.specialty || null,
      payoutModel: consultantForm.payoutModel || null,
    });
    if (ok) {
      setConsultantForm(emptyConsultantForm);
      setNotice('Visiting consultant added.');
    }
  }

  async function createOpening() {
    const ok = await act(`${BASE}/openings`, 'opening', {
      position: openingForm.position,
      department: openingForm.department || null,
      vacancies: num(openingForm.vacancies) || 1,
    });
    if (ok) {
      setOpeningForm(emptyOpeningForm);
      setNotice('Opening created.');
    }
  }

  async function createApplication() {
    const ok = await act(`${BASE}/applications`, 'application', {
      openingId: applicationForm.openingId || null,
      candidateName: applicationForm.candidateName,
      stage: applicationForm.stage,
    });
    if (ok) {
      setApplicationForm(emptyApplicationForm);
      setNotice('Application recorded.');
    }
  }

  async function createTraining() {
    const ok = await act(`${BASE}/training`, 'training', {
      staffName: trainingForm.staffName,
      courseName: trainingForm.courseName,
      dueDate: trainingForm.dueDate || null,
    });
    if (ok) {
      setTrainingForm(emptyTrainingForm);
      setNotice('Training assigned.');
    }
  }

  const cards = summary
    ? [
        { label: 'Payroll runs', value: String(summary.payrollRuns ?? 0) },
        { label: 'Paid runs', value: String(summary.paidPayrollRuns ?? 0) },
        { label: 'Total gross (INR)', value: String(summary.totalGrossInr ?? 0) },
        { label: 'Payslips', value: String(summary.payslips ?? 0) },
        { label: 'Active biometric devices', value: String(summary.activeBiometricDevices ?? 0) },
        { label: 'Present attendance', value: String(summary.presentAttendance ?? 0) },
        { label: 'Pending credentials', value: String(summary.pendingCredentials ?? 0) },
        { label: 'Active consultants', value: String(summary.activeConsultants ?? 0) },
        { label: 'Open openings', value: String(summary.openOpenings ?? 0) },
        { label: 'Active applications', value: String(summary.activeApplications ?? 0) },
        { label: 'Pending training', value: String(summary.pendingTraining ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('HR Payroll & Workforce')}
        description="Payroll runs, payslips, biometric devices, attendance, credentialing, visiting consultants, recruitment and competency training."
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
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 10 }}>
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
            <TabsTrigger value="payroll">Payroll runs</TabsTrigger>
            <TabsTrigger value="payslips">Payslips</TabsTrigger>
            <TabsTrigger value="biometric">Biometric</TabsTrigger>
            <TabsTrigger value="attendance">Attendance</TabsTrigger>
            <TabsTrigger value="credentials">Credentials</TabsTrigger>
            <TabsTrigger value="consultants">Consultants</TabsTrigger>
            <TabsTrigger value="openings">Openings</TabsTrigger>
            <TabsTrigger value="applications">Applications</TabsTrigger>
            <TabsTrigger value="training">Training</TabsTrigger>
          </TabsList>

          <TabsContent value="payroll">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Period</TableHead>
                      <TableHead>Gross (INR)</TableHead>
                      <TableHead>PF</TableHead>
                      <TableHead>ESI</TableHead>
                      <TableHead>PT</TableHead>
                      <TableHead>TDS</TableHead>
                      <TableHead>Gratuity</TableHead>
                      <TableHead>Bonus</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {runs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={10}>No payroll runs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {runs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.periodMonth}</TableCell>
                        <TableCell>{row.totalGrossInr}</TableCell>
                        <TableCell>{row.totalPfInr}</TableCell>
                        <TableCell>{row.totalEsiInr}</TableCell>
                        <TableCell>{row.totalPtInr}</TableCell>
                        <TableCell>{row.totalTdsInr}</TableCell>
                        <TableCell>{row.totalGratuityInr}</TableCell>
                        <TableCell>{row.totalBonusInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hrpay:manage:payroll">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `run-${row.id}` || !approverId.trim()}
                                  onClick={() =>
                                    void act(`${BASE}/payroll-runs/${row.id}/status`, `run-${row.id}`, {
                                      status: 'APPROVED',
                                      approvedBy: approverId.trim(),
                                    }, 'PATCH')
                                  }
                                >
                                  Approve
                                </Button>
                              ) : null}
                              {row.status === 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `run-${row.id}`}
                                  onClick={() =>
                                    void act(`${BASE}/payroll-runs/${row.id}/status`, `run-${row.id}`, { status: 'PAID' }, 'PATCH')
                                  }
                                >
                                  Mark paid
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

              <Can anyOf="hrpay:manage:payroll">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New payroll run</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 10 }}>
                      <Input label="Payroll period" value={payrollForm.periodMonth} onChange={(e) => setPayrollForm({ ...payrollForm, periodMonth: e.target.value })} />
                      <Input label="Total gross (INR)" value={payrollForm.totalGrossInr} onChange={(e) => setPayrollForm({ ...payrollForm, totalGrossInr: e.target.value })} />
                      <Input label="Total PF (INR)" value={payrollForm.totalPfInr} onChange={(e) => setPayrollForm({ ...payrollForm, totalPfInr: e.target.value })} />
                      <Input label="Total ESI (INR)" value={payrollForm.totalEsiInr} onChange={(e) => setPayrollForm({ ...payrollForm, totalEsiInr: e.target.value })} />
                      <Input label="Total PT (INR)" value={payrollForm.totalPtInr} onChange={(e) => setPayrollForm({ ...payrollForm, totalPtInr: e.target.value })} />
                      <Input label="Total TDS (INR)" value={payrollForm.totalTdsInr} onChange={(e) => setPayrollForm({ ...payrollForm, totalTdsInr: e.target.value })} />
                      <Input label="Total gratuity (INR)" value={payrollForm.totalGratuityInr} onChange={(e) => setPayrollForm({ ...payrollForm, totalGratuityInr: e.target.value })} />
                      <Input label="Total bonus (INR)" value={payrollForm.totalBonusInr} onChange={(e) => setPayrollForm({ ...payrollForm, totalBonusInr: e.target.value })} />
                      <Input label="Approver ID" value={approverId} onChange={(e) => setApproverId(e.target.value)} />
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

          <TabsContent value="payslips">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Staff</TableHead>
                      <TableHead>Gross (INR)</TableHead>
                      <TableHead>PF</TableHead>
                      <TableHead>ESI</TableHead>
                      <TableHead>PT</TableHead>
                      <TableHead>TDS</TableHead>
                      <TableHead>Net (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {payslips.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={9}>No payslips recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {payslips.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.staffName}</TableCell>
                        <TableCell>{row.grossInr}</TableCell>
                        <TableCell>{row.pfInr}</TableCell>
                        <TableCell>{row.esiInr}</TableCell>
                        <TableCell>{row.ptInr}</TableCell>
                        <TableCell>{row.tdsInr}</TableCell>
                        <TableCell>{row.netInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hrpay:manage:payroll">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'COMPUTED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `payslip-${row.id}`}
                                  onClick={() =>
                                    void act(`${BASE}/payslips/${row.id}/status`, `payslip-${row.id}`, { status: 'APPROVED' }, 'PATCH')
                                  }
                                >
                                  Approve
                                </Button>
                              ) : null}
                              {row.status === 'APPROVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `payslip-${row.id}`}
                                  onClick={() =>
                                    void act(`${BASE}/payslips/${row.id}/status`, `payslip-${row.id}`, { status: 'PAID' }, 'PATCH')
                                  }
                                >
                                  Mark paid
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

              <Can anyOf="hrpay:manage:payroll">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New payslip</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 10 }}>
                      <Input label="Payslip staff name" value={payslipForm.staffName} onChange={(e) => setPayslipForm({ ...payslipForm, staffName: e.target.value })} />
                      <Input label="Payslip gross (INR)" value={payslipForm.grossInr} onChange={(e) => setPayslipForm({ ...payslipForm, grossInr: e.target.value })} />
                      <Input label="Payslip PF (INR)" value={payslipForm.pfInr} onChange={(e) => setPayslipForm({ ...payslipForm, pfInr: e.target.value })} />
                      <Input label="Payslip ESI (INR)" value={payslipForm.esiInr} onChange={(e) => setPayslipForm({ ...payslipForm, esiInr: e.target.value })} />
                      <Input label="Payslip PT (INR)" value={payslipForm.ptInr} onChange={(e) => setPayslipForm({ ...payslipForm, ptInr: e.target.value })} />
                      <Input label="Payslip TDS (INR)" value={payslipForm.tdsInr} onChange={(e) => setPayslipForm({ ...payslipForm, tdsInr: e.target.value })} />
                      <Input label="Payslip net (INR)" value={payslipForm.netInr} onChange={(e) => setPayslipForm({ ...payslipForm, netInr: e.target.value })} />
                      <Input label="Payslip payroll run ID" value={payslipForm.payrollRunId} onChange={(e) => setPayslipForm({ ...payslipForm, payrollRunId: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'payslip' || !payslipForm.staffName.trim() || !payslipForm.grossInr.trim()}
                        onClick={() => void createPayslip()}
                      >
                        Create payslip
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
                      <TableHead>Device code</TableHead>
                      <TableHead>Location</TableHead>
                      <TableHead>Last sync</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {devices.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No biometric devices registered.</TableCell>
                      </TableRow>
                    ) : null}
                    {devices.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.deviceCode}</TableCell>
                        <TableCell>{row.location}</TableCell>
                        <TableCell>{row.lastSyncAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hrpay:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'SYNCED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `device-${row.id}`}
                                  onClick={() =>
                                    void act(`${BASE}/biometric-devices/${row.id}/status`, `device-${row.id}`, { status: 'SYNCED' }, 'PATCH')
                                  }
                                >
                                  Mark synced
                                </Button>
                              ) : null}
                              {row.status !== 'OFFLINE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `device-${row.id}`}
                                  onClick={() =>
                                    void act(`${BASE}/biometric-devices/${row.id}/status`, `device-${row.id}`, { status: 'OFFLINE' }, 'PATCH')
                                  }
                                >
                                  Mark offline
                                </Button>
                              ) : null}
                              {row.status !== 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `device-${row.id}`}
                                  onClick={() =>
                                    void act(`${BASE}/biometric-devices/${row.id}/status`, `device-${row.id}`, { status: 'ACTIVE' }, 'PATCH')
                                  }
                                >
                                  Activate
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

              <Can anyOf="hrpay:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Register biometric device</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Device code" value={deviceForm.deviceCode} onChange={(e) => setDeviceForm({ ...deviceForm, deviceCode: e.target.value })} />
                    <Input label="Device location" value={deviceForm.location} onChange={(e) => setDeviceForm({ ...deviceForm, location: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'device' || !deviceForm.deviceCode.trim() || !deviceForm.location.trim()}
                      onClick={() => void createDevice()}
                    >
                      Add device
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="attendance">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Staff</TableHead>
                      <TableHead>Work date</TableHead>
                      <TableHead>Punch in</TableHead>
                      <TableHead>Punch out</TableHead>
                      <TableHead>Hours</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {attendance.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No attendance recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {attendance.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.staffName}</TableCell>
                        <TableCell>{row.workDate}</TableCell>
                        <TableCell>{row.punchIn ?? '-'}</TableCell>
                        <TableCell>{row.punchOut ?? '-'}</TableCell>
                        <TableCell>{row.hoursWorked ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hrpay:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'PRESENT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `att-${row.id}`}
                                  onClick={() => void act(`${BASE}/attendance/${row.id}/status`, `att-${row.id}`, { status: 'PRESENT' }, 'PATCH')}
                                >
                                  Present
                                </Button>
                              ) : null}
                              {row.status !== 'HALF_DAY' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `att-${row.id}`}
                                  onClick={() => void act(`${BASE}/attendance/${row.id}/status`, `att-${row.id}`, { status: 'HALF_DAY' }, 'PATCH')}
                                >
                                  Half day
                                </Button>
                              ) : null}
                              {row.status !== 'ABSENT' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `att-${row.id}`}
                                  onClick={() => void act(`${BASE}/attendance/${row.id}/status`, `att-${row.id}`, { status: 'ABSENT' }, 'PATCH')}
                                >
                                  Absent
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

              <Can anyOf="hrpay:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record attendance</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Attendance staff name" value={attendanceForm.staffName} onChange={(e) => setAttendanceForm({ ...attendanceForm, staffName: e.target.value })} />
                    <Input label="Work date" type="date" value={attendanceForm.workDate} onChange={(e) => setAttendanceForm({ ...attendanceForm, workDate: e.target.value })} />
                    <Input label="Hours worked" value={attendanceForm.hoursWorked} onChange={(e) => setAttendanceForm({ ...attendanceForm, hoursWorked: e.target.value })} />
                    <Select label="Attendance status" value={attendanceForm.status} onChange={(e) => setAttendanceForm({ ...attendanceForm, status: e.target.value })}>
                      {['PRESENT', 'ABSENT', 'HALF_DAY'].map((s) => (
                        <option key={s} value={s}>
                          {s}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'attendance' || !attendanceForm.staffName.trim() || !attendanceForm.workDate}
                      onClick={() => void createAttendance()}
                    >
                      Save attendance
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="credentials">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Staff</TableHead>
                      <TableHead>Council reg no</TableHead>
                      <TableHead>Specialty</TableHead>
                      <TableHead>Valid until</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {credentials.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No credentials recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {credentials.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.staffName}</TableCell>
                        <TableCell>{row.councilRegNo ?? '-'}</TableCell>
                        <TableCell>{row.specialty ?? '-'}</TableCell>
                        <TableCell>{row.validUntil ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hrpay:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'VERIFIED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `cred-${row.id}`}
                                  onClick={() =>
                                    void act(`${BASE}/credentials/${row.id}/status`, `cred-${row.id}`, { status: 'VERIFIED' }, 'PATCH')
                                  }
                                >
                                  Verify
                                </Button>
                              ) : null}
                              {row.status !== 'SUSPENDED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `cred-${row.id}`}
                                  onClick={() =>
                                    void act(`${BASE}/credentials/${row.id}/status`, `cred-${row.id}`, { status: 'SUSPENDED' }, 'PATCH')
                                  }
                                >
                                  Suspend
                                </Button>
                              ) : null}
                              {row.status !== 'EXPIRED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `cred-${row.id}`}
                                  onClick={() =>
                                    void act(`${BASE}/credentials/${row.id}/status`, `cred-${row.id}`, { status: 'EXPIRED' }, 'PATCH')
                                  }
                                >
                                  Expire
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

              <Can anyOf="hrpay:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record credential</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Credential staff name" value={credentialForm.staffName} onChange={(e) => setCredentialForm({ ...credentialForm, staffName: e.target.value })} />
                      <Input label="Council registration no" value={credentialForm.councilRegNo} onChange={(e) => setCredentialForm({ ...credentialForm, councilRegNo: e.target.value })} />
                      <Input label="Credential specialty" value={credentialForm.specialty} onChange={(e) => setCredentialForm({ ...credentialForm, specialty: e.target.value })} />
                      <Input label="Valid until" type="date" value={credentialForm.validUntil} onChange={(e) => setCredentialForm({ ...credentialForm, validUntil: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Credential privileges"
                      rows={2}
                      value={credentialForm.privileges}
                      onChange={(e) => setCredentialForm({ ...credentialForm, privileges: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'credential' || !credentialForm.staffName.trim()}
                        onClick={() => void createCredential()}
                      >
                        Save credential
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="consultants">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Consultant</TableHead>
                      <TableHead>Specialty</TableHead>
                      <TableHead>Payout model</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {consultants.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No visiting consultants recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {consultants.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.consultantName}</TableCell>
                        <TableCell>{row.specialty ?? '-'}</TableCell>
                        <TableCell>{row.payoutModel ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hrpay:write:case">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `cons-${row.id}`}
                              onClick={() =>
                                void act(`${BASE}/visiting-consultants/${row.id}/status`, `cons-${row.id}`, {
                                  status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE',
                                }, 'PATCH')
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

              <Can anyOf="hrpay:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add visiting consultant</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Consultant name" value={consultantForm.consultantName} onChange={(e) => setConsultantForm({ ...consultantForm, consultantName: e.target.value })} />
                    <Input label="Consultant specialty" value={consultantForm.specialty} onChange={(e) => setConsultantForm({ ...consultantForm, specialty: e.target.value })} />
                    <Input label="Payout model" value={consultantForm.payoutModel} onChange={(e) => setConsultantForm({ ...consultantForm, payoutModel: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'consultant' || !consultantForm.consultantName.trim()}
                      onClick={() => void createConsultant()}
                    >
                      Add consultant
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="openings">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Position</TableHead>
                      <TableHead>Department</TableHead>
                      <TableHead>Vacancies</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {openings.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No recruitment openings recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {openings.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.position}</TableCell>
                        <TableCell>{row.department ?? '-'}</TableCell>
                        <TableCell>{row.vacancies}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hrpay:write:case">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `open-${row.id}`}
                              onClick={() =>
                                void act(`${BASE}/openings/${row.id}/status`, `open-${row.id}`, {
                                  status: row.status === 'OPEN' ? 'CLOSED' : 'OPEN',
                                }, 'PATCH')
                              }
                            >
                              {row.status === 'OPEN' ? 'Close' : 'Reopen'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="hrpay:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New opening</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Opening position" value={openingForm.position} onChange={(e) => setOpeningForm({ ...openingForm, position: e.target.value })} />
                    <Input label="Opening department" value={openingForm.department} onChange={(e) => setOpeningForm({ ...openingForm, department: e.target.value })} />
                    <Input label="Vacancies" value={openingForm.vacancies} onChange={(e) => setOpeningForm({ ...openingForm, vacancies: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'opening' || !openingForm.position.trim()} onClick={() => void createOpening()}>
                      Create opening
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="applications">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Candidate</TableHead>
                      <TableHead>Stage</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {applications.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No candidate applications recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {applications.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.candidateName}</TableCell>
                        <TableCell>{row.stage}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hrpay:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {NEXT_STAGE[row.status] ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `app-${row.id}`}
                                  onClick={() =>
                                    void act(`${BASE}/applications/${row.id}/status`, `app-${row.id}`, { status: NEXT_STAGE[row.status] }, 'PATCH')
                                  }
                                >
                                  Advance
                                </Button>
                              ) : null}
                              {!['HIRED', 'REJECTED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `app-${row.id}`}
                                  onClick={() =>
                                    void act(`${BASE}/applications/${row.id}/status`, `app-${row.id}`, { status: 'REJECTED' }, 'PATCH')
                                  }
                                >
                                  Reject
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

              <Can anyOf="hrpay:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New application</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Candidate name" value={applicationForm.candidateName} onChange={(e) => setApplicationForm({ ...applicationForm, candidateName: e.target.value })} />
                    <Select label="Application stage" value={applicationForm.stage} onChange={(e) => setApplicationForm({ ...applicationForm, stage: e.target.value })}>
                      {APPLICATION_STAGES.map((s) => (
                        <option key={s} value={s}>
                          {s}
                        </option>
                      ))}
                    </Select>
                    <Input label="Opening ID" value={applicationForm.openingId} onChange={(e) => setApplicationForm({ ...applicationForm, openingId: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'application' || !applicationForm.candidateName.trim()}
                      onClick={() => void createApplication()}
                    >
                      Add application
                    </Button>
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
                      <TableHead>Due date</TableHead>
                      <TableHead>Completed on</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {training.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No competency training assigned.</TableCell>
                      </TableRow>
                    ) : null}
                    {training.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.staffName}</TableCell>
                        <TableCell>{row.courseName}</TableCell>
                        <TableCell>{row.dueDate ?? '-'}</TableCell>
                        <TableCell>{row.completedOn ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="hrpay:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'COMPLETED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `trn-${row.id}`}
                                  onClick={() =>
                                    void act(`${BASE}/training/${row.id}/status`, `trn-${row.id}`, { status: 'COMPLETED' }, 'PATCH')
                                  }
                                >
                                  Complete
                                </Button>
                              ) : null}
                              {row.status !== 'OVERDUE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `trn-${row.id}`}
                                  onClick={() =>
                                    void act(`${BASE}/training/${row.id}/status`, `trn-${row.id}`, { status: 'OVERDUE' }, 'PATCH')
                                  }
                                >
                                  Mark overdue
                                </Button>
                              ) : null}
                              {row.status !== 'ASSIGNED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `trn-${row.id}`}
                                  onClick={() =>
                                    void act(`${BASE}/training/${row.id}/status`, `trn-${row.id}`, { status: 'ASSIGNED' }, 'PATCH')
                                  }
                                >
                                  Reassign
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

              <Can anyOf="hrpay:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Assign training</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Training staff name" value={trainingForm.staffName} onChange={(e) => setTrainingForm({ ...trainingForm, staffName: e.target.value })} />
                    <Input label="Course name" value={trainingForm.courseName} onChange={(e) => setTrainingForm({ ...trainingForm, courseName: e.target.value })} />
                    <Input label="Training due date" type="date" value={trainingForm.dueDate} onChange={(e) => setTrainingForm({ ...trainingForm, dueDate: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'training' || !trainingForm.staffName.trim() || !trainingForm.courseName.trim()}
                      onClick={() => void createTraining()}
                    >
                      Assign training
                    </Button>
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
