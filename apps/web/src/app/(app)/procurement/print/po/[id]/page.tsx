'use client';

import { useEffect, useState } from 'react';
import { useParams } from 'next/navigation';
import { useApi } from '@/lib/use-api';
import { formatInr, formatIndianDateTime } from '@/lib/format-inr';

interface PoLine {
  itemCode: string;
  itemName: string;
  quantity: number;
  unitPriceInr: number;
  drugId: string | null;
}

interface PurchaseOrder {
  id: string;
  number: string;
  vendorName: string | null;
  status: string;
  totalInr: number;
  issuedAt: string | null;
  lines: PoLine[];
}

export default function PurchaseOrderPrintPage() {
  const params = useParams<{ id: string }>();
  const id = params?.id;
  const { apiFetch, isReady } = useApi();
  const [order, setOrder] = useState<PurchaseOrder | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isReady || !id) return;
    void apiFetch<PurchaseOrder>(`/ops/procurement/orders/${encodeURIComponent(id)}`)
      .then((data) => {
        setOrder(data);
        setError(null);
      })
      .catch((e) => setError(e instanceof Error ? e.message : 'Failed to load purchase order'));
  }, [apiFetch, id, isReady]);

  return (
    <div style={{ padding: 16, background: '#fff', color: '#000' }}>
      <style>{`
        @media print {
          .no-print { display: none !important; }
          body * { visibility: hidden; }
          .print-area, .print-area * { visibility: visible; }
          .print-area { position: absolute; left: 0; top: 0; width: 100%; }
        }
      `}</style>
      <div className="no-print" style={{ marginBottom: 12 }}>
        <button type="button" onClick={() => window.print()} style={{ padding: '8px 14px', cursor: 'pointer' }}>
          Print purchase order
        </button>
      </div>
      {error ? <div style={{ color: 'crimson' }}>{error}</div> : null}
      {!order && !error ? <div>Loading purchase order...</div> : null}
      {order ? (
        <div className="print-area">
          <h2 style={{ margin: '0 0 4px' }}>Purchase Order {order.number}</h2>
          <div style={{ fontSize: 13, marginBottom: 12 }}>
            Date: {formatIndianDateTime(order.issuedAt)} | Vendor: {order.vendorName ?? 'Unassigned'} | Status: {order.status}
          </div>
          <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: 13 }}>
            <thead>
              <tr>
                {['#', 'Item code', 'Item name', 'Qty', 'Unit price', 'Line total'].map((h) => (
                  <th key={h} style={{ border: '1px solid #444', padding: 6, textAlign: 'left' }}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {order.lines.map((line, index) => (
                <tr key={`${line.itemCode}-${index}`}>
                  <td style={{ border: '1px solid #444', padding: 6 }}>{index + 1}</td>
                  <td style={{ border: '1px solid #444', padding: 6 }}>{line.itemCode}</td>
                  <td style={{ border: '1px solid #444', padding: 6 }}>{line.itemName}</td>
                  <td style={{ border: '1px solid #444', padding: 6 }}>{line.quantity}</td>
                  <td style={{ border: '1px solid #444', padding: 6 }}>{formatInr(line.unitPriceInr)}</td>
                  <td style={{ border: '1px solid #444', padding: 6 }}>{formatInr(Number(line.unitPriceInr) * Number(line.quantity))}</td>
                </tr>
              ))}
            </tbody>
            <tfoot>
              <tr>
                <td colSpan={5} style={{ border: '1px solid #444', padding: 6, textAlign: 'right', fontWeight: 700 }}>Total</td>
                <td style={{ border: '1px solid #444', padding: 6, fontWeight: 700 }}>{formatInr(order.totalInr)}</td>
              </tr>
            </tfoot>
          </table>
          <div style={{ marginTop: 24, fontSize: 12 }}>Authorised signatory / Purchase Officer</div>
        </div>
      ) : null}
    </div>
  );
}
