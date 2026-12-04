'use client';

import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';

type Row = Record<string, unknown>;

const label = (key: string) =>
  key
    .replace(/([A-Z])/g, ' $1')
    .replace(/[_-]/g, ' ')
    .replace(/^\w/, (c) => c.toUpperCase())
    .trim();

const cell = (value: unknown): string => {
  if (value === null || value === undefined) return '—';
  if (typeof value === 'object') return JSON.stringify(value);
  if (typeof value === 'boolean') return value ? 'yes' : 'no';
  return String(value);
};

/**
 * Renders whatever shape the finance/insurance/report endpoints return: an array of objects becomes
 * a table with inferred columns; an object becomes a label/value table. Keeps the report screens
 * honest without a bespoke type for every report.
 */
export function DataTable({ rows, empty = 'No rows.' }: { rows: Row[] | Row | null; empty?: string }) {
  const list = Array.isArray(rows) ? rows : rows ? [rows] : [];
  if (list.length === 0) return <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{empty}</span>;

  const first = list[0];
  const keys = Array.isArray(rows) ? Object.keys(first) : ['field', 'value'];
  const display = Array.isArray(rows) ? list : Object.entries(first).map(([field, value]) => ({ field, value }));

  return (
    <Table>
      <TableHead>
        <TableRow>
          {keys.map((key) => (
            <TableHeader key={key}>{label(key)}</TableHeader>
          ))}
        </TableRow>
      </TableHead>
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
