'use client';

import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';

type Row = Record<string, unknown>;

const label = (key: string) =>
  key
    .replace(/([A-Z])/g, ' $1')
    .replace(/[_-]/g, ' ')
    .replace(/^\w/, (c) => c.toUpperCase())
    .trim();

function summarizeItem(item: unknown): string {
  if (item === null || item === undefined) return '-';
  if (typeof item !== 'object') return String(item);
  const row = item as Row;
  const name = row.name ?? row.label ?? row.code ?? row.metric ?? row.field;
  const value = row.value ?? row.actual ?? row.count ?? row.total;
  if (name !== undefined && value !== undefined) {
    const unit = row.unit !== undefined && row.unit !== null && row.unit !== '' ? ` ${String(row.unit)}` : '';
    return `${String(name)}: ${String(value)}${unit}`;
  }
  return Object.entries(row)
    .filter(([, v]) => v !== null && v !== undefined && v !== '')
    .map(([k, v]) => `${label(k)}: ${cell(v)}`)
    .join(', ');
}

function cell(value: unknown): string {
  if (value === null || value === undefined) return '—';
  if (typeof value === 'boolean') return value ? 'yes' : 'no';
  if (Array.isArray(value)) {
    if (value.length === 0) return '—';
    return value.map(summarizeItem).join('; ');
  }
  if (typeof value === 'object') {
    const row = value as Row;
    if (Array.isArray(row.kpis)) return cell(row.kpis);
    if (Array.isArray(row.metrics)) return cell(row.metrics);
    if (Array.isArray(row.rows)) return cell(row.rows);
    return Object.entries(row)
      .filter(([, v]) => v !== null && v !== undefined && v !== '')
      .map(([k, v]) => `${label(k)}: ${cell(v)}`)
      .join(', ');
  }
  return String(value);
}

/**
 * Renders whatever shape the finance/insurance/report/BI endpoints return: an array of objects becomes
 * a table with inferred columns; an object becomes a label/value table; nested arrays/objects are
 * summarised instead of dumped as raw JSON.
 */
export function DataTable({ rows, empty = 'No rows.' }: { rows: Row[] | Row | null; empty?: string }) {
  const list = Array.isArray(rows) ? rows : rows ? [rows] : [];
  if (list.length === 0) return <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{empty}</span>;

  const first = list[0];
  const keys = Array.isArray(rows) ? Object.keys(first) : ['field', 'value'];
  const display = Array.isArray(rows) ? list : Object.entries(first).map(([field, value]) => ({ field, value }));

  return (
    <Table>
      <TableHeader>
        <TableRow>
          {keys.map((key) => (
            <TableHead key={key}>{label(key)}</TableHead>
          ))}
        </TableRow>
      </TableHeader>
      <TableBody>
        {display.map((row, index) => (
          <TableRow key={String((row as Row).id ?? index)}>
            {keys.map((key) => (
              <TableCell key={key}>{cell((row as Row)[key])}</TableCell>
            ))}
          </TableRow>
        ))}
      </TableBody>
    </Table>
  );
}
