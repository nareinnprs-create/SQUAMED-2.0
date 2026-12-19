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
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
  Textarea,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { formatIndianDate, localDate } from '@/lib/format-inr';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface OptionDepartment {
  id: string;
  name: string;
}

interface OptionDoctor {
  id: string;
  name: string;
  registrationNumber?: string | null;
  qualification?: string | null;
}

interface VisitingConsultant {
  id: string;
  fullName: string;
  registrationNumber?: string | null;
  qualification?: string | null;
  specialty?: string | null;
  departmentId?: string | null;
  departmentName?: string | null;
  phone?: string | null;
  email?: string | null;
  visitFeeInr?: number | string;
  commissionPercent?: number | string;
  active?: boolean;
}

interface OpdSession {
  id: string;
  doctorId?: string | null;
  doctorName?: string | null;
  visitingConsultantId?: string | null;
  visitingConsultantName?: string | null;
  departmentId?: string | null;
  departmentName?: string | null;
  weekday: number;
  session: string;
  startTime: string;
  endTime: string;
  tokenCap: number;
  roomNumber?: string | null;
  consultantType: string;
  active: boolean;
}

interface CalendarEntry {
  date: string;
  weekday: number;
  sessionId: string;
  session: string;
  startTime: string;
  endTime: string;
  tokenCap: number;
  bookedCount: number;
  remainingTokens: number;
  full: boolean;
  roomNumber?: string | null;
  doctorName?: string | null;
  visitingConsultantName?: string | null;
  departmentId?: string | null;
  departmentName?: string | null;
  consultantType: string;
}

interface RosterEntry {
  id: string;
  dutyDate: string;
  shift: string;
  doctorId?: string | null;
  doctorName?: string | null;
  staffName?: string | null;
  departmentId?: string | null;
  departmentName?: string | null;
  dutyRole: string;
  phone?: string | null;
  notes?: string | null;
  active: boolean;
}

const WEEKDAYS = [
  { value: '1', label: 'Monday' },
  { value: '2', label: 'Tuesday' },
  { value: '3', label: 'Wednesday' },
  { value: '4', label: 'Thursday' },
  { value: '5', label: 'Friday' },
  { value: '6', label: 'Saturday' },
  { value: '7', label: 'Sunday' },
];

const SHIFTS = ['morning', 'evening', 'night', 'full_day'];

