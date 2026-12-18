'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, PageHeader, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { Can } from '@/components/can';

interface Referral {
  id: string;
  patientId: string;
  specialty: string;
  reason: string;
  status: string;
  externalRef: string | null;
}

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
  const [referrals, setReferrals] = useState<Referral[]>([]);
  const [referral, setReferral] = useState({ patientId: '', specialty: '', reason: '' });

  async function createReferral() {
    try {
      await apiFetch('/telemedicine/esanjeevani', { method: 'POST', body: JSON.stringify(referral) });
      setReferral({ patientId: '', specialty: '', reason: '' });
      setNotice('eSanjeevani referral filed');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to file the referral');
    }
  }

  async function advanceReferral(row: Referral) {
    const next = row.status === 'CREATED' ? 'SENT' : row.status === 'SENT' ? 'ACCEPTED' : 'COMPLETED';
    try {
      await apiFetch(`/telemedicine/esanjeevani/${row.id}/status`, {
        method: 'POST',
        body: JSON.stringify({ status: next, externalRef: row.externalRef ?? undefined }),
      });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to advance the referral');
    }
  }

  const load = useCallback(async () => {
    try {
      const consultRows = await apiFetch<Consult[]>('/telemedicine/consults');
      const referralRows = await apiFetch<Referral[]>('/telemedicine/esanjeevani').catch(() => [] as Referral[]);
      setConsults(Array.isArray(consultRows) ? consultRows : []);
      setReferrals(Array.isArray(referralRows) ? referralRows : []);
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
                    <Badge variant={String(consult.status).toUpperCase() === 'COMPLETED' ? 'success' : String(consult.status).toUpperCase() === 'IN_PROGRESS' ? 'warning' : String(consult.status).toUpperCase() === 'CANCELLED' ? 'neutral' : 'information'}>
                      {consult.status}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="telemedicine:manage:consult">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {String(consult.status).toUpperCase() === 'SCHEDULED' ? (
                          <Button size="sm" disabled={busy === consult.id} onClick={() => void act(consult, 'start')}>
                            Start
                          </Button>
                        ) : null}
                        {String(consult.status).toUpperCase() === 'IN_PROGRESS' ? (
                          <Button size="sm" variant="outline" disabled={busy === consult.id} onClick={() => void act(consult, 'complete')}>
                            Complete
                          </Button>
                        ) : null}
                        {['SCHEDULED', 'IN_PROGRESS'].includes(String(consult.status).toUpperCase()) ? (
                          <Button size="sm" variant="outline" disabled={busy === consult.id} onClick={() => void act(consult, 'cancel')}>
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
        </ContentPanel>

        {/* H3.5: eSanjeevani referrals, tracked until the national service answers. */}
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>eSanjeevani referrals</h2>
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
            <div style={{ width: 240 }}>
              <Input label="Patient id" value={referral.patientId} onChange={(e) => setReferral({ ...referral, patientId: e.target.value })} />
            </div>
            <div style={{ width: 200 }}>
              <Input label="Specialty" value={referral.specialty} onChange={(e) => setReferral({ ...referral, specialty: e.target.value })} />
            </div>
            <div style={{ flex: 1, minWidth: 240 }}>
              <Input label="Reason" value={referral.reason} onChange={(e) => setReferral({ ...referral, reason: e.target.value })} />
            </div>
            <Can anyOf="scheduling:write:appointment">
              <Button
                disabled={!referral.patientId || !referral.specialty || !referral.reason}
                onClick={() => void createReferral()}
              >
                Refer
              </Button>
            </Can>
          </div>
          <Table>
            <TableHead>
              <TableRow>
                <TableHeader>Patient</TableHeader>
                <TableHeader>Specialty</TableHeader>
                <TableHeader>Reason</TableHeader>
                <TableHeader>Status</TableHeader>
                <TableHeader>External ref</TableHeader>
                <TableHeader />
              </TableRow>
            </TableHead>
            <TableBody>
              {referrals.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No referrals yet.</TableCell>
                </TableRow>
              ) : null}
              {referrals.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{row.specialty}</TableCell>
                  <TableCell>{row.reason}</TableCell>
                  <TableCell>
                    <Badge variant={String(row.status).toUpperCase() === 'COMPLETED' ? 'success' : String(row.status).toUpperCase() === 'CANCELLED' ? 'neutral' : 'information'}>
                      {row.status}
                    </Badge>
                  </TableCell>
                  <TableCell>{row.externalRef ?? '—'}</TableCell>
                  <TableCell>
                    {String(row.status).toUpperCase() !== 'COMPLETED' && String(row.status).toUpperCase() !== 'CANCELLED' ? (
                      <Can anyOf="scheduling:write:appointment">
                        <Button size="sm" variant="outline" onClick={() => void advanceReferral(row)}>
                          Advance
                        </Button>
                      </Can>
                    ) : null}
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
