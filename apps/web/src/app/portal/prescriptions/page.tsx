'use client';

import { useEffect, useState } from 'react';
import {
  Button,
  ContentPanel,
  PageHeader,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  useI18n,
} from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { humanizeStatus } from '../portal-display';

interface Prescription {
  id?: string | null;
  drugName: string;
  dose?: string | null;
  frequency?: string | null;
  route?: string | null;
  status: string;
  createdAt?: string | null;
}

export default function PortalPrescriptions() {
  const { t } = useI18n();
  const { apiFetch, isReady } = useApi();
  const [rows, setRows] = useState<Prescription[]>([]);
  const [requests, setRequests] = useState<Array<{ id: string; requestType: string; details: string | null; status: string }>>([]);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = async () => {
    try {
      setLoading(true);
      const [prescriptions, serviceRequests] = await Promise.all([
        apiFetch<Prescription[]>('/portal/prescriptions'),
        apiFetch<Array<{ id: string; requestType: string; details: string | null; status: string }>>('/portal/service-requests').catch(() => []),
      ]);
      setRows(prescriptions ?? []);
      setRequests(serviceRequests ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load prescriptions'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (!isReady) return;
    void load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [apiFetch, isReady, t]);

  async function requestRefill(id: string) {
    setBusyId(id);
    setMessage(null);
    setError(null);
    try {
      await apiFetch(`/portal/prescriptions/${id}/refill`, { method: 'POST', body: '{}' });
      setMessage(t('Refill requested. The pharmacy will review it.'));
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not request a refill'));
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader title={t('Prescriptions')} description={t('What has been prescribed for you, and its state.')} />
      {error && <StatusIndicator tone="critical" label={error} />}
      {message && <StatusIndicator tone="success" label={message} />}
      {loading && <StatusIndicator tone="information" label={t('Loading...')} />}
      <ContentPanel bordered>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('Medicine')}</TableHead>
              <TableHead>{t('Dose')}</TableHead>
              <TableHead>{t('Frequency')}</TableHead>
              <TableHead>{t('Route')}</TableHead>
              <TableHead>{t('Status')}</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {!loading && rows.length === 0 && (
              <TableRow>
                <TableCell colSpan={6}>{t('No prescriptions on record.')}</TableCell>
              </TableRow>
            )}
            {rows.map((p) => (
              <TableRow key={p.id ?? `${p.drugName}-${p.createdAt}`}>
                <TableCell>{p.drugName}</TableCell>
                <TableCell>{p.dose ?? '-'}</TableCell>
                <TableCell>{p.frequency ?? '-'}</TableCell>
                <TableCell>{p.route ?? '-'}</TableCell>
                <TableCell>{t(humanizeStatus(p.status))}</TableCell>
                <TableCell>
                  {p.id && (
                    <Button size="sm" variant="outline" disabled={busyId === p.id} onClick={() => void requestRefill(p.id as string)}>
                      {busyId === p.id ? t('Requesting.') : t('Request refill')}
                    </Button>
                  )}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>
      {requests.length > 0 && (
        <ContentPanel bordered>
          <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>{t('Your requests')}</h2>
          <div style={{ display: 'grid', gap: 8 }}>
            {requests.map((r) => (
              <div key={r.id} style={{ fontSize: 13, display: 'flex', justifyContent: 'space-between', gap: 12, flexWrap: 'wrap' }}>
                <span>{r.details ?? t(humanizeStatus(r.requestType))}</span>
                <span>{t(humanizeStatus(r.status))}</span>
              </div>
            ))}
          </div>
        </ContentPanel>
      )}
    </div>
  );
}
