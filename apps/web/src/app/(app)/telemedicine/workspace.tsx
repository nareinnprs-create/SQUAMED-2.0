'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, Input, PageHeader, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow,
  t,
} from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { Can } from '@/components/can';
import { PatientPicker, type PatientOption } from '@/components/patient-picker';

interface Referral {
  id: string;
  patientId: string;
  specialty: string;
  reason: string;
  status: string;
  externalRef: string | null;
  endpointUrl?: string | null;
  lastAttemptAt?: string | null;
  lastAttemptStatus?: number | null;
  lastAttemptDetail?: string | null;
  mode?: string | null;
}

interface EsanjeevaniStatus {
  mode: string;
  configuredMode: string;
  urlConfigured: boolean;
  credentialsConfigured: boolean;
  defaultUrl: string | null;
  sandbox: boolean;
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
  const [referralPatient, setReferralPatient] = useState<PatientOption | null>(null);
  const [esanjeevaniStatus, setEsanjeevaniStatus] = useState<EsanjeevaniStatus | null>(null);

  async function createReferral() {
    try {
      await apiFetch('/telemedicine/esanjeevani', { method: 'POST', body: JSON.stringify(referral) });
      setReferral({ patientId: '', specialty: '', reason: '' });
      setReferralPatient(null);
      setNotice('eSanjeevani referral filed');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to file the referral');
    }
  }

  async function sendReferral(row: Referral) {
    setBusy(row.id);
    try {
      const result = await apiFetch<Referral>(`/telemedicine/esanjeevani/${row.id}/send`, { method: 'POST', body: '{}' });
      setNotice(result.lastAttemptDetail ? `eSanjeevani send: ${result.status} - ${result.lastAttemptDetail}` : `eSanjeevani send: ${result.status}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to send the referral');
    } finally {
      setBusy(null);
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
      const [consultRows, referralRows, statusRow] = await Promise.all([
        apiFetch<Consult[]>('/telemedicine/consults'),
        apiFetch<Referral[]>('/telemedicine/esanjeevani').catch(() => [] as Referral[]),
        apiFetch<EsanjeevaniStatus>('/telemedicine/esanjeevani/status').catch(() => null),
      ]);
      setConsults(Array.isArray(consultRows) ? consultRows : []);
      setReferrals(Array.isArray(referralRows) ? referralRows : []);
      setEsanjeevaniStatus(statusRow && typeof statusRow === 'object' && 'mode' in statusRow ? statusRow : null);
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
        title={t('Telemedicine')}
        description={t('Remote consultations and their state.')}
        actions={
          <Button variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Type')}</TableHead>
                <TableHead>{t('Mode')}</TableHead>
                <TableHead>{t('Scheduled')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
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
                            {t('Start')}
                          </Button>
                        ) : null}
                        {String(consult.status).toUpperCase() === 'IN_PROGRESS' ? (
                          <Button size="sm" variant="outline" disabled={busy === consult.id} onClick={() => void act(consult, 'complete')}>
                            {t('Complete')}
                          </Button>
                        ) : null}
                        {String(consult.status).toUpperCase() === 'SCHEDULED' ? (
                          <Button size="sm" variant="outline" disabled={busy === consult.id} onClick={() => void act(consult, 'cancel')}>
                            {t('Cancel')}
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
          <div style={{ display: 'flex', alignItems: 'center', gap: 10, flexWrap: 'wrap', marginBottom: 10 }}>
            <h2 style={{ margin: 0, fontSize: 16 }}>eSanjeevani referrals</h2>
            <Badge variant={esanjeevaniStatus?.mode === 'LIVE' ? 'success' : 'warning'}>
              {esanjeevaniStatus?.mode ?? 'SANDBOX'}
            </Badge>
            <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
              Endpoint configured: {esanjeevaniStatus?.urlConfigured ? 'yes' : 'no (sandbox simulates send)'} - credentials:{' '}
              {esanjeevaniStatus?.credentialsConfigured ? 'yes' : 'no'}
            </span>
          </div>
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
            <div style={{ width: 280 }}>
              <PatientPicker
                apiFetch={apiFetch}
                label={t('Patient')}
                value={referralPatient}
                onSelect={(patient) => {
                  setReferralPatient(patient);
                  setReferral({ ...referral, patientId: patient.id });
                }}
                onClear={() => {
                  setReferralPatient(null);
                  setReferral({ ...referral, patientId: '' });
                }}
              />
            </div>
            <div style={{ width: 200 }}>
              <Input label="Specialty" value={referral.specialty} onChange={(e) => setReferral({ ...referral, specialty: e.target.value })} />
            </div>
            <div style={{ flex: 1, minWidth: 240 }}>
              <Input label={t('Reason')} value={referral.reason} onChange={(e) => setReferral({ ...referral, reason: e.target.value })} />
            </div>
            <Can anyOf="esanjeevani:write:referral">
              <Button
                disabled={!referral.patientId || !referral.specialty || !referral.reason}
                onClick={() => void createReferral()}
              >
                {t('Refer')}
              </Button>
            </Can>
          </div>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>Specialty</TableHead>
                <TableHead>{t('Reason')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>{t('Mode')}</TableHead>
                <TableHead>External ref</TableHead>
                <TableHead>Last attempt</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {referrals.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={8}>{t('No referrals yet.')}</TableCell>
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
                  <TableCell>{row.mode ?? 'SANDBOX'}</TableCell>
                  <TableCell>{row.externalRef ?? '-'}</TableCell>
                  <TableCell>
                    {row.lastAttemptDetail ? (
                      <span style={{ fontSize: 12 }}>
                        {row.lastAttemptStatus ?? '-'} - {row.lastAttemptDetail}
                        {row.endpointUrl ? ` (${row.endpointUrl})` : ''}
                      </span>
                    ) : (
                      '-'
                    )}
                  </TableCell>
                  <TableCell>
                    {String(row.status).toUpperCase() === 'CREATED' ? (
                      <Can anyOf="esanjeevani:write:referral">
                        <Button size="sm" disabled={busy === row.id} onClick={() => void sendReferral(row)}>
                          {t('Send')}
                        </Button>
                      </Can>
                    ) : String(row.status).toUpperCase() !== 'COMPLETED' && String(row.status).toUpperCase() !== 'CANCELLED' ? (
                      <Can anyOf="esanjeevani:write:referral">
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
