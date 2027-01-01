'use client';

import { useCallback, useEffect, useMemo, useState } from 'react';
import { Badge, Button, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';
import { statusLabel } from '@/lib/labels';
import { HrPrintSheet } from './HrPrintSheet';
import { HrSearchSelect } from './HrSearchSelect';
import { asArray, cleanBody, dayOffset, staffOptions, type HrApiFetch, type HrRow } from './HrShared';

export function HrCoveragePanel({ apiFetch, employees }: { apiFetch: HrApiFetch; employees: HrRow[] }) {
  const [devices, setDevices] = useState<HrRow[]>([]);
  const [enrollments, setEnrollments] = useState<HrRow[]>([]);
  const [coverage, setCoverage] = useState<HrRow[]>([]);
  const [wards, setWards] = useState<Array<{ id: string; name: string }>>([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [printOpen, setPrintOpen] = useState(false);

  const [deviceForm, setDeviceForm] = useState({
    deviceCode: '',
    name: '',
    vendor: '',
    model: '',
    serialNumber: '',
    ipAddress: '',
    port: '',
    protocol: 'PUSH_API',
    apiKey: '',
    location: '',
    wardId: '',
    syncIntervalMinutes: '15',
    directionMode: 'BOTH',
    notes: '',
  });
  const [enrollmentForm, setEnrollmentForm] = useState({ employeeId: '', biometricId: '', deviceId: '', fingerLabel: '', notes: '' });
  const [syncForm, setSyncForm] = useState({ deviceId: '', employeeId: '', biometricId: '', direction: 'IN', punchedAt: '', rawPayload: '' });
  const [coverageFilter, setCoverageFilter] = useState({ from: dayOffset(-7), to: dayOffset(0), wardId: '' });

  const load = useCallback(async () => {
    try {
      const [d, e, c] = await Promise.all([
        apiFetch<HrRow[]>('/hr/biometric/devices').catch(() => [] as HrRow[]),
        apiFetch<HrRow[]>('/hr/biometric/enrollments').catch(() => [] as HrRow[]),
        apiFetch<HrRow[]>(
          `/hr/coverage?from=${encodeURIComponent(coverageFilter.from)}&to=${encodeURIComponent(coverageFilter.to)}${
            coverageFilter.wardId ? `&wardId=${encodeURIComponent(coverageFilter.wardId)}` : ''
          }`,
        ).catch(() => [] as HrRow[]),
      ]);
      setDevices(asArray(d));
      setEnrollments(asArray(e));
      setCoverage(asArray(c));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load biometric/coverage data');
    }
  }, [apiFetch, coverageFilter]);

  useEffect(() => {
    void load();
  }, [load]);

  useEffect(() => {
    void apiFetch<Array<{ id: string; name: string }>>('/beds/wards')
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

  const deviceOptions = useMemo(
    () =>
      devices.map((d) => ({
        value: String(d.id ?? ''),
        label: `${String(d.name ?? d.deviceCode ?? '')} (${String(d.deviceCode ?? '')})`,
        hint: [d.location, d.active ? 'active' : 'inactive'].filter(Boolean).join(' / '),
      })),
    [devices],
  );
  const wardOptions = useMemo(
    () => wards.map((w) => ({ value: w.id, label: w.name, hint: w.id.slice(0, 8) })),
    [wards],
  );

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <div style={{ display: 'flex', gap: 8 }}>
        <Button variant="outline" loading={busy} onClick={() => void load()}>
          Refresh
        </Button>
        <Button variant="outline" onClick={() => setPrintOpen(true)}>
          Print coverage
        </Button>
      </div>

      <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Biometric device configuration</h3>
        <Can anyOf="hr:write:hr">
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 8 }}>
            <div style={{ width: 140 }}>
              <Input label="Device code" value={deviceForm.deviceCode} onChange={(e) => setDeviceForm({ ...deviceForm, deviceCode: e.target.value })} />
            </div>
            <div style={{ width: 200 }}>
              <Input label="Device name" value={deviceForm.name} onChange={(e) => setDeviceForm({ ...deviceForm, name: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Input label="Vendor" value={deviceForm.vendor} onChange={(e) => setDeviceForm({ ...deviceForm, vendor: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Input label="Model" value={deviceForm.model} onChange={(e) => setDeviceForm({ ...deviceForm, model: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Serial number" value={deviceForm.serialNumber} onChange={(e) => setDeviceForm({ ...deviceForm, serialNumber: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="IP address" value={deviceForm.ipAddress} onChange={(e) => setDeviceForm({ ...deviceForm, ipAddress: e.target.value })} />
            </div>
            <div style={{ width: 90 }}>
              <Input label="Port" type="number" value={deviceForm.port} onChange={(e) => setDeviceForm({ ...deviceForm, port: e.target.value })} />
            </div>
            <div style={{ width: 130 }}>
              <Select label="Protocol" value={deviceForm.protocol} onChange={(e) => setDeviceForm({ ...deviceForm, protocol: e.target.value })}>
                <option value="PUSH_API">PUSH_API</option>
                <option value="PULL_HTTP">PULL_HTTP</option>
                <option value="TCP_IP">TCP_IP</option>
                <option value="SFTP">SFTP</option>
              </Select>
            </div>
            <div style={{ width: 180 }}>
              <Input label="API key" value={deviceForm.apiKey} onChange={(e) => setDeviceForm({ ...deviceForm, apiKey: e.target.value })} />
            </div>
            <div style={{ width: 170 }}>
              <Input label="Location" value={deviceForm.location} onChange={(e) => setDeviceForm({ ...deviceForm, location: e.target.value })} />
            </div>
            <div style={{ width: 200 }}>
              <HrSearchSelect label="Ward" value={deviceForm.wardId} onChange={(value) => setDeviceForm({ ...deviceForm, wardId: value })} options={wardOptions} placeholder="Optional ward" />
            </div>
            <div style={{ width: 130 }}>
              <Input label="Sync interval (min)" type="number" value={deviceForm.syncIntervalMinutes} onChange={(e) => setDeviceForm({ ...deviceForm, syncIntervalMinutes: e.target.value })} />
            </div>
            <div style={{ width: 120 }}>
              <Select label="Direction mode" value={deviceForm.directionMode} onChange={(e) => setDeviceForm({ ...deviceForm, directionMode: e.target.value })}>
                <option value="BOTH">BOTH</option>
                <option value="IN">IN</option>
                <option value="OUT">OUT</option>
              </Select>
            </div>
            <Button
              loading={busy}
              disabled={!deviceForm.deviceCode.trim() || !deviceForm.name.trim()}
              onClick={() =>
                void run(
                  () =>
                    apiFetch('/hr/biometric/devices', {
                      method: 'POST',
                      body: JSON.stringify(
                        cleanBody({
                          ...deviceForm,
                          port: deviceForm.port ? Number(deviceForm.port) : undefined,
                          wardId: deviceForm.wardId || undefined,
                          syncIntervalMinutes: Number(deviceForm.syncIntervalMinutes) || 15,
                          active: true,
                        }),
                      ),
                    }),
                  'Biometric device saved',
                )
              }
            >
              Save device
            </Button>
          </div>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Device</TableHead>
              <TableHead>Vendor / model</TableHead>
              <TableHead>Network</TableHead>
              <TableHead>Location / ward</TableHead>
              <TableHead>Sync</TableHead>
              <TableHead>Last sync</TableHead>
              <TableHead>Status</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {devices.length === 0 ? (
              <TableRow>
                <TableCell colSpan={7}>No biometric devices configured.</TableCell>
              </TableRow>
            ) : (
              devices.map((d) => (
                <TableRow key={String(d.id)}>
                  <TableCell>
                    {String(d.name ?? '')} ({String(d.deviceCode ?? '')})
                  </TableCell>
                  <TableCell>
                    {String(d.vendor ?? '-')} / {String(d.model ?? '-')}
                  </TableCell>
                  <TableCell>
                    {String(d.ipAddress ?? '-')}:{String(d.port ?? '-')} ({String(d.protocol ?? '')})
                  </TableCell>
                  <TableCell>
                    {String(d.location ?? '-')} / {wards.find((w) => w.id === d.wardId)?.name ?? '-'}
                  </TableCell>
                  <TableCell>
                    every {String(d.syncIntervalMinutes ?? '')} min / {String(d.directionMode ?? '')}
                  </TableCell>
                  <TableCell>
                    {d.lastSyncAt ? new Date(String(d.lastSyncAt)).toLocaleString() : '-'}
                    <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{String(d.lastSyncStatus ?? '')}</div>
                  </TableCell>
                  <TableCell>
                    <Badge variant={d.active ? 'success' : 'warning'}>{d.active ? 'ACTIVE' : 'INACTIVE'}</Badge>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </div>

      <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Biometric enrolment & punch sync</h3>
        <Can anyOf="hr:write:hr">
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 8 }}>
            <div style={{ width: 220 }}>
              <HrSearchSelect label="Staff (enrol)" value={enrollmentForm.employeeId} onChange={(value) => setEnrollmentForm({ ...enrollmentForm, employeeId: value })} options={staffOptions(employees)} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Biometric ID" value={enrollmentForm.biometricId} onChange={(e) => setEnrollmentForm({ ...enrollmentForm, biometricId: e.target.value })} />
            </div>
            <div style={{ width: 220 }}>
              <HrSearchSelect label="Device" value={enrollmentForm.deviceId} onChange={(value) => setEnrollmentForm({ ...enrollmentForm, deviceId: value })} options={deviceOptions} placeholder="Any device" />
            </div>
            <div style={{ width: 130 }}>
              <Input label="Finger label" value={enrollmentForm.fingerLabel} onChange={(e) => setEnrollmentForm({ ...enrollmentForm, fingerLabel: e.target.value })} />
            </div>
            <Button
              loading={busy}
              disabled={!enrollmentForm.employeeId || !enrollmentForm.biometricId.trim()}
              onClick={() =>
                void run(
                  () =>
                    apiFetch('/hr/biometric/enrollments', {
                      method: 'POST',
                      body: JSON.stringify({
                        employeeId: enrollmentForm.employeeId,
                        biometricId: enrollmentForm.biometricId.trim(),
                        deviceId: enrollmentForm.deviceId || undefined,
                        fingerLabel: enrollmentForm.fingerLabel || undefined,
                        notes: enrollmentForm.notes || undefined,
                      }),
                    }),
                  'Biometric enrolment saved',
                )
              }
            >
              Enrol staff
            </Button>
          </div>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 8 }}>
            <div style={{ width: 240 }}>
              <HrSearchSelect label="Sync device" value={syncForm.deviceId} onChange={(value) => setSyncForm({ ...syncForm, deviceId: value })} options={deviceOptions} />
            </div>
            <div style={{ width: 220 }}>
              <HrSearchSelect label="Staff (punch)" value={syncForm.employeeId} onChange={(value) => setSyncForm({ ...syncForm, employeeId: value })} options={staffOptions(employees)} placeholder="Resolve by biometric ID" />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Or biometric ID" value={syncForm.biometricId} onChange={(e) => setSyncForm({ ...syncForm, biometricId: e.target.value })} />
            </div>
            <div style={{ width: 100 }}>
              <Select label="Direction" value={syncForm.direction} onChange={(e) => setSyncForm({ ...syncForm, direction: e.target.value })}>
                <option value="IN">IN</option>
                <option value="OUT">OUT</option>
              </Select>
            </div>
            <div style={{ width: 210 }}>
              <Input label="Punched at" type="datetime-local" value={syncForm.punchedAt} onChange={(e) => setSyncForm({ ...syncForm, punchedAt: e.target.value })} />
            </div>
            <div style={{ width: 180 }}>
              <Input label="Raw payload" value={syncForm.rawPayload} onChange={(e) => setSyncForm({ ...syncForm, rawPayload: e.target.value })} />
            </div>
            <Button
              loading={busy}
              disabled={!syncForm.deviceId || (!syncForm.employeeId && !syncForm.biometricId.trim())}
              onClick={() =>
                void run(
                  () =>
                    apiFetch(`/hr/biometric/devices/${syncForm.deviceId}/sync`, {
                      method: 'POST',
                      body: JSON.stringify({
                        punches: [
                          {
                            employeeId: syncForm.employeeId || undefined,
                            biometricId: syncForm.biometricId || undefined,
                            direction: syncForm.direction,
                            punchedAt: syncForm.punchedAt ? new Date(syncForm.punchedAt).toISOString() : undefined,
                            rawPayload: syncForm.rawPayload || undefined,
                          },
                        ],
                      }),
                    }),
                  'Biometric punch synced',
                )
              }
            >
              Sync punch
            </Button>
          </div>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Staff</TableHead>
              <TableHead>Biometric ID</TableHead>
              <TableHead>Device</TableHead>
              <TableHead>Finger</TableHead>
              <TableHead>Enrolled on</TableHead>
              <TableHead>Active</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {enrollments.length === 0 ? (
              <TableRow>
                <TableCell colSpan={6}>No biometric enrolments yet.</TableCell>
              </TableRow>
            ) : (
              enrollments.map((e) => (
                <TableRow key={String(e.id)}>
                  <TableCell>{String(e.employeeName ?? e.employeeId ?? '')}</TableCell>
                  <TableCell>{String(e.biometricId ?? '')}</TableCell>
                  <TableCell>{devices.find((d) => d.id === e.deviceId)?.deviceCode ?? '-'}</TableCell>
                  <TableCell>{String(e.fingerLabel ?? '-')}</TableCell>
                  <TableCell>{String(e.enrolledOn ?? '')}</TableCell>
                  <TableCell>
                    <Badge variant={e.active ? 'success' : 'warning'}>{e.active ? 'YES' : 'NO'}</Badge>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </div>

      <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Roster-attendance-ward coverage</h3>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 8 }}>
          <div style={{ width: 150 }}>
            <Input label="Coverage from" type="date" value={coverageFilter.from} onChange={(e) => setCoverageFilter({ ...coverageFilter, from: e.target.value })} />
          </div>
          <div style={{ width: 150 }}>
            <Input label="Coverage to" type="date" value={coverageFilter.to} onChange={(e) => setCoverageFilter({ ...coverageFilter, to: e.target.value })} />
          </div>
          <div style={{ width: 220 }}>
            <HrSearchSelect
              label="Ward filter"
              value={coverageFilter.wardId}
              onChange={(value) => setCoverageFilter({ ...coverageFilter, wardId: value })}
              options={wardOptions}
              placeholder="All wards"
            />
          </div>
          <Button variant="outline" loading={busy} onClick={() => void load()}>
            Apply
          </Button>
        </div>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Date</TableHead>
              <TableHead>Ward</TableHead>
              <TableHead>Role</TableHead>
              <TableHead>Scheduled</TableHead>
              <TableHead>Present</TableHead>
              <TableHead>Leave</TableHead>
              <TableHead>Absent</TableHead>
              <TableHead>Coverage %</TableHead>
              <TableHead>Status</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {coverage.length === 0 ? (
              <TableRow>
                <TableCell colSpan={9}>No roster shifts in this range.</TableCell>
              </TableRow>
            ) : (
              coverage.map((row, index) => (
                <TableRow key={`${String(row.workDate)}-${String(row.wardId)}-${String(row.role)}-${index}`}>
                  <TableCell>{String(row.workDate ?? '')}</TableCell>
                  <TableCell>{String(row.wardName ?? 'Unassigned')}</TableCell>
                  <TableCell>{String(row.role ?? '')}</TableCell>
                  <TableCell>{String(row.scheduled ?? 0)}</TableCell>
                  <TableCell>{String(row.present ?? 0)}</TableCell>
                  <TableCell>{String(row.leave ?? 0)}</TableCell>
                  <TableCell>{String(row.absent ?? 0)}</TableCell>
                  <TableCell>{row.coveragePct != null ? `${String(row.coveragePct)}%` : '-'}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'COVERED' ? 'success' : row.status === 'NO_ROSTER' ? 'warning' : 'critical'}>
                      {statusLabel(String(row.status ?? ''))}
                    </Badge>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </div>

      {printOpen ? (
        <HrPrintSheet title="Roster-attendance-ward coverage" onClose={() => setPrintOpen(false)}>
          <h3 style={{ marginTop: 0 }}>
            Ward coverage {coverageFilter.from} to {coverageFilter.to}
          </h3>
          <table style={{ width: '100%', borderCollapse: 'collapse' }}>
            <thead>
              <tr>
                {['Date', 'Ward', 'Role', 'Scheduled', 'Present', 'Leave', 'Absent', 'Coverage %', 'Status'].map((h) => (
                  <th key={h} style={{ border: '1px solid #999', padding: 4, textAlign: 'left' }}>
                    {h}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {coverage.map((row, index) => (
                <tr key={index}>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(row.workDate ?? '')}</td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(row.wardName ?? 'Unassigned')}</td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(row.role ?? '')}</td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(row.scheduled ?? 0)}</td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(row.present ?? 0)}</td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(row.leave ?? 0)}</td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(row.absent ?? 0)}</td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{row.coveragePct != null ? `${String(row.coveragePct)}%` : '-'}</td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{statusLabel(String(row.status ?? ''))}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </HrPrintSheet>
      ) : null}
    </Stack>
  );
}
