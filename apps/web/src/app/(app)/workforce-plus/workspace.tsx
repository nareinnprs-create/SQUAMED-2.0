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
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const LEAVE_TYPES = ['CASUAL', 'SICK', 'EARNED', 'MATERNITY'];
const FATIGUE_STATUSES = ['OK', 'WARN', 'HIGH'];
const BASE = '/workforce-plus';

interface ShiftSwap {
  id: string;
  requesterName: string;
  shiftDate: string;
  shiftCode: string;
  targetStaffName: string | null;
  status: string;
}

interface LeaveRequest {
  id: string;
  staffName: string;
  leaveType: string;
  fromDate: string;
  toDate: string;
  status: string;
}

interface OvertimeRecord {
  id: string;
  staffName: string;
  workDate: string;
  overtimeHours: number;
  reason: string | null;
  status: string;
}

interface FatigueScore {
  id: string;
  staffName: string;
  period: string;
  consecutiveNights: number;
  hoursLast7d: number;
  score: number;
  status: string;
  recordedAt: string | null;
}

interface CredentialAlert {
  id: string;
  staffName: string;
  credentialType: string;
  expiryDate: string;
  status: string;
}

interface TrainingMatrixRow {
  id: string;
  roleCode: string;
  courseCode: string;
  mandatory: boolean;
  status: string;
}

interface TrainingComplianceRow {
  id: string;
  staffName: string;
  courseCode: string;
  dueDate: string | null;
  status: string;
  completedOn: string | null;
}

interface RosterForecast {
  id: string;
  ward: string;
  shiftDate: string;
  shiftCode: string;
  requiredStaff: number;
  availableStaff: number;
  status: string;
}

interface Summary {
  pendingShiftSwaps: number;
  pendingLeaveRequests: number;
  pendingOvertime: number;
  highFatigueScores: number;
  openCredentialAlerts: number;
  activeTrainingMatrix: number;
  dueTrainingCompliance: number;
  rosterShortages: number;
}

const emptySwapForm = { requesterName: '', shiftDate: '', shiftCode: '', targetStaffName: '' };
const emptyLeaveForm = { staffName: '', leaveType: 'CASUAL', fromDate: '', toDate: '' };
const emptyOvertimeForm = { staffName: '', workDate: '', overtimeHours: '', reason: '' };
const emptyFatigueForm = {
  staffName: '',
  period: '',
  consecutiveNights: '0',
  hoursLast7d: '0',
  score: '',
  status: 'OK',
};
const emptyCredentialForm = { staffName: '', credentialType: '', expiryDate: '' };
const emptyMatrixForm = { roleCode: '', courseCode: '', mandatory: 'true' };
const emptyComplianceForm = { staffName: '', courseCode: '', dueDate: '' };
const emptyForecastForm = {
  ward: '',
  shiftDate: '',
  shiftCode: '',
  requiredStaff: '',
  availableStaff: '',
};

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['APPROVED', 'COMPLETED', 'ACKNOWLEDGED', 'ACTIVE', 'BALANCED', 'SURPLUS', 'OK'].includes(upper)) return 'success';
  if (['REJECTED', 'CANCELLED', 'EXPIRED', 'OVERDUE', 'SHORTAGE', 'HIGH', 'INACTIVE'].includes(upper)) return 'critical';
  if (['REQUESTED', 'PENDING', 'OPEN', 'DUE', 'WARN'].includes(upper)) return 'warning';
  return 'neutral';
}

