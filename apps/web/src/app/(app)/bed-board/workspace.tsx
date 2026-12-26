'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  PageHeader,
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

interface BedRow {
  ward: string | null;
  bedCode: string | null;
  status: string;
  patientId: string | null;
  admissionId: string | null;
  reservationId: string | null;
  reservedFor: string | null;
  startsAt: string | null;
  endsAt: string | null;
}

interface Reservation {
  id: string;
  bedCode: string;
  ward: string;
  patientId: string | null;
  reservedFor: string | null;
  status: string;
  startsAt: string | null;
  endsAt: string | null;
}

const emptyReservationForm = { ward: '', bedCode: '', patientId: '', reservedFor: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['OCCUPIED', 'CONFIRMED'].includes(upper)) return 'success';
  if (['CANCELLED', 'RELEASED'].includes(upper)) return 'critical';
  if (['RESERVED', 'HELD', 'AVAILABLE'].includes(upper)) return 'warning';
  return 'neutral';
}

export function BedBoardWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('board');
  const [beds, setBeds] = useState<BedRow[]>([]);
  const [reservations, setReservations] = useState<Reservation[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [form, setForm] = useState(emptyReservationForm);

  const load = useCallback(async () => {
    try {
      const [board, res] = await Promise.all([
        apiFetch<BedRow[]>('/adt-ops/bed-board').catch(() => [] as BedRow[]),
        apiFetch<Reservation[]>('/adt-ops/reservations').catch(() => [] as Reservation[]),
      ]);
      setBeds(Array.isArray(board) ? board : []);
      setReservations(Array.isArray(res) ? res : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load bed board');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['adtops'], load);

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

  async function createReservation() {
    const ok = await act('/adt-ops/reservations', 'reservation', {
      ward: form.ward,
      bedCode: form.bedCode,
      patientId: form.patientId || null,
      reservedFor: form.reservedFor || null,
    });
    if (ok) {
      setForm(emptyReservationForm);
      setNotice('Bed held.');
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Bed board & reservations')}
        description="Live bed occupancy and reservations across wards."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Tabs value={tab} onValueChange={setTab}>
        <TabsList>
          <TabsTrigger value="board">Bed board</TabsTrigger>
          <TabsTrigger value="reservations">Reservations</TabsTrigger>
        </TabsList>

        <TabsContent value="board">
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Ward</TableHead>
                  <TableHead>Bed</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Patient</TableHead>
                  <TableHead>Reserved for</TableHead>
                  <TableHead>Admission</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {beds.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={6}>No bed activity recorded.</TableCell>
                  </TableRow>
                ) : null}
                {beds.map((row, index) => (
                  <TableRow key={`${row.ward}-${row.bedCode}-${index}`}>
                    <TableCell>{row.ward ?? '-'}</TableCell>
                    <TableCell>{row.bedCode ?? '-'}</TableCell>
                    <TableCell>
                      <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                    </TableCell>
                    <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                    <TableCell>{row.reservedFor ?? '-'}</TableCell>
                    <TableCell>{row.admissionId ? row.admissionId.slice(0, 8) : '-'}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        </TabsContent>

        <TabsContent value="reservations">
          <Stack gap={16}>
            <ContentPanel>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Ward</TableHead>
                    <TableHead>Bed</TableHead>
                    <TableHead>Patient</TableHead>
                    <TableHead>Reserved for</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {reservations.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={6}>No reservations.</TableCell>
                    </TableRow>
                  ) : null}
                  {reservations.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.ward}</TableCell>
                      <TableCell>{row.bedCode}</TableCell>
                      <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                      <TableCell>{row.reservedFor ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="adtops:manage:bed">
                          <div style={{ display: 'flex', gap: 6 }}>
                            {row.status === 'HELD' ? (
                              <Button
                                size="sm"
                                disabled={busy === `res-${row.id}`}
                                onClick={() =>
                                  void act(`/adt-ops/reservations/${row.id}/status`, `res-${row.id}`, { status: 'CONFIRMED' }, 'PATCH')
                                }
                              >
                                Confirm
                              </Button>
                            ) : null}
                            {['HELD', 'CONFIRMED'].includes(row.status) ? (
                              <>
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `res-${row.id}`}
                                  onClick={() =>
                                    void act(`/adt-ops/reservations/${row.id}/status`, `res-${row.id}`, { status: 'RELEASED' }, 'PATCH')
                                  }
                                >
                                  Release
                                </Button>
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `res-${row.id}`}
                                  onClick={() =>
                                    void act(`/adt-ops/reservations/${row.id}/status`, `res-${row.id}`, { status: 'CANCELLED' }, 'PATCH')
                                  }
                                >
                                  Cancel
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

            <Can anyOf="adtops:manage:bed">
              <ContentPanel>
                <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Hold a bed</h2>
                <div style={{ display: 'grid', gap: 10 }}>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Reservation ward" value={form.ward} onChange={(e) => setForm({ ...form, ward: e.target.value })} />
                    <Input label="Reservation bed code" value={form.bedCode} onChange={(e) => setForm({ ...form, bedCode: e.target.value })} />
                    <Input
                      label="Reservation patient ID"
                      value={form.patientId}
                      onChange={(e) => setForm({ ...form, patientId: e.target.value })}
                    />
                    <Input
                      label="Reserved for"
                      value={form.reservedFor}
                      onChange={(e) => setForm({ ...form, reservedFor: e.target.value })}
                    />
                  </div>
                  <div>
                    <Button
                      disabled={busy === 'reservation' || !form.ward.trim() || !form.bedCode.trim()}
                      onClick={() => void createReservation()}
                    >
                      Hold bed
                    </Button>
                  </div>
                </div>
              </ContentPanel>
            </Can>
          </Stack>
        </TabsContent>
      </Tabs>
    </div>
  );
}
