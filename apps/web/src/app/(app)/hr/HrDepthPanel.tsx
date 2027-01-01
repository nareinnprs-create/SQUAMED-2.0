'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';
import { statusLabel } from '@/lib/labels';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
// eslint-disable-next-line @typescript-eslint/no-explicit-any
type Row = Record<string, any>;
const asArray = (v: unknown): Row[] => (Array.isArray(v) ? (v as Row[]) : []);

function localDate(date: Date): string {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
}

export function HrDepthPanel({
  apiFetch,
  tab,
  employees,
}: {
  apiFetch: ApiFetch;
  tab: string;
  employees: Row[];
}) {
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [runs, setRuns] = useState<Row[]>([]);
  const [selectedRunId, setSelectedRunId] = useState('');
  const [statutorySummary, setStatutorySummary] = useState<Row | null>(null);
  const [settings, setSettings] = useState<Row[]>([]);
  const [punches, setPunches] = useState<Row[]>([]);
  const [privileges, setPrivileges] = useState<Row[]>([]);
  const [programs, setPrograms] = useState<Row[]>([]);
  const [assignments, setAssignments] = useState<Row[]>([]);
  const [appraisals, setAppraisals] = useState<Row[]>([]);
  const [selfSummary, setSelfSummary] = useState<Row | null>(null);
  const [selfLeave, setSelfLeave] = useState<Row[]>([]);
  const [selfShifts, setSelfShifts] = useState<Row[]>([]);

  const [runForm, setRunForm] = useState({ periodStart: localDate(new Date(new Date().getFullYear(), new Date().getMonth(), 1)), periodEnd: localDate(new Date()), notes: '' });
  const [settingForm, setSettingForm] = useState({ state: 'DEFAULT', pfRate: '12', pfWageCeiling: '15000', esiRateEmployee: '0.75', esiRateEmployer: '3.25', esiWageLimit: '21000', ptAmount: '200', ptThreshold: '15000' });
  const [punchForm, setPunchForm] = useState({ deviceId: 'BIO-01', employeeId: '', direction: 'IN', punchedAt: '', biometricId: '' });
  const [privilegeForm, setPrivilegeForm] = useState({ employeeId: '', privilegeCode: '', privilegeName: '', scope: '', department: '', expiresOn: '', evidenceRef: '' });
  const [programForm, setProgramForm] = useState({ title: '', category: '', mandatory: false, durationHours: '1', provider: '' });
  const [assignForm, setAssignForm] = useState({ programId: '', employeeId: '', dueOn: '' });
  const [appraisalForm, setAppraisalForm] = useState({ employeeId: '', periodLabel: '', periodStart: '', periodEnd: '', goalsScore: '', competencyScore: '', behaviourScore: '', strengths: '', comments: '' });
  const [selfLeaveForm, setSelfLeaveForm] = useState({ leaveType: 'CASUAL', fromDate: localDate(new Date()), toDate: localDate(new Date()), reason: '' });

  const load = useCallback(async () => {
    try {
      if (tab === 'payroll') {
        const [r, s] = await Promise.all([
          apiFetch<Row[]>('/hr/payroll/runs').catch(() => []),
          apiFetch<Row[]>('/hr/statutory-settings').catch(() => []),
        ]);
        setRuns(asArray(r));
        setSettings(asArray(s));
        if (selectedRunId) {
          const summary = await apiFetch<Row>(`/hr/payroll/runs/${selectedRunId}/statutory`).catch(() => null);
          setStatutorySummary(summary && typeof summary === 'object' && !Array.isArray(summary) ? summary : null);
        }
      }
      if (tab === 'biometric') setPunches(asArray(await apiFetch<Row[]>('/hr/biometric/punches')));
      if (tab === 'privileges') setPrivileges(asArray(await apiFetch<Row[]>('/hr/privileges')));
      if (tab === 'training') {
        const [p, a] = await Promise.all([
          apiFetch<Row[]>('/hr/training/programs').catch(() => []),
          apiFetch<Row[]>('/hr/training/assignments').catch(() => []),
        ]);
        setPrograms(asArray(p));
        setAssignments(asArray(a));
      }
      if (tab === 'appraisals') setAppraisals(asArray(await apiFetch<Row[]>('/hr/appraisals')));
      if (tab === 'self') {
        const [sum, lv, sh] = await Promise.all([
          apiFetch<Row>('/hr/self/summary'),
          apiFetch<Row[]>('/hr/self/leave').catch(() => []),
          apiFetch<Row[]>('/hr/self/shifts').catch(() => []),
        ]);
        setSelfSummary(sum && typeof sum === 'object' && !Array.isArray(sum) ? sum : null);
        setSelfLeave(asArray(lv));
        setSelfShifts(asArray(sh));
      }
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load HR data');
    }
  }, [apiFetch, tab, selectedRunId]);

  useEffect(() => {
    void load();
  }, [load]);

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

  const employeeName = (id: unknown) => {
    const emp = employees.find((e) => String(e.id) === String(id));
    return emp ? String(emp.name ?? emp.code ?? emp.id) : String(id ?? '').slice(0, 8);
  };
  const employeeOptions = (
    <>
      <option value="">Select staff</option>
      {employees.map((emp) => (
        <option key={String(emp.id)} value={String(emp.id)}>
          {String(emp.name ?? emp.code ?? emp.id)} ({String(emp.code ?? '')})
        </option>
      ))}
    </>
  );

  const selectedRun = runs.find((r) => r.id === selectedRunId);

  return (
    <ContentPanel>
      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>
        {tab === 'payroll' ? 'Payroll & statutory' : tab === 'biometric' ? 'Biometric attendance' : tab === 'privileges' ? 'Credentialing & privileging' : tab === 'training' ? 'Training' : tab === 'appraisals' ? 'Appraisals' : 'Employee self-service'}
      </h2>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      {tab === 'payroll' ? (
        <Stack gap={12}>
          <Can anyOf="hr:write:hr">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 160 }}>
                <Input label="Period start" type="date" value={runForm.periodStart} onChange={(e) => setRunForm({ ...runForm, periodStart: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input label="Period end" type="date" value={runForm.periodEnd} onChange={(e) => setRunForm({ ...runForm, periodEnd: e.target.value })} />
              </div>
              <div style={{ width: 200 }}>
                <Input label="Notes" value={runForm.notes} onChange={(e) => setRunForm({ ...runForm, notes: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!runForm.periodStart || !runForm.periodEnd}
                onClick={() => void run(() => apiFetch('/hr/payroll/runs', { method: 'POST', body: JSON.stringify({ periodStart: runForm.periodStart, periodEnd: runForm.periodEnd, notes: runForm.notes || undefined }) }), 'Payroll run generated')}
              >
                Generate payroll run
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Period</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Gross</TableHead>
                <TableHead>Deductions</TableHead>
                <TableHead>Net</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {runs.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No payroll runs yet.</TableCell>
                </TableRow>
              ) : null}
              {runs.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>
                    {row.periodStart} to {row.periodEnd}
                  </TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'PAID' ? 'success' : row.status === 'APPROVED' ? 'information' : 'warning'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>{row.totalGross}</TableCell>
                  <TableCell>{row.totalDeductions}</TableCell>
                  <TableCell>{row.totalNet}</TableCell>
                  <TableCell>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <Button size="sm" variant="outline" onClick={() => setSelectedRunId(String(row.id))}>
                        Details
                      </Button>
                      <Can anyOf="hr:write:hr">
                        {row.status === 'DRAFT' ? (
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/hr/payroll/runs/${row.id}/approve`, { method: 'POST', body: '{}' }), 'Payroll approved')}>
                            Approve
                          </Button>
                        ) : null}
                        {row.status === 'APPROVED' ? (
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/hr/payroll/runs/${row.id}/pay`, { method: 'POST', body: '{}' }), 'Payroll marked paid')}>
                            Mark paid
                          </Button>
                        ) : null}
                      </Can>
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>

          {selectedRun ? (
            <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 8 }}>
                <strong>Payslips: {selectedRun.periodStart} to {selectedRun.periodEnd}</strong>
                {statutorySummary ? (
                  <span style={{ fontSize: 12 }}>
                    PF {statutorySummary.totalPfEmployee}/{statutorySummary.totalPfEmployer} · ESI {statutorySummary.totalEsiEmployee}/{statutorySummary.totalEsiEmployer} · PT {statutorySummary.totalProfessionalTax}
                  </span>
                ) : null}
              </div>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Employee</TableHead>
                    <TableHead>Basic</TableHead>
                    <TableHead>Gross</TableHead>
                    <TableHead>PF (emp)</TableHead>
                    <TableHead>ESI (emp)</TableHead>
                    <TableHead>PT</TableHead>
                    <TableHead>Net</TableHead>
                    <TableHead>Status</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {(selectedRun.lines ?? []).map((line: Row) => (
                    <TableRow key={line.id}>
                      <TableCell>{line.employeeName ?? employeeName(line.employeeId)}</TableCell>
                      <TableCell>{line.basic}</TableCell>
                      <TableCell>{line.gross}</TableCell>
                      <TableCell>{line.pfEmployee}</TableCell>
                      <TableCell>{line.esiEmployee}</TableCell>
                      <TableCell>{line.professionalTax}</TableCell>
                      <TableCell>{line.netPay}</TableCell>
                      <TableCell>{line.status}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </div>
          ) : null}

          <h3 style={{ margin: '8px 0 0', fontSize: 14 }}>Statutory settings (PF / ESI / professional tax)</h3>
          <Can anyOf="hr:write:hr">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 120 }}>
                <Input label="State" value={settingForm.state} onChange={(e) => setSettingForm({ ...settingForm, state: e.target.value })} />
              </div>
              <div style={{ width: 90 }}>
                <Input label="PF %" type="number" value={settingForm.pfRate} onChange={(e) => setSettingForm({ ...settingForm, pfRate: e.target.value })} />
              </div>
              <div style={{ width: 120 }}>
                <Input label="PF ceiling" type="number" value={settingForm.pfWageCeiling} onChange={(e) => setSettingForm({ ...settingForm, pfWageCeiling: e.target.value })} />
              </div>
              <div style={{ width: 100 }}>
                <Input label="ESI emp %" type="number" value={settingForm.esiRateEmployee} onChange={(e) => setSettingForm({ ...settingForm, esiRateEmployee: e.target.value })} />
              </div>
              <div style={{ width: 100 }}>
                <Input label="ESI er %" type="number" value={settingForm.esiRateEmployer} onChange={(e) => setSettingForm({ ...settingForm, esiRateEmployer: e.target.value })} />
              </div>
              <div style={{ width: 120 }}>
                <Input label="ESI wage limit" type="number" value={settingForm.esiWageLimit} onChange={(e) => setSettingForm({ ...settingForm, esiWageLimit: e.target.value })} />
              </div>
              <div style={{ width: 100 }}>
                <Input label="PT amount" type="number" value={settingForm.ptAmount} onChange={(e) => setSettingForm({ ...settingForm, ptAmount: e.target.value })} />
              </div>
              <div style={{ width: 120 }}>
                <Input label="PT threshold" type="number" value={settingForm.ptThreshold} onChange={(e) => setSettingForm({ ...settingForm, ptThreshold: e.target.value })} />
              </div>
              <Button
                loading={busy}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/hr/statutory-settings', {
                        method: 'POST',
                        body: JSON.stringify({
                          state: settingForm.state,
                          pfRate: Number(settingForm.pfRate),
                          pfWageCeiling: Number(settingForm.pfWageCeiling),
                          esiRateEmployee: Number(settingForm.esiRateEmployee),
                          esiRateEmployer: Number(settingForm.esiRateEmployer),
                          esiWageLimit: Number(settingForm.esiWageLimit),
                          ptAmount: Number(settingForm.ptAmount),
                          ptThreshold: Number(settingForm.ptThreshold),
                        }),
                      }),
                    'Statutory setting saved',
                  )
                }
              >
                Save setting
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>State</TableHead>
                <TableHead>PF % / ceiling</TableHead>
                <TableHead>ESI emp / employer %</TableHead>
                <TableHead>ESI limit</TableHead>
                <TableHead>PT amount / threshold</TableHead>
                <TableHead>Effective from</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {settings.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.state}</TableCell>
                  <TableCell>
                    {row.pfRate}% / {row.pfWageCeiling}
                  </TableCell>
                  <TableCell>
                    {row.esiRateEmployee}% / {row.esiRateEmployer}%
                  </TableCell>
                  <TableCell>{row.esiWageLimit}</TableCell>
                  <TableCell>
                    {row.ptAmount} / {row.ptThreshold}
                  </TableCell>
                  <TableCell>{row.effectiveFrom}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}

      {tab === 'biometric' ? (
        <Stack gap={12}>
          <Can anyOf="hr:write:hr">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 140 }}>
                <Input label="Device ID" value={punchForm.deviceId} onChange={(e) => setPunchForm({ ...punchForm, deviceId: e.target.value })} />
              </div>
              <div style={{ width: 220 }}>
                <Select label="Staff" value={punchForm.employeeId} onChange={(e) => setPunchForm({ ...punchForm, employeeId: e.target.value })}>
                  {employeeOptions}
                </Select>
              </div>
              <div style={{ width: 100 }}>
                <Select label="Direction" value={punchForm.direction} onChange={(e) => setPunchForm({ ...punchForm, direction: e.target.value })}>
                  <option value="IN">IN</option>
                  <option value="OUT">OUT</option>
                </Select>
              </div>
              <div style={{ width: 210 }}>
                <Input label="Punched at (optional)" type="datetime-local" value={punchForm.punchedAt} onChange={(e) => setPunchForm({ ...punchForm, punchedAt: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!punchForm.deviceId.trim() || !punchForm.employeeId}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/hr/biometric/punches', {
                        method: 'POST',
                        body: JSON.stringify({
                          deviceId: punchForm.deviceId.trim(),
                          employeeId: punchForm.employeeId,
                          direction: punchForm.direction,
                          punchedAt: punchForm.punchedAt ? new Date(punchForm.punchedAt).toISOString() : undefined,
                          biometricId: punchForm.biometricId || undefined,
                        }),
                      }),
                    'Biometric punch ingested',
                  )
                }
              >
                Ingest punch
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Staff</TableHead>
                <TableHead>Device</TableHead>
                <TableHead>Direction</TableHead>
                <TableHead>Punched at</TableHead>
                <TableHead>Processed</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {punches.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No biometric punches yet.</TableCell>
                </TableRow>
              ) : null}
              {punches.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{employeeName(row.employeeId)}</TableCell>
                  <TableCell>{row.deviceId}</TableCell>
                  <TableCell>{row.direction}</TableCell>
                  <TableCell>{row.punchedAt ? new Date(row.punchedAt).toLocaleString() : '-'}</TableCell>
                  <TableCell>
                    <Badge variant={row.processed ? 'success' : 'warning'}>{row.processed ? 'YES' : 'NO'}</Badge>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}

      {tab === 'privileges' ? (
        <Stack gap={12}>
          <Can anyOf="hr:write:hr">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 220 }}>
                <Select label="Staff" value={privilegeForm.employeeId} onChange={(e) => setPrivilegeForm({ ...privilegeForm, employeeId: e.target.value })}>
                  {employeeOptions}
                </Select>
              </div>
              <div style={{ width: 150 }}>
                <Input label="Privilege code" value={privilegeForm.privilegeCode} onChange={(e) => setPrivilegeForm({ ...privilegeForm, privilegeCode: e.target.value })} />
              </div>
              <div style={{ width: 200 }}>
                <Input label="Privilege name" value={privilegeForm.privilegeName} onChange={(e) => setPrivilegeForm({ ...privilegeForm, privilegeName: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Input label="Scope" value={privilegeForm.scope} onChange={(e) => setPrivilegeForm({ ...privilegeForm, scope: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Input label="Department" value={privilegeForm.department} onChange={(e) => setPrivilegeForm({ ...privilegeForm, department: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input label="Expires on" type="date" value={privilegeForm.expiresOn} onChange={(e) => setPrivilegeForm({ ...privilegeForm, expiresOn: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input label="Evidence ref" value={privilegeForm.evidenceRef} onChange={(e) => setPrivilegeForm({ ...privilegeForm, evidenceRef: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!privilegeForm.employeeId || !privilegeForm.privilegeCode.trim() || !privilegeForm.privilegeName.trim()}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/hr/privileges', {
                        method: 'POST',
                        body: JSON.stringify({
                          employeeId: privilegeForm.employeeId,
                          privilegeCode: privilegeForm.privilegeCode.trim(),
                          privilegeName: privilegeForm.privilegeName.trim(),
                          scope: privilegeForm.scope || undefined,
                          department: privilegeForm.department || undefined,
                          expiresOn: privilegeForm.expiresOn || undefined,
                          evidenceRef: privilegeForm.evidenceRef || undefined,
                        }),
                      }),
                    'Privilege requested',
                  )
                }
              >
                Request privilege
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Staff</TableHead>
                <TableHead>Privilege</TableHead>
                <TableHead>Scope / Department</TableHead>
                <TableHead>Granted / Expires</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {privileges.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No privileges recorded.</TableCell>
                </TableRow>
              ) : null}
              {privileges.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{employeeName(row.employeeId)}</TableCell>
                  <TableCell>
                    {row.privilegeName} ({row.privilegeCode})
                  </TableCell>
                  <TableCell>
                    {[row.scope, row.department].filter(Boolean).join(' / ') || '-'}
                  </TableCell>
                  <TableCell>
                    {row.grantedOn ?? '-'} / {row.expiresOn ?? '-'}
                  </TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'ACTIVE' ? 'success' : row.status === 'REVOKED' ? 'critical' : 'warning'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="hr:write:hr">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {row.status === 'PENDING' ? (
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/hr/privileges/${row.id}/approve`, { method: 'POST', body: '{}' }), 'Privilege approved')}>
                            Approve
                          </Button>
                        ) : null}
                        {row.status !== 'REVOKED' ? (
                          <Button size="sm" variant="ghost" disabled={busy} onClick={() => void run(() => apiFetch(`/hr/privileges/${row.id}/revoke`, { method: 'POST', body: '{}' }), 'Privilege revoked')}>
                            Revoke
                          </Button>
                        ) : null}
                      </div>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}

      {tab === 'training' ? (
        <Stack gap={12}>
          <Can anyOf="hr:write:hr">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 200 }}>
                <Input label="Program title" value={programForm.title} onChange={(e) => setProgramForm({ ...programForm, title: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Input label="Category" value={programForm.category} onChange={(e) => setProgramForm({ ...programForm, category: e.target.value })} />
              </div>
              <div style={{ width: 110 }}>
                <Input label="Hours" type="number" value={programForm.durationHours} onChange={(e) => setProgramForm({ ...programForm, durationHours: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Input label="Provider" value={programForm.provider} onChange={(e) => setProgramForm({ ...programForm, provider: e.target.value })} />
              </div>
              <div style={{ width: 100 }}>
                <Select label="Mandatory" value={programForm.mandatory ? 'yes' : 'no'} onChange={(e) => setProgramForm({ ...programForm, mandatory: e.target.value === 'yes' })}>
                  <option value="no">No</option>
                  <option value="yes">Yes</option>
                </Select>
              </div>
              <Button
                loading={busy}
                disabled={!programForm.title.trim()}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/hr/training/programs', {
                        method: 'POST',
                        body: JSON.stringify({
                          title: programForm.title.trim(),
                          category: programForm.category || undefined,
                          mandatory: programForm.mandatory,
                          durationHours: Number(programForm.durationHours) || 1,
                          provider: programForm.provider || undefined,
                        }),
                      }),
                    'Training program created',
                  )
                }
              >
                Add program
              </Button>
            </div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 220 }}>
                <Select label="Program" value={assignForm.programId} onChange={(e) => setAssignForm({ ...assignForm, programId: e.target.value })}>
                  <option value="">Select program</option>
                  {programs.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.title}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 220 }}>
                <Select label="Staff" value={assignForm.employeeId} onChange={(e) => setAssignForm({ ...assignForm, employeeId: e.target.value })}>
                  {employeeOptions}
                </Select>
              </div>
              <div style={{ width: 160 }}>
                <Input label="Due on" type="date" value={assignForm.dueOn} onChange={(e) => setAssignForm({ ...assignForm, dueOn: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!assignForm.programId || !assignForm.employeeId}
                onClick={() => void run(() => apiFetch('/hr/training/assignments', { method: 'POST', body: JSON.stringify({ programId: assignForm.programId, employeeId: assignForm.employeeId, dueOn: assignForm.dueOn || undefined }) }), 'Training assigned')}
              >
                Assign training
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Program</TableHead>
                <TableHead>Staff</TableHead>
                <TableHead>Assigned / Due</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Completed</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {assignments.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No training assignments.</TableCell>
                </TableRow>
              ) : null}
              {assignments.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.programTitle ?? programs.find((p) => p.id === row.programId)?.title ?? String(row.programId).slice(0, 8)}</TableCell>
                  <TableCell>{row.employeeName ?? employeeName(row.employeeId)}</TableCell>
                  <TableCell>
                    {row.assignedOn} / {row.dueOn ?? '-'}
                  </TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'COMPLETED' ? 'success' : row.status === 'OVERDUE' ? 'critical' : 'warning'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    {row.completedOn ?? '-'} {row.score != null ? `(${row.score})` : ''}
                  </TableCell>
                  <TableCell>
                    <Can anyOf="hr:write:hr">
                      {row.status !== 'COMPLETED' ? (
                        <div style={{ display: 'flex', gap: 6 }}>
                          {row.status === 'ASSIGNED' ? (
                            <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/hr/training/assignments/${row.id}/status`, { method: 'POST', body: JSON.stringify({ status: 'IN_PROGRESS' }) }), 'Training started')}>
                              Start
                            </Button>
                          ) : null}
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/hr/training/assignments/${row.id}/status`, { method: 'POST', body: JSON.stringify({ status: 'COMPLETED', score: 90 }) }), 'Training completed')}>
                            Complete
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
        </Stack>
      ) : null}

      {tab === 'appraisals' ? (
        <Stack gap={12}>
          <Can anyOf="hr:write:hr">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 200 }}>
                <Select label="Staff" value={appraisalForm.employeeId} onChange={(e) => setAppraisalForm({ ...appraisalForm, employeeId: e.target.value })}>
                  {employeeOptions}
                </Select>
              </div>
              <div style={{ width: 150 }}>
                <Input label="Period label" value={appraisalForm.periodLabel} onChange={(e) => setAppraisalForm({ ...appraisalForm, periodLabel: e.target.value })} />
              </div>
              <div style={{ width: 110 }}>
                <Input label="Goals (0-5)" type="number" value={appraisalForm.goalsScore} onChange={(e) => setAppraisalForm({ ...appraisalForm, goalsScore: e.target.value })} />
              </div>
              <div style={{ width: 120 }}>
                <Input label="Competency (0-5)" type="number" value={appraisalForm.competencyScore} onChange={(e) => setAppraisalForm({ ...appraisalForm, competencyScore: e.target.value })} />
              </div>
              <div style={{ width: 120 }}>
                <Input label="Behaviour (0-5)" type="number" value={appraisalForm.behaviourScore} onChange={(e) => setAppraisalForm({ ...appraisalForm, behaviourScore: e.target.value })} />
              </div>
              <div style={{ width: 200 }}>
                <Input label="Strengths" value={appraisalForm.strengths} onChange={(e) => setAppraisalForm({ ...appraisalForm, strengths: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!appraisalForm.employeeId || !appraisalForm.periodLabel.trim()}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/hr/appraisals', {
                        method: 'POST',
                        body: JSON.stringify({
                          employeeId: appraisalForm.employeeId,
                          periodLabel: appraisalForm.periodLabel.trim(),
                          goalsScore: appraisalForm.goalsScore ? Number(appraisalForm.goalsScore) : undefined,
                          competencyScore: appraisalForm.competencyScore ? Number(appraisalForm.competencyScore) : undefined,
                          behaviourScore: appraisalForm.behaviourScore ? Number(appraisalForm.behaviourScore) : undefined,
                          strengths: appraisalForm.strengths || undefined,
                          comments: appraisalForm.comments || undefined,
                        }),
                      }),
                    'Appraisal created',
                  )
                }
              >
                Create appraisal
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Staff</TableHead>
                <TableHead>Period</TableHead>
                <TableHead>Goals / Competency / Behaviour</TableHead>
                <TableHead>Overall</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {appraisals.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No appraisals yet.</TableCell>
                </TableRow>
              ) : null}
              {appraisals.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.employeeName ?? employeeName(row.employeeId)}</TableCell>
                  <TableCell>{row.periodLabel}</TableCell>
                  <TableCell>
                    {row.goalsScore ?? '-'} / {row.competencyScore ?? '-'} / {row.behaviourScore ?? '-'}
                  </TableCell>
                  <TableCell>{row.overallScore ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'ACKNOWLEDGED' ? 'success' : row.status === 'REVIEWED' ? 'information' : 'warning'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="hr:write:hr">
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        {row.status === 'DRAFT' ? (
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/hr/appraisals/${row.id}/submit`, { method: 'POST', body: '{}' }), 'Appraisal submitted')}>
                            Submit
                          </Button>
                        ) : null}
                        {row.status === 'SUBMITTED' ? (
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/hr/appraisals/${row.id}/review`, { method: 'POST', body: '{}' }), 'Appraisal reviewed')}>
                            Review
                          </Button>
                        ) : null}
                        {row.status === 'REVIEWED' ? (
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/hr/appraisals/${row.id}/acknowledge`, { method: 'POST', body: '{}' }), 'Appraisal acknowledged')}>
                            Acknowledge
                          </Button>
                        ) : null}
                      </div>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Stack>
      ) : null}

      {tab === 'self' ? (
        <Stack gap={16}>
          {selfSummary ? (
            <>
              <div>
                <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>My profile</h3>
                <div style={{ display: 'flex', gap: 16, flexWrap: 'wrap', fontSize: 13 }}>
                  <span>
                    <strong>{selfSummary.profile?.name}</strong> ({selfSummary.profile?.code})
                  </span>
                  <span>{selfSummary.profile?.designation ?? '-'}</span>
                  <span>{selfSummary.profile?.department ?? '-'}</span>
                  <span>{selfSummary.profile?.email ?? '-'}</span>
                  <span>{selfSummary.profile?.phone ?? '-'}</span>
                </div>
              </div>
              <div>
                <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>My leave balances</h3>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Type</TableHead>
                      <TableHead>Year</TableHead>
                      <TableHead>Entitled</TableHead>
                      <TableHead>Used</TableHead>
                      <TableHead>Remaining</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {(selfSummary.leaveBalances ?? []).map((row: Row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.leaveType}</TableCell>
                        <TableCell>{row.year}</TableCell>
                        <TableCell>{row.entitledDays}</TableCell>
                        <TableCell>{row.usedDays}</TableCell>
                        <TableCell>{row.remainingDays}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </div>
              <div>
                <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>My payslips</h3>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Run</TableHead>
                      <TableHead>Gross</TableHead>
                      <TableHead>Deductions</TableHead>
                      <TableHead>Net pay</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {(selfSummary.recentPayslips ?? []).map((row: Row) => (
                      <TableRow key={row.id}>
                        <TableCell>{String(row.payrollRunId).slice(0, 8)}</TableCell>
                        <TableCell>{row.gross}</TableCell>
                        <TableCell>{row.totalDeductions}</TableCell>
                        <TableCell>{row.netPay}</TableCell>
                        <TableCell>{statusLabel(row.status)}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </div>
            </>
          ) : (
            <span style={{ fontSize: 13 }}>No employee profile linked to this login yet.</span>
          )}

          <div>
            <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Request leave</h3>
            <Can anyOf="hr:write:self">
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ width: 140 }}>
                  <Select label="Leave type" value={selfLeaveForm.leaveType} onChange={(e) => setSelfLeaveForm({ ...selfLeaveForm, leaveType: e.target.value })}>
                    {['CASUAL', 'SICK', 'ANNUAL', 'EARNED'].map((v) => (
                      <option key={v} value={v}>
                        {v}
                      </option>
                    ))}
                  </Select>
                </div>
                <div style={{ width: 150 }}>
                  <Input label="From" type="date" value={selfLeaveForm.fromDate} onChange={(e) => setSelfLeaveForm({ ...selfLeaveForm, fromDate: e.target.value })} />
                </div>
                <div style={{ width: 150 }}>
                  <Input label="To" type="date" value={selfLeaveForm.toDate} onChange={(e) => setSelfLeaveForm({ ...selfLeaveForm, toDate: e.target.value })} />
                </div>
                <div style={{ width: 200 }}>
                  <Input label="Reason" value={selfLeaveForm.reason} onChange={(e) => setSelfLeaveForm({ ...selfLeaveForm, reason: e.target.value })} />
                </div>
                <Button
                  loading={busy}
                  onClick={() => void run(() => apiFetch('/hr/self/leave', { method: 'POST', body: JSON.stringify({ leaveType: selfLeaveForm.leaveType, fromDate: selfLeaveForm.fromDate, toDate: selfLeaveForm.toDate, reason: selfLeaveForm.reason || undefined }) }), 'Leave requested')}
                >
                  Apply leave
                </Button>
              </div>
            </Can>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Type</TableHead>
                  <TableHead>From</TableHead>
                  <TableHead>To</TableHead>
                  <TableHead>Status</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {selfLeave.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={4}>No leave requests yet.</TableCell>
                  </TableRow>
                ) : null}
                {selfLeave.map((row) => (
                  <TableRow key={row.id}>
                    <TableCell>{row.leaveType}</TableCell>
                    <TableCell>{row.fromDate}</TableCell>
                    <TableCell>{row.toDate}</TableCell>
                    <TableCell>
                      <Badge variant={row.status === 'APPROVED' ? 'success' : row.status === 'REJECTED' ? 'critical' : 'warning'}>{statusLabel(row.status)}</Badge>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>

          <div>
            <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>My training</h3>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Program</TableHead>
                  <TableHead>Due</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Action</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {(selfSummary?.training ?? []).map((row: Row) => (
                  <TableRow key={row.id}>
                    <TableCell>{row.programTitle ?? String(row.programId).slice(0, 8)}</TableCell>
                    <TableCell>{row.dueOn ?? '-'}</TableCell>
                    <TableCell>
                      <Badge variant={row.status === 'COMPLETED' ? 'success' : row.status === 'OVERDUE' ? 'critical' : 'warning'}>{statusLabel(row.status)}</Badge>
                    </TableCell>
                    <TableCell>
                      <Can anyOf="hr:write:self">
                        {row.status !== 'COMPLETED' ? (
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/hr/self/training/${row.id}/complete`, { method: 'POST', body: '{}' }), 'Training completed')}>
                            Mark complete
                          </Button>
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
            <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>My appraisals</h3>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Period</TableHead>
                  <TableHead>Overall</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Action</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {(selfSummary?.appraisals ?? []).map((row: Row) => (
                  <TableRow key={row.id}>
                    <TableCell>{row.periodLabel}</TableCell>
                    <TableCell>{row.overallScore ?? '-'}</TableCell>
                    <TableCell>
                      <Badge variant={row.status === 'ACKNOWLEDGED' ? 'success' : 'warning'}>{statusLabel(row.status)}</Badge>
                    </TableCell>
                    <TableCell>
                      <Can anyOf="hr:write:self">
                        {row.status === 'REVIEWED' ? (
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/hr/self/appraisals/${row.id}/acknowledge`, { method: 'POST', body: '{}' }), 'Appraisal acknowledged')}>
                            Acknowledge
                          </Button>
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
            <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>My upcoming shifts</h3>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Date</TableHead>
                  <TableHead>Shift</TableHead>
                  <TableHead>Role</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {selfShifts.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={3}>No shifts scheduled.</TableCell>
                  </TableRow>
                ) : null}
                {selfShifts.map((row, index) => (
                  <TableRow key={row.id ?? index}>
                    <TableCell>{row.shiftDate}</TableCell>
                    <TableCell>{row.shiftCode}</TableCell>
                    <TableCell>{row.role}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
        </Stack>
      ) : null}
    </ContentPanel>
  );
}
