'use client';

import { useEffect, useState } from 'react';
import { useApi } from '@/lib/use-api';
import { formatInr, formatIndianDateTime } from '@/lib/format-inr';

interface StockRow {
  itemCode: string;
  itemName: string;
  quantityOnHand: number;
  reorderLevel: number;
}

interface BinRow {
  id: string;
  location: string;
  itemCode: string;
  itemName: string;
  batchNumber: string | null;
  expiryDate: string | null;
  quantityOnHand: number;
  unitPrice: number;
}

export default function ProcurementStockStatementPrintPage() {
  const { apiFetch, isReady } = useApi();
  const [stock, setStock] = useState<StockRow[]>([]);
  const [bins, setBins] = useState<BinRow[]>([]);
  const [generatedAt, setGeneratedAt] = useState<Date | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isReady) return;
    void Promise.all([
      apiFetch<StockRow[]>('/ops/procurement/stock'),
      apiFetch<BinRow[]>('/ops/procurement/bin-stock').catch(() => []),
    ])
      .then(([s, b]) => {
        setStock(Array.isArray(s) ? s : []);
        setBins(Array.isArray(b) ? b : []);
        setGeneratedAt(new Date());
        setError(null);
      })
      .catch((e) => setError(e instanceof Error ? e.message : 'Failed to load stock statement'));
  }, [apiFetch, isReady]);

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
          Print stock statement
        </button>
      </div>
      {error ? <div style={{ color: 'crimson' }}>{error}</div> : null}
      <div className="print-area">
        <h2 style={{ margin: '0 0 4px' }}>Stores / Procurement Stock Statement</h2>
        <div style={{ fontSize: 13, marginBottom: 12 }}>Generated {generatedAt ? formatIndianDateTime(generatedAt) : '-'}</div>
        <h3 style={{ fontSize: 14, margin: '8px 0 4px' }}>Item stock summary</h3>
        <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: 12, marginBottom: 16 }}>
          <thead>
            <tr>
              {['Item code', 'Item name', 'On hand', 'Reorder level'].map((h) => (
                <th key={h} style={{ border: '1px solid #444', padding: 4, textAlign: 'left' }}>{h}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {stock.length === 0 ? (
              <tr><td colSpan={4} style={{ border: '1px solid #444', padding: 4 }}>No stock items.</td></tr>
            ) : null}
            {stock.map((row) => (
              <tr key={row.itemCode}>
                <td style={{ border: '1px solid #444', padding: 4 }}>{row.itemCode}</td>
                <td style={{ border: '1px solid #444', padding: 4 }}>{row.itemName}</td>
                <td style={{ border: '1px solid #444', padding: 4 }}>{row.quantityOnHand}</td>
                <td style={{ border: '1px solid #444', padding: 4 }}>{row.reorderLevel}</td>
              </tr>
            ))}
          </tbody>
        </table>
        <h3 style={{ fontSize: 14, margin: '8px 0 4px' }}>Bin-level stock</h3>
        <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: 12 }}>
          <thead>
            <tr>
              {['Location', 'Item', 'Batch', 'Expiry', 'Qty', 'Rate', 'Value'].map((h) => (
                <th key={h} style={{ border: '1px solid #444', padding: 4, textAlign: 'left' }}>{h}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {bins.length === 0 ? (
              <tr><td colSpan={7} style={{ border: '1px solid #444', padding: 4 }}>No bin-level stock.</td></tr>
            ) : null}
            {bins.map((row) => (
              <tr key={row.id}>
                <td style={{ border: '1px solid #444', padding: 4 }}>{row.location}</td>
                <td style={{ border: '1px solid #444', padding: 4 }}>{row.itemName} ({row.itemCode})</td>
                <td style={{ border: '1px solid #444', padding: 4 }}>{row.batchNumber ?? '-'}</td>
                <td style={{ border: '1px solid #444', padding: 4 }}>{row.expiryDate ?? '-'}</td>
                <td style={{ border: '1px solid #444', padding: 4 }}>{row.quantityOnHand}</td>
                <td style={{ border: '1px solid #444', padding: 4 }}>{formatInr(row.unitPrice)}</td>
                <td style={{ border: '1px solid #444', padding: 4 }}>{formatInr(Number(row.quantityOnHand) * Number(row.unitPrice || 0))}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
