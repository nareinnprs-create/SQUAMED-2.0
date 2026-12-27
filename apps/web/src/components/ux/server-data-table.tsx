'use client';

import { useEffect, useMemo, useRef, useState, type ReactNode } from 'react';
import { Button, Input, Select } from '@squamed/ui';

export type TableDensity = 'comfortable' | 'compact' | 'spacious';

export interface ServerDataTableColumn<T> {
  key: string;
  header: string;
  sortable?: boolean;
  render?: (row: T) => ReactNode;
  value?: (row: T) => string | number | null | undefined;
  csvValue?: (row: T) => string;
}

export interface SavedTableView {
  id: string;
  name: string;
  filtersJson?: string | null;
  sortJson?: string | null;
  columnsJson?: string | null;
}

export interface BulkAction {
  code: string;
  label: string;
  onRun: (ids: string[]) => void | Promise<void>;
}

export interface TableStateSnapshot {
  search: string;
  sortKey: string | null;
  sortDir: 'asc' | 'desc';
  hiddenColumns: string[];
  density: TableDensity;
  pageSize: number;
}

export interface ServerDataTableProps<T> {
  columns: ServerDataTableColumn<T>[];
  rows: readonly T[];
  getRowId: (row: T) => string;
  tableCode?: string;
  totalCount?: number;
  pageSize?: number;
  serverPagination?: boolean;
  page?: number;
  onPageChange?: (page: number) => void;
  loading?: boolean;
  error?: string | null;
  emptyText?: string;
  filterBar?: ReactNode;
  savedViews?: SavedTableView[];
  onApplyView?: (view: SavedTableView) => void;
  onSaveView?: (state: TableStateSnapshot) => void;
  bulkActions?: BulkAction[];
  onExportCsv?: (csv: string, filename: string) => void;
  onRowActivate?: (row: T) => void;
  onSelectionChange?: (ids: string[]) => void;
  defaultDensity?: TableDensity;
  defaultPageSize?: number;
}

function cellValue<T>(column: ServerDataTableColumn<T>, row: T): string {
  if (column.csvValue) return column.csvValue(row);
  if (column.value) return String(column.value(row) ?? '');
  const raw = (row as Record<string, unknown>)[column.key];
  return raw == null ? '' : String(raw);
}

