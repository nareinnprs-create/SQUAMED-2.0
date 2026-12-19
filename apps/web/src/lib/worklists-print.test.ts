import { describe, expect, it } from 'vitest';
import {
  buildPaymentReceipt,
  buildThermalReceiptHtml,
  buildWorklistPrintHtml,
} from './worklists-print';
import type { WorklistItem } from './worklists';

describe('thermal receipt helpers', () => {
  it('builds an 80mm receipt and escapes user-controlled values', () => {
    const html = buildThermalReceiptHtml({
      title: 'City Hospital',
      subtitle: 'Payment receipt',
      meta: ['01 Jan 2026'],
      lines: [
        { label: 'Patient', value: '<script>alert(1)</script>' },
        { label: 'Amount paid', value: 'INR 500.00', bold: true },
      ],
      footer: 'Thank you',
      widthMm: 80,
    });
    expect(html).toContain('@page{size:80mm auto;margin:0;}');
    expect(html).toContain('width:80mm');
    expect(html).toContain('&lt;script&gt;alert(1)&lt;/script&gt;');
    expect(html).not.toContain('<script>alert(1)</script>');
    expect(html).toContain('class="line bold"');
  });

  it('builds a payment receipt payload with invoice, method and amount', () => {
    const receipt = buildPaymentReceipt({
      invoiceNumber: 'INV-2026-0001',
      patientName: 'Asha Rao',
      mrn: 'MRN-1001',
      amountInr: 1250,
      method: 'upi',
      reference: 'UPI-99',
      receivedAt: '2026-01-01T10:00:00Z',
    });
    expect(receipt.title).toBe('SQUAMED HOSPITAL');
    expect(receipt.lines.find((line) => line.label === 'Invoice')?.value).toBe('INV-2026-0001');
    expect(receipt.lines.find((line) => line.label === 'Method')?.value).toBe('UPI');
    expect(receipt.lines.find((line) => line.label === 'Reference')?.value).toBe('UPI-99');
    expect(receipt.lines.find((line) => line.label === 'Amount paid')?.bold).toBe(true);
  });

  it('builds a printable handover sheet with escaped rows', () => {
    const items: WorklistItem[] = [
      {
        id: '1',
        kind: 'billing',
        title: 'Asha Rao',
        patientName: 'Asha Rao',
        mrn: 'MRN-1001',
        reference: 'INV-1',
        status: 'unpaid',
        amountDueInr: 500,
      },
    ];
    const html = buildWorklistPrintHtml('Billing <counter>', items);
    expect(html).toContain('Billing &lt;counter&gt;');
    expect(html).toContain('Asha Rao');
    expect(html).toContain('MRN-1001');
    expect(html).toContain('INV-1');
  });
});
