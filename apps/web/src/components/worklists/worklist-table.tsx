'use client';

import type { RefObject } from 'react';
import {
  Badge,
  Button,
  Input,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  type BadgeVariant,
} from '@squamed/ui';
import { formatInr, formatIndianDateTime } from '@/lib/format-inr';
import type { WorklistItem } from '@/lib/worklists';

const TABLE_STYLE =
  '.sq-wl-mobile{display:none;}' +
  '.sq-wl-row{cursor:pointer;}' +
  '@media (max-width: 720px){' +
  '.sq-wl-desktop{display:none !important;}' +
  '.sq-wl-mobile{display:flex;flex-direction:column;gap:10px;}' +
  '.sq-wl-card{padding:12px;border:1px solid var(--sq-border);border-radius:10px;background:var(--sq-surface);display:flex;flex-direction:column;gap:6px;}' +
  '.sq-wl-card-actions{display:flex;gap:8px;flex-wrap:wrap;margin-top:4px;}' +
  '.sq-wl-card-actions button,.sq-wl-card-actions a{min-height:40px;display:inline-flex;align-items:center;justify-content:center;padding:0 14px;border-radius:8px;border:1px solid var(--sq-border);font-size:13px;}' +
  '}';

function badgeVariant(status: string | null | undefined): BadgeVariant {
  const s = (status ?? '').toLowerCase();
  if (['paid', 'completed', 'released', 'verified', 'signed', 'approved', 'discharged'].includes(s)) return 'success';
  if (['waiting', 'pending', 'unpaid', 'partially_paid', 'partial', 'scheduled', 'requested', 'queried', 'assembled', 'prescribed'].includes(s))
    return 'warning';
  if (['called', 'in-progress', 'in_progress', 'registered', 'checked-in', 'submitted', 'issued', 'prepared'].includes(s)) return 'information';
  if (['rejected', 'cancelled', 'denied', 'failed', 'emergency'].includes(s)) return 'critical';
  return 'neutral';
}

function priorityVariant(priority: string | null | undefined): BadgeVariant {
  const p = (priority ?? '').toLowerCase();
  if (['emergency', 'stat', 'red', 'isolation'].includes(p)) return 'critical';
  if (['urgent', 'yellow', 'consent-pending', 'due', 'preauth'].includes(p)) return 'warning';
  return 'neutral';
}

function amountLabel(item: WorklistItem): string {
  if (item.amountDueInr != null && Number(item.amountDueInr) > 0) return `Due ${formatInr(item.amountDueInr)}`;
  if (item.amountInr != null) return formatInr(item.amountInr);
  return '-';
}

export interface WorklistTableProps {
  items: readonly WorklistItem[];
  query: string;
  onQueryChange: (value: string) => void;
  searchInputRef?: RefObject<HTMLInputElement | null>;
  selectedId?: string | null;
  onSelect?: (item: WorklistItem) => void;
  onOpen?: (item: WorklistItem) => void;
  emptyText?: string;
  actionLabel?: string;
}

