import { describe, expect, it } from 'vitest';
import {
  canAccess,
  defaultWorklist,
  filterWorklistItems,
  permissionMatches,
  visibleQuickActions,
  visibleWorklists,
  type WorklistItem,
} from './worklists';
import { isLikelyBarcode, normalizeScanCode } from './worklists-barcode';
import { readSummaryCache, readWorklistCache, writeSummaryCache, writeWorklistCache } from './worklists-offline';

describe('worklists role visibility', () => {
  it('matches wildcard permissions and hides tabs a seat cannot read', () => {
    expect(permissionMatches('*:*:*', 'billing:read:invoice')).toBe(true);
    expect(permissionMatches('billing:*:invoice', 'billing:read:invoice')).toBe(true);
    expect(permissionMatches('billing:write:invoice', 'billing:read:invoice')).toBe(false);
    expect(canAccess([], 'billing:read:invoice')).toBe(true);
    const tabs = visibleWorklists(['billing:read:invoice'], ['BILLING_STAFF']);
    expect(tabs.map((tab) => tab.kind)).toEqual(['billing']);
    expect(defaultWorklist(['billing:read:invoice'], ['BILLING_STAFF'])).toBe('billing');
  });

  it('puts the seat role-specific worklist first among shared permissions', () => {
    const tabs = visibleWorklists(
      ['worklist:read:worklist', 'reception:read:visit', 'nursing:read:nursing', 'billing:read:invoice'],
      ['NURSE'],
    );
    expect(tabs[0]?.kind).toBe('ward-nurse');
    expect(tabs.map((tab) => tab.kind)).toContain('billing');
  });

  it('shows permitted dashboard quick actions with My worklists first', () => {
    const actions = visibleQuickActions(['worklist:read:worklist', 'billing:read:invoice'], ['CASHIER']);
    expect(actions[0]?.id).toBe('worklists');
    expect(actions.some((action) => action.id === 'billing')).toBe(true);
    expect(actions.some((action) => action.id === 'front-desk')).toBe(false);
  });
});

describe('worklist filtering and barcode helpers', () => {
  const rows: WorklistItem[] = [
    { id: '1', kind: 'billing', title: 'Asha Rao', mrn: 'MRN-1001', reference: 'INV-1', status: 'unpaid' },
    { id: '2', kind: 'billing', title: 'Vikram Shah', mrn: 'MRN-2002', reference: 'INV-2', status: 'partially_paid' },
  ];

  it('filters by MRN, reference, patient name and status', () => {
    expect(filterWorklistItems(rows, 'mrn-1001').map((row) => row.id)).toEqual(['1']);
    expect(filterWorklistItems(rows, 'INV-2').map((row) => row.id)).toEqual(['2']);
    expect(filterWorklistItems(rows, 'vikram').map((row) => row.id)).toEqual(['2']);
    expect(filterWorklistItems(rows, '').length).toBe(2);
  });

  it('normalizes scanned codes and recognises identifier shapes', () => {
    expect(normalizeScanCode('  MRN-1001\r\n')).toBe('MRN-1001');
    expect(isLikelyBarcode('MRN-1001')).toBe(true);
    expect(isLikelyBarcode('ABHA1234567890')).toBe(true);
    expect(isLikelyBarcode('abc')).toBe(false);
  });
});

describe('worklist offline cache', () => {
  it('round-trips rows and summary through localStorage', () => {
    const rows: WorklistItem[] = [{ id: '1', kind: 'front-desk', title: 'Asha Rao', token: 'A-01' }];
    writeWorklistCache('front-desk', rows);
    expect(readWorklistCache('front-desk')?.items).toEqual(rows);
    const summary = {
      generatedAt: '2026-01-01T00:00:00Z',
      worklists: [{ kind: 'front-desk', label: 'Front desk today', count: 1, href: '/worklists?tab=front-desk', permission: 'reception:read:visit' }],
    };
    writeSummaryCache(summary);
    expect(readSummaryCache()?.summary.worklists[0]?.count).toBe(1);
  });
});
