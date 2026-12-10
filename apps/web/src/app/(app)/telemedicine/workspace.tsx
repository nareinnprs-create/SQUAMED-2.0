'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, PageHeader, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

interface Consult {
  id: string;
  patientId: string;
  doctorUserId: string | null;
  consultType: string;
  mode: string;
  status: string;
  scheduledAt: string | null;
  meetingRef: string | null;
}

export function TelemedicineWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [consults, setConsults] = useState<Consult[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      setConsults((await apiFetch<Consult[]>('/telemedicine/consults')) ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load telemedicine consults');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['encounter', 'appointment', 'patient'], load);

  async function act(consult: Consult, action: 'start' | 'complete' | 'cancel') {
    setBusy(consult.id);
    try {
      await apiFetch(`/telemedicine/consults/${consult.id}/${action}`, { method: 'POST', body: '{}' });
      setNotice(`Consult ${action}ed`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to ${action} the consult`);
    } finally {
      setBusy(null);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title="Telemedicine"
        description="Remote consultations and their state."
        actions={
          <Button variant="outline" onClick={() => void load()}>
            Refresh
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <Table>
            <TableHead>
              <TableRow>
                <TableHeader>Patient</TableHeader>
                <TableHeader>Type</TableHeader>
                <TableHeader>Mode</TableHeader>
                <TableHeader>Scheduled</TableHeader>
                <TableHeader>Status</TableHeader>
                <TableHeader />
              </TableRow>
            </TableHead>
            <TableBody>
              {consults.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No consults scheduled.</TableCell>
                </TableRow>
              ) : null}
              {consults.map((consult) => (
                <TableRow key={consult.id}>
                  <TableCell>{consult.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{consult.consultType}</TableCell>
                  <TableCell>{consult.mode}</TableCell>
                  <TableCell>{consult.scheduledAt ? new Date(consult.scheduledAt).toLocaleString() : '—'}</TableCell>
                  <TableCell>
                    <Badge variant={consult.status === 'completed' ? 'success' : consult.status === 'in_progress' ? 'warning' : 'information'}>
                      {consult.status}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    <div style={{ display: 'flex', gap: 6 }}>
                      {consult.status !== 'completed' && consult.status !== 'cancelled' ? (
                        <>
                          <Button size="sm" disabled={busy === consult.id} onClick={() => void act(consult, 'start')}>
                            Start
                          </Button>
                          <Button size="sm" variant="outline" disabled={busy === consult.id} onClick={() => void act(consult, 'complete')}>
                            Complete
                          </Button>
                          <Button size="sm" variant="outline" disabled={busy === consult.id} onClick={() => void act(consult, 'cancel')}>
                            Cancel
                          </Button>
                        </>
                      ) : null}
                    </div>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>
      </Stack>
    </div>
  );
}
