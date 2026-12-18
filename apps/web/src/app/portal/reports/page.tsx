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

interface Report {
  kind: string;
  orderNumber: string;
  orderStatus: string;
  reportStatus?: string | null;
  reportVersion?: number | null;
}

export default function PortalReports() {
  const { t } = useI18n();
  const { apiFetch, isReady } = useApi();
  const [reports, setReports] = useState<Report[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isReady) return;
    void (async () => {
      try {
        setReports((await apiFetch<Report[]>('/portal/reports')) ?? []);
        setError(null);
      } catch (e) {
        setError(e instanceof Error ? e.message : t('Could not load results'));
      }
    })();
  }, [apiFetch, isReady, t]);

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader title={t('Results')} description={t('Laboratory and imaging reports released to you.')} />
      {error && <StatusIndicator tone="critical" label={error} />}
      <ContentPanel bordered>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('Kind')}</TableHead>
              <TableHead>{t('Order')}</TableHead>
              <TableHead>{t('Order status')}</TableHead>
              <TableHead>{t('Report')}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {reports.length === 0 && (
              <TableRow>
                <TableCell colSpan={4}>{t('No results released yet.')}</TableCell>
              </TableRow>
            )}
            {reports.map((r) => (
              <TableRow key={`${r.kind}-${r.orderNumber}`}>
                <TableCell>{r.kind}</TableCell>
                <TableCell>{r.orderNumber}</TableCell>
                <TableCell>{r.orderStatus}</TableCell>
                <TableCell>{r.reportStatus ? `${r.reportStatus} (v${r.reportVersion ?? 1})` : t('Pending')}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>
    </div>
  );
}