export function OpdSchedulingPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState('sessions');
  const [departments, setDepartments] = useState<OptionDepartment[]>([]);
  const [doctors, setDoctors] = useState<OptionDoctor[]>([]);
  const [visiting, setVisiting] = useState<VisitingConsultant[]>([]);
  const [sessions, setSessions] = useState<OpdSession[]>([]);
  const [roster, setRoster] = useState<RosterEntry[]>([]);
  const [calendar, setCalendar] = useState<CalendarEntry[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [sessionForm, setSessionForm] = useState({
    doctorId: '',
    visitingConsultantId: '',
    departmentId: '',
    weekday: '1',
    session: 'morning',
    startTime: '09:00',
    endTime: '13:00',
    tokenCap: '30',
    roomNumber: '',
  });
  const [consultantForm, setConsultantForm] = useState({
    fullName: '',
    registrationNumber: '',
    qualification: '',
    specialty: '',
    departmentId: '',
    phone: '',
    email: '',
    visitFeeInr: '',
    commissionPercent: '',
  });
  const [calendarFilter, setCalendarFilter] = useState({
    from: localDate(),
    to: localDate(new Date(Date.now() + 6 * 86_400_000)),
    departmentId: '',
  });
  const [rosterForm, setRosterForm] = useState({
    dutyDate: localDate(),
    shift: 'morning',
    doctorId: '',
    staffName: '',
    departmentId: '',
    dutyRole: 'duty_doctor',
    phone: '',
    notes: '',
  });

  const loadOptions = useCallback(async () => {
    try {
      const data = await apiFetch<{
        departments?: OptionDepartment[];
        doctors?: OptionDoctor[];
        visitingConsultants?: VisitingConsultant[];
      }>('/schedules/opd/options');
      const departments = data?.departments;
      const doctors = data?.doctors;
      const visitingConsultants = data?.visitingConsultants;
      setDepartments(Array.isArray(departments) ? departments : []);
      setDoctors(Array.isArray(doctors) ? doctors : []);
      setVisiting(Array.isArray(visitingConsultants) ? visitingConsultants : []);
    } catch {
      setDepartments([]);
      setDoctors([]);
      setVisiting([]);
    }
  }, [apiFetch]);

  const loadSessions = useCallback(async () => {
    setError(null);
    try {
      const rows = await apiFetch<OpdSession[]>('/schedules/opd/sessions');
      setSessions(Array.isArray(rows) ? rows : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load OPD sessions');
    }
  }, [apiFetch]);

  const loadVisiting = useCallback(async () => {
    setError(null);
    try {
      const rows = await apiFetch<VisitingConsultant[]>('/schedules/opd/visiting-consultants');
      setVisiting(Array.isArray(rows) ? rows : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load visiting consultants');
    }
  }, [apiFetch]);

  const loadRoster = useCallback(async () => {
    setError(null);
    try {
      const rows = await apiFetch<RosterEntry[]>('/schedules/opd/emergency-roster');
      setRoster(Array.isArray(rows) ? rows : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load emergency duty roster');
    }
  }, [apiFetch]);

  const loadCalendar = useCallback(async () => {
    setError(null);
    try {
      const params = new URLSearchParams();
      if (calendarFilter.from) params.set('from', calendarFilter.from);
      if (calendarFilter.to) params.set('to', calendarFilter.to);
      if (calendarFilter.departmentId) params.set('departmentId', calendarFilter.departmentId);
      const rows = await apiFetch<CalendarEntry[]>(`/schedules/opd/calendar?${params.toString()}`);
      setCalendar(Array.isArray(rows) ? rows : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load OPD calendar');
    }
  }, [apiFetch, calendarFilter]);

  useEffect(() => {
    void loadOptions();
    void loadSessions();
    void loadVisiting();
    void loadRoster();
  }, [loadOptions, loadSessions, loadVisiting, loadRoster]);

  useEffect(() => {
    if (tab === 'calendar') void loadCalendar();
  }, [loadCalendar, tab]);

  async function createSession() {
    const tokenCap = Number(sessionForm.tokenCap);
    if (!sessionForm.doctorId && !sessionForm.visitingConsultantId) {
      setError('Select a doctor or visiting consultant');
      return;
    }
    if (!Number.isFinite(tokenCap) || tokenCap <= 0) {
      setError('Token cap must be a positive number');
      return;
    }
    setBusy('session');
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/schedules/opd/sessions', {
        method: 'POST',
        body: JSON.stringify({
          doctorId: sessionForm.doctorId || undefined,
          visitingConsultantId: sessionForm.visitingConsultantId || undefined,
          departmentId: sessionForm.departmentId || undefined,
          weekday: Number(sessionForm.weekday),
          session: sessionForm.session,
          startTime: sessionForm.startTime,
          endTime: sessionForm.endTime,
          tokenCap,
          roomNumber: sessionForm.roomNumber.trim() || undefined,
          consultantType: sessionForm.visitingConsultantId ? 'visiting' : 'regular',
        }),
      });
      setNotice('OPD session added');
      await loadSessions();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to add OPD session');
    } finally {
      setBusy(null);
    }
  }

  async function deactivateSession(session: OpdSession) {
    setBusy(`session:${session.id}`);
    setError(null);
    try {
      await apiFetch(`/schedules/opd/sessions/${session.id}`, { method: 'DELETE' });
      await loadSessions();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to deactivate OPD session');
    } finally {
      setBusy(null);
    }
  }

  async function createConsultant() {
    if (!consultantForm.fullName.trim()) {
      setError('Visiting consultant name is required');
      return;
    }
    setBusy('consultant');
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/schedules/opd/visiting-consultants', {
        method: 'POST',
        body: JSON.stringify({
          fullName: consultantForm.fullName.trim(),
          registrationNumber: consultantForm.registrationNumber.trim() || undefined,
          qualification: consultantForm.qualification.trim() || undefined,
          specialty: consultantForm.specialty.trim() || undefined,
          departmentId: consultantForm.departmentId || undefined,
          phone: consultantForm.phone.trim() || undefined,
          email: consultantForm.email.trim() || undefined,
          visitFeeInr: consultantForm.visitFeeInr ? Number(consultantForm.visitFeeInr) : undefined,
          commissionPercent: consultantForm.commissionPercent ? Number(consultantForm.commissionPercent) : undefined,
        }),
      });
      setNotice('Visiting consultant added');
      setConsultantForm({
        ...consultantForm,
        fullName: '',
        registrationNumber: '',
        qualification: '',
        specialty: '',
        phone: '',
        email: '',
        visitFeeInr: '',
        commissionPercent: '',
      });
      await loadVisiting();
      await loadOptions();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to add visiting consultant');
    } finally {
      setBusy(null);
    }
  }

  async function deactivateConsultant(consultant: VisitingConsultant) {
    setBusy(`consultant:${consultant.id}`);
    setError(null);
    try {
      await apiFetch(`/schedules/opd/visiting-consultants/${consultant.id}`, { method: 'DELETE' });
      await loadVisiting();
      await loadOptions();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to deactivate visiting consultant');
    } finally {
      setBusy(null);
    }
  }

  async function createRoster() {
    if (!rosterForm.doctorId && !rosterForm.staffName.trim()) {
      setError('Select a doctor or enter staff name');
      return;
    }
    setBusy('roster');
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/schedules/opd/emergency-roster', {
        method: 'POST',
        body: JSON.stringify({
          dutyDate: rosterForm.dutyDate,
          shift: rosterForm.shift,
          doctorId: rosterForm.doctorId || undefined,
          staffName: rosterForm.staffName.trim() || undefined,
          departmentId: rosterForm.departmentId || undefined,
          dutyRole: rosterForm.dutyRole,
          phone: rosterForm.phone.trim() || undefined,
          notes: rosterForm.notes.trim() || undefined,
        }),
      });
      setNotice('Emergency duty roster entry added');
      setRosterForm({ ...rosterForm, staffName: '', phone: '', notes: '' });
      await loadRoster();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to add roster entry');
    } finally {
      setBusy(null);
    }
  }

  async function deactivateRoster(entry: RosterEntry) {
    setBusy(`roster:${entry.id}`);
    setError(null);
    try {
      await apiFetch(`/schedules/opd/emergency-roster/${entry.id}`, { method: 'DELETE' });
      await loadRoster();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to deactivate roster entry');
    } finally {
      setBusy(null);
    }
  }

  const deptName = (id?: string | null) => departments.find((d) => d.id === id)?.name ?? '-';
  const weekdayLabel = (value: number) => WEEKDAYS.find((day) => Number(day.value) === value)?.label ?? String(value);

  return (
    <ContentPanel>
      <Stack gap={12}>
        <div>
          <h2 style={{ margin: 0, fontSize: 16 }}>Indian OPD scheduling</h2>
          <p style={{ margin: '4px 0 0', fontSize: 13, color: 'var(--sq-fg-muted)' }}>
            Doctor OPD days, morning/evening sessions with token caps, visiting consultants, department-wise OPD calendar and emergency duty roster.
          </p>
        </div>
        {error ? <StatusIndicator tone="critical" label={error} /> : null}
        {notice ? <StatusIndicator tone="success" label={notice} /> : null}
        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="sessions">OPD sessions</TabsTrigger>
            <TabsTrigger value="visiting">Visiting consultants</TabsTrigger>
            <TabsTrigger value="calendar">OPD calendar</TabsTrigger>
            <TabsTrigger value="roster">Emergency roster</TabsTrigger>
          </TabsList>

          <TabsContent value="sessions">
            <Stack gap={12}>
              <Can anyOf="scheduling:write:opd">
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                  <div style={{ width: 180 }}>
                    <Select
                      label="Doctor"
                      value={sessionForm.doctorId}
                      onChange={(e) => setSessionForm({ ...sessionForm, doctorId: e.target.value, visitingConsultantId: '' })}
                    >
                      <option value="">Select doctor</option>
                      {doctors.map((doctor) => (
                        <option key={doctor.id} value={doctor.id}>
                          {doctor.name}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 200 }}>
                    <Select
                      label="Visiting consultant"
                      value={sessionForm.visitingConsultantId}
                      onChange={(e) =>
                        setSessionForm({ ...sessionForm, visitingConsultantId: e.target.value, doctorId: '' })
                      }
                    >
                      <option value="">None</option>
                      {visiting
                        .filter((vc) => vc.active !== false)
                        .map((vc) => (
                          <option key={vc.id} value={vc.id}>
                            {vc.fullName}
                          </option>
                        ))}
                    </Select>
                  </div>
                  <div style={{ width: 160 }}>
                    <Select
                      label="Department"
                      value={sessionForm.departmentId}
                      onChange={(e) => setSessionForm({ ...sessionForm, departmentId: e.target.value })}
                    >
                      <option value="">Any</option>
                      {departments.map((dept) => (
                        <option key={dept.id} value={dept.id}>
                          {dept.name}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 120 }}>
                    <Select
                      label="OPD day"
                      value={sessionForm.weekday}
                      onChange={(e) => setSessionForm({ ...sessionForm, weekday: e.target.value })}
                    >
                      {WEEKDAYS.map((day) => (
                        <option key={day.value} value={day.value}>
                          {day.label}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 110 }}>
                    <Select
                      label="Session"
                      value={sessionForm.session}
                      onChange={(e) => setSessionForm({ ...sessionForm, session: e.target.value })}
                    >
                      <option value="morning">Morning</option>
                      <option value="evening">Evening</option>
                    </Select>
                  </div>
                  <div style={{ width: 100 }}>
                    <Input
                      label="Start"
                      type="time"
                      value={sessionForm.startTime}
                      onChange={(e) => setSessionForm({ ...sessionForm, startTime: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 100 }}>
                    <Input
                      label="End"
                      type="time"
                      value={sessionForm.endTime}
                      onChange={(e) => setSessionForm({ ...sessionForm, endTime: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 100 }}>
                    <Input
                      label="Token cap"
                      type="number"
                      min="1"
                      value={sessionForm.tokenCap}
                      onChange={(e) => setSessionForm({ ...sessionForm, tokenCap: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input
                      label="Room"
                      value={sessionForm.roomNumber}
                      onChange={(e) => setSessionForm({ ...sessionForm, roomNumber: e.target.value })}
                    />
                  </div>
                  <Button loading={busy === 'session'} onClick={() => void createSession()}>
                    Add OPD session
                  </Button>
                </div>
              </Can>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>OPD day</TableHead>
                    <TableHead>Session</TableHead>
                    <TableHead>Time</TableHead>
                    <TableHead>Doctor / consultant</TableHead>
                    <TableHead>Department</TableHead>
                    <TableHead>Token cap</TableHead>
                    <TableHead>Room</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {sessions.length === 0 ? (
                    <TableRow>
                      <TableCell>No OPD sessions configured.</TableCell>
                    </TableRow>
                  ) : (
                    sessions.map((session) => (
                      <TableRow key={session.id}>
                        <TableCell>{weekdayLabel(session.weekday)}</TableCell>
                        <TableCell>{session.session}</TableCell>
                        <TableCell>
                          {session.startTime?.slice(0, 5)}–{session.endTime?.slice(0, 5)}
                        </TableCell>
                        <TableCell>
                          {session.doctorName ?? session.visitingConsultantName ?? '-'}
                          {session.consultantType === 'visiting' ? ' (Visiting)' : ''}
                        </TableCell>
                        <TableCell>{session.departmentName ?? deptName(session.departmentId)}</TableCell>
                        <TableCell>{session.tokenCap}</TableCell>
                        <TableCell>{session.roomNumber ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={session.active ? 'success' : 'neutral'}>
                            {session.active ? 'active' : 'inactive'}
                          </Badge>
                        </TableCell>
                        <TableCell>
                          {session.active ? (
                            <Can anyOf="scheduling:write:opd">
                              <Button
                                size="sm"
                                variant="ghost"
                                disabled={busy === `session:${session.id}`}
                                onClick={() => void deactivateSession(session)}
                              >
                                Deactivate
                              </Button>
                            </Can>
                          ) : null}
                        </TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </Stack>
          </TabsContent>

          <TabsContent value="visiting">
            <Stack gap={12}>
              <Can anyOf="scheduling:write:opd">
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                  <div style={{ width: 170 }}>
                    <Input
                      label="Full name"
                      value={consultantForm.fullName}
                      onChange={(e) => setConsultantForm({ ...consultantForm, fullName: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 140 }}>
                    <Input
                      label="Registration no."
                      value={consultantForm.registrationNumber}
                      onChange={(e) => setConsultantForm({ ...consultantForm, registrationNumber: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 150 }}>
                    <Input
                      label="Qualification"
                      value={consultantForm.qualification}
                      onChange={(e) => setConsultantForm({ ...consultantForm, qualification: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 140 }}>
                    <Input
                      label="Specialty"
                      value={consultantForm.specialty}
                      onChange={(e) => setConsultantForm({ ...consultantForm, specialty: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 160 }}>
                    <Select
                      label="Department"
                      value={consultantForm.departmentId}
                      onChange={(e) => setConsultantForm({ ...consultantForm, departmentId: e.target.value })}
                    >
                      <option value="">Any</option>
                      {departments.map((dept) => (
                        <option key={dept.id} value={dept.id}>
                          {dept.name}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 130 }}>
                    <Input
                      label="Phone"
                      value={consultantForm.phone}
                      onChange={(e) => setConsultantForm({ ...consultantForm, phone: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 160 }}>
                    <Input
                      label="Email"
                      value={consultantForm.email}
                      onChange={(e) => setConsultantForm({ ...consultantForm, email: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 110 }}>
                    <Input
                      label="Visit fee ₹"
                      type="number"
                      min="0"
                      value={consultantForm.visitFeeInr}
                      onChange={(e) => setConsultantForm({ ...consultantForm, visitFeeInr: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 110 }}>
                    <Input
                      label="Commission %"
                      type="number"
                      min="0"
                      value={consultantForm.commissionPercent}
                      onChange={(e) => setConsultantForm({ ...consultantForm, commissionPercent: e.target.value })}
                    />
                  </div>
                  <Button loading={busy === 'consultant'} onClick={() => void createConsultant()}>
                    Add visiting consultant
                  </Button>
                </div>
              </Can>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Name</TableHead>
                    <TableHead>Registration</TableHead>
                    <TableHead>Qualification</TableHead>
                    <TableHead>Specialty</TableHead>
                    <TableHead>Department</TableHead>
                    <TableHead>Visit fee</TableHead>
                    <TableHead>Commission %</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {visiting.length === 0 ? (
                    <TableRow>
                      <TableCell>No visiting consultants configured.</TableCell>
                    </TableRow>
                  ) : (
                    visiting.map((vc) => (
                      <TableRow key={vc.id}>
                        <TableCell>{vc.fullName}</TableCell>
                        <TableCell>{vc.registrationNumber ?? '-'}</TableCell>
                        <TableCell>{vc.qualification ?? '-'}</TableCell>
                        <TableCell>{vc.specialty ?? '-'}</TableCell>
                        <TableCell>{vc.departmentName ?? deptName(vc.departmentId)}</TableCell>
                        <TableCell>{vc.visitFeeInr ?? '-'}</TableCell>
                        <TableCell>{vc.commissionPercent ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={vc.active !== false ? 'success' : 'neutral'}>
                            {vc.active !== false ? 'active' : 'inactive'}
                          </Badge>
                        </TableCell>
                        <TableCell>
                          {vc.active !== false ? (
                            <Can anyOf="scheduling:write:opd">
                              <Button
                                size="sm"
                                variant="ghost"
                                disabled={busy === `consultant:${vc.id}`}
                                onClick={() => void deactivateConsultant(vc)}
                              >
                                Deactivate
                              </Button>
                            </Can>
                          ) : null}
                        </TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </Stack>
          </TabsContent>

          <TabsContent value="calendar">
            <Stack gap={12}>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ width: 150 }}>
                  <Input
                    label="From"
                    type="date"
                    value={calendarFilter.from}
                    onChange={(e) => setCalendarFilter({ ...calendarFilter, from: e.target.value })}
                  />
                </div>
                <div style={{ width: 150 }}>
                  <Input
                    label="To"
                    type="date"
                    value={calendarFilter.to}
                    onChange={(e) => setCalendarFilter({ ...calendarFilter, to: e.target.value })}
                  />
                </div>
                <div style={{ width: 180 }}>
                  <Select
                    label="Department"
                    value={calendarFilter.departmentId}
                    onChange={(e) => setCalendarFilter({ ...calendarFilter, departmentId: e.target.value })}
                  >
                    <option value="">All departments</option>
                    {departments.map((dept) => (
                      <option key={dept.id} value={dept.id}>
                        {dept.name}
                      </option>
                    ))}
                  </Select>
                </div>
                <Button size="sm" variant="outline" onClick={() => void loadCalendar()}>
                  Refresh calendar
                </Button>
              </div>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Date</TableHead>
                    <TableHead>Day</TableHead>
                    <TableHead>Department</TableHead>
                    <TableHead>Session</TableHead>
                    <TableHead>Time</TableHead>
                    <TableHead>Doctor / consultant</TableHead>
                    <TableHead>Tokens</TableHead>
                    <TableHead>Room</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {calendar.length === 0 ? (
                    <TableRow>
                      <TableCell>No OPD sessions in this range.</TableCell>
                    </TableRow>
                  ) : (
                    calendar.map((entry) => (
                      <TableRow key={`${entry.date}-${entry.sessionId}`}>
                        <TableCell>{formatIndianDate(entry.date)}</TableCell>
                        <TableCell>{weekdayLabel(entry.weekday)}</TableCell>
                        <TableCell>{entry.departmentName ?? '-'}</TableCell>
                        <TableCell>{entry.session}</TableCell>
                        <TableCell>
                          {entry.startTime?.slice(0, 5)}–{entry.endTime?.slice(0, 5)}
                        </TableCell>
                        <TableCell>
                          {entry.doctorName ?? entry.visitingConsultantName ?? '-'}
                          {entry.consultantType === 'visiting' ? ' (Visiting)' : ''}
                        </TableCell>
                        <TableCell>
                          <Badge variant={entry.full ? 'critical' : 'success'}>
                            {entry.bookedCount}/{entry.tokenCap} booked
                          </Badge>
                          {!entry.full ? <span style={{ fontSize: 11 }}> · {entry.remainingTokens} left</span> : null}
                        </TableCell>
                        <TableCell>{entry.roomNumber ?? '-'}</TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </Stack>
          </TabsContent>

          <TabsContent value="roster">
            <Stack gap={12}>
              <Can anyOf="scheduling:manage:roster">
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                  <div style={{ width: 150 }}>
                    <Input
                      label="Duty date"
                      type="date"
                      value={rosterForm.dutyDate}
                      onChange={(e) => setRosterForm({ ...rosterForm, dutyDate: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 130 }}>
                    <Select
                      label="Shift"
                      value={rosterForm.shift}
                      onChange={(e) => setRosterForm({ ...rosterForm, shift: e.target.value })}
                    >
                      {SHIFTS.map((shift) => (
                        <option key={shift} value={shift}>
                          {shift.replace('_', ' ')}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 180 }}>
                    <Select
                      label="Doctor"
                      value={rosterForm.doctorId}
                      onChange={(e) => setRosterForm({ ...rosterForm, doctorId: e.target.value })}
                    >
                      <option value="">Select doctor</option>
                      {doctors.map((doctor) => (
                        <option key={doctor.id} value={doctor.id}>
                          {doctor.name}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 160 }}>
                    <Input
                      label="Staff name"
                      value={rosterForm.staffName}
                      onChange={(e) => setRosterForm({ ...rosterForm, staffName: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 160 }}>
                    <Select
                      label="Department"
                      value={rosterForm.departmentId}
                      onChange={(e) => setRosterForm({ ...rosterForm, departmentId: e.target.value })}
                    >
                      <option value="">Any</option>
                      {departments.map((dept) => (
                        <option key={dept.id} value={dept.id}>
                          {dept.name}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 150 }}>
                    <Input
                      label="Duty role"
                      value={rosterForm.dutyRole}
                      onChange={(e) => setRosterForm({ ...rosterForm, dutyRole: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 130 }}>
                    <Input
                      label="Phone"
                      value={rosterForm.phone}
                      onChange={(e) => setRosterForm({ ...rosterForm, phone: e.target.value })}
                    />
                  </div>
                  <Button loading={busy === 'roster'} onClick={() => void createRoster()}>
                    Add roster entry
                  </Button>
                </div>
              </Can>
              <Textarea
                label="Roster notes (optional)"
                rows={2}
                value={rosterForm.notes}
                onChange={(e) => setRosterForm({ ...rosterForm, notes: e.target.value })}
              />
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Date</TableHead>
                    <TableHead>Shift</TableHead>
                    <TableHead>Doctor / staff</TableHead>
                    <TableHead>Department</TableHead>
                    <TableHead>Role</TableHead>
                    <TableHead>Phone</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {roster.length === 0 ? (
                    <TableRow>
                      <TableCell>No emergency duty roster entries.</TableCell>
                    </TableRow>
                  ) : (
                    roster.map((entry) => (
                      <TableRow key={entry.id}>
                        <TableCell>{formatIndianDate(entry.dutyDate)}</TableCell>
                        <TableCell>{entry.shift.replace('_', ' ')}</TableCell>
                        <TableCell>{entry.doctorName ?? entry.staffName ?? '-'}</TableCell>
                        <TableCell>{entry.departmentName ?? deptName(entry.departmentId)}</TableCell>
                        <TableCell>{entry.dutyRole}</TableCell>
                        <TableCell>{entry.phone ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={entry.active ? 'success' : 'neutral'}>
                            {entry.active ? 'active' : 'inactive'}
                          </Badge>
                        </TableCell>
                        <TableCell>
                          {entry.active ? (
                            <Can anyOf="scheduling:manage:roster">
                              <Button
                                size="sm"
                                variant="ghost"
                                disabled={busy === `roster:${entry.id}`}
                                onClick={() => void deactivateRoster(entry)}
                              >
                                Deactivate
                              </Button>
                            </Can>
                          ) : null}
                        </TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
            </Stack>
          </TabsContent>
        </Tabs>
      </Stack>
    </ContentPanel>
  );
}