export function WorkforcePlusWorkspace({
  apiFetch,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
}) {
  const [tab, setTab] = useState('shift-swaps');
  const [swaps, setSwaps] = useState<ShiftSwap[]>([]);
  const [leave, setLeave] = useState<LeaveRequest[]>([]);
  const [overtime, setOvertime] = useState<OvertimeRecord[]>([]);
  const [fatigue, setFatigue] = useState<FatigueScore[]>([]);
  const [credentials, setCredentials] = useState<CredentialAlert[]>([]);
  const [matrix, setMatrix] = useState<TrainingMatrixRow[]>([]);
  const [compliance, setCompliance] = useState<TrainingComplianceRow[]>([]);
  const [forecast, setForecast] = useState<RosterForecast[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [swapForm, setSwapForm] = useState(emptySwapForm);
  const [leaveForm, setLeaveForm] = useState(emptyLeaveForm);
  const [overtimeForm, setOvertimeForm] = useState(emptyOvertimeForm);
  const [fatigueForm, setFatigueForm] = useState(emptyFatigueForm);
  const [credentialForm, setCredentialForm] = useState(emptyCredentialForm);
  const [matrixForm, setMatrixForm] = useState(emptyMatrixForm);
  const [complianceForm, setComplianceForm] = useState(emptyComplianceForm);
  const [forecastForm, setForecastForm] = useState(emptyForecastForm);

  const load = useCallback(async () => {
    try {
      const [sw, lv, ot, ft, cr, mx, cp, rf, sum] = await Promise.all([
        apiFetch<ShiftSwap[]>(`${BASE}/shift-swaps`).catch(() => [] as ShiftSwap[]),
        apiFetch<LeaveRequest[]>(`${BASE}/leave`).catch(() => [] as LeaveRequest[]),
        apiFetch<OvertimeRecord[]>(`${BASE}/overtime`).catch(() => [] as OvertimeRecord[]),
        apiFetch<FatigueScore[]>(`${BASE}/fatigue`).catch(() => [] as FatigueScore[]),
        apiFetch<CredentialAlert[]>(`${BASE}/credential-alerts`).catch(() => [] as CredentialAlert[]),
        apiFetch<TrainingMatrixRow[]>(`${BASE}/training-matrix`).catch(() => [] as TrainingMatrixRow[]),
        apiFetch<TrainingComplianceRow[]>(`${BASE}/training-compliance`).catch(() => [] as TrainingComplianceRow[]),
        apiFetch<RosterForecast[]>(`${BASE}/roster-forecast`).catch(() => [] as RosterForecast[]),
        apiFetch<Summary>(`${BASE}/summary`).catch(() => null),
      ]);
      setSwaps(Array.isArray(sw) ? sw : []);
      setLeave(Array.isArray(lv) ? lv : []);
      setOvertime(Array.isArray(ot) ? ot : []);
      setFatigue(Array.isArray(ft) ? ft : []);
      setCredentials(Array.isArray(cr) ? cr : []);
      setMatrix(Array.isArray(mx) ? mx : []);
      setCompliance(Array.isArray(cp) ? cp : []);
      setForecast(Array.isArray(rf) ? rf : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load workforce workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['workforceplus'], load);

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

  async function createSwap() {
    const ok = await act(`${BASE}/shift-swaps`, 'swap', {
      requesterName: swapForm.requesterName,
      shiftDate: swapForm.shiftDate,
      shiftCode: swapForm.shiftCode,
      targetStaffName: swapForm.targetStaffName || null,
    });
    if (ok) {
      setSwapForm(emptySwapForm);
      setNotice('Shift swap requested.');
    }
  }

  async function createLeave() {
    const ok = await act(`${BASE}/leave`, 'leave', {
      staffName: leaveForm.staffName,
      leaveType: leaveForm.leaveType,
      fromDate: leaveForm.fromDate,
      toDate: leaveForm.toDate,
    });
    if (ok) {
      setLeaveForm(emptyLeaveForm);
      setNotice('Leave request submitted.');
    }
  }

  async function createOvertime() {
    const ok = await act(`${BASE}/overtime`, 'overtime', {
      staffName: overtimeForm.staffName,
      workDate: overtimeForm.workDate,
      overtimeHours: Number(overtimeForm.overtimeHours),
      reason: overtimeForm.reason || null,
    });
    if (ok) {
      setOvertimeForm(emptyOvertimeForm);
      setNotice('Overtime recorded.');
    }
  }

  async function createFatigue() {
    const ok = await act(`${BASE}/fatigue`, 'fatigue', {
      staffName: fatigueForm.staffName,
      period: fatigueForm.period,
      consecutiveNights: Number(fatigueForm.consecutiveNights),
      hoursLast7d: Number(fatigueForm.hoursLast7d),
      score: Number(fatigueForm.score),
      status: fatigueForm.status,
    });
    if (ok) {
      setFatigueForm(emptyFatigueForm);
      setNotice('Fatigue score recorded.');
    }
  }

  async function createCredential() {
    const ok = await act(`${BASE}/credential-alerts`, 'credential', {
      staffName: credentialForm.staffName,
      credentialType: credentialForm.credentialType,
      expiryDate: credentialForm.expiryDate,
    });
    if (ok) {
      setCredentialForm(emptyCredentialForm);
      setNotice('Credential alert created.');
    }
  }

  async function createMatrix() {
    const ok = await act(`${BASE}/training-matrix`, 'matrix', {
      roleCode: matrixForm.roleCode,
      courseCode: matrixForm.courseCode,
      mandatory: matrixForm.mandatory === 'true',
    });
    if (ok) {
      setMatrixForm(emptyMatrixForm);
      setNotice('Training matrix row added.');
    }
  }

  async function createCompliance() {
    const ok = await act(`${BASE}/training-compliance`, 'compliance', {
      staffName: complianceForm.staffName,
      courseCode: complianceForm.courseCode,
      dueDate: complianceForm.dueDate || null,
    });
    if (ok) {
      setComplianceForm(emptyComplianceForm);
      setNotice('Compliance record created.');
    }
  }

  async function createForecast() {
    const ok = await act(`${BASE}/roster-forecast`, 'forecast', {
      ward: forecastForm.ward,
      shiftDate: forecastForm.shiftDate,
      shiftCode: forecastForm.shiftCode,
      requiredStaff: Number(forecastForm.requiredStaff),
      availableStaff: Number(forecastForm.availableStaff),
    });
    if (ok) {
      setForecastForm(emptyForecastForm);
      setNotice('Roster forecast created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Pending shift swaps', value: String(summary.pendingShiftSwaps ?? 0) },
        { label: 'Pending leave requests', value: String(summary.pendingLeaveRequests ?? 0) },
        { label: 'Pending overtime', value: String(summary.pendingOvertime ?? 0) },
        { label: 'High fatigue scores', value: String(summary.highFatigueScores ?? 0) },
        { label: 'Open credential alerts', value: String(summary.openCredentialAlerts ?? 0) },
        { label: 'Active training matrix', value: String(summary.activeTrainingMatrix ?? 0) },
        { label: 'Due training compliance', value: String(summary.dueTrainingCompliance ?? 0) },
        { label: 'Roster shortages', value: String(summary.rosterShortages ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Workforce Plus')}
        description="Shift swaps, leave, overtime, fatigue, credential alerts, training matrix and roster forecasting."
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
            <TabsTrigger value="shift-swaps">Shift swaps</TabsTrigger>
            <TabsTrigger value="leave">Leave</TabsTrigger>
            <TabsTrigger value="overtime">Overtime</TabsTrigger>
            <TabsTrigger value="fatigue">Fatigue</TabsTrigger>
            <TabsTrigger value="credential-alerts">Credential alerts</TabsTrigger>
            <TabsTrigger value="training-matrix">Training matrix</TabsTrigger>
            <TabsTrigger value="training-compliance">Training compliance</TabsTrigger>
            <TabsTrigger value="roster-forecast">Roster forecast</TabsTrigger>
          </TabsList>

          <TabsContent value="shift-swaps">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Requester</TableHead>
                      <TableHead>Shift date</TableHead>
                      <TableHead>Shift code</TableHead>
                      <TableHead>Target staff</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {swaps.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No shift swap requests.</TableCell>
                      </TableRow>
                    ) : null}
                    {swaps.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.requesterName}</TableCell>
                        <TableCell>{row.shiftDate}</TableCell>
                        <TableCell>{row.shiftCode}</TableCell>
                        <TableCell>{row.targetStaffName ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="workforceplus:write:case">
                            {row.status === 'REQUESTED' ? (
                              <div style={{ display: 'flex', gap: 6 }}>
                                <Button
                                  size="sm"
                                  disabled={busy === `swap-${row.id}`}
                                  onClick={() => void act(`${BASE}/shift-swaps/${row.id}/status`, `swap-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                >
                                  Approve
                                </Button>
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `swap-${row.id}`}
                                  onClick={() => void act(`${BASE}/shift-swaps/${row.id}/status`, `swap-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                >
                                  Reject
                                </Button>
                              </div>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="workforceplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Request shift swap</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Swap requester" value={swapForm.requesterName} onChange={(e) => setSwapForm({ ...swapForm, requesterName: e.target.value })} />
                    <Input label="Shift date" type="date" value={swapForm.shiftDate} onChange={(e) => setSwapForm({ ...swapForm, shiftDate: e.target.value })} />
                    <Input label="Shift code" value={swapForm.shiftCode} onChange={(e) => setSwapForm({ ...swapForm, shiftCode: e.target.value })} />
                    <Input label="Target staff" value={swapForm.targetStaffName} onChange={(e) => setSwapForm({ ...swapForm, targetStaffName: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'swap' || !swapForm.requesterName.trim() || !swapForm.shiftDate || !swapForm.shiftCode.trim()}
                      onClick={() => void createSwap()}
                    >
                      Create shift swap
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="leave">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Staff</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>From</TableHead>
                      <TableHead>To</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {leave.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No leave requests.</TableCell>
                      </TableRow>
                    ) : null}
                    {leave.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.staffName}</TableCell>
                        <TableCell>{row.leaveType}</TableCell>
                        <TableCell>{row.fromDate}</TableCell>
                        <TableCell>{row.toDate}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="workforceplus:write:case">
                            {row.status === 'REQUESTED' ? (
                              <div style={{ display: 'flex', gap: 6 }}>
                                <Button
                                  size="sm"
                                  disabled={busy === `leave-${row.id}`}
                                  onClick={() => void act(`${BASE}/leave/${row.id}/status`, `leave-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                >
                                  Approve
                                </Button>
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `leave-${row.id}`}
                                  onClick={() => void act(`${BASE}/leave/${row.id}/status`, `leave-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                >
                                  Reject
                                </Button>
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `leave-${row.id}`}
                                  onClick={() => void act(`${BASE}/leave/${row.id}/status`, `leave-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                >
                                  Cancel leave
                                </Button>
                              </div>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="workforceplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Request leave</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Leave staff" value={leaveForm.staffName} onChange={(e) => setLeaveForm({ ...leaveForm, staffName: e.target.value })} />
                    <Select label="Leave type" value={leaveForm.leaveType} onChange={(e) => setLeaveForm({ ...leaveForm, leaveType: e.target.value })}>
                      {LEAVE_TYPES.map((type) => (
                        <option key={type} value={type}>
                          {type}
                        </option>
                      ))}
                    </Select>
                    <Input label="From date" type="date" value={leaveForm.fromDate} onChange={(e) => setLeaveForm({ ...leaveForm, fromDate: e.target.value })} />
                    <Input label="To date" type="date" value={leaveForm.toDate} onChange={(e) => setLeaveForm({ ...leaveForm, toDate: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'leave' || !leaveForm.staffName.trim() || !leaveForm.fromDate || !leaveForm.toDate}
                      onClick={() => void createLeave()}
                    >
                      Create leave request
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="overtime">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Staff</TableHead>
                      <TableHead>Work date</TableHead>
                      <TableHead>Hours</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {overtime.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No overtime records.</TableCell>
                      </TableRow>
                    ) : null}
                    {overtime.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.staffName}</TableCell>
                        <TableCell>{row.workDate}</TableCell>
                        <TableCell>{row.overtimeHours}</TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="workforceplus:write:case">
                            {row.status === 'PENDING' ? (
                              <div style={{ display: 'flex', gap: 6 }}>
                                <Button
                                  size="sm"
                                  disabled={busy === `ot-${row.id}`}
                                  onClick={() => void act(`${BASE}/overtime/${row.id}/status`, `ot-${row.id}`, { status: 'APPROVED' }, 'PATCH')}
                                >
                                  Approve
                                </Button>
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `ot-${row.id}`}
                                  onClick={() => void act(`${BASE}/overtime/${row.id}/status`, `ot-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                >
                                  Reject
                                </Button>
                              </div>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="workforceplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record overtime</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Overtime staff" value={overtimeForm.staffName} onChange={(e) => setOvertimeForm({ ...overtimeForm, staffName: e.target.value })} />
                    <Input label="Work date" type="date" value={overtimeForm.workDate} onChange={(e) => setOvertimeForm({ ...overtimeForm, workDate: e.target.value })} />
                    <Input label="Overtime hours" value={overtimeForm.overtimeHours} onChange={(e) => setOvertimeForm({ ...overtimeForm, overtimeHours: e.target.value })} />
                    <Input label="Overtime reason" value={overtimeForm.reason} onChange={(e) => setOvertimeForm({ ...overtimeForm, reason: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'overtime' || !overtimeForm.staffName.trim() || !overtimeForm.workDate || !overtimeForm.overtimeHours}
                      onClick={() => void createOvertime()}
                    >
                      Create overtime record
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="fatigue">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Staff</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Consecutive nights</TableHead>
                      <TableHead>Hours (7d)</TableHead>
                      <TableHead>Score</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {fatigue.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No fatigue scores recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {fatigue.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.staffName}</TableCell>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.consecutiveNights}</TableCell>
                        <TableCell>{row.hoursLast7d}</TableCell>
                        <TableCell>{row.score}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="workforceplus:write:case">
                            {row.status !== 'HIGH' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `fatigue-${row.id}`}
                                onClick={() => void act(`${BASE}/fatigue/${row.id}/status`, `fatigue-${row.id}`, { status: 'HIGH' }, 'PATCH')}
                              >
                                Escalate high
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                disabled={busy === `fatigue-${row.id}`}
                                onClick={() => void act(`${BASE}/fatigue/${row.id}/status`, `fatigue-${row.id}`, { status: 'OK' }, 'PATCH')}
                              >
                                Clear
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="workforceplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record fatigue score</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Fatigue staff" value={fatigueForm.staffName} onChange={(e) => setFatigueForm({ ...fatigueForm, staffName: e.target.value })} />
                    <Input label="Period" value={fatigueForm.period} onChange={(e) => setFatigueForm({ ...fatigueForm, period: e.target.value })} />
                    <Input label="Consecutive nights" value={fatigueForm.consecutiveNights} onChange={(e) => setFatigueForm({ ...fatigueForm, consecutiveNights: e.target.value })} />
                    <Input label="Hours last 7d" value={fatigueForm.hoursLast7d} onChange={(e) => setFatigueForm({ ...fatigueForm, hoursLast7d: e.target.value })} />
                    <Input label="Fatigue score" value={fatigueForm.score} onChange={(e) => setFatigueForm({ ...fatigueForm, score: e.target.value })} />
                    <Select label="Fatigue status" value={fatigueForm.status} onChange={(e) => setFatigueForm({ ...fatigueForm, status: e.target.value })}>
                      {FATIGUE_STATUSES.map((status) => (
                        <option key={status} value={status}>
                          {status}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'fatigue' || !fatigueForm.staffName.trim() || !fatigueForm.period.trim() || !fatigueForm.score}
                      onClick={() => void createFatigue()}
                    >
                      Record fatigue score
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="credential-alerts">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Staff</TableHead>
                      <TableHead>Credential</TableHead>
                      <TableHead>Expiry date</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {credentials.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No credential alerts.</TableCell>
                      </TableRow>
                    ) : null}
                    {credentials.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.staffName}</TableCell>
                        <TableCell>{row.credentialType}</TableCell>
                        <TableCell>{row.expiryDate}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="workforceplus:write:case">
                            {row.status === 'OPEN' ? (
                              <div style={{ display: 'flex', gap: 6 }}>
                                <Button
                                  size="sm"
                                  disabled={busy === `cred-${row.id}`}
                                  onClick={() => void act(`${BASE}/credential-alerts/${row.id}/status`, `cred-${row.id}`, { status: 'ACKNOWLEDGED' }, 'PATCH')}
                                >
                                  Acknowledge
                                </Button>
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `cred-${row.id}`}
                                  onClick={() => void act(`${BASE}/credential-alerts/${row.id}/status`, `cred-${row.id}`, { status: 'EXPIRED' }, 'PATCH')}
                                >
                                  Mark expired
                                </Button>
                              </div>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="workforceplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create credential alert</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Credential staff" value={credentialForm.staffName} onChange={(e) => setCredentialForm({ ...credentialForm, staffName: e.target.value })} />
                    <Input label="Credential type" value={credentialForm.credentialType} onChange={(e) => setCredentialForm({ ...credentialForm, credentialType: e.target.value })} />
                    <Input label="Expiry date" type="date" value={credentialForm.expiryDate} onChange={(e) => setCredentialForm({ ...credentialForm, expiryDate: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'credential' || !credentialForm.staffName.trim() || !credentialForm.credentialType.trim() || !credentialForm.expiryDate}
                      onClick={() => void createCredential()}
                    >
                      Create credential alert
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="training-matrix">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Role</TableHead>
                      <TableHead>Course</TableHead>
                      <TableHead>Mandatory</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {matrix.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No training matrix rows.</TableCell>
                      </TableRow>
                    ) : null}
                    {matrix.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.roleCode}</TableCell>
                        <TableCell>{row.courseCode}</TableCell>
                        <TableCell>{row.mandatory ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="workforceplus:manage:roster">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `matrix-${row.id}`}
                              onClick={() =>
                                void act(
                                  `${BASE}/training-matrix/${row.id}/status`,
                                  `matrix-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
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
              <Can anyOf="workforceplus:manage:roster">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add training matrix row</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Role code" value={matrixForm.roleCode} onChange={(e) => setMatrixForm({ ...matrixForm, roleCode: e.target.value })} />
                    <Input label="Course code" value={matrixForm.courseCode} onChange={(e) => setMatrixForm({ ...matrixForm, courseCode: e.target.value })} />
                    <Select label="Mandatory" value={matrixForm.mandatory} onChange={(e) => setMatrixForm({ ...matrixForm, mandatory: e.target.value })}>
                      <option value="true">Yes</option>
                      <option value="false">No</option>
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'matrix' || !matrixForm.roleCode.trim() || !matrixForm.courseCode.trim()}
                      onClick={() => void createMatrix()}
                    >
                      Add training matrix row
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="training-compliance">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Staff</TableHead>
                      <TableHead>Course</TableHead>
                      <TableHead>Due date</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Completed on</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {compliance.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No training compliance records.</TableCell>
                      </TableRow>
                    ) : null}
                    {compliance.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.staffName}</TableCell>
                        <TableCell>{row.courseCode}</TableCell>
                        <TableCell>{row.dueDate ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.completedOn ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="workforceplus:write:case">
                            {row.status !== 'COMPLETED' ? (
                              <div style={{ display: 'flex', gap: 6 }}>
                                <Button
                                  size="sm"
                                  disabled={busy === `comp-${row.id}`}
                                  onClick={() => void act(`${BASE}/training-compliance/${row.id}/status`, `comp-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Mark completed
                                </Button>
                                {row.status !== 'OVERDUE' ? (
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `comp-${row.id}`}
                                    onClick={() => void act(`${BASE}/training-compliance/${row.id}/status`, `comp-${row.id}`, { status: 'OVERDUE' }, 'PATCH')}
                                  >
                                    Mark overdue
                                  </Button>
                                ) : null}
                              </div>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="workforceplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create compliance record</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Compliance staff" value={complianceForm.staffName} onChange={(e) => setComplianceForm({ ...complianceForm, staffName: e.target.value })} />
                    <Input label="Compliance course" value={complianceForm.courseCode} onChange={(e) => setComplianceForm({ ...complianceForm, courseCode: e.target.value })} />
                    <Input label="Due date" type="date" value={complianceForm.dueDate} onChange={(e) => setComplianceForm({ ...complianceForm, dueDate: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'compliance' || !complianceForm.staffName.trim() || !complianceForm.courseCode.trim()}
                      onClick={() => void createCompliance()}
                    >
                      Create compliance record
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="roster-forecast">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Ward</TableHead>
                      <TableHead>Shift date</TableHead>
                      <TableHead>Shift code</TableHead>
                      <TableHead>Required</TableHead>
                      <TableHead>Available</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {forecast.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No roster forecasts.</TableCell>
                      </TableRow>
                    ) : null}
                    {forecast.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.ward}</TableCell>
                        <TableCell>{row.shiftDate}</TableCell>
                        <TableCell>{row.shiftCode}</TableCell>
                        <TableCell>{row.requiredStaff}</TableCell>
                        <TableCell>{row.availableStaff}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="workforceplus:manage:roster">
                            {row.status !== 'SHORTAGE' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `forecast-${row.id}`}
                                onClick={() => void act(`${BASE}/roster-forecast/${row.id}/status`, `forecast-${row.id}`, { status: 'SHORTAGE' }, 'PATCH')}
                              >
                                Flag shortage
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                disabled={busy === `forecast-${row.id}`}
                                onClick={() => void act(`${BASE}/roster-forecast/${row.id}/status`, `forecast-${row.id}`, { status: 'BALANCED' }, 'PATCH')}
                              >
                                Mark balanced
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
              <Can anyOf="workforceplus:manage:roster">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create roster forecast</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Ward" value={forecastForm.ward} onChange={(e) => setForecastForm({ ...forecastForm, ward: e.target.value })} />
                    <Input label="Forecast shift date" type="date" value={forecastForm.shiftDate} onChange={(e) => setForecastForm({ ...forecastForm, shiftDate: e.target.value })} />
                    <Input label="Forecast shift code" value={forecastForm.shiftCode} onChange={(e) => setForecastForm({ ...forecastForm, shiftCode: e.target.value })} />
                    <Input label="Required staff" value={forecastForm.requiredStaff} onChange={(e) => setForecastForm({ ...forecastForm, requiredStaff: e.target.value })} />
                    <Input label="Available staff" value={forecastForm.availableStaff} onChange={(e) => setForecastForm({ ...forecastForm, availableStaff: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={
                        busy === 'forecast' ||
                        !forecastForm.ward.trim() ||
                        !forecastForm.shiftDate ||
                        !forecastForm.shiftCode.trim() ||
                        forecastForm.requiredStaff === '' ||
                        forecastForm.availableStaff === ''
                      }
                      onClick={() => void createForecast()}
                    >
                      Create roster forecast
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
