'use client';

import { useState } from 'react';
import { Button, Input, Stack, StatusIndicator } from '@squamed/ui';
import { formatInr } from '@/lib/format-inr';
import { printThermalReceipt } from '@/lib/worklists-print';

export interface SplitPaymentBillSummary {
  id?: string | null;
  patientId?: string | null;
  visitRef?: string | null;
  grossInr?: number | string | null;
  discountInr?: number | string | null;
  netInr: number | string;
  status?: string | null;
}

export interface SplitPaymentDraft {
  billId: string | null;
  cashInr: number;
  upiInr: number;
  cardInr: number;
  totalPaidInr: number;
}

function amount(value: string): number {
  const parsed = Number(value);
  return Number.isFinite(parsed) && parsed > 0 ? parsed : 0;
}

/** Counter split-payment capture (cash + UPI + card) with auto-total, balance due and thermal receipt. */
export function SplitPaymentPanel({
  bill,
  alreadyPaidInr = 0,
  busy = false,
  error,
  notice,
  onSubmit,
  onPrintReceipt,
}: {
  bill: SplitPaymentBillSummary | null;
  alreadyPaidInr?: number;
  busy?: boolean;
  error?: string | null;
  notice?: string | null;
  onSubmit?: (draft: SplitPaymentDraft) => void | Promise<void>;
  onPrintReceipt?: (draft: SplitPaymentDraft) => void;
}) {
  const [cash, setCash] = useState('');
  const [upi, setUpi] = useState('');
  const [card, setCard] = useState('');

  const cashInr = amount(cash);
  const upiInr = amount(upi);
  const cardInr = amount(card);
  const totalPaidInr = cashInr + upiInr + cardInr;
  const netInr = bill ? Number(bill.netInr) || 0 : 0;
  const balanceDueInr = netInr - alreadyPaidInr - totalPaidInr;
  const draft: SplitPaymentDraft = {
    billId: bill?.id ?? null,
    cashInr,
    upiInr,
    cardInr,
    totalPaidInr,
  };

  function printReceipt() {
    if (!bill) return;
    if (onPrintReceipt) {
      onPrintReceipt(draft);
      return;
    }
    printThermalReceipt({
      title: 'SQUAMED HOSPITAL',
      subtitle: 'Split payment receipt',
      meta: [bill.visitRef || bill.id || 'Counter bill', new Date().toLocaleString('en-IN')],
      lines: [
        { label: 'Bill', value: bill.visitRef || bill.id || '-' },
        { label: 'Net bill', value: formatInr(netInr) },
        { label: 'Cash', value: formatInr(cashInr) },
        { label: 'UPI', value: formatInr(upiInr) },
        { label: 'Card', value: formatInr(cardInr) },
        { label: 'Total paid', value: formatInr(totalPaidInr), bold: true },
        { label: 'Balance due', value: formatInr(balanceDueInr) },
      ],
      footer: 'Thank you. Retain this receipt for your records.',
      widthMm: 80,
    });
  }

  return (
    <Stack gap={10}>
      <div>
        <h2 style={{ margin: '0 0 6px', fontSize: 16 }}>Bill summary</h2>
        {bill ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 10 }}>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Bill reference</div>
              <div>{bill.visitRef || bill.id || '-'}</div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Net bill</div>
              <div>{formatInr(netInr)}</div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Already paid</div>
              <div>{formatInr(alreadyPaidInr)}</div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Bill status</div>
              <div>{bill.status ?? '-'}</div>
            </div>
          </div>
        ) : (
          <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Select a bill to record a split payment.</div>
        )}
      </div>

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 10 }}>
        <Input label="Cash (INR)" value={cash} inputMode="decimal" onChange={(e) => setCash(e.target.value)} />
        <Input label="UPI (INR)" value={upi} inputMode="decimal" onChange={(e) => setUpi(e.target.value)} />
        <Input label="Card (INR)" value={card} inputMode="decimal" onChange={(e) => setCard(e.target.value)} />
      </div>

      <div style={{ display: 'flex', gap: 24, flexWrap: 'wrap', fontSize: 14 }}>
        <div>
          <span style={{ color: 'var(--sq-fg-muted)' }}>Total paid: </span>
          <strong>{formatInr(totalPaidInr)}</strong>
        </div>
        <div>
          <span style={{ color: 'var(--sq-fg-muted)' }}>Balance due: </span>
          <strong>{formatInr(balanceDueInr)}</strong>
        </div>
      </div>

      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
        <Button disabled={busy || !bill || totalPaidInr <= 0} onClick={() => void onSubmit?.(draft)}>
          Record split payment
        </Button>
        <Button variant="outline" disabled={!bill} onClick={printReceipt}>
          Print receipt
        </Button>
      </div>
    </Stack>
  );
}
