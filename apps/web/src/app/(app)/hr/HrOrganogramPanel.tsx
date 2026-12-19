'use client';

import { useCallback, useEffect, useMemo, useState } from 'react';
import { Badge, Button, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';
import { HrPrintSheet } from './HrPrintSheet';
import { HrSearchSelect } from './HrSearchSelect';
import { asArray, cleanBody, dayOffset, staffOptions, type HrApiFetch, type HrRow } from './HrShared';

export function HrOrganogramPanel({ apiFetch, employees }: { apiFetch: HrApiFetch; employees: HrRow[] }) {
  const [seats, setSeats] = useState<HrRow[]>([]);
  const [roles, setRoles] = useState<HrRow[]>([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [printOpen, setPrintOpen] = useState(false);
  const [seatForm, setSeatForm] = useState({
    code: '',
    title: '',
    department: '',
    cadre: 'ADMIN',
    roleName: '',
    reportsToSeatId: '',
    levelNo: '',
    employmentType: 'FULL_TIME',
    headcount: '1',
    nabhRequired: 'no',
    criticalRole: 'no',
    description: '',
  });
  const [assignForm, setAssignForm] = useState({ seatId: '', employeeId: '', effectiveFrom: dayOffset(0), primaryAssignment: 'yes', notes: '' });

  const load = useCallback(async () => {
    try {
      const [seatRows, roleRows] = await Promise.all([
        apiFetch<HrRow[]>('/hr/organogram'),
        apiFetch<HrRow[]>('/hr/organogram/roles').catch(() => [] as HrRow[]),
      ]);
      setSeats(asArray(seatRows));
      setRoles(asArray(roleRows));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load organogram');
    }
  }, [apiFetch]);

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

  const seatOptions = useMemo(
    () =>
      seats.map((seat) => ({
        value: String(seat.id ?? ''),
        label: `${String(seat.title ?? seat.code ?? '')} (${String(seat.code ?? '')})`,
        hint: [seat.department, seat.cadre, seat.roleName].filter(Boolean).join(' / '),
      })),
    [seats],
  );

  const selectedSeat = seats.find((seat) => String(seat.id) === assignForm.seatId) ?? null;

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
        <Button variant="outline" loading={busy} onClick={() => void load()}>
          Refresh
        </Button>
        <Button variant="outline" onClick={() => setPrintOpen(true)}>
          Print organogram
        </Button>
      </div>

      <Can anyOf="hr:write:hr">
        <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
          <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Add / update seat</h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
            <div style={{ width: 150 }}>
              <Input label="Seat code" value={seatForm.code} onChange={(e) => setSeatForm({ ...seatForm, code: e.target.value })} />
            </div>
            <div style={{ width: 220 }}>
              <Input label="Seat title" value={seatForm.title} onChange={(e) => setSeatForm({ ...seatForm, title: e.target.value })} />
            </div>
            <div style={{ width: 180 }}>
              <Input label="Department" value={seatForm.department} onChange={(e) => setSeatForm({ ...seatForm, department: e.target.value })} />
            </div>
            <div style={{ width: 130 }}>
              <Select label="Cadre" value={seatForm.cadre} onChange={(e) => setSeatForm({ ...seatForm, cadre: e.target.value })}>
                {['EXECUTIVE', 'CLINICAL', 'NURSING', 'ALLIED', 'ADMIN', 'QUALITY', 'SUPPORT'].map((value) => (
                  <option key={value} value={value}>
                    {value}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 220 }}>
              <Select label="Role" value={seatForm.roleName} onChange={(e) => setSeatForm({ ...seatForm, roleName: e.target.value })}>
                <option value="">Select role</option>
                {roles.map((role) => (
                  <option key={String(role.name)} value={String(role.name)}>
                    {String(role.displayName ?? role.name)} ({String(role.name)})
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 240 }}>
              <HrSearchSelect
                label="Reports to"
                value={seatForm.reportsToSeatId}
                onChange={(value) => setSeatForm({ ...seatForm, reportsToSeatId: value })}
                options={seatOptions}
                placeholder="Top of organogram"
              />
            </div>
            <div style={{ width: 100 }}>
              <Input label="Level" type="number" value={seatForm.levelNo} onChange={(e) => setSeatForm({ ...seatForm, levelNo: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Select
                label="Employment"
                value={seatForm.employmentType}
                onChange={(e) => setSeatForm({ ...seatForm, employmentType: e.target.value })}
              >
                {['FULL_TIME', 'PART_TIME', 'VISITING', 'CONTRACT', 'INTERN'].map((value) => (
                  <option key={value} value={value}>
                    {value}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 100 }}>
              <Input label="Headcount" type="number" value={seatForm.headcount} onChange={(e) => setSeatForm({ ...seatForm, headcount: e.target.value })} />
            </div>
            <div style={{ width: 110 }}>
              <Select label="NABH required" value={seatForm.nabhRequired} onChange={(e) => setSeatForm({ ...seatForm, nabhRequired: e.target.value })}>
                <option value="no">No</option>
                <option value="yes">Yes</option>
              </Select>
            </div>
            <div style={{ width: 110 }}>
              <Select label="Critical role" value={seatForm.criticalRole} onChange={(e) => setSeatForm({ ...seatForm, criticalRole: e.target.value })}>
                <option value="no">No</option>
                <option value="yes">Yes</option>
              </Select>
            </div>
            <div style={{ width: 240 }}>
              <Input label="Description" value={seatForm.description} onChange={(e) => setSeatForm({ ...seatForm, description: e.target.value })} />
            </div>
            <Button
              loading={busy}
              disabled={!seatForm.code.trim() || !seatForm.title.trim() || !seatForm.roleName}
              onClick={() =>
                void run(
                  () =>
                    apiFetch('/hr/organogram/seats', {
                      method: 'POST',
                      body: JSON.stringify(
                        cleanBody({
                          ...seatForm,
                          levelNo: seatForm.levelNo ? Number(seatForm.levelNo) : undefined,
                          headcount: Number(seatForm.headcount) || 1,
                          nabhRequired: seatForm.nabhRequired === 'yes',
                          criticalRole: seatForm.criticalRole === 'yes',
                        }),
                      ),
                    }),
                  'Organogram seat saved',
                )
              }
            >
              Save seat
            </Button>
          </div>
        </div>

        <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
          <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Assign staff to seat</h3>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
            <div style={{ width: 260 }}>
              <HrSearchSelect label="Seat" value={assignForm.seatId} onChange={(value) => setAssignForm({ ...assignForm, seatId: value })} options={seatOptions} />
            </div>
            <div style={{ width: 260 }}>
              <HrSearchSelect
                label="Staff"
                value={assignForm.employeeId}
                onChange={(value) => setAssignForm({ ...assignForm, employeeId: value })}
                options={staffOptions(employees)}
              />
            </div>
            <div style={{ width: 160 }}>
              <Input label="Effective from" type="date" value={assignForm.effectiveFrom} onChange={(e) => setAssignForm({ ...assignForm, effectiveFrom: e.target.value })} />
            </div>
            <div style={{ width: 120 }}>
              <Select label="Primary" value={assignForm.primaryAssignment} onChange={(e) => setAssignForm({ ...assignForm, primaryAssignment: e.target.value })}>
                <option value="yes">Yes</option>
                <option value="no">No</option>
              </Select>
            </div>
            <div style={{ width: 200 }}>
              <Input label="Notes" value={assignForm.notes} onChange={(e) => setAssignForm({ ...assignForm, notes: e.target.value })} />
            </div>
            <Button
              loading={busy}
              disabled={!assignForm.seatId || !assignForm.employeeId}
              onClick={() =>
                void run(
                  () =>
                    apiFetch(`/hr/organogram/seats/${assignForm.seatId}/assign`, {
                      method: 'POST',
                      body: JSON.stringify({
                        employeeId: assignForm.employeeId,
                        effectiveFrom: assignForm.effectiveFrom || undefined,
                        primaryAssignment: assignForm.primaryAssignment === 'yes',
                        notes: assignForm.notes || undefined,
                      }),
                    }),
                  'Staff assigned to seat',
                )
              }
            >
              Assign seat
            </Button>
            {selectedSeat?.assignmentId ? (
              <Button
                variant="outline"
                loading={busy}
                onClick={() =>
                  void run(
                    () => apiFetch(`/hr/organogram/assignments/${String(selectedSeat.assignmentId)}/end`, { method: 'POST', body: '{}' }),
                    'Seat assignment ended',
                  )
                }
              >
                End current assignment
              </Button>
            ) : null}
          </div>
        </div>
      </Can>

      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>Level</TableHead>
            <TableHead>Seat / role</TableHead>
            <TableHead>Department / cadre</TableHead>
            <TableHead>Reports to</TableHead>
            <TableHead>Assigned staff</TableHead>
            <TableHead>Headcount</TableHead>
            <TableHead>Flags</TableHead>
            <TableHead>Permissions</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {seats.length === 0 ? (
            <TableRow>
              <TableCell colSpan={8}>No organogram seats yet.</TableCell>
            </TableRow>
          ) : (
            seats.map((seat) => (
              <TableRow key={String(seat.id)}>
                <TableCell>{String(seat.levelNo ?? '')}</TableCell>
                <TableCell>
                  <div style={{ fontWeight: 600 }}>{String(seat.title ?? '')}</div>
                  <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                    {String(seat.code ?? '')} / {String(seat.roleName ?? '')}
                  </div>
                </TableCell>
                <TableCell>
                  {String(seat.department ?? '-')}
                  <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{String(seat.cadre ?? '')}</div>
                </TableCell>
                <TableCell>{seat.reportsToTitle ? String(seat.reportsToTitle) : '-'}</TableCell>
                <TableCell>
                  {seat.assignedEmployeeName ? (
                    <>
                      {String(seat.assignedEmployeeName)}
                      <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                        {String(seat.assignedEmployeeCode ?? '')} / {String(seat.assignmentEffectiveFrom ?? '')}
                      </div>
                    </>
                  ) : (
                    'Vacant'
                  )}
                </TableCell>
                <TableCell>
                  {String(seat.activeAssignments ?? 0)} / {String(seat.headcount ?? 1)}
                </TableCell>
                <TableCell>
                  <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
                    {seat.nabhRequired ? <Badge variant="information">NABH</Badge> : null}
                    {seat.criticalRole ? <Badge variant="warning">Critical</Badge> : null}
                  </div>
                </TableCell>
                <TableCell>
                  <span title={(seat.permissions ?? []).join(', ')}>{Array.isArray(seat.permissions) ? `${seat.permissions.length} grants` : '-'}</span>
                </TableCell>
              </TableRow>
            ))
          )}
        </TableBody>
      </Table>

      {printOpen ? (
        <HrPrintSheet title="Hospital organogram" onClose={() => setPrintOpen(false)}>
          <h2 style={{ marginTop: 0 }}>Hospital Organogram & Seats</h2>
          <p>Printed on {dayOffset(0)}</p>
          <table style={{ width: '100%', borderCollapse: 'collapse' }}>
            <thead>
              <tr>
                <th style={{ border: '1px solid #999', padding: 4, textAlign: 'left' }}>Level</th>
                <th style={{ border: '1px solid #999', padding: 4, textAlign: 'left' }}>Seat</th>
                <th style={{ border: '1px solid #999', padding: 4, textAlign: 'left' }}>Role</th>
                <th style={{ border: '1px solid #999', padding: 4, textAlign: 'left' }}>Reports to</th>
                <th style={{ border: '1px solid #999', padding: 4, textAlign: 'left' }}>Assigned staff</th>
              </tr>
            </thead>
            <tbody>
              {seats.map((seat) => (
                <tr key={String(seat.id)}>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(seat.levelNo ?? '')}</td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>
                    {String(seat.title ?? '')} ({String(seat.code ?? '')})
                  </td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(seat.roleName ?? '')}</td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(seat.reportsToTitle ?? '-')}</td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(seat.assignedEmployeeName ?? 'Vacant')}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </HrPrintSheet>
      ) : null}
    </Stack>
  );
}
