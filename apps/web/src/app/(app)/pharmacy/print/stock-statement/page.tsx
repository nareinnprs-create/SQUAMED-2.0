'use client';

import { useEffect, useState } from 'react';
import { useApi } from '@/lib/use-api';
import { formatInr, formatIndianDateTime } from '@/lib/format-inr';

interface StatementRow {
  stockId: string;
  drugName: string;
  drugCode: string | null;
  batchNumber: string | null;
  expiryDate: string | null;
  schedule: string;
  ward: string | null;
  binCode: string | null;
  location: string | null;
  quantityOnHand: number;
  reorderLevel: number;
  unitPrice: number;
  stockValue: number;
  expiryStatus: string | null;
}

interface Statement {
  hospitalId: string;
  generatedAt: string;
  ward: string | null;
  totalItems: number;
  totalQuantity: number;
  totalValue: number;
  rows: StatementRow[];
}

export default function PharmacyStockStatementPrintPage() {
  const { apiFetch, isReady } = useApi();
  const [statement, setStatement] = useState<Statement | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isReady) return;
    void apiFetch<Statement>('/pharmacy/stock/statement')
      .then((data) => {
        setStatement(data);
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
      {!statement && !error ? <div>Loading stock statement...</div> : null}
      {statement ? (
        <div className="print-area">
          <h2 style={{ margin: '0 0 4px' }}>Pharmacy Stock Statement</h2>
          <div style={{ fontSize: 13, marginBottom: 10 }}>
            Generated {formatIndianDateTime(statement.generatedAt)}
            {statement.ward ? ` | Ward: ${statement.ward}` : ' | All stores and ward bins'}
          </div>
          <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: 12 }}>
            <thead>
              <tr>
                {['Drug', 'Code', 'Batch', 'Expiry', 'Schedule', 'Ward / Bin', 'Qty', 'Reorder', 'Rate', 'Value'].map((h) => (
                  <th key={h} style={{ border: '1px solid #444', padding: 4, textAlign: 'left' }}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {statement.rows.map((row) => (
                <tr key={row.stockId}>
                  <td style={{ border: '1px solid #444', padding: 4 }}>{row.drugName}</td>
                  <td style={{ border: '1px solid #444', padding: 4 }}>{row.drugCode ?? '-'}</td>
                  <td style={{ border: '1px solid #444', padding: 4 }}>{row.batchNumber ?? '-'}</td>
                  <td style={{ border: '1px solid #444', padding: 4 }}>{row.expiryDate ?? '-'}{row.expiryStatus ? ` (${row.expiryStatus})` : ''}</td>
                  <td style={{ border: '1px solid #444', padding: 4 }}>{row.schedule}</td>
                  <td style={{ border: '1px solid #444', padding: 4 }}>{row.ward ? `${row.ward}/${row.binCode ?? '-'}` : 'Central store'}</td>
                  <td style={{ border: '1px solid #444', padding: 4 }}>{row.quantityOnHand}</td>
                  <td style={{ border: '1px solid #444', padding: 4 }}>{row.reorderLevel}</td>
                  <td style={{ border: '1px solid #444', padding: 4 }}>{formatInr(row.unitPrice)}</td>
                  <td style={{ border: '1px solid #444', padding: 4 }}>{formatInr(row.stockValue)}</td>
                </tr>
              ))}
            </tbody>
            <tfoot>
              <tr>
                <td colSpan={6} style={{ border: '1px solid #444', padding: 4, fontWeight: 700 }}>Total ({statement.totalItems} batches)</td>
                <td style={{ border: '1px solid #444', padding: 4, fontWeight: 700 }}>{statement.totalQuantity}</td>
                <td style={{ border: '1px solid #444', padding: 4 }} />
                <td style={{ border: '1px solid #444', padding: 4 }} />
                <td style={{ border: '1px solid #444', padding: 4, fontWeight: 700 }}>{formatInr(statement.totalValue)}</td>
              </tr>
            </tfoot>
          </table>
        </div>
      ) : null}
    </div>
  );
}
