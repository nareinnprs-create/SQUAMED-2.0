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
} from '@squamed/ui';
import { useApi } from '@/lib/use-api';

interface Bill {
  id: string;
  invoiceNumber: string;
  totalQar: number;
  amountDueQar: number;
  status: string;
  issuedAt?: string | null;
}

const money = (value: number) => `${Number(value ?? 0).toFixed(2)} QAR`;

export default function PortalBills() {
  const { apiFetch, isReady } = useApi();
  const [bills, setBills] = useState<Bill[]>([]);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      setBills((await apiFetch<Bill[]>('/portal/bills')) ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not load bills');
    }
  }, [apiFetch]);

  useEffect(() => {
    if (isReady) void load();
  }, [isReady, load]);

  async function pay(bill: Bill) {
    setBusyId(bill.id);
    setMessage(null);
    setError(null);
    try {
      await apiFetch(`/portal/bills/${bill.id}/pay`, { method: 'POST', body: '{}' });
      setMessage(`Paid ${money(bill.amountDueQar)} on invoice ${bill.invoiceNumber}.`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Payment failed');
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader title="Bills" description="What you owe, and paying it." />
      {error && <StatusIndicator tone="critical" label={error} />}
      {message && <StatusIndicator tone="success" label={message} />}
      <ContentPanel bordered>
        <Table>
          <TableHead>
            <TableRow>
              <TableHeader>Invoice</TableHeader>
              <TableHeader>Issued</TableHeader>
              <TableHeader>Total</TableHeader>
              <TableHeader>Due</TableHeader>
              <TableHeader>Status</TableHeader>
              <TableHeader />
            </TableRow>
          </TableHead>
          <TableBody>
            {bills.length === 0 && (
              <TableRow>
                <TableCell colSpan={6}>No bills.</TableCell>
              </TableRow>
            )}
            {bills.map((b) => (
              <TableRow key={b.id}>
                <TableCell>{b.invoiceNumber}</TableCell>
                <TableCell>{b.issuedAt ? new Date(b.issuedAt).toLocaleDateString() : '—'}</TableCell>
                <TableCell>{money(b.totalQar)}</TableCell>
                <TableCell>{money(b.amountDueQar)}</TableCell>
                <TableCell>{b.status}</TableCell>
                <TableCell>
                  {Number(b.amountDueQar) > 0 && (
                    <Button disabled={busyId === b.id} onClick={() => void pay(b)}>
                      {busyId === b.id ? 'Paying…' : 'Pay'}
                    </Button>
                  )}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>
    </div>
  );
}
