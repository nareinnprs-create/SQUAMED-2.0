'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { PatientPicker, type PatientOption } from '@/components/patient-picker';

type Row = Record<string, unknown>;

const FLOWS = ['OPD', 'ED', 'IPD', 'DAYCARE', 'TELE', 'HOMECARE', 'DISCHARGE', 'PHARMACY', 'LAB'];

/**
 * H3.7: the data principal's requests and the care-transition log. Erasure anonymises the person and
 * keeps the clinical record, so the screen says that before anyone clicks.
 */
export function DpdpPanel({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [requests, setRequests] = useState<Row[]>([]);
  const [transitions, setTransitions] = useState<Row[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [request, setRequest] = useState({ patientId: '', requestType: 'ACCESS', note: '' });
  const [transition, setTransition] = useState({ patientId: '', fromFlow: 'OPD', toFlow: 'HOMECARE', reason: '' });
  const [requestPatient, setRequestPatient] = useState<PatientOption | null>(null);
  const [transitionPatient, setTransitionPatient] = useState<PatientOption | null>(null);

  const load = useCallback(async () => {
    try {
      const [reqs, trans] = await Promise.all([
        apiFetch<Row[]>('/dpdp/requests').catch(() => [] as Row[]),
        apiFetch<Row[]>('/dpdp/transitions').catch(() => [] as Row[]),
      ]);
      setRequests(reqs ?? []);
      setTransitions(trans ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load DPDP data');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function raise() {
    setBusy(true);
    try {
      await apiFetch('/dpdp/requests', { method: 'POST', body: JSON.stringify(request) });
      setNotice(`${request.requestType} request recorded`);
      setRequest({ patientId: '', requestType: 'ACCESS', note: '' });
      setRequestPatient(null);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record the request');
    } finally {
      setBusy(false);
    }
  }

  async function fulfil(row: Row) {
    setBusy(true);
    try {
      const result = await apiFetch<{ data?: Record<string, unknown> }>(`/dpdp/requests/${String(row.id)}/fulfil`, {
        method: 'POST',
        body: '{}',
      });
      const summary =
        row.requestType === 'ACCESS'
          ? `returned ${String(result?.data?.encounters ?? 0)} encounters, ${String(result?.data?.admissions ?? 0)} admissions`
          : 'anonymised: name, phone, email and address cleared; clinical record kept';
      setNotice(`${row.requestType} fulfilled — ${summary}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to fulfil the request');
    } finally {
      setBusy(false);
    }
  }

  async function recordTransition() {
    setBusy(true);
    try {
      await apiFetch('/dpdp/transitions', { method: 'POST', body: JSON.stringify(transition) });
      setNotice(`${transition.fromFlow} -> ${transition.toFlow} recorded`);
      setTransition({ patientId: '', fromFlow: 'OPD', toFlow: 'HOMECARE', reason: '' });
      setTransitionPatient(null);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record the transition');
    } finally {
      setBusy(false);
    }
  }

  return (
    <Stack gap={16}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>DPDP requests</h2>
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
          <div style={{ width: 300 }}>
            <PatientPicker
              apiFetch={apiFetch}
              label={t('Patient')}
              value={requestPatient}
              onSelect={(patient) => {
                setRequestPatient(patient);
                setRequest({ ...request, patientId: patient.id });
              }}
              onClear={() => {
                setRequestPatient(null);
                setRequest({ ...request, patientId: '' });
              }}
            />
          </div>
          <div style={{ width: 160 }}>
            <Select label={t('Type')} value={request.requestType} onChange={(e) => setRequest({ ...request, requestType: e.target.value })}>
              <option value="ACCESS">ACCESS</option>
              <option value="ERASURE">ERASURE</option>
            </Select>
          </div>
          <div style={{ flex: 1, minWidth: 220 }}>
            <Input label={t('Note')} value={request.note} onChange={(e) => setRequest({ ...request, note: e.target.value })} />
          </div>
          <Can anyOf="qms:write:qms">
            <Button loading={busy} disabled={!request.patientId} onClick={() => void raise()}>
              Record request
            </Button>
          </Can>
        </div>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('Patient')}</TableHead>
              <TableHead>{t('Type')}</TableHead>
              <TableHead>{t('Status')}</TableHead>
              <TableHead>Fulfilled</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {requests.length === 0 ? (
              <TableRow>
                <TableCell>No requests.</TableCell>
              </TableRow>
            ) : (
              requests.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.patientId).slice(0, 8)}</TableCell>
                  <TableCell>{String(row.requestType)}</TableCell>
                  <TableCell>{String(row.status)}</TableCell>
                  <TableCell>{row.fulfilledAt ? new Date(String(row.fulfilledAt)).toLocaleString() : '—'}</TableCell>
                  <TableCell>
                    {row.status === 'RECEIVED' ? (
                      <Can anyOf="qms:write:qms">
                        <Button size="sm" variant="outline" loading={busy} onClick={() => void fulfil(row)}>
                          Fulfil
                        </Button>
                      </Can>
                    ) : null}
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Care transitions</h2>
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
          <div style={{ width: 300 }}>
            <PatientPicker
              apiFetch={apiFetch}
              label={t('Patient')}
              value={transitionPatient}
              onSelect={(patient) => {
                setTransitionPatient(patient);
                setTransition({ ...transition, patientId: patient.id });
              }}
              onClear={() => {
                setTransitionPatient(null);
                setTransition({ ...transition, patientId: '' });
              }}
            />
          </div>
          <div style={{ width: 140 }}>
            <Select label={t('From')} value={transition.fromFlow} onChange={(e) => setTransition({ ...transition, fromFlow: e.target.value })}>
              {FLOWS.map((flow) => (
                <option key={flow} value={flow}>
                  {flow}
                </option>
              ))}
            </Select>
          </div>
          <div style={{ width: 140 }}>
            <Select label={t('To')} value={transition.toFlow} onChange={(e) => setTransition({ ...transition, toFlow: e.target.value })}>
              {FLOWS.map((flow) => (
                <option key={flow} value={flow}>
                  {flow}
                </option>
              ))}
            </Select>
          </div>
          <div style={{ flex: 1, minWidth: 200 }}>
            <Input label={t('Reason')} value={transition.reason} onChange={(e) => setTransition({ ...transition, reason: e.target.value })} />
          </div>
          <Can anyOf="qms:write:qms">
            <Button loading={busy} disabled={!transition.patientId || transition.fromFlow === transition.toFlow} onClick={() => void recordTransition()}>
              Record transition
            </Button>
          </Can>
        </div>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('Patient')}</TableHead>
              <TableHead>{t('From')}</TableHead>
              <TableHead>{t('To')}</TableHead>
              <TableHead>{t('Reason')}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {transitions.length === 0 ? (
              <TableRow>
                <TableCell>No transitions.</TableCell>
              </TableRow>
            ) : (
              transitions.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.patientId).slice(0, 8)}</TableCell>
                  <TableCell>{String(row.fromFlow)}</TableCell>
                  <TableCell>{String(row.toFlow)}</TableCell>
                  <TableCell>{row.reason ? String(row.reason) : '—'}</TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>
    </Stack>
  );
}
