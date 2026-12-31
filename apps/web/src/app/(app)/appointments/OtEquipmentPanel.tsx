'use client';

import { statusLabel } from '@/lib/labels';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';
import { PatientPicker, type PatientOption } from '@/components/patient-picker';
import { DoctorPicker } from '@/components/doctor-picker';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
// eslint-disable-next-line @typescript-eslint/no-explicit-any
type Row = Record<string, any>;
const asArray = (v: unknown): Row[] => (Array.isArray(v) ? (v as Row[]) : []);

export function OtEquipmentPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<'ot' | 'equipment'>('ot');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [schedules, setSchedules] = useState<Row[]>([]);
  const [bookings, setBookings] = useState<Row[]>([]);

  const [selectedPatient, setSelectedPatient] = useState<PatientOption | null>(null);
  const [otForm, setOtForm] = useState({
    patientId: '',
    surgeonId: '',
    theatre: '',
    procedureName: '',
    scheduledStartAt: '',
    scheduledEndAt: '',
    priority: 'ELECTIVE',
    notes: '',
  });
  const [eqForm, setEqForm] = useState({
    equipmentName: '',
    equipmentCode: '',
    otScheduleId: '',
    patientId: '',
    bookedFrom: '',
    bookedUntil: '',
    notes: '',
  });

  const load = useCallback(async () => {
    try {
      const [ot, eq] = await Promise.all([
        apiFetch<Row[]>('/schedules/ot'),
        apiFetch<Row[]>('/schedules/equipment'),
      ]);
      setSchedules(asArray(ot));
      setBookings(asArray(eq));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load OT and equipment schedules');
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

  return (
    <ContentPanel>
      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>OT & equipment scheduling</h2>
      <div style={{ display: 'flex', gap: 8, marginBottom: 12 }}>
        <Button size="sm" variant={tab === 'ot' ? 'primary' : 'outline'} onClick={() => setTab('ot')}>
          Operation theatre
        </Button>
        <Button size="sm" variant={tab === 'equipment' ? 'primary' : 'outline'} onClick={() => setTab('equipment')}>
          Equipment bookings
        </Button>
      </div>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      {tab === 'ot' ? (
        <Stack gap={12}>
          <Can anyOf="scheduling:write:schedule">
            <Stack gap={8}>
              <div style={{ maxWidth: 520 }}>
                <PatientPicker
                  apiFetch={apiFetch}
                  value={selectedPatient}
                  onSelect={(p) => {
                    setSelectedPatient(p);
                    setOtForm({ ...otForm, patientId: p.id });
                  }}
                  onClear={() => {
                    setSelectedPatient(null);
                    setOtForm({ ...otForm, patientId: '' });
                  }}
                  label="Patient"
                />
                {selectedPatient ? (
                  <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                    Selected patient: {selectedPatient.label}
                    {selectedPatient.mrn ? ` · ${selectedPatient.mrn}` : ''}
                  </div>
                ) : null}
              </div>
              <div style={{ maxWidth: 420 }}>
                <DoctorPicker
                  apiFetch={apiFetch}
                  label="Surgeon (optional)"
                  value={otForm.surgeonId}
                  onChange={(surgeonId) => setOtForm({ ...otForm, surgeonId })}
                />
              </div>
            </Stack>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 180 }}>
                <Input label="Theatre" value={otForm.theatre} onChange={(e) => setOtForm({ ...otForm, theatre: e.target.value })} />
              </div>
              <div style={{ width: 220 }}>
                <Input label="Procedure" value={otForm.procedureName} onChange={(e) => setOtForm({ ...otForm, procedureName: e.target.value })} />
              </div>
              <div style={{ width: 210 }}>
                <Input label="Start" type="datetime-local" value={otForm.scheduledStartAt} onChange={(e) => setOtForm({ ...otForm, scheduledStartAt: e.target.value })} />
              </div>
              <div style={{ width: 210 }}>
                <Input label="End (optional)" type="datetime-local" value={otForm.scheduledEndAt} onChange={(e) => setOtForm({ ...otForm, scheduledEndAt: e.target.value })} />
              </div>
              <div style={{ width: 140 }}>
                <Select label="Priority" value={otForm.priority} onChange={(e) => setOtForm({ ...otForm, priority: e.target.value })}>
                  <option value="ELECTIVE">ELECTIVE</option>
                  <option value="URGENT">URGENT</option>
                  <option value="EMERGENCY">EMERGENCY</option>
                </Select>
              </div>
              <Button
                loading={busy}
                disabled={!otForm.patientId.trim() || !otForm.theatre.trim() || !otForm.procedureName.trim() || !otForm.scheduledStartAt}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/schedules/ot', {
                        method: 'POST',
                        body: JSON.stringify({
                          patientId: otForm.patientId.trim(),
                          surgeonId: otForm.surgeonId.trim() || undefined,
                          theatre: otForm.theatre.trim(),
                          procedureName: otForm.procedureName.trim(),
                          scheduledStartAt: new Date(otForm.scheduledStartAt).toISOString(),
                          scheduledEndAt: otForm.scheduledEndAt ? new Date(otForm.scheduledEndAt).toISOString() : undefined,
                          priority: otForm.priority,
                          notes: otForm.notes || undefined,
                        }),
                      }),
                    'OT case scheduled',
                  )
                }
              >
                Schedule OT
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Theatre</TableHead>
                <TableHead>Procedure</TableHead>
                <TableHead>Patient</TableHead>
                <TableHead>Start</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {schedules.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No OT cases scheduled.</TableCell>
                </TableRow>
              ) : null}
              {schedules.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.theatre}</TableCell>
                  <TableCell>{row.procedureName}</TableCell>
                  <TableCell>{String(row.patientId).slice(0, 8)}</TableCell>
                  <TableCell>{row.scheduledStartAt ? new Date(row.scheduledStartAt).toLocaleString() : '-'}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'COMPLETED' ? 'success' : row.status === 'IN_PROGRESS' ? 'warning' : row.status === 'CANCELLED' ? 'critical' : 'information'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="scheduling:write:schedule">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {row.status === 'SCHEDULED' ? (
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/schedules/ot/${row.id}/status`, { method: 'POST', body: JSON.stringify({ status: 'IN_PROGRESS' }) }), 'OT started')}>
                            Start
                          </Button>
                        ) : null}
                        {row.status === 'IN_PROGRESS' ? (
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/schedules/ot/${row.id}/status`, { method: 'POST', body: JSON.stringify({ status: 'COMPLETED' }) }), 'OT completed')}>
                            Complete
                          </Button>
                        ) : null}
                        {row.status === 'SCHEDULED' || row.status === 'IN_PROGRESS' ? (
                          <Button size="sm" variant="ghost" disabled={busy} onClick={() => void run(() => apiFetch(`/schedules/ot/${row.id}/status`, { method: 'POST', body: JSON.stringify({ status: 'CANCELLED' }) }), 'OT cancelled')}>
                            Cancel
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

      {tab === 'equipment' ? (
        <Stack gap={12}>
          <Can anyOf="scheduling:write:schedule">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 200 }}>
                <Input label="Equipment" value={eqForm.equipmentName} onChange={(e) => setEqForm({ ...eqForm, equipmentName: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Input label="Code" value={eqForm.equipmentCode} onChange={(e) => setEqForm({ ...eqForm, equipmentCode: e.target.value })} />
              </div>
              <div style={{ width: 220 }}>
                <Select label="Linked OT case" value={eqForm.otScheduleId} onChange={(e) => setEqForm({ ...eqForm, otScheduleId: e.target.value })}>
                  <option value="">None</option>
                  {schedules.map((row) => (
                    <option key={row.id} value={row.id}>
                      {row.theatre} - {row.procedureName}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 210 }}>
                <Input label="From" type="datetime-local" value={eqForm.bookedFrom} onChange={(e) => setEqForm({ ...eqForm, bookedFrom: e.target.value })} />
              </div>
              <div style={{ width: 210 }}>
                <Input label="Until (optional)" type="datetime-local" value={eqForm.bookedUntil} onChange={(e) => setEqForm({ ...eqForm, bookedUntil: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!eqForm.equipmentName.trim() || !eqForm.bookedFrom}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/schedules/equipment', {
                        method: 'POST',
                        body: JSON.stringify({
                          equipmentName: eqForm.equipmentName.trim(),
                          equipmentCode: eqForm.equipmentCode.trim() || undefined,
                          otScheduleId: eqForm.otScheduleId || undefined,
                          patientId: eqForm.patientId.trim() || undefined,
                          bookedFrom: new Date(eqForm.bookedFrom).toISOString(),
                          bookedUntil: eqForm.bookedUntil ? new Date(eqForm.bookedUntil).toISOString() : undefined,
                          notes: eqForm.notes || undefined,
                        }),
                      }),
                    'Equipment booked',
                  )
                }
              >
                Book equipment
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Equipment</TableHead>
                <TableHead>From</TableHead>
                <TableHead>Until</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {bookings.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No equipment bookings yet.</TableCell>
                </TableRow>
              ) : null}
              {bookings.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>
                    {row.equipmentName} {row.equipmentCode ? `(${row.equipmentCode})` : ''}
                  </TableCell>
                  <TableCell>{row.bookedFrom ? new Date(row.bookedFrom).toLocaleString() : '-'}</TableCell>
                  <TableCell>{row.bookedUntil ? new Date(row.bookedUntil).toLocaleString() : '-'}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'RETURNED' ? 'success' : row.status === 'IN_USE' ? 'warning' : row.status === 'CANCELLED' ? 'critical' : 'information'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="scheduling:write:schedule">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {row.status === 'BOOKED' ? (
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/schedules/equipment/${row.id}/status`, { method: 'POST', body: JSON.stringify({ status: 'IN_USE' }) }), 'Equipment in use')}>
                            Use
                          </Button>
                        ) : null}
                        {row.status === 'IN_USE' ? (
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/schedules/equipment/${row.id}/status`, { method: 'POST', body: JSON.stringify({ status: 'RETURNED' }) }), 'Equipment returned')}>
                            Return
                          </Button>
                        ) : null}
                        {row.status === 'BOOKED' ? (
                          <Button size="sm" variant="ghost" disabled={busy} onClick={() => void run(() => apiFetch(`/schedules/equipment/${row.id}/status`, { method: 'POST', body: JSON.stringify({ status: 'CANCELLED' }) }), 'Booking cancelled')}>
                            Cancel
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
    </ContentPanel>
  );
}
