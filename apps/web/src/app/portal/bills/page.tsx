'use client';

import { useCallback, useEffect, useState } from 'react';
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
import { formatInr, formatIndianDate } from '@/lib/format-inr';
import { humanizeStatus } from '../portal-display';

interface Bill {
  id: string;
  invoiceNumber: string;
  totalInr: number;
  amountDueInr: number;
  status: string;
  issuedAt?: string | null;
}
interface PaymentRow {
  id: string;
  invoiceNumber: string;
  amountInr: number;
  method: string;
  reference: string | null;
  status: string;
  receivedAt: string | null;
}

const money = formatInr;

export default function PortalBills() {
  const { t } = useI18n();
  const { apiFetch, isReady } = useApi();
  const [bills, setBills] = useState<Bill[]>([]);
  const [payments, setPayments] = useState<PaymentRow[]>([]);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    try {
      setLoading(true);
      const [billRows, paymentRows] = await Promise.all([
        apiFetch<Bill[]>('/portal/bills'),
        apiFetch<PaymentRow[]>('/portal/payments').catch(() => []),
      ]);
      setBills(billRows ?? []);
      setPayments(paymentRows ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load bills'));
    } finally {
      setLoading(false);
    }
  }, [apiFetch, t]);

  useEffect(() => {
    if (isReady) void load();
  }, [isReady, load]);

  async function pay(bill: Bill) {
    setBusyId(bill.id);
    setMessage(null);
    setError(null);
    try {
      await apiFetch(`/portal/bills/${bill.id}/pay`, { method: 'POST', body: '{}' });
      setMessage(`${t('Paid')} ${money(bill.amountDueInr)} ${t('on invoice')} ${bill.invoiceNumber}.`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Payment failed'));
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader title={t('Bills')} description={t('What you owe, and paying it.')} />
      {error && <StatusIndicator tone="critical" label={error} />}
      {message && <StatusIndicator tone="success" label={message} />}
      {loading && <StatusIndicator tone="information" label={t('Loading...')} />}
      <ContentPanel bordered>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('Invoice')}</TableHead>
              <TableHead>{t('Issued')}</TableHead>
              <TableHead>{t('Total')}</TableHead>
              <TableHead>{t('Due')}</TableHead>
              <TableHead>{t('Status')}</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {!loading && bills.length === 0 && (
              <TableRow>
                <TableCell colSpan={6}>{t('No bills.')}</TableCell>
              </TableRow>
            )}
            {bills.map((b) => (
              <TableRow key={b.id}>
                <TableCell>{b.invoiceNumber}</TableCell>
                <TableCell>{b.issuedAt ? formatIndianDate(b.issuedAt) : '—'}</TableCell>
                <TableCell>{money(b.totalInr)}</TableCell>
                <TableCell>{money(b.amountDueInr)}</TableCell>
                <TableCell>{t(humanizeStatus(b.status))}</TableCell>
                <TableCell>
                  {Number(b.amountDueInr) > 0 && (
                    <Button disabled={busyId === b.id} onClick={() => void pay(b)}>
                      {busyId === b.id ? t('Paying…') : t('Pay')}
                    </Button>
                  )}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>
      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>{t('Payment history')}</h2>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('Invoice')}</TableHead>
              <TableHead>{t('Received')}</TableHead>
              <TableHead>{t('Amount')}</TableHead>
              <TableHead>{t('Method')}</TableHead>
              <TableHead>{t('Reference')}</TableHead>
              <TableHead>{t('Status')}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {!loading && payments.length === 0 && (
              <TableRow>
                <TableCell colSpan={6}>{t('No payments yet.')}</TableCell>
              </TableRow>
            )}
            {payments.map((p) => (
              <TableRow key={p.id}>
                <TableCell>{p.invoiceNumber}</TableCell>
                <TableCell>{p.receivedAt ? new Date(p.receivedAt).toLocaleString() : '-'}</TableCell>
                <TableCell>{money(p.amountInr)}</TableCell>
                <TableCell>{t(humanizeStatus(p.method))}</TableCell>
                <TableCell>{p.reference ?? '-'}</TableCell>
                <TableCell>{t(humanizeStatus(p.status))}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>
    </div>
  );
}
