'use client';

import { useEffect, useState } from 'react';
import { useParams } from 'next/navigation';
import { useApi } from '@/lib/use-api';
import { formatInr, formatIndianDateTime } from '@/lib/format-inr';

interface GrnLine {
  itemCode: string;
  itemName: string | null;
  quantity: number;
  batchNumber: string | null;
  expiryDate: string | null;
  unitPrice: number | null;
}

interface GoodsReceipt {
  id: string;
  number: string;
  poNumber: string | null;
  notes: string | null;
  receivedAt: string | null;
  lines: GrnLine[];
}

export default function GrnPrintPage() {
  const params = useParams<{ id: string }>();
  const id = params?.id;
  const { apiFetch, isReady } = useApi();
  const [receipt, setReceipt] = useState<GoodsReceipt | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isReady || !id) return;
    void apiFetch<GoodsReceipt>(`/ops/procurement/receipts/${encodeURIComponent(id)}`)
      .then((data) => {
        setReceipt(data);
        setError(null);
      })
      .catch((e) => setError(e instanceof Error ? e.message : 'Failed to load goods receipt'));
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
          Print GRN
        </button>
      </div>
      {error ? <div style={{ color: 'crimson' }}>{error}</div> : null}
      {!receipt && !error ? <div>Loading goods receipt...</div> : null}
      {receipt ? (
        <div className="print-area">
          <h2 style={{ margin: '0 0 4px' }}>Goods Receipt Note {receipt.number}</h2>
          <div style={{ fontSize: 13, marginBottom: 12 }}>
            Date: {formatIndianDateTime(receipt.receivedAt)} | PO: {receipt.poNumber ?? '-'} | Notes: {receipt.notes ?? '-'}
          </div>
          <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: 13 }}>
            <thead>
              <tr>
                {['#', 'Item code', 'Item name', 'Qty received', 'Batch', 'Expiry', 'Unit price'].map((h) => (
                  <th key={h} style={{ border: '1px solid #444', padding: 6, textAlign: 'left' }}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {receipt.lines.map((line, index) => (
                <tr key={`${line.itemCode}-${index}`}>
                  <td style={{ border: '1px solid #444', padding: 6 }}>{index + 1}</td>
                  <td style={{ border: '1px solid #444', padding: 6 }}>{line.itemCode}</td>
                  <td style={{ border: '1px solid #444', padding: 6 }}>{line.itemName ?? '-'}</td>
                  <td style={{ border: '1px solid #444', padding: 6 }}>{line.quantity}</td>
                  <td style={{ border: '1px solid #444', padding: 6 }}>{line.batchNumber ?? '-'}</td>
                  <td style={{ border: '1px solid #444', padding: 6 }}>{line.expiryDate ?? '-'}</td>
                  <td style={{ border: '1px solid #444', padding: 6 }}>{line.unitPrice != null ? formatInr(line.unitPrice) : '-'}</td>
                </tr>
              ))}
            </tbody>
          </table>
          <div style={{ marginTop: 24, fontSize: 12 }}>Received by / Store in-charge</div>
        </div>
      ) : null}
    </div>
  );
}
