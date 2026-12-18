'use client';

import { useEffect, useState } from 'react';
import {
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
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isReady) return;
    void (async () => {
      try {
        setRows((await apiFetch<Prescription[]>('/portal/prescriptions')) ?? []);
        setError(null);
      } catch (e) {
        setError(e instanceof Error ? e.message : t('Could not load prescriptions'));
      }
    })();
  }, [apiFetch, isReady, t]);

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader title={t('Prescriptions')} description={t('What has been prescribed for you, and its state.')} />
      {error && <StatusIndicator tone="critical" label={error} />}
      <ContentPanel bordered>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('Medicine')}</TableHead>
              <TableHead>{t('Dose')}</TableHead>
              <TableHead>{t('Frequency')}</TableHead>
              <TableHead>{t('Route')}</TableHead>
              <TableHead>{t('Status')}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {rows.length === 0 && (
              <TableRow>
                <TableCell colSpan={5}>{t('No prescriptions on record.')}</TableCell>
              </TableRow>
            )}
            {rows.map((p) => (
              <TableRow key={p.id ?? `${p.drugName}-${p.createdAt}`}>
                <TableCell>{p.drugName}</TableCell>
                <TableCell>{p.dose ?? '—'}</TableCell>
                <TableCell>{p.frequency ?? '—'}</TableCell>
                <TableCell>{p.route ?? '—'}</TableCell>
                <TableCell>{p.status}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>
    </div>
  );
}
