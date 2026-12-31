'use client';

import { statusLabel } from '@/lib/labels';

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
} from '@squamed/ui';
import { Can } from '@/components/can';
import { PatientPicker, type PatientOption } from '@/components/patient-picker';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
// eslint-disable-next-line @typescript-eslint/no-explicit-any
type Row = Record<string, any>;
const asArray = (v: unknown): Row[] => (Array.isArray(v) ? (v as Row[]) : []);

const TABS = ['Housekeeping', 'Bed reservations', 'Exit clearance', 'Ward stock'] as const;
type Tab = (typeof TABS)[number];

export function IpdOperationsPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<Tab>('Housekeeping');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [beds, setBeds] = useState<Row[]>([]);
  const [admissions, setAdmissions] = useState<Row[]>([]);
  const [jobs, setJobs] = useState<Row[]>([]);
  const [reservations, setReservations] = useState<Row[]>([]);
  const [clearances, setClearances] = useState<Row[]>([]);

  const [jobForm, setJobForm] = useState({ bedId: '', priority: 'ROUTINE', notes: '' });
  const [resForm, setResForm] = useState({ bedId: '', reservedUntil: '', reason: '' });
  const [resPatient, setResPatient] = useState<PatientOption | null>(null);
  const [clearanceForm, setClearanceForm] = useState({ admissionId: '' });
  const [wards, setWards] = useState<Row[]>([]);
  const [stockWardId, setStockWardId] = useState('');
  const [stockItems, setStockItems] = useState<Row[]>([]);
  const [stockForm, setStockForm] = useState({
    itemCode: '',
    itemName: '',
    category: '',
    unit: 'unit',
    quantityOnHand: '0',
    reorderLevel: '0',
  });

  const load = useCallback(async () => {
    try {
      const [board, active, hk, res, clr] = await Promise.all([
        apiFetch<Row[]>('/beds/board'),
        apiFetch<Row[]>('/admissions?status=admitted'),
        apiFetch<Row[]>('/ipd/housekeeping'),
        apiFetch<Row[]>('/ipd/reservations'),
        apiFetch<Row[]>('/ipd/discharge-clearance'),
      ]);
      setBeds(asArray(board));
      setAdmissions(asArray(active));
      setJobs(asArray(hk));
      setReservations(asArray(res));
      setClearances(asArray(clr));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load IPD operations');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useEffect(() => {
    if (tab !== 'Ward stock') return;
    void apiFetch<Row[]>('/beds/wards')
      .then((rows) => setWards(asArray(rows)))
      .catch((e: Error) => { setWards([]); setError(e.message || 'Failed to load wards'); });
  }, [apiFetch, tab]);

  useEffect(() => {
    if (tab !== 'Ward stock') return;
    const query = stockWardId ? `?wardId=${encodeURIComponent(stockWardId)}` : '';
    void apiFetch<Row[]>(`/ipd/ward-stock${query}`)
      .then((rows) => setStockItems(asArray(rows)))
      .catch((e: Error) => { setStockItems([]); setError(e.message || 'Failed to load ward stock'); });
  }, [apiFetch, stockWardId, tab]);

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

  async function setClearanceItem(id: string, item: string, cleared: boolean) {
    await run(
      () => apiFetch(`/ipd/discharge-clearance/${id}/item`, { method: 'POST', body: JSON.stringify({ item, cleared }) }),
      `${item} updated`,
    );
  }

  return (
    <ContentPanel>
      <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>IPD operations</h2>
      <div style={{ display: 'flex', gap: 8, marginBottom: 12, flexWrap: 'wrap' }}>
        {TABS.map((name) => (
          <Button key={name} size="sm" variant={tab === name ? 'primary' : 'outline'} onClick={() => setTab(name)}>
            {name}
          </Button>
        ))}
      </div>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      {tab === 'Housekeeping' ? (
        <Stack gap={12}>
          <Can anyOf="ipd:write:admission">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 220 }}>
                <Select label="Bed" value={jobForm.bedId} onChange={(e) => setJobForm({ ...jobForm, bedId: e.target.value })}>
                  <option value="">Select bed</option>
                  {beds.map((bed) => (
                    <option key={bed.bedId} value={bed.bedId}>
                      {bed.label} ({bed.status})
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 160 }}>
                <Select label="Priority" value={jobForm.priority} onChange={(e) => setJobForm({ ...jobForm, priority: e.target.value })}>
                  <option value="ROUTINE">ROUTINE</option>
                  <option value="URGENT">URGENT</option>
                  <option value="STAT">STAT</option>
                </Select>
              </div>
              <div style={{ width: 220 }}>
                <Input label="Notes" value={jobForm.notes} onChange={(e) => setJobForm({ ...jobForm, notes: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!jobForm.bedId}
                onClick={() =>
                  void run(
                    () => apiFetch('/ipd/housekeeping', { method: 'POST', body: JSON.stringify({ bedId: jobForm.bedId, priority: jobForm.priority, notes: jobForm.notes || undefined }) }),
                    'Housekeeping requested',
                  )
                }
              >
                Request turnaround clean
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Bed</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Priority</TableHead>
                <TableHead>Requested</TableHead>
                <TableHead>Turnaround (min)</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {jobs.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No housekeeping jobs yet.</TableCell>
                </TableRow>
              ) : null}
              {jobs.map((job) => (
                <TableRow key={job.id}>
                  <TableCell>{beds.find((b) => b.bedId === job.bedId)?.label ?? String(job.bedId).slice(0, 8)}</TableCell>
                  <TableCell>
                    <Badge variant={job.status === 'READY' ? 'success' : job.status === 'CLEANING' ? 'information' : 'warning'}>{statusLabel(job.status)}</Badge>
                  </TableCell>
                  <TableCell>{job.priority}</TableCell>
                  <TableCell>{job.requestedAt ? new Date(job.requestedAt).toLocaleString() : '-'}</TableCell>
                  <TableCell>{job.turnaroundMinutes ?? '-'}</TableCell>
                  <TableCell>
                    <Can anyOf="ipd:write:admission">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {job.status === 'DIRTY' ? (
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/ipd/housekeeping/${job.id}/start`, { method: 'POST', body: '{}' }), 'Cleaning started')}>
                            Start
                          </Button>
                        ) : null}
                        {job.status !== 'READY' ? (
                          <Button size="sm" disabled={busy} onClick={() => void run(() => apiFetch(`/ipd/housekeeping/${job.id}/complete`, { method: 'POST', body: '{}' }), 'Bed marked ready')}>
                            Complete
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

      {tab === 'Bed reservations' ? (
        <Stack gap={12}>
          <Can anyOf="ipd:write:admission">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 200 }}>
                <Select label="Bed" value={resForm.bedId} onChange={(e) => setResForm({ ...resForm, bedId: e.target.value })}>
                  <option value="">Select bed</option>
                  {beds.filter((b) => b.status !== 'occupied').map((bed) => (
                    <option key={bed.bedId} value={bed.bedId}>
                      {bed.label}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 300 }}>
                <PatientPicker apiFetch={apiFetch} value={resPatient} onSelect={setResPatient} onClear={() => setResPatient(null)} label="Patient" />
              </div>
              <div style={{ width: 200 }}>
                <Input label="Reserved until" type="datetime-local" value={resForm.reservedUntil} onChange={(e) => setResForm({ ...resForm, reservedUntil: e.target.value })} />
              </div>
              <div style={{ width: 200 }}>
                <Input label="Reason" value={resForm.reason} onChange={(e) => setResForm({ ...resForm, reason: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!resForm.bedId || !resPatient}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/ipd/reservations', {
                        method: 'POST',
                        body: JSON.stringify({
                          bedId: resForm.bedId,
                          patientId: resPatient?.id,
                          reservedUntil: resForm.reservedUntil ? new Date(resForm.reservedUntil).toISOString() : undefined,
                          reason: resForm.reason || undefined,
                        }),
                      }).then(() => setResPatient(null)),
                    'Bed reserved',
                  )
                }
              >
                Reserve bed
              </Button>
            </div>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Bed</TableHead>
                <TableHead>Patient</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Until</TableHead>
                <TableHead>Reason</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {reservations.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No bed reservations yet.</TableCell>
                </TableRow>
              ) : null}
              {reservations.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{beds.find((b) => b.bedId === row.bedId)?.label ?? String(row.bedId).slice(0, 8)}</TableCell>
                  <TableCell>{String(row.patientId).slice(0, 8)}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'ACTIVE' ? 'warning' : row.status === 'FULFILLED' ? 'success' : 'neutral'}>{statusLabel(row.status)}</Badge>
                  </TableCell>
                  <TableCell>{row.reservedUntil ? new Date(row.reservedUntil).toLocaleString() : '-'}</TableCell>
                  <TableCell>{row.reason ?? '-'}</TableCell>
                  <TableCell>
                    <Can anyOf="ipd:write:admission">
                      {row.status === 'ACTIVE' ? (
                        <div style={{ display: 'flex', gap: 6 }}>
                          <Button size="sm" variant="outline" disabled={busy} onClick={() => void run(() => apiFetch(`/ipd/reservations/${row.id}/fulfil`, { method: 'POST', body: '{}' }), 'Reservation fulfilled')}>
                            Fulfil
                          </Button>
                          <Button size="sm" variant="ghost" disabled={busy} onClick={() => void run(() => apiFetch(`/ipd/reservations/${row.id}/cancel`, { method: 'POST', body: '{}' }), 'Reservation cancelled')}>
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
        </Stack>
      ) : null}

      {tab === 'Exit clearance' ? (
        <Stack gap={12}>
          <Can anyOf="ipd:write:admission">
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <div style={{ width: 300 }}>
                <Select label="Admission" value={clearanceForm.admissionId} onChange={(e) => setClearanceForm({ admissionId: e.target.value })}>
                  <option value="">Select admitted patient</option>
                  {admissions.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.patientName ?? String(a.patientId).slice(0, 8)} - {a.admissionType}
                    </option>
                  ))}
                </Select>
              </div>
              <Button
                loading={busy}
                disabled={!clearanceForm.admissionId}
                onClick={() => void run(() => apiFetch(`/ipd/admissions/${clearanceForm.admissionId}/discharge-clearance`, { method: 'POST', body: '{}' }), 'Clearance started')}
              >
                Start clearance
              </Button>
            </div>
          </Can>
          {clearances.map((row) => (
            <div key={row.id} style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
                <strong>Admission {String(row.admissionId).slice(0, 8)}</strong>
                <Badge variant={row.status === 'CLEARED' ? 'success' : 'warning'}>{statusLabel(row.status)}</Badge>
              </div>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                {(['pharmacy', 'billing', 'nursing', 'diet', 'records', 'admin'] as const).map((item) => {
                  const cleared = Boolean(row[`${item}Cleared`]);
                  return (
                    <Button
                      key={item}
                      size="sm"
                      variant={cleared ? 'primary' : 'outline'}
                      disabled={busy || row.status === 'CLEARED'}
                      onClick={() => void setClearanceItem(row.id, item, !cleared)}
                    >
                      {item}: {cleared ? 'cleared' : 'pending'}
                    </Button>
                  );
                })}
              </div>
              <Can anyOf="ipd:write:admission">
                {row.status !== 'CLEARED' ? (
                  <div style={{ marginTop: 8 }}>
                    <Button size="sm" disabled={busy || (row.pendingItems?.length ?? 0) > 0} onClick={() => void run(() => apiFetch(`/ipd/discharge-clearance/${row.id}/complete`, { method: 'POST', body: '{}' }), 'Discharge cleared')}>
                      Complete clearance
                    </Button>
                    {(row.pendingItems?.length ?? 0) > 0 ? <span style={{ marginLeft: 8, fontSize: 12 }}>Pending: {(row.pendingItems ?? []).join(', ')}</span> : null}
                  </div>
                ) : null}
              </Can>
            </div>
          ))}
          {clearances.length === 0 ? <span style={{ fontSize: 13 }}>No discharge clearance records yet.</span> : null}
        </Stack>
      ) : null}

      {tab === 'Ward stock' ? (
        <Stack gap={12}>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
            <div style={{ width: 240 }}>
              <Select label="Ward" value={stockWardId} onChange={(e) => setStockWardId(e.target.value)}>
                <option value="">All wards</option>
                {wards.map((ward) => (
                  <option key={String(ward.id)} value={String(ward.id)}>
                    {String(ward.name)}
                  </option>
                ))}
              </Select>
            </div>
          </div>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Item</TableHead>
                <TableHead>Code</TableHead>
                <TableHead>Ward</TableHead>
                <TableHead>On hand</TableHead>
                <TableHead>Unit</TableHead>
                <TableHead>Reorder level</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {stockItems.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No ward stock items.</TableCell>
                </TableRow>
              ) : null}
              {stockItems.map((item) => (
                <TableRow key={String(item.id)}>
                  <TableCell>{String(item.itemName)}</TableCell>
                  <TableCell>{String(item.itemCode)}</TableCell>
                  <TableCell>{wards.find((w) => String(w.id) === String(item.wardId))?.name ?? 'Hospital'}</TableCell>
                  <TableCell>{String(item.quantityOnHand)}</TableCell>
                  <TableCell>{String(item.unit)}</TableCell>
                  <TableCell>{String(item.reorderLevel)}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Can anyOf="ipd:write:ward-stock">
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 8, alignItems: 'end' }}>
              <Input label="Item code" value={stockForm.itemCode} onChange={(e) => setStockForm({ ...stockForm, itemCode: e.target.value })} />
              <Input label="Item name" value={stockForm.itemName} onChange={(e) => setStockForm({ ...stockForm, itemName: e.target.value })} />
              <Input label="Category" value={stockForm.category} onChange={(e) => setStockForm({ ...stockForm, category: e.target.value })} />
              <Input label="Unit" value={stockForm.unit} onChange={(e) => setStockForm({ ...stockForm, unit: e.target.value })} />
              <Input label="Quantity on hand" type="number" value={stockForm.quantityOnHand} onChange={(e) => setStockForm({ ...stockForm, quantityOnHand: e.target.value })} />
              <Input label="Reorder level" type="number" value={stockForm.reorderLevel} onChange={(e) => setStockForm({ ...stockForm, reorderLevel: e.target.value })} />
              <Button
                loading={busy}
                disabled={!stockForm.itemCode.trim() || !stockForm.itemName.trim()}
                onClick={() =>
                  void run(
                    () =>
                      apiFetch('/ipd/ward-stock', {
                        method: 'POST',
                        body: JSON.stringify({
                          wardId: stockWardId || undefined,
                          itemCode: stockForm.itemCode,
                          itemName: stockForm.itemName,
                          category: stockForm.category || undefined,
                          unit: stockForm.unit || undefined,
                          quantityOnHand: stockForm.quantityOnHand ? Number(stockForm.quantityOnHand) : undefined,
                          reorderLevel: stockForm.reorderLevel ? Number(stockForm.reorderLevel) : undefined,
                        }),
                      }),
                    'Ward stock item saved',
                  )
                }
              >
                Save ward stock item
              </Button>
            </div>
          </Can>
        </Stack>
      ) : null}
    </ContentPanel>
  );
}