/** Keyboard-first worklist table with a mobile rounding card layout. */
export function WorklistTable({
  items,
  query,
  onQueryChange,
  searchInputRef,
  selectedId,
  onSelect,
  onOpen,
  emptyText = 'Nothing pending.',
  actionLabel = 'Open',
}: WorklistTableProps) {
  return (
    <div>
      <style>{TABLE_STYLE}</style>
      <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginBottom: 12, flexWrap: 'wrap' }}>
        <div style={{ flex: '1 1 260px', maxWidth: 460 }}>
          <Input
            ref={searchInputRef}
            label="Filter worklist"
            placeholder="Filter by patient, MRN, token, status (press /)"
            value={query}
            onChange={(event) => onQueryChange(event.target.value)}
            onKeyDown={(event) => {
              if (event.key === 'Escape') onQueryChange('');
              if (event.key === 'Enter' && onSelect && items.length > 0) {
                event.preventDefault();
                onSelect(items[0]);
              }
            }}
          />
        </div>
        <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)', paddingBottom: 10 }}>
          {items.length} row{items.length === 1 ? '' : 's'}
        </span>
      </div>

      <div className="sq-wl-desktop">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Patient / Item</TableHead>
              <TableHead>Details</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Priority</TableHead>
              <TableHead>Amount</TableHead>
              <TableHead>Due</TableHead>
              <TableHead>Action</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {items.length === 0 ? (
              <TableRow>
                <TableCell colSpan={7}>{emptyText}</TableCell>
              </TableRow>
            ) : null}
            {items.map((item) => (
              <TableRow
                key={item.id}
                className="sq-wl-row"
                style={
                  selectedId === item.id
                    ? { backgroundColor: 'color-mix(in srgb, var(--sq-primary) 10%, transparent)' }
                    : undefined
                }
                onClick={() => onSelect?.(item)}
              >
                <TableCell>
                  <div style={{ fontWeight: 600 }}>{item.patientName ?? item.title}</div>
                  <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                    {[item.mrn, item.reference, item.token].filter(Boolean).join(' | ') || '-'}
                  </div>
                </TableCell>
                <TableCell>
                  <div>{item.subtitle || '-'}</div>
                  {item.detail ? (
                    <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{item.detail}</div>
                  ) : null}
                </TableCell>
                <TableCell>{item.status ? <Badge variant={badgeVariant(item.status)}>{item.status}</Badge> : '-'}</TableCell>
                <TableCell>{item.priority ? <Badge variant={priorityVariant(item.priority)}>{item.priority}</Badge> : '-'}</TableCell>
                <TableCell>{amountLabel(item)}</TableCell>
                <TableCell>{item.dueAt ? formatIndianDateTime(item.dueAt) : '-'}</TableCell>
                <TableCell>
                  <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                    {item.deepLink ? (
                      <a
                        href={item.deepLink}
                        onClick={(event) => {
                          if (onOpen) {
                            event.preventDefault();
                            onOpen(item);
                          }
                        }}
                        style={{
                          display: 'inline-flex',
                          alignItems: 'center',
                          padding: '4px 10px',
                          borderRadius: 6,
                          border: '1px solid var(--sq-border)',
                          fontSize: 12,
                        }}
                      >
                        {actionLabel}
                      </a>
                    ) : null}
                    {onSelect ? (
                      <Button
                        size="sm"
                        variant="ghost"
                        onClick={(event) => {
                          event.stopPropagation();
                          onSelect(item);
                        }}
                      >
                        Select
                      </Button>
                    ) : null}
                  </div>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </div>

      <div className="sq-wl-mobile" aria-label="Mobile worklist cards">
        {items.length === 0 ? (
          <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{emptyText}</div>
        ) : (
          items.map((item) => (
            <div key={item.id} className="sq-wl-card" data-selected={selectedId === item.id ? 'true' : undefined}>
              <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}>
                <strong style={{ fontSize: 15 }}>{item.patientName ?? item.title}</strong>
                {item.status ? <Badge variant={badgeVariant(item.status)}>{item.status}</Badge> : null}
              </div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                {[item.mrn, item.reference, item.token].filter(Boolean).join(' | ')}
              </div>
              {item.subtitle ? <div style={{ fontSize: 13 }}>{item.subtitle}</div> : null}
              {item.detail ? <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{item.detail}</div> : null}
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', fontSize: 12 }}>
                {item.priority ? <Badge variant={priorityVariant(item.priority)}>{item.priority}</Badge> : null}
                <span>{amountLabel(item)}</span>
                {item.dueAt ? <span>{formatIndianDateTime(item.dueAt)}</span> : null}
              </div>
              <div className="sq-wl-card-actions">
                {item.deepLink ? (
                  <a href={item.deepLink}>{actionLabel}</a>
                ) : null}
                {onSelect ? (
                  <button type="button" onClick={() => onSelect(item)}>
                    Select
                  </button>
                ) : null}
              </div>
            </div>
          ))
        )}
      </div>
    </div>
  );
}