function csvEscape(value: string): string {
  return /[",\n\r]/.test(value) ? `"${value.replace(/"/g, '""')}"` : value;
}

export function toCsv<T>(
  columns: ServerDataTableColumn<T>[],
  rows: readonly T[],
  visibleKeys: string[],
): string {
  const visible = columns.filter((c) => visibleKeys.includes(c.key));
  const header = visible.map((c) => csvEscape(c.header)).join(',');
  const body = rows.map((row) => visible.map((c) => csvEscape(cellValue(c, row))).join(','));
  return [header, ...body].join('\n');
}

export function ServerDataTable<T>({
  columns,
  rows,
  getRowId,
  tableCode = 'table',
  totalCount,
  pageSize: pageSizeProp,
  serverPagination = false,
  page: pageProp,
  onPageChange,
  loading = false,
  error = null,
  emptyText = 'No rows to display.',
  filterBar,
  savedViews = [],
  onApplyView,
  onSaveView,
  bulkActions = [],
  onExportCsv,
  onRowActivate,
  onSelectionChange,
  defaultDensity = 'comfortable',
  defaultPageSize = 25,
}: ServerDataTableProps<T>) {
  const [search, setSearch] = useState('');
  const [sortKey, setSortKey] = useState<string | null>(null);
  const [sortDir, setSortDir] = useState<'asc' | 'desc'>('asc');
  const [hiddenColumns, setHiddenColumns] = useState<string[]>([]);
  const [density, setDensity] = useState<TableDensity>(defaultDensity);
  const [pageSize, setPageSize] = useState(pageSizeProp ?? defaultPageSize);
  const [page, setPage] = useState(1);
  const [selectedIds, setSelectedIds] = useState<string[]>([]);
  const [activeIndex, setActiveIndex] = useState(-1);
  const [selectedViewId, setSelectedViewId] = useState('');
  const tableRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (pageSizeProp != null) setPageSize(pageSizeProp);
  }, [pageSizeProp]);

  useEffect(() => {
    setSelectedIds((current) => {
      const valid = new Set(rows.map(getRowId));
      const next = current.filter((id) => valid.has(id));
      return next.length === current.length ? current : next;
    });
  }, [rows, getRowId]);

  const visibleColumns = useMemo(
    () => columns.filter((column) => !hiddenColumns.includes(column.key)),
    [columns, hiddenColumns],
  );

  const processedRows = useMemo(() => {
    const query = search.trim().toLowerCase();
    let result = rows.filter((row) => {
      if (!query) return true;
      return visibleColumns.some((column) => cellValue(column, row).toLowerCase().includes(query));
    });
    if (sortKey) {
      const column = columns.find((c) => c.key === sortKey);
      if (column) {
        result = [...result].sort((a, b) => {
          const av = cellValue(column, a);
          const bv = cellValue(column, b);
          const cmp = av.localeCompare(bv, undefined, { numeric: true, sensitivity: 'base' });
          return sortDir === 'asc' ? cmp : -cmp;
        });
      }
    }
    return result;
  }, [rows, search, sortKey, sortDir, columns, visibleColumns]);

  const total = serverPagination ? (totalCount ?? rows.length) : processedRows.length;
  const currentPage = serverPagination ? (pageProp ?? page) : page;
  const totalPages = Math.max(1, Math.ceil(total / Math.max(1, pageSize)));
  const pageRows = serverPagination
    ? processedRows
    : processedRows.slice((currentPage - 1) * pageSize, currentPage * pageSize);

  function changePage(next: number) {
    const clamped = Math.min(Math.max(1, next), totalPages);
    setPage(clamped);
    onPageChange?.(clamped);
  }

  function toggleSort(column: ServerDataTableColumn<T>) {
    if (!column.sortable) return;
    if (sortKey !== column.key) {
      setSortKey(column.key);
      setSortDir('asc');
    } else {
      setSortDir((d) => (d === 'asc' ? 'desc' : 'asc'));
    }
    setPage(1);
  }

  function toggleColumn(key: string) {
    setHiddenColumns((current) =>
      current.includes(key) ? current.filter((k) => k !== key) : current.length + 1 >= columns.length ? current : [...current, key],
    );
  }

  function updateSelection(next: string[]) {
    setSelectedIds(next);
    onSelectionChange?.(next);
  }

  function toggleRow(id: string) {
    updateSelection(selectedIds.includes(id) ? selectedIds.filter((x) => x !== id) : [...selectedIds, id]);
  }

  function toggleAll() {
    const pageIds = pageRows.map(getRowId);
    const allSelected = pageIds.length > 0 && pageIds.every((id) => selectedIds.includes(id));
    updateSelection(allSelected ? selectedIds.filter((id) => !pageIds.includes(id)) : Array.from(new Set([...selectedIds, ...pageIds])));
  }

  function applySavedView(viewId: string) {
    setSelectedViewId(viewId);
    const view = savedViews.find((v) => v.id === viewId);
    if (!view) return;
    try {
      if (view.columnsJson) {
        const parsed = JSON.parse(view.columnsJson) as unknown;
        if (Array.isArray(parsed)) setHiddenColumns(columns.map((c) => c.key).filter((k) => !parsed.includes(k)));
      }
      if (view.sortJson) {
        const parsed = JSON.parse(view.sortJson) as { key?: string; dir?: string } | null;
        if (parsed?.key) {
          setSortKey(parsed.key);
          setSortDir(parsed.dir === 'desc' ? 'desc' : 'asc');
        }
      }
    } catch {
      // Invalid saved view JSON is ignored; server-side validation owns persistence.
    }
    onApplyView?.(view);
  }

  function snapshot(): TableStateSnapshot {
    return { search, sortKey, sortDir, hiddenColumns, density, pageSize };
  }

  function exportCsv() {
    const csv = toCsv(columns, serverPagination ? pageRows : processedRows, visibleColumns.map((c) => c.key));
    const filename = `${tableCode}-${new Date().toISOString().slice(0, 10)}.csv`;
    if (onExportCsv) {
      onExportCsv(csv, filename);
      return;
    }
    if (typeof URL !== 'undefined' && typeof URL.createObjectURL === 'function' && typeof document !== 'undefined') {
      const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' });
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = filename;
      link.click();
      URL.revokeObjectURL(url);
    }
  }

  function handleKeyDown(event: React.KeyboardEvent<HTMLDivElement>) {
    if (pageRows.length === 0) return;
    if (event.key === 'ArrowDown') {
      event.preventDefault();
      setActiveIndex((i) => Math.min(pageRows.length - 1, i + 1));
    } else if (event.key === 'ArrowUp') {
      event.preventDefault();
      setActiveIndex((i) => Math.max(0, i - 1));
    } else if (event.key === 'Home') {
      event.preventDefault();
      setActiveIndex(0);
    } else if (event.key === 'End') {
      event.preventDefault();
      setActiveIndex(pageRows.length - 1);
    } else if (event.key === 'Enter' && activeIndex >= 0) {
      const row = pageRows[activeIndex];
      if (row) {
        if (onRowActivate) onRowActivate(row);
        else toggleRow(getRowId(row));
      }
    } else if (event.key === 'Escape') {
      setActiveIndex(-1);
    }
  }

  const cellPadding = density === 'compact' ? '4px 8px' : density === 'spacious' ? '12px 10px' : '8px 10px';
  const colSpan = visibleColumns.length + 2;

  return (
    <div data-testid="server-data-table">
      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 10 }}>
        <div style={{ flex: '1 1 220px', maxWidth: 360 }}>
          <Input
            label="Search table"
            placeholder="Search rows"
            value={search}
            onChange={(e) => {
              setSearch(e.target.value);
              setPage(1);
            }}
            onKeyDown={(e) => {
              if (e.key === 'Escape') setSearch('');
            }}
          />
        </div>
        {savedViews.length > 0 ? (
          <div style={{ minWidth: 180 }}>
            <Select label="Saved views" value={selectedViewId} onChange={(e) => applySavedView(e.target.value)}>
              <option value="">Default view</option>
              {savedViews.map((view) => (
                <option key={view.id} value={view.id}>
                  {view.name}
                </option>
              ))}
            </Select>
          </div>
        ) : null}
        <details style={{ position: 'relative' }}>
          <summary style={{ cursor: 'pointer', fontSize: 13, padding: '8px 4px' }}>Columns</summary>
          <div
            style={{
              position: 'absolute',
              zIndex: 5,
              background: 'var(--sq-surface, #fff)',
              border: '1px solid var(--sq-border, #ccc)',
              borderRadius: 8,
              padding: 8,
              minWidth: 180,
              display: 'grid',
              gap: 4,
            }}
          >
            {columns.map((column) => (
              <label key={column.key} style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                <input
                  type="checkbox"
                  aria-label={`Toggle column ${column.header}`}
                  checked={!hiddenColumns.includes(column.key)}
                  disabled={!hiddenColumns.includes(column.key) && visibleColumns.length <= 1}
                  onChange={() => toggleColumn(column.key)}
                />
                {column.header}
              </label>
            ))}
          </div>
        </details>
        <Button
          size="sm"
          variant="outline"
          onClick={() => setDensity((d) => (d === 'comfortable' ? 'compact' : d === 'compact' ? 'spacious' : 'comfortable'))}
        >
          {`Density: ${density}`}
        </Button>
        {onSaveView ? (
          <Button size="sm" variant="outline" onClick={() => onSaveView(snapshot())}>
            Save view
          </Button>
        ) : null}
        <Button size="sm" variant="outline" onClick={exportCsv} disabled={pageRows.length === 0}>
          Export CSV
        </Button>
      </div>

      {filterBar ? <div style={{ marginBottom: 10 }}>{filterBar}</div> : null}

      {selectedIds.length > 0 && bulkActions.length > 0 ? (
        <div
          role="region"
          aria-label="Bulk actions"
          style={{
            display: 'flex',
            gap: 8,
            alignItems: 'center',
            padding: '8px 10px',
            marginBottom: 8,
            border: '1px solid var(--sq-border, #ccc)',
            borderRadius: 8,
            flexWrap: 'wrap',
          }}
        >
          <span style={{ fontSize: 13 }}>{`${selectedIds.length} selected`}</span>
          {bulkActions.map((action) => (
            <Button key={action.code} size="sm" onClick={() => void action.onRun(selectedIds)}>
              {action.label}
            </Button>
          ))}
        </div>
      ) : null}

      {error ? (
        <div role="alert" style={{ padding: 12, color: 'var(--sq-critical, #b00020)' }}>
          {error}
        </div>
      ) : loading ? (
        <div role="status" style={{ padding: 12 }}>
          Loading...
        </div>
      ) : (
        <div ref={tableRef} tabIndex={0} role="grid" aria-label={`${tableCode} data table`} onKeyDown={handleKeyDown} style={{ overflowX: 'auto' }}>
          <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: 13 }}>
            <thead>
              <tr>
                <th style={{ padding: cellPadding, textAlign: 'left', width: 32 }}>
                  <input
                    type="checkbox"
                    aria-label="Select all rows"
                    checked={pageRows.length > 0 && pageRows.every((row) => selectedIds.includes(getRowId(row)))}
                    onChange={toggleAll}
                  />
                </th>
                {visibleColumns.map((column) => (
                  <th
                    key={column.key}
                    scope="col"
                    style={{ padding: cellPadding, textAlign: 'left', whiteSpace: 'nowrap' }}
                    aria-sort={sortKey === column.key ? (sortDir === 'asc' ? 'ascending' : 'descending') : 'none'}
                  >
                    {column.sortable ? (
                      <button
                        type="button"
                        onClick={() => toggleSort(column)}
                        style={{ background: 'none', border: 0, padding: 0, font: 'inherit', cursor: 'pointer', fontWeight: 600 }}
                      >
                        {column.header}
                        {sortKey === column.key ? (sortDir === 'asc' ? ' ▲' : ' ▼') : ''}
                      </button>
                    ) : (
                      column.header
                    )}
                  </th>
                ))}
                <th style={{ padding: cellPadding, textAlign: 'left' }}>Actions</th>
              </tr>
            </thead>
            <tbody>
              {pageRows.length === 0 ? (
                <tr>
                  <td colSpan={colSpan} style={{ padding: cellPadding }}>
                    {emptyText}
                  </td>
                </tr>
              ) : null}
              {pageRows.map((row, index) => {
                const id = getRowId(row);
                const selected = selectedIds.includes(id);
                return (
                  <tr
                    key={id}
                    data-row-id={id}
                    data-active={activeIndex === index ? 'true' : undefined}
                    aria-selected={selected}
                    onClick={() => setActiveIndex(index)}
                    onDoubleClick={() => onRowActivate?.(row)}
                    style={{
                      background: activeIndex === index ? 'var(--sq-surface-raised, rgba(0,0,0,0.04))' : undefined,
                    }}
                  >
                    <td style={{ padding: cellPadding }}>
                      <input type="checkbox" aria-label={`Select row ${id}`} checked={selected} onChange={() => toggleRow(id)} />
                    </td>
                    {visibleColumns.map((column) => (
                      <td key={column.key} style={{ padding: cellPadding }}>
                        {column.render ? column.render(row) : cellValue(column, row)}
                      </td>
                    ))}
                    <td style={{ padding: cellPadding }}>
                      {onRowActivate ? (
                        <Button size="sm" variant="outline" onClick={() => onRowActivate(row)}>
                          Open
                        </Button>
                      ) : (
                        '-'
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}

      <div style={{ display: 'flex', gap: 8, alignItems: 'center', marginTop: 10, flexWrap: 'wrap' }}>
        <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{`${total} row${total === 1 ? '' : 's'}`}</span>
        <Button size="sm" variant="outline" disabled={currentPage <= 1} onClick={() => changePage(currentPage - 1)}>
          Previous
        </Button>
        <span style={{ fontSize: 12 }}>{`Page ${currentPage} of ${totalPages}`}</span>
        <Button size="sm" variant="outline" disabled={currentPage >= totalPages} onClick={() => changePage(currentPage + 1)}>
          Next
        </Button>
        <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 12 }}>
          Page size
          <select
            aria-label="Page size"
            value={pageSize}
            onChange={(e) => {
              setPageSize(Number(e.target.value));
              setPage(1);
            }}
          >
            {[10, 25, 50, 100].map((n) => (
              <option key={n} value={n}>
                {n}
              </option>
            ))}
          </select>
        </label>
      </div>
    </div>
  );
}
