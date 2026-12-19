'use client';

import { useState } from 'react';
import { Button, Input, Select, Stack, StatusIndicator } from '@squamed/ui';
import type { ApiFetch } from '@/components/pickers/types';
import type { WorklistItem } from '@/lib/worklists';
import { buildPaymentReceipt, printThermalReceipt, type ThermalReceipt } from '@/lib/worklists-print';

const PAYMENT_METHODS = ['cash', 'card', 'upi', 'rupay', 'neft', 'cheque', 'dd', 'wallet', 'credit', 'insurance'];

interface PaymentResult {
  id?: string;
  amountInr?: number;
  method?: string;
  reference?: string | null;
  receivedAt?: string | null;
}

/** High-volume counter payment form with automatic 80 mm thermal receipt printing. */
export function BillingPaymentForm({
  apiFetch,
  item,
  onPaid,
}: {
  apiFetch: ApiFetch;
  item: WorklistItem;
  onPaid?: () => void;
}) {
  const initialDue = item.amountDueInr != null && Number(item.amountDueInr) > 0 ? String(item.amountDueInr) : '';
  const [amount, setAmount] = useState(initialDue);
  const [method, setMethod] = useState('cash');
  const [reference, setReference] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [lastReceipt, setLastReceipt] = useState<ThermalReceipt | null>(null);

  async function submit() {
    const value = Number(amount);
    if (!Number.isFinite(value) || value <= 0) {
      setError('Enter a payment amount greater than zero.');
      return;
    }
    setSubmitting(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<PaymentResult>(`/billing/invoices/${item.id}/payments`, {
        method: 'POST',
        body: JSON.stringify({
          method,
          amountInr: value,
          reference: reference.trim() || undefined,
        }),
      });
      const receipt = buildPaymentReceipt({
        invoiceNumber: item.reference ?? item.id,
        patientName: item.patientName ?? item.title,
        mrn: item.mrn,
        amountInr: result?.amountInr ?? value,
        method: result?.method ?? method,
        reference: result?.reference ?? (reference.trim() || null),
        receivedAt: result?.receivedAt ?? new Date().toISOString(),
      });
      setLastReceipt(receipt);
      printThermalReceipt(receipt);
      setNotice(`Payment of ${value.toFixed(2)} recorded for ${item.reference ?? item.id}.`);
      setAmount('');
      setReference('');
      onPaid?.();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record the payment');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <Stack gap={10}>
      <div>
        <strong style={{ fontSize: 14 }}>Collect payment</strong>
        <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
          {item.patientName ?? item.title} | {item.reference ?? item.id}
          {item.amountDueInr != null ? ` | due ${Number(item.amountDueInr).toFixed(2)}` : ''}
        </div>
      </div>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 10 }}>
        <Input label="Amount (INR)" value={amount} onChange={(e) => setAmount(e.target.value)} inputMode="decimal" />
        <Select label="Payment method" value={method} onChange={(e) => setMethod(e.target.value)}>
          {PAYMENT_METHODS.map((entry) => (
            <option key={entry} value={entry}>
              {entry.toUpperCase()}
            </option>
          ))}
        </Select>
      </div>
      <Input
        label="Reference / UTR"
        value={reference}
        onChange={(e) => setReference(e.target.value)}
        placeholder="Optional card/UPI reference"
      />
      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
        <Button loading={submitting} onClick={() => void submit()}>
          Record payment and print receipt
        </Button>
        {lastReceipt ? (
          <Button variant="outline" onClick={() => printThermalReceipt(lastReceipt)}>
            Reprint receipt
          </Button>
        ) : null}
      </div>
    </Stack>
  );
}
