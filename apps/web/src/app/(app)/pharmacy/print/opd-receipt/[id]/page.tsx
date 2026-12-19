'use client';

import { useEffect, useState } from 'react';
import { useParams } from 'next/navigation';
import { useApi } from '@/lib/use-api';
import { formatInr, formatIndianDateTime } from '@/lib/format-inr';

interface SaleLine {
  id: string;
  drugName: string;
  batchNumber: string | null;
  expiryDate: string | null;
  schedule: string;
  quantity: number;
  unitPrice: number;
  gstRate: number;
  taxAmount: number;
  lineTotal: number;
}

interface Sale {
  id: string;
  receiptNumber: string;
  counterName: string;
  patientName: string | null;
  phone: string | null;
  prescriptionNumber: string | null;
  prescriberName: string | null;
  saleType: string;
  subtotal: number;
  discount: number;
  taxAmount: number;
  totalAmount: number;
  paymentMethod: string;
  paidAmount: number;
  changeAmount: number;
  status: string;
  createdAt: string | null;
  lines: SaleLine[];
}

export default function OpdReceiptPrintPage() {
  const params = useParams<{ id: string }>();
  const id = params?.id;
  const { apiFetch, isReady } = useApi();
  const [sale, setSale] = useState<Sale | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isReady || !id) return;
    void apiFetch<Sale>(`/pharmacy/opd-sales/${encodeURIComponent(id)}`)
      .then((data) => {
        setSale(data);
        setError(null);
      })
      .catch((e) => setError(e instanceof Error ? e.message : 'Failed to load receipt'));
  }, [apiFetch, id, isReady]);

  return (
    <div style={{ padding: 16, background: '#fff', color: '#000', fontFamily: 'ui-monospace, SFMono-Regular, Menlo, monospace' }}>
      <style>{`
        @media print {
          @page { size: 80mm auto; margin: 3mm; }
          body * { visibility: hidden; }
          .thermal-receipt, .thermal-receipt * { visibility: visible; }
          .thermal-receipt { position: absolute; left: 0; top: 0; width: 74mm; }
          .no-print { display: none !important; }
        }
      `}</style>
      <div className="no-print" style={{ marginBottom: 12 }}>
        <button type="button" onClick={() => window.print()} style={{ padding: '8px 14px', cursor: 'pointer' }}>
          Print thermal receipt
        </button>
      </div>
      {error ? <div style={{ color: 'crimson' }}>{error}</div> : null}
      {!sale && !error ? <div>Loading receipt...</div> : null}
      {sale ? (
        <div className="thermal-receipt" style={{ width: 300, fontSize: 12, lineHeight: 1.45 }}>
          <div style={{ textAlign: 'center', fontWeight: 700, fontSize: 14 }}>SQUAMED HOSPITAL PHARMACY</div>
          <div style={{ textAlign: 'center' }}>OPD Pharmacy Tax Invoice / Receipt</div>
          <hr />
          <div>Receipt: {sale.receiptNumber}</div>
          <div>Date: {formatIndianDateTime(sale.createdAt)}</div>
          <div>Counter: {sale.counterName}</div>
          <div>Patient: {sale.patientName ?? '-'}</div>
          {sale.phone ? <div>Phone: {sale.phone}</div> : null}
          <div>Type: {sale.saleType}</div>
          {sale.prescriptionNumber ? <div>Rx No: {sale.prescriptionNumber}</div> : null}
          {sale.prescriberName ? <div>Prescriber: {sale.prescriberName}</div> : null}
          <hr />
          {sale.lines.map((line) => (
            <div key={line.id} style={{ marginBottom: 4 }}>
              <div style={{ fontWeight: 600 }}>{line.drugName}</div>
              <div>
                {line.batchNumber ?? '-'} / Exp {line.expiryDate ?? '-'} / Sch {line.schedule}
              </div>
              <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                <span>
                  {line.quantity} x {formatInr(line.unitPrice)} (GST {line.gstRate}%)
                </span>
                <span>{formatInr(line.lineTotal)}</span>
              </div>
            </div>
          ))}
          <hr />
          <div style={{ display: 'flex', justifyContent: 'space-between' }}>
            <span>Subtotal</span>
            <span>{formatInr(sale.subtotal)}</span>
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between' }}>
            <span>Discount</span>
            <span>{formatInr(sale.discount)}</span>
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between' }}>
            <span>GST</span>
            <span>{formatInr(sale.taxAmount)}</span>
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between', fontWeight: 700, fontSize: 14 }}>
            <span>TOTAL</span>
            <span>{formatInr(sale.totalAmount)}</span>
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between' }}>
            <span>{sale.paymentMethod}</span>
            <span>{formatInr(sale.paidAmount)}</span>
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between' }}>
            <span>Change</span>
            <span>{formatInr(sale.changeAmount)}</span>
          </div>
          <hr />
          <div>Status: {sale.status}</div>
          <div style={{ textAlign: 'center', marginTop: 8 }}>Thank you. Get well soon.</div>
          <div style={{ textAlign: 'center', fontSize: 10 }}>Keep prescription medicines away from children. Schedule H/H1/X sale as per Drugs and Cosmetics Rules.</div>
        </div>
      ) : null}
    </div>
  );
}
