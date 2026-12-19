'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Select,
  Stack,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { DoctorPicker } from '@/components/doctor-picker';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface ConsultRequest {
  id: string;
  patientId: string;
  preferredAt: string | null;
  mode: string;
  reason: string;
  status: string;
  consultId: string | null;
  createdAt: string | null;
}

interface EmployeeOption {
  id: string | null;
  code: string;
  name: string;
  department: string | null;
  designation: string | null;
  isActive: boolean;
}

export function ConsultRequestsPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [rows, setRows] = useState<ConsultRequest[]>([]);
  const [employees, setEmployees] = useState<EmployeeOption[]>([]);
  const [doctorId, setDoctorId] = useState('');
  const [rmpEmployeeId, setRmpEmployeeId] = useState('');
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const data = await apiFetch<ConsultRequest[]>('/telemedicine/consult-requests');
      setRows(Array.isArray(data) ? data : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not load portal teleconsult requests');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useEffect(() => {
    void apiFetch<EmployeeOption[]>('/hr/employees')
      .then((data) => setEmployees((Array.isArray(data) ? data : []).filter((row) => Boolean(row.id) && row.isActive)))
      .catch(() => setEmployees([]));
  }, [apiFetch]);

  async function schedule(id: string) {
    setBusy(id);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`/telemedicine/consult-requests/${id}/schedule`, {
        method: 'POST',
        body: JSON.stringify({ doctorUserId: doctorId, rmpEmployeeId, consultType: 'FIRST_CONSULT' }),
      });
      setNotice('Teleconsult scheduled from the portal request.');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not schedule the consult');
    } finally {
      setBusy(null);
    }
  }

  async function cancel(id: string) {
    setBusy(id);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`/telemedicine/consult-requests/${id}/cancel`, { method: 'POST', body: '{}' });
      setNotice('Request cancelled.');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not cancel the request');
    } finally {
      setBusy(null);
    }
  }

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Portal teleconsult requests')}</h2>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 10, marginBottom: 12 }}>
          <DoctorPicker apiFetch={apiFetch} value={doctorId} onChange={setDoctorId} label="Doctor" />
          <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
            Registered medical practitioner (RMP)
            <Select aria-label="RMP employee" value={rmpEmployeeId} onChange={(e) => setRmpEmployeeId(e.target.value)}>
              <option value="">Select RMP employee</option>
              {employees.map((employee) => (
                <option key={employee.id ?? employee.code} value={employee.id ?? ''}>
                  {employee.name} - {employee.code}
                  {employee.designation ? ` (${employee.designation})` : ''}
                </option>
              ))}
            </Select>
          </label>
        </div>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Patient</TableHead>
              <TableHead>Reason</TableHead>
              <TableHead>Mode</TableHead>
              <TableHead>Preferred time</TableHead>
              <TableHead>Status</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {rows.length === 0 && (
              <TableRow>
                <TableCell colSpan={6}>No portal teleconsult requests.</TableCell>
              </TableRow>
            )}
            {rows.map((row) => (
              <TableRow key={row.id}>
                <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                <TableCell>{row.reason}</TableCell>
                <TableCell>{row.mode}</TableCell>
                <TableCell>{row.preferredAt ? new Date(row.preferredAt).toLocaleString() : '-'}</TableCell>
                <TableCell>
                  <Badge variant={row.status === 'SCHEDULED' ? 'success' : row.status === 'CANCELLED' ? 'neutral' : 'warning'}>{row.status}</Badge>
                </TableCell>
                <TableCell>
                  <Can anyOf="telemedicine:manage:consult">
                    {row.status === 'REQUESTED' ? (
                      <div style={{ display: 'flex', gap: 6 }}>
                        <Button
                          size="sm"
                          disabled={busy === row.id || !doctorId || !rmpEmployeeId}
                          onClick={() => void schedule(row.id)}
                        >
                          Schedule
                        </Button>
                        <Button size="sm" variant="outline" disabled={busy === row.id} onClick={() => void cancel(row.id)}>
                          Cancel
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
      </ContentPanel>
    </Stack>
  );
}
